package com.example.util

import com.example.model.McqQuestion
import com.example.model.MsqScoringPolicy
import com.example.model.QuestionOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RationalMathTest {

    private fun q(num: Int, answer: String = "A", isNeutralized: Boolean = false) = McqQuestion(
        num = num,
        question = "Question $num",
        options = QuestionOptions(a = "Alpha", b = "Beta", c = "Gamma", d = "Delta"),
        correctAnswer = answer,
        isNeutralized = isNeutralized
    )

    @Test
    fun `fraction reduces and converts cleanly`() {
        val f = Fraction.of(4L, 6L)
        assertEquals(2L, f.numerator)
        assertEquals(3L, f.denominator)
        assertEquals("2/3", f.formatExact())

        val wholeSum = Fraction.of(2L, 3L) + Fraction.of(2L, 3L) + Fraction.of(2L, 3L)
        assertEquals(Fraction.of(2L, 1L), wholeSum)
        assertTrue(wholeSum.isWhole())
        assertEquals("2", wholeSum.formatExact())

        val csatSum = Fraction.of(5L, 6L) + Fraction.of(5L, 6L) + Fraction.of(5L, 6L) +
            Fraction.of(5L, 6L) + Fraction.of(5L, 6L) + Fraction.of(5L, 6L)
        assertEquals(Fraction.of(5L, 1L), csatSum)
        assertEquals(5.0, csatSum.toDouble(), 0.0)
    }

    @Test
    fun `GS Paper I exact scoring prevents floating point drift over 100 questions`() {
        // 30 correct (+2 = +60) and 9 wrong (-2/3 * 9 = -6), 61 unanswered => exact 54 (not 54.06 or 53.999)
        val questions = (1..100).map { q(it, "A") }
        val answers = mutableMapOf<Int, String>()
        for (i in 1..30) answers[i] = "A"
        for (i in 31..39) answers[i] = "B"

        val result = RationalMath.scorePaperExact(
            questions = questions,
            answers = answers,
            schemeCode = "UPSC_GS_I",
            positiveMarks = 2.0,
            negativeMarks = 0.66
        )

        assertEquals(30, result.correctCount)
        assertEquals(9, result.incorrectCount)
        assertEquals(61, result.unansweredCount)
        assertEquals(Fraction.of(54L, 1L), result.netMarks)
        assertEquals(Fraction.of(200L, 1L), result.maxMarks)
        assertEquals(54.0, result.netDoubleRounded, 0.0)
        assertEquals("54", result.netMarks.formatExact())
    }

    @Test
    fun `CSAT Paper II exact scoring awards +2_5 and penalizes -5_6`() {
        // 40 correct (+100) and 6 wrong (-5), 34 unanswered => exact 95 / 200
        val questions = (1..80).map { q(it, "C") }
        val answers = mutableMapOf<Int, String>()
        for (i in 1..40) answers[i] = "C"
        for (i in 41..46) answers[i] = "D"

        val result = RationalMath.scorePaperExact(
            questions = questions,
            answers = answers,
            schemeCode = "UPSC_CSAT_II",
            positiveMarks = 2.5,
            negativeMarks = 0.83
        )

        assertEquals(40, result.correctCount)
        assertEquals(6, result.incorrectCount)
        assertEquals(34, result.unansweredCount)
        assertEquals(Fraction.of(95L, 1L), result.netMarks)
        assertEquals(Fraction.of(200L, 1L), result.maxMarks)
        assertEquals(95.0, result.netDoubleRounded, 0.0)
        assertEquals("95", result.netMarks.formatExact())

        // 1 wrong + 0 correct => -5/6
        val singleWrong = RationalMath.scorePaperExact(
            questions = listOf(q(1, "A")),
            answers = mapOf(1 to "B"),
            schemeCode = "UPSC_CSAT_II",
            positiveMarks = 2.5,
            negativeMarks = 0.83
        )
        assertEquals(Fraction.of(-5L, 6L), singleWrong.netMarks)
        assertEquals("−5/6", singleWrong.netMarks.formatExact())
    }

    @Test
    fun `legacy CUSTOM tests retain 4_-1 and custom decimal marking untouched`() {
        val questions = listOf(q(1, "A"), q(2, "B"), q(3, "C"), q(4, "D", isNeutralized = true))
        val answers = mapOf(1 to "A", 2 to "A") // Q1 right (+4), Q2 wrong (-1), Q3 skipped (0), Q4 neutralized (+4)

        val result = RationalMath.scorePaperExact(
            questions = questions,
            answers = answers,
            schemeCode = "CUSTOM",
            positiveMarks = 4.0,
            negativeMarks = 1.0,
            msqPolicy = MsqScoringPolicy.ALL_OR_NOTHING
        )

        assertEquals(2, result.correctCount)
        assertEquals(1, result.incorrectCount)
        assertEquals(1, result.unansweredCount)
        assertEquals(Fraction.of(7L, 1L), result.netMarks)
        assertEquals(Fraction.of(16L, 1L), result.maxMarks)
        assertFalse(Fraction.of(2L, 3L).isWhole())

        // Exact 0.33 custom decimal penalty must NOT coerce to 1/3 (8*1 - 7*0.33 - 5*0.10 = 5.19)
        val decimalQuestions = (1..20).map { q(it, "A") }
        val decimalAnswers = mutableMapOf<Int, String>().apply {
            for (i in 1..8) put(i, "A")
            for (i in 9..15) put(i, "B")
        }
        val decimalResult = RationalMath.scorePaperExact(
            questions = decimalQuestions,
            answers = decimalAnswers,
            schemeCode = "CUSTOM",
            positiveMarks = 1.0,
            negativeMarks = 0.33,
            unattendedMarks = 0.10
        )
        assertEquals(Fraction.of(519L, 100L), decimalResult.netMarks)
        assertEquals(5.19, decimalResult.netDoubleRounded, 0.0)
    }
}
