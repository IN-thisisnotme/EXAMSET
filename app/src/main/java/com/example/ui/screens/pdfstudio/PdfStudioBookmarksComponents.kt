package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.UploadFile
// [DEPRECATED 2026-12-16] Reason: Converted PdfStudioBookmarksComponents dialogs, chips, inputs, and switches to native iOS primitives. Restore if: reverting bookmark dialogs/chips to Material3.
// import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
// import androidx.compose.material3.FilterChip
// import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// import androidx.compose.material3.OutlinedButton
// import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
// import androidx.compose.material3.Switch
// import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
// import androidx.compose.material3.TextButton
import com.example.ui.components.IosActionSheetDialog
import com.example.ui.components.IosActionSheetOption
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosFilterPill
import com.example.ui.components.IosGreenSwitch
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosTextField
import com.example.ui.components.IosTintedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BookmarkImportance
import com.example.model.BookmarkTreeNode
import com.example.model.HierarchicalBookmarkModel
import com.example.model.StudyDocStage3Codec
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn

private val BOOKMARK_COLOR_SWATCHES = listOf(
    "#F59E0B",
    "#0F766E",
    "#2563EB",
    "#DC2626",
    "#7C3AED",
    "#059669"
)

private fun parseSafeComposeColor(hex: String, fallback: Color): Color {
    val safe = StudyDocStage3Codec.sanitizeHexColor(hex, "")
    if (safe.isEmpty()) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(safe)) }.getOrDefault(fallback)
}

private fun filterBookmarkTree(
    nodes: List<BookmarkTreeNode>,
    importanceFilter: BookmarkImportance?,
    categoryFilter: String
): List<BookmarkTreeNode> {
    if (importanceFilter == null && categoryFilter.isBlank()) return nodes
    val normalizedCat = categoryFilter.trim()
    return nodes.mapNotNull { node ->
        val filteredChildren = filterBookmarkTree(node.children, importanceFilter, normalizedCat)
        val bm = node.bookmark
        val impOk = importanceFilter == null || (!bm.isFolder && bm.importance == importanceFilter)
        val catOk = normalizedCat.isBlank() || bm.category.equals(normalizedCat, ignoreCase = true)
        val selfMatches = if (bm.isFolder) {
            normalizedCat.isNotBlank() && catOk && importanceFilter == null
        } else {
            impOk && catOk
        }
        if (selfMatches || filteredChildren.isNotEmpty()) {
            node.copy(children = filteredChildren)
        } else {
            null
        }
    }
}

private data class FlatVisibleBookmarkRow(
    val node: BookmarkTreeNode,
    val isExpanded: Boolean
)

private fun flattenVisibleRows(
    nodes: List<BookmarkTreeNode>,
    collapsedIds: Set<String>,
    forceExpandAll: Boolean
): List<FlatVisibleBookmarkRow> = buildList {
    fun visit(list: List<BookmarkTreeNode>) {
        for (n in list) {
            val isExpanded = forceExpandAll || n.bookmark.id !in collapsedIds
            add(FlatVisibleBookmarkRow(node = n, isExpanded = isExpanded))
            if (n.bookmark.isFolder && isExpanded && n.children.isNotEmpty()) {
                visit(n.children)
            }
        }
    }
    visit(nodes)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfStudioHierarchicalBookmarksPane(
    bookmarks: List<HierarchicalBookmarkModel>,
    currentPage: Int,
    onJumpToPage: (Int) -> Unit,
    onCreateBookmark: (isFolder: Boolean, parentId: String?) -> Unit,
    onEditBookmark: (HierarchicalBookmarkModel) -> Unit,
    onDeleteBookmark: (bookmarkId: String, deleteChildren: Boolean) -> Unit,
    onExportJson: () -> Unit,
    onExportMarkdown: () -> Unit,
    onOpenImportDialog: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    darkFlexcilSurface: Boolean = false
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val paneInk = if (darkFlexcilSurface) Color(0xFFF5F5F7) else colors.inkBold
    val paneMuted = if (darkFlexcilSurface) Color(0xFF8E8E93) else colors.inkMuted
    val paneSurface = if (darkFlexcilSurface) Color(0xFF1C1C1E) else colors.surfaceVariant
    val paneElevated = if (darkFlexcilSurface) Color(0xFF242428) else colors.surfaceElevated
    val paneBorder = if (darkFlexcilSurface) Color(0xFF2C2C2E) else colors.border
    val paneAccent = if (darkFlexcilSurface) Color(0xFFF5B731) else colors.teal
    val paneAccentText = if (darkFlexcilSurface) Color(0xFFF5B731) else colors.tealDark
    val paneAmberBg = if (darkFlexcilSurface) Color(0xFFF5B731).copy(alpha = 0.16f) else colors.amberLight
    val paneTealBg = if (darkFlexcilSurface) Color(0xFFF5B731).copy(alpha = 0.18f) else colors.tealLight
    val paneDivider = if (darkFlexcilSurface) Color(0xFF2C2C2E) else colors.borderLight

    var collapsedFolderIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var importanceFilter by remember { mutableStateOf<BookmarkImportance?>(null) }
    var categoryFilter by remember { mutableStateOf("") }
    var confirmDeleteFolder by remember { mutableStateOf<HierarchicalBookmarkModel?>(null) }

    val availableCategories = remember(bookmarks) {
        bookmarks.mapNotNull { it.category.trim().takeIf { c -> c.isNotEmpty() } }
            .distinctBy { it.lowercase() }
            .sorted()
    }

    val fullTree = remember(bookmarks) { StudyDocStage3Codec.buildBookmarkTree(bookmarks) }
    val filteredTree = remember(fullTree, importanceFilter, categoryFilter) {
        filterBookmarkTree(fullTree, importanceFilter, categoryFilter)
    }
    val hasActiveFilter = importanceFilter != null || categoryFilter.isNotBlank()
    val visibleRows = remember(filteredTree, collapsedFolderIds, hasActiveFilter) {
        flattenVisibleRows(filteredTree, collapsedFolderIds, forceExpandAll = hasActiveFilter)
    }

    Column(
        modifier = modifier.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Primary create & import/export controls
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { onCreateBookmark(false, null) },
                colors = ButtonDefaults.buttonColors(containerColor = paneAccent),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_bookmarks_add_item_btn")
            ) {
                val addContentColor = if (darkFlexcilSurface) Color(0xFF111111) else contrastOn(colors.teal)
                Icon(Icons.Default.Bookmark, contentDescription = null, tint = addContentColor, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+ Page ${currentPage + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = addContentColor)
            }
            Surface(
                onClick = { onCreateBookmark(true, null) },
                shape = RoundedCornerShape(12.dp),
                color = paneTealBg,
                border = BorderStroke(0.6.dp, paneBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_bookmarks_add_folder_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp), tint = paneAccentText)
                    Text("+ Folder", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = paneAccentText)
                }
            }
        }

        // Export / Import row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onExportJson,
                enabled = bookmarks.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                color = paneSurface,
                border = BorderStroke(0.6.dp, paneBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_bookmarks_export_json_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = if (bookmarks.isNotEmpty()) paneInk else paneMuted, modifier = Modifier.size(15.dp))
                    Text("JSON", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (bookmarks.isNotEmpty()) paneInk else paneMuted)
                }
            }
            Surface(
                onClick = onExportMarkdown,
                enabled = bookmarks.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                color = paneSurface,
                border = BorderStroke(0.6.dp, paneBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_bookmarks_export_md_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = if (bookmarks.isNotEmpty()) paneInk else paneMuted, modifier = Modifier.size(15.dp))
                    Text("Markdown", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (bookmarks.isNotEmpty()) paneInk else paneMuted)
                }
            }
            Surface(
                onClick = onOpenImportDialog,
                shape = RoundedCornerShape(12.dp),
                color = paneTealBg,
                border = BorderStroke(0.6.dp, paneBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pdf_bookmarks_import_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = paneAccentText, modifier = Modifier.size(15.dp))
                    Text("Import", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = paneAccentText)
                }
            }
        }

        // Importance filters
        if (bookmarks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosFilterPill(
                    label = "All (${bookmarks.size})",
                    selected = importanceFilter == null,
                    onClick = { importanceFilter = null },
                    selectedContainerColor = paneTealBg,
                    selectedContentColor = paneAccentText,
                    fontSize = 11.sp,
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                BookmarkImportance.entries.forEach { imp ->
                    IosFilterPill(
                        label = imp.label,
                        selected = importanceFilter == imp,
                        onClick = { importanceFilter = if (importanceFilter == imp) null else imp },
                        selectedContainerColor = paneAmberBg,
                        selectedContentColor = paneInk,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_bm_filter_${imp.wireName}")
                    )
                }
            }
        }

        if (availableCategories.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                availableCategories.forEach { cat ->
                    val active = categoryFilter.equals(cat, ignoreCase = true)
                    IosFilterPill(
                        label = "#$cat",
                        selected = active,
                        onClick = { categoryFilter = if (active) "" else cat },
                        selectedContainerColor = paneTealBg,
                        selectedContentColor = paneAccentText,
                        fontSize = 11.sp,
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = paneDivider)

        if (visibleRows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (bookmarks.isEmpty()) {
                        "No bookmarks or folders yet. Save a page bookmark or organize by folders above."
                    } else {
                        "No bookmarks match the current filter."
                    },
                    fontSize = 11.5.sp,
                    color = paneMuted
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(visibleRows, key = { it.node.bookmark.id }) { row ->
                    val bm = row.node.bookmark
                    val depth = row.node.depth
                    val accentColor = parseSafeComposeColor(bm.colorHex, colors.amber)
                    val isCurrent = !bm.isFolder && bm.pageNumber == currentPage

                    Surface(
                        onClick = {
                            if (bm.isFolder) {
                                collapsedFolderIds = if (bm.id in collapsedFolderIds) {
                                    collapsedFolderIds - bm.id
                                } else {
                                    collapsedFolderIds + bm.id
                                }
                            } else {
                                onJumpToPage(bm.pageNumber)
                                onCloseDrawer()
                            }
                        },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = when {
                            isCurrent -> paneAmberBg
                            bm.isFolder -> paneElevated
                            else -> paneSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) paneAccent else paneBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (depth.coerceIn(0, 6) * 10).dp)
                            .heightIn(min = 48.dp)
                            .testTag("pdf_hier_bm_row_${bm.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                            if (bm.isFolder) {
                                Icon(
                                    imageVector = if (row.isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                    contentDescription = if (row.isExpanded) "Collapse folder" else "Expand folder",
                                    tint = paneMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Icon(
                                    imageVector = if (row.isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = bm.title,
                                    fontSize = 12.sp,
                                    fontWeight = if (bm.isFolder) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = paneInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (bm.isFolder) {
                                            "${row.node.children.size} item(s)"
                                        } else {
                                            "p.${bm.pageNumber + 1}"
                                        },
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = paneAccentText
                                    )
                                    if (!bm.isFolder && bm.importance != BookmarkImportance.NORMAL) {
                                        Text(
                                            text = bm.importance.label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (bm.importance == BookmarkImportance.CRITICAL) colors.red else paneAccent
                                        )
                                    }
                                    if (bm.category.isNotBlank()) {
                                        Text(
                                            text = "#${bm.category}",
                                            fontSize = 10.sp,
                                            color = paneMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (!bm.isFolder && bm.anchorSnippet.isNotBlank()) {
                                    Text(
                                        text = "\"${bm.anchorSnippet}\"",
                                        fontSize = 10.5.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = paneMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (bm.isFolder) {
                                IconButton(
                                    onClick = { onCreateBookmark(false, bm.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pdf_hier_bm_add_inside_${bm.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = "Add bookmark inside ${bm.title}",
                                        tint = paneAccentText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onEditBookmark(bm) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pdf_hier_bm_edit_${bm.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit ${bm.title}",
                                    tint = paneInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val hasChildren = bm.isFolder && bookmarks.any { it.parentId == bm.id }
                                    if (hasChildren) {
                                        confirmDeleteFolder = bm
                                    } else {
                                        onDeleteBookmark(bm.id, true)
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pdf_hier_bm_delete_${bm.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete ${bm.title}",
                                    tint = colors.red,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDeleteFolder?.let { folder ->
        IosActionSheetDialog(
            title = "Delete Folder \"${folder.title}\"?",
            message = "Choose whether to delete all nested bookmarks inside this folder or keep them at top level.",
            actions = listOf(
                IosActionSheetOption(
                    label = "Keep Items at Top Level",
                    isDestructive = false,
                    onClick = {
                        onDeleteBookmark(folder.id, false)
                        confirmDeleteFolder = null
                    }
                ),
                IosActionSheetOption(
                    label = "Delete All Nested Bookmarks",
                    isDestructive = true,
                    onClick = {
                        onDeleteBookmark(folder.id, true)
                        confirmDeleteFolder = null
                    }
                )
            ),
            cancelLabel = "Cancel",
            onDismiss = { confirmDeleteFolder = null },
            immersiveSystemBars = true
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfStudioBookmarkEditorDialog(
    initialItem: HierarchicalBookmarkModel?,
    initialIsFolder: Boolean,
    initialParentId: String?,
    currentPage: Int,
    totalPages: Int,
    allBookmarks: List<HierarchicalBookmarkModel>,
    onDismiss: () -> Unit,
    onSave: (
        bookmarkId: String?,
        title: String,
        isFolder: Boolean,
        parentId: String?,
        pageNumber: Int,
        description: String,
        category: String,
        colorHex: String,
        importance: BookmarkImportance,
        anchorSnippet: String
    ) -> Unit,
    onDeleteExisting: ((String) -> Unit)? = null
) {
    val colors = ExamTheme.colors
    val safeMaxPage = totalPages.coerceAtLeast(1)

    var isFolder by remember(initialItem, initialIsFolder) {
        mutableStateOf(initialItem?.isFolder ?: initialIsFolder)
    }
    var titleDraft by remember(initialItem, currentPage, isFolder) {
        mutableStateOf(
            initialItem?.title ?: if (isFolder) "" else "Page ${currentPage + 1}"
        )
    }
    var pageInput by remember(initialItem, currentPage) {
        mutableStateOf(((initialItem?.pageNumber ?: currentPage) + 1).toString())
    }
    var parentId by remember(initialItem, initialParentId) {
        mutableStateOf(initialItem?.parentId ?: initialParentId)
    }
    var importance by remember(initialItem) {
        mutableStateOf(initialItem?.importance ?: BookmarkImportance.NORMAL)
    }
    var categoryDraft by remember(initialItem) {
        mutableStateOf(initialItem?.category ?: "")
    }
    var colorHex by remember(initialItem) {
        mutableStateOf(StudyDocStage3Codec.sanitizeHexColor(initialItem?.colorHex, "#F59E0B"))
    }
    var anchorDraft by remember(initialItem) {
        mutableStateOf(initialItem?.anchorSnippet ?: "")
    }
    var descriptionDraft by remember(initialItem) {
        mutableStateOf(initialItem?.description ?: "")
    }

    val disallowedParentIds = remember(initialItem, allBookmarks) {
        val selfId = initialItem?.id ?: return@remember emptySet()
        StudyDocStage3Codec.collectDescendantIds(selfId, allBookmarks)
    }
    val selectableFolders = remember(allBookmarks, disallowedParentIds) {
        allBookmarks.filter { it.isFolder && it.id !in disallowedParentIds }
            .sortedBy { it.title.lowercase() }
    }

    val commitSave: () -> Unit = {
        val parsedOneBased = pageInput.toIntOrNull() ?: (currentPage + 1)
        val zeroBasedPage = (parsedOneBased - 1).coerceIn(0, safeMaxPage - 1)
        onSave(
            initialItem?.id,
            titleDraft,
            isFolder,
            parentId,
            zeroBasedPage,
            descriptionDraft,
            categoryDraft,
            colorHex,
            importance,
            anchorDraft
        )
        onDismiss()
    }

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "pdf_bookmark_editor_dialog",
        immersiveSystemBars = true,
        maxHeightFraction = 0.90f
    ) {
        IosSheetHeader(
            title = when {
                initialItem != null && isFolder -> "Edit Bookmark Folder"
                initialItem != null -> "Edit Bookmark"
                isFolder -> "New Bookmark Folder"
                else -> "Save Bookmark"
            },
            onClose = onDismiss
        )
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (initialItem == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IosFilterPill(
                        label = "Page Bookmark",
                        selected = !isFolder,
                        onClick = { isFolder = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    IosFilterPill(
                        label = "Folder",
                        selected = isFolder,
                        onClick = { isFolder = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            IosTextField(
                value = titleDraft,
                onValueChange = { titleDraft = it },
                label = if (isFolder) "Folder name" else "Bookmark title",
                placeholder = if (isFolder) "Enter folder name" else "Page ${currentPage + 1}",
                singleLine = true,
                modifier = Modifier.testTag("pdf_bookmark_label_input")
            )

            if (!isFolder) {
                IosTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it.filter { ch -> ch.isDigit() } },
                    label = "Page (1–$safeMaxPage)",
                    placeholder = "1",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("pdf_bookmark_page_input")
                )
            }

            if (selectableFolders.isNotEmpty() || parentId != null) {
                Text(
                    text = "Parent Folder",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IosFilterPill(
                        label = "Root",
                        selected = parentId == null,
                        onClick = { parentId = null },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    selectableFolders.forEach { fld ->
                        IosFilterPill(
                            label = fld.title,
                            selected = parentId == fld.id,
                            onClick = { parentId = fld.id },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            if (!isFolder) {
                Text(
                    text = "Revision Importance",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BookmarkImportance.entries.forEach { imp ->
                        IosFilterPill(
                            label = imp.label,
                            selected = importance == imp,
                            onClick = { importance = imp },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            IosTextField(
                value = categoryDraft,
                onValueChange = { categoryDraft = it },
                label = "Category / Topic (optional)",
                placeholder = "e.g., Polity, Economy, Case Law",
                singleLine = true
            )

            Text(
                text = "Color Tag",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkMuted
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BOOKMARK_COLOR_SWATCHES.forEach { hex ->
                    val swatchColor = parseSafeComposeColor(hex, colors.amber)
                    val selected = colorHex.equals(hex, ignoreCase = true)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { colorHex = hex }
                            .testTag("pdf_bm_color_$hex")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) colors.inkBold else colors.border,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            if (!isFolder) {
                IosTextField(
                    value = anchorDraft,
                    onValueChange = { anchorDraft = it },
                    label = "Passage Anchor / Heading Quote (optional)",
                    placeholder = "Paste key heading or quote…",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 3
                )
            }

            IosTextField(
                value = descriptionDraft,
                onValueChange = { descriptionDraft = it },
                label = "Revision Notes (optional)",
                placeholder = "Add study context…",
                singleLine = false,
                minLines = 2,
                maxLines = 4
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (initialItem != null && onDeleteExisting != null) {
                    IosTintedButton(
                        onClick = {
                            onDeleteExisting(initialItem.id)
                            onDismiss()
                        },
                        contentColor = colors.red,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Delete", color = colors.red, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IosTintedButton(
                    onClick = onDismiss,
                    contentColor = colors.inkMuted,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkBold, fontWeight = FontWeight.Medium)
                }
                IosTintedButton(
                    onClick = commitSave,
                    contentColor = colors.teal,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_bookmark_save_btn")
                ) {
                    Text(
                        text = if (initialItem != null) "Update" else "Save",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
internal fun PdfStudioBookmarkImportDialog(
    onDismiss: () -> Unit,
    onPickFile: (replaceExisting: Boolean) -> Unit,
    onImportRaw: (rawContent: String, isMarkdown: Boolean, replaceExisting: Boolean) -> Unit
) {
    val colors = ExamTheme.colors
    var rawDraft by remember { mutableStateOf("") }
    var isMarkdown by remember { mutableStateOf(false) }
    var replaceExisting by remember { mutableStateOf(false) }

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "pdf_bookmark_import_dialog",
        immersiveSystemBars = true,
        maxHeightFraction = 0.88f
    ) {
        IosSheetHeader(
            title = "Import Bookmarks",
            onClose = onDismiss
        )
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IosTintedButton(
                onClick = {
                    onDismiss()
                    onPickFile(replaceExisting)
                },
                contentColor = colors.teal,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pdf_bm_import_pick_file_btn")
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Choose .json or .md File", fontWeight = FontWeight.SemiBold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IosFilterPill(
                    label = "JSON Paste",
                    selected = !isMarkdown,
                    onClick = { isMarkdown = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                IosFilterPill(
                    label = "Markdown Paste",
                    selected = isMarkdown,
                    onClick = { isMarkdown = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            IosInsetGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Replace existing bookmarks",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.inkBold
                    )
                    IosGreenSwitch(
                        checked = replaceExisting,
                        onCheckedChange = { replaceExisting = it }
                    )
                }
            }

            IosTextField(
                value = rawDraft,
                onValueChange = { rawDraft = it },
                label = if (isMarkdown) "Paste Markdown outline" else "Paste JSON bookmark export",
                placeholder = if (isMarkdown) "- Chapter 1 (p.1)" else "[{\"title\": \"...\"}]",
                singleLine = false,
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.testTag("pdf_bm_import_paste_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IosTintedButton(
                    onClick = onDismiss,
                    contentColor = colors.inkMuted,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Close", color = colors.inkBold, fontWeight = FontWeight.Medium)
                }
                IosTintedButton(
                    onClick = {
                        onImportRaw(rawDraft, isMarkdown, replaceExisting)
                        onDismiss()
                    },
                    enabled = rawDraft.isNotBlank(),
                    contentColor = colors.teal,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pdf_bm_import_confirm_btn")
                ) {
                    Text("Import Text", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
