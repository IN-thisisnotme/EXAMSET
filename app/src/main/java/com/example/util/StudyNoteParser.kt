package com.example.util

import com.example.data.StudyNoteEntity
import com.example.model.FlashcardPromptStyle
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeDepth
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgeLayerOrder
import com.example.model.KnowledgeTransformAction
import com.example.model.QuestionPaper

sealed interface StudyNoteCardSection {
    data class Subheading(val text: String) : StudyNoteCardSection
    data class Paragraph(val text: String) : StudyNoteCardSection
    data class Bullet(val level: Int, val text: String) : StudyNoteCardSection
    data class Table(val headers: List<String>, val rows: List<List<String>>) : StudyNoteCardSection
    data class Callout(val label: String, val body: String) : StudyNoteCardSection
    data class Formula(val text: String) : StudyNoteCardSection
}

data class ColonHierarchySplit(
    val label: String,
    val body: String,
    val isStandaloneHeading: Boolean
)

sealed interface StudyNoteBlock {
    val blockIndex: Int

    data class Heading(
        override val blockIndex: Int,
        val level: Int,
        val text: String
    ) : StudyNoteBlock

    data class OneLiner(
        override val blockIndex: Int,
        val displayIndex: String,
        val leadTerm: String,
        val detail: String,
        val hasRecallTarget: Boolean
    ) : StudyNoteBlock

    data class MultiLinerCard(
        override val blockIndex: Int,
        val displayIndex: String,
        val title: String,
        val badge: String = "",
        val paragraphs: List<String> = emptyList(),
        val nestedBullets: List<Pair<Int, String>> = emptyList(),
        val formula: String = "",
        val isReversed: Boolean = false,
        val isQuestionCard: Boolean = false,
        val questionType: String = "",
        val statusTag: String = "",
        val candidateAnswer: String = "",
        val optionsList: List<Pair<String, String>> = emptyList(),
        val correctAnswer: String = "",
        val keyTakeaway: String = "",
        val richSections: List<StudyNoteCardSection> = emptyList()
    ) : StudyNoteBlock

    data class Table(
        override val blockIndex: Int,
        val headers: List<String>,
        val rows: List<List<String>>
    ) : StudyNoteBlock

    data class Callout(
        override val blockIndex: Int,
        val label: String,
        val body: String
    ) : StudyNoteBlock

    data class Paragraph(
        override val blockIndex: Int,
        val text: String
    ) : StudyNoteBlock
}

object StudyNoteParser {

    fun detectSourceHint(rawText: String): String =
        StudyNoteBlockParser.detectSourceHint(rawText)

    fun countOneLiners(rawText: String, rule: KnowledgeFormatRule = KnowledgeFormatRule()): Int =
        StudyNoteBlockParser.countOneLiners(rawText, rule)

    fun parseBlocks(rawText: String, rule: KnowledgeFormatRule = KnowledgeFormatRule()): List<StudyNoteBlock> =
        StudyNoteBlockParser.parseBlocks(rawText, rule)

    fun compilePrompt(
        topic: String,
        collectionType: KnowledgeCollectionType,
        rule: KnowledgeFormatRule,
        examTarget: String = "",
        subject: String = "",
        itemCount: Int? = null,
        includeBilingualTerms: Boolean = false,
        includePyqTags: Boolean = false,
        moduleCode: String = "",
        answerWordTarget: String = ""
    ): String = StudyNotePromptAndPrint.compilePrompt(
        topic = topic,
        collectionType = collectionType,
        rule = rule,
        examTarget = examTarget,
        subject = subject,
        itemCount = itemCount,
        includeBilingualTerms = includeBilingualTerms,
        includePyqTags = includePyqTags,
        moduleCode = moduleCode,
        answerWordTarget = answerWordTarget
    )

    fun buildSampleTemplate(
        collectionType: KnowledgeCollectionType,
        layerOrder: KnowledgeLayerOrder,
        includeLatexMath: Boolean = true,
        includeCallouts: Boolean = true,
        includePyqTags: Boolean = false
    ): String = StudyNotePromptAndPrint.buildSampleTemplate(
        collectionType = collectionType,
        layerOrder = layerOrder,
        includeLatexMath = includeLatexMath,
        includeCallouts = includeCallouts,
        includePyqTags = includePyqTags
    )

    fun compileFlashcardPrompt(
        topic: String,
        subject: String = "",
        examTarget: String = "",
        itemCount: Int = 20,
        style: FlashcardPromptStyle = FlashcardPromptStyle.QA_RETRIEVAL,
        depth: KnowledgeDepth = KnowledgeDepth.BALANCED,
        language: String = "English",
        includeBilingualTerms: Boolean = false,
        includeMnemonics: Boolean = true,
        includeExamples: Boolean = true,
        includeLatexMath: Boolean = true,
        includeExamTraps: Boolean = true,
        atomicSrsMode: Boolean = true,
        customInstruction: String = ""
    ): String = StudyNotePromptAndPrint.compileFlashcardPrompt(
        topic = topic,
        subject = subject,
        examTarget = examTarget,
        itemCount = itemCount,
        style = style,
        depth = depth,
        language = language,
        includeBilingualTerms = includeBilingualTerms,
        includeMnemonics = includeMnemonics,
        includeExamples = includeExamples,
        includeLatexMath = includeLatexMath,
        includeExamTraps = includeExamTraps,
        atomicSrsMode = atomicSrsMode,
        customInstruction = customInstruction
    )

    fun buildFlashcardSampleTemplate(
        style: FlashcardPromptStyle,
        includeLatexMath: Boolean = true,
        includeMnemonics: Boolean = true,
        includeExamples: Boolean = true,
        includeExamTraps: Boolean = true
    ): String = StudyNotePromptAndPrint.buildFlashcardSampleTemplate(
        style = style,
        includeLatexMath = includeLatexMath,
        includeMnemonics = includeMnemonics,
        includeExamples = includeExamples,
        includeExamTraps = includeExamTraps
    )

    fun applyTransform(rawText: String, action: KnowledgeTransformAction): String =
        StudyNoteTransformsAndAppend.applyTransform(rawText, action)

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
    ): String = StudyNoteTransformsAndAppend.buildWeakAreaNoteContent(
        paper = paper,
        incorrectNums = incorrectNums,
        unattendedNums = unattendedNums,
        answers = answers,
        rollNumber = rollNumber,
        bookletNumber = bookletNumber,
        bookletCode = bookletCode,
        attemptId = attemptId,
        attemptTimestamp = attemptTimestamp,
        score = score,
        totalMarks = totalMarks
    )

    fun compileSubjectActiveRecallSet(
        subjectName: String,
        papers: List<QuestionPaper>,
        existingNotes: List<StudyNoteEntity>,
        courseOrFolderTitle: String? = null
    ): String = StudyNoteTransformsAndAppend.compileSubjectActiveRecallSet(
        subjectName = subjectName,
        papers = papers,
        existingNotes = existingNotes,
        courseOrFolderTitle = courseOrFolderTitle
    )

    fun convertNoteBlocksToMcqDraft(note: StudyNoteEntity): String =
        StudyNoteTransformsAndAppend.convertNoteBlocksToMcqDraft(note)

    fun matchStandaloneCallout(line: String): Pair<String, String>? =
        StudyNoteBlockParser.matchStandaloneCallout(line)

    fun extractColonHeadingOrLead(
        line: String,
        requireKnownForInlineBody: Boolean = true
    ): ColonHierarchySplit? =
        StudyNoteBlockParser.extractColonHeadingOrLead(line, requireKnownForInlineBody)

    fun matchMarkdownHeading(line: String): Pair<Int, String>? =
        StudyNoteBlockParser.matchMarkdownHeading(line)

    fun countAnswerWords(block: StudyNoteBlock.MultiLinerCard): Int =
        StudyNoteBlockParser.countAnswerWords(block)

    fun countAnswerWords(block: StudyNoteBlock): Int =
        StudyNoteBlockParser.countAnswerWords(block)

    fun generatePrintableHtml(note: StudyNoteEntity): String =
        StudyNotePromptAndPrint.generatePrintableHtml(note)

    data class KnowledgeAppendPreview(
        val combinedContent: String,
        val appendSegment: String,
        val existingUnitCount: Int,
        val parsedNewUnitCount: Int,
        val addedUnitCount: Int,
        val skippedDuplicatesCount: Int,
        val structuralBlocksCount: Int
    )

    fun prepareAppendedContent(
        existingRaw: String,
        newRaw: String,
        rule: KnowledgeFormatRule = KnowledgeFormatRule(),
        skipDuplicates: Boolean = true
    ): KnowledgeAppendPreview = StudyNoteTransformsAndAppend.prepareAppendedContent(
        existingRaw = existingRaw,
        newRaw = newRaw,
        rule = rule,
        skipDuplicates = skipDuplicates
    )
}
