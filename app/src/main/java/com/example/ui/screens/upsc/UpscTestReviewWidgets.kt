package com.example.ui.screens.upsc

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.McqQuestion
import com.example.model.QuestionPaper
import com.example.model.UpscProfileState
import com.example.ui.components.ExplanationTextOrTable
import com.example.ui.components.LatexText
import com.example.ui.components.StatementQuestionView
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.AnswerKeyMatcher
import com.example.util.QuestionFormatter
import com.example.util.UpscWorkspaceEngine

@Composable
fun UpscQuestionReviewFooter(
    question: McqQuestion,
    isMistake: Boolean,
    upscProfileState: UpscProfileState,
    onToggleBookmark: (String) -> Unit,
    onToggleMistakeResolved: (String) -> Unit,
    onOpenRelatedQuestions: (McqQuestion) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val qKey = remember(question.question) { UpscWorkspaceEngine.buildQuestionKey(question.question) }
    val isBookmarked = qKey in upscProfileState.bookmarkedQuestionKeys
    val isResolved = qKey in upscProfileState.resolvedMistakeKeys

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!question.explanation.isNullOrBlank()) {
            val structured = remember(question.explanation, question.correctAnswer) {
                UpscWorkspaceEngine.parseStructuredSolution(
                    question.explanation,
                    AnswerKeyMatcher.normalizeKey(question.correctAnswer).ifBlank { question.correctAnswer }
                )
            }
            if (structured.concept.isNotBlank()) {
                UpscSolutionSectionCard(
                    title = "CONCEPT",
                    body = structured.concept,
                    icon = Icons.Default.Lightbulb,
                    accent = colors.teal,
                    containerColor = colors.tealLight.copy(alpha = 0.25f)
                )
            }
            if (structured.optionByOption.isNotBlank()) {
                UpscSolutionSectionCard(
                    title = "OPTION-BY-OPTION",
                    body = structured.optionByOption,
                    icon = Icons.AutoMirrored.Filled.ListAlt,
                    accent = if (colors.isDark) Color(0xFF38BDF8) else Color(0xFF0369A1),
                    containerColor = colors.surfaceVariant.copy(alpha = 0.45f)
                )
            }
            if (structured.remember.isNotBlank()) {
                UpscSolutionSectionCard(
                    title = "REMEMBER",
                    body = structured.remember,
                    icon = Icons.Default.Psychology,
                    accent = colors.amber,
                    containerColor = colors.amberLight.copy(alpha = 0.45f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { onToggleBookmark(qKey) },
                shape = RoundedCornerShape(tokens.controlRadius),
                color = if (isBookmarked) colors.amber else colors.surfaceVariant,
                border = BorderStroke(1.dp, if (isBookmarked) colors.amber else colors.border),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("upsc_review_bookmark_${question.num}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove Bookmark" else "Bookmark Question",
                        tint = if (isBookmarked) contrastOn(colors.amber) else colors.inkBold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBookmarked) "Bookmarked" else "Bookmark",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isBookmarked) contrastOn(colors.amber) else colors.inkBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (isMistake) {
                Surface(
                    onClick = { onToggleMistakeResolved(qKey) },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = if (isResolved) colors.green else colors.surfaceVariant,
                    border = BorderStroke(1.dp, if (isResolved) colors.green else colors.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("upsc_understand_now_${question.num}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isResolved) Icons.Default.CheckCircle else Icons.Default.CheckCircleOutline,
                            contentDescription = if (isResolved) "Understood" else "Mark as understood",
                            tint = if (isResolved) contrastOn(colors.green) else colors.inkBold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isResolved) "Understood ✓" else "I understand this now",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isResolved) contrastOn(colors.green) else colors.inkBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Surface(
                onClick = { onOpenRelatedQuestions(question) },
                shape = RoundedCornerShape(tokens.controlRadius),
                color = colors.tealLight.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("upsc_related_questions_${question.num}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = "Related Questions",
                        tint = if (colors.isDark) colors.teal else colors.tealDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Related Questions",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (colors.isDark) colors.teal else colors.tealDark,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun UpscSolutionSectionCard(
    title: String,
    body: String,
    icon: ImageVector,
    accent: Color,
    containerColor: Color
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.controlRadius),
        color = containerColor,
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    letterSpacing = 0.5.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            ExplanationTextOrTable(
                text = body,
                color = colors.ink,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun UpscRelatedQuestionsDialog(
    sourceQuestion: McqQuestion,
    allParsedPapers: List<QuestionPaper>,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val relatedItems = remember(sourceQuestion, allParsedPapers) {
        UpscWorkspaceEngine.findRelatedSameConceptQuestions(sourceQuestion, allParsedPapers, 6)
    }
    val revealedMap = remember(sourceQuestion) { mutableStateMapOf<String, Boolean>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Related Same-Concept Questions",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Matched across your saved sets",
                        fontSize = 11.5.sp,
                        color = colors.muted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("upsc_related_dialog_close")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Related Questions", tint = colors.muted)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (relatedItems.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = colors.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(0.8.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No other saved sets share overlapping UPSC keywords with this question yet. Import or build more topic sets to surface same-concept matches.",
                            fontSize = 12.5.sp,
                            color = colors.muted,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    relatedItems.forEach { item ->
                        val revealed = revealedMap[item.questionKey] == true
                        val stmtParts = remember(item.question.question) {
                            QuestionFormatter.parseStatementQuestion(item.question.question)
                        }
                        Surface(
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = colors.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(0.9.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.subjectName}${item.year?.let { " • $it" } ?: ""}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.teal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(
                                    text = item.paperTitle,
                                    fontSize = 11.sp,
                                    color = colors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (stmtParts != null) {
                                    StatementQuestionView(
                                        parts = stmtParts,
                                        bodyFontSize = 13.5.sp,
                                        bodyLineHeight = 20.sp
                                    )
                                } else {
                                    LatexText(
                                        text = item.question.question,
                                        fontSize = 13.5.sp,
                                        color = colors.inkBold,
                                        lineHeight = 20.sp
                                    )
                                }
                                Surface(
                                    onClick = { revealedMap[item.questionKey] = !revealed },
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surface,
                                    border = BorderStroke(0.9.dp, colors.teal.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("upsc_related_reveal_${item.question.num}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (revealed) "Hide Key" else "Reveal Key",
                                            tint = colors.teal,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (revealed) "Hide Key" else "Reveal Key",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.teal
                                        )
                                    }
                                }
                                if (revealed) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.greenLight,
                                        border = BorderStroke(0.8.dp, colors.green.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Official Key: ${item.question.correctAnswer ?: "N/A"}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.green
                                            )
                                            if (!item.question.explanation.isNullOrBlank()) {
                                                ExplanationTextOrTable(
                                                    text = item.question.explanation,
                                                    fontSize = 12.5.sp,
                                                    lineHeight = 18.sp,
                                                    color = colors.ink
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close", fontWeight = FontWeight.Bold, color = colors.teal)
            }
        }
    )
}
