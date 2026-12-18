package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AttemptEntity
import com.example.data.AttemptPacingSummary
import com.example.data.DailyStudyAnalyticsEntity
import com.example.data.QuestionPacingAnalyzer
import com.example.model.ExamConfig
import com.example.model.QuestionPaper
import com.example.model.SecondThoughtEntry
import com.example.model.UpscProfileState
import com.example.ui.ExamTimerMode
import com.example.ui.components.AttemptHistoryDialog
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.StudentHistoricalAnalysisDialog
import kotlinx.coroutines.flow.StateFlow

enum class ReviewFilter { ALL, CORRECT, PARTIAL, INCORRECT, UNANSWERED }

enum class ResultHubTab(val label: String) {
    SCORECARD("Scorecard"),
    SOLUTIONS("Solutions"),
    DIAGNOSTICS("Diagnostics")
}

enum class ReviewSolutionsMode { LIST, SINGLE_QUESTION }

enum class ExamInterfaceMode(val title: String, val subtitle: String) {
    TCS_CBT("Standard CBT Mode", "Single question with Save & Next latency, Review & Next, and 5-state palette"),
    SCROLLABLE_PAPER("Scrollable Paper Mode", "Continuous scrollable exam paper with instant option selection")
}

@Composable
fun StudentTestTab(
    paper: QuestionPaper,
    answers: Map<Int, String>,
    config: ExamConfig = ExamConfig(),
    submittedStats: com.example.ui.MainViewModel.Companion.TestStats? = null,
    submittedAnswers: Map<Int, String> = emptyMap(),
    incorrectQuestionLog: Set<Int> = emptySet(),
    unattendedQuestionLog: Set<Int> = emptySet(),
    isExamStarted: Boolean,
    isSubmitted: Boolean,
    retryQuestionNumbers: List<Int>?,
    timeSpentSeconds: Long,
    timeRemainingSeconds: Long,
    timerMode: ExamTimerMode,
    customTimeLimitMinutes: Int,
    attempts: List<AttemptEntity>,
    todayTestSeconds: Long = 0L,
    todayAnalytics: DailyStudyAnalyticsEntity? = null,
    historicalRecords: List<DailyStudyAnalyticsEntity> = emptyList(),
    dailyGoalMinutes: Int = 30,
    onSetDailyGoalMinutes: (Int) -> Unit = {},
    onSetTimerMode: (ExamTimerMode) -> Unit,
    onSetCustomTimeLimit: (Int) -> Unit,
    onStartExam: (List<Int>?, Int?) -> Unit,
    onResumeExam: () -> Unit,
    onExitToOverview: () -> Unit,
    onSelectAnswer: (Int, String) -> Unit,
    onSubmitExam: () -> Unit,
    onResetExam: () -> Unit,
    onLoadAttempt: (AttemptEntity) -> Unit,
    shuffleOptions: Boolean = false,
    sessionSeed: Long = 0L,
    onToggleShuffleOptions: (Boolean) -> Unit = {},
    onScanOmr: () -> Unit = {},
    onOpenPsychometrics: () -> Unit = {},
    onSaveWeakAreasToKnowledgeSet: ((QuestionPaper, Set<Int>, Set<Int>, Map<Int, String>) -> Unit)? = null,
    timeSpentSecondsFlow: StateFlow<Long>? = null,
    timeRemainingSecondsFlow: StateFlow<Long>? = null,
    todayTestSecondsFlow: StateFlow<Long>? = null,
    questionTimes: Map<Int, Long> = emptyMap(),
    questionTimesFlow: StateFlow<Map<Int, Long>>? = null,
    onActiveQuestionChanged: (Int?) -> Unit = {},
    cbtFontScaleStep: Int = 0,
    onSetCbtFontScaleStep: (Int) -> Unit = {},
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() },
    upscProfileState: UpscProfileState = UpscProfileState(),
    allParsedPapers: List<QuestionPaper> = listOf(paper),
    submittedSecondThoughts: List<SecondThoughtEntry> = emptyList(),
    onToggleUpscBookmark: (String) -> Unit = {},
    onToggleUpscMistakeResolved: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val positiveMarks = remember(config.positiveMarks, paper.metadata.positiveMarks) {
        if (paper.metadata.positiveMarks > 0.0) paper.metadata.positiveMarks else config.positiveMarks
    }
    val negativeMarks = remember(config.negativeMarks, paper.metadata.negativeMarks) {
        if (paper.metadata.negativeMarks >= 0.0) paper.metadata.negativeMarks else config.negativeMarks
    }
    val unattendedMarks = remember(config.unattendedMarks, paper.metadata.unattendedMarks) {
        if (paper.metadata.unattendedMarks >= 0.0) paper.metadata.unattendedMarks else config.unattendedMarks
    }

    var showHistoryDialog by remember { mutableStateOf(false) }
    var showHistoricalAnalyticsDialog by remember { mutableStateOf(false) }
    var examInterfaceMode by rememberSaveable(paper.id) { mutableStateOf(ExamInterfaceMode.TCS_CBT) }

    val activeQuestions = remember(paper.questions, retryQuestionNumbers) {
        if (retryQuestionNumbers != null) {
            paper.questions.filter { it.num in retryQuestionNumbers }
        } else {
            paper.questions
        }
    }

    if (showHistoryDialog) {
        AttemptHistoryDialog(
            attempts = attempts,
            onDismiss = { showHistoryDialog = false },
            onLoadAttempt = {
                showHistoryDialog = false
                onLoadAttempt(it)
            },
            immersiveSystemBars = isExamStarted && !isSubmitted
        )
    }

    if (showHistoricalAnalyticsDialog) {
        val analyticsQuestionTimes = questionTimesFlow?.collectAsStateWithLifecycle()?.value ?: questionTimes
        val pacingSummaryForAnalytics: AttemptPacingSummary? = remember(
            paper,
            submittedAnswers,
            answers,
            isSubmitted,
            analyticsQuestionTimes,
            attempts
        ) {
            when {
                analyticsQuestionTimes.values.any { it > 0L } -> {
                    val evalAnswers = if (isSubmitted && submittedAnswers.isNotEmpty()) submittedAnswers else answers
                    QuestionPacingAnalyzer.computeSummary(paper, evalAnswers, analyticsQuestionTimes)
                }
                else -> {
                    val latestWithTiming = attempts.firstOrNull {
                        it.isSubmitted && it.getQuestionTimesMap().values.any { t -> t > 0L }
                    }
                    latestWithTiming?.let {
                        QuestionPacingAnalyzer.computeSummary(paper, it.getAnswersMap(), it.getQuestionTimesMap())
                    }
                }
            }
        }
        StudentHistoricalAnalysisDialog(
            todayTestSeconds = todayTestSeconds,
            todayAnalytics = todayAnalytics,
            historicalRecords = historicalRecords,
            dailyGoalMinutes = dailyGoalMinutes,
            isTestCurrentlyRunning = isExamStarted && !isSubmitted,
            onSetDailyGoalMinutes = onSetDailyGoalMinutes,
            onDismiss = { showHistoricalAnalyticsDialog = false },
            todayTestSecondsFlow = todayTestSecondsFlow,
            pacingSummary = pacingSummaryForAnalytics,
            immersiveSystemBars = isExamStarted && !isSubmitted
        )
    }

    BackHandler(enabled = showHistoryDialog || showHistoricalAnalyticsDialog) {
        when {
            showHistoricalAnalyticsDialog -> showHistoricalAnalyticsDialog = false
            showHistoryDialog -> showHistoryDialog = false
        }
    }

    when {
        isSubmitted -> {
            ExamResultAndReviewView(
                paper = paper,
                answers = answers,
                submittedStats = submittedStats,
                submittedAnswers = submittedAnswers,
                incorrectQuestionLog = incorrectQuestionLog,
                unattendedQuestionLog = unattendedQuestionLog,
                positiveMarks = positiveMarks,
                negativeMarks = negativeMarks,
                unattendedMarks = unattendedMarks,
                timeSpentSeconds = timeSpentSeconds,
                todayTestSeconds = todayTestSeconds,
                onRetakeFull = {
                    scrollMemory.markForward("student:active:${paper.id}")
                    onResetExam()
                },
                onRetryQuestions = { qNums ->
                    scrollMemory.markForward("student:active:${paper.id}")
                    onStartExam(qNums, null)
                },
                onExitToOverview = {
                    scrollMemory.markBack("student:overview:${paper.id}")
                    onExitToOverview()
                },
                onSelectAnswer = onSelectAnswer,
                onOpenHistory = { showHistoryDialog = true },
                onOpenAnalytics = { showHistoricalAnalyticsDialog = true },
                onOpenPsychometrics = onOpenPsychometrics,
                onSaveWeakAreasToKnowledgeSet = onSaveWeakAreasToKnowledgeSet,
                timeSpentSecondsFlow = timeSpentSecondsFlow,
                todayTestSecondsFlow = todayTestSecondsFlow,
                questionTimes = questionTimes,
                questionTimesFlow = questionTimesFlow,
                scrollMemory = scrollMemory,
                upscProfileState = upscProfileState,
                allParsedPapers = allParsedPapers,
                submittedSecondThoughts = submittedSecondThoughts,
                onToggleUpscBookmark = onToggleUpscBookmark,
                onToggleUpscMistakeResolved = onToggleUpscMistakeResolved,
                modifier = modifier
            )
        }
        isExamStarted -> {
            ActiveExamView(
                paper = paper,
                activeQuestions = activeQuestions,
                answers = answers,
                positiveMarks = positiveMarks,
                negativeMarks = negativeMarks,
                timeSpentSeconds = timeSpentSeconds,
                timeRemainingSeconds = timeRemainingSeconds,
                timerMode = timerMode,
                retryQuestionNumbers = retryQuestionNumbers,
                todayTestSeconds = todayTestSeconds,
                shuffleOptions = shuffleOptions,
                sessionSeed = sessionSeed,
                initialInterfaceMode = examInterfaceMode,
                onSelectAnswer = onSelectAnswer,
                onSubmitExam = {
                    scrollMemory.markForward("student:scorecard:${paper.id}")
                    scrollMemory.markForward("student:solutions:${paper.id}")
                    scrollMemory.markForward("student:diagnostics:${paper.id}")
                    scrollMemory.markForward("student:grid:${paper.id}")
                    onSubmitExam()
                },
                onExitToOverview = {
                    scrollMemory.markBack("student:overview:${paper.id}")
                    onExitToOverview()
                },
                onSwitchToFull = {
                    scrollMemory.markForward("student:active:${paper.id}")
                    onStartExam(null, null)
                },
                onOpenAnalytics = { showHistoricalAnalyticsDialog = true },
                timeSpentSecondsFlow = timeSpentSecondsFlow,
                timeRemainingSecondsFlow = timeRemainingSecondsFlow,
                todayTestSecondsFlow = todayTestSecondsFlow,
                onActiveQuestionChanged = onActiveQuestionChanged,
                cbtFontScaleStep = cbtFontScaleStep,
                onSetCbtFontScaleStep = onSetCbtFontScaleStep,
                scrollMemory = scrollMemory,
                bookmarkedQuestionKeys = upscProfileState.bookmarkedQuestionKeys,
                onToggleUpscBookmark = onToggleUpscBookmark,
                modifier = modifier
            )
        }
        else -> {
            ExamStartOverviewView(
                paper = paper,
                answers = answers,
                timeSpentSeconds = timeSpentSeconds,
                timerMode = timerMode,
                customTimeLimitMinutes = customTimeLimitMinutes,
                positiveMarks = positiveMarks,
                negativeMarks = negativeMarks,
                unattendedMarks = unattendedMarks,
                attempts = attempts,
                todayTestSeconds = todayTestSeconds,
                dailyGoalMinutes = dailyGoalMinutes,
                shuffleOptions = shuffleOptions,
                examInterfaceMode = examInterfaceMode,
                onSelectExamInterfaceMode = { examInterfaceMode = it },
                onToggleShuffleOptions = onToggleShuffleOptions,
                onSetTimerMode = onSetTimerMode,
                onSetCustomTimeLimit = onSetCustomTimeLimit,
                onStartExam = {
                    scrollMemory.markForward("student:active:${paper.id}")
                    onStartExam(null, customTimeLimitMinutes)
                },
                onResumeExam = {
                    scrollMemory.markForward("student:active:${paper.id}")
                    onResumeExam()
                },
                onOpenHistory = { showHistoryDialog = true },
                onOpenAnalytics = { showHistoricalAnalyticsDialog = true },
                onOpenPsychometrics = onOpenPsychometrics,
                onLoadAttempt = onLoadAttempt,
                onScanOmr = onScanOmr,
                timeSpentSecondsFlow = timeSpentSecondsFlow,
                todayTestSecondsFlow = todayTestSecondsFlow,
                scrollMemory = scrollMemory,
                modifier = modifier
            )
        }
    }
}
