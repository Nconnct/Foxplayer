package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.remote.MediaServerType
import com.example.data.repository.ScanProgress
import com.example.ui.components.AmbientBlurryBackdrop
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson

@Composable
fun AddStorageScreen(
    onBack: () -> Unit,
    onAddFolderClick: () -> Unit,
    onPickVideosClick: () -> Unit,
    onConnectServer: (
        serverType: MediaServerType,
        name: String,
        url: String,
        username: String,
        secret: String,
        onComplete: (Result<ScanProgress>) -> Unit
    ) -> Unit
) {
    var pendingServerType by remember { mutableStateOf<MediaServerType?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBlurryBackdrop()

        val foxColors = FoxTheme.colors
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Bar (< Add Storage)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                FluidGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    onClick = onBack,
                    testTagName = "add_storage_back",
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Text(
                    text = "Add Storage",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = foxColors.textPrimary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Local Section
            item {
                StorageGroupSection(
                    header = "Local",
                    items = listOf(
                        StorageRowSpec(
                            title = "Local Folder",
                            subtitle = "Scan a folder tree with zero broad permissions",
                            icon = Icons.Filled.Smartphone,
                            iconTint = Color(0xFF60A5FA),
                            testTag = "storage_local_folder",
                            onClick = {
                                onAddFolderClick()
                                onBack()
                            }
                        ),
                        StorageRowSpec(
                            title = "Select Video Files",
                            subtitle = "All formats: MP4, MKV, AVI, MOV, FLV, TS, WMV, WebM & streams",
                            icon = Icons.Filled.VideoFile,
                            iconTint = foxColors.accentCoral,
                            testTag = "storage_pick_videos",
                            onClick = {
                                onPickVideosClick()
                                onBack()
                            }
                        )
                    )
                )
            }

            // Network & Media Server Section
            item {
                StorageGroupSection(
                    header = "Network & Media Servers",
                    items = listOf(
                        StorageRowSpec(
                            title = "WebDAV / Alist",
                            subtitle = "Connect NAS, Alist, Synology or WebDAV share",
                            icon = Icons.Filled.Folder,
                            iconTint = Color(0xFF38BDF8),
                            testTag = "storage_webdav",
                            onClick = { pendingServerType = MediaServerType.WEBDAV }
                        ),
                        StorageRowSpec(
                            title = "Jellyfin",
                            subtitle = "Stream movies & shows from Jellyfin server",
                            icon = Icons.Filled.Dns,
                            iconTint = Color(0xFFA855F7),
                            testTag = "storage_jellyfin",
                            onClick = { pendingServerType = MediaServerType.JELLYFIN }
                        ),
                        StorageRowSpec(
                            title = "Emby",
                            subtitle = "Connect personal Emby media library",
                            icon = Icons.Filled.Storage,
                            iconTint = Color(0xFF22C55E),
                            testTag = "storage_emby",
                            onClick = { pendingServerType = MediaServerType.EMBY }
                        ),
                        StorageRowSpec(
                            title = "Plex",
                            subtitle = "Connect Plex Media Server with X-Plex-Token",
                            icon = Icons.Filled.Movie,
                            iconTint = Color(0xFFF59E0B),
                            testTag = "storage_plex",
                            onClick = { pendingServerType = MediaServerType.PLEX }
                        ),
                        StorageRowSpec(
                            title = "Direct Stream URL",
                            subtitle = "MP4, MKV, AVI, HLS (.m3u8), DASH (.mpd), RTSP streams",
                            icon = Icons.Filled.Http,
                            iconTint = NetflixCrimson,
                            testTag = "storage_direct_http",
                            onClick = { pendingServerType = MediaServerType.HTTP }
                        )
                    )
                )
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
                        onBack()
                    }
                }
            }
        )
    }
}

private data class StorageRowSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconTint: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun StorageGroupSection(
    header: String,
    items: List<StorageRowSpec>
) {
    val foxColors = FoxTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = foxColors.textSecondary,
            modifier = Modifier.padding(start = 6.dp)
        )
        FluidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            tintColor = foxColors.cardSurface.copy(alpha = 0.78f),
            highlightAlpha = 0.24f
        ) {
            Column {
                items.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = row.onClick)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag(row.testTag),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = row.iconTint.copy(alpha = 0.16f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = row.icon,
                                    contentDescription = null,
                                    tint = row.iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = foxColors.textPrimary
                            )
                            Text(
                                text = row.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = foxColors.textMuted
                            )
                        }
                    }
                    if (idx < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 66.dp),
                            color = foxColors.divider.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaServerConnectDialog(
    serverType: MediaServerType,
    onDismiss: () -> Unit,
    onConnect: (
        name: String,
        url: String,
        username: String,
        secret: String,
        onResult: (Result<ScanProgress>) -> Unit
    ) -> Unit
) {
    var name by remember { mutableStateOf(serverType.displayName) }
    var url by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var isConnecting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val needsUser = serverType == MediaServerType.WEBDAV ||
        serverType == MediaServerType.JELLYFIN ||
        serverType == MediaServerType.EMBY
    val needsSecret = serverType != MediaServerType.HTTP

    val foxColors = FoxTheme.colors

    AlertDialog(
        onDismissRequest = { if (!isConnecting) onDismiss() },
        containerColor = foxColors.dialogSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.CloudQueue, contentDescription = null, tint = foxColors.accentCoral)
                Text("Connect ${serverType.displayName}", color = foxColors.textPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(serverType.subtitle, style = MaterialTheme.typography.labelSmall, color = foxColors.textSecondary)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; errorMsg = null },
                    label = { Text(if (serverType == MediaServerType.HTTP) "Stream URL" else "Server URL") },
                    placeholder = { Text(serverType.defaultHintUrl, color = foxColors.textMuted) },
                    singleLine = true,
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (needsUser) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = {
                            Text(
                                if (serverType == MediaServerType.WEBDAV) "Username (optional)"
                                else "Username (leave blank for API Key)"
                            )
                        },
                        singleLine = true,
                        colors = dialogFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (needsSecret) {
                    OutlinedTextField(
                        value = secret,
                        onValueChange = { secret = it; errorMsg = null },
                        label = {
                            Text(
                                when (serverType) {
                                    MediaServerType.PLEX -> "X-Plex-Token"
                                    MediaServerType.WEBDAV -> "Password (optional)"
                                    else -> "Password or API Key"
                                }
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = NetflixCrimson
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isConnecting && url.isNotBlank(),
                onClick = {
                    isConnecting = true
                    errorMsg = null
                    onConnect(name, url, username, secret) { res ->
                        isConnecting = false
                        res.onFailure { err ->
                            errorMsg = err.localizedMessage ?: "Failed to connect to server."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NetflixCrimson, contentColor = Color.White)
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (isConnecting) "Connecting…" else "Connect & Scan")
            }
        },
        dismissButton = {
            TextButton(enabled = !isConnecting, onClick = onDismiss) {
                Text("Cancel", color = foxColors.textSecondary)
            }
        }
    )
}

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NetflixCrimson,
    unfocusedBorderColor = FoxTheme.colors.divider,
    focusedTextColor = FoxTheme.colors.textPrimary,
    unfocusedTextColor = FoxTheme.colors.textPrimary,
    focusedLabelColor = FoxTheme.colors.accentCoral,
    unfocusedLabelColor = FoxTheme.colors.textSecondary
)
