package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object AttachmentProcessor {
    private const val MAX_IMAGE_DIMENSION = 1536
    private const val MAX_INLINE_BYTES = 18 * 1024 * 1024 // keep safely below 20MB Gemini limit

    suspend fun loadAttachment(context: Context, uri: Uri): Result<AttachedPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(uri) ?: "application/octet-stream"
                val displayName = resolveDisplayName(context, uri) ?: "attachment"

                if (mimeType.startsWith("image/")) {
                    val bitmap = decodeScaledBitmap(context, uri)
                        ?: throw IllegalStateException("Could not decode selected image.")
                    AttachedPayload(
                        displayName = displayName,
                        mimeType = mimeType,
                        bitmap = bitmap
                    )
                } else if (mimeType == "application/pdf") {
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not read PDF file.")
                    if (bytes.size > MAX_INLINE_BYTES) {
                        throw IllegalArgumentException("PDF exceeds the 18 MB attachment size limit.")
                    }
                    AttachedPayload(
                        displayName = displayName,
                        mimeType = "application/pdf",
                        rawBytes = bytes
                    )
                } else {
                    val textBytes = resolver.openInputStream(uri)?.use { input ->
                        val buffer = ByteArrayOutputStream()
                        val chunk = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = input.read(chunk)
                            if (read <= 0) break
                            total += read
                            if (total > 512 * 1024) break
                            buffer.write(chunk, 0, read)
                        }
                        buffer.toByteArray()
                    } ?: throw IllegalStateException("Could not read selected file.")
                    val textContent = textBytes.toString(Charsets.UTF_8)
                    AttachedPayload(
                        displayName = displayName,
                        mimeType = mimeType,
                        extractedText = textContent
                    )
                }
            }
        }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > MAX_IMAGE_DIMENSION) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }
}
