package com.example.ui.screens.upsc

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperEntity
import com.example.data.StudyDocumentEntity
import com.example.data.StudyNoteEntity
import com.example.model.UpscSyllabusModuleId
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.UpscWorkspaceEngine

@Composable
internal fun UpscSyllabusModulesSection(
    savedPapers: List<PaperEntity>,
    studyNotes: List<StudyNoteEntity>,
    studyDocuments: List<StudyDocumentEntity>,
    onOpenPaper: (PaperEntity) -> Unit,
    onOpenNote: (Long) -> Unit,
    onOpenDocument: (String) -> Unit,
    onOpenPdfStudio: () -> Unit,
    onOpenRootKnowledge: () -> Unit,
    onCreateNewSet: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    val summaries = remember(savedPapers, studyNotes, studyDocuments) {
        UpscWorkspaceEngine.buildSyllabusModuleSummaries(savedPapers, studyNotes, studyDocuments)
    }
    val papersById = remember(savedPapers) { savedPapers.associateBy { it.id } }
    val notesById = remember(studyNotes) { studyNotes.associateBy { it.id } }
    val docsById = remember(studyDocuments) { studyDocuments.associateBy { it.id } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = colors.surface,
            border = BorderStroke(0.9.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Syllabus & Study Modules",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Links your imported sets, Knowledge notes, and study docs automatically.",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onOpenRootKnowledge,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("upsc_syllabus_knowledge_btn")
                    ) {
                        Text("Knowledge", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenPdfStudio,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("upsc_syllabus_pdf_studio_btn")
                    ) {
                        Text("PDF Studio", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        summaries.forEach { summary ->
            val mod = summary.module
            val totalItems = summary.matchingPapersCount + summary.matchingNotesCount + summary.matchingDocumentsCount
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface,
                border = BorderStroke(0.9.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = colors.tealLight,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = moduleIcon(mod),
                                    contentDescription = mod.title,
                                    tint = colors.tealDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mod.title,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = mod.subtitle,
                                fontSize = 11.sp,
                                color = colors.inkMuted
                            )
                        }
                    }

                    Text(
                        text = "${summary.matchingPapersCount} Sets • ${summary.matchingNotesCount} Notes • ${summary.matchingDocumentsCount} Docs",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark
                    )

                    summary.matchingPaperIds.take(2).mapNotNull { papersById[it] }.forEach { paper ->
                        Surface(
                            onClick = { onOpenPaper(paper) },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = colors.surfaceVariant,
                            border = BorderStroke(0.7.dp, colors.border),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = paper.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("Open Set", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.tealDark)
                            }
                        }
                    }

                    summary.matchingNoteIds.take(2).mapNotNull { notesById[it] }.forEach { note ->
                        Surface(
                            onClick = { onOpenNote(note.id) },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = colors.tealLight.copy(alpha = 0.6f),
                            border = BorderStroke(0.7.dp, colors.teal.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = note.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("Read Note", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.tealDark)
                            }
                        }
                    }

                    summary.matchingDocIds.take(2).mapNotNull { docsById[it] }.forEach { doc ->
                        Surface(
                            onClick = { onOpenDocument(doc.id) },
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = colors.amberLight.copy(alpha = 0.55f),
                            border = BorderStroke(0.7.dp, colors.amber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = doc.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("Open Doc", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                            }
                        }
                    }

                    if (totalItems == 0) {
                        Button(
                            onClick = onCreateNewSet,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.tealLight,
                                contentColor = colors.tealDark
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("upsc_syllabus_add_${mod.code}")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import or Create Material", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun moduleIcon(id: UpscSyllabusModuleId): ImageVector = when (id) {
    UpscSyllabusModuleId.NCERT_6_12 -> Icons.AutoMirrored.Filled.MenuBook
    UpscSyllabusModuleId.CONSTITUTION_INDIA -> Icons.Default.AccountBalance
    UpscSyllabusModuleId.MAPS_RIVERS -> Icons.Default.Map
    UpscSyllabusModuleId.CSAT_NOTES -> Icons.Default.Layers
    UpscSyllabusModuleId.MAINS_NOTES -> Icons.Default.Description
    UpscSyllabusModuleId.QUOTES_BANK -> Icons.Default.FormatQuote
}
