package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ExamTheme

@Composable
fun BulkMergeAnswersDialog(
    paper: com.example.model.QuestionPaper,
    onMerge: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current
    var pastedText by remember { mutableStateOf("") }

    val parsePreview = remember(pastedText) {
        if (pastedText.isBlank()) {
            Triple(emptyMap<Int, String>(), emptyMap<Int, String>(), emptyList<Int>())
        } else {
            val sanitized = com.example.util.McqParser.sanitizePastedText(pastedText)
            val (ans, exp, _) = com.example.util.McqParser.parseAnswersAndExplanations(sanitized)
            val existingNums = paper.questions.map { it.num }.toSet()
            val matchedNums = (ans.keys + exp.keys).filter { existingNums.contains(it) }.distinct().sorted()
            Triple(ans, exp, matchedNums)
        }
    }

    val answersFound = parsePreview.first.size
    val explanationsFound = parsePreview.second.size
    val matchedQuestions = parsePreview.third

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = ExamTheme.adaptive.dialogMaxWidthDp)
                .heightIn(max = 750.dp)
                .imePadding()
                .testTag("bulk_merge_answers_dialog"),
            shape = RoundedCornerShape(tokens.dialogRadius),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = colors.teal.copy(alpha = 0.12f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ListAlt,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Bulk Add Keys & Explanations",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Merge answer keys or explanations into Paper (${paper.questions.size} questions)",
                                fontSize = 11.5.sp,
                                color = colors.inkMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.inkMuted)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Paste your answer key, detailed explanations, or combined format below. Supports sequential 1..N, isolated middle ranges (e.g. Q25..Q40), escaped formats (1\\. B, 1/. B), markdown tables, and multi-language phase headers.",
                    fontSize = 12.sp,
                    color = colors.inkMuted,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Text field
                OutlinedTextField(
                    value = pastedText,
                    onValueChange = { pastedText = it },
                    placeholder = {
                        Text(
                            text = "Paste text here...\nExample formats:\n1. B  2. C  3. A  4. D\nor\nQ25. B — Detailed explanation...\nQ26. A — Detailed explanation...\nor\n1/. B\n2/. C",
                            fontSize = 12.sp,
                            color = colors.inkMuted.copy(alpha = 0.7f)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 160.dp, max = 280.dp)
                        .testTag("bulk_merge_input_field"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.teal,
                        unfocusedBorderColor = colors.border,
                        focusedContainerColor = colors.surfaceVariant.copy(alpha = 0.5f),
                        unfocusedContainerColor = colors.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.5.sp, color = colors.inkBold)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Paste from Clipboard & Clear buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            val clipMgr = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = clipMgr.primaryClip
                            if (clip != null && clip.itemCount > 0) {
                                pastedText = clip.getItemAt(0).text?.toString().orEmpty()
                            }
                        },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paste from Clipboard", fontSize = 11.5.sp)
                    }

                    if (pastedText.isNotBlank()) {
                        OutlinedButton(
                            onClick = { pastedText = "" },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", fontSize = 11.5.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live Diagnostic Summary Card
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (matchedQuestions.isNotEmpty()) colors.tealLight.copy(alpha = 0.5f) else colors.surfaceVariant
                    ),
                    border = BorderStroke(1.dp, if (matchedQuestions.isNotEmpty()) colors.teal.copy(alpha = 0.4f) else colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (matchedQuestions.isNotEmpty()) Icons.Default.CheckCircle else Icons.Default.Info,
                                contentDescription = null,
                                tint = if (matchedQuestions.isNotEmpty()) colors.teal else colors.inkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (pastedText.isBlank()) "Awaiting pasted content..."
                                else if (matchedQuestions.isNotEmpty()) "Ready to update ${matchedQuestions.size} questions"
                                else "No matching questions detected",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                        }

                        if (answersFound > 0 || explanationsFound > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "• Answer keys detected: $answersFound",
                                    fontSize = 11.5.sp,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = "• Explanations detected: $explanationsFound",
                                    fontSize = 11.5.sp,
                                    color = colors.inkBold
                                )
                            }
                            if (matchedQuestions.isNotEmpty()) {
                                val rangeStr = if (matchedQuestions.size == 1) "Q${matchedQuestions.first()}"
                                else "Q${matchedQuestions.first()}..Q${matchedQuestions.last()} (${matchedQuestions.size} total)"
                                Text(
                                    text = "Target questions in this paper: $rangeStr",
                                    fontSize = 11.sp,
                                    color = colors.teal,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", fontSize = 12.5.sp, color = colors.inkMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onMerge(pastedText) },
                        enabled = matchedQuestions.isNotEmpty(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                        modifier = Modifier.testTag("bulk_merge_apply_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (matchedQuestions.isNotEmpty()) "Apply Updates (${matchedQuestions.size} Questions)" else "Apply Updates",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
