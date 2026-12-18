package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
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
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.compose.ContentFrame
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.SubtitleColorChoice
import com.example.data.local.SubtitleFontChoice
import com.example.data.local.UserSettings
import com.example.data.scanner.VideoFormatCatalog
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
    onUpdateAutoNext: (Boolean) -> Unit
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
    val player = remember(context) {
        val dataSourceFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(true)
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory))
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

    // Audio Mute & Volume Boost (LoudnessEnhancer)
    var isMuted by remember { mutableStateOf(false) }
    var audioBoostGainMb by remember { mutableIntStateOf(0) } // 0, 350, 700, 1000 mB
    var audioSessionId by remember { mutableIntStateOf(C.AUDIO_SESSION_ID_UNSET) }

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

    // Immersive landscape mode + system bars hiding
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
            val item = mediaItem?.item
            if (item != null && player.duration > 0L) {
                onSaveProgress(item.id, player.currentPosition, player.duration)
            }
            player.release()
            activity?.requestedOrientation = origOrientation
            window?.let { w ->
                val lp = w.attributes
                lp.screenBrightness = origBrightness
                w.attributes = lp
                WindowCompat.getInsetsController(w, w.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Real audio volume boost via Android LoudnessEnhancer
    DisposableEffect(audioSessionId, audioBoostGainMb) {
        var enhancer: LoudnessEnhancer? = null
        if (audioBoostGainMb > 0 && audioSessionId > 0) {
            runCatching {
                enhancer = LoudnessEnhancer(audioSessionId).apply {
                    setTargetGain(audioBoostGainMb)
                    enabled = true
                }
            }
        }
        onDispose {
            runCatching { enhancer?.release() }
        }
    }

    // Sync Repeat Mode
    LaunchedEffect(repeatOne) {
        player.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    // Sync Mute state
    LaunchedEffect(isMuted) {
        player.volume = if (isMuted) 0f else 1f
    }

    // Orientation toggle from left floating pill
    LaunchedEffect(isPortraitMode, activity) {
        activity?.requestedOrientation = if (isPortraitMode) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    // Attach Player listener
    DisposableEffect(player) {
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
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // Load video + optional HTTP auth headers + external subtitle + resume position
    val targetUriString = overrideFileUri ?: mediaItem?.primaryFile?.sourcePath
    LaunchedEffect(targetUriString, externalSubtitleUri, authHeaders) {
        if (targetUriString.isNullOrBlank()) return@LaunchedEffect
        playerError = null
        autoNextCountdown = -1
        loopPointAMs = null
        loopPointBMs = null
        httpDataSourceFactory.setDefaultRequestProperties(authHeaders)
        val resumeAt = if (player.currentPosition > 0L) player.currentPosition else (mediaItem?.item?.resumePositionMs ?: 0L)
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

        player.setMediaItem(itemBuilder.build())
        player.prepare()
        if (resumeAt > 5_000L) {
            player.seekTo(resumeAt)
        }
        player.setPlaybackSpeed(playbackSpeed)
        player.playWhenReady = true
    }

    // Poll progress, A-B loop bounds, clock, and real battery status every 400ms
    LaunchedEffect(player, mediaItem?.item?.id, loopPointAMs, loopPointBMs) {
        var tick = 0
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        while (true) {
            currentPosMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.coerceAtLeast(0L)
            bufferedPct = if (durationMs > 0L) (player.bufferedPosition.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

            // A-B Loop enforcement
            val a = loopPointAMs
            val b = loopPointBMs
            if (a != null && b != null && b > a + 500L && currentPosMs >= b) {
                player.seekTo(a)
            }

            if (tick % 3 == 0) {
                clockLabel = sdf.format(Date())
                val (pct, chg) = readBatteryStatus(context)
                batteryPct = pct
                batteryCharging = chg
            }

            if (tick % 8 == 0 && mediaItem != null && durationMs > 0L && isPlaying) {
                onSaveProgress(mediaItem.item.id, currentPosMs, durationMs)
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
                                            val nextVol = (curVol + vStep).coerceIn(0, maxVol)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                            verticalAccum = 0f
                                            volumeFraction = nextVol.toFloat() / maxVol
                                            isMuted = nextVol == 0
                                            gestureHudType = GestureHudType.VOLUME
                                            gestureHudLabel = "${(volumeFraction * 100).toInt()}%"
                                        } else {
                                            volumeFraction = curVol.toFloat() / maxVol
                                            gestureHudType = GestureHudType.VOLUME
                                            gestureHudLabel = "${(volumeFraction * 100).toInt()}%"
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
                        if (sleepTimerRemainingSec > 0 || audioBoostGainMb > 0 || (loopPointAMs != null && loopPointBMs != null) || playbackSpeed != 1.0f) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (playbackSpeed != 1.0f) {
                                    Text(
                                        text = "${playbackSpeed}x",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF60A5FA)
                                    )
                                }
                                if (audioBoostGainMb > 0) {
                                    Text(
                                        text = "BOOST",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AiSparkEmerald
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
                        GlassGroupIconButton(
                            icon = Icons.Filled.Cast,
                            contentDescription = "Stream & cast info",
                            onClick = { activeSheet = PlayerSheet.TOOLS },
                            testTagName = "player_cast_button"
                        )
                        GlassGroupIconButton(
                            icon = Icons.Filled.PhotoCamera,
                            contentDescription = "Bookmark moment",
                            onClick = {
                                val label = formatDuration(currentPosMs)
                                if (bookmarks.none { abs(it.positionMs - currentPosMs) < 1500L }) {
                                    bookmarks = (bookmarks + VideoBookmark(currentPosMs, "Moment · $label"))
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
                    val showRestore = fitMode != FitMode.FIT || pinchScale > 1.03f || isMirrored
                    val showSkipIntro = mediaItem?.item?.seriesId != null &&
                        currentPosMs in 5_000L..140_000L && durationMs > 160_000L

                    if (showRestore || showSkipIntro) {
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
                                        .clickable {
                                            fitMode = FitMode.FIT
                                            pinchScale = 1f
                                            panOffset = Offset.Zero
                                            isMirrored = false
                                        }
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
                                        .clickable {
                                            val target = (currentPosMs + 85_000L).coerceAtMost(durationMs)
                                            player.seekTo(target)
                                        }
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

                    // 1. Arc Right-Aligned Quick Utility Strip (Audio, CC, Boost, PiP, Speed, Settings/Tools)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                            contentDescription = "Toggle voice boost",
                            onClick = {
                                audioBoostGainMb = if (audioBoostGainMb > 0) 0 else 700
                                arcToastText = if (audioBoostGainMb > 0) "Voice Boost 150%" else "Voice Boost Off"
                            },
                            tint = if (audioBoostGainMb > 0) AiSparkEmerald else Color.White,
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
                            contentDescription = "Player tools and features",
                            onClick = { activeSheet = PlayerSheet.TOOLS },
                            tint = if (sleepTimerRemainingSec > 0 || loopPointAMs != null || nightFilterLevel > 0) FoxAmber else Color.White,
                            testTagName = "player_more_button"
                        )
                    }

                    // 2. Full-Width Scrubber Slider + Corner Timestamps Underneath
                    val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                    val displayPos = if (seekDragTargetMs >= 0L) seekDragTargetMs else currentPosMs
                    val endLabel = if (showRemainingTime && durationMs > 0L) {
                        "-${formatDuration((durationMs - displayPos).coerceAtLeast(0L))}"
                    } else {
                        formatDuration(durationMs)
                    }

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(bufferedPct)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.30f))
                        )
                        Slider(
                            value = displayPos.toFloat().coerceIn(0f, sliderMax),
                            onValueChange = { pos -> seekDragTargetMs = pos.toLong() },
                            onValueChangeFinished = {
                                if (seekDragTargetMs >= 0L) {
                                    player.seekTo(seekDragTargetMs)
                                    seekDragTargetMs = -1L
                                }
                            },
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
                                .clickable { showRemainingTime = !showRemainingTime }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    // 3. Arc Centered Frosted Glass Pill Dock: [ Lock ] | [ -10s ] [ |< ] [ || ] [ >| ] [ +10s ] | [ Aspect ]
                    GlassShadeSurface(
                        shape = RoundedCornerShape(22.dp),
                        tintColor = Color(0x901C1E28),
                        highlightAlpha = 0.30f,
                        blurRadius = 22.dp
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
                    val audioGroups = remember(currentTracks) {
                        currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Audio & Volume Boost", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            OutlinedButton(
                                onClick = { isMuted = !isMuted },
                                border = BorderStroke(1.dp, BorderHairline)
                            ) {
                                Text(if (isMuted) "Unmute" else "Mute", color = if (isMuted) NetflixCrimson else Color.White)
                            }
                        }

                        Text("Volume Boost (Loudness Enhancer)", style = MaterialTheme.typography.titleSmall, color = FoxAmber)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "100%", 350 to "125%", 700 to "150%", 1000 to "200%").forEach { (gain, label) ->
                                FilterChip(
                                    selected = audioBoostGainMb == gain,
                                    onClick = { audioBoostGainMb = gain },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AiSparkEmerald,
                                        selectedLabelColor = Color.Black,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }

                        Text("Audio Tracks", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        if (audioGroups.isEmpty()) {
                            Text("Default audio track active", color = TextSecondary)
                        } else {
                            audioGroups.forEachIndexed { gIdx, group ->
                                for (tIdx in 0 until group.length) {
                                    val format = group.getTrackFormat(tIdx)
                                    val label = buildString {
                                        append(format.label ?: format.language?.let { Locale.forLanguageTag(it).displayLanguage } ?: "Track ${gIdx + 1}")
                                        if (format.channelCount > 0) append(" (${format.channelCount}ch)")
                                    }
                                    val selected = group.isTrackSelected(tIdx)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                player.trackSelectionParameters = player.trackSelectionParameters
                                                    .buildUpon()
                                                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, tIdx))
                                                    .build()
                                            }
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = null,
                                            colors = RadioButtonDefaults.colors(selectedColor = NetflixCrimson)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(label, color = Color.White)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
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
                    val vFmt = player.videoFormat
                    val aFmt = player.audioFormat
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Player Tools & Pro Features", style = MaterialTheme.typography.titleLarge, color = Color.White)

                        // Sleep Timer
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = FoxAmber, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (sleepTimerRemainingSec > 0) "Sleep Timer (${sleepTimerRemainingSec / 60}m ${sleepTimerRemainingSec % 60}s)"
                                else if (sleepAtVideoEnd) "Sleep Timer (End of Video)"
                                else "Sleep Timer",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "Off", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min").forEach { (mins, label) ->
                                val selected = !sleepAtVideoEnd && ((mins == 0 && sleepTimerRemainingSec == 0) || (mins > 0 && sleepTimerRemainingSec in ((mins - 1) * 60 + 1)..(mins * 60)))
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        sleepAtVideoEnd = false
                                        sleepTimerRemainingSec = mins * 60
                                    },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FoxAmber,
                                        selectedLabelColor = Color.Black,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                            FilterChip(
                                selected = sleepAtVideoEnd,
                                onClick = {
                                    sleepTimerRemainingSec = 0
                                    sleepAtVideoEnd = !sleepAtVideoEnd
                                },
                                label = { Text("End of Video") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FoxAmber,
                                    selectedLabelColor = Color.Black,
                                    containerColor = ObsidianBg,
                                    labelColor = TextSecondary
                                )
                            )
                        }

                        // A-B Scene Loop
                        Text("A-B Scene Loop", style = MaterialTheme.typography.titleSmall, color = FoxAmber)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { loopPointAMs = player.currentPosition },
                                border = BorderStroke(1.dp, if (loopPointAMs != null) AiSparkEmerald else BorderHairline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = loopPointAMs?.let { "A: ${formatDuration(it)}" } ?: "Set A",
                                    color = Color.White
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val pos = player.currentPosition
                                    if (loopPointAMs == null) {
                                        loopPointAMs = 0L
                                    }
                                    loopPointBMs = pos
                                },
                                border = BorderStroke(1.dp, if (loopPointBMs != null) AiSparkEmerald else BorderHairline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = loopPointBMs?.let { "B: ${formatDuration(it)}" } ?: "Set B",
                                    color = Color.White
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    loopPointAMs = null
                                    loopPointBMs = null
                                },
                                border = BorderStroke(1.dp, BorderHairline)
                            ) {
                                Text("Clear", color = NetflixCrimson)
                            }
                        }

                        // Quick Video Modes (Night Eye Filter, Mirror Flip, Repeat One)
                        Text("Screen & Playback Modes", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = nightFilterLevel > 0,
                                    onClick = { nightFilterLevel = (nightFilterLevel + 1) % 3 },
                                    leadingIcon = { Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(if (nightFilterLevel == 0) "Night Filter Off" else "Night Filter L$nightFilterLevel") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FoxAmber,
                                        selectedLabelColor = Color.Black,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = isMirrored,
                                    onClick = { isMirrored = !isMirrored },
                                    leadingIcon = { Icon(Icons.Filled.Flip, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Mirror Flip") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FoxAmber,
                                        selectedLabelColor = Color.Black,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = repeatOne,
                                    onClick = { repeatOne = !repeatOne },
                                    leadingIcon = {
                                        Icon(
                                            if (repeatOne) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(if (repeatOne) "Repeat: One" else "Repeat: Off") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AiSparkEmerald,
                                        selectedLabelColor = Color.Black,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }

                        // Aspect Modes
                        Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(FitMode.entries) { mode ->
                                FilterChip(
                                    selected = fitMode == mode,
                                    onClick = { fitMode = mode },
                                    label = { Text(mode.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NetflixCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }

                        // Auto-play next episode toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Auto-Play Next Episode", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("5-second countdown at episode end", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Switch(
                                checked = settings.autoPlayNextEpisode,
                                onCheckedChange = onUpdateAutoNext,
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AiSparkEmerald)
                            )
                        }

                        // Bookmarks
                        if (bookmarks.isNotEmpty()) {
                            Text("Session Bookmarks", style = MaterialTheme.typography.titleSmall, color = FoxAmber)
                            bookmarks.forEach { bm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianSurface)
                                        .clickable {
                                            player.seekTo(bm.positionMs)
                                            activeSheet = PlayerSheet.NONE
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(bm.label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    Text("Jump", color = AiSparkEmerald, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        // Real Media Stream / Codec Specs
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(0.6.dp, BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Stream & Codec Info", style = MaterialTheme.typography.labelLarge, color = FoxAmber)
                                val res = if (vFmt != null && vFmt.width > 0) "${vFmt.width}x${vFmt.height}" else "Unknown"
                                val vCodec = vFmt?.sampleMimeType ?: "N/A"
                                val fps = if (vFmt != null && vFmt.frameRate > 0f) "%.2f fps".format(vFmt.frameRate) else "-"
                                val aCodec = aFmt?.sampleMimeType ?: "N/A"
                                val aCh = if (aFmt != null && aFmt.channelCount > 0) "${aFmt.channelCount}ch" else "-"
                                Text("Video: $res • $fps • $vCodec", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text("Audio: $aCodec • $aCh", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                    }
                }

                PlayerSheet.NONE -> Unit
            }
        }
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
