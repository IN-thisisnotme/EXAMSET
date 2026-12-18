package com.example.util

import com.example.model.McqQuestion
import com.example.model.MsqScoringPolicy
import kotlin.math.abs
import kotlin.math.roundToLong

enum class MarkingScheme(
    val code: String,
    val label: String,
    val positiveNum: Long,
    val positiveDen: Long,
    val negativeNum: Long,
    val negativeDen: Long
) {
    CUSTOM("CUSTOM", "Custom Marking", 4L, 1L, 1L, 1L),
    UPSC_GS_I("UPSC_GS_I", "UPSC GS Paper I (+2, −2/3)", 2L, 1L, 2L, 3L),
    UPSC_CSAT_II("UPSC_CSAT_II", "UPSC CSAT Paper II (+2.5, −5/6)", 5L, 2L, 5L, 6L);

    fun positiveFraction(): Fraction = Fraction.of(positiveNum, positiveDen)
    fun negativeFraction(): Fraction = Fraction.of(negativeNum, negativeDen)

    companion object {
        fun fromCode(raw: String?): MarkingScheme {
            val norm = raw?.trim()?.uppercase() ?: return CUSTOM
            return entries.firstOrNull { it.code == norm || it.name == norm } ?: CUSTOM
        }

        fun inferOrCustom(
            explicitCode: String?,
            positiveMarks: Double,
            negativeMarks: Double
        ): MarkingScheme {
            val parsed = fromCode(explicitCode)
            if (parsed != CUSTOM) return parsed
            val posGs = abs(positiveMarks - 2.0) < 0.001 &&
                (abs(negativeMarks - 2.0 / 3.0) < 0.015 || abs(negativeMarks - 0.66) < 0.015)
            if (posGs) return UPSC_GS_I
            val posCsat = abs(positiveMarks - 2.5) < 0.001 &&
                (abs(negativeMarks - 5.0 / 6.0) < 0.015 || abs(negativeMarks - 0.83) < 0.015)
            if (posCsat) return UPSC_CSAT_II
            return CUSTOM
        }
    }
}

/**
 * Exact reduced rational number (numerator / denominator with denominator > 0).
 */
@ConsistentCopyVisibility
data class Fraction private constructor(
    val numerator: Long,
    val denominator: Long
) : Comparable<Fraction> {

    operator fun plus(other: Fraction): Fraction =
        of(
            numerator = numerator * other.denominator + other.numerator * denominator,
            denominator = denominator * other.denominator
        )

    operator fun minus(other: Fraction): Fraction =
        of(
            numerator = numerator * other.denominator - other.numerator * denominator,
            denominator = denominator * other.denominator
        )

    operator fun times(other: Fraction): Fraction =
        of(numerator * other.numerator, denominator * other.denominator)

    operator fun unaryMinus(): Fraction = Fraction(-numerator, denominator)

    fun toDouble(): Double = numerator.toDouble() / denominator.toDouble()

    fun toRoundedTwoDecimals(): Double =
        ((numerator.toDouble() * 100.0) / denominator.toDouble()).roundToLong() / 100.0

    fun isWhole(): Boolean = denominator == 1L

    fun formatExact(): String {
        if (denominator == 1L) return numerator.toString()
        val sign = if (numerator < 0L) "−" else ""
        val absNum = abs(numerator)
        val whole = absNum / denominator
        val rem = absNum % denominator
        return if (whole > 0L) {
            "$sign$whole $rem/$denominator"
        } else {
            "$sign$rem/$denominator"
        }
    }

    override fun compareTo(other: Fraction): Int =
        (numerator * other.denominator).compareTo(other.numerator * denominator)

    companion object {
        val ZERO = Fraction(0L, 1L)
        val ONE = Fraction(1L, 1L)

        fun of(numerator: Long, denominator: Long = 1L): Fraction {
            require(denominator != 0L) { "Denominator cannot be zero" }
            if (numerator == 0L) return ZERO
            val sign = if (denominator < 0L) -1L else 1L
            val n = numerator * sign
            val d = abs(denominator)
            val g = gcd(abs(n), d)
            return Fraction(n / g, d / g)
        }

        /**
         * Converts decimal marks into exact reduced Fraction (scaling by 10000 by default).
         * Set [snapThirdsAndSixths] to true only when intentionally snapping 1/3 or 1/6 approximations.
         */
        fun fromDecimal(value: Double, snapThirdsAndSixths: Boolean = false): Fraction {
            if (!value.isFinite() || value == 0.0) return ZERO
            val sign = if (value < 0.0) -1L else 1L
            val absVal = abs(value)
            if (snapThirdsAndSixths) {
                val thirdApprox = (absVal * 3.0).roundToLong()
                if (abs(absVal - thirdApprox.toDouble() / 3.0) < 0.011 && thirdApprox % 3L != 0L) {
                    return of(sign * thirdApprox, 3L)
                }
                val sixthApprox = (absVal * 6.0).roundToLong()
                if (abs(absVal - sixthApprox.toDouble() / 6.0) < 0.011 && sixthApprox % 6L != 0L) {
                    return of(sign * sixthApprox, 6L)
                }
            }
            val scaled = (absVal * 10_000.0).roundToLong()
            return of(sign * scaled, 10_000L)
        }

        private fun gcd(a: Long, b: Long): Long {
            var x = a
            var y = b
            while (y != 0L) {
                val t = x % y
                x = y
                y = t
            }
            return if (x == 0L) 1L else x
        }
    }
}

data class ResolvedMarkingFractions(
    val scheme: MarkingScheme,
    val positive: Fraction,
    val negative: Fraction,
    val unattended: Fraction
)

data class ExactPaperScore(
    val netMarks: Fraction,
    val maxMarks: Fraction,
    val correctCount: Int,
    val partialCount: Int,
    val incorrectCount: Int,
    val unansweredCount: Int
) {
    val netDoubleRounded: Double get() = netMarks.toRoundedTwoDecimals()
    val maxDoubleRounded: Double get() = maxMarks.toRoundedTwoDecimals()
}

object RationalMath {
    fun resolveMarking(
        schemeCode: String?,
        positiveMarks: Double,
        negativeMarks: Double,
        unattendedMarks: Double = 0.0
    ): ResolvedMarkingFractions {
        val scheme = MarkingScheme.fromCode(schemeCode)
        val pos = when (scheme) {
            MarkingScheme.UPSC_GS_I -> scheme.positiveFraction()
            MarkingScheme.UPSC_CSAT_II -> scheme.positiveFraction()
            MarkingScheme.CUSTOM -> Fraction.fromDecimal(if (positiveMarks > 0.0) positiveMarks else 4.0)
        }
        val neg = when (scheme) {
            MarkingScheme.UPSC_GS_I -> scheme.negativeFraction()
            MarkingScheme.UPSC_CSAT_II -> scheme.negativeFraction()
            MarkingScheme.CUSTOM -> Fraction.fromDecimal(if (negativeMarks >= 0.0) negativeMarks else 1.0)
        }
        val unk = Fraction.fromDecimal(if (unattendedMarks >= 0.0) unattendedMarks else 0.0)
        return ResolvedMarkingFractions(
            scheme = scheme,
            positive = pos,
            negative = neg,
            unattended = unk
        )
    }

    fun scorePaperExact(
        questions: List<McqQuestion>,
        answers: Map<Int, String>,
        schemeCode: String?,
        positiveMarks: Double,
        negativeMarks: Double,
        unattendedMarks: Double = 0.0,
        msqPolicy: MsqScoringPolicy = MsqScoringPolicy.ALL_OR_NOTHING
    ): ExactPaperScore {
        val resolved = resolveMarking(schemeCode, positiveMarks, negativeMarks, unattendedMarks)
        var net = Fraction.ZERO
        var max = Fraction.ZERO
        var correct = 0
        var partial = 0
        var incorrect = 0
        var unanswered = 0

        for (q in questions) {
            max += resolved.positive
            val userAns = answers[q.num]
            val expected = AnswerKeyMatcher.parseSelectedLetters(q.correctAnswer)
            if (q.isNeutralized) {
                correct++
                net += resolved.positive
                continue
            }
            val selected = AnswerKeyMatcher.parseSelectedLetters(userAns)
            if (selected.isEmpty()) {
                if (userAns.isNullOrBlank()) {
                    unanswered++
                    net -= resolved.unattended
                } else {
                    incorrect++
                    net -= resolved.negative
                }
                continue
            }
            if (expected.isEmpty()) {
                incorrect++
                net -= resolved.negative
                continue
            }
            val chosenCorrect = selected.count { it in expected }
            val chosenWrong = selected.count { it !in expected }
            if (chosenWrong == 0 && chosenCorrect == expected.size) {
                correct++
                net += resolved.positive
            } else if (
                msqPolicy == MsqScoringPolicy.PARTIAL_STRICT &&
                expected.size >= 2 &&
                chosenWrong == 0 &&
                chosenCorrect in 1 until expected.size
            ) {
                partial++
                net += resolved.positive * Fraction.of(chosenCorrect.toLong(), expected.size.toLong())
            } else {
                incorrect++
                net -= resolved.negative
            }
        }

        return ExactPaperScore(
            netMarks = net,
            maxMarks = max,
            correctCount = correct,
            partialCount = partial,
            incorrectCount = incorrect,
            unansweredCount = unanswered
        )
    }
}
