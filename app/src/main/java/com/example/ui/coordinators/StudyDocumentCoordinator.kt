package com.example.ui.coordinators

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.AppDatabase
import com.example.data.DocumentAnnotationEntity
import com.example.data.ExamSetPreferences
import com.example.data.ReadingHistoryEntity
import com.example.data.StudyDocumentEntity
import com.example.model.AnnotationLayerKey
import com.example.model.CoverSheetState
import com.example.model.DocumentOutlineNode
import com.example.model.DocumentSessionModel
import com.example.model.DocumentViewerPrefs
import com.example.model.ImportPolicyPreset
import com.example.model.ImportQuotaState
import com.example.model.LimitExceededDetails
import com.example.model.MaskTapeBox
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.PageBookmarkItem
import com.example.model.PdfLinkHitbox
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.ReadingRulerState
import com.example.model.SplitDirection
import com.example.model.StudyDocOcrCropResult
import com.example.model.StudyDocSearchMatch
import com.example.model.StudyDocSearchProgress
import com.example.model.StudyDocumentGeometry
import com.example.model.StudyDocumentJsonCodec
import com.example.model.TabGroupModel
import com.example.model.TabLayoutMode
import com.example.model.WorkspacePresetModel
import com.example.model.WorkspaceVisibility
import com.example.model.ZoomMode
import com.example.util.AndroidBitmapPageCache
import com.example.util.AnnotatedDocumentExporter
import com.example.util.AppPrivateDocumentStore
import com.example.util.DocumentImportOutcome
import com.example.util.DocumentImportProgress
import com.example.util.PdfStructureParser
import com.example.util.StudyDocOcrEngine
import com.example.util.StudyDocumentRenderer
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingStudyDocDuplicate(
    val sourceUri: Uri,
    val displayName: String,
    val declaredMimeType: String?,
    val linkedSubject: String,
    val existingDocument: StudyDocumentEntity
)

data class PendingPasswordPdf(
    val sourceUri: Uri,
    val displayName: String,
    val declaredMimeType: String?,
    val linkedSubject: String,
    val allowDuplicate: Boolean,
    val allowOneTimeOverride: Boolean,
    val message: String
)

data class PageAnnotationSnapshot(
    val payload: PageAnnotationsPayload,
    val masks: List<MaskTapeBox>
)

private data class PageHistoryStacks(
    val undo: List<PageAnnotationSnapshot> = emptyList(),
    val redo: List<PageAnnotationSnapshot> = emptyList()
)

class StudyDocumentCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val db: AppDatabase,
    private val appPreferences: ExamSetPreferences,
    private val documentsFlow: StateFlow<List<StudyDocumentEntity>>,
    private val onStatusMessage: (String) -> Unit
) {
    private val dao = db.studyDocumentDao()
    private val bitmapCache = AndroidBitmapPageCache(
        StudyDocumentRenderer.computeAdaptiveCacheBudgetBytes(application)
    )
    private val thumbnailCache = AndroidBitmapPageCache(16L * 1024L * 1024L)

    val sessionController = PdfWorkspaceSessionController(
        scope = scope,
        dao = dao,
        appPreferences = appPreferences,
        documentsFlow = documentsFlow,
        onStatusMessage = onStatusMessage,
        onEvictInactiveDocs = { activeDocIds ->
            bitmapCache.evictInactiveDocuments(activeDocIds, bitmapCache.maxBudgetBytes / 4L)
        }
    )

    val openTabSessions: StateFlow<List<DocumentSessionModel>> get() = sessionController.openSessions
    val closedTabSessions: StateFlow<List<DocumentSessionModel>> get() = sessionController.closedSessions
    val activeTabSessionId: StateFlow<String?> get() = sessionController.activeSessionId
    val activeTabSession: StateFlow<DocumentSessionModel?> get() = sessionController.activeSession
    val secondarySplitSessionId: StateFlow<String?> get() = sessionController.secondarySplitSessionId
    val splitDirection: StateFlow<SplitDirection> get() = sessionController.splitDirection
    val splitRatio: StateFlow<Float> get() = sessionController.splitRatio
    val tabGroups: StateFlow<List<TabGroupModel>> get() = sessionController.tabGroups
    val workspacePresets: StateFlow<List<WorkspacePresetModel>> get() = sessionController.workspacePresets
    val tabLayoutMode: StateFlow<TabLayoutMode> get() = sessionController.tabLayoutMode
    val workspaceVisibility: StateFlow<WorkspaceVisibility> get() = sessionController.workspaceVisibility
    val quickActionConfig: StateFlow<com.example.model.BottomQuickActionConfig> get() = sessionController.quickActionConfig
    val restoreWorkspaceOnStartup: StateFlow<Boolean> get() = sessionController.restoreWorkspaceOnStartup
    val pendingTabCloseConfirmation: StateFlow<PendingTabCloseRequest?> get() = sessionController.pendingTabCloseConfirmation
    val missingPresetRecovery: StateFlow<MissingPresetRecoveryState?> get() = sessionController.missingPresetRecovery

    private val _importQuotaState = MutableStateFlow(appPreferences.getPdfImportQuotaState())
    val importQuotaState: StateFlow<ImportQuotaState> = _importQuotaState.asStateFlow()

    private val _defaultReadingAppearance = MutableStateFlow(appPreferences.getDefaultPdfReadingAppearance())
    val defaultReadingAppearance: StateFlow<ReadingAppearance> = _defaultReadingAppearance.asStateFlow()

    private val _defaultReadingMode = MutableStateFlow(appPreferences.getDefaultPdfReadingMode())
    val defaultReadingMode: StateFlow<ReadingMode> = _defaultReadingMode.asStateFlow()

    private val _importProgress = MutableStateFlow<DocumentImportProgress?>(null)
    val importProgress: StateFlow<DocumentImportProgress?> = _importProgress.asStateFlow()

    private val _limitExceededDetails = MutableStateFlow<LimitExceededDetails?>(null)
    val limitExceededDetails: StateFlow<LimitExceededDetails?> = _limitExceededDetails.asStateFlow()

    private val _pendingPasswordPdf = MutableStateFlow<PendingPasswordPdf?>(null)
    val pendingPasswordPdf: StateFlow<PendingPasswordPdf?> = _pendingPasswordPdf.asStateFlow()

    val readingHistory: StateFlow<List<ReadingHistoryEntity>> = dao.observeRecentReadingHistory(60)
        .catch { emit(emptyList()) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _activeDocumentId = MutableStateFlow<String?>(null)
    val activeDocumentId: StateFlow<String?> = _activeDocumentId.asStateFlow()

    val activeDocument: StateFlow<StudyDocumentEntity?> = combine(
        documentsFlow,
        _activeDocumentId
    ) { docs, id ->
        if (id == null) null else docs.firstOrNull { it.id == id }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    val activeEffectiveViewerPrefs: StateFlow<DocumentViewerPrefs> = combine(
        activeDocument,
        sessionController.activeSession
    ) { doc, sess ->
        val base = doc?.let { StudyDocumentJsonCodec.parseViewerPrefs(it.viewerPrefsJson) }
            ?: DocumentViewerPrefs()
        if (doc != null && sess != null && sess.documentId == doc.id) {
            base.copy(
                readingMode = sess.readingMode,
                zoomMode = sess.zoomMode,
                zoomScale = sess.zoomScale.coerceIn(0.5f, 4.0f),
                readingAppearance = sess.readingAppearance,
                brightness = sess.brightness.coerceIn(0.65f, 1.4f),
                contrast = sess.contrast.coerceIn(0.65f, 1.4f),
                pageRotations = sess.viewRotationByPage
            )
        } else {
            base
        }
    }.stateIn(scope, SharingStarted.Eagerly, DocumentViewerPrefs())

    val secondarySplitSession: StateFlow<DocumentSessionModel?> = combine(
        sessionController.openSessions,
        sessionController.secondarySplitSessionId
    ) { sessions, secId ->
        if (secId == null) null else sessions.firstOrNull { it.sessionId == secId }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    val secondarySplitDocument: StateFlow<StudyDocumentEntity?> = combine(
        documentsFlow,
        secondarySplitSession
    ) { docs, sess ->
        if (sess == null) null else docs.firstOrNull { it.id == sess.documentId }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    val secondarySplitEffectiveViewerPrefs: StateFlow<DocumentViewerPrefs> = combine(
        secondarySplitDocument,
        secondarySplitSession
    ) { doc, sess ->
        val base = doc?.let { StudyDocumentJsonCodec.parseViewerPrefs(it.viewerPrefsJson) }
            ?: DocumentViewerPrefs()
        if (doc != null && sess != null && sess.documentId == doc.id) {
            base.copy(
                readingMode = sess.readingMode,
                zoomMode = sess.zoomMode,
                zoomScale = sess.zoomScale.coerceIn(0.5f, 4.0f),
                readingAppearance = sess.readingAppearance,
                brightness = sess.brightness.coerceIn(0.65f, 1.4f),
                contrast = sess.contrast.coerceIn(0.65f, 1.4f),
                pageRotations = sess.viewRotationByPage
            )
        } else {
            base
        }
    }.stateIn(scope, SharingStarted.Eagerly, DocumentViewerPrefs())

    private val _splitScratchNotes = MutableStateFlow(appPreferences.getPdfSplitScratchNotes())
    val splitScratchNotes: StateFlow<String> = _splitScratchNotes.asStateFlow()

    fun updateSplitScratchNotes(notes: String) {
        _splitScratchNotes.value = notes
        appPreferences.setPdfSplitScratchNotes(notes)
    }

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _backPageStack = MutableStateFlow<List<Int>>(emptyList())
    val backPageStack: StateFlow<List<Int>> = _backPageStack.asStateFlow()

    private val _forwardPageStack = MutableStateFlow<List<Int>>(emptyList())
    val forwardPageStack: StateFlow<List<Int>> = _forwardPageStack.asStateFlow()

    private val _isPresentationMode = MutableStateFlow(false)
    val isPresentationMode: StateFlow<Boolean> = _isPresentationMode.asStateFlow()

    private val _embeddedOutlines = MutableStateFlow<List<DocumentOutlineNode>>(emptyList())
    val embeddedOutlines: StateFlow<List<DocumentOutlineNode>> = _embeddedOutlines.asStateFlow()

    private val _pdfLinksByPage = MutableStateFlow<Map<Int, List<PdfLinkHitbox>>>(emptyMap())
    val pdfLinksByPage: StateFlow<Map<Int, List<PdfLinkHitbox>>> = _pdfLinksByPage.asStateFlow()

    private val _pageBitmap = MutableStateFlow<Bitmap?>(null)
    val pageBitmap: StateFlow<Bitmap?> = _pageBitmap.asStateFlow()

    private val _isRenderingPage = MutableStateFlow(false)
    val isRenderingPage: StateFlow<Boolean> = _isRenderingPage.asStateFlow()

    private val _renderError = MutableStateFlow<String?>(null)
    val renderError: StateFlow<String?> = _renderError.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    private val _pendingDuplicate = MutableStateFlow<PendingStudyDocDuplicate?>(null)
    val pendingDuplicate: StateFlow<PendingStudyDocDuplicate?> = _pendingDuplicate.asStateFlow()

    private var pendingOverrideSubjectTag: String = ""
    private var pendingRelinkMissingDocId: String? = null

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeAnnotationsByPage: StateFlow<Map<Int, PageAnnotationSnapshot>> =
        _activeDocumentId.flatMapLatest { docId ->
            if (docId == null) {
                flowOf(emptyMap())
            } else {
                dao.observeAnnotationsForDocument(docId).map { list ->
                    list.associate { entity ->
                        entity.pageNumber to PageAnnotationSnapshot(
                            payload = StudyDocumentJsonCodec.parsePageAnnotations(entity.annotationsJson),
                            masks = StudyDocumentJsonCodec.parseMasks(entity.masksJson)
                        )
                    }
                }
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyMap())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val secondarySplitAnnotationsByPage: StateFlow<Map<Int, PageAnnotationSnapshot>> =
        secondarySplitDocument.flatMapLatest { doc ->
            val docId = doc?.id
            if (docId == null) {
                flowOf(emptyMap())
            } else {
                dao.observeAnnotationsForDocument(docId).map { list ->
                    list.associate { entity ->
                        entity.pageNumber to PageAnnotationSnapshot(
                            payload = StudyDocumentJsonCodec.parsePageAnnotations(entity.annotationsJson),
                            masks = StudyDocumentJsonCodec.parseMasks(entity.masksJson)
                        )
                    }
                }
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyMap())

    private val _secondarySplitPdfLinksByPage = MutableStateFlow<Map<Int, List<PdfLinkHitbox>>>(emptyMap())
    val secondarySplitPdfLinksByPage: StateFlow<Map<Int, List<PdfLinkHitbox>>> = _secondarySplitPdfLinksByPage.asStateFlow()

    private val historyByPage = MutableStateFlow<Map<Int, PageHistoryStacks>>(emptyMap())
    private val historyCacheBySession = HashMap<String, Map<Int, PageHistoryStacks>>()
    private val backStackBySession = HashMap<String, List<Int>>()
    private val forwardStackBySession = HashMap<String, List<Int>>()
    private val searchQueryBySession = HashMap<String, String>()
    private val searchResultsBySession = HashMap<String, List<StudyDocSearchMatch>>()

    val canUndoCurrentPage: StateFlow<Boolean> = combine(
        historyByPage,
        _currentPage
    ) { hist, page ->
        hist[page]?.undo?.isNotEmpty() == true
    }.stateIn(scope, SharingStarted.Eagerly, false)

    val canRedoCurrentPage: StateFlow<Boolean> = combine(
        historyByPage,
        _currentPage
    ) { hist, page ->
        hist[page]?.redo?.isNotEmpty() == true
    }.stateIn(scope, SharingStarted.Eagerly, false)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<StudyDocSearchMatch>>(emptyList())
    val searchResults: StateFlow<List<StudyDocSearchMatch>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchProgress = MutableStateFlow(StudyDocSearchProgress(0, 0))
    val searchProgress: StateFlow<StudyDocSearchProgress> = _searchProgress.asStateFlow()

    private val _isRunningOcr = MutableStateFlow(false)
    val isRunningOcr: StateFlow<Boolean> = _isRunningOcr.asStateFlow()

    private val _ocrResult = MutableStateFlow<StudyDocOcrCropResult?>(null)
    val ocrResult: StateFlow<StudyDocOcrCropResult?> = _ocrResult.asStateFlow()

    private val _ocrError = MutableStateFlow<String?>(null)
    val ocrError: StateFlow<String?> = _ocrError.asStateFlow()

    private var importJob: Job? = null
    private var renderJob: Job? = null
    private var prefetchJob: Job? = null
    private var structureJob: Job? = null
    private var scrollSaveJob: Job? = null
    private var readingHistoryJob: Job? = null
    private var searchJob: Job? = null
    private var ocrJob: Job? = null
    private var lastRenderTargetWidthPx: Int = 1080
    private var loadedSessionId: String? = null
    private var userClosedActiveDocToLibrary: Boolean = false
    private var hasSyncedInitialStartupSession: Boolean = false

    init {
        scope.launch {
            combine(
                sessionController.hasCompletedInitialRestore,
                sessionController.activeSession,
                documentsFlow
            ) { restored, sess, docs ->
                Triple(restored, sess, docs)
            }.collect { (restored, sess, docs) ->
                if (!restored || hasSyncedInitialStartupSession) return@collect
                if (sess == null) {
                    hasSyncedInitialStartupSession = true
                    return@collect
                }
                val doc = docs.firstOrNull { it.id == sess.documentId } ?: return@collect
                hasSyncedInitialStartupSession = true
                if (!userClosedActiveDocToLibrary && _activeDocumentId.value == null) {
                    bindActiveSessionToReader(sess, doc)
                }
            }
        }

        scope.launch {
            secondarySplitDocument.collect { secDoc ->
                if (secDoc == null || !secDoc.mimeType.equals("application/pdf", ignoreCase = true)) {
                    _secondarySplitPdfLinksByPage.value = emptyMap()
                } else if (secDoc.id == _activeDocumentId.value && _pdfLinksByPage.value.isNotEmpty()) {
                    _secondarySplitPdfLinksByPage.value = _pdfLinksByPage.value
                } else {
                    val links = withContext(Dispatchers.IO) {
                        val file = runCatching {
                            AppPrivateDocumentStore.resolvePrivateFile(application, secDoc.storageRef)
                        }.getOrNull() ?: return@withContext emptyMap()
                        PdfStructureParser.parse(file).linksByPage
                    }
                    if (secondarySplitDocument.value?.id == secDoc.id) {
                        _secondarySplitPdfLinksByPage.value = links
                    }
                }
            }
        }
    }

    private fun queryDisplayNameAndMime(uri: Uri): Pair<String, String?> {
        var displayName: String? = null
        runCatching {
            application.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx)
                }
            }
        }
        val mime = runCatching { application.contentResolver.getType(uri) }.getOrNull()
        val fallbackExt = when (mime?.lowercase(Locale.ROOT)) {
            "application/pdf" -> "pdf"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val safeName = AppPrivateDocumentStore.sanitizeDisplayTitle(
            rawName = displayName ?: uri.lastPathSegment,
            fallback = "Study_Document.$fallbackExt"
        )
        return safeName to mime
    }

    fun updateImportQuotaSettings(
        preset: ImportPolicyPreset,
        customPerFileLimitMb: Int,
        monthlyBudgetEnabled: Boolean,
        monthlyBudgetMb: Int,
        monthlyLockEnabled: Boolean
    ) {
        val current = appPreferences.getPdfImportQuotaState()
        val customBytes = (customPerFileLimitMb.toLong() * 1024L * 1024L).coerceIn(
            ImportPolicyPreset.MIN_CUSTOM_BYTES,
            ImportPolicyPreset.MAX_CUSTOM_BYTES
        )
        val budgetBytes = (monthlyBudgetMb.toLong() * 1024L * 1024L).coerceAtLeast(10L * 1024L * 1024L)
        val updated = current.copy(
            policyPreset = preset,
            customPerFileLimitBytes = customBytes,
            monthlyBudgetEnabled = monthlyBudgetEnabled,
            monthlyBudgetBytes = budgetBytes,
            monthlyLockEnabled = monthlyLockEnabled
        )
        appPreferences.savePdfImportQuotaState(updated)
        _importQuotaState.value = updated
        onStatusMessage("Saved PDF import policy (${preset.label})")
    }

    fun resetMonthlyImportQuota() {
        val updated = appPreferences.resetPdfMonthlyQuota()
        _importQuotaState.value = updated
        onStatusMessage("Monthly import allowance reset for ${updated.periodKey}")
    }

    fun setDefaultReadingAppearance(appearance: ReadingAppearance) {
        appPreferences.setDefaultPdfReadingAppearance(appearance)
        _defaultReadingAppearance.value = appearance
    }

    fun setDefaultReadingMode(mode: ReadingMode) {
        appPreferences.setDefaultPdfReadingMode(mode)
        _defaultReadingMode.value = mode
    }

    fun clearImportError() {
        _importError.value = null
    }

    fun cancelActiveImport() {
        importJob?.cancel()
        importJob = null
        _isImporting.value = false
        _importProgress.value = null
        onStatusMessage("Document import cancelled. No storage or quota consumed.")
    }

    fun dismissLimitExceededSheet() {
        _limitExceededDetails.value = null
    }

    fun confirmOneTimeLimitOverride() {
        val details = _limitExceededDetails.value ?: return
        if (!details.canOneTimeOverride || details.pendingUriString.isBlank()) {
            _limitExceededDetails.value = null
            return
        }
        val uri = runCatching { Uri.parse(details.pendingUriString) }.getOrNull() ?: run {
            _limitExceededDetails.value = null
            return
        }
        _limitExceededDetails.value = null
        importFromUri(
            uri = uri,
            linkedSubject = pendingOverrideSubjectTag,
            allowDuplicate = false,
            allowOneTimeOverride = true
        )
    }

    fun submitPasswordForPendingImport(password: String) {
        val pending = _pendingPasswordPdf.value ?: return
        if (password.isBlank()) return
        _pendingPasswordPdf.value = null
        importFromUri(
            uri = pending.sourceUri,
            linkedSubject = pending.linkedSubject,
            allowDuplicate = pending.allowDuplicate,
            allowOneTimeOverride = pending.allowOneTimeOverride,
            password = password
        )
    }

    fun dismissPasswordPrompt() {
        _pendingPasswordPdf.value = null
    }

    fun importFromUri(
        uri: Uri,
        linkedSubject: String,
        allowDuplicate: Boolean = false,
        allowOneTimeOverride: Boolean = false,
        password: String? = null,
        relinkMissingPresetOldDocId: String? = null
    ) {
        importJob?.cancel()
        pendingOverrideSubjectTag = linkedSubject
        if (relinkMissingPresetOldDocId != null) {
            pendingRelinkMissingDocId = relinkMissingPresetOldDocId
        }
        importJob = scope.launch {
            _isImporting.value = true
            _importError.value = null
            _limitExceededDetails.value = null
            _importProgress.value = DocumentImportProgress(0L, -1L, "Checking document & storage…")
            try {
                val quota = appPreferences.getPdfImportQuotaState()
                _importQuotaState.value = quota
                val (displayName, mimeType) = withContext(Dispatchers.IO) { queryDisplayNameAndMime(uri) }
                val outcome = withContext(Dispatchers.IO) {
                    AppPrivateDocumentStore.importFromUri(
                        context = application,
                        db = db,
                        uri = uri,
                        displayName = displayName,
                        declaredMimeType = mimeType,
                        linkedSubject = linkedSubject,
                        allowDuplicate = allowDuplicate,
                        quotaState = quota,
                        allowOneTimeOverride = allowOneTimeOverride,
                        password = password,
                        defaultReadingAppearance = appPreferences.getDefaultPdfReadingAppearance(),
                        defaultReadingMode = appPreferences.getDefaultPdfReadingMode(),
                        onProgress = { prog ->
                            _importProgress.value = prog
                        }
                    )
                }
                when (outcome) {
                    is DocumentImportOutcome.Imported -> {
                        _pendingDuplicate.value = null
                        _pendingPasswordPdf.value = null
                        val nextQuota = appPreferences.recordSuccessfulPdfImportBytes(outcome.document.byteSize)
                        _importQuotaState.value = nextQuota
                        val relinkTargetId = pendingRelinkMissingDocId
                        pendingRelinkMissingDocId = null
                        if (!relinkTargetId.isNullOrBlank()) {
                            sessionController.relinkMissingPresetDocument(relinkTargetId, outcome.document)
                            syncReaderToControllerActiveSession()
                            onStatusMessage("Relinked preset entry to \"${outcome.document.title}\"")
                        } else {
                            onStatusMessage("Imported \"${outcome.document.title}\" (${outcome.document.pageCount}p)")
                            openDocument(outcome.document.id, outcome.document)
                        }
                    }
                    is DocumentImportOutcome.DuplicateDetected -> {
                        _pendingDuplicate.value = PendingStudyDocDuplicate(
                            sourceUri = uri,
                            displayName = outcome.proposedTitle,
                            declaredMimeType = mimeType,
                            linkedSubject = linkedSubject,
                            existingDocument = outcome.existingDocument
                        )
                    }
                    is DocumentImportOutcome.LimitExceeded -> {
                        _limitExceededDetails.value = outcome.details
                    }
                    is DocumentImportOutcome.PasswordRequired -> {
                        _pendingPasswordPdf.value = PendingPasswordPdf(
                            sourceUri = uri,
                            displayName = outcome.displayName,
                            declaredMimeType = outcome.declaredMimeType,
                            linkedSubject = linkedSubject,
                            allowDuplicate = allowDuplicate,
                            allowOneTimeOverride = allowOneTimeOverride,
                            message = outcome.message
                        )
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val msg = e.message ?: "Unable to validate or import the selected document."
                _importError.value = msg
                onStatusMessage(msg)
            } finally {
                _isImporting.value = false
                _importProgress.value = null
                importJob = null
            }
        }
    }

    fun confirmImportDuplicateAnyway() {
        val dup = _pendingDuplicate.value ?: return
        importFromUri(dup.sourceUri, dup.linkedSubject, allowDuplicate = true)
    }

    fun openExistingDuplicate() {
        val dup = _pendingDuplicate.value ?: return
        _pendingDuplicate.value = null
        openDocument(dup.existingDocument.id, dup.existingDocument)
    }

    fun dismissDuplicatePrompt() {
        _pendingDuplicate.value = null
    }

    private fun saveCurrentSessionTransientState() {
        val prevSessId = loadedSessionId ?: return
        historyCacheBySession[prevSessId] = historyByPage.value
        backStackBySession[prevSessId] = _backPageStack.value
        forwardStackBySession[prevSessId] = _forwardPageStack.value
        searchQueryBySession[prevSessId] = _searchQuery.value
        searchResultsBySession[prevSessId] = _searchResults.value
    }

    fun openDocument(
        documentId: String,
        explicitEntity: StudyDocumentEntity? = null,
        duplicateView: Boolean = false,
        startPageOverride: Int? = null
    ) {
        val doc = explicitEntity ?: documentsFlow.value.firstOrNull { it.id == documentId }
        if (doc == null) {
            scope.launch {
                val fetched = dao.getDocumentById(documentId) ?: return@launch
                openDocument(fetched.id, fetched, duplicateView, startPageOverride)
            }
            return
        }
        userClosedActiveDocToLibrary = false
        val session = sessionController.openOrActivateDocument(doc, duplicateView, startPageOverride)
        bindActiveSessionToReader(session, doc)
    }

    fun activateTabSession(sessionId: String) {
        userClosedActiveDocToLibrary = false
        sessionController.activateSession(sessionId)
        val session = sessionController.openSessions.value.firstOrNull { it.sessionId == sessionId } ?: return
        val doc = documentsFlow.value.firstOrNull { it.id == session.documentId }
        if (doc != null) {
            bindActiveSessionToReader(session, doc)
        } else {
            scope.launch {
                val fetched = dao.getDocumentById(session.documentId) ?: return@launch
                bindActiveSessionToReader(session, fetched)
            }
        }
    }

    fun duplicateTabSession(sessionId: String) {
        userClosedActiveDocToLibrary = false
        val dup = sessionController.duplicateSessionView(sessionId) ?: return
        val doc = documentsFlow.value.firstOrNull { it.id == dup.documentId } ?: return
        bindActiveSessionToReader(dup, doc)
        onStatusMessage("Opened duplicate view for \"${doc.title}\"")
    }

    fun closeTabSession(sessionId: String, force: Boolean = false) {
        val wasActive = sessionController.activeSessionId.value == sessionId
        sessionController.requestCloseSession(sessionId, force)
        if (wasActive) {
            syncReaderToControllerActiveSession()
        }
    }

    fun confirmPendingTabClose() {
        sessionController.confirmPendingTabClose()
        syncReaderToControllerActiveSession()
    }

    fun reopenLastClosedTabSession() {
        val restored = sessionController.reopenLastClosedSession() ?: return
        val doc = documentsFlow.value.firstOrNull { it.id == restored.documentId } ?: return
        bindActiveSessionToReader(restored, doc)
    }

    fun syncReaderToControllerActiveSession() {
        val session = sessionController.activeSession.value
        if (session == null) {
            closeActiveDocument(clearSessions = false)
            return
        }
        val doc = documentsFlow.value.firstOrNull { it.id == session.documentId } ?: return
        bindActiveSessionToReader(session, doc)
    }

    private fun bindActiveSessionToReader(session: DocumentSessionModel, doc: StudyDocumentEntity) {
        saveCurrentSessionTransientState()
        val sameDocument = _activeDocumentId.value == doc.id && loadedSessionId != null
        loadedSessionId = session.sessionId

        renderJob?.cancel()
        prefetchJob?.cancel()
        if (!sameDocument) {
            structureJob?.cancel()
            _embeddedOutlines.value = emptyList()
            _pdfLinksByPage.value = emptyMap()
            _pageBitmap.value = null
        }
        searchJob?.cancel()
        ocrJob?.cancel()

        historyByPage.value = historyCacheBySession[session.sessionId].orEmpty()
        _backPageStack.value = backStackBySession[session.sessionId].orEmpty()
        _forwardPageStack.value = forwardStackBySession[session.sessionId].orEmpty()
        _searchQuery.value = searchQueryBySession[session.sessionId] ?: session.searchQuery
        _searchResults.value = searchResultsBySession[session.sessionId].orEmpty()
        _isSearching.value = false
        _searchProgress.value = StudyDocSearchProgress(0, doc.pageCount)
        _isPresentationMode.value = false
        _renderError.value = null
        _isRunningOcr.value = false
        _ocrResult.value = null
        _ocrError.value = null

        val startPage = session.currentPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        _activeDocumentId.value = doc.id
        _currentPage.value = startPage
        recordHighestPageReached(doc, startPage)
        scheduleRecordReadingHistory(doc, startPage)
        requestRenderPage(startPage, lastRenderTargetWidthPx, doc)
        if (!sameDocument) {
            loadDocumentStructure(doc)
        }
    }

    private fun loadDocumentStructure(doc: StudyDocumentEntity) {
        if (!doc.mimeType.equals("application/pdf", ignoreCase = true)) return
        structureJob?.cancel()
        structureJob = scope.launch(Dispatchers.IO) {
            val file = runCatching {
                AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
            }.getOrNull() ?: return@launch
            val meta = PdfStructureParser.parse(file)
            ensureActive()
            if (_activeDocumentId.value == doc.id) {
                _embeddedOutlines.value = meta.outlines
                _pdfLinksByPage.value = meta.linksByPage
            }
        }
    }

    fun closeActiveDocument(clearSessions: Boolean = false) {
        userClosedActiveDocToLibrary = true
        saveCurrentSessionTransientState()
        loadedSessionId = null
        renderJob?.cancel()
        prefetchJob?.cancel()
        structureJob?.cancel()
        scrollSaveJob?.cancel()
        readingHistoryJob?.cancel()
        searchJob?.cancel()
        ocrJob?.cancel()
        _activeDocumentId.value = null
        _pageBitmap.value = null
        _isPresentationMode.value = false
        _backPageStack.value = emptyList()
        _forwardPageStack.value = emptyList()
        _embeddedOutlines.value = emptyList()
        _pdfLinksByPage.value = emptyMap()
        _renderError.value = null
        _searchQuery.value = ""
        _searchResults.value = emptyList()
        _isSearching.value = false
        _searchProgress.value = StudyDocSearchProgress(0, 0)
        _isRunningOcr.value = false
        _ocrResult.value = null
        _ocrError.value = null
        historyByPage.value = emptyMap()
        if (clearSessions) {
            sessionController.closeAllSessions(includePinned = true)
        }
    }

    private fun scheduleRecordReadingHistory(doc: StudyDocumentEntity, pageNumber: Int) {
        readingHistoryJob?.cancel()
        readingHistoryJob = scope.launch {
            delay(450)
            dao.insertReadingHistory(
                ReadingHistoryEntity(
                    documentId = doc.id,
                    documentTitle = doc.title,
                    pageNumber = pageNumber,
                    visitedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun clearReadingHistory() {
        scope.launch {
            dao.clearAllReadingHistory()
            onStatusMessage("Cleared PDF reading history")
        }
    }

    fun selectPage(
        pageNumber: Int,
        targetWidthPx: Int = lastRenderTargetWidthPx,
        recordNavigationJump: Boolean = true
    ) {
        val doc = activeDocument.value ?: return
        val clamped = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        val previous = _currentPage.value
        if (recordNavigationJump && clamped != previous) {
            _backPageStack.value = (_backPageStack.value.takeLast(29) + previous)
            _forwardPageStack.value = emptyList()
        }
        _currentPage.value = clamped
        sessionController.updateActiveSessionState { it.copy(currentPage = clamped) }
        requestRenderPage(clamped, targetWidthPx, doc)
        schedulePrefetchAdjacentPages(doc, clamped, targetWidthPx)
        scope.launch {
            dao.updateReadingPosition(doc.id, clamped, 0f)
        }
        recordHighestPageReached(doc, clamped)
        scheduleRecordReadingHistory(doc, clamped)
    }

    fun onVisiblePageTracked(pageNumber: Int, targetWidthPx: Int = lastRenderTargetWidthPx) {
        val doc = activeDocument.value ?: return
        val clamped = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        if (_currentPage.value != clamped) {
            _currentPage.value = clamped
            sessionController.updateActiveSessionState(persistNow = false) { it.copy(currentPage = clamped) }
            recordHighestPageReached(doc, clamped)
            scheduleRecordReadingHistory(doc, clamped)
            scrollSaveJob?.cancel()
            scrollSaveJob = scope.launch {
                delay(280)
                dao.updateReadingPosition(doc.id, clamped, 0f)
                sessionController.updateActiveSessionState { it.copy(currentPage = clamped) }
            }
        }
        schedulePrefetchAdjacentPages(doc, clamped, targetWidthPx)
    }

    fun goBackInPageHistory() {
        val stack = _backPageStack.value
        if (stack.isEmpty()) return
        val target = stack.last()
        val current = _currentPage.value
        _backPageStack.value = stack.dropLast(1)
        _forwardPageStack.value = _forwardPageStack.value.takeLast(29) + current
        selectPage(target, lastRenderTargetWidthPx, recordNavigationJump = false)
    }

    fun goForwardInPageHistory() {
        val stack = _forwardPageStack.value
        if (stack.isEmpty()) return
        val target = stack.last()
        val current = _currentPage.value
        _forwardPageStack.value = stack.dropLast(1)
        _backPageStack.value = _backPageStack.value.takeLast(29) + current
        selectPage(target, lastRenderTargetWidthPx, recordNavigationJump = false)
    }

    private fun recordHighestPageReached(doc: StudyDocumentEntity, pageIndex: Int) {
        val prefs = StudyDocumentJsonCodec.parseViewerPrefs(doc.viewerPrefsJson)
        val candidate = pageIndex.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        if (candidate > prefs.highestPageReached) {
            val updated = prefs.copy(highestPageReached = candidate)
            val encoded = StudyDocumentJsonCodec.encodeViewerPrefs(updated)
            scope.launch {
                dao.updateViewerPrefs(doc.id, encoded)
            }
        }
    }

    suspend fun loadPageBitmapForViewport(
        doc: StudyDocumentEntity,
        pageNumber: Int,
        targetWidthPx: Int
    ): Bitmap? {
        val clampedW = targetWidthPx.coerceIn(320, 2000)
        val clampedPage = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        return try {
            val file = AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
            StudyDocumentRenderer.renderPage(
                docId = doc.id,
                file = file,
                mimeType = doc.mimeType,
                pageNumber = clampedPage,
                targetWidthPx = clampedW,
                cache = bitmapCache
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadThumbnailBitmap(doc: StudyDocumentEntity, pageNumber: Int): Bitmap? {
        val clampedPage = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        return try {
            val file = AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
            StudyDocumentRenderer.renderPage(
                docId = doc.id,
                file = file,
                mimeType = doc.mimeType,
                pageNumber = clampedPage,
                targetWidthPx = 240,
                cache = thumbnailCache
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    private fun schedulePrefetchAdjacentPages(
        doc: StudyDocumentEntity,
        centerPage: Int,
        targetWidthPx: Int
    ) {
        val bucketW = StudyDocumentRenderer.quantizeWidthBucket(targetWidthPx.coerceIn(360, 2000))
        val windowPages = (-2..2).map { centerPage + it }
            .filter { it in 0 until doc.pageCount }
        bitmapCache.pinVisibleWindow(doc.id, windowPages, bucketW)

        prefetchJob?.cancel()
        prefetchJob = scope.launch {
            delay(90)
            val order = listOf(centerPage + 1, centerPage - 1, centerPage + 2, centerPage - 2)
                .filter { it in 0 until doc.pageCount && bitmapCache.get(doc.id, it, bucketW) == null }
            val file = runCatching {
                AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
            }.getOrNull() ?: return@launch
            for (p in order) {
                ensureActive()
                if (_activeDocumentId.value != doc.id) break
                runCatching {
                    StudyDocumentRenderer.renderPage(
                        docId = doc.id,
                        file = file,
                        mimeType = doc.mimeType,
                        pageNumber = p,
                        targetWidthPx = bucketW,
                        cache = bitmapCache
                    )
                }
            }
        }
    }

    fun requestRenderPage(
        pageNumber: Int = _currentPage.value,
        targetWidthPx: Int = lastRenderTargetWidthPx,
        explicitDoc: StudyDocumentEntity? = activeDocument.value
    ) {
        val doc = explicitDoc ?: return
        lastRenderTargetWidthPx = targetWidthPx.coerceIn(360, 2000)
        val clampedPage = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))

        renderJob?.cancel()
        renderJob = scope.launch {
            _isRenderingPage.value = true
            _renderError.value = null
            try {
                val file = AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
                val bmp = StudyDocumentRenderer.renderPage(
                    docId = doc.id,
                    file = file,
                    mimeType = doc.mimeType,
                    pageNumber = clampedPage,
                    targetWidthPx = lastRenderTargetWidthPx,
                    cache = bitmapCache
                )
                if (_activeDocumentId.value == doc.id && _currentPage.value == clampedPage) {
                    _pageBitmap.value = bmp
                }
                schedulePrefetchAdjacentPages(doc, clampedPage, lastRenderTargetWidthPx)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (_activeDocumentId.value == doc.id) {
                    _renderError.value = e.message ?: "Failed to render page ${clampedPage + 1}."
                }
            } finally {
                if (_activeDocumentId.value == doc.id) {
                    _isRenderingPage.value = false
                }
            }
        }
    }

    fun trimMemory(level: Int) {
        bitmapCache.trimMemory(level)
        thumbnailCache.trimMemory(level)
    }

    fun updateReadingScrollOffset(scrollOffset: Float) {
        val docId = _activeDocumentId.value ?: return
        val page = _currentPage.value
        val clamped = scrollOffset.coerceAtLeast(0f)
        sessionController.updateActiveSessionState(persistNow = false) {
            it.copy(currentPage = page, scrollOffset = clamped)
        }
        scrollSaveJob?.cancel()
        scrollSaveJob = scope.launch {
            delay(350)
            dao.updateReadingPosition(docId, page, clamped)
            sessionController.updateActiveSessionState {
                it.copy(currentPage = page, scrollOffset = clamped)
            }
        }
    }

    fun updateDocumentMetadata(documentId: String, newTitle: String, newLinkedSubject: String) {
        scope.launch {
            val doc = dao.getDocumentById(documentId) ?: return@launch
            val safeTitle = AppPrivateDocumentStore.sanitizeDisplayTitle(newTitle, doc.title)
            dao.upsertDocument(
                doc.copy(
                    title = safeTitle,
                    linkedSubject = newLinkedSubject.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            onStatusMessage("Updated \"$safeTitle\"")
        }
    }

    private fun hasMultipleViewsForActiveDoc(): Boolean {
        val docId = _activeDocumentId.value ?: return false
        return sessionController.openSessions.value.count { it.documentId == docId } > 1
    }

    fun setReadingMode(mode: ReadingMode) {
        sessionController.updateActiveSessionState { it.copy(readingMode = mode) }
        if (!hasMultipleViewsForActiveDoc()) {
            updatePrefs { prefs -> prefs.copy(readingMode = mode) }
        }
    }

    fun setZoom(zoomMode: ZoomMode, zoomScale: Float) {
        val safeScale = zoomScale.coerceIn(0.5f, 4.0f)
        sessionController.updateActiveSessionState { it.copy(zoomMode = zoomMode, zoomScale = safeScale) }
        if (!hasMultipleViewsForActiveDoc()) {
            updatePrefs { prefs -> prefs.copy(zoomMode = zoomMode, zoomScale = safeScale) }
        }
    }

    fun setReadingAppearance(appearance: ReadingAppearance) {
        sessionController.updateActiveSessionState { it.copy(readingAppearance = appearance) }
        if (!hasMultipleViewsForActiveDoc()) {
            updatePrefs { prefs -> prefs.copy(readingAppearance = appearance) }
        }
    }

    fun setBrightnessAndContrast(brightness: Float, contrast: Float) {
        val safeB = brightness.coerceIn(0.65f, 1.4f)
        val safeC = contrast.coerceIn(0.65f, 1.4f)
        sessionController.updateActiveSessionState { it.copy(brightness = safeB, contrast = safeC) }
        if (!hasMultipleViewsForActiveDoc()) {
            updatePrefs { prefs -> prefs.copy(brightness = safeB, contrast = safeC) }
        }
    }

    fun rotatePageBy(pageNumber: Int, deltaDegrees: Int = 90) {
        val actSess = sessionController.activeSession.value
        val curDeg = actSess?.viewRotationByPage?.get(pageNumber)
            ?: activeDocument.value?.let { StudyDocumentJsonCodec.parseViewerPrefs(it.viewerPrefsJson).rotationForPage(pageNumber) }
            ?: 0
        val nextDeg = StudyDocumentGeometry.normalizeRotationDegrees(curDeg + deltaDegrees)
        sessionController.updateActiveSessionState { s ->
            val nextMap = s.viewRotationByPage.toMutableMap()
            if (nextDeg == 0) nextMap.remove(pageNumber) else nextMap[pageNumber] = nextDeg
            s.copy(viewRotationByPage = nextMap)
        }
        if (!hasMultipleViewsForActiveDoc()) {
            updatePrefs { prefs ->
                val nextMap = prefs.pageRotations.toMutableMap()
                if (nextDeg == 0) nextMap.remove(pageNumber) else nextMap[pageNumber] = nextDeg
                prefs.copy(pageRotations = nextMap)
            }
        }
    }

    fun resetAllPageRotations() {
        sessionController.updateActiveSessionState { it.copy(viewRotationByPage = emptyMap()) }
        if (!hasMultipleViewsForActiveDoc()) {
            updatePrefs { prefs -> prefs.copy(pageRotations = emptyMap()) }
        }
    }

    fun updateReadingRuler(ruler: ReadingRulerState) {
        updatePrefs { prefs -> prefs.copy(readingRuler = ruler.clamped()) }
    }

    fun selectPdfSessionPage(sessionId: String, pageNumber: Int) {
        if (sessionId == loadedSessionId) {
            selectPage(pageNumber)
            return
        }
        val sess = sessionController.openSessions.value.firstOrNull { it.sessionId == sessionId } ?: return
        val doc = documentsFlow.value.firstOrNull { it.id == sess.documentId }
        val maxIdx = ((doc?.pageCount ?: 1) - 1).coerceAtLeast(0)
        val clamped = pageNumber.coerceIn(0, maxIdx)
        sessionController.updateSessionById(sessionId) { it.copy(currentPage = clamped) }
    }

    fun setPdfSessionZoom(sessionId: String, mode: ZoomMode, scale: Float) {
        if (sessionId == loadedSessionId) {
            setZoom(mode, scale)
            return
        }
        val safeScale = scale.coerceIn(0.5f, 4.0f)
        sessionController.updateSessionById(sessionId) { it.copy(zoomMode = mode, zoomScale = safeScale) }
    }

    fun setPdfSessionReadingMode(sessionId: String, mode: ReadingMode) {
        if (sessionId == loadedSessionId) {
            setReadingMode(mode)
            return
        }
        sessionController.updateSessionById(sessionId) { it.copy(readingMode = mode) }
    }

    fun setPdfSessionReadingAppearance(sessionId: String, appearance: ReadingAppearance) {
        if (sessionId == loadedSessionId) {
            setReadingAppearance(appearance)
            return
        }
        sessionController.updateSessionById(sessionId) { it.copy(readingAppearance = appearance) }
    }

    fun rotatePdfSessionPage(sessionId: String, pageNumber: Int, deltaDegrees: Int = 90) {
        if (sessionId == loadedSessionId) {
            rotatePageBy(pageNumber, deltaDegrees)
            return
        }
        val sess = sessionController.openSessions.value.firstOrNull { it.sessionId == sessionId } ?: return
        val curDeg = sess.viewRotationByPage[pageNumber] ?: 0
        val nextDeg = StudyDocumentGeometry.normalizeRotationDegrees(curDeg + deltaDegrees)
        sessionController.updateSessionById(sessionId) { s ->
            val nextMap = s.viewRotationByPage.toMutableMap()
            if (nextDeg == 0) nextMap.remove(pageNumber) else nextMap[pageNumber] = nextDeg
            s.copy(viewRotationByPage = nextMap)
        }
    }

    fun mutateDocumentPage(
        documentId: String,
        pageNumber: Int,
        nextPayload: PageAnnotationsPayload,
        nextMasks: List<MaskTapeBox>
    ) {
        if (documentId == _activeDocumentId.value) {
            mutatePage(pageNumber, nextPayload, nextMasks)
            return
        }
        scope.launch {
            dao.upsertPageAnnotation(
                DocumentAnnotationEntity(
                    documentId = documentId,
                    pageNumber = pageNumber,
                    annotationsJson = StudyDocumentJsonCodec.encodePageAnnotations(nextPayload),
                    masksJson = StudyDocumentJsonCodec.encodeMasks(nextMasks),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleMaskRevealedForDocument(documentId: String, pageNumber: Int, maskId: String) {
        if (documentId == _activeDocumentId.value) {
            toggleMaskRevealedOnPage(pageNumber, maskId)
            return
        }
        val current = secondarySplitAnnotationsByPage.value[pageNumber] ?: return
        val nextMasks = current.masks.map { m ->
            if (m.id == maskId) m.copy(isRevealed = !m.isRevealed) else m
        }
        scope.launch {
            dao.upsertPageAnnotation(
                DocumentAnnotationEntity(
                    documentId = documentId,
                    pageNumber = pageNumber,
                    annotationsJson = StudyDocumentJsonCodec.encodePageAnnotations(current.payload),
                    masksJson = StudyDocumentJsonCodec.encodeMasks(nextMasks),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun setPresentationMode(enabled: Boolean) {
        _isPresentationMode.value = enabled
    }

    fun addCustomOutlineNode(title: String, pageNumber: Int, level: Int = 0) {
        val doc = activeDocument.value ?: return
        val cleanTitle = title.trim().ifBlank { "Chapter / Note" }
        val clampedPage = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        val newNode = DocumentOutlineNode(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            pageNumber = clampedPage,
            level = level.coerceIn(0, 4),
            isCustom = true
        )
        updatePrefs { prefs ->
            prefs.copy(customOutline = (prefs.customOutline + newNode).sortedBy { it.pageNumber })
        }
        onStatusMessage("Added outline entry \"$cleanTitle\" (p.${clampedPage + 1})")
    }

    fun renameCustomOutlineNode(nodeId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        updatePrefs { prefs ->
            prefs.copy(
                customOutline = prefs.customOutline.map { node ->
                    if (node.id == nodeId) node.copy(title = clean) else node
                }
            )
        }
    }

    fun deleteCustomOutlineNode(nodeId: String) {
        updatePrefs { prefs ->
            prefs.copy(customOutline = prefs.customOutline.filterNot { it.id == nodeId })
        }
    }

    fun toggleBookmarkCurrentPage() {
        val doc = activeDocument.value ?: return
        val page = _currentPage.value
        val current = StudyDocumentJsonCodec.parseNamedBookmarks(doc.bookmarksJson).toMutableList()
        val existingIdx = current.indexOfFirst { it.page == page }
        val added = if (existingIdx >= 0) {
            current.removeAt(existingIdx)
            false
        } else {
            current.add(
                PageBookmarkItem(
                    page = page,
                    label = "Page ${page + 1}",
                    createdAt = System.currentTimeMillis()
                )
            )
            true
        }
        val encoded = StudyDocumentJsonCodec.encodeNamedBookmarks(current)
        scope.launch {
            dao.updateBookmarks(doc.id, encoded)
            onStatusMessage(if (added) "Bookmarked page ${page + 1}" else "Removed bookmark on page ${page + 1}")
        }
    }

    fun upsertNamedBookmark(pageNumber: Int, label: String) {
        val doc = activeDocument.value ?: return
        val clamped = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        val cleanLabel = label.trim().ifBlank { "Page ${clamped + 1}" }
        val current = StudyDocumentJsonCodec.parseNamedBookmarks(doc.bookmarksJson).toMutableList()
        val idx = current.indexOfFirst { it.page == clamped }
        val entry = PageBookmarkItem(
            page = clamped,
            label = cleanLabel,
            createdAt = if (idx >= 0 && current[idx].createdAt > 0L) current[idx].createdAt else System.currentTimeMillis()
        )
        if (idx >= 0) {
            current[idx] = entry
        } else {
            current.add(entry)
        }
        val encoded = StudyDocumentJsonCodec.encodeNamedBookmarks(current)
        scope.launch {
            dao.updateBookmarks(doc.id, encoded)
            onStatusMessage("Saved bookmark \"$cleanLabel\" (p.${clamped + 1})")
        }
    }

    fun removeNamedBookmark(pageNumber: Int) {
        val doc = activeDocument.value ?: return
        val current = StudyDocumentJsonCodec.parseNamedBookmarks(doc.bookmarksJson)
            .filterNot { it.page == pageNumber }
        val encoded = StudyDocumentJsonCodec.encodeNamedBookmarks(current)
        scope.launch {
            dao.updateBookmarks(doc.id, encoded)
            onStatusMessage("Removed bookmark on page ${pageNumber + 1}")
        }
    }

    fun searchActiveDocument(query: String) {
        val doc = activeDocument.value ?: return
        val sessionKey = loadedSessionId ?: "doc:${doc.id}"
        _searchQuery.value = query
        searchQueryBySession[sessionKey] = query
        sessionController.updateActiveSessionState(persistNow = false) { it.copy(searchQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _searchResults.value = emptyList()
            searchResultsBySession[sessionKey] = emptyList()
            _isSearching.value = false
            _searchProgress.value = StudyDocSearchProgress(0, doc.pageCount)
            return
        }
        searchJob = scope.launch {
            _isSearching.value = true
            _searchProgress.value = StudyDocSearchProgress(0, doc.pageCount)
            try {
                val annPayloadMap = withContext(Dispatchers.IO) {
                    dao.getAnnotationsForDocumentOnce(doc.id).associate { entity ->
                        entity.pageNumber to StudyDocumentJsonCodec.parsePageAnnotations(entity.annotationsJson)
                    }
                }
                StudyDocOcrEngine.searchDocument(
                    context = application,
                    document = doc,
                    annotationsByPage = annPayloadMap,
                    query = trimmed,
                    onProgress = { scanned, total ->
                        if (_activeDocumentId.value == doc.id) {
                            _searchProgress.value = StudyDocSearchProgress(scanned, total)
                        }
                    },
                    onPartialResults = { hits ->
                        searchResultsBySession[sessionKey] = hits
                        if (_activeDocumentId.value == doc.id && (loadedSessionId ?: "doc:${doc.id}") == sessionKey) {
                            _searchResults.value = hits
                        }
                    }
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (_activeDocumentId.value == doc.id) {
                    onStatusMessage(e.message ?: "Search failed on ${doc.title}")
                }
            } finally {
                if (_activeDocumentId.value == doc.id) {
                    _isSearching.value = false
                }
            }
        }
    }

    fun cancelSearch() {
        searchJob?.cancel()
        _isSearching.value = false
    }

    fun clearSearch() {
        searchJob?.cancel()
        _isSearching.value = false
        _searchQuery.value = ""
        _searchResults.value = emptyList()
        val sessionKey = loadedSessionId ?: _activeDocumentId.value?.let { "doc:$it" }
        if (sessionKey != null) {
            searchQueryBySession[sessionKey] = ""
            searchResultsBySession[sessionKey] = emptyList()
        }
        sessionController.updateActiveSessionState(persistNow = false) { it.copy(searchQuery = "") }
        _searchProgress.value = StudyDocSearchProgress(0, activeDocument.value?.pageCount ?: 0)
    }

    fun runOcrCrop(normRect: NormalizedRect) {
        val doc = activeDocument.value ?: return
        val page = _currentPage.value
        ocrJob?.cancel()
        ocrJob = scope.launch {
            _isRunningOcr.value = true
            _ocrError.value = null
            try {
                val file = AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
                val extracted = StudyDocOcrEngine.extractTextFromCrop(
                    file = file,
                    mimeType = doc.mimeType,
                    docId = doc.id,
                    pageNumber = page,
                    normRect = normRect
                )
                if (_activeDocumentId.value == doc.id) {
                    _ocrResult.value = StudyDocOcrCropResult(
                        text = extracted,
                        pageNumber = page,
                        rect = normRect
                    )
                    if (extracted.isBlank()) {
                        onStatusMessage("No legible text detected in crop region — you can type or adjust box.")
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (_activeDocumentId.value == doc.id) {
                    val msg = e.message ?: "OCR crop extraction failed."
                    _ocrError.value = msg
                    onStatusMessage(msg)
                }
            } finally {
                _isRunningOcr.value = false
            }
        }
    }

    fun clearOcrResult() {
        ocrJob?.cancel()
        _ocrResult.value = null
        _ocrError.value = null
        _isRunningOcr.value = false
    }

    fun mutatePage(pageNumber: Int, nextPayload: PageAnnotationsPayload, nextMasks: List<MaskTapeBox>) {
        val docId = _activeDocumentId.value ?: return
        val prevSnapshot = activeAnnotationsByPage.value[pageNumber]
            ?: PageAnnotationSnapshot(PageAnnotationsPayload(), emptyList())

        historyByPage.value = historyByPage.value.toMutableMap().apply {
            val cur = this[pageNumber] ?: PageHistoryStacks()
            this[pageNumber] = PageHistoryStacks(
                undo = (cur.undo.takeLast(29) + prevSnapshot),
                redo = emptyList()
            )
        }

        scope.launch {
            dao.upsertPageAnnotation(
                DocumentAnnotationEntity(
                    documentId = docId,
                    pageNumber = pageNumber,
                    annotationsJson = StudyDocumentJsonCodec.encodePageAnnotations(nextPayload),
                    masksJson = StudyDocumentJsonCodec.encodeMasks(nextMasks),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun mutateCurrentPage(nextPayload: PageAnnotationsPayload, nextMasks: List<MaskTapeBox>) {
        mutatePage(_currentPage.value, nextPayload, nextMasks)
    }

    fun undoCurrentPage() {
        val docId = _activeDocumentId.value ?: return
        val page = _currentPage.value
        val stacks = historyByPage.value[page] ?: return
        if (stacks.undo.isEmpty()) return
        val target = stacks.undo.last()
        val current = activeAnnotationsByPage.value[page]
            ?: PageAnnotationSnapshot(PageAnnotationsPayload(), emptyList())

        historyByPage.value = historyByPage.value.toMutableMap().apply {
            this[page] = PageHistoryStacks(
                undo = stacks.undo.dropLast(1),
                redo = stacks.redo + current
            )
        }

        scope.launch {
            dao.upsertPageAnnotation(
                DocumentAnnotationEntity(
                    documentId = docId,
                    pageNumber = page,
                    annotationsJson = StudyDocumentJsonCodec.encodePageAnnotations(target.payload),
                    masksJson = StudyDocumentJsonCodec.encodeMasks(target.masks),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun redoCurrentPage() {
        val docId = _activeDocumentId.value ?: return
        val page = _currentPage.value
        val stacks = historyByPage.value[page] ?: return
        if (stacks.redo.isEmpty()) return
        val target = stacks.redo.last()
        val current = activeAnnotationsByPage.value[page]
            ?: PageAnnotationSnapshot(PageAnnotationsPayload(), emptyList())

        historyByPage.value = historyByPage.value.toMutableMap().apply {
            this[page] = PageHistoryStacks(
                undo = stacks.undo + current,
                redo = stacks.redo.dropLast(1)
            )
        }

        scope.launch {
            dao.upsertPageAnnotation(
                DocumentAnnotationEntity(
                    documentId = docId,
                    pageNumber = page,
                    annotationsJson = StudyDocumentJsonCodec.encodePageAnnotations(target.payload),
                    masksJson = StudyDocumentJsonCodec.encodeMasks(target.masks),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun clearLayerOnCurrentPage(layer: AnnotationLayerKey) {
        val page = _currentPage.value
        val current = activeAnnotationsByPage.value[page]
            ?: PageAnnotationSnapshot(PageAnnotationsPayload(), emptyList())
        val p = current.payload
        val m = current.masks
        when (layer) {
            AnnotationLayerKey.HIGHLIGHTS -> if (p.highlights.isNotEmpty()) mutatePage(page, p.copy(highlights = emptyList()), m)
            AnnotationLayerKey.INK -> if (p.inkStrokes.isNotEmpty()) mutatePage(page, p.copy(inkStrokes = emptyList()), m)
            AnnotationLayerKey.TEXT_NOTES -> if (p.textNotes.isNotEmpty()) mutatePage(page, p.copy(textNotes = emptyList()), m)
            AnnotationLayerKey.SHAPES -> if (p.shapes.isNotEmpty()) mutatePage(page, p.copy(shapes = emptyList()), m)
            AnnotationLayerKey.MASKS -> if (m.isNotEmpty()) mutatePage(page, p, emptyList())
        }
    }

    fun clearAllOnCurrentPage() {
        val page = _currentPage.value
        val current = activeAnnotationsByPage.value[page] ?: return
        if (current.payload.isEmpty && current.masks.isEmpty()) return
        mutatePage(page, PageAnnotationsPayload(), emptyList())
    }

    fun toggleMaskRevealedOnPage(pageNumber: Int, maskId: String) {
        val docId = _activeDocumentId.value ?: return
        val current = activeAnnotationsByPage.value[pageNumber] ?: return
        val nextMasks = current.masks.map { m ->
            if (m.id == maskId) m.copy(isRevealed = !m.isRevealed) else m
        }
        scope.launch {
            dao.upsertPageAnnotation(
                DocumentAnnotationEntity(
                    documentId = docId,
                    pageNumber = pageNumber,
                    annotationsJson = StudyDocumentJsonCodec.encodePageAnnotations(current.payload),
                    masksJson = StudyDocumentJsonCodec.encodeMasks(nextMasks),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleMaskRevealed(maskId: String) {
        toggleMaskRevealedOnPage(_currentPage.value, maskId)
    }

    private fun updatePrefs(transform: (DocumentViewerPrefs) -> DocumentViewerPrefs) {
        val doc = activeDocument.value ?: return
        val currentPrefs = StudyDocumentJsonCodec.parseViewerPrefs(doc.viewerPrefsJson)
        val next = transform(currentPrefs)
        val encoded = StudyDocumentJsonCodec.encodeViewerPrefs(next)
        scope.launch {
            dao.updateViewerPrefs(doc.id, encoded)
        }
    }

    fun toggleLayerVisibility(layer: AnnotationLayerKey) {
        updatePrefs { prefs ->
            val lv = prefs.layerVisibility
            val nextLv = when (layer) {
                AnnotationLayerKey.HIGHLIGHTS -> lv.copy(highlights = !lv.highlights)
                AnnotationLayerKey.INK -> lv.copy(ink = !lv.ink)
                AnnotationLayerKey.TEXT_NOTES -> lv.copy(textNotes = !lv.textNotes)
                AnnotationLayerKey.SHAPES -> lv.copy(shapes = !lv.shapes)
                AnnotationLayerKey.MASKS -> lv.copy(masks = !lv.masks)
            }
            prefs.copy(layerVisibility = nextLv)
        }
    }

    fun toggleShowAllAnnotations() {
        updatePrefs { prefs ->
            prefs.copy(showAllAnnotations = !prefs.showAllAnnotations)
        }
    }

    fun updateCoverSheet(coverSheet: CoverSheetState) {
        updatePrefs { prefs ->
            prefs.copy(coverSheet = coverSheet.clamped())
        }
    }

    fun deleteDocumentCascade(documentId: String) {
        sessionController.purgeSessionsForDeletedDocument(documentId)
        if (_activeDocumentId.value == documentId) {
            syncReaderToControllerActiveSession()
        }
        bitmapCache.invalidateDocument(documentId)
        thumbnailCache.invalidateDocument(documentId)
        scope.launch {
            withContext(Dispatchers.IO) {
                AppPrivateDocumentStore.deleteDocumentCompletely(application, db, documentId)
                StudyDocOcrEngine.deleteOcrCache(application, documentId)
                AppPrivateDocumentStore.sweepOrphanFiles(application, db)
            }
            onStatusMessage("Deleted study document & annotations")
        }
    }

    fun exportAnnotatedPdfToUri(destinationUri: Uri) {
        val doc = activeDocument.value ?: return
        scope.launch {
            _isExporting.value = true
            try {
                val annMap = withContext(Dispatchers.IO) {
                    dao.getAnnotationsForDocumentOnce(doc.id).associateBy { it.pageNumber }
                }
                application.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    AnnotatedDocumentExporter.exportToStream(application, doc, annMap, out)
                } ?: throw IllegalStateException("Unable to open destination file for PDF export.")
                onStatusMessage("Exported annotated PDF copy (original untouched)")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                onStatusMessage(e.message ?: "Failed to export annotated PDF.")
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun createAnnotatedPdfShareUri(onReady: (Uri) -> Unit) {
        val doc = activeDocument.value ?: return
        scope.launch {
            _isExporting.value = true
            try {
                val annMap = withContext(Dispatchers.IO) {
                    dao.getAnnotationsForDocumentOnce(doc.id).associateBy { it.pageNumber }
                }
                val uri = AnnotatedDocumentExporter.exportToShareUri(application, doc, annMap)
                onReady(uri)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                onStatusMessage(e.message ?: "Failed to prepare annotated PDF share.")
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun clearResources() {
        importJob?.cancel()
        renderJob?.cancel()
        prefetchJob?.cancel()
        structureJob?.cancel()
        scrollSaveJob?.cancel()
        readingHistoryJob?.cancel()
        searchJob?.cancel()
        ocrJob?.cancel()
        bitmapCache.clear()
        thumbnailCache.clear()
    }
}
