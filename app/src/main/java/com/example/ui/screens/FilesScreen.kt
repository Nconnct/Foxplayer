package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.AmbientBlurryBackdrop
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.FoxPlayLogoMark
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson
import com.example.ui.viewmodel.HomeUiState

@Composable
fun FilesScreen(
    uiState: HomeUiState,
    onAddStorageClick: () -> Unit,
    onAddFolderClick: () -> Unit,
    onPickVideosClick: () -> Unit,
    onRescanAllClick: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onOpenCleanup: () -> Unit
) {
    val foxColors = FoxTheme.colors
    val ambientPoster = uiState.series.firstOrNull()?.series?.posterUrl
        ?: uiState.movies.firstOrNull()?.item?.posterUrl

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBlurryBackdrop(posterUrl = ambientPoster)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FoxPlayLogoMark(size = 38.dp)
                    Text(
                        text = "Files & Sources",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = foxColors.textPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FluidGlassCircleButton(
                        icon = Icons.Filled.Refresh,
                        contentDescription = "Rescan folders",
                        enabled = !uiState.isScanning,
                        onClick = onRescanAllClick,
                        testTagName = "files_rescan_button"
                    )
                    FluidGlassCircleButton(
                        icon = Icons.Filled.Add,
                        contentDescription = "Add storage",
                        onClick = onAddStorageClick,
                        testTagName = "files_add_storage_button"
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Quick Import Pills
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FluidGlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onAddFolderClick)
                                .testTag("files_add_folder_card"),
                            shape = RoundedCornerShape(16.dp),
                            accentGlow = foxColors.accentCoral
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.CreateNewFolder, contentDescription = null, tint = foxColors.accentCoral)
                                Text("Add Folder", style = MaterialTheme.typography.titleSmall, color = foxColors.textPrimary)
                            }
                        }

                        FluidGlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onPickVideosClick)
                                .testTag("files_pick_videos_card"),
                            shape = RoundedCornerShape(16.dp),
                            accentGlow = Color(0xFF3B82F6)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.VideoFile, contentDescription = null, tint = Color(0xFF3B82F6))
                                Text("Pick Videos", style = MaterialTheme.typography.titleSmall, color = foxColors.textPrimary)
                            }
                        }
                    }
                }

                // Storage Cleanup & Deduplication Card
                item {
                    FluidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenCleanup)
                            .testTag("files_open_cleanup_card"),
                        shape = RoundedCornerShape(18.dp),
                        accentGlow = foxColors.accentEmerald
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CleaningServices,
                                contentDescription = null,
                                tint = foxColors.accentEmerald,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Storage Cleanup & Duplicates",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = foxColors.textPrimary
                                )
                                Text(
                                    text = if (uiState.duplicateItems.isEmpty()) "No duplicate video copies detected"
                                    else "${uiState.duplicateItems.size} duplicate group${if (uiState.duplicateItems.size == 1) "" else "s"} ready to review",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.duplicateItems.isNotEmpty()) foxColors.accentCoral else foxColors.textSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Cleanup",
                                tint = foxColors.textSecondary
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Connected Local Folders (${uiState.scanFolders.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = foxColors.textSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (uiState.scanFolders.isEmpty()) {
                    item {
                        FluidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Folder, contentDescription = null, tint = foxColors.textSecondary, modifier = Modifier.size(34.dp))
                                Text("No local folders linked yet", style = MaterialTheme.typography.titleMedium, color = foxColors.textPrimary)
                                Text(
                                    text = "Add a folder from Downloads, Movies, or SD Card to organize episodes & posters.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = foxColors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(uiState.scanFolders, key = { it.uriString }) { folder ->
                        FluidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Folder, contentDescription = null, tint = foxColors.accentCoral, modifier = Modifier.size(26.dp))
                                    Column {
                                        Text(
                                            text = folder.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = foxColors.textPrimary
                                        )
                                        Text(
                                            text = "${folder.fileCount} videos scanned",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = foxColors.textSecondary
                                        )
                                    }
                                }
                                IconButton(onClick = { onRemoveFolder(folder.uriString) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove folder", tint = NetflixCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
