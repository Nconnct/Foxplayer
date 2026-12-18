package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppThemeMode
import com.example.data.local.DecoderMode
import com.example.data.local.DuplicateDisplayMode
import com.example.data.local.EqualizerPreset
import com.example.data.local.MediaServerEntity
import com.example.data.local.PictureColorProfile
import com.example.data.local.PictureQualityMode
import com.example.data.local.ScanFolderEntity
import com.example.data.local.SubtitleColorChoice
import com.example.data.local.SubtitleFontChoice
import com.example.data.local.UserSettings
import com.example.ui.components.AiMatchPill
import com.example.ui.components.AmbientBlurryBackdrop
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.FoxWordmark
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.subtitleFontFamily
import kotlin.math.roundToInt

private enum class SettingsSheetType {
    NONE,
    APPEARANCE_THEME,
    GENERAL_DEDUPE,
    RESOURCE,
    AI_AND_TMDB,
    PLAYBACK_SPEED,
    ENGINE_QUALITY,
    AUDIO_EQUALIZER,
    PLAYER_UI,
    ASPECT_MODE,
    SUBTITLE_FONT,
    PRIVACY
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    folders: List<ScanFolderEntity>,
    servers: List<MediaServerEntity>,
    duplicateCount: Int,
    statusMessage: String?,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onDuplicateModeChange: (DuplicateDisplayMode) -> Unit,
    onSaveTmdbKey: (String) -> Unit,
    onToggleAiRecognition: (Boolean) -> Unit,
    onSubtitleFontChange: (SubtitleFontChoice) -> Unit,
    onSubtitleSizeChange: (Float) -> Unit,
    onSubtitleColorChange: (SubtitleColorChoice) -> Unit,
    onSubtitleBackdropAlphaChange: (Float) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onToggleGestures: (Boolean) -> Unit,
    onToggleClockBattery: (Boolean) -> Unit,
    onDefaultAspectChange: (String) -> Unit,
    onHoldSpeedChange: (Float) -> Unit,
    onSeekStepChange: (Int) -> Unit,
    onToggleAutoNext: (Boolean) -> Unit,
    onDecoderModeChange: (DecoderMode) -> Unit,
    onHardwareAccelerationChange: (Boolean) -> Unit,
    onPictureQualityChange: (PictureQualityMode) -> Unit,
    onPictureColorProfileChange: (PictureColorProfile) -> Unit,
    onVolumeBoostChange: (Int) -> Unit,
    onEqualizerEnabledChange: (Boolean) -> Unit,
    onEqualizerPresetChange: (EqualizerPreset) -> Unit,
    onRefreshPosters: () -> Unit,
    onClearMatchCache: () -> Unit,
    onOpenCleanup: () -> Unit,
    onOpenAddStorage: () -> Unit,
    onAddFolderClick: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    var activeSheet by remember { mutableStateOf(SettingsSheetType.NONE) }

    Box(modifier = modifier.fillMaxSize()) {
        AmbientBlurryBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Centered "Settings" top bar + quick Light/Dark toggle (left) + AI refresh (right)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                FluidGlassCircleButton(
                    icon = if (foxColors.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = if (foxColors.isDark) "Switch to Light Theme" else "Switch to Dark Theme",
                    onClick = {
                        onThemeModeChange(if (foxColors.isDark) AppThemeMode.LIGHT else AppThemeMode.DARK)
                    },
                    visualSize = 42.dp,
                    iconSize = 20.dp,
                    tint = foxColors.accentCoral,
                    testTagName = "settings_quick_theme_toggle",
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = foxColors.textPrimary,
                    modifier = Modifier.align(Alignment.Center)
                )
                FluidGlassCircleButton(
                    icon = Icons.Filled.AutoAwesome,
                    contentDescription = "Refresh AI posters",
                    onClick = onRefreshPosters,
                    visualSize = 42.dp,
                    iconSize = 20.dp,
                    tint = foxColors.accentEmerald,
                    testTagName = "settings_refresh_posters_top",
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!statusMessage.isNullOrBlank()) {
                    item {
                        FluidGlassCard(
                            shape = RoundedCornerShape(14.dp),
                            tintColor = foxColors.accentEmerald.copy(alpha = 0.16f),
                            accentGlow = foxColors.accentEmerald,
                            highlightAlpha = 0.34f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onClearStatus)
                        ) {
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = foxColors.accentEmerald,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Hero Feature Banner Card in Fluid Glass
                item {
                    FluidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeSheet = SettingsSheetType.AI_AND_TMDB },
                        shape = RoundedCornerShape(22.dp),
                        tintColor = foxColors.glassTint,
                        accentGlow = foxColors.accentCoral,
                        highlightAlpha = 0.28f,
                        blurRadius = 22.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(182.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_cinema_1797542030713),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (foxColors.isDark) 0.28f else 0.18f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            if (foxColors.isDark) {
                                                listOf(
                                                    Color(0x992D151B),
                                                    Color(0xB8112A36),
                                                    Color(0xD60E151B)
                                                )
                                            } else {
                                                listOf(
                                                    Color(0xCCFFFFFF),
                                                    Color(0xCCF3F6FB),
                                                    Color(0xE8F8F9FC)
                                                )
                                            }
                                        )
                                    )
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FoxWordmark(fontScale = 1.0f)
                                    AiMatchPill()
                                }

                                Text(
                                    text = "Smart AI Movie & Series Posters",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = foxColors.textPrimary
                                )

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { activeSheet = SettingsSheetType.AI_AND_TMDB }
                                        .testTag("settings_banner_ai_button"),
                                    shape = RoundedCornerShape(50),
                                    color = if (foxColors.isDark) Color.White else foxColors.textPrimary
                                ) {
                                    Text(
                                        text = "Configure AI & TMDB",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (foxColors.isDark) ObsidianBg else Color.White,
                                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp)
                                    )
                                }

                                Text(
                                    text = if (settings.tmdbApiKey.isBlank()) "Using Gemini AI + keyless TVmaze / AniList / iTunes"
                                    else "Gemini AI + Custom TMDB Key Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = foxColors.accentCoral
                                )
                            }
                        }
                    }
                }

                // Playback & AI Engine Toggle Card
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FluidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            tintColor = foxColors.cardSurface.copy(alpha = 0.78f),
                            accentGlow = foxColors.accentEmerald
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayCircleOutline,
                                        contentDescription = null,
                                        tint = foxColors.textPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "AI Recognition Engine",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = foxColors.textPrimary
                                    )
                                }
                                Switch(
                                    checked = settings.aiRecognitionEnabled,
                                    onCheckedChange = onToggleAiRecognition,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = foxColors.accentEmerald
                                    ),
                                    modifier = Modifier.testTag("ai_toggle_switch")
                                )
                            }
                        }
                        Text(
                            text = "Gemini AI identifies messy filenames, fixes typos, and fetches posters...",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = foxColors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }

            // Grouped Section 1 (Appearance / General / Resource / Sources / AI & Posters)
            item {
                SettingsGroupCard(
                    rows = listOf(
                        SettingsRowItem(
                            icon = if (foxColors.isDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                            title = "Appearance",
                            trailingSummary = settings.themeMode.label,
                            testTag = "settings_row_appearance",
                            onClick = { activeSheet = SettingsSheetType.APPEARANCE_THEME }
                        ),
                        SettingsRowItem(
                            icon = Icons.Filled.Settings,
                            title = "General",
                            trailingSummary = settings.duplicateMode.label.substringBefore(" ("),
                            testTag = "settings_row_general",
                            onClick = { activeSheet = SettingsSheetType.GENERAL_DEDUPE }
                        ),
                        SettingsRowItem(
                            icon = Icons.Filled.Storage,
                            title = "Resource",
                            trailingSummary = if (duplicateCount > 0) "$duplicateCount dupes" else "Clean",
                            testTag = "settings_row_resource",
                            onClick = { activeSheet = SettingsSheetType.RESOURCE }
                        ),
                        SettingsRowItem(
                            icon = Icons.Filled.CloudDownload,
                            title = "Sources",
                            trailingSummary = "${folders.size} folders • ${servers.size} servers",
                            testTag = "settings_row_sources",
                            onClick = onOpenAddStorage
                        ),
                        SettingsRowItem(
                            icon = Icons.Filled.AutoAwesome,
                            title = "AI & TMDB Posters",
                            trailingSummary = if (settings.tmdbApiKey.isBlank()) "Keyless" else "TMDB Set",
                            testTag = "settings_row_ai",
                            onClick = { activeSheet = SettingsSheetType.AI_AND_TMDB }
                        )
                    )
                )
            }

            // Grouped Section 2 (Playback / HW-SW & Max Quality / Equalizer & 300% Boost / Player UI / Aspect / Subtitle)
            item {
                SettingsGroupCard(
                    rows = listOf(
                        SettingsRowItem(
                            icon = Icons.Filled.PlayCircleOutline,
                            title = "Playback",
                            trailingSummary = "${settings.defaultPlaybackSpeed}x • Hold ${settings.holdPlaybackSpeed}x",
                            testTag = "settings_row_playback",
                            onClick = { activeSheet = SettingsSheetType.PLAYBACK_SPEED }
                        ),
                        SettingsRowItem(
                            icon = Icons.Filled.Memory,
                            title = "Decoder & Picture Quality",
                            trailingSummary = "${settings.decoderMode.shortLabel} • ${settings.pictureQualityMode.shortLabel}",
                            testTag = "settings_row_decoder_quality",
                            onClick = { activeSheet = SettingsSheetType.ENGINE_QUALITY }
                        ),
                        SettingsRowItem(
                            icon = Icons.Filled.Equalizer,
                            title = "Equalizer & Volume Boost",
                            trailingSummary = "${settings.volumeBoostPercent}% • ${if (settings.equalizerEnabled) settings.equalizerPreset.label else "EQ Off"}",
                            testTag = "settings_row_audio_eq",
                            onClick = { activeSheet = SettingsSheetType.AUDIO_EQUALIZER }
                        ),
                        SettingsRowItem(
                            icon = Icons.Filled.Tune,
                            title = "Player UI",
                            trailingSummary = if (settings.gesturesEnabled) "Gestures On" else "Locked",
                            testTag = "settings_row_player_ui",
                            onClick = { activeSheet = SettingsSheetType.PLAYER_UI }
                        ),
                        SettingsRowItem(
                            icon = Icons.Filled.AspectRatio,
                            title = "Aspect & Screen",
                            trailingSummary = settings.defaultAspectMode,
                            testTag = "settings_row_aspect",
                            onClick = { activeSheet = SettingsSheetType.ASPECT_MODE }
                        ),
                        SettingsRowItem(
                            icon = Icons.Filled.Subtitles,
                            title = "Subtitle Styling",
                            trailingSummary = "${settings.subtitleFont.label.substringBefore(" ")} • ${settings.subtitleSizeSp.toInt()}sp",
                            testTag = "settings_row_subtitles",
                            onClick = { activeSheet = SettingsSheetType.SUBTITLE_FONT }
                        )
                    )
                )
            }

            // Grouped Section 3 (Privacy & Security)
            item {
                SettingsGroupCard(
                    rows = listOf(
                        SettingsRowItem(
                            icon = Icons.Filled.Security,
                            title = "Privacy & Security",
                            trailingSummary = "SAF + App Check",
                            testTag = "settings_row_privacy",
                            onClick = { activeSheet = SettingsSheetType.PRIVACY }
                        )
                    )
                )
            }
        }
        }
    }

    // Functional Bottom Sheets for every Settings Group
    if (activeSheet != SettingsSheetType.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = SettingsSheetType.NONE },
            containerColor = foxColors.dialogSurface
        ) {
            when (activeSheet) {
                SettingsSheetType.APPEARANCE_THEME -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Theme & Fluid Glass", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        AppThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) NetflixCrimson.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable {
                                        onThemeModeChange(mode)
                                        activeSheet = SettingsSheetType.NONE
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .testTag("theme_mode_${mode.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        onThemeModeChange(mode)
                                        activeSheet = SettingsSheetType.NONE
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = NetflixCrimson,
                                        unselectedColor = foxColors.textSecondary
                                    )
                                )
                                Column(modifier = Modifier.padding(start = 6.dp)) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = foxColors.textPrimary
                                    )
                                    Text(
                                        text = mode.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = foxColors.textSecondary
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.GENERAL_DEDUPE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Duplicate Display Mode", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        DuplicateDisplayMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onDuplicateModeChange(mode) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.duplicateMode == mode,
                                    onClick = { onDuplicateModeChange(mode) },
                                    colors = RadioButtonDefaults.colors(selectedColor = NetflixCrimson, unselectedColor = foxColors.textSecondary)
                                )
                                Column(modifier = Modifier.padding(start = 6.dp)) {
                                    Text(mode.label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = foxColors.textPrimary)
                                    Text(mode.description, style = MaterialTheme.typography.labelSmall, color = foxColors.textSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.RESOURCE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Storage & Resources", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        Button(
                            onClick = {
                                activeSheet = SettingsSheetType.NONE
                                onOpenCleanup()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NetflixCrimson, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Storage Cleanup ($duplicateCount duplicates)")
                        }
                        OutlinedButton(
                            onClick = {
                                onClearMatchCache()
                                activeSheet = SettingsSheetType.NONE
                            },
                            border = BorderStroke(1.dp, foxColors.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Clear AI & Poster Match Cache", color = foxColors.textPrimary)
                        }

                        if (folders.isNotEmpty()) {
                            Text("Connected Folders", style = MaterialTheme.typography.titleSmall, color = foxColors.accentCoral)
                            folders.forEach { folder ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(foxColors.cardSurface, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Folder, contentDescription = null, tint = foxColors.accentCoral)
                                        Text("${folder.displayName} (${folder.fileCount})", color = foxColors.textPrimary)
                                    }
                                    IconButton(onClick = { onRemoveFolder(folder.uriString) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove folder", tint = NetflixCrimson)
                                    }
                                }
                            }
                        }

                        TextButton(
                            onClick = {
                                activeSheet = SettingsSheetType.NONE
                                onAddFolderClick()
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Add Folder", color = foxColors.accentCoral)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }

                SettingsSheetType.AI_AND_TMDB -> {
                    var tmdbInput by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
                    var showPlain by remember { mutableStateOf(false) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("AI Recognition & TMDB Key", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        OutlinedTextField(
                            value = tmdbInput,
                            onValueChange = { tmdbInput = it },
                            label = { Text("Optional TMDB API Key / Bearer Token") },
                            placeholder = { Text("Leave blank for keyless TVmaze / AniList / iTunes", color = foxColors.textMuted) },
                            leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = foxColors.accentCoral) },
                            trailingIcon = {
                                TextButton(onClick = { showPlain = !showPlain }) {
                                    Text(if (showPlain) "Hide" else "Show", color = foxColors.textSecondary)
                                }
                            },
                            visualTransformation = if (showPlain) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NetflixCrimson,
                                unfocusedBorderColor = foxColors.divider,
                                focusedTextColor = foxColors.textPrimary,
                                unfocusedTextColor = foxColors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tmdb_api_key_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSaveTmdbKey(tmdbInput)
                                    activeSheet = SettingsSheetType.NONE
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NetflixCrimson, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("save_tmdb_key_button")
                            ) {
                                Text("Save Key")
                            }
                            OutlinedButton(
                                onClick = {
                                    onRefreshPosters()
                                    activeSheet = SettingsSheetType.NONE
                                },
                                border = BorderStroke(1.dp, foxColors.divider),
                                modifier = Modifier.weight(1f).testTag("refresh_posters_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = foxColors.accentCoral, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Refresh Posters", color = foxColors.textPrimary)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.PLAYBACK_SPEED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Default Playback Speed", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)) { spd ->
                                FilterChip(
                                    selected = settings.defaultPlaybackSpeed == spd,
                                    onClick = { onDefaultSpeedChange(spd) },
                                    label = { Text("${spd}x") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NetflixCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = foxColors.cardSurface,
                                        labelColor = foxColors.textSecondary
                                    )
                                )
                            }
                        }
                        Text("Tap & Hold Gesture Speed", style = MaterialTheme.typography.titleMedium, color = foxColors.accentCoral)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1.5f, 2.0f).forEach { holdSpd ->
                                FilterChip(
                                    selected = kotlin.math.abs(settings.holdPlaybackSpeed - holdSpd) < 0.05f,
                                    onClick = { onHoldSpeedChange(holdSpd) },
                                    label = { Text("Hold ${holdSpd}x") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = foxColors.accentCoral,
                                        selectedLabelColor = Color.Black,
                                        containerColor = foxColors.cardSurface,
                                        labelColor = foxColors.textSecondary
                                    )
                                )
                            }
                        }
                        Text("Double-Tap Seek Step", style = MaterialTheme.typography.titleMedium, color = foxColors.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 30).forEach { sec ->
                                FilterChip(
                                    selected = settings.doubleTapSeekSeconds == sec,
                                    onClick = { onSeekStepChange(sec) },
                                    label = { Text("${sec}s") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NetflixCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = foxColors.cardSurface,
                                        labelColor = foxColors.textSecondary
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-Play Next Episode", color = foxColors.textPrimary)
                            Switch(
                                checked = settings.autoPlayNextEpisode,
                                onCheckedChange = onToggleAutoNext,
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = foxColors.accentEmerald)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.ENGINE_QUALITY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Hardware Acceleration & Quality", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hardware Acceleration", style = MaterialTheme.typography.titleMedium, color = foxColors.textPrimary)
                                Text("Use dedicated GPU/SoC hardware codecs", style = MaterialTheme.typography.labelSmall, color = foxColors.textSecondary)
                            }
                            Switch(
                                checked = settings.hardwareAccelerationEnabled && settings.decoderMode != DecoderMode.SW,
                                onCheckedChange = onHardwareAccelerationChange,
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = foxColors.accentEmerald)
                            )
                        }
                        Text("Video Decoder Engine", style = MaterialTheme.typography.titleSmall, color = foxColors.accentCoral)
                        DecoderMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onDecoderModeChange(mode) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.decoderMode == mode,
                                    onClick = { onDecoderModeChange(mode) },
                                    colors = RadioButtonDefaults.colors(selectedColor = NetflixCrimson, unselectedColor = foxColors.textSecondary)
                                )
                                Column(modifier = Modifier.padding(start = 6.dp)) {
                                    Text(mode.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = foxColors.textPrimary)
                                    Text(mode.description, style = MaterialTheme.typography.labelSmall, color = foxColors.textSecondary)
                                }
                            }
                        }
                        Text("Picture Quality", style = MaterialTheme.typography.titleSmall, color = foxColors.accentCoral)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PictureQualityMode.entries) { qMode ->
                                FilterChip(
                                    selected = settings.pictureQualityMode == qMode,
                                    onClick = { onPictureQualityChange(qMode) },
                                    label = { Text(qMode.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = foxColors.accentCoral,
                                        selectedLabelColor = Color.Black,
                                        containerColor = foxColors.cardSurface,
                                        labelColor = foxColors.textSecondary
                                    )
                                )
                            }
                        }
                        Text("Picture Color Enhancement", style = MaterialTheme.typography.titleSmall, color = foxColors.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PictureColorProfile.entries) { prof ->
                                FilterChip(
                                    selected = settings.pictureColorProfile == prof,
                                    onClick = { onPictureColorProfileChange(prof) },
                                    label = { Text(prof.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NetflixCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = foxColors.cardSurface,
                                        labelColor = foxColors.textSecondary
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.AUDIO_EQUALIZER -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Equalizer & 300% Volume Boost", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        Text("Default Volume Boost: ${settings.volumeBoostPercent}%", style = MaterialTheme.typography.titleSmall, color = foxColors.accentEmerald)
                        Slider(
                            value = settings.volumeBoostPercent.toFloat(),
                            onValueChange = { onVolumeBoostChange(((it / 5f).roundToInt() * 5).coerceIn(100, 300)) },
                            valueRange = 100f..300f,
                            colors = SliderDefaults.colors(thumbColor = foxColors.accentEmerald, activeTrackColor = foxColors.accentEmerald)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(100, 150, 200, 250, 300)) { pct ->
                                FilterChip(
                                    selected = settings.volumeBoostPercent == pct,
                                    onClick = { onVolumeBoostChange(pct) },
                                    label = { Text("$pct%") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = foxColors.accentEmerald,
                                        selectedLabelColor = Color.Black,
                                        containerColor = foxColors.cardSurface,
                                        labelColor = foxColors.textSecondary
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable 5-Band Equalizer", style = MaterialTheme.typography.titleMedium, color = foxColors.textPrimary)
                            Switch(
                                checked = settings.equalizerEnabled,
                                onCheckedChange = onEqualizerEnabledChange,
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = foxColors.accentCoral)
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }) { preset ->
                                FilterChip(
                                    selected = settings.equalizerPreset == preset && settings.equalizerEnabled,
                                    onClick = { onEqualizerPresetChange(preset) },
                                    label = { Text(preset.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = foxColors.accentCoral,
                                        selectedLabelColor = Color.Black,
                                        containerColor = foxColors.cardSurface,
                                        labelColor = foxColors.textSecondary
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.PLAYER_UI -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Player UI & Gestures", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.TouchApp, contentDescription = null, tint = foxColors.accentCoral)
                                Column {
                                    Text("Touch Gestures", style = MaterialTheme.typography.titleMedium, color = foxColors.textPrimary)
                                    Text("Slide for brightness, volume & seek", style = MaterialTheme.typography.labelSmall, color = foxColors.textSecondary)
                                }
                            }
                            Switch(
                                checked = settings.gesturesEnabled,
                                onCheckedChange = onToggleGestures,
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NetflixCrimson)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Show Time & Battery in HUD", style = MaterialTheme.typography.titleMedium, color = foxColors.textPrimary)
                                Text("Display top-right clock & battery while controls are visible", style = MaterialTheme.typography.labelSmall, color = foxColors.textSecondary)
                            }
                            Switch(
                                checked = settings.showPlayerClockBattery,
                                onCheckedChange = onToggleClockBattery,
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NetflixCrimson)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.ASPECT_MODE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Default Aspect Ratio", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        listOf("FIT" to "Fit to Screen (Original)", "ZOOM" to "Fill / Crop to Screen", "STRETCH" to "Stretch to Screen").forEach { (key, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDefaultAspectChange(key) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.defaultAspectMode == key,
                                    onClick = { onDefaultAspectChange(key) },
                                    colors = RadioButtonDefaults.colors(selectedColor = NetflixCrimson)
                                )
                                Text(label, color = foxColors.textPrimary)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.SUBTITLE_FONT -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Subtitle Font & Style", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF060608),
                            border = BorderStroke(0.6.dp, foxColors.divider)
                        ) {
                            Text(
                                text = "In Ireland... — Peaky Blinders",
                                fontFamily = subtitleFontFamily(settings.subtitleFont),
                                fontSize = settings.subtitleSizeSp.sp,
                                color = Color(settings.subtitleColor.colorHex),
                                modifier = Modifier
                                    .padding(16.dp)
                                    .background(Color.Black.copy(alpha = settings.subtitleBackdropAlpha), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SubtitleFontChoice.entries) { font ->
                                FilterChip(
                                    selected = settings.subtitleFont == font,
                                    onClick = { onSubtitleFontChange(font) },
                                    label = { Text(font.label, fontFamily = subtitleFontFamily(font)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NetflixCrimson,
                                        selectedLabelColor = Color.White,
                                        containerColor = foxColors.cardSurface,
                                        labelColor = foxColors.textSecondary
                                    )
                                )
                            }
                        }
                        Text("Size: ${settings.subtitleSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = foxColors.textSecondary)
                        Slider(
                            value = settings.subtitleSizeSp,
                            onValueChange = onSubtitleSizeChange,
                            valueRange = 14f..32f,
                            colors = SliderDefaults.colors(thumbColor = NetflixCrimson, activeTrackColor = NetflixCrimson)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SubtitleColorChoice.entries) { col ->
                                val selected = settings.subtitleColor == col
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSubtitleColorChange(col) },
                                    label = { Text(col.label, color = Color(col.colorHex)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ObsidianBg,
                                        containerColor = ObsidianBg
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        selectedBorderColor = Color(col.colorHex),
                                        borderColor = foxColors.divider
                                    )
                                )
                            }
                        }
                        Text("Backdrop Opacity", style = MaterialTheme.typography.labelMedium, color = foxColors.textSecondary)
                        Slider(
                            value = settings.subtitleBackdropAlpha,
                            onValueChange = onSubtitleBackdropAlphaChange,
                            valueRange = 0f..0.9f,
                            colors = SliderDefaults.colors(thumbColor = foxColors.accentCoral, activeTrackColor = foxColors.accentCoral)
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.PRIVACY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Privacy & Security", style = MaterialTheme.typography.titleLarge, color = foxColors.textPrimary)
                        Text(
                            text = "• Zero-Permission Storage: FoxPlayer uses Android's Storage Access Framework (SAF), never requesting broad storage access.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = foxColors.textSecondary
                        )
                        Text(
                            text = "• Local Library DB: Your filenames, watch progress, and overrides stay on-device in SQLite Room.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = foxColors.textSecondary
                        )
                        Text(
                            text = "• Firebase App Check: Play Integrity / App Check secures Gemini AI recognition calls.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = foxColors.textSecondary
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.NONE -> Unit
            }
        }
    }
}

private data class SettingsRowItem(
    val icon: ImageVector,
    val title: String,
    val trailingSummary: String,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun SettingsGroupCard(
    rows: List<SettingsRowItem>
) {
    val foxColors = FoxTheme.colors
    FluidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        tintColor = foxColors.cardSurface.copy(alpha = 0.78f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = row.onClick)
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                        .testTag(row.testTag),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = row.icon,
                            contentDescription = null,
                            tint = foxColors.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = row.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = foxColors.textPrimary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (row.trailingSummary.isNotBlank()) {
                            Text(
                                text = row.trailingSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = foxColors.textMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = foxColors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 52.dp),
                        color = foxColors.divider.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
