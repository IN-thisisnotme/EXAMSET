package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentSessionModel
import com.example.model.StudyDocumentGeometry
import com.example.model.StudyDocumentJsonCodec
import com.example.model.TabGroupModel
import com.example.ui.coordinators.PendingTabCloseRequest
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun PdfStudioTabManagerDialog(
    openSessions: List<DocumentSessionModel>,
    closedSessions: List<DocumentSessionModel>,
    activeSessionId: String?,
    documentsById: Map<String, StudyDocumentEntity>,
    tabGroups: List<TabGroupModel>,
    isExpandedTablet: Boolean,
    onDismiss: () -> Unit,
    onActivateTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseOthers: (String) -> Unit,
    onCloseToRight: (String) -> Unit,
    onCloseUnpinned: () -> Unit,
    onCloseAll: () -> Unit,
    onReopenLastClosed: () -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onRequestRenameLabel: (DocumentSessionModel) -> Unit,
    onRequestColorTag: (DocumentSessionModel) -> Unit,
    onRequestMoveToGroup: (DocumentSessionModel) -> Unit,
    onOpenInSplitScreen: (DocumentSessionModel) -> Unit,
    onShowDocumentInfo: (StudyDocumentEntity) -> Unit,
    onBulkCloseTabs: (List<String>) -> Unit,
    onBulkMoveToGroup: (List<String>, String?) -> Unit,
    onCreateTabGroup: (String) -> Unit,
    onAddFromLibrary: () -> Unit,
    onOpenGroupsAndPresets: () -> Unit = {}
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var groupFilterId by rememberSaveable { mutableStateOf<String?>("ALL") }
    var useGrid by rememberSaveable(isExpandedTablet) { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkGroupDialog by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }
    var showNewGroupDialog by remember { mutableStateOf(false) }

    val groupsById = remember(tabGroups) { tabGroups.associateBy { it.id } }

    val filteredSessions = remember(openSessions, documentsById, groupsById, searchQuery, groupFilterId) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        openSessions.filter { sess ->
            val doc = documentsById[sess.documentId]
            val group = sess.groupId?.let { groupsById[it] }
            val matchesGroup = when (groupFilterId) {
                "ALL", null -> true
                "UNGROUPED" -> sess.groupId == null
                else -> sess.groupId == groupFilterId
            }
            val matchesQuery = q.isEmpty() ||
                sess.tabLabel.lowercase(Locale.ROOT).contains(q) ||
                (doc?.title?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                (doc?.linkedSubject?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                (group?.name?.lowercase(Locale.ROOT)?.contains(q) == true)
            matchesGroup && matchesQuery
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncPdfDialogSystemBars(enabled = true)
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = colors.background,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .testTag("pdf_tab_manager_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(R.string.pdf_tab_manager_title)} (${openSessions.size})",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Independent per-tab reading positions, zoom, & views",
                            fontSize = 11.5.sp,
                            color = colors.inkMuted
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                selectionMode = !selectionMode
                                if (!selectionMode) selectedIds = emptySet()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_tab_manager_bulk_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = "Toggle bulk selection mode",
                                tint = if (selectionMode) colors.teal else colors.inkBold
                            )
                        }
                        if (isExpandedTablet) {
                            IconButton(
                                onClick = { useGrid = !useGrid },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pdf_tab_manager_layout_toggle")
                            ) {
                                Icon(
                                    imageVector = if (useGrid) Icons.Default.ViewList else Icons.Default.GridView,
                                    contentDescription = if (useGrid) "Switch to list view" else "Switch to grid view",
                                    tint = colors.inkBold
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_tab_manager_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Tab Manager",
                                tint = colors.inkBold
                            )
                        }
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.pdf_tab_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Clear tab search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_tab_manager_search")
                )

                // Group filter strip + Add tab / New group quick actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val chips = buildList {
                        add("ALL" to "All (${openSessions.size})")
                        add("UNGROUPED" to "Ungrouped")
                        tabGroups.forEach { g -> add(g.id to g.name) }
                    }
                    chips.forEach { (id, label) ->
                        val active = groupFilterId == id
                        Surface(
                            onClick = { groupFilterId = id },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = if (active) colors.teal else colors.surfaceVariant,
                            border = BorderStroke(1.dp, if (active) colors.teal else colors.border),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) contrastOn(colors.teal) else colors.inkBold
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showNewGroupDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Group", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenGroupsAndPresets()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_tab_manager_presets_btn")
                    ) {
                        Text("Groups & Presets", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onAddFromLibrary()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Tab", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Reopen closed tabs quick bar
                if (closedSessions.isNotEmpty()) {
                    Surface(
                        color = colors.tealLight.copy(alpha = 0.45f),
                        border = BorderStroke(0.75.dp, colors.teal.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${closedSessions.size} recently closed tab(s)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tealDark
                            )
                            TextButton(
                                onClick = onReopenLastClosed,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reopen Last", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Bulk action toolbar
                if (selectionMode) {
                    Surface(
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.teal),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${selectedIds.size} selected",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.tealDark
                            )
                            TextButton(
                                onClick = { selectedIds = filteredSessions.map { it.sessionId }.toSet() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Select All", fontSize = 11.5.sp)
                            }
                            TextButton(
                                onClick = { selectedIds = emptySet() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Clear", fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                enabled = selectedIds.isNotEmpty(),
                                onClick = { showBulkGroupDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Move to Group", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                enabled = selectedIds.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.red),
                                onClick = {
                                    onBulkCloseTabs(selectedIds.toList())
                                    selectedIds = emptySet()
                                    selectionMode = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Close Selected", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Tab List (default on phones) or Optional Grid (tablets)
                if (filteredSessions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No open tabs match your filter.",
                            fontSize = 13.sp,
                            color = colors.inkMuted
                        )
                    }
                } else if (useGrid && isExpandedTablet) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 250.dp),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        gridItems(filteredSessions, key = { it.sessionId }) { session ->
                            PdfTabManagerItemCard(
                                session = session,
                                doc = documentsById[session.documentId],
                                group = session.groupId?.let { groupsById[it] },
                                isActive = session.sessionId == activeSessionId,
                                selectionMode = selectionMode,
                                isSelected = session.sessionId in selectedIds,
                                hasClosedTabs = closedSessions.isNotEmpty(),
                                onToggleSelect = {
                                    selectedIds = if (session.sessionId in selectedIds) {
                                        selectedIds - session.sessionId
                                    } else {
                                        selectedIds + session.sessionId
                                    }
                                },
                                onActivate = {
                                    onActivateTab(session.sessionId)
                                    onDismiss()
                                },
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
                                onDuplicateView = {
                                    onDuplicateTab(session.sessionId)
                                    onDismiss()
                                },
                                onMoveToGroup = { onRequestMoveToGroup(session) },
                                onSplitScreen = {
                                    onOpenInSplitScreen(session)
                                    onDismiss()
                                },
                                onDocumentInfo = { doc -> onShowDocumentInfo(doc) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(filteredSessions, key = { it.sessionId }) { session ->
                            PdfTabManagerItemCard(
                                session = session,
                                doc = documentsById[session.documentId],
                                group = session.groupId?.let { groupsById[it] },
                                isActive = session.sessionId == activeSessionId,
                                selectionMode = selectionMode,
                                isSelected = session.sessionId in selectedIds,
                                hasClosedTabs = closedSessions.isNotEmpty(),
                                onToggleSelect = {
                                    selectedIds = if (session.sessionId in selectedIds) {
                                        selectedIds - session.sessionId
                                    } else {
                                        selectedIds + session.sessionId
                                    }
                                },
                                onActivate = {
                                    onActivateTab(session.sessionId)
                                    onDismiss()
                                },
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
                                onDuplicateView = {
                                    onDuplicateTab(session.sessionId)
                                    onDismiss()
                                },
                                onMoveToGroup = { onRequestMoveToGroup(session) },
                                onSplitScreen = {
                                    onOpenInSplitScreen(session)
                                    onDismiss()
                                },
                                onDocumentInfo = { doc -> onShowDocumentInfo(doc) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBulkGroupDialog) {
        PdfStudioMoveToGroupDialog(
            tabGroups = tabGroups,
            currentGroupId = null,
            title = "Move ${selectedIds.size} Tab(s) to Group",
            onDismiss = { showBulkGroupDialog = false },
            onSelectGroup = { targetGroupId ->
                onBulkMoveToGroup(selectedIds.toList(), targetGroupId)
                showBulkGroupDialog = false
                selectionMode = false
                selectedIds = emptySet()
            },
            onCreateGroup = onCreateTabGroup
        )
    }

    if (showNewGroupDialog) {
        AlertDialog(
            onDismissRequest = { showNewGroupDialog = false },
            containerColor = colors.surface,
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = true)
                    Text("Create Tab Group", fontWeight = FontWeight.ExtraBold, color = colors.inkBold)
                }
            },
            text = {
                OutlinedTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it },
                    label = { Text("Group name (e.g. GS, Optional, CSAT)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newGroupName.trim().isNotEmpty(),
                    onClick = {
                        onCreateTabGroup(newGroupName.trim())
                        newGroupName = ""
                        showNewGroupDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Create", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showNewGroupDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }
}

@Composable
private fun PdfTabManagerItemCard(
    session: DocumentSessionModel,
    doc: StudyDocumentEntity?,
    group: TabGroupModel?,
    isActive: Boolean,
    selectionMode: Boolean,
    isSelected: Boolean,
    hasClosedTabs: Boolean,
    onToggleSelect: () -> Unit,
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
    onDocumentInfo: (StudyDocumentEntity) -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var showRowMenu by remember { mutableStateOf(false) }

    val tagColor = session.colorTagHex.takeIf { it.isNotBlank() }
        ?.let { parsePdfStudioHexColor(it, colors.teal) }
    val displayTitle = resolveTabDisplayTitle(session, doc)

    Surface(
        onClick = { if (selectionMode) onToggleSelect() else onActivate() },
        shape = RoundedCornerShape(tokens.cardRadius),
        color = if (isActive) colors.tealLight.copy(alpha = 0.25f) else colors.surface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = when {
                isActive -> colors.teal
                tagColor != null -> tagColor
                else -> colors.border
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_tab_manager_row_${session.sessionId}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() }
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = tagColor?.copy(alpha = 0.16f) ?: colors.surfaceVariant,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = tagColor ?: colors.tealDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (session.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = colors.tealDark,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (session.isLocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = colors.amber,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = displayTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        Surface(
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = colors.teal
                        ) {
                            Text(
                                text = "Active",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = contrastOn(colors.teal),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (session.tabLabel.isNotBlank() && doc != null && session.tabLabel != doc.title) {
                    Text(
                        text = doc.title,
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val metaText = buildString {
                    append("p.${session.currentPage + 1}/${doc?.pageCount ?: "?"}")
                    append(" • ${session.readingMode.name.replace('_', ' ')}")
                    if (doc?.linkedSubject?.isNotBlank() == true) {
                        append(" • ${doc.linkedSubject}")
                    }
                    if (group != null) {
                        append(" • Group: ${group.name}")
                    }
                }
                Text(
                    text = metaText,
                    fontSize = 10.5.sp,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(
                    onClick = { showRowMenu = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More actions for $displayTitle", tint = colors.inkMuted)
                }
                PdfTabContextMenuDropdown(
                    expanded = showRowMenu,
                    session = session,
                    hasClosedTabs = hasClosedTabs,
                    hasDocument = doc != null,
                    onDismiss = { showRowMenu = false },
                    onActivate = onActivate,
                    onCloseCurrent = onCloseCurrent,
                    onCloseOthers = onCloseOthers,
                    onCloseToRight = onCloseToRight,
                    onCloseUnpinned = onCloseUnpinned,
                    onCloseAll = onCloseAll,
                    onReopenLastClosed = onReopenLastClosed,
                    onTogglePin = onTogglePin,
                    onToggleLock = onToggleLock,
                    onRenameLabel = onRenameLabel,
                    onColorTag = onColorTag,
                    onDuplicateView = onDuplicateView,
                    onMoveToGroup = onMoveToGroup,
                    onSplitScreen = onSplitScreen,
                    onDocumentInfo = { doc?.let(onDocumentInfo) }
                )
            }

            IconButton(
                onClick = onCloseCurrent,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close $displayTitle", tint = colors.inkMuted)
            }
        }
    }
}

@Composable
internal fun PdfStudioRenameTabLabelDialog(
    initialLabel: String,
    sourcePdfTitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = ExamTheme.colors
    var draft by remember(initialLabel) { mutableStateOf(initialLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Column {
                SyncPdfDialogSystemBars(enabled = true)
                Text(
                    text = stringResource(R.string.pdf_tab_rename),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Only renames this tab label. Source file \"$sourcePdfTitle\" remains unchanged.",
                    fontSize = 11.5.sp,
                    color = colors.inkMuted
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(60) },
                    label = { Text("Custom tab label (blank resets to filename)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_rename_tab_label_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save Label", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = colors.inkMuted)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfStudioColorTagDialog(
    currentColorHex: String,
    onDismiss: () -> Unit,
    onSelectColor: (String) -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Column {
                SyncPdfDialogSystemBars(enabled = true)
                Text(
                    text = stringResource(R.string.pdf_tab_color_tag),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold
                )
            }
        },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PDF_TAB_COLOR_PRESETS.forEach { (hex, label) ->
                    val selected = currentColorHex.equals(hex, ignoreCase = true)
                    val swatchColor = if (hex.isBlank()) colors.border else parsePdfStudioHexColor(hex, colors.teal)
                    Surface(
                        onClick = { onSelectColor(hex) },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = if (selected) colors.tealLight else colors.surfaceVariant,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.teal else colors.border),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                            )
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun PdfStudioMoveToGroupDialog(
    tabGroups: List<TabGroupModel>,
    currentGroupId: String?,
    title: String = stringResource(R.string.pdf_tab_move_group),
    onDismiss: () -> Unit,
    onSelectGroup: (String?) -> Unit,
    onCreateGroup: (String) -> Unit
) {
    val colors = ExamTheme.colors
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Column {
                SyncPdfDialogSystemBars(enabled = true)
                Text(title, fontWeight = FontWeight.ExtraBold, color = colors.inkBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { onSelectGroup(null) },
                    color = if (currentGroupId == null) colors.tealLight else colors.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ungrouped", fontWeight = FontWeight.Bold, color = colors.inkBold)
                        if (currentGroupId == null) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = colors.tealDark)
                        }
                    }
                }
                tabGroups.forEach { grp ->
                    val selected = currentGroupId == grp.id
                    Surface(
                        onClick = { onSelectGroup(grp.id) },
                        color = if (selected) colors.tealLight else colors.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(grp.name, fontWeight = FontWeight.Bold, color = colors.inkBold)
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = colors.tealDark)
                            }
                        }
                    }
                }
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("New group name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = newName.trim().isNotEmpty(),
                        onClick = {
                            onCreateGroup(newName.trim())
                            newName = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close", color = colors.inkMuted)
            }
        }
    )
}

@Composable
internal fun PdfStudioDocumentInfoDialog(
    doc: StudyDocumentEntity,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val bookmarks = remember(doc.bookmarksJson) {
        StudyDocumentJsonCodec.parseNamedBookmarks(doc.bookmarksJson)
    }
    val df = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        modifier = Modifier.testTag("pdf_document_info_dialog"),
        title = {
            Column {
                SyncPdfDialogSystemBars(enabled = true)
                Text(
                    text = stringResource(R.string.pdf_tab_doc_info),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("Filename", doc.title)
                InfoRow("Type", doc.mimeType)
                InfoRow("Pages", "${doc.pageCount}")
                InfoRow("File Size", StudyDocumentGeometry.formatBytesHuman(doc.byteSize))
                InfoRow("Subject Tag", doc.linkedSubject.ifBlank { "None" })
                InfoRow("Saved Bookmarks", "${bookmarks.size}")
                InfoRow("Imported", df.format(Date(doc.createdAt)))
                InfoRow("SHA-256", "${doc.sha256Hash.take(16)}…")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
            }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = ExamTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = colors.inkMuted,
            modifier = Modifier.width(105.dp)
        )
        Text(
            text = value,
            fontSize = 11.5.sp,
            color = colors.inkBold,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun PdfStudioPendingCloseConfirmDialog(
    request: PendingTabCloseRequest,
    onConfirmClose: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        modifier = Modifier.testTag("pdf_pending_tab_close_dialog"),
        title = {
            Column {
                SyncPdfDialogSystemBars(enabled = true)
                Text(request.title, fontWeight = FontWeight.ExtraBold, color = colors.inkBold)
            }
        },
        text = { Text(request.message, fontSize = 12.5.sp, color = colors.inkMuted) },
        confirmButton = {
            Button(
                onClick = onConfirmClose,
                colors = ButtonDefaults.buttonColors(containerColor = colors.red),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close Anyway", fontWeight = FontWeight.Bold, color = contrastOn(colors.red))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Keep Open", color = colors.inkBold)
            }
        }
    )
}
