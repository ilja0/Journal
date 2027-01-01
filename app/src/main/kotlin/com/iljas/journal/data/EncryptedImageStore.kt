package com.iljas.journal.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import com.iljas.journal.security.CryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max

/**
 * Stores user photos compressed and encrypted with AES-256-GCM inside private app storage.
 * No external storage permissions required.
 */
class EncryptedImageStore(private val context: Context) {

  private val imagesDir = File(context.filesDir, "enc_images").apply { mkdirs() }

  private val memoryCache = object : LruCache<String, Bitmap>(
    ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceAtLeast(4 * 1024),
  ) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
  }

  suspend fun saveEncryptedImage(uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
      val bitmap = decodeDownsampledBitmap(uri, maxDimension = 1600) ?: return@withContext null
      val jpegOut = ByteArrayOutputStream()
      bitmap.compress(Bitmap.CompressFormat.JPEG, 86, jpegOut)
      val encrypted = CryptoManager.encrypt(jpegOut.toByteArray())

      val imageId = UUID.randomUUID().toString()
      val target = File(imagesDir, "$imageId.enc")
      val tmp = File(imagesDir, "$imageId.tmp")
      tmp.writeBytes(encrypted)
      if (!tmp.renameTo(target)) {
        target.writeBytes(encrypted)
        tmp.delete()
      }
      memoryCache.put(imageId, bitmap)
      imageId
    }.getOrNull()
  }

  suspend fun loadDecryptedBitmap(imageId: String): Bitmap? = withContext(Dispatchers.IO) {
    memoryCache.get(imageId)?.let { return@withContext it }
    runCatching {
      val file = File(imagesDir, "$imageId.enc")
      if (!file.exists()) return@withContext null
      val decrypted = CryptoManager.decrypt(file.readBytes())
      val bitmap = BitmapFactory.decodeByteArray(decrypted, 0, decrypted.size)
      if (bitmap != null) {
        memoryCache.put(imageId, bitmap)
      }
      bitmap
    }.getOrNull()
  }

  fun deleteImage(imageId: String) {
    memoryCache.remove(imageId)
    runCatching {
      File(imagesDir, "$imageId.enc").delete()
    }
  }

  private fun decodeDownsampledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { input ->
      BitmapFactory.decodeStream(input, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    val longest = max(bounds.outWidth, bounds.outHeight)
    while (longest / sampleSize > maxDimension * 2) {
      sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val raw = resolver.openInputStream(uri)?.use { input ->
      BitmapFactory.decodeStream(input, null, decodeOpts)
    } ?: return null

    val currentLongest = max(raw.width, raw.height)
    val sized = if (currentLongest <= maxDimension) {
      raw
    } else {
      val scale = maxDimension.toFloat() / currentLongest.toFloat()
      val scaledW = (raw.width * scale).toInt().coerceAtLeast(1)
      val scaledH = (raw.height * scale).toInt().coerceAtLeast(1)
      val scaled = Bitmap.createScaledBitmap(raw, scaledW, scaledH, true)
      if (scaled != raw) raw.recycle()
      scaled
    }

    return applyExifOrientation(uri, sized)
  }

  private fun applyExifOrientation(uri: Uri, bitmap: Bitmap): Bitmap {
    val orientation = runCatching {
      context.contentResolver.openInputStream(uri)?.use { input ->
        ExifInterface(input).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }

    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated != bitmap) bitmap.recycle()
    return rotated
  }
}
