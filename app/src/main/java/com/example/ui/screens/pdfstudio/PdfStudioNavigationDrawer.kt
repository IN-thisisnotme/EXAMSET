package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ReadingHistoryEntity
import com.example.data.StudyDocumentEntity
import com.example.model.DocumentOutlineNode
import com.example.model.HierarchicalBookmarkModel
import com.example.model.PageBookmarkItem
import com.example.ui.coordinators.PageAnnotationSnapshot
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import java.text.DateFormat
import java.util.Date

private enum class PdfNavTab(val label: String) {
    PAGES("Pages"),
    OUTLINE("Outline"),
    BOOKMARKS("Saved"),
    HISTORY("History"),
    NOTES("Notes")
}

@Composable
internal fun PdfStudioNavDrawerContent(
    document: StudyDocumentEntity,
    currentPage: Int,
    embeddedOutlines: List<DocumentOutlineNode>,
    customOutlines: List<DocumentOutlineNode>,
    namedBookmarks: List<PageBookmarkItem>,
    hierarchicalBookmarks: List<HierarchicalBookmarkModel>,
    readingHistory: List<ReadingHistoryEntity>,
    annotationsByPage: Map<Int, PageAnnotationSnapshot>,
    loadThumbnail: suspend (StudyDocumentEntity, Int) -> Bitmap?,
    onJumpToPage: (Int) -> Unit,
    onAddCustomOutline: (title: String, pageNumber: Int, level: Int, parentId: String?) -> Unit,
    onRenameCustomOutline: (nodeId: String, newTitle: String) -> Unit,
    onDeleteCustomOutline: (nodeId: String) -> Unit,
    onRemoveBookmark: (Int) -> Unit,
    onCreateHierarchicalBookmark: (isFolder: Boolean, parentId: String?) -> Unit,
    onEditHierarchicalBookmark: (HierarchicalBookmarkModel) -> Unit,
    onDeleteHierarchicalBookmark: (bookmarkId: String, deleteChildren: Boolean) -> Unit,
    onExportBookmarksJson: () -> Unit,
    onExportBookmarksMarkdown: () -> Unit,
    onOpenBookmarkImport: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseDrawer: () -> Unit,
    requestedSectionKey: String? = null,
    onClearRequestedSection: () -> Unit = {},
    modifier: Modifier = Modifier,
    sessionKey: String = document.id
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var selectedTab by rememberSaveable(sessionKey) { mutableStateOf(PdfNavTab.PAGES) }
    var useThumbnailGrid by rememberSaveable(sessionKey) { mutableStateOf(true) }

    LaunchedEffect(requestedSectionKey, sessionKey) {
        if (!requestedSectionKey.isNullOrBlank()) {
            val target = PdfNavTab.entries.firstOrNull { it.name.equals(requestedSectionKey, ignoreCase = true) }
            if (target != null) {
                selectedTab = target
            }
            onClearRequestedSection()
        }
    }

    var newOutlineTitle by remember(sessionKey) { mutableStateOf("") }
    var renamingNode by remember(sessionKey) { mutableStateOf<DocumentOutlineNode?>(null) }
    var renameDraft by remember(sessionKey) { mutableStateOf("") }
    var addingSubchapterParent by remember(sessionKey) { mutableStateOf<DocumentOutlineNode?>(null) }
    var subchapterDraft by remember(sessionKey) { mutableStateOf("") }

    val bookmarkPages = remember(namedBookmarks, hierarchicalBookmarks) {
        (namedBookmarks.map { it.page } +
            hierarchicalBookmarks.filter { !it.isFolder }.map { it.pageNumber }).toSet()
    }

    val flattenedEmbedded = remember(embeddedOutlines) {
        fun flatten(nodes: List<DocumentOutlineNode>): List<DocumentOutlineNode> = buildList {
            nodes.forEach { n ->
                add(n)
                if (n.children.isNotEmpty()) addAll(flatten(n.children))
            }
        }
        flatten(embeddedOutlines)
    }

    val flattenedCustom = remember(customOutlines) {
        fun flatten(nodes: List<DocumentOutlineNode>, depth: Int): List<DocumentOutlineNode> = buildList {
            nodes.forEach { n ->
                add(n.copy(level = depth.coerceAtLeast(n.level)))
                if (n.children.isNotEmpty()) addAll(flatten(n.children, depth + 1))
            }
        }
        flatten(customOutlines, 0)
    }

    val annotatedPagesList = remember(annotationsByPage) {
        annotationsByPage.entries
            .mapNotNull { (p, snap) ->
                val count = snap.payload.highlights.size +
                    snap.payload.inkStrokes.size +
                    snap.payload.textNotes.size +
                    snap.payload.shapes.size +
                    snap.masks.size
                if (count > 0) p to snap else null
            }
            .sortedBy { it.first }
    }

    val docHistory = remember(readingHistory, document.id) {
        readingHistory.filter { it.documentId == document.id }
    }

    Surface(
        color = colors.surface,
        modifier = modifier
            .fillMaxHeight()
            .testTag("pdf_nav_drawer_sheet")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Drawer Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Document Navigator",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "${document.title} (${document.pageCount}p)",
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_drawer_search_shortcut_btn")
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Open document search", tint = colors.tealDark)
                }
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_drawer_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close navigation drawer", tint = colors.inkBold)
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = colors.surface,
                contentColor = colors.tealDark,
                edgePadding = 4.dp
            ) {
                PdfNavTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = {
                            Text(
                                text = tab.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selectedTab == tab) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_nav_tab_${tab.name}")
                    )
                }
            }

            HorizontalDivider(color = colors.borderLight)

            when (selectedTab) {
                PdfNavTab.PAGES -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${document.pageCount} pages",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkMuted
                        )
                        IconButton(
                            onClick = { useThumbnailGrid = !useThumbnailGrid },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_pages_view_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (useThumbnailGrid) Icons.Default.ViewList else Icons.Default.GridView,
                                contentDescription = if (useThumbnailGrid) "Switch to compact list" else "Switch to thumbnail grid",
                                tint = colors.inkBold
                            )
                        }
                    }

                    if (useThumbnailGrid) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 112.dp),
                            contentPadding = PaddingValues(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(document.pageCount, key = { it }) { pageIdx ->
                                PageThumbnailCard(
                                    document = document,
                                    pageIdx = pageIdx,
                                    isCurrent = pageIdx == currentPage,
                                    isBookmarked = bookmarkPages.contains(pageIdx),
                                    hasAnnotations = annotationsByPage[pageIdx]?.let {
                                        !it.payload.isEmpty || it.masks.isNotEmpty()
                                    } == true,
                                    loadThumbnail = loadThumbnail,
                                    onClick = {
                                        onJumpToPage(pageIdx)
                                        onCloseDrawer()
                                    }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(document.pageCount, key = { it }) { pageIdx ->
                                val isCurrent = pageIdx == currentPage
                                val isBm = bookmarkPages.contains(pageIdx)
                                val hasAnno = annotationsByPage[pageIdx]?.let {
                                    !it.payload.isEmpty || it.masks.isNotEmpty()
                                } == true
                                Surface(
                                    onClick = {
                                        onJumpToPage(pageIdx)
                                        onCloseDrawer()
                                    },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    color = if (isCurrent) colors.tealLight else colors.surfaceVariant,
                                    border = BorderStroke(1.dp, if (isCurrent) colors.teal else colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_nav_page_list_item_$pageIdx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Page ${pageIdx + 1}",
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = colors.inkBold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (hasAnno) {
                                                Text("• Notes", fontSize = 11.sp, color = colors.tealDark, fontWeight = FontWeight.Bold)
                                            }
                                            if (isBm) {
                                                Icon(
                                                    imageVector = Icons.Default.Bookmark,
                                                    contentDescription = "Bookmarked",
                                                    tint = colors.amber,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                PdfNavTab.OUTLINE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = newOutlineTitle,
                                onValueChange = { newOutlineTitle = it },
                                placeholder = { Text("Add chapter for p.${currentPage + 1}", fontSize = 11.5.sp) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pdf_custom_outline_input")
                            )
                            Button(
                                onClick = {
                                    if (newOutlineTitle.isNotBlank()) {
                                        onAddCustomOutline(newOutlineTitle.trim(), currentPage, 0, null)
                                        newOutlineTitle = ""
                                    }
                                },
                                enabled = newOutlineTitle.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_custom_outline_add_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add outline section", modifier = Modifier.size(18.dp))
                            }
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (flattenedEmbedded.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Embedded PDF Contents (${flattenedEmbedded.size})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkMuted
                                    )
                                }
                                items(flattenedEmbedded, key = { "emb_${it.id}" }) { node ->
                                    OutlineNodeRow(
                                        node = node,
                                        isCurrentPage = node.pageNumber == currentPage,
                                        onJump = {
                                            onJumpToPage(node.pageNumber)
                                            onCloseDrawer()
                                        },
                                        onAddChild = null,
                                        onRename = null,
                                        onDelete = null
                                    )
                                }
                            }

                            if (flattenedCustom.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Custom Study Outline (${flattenedCustom.size})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                items(flattenedCustom, key = { "cust_${it.id}" }) { node ->
                                    OutlineNodeRow(
                                        node = node,
                                        isCurrentPage = node.pageNumber == currentPage,
                                        onJump = {
                                            onJumpToPage(node.pageNumber)
                                            onCloseDrawer()
                                        },
                                        onAddChild = {
                                            addingSubchapterParent = node
                                            subchapterDraft = ""
                                        },
                                        onRename = {
                                            renamingNode = node
                                            renameDraft = node.title
                                        },
                                        onDelete = { onDeleteCustomOutline(node.id) }
                                    )
                                }
                            }

                            if (flattenedEmbedded.isEmpty() && flattenedCustom.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No embedded PDF contents found. Add custom chapters above to build your study outline.",
                                            fontSize = 11.5.sp,
                                            color = colors.inkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PdfNavTab.BOOKMARKS -> {
                    // [DEPRECATED 2026-12-08] Reason: Replaced flat namedBookmarks drawer tab with PdfStudioHierarchicalBookmarksPane supporting nested folders, colour tags, revision importance, and JSON/Markdown import/export. Restore if: reverting Stage 3 bookmarks.
                    PdfStudioHierarchicalBookmarksPane(
                        bookmarks = hierarchicalBookmarks,
                        currentPage = currentPage,
                        onJumpToPage = onJumpToPage,
                        onCreateBookmark = onCreateHierarchicalBookmark,
                        onEditBookmark = onEditHierarchicalBookmark,
                        onDeleteBookmark = onDeleteHierarchicalBookmark,
                        onExportJson = onExportBookmarksJson,
                        onExportMarkdown = onExportBookmarksMarkdown,
                        onOpenImportDialog = onOpenBookmarkImport,
                        onCloseDrawer = onCloseDrawer,
                        modifier = Modifier.weight(1f)
                    )
                }

                PdfNavTab.HISTORY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Recent Reading History (${docHistory.size})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkMuted
                            )
                            if (readingHistory.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearHistory,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_clear_reading_history_btn")
                                ) {
                                    Text("Clear All", color = colors.red, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                }
                            }
                        }

                        if (docHistory.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Your recent page jumps in this document will appear here.",
                                    fontSize = 11.5.sp,
                                    color = colors.inkMuted
                                )
                            }
                        } else {
                            val timeFmt = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(docHistory, key = { it.id }) { item ->
                                    Surface(
                                        onClick = {
                                            onJumpToPage(item.pageNumber)
                                            onCloseDrawer()
                                        },
                                        shape = RoundedCornerShape(tokens.controlRadius),
                                        color = colors.surfaceVariant,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.History, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "Page ${item.pageNumber + 1}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.inkBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = timeFmt.format(Date(item.visitedAt)),
                                                fontSize = 10.5.sp,
                                                color = colors.inkMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                PdfNavTab.NOTES -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenSearch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pdf_notes_panel_search_btn")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Search Notes & OCR Text", fontWeight = FontWeight.Bold)
                        }

                        if (annotatedPagesList.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No annotations or mask tapes saved on this document yet.",
                                    fontSize = 11.5.sp,
                                    color = colors.inkMuted
                                )
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(annotatedPagesList, key = { it.first }) { (pageIdx, snap) ->
                                    Surface(
                                        onClick = {
                                            onJumpToPage(pageIdx)
                                            onCloseDrawer()
                                        },
                                        shape = RoundedCornerShape(tokens.controlRadius),
                                        color = if (pageIdx == currentPage) colors.tealLight else colors.surfaceVariant,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "Page ${pageIdx + 1}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = colors.inkBold
                                            )
                                            val parts = buildList {
                                                if (snap.payload.highlights.isNotEmpty()) add("${snap.payload.highlights.size} highlight(s)")
                                                if (snap.payload.inkStrokes.isNotEmpty()) add("${snap.payload.inkStrokes.size} ink")
                                                if (snap.payload.textNotes.isNotEmpty()) add("${snap.payload.textNotes.size} note(s)")
                                                if (snap.payload.shapes.isNotEmpty()) add("${snap.payload.shapes.size} shape(s)")
                                                if (snap.masks.isNotEmpty()) add("${snap.masks.size} mask(s)")
                                            }
                                            Text(
                                                text = parts.joinToString(" • "),
                                                fontSize = 10.5.sp,
                                                color = colors.inkMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renamingNode?.let { node ->
        AlertDialog(
            onDismissRequest = { renamingNode = null },
            containerColor = colors.surface,
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = true)
                    Text("Rename Outline Section", fontWeight = FontWeight.Bold, color = colors.inkBold)
                }
            },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("Section title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameDraft.isNotBlank()) {
                            onRenameCustomOutline(node.id, renameDraft.trim())
                        }
                        renamingNode = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { renamingNode = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }

    addingSubchapterParent?.let { parent ->
        AlertDialog(
            onDismissRequest = { addingSubchapterParent = null },
            containerColor = colors.surface,
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = true)
                    Text(
                        text = "Add Sub-Chapter under \"${parent.title}\"",
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                }
            },
            text = {
                OutlinedTextField(
                    value = subchapterDraft,
                    onValueChange = { subchapterDraft = it },
                    label = { Text("Sub-chapter title (p.${currentPage + 1})") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_custom_outline_sub_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subchapterDraft.isNotBlank()) {
                            onAddCustomOutline(
                                subchapterDraft.trim(),
                                currentPage,
                                (parent.level + 1).coerceIn(1, 5),
                                parent.id
                            )
                        }
                        addingSubchapterParent = null
                    },
                    enabled = subchapterDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_custom_outline_sub_confirm_btn")
                ) {
                    Text("Add Sub-Chapter", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { addingSubchapterParent = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }
}

@Composable
private fun PageThumbnailCard(
    document: StudyDocumentEntity,
    pageIdx: Int,
    isCurrent: Boolean,
    isBookmarked: Boolean,
    hasAnnotations: Boolean,
    loadThumbnail: suspend (StudyDocumentEntity, Int) -> Bitmap?,
    onClick: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var thumbBitmap by remember(document.id, pageIdx) { mutableStateOf<Bitmap?>(null) }
    var attempted by remember(document.id, pageIdx) { mutableStateOf(false) }

    LaunchedEffect(document.id, pageIdx) {
        thumbBitmap = loadThumbnail(document, pageIdx)
        attempted = true
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(tokens.controlRadius),
        color = if (isCurrent) colors.tealLight else colors.surfaceVariant,
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) colors.teal else colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_thumb_card_$pageIdx")
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .background(colors.surface, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Thumbnail page ${pageIdx + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (!attempted) {
                    CircularProgressIndicator(
                        color = colors.teal,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = colors.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "p.${pageIdx + 1}",
                    fontSize = 11.sp,
                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Bold,
                    color = colors.inkBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hasAnnotations) {
                        Text("•", fontSize = 13.sp, color = colors.tealDark, fontWeight = FontWeight.ExtraBold)
                    }
                    if (isBookmarked) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = "Bookmarked",
                            tint = colors.amber,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutlineNodeRow(
    node: DocumentOutlineNode,
    isCurrentPage: Boolean,
    onJump: () -> Unit,
    onAddChild: (() -> Unit)?,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    Surface(
        onClick = onJump,
        shape = RoundedCornerShape(tokens.controlRadius),
        color = if (isCurrentPage) colors.tealLight else colors.surfaceVariant,
        border = BorderStroke(1.dp, if (isCurrentPage) colors.teal else colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (node.level.coerceIn(0, 4) * 10).dp)
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.title,
                    fontSize = 12.sp,
                    fontWeight = if (isCurrentPage) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = colors.inkBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "p.${node.pageNumber + 1}",
                    fontSize = 10.5.sp,
                    color = colors.tealDark,
                    fontWeight = FontWeight.Bold
                )
            }
            if (onAddChild != null) {
                IconButton(
                    onClick = onAddChild,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pdf_outline_add_child_${node.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add sub-chapter under ${node.title}",
                        tint = colors.tealDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (onRename != null) {
                IconButton(onClick = onRename, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Rename outline node", tint = colors.inkBold, modifier = Modifier.size(16.dp))
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete outline node", tint = colors.red, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
