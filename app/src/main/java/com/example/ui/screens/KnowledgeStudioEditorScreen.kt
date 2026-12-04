package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperEntity
import com.example.model.FolderItem
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgePromptConfig
import com.example.model.KnowledgeTransformAction
import com.example.model.PromptPreset
import com.example.model.PromptPresetMode
import com.example.ui.KnowledgeEditorDraft
import com.example.ui.components.KnowledgeBlockItemView
import com.example.ui.components.PromptPresetBar
import com.example.ui.components.PromptPresetOverlays
import com.example.ui.components.rememberPromptPresetDialogState
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.util.StudyNoteBlock
import com.example.util.StudyNoteParser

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
    val tokens = ExamTheme.tokens
    val animMs = tokens.motionDurationMs(200)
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
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .heightIn(min = tokens.minTouchTarget)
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
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .heightIn(min = tokens.minTouchTarget)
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
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.teal,
                                        contentColor = Color.White,
                                        disabledContainerColor = colors.border,
                                        disabledContentColor = colors.muted
                                    ),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = tokens.minTouchTarget)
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
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = tokens.minTouchTarget)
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
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = tokens.minTouchTarget)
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
                    val editorHeaderContent: @Composable () -> Unit = {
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

                                AnimatedVisibility(
                                    visible = showMetadataPanel,
                                    enter = expandVertically(tween(animMs)) + fadeIn(tween(animMs)),
                                    exit = shrinkVertically(tween(animMs)) + fadeOut(tween(animMs))
                                ) {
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

                                        val adaptive = ExamTheme.adaptive
                                        if (adaptive.shouldStackPairedControls) {
                                            OutlinedTextField(
                                                value = promptState.customCollectionLabel,
                                                onValueChange = { promptState.customCollectionLabel = it },
                                                label = { Text("Custom Badge Name") },
                                                placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("e.g., Revision Codex") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 56.dp)
                                            )
                                            OutlinedTextField(
                                                value = sourceAi,
                                                onValueChange = { sourceAi = it },
                                                label = { Text("Origin Tag (Optional)") },
                                                placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("Auto / ChatGPT / Self") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 56.dp)
                                            )
                                        } else {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                OutlinedTextField(
                                                    value = promptState.customCollectionLabel,
                                                    onValueChange = { promptState.customCollectionLabel = it },
                                                    label = { Text("Custom Badge Name") },
                                                    placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("e.g., Revision Codex") },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 56.dp)
                                                )
                                                OutlinedTextField(
                                                    value = sourceAi,
                                                    onValueChange = { sourceAi = it },
                                                    label = { Text("Origin Tag (Optional)") },
                                                    placeholder = { com.example.ui.components.SingleLineEllipsizedPlaceholder("Auto / ChatGPT / Self") },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 56.dp)
                                                )
                                            }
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

                        // Toolbar: Write vs Live Preview + Paste + 1-Tap Transform Chips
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
                                    shape = RoundedCornerShape(tokens.pillRadius),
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
                                    modifier = Modifier
                                        .heightIn(min = tokens.minTouchTarget)
                                        .testTag("knowledge_editor_write_mode_chip")
                                )
                                FilterChip(
                                    selected = isPreviewMode,
                                    onClick = { isPreviewMode = true },
                                    shape = RoundedCornerShape(tokens.pillRadius),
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
                                    modifier = Modifier
                                        .heightIn(min = tokens.minTouchTarget)
                                        .testTag("knowledge_editor_preview_mode_chip")
                                )

                                if (!isPreviewMode) {
                                    previousContentBeforeTransform?.let { previousRaw ->
                                        OutlinedButton(
                                            onClick = {
                                                rawContent = previousRaw
                                                previousContentBeforeTransform = null
                                            },
                                            shape = RoundedCornerShape(tokens.pillRadius),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = tokens.minTouchTarget)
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
                                            shape = RoundedCornerShape(tokens.pillRadius),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .heightIn(min = tokens.minTouchTarget)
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
                                        shape = RoundedCornerShape(tokens.pillRadius),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = tokens.minTouchTarget)
                                            .testTag("knowledge_paste_clipboard_button")
                                    ) {
                                        Icon(Icons.Default.ContentPaste, contentDescription = "Paste from clipboard", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Paste", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = !isPreviewMode,
                                enter = expandVertically(tween(animMs)) + fadeIn(tween(animMs)),
                                exit = shrinkVertically(tween(animMs)) + fadeOut(tween(animMs))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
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
                                            shape = RoundedCornerShape(tokens.pillRadius),
                                            color = colors.blueLight,
                                            border = BorderStroke(0.7.dp, colors.teal.copy(alpha = 0.35f)),
                                            modifier = Modifier.heightIn(min = tokens.minTouchTarget)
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
                    // TAB 1: Full AI Prompt Generator inside Knowledge Set sheet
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
                                shape = RoundedCornerShape(tokens.cardRadius),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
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
                            folders = folders,
                            tokens = tokens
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
