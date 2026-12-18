package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.MonospaceFontFamily
import com.example.util.QuestionFormatter

/**
 * Structured multi-statement MCQ card renderer (UPSC CSE Prelims "Statement I / II" and numbered
 * "Consider the following statements: 1. ... 2. ..."). Keeps statement badges distinct and legible.
 */
@Composable
fun StatementQuestionView(
    parts: QuestionFormatter.StatementQuestionParts,
    modifier: Modifier = Modifier,
    bodyFontSize: TextUnit = 16.sp,
    bodyLineHeight: TextUnit = 24.sp
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
    ) {
        if (!parts.leadIn.isNullOrBlank()) {
            LatexText(
                text = parts.leadIn,
                color = colors.inkBold,
                fontSize = bodyFontSize,
                isBold = true,
                lineHeight = bodyLineHeight
            )
        }

        Surface(
            shape = RoundedCornerShape(tokens.controlRadius),
            color = colors.surfaceVariant.copy(alpha = 0.42f),
            border = tokens.cardBorderStroke(colors) ?: BorderStroke(0.9.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                parts.statements.forEach { stmt ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.teal.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = stmt.label,
                                fontFamily = MonospaceFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (colors.isDark) colors.teal else colors.tealDark,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        LatexText(
                            text = stmt.text,
                            color = colors.inkBold,
                            fontSize = bodyFontSize,
                            isBold = false,
                            lineHeight = bodyLineHeight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (!parts.leadOut.isNullOrBlank()) {
            LatexText(
                text = parts.leadOut,
                color = colors.inkBold,
                fontSize = bodyFontSize,
                isBold = true,
                lineHeight = bodyLineHeight
            )
        }
    }
}
