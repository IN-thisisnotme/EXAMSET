package com.example.util

import com.example.data.AttemptEntity
import com.example.data.PaperEntity
import com.example.data.StudyDocumentEntity
import com.example.data.StudyNoteEntity
import com.example.model.McqQuestion
import com.example.model.PaperMetadata
import com.example.model.QuestionOptions
import com.example.model.QuestionPaper
import com.example.model.SecondThoughtEntry
import com.example.model.UPSC_PRELIMS_SUBJECTS
import com.example.model.UpscCustomGoalId
import com.example.model.UpscCustomTestConfig
import com.example.model.UpscDueAgainReason
import com.example.model.UpscPaperTarget
import com.example.model.UpscProfileState
import com.example.model.UpscSyllabusModuleId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class UpscWorkspaceEngineTest {

    private fun q(num: Int, text: String, ans: String = "A", exp: String = "") = McqQuestion(
        num = num,
        question = text,
        options = QuestionOptions(a = "1 only", b = "2 only", c = "Both 1 and 2", d = "Neither 1 nor 2"),
        correctAnswer = ans,
        explanation = exp
    )

    private fun paper(
        id: Long,
        title: String,
        subject: String,
        questions: List<McqQuestion>,
        scheme: MarkingScheme = MarkingScheme.UPSC_GS_I
    ) = QuestionPaper(
        id = id,
        metadata = PaperMetadata(
            id = "paper-$id",
            title = title,
            subject = subject,
            topic = subject,
            setNumber = "01",
            exam = "UPSC CSE",
            markingScheme = scheme.code,
            positiveMarks = scheme.positiveFraction().toDouble(),
            negativeMarks = scheme.negativeFraction().toDouble(),
            unattendedMarks = 0.0,
            durationMinutes = 120
        ),
        questions = questions
    )

    @Test
    fun `prelims countdown targets last Sunday of May`() {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            clear()
            set(2026, Calendar.MAY, 1, 9, 30, 0)
        }
        val info = UpscWorkspaceEngine.computePrelimsCountdown(2026, cal.timeInMillis)
        assertEquals(2026, info.targetYear)
        assertEquals(30L, info.daysRemaining)
        assertFalse(info.isPast)
        assertTrue(info.targetDateLabel.contains("May 2026"))
    }

    @Test
    fun `subject classification covers all 11 UPSC Prelims subjects`() {
        assertEquals(11, UPSC_PRELIMS_SUBJECTS.size)
        assertEquals(UpscPaperTarget.CSAT_PAPER_II, UpscWorkspaceEngine.classifyPaperTarget("CSAT Paper II Reading", "", "", "", ""))
        assertEquals("polity", UpscWorkspaceEngine.classifySubject("Parliament Article 21 Fundamental Rights DPSP", UpscPaperTarget.GS_PAPER_I).id)
        assertEquals("csat_quant", UpscWorkspaceEngine.classifySubject("Number System remainder permutation probability", UpscPaperTarget.CSAT_PAPER_II).id)
    }

    @Test
    fun `PYQ extraction, related concepts and custom builder filter correctly`() {
        val q1 = q(
            1,
            "Consider the following statements regarding Fundamental Rights and Constitutional Remedies:\n1. Article 32 guarantees writ jurisdiction.\n2. Article 226 empowers High Courts.\nWhich of the statements given above is/are correct?",
            "C",
            "Fundamental Rights writ jurisdiction protects constitutional remedies.\n(A) Partial.\n(C) Correct.\nRemember: Article 32 is the heart and soul."
        )
        val qRelated = q(
            1,
            "Which Constitutional Remedies and Writ Jurisdiction powers belong to High Courts under Article 226?",
            "B",
            "Fundamental Rights remedies include habeas corpus under Article 32 and Article 226."
        )
        val p1 = paper(1L, "UPSC Prelims PYQ 2023", "Indian Polity & Governance", listOf(q1))
        val p2 = paper(2L, "Polity Practice Set", "Indian Polity & Governance", listOf(qRelated))

        val key1 = UpscWorkspaceEngine.buildQuestionKey(q1.question)
        val profile = UpscProfileState(bookmarkedQuestionKeys = setOf(key1))

        val pyqs = UpscWorkspaceEngine.extractPyqItems(listOf(p1, p2), profile, onlyExplicitPyqPapers = true)
        assertEquals(1, pyqs.size)
        assertEquals(2023, pyqs.first().year)
        assertTrue(pyqs.first().isBookmarked)

        val related = UpscWorkspaceEngine.findRelatedSameConceptQuestions(q1, listOf(p1, p2), limit = 6)
        assertEquals(1, related.size)
        assertEquals(2L, related.first().paperId)

        val attempt = AttemptEntity(
            id = 10L,
            paperId = 1L,
            answersJson = """{"1":"A"}""",
            isSubmitted = true
        )
        val mistakeConfig = UpscCustomTestConfig(
            paperTarget = UpscPaperTarget.GS_PAPER_I,
            goal = UpscCustomGoalId.REVISE_MISTAKES,
            questionCount = 15
        )
        val mistakePool = UpscWorkspaceEngine.buildCandidatePool(listOf(p1, p2), listOf(attempt), profile, mistakeConfig)
        assertEquals(1, mistakePool.size)

        val resolvedPool = UpscWorkspaceEngine.buildCandidatePool(
            listOf(p1, p2),
            listOf(attempt),
            profile.copy(resolvedMistakeKeys = setOf(key1)),
            mistakeConfig
        )
        assertEquals(0, resolvedPool.size)

        val csatSource = paper(3L, "CSAT Quant Drill", "CSAT Quant", listOf(q(1, "Permutation and probability question")), MarkingScheme.UPSC_CSAT_II)
        val assembled = UpscWorkspaceEngine.assembleCustomPaper(
            sourcePapers = listOf(csatSource),
            attempts = emptyList(),
            profileState = profile,
            config = UpscCustomTestConfig(
                paperTarget = UpscPaperTarget.CSAT_PAPER_II,
                goal = UpscCustomGoalId.QUICK_PRACTICE,
                questionCount = 10,
                timed = true,
                durationMinutes = 30
            )
        )
        assertEquals(MarkingScheme.UPSC_CSAT_II.code, assembled.metadata.markingScheme)
        assertEquals(2.5, assembled.metadata.positiveMarks, 0.0)
        assertEquals(5.0 / 6.0, assembled.metadata.negativeMarks, 1e-6)
    }

    @Test
    fun `numbered statement parser and syllabus summaries work cleanly`() {
        val stmt = QuestionFormatter.parseStatementQuestion(
            "Consider the following statements:\n1. Ganga originates at Gangotri.\n2. Brahmaputra enters India in Arunachal Pradesh.\nWhich of the statements given above is/are correct?"
        )
        assertNotNull(stmt)
        assertEquals(2, stmt!!.statements.size)
        assertEquals("1", stmt.statements[0].label)
        assertTrue(stmt.leadOut?.contains("Which of the statements") == true)

        val romanStmt = QuestionFormatter.parseStatementQuestion(
            "Consider the following:\nStatement I: Fiscal deficit captures net borrowing.\nStatement II: Primary deficit excludes interest.\nWhich one of the following is correct?"
        )
        assertNotNull(romanStmt)
        assertEquals(2, romanStmt!!.statements.size)

        val papers = listOf(
            PaperEntity(
                id = 1L,
                title = "NCERT Class 11 Geography",
                subject = "Geography",
                questionCount = 10,
                answerKeyCount = 10,
                explanationCount = 0,
                rawText = ""
            )
        )
        val notes = listOf(
            StudyNoteEntity(
                id = 1L,
                title = "Constitution Amendments",
                subject = "Polity",
                rawContent = "42nd and 44th Constitutional Amendments"
            )
        )
        val docs = listOf(
            StudyDocumentEntity(
                id = "doc-1",
                title = "Indian River Drainage Map",
                mimeType = "application/pdf",
                sha256Hash = "abc",
                byteSize = 1024L,
                pageCount = 5,
                storageRef = "doc-1.pdf",
                linkedSubject = "Geography"
            )
        )

        val summaries = UpscWorkspaceEngine.buildSyllabusModuleSummaries(papers, notes, docs)
        assertEquals(1, summaries.first { it.module == UpscSyllabusModuleId.NCERT_6_12 }.matchingPapersCount)
        assertEquals(1, summaries.first { it.module == UpscSyllabusModuleId.CONSTITUTION_INDIA }.matchingNotesCount)
        assertEquals(1, summaries.first { it.module == UpscSyllabusModuleId.MAPS_RIVERS }.matchingDocumentsCount)
    }

    @Test
    fun `prelims analytics, second thoughts tracker, and due again queue compute strictly from imported assets`() {
        val qPolity22 = q(
            1,
            "With reference to Writ Jurisdiction and Constitutional Remedies under Article 32 and Parliament laws.",
            "C",
            "Constitutional remedies under Article 32 protect fundamental rights."
        )
        val qPolity23 = q(
            1,
            "Consider Constitutional Remedies, Judicial Review and Writ Jurisdiction of the Supreme Court under Article 32.",
            "A",
            "Judicial review and writ jurisdiction uphold fundamental rights."
        )
        val qCsat23 = q(
            2,
            "Permutation and probability remainder puzzle for natural numbers.",
            "B",
            "Count favorable outcomes."
        )
        val p22 = paper(101L, "UPSC Prelims PYQ 2022 GS", "Indian Polity & Governance", listOf(qPolity22), MarkingScheme.UPSC_GS_I)
        val p23 = paper(102L, "UPSC Prelims PYQ 2023 Mixed", "Polity & CSAT", listOf(qPolity23), MarkingScheme.UPSC_GS_I)
        val pCsat23 = paper(103L, "UPSC Prelims PYQ 2023 CSAT", "CSAT Quant", listOf(qCsat23), MarkingScheme.UPSC_CSAT_II)

        val key22 = UpscWorkspaceEngine.buildQuestionKey(qPolity22.question)
        val key23 = UpscWorkspaceEngine.buildQuestionKey(qPolity23.question)
        val keyCsat = UpscWorkspaceEngine.buildQuestionKey(qCsat23.question)

        val stEntries = listOf(
            SecondThoughtEntry(questionNum = 1, initialAnswer = "A", finalAnswer = "C", initialWasCorrect = false, finalIsCorrect = true),
            SecondThoughtEntry(questionNum = 2, initialAnswer = "B", finalAnswer = "D", initialWasCorrect = true, finalIsCorrect = false),
            SecondThoughtEntry(questionNum = 3, initialAnswer = "A", finalAnswer = "D", initialWasCorrect = false, finalIsCorrect = false)
        )
        assertEquals("HELPED", stEntries[0].outcome)
        assertEquals("HURT", stEntries[1].outcome)
        assertEquals("NEUTRAL", stEntries[2].outcome)

        val profile = UpscProfileState(
            bookmarkedQuestionKeys = setOf(key22, keyCsat),
            secondThoughtsByAttemptKey = mapOf("att-101" to stEntries)
        )

        val attempt22 = AttemptEntity(
            id = 501L,
            paperId = 101L,
            answersJson = """{"1":"A"}""", // wrong
            isSubmitted = true,
            submittedAt = 2000L
        )
        val attempt23 = AttemptEntity(
            id = 502L,
            paperId = 102L,
            answersJson = """{"1":"A"}""", // correct
            isSubmitted = true,
            submittedAt = 3000L
        )

        val analytics = UpscWorkspaceEngine.computePrelimsAnalytics(
            papers = listOf(p22, p23, pCsat23),
            attempts = listOf(attempt22, attempt23),
            profileState = profile
        )
        assertEquals(3, analytics.totalIndexedQuestions)
        assertEquals(3, analytics.pyqQuestionsCount)
        assertEquals(2, analytics.yearlyTrends.size)
        val trend2023 = analytics.yearlyTrends.first { it.year == 2023 }
        assertEquals(1, trend2023.gsCount)
        assertEquals(1, trend2023.csatCount)
        assertTrue(analytics.repeatConcepts.any { it.concept == "remedies" && it.frequency >= 2 })
        assertEquals(3, analytics.secondThoughtSummary.totalChanges)
        assertEquals(1, analytics.secondThoughtSummary.helpedCount)
        assertEquals(1, analytics.secondThoughtSummary.hurtCount)
        assertEquals(1, analytics.secondThoughtSummary.neutralCount)
        assertEquals(0, analytics.secondThoughtSummary.netDeltaCount)

        // Due Again Queue should have key22 (BOTH: wrong + bookmarked) and keyCsat (BOOKMARKED), not key23 (correct & unbookmarked)
        val dueQueue = UpscWorkspaceEngine.buildDueAgainQueue(
            papers = listOf(p22, p23, pCsat23),
            attempts = listOf(attempt22, attempt23),
            profileState = profile
        )
        assertEquals(2, dueQueue.size)
        assertEquals(UpscDueAgainReason.BOTH, dueQueue[0].reason)
        assertEquals(key22, dueQueue[0].questionKey)
        assertEquals(UpscDueAgainReason.BOOKMARKED, dueQueue[1].reason)
        assertEquals(keyCsat, dueQueue[1].questionKey)

        // Resolving key22 turns it from BOTH -> BOOKMARKED; unbookmarking removes it completely
        val afterResolve = UpscWorkspaceEngine.buildDueAgainQueue(
            papers = listOf(p22, p23, pCsat23),
            attempts = listOf(attempt22, attempt23),
            profileState = profile.copy(resolvedMistakeKeys = setOf(key22))
        )
        assertEquals(UpscDueAgainReason.BOOKMARKED, afterResolve.first { it.questionKey == key22 }.reason)

        val assembledDue = UpscWorkspaceEngine.assembleDueAgainPaper(dueQueue)
        assertEquals(2, assembledDue.questions.size)
        assertEquals("UPSC-DUE", assembledDue.metadata.setNumber)
    }
}
