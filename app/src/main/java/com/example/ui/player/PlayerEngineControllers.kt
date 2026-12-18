package com.example.ui.player

import android.content.Context
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.ColorMatrix
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import com.example.data.local.DecoderMode
import com.example.data.local.PictureColorProfile
import com.example.data.local.PictureQualityMode
import kotlin.math.roundToInt

val EQ_BAND_LABELS = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

/**
 * Converts a 100%..300% user-facing volume boost slider value into Android LoudnessEnhancer gain in millibels.
 * 100% -> 0 mB (0 dB), 200% -> 1000 mB (+10 dB), 300% -> 2000 mB (+20 dB).
 */
fun computeLoudnessGainMb(boostPercent: Int): Int {
    val clamped = boostPercent.coerceIn(100, 300)
    return (clamped - 100) * 10
}

/**
 * Heuristic + Media3 capability check for classifying hardware vs software MediaCodec implementations.
 */
fun isSoftwareCodecDescriptor(
    codecName: String,
    hardwareAcceleratedFlag: Boolean,
    softwareOnlyFlag: Boolean
): Boolean {
    if (softwareOnlyFlag) return true
    if (hardwareAcceleratedFlag) return false
    val lower = codecName.lowercase()
    return lower.startsWith("c2.android.") ||
        lower.startsWith("omx.google.") ||
        lower.contains(".sw.") ||
        lower.contains("ffmpeg")
}

/**
 * Pure sorting helper prioritizing either Hardware or Software decoders while preserving fallback options.
 */
fun <T> prioritizeCodecList(
    codecs: List<T>,
    mode: DecoderMode,
    hardwareAccelerationEnabled: Boolean,
    isSoftware: (T) -> Boolean
): List<T> {
    if (codecs.size <= 1) return codecs
    val effectiveMode = when {
        !hardwareAccelerationEnabled -> DecoderMode.SW
        else -> mode
    }
    return when (effectiveMode) {
        DecoderMode.AUTO, DecoderMode.HW -> codecs.sortedBy { if (isSoftware(it)) 1 else 0 }
        DecoderMode.SW -> codecs.sortedBy { if (isSoftware(it)) 0 else 1 }
    }
}

@OptIn(UnstableApi::class)
fun buildFoxMediaCodecSelector(
    decoderMode: DecoderMode,
    hardwareAccelerationEnabled: Boolean
): MediaCodecSelector {
    val baseSelector = MediaCodecSelector.DEFAULT
    return MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
        val raw = baseSelector.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
        prioritizeCodecList(
            codecs = raw,
            mode = decoderMode,
            hardwareAccelerationEnabled = hardwareAccelerationEnabled,
            isSoftware = { info: MediaCodecInfo ->
                isSoftwareCodecDescriptor(
                    codecName = info.name,
                    hardwareAcceleratedFlag = info.hardwareAccelerated,
                    softwareOnlyFlag = info.softwareOnly
                )
            }
        )
    }
}

@OptIn(UnstableApi::class)
fun buildFoxRenderersFactory(
    context: Context,
    decoderMode: DecoderMode,
    hardwareAccelerationEnabled: Boolean,
    highQualityAudio: Boolean
): DefaultRenderersFactory {
    val effectiveMode = if (!hardwareAccelerationEnabled) DecoderMode.SW else decoderMode
    val extensionMode = when (effectiveMode) {
        DecoderMode.SW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
        DecoderMode.HW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
        DecoderMode.AUTO -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
    }
    return DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)
        .setExtensionRendererMode(extensionMode)
        .setMediaCodecSelector(buildFoxMediaCodecSelector(decoderMode, hardwareAccelerationEnabled))
        .setEnableAudioFloatOutput(highQualityAudio)
}

@OptIn(UnstableApi::class)
fun buildFoxLoadControl(qualityMode: PictureQualityMode): DefaultLoadControl {
    return when (qualityMode) {
        PictureQualityMode.MAXIMUM -> DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                20_000, // minBufferMs
                90_000, // maxBufferMs for high-bitrate 4K/HDR playback
                2_000,  // bufferForPlaybackMs
                4_500   // bufferForPlaybackAfterRebufferMs
            )
            .build()
        PictureQualityMode.HIGH -> DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 1_500, 3_500)
            .build()
        PictureQualityMode.STANDARD -> DefaultLoadControl.Builder()
            .setBufferDurationsMs(10_000, 35_000, 1_000, 2_500)
            .build()
    }
}

@OptIn(UnstableApi::class)
fun applyPictureQualityTrackParameters(
    player: Player,
    qualityMode: PictureQualityMode
) {
    val builder = player.trackSelectionParameters.buildUpon()
    when (qualityMode) {
        PictureQualityMode.MAXIMUM -> {
            builder
                .clearVideoSizeConstraints()
                .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
                .setMaxVideoBitrate(Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(true)
                .setPreferredVideoMimeTypes(
                    MimeTypes.VIDEO_DOLBY_VISION,
                    MimeTypes.VIDEO_AV1,
                    MimeTypes.VIDEO_H265,
                    MimeTypes.VIDEO_VP9,
                    MimeTypes.VIDEO_H264
                )
        }
        PictureQualityMode.HIGH -> {
            builder
                .setMaxVideoSize(2560, 1440)
                .setMaxVideoBitrate(Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(false)
                .setPreferredVideoMimeTypes()
        }
        PictureQualityMode.STANDARD -> {
            builder
                .setMaxVideoSize(1920, 1080)
                .setMaxVideoBitrate(12_000_000)
                .setForceHighestSupportedBitrate(false)
                .setPreferredVideoMimeTypes()
        }
    }
    player.trackSelectionParameters = builder.build()
}

/**
 * Pure band mapping from 5 UI equalizer bands (60Hz..14kHz in mB) to arbitrary device HAL band counts.
 */
fun mapUiBandsToHardwareBands(
    uiBandsMb: List<Int>,
    hwBandCount: Int,
    minLevelMb: Int,
    maxLevelMb: Int
): List<Short> {
    if (hwBandCount <= 0) return emptyList()
    val safeUi = if (uiBandsMb.size == 5) uiBandsMb else listOf(0, 0, 0, 0, 0)
    return List(hwBandCount) { hwIdx ->
        val pos = if (hwBandCount == 1) 2f else (hwIdx.toFloat() / (hwBandCount - 1).toFloat()) * 4f
        val lo = pos.toInt().coerceIn(0, 4)
        val hi = (lo + 1).coerceIn(0, 4)
        val frac = pos - lo
        val interp = safeUi[lo] + (safeUi[hi] - safeUi[lo]) * frac
        interp.roundToInt().coerceIn(minLevelMb, maxLevelMb).toShort()
    }
}

/**
 * Manages live Android audio DSP effects (Equalizer + LoudnessEnhancer up to +20dB / 300%)
 * bound cleanly to ExoPlayer's active audioSessionId.
 */
class PlayerAudioDspController {
    private var attachedSessionId: Int = -1
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null

    fun sync(
        audioSessionId: Int,
        volumeBoostPercent: Int,
        equalizerEnabled: Boolean,
        equalizerBandsMb: List<Int>
    ) {
        if (audioSessionId <= 0) {
            release()
            return
        }

        if (attachedSessionId != audioSessionId) {
            release()
            attachedSessionId = audioSessionId
            runCatching {
                loudnessEnhancer = LoudnessEnhancer(audioSessionId)
            }
            runCatching {
                equalizer = Equalizer(0, audioSessionId)
            }
        }

        val targetGainMb = computeLoudnessGainMb(volumeBoostPercent)
        runCatching {
            loudnessEnhancer?.apply {
                setTargetGain(targetGainMb)
                enabled = targetGainMb > 0
            }
        }

        runCatching {
            equalizer?.let { eq ->
                val range = eq.bandLevelRange
                val minLvl = range.getOrNull(0)?.toInt() ?: -1500
                val maxLvl = range.getOrNull(1)?.toInt() ?: 1500
                val count = eq.numberOfBands.toInt().coerceAtLeast(0)
                val mapped = mapUiBandsToHardwareBands(equalizerBandsMb, count, minLvl, maxLvl)
                mapped.forEachIndexed { idx, lvl ->
                    eq.setBandLevel(idx.toShort(), lvl)
                }
                eq.enabled = equalizerEnabled
            }
        }
    }

    fun release() {
        runCatching { loudnessEnhancer?.release() }
        runCatching { equalizer?.release() }
        loudnessEnhancer = null
        equalizer = null
        attachedSessionId = -1
    }
}

fun buildPictureColorMatrix(profile: PictureColorProfile): ColorMatrix? {
    return when (profile) {
        PictureColorProfile.ORIGINAL -> null
        PictureColorProfile.CINEMA -> ColorMatrix().apply {
            // Subtle warm filmic contrast + slight saturation boost
            setToSaturation(1.12f)
            val c = 1.07f
            val t = (1f - c) * 127.5f
            val contrast = ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t + 3f,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t - 3f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            timesAssign(contrast)
        }
        PictureColorProfile.VIVID -> ColorMatrix().apply {
            setToSaturation(1.26f)
            val c = 1.12f
            val t = (1f - c) * 127.5f
            val contrast = ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            timesAssign(contrast)
        }
        PictureColorProfile.CRISP -> ColorMatrix().apply {
            setToSaturation(1.06f)
            val c = 1.18f
            val t = (1f - c) * 127.5f
            val contrast = ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            timesAssign(contrast)
        }
    }
}
