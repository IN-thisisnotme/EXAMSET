package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.McqQuestion
import com.example.ui.components.AttachmentEditorSection
import com.example.ui.components.StructuredQuestionContent
import com.example.ui.theme.ExamTheme
import com.example.util.AnswerKeyMatcher

@Composable
internal fun MasterQuestionCard(
    question: McqQuestion,
    isEditProtected: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onSelectAnswer: (String) -> Unit,
    onUpdateQuestion: (McqQuestion) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    var isEditing by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // If edit protection is enabled, cancel inline editing immediately
    LaunchedEffect(isEditProtected) {
        if (isEditProtected) {
            isEditing = false
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFEF4444)) },
            title = { Text("Delete Question Q${question.num}?", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    "Are you sure you want to remove this question? Remaining questions will be automatically renumbered.",
                    fontSize = 12.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else tokens.cardElevation),
        border = BorderStroke(tokens.cardBorderWidth, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = tokens.cardPaddingHorizontal,
                vertical = tokens.cardPaddingVertical
            )
        ) {
            // Header Row: Q#, MSQ Badge (if MSQ), Missing Options, Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isMsqQuestion = AnswerKeyMatcher.isMultiSelect(question)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.navyBanner
                    ) {
                        Text(
                            text = "Q${question.num}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.navyBannerText,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (isMsqQuestion) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.amberLight,
                            border = BorderStroke(0.8.dp, colors.amber.copy(alpha = 0.7f)),
                            modifier = Modifier.testTag("master_msq_badge_${question.num}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckBox,
                                    contentDescription = null,
                                    tint = colors.amber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "MSQ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.amber,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (question.options.hasMissingOptions) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.amberLight,
                            border = BorderStroke(0.8.dp, colors.amber)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = colors.amber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Missing Option (${question.options.missingOptions.joinToString(",")})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.amber,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Control Icons only shown when Editing is active
                if (!isEditProtected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp), tint = colors.ink)
                        }
                        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp), tint = colors.ink)
                        }
                        IconButton(onClick = onDuplicate, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(18.dp), tint = colors.ink)
                        }
                        IconButton(onClick = { isEditing = !isEditing }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit Question",
                                tint = if (isEditing) colors.teal else colors.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.red, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Answer Key Display / Editor Row (Horizontally scrollable single line)
            if (isEditProtected) {
                // Read-only Answer Row (Protected against accidental touch)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .background(colors.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (question.correctAnswer != null) colors.green else colors.muted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Official Answer Key:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (!question.correctAnswer.isNullOrBlank()) {
                        val displayKey = AnswerKeyMatcher.formatKeyForDisplay(question.correctAnswer)
                            .ifBlank { question.correctAnswer.uppercase() }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.greenLight,
                            border = BorderStroke(0.8.dp, colors.green.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (AnswerKeyMatcher.parseSelectedLetters(question.correctAnswer).size >= 2) {
                                    "Options $displayKey"
                                } else {
                                    "Option $displayKey"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.green,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.amberLight,
                            border = BorderStroke(0.8.dp, colors.amber.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Not Set",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.amber,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                            )
                        }
                    }
                }
            } else {
                // Interactive Answer Key Selector Row (supports 1-tap MCQ or MSQ multi-key toggle)
                val isMsqNow = AnswerKeyMatcher.isMultiSelect(question)
                val keysToOffer = remember(question.options.e, question.correctAnswer) {
                    if (question.options.e.isNotBlank() || AnswerKeyMatcher.containsOption(question.correctAnswer, "E")) {
                        listOf("A", "B", "C", "D", "E")
                    } else {
                        listOf("A", "B", "C", "D")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .background(colors.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = colors.teal, modifier = Modifier.size(15.dp))
                        Text(
                            text = if (isMsqNow) "MSQ Keys:" else "Set Key:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Surface(
                            onClick = {
                                if (isMsqNow) {
                                    val firstKey = AnswerKeyMatcher.parseSelectedLetters(question.correctAnswer).firstOrNull()
                                    onUpdateQuestion(
                                        question.copy(
                                            questionType = "Direct Conceptual",
                                            correctAnswer = firstKey
                                        )
                                    )
                                } else {
                                    onUpdateQuestion(question.copy(questionType = "MSQ"))
                                }
                            },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (isMsqNow) colors.amberLight else colors.surface,
                            border = BorderStroke(0.9.dp, if (isMsqNow) colors.amber else colors.border),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("master_msq_toggle_${question.num}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (isMsqNow) "MSQ On" else "+ MSQ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMsqNow) colors.amber else colors.muted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        keysToOffer.forEach { opt ->
                            val isSelected = if (isMsqNow) {
                                AnswerKeyMatcher.containsOption(question.correctAnswer, opt)
                            } else {
                                question.correctAnswer.equals(opt, ignoreCase = true)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        if (isMsqNow) {
                                            val toggled = AnswerKeyMatcher.toggleSelection(question.correctAnswer, opt)
                                            onSelectAnswer(toggled.ifBlank { opt })
                                        } else {
                                            onSelectAnswer(opt)
                                        }
                                    }
                                    .testTag("master_key_opt_${opt}_q${question.num}")
                            ) {
                                Surface(
                                    modifier = Modifier.size(34.dp),
                                    shape = if (isMsqNow) RoundedCornerShape(tokens.controlRadius) else CircleShape,
                                    color = if (isSelected) Color(0xFF059669) else colors.surface,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (isSelected) Color(0xFF047857) else colors.border
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = opt,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else colors.inkBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!isEditing) {
                // Read-only Structured Content View
                StructuredQuestionContent(
                    question = question,
                    showAnswerIndicator = true,
                    showNumber = false,
                    showTypeBadge = false
                )
            } else {
                // Interactive Editing Mode
                var editedStem by remember { mutableStateOf(question.question) }
                var editedA by remember { mutableStateOf(question.options.a) }
                var editedB by remember { mutableStateOf(question.options.b) }
                var editedC by remember { mutableStateOf(question.options.c) }
                var editedD by remember { mutableStateOf(question.options.d) }
                var editedE by remember { mutableStateOf(question.options.e) }
                var editedExp by remember { mutableStateOf(question.explanation ?: "") }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editedStem,
                        onValueChange = {
                            editedStem = it
                            onUpdateQuestion(question.copy(question = it))
                        },
                        label = { Text("Question Stem / Statement", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = editedA,
                            onValueChange = {
                                editedA = it
                                onUpdateQuestion(question.copy(options = question.options.copy(a = it)))
                            },
                            label = { Text("(A)", fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editedB,
                            onValueChange = {
                                editedB = it
                                onUpdateQuestion(question.copy(options = question.options.copy(b = it)))
                            },
                            label = { Text("(B)", fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = editedC,
                            onValueChange = {
                                editedC = it
                                onUpdateQuestion(question.copy(options = question.options.copy(c = it)))
                            },
                            label = { Text("(C)", fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editedD,
                            onValueChange = {
                                editedD = it
                                onUpdateQuestion(question.copy(options = question.options.copy(d = it)))
                            },
                            label = { Text("(D)", fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (question.options.e.isNotBlank() || editedE.isNotBlank()) {
                        OutlinedTextField(
                            value = editedE,
                            onValueChange = {
                                editedE = it
                                onUpdateQuestion(question.copy(options = question.options.copy(e = it)))
                            },
                            label = { Text("(E)", fontSize = 10.sp) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = editedExp,
                        onValueChange = {
                            editedExp = it
                            onUpdateQuestion(question.copy(explanation = it))
                        },
                        label = { Text("Pedagogical Explanation", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Diagram, Chart, and Formula Attachment Editor
                    AttachmentEditorSection(
                        diagramUrl = question.diagramUrl,
                        diagramLabel = question.diagramLabel,
                        formula = question.formula,
                        onDiagramChanged = { url, label ->
                            onUpdateQuestion(question.copy(diagramUrl = url, diagramLabel = label))
                        },
                        onFormulaChanged = { f ->
                            onUpdateQuestion(question.copy(formula = f))
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { isEditing = false },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Done Editing", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
