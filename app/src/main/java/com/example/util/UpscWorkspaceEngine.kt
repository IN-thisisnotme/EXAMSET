package com.example.util

import com.example.data.AttemptEntity
import com.example.data.PaperEntity
import com.example.data.StudyDocumentEntity
import com.example.data.StudyNoteEntity
import com.example.model.McqQuestion
import com.example.model.PaperMetadata
import com.example.model.QuestionPaper
import com.example.model.SecondThoughtEntry
import com.example.model.UPSC_PRELIMS_SUBJECTS
import com.example.model.UpscCountdownInfo
import com.example.model.UpscCustomGoalId
import com.example.model.UpscCustomTestConfig
import com.example.model.UpscDueAgainItem
import com.example.model.UpscDueAgainReason
import com.example.model.UpscPaperTarget
import com.example.model.UpscPrelimsAnalyticsSummary
import com.example.model.UpscProfileState
import com.example.model.UpscPyqItem
import com.example.model.UpscRepeatConceptEntry
import com.example.model.UpscSecondThoughtSummary
import com.example.model.UpscStructuredSolution
import com.example.model.UpscSubjectDefinition
import com.example.model.UpscSubjectWeightageEntry
import com.example.model.UpscSyllabusModuleId
import com.example.model.UpscSyllabusModuleSummary
import com.example.model.UpscYearTrendEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

object UpscWorkspaceEngine {

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "which", "following", "statements",
        "consider", "above", "below", "correct", "incorrect", "about", "given", "are", "was",
        "were", "into", "between", "among", "only", "both", "neither", "none", "all", "india",
        "indian", "select", "answer", "using", "code", "how", "many", "pairs", "assertion", "reason"
    )

    fun computePrelimsCountdown(
        targetYear: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): UpscCountdownInfo {
        val safeYear = targetYear.coerceIn(2024, 2040)
        // UPSC Prelims historically falls on the last Sunday of May (May 24..31 window)
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            clear()
            set(safeYear, Calendar.MAY, 31, 9, 30, 0)
        }
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
            cal.add(Calendar.DAY_OF_MONTH, -1)
        }
        val targetMillis = cal.timeInMillis
        val diffMillis = targetMillis - nowMillis
        val dayMs = 24L * 60L * 60L * 1000L
        val daysRemaining = if (diffMillis >= 0) (diffMillis + dayMs - 1) / dayMs else -(abs(diffMillis) / dayMs)
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return UpscCountdownInfo(
            targetYear = safeYear,
            targetDateLabel = fmt.format(cal.time),
            daysRemaining = daysRemaining.coerceAtLeast(0L),
            isPast = diffMillis < 0L
        )
    }

    fun buildQuestionKey(questionText: String): String {
        val normalized = questionText
            .lowercase(Locale.ROOT)
            .replace(Regex("""[^a-z0-9\u0900-\u097f]+"""), " ")
            .trim()
            .take(120)
        var h1 = 0x811c9dc5L
        for (ch in normalized) {
            h1 = h1 xor ch.code.toLong()
            h1 = (h1 * 0x01000193L) and 0xffffffffL
        }
        return "upsc_q_${normalized.length}_${h1.toString(16)}"
    }

    fun extractYear(text: String): Int? {
        val match = Regex("""\b(199\d|20[0-3]\d)\b""").find(text) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    fun classifyPaperTarget(
        title: String,
        subject: String = "",
        topic: String = "",
        exam: String = "",
        markingScheme: String = ""
    ): UpscPaperTarget {
        if (markingScheme.equals(MarkingScheme.UPSC_CSAT_II.code, ignoreCase = true)) {
            return UpscPaperTarget.CSAT_PAPER_II
        }
        if (markingScheme.equals(MarkingScheme.UPSC_GS_I.code, ignoreCase = true)) {
            return UpscPaperTarget.GS_PAPER_I
        }
        val combined = "$title $subject $topic $exam".lowercase(Locale.ROOT)
        return if (
            combined.contains("csat") ||
            combined.contains("paper ii") ||
            combined.contains("paper 2") ||
            combined.contains("aptitude") ||
            combined.contains("comprehension") ||
            combined.contains("reasoning")
        ) {
            UpscPaperTarget.CSAT_PAPER_II
        } else {
            UpscPaperTarget.GS_PAPER_I
        }
    }

    fun classifySubject(text: String, preferredPaper: UpscPaperTarget? = null): UpscSubjectDefinition {
        val norm = text.lowercase(Locale.ROOT)
        val candidates = if (preferredPaper != null) {
            UPSC_PRELIMS_SUBJECTS.filter { it.paper == preferredPaper }
        } else {
            UPSC_PRELIMS_SUBJECTS
        }
        var best: UpscSubjectDefinition? = null
        var bestScore = 0
        for (sub in candidates) {
            var score = 0
            if (norm.contains(sub.name.lowercase(Locale.ROOT))) score += 5
            for (kw in sub.keywords) {
                if (norm.contains(kw)) score += 2
            }
            for (t in sub.topics) {
                val words = t.lowercase(Locale.ROOT).split(Regex("""[^a-z0-9]+""")).filter { it.length >= 4 }
                score += words.count { norm.contains(it) }
            }
            if (score > bestScore) {
                bestScore = score
                best = sub
            }
        }
        if (best != null && bestScore > 0) return best
        val fallbackPaper = preferredPaper ?: UpscPaperTarget.GS_PAPER_I
        return UPSC_PRELIMS_SUBJECTS.first { it.paper == fallbackPaper }
    }

    fun isPyqPaper(title: String, topic: String = "", exam: String = "", subject: String = ""): Boolean {
        val combined = "$title $topic $exam $subject".lowercase(Locale.ROOT)
        if (
            combined.contains("pyq") ||
            combined.contains("previous year") ||
            combined.contains("past year") ||
            combined.contains("prelims 20") ||
            combined.contains("upsc 20") ||
            combined.contains("cse 20")
        ) return true
        val yr = extractYear(combined)
        return yr != null && (combined.contains("upsc") || combined.contains("gs") || combined.contains("csat") || combined.contains("prelims"))
    }

    fun extractPyqItems(
        papers: List<QuestionPaper>,
        profileState: UpscProfileState,
        onlyExplicitPyqPapers: Boolean = false
    ): List<UpscPyqItem> {
        val result = mutableListOf<UpscPyqItem>()
        for (paper in papers) {
            val meta = paper.metadata
            val isPyq = isPyqPaper(meta.title, meta.topic, meta.exam, meta.subject)
            if (onlyExplicitPyqPapers && !isPyq) continue
            val target = classifyPaperTarget(meta.title, meta.subject, meta.topic, meta.exam, meta.markingScheme)
            val paperYear = extractYear("${meta.title} ${meta.topic} ${meta.exam} ${meta.setNumber}")
            val defaultSub = classifySubject("${meta.subject} ${meta.topic} ${meta.title}", target)
            for (q in paper.questions) {
                val qTextCombined = "${meta.subject} ${meta.topic} ${q.question} ${q.explanation.orEmpty()}"
                val qSubject = classifySubject(qTextCombined, target)
                val resolvedSub = if (qSubject.id != defaultSub.id && qTextCombined.isNotBlank()) qSubject else defaultSub
                val qYear = extractYear(q.question) ?: paperYear
                val qKey = buildQuestionKey(q.question)
                result.add(
                    UpscPyqItem(
                        paperId = paper.id,
                        paperTitle = meta.title.ifBlank { "Untitled Set" },
                        question = q,
                        questionKey = qKey,
                        year = qYear,
                        paperTarget = target,
                        subjectId = resolvedSub.id,
                        subjectName = resolvedSub.name,
                        isBookmarked = qKey in profileState.bookmarkedQuestionKeys,
                        isResolvedMistake = qKey in profileState.resolvedMistakeKeys
                    )
                )
            }
        }
        return result
    }

    fun findRelatedSameConceptQuestions(
        sourceQuestion: McqQuestion,
        allPapers: List<QuestionPaper>,
        limit: Int = 6
    ): List<UpscPyqItem> {
        val sourceKey = buildQuestionKey(sourceQuestion.question)
        val sourceTokens = tokenizeConceptWords("${sourceQuestion.question} ${sourceQuestion.explanation.orEmpty()}")
        if (sourceTokens.isEmpty()) return emptyList()

        val scored = mutableListOf<Pair<Int, UpscPyqItem>>()
        for (paper in allPapers) {
            val meta = paper.metadata
            val target = classifyPaperTarget(meta.title, meta.subject, meta.topic, meta.exam, meta.markingScheme)
            val yr = extractYear("${meta.title} ${meta.topic} ${meta.exam}")
            for (q in paper.questions) {
                val key = buildQuestionKey(q.question)
                if (key == sourceKey) continue
                val tokens = tokenizeConceptWords("${q.question} ${q.explanation.orEmpty()}")
                val overlap = sourceTokens.intersect(tokens).size
                if (overlap >= 2) {
                    val sub = classifySubject("${meta.subject} ${q.question}", target)
                    scored.add(
                        overlap to UpscPyqItem(
                            paperId = paper.id,
                            paperTitle = meta.title.ifBlank { "Untitled Set" },
                            question = q,
                            questionKey = key,
                            year = yr,
                            paperTarget = target,
                            subjectId = sub.id,
                            subjectName = sub.name,
                            isBookmarked = false,
                            isResolvedMistake = false
                        )
                    )
                }
            }
        }
        return scored.sortedByDescending { it.first }
            .distinctBy { it.second.questionKey }
            .take(limit)
            .map { it.second }
    }

    fun buildCandidatePool(
        sourcePapers: List<QuestionPaper>,
        attempts: List<AttemptEntity>,
        profileState: UpscProfileState,
        config: UpscCustomTestConfig
    ): List<McqQuestion> {
        val attemptedPaperIds = attempts.map { it.paperId }.toSet()
        val wrongKeys = mutableSetOf<String>()
        val attemptedKeys = mutableSetOf<String>()
        val paperMap = sourcePapers.associateBy { it.id }

        for (attempt in attempts) {
            val paper = paperMap[attempt.paperId] ?: continue
            val ansMap = attempt.getAnswersMap()
            for (q in paper.questions) {
                val userAns = ansMap[q.num]
                val qKey = buildQuestionKey(q.question)
                if (!userAns.isNullOrBlank()) {
                    attemptedKeys.add(qKey)
                    if (!AnswerKeyMatcher.areKeysEquivalent(userAns, q.correctAnswer)) {
                        wrongKeys.add(qKey)
                    }
                }
            }
        }

        val items = extractPyqItems(sourcePapers, profileState, onlyExplicitPyqPapers = false)
        val filtered = items.filter { item ->
            if (item.paperTarget != config.paperTarget) return@filter false
            if (config.subjectId != "ALL" && item.subjectId != config.subjectId) return@filter false
            if (config.topic != "ALL" && config.topic.isNotBlank()) {
                val tWords = config.topic.lowercase(Locale.ROOT).split(Regex("""[^a-z0-9]+""")).filter { it.length >= 4 }
                val haystack = "${item.paperTitle} ${item.question.question} ${item.question.explanation.orEmpty()}".lowercase(Locale.ROOT)
                if (tWords.isNotEmpty() && tWords.none { haystack.contains(it) }) return@filter false
            }
            when (config.goal) {
                UpscCustomGoalId.BOOKMARKS -> item.questionKey in profileState.bookmarkedQuestionKeys
                UpscCustomGoalId.REVISE_MISTAKES ->
                    item.questionKey in wrongKeys && item.questionKey !in profileState.resolvedMistakeKeys
                UpscCustomGoalId.ONLY_NEW ->
                    item.questionKey !in attemptedKeys && item.paperId !in attemptedPaperIds
                else -> true
            }
        }
        return filtered.distinctBy { it.questionKey }.map { it.question }
    }

    fun assembleCustomPaper(
        sourcePapers: List<QuestionPaper>,
        attempts: List<AttemptEntity>,
        profileState: UpscProfileState,
        config: UpscCustomTestConfig,
        folderId: String = "default"
    ): QuestionPaper {
        val pool = buildCandidatePool(sourcePapers, attempts, profileState, config)
        val requestedCount = config.questionCount.coerceAtLeast(1)
        val selected = pool.take(requestedCount).mapIndexed { index, q ->
            q.copy(num = index + 1)
        }
        val scheme = if (config.paperTarget == UpscPaperTarget.CSAT_PAPER_II) {
            MarkingScheme.UPSC_CSAT_II
        } else {
            MarkingScheme.UPSC_GS_I
        }
        val subjectLabel = if (config.subjectId == "ALL") {
            config.paperTarget.label
        } else {
            UPSC_PRELIMS_SUBJECTS.firstOrNull { it.id == config.subjectId }?.name ?: config.paperTarget.label
        }
        val duration = if (config.timed) config.durationMinutes.coerceIn(5, 300) else 0
        return QuestionPaper(
            id = 0L,
            metadata = PaperMetadata(
                id = "upsc-custom-${System.currentTimeMillis()}",
                title = "UPSC ${config.paperTarget.subtitle}: ${config.goal.label} ($subjectLabel)",
                subject = subjectLabel,
                topic = if (config.topic == "ALL") config.goal.label else config.topic,
                setNumber = "UPSC-${config.goal.code.take(4)}",
                exam = "UPSC CSE Prelims",
                folderId = folderId,
                manualCategory = config.goal.label,
                durationMinutes = if (duration > 0) duration else 120,
                positiveMarks = scheme.positiveFraction().toDouble(),
                negativeMarks = scheme.negativeFraction().toDouble(),
                unattendedMarks = 0.0,
                markingScheme = scheme.code,
                createdAt = System.currentTimeMillis()
            ),
            questions = selected
        )
    }

    fun parseStructuredSolution(rawExplanation: String?, correctAnswer: String?): UpscStructuredSolution {
        val raw = rawExplanation?.trim().orEmpty()
        if (raw.isBlank()) {
            return UpscStructuredSolution(
                concept = if (!correctAnswer.isNullOrBlank()) "Official Key: $correctAnswer" else "",
                optionByOption = "",
                remember = ""
            )
        }
        val parsed = com.example.ui.components.ExplanationBreakdownParser.parse(raw, correctAnswer)
        val conceptParts = mutableListOf<String>()
        parsed.pedagogicalSections
            .filter {
                it.type != com.example.ui.components.PedagogicalSectionType.MEMORY_ANCHOR &&
                    it.type != com.example.ui.components.PedagogicalSectionType.SUMMARY
            }
            .forEach { sec ->
                if (sec.title.isNotBlank()) conceptParts.add("${sec.title}: ${sec.content}")
                else conceptParts.add(sec.content)
            }
        if (conceptParts.isEmpty() && !parsed.intro.isNullOrBlank()) {
            conceptParts.add(parsed.intro)
        }

        val optionText = if (parsed.options.isNotEmpty()) {
            parsed.options.joinToString("\n") { opt ->
                val tag = if (opt.isCorrect) " [Correct]" else ""
                "(${opt.letter})$tag ${opt.content}"
            }
        } else {
            ""
        }

        val rememberParts = mutableListOf<String>()
        parsed.pedagogicalSections
            .filter {
                it.type == com.example.ui.components.PedagogicalSectionType.MEMORY_ANCHOR ||
                    it.type == com.example.ui.components.PedagogicalSectionType.SUMMARY
            }
            .forEach { rememberParts.add(it.content) }
        parsed.outroPedagogicalSections.forEach { sec ->
            if (sec.title.isNotBlank()) rememberParts.add("${sec.title}: ${sec.content}")
            else rememberParts.add(sec.content)
        }
        if (rememberParts.isEmpty() && !parsed.outro.isNullOrBlank()) {
            rememberParts.add(parsed.outro)
        }

        val conceptFinal = conceptParts.joinToString("\n\n").ifBlank { raw }
        return UpscStructuredSolution(
            concept = conceptFinal,
            optionByOption = optionText,
            remember = rememberParts.joinToString("\n\n")
        )
    }

    fun buildSyllabusModuleSummaries(
        papers: List<PaperEntity>,
        notes: List<StudyNoteEntity>,
        documents: List<StudyDocumentEntity>
    ): List<UpscSyllabusModuleSummary> {
        return UpscSyllabusModuleId.entries.map { module ->
            val matchedPapers = papers.filter { p ->
                val text = "${p.title} ${p.subject} ${p.topic} ${p.exam}".lowercase(Locale.ROOT)
                module.keywords.any { kw -> text.contains(kw) }
            }
            val matchedNotes = notes.filter { n ->
                val text = "${n.title} ${n.subject} ${n.course} ${n.rawContent.take(300)}".lowercase(Locale.ROOT)
                module.keywords.any { kw -> text.contains(kw) }
            }
            val matchedDocs = documents.filter { d ->
                val text = "${d.title} ${d.linkedSubject}".lowercase(Locale.ROOT)
                module.keywords.any { kw -> text.contains(kw) }
            }
            UpscSyllabusModuleSummary(
                module = module,
                matchingPapersCount = matchedPapers.size,
                matchingNotesCount = matchedNotes.size,
                matchingDocumentsCount = matchedDocs.size,
                matchingPaperIds = matchedPapers.map { it.id },
                matchingNoteIds = matchedNotes.map { it.id },
                matchingDocIds = matchedDocs.map { it.id }
            )
        }
    }

    fun computeSecondThoughtSummary(entries: List<SecondThoughtEntry>): UpscSecondThoughtSummary {
        var helped = 0
        var hurt = 0
        var neutral = 0
        for (entry in entries) {
            when (entry.outcome) {
                "HELPED" -> helped++
                "HURT" -> hurt++
                else -> neutral++
            }
        }
        return UpscSecondThoughtSummary(
            totalChanges = entries.size,
            helpedCount = helped,
            hurtCount = hurt,
            neutralCount = neutral
        )
    }

    fun computePrelimsAnalytics(
        papers: List<QuestionPaper>,
        attempts: List<AttemptEntity>,
        profileState: UpscProfileState
    ): UpscPrelimsAnalyticsSummary {
        val items = extractPyqItems(papers, profileState, onlyExplicitPyqPapers = false)
        val distinctItems = items.distinctBy { it.questionKey }
        val totalIndexed = distinctItems.size
        val pyqQuestionsCount = distinctItems.count { it.year != null }

        // Map (paperId, questionNum) -> UpscPyqItem for attempt stats
        val itemsByPaperAndNum = mutableMapOf<Pair<Long, Int>, UpscPyqItem>()
        for (item in items) {
            itemsByPaperAndNum[item.paperId to item.question.num] = item
        }

        val attemptedBySubject = mutableMapOf<String, Int>()
        val correctBySubject = mutableMapOf<String, Int>()
        for (attempt in attempts) {
            if (!attempt.isSubmitted) continue
            val ansMap = attempt.getAnswersMap()
            for ((qNum, userAns) in ansMap) {
                if (userAns.isBlank()) continue
                val item = itemsByPaperAndNum[attempt.paperId to qNum] ?: continue
                attemptedBySubject[item.subjectId] = (attemptedBySubject[item.subjectId] ?: 0) + 1
                if (!item.question.correctAnswer.isNullOrBlank() &&
                    AnswerKeyMatcher.areKeysEquivalent(userAns, item.question.correctAnswer)
                ) {
                    correctBySubject[item.subjectId] = (correctBySubject[item.subjectId] ?: 0) + 1
                }
            }
        }

        val countBySubject = distinctItems.groupingBy { it.subjectId }.eachCount()
        val subjectWeightage = UPSC_PRELIMS_SUBJECTS.mapNotNull { sub ->
            val qCount = countBySubject[sub.id] ?: 0
            val attCount = attemptedBySubject[sub.id] ?: 0
            if (qCount == 0 && attCount == 0) return@mapNotNull null
            val corrCount = correctBySubject[sub.id] ?: 0
            val sharePct = if (totalIndexed > 0) ((qCount * 100.0) / totalIndexed).roundToInt() else 0
            val accPct = if (attCount > 0) ((corrCount * 100.0) / attCount).roundToInt() else 0
            UpscSubjectWeightageEntry(
                subjectId = sub.id,
                subjectName = sub.name,
                paperTarget = sub.paper,
                totalQuestions = qCount,
                sharePercent = sharePct,
                attemptedQuestions = attCount,
                correctQuestions = corrCount,
                accuracyPercent = accPct
            )
        }.sortedWith(compareByDescending<UpscSubjectWeightageEntry> { it.totalQuestions }.thenBy { it.subjectName })

        val gsByYear = mutableMapOf<Int, Int>()
        val csatByYear = mutableMapOf<Int, Int>()
        for (item in distinctItems) {
            val yr = item.year ?: continue
            if (item.paperTarget == UpscPaperTarget.CSAT_PAPER_II) {
                csatByYear[yr] = (csatByYear[yr] ?: 0) + 1
            } else {
                gsByYear[yr] = (gsByYear[yr] ?: 0) + 1
            }
        }
        val allYears = (gsByYear.keys + csatByYear.keys).sorted()
        val yearlyTrends = allYears.map { yr ->
            val gs = gsByYear[yr] ?: 0
            val csat = csatByYear[yr] ?: 0
            UpscYearTrendEntry(
                year = yr,
                gsCount = gs,
                csatCount = csat,
                totalCount = gs + csat
            )
        }

        val tokenToQuestionKeys = mutableMapOf<String, LinkedHashSet<String>>()
        val tokenSamplePreview = mutableMapOf<String, String>()
        for (item in distinctItems) {
            val tokens = tokenizeConceptWords("${item.question.question} ${item.question.explanation.orEmpty()}")
            val preview = item.question.question.replace(Regex("""\s+"""), " ").trim().take(90)
            for (token in tokens) {
                if (token.all { it.isDigit() }) continue
                val set = tokenToQuestionKeys.getOrPut(token) { LinkedHashSet() }
                if (set.add(item.questionKey) && token !in tokenSamplePreview) {
                    tokenSamplePreview[token] = preview
                }
            }
        }

        val repeatConcepts = tokenToQuestionKeys.entries
            .filter { it.value.size >= 2 }
            .sortedWith(compareByDescending<Map.Entry<String, LinkedHashSet<String>>> { it.value.size }.thenBy { it.key })
            .take(12)
            .map { entry ->
                UpscRepeatConceptEntry(
                    concept = entry.key,
                    frequency = entry.value.size,
                    questionKeys = entry.value.toList(),
                    sampleQuestionPreview = tokenSamplePreview[entry.key].orEmpty()
                )
            }

        val allSecondThoughts = profileState.secondThoughtsByAttemptKey.values.flatten()
        val secondThoughtSummary = computeSecondThoughtSummary(allSecondThoughts)

        return UpscPrelimsAnalyticsSummary(
            totalIndexedQuestions = totalIndexed,
            pyqQuestionsCount = pyqQuestionsCount,
            subjectWeightage = subjectWeightage,
            yearlyTrends = yearlyTrends,
            repeatConcepts = repeatConcepts,
            secondThoughtSummary = secondThoughtSummary
        )
    }

    fun buildDueAgainQueue(
        papers: List<QuestionPaper>,
        attempts: List<AttemptEntity>,
        profileState: UpscProfileState
    ): List<UpscDueAgainItem> {
        val paperMap = papers.associateBy { it.id }
        val latestWrongAtByKey = mutableMapOf<String, Long>()
        for (attempt in attempts) {
            if (!attempt.isSubmitted) continue
            val paper = paperMap[attempt.paperId] ?: continue
            val ansMap = attempt.getAnswersMap()
            val attTime = attempt.submittedAt ?: attempt.createdAt
            for (q in paper.questions) {
                val userAns = ansMap[q.num]
                if (userAns.isNullOrBlank() || q.isNeutralized) continue
                if (!AnswerKeyMatcher.areKeysEquivalent(userAns, q.correctAnswer)) {
                    val qKey = buildQuestionKey(q.question)
                    val prev = latestWrongAtByKey[qKey]
                    if (prev == null || attTime > prev) {
                        latestWrongAtByKey[qKey] = attTime
                    }
                }
            }
        }

        val items = extractPyqItems(papers, profileState, onlyExplicitPyqPapers = false)
            .distinctBy { it.questionKey }

        val queue = mutableListOf<UpscDueAgainItem>()
        for (item in items) {
            val wrongAt = latestWrongAtByKey[item.questionKey]
            val isUnresolvedMistake = wrongAt != null && item.questionKey !in profileState.resolvedMistakeKeys
            val isBookmarked = item.questionKey in profileState.bookmarkedQuestionKeys
            if (!isUnresolvedMistake && !isBookmarked) continue

            val reason = when {
                isUnresolvedMistake && isBookmarked -> UpscDueAgainReason.BOTH
                isUnresolvedMistake -> UpscDueAgainReason.UNRESOLVED_MISTAKE
                else -> UpscDueAgainReason.BOOKMARKED
            }
            queue.add(
                UpscDueAgainItem(
                    paperId = item.paperId,
                    paperTitle = item.paperTitle,
                    question = item.question,
                    questionKey = item.questionKey,
                    paperTarget = item.paperTarget,
                    subjectId = item.subjectId,
                    subjectName = item.subjectName,
                    year = item.year,
                    reason = reason,
                    lastWrongAttemptAt = wrongAt,
                    isBookmarked = isBookmarked,
                    isUnresolvedMistake = isUnresolvedMistake
                )
            )
        }

        return queue.sortedWith(
            compareBy<UpscDueAgainItem> { it.reason.ordinal }
                .thenByDescending { it.lastWrongAttemptAt ?: 0L }
                .thenBy { it.paperTitle }
        )
    }

    fun assembleDueAgainPaper(
        items: List<UpscDueAgainItem>,
        preferredPaper: UpscPaperTarget = UpscPaperTarget.GS_PAPER_I,
        maxQuestions: Int = 25,
        folderId: String = "default"
    ): QuestionPaper {
        val selectedItems = items.take(maxQuestions.coerceAtLeast(1))
        val gsCount = selectedItems.count { it.paperTarget == UpscPaperTarget.GS_PAPER_I }
        val csatCount = selectedItems.count { it.paperTarget == UpscPaperTarget.CSAT_PAPER_II }
        val resolvedTarget = when {
            csatCount > gsCount -> UpscPaperTarget.CSAT_PAPER_II
            gsCount > csatCount -> UpscPaperTarget.GS_PAPER_I
            else -> preferredPaper
        }
        val scheme = if (resolvedTarget == UpscPaperTarget.CSAT_PAPER_II) {
            MarkingScheme.UPSC_CSAT_II
        } else {
            MarkingScheme.UPSC_GS_I
        }
        val questions = selectedItems.mapIndexed { idx, item ->
            item.question.copy(num = idx + 1)
        }
        val duration = (questions.size * 2).coerceIn(10, 180)
        return QuestionPaper(
            id = 0L,
            metadata = PaperMetadata(
                id = "upsc-due-again-${System.currentTimeMillis()}",
                title = "UPSC Due Again Drill (${questions.size} Qs)",
                subject = resolvedTarget.label,
                topic = "Due Again Revision",
                setNumber = "UPSC-DUE",
                exam = "UPSC CSE Prelims",
                folderId = folderId,
                manualCategory = "Revision",
                durationMinutes = duration,
                positiveMarks = scheme.positiveFraction().toDouble(),
                negativeMarks = scheme.negativeFraction().toDouble(),
                unattendedMarks = 0.0,
                markingScheme = scheme.code,
                createdAt = System.currentTimeMillis()
            ),
            questions = questions
        )
    }

    private fun tokenizeConceptWords(text: String): Set<String> {
        return text.lowercase(Locale.ROOT)
            .split(Regex("""[^a-z0-9\u0900-\u097f]+"""))
            .asSequence()
            .filter { it.length >= 4 && it !in STOP_WORDS }
            .toSet()
    }
}

