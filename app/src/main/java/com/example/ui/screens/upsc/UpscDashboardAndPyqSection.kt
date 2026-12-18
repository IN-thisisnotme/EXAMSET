package com.example.ui.screens.upsc

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttemptEntity
import com.example.model.McqQuestion
import com.example.model.QuestionPaper
import com.example.model.UPSC_PRELIMS_SUBJECTS
import com.example.model.UpscPaperTarget
import com.example.model.UpscProfileState
import com.example.model.UpscPyqItem
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.UpscWorkspaceEngine

@Composable
internal fun UpscOverviewSection(
    parsedPapers: List<QuestionPaper>,
    currentPaper: QuestionPaper?,
    attempts: List<AttemptEntity>,
    upscProfileState: UpscProfileState,
    allItems: List<UpscPyqItem>,
    onOpenSection: (UpscWorkspaceSection) -> Unit,
    onCreateNewSet: () -> Unit,
    onImportVaultOrFile: () -> Unit,
    onOpenStudentPortal: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val gsCount = remember(allItems) { allItems.count { it.paperTarget == UpscPaperTarget.GS_PAPER_I } }
    val csatCount = remember(allItems) { allItems.count { it.paperTarget == UpscPaperTarget.CSAT_PAPER_II } }
    val unresolvedCount = remember(parsedPapers, attempts, upscProfileState.resolvedMistakeKeys) {
        UpscWorkspaceEngine.buildCandidatePool(
            sourcePapers = parsedPapers,
            attempts = attempts,
            profileState = upscProfileState,
            config = com.example.model.UpscCustomTestConfig(
                paperTarget = UpscPaperTarget.GS_PAPER_I,
                goal = com.example.model.UpscCustomGoalId.REVISE_MISTAKES
            )
        ).size + UpscWorkspaceEngine.buildCandidatePool(
            sourcePapers = parsedPapers,
            attempts = attempts,
            profileState = upscProfileState,
            config = com.example.model.UpscCustomTestConfig(
                paperTarget = UpscPaperTarget.CSAT_PAPER_II,
                goal = com.example.model.UpscCustomGoalId.REVISE_MISTAKES
            )
        ).size
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            UpscStatTile(
                label = "GS Paper I Qs",
                value = gsCount.toString(),
                subtitle = "+2, −2/3 exact",
                onClick = { onOpenSection(UpscWorkspaceSection.PYQ) },
                modifier = Modifier.weight(1f).testTag("upsc_stat_gs")
            )
            UpscStatTile(
                label = "CSAT Paper II Qs",
                value = csatCount.toString(),
                subtitle = "+2.5, −5/6 exact",
                onClick = { onOpenSection(UpscWorkspaceSection.PYQ) },
                modifier = Modifier.weight(1f).testTag("upsc_stat_csat")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            UpscStatTile(
                label = "Bookmarks",
                value = upscProfileState.bookmarkedQuestionKeys.size.toString(),
                subtitle = "Saved questions",
                onClick = { onOpenSection(UpscWorkspaceSection.DUE_AGAIN) },
                modifier = Modifier.weight(1f).testTag("upsc_stat_bookmarks")
            )
            UpscStatTile(
                label = "Mistakes Queue",
                value = unresolvedCount.toString(),
                subtitle = "Unresolved items",
                onClick = { onOpenSection(UpscWorkspaceSection.DUE_AGAIN) },
                modifier = Modifier.weight(1f).testTag("upsc_stat_mistakes")
            )
        }

        if (currentPaper != null) {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ACTIVE QUESTION SET",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark
                        )
                        Text(
                            text = "${currentPaper.metadata.title} (${currentPaper.questions.size} Qs)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onOpenStudentPortal,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.teal,
                            contentColor = contrastOn(colors.teal)
                        ),
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("upsc_resume_portal_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test Portal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (parsedPapers.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Your UPSC CSE Workspace is Ready",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                    Text(
                        text = "Import your UPSC Prelims GS I or CSAT II sets, paste structured MCQs, or restore a Backup Vault archive. No pre-baked copyrighted dumps are injected.",
                        fontSize = 12.sp,
                        color = colors.inkMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCreateNewSet,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.teal,
                                contentColor = contrastOn(colors.teal)
                            ),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("upsc_empty_create_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Create Set", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onImportVaultOrFile,
                            shape = RoundedCornerShape(tokens.controlRadius),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("upsc_empty_import_btn")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import / Vault", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            UpscActionCard(
                title = "3-Step Custom Test Builder",
                subtitle = "What → Questions → Start with exact GS I (+2, −2/3) & CSAT II (+2.5, −5/6) fractions",
                actionLabel = "Open Builder",
                onClick = { onOpenSection(UpscWorkspaceSection.BUILDER) },
                testTag = "upsc_quick_builder_btn"
            )
            UpscActionCard(
                title = "11-Subject Test Series",
                subtitle = "8 GS Paper I subjects + 3 CSAT Paper II sections with expandable topic counts",
                actionLabel = "Browse Series",
                onClick = { onOpenSection(UpscWorkspaceSection.TEST_SERIES) },
                testTag = "upsc_quick_series_btn"
            )
            UpscActionCard(
                title = "Prelims PYQ & Concept Links",
                subtitle = "Filter by year, subject & keyword and find related same-concept questions",
                actionLabel = "Open PYQ Browser",
                onClick = { onOpenSection(UpscWorkspaceSection.PYQ) },
                testTag = "upsc_quick_pyq_btn"
            )
        }
    }
}

@Composable
internal fun UpscPyqBrowserSection(
    parsedPapers: List<QuestionPaper>,
    allItems: List<UpscPyqItem>,
    onToggleBookmark: (String) -> Unit,
    onPracticePaper: (Long) -> Unit,
    onCreateNewSet: () -> Unit,
    onImportVaultOrFile: () -> Unit
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var paperFilter by rememberSaveable { mutableStateOf("ALL") }
    var yearFilter by rememberSaveable { mutableStateOf<Int?>(null) }
    var subjectFilter by rememberSaveable { mutableStateOf("ALL") }
    var bookmarksOnly by rememberSaveable { mutableStateOf(false) }
    var relatedSource by remember { mutableStateOf<McqQuestion?>(null) }

    val availableYears = remember(allItems) {
        allItems.mapNotNull { it.year }.distinct().sortedDescending()
    }

    val filtered = remember(allItems, searchQuery, paperFilter, yearFilter, subjectFilter, bookmarksOnly) {
        val q = searchQuery.trim()
        allItems.filter { item ->
            if (paperFilter != "ALL" && item.paperTarget.code != paperFilter) return@filter false
            if (yearFilter != null && item.year != yearFilter) return@filter false
            if (subjectFilter != "ALL" && item.subjectId != subjectFilter) return@filter false
            if (bookmarksOnly && !item.isBookmarked) return@filter false
            if (q.isNotEmpty()) {
                val hay = "${item.paperTitle} ${item.subjectName} ${item.question.question} ${item.question.explanation.orEmpty()}"
                if (!hay.contains(q, ignoreCase = true)) return@filter false
            }
            true
        }
    }

    if (relatedSource != null) {
        BackHandler { relatedSource = null }
        val related = remember(relatedSource, parsedPapers) {
            UpscWorkspaceEngine.findRelatedSameConceptQuestions(relatedSource!!, parsedPapers, limit = 6)
        }
        AlertDialog(
            onDismissRequest = { relatedSource = null },
            title = { Text("Related Same-Concept Questions (${related.size})", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (related.isEmpty()) {
                        Text(
                            text = "No overlapping concept questions found across your other imported sets yet.",
                            fontSize = 12.5.sp,
                            color = colors.inkMuted
                        )
                    } else {
                        related.forEach { rel ->
                            Surface(
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = colors.surfaceVariant,
                                border = BorderStroke(0.8.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${rel.subjectName} • ${rel.paperTitle}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark
                                    )
                                    Text(text = rel.question.question, fontSize = 12.sp, color = colors.inkBold)
                                    Text(
                                        text = "Key: ${rel.question.correctAnswer}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.green
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { relatedSource = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search question text, explanation, or set...", fontSize = 12.5.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search PYQs") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(tokens.controlRadius),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upsc_pyq_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ALL" to "All Papers", "GS_PAPER_I" to "GS I", "CSAT_PAPER_II" to "CSAT II").forEach { (code, label) ->
                FilterChip(
                    selected = paperFilter == code,
                    onClick = { paperFilter = code },
                    label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
            FilterChip(
                selected = bookmarksOnly,
                onClick = { bookmarksOnly = !bookmarksOnly },
                label = { Text("Bookmarked", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(15.dp)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            availableYears.forEach { yr ->
                FilterChip(
                    selected = yearFilter == yr,
                    onClick = { yearFilter = if (yearFilter == yr) null else yr },
                    label = { Text(yr.toString(), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = subjectFilter == "ALL",
                onClick = { subjectFilter = "ALL" },
                label = { Text("All Subjects", fontSize = 11.sp) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            UPSC_PRELIMS_SUBJECTS.forEach { sub ->
                FilterChip(
                    selected = subjectFilter == sub.id,
                    onClick = { subjectFilter = sub.id },
                    label = { Text(sub.name, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.tealLight),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (parsedPapers.isEmpty()) "No UPSC sets imported yet" else "No questions match current filters",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onCreateNewSet, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Create Set", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onImportVaultOrFile, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Import / Vault", fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            filtered.take(60).forEachIndexed { idx, item ->
                Surface(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = colors.surface,
                    border = BorderStroke(0.9.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildString {
                                        append(item.subjectName)
                                        if (item.year != null) append(" • ${item.year}")
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.tealDark
                                )
                                Text(
                                    text = item.paperTitle,
                                    fontSize = 10.5.sp,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onToggleBookmark(item.questionKey) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("upsc_pyq_bookmark_$idx")
                            ) {
                                Icon(
                                    imageVector = if (item.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = if (item.isBookmarked) "Remove bookmark" else "Bookmark question",
                                    tint = if (item.isBookmarked) colors.amber else colors.inkMuted
                                )
                            }
                        }

                        Text(
                            text = item.question.question,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.inkBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { relatedSource = item.question },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Related Concepts", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { onPracticePaper(item.paperId) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.teal,
                                    contentColor = contrastOn(colors.teal)
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Practice Set", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpscStatTile(
    label: String,
    value: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(tokens.cardRadius),
        color = colors.surface,
        border = BorderStroke(0.9.dp, colors.border),
        modifier = modifier.heightIn(min = 84.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.inkBold)
            Text(text = subtitle, fontSize = 10.5.sp, color = colors.tealDark)
        }
    }
}

@Composable
private fun UpscActionCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.cardRadius),
        color = colors.surface,
        border = BorderStroke(0.9.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.inkBold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, fontSize = 11.5.sp, color = colors.inkMuted)
            }
            Spacer(modifier = Modifier.width(10.dp))
            OutlinedButton(
                onClick = onClick,
                shape = RoundedCornerShape(tokens.controlRadius),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTag)
            ) {
                Text(actionLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.tealDark)
            }
        }
    }
}
