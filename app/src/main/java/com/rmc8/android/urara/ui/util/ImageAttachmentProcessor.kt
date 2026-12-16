package com.rmc8.android.urara.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

data class ProcessedImage(
    val bytes: ByteArray,
    val mimeType: String,
    val width: Int,
    val height: Int,
)

object ImageAttachmentProcessor {
    private const val MAX_DIMENSION = 2048
    private const val MAX_BYTES = 950_000

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File.createTempFile("capture_", ".jpg", dir)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    suspend fun process(
        context: Context,
        uri: Uri,
    ): ProcessedImage? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = decodeScaledBitmap(context, uri) ?: return@runCatching null
                try {
                    val width = bitmap.width
                    val height = bitmap.height
                    var quality = 88
                    var bytes: ByteArray
                    do {
                        val out = ByteArrayOutputStream()
                        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                        bytes = out.toByteArray()
                        quality -= 12
                    } while (bytes.size > MAX_BYTES && quality >= 40)

                    if (bytes.size > MAX_BYTES) return@runCatching null
                    ProcessedImage(
                        bytes = bytes,
                        mimeType = "image/jpeg",
                        width = width,
                        height = height,
                    )
                } finally {
                    bitmap.recycle()
                }
            }.getOrNull()
        }

    private fun decodeScaledBitmap(
        context: Context,
        uri: Uri,
    ): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val maxSide = max(w, h)
                if (maxSide > MAX_DIMENSION) {
                    val scale = MAX_DIMENSION.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        max(1, (w * scale).roundToInt()),
                        max(1, (h * scale).roundToInt()),
                    )
                }
            }
        } else {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > MAX_DIMENSION) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded =
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    ?: return null
            val currentMax = max(decoded.width, decoded.height)
            if (currentMax <= MAX_DIMENSION) {
                decoded
            } else {
                val scale = MAX_DIMENSION.toFloat() / currentMax.toFloat()
                val scaled =
                    Bitmap.createScaledBitmap(
                        decoded,
                        max(1, (decoded.width * scale).roundToInt()),
                        max(1, (decoded.height * scale).roundToInt()),
                        true,
                    )
                if (scaled !== decoded) decoded.recycle()
                scaled
            }
        }
    }
}
