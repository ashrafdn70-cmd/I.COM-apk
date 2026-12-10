package com.example.data.apk

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ApkPackageInfo(
    val appName: String,
    val packageId: String,
    val versionName: String,
    val versionCode: Long,
    val fileSizeBytes: Long,
    val isAvailable: Boolean,
    val sourcePath: String
) {
    val formattedSize: String
        get() {
            if (fileSizeBytes <= 0L) return "Unavailable"
            val mb = fileSizeBytes / (1024.0 * 1024.0)
            return String.format("%.2f MB", mb)
        }
}

sealed interface ApkExportResult {
    data class Success(val displayLocation: String, val shareUri: Uri) : ApkExportResult
    data class Failure(val reason: String) : ApkExportResult
}

object ApkExportManager {
    private const val CHANNEL_ID = "icom_apk_downloads"
    private const val APK_FILE_NAME = "I.COM.apk"

    fun inspectInstalledApk(context: Context): ApkPackageInfo {
        val sourcePath = context.applicationInfo.sourceDir.orEmpty()
        val apkFile = File(sourcePath)
        val exists = sourcePath.isNotBlank() && apkFile.exists() && apkFile.length() > 0L

        val pm = context.packageManager
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()

        val versionName = pkgInfo?.versionName ?: "1.0"
        val versionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode
            else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
        } else 1L

        return ApkPackageInfo(
            appName = context.getString(R.string.app_name),
            packageId = context.packageName,
            versionName = versionName,
            versionCode = versionCode,
            fileSizeBytes = if (exists) apkFile.length() else 0L,
            isAvailable = exists,
            sourcePath = sourcePath
        )
    }

    suspend fun exportRealApk(
        context: Context,
        onProgress: (Float) -> Unit
    ): ApkExportResult = withContext(Dispatchers.IO) {
        val info = inspectInstalledApk(context)
        if (!info.isAvailable) {
            return@withContext ApkExportResult.Failure("Real APK source package not found on device.")
        }

        val sourceFile = File(info.sourcePath)
        val totalBytes = sourceFile.length().coerceAtLeast(1L)

        runCatching {
            // Prepare a shareable cache copy for FileProvider
            val cacheCopy = File(context.cacheDir, APK_FILE_NAME)
            sourceFile.inputStream().use { input ->
                cacheCopy.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var copied = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        onProgress((copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.9f))
                    }
                }
            }

            var savedLocation = cacheCopy.absolutePath
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, APK_FILE_NAME)
                    put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (itemUri != null) {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        cacheCopy.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                    savedLocation = "Downloads/$APK_FILE_NAME"
                }
            }

            onProgress(1f)
            postCompletionNotification(context, savedLocation)

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheCopy
            )
            ApkExportResult.Success(savedLocation, shareUri)
        }.getOrElse { error ->
            ApkExportResult.Failure(error.localizedMessage ?: "Failed to export I.COM.apk")
        }
    }

    fun shareApkIntent(uri: Uri): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun postCompletionNotification(context: Context, location: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "I.COM APK Downloads",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("I.COM.apk Ready")
            .setContentText("Saved to $location")
            .setAutoCancel(true)
            .build()
        nm.notify(1042, notification)
    }
}
