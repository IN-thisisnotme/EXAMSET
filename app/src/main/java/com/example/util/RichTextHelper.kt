package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

object RichTextHelper {

    private val SUB_MAP = mapOf(
        '₀' to '0', '₁' to '1', '₂' to '2', '₃' to '3', '₄' to '4',
        '₅' to '5', '₆' to '6', '₇' to '7', '₈' to '8', '₉' to '9',
        '₊' to '+', '₋' to '-', '₌' to '='
    )

    private val SUP_MAP = mapOf(
        '⁰' to '0', '¹' to '1', '²' to '2', '³' to '3', '⁴' to '4',
        '⁵' to '5', '⁶' to '6', '⁷' to '7', '⁸' to '8', '⁹' to '9',
        '⁺' to '+', '⁻' to '-', '⁼' to '='
    )

    /**
     * Converts unicode subscripts/superscripts to HTML tags for HTML export,
     * directly matching the Python generator's sanitize_sub_super().
     */
    fun sanitizeSubSuper(text: String): String {
        if (text.isEmpty()) return ""
        var result = text
        for ((subChar, regular) in SUB_MAP) {
            result = result.replace(subChar.toString(), "<sub>$regular</sub>")
        }
        for ((supChar, regular) in SUP_MAP) {
            result = result.replace(supChar.toString(), "<sup>$regular</sup>")
        }
        return result
    }

    private fun convertPairedDoubleUnderscoreBold(input: String): String {
        if (!input.contains("__")) return input
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val isOpen = i + 2 < input.length &&
                input[i] == '_' &&
                input[i + 1] == '_' &&
                (i == 0 || input[i - 1] != '_') &&
                !input[i + 2].isWhitespace() &&
                input[i + 2] != '_'
            if (isOpen) {
                var closeIdx = -1
                var scan = i + 2
                val scanLimit = minOf(input.length - 1, i + 2000)
                while (scan < scanLimit) {
                    if (input[scan] == '_' &&
                        input[scan + 1] == '_' &&
                        !input[scan - 1].isWhitespace() &&
                        input[scan - 1] != '_' &&
                        (scan + 2 >= input.length || input[scan + 2] != '_')
                    ) {
                        closeIdx = scan
                        break
                    }
                    scan++
                }
                if (closeIdx != -1) {
                    sb.append("<b>")
                    sb.append(input, i + 2, closeIdx)
                    sb.append("</b>")
                    i = closeIdx + 2
                    continue
                }
            }
            sb.append(input[i])
            i++
        }
        return sb.toString()
    }

    /**
     * Builds a Jetpack Compose AnnotatedString supporting:
     * - Unicode subscripts (₀-₉) and superscripts (⁰-⁹)
     * - HTML tags: <sub>, <sup>, <b>, <i>, <u>
     * - Markdown: **bold**, *italic*, `code`
     */
    fun buildRichText(
        text: String,
        baseColor: Color = Color.Unspecified,
        baseFontSize: TextUnit = 14.sp,
        isBold: Boolean = false,
        codeFontFamily: FontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
        codeBackground: Color = Color(0x18177E89)
    ): AnnotatedString {
        if (text.isEmpty()) return AnnotatedString("")

        return try {
            // Pre-normalize escaped markdown characters (\*\* -> **, \* -> *, \_\_ -> __, \| -> |)
            val prepared = text
                .replace("""\*\*""", "**")
                .replace("""\_\_""", "__")
                .replace(Regex("""(?<!\\)\\\*(?!\*)"""), "*")
                .replace("""\|""", "|")
                .replace(Regex("""(?m)^\|\s*([A-Za-z\u0900-\u097F\s&:\-]+?)\s*\|$""")) {
                    "**${it.groupValues[1]}**"
                }
                .replace(Regex("""(?<!\\),\s*\\+(?![a-zA-Z])\s*"""), ", ")

            // First convert raw Unicode sub/sup into standard tags so tokenizer can parse them uniformly
            val tagged = convertPairedDoubleUnderscoreBold(sanitizeSubSuper(prepared))

            buildAnnotatedString {
                // Tokenize by HTML tags and Markdown delimiters (**bold**, *italic*, `code`, <u>)
                val tokenRegex = Regex("""(<b>|</b>|<i>|</i>|<u>|</u>|<sub>|</sub>|<sup>|</sup>|\*\*|\*|`)""", RegexOption.IGNORE_CASE)
                val tokens = tokenRegex.split(tagged)
                val matches = tokenRegex.findAll(tagged).toList()

                var currentBold = isBold
                var currentItalic = false
                var currentUnderline = false
                var currentCode = false
                var currentSub = false
                var currentSup = false

                fun applyCurrentSpan(content: String) {
                    if (content.isEmpty()) return
                    val start = length
                    append(content)
                    val end = length

                    val resolvedSize = when {
                        currentSub || currentSup -> (baseFontSize.value * 0.72f).sp
                        currentCode -> (baseFontSize.value * 0.90f).sp
                        else -> baseFontSize
                    }

                    val style = SpanStyle(
                        color = baseColor,
                        fontFamily = if (currentCode) codeFontFamily else null,
                        background = if (currentCode) codeBackground else Color.Unspecified,
                        fontWeight = if (currentBold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (currentItalic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = if (currentUnderline) TextDecoration.Underline else null,
                        fontSize = resolvedSize,
                        baselineShift = when {
                            currentSub -> BaselineShift(-0.22f)
                            currentSup -> BaselineShift(0.35f)
                            else -> BaselineShift.None
                        }
                    )
                    addStyle(style, start, end)
                }

                for (i in tokens.indices) {
                    applyCurrentSpan(tokens[i])

                    if (i < matches.size) {
                        val tag = matches[i].value.lowercase()
                        when (tag) {
                            "<b>", "**" -> currentBold = !currentBold
                            "</b>" -> currentBold = isBold
                            "<i>", "*" -> currentItalic = !currentItalic
                            "</i>" -> currentItalic = false
                            "<u>" -> currentUnderline = true
                            "</u>" -> currentUnderline = false
                            "`" -> currentCode = !currentCode
                            "<sub>" -> currentSub = true
                            "</sub>" -> currentSub = false
                            "<sup>" -> currentSup = true
                            "</sup>" -> currentSup = false
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            AnnotatedString(text)
        }
    }
}
