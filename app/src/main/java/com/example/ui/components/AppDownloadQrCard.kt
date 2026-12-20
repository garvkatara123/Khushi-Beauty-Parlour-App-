package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.payments.UpiPaymentHelper
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel
import java.io.File
import java.io.FileOutputStream
import java.net.URI

object AppDownloadQrHelper {

    /**
     * Validates that the customer app download URL is strictly HTTPS with a valid host
     * and contains no whitespace or unsafe schemes.
     */
    fun isValidDownloadUrl(url: String): Boolean {
        val clean = url.trim()
        if (clean.length < 12 || clean.length > 500) return false
        if (clean.any { it.isWhitespace() || it.isISOControl() }) return false
        return runCatching {
            val parsed = URI(clean)
            val scheme = parsed.scheme?.lowercase()
            val host = parsed.host
            scheme == "https" && !host.isNullOrBlank() && host.contains(".")
        }.getOrDefault(false)
    }

    /**
     * Renders a high-resolution, ready-to-print salon counter poster PNG bitmap containing
     * the parlour title, scannable app download QR code, and customer install steps.
     */
    fun buildPrintableQrPosterBitmap(
        parlourName: String,
        downloadUrl: String
    ): Bitmap? {
        if (!isValidDownloadUrl(downloadUrl)) return null
        val qrBitmap = UpiPaymentHelper.generateQrCodeBitmap(downloadUrl.trim(), 640) ?: return null
        val width = 900
        val height = 1140
        val poster = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(poster)

        // Cream luxury background
        canvas.drawColor(0xFFFFF7F9.toInt())

        // Outer rose-gold frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD81B60.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, height - 28f), 42f, 42f, borderPaint)

        // Header pill banner
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD81B60.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(72f, 64f, width - 72f, 178f), 28f, 28f, headerBg)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val cleanTitle = parlourName.trim().ifBlank { "Khushi Beauty Parlour" }.take(34)
        canvas.drawText(cleanTitle, width / 2f, 136f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1E1A1D.toInt()
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Scan QR to Download & Install App", width / 2f, 244f, subtitlePaint)

        // Crisp white QR frame
        val qrCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        val qrFrameRect = RectF(110f, 282f, 790f, 962f)
        canvas.drawRoundRect(qrFrameRect, 30f, 30f, qrCardBg)

        val qrBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5B4C2.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawRoundRect(qrFrameRect, 30f, 30f, qrBorder)
        canvas.drawBitmap(qrBitmap, 130f, 302f, null)

        val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF4A3B40.toInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("1. Scan QR with Phone Camera / Google Lens", width / 2f, 1024f, hintPaint)

        val hintSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7A6D72.toInt()
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("2. Open downloaded APK & tap Install", width / 2f, 1068f, hintSubPaint)

        return poster
    }

    /**
     * Saves the printable QR poster inside cacheDir/shared_qr/ and opens Android's Share sheet
     * (WhatsApp, Print, Gallery, etc.) without requiring any storage permission.
     */
    fun sharePrintableQrPoster(
        context: Context,
        parlourName: String,
        downloadUrl: String
    ): Boolean {
        val cleanUrl = downloadUrl.trim()
        val poster = buildPrintableQrPosterBitmap(parlourName, cleanUrl) ?: return false
        return runCatching {
            val qrDir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
            val outFile = File(qrDir, "KhushiBeautyParlour_App_Download_QR.png")
            FileOutputStream(outFile).use { stream ->
                poster.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareText = buildString {
                append("${parlourName.ifBlank { "Khushi Beauty Parlour" }} Android App Download\n\n")
                append("QR scan karein ya is link par tap karein — app sidha download ho jayega:\n")
                append(cleanUrl)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share / Print App Download QR"))
            true
        }.getOrDefault(false)
    }
}

/**
 * Editable App Download QR Code generator & printable poster card for Super Admin Settings.
 */
@Composable
fun AppDownloadQrSettingsCard(
    viewModel: ParlourViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.parlourSettings.collectAsState()
    var linkInput by remember(settings.appDownloadUrl) { mutableStateOf(settings.appDownloadUrl) }
    var feedbackError by remember { mutableStateOf<String?>(null) }

    val activeValidUrl = linkInput.trim().takeIf { AppDownloadQrHelper.isValidDownloadUrl(it) }
    val qrBitmap = remember(activeValidUrl) {
        activeValidUrl?.let { UpiPaymentHelper.generateQrCodeBitmap(it, 600) }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.3.dp, RosePrimary.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_download_qr_settings_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = "App Download QR Code",
                    tint = RosePrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customer App Download QR Code",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    Text(
                        text = "Apna GitHub APK direct link paste karein -> scan karte hi customer ke phone me app download hoga.",
                        fontSize = 11.5.sp,
                        color = Color(0xFF6B5D62)
                    )
                }
            }

            OutlinedTextField(
                value = linkInput,
                onValueChange = {
                    linkInput = it.trim()
                    feedbackError = null
                },
                label = { Text("Direct APK Download Link (https://...)") },
                placeholder = { Text("https://github.com/garvkatara123/Khushi-Beauty-Parlour-App-/releases/latest/download/KhushiBeautyParlour.apk") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RosePrimary,
                    unfocusedBorderColor = RoseGoldBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_download_url_input")
            )

            if (!feedbackError.isNullOrBlank()) {
                Text(
                    text = feedbackError.orEmpty(),
                    color = Color(0xFFC62828),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    val res = viewModel.updateAppDownloadUrl(linkInput)
                    res.fold(
                        onSuccess = {
                            feedbackError = null
                            Toast.makeText(context, "App Download QR link saved!", Toast.LENGTH_SHORT).show()
                        },
                        onFailure = { err ->
                            feedbackError = err.message
                        }
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_app_download_url_button")
            ) {
                Text("Save Link & Generate QR Code", fontWeight = FontWeight.Bold)
            }

            if (qrBitmap != null && activeValidUrl != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SoftPinkCreamCard,
                    border = BorderStroke(1.2.dp, RoseGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "${settings.parlourName} • Scan to Install App",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = HotPinkAccent,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.5.dp, RosePrimary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(220.dp)
                                .testTag("app_download_qr_preview")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Scannable App Download QR Code",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Text(
                            text = "Scan -> direct APK download -> Install. (Agar kisi phone me purani copy ki wajah se 'package conflict' aaye, to purana app ek baar uninstall karke install karein — agli baar se seedha update hoga.)",
                            fontSize = 11.5.sp,
                            color = Color(0xFF5A4C51),
                            textAlign = TextAlign.Center
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    val shared = AppDownloadQrHelper.sharePrintableQrPoster(
                                        context = context,
                                        parlourName = settings.parlourName,
                                        downloadUrl = activeValidUrl
                                    )
                                    if (!shared) {
                                        Toast.makeText(context, "Could not share QR image.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1A1D)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("share_app_download_qr_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share / Print QR", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("App Download Link", activeValidUrl))
                                    Toast.makeText(context, "Direct APK link copied!", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.2.dp, RosePrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("copy_app_download_url_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Link", tint = RosePrimary, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftPinkCreamCard,
                    border = BorderStroke(1.dp, RoseGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tip: Apne GitHub repo ke Releases me jo `.../releases/latest/download/KhushiBeautyParlour.apk` link hai, use upar paste karein. Yahan turant printable QR code ban jayega!",
                        fontSize = 11.5.sp,
                        color = Color(0xFF6B5D62),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Quick reception-desk modal viewer so Admin (Mummy) and Super Admin can show or share
 * the App Download QR Code in 1 tap from their Profile dialog.
 */
@Composable
fun AppDownloadQrViewerDialog(
    parlourName: String,
    downloadUrl: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val validUrl = downloadUrl.trim().takeIf { AppDownloadQrHelper.isValidDownloadUrl(it) }
    val qrBitmap = remember(validUrl) {
        validUrl?.let { UpiPaymentHelper.generateQrCodeBitmap(it, 600) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoftPinkCreamCard,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Download, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Customer App Download QR",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1E1A1D),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (qrBitmap != null && validUrl != null) {
                    Text(
                        text = "Customer ko scan karwayein — sidha $parlourName app download & install ho jayega.",
                        fontSize = 12.sp,
                        color = Color(0xFF5A4C51),
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(2.dp, RosePrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.size(230.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Customer App Download QR Code",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Button(
                        onClick = {
                            AppDownloadQrHelper.sharePrintableQrPoster(
                                context = context,
                                parlourName = parlourName,
                                downloadUrl = validUrl
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share / Print QR Poster", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = "Abhi App Download link set nahi hai. Super Admin → Settings → 'Customer App Download QR Code' me apna GitHub APK link save karein.",
                        fontSize = 13.sp,
                        color = Color(0xFF5A4C51),
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = RosePrimary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
