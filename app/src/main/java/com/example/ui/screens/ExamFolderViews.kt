package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttemptEntity
import com.example.data.DailyStudyAnalyticsEntity
import com.example.data.DashboardPreferences
import com.example.data.PaperEntity
import com.example.model.FolderItem
import com.example.model.PaperCategory
import com.example.ui.LibraryIndexState
import com.example.ui.components.compositeRowKey
import com.example.ui.theme.ExamTheme
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * Renders the Root Examination Library (when activeFolderId == "all")
 */
fun LazyListScope.renderRootExaminationLibrary(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isSelectionMode: Boolean,
    selectedPaperIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    savedPapers: List<PaperEntity>,
    rootFolders: List<FolderItem>,
    libraryIndex: LibraryIndexState,
    totalNotesCount: Int,
    totalVocabWordsCount: Int = 0,
    dashboardPreferences: DashboardPreferences = DashboardPreferences(),
    recentPapers: List<PaperEntity> = emptyList(),
    recentSubmittedAttempts: List<AttemptEntity> = emptyList(),
    submittedAttemptsCount: Int = 0,
    todayAnalytics: DailyStudyAnalyticsEntity? = null,
    todayTestSecondsFlow: StateFlow<Long>? = null,
    dailyGoalMinutes: Int = 30,
    onOpenStudyAnalytics: () -> Unit = {},
    onOpenCustomizeDashboard: () -> Unit = {},
    showAllFoldersExpanded: Boolean,
    onToggleShowAllFolders: () -> Unit,
    onQuickFeatureClick: (QuickFeatureAction) -> Unit,
    folderSortOrder: FolderSortOrder,
    onSortOrderToggle: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onRenameFolder: (FolderItem) -> Unit,
    onDuplicateFolder: (FolderItem) -> Unit,
    onRecolorFolder: (FolderItem) -> Unit,
    onDeleteFolder: (FolderItem) -> Unit,
    onCreateNewFolder: () -> Unit,
    onCreateNewSet: () -> Unit = {},
    onOpenMaster: (PaperEntity) -> Unit,
    onTakeTest: (PaperEntity) -> Unit,
    onAssignFolder: (PaperEntity) -> Unit,
    onChangeCategory: (PaperEntity, PaperCategory) -> Unit,
    onExportPaper: (PaperEntity) -> Unit,
    onDeletePaper: (PaperEntity) -> Unit,
    currentPaperEntityId: Long?,
    onBatchCategory: (PaperCategory) -> Unit,
    onBatchExport: () -> Unit,
    onBatchMove: () -> Unit,
    onSelectAll: () -> Unit,
    columnsCount: Int = 1
) {
    // 1. Continue Working Spotlight Card
    if (searchQuery.isBlank() && dashboardPreferences.showContinueWorking && libraryIndex.suggestedNextPaper != null) {
        val suggested = libraryIndex.suggestedNextPaper
        item(key = "root_suggested_next") {
            ContinueWorkingWorkspaceCard(
                paper = suggested,
                isInProgress = suggested.id in libraryIndex.inProgressPaperIds,
                onStartOrResume = { onTakeTest(suggested) },
                onOpenMaster = { onOpenMaster(suggested) }
            )
        }
    }

    // 2. Compact Study Overview Card (live todayTestSeconds collected strictly inside leaf)
    if (searchQuery.isBlank() && dashboardPreferences.showStudyOverview && todayTestSecondsFlow != null) {
        item(key = "root_study_overview") {
            StudyOverviewWorkspaceCard(
                savedPapersCount = savedPapers.size,
                totalNotesCount = totalNotesCount,
                totalVocabWordsCount = totalVocabWordsCount,
                libraryIndex = libraryIndex,
                submittedAttemptsCount = submittedAttemptsCount,
                todayAnalytics = todayAnalytics,
                todayTestSecondsFlow = todayTestSecondsFlow,
                dailyGoalMinutes = dailyGoalMinutes,
                onOpenStudyAnalytics = onOpenStudyAnalytics,
                onOpenCustomizeDashboard = onOpenCustomizeDashboard
            )
        }
    }

    // Search Bar for Exams and Sets (shown when library has items or search is active)
    val showInlineSearch = rootFolders.isNotEmpty() || savedPapers.isNotEmpty() || searchQuery.isNotBlank()
    if (showInlineSearch) {
        item(key = "root_search_bar") {
            val colors = ExamTheme.colors
            val tokens = ExamTheme.tokens
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("Search exams, test sets, or subjects...", fontSizeSp = 13f) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = colors.inkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.navyBanner,
                    unfocusedBorderColor = colors.border,
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("dashboard_search_bar")
            )
        }
    }

    // Quick Feature Access Strip
    if (searchQuery.isBlank() && dashboardPreferences.showQuickActions) {
        item(key = "root_quick_features") {
            QuickFeatureStripRow(
                notesCount = totalNotesCount,
                vocabWordCount = totalVocabWordsCount,
                mockCount = libraryIndex.mockPapers.size,
                pyqCount = libraryIndex.pyqPapers.size,
                attemptedCount = libraryIndex.attemptedPapers.size,
                weakCount = libraryIndex.weakAccuracyPapers.size,
                onActionClick = onQuickFeatureClick
            )
        }
    }

    // Batch selection toolbar when active
    if (isSelectionMode) {
        item(key = "root_batch_toolbar") {
            BatchSelectionToolbar(
                selectedCount = selectedPaperIds.size,
                totalCount = savedPapers.size,
                onSelectAll = onSelectAll,
                onAssignCategory = onBatchCategory,
                onExportClick = onBatchExport,
                onMoveClick = onBatchMove
            )
        }
    }

    // Root Folders: Horizontal Snapping Exam Series Carousel + Optional Expanded View All / 2-Column Grid
    val matchingRootFolders = rootFolders.filter { rf ->
        searchQuery.isBlank() || rf.name.contains(searchQuery, ignoreCase = true)
    }

    if (matchingRootFolders.isNotEmpty()) {
        val sortedRoots = when (folderSortOrder) {
            FolderSortOrder.DEFAULT -> matchingRootFolders
            FolderSortOrder.A_TO_Z -> matchingRootFolders.sortedBy { it.name.lowercase(Locale.getDefault()) }
            FolderSortOrder.MOST_SETS -> matchingRootFolders.sortedByDescending { libraryIndex.folderTotalCounts[it.id] ?: 0 }
        }

        item(key = "root_folders_header") {
            val colors = ExamTheme.colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Exam Series (${sortedRoots.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onToggleShowAllFolders,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (showAllFoldersExpanded) "Carousel" else "View All",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.teal
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceVariant,
                        border = BorderStroke(0.6.dp, colors.border),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { onSortOrderToggle() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.SortByAlpha,
                                contentDescription = "Sort folders",
                                tint = colors.inkMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = folderSortOrder.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.inkBold
                            )
                        }
                    }
                }
            }
        }

        if (!showAllFoldersExpanded && searchQuery.isBlank() && columnsCount <= 1) {
            item(key = "root_horizontal_carousel") {
                val carouselState = rememberLazyListState()
                val snapFling = rememberSnapFlingBehavior(lazyListState = carouselState)
                LazyRow(
                    state = carouselState,
                    flingBehavior = snapFling,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(sortedRoots, key = { "hroot_${it.id}" }) { folder ->
                        RootExamSeriesHorizontalCard(
                            folder = folder,
                            totalSets = libraryIndex.folderTotalCounts[folder.id] ?: 0,
                            completedSets = libraryIndex.folderCompletedCounts[folder.id] ?: 0,
                            notesCount = libraryIndex.folderNotesCounts[folder.id] ?: 0,
                            onClick = { onOpenFolder(folder.id) }
                        )
                    }
                }
            }
        } else if (columnsCount > 1 && (showAllFoldersExpanded || searchQuery.isNotBlank() || columnsCount >= 2)) {
            val useGrid = showAllFoldersExpanded || searchQuery.isNotBlank()
            if (!useGrid) {
                item(key = "root_horizontal_carousel") {
                    val carouselState = rememberLazyListState()
                    val snapFling = rememberSnapFlingBehavior(lazyListState = carouselState)
                    LazyRow(
                        state = carouselState,
                        flingBehavior = snapFling,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(sortedRoots, key = { "hroot_${it.id}" }) { folder ->
                            RootExamSeriesHorizontalCard(
                                folder = folder,
                                totalSets = libraryIndex.folderTotalCounts[folder.id] ?: 0,
                                completedSets = libraryIndex.folderCompletedCounts[folder.id] ?: 0,
                                notesCount = libraryIndex.folderNotesCounts[folder.id] ?: 0,
                                onClick = { onOpenFolder(folder.id) }
                            )
                        }
                    }
                }
            } else {
                items(sortedRoots.chunked(columnsCount), key = { row -> compositeRowKey(row.map { "root_${it.id}" }) }) { rowFolders ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowFolders.forEach { folder ->
                            val totalSets = libraryIndex.folderTotalCounts[folder.id] ?: 0
                            val completedSets = libraryIndex.folderCompletedCounts[folder.id] ?: 0
                            val monthCount = libraryIndex.folderMonthlyCounts[folder.id] ?: 0
                            val folderLangs = libraryIndex.folderLanguages[folder.id].orEmpty()
                            Box(modifier = Modifier.weight(1f)) {
                                RootExamFolderCard(
                                    folder = folder,
                                    totalAvailableSets = totalSets,
                                    completedSets = completedSets,
                                    monthAttemptedCount = monthCount,
                                    availableLanguages = folderLangs,
                                    onClick = { onOpenFolder(folder.id) },
                                    onRename = { onRenameFolder(folder) },
                                    onDuplicate = { onDuplicateFolder(folder) },
                                    onRecolor = { onRecolorFolder(folder) },
                                    onDelete = { onDeleteFolder(folder) }
                                )
                            }
                        }
                        repeat(columnsCount - rowFolders.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            items(sortedRoots, key = { "root_${it.id}" }) { folder ->
                val totalSets = libraryIndex.folderTotalCounts[folder.id] ?: 0
                val completedSets = libraryIndex.folderCompletedCounts[folder.id] ?: 0
                val monthCount = libraryIndex.folderMonthlyCounts[folder.id] ?: 0
                val folderLangs = libraryIndex.folderLanguages[folder.id].orEmpty()
                RootExamFolderCard(
                    folder = folder,
                    totalAvailableSets = totalSets,
                    completedSets = completedSets,
                    monthAttemptedCount = monthCount,
                    availableLanguages = folderLangs,
                    onClick = { onOpenFolder(folder.id) },
                    onRename = { onRenameFolder(folder) },
                    onDuplicate = { onDuplicateFolder(folder) },
                    onRecolor = { onRecolorFolder(folder) },
                    onDelete = { onDeleteFolder(folder) }
                )
            }
        }
    }

    // Matching / Unassigned Papers Section
    val listedPapers = if (searchQuery.isNotBlank()) {
        savedPapers.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subject.contains(searchQuery, ignoreCase = true) ||
                it.topic.contains(searchQuery, ignoreCase = true)
        }
    } else {
        savedPapers.filter { it.folderId == null }
    }

    if (listedPapers.isNotEmpty()) {
        item(key = "root_unassigned_header") {
            val colors = ExamTheme.colors
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (searchQuery.isNotBlank()) "Matching Test Sets (${listedPapers.size})" else "Unassigned Test Sets (${listedPapers.size})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold
            )
        }

        if (columnsCount > 1) {
            items(listedPapers.chunked(columnsCount), key = { row -> compositeRowKey(row.map { "unassigned_${it.id}" }) }) { rowPapers ->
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
            items(listedPapers, key = { "unassigned_${it.id}" }) { paper ->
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

    // Recent Question Sets Carousel
    if (searchQuery.isBlank() && dashboardPreferences.showRecentSets && recentPapers.isNotEmpty()) {
        item(key = "root_recent_sets") {
            RecentSetsWorkspaceRow(
                recentPapers = recentPapers,
                libraryIndex = libraryIndex,
                currentPaperEntityId = currentPaperEntityId,
                onOpenMaster = onOpenMaster,
                onTakeTest = onTakeTest
            )
        }
    }

    // Recent Activity Feed
    if (searchQuery.isBlank() && dashboardPreferences.showRecentActivity && recentSubmittedAttempts.isNotEmpty()) {
        item(key = "root_recent_activity") {
            val papersById = remember(savedPapers) { savedPapers.associateBy { it.id } }
            RecentActivityWorkspaceCard(
                recentAttempts = recentSubmittedAttempts,
                papersById = papersById,
                onReviewPaper = onTakeTest
            )
        }
    }

    if (matchingRootFolders.isEmpty() && listedPapers.isEmpty()) {
        item(key = "root_empty_state") {
            val colors = ExamTheme.colors
            val tokens = ExamTheme.tokens
            Card(
                shape = RoundedCornerShape(tokens.cardRadius),
                colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                border = tokens.cardBorderStroke(colors),
                elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = tokens.spacingXs)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.spacingLg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.teal.copy(alpha = 0.12f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = colors.teal,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "No matching examinations found" else "Start Building Your Library",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "Try searching for a different keyword or clear the filter."
                        } else {
                            "Create an exam folder to organize test series, or paste your first MCQ set directly."
                        },
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    if (searchQuery.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onSearchQueryChange("") },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Clear Search", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onCreateNewSet,
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryButtonBg,
                                    contentColor = colors.primaryButtonText
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Set", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onCreateNewFolder,
                                shape = RoundedCornerShape(tokens.controlRadius),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.teal)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Folder", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun buildRootLibraryItemKeys(
    compactHeight: Boolean,
    searchQuery: String,
    isSelectionMode: Boolean,
    savedPapers: List<PaperEntity>,
    rootFolders: List<FolderItem>,
    libraryIndex: LibraryIndexState,
    showAllFoldersExpanded: Boolean,
    folderSortOrder: FolderSortOrder,
    columnsCount: Int,
    dashboardPreferences: DashboardPreferences = DashboardPreferences(),
    hasTodayOverview: Boolean = true,
    hasRecentSets: Boolean = false,
    hasRecentActivity: Boolean = false
): List<String> = buildList {
    if (!compactHeight) add("top_spacer")
    add("folder_header")
    if (searchQuery.isBlank() && dashboardPreferences.showContinueWorking && libraryIndex.suggestedNextPaper != null) {
        add("root_suggested_next")
    }
    if (searchQuery.isBlank() && dashboardPreferences.showStudyOverview && hasTodayOverview) {
        add("root_study_overview")
    }
    if (rootFolders.isNotEmpty() || savedPapers.isNotEmpty() || searchQuery.isNotBlank()) {
        add("root_search_bar")
    }
    if (searchQuery.isBlank() && dashboardPreferences.showQuickActions) add("root_quick_features")
    if (isSelectionMode) add("root_batch_toolbar")

    val matchingRootFolders = rootFolders.filter { rf ->
        searchQuery.isBlank() || rf.name.contains(searchQuery, ignoreCase = true)
    }
    if (matchingRootFolders.isNotEmpty()) {
        val sortedRoots = when (folderSortOrder) {
            FolderSortOrder.DEFAULT -> matchingRootFolders
            FolderSortOrder.A_TO_Z -> matchingRootFolders.sortedBy { it.name.lowercase(Locale.getDefault()) }
            FolderSortOrder.MOST_SETS -> matchingRootFolders.sortedByDescending { libraryIndex.folderTotalCounts[it.id] ?: 0 }
        }
        add("root_folders_header")
        val showCarousel = !showAllFoldersExpanded && searchQuery.isBlank()
        if (showCarousel) {
            add("root_horizontal_carousel")
        } else if (columnsCount > 1) {
            sortedRoots.chunked(columnsCount).forEach { row ->
                add(compositeRowKey(row.map { "root_${it.id}" }))
            }
        } else {
            sortedRoots.forEach { add("root_${it.id}") }
        }
    }

    val listedPapers = if (searchQuery.isNotBlank()) {
        savedPapers.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subject.contains(searchQuery, ignoreCase = true) ||
                it.topic.contains(searchQuery, ignoreCase = true)
        }
    } else {
        savedPapers.filter { it.folderId == null }
    }
    if (listedPapers.isNotEmpty()) {
        add("root_unassigned_header")
        if (columnsCount > 1) {
            listedPapers.chunked(columnsCount).forEach { row ->
                add(compositeRowKey(row.map { "unassigned_${it.id}" }))
            }
        } else {
            listedPapers.forEach { add("unassigned_${it.id}") }
        }
    }
    if (searchQuery.isBlank() && dashboardPreferences.showRecentSets && hasRecentSets) {
        add("root_recent_sets")
    }
    if (searchQuery.isBlank() && dashboardPreferences.showRecentActivity && hasRecentActivity) {
        add("root_recent_activity")
    }
    if (matchingRootFolders.isEmpty() && listedPapers.isEmpty()) {
        add("root_empty_state")
    }
    add("bottom_spacer")
}
