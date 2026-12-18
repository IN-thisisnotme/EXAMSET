package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// [DEPRECATED 2026-12-16] Reason: Cloud cards restyled to native iOS tinted buttons. Restore if: Material3 OutlinedButton/TextButton styling is restored.
// import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
// import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BackupSnapshotEntity
import com.example.model.CloudAccountStatus
import com.example.model.CloudProviderType
import com.example.model.LinkedCloudFileStatus
import com.example.model.RemoteCloudBackupFile
import com.example.ui.components.IosTintedButton
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.MonospaceFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun VaultStatPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.6.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun LinkedCloudFileSyncCard(
    status: LinkedCloudFileStatus,
    onLinkFile: () -> Unit,
    onOpenExistingFile: () -> Unit,
    onSyncNow: () -> Unit,
    onRestore: () -> Unit,
    onUnlink: () -> Unit
) {
    val colors = ExamTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (status.isLinked) colors.tealLight.copy(alpha = 0.35f) else colors.blueLight.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, if (status.isLinked) colors.teal.copy(alpha = 0.6f) else colors.teal.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (status.isLinked) Icons.Default.CloudDone else Icons.Default.Link,
                    contentDescription = null,
                    tint = colors.teal,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quick Cloud File Sync (Zero Setup)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Text(
                        text = if (status.isLinked) {
                            status.displayName.ifBlank { "ExamSet_Live_Sync.examset.zip" }
                        } else {
                            "Pick a file in Google Drive, OneDrive, or Files once for 1-tap & automatic background sync — no Client ID required."
                        },
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = colors.inkMuted,
                        maxLines = if (status.isLinked) 2 else Int.MAX_VALUE,
                        overflow = if (status.isLinked) TextOverflow.Ellipsis else TextOverflow.Clip
                    )
                }
            }

            if (status.isLinked && status.lastSyncedAt > 0L) {
                val formatted = remember(status.lastSyncedAt) {
                    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(status.lastSyncedAt))
                }
                Text(
                    text = "Last synced: $formatted",
                    fontSize = 11.sp,
                    color = colors.tealDark,
                    fontWeight = FontWeight.Medium
                )
            }
            if (!status.lastError.isNullOrBlank()) {
                Text(
                    text = status.lastError,
                    fontSize = 11.sp,
                    color = colors.red
                )
            }

            if (!status.isLinked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onLinkFile,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("link_cloud_file_button")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create & Link Sync File (.examset.zip)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    IosTintedButton(
                        onClick = onOpenExistingFile,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_existing_cloud_file_button")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Open / Link Existing Sync File (.zip / .json)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onSyncNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sync_linked_cloud_file_button")
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Sync Now", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                    IosTintedButton(
                        onClick = onRestore,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("restore_linked_cloud_file_button")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("Restore", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                    IosTintedButton(
                        onClick = onOpenExistingFile,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_existing_linked_cloud_file_button")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("Open Existing", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                    IosTintedButton(
                        onClick = onLinkFile,
                        contentColor = colors.inkBold,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("New Sync File", fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                    }
                    IosTintedButton(
                        onClick = onUnlink,
                        contentColor = colors.red,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Unlink", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CloudProviderSyncCard(
    status: CloudAccountStatus,
    onConfigureClientId: () -> Unit,
    onConnect: () -> Unit,
    onSyncNow: () -> Unit,
    onBrowseBackups: () -> Unit,
    onDisconnect: () -> Unit
) {
    val colors = ExamTheme.colors
    val accent = if (status.provider == CloudProviderType.GOOGLE_DRIVE) Color(0xFF0F9D58) else Color(0xFF0078D4)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(0.8.dp, if (status.isConnected) accent.copy(alpha = 0.5f) else colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (status.isConnected) Icons.Default.CloudDone else Icons.Default.Cloud,
                        contentDescription = null,
                        tint = if (status.isConnected) accent else colors.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = status.provider.displayName,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        val sub = when {
                            status.isConnected && status.accountEmail.isNotBlank() -> status.accountEmail
                            status.isConnected -> "Connected"
                            status.hasClientIdConfigured -> "Client ID set — ready to connect"
                            else -> "Tap Client ID to configure OAuth"
                        }
                        Text(text = sub, fontSize = 11.sp, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                IconButton(onClick = onConfigureClientId, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = "Configure ${status.provider.displayName} Client ID", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                }
            }

            if (status.lastSyncedAt > 0L) {
                val formatted = remember(status.lastSyncedAt) {
                    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(status.lastSyncedAt))
                }
                Text("Last synced: $formatted", fontSize = 10.5.sp, color = colors.tealDark, fontWeight = FontWeight.Medium)
            }
            if (!status.lastError.isNullOrBlank()) {
                Text(status.lastError, fontSize = 10.5.sp, color = colors.red)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!status.isConnected) {
                    IosTintedButton(
                        onClick = onConfigureClientId,
                        contentColor = colors.inkBold,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Client ID", fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = if (status.hasClientIdConfigured) onConnect else onConfigureClientId,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (status.hasClientIdConfigured) "Connect Account" else "Setup & Connect",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Button(
                        onClick = onSyncNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Sync Now", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                    IosTintedButton(
                        onClick = onBrowseBackups,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("List Backups", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                    IosTintedButton(
                        onClick = onDisconnect,
                        contentColor = colors.red,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Disconnect", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
internal fun RemoteBackupRow(
    file: RemoteCloudBackupFile,
    onRestore: () -> Unit
) {
    val colors = ExamTheme.colors
    val dateStr = remember(file.modifiedAt) {
        if (file.modifiedAt > 0L) SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(file.modifiedAt)) else ""
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.blueLight,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(file.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.inkBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${file.provider.displayName} • ${formatBytes(file.sizeBytes)}${if (dateStr.isNotBlank()) " • $dateStr" else ""}",
                    fontSize = 10.5.sp,
                    color = colors.inkMuted
                )
            }
            IosTintedButton(onClick = onRestore, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Restore", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun SnapshotHistoryRow(
    snapshot: BackupSnapshotEntity,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = ExamTheme.colors
    val dateStr = remember(snapshot.createdAt) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(snapshot.createdAt))
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(0.6.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(4.dp), color = colors.tealLight) {
                        Text(
                            text = snapshot.provider.replace("_", " "),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(dateStr, fontSize = 10.5.sp, color = colors.inkMuted)
                }
                Spacer(modifier = Modifier.height(2.dp))
                val statsSummary = remember(snapshot.details, snapshot.papersCount, snapshot.notesCount, snapshot.sizeBytes) {
                    if (snapshot.details.contains("vocab", ignoreCase = true)) {
                        "${snapshot.details} • ${formatBytes(snapshot.sizeBytes)}"
                    } else {
                        "${snapshot.papersCount} sets • ${snapshot.notesCount} knowledge • ${formatBytes(snapshot.sizeBytes)}"
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = statsSummary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (snapshot.checksumSha256.isNotBlank()) {
                    Text(
                        text = "SHA-256: ${snapshot.checksumSha256.take(12)}…",
                        fontSize = 10.sp,
                        fontFamily = MonospaceFontFamily,
                        color = colors.inkMuted
                    )
                }
            }
            if (snapshot.localPath.isNotBlank()) {
                IosTintedButton(
                    onClick = onRestore,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Restore", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Delete snapshot", tint = colors.red, modifier = Modifier.size(16.dp))
            }
        }
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) String.format(Locale.US, "%.1f KB", kb)
    else String.format(Locale.US, "%.2f MB", kb / 1024.0)
}
