package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.domain.model.ServiceItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Decodes either a `data:image/...;base64,...` URL or a raw Base64 image string into a Bitmap.
 */
fun decodeServiceBase64Bitmap(raw: String): Bitmap? {
    if (raw.isBlank()) return null
    val trimmed = raw.trim()
    if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("content://", ignoreCase = true) ||
        trimmed.startsWith("file://", ignoreCase = true)
    ) {
        return null
    }
    return runCatching {
        val clean = trimmed.substringAfter("base64,", trimmed)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

/**
 * Compresses a picked service photo URI to a compact JPEG Base64 data URL suitable for
 * Firestore + local persistence (<= 140 KB raw bytes, <= ~190 KB Base64 string).
 */
suspend fun encodeServiceImageUriToBase64(
    context: Context,
    uri: Uri,
    maxWidth: Int = 640,
    maxBytes: Int = 140_000
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@runCatching null
        val scale = if (decoded.width > maxWidth) maxWidth.toFloat() / decoded.width else 1f
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val resized = if (scale < 1f) Bitmap.createScaledBitmap(decoded, targetW, targetH, true) else decoded
        var quality = 82
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 10
        } while (bytes.size > maxBytes && quality >= 30)
        if (bytes.size > maxBytes) {
            null
        } else {
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
    }.getOrNull()
}

/**
 * Renders a service's optional uploaded image (Base64 data URL or HTTPS/URI) and gracefully
 * falls back to the category/service drawable resource (e.g., `img_cat_mehndi`).
 */
@Composable
fun ServiceThumbnailImage(
    service: ServiceItem,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val imageUrl = service.imageUrl.trim()
    val fallbackRes = remember(service.id, service.category, service.imageRes) {
        resolveServiceImageRes(service)
    }
    val base64Bitmap = remember(imageUrl) { decodeServiceBase64Bitmap(imageUrl) }

    when {
        base64Bitmap != null -> {
            Image(
                bitmap = base64Bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        imageUrl.startsWith("https://", ignoreCase = true) ||
            imageUrl.startsWith("http://", ignoreCase = true) ||
            imageUrl.startsWith("content://", ignoreCase = true) -> {
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                placeholder = painterResource(id = fallbackRes),
                error = painterResource(id = fallbackRes),
                contentScale = contentScale,
                modifier = modifier
            )
        }
        else -> {
            Image(
                painter = painterResource(id = fallbackRes),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    }
}
