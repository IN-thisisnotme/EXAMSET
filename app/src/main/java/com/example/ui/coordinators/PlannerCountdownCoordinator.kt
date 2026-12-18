package com.example.ui.coordinators

import android.app.Application
import com.example.data.DailyStudyAnalyticsEntity
import com.example.data.ExamSetPreferences
import com.example.data.PaperDao
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.model.BrainLabActivity
import com.example.model.BrainLabSettings
import com.example.model.BrainLabStats
import com.example.model.DueSuggestionCategory
import com.example.model.ExamCountdownTarget
import com.example.model.FlashcardSrsState
import com.example.model.HeadwordQueueItem
import com.example.model.KnowledgeCollectionType
import com.example.model.LogicGamesSavedStore
import com.example.model.StudyDateUtils
import com.example.model.StudyDueSuggestion
import com.example.model.StudyTodoItem
import com.example.model.TodoLinkType
import com.example.model.TodoPriority
import com.example.model.VocabularyDeck
import com.example.ui.LibraryIndexState
import com.example.util.CountdownAlertScheduler
import com.example.util.CountdownScheduleOutcome
import com.example.util.FocusPomodoroController
import com.example.util.InAppCountdownAlert
import com.example.util.PomodoroUiState
import com.example.util.SpacedRepetitionEngine
import com.example.util.StudyNoteBlock
import com.example.util.StudyNoteParser
import com.example.util.TrustedTimeManager
import com.example.util.VocabularyEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class StudySrsInputs(
    val notes: List<StudyNoteEntity>,
    val flashcardSrs: Map<Long, Map<Int, FlashcardSrsState>>,
    val vocabDecks: List<VocabularyDeck>,
    val vocabSrs: Map<String, Map<String, FlashcardSrsState>>
)

/**
 * Manages Brain & Calm Lab telemetry, Exam-Day Countdowns & scheduling alerts,
 * Smart Study To-Do Planner, Focus Pomodoro timer, Daily Study Analytics,
 * and Smart Study Due Suggestions.
 */
class PlannerCountdownCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val paperDao: PaperDao,
    private val appPreferences: ExamSetPreferences,
    studyNotesFlow: StateFlow<List<StudyNoteEntity>>,
    flashcardSrsFlow: StateFlow<Map<Long, Map<Int, FlashcardSrsState>>>,
    vocabularyDecksFlow: StateFlow<List<VocabularyDeck>>,
    vocabularySrsFlow: StateFlow<Map<String, Map<String, FlashcardSrsState>>>,
    headwordInboxFlow: StateFlow<List<HeadwordQueueItem>>,
    savedPapersFlow: StateFlow<List<PaperEntity>>,
    libraryIndexFlow: StateFlow<LibraryIndexState>,
    private val onStatusMessage: (String) -> Unit
) {
    private val _todayStudyAnalytics = MutableStateFlow<DailyStudyAnalyticsEntity?>(null)
    val todayStudyAnalytics: StateFlow<DailyStudyAnalyticsEntity?> = _todayStudyAnalytics.asStateFlow()

    private val _todayTestSeconds = MutableStateFlow(0L)
    val todayTestSeconds: StateFlow<Long> = _todayTestSeconds.asStateFlow()

    private val _dailyGoalMinutes = MutableStateFlow(appPreferences.getDailyGoalMinutes())
    val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    private val _brainLabStats = MutableStateFlow(appPreferences.getBrainLabStats())
    val brainLabStats: StateFlow<BrainLabStats> = _brainLabStats.asStateFlow()

    private val _brainLabSettings = MutableStateFlow(appPreferences.getBrainLabSettings())
    val brainLabSettings: StateFlow<BrainLabSettings> = _brainLabSettings.asStateFlow()

    private val _logicGamesSavedStore = MutableStateFlow(appPreferences.getLogicGamesSavedStore())
    val logicGamesSavedStore: StateFlow<LogicGamesSavedStore> = _logicGamesSavedStore.asStateFlow()

    private val _examCountdowns = MutableStateFlow(appPreferences.getExamCountdowns())
    val examCountdowns: StateFlow<List<ExamCountdownTarget>> = _examCountdowns.asStateFlow()

    private val _countdownNowMillis = MutableStateFlow(TrustedTimeManager.getTrustedTimeMillis())
    val countdownNowMillis: StateFlow<Long> = _countdownNowMillis.asStateFlow()

    private val _defaultCountdownAlertMinutes = MutableStateFlow(appPreferences.getDefaultCountdownAlertLeadMinutes())
    val defaultCountdownAlertMinutes: StateFlow<Int> = _defaultCountdownAlertMinutes.asStateFlow()

    private val _activeInAppCountdownAlert = MutableStateFlow<InAppCountdownAlert?>(null)
    val activeInAppCountdownAlert: StateFlow<InAppCountdownAlert?> = _activeInAppCountdownAlert.asStateFlow()

    private val _studyTodos = MutableStateFlow(appPreferences.getStudyTodos())
    val studyTodos: StateFlow<List<StudyTodoItem>> = _studyTodos.asStateFlow()

    val focusPomodoroController: FocusPomodoroController = FocusPomodoroController(
        context = application,
        prefs = appPreferences,
        scope = scope,
        onFlushFocusSeconds = { secs -> recordStudySeconds(secs) },
        onFocusSessionCompleted = { todoId ->
            if (todoId != null) {
                incrementTodoPomodoro(todoId)
            }
        },
        onStatusMessage = onStatusMessage
    )

    val pomodoroState: StateFlow<PomodoroUiState> = focusPomodoroController.state

    private val studySrsInputsFlow = combine(
        studyNotesFlow,
        flashcardSrsFlow,
        vocabularyDecksFlow,
        vocabularySrsFlow
    ) { notes, fcSrs, vDecks, vSrs ->
        StudySrsInputs(notes, fcSrs, vDecks, vSrs)
    }

    val studyDueSuggestions: StateFlow<List<StudyDueSuggestion>> = combine(
        studySrsInputsFlow,
        headwordInboxFlow,
        savedPapersFlow,
        libraryIndexFlow
    ) { srsInputs, inbox, papers, libIndex ->
        val now = TrustedTimeManager.getTrustedTimeMillis()
        val suggestions = mutableListOf<StudyDueSuggestion>()

        // 1. Due SM-2 Flashcards
        srsInputs.notes.forEach { note ->
            try {
                val rule = note.parsedFormatRule()
                val blocks = StudyNoteParser.parseBlocks(note.rawContent, rule)
                val cards = blocks.filter { it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard }
                if (cards.isNotEmpty()) {
                    val stats = SpacedRepetitionEngine.computeDeckStats(
                        allCards = cards,
                        srsMap = srsInputs.flashcardSrs[note.id].orEmpty(),
                        nowMillis = now
                    )
                    val isFlashcardDeck = note.resolvedCollectionType() == KnowledgeCollectionType.FLASHCARDS
                    val dueOrReady = if (isFlashcardDeck) stats.actionableCount else stats.dueCount
                    if (stats.dueCount > 0 || (isFlashcardDeck && dueOrReady > 0)) {
                        val count = if (stats.dueCount > 0) stats.dueCount else dueOrReady
                        val subtitle = buildString {
                            if (stats.dueCount > 0) append("${stats.dueCount} due")
                            if (stats.dueCount > 0 && stats.newCount > 0) append(" • ")
                            if (stats.newCount > 0) append("${stats.newCount} new")
                            if (note.subject.isNotBlank()) append(" • ${note.subject}")
                        }
                        suggestions.add(
                            StudyDueSuggestion(
                                id = "fc-${note.id}",
                                category = DueSuggestionCategory.FLASHCARDS,
                                title = note.title.ifBlank { "Flashcard Deck" },
                                subtitle = subtitle,
                                count = count,
                                noteId = note.id
                            )
                        )
                    }
                }
            } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Skip corrupted note instead of dropping all due suggestions
            }
        }

        // 2. Due Vocabulary SRS Decks (per language)
        val vocabSummaries = VocabularyEngine.buildLanguageFolderSummaries(
            decks = srsInputs.vocabDecks,
            srsByDeck = srsInputs.vocabSrs,
            nowMillis = now
        )
        vocabSummaries.filter { it.dueCount > 0 }.forEach { summary ->
            suggestions.add(
                StudyDueSuggestion(
                    id = "vocab-${summary.language}",
                    category = DueSuggestionCategory.VOCABULARY,
                    title = "${summary.language} Vocabulary",
                    subtitle = "${summary.dueCount} word(s) due • ${summary.uniqueWords} total",
                    count = summary.dueCount,
                    language = summary.language
                )
            )
        }

        // 3. Pending Headword Inbox
        if (inbox.isNotEmpty()) {
            val topLang = inbox.groupingBy { it.language.ifBlank { "English" } }
                .eachCount()
                .maxByOrNull { it.value }?.key
            suggestions.add(
                StudyDueSuggestion(
                    id = "inbox-all",
                    category = DueSuggestionCategory.HEADWORD_INBOX,
                    title = "Headword Inbox Queue",
                    subtitle = "${inbox.size} queued word(s) awaiting enrichment",
                    count = inbox.size,
                    language = topLang
                )
            )
        }

        // 4. Paused / In-Progress Mock Tests
        papers.filter { it.id in libIndex.inProgressPaperIds }.forEach { paper ->
            suggestions.add(
                StudyDueSuggestion(
                    id = "paper-${paper.id}",
                    category = DueSuggestionCategory.PAUSED_TEST,
                    title = paper.title.ifBlank { "Saved Test" },
                    subtitle = "${paper.subject.ifBlank { "General" }} • Resume unfinished attempt",
                    count = 1,
                    paperId = paper.id
                )
            )
        }

        suggestions.toList()
    }.conflate().catch { emit(emptyList()) }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun startAlertMonitor() {
        focusPomodoroController.restoreDndIfOrphaned()
        initTodayStudyAnalytics()
        scope.launch {
            checkAndRescheduleCountdownAlerts(rescheduleAlarms = true)
            while (true) {
                delay(15_000L)
                if (_examCountdowns.value.any { it.alertEnabled }) {
                    checkAndRescheduleCountdownAlerts(rescheduleAlarms = false)
                }
            }
        }
    }

    fun onAppResumed() {
        initTodayStudyAnalytics()
        _countdownNowMillis.value = TrustedTimeManager.getTrustedTimeMillis()
        focusPomodoroController.restoreDndIfOrphaned()
        focusPomodoroController.refreshDndAccessStatus()
        checkAndRescheduleCountdownAlerts(rescheduleAlarms = true)
    }

    fun onNetworkTimeSynced() {
        _countdownNowMillis.value = TrustedTimeManager.getTrustedTimeMillis()
    }

    fun onCleared() {
        focusPomodoroController.stopAndReset()
    }

    fun reloadPreferencesAfterRestore() {
        _examCountdowns.value = appPreferences.getExamCountdowns()
        _defaultCountdownAlertMinutes.value = appPreferences.getDefaultCountdownAlertLeadMinutes()
        _studyTodos.value = appPreferences.getStudyTodos()
        focusPomodoroController.reloadPreferencesAfterRestore()
        _countdownNowMillis.value = TrustedTimeManager.getTrustedTimeMillis()
        checkAndRescheduleCountdownAlerts(rescheduleAlarms = true)
        _dailyGoalMinutes.value = appPreferences.getDailyGoalMinutes()
        _brainLabStats.value = appPreferences.getBrainLabStats()
        _brainLabSettings.value = appPreferences.getBrainLabSettings()
        _logicGamesSavedStore.value = appPreferences.getLogicGamesSavedStore()
    }

    fun updateLogicGamesSavedStore(transform: (LogicGamesSavedStore) -> LogicGamesSavedStore) {
        val updated = transform(_logicGamesSavedStore.value)
        _logicGamesSavedStore.value = updated
        appPreferences.saveLogicGamesSavedStore(updated)
    }

    fun updateBrainLabSettings(transform: (BrainLabSettings) -> BrainLabSettings) {
        val updated = transform(_brainLabSettings.value)
        _brainLabSettings.value = updated
        appPreferences.saveBrainLabSettings(updated)
    }

    fun updateBrainLabStats(transform: (BrainLabStats) -> BrainLabStats) {
        val now = TrustedTimeManager.getTrustedTimeMillis()
        val updated = transform(_brainLabStats.value).copy(lastUpdatedAtMillis = now)
        _brainLabStats.value = updated
        appPreferences.saveBrainLabStats(updated)
    }

    fun recordBrainLabActiveSeconds(activity: BrainLabActivity, seconds: Long) {
        if (seconds <= 0L) return
        val settings = _brainLabSettings.value
        val countsAsCognitive = activity.countsAsCognitiveStudy
        updateBrainLabStats { cur ->
            if (countsAsCognitive) {
                cur.copy(totalCognitiveSeconds = cur.totalCognitiveSeconds + seconds)
            } else {
                cur.copy(totalCalmSeconds = cur.totalCalmSeconds + seconds)
            }
        }
        if (countsAsCognitive || settings.countCalmInDailyStudyTime) {
            recordStudySeconds(seconds)
        }
    }

    fun setDefaultCountdownAlertMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(
            ExamCountdownTarget.MIN_ALERT_LEAD_MINUTES,
            ExamCountdownTarget.MAX_ALERT_LEAD_MINUTES
        )
        appPreferences.setDefaultCountdownAlertLeadMinutes(clamped)
        _defaultCountdownAlertMinutes.value = clamped
        onStatusMessage("Default early alert set to ${ExamCountdownTarget.formatLeadDuration(clamped)} before target")
    }

    fun dismissInAppCountdownAlert() {
        _activeInAppCountdownAlert.value = null
    }

    fun snoozeInAppCountdownAlert(alert: InAppCountdownAlert, snoozeMinutes: Int = 10) {
        _activeInAppCountdownAlert.value = null
        CountdownAlertScheduler.scheduleSnoozeAlert(
            context = application,
            countdownId = alert.countdownId,
            title = alert.title,
            customMessage = alert.customMessage,
            targetUtcMillis = alert.targetUtcMillis,
            vibrate = alert.vibrate,
            sound = alert.sound,
            snoozeMinutes = snoozeMinutes
        )
        onStatusMessage("Snoozed '${alert.title}' for ${snoozeMinutes}m")
    }

    fun testCountdownAlert(
        title: String,
        message: String,
        leadMinutes: Int,
        vibrate: Boolean,
        sound: Boolean
    ): String {
        val feedback = CountdownAlertScheduler.testAlertNow(
            context = application,
            title = title,
            customMessage = message,
            leadMinutes = leadMinutes,
            vibrate = vibrate,
            sound = sound
        )
        onStatusMessage(feedback)
        return feedback
    }

    fun checkAndRescheduleCountdownAlerts(rescheduleAlarms: Boolean) {
        val list = _examCountdowns.value
        val now = TrustedTimeManager.getTrustedTimeMillis()
        _countdownNowMillis.value = now
        if (rescheduleAlarms && list.isNotEmpty()) {
            CountdownAlertScheduler.rescheduleAll(application, list, now)
        }
        if (list.any { it.alertEnabled } && _activeInAppCountdownAlert.value == null) {
            val due = CountdownAlertScheduler.checkDueForegroundAlerts(application, appPreferences, list, now)
            if (due != null) {
                _activeInAppCountdownAlert.value = due
            }
        }
    }

    fun addOrUpdateExamCountdown(
        id: String? = null,
        title: String,
        targetDateStr: String,
        subject: String = "",
        colorHex: String = "#0D9488",
        isPinned: Boolean = true,
        targetTimeStr: String = "",
        timezoneMode: String = "LOCAL",
        alertEnabled: Boolean = true,
        alertLeadMinutes: Int = _defaultCountdownAlertMinutes.value,
        alertMessage: String = "",
        vibrateOnAlert: Boolean = true,
        alertSoundEnabled: Boolean = true,
        alertAtZero: Boolean = true
    ): Boolean {
        val cleanTitle = title.trim()
        val cleanDate = targetDateStr.trim()
        val cleanTime = targetTimeStr.trim()
        val normalizedTzMode = if (timezoneMode.equals("GMT", ignoreCase = true)) "GMT" else "LOCAL"
        if (cleanTitle.isBlank() || StudyDateUtils.parseDateToStartOfDayMillis(cleanDate) == null) {
            onStatusMessage("Enter a title and valid YYYY-MM-DD date")
            return false
        }
        if (cleanTime.isNotBlank() && !StudyDateUtils.isValidTimeHm(cleanTime)) {
            onStatusMessage("Enter a valid 24-hour time (HH:mm)")
            return false
        }
        val resolvedUtcMillis = if (cleanTime.isNotBlank()) {
            StudyDateUtils.parseDateTimeMillis(
                dateStr = cleanDate,
                timeStr = cleanTime,
                useGmt = normalizedTzMode == "GMT"
            )
        } else {
            null
        }
        val clampedLead = alertLeadMinutes.coerceIn(
            ExamCountdownTarget.MIN_ALERT_LEAD_MINUTES,
            ExamCountdownTarget.MAX_ALERT_LEAD_MINUTES
        )
        val cleanAlertMsg = alertMessage.trim()
        val now = TrustedTimeManager.getTrustedTimeMillis()
        val list = _examCountdowns.value.toMutableList()
        val existingIdx = if (!id.isNullOrBlank()) list.indexOfFirst { it.id == id } else -1
        val savedTarget = if (existingIdx >= 0) {
            list[existingIdx].copy(
                title = cleanTitle,
                targetDateStr = cleanDate,
                subject = subject.trim(),
                colorHex = colorHex,
                isPinned = isPinned,
                updatedAt = now,
                targetTimeStr = cleanTime,
                timezoneMode = normalizedTzMode,
                targetUtcMillis = resolvedUtcMillis,
                alertEnabled = alertEnabled,
                alertLeadMinutes = clampedLead,
                alertMessage = cleanAlertMsg,
                vibrateOnAlert = vibrateOnAlert,
                alertSoundEnabled = alertSoundEnabled,
                alertAtZero = alertAtZero
            ).also { list[existingIdx] = it }
        } else {
            ExamCountdownTarget(
                title = cleanTitle,
                targetDateStr = cleanDate,
                subject = subject.trim(),
                colorHex = colorHex,
                isPinned = isPinned,
                createdAt = now,
                updatedAt = now,
                targetTimeStr = cleanTime,
                timezoneMode = normalizedTzMode,
                targetUtcMillis = resolvedUtcMillis,
                alertEnabled = alertEnabled,
                alertLeadMinutes = clampedLead,
                alertMessage = cleanAlertMsg,
                vibrateOnAlert = vibrateOnAlert,
                alertSoundEnabled = alertSoundEnabled,
                alertAtZero = alertAtZero
            ).also { list.add(it) }
        }
        _examCountdowns.value = list
        appPreferences.saveExamCountdowns(list)
        appPreferences.clearFiredCountdownAlertsForId(savedTarget.id)
        val scheduleResult = CountdownAlertScheduler.scheduleForCountdown(application, savedTarget, now)
        _countdownNowMillis.value = TrustedTimeManager.getTrustedTimeMillis()
        onStatusMessage(
            when {
                !savedTarget.alertEnabled -> "Saved exam countdown: $cleanTitle"
                scheduleResult.outcome == CountdownScheduleOutcome.BLOCKED_BY_PERMISSION ->
                    "Saved '$cleanTitle' — allow Notifications in Settings so alerts can fire"
                scheduleResult.outcome == CountdownScheduleOutcome.INEXACT_FALLBACK ->
                    "Saved '$cleanTitle' (inexact timing — allow Exact Alarms to avoid Doze delays)"
                else ->
                    "Saved countdown: $cleanTitle (exact alert ${savedTarget.formattedLeadSummary()} before)"
            }
        )
        return true
    }

    fun deleteExamCountdown(id: String) {
        CountdownAlertScheduler.cancelForCountdown(application, id)
        appPreferences.clearFiredCountdownAlertsForId(id)
        if (_activeInAppCountdownAlert.value?.countdownId == id) {
            _activeInAppCountdownAlert.value = null
        }
        val updated = _examCountdowns.value.filterNot { it.id == id }
        _examCountdowns.value = updated
        appPreferences.saveExamCountdowns(updated)
    }

    fun togglePinExamCountdown(id: String) {
        val now = TrustedTimeManager.getTrustedTimeMillis()
        val updated = _examCountdowns.value.map {
            if (it.id == id) it.copy(isPinned = !it.isPinned, updatedAt = now) else it
        }
        _examCountdowns.value = updated
        appPreferences.saveExamCountdowns(updated)
    }

    fun addStudyTodo(
        title: String,
        priority: TodoPriority = TodoPriority.MEDIUM,
        dueDateStr: String = "",
        targetPomodoros: Int = 1,
        linkedType: TodoLinkType = TodoLinkType.NONE,
        linkedPaperId: Long? = null,
        linkedNoteId: Long? = null,
        linkedDeckLanguage: String = "",
        linkedLabel: String = ""
    ): Boolean {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return false
        val newItem = StudyTodoItem(
            title = cleanTitle,
            priority = priority,
            dueDateStr = dueDateStr.trim(),
            targetPomodoros = targetPomodoros.coerceIn(1, 12),
            linkedType = linkedType,
            linkedPaperId = linkedPaperId,
            linkedNoteId = linkedNoteId,
            linkedDeckLanguage = linkedDeckLanguage.trim(),
            linkedLabel = linkedLabel.trim(),
            createdAt = TrustedTimeManager.getTrustedTimeMillis()
        )
        val updated = listOf(newItem) + _studyTodos.value
        _studyTodos.value = updated
        appPreferences.saveStudyTodos(updated)
        return true
    }

    fun toggleTodoCompleted(id: String) {
        val now = TrustedTimeManager.getTrustedTimeMillis()
        val updated = _studyTodos.value.map { item ->
            if (item.id == id) {
                val nextDone = !item.isCompleted
                item.copy(
                    isCompleted = nextDone,
                    completedAt = if (nextDone) now else null,
                    updatedAt = now
                )
            } else item
        }
        _studyTodos.value = updated
        appPreferences.saveStudyTodos(updated)
    }

    fun deleteTodoItem(id: String) {
        val updated = _studyTodos.value.filterNot { it.id == id }
        _studyTodos.value = updated
        appPreferences.saveStudyTodos(updated)
    }

    fun incrementTodoPomodoro(id: String) {
        val now = TrustedTimeManager.getTrustedTimeMillis()
        val updated = _studyTodos.value.map { item ->
            if (item.id == id) {
                item.copy(
                    completedPomodoros = item.completedPomodoros + 1,
                    updatedAt = now
                )
            } else item
        }
        _studyTodos.value = updated
        appPreferences.saveStudyTodos(updated)
    }

    fun startFocusForTodo(item: StudyTodoItem) {
        focusPomodoroController.startFocus(
            todoId = item.id,
            todoTitle = item.title
        )
    }

    fun getTodayDateString(): String {
        val trustedTime = TrustedTimeManager.getTrustedTimeMillis()
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(trustedTime))
    }

    fun initTodayStudyAnalytics() {
        scope.launch(Dispatchers.IO) {
            try {
                val todayStr = getTodayDateString()
                val existing = paperDao.getDailyAnalytics(todayStr)
                val currentGoalMins = appPreferences.getDailyGoalMinutes()
                if (existing != null) {
                    withContext(Dispatchers.Main) {
                        _todayStudyAnalytics.value = existing
                        _todayTestSeconds.value = existing.totalTestTimeSeconds
                    }
                } else {
                    val newEntity = DailyStudyAnalyticsEntity(
                        dateString = todayStr,
                        totalTestTimeSeconds = 0L,
                        dailyGoalSeconds = currentGoalMins * 60L
                    )
                    paperDao.upsertDailyAnalytics(newEntity)
                    withContext(Dispatchers.Main) {
                        _todayStudyAnalytics.value = newEntity
                        _todayTestSeconds.value = 0L
                    }
                }
            } catch (_: Exception) {
                // Ignore transient startup DB errors
            }
        }
    }

    fun addTestSecondsTick(wholeSecs: Long) {
        if (wholeSecs > 0L) {
            _todayTestSeconds.value += wholeSecs
        }
    }

    fun saveTodayDailyAnalytics() {
        val todayStr = getTodayDateString()
        val currentSecs = _todayTestSeconds.value
        val goalMins = _dailyGoalMinutes.value
        scope.launch(Dispatchers.IO) {
            val trustedNow = TrustedTimeManager.getTrustedTimeMillis()
            val existing = paperDao.getDailyAnalytics(todayStr)
            val updated = if (existing != null) {
                existing.copy(
                    totalTestTimeSeconds = currentSecs,
                    dailyGoalSeconds = goalMins * 60L,
                    lastUpdatedTimestamp = trustedNow
                )
            } else {
                DailyStudyAnalyticsEntity(
                    dateString = todayStr,
                    totalTestTimeSeconds = currentSecs,
                    dailyGoalSeconds = goalMins * 60L,
                    lastUpdatedTimestamp = trustedNow
                )
            }
            paperDao.upsertDailyAnalytics(updated)
            withContext(Dispatchers.Main) {
                _todayStudyAnalytics.value = updated
            }
        }
    }

    fun recordStudySeconds(additionalSeconds: Long) {
        if (additionalSeconds <= 0L) return
        _todayTestSeconds.value += additionalSeconds
        saveTodayDailyAnalytics()
    }

    fun recordTestCompletionInDailyAnalytics(
        questionsAttempted: Int,
        correctCount: Int
    ) {
        val todayStr = getTodayDateString()
        val currentSecs = _todayTestSeconds.value
        val goalMins = _dailyGoalMinutes.value
        scope.launch(Dispatchers.IO) {
            val trustedNow = TrustedTimeManager.getTrustedTimeMillis()
            val existing = paperDao.getDailyAnalytics(todayStr)
            val updated = if (existing != null) {
                existing.copy(
                    totalTestTimeSeconds = currentSecs,
                    testsCompletedCount = existing.testsCompletedCount + 1,
                    questionsAttemptedCount = existing.questionsAttemptedCount + questionsAttempted,
                    correctAnswersCount = existing.correctAnswersCount + correctCount,
                    dailyGoalSeconds = goalMins * 60L,
                    lastUpdatedTimestamp = trustedNow
                )
            } else {
                DailyStudyAnalyticsEntity(
                    dateString = todayStr,
                    totalTestTimeSeconds = currentSecs,
                    testsCompletedCount = 1,
                    testsStartedCount = 1,
                    questionsAttemptedCount = questionsAttempted,
                    correctAnswersCount = correctCount,
                    dailyGoalSeconds = goalMins * 60L,
                    lastUpdatedTimestamp = trustedNow
                )
            }
            paperDao.upsertDailyAnalytics(updated)
            withContext(Dispatchers.Main) {
                _todayStudyAnalytics.value = updated
            }
        }
    }

    fun recordTestStartInDailyAnalytics() {
        val todayStr = getTodayDateString()
        val currentSecs = _todayTestSeconds.value
        val goalMins = _dailyGoalMinutes.value
        scope.launch(Dispatchers.IO) {
            val trustedNow = TrustedTimeManager.getTrustedTimeMillis()
            val existing = paperDao.getDailyAnalytics(todayStr)
            val updated = if (existing != null) {
                existing.copy(
                    totalTestTimeSeconds = currentSecs,
                    testsStartedCount = existing.testsStartedCount + 1,
                    dailyGoalSeconds = goalMins * 60L,
                    lastUpdatedTimestamp = trustedNow
                )
            } else {
                DailyStudyAnalyticsEntity(
                    dateString = todayStr,
                    totalTestTimeSeconds = currentSecs,
                    testsStartedCount = 1,
                    dailyGoalSeconds = goalMins * 60L,
                    lastUpdatedTimestamp = trustedNow
                )
            }
            paperDao.upsertDailyAnalytics(updated)
            withContext(Dispatchers.Main) {
                _todayStudyAnalytics.value = updated
            }
        }
    }

    fun setDailyGoalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(5, 360)
        _dailyGoalMinutes.value = clamped
        appPreferences.setDailyGoalMinutes(clamped)
        saveTodayDailyAnalytics()
    }
}
