package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
// [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding() drops to 0dp on HyperOS overlays; use rememberStableSafeDrawingTopDp. Restore if: reverting to raw statusBarsPadding.
// import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudyNoteEntity
import com.example.model.FlashcardSrsState
import com.example.model.FlashcardSrsStatus
import com.example.model.KnowledgeCollectionType
import com.example.model.SrsRating
import com.example.ui.components.AppendKnowledgeSheet
import com.example.ui.components.CompactLandscapeReaderTopBar
import com.example.ui.components.KnowledgeBlockItemView
import com.example.ui.components.KnowledgeChromeTokens
import com.example.ui.components.KnowledgeNavigatorSideSheet
import com.example.ui.components.PortraitKnowledgeStudioBar
import com.example.ui.components.ReaderCollapsibleFilterRow
import com.example.ui.components.ReaderJumpChip
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.TabularIndexTextStyle
import com.example.ui.theme.contrastOn
import com.example.util.SpacedRepetitionEngine
import com.example.util.StudyNoteBlock
import com.example.util.StudyNoteCardSection
import com.example.util.StudyNoteParser
import kotlinx.coroutines.launch

enum class RecallMaskMode(
    val shortLabel: String,
    val title: String,
    val subtitle: String
) {
    ANSWER_AND_EXPLANATION(
        shortLabel = "Answer & Solution",
        title = "Hide Answer & Explanation",
        subtitle = "Question stem, type badge & options remain visible; recall the right answer and reasoning."
    ),
    EXPLANATION_ONLY(
        shortLabel = "Explanation Only",
        title = "Hide Explanation & Formula",
        subtitle = "Question & correct answer remain visible; recall the underlying formula, rule, or why distractors fail."
    ),
    PURE_FREE_RECALL(
        shortLabel = "Free Recall",
        title = "Hide Options, Answer & Solution",
        subtitle = "Show only the question stem and type without MCQ choices; test pure memory recall."
    ),
    REVERSE_PROMPT(
        shortLabel = "Reverse Clue",
        title = "Reverse (Answer/Clue → Question)",
        subtitle = "See the key answer/takeaway first and recall the concept term or question scenario."
    )
}

enum class RecallTypeFilter(val label: String) {
    ALL("All Items"),
    INCORRECT("Incorrect"),
    SKIPPED("Skipped"),
    MCQ("MCQ Cards"),
    CONCEPTS("Concepts & Formulas"),
    ONE_LINERS("One-Liners"),
    QA_CARDS("Q & A")
}

// [DEPRECATED 2026-12-01] Reason: Extracted KnowledgeStudioEditorScreen into KnowledgeStudioEditorScreen.kt for modular clarity. Restore if: consolidating editor and reader back into KnowledgeStudioScreen.kt.
@Composable
fun KnowledgeStudioReaderScreen(
    note: StudyNoteEntity,
    linkedPaperTitle: String? = null,
    srsMap: Map<Int, FlashcardSrsState> = emptyMap(),
    preferredEnglishVariant: String = "US",
    onToggleBookmark: (StudyNoteEntity, Int) -> Unit,
    onToggleMastered: (StudyNoteEntity, Int) -> Unit,
    onRateFlashcard: (StudyNoteEntity, Int, SrsRating) -> Unit = { _, _, _ -> },
    onResetFlashcardSrs: (StudyNoteEntity) -> Unit = {},
    onRecordStudySeconds: (Long) -> Unit = {},
    onEdit: () -> Unit,
    onAppendToNote: ((rawAppendText: String, skipDuplicates: Boolean, onDone: (Int, Int) -> Unit) -> Unit)? = null,
    onOpenLinkedPaper: ((Long) -> Unit)? = null,
    onGenerateMcqDraft: (StudyNoteEntity) -> Unit,
    onOpenFontSize: (() -> Unit)? = null,
    onOpenThemePalette: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val indexRowState = rememberLazyListState()
    var isProgrammaticScroll by remember { mutableStateOf(false) }
    val formatRule = remember(note.formatRuleJson, note.collectionType) { note.parsedFormatRule() }
    val isFlashcardDeckNote = remember(note.id, note.collectionType) {
        note.resolvedCollectionType() == KnowledgeCollectionType.FLASHCARDS
    }

    var searchQuery by rememberSaveable(note.id) { mutableStateOf("") }
    var showSearchBar by rememberSaveable(note.id) { mutableStateOf(false) }
    // Study-First Design: always open in readable List mode with answers visible first so users
    // learn and absorb the concepts clearly before toggling Active Recall or SM-2 Deck mode.
    var recallMode by rememberSaveable(note.id) { mutableStateOf(false) }
    var maskMode by rememberSaveable(note.id) { mutableStateOf(RecallMaskMode.ANSWER_AND_EXPLANATION) }
    var typeFilter by rememberSaveable(note.id) { mutableStateOf(RecallTypeFilter.ALL) }
    var starredOnly by rememberSaveable(note.id) { mutableStateOf(false) }
    var hideMastered by rememberSaveable(note.id) { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable(note.id) { mutableStateOf(false) }
    var showLandscapeIndexStrip by rememberSaveable(note.id) { mutableStateOf(false) }
    var isPortraitStudioBarCollapsed by rememberSaveable(note.id) { mutableStateOf(false) }
    var showTypeBadges by remember { mutableStateOf(true) }
    var showOptionsBeforeReveal by remember { mutableStateOf(true) }
    var isDeckMode by rememberSaveable(note.id) { mutableStateOf(false) }
    var showRecallSettingsDialog by remember { mutableStateOf(false) }
    var showNotebookDictation by remember(note.id) { mutableStateOf(false) }
    var showNavigatorSheet by remember(note.id) { mutableStateOf(false) }
    var showAppendSheet by remember(note.id) { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var focusedBlockIndex by rememberSaveable(note.id) { mutableStateOf<Int?>(null) }
    var expandAllMultiLiners by remember { mutableStateOf(true) }
    var expandedCardOverrides by remember(note.id) { mutableStateOf<Map<Int, Boolean>>(emptyMap()) }
    var revealedIndices by remember(note.id, recallMode, maskMode) { mutableStateOf(setOf<Int>()) }
    var selfSelectedOptions by remember(note.id, recallMode) { mutableStateOf<Map<Int, String>>(emptyMap()) }

    val flipPair = maskMode == RecallMaskMode.REVERSE_PROMPT
    val activeFilterCount = (if (flipPair) 1 else 0) +
        (if (starredOnly) 1 else 0) +
        (if (hideMastered) 1 else 0) +
        (if (typeFilter != RecallTypeFilter.ALL) 1 else 0)

    val blocks = remember(note.rawContent, formatRule) {
        StudyNoteParser.parseBlocks(note.rawContent, formatRule)
    }
    val bookmarked = remember(note.bookmarkedLinesJson) { note.getBookmarkedIndices() }
    val mastered = remember(note.masteredBlocksJson) { note.getMasteredIndices() }

    val studyUnits = remember(blocks) {
        blocks.filter { it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard }
    }
    val totalStudyItems = studyUnits.size

    // Available question/item type counts for dynamic filtering
    val incorrectCount = remember(studyUnits) {
        studyUnits.count { it is StudyNoteBlock.MultiLinerCard && it.statusTag.contains("Incorrect", ignoreCase = true) }
    }
    val skippedCount = remember(studyUnits) {
        studyUnits.count { it is StudyNoteBlock.MultiLinerCard && it.statusTag.contains("Skipped", ignoreCase = true) }
    }
    val mcqCardCount = remember(studyUnits) {
        studyUnits.count { it is StudyNoteBlock.MultiLinerCard && it.isQuestionCard }
    }
    val conceptCount = remember(studyUnits) {
        studyUnits.count {
            it is StudyNoteBlock.MultiLinerCard &&
                !it.isQuestionCard &&
                !it.badge.equals("Q & A", ignoreCase = true) &&
                !it.badge.equals("Long Q&A", ignoreCase = true)
        }
    }
    val oneLinerCount = remember(studyUnits) {
        studyUnits.count { it is StudyNoteBlock.OneLiner }
    }
    val qaCardCount = remember(studyUnits) {
        studyUnits.count {
            it is StudyNoteBlock.MultiLinerCard &&
                (it.badge.equals("Q & A", ignoreCase = true) || it.badge.equals("Long Q&A", ignoreCase = true))
        }
    }

    fun matchesTypeFilter(block: StudyNoteBlock): Boolean {
        return when (typeFilter) {
            RecallTypeFilter.ALL -> true
            RecallTypeFilter.INCORRECT -> block is StudyNoteBlock.MultiLinerCard && block.statusTag.contains("Incorrect", ignoreCase = true)
            RecallTypeFilter.SKIPPED -> block is StudyNoteBlock.MultiLinerCard && block.statusTag.contains("Skipped", ignoreCase = true)
            RecallTypeFilter.MCQ -> block is StudyNoteBlock.MultiLinerCard && block.isQuestionCard
            RecallTypeFilter.CONCEPTS -> block is StudyNoteBlock.MultiLinerCard &&
                !block.isQuestionCard &&
                !block.badge.equals("Q & A", ignoreCase = true) &&
                !block.badge.equals("Long Q&A", ignoreCase = true)
            RecallTypeFilter.ONE_LINERS -> block is StudyNoteBlock.OneLiner
            RecallTypeFilter.QA_CARDS -> block is StudyNoteBlock.MultiLinerCard &&
                (block.badge.equals("Q & A", ignoreCase = true) || block.badge.equals("Long Q&A", ignoreCase = true))
        }
    }

    val visibleBlocks = remember(blocks, searchQuery, starredOnly, hideMastered, typeFilter, bookmarked, mastered) {
        blocks.filter { block ->
            val isStudyUnit = block is StudyNoteBlock.OneLiner || block is StudyNoteBlock.MultiLinerCard
            val starOk = !starredOnly || (isStudyUnit && block.blockIndex in bookmarked)
            val masteredOk = !hideMastered || !(isStudyUnit && block.blockIndex in mastered)
            val typeOk = if (typeFilter == RecallTypeFilter.ALL) true else (isStudyUnit && matchesTypeFilter(block))
            val searchOk = searchQuery.isBlank() || when (block) {
                is StudyNoteBlock.Heading -> block.text.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.OneLiner -> block.leadTerm.contains(searchQuery, ignoreCase = true) ||
                    block.detail.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.MultiLinerCard -> block.title.contains(searchQuery, ignoreCase = true) ||
                    block.questionType.contains(searchQuery, ignoreCase = true) ||
                    block.statusTag.contains(searchQuery, ignoreCase = true) ||
                    block.correctAnswer.contains(searchQuery, ignoreCase = true) ||
                    block.keyTakeaway.contains(searchQuery, ignoreCase = true) ||
                    block.optionsList.any { it.second.contains(searchQuery, ignoreCase = true) } ||
                    block.paragraphs.any { it.contains(searchQuery, ignoreCase = true) } ||
                    block.nestedBullets.any { it.second.contains(searchQuery, ignoreCase = true) } ||
                    block.richSections.any { sec ->
                        when (sec) {
                            is StudyNoteCardSection.Subheading -> sec.text.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Paragraph -> sec.text.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Bullet -> sec.text.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Formula -> sec.text.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Callout -> sec.label.contains(searchQuery, ignoreCase = true) ||
                                sec.body.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Table -> sec.headers.any { it.contains(searchQuery, ignoreCase = true) } ||
                                sec.rows.flatten().any { it.contains(searchQuery, ignoreCase = true) }
                        }
                    } ||
                    block.formula.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.Callout -> block.label.contains(searchQuery, ignoreCase = true) ||
                    block.body.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.Paragraph -> block.text.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.Table -> block.headers.any { it.contains(searchQuery, ignoreCase = true) } ||
                    block.rows.flatten().any { it.contains(searchQuery, ignoreCase = true) }
            }
            starOk && masteredOk && typeOk && searchOk
        }
    }

    val recallableVisibleUnits = remember(visibleBlocks) {
        visibleBlocks.filter {
            (it is StudyNoteBlock.OneLiner && it.hasRecallTarget) || it is StudyNoteBlock.MultiLinerCard
        }
    }
    val revealedVisibleCount = remember(recallableVisibleUnits, revealedIndices) {
        recallableVisibleUnits.count { it.blockIndex in revealedIndices }
    }

    val deckItems = remember(visibleBlocks) {
        visibleBlocks.filter { it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard }
    }

    val hasLinkedBanner = !linkedPaperTitle.isNullOrBlank() && note.linkedPaperId != null && onOpenLinkedPaper != null
    val hasStudyFirstDeckBanner = isFlashcardDeckNote && studyUnits.isNotEmpty()
    val listHeaderOffset = (if (hasLinkedBanner) 1 else 0) + (if (hasStudyFirstDeckBanner) 1 else 0)

    val readerItemKeys = remember(hasLinkedBanner, hasStudyFirstDeckBanner, visibleBlocks) {
        buildList {
            if (hasLinkedBanner) add("linked_paper_banner")
            if (hasStudyFirstDeckBanner) add("study_first_deck_prompt")
            if (visibleBlocks.isEmpty()) {
                add("reader_empty_filtered")
            } else {
                visibleBlocks.forEach { add("block_${it.blockIndex}") }
            }
            add("reader_bottom_spacer")
        }
    }
    val readerListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "knowledge_reader:${note.id}",
        itemKeys = readerItemKeys,
        filterSignature = "$searchQuery|${typeFilter.name}|$starredOnly|$hideMastered|$recallMode|${maskMode.name}"
    )

    val activeUnitIndex = remember(studyUnits, focusedBlockIndex) {
        studyUnits.indexOfFirst { it.blockIndex == focusedBlockIndex }.let { if (it >= 0) it else 0 }
    }
    val activeUnitPos = if (studyUnits.isNotEmpty()) activeUnitIndex + 1 else 0

    val jumpToBlock: (Int) -> Unit = { targetBlockIdx ->
        focusedBlockIndex = targetBlockIdx
        val targetUnitIdx = studyUnits.indexOfFirst { it.blockIndex == targetBlockIdx }
        if (targetUnitIdx >= 0) {
            coroutineScope.launch {
                indexRowState.animateScrollToItem((targetUnitIdx - 2).coerceAtLeast(0))
            }
        }
        if (isDeckMode && !recallMode) {
            if (deckItems.none { it.blockIndex == targetBlockIdx }) {
                typeFilter = RecallTypeFilter.ALL
                starredOnly = false
                hideMastered = false
                searchQuery = ""
            }
        } else {
            if (isDeckMode) {
                isDeckMode = false
            }
            val currentIdxInVisible = visibleBlocks.indexOfFirst { it.blockIndex == targetBlockIdx }
            if (currentIdxInVisible >= 0) {
                coroutineScope.launch {
                    isProgrammaticScroll = true
                    try {
                        readerListState.animateScrollToItem(listHeaderOffset + currentIdxInVisible)
                    } finally {
                        isProgrammaticScroll = false
                    }
                }
            } else {
                // Reset active filters so the target block is visible, then scroll
                typeFilter = RecallTypeFilter.ALL
                starredOnly = false
                hideMastered = false
                searchQuery = ""
                val fallbackIdx = blocks.indexOfFirst { it.blockIndex == targetBlockIdx }
                if (fallbackIdx >= 0) {
                    coroutineScope.launch {
                        isProgrammaticScroll = true
                        try {
                            readerListState.animateScrollToItem(listHeaderOffset + fallbackIdx)
                        } finally {
                            isProgrammaticScroll = false
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(readerListState, visibleBlocks, listHeaderOffset, isDeckMode, studyUnits) {
        if (isDeckMode || visibleBlocks.isEmpty()) return@LaunchedEffect
        snapshotFlow { readerListState.firstVisibleItemIndex to readerListState.firstVisibleItemScrollOffset }
            .collect { (firstIdx, _) ->
                if (isProgrammaticScroll || visibleBlocks.isEmpty()) return@collect
                val blockPos = (firstIdx - listHeaderOffset).coerceAtLeast(0)
                val candidate = visibleBlocks.drop(blockPos).firstOrNull {
                    it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard
                } ?: visibleBlocks.take(blockPos + 1).lastOrNull {
                    it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard
                }
                if (candidate != null && candidate.blockIndex != focusedBlockIndex) {
                    focusedBlockIndex = candidate.blockIndex
                    val unitIdx = studyUnits.indexOfFirst { it.blockIndex == candidate.blockIndex }
                    if (unitIdx >= 0) {
                        indexRowState.animateScrollToItem((unitIdx - 2).coerceAtLeast(0))
                    }
                }
            }
    }

    var lastScrollIndex by remember(note.id) { mutableIntStateOf(0) }
    var lastScrollOffset by remember(note.id) { mutableIntStateOf(0) }
    LaunchedEffect(readerListState, isDeckMode, recallMode) {
        snapshotFlow { readerListState.firstVisibleItemIndex to readerListState.firstVisibleItemScrollOffset }
            .collect { (idx, off) ->
                if (isDeckMode || recallMode || (idx == 0 && off < 24)) {
                    isPortraitStudioBarCollapsed = false
                } else {
                    val scrollingDown = idx > lastScrollIndex || (idx == lastScrollIndex && off > lastScrollOffset + 12)
                    val scrollingUp = idx < lastScrollIndex || (idx == lastScrollIndex && off + 12 < lastScrollOffset)
                    if (scrollingDown && idx > 0) {
                        isPortraitStudioBarCollapsed = true
                    } else if (scrollingUp) {
                        isPortraitStudioBarCollapsed = false
                    }
                }
                lastScrollIndex = idx
                lastScrollOffset = off
            }
    }

    LaunchedEffect(focusedBlockIndex, isDeckMode, studyUnits) {
        if (!isDeckMode) return@LaunchedEffect
        val targetIdx = studyUnits.indexOfFirst { it.blockIndex == focusedBlockIndex }
        if (targetIdx >= 0) {
            indexRowState.animateScrollToItem((targetIdx - 2).coerceAtLeast(0))
        }
    }

    BackHandler {
        when {
            showNotebookDictation -> showNotebookDictation = false
            showRecallSettingsDialog -> showRecallSettingsDialog = false
            showNavigatorSheet -> showNavigatorSheet = false
            showAppendSheet -> showAppendSheet = false
            showMoreMenu -> showMoreMenu = false
            showSearchBar || searchQuery.isNotBlank() -> {
                searchQuery = ""
                showSearchBar = false
            }
            isDeckMode -> isDeckMode = false
            recallMode -> recallMode = false
            else -> onDismiss()
        }
    }

    if (showRecallSettingsDialog) {
        ActiveRecallSettingsDialog(
            recallMode = recallMode,
            maskMode = maskMode,
            typeFilter = typeFilter,
            showTypeBadges = showTypeBadges,
            showOptionsBeforeReveal = showOptionsBeforeReveal,
            isDeckMode = isDeckMode,
            totalItems = totalStudyItems,
            incorrectCount = incorrectCount,
            skippedCount = skippedCount,
            mcqCount = mcqCardCount,
            conceptCount = conceptCount,
            oneLinerCount = oneLinerCount,
            qaCount = qaCardCount,
            onToggleRecallMode = { recallMode = it },
            onSelectMaskMode = {
                maskMode = it
                if (!recallMode) recallMode = true
            },
            onSelectTypeFilter = { typeFilter = it },
            onToggleShowTypeBadges = { showTypeBadges = it },
            onToggleShowOptionsBeforeReveal = { showOptionsBeforeReveal = it },
            onToggleDeckMode = { isDeckMode = it },
            onRevealAll = {
                revealedIndices = recallableVisibleUnits.map { it.blockIndex }.toSet()
            },
            onHideAll = {
                revealedIndices = emptySet()
                selfSelectedOptions = emptyMap()
            },
            onDismiss = { showRecallSettingsDialog = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val isCompactLandscape = maxHeight < 500.dp
        val stableTopInset = rememberStableSafeDrawingTopDp(isLandscape = isLandscape)
        val stableBottomInset = rememberStableSafeDrawingBottomDp(isLandscape = isLandscape)

        // [DEPRECATED 2026-11-30] Reason: Raw .statusBarsPadding() on root Surface can drop to 0dp transiently; use remembered per-orientation safeDrawing floor inside full-bleed Surface. Restore if: reverting to raw statusBarsPadding.
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = stableTopInset, bottom = stableBottomInset)
            ) {
                KnowledgeReaderTopChrome(
                    colors = colors,
                    tokens = tokens,
                    note = note,
                    isCompactLandscape = isCompactLandscape,
                    isPortraitStudioBarCollapsed = isPortraitStudioBarCollapsed,
                    recallMode = recallMode,
                    maskMode = maskMode,
                    isDeckMode = isDeckMode,
                    filtersExpanded = filtersExpanded,
                    activeFilterCount = activeFilterCount,
                    typeFilter = typeFilter,
                    flipPair = flipPair,
                    starredOnly = starredOnly,
                    hideMastered = hideMastered,
                    showLandscapeIndexStrip = showLandscapeIndexStrip,
                    showSearchBar = showSearchBar,
                    searchQuery = searchQuery,
                    showMoreMenu = showMoreMenu,
                    hasAppendAction = onAppendToNote != null,
                    hasAppearanceStudioAction = (onOpenThemePalette ?: onOpenFontSize) != null,
                    studyUnits = studyUnits,
                    recallableVisibleUnits = recallableVisibleUnits,
                    revealedVisibleCount = revealedVisibleCount,
                    totalStudyItems = totalStudyItems,
                    bookmarked = bookmarked,
                    mastered = mastered,
                    focusedBlockIndex = focusedBlockIndex,
                    activeUnitPos = activeUnitPos,
                    indexRowState = indexRowState,
                    onDismiss = onDismiss,
                    onEdit = onEdit,
                    onOpenAppendSheet = { showAppendSheet = true },
                    onOpenNavigatorSheet = { showNavigatorSheet = true },
                    onOpenRecallSettings = { showRecallSettingsDialog = true },
                    onOpenDictation = { showNotebookDictation = true },
                    onOpenAppearanceStudio = { (onOpenThemePalette ?: onOpenFontSize)?.invoke() },
                    onGenerateMcqDraft = { onGenerateMcqDraft(note) },
                    onPrintPdf = { printStudyNoteAsPdf(context, note) },
                    onToggleMoreMenu = { showMoreMenu = it },
                    onToggleRecallMode = { recallMode = !recallMode },
                    onSetDeckMode = { isDeckMode = it },
                    onToggleFiltersExpanded = { filtersExpanded = !filtersExpanded },
                    onToggleLandscapeIndexStrip = { showLandscapeIndexStrip = !showLandscapeIndexStrip },
                    onToggleFlipPair = {
                        maskMode = if (flipPair) RecallMaskMode.ANSWER_AND_EXPLANATION else RecallMaskMode.REVERSE_PROMPT
                        if (!recallMode && !flipPair && !isDeckMode) recallMode = true
                    },
                    onToggleStarredOnly = { starredOnly = !starredOnly },
                    onToggleHideMastered = { hideMastered = !hideMastered },
                    onToggleSearchBar = {
                        if (showSearchBar && searchQuery.isNotBlank()) {
                            searchQuery = ""
                        }
                        showSearchBar = !showSearchBar
                    },
                    onSearchQueryChange = { searchQuery = it },
                    onClearSearchAndHide = {
                        searchQuery = ""
                        showSearchBar = false
                    },
                    onJumpToBlock = jumpToBlock,
                    onRevealAll = {
                        revealedIndices = recallableVisibleUnits.map { it.blockIndex }.toSet()
                    },
                    onHideAll = {
                        revealedIndices = emptySet()
                        selfSelectedOptions = emptyMap()
                    }
                )

                if (isDeckMode) {
                    FlashcardSpacedDeckView(
                        note = note,
                        deckItems = deckItems,
                        srsMap = srsMap,
                        bookmarked = bookmarked,
                        mastered = mastered,
                        recallMode = recallMode,
                        maskMode = maskMode,
                        flipPair = flipPair,
                        showTypeBadges = showTypeBadges,
                        showOptionsBeforeReveal = showOptionsBeforeReveal,
                        revealedIndices = revealedIndices,
                        selfSelectedOptions = selfSelectedOptions,
                        linkedPaperTitle = linkedPaperTitle,
                        onOpenLinkedPaper = onOpenLinkedPaper,
                        onRevealBlock = { blockIdx ->
                            revealedIndices = revealedIndices + blockIdx
                        },
                        onHideBlock = { blockIdx ->
                            revealedIndices = revealedIndices - blockIdx
                        },
                        onSelectSelfOption = { blockIdx, chosen ->
                            selfSelectedOptions = selfSelectedOptions + (blockIdx to chosen)
                        },
                        onToggleBookmark = { blockIdx ->
                            onToggleBookmark(note, blockIdx)
                        },
                        onToggleMastered = { blockIdx ->
                            onToggleMastered(note, blockIdx)
                        },
                        onRateFlashcard = { blockIdx, rating ->
                            onRateFlashcard(note, blockIdx, rating)
                        },
                        onResetSrs = {
                            onResetFlashcardSrs(note)
                        },
                        onResetFilters = {
                            typeFilter = RecallTypeFilter.ALL
                            starredOnly = false
                            hideMastered = false
                            searchQuery = ""
                        },
                        selectedBlockIndex = focusedBlockIndex,
                        onFocusBlockIndex = { focusedBlockIndex = it },
                        onStartActiveRecall = { recallMode = true },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    KnowledgeReaderListBody(
                        modifier = Modifier.weight(1f),
                        colors = colors,
                        note = note,
                        readerListState = readerListState,
                        hasLinkedBanner = hasLinkedBanner,
                        linkedPaperTitle = linkedPaperTitle,
                        hasStudyFirstDeckBanner = hasStudyFirstDeckBanner,
                        studyUnits = studyUnits,
                        visibleBlocks = visibleBlocks,
                        srsMap = srsMap,
                        bookmarked = bookmarked,
                        mastered = mastered,
                        recallMode = recallMode,
                        maskMode = maskMode,
                        flipPair = flipPair,
                        showTypeBadges = showTypeBadges,
                        showOptionsBeforeReveal = showOptionsBeforeReveal,
                        revealedIndices = revealedIndices,
                        selfSelectedOptions = selfSelectedOptions,
                        expandAllMultiLiners = expandAllMultiLiners,
                        expandedCardOverrides = expandedCardOverrides,
                        onOpenLinkedPaper = onOpenLinkedPaper,
                        onStartStudyFirstDeck = {
                            isDeckMode = true
                            recallMode = true
                        },
                        onResetFilters = {
                            typeFilter = RecallTypeFilter.ALL
                            starredOnly = false
                            hideMastered = false
                            searchQuery = ""
                        },
                        onSelectSelfOption = { blockIdx, chosen ->
                            selfSelectedOptions = selfSelectedOptions + (blockIdx to chosen)
                        },
                        onRevealBlock = { blockIdx ->
                            revealedIndices = revealedIndices + blockIdx
                        },
                        onHideBlock = { blockIdx ->
                            revealedIndices = revealedIndices - blockIdx
                        },
                        onToggleExpandBlock = { blockIdx, expanded ->
                            expandedCardOverrides = expandedCardOverrides + (blockIdx to expanded)
                        },
                        onToggleBookmark = { blockIdx ->
                            onToggleBookmark(note, blockIdx)
                        },
                        onToggleMastered = { blockIdx ->
                            onToggleMastered(note, blockIdx)
                        }
                    )
                }
            }
        }
    }

    if (showNotebookDictation) {
        NotebookDictationScreen(
            note = note,
            blocks = visibleBlocks.ifEmpty { blocks },
            preferredEnglishVariant = preferredEnglishVariant,
            onLogStudySeconds = onRecordStudySeconds,
            onDismiss = { showNotebookDictation = false }
        )
    }

    KnowledgeNavigatorSideSheet(
        isOpen = showNavigatorSheet,
        onDismiss = { showNavigatorSheet = false },
        noteTitle = note.title,
        badgeLabel = note.effectiveBadgeLabel(),
        allBlocks = blocks,
        bookmarkedIndices = bookmarked,
        masteredIndices = mastered,
        srsMap = srsMap,
        currentBlockIndex = focusedBlockIndex,
        onJumpToBlock = { targetIdx ->
            showNavigatorSheet = false
            jumpToBlock(targetIdx)
        },
        onScrollToTop = {
            showNavigatorSheet = false
            focusedBlockIndex = null
            isDeckMode = false
            coroutineScope.launch { readerListState.animateScrollToItem(0) }
        }
    )

    if (showAppendSheet && onAppendToNote != null) {
        AppendKnowledgeSheet(
            note = note,
            existingUnitCount = totalStudyItems,
            onAppendText = { rawAppend, skipDuplicates, onDone ->
                onAppendToNote(rawAppend, skipDuplicates, onDone)
            },
            onDismiss = { showAppendSheet = false }
        )
    }
}

// [DEPRECATED 2026-12-01] Reason: Extracted ActiveRecallSettingsDialog into KnowledgeRecallSettingsDialog.kt for modular clarity. Restore if: consolidating settings dialog back into KnowledgeStudioScreen.kt.
// DEPRECATED (2026-11-29): Extracted KnowledgeBlockItemView to com.example.ui.components.KnowledgeBlockViews.kt for modular clarity; restore from git/component if reverting modularization.

