package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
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
// [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding() drops to 0dp on HyperOS overlays; use rememberStableSafeDrawingTopDp. Restore if: reverting to raw statusBarsPadding.
// import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperEntity
import com.example.model.ExamConfig
import com.example.model.FolderItem
import com.example.model.PaperCategory
import com.example.model.PromptPreset
import com.example.model.QuestionPaper
import com.example.model.QuestionPromptConfig
import com.example.ui.screens.DismissibleFormatTipBanner
import com.example.ui.theme.ExamTheme
import com.example.util.CameraCaptureHelper
import com.example.util.FeatureToggles
import com.example.util.FolderPathHelper
import com.example.util.HandwrittenNotesExtractor
import com.example.util.McqParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(
    ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)
@Composable
fun InputBottomSheet(
    initialText: String,
    initialSubject: String = "",
    initialFolderId: String? = null,
    savedPapers: List<PaperEntity> = emptyList(),
    folders: List<FolderItem> = emptyList(),
    onDismiss: () -> Unit,
    onGenerate: (
        text: String,
        title: String,
        subject: String,
        topic: String,
        setNumber: String,
        targetFolderId: String?,
        durationMinutes: Int,
        positiveMarks: Double,
        negativeMarks: Double,
        unattendedMarks: Double,
        manualCategory: String
    ) -> Unit,
    onGenerateConfig: ((ExamConfig) -> Unit)? = null,
    onPickFile: () -> Unit,
    onLoadSample: (Int) -> Unit,
    onOpenPromptBuilder: (() -> Unit)? = null,
    promptPresets: List<PromptPreset> = emptyList(),
    activeQuestionPresetId: String? = null,
    onSelectQuestionPreset: (PromptPreset) -> Unit = {},
    onSaveNewQuestionPreset: (String, QuestionPromptConfig) -> Unit = { _, _ -> },
    onUpdateQuestionPreset: (String, String?, QuestionPromptConfig) -> Unit = { _, _, _ -> },
    onRenamePromptPreset: (String, String) -> Unit = { _, _ -> },
    onDuplicatePromptPreset: (String) -> Unit = {},
    onTogglePinPromptPreset: (String) -> Unit = {},
    onDeletePromptPreset: (String) -> Unit = {},
    onClearQuestionPreset: () -> Unit = {},
    showFormatTip: Boolean = false,
    onDismissFormatTip: () -> Unit = {},
    onOpenAppGuide: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = ExamTheme.colors
    val haptic = LocalHapticFeedback.current
    var textInput by remember(initialText) { mutableStateOf(initialText) }
    var inputContentFormat by remember { mutableStateOf("Text / Aiken") }

    // Auto-detect format when input is pasted or updated
    LaunchedEffect(textInput) {
        val trimmed = textInput.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[") || trimmed.startsWith("```json")) {
            inputContentFormat = "JSON Format"
        } else if (trimmed.contains("|") && trimmed.lines().count { it.contains("|") } >= 2) {
            inputContentFormat = "Markdown Table / CSV"
        }
    }

    // Debounced background preview parsing metrics to prevent UI freezes on large pastes
    var parsedPreview by remember { mutableStateOf<QuestionPaper?>(null) }
    var isParsingPreview by remember { mutableStateOf(false) }
    var isTextAreaExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(textInput) {
        if (textInput.isBlank()) {
            parsedPreview = null
            isParsingPreview = false
        } else {
            isParsingPreview = true
            delay(280L) // Debounce so typing or pasting massive text is smooth & non-blocking
            val result = withContext(Dispatchers.Default) {
                McqParser.parse(textInput)
            }
            parsedPreview = result
            isParsingPreview = false
        }
    }

    // Categorization & Set No fields
    val cleanInitialFolderId = initialFolderId?.trim()?.takeIf { it.isNotBlank() && it != "all" }
    val resolvedInitialSubject = remember(initialSubject, cleanInitialFolderId, folders) {
        initialSubject.trim().ifBlank {
            if (cleanInitialFolderId != null) {
                getFolderPathSegments(cleanInitialFolderId, folders).joinToString(" > ")
            } else ""
        }
    }

    var customTitle by remember { mutableStateOf("") }
    var customSubject by remember(resolvedInitialSubject, cleanInitialFolderId) {
        mutableStateOf(resolvedInitialSubject)
    }
    var customTopic by remember { mutableStateOf("") }
    var hasManuallyEditedSubject by remember(resolvedInitialSubject, cleanInitialFolderId) {
        mutableStateOf(false)
    }
    var hasManuallyEditedSetNumber by remember(resolvedInitialSubject, cleanInitialFolderId) {
        mutableStateOf(false)
    }

    // Always resolve the actual destination folder where this set will be saved
    val resolvedTargetFolderId by remember(customSubject, folders, cleanInitialFolderId, resolvedInitialSubject) {
        derivedStateOf {
            val curSegs = parseSubjectSegments(customSubject)
            val initSegs = parseSubjectSegments(resolvedInitialSubject)
            if (cleanInitialFolderId != null && curSegs.isNotEmpty() && subjectSegmentsMatch(curSegs, initSegs)) {
                cleanInitialFolderId
            } else if (curSegs.isNotEmpty()) {
                resolveFolderBySubjectPath(customSubject, folders)?.id
            } else {
                null
            }
        }
    }

    val recommendedSetNumber by remember(customSubject, savedPapers, resolvedTargetFolderId, folders) {
        derivedStateOf {
            computeNextSetForSubject(
                subject = customSubject,
                papers = savedPapers,
                targetFolderId = resolvedTargetFolderId,
                folders = folders
            )
        }
    }

    var customSetNumber by remember(resolvedInitialSubject, cleanInitialFolderId) {
        mutableStateOf(
            computeNextSetForSubject(
                subject = resolvedInitialSubject,
                papers = savedPapers,
                targetFolderId = cleanInitialFolderId ?: resolveFolderBySubjectPath(resolvedInitialSubject, folders)?.id,
                folders = folders
            )
        )
    }

    LaunchedEffect(recommendedSetNumber, hasManuallyEditedSetNumber) {
        if (!hasManuallyEditedSetNumber) {
            customSetNumber = recommendedSetNumber
        }
    }

    var selectedCategory by remember { mutableStateOf(PaperCategory.AUTO) }
    var customDurationMinutesStr by remember { mutableStateOf("60") }
    var customPositiveMarksStr by remember { mutableStateOf("4.0") }
    var customNegativeMarksStr by remember { mutableStateOf("1.0") }
    var customUnattendedMarksStr by remember { mutableStateOf("0.0") }
    var showCategorizationSection by remember { mutableStateOf(false) }
    var isSubjectDropdownOpen by remember { mutableStateOf(false) }
    var activeSheetTab by remember { mutableStateOf(0) } // 0: Input/Paste, 1: Prompt Generator

    // AI Prompt Generator Form State
    var promptMcqCount by remember { mutableStateOf("20") }
    var promptExam by remember { mutableStateOf("") }
    var promptSubject by remember { mutableStateOf("") }
    var promptTopic by remember { mutableStateOf("") }
    var promptQuestionLanguage by remember { mutableStateOf("English") }
    var promptExplanationChoice by remember { mutableStateOf("Same as Question") }
    var promptCustomExplanationLanguage by remember { mutableStateOf("") }
    var promptSyllabus by remember { mutableStateOf("based on new syllabus") }
    var promptDifficulty by remember { mutableStateOf("Moderate") }
    var promptQuestionType by remember { mutableStateOf("Mixed Formats") }
    var promptExplainAllFourOptions by remember { mutableStateOf(true) }
    var promptIncludeFormulasAndDiagrams by remember { mutableStateOf(true) }
    // Format & Quantity Correction Rule (Disabled by default: Unrestricted Full Stream)
    var promptEnableQuantityCorrectionRule by remember { mutableStateOf(false) }
    var localActiveQuestionPresetId by remember(activeQuestionPresetId) { mutableStateOf(activeQuestionPresetId) }
    var clearedSheetPromptUndo by remember { mutableStateOf<Triple<QuestionPromptConfig, String, String?>?>(null) }

    fun currentSheetQuestionConfig(): QuestionPromptConfig = QuestionPromptConfig(
        examType = promptExam,
        subject = promptSubject,
        questionCount = promptMcqCount.toIntOrNull()?.coerceIn(5, 200) ?: 20,
        difficulty = promptDifficulty,
        questionType = promptQuestionType,
        questionLanguage = promptQuestionLanguage,
        explanationChoice = promptExplanationChoice,
        customExplanationLanguage = promptCustomExplanationLanguage,
        explainAllFourOptions = promptExplainAllFourOptions,
        includeFormulasAndDiagrams = promptIncludeFormulasAndDiagrams,
        enableQuantityCorrectionRule = promptEnableQuantityCorrectionRule
    ).normalized()

    fun applySheetQuestionConfig(cfg: QuestionPromptConfig, preserveTopic: Boolean = true) {
        val c = cfg.normalized()
        promptExam = c.examType
        promptSubject = c.subject
        if (!preserveTopic) promptTopic = ""
        promptMcqCount = c.questionCount.toString()
        promptDifficulty = c.difficulty
        promptQuestionType = c.questionType
        promptQuestionLanguage = c.questionLanguage
        promptExplanationChoice = c.explanationChoice
        promptCustomExplanationLanguage = c.customExplanationLanguage
        promptExplainAllFourOptions = c.explainAllFourOptions
        promptIncludeFormulasAndDiagrams = c.includeFormulasAndDiagrams
        promptEnableQuantityCorrectionRule = c.enableQuantityCorrectionRule
    }

    val effectivePromptExplanationLanguage by remember(promptQuestionLanguage, promptExplanationChoice, promptCustomExplanationLanguage) {
        derivedStateOf {
            val q = promptQuestionLanguage.trim().ifBlank { "English" }
            val customLang = promptCustomExplanationLanguage.trim()
            when (promptExplanationChoice) {
                "Same as Question" -> "$q (same language as the questions)"
                "Bilingual" -> {
                    if (q.equals("English", ignoreCase = true)) {
                        if (customLang.isNotBlank()) "Bilingual (English & $customLang)"
                        else "Bilingual (English & Second Language)"
                    } else {
                        val secondLang = customLang.ifBlank { "English" }
                        "Bilingual ($secondLang & $q)"
                    }
                }
                "English" -> "English"
                "Hindi" -> "Hindi"
                "Custom" -> customLang.ifBlank { q }
                else -> promptExplanationChoice
            }
        }
    }

    // Auto-fill suggested metadata when text changes if fields are currently empty.
    // Never override folder-derived Set Number with stale/default metadata from pasted text.
    LaunchedEffect(parsedPreview) {
        parsedPreview?.let { preview ->
            if (customTitle.isBlank() && preview.metadata.title != "MCQ Practice Set") {
                customTitle = preview.metadata.title
            }
            if (customSubject.isBlank() &&
                !hasManuallyEditedSubject &&
                cleanInitialFolderId == null &&
                preview.metadata.subject != "General Studies"
            ) {
                customSubject = preview.metadata.subject
            }
            if (customTopic.isBlank() && preview.metadata.topic.isNotBlank()) {
                customTopic = preview.metadata.topic
            }
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val columnScrollState = rememberScrollState()
    // Measured height of the visible scroll area between TopBar and BottomBar
    var scrollViewportPx by remember { mutableIntStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    // Floating scroll indicator for text box: visible only while scrolling, auto-hides after a few moments
    var isTextBoxScrolling by remember { mutableStateOf(false) }
    var textBoxScrollHideJob by remember { mutableStateOf<Job?>(null) }

    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var isOcrScanning by remember { mutableStateOf(false) }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { isSaved ->
        val uriToProcess = pendingCameraUri
        pendingCameraUri = null
        if (isSaved && uriToProcess != null) {
            isOcrScanning = true
            coroutineScope.launch {
                val result = HandwrittenNotesExtractor.extractFromImageUri(context, uriToProcess)
                isOcrScanning = false
                if (result.isSuccess && result.normalizedText.isNotBlank()) {
                    textInput = if (textInput.isBlank()) result.normalizedText else "$textInput\n\n${result.normalizedText}"
                    Toast.makeText(
                        context,
                        "Recognized ${result.parseResult?.paper?.questions?.size ?: 0} questions from handwritten notes!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        result.errorMessage ?: "Could not recognize handwritten questions. Try clearer lighting.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Dedicated nested scroll connection on the text field:
    // Scrolling inside the text area scrolls the text smoothly and exposes the floating scrollbar indicator.
    val textFieldNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (kotlin.math.abs(available.y) > 0.5f) {
                    isTextBoxScrolling = true
                    textBoxScrollHideJob?.cancel()
                    textBoxScrollHideJob = coroutineScope.launch {
                        delay(1500L)
                        isTextBoxScrolling = false
                    }
                }
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (kotlin.math.abs(consumed.y) > 0.5f || kotlin.math.abs(available.y) > 0.5f) {
                    isTextBoxScrolling = true
                    textBoxScrollHideJob?.cancel()
                    textBoxScrollHideJob = coroutineScope.launch {
                        delay(1500L)
                        isTextBoxScrolling = false
                    }
                }
                return Offset.Zero
            }
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                isTextBoxScrolling = true
                textBoxScrollHideJob?.cancel()
                textBoxScrollHideJob = coroutineScope.launch {
                    delay(1500L)
                    isTextBoxScrolling = false
                }
                return available
            }
        }
    }

    val existingPapersInDestination = remember(savedPapers, customSubject, resolvedTargetFolderId, folders) {
        savedPapers.filter { p ->
            paperBelongsToDestination(
                paper = p,
                subject = customSubject,
                targetFolderId = resolvedTargetFolderId,
                folders = folders
            )
        }
    }
    val isSetDuplicate = remember(existingPapersInDestination, customSetNumber) {
        existingPapersInDestination.any { p ->
            isSetNumberMatch(p.setNumber, customSetNumber)
        }
    }
    val canGenerate = textInput.isNotBlank() && !isSetDuplicate

    val parsedCount = promptMcqCount.trim().toIntOrNull() ?: 20
    val fullPrompt = remember(
        parsedCount,
        promptExam,
        promptSubject,
        promptTopic,
        promptQuestionLanguage,
        promptExplanationChoice,
        effectivePromptExplanationLanguage,
        promptDifficulty,
        promptQuestionType,
        promptExplainAllFourOptions,
        promptIncludeFormulasAndDiagrams,
        promptEnableQuantityCorrectionRule
    ) {
        buildSheetQuestionPrompt(
            countVal = parsedCount,
            promptExam = promptExam,
            promptSubject = promptSubject,
            promptTopic = promptTopic,
            promptQuestionLanguage = promptQuestionLanguage,
            promptExplanationChoice = promptExplanationChoice,
            effectivePromptExplanationLanguage = effectivePromptExplanationLanguage,
            promptDifficulty = promptDifficulty,
            promptQuestionType = promptQuestionType,
            promptExplainAllFourOptions = promptExplainAllFourOptions,
            promptIncludeFormulasAndDiagrams = promptIncludeFormulasAndDiagrams,
            promptEnableQuantityCorrectionRule = promptEnableQuantityCorrectionRule
        )
    }

    val headerGradient = remember(colors.isDark) {
        Brush.horizontalGradient(
            colors = listOf(colors.teal, colors.navyBanner)
        )
    }

    val tokens = ExamTheme.tokens
    var showDiscardDraftConfirm by remember { mutableStateOf(false) }
    val requestCloseSheet = {
        keyboardController?.hide()
        if (textInput.isNotBlank()) {
            showDiscardDraftConfirm = true
        } else {
            onDismiss()
        }
    }

    BackHandler {
        requestCloseSheet()
    }

    if (showDiscardDraftConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDiscardDraftConfirm = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(tokens.dialogRadius),
            title = {
                Text(
                    text = "Discard Unsaved Draft?",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )
            },
            text = {
                Text(
                    text = "You have unsubmitted MCQ text in the editor. Closing now will discard your current draft.",
                    fontSize = 13.5.sp,
                    color = colors.ink
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDraftConfirm = false
                        onDismiss()
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.red,
                        contentColor = com.example.ui.theme.contrastOn(colors.red)
                    ),
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) {
                    Text("Discard Draft", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDiscardDraftConfirm = false },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) {
                    Text("Keep Editing", fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                }
            }
        )
    }

    // Activity-hosted full-screen Material 3 Sheet (NO Dialog window) so status, nav & IME insets never clip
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
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = colors.surfaceVariant,
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            // [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding() drops to 0dp on HyperOS overlays; use rememberStableSafeDrawingTopDp. Restore if: reverting to raw statusBarsPadding.
                            // .statusBarsPadding()
                            .padding(top = rememberStableSafeDrawingTopDp())
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(headerGradient)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = requestCloseSheet,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("close_sheet_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = colors.inkBold
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "Create Question Set",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Paste text, import file (.txt/.md), or build AI prompt",
                                    fontSize = 11.5.sp,
                                    color = colors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                    if (clipText.isNotBlank()) {
                                        activeSheetTab = 0
                                        textInput = clipText
                                        Toast.makeText(context, "Pasted text from clipboard", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("paste_clipboard_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = "Paste from clipboard",
                                    tint = colors.teal
                                )
                            }
                        }
                        HorizontalDivider(color = colors.border, thickness = 0.8.dp)
                    }
                }
            },
            bottomBar = {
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
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalDivider(color = colors.border, thickness = 0.8.dp)
                        Column(
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxWidth()
                        ) {
                            if (activeSheetTab == 0) {
                                if (isSetDuplicate) {
                                    Surface(
                                        color = colors.red.copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Warning,
                                                    contentDescription = null,
                                                    tint = colors.red,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Set $customSetNumber already exists in ${customSubject.trim().ifBlank { "this folder" }}",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.red,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Edit Set #",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.tealDark,
                                                modifier = Modifier.clickable {
                                                    showCategorizationSection = true
                                                    coroutineScope.launch {
                                                        columnScrollState.animateScrollTo(0)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            keyboardController?.hide()
                                            focusManager.clearFocus(force = true)
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                        border = BorderStroke(1.dp, colors.border),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(0.75f)
                                            .heightIn(min = 48.dp)
                                            .testTag("cancel_sheet_button")
                                    ) {
                                        Text(
                                            text = "Cancel",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { textInput = "" },
                                        enabled = textInput.isNotBlank(),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                        border = BorderStroke(1.dp, colors.border),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(0.75f)
                                            .heightIn(min = 48.dp)
                                            .testTag("clear_text_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "Clear",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            if (canGenerate) {
                                                keyboardController?.hide()
                                                focusManager.clearFocus(force = true)
                                                val cleanSubject = if (customSubject.contains("//")) {
                                                    customSubject.trim()
                                                } else {
                                                    FolderPathHelper.normalizeFolderPath(customSubject)
                                                }
                                                val parsedDuration = customDurationMinutesStr.toIntOrNull()?.coerceIn(5, 360) ?: 60
                                                val parsedPosMarks = customPositiveMarksStr.toDoubleOrNull()?.coerceIn(0.25, 20.0) ?: 4.0
                                                val parsedNegMarks = customNegativeMarksStr.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: 1.0
                                                val parsedUnkMarks = customUnattendedMarksStr.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: 0.0
                                                val effectiveSet = customSetNumber.trim().ifBlank { recommendedSetNumber }

                                                onGenerate(
                                                    textInput,
                                                    customTitle,
                                                    cleanSubject,
                                                    customTopic,
                                                    effectiveSet,
                                                    resolvedTargetFolderId,
                                                    parsedDuration,
                                                    parsedPosMarks,
                                                    parsedNegMarks,
                                                    parsedUnkMarks,
                                                    selectedCategory.code
                                                )
                                                onDismiss()
                                            }
                                        },
                                        enabled = canGenerate,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.navyBanner,
                                            contentColor = colors.navyBannerText,
                                            disabledContainerColor = colors.surface,
                                            disabledContentColor = colors.muted
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1.5f)
                                            .heightIn(min = 48.dp)
                                            .testTag("generate_paper_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        val previewQuestionCount = parsedPreview?.questions?.size ?: 0
                                        Text(
                                            text = if (isSetDuplicate) {
                                                "Duplicate Set"
                                            } else if (previewQuestionCount > 0) {
                                                "Generate ($previewQuestionCount)"
                                            } else {
                                                "Generate & Save"
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clip = android.content.ClipData.newPlainText("ExamSet Prompt", fullPrompt)
                                            clipboard?.setPrimaryClip(clip)
                                            Toast.makeText(context, "Prompt copied! Paste it into your AI assistant.", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.navyBanner,
                                            contentColor = colors.navyBannerText
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("copy_prompt_button")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Copy Prompt",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { activeSheetTab = 0 },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = colors.tealDark,
                                            containerColor = colors.surface
                                        ),
                                        border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("switch_to_input_tab_button")
                                    ) {
                                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.teal)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Paste Response",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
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
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .onSizeChanged { scrollViewportPx = it.height }
                        .padding(horizontal = 16.dp)
                        .verticalScroll(columnScrollState)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Tab Bar: "Paste / Input MCQs" and "AI Prompt Generator"
                    ScrollableTabRow(
                        selectedTabIndex = activeSheetTab,
                        containerColor = colors.surfaceVariant,
                        contentColor = colors.inkBold,
                        edgePadding = 4.dp,
                        divider = {},
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier
                                    .tabIndicatorOffset(tabPositions[activeSheetTab])
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)),
                                color = colors.teal,
                                height = 3.dp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Tab(
                            selected = activeSheetTab == 0,
                            onClick = { activeSheetTab = 0 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.EditNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp),
                                        tint = if (activeSheetTab == 0) colors.teal else colors.muted
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Paste / Input",
                                        fontSize = 13.sp,
                                        fontWeight = if (activeSheetTab == 0) FontWeight.Bold else FontWeight.Medium,
                                        color = if (activeSheetTab == 0) colors.inkBold else colors.muted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        )
                        Tab(
                            selected = activeSheetTab == 1,
                            onClick = { activeSheetTab = 1 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (activeSheetTab == 1) colors.teal else colors.muted
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "AI Prompt Generator",
                                        fontSize = 13.sp,
                                        fontWeight = if (activeSheetTab == 1) FontWeight.Bold else FontWeight.Medium,
                                        color = if (activeSheetTab == 1) colors.inkBold else colors.muted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (activeSheetTab == 0) {
                        // Action Pills Row: Add File & Load Multilingual Samples
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onPickFile,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.testTag("pick_file_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.teal
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add File", fontSize = 12.sp, color = colors.inkBold)
                            }

                            if (FeatureToggles.ENABLE_CAMERA_NOTES_SCANNER) {
                                OutlinedButton(
                                    onClick = {
                                        val tempUri = CameraCaptureHelper.createTempPictureUri(context)
                                        if (tempUri != null) {
                                            pendingCameraUri = tempUri
                                            runCatching { takePhotoLauncher.launch(tempUri) }
                                                .onFailure {
                                                    pendingCameraUri = null
                                                    Toast.makeText(context, "No camera app available to capture notes.", Toast.LENGTH_SHORT).show()
                                                }
                                        } else {
                                            Toast.makeText(context, "Unable to access camera storage.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                    border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("scan_notes_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = colors.teal
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Scan Notes", fontSize = 12.sp, color = colors.inkBold)
                                }
                            }

                            OutlinedButton(
                                onClick = { onLoadSample(0); onDismiss() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sample_civil_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Engineering,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.teal
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Engineering", fontSize = 12.sp, color = colors.inkBold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { onLoadSample(1); onDismiss() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sample_hindi_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.teal
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Hindi", fontSize = 12.sp, color = colors.inkBold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { onLoadSample(2); onDismiss() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sample_korean_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.teal
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Korean", fontSize = 12.sp, color = colors.inkBold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { onLoadSample(3); onDismiss() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sample_bio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.teal
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Genetics", fontSize = 12.sp, color = colors.inkBold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { onLoadSample(4); onDismiss() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                border = BorderStroke(1.dp, colors.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sample_patterns_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Assignment,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.teal
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Multi-Pattern", fontSize = 12.sp, color = colors.inkBold, maxLines = 1)
                            }
                        }

                        if (isOcrScanning) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.tealLight,
                                border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.teal
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Scanning notes & formatting...",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.tealDark,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.teal,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.inkBold,
                            unfocusedTextColor = colors.ink,
                            focusedLabelColor = colors.tealDark,
                            unfocusedLabelColor = colors.muted
                        )

                        // Categorization, Set No & Exam Parameters Section (Collapsible Summary Bar)
                        val resolvedFolderDisplayPath = remember(resolvedTargetFolderId, folders) {
                            resolvedTargetFolderId?.let { id ->
                                getFolderPathSegments(id, folders).joinToString(" > ")
                            }?.takeIf { it.isNotBlank() }
                        }
                        val summarySubject = resolvedFolderDisplayPath ?: customSubject.trim().ifBlank { "Root / General" }
                        val summarySet = customSetNumber.trim().ifBlank { recommendedSetNumber }
                        val summaryDuration = customDurationMinutesStr.ifBlank { "60" }
                        val summaryPos = customPositiveMarksStr.ifBlank { "4.0" }
                        val summaryNeg = customNegativeMarksStr.ifBlank { "1.0" }

                        InputSheetSetDetailsCard(
                            customTitle = customTitle,
                            onCustomTitleChange = { customTitle = it },
                            customSubject = customSubject,
                            onCustomSubjectChange = { newSub ->
                                hasManuallyEditedSubject = true
                                val normalized = if (newSub.contains("//")) newSub else newSub.replace("/", " > ")
                                customSubject = normalized
                            },
                            customTopic = customTopic,
                            onCustomTopicChange = { customTopic = it },
                            customSetNumber = customSetNumber,
                            onCustomSetNumberChange = { newVal ->
                                customSetNumber = newVal
                                hasManuallyEditedSetNumber = newVal.isNotBlank() &&
                                    !isSetNumberMatch(newVal, recommendedSetNumber)
                            },
                            selectedCategory = selectedCategory,
                            onSelectedCategoryChange = { selectedCategory = it },
                            customDurationMinutesStr = customDurationMinutesStr,
                            onDurationChange = { customDurationMinutesStr = it },
                            customPositiveMarksStr = customPositiveMarksStr,
                            onPositiveMarksChange = { customPositiveMarksStr = it },
                            customNegativeMarksStr = customNegativeMarksStr,
                            onNegativeMarksChange = { customNegativeMarksStr = it },
                            customUnattendedMarksStr = customUnattendedMarksStr,
                            onUnattendedMarksChange = { customUnattendedMarksStr = it },
                            showCategorizationSection = showCategorizationSection,
                            onToggleCategorizationSection = { showCategorizationSection = !showCategorizationSection },
                            isSubjectDropdownOpen = isSubjectDropdownOpen,
                            onSubjectDropdownOpenChange = { isSubjectDropdownOpen = it },
                            folders = folders,
                            savedPapers = savedPapers,
                            resolvedTargetFolderId = resolvedTargetFolderId,
                            resolvedFolderDisplayPath = resolvedFolderDisplayPath,
                            existingPapersInDestination = existingPapersInDestination,
                            recommendedSetNumber = recommendedSetNumber,
                            hasManuallyEditedSetNumber = hasManuallyEditedSetNumber,
                            onResetAutoSetNumber = {
                                hasManuallyEditedSetNumber = false
                                customSetNumber = recommendedSetNumber
                            },
                            isSetDuplicate = isSetDuplicate,
                            summarySubject = summarySubject,
                            summarySet = summarySet,
                            summaryDuration = summaryDuration,
                            summaryPos = summaryPos,
                            summaryNeg = summaryNeg,
                            fieldColors = fieldColors
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Text Area Input Header + Toolbar + Editor grouped for clean bring-into-view above keyboard
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(bringIntoViewRequester)
                        ) {
                            DismissibleFormatTipBanner(
                                tipId = "input_mcq_formats",
                                title = "Supported Input Formats",
                                body = "Paste numbered MCQs (1. or Q1. with A–D), Aiken format (ANSWER: B), JSON arrays, or Markdown tables. Answers at the bottom are auto-linked!",
                                isDismissed = !showFormatTip,
                                onDismissTip = { onDismissFormatTip() },
                                onOpenGuide = onOpenAppGuide,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "MCQ Practice Content",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (textInput.isNotBlank()) colors.tealLight else colors.surfaceVariant,
                                    border = BorderStroke(0.8.dp, if (textInput.isNotBlank()) colors.teal.copy(alpha = 0.4f) else colors.border)
                                ) {
                                    Text(
                                        text = if (textInput.isNotBlank()) {
                                            "${textInput.lines().size} lines • ${textInput.length} chars"
                                        } else {
                                            "0 lines • Ready"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (textInput.isNotBlank()) colors.tealDark else colors.muted,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Dedicated Responsive Quick Action Toolbar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Paste Button (Replaces content)
                                OutlinedButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                        if (clipText.isNotBlank()) {
                                            textInput = clipText
                                            Toast.makeText(context, "Pasted text from clipboard", Toast.LENGTH_SHORT).show()
                                            coroutineScope.launch {
                                                bringIntoViewRequester.bringIntoView()
                                            }
                                        } else {
                                            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.tealDark),
                                    border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("toolbar_paste_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Paste from clipboard",
                                        modifier = Modifier.size(15.dp),
                                        tint = colors.teal
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Paste", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }

                                // Append Button (Appends clipboard content without replacing existing text)
                                OutlinedButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                        if (clipText.isNotBlank()) {
                                            textInput = if (textInput.isBlank()) {
                                                clipText
                                            } else {
                                                "${textInput.trimEnd()}\n\n$clipText"
                                            }
                                            Toast.makeText(context, "Appended text from clipboard", Toast.LENGTH_SHORT).show()
                                            coroutineScope.launch {
                                                bringIntoViewRequester.bringIntoView()
                                            }
                                        } else {
                                            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.tealDark),
                                    border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("toolbar_append_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Append from clipboard",
                                        modifier = Modifier.size(15.dp),
                                        tint = colors.teal
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Append", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }

                                if (textInput.isNotBlank()) {
                                    // Top Button
                                    OutlinedButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                columnScrollState.animateScrollTo(0)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.teal),
                                        border = BorderStroke(1.dp, colors.border),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .testTag("toolbar_top_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = "Scroll to top",
                                            modifier = Modifier.size(15.dp),
                                            tint = colors.teal
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Top", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f, fill = false))

                                // Full View / Shrink Button with accessible touch target
                                OutlinedButton(
                                    onClick = {
                                        val expanding = !isTextAreaExpanded
                                        isTextAreaExpanded = expanding
                                        if (expanding) {
                                            showCategorizationSection = false
                                            coroutineScope.launch {
                                                withFrameNanos { }
                                                bringIntoViewRequester.bringIntoView()
                                            }
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                    border = BorderStroke(1.dp, colors.border),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("toolbar_expand_button")
                                ) {
                                    Icon(
                                        imageVector = if (isTextAreaExpanded) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                                        contentDescription = if (isTextAreaExpanded) "Collapse text area" else "Expand text area",
                                        tint = colors.tealDark,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isTextAreaExpanded) "Shrink" else "Full View",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Maintain generous height when typing; scale up nicely in Full View without squishing to 80dp
                            val fieldDensity = LocalDensity.current
                            val imeOpen = WindowInsets.ime.getBottom(fieldDensity) > 0
                            val viewportDp = with(fieldDensity) { scrollViewportPx.toDp() }
                            val desiredFieldHeight = if (isTextAreaExpanded) {
                                if (viewportDp > 0.dp) maxOf(320.dp, (viewportDp - 72.dp).coerceAtLeast(220.dp)) else 360.dp
                            } else {
                                210.dp
                            }
                            val fieldHeight = if (scrollViewportPx == 0) {
                                desiredFieldHeight
                            } else {
                                desiredFieldHeight.coerceAtMost((viewportDp - 64.dp).coerceAtLeast(150.dp))
                            }
                            var mcqFocused by remember { mutableStateOf(false) }

                            LaunchedEffect(imeOpen, scrollViewportPx, mcqFocused) {
                                if (mcqFocused && scrollViewportPx > 0) {
                                    withFrameNanos { }
                                    bringIntoViewRequester.bringIntoView()
                                }
                            }

                            // Dynamic Scrollable Text Area Input with Isolated Nested Scrolling, IME bring-into-view and Floating Scroll Indicator
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(fieldHeight)
                            ) {
                                OutlinedTextField(
                                    value = textInput,
                                    onValueChange = { textInput = it },
                                    label = {
                                        val lbl = when (inputContentFormat) {
                                            "JSON Format" -> if (isTextAreaExpanded) "JSON Array / Paper Object (Expanded)" else "JSON Format Input"
                                            "Markdown Table / CSV" -> if (isTextAreaExpanded) "Table / CSV Content (Expanded)" else "Table / CSV Format Input"
                                            else -> if (isTextAreaExpanded) "MCQ Practice Text (Expanded View)" else "MCQ Practice Text"
                                        }
                                        Text(lbl)
                                    },
                                    placeholder = {
                                        val ph = when (inputContentFormat) {
                                            "JSON Format" -> "[\n  {\n    \"num\": 1,\n    \"question\": \"Question stem here...\",\n    \"options\": {\n      \"a\": \"Option A\",\n      \"b\": \"Option B\",\n      \"c\": \"Option C\",\n      \"d\": \"Option D\"\n    },\n    \"correctAnswer\": \"A\",\n    \"explanation\": \"Detailed explanation here...\"\n  }\n]"
                                            "Markdown Table / CSV" -> "| # | Question | Option A | Option B | Option C | Option D | Answer | Explanation |\n| 1 | Question stem... | Opt A | Opt B | Opt C | Opt D | A | Detailed explanation... |"
                                            else -> "1. Question text here...\n(A) Option 1\n(B) Option 2\n(C) Option 3\n(D) Option 4\n\nAnswer Key\n1: A\n\nDetailed Explanations\n1. (A) Reason..."
                                        }
                                        Text(
                                            ph,
                                            color = colors.muted.copy(alpha = 0.6f),
                                            fontSize = 11.5.sp
                                        )
                                    },
                                    colors = fieldColors,
                                    minLines = 1,
                                    maxLines = Int.MAX_VALUE,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nestedScroll(textFieldNestedScroll)
                                        .onFocusEvent { focusState ->
                                            mcqFocused = focusState.isFocused
                                            if (focusState.isFocused) {
                                                coroutineScope.launch {
                                                    withFrameNanos { }
                                                    bringIntoViewRequester.bringIntoView()
                                                }
                                            }
                                        }
                                        .testTag("mcq_input_field"),
                                    shape = RoundedCornerShape(10.dp)
                                )

                                // Floating scrollbar for text box: visible only while scrolling, auto-hides after a few moments
                                val scrollAlpha by animateFloatAsState(
                                    targetValue = if (isTextBoxScrolling) 1f else 0f,
                                    animationSpec = tween(durationMillis = if (isTextBoxScrolling) 150 else 500),
                                    label = "textBoxScrollbarAlpha"
                                )
                                if (scrollAlpha > 0.01f) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.teal.copy(alpha = 0.85f * scrollAlpha),
                                        shadowElevation = (3 * scrollAlpha).dp,
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = 8.dp, top = 12.dp, bottom = 12.dp)
                                            .width(5.dp)
                                            .fillMaxHeight(0.55f)
                                    ) {}
                                }
                            }
                        }

                        // Live Parser Metrics Pill / Progress Indicator
                        InputSheetParserPreviewCard(
                            isParsingPreview = isParsingPreview,
                            parsedPreview = parsedPreview
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                    } else {
                        InputSheetPromptBuilderTab(
                            folders = folders,
                            onOpenPromptBuilder = onOpenPromptBuilder,
                            promptPresets = promptPresets,
                            localActiveQuestionPresetId = localActiveQuestionPresetId,
                            onLocalActiveQuestionPresetIdChange = { localActiveQuestionPresetId = it },
                            clearedSheetPromptUndo = clearedSheetPromptUndo,
                            onClearedSheetPromptUndoChange = { clearedSheetPromptUndo = it },
                            sheetCurrentConfig = currentSheetQuestionConfig(),
                            applySheetQuestionConfig = ::applySheetQuestionConfig,
                            onSelectQuestionPreset = onSelectQuestionPreset,
                            onSaveNewQuestionPreset = onSaveNewQuestionPreset,
                            onUpdateQuestionPreset = onUpdateQuestionPreset,
                            onRenamePromptPreset = onRenamePromptPreset,
                            onDuplicatePromptPreset = onDuplicatePromptPreset,
                            onTogglePinPromptPreset = onTogglePinPromptPreset,
                            onDeletePromptPreset = onDeletePromptPreset,
                            onClearQuestionPreset = onClearQuestionPreset,
                            promptExam = promptExam,
                            onPromptExamChange = { promptExam = it },
                            promptSubject = promptSubject,
                            onPromptSubjectChange = { promptSubject = it },
                            promptTopic = promptTopic,
                            onPromptTopicChange = { promptTopic = it },
                            promptMcqCount = promptMcqCount,
                            onPromptMcqCountChange = { promptMcqCount = it },
                            promptSyllabus = promptSyllabus,
                            onPromptSyllabusChange = { promptSyllabus = it },
                            promptQuestionLanguage = promptQuestionLanguage,
                            onPromptQuestionLanguageChange = { promptQuestionLanguage = it },
                            promptExplanationChoice = promptExplanationChoice,
                            onPromptExplanationChoiceChange = { promptExplanationChoice = it },
                            promptCustomExplanationLanguage = promptCustomExplanationLanguage,
                            onPromptCustomExplanationLanguageChange = { promptCustomExplanationLanguage = it },
                            effectivePromptExplanationLanguage = effectivePromptExplanationLanguage,
                            promptDifficulty = promptDifficulty,
                            onPromptDifficultyChange = { promptDifficulty = it },
                            promptQuestionType = promptQuestionType,
                            onPromptQuestionTypeChange = { promptQuestionType = it },
                            promptExplainAllFourOptions = promptExplainAllFourOptions,
                            onPromptExplainAllFourOptionsChange = { promptExplainAllFourOptions = it },
                            promptIncludeFormulasAndDiagrams = promptIncludeFormulasAndDiagrams,
                            onPromptIncludeFormulasAndDiagramsChange = { promptIncludeFormulasAndDiagrams = it },
                            promptEnableQuantityCorrectionRule = promptEnableQuantityCorrectionRule,
                            onPromptEnableQuantityCorrectionRuleChange = { promptEnableQuantityCorrectionRule = it },
                            fullPrompt = fullPrompt
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}
