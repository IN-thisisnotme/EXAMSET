package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperEntity
import com.example.model.FolderItem
import com.example.model.PaperCategory
import com.example.ui.LibraryIndexState
import com.example.ui.components.compositeRowKey
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.parseHexColorSafe

/**
 * Renders the inside of an examination folder or subfolder (activeFolderId != "all")
 */
fun LazyListScope.renderFolderDetailContents(
    breadcrumbPath: List<FolderItem>,
    onNavigateToFolder: (String) -> Unit,
    onShowQuickJump: () -> Unit,
    showQuickJumpDialog: Boolean,
    isSelectionMode: Boolean,
    selectedPaperIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    visibleSubfolders: List<FolderItem>,
    libraryIndex: LibraryIndexState,
    sortedFilteredPapers: List<PaperEntity>,
    suggestedFolderPaper: PaperEntity?,
    currentPaperEntityId: Long?,
    onOpenMaster: (PaperEntity) -> Unit,
    onTakeTest: (PaperEntity) -> Unit,
    onAssignFolder: (PaperEntity) -> Unit,
    onChangeCategory: (PaperEntity, PaperCategory) -> Unit,
    onExportPaper: (PaperEntity) -> Unit,
    onDeletePaper: (PaperEntity) -> Unit,
    onAddSubFolder: () -> Unit,
    onCreateNewTestSet: () -> Unit,
    onBatchCategory: (PaperCategory) -> Unit,
    onBatchExport: () -> Unit,
    onBatchMove: () -> Unit,
    onSelectAll: () -> Unit,
    hideEmptyState: Boolean = false,
    columnsCount: Int = 1,
    showQuickJumpButton: Boolean = true
) {
    // Modern Breadcrumb Navigation Bar
    item(key = "folder_breadcrumbs") {
        val colors = ExamTheme.colors
        Card(
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant.copy(alpha = 0.5f)),
            border = BorderStroke(0.6.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clickable { onNavigateToFolder("all") }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Folder,
                                contentDescription = null,
                                tint = colors.inkMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "All Folders",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.ink
                            )
                        }
                    }
                    breadcrumbPath.forEachIndexed { index, crumb ->
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        val isLast = index == breadcrumbPath.lastIndex
                        val crumbColor = parseHexColorSafe(crumb.color)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isLast) crumbColor.copy(alpha = 0.15f) else Color.Transparent,
                            border = if (isLast) BorderStroke(0.8.dp, crumbColor) else null,
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clickable { onNavigateToFolder(crumb.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(crumbColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = crumb.name,
                                    fontSize = 11.sp,
                                    fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isLast) crumbColor else colors.inkBold
                                )
                            }
                        }
                    }
                }

                if (showQuickJumpButton) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (showQuickJumpDialog) colors.teal.copy(alpha = 0.18f) else colors.surface,
                        border = BorderStroke(0.7.dp, if (showQuickJumpDialog) colors.teal else colors.border),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clickable { onShowQuickJump() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = "Quick Jump Folder Tree",
                                tint = colors.teal,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Tree",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.teal
                            )
                        }
                    }
                }
            }
        }
    }

    // Folder-level Suggested Next Test banner
    if (suggestedFolderPaper != null) {
        item(key = "folder_suggested_next") {
            SuggestedNextTestCard(
                paper = suggestedFolderPaper,
                isInProgress = suggestedFolderPaper.id in libraryIndex.inProgressPaperIds,
                onStartOrResume = { onTakeTest(suggestedFolderPaper) }
            )
        }
    }

    // Batch selection toolbar when active
    if (isSelectionMode) {
        item(key = "detail_batch_toolbar") {
            BatchSelectionToolbar(
                selectedCount = selectedPaperIds.size,
                totalCount = sortedFilteredPapers.size,
                onSelectAll = onSelectAll,
                onAssignCategory = onBatchCategory,
                onExportClick = onBatchExport,
                onMoveClick = onBatchMove
            )
        }
    }

    // 1. Immediate Subfolders (Compact List Rows / Grid with O(1) counts)
    if (visibleSubfolders.isNotEmpty()) {
        if (columnsCount > 1) {
            items(visibleSubfolders.chunked(columnsCount), key = { row -> compositeRowKey(row.map { "sub_${it.id}" }) }) { rowSubs ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowSubs.forEach { sub ->
                        val subTotalCount = libraryIndex.folderTotalCounts[sub.id] ?: 0
                        val subCompletedCount = libraryIndex.folderCompletedCounts[sub.id] ?: 0
                        Box(modifier = Modifier.weight(1f)) {
                            SubfolderCompactRow(
                                subfolder = sub,
                                totalSets = subTotalCount,
                                completedSets = subCompletedCount,
                                onClick = { onNavigateToFolder(sub.id) }
                            )
                        }
                    }
                    repeat(columnsCount - rowSubs.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(visibleSubfolders, key = { "sub_${it.id}" }) { sub ->
                val subTotalCount = libraryIndex.folderTotalCounts[sub.id] ?: 0
                val subCompletedCount = libraryIndex.folderCompletedCounts[sub.id] ?: 0
                SubfolderCompactRow(
                    subfolder = sub,
                    totalSets = subTotalCount,
                    completedSets = subCompletedCount,
                    onClick = { onNavigateToFolder(sub.id) }
                )
            }
        }
    }

    // 2. Direct Test Sets Contained in This Folder
    if (sortedFilteredPapers.isNotEmpty()) {
        if (columnsCount > 1) {
            items(sortedFilteredPapers.chunked(columnsCount), key = { row -> compositeRowKey(row.map { "paper_${it.id}" }) }) { rowPapers ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowPapers.forEach { paper ->
                        val isCompleted = paper.id in libraryIndex.completedPaperIds
                        val isInProgress = paper.id in libraryIndex.inProgressPaperIds
                        val lastScore = libraryIndex.latestSubmittedAttemptByPaperId[paper.id]?.score
                        Box(modifier = Modifier.weight(1f)) {
                            PaperExamCard(
                                paper = paper,
                                isActive = paper.id == currentPaperEntityId,
                                isSelectionMode = isSelectionMode,
                                isSelected = paper.id in selectedPaperIds,
                                onToggleSelect = { onToggleSelect(paper.id) },
                                isCompleted = isCompleted,
                                isInProgress = isInProgress,
                                attemptScore = lastScore,
                                detectedLanguages = libraryIndex.paperLanguagesById[paper.id],
                                onOpenMaster = { onOpenMaster(paper) },
                                onTakeTest = { onTakeTest(paper) },
                                onAssignFolder = { onAssignFolder(paper) },
                                onChangeCategory = { cat -> onChangeCategory(paper, cat) },
                                onExport = { onExportPaper(paper) },
                                onDelete = { onDeletePaper(paper) }
                            )
                        }
                    }
                    repeat(columnsCount - rowPapers.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(sortedFilteredPapers, key = { "paper_${it.id}" }) { paper ->
                val isCompleted = paper.id in libraryIndex.completedPaperIds
                val isInProgress = paper.id in libraryIndex.inProgressPaperIds
                val lastScore = libraryIndex.latestSubmittedAttemptByPaperId[paper.id]?.score

                PaperExamCard(
                    paper = paper,
                    isActive = paper.id == currentPaperEntityId,
                    isSelectionMode = isSelectionMode,
                    isSelected = paper.id in selectedPaperIds,
                    onToggleSelect = { onToggleSelect(paper.id) },
                    isCompleted = isCompleted,
                    isInProgress = isInProgress,
                    attemptScore = lastScore,
                    detectedLanguages = libraryIndex.paperLanguagesById[paper.id],
                    onOpenMaster = { onOpenMaster(paper) },
                    onTakeTest = { onTakeTest(paper) },
                    onAssignFolder = { onAssignFolder(paper) },
                    onChangeCategory = { cat -> onChangeCategory(paper, cat) },
                    onExport = { onExportPaper(paper) },
                    onDelete = { onDeletePaper(paper) }
                )
            }
        }
    }

    // Empty State inside Folder
    if (!hideEmptyState && visibleSubfolders.isEmpty() && sortedFilteredPapers.isEmpty()) {
        item(key = "detail_empty_state") {
            val colors = ExamTheme.colors
            val tokens = ExamTheme.tokens
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = tokens.spacingSm)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(tokens.spacingLg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = colors.teal.copy(alpha = 0.7f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "This folder has no tests or sub-folders yet",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Add sub-folders (like Subject Tests or Chapter Tests) or create new test sets here.",
                        fontSize = 12.sp,
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onAddSubFolder,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.surfaceVariant,
                                contentColor = colors.inkBold
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sub-Folder", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = onCreateNewTestSet,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryButtonBg,
                                contentColor = colors.primaryButtonText
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Test Set", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

fun buildFolderDetailItemKeys(
    compactHeight: Boolean,
    suggestedFolderPaper: PaperEntity?,
    isSelectionMode: Boolean,
    visibleSubfolders: List<FolderItem>,
    sortedFilteredPapers: List<PaperEntity>,
    hideEmptyState: Boolean,
    showStudyNotesSection: Boolean,
    columnsCount: Int
): List<String> = buildList {
    if (!compactHeight) add("top_spacer")
    add("folder_header")
    add("folder_breadcrumbs")
    if (suggestedFolderPaper != null) add("folder_suggested_next")
    if (isSelectionMode) add("detail_batch_toolbar")
    if (visibleSubfolders.isNotEmpty()) {
        if (columnsCount > 1) {
            visibleSubfolders.chunked(columnsCount).forEach { row ->
                add(compositeRowKey(row.map { "sub_${it.id}" }))
            }
        } else {
            visibleSubfolders.forEach { add("sub_${it.id}") }
        }
    }
    if (sortedFilteredPapers.isNotEmpty()) {
        if (columnsCount > 1) {
            sortedFilteredPapers.chunked(columnsCount).forEach { row ->
                add(compositeRowKey(row.map { "paper_${it.id}" }))
            }
        } else {
            sortedFilteredPapers.forEach { add("paper_${it.id}") }
        }
    }
    if (!hideEmptyState && visibleSubfolders.isEmpty() && sortedFilteredPapers.isEmpty()) {
        add("detail_empty_state")
    }
    if (showStudyNotesSection) {
        add("folder_study_notes_section")
    }
    add("bottom_spacer")
}
