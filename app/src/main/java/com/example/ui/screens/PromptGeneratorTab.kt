package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.FlashcardPromptConfig
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgePromptConfig
import com.example.model.PromptPresetMode
import com.example.model.QuestionPromptConfig
import com.example.model.VocabularyPromptConfig
import com.example.ui.MainViewModel
import com.example.ui.components.PromptPresetBar
import com.example.ui.components.PromptPresetOverlays
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.rememberPromptPresetDialogState
import com.example.ui.components.rememberRouteLazyListState
import com.example.ui.theme.ExamTheme
import kotlinx.coroutines.delay

@Composable
fun PromptGeneratorTab(
    viewModel: MainViewModel,
    onNavigateToCreator: () -> Unit,
    onOpenKnowledgeStudio: (title: String, subject: String, collectionType: KnowledgeCollectionType, rule: KnowledgeFormatRule) -> Unit = { _, _, _, _ -> },
    onOpenVocabularyHub: (languageFilter: String?) -> Unit = {},
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() },
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val activeMode = viewModel.promptBuilderMode
    val qState = viewModel.questionPromptState
    val knowledgeState = viewModel.knowledgePromptState
    val flashcardState = viewModel.flashcardPromptState
    val vocabState = viewModel.vocabularyPromptState
    val promptPresets by viewModel.promptPresets.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val vocabularyDecks by viewModel.vocabularyDecks.collectAsStateWithLifecycle()
    val headwordInbox by viewModel.headwordInbox.collectAsStateWithLifecycle()
    val dismissedWordKeys by viewModel.dismissedWordKeys.collectAsStateWithLifecycle()

    var copied by remember { mutableStateOf(false) }
    var showConfirmResetDialog by remember { mutableStateOf(false) }
    val presetDialogState = rememberPromptPresetDialogState()

    // Collapsible advanced settings per mode (defaults expanded; auto-compacts when a preset is selected)
    var showQuestionAdvanced by rememberSaveable { mutableStateOf(true) }
    var showKnowledgeAdvanced by rememberSaveable { mutableStateOf(true) }
    var showFlashcardAdvanced by rememberSaveable { mutableStateOf(true) }
    var showVocabAdvanced by rememberSaveable { mutableStateOf(true) }

    // Undo snapshots for Clear so users never fear resetting for another exam
    var clearedQuestionUndo by remember { mutableStateOf<Triple<QuestionPromptConfig, String, String?>?>(null) }
    var clearedKnowledgeUndo by remember { mutableStateOf<Triple<KnowledgePromptConfig, String, String?>?>(null) }
    var clearedFlashcardUndo by remember { mutableStateOf<Triple<FlashcardPromptConfig, String, String?>?>(null) }
    var clearedVocabUndo by remember { mutableStateOf<Triple<VocabularyPromptConfig, String, String?>?>(null) }

    val qConfig = qState.toConfig()
    val kConfig = knowledgeState.toConfig()
    val fConfig = flashcardState.toConfig()
    val vConfig = vocabState.toConfig()

    // Auto-remember last used configuration safely across restarts (debounced)
    LaunchedEffect(qConfig) {
        delay(250)
        if (qConfig != QuestionPromptConfig()) {
            viewModel.persistPromptDraft(PromptPresetMode.QUESTION_SET)
        }
    }
    LaunchedEffect(kConfig) {
        delay(250)
        if (kConfig != KnowledgePromptConfig()) {
            viewModel.persistPromptDraft(PromptPresetMode.KNOWLEDGE_SET)
        }
    }
    LaunchedEffect(fConfig) {
        delay(250)
        if (fConfig != FlashcardPromptConfig()) {
            viewModel.persistPromptDraft(PromptPresetMode.FLASHCARD_SET)
        }
    }
    LaunchedEffect(vConfig) {
        delay(250)
        if (vConfig != VocabularyPromptConfig()) {
            viewModel.persistPromptDraft(PromptPresetMode.VOCABULARY)
        }
    }

    val activePresetMode = activeMode.toPresetMode()
    val activePreset = viewModel.getActivePromptPreset(activePresetMode)
    val isCurrentPresetModified = remember(activePreset, activeMode, qConfig, kConfig, fConfig, vConfig) {
        if (activePreset == null) {
            false
        } else {
            when (activeMode) {
                PromptBuilderMode.QUESTION_SET -> activePreset.questionConfig?.normalized() != qConfig
                PromptBuilderMode.KNOWLEDGE_SET -> activePreset.knowledgeConfig?.normalized() != kConfig
                PromptBuilderMode.FLASHCARD_SET -> activePreset.flashcardConfig?.normalized() != fConfig
                PromptBuilderMode.VOCABULARY -> activePreset.vocabularyConfig?.normalized() != vConfig
            }
        }
    }
    val suggestedPresetName = remember(activeMode, qConfig, kConfig, fConfig, vConfig) {
        when (activeMode) {
            PromptBuilderMode.QUESTION_SET -> qConfig.suggestName()
            PromptBuilderMode.KNOWLEDGE_SET -> kConfig.suggestName()
            PromptBuilderMode.FLASHCARD_SET -> fConfig.suggestName()
            PromptBuilderMode.VOCABULARY -> vConfig.suggestName()
        }
    }
    val matchingConfigPreset = remember(promptPresets, activeMode, qConfig, kConfig, fConfig, vConfig) {
        promptPresets.firstOrNull { preset ->
            preset.mode == activePresetMode && when (activeMode) {
                PromptBuilderMode.QUESTION_SET -> preset.questionConfig?.normalized() == qConfig
                PromptBuilderMode.KNOWLEDGE_SET -> preset.knowledgeConfig?.normalized() == kConfig
                PromptBuilderMode.FLASHCARD_SET -> preset.flashcardConfig?.normalized() == fConfig
                PromptBuilderMode.VOCABULARY -> preset.vocabularyConfig?.normalized() == vConfig
            }
        }
    }

    val hasNonDefaultPromptInput = when (activeMode) {
        PromptBuilderMode.QUESTION_SET ->
            qConfig != QuestionPromptConfig() || qState.topic.isNotBlank() || activePreset != null
        PromptBuilderMode.KNOWLEDGE_SET ->
            kConfig != KnowledgePromptConfig() || knowledgeState.topic.isNotBlank() || activePreset != null
        PromptBuilderMode.FLASHCARD_SET ->
            fConfig != FlashcardPromptConfig() || flashcardState.topic.isNotBlank() || activePreset != null
        PromptBuilderMode.VOCABULARY ->
            vConfig != VocabularyPromptConfig() || vocabState.topic.isNotBlank() || activePreset != null
    }

    val clearCurrentMode: () -> Unit = {
        when (activeMode) {
            PromptBuilderMode.QUESTION_SET -> {
                clearedQuestionUndo = Triple(qConfig, qState.topic, viewModel.activeQuestionPresetId)
                viewModel.clearPromptModeState(PromptPresetMode.QUESTION_SET)
                showQuestionAdvanced = true
            }
            PromptBuilderMode.KNOWLEDGE_SET -> {
                clearedKnowledgeUndo = Triple(kConfig, knowledgeState.topic, viewModel.activeKnowledgePresetId)
                viewModel.clearPromptModeState(PromptPresetMode.KNOWLEDGE_SET)
                showKnowledgeAdvanced = true
            }
            PromptBuilderMode.FLASHCARD_SET -> {
                clearedFlashcardUndo = Triple(fConfig, flashcardState.topic, viewModel.activeFlashcardPresetId)
                viewModel.clearPromptModeState(PromptPresetMode.FLASHCARD_SET)
                showFlashcardAdvanced = true
            }
            PromptBuilderMode.VOCABULARY -> {
                clearedVocabUndo = Triple(vConfig, vocabState.topic, viewModel.activeVocabularyPresetId)
                viewModel.clearPromptModeState(PromptPresetMode.VOCABULARY)
                showVocabAdvanced = true
            }
        }
        copied = false
    }

    val requestResetCurrentMode: () -> Unit = {
        if (hasNonDefaultPromptInput) {
            showConfirmResetDialog = true
        } else {
            clearCurrentMode()
        }
    }

    if (showConfirmResetDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmResetDialog = false },
            shape = RoundedCornerShape(tokens.dialogRadius),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Reset ${activeMode.title} Prompt Form?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This clears your topic, custom prompt parameters, and active preset selection back to defaults. You can still restore them via Undo Clear in the preset bar."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmResetDialog = false
                        clearCurrentMode()
                    },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) {
                    Text("Reset Form", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmResetDialog = false },
                    shape = RoundedCornerShape(tokens.controlRadius),
                    modifier = Modifier.heightIn(min = tokens.minTouchTarget)
                ) {
                    Text("Cancel", color = colors.inkBold)
                }
            }
        )
    }

    val undoClearCurrentMode: () -> Unit = {
        when (activeMode) {
            PromptBuilderMode.QUESTION_SET -> clearedQuestionUndo?.let { (cfg, prevTopic, prevId) ->
                qState.applyConfig(cfg, preserveTopic = false)
                qState.topic = prevTopic
                viewModel.setActivePromptPresetId(PromptPresetMode.QUESTION_SET, prevId)
                viewModel.persistPromptDraft(PromptPresetMode.QUESTION_SET)
                clearedQuestionUndo = null
            }
            PromptBuilderMode.KNOWLEDGE_SET -> clearedKnowledgeUndo?.let { (cfg, prevTopic, prevId) ->
                knowledgeState.applyConfig(cfg, preserveTopic = false)
                knowledgeState.topic = prevTopic
                viewModel.setActivePromptPresetId(PromptPresetMode.KNOWLEDGE_SET, prevId)
                viewModel.persistPromptDraft(PromptPresetMode.KNOWLEDGE_SET)
                clearedKnowledgeUndo = null
            }
            PromptBuilderMode.FLASHCARD_SET -> clearedFlashcardUndo?.let { (cfg, prevTopic, prevId) ->
                flashcardState.applyConfig(cfg, preserveTopic = false)
                flashcardState.topic = prevTopic
                viewModel.setActivePromptPresetId(PromptPresetMode.FLASHCARD_SET, prevId)
                viewModel.persistPromptDraft(PromptPresetMode.FLASHCARD_SET)
                clearedFlashcardUndo = null
            }
            PromptBuilderMode.VOCABULARY -> clearedVocabUndo?.let { (cfg, prevTopic, prevId) ->
                vocabState.applyConfig(cfg, preserveTopic = false)
                vocabState.topic = prevTopic
                viewModel.setActivePromptPresetId(PromptPresetMode.VOCABULARY, prevId)
                viewModel.persistPromptDraft(PromptPresetMode.VOCABULARY)
                clearedVocabUndo = null
            }
        }
    }

    val countInt = qState.questionCount.toInt()

    val effectiveExplanationLanguage by remember(
        qState.questionLanguage,
        qState.explanationChoice,
        qState.customExplanationLanguage
    ) {
        derivedStateOf {
            resolveEffectiveExplanationLanguage(
                questionLanguage = qState.questionLanguage,
                explanationChoice = qState.explanationChoice,
                customExplanationLanguage = qState.customExplanationLanguage
            )
        }
    }

    val generatedPrompt by remember(
        qState.examType, qState.subject, qState.moduleCode, qState.topic, countInt, qState.difficulty, qState.questionType,
        qState.questionLanguage, effectiveExplanationLanguage, qState.explainAllFourOptions,
        qState.includeFormulasAndDiagrams, qState.promptPhasingStyle, qState.enableQuantityCorrectionRule,
        qState.targetOutputFormat, qState.promptDensity, qState.optionCount
    ) {
        derivedStateOf {
            buildQuestionSetPrompt(
                qState = qState,
                effectiveExplanationLanguage = effectiveExplanationLanguage
            )
        }
    }

    val existingVocabWordsForLang = remember(
        vocabularyDecks,
        headwordInbox,
        dismissedWordKeys,
        vocabState.language,
        vocabState.levelCode,
        vocabState.customLevelLabel
    ) {
        viewModel.existingVocabularyAndQueuedWords(
            language = vocabState.language,
            levelCode = vocabState.levelCode,
            customLevelLabel = vocabState.customLevelLabel
        )
    }
    val generatedVocabPrompt = remember(
        vConfig, vocabState.topic, vocabState.excludeAlreadySavedWords, existingVocabWordsForLang
    ) {
        vocabState.buildPrompt(existingVocabWordsForLang)
    }

    val activePrompt = when (activeMode) {
        PromptBuilderMode.QUESTION_SET -> generatedPrompt
        PromptBuilderMode.KNOWLEDGE_SET -> knowledgeState.buildPrompt()
        PromptBuilderMode.FLASHCARD_SET -> flashcardState.buildPrompt()
        PromptBuilderMode.VOCABULARY -> generatedVocabPrompt
    }

    LaunchedEffect(activePrompt) {
        copied = false
    }

    val copyAction = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val label = when (activeMode) {
            PromptBuilderMode.QUESTION_SET -> "AI Exam Prompt"
            PromptBuilderMode.KNOWLEDGE_SET -> "AI Knowledge Prompt"
            PromptBuilderMode.FLASHCARD_SET -> "AI Flashcard Prompt"
            PromptBuilderMode.VOCABULARY -> "AI Vocabulary Prompt"
        }
        val toastText = when (activeMode) {
            PromptBuilderMode.QUESTION_SET -> "Prompt copied to clipboard"
            PromptBuilderMode.KNOWLEDGE_SET -> "Knowledge prompt copied to clipboard"
            PromptBuilderMode.FLASHCARD_SET -> "Flashcard prompt copied to clipboard"
            PromptBuilderMode.VOCABULARY -> "Vocabulary prompt copied to clipboard"
        }
        val clip = ClipData.newPlainText(label, activePrompt)
        clipboard.setPrimaryClip(clip)
        copied = true
        Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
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

    val promptListState = rememberRouteLazyListState(
        memory = scrollMemory,
        routeKey = "tab:prompt:${activeMode.name}"
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = promptListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = tokens.spacingMd)
                .testTag("prompt_lazy_column"),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
        ) {
            item(key = "top_spacer") { Spacer(modifier = Modifier.height(tokens.spacingXs)) }

            // 1. Top Header Card
            item(key = "header") {
                Card(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    colors = CardDefaults.cardColors(containerColor = tokens.cardContainerColor(colors)),
                    border = tokens.cardBorderStroke(colors),
                    elevation = CardDefaults.cardElevation(defaultElevation = tokens.cardShadowElevation(colors))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = tokens.cardPaddingHorizontal, vertical = tokens.cardPaddingVertical),
                        verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = colors.amberLight,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = colors.amber,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI Prompt Builder",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Zero-drift prompts for Gemini, Claude, and ChatGPT",
                                    fontSize = 12.sp,
                                    color = colors.inkMuted,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
                        ) {
                            PromptBuilderMode.entries.chunked(2).forEach { rowModes ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs)
                                ) {
                                    rowModes.forEach { mode ->
                                        val isSelected = activeMode == mode
                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.promptBuilderMode = mode
                                                copied = false
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .heightIn(min = tokens.minTouchTarget)
                                                .testTag(mode.testTag),
                                            shape = RoundedCornerShape(tokens.controlRadius),
                                            color = if (isSelected) colors.tealLight else colors.surfaceVariant.copy(alpha = 0.6f),
                                            border = BorderStroke(
                                                if (isSelected) 1.5.dp else tokens.cardBorderWidth.coerceAtLeast(0.6.dp),
                                                if (isSelected) colors.teal else colors.border
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                                Text(
                                                    text = mode.title,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) colors.teal else colors.inkBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = mode.subtitle,
                                                    fontSize = 10.sp,
                                                    color = if (isSelected) colors.tealDark else colors.inkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val stackTopActions = LocalDensity.current.fontScale >= 1.35f
                        if (stackTopActions) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(tokens.spacingXs)
                            ) {
                                Button(
                                    onClick = copyAction,
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (copied) colors.green else colors.navyBanner,
                                        contentColor = colors.navyBannerText
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = tokens.minTouchTarget)
                                        .testTag("prompt_header_copy_button")
                                ) {
                                    Icon(
                                        if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (copied) "Copied!" else "Copy Prompt",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        requestResetCurrentMode()
                                    },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                    border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(0.8.dp), colors.border),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = tokens.minTouchTarget)
                                        .testTag("prompt_reset_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Reset prompt parameters",
                                        modifier = Modifier.size(16.dp),
                                        tint = colors.inkMuted
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Reset",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(tokens.spacingXs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = copyAction,
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (copied) colors.green else colors.navyBanner,
                                        contentColor = colors.navyBannerText
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = tokens.minTouchTarget)
                                        .testTag("prompt_header_copy_button")
                                ) {
                                    Icon(
                                        if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (copied) "Copied!" else "Copy Prompt",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        requestResetCurrentMode()
                                    },
                                    shape = RoundedCornerShape(tokens.controlRadius),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                                    border = BorderStroke(tokens.cardBorderWidth.coerceAtLeast(0.8.dp), colors.border),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = tokens.minTouchTarget)
                                        .testTag("prompt_reset_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Reset prompt parameters",
                                        modifier = Modifier.size(16.dp),
                                        tint = colors.inkMuted
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Reset",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1b. Saved Prompt Presets Bar (Dropdown + Save/Update + Clear + Collapse)
            item(key = "saved_prompt_presets_bar") {
                val activeShowAdvanced = when (activeMode) {
                    PromptBuilderMode.QUESTION_SET -> showQuestionAdvanced
                    PromptBuilderMode.KNOWLEDGE_SET -> showKnowledgeAdvanced
                    PromptBuilderMode.FLASHCARD_SET -> showFlashcardAdvanced
                    PromptBuilderMode.VOCABULARY -> showVocabAdvanced
                }
                val canUndo = when (activeMode) {
                    PromptBuilderMode.QUESTION_SET -> clearedQuestionUndo != null
                    PromptBuilderMode.KNOWLEDGE_SET -> clearedKnowledgeUndo != null
                    PromptBuilderMode.FLASHCARD_SET -> clearedFlashcardUndo != null
                    PromptBuilderMode.VOCABULARY -> clearedVocabUndo != null
                }
                PromptPresetBar(
                    mode = activePresetMode,
                    presets = promptPresets,
                    activePreset = activePreset,
                    isModified = isCurrentPresetModified,
                    suggestedPresetName = suggestedPresetName,
                    matchingConfigPreset = matchingConfigPreset,
                    canUndoClear = canUndo,
                    showAdvancedSettings = activeShowAdvanced,
                    onToggleAdvancedSettings = {
                        when (activeMode) {
                            PromptBuilderMode.QUESTION_SET -> showQuestionAdvanced = !showQuestionAdvanced
                            PromptBuilderMode.KNOWLEDGE_SET -> showKnowledgeAdvanced = !showKnowledgeAdvanced
                            PromptBuilderMode.FLASHCARD_SET -> showFlashcardAdvanced = !showFlashcardAdvanced
                            PromptBuilderMode.VOCABULARY -> showVocabAdvanced = !showVocabAdvanced
                        }
                    },
                    onSelectPreset = { preset ->
                        viewModel.selectPromptPreset(preset, applyToMainBuilder = true)
                        when (preset.mode) {
                            PromptPresetMode.QUESTION_SET -> {
                                clearedQuestionUndo = null
                                showQuestionAdvanced = false
                            }
                            PromptPresetMode.KNOWLEDGE_SET -> {
                                clearedKnowledgeUndo = null
                                showKnowledgeAdvanced = false
                            }
                            PromptPresetMode.FLASHCARD_SET -> {
                                clearedFlashcardUndo = null
                                showFlashcardAdvanced = false
                            }
                            PromptPresetMode.VOCABULARY -> {
                                clearedVocabUndo = null
                                showVocabAdvanced = false
                            }
                        }
                        copied = false
                        Toast.makeText(context, "Loaded preset \"${preset.name}\"", Toast.LENGTH_SHORT).show()
                    },
                    onSaveNewPreset = { presetName ->
                        val saved = viewModel.saveNewPromptPreset(
                            mode = activePresetMode,
                            rawName = presetName,
                            questionConfig = if (activePresetMode == PromptPresetMode.QUESTION_SET) qConfig else null,
                            knowledgeConfig = if (activePresetMode == PromptPresetMode.KNOWLEDGE_SET) kConfig else null,
                            flashcardConfig = if (activePresetMode == PromptPresetMode.FLASHCARD_SET) fConfig else null,
                            vocabularyConfig = if (activePresetMode == PromptPresetMode.VOCABULARY) vConfig else null
                        )
                        Toast.makeText(context, "Saved preset \"${saved.name}\"", Toast.LENGTH_SHORT).show()
                    },
                    onUpdateExistingPreset = { presetId, newName ->
                        viewModel.updatePromptPreset(
                            presetId = presetId,
                            newName = newName,
                            questionConfig = if (activePresetMode == PromptPresetMode.QUESTION_SET) qConfig else null,
                            knowledgeConfig = if (activePresetMode == PromptPresetMode.KNOWLEDGE_SET) kConfig else null,
                            flashcardConfig = if (activePresetMode == PromptPresetMode.FLASHCARD_SET) fConfig else null,
                            vocabularyConfig = if (activePresetMode == PromptPresetMode.VOCABULARY) vConfig else null
                        )
                        Toast.makeText(context, "Preset updated", Toast.LENGTH_SHORT).show()
                    },
                    onRenamePreset = { presetId, newName ->
                        viewModel.renamePromptPreset(presetId, newName)
                        Toast.makeText(context, "Renamed to \"$newName\"", Toast.LENGTH_SHORT).show()
                    },
                    onDuplicatePreset = { presetId ->
                        val copy = viewModel.duplicatePromptPreset(presetId)
                        if (copy != null) {
                            Toast.makeText(context, "Duplicated as \"${copy.name}\"", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onTogglePinPreset = { presetId ->
                        viewModel.togglePinPromptPreset(presetId)
                    },
                    onDeletePreset = { presetId ->
                        viewModel.deletePromptPreset(presetId)
                        Toast.makeText(context, "Preset deleted", Toast.LENGTH_SHORT).show()
                    },
                    onClearForm = clearCurrentMode,
                    onUndoClear = undoClearCurrentMode,
                    externalDialogState = presetDialogState
                )
            }

            when (activeMode) {
                PromptBuilderMode.KNOWLEDGE_SET -> {
                    knowledgePromptBuilderItems(
                        state = knowledgeState,
                        colors = colors,
                        fieldColors = fieldColors,
                        context = context,
                        haptic = haptic,
                        copied = copied,
                        onCopyPrompt = copyAction,
                        onOpenKnowledgeStudio = onOpenKnowledgeStudio,
                        showAdvancedSettings = showKnowledgeAdvanced,
                        onToggleAdvancedSettings = { showKnowledgeAdvanced = !showKnowledgeAdvanced },
                        folders = folders,
                        tokens = tokens
                    )
                }
                PromptBuilderMode.FLASHCARD_SET -> {
                    flashcardPromptBuilderItems(
                        state = flashcardState,
                        colors = colors,
                        fieldColors = fieldColors,
                        context = context,
                        haptic = haptic,
                        copied = copied,
                        onCopyPrompt = copyAction,
                        onOpenFlashcardStudio = onOpenKnowledgeStudio,
                        showAdvancedSettings = showFlashcardAdvanced,
                        onToggleAdvancedSettings = { showFlashcardAdvanced = !showFlashcardAdvanced },
                        folders = folders,
                        tokens = tokens
                    )
                }
                PromptBuilderMode.VOCABULARY -> {
                    vocabularyPromptGeneratorItems(
                        state = vocabState,
                        colors = colors,
                        generatedPrompt = generatedVocabPrompt,
                        copied = copied,
                        existingLanguageWordCount = existingVocabWordsForLang.size,
                        showAdvancedSettings = showVocabAdvanced,
                        onExpandAdvancedSettings = { showVocabAdvanced = true },
                        onCopyPrompt = copyAction,
                        onOpenVocabularyHub = { onOpenVocabularyHub(vocabState.language) },
                        tokens = tokens
                    )
                }
                PromptBuilderMode.QUESTION_SET -> {
                    questionPromptBuilderItems(
                        qState = qState,
                        qConfig = qConfig,
                        countInt = countInt,
                        effectiveExplanationLanguage = effectiveExplanationLanguage,
                        generatedPrompt = generatedPrompt,
                        copied = copied,
                        onCopyPrompt = copyAction,
                        onNavigateToCreator = onNavigateToCreator,
                        showAdvancedSettings = showQuestionAdvanced,
                        onExpandAdvancedSettings = { showQuestionAdvanced = true },
                        folders = folders,
                        colors = colors,
                        tokens = tokens,
                        fieldColors = fieldColors,
                        context = context,
                        haptic = haptic
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .height(24.dp)
                )
            }
        }

        // Overlays hosted cleanly outside LazyColumn so IME / scrolling never interrupts dialogs or sheets
        PromptPresetOverlays(
            dialogState = presetDialogState,
            mode = activePresetMode,
            presets = promptPresets,
            activePreset = activePreset,
            isModified = isCurrentPresetModified,
            suggestedPresetName = suggestedPresetName,
            matchingConfigPreset = matchingConfigPreset,
            onSelectPreset = { preset ->
                viewModel.selectPromptPreset(preset, applyToMainBuilder = true)
                when (preset.mode) {
                    PromptPresetMode.QUESTION_SET -> {
                        clearedQuestionUndo = null
                        showQuestionAdvanced = false
                    }
                    PromptPresetMode.KNOWLEDGE_SET -> {
                        clearedKnowledgeUndo = null
                        showKnowledgeAdvanced = false
                    }
                    PromptPresetMode.FLASHCARD_SET -> {
                        clearedFlashcardUndo = null
                        showFlashcardAdvanced = false
                    }
                    PromptPresetMode.VOCABULARY -> {
                        clearedVocabUndo = null
                        showVocabAdvanced = false
                    }
                }
                copied = false
                Toast.makeText(context, "Loaded preset \"${preset.name}\"", Toast.LENGTH_SHORT).show()
            },
            onSaveNewPreset = { presetName ->
                val saved = viewModel.saveNewPromptPreset(
                    mode = activePresetMode,
                    rawName = presetName,
                    questionConfig = if (activePresetMode == PromptPresetMode.QUESTION_SET) qConfig else null,
                    knowledgeConfig = if (activePresetMode == PromptPresetMode.KNOWLEDGE_SET) kConfig else null,
                    flashcardConfig = if (activePresetMode == PromptPresetMode.FLASHCARD_SET) fConfig else null,
                    vocabularyConfig = if (activePresetMode == PromptPresetMode.VOCABULARY) vConfig else null
                )
                Toast.makeText(context, "Saved preset \"${saved.name}\"", Toast.LENGTH_SHORT).show()
            },
            onUpdateExistingPreset = { presetId, newName ->
                viewModel.updatePromptPreset(
                    presetId = presetId,
                    newName = newName,
                    questionConfig = if (activePresetMode == PromptPresetMode.QUESTION_SET) qConfig else null,
                    knowledgeConfig = if (activePresetMode == PromptPresetMode.KNOWLEDGE_SET) kConfig else null,
                    flashcardConfig = if (activePresetMode == PromptPresetMode.FLASHCARD_SET) fConfig else null,
                    vocabularyConfig = if (activePresetMode == PromptPresetMode.VOCABULARY) vConfig else null
                )
                Toast.makeText(context, "Preset updated", Toast.LENGTH_SHORT).show()
            },
            onRenamePreset = { presetId, newName ->
                viewModel.renamePromptPreset(presetId, newName)
                Toast.makeText(context, "Renamed to \"$newName\"", Toast.LENGTH_SHORT).show()
            },
            onDuplicatePreset = { presetId ->
                val copy = viewModel.duplicatePromptPreset(presetId)
                if (copy != null) {
                    Toast.makeText(context, "Duplicated as \"${copy.name}\"", Toast.LENGTH_SHORT).show()
                }
            },
            onTogglePinPreset = { presetId ->
                viewModel.togglePinPromptPreset(presetId)
            },
            onDeletePreset = { presetId ->
                viewModel.deletePromptPreset(presetId)
                Toast.makeText(context, "Preset deleted", Toast.LENGTH_SHORT).show()
            },
            onQuickCopyPreset = { preset ->
                viewModel.selectPromptPreset(preset, applyToMainBuilder = true)
                when (preset.mode) {
                    PromptPresetMode.QUESTION_SET -> {
                        clearedQuestionUndo = null
                        showQuestionAdvanced = false
                    }
                    PromptPresetMode.KNOWLEDGE_SET -> {
                        clearedKnowledgeUndo = null
                        showKnowledgeAdvanced = false
                    }
                    PromptPresetMode.FLASHCARD_SET -> {
                        clearedFlashcardUndo = null
                        showFlashcardAdvanced = false
                    }
                    PromptPresetMode.VOCABULARY -> {
                        clearedVocabUndo = null
                        showVocabAdvanced = false
                    }
                }
                val promptToCopy = when (preset.mode) {
                    PromptPresetMode.QUESTION_SET -> generatedPrompt
                    PromptPresetMode.KNOWLEDGE_SET -> knowledgeState.buildPrompt()
                    PromptPresetMode.FLASHCARD_SET -> flashcardState.buildPrompt()
                    PromptPresetMode.VOCABULARY -> vocabState.buildPrompt(
                        viewModel.existingVocabularyAndQueuedWords(
                            language = vocabState.language,
                            levelCode = vocabState.levelCode,
                            customLevelLabel = vocabState.customLevelLabel
                        )
                    )
                }
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(preset.name, promptToCopy))
                copied = true
                Toast.makeText(context, "Copied prompt from \"${preset.name}\"", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
