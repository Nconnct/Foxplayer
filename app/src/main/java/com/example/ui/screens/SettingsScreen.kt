package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DuplicateDisplayMode
import com.example.data.local.ScanFolderEntity
import com.example.data.local.SubtitleColorChoice
import com.example.data.local.SubtitleFontChoice
import com.example.data.local.UserSettings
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

@Composable
fun SettingsScreen(
    settings: UserSettings,
    folders: List<ScanFolderEntity>,
    statusMessage: String?,
    onDuplicateModeChange: (DuplicateDisplayMode) -> Unit,
    onSaveTmdbKey: (String) -> Unit,
    onToggleAiRecognition: (Boolean) -> Unit,
    onSubtitleFontChange: (SubtitleFontChoice) -> Unit,
    onSubtitleSizeChange: (Float) -> Unit,
    onSubtitleColorChange: (SubtitleColorChoice) -> Unit,
    onRefreshPosters: () -> Unit,
    onAddFolderClick: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tmdbInput by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
    var showKeyPlain by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "FOXPLAYER SETTINGS",
                style = MaterialTheme.typography.displayMedium,
                color = Color.White
            )
            if (!statusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianElevated,
                    border = BorderStroke(0.8.dp, AiSparkEmerald),
                    modifier = Modifier.clickable(onClick = onClearStatus)
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AiSparkEmerald,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // AI Recognition & Optional TMDB Key
        item {
            SettingsCard(title = "AI Recognition & Original Posters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AiSparkEmerald)
                        Column {
                            Text("Gemini AI Title Recognition", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "Fixes typos (e.g. 'braking bd'), acronyms, and anime seasons",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = settings.aiRecognitionEnabled,
                        onCheckedChange = onToggleAiRecognition,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NetflixCrimson),
                        modifier = Modifier.testTag("ai_toggle_switch")
                    )
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = tmdbInput,
                    onValueChange = { tmdbInput = it },
                    label = { Text("Optional TMDB API Key / Bearer Token") },
                    placeholder = { Text("Leave blank for keyless TVmaze / AniList / iTunes", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = FoxAmber) },
                    visualTransformation = if (showKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NetflixCrimson,
                        unfocusedBorderColor = BorderHairline,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tmdb_api_key_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onSaveTmdbKey(tmdbInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = NetflixCrimson),
                        modifier = Modifier.weight(1f).testTag("save_tmdb_key_button")
                    ) {
                        Text("Save Key")
                    }
                    OutlinedButton(
                        onClick = onRefreshPosters,
                        border = BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier.weight(1f).testTag("refresh_posters_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = FoxAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Refresh Posters", color = Color.White)
                    }
                }
            }
        }

        // Duplicate Display Mode
        item {
            SettingsCard(title = "Duplicate Handling Mode") {
                DuplicateDisplayMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDuplicateModeChange(mode) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.duplicateMode == mode,
                            onClick = { onDuplicateModeChange(mode) },
                            colors = RadioButtonDefaults.colors(selectedColor = NetflixCrimson, unselectedColor = TextSecondary)
                        )
                        Column(modifier = Modifier.padding(start = 6.dp)) {
                            Text(mode.label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                            Text(mode.description, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Subtitle Font Picker Preview
        item {
            SettingsCard(title = "Subtitle Font & Style") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Subtitles, contentDescription = null, tint = FoxAmber)
                    Text("Live Preview", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }

                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF060608),
                    border = BorderStroke(0.6.dp, BorderHairline)
                ) {
                    Text(
                        text = "Say my name. — Breaking Bad",
                        fontFamily = subtitleFontFamily(settings.subtitleFont),
                        fontSize = settings.subtitleSizeSp.sp,
                        color = Color(settings.subtitleColor.colorHex),
                        modifier = Modifier
                            .padding(16.dp)
                            .background(Color.Black.copy(alpha = settings.subtitleBackdropAlpha), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SubtitleFontChoice.entries) { font ->
                        val selected = settings.subtitleFont == font
                        FilterChip(
                            selected = selected,
                            onClick = { onSubtitleFontChange(font) },
                            label = {
                                Text(font.label, fontFamily = subtitleFontFamily(font))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NetflixCrimson,
                                selectedLabelColor = Color.White,
                                containerColor = ObsidianElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Size: ${settings.subtitleSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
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
                                selectedContainerColor = ObsidianElevated,
                                containerColor = ObsidianBg
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                selectedBorderColor = Color(col.colorHex),
                                borderColor = BorderHairline
                            )
                        )
                    }
                }
            }
        }

        // Connected Local SAF Folders
        item {
            SettingsCard(title = "Video Folders (${folders.size})") {
                if (folders.isEmpty()) {
                    Text(
                        text = "No folders connected yet. Add any folder from internal storage, SD card, or Downloads.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        folders.forEach { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ObsidianElevated, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Folder, contentDescription = null, tint = FoxAmber)
                                    Column {
                                        Text(folder.displayName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                                        Text("${folder.fileCount} videos", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                                IconButton(onClick = { onRemoveFolder(folder.uriString) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove folder", tint = NetflixCrimson)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onAddFolderClick,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth().testTag("settings_add_folder_button")
                ) {
                    Text("Connect Another Video Folder", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurface,
        border = BorderStroke(0.8.dp, BorderHairline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = FoxAmber,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            content()
        }
    }
}
