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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.MediaServerEntity
import com.example.data.remote.MediaServerType
import com.example.data.repository.ScanProgress
import com.example.ui.components.AmbientBlurryBackdrop
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.FluidGlassPillButton
import com.example.ui.components.FoxPlayLogoMark
import com.example.ui.components.QualityBadgePill
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson
import com.example.ui.viewmodel.HomeUiState

@Composable
fun ServersScreen(
    uiState: HomeUiState,
    onSyncServer: (MediaServerEntity) -> Unit,
    onRemoveServer: (Long) -> Unit,
    onConnectServer: (
        serverType: MediaServerType,
        name: String,
        url: String,
        username: String,
        secret: String,
        onComplete: (Result<ScanProgress>) -> Unit
    ) -> Unit
) {
    var showServerTypeMenu by remember { mutableStateOf(false) }
    var pendingServerType by remember { mutableStateOf<MediaServerType?>(null) }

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
                        text = "Media Servers",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = foxColors.textPrimary
                    )
                }

                FluidGlassCircleButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "Add media server",
                    onClick = { showServerTypeMenu = true },
                    testTagName = "servers_add_button"
                )
            }

            if (uiState.mediaServers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp)
                        .padding(bottom = 90.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Dns,
                            contentDescription = null,
                            tint = foxColors.accentCoral,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "No Media Servers Connected",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = foxColors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Connect Jellyfin, Emby, Plex, or WebDAV / Alist to stream and organize videos directly inside FoxPlayer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = foxColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        FluidGlassPillButton(
                            label = "Add Media Server",
                            onClick = { showServerTypeMenu = true },
                            testTagName = "servers_empty_add_button"
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.mediaServers, key = { it.id }) { server ->
                        FluidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            accentGlow = foxColors.accentCoral
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = server.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = foxColors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        QualityBadgePill(label = server.serverType, accentColor = foxColors.accentCoral)
                                    }
                                    Text(
                                        text = server.baseUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = foxColors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${server.itemCount} imported videos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = foxColors.textSecondary
                                    )
                                }

                                Row {
                                    IconButton(
                                        enabled = !uiState.isScanning,
                                        onClick = { onSyncServer(server) },
                                        modifier = Modifier.testTag("sync_server_${server.id}")
                                    ) {
                                        Icon(Icons.Filled.Sync, contentDescription = "Sync server", tint = foxColors.textPrimary)
                                    }
                                    IconButton(
                                        onClick = { onRemoveServer(server.id) },
                                        modifier = Modifier.testTag("remove_server_${server.id}")
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove server", tint = NetflixCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showServerTypeMenu) {
        Dialog(onDismissRequest = { showServerTypeMenu = false }) {
            FluidGlassCard(
                modifier = Modifier.widthIn(min = 240.dp, max = 300.dp),
                shape = RoundedCornerShape(20.dp),
                tintColor = foxColors.glassTintElevated,
                highlightAlpha = if (foxColors.isDark) 0.30f else 0.94f,
                blurRadius = 22.dp,
                elevation = if (foxColors.isDark) 18.dp else 10.dp
            ) {
                Column {
                    MediaServerType.entries.forEachIndexed { idx, type ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showServerTypeMenu = false
                                    pendingServerType = type
                                }
                                .padding(horizontal = 20.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = foxColors.textPrimary
                            )
                        }
                        if (idx < MediaServerType.entries.lastIndex) {
                            HorizontalDivider(color = foxColors.divider)
                        }
                    }
                }
            }
        }
    }

    pendingServerType?.let { serverType ->
        MediaServerConnectDialog(
            serverType = serverType,
            onDismiss = { pendingServerType = null },
            onConnect = { name, url, user, secret, done ->
                onConnectServer(serverType, name, url, user, secret) { res ->
                    done(res)
                    if (res.isSuccess) {
                        pendingServerType = null
                    }
                }
            }
        )
    }
}
