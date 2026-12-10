package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BackupSnapshotEntity
import com.example.model.AutoBackupSchedule
import com.example.model.BackupOperationState
import com.example.model.CloudProviderType
import com.example.ui.MainViewModel
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.VaultArchiveEngine

@Composable
fun BackupVaultCenterSection(
    viewModel: MainViewModel
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current

    val savedPapers by viewModel.savedPapers.collectAsStateWithLifecycle()
    val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val allAttempts by viewModel.allAttempts.collectAsStateWithLifecycle()
    val vocabularyDecks by viewModel.vocabularyDecks.collectAsStateWithLifecycle()
    val promptPresets by viewModel.promptPresets.collectAsStateWithLifecycle()
    val examCountdowns by viewModel.examCountdowns.collectAsStateWithLifecycle()
    val studyTodos by viewModel.studyTodos.collectAsStateWithLifecycle()
    val totalVocabWords = remember(vocabularyDecks) { vocabularyDecks.sumOf { it.entries.size } }
    val backupSnapshots by viewModel.backupSnapshots.collectAsStateWithLifecycle()
    val backupOpState by viewModel.backupOpState.collectAsStateWithLifecycle()
    val restorePreview by viewModel.restorePreview.collectAsStateWithLifecycle()
    val driveStatus by viewModel.driveStatus.collectAsStateWithLifecycle()
    val oneDriveStatus by viewModel.oneDriveStatus.collectAsStateWithLifecycle()
    val linkedCloudFileStatus by viewModel.linkedCloudFileStatus.collectAsStateWithLifecycle()
    val isNetworkTimeSynced by viewModel.isNetworkTimeSynced.collectAsStateWithLifecycle()
    val remoteCloudBackups by viewModel.remoteCloudBackups.collectAsStateWithLifecycle()
    val autoBackupSchedule by viewModel.autoBackupSchedule.collectAsStateWithLifecycle()

    var clientIdConfigProvider by remember { mutableStateOf<CloudProviderType?>(null) }
    var showUnlinkCloudFileConfirm by remember { mutableStateOf(false) }
    var pendingDisconnectProvider by remember { mutableStateOf<CloudProviderType?>(null) }
    var pendingDeleteSnapshot by remember { mutableStateOf<BackupSnapshotEntity?>(null) }

    val exportVaultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportVaultToUri(uri)
        }
    }

    val linkCloudFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.linkAndSyncCloudFile(uri)
        }
    }

    val importVaultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupUri(uri)
        }
    }

    val exportPresetsPackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPromptPresetsPackToUri(uri)
        }
    }

    val importPresetsPackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPromptPresetsPackFromUri(uri)
        }
    }

    restorePreview?.let { preview ->
        RestorePreviewDialog(
            preview = preview,
            onDismiss = { viewModel.dismissRestorePreview() },
            onConfirmRestore = { mode, mergeSettings -> viewModel.confirmRestore(mode, mergeSettings) }
        )
    }

    clientIdConfigProvider?.let { provider ->
        CloudClientIdConfigDialog(
            provider = provider,
            initialClientId = viewModel.getCloudClientId(provider),
            onSave = { cid ->
                viewModel.configureCloudClientId(provider, cid)
                clientIdConfigProvider = null
            },
            onDismiss = { clientIdConfigProvider = null }
        )
    }

    if (showUnlinkCloudFileConfirm) {
        AlertDialog(
            onDismissRequest = { showUnlinkCloudFileConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Unlink Quick Cloud File?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "ExamSet will stop syncing to \"${linkedCloudFileStatus.displayName.ifBlank { "this cloud file" }}\". Your existing backup file in Drive / OneDrive / Files will remain untouched."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.unlinkCloudFile()
                        showUnlinkCloudFileConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Unlink", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUnlinkCloudFileConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingDisconnectProvider?.let { provider ->
        AlertDialog(
            onDismissRequest = { pendingDisconnectProvider = null },
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Disconnect ${provider.displayName}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This removes your local OAuth sign-in token for ${provider.displayName}. Backups already uploaded to the cloud will not be deleted."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.disconnectCloud(provider)
                        pendingDisconnectProvider = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Disconnect", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDisconnectProvider = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingDeleteSnapshot?.let { snap ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSnapshot = null },
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Delete Local Snapshot?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Permanently delete \"${snap.fileName}\" (${formatBytes(snap.sizeBytes)}) from this device? Cloud copies are unaffected."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteLocalBackupSnapshot(snap)
                        pendingDeleteSnapshot = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteSnapshot = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
    ) {
        // 1. Streaming Backup Vault Hero Card
        Card(
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(tokens.cardBorderWidth, colors.teal.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardElevation),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.navyBanner)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = Color(0xFF5EEAD4), modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ExamSet Backup Vault (.examset.zip)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.navyBannerText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                Text(
                                    text = "Streaming archive • SHA-256 verified • Zero crash limit",
                                    fontSize = 11.sp,
                                    color = colors.navyBannerText.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Icon(Icons.Default.Shield, contentDescription = "Verified Archive", tint = Color(0xFF5EEAD4), modifier = Modifier.size(18.dp))
                }

                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Horizontally Scrollable Library Coverage Summary (includes Question Sets, Knowledge, Vocab, Folders, Attempts, Presets, Planner, Settings)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            VaultStatPill(label = "${savedPapers.size} Question Sets", color = colors.teal)
                        }
                        item {
                            VaultStatPill(label = "${studyNotes.size} Knowledge Sets", color = colors.tealDark)
                        }
                        item {
                            VaultStatPill(label = "${vocabularyDecks.size} Vocab ($totalVocabWords Words)", color = colors.teal)
                        }
                        item {
                            VaultStatPill(label = "${folders.size} Folders", color = colors.inkBold)
                        }
                        item {
                            VaultStatPill(label = "${allAttempts.size} Attempts", color = colors.green)
                        }
                        item {
                            VaultStatPill(label = "${promptPresets.size} Presets + Drafts", color = colors.amber)
                        }
                        item {
                            VaultStatPill(
                                label = "${examCountdowns.size} Countdowns • ${studyTodos.size} Tasks",
                                color = colors.tealDark
                            )
                        }
                        item {
                            VaultStatPill(label = "Theme & Preferences", color = colors.inkMuted)
                        }
                    }

                    // Live Operation Banner
                    when (val op = backupOpState) {
                        BackupOperationState.Idle -> Unit
                        is BackupOperationState.Running -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.blueLight,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.teal)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(op.phaseLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                                    }
                                    if (op.progress != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { op.progress },
                                            color = colors.teal,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                        is BackupOperationState.Success -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.greenLight,
                                border = BorderStroke(0.8.dp, colors.green.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(op.message, fontSize = 12.sp, color = colors.inkBold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { viewModel.clearBackupOpState() }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                        is BackupOperationState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.redLight,
                                border = BorderStroke(0.8.dp, colors.red.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(op.message, fontSize = 12.sp, color = colors.inkBold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { viewModel.clearBackupOpState() }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    // 1-Tap Sync Everything across Local Snapshot + every connected Cloud Target
                    Button(
                        onClick = { viewModel.syncAllConnectedTargets() },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryButtonBg,
                            contentColor = colors.primaryButtonText
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sync_all_targets_button")
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sync Everything Now (Library, Presets, Planner & Settings)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Primary Vault Actions (Single-Line Horizontally Scrollable Strip)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.createLocalVaultSnapshot() },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.teal,
                                contentColor = contrastOn(colors.teal)
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("create_vault_snapshot_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Local Vault", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }

                        Button(
                            onClick = { exportVaultLauncher.launch(VaultArchiveEngine.defaultVaultFileName()) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.tealDark,
                                contentColor = contrastOn(colors.tealDark)
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("export_vault_saf_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save to Drive / Files", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }

                        OutlinedButton(
                            onClick = { viewModel.shareVaultArchive(context) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("share_vault_zip_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = colors.teal, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share .zip File", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }

                        OutlinedButton(
                            onClick = {
                                importVaultLauncher.launch(arrayOf("application/zip", "application/json", "application/octet-stream", "*/*"))
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("restore_vault_picker_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, tint = colors.teal, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Vault / JSON", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // 2. Online Cloud Sync (Zero-Setup Cloud File Sync + Direct OAuth2 Google Drive & OneDrive)
        Card(
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(tokens.cardBorderWidth, colors.border),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardElevation)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = tokens.cardPaddingHorizontal,
                    vertical = tokens.cardPaddingVertical
                ),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ONLINE CLOUD SYNC",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkMuted,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Surface(
                        onClick = { viewModel.refreshNetworkTimeSync() },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isNetworkTimeSynced) colors.greenLight else colors.amberLight,
                        border = BorderStroke(
                            0.6.dp,
                            if (isNetworkTimeSynced) colors.green.copy(alpha = 0.45f) else colors.amber.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.testTag("refresh_network_time_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (isNetworkTimeSynced) colors.green else colors.amber,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isNetworkTimeSynced) "Online Time Synced" else "Time Pending",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh network time sync",
                                tint = colors.inkMuted,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Zero-Config Quick Cloud File Sync (Works immediately with Google Drive, OneDrive, Dropbox, Files)
                LinkedCloudFileSyncCard(
                    status = linkedCloudFileStatus,
                    onLinkFile = { linkCloudFileLauncher.launch("ExamSet_Live_Sync.examset.zip") },
                    onSyncNow = { viewModel.syncLinkedCloudFileNow() },
                    onRestore = { viewModel.restoreFromLinkedCloudFile() },
                    onUnlink = { showUnlinkCloudFileConfirm = true }
                )

                HorizontalDivider(color = colors.border.copy(alpha = 0.45f))

                Text(
                    text = "DIRECT OAUTH2 CLOUD SYNC (ADVANCED)",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkMuted,
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = "Optional: Connect your own Google Cloud or Microsoft Entra OAuth Client ID for direct API sync to your cloud app folder.",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted
                )

                CloudProviderSyncCard(
                    status = driveStatus,
                    onConfigureClientId = { clientIdConfigProvider = CloudProviderType.GOOGLE_DRIVE },
                    onConnect = { viewModel.startCloudOAuth(context, CloudProviderType.GOOGLE_DRIVE) },
                    onSyncNow = { viewModel.syncVaultToCloud(CloudProviderType.GOOGLE_DRIVE) },
                    onBrowseBackups = { viewModel.loadRemoteBackups(CloudProviderType.GOOGLE_DRIVE) },
                    onDisconnect = { pendingDisconnectProvider = CloudProviderType.GOOGLE_DRIVE }
                )

                CloudProviderSyncCard(
                    status = oneDriveStatus,
                    onConfigureClientId = { clientIdConfigProvider = CloudProviderType.ONEDRIVE },
                    onConnect = { viewModel.startCloudOAuth(context, CloudProviderType.ONEDRIVE) },
                    onSyncNow = { viewModel.syncVaultToCloud(CloudProviderType.ONEDRIVE) },
                    onBrowseBackups = { viewModel.loadRemoteBackups(CloudProviderType.ONEDRIVE) },
                    onDisconnect = { pendingDisconnectProvider = CloudProviderType.ONEDRIVE }
                )

                if (remoteCloudBackups.isNotEmpty()) {
                    HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                    Text(
                        text = "Cloud Backups Available (${remoteCloudBackups.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    remoteCloudBackups.take(6).forEach { remote ->
                        RemoteBackupRow(
                            file = remote,
                            onRestore = { viewModel.restoreFromRemoteBackup(remote) }
                        )
                    }
                }
            }
        }

        // 3. Auto-Backup Cadence & Local Vault Snapshots
        Card(
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(tokens.cardBorderWidth, colors.border),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardElevation)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = tokens.cardPaddingHorizontal,
                    vertical = tokens.cardPaddingVertical
                ),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                Text(
                    text = "AUTO-BACKUP SCHEDULE & LOCAL ROLLING SNAPSHOTS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkMuted,
                    letterSpacing = 0.5.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoBackupSchedule.entries.forEach { schedule ->
                        FilterChip(
                            selected = autoBackupSchedule == schedule,
                            onClick = { viewModel.setAutoBackupSchedule(schedule) },
                            label = {
                                Text(
                                    text = schedule.label,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.tealLight,
                                selectedLabelColor = colors.tealDark
                            )
                        )
                    }
                }

                if (backupSnapshots.isEmpty()) {
                    Text(
                        text = "No snapshots recorded yet. Tap \"Create Local Vault\" above to verify and store your first snapshot.",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                } else {
                    HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                    backupSnapshots.take(8).forEach { snap ->
                        SnapshotHistoryRow(
                            snapshot = snap,
                            onRestore = { viewModel.inspectLocalBackupSnapshot(snap) },
                            onDelete = { pendingDeleteSnapshot = snap }
                        )
                    }
                }
            }
        }

        // 4. Standalone AI Prompt Presets & Drafts Pack (.json)
        Card(
            shape = RoundedCornerShape(tokens.cardRadius),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(tokens.cardBorderWidth, colors.border),
            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardElevation)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = tokens.cardPaddingHorizontal,
                    vertical = tokens.cardPaddingVertical
                ),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = colors.amber, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI PROMPT PRESETS & DRAFTS PACK (.JSON)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkMuted,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "${promptPresets.size} saved presets + active selections & drafts across all 4 modes. Included in full vaults or shareable separately.",
                            fontSize = 11.5.sp,
                            color = colors.inkMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { exportPresetsPackLauncher.launch("ExamSet_Prompt_Presets.json") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("export_presets_pack_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = colors.teal, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Presets Pack", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = { importPresetsPackLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("import_presets_pack_button")
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = colors.amber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import Presets Pack", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
