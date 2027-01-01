package com.iljas.journal.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

enum class ApkInstallOutcome {
  INSTALLER_LAUNCHED,
  PERMISSION_SETTINGS_OPENED,
}

object ApkSelfUpdater {

  suspend fun downloadApk(
    context: Context,
    downloadUrl: String,
    onProgress: (Float) -> Unit,
  ): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
      val targetFile = File(updatesDir, "journal-update.apk")
      val tmpFile = File(updatesDir, "journal-update.apk.tmp")

      var currentUrl = downloadUrl
      var redirects = 0
      var connection: HttpURLConnection

      while (true) {
        connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
          instanceFollowRedirects = true
          connectTimeout = 15_000
          readTimeout = 30_000
          setRequestProperty("User-Agent", "Journal-Android")
        }
        val code = connection.responseCode
        if (code in 300..399 && redirects < 5) {
          val location = connection.getHeaderField("Location")
            ?: error("Redirect ohne Ziel-URL")
          connection.disconnect()
          currentUrl = location
          redirects++
        } else {
          break
        }
      }

      try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
          error("Download fehlgeschlagen (HTTP ${connection.responseCode})")
        }
        val totalBytes = connection.contentLengthLong
        connection.inputStream.use { input ->
          FileOutputStream(tmpFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
              output.write(buffer, 0, read)
              downloaded += read
              if (totalBytes > 0L) {
                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
              }
            }
          }
        }
        onProgress(1f)
      } finally {
        connection.disconnect()
      }

      if (targetFile.exists()) targetFile.delete()
      if (!tmpFile.renameTo(targetFile)) {
        tmpFile.copyTo(targetFile, overwrite = true)
        tmpFile.delete()
      }
      targetFile
    }
  }

  fun launchInstaller(context: Context, apkFile: File): ApkInstallOutcome {
    if (!context.packageManager.canRequestPackageInstalls()) {
      val settingsIntent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(settingsIntent)
      return ApkInstallOutcome.PERMISSION_SETTINGS_OPENED
    }

    val apkUri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      apkFile,
    )
    val installIntent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(apkUri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(installIntent)
    return ApkInstallOutcome.INSTALLER_LAUNCHED
  }
}
