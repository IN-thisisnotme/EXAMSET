package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.PdfResponsiveWorkspaceMetrics
import com.example.model.TabGroupModel
import com.example.model.stripDocumentExtension
import com.example.ui.theme.LocalPdfReaderTokens

internal val PDF_TAB_COLOR_PRESETS = listOf(
    "" to "Default",
    "#0F766E" to "Teal",
    "#2563EB" to "Blue",
    "#7C3AED" to "Violet",
    "#D97706" to "Amber",
    "#DC2626" to "Crimson",
    "#059669" to "Emerald"
)

internal fun resolveTabDisplayTitle(
    session: DocumentSessionModel,
    doc: StudyDocumentEntity?
): String = stripDocumentExtension(session.tabLabel.ifBlank { doc?.title ?: "Document" })

/**
 * Chunk 4B-2b Flexcil-style slim `42dp` Top Utility Toolbar with strictly 4 icon-only controls
 * and zero visible text:
 * - Left (2): Back (`<-`), Mode (`Book-eye` tap cycles Standard -> Full-Screen -> Clean View; long-press toggles Hide Drawn Notes)
 * - Right (2): Mic (with crimson recording dot when active), Collapse Chrome (`v`)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PdfStudioTopCommandBar(
    document: StudyDocumentEntity,
    activeSession: DocumentSessionModel?,
    openSessions: List<DocumentSessionModel>,
    closedSessionsCount: Int,
    currentPage: Int,
    isCurrentBookmarked: Boolean,
    showViewPanel: Boolean,
    showSearchPanel: Boolean,
    isExporting: Boolean,
    isSplitActive: Boolean,
    metrics: PdfResponsiveWorkspaceMetrics,
    onBackToLibrary: () -> Unit,
    onToggleNavDrawer: () -> Unit = {},
    onOpenDirectJump: () -> Unit = {},
    onToggleSearch: () -> Unit = {},
    onToggleBookmarkDialog: () -> Unit = {},
    onOpenTabManager: () -> Unit = {},
    onAddFromLibrary: () -> Unit = {},
    onImportFromDevice: () -> Unit = {},
    onOpenRecentHistory: () -> Unit = {},
    onDuplicateCurrentView: () -> Unit = {},
    onToggleViewPanel: () -> Unit = {},
    onEnterPresentationMode: () -> Unit = {},
    onToggleSplitScreen: () -> Unit = {},
    onOpenGroupsAndPresets: () -> Unit = {},
    onShowDocumentInfo: () -> Unit = {},
    onExportAnnotatedPdf: () -> Unit = {},
    onShareAnnotatedPdf: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onReopenLastClosedTab: () -> Unit = {},
    workspaceVisibility: com.example.model.WorkspaceVisibility = com.example.model.WorkspaceVisibility.STANDARD,
    onSetWorkspaceVisibility: (com.example.model.WorkspaceVisibility) -> Unit = {},
    isAnnotationActive: Boolean = false,
    onOpenPageOverview: () -> Unit = onToggleNavDrawer,
    onToggleQuickAnnotation: () -> Unit = {},
    interactionMode: PdfAnnotationInteractionMode = PdfAnnotationInteractionMode.READING_ANNOTATION,
    onSetInteractionMode: (PdfAnnotationInteractionMode) -> Unit = {},
    tabBarHidden: Boolean = false,
    onToggleTabBarHidden: () -> Unit = {},
    onOpenTabSwitcher: () -> Unit = onOpenTabManager,
    onOpenAudioRecorder: () -> Unit = {},
    isRecordingAudio: Boolean = false,
    recordingElapsedSec: Int = 0,
    onToggleChromeCollapsed: () -> Unit = {},
    onCycleReadingMode: (() -> Unit)? = null,
    onToggleHideDrawnAnnotations: (() -> Unit)? = null
) {
    val charcoal = LocalPdfReaderTokens.current
    val modeHighlighted = interactionMode != PdfAnnotationInteractionMode.READING_ANNOTATION || tabBarHidden
    val handleCycleMode: () -> Unit = {
        if (onCycleReadingMode != null) {
            onCycleReadingMode()
        } else {
            val next = com.example.model.nextReaderModeCycleStep(tabBarHidden, interactionMode)
            onSetInteractionMode(next.interactionMode)
            if (next.tabBarHidden != tabBarHidden) {
                onToggleTabBarHidden()
            }
        }
    }
    val handleToggleHideNotes: () -> Unit = {
        if (onToggleHideDrawnAnnotations != null) {
            onToggleHideDrawnAnnotations()
        } else {
            onSetInteractionMode(
                com.example.model.toggleHideDrawnAnnotations(
                    currentMode = interactionMode,
                    restoreMode = PdfAnnotationInteractionMode.READING_ANNOTATION
                )
            )
        }
    }

    Surface(
        color = charcoal.surfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_top_command_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left pair: <- Back, Book-eye Mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onBackToLibrary,
                        modifier = Modifier
                            .size(width = 48.dp, height = 42.dp)
                            .testTag("pdf_reader_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to document library",
                            tint = charcoal.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 48.dp, height = 42.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = handleCycleMode,
                                onLongClick = handleToggleHideNotes
                            )
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = "Cycle reading mode (current: ${interactionMode.label}); long press to toggle hide drawn notes"
                            }
                            .testTag("pdf_reading_mode_btn")
                    ) {
                        Icon(
                            imageVector = when (interactionMode) {
                                PdfAnnotationInteractionMode.READING_ANNOTATION -> Icons.Default.MenuBook
                                PdfAnnotationInteractionMode.READING_ONLY_LOCKED -> Icons.Default.Lock
                                PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS -> Icons.Default.VisibilityOff
                            },
                            contentDescription = null,
                            tint = if (modeHighlighted) charcoal.accentAmber else charcoal.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Right pair: Mic (crimson dot when recording), Collapse Chrome (v)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onOpenAudioRecorder,
                        modifier = Modifier
                            .size(width = 48.dp, height = 42.dp)
                            .testTag("pdf_audio_entry_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = if (isRecordingAudio) {
                                    "Recording voice note"
                                } else {
                                    "Voice notes recorder"
                                },
                                tint = if (isRecordingAudio) charcoal.danger else charcoal.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            if (isRecordingAudio) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(charcoal.danger)
                                        .testTag("pdf_audio_recording_dot")
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleChromeCollapsed,
                        modifier = Modifier
                            .size(width = 48.dp, height = 42.dp)
                            .testTag("pdf_collapse_chrome_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Collapse reading toolbars",
                            tint = charcoal.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.75.dp, color = charcoal.border)
        }
    }
}

/**
 * Compact Flexcil-style horizontal document tab strip with minimal vertical dividers,
 * amber active bottom bar, pin/lock/pending indicators, + Add Tab menu, and Tab Manager trigger.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PdfStudioDocumentTabStrip(
    sessions: List<DocumentSessionModel>,
    documentsById: Map<String, StudyDocumentEntity>,
    tabGroups: List<TabGroupModel>,
    activeSessionId: String?,
    closedSessionsCount: Int,
    metrics: PdfResponsiveWorkspaceMetrics,
    onActivateTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddFromLibrary: () -> Unit,
    onDuplicateTab: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onCloseOthers: (String) -> Unit,
    onCloseToRight: (String) -> Unit,
    onCloseUnpinned: () -> Unit,
    onCloseAll: () -> Unit,
    onReopenLastClosed: () -> Unit,
    onRequestRenameLabel: (DocumentSessionModel) -> Unit,
    onRequestColorTag: (DocumentSessionModel) -> Unit,
    onRequestMoveToGroup: (DocumentSessionModel) -> Unit,
    onOpenInSplitScreen: (DocumentSessionModel) -> Unit,
    onShowDocumentInfo: (StudyDocumentEntity) -> Unit,
    onOpenTabManager: () -> Unit = {},
    onImportFromDevice: () -> Unit = {},
    onOpenRecentHistory: () -> Unit = {},
    onDuplicateCurrentView: () -> Unit = {},
    onHideTabBar: (() -> Unit)? = null
) {
    val charcoal = LocalPdfReaderTokens.current
    val listState = rememberLazyListState()

    LaunchedEffect(activeSessionId, sessions.size) {
        val idx = sessions.indexOfFirst { it.sessionId == activeSessionId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    var contextMenuSessionId by remember { mutableStateOf<String?>(null) }
    var showAddTabMenu by remember { mutableStateOf(false) }

    Surface(
        color = charcoal.background,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_document_tab_strip")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(sessions.size, key = { idx -> sessions[idx].sessionId }) { idx ->
                        val session = sessions[idx]
                        val doc = documentsById[session.documentId]
                        val isActive = session.sessionId == activeSessionId
                        val label = resolveTabDisplayTitle(session, doc)
                        val tagColor = session.colorTagHex.takeIf { it.isNotBlank() }
                            ?.let { parsePdfStudioHexColor(it, charcoal.accentAmber) }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                Box(
                                    modifier = Modifier
                                        .widthIn(
                                            min = metrics.effectiveMinReadableTabWidthDp.coerceAtMost(118f).dp,
                                            max = 172.dp
                                        )
                                        .height(34.dp)
                                        .background(if (isActive) charcoal.surfaceElevated else charcoal.background)
                                        .combinedClickable(
                                            onClick = { onActivateTab(session.sessionId) },
                                            onLongClick = { contextMenuSessionId = session.sessionId }
                                        )
                                        .testTag("pdf_tab_chip_${session.sessionId}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 8.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (tagColor != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(tagColor)
                                            )
                                        }
                                        if (session.isPinned) {
                                            Icon(
                                                imageVector = Icons.Default.PushPin,
                                                contentDescription = "Pinned tab",
                                                tint = charcoal.accentAmber,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                        if (session.isLocked) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Locked tab",
                                                tint = charcoal.accentWarmYellow,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isActive) charcoal.textPrimary else charcoal.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (session.hasPendingEdits) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(charcoal.accentWarmYellow)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onCloseTab(session.sessionId) },
                                            modifier = Modifier
                                                .size(width = 28.dp, height = 34.dp)
                                                .testTag("pdf_tab_close_${session.sessionId}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isActive) charcoal.surfaceSubtle else charcoal.surfaceElevated.copy(alpha = 0.65f)
                                                    )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Close tab $label",
                                                    tint = if (isActive) charcoal.textPrimary else charcoal.textSecondary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .background(
                                                if (isActive) {
                                                    tagColor ?: charcoal.accentAmber
                                                } else {
                                                    Color.Transparent
                                                }
                                            )
                                            .let { mod ->
                                                if (isActive) {
                                                    mod.testTag("pdf_tab_active_indicator_${session.sessionId}")
                                                } else {
                                                    mod
                                                }
                                            }
                                    )
                                }

                                PdfTabContextMenuDropdown(
                                    expanded = contextMenuSessionId == session.sessionId,
                                    session = session,
                                    hasClosedTabs = closedSessionsCount > 0,
                                    hasDocument = doc != null,
                                    onDismiss = { contextMenuSessionId = null },
                                    onActivate = { onActivateTab(session.sessionId) },
                                    onCloseCurrent = { onCloseTab(session.sessionId) },
                                    onCloseOthers = { onCloseOthers(session.sessionId) },
                                    onCloseToRight = { onCloseToRight(session.sessionId) },
                                    onCloseUnpinned = onCloseUnpinned,
                                    onCloseAll = onCloseAll,
                                    onReopenLastClosed = onReopenLastClosed,
                                    onTogglePin = { onTogglePin(session.sessionId) },
                                    onToggleLock = { onToggleLock(session.sessionId) },
                                    onRenameLabel = { onRequestRenameLabel(session) },
                                    onColorTag = { onRequestColorTag(session) },
                                    onDuplicateView = { onDuplicateTab(session.sessionId) },
                                    onMoveToGroup = { onRequestMoveToGroup(session) },
                                    onSplitScreen = { onOpenInSplitScreen(session) },
                                    onDocumentInfo = { doc?.let(onShowDocumentInfo) }
                                )
                            }

                            if (idx < sessions.lastIndex) {
                                VerticalDivider(
                                    thickness = 1.dp,
                                    color = charcoal.border,
                                    modifier = Modifier.height(16.dp)
                                )
                            }
                        }
                    }
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = charcoal.border,
                    modifier = Modifier.height(16.dp)
                )

                Box {
                    IconButton(
                        onClick = { showAddTabMenu = true },
                        modifier = Modifier
                            .size(width = 36.dp, height = 34.dp)
                            .testTag("pdf_tab_strip_add_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.pdf_add_tab),
                            tint = charcoal.accentAmber,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showAddTabMenu,
                        onDismissRequest = { showAddTabMenu = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            text = { Text("Open from Library") },
                            onClick = {
                                showAddTabMenu = false
                                onAddFromLibrary()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                            text = { Text("Import from Device") },
                            onClick = {
                                showAddTabMenu = false
                                onImportFromDevice()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                            text = { Text("Recent History") },
                            onClick = {
                                showAddTabMenu = false
                                onOpenRecentHistory()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            text = { Text(stringResource(R.string.pdf_duplicate_view)) },
                            onClick = {
                                showAddTabMenu = false
                                onDuplicateCurrentView()
                            }
                        )
                        if (closedSessionsCount > 0) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                                text = { Text("Reopen Last Closed ($closedSessionsCount)") },
                                onClick = {
                                    showAddTabMenu = false
                                    onReopenLastClosed()
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenTabManager,
                    modifier = Modifier
                        .size(width = 36.dp, height = 34.dp)
                        .testTag("pdf_tab_manager_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tab,
                        contentDescription = "${stringResource(R.string.pdf_tab_manager_title)} (${sessions.size.coerceAtLeast(1)} open)",
                        tint = charcoal.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.75.dp, color = charcoal.border)
        }
    }
}

/**
 * Shared 15-action context menu for Tab Strip and Tab Manager rows.
 */
@Composable
internal fun PdfTabContextMenuDropdown(
    expanded: Boolean,
    session: DocumentSessionModel,
    hasClosedTabs: Boolean,
    hasDocument: Boolean,
    onDismiss: () -> Unit,
    onActivate: () -> Unit,
    onCloseCurrent: () -> Unit,
    onCloseOthers: () -> Unit,
    onCloseToRight: () -> Unit,
    onCloseUnpinned: () -> Unit,
    onCloseAll: () -> Unit,
    onReopenLastClosed: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleLock: () -> Unit,
    onRenameLabel: () -> Unit,
    onColorTag: () -> Unit,
    onDuplicateView: () -> Unit,
    onMoveToGroup: () -> Unit,
    onSplitScreen: () -> Unit,
    onDocumentInfo: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Tab, contentDescription = null) },
            text = { Text("Activate Tab") },
            onClick = {
                onDismiss()
                onActivate()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_duplicate_view)) },
            onClick = {
                onDismiss()
                onDuplicateView()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Splitscreen, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_split_screen)) },
            onClick = {
                onDismiss()
                onSplitScreen()
            }
        )
        HorizontalDivider()
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
            text = { Text(if (session.isPinned) stringResource(R.string.pdf_tab_unpin) else stringResource(R.string.pdf_tab_pin)) },
            onClick = {
                onDismiss()
                onTogglePin()
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                Icon(
                    if (session.isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                    contentDescription = null
                )
            },
            text = { Text(if (session.isLocked) stringResource(R.string.pdf_tab_unlock) else stringResource(R.string.pdf_tab_lock)) },
            onClick = {
                onDismiss()
                onToggleLock()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_rename)) },
            onClick = {
                onDismiss()
                onRenameLabel()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_color_tag)) },
            onClick = {
                onDismiss()
                onColorTag()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Layers, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_move_group)) },
            onClick = {
                onDismiss()
                onMoveToGroup()
            }
        )
        if (hasDocument) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                text = { Text(stringResource(R.string.pdf_tab_doc_info)) },
                onClick = {
                    onDismiss()
                    onDocumentInfo()
                }
            )
        }
        HorizontalDivider()
        if (hasClosedTabs) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                text = { Text(stringResource(R.string.pdf_tab_reopen_closed)) },
                onClick = {
                    onDismiss()
                    onReopenLastClosed()
                }
            )
        }
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Default.Close, contentDescription = null) },
            text = { Text(stringResource(R.string.pdf_tab_close)) },
            onClick = {
                onDismiss()
                onCloseCurrent()
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.pdf_tab_close_others)) },
            onClick = {
                onDismiss()
                onCloseOthers()
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.pdf_tab_close_right)) },
            onClick = {
                onDismiss()
                onCloseToRight()
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.pdf_tab_close_unpinned)) },
            onClick = {
                onDismiss()
                onCloseUnpinned()
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.pdf_tab_close_all)) },
            onClick = {
                onDismiss()
                onCloseAll()
            }
        )
    }
}
