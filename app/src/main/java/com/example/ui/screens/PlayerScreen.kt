package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.provider.OpenableColumns
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CropFree
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.compose.ContentFrame
import com.example.data.local.DecoderMode
import com.example.data.local.EqualizerPreset
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.PictureColorProfile
import com.example.data.local.PictureQualityMode
import com.example.data.local.SubtitleColorChoice
import com.example.data.local.SubtitleFontChoice
import com.example.data.local.UserSettings
import com.example.data.scanner.VideoFormatCatalog
import com.example.ui.player.PlayerAudioDspController
import com.example.ui.player.applyPictureQualityTrackParameters
import com.example.ui.player.buildFoxLoadControl
import com.example.ui.player.buildFoxRenderersFactory
import com.example.ui.components.AutoPlayNextGlassCard
import com.example.ui.components.DoubleTapSeekGlassBadge
import com.example.ui.components.GlassGroupIconButton
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassShadeSurface
import com.example.ui.components.GlassStatusClockBatteryPill
import com.example.ui.components.HoldSpeedGlassPill
import com.example.ui.components.VerticalGlassMeter
import com.example.ui.theme.AiSparkEmerald
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.subtitleFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class PlayerSheet {
    NONE,
    SPEED,
    AUDIO,
    SUBTITLES,
    EPISODES,
    TOOLS
}

private enum class FitMode(val key: String, val label: String, val scale: ContentScale, val fixedRatio: Float?) {
    FIT("FIT", "Fit", ContentScale.Fit, null),
    FILL("ZOOM", "Zoom", ContentScale.Crop, null),
    STRETCH("STRETCH", "Stretch", ContentScale.FillBounds, null),
    RATIO_16_9("16_9", "16:9", ContentScale.FillBounds, 16f / 9f),
    RATIO_21_9("21_9", "21:9", ContentScale.FillBounds, 21f / 9f)
}

private enum class GestureHudType {
    NONE, BRIGHTNESS, VOLUME, SEEK
}

private data class VideoBookmark(
    val positionMs: Long,
    val label: String
)

@androidx.annotation.OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    mediaItem: MediaItemWithFiles?,
    overrideFileUri: String?,
    prevEpisodeId: Long?,
    nextEpisodeId: Long?,
    seriesEpisodes: List<MediaItemWithFiles>,
    authHeaders: Map<String, String>,
    settings: UserSettings,
    onBack: () -> Unit,
    onPlayEpisodeId: (Long) -> Unit,
    onSaveProgress: (Long, Long, Long) -> Unit,
    onUpdateSubtitleFont: (SubtitleFontChoice) -> Unit,
    onUpdateSubtitleSize: (Float) -> Unit,
    onUpdateSubtitleColor: (SubtitleColorChoice) -> Unit,
    onUpdateSubtitleAlpha: (Float) -> Unit,
    onUpdateHoldSpeed: (Float) -> Unit,
    onUpdateSeekStepSeconds: (Int) -> Unit,
    onUpdateAutoNext: (Boolean) -> Unit,
    onUpdateDecoderMode: (DecoderMode) -> Unit,
    onUpdateHardwareAcceleration: (Boolean) -> Unit,
    onUpdatePictureQualityMode: (PictureQualityMode) -> Unit,
    onUpdatePictureColorProfile: (PictureColorProfile) -> Unit,
    onUpdateVolumeBoostPercent: (Int) -> Unit,
    onUpdateEqualizerEnabled: (Boolean) -> Unit,
    onUpdateEqualizerPreset: (EqualizerPreset) -> Unit,
    onUpdateEqualizerBand: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current

    val httpDataSourceFactory = remember {
        DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("FoxPlayer/1.0")
    }

    var pendingResumePositionMs by remember(mediaItem?.item?.id, overrideFileUri) { mutableLongStateOf(-1L) }
    var activeVideoDecoderName by remember { mutableStateOf<String?>(null) }

    val decoderEngineKey = remember(settings.decoderMode, settings.hardwareAccelerationEnabled) {
        Pair(settings.decoderMode, settings.hardwareAccelerationEnabled)
    }

    val player = remember(context, decoderEngineKey) {
        val dataSourceFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(true)
        val renderersFactory = buildFoxRenderersFactory(
            context = context,
            decoderMode = settings.decoderMode,
            hardwareAccelerationEnabled = settings.hardwareAccelerationEnabled,
            highQualityAudio = settings.pictureQualityMode == PictureQualityMode.MAXIMUM
        )
        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory))
            .setLoadControl(buildFoxLoadControl(settings.pictureQualityMode))
            .build()
    }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedPct by remember { mutableFloatStateOf(0f) }
    var playbackSpeed by remember { mutableFloatStateOf(settings.defaultPlaybackSpeed) }
    var fitMode by remember(settings.defaultAspectMode) {
        mutableStateOf(FitMode.entries.firstOrNull { it.key == settings.defaultAspectMode } ?: FitMode.FIT)
    }

    // Visual & Popular Player Feature States
    var isLocked by remember { mutableStateOf(false) }
    var isPortraitMode by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(PlayerSheet.NONE) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var subtitleLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var externalSubtitleUri by remember { mutableStateOf<Uri?>(null) }
    var externalSubtitleName by remember { mutableStateOf<String?>(null) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var clockLabel by remember { mutableStateOf("") }
    var batteryPct by remember { mutableIntStateOf(-1) }
    var batteryCharging by remember { mutableStateOf(false) }

    // Tap-and-Hold 2.0x / 1.5x Speed Boost State
    var isHoldSpeedActive by remember { mutableStateOf(false) }
    var holdSpeedDisplay by remember { mutableFloatStateOf(settings.holdPlaybackSpeed) }

    // Pinch-to-Zoom & Mirror Flip & Night Comfort Tint
    var pinchScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var isMirrored by remember { mutableStateOf(false) }
    var nightFilterLevel by remember { mutableIntStateOf(0) } // 0=Off, 1=Warm Eye Care, 2=Late Night Dim

    // Audio Mute, Volume Boost (100%..300%) & 5-Band Equalizer
    var isMuted by remember { mutableStateOf(false) }
    var audioSessionId by remember { mutableIntStateOf(C.AUDIO_SESSION_ID_UNSET) }
    val audioDspController = remember { PlayerAudioDspController() }

    // Repeat One / A-B Loop / Sleep Timer / Bookmarks / Auto-Next Countdown
    var repeatOne by remember { mutableStateOf(false) }
    var loopPointAMs by remember { mutableStateOf<Long?>(null) }
    var loopPointBMs by remember { mutableStateOf<Long?>(null) }
    var sleepTimerRemainingSec by remember { mutableIntStateOf(0) }
    var sleepAtVideoEnd by remember { mutableStateOf(false) }
    var bookmarks by remember(mediaItem?.item?.id) { mutableStateOf<List<VideoBookmark>>(emptyList()) }
    var autoNextCountdown by remember { mutableIntStateOf(-1) }

    // Gesture feedback HUD state
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var gestureHudType by remember { mutableStateOf(GestureHudType.NONE) }
    var gestureHudLabel by remember { mutableStateOf("") }
    var seekDragTargetMs by remember { mutableLongStateOf(-1L) }
    var doubleTapBurstSide by remember { mutableIntStateOf(0) } // -1=left, 1=right, 0=none
    var doubleTapAccumSec by remember { mutableIntStateOf(0) }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    var brightnessLevel by remember {
        val initial = activity?.window?.attributes?.screenBrightness
            ?.takeIf { it in 0f..1f } ?: 0.5f
        mutableFloatStateOf(initial)
    }
    var volumeFraction by remember {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        mutableFloatStateOf(curVol.toFloat() / maxVol)
    }

    // Updated states for gesture detector so active holds/drags are never interrupted
    val curSettings by rememberUpdatedState(settings)
    val curIsLocked by rememberUpdatedState(isLocked)
    val curPlaybackSpeed by rememberUpdatedState(playbackSpeed)
    val curContainerSize by rememberUpdatedState(containerSize)
    val curControlsVisible by rememberUpdatedState(controlsVisible)
    val curDoubleTapSide by rememberUpdatedState(doubleTapBurstSide)
    val curDoubleTapSec by rememberUpdatedState(doubleTapAccumSec)

    // External .srt / .vtt picker
    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            externalSubtitleUri = uri
            externalSubtitleName = queryDisplayName(context, uri) ?: "External Subtitles"
        }
    }

    // Immersive landscape mode + system bars hiding (independent of HW/SW player recreation)
    DisposableEffect(activity) {
        val window = activity?.window
        val origBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        val origOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window?.let { w ->
            WindowCompat.getInsetsController(w, w.decorView).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            activity?.requestedOrientation = origOrientation
            window?.let { w ->
                val lp = w.attributes
                lp.screenBrightness = origBrightness
                w.attributes = lp
                WindowCompat.getInsetsController(w, w.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Real audio Equalizer + 300% Volume Boost via PlayerAudioDspController
    DisposableEffect(audioDspController) {
        onDispose { audioDspController.release() }
    }
    LaunchedEffect(
        audioSessionId,
        settings.volumeBoostPercent,
        settings.equalizerEnabled,
        settings.equalizerBandsMb
    ) {
        audioDspController.sync(
            audioSessionId = audioSessionId,
            volumeBoostPercent = settings.volumeBoostPercent,
            equalizerEnabled = settings.equalizerEnabled,
            equalizerBandsMb = settings.equalizerBandsMb
        )
    }

    // Apply Maximum Picture Quality & bitrate track parameters live
    LaunchedEffect(player, settings.pictureQualityMode) {
        applyPictureQualityTrackParameters(player, settings.pictureQualityMode)
    }

    // Sync Repeat Mode
    LaunchedEffect(repeatOne, player) {
        player.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    // Sync Mute state
    LaunchedEffect(isMuted, player) {
        player.volume = if (isMuted) 0f else 1f
    }

    // Orientation toggle from top bar
    LaunchedEffect(isPortraitMode, activity) {
        activity?.requestedOrientation = if (isPortraitMode) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    // Attach Player listener, AnalyticsListener & release player cleanly on HW/SW swap or exit
    DisposableEffect(player) {
        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            audioSessionId = player.audioSessionId
        }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onAudioSessionIdChanged(newSessionId: Int) {
                audioSessionId = newSessionId
            }

            override fun onCues(cueGroup: CueGroup) {
                subtitleLines = cueGroup.cues.mapNotNull { cue ->
                    cue.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    if (sleepAtVideoEnd) {
                        sleepAtVideoEnd = false
                        player.pause()
                    } else if (nextEpisodeId != null && curSettings.autoPlayNextEpisode && !repeatOne) {
                        autoNextCountdown = 5
                    }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playerError = error.localizedMessage ?: "Unable to play this video format."
            }
        }
        val analyticsListener = object : AnalyticsListener {
            override fun onVideoDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long
            ) {
                activeVideoDecoderName = decoderName
            }

            override fun onVideoInputFormatChanged(
                eventTime: AnalyticsListener.EventTime,
                format: androidx.media3.common.Format,
                decoderReuseEvaluation: DecoderReuseEvaluation?
            ) {
                if (decoderReuseEvaluation != null) {
                    activeVideoDecoderName = decoderReuseEvaluation.decoderName
                }
            }
        }
        player.addListener(listener)
        player.addAnalyticsListener(analyticsListener)
        onDispose {
            val pos = player.currentPosition.coerceAtLeast(0L)
            if (pos > 0L) {
                pendingResumePositionMs = pos
            }
            val item = mediaItem?.item
            if (item != null && player.duration > 0L) {
                onSaveProgress(item.id, pos, player.duration)
            }
            player.removeListener(listener)
            player.removeAnalyticsListener(analyticsListener)
            player.release()
        }
    }

    // Load video + optional HTTP auth headers + external subtitle + resume position (including HW/SW hot swap)
    val targetUriString = overrideFileUri ?: mediaItem?.primaryFile?.sourcePath
    LaunchedEffect(player, targetUriString, externalSubtitleUri, authHeaders) {
        if (targetUriString.isNullOrBlank()) return@LaunchedEffect
        playerError = null
        autoNextCountdown = -1
        loopPointAMs = null
        loopPointBMs = null
        httpDataSourceFactory.setDefaultRequestProperties(authHeaders)
        val resumeAt = when {
            pendingResumePositionMs >= 0L -> pendingResumePositionMs
            player.currentPosition > 0L -> player.currentPosition
            else -> mediaItem?.item?.resumePositionMs ?: 0L
        }
        val itemBuilder = MediaItem.Builder().setUri(Uri.parse(targetUriString))
        val explicitMime = VideoFormatCatalog.resolveAdaptiveOrContainerMimeType(
            mediaItem?.primaryFile?.fileName ?: targetUriString
        )
        if (explicitMime != null) {
            itemBuilder.setMimeType(explicitMime)
        }

        externalSubtitleUri?.let { subUri ->
            val subName = externalSubtitleName ?: "External.srt"
            val mime = VideoFormatCatalog.resolveSubtitleMimeType(subName)
            val subConfig = MediaItem.SubtitleConfiguration.Builder(subUri)
                .setMimeType(mime)
                .setLanguage("en")
                .setLabel(subName)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            itemBuilder.setSubtitleConfigurations(listOf(subConfig))
        }

        applyPictureQualityTrackParameters(player, curSettings.pictureQualityMode)
        player.setMediaItem(itemBuilder.build())
        player.prepare()
        if (resumeAt > 0L) {
            player.seekTo(resumeAt)
        }
        pendingResumePositionMs = -1L
        player.setPlaybackSpeed(playbackSpeed)
        player.volume = if (isMuted) 0f else 1f
        player.playWhenReady = true
    }

    // Poll progress, A-B loop bounds, clock, and real battery status cleanly
    val clockSdf = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    LaunchedEffect(player, mediaItem?.item?.id, loopPointAMs, loopPointBMs) {
        var tick = 0
        while (true) {
            val pos = player.currentPosition.coerceAtLeast(0L)
            val dur = player.duration.coerceAtLeast(0L)
            currentPosMs = pos
            durationMs = dur
            bufferedPct = if (dur > 0L) (player.bufferedPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f

            // A-B Loop enforcement
            val a = loopPointAMs
            val b = loopPointBMs
            if (a != null && b != null && b > a + 500L && pos >= b) {
                player.seekTo(a)
            }

            if (tick % 12 == 0) {
                clockLabel = clockSdf.format(Date())
            }
            if (tick % 35 == 0) {
                val (pct, chg) = readBatteryStatus(context)
                batteryPct = pct
                batteryCharging = chg
            }

            if (tick % 8 == 0 && mediaItem != null && dur > 0L && isPlaying) {
                onSaveProgress(mediaItem.item.id, pos, dur)
            }
            tick++
            delay(400L)
        }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepTimerRemainingSec) {
        if (sleepTimerRemainingSec > 0) {
            delay(1000L)
            val next = sleepTimerRemainingSec - 1
            sleepTimerRemainingSec = next
            if (next == 0) {
                player.pause()
                controlsVisible = true
            }
        }
    }

    // Auto-Play Next Episode countdown
    LaunchedEffect(autoNextCountdown, nextEpisodeId) {
        if (autoNextCountdown > 0 && nextEpisodeId != null) {
            delay(1000L)
            autoNextCountdown -= 1
        } else if (autoNextCountdown == 0 && nextEpisodeId != null) {
            autoNextCountdown = -1
            onPlayEpisodeId(nextEpisodeId)
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, isPlaying, activeSheet, isLocked, isHoldSpeedActive) {
        if (controlsVisible && isPlaying && activeSheet == PlayerSheet.NONE && !isLocked && !isHoldSpeedActive) {
            delay(4200L)
            controlsVisible = false
        }
    }

    // Auto-hide gesture HUD pill
    LaunchedEffect(gestureHudType, gestureHudLabel) {
        if (gestureHudType != GestureHudType.NONE) {
            delay(950L)
            if (seekDragTargetMs < 0L) {
                gestureHudType = GestureHudType.NONE
            }
        }
    }

    // Auto-hide double-tap seek burst
    LaunchedEffect(doubleTapBurstSide, doubleTapAccumSec) {
        if (doubleTapBurstSide != 0) {
            delay(850L)
            doubleTapBurstSide = 0
            doubleTapAccumSec = 0
        }
    }

    val titleText = buildString {
        val item = mediaItem?.item
        if (item != null && item.season != null && item.episodeStart != null) {
            append("S%02dE%02d".format(item.season, item.episodeStart))
            val epTitle = item.episodeTitle ?: item.displayTitle.substringAfter(" • ", "")
            if (epTitle.isNotBlank()) append(" · $epTitle")
        } else {
            append(item?.displayTitle ?: "Playing Video")
        }
    }

    val nextEpisodeTitle = remember(seriesEpisodes, nextEpisodeId) {
        val ep = seriesEpisodes.firstOrNull { it.item.id == nextEpisodeId }
        if (ep != null) {
            "S%02dE%02d · %s".format(
                ep.item.season ?: 1,
                ep.item.episodeStart ?: 1,
                ep.item.episodeTitle ?: ep.primaryFile?.fileName ?: "Next Episode"
            )
        } else "Next Episode"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .pointerInput(player) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val downPos = firstDown.position

                    if (curIsLocked) {
                        // Locked mode: only simple tap toggles unlock pill visibility
                        var moved = false
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == firstDown.id } ?: break
                            if ((ch.position - downPos).getDistance() > viewConfig.touchSlop) {
                                moved = true
                            }
                            if (!ch.pressed) {
                                if (!moved) controlsVisible = !curControlsVisible
                                break
                            }
                        }
                        return@awaitEachGesture
                    }

                    val longPressMs = 320L
                    val deadline = SystemClock.uptimeMillis() + longPressMs
                    var holdTriggered = false
                    var dragMode = 0 // 0=none, 1=seek, 2=brightness, 3=volume
                    var pinchMode = false
                    var restoreSpeedBeforeHold = curPlaybackSpeed
                    var horizontalAccum = 0f
                    var verticalAccum = 0f
                    var startSeekPos = player.currentPosition
                    var liftedEarly = false

                    // Phase 1: Distinguish Quick Tap, Hold-to-2x/1.5x, Drag, or 2-Finger Pinch
                    while (true) {
                        val remaining = (deadline - SystemClock.uptimeMillis()).coerceAtLeast(1L)
                        val event = withTimeoutOrNull(remaining) { awaitPointerEvent() }

                        if (event == null) {
                            // Long press timeout reached with 1 finger steady -> Activate Hold Speed Boost!
                            holdTriggered = true
                            restoreSpeedBeforeHold = curPlaybackSpeed
                            val targetHold = curSettings.holdPlaybackSpeed
                            holdSpeedDisplay = targetHold
                            isHoldSpeedActive = true
                            player.setPlaybackSpeed(targetHold)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            break
                        }

                        if (event.changes.count { it.pressed } >= 2) {
                            pinchMode = true
                            break
                        }

                        val change = event.changes.firstOrNull { it.id == firstDown.id } ?: break
                        if (!change.pressed) {
                            liftedEarly = true
                            break
                        }

                        val delta = change.position - downPos
                        if (delta.getDistance() > viewConfig.touchSlop && curSettings.gesturesEnabled) {
                            horizontalAccum = delta.x
                            verticalAccum = delta.y
                            dragMode = if (abs(delta.x) > abs(delta.y)) {
                                1
                            } else if (downPos.x < curContainerSize.width / 2f) {
                                2
                            } else {
                                3
                            }
                            startSeekPos = player.currentPosition
                            change.consume()
                            break
                        }
                    }

                    // Phase 2A: Tap-and-Hold 2.0x / 1.5x Speed Boost (slide left for 1.5x, right for 2.0x)
                    if (holdTriggered) {
                        try {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == firstDown.id }
                                if (ch == null || !ch.pressed) break
                                val dx = ch.position.x - downPos.x
                                if (dx < -48f && holdSpeedDisplay != 1.5f) {
                                    holdSpeedDisplay = 1.5f
                                    player.setPlaybackSpeed(1.5f)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (dx > 48f && holdSpeedDisplay != 2.0f) {
                                    holdSpeedDisplay = 2.0f
                                    player.setPlaybackSpeed(2.0f)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                ch.consume()
                            }
                        } finally {
                            player.setPlaybackSpeed(restoreSpeedBeforeHold)
                            isHoldSpeedActive = false
                        }
                        return@awaitEachGesture
                    }

                    // Phase 2B: Two-Finger Pinch-to-Zoom & Pan
                    if (pinchMode) {
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.changes.none { it.pressed }) break
                            val zoom = ev.calculateZoom()
                            val pan = ev.calculatePan()
                            val nextScale = (pinchScale * zoom).coerceIn(1.0f, 3.0f)
                            pinchScale = nextScale
                            if (nextScale > 1.02f) {
                                val maxOffsetX = (curContainerSize.width * (nextScale - 1f)) / 2f
                                val maxOffsetY = (curContainerSize.height * (nextScale - 1f)) / 2f
                                panOffset = Offset(
                                    x = (panOffset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                                    y = (panOffset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                                )
                            } else {
                                panOffset = Offset.Zero
                            }
                            ev.changes.forEach { it.consume() }
                        }
                        return@awaitEachGesture
                    }

                    // Phase 2C: Single-Finger Drag (Horizontal Seek / Left Brightness / Right Volume)
                    if (dragMode != 0) {
                        try {
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (ev.changes.count { it.pressed } >= 2) break
                                val ch = ev.changes.firstOrNull { it.id == firstDown.id }
                                if (ch == null || !ch.pressed) break
                                val step = ch.position - ch.previousPosition
                                ch.consume()
                                when (dragMode) {
                                    1 -> {
                                        horizontalAccum += step.x
                                        val totalDur = player.duration.coerceAtLeast(0L)
                                        if (totalDur > 0L && curContainerSize.width > 0) {
                                            val deltaMs = ((horizontalAccum / curContainerSize.width.toFloat()) * 90_000f).toLong()
                                            val target = (startSeekPos + deltaMs).coerceIn(0L, totalDur)
                                            seekDragTargetMs = target
                                            val diffSec = ((target - startSeekPos) / 1000L).toInt()
                                            val diffSign = if (diffSec >= 0) "+${diffSec}s" else "${diffSec}s"
                                            gestureHudType = GestureHudType.SEEK
                                            gestureHudLabel = "${formatDuration(target)} / ${formatDuration(totalDur)} ($diffSign)"
                                        }
                                    }
                                    2 -> {
                                        val bDelta = -step.y / (curContainerSize.height.coerceAtLeast(1) * 0.72f)
                                        brightnessLevel = (brightnessLevel + bDelta).coerceIn(0.04f, 1.0f)
                                        activity?.window?.let { w ->
                                            val lp = w.attributes
                                            lp.screenBrightness = brightnessLevel
                                            w.attributes = lp
                                        }
                                        gestureHudType = GestureHudType.BRIGHTNESS
                                        gestureHudLabel = "${(brightnessLevel * 100).toInt()}%"
                                    }
                                    3 -> {
                                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        val stepThreshold = (curContainerSize.height.coerceAtLeast(1) / (maxVol * 2.1f)).coerceAtLeast(12f)
                                        verticalAccum -= step.y
                                        if (abs(verticalAccum) >= stepThreshold) {
                                            val vStep = if (verticalAccum > 0) 1 else -1
                                            verticalAccum = 0f
                                            if (curVol >= maxVol && vStep > 0) {
                                                val nextBoost = (curSettings.volumeBoostPercent + 10).coerceIn(100, 300)
                                                onUpdateVolumeBoostPercent(nextBoost)
                                                volumeFraction = (nextBoost / 300f).coerceIn(0f, 1f)
                                                gestureHudType = GestureHudType.VOLUME
                                                gestureHudLabel = "${nextBoost}% BOOST"
                                            } else if (curSettings.volumeBoostPercent > 100 && vStep < 0) {
                                                val nextBoost = (curSettings.volumeBoostPercent - 10).coerceIn(100, 300)
                                                onUpdateVolumeBoostPercent(nextBoost)
                                                volumeFraction = if (nextBoost > 100) (nextBoost / 300f) else 1f
                                                gestureHudType = GestureHudType.VOLUME
                                                gestureHudLabel = if (nextBoost > 100) "${nextBoost}% BOOST" else "100%"
                                            } else {
                                                val nextVol = (curVol + vStep).coerceIn(0, maxVol)
                                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                                volumeFraction = nextVol.toFloat() / maxVol
                                                isMuted = nextVol == 0
                                                gestureHudType = GestureHudType.VOLUME
                                                gestureHudLabel = "${(volumeFraction * 100).toInt()}%"
                                            }
                                        } else {
                                            gestureHudType = GestureHudType.VOLUME
                                            gestureHudLabel = if (curSettings.volumeBoostPercent > 100) {
                                                volumeFraction = (curSettings.volumeBoostPercent / 300f).coerceIn(0f, 1f)
                                                "${curSettings.volumeBoostPercent}% BOOST"
                                            } else {
                                                volumeFraction = curVol.toFloat() / maxVol
                                                "${(volumeFraction * 100).toInt()}%"
                                            }
                                        }
                                    }
                                }
                            }
                        } finally {
                            if (dragMode == 1 && seekDragTargetMs >= 0L) {
                                player.seekTo(seekDragTargetMs)
                            }
                            seekDragTargetMs = -1L
                            gestureHudType = GestureHudType.NONE
                        }
                        return@awaitEachGesture
                    }

                    // Phase 2D: Quick Tap -> Check for Double-Tap Seek within 210ms
                    if (liftedEarly) {
                        if (!curSettings.gesturesEnabled) {
                            controlsVisible = !curControlsVisible
                            return@awaitEachGesture
                        }

                        val secondDownEv = withTimeoutOrNull(210L) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val down = ev.changes.firstOrNull { it.pressed }
                                if (down != null) return@withTimeoutOrNull down
                            }
                            @Suppress("UNREACHABLE_CODE")
                            null
                        }

                        if (secondDownEv == null) {
                            // Single tap -> toggle clean glass HUD
                            controlsVisible = !curControlsVisible
                        } else {
                            // Await quick second up (within slop)
                            var secondValid = true
                            val secDownPos = secondDownEv.position
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == secondDownEv.id } ?: break
                                if ((ch.position - secDownPos).getDistance() > viewConfig.touchSlop * 2f) {
                                    secondValid = false
                                }
                                if (!ch.pressed) break
                            }
                            if (secondValid) {
                                val isLeft = secDownPos.x < curContainerSize.width / 2f
                                val stepSec = curSettings.doubleTapSeekSeconds
                                val deltaMs = (if (isLeft) -stepSec else stepSec) * 1000L
                                val target = (player.currentPosition + deltaMs).coerceIn(0L, player.duration.coerceAtLeast(0L))
                                player.seekTo(target)
                                val side = if (isLeft) -1 else 1
                                doubleTapAccumSec = if (curDoubleTapSide == side) curDoubleTapSec + stepSec else stepSec
                                doubleTapBurstSide = side
                            }
                        }
                    }
                }
            }
    ) {
        // Video Surface with Aspect Ratio + Pinch-to-Zoom + Pan + Mirror Flip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = pinchScale * (if (isMirrored) -1f else 1f)
                    scaleY = pinchScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                },
            contentAlignment = Alignment.Center
        ) {
            val videoMod = if (fitMode.fixedRatio != null) {
                Modifier
                    .fillMaxSize()
                    .aspectRatio(fitMode.fixedRatio!!, matchHeightConstraintsFirst = true)
            } else {
                Modifier.fillMaxSize()
            }
            ContentFrame(
                player = player,
                modifier = videoMod,
                contentScale = fitMode.scale
            )
        }

        // Picture Color Enhancement overlay (Cinema HDR+ / Vivid Max / Crisp Contrast)
        when (settings.pictureColorProfile) {
            PictureColorProfile.ORIGINAL -> Unit
            PictureColorProfile.CINEMA -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x0AFFB870), Color(0x28120B06))
                        )
                    )
            )
            PictureColorProfile.VIVID -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x1400D2FF), Color.Transparent, Color(0x16FF6A00))
                        )
                    )
            )
            PictureColorProfile.CRISP -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x18000000))
            )
        }

        // Night Eye-Comfort Filter Overlay
        if (nightFilterLevel > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (nightFilterLevel == 1) Color(0x28FF9E44) else Color(0x521B1108)
                    )
            )
        }

        // Live Custom Subtitle Overlay
        if (subtitleLines.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = if (controlsVisible && !isLocked) 136.dp else 28.dp,
                        start = 24.dp,
                        end = 24.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                subtitleLines.forEach { line ->
                    Text(
                        text = line,
                        fontFamily = subtitleFontFamily(settings.subtitleFont),
                        fontSize = settings.subtitleSizeSp.sp,
                        color = Color(settings.subtitleColor.colorHex),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .background(
                                Color.Black.copy(alpha = settings.subtitleBackdropAlpha),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Tap-and-Hold 2.0x / 1.5x Frosted Glass Pill
        HoldSpeedGlassPill(
            visible = isHoldSpeedActive,
            activeSpeed = holdSpeedDisplay,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 18.dp)
        )

        // Double-Tap Seek Glass Burst (Left / Right)
        DoubleTapSeekGlassBadge(
            visible = doubleTapBurstSide == -1,
            isRewind = true,
            secondsAccumulated = doubleTapAccumSec,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 64.dp)
        )
        DoubleTapSeekGlassBadge(
            visible = doubleTapBurstSide == 1,
            isRewind = false,
            secondsAccumulated = doubleTapAccumSec,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 64.dp)
        )

        // Left Brightness / Right Volume Frosted Vertical Glass Meters
        VerticalGlassMeter(
            visible = gestureHudType == GestureHudType.BRIGHTNESS,
            isBrightness = true,
            fraction = brightnessLevel,
            label = gestureHudLabel,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 28.dp)
        )
        VerticalGlassMeter(
            visible = gestureHudType == GestureHudType.VOLUME,
            isBrightness = false,
            fraction = volumeFraction,
            label = gestureHudLabel,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 28.dp)
        )

        // Horizontal Swipe Seek Glass Pill
        AnimatedVisibility(
            visible = gestureHudType == GestureHudType.SEEK,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            GlassShadeSurface(
                shape = RoundedCornerShape(24.dp),
                tintColor = Color(0xAD191B24),
                highlightAlpha = 0.36f
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (gestureHudLabel.contains("-")) Icons.Filled.FastRewind else Icons.Filled.FastForward,
                        contentDescription = null,
                        tint = FoxAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = gestureHudLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        // Auto-Play Next Episode Glass Card
        AutoPlayNextGlassCard(
            visible = autoNextCountdown >= 0 && nextEpisodeId != null,
            countdownSec = autoNextCountdown.coerceAtLeast(0),
            nextTitle = nextEpisodeTitle,
            onPlayNow = {
                autoNextCountdown = -1
                nextEpisodeId?.let(onPlayEpisodeId)
            },
            onCancel = { autoNextCountdown = -1 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 24.dp, bottom = 124.dp)
        )

        // Error overlay
        if (playerError != null) {
            GlassShadeSurface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(20.dp),
                tintColor = Color(0xCC241519),
                highlightAlpha = 0.42f
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Playback Error", style = MaterialTheme.typography.titleLarge, color = NetflixCrimson)
                    Text(playerError.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = NetflixCrimson)
                    ) {
                        Text("Back to Library")
                    }
                }
            }
        }

        // Lock-screen floating glass unlock pill
        if (isLocked && controlsVisible) {
            GlassIconButton(
                icon = Icons.Filled.Lock,
                contentDescription = "Unlock screen",
                onClick = { isLocked = false },
                accentActive = true,
                testTagName = "player_unlock_button",
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp)
            )
        }

        // Main Arc-Style Frosted Glass Cinema Player HUD
        var arcToastText by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(arcToastText) {
            if (arcToastText != null) {
                delay(1_800L)
                arcToastText = null
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ObsidianBg.copy(alpha = 0.64f),
                            0.20f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1.0f to ObsidianBg.copy(alpha = 0.84f)
                        )
                    )
            ) {
                // ARC TOP HUD BAR: [ <  Queue ]   Title (Centered)   [ Cast  Camera  Mute  Rotate ]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassGroupIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit player",
                            onClick = onBack,
                            testTagName = "player_back_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                            contentDescription = if (seriesEpisodes.isNotEmpty()) "Episodes playlist" else "Bookmarks & tools",
                            onClick = {
                                activeSheet = if (seriesEpisodes.isNotEmpty()) PlayerSheet.EPISODES else PlayerSheet.TOOLS
                            },
                            testTagName = "player_episodes_button"
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 148.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            ),
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (
                            sleepTimerRemainingSec > 0 ||
                            settings.volumeBoostPercent > 100 ||
                            settings.equalizerEnabled ||
                            settings.decoderMode != DecoderMode.AUTO ||
                            settings.pictureQualityMode == PictureQualityMode.MAXIMUM ||
                            (loopPointAMs != null && loopPointBMs != null) ||
                            playbackSpeed != 1.0f
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = settings.decoderMode.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (settings.decoderMode == DecoderMode.SW) FoxAmber else AiSparkEmerald
                                )
                                if (settings.pictureQualityMode == PictureQualityMode.MAXIMUM) {
                                    Text(
                                        text = "MAX 4K",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = FoxAmber
                                    )
                                }
                                if (settings.volumeBoostPercent > 100) {
                                    Text(
                                        text = "BOOST ${settings.volumeBoostPercent}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AiSparkEmerald
                                    )
                                }
                                if (settings.equalizerEnabled) {
                                    Text(
                                        text = "EQ",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF60A5FA)
                                    )
                                }
                                if (playbackSpeed != 1.0f) {
                                    Text(
                                        text = "${playbackSpeed}x",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF60A5FA)
                                    )
                                }
                                if (sleepTimerRemainingSec > 0) {
                                    Text(
                                        text = "${sleepTimerRemainingSec / 60}m",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = FoxAmber
                                    )
                                }
                                if (loopPointAMs != null && loopPointBMs != null) {
                                    Text(
                                        text = "A-B",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = FoxAmber
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Quick HW / SW / AUTO Hardware Acceleration Switcher Pill
                        GlassShadeSurface(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val next = when (settings.decoderMode) {
                                        DecoderMode.AUTO -> DecoderMode.HW
                                        DecoderMode.HW -> DecoderMode.SW
                                        DecoderMode.SW -> DecoderMode.AUTO
                                    }
                                    onUpdateDecoderMode(next)
                                    arcToastText = "Decoder: ${next.label}"
                                }
                                .testTag("player_hw_sw_toggle"),
                            shape = RoundedCornerShape(50),
                            tintColor = Color(0x901C1E28),
                            highlightAlpha = 0.34f
                        ) {
                            Text(
                                text = settings.decoderMode.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (settings.decoderMode == DecoderMode.SW) FoxAmber else AiSparkEmerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        GlassGroupIconButton(
                            icon = Icons.Filled.Cast,
                            contentDescription = "Stream & quality info",
                            onClick = { activeSheet = PlayerSheet.TOOLS },
                            testTagName = "player_cast_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.Filled.PhotoCamera,
                            contentDescription = "Bookmark moment",
                            onClick = {
                                val posNow = player.currentPosition.coerceAtLeast(0L)
                                val label = formatDuration(posNow)
                                if (bookmarks.none { abs(it.positionMs - posNow) < 1500L }) {
                                    bookmarks = (bookmarks + VideoBookmark(posNow, "Moment · $label"))
                                        .sortedBy { it.positionMs }
                                }
                                arcToastText = "Moment bookmarked ($label)"
                            },
                            testTagName = "player_bookmark_button"
                        )
                        GlassGroupIconButton(
                            icon = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            onClick = { isMuted = !isMuted },
                            tint = if (isMuted) NetflixCrimson else Color.White,
                            testTagName = "player_mute_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.Filled.ScreenRotation,
                            contentDescription = "Rotate screen",
                            onClick = { isPortraitMode = !isPortraitMode },
                            tint = if (isPortraitMode) AiSparkEmerald else Color.White,
                            testTagName = "player_rotate_button"
                        )
                    }
                }

                // Optional subtle Clock + Battery pill tucked below top-right if enabled
                if (settings.showPlayerClockBattery) {
                    GlassStatusClockBatteryPill(
                        clockText = clockLabel,
                        batteryPct = batteryPct,
                        isCharging = batteryCharging,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 56.dp, end = 16.dp)
                    )
                }

                // Arc Quick Glass Toast (e.g. bookmark / boost confirmation)
                if (arcToastText != null) {
                    GlassShadeSurface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 60.dp),
                        shape = RoundedCornerShape(50),
                        tintColor = Color(0xA61D202A),
                        highlightAlpha = 0.34f
                    ) {
                        Text(
                            text = arcToastText.orEmpty(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                // ARC BOTTOM HUD: Chips + Right Utility Strip + Full-Width Scrubber + Centered Frosted Pill Dock
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Contextual Frosted Action Chips (Restore Screen / Skip Intro)
                    PlayerQuickChipsRow(
                        showRestore = fitMode != FitMode.FIT || pinchScale > 1.03f || isMirrored,
                        pinchScale = pinchScale,
                        isSeriesEpisode = mediaItem?.item?.seriesId != null,
                        positionProvider = { currentPosMs },
                        durationProvider = { durationMs },
                        onResetScreen = {
                            fitMode = FitMode.FIT
                            pinchScale = 1f
                            panOffset = Offset.Zero
                            isMirrored = false
                        },
                        onSkipIntro = {
                            val target = (player.currentPosition + 85_000L).coerceAtMost(player.duration.coerceAtLeast(0L))
                            player.seekTo(target)
                        }
                    )

                    // 1. Arc Right-Aligned Quick Utility Strip (EQ, Audio, CC, Boost 300%, PiP, Speed, Tools/Quality)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassGroupIconButton(
                            icon = Icons.Filled.Equalizer,
                            contentDescription = "Equalizer & Volume Boost",
                            onClick = { activeSheet = PlayerSheet.AUDIO },
                            tint = if (settings.equalizerEnabled) FoxAmber else Color.White,
                            testTagName = "player_equalizer_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.Filled.MusicNote,
                            contentDescription = "Audio tracks",
                            onClick = { activeSheet = PlayerSheet.AUDIO },
                            testTagName = "player_audio_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.Filled.ClosedCaption,
                            contentDescription = "Subtitles and Font",
                            onClick = { activeSheet = PlayerSheet.SUBTITLES },
                            testTagName = "player_subtitles_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.Filled.Headphones,
                            contentDescription = "Cycle volume boost up to 300%",
                            onClick = {
                                val nextPct = when {
                                    settings.volumeBoostPercent < 150 -> 150
                                    settings.volumeBoostPercent < 200 -> 200
                                    settings.volumeBoostPercent < 250 -> 250
                                    settings.volumeBoostPercent < 300 -> 300
                                    else -> 100
                                }
                                onUpdateVolumeBoostPercent(nextPct)
                                arcToastText = if (nextPct > 100) "Volume Boost $nextPct%" else "Volume Boost Off (100%)"
                            },
                            tint = when {
                                settings.volumeBoostPercent >= 250 -> FoxAmber
                                settings.volumeBoostPercent > 100 -> AiSparkEmerald
                                else -> Color.White
                            },
                            testTagName = "player_headphone_boost_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.Filled.PictureInPictureAlt,
                            contentDescription = "Picture in Picture",
                            onClick = { enterPipMode(activity) },
                            testTagName = "player_pip_top_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.Filled.Speed,
                            contentDescription = "Playback speed (${playbackSpeed}x)",
                            onClick = { activeSheet = PlayerSheet.SPEED },
                            tint = if (playbackSpeed != 1.0f) Color(0xFF4F8DFF) else Color.White,
                            testTagName = "player_speed_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.Filled.Tune,
                            contentDescription = "Decoder, Picture Quality & Tools",
                            onClick = { activeSheet = PlayerSheet.TOOLS },
                            tint = if (sleepTimerRemainingSec > 0 || loopPointAMs != null || nightFilterLevel > 0 || settings.pictureQualityMode == PictureQualityMode.MAXIMUM) FoxAmber else Color.White,
                            testTagName = "player_more_button"
                        )
                    }

                    // 2. Full-Width Scrubber Slider + Corner Timestamps Underneath (isolated from parent recomposition)
                    PlayerBottomScrubberSection(
                        positionProvider = { currentPosMs },
                        durationProvider = { durationMs },
                        bufferedProvider = { bufferedPct },
                        seekDragTargetProvider = { seekDragTargetMs },
                        showRemainingTime = showRemainingTime,
                        onToggleRemainingTime = { showRemainingTime = !showRemainingTime },
                        onSeekDrag = { seekDragTargetMs = it },
                        onSeekCommit = {
                            if (seekDragTargetMs >= 0L) {
                                player.seekTo(seekDragTargetMs)
                                seekDragTargetMs = -1L
                            }
                        }
                    )

                    // 3. Arc Centered Frosted Glass Pill Dock: [ Lock ] | [ -10s ] [ |< ] [ || ] [ >| ] [ +10s ] | [ Aspect ]
                    GlassShadeSurface(
                        shape = RoundedCornerShape(22.dp),
                        tintColor = Color(0x901C1E28),
                        highlightAlpha = 0.30f,
                        blurRadius = 22.dp,
                        enableRealBlur = true
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassGroupIconButton(
                                icon = Icons.Filled.LockOpen,
                                contentDescription = "Lock controls",
                                onClick = { isLocked = true },
                                testTagName = "player_lock_button"
                            )

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(Color.White.copy(alpha = 0.16f))
                            )

                            GlassGroupIconButton(
                                icon = when (settings.doubleTapSeekSeconds) {
                                    5 -> Icons.Filled.Replay5
                                    30 -> Icons.Filled.Replay30
                                    else -> Icons.Filled.Replay10
                                },
                                contentDescription = "Rewind ${settings.doubleTapSeekSeconds}s",
                                onClick = {
                                    val delta = settings.doubleTapSeekSeconds * 1000L
                                    player.seekTo((player.currentPosition - delta).coerceAtLeast(0L))
                                },
                                testTagName = "player_center_rewind"
                            )
                            GlassGroupIconButton(
                                icon = Icons.Filled.SkipPrevious,
                                contentDescription = "Previous episode",
                                enabled = prevEpisodeId != null,
                                onClick = { prevEpisodeId?.let(onPlayEpisodeId) },
                                testTagName = "player_prev_episode_button"
                            )
                            GlassGroupIconButton(
                                icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                onClick = { if (player.isPlaying) player.pause() else player.play() },
                                testTagName = "player_play_pause_button"
                            )
                            GlassGroupIconButton(
                                icon = Icons.Filled.SkipNext,
                                contentDescription = "Next episode",
                                enabled = nextEpisodeId != null,
                                onClick = { nextEpisodeId?.let(onPlayEpisodeId) },
                                testTagName = "player_next_episode_button"
                            )
                            GlassGroupIconButton(
                                icon = when (settings.doubleTapSeekSeconds) {
                                    5 -> Icons.Filled.Forward5
                                    30 -> Icons.Filled.Forward30
                                    else -> Icons.Filled.Forward10
                                },
                                contentDescription = "Forward ${settings.doubleTapSeekSeconds}s",
                                onClick = {
                                    val delta = settings.doubleTapSeekSeconds * 1000L
                                    val dur = player.duration.coerceAtLeast(0L)
                                    player.seekTo((player.currentPosition + delta).coerceAtMost(dur))
                                },
                                testTagName = "player_center_forward"
                            )

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(Color.White.copy(alpha = 0.16f))
                            )

                            GlassGroupIconButton(
                                icon = Icons.Filled.CropFree,
                                contentDescription = "Aspect ${fitMode.label}",
                                onClick = {
                                    fitMode = FitMode.entries[(fitMode.ordinal + 1) % FitMode.entries.size]
                                    arcToastText = "Aspect: ${fitMode.label}"
                                },
                                tint = if (fitMode != FitMode.FIT) AiSparkEmerald else Color.White,
                                testTagName = "player_aspect_button"
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheets for Speed + Hold Speed, Audio Tracks + Boost, Subtitles & Font Picker, Episodes, and Pro Tools
    if (activeSheet != PlayerSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = PlayerSheet.NONE },
            containerColor = ObsidianElevated
        ) {
            when (activeSheet) {
                PlayerSheet.EPISODES -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Episodes", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(seriesEpisodes, key = { it.item.id }) { ep ->
                                val isCurrent = ep.item.id == mediaItem?.item?.id
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            activeSheet = PlayerSheet.NONE
                                            if (!isCurrent) onPlayEpisodeId(ep.item.id)
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCurrent) NetflixCrimson.copy(alpha = 0.25f) else ObsidianSurface,
                                    border = BorderStroke(0.8.dp, if (isCurrent) NetflixCrimson else BorderHairline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "S%02dE%02d · %s".format(
                                                ep.item.season ?: 1,
                                                ep.item.episodeStart ?: 1,
                                                ep.item.episodeTitle ?: ep.primaryFile?.fileName ?: "Episode"
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isCurrent) {
                                            Text("Playing", style = MaterialTheme.typography.labelSmall, color = FoxAmber)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }

                PlayerSheet.SPEED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Playback Speed", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)) { spd ->
                                FilterChip(
                                    selected = playbackSpeed == spd,
                                    onClick = {
                                        playbackSpeed = spd
                                        player.setPlaybackSpeed(spd)
                                    },
                                    label = { Text("${spd}x") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NetflixCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }

                        Text("Tap & Hold Gesture Speed", style = MaterialTheme.typography.titleMedium, color = FoxAmber)
                        Text(
                            text = "Press and hold anywhere on the video to play at this speed (or slide left/right while holding).",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(1.5f, 2.0f).forEach { holdChoice ->
                                FilterChip(
                                    selected = abs(settings.holdPlaybackSpeed - holdChoice) < 0.05f,
                                    onClick = { onUpdateHoldSpeed(holdChoice) },
                                    label = { Text("Hold ${holdChoice}x") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FoxAmber,
                                        selectedLabelColor = Color.Black,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }

                        Text("Double-Tap Seek Step", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 30).forEach { sec ->
                                FilterChip(
                                    selected = settings.doubleTapSeekSeconds == sec,
                                    onClick = { onUpdateSeekStepSeconds(sec) },
                                    label = { Text("${sec}s") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NetflixCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                PlayerSheet.AUDIO -> {
                    AudioAndEqualizerSheetContent(
                        player = player,
                        currentTracks = currentTracks,
                        settings = settings,
                        isMuted = isMuted,
                        onToggleMute = { isMuted = !isMuted },
                        onUpdateVolumeBoostPercent = onUpdateVolumeBoostPercent,
                        onUpdateEqualizerEnabled = onUpdateEqualizerEnabled,
                        onUpdateEqualizerPreset = onUpdateEqualizerPreset,
                        onUpdateEqualizerBand = onUpdateEqualizerBand
                    )
                }

                PlayerSheet.SUBTITLES -> {
                    val textGroups = remember(currentTracks) {
                        currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                    }
                    val subsDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Subtitles & Font Style", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            OutlinedButton(
                                onClick = { subtitlePicker.launch(arrayOf("*/*")) },
                                border = BorderStroke(1.dp, BorderHairline)
                            ) {
                                Text("Load .SRT / .VTT / .ASS", color = FoxAmber)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    player.trackSelectionParameters = player.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                        .build()
                                    subtitleLines = emptyList()
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = subsDisabled || textGroups.none { it.isSelected },
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = NetflixCrimson)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Off", color = Color.White)
                        }

                        textGroups.forEachIndexed { idx, group ->
                            for (tIdx in 0 until group.length) {
                                val format = group.getTrackFormat(tIdx)
                                val label = format.label
                                    ?: format.language?.let { Locale.forLanguageTag(it).displayName }
                                    ?: "Subtitle Track ${idx + 1}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            player.trackSelectionParameters = player.trackSelectionParameters
                                                .buildUpon()
                                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tIdx))
                                                .build()
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = !subsDisabled && group.isTrackSelected(tIdx),
                                        onClick = null,
                                        colors = RadioButtonDefaults.colors(selectedColor = NetflixCrimson)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(label, color = Color.White)
                                }
                            }
                        }

                        Text("Subtitle Font", style = MaterialTheme.typography.titleMedium, color = FoxAmber)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SubtitleFontChoice.entries) { font ->
                                val selected = settings.subtitleFont == font
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateSubtitleFont(font) },
                                    label = { Text(font.label, fontFamily = subtitleFontFamily(font)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NetflixCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }

                        Text("Text Size (${settings.subtitleSizeSp.toInt()} sp)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Slider(
                            value = settings.subtitleSizeSp,
                            onValueChange = onUpdateSubtitleSize,
                            valueRange = 14f..32f,
                            colors = SliderDefaults.colors(thumbColor = NetflixCrimson, activeTrackColor = NetflixCrimson)
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SubtitleColorChoice.entries) { colorChoice ->
                                val selected = settings.subtitleColor == colorChoice
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateSubtitleColor(colorChoice) },
                                    label = { Text(colorChoice.label, color = Color(colorChoice.colorHex)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ObsidianBg,
                                        containerColor = ObsidianBg
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        selectedBorderColor = Color(colorChoice.colorHex),
                                        borderColor = BorderHairline
                                    )
                                )
                            }
                        }

                        Text("Backdrop Opacity", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Slider(
                            value = settings.subtitleBackdropAlpha,
                            onValueChange = onUpdateSubtitleAlpha,
                            valueRange = 0f..0.9f,
                            colors = SliderDefaults.colors(thumbColor = FoxAmber, activeTrackColor = FoxAmber)
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }

                PlayerSheet.TOOLS -> {
                    ToolsAndQualitySheetContent(
                        player = player,
                        settings = settings,
                        activeDecoderName = activeVideoDecoderName,
                        fitModeLabel = fitMode.label,
                        allFitModes = FitMode.entries.map { it.key to it.label },
                        onSelectFitMode = { key ->
                            fitMode = FitMode.entries.firstOrNull { it.key == key } ?: FitMode.FIT
                        },
                        nightFilterLevel = nightFilterLevel,
                        onCycleNightFilter = { nightFilterLevel = (nightFilterLevel + 1) % 3 },
                        isMirrored = isMirrored,
                        onToggleMirrored = { isMirrored = !isMirrored },
                        repeatOne = repeatOne,
                        onToggleRepeatOne = { repeatOne = !repeatOne },
                        sleepTimerRemainingSec = sleepTimerRemainingSec,
                        sleepAtVideoEnd = sleepAtVideoEnd,
                        onSetSleepTimerMinutes = { mins ->
                            sleepAtVideoEnd = false
                            sleepTimerRemainingSec = mins * 60
                        },
                        onToggleSleepAtVideoEnd = {
                            sleepTimerRemainingSec = 0
                            sleepAtVideoEnd = !sleepAtVideoEnd
                        },
                        loopPointAMs = loopPointAMs,
                        loopPointBMs = loopPointBMs,
                        onSetLoopA = { loopPointAMs = player.currentPosition },
                        onSetLoopB = {
                            val pos = player.currentPosition
                            if (loopPointAMs == null) loopPointAMs = 0L
                            loopPointBMs = pos
                        },
                        onClearLoop = {
                            loopPointAMs = null
                            loopPointBMs = null
                        },
                        bookmarks = bookmarks.map { it.positionMs to it.label },
                        onJumpBookmark = { posMs ->
                            player.seekTo(posMs)
                            activeSheet = PlayerSheet.NONE
                        },
                        formatDurationFn = ::formatDuration,
                        onUpdateAutoNext = onUpdateAutoNext,
                        onUpdateHardwareAcceleration = onUpdateHardwareAcceleration,
                        onUpdateDecoderMode = onUpdateDecoderMode,
                        onUpdatePictureQualityMode = onUpdatePictureQualityMode,
                        onUpdatePictureColorProfile = onUpdatePictureColorProfile
                    )
                }

                PlayerSheet.NONE -> Unit
            }
        }
    }
}

@Composable
private fun PlayerQuickChipsRow(
    showRestore: Boolean,
    pinchScale: Float,
    isSeriesEpisode: Boolean,
    positionProvider: () -> Long,
    durationProvider: () -> Long,
    onResetScreen: () -> Unit,
    onSkipIntro: () -> Unit
) {
    val pos = positionProvider()
    val dur = durationProvider()
    val showSkipIntro = isSeriesEpisode && pos in 5_000L..140_000L && dur > 160_000L
    if (!showRestore && !showSkipIntro) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showRestore) {
            GlassShadeSurface(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onResetScreen)
                    .testTag("player_restore_screen_button"),
                shape = RoundedCornerShape(50),
                tintColor = Color(0x9E20222C),
                highlightAlpha = 0.34f
            ) {
                Text(
                    text = if (pinchScale > 1.03f) "Reset Zoom (${"%.1f".format(pinchScale)}x)" else "Restore Screen",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
        if (showSkipIntro) {
            GlassShadeSurface(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onSkipIntro)
                    .testTag("player_skip_intro_button"),
                shape = RoundedCornerShape(50),
                tintColor = Color(0xA6291A16),
                highlightAlpha = 0.38f
            ) {
                Text(
                    text = "Skip Intro +85s",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = FoxAmber,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayerBottomScrubberSection(
    positionProvider: () -> Long,
    durationProvider: () -> Long,
    bufferedProvider: () -> Float,
    seekDragTargetProvider: () -> Long,
    showRemainingTime: Boolean,
    onToggleRemainingTime: () -> Unit,
    onSeekDrag: (Long) -> Unit,
    onSeekCommit: () -> Unit
) {
    val currentPos = positionProvider()
    val duration = durationProvider()
    val buffered = bufferedProvider()
    val seekDrag = seekDragTargetProvider()

    val sliderMax = duration.coerceAtLeast(1L).toFloat()
    val displayPos = if (seekDrag >= 0L) seekDrag else currentPos
    val endLabel = if (showRemainingTime && duration > 0L) {
        "-${formatDuration((duration - displayPos).coerceAtLeast(0L))}"
    } else {
        formatDuration(duration)
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(buffered)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.30f))
        )
        Slider(
            value = displayPos.toFloat().coerceIn(0f, sliderMax),
            onValueChange = { pos -> onSeekDrag(pos.toLong()) },
            onValueChangeFinished = onSeekCommit,
            valueRange = 0f..sliderMax,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.24f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatDuration(displayPos),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White.copy(alpha = 0.90f)
        )
        Text(
            text = endLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White.copy(alpha = 0.90f),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onToggleRemainingTime)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

private fun enterPipMode(activity: Activity?) {
    if (activity == null) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        runCatching { activity.enterPictureInPictureMode(params) }
    }
}

private fun readBatteryStatus(context: Context): Pair<Int, Boolean> {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        ?: return -1 to false
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
    return pct to charging
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    } catch (_: Exception) {
        null
    }
}
