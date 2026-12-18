package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DuplicateDisplayMode
import com.example.data.local.MediaFileEntity
import com.example.ui.components.AmbientBlurryBackdrop
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.QualityBadgePill
import com.example.ui.components.VersionCountPill
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson
import com.example.ui.viewmodel.HomeUiState

@Composable
fun CleanupScreen(
    uiState: HomeUiState,
    onBack: () -> Unit,
    onOverridePrimary: (String, Long, MediaFileEntity) -> Unit,
    onDeleteVariant: (MediaFileEntity, Boolean) -> Unit,
    onDuplicateModeChange: (DuplicateDisplayMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<MediaFileEntity?>(null) }

    val reclaimableBytes = remember(uiState.duplicateItems) {
        uiState.duplicateItems.sumOf { group ->
            group.files.filter { !it.isPrimary }.sumOf { it.fileSizeBytes }
        }
    }

    val foxColors = FoxTheme.colors
    Box(modifier = modifier.fillMaxSize()) {
        AmbientBlurryBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            ) {
                FluidGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    onClick = onBack,
                    visualSize = 42.dp,
                    iconSize = 24.dp,
                    testTagName = "cleanup_back_button"
                )
                Text(
                    text = "STORAGE CLEANUP",
                    style = MaterialTheme.typography.displayMedium,
                    color = foxColors.textPrimary
                )
            }
            Text(
                text = "3-Tier Deduplication • Manual overrides always beat auto-scoring",
                style = MaterialTheme.typography.bodyMedium,
                color = foxColors.textSecondary,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Summary Banner
            FluidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                tintColor = foxColors.glassTint,
                accentGlow = foxColors.accentCoral
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${uiState.duplicateItems.size} Duplicate Groups",
                            style = MaterialTheme.typography.titleMedium,
                            color = foxColors.textPrimary
                        )
                        Text(
                            text = "Reclaimable: ${formatBytes(reclaimableBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = foxColors.accentCoral
                        )
                    }
                    TextButton(
                        onClick = {
                            val next = when (uiState.settings.duplicateMode) {
                                DuplicateDisplayMode.CLEAN_PILL -> DuplicateDisplayMode.STRICT_HIDE
                                DuplicateDisplayMode.STRICT_HIDE -> DuplicateDisplayMode.SHOW_ALL
                                DuplicateDisplayMode.SHOW_ALL -> DuplicateDisplayMode.CLEAN_PILL
                            }
                            onDuplicateModeChange(next)
                        },
                        modifier = Modifier.testTag("toggle_dedupe_mode_button")
                    ) {
                        Text(
                            text = uiState.settings.duplicateMode.label,
                            color = foxColors.accentEmerald
                        )
                    }
                }
            }

            if (uiState.duplicateItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FluidGlassCard(
                            modifier = Modifier.size(80.dp),
                            shape = RoundedCornerShape(26.dp),
                            tintColor = foxColors.accentEmerald.copy(alpha = 0.14f),
                            accentGlow = foxColors.accentEmerald,
                            highlightAlpha = 0.28f
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CleaningServices,
                                    contentDescription = null,
                                    tint = foxColors.accentEmerald,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Text(
                            text = "Zero duplicate variants detected",
                            style = MaterialTheme.typography.titleMedium,
                            color = foxColors.textPrimary
                        )
                        Text(
                            text = "When 720p, 1080p, 4K, or (1) copies of the same movie or episode are scanned, you can review and clean them here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = foxColors.textMuted,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 14.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.duplicateItems, key = { it.item.id }) { group ->
                        FluidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            tintColor = foxColors.cardSurface.copy(alpha = 0.72f)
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
                                    Text(
                                        text = group.item.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = foxColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    VersionCountPill(count = group.variantCount)
                                }

                                group.files.sortedByDescending { it.qualityScore }.forEach { file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(foxColors.glassTintElevated.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = file.isPrimary,
                                            onClick = {
                                                onOverridePrimary(group.item.canonicalKey, group.item.id, file)
                                            },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = foxColors.accentCoral,
                                                unselectedColor = foxColors.textSecondary
                                            )
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = file.fileName,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = foxColors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Score ${file.qualityScore} • ${formatBytes(file.fileSizeBytes)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (file.isPrimary) foxColors.accentEmerald else foxColors.textSecondary
                                                )
                                                file.resolutionTag?.let { QualityBadgePill(label = it) }
                                                file.codecTag?.let { QualityBadgePill(label = it) }
                                            }
                                        }
                                        if (!file.isPrimary) {
                                            IconButton(
                                                onClick = { pendingDelete = file },
                                                modifier = Modifier.testTag("delete_variant_${file.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "Remove duplicate",
                                                    tint = NetflixCrimson
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Primary version",
                                                tint = foxColors.accentEmerald,
                                                modifier = Modifier.padding(end = 12.dp).size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = foxColors.dialogSurface,
            title = { Text("Remove Duplicate Copy", color = foxColors.textPrimary) },
            text = {
                Text(
                    text = "Remove ${target.fileName} (${formatBytes(target.fileSizeBytes)}) from library only, or delete the file from storage?",
                    color = foxColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteVariant(target, true)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NetflixCrimson, contentColor = Color.White)
                ) {
                    Text("Delete File")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onDeleteVariant(target, false)
                        pendingDelete = null
                    }) {
                        Text("Hide Only", color = foxColors.accentCoral)
                    }
                    TextButton(onClick = { pendingDelete = null }) {
                        Text("Cancel", color = foxColors.textSecondary)
                    }
                }
            }
        )
    }
}
