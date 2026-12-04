package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AutoSaveStatus
import com.example.model.McqQuestion
import com.example.ui.MainViewModel
import com.example.ui.components.AnswerKeyTable
import com.example.ui.components.AuditResolutionHubDialog
import com.example.ui.components.BulkAuditPromptDialog
import com.example.ui.components.ExamPaletteSideSheet
import com.example.ui.components.ExplanationCard
import com.example.ui.components.HeaderBanner
import com.example.ui.components.KnowledgeChromeTokens
import com.example.ui.components.ReaderJumpChip
import com.example.ui.components.ReviewChangesDialog
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.computeQuestionDiffs
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamTheme
import kotlinx.coroutines.launch

@Composable
fun MasterViewTab(
    viewModel: MainViewModel,
    listState: LazyListState? = null,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() },
    scrollToTopTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val coroutineScope = rememberCoroutineScope()
    val currentPaper by viewModel.currentPaper.collectAsStateWithLifecycle()
    val currentPaperEntityId by viewModel.currentPaperEntityId.collectAsStateWithLifecycle()
    val isLoadingPaper by viewModel.isLoadingPaper.collectAsStateWithLifecycle()
    val lastOpenedPaper by viewModel.lastOpenedPaper.collectAsStateWithLifecycle()
    val autoSaveStatus by viewModel.autoSaveStatus.collectAsStateWithLifecycle()
    val lastSavedTime by viewModel.lastSavedTime.collectAsStateWithLifecycle()

    var isEditMode by remember { mutableStateOf(false) }
    var originalQuestionsSnapshot by remember { mutableStateOf<List<McqQuestion>?>(null) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }
    var showBulkMergeAnswersDialog by remember { mutableStateOf(false) }
    var showPaletteOverlay by remember { mutableStateOf(false) }
    var showBulkAuditDialog by remember { mutableStateOf(false) }
    var showResolutionHubDialog by remember { mutableStateOf(false) }
    var initialAuditFeedbackText by remember { mutableStateOf<String?>(null) }

    val loadingPaperSnapshot = currentPaper
    if (isLoadingPaper && (loadingPaperSnapshot == null || (currentPaperEntityId != null && loadingPaperSnapshot.id != currentPaperEntityId))) {
        MasterLoadingState(modifier = modifier)
        return
    }

    val initialPaperSnapshot = currentPaper
    if (initialPaperSnapshot == null || initialPaperSnapshot.questions.isEmpty()) {
        MasterEmptyState(
            lastOpenedPaper = lastOpenedPaper,
            onOpenLastPaper = { viewModel.loadSavedPaper(it) },
            onBrowseLibrary = { viewModel.selectTab(0) },
            onCreateNewSet = { viewModel.selectTab(4) },
            modifier = modifier
        )
        return
    }

    val paper = initialPaperSnapshot
    val questions = paper.questions
    var searchQuery by rememberSaveable(paper.id) { mutableStateOf("") }
    var filterMode by rememberSaveable(paper.id) { mutableStateOf("all") } // "all", "missing_key", "missing_exp"

    val enterEditMode: () -> Unit = {
        originalQuestionsSnapshot = paper.questions.map { it.copy(options = it.options.copy()) }
        isEditMode = true
    }

    val exitEditMode: (Boolean) -> Unit = { discard ->
        val snapshotToRestore = originalQuestionsSnapshot
        if (discard && snapshotToRestore != null) {
            viewModel.restorePaperQuestions(snapshotToRestore)
        }
        isEditMode = false
        originalQuestionsSnapshot = null
        showReviewDialog = false
        showDiscardConfirmDialog = false
    }

    val currentDiffs = remember(paper.questions, originalQuestionsSnapshot) {
        val snapshot = originalQuestionsSnapshot
        if (snapshot == null) emptyList() else computeQuestionDiffs(snapshot, paper.questions)
    }
    val changedCount = currentDiffs.size

    val filteredQuestions = remember(questions, searchQuery, filterMode) {
        questions.filter { q ->
            val matchesSearch = searchQuery.isBlank() ||
                q.question.contains(searchQuery, ignoreCase = true) ||
                q.explanation?.contains(searchQuery, ignoreCase = true) == true ||
                q.options.a.contains(searchQuery, ignoreCase = true) ||
                q.options.b.contains(searchQuery, ignoreCase = true) ||
                q.options.c.contains(searchQuery, ignoreCase = true) ||
                q.options.d.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (filterMode) {
                "missing_key" -> q.correctAnswer == null
                "missing_exp" -> q.explanation.isNullOrBlank()
                "missing_option" -> q.options.hasMissingOptions
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    val explainedQuestions = remember(questions) {
        questions.filter { !it.explanation.isNullOrBlank() }
    }
    val masterItemKeys = remember(filteredQuestions, explainedQuestions) {
        buildList {
            add("master_top_spacer")
            add("master_header_banner")
            add("master_toolbar")
            add("master_inline_palette")
            filteredQuestions.forEachIndexed { idx, q -> add("master_q_${idx}_${q.num}") }
            add("master_add_question")
            add("master_answer_key_table")
            if (explainedQuestions.isNotEmpty()) {
                add("master_exp_header")
                explainedQuestions.forEachIndexed { idx, q -> add("master_exp_${idx}_${q.num}") }
            }
            add("master_bottom_spacer")
        }
    }
    val routeListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "tab:master:${paper.id}",
        itemKeys = masterItemKeys,
        filterSignature = "$searchQuery|$filterMode"
    )
    val activeListState = listState ?: routeListState

    var lastHandledScrollToTopTrigger by remember { mutableIntStateOf(scrollToTopTrigger) }
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > lastHandledScrollToTopTrigger) {
            lastHandledScrollToTopTrigger = scrollToTopTrigger
            activeListState.scrollToItem(0)
        }
    }

    val isScrolledPastHeader by remember(activeListState) {
        derivedStateOf { activeListState.firstVisibleItemIndex > 0 }
    }

    BackHandler(
        enabled = showResolutionHubDialog ||
            showBulkAuditDialog ||
            showBulkMergeAnswersDialog ||
            showPaletteOverlay ||
            showDiscardConfirmDialog ||
            showReviewDialog ||
            isEditMode ||
            searchQuery.isNotBlank() ||
            filterMode != "all"
    ) {
        when {
            showResolutionHubDialog -> showResolutionHubDialog = false
            showBulkAuditDialog -> showBulkAuditDialog = false
            showBulkMergeAnswersDialog -> showBulkMergeAnswersDialog = false
            showPaletteOverlay -> showPaletteOverlay = false
            showDiscardConfirmDialog -> showDiscardConfirmDialog = false
            showReviewDialog -> showReviewDialog = false
            isEditMode -> {
                if (changedCount > 0) showReviewDialog = true
                else exitEditMode(false)
            }
            searchQuery.isNotBlank() -> searchQuery = ""
            filterMode != "all" -> filterMode = "all"
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = activeListState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .padding(horizontal = tokens.cardPaddingHorizontal),
            contentPadding = PaddingValues(
                top = tokens.spacingXs,
                bottom = 140.dp
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)
        ) {
            item(key = "master_top_spacer") { Spacer(modifier = Modifier.height(4.dp)) }

            // Top Signature Banner (Edit Details only; Edit Set lives in the Action Toolbar)
            item(key = "master_header_banner") {
                HeaderBanner(
                    metadata = paper.metadata,
                    totalQuestions = paper.questions.size,
                    onEditClick = { viewModel.openEditMetadataOverlay(enterEditMode) },
                    onEditQuestionsClick = null,
                    isEditingQuestions = isEditMode
                )
            }

            // Action Toolbar & Stats Row
            item(key = "master_toolbar") {
                Card(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
                    border = BorderStroke(tokens.cardBorderWidth, colors.border)
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = tokens.cardPaddingHorizontal,
                            vertical = tokens.cardPaddingVertical
                        )
                    ) {
                        // Title & Status (Horizontally scrollable single line)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Master Inspection",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (isEditMode) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = colors.teal.copy(alpha = 0.15f),
                                        border = BorderStroke(0.6.dp, colors.teal)
                                    ) {
                                        Text(
                                            text = if (changedCount > 0) "EDITING ($changedCount)" else "EDITING",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.teal,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isEditMode) {
                                    if (changedCount > 0) "$changedCount question${if (changedCount == 1) "" else "s"} modified" else "Tap options or cards to edit"
                                } else if (autoSaveStatus == AutoSaveStatus.SAVED && lastSavedTime.isNotBlank()) {
                                    "• Saved $lastSavedTime"
                                } else {
                                    "${paper.questions.size} questions • ${paper.quickAnswersCount} answer keys"
                                },
                                fontSize = 10.5.sp,
                                color = if (isEditMode) colors.teal else colors.muted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Toolbar Actions: Horizontally scrollable row so all actions fit comfortably
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // AI Bulk Audit Action
                            Surface(
                                onClick = { showBulkAuditDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                color = colors.tealLight.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("toolbar_ai_audit_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = colors.teal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "AI Audit",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkBold
                                    )
                                }
                            }

                            // Resolution Hub Direct Action
                            Surface(
                                onClick = {
                                    initialAuditFeedbackText = null
                                    showResolutionHubDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = colors.teal.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("toolbar_resolution_hub_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.teal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Resolution Hub",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.teal
                                    )
                                }
                            }

                            // Bulk Add Keys / Explanations Action
                            Surface(
                                onClick = { showBulkMergeAnswersDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("toolbar_bulk_merge_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ListAlt,
                                        contentDescription = null,
                                        tint = colors.teal,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Bulk Keys/Exp",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkBold
                                    )
                                }
                            }

                            if (!isEditMode) {
                                Surface(
                                    onClick = enterEditMode,
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("toolbar_edit_set_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = colors.teal,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Edit Set",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.inkBold
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = {
                                        if (changedCount > 0) showReviewDialog = true else exitEditMode(false)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.teal.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("toolbar_done_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = colors.teal,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (changedCount > 0) "Review ($changedCount)" else "Done",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.teal
                                        )
                                    }
                                }
                            }

                            // Add Question Action
                            Button(
                                onClick = {
                                    if (!isEditMode) enterEditMode()
                                    viewModel.openAddQuestionOverlay()
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryButtonBg,
                                    contentColor = colors.primaryButtonText
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.primaryButtonText)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.primaryButtonText)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Search input with comfortable height & clear text contrast
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Search questions...",
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = colors.muted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.muted
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear search",
                                            modifier = Modifier.size(15.dp),
                                            tint = colors.muted
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surfaceVariant.copy(alpha = 0.35f),
                                unfocusedContainerColor = colors.surfaceVariant.copy(alpha = 0.2f),
                                focusedTextColor = colors.inkBold,
                                unfocusedTextColor = colors.ink,
                                focusedBorderColor = colors.teal,
                                unfocusedBorderColor = colors.border,
                                cursorColor = colors.teal
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Filter mode chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val missingKeyCount = questions.count { it.correctAnswer == null }
                            val missingExpCount = questions.count { it.explanation.isNullOrBlank() }
                            val missingOptionCount = questions.count { it.options.hasMissingOptions }

                            MasterFilterChip(
                                label = "All (${questions.size})",
                                isSelected = filterMode == "all",
                                onClick = { filterMode = "all" }
                            )

                            MasterFilterChip(
                                label = "Missing Key ($missingKeyCount)",
                                isSelected = filterMode == "missing_key",
                                onClick = { filterMode = "missing_key" },
                                accentColor = if (missingKeyCount > 0) Color(0xFFD97706) else null
                            )

                            MasterFilterChip(
                                label = "Missing Exp ($missingExpCount)",
                                isSelected = filterMode == "missing_exp",
                                onClick = { filterMode = "missing_exp" },
                                accentColor = if (missingExpCount > 0) Color(0xFF2563EB) else null
                            )

                            MasterFilterChip(
                                label = "Missing Option ($missingOptionCount)",
                                isSelected = filterMode == "missing_option",
                                onClick = { filterMode = "missing_option" },
                                accentColor = if (missingOptionCount > 0) colors.amber else null
                            )

                            Spacer(modifier = Modifier.width(6.dp))
                        }
                    }
                }
            }

            // Inline Quick Question Palette Row
            item(key = "master_inline_palette") {
                Card(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
                    border = BorderStroke(tokens.cardBorderWidth, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = tokens.cardPaddingHorizontal,
                            vertical = tokens.cardPaddingVertical
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Apps,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = colors.teal
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Question Palette (${filteredQuestions.size})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                            }

                            TextButton(
                                onClick = { showPaletteOverlay = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("open_full_palette_button")
                            ) {
                                Text(
                                    text = "Full Grid",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.teal
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(
                                items = filteredQuestions,
                                key = { qIdx, q -> "jump_${qIdx}_${q.num}" }
                            ) { qIdx, q ->
                                val hasKey = q.correctAnswer != null
                                val isChanged = currentDiffs.any { it.questionNum == q.num }

                                ReaderJumpChip(
                                    label = "${q.num}",
                                    isFocused = false,
                                    containerColor = when {
                                        isChanged -> colors.amberLight
                                        hasKey -> colors.surfaceVariant
                                        else -> Color(0xFFFEF3C7).copy(alpha = if (colors.isDark) 0.2f else 1f)
                                    },
                                    contentColor = when {
                                        isChanged -> colors.amber
                                        hasKey -> colors.tealDark
                                        else -> Color(0xFFB45309)
                                    },
                                    borderColor = when {
                                        isChanged -> colors.amber
                                        hasKey -> colors.teal.copy(alpha = 0.5f)
                                        else -> Color(0xFFD97706).copy(alpha = 0.5f)
                                    },
                                    borderWidth = 1.dp,
                                    cornerRadius = 6.dp,
                                    onClick = {
                                        coroutineScope.launch {
                                            // 0: spacer, 1: banner, 2: toolbar, 3: inline palette. Questions start at item 4.
                                            activeListState.animateScrollToItem(qIdx + 4)
                                        }
                                    },
                                    modifier = Modifier.testTag("inline_palette_q_${q.num}")
                                )
                            }
                        }
                    }
                }
            }

            // Questions List
            itemsIndexed(filteredQuestions, key = { idx, q -> "master_q_${idx}_${q.num}" }) { idx, q ->
                MasterQuestionCard(
                    question = q,
                    isEditProtected = !isEditMode,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < filteredQuestions.size - 1,
                    onSelectAnswer = { letter ->
                        viewModel.updateQuestion(q.copy(correctAnswer = letter))
                    },
                    onUpdateQuestion = { updated ->
                        viewModel.updateQuestion(updated)
                    },
                    onMoveUp = { viewModel.moveQuestion(idx, true) },
                    onMoveDown = { viewModel.moveQuestion(idx, false) },
                    onDuplicate = { viewModel.duplicateQuestion(q) },
                    onDelete = { viewModel.deleteQuestion(q.num) }
                )
            }

            // Quick Add Question Button
            item(key = "master_add_question") {
                Card(
                    onClick = {
                        if (!isEditMode) enterEditMode()
                        viewModel.openAddQuestionOverlay()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "+ Add Question / Append Set",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB)
                        )
                    }
                }
            }

            // Answer Key Table Section
            item(key = "master_answer_key_table") {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(0.8.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "OFFICIAL ANSWER KEY TABLE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkMuted,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AnswerKeyTable(questions = questions)
                    }
                }
            }

            // Detailed Explanations Section (Virtualized with lazy list items to prevent scroll lag)
            if (explainedQuestions.isNotEmpty()) {
                item(key = "master_exp_header") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surface,
                        border = BorderStroke(0.8.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "DETAILED PEDAGOGICAL EXPLANATIONS",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    letterSpacing = 0.5.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.teal.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "${explainedQuestions.size} Solutions",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                    )
                                }

                                // Direct Edit Set / Edit Solutions button right in the Explanations section header
                                Surface(
                                    onClick = {
                                        if (!isEditMode) {
                                            enterEditMode()
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isEditMode) colors.amberLight else colors.surfaceVariant,
                                    border = BorderStroke(0.8.dp, if (isEditMode) colors.amber else colors.border),
                                    modifier = Modifier.testTag("header_edit_solutions_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isEditMode) Icons.Default.Check else Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = if (isEditMode) colors.amber else colors.inkBold,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isEditMode) "Editing Active" else "Edit Set",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isEditMode) colors.amber else colors.inkBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                itemsIndexed(explainedQuestions, key = { idx, q -> "master_exp_${idx}_${q.num}" }) { _, q ->
                    ExplanationCard(
                        question = q,
                        isEditMode = isEditMode,
                        onUpdateQuestion = { updated -> viewModel.updateQuestion(updated) },
                        onEnterEditMode = enterEditMode
                    )
                }
            }

            item(key = "master_bottom_spacer") { Spacer(modifier = Modifier.height(32.dp)) }
        }

        // Floating Edit Bar anchored right above navigation tabs when editing is active
        if (isEditMode) {
            MasterFloatingEditBar(
                changedCount = changedCount,
                onOpenPalette = { showPaletteOverlay = true },
                onDiscard = { showDiscardConfirmDialog = true },
                onDoneOrReview = {
                    if (changedCount == 0) {
                        exitEditMode(false)
                    } else {
                        showReviewDialog = true
                    }
                }
            )
        }

        // Floating Navigation & Action Dock when not in edit mode
        if (!isEditMode) {
            MasterFloatingActionsDock(
                visible = isScrolledPastHeader,
                filteredCount = filteredQuestions.size,
                onOpenPalette = { showPaletteOverlay = true },
                onEnterEditMode = enterEditMode,
                onScrollToTop = {
                    coroutineScope.launch {
                        activeListState.animateScrollToItem(0)
                    }
                }
            )
        }
    }

    // Question Palette Slide-Over Side Sheet
    ExamPaletteSideSheet(
        isOpen = showPaletteOverlay,
        onDismiss = { showPaletteOverlay = false },
        questions = filteredQuestions,
        paperTitle = paper.metadata.title,
        setNumber = paper.metadata.setNumber,
        isEditMode = isEditMode,
        modifiedQuestionNums = currentDiffs.map { it.questionNum }.toSet(),
        onQuestionClick = { qIdx, _ ->
            coroutineScope.launch {
                val target = qIdx + 4
                if (kotlin.math.abs(activeListState.firstVisibleItemIndex - target) > 8) {
                    activeListState.scrollToItem(target)
                } else {
                    activeListState.animateScrollToItem(target)
                }
            }
        },
        onScrollToTop = {
            coroutineScope.launch { activeListState.animateScrollToItem(0) }
        },
        onScrollToAnswerKey = {
            coroutineScope.launch {
                val keyTableIndex = 4 + filteredQuestions.size + 1
                activeListState.animateScrollToItem(keyTableIndex)
            }
        }
    )

    // Review Changes Diff Modal
    if (showReviewDialog) {
        ReviewChangesDialog(
            diffs = currentDiffs,
            onConfirmSave = {
                viewModel.saveAllPaperQuestions(paper.questions)
                isEditMode = false
                originalQuestionsSnapshot = null
                showReviewDialog = false
            },
            onDiscard = {
                exitEditMode(true)
            },
            onDismiss = {
                showReviewDialog = false
            }
        )
    }

    // Discard Confirmation Dialog
    if (showDiscardConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmDialog = false },
            title = { Text("Discard Edits?", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    "Are you sure you want to discard all changes made during this editing session? Your modifications will be reverted to the original state.",
                    fontSize = 13.sp,
                    color = colors.ink
                )
            },
            confirmButton = {
                Button(
                    onClick = { exitEditMode(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red),
                    modifier = Modifier.testTag("confirm_discard_dialog_button")
                ) {
                    Text("Discard All Changes", color = Color.White, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDiscardConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_discard_dialog_button")
                ) {
                    Text("Keep Editing", fontSize = 12.sp)
                }
            }
        )
    }

    // Bulk Merge Answers & Explanations Dialog
    currentPaper?.takeIf { showBulkMergeAnswersDialog }?.let { activePaperForMerge ->
        BulkMergeAnswersDialog(
            paper = activePaperForMerge,
            onMerge = { text ->
                viewModel.bulkMergeAnswersAndExplanations(text)
                showBulkMergeAnswersDialog = false
            },
            onDismiss = { showBulkMergeAnswersDialog = false }
        )
    }

    // AI Bulk Audit Prompt Modal
    currentPaper?.takeIf { showBulkAuditDialog }?.let { activePaperForAudit ->
        BulkAuditPromptDialog(
            paper = activePaperForAudit,
            onDismiss = { showBulkAuditDialog = false },
            onOpenResolutionHub = { feedbackText ->
                initialAuditFeedbackText = feedbackText
                showBulkAuditDialog = false
                showResolutionHubDialog = true
            }
        )
    }

    // AI Audit Resolution Hub & Analytics Modal
    currentPaper?.takeIf { showResolutionHubDialog }?.let { activePaperForHub ->
        AuditResolutionHubDialog(
            paper = activePaperForHub,
            initialFeedbackText = initialAuditFeedbackText,
            onDismiss = { showResolutionHubDialog = false },
            onUpdateQuestion = { updatedQ ->
                viewModel.updateQuestion(updatedQ)
            },
            onDeleteQuestion = { qNum ->
                viewModel.deleteQuestion(qNum)
            },
            onBatchUpdateKeys = { fixes ->
                viewModel.batchUpdateKeysAndExplanations(fixes)
            }
        )
    }
}
