package com.example.data.scanner

import androidx.media3.common.MimeTypes
import java.util.Locale

/**
 * Unified video container, codec, streaming manifest, and subtitle catalog used across
 * SAF local scanning, WebDAV/server indexing, Android file picker filters, and ExoPlayer playback.
 */
object VideoFormatCatalog {

    val SUPPORTED_VIDEO_EXTENSIONS: Set<String> = setOf(
        // Modern MP4 / Matroska / WebM / QuickTime
        "mp4", "m4v", "mkv", "mk3d", "webm", "mov", "qt",
        // Legacy & Desktop Containers
        "avi", "divx", "xvid", "flv", "f4v", "wmv", "asf", "rm", "rmvb",
        // MPEG Program & Transport Streams / Broadcast / Optical
        "mpg", "mpeg", "mpe", "mpv", "m2v", "vob", "ts", "m2ts", "mts", "trp", "tp", "mxf", "wtv", "dvr-ms",
        // Mobile & Open Containers
        "3gp", "3g2", "3gp2", "3gpp", "ogv", "ogg", "ogm",
        // Elementary Video Bitstreams
        "h264", "h265", "hevc", "av1", "vp8", "vp9",
        // Adaptive Streaming Manifests
        "m3u8", "mpd", "ism", "isml"
    )

    val SUPPORTED_VIDEO_MIME_PREFIXES_AND_TYPES: Set<String> = setOf(
        "application/x-matroska",
        "application/matroska",
        "application/ogg",
        "application/mp4",
        "application/vnd.apple.mpegurl",
        "application/x-mpegurl",
        "application/dash+xml",
        "application/vnd.ms-sstr+xml",
        "application/mxf"
    )

    /**
     * MIME filters passed to Android's OpenMultipleDocuments picker so MKV, AVI, TS, FLV,
     * WMV, RMVB, M3U8, and MPD files are never grayed out by OEM file managers.
     */
    val PICKER_MIME_TYPES: Array<String> = arrayOf(
        "video/*",
        "application/x-matroska",
        "application/ogg",
        "application/vnd.apple.mpegurl",
        "application/x-mpegurl",
        "application/dash+xml",
        "application/octet-stream"
    )

    fun isVideoFile(name: String, mime: String): Boolean {
        val lowerMime = mime.lowercase(Locale.ROOT)
        if (lowerMime.startsWith("video/")) return true
        if (lowerMime in SUPPORTED_VIDEO_MIME_PREFIXES_AND_TYPES) return true
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext in SUPPORTED_VIDEO_EXTENSIONS
    }

    fun isVideoExtension(extension: String): Boolean {
        return extension.lowercase(Locale.ROOT) in SUPPORTED_VIDEO_EXTENSIONS
    }

    /**
     * Explicit Media3 MIME hint for adaptive manifests & containers where HTTP URLs or
     * content URIs lack clear Content-Type headers.
     */
    fun resolveAdaptiveOrContainerMimeType(uriOrName: String): String? {
        val cleanPath = uriOrName.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        return when {
            cleanPath.endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
            cleanPath.endsWith(".mpd") -> MimeTypes.APPLICATION_MPD
            cleanPath.endsWith(".ism") || cleanPath.endsWith(".isml") -> MimeTypes.APPLICATION_SS
            cleanPath.startsWith("rtsp://") -> MimeTypes.APPLICATION_RTSP
            cleanPath.endsWith(".mkv") || cleanPath.endsWith(".mk3d") -> MimeTypes.VIDEO_MATROSKA
            cleanPath.endsWith(".webm") -> MimeTypes.VIDEO_WEBM
            cleanPath.endsWith(".mp4") || cleanPath.endsWith(".m4v") -> MimeTypes.VIDEO_MP4
            cleanPath.endsWith(".ts") || cleanPath.endsWith(".m2ts") || cleanPath.endsWith(".mts") -> MimeTypes.VIDEO_MP2T
            cleanPath.endsWith(".avi") || cleanPath.endsWith(".divx") || cleanPath.endsWith(".xvid") -> MimeTypes.VIDEO_AVI
            cleanPath.endsWith(".flv") || cleanPath.endsWith(".f4v") -> MimeTypes.VIDEO_FLV
            cleanPath.endsWith(".ogv") || cleanPath.endsWith(".ogg") || cleanPath.endsWith(".ogm") -> MimeTypes.VIDEO_OGG
            cleanPath.endsWith(".3gp") || cleanPath.endsWith(".3g2") -> MimeTypes.VIDEO_H263
            cleanPath.endsWith(".mpg") || cleanPath.endsWith(".mpeg") || cleanPath.endsWith(".vob") -> MimeTypes.VIDEO_MPEG
            else -> null
        }
    }

    fun resolveSubtitleMimeType(fileName: String): String {
        val lower = fileName.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            lower.endsWith(".ass") || lower.endsWith(".ssa") -> MimeTypes.TEXT_SSA
            lower.endsWith(".ttml") || lower.endsWith(".dfxp") || lower.endsWith(".xml") -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }
}
