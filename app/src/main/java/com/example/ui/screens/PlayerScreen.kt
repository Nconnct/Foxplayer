package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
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
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.SubtitleColorChoice
import com.example.data.local.SubtitleFontChoice
import com.example.data.local.UserSettings
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.subtitleFontFamily
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

private enum class PlayerSheet {
    NONE,
    SPEED,
    AUDIO,
    SUBTITLES
}

private enum class FitMode(val label: String, val scale: ContentScale) {
    FIT("Fit", ContentScale.Fit),
    FILL("Zoom", ContentScale.Crop),
    STRETCH("Stretch", ContentScale.FillBounds)
}

private enum class GestureHudType {
    NONE, BRIGHTNESS, VOLUME, SEEK
}

@androidx.annotation.OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    mediaItem: MediaItemWithFiles?,
    overrideFileUri: String?,
    nextEpisodeId: Long?,
    settings: UserSettings,
    onBack: () -> Unit,
    onPlayNextEpisode: (Long) -> Unit,
    onSaveProgress: (Long, Long, Long) -> Unit,
    onUpdateSubtitleFont: (SubtitleFontChoice) -> Unit,
    onUpdateSubtitleSize: (Float) -> Unit,
    onUpdateSubtitleColor: (SubtitleColorChoice) -> Unit,
    onUpdateSubtitleAlpha: (Float) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val player = remember(context) {
        ExoPlayer.Builder(context).build()
    }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(settings.defaultPlaybackSpeed) }
    var fitMode by remember { mutableStateOf(FitMode.FIT) }
    var isLocked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var activeSheet by remember { mutableStateOf(PlayerSheet.NONE) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var subtitleLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var externalSubtitleUri by remember { mutableStateOf<Uri?>(null) }
    var externalSubtitleName by remember { mutableStateOf<String?>(null) }
    var playerError by remember { mutableStateOf<String?>(null) }

    // Gesture feedback HUD state
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var gestureHudType by remember { mutableStateOf(GestureHudType.NONE) }
    var gestureHudLabel by remember { mutableStateOf("") }
    var seekDragTargetMs by remember { mutableLongStateOf(-1L) }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    var brightnessLevel by remember {
        val initial = activity?.window?.attributes?.screenBrightness
            ?.takeIf { it in 0f..1f } ?: 0.5f
        mutableFloatStateOf(initial)
    }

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

    // Attach Player listener
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onCues(cueGroup: CueGroup) {
                subtitleLines = cueGroup.cues.mapNotNull { cue ->
                    cue.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playerError = error.localizedMessage ?: "Unable to play this video format."
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // Load video + optional external subtitle + resume position
    val targetUriString = overrideFileUri ?: mediaItem?.primaryFile?.sourcePath
    LaunchedEffect(targetUriString, externalSubtitleUri) {
        if (targetUriString.isNullOrBlank()) return@LaunchedEffect
        playerError = null
        val resumeAt = if (player.currentPosition > 0L) player.currentPosition else (mediaItem?.item?.resumePositionMs ?: 0L)
        val itemBuilder = MediaItem.Builder().setUri(Uri.parse(targetUriString))

        externalSubtitleUri?.let { subUri ->
            val subName = externalSubtitleName ?: "External.srt"
            val mime = if (subName.lowercase(Locale.ROOT).endsWith(".vtt")) {
                MimeTypes.TEXT_VTT
            } else {
                MimeTypes.APPLICATION_SUBRIP
            }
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

    // Poll progress and persist every 3 seconds
    LaunchedEffect(player, mediaItem?.item?.id) {
        var tick = 0
        while (true) {
            currentPosMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.coerceAtLeast(0L)
            if (tick % 6 == 0 && mediaItem != null && durationMs > 0L && isPlaying) {
                onSaveProgress(mediaItem.item.id, currentPosMs, durationMs)
            }
            tick++
            delay(500L)
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, isPlaying, activeSheet, isLocked) {
        if (controlsVisible && isPlaying && activeSheet == PlayerSheet.NONE && !isLocked) {
            delay(3800L)
            controlsVisible = false
        }
    }

    // Auto-hide gesture HUD pill
    LaunchedEffect(gestureHudType, gestureHudLabel) {
        if (gestureHudType != GestureHudType.NONE) {
            delay(900L)
            if (seekDragTargetMs < 0L) {
                gestureHudType = GestureHudType.NONE
            }
        }
    }

    val titleText = mediaItem?.item?.displayTitle ?: "Playing Video"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .pointerInput(isLocked, containerSize) {
                detectTapGestures(
                    onTap = {
                        controlsVisible = !controlsVisible
                    },
                    onDoubleTap = { offset ->
                        if (isLocked) return@detectTapGestures
                        val isLeft = offset.x < containerSize.width / 2f
                        val delta = if (isLeft) -10_000L else 10_000L
                        val target = (player.currentPosition + delta).coerceIn(0L, player.duration.coerceAtLeast(0L))
                        player.seekTo(target)
                        gestureHudType = GestureHudType.SEEK
                        gestureHudLabel = if (isLeft) "-10s" else "+10s"
                    }
                )
            }
            .pointerInput(isLocked, containerSize, durationMs) {
                if (isLocked) return@pointerInput
                var horizontalAccum = 0f
                var verticalAccum = 0f
                var mode = 0 // 0=undecided, 1=horizontal seek, 2=left brightness, 3=right volume
                var startSeekPos = 0L

                detectDragGestures(
                    onDragStart = { startOffset ->
                        horizontalAccum = 0f
                        verticalAccum = 0f
                        mode = 0
                        startSeekPos = player.currentPosition
                        val _startX = startOffset.x
                        if (_startX >= 0f) {
                            // captured in drag
                        }
                    },
                    onDragEnd = {
                        if (mode == 1 && seekDragTargetMs >= 0L) {
                            player.seekTo(seekDragTargetMs)
                        }
                        seekDragTargetMs = -1L
                        gestureHudType = GestureHudType.NONE
                        mode = 0
                    },
                    onDragCancel = {
                        seekDragTargetMs = -1L
                        gestureHudType = GestureHudType.NONE
                        mode = 0
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (mode == 0) {
                            horizontalAccum += dragAmount.x
                            verticalAccum += dragAmount.y
                            if (abs(horizontalAccum) > 16f || abs(verticalAccum) > 16f) {
                                mode = if (abs(horizontalAccum) > abs(verticalAccum)) {
                                    1
                                } else if (change.position.x < containerSize.width / 2f) {
                                    2
                                } else {
                                    3
                                }
                            }
                        }
                        when (mode) {
                            1 -> {
                                horizontalAccum += dragAmount.x
                                val totalDur = player.duration.coerceAtLeast(0L)
                                if (totalDur > 0L && containerSize.width > 0) {
                                    val deltaMs = ((horizontalAccum / containerSize.width.toFloat()) * 90_000f).toLong()
                                    val target = (startSeekPos + deltaMs).coerceIn(0L, totalDur)
                                    seekDragTargetMs = target
                                    gestureHudType = GestureHudType.SEEK
                                    gestureHudLabel = "${formatDuration(target)} / ${formatDuration(totalDur)}"
                                }
                            }
                            2 -> {
                                val delta = -dragAmount.y / (containerSize.height.coerceAtLeast(1) * 0.75f)
                                brightnessLevel = (brightnessLevel + delta).coerceIn(0.04f, 1.0f)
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
                                val stepThreshold = (containerSize.height.coerceAtLeast(1) / (maxVol * 2f)).coerceAtLeast(12f)
                                verticalAccum -= dragAmount.y
                                if (abs(verticalAccum) >= stepThreshold) {
                                    val step = if (verticalAccum > 0) 1 else -1
                                    val nextVol = (curVol + step).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    verticalAccum = 0f
                                    gestureHudType = GestureHudType.VOLUME
                                    gestureHudLabel = "${((nextVol.toFloat() / maxVol) * 100).toInt()}%"
                                } else {
                                    gestureHudType = GestureHudType.VOLUME
                                    gestureHudLabel = "${((curVol.toFloat() / maxVol) * 100).toInt()}%"
                                }
                            }
                        }
                    }
                )
            }
    ) {
        // Video Surface
        ContentFrame(
            player = player,
            modifier = Modifier.fillMaxSize(),
            contentScale = fitMode.scale
        )

        // Live Custom Subtitle Overlay (uses user's selected bundled Google Font + size + color!)
        if (subtitleLines.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = if (controlsVisible && !isLocked) 118.dp else 28.dp,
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
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Gesture HUD Pill (Brightness / Volume / Seek Preview)
        AnimatedVisibility(
            visible = gestureHudType != GestureHudType.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianGlass,
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val icon = when (gestureHudType) {
                        GestureHudType.BRIGHTNESS -> Icons.Filled.Brightness6
                        GestureHudType.VOLUME -> Icons.Filled.VolumeUp
                        else -> Icons.Filled.FastForwardOrSeekIcon(gestureHudLabel)
                    }
                    Icon(icon, contentDescription = null, tint = FoxAmber, modifier = Modifier.size(22.dp))
                    Text(
                        text = gestureHudLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        // Error overlay if codec/URI fails
        if (playerError != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(12.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, NetflixCrimson)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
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

        // Lock-screen floating unlock pill
        if (isLocked && controlsVisible) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 16.dp),
                shape = RoundedCornerShape(50),
                color = ObsidianGlass,
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                IconButton(
                    onClick = { isLocked = false },
                    modifier = Modifier.testTag("player_unlock_button")
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = "Unlock screen", tint = FoxAmber)
                }
            }
        }

        // Main Netflix-style Player HUD Overlay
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
                            0.0f to ObsidianBg.copy(alpha = 0.78f),
                            0.25f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1.0f to ObsidianBg.copy(alpha = 0.88f)
                        )
                    )
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Exit player",
                                tint = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            mediaItem?.primaryFile?.resolutionTag?.let { res ->
                                Text(
                                    text = listOfNotNull(res, mediaItem.primaryFile?.codecTag).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FoxAmber
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                val next = FitMode.entries[(fitMode.ordinal + 1) % FitMode.entries.size]
                                fitMode = next
                            },
                            modifier = Modifier.testTag("player_aspect_button")
                        ) {
                            Icon(Icons.Filled.AspectRatio, contentDescription = "Aspect ${fitMode.label}", tint = Color.White)
                        }
                        IconButton(
                            onClick = { isLocked = true },
                            modifier = Modifier.testTag("player_lock_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Lock controls", tint = Color.White)
                        }
                    }
                }

                // Center Play / Rewind / Forward
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(36.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .background(ObsidianGlass, CircleShape)
                            .testTag("player_rewind_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (player.isPlaying) player.pause() else player.play()
                        },
                        modifier = Modifier
                            .size(68.dp)
                            .background(NetflixCrimson.copy(alpha = 0.92f), CircleShape)
                            .testTag("player_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val dur = player.duration.coerceAtLeast(0L)
                            player.seekTo((player.currentPosition + 10_000L).coerceAtMost(dur))
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .background(ObsidianGlass, CircleShape)
                            .testTag("player_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Bottom Scrubber & Action Chips
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                    val displayPos = if (seekDragTargetMs >= 0L) seekDragTargetMs else currentPosMs

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = formatDuration(displayPos),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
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
                                thumbColor = NetflixCrimson,
                                activeTrackColor = NetflixCrimson,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatDuration(durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerActionButton(
                            icon = Icons.Filled.Speed,
                            label = "${playbackSpeed}x",
                            testTag = "player_speed_button",
                            onClick = { activeSheet = PlayerSheet.SPEED }
                        )
                        PlayerActionButton(
                            icon = Icons.Filled.Audiotrack,
                            label = "Audio",
                            testTag = "player_audio_button",
                            onClick = { activeSheet = PlayerSheet.AUDIO }
                        )
                        PlayerActionButton(
                            icon = Icons.Filled.Subtitles,
                            label = "Subtitles & Font",
                            testTag = "player_subtitles_button",
                            onClick = { activeSheet = PlayerSheet.SUBTITLES }
                        )
                        if (nextEpisodeId != null) {
                            PlayerActionButton(
                                icon = Icons.Filled.SkipNext,
                                label = "Next Ep",
                                testTag = "player_next_episode_button",
                                onClick = { onPlayNextEpisode(nextEpisodeId) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheets for Speed, Audio Tracks, and Subtitles + Custom Font Picker
    if (activeSheet != PlayerSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = PlayerSheet.NONE },
            containerColor = ObsidianElevated
        ) {
            when (activeSheet) {
                PlayerSheet.SPEED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Playback Speed", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)) { spd ->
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Audio Tracks", style = MaterialTheme.typography.titleLarge, color = Color.White)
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
                                Text("Load .SRT / .VTT", color = FoxAmber)
                            }
                        }

                        // Off option + embedded/external tracks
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

                PlayerSheet.NONE -> Unit
            }
        }
    }
}

@Composable
private fun PlayerActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

private fun Icons.Filled.FastForwardOrSeekIcon(label: String) =
    if (label.startsWith("-")) Replay10 else Forward10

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
