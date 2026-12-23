package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

object MediaImageHelper {

    private val decodedBitmapCache = object : LruCache<String, ImageBitmap>(64) {}

    suspend fun encodeUriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720,
        maxBytes: Int = 160_000
    ): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val srcW = boundsOptions.outWidth
            val srcH = boundsOptions.outHeight
            if (srcW <= 0 || srcH <= 0) return@withContext null

            var sampleSize = 1
            while (max(srcW / sampleSize, srcH / sampleSize) > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val longest = max(decoded.width, decoded.height)
            val scaled = if (longest > maxDimension) {
                val ratio = maxDimension.toFloat() / longest.toFloat()
                val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            var compressedBytes: ByteArray? = null
            for (quality in intArrayOf(82, 68, 54, 40, 28)) {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val candidate = out.toByteArray()
                compressedBytes = candidate
                if (candidate.size <= maxBytes) break
            }
            scaled.recycle()

            val finalBytes = compressedBytes ?: return@withContext null
            if (finalBytes.size > maxBytes + 20_000) return@withContext null
            Base64.encodeToString(finalBytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64ToImageBitmap(rawBase64: String?): ImageBitmap? {
        if (rawBase64.isNullOrBlank()) return null
        val cacheKey = "${rawBase64.length}:${rawBase64.hashCode()}"
        decodedBitmapCache.get(cacheKey)?.let { return it }
        return try {
            val clean = rawBase64.substringAfter("base64,", rawBase64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()?.also { bmp ->
                decodedBitmapCache.put(cacheKey, bmp)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveBase64ImageToGallery(
        context: Context,
        rawBase64: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val clean = rawBase64.substringAfter("base64,", rawBase64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            if (bytes.isEmpty()) return@withContext false

            val fileName = "Bolio_${System.currentTimeMillis()}.jpg"
            val resolver = context.contentResolver

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Bolio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                val wrote = resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                    true
                } ?: false
                if (!wrote) {
                    resolver.delete(uri, null, null)
                    return@withContext false
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                    "Bolio"
                )
                if (!dir.exists() && !dir.mkdirs()) return@withContext false
                val file = File(dir, fileName)
                file.outputStream().use { out ->
                    out.write(bytes)
                    out.flush()
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(file.absolutePath),
                    arrayOf("image/jpeg"),
                    null
                )
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
