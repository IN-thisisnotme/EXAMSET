package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.QuestionPacingAnalyzer
import com.example.model.McqQuestion
import com.example.model.MsqScoringPolicy
import com.example.model.QuestionPaper
import com.example.model.SecondThoughtEntry
import com.example.model.UpscProfileState
import com.example.ui.components.PerQuestionPacingCard
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.StudentPracticeCard
import com.example.ui.components.rememberRouteLazyGridState
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.screens.upsc.UpscQuestionReviewFooter
import com.example.ui.screens.upsc.UpscRelatedQuestionsDialog
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.AnswerKeyMatcher
import com.example.util.ExamNumberGenerator
import com.example.util.UpscWorkspaceEngine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Screen 3: Dedicated Post-Submission Result & Detailed Solution Review.
 */
@Composable
internal fun ExamResultAndReviewView(
    paper: QuestionPaper,
    answers: Map<Int, String>,
    submittedStats: com.example.ui.MainViewModel.Companion.TestStats?,
    submittedAnswers: Map<Int, String>,
    incorrectQuestionLog: Set<Int>,
    unattendedQuestionLog: Set<Int>,
    positiveMarks: Double = 4.0,
    negativeMarks: Double = 1.0,
    unattendedMarks: Double = 0.0,
    timeSpentSeconds: Long,
    todayTestSeconds: Long = 0L,
    onRetakeFull: () -> Unit,
    onRetryQuestions: (List<Int>?) -> Unit,
    onExitToOverview: () -> Unit,
    onSelectAnswer: (Int, String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAnalytics: () -> Unit = {},
    onOpenPsychometrics: () -> Unit = {},
    onSaveWeakAreasToKnowledgeSet: ((QuestionPaper, Set<Int>, Set<Int>, Map<Int, String>) -> Unit)? = null,
    timeSpentSecondsFlow: StateFlow<Long>? = null,
    todayTestSecondsFlow: StateFlow<Long>? = null,
    questionTimes: Map<Int, Long> = emptyMap(),
    questionTimesFlow: StateFlow<Map<Int, Long>>? = null,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() },
    upscProfileState: UpscProfileState = UpscProfileState(),
    allParsedPapers: List<QuestionPaper> = listOf(paper),
    submittedSecondThoughts: List<SecondThoughtEntry> = emptyList(),
    onToggleUpscBookmark: (String) -> Unit = {},
    onToggleUpscMistakeResolved: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val coroutineScope = rememberCoroutineScope()
    val secondThoughtByQNum = remember(submittedSecondThoughts) {
        submittedSecondThoughts.associateBy { it.questionNum }
    }
    var activeTab by rememberSaveable(paper.id) { mutableStateOf(ResultHubTab.SCORECARD) }
    var filter by rememberSaveable(paper.id) { mutableStateOf(ReviewFilter.ALL) }
    var solutionsMode by rememberSaveable(paper.id) { mutableStateOf(ReviewSolutionsMode.LIST) }
    var focusedQuestionIdx by rememberSaveable(paper.id) { mutableIntStateOf(0) }
    var showPaletteDialog by remember { mutableStateOf(false) }
    var relatedSourceQuestion by remember { mutableStateOf<McqQuestion?>(null) }
    var isSavedToKnowledge by remember { mutableStateOf(false) }
    val effectiveTimeSpentSeconds = timeSpentSecondsFlow?.collectAsStateWithLifecycle()?.value ?: timeSpentSeconds
    val effectiveQuestionTimes = questionTimesFlow?.collectAsStateWithLifecycle()?.value ?: questionTimes

    val scorecardListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "student:scorecard:${paper.id}"
    )
    val diagnosticsListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "student:diagnostics:${paper.id}"
    )

    relatedSourceQuestion?.let { sourceQ ->
        UpscRelatedQuestionsDialog(
            sourceQuestion = sourceQ,
            allParsedPapers = allParsedPapers,
            onDismiss = { relatedSourceQuestion = null }
        )
    }

    BackHandler {
        when {
            relatedSourceQuestion != null -> relatedSourceQuestion = null
            showPaletteDialog -> showPaletteDialog = false
            activeTab != ResultHubTab.SCORECARD -> activeTab = ResultHubTab.SCORECARD
            else -> onExitToOverview()
        }
    }

    val officialAnswers = if (submittedAnswers.isNotEmpty()) submittedAnswers else answers
    val effectiveMsqPolicy = submittedStats?.msqScoringPolicy ?: paper.metadata.msqScoringPolicy
    val stats = submittedStats ?: com.example.ui.MainViewModel.calculateTestStats(
        paper = paper,
        answers = officialAnswers,
        positiveMarks = positiveMarks,
        negativeMarks = negativeMarks,
        unattendedMarks = unattendedMarks,
        msqScoringPolicy = effectiveMsqPolicy
    )
    val total = stats.total
    val correctCount = stats.correct
    val partialCount = stats.partial
    val wrongCount = stats.incorrect
    val unattempted = stats.unanswered
    val percentage = stats.percentage
    val paperHasMsq = remember(paper.questions) { paper.questions.any { AnswerKeyMatcher.isMultiSelect(it) } }

    val persistentPartial = remember(paper.questions, officialAnswers, effectiveMsqPolicy) {
        paper.questions.filter { q ->
            AnswerKeyMatcher.scoreQuestion(
                question = q,
                userAnswer = officialAnswers[q.num],
                positiveMarks = positiveMarks,
                negativeMarks = negativeMarks,
                unattendedMarks = unattendedMarks,
                msqPolicy = effectiveMsqPolicy
            ).status == AnswerKeyMatcher.QuestionGradeStatus.PARTIAL
        }.map { it.num }.toSet()
    }

    val persistentIncorrect = remember(incorrectQuestionLog, paper.questions, officialAnswers, effectiveMsqPolicy, persistentPartial) {
        val baseIncorrect = if (incorrectQuestionLog.isNotEmpty()) {
            incorrectQuestionLog
        } else {
            paper.questions.filter { q ->
                AnswerKeyMatcher.scoreQuestion(
                    question = q,
                    userAnswer = officialAnswers[q.num],
                    positiveMarks = positiveMarks,
                    negativeMarks = negativeMarks,
                    unattendedMarks = unattendedMarks,
                    msqPolicy = effectiveMsqPolicy
                ).status == AnswerKeyMatcher.QuestionGradeStatus.INCORRECT
            }.map { it.num }.toSet()
        }
        baseIncorrect - persistentPartial
    }

    val persistentUnattended = remember(unattendedQuestionLog, paper.questions, officialAnswers) {
        if (unattendedQuestionLog.isNotEmpty()) {
            unattendedQuestionLog
        } else {
            paper.questions.filter { q ->
                !q.isNeutralized && officialAnswers[q.num].isNullOrBlank()
            }.map { it.num }.toSet()
        }
    }

    val persistentRetryErrors = remember(persistentIncorrect, persistentPartial) {
        persistentIncorrect + persistentPartial
    }

    val filteredQuestions = remember(filter, paper.questions, persistentIncorrect, persistentPartial, persistentUnattended) {
        when (filter) {
            ReviewFilter.ALL -> paper.questions
            ReviewFilter.CORRECT -> paper.questions.filter {
                it.isNeutralized || (it.num !in persistentIncorrect && it.num !in persistentPartial && it.num !in persistentUnattended)
            }
            ReviewFilter.PARTIAL -> paper.questions.filter { it.num in persistentPartial }
            ReviewFilter.INCORRECT -> paper.questions.filter { it.num in persistentIncorrect }
            ReviewFilter.UNANSWERED -> paper.questions.filter { it.num in persistentUnattended }
        }
    }

    val solutionItemKeys = remember(filteredQuestions) {
        filteredQuestions.mapIndexed { idx, q -> "result_q_${idx}_${q.num}" }
    }
    val solutionsListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "student:solutions:${paper.id}",
        itemKeys = solutionItemKeys,
        filterSignature = filter.name
    )

    var lastObservedFilter by rememberSaveable(paper.id) { mutableStateOf(filter) }
    LaunchedEffect(filter) {
        if (lastObservedFilter != filter) {
            lastObservedFilter = filter
            focusedQuestionIdx = 0
            if (filteredQuestions.isNotEmpty()) {
                solutionsListState.scrollToItem(0)
            }
        }
    }

    val maxMarksVal = total * positiveMarks
    val formattedMaxMarks = String.format(java.util.Locale.US, "%.2f", maxMarksVal)
    val setDisplay = remember(paper.metadata.setNumber) {
        ExamNumberGenerator.formatSetDisplayLabel(paper.metadata.setNumber)
    }

    val pacingSummary = remember(paper, officialAnswers, effectiveQuestionTimes, effectiveMsqPolicy) {
        QuestionPacingAnalyzer.computeSummary(paper, officialAnswers, effectiveQuestionTimes, effectiveMsqPolicy)
    }

    val h = effectiveTimeSpentSeconds / 3600
    val m = (effectiveTimeSpentSeconds % 3600) / 60
    val s = effectiveTimeSpentSeconds % 60
    val durationFormatted = if (h > 0) {
        String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, s)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }

    if (showPaletteDialog) {
        ReviewQuestionPaletteDialog(
            paperId = paper.id,
            scrollMemory = scrollMemory,
            questions = filteredQuestions,
            persistentIncorrect = persistentIncorrect,
            persistentPartial = persistentPartial,
            persistentUnattended = persistentUnattended,
            currentFocusedIdx = focusedQuestionIdx.coerceIn(0, (filteredQuestions.size - 1).coerceAtLeast(0)),
            onSelectIndex = { idx ->
                showPaletteDialog = false
                focusedQuestionIdx = idx
                activeTab = ResultHubTab.SOLUTIONS
                if (solutionsMode == ReviewSolutionsMode.LIST) {
                    coroutineScope.launch {
                        solutionsListState.animateScrollToItem(idx)
                    }
                }
            },
            onDismiss = { showPaletteDialog = false }
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val isExpandedTablet = maxWidth >= 840.dp
        val maxContentWidth = if (isExpandedTablet) 960.dp else 860.dp

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = colors.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxContentWidth)
                    .align(Alignment.CenterHorizontally)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (percentage >= 50) colors.greenLight else colors.redLight,
                            border = BorderStroke(
                                0.8.dp,
                                (if (percentage >= 50) colors.green else colors.red).copy(alpha = 0.4f)
                            )
                        ) {
                            Text(
                                text = "${stats.formattedScore} / $formattedMaxMarks",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (percentage >= 50) colors.green else colors.red,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.tealLight,
                            border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = setDisplay,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.teal,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    OutlinedButton(
                        onClick = onExitToOverview,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        border = BorderStroke(1.dp, colors.border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("result_exit_overview_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Exam Overview",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Overview",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = colors.surface,
                    contentColor = colors.teal,
                    edgePadding = 12.dp,
                    indicator = { tabPositions ->
                        if (activeTab.ordinal in tabPositions.indices) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab.ordinal]),
                                height = 2.5.dp,
                                color = colors.teal
                            )
                        }
                    },
                    divider = { HorizontalDivider(color = colors.border) }
                ) {
                    ResultHubTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val tabIcon = when (tab) {
                            ResultHubTab.SCORECARD -> Icons.Default.Assessment
                            ResultHubTab.SOLUTIONS -> Icons.AutoMirrored.Filled.MenuBook
                            ResultHubTab.DIAGNOSTICS -> Icons.Default.Insights
                        }
                        val tabLabel = when (tab) {
                            ResultHubTab.SCORECARD -> "Scorecard"
                            ResultHubTab.SOLUTIONS -> "Solutions"
                            ResultHubTab.DIAGNOSTICS -> "Diagnostics"
                        }
                        Tab(
                            selected = selected,
                            onClick = { activeTab = tab },
                            selectedContentColor = colors.teal,
                            unselectedContentColor = colors.muted,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("result_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = tabIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tabLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            ResultHubTab.SCORECARD -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = scorecardListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = maxContentWidth)
                            .padding(horizontal = tokens.spacingMd),
                        verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                    ) {
                        item { Spacer(modifier = Modifier.height(4.dp)) }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(tokens.cardRadius),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(
                                    tokens.cardBorderWidth.coerceAtLeast(1.dp),
                                    if (percentage >= 50) colors.green.copy(alpha = 0.45f)
                                    else colors.red.copy(alpha = 0.45f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val (statusText, statusBg, statusColor) = when {
                                        percentage >= 80 -> Triple("Outstanding Performance • Mastery Achieved", colors.greenLight, colors.green)
                                        percentage >= 50 -> Triple("Good Effort • Review Missed Questions Below", colors.tealLight, colors.teal)
                                        else -> Triple("Needs Focused Practice • Inspect Solutions", colors.redLight, colors.red)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusBg,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = statusText,
                                            color = statusColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val rollBg = if (colors.isDark) Color(0xFF172554) else Color(0xFFEFF6FF)
                                        val rollFg = if (colors.isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
                                        val bookletBg = if (colors.isDark) Color(0xFF500724) else Color(0xFFFDF2F8)
                                        val bookletFg = if (colors.isDark) Color(0xFFF472B6) else Color(0xFFBE185D)

                                        if (paper.metadata.rollNumber.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = rollBg,
                                                border = BorderStroke(0.6.dp, rollFg.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "Roll: ${paper.metadata.rollNumber}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = rollFg,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (paper.metadata.bookletNumber.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = bookletBg,
                                                border = BorderStroke(0.6.dp, bookletFg.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "Booklet: ${paper.metadata.bookletNumber}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = bookletFg,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.tealLight,
                                            border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.4f))
                                        ) {
                                            Text(
                                                text = setDisplay,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.teal,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = "OFFICIAL SCORE",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = colors.muted
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${stats.formattedScore} / $formattedMaxMarks ($percentage%)",
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (percentage >= 50) colors.green else colors.red,
                                        textAlign = TextAlign.Center
                                    )

                                    if (total > 0) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(colors.surfaceVariant)
                                        ) {
                                            if (correctCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(correctCount.toFloat())
                                                        .fillMaxHeight()
                                                        .background(colors.green)
                                                )
                                            }
                                            if (partialCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(partialCount.toFloat())
                                                        .fillMaxHeight()
                                                        .background(colors.amber)
                                                )
                                            }
                                            if (wrongCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(wrongCount.toFloat())
                                                        .fillMaxHeight()
                                                        .background(colors.red)
                                                )
                                            }
                                            if (unattempted > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(unattempted.toFloat())
                                                        .fillMaxHeight()
                                                        .background(colors.muted.copy(alpha = 0.45f))
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    val formattedPos = if (positiveMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "+%.0f", positiveMarks) else String.format(java.util.Locale.US, "+%.2f", positiveMarks)
                                    val formattedPenalty = if (negativeMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "-%.0f", negativeMarks) else String.format(java.util.Locale.US, "-%.2f", negativeMarks)
                                    val pointsCorrect = correctCount * positiveMarks
                                    val formattedPointsCorrect = if (pointsCorrect % 1.0 == 0.0) String.format(java.util.Locale.US, "+%.0f", pointsCorrect) else String.format(java.util.Locale.US, "+%.2f", pointsCorrect)
                                    val partialPointsTotal = remember(paper.questions, officialAnswers, positiveMarks, negativeMarks, unattendedMarks, effectiveMsqPolicy) {
                                        paper.questions.sumOf { q ->
                                            val r = AnswerKeyMatcher.scoreQuestion(q, officialAnswers[q.num], positiveMarks, negativeMarks, unattendedMarks, effectiveMsqPolicy)
                                            if (r.status == AnswerKeyMatcher.QuestionGradeStatus.PARTIAL) r.marks else 0.0
                                        }
                                    }
                                    val unattendedPenaltyStr = if (stats.penaltyUnattended > 0.0) {
                                        "-${String.format(java.util.Locale.US, "%.2f", stats.penaltyUnattended)}"
                                    } else {
                                        "0.00"
                                    }
                                    val unattendedSubtitle = if (stats.penaltyUnattended > 0.0) {
                                        val rate = if (stats.unanswered > 0) stats.penaltyUnattended / stats.unanswered else unattendedMarks
                                        if (rate % 1.0 == 0.0) String.format(java.util.Locale.US, "$unattempted × -%.0f", rate)
                                        else String.format(java.util.Locale.US, "$unattempted × -%.2f", rate)
                                    } else {
                                        "$unattempted skipped (0.00)"
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ScoreStatTile(
                                            title = "Correct ($correctCount)",
                                            value = formattedPointsCorrect,
                                            subtitle = "$formattedPos ea • View",
                                            color = colors.green,
                                            onClick = {
                                                filter = ReviewFilter.CORRECT
                                                activeTab = ResultHubTab.SOLUTIONS
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ScoreStatTile(
                                            title = "Incorrect ($wrongCount)",
                                            value = "-${String.format(java.util.Locale.US, "%.2f", stats.penaltyIncorrect)}",
                                            subtitle = "$formattedPenalty ea • View",
                                            color = colors.red,
                                            onClick = {
                                                filter = ReviewFilter.INCORRECT
                                                activeTab = ResultHubTab.SOLUTIONS
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ScoreStatTile(
                                            title = "Unattended ($unattempted)",
                                            value = unattendedPenaltyStr,
                                            subtitle = "$unattendedSubtitle • View",
                                            color = if (stats.penaltyUnattended > 0.0) colors.red else colors.muted,
                                            onClick = {
                                                filter = ReviewFilter.UNANSWERED
                                                activeTab = ResultHubTab.SOLUTIONS
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (partialCount > 0) {
                                            ScoreStatTile(
                                                title = "Partial MSQ ($partialCount)",
                                                value = "+${String.format(java.util.Locale.US, "%.2f", partialPointsTotal)}",
                                                subtitle = "Proportional • View",
                                                color = colors.amber,
                                                onClick = {
                                                    filter = ReviewFilter.PARTIAL
                                                    activeTab = ResultHubTab.SOLUTIONS
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("partial_score_stat_tile")
                                            )
                                        } else {
                                            ScoreStatTile(
                                                title = "Duration",
                                                value = durationFormatted,
                                                subtitle = if (total > 0) "${effectiveTimeSpentSeconds / total}s avg / Q" else "Exam time",
                                                color = colors.teal,
                                                onClick = onOpenAnalytics,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (partialCount > 0) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        ScoreStatTile(
                                            title = "Duration",
                                            value = durationFormatted,
                                            subtitle = if (total > 0) "${effectiveTimeSpentSeconds / total}s avg / Q • Tap analytics" else "Exam time",
                                            color = colors.teal,
                                            onClick = onOpenAnalytics,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Button(
                                        onClick = {
                                            filter = ReviewFilter.ALL
                                            activeTab = ResultHubTab.SOLUTIONS
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.teal,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("inspect_detailed_solutions_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Inspect Detailed Solutions ($total)",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.surfaceVariant,
                                        border = BorderStroke(0.8.dp, colors.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Info, contentDescription = null, tint = colors.teal, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Official score is locked at submission. Retake the full test to re-evaluate.",
                                                fontSize = 11.sp,
                                                color = colors.ink,
                                                lineHeight = 14.5.sp
                                            )
                                        }
                                    }

                                    ResultTodayStudyLeaf(
                                        todayTestSecondsFlow = todayTestSecondsFlow,
                                        fallbackSeconds = todayTestSeconds,
                                        onOpenAnalytics = onOpenAnalytics
                                    )
                                }
                            }
                        }

                        if (submittedSecondThoughts.isNotEmpty()) {
                            item {
                                SecondThoughtsSummaryCard(submittedSecondThoughts = submittedSecondThoughts)
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Targeted Practice & Export",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkBold
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        OutlinedButton(
                                            onClick = onRetakeFull,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.border),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Retake Full Test", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }

                                        if (persistentRetryErrors.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = { onRetryQuestions(persistentRetryErrors.toList()) },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, colors.red.copy(alpha = 0.6f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.red),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Retry Errors (${persistentRetryErrors.size})", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                            }
                                        }

                                        if (persistentUnattended.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = { onRetryQuestions(persistentUnattended.toList()) },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, colors.muted.copy(alpha = 0.6f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Retry Skipped (${persistentUnattended.size})", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                            }
                                        }

                                        if (onSaveWeakAreasToKnowledgeSet != null && (persistentRetryErrors.isNotEmpty() || persistentUnattended.isNotEmpty())) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (!isSavedToKnowledge) {
                                                        isSavedToKnowledge = true
                                                        onSaveWeakAreasToKnowledgeSet(
                                                            paper,
                                                            persistentRetryErrors,
                                                            persistentUnattended,
                                                            officialAnswers
                                                        )
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, if (isSavedToKnowledge) colors.green.copy(alpha = 0.8f) else colors.teal.copy(alpha = 0.7f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = if (isSavedToKnowledge) colors.green else (if (colors.isDark) colors.teal else colors.tealDark)
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("save_weak_areas_knowledge_button")
                                            ) {
                                                Icon(
                                                    if (isSavedToKnowledge) Icons.Default.Check else Icons.AutoMirrored.Filled.MenuBook,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    if (isSavedToKnowledge) "Saved to Knowledge Studio ✓" else "Save Missed to Knowledge Set",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            val cttTint = if (colors.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Reports & Workspace Navigation",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NavGridActionCard(
                                        title = "Item CTT",
                                        subtitle = "Psychometrics",
                                        icon = Icons.Default.Assessment,
                                        tint = cttTint,
                                        onClick = onOpenPsychometrics,
                                        modifier = Modifier.weight(1f)
                                    )
                                    NavGridActionCard(
                                        title = "Analytics",
                                        subtitle = "Weekly Trends",
                                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                                        tint = colors.teal,
                                        onClick = onOpenAnalytics,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NavGridActionCard(
                                        title = "History",
                                        subtitle = "Past Attempts",
                                        icon = Icons.Default.History,
                                        tint = colors.amber,
                                        onClick = onOpenHistory,
                                        modifier = Modifier.weight(1f)
                                    )
                                    NavGridActionCard(
                                        title = "Exam Overview",
                                        subtitle = "Paper Config",
                                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                                        tint = colors.inkBold,
                                        onClick = onExitToOverview,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }
            }

            ResultHubTab.SOLUTIONS -> {
                val correctReviewCount = (total - persistentIncorrect.size - persistentPartial.size - persistentUnattended.size).coerceAtLeast(0)
                var showFilterMenu by remember { mutableStateOf(false) }

                val (activeFilterLabel, activeFilterColor) = when (filter) {
                    ReviewFilter.ALL -> "All ($total)" to colors.inkBold
                    ReviewFilter.PARTIAL -> "Partial (${persistentPartial.size})" to colors.amber
                    ReviewFilter.INCORRECT -> "Incorrect (${persistentIncorrect.size})" to colors.red
                    ReviewFilter.UNANSWERED -> "Unattended (${persistentUnattended.size})" to colors.muted
                    ReviewFilter.CORRECT -> "Correct ($correctReviewCount)" to colors.green
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 860.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = colors.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                Surface(
                                    onClick = { showFilterMenu = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = activeFilterColor.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, activeFilterColor.copy(alpha = 0.55f)),
                                    modifier = Modifier.heightIn(min = 38.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FilterList,
                                            contentDescription = "Filter Solutions",
                                            tint = activeFilterColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = activeFilterLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = activeFilterColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Icon(
                                            imageVector = Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = activeFilterColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showFilterMenu,
                                    onDismissRequest = { showFilterMenu = false }
                                ) {
                                    val filterOptions = buildList {
                                        add(Triple(ReviewFilter.ALL, "All ($total)", colors.inkBold))
                                        if (persistentPartial.isNotEmpty() || paperHasMsq) {
                                            add(Triple(ReviewFilter.PARTIAL, "Partial (${persistentPartial.size})", colors.amber))
                                        }
                                        add(Triple(ReviewFilter.INCORRECT, "Incorrect (${persistentIncorrect.size})", colors.red))
                                        add(Triple(ReviewFilter.UNANSWERED, "Unattended (${persistentUnattended.size})", colors.muted))
                                        add(Triple(ReviewFilter.CORRECT, "Correct ($correctReviewCount)", colors.green))
                                    }
                                    filterOptions.forEach { (itemFilter, text, accentColor) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = text,
                                                    fontWeight = if (filter == itemFilter) FontWeight.Bold else FontWeight.Medium,
                                                    color = accentColor
                                                )
                                            },
                                            leadingIcon = {
                                                if (filter == itemFilter) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                                }
                                            },
                                            onClick = {
                                                filter = itemFilter
                                                showFilterMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(0.8.dp, colors.border),
                                modifier = Modifier.heightIn(min = 38.dp)
                            ) {
                                Row(modifier = Modifier.padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val isList = solutionsMode == ReviewSolutionsMode.LIST
                                    Surface(
                                        onClick = { solutionsMode = ReviewSolutionsMode.LIST },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isList) colors.surface else Color.Transparent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ViewAgenda,
                                                contentDescription = null,
                                                tint = if (isList) colors.teal else colors.muted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "List",
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isList) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isList) colors.teal else colors.muted,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    val isSingle = solutionsMode == ReviewSolutionsMode.SINGLE_QUESTION
                                    Surface(
                                        onClick = { solutionsMode = ReviewSolutionsMode.SINGLE_QUESTION },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSingle) colors.surface else Color.Transparent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ViewCarousel,
                                                contentDescription = null,
                                                tint = if (isSingle) colors.teal else colors.muted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Single Q",
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isSingle) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSingle) colors.teal else colors.muted,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            if (filteredQuestions.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { showPaletteDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.teal),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("solutions_question_grid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GridView,
                                        contentDescription = "Open Question Palette Grid",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Grid (${filteredQuestions.size})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = colors.border)

                    if (filteredQuestions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = when (filter) {
                                            ReviewFilter.PARTIAL -> "No partial-credit MSQ answers recorded in this test."
                                            ReviewFilter.INCORRECT -> "Outstanding! No incorrect answers in this test."
                                            ReviewFilter.UNANSWERED -> "Great! All questions were attended in this test."
                                            ReviewFilter.CORRECT -> "No correct answers recorded yet."
                                            else -> "No questions found."
                                        },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.muted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else if (solutionsMode == ReviewSolutionsMode.LIST) {
                        LazyColumn(
                            state = solutionsListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp)
                        ) {
                            itemsIndexed(filteredQuestions, key = { idx, q -> "result_q_${idx}_${q.num}" }) { _, q ->
                                ReviewQuestionCardBlock(
                                    question = q,
                                    officialAnswer = officialAnswers[q.num],
                                    currentPracticeAnswer = answers[q.num],
                                    isOriginallyIncorrect = q.num in persistentIncorrect,
                                    isOriginallyPartial = q.num in persistentPartial,
                                    isOriginallyUnattended = q.num in persistentUnattended,
                                    positiveMarks = stats.positiveMarks,
                                    negativeMarks = stats.negativeMarks,
                                    unattendedMarks = stats.unattendedMarks,
                                    msqScoringPolicy = effectiveMsqPolicy,
                                    secondThought = secondThoughtByQNum[q.num],
                                    upscProfileState = upscProfileState,
                                    onToggleUpscBookmark = onToggleUpscBookmark,
                                    onToggleUpscMistakeResolved = onToggleUpscMistakeResolved,
                                    onOpenRelatedQuestions = { relatedSourceQuestion = it }
                                )
                            }
                        }
                    } else {
                        val safeIdx = focusedQuestionIdx.coerceIn(0, filteredQuestions.lastIndex)
                        val activeQuestion = filteredQuestions[safeIdx]

                        Column(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                ReviewQuestionCardBlock(
                                    question = activeQuestion,
                                    officialAnswer = officialAnswers[activeQuestion.num],
                                    currentPracticeAnswer = answers[activeQuestion.num],
                                    isOriginallyIncorrect = activeQuestion.num in persistentIncorrect,
                                    isOriginallyPartial = activeQuestion.num in persistentPartial,
                                    isOriginallyUnattended = activeQuestion.num in persistentUnattended,
                                    positiveMarks = stats.positiveMarks,
                                    negativeMarks = stats.negativeMarks,
                                    unattendedMarks = stats.unattendedMarks,
                                    msqScoringPolicy = effectiveMsqPolicy,
                                    secondThought = secondThoughtByQNum[activeQuestion.num],
                                    upscProfileState = upscProfileState,
                                    onToggleUpscBookmark = onToggleUpscBookmark,
                                    onToggleUpscMistakeResolved = onToggleUpscMistakeResolved,
                                    onOpenRelatedQuestions = { relatedSourceQuestion = it }
                                )
                            }

                            HorizontalDivider(color = colors.border)
                            Surface(
                                color = colors.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { if (safeIdx > 0) focusedQuestionIdx = safeIdx - 1 },
                                        enabled = safeIdx > 0,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Previous Question",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Prev", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }

                                    Surface(
                                        onClick = { showPaletteDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.surfaceVariant,
                                        border = BorderStroke(0.8.dp, colors.border),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.GridView,
                                                contentDescription = null,
                                                tint = colors.teal,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Q${activeQuestion.num} (${safeIdx + 1}/${filteredQuestions.size})",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.inkBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { if (safeIdx < filteredQuestions.lastIndex) focusedQuestionIdx = safeIdx + 1 },
                                        enabled = safeIdx < filteredQuestions.lastIndex,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.teal,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Next", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Next Question",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ResultHubTab.DIAGNOSTICS -> {
                val attemptedCount = correctCount + wrongCount
                val accuracyOnAttempted = if (attemptedCount > 0) (correctCount * 100) / attemptedCount else 0
                val attemptRate = if (total > 0) (attemptedCount * 100) / total else 0
                val avgPaceSec = if (total > 0) effectiveTimeSpentSeconds / total else 0L

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = diagnosticsListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 860.dp)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(6.dp)) }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Exam Telemetry & Marking Formula",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkBold
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MetricCard(
                                            label = "Accuracy",
                                            value = "$accuracyOnAttempted%",
                                            icon = Icons.Default.CheckCircle,
                                            tint = colors.green,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MetricCard(
                                            label = "Attempt Rate",
                                            value = "$attemptRate%",
                                            icon = Icons.Default.Assessment,
                                            tint = colors.teal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MetricCard(
                                            label = "Avg Pace",
                                            value = "${avgPaceSec}s/Q",
                                            icon = Icons.Default.Timer,
                                            tint = colors.amber,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = colors.borderLight)
                                    Spacer(modifier = Modifier.height(10.dp))

                                    TcsSummaryRow(
                                        label = "Correct ($correctCount × +${String.format(java.util.Locale.US, "%.2f", positiveMarks)})",
                                        value = "+${String.format(java.util.Locale.US, "%.2f", correctCount * positiveMarks)}",
                                        color = colors.green
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    TcsSummaryRow(
                                        label = "Incorrect ($wrongCount × -${String.format(java.util.Locale.US, "%.2f", negativeMarks)})",
                                        value = "-${String.format(java.util.Locale.US, "%.2f", stats.penaltyIncorrect)}",
                                        color = colors.red
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    TcsSummaryRow(
                                        label = "Unattended ($unattempted × -${String.format(java.util.Locale.US, "%.2f", unattendedMarks)})",
                                        value = if (stats.penaltyUnattended > 0.0) "-${String.format(java.util.Locale.US, "%.2f", stats.penaltyUnattended)}" else "0.00",
                                        color = if (stats.penaltyUnattended > 0.0) colors.red else colors.muted
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(color = colors.border)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TcsSummaryRow(
                                        label = "Net Official Score",
                                        value = "${stats.formattedScore} / $formattedMaxMarks",
                                        color = if (percentage >= 50) colors.green else colors.red
                                    )
                                }
                            }
                        }

                        if (pacingSummary.hasPacingData) {
                            item {
                                PerQuestionPacingCard(pacingSummary = pacingSummary)
                            }
                        }

                        item {
                            val cttTint = if (colors.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Deep Diagnostics & Study Tools",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                                DiagnosticActionRow(
                                    title = "Psychometric & Item CTT Analysis",
                                    subtitle = "Inspect p-value difficulty, discrimination index & Cronbach alpha",
                                    icon = Icons.Default.Assessment,
                                    tint = cttTint,
                                    onClick = onOpenPsychometrics
                                )
                                DiagnosticActionRow(
                                    title = "Weekly Study Activity & Trends",
                                    subtitle = "Swipe weekly progress bars, daily goals & time logs",
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    tint = colors.teal,
                                    onClick = onOpenAnalytics
                                )
                                DiagnosticActionRow(
                                    title = "Saved Attempt History",
                                    subtitle = "Compare scores and durations across previous test runs",
                                    icon = Icons.Default.History,
                                    tint = colors.amber,
                                    onClick = onOpenHistory
                                )
                                if (onSaveWeakAreasToKnowledgeSet != null && (persistentRetryErrors.isNotEmpty() || persistentUnattended.isNotEmpty())) {
                                    DiagnosticActionRow(
                                        title = if (isSavedToKnowledge) "Missed Questions Saved ✓" else "Save Missed to Knowledge Studio",
                                        subtitle = if (isSavedToKnowledge) "Active Recall cards saved and uniquely identified in Knowledge Studio" else "Convert ${persistentRetryErrors.size + persistentUnattended.size} missed items into Active Recall cards",
                                        icon = if (isSavedToKnowledge) Icons.Default.Check else Icons.AutoMirrored.Filled.MenuBook,
                                        tint = colors.green,
                                        onClick = {
                                            isSavedToKnowledge = true
                                            onSaveWeakAreasToKnowledgeSet(
                                                paper,
                                                persistentRetryErrors,
                                                persistentUnattended,
                                                officialAnswers
                                            )
                                        }
                                    )
                                }
                                DiagnosticActionRow(
                                    title = "Return to Exam Overview",
                                    subtitle = "Configure marking scheme, timer or test mode",
                                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                                    tint = colors.inkBold,
                                    onClick = onExitToOverview
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(28.dp)) }
                    }
                }
            }
        }
    }
    }
}

@Composable
internal fun ScoreStatTile(
    title: String,
    value: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 72.dp),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(0.9.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.inkBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun NavGridActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 66.dp),
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tint.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun DiagnosticActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = ExamTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tint.copy(alpha = 0.14f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = colors.muted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open",
                tint = colors.muted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun ReviewQuestionCardBlock(
    question: McqQuestion,
    officialAnswer: String?,
    currentPracticeAnswer: String?,
    isOriginallyIncorrect: Boolean,
    isOriginallyPartial: Boolean = false,
    isOriginallyUnattended: Boolean,
    positiveMarks: Double,
    negativeMarks: Double,
    unattendedMarks: Double,
    msqScoringPolicy: MsqScoringPolicy = MsqScoringPolicy.ALL_OR_NOTHING,
    secondThought: SecondThoughtEntry? = null,
    upscProfileState: UpscProfileState = UpscProfileState(),
    onToggleUpscBookmark: (String) -> Unit = {},
    onToggleUpscMistakeResolved: (String) -> Unit = {},
    onOpenRelatedQuestions: (McqQuestion) -> Unit = {}
) {
    val colors = ExamTheme.colors
    val isCorrectNow = !currentPracticeAnswer.isNullOrBlank() &&
        AnswerKeyMatcher.areKeysEquivalent(currentPracticeAnswer, question.correctAnswer)

    Column(modifier = Modifier.fillMaxWidth()) {
        if (secondThought != null) {
            val (stBg, stFg, stTag) = when (secondThought.outcome) {
                "HELPED" -> Triple(colors.greenLight, colors.green, "Helped (+)")
                "HURT" -> Triple(colors.redLight, colors.red, "Hurt (−)")
                else -> Triple(colors.amberLight, colors.amber, "Neutral")
            }
            Surface(
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                color = stBg,
                border = BorderStroke(0.8.dp, stFg.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp)
                    .testTag("second_thought_badge_${question.num}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Second Thought: ${secondThought.initialAnswer} → ${secondThought.finalAnswer}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = stFg
                    )
                    Text(
                        text = stTag,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = stFg
                    )
                }
            }
        }
        if (question.isNeutralized) {
            Surface(
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                color = colors.teal.copy(alpha = 0.12f),
                border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.teal, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Question Neutralized: Full marks awarded to all candidates",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.teal
                    )
                }
            }
        } else if (isOriginallyPartial) {
            Surface(
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                color = colors.amberLight,
                border = BorderStroke(0.8.dp, colors.amber.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckBox, contentDescription = null, tint = colors.amber, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Partial MSQ Credit awarded at submission • Inspect missed option(s) below",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.amber
                    )
                }
            }
        } else if (isOriginallyIncorrect) {
            Surface(
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                color = if (isCorrectNow) colors.greenLight else colors.redLight,
                border = BorderStroke(0.8.dp, if (isCorrectNow) colors.green.copy(alpha = 0.5f) else colors.red.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isCorrectNow) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isCorrectNow) colors.green else colors.red,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val cardPenaltyStr = if (negativeMarks % 1.0 == 0.0) String.format(java.util.Locale.US, "-%.0f", negativeMarks) else String.format(java.util.Locale.US, "-%.2f", negativeMarks)
                    Text(
                        text = if (isCorrectNow)
                            "Logged for Review: Originally incorrect • Corrected in review"
                        else
                            "Logged for Review: Incorrect in test (Penalty: $cardPenaltyStr pts)",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCorrectNow) colors.green else colors.red
                    )
                }
            }
        } else if (isOriginallyUnattended) {
            Surface(
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                color = colors.muted.copy(alpha = 0.12f),
                border = BorderStroke(0.8.dp, colors.muted.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = colors.muted, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val unkBannerText = if (unattendedMarks > 0.0) {
                        "Logged for Review: Unattended in test (Penalty: -${String.format(java.util.Locale.US, "%.2f", unattendedMarks)} pts)"
                    } else {
                        "Logged for Review: Unattended in test (Penalty: 0.00 pts)"
                    }
                    Text(
                        text = unkBannerText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.muted
                    )
                }
            }
        }

        StudentPracticeCard(
            question = question,
            selectedAnswer = officialAnswer,
            onSelectAnswer = { },
            showResult = true,
            positiveMarks = positiveMarks,
            negativeMarks = negativeMarks,
            unattendedMarks = unattendedMarks,
            msqScoringPolicy = msqScoringPolicy,
            suppressDefaultExplanation = !question.explanation.isNullOrBlank()
        )

        UpscQuestionReviewFooter(
            question = question,
            isMistake = isOriginallyIncorrect || isOriginallyPartial,
            upscProfileState = upscProfileState,
            onToggleBookmark = onToggleUpscBookmark,
            onToggleMistakeResolved = onToggleUpscMistakeResolved,
            onOpenRelatedQuestions = onOpenRelatedQuestions
        )
    }
}

@Composable
internal fun ReviewQuestionPaletteDialog(
    questions: List<McqQuestion>,
    persistentIncorrect: Set<Int>,
    persistentPartial: Set<Int> = emptySet(),
    persistentUnattended: Set<Int>,
    currentFocusedIdx: Int,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
    paperId: Long = 0L,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val paletteGridState = rememberRouteLazyGridState(
        memory = scrollMemory,
        routeKey = "student:grid:$paperId"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Jump to Question (${questions.size})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Grid", tint = colors.muted)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaletteLegendChip("Correct", colors.green)
                    if (persistentPartial.isNotEmpty()) {
                        PaletteLegendChip("Partial", colors.amber)
                    }
                    PaletteLegendChip("Wrong", colors.red)
                    PaletteLegendChip("Skipped", colors.muted)
                }

                LazyVerticalGrid(
                    state = paletteGridState,
                    columns = GridCells.Fixed(5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(questions.indices.toList(), key = { it }) { idx ->
                        val q = questions[idx]
                        val tileColor = when {
                            q.isNeutralized -> colors.teal
                            q.num in persistentPartial -> colors.amber
                            q.num in persistentIncorrect -> colors.red
                            q.num in persistentUnattended -> colors.muted
                            else -> colors.green
                        }
                        val isCurrent = idx == currentFocusedIdx
                        Surface(
                            onClick = { onSelectIndex(idx) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCurrent) tileColor else tileColor.copy(alpha = 0.14f),
                            border = BorderStroke(if (isCurrent) 1.5.dp else 0.8.dp, tileColor),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${q.num}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) Color.White else tileColor
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold, color = colors.teal)
            }
        }
    )
}

@Composable
internal fun PaletteLegendChip(label: String, color: Color) {
    val colors = ExamTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = colors.muted
        )
    }
}

@Composable
internal fun ResultTodayStudyLeaf(
    todayTestSecondsFlow: StateFlow<Long>?,
    fallbackSeconds: Long,
    onOpenAnalytics: () -> Unit
) {
    val colors = ExamTheme.colors
    val todaySeconds = todayTestSecondsFlow?.collectAsStateWithLifecycle()?.value ?: fallbackSeconds
    if (todaySeconds <= 0L) return

    Spacer(modifier = Modifier.height(8.dp))
    Surface(
        onClick = onOpenAnalytics,
        shape = RoundedCornerShape(8.dp),
        color = colors.tealLight.copy(alpha = 0.55f),
        border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tHours = todaySeconds / 3600
            val tMins = (todaySeconds % 3600) / 60
            val tSecs = todaySeconds % 60
            val todayFormatted = if (tHours > 0) "${tHours}h ${tMins}m ${tSecs}s" else "${tMins}m ${tSecs}s"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = colors.teal, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Today's Study: $todayFormatted",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (colors.isDark) colors.teal else colors.tealDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open Analytics",
                tint = colors.teal,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
internal fun SecondThoughtsSummaryCard(
    submittedSecondThoughts: List<SecondThoughtEntry>
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val summary = remember(submittedSecondThoughts) {
        UpscWorkspaceEngine.computeSecondThoughtSummary(submittedSecondThoughts)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("second_thoughts_summary_card"),
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Second Thoughts Tracker (${summary.totalChanges} Changes)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
                val netStr = if (summary.netDeltaCount >= 0) "+${summary.netDeltaCount}" else "${summary.netDeltaCount}"
                Text(
                    text = "Net: $netStr",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = when {
                        summary.netDeltaCount > 0 -> colors.green
                        summary.netDeltaCount < 0 -> colors.red
                        else -> colors.muted
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("Helped", "${summary.helpedCount}", colors.green),
                    Triple("Hurt", "${summary.hurtCount}", colors.red),
                    Triple("Neutral", "${summary.neutralCount}", colors.amber)
                ).forEach { (label, valStr, tint) ->
                    Surface(
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = tint.copy(alpha = 0.1f),
                        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = valStr,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tint
                            )
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.muted
                            )
                        }
                    }
                }
            }
        }
    }
}

