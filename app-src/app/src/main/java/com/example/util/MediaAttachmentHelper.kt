package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class EncodedFileAttachment(
    val base64: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long
)

data class EncodedVideoAttachment(
    val base64: String,
    val mimeType: String,
    val sizeBytes: Long
)

sealed interface MediaEncodeResult<out T> {
    data class Success<T>(val data: T) : MediaEncodeResult<T>
    data class TooLarge(val sizeBytes: Long, val maxBytes: Long) : MediaEncodeResult<Nothing>
    data object Failed : MediaEncodeResult<Nothing>
}

object MediaAttachmentHelper {
    const val MAX_FILE_BYTES = 185_000L
    const val MAX_VIDEO_BYTES = 200_000L

    suspend fun encodeFileUri(
        context: Context,
        uri: Uri,
        maxBytes: Long = MAX_FILE_BYTES
    ): MediaEncodeResult<EncodedFileAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.take(120) ?: "application/octet-stream"
            var fileName = "attachment"
            var reportedSize = -1L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { fileName = it }
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        reportedSize = cursor.getLong(sizeIdx)
                    }
                }
            }
            if (reportedSize > maxBytes) {
                return@withContext MediaEncodeResult.TooLarge(reportedSize, maxBytes)
            }
            val bytes = resolver.openInputStream(uri)?.use { input ->
                readBytesWithLimit(input, maxBytes)
            } ?: return@withContext MediaEncodeResult.Failed
            if (bytes.size.toLong() > maxBytes) {
                return@withContext MediaEncodeResult.TooLarge(bytes.size.toLong(), maxBytes)
            }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            MediaEncodeResult.Success(
                EncodedFileAttachment(
                    base64 = b64,
                    fileName = fileName.take(140),
                    mimeType = mimeType,
                    sizeBytes = bytes.size.toLong()
                )
            )
        }.getOrElse { MediaEncodeResult.Failed }
    }

    suspend fun encodeVideoUri(
        context: Context,
        uri: Uri,
        maxBytes: Long = MAX_VIDEO_BYTES
    ): MediaEncodeResult<EncodedVideoAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.take(80) ?: "video/mp4"
            var reportedSize = -1L
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        reportedSize = cursor.getLong(sizeIdx)
                    }
                }
            }
            if (reportedSize > maxBytes) {
                return@withContext MediaEncodeResult.TooLarge(reportedSize, maxBytes)
            }
            val bytes = resolver.openInputStream(uri)?.use { input ->
                readBytesWithLimit(input, maxBytes)
            } ?: return@withContext MediaEncodeResult.Failed
            if (bytes.size.toLong() > maxBytes) {
                return@withContext MediaEncodeResult.TooLarge(bytes.size.toLong(), maxBytes)
            }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            MediaEncodeResult.Success(
                EncodedVideoAttachment(
                    base64 = b64,
                    mimeType = mimeType,
                    sizeBytes = bytes.size.toLong()
                )
            )
        }.getOrElse { MediaEncodeResult.Failed }
    }

    private fun readBytesWithLimit(input: java.io.InputStream, maxBytes: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                return ByteArray((maxBytes + 1L).toInt())
            }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    suspend fun writeBase64ToCacheFile(
        context: Context,
        cacheKey: String,
        fileName: String,
        base64: String
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "media").apply { mkdirs() }
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80).ifBlank { "file" }
            val file = File(dir, "${cacheKey.take(24)}_$safeName")
            if (!file.exists() || file.length() == 0L) {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                file.writeBytes(bytes)
            }
            file
        }.getOrNull()
    }

    fun openCachedFile(context: Context, file: File, mimeType: String?): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType?.takeIf { it.isNotBlank() } ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open file").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }

    suspend fun extractVideoThumbnail(
        context: Context,
        cacheKey: String,
        base64: String,
        mimeType: String?
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val ext = when {
            mimeType?.contains("webm") == true -> "webm"
            mimeType?.contains("3gpp") == true -> "3gp"
            else -> "mp4"
        }
        val file = writeBase64ToCacheFile(context, cacheKey, "video.$ext", base64) ?: return@withContext null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val bmp: Bitmap? = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            bmp?.asImageBitmap()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes <= 0L -> "File"
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
            else -> String.format("%.1f MB", bytes.toFloat() / (1024f * 1024f))
        }
    }
}
