package com.example.util

import com.example.data.StudyNoteEntity
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgeLayerOrder
import com.example.model.KnowledgeTransformAction
import com.example.model.QuestionPaper

internal object StudyNoteTransformsAndAppend {

    private data class CompiledActiveRecallItem(
        val prompt: String,
        val recallAnswer: String,
        val keyTakeaway: String,
        val formula: String,
        val source: String,
        val topic: String
    )

    fun applyTransform(rawText: String, action: KnowledgeTransformAction): String {
        val cleanedBase = StudyNoteBlockParser.normalizeDelimiters(rawText)
        if (cleanedBase.isBlank()) return ""

        return when (action) {
            KnowledgeTransformAction.STRIP_AI_CHATTER -> stripAiChatter(cleanedBase)
            KnowledgeTransformAction.FIX_BACKWARDS_CHATGPT -> fixBackwardsChatGpt(cleanedBase)
            KnowledgeTransformAction.SWAP_LEAD_DETAIL -> swapLeadDetail(cleanedBase)
            KnowledgeTransformAction.MERGE_NESTED_BULLETS -> mergeNestedBullets(cleanedBase)
            KnowledgeTransformAction.SPLIT_SEMICOLONS -> splitSemicolons(cleanedBase)
        }
    }

    fun buildWeakAreaNoteContent(
        paper: QuestionPaper,
        incorrectNums: Set<Int>,
        unattendedNums: Set<Int>,
        answers: Map<Int, String>,
        rollNumber: String? = null,
        bookletNumber: String? = null,
        bookletCode: String? = null,
        attemptId: Long? = null,
        attemptTimestamp: Long? = null,
        score: Double? = null,
        totalMarks: Double? = null
    ): String {
        val targetQuestions = paper.questions.filter {
            it.num in incorrectNums || it.num in unattendedNums
        }
        if (targetQuestions.isEmpty()) {
            return "## ${paper.metadata.title}\n> All Questions Mastered: No incorrect or skipped items in this test attempt."
        }

        val resolvedRoll = rollNumber?.takeIf { it.isNotBlank() }
            ?: paper.metadata.rollNumber.takeIf { it.isNotBlank() }
            ?: "UNASSIGNED"
        val resolvedBooklet = bookletNumber?.takeIf { it.isNotBlank() }
            ?: paper.metadata.bookletNumber.takeIf { it.isNotBlank() }
            ?: "0000001"
        val resolvedCode = bookletCode?.takeIf { it.isNotBlank() }
            ?: paper.metadata.setNumber.takeIf { it.isNotBlank() }
            ?: "Set A"

        val dateStamp = if (attemptTimestamp != null && attemptTimestamp > 0L) {
            java.text.SimpleDateFormat("MMM dd, yyyy • HH:mm", java.util.Locale.US).format(java.util.Date(attemptTimestamp))
        } else {
            java.text.SimpleDateFormat("MMM dd, yyyy • HH:mm", java.util.Locale.US).format(java.util.Date())
        }

        val attemptLabel = if (attemptId != null && attemptId > 0L) " • Attempt #$attemptId" else ""
        val scoreLabel = if (score != null) {
            val maxStr = if (totalMarks != null && totalMarks > 0.0) String.format(java.util.Locale.US, " / %.2f", totalMarks) else ""
            " • Score: " + String.format(java.util.Locale.US, "%.2f", score) + maxStr
        } else ""

        return buildString {
            appendLine("## Weak-Area Remediation: ${paper.metadata.title}")
            appendLine("> **Review Identification:** Roll No: `$resolvedRoll` • Booklet No: `$resolvedBooklet` • Series: `$resolvedCode`$attemptLabel • Evaluated: $dateStamp")
            appendLine("> **Diagnostic Summary:** ${incorrectNums.size} Incorrect • ${unattendedNums.size} Skipped • Subject: ${paper.metadata.subject}$scoreLabel")
            appendLine()

            var seq = 1
            targetQuestions.forEach { q ->
                val markedAns = answers[q.num]?.trim().orEmpty()
                val statusTag = if (q.num in incorrectNums) {
                    val markedDisplay = if (markedAns.isNotBlank()) "Candidate Marked: $markedAns" else "Incorrect"
                    "Incorrect ($markedDisplay)"
                } else {
                    "Skipped"
                }
                val correctLetters = AnswerKeyMatcher.parseSelectedLetters(q.correctAnswer)
                val correctAnsSummary = if (correctLetters.isNotEmpty()) {
                    correctLetters.joinToString("; ") { letter ->
                        val optText = q.options[letter].trim()
                        if (optText.isNotBlank()) "($letter) $optText" else letter
                    }
                } else ""

                val cleanStem = q.question.replace(Regex("""\s+"""), " ").trim()
                val nonBlankOptions = q.options.asList.filter { it.second.isNotBlank() }
                val inferredType = when {
                    AnswerKeyMatcher.isMultiSelect(q) -> "Multiple-Select (MSQ)"
                    !q.questionType.isNullOrBlank() -> q.questionType
                    else -> StudyNoteBlockParser.inferQuestionTypeLabel(cleanStem, nonBlankOptions, q.formula.orEmpty())
                }

                appendLine("${seq++}. **Q${q.num}: $cleanStem**")
                appendLine("  - Question Type: $inferredType")
                appendLine("  - Status: $statusTag")
                nonBlankOptions.forEach { (optLetter, optText) ->
                    val cleanOpt = optText.replace(Regex("""\s+"""), " ").trim()
                    appendLine("  - ($optLetter) $cleanOpt")
                }
                if (correctAnsSummary.isNotBlank()) {
                    appendLine("  - Correct Answer: $correctAnsSummary")
                }
                if (!q.formula.isNullOrBlank()) {
                    appendLine("  - Formula: ${q.formula.trim()}")
                }
                if (!q.explanation.isNullOrBlank()) {
                    val cleanExp = q.explanation.replace(Regex("""\s+"""), " ").trim()
                    appendLine("  - Key Takeaway: $cleanExp")
                }
                appendLine()
            }
        }.trim()
    }

    fun compileSubjectActiveRecallSet(
        subjectName: String,
        papers: List<QuestionPaper>,
        existingNotes: List<StudyNoteEntity>,
        courseOrFolderTitle: String? = null
    ): String {
        val cleanSubject = subjectName.trim().ifBlank { courseOrFolderTitle?.trim().orEmpty() }.ifBlank { "General Studies" }
        val dateStamp = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US).format(java.util.Date())

        val deduplicatedCards = mutableListOf<CompiledActiveRecallItem>()
        val seenConceptKeys = mutableSetOf<String>()

        fun normalizeKey(text: String): String {
            return text.lowercase()
                .replace(Regex("""[^a-z0-9]"""), "")
                .take(60)
        }

        papers.forEach { paper ->
            paper.questions.forEach { q ->
                val cleanStem = q.question.replace(Regex("""\s+"""), " ").trim()
                if (cleanStem.isBlank()) return@forEach
                val key = normalizeKey(cleanStem)
                if (key.length >= 6 && !seenConceptKeys.add(key)) {
                    return@forEach
                }

                val correctLetters = AnswerKeyMatcher.parseSelectedLetters(q.correctAnswer)
                val takeaway = q.explanation?.trim().orEmpty()
                val formula = q.formula?.trim().orEmpty()
                val ansLine = if (correctLetters.isNotEmpty()) {
                    correctLetters.joinToString("; ") { letter ->
                        val optText = q.options[letter].trim()
                        if (optText.isNotBlank()) "($letter) $optText" else letter
                    }
                } else ""

                deduplicatedCards.add(
                    CompiledActiveRecallItem(
                        prompt = cleanStem,
                        recallAnswer = ansLine,
                        keyTakeaway = takeaway,
                        formula = formula,
                        source = "${paper.metadata.title.take(30)} • Q${q.num}",
                        topic = paper.metadata.topic.takeIf { it.isNotBlank() } ?: cleanSubject
                    )
                )
            }
        }

        existingNotes.forEach { note ->
            val parsedBlocks = StudyNoteBlockParser.parseBlocks(note.rawContent, note.parsedFormatRule())
            parsedBlocks.forEach { block ->
                when (block) {
                    is StudyNoteBlock.OneLiner -> {
                        val key = normalizeKey(block.leadTerm)
                        if (key.length >= 4 && seenConceptKeys.add(key)) {
                            deduplicatedCards.add(
                                CompiledActiveRecallItem(
                                    prompt = block.leadTerm,
                                    recallAnswer = block.detail,
                                    keyTakeaway = "",
                                    formula = "",
                                    source = note.title.take(30),
                                    topic = note.subject.ifBlank { cleanSubject }
                                )
                            )
                        }
                    }
                    is StudyNoteBlock.MultiLinerCard -> {
                        val key = normalizeKey(block.title)
                        if (key.length >= 6 && seenConceptKeys.add(key)) {
                            deduplicatedCards.add(
                                CompiledActiveRecallItem(
                                    prompt = block.title,
                                    recallAnswer = block.correctAnswer.ifBlank { block.paragraphs.firstOrNull().orEmpty() },
                                    keyTakeaway = block.keyTakeaway,
                                    formula = block.formula,
                                    source = note.title.take(30),
                                    topic = note.subject.ifBlank { cleanSubject }
                                )
                            )
                        }
                    }
                    else -> Unit
                }
            }
        }

        if (deduplicatedCards.isEmpty()) {
            return "## Master Active Recall: $cleanSubject\n> Compiled Course Study Set • Generated on $dateStamp\n> No question items or study notes found for this subject."
        }

        return buildString {
            appendLine("## Master Active Recall: $cleanSubject")
            appendLine("> **Course Compilation:** Compiled from ${papers.size} Question Sets and ${existingNotes.size} Study Notes")
            appendLine("> **Total Active Recall Cards:** ${deduplicatedCards.size} unique high-yield cards (deduplicated) • Compiled on $dateStamp")
            appendLine()

            val byTopic = deduplicatedCards.groupBy { it.topic.ifBlank { cleanSubject } }
            var cardSeq = 1

            byTopic.forEach { (topicName, items) ->
                appendLine("### Topic: $topicName")
                appendLine()
                items.forEach { card ->
                    appendLine("${cardSeq++}. **${card.prompt}**")
                    if (card.recallAnswer.isNotBlank()) {
                        appendLine("  - Correct Answer: ${card.recallAnswer}")
                    }
                    if (card.formula.isNotBlank()) {
                        appendLine("  - Formula: ${card.formula}")
                    }
                    if (card.keyTakeaway.isNotBlank()) {
                        appendLine("  - Key Takeaway: ${card.keyTakeaway}")
                    }
                    if (card.source.isNotBlank()) {
                        appendLine("  - Source Material: ${card.source}")
                    }
                    appendLine()
                }
            }
        }.trim()
    }

    fun convertNoteBlocksToMcqDraft(note: StudyNoteEntity): String {
        val blocks = StudyNoteBlockParser.parseBlocks(note.rawContent, note.parsedFormatRule())
        val starred = note.getBookmarkedIndices()
        val candidates = blocks.filter {
            (it is StudyNoteBlock.OneLiner && it.leadTerm.isNotBlank() && it.detail.isNotBlank()) ||
                (it is StudyNoteBlock.MultiLinerCard && it.title.isNotBlank() &&
                    (it.paragraphs.isNotEmpty() || it.nestedBullets.isNotEmpty() || it.correctAnswer.isNotBlank() || it.keyTakeaway.isNotBlank()))
        }
        val selected = if (starred.isNotEmpty()) {
            val onlyStarred = candidates.filter { it.blockIndex in starred }
            if (onlyStarred.isNotEmpty()) onlyStarred else candidates
        } else {
            candidates
        }

        if (selected.isEmpty()) return ""

        val poolAnswers = selected.mapNotNull { blk ->
            when (blk) {
                is StudyNoteBlock.OneLiner -> blk.detail.take(90).trim().takeIf { it.isNotBlank() }
                is StudyNoteBlock.MultiLinerCard -> blk.correctAnswer.take(90).trim().takeIf { it.isNotBlank() }
                    ?: blk.paragraphs.firstOrNull()?.take(90)?.trim()
                    ?: blk.nestedBullets.firstOrNull()?.second?.take(90)?.trim()
                else -> null
            }
        }.distinct()

        return buildString {
            appendLine("TITLE: ${note.title} — Rapid Practice Set")
            appendLine("SUBJECT: ${note.subject.ifBlank { "General Revision" }}")
            appendLine()
            selected.take(25).forEachIndexed { idx, blk ->
                val qNum = idx + 1
                if (blk is StudyNoteBlock.MultiLinerCard && blk.isQuestionCard && blk.optionsList.size >= 2 && blk.correctAnswer.isNotBlank()) {
                    val extractedLetters = Regex("""\(([A-E])\)""")
                        .findAll(blk.correctAnswer.uppercase())
                        .map { it.groupValues[1] }
                        .distinct()
                        .sorted()
                        .toList()
                    val ansKey = when {
                        extractedLetters.isNotEmpty() -> extractedLetters.joinToString(",")
                        else -> AnswerKeyMatcher.normalizeKey(blk.correctAnswer).ifBlank { "A" }
                    }
                    val msqTag = if (AnswerKeyMatcher.isExplicitMsqType(blk.questionType) || extractedLetters.size >= 2) "[MSQ] " else ""
                    appendLine("Q$qNum. $msqTag${blk.title}")
                    blk.optionsList.forEach { (l, txt) -> appendLine("($l) $txt") }
                    appendLine("Correct Answer: $ansKey")
                    val expText = blk.keyTakeaway.ifBlank { blk.correctAnswer }
                    appendLine("Explanation: $expText")
                    appendLine()
                } else {
                    val (prompt, correct, explanation) = when (blk) {
                        is StudyNoteBlock.OneLiner -> Triple(
                            "Which of the following accurately describes \"${blk.leadTerm}\"?",
                            blk.detail,
                            "${blk.leadTerm}: ${blk.detail}"
                        )
                        is StudyNoteBlock.MultiLinerCard -> {
                            val mainDetail = blk.correctAnswer.takeIf { it.isNotBlank() }
                                ?: blk.paragraphs.firstOrNull()
                                ?: blk.nestedBullets.firstOrNull()?.second
                                ?: blk.title
                            val fullExp = (listOfNotNull(
                                blk.correctAnswer.takeIf { it.isNotBlank() },
                                blk.keyTakeaway.takeIf { it.isNotBlank() }
                            ) + blk.paragraphs + blk.nestedBullets.map { it.second }).joinToString(" | ")
                            Triple(
                                if (blk.isQuestionCard) blk.title else "With reference to \"${blk.title}\", identify the accurate statement:",
                                mainDetail.take(140),
                                fullExp
                            )
                        }
                        else -> Triple("", "", "")
                    }
                    if (prompt.isNotBlank() && correct.isNotBlank()) {
                        val distractors = poolAnswers.filter { !it.equals(correct, ignoreCase = true) }.take(3).toMutableList()
                        while (distractors.size < 3) {
                            distractors.add(
                                when (distractors.size) {
                                    0 -> "None of the statements listed above"
                                    1 -> "Applies exclusively under reversed conditions"
                                    else -> "Not associated with this concept"
                                }
                            )
                        }
                        appendLine("Q$qNum. $prompt")
                        appendLine("(A) $correct")
                        appendLine("(B) ${distractors[0]}")
                        appendLine("(C) ${distractors[1]}")
                        appendLine("(D) ${distractors[2]}")
                        appendLine("Correct Answer: A")
                        appendLine("Explanation: $explanation")
                        appendLine()
                    }
                }
            }
        }.trim()
    }

    private fun stripAiChatter(text: String): String {
        val lines = text.lines()
        val dropPrefixes = listOf(
            "sure!", "sure,", "certainly!", "of course!", "here is", "here are", "below is",
            "let me know", "hope this helps", "would you like", "feel free to", "i can also"
        )
        val filtered = lines.filterIndexed { index, raw ->
            val t = raw.trim()
            if (t.startsWith("```")) return@filterIndexed false
            val isEdge = index < 3 || index >= lines.size - 3
            val lower = t.lowercase()
            !(isEdge && dropPrefixes.any { lower.startsWith(it) })
        }
        return filtered.joinToString("\n").trim()
    }

    private fun fixBackwardsChatGpt(text: String): String {
        val cleaned = stripAiChatter(text)
        val out = mutableListOf<String>()
        val lines = cleaned.lines()
        for (raw in lines) {
            val indent = raw.takeWhile { it == ' ' || it == '\t' }
            val t = raw.trim()
            if (t.isEmpty()) {
                out.add("")
                continue
            }
            val listPrefixMatch = Regex("""^((?:\d+[.)]|[-*•‣▪])\s+)(.+)$""").find(t)
            val prefix = listPrefixMatch?.groupValues?.get(1).orEmpty()
            val body = listPrefixMatch?.groupValues?.get(2) ?: t

            val normalizedPrefix = if (prefix.isNotBlank() && !prefix.first().isDigit()) "- " else prefix
            val (lead, detail, hasRecallTarget) = StudyNoteBlockParser.splitLeadAndDetailHasRecall(body, KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST)
            if (hasRecallTarget && lead.isNotBlank() && detail.isNotBlank()) {
                out.add("$indent$normalizedPrefix**$lead** -> $detail")
            } else {
                out.add("$indent$normalizedPrefix$body")
            }
        }
        return out.joinToString("\n").trim()
    }

    private fun swapLeadDetail(text: String): String {
        return text.lines().joinToString("\n") { raw ->
            val indent = raw.takeWhile { it == ' ' || it == '\t' }
            val t = raw.trim()
            val listPrefixMatch = Regex("""^((?:\d+[.)]|[-*•‣▪])\s+)(.+)$""").find(t)
            val prefix = listPrefixMatch?.groupValues?.get(1).orEmpty()
            val body = listPrefixMatch?.groupValues?.get(2) ?: t
            val pair = StudyNoteBlockParser.splitDirectKeyValuePair(body, KnowledgeLayerOrder.TERM_FIRST)
            if (pair != null && pair.first.isNotBlank() && pair.second.isNotBlank()) {
                "$indent$prefix**${pair.second}** -> ${pair.first}"
            } else {
                raw
            }
        }
    }

    private fun mergeNestedBullets(text: String): String {
        val lines = text.lines()
        val out = mutableListOf<String>()
        var insideNumberedCard = false
        for (raw in lines) {
            val t = raw.trim()
            if (t.isEmpty()) {
                insideNumberedCard = false
                out.add("")
                continue
            }
            when {
                t.startsWith("#") || t.startsWith(">") || t.startsWith("|") -> {
                    insideNumberedCard = false
                    out.add(t)
                }
                Regex("""^\d+[.)]\s+.+""").matches(t) -> {
                    insideNumberedCard = true
                    out.add(t)
                }
                insideNumberedCard && Regex("""^[-*•‣▪]\s+.+""").matches(t) -> {
                    out.add("  - ${t.drop(1).trim()}")
                }
                insideNumberedCard && raw.startsWith("  ") -> {
                    out.add(raw)
                }
                insideNumberedCard && !t.contains("->") -> {
                    out.add("  - $t")
                }
                else -> {
                    insideNumberedCard = false
                    out.add(t)
                }
            }
        }
        return out.joinToString("\n").trim()
    }

    private fun splitSemicolons(text: String): String {
        val out = mutableListOf<String>()
        for (raw in text.lines()) {
            val t = raw.trim()
            if (t.contains(";") && !t.startsWith("|")) {
                val listPrefixMatch = Regex("""^((?:\d+[.)]|[-*•‣▪])\s+)(.+)$""").find(t)
                val prefix = listPrefixMatch?.groupValues?.get(1) ?: "1. "
                val body = listPrefixMatch?.groupValues?.get(2) ?: t
                val parts = body.split(";").map { it.trim() }.filter { it.isNotBlank() }
                if (parts.size >= 2) {
                    val splitFirst = StudyNoteBlockParser.splitDirectKeyValuePair(parts.first(), KnowledgeLayerOrder.AUTO_DETECT)
                    if (splitFirst != null) {
                        out.add("$prefix**${splitFirst.first}** -> ${splitFirst.second}")
                    } else {
                        out.add("$prefix${parts.first()}")
                    }
                    parts.drop(1).forEach { sub ->
                        out.add("  - $sub")
                    }
                } else {
                    out.add(raw)
                }
            } else {
                out.add(raw)
            }
        }
        return out.joinToString("\n").trim()
    }

    private fun normalizeUnitSignature(block: StudyNoteBlock): String {
        val raw = when (block) {
            is StudyNoteBlock.OneLiner -> "${block.leadTerm} ${block.detail}"
            is StudyNoteBlock.MultiLinerCard -> block.title
            else -> ""
        }
        return raw.lowercase()
            .replace(Regex("""^(?:q\s*\d+|\d+)\s*[:.)\-]\s*"""), "")
            .replace(Regex("""[^a-z0-9\p{L}\p{N}]+"""), " ")
            .trim()
    }

    fun prepareAppendedContent(
        existingRaw: String,
        newRaw: String,
        rule: KnowledgeFormatRule = KnowledgeFormatRule(),
        skipDuplicates: Boolean = true
    ): StudyNoteParser.KnowledgeAppendPreview {
        val trimmedExisting = existingRaw.trimEnd()
        val trimmedNew = StudyNoteBlockParser.normalizeDelimiters(newRaw).trim()
        val existingBlocks = StudyNoteBlockParser.parseBlocks(trimmedExisting, rule)
        val existingUnits = existingBlocks.filter { it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard }

        if (trimmedNew.isBlank()) {
            return StudyNoteParser.KnowledgeAppendPreview(
                combinedContent = existingRaw,
                appendSegment = "",
                existingUnitCount = existingUnits.size,
                parsedNewUnitCount = 0,
                addedUnitCount = 0,
                skippedDuplicatesCount = 0,
                structuralBlocksCount = 0
            )
        }

        val existingKeys = existingUnits.map { normalizeUnitSignature(it) }.filter { it.isNotBlank() }.toMutableSet()
        val candidateBlocks = StudyNoteBlockParser.parseBlocks(trimmedNew, rule)
        val candidateUnits = candidateBlocks.filter { it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard }
        val structuralBlocks = candidateBlocks.count {
            it is StudyNoteBlock.Heading || it is StudyNoteBlock.Table || it is StudyNoteBlock.Callout || it is StudyNoteBlock.Paragraph
        }

        var addedUnits = 0
        var skippedDuplicates = 0
        val keptText = if (!skipDuplicates || existingKeys.isEmpty() || candidateUnits.isEmpty()) {
            candidateUnits.forEach { u ->
                val sig = normalizeUnitSignature(u)
                if (sig.isNotBlank()) existingKeys.add(sig)
            }
            addedUnits = candidateUnits.size
            trimmedNew
        } else {
            val lines = trimmedNew.lines()
            val keptChunks = mutableListOf<String>()
            val currentChunk = mutableListOf<String>()

            fun flushChunk() {
                if (currentChunk.isEmpty()) return
                val chunkText = currentChunk.joinToString("\n").trim()
                currentChunk.clear()
                if (chunkText.isBlank()) return
                val chunkBlocks = StudyNoteBlockParser.parseBlocks(chunkText, rule)
                val chunkUnits = chunkBlocks.filter { it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard }
                if (chunkUnits.isEmpty()) {
                    keptChunks.add(chunkText)
                    return
                }
                val unit = chunkUnits.first()
                val sig = normalizeUnitSignature(unit)
                if (sig.isNotBlank() && sig in existingKeys) {
                    skippedDuplicates++
                } else {
                    if (sig.isNotBlank()) existingKeys.add(sig)
                    addedUnits += chunkUnits.size
                    keptChunks.add(chunkText)
                }
            }

            for (rawLine in lines) {
                val t = rawLine.trim()
                val indent = rawLine.indexOfFirst { !it.isWhitespace() }.let { if (it == -1) 0 else it }
                val startsNewTopLevelItem = indent <= 1 && (
                    // [DEPRECATED 2026-11-30] Reason: Support glued ##Heading boundaries during append splitting. Restore if: strict space required.
                    // Regex("""^(?:#{1,4})\s+""").containsMatchIn(t) ||
                    StudyNoteBlockParser.matchMarkdownHeading(t) != null ||
                    Regex("""^(?:Q\d*|Question)\s*[:.\-]\s+""", RegexOption.IGNORE_CASE).containsMatchIn(t) ||
                    Regex("""^(?:\d{1,4}[.)]|[-*•‣▪])\s+""").containsMatchIn(t) ||
                    StudyNoteBlockParser.hasDirectKeyValue(t, rule.layerOrder)
                )
                if (startsNewTopLevelItem && currentChunk.isNotEmpty()) {
                    flushChunk()
                }
                currentChunk.add(rawLine)
            }
            flushChunk()
            keptChunks.joinToString("\n\n").trim()
        }

        var nextNumber = existingUnits.size + 1
        val finalAppendSegment = if (keptText.isBlank()) {
            ""
        } else {
            keptText.lines().joinToString("\n") { line ->
                val indent = line.indexOfFirst { !it.isWhitespace() }.let { if (it == -1) 0 else it }
                if (indent <= 1) {
                    val numMatch = Regex("""^(\s*)(\d{1,4})([.)]\s+.+)$""").find(line)
                    val qMatch = Regex("""^(\s*)Q(\d+)(\s*[:.\-]\s+.+)$""", RegexOption.IGNORE_CASE).find(line)
                    when {
                        qMatch != null -> {
                            val n = nextNumber++
                            "${qMatch.groupValues[1]}Q$n${qMatch.groupValues[3]}"
                        }
                        numMatch != null -> {
                            val n = nextNumber++
                            "${numMatch.groupValues[1]}$n${numMatch.groupValues[3]}"
                        }
                        else -> line
                    }
                } else {
                    line
                }
            }
        }

        val combined = when {
            finalAppendSegment.isBlank() -> existingRaw
            trimmedExisting.isBlank() -> finalAppendSegment
            else -> "$trimmedExisting\n\n$finalAppendSegment"
        }

        return StudyNoteParser.KnowledgeAppendPreview(
            combinedContent = combined,
            appendSegment = finalAppendSegment,
            existingUnitCount = existingUnits.size,
            parsedNewUnitCount = candidateUnits.size,
            addedUnitCount = addedUnits,
            skippedDuplicatesCount = skippedDuplicates,
            structuralBlocksCount = structuralBlocks
        )
    }
}
