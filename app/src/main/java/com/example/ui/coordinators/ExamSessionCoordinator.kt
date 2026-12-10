package com.example.ui.coordinators

import android.os.SystemClock
import com.example.data.AttemptEntity
import com.example.data.AttemptPacingSummary
import com.example.data.ExamSetPreferences
import com.example.data.PaperDao
import com.example.data.PaperEntity
import com.example.data.QuestionPacingAnalyzer
import com.example.data.toQuestionPaper
import com.example.model.ExamConfig
import com.example.model.QuestionPaper
import com.example.model.SecondThoughtEntry
import com.example.ui.ExamTimerMode
import com.example.ui.MainViewModel
import com.example.util.AnswerKeyMatcher
import com.example.util.ExamNumberGenerator
import com.example.util.OmrVisionProcessor
import com.example.util.TrustedTimeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Manages Student Portal exam session state, countdown/stopwatch ticker,
 * per-question pacing telemetry, attempt persistence, official one-time submission,
 * optical OMR scan recording, and attempt history review.
 */
class ExamSessionCoordinator(
    private val scope: CoroutineScope,
    private val paperDao: PaperDao,
    private val appPreferences: ExamSetPreferences,
    private val plannerCoordinator: PlannerCountdownCoordinator,
    private val savedPapersFlow: StateFlow<List<PaperEntity>>,
    private val allAttemptsFlow: StateFlow<List<AttemptEntity>>,
    private val currentPaperProvider: () -> QuestionPaper?,
    private val currentPaperEntityIdProvider: () -> Long?,
    private val onUpdateCurrentPaper: (QuestionPaper) -> Unit,
    private val onSchedulePaperAutoSave: (QuestionPaper) -> Unit,
    private val onFindMatchingPaperForScannedSheet: (bookletNumber: String, setCode: String, rollNumber: String) -> PaperEntity?,
    private val onLoadSavedPaper: (entity: PaperEntity, onComplete: (() -> Unit)?) -> Unit,
    private val onSelectTab: (Int) -> Unit,
    private val onStatusMessage: (String) -> Unit,
    private val onRecordSecondThoughts: (attemptKey: String, entries: List<SecondThoughtEntry>) -> Unit = { _, _ -> }
) {
    private val _currentAttemptId = MutableStateFlow<Long?>(null)
    val currentAttemptId: StateFlow<Long?> = _currentAttemptId.asStateFlow()

    private val _attempts = MutableStateFlow<List<AttemptEntity>>(emptyList())
    val attempts: StateFlow<List<AttemptEntity>> = _attempts.asStateFlow()

    private val _studentAnswers = MutableStateFlow<Map<Int, String>>(emptyMap())
    val studentAnswers: StateFlow<Map<Int, String>> = _studentAnswers.asStateFlow()

    private val _timeSpentSeconds = MutableStateFlow(0L)
    val timeSpentSeconds: StateFlow<Long> = _timeSpentSeconds.asStateFlow()

    private val _timerMode = MutableStateFlow(ExamTimerMode.COUNTDOWN)
    val timerMode: StateFlow<ExamTimerMode> = _timerMode.asStateFlow()

    private val _customTimeLimitMinutes = MutableStateFlow(30)
    val customTimeLimitMinutes: StateFlow<Int> = _customTimeLimitMinutes.asStateFlow()

    private val _timeRemainingSeconds = MutableStateFlow(30 * 60L)
    val timeRemainingSeconds: StateFlow<Long> = _timeRemainingSeconds.asStateFlow()

    private val _isExamSubmitted = MutableStateFlow(false)
    val isExamSubmitted: StateFlow<Boolean> = _isExamSubmitted.asStateFlow()

    private val _shuffleOptions = MutableStateFlow(appPreferences.getShuffleOptions())
    val shuffleOptions: StateFlow<Boolean> = _shuffleOptions.asStateFlow()

    private val _examSessionSeed = MutableStateFlow(System.currentTimeMillis())
    val examSessionSeed: StateFlow<Long> = _examSessionSeed.asStateFlow()

    private val _submittedAnswers = MutableStateFlow<Map<Int, String>>(emptyMap())
    val submittedAnswers: StateFlow<Map<Int, String>> = _submittedAnswers.asStateFlow()

    private val _submittedStats = MutableStateFlow<MainViewModel.Companion.TestStats?>(null)
    val submittedStats: StateFlow<MainViewModel.Companion.TestStats?> = _submittedStats.asStateFlow()

    private val _incorrectQuestionLog = MutableStateFlow<Set<Int>>(emptySet())
    val incorrectQuestionLog: StateFlow<Set<Int>> = _incorrectQuestionLog.asStateFlow()

    private val _unattendedQuestionLog = MutableStateFlow<Set<Int>>(emptySet())
    val unattendedQuestionLog: StateFlow<Set<Int>> = _unattendedQuestionLog.asStateFlow()

    private val _isExamStarted = MutableStateFlow(false)
    val isExamStarted: StateFlow<Boolean> = _isExamStarted.asStateFlow()

    private val _retryQuestionNumbers = MutableStateFlow<List<Int>?>(null)
    val retryQuestionNumbers: StateFlow<List<Int>?> = _retryQuestionNumbers.asStateFlow()

    private val _examConfig = MutableStateFlow(ExamConfig())
    val examConfig: StateFlow<ExamConfig> = _examConfig.asStateFlow()

    private val _currentQuestionTimes = MutableStateFlow<Map<Int, Long>>(emptyMap())
    val currentQuestionTimes: StateFlow<Map<Int, Long>> = _currentQuestionTimes.asStateFlow()

    private val _submittedSecondThoughts = MutableStateFlow<List<SecondThoughtEntry>>(emptyList())
    val submittedSecondThoughts: StateFlow<List<SecondThoughtEntry>> = _submittedSecondThoughts.asStateFlow()

    private val initialAnswersAccumulator = mutableMapOf<Int, String>()
    private val questionTimesAccumulator = mutableMapOf<Int, Long>()
    private var activeTrackedQuestionNum: Int? = null
    private var activeQuestionStartedElapsedMs: Long = 0L
    private var activeQuestionRemainderMs: Long = 0L
    private var examTimerLastTickElapsedMs: Long = 0L
    private var examTimerRemainderMs: Long = 0L
    private var examTimerLastRoomFlushElapsedMs: Long = 0L

    private var examTimerJob: Job? = null
    private var attemptHistoryJob: Job? = null

    fun applyRestoredShuffleOption(shuffle: Boolean) {
        _shuffleOptions.value = shuffle
    }

    fun applyPreLoadDuration(minutes: Int) {
        _customTimeLimitMinutes.value = minutes
        _timeRemainingSeconds.value = minutes * 60L
        _timerMode.value = ExamTimerMode.COUNTDOWN
    }

    fun resetSessionOnParseAndSet(paper: QuestionPaper) {
        val meta = paper.metadata
        _studentAnswers.value = emptyMap()
        initialAnswersAccumulator.clear()
        _submittedSecondThoughts.value = emptyList()
        _isExamSubmitted.value = false
        _isExamStarted.value = false
        _retryQuestionNumbers.value = null
        _customTimeLimitMinutes.value = meta.durationMinutes
        _timeRemainingSeconds.value = meta.durationMinutes * 60L
        _timerMode.value = ExamTimerMode.COUNTDOWN
        _examConfig.value = _examConfig.value.copy(
            examTitle = meta.title,
            subject = meta.subject,
            seriesCode = meta.setNumber.ifBlank { "SET - 1" },
            durationMinutes = meta.durationMinutes,
            timeAllowed = "${meta.durationMinutes} Minutes",
            positiveMarks = meta.positiveMarks,
            negativeMarks = meta.negativeMarks,
            unattendedMarks = meta.unattendedMarks,
            markingScheme = meta.markingScheme.ifBlank { "CUSTOM" },
            msqScoringPolicy = meta.msqScoringPolicy,
            maxMarks = String.format(Locale.US, "%.2f", meta.positiveMarks * paper.questions.size),
            rollNumber = meta.rollNumber,
            bookletNumber = meta.bookletNumber
        )
    }

    fun applyLoadedPaperSession(
        paper: QuestionPaper,
        entityTitle: String,
        entitySubject: String,
        entitySetNumber: String,
        unsubmittedAttempt: AttemptEntity?
    ) {
        val meta = paper.metadata
        _customTimeLimitMinutes.value = meta.durationMinutes
        _timeRemainingSeconds.value = meta.durationMinutes * 60L
        _timerMode.value = ExamTimerMode.COUNTDOWN

        if (unsubmittedAttempt != null) {
            val loadedQTimes = unsubmittedAttempt.getQuestionTimesMap()
            questionTimesAccumulator.clear()
            questionTimesAccumulator.putAll(loadedQTimes)
            _currentQuestionTimes.value = loadedQTimes
            initialAnswersAccumulator.clear()
            initialAnswersAccumulator.putAll(unsubmittedAttempt.getInitialAnswersMap())
            _submittedSecondThoughts.value = emptyList()
            activeTrackedQuestionNum = null
            _currentAttemptId.value = unsubmittedAttempt.id
            _studentAnswers.value = unsubmittedAttempt.getAnswersMap()
            _timeSpentSeconds.value = unsubmittedAttempt.timeSpentSeconds
            _isExamSubmitted.value = false
            _isExamStarted.value = false
            _retryQuestionNumbers.value = null
        } else {
            questionTimesAccumulator.clear()
            _currentQuestionTimes.value = emptyMap()
            initialAnswersAccumulator.clear()
            _submittedSecondThoughts.value = emptyList()
            activeTrackedQuestionNum = null
            _currentAttemptId.value = null
            _studentAnswers.value = emptyMap()
            _timeSpentSeconds.value = 0L
            _isExamSubmitted.value = false
            _isExamStarted.value = false
            _retryQuestionNumbers.value = null
        }

        _examConfig.value = _examConfig.value.copy(
            examTitle = entityTitle,
            subject = entitySubject,
            seriesCode = entitySetNumber.ifBlank { "SET - 1" },
            durationMinutes = meta.durationMinutes,
            positiveMarks = meta.positiveMarks,
            negativeMarks = meta.negativeMarks,
            unattendedMarks = meta.unattendedMarks,
            markingScheme = meta.markingScheme.ifBlank { "CUSTOM" },
            msqScoringPolicy = meta.msqScoringPolicy,
            timeAllowed = "${meta.durationMinutes} Minutes",
            rollNumber = meta.rollNumber,
            bookletNumber = meta.bookletNumber,
            maxMarks = String.format(Locale.US, "%.2f", meta.positiveMarks * paper.questions.size)
        )
    }

    fun applyMetadataToExamConfig(updatedPaper: QuestionPaper) {
        val meta = updatedPaper.metadata
        _examConfig.value = _examConfig.value.copy(
            examTitle = meta.title,
            subject = meta.subject,
            seriesCode = meta.setNumber,
            rollNumber = meta.rollNumber,
            bookletNumber = meta.bookletNumber,
            durationMinutes = meta.durationMinutes,
            positiveMarks = meta.positiveMarks,
            negativeMarks = meta.negativeMarks,
            unattendedMarks = meta.unattendedMarks,
            markingScheme = meta.markingScheme.ifBlank { "CUSTOM" },
            msqScoringPolicy = meta.msqScoringPolicy,
            timeAllowed = "${meta.durationMinutes} Minutes",
            maxMarks = "${(meta.positiveMarks * updatedPaper.questions.size).toInt()}"
        )
        if (!_isExamStarted.value) {
            _customTimeLimitMinutes.value = meta.durationMinutes
            _timeRemainingSeconds.value = meta.durationMinutes * 60L
        }
    }

    fun clearSessionOnPaperClear() {
        stopTimerTicker()
        _studentAnswers.value = emptyMap()
        initialAnswersAccumulator.clear()
        _submittedSecondThoughts.value = emptyList()
        questionTimesAccumulator.clear()
        _currentQuestionTimes.value = emptyMap()
        activeTrackedQuestionNum = null
        _isExamSubmitted.value = false
        _isExamStarted.value = false
        _currentAttemptId.value = null
    }

    suspend fun recalculateAttemptsForPaper(paperId: Long, updatedPaper: QuestionPaper) {
        try {
            val attempts = paperDao.getAttemptsForPaper(paperId).first()
            val submittedAttempts = attempts.filter { it.isSubmitted }
            if (submittedAttempts.isEmpty()) return

            submittedAttempts.forEach { attempt ->
                val answersMap = attempt.getAnswersMap()
                val stats = MainViewModel.calculateTestStats(updatedPaper, answersMap)
                if (stats.score != attempt.score ||
                    stats.correct != attempt.correctCount ||
                    stats.incorrect != attempt.incorrectCount ||
                    stats.unanswered != attempt.unansweredCount ||
                    stats.total != attempt.totalQuestions
                ) {
                    val updatedAttempt = attempt.copy(
                        score = stats.score,
                        correctCount = stats.correct,
                        incorrectCount = stats.incorrect,
                        unansweredCount = stats.unanswered,
                        totalQuestions = stats.total
                    )
                    paperDao.updateAttempt(updatedAttempt)

                    if (_currentAttemptId.value == attempt.id && _isExamSubmitted.value) {
                        withContext(Dispatchers.Main) {
                            _submittedStats.value = stats
                            _incorrectQuestionLog.value = updatedPaper.questions.filter { q ->
                                val grade = AnswerKeyMatcher.scoreQuestion(
                                    question = q,
                                    userAnswer = answersMap[q.num],
                                    positiveMarks = stats.positiveMarks,
                                    negativeMarks = stats.negativeMarks,
                                    unattendedMarks = stats.unattendedMarks,
                                    msqPolicy = updatedPaper.metadata.msqScoringPolicy
                                )
                                grade.status == AnswerKeyMatcher.QuestionGradeStatus.INCORRECT ||
                                    grade.status == AnswerKeyMatcher.QuestionGradeStatus.PARTIAL
                            }.map { it.num }.toSet()
                            _unattendedQuestionLog.value = updatedPaper.questions.filter { q ->
                                answersMap[q.num].isNullOrBlank()
                            }.map { it.num }.toSet()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Non-critical background recalculation safe failure
        }
    }

    fun selectAnswer(qNum: Int, option: String) {
        val normalized = AnswerKeyMatcher.normalizeKey(option)
        if (!_isExamSubmitted.value && normalized.isNotBlank() && !initialAnswersAccumulator.containsKey(qNum)) {
            initialAnswersAccumulator[qNum] = normalized
        }
        val current = _studentAnswers.value.toMutableMap()
        if (normalized.isBlank()) {
            current.remove(qNum)
        } else {
            current[qNum] = normalized
        }
        _studentAnswers.value = current

        if (!_isExamSubmitted.value) {
            saveCurrentAttempt()
        }
    }

    fun toggleMultiAnswerOption(qNum: Int, option: String) {
        val existing = _studentAnswers.value[qNum]
        val next = AnswerKeyMatcher.toggleSelection(existing, option)
        selectAnswer(qNum, next)
    }

    fun updateTimeSpent(seconds: Long) {
        if (_isExamSubmitted.value || _timeSpentSeconds.value == seconds) return
        _timeSpentSeconds.value = seconds
        saveCurrentAttempt()
    }

    fun setTimerMode(mode: ExamTimerMode) {
        _timerMode.value = mode
        if (mode == ExamTimerMode.COUNTDOWN) {
            _timeRemainingSeconds.value = _customTimeLimitMinutes.value * 60L
        }
    }

    fun setCustomTimeLimitMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 360)
        _customTimeLimitMinutes.value = clamped
        if (!_isExamStarted.value || _timerMode.value == ExamTimerMode.COUNTDOWN) {
            _timeRemainingSeconds.value = clamped * 60L
        }
    }

    fun setShuffleOptions(enabled: Boolean) {
        _shuffleOptions.value = enabled
        appPreferences.setShuffleOptions(enabled)
    }

    fun onActiveExamQuestionChanged(qNum: Int?) {
        val nowElapsed = SystemClock.elapsedRealtime()
        commitActiveQuestionElapsed(nowElapsed)
        activeTrackedQuestionNum = qNum
        activeQuestionStartedElapsedMs = nowElapsed
        activeQuestionRemainderMs = 0L
    }

    private fun commitActiveQuestionElapsed(nowElapsed: Long = SystemClock.elapsedRealtime()) {
        val qNum = activeTrackedQuestionNum ?: return
        if (!_isExamStarted.value || _isExamSubmitted.value) return
        val deltaMs = (nowElapsed - activeQuestionStartedElapsedMs).coerceAtLeast(0L)
        activeQuestionStartedElapsedMs = nowElapsed
        if (deltaMs <= 0L) return
        activeQuestionRemainderMs += deltaMs
        val wholeSecs = activeQuestionRemainderMs / 1000L
        if (wholeSecs > 0L) {
            activeQuestionRemainderMs %= 1000L
            val next = (questionTimesAccumulator[qNum] ?: 0L) + wholeSecs
            questionTimesAccumulator[qNum] = next
            _currentQuestionTimes.value = questionTimesAccumulator.toMap()
        }
    }

    fun resolveCurrentPaperPacingSummary(): AttemptPacingSummary? {
        val paper = currentPaperProvider() ?: return null
        val activeTimes = _currentQuestionTimes.value
        if (activeTimes.isNotEmpty()) {
            val answers = if (_isExamSubmitted.value && _submittedAnswers.value.isNotEmpty()) {
                _submittedAnswers.value
            } else {
                _studentAnswers.value
            }
            val summary = QuestionPacingAnalyzer.computeSummary(paper, answers, activeTimes)
            if (summary.hasPacingData) return summary
        }
        val latestSubmitted = _attempts.value
            .filter { it.isSubmitted }
            .maxByOrNull { it.submittedAt ?: it.createdAt }
            ?: return null
        return QuestionPacingAnalyzer.computeSummary(paper, latestSubmitted).takeIf { it.hasPacingData }
    }

    fun syncExamTickerWithClock() {
        if (!_isExamStarted.value || _isExamSubmitted.value) return
        val nowElapsed = SystemClock.elapsedRealtime()
        if (examTimerLastTickElapsedMs == 0L) {
            examTimerLastTickElapsedMs = nowElapsed
            activeQuestionStartedElapsedMs = nowElapsed
            return
        }
        val deltaMs = (nowElapsed - examTimerLastTickElapsedMs).coerceAtLeast(0L)
        examTimerLastTickElapsedMs = nowElapsed
        if (deltaMs > 0L) {
            examTimerRemainderMs += deltaMs
            val wholeSecs = examTimerRemainderMs / 1000L
            if (wholeSecs > 0L) {
                examTimerRemainderMs %= 1000L
                _timeSpentSeconds.value += wholeSecs
                plannerCoordinator.addTestSecondsTick(wholeSecs)

                if (_timerMode.value == ExamTimerMode.COUNTDOWN) {
                    val remaining = (_timeRemainingSeconds.value - wholeSecs).coerceAtLeast(0L)
                    _timeRemainingSeconds.value = remaining
                    if (remaining <= 0L) {
                        commitActiveQuestionElapsed(nowElapsed)
                        submitExam()
                        onStatusMessage("Time's up! Examination auto-submitted.")
                        return
                    }
                }
            }
        }
        commitActiveQuestionElapsed(nowElapsed)
    }

    private fun startTimerTicker() {
        examTimerJob?.cancel()
        val startElapsed = SystemClock.elapsedRealtime()
        examTimerLastTickElapsedMs = startElapsed
        examTimerRemainderMs = 0L
        examTimerLastRoomFlushElapsedMs = startElapsed
        activeQuestionStartedElapsedMs = startElapsed
        activeQuestionRemainderMs = 0L
        examTimerJob = scope.launch {
            while (_isExamStarted.value && !_isExamSubmitted.value) {
                delay(1000L)
                if (!_isExamStarted.value || _isExamSubmitted.value) break

                syncExamTickerWithClock()
                if (_isExamSubmitted.value) break

                val nowElapsed = SystemClock.elapsedRealtime()
                if (nowElapsed - examTimerLastRoomFlushElapsedMs >= 30_000L) {
                    examTimerLastRoomFlushElapsedMs = nowElapsed
                    saveCurrentAttempt()
                    plannerCoordinator.saveTodayDailyAnalytics()
                }
            }
        }
    }

    private fun stopTimerTicker() {
        examTimerJob?.cancel()
        examTimerJob = null
        if (_isExamStarted.value && !_isExamSubmitted.value) {
            syncExamTickerWithClock()
        }
        activeTrackedQuestionNum = null
        examTimerLastTickElapsedMs = 0L
        plannerCoordinator.saveTodayDailyAnalytics()
    }

    private fun saveCurrentAttempt() {
        val paperId = currentPaperEntityIdProvider() ?: return
        val attemptId = _currentAttemptId.value
        val paper = currentPaperProvider() ?: return
        commitActiveQuestionElapsed()
        val currentTime = _timeSpentSeconds.value
        val answers = _studentAnswers.value.toMap()
        val initialAnswersSnapshot = initialAnswersAccumulator.toMap()
        val questionTimesSnapshot = questionTimesAccumulator.toMap()
        val isSubmitted = _isExamSubmitted.value

        if (isSubmitted) return

        scope.launch(Dispatchers.IO) {
            val stats = MainViewModel.calculateTestStats(paper, answers)
            val answersJson = AttemptEntity.buildAnswersJson(
                map = answers,
                questionTimes = questionTimesSnapshot,
                initialAnswers = initialAnswersSnapshot
            )
            if (attemptId == null) {
                val newAttempt = AttemptEntity(
                    paperId = paperId,
                    answersJson = answersJson,
                    totalQuestions = stats.total,
                    isSubmitted = isSubmitted,
                    score = stats.score,
                    correctCount = stats.correct,
                    incorrectCount = stats.incorrect,
                    unansweredCount = stats.unanswered,
                    timeSpentSeconds = currentTime,
                    submittedAt = if (isSubmitted) TrustedTimeManager.getTrustedTimeMillis() else null
                )
                val newId = paperDao.insertAttempt(newAttempt)
                withContext(Dispatchers.Main) {
                    _currentAttemptId.value = newId
                }
                loadAttemptHistory(paperId)
            } else {
                val existing = paperDao.getAttemptById(attemptId)
                if (existing != null && !existing.isSubmitted) {
                    val updated = existing.copy(
                        answersJson = answersJson,
                        timeSpentSeconds = currentTime,
                        totalQuestions = stats.total,
                        isSubmitted = isSubmitted,
                        score = stats.score,
                        correctCount = stats.correct,
                        incorrectCount = stats.incorrect,
                        unansweredCount = stats.unanswered,
                        submittedAt = if (isSubmitted) (existing.submittedAt ?: TrustedTimeManager.getTrustedTimeMillis()) else null
                    )
                    paperDao.updateAttempt(updated)
                    loadAttemptHistory(paperId)
                }
            }
        }
    }

    fun submitExam() {
        if (_isExamSubmitted.value) return
        stopTimerTicker()
        _isExamSubmitted.value = true
        _retryQuestionNumbers.value = null

        val paperId = currentPaperEntityIdProvider() ?: return
        val attemptId = _currentAttemptId.value
        val paper = currentPaperProvider() ?: return

        val answersSnapshot = _studentAnswers.value.toMap()
        val initialAnswersSnapshot = initialAnswersAccumulator.toMap()
        val questionTimesSnapshot = questionTimesAccumulator.toMap()
        _submittedAnswers.value = answersSnapshot

        val stats = MainViewModel.calculateTestStats(paper, answersSnapshot)
        _submittedStats.value = stats

        val trustedNow = TrustedTimeManager.getTrustedTimeMillis()
        val secondThoughts = computeSecondThoughtsForAttempt(
            paper = paper,
            initialAnswers = initialAnswersSnapshot,
            finalAnswers = answersSnapshot,
            timestamp = trustedNow
        )
        _submittedSecondThoughts.value = secondThoughts

        val incorrectSet = paper.questions.filter { q ->
            val grade = AnswerKeyMatcher.scoreQuestion(
                question = q,
                userAnswer = answersSnapshot[q.num],
                positiveMarks = stats.positiveMarks,
                negativeMarks = stats.negativeMarks,
                unattendedMarks = stats.unattendedMarks,
                msqPolicy = paper.metadata.msqScoringPolicy
            )
            grade.status == AnswerKeyMatcher.QuestionGradeStatus.INCORRECT ||
                grade.status == AnswerKeyMatcher.QuestionGradeStatus.PARTIAL
        }.map { it.num }.toSet()
        _incorrectQuestionLog.value = incorrectSet

        val unattendedSet = paper.questions.filter { q ->
            answersSnapshot[q.num].isNullOrBlank()
        }.map { it.num }.toSet()
        _unattendedQuestionLog.value = unattendedSet

        val finalRoll = _examConfig.value.rollNumber.takeIf { it.isNotBlank() }
            ?: paper.metadata.rollNumber.takeIf { it.isNotBlank() }
            ?: ExamNumberGenerator.generateRollNumber()
        val finalBooklet = _examConfig.value.bookletNumber.takeIf { it.isNotBlank() }
            ?: paper.metadata.bookletNumber.takeIf { it.isNotBlank() }
            ?: ExamNumberGenerator.generateBookletNumber()
        val finalCode = _examConfig.value.seriesCode.takeIf { it.isNotBlank() }
            ?: paper.metadata.setNumber.takeIf { it.isNotBlank() }
            ?: "Set A"

        scope.launch(Dispatchers.IO) {
            val answersJson = AttemptEntity.buildAnswersJson(
                map = answersSnapshot,
                rollNumber = finalRoll,
                bookletNumber = finalBooklet,
                bookletCode = finalCode,
                questionTimes = questionTimesSnapshot,
                initialAnswers = initialAnswersSnapshot
            )
            val trustedSubmissionTime = TrustedTimeManager.getTrustedTimeMillis()
            val updatedAttempt = if (attemptId != null) {
                paperDao.getAttemptById(attemptId)?.copy(
                    answersJson = answersJson,
                    totalQuestions = stats.total,
                    isSubmitted = true,
                    correctCount = stats.correct,
                    incorrectCount = stats.incorrect,
                    unansweredCount = stats.unanswered,
                    score = stats.score,
                    timeSpentSeconds = _timeSpentSeconds.value,
                    submittedAt = trustedSubmissionTime
                )
            } else {
                AttemptEntity(
                    paperId = paperId,
                    answersJson = answersJson,
                    totalQuestions = stats.total,
                    isSubmitted = true,
                    correctCount = stats.correct,
                    incorrectCount = stats.incorrect,
                    unansweredCount = stats.unanswered,
                    score = stats.score,
                    timeSpentSeconds = _timeSpentSeconds.value,
                    submittedAt = trustedSubmissionTime
                )
            }

            if (updatedAttempt != null) {
                val persistedId = if (updatedAttempt.id == 0L) {
                    val newId = paperDao.insertAttempt(updatedAttempt)
                    withContext(Dispatchers.Main) { _currentAttemptId.value = newId }
                    newId
                } else {
                    paperDao.updateAttempt(updatedAttempt)
                    updatedAttempt.id
                }
                if (secondThoughts.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        onRecordSecondThoughts("att_${paperId}_${persistedId}", secondThoughts)
                    }
                }
                loadAttemptHistory(paperId)
            }
            plannerCoordinator.recordTestCompletionInDailyAnalytics(
                questionsAttempted = answersSnapshot.size,
                correctCount = stats.correct
            )
        }
    }

    private fun computeSecondThoughtsForAttempt(
        paper: QuestionPaper,
        initialAnswers: Map<Int, String>,
        finalAnswers: Map<Int, String>,
        timestamp: Long
    ): List<SecondThoughtEntry> {
        if (initialAnswers.isEmpty() || finalAnswers.isEmpty()) return emptyList()
        return paper.questions.mapNotNull { q ->
            if (q.isNeutralized || q.correctAnswer.isNullOrBlank()) return@mapNotNull null
            val initAns = initialAnswers[q.num]?.trim().orEmpty()
            val finalAns = finalAnswers[q.num]?.trim().orEmpty()
            if (initAns.isBlank() || finalAns.isBlank()) return@mapNotNull null
            if (AnswerKeyMatcher.areKeysEquivalent(initAns, finalAns)) return@mapNotNull null
            SecondThoughtEntry(
                questionNum = q.num,
                initialAnswer = initAns,
                finalAnswer = finalAns,
                initialWasCorrect = AnswerKeyMatcher.areKeysEquivalent(initAns, q.correctAnswer),
                finalIsCorrect = AnswerKeyMatcher.areKeysEquivalent(finalAns, q.correctAnswer),
                changedAt = timestamp
            )
        }
    }

    fun submitScannedOmrResult(
        result: OmrVisionProcessor.OmrScanOutput,
        candidateRollNumber: String? = null,
        candidateBookletNumber: String? = null,
        candidateBookletCode: String? = null
    ) {
        val finalRoll = candidateRollNumber ?: result.headerResult?.rollNumber ?: ""
        val finalBooklet = candidateBookletNumber ?: result.headerResult?.bookletNumber ?: ""
        val finalCode = candidateBookletCode ?: result.headerResult?.bookletCode ?: ""

        val paper = currentPaperProvider()
            ?: onFindMatchingPaperForScannedSheet(finalBooklet, finalCode, finalRoll)?.let { matched ->
                onLoadSavedPaper(matched, null)
                matched.toQuestionPaper()
            }
            ?: savedPapersFlow.value.firstOrNull()?.let { first ->
                onLoadSavedPaper(first, null)
                first.toQuestionPaper()
            }
            ?: return
        val paperId = currentPaperEntityIdProvider() ?: paper.id

        stopTimerTicker()
        _isExamStarted.value = false
        _isExamSubmitted.value = true
        _retryQuestionNumbers.value = null

        val answersSnapshot = mutableMapOf<Int, String>()
        for ((qNum, qResult) in result.questionResults) {
            val mark = qResult.selectedOption?.toString()
            if (!mark.isNullOrBlank() && !qResult.isMultipleMarked) {
                answersSnapshot[qNum] = mark
            }
        }

        _studentAnswers.value = answersSnapshot
        _submittedAnswers.value = answersSnapshot

        val pos = if (paper.metadata.positiveMarks > 0.0) paper.metadata.positiveMarks else 4.0
        val neg = if (paper.metadata.negativeMarks >= 0.0) paper.metadata.negativeMarks else 1.0
        val unk = if (paper.metadata.unattendedMarks >= 0.0) paper.metadata.unattendedMarks else 0.0
        val incorrectAll = result.incorrectCount + result.multipleMarkedCount
        val penaltyIncorrect = Math.round(incorrectAll * neg * 100.0) / 100.0
        val penaltyUnattended = Math.round(result.unattemptedCount * unk * 100.0) / 100.0
        val omrScore = if (result.questionMarks.isNotEmpty()) {
            result.exactScore
        } else {
            Math.round(((result.correctCount * pos) - penaltyIncorrect - penaltyUnattended) * 100.0) / 100.0
        }
        val stats = MainViewModel.Companion.TestStats(
            total = result.totalQuestions,
            correct = result.correctCount,
            incorrect = incorrectAll,
            unanswered = result.unattemptedCount,
            score = omrScore,
            rawScore = omrScore,
            penaltyIncorrect = penaltyIncorrect,
            penaltyUnattended = penaltyUnattended,
            maxPossibleMarks = result.totalQuestions * pos,
            positiveMarks = pos,
            negativeMarks = neg,
            unattendedMarks = unk
        )
        _submittedStats.value = stats

        val incorrectSet = result.questionResults.values
            .filter { q ->
                val officialQuestion = paper.questions.getOrNull(q.questionNum - 1)
                val isNeutralized = officialQuestion?.isNeutralized == true
                !isNeutralized && (
                    q.isMultipleMarked ||
                        (q.selectedOption != null && !AnswerKeyMatcher.areKeysEquivalent(officialQuestion?.correctAnswer, q.selectedOption.toString()))
                    )
            }
            .map { it.questionNum }
            .toSet()
        _incorrectQuestionLog.value = incorrectSet

        val unattendedSet = result.questionResults.values
            .filter { !it.isMultipleMarked && it.selectedOption == null }
            .map { it.questionNum }
            .toSet()
        _unattendedQuestionLog.value = unattendedSet

        scope.launch(Dispatchers.IO) {
            val trustedTime = TrustedTimeManager.getTrustedTimeMillis()
            val answersJson = AttemptEntity.buildAnswersJson(
                map = answersSnapshot,
                rollNumber = finalRoll,
                bookletNumber = finalBooklet,
                bookletCode = finalCode
            )
            val scannedAttempt = AttemptEntity(
                paperId = paperId,
                answersJson = answersJson,
                totalQuestions = stats.total,
                isSubmitted = true,
                correctCount = stats.correct,
                incorrectCount = stats.incorrect,
                unansweredCount = stats.unanswered,
                score = stats.score,
                timeSpentSeconds = _timeSpentSeconds.value.coerceAtLeast(60L),
                submittedAt = trustedTime
            )

            val newId = paperDao.insertAttempt(scannedAttempt)
            withContext(Dispatchers.Main) {
                _currentAttemptId.value = newId
                val rollSnippet = if (finalRoll.isNotBlank()) " | Roll: $finalRoll" else ""
                val maxStr = String.format(Locale.US, "%.2f", stats.maxPossibleMarks)
                onStatusMessage("OMR sheet evaluated$rollSnippet: Score ${stats.formattedScore} / $maxStr")
            }
            loadAttemptHistory(paperId)

            plannerCoordinator.recordTestCompletionInDailyAnalytics(
                questionsAttempted = result.attemptedCount,
                correctCount = stats.correct
            )
        }
    }

    fun startExam(questionNumbers: List<Int>? = null, customMinutes: Int? = null) {
        val totalQuestions = currentPaperProvider()?.questions?.size ?: 30
        val targetMinutes = customMinutes ?: if (_customTimeLimitMinutes.value <= 0) totalQuestions.coerceAtLeast(1) else _customTimeLimitMinutes.value
        setCustomTimeLimitMinutes(targetMinutes)
        _retryQuestionNumbers.value = questionNumbers
        if (questionNumbers == null) {
            _studentAnswers.value = emptyMap()
            _submittedAnswers.value = emptyMap()
            _submittedStats.value = null
            _incorrectQuestionLog.value = emptySet()
            _unattendedQuestionLog.value = emptySet()
            _currentAttemptId.value = null
            _examSessionSeed.value = System.currentTimeMillis()
            initialAnswersAccumulator.clear()
            _submittedSecondThoughts.value = emptyList()
            questionTimesAccumulator.clear()
            _currentQuestionTimes.value = emptyMap()
            activeTrackedQuestionNum = null
        }
        _timeSpentSeconds.value = 0L
        _timeRemainingSeconds.value = _customTimeLimitMinutes.value * 60L
        _isExamSubmitted.value = false
        _isExamStarted.value = true
        plannerCoordinator.recordTestStartInDailyAnalytics()
        saveCurrentAttempt()
        startTimerTicker()
    }

    fun resumeExam() {
        val limitSecs = _customTimeLimitMinutes.value * 60L
        if (_timerMode.value == ExamTimerMode.COUNTDOWN && limitSecs > 0L) {
            _timeRemainingSeconds.value = (limitSecs - _timeSpentSeconds.value).coerceAtLeast(1L)
        }
        _isExamStarted.value = true
        _isExamSubmitted.value = false
        startTimerTicker()
    }

    fun exitToExamOverview() {
        stopTimerTicker()
        _isExamStarted.value = false
        _isExamSubmitted.value = false
        _retryQuestionNumbers.value = null
        saveCurrentAttempt()
        plannerCoordinator.saveTodayDailyAnalytics()
    }

    fun resetStudentExam() {
        stopTimerTicker()
        _studentAnswers.value = emptyMap()
        _submittedAnswers.value = emptyMap()
        _submittedStats.value = null
        _incorrectQuestionLog.value = emptySet()
        _unattendedQuestionLog.value = emptySet()
        initialAnswersAccumulator.clear()
        _submittedSecondThoughts.value = emptyList()
        questionTimesAccumulator.clear()
        _currentQuestionTimes.value = emptyMap()
        activeTrackedQuestionNum = null
        _timeSpentSeconds.value = 0L
        val autoMins = (currentPaperProvider()?.questions?.size ?: 30).coerceAtLeast(1)
        _customTimeLimitMinutes.value = autoMins
        _timeRemainingSeconds.value = autoMins * 60L
        _isExamSubmitted.value = false
        _isExamStarted.value = true
        _retryQuestionNumbers.value = null
        _currentAttemptId.value = null
        saveCurrentAttempt()
        startTimerTicker()
    }

    fun loadAttemptHistory(paperId: Long) {
        attemptHistoryJob?.cancel()
        attemptHistoryJob = scope.launch(Dispatchers.IO) {
            paperDao.getAttemptsForPaper(paperId).collect { attempts ->
                withContext(Dispatchers.Main) {
                    _attempts.value = attempts
                }
            }
        }
    }

    fun loadOldAttempt(attempt: AttemptEntity) {
        stopTimerTicker()
        _currentAttemptId.value = attempt.id
        val answersMap = attempt.getAnswersMap()
        val loadedInitial = attempt.getInitialAnswersMap()
        val loadedQTimes = attempt.getQuestionTimesMap()
        initialAnswersAccumulator.clear()
        initialAnswersAccumulator.putAll(loadedInitial)
        questionTimesAccumulator.clear()
        questionTimesAccumulator.putAll(loadedQTimes)
        _currentQuestionTimes.value = loadedQTimes
        activeTrackedQuestionNum = null
        _studentAnswers.value = answersMap
        _timeSpentSeconds.value = attempt.timeSpentSeconds
        _isExamSubmitted.value = attempt.isSubmitted
        _isExamStarted.value = true
        _retryQuestionNumbers.value = null

        val paper = currentPaperProvider()
        if (paper != null && attempt.isSubmitted) {
            _submittedAnswers.value = answersMap
            _submittedSecondThoughts.value = computeSecondThoughtsForAttempt(
                paper = paper,
                initialAnswers = loadedInitial,
                finalAnswers = answersMap,
                timestamp = attempt.submittedAt ?: attempt.createdAt
            )
            val stats = MainViewModel.calculateTestStats(paper, answersMap)
            _submittedStats.value = stats
            _incorrectQuestionLog.value = paper.questions.filter { q ->
                val grade = AnswerKeyMatcher.scoreQuestion(
                    question = q,
                    userAnswer = answersMap[q.num],
                    positiveMarks = stats.positiveMarks,
                    negativeMarks = stats.negativeMarks,
                    unattendedMarks = stats.unattendedMarks,
                    msqPolicy = paper.metadata.msqScoringPolicy
                )
                grade.status == AnswerKeyMatcher.QuestionGradeStatus.INCORRECT ||
                    grade.status == AnswerKeyMatcher.QuestionGradeStatus.PARTIAL
            }.map { it.num }.toSet()
            _unattendedQuestionLog.value = paper.questions.filter { q ->
                answersMap[q.num].isNullOrBlank()
            }.map { it.num }.toSet()
        } else {
            _submittedSecondThoughts.value = emptyList()
            val limitSecs = _customTimeLimitMinutes.value * 60L
            if (_timerMode.value == ExamTimerMode.COUNTDOWN && limitSecs > 0L) {
                _timeRemainingSeconds.value = (limitSecs - attempt.timeSpentSeconds).coerceAtLeast(1L)
            }
            startTimerTicker()
        }

        onSelectTab(2)
    }

    fun reviewCompletedPaperAttempt(paper: PaperEntity) {
        onLoadSavedPaper(paper) {
            scope.launch(Dispatchers.IO) {
                val latest = allAttemptsFlow.value
                    .filter { it.paperId == paper.id && it.isSubmitted }
                    .maxByOrNull { it.submittedAt ?: it.createdAt }
                    ?: paperDao.getAttemptsForPaper(paper.id).first()
                        .filter { it.isSubmitted }
                        .maxByOrNull { it.submittedAt ?: it.createdAt }
                withContext(Dispatchers.Main) {
                    if (latest != null) {
                        loadOldAttempt(latest)
                    } else {
                        _isExamStarted.value = false
                        _isExamSubmitted.value = false
                        onSelectTab(2)
                    }
                }
            }
        }
    }

    fun updateExamConfig(config: ExamConfig) {
        _examConfig.value = config
        val active = currentPaperProvider()
        if (active != null) {
            val updatedMeta = active.metadata.copy(
                durationMinutes = config.durationMinutes,
                positiveMarks = config.positiveMarks,
                negativeMarks = config.negativeMarks,
                unattendedMarks = config.unattendedMarks,
                msqScoringPolicy = config.msqScoringPolicy
            )
            val updatedPaper = active.copy(metadata = updatedMeta)
            onUpdateCurrentPaper(updatedPaper)
            val linkedId = currentPaperEntityIdProvider() ?: (if (active.id > 0L) active.id else null)
            if (linkedId != null && linkedId > 0L) {
                appPreferences.setPaperMsqPolicy(linkedId, config.msqScoringPolicy)
            }
            onSchedulePaperAutoSave(updatedPaper)
        }
        if (!_isExamStarted.value) {
            _customTimeLimitMinutes.value = config.durationMinutes
            _timeRemainingSeconds.value = config.durationMinutes * 60L
        }
    }
}
