package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PaperEntity
import com.example.data.effectiveCategory
import com.example.model.FolderItem
import com.example.model.PaperCategory
import com.example.ui.MainViewModel
import com.example.ui.components.IosOptionSheetDialog
import com.example.ui.components.IosPickerOption
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.parseHexColorSafe
import com.example.util.ExamNumberGenerator
import java.util.Locale

/**
 * Quick filter chips by examination stage and subject discipline (Step 8).
 */
enum class ExamStageFilter(val label: String) {
    ALL("All"),
    PRELIMS_TIER1("Stage 1 / Screening"),
    MAINS_TIER2("Stage 2 / Written"),
    GS_PAPERS("Core & Humanities"),
    CSAT_APTITUDE("Aptitude & Reasoning"),
    TECHNICAL_OPTIONAL("STEM & Specialist")
}

/**
 * Checks whether a paper matches the selected exam stage filter.
 */
fun matchesStageFilter(paper: PaperEntity, filter: ExamStageFilter, folderPath: String = ""): Boolean {
    if (filter == ExamStageFilter.ALL) return true
    val combined = "${paper.title} ${paper.subject} ${paper.topic} ${paper.exam} $folderPath".lowercase(Locale.getDefault())
    return when (filter) {
        ExamStageFilter.ALL -> true
        ExamStageFilter.PRELIMS_TIER1 -> {
            combined.contains("prelim") || combined.contains("tier 1") || combined.contains("tier-1") ||
            combined.contains("tier i") || combined.contains("stage 1") || combined.contains("stage-1") ||
            combined.contains("cbt 1") || combined.contains("cbt-1") || combined.contains(" pt ") ||
            combined.contains("pt-") || combined.contains("preliminary") || combined.contains("tier1") ||
            combined.contains("paper 1") || combined.contains("paper i") || combined.contains("screening")
        }
        ExamStageFilter.MAINS_TIER2 -> {
            combined.contains("main") || combined.contains("tier 2") || combined.contains("tier-2") ||
            combined.contains("tier ii") || combined.contains("stage 2") || combined.contains("stage-2") ||
            combined.contains("cbt 2") || combined.contains("cbt-2") || combined.contains("tier2") ||
            combined.contains("descriptive") || combined.contains("written") || combined.contains("essay")
        }
        ExamStageFilter.GS_PAPERS -> {
            combined.contains("gs") || combined.contains("general studies") ||
            combined.contains("general knowledge") || combined.contains("gk") ||
            combined.contains("general awareness") || combined.contains("ga") ||
            combined.contains("polity") || combined.contains("history") ||
            combined.contains("geography") || combined.contains("economy") ||
            combined.contains("environment") || combined.contains("humanities") ||
            combined.contains("core") || combined.contains("social") || combined.contains("law")
        }
        ExamStageFilter.CSAT_APTITUDE -> {
            combined.contains("csat") || combined.contains("aptitude") ||
            combined.contains("reasoning") || combined.contains("mental ability") ||
            combined.contains("quant") || combined.contains("english") ||
            combined.contains("comprehension") || combined.contains("verbal") ||
            combined.contains("logic")
        }
        ExamStageFilter.TECHNICAL_OPTIONAL -> {
            combined.contains("technical") || combined.contains("optional") ||
            combined.contains("engineering") || combined.contains("civil") ||
            combined.contains("mechanical") || combined.contains("electrical") ||
            combined.contains("electronics") || combined.contains("computer") ||
            combined.contains("gate") || combined.contains("ese") ||
            combined.contains("je") || combined.contains("ae") ||
            combined.contains("science") || combined.contains("stem") ||
            combined.contains("physics") || combined.contains("chemistry") ||
            combined.contains("biology") || combined.contains("mathematics") ||
            combined.contains("medicine") || combined.contains("specialist")
        }
    }
}

/**
 * Segregation modes for organizing papers inside folders.
 */
enum class PaperSegregationMode(val label: String, val icon: ImageVector) {
    CURATED_SERIES("Test Series", Icons.Default.ViewCarousel),
    ALL("All Sets", Icons.AutoMirrored.Filled.ViewList),
    BY_STAGE("By Stage", Icons.Default.Layers),
    BY_SET_SERIES("By Set Number", Icons.Default.ViewAgenda)
}

/**
 * Dedicated ed-tech / Testbook test series classifications.
 */
enum class ExamTestCategory(
    val label: String,
    val shortBadge: String,
    val icon: ImageVector,
    val primaryColor: Color,
    val lightColor: Color
) {
    ALL("All Categories", "ALL", Icons.AutoMirrored.Filled.ViewList, Color(0xFF0284C7), Color(0xFFE0F2FE)),
    MOCK("Mock Tests (FLT)", "MOCK TEST", Icons.Default.Quiz, Color(0xFF2563EB), Color(0xFFEFF6FF)),
    PYQ("Previous Year Papers", "OFFICIAL PYQ", Icons.Default.History, Color(0xFFD97706), Color(0xFFFEF3C7)),
    SECTIONAL("Sectional Tests", "SECTIONAL", Icons.Default.Category, Color(0xFF059669), Color(0xFFD1FAE5)),
    TOPIC_DRILL("Topic & Speed Drills", "SPEED DRILL", Icons.Default.FlashOn, Color(0xFF7C3AED), Color(0xFFEDE9FE))
}

fun detectPaperTestCategory(paper: PaperEntity): ExamTestCategory {
    val text = "${paper.title} ${paper.topic} ${paper.subject} ${paper.setNumber}".lowercase(Locale.getDefault())
    return when {
        "pyq" in text || "previous year" in text || "official" in text || "2024" in text || "2023" in text || "2022" in text || "2021" in text || "2020" in text -> ExamTestCategory.PYQ
        "mock" in text || "flt" in text || "full length" in text || "model" in text || "all india" in text -> ExamTestCategory.MOCK
        "sectional" in text || "polity" in text || "history" in text || "economy" in text || "geography" in text || "environment" in text || "ecology" in text || "science" in text || "biology" in text -> ExamTestCategory.SECTIONAL
        "drill" in text || "speed" in text || "quiz" in text || "chapter" in text || "topic" in text -> ExamTestCategory.TOPIC_DRILL
        paper.questionCount >= 40 -> ExamTestCategory.MOCK
        else -> ExamTestCategory.SECTIONAL
    }
}

data class TestCategoryBuckets(
    val mocks: List<PaperEntity>,
    val pyqs: List<PaperEntity>,
    val sectionals: List<PaperEntity>,
    val drills: List<PaperEntity>
)

/**
 * Ordering options for child folders and categories (Step 8).
 */
enum class FolderSortOrder(val label: String) {
    DEFAULT("Default"),
    A_TO_Z("A-Z"),
    MOST_SETS("Most Sets")
}

/**
 * Examination folder navigation tabs inspired by reference design.
 */
enum class FolderExamTab(val title: String) {
    MOCKS("Mock Tests"),
    PYPS("PYPs"),
    STUDY_NOTES("Knowledge Sets")
}

private enum class RootFolderExportOption { JSON, TEXT }

private enum class ActiveFolderMenuAction { RENAME, DUPLICATE, RECOLOR, REPARENT, DELETE }

@Composable
fun FolderManagerTab(
    viewModel: MainViewModel,
    onNavigateToMaster: () -> Unit,
    onNavigateToStudent: () -> Unit,
    onNavigateToPrint: () -> Unit = {},
    onCreateNewQuestionSet: (folderId: String?) -> Unit = {},
    isParentOverlayBlocking: Boolean = false,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() },
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val savedPapers by viewModel.savedPapers.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val libraryIndex by viewModel.libraryIndex.collectAsStateWithLifecycle()
    val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
    val vocabularyDecks by viewModel.vocabularyDecks.collectAsStateWithLifecycle()
    val flashcardSrsByNote by viewModel.flashcardSrsByNote.collectAsStateWithLifecycle()
    val currentPaperEntityId by viewModel.currentPaperEntityId.collectAsStateWithLifecycle()
    val lastOpenedPaper by viewModel.lastOpenedPaper.collectAsStateWithLifecycle()
    val currentPaper by viewModel.currentPaper.collectAsStateWithLifecycle()
    val showRootKnowledgeLibrary by viewModel.showRootKnowledgeLibrary.collectAsStateWithLifecycle()
    val selectedKnowledgeCourse by viewModel.selectedKnowledgeCourse.collectAsStateWithLifecycle()
    val selectedKnowledgeSubject by viewModel.selectedKnowledgeSubject.collectAsStateWithLifecycle()
    val knowledgeCoursesMap by viewModel.knowledgeCoursesMap.collectAsStateWithLifecycle()
    val activeKnowledgeReaderNoteId by viewModel.activeKnowledgeReaderNoteId.collectAsStateWithLifecycle()
    val knowledgeEditorDraft by viewModel.knowledgeEditorDraft.collectAsStateWithLifecycle()
    val dashboardPreferences by viewModel.dashboardPreferences.collectAsStateWithLifecycle()
    val allAttempts by viewModel.allAttempts.collectAsStateWithLifecycle()
    val todayStudyAnalytics by viewModel.todayStudyAnalytics.collectAsStateWithLifecycle()
    val dailyGoalMinutes by viewModel.dailyGoalMinutes.collectAsStateWithLifecycle()

    var showCustomizeDashboardDialog by remember { mutableStateOf(false) }

    val recentDashboardPapers = remember(savedPapers) {
        savedPapers.sortedByDescending { it.updatedAt }.take(6)
    }
    val submittedAttemptsSorted = remember(allAttempts) {
        allAttempts.filter { it.isSubmitted }.sortedByDescending { it.submittedAt ?: it.createdAt }
    }
    val recentSubmittedAttempts = remember(submittedAttemptsSorted) {
        submittedAttemptsSorted.take(3)
    }

    // Preserved active folder location state
    val savedActiveFolderId by viewModel.lastActiveFolderId.collectAsStateWithLifecycle()
    var activeFolderId by remember { mutableStateOf(savedActiveFolderId) }

    var selectedFolderTab by rememberSaveable { mutableStateOf(FolderExamTab.MOCKS) }
    var selectedPaperFilter by rememberSaveable { mutableStateOf("All Papers") }
    var showAllFoldersExpanded by rememberSaveable { mutableStateOf(false) }
    var activeQuickFeatureFilter by rememberSaveable { mutableStateOf<QuickFeatureAction?>(null) }
    var notesSearchQuery by rememberSaveable { mutableStateOf("") }

    val navigateToFolder: (String) -> Unit = { targetId ->
        val isSteppingBack = targetId != activeFolderId && (
            targetId == "all" || viewModel.getBreadcrumbPath(activeFolderId).any { it.id == targetId }
        )
        if (isSteppingBack) {
            scrollMemory.markBack("folders:$targetId:${selectedFolderTab.name}")
        } else if (targetId != activeFolderId) {
            scrollMemory.markForwardPrefix("folders:$targetId:")
        }
        activeFolderId = targetId
        viewModel.setLastActiveFolderId(targetId)
    }

    LaunchedEffect(savedActiveFolderId) {
        if (savedActiveFolderId != activeFolderId) {
            activeFolderId = savedActiveFolderId
        }
    }

    LaunchedEffect(folders, savedActiveFolderId) {
        if (savedActiveFolderId != "all" && folders.isNotEmpty() && folders.none { it.id == savedActiveFolderId }) {
            navigateToFolder("all")
        }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var segregationMode by rememberSaveable { mutableStateOf(PaperSegregationMode.CURATED_SERIES) }
    var activeTestCategoryFilter by rememberSaveable { mutableStateOf(ExamTestCategory.ALL) }
    var includeSubfolderPapers by rememberSaveable { mutableStateOf(true) }

    // Selection & Batch Move states
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedPaperIds by remember { mutableStateOf(setOf<Long>()) }
    var showBatchMoveDialog by remember { mutableStateOf(false) }
    var isDeepSearchAcrossAllFolders by rememberSaveable { mutableStateOf(false) }
    var showFolderExportMenu by remember { mutableStateOf(false) }
    var showSelectionExportMenu by remember { mutableStateOf(false) }

    // Step 8: Folder Quick Management states (Rename, Recolor, Reparent, Sort)
    var folderToRename by remember { mutableStateOf<FolderItem?>(null) }
    var renameFolderName by remember { mutableStateOf("") }
    var folderToRecolor by remember { mutableStateOf<FolderItem?>(null) }
    var recolorFolderHex by remember { mutableStateOf("#0284C7") }
    var folderToReparent by remember { mutableStateOf<FolderItem?>(null) }
    var folderToDuplicate by remember { mutableStateOf<FolderItem?>(null) }
    var showActiveFolderMenu by remember { mutableStateOf(false) }
    var activeMenuFolderId by remember { mutableStateOf<String?>(null) }
    var folderSortOrder by rememberSaveable { mutableStateOf(FolderSortOrder.DEFAULT) }
    var showQuickJumpDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val triggerShare: (String, String) -> Unit = remember(context) {
        { data, title ->
            val isJson = data.trimStart().let { it.startsWith("{") || it.startsWith("[") }
            val ext = if (isJson) "json" else "txt"
            val mime = if (isJson) "application/json" else "text/plain"
            val safeBase = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "examset_share" }
            viewModel.shareTextAsFile(
                context = context,
                content = data,
                fileName = "${safeBase}.$ext",
                title = title,
                mimeType = mime
            )
        }
    }

    // Dialog states
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var parentFolderForNew by remember { mutableStateOf<FolderItem?>(null) }
    var newFolderName by remember { mutableStateOf("") }
    var newFolderColor by remember { mutableStateOf("#0284C7") }
    var folderToDelete by remember { mutableStateOf<FolderItem?>(null) }
    var paperToAssignFolder by remember { mutableStateOf<PaperEntity?>(null) }

    // Folder navigation & dialog dismissal BackHandler (respects higher-priority Home overlays/Drawer)
    BackHandler(
        enabled = !isParentOverlayBlocking &&
                !showRootKnowledgeLibrary &&
                activeQuickFeatureFilter == null &&
                (isSelectionMode ||
                paperToAssignFolder != null ||
                showBatchMoveDialog ||
                folderToRename != null ||
                folderToRecolor != null ||
                folderToReparent != null ||
                folderToDuplicate != null ||
                showNewFolderDialog ||
                showQuickJumpDialog ||
                activeFolderId != "all")
    ) {
        when {
            showBatchMoveDialog -> showBatchMoveDialog = false
            paperToAssignFolder != null -> paperToAssignFolder = null
            folderToRename != null -> folderToRename = null
            folderToRecolor != null -> folderToRecolor = null
            folderToReparent != null -> folderToReparent = null
            folderToDuplicate != null -> folderToDuplicate = null
            showNewFolderDialog -> showNewFolderDialog = false
            showQuickJumpDialog -> showQuickJumpDialog = false
            isSelectionMode -> {
                isSelectionMode = false
                selectedPaperIds = emptySet()
            }
            activeFolderId != "all" -> {
                val curr = folders.find { it.id == activeFolderId }
                navigateToFolder(curr?.parentId ?: "all")
            }
        }
    }

    // Current active folder object (if inside a folder)
    val currentFolder = remember(activeFolderId, folders) {
        if (activeFolderId == "all") null else folders.find { it.id == activeFolderId }
    }

    // Breadcrumb path from root down to active folder
    val breadcrumbPath = remember(activeFolderId, folders) {
        viewModel.getBreadcrumbPath(activeFolderId)
    }

    // Immediate child subfolders for current view
    val immediateSubfoldersRaw = remember(activeFolderId, folders) {
        if (activeFolderId == "all") {
            folders.filter { it.parentId == null }
        } else {
            folders.filter { it.parentId == activeFolderId }
        }
    }

    // Sorted subfolders according to selected FolderSortOrder
    val immediateSubfolders = remember(immediateSubfoldersRaw, folderSortOrder, savedPapers) {
        when (folderSortOrder) {
            FolderSortOrder.DEFAULT -> immediateSubfoldersRaw
            FolderSortOrder.A_TO_Z -> immediateSubfoldersRaw.sortedBy { it.name.lowercase(Locale.getDefault()) }
            FolderSortOrder.MOST_SETS -> immediateSubfoldersRaw.sortedByDescending { sub ->
                savedPapers.count { p ->
                    p.folderId == sub.id ||
                    p.subject.equals(sub.name, ignoreCase = true) ||
                    p.topic.contains(sub.name, ignoreCase = true)
                }
            }
        }
    }

    // All descendant folder IDs for recursive matching (used for statistics and counting)
    val descendantIds = remember(activeFolderId, folders) {
        if (activeFolderId == "all") emptySet()
        else viewModel.getAllDescendantFolderIds(activeFolderId)
    }

    // Detected papers list for dynamic Paper-1 / Paper-2 selector
    val detectedPapersList = remember(activeFolderId, currentFolder, immediateSubfoldersRaw, savedPapers, descendantIds) {
        if (activeFolderId == "all" || currentFolder == null) {
            emptyList()
        } else {
            val allFolderIds = descendantIds + activeFolderId
            val subtreePapers = savedPapers.filter { it.folderId in allFolderIds }
            val combinedText = (currentFolder.name + " " +
                    immediateSubfoldersRaw.joinToString(" ") { it.name } + " " +
                    subtreePapers.joinToString(" ") { "${it.title} ${it.setNumber}" }).lowercase(Locale.getDefault())

            val hasPaper1 = "paper 1" in combinedText || "paper-1" in combinedText || "paper 01" in combinedText || "paper i" in combinedText || "tier 1" in combinedText || "tier-1" in combinedText || "tier i" in combinedText
            val hasPaper2 = "paper 2" in combinedText || "paper-2" in combinedText || "paper 02" in combinedText || "paper ii" in combinedText || "tier 2" in combinedText || "tier-2" in combinedText || "tier ii" in combinedText

            if (hasPaper1 || hasPaper2) {
                listOf("All Papers", "Paper - 1", "Paper - 2")
            } else {
                emptyList()
            }
        }
    }

    val rootFolders = remember(folders) {
        folders.filter { it.parentId == null }
    }

    // Subfolder tab matching: in PYPs show previous year subfolders, in Mocks show mock subfolders, in Notes show notes.
    // If no subfolders match the tab keyword, show all immediate subfolders so user never loses access.
    val visibleSubfolders = remember(immediateSubfolders, selectedFolderTab, activeFolderId, searchQuery) {
        if (activeFolderId == "all") {
            if (searchQuery.isBlank()) immediateSubfolders
            else immediateSubfolders.filter { it.name.contains(searchQuery, ignoreCase = true) }
        } else {
            val queryFiltered = if (searchQuery.isBlank()) immediateSubfolders
            else immediateSubfolders.filter { it.name.contains(searchQuery, ignoreCase = true) }

            val tabFiltered = queryFiltered.filter { sub ->
                val name = sub.name.lowercase(Locale.getDefault())
                when (selectedFolderTab) {
                    FolderExamTab.MOCKS -> "mock" in name || "full" in name || "subject" in name || "chapter" in name || "sectional" in name || "drill" in name || "topic" in name || ("test" in name && "pyp" !in name && "previous" !in name && "pyq" !in name)
                    FolderExamTab.PYPS -> "pyp" in name || "pyq" in name || "previous" in name || "official" in name || "year" in name || "202" in name || "201" in name || "similar" in name
                    FolderExamTab.STUDY_NOTES -> "note" in name || "study" in name || "material" in name || "doc" in name || "theory" in name
                }
            }
            if (tabFiltered.isNotEmpty()) tabFiltered else queryFiltered
        }
    }

    // Filtered papers matching unified search query, paper selector, and strict folder hierarchy
    val filteredPapers = remember(savedPapers, folders, activeFolderId, searchQuery, isDeepSearchAcrossAllFolders, selectedFolderTab, selectedPaperFilter) {
        savedPapers.filter { paper ->
            val folderPath = paper.folderId?.let { viewModel.getFullFolderPath(it) } ?: ""

            val matchesSearch = searchQuery.isBlank() ||
                    paper.title.contains(searchQuery, ignoreCase = true) ||
                    paper.subject.contains(searchQuery, ignoreCase = true) ||
                    paper.topic.contains(searchQuery, ignoreCase = true) ||
                    paper.setNumber.contains(searchQuery, ignoreCase = true) ||
                    folderPath.contains(searchQuery, ignoreCase = true)

            val matchesFolder = if (isDeepSearchAcrossAllFolders && searchQuery.isNotBlank()) {
                true
            } else if (activeFolderId == "all") {
                if (searchQuery.isNotBlank()) true
                else paper.folderId == null
            } else {
                // STRICT IMMEDIATE CONTAINMENT:
                // Only display test sets directly contained within this folder.
                // Do not display test sets stored inside nested subfolders.
                paper.folderId == activeFolderId
            }

            val matchesPaperSelector = if (selectedPaperFilter == "All Papers" || activeFolderId == "all") {
                true
            } else {
                val pText = "${paper.title} ${paper.subject} ${paper.topic} ${paper.setNumber}".lowercase(Locale.getDefault())
                when (selectedPaperFilter) {
                    "Paper - 1" -> "paper 1" in pText || "paper-1" in pText || "paper 01" in pText || "paper i" in pText || "tier 1" in pText || "tier-1" in pText || "tier i" in pText
                    "Paper - 2" -> "paper 2" in pText || "paper-2" in pText || "paper 02" in pText || "paper ii" in pText || "tier 2" in pText || "tier-2" in pText || "tier ii" in pText
                    else -> true
                }
            }

            val matchesTab = if (activeFolderId == "all" || searchQuery.isNotBlank()) {
                true
            } else {
                val eff = paper.effectiveCategory()
                when (selectedFolderTab) {
                    FolderExamTab.MOCKS -> eff == PaperCategory.MOCK_TEST || eff == PaperCategory.SECTIONAL || (eff == PaperCategory.AUTO && paper.questionCount > 0)
                    FolderExamTab.PYPS -> eff == PaperCategory.PYQ
                    FolderExamTab.STUDY_NOTES -> eff == PaperCategory.STUDY_NOTES
                }
            }

            matchesSearch && matchesFolder && matchesPaperSelector && matchesTab
        }
    }

    // Helper for natural numerical sorting of numbered sets (e.g. Set 1, Set 2, Set 10)
    val sortedFilteredPapers = remember(filteredPapers) {
        filteredPapers.sortedWith(
            compareBy<PaperEntity> { p ->
                val numInSet = Regex("\\d+").find(p.setNumber)?.value?.toIntOrNull()
                if (numInSet != null) numInSet
                else {
                    val numInTitle = Regex("(?:Set|Paper|Mock|Test|PYP|Part|#)\\s*(\\d+)", RegexOption.IGNORE_CASE).find(p.title)?.groupValues?.get(1)?.toIntOrNull()
                    numInTitle ?: Int.MAX_VALUE
                }
            }.thenByDescending { it.updatedAt }
        )
    }

    val folderNotes = remember(studyNotes, activeFolderId, descendantIds) {
        if (activeFolderId == "all") studyNotes
        else {
            val allFolderIds = descendantIds + activeFolderId
            studyNotes.filter { it.folderId in allFolderIds }
        }
    }

    val suggestedFolderPaper = remember(sortedFilteredPapers, libraryIndex, activeFolderId, selectedFolderTab) {
        if (activeFolderId == "all" || selectedFolderTab == FolderExamTab.STUDY_NOTES) null
        else sortedFilteredPapers.firstOrNull { it.id in libraryIndex.inProgressPaperIds }
            ?: sortedFilteredPapers.firstOrNull {
                it.id !in libraryIndex.completedPaperIds && it.effectiveCategory() != PaperCategory.STUDY_NOTES
            }
    }

    val openTestForPaper: (PaperEntity) -> Unit = { paper ->
        val isCompleted = paper.id in libraryIndex.completedPaperIds
        val isInProgress = paper.id in libraryIndex.inProgressPaperIds
        when {
            isCompleted -> viewModel.reviewCompletedPaperAttempt(paper)
            isInProgress -> viewModel.loadSavedPaper(paper) { viewModel.resumeExam() }
            else -> viewModel.loadSavedPaper(paper) { viewModel.startExam() }
        }
        onNavigateToStudent()
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val isExpandedTwoPane = maxWidth >= 840.dp
        val isCompactHeightLandscape = maxWidth >= 600.dp && maxHeight < 500.dp
        val outerColumnsCount = if (maxWidth >= 600.dp) 2 else 1

        val renderMainFolderWorkspace: @Composable (Modifier, Int, Boolean) -> Unit = { workspaceModifier, columnsCount, compactHeight ->
            val workspaceRouteKey = "folders:$activeFolderId:${selectedFolderTab.name}"
            val workspaceFilterSig = "$searchQuery|$selectedPaperFilter|$showAllFoldersExpanded|${folderSortOrder.name}|$isDeepSearchAcrossAllFolders"
            val workspaceItemKeys = remember(
                activeFolderId,
                compactHeight,
                searchQuery,
                isSelectionMode,
                savedPapers,
                rootFolders,
                libraryIndex,
                showAllFoldersExpanded,
                folderSortOrder,
                visibleSubfolders,
                sortedFilteredPapers,
                suggestedFolderPaper,
                selectedFolderTab,
                columnsCount,
                dashboardPreferences,
                recentDashboardPapers,
                recentSubmittedAttempts
            ) {
                if (activeFolderId == "all") {
                    buildRootLibraryItemKeys(
                        compactHeight = compactHeight,
                        searchQuery = searchQuery,
                        isSelectionMode = isSelectionMode,
                        savedPapers = savedPapers,
                        rootFolders = rootFolders,
                        libraryIndex = libraryIndex,
                        showAllFoldersExpanded = showAllFoldersExpanded,
                        folderSortOrder = folderSortOrder,
                        columnsCount = columnsCount,
                        dashboardPreferences = dashboardPreferences,
                        hasTodayOverview = true,
                        hasRecentSets = recentDashboardPapers.isNotEmpty(),
                        hasRecentActivity = recentSubmittedAttempts.isNotEmpty()
                    )
                } else {
                    buildFolderDetailItemKeys(
                        compactHeight = compactHeight,
                        suggestedFolderPaper = suggestedFolderPaper,
                        isSelectionMode = isSelectionMode,
                        visibleSubfolders = visibleSubfolders,
                        sortedFilteredPapers = sortedFilteredPapers,
                        hideEmptyState = selectedFolderTab == FolderExamTab.STUDY_NOTES,
                        showStudyNotesSection = selectedFolderTab == FolderExamTab.STUDY_NOTES,
                        columnsCount = columnsCount
                    )
                }
            }
            val workspaceListState = rememberRouteLazyListState(
                memory = scrollMemory,
                routeKey = workspaceRouteKey,
                itemKeys = workspaceItemKeys,
                filterSignature = workspaceFilterSig
            )

            val tokens = ExamTheme.tokens
            LazyColumn(
                state = workspaceListState,
                modifier = workspaceModifier
                    .fillMaxSize()
                    .padding(horizontal = if (columnsCount > 1) tokens.spacingLg else tokens.cardPaddingHorizontal),
                contentPadding = PaddingValues(top = if (compactHeight) 2.dp else tokens.spacingXs, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactHeight) tokens.spacingSm else tokens.spacingMd)
            ) {
                if (!compactHeight) {
                    item(key = "top_spacer") { Spacer(modifier = Modifier.height(2.dp)) }
                }

                // Contextual Top Action Header (Root vs Inside Folder)
                item(key = "folder_header") {
                    if (activeFolderId == "all") {
                        // Root Examination Library Header
                        Card(
                            shape = RoundedCornerShape(tokens.cardRadius),
                            colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                            border = tokens.cardBorderStroke(colors)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = tokens.cardPaddingHorizontal,
                                        vertical = if (compactHeight) tokens.spacingSm else tokens.cardPaddingVertical
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.teal.copy(alpha = 0.12f),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.School,
                                                    contentDescription = null,
                                                    tint = colors.teal,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Examination Folders",
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.inkBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val rootCount = immediateSubfoldersRaw.size
                                            val totalUniquePapers = savedPapers.distinctBy { it.id }.size
                                            Text(
                                                text = "$rootCount Series • $totalUniquePapers Sets",
                                                fontSize = 11.5.sp,
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (!dashboardPreferences.showStudyOverview) {
                                            IconButton(
                                                onClick = { showCustomizeDashboardDialog = true },
                                                modifier = Modifier.size(tokens.minTouchTarget)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DashboardCustomize,
                                                    contentDescription = "Customize Dashboard",
                                                    tint = colors.inkMuted,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        if (!isExpandedTwoPane && folders.isNotEmpty()) {
                                            IconButton(
                                                onClick = { showQuickJumpDialog = true },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Layers,
                                                    contentDescription = "Quick Jump Tree",
                                                    tint = colors.teal,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }

                                        if (savedPapers.isNotEmpty()) {
                                            Box {
                                                IconButton(
                                                    onClick = { showFolderExportMenu = true },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Share,
                                                        contentDescription = "Export Library",
                                                        tint = colors.inkBold,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = showFolderExportMenu,
                                                    onDismissRequest = { showFolderExportMenu = false }
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text("Backup All Sets (JSON)") },
                                                        leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                                        onClick = {
                                                            showFolderExportMenu = false
                                                            viewModel.shareAllPapersAsJsonFile(
                                                                context = context,
                                                                customTitle = "ExamSet Library Backup (${savedPapers.size} Sets)"
                                                            )
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Export All Sets (Text)") },
                                                        leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                                        onClick = {
                                                            showFolderExportMenu = false
                                                            viewModel.shareAllPapersAsTextFile(
                                                                context = context,
                                                                customTitle = "ExamSet Library Summary (${savedPapers.size} Sets)"
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                parentFolderForNew = null
                                                newFolderName = ""
                                                showNewFolderDialog = true
                                            },
                                            shape = RoundedCornerShape(tokens.controlRadius),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.primaryButtonBg,
                                                contentColor = colors.primaryButtonText
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("header_new_folder_button")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.primaryButtonText)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Folder",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                color = colors.primaryButtonText
                                            )
                                        }
                                    }
                                }

                                if (savedPapers.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = {
                                                isSelectionMode = !isSelectionMode
                                                if (!isSelectionMode) selectedPaperIds = emptySet()
                                            },
                                            shape = RoundedCornerShape(tokens.controlRadius),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isSelectionMode) colors.teal else colors.surfaceVariant,
                                                contentColor = if (isSelectionMode) com.example.ui.theme.contrastOn(colors.teal) else colors.inkBold
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSelectionMode) Icons.Default.Check else Icons.Default.Checklist,
                                                contentDescription = "Select Sets",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isSelectionMode) "Done Selecting" else "Select Sets",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Inside Examination Folder Header
                        val totalRecursiveSets = libraryIndex.folderTotalCounts[activeFolderId] ?: 0
                        val completedRecursiveSets = libraryIndex.folderCompletedCounts[activeFolderId] ?: 0
                        val folderNotesCount = libraryIndex.folderNotesCounts[activeFolderId] ?: folderNotes.size

                        Card(
                            shape = RoundedCornerShape(tokens.cardRadius),
                            colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                            elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors)),
                            border = tokens.cardBorderStroke(colors)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = tokens.cardPaddingHorizontal,
                                        vertical = if (compactHeight) tokens.spacingSm else tokens.cardPaddingVertical
                                    )
                            ) {
                                // Row 1: Back Navigation + Folder Name & Emblem Badge
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val parent = currentFolder?.parentId ?: "all"
                                                navigateToFolder(parent)
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = colors.inkBold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(4.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = currentFolder?.name ?: "Exam Folder",
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.inkBold,
                                                lineHeight = 22.sp
                                            )

                                            Spacer(modifier = Modifier.height(4.dp))

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.horizontalScroll(rememberScrollState())
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = colors.primaryButtonBg,
                                                    contentColor = colors.primaryButtonText
                                                ) {
                                                    Text(
                                                        text = "$totalRecursiveSets Total Tests",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }

                                                if (completedRecursiveSets > 0) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = colors.badgeSuccessBg
                                                    ) {
                                                        Text(
                                                            text = "$completedRecursiveSets Completed",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = colors.badgeSuccessText,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }

                                                if (folderNotesCount > 0) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = colors.tealLight
                                                    ) {
                                                        Text(
                                                            text = "$folderNotesCount Study Notes",
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.tealDark,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))

                                            val parentLabel = if (breadcrumbPath.size > 1) {
                                                breadcrumbPath.dropLast(1).joinToString(" > ") { it.name }
                                            } else {
                                                "Root Folder"
                                            }
                                            Text(
                                                text = "$parentLabel • Offline Question & Notes Library",
                                                fontSize = 11.5.sp,
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Emblem Badge Box
                                    val folderColor = currentFolder?.let { parseHexColorSafe(it.color) } ?: colors.teal
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = folderColor.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, folderColor.copy(alpha = 0.35f)),
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.School,
                                                contentDescription = null,
                                                tint = folderColor,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }

                                // Visible highlighted pill selector for Paper 1 / Paper 2
                                if (detectedPapersList.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        detectedPapersList.forEach { option ->
                                            val isChosen = selectedPaperFilter == option
                                            FilterChip(
                                                selected = isChosen,
                                                onClick = { selectedPaperFilter = option },
                                                label = {
                                                    Text(
                                                        text = option,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = colors.navyBanner,
                                                    selectedLabelColor = colors.navyBannerText
                                                )
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Navigation Tabs: Mock Tests, PYPs, Knowledge Sets
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FolderExamTab.values().forEach { tab ->
                                        val isTabSelected = selectedFolderTab == tab
                                        val tabLabel = if (tab == FolderExamTab.STUDY_NOTES && folderNotes.isNotEmpty()) {
                                            "${tab.title} (${folderNotes.size})"
                                        } else tab.title
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .widthIn(min = 104.dp)
                                                .heightIn(min = 48.dp)
                                                .clickable { selectedFolderTab = tab }
                                                .padding(vertical = 8.dp, horizontal = 12.dp)
                                        ) {
                                            Text(
                                                text = tabLabel,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isTabSelected) colors.tealDark else colors.inkMuted,
                                                maxLines = 1,
                                                softWrap = false,
                                                textAlign = TextAlign.Center,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            if (isTabSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(44.dp)
                                                        .height(3.dp)
                                                        .background(colors.teal, RoundedCornerShape(2.dp))
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.height(3.dp))
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Actions Row: Add Sub-Folder, Add Set, Folder Actions Menu
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = {
                                                parentFolderForNew = currentFolder
                                                newFolderName = ""
                                                showNewFolderDialog = true
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.surfaceVariant,
                                                contentColor = colors.inkBold
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .widthIn(min = 124.dp)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.teal)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Sub-Folder",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.inkBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                textAlign = TextAlign.Center
                                            )
                                        }

                                        Button(
                                            onClick = { onCreateNewQuestionSet(activeFolderId) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.primaryButtonBg,
                                                contentColor = colors.primaryButtonText
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .widthIn(min = 128.dp)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.primaryButtonText)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "New Test Set",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.primaryButtonText,
                                                maxLines = 1,
                                                softWrap = false,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }

                                    // Folder More Actions
                                    Box {
                                        IconButton(
                                            onClick = { showActiveFolderMenu = true },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MoreVert,
                                                contentDescription = "Folder Actions",
                                                tint = colors.inkBold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showActiveFolderMenu,
                                            onDismissRequest = { showActiveFolderMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Rename Folder") },
                                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                onClick = {
                                                    showActiveFolderMenu = false
                                                    folderToRename = currentFolder
                                                    renameFolderName = currentFolder?.name.orEmpty()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Duplicate Folder") },
                                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                onClick = {
                                                    showActiveFolderMenu = false
                                                    folderToDuplicate = currentFolder
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Change Color") },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .background(parseHexColorSafe(currentFolder?.color ?: "#0284C7"), CircleShape)
                                                    )
                                                },
                                                onClick = {
                                                    showActiveFolderMenu = false
                                                    folderToRecolor = currentFolder
                                                    recolorFolderHex = currentFolder?.color ?: "#0284C7"
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Move (Change Parent)") },
                                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                onClick = {
                                                    showActiveFolderMenu = false
                                                    folderToReparent = currentFolder
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Delete Folder", color = colors.red) },
                                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp)) },
                                                onClick = {
                                                    showActiveFolderMenu = false
                                                    folderToDelete = currentFolder
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeFolderId == "all") {
                    renderRootExaminationLibrary(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        isSelectionMode = isSelectionMode,
                        selectedPaperIds = selectedPaperIds,
                        onToggleSelect = { pid ->
                            selectedPaperIds = if (pid in selectedPaperIds) selectedPaperIds - pid else selectedPaperIds + pid
                        },
                        savedPapers = savedPapers,
                        rootFolders = rootFolders,
                        libraryIndex = libraryIndex,
                        totalNotesCount = studyNotes.size,
                        totalVocabWordsCount = vocabularyDecks.sumOf { it.entries.size },
                        dashboardPreferences = dashboardPreferences,
                        recentPapers = recentDashboardPapers,
                        recentSubmittedAttempts = recentSubmittedAttempts,
                        submittedAttemptsCount = submittedAttemptsSorted.size,
                        todayAnalytics = todayStudyAnalytics,
                        todayTestSecondsFlow = viewModel.todayTestSeconds,
                        dailyGoalMinutes = dailyGoalMinutes,
                        onOpenStudyAnalytics = { viewModel.openStudyPlanner() },
                        onOpenCustomizeDashboard = { showCustomizeDashboardDialog = true },
                        showAllFoldersExpanded = showAllFoldersExpanded,
                        onToggleShowAllFolders = { showAllFoldersExpanded = !showAllFoldersExpanded },
                        onQuickFeatureClick = { action ->
                            when (action) {
                                QuickFeatureAction.STUDY_NOTES -> viewModel.openRootKnowledgeLibrary()
                                QuickFeatureAction.VOCABULARY -> viewModel.openVocabularyHub()
                                QuickFeatureAction.PRINTABLE_PDFS -> {
                                    val targetPaper = savedPapers.firstOrNull { it.id == currentPaperEntityId } ?: savedPapers.firstOrNull()
                                    if (currentPaper == null && targetPaper != null) {
                                        viewModel.loadSavedPaper(targetPaper) { onNavigateToPrint() }
                                    } else {
                                        onNavigateToPrint()
                                    }
                                }
                                else -> activeQuickFeatureFilter = action
                            }
                        },
                        folderSortOrder = folderSortOrder,
                        onSortOrderToggle = {
                            folderSortOrder = when (folderSortOrder) {
                                FolderSortOrder.DEFAULT -> FolderSortOrder.A_TO_Z
                                FolderSortOrder.A_TO_Z -> FolderSortOrder.MOST_SETS
                                FolderSortOrder.MOST_SETS -> FolderSortOrder.DEFAULT
                            }
                        },
                        onOpenFolder = { navigateToFolder(it) },
                        onRenameFolder = { folder ->
                            folderToRename = folder
                            renameFolderName = folder.name
                        },
                        onDuplicateFolder = { folder ->
                            folderToDuplicate = folder
                        },
                        onRecolorFolder = { folder ->
                            folderToRecolor = folder
                            recolorFolderHex = folder.color
                        },
                        onDeleteFolder = { folder ->
                            folderToDelete = folder
                        },
                        onCreateNewFolder = {
                            parentFolderForNew = null
                            newFolderName = ""
                            showNewFolderDialog = true
                        },
                        onCreateNewSet = { onCreateNewQuestionSet(null) },
                        onOpenMaster = { paper ->
                            viewModel.loadSavedPaper(paper)
                            onNavigateToMaster()
                        },
                        onTakeTest = openTestForPaper,
                        onAssignFolder = { paper ->
                            paperToAssignFolder = paper
                        },
                        onChangeCategory = { paper, cat ->
                            viewModel.updatePaperCategory(paper.id, cat)
                        },
                        onExportPaper = { paper ->
                            val json = viewModel.exportSinglePaperAsJson(paper)
                            triggerShare(json, "${paper.title} - ${ExamNumberGenerator.formatSetDisplayLabel(paper.setNumber)}")
                        },
                        onDeletePaper = { paper ->
                            viewModel.deleteSavedPaper(paper)
                        },
                        currentPaperEntityId = currentPaperEntityId,
                        onBatchCategory = { cat ->
                            viewModel.batchUpdatePaperCategory(selectedPaperIds, cat)
                        },
                        onBatchExport = {
                            val json = viewModel.exportSelectedPapersAsJson(selectedPaperIds)
                            if (!json.isNullOrBlank()) {
                                triggerShare(json, "Exam Package (${selectedPaperIds.size} Sets)")
                            }
                        },
                        onBatchMove = { showBatchMoveDialog = true },
                        onSelectAll = {
                            selectedPaperIds = if (selectedPaperIds.size == savedPapers.size) emptySet() else savedPapers.map { it.id }.toSet()
                        },
                        columnsCount = columnsCount
                    )
                } else {
                    renderFolderDetailContents(
                        breadcrumbPath = breadcrumbPath,
                        onNavigateToFolder = { navigateToFolder(it) },
                        onShowQuickJump = { showQuickJumpDialog = true },
                        showQuickJumpDialog = showQuickJumpDialog,
                        isSelectionMode = isSelectionMode,
                        selectedPaperIds = selectedPaperIds,
                        onToggleSelect = { pid ->
                            selectedPaperIds = if (pid in selectedPaperIds) selectedPaperIds - pid else selectedPaperIds + pid
                        },
                        visibleSubfolders = visibleSubfolders,
                        libraryIndex = libraryIndex,
                        sortedFilteredPapers = sortedFilteredPapers,
                        suggestedFolderPaper = suggestedFolderPaper,
                        currentPaperEntityId = currentPaperEntityId,
                        onOpenMaster = { paper ->
                            viewModel.loadSavedPaper(paper)
                            onNavigateToMaster()
                        },
                        onTakeTest = openTestForPaper,
                        onAssignFolder = { paper ->
                            paperToAssignFolder = paper
                        },
                        onChangeCategory = { paper, cat ->
                            viewModel.updatePaperCategory(paper.id, cat)
                        },
                        onExportPaper = { paper ->
                            val json = viewModel.exportSinglePaperAsJson(paper)
                            triggerShare(json, "${paper.title} - ${ExamNumberGenerator.formatSetDisplayLabel(paper.setNumber)}")
                        },
                        onDeletePaper = { paper ->
                            viewModel.deleteSavedPaper(paper)
                        },
                        onAddSubFolder = {
                            parentFolderForNew = currentFolder
                            newFolderName = ""
                            showNewFolderDialog = true
                        },
                        onCreateNewTestSet = {
                            onCreateNewQuestionSet(activeFolderId)
                        },
                        onBatchCategory = { cat ->
                            viewModel.batchUpdatePaperCategory(selectedPaperIds, cat)
                        },
                        onBatchExport = {
                            val json = viewModel.exportSelectedPapersAsJson(selectedPaperIds)
                            if (!json.isNullOrBlank()) {
                                triggerShare(json, "Exam Package (${selectedPaperIds.size} Sets)")
                            }
                        },
                        onBatchMove = { showBatchMoveDialog = true },
                        onSelectAll = {
                            selectedPaperIds = if (selectedPaperIds.size == sortedFilteredPapers.size) emptySet() else sortedFilteredPapers.map { it.id }.toSet()
                        },
                        hideEmptyState = selectedFolderTab == FolderExamTab.STUDY_NOTES,
                        columnsCount = columnsCount,
                        showQuickJumpButton = !isExpandedTwoPane
                    )

                    if (selectedFolderTab == FolderExamTab.STUDY_NOTES) {
                        item(key = "folder_study_notes_section") {
                            val linkedPaperTitles = remember(savedPapers) { savedPapers.associate { it.id to it.title } }
                            KnowledgeCourseBrowser(
                                notes = folderNotes,
                                folders = folders,
                                registeredCoursesMap = knowledgeCoursesMap,
                                selectedCourse = selectedKnowledgeCourse,
                                selectedSubject = selectedKnowledgeSubject,
                                onSelectCourse = { viewModel.selectKnowledgeCourse(it) },
                                onSelectSubject = { viewModel.selectKnowledgeSubject(it) },
                                onCreateCourse = { name -> viewModel.createKnowledgeCourse(name) },
                                onAddSubjectToCourse = { courseName, subjectName ->
                                    viewModel.addSubjectToKnowledgeCourse(courseName, subjectName)
                                },
                                onRenameCourse = { oldName, newName -> viewModel.renameKnowledgeCourse(oldName, newName) },
                                onRenameSubject = { courseName, oldSub, newSub ->
                                    viewModel.renameKnowledgeSubject(courseName, oldSub, newSub)
                                },
                                onAssignNoteCourseSubject = { noteId, courseName, subjectName ->
                                    viewModel.assignNoteCourseAndSubject(noteId, courseName, subjectName)
                                },
                                searchQuery = notesSearchQuery,
                                onSearchQueryChange = { notesSearchQuery = it },
                                onAddKnowledgeSet = { cName, sName ->
                                    viewModel.openKnowledgeEditor(
                                        note = null,
                                        defaultFolderId = if (activeFolderId == "all") null else activeFolderId,
                                        defaultCourse = cName.ifBlank { viewModel.resolveRootFolderName(activeFolderId) },
                                        defaultSubject = sName.ifBlank { currentFolder?.name ?: "" }
                                    )
                                },
                                onOpenNote = { note -> viewModel.openKnowledgeReader(note.id) },
                                onEditNote = { note ->
                                    viewModel.openKnowledgeEditor(
                                        note = note,
                                        defaultFolderId = note.folderId,
                                        defaultCourse = note.course,
                                        defaultSubject = note.subject
                                    )
                                },
                                onDeleteNote = { note -> viewModel.deleteStudyNote(note) },
                                linkedPaperTitles = linkedPaperTitles,
                                flashcardSrsByNote = flashcardSrsByNote,
                                onCompileCourseActiveRecall = { cName, sName ->
                                    val targetFId = if (activeFolderId == "all") null else activeFolderId
                                    val targetSub = sName.ifBlank { currentFolder?.name.orEmpty() }
                                    viewModel.compileActiveRecallSetForSubjectOrFolder(
                                        folderId = targetFId,
                                        subjectName = targetSub,
                                        courseName = cName
                                    )
                                },
                                isParentOverlayBlocking = isParentOverlayBlocking || showRootKnowledgeLibrary || activeKnowledgeReaderNoteId != null || knowledgeEditorDraft != null
                            )
                        }
                    }
                }

                item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }

        if (isExpandedTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                FolderSidebarTreePane(
                    activeFolderId = activeFolderId,
                    folders = folders,
                    totalPapersCount = savedPapers.size,
                    libraryIndex = libraryIndex,
                    onSelectFolder = { navigateToFolder(it) },
                    onCreateFolder = { parent ->
                        parentFolderForNew = parent
                        newFolderName = ""
                        showNewFolderDialog = true
                    },
                    scrollMemory = scrollMemory,
                    modifier = Modifier
                        .width(308.dp)
                        .fillMaxHeight()
                )
                VerticalDivider(color = colors.border, thickness = 0.8.dp)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val detailColumns = if (maxWidth >= 560.dp) 2 else 1
                    renderMainFolderWorkspace(Modifier, detailColumns, isCompactHeightLandscape)
                }
            }
        } else {
            renderMainFolderWorkspace(Modifier, outerColumnsCount, isCompactHeightLandscape)
        }
    }

    if (showNewFolderDialog) {
        CreateFolderDialog(
            parentFolderForNew = parentFolderForNew,
            newFolderName = newFolderName,
            onNewFolderNameChange = { newFolderName = it },
            newFolderColor = newFolderColor,
            onNewFolderColorChange = { newFolderColor = it },
            onCreate = { createdName ->
                val created = viewModel.createFolder(
                    name = createdName,
                    color = newFolderColor,
                    parentId = parentFolderForNew?.id
                )
                val pendingPaper = paperToAssignFolder
                if (created != null && pendingPaper != null) {
                    val fullPath = viewModel.getFullFolderPath(created.id)
                    viewModel.assignPaperToFolder(pendingPaper, created.id, fullPath)
                    paperToAssignFolder = null
                }
                newFolderName = ""
                showNewFolderDialog = false
            },
            onDismiss = { showNewFolderDialog = false }
        )
    }

    folderToDelete?.let { target ->
        DeleteFolderConfirmDialog(
            target = target,
            onConfirmDelete = {
                if (activeFolderId == target.id) {
                    navigateToFolder(target.parentId ?: "all")
                }
                viewModel.deleteFolder(target.id)
                folderToDelete = null
            },
            onDismiss = { folderToDelete = null }
        )
    }

    paperToAssignFolder?.let { targetPaper ->
        AssignFolderTreeDialog(
            targetPaper = targetPaper,
            folders = folders,
            onAssign = { folderId, displayPath ->
                viewModel.assignPaperToFolder(targetPaper, folderId, displayPath)
                paperToAssignFolder = null
            },
            onCreateNewFolder = { parent ->
                parentFolderForNew = parent
                showNewFolderDialog = true
            },
            onDismiss = { paperToAssignFolder = null }
        )
    }

    if (showBatchMoveDialog && selectedPaperIds.isNotEmpty()) {
        AssignFolderTreeDialog(
            targetPaper = null,
            batchCount = selectedPaperIds.size,
            folders = folders,
            onAssign = { folderId, displayPath ->
                viewModel.movePapersToFolder(selectedPaperIds, folderId, displayPath)
                selectedPaperIds = emptySet()
                isSelectionMode = false
                showBatchMoveDialog = false
            },
            onCreateNewFolder = { parent ->
                parentFolderForNew = parent
                showNewFolderDialog = true
            },
            onDismiss = { showBatchMoveDialog = false }
        )
    }

    folderToRename?.let { target ->
        RenameFolderDialog(
            target = target,
            renameFolderName = renameFolderName,
            onRenameFolderNameChange = { renameFolderName = it },
            onConfirmRename = { trimmedName ->
                viewModel.renameFolder(target.id, trimmedName)
                folderToRename = null
            },
            onDismiss = { folderToRename = null }
        )
    }

    folderToRecolor?.let { target ->
        RecolorFolderDialog(
            target = target,
            recolorFolderHex = recolorFolderHex,
            onRecolorFolderHexChange = { recolorFolderHex = it },
            onApplyColor = {
                viewModel.recolorFolder(target.id, recolorFolderHex)
                folderToRecolor = null
            },
            onDismiss = { folderToRecolor = null }
        )
    }

    folderToReparent?.let { target ->
        val targetDescendants = remember(target, folders) {
            viewModel.getAllDescendantFolderIds(target.id)
        }
        ReparentFolderDialog(
            folderToReparent = target,
            folders = folders,
            descendantIds = targetDescendants,
            onReparent = { newParentId ->
                viewModel.reparentFolder(target.id, newParentId)
                folderToReparent = null
            },
            onDismiss = { folderToReparent = null }
        )
    }

    folderToDuplicate?.let { target ->
        val hasChildren = remember(target, folders) {
            folders.any { it.parentId == target.id }
        }
        DuplicateFolderDialog(
            folder = target,
            hasSubfolders = hasChildren,
            onDuplicate = { newName, includePapers, includeSubfolders ->
                viewModel.duplicateFolder(target.id, newName, includePapers, includeSubfolders)
                folderToDuplicate = null
            },
            onDismiss = { folderToDuplicate = null }
        )
    }

    if (showQuickJumpDialog) {
        FolderQuickJumpDialog(
            currentFolderId = activeFolderId,
            folders = folders,
            papers = savedPapers,
            viewModel = viewModel,
            onSelectFolder = { selectedId ->
                navigateToFolder(selectedId)
                showQuickJumpDialog = false
            },
            onDismiss = { showQuickJumpDialog = false }
        )
    }

    activeQuickFeatureFilter?.let { filterAction ->
        val filteredList = when (filterAction) {
            QuickFeatureAction.MOCK_TESTS -> libraryIndex.mockPapers
            QuickFeatureAction.PYQS -> libraryIndex.pyqPapers
            QuickFeatureAction.ATTEMPTED -> libraryIndex.attemptedPapers
            QuickFeatureAction.WEAK_AREAS -> libraryIndex.weakAccuracyPapers
            else -> emptyList()
        }
        QuickFeatureFilteredPapersDialog(
            filterAction = filterAction,
            filteredList = filteredList,
            currentPaperEntityId = currentPaperEntityId,
            libraryIndex = libraryIndex,
            scrollMemory = scrollMemory,
            onOpenMaster = { paper ->
                activeQuickFeatureFilter = null
                viewModel.loadSavedPaper(paper)
                onNavigateToMaster()
            },
            onTakeTest = { paper ->
                activeQuickFeatureFilter = null
                openTestForPaper(paper)
            },
            onAssignFolder = { paper ->
                activeQuickFeatureFilter = null
                paperToAssignFolder = paper
            },
            onChangeCategory = { paper, cat -> viewModel.updatePaperCategory(paper.id, cat) },
            onExport = { paper ->
                val json = viewModel.exportSinglePaperAsJson(paper)
                triggerShare(json, paper.title)
            },
            onDelete = { paper -> viewModel.deleteSavedPaper(paper) },
            onDismiss = { activeQuickFeatureFilter = null }
        )
    }

    if (showCustomizeDashboardDialog) {
        DashboardCustomizeDialog(
            currentPrefs = dashboardPreferences,
            onSave = { updated -> viewModel.updateDashboardPreferences(updated) },
            onReset = { viewModel.resetDashboardPreferences() },
            onDismiss = { showCustomizeDashboardDialog = false }
        )
    }

    if (showFolderExportMenu) {
        IosOptionSheetDialog(
            title = "Export Library",
            subtitle = "${savedPapers.size} Question Sets",
            options = listOf(
                IosPickerOption(
                    value = RootFolderExportOption.JSON,
                    title = "Backup All Sets (JSON)",
                    subtitle = "Full backup with answer keys and explanations",
                    icon = Icons.Default.FileDownload
                ),
                IosPickerOption(
                    value = RootFolderExportOption.TEXT,
                    title = "Export All Sets (Text)",
                    subtitle = "Readable text archive",
                    icon = Icons.Default.Description
                )
            ),
            selectedValue = null,
            onSelect = { choice ->
                when (choice) {
                    RootFolderExportOption.JSON -> viewModel.shareAllPapersAsJsonFile(
                        context = context,
                        customTitle = "ExamSet Library Backup (${savedPapers.size} Sets)"
                    )
                    RootFolderExportOption.TEXT -> viewModel.shareAllPapersAsTextFile(
                        context = context,
                        customTitle = "ExamSet Library Summary (${savedPapers.size} Sets)"
                    )
                }
            },
            onDismiss = { showFolderExportMenu = false }
        )
    }

    if (showActiveFolderMenu) {
        IosOptionSheetDialog(
            title = currentFolder?.name ?: "Folder Actions",
            options = listOf(
                IosPickerOption(ActiveFolderMenuAction.RENAME, "Rename Folder", icon = Icons.Default.Edit),
                IosPickerOption(ActiveFolderMenuAction.DUPLICATE, "Duplicate Folder", icon = Icons.Default.ContentCopy),
                IosPickerOption(ActiveFolderMenuAction.RECOLOR, "Change Color", icon = Icons.Default.Palette),
                IosPickerOption(ActiveFolderMenuAction.REPARENT, "Move (Change Parent)", icon = Icons.AutoMirrored.Filled.DriveFileMove),
                IosPickerOption(ActiveFolderMenuAction.DELETE, "Delete Folder", icon = Icons.Default.Delete, isDestructive = true)
            ),
            selectedValue = null,
            onSelect = { action ->
                when (action) {
                    ActiveFolderMenuAction.RENAME -> {
                        folderToRename = currentFolder
                        renameFolderName = currentFolder?.name.orEmpty()
                    }
                    ActiveFolderMenuAction.DUPLICATE -> folderToDuplicate = currentFolder
                    ActiveFolderMenuAction.RECOLOR -> {
                        folderToRecolor = currentFolder
                        recolorFolderHex = currentFolder?.color ?: "#0284C7"
                    }
                    ActiveFolderMenuAction.REPARENT -> folderToReparent = currentFolder
                    ActiveFolderMenuAction.DELETE -> folderToDelete = currentFolder
                }
            },
            onDismiss = { showActiveFolderMenu = false }
        )
    }
}
