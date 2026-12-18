package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
// [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding() drops to 0dp on HyperOS Dialog overlays; use rememberStableSafeDrawingTopDp. Restore if: reverting to raw statusBarsPadding.
// import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.components.AttachmentEditorSection
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.util.AnswerKeyMatcher
import com.example.util.McqParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun AddQuestionDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val currentPaper by viewModel.currentPaper.collectAsStateWithLifecycle()
    val totalExistingQuestions = currentPaper?.questions?.size ?: 0

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Form Entry, 1: Paste & Append

    // Single Question Form State
    var questionText by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var optE by remember { mutableStateOf("") }
    var selectedAnswer by remember { mutableStateOf("A") }
    var explanationText by remember { mutableStateOf("") }
    var questionType by remember { mutableStateOf("Direct Fact") }

    var customDiagramUrl by remember { mutableStateOf<String?>(null) }
    var customDiagramLabel by remember { mutableStateOf<String?>(null) }
    var customFormula by remember { mutableStateOf<String?>(null) }

    // Batch Paste Text
    var pastedBatchText by remember { mutableStateOf("") }

    // Live Duplicate Question Check
    val duplicateNum = remember(questionText) {
        if (questionText.trim().length > 5) {
            viewModel.findDuplicateQuestionNumber(questionText)
        } else null
    }

    // Debounced real-time parser telemetry for Paste & Append tab
    val existingNorms = remember(currentPaper) {
        currentPaper?.questions?.map { viewModel.normalizeQuestionText(it.question) }?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    var parsedBatchResult by remember { mutableStateOf<com.example.model.ParseResult?>(null) }
    var isParsingBatch by remember { mutableStateOf(false) }

    LaunchedEffect(pastedBatchText) {
        if (pastedBatchText.isBlank()) {
            parsedBatchResult = null
            isParsingBatch = false
        } else {
            isParsingBatch = true
            delay(280L)
            val res = withContext(Dispatchers.Default) {
                McqParser.parseWithResult(pastedBatchText)
            }
            parsedBatchResult = res
            isParsingBatch = false
        }
    }

    val duplicatesCount = remember(parsedBatchResult, existingNorms) {
        parsedBatchResult?.paper?.questions?.count { q ->
            val norm = viewModel.normalizeQuestionText(q.question)
            norm.isNotBlank() && existingNorms.contains(norm)
        } ?: 0
    }
    val parsedQuestionsCount = parsedBatchResult?.paper?.questions?.size ?: 0
    val newQuestionsCount = (parsedQuestionsCount - duplicatesCount).coerceAtLeast(0)
    val nextStartNumber = totalExistingQuestions + 1
    val nextEndNumber = totalExistingQuestions + newQuestionsCount

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header Bar
                    Surface(
                        color = colors.surfaceVariant,
                        tonalElevation = 2.dp,
                        border = BorderStroke(0.5.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                // [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding() drops to 0dp on HyperOS Dialog overlays; use rememberStableSafeDrawingTopDp. Restore if: reverting to raw statusBarsPadding.
                                // .statusBarsPadding()
                                .padding(top = rememberStableSafeDrawingTopDp())
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Add Questions to Paper",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = "Current Set: ${currentPaper?.metadata?.title.takeIf { !it.isNullOrBlank() } ?: "Question Paper"} (Q1–Q$totalExistingQuestions)",
                                    fontSize = 11.5.sp,
                                    color = colors.muted
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (selectedTab == 1) {
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                            if (clipText.isNotBlank()) {
                                                pastedBatchText = clipText
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentPaste,
                                            contentDescription = "Paste from clipboard",
                                            tint = colors.teal
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = colors.muted
                                    )
                                }
                            }
                        }
                    }

                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = colors.surfaceVariant.copy(alpha = 0.5f),
                        contentColor = colors.tealDark,
                        edgePadding = 12.dp,
                        indicator = { tabPositions ->
                            if (selectedTab in tabPositions.indices) {
                                TabRowDefaults.SecondaryIndicator(
                                    Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                    color = colors.teal
                                )
                            }
                        }
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Manual Form", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Paste & Append", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            },
            bottomBar = {
                // Pinned Bottom Action Bar
                Surface(
                    color = colors.surfaceVariant,
                    tonalElevation = 3.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.navigationBars
                                    .union(WindowInsets.ime)
                                    .union(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            )
                    ) {
                        HorizontalDivider(color = colors.border, thickness = 0.8.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, colors.border),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Cancel", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }

                            if (selectedTab == 0) {
                                val canAdd = questionText.isNotBlank() && optA.isNotBlank() && optB.isNotBlank() && duplicateNum == null
                                Button(
                                    onClick = {
                                        val res = viewModel.addCustomQuestion(
                                            questionText = questionText,
                                            optionA = optA,
                                            optionB = optB,
                                            optionC = optC,
                                            optionD = optD,
                                            correctAnswer = selectedAnswer,
                                            explanation = explanationText,
                                            questionType = questionType,
                                            diagramUrl = customDiagramUrl,
                                            diagramLabel = customDiagramLabel,
                                            formula = customFormula,
                                            optionE = optE
                                        )
                                        if (res.first) {
                                            onDismiss()
                                        }
                                    },
                                    enabled = canAdd,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White)
                                ) {
                                    Text("Add Question", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                val buttonText = when {
                                    newQuestionsCount > 0 -> "Append $newQuestionsCount Questions (Q$nextStartNumber–Q$nextEndNumber)"
                                    parsedQuestionsCount > 0 && duplicatesCount == parsedQuestionsCount -> "All $parsedQuestionsCount Questions are Duplicates"
                                    else -> "Append Questions"
                                }
                                Button(
                                    onClick = {
                                        if (pastedBatchText.isNotBlank()) {
                                            viewModel.appendQuestionsFromRawText(pastedBatchText)
                                            onDismiss()
                                        }
                                    },
                                    enabled = pastedBatchText.isNotBlank() && (newQuestionsCount > 0 || parsedQuestionsCount == 0),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White)
                                ) {
                                    Text(buttonText, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                if (selectedTab == 0) {
                    // Manual Form
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Duplicate Question Warning Banner
                        if (duplicateNum != null) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFFEF2F2),
                                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Duplicate Detected! This question statement already exists as Q$duplicateNum in this paper.",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFB91C1C)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = questionText,
                                onValueChange = { questionText = it },
                                label = { Text("Question Statement / Stem *", fontSize = 11.sp) },
                                placeholder = { Text("Enter question statement...", fontSize = 11.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 4
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = optA,
                                    onValueChange = { optA = it },
                                    label = { Text("Option (A) *", fontSize = 10.5.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = optB,
                                    onValueChange = { optB = it },
                                    label = { Text("Option (B) *", fontSize = 10.5.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = optC,
                                    onValueChange = { optC = it },
                                    label = { Text("Option (C) *", fontSize = 10.5.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = optD,
                                    onValueChange = { optD = it },
                                    label = { Text("Option (D) *", fontSize = 10.5.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = optE,
                                onValueChange = { optE = it },
                                label = { Text("Option (E) (Optional - for 5-Option Exams)", fontSize = 10.5.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }

                        // Correct Answer Selector & Question Type (supports MSQ multi-key)
                        item {
                            val isAddMsq = AnswerKeyMatcher.isExplicitMsqType(questionType) ||
                                AnswerKeyMatcher.parseSelectedLetters(selectedAnswer).size >= 2
                            Column(modifier = Modifier.padding(top = 4.dp)) {
                                Text(
                                    text = if (isAddMsq) "Correct Answer Keys (Select all that apply):" else "Correct Answer Key:",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val keysToOffer = if (optE.isNotBlank()) listOf("A", "B", "C", "D", "E") else listOf("A", "B", "C", "D")
                                    keysToOffer.forEach { opt ->
                                        val isSel = if (isAddMsq) {
                                            AnswerKeyMatcher.containsOption(selectedAnswer, opt)
                                        } else {
                                            selectedAnswer == opt
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clickable {
                                                    if (isAddMsq) {
                                                        val next = AnswerKeyMatcher.toggleSelection(selectedAnswer, opt)
                                                        if (next.isNotBlank()) selectedAnswer = next
                                                    } else {
                                                        selectedAnswer = opt
                                                    }
                                                }
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(36.dp),
                                                shape = if (isAddMsq) RoundedCornerShape(tokens.controlRadius) else CircleShape,
                                                color = if (isSel) Color(0xFF059669) else colors.surfaceVariant,
                                                border = BorderStroke(1.dp, if (isSel) Color(0xFF047857) else colors.border)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = opt,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSel) Color.White else colors.inkBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Question Type Selector
                        item {
                            Column(modifier = Modifier.padding(top = 4.dp)) {
                                Text(
                                    text = "Question Type:",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf("Direct Fact", "Statement Based", "Assertion & Reason", "Multiple Select (MSQ)").forEach { type ->
                                        val isSel = questionType == type
                                        Surface(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    questionType = type
                                                    if (type != "Multiple Select (MSQ)") {
                                                        val single = AnswerKeyMatcher.parseSelectedLetters(selectedAnswer).firstOrNull() ?: "A"
                                                        selectedAnswer = single
                                                    }
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSel) Color(0xFF7E22CE) else colors.surfaceVariant,
                                            border = BorderStroke(0.5.dp, if (isSel) Color(0xFF6B21A8) else colors.border)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = type,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSel) Color.White else colors.ink,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = explanationText,
                                onValueChange = { explanationText = it },
                                label = { Text("Explanation (Optional)", fontSize = 11.sp) },
                                placeholder = { Text("Provide pedagogical rationale...", fontSize = 11.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 3
                            )
                        }

                        // Diagram, Chart, and Formula Attachment Editor
                        item {
                            AttachmentEditorSection(
                                diagramUrl = customDiagramUrl,
                                diagramLabel = customDiagramLabel,
                                formula = customFormula,
                                onDiagramChanged = { url, label ->
                                    customDiagramUrl = url
                                    customDiagramLabel = label
                                },
                                onFormulaChanged = { f ->
                                    customFormula = f
                                }
                            )
                        }
                    }
                } else {
                    // Batch Paste & Append with Real-Time Parser Telemetry & Duplicate Preview
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Telemetry & Parsing Status Chips
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceVariant,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.ContentPaste,
                                            contentDescription = null,
                                            tint = colors.teal,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Parser & Duplicate Telemetry",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold
                                        )
                                    }

                                    if (pastedBatchText.isNotBlank()) {
                                        TextButton(
                                            onClick = { pastedBatchText = "" },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.muted)
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Clear", fontSize = 11.sp, color = colors.muted)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                if (isParsingBatch) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.teal)
                                        Text("Analyzing pasted questions...", fontSize = 11.sp, color = colors.muted)
                                    }
                                } else if (pastedBatchText.isBlank()) {
                                    Text(
                                        text = "Paste questions in any standard format (questions, options, answers & solutions). Real-time telemetry will appear automatically.",
                                        fontSize = 11.sp,
                                        color = colors.muted,
                                        lineHeight = 15.sp
                                    )
                                } else {
                                    // Live metrics horizontal strip
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        // Parsed count
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (parsedQuestionsCount > 0) Color(0xFFEFF6FF) else Color(0xFFFEF2F2),
                                            border = BorderStroke(0.6.dp, if (parsedQuestionsCount > 0) Color(0xFFBFDBFE) else Color(0xFFFCA5A5))
                                        ) {
                                            Text(
                                                text = "$parsedQuestionsCount Questions Parsed",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (parsedQuestionsCount > 0) Color(0xFF1D4ED8) else Color(0xFFDC2626),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }

                                        // Keys count
                                        val keysCount = parsedBatchResult?.paper?.questions?.count { it.correctAnswer != null } ?: 0
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFF0FDF4),
                                            border = BorderStroke(0.6.dp, Color(0xFFBBF7D0))
                                        ) {
                                            Text(
                                                text = "$keysCount Answer Keys",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF15803D),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }

                                        // Explanations count
                                        val expCount = parsedBatchResult?.paper?.questions?.count { !it.explanation.isNullOrBlank() } ?: 0
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFF8FAFC),
                                            border = BorderStroke(0.6.dp, Color(0xFFCBD5E1))
                                        ) {
                                            Text(
                                                text = "$expCount Explanations",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF475569),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }

                                        // Duplicates status
                                        if (duplicatesCount > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = colors.amberLight,
                                                border = BorderStroke(0.6.dp, colors.amber.copy(alpha = 0.3f))
                                            ) {
                                                Text(
                                                    text = "$duplicatesCount Duplicate${if (duplicatesCount > 1) "s" else ""} (will be filtered)",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.amber,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }

                                        // Numbering range
                                        if (newQuestionsCount > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = colors.tealLight,
                                                border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.3f))
                                            ) {
                                                Text(
                                                    text = "Will append as Q$nextStartNumber – Q$nextEndNumber",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.tealDark,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Quick Format helper / Sample loader row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Batch Question Input",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        pastedBatchText = """
1. What is the SI unit of electric current?
(A) Volt
(B) Ampere
(C) Ohm
(D) Watt
Answer: B
Explanation: The SI unit of electric current is the ampere (A).

2. Which organelle is called the powerhouse of the cell?
(A) Nucleus
(B) Ribosome
(C) Mitochondria
(D) Golgi apparatus
Answer: C
Explanation: Mitochondria generate most of the cell's ATP.
                                        """.trimIndent()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Load Sample", fontSize = 11.sp, color = colors.teal)
                                }

                                TextButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                        if (clipText.isNotBlank()) {
                                            pastedBatchText = clipText
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.teal)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Paste", fontSize = 11.sp, color = colors.teal)
                                }
                            }
                        }

                        // Text area
                        OutlinedTextField(
                            value = pastedBatchText,
                            onValueChange = { pastedBatchText = it },
                            placeholder = {
                                Text(
                                    "1. Question text here...\n(A) Option 1\n(B) Option 2\n(C) Option 3\n(D) Option 4\nAnswer: B\nExplanation: Explanation text...",
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 220.dp, max = 340.dp)
                                .testTag("paste_append_text_field"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }
        }
    }
}
