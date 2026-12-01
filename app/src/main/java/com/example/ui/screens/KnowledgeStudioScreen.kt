package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.components.rememberStableSafeDrawingTopDp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.model.FlashcardSrsState
import com.example.model.FlashcardSrsStatus
import com.example.model.FolderItem
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeDepth
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgeLayerOrder
import com.example.model.KnowledgePromptConfig
import com.example.model.KnowledgeTransformAction
import com.example.model.PromptPreset
import com.example.model.PromptPresetMode
import com.example.model.SrsRating
import com.example.ui.KnowledgeEditorDraft
import com.example.ui.components.AppendKnowledgeSheet
import com.example.ui.components.CompactLandscapeReaderTopBar
import com.example.ui.components.KnowledgeBlockItemView
import com.example.ui.components.KnowledgeChromeTokens
import com.example.ui.components.KnowledgeNavigatorSideSheet
import com.example.ui.components.LatexText
import com.example.ui.components.MathFormulaParser
import com.example.ui.components.MathFormulaView
import com.example.ui.components.PortraitKnowledgeStudioBar
import com.example.ui.components.PromptPresetBar
import com.example.ui.components.PromptPresetOverlays
import com.example.ui.components.ReaderCollapsibleFilterRow
import com.example.ui.components.ReaderJumpChip
import com.example.ui.components.rememberPromptPresetDialogState
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.TabularIndexTextStyle
import com.example.util.SpacedRepetitionEngine
import com.example.util.StudyNoteBlock
import com.example.util.StudyNoteCardSection
import com.example.util.StudyNoteParser
import kotlinx.coroutines.launch

enum class RecallMaskMode(
    val shortLabel: String,
    val title: String,
    val subtitle: String
) {
    ANSWER_AND_EXPLANATION(
        shortLabel = "Answer & Solution",
        title = "Hide Answer & Explanation",
        subtitle = "Question stem, type badge & options remain visible; recall the right answer and reasoning."
    ),
    EXPLANATION_ONLY(
        shortLabel = "Explanation Only",
        title = "Hide Explanation & Formula",
        subtitle = "Question & correct answer remain visible; recall the underlying formula, rule, or why distractors fail."
    ),
    PURE_FREE_RECALL(
        shortLabel = "Free Recall",
        title = "Hide Options, Answer & Solution",
        subtitle = "Show only the question stem and type without MCQ choices; test pure memory recall."
    ),
    REVERSE_PROMPT(
        shortLabel = "Reverse Clue",
        title = "Reverse (Answer/Clue → Question)",
        subtitle = "See the key answer/takeaway first and recall the concept term or question scenario."
    )
}

enum class RecallTypeFilter(val label: String) {
    ALL("All Items"),
    INCORRECT("Incorrect"),
    SKIPPED("Skipped"),
    MCQ("MCQ Cards"),
    CONCEPTS("Concepts & Formulas"),
    ONE_LINERS("One-Liners"),
    QA_CARDS("Q & A")
}

@Composable
fun KnowledgeStudioEditorScreen(
    draft: KnowledgeEditorDraft,
    folders: List<FolderItem>,
    savedPapers: List<PaperEntity>,
    onSave: (
        id: Long,
        title: String,
        subject: String,
        sourceAi: String,
        rawContent: String,
        folderId: String?,
        collectionType: KnowledgeCollectionType,
        customLabel: String,
        linkedPaperId: Long?,
        formatRule: KnowledgeFormatRule
    ) -> Unit,
    onDismiss: () -> Unit,
    existingCourses: List<String> = emptyList(),
    onSaveWithCourse: ((
        id: Long,
        title: String,
        course: String,
        subject: String,
        sourceAi: String,
        rawContent: String,
        folderId: String?,
        collectionType: KnowledgeCollectionType,
        customLabel: String,
        linkedPaperId: Long?,
        formatRule: KnowledgeFormatRule
    ) -> Unit)? = null,
    promptPresets: List<PromptPreset> = emptyList(),
    activeKnowledgePresetId: String? = null,
    onSelectKnowledgePreset: (PromptPreset) -> Unit = {},
    onSaveNewKnowledgePreset: (String, KnowledgePromptConfig) -> Unit = { _, _ -> },
    onUpdateKnowledgePreset: (String, String?, KnowledgePromptConfig) -> Unit = { _, _, _ -> },
    onRenamePromptPreset: (String, String) -> Unit = { _, _ -> },
    onDuplicatePromptPreset: (String) -> Unit = {},
    onTogglePinPromptPreset: (String) -> Unit = {},
    onDeletePromptPreset: (String) -> Unit = {},
    onClearKnowledgePreset: () -> Unit = {}
) {
    val colors = ExamTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val initialNote = draft.note

    val initialRule = remember(draft) {
        initialNote?.parsedFormatRule()
            ?: draft.defaultFormatRule
            ?: KnowledgeFormatRule(collectionType = draft.defaultCollectionType)
    }

    // Shared Knowledge Prompt + Format Rule State so Tab 0 (Paste/Input) and Tab 1 (AI Prompt Generator) stay synchronized
    val promptState = remember(draft) {
        KnowledgePromptState().apply {
            subject = initialNote?.subject ?: draft.defaultSubject
            topic = initialNote?.title ?: draft.prefillTitle
            collectionType = initialNote?.resolvedCollectionType() ?: draft.defaultCollectionType
            if (initialNote == null && collectionType == KnowledgeCollectionType.LONG_ANSWER) {
                itemCount = 5f
            }
            customCollectionLabel = initialNote?.customLabel ?: initialRule.customCollectionLabel
            layerOrder = initialRule.layerOrder
            depth = initialRule.depth
            language = initialRule.language
            preserveNestedBullets = initialRule.preserveNestedBullets
            includeLatexMath = initialRule.includeLatexMath
            includeCallouts = initialRule.includeCallouts
            includeComparisonTable = initialRule.includeComparisonTable
            customInstruction = initialRule.customInstruction
        }
    }

    val initialCourseValue = remember(draft) {
        initialNote?.course?.ifBlank { draft.defaultCourse } ?: draft.defaultCourse
    }
    val initialTitleValue = remember(draft) { initialNote?.title ?: draft.prefillTitle }
    val initialSubjectValue = remember(draft) { initialNote?.subject ?: draft.defaultSubject }
    val initialSourceValue = remember(draft) { initialNote?.sourceAi ?: "" }
    val initialFolderValue = remember(draft) { initialNote?.folderId ?: draft.defaultFolderId }
    val initialPaperValue = remember(draft) { initialNote?.linkedPaperId ?: draft.defaultLinkedPaperId }
    val initialRawValue = remember(draft) { initialNote?.rawContent ?: draft.prefillContent }
    val initialTypeValue = remember(draft) { initialNote?.resolvedCollectionType() ?: draft.defaultCollectionType }
    val initialCustomLabelValue = remember(draft) { initialNote?.customLabel ?: initialRule.customCollectionLabel }

    var title by remember(draft) { mutableStateOf(initialTitleValue) }
    var courseName by remember(draft) { mutableStateOf(initialCourseValue) }
    var sourceAi by remember(draft) { mutableStateOf(initialSourceValue) }
    var selectedFolderId by remember(draft) { mutableStateOf(initialFolderValue) }
    var linkedPaperId by remember(draft) { mutableStateOf(initialPaperValue) }
    var rawContent by remember(draft) { mutableStateOf(initialRawValue) }
    var previousContentBeforeTransform by remember(draft) { mutableStateOf<String?>(null) }

    var activeEditorTab by remember(draft) { mutableIntStateOf(0) } // 0: Paste / Input, 1: AI Prompt Generator
    var promptCopied by remember(draft) { mutableStateOf(false) }
    var showKnowledgePromptAdvanced by remember(draft) { mutableStateOf(true) }
    var localActivePresetId by remember(draft, activeKnowledgePresetId) { mutableStateOf(activeKnowledgePresetId) }
    var clearedPromptUndo by remember(draft) { mutableStateOf<Triple<KnowledgePromptConfig, String, String?>?>(null) }
    var showConfirmResetPromptDialog by remember(draft) { mutableStateOf(false) }
    var showDiscardChangesDialog by remember(draft) { mutableStateOf(false) }
    val knowledgePresetDialogState = rememberPromptPresetDialogState()
    var showMetadataPanel by remember(draft) { mutableStateOf(false) }
    var isPreviewMode by remember(draft) {
        mutableStateOf((initialNote?.rawContent ?: draft.prefillContent).isNotBlank())
    }
    var showCourseDropdown by remember { mutableStateOf(false) }
    var showFolderDropdown by remember { mutableStateOf(false) }
    var showLinkedPaperDropdown by remember { mutableStateOf(false) }

    val activeRule = promptState.toFormatRule()

    val hasUnsavedChanges = (title != initialTitleValue ||
        courseName != initialCourseValue ||
        promptState.subject != initialSubjectValue ||
        sourceAi != initialSourceValue ||
        selectedFolderId != initialFolderValue ||
        linkedPaperId != initialPaperValue ||
        rawContent != initialRawValue ||
        promptState.collectionType != initialTypeValue ||
        promptState.customCollectionLabel != initialCustomLabelValue) &&
        (initialNote != null || rawContent.isNotBlank() || title.isNotBlank())

    val parsedBlocks = remember(rawContent, activeRule) {
        StudyNoteParser.parseBlocks(rawContent, activeRule)
    }
    val factCount = remember(parsedBlocks) {
        parsedBlocks.count { it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard }
    }
    val structuralCount = remember(parsedBlocks) {
        parsedBlocks.count { it is StudyNoteBlock.Heading || it is StudyNoteBlock.Table || it is StudyNoteBlock.Callout }
    }

    val switchToPromptTab = {
        if (promptState.topic.isBlank() && title.isNotBlank()) {
            promptState.topic = title
        }
        promptCopied = false
        activeEditorTab = 1
    }

    val switchToInputTab = {
        if (title.isBlank() && promptState.topic.isNotBlank()) {
            title = promptState.topic.trim()
        }
        activeEditorTab = 0
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.teal,
        unfocusedBorderColor = colors.border,
        focusedLabelColor = colors.teal,
        unfocusedLabelColor = colors.inkMuted,
        focusedTextColor = colors.inkBold,
        unfocusedTextColor = colors.inkBold,
        focusedContainerColor = colors.surfaceVariant.copy(alpha = 0.25f),
        unfocusedContainerColor = colors.surfaceVariant.copy(alpha = 0.15f)
    )

    val performResetKnowledgePrompt: () -> Unit = {
        clearedPromptUndo = Triple(promptState.toConfig(), promptState.topic, localActivePresetId)
        promptState.reset()
        localActivePresetId = null
        onClearKnowledgePreset()
        showKnowledgePromptAdvanced = true
        promptCopied = false
    }

    val requestResetKnowledgePrompt: () -> Unit = {
        val isDirty = promptState.toConfig().normalized() != KnowledgePromptConfig().normalized() ||
            promptState.topic.isNotBlank() ||
            localActivePresetId != null
        if (isDirty) {
            showConfirmResetPromptDialog = true
        } else {
            performResetKnowledgePrompt()
        }
    }

    if (showConfirmResetPromptDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmResetPromptDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Reset Knowledge Prompt Form?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Reset your current topic, subject, format rules, and active preset selection back to defaults? Saved presets stay untouched, and you can Undo right after clearing."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmResetPromptDialog = false
                        performResetKnowledgePrompt()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reset Form", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmResetPromptDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkBold)
                }
            }
        )
    }

    val performSaveNote = {
        if (rawContent.isNotBlank()) {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
            val resolvedTitle = title.trim().ifBlank { promptState.topic.trim() }
            if (onSaveWithCourse != null) {
                onSaveWithCourse(
                    initialNote?.id ?: 0L,
                    resolvedTitle,
                    courseName.trim(),
                    promptState.subject,
                    sourceAi,
                    rawContent,
                    selectedFolderId,
                    promptState.collectionType,
                    promptState.customCollectionLabel,
                    linkedPaperId,
                    activeRule
                )
            } else {
                onSave(
                    initialNote?.id ?: 0L,
                    resolvedTitle,
                    promptState.subject,
                    sourceAi,
                    rawContent,
                    selectedFolderId,
                    promptState.collectionType,
                    promptState.customCollectionLabel,
                    linkedPaperId,
                    activeRule
                )
            }
            onDismiss()
        }
    }

    val requestCloseEditor: () -> Unit = {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
        if (hasUnsavedChanges) {
            showDiscardChangesDialog = true
        } else {
            onDismiss()
        }
    }

    if (showDiscardChangesDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardChangesDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Discard Unsaved Changes?", fontWeight = FontWeight.Bold) },
            text = { Text("You have unsaved edits in this Knowledge Set. Discard them or keep editing?") },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (rawContent.isNotBlank()) {
                        Button(
                            onClick = {
                                showDiscardChangesDialog = false
                                performSaveNote()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Save & Close", fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = {
                            showDiscardChangesDialog = false
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.red, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Discard", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDiscardChangesDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Keep Editing", color = colors.inkBold)
                }
            }
        )
    }

    BackHandler {
        when {
            showDiscardChangesDialog -> showDiscardChangesDialog = false
            activeEditorTab == 1 -> switchToInputTab()
            else -> requestCloseEditor()
        }
    }

    // Edge-to-edge full-screen Scaffold matching Create Question Set's 2-tab layout & sticky bottomBar
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = colors.surface,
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = requestCloseEditor,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_knowledge_sheet_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close editor", tint = colors.inkBold)
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = if (initialNote != null) "Edit Knowledge Set" else "Create Knowledge Set",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (rawContent.isBlank()) {
                                    "Paste notes, format layers, or build AI prompt"
                                } else if (factCount > 0) {
                                    "$factCount ${if (factCount == 1) "item" else "items"}"
                                } else {
                                    "$structuralCount ${if (structuralCount == 1) "section" else "sections"}"
                                },
                                fontSize = 11.5.sp,
                                color = if (rawContent.isBlank()) colors.muted else colors.tealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                        if (activeEditorTab == 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = requestCloseEditor,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                    border = BorderStroke(1.dp, colors.border),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .heightIn(min = 48.dp)
                                        .testTag("cancel_knowledge_sheet_button")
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
                                    onClick = {
                                        previousContentBeforeTransform = rawContent.ifBlank { null }
                                        rawContent = ""
                                    },
                                    enabled = rawContent.isNotBlank(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                    border = BorderStroke(1.dp, colors.border),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .heightIn(min = 48.dp)
                                        .testTag("clear_knowledge_text_button")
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
                                    onClick = performSaveNote,
                                    enabled = rawContent.isNotBlank(),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.teal,
                                        contentColor = Color.White,
                                        disabledContainerColor = colors.border,
                                        disabledContentColor = colors.muted
                                    ),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = 48.dp)
                                        .testTag("save_knowledge_set_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (factCount > 0) "Save ($factCount)" else "Save Set",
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
                                        val clip = ClipData.newPlainText("ExamSet Knowledge Prompt", promptState.buildPrompt())
                                        clipboard?.setPrimaryClip(clip)
                                        promptCopied = true
                                        Toast.makeText(context, "Knowledge prompt copied! Paste it into your AI assistant.", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (promptCopied) colors.green else colors.navyBanner,
                                        contentColor = colors.navyBannerText
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("knowledge_copy_prompt_button")
                                ) {
                                    Icon(
                                        if (promptCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (promptCopied) "Prompt Copied!" else "Copy Prompt",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                OutlinedButton(
                                    onClick = switchToInputTab,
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
                                        .testTag("knowledge_switch_to_input_tab_button")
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
            ) {
                // Two-Tab Bar matching Create Question Set: "Paste / Input" and "AI Prompt Generator"
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ScrollableTabRow(
                        selectedTabIndex = activeEditorTab,
                        containerColor = colors.surfaceVariant,
                        contentColor = colors.inkBold,
                        edgePadding = 8.dp,
                        divider = {},
                        indicator = { tabPositions ->
                            if (activeEditorTab in tabPositions.indices) {
                                TabRowDefaults.SecondaryIndicator(
                                    Modifier
                                        .tabIndicatorOffset(tabPositions[activeEditorTab])
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)),
                                    color = colors.teal,
                                    height = 3.dp
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Tab(
                            selected = activeEditorTab == 0,
                            onClick = switchToInputTab,
                            modifier = Modifier.testTag("knowledge_tab_input"),
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.EditNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp),
                                        tint = if (activeEditorTab == 0) colors.teal else colors.muted
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Paste / Input",
                                        fontSize = 13.sp,
                                        fontWeight = if (activeEditorTab == 0) FontWeight.Bold else FontWeight.Medium,
                                        color = if (activeEditorTab == 0) colors.inkBold else colors.muted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        )
                        Tab(
                            selected = activeEditorTab == 1,
                            onClick = switchToPromptTab,
                            modifier = Modifier.testTag("knowledge_tab_prompt"),
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (activeEditorTab == 1) colors.teal else colors.muted
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "AI Prompt Generator",
                                        fontSize = 13.sp,
                                        fontWeight = if (activeEditorTab == 1) FontWeight.Bold else FontWeight.Medium,
                                        color = if (activeEditorTab == 1) colors.inkBold else colors.muted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (activeEditorTab == 0) {
                    // TAB 0: Paste / Input Notes + Setup + Transform + Live Preview
                    // Whole-screen scrolling guarantees zero clipped metadata fields and zero cramped editor height.
                    val editorHeaderContent: @Composable () -> Unit = {
                        // Collapsible Metadata / Rename / Question-Set Linking Accordion (never height-capped!)
                        Surface(
                            color = colors.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showMetadataPanel = !showMetadataPanel }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Tune, contentDescription = null, tint = colors.teal, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = promptState.customCollectionLabel.trim().ifBlank { promptState.collectionType.label } +
                                                if (title.isNotBlank()) " • $title" else " • Setup, Rename & Link Set",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showMetadataPanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (showMetadataPanel) "Collapse setup" else "Expand setup",
                                        tint = colors.inkMuted
                                    )
                                }

                                AnimatedVisibility(visible = showMetadataPanel) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = title,
                                            onValueChange = {
                                                title = it
                                                promptState.topic = it
                                            },
                                            label = { Text("Knowledge Set Title") },
                                            placeholder = { Text("e.g., Polity Articles & Doctrines") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("study_note_title_input")
                                        )

                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = courseName,
                                                onValueChange = { courseName = it },
                                                label = { Text("Course / Exam Stream (Optional)") },
                                                placeholder = { Text("e.g., UPSC CSE, SSC CGL, JEE Main") },
                                                singleLine = true,
                                                trailingIcon = if (existingCourses.isNotEmpty()) {
                                                    {
                                                        IconButton(
                                                            onClick = { showCourseDropdown = true },
                                                            modifier = Modifier.size(48.dp)
                                                        ) {
                                                            Icon(Icons.Default.ExpandMore, contentDescription = "Pick Course", tint = colors.teal)
                                                        }
                                                    }
                                                } else null,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("knowledge_course_input")
                                            )
                                            if (existingCourses.isNotEmpty()) {
                                                DropdownMenu(
                                                    expanded = showCourseDropdown,
                                                    onDismissRequest = { showCourseDropdown = false }
                                                ) {
                                                    existingCourses.forEach { cName ->
                                                        DropdownMenuItem(
                                                            text = { Text(cName) },
                                                            onClick = {
                                                                courseName = cName
                                                                showCourseDropdown = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = promptState.subject,
                                                onValueChange = { promptState.subject = it },
                                                label = { Text("Subject / Topic") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Box {
                                                val selectedFolderName = folders.find { it.id == selectedFolderId }?.name ?: "Root"
                                                OutlinedButton(
                                                    onClick = { showFolderDropdown = true },
                                                    modifier = Modifier.heightIn(min = 56.dp)
                                                ) {
                                                    Text(selectedFolderName, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                                }
                                                DropdownMenu(expanded = showFolderDropdown, onDismissRequest = { showFolderDropdown = false }) {
                                                    DropdownMenuItem(
                                                        text = { Text("All / Root") },
                                                        onClick = {
                                                            selectedFolderId = null
                                                            showFolderDropdown = false
                                                        }
                                                    )
                                                    folders.forEach { folder ->
                                                        DropdownMenuItem(
                                                            text = { Text(folder.name) },
                                                            onClick = {
                                                                selectedFolderId = folder.id
                                                                showFolderDropdown = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Collection Type Chips + Custom Rename Label
                                        Column {
                                            Text(
                                                text = "Collection Format & Custom Name",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.inkMuted
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                KnowledgeCollectionType.entries.forEach { type ->
                                                    FilterChip(
                                                        selected = promptState.collectionType == type,
                                                        onClick = { promptState.collectionType = type },
                                                        label = { Text(type.label, fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = colors.tealLight,
                                                            selectedLabelColor = colors.tealDark
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = promptState.customCollectionLabel,
                                                onValueChange = { promptState.customCollectionLabel = it },
                                                label = { Text("Custom Badge Name") },
                                                placeholder = { Text("e.g., Revision Codex") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = sourceAi,
                                                onValueChange = { sourceAi = it },
                                                label = { Text("Origin Tag (Optional)") },
                                                placeholder = { Text("Auto / ChatGPT / Self") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        // Link to Question Set
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            val linkedPaper = savedPapers.find { it.id == linkedPaperId }
                                            OutlinedButton(
                                                onClick = { showLinkedPaperDropdown = true },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Link, contentDescription = null, tint = colors.teal, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (linkedPaper != null) "Linked Question Set: ${linkedPaper.title}" else "Link to a Question Set (Optional)",
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            DropdownMenu(expanded = showLinkedPaperDropdown, onDismissRequest = { showLinkedPaperDropdown = false }) {
                                                DropdownMenuItem(
                                                    text = { Text("No Linked Question Set") },
                                                    onClick = {
                                                        linkedPaperId = null
                                                        showLinkedPaperDropdown = false
                                                    }
                                                )
                                                savedPapers.forEach { p ->
                                                    DropdownMenuItem(
                                                        text = { Text("${p.title} (${p.setNumber})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                        onClick = {
                                                            linkedPaperId = p.id
                                                            if (promptState.subject.isBlank()) promptState.subject = p.subject
                                                            if (selectedFolderId == null) selectedFolderId = p.folderId
                                                            showLinkedPaperDropdown = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                }
                            }
                        }

                        // Toolbar: Write vs Live Preview + Paste + 1-Tap Transform Chips (strictly single-line horizontalScroll)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val previewCount = if (factCount > 0) factCount else parsedBlocks.size
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = !isPreviewMode,
                                    onClick = { isPreviewMode = false },
                                    label = {
                                        Text(
                                            text = "Write & Paste",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.navyBanner,
                                        selectedLabelColor = colors.navyBannerText
                                    ),
                                    modifier = Modifier.testTag("knowledge_editor_write_mode_chip")
                                )
                                FilterChip(
                                    selected = isPreviewMode,
                                    onClick = { isPreviewMode = true },
                                    label = {
                                        Text(
                                            text = "Preview ($previewCount)",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.tealLight,
                                        selectedLabelColor = colors.tealDark
                                    ),
                                    modifier = Modifier.testTag("knowledge_editor_preview_mode_chip")
                                )

                                if (!isPreviewMode) {
                                    if (previousContentBeforeTransform != null) {
                                        OutlinedButton(
                                            onClick = {
                                                rawContent = previousContentBeforeTransform!!
                                                previousContentBeforeTransform = null
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = 38.dp)
                                        ) {
                                            Icon(Icons.Default.Undo, contentDescription = "Undo transform", modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Undo", fontSize = 11.sp, maxLines = 1, softWrap = false)
                                        }
                                    }
                                    if (rawContent.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                                if (clip.isNotBlank()) {
                                                    previousContentBeforeTransform = rawContent
                                                    val appended = StudyNoteParser.prepareAppendedContent(
                                                        existingRaw = rawContent,
                                                        newRaw = clip,
                                                        rule = activeRule,
                                                        skipDuplicates = true
                                                    )
                                                    rawContent = appended.combinedContent
                                                    showMetadataPanel = false
                                                    Toast.makeText(
                                                        context,
                                                        if (appended.addedUnitCount > 0) "Appended ${appended.addedUnitCount} item(s)" else "Appended clipboard text",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .heightIn(min = 38.dp)
                                                .testTag("knowledge_editor_append_clipboard_button")
                                        ) {
                                            Icon(Icons.Default.PlaylistAdd, contentDescription = "Append from clipboard", modifier = Modifier.size(14.dp), tint = colors.teal)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Append", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = colors.tealDark, maxLines = 1, softWrap = false)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                            if (clip.isNotBlank()) {
                                                previousContentBeforeTransform = rawContent.ifBlank { null }
                                                rawContent = clip
                                                showMetadataPanel = false
                                            } else {
                                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .testTag("knowledge_paste_clipboard_button")
                                    ) {
                                        Icon(Icons.Default.ContentPaste, contentDescription = "Paste from clipboard", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Paste", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }

                            // 1-Tap Transform Chips (shown only in Write & Paste mode)
                            AnimatedVisibility(visible = !isPreviewMode) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    KnowledgeTransformAction.entries.forEach { action ->
                                        Surface(
                                            onClick = {
                                                if (rawContent.isNotBlank()) {
                                                    previousContentBeforeTransform = rawContent
                                                    rawContent = StudyNoteParser.applyTransform(rawContent, action)
                                                    Toast.makeText(context, "Applied: ${action.label}", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.blueLight,
                                            border = BorderStroke(0.7.dp, colors.teal.copy(alpha = 0.35f)),
                                            modifier = Modifier.heightIn(min = 36.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = colors.teal, modifier = Modifier.size(13.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = action.label,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.tealDark,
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

                    if (!isPreviewMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            editorHeaderContent()
                            HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                            OutlinedTextField(
                                value = rawContent,
                                onValueChange = { rawContent = it },
                                placeholder = {
                                    Text(
                                        text = "Write or paste any study format here...\n\nSupports:\n• Long-Form Subjective Q&A (`Q1: ...` / `A: ...` with multiple paragraphs, **bold** sections & bullets)\n• Crisp One-Liners (`1. **Article 32** -> Constitutional Remedies`) & Multi-Liner Cards\n• Inline `\$...\$` & display `\$\$...\$\$` LaTeX math, matrices & `\\ce{...}` chemistry\n• Markdown comparison tables & `Exam Tip:` / `> Exam Tip:` callouts",
                                        fontSize = 12.5.sp,
                                        color = colors.inkMuted,
                                        lineHeight = 18.sp
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.teal,
                                    unfocusedBorderColor = colors.border,
                                    focusedContainerColor = colors.surface,
                                    unfocusedContainerColor = colors.surface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 320.dp)
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("study_note_content_input")
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "preview_editor_header") {
                                Column {
                                    editorHeaderContent()
                                    HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                                }
                            }
                            if (parsedBlocks.isEmpty()) {
                                item(key = "preview_empty") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Switch to Write & Paste to add content and preview live parsed blocks.",
                                            fontSize = 13.sp,
                                            color = colors.inkMuted
                                        )
                                    }
                                }
                            } else {
                                items(parsedBlocks, key = { "preview_${it.blockIndex}" }) { block ->
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        KnowledgeBlockItemView(
                                            block = block,
                                            isStarred = false,
                                            isMastered = false,
                                            isHiddenRecall = false,
                                            flipPair = false,
                                            isExpanded = true,
                                            onReveal = {},
                                            onToggleExpand = null,
                                            onToggleStar = null,
                                            onToggleMastered = null
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // TAB 1: Full AI Prompt Generator inside Knowledge Set sheet (just like Create Question Set)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .testTag("knowledge_sheet_prompt_lazy_column"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item(key = "knowledge_sheet_prompt_banner") {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = colors.tealLight.copy(alpha = 0.5f)),
                                border = BorderStroke(1.dp, colors.teal.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.teal.copy(alpha = 0.15f),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = colors.teal,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "AI Knowledge Prompt Builder",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = colors.inkBold
                                            )
                                            Text(
                                                text = "Zero-drift study notes & one-liner prompts for Gemini, Claude, and ChatGPT",
                                                fontSize = 11.5.sp,
                                                color = colors.muted
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            requestResetKnowledgePrompt()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.4f)),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reset prompt", tint = colors.teal, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.teal)
                                    }
                                }
                            }
                        }

                        item(key = "knowledge_sheet_presets_bar") {
                            val currentCfg = promptState.toConfig()
                            val activePreset = promptPresets.firstOrNull {
                                it.id == localActivePresetId && it.mode == PromptPresetMode.KNOWLEDGE_SET
                            }
                            val isModified = activePreset != null && activePreset.knowledgeConfig?.normalized() != currentCfg
                            val matchingPreset = promptPresets.firstOrNull {
                                it.mode == PromptPresetMode.KNOWLEDGE_SET && it.knowledgeConfig?.normalized() == currentCfg
                            }
                            PromptPresetBar(
                                mode = PromptPresetMode.KNOWLEDGE_SET,
                                presets = promptPresets,
                                activePreset = activePreset,
                                isModified = isModified,
                                suggestedPresetName = currentCfg.suggestName(),
                                matchingConfigPreset = matchingPreset,
                                canUndoClear = clearedPromptUndo != null,
                                showAdvancedSettings = showKnowledgePromptAdvanced,
                                onToggleAdvancedSettings = { showKnowledgePromptAdvanced = !showKnowledgePromptAdvanced },
                                onSelectPreset = { preset ->
                                    preset.knowledgeConfig?.let { cfg ->
                                        promptState.applyConfig(cfg, preserveTopic = true)
                                    }
                                    localActivePresetId = preset.id
                                    clearedPromptUndo = null
                                    showKnowledgePromptAdvanced = false
                                    onSelectKnowledgePreset(preset)
                                    promptCopied = false
                                    Toast.makeText(context, "Loaded preset \"${preset.name}\"", Toast.LENGTH_SHORT).show()
                                },
                                onSaveNewPreset = { name ->
                                    onSaveNewKnowledgePreset(name, currentCfg)
                                    Toast.makeText(context, "Saved preset \"$name\"", Toast.LENGTH_SHORT).show()
                                },
                                onUpdateExistingPreset = { presetId, newName ->
                                    onUpdateKnowledgePreset(presetId, newName, currentCfg)
                                    Toast.makeText(context, "Preset updated", Toast.LENGTH_SHORT).show()
                                },
                                onRenamePreset = { presetId, newName ->
                                    onRenamePromptPreset(presetId, newName)
                                    Toast.makeText(context, "Renamed to \"$newName\"", Toast.LENGTH_SHORT).show()
                                },
                                onDuplicatePreset = { presetId ->
                                    onDuplicatePromptPreset(presetId)
                                    Toast.makeText(context, "Preset duplicated", Toast.LENGTH_SHORT).show()
                                },
                                onTogglePinPreset = onTogglePinPromptPreset,
                                onDeletePreset = { presetId ->
                                    if (localActivePresetId == presetId) localActivePresetId = null
                                    onDeletePromptPreset(presetId)
                                    Toast.makeText(context, "Preset deleted", Toast.LENGTH_SHORT).show()
                                },
                                onClearForm = {
                                    requestResetKnowledgePrompt()
                                },
                                onUndoClear = {
                                    clearedPromptUndo?.let { (cfg, prevTopic, prevId) ->
                                        promptState.applyConfig(cfg, preserveTopic = false)
                                        promptState.topic = prevTopic
                                        localActivePresetId = prevId
                                        clearedPromptUndo = null
                                    }
                                },
                                externalDialogState = knowledgePresetDialogState
                            )
                        }

                        knowledgePromptBuilderItems(
                            state = promptState,
                            colors = colors,
                            fieldColors = fieldColors,
                            context = context,
                            haptic = haptic,
                            copied = promptCopied,
                            onCopyPrompt = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("ExamSet Knowledge Prompt", promptState.buildPrompt()))
                                promptCopied = true
                                Toast.makeText(context, "Knowledge prompt copied!", Toast.LENGTH_SHORT).show()
                            },
                            onOpenKnowledgeStudio = { _, _, _, _ -> switchToInputTab() },
                            showFooterButtons = false,
                            showAdvancedSettings = showKnowledgePromptAdvanced,
                            onToggleAdvancedSettings = { showKnowledgePromptAdvanced = !showKnowledgePromptAdvanced },
                            folders = folders
                        )
                    }

                    val sheetCurrentCfg = promptState.toConfig()
                    val sheetActivePreset = promptPresets.firstOrNull {
                        it.id == localActivePresetId && it.mode == PromptPresetMode.KNOWLEDGE_SET
                    }
                    val sheetIsModified = sheetActivePreset != null && sheetActivePreset.knowledgeConfig?.normalized() != sheetCurrentCfg
                    val sheetMatchingPreset = promptPresets.firstOrNull {
                        it.mode == PromptPresetMode.KNOWLEDGE_SET && it.knowledgeConfig?.normalized() == sheetCurrentCfg
                    }
                    PromptPresetOverlays(
                        dialogState = knowledgePresetDialogState,
                        mode = PromptPresetMode.KNOWLEDGE_SET,
                        presets = promptPresets,
                        activePreset = sheetActivePreset,
                        isModified = sheetIsModified,
                        suggestedPresetName = sheetCurrentCfg.suggestName(),
                        matchingConfigPreset = sheetMatchingPreset,
                        onSelectPreset = { preset ->
                            preset.knowledgeConfig?.let { cfg ->
                                promptState.applyConfig(cfg, preserveTopic = true)
                            }
                            localActivePresetId = preset.id
                            clearedPromptUndo = null
                            showKnowledgePromptAdvanced = false
                            onSelectKnowledgePreset(preset)
                            promptCopied = false
                            Toast.makeText(context, "Loaded preset \"${preset.name}\"", Toast.LENGTH_SHORT).show()
                        },
                        onSaveNewPreset = { name ->
                            onSaveNewKnowledgePreset(name, sheetCurrentCfg)
                            Toast.makeText(context, "Saved preset \"$name\"", Toast.LENGTH_SHORT).show()
                        },
                        onUpdateExistingPreset = { presetId, newName ->
                            onUpdateKnowledgePreset(presetId, newName, sheetCurrentCfg)
                            Toast.makeText(context, "Preset updated", Toast.LENGTH_SHORT).show()
                        },
                        onRenamePreset = { presetId, newName ->
                            onRenamePromptPreset(presetId, newName)
                            Toast.makeText(context, "Renamed to \"$newName\"", Toast.LENGTH_SHORT).show()
                        },
                        onDuplicatePreset = { presetId ->
                            onDuplicatePromptPreset(presetId)
                            Toast.makeText(context, "Preset duplicated", Toast.LENGTH_SHORT).show()
                        },
                        onTogglePinPreset = onTogglePinPromptPreset,
                        onDeletePreset = { presetId ->
                            if (localActivePresetId == presetId) localActivePresetId = null
                            onDeletePromptPreset(presetId)
                            Toast.makeText(context, "Preset deleted", Toast.LENGTH_SHORT).show()
                        },
                        onQuickCopyPreset = { preset ->
                            preset.knowledgeConfig?.let { cfg ->
                                promptState.applyConfig(cfg, preserveTopic = true)
                            }
                            localActivePresetId = preset.id
                            clearedPromptUndo = null
                            showKnowledgePromptAdvanced = false
                            onSelectKnowledgePreset(preset)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText(preset.name, promptState.buildPrompt()))
                            promptCopied = true
                            Toast.makeText(context, "Copied prompt from \"${preset.name}\"", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun KnowledgeStudioReaderScreen(
    note: StudyNoteEntity,
    linkedPaperTitle: String? = null,
    srsMap: Map<Int, FlashcardSrsState> = emptyMap(),
    preferredEnglishVariant: String = "US",
    onToggleBookmark: (StudyNoteEntity, Int) -> Unit,
    onToggleMastered: (StudyNoteEntity, Int) -> Unit,
    onRateFlashcard: (StudyNoteEntity, Int, SrsRating) -> Unit = { _, _, _ -> },
    onResetFlashcardSrs: (StudyNoteEntity) -> Unit = {},
    onRecordStudySeconds: (Long) -> Unit = {},
    onEdit: () -> Unit,
    onAppendToNote: ((rawAppendText: String, skipDuplicates: Boolean, onDone: (Int, Int) -> Unit) -> Unit)? = null,
    onOpenLinkedPaper: ((Long) -> Unit)? = null,
    onGenerateMcqDraft: (StudyNoteEntity) -> Unit,
    onOpenFontSize: (() -> Unit)? = null,
    onOpenThemePalette: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val indexRowState = rememberLazyListState()
    var isProgrammaticScroll by remember { mutableStateOf(false) }
    val formatRule = remember(note.formatRuleJson, note.collectionType) { note.parsedFormatRule() }
    val isFlashcardDeckNote = remember(note.id, note.collectionType) {
        note.resolvedCollectionType() == KnowledgeCollectionType.FLASHCARDS
    }

    var searchQuery by rememberSaveable(note.id) { mutableStateOf("") }
    var showSearchBar by rememberSaveable(note.id) { mutableStateOf(false) }
    // Study-First Design: always open in readable List mode with answers visible first so users
    // learn and absorb the concepts clearly before toggling Active Recall or SM-2 Deck mode.
    var recallMode by rememberSaveable(note.id) { mutableStateOf(false) }
    var maskMode by rememberSaveable(note.id) { mutableStateOf(RecallMaskMode.ANSWER_AND_EXPLANATION) }
    var typeFilter by rememberSaveable(note.id) { mutableStateOf(RecallTypeFilter.ALL) }
    var starredOnly by rememberSaveable(note.id) { mutableStateOf(false) }
    var hideMastered by rememberSaveable(note.id) { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable(note.id) { mutableStateOf(false) }
    var showLandscapeIndexStrip by rememberSaveable(note.id) { mutableStateOf(false) }
    var isPortraitStudioBarCollapsed by rememberSaveable(note.id) { mutableStateOf(false) }
    var showTypeBadges by remember { mutableStateOf(true) }
    var showOptionsBeforeReveal by remember { mutableStateOf(true) }
    var isDeckMode by rememberSaveable(note.id) { mutableStateOf(false) }
    var showRecallSettingsDialog by remember { mutableStateOf(false) }
    var showNotebookDictation by remember(note.id) { mutableStateOf(false) }
    var showNavigatorSheet by remember(note.id) { mutableStateOf(false) }
    var showAppendSheet by remember(note.id) { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var focusedBlockIndex by rememberSaveable(note.id) { mutableStateOf<Int?>(null) }
    var expandAllMultiLiners by remember { mutableStateOf(true) }
    var expandedCardOverrides by remember(note.id) { mutableStateOf<Map<Int, Boolean>>(emptyMap()) }
    var revealedIndices by remember(note.id, recallMode, maskMode) { mutableStateOf(setOf<Int>()) }
    var selfSelectedOptions by remember(note.id, recallMode) { mutableStateOf<Map<Int, String>>(emptyMap()) }

    val flipPair = maskMode == RecallMaskMode.REVERSE_PROMPT
    val activeFilterCount = (if (flipPair) 1 else 0) +
        (if (starredOnly) 1 else 0) +
        (if (hideMastered) 1 else 0) +
        (if (typeFilter != RecallTypeFilter.ALL) 1 else 0)

    val blocks = remember(note.rawContent, formatRule) {
        StudyNoteParser.parseBlocks(note.rawContent, formatRule)
    }
    val bookmarked = remember(note.bookmarkedLinesJson) { note.getBookmarkedIndices() }
    val mastered = remember(note.masteredBlocksJson) { note.getMasteredIndices() }

    val studyUnits = remember(blocks) {
        blocks.filter { it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard }
    }
    val totalStudyItems = studyUnits.size

    // Available question/item type counts for dynamic filtering
    val incorrectCount = remember(studyUnits) {
        studyUnits.count { it is StudyNoteBlock.MultiLinerCard && it.statusTag.contains("Incorrect", ignoreCase = true) }
    }
    val skippedCount = remember(studyUnits) {
        studyUnits.count { it is StudyNoteBlock.MultiLinerCard && it.statusTag.contains("Skipped", ignoreCase = true) }
    }
    val mcqCardCount = remember(studyUnits) {
        studyUnits.count { it is StudyNoteBlock.MultiLinerCard && it.isQuestionCard }
    }
    val conceptCount = remember(studyUnits) {
        studyUnits.count {
            it is StudyNoteBlock.MultiLinerCard &&
                !it.isQuestionCard &&
                !it.badge.equals("Q & A", ignoreCase = true) &&
                !it.badge.equals("Long Q&A", ignoreCase = true)
        }
    }
    val oneLinerCount = remember(studyUnits) {
        studyUnits.count { it is StudyNoteBlock.OneLiner }
    }
    val qaCardCount = remember(studyUnits) {
        studyUnits.count {
            it is StudyNoteBlock.MultiLinerCard &&
                (it.badge.equals("Q & A", ignoreCase = true) || it.badge.equals("Long Q&A", ignoreCase = true))
        }
    }

    fun matchesTypeFilter(block: StudyNoteBlock): Boolean {
        return when (typeFilter) {
            RecallTypeFilter.ALL -> true
            RecallTypeFilter.INCORRECT -> block is StudyNoteBlock.MultiLinerCard && block.statusTag.contains("Incorrect", ignoreCase = true)
            RecallTypeFilter.SKIPPED -> block is StudyNoteBlock.MultiLinerCard && block.statusTag.contains("Skipped", ignoreCase = true)
            RecallTypeFilter.MCQ -> block is StudyNoteBlock.MultiLinerCard && block.isQuestionCard
            RecallTypeFilter.CONCEPTS -> block is StudyNoteBlock.MultiLinerCard &&
                !block.isQuestionCard &&
                !block.badge.equals("Q & A", ignoreCase = true) &&
                !block.badge.equals("Long Q&A", ignoreCase = true)
            RecallTypeFilter.ONE_LINERS -> block is StudyNoteBlock.OneLiner
            RecallTypeFilter.QA_CARDS -> block is StudyNoteBlock.MultiLinerCard &&
                (block.badge.equals("Q & A", ignoreCase = true) || block.badge.equals("Long Q&A", ignoreCase = true))
        }
    }

    val visibleBlocks = remember(blocks, searchQuery, starredOnly, hideMastered, typeFilter, bookmarked, mastered) {
        blocks.filter { block ->
            val isStudyUnit = block is StudyNoteBlock.OneLiner || block is StudyNoteBlock.MultiLinerCard
            val starOk = !starredOnly || (isStudyUnit && block.blockIndex in bookmarked)
            val masteredOk = !hideMastered || !(isStudyUnit && block.blockIndex in mastered)
            val typeOk = if (typeFilter == RecallTypeFilter.ALL) true else (isStudyUnit && matchesTypeFilter(block))
            val searchOk = searchQuery.isBlank() || when (block) {
                is StudyNoteBlock.Heading -> block.text.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.OneLiner -> block.leadTerm.contains(searchQuery, ignoreCase = true) ||
                    block.detail.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.MultiLinerCard -> block.title.contains(searchQuery, ignoreCase = true) ||
                    block.questionType.contains(searchQuery, ignoreCase = true) ||
                    block.statusTag.contains(searchQuery, ignoreCase = true) ||
                    block.correctAnswer.contains(searchQuery, ignoreCase = true) ||
                    block.keyTakeaway.contains(searchQuery, ignoreCase = true) ||
                    block.optionsList.any { it.second.contains(searchQuery, ignoreCase = true) } ||
                    block.paragraphs.any { it.contains(searchQuery, ignoreCase = true) } ||
                    block.nestedBullets.any { it.second.contains(searchQuery, ignoreCase = true) } ||
                    block.richSections.any { sec ->
                        when (sec) {
                            is StudyNoteCardSection.Subheading -> sec.text.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Paragraph -> sec.text.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Bullet -> sec.text.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Formula -> sec.text.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Callout -> sec.label.contains(searchQuery, ignoreCase = true) ||
                                sec.body.contains(searchQuery, ignoreCase = true)
                            is StudyNoteCardSection.Table -> sec.headers.any { it.contains(searchQuery, ignoreCase = true) } ||
                                sec.rows.flatten().any { it.contains(searchQuery, ignoreCase = true) }
                        }
                    } ||
                    block.formula.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.Callout -> block.label.contains(searchQuery, ignoreCase = true) ||
                    block.body.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.Paragraph -> block.text.contains(searchQuery, ignoreCase = true)
                is StudyNoteBlock.Table -> block.headers.any { it.contains(searchQuery, ignoreCase = true) } ||
                    block.rows.flatten().any { it.contains(searchQuery, ignoreCase = true) }
            }
            starOk && masteredOk && typeOk && searchOk
        }
    }

    val recallableVisibleUnits = remember(visibleBlocks) {
        visibleBlocks.filter {
            (it is StudyNoteBlock.OneLiner && it.hasRecallTarget) || it is StudyNoteBlock.MultiLinerCard
        }
    }
    val revealedVisibleCount = remember(recallableVisibleUnits, revealedIndices) {
        recallableVisibleUnits.count { it.blockIndex in revealedIndices }
    }

    val deckItems = remember(visibleBlocks) {
        visibleBlocks.filter { it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard }
    }

    val hasLinkedBanner = !linkedPaperTitle.isNullOrBlank() && note.linkedPaperId != null && onOpenLinkedPaper != null
    val hasStudyFirstDeckBanner = isFlashcardDeckNote && studyUnits.isNotEmpty()
    val listHeaderOffset = (if (hasLinkedBanner) 1 else 0) + (if (hasStudyFirstDeckBanner) 1 else 0)

    val readerItemKeys = remember(hasLinkedBanner, hasStudyFirstDeckBanner, visibleBlocks) {
        buildList {
            if (hasLinkedBanner) add("linked_paper_banner")
            if (hasStudyFirstDeckBanner) add("study_first_deck_prompt")
            if (visibleBlocks.isEmpty()) {
                add("reader_empty_filtered")
            } else {
                visibleBlocks.forEach { add("block_${it.blockIndex}") }
            }
            add("reader_bottom_spacer")
        }
    }
    val readerListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "knowledge_reader:${note.id}",
        itemKeys = readerItemKeys,
        filterSignature = "$searchQuery|${typeFilter.name}|$starredOnly|$hideMastered|$recallMode|${maskMode.name}"
    )

    val activeUnitIndex = remember(studyUnits, focusedBlockIndex) {
        studyUnits.indexOfFirst { it.blockIndex == focusedBlockIndex }.let { if (it >= 0) it else 0 }
    }
    val activeUnitPos = if (studyUnits.isNotEmpty()) activeUnitIndex + 1 else 0

    val jumpToBlock: (Int) -> Unit = { targetBlockIdx ->
        focusedBlockIndex = targetBlockIdx
        val targetUnitIdx = studyUnits.indexOfFirst { it.blockIndex == targetBlockIdx }
        if (targetUnitIdx >= 0) {
            coroutineScope.launch {
                indexRowState.animateScrollToItem((targetUnitIdx - 2).coerceAtLeast(0))
            }
        }
        if (isDeckMode && !recallMode) {
            if (deckItems.none { it.blockIndex == targetBlockIdx }) {
                typeFilter = RecallTypeFilter.ALL
                starredOnly = false
                hideMastered = false
                searchQuery = ""
            }
        } else {
            if (isDeckMode) {
                isDeckMode = false
            }
            val currentIdxInVisible = visibleBlocks.indexOfFirst { it.blockIndex == targetBlockIdx }
            if (currentIdxInVisible >= 0) {
                coroutineScope.launch {
                    isProgrammaticScroll = true
                    try {
                        readerListState.animateScrollToItem(listHeaderOffset + currentIdxInVisible)
                    } finally {
                        isProgrammaticScroll = false
                    }
                }
            } else {
                // Reset active filters so the target block is visible, then scroll
                typeFilter = RecallTypeFilter.ALL
                starredOnly = false
                hideMastered = false
                searchQuery = ""
                val fallbackIdx = blocks.indexOfFirst { it.blockIndex == targetBlockIdx }
                if (fallbackIdx >= 0) {
                    coroutineScope.launch {
                        isProgrammaticScroll = true
                        try {
                            readerListState.animateScrollToItem(listHeaderOffset + fallbackIdx)
                        } finally {
                            isProgrammaticScroll = false
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(readerListState, visibleBlocks, listHeaderOffset, isDeckMode, studyUnits) {
        if (isDeckMode || visibleBlocks.isEmpty()) return@LaunchedEffect
        snapshotFlow { readerListState.firstVisibleItemIndex to readerListState.firstVisibleItemScrollOffset }
            .collect { (firstIdx, _) ->
                if (isProgrammaticScroll || visibleBlocks.isEmpty()) return@collect
                val blockPos = (firstIdx - listHeaderOffset).coerceAtLeast(0)
                val candidate = visibleBlocks.drop(blockPos).firstOrNull {
                    it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard
                } ?: visibleBlocks.take(blockPos + 1).lastOrNull {
                    it is StudyNoteBlock.OneLiner || it is StudyNoteBlock.MultiLinerCard
                }
                if (candidate != null && candidate.blockIndex != focusedBlockIndex) {
                    focusedBlockIndex = candidate.blockIndex
                    val unitIdx = studyUnits.indexOfFirst { it.blockIndex == candidate.blockIndex }
                    if (unitIdx >= 0) {
                        indexRowState.animateScrollToItem((unitIdx - 2).coerceAtLeast(0))
                    }
                }
            }
    }

    var lastScrollIndex by remember(note.id) { mutableIntStateOf(0) }
    var lastScrollOffset by remember(note.id) { mutableIntStateOf(0) }
    LaunchedEffect(readerListState, isDeckMode, recallMode) {
        snapshotFlow { readerListState.firstVisibleItemIndex to readerListState.firstVisibleItemScrollOffset }
            .collect { (idx, off) ->
                if (isDeckMode || recallMode || (idx == 0 && off < 24)) {
                    isPortraitStudioBarCollapsed = false
                } else {
                    val scrollingDown = idx > lastScrollIndex || (idx == lastScrollIndex && off > lastScrollOffset + 12)
                    val scrollingUp = idx < lastScrollIndex || (idx == lastScrollIndex && off + 12 < lastScrollOffset)
                    if (scrollingDown && idx > 0) {
                        isPortraitStudioBarCollapsed = true
                    } else if (scrollingUp) {
                        isPortraitStudioBarCollapsed = false
                    }
                }
                lastScrollIndex = idx
                lastScrollOffset = off
            }
    }

    LaunchedEffect(focusedBlockIndex, isDeckMode, studyUnits) {
        if (!isDeckMode) return@LaunchedEffect
        val targetIdx = studyUnits.indexOfFirst { it.blockIndex == focusedBlockIndex }
        if (targetIdx >= 0) {
            indexRowState.animateScrollToItem((targetIdx - 2).coerceAtLeast(0))
        }
    }

    BackHandler {
        when {
            showNotebookDictation -> showNotebookDictation = false
            showRecallSettingsDialog -> showRecallSettingsDialog = false
            showNavigatorSheet -> showNavigatorSheet = false
            showAppendSheet -> showAppendSheet = false
            showMoreMenu -> showMoreMenu = false
            showSearchBar || searchQuery.isNotBlank() -> {
                searchQuery = ""
                showSearchBar = false
            }
            isDeckMode -> isDeckMode = false
            recallMode -> recallMode = false
            else -> onDismiss()
        }
    }

    if (showRecallSettingsDialog) {
        ActiveRecallSettingsDialog(
            recallMode = recallMode,
            maskMode = maskMode,
            typeFilter = typeFilter,
            showTypeBadges = showTypeBadges,
            showOptionsBeforeReveal = showOptionsBeforeReveal,
            isDeckMode = isDeckMode,
            totalItems = totalStudyItems,
            incorrectCount = incorrectCount,
            skippedCount = skippedCount,
            mcqCount = mcqCardCount,
            conceptCount = conceptCount,
            oneLinerCount = oneLinerCount,
            qaCount = qaCardCount,
            onToggleRecallMode = { recallMode = it },
            onSelectMaskMode = {
                maskMode = it
                if (!recallMode) recallMode = true
            },
            onSelectTypeFilter = { typeFilter = it },
            onToggleShowTypeBadges = { showTypeBadges = it },
            onToggleShowOptionsBeforeReveal = { showOptionsBeforeReveal = it },
            onToggleDeckMode = { isDeckMode = it },
            onRevealAll = {
                revealedIndices = recallableVisibleUnits.map { it.blockIndex }.toSet()
            },
            onHideAll = {
                revealedIndices = emptySet()
                selfSelectedOptions = emptyMap()
            },
            onDismiss = { showRecallSettingsDialog = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val isCompactLandscape = maxHeight < 500.dp
        val stableTopInset = rememberStableSafeDrawingTopDp(isLandscape = isLandscape)
        val stableBottomInset = rememberStableSafeDrawingBottomDp(isLandscape = isLandscape)

        val readerMoreMenuSlot: @Composable () -> Unit = {
            Box {
                IconButton(
                    onClick = { showMoreMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reader_more_menu_button")
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More Tools", tint = colors.inkMuted)
                }
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false }
                ) {
                    if (onOpenFontSize != null) {
                        DropdownMenuItem(
                            text = { Text("Typography & Font Size") },
                            leadingIcon = { Icon(Icons.Default.FormatSize, contentDescription = null, tint = colors.teal) },
                            onClick = {
                                showMoreMenu = false
                                onOpenFontSize()
                            }
                        )
                    }
                    if (onOpenThemePalette != null) {
                        DropdownMenuItem(
                            text = { Text("Theme & Dark Mode") },
                            leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, tint = colors.teal) },
                            onClick = {
                                showMoreMenu = false
                                onOpenThemePalette()
                            }
                        )
                    }
                    if (onOpenFontSize != null || onOpenThemePalette != null) {
                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                    }
                    DropdownMenuItem(
                        text = { Text("Recall Setup") },
                        leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = colors.tealDark) },
                        onClick = {
                            showMoreMenu = false
                            showRecallSettingsDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Dictate") },
                        leadingIcon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = colors.badgeWarningText) },
                        onClick = {
                            showMoreMenu = false
                            showNotebookDictation = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Navigator & Index (${studyUnits.size})") },
                        leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, tint = colors.teal) },
                        onClick = {
                            showMoreMenu = false
                            showNavigatorSheet = true
                        }
                    )
                    if (isCompactLandscape) {
                        if (onAppendToNote != null) {
                            DropdownMenuItem(
                                text = { Text("Append Items") },
                                leadingIcon = { Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = colors.teal) },
                                onClick = {
                                    showMoreMenu = false
                                    showAppendSheet = true
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Edit Knowledge Set") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colors.inkBold) },
                            onClick = {
                                showMoreMenu = false
                                onEdit()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Draft MCQ Quiz") },
                        leadingIcon = { Icon(Icons.Default.Quiz, contentDescription = null, tint = colors.navyBanner) },
                        onClick = {
                            showMoreMenu = false
                            onGenerateMcqDraft(note)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Print A4 PDF") },
                        leadingIcon = { Icon(Icons.Default.Print, contentDescription = null, tint = colors.teal) },
                        onClick = {
                            showMoreMenu = false
                            printStudyNoteAsPdf(context, note)
                        }
                    )
                }
            }
        }

        // [DEPRECATED 2026-11-30] Reason: Raw .statusBarsPadding() on root Surface can drop to 0dp transiently; use remembered per-orientation safeDrawing floor inside full-bleed Surface. Restore if: reverting to raw statusBarsPadding.
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = stableTopInset, bottom = stableBottomInset)
            ) {
                Surface(color = colors.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = if (isCompactLandscape) 4.dp else 8.dp,
                            vertical = if (isCompactLandscape) 0.dp else 4.dp
                        )
                    ) {
                        if (isCompactLandscape) {
                            CompactLandscapeReaderTopBar(
                                colors = colors,
                                title = note.title,
                                recallMode = recallMode,
                                isDeckMode = isDeckMode,
                                filtersExpanded = filtersExpanded,
                                activeFilterCount = activeFilterCount,
                                indexStripVisible = showLandscapeIndexStrip,
                                hasIndexUnits = studyUnits.isNotEmpty(),
                                activeUnitPos = activeUnitPos,
                                totalUnits = studyUnits.size,
                                showSearchBar = showSearchBar,
                                hasSearchQuery = searchQuery.isNotBlank(),
                                onDismiss = onDismiss,
                                onToggleRecall = { recallMode = !recallMode },
                                onToggleDeckMode = { isDeckMode = !isDeckMode },
                                onToggleFilters = { filtersExpanded = !filtersExpanded },
                                onToggleIndex = {
                                    if (isDeckMode && recallMode) {
                                        showNavigatorSheet = true
                                    } else {
                                        showLandscapeIndexStrip = !showLandscapeIndexStrip
                                    }
                                },
                                onToggleSearch = {
                                    if (showSearchBar && searchQuery.isNotBlank()) searchQuery = ""
                                    showSearchBar = !showSearchBar
                                },
                                overflowMenuSlot = readerMoreMenuSlot
                            )

                            ReaderCollapsibleFilterRow(
                                visible = filtersExpanded,
                                colors = colors,
                                flipPair = flipPair,
                                starredOnly = starredOnly,
                                starredCount = bookmarked.size,
                                hideMastered = hideMastered,
                                typeFilterLabel = typeFilter.label,
                                isTypeFiltered = typeFilter != RecallTypeFilter.ALL,
                                onToggleFlipPair = {
                                    maskMode = if (flipPair) RecallMaskMode.ANSWER_AND_EXPLANATION else RecallMaskMode.REVERSE_PROMPT
                                    if (!recallMode && !flipPair && !isDeckMode) recallMode = true
                                },
                                onToggleStarredOnly = { starredOnly = !starredOnly },
                                onToggleHideMastered = { hideMastered = !hideMastered },
                                onOpenTypeSetup = { showRecallSettingsDialog = true }
                            )

                            AnimatedVisibility(visible = showLandscapeIndexStrip && studyUnits.isNotEmpty() && (!isDeckMode || !recallMode)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing)
                                ) {
                                    Surface(
                                        onClick = { showNavigatorSheet = true },
                                        shape = RoundedCornerShape(KnowledgeChromeTokens.PillRadius),
                                        color = colors.navyBanner,
                                        modifier = Modifier.height(KnowledgeChromeTokens.PillHeight)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.GridView, contentDescription = "Open Full Navigator", tint = colors.navyBannerText, modifier = Modifier.size(13.5.dp))
                                            Text("Grid", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.navyBannerText, maxLines = 1, softWrap = false)
                                        }
                                    }
                                    LazyRow(
                                        state = indexRowState,
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        itemsIndexed(studyUnits, key = { idx, unit -> "jump_${unit.blockIndex}_$idx" }) { idx, unit ->
                                            val isUnitMastered = unit.blockIndex in mastered
                                            val isUnitStarred = unit.blockIndex in bookmarked
                                            val isFocused = unit.blockIndex == (focusedBlockIndex ?: studyUnits.firstOrNull()?.blockIndex)
                                            val chipBg = when {
                                                isFocused -> colors.teal
                                                isUnitMastered -> colors.greenLight
                                                isUnitStarred -> colors.amberLight
                                                else -> colors.surfaceVariant
                                            }
                                            val chipFg = when {
                                                isFocused -> Color.White
                                                isUnitMastered -> colors.green
                                                isUnitStarred -> colors.amber
                                                else -> colors.inkBold
                                            }
                                            ReaderJumpChip(
                                                label = "${idx + 1}",
                                                isFocused = isFocused,
                                                containerColor = chipBg,
                                                contentColor = chipFg,
                                                borderColor = if (isFocused) colors.teal else colors.border,
                                                onClick = { jumpToBlock(unit.blockIndex) },
                                                modifier = Modifier.testTag("reader_jump_chip_${idx + 1}")
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.inkBold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = note.title,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${note.effectiveBadgeLabel()} • ${note.subject.ifBlank { "Knowledge Set" }}",
                                                fontSize = 11.sp,
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (totalStudyItems > 0) {
                                                Surface(shape = RoundedCornerShape(4.dp), color = colors.greenLight) {
                                                    Text(
                                                        text = "${mastered.size}/$totalStudyItems mastered",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.green,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (showSearchBar && searchQuery.isNotBlank()) {
                                                searchQuery = ""
                                            }
                                            showSearchBar = !showSearchBar
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("reader_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = if (showSearchBar) "Hide Search" else "Search Notes",
                                            tint = if (showSearchBar || searchQuery.isNotBlank()) colors.teal else colors.inkMuted
                                        )
                                    }
                                    if (onAppendToNote != null) {
                                        IconButton(
                                            onClick = { showAppendSheet = true },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("reader_append_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlaylistAdd,
                                                contentDescription = "Append Items",
                                                tint = colors.teal
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onEdit,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("reader_edit_button")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Knowledge Set", tint = colors.inkBold)
                                    }
                                    readerMoreMenuSlot()
                                }
                            }

                            AnimatedVisibility(visible = !isPortraitStudioBarCollapsed || isDeckMode || recallMode) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    PortraitKnowledgeStudioBar(
                                        colors = colors,
                                        recallMode = recallMode,
                                        isDeckMode = isDeckMode,
                                        filtersExpanded = filtersExpanded,
                                        activeFilterCount = activeFilterCount,
                                        hasActiveTypeFilter = typeFilter != RecallTypeFilter.ALL,
                                        onToggleRecall = { recallMode = !recallMode },
                                        onSelectListMode = { isDeckMode = false },
                                        onSelectDeckMode = { isDeckMode = true },
                                        onToggleFilters = { filtersExpanded = !filtersExpanded },
                                        onOpenSetup = { showRecallSettingsDialog = true }
                                    )

                                    ReaderCollapsibleFilterRow(
                                        visible = filtersExpanded,
                                        colors = colors,
                                        flipPair = flipPair,
                                        starredOnly = starredOnly,
                                        starredCount = bookmarked.size,
                                        hideMastered = hideMastered,
                                        typeFilterLabel = typeFilter.label,
                                        isTypeFiltered = typeFilter != RecallTypeFilter.ALL,
                                        onToggleFlipPair = {
                                            maskMode = if (flipPair) RecallMaskMode.ANSWER_AND_EXPLANATION else RecallMaskMode.REVERSE_PROMPT
                                            if (!recallMode && !flipPair && !isDeckMode) recallMode = true
                                        },
                                        onToggleStarredOnly = { starredOnly = !starredOnly },
                                        onToggleHideMastered = { hideMastered = !hideMastered },
                                        onOpenTypeSetup = { showRecallSettingsDialog = true }
                                    )
                                }
                            }

                            // Compact Bidirectional-Synced Jump Strip + Navigator Launcher (visible in List mode AND Browse Deck mode)
                            if (studyUnits.isNotEmpty() && (!isDeckMode || !recallMode)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing)
                                ) {
                                    Surface(
                                        onClick = { showNavigatorSheet = true },
                                        shape = RoundedCornerShape(KnowledgeChromeTokens.PillRadius),
                                        color = colors.navyBanner,
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .testTag("reader_navigator_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.GridView,
                                                contentDescription = "Open Navigator",
                                                tint = colors.navyBannerText,
                                                modifier = Modifier.size(13.5.dp)
                                            )
                                            Text(
                                                text = "Index ($activeUnitPos/${studyUnits.size})",
                                                style = TabularIndexTextStyle.copy(fontSize = 11.sp),
                                                color = colors.navyBannerText,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    LazyRow(
                                        state = indexRowState,
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(KnowledgeChromeTokens.JumpChipSpacing),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        itemsIndexed(studyUnits, key = { idx, unit -> "jump_${unit.blockIndex}_$idx" }) { idx, unit ->
                                            val isUnitMastered = unit.blockIndex in mastered
                                            val isUnitStarred = unit.blockIndex in bookmarked
                                            val isFocused = unit.blockIndex == (focusedBlockIndex ?: studyUnits.firstOrNull()?.blockIndex)
                                            val chipBg = when {
                                                isFocused -> colors.teal
                                                isUnitMastered -> colors.greenLight
                                                isUnitStarred -> colors.amberLight
                                                else -> colors.surfaceVariant
                                            }
                                            val chipFg = when {
                                                isFocused -> Color.White
                                                isUnitMastered -> colors.green
                                                isUnitStarred -> colors.amber
                                                else -> colors.inkBold
                                            }
                                            ReaderJumpChip(
                                                label = "${idx + 1}",
                                                isFocused = isFocused,
                                                containerColor = chipBg,
                                                contentColor = chipFg,
                                                borderColor = if (isFocused) colors.teal else colors.border,
                                                onClick = { jumpToBlock(unit.blockIndex) },
                                                modifier = Modifier.testTag("reader_jump_chip_${idx + 1}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                    // Active Recall Live Status & Progress Banner (compact 1-row + slim progress bar)
                    AnimatedVisibility(visible = recallMode && recallableVisibleUnits.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.tealLight.copy(alpha = 0.55f),
                            border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${maskMode.shortLabel} • $revealedVisibleCount/${recallableVisibleUnits.size} revealed",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(
                                            onClick = {
                                                revealedIndices = emptySet()
                                                selfSelectedOptions = emptyMap()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier.heightIn(min = 30.dp)
                                        ) {
                                            Text("Hide All", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.inkBold, maxLines = 1, softWrap = false)
                                        }
                                        TextButton(
                                            onClick = {
                                                revealedIndices = recallableVisibleUnits.map { it.blockIndex }.toSet()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier.heightIn(min = 30.dp)
                                        ) {
                                            Text("Reveal All", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.tealDark, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                val frac = if (recallableVisibleUnits.isNotEmpty()) {
                                    revealedVisibleCount.toFloat() / recallableVisibleUnits.size.toFloat()
                                } else 0f
                                LinearProgressIndicator(
                                    progress = { frac.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = colors.teal,
                                    trackColor = colors.surface
                                )
                            }
                        }
                    }

                    // On-demand Collapsible Search Bar (reclaims ~64dp when closed!)
                    AnimatedVisibility(visible = showSearchBar || searchQuery.isNotEmpty()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search questions, formulas, answers, or types...", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        searchQuery = ""
                                        showSearchBar = false
                                    }
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close search", modifier = Modifier.size(16.dp))
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isDeckMode) {
                FlashcardSpacedDeckView(
                    note = note,
                    deckItems = deckItems,
                    srsMap = srsMap,
                    bookmarked = bookmarked,
                    mastered = mastered,
                    recallMode = recallMode,
                    maskMode = maskMode,
                    flipPair = flipPair,
                    showTypeBadges = showTypeBadges,
                    showOptionsBeforeReveal = showOptionsBeforeReveal,
                    revealedIndices = revealedIndices,
                    selfSelectedOptions = selfSelectedOptions,
                    linkedPaperTitle = linkedPaperTitle,
                    onOpenLinkedPaper = onOpenLinkedPaper,
                    onRevealBlock = { blockIdx ->
                        revealedIndices = revealedIndices + blockIdx
                    },
                    onHideBlock = { blockIdx ->
                        revealedIndices = revealedIndices - blockIdx
                    },
                    onSelectSelfOption = { blockIdx, chosen ->
                        selfSelectedOptions = selfSelectedOptions + (blockIdx to chosen)
                    },
                    onToggleBookmark = { blockIdx ->
                        onToggleBookmark(note, blockIdx)
                    },
                    onToggleMastered = { blockIdx ->
                        onToggleMastered(note, blockIdx)
                    },
                    onRateFlashcard = { blockIdx, rating ->
                        onRateFlashcard(note, blockIdx, rating)
                    },
                    onResetSrs = {
                        onResetFlashcardSrs(note)
                    },
                    onResetFilters = {
                        typeFilter = RecallTypeFilter.ALL
                        starredOnly = false
                        hideMastered = false
                        searchQuery = ""
                    },
                    selectedBlockIndex = focusedBlockIndex,
                    onFocusBlockIndex = { focusedBlockIndex = it },
                    onStartActiveRecall = { recallMode = true },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    state = readerListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Linked Question Set Banner scrolls cleanly with content instead of pinning at top
                    if (hasLinkedBanner) {
                        val linkedId = note.linkedPaperId!!
                        item(key = "linked_paper_banner") {
                            Surface(
                                onClick = { onOpenLinkedPaper?.invoke(linkedId) },
                                shape = RoundedCornerShape(10.dp),
                                color = colors.blueLight,
                                border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Link, contentDescription = null, tint = colors.teal, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Linked Question Set: $linkedPaperTitle",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.tealDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Open Set →",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.teal,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Study-First Guide Banner for Flashcards Decks: Learn clearly first, then launch SM-2 Deck
                    if (hasStudyFirstDeckBanner) {
                        item(key = "study_first_deck_prompt") {
                            val nowMillis = System.currentTimeMillis()
                            val dueCount = studyUnits.count { unit ->
                                val st = srsMap[unit.blockIndex]
                                st != null && st.reviewCount > 0 && SpacedRepetitionEngine.statusOf(st, nowMillis) == FlashcardSrsStatus.DUE
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.tealLight.copy(alpha = 0.55f),
                                border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Study Mode First • ${studyUnits.size} Cards",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkBold
                                        )
                                        Text(
                                            text = if (dueCount > 0) "$dueCount due for SM-2 recall. Read clearly here first, then start Deck when ready."
                                            else "Review questions & answers clearly here first, then launch Deck or Active Recall.",
                                            fontSize = 11.sp,
                                            color = colors.inkMuted,
                                            lineHeight = 15.sp
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            // [DEPRECATED 2026-12-01] Reason: Setting only isDeckMode = true opened Browse Deck without srs_rating_dock despite the Study-First SM-2 banner copy. Restore if: Start Deck should open passive Browse Deck mode.
                                            isDeckMode = true
                                            recallMode = true
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .testTag("study_first_start_deck_button")
                                    ) {
                                        Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Start Deck", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    if (visibleBlocks.isEmpty()) {
                        item(key = "reader_empty_filtered") {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(0.8.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No matching items for the selected filters.",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = {
                                            typeFilter = RecallTypeFilter.ALL
                                            starredOnly = false
                                            hideMastered = false
                                            searchQuery = ""
                                        }
                                    ) {
                                        Text("Show All Items")
                                    }
                                }
                            }
                        }
                    } else {
                        items(visibleBlocks, key = { "block_${it.blockIndex}" }) { block ->
                            val isStarred = block.blockIndex in bookmarked
                            val isMastered = block.blockIndex in mastered
                            val isHiddenRecall = recallMode &&
                                ((block is StudyNoteBlock.OneLiner && block.hasRecallTarget) || block is StudyNoteBlock.MultiLinerCard) &&
                                block.blockIndex !in revealedIndices
                            val isExpanded = expandedCardOverrides[block.blockIndex] ?: expandAllMultiLiners

                            KnowledgeBlockItemView(
                                block = block,
                                isStarred = isStarred,
                                isMastered = isMastered,
                                isHiddenRecall = isHiddenRecall,
                                recallMode = recallMode,
                                maskMode = maskMode,
                                flipPair = flipPair,
                                showTypeBadges = showTypeBadges,
                                showOptionsBeforeReveal = showOptionsBeforeReveal,
                                selectedSelfOption = selfSelectedOptions[block.blockIndex],
                                onSelectSelfOption = { chosen ->
                                    selfSelectedOptions = selfSelectedOptions + (block.blockIndex to chosen)
                                },
                                isExpanded = isExpanded,
                                onReveal = { revealedIndices = revealedIndices + block.blockIndex },
                                onHide = { revealedIndices = revealedIndices - block.blockIndex },
                                onToggleExpand = {
                                    expandedCardOverrides = expandedCardOverrides + (block.blockIndex to !isExpanded)
                                },
                                onToggleStar = { onToggleBookmark(note, block.blockIndex) },
                                onToggleMastered = { onToggleMastered(note, block.blockIndex) }
                            )
                        }
                    }
                    item(key = "reader_bottom_spacer") { Spacer(modifier = Modifier.height(36.dp)) }
                }
            }
        }
    }
    }

    if (showNotebookDictation) {
        NotebookDictationScreen(
            note = note,
            blocks = visibleBlocks.ifEmpty { blocks },
            preferredEnglishVariant = preferredEnglishVariant,
            onLogStudySeconds = onRecordStudySeconds,
            onDismiss = { showNotebookDictation = false }
        )
    }

    KnowledgeNavigatorSideSheet(
        isOpen = showNavigatorSheet,
        onDismiss = { showNavigatorSheet = false },
        noteTitle = note.title,
        badgeLabel = note.effectiveBadgeLabel(),
        allBlocks = blocks,
        bookmarkedIndices = bookmarked,
        masteredIndices = mastered,
        srsMap = srsMap,
        currentBlockIndex = focusedBlockIndex,
        onJumpToBlock = { targetIdx ->
            showNavigatorSheet = false
            jumpToBlock(targetIdx)
        },
        onScrollToTop = {
            showNavigatorSheet = false
            focusedBlockIndex = null
            isDeckMode = false
            coroutineScope.launch { readerListState.animateScrollToItem(0) }
        }
    )

    if (showAppendSheet && onAppendToNote != null) {
        AppendKnowledgeSheet(
            note = note,
            existingUnitCount = totalStudyItems,
            onAppendText = { rawAppend, skipDuplicates, onDone ->
                onAppendToNote(rawAppend, skipDuplicates, onDone)
            },
            onDismiss = { showAppendSheet = false }
        )
    }
}

@Composable
private fun ActiveRecallSettingsDialog(
    recallMode: Boolean,
    maskMode: RecallMaskMode,
    typeFilter: RecallTypeFilter,
    showTypeBadges: Boolean,
    showOptionsBeforeReveal: Boolean,
    isDeckMode: Boolean,
    totalItems: Int,
    incorrectCount: Int,
    skippedCount: Int,
    mcqCount: Int,
    conceptCount: Int,
    oneLinerCount: Int,
    qaCount: Int,
    onToggleRecallMode: (Boolean) -> Unit,
    onSelectMaskMode: (RecallMaskMode) -> Unit,
    onSelectTypeFilter: (RecallTypeFilter) -> Unit,
    onToggleShowTypeBadges: (Boolean) -> Unit,
    onToggleShowOptionsBeforeReveal: (Boolean) -> Unit,
    onToggleDeckMode: (Boolean) -> Unit,
    onRevealAll: () -> Unit,
    onHideAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 720.dp)
                .testTag("active_recall_settings_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(shape = RoundedCornerShape(10.dp), color = colors.tealLight) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = colors.tealDark,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Active Recall Studio Setup",
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Choose question types, masking rules & drill mode",
                                fontSize = 11.5.sp,
                                color = colors.inkMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close setup", tint = colors.inkMuted)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Section 1: Master Active Recall Switch
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (recallMode) colors.tealLight.copy(alpha = 0.45f) else colors.surfaceVariant,
                        border = BorderStroke(1.dp, if (recallMode) colors.teal else colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Enable Active Recall Masking",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = "Conceals target answers so you actively retrieve knowledge before verifying.",
                                    fontSize = 11.sp,
                                    color = colors.inkMuted
                                )
                            }
                            Switch(
                                checked = recallMode,
                                onCheckedChange = onToggleRecallMode,
                                colors = SwitchDefaults.colors(checkedTrackColor = colors.teal)
                            )
                        }
                    }

                    // Section 2: What Should Active Recall Hide / Prompt?
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "RECALL MASKING STRATEGY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = colors.inkMuted
                        )
                        RecallMaskMode.entries.forEach { mode ->
                            val selected = maskMode == mode
                            Surface(
                                onClick = { onSelectMaskMode(mode) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.tealLight.copy(alpha = 0.55f) else colors.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(if (selected) 1.5.dp else 0.8.dp, if (selected) colors.teal else colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (selected) colors.teal else colors.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) colors.tealDark else colors.inkBold
                                        )
                                        Text(
                                            text = mode.subtitle,
                                            fontSize = 11.sp,
                                            color = colors.inkMuted,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section 3: Filter by Question Type / Remediation Status
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "QUESTION & CONTENT TYPE FILTER",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = colors.inkMuted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val typeOptions = buildList {
                                add(RecallTypeFilter.ALL to totalItems)
                                if (incorrectCount > 0) add(RecallTypeFilter.INCORRECT to incorrectCount)
                                if (skippedCount > 0) add(RecallTypeFilter.SKIPPED to skippedCount)
                                if (mcqCount > 0) add(RecallTypeFilter.MCQ to mcqCount)
                                if (conceptCount > 0) add(RecallTypeFilter.CONCEPTS to conceptCount)
                                if (oneLinerCount > 0) add(RecallTypeFilter.ONE_LINERS to oneLinerCount)
                                if (qaCount > 0) add(RecallTypeFilter.QA_CARDS to qaCount)
                            }
                            typeOptions.forEach { (option, count) ->
                                val isSel = typeFilter == option
                                FilterChip(
                                    selected = isSel,
                                    onClick = { onSelectTypeFilter(option) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    label = {
                                        Text(
                                            text = "${option.label} ($count)",
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.tealLight,
                                        selectedLabelColor = colors.tealDark
                                    )
                                )
                            }
                        }
                    }

                    // Section 4: Card Display & Drill Preferences
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CARD PRESENTATION & VISIBILITY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = colors.inkMuted
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(0.8.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Show Question Type & Status Tags", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                                        Text("Displays MCQ/Formula/Concept type & Incorrect/Skipped tags", fontSize = 10.5.sp, color = colors.inkMuted)
                                    }
                                    Switch(
                                        checked = showTypeBadges,
                                        onCheckedChange = onToggleShowTypeBadges,
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal)
                                    )
                                }
                                HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Show MCQ Choices Before Reveal", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                                        Text("Inspect & test options (A–D) before revealing the key", fontSize = 10.5.sp, color = colors.inkMuted)
                                    }
                                    Switch(
                                        checked = showOptionsBeforeReveal,
                                        onCheckedChange = onToggleShowOptionsBeforeReveal,
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal)
                                    )
                                }
                                HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Focused Flashcard Deck Mode", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                                        Text("Study one question at a time with Got It & Prev/Next controls", fontSize = 10.5.sp, color = colors.inkMuted)
                                    }
                                    Switch(
                                        checked = isDeckMode,
                                        onCheckedChange = onToggleDeckMode,
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal)
                                    )
                                }
                            }
                        }
                    }

                    // Quick Batch Reveal / Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onHideAll()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Reset Recall", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                onRevealAll()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Reveal All", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Done & Apply", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// DEPRECATED (2026-11-29): Extracted KnowledgeBlockItemView to com.example.ui.components.KnowledgeBlockViews.kt for modular clarity; restore from git/component if reverting modularization.

