package com.example.ui.coordinators

import android.app.Application
import android.net.Uri
import com.example.data.AttemptEntity
import com.example.data.ExamSetPreferences
import com.example.data.PaperDao
import com.example.data.PaperEntity
import com.example.data.SampleData
import com.example.data.toQuestionPaper
import com.example.model.BatchImportItem
import com.example.model.BatchImportResult
import com.example.model.BatchItemStatus
import com.example.model.FolderItem
import com.example.model.MsqScoringPolicy
import com.example.model.QuestionPaper
import com.example.ui.components.resolveFolderBySubjectPath
import com.example.util.BatchExamImporter
import com.example.util.ExamJsonHelper
import com.example.util.ExamNumberGenerator
import com.example.util.McqParser
import com.example.util.OmrVisionProcessor
import com.example.util.PsychometricEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Coordinates paper JSON/Text/CSV exports, batch import & validation,
 * URI loading, curated exam series provisioning, OMR sheet paper matching,
 * and CTT Psychometric cohort reporting.
 */
class ExamPaperExportImportCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val paperDao: PaperDao,
    private val appPreferences: ExamSetPreferences,
    private val folderCoordinator: FolderHierarchyCoordinator,
    private val savedPapersFlow: StateFlow<List<PaperEntity>>,
    private val allAttemptsFlow: StateFlow<List<AttemptEntity>>,
    private val currentPaperProvider: () -> QuestionPaper?,
    private val currentPaperEntityIdProvider: () -> Long?,
    private val paperExporter: (PaperEntity) -> QuestionPaper,
    private val onActivateImportedPaper: (QuestionPaper, Long) -> Unit,
    private val onParseAndSetPaper: (
        text: String,
        customTitle: String?,
        customSubject: String?,
        customTopic: String?,
        customSetNumber: String?,
        customRollNumber: String?,
        customBookletNumber: String?,
        customFolderId: String?,
        customDurationMinutes: Int?,
        customPositiveMarks: Double?,
        customNegativeMarks: Double?,
        customUnattendedMarks: Double?,
        customManualCategory: String?,
        customMsqScoringPolicy: MsqScoringPolicy?
    ) -> Unit,
    private val onStatusMessage: (String) -> Unit
) {
    fun loadFromUri(
        uri: Uri,
        customTitle: String? = null,
        customSubject: String? = null,
        customTopic: String? = null,
        customSetNumber: String? = null,
        customFolderId: String? = null
    ) {
        scope.launch(Dispatchers.IO) {
            try {
                val content = application.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""
                if (content.isNotBlank()) {
                    if (content.trim().startsWith("{") && content.contains("\"questions\"")) {
                        importPaperFromJson(content)
                    } else {
                        onParseAndSetPaper(
                            content,
                            customTitle,
                            customSubject,
                            customTopic,
                            customSetNumber,
                            null,
                            null,
                            customFolderId,
                            null,
                            null,
                            null,
                            null,
                            null,
                            null
                        )
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        onStatusMessage("Selected file is empty.")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onStatusMessage("Error reading file: ${e.localizedMessage}")
                }
            }
        }
    }

    fun importPaperFromJson(jsonStr: String): Boolean {
        return try {
            val trimmed = jsonStr.trim()
            val isBundleOrArray = trimmed.startsWith("[") || (trimmed.startsWith("{") && (trimmed.contains("\"questionSets\"") || trimmed.contains("\"sets\"") || trimmed.contains("MULTI_SET_EXAM_BUNDLE")))

            if (isBundleOrArray) {
                val papers = ExamJsonHelper.bundleFromJson(trimmed)
                if (papers.isEmpty()) {
                    onStatusMessage("No question sets found in JSON")
                    return false
                }
                scope.launch(Dispatchers.IO) {
                    var importedCount = 0
                    papers.forEach { paper ->
                        val raw = McqParser.reconstructToRaw(paper)
                        val existing = paperDao.findPaperByMetadata(paper.metadata.title, paper.metadata.subject, paper.metadata.setNumber)
                            ?: if (paper.metadata.bookletNumber.isNotBlank()) paperDao.findPaperByBookletNumber(paper.metadata.bookletNumber) else null
                        val entity = PaperEntity(
                            id = existing?.id ?: 0L,
                            title = paper.metadata.title,
                            subject = paper.metadata.subject.ifBlank { "General Knowledge" },
                            topic = paper.metadata.topic,
                            setNumber = paper.metadata.setNumber.ifBlank { "01" },
                            exam = paper.metadata.exam,
                            questionCount = paper.questions.size,
                            answerKeyCount = paper.quickAnswersCount,
                            explanationCount = paper.explanationsCount,
                            rawText = raw,
                            createdAt = if (paper.createdAt > 0) paper.createdAt else (existing?.createdAt ?: System.currentTimeMillis()),
                            updatedAt = System.currentTimeMillis(),
                            folderId = paper.metadata.folderId ?: existing?.folderId,
                            rollNumber = if (paper.metadata.rollNumber.isNotBlank()) paper.metadata.rollNumber else (existing?.rollNumber ?: ExamNumberGenerator.generateRollNumber()),
                            bookletNumber = if (paper.metadata.bookletNumber.isNotBlank()) paper.metadata.bookletNumber else (existing?.bookletNumber ?: ExamNumberGenerator.generateBookletNumber())
                        )
                        val insertedId = paperDao.insertPaper(entity)
                        if (paper.metadata.msqScoringPolicy != MsqScoringPolicy.ALL_OR_NOTHING) {
                            appPreferences.setPaperMsqPolicy(insertedId, paper.metadata.msqScoringPolicy)
                        }
                        importedCount++
                        if (importedCount == 1) {
                            val activePaper = paper.copy(id = insertedId)
                            withContext(Dispatchers.Main) {
                                onActivateImportedPaper(activePaper, insertedId)
                            }
                        }
                    }
                    withContext(Dispatchers.Main) {
                        onStatusMessage("Imported $importedCount question set(s) with Roll, Booklet & Set numbers intact!")
                    }
                }
                true
            } else {
                val paper = ExamJsonHelper.fromJson(trimmed)
                val raw = McqParser.reconstructToRaw(paper)
                onParseAndSetPaper(
                    raw,
                    paper.metadata.title,
                    paper.metadata.subject,
                    paper.metadata.topic,
                    paper.metadata.setNumber,
                    paper.metadata.rollNumber,
                    paper.metadata.bookletNumber,
                    paper.metadata.folderId,
                    paper.metadata.durationMinutes,
                    paper.metadata.positiveMarks,
                    paper.metadata.negativeMarks,
                    paper.metadata.unattendedMarks,
                    paper.metadata.manualCategory,
                    paper.metadata.msqScoringPolicy
                )
                onStatusMessage("Imported: ${paper.metadata.title} (${paper.metadata.setNumber} | Roll: ${paper.metadata.rollNumber} | Booklet: ${paper.metadata.bookletNumber})")
                true
            }
        } catch (e: Exception) {
            onStatusMessage("Import failed: ${e.localizedMessage}")
            false
        }
    }

    fun findMatchingPaperForScannedSheet(bookletNumber: String, setCode: String, rollNumber: String): PaperEntity? {
        val papers = savedPapersFlow.value
        if (papers.isEmpty()) return null

        val cleanBooklet = bookletNumber.filter { it.isDigit() }
        if (cleanBooklet.length >= 6) {
            val byBooklet = papers.firstOrNull { it.bookletNumber.trim() == cleanBooklet }
            if (byBooklet != null) return byBooklet
        }

        val cleanCode = setCode.trim().uppercase()
        if (cleanCode.isNotBlank()) {
            val current = currentPaperProvider()
            val currentFolder = current?.metadata?.folderId
            val bySetInFolder = papers.firstOrNull { p ->
                (currentFolder == null || p.folderId == currentFolder) &&
                    (p.setNumber.contains(cleanCode, ignoreCase = true) ||
                        ExamNumberGenerator.extractBookletCode(p.setNumber).equals(cleanCode, ignoreCase = true))
            }
            if (bySetInFolder != null) return bySetInFolder
        }

        val cleanRoll = rollNumber.filter { it.isDigit() }
        if (cleanRoll.length >= 8) {
            val byRoll = papers.firstOrNull { it.rollNumber.trim() == cleanRoll }
            if (byRoll != null) return byRoll
        }

        return null
    }

    fun exportScannedOmrEvaluationJson(
        result: OmrVisionProcessor.OmrScanOutput,
        paper: QuestionPaper,
        candidateRollNumber: String? = null,
        candidateBookletNumber: String? = null,
        candidateBookletCode: String? = null
    ): String {
        val answersSnapshot = mutableMapOf<Int, String>()
        for ((qNum, qResult) in result.questionResults) {
            val mark = qResult.selectedOption?.toString()
            if (!mark.isNullOrBlank() && !qResult.isMultipleMarked) {
                answersSnapshot[qNum] = mark
            }
        }
        val payload = ExamJsonHelper.OmrExportPayload(
            candidateRollNumber = candidateRollNumber ?: result.headerResult?.rollNumber ?: paper.metadata.rollNumber,
            candidateBookletNumber = candidateBookletNumber ?: result.headerResult?.bookletNumber ?: paper.metadata.bookletNumber,
            candidateSetCode = candidateBookletCode ?: result.headerResult?.bookletCode ?: paper.metadata.setNumber,
            paperTitle = paper.metadata.title,
            paperId = paper.id,
            totalQuestions = result.totalQuestions,
            score = result.exactScore,
            correctCount = result.correctCount,
            incorrectCount = result.incorrectCount + result.multipleMarkedCount,
            unattemptedCount = result.unattemptedCount,
            answers = answersSnapshot
        )
        return ExamJsonHelper.omrEvaluationToJson(payload)
    }

    fun exportCurrentPaperAsJson(): String? {
        val paper = currentPaperProvider() ?: return null
        return ExamJsonHelper.toJson(paper)
    }

    fun exportAllPapersAsJson(): String? {
        val papers = savedPapersFlow.value
        if (papers.isEmpty()) return null
        val questionPapers = papers.map(paperExporter)
        val firstTitle = questionPapers.firstOrNull()?.metadata?.title ?: "Examination Package"
        val firstFolder = questionPapers.firstOrNull()?.metadata?.folderId
        return ExamJsonHelper.bundleToJson(firstTitle, firstFolder, questionPapers)
    }

    fun exportSelectedPapersAsJson(selectedPaperIds: Set<Long>): String? {
        val papers = savedPapersFlow.value.filter { it.id in selectedPaperIds }
        if (papers.isEmpty()) return null
        val questionPapers = papers.map(paperExporter)
        val firstTitle = questionPapers.firstOrNull()?.metadata?.title ?: "Examination Package"
        val firstFolder = questionPapers.firstOrNull()?.metadata?.folderId
        return ExamJsonHelper.bundleToJson(firstTitle, firstFolder, questionPapers)
    }

    fun exportFolderPapersAsJson(folderId: String): String? {
        val descendantIds = folderCoordinator.getAllDescendantFolderIds(folderId)
        val papers = savedPapersFlow.value.filter { it.folderId != null && it.folderId in descendantIds }
        if (papers.isEmpty()) return null
        return exportSelectedPapersAsJson(papers.map { it.id }.toSet())
    }

    fun exportFolderPapersAsFormattedText(folderId: String): String? {
        val descendantIds = folderCoordinator.getAllDescendantFolderIds(folderId)
        val papers = savedPapersFlow.value.filter { it.folderId != null && it.folderId in descendantIds }
        if (papers.isEmpty()) return null
        return exportPapersAsFormattedText(papers.map { it.id }.toSet())
    }

    fun exportSubtreeAsJson(folderId: String): String? {
        val allFolders = folderCoordinator.folders.value
        val rootFolder = allFolders.find { it.id == folderId } ?: return null
        val descendantIds = folderCoordinator.getAllDescendantFolderIds(folderId)
        val folderTree = allFolders.filter { it.id in descendantIds }
        val papers = savedPapersFlow.value.filter { it.folderId != null && it.folderId in descendantIds }

        val questionPapers = papers.map(paperExporter)

        return ExamJsonHelper.subtreeBundleToJson(rootFolder, folderTree, questionPapers)
    }

    fun exportSubtreeAsFormattedText(folderId: String): String? {
        val allFolders = folderCoordinator.folders.value
        val rootFolder = allFolders.find { it.id == folderId } ?: return null
        val descendantIds = folderCoordinator.getAllDescendantFolderIds(folderId)
        val subtreeFolders = allFolders.filter { it.id in descendantIds }
        val papers = savedPapersFlow.value.filter { it.folderId != null && it.folderId in descendantIds }

        val dateFormatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

        return buildString {
            append("========================================\n")
            append("FOLDER SUBTREE EXPORT: ${rootFolder.name}\n")
            append("Total Folders: ${subtreeFolders.size} | Total Sets: ${papers.size}\n")
            append("Exported: ${dateFormatter.format(Date())}\n")
            append("========================================\n\n")

            append("HIERARCHICAL STRUCTURE:\n")
            fun printTree(parentId: String?, indent: String) {
                val children = subtreeFolders.filter { it.parentId == parentId }
                children.forEachIndexed { idx, child ->
                    val isLast = idx == children.size - 1
                    val prefix = if (isLast) "└── " else "├── "
                    val childSetsCount = papers.count { it.folderId == child.id }
                    append("$indent$prefix${child.name} ($childSetsCount sets)\n")
                    val nextIndent = indent + if (isLast) "    " else "│   "
                    printTree(child.id, nextIndent)
                }
            }

            val rootSetsCount = papers.count { it.folderId == rootFolder.id }
            append("📁 ${rootFolder.name} ($rootSetsCount sets)\n")
            printTree(rootFolder.id, "   ")
            append("\n========================================\n\n")

            subtreeFolders.forEach { folder ->
                val folderPapers = papers.filter { it.folderId == folder.id }
                if (folderPapers.isNotEmpty()) {
                    val fullPath = folderCoordinator.getFullFolderPath(folder.id)
                    append(">>> FOLDER: $fullPath (${folderPapers.size} sets)\n")
                    append("----------------------------------------\n\n")
                    folderPapers.forEachIndexed { pIdx, entity ->
                        val parsed = McqParser.parse(entity.rawText)
                        append("[Set ${pIdx + 1}] ${entity.title}\n")
                        append("Set Code: ${entity.setNumber} | Roll: ${entity.rollNumber} | Questions: ${parsed.questions.size}\n")
                        if (entity.topic.isNotBlank()) append("Topic: ${entity.topic}\n")
                        append("\n${entity.rawText.trim()}\n\n")
                    }
                    append("\n")
                }
            }
        }
    }

    fun exportSinglePaperAsJson(paper: PaperEntity): String {
        return ExamJsonHelper.toJson(paperExporter(paper))
    }

    fun exportPapersAsFormattedText(selectedPaperIds: Set<Long>? = null): String? {
        val papers = if (selectedPaperIds == null) {
            savedPapersFlow.value
        } else {
            savedPapersFlow.value.filter { it.id in selectedPaperIds }
        }
        if (papers.isEmpty()) return null
        return buildString {
            papers.forEachIndexed { index, entity ->
                val parsed = McqParser.parse(entity.rawText)
                append("========================================\n")
                append("EXAM SET ${index + 1}: ${entity.title}\n")
                append("Subject: ${entity.subject} | Set: ${entity.setNumber}\n")
                if (entity.topic.isNotBlank()) append("Topic: ${entity.topic}\n")
                if (entity.exam.isNotBlank()) append("Target Exam: ${entity.exam}\n")
                append("Questions: ${parsed.questions.size}\n")
                append("========================================\n\n")
                append(entity.rawText.trim())
                append("\n\n\n")
            }
        }
    }

    suspend fun importMultiplePapersFromJson(jsonStr: String): Pair<Int, Int> {
        return withContext(Dispatchers.IO) {
            val items = BatchExamImporter.validatePaperJson(jsonStr)
            val valid = items.filter { it.paper != null && it.status != BatchItemStatus.INVALID }
            var success = 0
            var failed = 0
            valid.forEach { item ->
                try {
                    val p = item.paper ?: return@forEach
                    val rawText = McqParser.reconstructToRaw(p)
                    val existing = paperDao.findPaperByMetadata(p.metadata.title, p.metadata.subject, p.metadata.setNumber)
                        ?: if (p.metadata.bookletNumber.isNotBlank()) paperDao.findPaperByBookletNumber(p.metadata.bookletNumber) else null
                    val entity = PaperEntity(
                        id = existing?.id ?: 0L,
                        title = p.metadata.title,
                        subject = p.metadata.subject.ifBlank { "General Knowledge" },
                        topic = p.metadata.topic,
                        setNumber = p.metadata.setNumber.ifBlank { "01" },
                        exam = p.metadata.exam,
                        questionCount = p.questions.size,
                        answerKeyCount = p.quickAnswersCount,
                        explanationCount = p.explanationsCount,
                        rawText = rawText,
                        createdAt = if (p.createdAt > 0) p.createdAt else (existing?.createdAt ?: System.currentTimeMillis()),
                        updatedAt = System.currentTimeMillis(),
                        folderId = p.metadata.folderId ?: existing?.folderId,
                        rollNumber = if (p.metadata.rollNumber.isNotBlank()) p.metadata.rollNumber else (existing?.rollNumber ?: ExamNumberGenerator.generateRollNumber()),
                        bookletNumber = if (p.metadata.bookletNumber.isNotBlank()) p.metadata.bookletNumber else (existing?.bookletNumber ?: ExamNumberGenerator.generateBookletNumber())
                    )
                    paperDao.insertPaper(entity)
                    success++
                } catch (e: Exception) {
                    failed++
                }
            }
            withContext(Dispatchers.Main) {
                if (success > 0) {
                    onStatusMessage("Imported $success question set(s) successfully!")
                } else {
                    onStatusMessage("No valid question sets found to import.")
                }
            }
            Pair(success, failed)
        }
    }

    fun batchValidateUris(uris: List<Uri>, onResult: (List<BatchImportItem>) -> Unit) {
        scope.launch(Dispatchers.IO) {
            val items = BatchExamImporter.readAndValidateUris(application, uris)
            withContext(Dispatchers.Main) {
                onResult(items)
            }
        }
    }

    fun batchValidateJsonString(jsonStr: String, sourceName: String = "Pasted JSON", onResult: (List<BatchImportItem>) -> Unit) {
        scope.launch(Dispatchers.IO) {
            val items = BatchExamImporter.validatePaperJson(jsonStr, fileName = sourceName)
            withContext(Dispatchers.Main) {
                onResult(items)
            }
        }
    }

    suspend fun importValidatedBatch(
        items: List<BatchImportItem>,
        targetFolder: String? = null,
        sequentialCohortNumbers: Boolean = false,
        startingRollNumber: Long = 2026100001L,
        startingBookletNumber: Long = 7100001L
    ): BatchImportResult {
        return withContext(Dispatchers.IO) {
            var importedCount = 0
            var totalQuestions = 0
            var failedCount = 0

            val validItems = items.filter { it.isSelected && it.paper != null && it.status != BatchItemStatus.INVALID }

            val effectiveTarget = targetFolder?.trim()
            val nonBlankTarget = effectiveTarget?.takeIf {
                it.isNotBlank() &&
                    !it.equals("all", ignoreCase = true) &&
                    !it.equals("Default / From Metadata", ignoreCase = true) &&
                    !it.equals("Keep Original", ignoreCase = true) &&
                    !it.equals("Keep Original Metadata", ignoreCase = true)
            }
            val resolvedTargetFolder = if (nonBlankTarget != null) {
                val allFolders = folderCoordinator.folders.value
                val existingByPath = resolveFolderBySubjectPath(nonBlankTarget, allFolders)
                    ?: allFolders.find { it.name.equals(nonBlankTarget, ignoreCase = true) }
                existingByPath ?: withContext(Dispatchers.Main) {
                    folderCoordinator.resolveOrCreateFolderPath(nonBlankTarget)
                }
            } else {
                null
            }

            validItems.forEach { item ->
                try {
                    val p = item.paper ?: return@forEach
                    val finalSubject = if (nonBlankTarget != null) {
                        nonBlankTarget
                    } else if (!item.customSubject.isNullOrBlank()) {
                        item.customSubject.trim()
                    } else {
                        p.metadata.subject.ifBlank { "General Knowledge" }
                    }

                    val finalRoll = if (sequentialCohortNumbers) {
                        (startingRollNumber + importedCount).toString().takeLast(10).padStart(10, '0')
                    } else if (p.metadata.rollNumber.isNotBlank()) {
                        ExamNumberGenerator.normalizeRollNumber(p.metadata.rollNumber, 10)
                    } else {
                        ExamNumberGenerator.generateRollNumber()
                    }

                    val finalBooklet = if (sequentialCohortNumbers) {
                        (startingBookletNumber + importedCount).toString().takeLast(7).padStart(7, '0')
                    } else if (p.metadata.bookletNumber.isNotBlank()) {
                        ExamNumberGenerator.normalizeBookletNumber(p.metadata.bookletNumber, 7)
                    } else {
                        ExamNumberGenerator.generateBookletNumber()
                    }

                    val targetFolderId = resolvedTargetFolder?.id ?: p.metadata.folderId
                    val updatedPaper = p.copy(
                        metadata = p.metadata.copy(
                            subject = finalSubject,
                            folderId = targetFolderId,
                            rollNumber = finalRoll,
                            bookletNumber = finalBooklet
                        )
                    )
                    val rawText = McqParser.reconstructToRaw(updatedPaper)

                    val newEntity = PaperEntity(
                        title = updatedPaper.metadata.title,
                        subject = finalSubject,
                        topic = updatedPaper.metadata.topic,
                        setNumber = updatedPaper.metadata.setNumber,
                        exam = updatedPaper.metadata.exam,
                        questionCount = updatedPaper.questions.size,
                        answerKeyCount = updatedPaper.quickAnswersCount,
                        explanationCount = updatedPaper.explanationsCount,
                        rawText = rawText,
                        createdAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis(),
                        folderId = targetFolderId,
                        rollNumber = finalRoll,
                        bookletNumber = finalBooklet
                    )
                    paperDao.insertPaper(newEntity)
                    importedCount++
                    totalQuestions += updatedPaper.questions.size
                } catch (e: Exception) {
                    failedCount++
                }
            }

            withContext(Dispatchers.Main) {
                if (importedCount > 0) {
                    onStatusMessage("Successfully imported $importedCount exam paper(s) ($totalQuestions questions)")
                } else if (failedCount > 0) {
                    onStatusMessage("Failed to import selected papers.")
                }
            }

            BatchImportResult(
                importedCount = importedCount,
                totalQuestions = totalQuestions,
                targetFolder = effectiveTarget ?: "",
                failedCount = failedCount
            )
        }
    }

    fun exportOmrCohortManifestCsv(selectedPaperIds: List<Long>? = null): String {
        val entities = if (selectedPaperIds.isNullOrEmpty()) {
            savedPapersFlow.value
        } else {
            savedPapersFlow.value.filter { it.id in selectedPaperIds }
        }
        val papers = entities.map { entity ->
            val parsed = McqParser.parse(entity.rawText)
            parsed.copy(
                metadata = parsed.metadata.copy(
                    title = entity.title,
                    subject = entity.subject,
                    topic = entity.topic,
                    setNumber = entity.setNumber,
                    rollNumber = entity.rollNumber,
                    bookletNumber = entity.bookletNumber
                )
            )
        }
        return ExamNumberGenerator.generateOmrCohortManifestCsv(papers)
    }

    fun generatePsychometricReport(
        targetPaperId: Long? = null,
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): PsychometricEngine.CohortPsychometricReport? {
        val paper = paperOverride ?: currentPaperProvider() ?: run {
            if (targetPaperId != null) {
                savedPapersFlow.value.find { it.id == targetPaperId }?.toQuestionPaper()
            } else null
        } ?: return null

        if (paper.questions.isEmpty()) return null

        val pid = targetPaperId
            ?: currentPaperEntityIdProvider()
            ?: savedPapersFlow.value.find { it.title.equals(paper.metadata.title, ignoreCase = true) }?.id
        val paperAttempts = if (pid != null) allAttemptsFlow.value.filter { it.paperId == pid && it.isSubmitted } else emptyList()

        if (forceSimulation) {
            return PsychometricEngine.generateSimulatedCohortCalibration(paper, 40)
        }

        if (paperAttempts.isNotEmpty()) {
            val submissions = paperAttempts.mapIndexed { idx, att ->
                val roll = att.getCandidateRollNumber().ifBlank { String.format(Locale.US, "202610%04d", idx + 1) }
                val booklet = att.getCandidateBookletNumber().ifBlank { String.format(Locale.US, "710%04d", idx + 1) }
                val code = att.getCandidateBookletCode().ifBlank { paper.metadata.setNumber.ifBlank { "1" } }
                val answers = att.getAnswersMap().mapValues { it.value.firstOrNull() }
                PsychometricEngine.CandidateSubmission(
                    rollNumber = roll,
                    bookletNumber = booklet,
                    bookletCode = code,
                    answers = answers,
                    submittedAt = att.submittedAt ?: att.createdAt,
                    precomputedScore = att.score
                )
            }
            return PsychometricEngine.evaluateCohortWithCandidates(submissions, paper)
        } else if (allowSimulationFallback) {
            return PsychometricEngine.generateSimulatedCohortCalibration(paper, 40)
        }
        return PsychometricEngine.evaluateCohortWithCandidates(emptyList(), paper)
    }

    fun exportPsychometricReportCsv(
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): String {
        val paper = paperOverride ?: currentPaperProvider() ?: return ""
        val report = generatePsychometricReport(
            paperOverride = paper,
            forceSimulation = forceSimulation,
            allowSimulationFallback = allowSimulationFallback
        ) ?: return ""
        return PsychometricEngine.formatPsychometricReportCsv(report, paper.metadata.title)
    }

    fun exportCandidateScorecardsCsv(
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): String {
        val paper = paperOverride ?: currentPaperProvider() ?: return ""
        val report = generatePsychometricReport(
            paperOverride = paper,
            forceSimulation = forceSimulation,
            allowSimulationFallback = allowSimulationFallback
        ) ?: return ""
        return PsychometricEngine.formatCandidateScorecardsCsv(report, paper.metadata.title)
    }

    fun getCandidateSubmissions(
        targetPaperId: Long? = null,
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): List<PsychometricEngine.CandidateSubmission> {
        val paper = paperOverride ?: currentPaperProvider() ?: run {
            if (targetPaperId != null) {
                savedPapersFlow.value.find { it.id == targetPaperId }?.toQuestionPaper()
            } else null
        } ?: return emptyList()

        val pid = targetPaperId
            ?: currentPaperEntityIdProvider()
            ?: savedPapersFlow.value.find { it.title.equals(paper.metadata.title, ignoreCase = true) }?.id
        val paperAttempts = if (pid != null) allAttemptsFlow.value.filter { it.paperId == pid && it.isSubmitted } else emptyList()

        if (!forceSimulation && paperAttempts.isNotEmpty()) {
            return paperAttempts.mapIndexed { idx, att ->
                val roll = att.getCandidateRollNumber().ifBlank { String.format(Locale.US, "202610%04d", idx + 1) }
                val booklet = att.getCandidateBookletNumber().ifBlank { String.format(Locale.US, "710%04d", idx + 1) }
                val code = att.getCandidateBookletCode().ifBlank { paper.metadata.setNumber.ifBlank { "1" } }
                val answers = att.getAnswersMap().mapValues { it.value.firstOrNull() }
                PsychometricEngine.CandidateSubmission(
                    rollNumber = roll,
                    bookletNumber = booklet,
                    bookletCode = code,
                    answers = answers,
                    submittedAt = att.submittedAt ?: att.createdAt,
                    precomputedScore = att.score
                )
            }
        } else if (forceSimulation || allowSimulationFallback) {
            return PsychometricEngine.generateSimulatedCohortSubmissions(paper, 40)
        }
        return emptyList()
    }

    fun exportSingleStudentReportCard(
        candidate: PsychometricEngine.CandidateScorecard,
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): String {
        val paper = paperOverride ?: currentPaperProvider() ?: return ""
        val submissions = getCandidateSubmissions(
            paperOverride = paper,
            forceSimulation = forceSimulation,
            allowSimulationFallback = allowSimulationFallback
        )
        val answers = submissions.find { it.rollNumber == candidate.rollNumber }?.answers
        val report = generatePsychometricReport(
            paperOverride = paper,
            forceSimulation = forceSimulation,
            allowSimulationFallback = allowSimulationFallback
        )
        val cohortSize = report?.candidateCount ?: 1
        return PsychometricEngine.generateStudentReportCard(
            candidate = candidate,
            paper = paper,
            answers = answers,
            totalCohortSize = cohortSize
        )
    }

    fun exportAllStudentReportCardsText(
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): String {
        val paper = paperOverride ?: currentPaperProvider() ?: return ""
        val report = generatePsychometricReport(
            paperOverride = paper,
            forceSimulation = forceSimulation,
            allowSimulationFallback = allowSimulationFallback
        ) ?: return ""
        val submissions = getCandidateSubmissions(
            paperOverride = paper,
            forceSimulation = forceSimulation,
            allowSimulationFallback = allowSimulationFallback
        )
        return PsychometricEngine.formatAllStudentReportCards(
            report = report,
            paper = paper,
            candidateSubmissions = submissions
        )
    }

    fun loadCuratedUpscGs1Series(onComplete: (folderId: String) -> Unit = {}) {
        scope.launch(Dispatchers.IO) {
            try {
                val upscRoot = folderCoordinator.createFolderDirect("UPSC CSE", "#0284C7", null)
                val upscRootId = upscRoot?.id

                val gs1Folder = folderCoordinator.createFolderDirect("Prelims GS 1", "#2563EB", upscRootId)
                val gs1Id = gs1Folder?.id

                val mockFolder = folderCoordinator.createFolderDirect("Mock Tests (FLT)", "#2563EB", gs1Id)
                val pyqFolder = folderCoordinator.createFolderDirect("Previous Year Papers (PYQ)", "#D97706", gs1Id)
                val sectionalFolder = folderCoordinator.createFolderDirect("Sectional Tests", "#059669", gs1Id)

                suspend fun insertIfMissing(raw: String, folderId: String?) {
                    val parsed = McqParser.parseWithResult(raw)
                    val p = parsed.paper
                    val existing = paperDao.findPaperByMetadata(p.metadata.title, p.metadata.subject, p.metadata.setNumber)
                    if (existing == null) {
                        val newEntity = PaperEntity(
                            title = p.metadata.title,
                            subject = p.metadata.subject,
                            topic = p.metadata.topic,
                            setNumber = p.metadata.setNumber,
                            exam = p.metadata.exam,
                            questionCount = p.questions.size,
                            answerKeyCount = p.questions.count { it.correctAnswer != null },
                            explanationCount = p.questions.count { !it.explanation.isNullOrBlank() },
                            rawText = raw,
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis(),
                            folderId = folderId,
                            rollNumber = ExamNumberGenerator.generateRollNumber(),
                            bookletNumber = ExamNumberGenerator.generateBookletNumber(),
                            durationMinutes = p.metadata.durationMinutes,
                            positiveMarks = p.metadata.positiveMarks,
                            negativeMarks = p.metadata.negativeMarks
                        )
                        paperDao.insertPaper(newEntity)
                    }
                }

                insertIfMissing(SampleData.SAMPLE_UPSC_GS1_FULL_MOCK_1, mockFolder?.id ?: gs1Id)
                insertIfMissing(SampleData.SAMPLE_UPSC_GS1_PYQ_2024, pyqFolder?.id ?: gs1Id)
                insertIfMissing(SampleData.SAMPLE_UPSC_GS1_PYQ_2023, pyqFolder?.id ?: gs1Id)
                insertIfMissing(SampleData.SAMPLE_UPSC_GS1_SECTIONAL_POLITY, sectionalFolder?.id ?: gs1Id)

                withContext(Dispatchers.Main) {
                    onStatusMessage("Loaded Curated UPSC CSE GS 1 Series!")
                    if (gs1Id != null) {
                        onComplete(gs1Id)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onStatusMessage("Error loading UPSC series: ${e.localizedMessage}")
                }
            }
        }
    }
}
