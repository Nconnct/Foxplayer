package com.example.data.scanner

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "VideoFrameThumbnailer"

class VideoFrameThumbnailer(private val context: Context) {

    private val thumbDir: File by lazy {
        File(context.cacheDir, "video_thumbs").apply { mkdirs() }
    }

    /**
     * Extracts a real 16:9 frame from a local SAF/file video URI so episodes and unindexed clips
     * display authentic scene stills rather than synthetic placeholders.
     */
    suspend fun getOrExtractFrameUri(
        sourceUri: String,
        cacheKey: String
    ): String? = withContext(Dispatchers.IO) {
        if (sourceUri.isBlank()) return@withContext null
        // Remote HTTP/RTSP streams are slow/blocked for synchronous MediaMetadataRetriever in scans
        if (!sourceUri.startsWith("content://") && !sourceUri.startsWith("file://")) {
            return@withContext null
        }

        val safeName = cacheKey.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".jpg"
        val outFile = File(thumbDir, safeName)
        if (outFile.exists() && outFile.length() > 1024L) {
            return@withContext "file://${outFile.absolutePath}"
        }

        val retriever = MediaMetadataRetriever()
        try {
            val uri = Uri.parse(sourceUri)
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L) ?: 0L

            // Sample at ~18% into the video (skipping studio logos/black frames), or 8s fallback
            val sampleTimeUs = if (durationMs > 15_000L) {
                (durationMs * 180L).coerceAtMost(180_000_000L)
            } else {
                minOf(3_000_000L, durationMs * 500L)
            }

            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    sampleTimeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    720,
                    405
                )
            } else {
                retriever.getFrameAtTime(sampleTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } ?: retriever.frameAtTime

            if (bitmap != null) {
                val scaled = downscaleIfNeeded(bitmap, maxWidth = 720)
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                }
                if (scaled !== bitmap) scaled.recycle()
                bitmap.recycle()
                if (outFile.exists() && outFile.length() > 512L) {
                    return@withContext "file://${outFile.absolutePath}"
                }
            }
            null
        } catch (e: Exception) {
            Log.d(TAG, "Frame extraction skipped for $cacheKey: ${e.message}")
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxWidth: Int): Bitmap {
        if (bitmap.width <= maxWidth) return bitmap
        val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
        val targetHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, maxWidth, targetHeight, true)
    }
}
