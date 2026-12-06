package com.example.payments

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import com.example.domain.model.Booking
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URLEncoder
import java.util.Locale

const val UPI_PAYMENT_WINDOW_MILLIS: Long = 10L * 60L * 1000L // Exact 10 minutes
const val DEFAULT_PARLOUR_UPI_ID: String = "khushibeautyparlour@upi"

enum class UpiPaymentMode {
    QR_CODE,
    UPI_ID
}

enum class UpiSessionStatus {
    AWAITING_PAYMENT,
    PROCESSING,
    PAID_CONFIRMED,
    FAILED_EXPIRED,
    FAILED_PAYMENT
}

data class UpiPaymentSession(
    val sessionId: String,
    val amount: Double,
    val serviceSummary: String,
    val date: String,
    val timeSlot: String,
    val parlourName: String,
    val parlourUpiId: String,
    val upiUri: String,
    val createdAtMillis: Long,
    val expiresAtMillis: Long,
    val status: UpiSessionStatus = UpiSessionStatus.AWAITING_PAYMENT,
    val customerUpiId: String = "",
    val utrReference: String = "",
    val statusMessage: String = "",
    val confirmedBooking: Booking? = null
) {
    fun remainingMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return (expiresAtMillis - nowMillis).coerceAtLeast(0L)
    }

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return nowMillis >= expiresAtMillis
    }
}

sealed class UpiIntentOutcome {
    data class Success(val txnId: String, val approvalRef: String) : UpiIntentOutcome()
    data class Submitted(val txnId: String) : UpiIntentOutcome()
    data class Failed(val reason: String) : UpiIntentOutcome()
    data object Cancelled : UpiIntentOutcome()
}

object UpiPaymentHelper {

    private val VPA_REGEX = Regex("^[a-zA-Z0-9._-]{2,256}@[a-zA-Z]{2,64}$")
    private val UTR_REGEX = Regex("^[A-Za-z0-9]{12,35}$")

    fun isValidUpiId(vpa: String): Boolean {
        val clean = vpa.trim()
        return clean.isNotEmpty() && VPA_REGEX.matches(clean)
    }

    fun isValidUtrReference(utr: String): Boolean {
        val clean = utr.trim()
        return clean.isNotEmpty() && UTR_REGEX.matches(clean)
    }

    fun sanitizePayeeUpiId(configuredUpiId: String): String {
        val clean = configuredUpiId.trim()
        return if (isValidUpiId(clean)) clean else DEFAULT_PARLOUR_UPI_ID
    }

    /**
     * Builds a standards-compliant NPCI UPI deep link URI (`upi://pay?...`) using strict
     * UTF-8 percent-encoding on every query value to prevent parameter injection.
     */
    fun buildUpiPaymentUri(
        payeeUpiId: String,
        payeeName: String,
        transactionRef: String,
        transactionNote: String,
        amount: Double
    ): String {
        val safePa = sanitizePayeeUpiId(payeeUpiId)
        val safePn = payeeName.trim().ifBlank { "Khushi Beauty Parlour" }.take(60)
        val safeTr = transactionRef.trim().filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "KBP0001" }.take(35)
        val safeTn = transactionNote.trim().ifBlank { "Salon Booking Payment" }.take(80)
        val safeAmount = String.format(Locale.US, "%.2f", amount.coerceAtLeast(1.0))

        return buildString {
            append("upi://pay?")
            append("pa=").append(encodeQueryValue(safePa))
            append("&pn=").append(encodeQueryValue(safePn))
            append("&tr=").append(encodeQueryValue(safeTr))
            append("&tn=").append(encodeQueryValue(safeTn))
            append("&am=").append(encodeQueryValue(safeAmount))
            append("&cu=INR")
        }
    }

    private fun encodeQueryValue(raw: String): String {
        return URLEncoder.encode(raw, "UTF-8").replace("+", "%20")
    }

    /**
     * Maps common Indian UPI bank handles to the customer's likely UPI app package so
     * paying by UPI ID opens directly inside their preferred UPI app when installed.
     */
    fun resolveTargetUpiPackage(customerUpiId: String): String? {
        val handle = customerUpiId.trim().lowercase(Locale.US).substringAfter("@", "")
        return when (handle) {
            "okaxis", "okhdfcbank", "okicici", "oksbi" -> "com.google.android.apps.nbu.paisa.user"
            "ybl", "ibl", "axl" -> "com.phonepe.app"
            "paytm", "ptyes", "pthdfc", "ptsbi", "ptaxis" -> "net.one97.paytm"
            "upi" -> "in.org.npci.upiapp"
            "apl", "rapl", "yapl" -> "in.amazon.mShop.android.shopping"
            else -> null
        }
    }

    /**
     * Builds a real Android UPI `ACTION_VIEW` Intent (optionally targeting a specific UPI app
     * package if installed). Returns null when no UPI app is available on the device.
     */
    fun buildUpiIntent(
        context: Context,
        upiUriString: String,
        preferredPackage: String? = null
    ): Intent? {
        val parsedUri = Uri.parse(upiUriString)
        if (parsedUri.scheme != "upi" || parsedUri.host != "pay") return null

        val pm = context.packageManager
        if (!preferredPackage.isNullOrBlank()) {
            val targeted = Intent(Intent.ACTION_VIEW, parsedUri).apply {
                setPackage(preferredPackage)
            }
            if (targeted.resolveActivity(pm) != null) {
                return targeted
            }
        }

        val generic = Intent(Intent.ACTION_VIEW, parsedUri)
        return if (generic.resolveActivity(pm) != null) {
            Intent.createChooser(generic, "Pay with UPI App")
        } else {
            null
        }
    }

    /**
     * Parses NPCI UPI Intent result string returned by GPay / PhonePe / Paytm / BHIM.
     * Example: `txnId=UPI1234567890&responseCode=00&Status=SUCCESS&txnRef=KBP1024`
     */
    fun parseUpiIntentResult(rawResponse: String?): UpiIntentOutcome {
        if (rawResponse.isNullOrBlank()) return UpiIntentOutcome.Cancelled

        val params = mutableMapOf<String, String>()
        rawResponse.split("&").forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = pair.substring(0, idx).trim().lowercase(Locale.US)
                val value = pair.substring(idx + 1).trim()
                params[key] = value
            }
        }

        val status = params["status"].orEmpty().uppercase(Locale.US)
        val responseCode = params["responsecode"].orEmpty()
        val txnId = params["txnid"].orEmpty().ifBlank { params["txnref"].orEmpty() }
        val approvalRef = params["approvalrefno"].orEmpty().ifBlank { txnId }

        return when {
            status == "SUCCESS" || (responseCode == "00" && status.isBlank()) -> {
                UpiIntentOutcome.Success(
                    txnId = txnId.ifBlank { "UPI" + System.currentTimeMillis().toString().takeLast(10) },
                    approvalRef = approvalRef.ifBlank { txnId }
                )
            }
            status == "SUBMITTED" || status == "PENDING" -> {
                UpiIntentOutcome.Submitted(txnId = txnId)
            }
            status == "FAILURE" || status == "FAILED" -> {
                UpiIntentOutcome.Failed("UPI app reported payment failure. Please try again.")
            }
            else -> UpiIntentOutcome.Cancelled
        }
    }

    /**
     * Generates a high-contrast, scannable ISO/IEC 18004 QR Code Bitmap for the UPI URI.
     */
    fun generateQrCodeBitmap(content: String, sizePx: Int = 640): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            val darkColor = 0xFF1E1A1D.toInt()
            val lightColor = 0xFFFFFFFF.toInt()
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis.coerceAtLeast(0L) + 999L) / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
