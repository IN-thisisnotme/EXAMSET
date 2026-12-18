package com.example.ui.coordinators

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.AppDatabase
import com.example.data.BackupSnapshotDao
import com.example.data.BackupSnapshotEntity
import com.example.data.CloudAuthStore
import com.example.data.ExamSetPreferences
import com.example.data.PaperDao
import com.example.data.PaperEntity
import com.example.data.ThemePreferences
import com.example.data.VocabularyRepository
import com.example.model.AutoBackupSchedule
import com.example.model.BackupOperationState
import com.example.model.CloudAccountStatus
import com.example.model.CloudProviderType
import com.example.model.FlashcardSrsState
import com.example.model.FolderItem
import com.example.model.LinkedCloudFileStatus
import com.example.model.QuestionPaper
import com.example.model.RemoteCloudBackupFile
import com.example.model.RestoreMode
import com.example.model.RestorePreview
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.util.CloudBackupClients
import com.example.util.ExamJsonHelper
import com.example.util.TrustedTimeManager
import com.example.util.VaultArchiveEngine
import com.example.util.VaultAutoBackupWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.io.OutputStreamWriter

data class VaultRestoreUiData(
    val refreshedFolders: List<FolderItem>,
    val refreshedActiveFolderId: String,
    val refreshedVocabDecks: List<VocabularyDeck>,
    val refreshedVocabFolders: List<VocabularyFolder>,
    val refreshedVocabLinks: List<VocabularyEntryFolderLink>,
    val refreshedVocabSrs: Map<String, Map<String, FlashcardSrsState>>,
    val refreshedVariant: String,
    val refreshedReminder: Boolean,
    val refreshedFlashcardSrs: Map<Long, Map<Int, FlashcardSrsState>>,
    val refreshedShuffle: Boolean,
    val refreshedDismissedTips: Set<String>,
    val refreshedExamMode: com.example.model.ExamMode = com.example.model.ExamMode.STANDARD,
    val refreshedUpscProfileState: com.example.model.UpscProfileState = com.example.model.UpscProfileState()
)

/**
 * Manages local vault snapshots, .examset.zip / .json / .txt exports, OAuth cloud storage sync
 * (Google Drive, OneDrive, SAF Linked Cloud File), and checksum-verified restore workflows.
 */
class VaultSyncCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val db: AppDatabase,
    private val paperDao: PaperDao,
    private val backupSnapshotDao: BackupSnapshotDao,
    private val appPreferences: ExamSetPreferences,
    private val themePreferences: ThemePreferences,
    private val cloudAuthStore: CloudAuthStore,
    private val paperExporter: (PaperEntity) -> QuestionPaper,
    private val onStatusMessage: (String) -> Unit,
    private val onApplyRestoredUiState: (VaultRestoreUiData) -> Unit,
    private val onPromptPresetsImported: () -> Unit
) {
    private val _backupOpState = MutableStateFlow<BackupOperationState>(BackupOperationState.Idle)
    val backupOpState: StateFlow<BackupOperationState> = _backupOpState.asStateFlow()

    private val _restorePreview = MutableStateFlow<RestorePreview?>(null)
    val restorePreview: StateFlow<RestorePreview?> = _restorePreview.asStateFlow()

    private val _driveStatus = MutableStateFlow(cloudAuthStore.buildAccountStatus(CloudProviderType.GOOGLE_DRIVE))
    val driveStatus: StateFlow<CloudAccountStatus> = _driveStatus.asStateFlow()

    private val _oneDriveStatus = MutableStateFlow(cloudAuthStore.buildAccountStatus(CloudProviderType.ONEDRIVE))
    val oneDriveStatus: StateFlow<CloudAccountStatus> = _oneDriveStatus.asStateFlow()

    private val _linkedCloudFileStatus = MutableStateFlow(cloudAuthStore.getLinkedCloudFileStatus())
    val linkedCloudFileStatus: StateFlow<LinkedCloudFileStatus> = _linkedCloudFileStatus.asStateFlow()

    private val _remoteCloudBackups = MutableStateFlow<List<RemoteCloudBackupFile>>(emptyList())
    val remoteCloudBackups: StateFlow<List<RemoteCloudBackupFile>> = _remoteCloudBackups.asStateFlow()

    private val _autoBackupSchedule = MutableStateFlow(cloudAuthStore.getAutoBackupSchedule())
    val autoBackupSchedule: StateFlow<AutoBackupSchedule> = _autoBackupSchedule.asStateFlow()

    private fun refreshCloudAccountStatuses() {
        _driveStatus.value = cloudAuthStore.buildAccountStatus(CloudProviderType.GOOGLE_DRIVE)
        _oneDriveStatus.value = cloudAuthStore.buildAccountStatus(CloudProviderType.ONEDRIVE)
        _linkedCloudFileStatus.value = cloudAuthStore.getLinkedCloudFileStatus()
    }

    fun refreshNetworkTimeSync() {
        scope.launch(Dispatchers.IO) {
            val synced = TrustedTimeManager.syncWithNetwork()
            withContext(Dispatchers.Main) {
                onStatusMessage(
                    if (synced) {
                        "Online network time synced"
                    } else {
                        "Could not reach network time server — check internet connection"
                    }
                )
            }
        }
    }

    fun getCloudClientId(provider: CloudProviderType): String = cloudAuthStore.getClientId(provider)

    fun configureCloudClientId(provider: CloudProviderType, clientId: String) {
        cloudAuthStore.setClientId(provider, clientId)
        refreshCloudAccountStatuses()
        onStatusMessage("${provider.displayName} Client ID updated")
    }

    fun startCloudOAuth(context: Context, provider: CloudProviderType) {
        val intentRes = CloudBackupClients.buildAuthorizeIntent(provider, cloudAuthStore, context)
        intentRes.onSuccess { authIntent ->
            runCatching { context.startActivity(authIntent) }
                .onFailure { err ->
                    _backupOpState.value = BackupOperationState.Error("Unable to open browser: ${err.localizedMessage}")
                }
        }.onFailure { err ->
            _backupOpState.value = BackupOperationState.Error(err.localizedMessage ?: "OAuth setup required")
        }
    }

    fun handleOAuthRedirectUri(uri: Uri) {
        scope.launch {
            _backupOpState.value = BackupOperationState.Running("Completing cloud sign-in…", 0.5f)
            val res = CloudBackupClients.handleOAuthRedirect(uri, cloudAuthStore)
            refreshCloudAccountStatuses()
            res.onSuccess { provider ->
                _backupOpState.value = BackupOperationState.Success("Connected to ${provider.displayName}!")
                onStatusMessage("Connected to ${provider.displayName}")
                loadRemoteBackups(provider)
            }.onFailure { err ->
                _backupOpState.value = BackupOperationState.Error(err.localizedMessage ?: "Cloud sign-in failed")
            }
        }
    }

    fun disconnectCloud(provider: CloudProviderType) {
        cloudAuthStore.clearTokenBundle(provider)
        _remoteCloudBackups.value = _remoteCloudBackups.value.filter { it.provider != provider }
        refreshCloudAccountStatuses()
        onStatusMessage("Disconnected ${provider.displayName}")
    }

    fun setAutoBackupSchedule(schedule: AutoBackupSchedule) {
        _autoBackupSchedule.value = schedule
        cloudAuthStore.setAutoBackupSchedule(schedule)
        VaultAutoBackupWorker.scheduleAutoBackup(application, schedule)
        onStatusMessage("Auto backup: ${schedule.label}")
    }

    fun clearBackupOpState() {
        _backupOpState.value = BackupOperationState.Idle
    }

    fun createLocalVaultSnapshot() {
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Creating verified vault snapshot…", 0.3f)
            try {
                val (snapshot, _) = VaultArchiveEngine.createLocalRollingSnapshot(
                    context = application,
                    db = db,
                    appPrefs = appPreferences,
                    themePrefs = themePreferences,
                    providerTag = "LOCAL_VAULT",
                    prefix = "vault"
                )
                cloudAuthStore.setLastLocalSnapshotAt(snapshot.createdAt)
                _backupOpState.value = BackupOperationState.Success(
                    "Snapshot saved: ${snapshot.fileName} (${snapshot.details})"
                )
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Snapshot failed: ${e.localizedMessage}")
            }
        }
    }

    fun deleteLocalBackupSnapshot(snapshot: BackupSnapshotEntity) {
        scope.launch(Dispatchers.IO) {
            if (snapshot.localPath.isNotBlank()) {
                runCatching { File(snapshot.localPath).delete() }
            }
            backupSnapshotDao.deleteSnapshotById(snapshot.id)
        }
    }

    fun exportVaultToUri(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Streaming vault archive…", 0.2f)
            try {
                val tempFile = File(VaultArchiveEngine.getExportCacheDir(application), VaultArchiveEngine.defaultVaultFileName("export"))
                val manifest = VaultArchiveEngine.createVaultArchive(
                    context = application,
                    db = db,
                    appPrefs = appPreferences,
                    themePrefs = themePreferences,
                    destinationFile = tempFile
                ) { phase, prog ->
                    _backupOpState.value = BackupOperationState.Running(phase, prog)
                }
                application.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(tempFile).use { input ->
                        input.copyTo(out, bufferSize = 16 * 1024)
                    }
                } ?: throw IllegalStateException("Unable to write to chosen destination.")

                backupSnapshotDao.insertSnapshot(
                    BackupSnapshotEntity(
                        provider = "SAF_EXPORT",
                        fileName = uri.lastPathSegment?.substringAfterLast('/') ?: tempFile.name,
                        localPath = "",
                        checksumSha256 = VaultArchiveEngine.computeFileSha256(tempFile),
                        papersCount = manifest.counts.papersCount,
                        notesCount = manifest.counts.notesCount,
                        foldersCount = manifest.counts.foldersCount,
                        attemptsCount = manifest.counts.attemptsCount,
                        sizeBytes = tempFile.length(),
                        status = "VERIFIED",
                        details = VaultArchiveEngine.buildSnapshotDetails(manifest.counts, "System / Cloud Picker")
                    )
                )
                runCatching { tempFile.delete() }
                _backupOpState.value = BackupOperationState.Success(
                    "Vault exported (${VaultArchiveEngine.formatCountsSummary(manifest.counts)})"
                )
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Export failed: ${e.localizedMessage}")
            }
        }
    }

    private fun launchShareFileIntent(
        context: Context,
        file: File,
        title: String,
        mimeType: String,
        chooserTitle: String = title
    ) {
        runCatching {
            val uri = VaultArchiveEngine.getShareableVaultUri(context, file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                clipData = ClipData.newRawUri(title, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        }.onFailure { err ->
            onStatusMessage("Could not open share dialog: ${err.localizedMessage ?: "No compatible app found"}")
        }
    }

    fun shareVaultArchive(context: Context) {
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Preparing shareable .examset.zip…", 0.3f)
            try {
                val file = File(VaultArchiveEngine.getExportCacheDir(context), VaultArchiveEngine.defaultVaultFileName("share"))
                val manifest = VaultArchiveEngine.createVaultArchive(
                    context = context,
                    db = db,
                    appPrefs = appPreferences,
                    themePrefs = themePreferences,
                    destinationFile = file
                )
                val subject = "ExamSet Vault Backup (${VaultArchiveEngine.formatCountsSummary(manifest.counts)})"
                withContext(Dispatchers.Main) {
                    _backupOpState.value = BackupOperationState.Idle
                    launchShareFileIntent(
                        context = context,
                        file = file,
                        title = subject,
                        mimeType = "application/zip",
                        chooserTitle = "Share ExamSet Vault"
                    )
                }
            } catch (e: Throwable) {
                _backupOpState.value = BackupOperationState.Error("Share failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }
    }

    fun shareTextAsFile(
        context: Context,
        content: String,
        fileName: String,
        title: String,
        mimeType: String = "application/json"
    ) {
        scope.launch(Dispatchers.IO) {
            try {
                val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val file = File(VaultArchiveEngine.getExportCacheDir(context), safeName)
                BufferedWriter(OutputStreamWriter(FileOutputStream(file), Charsets.UTF_8), 32 * 1024).use { writer ->
                    writer.write(content)
                }
                withContext(Dispatchers.Main) {
                    launchShareFileIntent(
                        context = context,
                        file = file,
                        title = title,
                        mimeType = mimeType
                    )
                }
            } catch (e: Throwable) {
                withContext(Dispatchers.Main) {
                    onStatusMessage("Unable to share file: ${e.localizedMessage ?: e.javaClass.simpleName}")
                }
            }
        }
    }

    fun shareAllPapersAsJsonFile(
        context: Context,
        selectedPaperIds: Set<Long>? = null,
        customTitle: String? = null
    ) {
        scope.launch(Dispatchers.IO) {
            val papers = if (selectedPaperIds == null) {
                paperDao.getAllPapersOnce()
            } else {
                paperDao.getAllPapersOnce().filter { it.id in selectedPaperIds }
            }
            if (papers.isEmpty()) {
                withContext(Dispatchers.Main) {
                    onStatusMessage("No saved question sets to share.")
                }
                return@launch
            }
            _backupOpState.value = BackupOperationState.Running("Preparing JSON for ${papers.size} question sets…", 0.1f)
            try {
                val firstPaper = papers.first()
                val title = customTitle ?: "ExamSet Backup (${papers.size} Question Sets)"
                val safeName = "examset_backup_${papers.size}_sets.json"
                val file = File(VaultArchiveEngine.getExportCacheDir(context), safeName)
                FileOutputStream(file).use { fos ->
                    ExamJsonHelper.streamBundleToOutputStream(
                        examTitle = firstPaper.title.ifBlank { "Examination Package" },
                        folderId = firstPaper.folderId,
                        papers = papers,
                        outputStream = fos,
                        onProgress = { idx, total ->
                            _backupOpState.value = BackupOperationState.Running(
                                "Packing set $idx of $total…",
                                (idx.toFloat() / total.coerceAtLeast(1)).coerceIn(0.1f, 0.95f)
                            )
                        },
                        paperBuilder = paperExporter
                    )
                }
                withContext(Dispatchers.Main) {
                    _backupOpState.value = BackupOperationState.Idle
                    launchShareFileIntent(
                        context = context,
                        file = file,
                        title = title,
                        mimeType = "application/json",
                        chooserTitle = "Share Question Sets (.json)"
                    )
                }
            } catch (e: Throwable) {
                _backupOpState.value = BackupOperationState.Error("Share failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
                withContext(Dispatchers.Main) {
                    onStatusMessage("Unable to share backup: ${e.localizedMessage ?: e.javaClass.simpleName}")
                }
            }
        }
    }

    fun shareAllPapersAsTextFile(
        context: Context,
        selectedPaperIds: Set<Long>? = null,
        customTitle: String? = null
    ) {
        scope.launch(Dispatchers.IO) {
            val papers = if (selectedPaperIds == null) {
                paperDao.getAllPapersOnce()
            } else {
                paperDao.getAllPapersOnce().filter { it.id in selectedPaperIds }
            }
            if (papers.isEmpty()) {
                withContext(Dispatchers.Main) {
                    onStatusMessage("No saved question sets to share.")
                }
                return@launch
            }
            _backupOpState.value = BackupOperationState.Running("Preparing text export for ${papers.size} sets…", 0.15f)
            try {
                val title = customTitle ?: "ExamSet Library (${papers.size} Sets)"
                val file = File(VaultArchiveEngine.getExportCacheDir(context), "examset_backup_${papers.size}_sets.txt")
                FileOutputStream(file).use { fos ->
                    streamPapersAsTextToOutputStream(papers, fos)
                }
                withContext(Dispatchers.Main) {
                    _backupOpState.value = BackupOperationState.Idle
                    launchShareFileIntent(
                        context = context,
                        file = file,
                        title = title,
                        mimeType = "text/plain",
                        chooserTitle = "Share Question Sets (.txt)"
                    )
                }
            } catch (e: Throwable) {
                _backupOpState.value = BackupOperationState.Error("Share failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
                withContext(Dispatchers.Main) {
                    onStatusMessage("Unable to share text backup: ${e.localizedMessage ?: e.javaClass.simpleName}")
                }
            }
        }
    }

    fun exportAllPapersToUriAsJson(uri: Uri, selectedPaperIds: Set<Long>? = null) {
        scope.launch(Dispatchers.IO) {
            val papers = if (selectedPaperIds == null) {
                paperDao.getAllPapersOnce()
            } else {
                paperDao.getAllPapersOnce().filter { it.id in selectedPaperIds }
            }
            if (papers.isEmpty()) {
                _backupOpState.value = BackupOperationState.Error("No saved question sets to export.")
                return@launch
            }
            _backupOpState.value = BackupOperationState.Running("Exporting ${papers.size} sets to JSON…", 0.1f)
            try {
                val firstPaper = papers.first()
                val out = application.contentResolver.openOutputStream(uri, "wt")
                    ?: application.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Unable to open destination file for writing.")
                out.use { stream ->
                    ExamJsonHelper.streamBundleToOutputStream(
                        examTitle = firstPaper.title.ifBlank { "Examination Package" },
                        folderId = firstPaper.folderId,
                        papers = papers,
                        outputStream = stream,
                        onProgress = { idx, total ->
                            _backupOpState.value = BackupOperationState.Running(
                                "Writing set $idx of $total…",
                                (idx.toFloat() / total.coerceAtLeast(1)).coerceIn(0.1f, 0.95f)
                            )
                        },
                        paperBuilder = paperExporter
                    )
                }
                _backupOpState.value = BackupOperationState.Success("Exported ${papers.size} question sets as JSON!")
                withContext(Dispatchers.Main) {
                    onStatusMessage("Saved ${papers.size} question sets as JSON")
                }
            } catch (e: Throwable) {
                _backupOpState.value = BackupOperationState.Error("JSON export failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }
    }

    fun exportAllPapersToUriAsText(uri: Uri, selectedPaperIds: Set<Long>? = null) {
        scope.launch(Dispatchers.IO) {
            val papers = if (selectedPaperIds == null) {
                paperDao.getAllPapersOnce()
            } else {
                paperDao.getAllPapersOnce().filter { it.id in selectedPaperIds }
            }
            if (papers.isEmpty()) {
                _backupOpState.value = BackupOperationState.Error("No saved question sets to export.")
                return@launch
            }
            _backupOpState.value = BackupOperationState.Running("Exporting ${papers.size} sets to TXT…", 0.15f)
            try {
                val out = application.contentResolver.openOutputStream(uri, "wt")
                    ?: application.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Unable to open destination file for writing.")
                out.use { stream ->
                    streamPapersAsTextToOutputStream(papers, stream)
                }
                _backupOpState.value = BackupOperationState.Success("Exported ${papers.size} question sets as TXT!")
                withContext(Dispatchers.Main) {
                    onStatusMessage("Saved ${papers.size} question sets as TXT")
                }
            } catch (e: Throwable) {
                _backupOpState.value = BackupOperationState.Error("TXT export failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }
    }

    private fun streamPapersAsTextToOutputStream(papers: List<PaperEntity>, outputStream: OutputStream) {
        BufferedWriter(OutputStreamWriter(BufferedOutputStream(outputStream, 32 * 1024), Charsets.UTF_8)).use { writer ->
            papers.forEachIndexed { index, entity ->
                writer.write("========================================\n")
                writer.write("EXAM SET ${index + 1}: ${entity.title}\n")
                writer.write("Subject: ${entity.subject} | Set: ${entity.setNumber}\n")
                if (entity.topic.isNotBlank()) writer.write("Topic: ${entity.topic}\n")
                if (entity.exam.isNotBlank()) writer.write("Target Exam: ${entity.exam}\n")
                writer.write("Questions: ${entity.questionCount}\n")
                writer.write("========================================\n\n")
                writer.write(entity.rawText.trim())
                writer.write("\n\n\n")
            }
            writer.flush()
        }
    }

    fun inspectBackupUri(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Verifying backup manifest & checksums…", 0.4f)
            try {
                val preview = VaultArchiveEngine.inspectVaultUri(application, uri)
                _restorePreview.value = preview
                _backupOpState.value = BackupOperationState.Idle
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Unable to inspect backup: ${e.localizedMessage}")
            }
        }
    }

    fun inspectLocalBackupSnapshot(snapshot: BackupSnapshotEntity) {
        scope.launch(Dispatchers.IO) {
            try {
                val file = File(snapshot.localPath)
                if (!file.exists()) {
                    _backupOpState.value = BackupOperationState.Error("Local snapshot file no longer exists on disk.")
                    return@launch
                }
                val preview = VaultArchiveEngine.inspectLocalFile(file, snapshot.fileName)
                _restorePreview.value = preview
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Unable to read snapshot: ${e.localizedMessage}")
            }
        }
    }

    private fun deletePreviewTempFileIfInExportCache(preview: RestorePreview?) {
        val temp = preview?.tempFile ?: return
        val exportDirPath = runCatching { VaultArchiveEngine.getExportCacheDir(application).canonicalPath }.getOrNull()
        val tempParentPath = runCatching { temp.parentFile?.canonicalPath }.getOrNull()
        if (exportDirPath != null && tempParentPath == exportDirPath) {
            runCatching { temp.delete() }
        }
    }

    fun dismissRestorePreview() {
        val prev = _restorePreview.value
        _restorePreview.value = null
        deletePreviewTempFileIfInExportCache(prev)
    }

    fun confirmRestore(mode: RestoreMode, mergeAppSettings: Boolean = true) {
        val preview = _restorePreview.value ?: return
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Restoring library (${mode.label})…", 0.5f)
            try {
                val restored = VaultArchiveEngine.restoreFromPreview(
                    context = application,
                    db = db,
                    appPrefs = appPreferences,
                    themePrefs = themePreferences,
                    preview = preview,
                    mode = mode,
                    mergeAppSettings = mergeAppSettings
                )
                val refreshedFolders = appPreferences.getCustomFolders()
                val refreshedVocabSnapshot = VocabularyRepository.loadSnapshot(db, appPreferences)
                val refreshedFlashcardSrs = appPreferences.getAllFlashcardSrsMaps()
                val refreshedVariant = appPreferences.getPreferredEnglishVariant()
                val refreshedReminder = appPreferences.isVocabularyReminderEnabled()
                val refreshedActiveFolderId = appPreferences.getLastActiveFolderId().let { id ->
                    if (id == "all" || refreshedFolders.any { it.id == id }) id else "all"
                }
                val refreshedShuffle = appPreferences.getShuffleOptions()
                val refreshedDismissedTips = appPreferences.getDismissedFormatTips()
                val refreshedExamMode = appPreferences.getExamMode()
                val refreshedUpscProfileState = appPreferences.getUpscProfileState()
                withContext(Dispatchers.Main) {
                    onApplyRestoredUiState(
                        VaultRestoreUiData(
                            refreshedFolders = refreshedFolders,
                            refreshedActiveFolderId = refreshedActiveFolderId,
                            refreshedVocabDecks = refreshedVocabSnapshot.decks,
                            refreshedVocabFolders = refreshedVocabSnapshot.folders,
                            refreshedVocabLinks = refreshedVocabSnapshot.links,
                            refreshedVocabSrs = refreshedVocabSnapshot.srsByDeck,
                            refreshedVariant = refreshedVariant,
                            refreshedReminder = refreshedReminder,
                            refreshedFlashcardSrs = refreshedFlashcardSrs,
                            refreshedShuffle = refreshedShuffle,
                            refreshedDismissedTips = refreshedDismissedTips,
                            refreshedExamMode = refreshedExamMode,
                            refreshedUpscProfileState = refreshedUpscProfileState
                        )
                    )
                    _restorePreview.value = null
                    deletePreviewTempFileIfInExportCache(preview)
                    _backupOpState.value = BackupOperationState.Success(
                        "Restored ${VaultArchiveEngine.formatCountsSummary(restored)}!"
                    )
                    onStatusMessage("Vault restore complete!")
                }
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Restore failed: ${e.localizedMessage}")
            }
        }
    }

    fun syncAllConnectedTargets() {
        scope.launch(Dispatchers.IO) {
            val linked = cloudAuthStore.getLinkedCloudFileStatus()
            val driveConnected = cloudAuthStore.buildAccountStatus(CloudProviderType.GOOGLE_DRIVE).isConnected
            val oneDriveConnected = cloudAuthStore.buildAccountStatus(CloudProviderType.ONEDRIVE).isConnected

            _backupOpState.value = BackupOperationState.Running("Packing complete library, presets & settings…", 0.25f)
            try {
                val (snapshot, vaultFile) = VaultArchiveEngine.createLocalRollingSnapshot(
                    context = application,
                    db = db,
                    appPrefs = appPreferences,
                    themePrefs = themePreferences,
                    providerTag = "LOCAL_VAULT",
                    prefix = "sync_all"
                )
                val syncedTargets = mutableListOf("Local Snapshot")
                val targetErrors = mutableListOf<String>()

                if (linked.isLinked) {
                    _backupOpState.value = BackupOperationState.Running("Syncing to ${linked.displayName.ifBlank { "Linked Cloud File" }}…", 0.5f)
                    val uri = Uri.parse(linked.uriString)
                    val displayName = linked.displayName.ifBlank { "ExamSet_Live_Sync.examset.zip" }
                    try {
                        val outStream = application.contentResolver.openOutputStream(uri, "wt")
                            ?: application.contentResolver.openOutputStream(uri)
                            ?: throw IllegalStateException("Cannot open linked file for writing")
                        outStream.use { out ->
                            FileInputStream(vaultFile).use { input ->
                                input.copyTo(out, bufferSize = 16 * 1024)
                            }
                            out.flush()
                        }
                        val syncedAt = TrustedTimeManager.getTrustedTimeMillis()
                        cloudAuthStore.saveLinkedCloudFile(uri.toString(), displayName, syncedAt)
                        syncedTargets += "Cloud File"
                    } catch (e: Exception) {
                        val msg = e.localizedMessage ?: "Linked file write failed"
                        cloudAuthStore.setLinkedCloudFileError(msg)
                        targetErrors += "Cloud File: $msg"
                    }
                }

                if (driveConnected) {
                    _backupOpState.value = BackupOperationState.Running("Uploading to Google Drive…", 0.72f)
                    val res = CloudBackupClients.uploadBackupFile(
                        provider = CloudProviderType.GOOGLE_DRIVE,
                        authStore = cloudAuthStore,
                        vaultFile = vaultFile,
                        context = application
                    )
                    res.onSuccess { remote ->
                        backupSnapshotDao.insertSnapshot(
                            BackupSnapshotEntity(
                                provider = CloudProviderType.GOOGLE_DRIVE.code,
                                fileName = remote.name,
                                localPath = vaultFile.absolutePath,
                                remoteFileId = remote.remoteId,
                                checksumSha256 = snapshot.checksumSha256,
                                papersCount = snapshot.papersCount,
                                notesCount = snapshot.notesCount,
                                foldersCount = snapshot.foldersCount,
                                attemptsCount = snapshot.attemptsCount,
                                sizeBytes = remote.sizeBytes,
                                status = "UPLOADED",
                                details = snapshot.details
                            )
                        )
                        syncedTargets += "Google Drive"
                    }.onFailure { err ->
                        targetErrors += "Drive: ${err.localizedMessage ?: "upload failed"}"
                    }
                }

                if (oneDriveConnected) {
                    _backupOpState.value = BackupOperationState.Running("Uploading to OneDrive…", 0.88f)
                    val res = CloudBackupClients.uploadBackupFile(
                        provider = CloudProviderType.ONEDRIVE,
                        authStore = cloudAuthStore,
                        vaultFile = vaultFile,
                        context = application
                    )
                    res.onSuccess { remote ->
                        backupSnapshotDao.insertSnapshot(
                            BackupSnapshotEntity(
                                provider = CloudProviderType.ONEDRIVE.code,
                                fileName = remote.name,
                                localPath = vaultFile.absolutePath,
                                remoteFileId = remote.remoteId,
                                checksumSha256 = snapshot.checksumSha256,
                                papersCount = snapshot.papersCount,
                                notesCount = snapshot.notesCount,
                                foldersCount = snapshot.foldersCount,
                                attemptsCount = snapshot.attemptsCount,
                                sizeBytes = remote.sizeBytes,
                                status = "UPLOADED",
                                details = snapshot.details
                            )
                        )
                        syncedTargets += "OneDrive"
                    }.onFailure { err ->
                        targetErrors += "OneDrive: ${err.localizedMessage ?: "upload failed"}"
                    }
                }

                refreshCloudAccountStatuses()
                if (driveConnected) loadRemoteBackups(CloudProviderType.GOOGLE_DRIVE)
                if (oneDriveConnected) loadRemoteBackups(CloudProviderType.ONEDRIVE)

                if (targetErrors.isEmpty()) {
                    _backupOpState.value = BackupOperationState.Success(
                        "Synced everything to ${syncedTargets.joinToString(" + ")} (${appPreferences.getPromptPresets().size} presets included)."
                    )
                } else {
                    _backupOpState.value = BackupOperationState.Error(
                        "Synced ${syncedTargets.joinToString(", ")}; errors: ${targetErrors.joinToString(" • ")}"
                    )
                }
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Sync failed: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }
    }

    fun exportPromptPresetsPackToUri(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Exporting Prompt Presets & drafts pack…", 0.4f)
            try {
                val packJson = VaultArchiveEngine.exportPromptPresetsPackJson(appPreferences)
                val out = application.contentResolver.openOutputStream(uri, "wt")
                    ?: application.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Unable to open destination file.")
                out.bufferedWriter(Charsets.UTF_8).use { it.write(packJson) }
                val count = appPreferences.getPromptPresets().size
                _backupOpState.value = BackupOperationState.Success("Exported $count AI Prompt Presets + active drafts (.json)")
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Preset pack export failed: ${e.localizedMessage}")
            }
        }
    }

    fun importPromptPresetsPackFromUri(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Importing Prompt Presets pack…", 0.4f)
            try {
                val rawJson = application.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: throw IllegalStateException("Unable to read selected preset pack file.")
                val summary = VaultArchiveEngine.importPromptPresetsPackJson(rawJson, appPreferences, overwriteAll = false)
                withContext(Dispatchers.Main) {
                    onPromptPresetsImported()
                    val totalPresets = appPreferences.getPromptPresets().size
                    _backupOpState.value = BackupOperationState.Success(
                        "Imported presets pack: +${summary.addedCount} added, ${summary.updatedCount} updated ($totalPresets total)."
                    )
                    onStatusMessage("Prompt presets imported")
                }
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Preset pack import failed: ${e.localizedMessage}")
            }
        }
    }

    fun syncVaultToCloud(provider: CloudProviderType) {
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Packing & uploading to ${provider.displayName}…", 0.35f)
            try {
                val (snapshot, file) = VaultArchiveEngine.createLocalRollingSnapshot(
                    context = application,
                    db = db,
                    appPrefs = appPreferences,
                    themePrefs = themePreferences,
                    providerTag = "LOCAL_VAULT",
                    prefix = "sync"
                )
                _backupOpState.value = BackupOperationState.Running("Uploading to ${provider.displayName}…", 0.7f)
                val uploadRes = CloudBackupClients.uploadBackupFile(
                    provider = provider,
                    authStore = cloudAuthStore,
                    vaultFile = file,
                    context = application
                )
                refreshCloudAccountStatuses()
                uploadRes.onSuccess { remote ->
                    backupSnapshotDao.insertSnapshot(
                        BackupSnapshotEntity(
                            provider = provider.code,
                            fileName = remote.name,
                            localPath = file.absolutePath,
                            remoteFileId = remote.remoteId,
                            checksumSha256 = snapshot.checksumSha256,
                            papersCount = snapshot.papersCount,
                            notesCount = snapshot.notesCount,
                            foldersCount = snapshot.foldersCount,
                            attemptsCount = snapshot.attemptsCount,
                            sizeBytes = remote.sizeBytes,
                            status = "UPLOADED",
                            details = snapshot.details
                        )
                    )
                    _backupOpState.value = BackupOperationState.Success("Uploaded to ${provider.displayName}: ${remote.name}")
                    loadRemoteBackups(provider)
                }.onFailure { err ->
                    _backupOpState.value = BackupOperationState.Error(err.localizedMessage ?: "Upload failed")
                }
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Cloud sync error: ${e.localizedMessage}")
            }
        }
    }

    fun loadRemoteBackups(provider: CloudProviderType) {
        scope.launch(Dispatchers.IO) {
            val res = CloudBackupClients.listRemoteBackups(
                provider = provider,
                authStore = cloudAuthStore,
                context = application
            )
            refreshCloudAccountStatuses()
            res.onSuccess { files ->
                val others = _remoteCloudBackups.value.filter { it.provider != provider }
                _remoteCloudBackups.value = (others + files).sortedByDescending { it.modifiedAt }
            }.onFailure { err ->
                _backupOpState.value = BackupOperationState.Error(err.localizedMessage ?: "Failed to list backups")
            }
        }
    }

    fun restoreFromRemoteBackup(remoteFile: RemoteCloudBackupFile) {
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Downloading ${remoteFile.name}…", 0.4f)
            val dlRes = CloudBackupClients.downloadRemoteBackup(application, remoteFile, cloudAuthStore)
            dlRes.onSuccess { localFile ->
                try {
                    val preview = VaultArchiveEngine.inspectLocalFile(localFile, "${remoteFile.provider.displayName}: ${remoteFile.name}")
                    _restorePreview.value = preview
                    _backupOpState.value = BackupOperationState.Idle
                } catch (e: Exception) {
                    _backupOpState.value = BackupOperationState.Error("Downloaded file invalid: ${e.localizedMessage}")
                }
            }.onFailure { err ->
                _backupOpState.value = BackupOperationState.Error(err.localizedMessage ?: "Cloud download failed")
            }
        }
    }

    fun linkAndSyncCloudFile(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            val displayName = resolveDocumentDisplayName(uri)
            _backupOpState.value = BackupOperationState.Running("Linking & syncing $displayName…", 0.25f)
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                runCatching { application.contentResolver.takePersistableUriPermission(uri, flags) }

                writeVaultToLinkedUri(uri, displayName)
            } catch (e: Exception) {
                val msg = "Unable to link cloud file: ${e.localizedMessage}"
                cloudAuthStore.setLinkedCloudFileError(msg)
                refreshCloudAccountStatuses()
                _backupOpState.value = BackupOperationState.Error(msg)
            }
        }
    }

    fun linkExistingCloudFileAndInspect(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            val displayName = resolveDocumentDisplayName(uri)
            _backupOpState.value = BackupOperationState.Running("Inspecting $displayName…", 0.35f)
            try {
                val preview = VaultArchiveEngine.inspectVaultUri(application, uri)
                val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                val permResult = runCatching {
                    application.contentResolver.takePersistableUriPermission(uri, rwFlags)
                }
                if (permResult.isFailure) {
                    runCatching {
                        application.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                if (!preview.isLegacyJson) {
                    cloudAuthStore.saveLinkedCloudFile(uri.toString(), displayName, 0L)
                    refreshCloudAccountStatuses()
                }
                _restorePreview.value = preview
                _backupOpState.value = BackupOperationState.Idle
            } catch (e: Exception) {
                val msg = "Unable to open sync file: ${e.localizedMessage ?: "Invalid backup archive"}"
                _backupOpState.value = BackupOperationState.Error(msg)
            }
        }
    }

    fun syncLinkedCloudFileNow() {
        val linked = cloudAuthStore.getLinkedCloudFileStatus()
        if (!linked.isLinked) {
            _backupOpState.value = BackupOperationState.Error("No cloud file linked yet. Tap \"Link Cloud File\" to pick a Drive / OneDrive / Files destination.")
            return
        }
        scope.launch(Dispatchers.IO) {
            val uri = Uri.parse(linked.uriString)
            val name = linked.displayName.ifBlank { "ExamSet_Live_Sync.examset.zip" }
            _backupOpState.value = BackupOperationState.Running("Syncing vault to $name…", 0.3f)
            try {
                writeVaultToLinkedUri(uri, name)
            } catch (sec: SecurityException) {
                val msg = "File permission expired or read-only for $name. Tap \"Open Existing\" or \"New Sync File\" to re-link."
                cloudAuthStore.setLinkedCloudFileError(msg)
                refreshCloudAccountStatuses()
                _backupOpState.value = BackupOperationState.Error(msg)
            } catch (e: Exception) {
                val msg = "Linked cloud sync failed: ${e.localizedMessage}"
                cloudAuthStore.setLinkedCloudFileError(msg)
                refreshCloudAccountStatuses()
                _backupOpState.value = BackupOperationState.Error(msg)
            }
        }
    }

    fun restoreFromLinkedCloudFile() {
        val linked = cloudAuthStore.getLinkedCloudFileStatus()
        if (!linked.isLinked) {
            _backupOpState.value = BackupOperationState.Error("No linked cloud file found.")
            return
        }
        val uri = Uri.parse(linked.uriString)
        scope.launch(Dispatchers.IO) {
            _backupOpState.value = BackupOperationState.Running("Inspecting ${linked.displayName}…", 0.4f)
            try {
                val preview = VaultArchiveEngine.inspectVaultUri(application, uri)
                _restorePreview.value = preview
                _backupOpState.value = BackupOperationState.Idle
            } catch (sec: SecurityException) {
                val msg = "Read permission expired for ${linked.displayName}. Tap \"Open Existing\" or \"Import / Restore (.zip / .json)\"."
                cloudAuthStore.setLinkedCloudFileError(msg)
                refreshCloudAccountStatuses()
                _backupOpState.value = BackupOperationState.Error(msg)
            } catch (e: Exception) {
                _backupOpState.value = BackupOperationState.Error("Unable to read linked cloud file: ${e.localizedMessage}")
            }
        }
    }

    fun unlinkCloudFile() {
        val linked = cloudAuthStore.getLinkedCloudFileStatus()
        if (linked.isLinked) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                application.contentResolver.releasePersistableUriPermission(Uri.parse(linked.uriString), flags)
            }
        }
        cloudAuthStore.clearLinkedCloudFile()
        refreshCloudAccountStatuses()
        onStatusMessage("Unlinked cloud sync file")
    }

    private suspend fun writeVaultToLinkedUri(uri: Uri, displayName: String) {
        val tempFile = File(VaultArchiveEngine.getExportCacheDir(application), VaultArchiveEngine.defaultVaultFileName("cloudsync"))
        try {
            val manifest = VaultArchiveEngine.createVaultArchive(
                context = application,
                db = db,
                appPrefs = appPreferences,
                themePrefs = themePreferences,
                destinationFile = tempFile
            ) { phase, prog ->
                _backupOpState.value = BackupOperationState.Running(phase, prog * 0.7f)
            }
            _backupOpState.value = BackupOperationState.Running("Writing to $displayName…", 0.85f)
            val outStream = application.contentResolver.openOutputStream(uri, "wt")
                ?: application.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Cannot open linked cloud file for writing. Tap \"Open Existing\" or \"New Sync File\" to re-link.")
            outStream.use { out ->
                FileInputStream(tempFile).use { input ->
                    input.copyTo(out, bufferSize = 16 * 1024)
                }
                out.flush()
            }
            val sha = VaultArchiveEngine.computeFileSha256(tempFile)
            val syncedAt = TrustedTimeManager.getTrustedTimeMillis()
            cloudAuthStore.saveLinkedCloudFile(uri.toString(), displayName, syncedAt)
            backupSnapshotDao.insertSnapshot(
                BackupSnapshotEntity(
                    provider = "CLOUD_FILE",
                    fileName = displayName,
                    localPath = "",
                    checksumSha256 = sha,
                    papersCount = manifest.counts.papersCount,
                    notesCount = manifest.counts.notesCount,
                    foldersCount = manifest.counts.foldersCount,
                    attemptsCount = manifest.counts.attemptsCount,
                    sizeBytes = tempFile.length(),
                    status = "SYNCED",
                    details = VaultArchiveEngine.buildSnapshotDetails(manifest.counts, displayName)
                )
            )
            refreshCloudAccountStatuses()
            _backupOpState.value = BackupOperationState.Success(
                "Synced $displayName (${VaultArchiveEngine.formatCountsSummary(manifest.counts)})"
            )
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun resolveDocumentDisplayName(uri: Uri): String {
        runCatching {
            application.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "ExamSet_Live_Sync.examset.zip"
    }
}
