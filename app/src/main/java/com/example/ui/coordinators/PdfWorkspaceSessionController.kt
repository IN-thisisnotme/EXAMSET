package com.example.ui.coordinators

import com.example.data.DocumentSessionEntity
import com.example.data.ExamSetPreferences
import com.example.data.StudyDocumentDao
import com.example.data.StudyDocumentEntity
import com.example.data.TabGroupEntity
import com.example.data.WorkspacePresetEntity
import com.example.model.BottomQuickActionConfig
import com.example.model.DocumentSessionModel
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.SplitDirection
import com.example.model.StudyDocumentJsonCodec
import com.example.model.TabGroupModel
import com.example.model.TabLayoutMode
import com.example.model.WorkspacePresetModel
import com.example.model.WorkspaceVisibility
import com.example.model.ZoomMode
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingTabCloseRequest(
    val targetSessionIds: List<String>,
    val title: String,
    val message: String
)

data class MissingPresetDocEntry(
    val missingDocumentId: String,
    val missingTitle: String,
    val sessionTemplate: DocumentSessionModel
)

data class MissingPresetRecoveryState(
    val presetId: String,
    val presetName: String,
    val missingEntries: List<MissingPresetDocEntry>
)

internal fun DocumentSessionEntity.toModel(): DocumentSessionModel {
    val rotPrefs = StudyDocumentJsonCodec.parseViewerPrefs(viewRotationsJson)
    return DocumentSessionModel(
        sessionId = sessionId,
        documentId = documentId,
        tabOrder = tabOrder,
        tabLabel = tabLabel,
        colorTagHex = colorTagHex,
        isPinned = isPinned,
        isLocked = isLocked,
        groupId = groupId,
        currentPage = currentPage.coerceAtLeast(0),
        scrollOffset = scrollOffset.coerceAtLeast(0f),
        zoomMode = ZoomMode.fromWire(zoomMode),
        zoomScale = zoomScale.coerceIn(0.5f, 4.0f),
        readingMode = ReadingMode.fromWire(readingMode),
        readingAppearance = ReadingAppearance.fromWire(readingAppearance),
        brightness = brightness.coerceIn(0.65f, 1.4f),
        contrast = contrast.coerceIn(0.65f, 1.4f),
        viewRotationByPage = rotPrefs.pageRotations,
        sidebarOpen = sidebarOpen,
        searchQuery = searchQuery,
        hasPendingEdits = hasPendingEdits,
        lastActiveAt = lastActiveAt
    )
}

internal fun DocumentSessionModel.toEntity(isClosed: Boolean = false): DocumentSessionEntity {
    val rotJson = StudyDocumentJsonCodec.encodeViewerPrefs(
        com.example.model.DocumentViewerPrefs(pageRotations = viewRotationByPage)
    )
    return DocumentSessionEntity(
        sessionId = sessionId,
        documentId = documentId,
        tabOrder = tabOrder,
        tabLabel = tabLabel,
        colorTagHex = colorTagHex,
        isPinned = isPinned,
        isLocked = isLocked,
        groupId = groupId,
        currentPage = currentPage.coerceAtLeast(0),
        scrollOffset = scrollOffset.coerceAtLeast(0f),
        zoomMode = zoomMode.wireName,
        zoomScale = zoomScale.coerceIn(0.5f, 4.0f),
        readingMode = readingMode.wireName,
        readingAppearance = readingAppearance.wireName,
        brightness = brightness.coerceIn(0.65f, 1.4f),
        contrast = contrast.coerceIn(0.65f, 1.4f),
        viewRotationsJson = rotJson,
        sidebarOpen = sidebarOpen,
        searchQuery = searchQuery,
        hasPendingEdits = hasPendingEdits,
        lastActiveAt = lastActiveAt,
        isClosed = isClosed
    )
}

internal fun TabGroupEntity.toModel(): TabGroupModel = TabGroupModel(
    id = id,
    name = name,
    colorHex = colorHex,
    sortOrder = sortOrder,
    isCollapsed = isCollapsed,
    createdAt = createdAt,
    updatedAt = updatedAt
)

internal fun TabGroupModel.toEntity(): TabGroupEntity = TabGroupEntity(
    id = id,
    name = name,
    colorHex = colorHex,
    sortOrder = sortOrder,
    isCollapsed = isCollapsed,
    createdAt = createdAt,
    updatedAt = updatedAt
)

internal fun WorkspacePresetEntity.toModel(): WorkspacePresetModel = WorkspacePresetModel(
    id = id,
    name = name,
    description = description,
    tabs = StudyDocumentJsonCodec.parseSessionSnapshots(tabsJson),
    activeSessionId = activeSessionId,
    splitDirection = SplitDirection.fromWire(splitDirection),
    splitRatio = splitRatio.coerceIn(0.25f, 0.75f),
    createdAt = createdAt,
    updatedAt = updatedAt
)

internal fun WorkspacePresetModel.toEntity(): WorkspacePresetEntity = WorkspacePresetEntity(
    id = id,
    name = name,
    description = description,
    tabsJson = StudyDocumentJsonCodec.encodeSessionSnapshots(tabs),
    activeSessionId = activeSessionId,
    splitDirection = splitDirection.wireName,
    splitRatio = splitRatio.coerceIn(0.25f, 0.75f),
    createdAt = createdAt,
    updatedAt = updatedAt
)

class PdfWorkspaceSessionController(
    private val scope: CoroutineScope,
    private val dao: StudyDocumentDao,
    private val appPreferences: ExamSetPreferences,
    private val documentsFlow: StateFlow<List<StudyDocumentEntity>>,
    private val onStatusMessage: (String) -> Unit,
    private val onEvictInactiveDocs: (Set<String>) -> Unit = {}
) {
    private val _openSessions = MutableStateFlow<List<DocumentSessionModel>>(emptyList())
    val openSessions: StateFlow<List<DocumentSessionModel>> = _openSessions.asStateFlow()

    private val _closedSessions = MutableStateFlow<List<DocumentSessionModel>>(emptyList())
    val closedSessions: StateFlow<List<DocumentSessionModel>> = _closedSessions.asStateFlow()

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    val activeSession: StateFlow<DocumentSessionModel?> = combine(
        _openSessions,
        _activeSessionId
    ) { list, id ->
        if (id == null) null else list.firstOrNull { it.sessionId == id }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    private val _secondarySplitSessionId = MutableStateFlow<String?>(
        appPreferences.getPdfSecondarySplitSessionId()
    )
    val secondarySplitSessionId: StateFlow<String?> = _secondarySplitSessionId.asStateFlow()

    private val _splitDirection = MutableStateFlow(appPreferences.getPdfSplitDirection())
    val splitDirection: StateFlow<SplitDirection> = _splitDirection.asStateFlow()

    private val _splitRatio = MutableStateFlow(appPreferences.getPdfSplitRatio())
    val splitRatio: StateFlow<Float> = _splitRatio.asStateFlow()

    val tabGroups: StateFlow<List<TabGroupModel>> = dao.observeTabGroups()
        .map { list -> list.map { it.toModel() } }
        .catch { emit(emptyList()) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val workspacePresets: StateFlow<List<WorkspacePresetModel>> = dao.observeWorkspacePresets()
        .map { list -> list.map { it.toModel() } }
        .catch { emit(emptyList()) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _tabLayoutMode = MutableStateFlow(appPreferences.getPdfTabLayoutMode())
    val tabLayoutMode: StateFlow<TabLayoutMode> = _tabLayoutMode.asStateFlow()

    private val _workspaceVisibility = MutableStateFlow(appPreferences.getPdfWorkspaceVisibility())
    val workspaceVisibility: StateFlow<WorkspaceVisibility> = _workspaceVisibility.asStateFlow()

    private val _quickActionConfig = MutableStateFlow(appPreferences.getPdfQuickActionConfig())
    val quickActionConfig: StateFlow<BottomQuickActionConfig> = _quickActionConfig.asStateFlow()

    private val _restoreWorkspaceOnStartup = MutableStateFlow(appPreferences.getPdfRestoreWorkspaceOnStartup())
    val restoreWorkspaceOnStartup: StateFlow<Boolean> = _restoreWorkspaceOnStartup.asStateFlow()

    private val _tabBarHidden = MutableStateFlow(appPreferences.getPdfTabBarHidden())
    val tabBarHidden: StateFlow<Boolean> = _tabBarHidden.asStateFlow()

    private val _interactionMode = MutableStateFlow(appPreferences.getPdfInteractionMode())
    val interactionMode: StateFlow<com.example.model.PdfAnnotationInteractionMode> = _interactionMode.asStateFlow()

    private val _pendingTabCloseConfirmation = MutableStateFlow<PendingTabCloseRequest?>(null)
    val pendingTabCloseConfirmation: StateFlow<PendingTabCloseRequest?> = _pendingTabCloseConfirmation.asStateFlow()

    private val _missingPresetRecovery = MutableStateFlow<MissingPresetRecoveryState?>(null)
    val missingPresetRecovery: StateFlow<MissingPresetRecoveryState?> = _missingPresetRecovery.asStateFlow()

    private val _hasCompletedInitialRestore = MutableStateFlow(false)
    val hasCompletedInitialRestore: StateFlow<Boolean> = _hasCompletedInitialRestore.asStateFlow()

    init {
        scope.launch {
            restoreOrStartFresh()
        }
    }

    suspend fun restoreOrStartFresh() {
        val shouldRestore = appPreferences.getPdfRestoreWorkspaceOnStartup()
        _restoreWorkspaceOnStartup.value = shouldRestore
        if (!shouldRestore) {
            dao.deleteAllOpenDocumentSessions()
            _openSessions.value = emptyList()
            _closedSessions.value = dao.getClosedDocumentSessionsOnce(20).map { it.toModel() }
            setActiveSessionIdInternal(null)
            exitSplitScreen()
            _hasCompletedInitialRestore.value = true
            return
        }
        val docsById = documentsFlow.value.associateBy { it.id }
        val persistedOpen = normalizeSessionOrder(
            dao.getOpenDocumentSessionsOnce().map { entity ->
                val raw = entity.toModel()
                val doc = docsById[raw.documentId]
                normalizeSessionForContinuity(raw, doc?.pageCount ?: Int.MAX_VALUE)
            }
        )
        val persistedClosed = dao.getClosedDocumentSessionsOnce(20).map { it.toModel() }
        if (_openSessions.value.isEmpty()) {
            _openSessions.value = persistedOpen
            val savedActive = appPreferences.getPdfActiveSessionId()
            val resolvedActive = when {
                savedActive != null && persistedOpen.any { it.sessionId == savedActive } -> savedActive
                persistedOpen.isNotEmpty() -> persistedOpen.first().sessionId
                else -> null
            }
            setActiveSessionIdInternal(resolvedActive)
            val savedSplitSec = appPreferences.getPdfSecondarySplitSessionId()
            if (savedSplitSec != null && persistedOpen.none { it.sessionId == savedSplitSec }) {
                _secondarySplitSessionId.value = null
                _splitDirection.value = SplitDirection.NONE
                appPreferences.setPdfSecondarySplitSessionId(null)
                appPreferences.setPdfSplitDirection(SplitDirection.NONE)
            }
        }
        _closedSessions.value = persistedClosed
        evictUnusedDocumentResources()
        _hasCompletedInitialRestore.value = true
    }

    internal fun normalizeSessionForContinuity(
        session: DocumentSessionModel,
        pageCount: Int = Int.MAX_VALUE
    ): DocumentSessionModel {
        val (safePage, safeOffset) = com.example.model.clampPageAndScrollOffset(
            page = session.currentPage,
            scrollOffset = session.scrollOffset,
            pageCount = pageCount.coerceAtLeast(1)
        )
        return session.copy(
            currentPage = safePage,
            scrollOffset = safeOffset,
            sidebarOpen = false
        )
    }

    private fun normalizeSessionOrder(list: List<DocumentSessionModel>): List<DocumentSessionModel> {
        val sorted = list.sortedWith(
            compareByDescending<DocumentSessionModel> { it.isPinned }.thenBy { it.tabOrder }
        )
        return sorted.mapIndexed { idx, s -> s.copy(tabOrder = idx) }
    }

    private fun setActiveSessionIdInternal(sessionId: String?) {
        _activeSessionId.value = sessionId
        appPreferences.setPdfActiveSessionId(sessionId)
    }

    private fun evictUnusedDocumentResources() {
        val activeIds = buildSet {
            val actId = _activeSessionId.value
            val splitId = if (_splitDirection.value != SplitDirection.NONE) _secondarySplitSessionId.value else null
            _openSessions.value.forEach { s ->
                if (s.sessionId == actId || (splitId != null && s.sessionId == splitId)) {
                    add(s.documentId)
                }
            }
        }
        onEvictInactiveDocs(activeIds)
    }

    fun openOrActivateDocument(
        doc: StudyDocumentEntity,
        duplicateView: Boolean = false,
        startPageOverride: Int? = null
    ): DocumentSessionModel {
        val current = _openSessions.value
        if (!duplicateView) {
            val existing = current.firstOrNull { it.documentId == doc.id }
            if (existing != null) {
                val maxIdx = (doc.pageCount - 1).coerceAtLeast(0)
                val updated = if (startPageOverride != null) {
                    val safePage = startPageOverride.coerceIn(0, maxIdx)
                    existing.copy(
                        currentPage = safePage,
                        scrollOffset = 0f,
                        sidebarOpen = false,
                        lastActiveAt = System.currentTimeMillis()
                    )
                } else {
                    normalizeSessionForContinuity(existing, doc.pageCount).copy(
                        lastActiveAt = System.currentTimeMillis()
                    )
                }
                val nextList = current.map { if (it.sessionId == existing.sessionId) updated else it }
                _openSessions.value = nextList
                setActiveSessionIdInternal(updated.sessionId)
                scope.launch { dao.upsertDocumentSession(updated.toEntity(isClosed = false)) }
                evictUnusedDocumentResources()
                return updated
            }
        }

        val docPrefs = StudyDocumentJsonCodec.parseViewerPrefs(doc.viewerPrefsJson)
        val initialPage = (startPageOverride ?: doc.lastOpenedPage)
            .coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        val newSession = DocumentSessionModel(
            sessionId = "sess_${UUID.randomUUID().toString().take(12)}",
            documentId = doc.id,
            tabOrder = current.size,
            tabLabel = if (duplicateView && current.any { it.documentId == doc.id }) {
                "${doc.title.substringBeforeLast('.')} (View)"
            } else {
                ""
            },
            currentPage = initialPage,
            scrollOffset = if (startPageOverride == null) doc.readingScrollOffset else 0f,
            zoomMode = docPrefs.zoomMode,
            zoomScale = docPrefs.zoomScale,
            readingMode = docPrefs.readingMode,
            readingAppearance = docPrefs.readingAppearance,
            brightness = docPrefs.brightness,
            contrast = docPrefs.contrast,
            viewRotationByPage = docPrefs.pageRotations,
            sidebarOpen = false,
            searchQuery = "",
            hasPendingEdits = false,
            lastActiveAt = System.currentTimeMillis()
        )
        val nextList = normalizeSessionOrder(current + newSession)
        _openSessions.value = nextList
        setActiveSessionIdInternal(newSession.sessionId)
        scope.launch { dao.upsertDocumentSessions(nextList.map { it.toEntity(isClosed = false) }) }
        evictUnusedDocumentResources()
        return newSession
    }

    fun duplicateSessionView(sessionId: String): DocumentSessionModel? {
        val src = _openSessions.value.firstOrNull { it.sessionId == sessionId } ?: return null
        val doc = documentsFlow.value.firstOrNull { it.id == src.documentId }
        val baseTitle = src.tabLabel.ifBlank { doc?.title?.substringBeforeLast('.') ?: "Document" }
        val copySession = src.copy(
            sessionId = "sess_${UUID.randomUUID().toString().take(12)}",
            tabOrder = src.tabOrder + 1,
            tabLabel = "$baseTitle (View)",
            isPinned = false,
            isLocked = false,
            hasPendingEdits = false,
            lastActiveAt = System.currentTimeMillis()
        )
        val inserted = buildList {
            _openSessions.value.forEach { item ->
                add(item)
                if (item.sessionId == sessionId) add(copySession)
            }
        }
        val normalized = normalizeSessionOrder(inserted)
        _openSessions.value = normalized
        setActiveSessionIdInternal(copySession.sessionId)
        scope.launch { dao.upsertDocumentSessions(normalized.map { it.toEntity(isClosed = false) }) }
        return copySession
    }

    fun activateSession(sessionId: String) {
        val current = _openSessions.value
        val target = current.firstOrNull { it.sessionId == sessionId } ?: return
        val now = System.currentTimeMillis()
        val updated = target.copy(lastActiveAt = now)
        _openSessions.value = current.map { if (it.sessionId == sessionId) updated else it }
        setActiveSessionIdInternal(sessionId)
        scope.launch { dao.upsertDocumentSession(updated.toEntity(isClosed = false)) }
        evictUnusedDocumentResources()
    }

    fun updateActiveSessionState(
        persistNow: Boolean = true,
        transform: (DocumentSessionModel) -> DocumentSessionModel
    ) {
        val activeId = _activeSessionId.value ?: return
        updateSessionById(activeId, persistNow, transform)
    }

    fun updateSessionById(
        sessionId: String,
        persistNow: Boolean = true,
        transform: (DocumentSessionModel) -> DocumentSessionModel
    ) {
        val list = _openSessions.value
        val target = list.firstOrNull { it.sessionId == sessionId } ?: return
        val next = transform(target).copy(lastActiveAt = System.currentTimeMillis())
        if (next == target) return
        _openSessions.value = list.map { if (it.sessionId == sessionId) next else it }
        if (persistNow) {
            scope.launch { dao.upsertDocumentSession(next.toEntity(isClosed = false)) }
        }
    }

    fun flushSessionProgress(
        sessionId: String,
        page: Int,
        scrollOffset: Float,
        pageCount: Int? = null
    ) {
        val list = _openSessions.value
        val target = list.firstOrNull { it.sessionId == sessionId } ?: return
        val resolvedPageCount = pageCount
            ?: documentsFlow.value.firstOrNull { it.id == target.documentId }?.pageCount
            ?: Int.MAX_VALUE
        val (clampedPage, clampedOffset) = com.example.model.clampPageAndScrollOffset(
            page = page,
            scrollOffset = scrollOffset,
            pageCount = resolvedPageCount.coerceAtLeast(1)
        )
        val next = target.copy(
            currentPage = clampedPage,
            scrollOffset = clampedOffset,
            sidebarOpen = false,
            lastActiveAt = System.currentTimeMillis()
        )
        _openSessions.value = list.map { if (it.sessionId == sessionId) next else it }
        scope.launch { dao.upsertDocumentSession(next.toEntity(isClosed = false)) }
    }

    fun requestCloseSession(sessionId: String, force: Boolean = false) {
        val target = _openSessions.value.firstOrNull { it.sessionId == sessionId } ?: return
        if (!force && (target.isLocked || target.hasPendingEdits)) {
            val reasons = buildList {
                if (target.isLocked) add("This tab is locked.")
                if (target.hasPendingEdits) add("Unsaved annotations are pending.")
            }.joinToString(" ")
            _pendingTabCloseConfirmation.value = PendingTabCloseRequest(
                targetSessionIds = listOf(sessionId),
                title = "Close Protected Tab?",
                message = reasons
            )
            return
        }
        performCloseSessions(setOf(sessionId))
    }

    fun requestCloseBulkSessions(sessionIds: List<String>, force: Boolean = false) {
        val targetSet = sessionIds.toSet()
        val matching = _openSessions.value.filter { it.sessionId in targetSet }
        if (matching.isEmpty()) return
        if (force) {
            performCloseSessions(matching.map { it.sessionId }.toSet())
            return
        }
        val unprotected = matching.filter { !it.isLocked && !it.hasPendingEdits }
        val protectedTabs = matching.filter { it.isLocked || it.hasPendingEdits }
        if (unprotected.isNotEmpty()) {
            performCloseSessions(unprotected.map { it.sessionId }.toSet())
        }
        if (protectedTabs.isNotEmpty()) {
            _pendingTabCloseConfirmation.value = PendingTabCloseRequest(
                targetSessionIds = protectedTabs.map { it.sessionId },
                title = "Close Protected Tabs?",
                message = "${protectedTabs.size} selected tab(s) are locked or have unsaved edits. Close them anyway?"
            )
        }
    }

    fun confirmPendingTabClose() {
        val pending = _pendingTabCloseConfirmation.value ?: return
        _pendingTabCloseConfirmation.value = null
        performCloseSessions(pending.targetSessionIds.toSet())
    }

    fun dismissPendingTabClose() {
        _pendingTabCloseConfirmation.value = null
    }

    private fun performCloseSessions(targetIds: Set<String>) {
        if (targetIds.isEmpty()) return
        val current = _openSessions.value
        val closing = current.filter { it.sessionId in targetIds }
        if (closing.isEmpty()) return

        val remaining = normalizeSessionOrder(current.filterNot { it.sessionId in targetIds })
        val now = System.currentTimeMillis()
        val closedAdditions = closing.mapIndexed { idx, s ->
            s.copy(isPinned = false, lastActiveAt = now - idx)
        }
        _openSessions.value = remaining
        _closedSessions.value = (closedAdditions + _closedSessions.value)
            .distinctBy { it.sessionId }
            .take(20)

        if (_activeSessionId.value in targetIds) {
            val oldIdx = current.indexOfFirst { it.sessionId == _activeSessionId.value }.coerceAtLeast(0)
            val fallback = remaining.getOrNull(oldIdx.coerceAtMost((remaining.size - 1).coerceAtLeast(0)))
            setActiveSessionIdInternal(fallback?.sessionId)
        }
        if (_secondarySplitSessionId.value in targetIds) {
            exitSplitScreen()
        }

        scope.launch {
            dao.upsertDocumentSessions(
                closedAdditions.map { it.toEntity(isClosed = true) } +
                    remaining.map { it.toEntity(isClosed = false) }
            )
        }
        evictUnusedDocumentResources()
    }

    fun purgeSessionsForDeletedDocument(documentId: String) {
        val openTargets = _openSessions.value
            .filter { it.documentId == documentId }
            .map { it.sessionId }
            .toSet()
        if (openTargets.isNotEmpty()) {
            performCloseSessions(openTargets)
        }
        _closedSessions.value = _closedSessions.value.filterNot { it.documentId == documentId }
        scope.launch {
            dao.deleteSessionsForDocument(documentId)
        }
    }

    fun closeOtherSessions(keepSessionId: String) {
        val targets = _openSessions.value
            .filter { it.sessionId != keepSessionId && !it.isPinned && !it.isLocked && !it.hasPendingEdits }
            .map { it.sessionId }
            .toSet()
        performCloseSessions(targets)
    }

    fun closeSessionsToRight(anchorSessionId: String) {
        val ordered = _openSessions.value
        val anchorIdx = ordered.indexOfFirst { it.sessionId == anchorSessionId }
        if (anchorIdx < 0) return
        val targets = ordered.drop(anchorIdx + 1)
            .filter { !it.isPinned && !it.isLocked && !it.hasPendingEdits }
            .map { it.sessionId }
            .toSet()
        performCloseSessions(targets)
    }

    fun closeUnpinnedSessions() {
        val targets = _openSessions.value
            .filter { !it.isPinned && !it.isLocked && !it.hasPendingEdits }
            .map { it.sessionId }
            .toSet()
        performCloseSessions(targets)
    }

    fun closeAllSessions(includePinned: Boolean = false) {
        val unprotected = _openSessions.value.filter {
            (includePinned || !it.isPinned) && !it.isLocked && !it.hasPendingEdits
        }
        val protectedPending = _openSessions.value.filter {
            (includePinned || !it.isPinned) && (it.isLocked || it.hasPendingEdits)
        }
        performCloseSessions(unprotected.map { it.sessionId }.toSet())
        if (protectedPending.isNotEmpty()) {
            _pendingTabCloseConfirmation.value = PendingTabCloseRequest(
                targetSessionIds = protectedPending.map { it.sessionId },
                title = "Close Protected Tabs?",
                message = "${protectedPending.size} locked or edited tab(s) remain. Close them too?"
            )
        }
    }

    fun reopenLastClosedSession(): DocumentSessionModel? {
        val closed = _closedSessions.value
        val target = closed.firstOrNull() ?: return null
        val restored = target.copy(
            tabOrder = _openSessions.value.size,
            lastActiveAt = System.currentTimeMillis()
        )
        val nextOpen = normalizeSessionOrder(_openSessions.value + restored)
        _closedSessions.value = closed.drop(1)
        _openSessions.value = nextOpen
        setActiveSessionIdInternal(restored.sessionId)
        scope.launch {
            dao.upsertDocumentSession(restored.toEntity(isClosed = false))
        }
        onStatusMessage("Reopened tab")
        return restored
    }

    fun togglePinSession(sessionId: String) {
        val current = _openSessions.value
        val updated = current.map {
            if (it.sessionId == sessionId) it.copy(isPinned = !it.isPinned) else it
        }
        val normalized = normalizeSessionOrder(updated)
        _openSessions.value = normalized
        scope.launch { dao.upsertDocumentSessions(normalized.map { it.toEntity(isClosed = false) }) }
    }

    fun toggleLockSession(sessionId: String) {
        updateSessionById(sessionId) { it.copy(isLocked = !it.isLocked) }
    }

    fun setSessionHasPendingEdits(sessionId: String, hasPending: Boolean) {
        updateSessionById(sessionId) { it.copy(hasPendingEdits = hasPending) }
    }

    fun renameTabLabel(sessionId: String, newLabel: String) {
        val clean = newLabel.trim().take(60)
        updateSessionById(sessionId) { it.copy(tabLabel = clean) }
    }

    fun setTabColorTag(sessionId: String, colorHex: String) {
        updateSessionById(sessionId) { it.copy(colorTagHex = colorHex.trim()) }
    }

    fun moveSessionToGroup(sessionId: String, groupId: String?) {
        moveSessionsToGroup(listOf(sessionId), groupId)
    }

    fun moveSessionsToGroup(sessionIds: List<String>, groupId: String?) {
        val idSet = sessionIds.toSet()
        val updated = _openSessions.value.map {
            if (it.sessionId in idSet) it.copy(groupId = groupId) else it
        }
        _openSessions.value = updated
        scope.launch { dao.upsertDocumentSessions(updated.map { it.toEntity(isClosed = false) }) }
    }

    fun reorderTab(sessionId: String, toIndex: Int) {
        val current = _openSessions.value.toMutableList()
        val fromIdx = current.indexOfFirst { it.sessionId == sessionId }
        if (fromIdx < 0) return
        val item = current.removeAt(fromIdx)
        val safeIdx = toIndex.coerceIn(0, current.size)
        current.add(safeIdx, item)
        val reordered = current.mapIndexed { idx, s -> s.copy(tabOrder = idx) }
        _openSessions.value = reordered
        scope.launch { dao.upsertDocumentSessions(reordered.map { it.toEntity(isClosed = false) }) }
    }

    fun switchToAdjacentTab(delta: Int) {
        val list = _openSessions.value
        if (list.size <= 1) return
        val idx = list.indexOfFirst { it.sessionId == _activeSessionId.value }.coerceAtLeast(0)
        val nextIdx = (idx + delta).mod(list.size)
        activateSession(list[nextIdx].sessionId)
    }

    fun createTabGroup(name: String, colorHex: String = "#0F766E") {
        val clean = name.trim().ifBlank { "Study Group" }
        val now = System.currentTimeMillis()
        val grp = TabGroupModel(
            id = "grp_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            colorHex = colorHex,
            sortOrder = tabGroups.value.size,
            createdAt = now,
            updatedAt = now
        )
        scope.launch { dao.upsertTabGroup(grp.toEntity()) }
    }

    fun renameTabGroup(groupId: String, newName: String) {
        val clean = newName.trim().ifBlank { return }
        val existing = tabGroups.value.firstOrNull { it.id == groupId } ?: return
        scope.launch {
            dao.upsertTabGroup(existing.copy(name = clean, updatedAt = System.currentTimeMillis()).toEntity())
        }
    }

    fun toggleTabGroupCollapsed(groupId: String) {
        val existing = tabGroups.value.firstOrNull { it.id == groupId } ?: return
        scope.launch {
            dao.upsertTabGroup(
                existing.copy(isCollapsed = !existing.isCollapsed, updatedAt = System.currentTimeMillis()).toEntity()
            )
        }
    }

    fun deleteTabGroup(groupId: String) {
        _openSessions.value = _openSessions.value.map {
            if (it.groupId == groupId) it.copy(groupId = null) else it
        }
        scope.launch {
            dao.deleteTabGroupAndDetachSessions(groupId)
        }
        onStatusMessage("Deleted tab group (PDFs preserved)")
    }

    fun saveWorkspacePreset(name: String, description: String = "") {
        val cleanName = name.trim().ifBlank { "Workspace ${workspacePresets.value.size + 1}" }
        val now = System.currentTimeMillis()
        val preset = WorkspacePresetModel(
            id = "preset_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            description = description.trim(),
            tabs = _openSessions.value,
            activeSessionId = _activeSessionId.value,
            splitDirection = _splitDirection.value,
            splitRatio = _splitRatio.value,
            createdAt = now,
            updatedAt = now
        )
        scope.launch { dao.upsertWorkspacePreset(preset.toEntity()) }
        onStatusMessage("Saved workspace preset \"$cleanName\"")
    }

    fun openWorkspacePreset(presetId: String) {
        val preset = workspacePresets.value.firstOrNull { it.id == presetId } ?: return
        val docsById = documentsFlow.value.associateBy { it.id }
        val validTabs = preset.tabs.filter { it.documentId in docsById }
        val missingTabs = preset.tabs.filter { it.documentId !in docsById }

        if (validTabs.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val restoredTabs = normalizeSessionOrder(
                validTabs.mapIndexed { idx, t ->
                    val doc = docsById[t.documentId]
                    normalizeSessionForContinuity(t, doc?.pageCount ?: Int.MAX_VALUE)
                        .copy(tabOrder = idx, lastActiveAt = now)
                }
            )
            _openSessions.value = restoredTabs
            val targetActive = preset.activeSessionId?.takeIf { id -> restoredTabs.any { it.sessionId == id } }
                ?: restoredTabs.firstOrNull()?.sessionId
            setActiveSessionIdInternal(targetActive)
            if (preset.splitDirection != SplitDirection.NONE && restoredTabs.size >= 2) {
                val sec = restoredTabs.firstOrNull { it.sessionId != targetActive }?.sessionId
                setSplitScreen(preset.splitDirection, sec, preset.splitRatio)
            } else {
                exitSplitScreen()
            }
            scope.launch {
                dao.deleteAllOpenDocumentSessions()
                dao.upsertDocumentSessions(restoredTabs.map { it.toEntity(isClosed = false) })
            }
            evictUnusedDocumentResources()
        }

        if (missingTabs.isNotEmpty()) {
            _missingPresetRecovery.value = MissingPresetRecoveryState(
                presetId = preset.id,
                presetName = preset.name,
                missingEntries = missingTabs.map { t ->
                    MissingPresetDocEntry(
                        missingDocumentId = t.documentId,
                        missingTitle = t.tabLabel.ifBlank { t.documentId },
                        sessionTemplate = t
                    )
                }
            )
        } else {
            _missingPresetRecovery.value = null
            onStatusMessage("Opened workspace \"${preset.name}\"")
        }
    }

    fun relinkMissingPresetDocument(oldDocumentId: String, replacementDocument: StudyDocumentEntity) {
        val recovery = _missingPresetRecovery.value ?: return
        val entry = recovery.missingEntries.firstOrNull { it.missingDocumentId == oldDocumentId } ?: return
        val newSession = entry.sessionTemplate.copy(
            sessionId = "sess_${UUID.randomUUID().toString().take(12)}",
            documentId = replacementDocument.id,
            tabOrder = _openSessions.value.size,
            currentPage = entry.sessionTemplate.currentPage.coerceIn(
                0,
                (replacementDocument.pageCount - 1).coerceAtLeast(0)
            ),
            lastActiveAt = System.currentTimeMillis()
        )
        val nextOpen = normalizeSessionOrder(_openSessions.value + newSession)
        _openSessions.value = nextOpen
        setActiveSessionIdInternal(newSession.sessionId)
        scope.launch { dao.upsertDocumentSession(newSession.toEntity(isClosed = false)) }

        val remainingMissing = recovery.missingEntries.filterNot { it.missingDocumentId == oldDocumentId }
        _missingPresetRecovery.value = if (remainingMissing.isEmpty()) null else recovery.copy(
            missingEntries = remainingMissing
        )
    }

    fun dismissMissingPresetRecovery() {
        _missingPresetRecovery.value = null
    }

    fun deleteWorkspacePreset(presetId: String) {
        scope.launch { dao.deleteWorkspacePresetById(presetId) }
        onStatusMessage("Deleted workspace preset (PDFs preserved)")
    }

    fun setTabLayoutMode(mode: TabLayoutMode) {
        _tabLayoutMode.value = mode
        appPreferences.setPdfTabLayoutMode(mode)
    }

    fun setWorkspaceVisibility(visibility: WorkspaceVisibility) {
        _workspaceVisibility.value = visibility
        appPreferences.setPdfWorkspaceVisibility(visibility)
    }

    fun setRestoreWorkspaceOnStartup(enabled: Boolean) {
        _restoreWorkspaceOnStartup.value = enabled
        appPreferences.setPdfRestoreWorkspaceOnStartup(enabled)
    }

    fun setTabBarHidden(hidden: Boolean) {
        _tabBarHidden.value = hidden
        appPreferences.setPdfTabBarHidden(hidden)
    }

    fun toggleTabBarHidden() {
        setTabBarHidden(!_tabBarHidden.value)
    }

    private var lastNonHiddenInteractionMode: com.example.model.PdfAnnotationInteractionMode =
        if (_interactionMode.value == com.example.model.PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS) {
            com.example.model.PdfAnnotationInteractionMode.READING_ANNOTATION
        } else {
            _interactionMode.value
        }

    fun setInteractionMode(mode: com.example.model.PdfAnnotationInteractionMode) {
        if (mode != com.example.model.PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS) {
            lastNonHiddenInteractionMode = mode
        }
        _interactionMode.value = mode
        appPreferences.setPdfInteractionMode(mode)
    }

    fun cycleInteractionMode() {
        setInteractionMode(_interactionMode.value.next())
    }

    fun cycleReadingModeStage() {
        val nextStep = com.example.model.nextReaderModeCycleStep(
            tabBarHidden = _tabBarHidden.value,
            interactionMode = _interactionMode.value
        )
        setTabBarHidden(nextStep.tabBarHidden)
        setInteractionMode(nextStep.interactionMode)
    }

    fun toggleHideDrawnAnnotations() {
        val nextMode = com.example.model.toggleHideDrawnAnnotations(
            currentMode = _interactionMode.value,
            restoreMode = lastNonHiddenInteractionMode
        )
        setInteractionMode(nextMode)
    }

    fun updateQuickActionConfig(config: BottomQuickActionConfig) {
        _quickActionConfig.value = config
        appPreferences.savePdfQuickActionConfig(config)
    }

    fun resetToolbarCustomisation() {
        updateQuickActionConfig(BottomQuickActionConfig())
    }

    fun setSplitScreen(
        direction: SplitDirection,
        secondarySessionId: String? = null,
        ratio: Float = _splitRatio.value
    ) {
        if (direction == SplitDirection.NONE) {
            exitSplitScreen()
            return
        }
        val clampedRatio = ratio.coerceIn(0.25f, 0.75f)
        _splitDirection.value = direction
        _splitRatio.value = clampedRatio
        val resolvedSecondary = secondarySessionId
            ?: _secondarySplitSessionId.value
            ?: _openSessions.value.firstOrNull { it.sessionId != _activeSessionId.value }?.sessionId
        _secondarySplitSessionId.value = resolvedSecondary
        appPreferences.setPdfSplitDirection(direction)
        appPreferences.setPdfSplitRatio(clampedRatio)
        appPreferences.setPdfSecondarySplitSessionId(resolvedSecondary)
        evictUnusedDocumentResources()
    }

    fun swapSplitPanes() {
        val primary = _activeSessionId.value ?: return
        val secondary = _secondarySplitSessionId.value ?: return
        setActiveSessionIdInternal(secondary)
        _secondarySplitSessionId.value = primary
        appPreferences.setPdfSecondarySplitSessionId(primary)
    }

    fun exitSplitScreen() {
        _splitDirection.value = SplitDirection.NONE
        _secondarySplitSessionId.value = null
        appPreferences.setPdfSplitDirection(SplitDirection.NONE)
        appPreferences.setPdfSecondarySplitSessionId(null)
        evictUnusedDocumentResources()
    }
}
