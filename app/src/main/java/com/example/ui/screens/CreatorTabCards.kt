package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuestionPaper
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamDesignTokens
import com.example.ui.theme.contrastOn
import com.example.util.FeatureToggles
import com.example.util.NotesExtractionResult

@Composable
internal fun CreatorOverviewCard(
    paper: QuestionPaper?,
    colors: ExamColorPalette,
    tokens: ExamDesignTokens,
    onScanOmr: () -> Unit,
    onNavigateToMaster: () -> Unit,
    onNavigateToTests: () -> Unit,
    onNavigateToPrint: () -> Unit,
    onEditMetadata: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(tokens.cardBorderWidth, colors.border),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardElevation)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = tokens.cardPaddingHorizontal,
                vertical = tokens.cardPaddingVertical
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.teal.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Exam Tools & Diagnostics",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Active Set Inspector & Readability Settings",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Compact Protection Status Chip (placed below header so it never squeezes the title)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.greenLight,
                border = BorderStroke(0.6.dp, colors.green.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Active Set Protected",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.green,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Active Paper Metadata Banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(0.6.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = paper?.metadata?.title?.ifBlank { "No Question Set Loaded" } ?: "No Question Set Loaded",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (paper != null) {
                                Text(
                                    text = "${paper.metadata.subject.ifBlank { "General" }} • ${paper.metadata.topic.ifBlank { "All Topics" }}",
                                    fontSize = 12.sp,
                                    color = colors.inkMuted
                                )
                            }
                        }

                        if (paper != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.navyBanner
                            ) {
                                Text(
                                    text = paper.metadata.setNumber.ifBlank { "SET A" }.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.navyBannerText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick Action Navigation Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                    ) {
                        val scanBg = Color(0xFFBE185D)
                        val scanFg = contrastOn(scanBg)
                        Button(
                            onClick = onScanOmr,
                            shape = RoundedCornerShape(tokens.controlRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scanBg,
                                contentColor = scanFg
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("scan_omr_quick_button")
                        ) {
                            Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp), tint = scanFg)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan OMR", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = scanFg, maxLines = 1, softWrap = false)
                        }

                        val masterBtnBg = if (FeatureToggles.ENABLE_CAMERA_NOTES_SCANNER) colors.navyBanner else colors.primaryButtonBg
                        val masterBtnFg = contrastOn(masterBtnBg)
                        Button(
                            onClick = onNavigateToMaster,
                            shape = RoundedCornerShape(tokens.controlRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = masterBtnBg,
                                contentColor = masterBtnFg
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, modifier = Modifier.size(16.dp), tint = masterBtnFg)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Master View", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, color = masterBtnFg)
                        }

                        OutlinedButton(
                            onClick = onNavigateToTests,
                            shape = RoundedCornerShape(tokens.controlRadius),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.teal)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Practice Test", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }

                        OutlinedButton(
                            onClick = onNavigateToPrint,
                            shape = RoundedCornerShape(tokens.controlRadius),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.ink)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Print & OMR", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }

                        OutlinedButton(
                            onClick = onEditMetadata,
                            shape = RoundedCornerShape(tokens.controlRadius),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.inkMuted)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Edit Info", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CreatorNotesScannerCard(
    colors: ExamColorPalette,
    tokens: ExamDesignTokens,
    isOcrScanning: Boolean,
    onTakePhotoClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardElevation)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = tokens.cardPaddingHorizontal,
                vertical = tokens.cardPaddingVertical
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.teal.copy(alpha = 0.12f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Scan Handwritten Notes",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "On-device AI / OCR document recognition",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.greenLight,
                border = BorderStroke(0.5.dp, colors.green.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Offline OCR",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.green,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Capture a photo of handwritten question notes or printed test sheets. The offline OCR engine reconstructs MCQ statements, options (A)-(D), answer keys, and pedagogical explanations with zero API keys.",
                fontSize = 12.sp,
                color = colors.ink,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onTakePhotoClick,
                shape = RoundedCornerShape(tokens.controlRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryButtonBg,
                    contentColor = contrastOn(colors.primaryButtonBg)
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("capture_notes_scan_button")
            ) {
                if (isOcrScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scanning Notes...", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                } else {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Take Photo & Scan", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun CreatorBatchBackupHubCard(
    savedPapersCount: Int,
    colors: ExamColorPalette,
    tokens: ExamDesignTokens,
    context: Context,
    onImportFiles: () -> Unit,
    onExportCurrentPaperJson: () -> String?,
    onExportAllPapers: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(tokens.cardBorderWidth, colors.border),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardElevation)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = tokens.cardPaddingHorizontal,
                vertical = tokens.cardPaddingVertical
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(tokens.controlRadius),
                    color = colors.teal.copy(alpha = 0.12f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Safe Backup & Batch JSON Hub",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Import new sets to library without overwriting active paper",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacingSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val importBtnFg = contrastOn(colors.primaryButtonBg)
                // 1. Batch Import Files
                Button(
                    onClick = onImportFiles,
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryButtonBg,
                        contentColor = importBtnFg
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp), tint = importBtnFg)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Files", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = importBtnFg)
                }

                // 2. Export Current Paper
                OutlinedButton(
                    onClick = {
                        val json = onExportCurrentPaperJson()
                        if (!json.isNullOrBlank()) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("ExamSet JSON", json)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Current paper JSON copied to clipboard!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "No active paper to export.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.ink)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Export Paper", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.ink, maxLines = 1)
                }

                // 3. Batch Export All (streams directly to file & share sheet — avoids Binder clipboard limit)
                OutlinedButton(
                    onClick = {
                        if (savedPapersCount > 0) {
                            onExportAllPapers()
                        } else {
                            Toast.makeText(context, "No saved papers to export.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.green)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Export All ($savedPapersCount)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.green, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun CreatorScanResultDialog(
    result: NotesExtractionResult,
    paper: QuestionPaper?,
    colors: ExamColorPalette,
    onDismiss: () -> Unit,
    onAppendScannedQuestions: () -> Unit,
    onReplaceScannedPaper: () -> Unit
) {
    val parsedQuestions = result.parseResult?.paper?.questions ?: emptyList()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (result.isSuccess && parsedQuestions.isNotEmpty()) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = if (result.isSuccess && parsedQuestions.isNotEmpty()) colors.green else colors.amber,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (result.isSuccess && parsedQuestions.isNotEmpty()) "Notes Extracted (${parsedQuestions.size} Questions)" else "Scan Results",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (result.isSuccess && parsedQuestions.isNotEmpty()) {
                    Text(
                        text = "Successfully recognized ${parsedQuestions.size} questions from handwritten notes.",
                        fontSize = 13.sp,
                        color = colors.ink,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    parsedQuestions.take(5).forEach { q ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(0.6.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Q${q.num}. ${q.question}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "(A) ${q.options.a.take(25)}  (B) ${q.options.b.take(25)}",
                                    fontSize = 11.sp,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!q.correctAnswer.isNullOrBlank()) {
                                    Text(
                                        text = "Answer: (${q.correctAnswer})",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.green
                                    )
                                }
                            }
                        }
                    }

                    if (parsedQuestions.size > 5) {
                        Text(
                            text = "...and ${parsedQuestions.size - 5} more questions",
                            fontSize = 11.5.sp,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.amberLight,
                        border = BorderStroke(0.6.dp, colors.amber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = result.errorMessage
                                ?: "No structured MCQ questions could be identified in the captured photo. Please ensure clear lighting and legible (A)-(D) options.",
                            fontSize = 12.sp,
                            color = colors.amber,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    if (result.normalizedText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Recognized Text:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = result.normalizedText,
                                fontSize = 11.sp,
                                color = colors.ink,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (result.isSuccess && parsedQuestions.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (paper != null && paper.questions.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onAppendScannedQuestions,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("append_scanned_questions_button")
                        ) {
                            Text("Append", fontSize = 12.sp)
                        }
                    }

                    Button(
                        onClick = onReplaceScannedPaper,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                        modifier = Modifier.testTag("populate_scanned_paper_button")
                    ) {
                        Text(
                            if (paper != null && paper.questions.isNotEmpty()) "Replace Paper" else "Populate Paper",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("OK", color = colors.teal)
                }
            }
        },
        dismissButton = {
            if (result.isSuccess && parsedQuestions.isNotEmpty()) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        }
    )
}
