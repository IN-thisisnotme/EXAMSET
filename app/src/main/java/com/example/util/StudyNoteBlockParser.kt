package com.example.util

import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgeLayerOrder

internal object StudyNoteBlockParser {

    private data class SplitPairResult(
        val lead: String,
        val detail: String,
        val hasRecallTarget: Boolean,
        val isReversed: Boolean = false
    )

    private val structuralLabelRegex = Regex(
        """^(?:Introduction|Background|Historical Background|Context|Overview|Definition|Meaning|Concept|Objectives?|Features?|Characteristics|Principles?|Scope|Structure|Architecture|Framework|Institutional Framework|Institutional Mechanism|Constitutional Provisions?|Statutory Basis|Legal Framework|National Level|State Level|District Level|Local Level|Role of [^:]+|Functions?|Powers?|Methodology|Mechanism|Components?|Dimensions?|Impact|Significance|Importance|Applications?|Advantages?|Benefits?|Limitations?|Challenges?|Issues?|Gaps?|Criticism|Critical Appraisal|Critical Evaluation|Evaluation|Analysis|Conclusion|Way Forward|Recommendations?|Key Takeaways?|Summary|Examples?)(?:\s*/\s*(?:Introduction|Background|Overview|Significance|Importance|Advantages?|Benefits?|Limitations?|Challenges?|Issues?|Criticism|Evaluation|Analysis|Conclusion|Way Forward|Recommendations?|Key Takeaways?|Summary|Examples?))?$""",
        RegexOption.IGNORE_CASE
    )

    fun detectSourceHint(rawText: String): String {
        val sample = rawText.take(800).lowercase()
        return when {
            "|" in sample && "---" in sample -> "Structured Matrix"
            Regex("""^\s{2,}[-*•\d]""", RegexOption.MULTILINE).containsMatchIn(rawText) -> "Multi-Liner Hierarchy"
            Regex("""^\s*(?:\d+[.)]|[-*•])\s+""", RegexOption.MULTILINE).containsMatchIn(rawText) -> "One-Liners / Bullets"
            "## " in rawText || "**" in rawText -> "Markdown Knowledge"
            else -> "Knowledge Set"
        }
    }

    fun countOneLiners(rawText: String, rule: KnowledgeFormatRule = KnowledgeFormatRule()): Int {
        return parseBlocks(rawText, rule).count {
            it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard
        }
    }

    fun parseBlocks(rawText: String, rule: KnowledgeFormatRule = KnowledgeFormatRule()): List<StudyNoteBlock> {
        val normalized = normalizeDelimiters(rawText).trim()
        if (normalized.isEmpty()) return emptyList()

        val lines = normalized.lines()
        val blocks = mutableListOf<StudyNoteBlock>()
        var blockCounter = 0
        var factSeq = 1
        var i = 0

        while (i < lines.size) {
            val rawLine = lines[i]
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed == "---" || trimmed == "***" || trimmed.startsWith("```")) {
                i++
                continue
            }

            // 1. Markdown Headings (#, ##, ###) - supports optional whitespace when followed by letter (e.g. ##Governance)
            // [DEPRECATED 2026-11-30] Reason: Strict Regex("""^(#{1,4})\s+(.+)$""") left glued headings like ##Governance as raw paragraphs. Restore if: requiring mandatory whitespace after #.
            // val mdHeadingMatch = Regex("""^(#{1,4})\s+(.+)$""").find(trimmed)
            val mdHeading = matchMarkdownHeading(trimmed)
            if (mdHeading != null) {
                blocks.add(StudyNoteBlock.Heading(blockCounter++, mdHeading.first, mdHeading.second))
                i++
                continue
            }

            // 2. Standalone Section Headings (e.g. "TOPIC: ...", "PART A - ...")
            if (Regex("""^(?:TOPIC|SECTION|UNIT|CHAPTER|PART|MODULE)\s*[\dIVXA-Z]*\s*[:\-]\s*.+""", RegexOption.IGNORE_CASE).matches(trimmed) && trimmed.length <= 120) {
                blocks.add(StudyNoteBlock.Heading(blockCounter++, 2, cleanMarkdownDecorators(trimmed)))
                i++
                continue
            }

            // 3. Markdown Table block
            if (trimmed.startsWith("|") && trimmed.count { it == '|' } >= 2 && i + 1 < lines.size && lines[i + 1].trim().contains("|")) {
                val parsed = parseMarkdownTableBlock(lines, i)
                if (parsed != null) {
                    val (headers, rows, nextAfterTable) = parsed
                    blocks.add(
                        StudyNoteBlock.Table(
                            blockIndex = blockCounter++,
                            headers = headers,
                            rows = rows
                        )
                    )
                    i = nextAfterTable
                    continue
                }
            }

            // 4. Callout / Blockquote (> ...)
            if (trimmed.startsWith(">")) {
                val (label, body, nextAfterCallout) = parseCalloutBlock(lines, i)
                blocks.add(StudyNoteBlock.Callout(blockCounter++, label, body))
                i = nextAfterCallout
                continue
            }

            // 5. Q: / A: multi-line (and multi-paragraph) pair
            val qMatch = Regex("""^(?:Q(?:\d+)?|Question)\s*[:.\-]\s*(.+)$""", RegexOption.IGNORE_CASE).find(trimmed)
            if (qMatch != null) {
                val qText = cleanMarkdownDecorators(qMatch.groupValues[1])
                val paragraphs = mutableListOf<String>()
                val nested = mutableListOf<Pair<Int, String>>()
                val richSections = mutableListOf<StudyNoteCardSection>()
                var formula = ""
                var keyTakeaway = ""
                var inDashGroup = false
                var j = i + 1
                while (j < lines.size) {
                    val nextRaw = lines[j]
                    val nextTrim = nextRaw.trim()
                    if (nextTrim.isEmpty()) {
                        val nextNonEmptyIdx = findNextNonEmptyLine(lines, j + 1)
                        if (nextNonEmptyIdx == -1) break
                        val lookAhead = lines[nextNonEmptyIdx].trim()
                        if (isExplicitQaCardBoundary(lookAhead, leadingSpaces(lines[nextNonEmptyIdx]), rule.layerOrder)) break
                        j = nextNonEmptyIdx
                        continue
                    }
                    if (isExplicitQaCardBoundary(nextTrim, leadingSpaces(nextRaw), rule.layerOrder)) break

                    // Embedded Markdown Table inside Q&A answer
                    if (nextTrim.startsWith("|") && nextTrim.count { it == '|' } >= 2 && j + 1 < lines.size && lines[j + 1].trim().contains("|")) {
                        val parsedTable = parseMarkdownTableBlock(lines, j)
                        if (parsedTable != null) {
                            val (headers, rows, nextAfterTable) = parsedTable
                            richSections.add(StudyNoteCardSection.Table(headers, rows))
                            inDashGroup = false
                            j = nextAfterTable
                            continue
                        }
                    }

                    // Embedded Callout / Exam Tip (> ...) inside Q&A answer
                    if (nextTrim.startsWith(">")) {
                        val (label, body, nextAfterCallout) = parseCalloutBlock(lines, j)
                        richSections.add(StudyNoteCardSection.Callout(label, body))
                        inDashGroup = false
                        j = nextAfterCallout
                        continue
                    }

                    // Multi-line display math block $$...$$ or \[...\]
                    if (isDisplayMathStart(nextTrim)) {
                        val (mathBlock, nextAfterMath) = collectDisplayMathBlock(lines, j)
                        if (formula.isBlank()) formula = mathBlock else paragraphs.add(mathBlock)
                        richSections.add(StudyNoteCardSection.Formula(mathBlock))
                        inDashGroup = false
                        j = nextAfterMath
                        continue
                    }

                    val aMatch = Regex("""^(?:A(?:ns(?:wer)?)?|Explanation|Detail)\s*[:.\-]\s*(.+)$""", RegexOption.IGNORE_CASE).find(nextTrim)
                    val qaBulletMatch = Regex("""^([-*•‣▪])\s+(.+)$""").find(nextTrim)
                    if (aMatch != null) {
                        val ansText = aMatch.groupValues[1].trim()
                        val ansCallout = if (rule.includeCallouts) matchStandaloneCallout(ansText) else null
                        if (ansCallout != null) {
                            richSections.add(StudyNoteCardSection.Callout(ansCallout.first, ansCallout.second))
                        } else {
                            paragraphs.add(ansText)
                            richSections.add(StudyNoteCardSection.Paragraph(ansText))
                        }
                        inDashGroup = false
                    } else if (qaBulletMatch != null) {
                        val marker = qaBulletMatch.groupValues[1]
                        val bulletBody = qaBulletMatch.groupValues[2].trim()
                        val formulaBullet = Regex("""^(?:\*\*|__)?(?:Formula|Equation)(?:\*\*|__)?\s*[:\-]\s*(.+)$""", RegexOption.IGNORE_CASE).find(bulletBody)
                        if (formulaBullet != null && formula.isBlank()) {
                            val cleanF = cleanMarkdownDecorators(formulaBullet.groupValues[1])
                            formula = cleanF
                            richSections.add(StudyNoteCardSection.Formula(cleanF))
                        } else {
                            val rawIndent = leadingSpaces(nextRaw)
                            val bulletLevel = when {
                                marker == "-" && bulletBody.endsWith(":") -> {
                                    inDashGroup = true
                                    1
                                }
                                marker == "*" && inDashGroup && rawIndent == 0 -> 2
                                else -> {
                                    if (marker == "-") inDashGroup = false
                                    countIndentLevel(nextRaw)
                                }
                            }
                            nested.add(bulletLevel to bulletBody)
                            richSections.add(StudyNoteCardSection.Bullet(bulletLevel, bulletBody))
                        }
                    } else {
                        inDashGroup = false
                        val standaloneCallout = if (rule.includeCallouts) matchStandaloneCallout(nextTrim) else null
                        val standaloneHeaderOnlyCallout = if (rule.includeCallouts && standaloneCallout == null) {
                            matchStandaloneCalloutLabelOnly(nextTrim)
                        } else null

                        val keyTakeawayMatch = Regex("""^(?:\*\*|__)?(?:Key Takeaway|Takeaway)(?:\*\*|__)?\s*[:\-]\s*(.+)$""", RegexOption.IGNORE_CASE).find(nextTrim)
                        if (standaloneCallout != null) {
                            richSections.add(StudyNoteCardSection.Callout(standaloneCallout.first, standaloneCallout.second))
                        } else if (keyTakeawayMatch != null) {
                            keyTakeaway = appendSectionText(keyTakeaway, keyTakeawayMatch.groupValues[1].trim())
                        } else if (standaloneHeaderOnlyCallout != null && j + 1 < lines.size && lines[j + 1].trim().isNotEmpty() && !isExplicitQaCardBoundary(lines[j + 1].trim(), leadingSpaces(lines[j + 1]), rule.layerOrder)) {
                            val nextBody = lines[j + 1].trim()
                            richSections.add(StudyNoteCardSection.Callout(standaloneHeaderOnlyCallout, nextBody))
                            j += 2
                            continue
                        } else {
                            val colonSplit = extractColonHeadingOrLead(nextTrim, requireKnownForInlineBody = true)
                            val isNumberedLine = Regex("""^\d{1,4}[.)]\s+""").containsMatchIn(nextTrim)
                            if (colonSplit != null && colonSplit.isStandaloneHeading && !isNumberedLine) {
                                richSections.add(StudyNoteCardSection.Subheading(colonSplit.label))
                            } else if (looksLikeFormula(nextTrim) && formula.isBlank()) {
                                formula = nextTrim
                                richSections.add(StudyNoteCardSection.Formula(nextTrim))
                            } else {
                                paragraphs.add(nextTrim)
                                richSections.add(StudyNoteCardSection.Paragraph(nextTrim))
                            }
                        }
                    }
                    j++
                }
                if (paragraphs.isNotEmpty() || nested.isNotEmpty() || formula.isNotBlank() || keyTakeaway.isNotBlank() || richSections.isNotEmpty()) {
                    blocks.add(
                        StudyNoteBlock.MultiLinerCard(
                            blockIndex = blockCounter++,
                            displayIndex = "${factSeq++}",
                            title = qText,
                            badge = if (rule.collectionType == KnowledgeCollectionType.LONG_ANSWER) "Long Q&A" else "Q & A",
                            paragraphs = paragraphs,
                            nestedBullets = nested,
                            formula = formula,
                            isReversed = false,
                            keyTakeaway = keyTakeaway,
                            richSections = richSections
                        )
                    )
                    i = j
                    continue
                }
            }

            // 6. Numbered or top-level bulleted item (possibly followed by nested sub-bullets / multi-paragraph explanation)
            val listMatch = Regex("""^(?:(\d{1,4})[.)]|[-*•‣▪])\s+(.+)$""").find(trimmed)
            if (listMatch != null) {
                val baseIndent = leadingSpaces(rawLine)
                val explicitNum = listMatch.groupValues[1]
                val displayIdx = if (explicitNum.isNotBlank()) explicitNum else "$factSeq"
                factSeq++
                val content = listMatch.groupValues[2].trim()

                // Look ahead for indented sub-bullets, Formula/Example/Why lines, or multi-paragraph continuation lines
                val nestedBullets = mutableListOf<Pair<Int, String>>()
                val extraParagraphs = mutableListOf<String>()
                var formula = ""
                var parsedQuestionType = ""
                var parsedStatusTag = ""
                var parsedCandidateAnswer = ""
                val parsedOptions = mutableListOf<Pair<String, String>>()
                var parsedCorrectAnswer = ""
                var parsedKeyTakeaway = ""
                val richSectionsCollector = mutableListOf<StudyNoteCardSection>()
                var j = i + 1

                if (rule.preserveNestedBullets || rule.collectionType == KnowledgeCollectionType.LONG_ANSWER) {
                    while (j < lines.size) {
                        val subRaw = lines[j]
                        val subTrim = subRaw.trim()
                        if (subTrim.isEmpty()) {
                            val nextNonEmptyIdx = findNextNonEmptyLine(lines, j + 1)
                            if (nextNonEmptyIdx == -1) break
                            val lookRaw = lines[nextNonEmptyIdx]
                            val lookTrim = lookRaw.trim()
                            val lookIndent = leadingSpaces(lookRaw)
                            if (isStructuralBoundary(lookTrim)) break
                            val isNextSiblingList = lookIndent <= baseIndent &&
                                Regex("""^(?:\d{1,4}[.)]|[-*•‣▪])\s+""").containsMatchIn(lookTrim)
                            val isNextDirectKeyValue = lookIndent <= baseIndent &&
                                splitDirectKeyValue(lookTrim, rule.layerOrder) != null &&
                                extractColonHeadingOrLead(lookTrim, requireKnownForInlineBody = true) == null &&
                                matchStandaloneCallout(lookTrim) == null
                            if (isNextSiblingList || isNextDirectKeyValue) break

                            val isLongFormContinuation = lookIndent > baseIndent ||
                                isDisplayMathStart(lookTrim) ||
                                matchTagSubLine(lookTrim) != null ||
                                matchStandaloneCallout(lookTrim) != null ||
                                extractColonHeadingOrLead(lookTrim, requireKnownForInlineBody = true) != null ||
                                rule.collectionType == KnowledgeCollectionType.LONG_ANSWER ||
                                rule.collectionType == KnowledgeCollectionType.CONCEPT_CODEX
                            if (!isLongFormContinuation) break
                            j = nextNonEmptyIdx
                            continue
                        }
                        if (isStructuralBoundary(subTrim)) break

                        if (isDisplayMathStart(subTrim)) {
                            val (mathBlock, nextAfterMath) = collectDisplayMathBlock(lines, j)
                            if (formula.isBlank()) formula = mathBlock else extraParagraphs.add(mathBlock)
                            richSectionsCollector.add(StudyNoteCardSection.Formula(mathBlock))
                            j = nextAfterMath
                            continue
                        }

                        val subIndent = leadingSpaces(subRaw)
                        val isSubBullet = Regex("""^(?:[-*•‣▪◦]|\d+[.)]|[a-zA-Z][.)])\s+(.+)$""").find(subTrim)
                        val isIndentedMore = subIndent > baseIndent
                        val isTagSubLine = matchTagSubLine(subTrim)
                        val standaloneCallout = if (rule.includeCallouts && isSubBullet == null) matchStandaloneCallout(subTrim) else null

                        if (standaloneCallout != null) {
                            richSectionsCollector.add(StudyNoteCardSection.Callout(standaloneCallout.first, standaloneCallout.second))
                            j++
                        } else if (isIndentedMore && isSubBullet != null) {
                            val level = ((subIndent - baseIndent) / 2).coerceIn(1, 3)
                            val bulletRaw = isSubBullet.groupValues[1].trim()
                            val bulletTextClean = cleanMarkdownDecorators(bulletRaw)
                            val optMatch = Regex("""^\(([A-Ea-e])\)\s+(.+)$""").find(bulletTextClean)
                            val qMetaMatch = Regex("""^(Question Type|Type|Status|Correct Answer|Key Takeaway|Explanation|Solution|Formula|Equation)\s*:\s*(.+)$""", RegexOption.IGNORE_CASE).find(bulletTextClean)

                            when {
                                optMatch != null && level == 1 -> {
                                    parsedOptions.add(optMatch.groupValues[1].uppercase() to optMatch.groupValues[2].trim())
                                }
                                qMetaMatch != null -> {
                                    val key = qMetaMatch.groupValues[1].trim().lowercase()
                                    val rawBody = bulletRaw.substringAfter(":").trim()
                                    val cleanValue = qMetaMatch.groupValues[2].trim()
                                    when (key) {
                                        "type", "question type" -> parsedQuestionType = cleanValue
                                        "status" -> {
                                            parsedStatusTag = cleanValue
                                            val marked = Regex("""Marked\s+([A-Ea-e0-9\-]+)""", RegexOption.IGNORE_CASE).find(cleanValue)
                                            if (marked != null) {
                                                parsedCandidateAnswer = marked.groupValues[1].uppercase()
                                            }
                                        }
                                        "correct answer" -> parsedCorrectAnswer = cleanValue
                                        "key takeaway", "explanation", "solution" -> {
                                            parsedKeyTakeaway = appendSectionText(parsedKeyTakeaway, rawBody)
                                        }
                                        "formula", "equation" -> {
                                            formula = cleanValue
                                            richSectionsCollector.add(StudyNoteCardSection.Formula(cleanValue))
                                        }
                                    }
                                }
                                looksLikeFormula(bulletTextClean) && formula.isBlank() -> {
                                    formula = bulletTextClean
                                    richSectionsCollector.add(StudyNoteCardSection.Formula(bulletTextClean))
                                }
                                else -> {
                                    nestedBullets.add(level to bulletRaw)
                                    richSectionsCollector.add(StudyNoteCardSection.Bullet(level, bulletRaw))
                                }
                            }
                            j++
                        } else if (isTagSubLine != null) {
                            val tag = cleanMarkdownDecorators(subTrim.substringBefore(":").substringBefore("-").trim())
                            val body = isTagSubLine.groupValues[1].trim()
                            when {
                                tag.equals("Formula", ignoreCase = true) || tag.equals("Equation", ignoreCase = true) -> {
                                    formula = cleanMarkdownDecorators(body)
                                    richSectionsCollector.add(StudyNoteCardSection.Formula(formula))
                                }
                                tag.equals("Type", ignoreCase = true) || tag.equals("Question Type", ignoreCase = true) -> parsedQuestionType = cleanMarkdownDecorators(body)
                                tag.equals("Status", ignoreCase = true) -> parsedStatusTag = cleanMarkdownDecorators(body)
                                tag.equals("Correct Answer", ignoreCase = true) || tag.equals("Answer", ignoreCase = true) -> parsedCorrectAnswer = cleanMarkdownDecorators(body)
                                tag.equals("Key Takeaway", ignoreCase = true) || tag.equals("Explanation", ignoreCase = true) || tag.equals("Solution", ignoreCase = true) -> {
                                    parsedKeyTakeaway = appendSectionText(parsedKeyTakeaway, body)
                                }
                                isCalloutTag(tag) && rule.includeCallouts -> {
                                    nestedBullets.add(1 to "**$tag:** $body")
                                    richSectionsCollector.add(StudyNoteCardSection.Callout(tag, body))
                                }
                                else -> {
                                    val formattedTagBullet = "**$tag:** $body"
                                    nestedBullets.add(1 to formattedTagBullet)
                                    richSectionsCollector.add(StudyNoteCardSection.Bullet(1, formattedTagBullet))
                                }
                            }
                            j++
                        } else if (isIndentedMore ||
                            ((rule.collectionType == KnowledgeCollectionType.LONG_ANSWER || rule.collectionType == KnowledgeCollectionType.CONCEPT_CODEX) &&
                                !Regex("""^(?:\d{1,4}[.)]|[-*•‣▪])\s+""").containsMatchIn(subTrim) &&
                                (splitDirectKeyValue(subTrim, rule.layerOrder) == null || extractColonHeadingOrLead(subTrim, requireKnownForInlineBody = true) != null))
                        ) {
                            val colonSplit = extractColonHeadingOrLead(subTrim, requireKnownForInlineBody = true)
                            if (colonSplit != null && colonSplit.isStandaloneHeading) {
                                richSectionsCollector.add(StudyNoteCardSection.Subheading(colonSplit.label))
                            } else if (looksLikeFormula(subTrim) && formula.isBlank()) {
                                formula = subTrim
                                richSectionsCollector.add(StudyNoteCardSection.Formula(subTrim))
                            } else {
                                extraParagraphs.add(subTrim)
                                richSectionsCollector.add(StudyNoteCardSection.Paragraph(subTrim))
                            }
                            j++
                        } else {
                            break
                        }
                    }
                }

                // Detect question / remediation card (`**Q1: <stem>**` or `Q1: <stem>` or weak-area structured block)
                val cleanedFullContent = cleanMarkdownDecorators(content)
                val questionPrefixMatch = Regex("""^(Q\d+)\s*[:.]\s*(.+)$""", RegexOption.IGNORE_CASE).find(cleanedFullContent)
                val isQuestionStructuredCard = questionPrefixMatch != null ||
                    parsedStatusTag.isNotBlank() ||
                    parsedCorrectAnswer.isNotBlank() ||
                    parsedOptions.isNotEmpty() ||
                    (parsedKeyTakeaway.isNotBlank() && rule.collectionType != KnowledgeCollectionType.LONG_ANSWER)

                if (isQuestionStructuredCard) {
                    val qBadge = questionPrefixMatch?.groupValues?.get(1)?.uppercase() ?: "Q$displayIdx"
                    val qStem = questionPrefixMatch?.groupValues?.get(2)?.trim() ?: cleanedFullContent
                    val resolvedType = parsedQuestionType.ifBlank {
                        inferQuestionTypeLabel(qStem, parsedOptions, formula, rule.collectionType)
                    }
                    blocks.add(
                        StudyNoteBlock.MultiLinerCard(
                            blockIndex = blockCounter++,
                            displayIndex = qBadge,
                            title = qStem,
                            badge = resolvedType,
                            paragraphs = extraParagraphs.distinct(),
                            nestedBullets = nestedBullets,
                            formula = formula,
                            isReversed = false,
                            isQuestionCard = true,
                            questionType = resolvedType,
                            statusTag = parsedStatusTag,
                            candidateAnswer = parsedCandidateAnswer,
                            optionsList = parsedOptions,
                            correctAnswer = parsedCorrectAnswer,
                            keyTakeaway = parsedKeyTakeaway
                        )
                    )
                    i = j
                    continue
                }

                val splitResult = splitLeadAndDetailResult(content, rule.layerOrder)
                val useMultiLiner = nestedBullets.isNotEmpty() ||
                    extraParagraphs.isNotEmpty() ||
                    richSectionsCollector.isNotEmpty() ||
                    formula.isNotBlank() ||
                    splitResult.detail.length > 155 ||
                    rule.collectionType == KnowledgeCollectionType.MULTI_LINER ||
                    rule.collectionType == KnowledgeCollectionType.CONCEPT_CODEX ||
                    rule.collectionType == KnowledgeCollectionType.LONG_ANSWER

                if (useMultiLiner) {
                    val cardTitle = splitResult.lead.ifBlank {
                        splitResult.detail.take(88).let { if (splitResult.detail.length > 88) "$it…" else it }
                    }
                    val leadDetailPara = when {
                        splitResult.lead.isNotBlank() && splitResult.detail.isNotBlank() -> splitResult.detail
                        splitResult.lead.isBlank() && splitResult.detail.isNotBlank() && splitResult.detail.length > 88 -> splitResult.detail
                        splitResult.lead.isBlank() && splitResult.detail.isNotBlank() && extraParagraphs.isEmpty() && nestedBullets.isEmpty() && richSectionsCollector.isEmpty() -> splitResult.detail
                        else -> null
                    }
                    val cardParagraphs = buildList {
                        if (leadDetailPara != null) add(leadDetailPara)
                        addAll(extraParagraphs)
                    }
                    val finalRichSections = buildList {
                        if (leadDetailPara != null) add(StudyNoteCardSection.Paragraph(leadDetailPara))
                        addAll(richSectionsCollector)
                    }
                    val resolvedType = parsedQuestionType.ifBlank {
                        when {
                            rule.collectionType == KnowledgeCollectionType.LONG_ANSWER -> "Long-Form Q&A"
                            rule.collectionType == KnowledgeCollectionType.FLASHCARDS -> "Flashcard"
                            formula.isNotBlank() -> "Formula & Concept"
                            rule.collectionType == KnowledgeCollectionType.FORMULA_SHEET -> "Formula"
                            else -> "Concept Card"
                        }
                    }
                    blocks.add(
                        StudyNoteBlock.MultiLinerCard(
                            blockIndex = blockCounter++,
                            displayIndex = displayIdx,
                            title = cardTitle,
                            badge = if (splitResult.isReversed) "REVERSED" else "",
                            paragraphs = cardParagraphs.distinct(),
                            nestedBullets = nestedBullets,
                            formula = formula,
                            isReversed = splitResult.isReversed,
                            questionType = resolvedType,
                            keyTakeaway = parsedKeyTakeaway,
                            richSections = finalRichSections
                        )
                    )
                } else {
                    blocks.add(
                        StudyNoteBlock.OneLiner(
                            blockIndex = blockCounter++,
                            displayIndex = displayIdx,
                            leadTerm = splitResult.lead,
                            detail = splitResult.detail,
                            hasRecallTarget = splitResult.hasRecallTarget
                        )
                    )
                }
                i = j
                continue
            }

            // 6b. Top-level standalone Callout without > (e.g. "Exam Tip: ...", "Exam Trap: ...", "Mnemonic: ...")
            val topLevelCallout = if (rule.includeCallouts) matchStandaloneCallout(trimmed) else null
            if (topLevelCallout != null) {
                blocks.add(StudyNoteBlock.Callout(blockCounter++, topLevelCallout.first, topLevelCallout.second))
                i++
                continue
            }

            // 7. Colon / Arrow / Dash separated standalone one-liner (e.g. "Article 352 -> National Emergency")
            val directPair = splitDirectKeyValue(trimmed, rule.layerOrder)
            if (directPair != null) {
                blocks.add(
                    StudyNoteBlock.OneLiner(
                        blockIndex = blockCounter++,
                        displayIndex = "${factSeq++}",
                        leadTerm = directPair.lead,
                        detail = directPair.detail,
                        hasRecallTarget = true
                    )
                )
                i++
                continue
            }

            // 7b. Standalone multi-line display math block ($$...$$ or \[...\])
            if (isDisplayMathStart(trimmed)) {
                val (mathBlock, nextAfterMath) = collectDisplayMathBlock(lines, i)
                blocks.add(StudyNoteBlock.Paragraph(blockCounter++, mathBlock))
                i = nextAfterMath
                continue
            }

            // 8. Standard Paragraph (merge consecutive plain lines in the same paragraph)
            val paraLines = mutableListOf(trimmed)
            var j = i + 1
            while (j < lines.size) {
                val nxt = lines[j].trim()
                if (nxt.isEmpty() ||
                    matchMarkdownHeading(nxt) != null ||
                    nxt.startsWith(">") ||
                    nxt.startsWith("|") ||
                    nxt.startsWith("```") ||
                    isDisplayMathStart(nxt) ||
                    (rule.includeCallouts && matchStandaloneCallout(nxt) != null) ||
                    Regex("""^(?:\d+[.)]|[-*•‣▪])\s+""").containsMatchIn(nxt) ||
                    splitDirectKeyValue(nxt, rule.layerOrder) != null
                ) break
                paraLines.add(nxt)
                j++
            }
            blocks.add(StudyNoteBlock.Paragraph(blockCounter++, paraLines.joinToString("\n")))
            i = j
        }

        return blocks
    }

    internal fun inferQuestionTypeLabel(
        stem: String,
        options: List<Pair<String, String>>,
        formula: String,
        collectionType: KnowledgeCollectionType = KnowledgeCollectionType.ONE_LINERS
    ): String {
        val lower = stem.lowercase()
        return when {
            lower.contains("assertion") && lower.contains("reason") -> "Assertion–Reason"
            lower.contains("match the following") || lower.contains("list i") && lower.contains("list ii") -> "Match Type"
            lower.contains("statement i") || lower.contains("consider the following statements") -> "Statement MCQ"
            options.isEmpty() && collectionType == KnowledgeCollectionType.LONG_ANSWER -> "Long-Form Q&A"
            formula.isNotBlank() || lower.contains("calculate") || lower.contains("ratio of") || lower.contains("numerical") -> "Numerical MCQ"
            options.isEmpty() -> "Concept Question"
            else -> "Multiple Choice"
        }
    }

    internal fun splitLeadAndDetail(content: String, layerOrder: KnowledgeLayerOrder): Pair<String, String> {
        val res = splitLeadAndDetailResult(content, layerOrder)
        return res.lead to res.detail
    }

    internal fun splitLeadAndDetailHasRecall(content: String, layerOrder: KnowledgeLayerOrder): Triple<String, String, Boolean> {
        val res = splitLeadAndDetailResult(content, layerOrder)
        return Triple(res.lead, res.detail, res.hasRecallTarget)
    }

    private fun splitLeadAndDetailResult(content: String, layerOrder: KnowledgeLayerOrder): SplitPairResult {
        // Explicit bold lead: **Term** : / -> / — Detail
        val boldMatch = Regex("""^\*\*(.+?)\*\*\s*(?:[:\-–—=]|->|=>)?\s*(.*)$""").find(content)
        if (boldMatch != null && boldMatch.groupValues[2].isNotBlank()) {
            val left = cleanMarkdownDecorators(boldMatch.groupValues[1])
            val right = cleanMarkdownDecorators(boldMatch.groupValues[2])
            return orientPair(left, right, layerOrder, explicitBoldLeft = true)
        }

        // Trailing bold concept (backwards ChatGPT style): Explanation... -> **Concept**
        val trailingBoldMatch = Regex("""^(.+?)\s*(?:->|=>|[:\-–—])\s*\*\*(.+?)\*\*$""").find(content)
        if (trailingBoldMatch != null) {
            val left = cleanMarkdownDecorators(trailingBoldMatch.groupValues[1])
            val right = cleanMarkdownDecorators(trailingBoldMatch.groupValues[2])
            if (right.length <= 64 && left.length > right.length) {
                return SplitPairResult(lead = right, detail = left, hasRecallTarget = true, isReversed = true)
            }
        }

        val direct = splitDirectKeyValue(content, layerOrder)
        if (direct != null) return direct

        return SplitPairResult(
            lead = "",
            detail = cleanMarkdownDecorators(content),
            hasRecallTarget = false,
            isReversed = false
        )
    }

    private fun splitDirectKeyValue(line: String, layerOrder: KnowledgeLayerOrder): SplitPairResult? {
        val cleaned = line.trim()
        val separators = listOf(" -> ", " => ", " — ", " – ", ": ", " - ")
        for (sep in separators) {
            val idx = cleaned.indexOf(sep)
            if (idx >= 2 && idx < cleaned.length - sep.length) {
                val left = cleanMarkdownDecorators(cleaned.substring(0, idx))
                val right = cleanMarkdownDecorators(cleaned.substring(idx + sep.length))
                if (left.isNotBlank() && right.isNotBlank()) {
                    // Reject huge left sides unless backwards mode or short right side
                    val looksReversed = left.length > 55 && right.length in 2..48
                    if (left.length <= 80 || looksReversed || layerOrder == KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST) {
                        return orientPair(left, right, layerOrder, explicitBoldLeft = false)
                    }
                }
            }
        }
        return null
    }

    internal fun hasDirectKeyValue(line: String, layerOrder: KnowledgeLayerOrder): Boolean =
        splitDirectKeyValue(line, layerOrder) != null

    internal fun splitDirectKeyValuePair(line: String, layerOrder: KnowledgeLayerOrder): Pair<String, String>? {
        val res = splitDirectKeyValue(line, layerOrder) ?: return null
        return res.lead to res.detail
    }

    private fun orientPair(
        left: String,
        right: String,
        layerOrder: KnowledgeLayerOrder,
        explicitBoldLeft: Boolean
    ): SplitPairResult {
        return when (layerOrder) {
            KnowledgeLayerOrder.BACKWARDS_ANSWER_FIRST -> {
                if (right.length <= 68 && (left.length > right.length || !explicitBoldLeft)) {
                    SplitPairResult(lead = right, detail = left, hasRecallTarget = true, isReversed = true)
                } else {
                    SplitPairResult(lead = left, detail = right, hasRecallTarget = true, isReversed = false)
                }
            }
            KnowledgeLayerOrder.AUTO_DETECT -> {
                val autoReversed = !explicitBoldLeft && left.length > 52 && right.length in 2..42 && !right.endsWith(".")
                if (autoReversed) {
                    SplitPairResult(lead = right, detail = left, hasRecallTarget = true, isReversed = true)
                } else {
                    SplitPairResult(lead = left, detail = right, hasRecallTarget = true, isReversed = false)
                }
            }
            else -> SplitPairResult(lead = left, detail = right, hasRecallTarget = true, isReversed = false)
        }
    }

    internal fun normalizeDelimiters(text: String): String {
        return text
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(Regex("""^(\s*)\\-\s+""", RegexOption.MULTILINE), "$1- ")
            .replace(Regex("""^(\s*)\\\*\s+""", RegexOption.MULTILINE), "$1* ")
            .replace(Regex("""^(\s*\d{1,4})\\\.(\s+)""", RegexOption.MULTILINE), "$1.$2")
            // Unescape inline bracketed labels like \[High-Yield\] or \[PYQ Focus\] without disturbing \[...\] math
            .replace(Regex("""\\\[([A-Za-z][A-Za-z0-9\s\-&,]{2,38})\\\]""")) { m ->
                val inner = m.groupValues[1].trim()
                if (inner.contains(' ') || inner.contains('-') || inner.length >= 4) "[$inner]" else m.value
            }
            .replace(Regex("""\\\((.+?)\\\)""", RegexOption.DOT_MATCHES_ALL)) { m -> "\$${m.groupValues[1]}\$" }
    }

    private fun parseMarkdownTableBlock(
        lines: List<String>,
        startIdx: Int
    ): Triple<List<String>, List<List<String>>, Int>? {
        val tableLines = mutableListOf<String>()
        var j = startIdx
        while (j < lines.size && lines[j].trim().contains("|")) {
            tableLines.add(lines[j].trim())
            j++
        }
        val parsedRows = tableLines.filterNot { line ->
            Regex("""^\|?\s*[:\-]+(\s*\|\s*[:\-]+)+\s*\|?$""").matches(line)
        }.map { row ->
            row.trim('|').split("|").map { cleanMarkdownDecorators(it.trim()) }
        }.filter { cells -> cells.any { it.isNotBlank() } }

        if (parsedRows.size < 2) return null
        return Triple(parsedRows.first(), parsedRows.drop(1), j)
    }

    private fun parseCalloutBlock(
        lines: List<String>,
        startIdx: Int
    ): Triple<String, String, Int> {
        val calloutLines = mutableListOf<String>()
        var j = startIdx
        while (j < lines.size && lines[j].trim().startsWith(">")) {
            calloutLines.add(lines[j].trim().removePrefix(">").trim())
            j++
        }
        val joined = calloutLines.joinToString("\n")
        val splitColon = joined.split(":", limit = 2)
        val rawPrefixCleaned = splitColon[0]
            .replace(Regex("""^\s*[*_`]+|[*_`]+\s*$"""), "")
            .trim()
        val candidateLabel = cleanMarkdownDecorators(rawPrefixCleaned)
        val hasLabel = splitColon.size == 2 && candidateLabel.isNotBlank() && candidateLabel.length <= 28
        val label = if (hasLabel) candidateLabel else "Key Insight"
        val body = if (hasLabel) {
            splitColon[1]
                .replace(Regex("""^\s*[*_]{1,3}\s*"""), "")
                .trim()
        } else {
            joined.trim()
        }
        return Triple(label, body, j)
    }

    private fun findNextNonEmptyLine(lines: List<String>, startIdx: Int): Int {
        var idx = startIdx
        while (idx < lines.size) {
            if (lines[idx].trim().isNotEmpty()) return idx
            idx++
        }
        return -1
    }

    private fun isStructuralBoundary(trimmed: String): Boolean {
        // [DEPRECATED 2026-11-30] Reason: Use matchMarkdownHeading so inline #1 tags are not misread as headings. Restore if: reverting heading rule.
        // return trimmed.startsWith("#") ||
        return matchMarkdownHeading(trimmed) != null ||
            trimmed.startsWith("|") ||
            trimmed.startsWith(">") ||
            trimmed == "---" ||
            trimmed == "***" ||
            trimmed.startsWith("```") ||
            Regex("""^(?:Q(?:\d+)?|Question)\s*[:.\-]\s*""", RegexOption.IGNORE_CASE).containsMatchIn(trimmed) ||
            (Regex("""^(?:TOPIC|SECTION|UNIT|CHAPTER|PART|MODULE)\s*[\dIVXA-Z]*\s*[:\-]\s*.+""", RegexOption.IGNORE_CASE).matches(trimmed) && trimmed.length <= 120)
    }

    private fun isExplicitQaCardBoundary(trimmed: String, indent: Int, layerOrder: KnowledgeLayerOrder): Boolean {
        if (matchMarkdownHeading(trimmed) != null ||
            trimmed == "---" ||
            trimmed == "***" ||
            trimmed.startsWith("```") ||
            Regex("""^(?:Q(?:\d+)?|Question)\s*[:.\-]\s*""", RegexOption.IGNORE_CASE).containsMatchIn(trimmed) ||
            (Regex("""^(?:TOPIC|SECTION|UNIT|CHAPTER|PART|MODULE)\s*[\dIVXA-Z]*\s*[:\-]\s*.+""", RegexOption.IGNORE_CASE).matches(trimmed) && trimmed.length <= 120)
        ) {
            return true
        }
        if (indent == 0 && Regex("""^\d{1,4}[.)]\s+""").containsMatchIn(trimmed)) {
            val withoutNum = trimmed.replaceFirst(Regex("""^\d{1,4}[.)]\s+"""), "")
            val cleanedWithoutNum = cleanMarkdownDecorators(withoutNum)
            if (Regex("""^Q\d+\s*[:.]""", RegexOption.IGNORE_CASE).containsMatchIn(cleanedWithoutNum)) {
                return true
            }
            if (withoutNum.contains(" -> ") || withoutNum.contains(" => ")) {
                return splitDirectKeyValue(withoutNum, layerOrder) != null ||
                    Regex("""^\d{1,4}[.)]\s+\*\*.+?\*\*""").containsMatchIn(trimmed)
            }
        }
        return false
    }

    private fun isQaBlockBoundary(trimmed: String, indent: Int, layerOrder: KnowledgeLayerOrder): Boolean {
        if (isStructuralBoundary(trimmed)) return true
        if (indent == 0 && Regex("""^\d{1,4}[.)]\s+""").containsMatchIn(trimmed)) {
            if (splitDirectKeyValue(trimmed.replaceFirst(Regex("""^\d{1,4}[.)]\s+"""), ""), layerOrder) != null) {
                return true
            }
            if (Regex("""^\d{1,4}[.)]\s+\*\*.+?\*\*""").containsMatchIn(trimmed)) {
                return true
            }
        }
        return false
    }

    internal fun isDisplayMathStart(trimmed: String): Boolean {
        return trimmed.startsWith("$$") || trimmed.startsWith("\\[")
    }

    private fun collectDisplayMathBlock(lines: List<String>, startIdx: Int): Pair<String, Int> {
        val firstTrim = lines[startIdx].trim()
        val isDollarDisplay = firstTrim.startsWith("$$")
        val endDelimiter = if (isDollarDisplay) "$$" else "\\]"
        val startOffset = 2

        if (firstTrim.length > startOffset && firstTrim.endsWith(endDelimiter)) {
            return firstTrim to (startIdx + 1)
        }
        val buf = mutableListOf(firstTrim)
        var j = startIdx + 1
        while (j < lines.size) {
            val lineTrim = lines[j].trim()
            buf.add(lineTrim)
            if (lineTrim.endsWith(endDelimiter) || lineTrim.contains(endDelimiter)) {
                j++
                break
            }
            j++
        }
        return buf.joinToString("\n") to j
    }

    private fun isCalloutTag(tag: String): Boolean {
        return Regex(
            """^(?:Exam Tip|Exam Trap|Common Mistake|Pitfall|Trap|Trick|Mnemonic|Memory Hook|Hint|Key Idea|Important Note|Quick Recap|PYQ Note|Warning|Case Study)$""",
            RegexOption.IGNORE_CASE
        ).matches(tag.trim())
    }

    fun matchStandaloneCallout(line: String): Pair<String, String>? {
        val t = line.trim()
        if (t.isEmpty() || t.startsWith("#") || t.startsWith("|") || t.startsWith(">")) return null
        val match = Regex(
            """^(?:\*\*|__)?(Exam Tip|Exam Trap|Common Mistake|Pitfall|Trick|Mnemonic|Memory Hook|Key Idea|Important Note|Quick Recap|PYQ Note|Warning)(?:\*\*|__)?\s*[:\-]\s*(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(t) ?: return null
        val rawLabel = cleanMarkdownDecorators(match.groupValues[1])
        val body = match.groupValues[2]
            .replace(Regex("""^(?:\*\*|__)\s*"""), "")
            .trim()
        if (body.isBlank()) return null
        return rawLabel to body
    }

    private fun matchStandaloneCalloutLabelOnly(line: String): String? {
        val t = line.trim()
        val match = Regex(
            """^(?:\*\*|__)?(Exam Tip|Exam Trap|Common Mistake|Pitfall|Trick|Mnemonic|Memory Hook|Key Idea|Important Note|Quick Recap|PYQ Note|Warning)(?:\*\*|__)?\s*:\s*$""",
            RegexOption.IGNORE_CASE
        ).find(t) ?: return null
        return cleanMarkdownDecorators(match.groupValues[1])
    }

    fun extractColonHeadingOrLead(
        line: String,
        requireKnownForInlineBody: Boolean = true
    ): ColonHierarchySplit? {
        val trimmed = line.trim()
        if (trimmed.isEmpty() ||
            trimmed.startsWith("#") ||
            trimmed.startsWith(">") ||
            trimmed.startsWith("|") ||
            trimmed.startsWith("$$") ||
            trimmed.startsWith("\\[") ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            looksLikeFormula(trimmed)
        ) {
            return null
        }

        var colonIdx = -1
        var parenDepth = 0
        var inMath = false
        for (idx in trimmed.indices) {
            val ch = trimmed[idx]
            when (ch) {
                '$' -> inMath = !inMath
                '(' -> if (!inMath) parenDepth++
                ')' -> if (!inMath && parenDepth > 0) parenDepth--
                ':' -> if (!inMath && parenDepth == 0) {
                    val prevChar = trimmed.getOrNull(idx - 1)
                    val nextChar = trimmed.getOrNull(idx + 1)
                    val nextTwo = trimmed.substring(idx, minOf(trimmed.length, idx + 3))
                    val isUrlScheme = nextTwo == "://"
                    val isDigitPair = prevChar?.isDigit() == true && nextChar?.isDigit() == true
                    if (!isUrlScheme && !isDigitPair) {
                        colonIdx = idx
                        break
                    }
                }
            }
        }
        if (colonIdx <= 1) return null

        val rawPrefix = trimmed.substring(0, colonIdx).trim()
        val afterColon = trimmed.substring(colonIdx + 1)
            .replace(Regex("""^\s*(?:\*\*|__)?\s*"""), "")
            .trim()
        val cleanPrefix = cleanMarkdownDecorators(rawPrefix)
        if (cleanPrefix.length !in 2..64) return null
        if (!cleanPrefix.any { it.isLetter() }) return null
        if (cleanPrefix.contains('?') || cleanPrefix.contains('!') || cleanPrefix.contains(';') || cleanPrefix.contains('=')) {
            return null
        }

        val withoutNum = cleanPrefix.replaceFirst(Regex("""^\d{1,4}[.)]\s+"""), "").trim()
        val wordCount = withoutNum.split(Regex("""\s+""")).count { it.isNotBlank() }
        if (wordCount == 0 || wordCount > 8) return null
        if (withoutNum.contains(". ")) return null

        if (afterColon.isEmpty()) {
            return ColonHierarchySplit(
                label = cleanPrefix,
                body = "",
                isStandaloneHeading = true
            )
        }

        if (!requireKnownForInlineBody) {
            return ColonHierarchySplit(
                label = cleanPrefix,
                body = afterColon,
                isStandaloneHeading = false
            )
        }

        val wasExplicitlyBolded = rawPrefix.startsWith("**") || rawPrefix.startsWith("__")
        if (wasExplicitlyBolded || structuralLabelRegex.matches(withoutNum)) {
            return ColonHierarchySplit(
                label = cleanPrefix,
                body = afterColon,
                isStandaloneHeading = false
            )
        }
        return null
    }

    private fun matchTagSubLine(trimmed: String): MatchResult? {
        return Regex(
            """^(?:\*\*|__)?(?:Formula|Equation|Example|E\.g\.|Note|Why|Trick|Mnemonic|Hint|Memory Hook|Exam Tip|Exam Trap|Pitfall|Trap|Application|Rule|Cloze|Answer|Correct Answer|Key Takeaway|Key Idea|Explanation|Solution|Status|Type|Question Type|Concept|Takeaway|Introduction|Body|Conclusion|Way Forward|Arguments|Challenges|Significance|Case Study|Keywords|Data|Committee|Criticism|Analysis|Derivation|Proof)(?:\*\*|__)?\s*[:\-]\s*(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(trimmed)
    }

    private fun appendSectionText(existing: String, addition: String): String {
        val cleanAdd = addition.trim()
        if (cleanAdd.isBlank()) return existing
        return if (existing.isBlank()) cleanAdd else "$existing\n\n$cleanAdd"
    }

    private fun leadingSpaces(line: String): Int {
        var count = 0
        for (ch in line) {
            when (ch) {
                ' ' -> count++
                '\t' -> count += 2
                else -> break
            }
        }
        return count
    }

    private fun countIndentLevel(line: String): Int {
        return (leadingSpaces(line) / 2).coerceIn(1, 3)
    }

    private fun looksLikeFormula(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return false
        val isPureDelimitedMath = (t.startsWith("$$") && t.endsWith("$$")) ||
            (t.startsWith("\\[") && t.endsWith("\\]")) ||
            (t.startsWith("$") && t.endsWith("$") && t.count { it == '$' } == 2)
        if (isPureDelimitedMath) return true
        return t.contains("=") && t.length <= 90 && !t.contains("http") && !t.contains(". ")
    }

    fun matchMarkdownHeading(line: String): Pair<Int, String>? {
        val t = line.trim()
        if (!t.startsWith("#")) return null
        // [DEPRECATED 2026-11-30] Reason: Short #A/#AI tokens could false-match H1; enforce multi-hash or spaced H1 or >=3-char alpha H1 matching Web parity. Restore if: single-word 2-char #H1 syntax is required.
        // val match = Regex("""^(#{1,4})(?:\s+(.+)|([A-Za-z\p{L}].*))$""").find(t) ?: return null
        val match = Regex(
            """(?:^(#{2,4})\s*([^#\s].*)$)|(?:^(#)\s+(.+)$)|(?:^(#)([A-Za-z][A-Za-z0-9\s,&'()/:+-]{2,})$)"""
        ).find(t) ?: return null
        val (hashes, rawTitle) = when {
            match.groupValues[1].isNotEmpty() -> match.groupValues[1] to match.groupValues[2]
            match.groupValues[3].isNotEmpty() -> match.groupValues[3] to match.groupValues[4]
            else -> match.groupValues[5] to match.groupValues[6]
        }
        val level = hashes.length
        val cleanTitle = cleanMarkdownDecorators(rawTitle)
        if (cleanTitle.isBlank()) return null
        return level to cleanTitle
    }

    private fun stripFormattingForWordCount(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("""```[\s\S]*?```"""), " ")
            .replace(Regex("""\[([^\]]+)\]\([^)]+\)"""), "$1")
            .replace("$$", " ")
            .replace("\\[", " ")
            .replace("\\]", " ")
            .replace("\\(", " ")
            .replace("\\)", " ")
            .replace("$", " ")
            .replace("***", "")
            .replace("**", "")
            .replace("__", "")
            .replace("~~", "")
            .replace("`", "")
            .replace(Regex("""(?<!\S)\*(?=\S)|(?<=\S)\*(?!\S)"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun countAnswerWords(block: StudyNoteBlock.MultiLinerCard): Int {
        val parts = mutableListOf<String>()
        if (block.richSections.isNotEmpty()) {
            var formulaAlreadyInRich = false
            block.richSections.forEach { sec ->
                when (sec) {
                    is StudyNoteCardSection.Subheading -> parts.add(sec.text)
                    is StudyNoteCardSection.Paragraph -> parts.add(sec.text)
                    is StudyNoteCardSection.Bullet -> parts.add(sec.text)
                    is StudyNoteCardSection.Callout -> {
                        parts.add(sec.label)
                        parts.add(sec.body)
                    }
                    is StudyNoteCardSection.Formula -> {
                        formulaAlreadyInRich = true
                        parts.add(sec.text)
                    }
                    is StudyNoteCardSection.Table -> {
                        parts.addAll(sec.headers)
                        sec.rows.forEach { row -> parts.addAll(row) }
                    }
                }
            }
            if (!formulaAlreadyInRich && block.formula.isNotBlank()) {
                parts.add(block.formula)
            }
        } else {
            parts.addAll(block.paragraphs)
            block.nestedBullets.forEach { parts.add(it.second) }
            if (block.formula.isNotBlank()) parts.add(block.formula)
        }
        if (block.correctAnswer.isNotBlank()) parts.add(block.correctAnswer)
        if (block.keyTakeaway.isNotBlank()) parts.add(block.keyTakeaway)

        val cleaned = stripFormattingForWordCount(parts.joinToString(" "))
        return if (cleaned.isBlank()) 0 else cleaned.split(Regex("""\s+""")).count { it.isNotBlank() }
    }

    fun countAnswerWords(block: StudyNoteBlock): Int {
        val text = when (block) {
            is StudyNoteBlock.MultiLinerCard -> return countAnswerWords(block)
            is StudyNoteBlock.OneLiner -> block.detail
            is StudyNoteBlock.Paragraph -> block.text
            is StudyNoteBlock.Callout -> "${block.label} ${block.body}"
            is StudyNoteBlock.Table -> (block.headers + block.rows.flatten()).joinToString(" ")
            is StudyNoteBlock.Heading -> ""
        }
        val cleaned = stripFormattingForWordCount(text)
        return if (cleaned.isBlank()) 0 else cleaned.split(Regex("""\s+""")).count { it.isNotBlank() }
    }

    private fun cleanMarkdownDecorators(text: String): String {
        return text
            .replace(Regex("""\*\*\*(.+?)\*\*\*"""), "$1")
            .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
            .replace(Regex("""__(.+?)__"""), "$1")
            .replace(Regex("""`([^`]+)`"""), "$1")
            .replace(Regex("""^(?:\*\*|__|`)+"""), "")
            .replace(Regex("""(?:\*\*|__|`)+$"""), "")
            .trim()
    }
}
