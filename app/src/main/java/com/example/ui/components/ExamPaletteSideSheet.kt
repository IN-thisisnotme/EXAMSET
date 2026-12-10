package com.example.ui.components

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import com.example.model.McqQuestion
import com.example.ui.theme.ExamTheme

private enum class MasterFilterMode {
    ALL,
    MISSING_KEY,
    MISSING_EXP,
    MISSING_OPTION,
    MODIFIED
}

/**
 * Slide-Over Exam Question Palette & Content Navigator.
 *
 * Tailored specifically for large question sets (100–150+ questions for UPSC, State PCS, JE/AE).
 * - Slides smoothly from the right edge with a backdrop scrim.
 * - Supports Master Navigator mode (editorial health: complete keys, explanations, diffs).
 * - Supports CBT Exam mode (TCS iON standard: Answered, Not Answered, Marked for Review, Not Visited).
 * - Full multi-column vertical grid for effortless one-handed thumb navigation.
 */
@Composable
fun ExamPaletteSideSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    questions: List<McqQuestion>,
    currentQuestionNum: Int? = null,
    // Master View options:
    paperTitle: String = "Question Paper",
    setNumber: String = "Set A",
    isEditMode: Boolean = false,
    modifiedQuestionNums: Set<Int> = emptySet(),
    onQuestionClick: (questionIndex: Int, questionNum: Int) -> Unit,
    onScrollToTop: (() -> Unit)? = null,
    onScrollToAnswerKey: (() -> Unit)? = null,
    // CBT Exam options:
    isCbtMode: Boolean = false,
    candidateName: String = "Candidate",
    rollNumber: String = "0000000001",
    systemNodeId: String = "C-104 • LAB 2",
    answers: Map<Int, String> = emptyMap(),
    markedForReview: Set<Int> = emptySet(),
    visitedQuestions: Set<Int> = emptySet(),
    modifier: Modifier = Modifier
) {
    val overlayHost = LocalExamSetOverlayHost.current
    val sheetKey = remember(isCbtMode) { if (isCbtMode) "exam_palette_cbt" else "exam_palette_master" }

    val panelContent: @Composable (PaddingValues) -> Unit = { safePadding ->
        ExamPaletteSheetContent(
            isOpen = isOpen,
            onDismiss = onDismiss,
            questions = questions,
            currentQuestionNum = currentQuestionNum,
            paperTitle = paperTitle,
            setNumber = setNumber,
            isEditMode = isEditMode,
            modifiedQuestionNums = modifiedQuestionNums,
            onQuestionClick = onQuestionClick,
            onScrollToTop = onScrollToTop,
            onScrollToAnswerKey = onScrollToAnswerKey,
            isCbtMode = isCbtMode,
            candidateName = candidateName,
            rollNumber = rollNumber,
            systemNodeId = systemNodeId,
            answers = answers,
            markedForReview = markedForReview,
            visitedQuestions = visitedQuestions,
            safePadding = safePadding,
            modifier = modifier
        )
    }

    if (overlayHost != null) {
        androidx.compose.runtime.DisposableEffect(overlayHost, sheetKey) {
            onDispose { overlayHost.remove(sheetKey) }
        }
        SideEffect {
            overlayHost.updateSheet(
                key = sheetKey,
                visible = isOpen,
                testTag = "exam_palette_side_sheet_container",
                onDismiss = onDismiss,
                content = { safePadding ->
                    // [DEPRECATED 2026-12-02] Reason: Guarding inner content with if (isOpen) cleared sheet visuals mid-exit before AnimatedVisibility slideOut completed. Restore if: instant disappearance without exit slide is desired.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("exam_palette_side_sheet_container"),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        panelContent(safePadding)
                    }
                }
            )
        }
        return
    }

    if (!isOpen) return
    BackHandler(enabled = isOpen) { onDismiss() }

    // [DEPRECATED 2026-11-30] Reason: Secondary Dialog windows suppress or mis-dispatch bottom WindowInsets on HyperOS/MIUI, clipping Top & Answer Key footers. Hosted via ExamSetOverlayHost in Activity window instead. Restore if: rendered outside Activity content.
    // Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { ... }
    val safePadding = rememberStableSafeDrawingPadding()
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("exam_palette_side_sheet_container")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterEnd
        ) {
            panelContent(safePadding)
        }
    }
}

@Composable
private fun ExamPaletteSheetContent(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    questions: List<McqQuestion>,
    currentQuestionNum: Int?,
    paperTitle: String,
    setNumber: String,
    isEditMode: Boolean,
    modifiedQuestionNums: Set<Int>,
    onQuestionClick: (questionIndex: Int, questionNum: Int) -> Unit,
    onScrollToTop: (() -> Unit)?,
    onScrollToAnswerKey: (() -> Unit)?,
    isCbtMode: Boolean,
    candidateName: String,
    rollNumber: String,
    systemNodeId: String,
    answers: Map<Int, String>,
    markedForReview: Set<Int>,
    visitedQuestions: Set<Int>,
    safePadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val layoutDirection = LocalLayoutDirection.current

    var masterFilter by remember { mutableStateOf(MasterFilterMode.ALL) }

    val filteredQuestionsWithOriginalIndex = remember(questions, masterFilter, modifiedQuestionNums) {
        questions.mapIndexed { idx, q -> Pair(idx, q) }.filter { (_, q) ->
            when (masterFilter) {
                MasterFilterMode.ALL -> true
                MasterFilterMode.MISSING_KEY -> q.correctAnswer.isNullOrBlank()
                MasterFilterMode.MISSING_EXP -> q.explanation.isNullOrBlank()
                MasterFilterMode.MISSING_OPTION -> q.options.hasMissingOptions
                MasterFilterMode.MODIFIED -> modifiedQuestionNums.contains(q.num)
            }
        }
    }

    // Stats calculations
    val totalCount = questions.size
    val missingKeyCount = remember(questions) { questions.count { it.correctAnswer.isNullOrBlank() } }
    val missingExpCount = remember(questions) { questions.count { it.explanation.isNullOrBlank() } }
    val missingOptionCount = remember(questions) { questions.count { it.options.hasMissingOptions } }
    val completeCount = remember(questions) { questions.count { !it.correctAnswer.isNullOrBlank() && !it.explanation.isNullOrBlank() } }

    // Authentic TCS iON 5-State breakdown
    val answeredCount = remember(questions, answers, markedForReview) {
        questions.count { answers[it.num]?.isNotBlank() == true && !markedForReview.contains(it.num) }
    }
    val notAnsweredCount = remember(questions, answers, markedForReview, visitedQuestions) {
        questions.count { visitedQuestions.contains(it.num) && answers[it.num].isNullOrBlank() && !markedForReview.contains(it.num) }
    }
    val markedCount = remember(questions, answers, markedForReview) {
        questions.count { answers[it.num].isNullOrBlank() && markedForReview.contains(it.num) }
    }
    val ansMarkedCount = remember(questions, answers, markedForReview) {
        questions.count { answers[it.num]?.isNotBlank() == true && markedForReview.contains(it.num) }
    }
    val notVisitedCount = remember(questions, visitedQuestions) {
        questions.count { !visitedQuestions.contains(it.num) }
    }

    val readableAccent = if (colors.isDark) colors.inkBold else colors.tealDark

    val topSafeInset = safePadding.calculateTopPadding()
    val bottomSafeInset = safePadding.calculateBottomPadding()
    val endSafeInset = safePadding.calculateEndPadding(layoutDirection)

    // [DEPRECATED 2026-12-01] Reason: Top/bottom safe padding inside Surface caused the opaque side sheet panel to extend behind and cover the status bar. Moved outside Surface before fillMaxHeight(). Restore if: edge-to-edge full-height sheet Surface is desired.
    Surface(
        shape = RoundedCornerShape(topStart = tokens.dialogRadius, bottomStart = tokens.dialogRadius),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 16.dp,
        modifier = modifier
            .padding(top = topSafeInset, bottom = bottomSafeInset, end = endSafeInset)
            .fillMaxWidth(0.88f)
            .widthIn(max = 400.dp)
            .fillMaxHeight()
            .testTag("exam_palette_side_sheet_panel")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactHeight = maxHeight < 480.dp
            val availableGridWidthDp = (maxWidth.value - 32f).coerceAtLeast(180f)
            val gridColumns = ((availableGridWidthDp + 8f) / (48f + 8f)).toInt().coerceIn(3, 6)
            val paletteGridState = rememberLazyGridState()
            LaunchedEffect(isOpen, currentQuestionNum, masterFilter, filteredQuestionsWithOriginalIndex.size) {
                if (isOpen && currentQuestionNum != null) {
                    val idx = filteredQuestionsWithOriginalIndex.indexOfFirst { it.second.num == currentQuestionNum }
                    if (idx >= 0) {
                        paletteGridState.scrollToItem(idx)
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Top Header Row (sheet already starts cleanly below status bar)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (isCompactHeight) 6.dp else 10.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = colors.teal.copy(alpha = 0.15f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isCbtMode) Icons.Default.Quiz else Icons.Default.FilterList,
                                        contentDescription = null,
                                        tint = colors.teal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isCbtMode) "Exam Question Palette" else "Question Navigator",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isCbtMode) "$totalCount Questions • Standard CBT Mode" else "$setNumber • $totalCount Questions",
                            fontSize = 11.5.sp,
                            color = colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 36.dp)
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(tokens.minTouchTarget)
                            .testTag("side_palette_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Palette",
                            tint = colors.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else tokens.spacingSm))
                HorizontalDivider(color = colors.border, thickness = 0.6.dp)
                Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else tokens.spacingSm))

                // Mode-specific Overview / Legend Section
                if (isCbtMode) {
                    if (!isCompactHeight) {
                    // Candidate Identity Details (TCS iON Standard)
                    Surface(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        color = tokens.cardContainerColor(colors),
                        border = tokens.cardBorderStroke(colors),
                        shadowElevation = tokens.cardShadowElevation(colors),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.size(width = 38.dp, height = 44.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Quiz,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = colors.teal
                                    )
                                    Text("PHOTO", fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, color = colors.muted)
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = candidateName.ifBlank { "Candidate" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Roll: $rollNumber",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.muted
                                )
                                Text(
                                    text = "System: $systemNodeId",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.teal
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    }

                    // CBT Exam Legend & Real-Time Counters (TCS iON Standard 5 States)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CbtLegendPill(
                                color = Color(0xFF22C55E),
                                label = "Answered",
                                count = answeredCount,
                                colors = colors,
                                modifier = Modifier.weight(1f)
                            )
                            CbtLegendPill(
                                color = Color(0xFFEF4444),
                                label = "Not Answered",
                                count = notAnsweredCount,
                                colors = colors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CbtLegendPill(
                                color = Color(0xFF7C3AED),
                                label = "Marked Review",
                                count = markedCount,
                                colors = colors,
                                modifier = Modifier.weight(1f)
                            )
                            CbtLegendPill(
                                color = Color(0xFF94A3B8),
                                label = "Not Visited",
                                count = notVisitedCount,
                                colors = colors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        CbtLegendPill(
                            color = Color(0xFF7C3AED),
                            hasDot = true,
                            label = "Ans & Marked Review (Evaluated)",
                            count = ansMarkedCount,
                            colors = colors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    // Master View Diagnostic Filter Chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = masterFilter == MasterFilterMode.ALL,
                                onClick = { masterFilter = MasterFilterMode.ALL },
                                label = { Text("All ($totalCount)", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.teal.copy(alpha = 0.15f),
                                    selectedLabelColor = readableAccent
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = masterFilter == MasterFilterMode.MISSING_KEY,
                                onClick = { masterFilter = MasterFilterMode.MISSING_KEY },
                                label = { Text("No Key ($missingKeyCount)", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.badgeDangerBg,
                                    selectedLabelColor = colors.badgeDangerText
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = masterFilter == MasterFilterMode.MISSING_EXP,
                                onClick = { masterFilter = MasterFilterMode.MISSING_EXP },
                                label = { Text("No Exp ($missingExpCount)", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.badgeWarningBg,
                                    selectedLabelColor = colors.badgeWarningText
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = masterFilter == MasterFilterMode.MISSING_OPTION,
                                onClick = { masterFilter = MasterFilterMode.MISSING_OPTION },
                                label = { Text("No Option ($missingOptionCount)", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.amberLight,
                                    selectedLabelColor = colors.amber
                                )
                            )
                        }
                        if (isEditMode && modifiedQuestionNums.isNotEmpty()) {
                            item {
                                FilterChip(
                                    selected = masterFilter == MasterFilterMode.MODIFIED,
                                    onClick = { masterFilter = MasterFilterMode.MODIFIED },
                                    label = { Text("Edited (${modifiedQuestionNums.size})", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.amberLight,
                                        selectedLabelColor = colors.amber
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Master View Quality Status Legend
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).background(Color(0xFF10B981), CircleShape))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ready", fontSize = 10.5.sp, color = colors.muted, maxLines = 1, softWrap = false)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).background(Color(0xFFF59E0B), CircleShape))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("No Exp", fontSize = 10.5.sp, color = colors.muted, maxLines = 1, softWrap = false)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).background(Color(0xFFEF4444), CircleShape))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("No Key", fontSize = 10.5.sp, color = colors.muted, maxLines = 1, softWrap = false)
                        }
                        if (isEditMode) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).background(colors.amber, CircleShape))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edited", fontSize = 10.5.sp, color = colors.muted, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.border, thickness = 0.6.dp)
                Spacer(modifier = Modifier.height(10.dp))

                // Adaptive Multi-Column Vertical Question Matrix (guaranteed >= 48dp cells with zero right clipping)
                LazyVerticalGrid(
                    state = paletteGridState,
                    columns = GridCells.Fixed(gridColumns),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("side_palette_grid")
                ) {
                    itemsIndexed(
                        items = filteredQuestionsWithOriginalIndex,
                        key = { _, (origIdx, q) -> "palette_${origIdx}_${q.num}" }
                    ) { _, (origIdx, q) ->
                        val isCurrent = currentQuestionNum == q.num

                        val (bubbleBg, bubbleBorder, bubbleTextColor) = if (isCbtMode) {
                            // Authentic TCS 5-State
                            val isAnswered = answers[q.num]?.isNotBlank() == true
                            val isMarked = markedForReview.contains(q.num)
                            val isVisited = visitedQuestions.contains(q.num)
                            val isAnsMarked = isAnswered && isMarked

                            when {
                                isAnsMarked || isMarked -> Triple(
                                    Color(0xFF7C3AED),
                                    Color(0xFF6D28D9),
                                    Color.White
                                )
                                isAnswered -> Triple(
                                    Color(0xFF22C55E),
                                    Color(0xFF16A34A),
                                    Color.White
                                )
                                isVisited -> Triple(
                                    Color(0xFFEF4444),
                                    Color(0xFFDC2626),
                                    Color.White
                                )
                                else -> Triple(
                                    if (colors.isDark) colors.surfaceVariant else Color(0xFFE2E8F0),
                                    if (colors.isDark) colors.border else Color(0xFFCBD5E1),
                                    if (colors.isDark) colors.inkBold else Color(0xFF334155)
                                )
                            }
                        } else {
                            // Master Editorial State
                            val hasKey = !q.correctAnswer.isNullOrBlank()
                            val hasExp = !q.explanation.isNullOrBlank()
                            val hasMissingOption = q.options.hasMissingOptions
                            val isModified = modifiedQuestionNums.contains(q.num)

                            when {
                                isModified -> Triple(
                                    colors.badgeWarningBg,
                                    colors.amber,
                                    colors.badgeWarningText
                                )
                                !hasKey -> Triple(
                                    colors.badgeDangerBg,
                                    colors.red,
                                    colors.badgeDangerText
                                )
                                hasMissingOption -> Triple(
                                    colors.badgeWarningBg,
                                    colors.amber,
                                    colors.badgeWarningText
                                )
                                !hasExp -> Triple(
                                    colors.badgeWarningBg,
                                    colors.amber,
                                    colors.badgeWarningText
                                )
                                else -> Triple(
                                    colors.badgeSuccessBg,
                                    colors.green,
                                    colors.badgeSuccessText
                                )
                            }
                        }

                        val isAnsMarked = isCbtMode && answers[q.num]?.isNotBlank() == true && markedForReview.contains(q.num)

                        Surface(
                            onClick = {
                                onQuestionClick(origIdx, q.num)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = bubbleBg,
                            border = BorderStroke(
                                width = if (isCurrent) 2.5.dp else 1.dp,
                                color = if (isCurrent) (if (colors.isDark) Color(0xFF38BDF8) else Color(0xFF0F172A)) else bubbleBorder
                            ),
                            shadowElevation = if (isCurrent) 4.dp else 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = tokens.minTouchTarget)
                                .testTag("side_palette_bubble_${q.num}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = tokens.minTouchTarget),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${q.num}",
                                    fontSize = 13.sp,
                                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = bubbleTextColor,
                                    maxLines = 1,
                                    softWrap = false
                                )

                                if (isAnsMarked) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(3.dp)
                                            .size(7.dp)
                                            .background(Color(0xFF22C55E), CircleShape)
                                            .border(1.dp, Color.White, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }

                // Footer Quick-Jump Actions (Master Mode) or bottom safe padding (CBT Mode)
                if (!isCbtMode && (onScrollToTop != null || onScrollToAnswerKey != null)) {
                    Surface(
                        color = colors.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = colors.border, thickness = 0.7.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = if (isCompactHeight) 4.dp else 6.dp,
                                        bottom = safePadding.calculateBottomPadding() + if (isCompactHeight) 4.dp else 6.dp
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (onScrollToTop != null) {
                                    TextButton(
                                        onClick = {
                                            onScrollToTop()
                                            onDismiss()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.KeyboardArrowUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                            tint = if (colors.isDark) colors.green else colors.teal
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Top",
                                            fontSize = 12.5.sp,
                                            color = if (colors.isDark) colors.inkBold else colors.teal,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                if (onScrollToAnswerKey != null) {
                                    TextButton(
                                        onClick = {
                                            onScrollToAnswerKey()
                                            onDismiss()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.inkBold)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Answer Key", fontSize = 12.5.sp, color = colors.inkBold, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CbtLegendPill(
    color: Color,
    label: String,
    count: Int,
    colors: com.example.ui.theme.ExamColorPalette,
    modifier: Modifier = Modifier,
    hasDot: Boolean = false
) {
    val tokens = ExamTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.pillRadius),
        color = colors.surfaceVariant,
        border = BorderStroke(0.8.dp, colors.border),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(color, CircleShape)
                ) {
                    if (hasDot) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .align(Alignment.BottomEnd)
                                .background(Color(0xFF22C55E), CircleShape)
                                .border(0.5.dp, Color.White, CircleShape)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$count",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
