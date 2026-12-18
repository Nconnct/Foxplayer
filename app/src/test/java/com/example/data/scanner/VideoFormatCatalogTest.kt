package com.example.data.scanner

import androidx.media3.common.MimeTypes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFormatCatalogTest {

    @Test
    fun isVideoFile_supportsContainersLegacyBroadcastAndAdaptiveManifests() {
        val supportedNames = listOf(
            "movie.mp4",
            "cinema.mkv",
            "3d_film.mk3d",
            "clip.webm",
            "iphone.mov",
            "legacy.avi",
            "divx_rip.divx",
            "flash.flv",
            "windows.wmv",
            "real.rmvb",
            "dvd.vob",
            "broadcast.ts",
            "bluray.m2ts",
            "camera.mts",
            "pro.mxf",
            "mobile.3gp",
            "theora.ogv",
            "stream.m3u8",
            "dash.mpd",
            "smooth.ism"
        )
        supportedNames.forEach { fileName ->
            assertTrue("Expected $fileName to be recognized as video", VideoFormatCatalog.isVideoFile(fileName, "application/octet-stream"))
        }

        assertFalse(VideoFormatCatalog.isVideoFile("poster.jpg", "image/jpeg"))
        assertFalse(VideoFormatCatalog.isVideoFile("subtitles.srt", "application/x-subrip"))
        assertTrue(VideoFormatCatalog.isVideoFile("no_extension", "video/mp4"))
        assertTrue(VideoFormatCatalog.isVideoFile("playlist", "application/vnd.apple.mpegurl"))
    }

    @Test
    fun resolveAdaptiveOrContainerMimeType_returnsExpectedMedia3Hints() {
        assertEquals(MimeTypes.APPLICATION_M3U8, VideoFormatCatalog.resolveAdaptiveOrContainerMimeType("https://cdn.example.com/live/master.m3u8?token=abc"))
        assertEquals(MimeTypes.APPLICATION_MPD, VideoFormatCatalog.resolveAdaptiveOrContainerMimeType("https://cdn.example.com/vod/manifest.mpd"))
        assertEquals(MimeTypes.APPLICATION_SS, VideoFormatCatalog.resolveAdaptiveOrContainerMimeType("https://cdn.example.com/stream.isml"))
        assertEquals(MimeTypes.APPLICATION_RTSP, VideoFormatCatalog.resolveAdaptiveOrContainerMimeType("rtsp://192.168.1.50:554/stream1"))
        assertEquals(MimeTypes.VIDEO_MATROSKA, VideoFormatCatalog.resolveAdaptiveOrContainerMimeType("Movie.2024.2160p.mkv"))
        assertEquals(MimeTypes.VIDEO_MP2T, VideoFormatCatalog.resolveAdaptiveOrContainerMimeType("capture.m2ts"))
        assertEquals(MimeTypes.VIDEO_AVI, VideoFormatCatalog.resolveAdaptiveOrContainerMimeType("classic.avi"))
        assertNull(VideoFormatCatalog.resolveAdaptiveOrContainerMimeType("content://media/external/video/1234"))
    }

    @Test
    fun resolveSubtitleMimeType_handlesSrtVttAssSsaAndTtml() {
        assertEquals(MimeTypes.APPLICATION_SUBRIP, VideoFormatCatalog.resolveSubtitleMimeType("movie.en.srt"))
        assertEquals(MimeTypes.TEXT_VTT, VideoFormatCatalog.resolveSubtitleMimeType("movie.vtt"))
        assertEquals(MimeTypes.TEXT_SSA, VideoFormatCatalog.resolveSubtitleMimeType("anime.ass"))
        assertEquals(MimeTypes.TEXT_SSA, VideoFormatCatalog.resolveSubtitleMimeType("anime.ssa"))
        assertEquals(MimeTypes.APPLICATION_TTML, VideoFormatCatalog.resolveSubtitleMimeType("captions.ttml"))
    }
}
