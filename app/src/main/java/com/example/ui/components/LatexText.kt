package com.example.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.LatexHelper
import com.example.util.RichTextHelper


/**
 * Step 3: Dedicated LaTeX & Math-enabled Text Composable.
 * - Seamlessly parses and displays inline and display LaTeX math expressions ($...$, $$...$$).
 * - Automatic graceful fallback to standard RichText if no LaTeX or if any error occurs.
 */
@Composable
fun LatexText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    isBold: Boolean = false
) {
    val style = LocalTextStyle.current
    val targetFontSize = if (fontSize != TextUnit.Unspecified) fontSize else style.fontSize
    val cleanText = remember(text) {
        runCatching { LatexHelper.normalizeLatexAndMarkdown(text) }.getOrDefault(text)
    }
    val trimmed = cleanText.trim()
    val isPureDisplayMath = (trimmed.startsWith("\\[") && trimmed.endsWith("\\]")) ||
            (trimmed.startsWith("$$") && trimmed.endsWith("$$")) ||
            (trimmed.startsWith("\\begin{") && trimmed.contains("\\end{"))

    val effectiveLineHeight = when {
        lineHeight != TextUnit.Unspecified -> lineHeight
        targetFontSize != TextUnit.Unspecified -> (targetFontSize.value * 1.58f).sp
        else -> 23.sp
    }

    val render2DMath = remember(trimmed, isPureDisplayMath) {
        isPureDisplayMath && runCatching { MathFormulaParser.has2DMath(trimmed) }.getOrDefault(false)
    }

    if (render2DMath) {
        MathFormulaView(
            formula = trimmed,
            color = color,
            fontSize = targetFontSize,
            modifier = modifier.padding(vertical = 5.dp)
        )
    } else {
        val codeBg = ExamTheme.colors.surfaceVariant
        val annotatedString = remember(cleanText, color, targetFontSize, isBold, codeBg) {
            try {
                if (LatexHelper.hasLatex(cleanText)) {
                    LatexHelper.buildLatexAnnotatedString(
                        text = cleanText,
                        baseColor = color,
                        baseFontSize = targetFontSize,
                        isBold = isBold,
                        codeFontFamily = JetBrainsMonoFontFamily,
                        codeBackground = codeBg
                    )
                } else {
                    RichTextHelper.buildRichText(
                        text = cleanText,
                        baseColor = color,
                        baseFontSize = targetFontSize,
                        isBold = isBold,
                        codeFontFamily = JetBrainsMonoFontFamily,
                        codeBackground = codeBg
                    )
                }
            } catch (_: Throwable) {
                RichTextHelper.buildRichText(
                    text = cleanText,
                    baseColor = color,
                    baseFontSize = targetFontSize,
                    isBold = isBold,
                    codeFontFamily = JetBrainsMonoFontFamily,
                    codeBackground = codeBg
                )
            }
        }

        Text(
            text = annotatedString,
            modifier = modifier,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            lineHeight = effectiveLineHeight,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow
        )
    }
}
