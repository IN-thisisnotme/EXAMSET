package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
// [DEPRECATED 2026-12-10] Reason: Dynamic navigationBarsPadding animates during system-bar hide/show transitions causing footer jump; use static displayCutout padding in fullscreen ActiveExamView. Restore if: ActiveExamView stops hiding systemBars.
// import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.McqQuestion
import com.example.model.QuestionPaper
import com.example.ui.ExamTimerMode
import com.example.ui.components.DualMatchCard
import com.example.ui.components.DualMatchParserHelper
import com.example.ui.components.ExamPaletteSideSheet
import com.example.ui.components.ImmersiveSystemBarsEffect
import com.example.ui.components.KnowledgeChromeTokens
import com.example.ui.components.LatexText
import com.example.ui.components.ReaderJumpChip
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.StatementQuestionView
import com.example.ui.components.SyncImmersiveDialogSystemBars
import com.example.ui.components.rememberFullscreenCutoutPadding
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.AnswerKeyMatcher
import com.example.util.ExamNumberGenerator
import com.example.util.QuestionFormatter
import com.example.util.UpscWorkspaceEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Screen 2: Authentic TCS iON Computer-Based Test (CBT) Active Exam Session.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ActiveExamView(
    paper: QuestionPaper,
    activeQuestions: List<McqQuestion>,
    answers: Map<Int, String>,
    positiveMarks: Double = 4.0,
    negativeMarks: Double = 1.0,
    timeSpentSeconds: Long,
    timeRemainingSeconds: Long,
    timerMode: ExamTimerMode,
    retryQuestionNumbers: List<Int>?,
    todayTestSeconds: Long = 0L,
    shuffleOptions: Boolean = false,
    sessionSeed: Long = 0L,
    initialInterfaceMode: ExamInterfaceMode = ExamInterfaceMode.TCS_CBT,
    onSelectAnswer: (Int, String) -> Unit,
    onSubmitExam: () -> Unit,
    onExitToOverview: () -> Unit,
    onSwitchToFull: () -> Unit,
    onOpenAnalytics: () -> Unit = {},
    timeSpentSecondsFlow: StateFlow<Long>? = null,
    timeRemainingSecondsFlow: StateFlow<Long>? = null,
    todayTestSecondsFlow: StateFlow<Long>? = null,
    onActiveQuestionChanged: (Int?) -> Unit = {},
    cbtFontScaleStep: Int = 0,
    onSetCbtFontScaleStep: (Int) -> Unit = {},
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() },
    bookmarkedQuestionKeys: Set<String> = emptySet(),
    onToggleUpscBookmark: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val activity = context as? android.app.Activity

    var interfaceMode by rememberSaveable(paper.id) { mutableStateOf(initialInterfaceMode) }
    // [DEPRECATED 2026-11-25] Reason: Session-only fontScaleDelta reset between papers/restarts. Restore if: per-session reset is desired:
    // var fontScaleDelta by remember { mutableIntStateOf(0) }
    var fontScaleDelta by remember(cbtFontScaleStep) {
        mutableIntStateOf(cbtFontScaleStep.coerceIn(-1, 1))
    }
    val activeItemKeys = remember(activeQuestions) {
        listOf("active_top_spacer") + activeQuestions.mapIndexed { idx, q -> "scroll_q_${idx}_${q.num}" }
    }
    val scrollListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "student:active:${paper.id}",
        itemKeys = activeItemKeys
    )

    val qFontSize = when (fontScaleDelta) {
        -1 -> 13.5.sp
        1 -> 18.sp
        else -> 15.5.sp
    }
    val optFontSize = when (fontScaleDelta) {
        -1 -> 12.5.sp
        1 -> 16.5.sp
        else -> 14.5.sp
    }
    val qLineHeight = when (fontScaleDelta) {
        -1 -> 20.sp
        1 -> 27.sp
        else -> 23.sp
    }
    val optLineHeight = when (fontScaleDelta) {
        -1 -> 18.sp
        1 -> 24.sp
        else -> 21.sp
    }

    var currentIndex by rememberSaveable(paper.id, retryQuestionNumbers) { mutableIntStateOf(0) }
    val currentQuestion = activeQuestions.getOrNull(currentIndex) ?: activeQuestions.first()

    val markedForReview = remember { mutableStateListOf<Int>() }
    val visitedQuestions = remember { mutableStateListOf<Int>().apply { add(currentQuestion.num) } }

    var pendingOption by remember(currentQuestion.num) {
        mutableStateOf(answers[currentQuestion.num] ?: "")
    }

    var isSavingNext by remember { mutableStateOf(false) }
    // [DEPRECATED 2026-12-10] Reason: Defaulting isFullscreen to false forced status/nav bars open inside ActiveExamView and caused inset jumps when HomeScreen hid chrome. Default to true for zero-flicker full screen on entry. Restore if: user-preference non-fullscreen start is added.
    // var isFullscreen by remember { mutableStateOf(false) }
    var isFullscreen by rememberSaveable(paper.id) { mutableStateOf(true) }
    val fullscreenCutoutPadding = rememberFullscreenCutoutPadding()
    val layoutDirection = LocalLayoutDirection.current
    val isFreshExamStart = remember(paper.id, retryQuestionNumbers) {
        (timeSpentSecondsFlow?.value ?: timeSpentSeconds) <= 2L && answers.isEmpty()
    }
    var readinessCountdown by remember(paper.id, retryQuestionNumbers) {
        mutableIntStateOf(if (isFreshExamStart) 3 else 0)
    }

    LaunchedEffect(readinessCountdown) {
        if (readinessCountdown > 0) {
            delay(1000L)
            readinessCountdown = (readinessCountdown - 1).coerceAtLeast(0)
        }
    }

    var showSubmitConfirmDialog by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var showCbtPaletteSideSheet by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleResumed by remember {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        )
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isLifecycleResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var scrolledQuestionNum by remember(activeQuestions) {
        mutableStateOf(activeQuestions.firstOrNull()?.num)
    }
    LaunchedEffect(scrollListState, activeQuestions) {
        snapshotFlow { scrollListState.firstVisibleItemIndex }
            .collect { firstIdx ->
                if (activeQuestions.isNotEmpty()) {
                    val qIdx = (firstIdx - 1).coerceIn(0, activeQuestions.lastIndex)
                    scrolledQuestionNum = activeQuestions.getOrNull(qIdx)?.num
                } else {
                    scrolledQuestionNum = null
                }
            }
    }

    LaunchedEffect(
        isLifecycleResumed,
        readinessCountdown,
        showSubmitConfirmDialog,
        showExitConfirmDialog,
        showCbtPaletteSideSheet,
        interfaceMode,
        currentQuestion.num,
        scrolledQuestionNum
    ) {
        val activeNum = if (
            !isLifecycleResumed ||
            readinessCountdown > 0 ||
            showSubmitConfirmDialog ||
            showExitConfirmDialog ||
            showCbtPaletteSideSheet
        ) {
            null
        } else if (interfaceMode == ExamInterfaceMode.TCS_CBT) {
            currentQuestion.num
        } else {
            scrolledQuestionNum
        }
        onActiveQuestionChanged(activeNum)
    }

    DisposableEffect(Unit) {
        onDispose {
            onActiveQuestionChanged(null)
        }
    }

    // [DEPRECATED 2026-12-10] Reason: Replaced direct WindowCompat effect lacking SHORT_EDGES & dialog propagation with shared ImmersiveSystemBarsEffect. Restore if: custom test-only window bar flags are needed.
    // LaunchedEffect(isFullscreen) { ... }
    ImmersiveSystemBarsEffect(enabled = isFullscreen, lightSystemBars = !colors.isDark)

    val totalQuestions = activeQuestions.size
    val answeredCount = activeQuestions.count { answers[it.num]?.isNotBlank() == true && it.num !in markedForReview }
    val notAnsweredCount = activeQuestions.count { it.num in visitedQuestions && answers[it.num].isNullOrBlank() && it.num !in markedForReview }
    val markedOnlyCount = activeQuestions.count { answers[it.num].isNullOrBlank() && it.num in markedForReview }
    val ansMarkedCount = activeQuestions.count { answers[it.num]?.isNotBlank() == true && it.num in markedForReview }
    val notVisitedCount = activeQuestions.count { it.num !in visitedQuestions }

    BackHandler {
        when {
            showCbtPaletteSideSheet -> showCbtPaletteSideSheet = false
            showSubmitConfirmDialog -> showSubmitConfirmDialog = false
            showExitConfirmDialog -> showExitConfirmDialog = false
            isFullscreen -> isFullscreen = false
            else -> showExitConfirmDialog = true
        }
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            containerColor = colors.surface,
            icon = {
                SyncImmersiveDialogSystemBars(enabled = isFullscreen, lightSystemBars = !colors.isDark)
                Icon(Icons.Default.Info, contentDescription = null, tint = colors.teal)
            },
            title = { Text("Pause or Exit Test?", fontWeight = FontWeight.Bold, color = colors.inkBold) },
            text = { Text("Your saved answers are preserved. You can resume anytime from the exam overview.", color = colors.ink) },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirmDialog = false
                        onExitToOverview()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryButtonBg,
                        contentColor = colors.primaryButtonText
                    )
                ) {
                    Text("Exit to Overview", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExitConfirmDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.teal)
                ) {
                    Text("Resume Test")
                }
            }
        )
    }

    if (showSubmitConfirmDialog) {
        val summaryPurple = if (colors.isDark) Color(0xFFC084FC) else Color(0xFF7C3AED)
        AlertDialog(
            onDismissRequest = { showSubmitConfirmDialog = false },
            containerColor = colors.surface,
            title = {
                SyncImmersiveDialogSystemBars(enabled = isFullscreen, lightSystemBars = !colors.isDark)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Assessment, contentDescription = null, tint = colors.teal)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Examination Summary",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = colors.inkBold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${paper.metadata.title.ifBlank { "Examination Paper" }} • ${ExamNumberGenerator.formatSetDisplayLabel(paper.metadata.setNumber)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.muted
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, colors.border),
                        color = colors.surfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TcsSummaryRow(label = "Total Questions", value = "$totalQuestions", color = colors.inkBold)
                            TcsSummaryRow(label = "Answered", value = "$answeredCount", color = colors.green)
                            TcsSummaryRow(label = "Not Answered", value = "$notAnsweredCount", color = colors.red)
                            TcsSummaryRow(label = "Marked for Review", value = "$markedOnlyCount", color = summaryPurple)
                            TcsSummaryRow(label = "Ans & Marked for Review", value = "$ansMarkedCount", color = summaryPurple)
                            TcsSummaryRow(label = "Not Visited", value = "$notVisitedCount", color = colors.muted)
                        }
                    }

                    if (notAnsweredCount + notVisitedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.badgeDangerBg,
                            border = BorderStroke(0.8.dp, colors.red)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = colors.red, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Notice: ${notAnsweredCount + notVisitedCount} question(s) are unattempted.",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.badgeDangerText
                                )
                            }
                        }
                    }

                    Text(
                        text = "Are you sure you want to submit? After submission you will not be able to change your answers.",
                        fontSize = 12.sp,
                        color = colors.ink
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showSubmitConfirmDialog = false
                        onSubmitExam()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (colors.isDark) Color(0xFF059669) else Color(0xFF0F172A),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_submit_test_button")
                ) {
                    Text("Yes, Submit Test", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showSubmitConfirmDialog = false },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.teal),
                    border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.6f))
                ) {
                    Text("Resume Test")
                }
            }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideLandscape = maxWidth >= 560.dp && maxWidth > maxHeight
        val isExpandedTablet = maxWidth >= 840.dp
        val isDistractionFree = tokens.distractionFreeReading
        val submitBtnBg = if (colors.isDark) Color(0xFF059669) else Color(0xFF0F172A)
        val submitBtnContent = contrastOn(submitBtnBg, darkContent = colors.inkBold, lightContent = Color.White)
        val selectedOptionBg = if (colors.isDark) Color(0xFF172554) else Color(0xFFEFF6FF)
        val selectedOptionBorder = if (colors.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
        val selectedOptionText = if (colors.isDark) Color(0xFFDBEAFE) else Color(0xFF1E3A8A)
        val reviewPurple = if (colors.isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        val clearOrange = if (colors.isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
        val unvisitedBg = if (colors.isDark) colors.surfaceVariant else Color(0xFFE2E8F0)
        val unvisitedText = if (colors.isDark) colors.inkBold else Color(0xFF334155)
        val currentStripBorder = if (colors.isDark) Color(0xFF38BDF8) else Color(0xFF0F172A)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            // Top Header Bar
            Surface(
                color = Color(0xFF0F172A),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 8.dp + fullscreenCutoutPadding.calculateStartPadding(layoutDirection),
                            end = 8.dp + fullscreenCutoutPadding.calculateEndPadding(layoutDirection),
                            top = 4.dp + fullscreenCutoutPadding.calculateTopPadding(),
                            bottom = 4.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = true)
                    ) {
                        IconButton(
                            onClick = { showExitConfirmDialog = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Exit to Overview",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        Column {
                            Text(
                                text = paper.metadata.subject.ifBlank { paper.metadata.title.ifBlank { "Examination" } },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (interfaceMode == ExamInterfaceMode.TCS_CBT) "Q ${currentIndex + 1} / $totalQuestions" else "$answeredCount / $totalQuestions answered",
                                fontSize = 10.5.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(0.6.dp, Color(0xFF334155))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                listOf(-1 to "A-", 0 to "A", 1 to "A+").forEach { (step, label) ->
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                fontScaleDelta = step
                                                onSetCbtFontScaleStep(step)
                                            }
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (fontScaleDelta == step) FontWeight.ExtraBold else FontWeight.Medium,
                                            color = if (fontScaleDelta == step) Color(0xFF38BDF8) else Color(0xFF94A3B8)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                interfaceMode = if (interfaceMode == ExamInterfaceMode.TCS_CBT) {
                                    ExamInterfaceMode.SCROLLABLE_PAPER
                                } else {
                                    ExamInterfaceMode.TCS_CBT
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = if (interfaceMode == ExamInterfaceMode.TCS_CBT) Color(0xFF1E3A8A) else Color(0xFF0F766E),
                            border = BorderStroke(0.8.dp, if (interfaceMode == ExamInterfaceMode.TCS_CBT) Color(0xFF3B82F6) else Color(0xFF14B8A6)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (interfaceMode == ExamInterfaceMode.TCS_CBT) "Paper" else "CBT",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        ExamHeaderTimerLeaf(
                            timerMode = timerMode,
                            timeSpentSecondsFlow = timeSpentSecondsFlow,
                            timeRemainingSecondsFlow = timeRemainingSecondsFlow,
                            fallbackTimeSpentSeconds = timeSpentSeconds,
                            fallbackTimeRemainingSeconds = timeRemainingSeconds
                        )

                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen Mode",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { showCbtPaletteSideSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("cbt_header_palette_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Apps,
                                contentDescription = "Open CBT Palette",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (interfaceMode == ExamInterfaceMode.TCS_CBT) {
                if (!isDistractionFree && !isExpandedTablet) {
                    Surface(
                        color = colors.surface,
                        border = BorderStroke(0.6.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = if (isWideLandscape) 2.dp else 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(activeQuestions, key = { idx, q -> "cbt_strip_${idx}_${q.num}" }) { idx, q ->
                            val isCurrent = idx == currentIndex
                            val isAnswered = answers[q.num]?.isNotBlank() == true
                            val isMarked = markedForReview.contains(q.num)
                            val isVisited = visitedQuestions.contains(q.num)
                            val isAnsMarked = isAnswered && isMarked

                            val (bg, textCol) = when {
                                isAnsMarked || isMarked -> Pair(Color(0xFF7C3AED), Color.White)
                                isAnswered -> Pair(Color(0xFF22C55E), Color.White)
                                isVisited -> Pair(Color(0xFFEF4444), Color.White)
                                else -> Pair(unvisitedBg, unvisitedText)
                            }

                            ReaderJumpChip(
                                label = "${q.num}",
                                isFocused = isCurrent,
                                containerColor = bg,
                                contentColor = textCol,
                                borderColor = if (isCurrent) currentStripBorder else Color.Transparent,
                                borderWidth = if (isCurrent) 2.dp else 0.8.dp,
                                cornerRadius = 6.dp,
                                badgeDotColor = if (isAnsMarked) Color(0xFF22C55E) else null,
                                onClick = {
                                    currentIndex = idx
                                    if (!visitedQuestions.contains(q.num)) visitedQuestions.add(q.num)
                                }
                            )
                        }
                    }
                }
                }

                val posStr = if (positiveMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "+%.0f", positiveMarks) else String.format(java.util.Locale.US, "+%.2f", positiveMarks)
                val negStr = if (negativeMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "-%.0f", negativeMarks) else String.format(java.util.Locale.US, "-%.2f", negativeMarks)
                val isCurrentMsq = remember(currentQuestion) { AnswerKeyMatcher.isMultiSelect(currentQuestion) }

                val questionMetaHeader: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Question No. ${currentQuestion.num}",
                            fontSize = if (isWideLandscape) 14.5.sp else 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold,
                            maxLines = 1,
                            softWrap = false
                        )

                        if (isCurrentMsq) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.amberLight,
                                border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("cbt_msq_badge_${currentQuestion.num}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckBox,
                                        contentDescription = null,
                                        tint = colors.amber,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "MSQ • Select all that apply",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.amber,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (!isDistractionFree) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.badgeSuccessBg) {
                                    Text(
                                        text = "$posStr Mark",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.badgeSuccessText,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.badgeDangerBg) {
                                    Text(
                                        text = "$negStr Penalty",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.badgeDangerText,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        val currentUpscKey = remember(currentQuestion.question) {
                            UpscWorkspaceEngine.buildQuestionKey(currentQuestion.question)
                        }
                        val isUpscBookmarked = currentUpscKey in bookmarkedQuestionKeys
                        Surface(
                            onClick = { onToggleUpscBookmark(currentUpscKey) },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = if (isUpscBookmarked) colors.amber else colors.surfaceVariant,
                            border = BorderStroke(0.9.dp, if (isUpscBookmarked) colors.amber else colors.border),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("upsc_bookmark_active_${currentQuestion.num}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isUpscBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = if (isUpscBookmarked) "Remove UPSC Bookmark" else "Bookmark in UPSC Studio",
                                    tint = if (isUpscBookmarked) contrastOn(colors.amber) else colors.inkBold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isUpscBookmarked) "Saved" else "Save",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUpscBookmarked) contrastOn(colors.amber) else colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                val questionStemCard: @Composable () -> Unit = {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(tokens.cardRadius),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(1.dp), colors.border),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation)
                    ) {
                        Column(modifier = Modifier.padding(if (isWideLandscape) tokens.spacingSm else tokens.cardPaddingHorizontal)) {
                            val arParts = QuestionFormatter.parseAssertionReason(currentQuestion.question)
                            val dualMatch = if (arParts == null) DualMatchParserHelper.parse(currentQuestion.question) else null
                            val statementParts = if (arParts == null && dualMatch == null) {
                                QuestionFormatter.parseStatementQuestion(currentQuestion.question)
                            } else null
                            if (arParts != null) {
                                if (!arParts.leadIn.isNullOrBlank()) {
                                    LatexText(
                                        text = arParts.leadIn,
                                        fontSize = qFontSize,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.muted,
                                        lineHeight = qLineHeight
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(0.8.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(10.dp)) {
                                        Text("Assertion (A): ", fontWeight = FontWeight.Bold, fontSize = qFontSize, color = colors.teal)
                                        LatexText(text = arParts.assertion, fontSize = qFontSize, color = colors.inkBold, lineHeight = qLineHeight)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(0.8.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(10.dp)) {
                                        Text("Reason (R): ", fontWeight = FontWeight.Bold, fontSize = qFontSize, color = colors.amber)
                                        LatexText(text = arParts.reason, fontSize = qFontSize, color = colors.inkBold, lineHeight = qLineHeight)
                                    }
                                }
                            } else if (dualMatch != null) {
                                DualMatchCard(data = dualMatch)
                            } else if (statementParts != null) {
                                StatementQuestionView(
                                    parts = statementParts,
                                    bodyFontSize = qFontSize,
                                    bodyLineHeight = qLineHeight
                                )
                            } else {
                                LatexText(
                                    text = currentQuestion.question,
                                    fontSize = qFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    lineHeight = qLineHeight
                                )
                            }

                            if (!currentQuestion.formula.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = currentQuestion.formula ?: "",
                                        fontFamily = com.example.ui.theme.MonospaceFontFamily,
                                        fontSize = 13.sp,
                                        color = colors.teal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                val optionsListColumn: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isWideLandscape) 6.dp else 8.dp)
                    ) {
                        val rawOptions = listOfNotNull(
                            "A" to currentQuestion.options.a,
                            "B" to currentQuestion.options.b,
                            "C" to currentQuestion.options.c,
                            "D" to currentQuestion.options.d,
                            if (currentQuestion.options.e.isNotBlank()) "E" to currentQuestion.options.e else null
                        )

                        rawOptions.forEach { (key, optText) ->
                            if (optText.isNotBlank()) {
                                val isSelected = if (isCurrentMsq) {
                                    AnswerKeyMatcher.containsOption(pendingOption, key)
                                } else {
                                    pendingOption.equals(key, ignoreCase = true)
                                }
                                Surface(
                                    onClick = {
                                        pendingOption = if (isCurrentMsq) {
                                            AnswerKeyMatcher.toggleSelection(pendingOption, key)
                                        } else {
                                            key
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) selectedOptionBg else colors.surface,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.8.dp else 1.dp,
                                        color = if (isSelected) selectedOptionBorder else colors.border
                                    ),
                                    shadowElevation = if (isSelected && !colors.isDark) 1.dp else 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("option_${key}_q${currentQuestion.num}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (isWideLandscape) 12.dp else 14.dp,
                                            vertical = if (isWideLandscape) 9.dp else 12.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isCurrentMsq && isSelected -> Icons.Default.CheckBox
                                                isCurrentMsq -> Icons.Default.CheckBoxOutlineBlank
                                                isSelected -> Icons.Default.RadioButtonChecked
                                                else -> Icons.Default.RadioButtonUnchecked
                                            },
                                            contentDescription = if (isCurrentMsq) {
                                                if (isSelected) "Option $key checked" else "Option $key unchecked"
                                            } else null,
                                            tint = if (isSelected) selectedOptionBorder else colors.muted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        LatexText(
                                            text = "$key. $optText",
                                            fontSize = optFontSize,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) selectedOptionText else colors.inkBold,
                                            lineHeight = optLineHeight,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isExpandedTablet) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = tokens.spacingMd, vertical = tokens.spacingSm),
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacingMd)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                        ) {
                            questionMetaHeader()
                            questionStemCard()
                            optionsListColumn()
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (!isDistractionFree) {
                            Surface(
                                shape = RoundedCornerShape(tokens.cardRadius),
                                color = colors.surface,
                                border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(0.8.dp), colors.border),
                                modifier = Modifier
                                    .width(236.dp)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(tokens.spacingSm),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Question Palette",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkBold
                                    )
                                    Text(
                                        text = "$answeredCount answered • ${markedOnlyCount + ansMarkedCount} review",
                                        fontSize = 11.sp,
                                        color = colors.muted
                                    )
                                    LazyColumn(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val chunked = activeQuestions.mapIndexed { idx, q -> idx to q }.chunked(4)
                                        items(chunked.size) { rowIdx ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                chunked[rowIdx].forEach { (idx, q) ->
                                                    val isCurrent = idx == currentIndex
                                                    val isAnswered = answers[q.num]?.isNotBlank() == true
                                                    val isMarked = markedForReview.contains(q.num)
                                                    val isVisited = visitedQuestions.contains(q.num)
                                                    val (bg, textCol) = when {
                                                        isMarked -> Pair(Color(0xFF7C3AED), Color.White)
                                                        isAnswered -> Pair(Color(0xFF22C55E), Color.White)
                                                        isVisited -> Pair(Color(0xFFEF4444), Color.White)
                                                        else -> Pair(unvisitedBg, unvisitedText)
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            currentIndex = idx
                                                            if (!visitedQuestions.contains(q.num)) visitedQuestions.add(q.num)
                                                        },
                                                        shape = RoundedCornerShape(tokens.pillRadius),
                                                        color = bg,
                                                        border = BorderStroke(if (isCurrent) 2.dp else 0.8.dp, if (isCurrent) currentStripBorder else Color.Transparent),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = "${q.num}",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = textCol
                                                            )
                                                        }
                                                    }
                                                }
                                                repeat(4 - chunked[rowIdx].size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (isWideLandscape) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.47f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            questionMetaHeader()
                            questionStemCard()
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.53f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            optionsListColumn()
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = tokens.spacingMd),
                        verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                    ) {
                        item { Spacer(modifier = Modifier.height(6.dp)) }
                        item { questionMetaHeader() }
                        item { questionStemCard() }
                        item { optionsListColumn() }
                        item { Spacer(modifier = Modifier.height(14.dp)) }
                    }
                }

                val onMarkReviewNext: () -> Unit = {
                    if (pendingOption.isNotBlank()) {
                        onSelectAnswer(currentQuestion.num, pendingOption)
                    }
                    if (!markedForReview.contains(currentQuestion.num)) {
                        markedForReview.add(currentQuestion.num)
                    }
                    if (currentIndex < activeQuestions.size - 1) {
                        currentIndex++
                        if (!visitedQuestions.contains(activeQuestions[currentIndex].num)) {
                            visitedQuestions.add(activeQuestions[currentIndex].num)
                        }
                    }
                }
                val onClearResponse: () -> Unit = {
                    pendingOption = ""
                    onSelectAnswer(currentQuestion.num, "")
                    markedForReview.remove(currentQuestion.num)
                }
                val onSaveNext: () -> Unit = {
                    coroutineScope.launch {
                        isSavingNext = true
                        val saveLatencyMs = tokens.motionDurationMs(260).toLong().coerceAtLeast(80L)
                        delay(saveLatencyMs)
                        onSelectAnswer(currentQuestion.num, pendingOption)
                        markedForReview.remove(currentQuestion.num)
                        isSavingNext = false

                        if (currentIndex < activeQuestions.size - 1) {
                            currentIndex++
                            if (!visitedQuestions.contains(activeQuestions[currentIndex].num)) {
                                visitedQuestions.add(activeQuestions[currentIndex].num)
                            }
                        } else {
                            showSubmitConfirmDialog = true
                        }
                    }
                }
                val onPrevious: () -> Unit = {
                    if (currentIndex > 0) {
                        currentIndex--
                        if (!visitedQuestions.contains(activeQuestions[currentIndex].num)) {
                            visitedQuestions.add(activeQuestions[currentIndex].num)
                        }
                    }
                }

                Surface(
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        // [DEPRECATED 2026-12-10] Reason: Dynamic navigationBarsPadding caused animated footer jump during fullscreen system bar hiding; use static displayCutout clearance. Restore if: non-fullscreen footer needed.
                        // .navigationBarsPadding()
                        .padding(
                            start = fullscreenCutoutPadding.calculateStartPadding(layoutDirection),
                            end = fullscreenCutoutPadding.calculateEndPadding(layoutDirection),
                            bottom = fullscreenCutoutPadding.calculateBottomPadding()
                        )
                ) {
                    if (isWideLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onPrevious,
                                enabled = currentIndex > 0,
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colors.inkBold,
                                    disabledContentColor = colors.muted.copy(alpha = 0.5f)
                                ),
                                border = BorderStroke(1.dp, if (currentIndex > 0) colors.border else colors.border.copy(alpha = 0.4f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("← Prev", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = onMarkReviewNext,
                                border = BorderStroke(1.2.dp, reviewPurple),
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = reviewPurple),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1.05f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Review & Next", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = onClearResponse,
                                border = BorderStroke(1.dp, clearOrange),
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = clearOrange),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(0.7f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Clear", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            Button(
                                onClick = onSaveNext,
                                enabled = !isSavingNext,
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2563EB),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .heightIn(min = 48.dp)
                            ) {
                                if (isSavingNext) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Saving...", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                } else {
                                    Text(
                                        text = if (currentIndex == activeQuestions.size - 1) "Save & Submit" else "Save & Next",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Button(
                                onClick = { showSubmitConfirmDialog = true },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = submitBtnBg,
                                    contentColor = submitBtnContent
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    "Submit ($answeredCount/$totalQuestions)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onMarkReviewNext,
                                    border = BorderStroke(1.2.dp, reviewPurple),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = reviewPurple),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        "Review & Next",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                OutlinedButton(
                                    onClick = onClearResponse,
                                    border = BorderStroke(1.dp, clearOrange),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = clearOrange),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        "Clear",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Button(
                                    onClick = onSaveNext,
                                    enabled = !isSavingNext,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF2563EB),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    if (isSavingNext) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            "Saving...",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    } else {
                                        Text(
                                            text = if (currentIndex == activeQuestions.size - 1) "Save & Submit" else "Save & Next",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onPrevious,
                                    enabled = currentIndex > 0,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = colors.inkBold,
                                        disabledContentColor = colors.muted.copy(alpha = 0.5f)
                                    ),
                                    border = BorderStroke(1.dp, if (currentIndex > 0) colors.border else colors.border.copy(alpha = 0.4f)),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        "← Previous",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Button(
                                    onClick = { showSubmitConfirmDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = submitBtnBg,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        "Submit Test ($answeredCount/$totalQuestions)",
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
                if (!isDistractionFree) {
                Surface(
                    color = colors.surface,
                    border = BorderStroke(0.6.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = if (isWideLandscape) 2.dp else 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(activeQuestions, key = { idx, q -> "scroll_strip_${idx}_${q.num}" }) { idx, q ->
                            val isAnswered = answers[q.num]?.isNotBlank() == true
                            val isMarked = markedForReview.contains(q.num)
                            val bg = when {
                                isMarked -> Color(0xFF7C3AED)
                                isAnswered -> Color(0xFF22C55E)
                                else -> unvisitedBg
                            }
                            val textCol = if (isAnswered || isMarked) Color.White else unvisitedText

                            ReaderJumpChip(
                                label = "${q.num}",
                                isFocused = false,
                                containerColor = bg,
                                contentColor = textCol,
                                borderColor = Color.Transparent,
                                borderWidth = 0.8.dp,
                                cornerRadius = 6.dp,
                                onClick = {
                                    coroutineScope.launch {
                                        scrollListState.animateScrollToItem(idx)
                                    }
                                }
                            )
                        }
                    }
                }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = scrollListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 860.dp)
                            .padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "active_top_spacer") { Spacer(modifier = Modifier.height(4.dp)) }

                        itemsIndexed(activeQuestions, key = { idx, q -> "scroll_q_${idx}_${q.num}" }) { _, q ->
                            val isMarked = markedForReview.contains(q.num)
                            val selectedAns = answers[q.num] ?: ""
                            val isCardMsq = remember(q) { AnswerKeyMatcher.isMultiSelect(q) }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(tokens.cardRadius),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(if (isMarked) 1.5.dp else tokens.cardBorderWidth.coerceAtLeast(1.dp), if (isMarked) reviewPurple else colors.border),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (selectedAns.isNotBlank()) colors.badgeSuccessBg else colors.surfaceVariant,
                                                border = BorderStroke(1.dp, if (selectedAns.isNotBlank()) colors.green else colors.border)
                                            ) {
                                                Text(
                                                    text = "Q ${q.num}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selectedAns.isNotBlank()) colors.badgeSuccessText else colors.inkBold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            if (isCardMsq) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = colors.amberLight,
                                                    border = BorderStroke(0.9.dp, colors.amber.copy(alpha = 0.7f)),
                                                    modifier = Modifier.testTag("scroll_msq_badge_${q.num}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.CheckBox,
                                                            contentDescription = null,
                                                            tint = colors.amber,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "MSQ • Select all that apply",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.amber,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                            val scrollPosStr = if (positiveMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "+%.0f", positiveMarks) else String.format(java.util.Locale.US, "+%.2f", positiveMarks)
                                            val scrollNegStr = if (negativeMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "-%.0f", negativeMarks) else String.format(java.util.Locale.US, "-%.2f", negativeMarks)
                                            Text(
                                                text = "$scrollPosStr / $scrollNegStr",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.muted,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            if (isCardMsq && selectedAns.isNotBlank()) {
                                                Surface(
                                                    onClick = { onSelectAnswer(q.num, "") },
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = colors.surfaceVariant,
                                                    border = BorderStroke(0.8.dp, colors.border)
                                                ) {
                                                    Text(
                                                        text = "Clear",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        color = colors.ink,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }

                                        val scrollUpscKey = remember(q.question) {
                                            UpscWorkspaceEngine.buildQuestionKey(q.question)
                                        }
                                        val isScrollStarred = scrollUpscKey in bookmarkedQuestionKeys
                                        IconButton(
                                            onClick = { onToggleUpscBookmark(scrollUpscKey) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("upsc_bookmark_scroll_${q.num}")
                                        ) {
                                            Icon(
                                                imageVector = if (isScrollStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = if (isScrollStarred) "Remove UPSC Bookmark" else "Save to UPSC Bookmarks",
                                                tint = if (isScrollStarred) colors.amber else colors.muted.copy(alpha = 0.6f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                if (markedForReview.contains(q.num)) markedForReview.remove(q.num)
                                                else markedForReview.add(q.num)
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Bookmark,
                                                contentDescription = if (isMarked) "Remove Review Mark" else "Mark for Review",
                                                tint = if (isMarked) reviewPurple else colors.muted.copy(alpha = 0.5f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    val scrollDualMatch = DualMatchParserHelper.parse(q.question)
                                    val scrollStmtParts = if (scrollDualMatch == null) {
                                        QuestionFormatter.parseStatementQuestion(q.question)
                                    } else null
                                    if (scrollDualMatch != null) {
                                        DualMatchCard(data = scrollDualMatch)
                                    } else if (scrollStmtParts != null) {
                                        StatementQuestionView(
                                            parts = scrollStmtParts,
                                            bodyFontSize = qFontSize,
                                            bodyLineHeight = qLineHeight
                                        )
                                    } else {
                                        LatexText(
                                            text = q.question,
                                            fontSize = qFontSize,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold,
                                            lineHeight = qLineHeight
                                        )
                                    }

                                    if (!q.formula.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.surfaceVariant,
                                            border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = q.formula ?: "",
                                                fontFamily = com.example.ui.theme.MonospaceFontFamily,
                                                fontSize = 12.5.sp,
                                                color = colors.teal,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    val options = listOfNotNull(
                                        "A" to q.options.a,
                                        "B" to q.options.b,
                                        "C" to q.options.c,
                                        "D" to q.options.d,
                                        if (q.options.e.isNotBlank()) "E" to q.options.e else null
                                    )

                                    options.forEach { (key, optText) ->
                                        if (optText.isNotBlank()) {
                                            val isChosen = if (isCardMsq) {
                                                AnswerKeyMatcher.containsOption(selectedAns, key)
                                            } else {
                                                selectedAns.equals(key, ignoreCase = true)
                                            }
                                            val indicatorShape = if (isCardMsq) RoundedCornerShape(5.dp) else CircleShape
                                            Surface(
                                                onClick = {
                                                    if (isCardMsq) {
                                                        onSelectAnswer(q.num, AnswerKeyMatcher.toggleSelection(selectedAns, key))
                                                    } else {
                                                        onSelectAnswer(q.num, if (isChosen) "" else key)
                                                    }
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isChosen) selectedOptionBg else colors.surfaceVariant.copy(alpha = 0.6f),
                                                border = BorderStroke(
                                                    width = if (isChosen) 1.6.dp else 0.8.dp,
                                                    color = if (isChosen) selectedOptionBorder else colors.border
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .padding(vertical = 3.dp)
                                                    .testTag("scroll_option_${key}_q${q.num}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = indicatorShape,
                                                        color = if (isChosen) Color(0xFF2563EB) else colors.surface,
                                                        border = BorderStroke(1.2.dp, if (isChosen) Color(0xFF2563EB) else colors.border),
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                            if (isCardMsq && isChosen) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = "Checked $key",
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                            } else {
                                                                Text(
                                                                    text = key,
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (isChosen) Color.White else colors.inkBold
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    LatexText(
                                                        text = optText,
                                                        fontSize = optFontSize,
                                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isChosen) selectedOptionText else colors.inkBold,
                                                        lineHeight = optLineHeight,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(14.dp)) }
                    }
                }

                Surface(
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        // [DEPRECATED 2026-12-10] Reason: Dynamic navigationBarsPadding caused animated footer jump during fullscreen system bar hiding; use static displayCutout clearance. Restore if: non-fullscreen footer needed.
                        // .navigationBarsPadding()
                        .padding(
                            start = fullscreenCutoutPadding.calculateStartPadding(layoutDirection),
                            end = fullscreenCutoutPadding.calculateEndPadding(layoutDirection),
                            bottom = fullscreenCutoutPadding.calculateBottomPadding()
                        )
                ) {
                    if (isWideLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Answered: $answeredCount/$totalQuestions • Marked: ${markedOnlyCount + ansMarkedCount}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.green,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            OutlinedButton(
                                onClick = {
                                    interfaceMode = ExamInterfaceMode.TCS_CBT
                                    currentIndex = scrollListState.firstVisibleItemIndex.coerceIn(0, totalQuestions - 1)
                                },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("TCS CBT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { showSubmitConfirmDialog = true },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = submitBtnBg,
                                    contentColor = submitBtnContent
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Submit Test", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Answered: $answeredCount of $totalQuestions",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.green
                                )
                                Text(
                                    text = "Marked: ${markedOnlyCount + ansMarkedCount}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = reviewPurple
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        interfaceMode = ExamInterfaceMode.TCS_CBT
                                        currentIndex = scrollListState.firstVisibleItemIndex.coerceIn(0, totalQuestions - 1)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Switch to TCS CBT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { showSubmitConfirmDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = submitBtnBg,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Submit Test", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        ExamPaletteSideSheet(
            isOpen = showCbtPaletteSideSheet,
            onDismiss = { showCbtPaletteSideSheet = false },
            questions = activeQuestions,
            currentQuestionNum = currentQuestion.num,
            paperTitle = paper.metadata.title,
            setNumber = paper.metadata.setNumber,
            isCbtMode = true,
            candidateName = paper.metadata.rollNumber.ifBlank { "Candidate" },
            rollNumber = paper.metadata.rollNumber.ifBlank { "0000000001" },
            systemNodeId = "LAB-02 • NODE-94",
            answers = answers,
            markedForReview = markedForReview.toSet(),
            visitedQuestions = visitedQuestions.toSet(),
            onQuestionClick = { index, _ ->
                showCbtPaletteSideSheet = false
                currentIndex = index
                val qNum = activeQuestions[index].num
                if (!visitedQuestions.contains(qNum)) {
                    visitedQuestions.add(qNum)
                }
                if (interfaceMode == ExamInterfaceMode.SCROLLABLE_PAPER) {
                    coroutineScope.launch { scrollListState.animateScrollToItem(index) }
                }
            }
        )

        if (readinessCountdown > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xDC0F172A))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    border = BorderStroke(1.2.dp, Color(0xFF14B8A6).copy(alpha = 0.6f)),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth(0.86f)
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = 24.dp,
                                vertical = if (isWideLandscape) 16.dp else 28.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = paper.metadata.title.ifBlank { "Practice Examination" },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${activeQuestions.size} Questions Ready",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.height(if (isWideLandscape) 14.dp else 22.dp))
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF0D9488).copy(alpha = 0.2f),
                            border = BorderStroke(3.dp, Color(0xFF14B8A6)),
                            modifier = Modifier.size(if (isWideLandscape) 72.dp else 92.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$readinessCountdown",
                                    fontSize = if (isWideLandscape) 32.sp else 40.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF5EEAD4)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(if (isWideLandscape) 10.dp else 14.dp))
                        Text(
                            text = "Starting in ${readinessCountdown}s...",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE2E8F0)
                        )
                        Spacer(modifier = Modifier.height(if (isWideLandscape) 14.dp else 22.dp))
                        Button(
                            onClick = { readinessCountdown = 0 },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0D9488),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("countdown_start_now_button")
                        ) {
                            Text(
                                text = "Start Now →",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TcsSummaryRow(
    label: String,
    value: String,
    color: Color
) {
    val colors = ExamTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.5.sp, color = colors.ink, fontWeight = FontWeight.Medium)
        Text(text = value, fontSize = 13.sp, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun ExamHeaderTimerLeaf(
    timerMode: ExamTimerMode,
    timeSpentSecondsFlow: StateFlow<Long>?,
    timeRemainingSecondsFlow: StateFlow<Long>?,
    fallbackTimeSpentSeconds: Long,
    fallbackTimeRemainingSeconds: Long
) {
    val timeSpent = timeSpentSecondsFlow?.collectAsStateWithLifecycle()?.value ?: fallbackTimeSpentSeconds
    val timeRemaining = timeRemainingSecondsFlow?.collectAsStateWithLifecycle()?.value ?: fallbackTimeRemainingSeconds

    val formattedTime = if (timerMode == ExamTimerMode.COUNTDOWN) {
        val h = timeRemaining / 3600
        val m = (timeRemaining % 3600) / 60
        val s = timeRemaining % 60
        if (h > 0) String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, s)
        else String.format(java.util.Locale.US, "%02d:%02d", m, s)
    } else {
        val m = timeSpent / 60
        val s = timeSpent % 60
        String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }

    val isTimerWarning = timerMode == ExamTimerMode.COUNTDOWN && timeRemaining <= 300L
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isTimerWarning) Color(0xFF991B1B).copy(alpha = 0.4f) else Color(0xFF0D9488).copy(alpha = 0.25f),
        border = BorderStroke(1.dp, if (isTimerWarning) Color(0xFFEF4444) else Color(0xFF14B8A6))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.HourglassBottom,
                contentDescription = null,
                tint = if (isTimerWarning) Color(0xFFFCA5A5) else Color(0xFF5EEAD4),
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = formattedTime,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isTimerWarning) Color(0xFFFCA5A5) else Color(0xFF5EEAD4),
                fontFamily = com.example.ui.theme.MonospaceFontFamily
            )
        }
    }
}
