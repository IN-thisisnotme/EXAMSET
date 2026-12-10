package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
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
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.PdfResponsiveWorkspaceMetrics
import com.example.model.TabGroupModel
import com.example.ui.theme.ExamTheme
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
): String = session.tabLabel.ifBlank { doc?.title ?: "Document" }

/**
 * Chunk 4B Flexcil-inspired compact icon-only Top Utility Toolbar (~44dp visual height, 48dp hit targets).
 * Left: Back to Library, Page Overview Grid, Quick Annotation.
 * Right: Search, Split View, More Overflow, Reader Settings.
 * Zero title, zero hamburger icon, zero text navigation labels.
 */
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
    onToggleNavDrawer: () -> Unit,
    onOpenDirectJump: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleBookmarkDialog: () -> Unit,
    onOpenTabManager: () -> Unit,
    onAddFromLibrary: () -> Unit,
    onImportFromDevice: () -> Unit,
    onOpenRecentHistory: () -> Unit,
    onDuplicateCurrentView: () -> Unit,
    onToggleViewPanel: () -> Unit,
    onEnterPresentationMode: () -> Unit,
    onToggleSplitScreen: () -> Unit,
    onOpenGroupsAndPresets: () -> Unit,
    onShowDocumentInfo: () -> Unit,
    onExportAnnotatedPdf: () -> Unit,
    onShareAnnotatedPdf: () -> Unit,
    onOpenSettings: () -> Unit,
    onReopenLastClosedTab: () -> Unit,
    workspaceVisibility: com.example.model.WorkspaceVisibility = com.example.model.WorkspaceVisibility.STANDARD,
    onSetWorkspaceVisibility: (com.example.model.WorkspaceVisibility) -> Unit = {},
    isAnnotationActive: Boolean = false,
    onOpenPageOverview: () -> Unit = onToggleNavDrawer,
    onToggleQuickAnnotation: () -> Unit = {}
) {
    val charcoal = LocalPdfReaderTokens.current
    var showOverflowMenu by remember { mutableStateOf(false) }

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
                    .height(44.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onBackToLibrary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_reader_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to document library",
                            tint = charcoal.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenPageOverview,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_reader_drawer_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Page overview grid, outline, and bookmarks",
                            tint = charcoal.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleQuickAnnotation,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_top_quick_annotate_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = if (isAnnotationActive) {
                                "Hide floating annotation toolbar"
                            } else {
                                "Show floating annotation toolbar"
                            },
                            tint = if (isAnnotationActive) charcoal.accentAmber else charcoal.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_in_doc_search_toggle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search inside document",
                            tint = if (showSearchPanel) charcoal.accentAmber else charcoal.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleSplitScreen,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_top_split_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Splitscreen,
                            contentDescription = if (isSplitActive) {
                                "Exit split screen comparison"
                            } else {
                                "Split screen comparison"
                            },
                            tint = if (isSplitActive) charcoal.accentAmber else charcoal.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_three_dot_overflow_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.pdf_more_options),
                                tint = if (showViewPanel) charcoal.accentAmber else charcoal.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                                text = { Text(if (showViewPanel) "Hide View & Appearance" else "View Modes & Appearance") },
                                onClick = {
                                    showOverflowMenu = false
                                    onToggleViewPanel()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = null
                                    )
                                },
                                text = { Text(if (isCurrentBookmarked) "Manage Page Bookmark" else "Bookmark Page ${currentPage + 1}") },
                                onClick = {
                                    showOverflowMenu = false
                                    onToggleBookmarkDialog()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Tab, contentDescription = null) },
                                text = { Text("Tab Manager (${openSessions.size.coerceAtLeast(1)} open)") },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenTabManager()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                                text = { Text("Open from Library") },
                                onClick = {
                                    showOverflowMenu = false
                                    onAddFromLibrary()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                                text = { Text("Import from Device") },
                                onClick = {
                                    showOverflowMenu = false
                                    onImportFromDevice()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                text = { Text(stringResource(R.string.pdf_duplicate_view)) },
                                onClick = {
                                    showOverflowMenu = false
                                    onDuplicateCurrentView()
                                }
                            )
                            if (closedSessionsCount > 0) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                                    text = { Text("Reopen Last Closed ($closedSessionsCount)") },
                                    onClick = {
                                        showOverflowMenu = false
                                        onReopenLastClosedTab()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                                text = { Text("Recent History") },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenRecentHistory()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Fullscreen, contentDescription = null) },
                                text = { Text("Presentation Mode") },
                                onClick = {
                                    showOverflowMenu = false
                                    onEnterPresentationMode()
                                }
                            )
                            com.example.model.WorkspaceVisibility.entries.forEach { vis ->
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                                    text = {
                                        Text(
                                            text = if (workspaceVisibility == vis) "✓ Mode: ${vis.label}" else "Mode: ${vis.label}"
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onSetWorkspaceVisibility(vis)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Workspaces, contentDescription = null) },
                                text = { Text("Tab Groups & Presets") },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenGroupsAndPresets()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                text = { Text(stringResource(R.string.pdf_tab_doc_info)) },
                                onClick = {
                                    showOverflowMenu = false
                                    onShowDocumentInfo()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                text = { Text(stringResource(R.string.pdf_studio_export_pdf)) },
                                enabled = !isExporting,
                                onClick = {
                                    showOverflowMenu = false
                                    onExportAnnotatedPdf()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                text = { Text(stringResource(R.string.pdf_studio_share_pdf)) },
                                enabled = !isExporting,
                                onClick = {
                                    showOverflowMenu = false
                                    onShareAnnotatedPdf()
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_top_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Reader settings",
                            tint = charcoal.textPrimary,
                            modifier = Modifier.size(20.dp)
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
    onDuplicateCurrentView: () -> Unit = {}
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
                    .height(48.dp),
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
                                            min = metrics.effectiveMinReadableTabWidthDp.coerceAtMost(132f).dp,
                                            max = 180.dp
                                        )
                                        .height(48.dp)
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
                                            .padding(start = 10.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (tagColor != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(tagColor)
                                            )
                                        }
                                        if (session.isPinned) {
                                            Icon(
                                                imageVector = Icons.Default.PushPin,
                                                contentDescription = "Pinned tab",
                                                tint = charcoal.accentAmber,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        if (session.isLocked) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Locked tab",
                                                tint = charcoal.accentWarmYellow,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isActive) charcoal.textPrimary else charcoal.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (session.hasPendingEdits) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(charcoal.accentWarmYellow)
                                            )
                                        }
                                        Text(
                                            text = "${session.currentPage + 1}",
                                            fontSize = 10.sp,
                                            color = charcoal.textSecondary,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            maxLines = 1
                                        )
                                        if (isActive) {
                                            IconButton(
                                                onClick = { contextMenuSessionId = session.sessionId },
                                                modifier = Modifier.size(width = 28.dp, height = 48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MoreVert,
                                                    contentDescription = "Tab options for $label",
                                                    tint = charcoal.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onCloseTab(session.sessionId) },
                                            modifier = Modifier
                                                .size(width = 32.dp, height = 48.dp)
                                                .testTag("pdf_tab_close_${session.sessionId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Close tab $label",
                                                tint = if (isActive) charcoal.textPrimary else charcoal.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(2.5.dp)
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
                                    modifier = Modifier.height(18.dp)
                                )
                            }
                        }
                    }
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = charcoal.border,
                    modifier = Modifier.height(18.dp)
                )

                Box {
                    IconButton(
                        onClick = { showAddTabMenu = true },
                        modifier = Modifier
                            .size(width = 42.dp, height = 42.dp)
                            .testTag("pdf_tab_strip_add_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.pdf_add_tab),
                            tint = charcoal.accentAmber,
                            modifier = Modifier.size(18.dp)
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
                        .size(width = 42.dp, height = 42.dp)
                        .testTag("pdf_tab_manager_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tab,
                        contentDescription = "${stringResource(R.string.pdf_tab_manager_title)} (${sessions.size.coerceAtLeast(1)} open)",
                        tint = charcoal.textSecondary,
                        modifier = Modifier.size(18.dp)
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
