package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.local.DecoderMode
import com.example.data.local.EqualizerPreset
import com.example.data.local.PictureColorProfile
import com.example.data.local.PictureQualityMode
import com.example.data.local.UserSettings
import com.example.ui.player.EQ_BAND_LABELS
import com.example.ui.player.computeLoudnessGainMb
import com.example.ui.theme.AiSparkEmerald
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun AudioAndEqualizerSheetContent(
    player: Player,
    currentTracks: Tracks,
    settings: UserSettings,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onUpdateVolumeBoostPercent: (Int) -> Unit,
    onUpdateEqualizerEnabled: (Boolean) -> Unit,
    onUpdateEqualizerPreset: (EqualizerPreset) -> Unit,
    onUpdateEqualizerBand: (Int, Int) -> Unit
) {
    val audioGroups = currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    val boostPct = settings.volumeBoostPercent.coerceIn(100, 300)
    val gainDb = computeLoudnessGainMb(boostPct) / 100f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = AiSparkEmerald)
                Text("Audio, Boost 300% & Equalizer", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            OutlinedButton(
                onClick = onToggleMute,
                border = BorderStroke(1.dp, if (isMuted) NetflixCrimson else BorderHairline),
                modifier = Modifier.testTag("sheet_mute_button")
            ) {
                Text(if (isMuted) "Unmute" else "Mute", color = if (isMuted) NetflixCrimson else Color.White)
            }
        }

        // Volume Boost up to 300%
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            border = BorderStroke(0.8.dp, if (boostPct > 100) AiSparkEmerald.copy(alpha = 0.55f) else BorderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = FoxAmber, modifier = Modifier.size(18.dp))
                        Text("Volume Boost (up to 300%)", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (boostPct >= 250) NetflixCrimson.copy(alpha = 0.25f) else AiSparkEmerald.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = if (boostPct == 100) "100% (Normal)" else "$boostPct% (+${"%.1f".format(gainDb)} dB)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (boostPct >= 250) FoxAmber else AiSparkEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Slider(
                    value = boostPct.toFloat(),
                    onValueChange = { onUpdateVolumeBoostPercent(((it / 5f).roundToInt() * 5).coerceIn(100, 300)) },
                    valueRange = 100f..300f,
                    colors = SliderDefaults.colors(
                        thumbColor = if (boostPct >= 250) FoxAmber else AiSparkEmerald,
                        activeTrackColor = if (boostPct >= 250) FoxAmber else AiSparkEmerald,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier.testTag("volume_boost_slider")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(100 to "100%", 150 to "150%", 200 to "200%", 250 to "250%", 300 to "300% MAX")) { (pct, label) ->
                        FilterChip(
                            selected = boostPct == pct,
                            onClick = { onUpdateVolumeBoostPercent(pct) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (pct == 300) FoxAmber else AiSparkEmerald,
                                selectedLabelColor = Color.Black,
                                containerColor = ObsidianBg,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("volume_boost_chip_$pct")
                        )
                    }
                }
            }
        }

        // 5-Band Hardware Equalizer
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            border = BorderStroke(0.8.dp, if (settings.equalizerEnabled) FoxAmber.copy(alpha = 0.55f) else BorderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Equalizer, contentDescription = null, tint = FoxAmber, modifier = Modifier.size(18.dp))
                        Column {
                            Text("5-Band Equalizer", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                text = if (settings.equalizerEnabled) "Active • ${settings.equalizerPreset.label}" else "Bypassed (Flat)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settings.equalizerEnabled) AiSparkEmerald else TextMuted
                            )
                        }
                    }
                    Switch(
                        checked = settings.equalizerEnabled,
                        onCheckedChange = onUpdateEqualizerEnabled,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = FoxAmber),
                        modifier = Modifier.testTag("equalizer_enable_switch")
                    )
                }

                // Equalizer Presets
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }) { preset ->
                        FilterChip(
                            selected = settings.equalizerPreset == preset && settings.equalizerEnabled,
                            onClick = { onUpdateEqualizerPreset(preset) },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FoxAmber,
                                selectedLabelColor = Color.Black,
                                containerColor = ObsidianBg,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("eq_preset_${preset.name.lowercase()}")
                        )
                    }
                }

                // Mini 5-Bar Visual EQ Graph
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val bands = settings.equalizerBandsMb
                    EQ_BAND_LABELS.forEachIndexed { idx, freq ->
                        val lvl = bands.getOrElse(idx) { 0 }.coerceIn(-1200, 1200)
                        val norm = ((lvl + 1200) / 2400f).coerceIn(0.08f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height((28 * norm).dp.coerceAtLeast(3.dp))
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        if (settings.equalizerEnabled) {
                                            Brush.verticalGradient(listOf(FoxAmber, NetflixCrimson))
                                        } else {
                                            Brush.verticalGradient(listOf(TextMuted, TextMuted))
                                        }
                                    )
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(freq, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }

                // 5 Frequency Band Sliders (-12 dB .. +12 dB)
                val bands = settings.equalizerBandsMb
                EQ_BAND_LABELS.forEachIndexed { idx, freqLabel ->
                    val currentMb = bands.getOrElse(idx) { 0 }
                    val db = currentMb / 100f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = freqLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextSecondary,
                            modifier = Modifier.width(48.dp)
                        )
                        Slider(
                            value = currentMb.toFloat(),
                            onValueChange = { raw ->
                                val stepped = ((raw / 50f).roundToInt() * 50).coerceIn(-1200, 1200)
                                onUpdateEqualizerBand(idx, stepped)
                            },
                            valueRange = -1200f..1200f,
                            colors = SliderDefaults.colors(
                                thumbColor = if (settings.equalizerEnabled) FoxAmber else TextMuted,
                                activeTrackColor = if (settings.equalizerEnabled) FoxAmber else TextMuted,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("eq_band_slider_$idx")
                        )
                        Text(
                            text = if (db >= 0f) "+${"%.1f".format(db)}" else "%.1f".format(db),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (settings.equalizerEnabled) Color.White else TextMuted,
                            modifier = Modifier.width(38.dp)
                        )
                    }
                }
            }
        }

        // Audio Tracks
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

@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
fun ToolsAndQualitySheetContent(
    player: ExoPlayer,
    settings: UserSettings,
    activeDecoderName: String?,
    fitModeLabel: String,
    allFitModes: List<Pair<String, String>>,
    onSelectFitMode: (String) -> Unit,
    nightFilterLevel: Int,
    onCycleNightFilter: () -> Unit,
    isMirrored: Boolean,
    onToggleMirrored: () -> Unit,
    repeatOne: Boolean,
    onToggleRepeatOne: () -> Unit,
    sleepTimerRemainingSec: Int,
    sleepAtVideoEnd: Boolean,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onToggleSleepAtVideoEnd: () -> Unit,
    loopPointAMs: Long?,
    loopPointBMs: Long?,
    onSetLoopA: () -> Unit,
    onSetLoopB: () -> Unit,
    onClearLoop: () -> Unit,
    bookmarks: List<Pair<Long, String>>,
    onJumpBookmark: (Long) -> Unit,
    formatDurationFn: (Long) -> String,
    onUpdateAutoNext: (Boolean) -> Unit,
    onUpdateHardwareAcceleration: (Boolean) -> Unit,
    onUpdateDecoderMode: (DecoderMode) -> Unit,
    onUpdatePictureQualityMode: (PictureQualityMode) -> Unit,
    onUpdatePictureColorProfile: (PictureColorProfile) -> Unit
) {
    val vFmt = player.videoFormat
    val aFmt = player.audioFormat

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Decoder, Picture Quality & Pro Tools", style = MaterialTheme.typography.titleLarge, color = Color.White)

        // Hardware Acceleration & HW / SW Decoder Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            border = BorderStroke(0.8.dp, if (settings.decoderMode != DecoderMode.SW) AiSparkEmerald.copy(alpha = 0.48f) else FoxAmber.copy(alpha = 0.48f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = AiSparkEmerald, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Hardware Acceleration", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                text = settings.decoderMode.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = settings.hardwareAccelerationEnabled && settings.decoderMode != DecoderMode.SW,
                        onCheckedChange = onUpdateHardwareAcceleration,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AiSparkEmerald),
                        modifier = Modifier.testTag("player_hw_accel_switch")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecoderMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.decoderMode == mode,
                            onClick = { onUpdateDecoderMode(mode) },
                            label = { Text(mode.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (mode == DecoderMode.SW) FoxAmber else AiSparkEmerald,
                                selectedLabelColor = Color.Black,
                                containerColor = ObsidianBg,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("player_decoder_${mode.name.lowercase()}")
                        )
                    }
                }

                if (!activeDecoderName.isNullOrBlank()) {
                    Text(
                        text = "Active Decoder: $activeDecoderName",
                        style = MaterialTheme.typography.labelSmall,
                        color = AiSparkEmerald
                    )
                }
            }
        }

        // Maximum Picture Quality Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            border = BorderStroke(0.8.dp, if (settings.pictureQualityMode == PictureQualityMode.MAXIMUM) FoxAmber.copy(alpha = 0.52f) else BorderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Hd, contentDescription = null, tint = FoxAmber, modifier = Modifier.size(18.dp))
                    Column {
                        Text("Picture Quality & HDR Profile", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            text = settings.pictureQualityMode.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PictureQualityMode.entries) { qMode ->
                        FilterChip(
                            selected = settings.pictureQualityMode == qMode,
                            onClick = { onUpdatePictureQualityMode(qMode) },
                            label = { Text(qMode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FoxAmber,
                                selectedLabelColor = Color.Black,
                                containerColor = ObsidianBg,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("player_quality_${qMode.name.lowercase()}")
                        )
                    }
                }

                Text("Visual Color Enhancement", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PictureColorProfile.entries) { prof ->
                        FilterChip(
                            selected = settings.pictureColorProfile == prof,
                            onClick = { onUpdatePictureColorProfile(prof) },
                            label = { Text(prof.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NetflixCrimson,
                                selectedLabelColor = Color.White,
                                containerColor = ObsidianBg,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("player_color_profile_${prof.name.lowercase()}")
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = BorderHairline.copy(alpha = 0.5f))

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
                    onClick = { onSetSleepTimerMinutes(mins) },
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
                onClick = onToggleSleepAtVideoEnd,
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
                onClick = onSetLoopA,
                border = BorderStroke(1.dp, if (loopPointAMs != null) AiSparkEmerald else BorderHairline),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = loopPointAMs?.let { "A: ${formatDurationFn(it)}" } ?: "Set A",
                    color = Color.White
                )
            }
            OutlinedButton(
                onClick = onSetLoopB,
                border = BorderStroke(1.dp, if (loopPointBMs != null) AiSparkEmerald else BorderHairline),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = loopPointBMs?.let { "B: ${formatDurationFn(it)}" } ?: "Set B",
                    color = Color.White
                )
            }
            OutlinedButton(
                onClick = onClearLoop,
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Text("Clear", color = NetflixCrimson)
            }
        }

        // Screen & Playback Modes
        Text("Screen & Playback Modes", style = MaterialTheme.typography.titleSmall, color = Color.White)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = nightFilterLevel > 0,
                    onClick = onCycleNightFilter,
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
                    onClick = onToggleMirrored,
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
                    onClick = onToggleRepeatOne,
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

        // Aspect Ratio
        Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = Color.White)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(allFitModes) { (key, label) ->
                FilterChip(
                    selected = fitModeLabel == label,
                    onClick = { onSelectFitMode(key) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NetflixCrimson,
                        selectedLabelColor = Color.White,
                        containerColor = ObsidianBg,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        // Auto-play next episode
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

        if (bookmarks.isNotEmpty()) {
            Text("Session Bookmarks", style = MaterialTheme.typography.titleSmall, color = FoxAmber)
            bookmarks.forEach { (posMs, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianSurface)
                        .clickable { onJumpBookmark(posMs) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Text("Jump", color = AiSparkEmerald, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Real Media Stream & Decoder Specs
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
                Text("Stream, Decoder & Quality Specs", style = MaterialTheme.typography.labelLarge, color = FoxAmber)
                val res = if (vFmt != null && vFmt.width > 0) "${vFmt.width}x${vFmt.height}" else "Unknown"
                val vCodec = vFmt?.sampleMimeType ?: "N/A"
                val fps = if (vFmt != null && vFmt.frameRate > 0f) "%.2f fps".format(vFmt.frameRate) else "-"
                val bitrate = if (vFmt != null && vFmt.bitrate > 0) "${vFmt.bitrate / 1000} kbps" else "-"
                val aCodec = aFmt?.sampleMimeType ?: "N/A"
                val aCh = if (aFmt != null && aFmt.channelCount > 0) "${aFmt.channelCount}ch" else "-"
                Text("Video: $res • $fps • $bitrate • $vCodec", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("Audio: $aCodec • $aCh • Boost ${settings.volumeBoostPercent}%", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    "Engine: ${settings.decoderMode.label} • ${settings.pictureQualityMode.label}${activeDecoderName?.let { " ($it)" } ?: ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AiSparkEmerald
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
