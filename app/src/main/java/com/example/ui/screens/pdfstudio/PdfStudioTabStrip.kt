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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Menu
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
 * Compact icon-first Top Command Bar with strict separation between:
 * - Hamburger Drawer (Pages, Outline, Saved Bookmarks, History, Notes)
 * - Add Tab sources (+ button)
 * - Tab Manager / Active Tab Switcher
 * - Three-Dot Overflow Menu (Layout, Split-Screen, Groups/Presets, Info, Appearance, Export, Settings)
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
    onSetWorkspaceVisibility: (com.example.model.WorkspaceVisibility) -> Unit = {}
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var showAddTabMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    Surface(
        color = colors.surface,
        border = BorderStroke(0.75.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_top_command_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 2.dp),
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
                    tint = colors.inkBold
                )
            }

            IconButton(
                onClick = onToggleNavDrawer,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pdf_reader_drawer_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open navigation drawer: Pages, Outline, Saved, History",
                    tint = colors.inkBold
                )
            }

            // Compact active tab switcher chip (shown on narrow phones or when persistent tab strip is hidden)
            if (metrics.showCompactActiveTabChip || !metrics.showPersistentTabStrip) {
                val activeTitle = activeSession?.let { resolveTabDisplayTitle(it, document) } ?: document.title
                val tagColor = activeSession?.colorTagHex?.takeIf { it.isNotBlank() }
                    ?.let { parsePdfStudioHexColor(it, colors.teal) }
                Surface(
                    onClick = onOpenTabManager,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, tagColor ?: colors.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 110.dp, max = 185.dp)
                        .testTag("pdf_compact_active_tab_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (tagColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(tagColor)
                            )
                        }
                        if (activeSession?.isPinned == true) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned",
                                tint = colors.tealDark,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = activeTitle,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Switch open tab",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Direct Page Jump Pill
            Surface(
                onClick = onOpenDirectJump,
                shape = RoundedCornerShape(tokens.pillRadius),
                color = colors.tealLight,
                border = BorderStroke(1.dp, colors.teal),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_page_badge_btn")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "${currentPage + 1}/${document.pageCount}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.tealDark
                    )
                }
            }

            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pdf_in_doc_search_toggle_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search inside document",
                    tint = if (showSearchPanel) colors.teal else colors.inkBold
                )
            }

            IconButton(
                onClick = onToggleBookmarkDialog,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pdf_bookmark_page_btn")
            ) {
                Icon(
                    imageVector = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = if (isCurrentBookmarked) "Manage page bookmark" else "Bookmark current page",
                    tint = if (isCurrentBookmarked) colors.amber else colors.inkBold
                )
            }

            // Tab Manager Count Button
            Surface(
                onClick = onOpenTabManager,
                shape = RoundedCornerShape(tokens.controlRadius),
                color = colors.surfaceVariant,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_tab_manager_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tab,
                        contentDescription = stringResource(R.string.pdf_tab_manager_title),
                        tint = colors.inkBold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = openSessions.size.coerceAtLeast(1).toString(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.tealDark
                    )
                }
            }

            // Add Tab + Source Picker
            Box {
                IconButton(
                    onClick = { showAddTabMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_add_tab_menu_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.pdf_add_tab),
                        tint = colors.tealDark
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
                                onReopenLastClosedTab()
                            }
                        )
                    }
                }
            }

            // Three-Dot Overflow Menu (Workspace, Split, Groups/Presets, View, Info, Export, Settings)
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
                        tint = colors.inkBold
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
                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                        text = { Text(stringResource(R.string.pdf_duplicate_view)) },
                        onClick = {
                            showOverflowMenu = false
                            onDuplicateCurrentView()
                        }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.Splitscreen, contentDescription = null) },
                        text = { Text(if (isSplitActive) "Exit Split Screen" else "Split Screen Comparison") },
                        onClick = {
                            showOverflowMenu = false
                            onToggleSplitScreen()
                        }
                    )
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
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        text = { Text("PDF Studio Settings") },
                        onClick = {
                            showOverflowMenu = false
                            onOpenSettings()
                        }
                    )
                }
            }
        }
    }
}

/**
 * Compact horizontal document tab strip directly below the Top Command Bar.
 * Enforces readable minimum width so tabs never collapse into unreadable slivers across 15+ docs.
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
    onShowDocumentInfo: (StudyDocumentEntity) -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val listState = rememberLazyListState()
    val groupsById = remember(tabGroups) { tabGroups.associateBy { it.id } }

    LaunchedEffect(activeSessionId, sessions.size) {
        val idx = sessions.indexOfFirst { it.sessionId == activeSessionId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    var contextMenuSessionId by remember { mutableStateOf<String?>(null) }

    Surface(
        color = colors.surfaceVariant,
        border = BorderStroke(0.75.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_document_tab_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                state = listState,
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 6.dp)
            ) {
                items(sessions, key = { it.sessionId }) { session ->
                    val doc = documentsById[session.documentId]
                    val isActive = session.sessionId == activeSessionId
                    val label = resolveTabDisplayTitle(session, doc)
                    val tagColor = session.colorTagHex.takeIf { it.isNotBlank() }
                        ?.let { parsePdfStudioHexColor(it, colors.teal) }
                    val group = session.groupId?.let { groupsById[it] }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (isActive) colors.surface else colors.surfaceVariant,
                            border = BorderStroke(
                                width = if (isActive) 1.5.dp else 0.9.dp,
                                color = when {
                                    isActive && tagColor != null -> tagColor
                                    isActive -> colors.teal
                                    tagColor != null -> tagColor.copy(alpha = 0.6f)
                                    else -> colors.border
                                }
                            ),
                            modifier = Modifier
                                .widthIn(
                                    min = metrics.effectiveMinReadableTabWidthDp.dp,
                                    max = 228.dp
                                )
                                .heightIn(min = 48.dp)
                                .combinedClickable(
                                    onClick = { onActivateTab(session.sessionId) },
                                    onLongClick = { contextMenuSessionId = session.sessionId }
                                )
                                .testTag("pdf_tab_chip_${session.sessionId}")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (tagColor != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.5.dp)
                                            .background(tagColor)
                                    )
                                }
                                Row(
                                    modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (session.isPinned) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = "Pinned",
                                            tint = colors.tealDark,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    if (session.isLocked) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Locked",
                                            tint = colors.amber,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = if (isActive) colors.tealDark else colors.inkBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (session.hasPendingEdits) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.amber)
                                                )
                                            }
                                        }
                                        val sub = buildString {
                                            append("p.${session.currentPage + 1}")
                                            if (group != null) {
                                                append(" • ${group.name}")
                                            }
                                        }
                                        Text(
                                            text = sub,
                                            fontSize = 9.5.sp,
                                            color = colors.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = { contextMenuSessionId = session.sessionId },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Tab options for $label",
                                            tint = colors.inkMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onCloseTab(session.sessionId) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("pdf_tab_close_${session.sessionId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close tab $label",
                                            tint = colors.inkMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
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
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = onAddFromLibrary,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pdf_tab_strip_add_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add new document tab",
                    tint = colors.tealDark
                )
            }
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
