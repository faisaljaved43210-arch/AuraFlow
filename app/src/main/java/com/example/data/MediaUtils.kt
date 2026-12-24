package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object MediaUtils {
    private const val MAX_SOURCE_IMAGE_BYTES = 12L * 1024L * 1024L // 12 MB source validation
    private const val MAX_SOURCE_VIDEO_BYTES = 50L * 1024L * 1024L // 50 MB source validation
    private val ALLOWED_IMAGE_MIMES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    private val ALLOWED_VIDEO_MIMES = setOf("video/mp4", "video/webm", "video/quicktime", "video/3gpp")

    // In-memory LRU cache for Base64 data URIs so LazyColumn & VerticalPager scroll smoothly
    private val bitmapCache = object : LruCache<Int, ImageBitmap>(48) {}

    fun getCachedDataUri(dataUri: String, dataSaver: Boolean = false): ImageBitmap? {
        if (!dataUri.startsWith("data:image")) return null
        val key = dataUri.hashCode() * 31 + (if (dataSaver) 1 else 0)
        return bitmapCache.get(key)
    }

    suspend fun decodeDataUriAsync(dataUri: String, dataSaver: Boolean = false): ImageBitmap? {
        getCachedDataUri(dataUri, dataSaver)?.let { return it }
        return withContext(Dispatchers.Default) {
            decodeDataUri(dataUri, dataSaver)
        }
    }

    fun decodeDataUri(dataUri: String, dataSaver: Boolean = false): ImageBitmap? {
        if (!dataUri.startsWith("data:image")) return null
        val key = dataUri.hashCode() * 31 + (if (dataSaver) 1 else 0)
        bitmapCache.get(key)?.let { return it }
        return try {
            val commaIndex = dataUri.indexOf(',')
            if (commaIndex == -1) return null
            val bytes = Base64.decode(dataUri.substring(commaIndex + 1), Base64.DEFAULT)
            val opts = BitmapFactory.Options().apply {
                if (dataSaver) inSampleSize = 2
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
            val img = bmp.asImageBitmap()
            bitmapCache.put(key, img)
            img
        } catch (_: Exception) {
            null
        }
    }

    suspend fun prepareImageDraft(
        context: Context,
        uri: Uri,
        highQuality: Boolean = false,
        maxDimension: Int = if (highQuality) 1080 else 760,
        maxBase64Chars: Int = if (highQuality) 320_000 else 190_000,
    ): Result<MediaDraft> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri)?.lowercase().orEmpty()
            if (mime.isNotBlank() && mime !in ALLOWED_IMAGE_MIMES) {
                return@withContext Result.failure(
                    IllegalArgumentException("Unsupported image format ($mime). Choose JPG, PNG, or WEBP.")
                )
            }
            val size = queryFileSize(context, uri)
            if (size > MAX_SOURCE_IMAGE_BYTES) {
                return@withContext Result.failure(
                    IllegalArgumentException("Image exceeds 12 MB limit. Please select a smaller photo.")
                )
            }

            val encoded = compressUriToDataUri(context, uri, maxDimension, maxBase64Chars)
                ?: return@withContext Result.failure(IllegalArgumentException("Could not read selected image."))

            Result.success(
                MediaDraft(
                    mediaType = "photo",
                    previewUri = uri.toString(),
                    encodedMediaData = encoded,
                    fileSizeBytes = size,
                    mimeType = mime.ifBlank { "image/jpeg" },
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Failed to process photo."))
        }
    }

    suspend fun prepareAvatarDataUri(context: Context, uri: Uri): Result<String> =
        prepareImageDraft(context, uri, maxDimension = 280, maxBase64Chars = 90_000)
            .map { it.encodedMediaData }

    suspend fun prepareCoverDataUri(context: Context, uri: Uri): Result<String> =
        prepareImageDraft(context, uri, maxDimension = 900, maxBase64Chars = 180_000)
            .map { it.encodedMediaData }

    suspend fun prepareVideoDraft(context: Context, uri: Uri): Result<MediaDraft> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri)?.lowercase().orEmpty()
                if (mime.isNotBlank() && mime !in ALLOWED_VIDEO_MIMES) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Unsupported video format ($mime). Choose MP4, WEBM, or MOV.")
                    )
                }
                val size = queryFileSize(context, uri)
                if (size > MAX_SOURCE_VIDEO_BYTES) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Video exceeds 50 MB limit. Trim or pick a shorter clip.")
                    )
                }

                // Copy clip into app-private storage so local preview stays playable
                val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
                val ext = when {
                    mime.contains("webm") -> "webm"
                    mime.contains("quicktime") -> "mov"
                    else -> "mp4"
                }
                val outFile = File(mediaDir, "aura_${UUID.randomUUID()}.$ext")
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                } ?: return@withContext Result.failure(IllegalArgumentException("Could not read selected video."))

                // Extract a real thumbnail frame for cross-device grid & feed previews
                val thumbData = extractVideoThumbnail(outFile.absolutePath)

                Result.success(
                    MediaDraft(
                        mediaType = "video",
                        previewUri = Uri.fromFile(outFile).toString(),
                        encodedMediaData = Uri.fromFile(outFile).toString(),
                        thumbnailData = thumbData,
                        fileSizeBytes = outFile.length(),
                        mimeType = mime.ifBlank { "video/mp4" },
                        isLocalOnlyVideo = true,
                    )
                )
            } catch (e: Exception) {
                Result.failure(IllegalArgumentException(e.localizedMessage ?: "Failed to process video."))
            }
        }

    fun isValidMediaUrl(url: String, mediaType: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://")) return false
        if (trimmed.length > 1000) return false
        return if (mediaType == "video") {
            true
        } else {
            true
        }
    }

    private fun compressUriToDataUri(
        context: Context,
        uri: Uri,
        maxDimension: Int,
        maxBase64Chars: Int,
    ): String? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        while (max(boundsOpts.outWidth / sampleSize, boundsOpts.outHeight / sampleSize) > maxDimension * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val scale = maxDimension.toFloat() / max(rawBitmap.width, rawBitmap.height).toFloat()
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                rawBitmap,
                (rawBitmap.width * scale).roundToInt().coerceAtLeast(1),
                (rawBitmap.height * scale).roundToInt().coerceAtLeast(1),
                true,
            )
        } else {
            rawBitmap
        }
        return encodeBitmapUnderBudget(scaled, maxBase64Chars)
    }

    private fun extractVideoThumbnail(path: String): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
                ?: return null
            val maxEdge = 640f
            val scale = maxEdge / max(frame.width, frame.height).toFloat()
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    frame,
                    (frame.width * scale).roundToInt().coerceAtLeast(1),
                    (frame.height * scale).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else frame
            encodeBitmapUnderBudget(scaled, 180_000)
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun encodeBitmapUnderBudget(bitmap: Bitmap, maxBase64Chars: Int): String {
        val qualities = listOf(80, 68, 56, 44, 32, 24)
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, q, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            val uri = "data:image/jpeg;base64,$b64"
            if (uri.length <= maxBase64Chars) return uri
        }
        // Final fallback downscale if still over budget
        val tiny = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * 0.6f).roundToInt().coerceAtLeast(1),
            (bitmap.height * 0.6f).roundToInt().coerceAtLeast(1),
            true,
        )
        val out = ByteArrayOutputStream()
        tiny.compress(Bitmap.CompressFormat.JPEG, 35, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx != -1 && cursor.moveToFirst()) cursor.getLong(idx) else 0L
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
