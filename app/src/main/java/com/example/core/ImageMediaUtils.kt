package com.example.core

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

object ImageMediaUtils {

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Boolean {
        return runCatching {
            val fileName = "ICOM_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/I.COM")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                true
            } else {
                val file = File(context.cacheDir, fileName)
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
                true
            }
        }.getOrDefault(false)
    }

    fun saveFileToGallery(context: Context, sourcePath: String): Boolean {
        val file = File(sourcePath)
        if (!file.exists()) return false
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return false
        return try {
            saveBitmapToGallery(context, bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    fun shareImageFile(context: Context, filePath: String, title: String = "Share I.COM Image"): Boolean {
        val src = File(filePath)
        if (!src.exists()) return false
        return runCatching {
            val sharedDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val exportCopy = File(sharedDir, src.name)
            src.copyTo(exportCopy, overwrite = true)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", exportCopy)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
            true
        }.getOrDefault(false)
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, title: String = "Share I.COM Image"): Boolean {
        return runCatching {
            val sharedDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val exportFile = File(sharedDir, "icom_share_${System.currentTimeMillis()}.png")
            exportFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", exportFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
            true
        }.getOrDefault(false)
    }
}
