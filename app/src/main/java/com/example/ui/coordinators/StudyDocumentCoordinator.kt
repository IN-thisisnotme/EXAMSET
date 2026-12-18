package com.example.ui.coordinators

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.AppDatabase
import com.example.data.DocumentAnnotationEntity
import com.example.data.ExamSetPreferences
import com.example.data.HierarchicalBookmarkEntity
import com.example.data.PageSearchIndexEntity
import com.example.data.ReadingHistoryEntity
import com.example.data.StudyDocumentEntity
import com.example.model.AnnotationLayerKey
import com.example.model.BookmarkImportance
import com.example.model.CanvasObjectAnnotation
import com.example.model.CanvasObjectKind
import com.example.model.CoverSheetState
import com.example.model.DocumentOutlineNode
import com.example.model.DocumentSessionModel
import com.example.model.DocumentViewerPrefs
import com.example.model.HierarchicalBookmarkModel
import com.example.model.ImportPolicyPreset
import com.example.model.ImportQuotaState
import com.example.model.LimitExceededDetails
import com.example.model.MaskTapeBox
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.PageBookmarkItem
import com.example.model.PageIndexStatus
import com.example.model.PdfLinkHitbox
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.ReadingRulerState
import com.example.model.SplitDirection
import com.example.model.StudyDocIndexSummary
import com.example.model.StudyDocSearchFilters
import com.example.model.StudyDocSearchMatch
import com.example.model.StudyDocSearchProgress
import com.example.model.StudyDocSearchScope
import com.example.model.StudyDocSearchSource
import com.example.model.StudyDocStage3Codec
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
import com.example.util.DefaultAndroidDocumentProber
import com.example.util.DocumentImportOutcome
import com.example.util.DocumentImportProgress
import com.example.util.PdfStructureParser
import com.example.util.SessionPasswordVault
import com.example.util.StudyDocDiagnosticKind
import com.example.util.StudyDocOcrEngine
import com.example.util.StudyDocPageRenderResult
import com.example.util.StudyDocRenderDiagnostic
import com.example.util.StudyDocumentDiagnostics
import com.example.util.StudyDocumentKind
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
    val existingDocument: StudyDocumentEntity,
    val openAfterImport: Boolean = false
)

data class PendingPasswordPdf(
    val sourceUri: Uri,
    val displayName: String,
    val declaredMimeType: String?,
    val linkedSubject: String,
    val allowDuplicate: Boolean,
    val allowOneTimeOverride: Boolean,
    val message: String,
    val isBadPassword: Boolean = false,
    val attemptNonce: Long = System.nanoTime(),
    val openAfterImport: Boolean = false
)

data class PendingDocumentUnlock(
    val documentId: String,
    val displayName: String,
    val message: String,
    val isBadPassword: Boolean = false,
    val targetPage: Int? = null,
    val attemptNonce: Long = System.nanoTime()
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
    val tabBarHidden: StateFlow<Boolean> get() = sessionController.tabBarHidden
    val interactionMode: StateFlow<com.example.model.PdfAnnotationInteractionMode> get() = sessionController.interactionMode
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

    private val _pendingDocumentUnlock = MutableStateFlow<PendingDocumentUnlock?>(null)
    val pendingDocumentUnlock: StateFlow<PendingDocumentUnlock?> = _pendingDocumentUnlock.asStateFlow()

    // Strictly process-memory-only passwords for active encrypted PDFs (zeroed on close/delete/clear).
    private val sessionPasswordVault = SessionPasswordVault()
    private val unlockPromptSuppressedDocs = HashSet<String>()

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

    private val _currentScrollOffset = MutableStateFlow(0f)
    val currentScrollOffset: StateFlow<Float> = _currentScrollOffset.asStateFlow()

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

    private val _renderDiagnostic = MutableStateFlow<StudyDocRenderDiagnostic?>(null)
    val renderDiagnostic: StateFlow<StudyDocRenderDiagnostic?> = _renderDiagnostic.asStateFlow()

    private val _renderRetryNonce = MutableStateFlow(0)
    val renderRetryNonce: StateFlow<Int> = _renderRetryNonce.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    private val _pendingDuplicate = MutableStateFlow<PendingStudyDocDuplicate?>(null)
    val pendingDuplicate: StateFlow<PendingStudyDocDuplicate?> = _pendingDuplicate.asStateFlow()

    private var pendingOverrideSubjectTag: String = ""
    private var pendingOverrideOpenAfterImport: Boolean = false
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
    private val searchFiltersBySession = HashMap<String, StudyDocSearchFilters>()
    private val searchMatchIdxBySession = HashMap<String, Int>()
    private val searchStaleBySession = HashMap<String, Boolean>()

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

    private val _searchFilters = MutableStateFlow(StudyDocSearchFilters())
    val searchFilters: StateFlow<StudyDocSearchFilters> = _searchFilters.asStateFlow()

    private val _activeSearchMatchIndex = MutableStateFlow(-1)
    val activeSearchMatchIndex: StateFlow<Int> = _activeSearchMatchIndex.asStateFlow()

    private val _searchResultsStale = MutableStateFlow(false)
    val searchResultsStale: StateFlow<Boolean> = _searchResultsStale.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchProgress = MutableStateFlow(StudyDocSearchProgress(0, 0))
    val searchProgress: StateFlow<StudyDocSearchProgress> = _searchProgress.asStateFlow()

    private val _indexingDocId = MutableStateFlow<String?>(null)
    private val _indexingPaused = MutableStateFlow(false)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeDocIndexSummary: StateFlow<StudyDocIndexSummary> = combine(
        activeDocument,
        _activeDocumentId.flatMapLatest { docId ->
            if (docId == null) flowOf(emptyList()) else dao.observePageIndexesForDocument(docId)
        },
        _indexingDocId,
        _indexingPaused
    ) { doc, entries, indexingDocId, isPaused ->
        if (doc == null) {
            StudyDocIndexSummary()
        } else {
            StudyDocOcrEngine.computeIndexSummary(
                documentId = doc.id,
                totalPages = doc.pageCount,
                entries = entries,
                isIndexing = indexingDocId == doc.id,
                isPaused = isPaused && indexingDocId == null
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, StudyDocIndexSummary())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeHierarchicalBookmarks: StateFlow<List<HierarchicalBookmarkModel>> =
        _activeDocumentId.flatMapLatest { docId ->
            if (docId == null) {
                flowOf(emptyList())
            } else {
                dao.observeHierarchicalBookmarksForDocument(docId).map { list ->
                    list.map { it.toModel() }
                }
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val allHierarchicalBookmarks: StateFlow<List<HierarchicalBookmarkModel>> =
        dao.observeAllHierarchicalBookmarks()
            .map { list -> list.map { it.toModel() } }
            .catch { emit(emptyList()) }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())



    private val _ocrError = MutableStateFlow<String?>(null)
    val ocrError: StateFlow<String?> = _ocrError.asStateFlow()

    private var importJob: Job? = null
    private var renderJob: Job? = null
    private var prefetchJob: Job? = null
    private var structureJob: Job? = null
    private var scrollSaveJob: Job? = null
    private var readingHistoryJob: Job? = null
    private var searchJob: Job? = null
    private var indexingJob: Job? = null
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
        customPerFileLimitMb: Int
    ) {
        val current = appPreferences.getPdfImportQuotaState()
        val customBytes = (customPerFileLimitMb.toLong() * 1024L * 1024L).coerceIn(
            ImportPolicyPreset.MIN_CUSTOM_BYTES,
            ImportPolicyPreset.MAX_CUSTOM_BYTES
        )
        val updated = current.copy(
            policyPreset = preset,
            customPerFileLimitBytes = customBytes
        )
        appPreferences.savePdfImportQuotaState(updated)
        _importQuotaState.value = updated
        onStatusMessage("Saved PDF import policy (${preset.label})")
    }

    // [DEPRECATED 2026-12-13] Reason: Monthly Budget reset retired with Monthly Budget removal. Restore if: monthly quota tracking returns.
    // fun resetMonthlyImportQuota() { ... }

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
            allowOneTimeOverride = true,
            openAfterImport = pendingOverrideOpenAfterImport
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
            password = password,
            openAfterImport = pending.openAfterImport
        )
    }

    fun dismissPasswordPrompt() {
        _pendingPasswordPdf.value = null
    }

    fun requestUnlockDocument(documentId: String, pageNumber: Int? = null, reasonMessage: String? = null) {
        val doc = documentsFlow.value.firstOrNull { it.id == documentId } ?: activeDocument.value
        val displayTitle = doc?.title ?: "Encrypted PDF"
        unlockPromptSuppressedDocs.remove(documentId)
        _pendingDocumentUnlock.value = PendingDocumentUnlock(
            documentId = documentId,
            displayName = displayTitle,
            message = reasonMessage ?: "This PDF is encrypted. Enter its password to unlock it in session memory.",
            isBadPassword = false,
            targetPage = pageNumber
        )
    }

    fun dismissDocumentUnlockPrompt() {
        val pending = _pendingDocumentUnlock.value
        if (pending != null) {
            unlockPromptSuppressedDocs.add(pending.documentId)
        }
        _pendingDocumentUnlock.value = null
    }

    fun submitDocumentUnlockPassword(password: String) {
        val pending = _pendingDocumentUnlock.value ?: return
        if (password.isBlank()) {
            _pendingDocumentUnlock.value = pending.copy(
                message = "Please enter the document password.",
                isBadPassword = true,
                attemptNonce = System.nanoTime()
            )
            return
        }
        val doc = documentsFlow.value.firstOrNull { it.id == pending.documentId }
            ?: activeDocument.value?.takeIf { it.id == pending.documentId }
        if (doc == null) {
            _pendingDocumentUnlock.value = null
            return
        }
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
                }
                val kind = StudyDocumentKind.fromMimeOrExtension(doc.mimeType, file.extension)
                    ?: StudyDocumentKind.PDF
                withContext(Dispatchers.IO) {
                    DefaultAndroidDocumentProber.probeWithPassword(file, kind, password)
                }
                // Password verified: keep ONLY in active session memory vault, never persisted or logged.
                sessionPasswordVault.put(doc.id, password)
                unlockPromptSuppressedDocs.remove(doc.id)
                _pendingDocumentUnlock.value = null
                bitmapCache.invalidateDocument(doc.id)
                _renderDiagnostic.value = null
                _renderError.value = null
                _renderRetryNonce.value = _renderRetryNonce.value + 1
                if (_activeDocumentId.value == doc.id) {
                    requestRenderPage(pending.targetPage ?: _currentPage.value, lastRenderTargetWidthPx, doc)
                }
                onStatusMessage("Unlocked \"${doc.title}\" for active session")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val diag = StudyDocumentDiagnostics.classifyThrowable(
                    throwable = e,
                    pageNumber = pending.targetPage,
                    passwordSupplied = true
                )
                if (diag.kind == StudyDocDiagnosticKind.BAD_PASSWORD ||
                    diag.kind == StudyDocDiagnosticKind.PASSWORD_REQUIRED
                ) {
                    _pendingDocumentUnlock.value = pending.copy(
                        message = "Incorrect password. Please check and try again.",
                        isBadPassword = true,
                        attemptNonce = System.nanoTime()
                    )
                } else {
                    _pendingDocumentUnlock.value = null
                    _renderDiagnostic.value = diag
                    _renderError.value = diag.message
                    onStatusMessage(diag.message)
                }
            }
        }
    }

    fun hasSessionPasswordInMemory(documentId: String): Boolean =
        sessionPasswordVault.hasPassword(documentId)

    fun lockDocumentSession(documentId: String) {
        sessionPasswordVault.clearDocument(documentId)
        bitmapCache.invalidateDocument(documentId)
        thumbnailCache.invalidateDocument(documentId)
        _renderRetryNonce.value = _renderRetryNonce.value + 1
    }

    fun importFromUri(
        uri: Uri,
        linkedSubject: String,
        allowDuplicate: Boolean = false,
        allowOneTimeOverride: Boolean = false,
        password: String? = null,
        relinkMissingPresetOldDocId: String? = null,
        openAfterImport: Boolean = false
    ) {
        importJob?.cancel()
        pendingOverrideSubjectTag = linkedSubject
        pendingOverrideOpenAfterImport = openAfterImport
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
                        if (!password.isNullOrBlank()) {
                            sessionPasswordVault.put(outcome.document.id, password)
                        }
                        // [DEPRECATED 2026-12-13] Reason: Monthly import byte counter retired with Monthly Budget removal.
                        val relinkTargetId = pendingRelinkMissingDocId
                        pendingRelinkMissingDocId = null
                        if (!relinkTargetId.isNullOrBlank()) {
                            sessionController.relinkMissingPresetDocument(relinkTargetId, outcome.document)
                            syncReaderToControllerActiveSession()
                            onStatusMessage("Relinked preset entry to \"${outcome.document.title}\"")
                        } else if (openAfterImport) {
                            onStatusMessage("Imported \"${outcome.document.title}\" (${outcome.document.pageCount}p)")
                            openDocument(outcome.document.id, outcome.document)
                        } else {
                            // [DEPRECATED 2026-12-12] Reason: Unconditional openDocument(...) switched away from the active reader document on in-reader imports. Option B saves to Library without switching. Restore if: immediate switch is desired.
                            // openDocument(outcome.document.id, outcome.document)
                            onStatusMessage("Imported \"${outcome.document.title}\" (${outcome.document.pageCount}p) — saved to Library")
                        }
                    }
                    is DocumentImportOutcome.DuplicateDetected -> {
                        if (!password.isNullOrBlank()) {
                            sessionPasswordVault.put(outcome.existingDocument.id, password)
                        }
                        _pendingDuplicate.value = PendingStudyDocDuplicate(
                            sourceUri = uri,
                            displayName = outcome.proposedTitle,
                            declaredMimeType = mimeType,
                            linkedSubject = linkedSubject,
                            existingDocument = outcome.existingDocument,
                            openAfterImport = openAfterImport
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
                            message = outcome.message,
                            isBadPassword = outcome.isBadPassword,
                            openAfterImport = openAfterImport
                        )
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val diag = StudyDocumentDiagnostics.classifyThrowable(
                    throwable = e,
                    passwordSupplied = !password.isNullOrBlank()
                )
                val msg = StudyDocumentDiagnostics.sanitizeNoSecrets(diag.message, password)
                    .ifBlank { "Unable to validate or import the selected document." }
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
        importFromUri(
            dup.sourceUri,
            dup.linkedSubject,
            allowDuplicate = true,
            openAfterImport = dup.openAfterImport
        )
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
        searchFiltersBySession[prevSessId] = _searchFilters.value
        searchMatchIdxBySession[prevSessId] = _activeSearchMatchIndex.value
        searchStaleBySession[prevSessId] = _searchResultsStale.value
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
        val outgoingSessionId = loadedSessionId
        val outgoingDocId = _activeDocumentId.value
        if (outgoingSessionId != null && outgoingSessionId != session.sessionId && outgoingDocId != null) {
            scrollSaveJob?.cancel()
            val prevPage = _currentPage.value
            val prevOffset = _currentScrollOffset.value.coerceAtLeast(0f)
            sessionController.flushSessionProgress(outgoingSessionId, prevPage, prevOffset)
            scope.launch {
                val outDoc = documentsFlow.value.firstOrNull { it.id == outgoingDocId }
                val (clampedOut, safeOffset) = com.example.model.clampPageAndScrollOffset(
                    prevPage,
                    prevOffset,
                    outDoc?.pageCount ?: Int.MAX_VALUE
                )
                dao.updateReadingPosition(outgoingDocId, clampedOut, safeOffset)
            }
        }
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
        _searchFilters.value = (searchFiltersBySession[session.sessionId] ?: StudyDocSearchFilters(pageRangeEnd = doc.pageCount.coerceAtLeast(1)))
            .normalized(doc.pageCount)
        _activeSearchMatchIndex.value = searchMatchIdxBySession[session.sessionId]
            ?: if (_searchResults.value.isNotEmpty()) 0 else -1
        _searchResultsStale.value = searchStaleBySession[session.sessionId] ?: false
        _isSearching.value = false
        _searchProgress.value = StudyDocSearchProgress(0, doc.pageCount)
        _isPresentationMode.value = false
        _renderError.value = null
        _renderDiagnostic.value = null
        unlockPromptSuppressedDocs.remove(doc.id)
        _ocrError.value = null

        val (startPage, startOffset) = com.example.model.clampPageAndScrollOffset(
            page = session.currentPage,
            scrollOffset = session.scrollOffset,
            pageCount = doc.pageCount
        )
        _activeDocumentId.value = doc.id
        _currentPage.value = startPage
        _currentScrollOffset.value = startOffset
        if (startPage != session.currentPage || startOffset != session.scrollOffset || session.sidebarOpen) {
            sessionController.updateSessionById(session.sessionId, persistNow = true) {
                it.copy(currentPage = startPage, scrollOffset = startOffset, sidebarOpen = false)
            }
        }
        recordHighestPageReached(doc, startPage)
        scheduleRecordReadingHistory(doc, startPage)
        requestRenderPage(startPage, lastRenderTargetWidthPx, doc)
        scope.launch(Dispatchers.IO) {
            val file = runCatching { AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef) }.getOrNull()
                ?: return@launch
            val sessionPw = sessionPasswordVault.getOrNull(doc.id)
            val probePages = (-2..2).map { (startPage + it).coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0)) }.distinct()
            probePages.forEach { p ->
                StudyDocumentRenderer.readPageAspectRatio(doc.id, file, doc.mimeType, p, password = sessionPw)
            }
        }
        if (!sameDocument) {
            loadDocumentStructure(doc)
            ensureLegacyBookmarksMigrated(doc)
        }
    }

    private fun ensureLegacyBookmarksMigrated(doc: StudyDocumentEntity) {
        scope.launch(Dispatchers.IO) {
            val legacy = StudyDocumentJsonCodec.parseNamedBookmarks(doc.bookmarksJson)
            if (legacy.isEmpty()) return@launch
            val existing = dao.getHierarchicalBookmarksForDocumentOnce(doc.id).map { it.toModel() }
            val toInsert = StudyDocStage3Codec.legacyBookmarksToHierarchical(doc.id, legacy, existing)
            if (toInsert.isNotEmpty()) {
                dao.upsertHierarchicalBookmarks(toInsert.map { it.toEntity() })
            }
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
        flushReadingPositionCheckpoint()
        saveCurrentSessionTransientState()
        loadedSessionId = null
        renderJob?.cancel()
        prefetchJob?.cancel()
        structureJob?.cancel()
        scrollSaveJob?.cancel()
        readingHistoryJob?.cancel()
        searchJob?.cancel()
        indexingJob?.cancel()
        ocrJob?.cancel()
        _indexingDocId.value = null
        _activeDocumentId.value = null
        _pageBitmap.value = null
        _isPresentationMode.value = false
        _backPageStack.value = emptyList()
        _forwardPageStack.value = emptyList()
        _embeddedOutlines.value = emptyList()
        _pdfLinksByPage.value = emptyMap()
        _renderError.value = null
        _renderDiagnostic.value = null
        _pendingDocumentUnlock.value = null
        _searchQuery.value = ""
        _searchResults.value = emptyList()
        _activeSearchMatchIndex.value = -1
        _searchResultsStale.value = false
        _isSearching.value = false
        _searchProgress.value = StudyDocSearchProgress(0, 0)
        _ocrError.value = null
        historyByPage.value = emptyMap()
        if (clearSessions) {
            sessionPasswordVault.clearAll()
            unlockPromptSuppressedDocs.clear()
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
        _currentScrollOffset.value = 0f
        sessionController.updateActiveSessionState { it.copy(currentPage = clamped, scrollOffset = 0f) }
        requestRenderPage(clamped, targetWidthPx, doc)
        schedulePrefetchAdjacentPages(doc, clamped, targetWidthPx)
        scope.launch {
            dao.updateReadingPosition(doc.id, clamped, 0f)
        }
        recordHighestPageReached(doc, clamped)
        scheduleRecordReadingHistory(doc, clamped)
    }

    fun onVisiblePageTracked(
        pageNumber: Int,
        targetWidthPx: Int = lastRenderTargetWidthPx,
        scrollOffsetPx: Float? = null
    ) {
        val doc = activeDocument.value ?: return
        val clamped = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        val safeOffset = (scrollOffsetPx ?: _currentScrollOffset.value).coerceAtLeast(0f)
        val pageChanged = _currentPage.value != clamped
        val offsetChanged = kotlin.math.abs(_currentScrollOffset.value - safeOffset) >= 2f
        if (pageChanged || offsetChanged) {
            _currentPage.value = clamped
            _currentScrollOffset.value = safeOffset
            sessionController.updateActiveSessionState(persistNow = false) {
                it.copy(currentPage = clamped, scrollOffset = safeOffset)
            }
            if (pageChanged) {
                recordHighestPageReached(doc, clamped)
                scheduleRecordReadingHistory(doc, clamped)
            }
            scrollSaveJob?.cancel()
            scrollSaveJob = scope.launch {
                delay(420)
                dao.updateReadingPosition(doc.id, clamped, safeOffset)
                sessionController.updateActiveSessionState {
                    it.copy(currentPage = clamped, scrollOffset = safeOffset)
                }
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

    suspend fun loadPageBitmapWithDiagnostic(
        doc: StudyDocumentEntity,
        pageNumber: Int,
        targetWidthPx: Int
    ): StudyDocPageRenderResult {
        val clampedW = targetWidthPx.coerceIn(320, 2000)
        val clampedPage = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        val sessionPw = sessionPasswordVault.getOrNull(doc.id)
        return try {
            val file = AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
            val bmp = StudyDocumentRenderer.renderPage(
                docId = doc.id,
                file = file,
                mimeType = doc.mimeType,
                pageNumber = clampedPage,
                targetWidthPx = clampedW,
                cache = bitmapCache,
                password = sessionPw
            )
            StudyDocPageRenderResult(bitmap = bmp, diagnostic = null)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            val diag = StudyDocumentDiagnostics.classifyThrowable(
                throwable = e,
                pageNumber = clampedPage,
                passwordSupplied = !sessionPw.isNullOrBlank()
            )
            if (diag.isUnlockable &&
                _pendingDocumentUnlock.value == null &&
                doc.id !in unlockPromptSuppressedDocs
            ) {
                _pendingDocumentUnlock.value = PendingDocumentUnlock(
                    documentId = doc.id,
                    displayName = doc.title,
                    message = diag.message,
                    isBadPassword = diag.kind == StudyDocDiagnosticKind.BAD_PASSWORD,
                    targetPage = clampedPage
                )
            }
            StudyDocPageRenderResult(bitmap = null, diagnostic = diag)
        }
    }

    suspend fun loadPageBitmapForViewport(
        doc: StudyDocumentEntity,
        pageNumber: Int,
        targetWidthPx: Int
    ): Bitmap? = loadPageBitmapWithDiagnostic(doc, pageNumber, targetWidthPx).bitmap

    fun getCachedPageAspectRatio(docId: String, pageNumber: Int): Float? =
        StudyDocumentRenderer.getCachedPageAspectRatio(docId, pageNumber)

    suspend fun loadPageAspectRatio(doc: StudyDocumentEntity, pageNumber: Int): Float? {
        val clampedPage = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        return try {
            val file = AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
            StudyDocumentRenderer.readPageAspectRatio(
                docId = doc.id,
                file = file,
                mimeType = doc.mimeType,
                pageNumber = clampedPage,
                password = sessionPasswordVault.getOrNull(doc.id)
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
                cache = thumbnailCache,
                password = sessionPasswordVault.getOrNull(doc.id)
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
            val sessionPw = sessionPasswordVault.getOrNull(doc.id)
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
                        cache = bitmapCache,
                        password = sessionPw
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
            _renderDiagnostic.value = null
            val sessionPw = sessionPasswordVault.getOrNull(doc.id)
            try {
                val file = AppPrivateDocumentStore.resolvePrivateFile(application, doc.storageRef)
                val bmp = StudyDocumentRenderer.renderPage(
                    docId = doc.id,
                    file = file,
                    mimeType = doc.mimeType,
                    pageNumber = clampedPage,
                    targetWidthPx = lastRenderTargetWidthPx,
                    cache = bitmapCache,
                    password = sessionPw
                )
                if (_activeDocumentId.value == doc.id && _currentPage.value == clampedPage) {
                    _pageBitmap.value = bmp
                    _renderDiagnostic.value = null
                    _renderError.value = null
                }
                schedulePrefetchAdjacentPages(doc, clampedPage, lastRenderTargetWidthPx)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (_activeDocumentId.value == doc.id) {
                    val diag = StudyDocumentDiagnostics.classifyThrowable(
                        throwable = e,
                        pageNumber = clampedPage,
                        passwordSupplied = !sessionPw.isNullOrBlank()
                    )
                    _renderDiagnostic.value = diag
                    _renderError.value = diag.message
                    if (diag.isUnlockable &&
                        _pendingDocumentUnlock.value == null &&
                        doc.id !in unlockPromptSuppressedDocs
                    ) {
                        _pendingDocumentUnlock.value = PendingDocumentUnlock(
                            documentId = doc.id,
                            displayName = doc.title,
                            message = diag.message,
                            isBadPassword = diag.kind == StudyDocDiagnosticKind.BAD_PASSWORD,
                            targetPage = clampedPage
                        )
                    }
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
        _currentScrollOffset.value = clamped
        sessionController.updateActiveSessionState(persistNow = false) {
            it.copy(currentPage = page, scrollOffset = clamped)
        }
        scrollSaveJob?.cancel()
        scrollSaveJob = scope.launch {
            delay(420)
            dao.updateReadingPosition(docId, page, clamped)
            sessionController.updateActiveSessionState {
                it.copy(currentPage = page, scrollOffset = clamped)
            }
        }
    }

    fun flushReadingPositionCheckpoint() {
        val docId = _activeDocumentId.value ?: return
        val doc = activeDocument.value
        val (clampedPage, safeOffset) = com.example.model.clampPageAndScrollOffset(
            page = _currentPage.value,
            scrollOffset = _currentScrollOffset.value,
            pageCount = doc?.pageCount ?: Int.MAX_VALUE
        )
        scrollSaveJob?.cancel()
        scrollSaveJob = null
        loadedSessionId?.let { sessId ->
            sessionController.flushSessionProgress(sessId, clampedPage, safeOffset, doc?.pageCount)
        }
        scope.launch {
            dao.updateReadingPosition(docId, clampedPage, safeOffset)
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

    /** Renames (or merges into an existing) user folder by retagging its documents. Explicit user action only. */
    fun renameSubjectFolder(oldName: String, newName: String) {
        scope.launch {
            val all = dao.getAllDocumentsOnce()
            val plan = com.example.util.StudyDocFolders.planRename(
                all.map { it.id to it.linkedSubject },
                oldName,
                newName
            )
            if (!plan.valid) {
                onStatusMessage("Enter a different, non-empty folder name.")
                return@launch
            }
            val now = System.currentTimeMillis()
            all.filter { it.id in plan.ids }.forEach { doc ->
                dao.upsertDocument(doc.copy(linkedSubject = plan.target, updatedAt = now))
            }
            onStatusMessage(
                if (plan.mergesIntoExisting) "Merged \"$oldName\" into \"${plan.target}\""
                else "Renamed folder \"$oldName\" to \"${plan.target}\""
            )
        }
    }

    /** Moves every document in the folder back to the Library root. Nothing is deleted. */
    fun unfileSubjectFolder(name: String) {
        scope.launch {
            val folder = com.example.util.StudyDocFolders.normalize(name)
            val now = System.currentTimeMillis()
            val docs = dao.getAllDocumentsOnce().filter {
                com.example.util.StudyDocFolders.normalize(it.linkedSubject) == folder
            }
            docs.forEach { dao.upsertDocument(it.copy(linkedSubject = "", updatedAt = now)) }
            onStatusMessage("Unfiled ${docs.size} document${if (docs.size == 1) "" else "s"} from \"$folder\"")
        }
    }

    private fun hasMultipleViewsForActiveDoc(): Boolean {
        val docId = _activeDocumentId.value ?: return false
        return sessionController.openSessions.value.count { it.documentId == docId } > 1
    }

    fun setReadingMode(mode: ReadingMode) {
        val preservedPage = _currentPage.value
        _currentScrollOffset.value = 0f
        scrollSaveJob?.cancel()
        sessionController.updateActiveSessionState {
            it.copy(readingMode = mode, currentPage = preservedPage, scrollOffset = 0f)
        }
        if (!hasMultipleViewsForActiveDoc()) {
            updatePrefs { prefs -> prefs.copy(readingMode = mode) }
        }
        _activeDocumentId.value?.let { docId ->
            scope.launch { dao.updateReadingPosition(docId, preservedPage, 0f) }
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

    fun toggleCropMarginPreview() {
        updatePrefs { prefs -> prefs.copy(cropMarginPreview = !prefs.cropMarginPreview) }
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
        markSearchResultsStaleIfActive()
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

    fun addCustomOutlineNode(title: String, pageNumber: Int, level: Int = 0, parentId: String? = null) {
        val doc = activeDocument.value ?: return
        val cleanTitle = title.trim().ifBlank { "Chapter / Note" }
        val clampedPage = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        val newNode = DocumentOutlineNode(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            pageNumber = clampedPage,
            level = level.coerceIn(0, 5),
            isCustom = true
        )
        updatePrefs { prefs ->
            prefs.copy(
                customOutline = StudyDocStage3Codec.insertCustomOutlineChild(
                    nodes = prefs.customOutline,
                    parentId = parentId,
                    newNode = newNode
                )
            )
        }
        onStatusMessage("Added outline entry \"$cleanTitle\" (p.${clampedPage + 1})")
    }

    fun renameCustomOutlineNode(nodeId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        updatePrefs { prefs ->
            prefs.copy(
                customOutline = StudyDocStage3Codec.renameCustomOutlineRecursive(
                    nodes = prefs.customOutline,
                    nodeId = nodeId,
                    newTitle = clean
                )
            )
        }
    }

    fun deleteCustomOutlineNode(nodeId: String) {
        updatePrefs { prefs ->
            prefs.copy(
                customOutline = StudyDocStage3Codec.deleteCustomOutlineRecursive(
                    nodes = prefs.customOutline,
                    nodeId = nodeId
                )
            )
        }
    }

    private suspend fun syncLegacyBookmarksFromHierarchical(docId: String) {
        val doc = dao.getDocumentById(docId) ?: return
        val hier = dao.getHierarchicalBookmarksForDocumentOnce(docId)
            .filter { !it.isFolder }
            .sortedWith(compareBy<HierarchicalBookmarkEntity> { it.pageNumber }.thenBy { it.sortOrder })
        val legacyList = hier.distinctBy { it.pageNumber }.map { item ->
            PageBookmarkItem(
                page = item.pageNumber.coerceAtLeast(0),
                label = item.title,
                createdAt = item.createdAt
            )
        }
        dao.updateBookmarks(docId, StudyDocumentJsonCodec.encodeNamedBookmarks(legacyList))
    }

    fun toggleBookmarkCurrentPage() {
        val doc = activeDocument.value ?: return
        val page = _currentPage.value
        scope.launch {
            val currentHier = dao.getHierarchicalBookmarksForDocumentOnce(doc.id)
            val existingPageItem = currentHier.firstOrNull { !it.isFolder && it.pageNumber == page }
            if (existingPageItem != null) {
                dao.deleteHierarchicalBookmarkById(existingPageItem.id)
                syncLegacyBookmarksFromHierarchical(doc.id)
                markSearchResultsStaleIfActive()
                onStatusMessage("Removed bookmark on page ${page + 1}")
            } else {
                val now = System.currentTimeMillis()
                val newItem = HierarchicalBookmarkEntity(
                    id = "bm_${UUID.randomUUID().toString().take(8)}",
                    documentId = doc.id,
                    parentId = null,
                    isFolder = false,
                    pageNumber = page,
                    title = "Page ${page + 1}",
                    createdAt = now,
                    updatedAt = now
                )
                dao.upsertHierarchicalBookmark(newItem)
                syncLegacyBookmarksFromHierarchical(doc.id)
                markSearchResultsStaleIfActive()
                onStatusMessage("Bookmarked page ${page + 1}")
            }
        }
    }

    fun upsertNamedBookmark(pageNumber: Int, label: String) {
        val doc = activeDocument.value ?: return
        val clamped = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        val cleanLabel = label.trim().ifBlank { "Page ${clamped + 1}" }
        scope.launch {
            val existing = dao.getHierarchicalBookmarksForDocumentOnce(doc.id)
                .firstOrNull { !it.isFolder && it.pageNumber == clamped }
            val now = System.currentTimeMillis()
            val entity = existing?.copy(title = cleanLabel, updatedAt = now)
                ?: HierarchicalBookmarkEntity(
                    id = "bm_${UUID.randomUUID().toString().take(8)}",
                    documentId = doc.id,
                    parentId = null,
                    isFolder = false,
                    pageNumber = clamped,
                    title = cleanLabel,
                    createdAt = now,
                    updatedAt = now
                )
            dao.upsertHierarchicalBookmark(entity)
            syncLegacyBookmarksFromHierarchical(doc.id)
            markSearchResultsStaleIfActive()
            onStatusMessage("Saved bookmark \"$cleanLabel\" (p.${clamped + 1})")
        }
    }

    fun removeNamedBookmark(pageNumber: Int) {
        val doc = activeDocument.value ?: return
        scope.launch {
            val toRemove = dao.getHierarchicalBookmarksForDocumentOnce(doc.id)
                .filter { !it.isFolder && it.pageNumber == pageNumber }
                .map { it.id }
            if (toRemove.isNotEmpty()) {
                dao.deleteHierarchicalBookmarksByIds(toRemove)
            }
            syncLegacyBookmarksFromHierarchical(doc.id)
            markSearchResultsStaleIfActive()
            onStatusMessage("Removed bookmark on page ${pageNumber + 1}")
        }
    }

    fun upsertHierarchicalBookmark(
        bookmarkId: String? = null,
        title: String,
        isFolder: Boolean = false,
        parentId: String? = null,
        pageNumber: Int = _currentPage.value,
        description: String = "",
        category: String = "",
        colorHex: String = "#F59E0B",
        importance: BookmarkImportance = BookmarkImportance.NORMAL,
        anchorSnippet: String = "",
        anchorRect: NormalizedRect? = null
    ) {
        val doc = activeDocument.value ?: return
        val cleanTitle = StudyDocStage3Codec.sanitizeShortText(title, 140)
            .ifBlank { if (isFolder) "New Folder" else "Page ${pageNumber + 1}" }
        val clampedPage = if (isFolder) 0 else pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        scope.launch {
            val existingList = dao.getHierarchicalBookmarksForDocumentOnce(doc.id).map { it.toModel() }
            val byId = existingList.associateBy { it.id }
            val targetId = bookmarkId?.takeIf { it.isNotBlank() } ?: "bm_${UUID.randomUUID().toString().take(10)}"
            val safeParentId = parentId?.takeIf { pid ->
                pid.isNotBlank() && !StudyDocStage3Codec.wouldCreateBookmarkCycle(targetId, pid, byId)
            }
            if (!parentId.isNullOrBlank() && safeParentId == null) {
                onStatusMessage("Ignored invalid parent folder (cycle or max depth reached).")
            }
            val now = System.currentTimeMillis()
            val prev = byId[targetId]
            val model = HierarchicalBookmarkModel(
                id = targetId,
                documentId = doc.id,
                parentId = safeParentId,
                isFolder = isFolder,
                pageNumber = clampedPage,
                title = cleanTitle,
                description = StudyDocStage3Codec.sanitizeShortText(description, 400),
                category = StudyDocStage3Codec.sanitizeShortText(category, 60),
                colorHex = StudyDocStage3Codec.sanitizeHexColor(colorHex),
                importance = importance,
                anchorSnippet = StudyDocStage3Codec.sanitizeShortText(anchorSnippet, 240),
                anchorRect = anchorRect ?: prev?.anchorRect,
                sortOrder = prev?.sortOrder ?: existingList.size,
                createdAt = prev?.createdAt ?: now,
                updatedAt = now
            )
            dao.upsertHierarchicalBookmark(model.toEntity())
            syncLegacyBookmarksFromHierarchical(doc.id)
            markSearchResultsStaleIfActive()
            onStatusMessage(if (isFolder) "Saved folder \"$cleanTitle\"" else "Saved bookmark \"$cleanTitle\"")
        }
    }

    fun moveHierarchicalBookmark(bookmarkId: String, newParentId: String?) {
        val doc = activeDocument.value ?: return
        scope.launch {
            val all = dao.getHierarchicalBookmarksForDocumentOnce(doc.id).map { it.toModel() }
            val byId = all.associateBy { it.id }
            val item = byId[bookmarkId] ?: return@launch
            if (!newParentId.isNullOrBlank() &&
                StudyDocStage3Codec.wouldCreateBookmarkCycle(bookmarkId, newParentId, byId)
            ) {
                onStatusMessage("Cannot move a folder inside itself or its own subfolder.")
                return@launch
            }
            dao.upsertHierarchicalBookmark(
                item.copy(parentId = newParentId?.takeIf { it.isNotBlank() }, updatedAt = System.currentTimeMillis()).toEntity()
            )
            markSearchResultsStaleIfActive()
        }
    }

    fun deleteHierarchicalBookmark(bookmarkId: String, deleteChildren: Boolean = true) {
        val doc = activeDocument.value ?: return
        scope.launch {
            val all = dao.getHierarchicalBookmarksForDocumentOnce(doc.id).map { it.toModel() }
            if (deleteChildren) {
                val toDelete = StudyDocStage3Codec.collectDescendantIds(bookmarkId, all).toList()
                if (toDelete.isNotEmpty()) {
                    dao.deleteHierarchicalBookmarksByIds(toDelete)
                }
            } else {
                all.filter { it.parentId == bookmarkId }.forEach { child ->
                    dao.upsertHierarchicalBookmark(
                        child.copy(parentId = null, updatedAt = System.currentTimeMillis()).toEntity()
                    )
                }
                dao.deleteHierarchicalBookmarkById(bookmarkId)
            }
            syncLegacyBookmarksFromHierarchical(doc.id)
            markSearchResultsStaleIfActive()
            onStatusMessage("Removed bookmark")
        }
    }

    fun exportActiveBookmarksJson(): String? {
        val doc = activeDocument.value ?: return null
        return StudyDocStage3Codec.exportBookmarksToJson(doc.title, activeHierarchicalBookmarks.value)
    }

    /**
     * `5B` Markdown study summary. Reads saved annotations off the main thread; returns null when
     * no document is open. [audioByAnnotationId] comes from the audio recorder's cue links.
     */
    suspend fun buildActiveStudySummaryMarkdown(
        audioByAnnotationId: Map<String, com.example.util.StudySummaryAudioRef>
    ): String? {
        val doc = activeDocument.value ?: return null
        val bookmarks = activeHierarchicalBookmarks.value
        return withContext(Dispatchers.IO) {
            val pages = dao.getAnnotationsForDocumentOnce(doc.id).associate {
                it.pageNumber to StudyDocumentJsonCodec.parsePageAnnotations(it.annotationsJson)
            }
            com.example.util.StudySummaryMarkdownExporter.build(
                documentTitle = doc.title,
                pageCount = doc.pageCount,
                bookmarks = bookmarks,
                annotationsByPage = pages,
                audioByAnnotationId = audioByAnnotationId,
                exportedOn = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date())
            )
        }
    }

    fun exportActiveBookmarksMarkdown(): String? {
        val doc = activeDocument.value ?: return null
        return StudyDocStage3Codec.exportBookmarksToMarkdown(doc.title, activeHierarchicalBookmarks.value)
    }

    fun importBookmarksForActiveDoc(rawContent: String, isMarkdown: Boolean, replaceExisting: Boolean = false) {
        val doc = activeDocument.value ?: return
        scope.launch {
            try {
                val parsed = if (isMarkdown) {
                    StudyDocStage3Codec.parseImportedBookmarksMarkdown(rawContent, doc.id, doc.pageCount)
                } else {
                    StudyDocStage3Codec.parseImportedBookmarksJson(rawContent, doc.id, doc.pageCount)
                }
                if (parsed.imported.isEmpty()) {
                    onStatusMessage("No valid bookmarks found in import file.")
                    return@launch
                }
                if (replaceExisting) {
                    dao.deleteAllHierarchicalBookmarksForDocument(doc.id)
                }
                dao.upsertHierarchicalBookmarks(parsed.imported.map { it.toEntity() })
                syncLegacyBookmarksFromHierarchical(doc.id)
                markSearchResultsStaleIfActive()
                val warnNote = if (parsed.warnings.isNotEmpty()) " (${parsed.warnings.size} warning(s))" else ""
                onStatusMessage("Imported ${parsed.imported.size} bookmark item(s)$warnNote")
            } catch (e: Exception) {
                onStatusMessage(e.message ?: "Bookmark import failed validation.")
            }
        }
    }

    private fun markSearchResultsStaleIfActive() {
        val sessionKey = loadedSessionId ?: _activeDocumentId.value?.let { "doc:$it" } ?: return
        if (_searchResults.value.isNotEmpty()) {
            _searchResultsStale.value = true
            searchStaleBySession[sessionKey] = true
        }
    }

    fun updateSearchFilters(nextFilters: StudyDocSearchFilters) {
        val total = activeDocument.value?.pageCount ?: 1
        val normalized = nextFilters.normalized(total)
        _searchFilters.value = normalized
        val sessionKey = loadedSessionId ?: _activeDocumentId.value?.let { "doc:$it" }
        if (sessionKey != null) {
            searchFiltersBySession[sessionKey] = normalized
        }
        if (_searchQuery.value.isNotBlank()) {
            searchActiveDocument(_searchQuery.value)
        }
    }

    fun startOrResumeBackgroundIndexing(forceReindex: Boolean = false) {
        val doc = activeDocument.value ?: return
        indexingJob?.cancel()
        _indexingPaused.value = false
        indexingJob = scope.launch {
            _indexingDocId.value = doc.id
            try {
                val summary = StudyDocOcrEngine.indexDocumentIncremental(
                    context = application,
                    dao = dao,
                    document = doc,
                    forceReindex = forceReindex,
                    onProgress = { prog ->
                        if (_activeDocumentId.value == doc.id) {
                            _searchProgress.value = prog
                        }
                    }
                )
                onStatusMessage(
                    if (summary.noSelectableTextPages == doc.pageCount) {
                        "Indexed ${doc.title}: no selectable text or OCR text detected."
                    } else {
                        "Indexed ${summary.indexedPages}/${doc.pageCount} pages (${summary.indexedNativePages} native, ${summary.indexedOcrPages} OCR)."
                    }
                )
                if (_searchQuery.value.isNotBlank()) {
                    _searchResultsStale.value = true
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                onStatusMessage(e.message ?: "Indexing paused due to an error.")
            } finally {
                if (_indexingDocId.value == doc.id) {
                    _indexingDocId.value = null
                }
            }
        }
    }

    fun pauseOrCancelIndexing() {
        indexingJob?.cancel()
        indexingJob = null
        _indexingDocId.value = null
        _indexingPaused.value = true
        onStatusMessage("Background indexing paused — progress saved.")
    }

    fun invalidatePageSearchIndex(documentId: String, pageNumber: Int) {
        scope.launch {
            StudyDocOcrEngine.invalidatePageIndex(application, dao, documentId, pageNumber)
            markSearchResultsStaleIfActive()
            onStatusMessage("Invalidated search index for page ${pageNumber + 1}.")
        }
    }

    fun openDocumentAndJump(documentId: String, pageNumber: Int) {
        val doc = documentsFlow.value.firstOrNull { it.id == documentId } ?: return
        val clamped = pageNumber.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        if (_activeDocumentId.value == documentId) {
            selectPage(clamped)
            return
        }
        val existingSess = sessionController.openSessions.value.firstOrNull { it.documentId == documentId }
        if (existingSess != null) {
            activateTabSession(existingSess.sessionId)
            selectPage(clamped)
        } else {
            openDocument(documentId, doc, duplicateView = false, startPageOverride = clamped)
        }
    }

    fun selectSearchMatch(index: Int) {
        val list = _searchResults.value
        if (index !in list.indices) return
        _activeSearchMatchIndex.value = index
        loadedSessionId?.let { searchMatchIdxBySession[it] = index }
        val hit = list[index]
        val targetDocId = hit.documentId.ifBlank { _activeDocumentId.value ?: return }
        openDocumentAndJump(targetDocId, hit.pageNumber)
    }

    fun stepSearchMatch(delta: Int): StudyDocSearchMatch? {
        val list = _searchResults.value
        if (list.isEmpty()) return null
        val cur = _activeSearchMatchIndex.value
        val next = if (cur < 0) 0 else ((cur + delta) % list.size + list.size) % list.size
        selectSearchMatch(next)
        return list[next]
    }

    fun searchActiveDocument(query: String) {
        val doc = activeDocument.value ?: return
        val sessionKey = loadedSessionId ?: "doc:${doc.id}"
        val normalizedFilters = _searchFilters.value.normalized(doc.pageCount)
        _searchFilters.value = normalizedFilters
        searchFiltersBySession[sessionKey] = normalizedFilters
        _searchQuery.value = query
        searchQueryBySession[sessionKey] = query
        _searchResultsStale.value = false
        searchStaleBySession[sessionKey] = false
        sessionController.updateActiveSessionState(persistNow = false) { it.copy(searchQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _searchResults.value = emptyList()
            searchResultsBySession[sessionKey] = emptyList()
            _activeSearchMatchIndex.value = -1
            searchMatchIdxBySession[sessionKey] = -1
            _isSearching.value = false
            _searchProgress.value = StudyDocSearchProgress(0, doc.pageCount)
            return
        }
        searchJob = scope.launch {
            _isSearching.value = true
            _searchProgress.value = StudyDocSearchProgress(0, doc.pageCount)
            try {
                val allDocs = documentsFlow.value
                val openDocIds = sessionController.openSessions.value.map { it.documentId }.toSet()
                val targetDocs = when (normalizedFilters.scope) {
                    StudyDocSearchScope.CURRENT_PAGE,
                    StudyDocSearchScope.CURRENT_DOCUMENT,
                    StudyDocSearchScope.PAGE_RANGE -> listOf(doc)
                    StudyDocSearchScope.ALL_OPEN_TABS ->
                        allDocs.filter { it.id in openDocIds }.ifEmpty { listOf(doc) }
                    StudyDocSearchScope.ENTIRE_LIBRARY -> allDocs
                }

                suspend fun runSnapshotPass() {
                    val indexMap = HashMap<String, List<PageSearchIndexEntity>>()
                    val annMap = HashMap<String, Map<Int, PageAnnotationsPayload>>()
                    val bmMap = HashMap<String, List<HierarchicalBookmarkEntity>>()
                    withContext(Dispatchers.IO) {
                        for (td in targetDocs) {
                            indexMap[td.id] = dao.getPageIndexesForDocumentOnce(td.id)
                            annMap[td.id] = dao.getAnnotationsForDocumentOnce(td.id).associate { entity ->
                                entity.pageNumber to StudyDocumentJsonCodec.parsePageAnnotations(entity.annotationsJson)
                            }
                            bmMap[td.id] = dao.getHierarchicalBookmarksForDocumentOnce(td.id)
                        }
                    }
                    val hits = StudyDocOcrEngine.searchInMemorySnapshots(
                        documents = allDocs,
                        activeDocumentId = doc.id,
                        currentPage = _currentPage.value,
                        openTabDocumentIds = openDocIds,
                        query = trimmed,
                        filters = normalizedFilters,
                        indexEntriesByDoc = indexMap,
                        annotationsByDoc = annMap,
                        hierarchicalBookmarksByDoc = bmMap
                    )
                    searchResultsBySession[sessionKey] = hits
                    val nextIdx = if (hits.isEmpty()) -1 else 0
                    searchMatchIdxBySession[sessionKey] = nextIdx
                    if (_activeDocumentId.value == doc.id && (loadedSessionId ?: "doc:${doc.id}") == sessionKey) {
                        _searchResults.value = hits
                        _activeSearchMatchIndex.value = nextIdx
                    }
                }

                // 1. Immediate pass over existing indexed pages, notes & bookmarks
                runSnapshotPass()

                // 2. Incrementally index missing target pages if NATIVE or OCR sources are active
                val needsPageText = StudyDocSearchSource.NATIVE in normalizedFilters.sources ||
                    StudyDocSearchSource.OCR in normalizedFilters.sources
                if (needsPageText) {
                    for (td in targetDocs) {
                        ensureActive()
                        val pageRangeForDoc: List<Int>? = when {
                            td.id == doc.id && normalizedFilters.scope == StudyDocSearchScope.CURRENT_PAGE ->
                                listOf(_currentPage.value.coerceIn(0, (td.pageCount - 1).coerceAtLeast(0)))
                            td.id == doc.id && normalizedFilters.scope == StudyDocSearchScope.PAGE_RANGE ->
                                ((normalizedFilters.pageRangeStart - 1) until normalizedFilters.pageRangeEnd)
                                    .filter { it in 0 until td.pageCount }
                            else -> null
                        }
                        _indexingDocId.value = td.id
                        try {
                            StudyDocOcrEngine.indexDocumentIncremental(
                                context = application,
                                dao = dao,
                                document = td,
                                forceReindex = false,
                                pageNumbers = pageRangeForDoc,
                                onProgress = { prog ->
                                    if (_activeDocumentId.value == doc.id) {
                                        _searchProgress.value = prog.copy(
                                            statusMessage = if (targetDocs.size > 1) "${td.title}: ${prog.statusMessage}" else prog.statusMessage
                                        )
                                    }
                                }
                            )
                        } finally {
                            if (_indexingDocId.value == td.id) _indexingDocId.value = null
                        }
                        runSnapshotPass()
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (_activeDocumentId.value == doc.id) {
                    onStatusMessage(e.message ?: "Search failed on ${doc.title}")
                }
            } finally {
                _indexingDocId.value = null
                if (_activeDocumentId.value == doc.id) {
                    _isSearching.value = false
                }
            }
        }
    }

    fun cancelSearch() {
        searchJob?.cancel()
        _indexingDocId.value = null
        _indexingPaused.value = true
        _isSearching.value = false
    }

    fun clearSearch() {
        searchJob?.cancel()
        _indexingDocId.value = null
        _isSearching.value = false
        _searchQuery.value = ""
        _searchResults.value = emptyList()
        _activeSearchMatchIndex.value = -1
        _searchResultsStale.value = false
        val sessionKey = loadedSessionId ?: _activeDocumentId.value?.let { "doc:$it" }
        if (sessionKey != null) {
            searchQueryBySession[sessionKey] = ""
            searchResultsBySession[sessionKey] = emptyList()
            searchMatchIdxBySession[sessionKey] = -1
            searchStaleBySession[sessionKey] = false
        }
        sessionController.updateActiveSessionState(persistNow = false) { it.copy(searchQuery = "") }
        _searchProgress.value = StudyDocSearchProgress(0, activeDocument.value?.pageCount ?: 0)
    }

    fun mutatePage(pageNumber: Int, nextPayload: PageAnnotationsPayload, nextMasks: List<MaskTapeBox>) {
        val docId = _activeDocumentId.value ?: return
        val prevSnapshot = activeAnnotationsByPage.value[pageNumber]
            ?: PageAnnotationSnapshot(PageAnnotationsPayload(), emptyList())
        markSearchResultsStaleIfActive()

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

    fun insertCanvasImageFromUri(uri: Uri, page: Int? = null, center: com.example.model.NormalizedPoint? = null) {
        val docId = _activeDocumentId.value ?: return
        val targetPage = page ?: _currentPage.value
        scope.launch {
            try {
                val imported = withContext(Dispatchers.IO) {
                    AppPrivateDocumentStore.importAnnotationImageFromUri(application, uri)
                }
                if (_activeDocumentId.value != docId) {
                    return@launch
                }
                val cachedPageAspect = getCachedPageAspectRatio(docId, targetPage)
                val bitmapAspect = _pageBitmap.value?.let { bmp ->
                    if (bmp.height > 0 && targetPage == _currentPage.value) {
                        bmp.width.toFloat() / bmp.height.toFloat()
                    } else null
                }
                val pageAspect = (cachedPageAspect ?: bitmapAspect ?: 0.7727f).coerceIn(0.25f, 4f)
                val imgAspect = (imported.widthPx.toFloat() / imported.heightPx.coerceAtLeast(1).toFloat())
                    .coerceIn(0.15f, 6f)
                val normRatio = (imgAspect / pageAspect).coerceIn(0.12f, 8f)
                val rawW: Float
                val rawH: Float
                if (normRatio >= 1f) {
                    rawW = 0.42f
                    rawH = (0.42f / normRatio).coerceIn(0.08f, 0.72f)
                } else {
                    rawH = 0.42f
                    rawW = (0.42f * normRatio).coerceIn(0.08f, 0.72f)
                }
                val boxW = rawW.coerceIn(0.08f, 0.86f)
                val boxH = rawH.coerceIn(0.08f, 0.86f)
                val boxX = ((center?.x ?: 0.5f) - boxW / 2f).coerceIn(0f, 1f - boxW)
                val boxY = ((center?.y ?: 0.5f) - boxH / 2f).coerceIn(0f, 1f - boxH)
                val newObj = CanvasObjectAnnotation(
                    id = "img_${System.currentTimeMillis()}_${(100..999).random()}",
                    kind = CanvasObjectKind.IMAGE_OBJECT,
                    rect = NormalizedRect(boxX, boxY, boxW, boxH),
                    assetRef = imported.assetRef,
                    label = "Image",
                    metadata = mapOf(
                        "widthPx" to imported.widthPx.toString(),
                        "heightPx" to imported.heightPx.toString(),
                        "mimeType" to imported.mimeType
                    )
                )
                val cur = activeAnnotationsByPage.value[targetPage]
                    ?: PageAnnotationSnapshot(PageAnnotationsPayload(), emptyList())
                mutatePage(
                    pageNumber = targetPage,
                    nextPayload = cur.payload.copy(canvasObjects = cur.payload.canvasObjects + newObj),
                    nextMasks = cur.masks
                )
                onStatusMessage("Inserted image on page ${targetPage + 1}.")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                onStatusMessage(e.message ?: "Failed to insert selected image.")
            }
        }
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
            AnnotationLayerKey.HIGHLIGHTS -> if (p.highlights.isNotEmpty() || p.textMarkups.isNotEmpty()) {
                mutatePage(page, p.copy(highlights = emptyList(), textMarkups = emptyList()), m)
            }
            AnnotationLayerKey.INK -> if (p.inkStrokes.isNotEmpty()) mutatePage(page, p.copy(inkStrokes = emptyList()), m)
            AnnotationLayerKey.TEXT_NOTES -> if (p.textNotes.isNotEmpty()) mutatePage(page, p.copy(textNotes = emptyList()), m)
            AnnotationLayerKey.SHAPES -> if (p.shapes.isNotEmpty() || p.canvasObjects.isNotEmpty()) {
                mutatePage(page, p.copy(shapes = emptyList(), canvasObjects = emptyList()), m)
            }
            AnnotationLayerKey.MASKS -> if (m.isNotEmpty()) mutatePage(page, p, emptyList())
        }
    }

    fun clearAllOnCurrentPage() {
        val page = _currentPage.value
        val current = activeAnnotationsByPage.value[page] ?: return
        if (current.payload.isEmpty && current.masks.isEmpty()) return
        mutatePage(page, PageAnnotationsPayload(), emptyList())
    }

    fun clearAllAnnotationsForActiveDocument() {
        val docId = _activeDocumentId.value ?: return
        if (activeAnnotationsByPage.value.isEmpty()) return
        // [DEPRECATED 2026-12-14] Reason: Replaced flat undoByDocAndPage/redoByDocAndPage maps with reactive historyByPage and historyCacheBySession. Restore if: flat doc+page undo maps are reintroduced.
        // undoByDocAndPage.keys.filter { it.startsWith("$docId:") }.forEach { undoByDocAndPage.remove(it) }
        // redoByDocAndPage.keys.filter { it.startsWith("$docId:") }.forEach { redoByDocAndPage.remove(it) }
        // refreshUndoRedoFlags()
        historyByPage.value = emptyMap()
        loadedSessionId?.let { historyCacheBySession.remove(it) }
        (sessionController.openSessions.value + sessionController.closedSessions.value)
            .filter { it.documentId == docId }
            .forEach { historyCacheBySession.remove(it.sessionId) }
        scope.launch {
            dao.deleteAllAnnotationsForDocument(docId)
            onStatusMessage("Deleted all annotations and notes")
        }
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
        sessionPasswordVault.clearDocument(documentId)
        unlockPromptSuppressedDocs.remove(documentId)
        if (_pendingDocumentUnlock.value?.documentId == documentId) {
            _pendingDocumentUnlock.value = null
        }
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
                com.example.util.ReflowSources.delete(application, documentId)
                AppPrivateDocumentStore.sweepOrphanFiles(application, db)
            }
            onStatusMessage("Deleted study document & annotations")
        }
    }

    fun exportAnnotatedPdfToUri(destinationUri: Uri, includeAnnotations: Boolean = true) {
        val doc = activeDocument.value ?: return
        val sessionPw = sessionPasswordVault.getOrNull(doc.id)
        scope.launch {
            _isExporting.value = true
            try {
                val annMap = withContext(Dispatchers.IO) {
                    dao.getAnnotationsForDocumentOnce(doc.id).associateBy { it.pageNumber }
                }
                application.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    AnnotatedDocumentExporter.exportToStream(
                        context = application,
                        document = doc,
                        annotationsByPage = annMap,
                        output = out,
                        password = sessionPw,
                        includeAnnotations = includeAnnotations
                    )
                } ?: throw IllegalStateException("Unable to open destination file for PDF export.")
                onStatusMessage(
                    if (includeAnnotations) "Exported annotated PDF copy (original untouched)"
                    else "Exported clean PDF copy without annotations"
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                onStatusMessage(StudyDocumentDiagnostics.sanitizeNoSecrets(e.message, sessionPw).ifBlank { "Failed to export annotated PDF." })
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun createAnnotatedPdfShareUri(includeAnnotations: Boolean = true, onReady: (Uri) -> Unit) {
        val doc = activeDocument.value ?: return
        val sessionPw = sessionPasswordVault.getOrNull(doc.id)
        scope.launch {
            _isExporting.value = true
            try {
                val annMap = withContext(Dispatchers.IO) {
                    dao.getAnnotationsForDocumentOnce(doc.id).associateBy { it.pageNumber }
                }
                val uri = AnnotatedDocumentExporter.exportToShareUri(
                    context = application,
                    document = doc,
                    annotationsByPage = annMap,
                    password = sessionPw,
                    includeAnnotations = includeAnnotations
                )
                onReady(uri)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                onStatusMessage(StudyDocumentDiagnostics.sanitizeNoSecrets(e.message, sessionPw).ifBlank { "Failed to prepare annotated PDF share." })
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
        indexingJob?.cancel()
        ocrJob?.cancel()
        sessionPasswordVault.clearAll()
        unlockPromptSuppressedDocs.clear()
        _pendingPasswordPdf.value = null
        _pendingDocumentUnlock.value = null
        bitmapCache.clear()
        thumbnailCache.clear()
    }
}

private fun HierarchicalBookmarkEntity.toModel(): HierarchicalBookmarkModel =
    HierarchicalBookmarkModel(
        id = id,
        documentId = documentId,
        parentId = parentId,
        isFolder = isFolder,
        pageNumber = pageNumber,
        title = title,
        description = description,
        category = category,
        colorHex = colorHex,
        importance = BookmarkImportance.fromWire(importance),
        anchorSnippet = anchorSnippet,
        anchorRect = StudyDocStage3Codec.parseNormalizedRect(anchorRectJson),
        sortOrder = sortOrder,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

private fun HierarchicalBookmarkModel.toEntity(): HierarchicalBookmarkEntity =
    HierarchicalBookmarkEntity(
        id = id,
        documentId = documentId,
        parentId = parentId,
        isFolder = isFolder,
        pageNumber = pageNumber,
        title = title,
        description = description,
        category = category,
        colorHex = StudyDocStage3Codec.sanitizeHexColor(colorHex),
        importance = importance.wireName,
        anchorSnippet = anchorSnippet,
        anchorRectJson = StudyDocStage3Codec.encodeNormalizedRect(anchorRect),
        sortOrder = sortOrder,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

