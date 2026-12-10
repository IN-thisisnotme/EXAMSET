package com.example.ui.coordinators

import com.example.data.AttemptEntity
import com.example.data.ExamSetPreferences
import com.example.data.PaperDao
import com.example.data.PaperEntity
import com.example.data.SampleData
import com.example.data.inferDefaultPaperCategory
import com.example.ui.components.computeNextSetForSubject
import com.example.ui.components.isSetNumberMatch
import com.example.ui.components.paperBelongsToDestination
import com.example.model.AutoSaveStatus
import com.example.model.ExamConfig
import com.example.model.FolderItem
import com.example.model.McqQuestion
import com.example.model.MsqScoringPolicy
import com.example.model.PaperCategory
import com.example.model.PaperMetadata
import com.example.model.ParseResult
import com.example.model.QuestionOptions
import com.example.model.QuestionPaper
import com.example.util.AnswerKeyMatcher
import com.example.util.ExamNumberGenerator
import com.example.util.McqParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal class PaperEditorCoordinator(
    private val scope: CoroutineScope,
    private val paperDao: PaperDao,
    private val appPreferences: ExamSetPreferences,
    private val savedPapersFlow: StateFlow<List<PaperEntity>>,
    private val foldersProvider: () -> List<FolderItem>,
    private val findFolderByPath: (String) -> FolderItem?,
    private val resolveOrCreateFolderPath: (String) -> FolderItem?,
    private val getFullFolderPath: (String?) -> String,
    private val syncLinkedKnowledgeSetTitles: (Long, String, String) -> Unit,
    private val examConfigProvider: () -> ExamConfig,
    private val applyMetadataToExamConfig: (QuestionPaper) -> Unit,
    private val recalculateAttemptsForPaper: suspend (Long, QuestionPaper) -> Unit,
    private val resetSessionOnParseAndSet: (QuestionPaper) -> Unit,
    private val applyPreLoadDuration: (Int) -> Unit,
    private val applyLoadedPaperSession: (QuestionPaper, String, String, String, AttemptEntity?) -> Unit,
    private val loadAttemptHistory: (Long) -> Unit,
    private val clearSessionOnPaperClear: () -> Unit,
    private val migrateVocabularyOnStartup: suspend () -> Unit,
    private val onRestoreSelectedTab: (Int) -> Unit,
    private val onSelectMasterViewTab: () -> Unit,
    private val onNavigateAfterClosePaper: () -> Unit,
    private val onStatusMessage: (String) -> Unit
) {
    private val _rawInputText = MutableStateFlow("")
    val rawInputText: StateFlow<String> = _rawInputText.asStateFlow()

    private val _currentPaper = MutableStateFlow<QuestionPaper?>(null)
    val currentPaper: StateFlow<QuestionPaper?> = _currentPaper.asStateFlow()

    private val _currentPaperEntityId = MutableStateFlow<Long?>(null)
    val currentPaperEntityId: StateFlow<Long?> = _currentPaperEntityId.asStateFlow()

    private val _parseResult = MutableStateFlow<ParseResult?>(null)
    val parseResult: StateFlow<ParseResult?> = _parseResult.asStateFlow()

    private val _isLoadingPaper = MutableStateFlow(false)
    val isLoadingPaper: StateFlow<Boolean> = _isLoadingPaper.asStateFlow()

    private val _autoSaveStatus = MutableStateFlow(AutoSaveStatus.IDLE)
    val autoSaveStatus: StateFlow<AutoSaveStatus> = _autoSaveStatus.asStateFlow()

    private val _lastSavedTime = MutableStateFlow("")
    val lastSavedTime: StateFlow<String> = _lastSavedTime.asStateFlow()

    private val _lastOpenedPaper = MutableStateFlow<PaperEntity?>(null)
    val lastOpenedPaper: StateFlow<PaperEntity?> = _lastOpenedPaper.asStateFlow()

    private var inputDebounceJob: Job? = null
    private var paperDebounceJob: Job? = null
    private var loadPaperJob: Job? = null

    private val parsedPaperCache = object : LinkedHashMap<String, ParseResult>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ParseResult>?): Boolean {
            return size > 16
        }
    }

    fun updateCurrentPaper(updated: QuestionPaper) {
        _currentPaper.value = updated
    }

    fun activateImportedPaper(activePaper: QuestionPaper, insertedId: Long) {
        _currentPaper.value = activePaper
        _currentPaperEntityId.value = insertedId
        appPreferences.setLastActivePaperId(insertedId)
    }

    fun openMcqDraftText(draft: String) {
        _rawInputText.value = draft
        _parseResult.value = McqParser.parseWithResult(draft)
        appPreferences.setDraftRawText(draft)
    }

    private fun parsePaperWithCache(entity: PaperEntity): ParseResult {
        val key = "${entity.id}|${entity.updatedAt}|${entity.rawText.length}|${entity.rawText.hashCode()}"
        synchronized(parsedPaperCache) {
            parsedPaperCache[key]?.let { return it }
        }
        val parsed = McqParser.parseWithResult(entity.rawText)
        synchronized(parsedPaperCache) {
            parsedPaperCache[key] = parsed
        }
        return parsed
    }

    suspend fun getParsedQuestionPaper(entity: PaperEntity): QuestionPaper = withContext(Dispatchers.Default) {
        val freshEntity = if (entity.id > 0L) paperDao.getPaperById(entity.id) ?: entity else entity
        val result = parsePaperWithCache(freshEntity)
        val savedDuration = if (freshEntity.durationMinutes > 0) freshEntity.durationMinutes else 60
        val savedPositive = if (freshEntity.positiveMarks > 0.0) freshEntity.positiveMarks else 4.0
        val savedNegative = if (freshEntity.negativeMarks >= 0.0) freshEntity.negativeMarks else 1.0
        val savedUnattended = if (freshEntity.unattendedMarks >= 0.0) freshEntity.unattendedMarks else 0.0
        result.paper.copy(
            id = freshEntity.id,
            metadata = PaperMetadata(
                id = "paper-${freshEntity.id}",
                title = freshEntity.title,
                subject = freshEntity.subject,
                topic = freshEntity.topic,
                setNumber = freshEntity.setNumber.ifBlank { "Set 1" },
                exam = freshEntity.exam,
                folderId = freshEntity.folderId,
                manualCategory = freshEntity.manualCategory,
                rollNumber = freshEntity.rollNumber,
                bookletNumber = freshEntity.bookletNumber,
                durationMinutes = savedDuration,
                positiveMarks = savedPositive,
                negativeMarks = savedNegative,
                unattendedMarks = savedUnattended,
                markingScheme = freshEntity.markingScheme.ifBlank { "CUSTOM" },
                msqScoringPolicy = appPreferences.getPaperMsqPolicy(freshEntity.id),
                createdAt = freshEntity.createdAt
            )
        )
    }

    fun parsePaperForVoicePractice(entity: PaperEntity): QuestionPaper {
        val result = parsePaperWithCache(entity)
        val savedDuration = if (entity.durationMinutes > 0) entity.durationMinutes else 60
        val savedPositive = if (entity.positiveMarks > 0.0) entity.positiveMarks else 4.0
        val savedNegative = if (entity.negativeMarks >= 0.0) entity.negativeMarks else 1.0
        val savedUnattended = if (entity.unattendedMarks >= 0.0) entity.unattendedMarks else 0.0
        return result.paper.copy(
            id = entity.id,
            metadata = PaperMetadata(
                id = "paper-${entity.id}",
                title = entity.title,
                subject = entity.subject,
                topic = entity.topic,
                setNumber = entity.setNumber.ifBlank { "Set 1" },
                exam = entity.exam,
                folderId = entity.folderId,
                manualCategory = entity.manualCategory,
                rollNumber = entity.rollNumber,
                bookletNumber = entity.bookletNumber,
                durationMinutes = savedDuration,
                positiveMarks = savedPositive,
                negativeMarks = savedNegative,
                unattendedMarks = savedUnattended,
                markingScheme = entity.markingScheme.ifBlank { "CUSTOM" },
                msqScoringPolicy = appPreferences.getPaperMsqPolicy(entity.id),
                createdAt = entity.createdAt
            )
        )
    }

    fun buildQuestionPaperForExport(entity: PaperEntity): QuestionPaper {
        val parsed = McqParser.parse(entity.rawText)
        return parsed.copy(
            id = entity.id,
            metadata = PaperMetadata(
                id = "paper-${entity.id}",
                title = entity.title,
                subject = entity.subject,
                topic = entity.topic,
                setNumber = entity.setNumber.ifBlank { "Set 1" },
                exam = entity.exam,
                folderId = entity.folderId,
                manualCategory = entity.manualCategory,
                rollNumber = if (entity.rollNumber.isNotBlank()) entity.rollNumber else ExamNumberGenerator.generateRollNumber(),
                bookletNumber = if (entity.bookletNumber.isNotBlank()) entity.bookletNumber else ExamNumberGenerator.generateBookletNumber(),
                durationMinutes = if (entity.durationMinutes > 0) entity.durationMinutes else 60,
                positiveMarks = if (entity.positiveMarks > 0.0) entity.positiveMarks else 4.0,
                negativeMarks = if (entity.negativeMarks >= 0.0) entity.negativeMarks else 1.0,
                unattendedMarks = if (entity.unattendedMarks >= 0.0) entity.unattendedMarks else 0.0,
                markingScheme = entity.markingScheme.ifBlank { "CUSTOM" },
                msqScoringPolicy = appPreferences.getPaperMsqPolicy(entity.id),
                createdAt = entity.createdAt
            )
        )
    }

    fun backfillLegacyPaperNumbers() {
        scope.launch(Dispatchers.IO) {
            try {
                val missing = paperDao.getPapersMissingNumbers()
                if (missing.isEmpty()) return@launch
                val toUpdate = missing.map { paper ->
                    val updatedRoll = if (paper.rollNumber.isBlank()) ExamNumberGenerator.generateRollNumber() else paper.rollNumber
                    val updatedBooklet = if (paper.bookletNumber.isBlank()) ExamNumberGenerator.generateBookletNumber() else paper.bookletNumber
                    paper.copy(
                        rollNumber = updatedRoll,
                        bookletNumber = updatedBooklet
                    )
                }
                paperDao.updatePapersBatch(toUpdate)
            } catch (_: Exception) {
                // Ignore transient errors during first launch
            }
        }
    }

    fun restoreAutosavedState() {
        scope.launch(Dispatchers.IO) {
            if (!appPreferences.hasCleanedLegacySamples()) {
                try {
                    val allPapers = paperDao.getAllPapersOnce()
                    for (p in allPapers) {
                        val isBoringSample = p.rawText == SampleData.SAMPLE_STARTER_PROMPT ||
                            p.rawText == SampleData.SAMPLE_SCIENCE_PAPER ||
                            p.title == "National Science & Technology Olympiad" ||
                            p.rawText.contains("Which chemical compound is commonly known as dry ice") ||
                            (p.title == "UPSC / SSC CGL Combined General Studies" && p.subject == "General Science")
                        if (isBoringSample) {
                            paperDao.deletePaperWithAttempts(p)
                            if (appPreferences.getLastActivePaperId() == p.id) {
                                appPreferences.setLastActivePaperId(-1L)
                            }
                        }
                    }
                    appPreferences.setLegacySamplesCleaned(true)
                } catch (_: Exception) {
                    // Ignore
                }
            }

            migrateVocabularyOnStartup()

            try {
                val lastPaperId = appPreferences.getLastActivePaperId()
                if (lastPaperId > 0) {
                    val entity = paperDao.getPaperById(lastPaperId)
                    if (entity != null) {
                        _lastOpenedPaper.value = entity
                    }
                } else {
                    _lastOpenedPaper.value = paperDao.getLatestPaper()
                }
            } catch (_: Exception) {
                // Ignore transient database errors during startup recovery
            }

            launch {
                savedPapersFlow
                    .catch { emit(emptyList()) }
                    .collect { papers ->
                        if (papers.isNotEmpty()) {
                            val activeId = _currentPaperEntityId.value ?: appPreferences.getLastActivePaperId()
                            val matched = if (activeId > 0) papers.find { it.id == activeId } else null
                            val freshest = matched ?: papers.maxByOrNull { it.updatedAt }
                            _lastOpenedPaper.value = freshest
                        } else {
                            _lastOpenedPaper.value = null
                        }
                    }
            }

            val savedTab = runCatching { appPreferences.getActiveTabIndex() }.getOrDefault(0)
            withContext(Dispatchers.Main) {
                onRestoreSelectedTab(if (savedTab in 0..7) savedTab else 0)
            }
        }
    }

    private fun updateTimestamp() {
        val format = SimpleDateFormat("HH:mm", Locale.getDefault())
        _lastSavedTime.value = format.format(Date())
    }

    fun onRawInputChanged(text: String) {
        val paperIdAtSchedule = _currentPaperEntityId.value
        _rawInputText.value = text
        _autoSaveStatus.value = AutoSaveStatus.SAVING

        inputDebounceJob?.cancel()
        inputDebounceJob = scope.launch(Dispatchers.Default) {
            delay(500)
            if (_currentPaperEntityId.value != paperIdAtSchedule) {
                return@launch
            }
            appPreferences.setDraftRawText(text)

            val result = McqParser.parseWithResult(text)
            withContext(Dispatchers.Main) {
                _parseResult.value = result
            }

            if (result.paper.questions.isNotEmpty()) {
                val cleanText = text.trim()
                val existing = paperDao.findPaperByRawText(cleanText)
                val paperId: Long = if (existing != null) {
                    val updated = existing.copy(
                        title = result.paper.metadata.title,
                        subject = result.paper.metadata.subject,
                        topic = result.paper.metadata.topic,
                        setNumber = result.paper.metadata.setNumber,
                        questionCount = result.paper.questions.size,
                        answerKeyCount = result.paper.quickAnswersCount,
                        explanationCount = result.paper.explanationsCount,
                        updatedAt = System.currentTimeMillis()
                    )
                    paperDao.updatePaper(updated)
                    existing.id
                } else {
                    val newEntity = PaperEntity(
                        title = result.paper.metadata.title,
                        subject = result.paper.metadata.subject,
                        topic = result.paper.metadata.topic,
                        setNumber = result.paper.metadata.setNumber,
                        exam = result.paper.metadata.exam,
                        questionCount = result.paper.questions.size,
                        answerKeyCount = result.paper.quickAnswersCount,
                        explanationCount = result.paper.explanationsCount,
                        rawText = cleanText,
                        folderId = result.paper.metadata.folderId,
                        rollNumber = result.paper.metadata.rollNumber,
                        bookletNumber = result.paper.metadata.bookletNumber
                    )
                    paperDao.insertPaper(newEntity)
                }

                if (_currentPaperEntityId.value != paperIdAtSchedule) {
                    return@launch
                }

                appPreferences.setLastActivePaperId(paperId)

                withContext(Dispatchers.Main) {
                    if (_currentPaperEntityId.value == paperIdAtSchedule) {
                        _currentPaperEntityId.value = paperId
                        _currentPaper.value = result.paper.copy(id = paperId)
                        _autoSaveStatus.value = AutoSaveStatus.SAVED
                        updateTimestamp()
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    if (_currentPaperEntityId.value == paperIdAtSchedule) {
                        _autoSaveStatus.value = AutoSaveStatus.SAVED
                        updateTimestamp()
                    }
                }
            }
        }
    }

    fun schedulePaperAutoSave(updatedPaper: QuestionPaper) {
        val paperIdAtSchedule = _currentPaperEntityId.value
        _currentPaper.value = updatedPaper
        _autoSaveStatus.value = AutoSaveStatus.SAVING

        paperDebounceJob?.cancel()
        paperDebounceJob = scope.launch(Dispatchers.IO) {
            delay(500)

            if (_currentPaperEntityId.value != paperIdAtSchedule) {
                return@launch
            }

            val raw = McqParser.reconstructToRaw(updatedPaper)
            appPreferences.setDraftRawText(raw)

            val targetId: Long = if (paperIdAtSchedule != null && paperIdAtSchedule > 0) {
                val existing = paperDao.getPaperById(paperIdAtSchedule)
                if (existing != null) {
                    val updated = existing.copy(
                        title = updatedPaper.metadata.title,
                        subject = updatedPaper.metadata.subject,
                        topic = updatedPaper.metadata.topic,
                        setNumber = updatedPaper.metadata.setNumber,
                        questionCount = updatedPaper.questions.size,
                        answerKeyCount = updatedPaper.questions.count { it.correctAnswer != null },
                        explanationCount = updatedPaper.questions.count { !it.explanation.isNullOrBlank() },
                        rawText = raw,
                        folderId = updatedPaper.metadata.folderId ?: existing.folderId,
                        manualCategory = updatedPaper.metadata.manualCategory.ifBlank { existing.manualCategory },
                        durationMinutes = updatedPaper.metadata.durationMinutes,
                        positiveMarks = updatedPaper.metadata.positiveMarks,
                        negativeMarks = updatedPaper.metadata.negativeMarks,
                        unattendedMarks = updatedPaper.metadata.unattendedMarks,
                        markingScheme = updatedPaper.metadata.markingScheme.ifBlank { existing.markingScheme },
                        updatedAt = System.currentTimeMillis()
                    )
                    paperDao.updatePaper(updated)
                    existing.id
                } else {
                    val newEntity = PaperEntity(
                        title = updatedPaper.metadata.title,
                        subject = updatedPaper.metadata.subject,
                        topic = updatedPaper.metadata.topic,
                        setNumber = updatedPaper.metadata.setNumber,
                        exam = updatedPaper.metadata.exam,
                        questionCount = updatedPaper.questions.size,
                        answerKeyCount = updatedPaper.questions.count { it.correctAnswer != null },
                        explanationCount = updatedPaper.questions.count { !it.explanation.isNullOrBlank() },
                        rawText = raw,
                        folderId = updatedPaper.metadata.folderId,
                        manualCategory = updatedPaper.metadata.manualCategory,
                        rollNumber = updatedPaper.metadata.rollNumber,
                        bookletNumber = updatedPaper.metadata.bookletNumber,
                        durationMinutes = updatedPaper.metadata.durationMinutes,
                        positiveMarks = updatedPaper.metadata.positiveMarks,
                        negativeMarks = updatedPaper.metadata.negativeMarks,
                        unattendedMarks = updatedPaper.metadata.unattendedMarks,
                        markingScheme = updatedPaper.metadata.markingScheme.ifBlank { "CUSTOM" }
                    )
                    paperDao.insertPaper(newEntity)
                }
            } else {
                val cleanText = raw.trim()
                val existingByRaw = paperDao.findPaperByRawText(cleanText)
                val existingByMeta = paperDao.findPaperByMetadata(
                    updatedPaper.metadata.title,
                    updatedPaper.metadata.subject,
                    updatedPaper.metadata.setNumber
                )
                val match = existingByRaw ?: existingByMeta
                if (match != null) {
                    val updated = match.copy(
                        title = updatedPaper.metadata.title,
                        subject = updatedPaper.metadata.subject,
                        topic = updatedPaper.metadata.topic,
                        setNumber = updatedPaper.metadata.setNumber,
                        questionCount = updatedPaper.questions.size,
                        answerKeyCount = updatedPaper.questions.count { it.correctAnswer != null },
                        explanationCount = updatedPaper.questions.count { !it.explanation.isNullOrBlank() },
                        rawText = raw,
                        folderId = updatedPaper.metadata.folderId ?: match.folderId,
                        manualCategory = updatedPaper.metadata.manualCategory.ifBlank { match.manualCategory },
                        rollNumber = if (match.rollNumber.isNotBlank()) match.rollNumber else updatedPaper.metadata.rollNumber,
                        bookletNumber = if (match.bookletNumber.isNotBlank()) match.bookletNumber else updatedPaper.metadata.bookletNumber,
                        durationMinutes = updatedPaper.metadata.durationMinutes,
                        positiveMarks = updatedPaper.metadata.positiveMarks,
                        negativeMarks = updatedPaper.metadata.negativeMarks,
                        unattendedMarks = updatedPaper.metadata.unattendedMarks,
                        updatedAt = System.currentTimeMillis()
                    )
                    paperDao.updatePaper(updated)
                    match.id
                } else {
                    val newEntity = PaperEntity(
                        title = updatedPaper.metadata.title,
                        subject = updatedPaper.metadata.subject,
                        topic = updatedPaper.metadata.topic,
                        setNumber = updatedPaper.metadata.setNumber,
                        exam = updatedPaper.metadata.exam,
                        questionCount = updatedPaper.questions.size,
                        answerKeyCount = updatedPaper.questions.count { it.correctAnswer != null },
                        explanationCount = updatedPaper.questions.count { !it.explanation.isNullOrBlank() },
                        rawText = raw,
                        folderId = updatedPaper.metadata.folderId,
                        manualCategory = updatedPaper.metadata.manualCategory,
                        rollNumber = updatedPaper.metadata.rollNumber,
                        bookletNumber = updatedPaper.metadata.bookletNumber,
                        durationMinutes = updatedPaper.metadata.durationMinutes,
                        positiveMarks = updatedPaper.metadata.positiveMarks,
                        negativeMarks = updatedPaper.metadata.negativeMarks,
                        unattendedMarks = updatedPaper.metadata.unattendedMarks
                    )
                    paperDao.insertPaper(newEntity)
                }
            }

            if (_currentPaperEntityId.value != paperIdAtSchedule) {
                return@launch
            }

            appPreferences.setLastActivePaperId(targetId)
            recalculateAttemptsForPaper(targetId, updatedPaper)

            val freshSavedEntity = if (targetId > 0) paperDao.getPaperById(targetId) else null

            withContext(Dispatchers.Main) {
                if (_currentPaperEntityId.value == paperIdAtSchedule) {
                    if (freshSavedEntity != null) {
                        _lastOpenedPaper.value = freshSavedEntity
                    }
                    _currentPaperEntityId.value = targetId
                    _rawInputText.value = raw
                    _autoSaveStatus.value = AutoSaveStatus.SAVED
                    updateTimestamp()
                }
            }
        }
    }

    fun normalizeQuestionText(text: String): String {
        val withoutPrefix = text.trim().replace(Regex("^(?:Q\\s*\\d+|\\d+)[.:)\\-\\s]+", RegexOption.IGNORE_CASE), "")
        return withoutPrefix.lowercase().replace(Regex("[^a-z0-9]"), "")
    }

    fun findDuplicateQuestionNumber(questionText: String): Int? {
        val active = _currentPaper.value ?: return null
        val norm = normalizeQuestionText(questionText)
        if (norm.isBlank()) return null
        val match = active.questions.firstOrNull { normalizeQuestionText(it.question) == norm }
        return match?.num
    }

    fun addCustomQuestion(
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswer: String?,
        explanation: String?,
        questionType: String = "Direct Fact",
        diagramUrl: String? = null,
        diagramLabel: String? = null,
        formula: String? = null,
        allowDuplicate: Boolean = false,
        optionE: String = ""
    ): Pair<Boolean, Int> {
        val active = _currentPaper.value ?: QuestionPaper(
            metadata = PaperMetadata(title = "Practice Set", subject = "General Knowledge"),
            questions = emptyList()
        )

        if (!allowDuplicate) {
            val duplicateNum = findDuplicateQuestionNumber(questionText)
            if (duplicateNum != null) {
                onStatusMessage("Duplicate of Q$duplicateNum detected! Not added.")
                return Pair(false, duplicateNum)
            }
        }

        val nextNum = active.questions.size + 1
        val normalizedAnswer = AnswerKeyMatcher.normalizeKey(correctAnswer).takeIf { it.isNotBlank() }
        val resolvedType = when {
            AnswerKeyMatcher.parseSelectedLetters(normalizedAnswer).size >= 2 -> "MSQ"
            AnswerKeyMatcher.isExplicitMsqType(questionType) -> "MSQ"
            else -> questionType.ifBlank { "Direct Fact" }
        }
        val newQ = McqQuestion(
            num = nextNum,
            question = questionText.trim(),
            options = QuestionOptions(
                a = optionA.trim().ifBlank { "Option A" },
                b = optionB.trim().ifBlank { "Option B" },
                c = optionC.trim().ifBlank { "Option C" },
                d = optionD.trim().ifBlank { "Option D" },
                e = optionE.trim()
            ),
            correctAnswer = normalizedAnswer,
            explanation = explanation?.trim()?.takeIf { it.isNotBlank() },
            questionType = resolvedType,
            diagramUrl = diagramUrl?.trim()?.ifBlank { null },
            diagramLabel = diagramLabel?.trim()?.ifBlank { null },
            formula = formula?.trim()?.ifBlank { null }
        )

        val updatedList = active.questions + newQ
        val updatedPaper = active.copy(
            questions = updatedList,
            quickAnswersCount = updatedList.count { it.correctAnswer != null },
            explanationsCount = updatedList.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        onStatusMessage("Added Question Q$nextNum successfully")
        return Pair(true, nextNum)
    }

    fun appendQuestionsFromRawText(rawText: String): Pair<Int, Int> {
        val active = _currentPaper.value ?: QuestionPaper(
            metadata = PaperMetadata(title = "Practice Set", subject = "General Knowledge"),
            questions = emptyList()
        )

        val parsed = McqParser.parseWithResult(rawText)
        val newQuestions = parsed.paper.questions
        if (newQuestions.isEmpty()) {
            onStatusMessage("No valid MCQ questions found to append")
            return Pair(0, 0)
        }

        val existingNorms = active.questions.map { normalizeQuestionText(it.question) }.filter { it.isNotBlank() }.toMutableSet()
        val questionsToAdd = mutableListOf<McqQuestion>()
        var duplicatesSkipped = 0

        for (q in newQuestions) {
            val norm = normalizeQuestionText(q.question)
            if (norm.isNotBlank() && existingNorms.contains(norm)) {
                duplicatesSkipped++
            } else {
                if (norm.isNotBlank()) existingNorms.add(norm)
                val renumbered = q.copy(num = active.questions.size + questionsToAdd.size + 1)
                questionsToAdd.add(renumbered)
            }
        }

        if (questionsToAdd.isNotEmpty()) {
            val combined = active.questions + questionsToAdd
            val updatedPaper = active.copy(
                questions = combined,
                quickAnswersCount = combined.count { it.correctAnswer != null },
                explanationsCount = combined.count { !it.explanation.isNullOrBlank() }
            )
            schedulePaperAutoSave(updatedPaper)
        }

        val msg = if (duplicatesSkipped > 0) {
            "Added ${questionsToAdd.size} questions (${duplicatesSkipped} duplicates skipped)"
        } else {
            "Added ${questionsToAdd.size} questions"
        }
        onStatusMessage(msg)
        return Pair(questionsToAdd.size, duplicatesSkipped)
    }

    fun updateQuestion(updatedQ: McqQuestion) {
        val active = _currentPaper.value ?: return
        val updatedQuestions = active.questions.map { if (it.num == updatedQ.num) updatedQ else it }
        val updatedPaper = active.copy(
            questions = updatedQuestions,
            quickAnswersCount = updatedQuestions.count { it.correctAnswer != null },
            explanationsCount = updatedQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
    }

    fun batchUpdateKeysAndExplanations(fixes: List<Pair<Int, Pair<String, String>>>) {
        val active = _currentPaper.value ?: return
        val fixMap = fixes.associate { it.first to it.second }
        val updatedQuestions = active.questions.map { q ->
            val fix = fixMap[q.num]
            if (fix != null) {
                q.copy(
                    correctAnswer = fix.first,
                    explanation = if (fix.second.isNotBlank()) fix.second else q.explanation
                )
            } else q
        }
        val updatedPaper = active.copy(
            questions = updatedQuestions,
            quickAnswersCount = updatedQuestions.count { it.correctAnswer != null },
            explanationsCount = updatedQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        onStatusMessage("Updated ${fixes.size} answer keys and explanations")
    }

    fun bulkMergeAnswersAndExplanations(rawText: String): Pair<Int, Int> {
        val active = _currentPaper.value ?: return Pair(0, 0)
        val sanitized = McqParser.sanitizePastedText(rawText)
        val (parsedAnswers, parsedExplanations, parsedTypes) = McqParser.parseAnswersAndExplanations(sanitized)
        if (parsedAnswers.isEmpty() && parsedExplanations.isEmpty()) {
            onStatusMessage("No answer keys or explanations found in pasted text")
            return Pair(0, 0)
        }

        var ansUpdated = 0
        var expUpdated = 0

        val updatedQuestions = active.questions.map { q ->
            val newAns = parsedAnswers[q.num]
            val newExp = parsedExplanations[q.num]
            val newType = parsedTypes[q.num]
            var qCopy = q

            if (newAns != null) {
                if (qCopy.correctAnswer != newAns) ansUpdated++
                qCopy = qCopy.copy(correctAnswer = newAns)
            }
            if (!newExp.isNullOrBlank()) {
                if (qCopy.explanation != newExp) expUpdated++
                qCopy = qCopy.copy(explanation = newExp)
            }
            if (!newType.isNullOrBlank() && qCopy.questionType == null) {
                qCopy = qCopy.copy(questionType = newType)
            }
            qCopy
        }

        val updatedPaper = active.copy(
            questions = updatedQuestions,
            quickAnswersCount = updatedQuestions.count { it.correctAnswer != null },
            explanationsCount = updatedQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        onStatusMessage("Bulk merged: $ansUpdated answer keys and $expUpdated explanations updated")
        return Pair(ansUpdated, expUpdated)
    }

    fun deleteQuestion(qNum: Int) {
        val active = _currentPaper.value ?: return
        val filtered = active.questions.filter { it.num != qNum }
        val renumbered = filtered.mapIndexed { idx, q -> q.copy(num = idx + 1) }
        val updatedPaper = active.copy(
            questions = renumbered,
            quickAnswersCount = renumbered.count { it.correctAnswer != null },
            explanationsCount = renumbered.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        onStatusMessage("Question Q$qNum deleted")
    }

    fun duplicateQuestion(q: McqQuestion) {
        val active = _currentPaper.value ?: return
        val newQ = q.copy(
            num = active.questions.size + 1,
            question = "${q.question} (Copy)"
        )
        val updatedList = active.questions + newQ
        val updatedPaper = active.copy(
            questions = updatedList,
            quickAnswersCount = updatedList.count { it.correctAnswer != null },
            explanationsCount = updatedList.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        onStatusMessage("Duplicated as Q${newQ.num}")
    }

    fun moveQuestion(fromIndex: Int, directionUp: Boolean) {
        val active = _currentPaper.value ?: return
        val targetIndex = if (directionUp) fromIndex - 1 else fromIndex + 1
        if (targetIndex < 0 || targetIndex >= active.questions.size) return

        val mutable = active.questions.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(targetIndex, item)

        val renumbered = mutable.mapIndexed { idx, q -> q.copy(num = idx + 1) }
        val updatedPaper = active.copy(questions = renumbered)
        schedulePaperAutoSave(updatedPaper)
    }

    fun restorePaperQuestions(restoredQuestions: List<McqQuestion>) {
        val active = _currentPaper.value ?: return
        val updatedPaper = active.copy(
            questions = restoredQuestions,
            quickAnswersCount = restoredQuestions.count { it.correctAnswer != null },
            explanationsCount = restoredQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        onStatusMessage("Edits discarded")
    }

    fun saveAllPaperQuestions(savedQuestions: List<McqQuestion>) {
        val active = _currentPaper.value ?: return
        val updatedPaper = active.copy(
            questions = savedQuestions,
            quickAnswersCount = savedQuestions.count { it.correctAnswer != null },
            explanationsCount = savedQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        onStatusMessage("Changes confirmed & saved")
    }

    fun addNewQuestion() {
        val active = _currentPaper.value ?: QuestionPaper(
            metadata = PaperMetadata(title = "New Assessment", subject = "General Knowledge"),
            questions = emptyList()
        )
        val nextNum = active.questions.size + 1
        val newQ = McqQuestion(
            num = nextNum,
            question = "Enter new question statement here...",
            options = QuestionOptions(
                a = "First option",
                b = "Second option",
                c = "Third option",
                d = "Fourth option"
            ),
            correctAnswer = "A",
            explanation = "Pedagogical explanation for the correct option.",
            questionType = "Direct Fact"
        )
        val updatedList = active.questions + newQ
        val updatedPaper = active.copy(
            questions = updatedList,
            quickAnswersCount = updatedList.count { it.correctAnswer != null },
            explanationsCount = updatedList.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        onStatusMessage("Added Question Q$nextNum")
    }

    fun updatePaperMetadata(
        title: String,
        subject: String,
        topic: String,
        setNumber: String,
        rollNumber: String? = null,
        bookletNumber: String? = null,
        durationMinutes: Int? = null,
        positiveMarks: Double? = null,
        negativeMarks: Double? = null,
        unattendedMarks: Double? = null,
        manualCategory: String? = null,
        msqScoringPolicy: MsqScoringPolicy? = null,
        markingScheme: String? = null
    ) {
        val active = _currentPaper.value ?: return
        val cleanTitle = title.trim().ifBlank { "MCQ Practice Set" }
        val cleanSubject = subject.trim().ifBlank { "General Studies" }
        val cleanTopic = topic.trim()
        val rawSet = setNumber.trim().ifBlank { active.metadata.setNumber.ifBlank { "01" } }
        val setDigits = rawSet.filter { it.isDigit() }
        val cleanSet = if (setDigits.isNotEmpty() && setDigits.length <= 4) {
            val n = setDigits.toIntOrNull() ?: 1
            String.format(Locale.US, "%02d", n)
        } else rawSet
        val cleanRoll = rollNumber?.filter { it.isDigit() }?.take(10)?.ifBlank { null }
            ?: active.metadata.rollNumber.ifBlank { ExamNumberGenerator.generateRollNumber() }
        val cleanBooklet = bookletNumber?.filter { it.isDigit() }?.take(7)?.ifBlank { null }
            ?: active.metadata.bookletNumber.ifBlank { ExamNumberGenerator.generateBookletNumber() }

        val resolvedFolder = findFolderByPath(cleanSubject)
            ?: if (cleanSubject.replace("//", "\u0000").let { it.contains("/") || it.contains(">") }) {
                resolveOrCreateFolderPath(cleanSubject)
            } else null
        val targetFolderId = resolvedFolder?.id ?: active.metadata.folderId

        val finalDuration = durationMinutes ?: active.metadata.durationMinutes
        val finalPosMarks = positiveMarks ?: active.metadata.positiveMarks
        val finalNegMarks = negativeMarks ?: active.metadata.negativeMarks
        val finalUnkMarks = unattendedMarks ?: active.metadata.unattendedMarks
        val finalCategory = manualCategory?.trim() ?: active.metadata.manualCategory
        val finalMsqPolicy = msqScoringPolicy ?: active.metadata.msqScoringPolicy
        val finalMarkingScheme = markingScheme?.trim()?.ifBlank { null } ?: active.metadata.markingScheme

        val newMetadata = active.metadata.copy(
            title = cleanTitle,
            subject = cleanSubject,
            topic = cleanTopic,
            setNumber = cleanSet,
            rollNumber = cleanRoll,
            bookletNumber = cleanBooklet,
            folderId = targetFolderId,
            manualCategory = finalCategory,
            durationMinutes = finalDuration,
            positiveMarks = finalPosMarks,
            negativeMarks = finalNegMarks,
            unattendedMarks = finalUnkMarks,
            markingScheme = finalMarkingScheme,
            msqScoringPolicy = finalMsqPolicy
        )
        val updatedPaper = active.copy(metadata = newMetadata)

        applyMetadataToExamConfig(updatedPaper)

        val oldTitle = active.metadata.title
        val linkedId = _currentPaperEntityId.value ?: (if (active.id > 0L) active.id else null)
        if (linkedId != null && linkedId > 0L && msqScoringPolicy != null) {
            appPreferences.setPaperMsqPolicy(linkedId, finalMsqPolicy)
        }
        schedulePaperAutoSave(updatedPaper)
        if (linkedId != null && oldTitle.isNotBlank() && oldTitle != cleanTitle) {
            syncLinkedKnowledgeSetTitles(linkedId, oldTitle, cleanTitle)
        }
        onStatusMessage("Updated: $cleanTitle ($cleanSet)")
    }

    fun parseAndSetPaper(
        text: String,
        customTitle: String? = null,
        customSubject: String? = null,
        customTopic: String? = null,
        customSetNumber: String? = null,
        customRollNumber: String? = null,
        customBookletNumber: String? = null,
        customFolderId: String? = null,
        customDurationMinutes: Int? = null,
        customPositiveMarks: Double? = null,
        customNegativeMarks: Double? = null,
        customUnattendedMarks: Double? = null,
        customManualCategory: String? = null,
        customMsqScoringPolicy: MsqScoringPolicy? = null,
        customMarkingScheme: String? = null
    ) {
        paperDebounceJob?.cancel()
        paperDebounceJob = null
        inputDebounceJob?.cancel()
        inputDebounceJob = null
        _currentPaperEntityId.value = null

        scope.launch(Dispatchers.Default) {
            val result = McqParser.parseWithResult(text)
            val parsed = result.paper
            val rawCustomSet = if (!customSetNumber.isNullOrBlank()) customSetNumber.trim() else parsed.metadata.setNumber
            val customDigits = rawCustomSet.filter { it.isDigit() }
            val formattedSet = if (customDigits.isNotEmpty() && customDigits.length <= 4) {
                val n = customDigits.toIntOrNull() ?: 1
                String.format(Locale.US, "%02d", n)
            } else rawCustomSet

            val finalRoll = if (!customRollNumber.isNullOrBlank()) customRollNumber.trim() else parsed.metadata.rollNumber
            val finalBooklet = if (!customBookletNumber.isNullOrBlank()) customBookletNumber.trim() else parsed.metadata.bookletNumber
            val rawSubject = if (!customSubject.isNullOrBlank()) customSubject.trim() else parsed.metadata.subject

            val effectiveFolderId: String? = if (!customFolderId.isNullOrBlank()) {
                customFolderId.trim()
            } else if (rawSubject.isNotBlank() &&
                !rawSubject.equals("General", ignoreCase = true) &&
                !rawSubject.equals("General Studies", ignoreCase = true)
            ) {
                val placeholder = "\u0000LITERAL_SLASH\u0000"
                val normalizedCheck = rawSubject.replace("//", placeholder)
                findFolderByPath(rawSubject)?.id ?: if (normalizedCheck.contains("/") || normalizedCheck.contains(">")) {
                    resolveOrCreateFolderPath(rawSubject)?.id ?: parsed.metadata.folderId
                } else {
                    parsed.metadata.folderId
                }
            } else {
                parsed.metadata.folderId
            }

            val folders = foldersProvider()
            val resolvedFolderPath = effectiveFolderId?.let { id ->
                if (folders.any { it.id == id }) getFullFolderPath(id) else null
            }
            val finalSubject = if (customSubject.isNullOrBlank() && !resolvedFolderPath.isNullOrBlank()) {
                resolvedFolderPath
            } else {
                rawSubject
            }

            val existing = paperDao.findPaperByRawText(text.trim())
            val allExistingPapers = if (existing == null && customSetNumber.isNullOrBlank()) {
                paperDao.getAllPapers().first()
            } else {
                emptyList()
            }
            val initialFormattedSet = formattedSet.ifBlank { "01" }
            val resolvedSetForNewPaper = if (existing == null && customSetNumber.isNullOrBlank()) {
                val destPapers = allExistingPapers.filter { p ->
                    paperBelongsToDestination(
                        paper = p,
                        subject = finalSubject,
                        targetFolderId = effectiveFolderId,
                        folders = folders
                    )
                }
                val hasCollision = destPapers.any { isSetNumberMatch(it.setNumber, initialFormattedSet) }
                if (hasCollision || (initialFormattedSet == "01" && destPapers.isNotEmpty())) {
                    computeNextSetForSubject(
                        subject = finalSubject,
                        papers = allExistingPapers,
                        targetFolderId = effectiveFolderId,
                        folders = folders
                    )
                } else {
                    initialFormattedSet
                }
            } else {
                initialFormattedSet
            }

            val activeConfig = examConfigProvider()
            val effectiveDuration = customDurationMinutes ?: activeConfig.durationMinutes.takeIf { it > 0 } ?: 60
            val effectivePositiveMarks = customPositiveMarks ?: activeConfig.positiveMarks.takeIf { it > 0.0 } ?: 4.0
            val effectiveNegativeMarks = customNegativeMarks ?: activeConfig.negativeMarks.takeIf { it >= 0.0 } ?: 1.0
            val effectiveUnattendedMarks = customUnattendedMarks ?: activeConfig.unattendedMarks.takeIf { it >= 0.0 } ?: 0.0
            val effectiveTitle = if (!customTitle.isNullOrBlank()) customTitle.trim() else parsed.metadata.title
            val effectiveTopic = if (!customTopic.isNullOrBlank()) customTopic.trim() else parsed.metadata.topic
            val resolvedCategory = when {
                !customManualCategory.isNullOrBlank() && PaperCategory.fromCode(customManualCategory) != PaperCategory.AUTO ->
                    PaperCategory.fromCode(customManualCategory).code
                parsed.metadata.manualCategory.isNotBlank() -> parsed.metadata.manualCategory
                else -> inferDefaultPaperCategory(
                    title = effectiveTitle,
                    subject = finalSubject,
                    topic = effectiveTopic,
                    setNumber = resolvedSetForNewPaper,
                    questionCount = parsed.questions.size
                ).code
            }

            val resolvedMsqPolicy = customMsqScoringPolicy
                ?: if (existing != null) appPreferences.getPaperMsqPolicy(existing.id)
                else if (parsed.metadata.msqScoringPolicy != MsqScoringPolicy.ALL_OR_NOTHING) parsed.metadata.msqScoringPolicy
                else appPreferences.getDefaultMsqScoringPolicy()

            val resolvedMarkingScheme = customMarkingScheme?.trim()?.ifBlank { null }
                ?: existing?.markingScheme?.ifBlank { null }
                ?: parsed.metadata.markingScheme.ifBlank { null }
                ?: activeConfig.markingScheme.ifBlank { "CUSTOM" }

            val finalMetadata = parsed.metadata.copy(
                title = effectiveTitle,
                subject = finalSubject,
                topic = effectiveTopic,
                setNumber = resolvedSetForNewPaper,
                folderId = effectiveFolderId,
                manualCategory = resolvedCategory,
                rollNumber = finalRoll,
                bookletNumber = finalBooklet,
                durationMinutes = effectiveDuration,
                positiveMarks = effectivePositiveMarks,
                negativeMarks = effectiveNegativeMarks,
                unattendedMarks = effectiveUnattendedMarks,
                markingScheme = resolvedMarkingScheme,
                msqScoringPolicy = resolvedMsqPolicy
            )
            val finalPaper = parsed.copy(metadata = finalMetadata)

            if (finalPaper.questions.isEmpty()) {
                withContext(Dispatchers.Main) {
                    onStatusMessage("No valid questions detected. Please verify your format (JSON array or Q1. (A)..(D)).")
                }
                return@launch
            }

            val entityId: Long = if (existing != null) {
                val preservedSet = if (!customSetNumber.isNullOrBlank()) formattedSet else (if (existing.setNumber.isNotBlank()) existing.setNumber else finalMetadata.setNumber)
                val updated = existing.copy(
                    title = finalMetadata.title,
                    subject = finalMetadata.subject,
                    topic = finalMetadata.topic,
                    setNumber = preservedSet,
                    questionCount = finalPaper.questions.size,
                    answerKeyCount = finalPaper.quickAnswersCount,
                    explanationCount = finalPaper.explanationsCount,
                    folderId = finalMetadata.folderId ?: existing.folderId,
                    manualCategory = if (!customManualCategory.isNullOrBlank()) resolvedCategory else existing.manualCategory.ifBlank { resolvedCategory },
                    rollNumber = if (!customRollNumber.isNullOrBlank()) customRollNumber.trim() else (if (existing.rollNumber.isNotBlank()) existing.rollNumber else finalMetadata.rollNumber),
                    bookletNumber = if (!customBookletNumber.isNullOrBlank()) customBookletNumber.trim() else (if (existing.bookletNumber.isNotBlank()) existing.bookletNumber else finalMetadata.bookletNumber),
                    durationMinutes = effectiveDuration,
                    positiveMarks = effectivePositiveMarks,
                    negativeMarks = effectiveNegativeMarks,
                    unattendedMarks = effectiveUnattendedMarks,
                    markingScheme = resolvedMarkingScheme,
                    updatedAt = System.currentTimeMillis()
                )
                paperDao.updatePaper(updated)
                if (existing.title.isNotBlank() && existing.title != finalMetadata.title) {
                    syncLinkedKnowledgeSetTitles(existing.id, existing.title, finalMetadata.title)
                }
                existing.id
            } else if (finalPaper.questions.isNotEmpty()) {
                val newEntity = PaperEntity(
                    title = finalMetadata.title,
                    subject = finalMetadata.subject,
                    topic = finalMetadata.topic,
                    setNumber = finalMetadata.setNumber,
                    exam = finalMetadata.exam,
                    questionCount = finalPaper.questions.size,
                    answerKeyCount = finalPaper.quickAnswersCount,
                    explanationCount = finalPaper.explanationsCount,
                    rawText = text.trim(),
                    folderId = finalMetadata.folderId,
                    manualCategory = resolvedCategory,
                    rollNumber = finalMetadata.rollNumber,
                    bookletNumber = finalMetadata.bookletNumber,
                    durationMinutes = effectiveDuration,
                    positiveMarks = effectivePositiveMarks,
                    negativeMarks = effectiveNegativeMarks,
                    unattendedMarks = effectiveUnattendedMarks,
                    markingScheme = resolvedMarkingScheme
                )
                paperDao.insertPaper(newEntity)
            } else {
                0L
            }

            if (entityId > 0) {
                appPreferences.setLastActivePaperId(entityId)
                if (customMsqScoringPolicy != null || resolvedMsqPolicy != MsqScoringPolicy.ALL_OR_NOTHING) {
                    appPreferences.setPaperMsqPolicy(entityId, resolvedMsqPolicy)
                }
            }
            appPreferences.setDraftRawText(text)

            val freshSavedEntity = if (entityId > 0) paperDao.getPaperById(entityId) else null

            withContext(Dispatchers.Main) {
                if (freshSavedEntity != null) {
                    _lastOpenedPaper.value = freshSavedEntity
                }
                val savedPaperCopy = finalPaper.copy(id = entityId)
                _currentPaperEntityId.value = if (entityId > 0) entityId else null
                _currentPaper.value = savedPaperCopy
                _rawInputText.value = text
                _parseResult.value = result
                resetSessionOnParseAndSet(savedPaperCopy)
                _autoSaveStatus.value = AutoSaveStatus.SAVED
                updateTimestamp()
                onStatusMessage("Loaded ${finalPaper.questions.size} questions successfully!")
            }
        }
    }

    fun loadSavedPaper(entity: PaperEntity, onComplete: (() -> Unit)? = null) {
        paperDebounceJob?.cancel()
        paperDebounceJob = null
        inputDebounceJob?.cancel()
        inputDebounceJob = null
        loadPaperJob?.cancel()

        _isLoadingPaper.value = true
        _currentPaperEntityId.value = entity.id
        val initialMinutes = if (entity.durationMinutes > 0) entity.durationMinutes else 60
        applyPreLoadDuration(initialMinutes)

        val job = scope.launch(Dispatchers.Default) {
            try {
                loadSavedPaperInternal(entity)
                withContext(Dispatchers.Main) {
                    _isLoadingPaper.value = false
                    onComplete?.invoke()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    _isLoadingPaper.value = false
                }
            }
        }
        loadPaperJob = job
    }

    private suspend fun loadSavedPaperInternal(entity: PaperEntity) {
        val freshEntity = if (entity.id > 0) {
            paperDao.getPaperById(entity.id) ?: entity
        } else {
            entity
        }
        val result = parsePaperWithCache(freshEntity)
        val finalRoll = if (freshEntity.rollNumber.isNotBlank()) freshEntity.rollNumber else ExamNumberGenerator.generateRollNumber()
        val finalBooklet = if (freshEntity.bookletNumber.isNotBlank()) freshEntity.bookletNumber else ExamNumberGenerator.generateBookletNumber()
        val savedDuration = if (freshEntity.durationMinutes > 0) freshEntity.durationMinutes else 60
        val savedPositive = if (freshEntity.positiveMarks > 0.0) freshEntity.positiveMarks else 4.0
        val savedNegative = if (freshEntity.negativeMarks >= 0.0) freshEntity.negativeMarks else 1.0
        val savedUnattended = if (freshEntity.unattendedMarks >= 0.0) freshEntity.unattendedMarks else 0.0
        val savedMsqPolicy = appPreferences.getPaperMsqPolicy(freshEntity.id)

        val parsed = result.paper.copy(
            id = freshEntity.id,
            metadata = PaperMetadata(
                id = "paper-${freshEntity.id}",
                title = freshEntity.title,
                subject = freshEntity.subject,
                topic = freshEntity.topic,
                setNumber = freshEntity.setNumber.ifBlank { "Set 1" },
                exam = freshEntity.exam,
                folderId = freshEntity.folderId,
                manualCategory = freshEntity.manualCategory,
                rollNumber = finalRoll,
                bookletNumber = finalBooklet,
                durationMinutes = savedDuration,
                positiveMarks = savedPositive,
                negativeMarks = savedNegative,
                unattendedMarks = savedUnattended,
                markingScheme = freshEntity.markingScheme.ifBlank { "CUSTOM" },
                msqScoringPolicy = savedMsqPolicy,
                createdAt = freshEntity.createdAt
            )
        )
        val unsubmittedAttempt = paperDao.getLatestUnsubmittedAttempt(freshEntity.id)
        appPreferences.setLastActivePaperId(freshEntity.id)

        if (freshEntity.rollNumber.isBlank() || freshEntity.bookletNumber.isBlank()) {
            val updatedWithNumbers = freshEntity.copy(
                rollNumber = finalRoll,
                bookletNumber = finalBooklet
            )
            paperDao.updatePaper(updatedWithNumbers)
            _lastOpenedPaper.value = updatedWithNumbers
        }

        withContext(Dispatchers.Main) {
            _lastOpenedPaper.value = freshEntity
            _currentPaperEntityId.value = freshEntity.id
            _currentPaper.value = parsed
            _parseResult.value = result

            applyLoadedPaperSession(
                parsed,
                entity.title,
                entity.subject,
                entity.setNumber,
                unsubmittedAttempt
            )
            _autoSaveStatus.value = AutoSaveStatus.SAVED
            val savedTimestamp = if (freshEntity.updatedAt > 0) freshEntity.updatedAt else freshEntity.createdAt
            val format = SimpleDateFormat("HH:mm", Locale.getDefault())
            _lastSavedTime.value = format.format(Date(if (savedTimestamp > 0) savedTimestamp else System.currentTimeMillis()))
            onStatusMessage("Loaded: ${entity.title}")
        }

        loadAttemptHistory(entity.id)
    }

    fun saveAndActivateGeneratedPaper(
        paper: QuestionPaper,
        onActivated: () -> Unit = {}
    ) {
        if (paper.questions.isEmpty()) {
            onStatusMessage("No questions matched this custom test filter.")
            return
        }
        paperDebounceJob?.cancel()
        paperDebounceJob = null
        inputDebounceJob?.cancel()
        inputDebounceJob = null

        scope.launch(Dispatchers.IO) {
            val raw = McqParser.reconstructToRaw(paper)
            val meta = paper.metadata
            val finalRoll = meta.rollNumber.ifBlank { ExamNumberGenerator.generateRollNumber() }
            val finalBooklet = meta.bookletNumber.ifBlank { ExamNumberGenerator.generateBookletNumber() }
            val now = System.currentTimeMillis()
            val entityToInsert = PaperEntity(
                title = meta.title.ifBlank { "UPSC Custom Practice" },
                subject = meta.subject.ifBlank { "UPSC CSE" },
                topic = meta.topic,
                setNumber = meta.setNumber.ifBlank { "UPSC" },
                exam = meta.exam.ifBlank { "UPSC CSE Prelims" },
                questionCount = paper.questions.size,
                answerKeyCount = paper.questions.count { !it.correctAnswer.isNullOrBlank() },
                explanationCount = paper.questions.count { !it.explanation.isNullOrBlank() },
                rawText = raw,
                createdAt = now,
                updatedAt = now,
                folderId = meta.folderId,
                rollNumber = finalRoll,
                bookletNumber = finalBooklet,
                durationMinutes = meta.durationMinutes.coerceAtLeast(1),
                positiveMarks = meta.positiveMarks,
                negativeMarks = meta.negativeMarks,
                unattendedMarks = meta.unattendedMarks,
                manualCategory = meta.manualCategory,
                markingScheme = meta.markingScheme.ifBlank { "CUSTOM" }
            )
            val insertedId = paperDao.insertPaper(entityToInsert)
            appPreferences.setLastActivePaperId(insertedId)
            val savedPaper = paper.copy(
                id = insertedId,
                rawText = raw,
                quickAnswersCount = entityToInsert.answerKeyCount,
                explanationsCount = entityToInsert.explanationCount,
                metadata = meta.copy(
                    id = "paper-$insertedId",
                    rollNumber = finalRoll,
                    bookletNumber = finalBooklet
                )
            )
            val freshEntity = paperDao.getPaperById(insertedId) ?: entityToInsert.copy(id = insertedId)
            withContext(Dispatchers.Main) {
                _lastOpenedPaper.value = freshEntity
                _currentPaperEntityId.value = insertedId
                _currentPaper.value = savedPaper
                _rawInputText.value = raw
                _parseResult.value = McqParser.parseWithResult(raw)
                applyLoadedPaperSession(
                    savedPaper,
                    freshEntity.title,
                    freshEntity.subject,
                    freshEntity.setNumber,
                    null
                )
                _autoSaveStatus.value = AutoSaveStatus.SAVED
                updateTimestamp()
                onStatusMessage("Created ${freshEntity.title} (${savedPaper.questions.size} Qs)")
                onActivated()
            }
            loadAttemptHistory(insertedId)
        }
    }

    fun loadStarterSample(key: String) {
        val (text, fallbackSubject) = when (key.lowercase()) {
            "civil", "engineering", "gate" -> Pair(SampleData.SAMPLE_CIVIL_MIXED_PATTERN, "Civil & Environmental Engineering")
            "bio" -> Pair(SampleData.SAMPLE_BIOLOGY_ADVANCED, "Biological Sciences")
            "patterns" -> Pair(SampleData.SAMPLE_NEXT_PATTERN, "Advanced MCQs")
            "hangul", "korean" -> Pair(SampleData.SAMPLE_KOREAN_EXAM, "World Languages")
            "hindi" -> Pair(SampleData.SAMPLE_HINDI_PAPER, "Hindi Literature & Grammar")
            "upsc", "mock" -> Pair(SampleData.SAMPLE_UPSC_GS1_FULL_MOCK_1, "UPSC CSE")
            else -> Pair(SampleData.SAMPLE_CIVIL_MIXED_PATTERN, "Civil & Environmental Engineering")
        }
        parseAndSetPaper(
            text = text,
            customSubject = fallbackSubject
        )
        onSelectMasterViewTab()
    }

    fun loadSample(index: Int) {
        val key = when (index) {
            0 -> "civil"
            1 -> "hindi"
            2 -> "hangul"
            3 -> "bio"
            4 -> "patterns"
            5 -> "upsc"
            else -> "civil"
        }
        loadStarterSample(key)
    }

    fun loadCurrentPaperIntoCreator() {
        val paper = _currentPaper.value ?: return
        val raw = if (paper.rawText.isNotBlank()) paper.rawText else McqParser.reconstructToRaw(paper)
        _rawInputText.value = raw
        _parseResult.value = McqParser.parseWithResult(raw)
        onStatusMessage("Loaded active paper into Creator workspace")
    }

    fun startNewBlankDraft() {
        _rawInputText.value = ""
        _parseResult.value = null
        appPreferences.setDraftRawText("")
        onStatusMessage("Started new blank creator draft")
    }

    fun deleteSavedPaper(entity: PaperEntity) {
        scope.launch(Dispatchers.IO) {
            paperDao.deletePaper(entity)
            if (_currentPaperEntityId.value == entity.id) {
                withContext(Dispatchers.Main) {
                    _currentPaperEntityId.value = null
                }
            }
        }
    }

    fun closeCurrentPaper() {
        clearCurrentPaper()
        onNavigateAfterClosePaper()
    }

    fun clearCurrentPaper() {
        clearSessionOnPaperClear()
        _currentPaper.value = null
        _currentPaperEntityId.value = null
        _rawInputText.value = ""
        appPreferences.setLastActivePaperId(-1L)
        appPreferences.setDraftRawText("")
    }
}
