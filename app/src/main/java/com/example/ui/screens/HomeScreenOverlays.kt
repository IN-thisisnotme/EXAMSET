package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
// [DEPRECATED 2026-12-13] Reason: Replaced centered AlertDialogs in HomeScreenOverlays with IosActionSheetDialog and IosBottomSheetDialog. Restore if: stock Material AlertDialog is re-enabled.
// import androidx.compose.material.icons.filled.Warning
// import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppFontScaleMode
import com.example.data.AttemptEntity
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.model.BrainLabActivity
import com.example.model.DueSuggestionCategory
import com.example.model.ExamConfig
import com.example.model.ExamCountdownTarget
import com.example.model.FlashcardSrsState
import com.example.model.FolderItem
import com.example.model.PaperMetadata
import com.example.model.PromptPreset
import com.example.model.PromptPresetMode
import com.example.model.QuestionPaper
import com.example.model.StudyDueSuggestion
import com.example.model.StudyTodoItem
import com.example.model.TodoLinkType
import com.example.model.VocabularyDeck
import com.example.ui.KnowledgeEditorDraft
import com.example.ui.MainViewModel
import com.example.ui.components.EditMetadataDialog
import com.example.ui.components.ExamCountdownsDialog
import com.example.ui.components.HeadwordInboxDialog
import com.example.ui.components.InputBottomSheet
import com.example.ui.components.IosActionSheetDialog
import com.example.ui.components.IosActionSheetOption
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.OmrScannerDialog
import com.example.ui.components.PrintConfigDialog
import com.example.ui.components.PsychometricAnalysisDialog
import com.example.ui.components.SavedPapersDialog
import com.example.ui.components.StudentHistoricalAnalysisDialog
import com.example.ui.components.SubjectFolderDialog
import com.example.ui.components.ThemePaletteDialog
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.CountdownAlertStage
import com.example.util.InAppCountdownAlert

@Composable
internal fun HomeScreenOverlaysHost(
    viewModel: MainViewModel,
    currentPaper: QuestionPaper?,
    savedPapers: List<PaperEntity>,
    allAttempts: List<AttemptEntity>,
    folders: List<FolderItem>,
    lastActiveFolderId: String,
    fontScaleMode: AppFontScaleMode,
    studyNotes: List<StudyNoteEntity>,
    promptPresets: List<PromptPreset>,
    flashcardSrsByNote: Map<Long, Map<Int, FlashcardSrsState>>,
    knowledgeEditorDraft: KnowledgeEditorDraft?,
    activeKnowledgeReaderNoteId: Long?,
    isEditMetadataOverlayOpen: Boolean,
    editMetadataEnterQuestionEditAction: (() -> Unit)?,
    isAddQuestionOverlayOpen: Boolean,
    examConfig: ExamConfig,
    isExamStarted: Boolean,
    isExamSubmitted: Boolean,
    examCountdowns: List<ExamCountdownTarget>,
    countdownNowMillis: Long,
    defaultCountdownAlertMinutes: Int,
    activeInAppCountdownAlert: InAppCountdownAlert?,
    studyTodos: List<StudyTodoItem>,
    studyDueSuggestions: List<StudyDueSuggestion>,
    dismissedFormatTips: Set<String>,
    vocabDecks: List<VocabularyDeck>,
    showRootKnowledgeLibrary: Boolean,
    selectedKnowledgeCourse: String?,
    selectedKnowledgeSubject: String?,
    knowledgeCoursesMap: Map<String, List<String>>,
    selectedSubjectFolder: String?,
    onDismissSubjectFolder: () -> Unit,
    showHistoricalAnalyticsDialog: Boolean,
    onOpenHistoricalAnalyticsDialog: () -> Unit,
    onDismissHistoricalAnalyticsDialog: () -> Unit,
    showConfirmExitDialog: Boolean,
    onDismissConfirmExitDialog: () -> Unit,
    showInputSheet: Boolean,
    inputSheetInitialText: String,
    creationTargetFolderId: String?,
    onDismissInputSheet: () -> Unit,
    onLaunchFilePicker: (targetFolderId: String?) -> Unit,
    showPrintDialog: Boolean,
    onDismissPrintDialog: () -> Unit,
    showOmrScannerDialog: Boolean,
    onDismissOmrScannerDialog: () -> Unit,
    showPsychometricDialog: Boolean,
    onDismissPsychometricDialog: () -> Unit,
    showSavedDialog: Boolean,
    onDismissSavedDialog: () -> Unit,
    showThemePaletteDialog: Boolean,
    themePaletteInitialTab: Int,
    onOpenTypographyStudio: () -> Unit,
    onOpenThemePaletteStudio: () -> Unit,
    onDismissThemePaletteDialog: () -> Unit,
    showCountdownsDialog: Boolean,
    onOpenCountdownsDialog: () -> Unit,
    onDismissCountdownsDialog: () -> Unit,
    onOpenInputSheetForGuide: () -> Unit,
    rootKnowledgeSearchQuery: String,
    onRootKnowledgeSearchQueryChange: (String) -> Unit,
    isDrawerOpen: Boolean
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    selectedSubjectFolder?.let { subjectName ->
        SubjectFolderDialog(
            subjectName = subjectName,
            papers = savedPapers,
            allAttempts = allAttempts,
            onSelectPaper = { paper ->
                viewModel.loadSavedPaper(paper)
                viewModel.selectTab(1)
                onDismissSubjectFolder()
            },
            onStartTest = { paper ->
                val paperAttempts = allAttempts.filter { it.paperId == paper.id }
                val isCompleted = paperAttempts.any { it.isSubmitted }
                val isInProgress = !isCompleted && paperAttempts.any { !it.isSubmitted }
                when {
                    isCompleted -> viewModel.reviewCompletedPaperAttempt(paper)
                    isInProgress -> viewModel.loadSavedPaper(paper) { viewModel.resumeExam() }
                    else -> viewModel.loadSavedPaper(paper) { viewModel.startExam() }
                }
                viewModel.selectTab(2)
                onDismissSubjectFolder()
            },
            onDeletePaper = { paper -> viewModel.deleteSavedPaper(paper) },
            onDismiss = onDismissSubjectFolder
        )
    }

    if (showHistoricalAnalyticsDialog) {
        StudentHistoricalAnalysisDialog(
            todayTestSeconds = 0L,
            todayAnalytics = viewModel.todayStudyAnalytics.collectAsStateWithLifecycle().value,
            historicalRecords = viewModel.allDailyAnalytics.collectAsStateWithLifecycle().value,
            dailyGoalMinutes = viewModel.dailyGoalMinutes.collectAsStateWithLifecycle().value,
            isTestCurrentlyRunning = isExamStarted && !isExamSubmitted,
            onSetDailyGoalMinutes = { viewModel.setDailyGoalMinutes(it) },
            onDismiss = onDismissHistoricalAnalyticsDialog,
            todayTestSecondsFlow = viewModel.todayTestSeconds,
            pacingSummary = viewModel.resolveCurrentPaperPacingSummary()
        )
    }

    if (showConfirmExitDialog) {
        // [DEPRECATED 2026-12-13] Reason: Chunk 4B-2e Part 5 replaced centered AlertDialog with native iOS bottom Action Sheet. Restore if: stock Material AlertDialog is preferred.
        // AlertDialog(onDismissRequest = onDismissConfirmExitDialog, title = { Text("Exit Question Set?") }, ...)
        IosActionSheetDialog(
            title = "Exit Question Set?",
            message = "Your progress, selected answers, and elapsed time are automatically saved in your local database. Do you want to return to the Subject Overview dashboard?",
            actions = listOf(
                IosActionSheetOption(
                    label = "Exit to Overview",
                    isDestructive = false,
                    onClick = {
                        onDismissConfirmExitDialog()
                        viewModel.closeCurrentPaper()
                    }
                )
            ),
            cancelLabel = "Keep Working",
            onDismiss = onDismissConfirmExitDialog
        )
    }

    val sheetInMs = tokens.motionDurationMs(220)
    val sheetOutMs = tokens.motionDurationMs(180)
    AnimatedVisibility(
        visible = showInputSheet,
        enter = slideInVertically(animationSpec = tween(sheetInMs), initialOffsetY = { it / 8 }) + fadeIn(animationSpec = tween(sheetInMs)),
        exit = slideOutVertically(animationSpec = tween(sheetOutMs), targetOffsetY = { it / 8 }) + fadeOut(animationSpec = tween(sheetOutMs))
    ) {
        val activeTargetFolderId = creationTargetFolderId?.takeIf { id ->
            id != "all" && folders.any { it.id == id }
        }
        InputBottomSheet(
            initialText = inputSheetInitialText,
            initialSubject = activeTargetFolderId?.let { viewModel.getFullFolderPath(it) } ?: "",
            initialFolderId = activeTargetFolderId,
            savedPapers = savedPapers,
            folders = folders,
            onDismiss = onDismissInputSheet,
            onGenerate = { text, title, subject, topic, setNumber, targetFolderId, duration, posMarks, negMarks, unkMarks, manualCategory ->
                onDismissInputSheet()
                viewModel.parseAndSetPaper(
                    text = text,
                    customTitle = title,
                    customSubject = subject,
                    customTopic = topic,
                    customSetNumber = setNumber,
                    customFolderId = targetFolderId,
                    customDurationMinutes = duration,
                    customPositiveMarks = posMarks,
                    customNegativeMarks = negMarks,
                    customUnattendedMarks = unkMarks,
                    customManualCategory = manualCategory
                )
            },
            onPickFile = {
                onLaunchFilePicker(activeTargetFolderId)
                onDismissInputSheet()
            },
            onLoadSample = { sampleIdx ->
                onDismissInputSheet()
                viewModel.loadSample(sampleIdx)
            },
            onOpenPromptBuilder = {
                onDismissInputSheet()
                viewModel.selectTab(5)
            },
            promptPresets = promptPresets,
            activeQuestionPresetId = viewModel.activeQuestionPresetId,
            onSelectQuestionPreset = { preset -> viewModel.selectPromptPreset(preset, applyToMainBuilder = true) },
            onSaveNewQuestionPreset = { name, cfg ->
                viewModel.saveNewPromptPreset(
                    mode = PromptPresetMode.QUESTION_SET,
                    rawName = name,
                    questionConfig = cfg
                )
            },
            onUpdateQuestionPreset = { id, newName, cfg ->
                viewModel.updatePromptPreset(presetId = id, newName = newName, questionConfig = cfg)
            },
            onRenamePromptPreset = { id, newName -> viewModel.renamePromptPreset(id, newName) },
            onDuplicatePromptPreset = { id -> viewModel.duplicatePromptPreset(id) },
            onTogglePinPromptPreset = { id -> viewModel.togglePinPromptPreset(id) },
            onDeletePromptPreset = { id -> viewModel.deletePromptPreset(id) },
            onClearQuestionPreset = { viewModel.setActivePromptPresetId(PromptPresetMode.QUESTION_SET, null) },
            showFormatTip = "input_mcq_formats" !in dismissedFormatTips,
            onDismissFormatTip = { viewModel.dismissFormatTip("input_mcq_formats") },
            onOpenAppGuide = {
                onDismissInputSheet()
                viewModel.openAppGuide()
            }
        )
    }

    currentPaper?.takeIf { showPrintDialog }?.let { activePrintPaper ->
        PrintConfigDialog(
            paper = activePrintPaper,
            initialConfig = examConfig,
            onDismiss = onDismissPrintDialog,
            onPrintTriggered = { newConfig -> viewModel.updateExamConfig(newConfig) }
        )
    }

    if (showOmrScannerDialog) {
        val lastOpenedForScanner by viewModel.lastOpenedPaper.collectAsStateWithLifecycle()
        val fallbackScannerPaper = remember {
            QuestionPaper(
                metadata = PaperMetadata(
                    title = "Evaluation Assessment Sheet",
                    subject = "Standard Evaluation",
                    setNumber = "Set A"
                ),
                questions = emptyList()
            )
        }
        val scannerPaper by produceState(
            initialValue = currentPaper ?: fallbackScannerPaper,
            key1 = currentPaper,
            key2 = savedPapers.firstOrNull()?.id,
            key3 = lastOpenedForScanner?.id
        ) {
            val activeCurrent = currentPaper
            if (activeCurrent != null) {
                value = activeCurrent
            } else {
                val candidate = lastOpenedForScanner ?: savedPapers.firstOrNull()
                value = if (candidate != null) {
                    viewModel.getParsedQuestionPaper(candidate)
                } else {
                    fallbackScannerPaper
                }
            }
        }

        OmrScannerDialog(
            paper = scannerPaper,
            allPapers = savedPapers,
            allAttempts = allAttempts,
            onSwitchPaper = { matchedEntity -> viewModel.loadSavedPaper(matchedEntity) },
            onDismiss = onDismissOmrScannerDialog,
            onSubmitResult = { scoringResult ->
                viewModel.submitScannedOmrResult(
                    result = scoringResult,
                    candidateRollNumber = scoringResult.headerResult?.rollNumber,
                    candidateBookletNumber = scoringResult.headerResult?.bookletNumber,
                    candidateBookletCode = scoringResult.headerResult?.bookletCode
                )
                viewModel.selectTab(2)
            }
        )
    }

    if (showPsychometricDialog) {
        PsychometricAnalysisDialog(
            paper = currentPaper,
            viewModel = viewModel,
            onDismiss = onDismissPsychometricDialog
        )
    }

    if (showSavedDialog) {
        SavedPapersDialog(
            papers = savedPapers,
            viewModel = viewModel,
            onSelectPaper = { viewModel.loadSavedPaper(it) },
            onDeletePaper = { viewModel.deleteSavedPaper(it) },
            onEditPaper = { paperEntity ->
                viewModel.loadSavedPaper(paperEntity)
                viewModel.openEditMetadataOverlay()
            },
            onDismiss = onDismissSavedDialog
        )
    }

    // [DEPRECATED 2026-12-03] Reason: FontSizeSelectorDialog consolidated into ThemePaletteDialog(initialTab = 1). Restore if: separate font scale popup is requested.
    if (showThemePaletteDialog) {
        ThemePaletteDialog(
            viewModel = viewModel,
            initialTab = themePaletteInitialTab,
            onDismiss = onDismissThemePaletteDialog
        )
    }

    if (showRootKnowledgeLibrary) {
        HomeRootKnowledgeLibraryOverlay(
            viewModel = viewModel,
            studyNotes = studyNotes,
            savedPapers = savedPapers,
            folders = folders,
            knowledgeCoursesMap = knowledgeCoursesMap,
            selectedKnowledgeCourse = selectedKnowledgeCourse,
            selectedKnowledgeSubject = selectedKnowledgeSubject,
            lastActiveFolderId = lastActiveFolderId,
            flashcardSrsByNote = flashcardSrsByNote,
            rootKnowledgeSearchQuery = rootKnowledgeSearchQuery,
            onRootKnowledgeSearchQueryChange = onRootKnowledgeSearchQueryChange,
            isChildOverlayBlocking = activeKnowledgeReaderNoteId != null ||
                knowledgeEditorDraft != null ||
                viewModel.showAppGuide ||
                viewModel.showVocabularyHub ||
                isDrawerOpen
        )
    }

    activeKnowledgeReaderNoteId?.let { noteId ->
        val liveNote = studyNotes.find { it.id == noteId }
        if (liveNote != null) {
            val linkedPaper = liveNote.linkedPaperId?.let { pid -> savedPapers.find { it.id == pid } }
            val readerPreferredEnglishVariant by viewModel.preferredEnglishVariant.collectAsStateWithLifecycle()
            KnowledgeStudioReaderScreen(
                note = liveNote,
                linkedPaperTitle = linkedPaper?.title,
                srsMap = flashcardSrsByNote[liveNote.id].orEmpty(),
                preferredEnglishVariant = readerPreferredEnglishVariant,
                onToggleBookmark = { note, idx -> viewModel.toggleStudyNoteLineBookmark(note, idx) },
                onToggleMastered = { note, idx -> viewModel.toggleStudyNoteBlockMastered(note, idx) },
                onRateFlashcard = { note, idx, rating -> viewModel.reviewFlashcard(note, idx, rating) },
                onResetFlashcardSrs = { note -> viewModel.resetFlashcardSrsProgress(note) },
                onRecordStudySeconds = { secs -> viewModel.recordStudySeconds(secs) },
                onEdit = {
                    viewModel.openKnowledgeEditor(
                        note = liveNote,
                        defaultFolderId = liveNote.folderId,
                        defaultCourse = liveNote.course,
                        defaultSubject = liveNote.subject,
                        defaultLinkedPaperId = liveNote.linkedPaperId
                    )
                },
                onAppendToNote = { rawAppendText, skipDuplicates, onDone ->
                    viewModel.appendToStudyNote(
                        noteId = liveNote.id,
                        rawAppendText = rawAppendText,
                        skipDuplicates = skipDuplicates,
                        onCompleted = onDone
                    )
                },
                onOpenLinkedPaper = { pid ->
                    savedPapers.find { it.id == pid }?.let { target ->
                        viewModel.closeKnowledgeReader()
                        viewModel.loadSavedPaper(target)
                        viewModel.selectTab(1)
                    }
                },
                onGenerateMcqDraft = { note -> viewModel.openMcqDraftFromKnowledgeSet(note) },
                onOpenFontSize = onOpenTypographyStudio,
                onOpenThemePalette = onOpenThemePaletteStudio,
                onDismiss = { viewModel.closeKnowledgeReader() },
                scrollMemory = viewModel.routeScrollMemory
            )
        }
    }

    if (viewModel.showVocabularyHub) {
        HomeVocabularyHubOverlay(viewModel = viewModel)
    }

    knowledgeEditorDraft?.let { draft ->
        val existingCoursesList = remember(knowledgeCoursesMap, studyNotes) {
            (knowledgeCoursesMap.keys + studyNotes.map { it.course })
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
        }
        KnowledgeStudioEditorScreen(
            draft = draft,
            folders = folders,
            savedPapers = savedPapers,
            onSave = { id, title, subject, sourceAi, rawContent, folderId, collectionType, customLabel, linkedPaperId, formatRule ->
                viewModel.saveStudyNote(
                    id = id,
                    title = title,
                    subject = subject,
                    sourceAi = sourceAi,
                    rawContent = rawContent,
                    folderId = folderId,
                    collectionType = collectionType,
                    customLabel = customLabel,
                    linkedPaperId = linkedPaperId,
                    formatRule = formatRule,
                    course = draft.defaultCourse
                )
            },
            onDismiss = { viewModel.closeKnowledgeEditor() },
            existingCourses = existingCoursesList,
            onSaveWithCourse = { id, title, course, subject, sourceAi, rawContent, folderId, collectionType, customLabel, linkedPaperId, formatRule ->
                viewModel.saveStudyNote(
                    id = id,
                    title = title,
                    subject = subject,
                    sourceAi = sourceAi,
                    rawContent = rawContent,
                    folderId = folderId,
                    collectionType = collectionType,
                    customLabel = customLabel,
                    linkedPaperId = linkedPaperId,
                    formatRule = formatRule,
                    course = course
                )
            },
            promptPresets = promptPresets,
            activeKnowledgePresetId = viewModel.activeKnowledgePresetId,
            onSelectKnowledgePreset = { preset -> viewModel.selectPromptPreset(preset, applyToMainBuilder = true) },
            onSaveNewKnowledgePreset = { name, cfg ->
                viewModel.saveNewPromptPreset(
                    mode = PromptPresetMode.KNOWLEDGE_SET,
                    rawName = name,
                    knowledgeConfig = cfg
                )
            },
            onUpdateKnowledgePreset = { id, newName, cfg ->
                viewModel.updatePromptPreset(presetId = id, newName = newName, knowledgeConfig = cfg)
            },
            onRenamePromptPreset = { id, newName -> viewModel.renamePromptPreset(id, newName) },
            onDuplicatePromptPreset = { id -> viewModel.duplicatePromptPreset(id) },
            onTogglePinPromptPreset = { id -> viewModel.togglePinPromptPreset(id) },
            onDeletePromptPreset = { id -> viewModel.deletePromptPreset(id) },
            onClearKnowledgePreset = { viewModel.setActivePromptPresetId(PromptPresetMode.KNOWLEDGE_SET, null) }
        )
    }

    AnimatedVisibility(
        visible = isEditMetadataOverlayOpen && currentPaper != null,
        enter = slideInVertically(animationSpec = tween(240), initialOffsetY = { it / 8 }) + fadeIn(animationSpec = tween(200)),
        exit = slideOutVertically(animationSpec = tween(200), targetOffsetY = { it / 8 }) + fadeOut(animationSpec = tween(160))
    ) {
        currentPaper?.let { activePaperForEdit ->
            EditMetadataDialog(
                initialMetadata = activePaperForEdit.metadata,
                folders = folders,
                initialConfig = examConfig,
                onSave = { title, subject, topic, setNumber, rollNumber, bookletNumber, manualCategory ->
                    viewModel.updatePaperMetadata(
                        title = title,
                        subject = subject,
                        topic = topic,
                        setNumber = setNumber,
                        rollNumber = rollNumber,
                        bookletNumber = bookletNumber,
                        manualCategory = manualCategory
                    )
                },
                onSaveConfig = { newConfig -> viewModel.updateExamConfig(newConfig) },
                onDismiss = { viewModel.closeEditMetadataOverlay() },
                onEnterQuestionEditMode = editMetadataEnterQuestionEditAction
            )
        }
    }

    AnimatedVisibility(
        visible = isAddQuestionOverlayOpen && currentPaper != null,
        enter = slideInVertically(animationSpec = tween(240), initialOffsetY = { it / 8 }) + fadeIn(animationSpec = tween(200)),
        exit = slideOutVertically(animationSpec = tween(200), targetOffsetY = { it / 8 }) + fadeOut(animationSpec = tween(160))
    ) {
        AddQuestionDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.closeAddQuestionOverlay() }
        )
    }

    if (showCountdownsDialog) {
        ExamCountdownsDialog(
            countdowns = examCountdowns,
            nowMillis = countdownNowMillis,
            defaultAlertLeadMinutes = defaultCountdownAlertMinutes,
            onSaveDefaultAlertLeadMinutes = { mins -> viewModel.setDefaultCountdownAlertMinutes(mins) },
            onTestAlert = { title, message, leadMins, vibrate, sound ->
                viewModel.testCountdownAlert(title, message, leadMins, vibrate, sound)
            },
            onSaveCountdown = { id, title, dateStr, timeStr, tzMode, subject, colorHex, isPinned, alertEnabled, alertLeadMinutes, alertMessage, vibrateOnAlert, alertSoundEnabled, alertAtZero ->
                viewModel.addOrUpdateExamCountdown(
                    id = id,
                    title = title,
                    targetDateStr = dateStr,
                    subject = subject,
                    colorHex = colorHex,
                    isPinned = isPinned,
                    targetTimeStr = timeStr,
                    timezoneMode = tzMode,
                    alertEnabled = alertEnabled,
                    alertLeadMinutes = alertLeadMinutes,
                    alertMessage = alertMessage,
                    vibrateOnAlert = vibrateOnAlert,
                    alertSoundEnabled = alertSoundEnabled,
                    alertAtZero = alertAtZero
                )
            },
            onTogglePin = { viewModel.togglePinExamCountdown(it) },
            onDelete = { viewModel.deleteExamCountdown(it) },
            onDismiss = onDismissCountdownsDialog
        )
    }

    activeInAppCountdownAlert?.let { alert ->
        val leadLabel = ExamCountdownTarget.formatLeadDuration(alert.leadMinutes)
        val stageTitle = when (alert.stage) {
            CountdownAlertStage.EARLY -> "Countdown Alert — in $leadLabel"
            CountdownAlertStage.ZERO -> "Countdown Reached — Starting Now!"
            CountdownAlertStage.SNOOZE -> "Snoozed Countdown Reminder"
        }
        // [DEPRECATED 2026-12-13] Reason: Chunk 4B-2e Part 5 converted centered Countdown AlertDialog to native iOS bottom sheet while preserving dismiss/snooze testTags. Restore if: centered AlertDialog is requested.
        IosBottomSheetDialog(
            onDismissRequest = { viewModel.dismissInAppCountdownAlert() },
            sheetTestTag = "in_app_countdown_alert_sheet",
            maxHeightFraction = 0.72f
        ) {
            IosSheetHeader(
                title = alert.title,
                onClose = { viewModel.dismissInAppCountdownAlert() }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosInsetGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.tealLight)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = colors.teal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = stageTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tealDark,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (alert.customMessage.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.tealLight.copy(alpha = 0.65f),
                                border = BorderStroke(0.6.dp, colors.teal.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = alert.customMessage,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.inkBold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        IosHairlineDivider()
                        Text(
                            text = "Scheduled: ${alert.scheduleText}",
                            fontSize = 12.5.sp,
                            color = colors.inkMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.snoozeInAppCountdownAlert(alert, 10) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("snooze_in_app_countdown_alert")
                    ) {
                        Text("Snooze 10m", fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                    }
                    Button(
                        onClick = { viewModel.dismissInAppCountdownAlert() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.teal,
                            contentColor = contrastOn(colors.teal)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dismiss_in_app_countdown_alert")
                    ) {
                        Text("Dismiss", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (viewModel.showHeadwordInboxOverlay) {
        HeadwordInboxDialog(
            viewModel = viewModel,
            initialLanguageFilter = viewModel.headwordInboxInitialLanguage,
            onDismiss = { viewModel.closeHeadwordInboxOverlay() }
        )
    }

    if (viewModel.showStudyPlanner) {
        val vocabLanguages = remember(vocabDecks) {
            vocabDecks.map { it.language.trim() }.filter { it.isNotBlank() }.distinct()
        }
        StudyPlannerScreen(
            pomodoroStateFlow = viewModel.pomodoroState,
            dueSuggestions = studyDueSuggestions,
            todos = studyTodos,
            savedPapers = savedPapers,
            studyNotes = studyNotes,
            vocabLanguages = vocabLanguages,
            onStartFocus = { todoId, todoTitle, enableDnd ->
                viewModel.focusPomodoroController.startFocus(
                    todoId = todoId,
                    todoTitle = todoTitle,
                    enableDnd = enableDnd
                )
            },
            onPauseFocus = { viewModel.focusPomodoroController.pause() },
            onResumeFocus = { viewModel.focusPomodoroController.resume() },
            onSkipToBreak = { viewModel.focusPomodoroController.skipToBreak() },
            onSkipBreak = { viewModel.focusPomodoroController.skipBreak() },
            onStopFocus = { viewModel.focusPomodoroController.stopAndReset() },
            onSelectPreset = { preset -> viewModel.focusPomodoroController.setPreset(preset) },
            onSetCustomDurations = { focusMins, breakMins ->
                viewModel.focusPomodoroController.setCustomDurations(focusMins, breakMins)
            },
            onToggleDndPreference = { enabled ->
                viewModel.focusPomodoroController.toggleSessionDndPreference(enabled)
            },
            onSetPreferredDndMode = { mode ->
                viewModel.focusPomodoroController.setPreferredDndMode(mode)
            },
            onOpenDndSettings = { viewModel.focusPomodoroController.openDndSettings() },
            onDisableDndImmediately = { viewModel.focusPomodoroController.disableDndImmediately() },
            onAddTodo = { title, priority, dueDate, targetPomos, linkType, paperId, noteId, lang, label ->
                viewModel.addStudyTodo(
                    title = title,
                    priority = priority,
                    dueDateStr = dueDate,
                    targetPomodoros = targetPomos,
                    linkedType = linkType,
                    linkedPaperId = paperId,
                    linkedNoteId = noteId,
                    linkedDeckLanguage = lang,
                    linkedLabel = label
                )
            },
            onToggleTodoCompleted = { id -> viewModel.toggleTodoCompleted(id) },
            onDeleteTodo = { id -> viewModel.deleteTodoItem(id) },
            onFocusTodo = { item -> viewModel.startFocusForTodo(item) },
            onOpenDueSuggestion = { suggestion ->
                when (suggestion.category) {
                    DueSuggestionCategory.FLASHCARDS -> {
                        suggestion.noteId?.let { nid ->
                            viewModel.closeStudyPlanner()
                            viewModel.openKnowledgeReader(nid)
                        }
                    }
                    DueSuggestionCategory.VOCABULARY -> {
                        viewModel.closeStudyPlanner()
                        viewModel.openVocabularyHub(suggestion.language)
                    }
                    DueSuggestionCategory.HEADWORD_INBOX -> {
                        viewModel.openHeadwordInboxOverlay(suggestion.language)
                    }
                    DueSuggestionCategory.PAUSED_TEST -> {
                        val target = suggestion.paperId?.let { pid -> savedPapers.find { it.id == pid } }
                        if (target != null) {
                            viewModel.closeStudyPlanner()
                            viewModel.loadSavedPaper(target) { viewModel.selectTab(2) }
                        }
                    }
                }
            },
            onOpenLinkedTodoResource = { item ->
                when (item.linkedType) {
                    TodoLinkType.PAPER -> {
                        val target = item.linkedPaperId?.let { pid -> savedPapers.find { it.id == pid } }
                        if (target != null) {
                            viewModel.closeStudyPlanner()
                            viewModel.loadSavedPaper(target) { viewModel.selectTab(2) }
                        }
                    }
                    TodoLinkType.NOTE -> {
                        val target = item.linkedNoteId?.let { nid -> studyNotes.find { it.id == nid } }
                        if (target != null) {
                            viewModel.closeStudyPlanner()
                            viewModel.openKnowledgeReader(target.id)
                        }
                    }
                    TodoLinkType.VOCAB_DECK -> {
                        viewModel.closeStudyPlanner()
                        viewModel.openVocabularyHub(item.linkedDeckLanguage.takeIf { it.isNotBlank() })
                    }
                    TodoLinkType.NONE -> Unit
                }
            },
            onDismiss = { viewModel.closeStudyPlanner() },
            onOpenBrainCalmBreak = {
                viewModel.closeStudyPlanner()
                viewModel.openBrainLab(BrainLabActivity.GUIDED_BREATHING)
            },
            hasEnabledCountdownAlerts = examCountdowns.any { it.alertEnabled },
            onOpenCountdowns = {
                viewModel.closeStudyPlanner()
                onOpenCountdownsDialog()
            },
            scrollMemory = viewModel.routeScrollMemory
        )
    }

    if (viewModel.showAppGuide) {
        AppGuideScreen(
            onDismiss = { viewModel.closeAppGuide() },
            onNavigateDestination = { dest ->
                viewModel.closeAppGuide()
                when (dest) {
                    GuideDestination.EXAMS_LIBRARY -> viewModel.selectTab(0)
                    GuideDestination.INPUT_MCQ_SHEET -> {
                        viewModel.selectTab(0)
                        onOpenInputSheetForGuide()
                    }
                    GuideDestination.STUDENT_TEST -> viewModel.selectTab(2)
                    GuideDestination.PRINT_OMR -> viewModel.selectTab(3)
                    GuideDestination.AI_PROMPT_STUDIO -> viewModel.selectTab(5)
                    GuideDestination.KNOWLEDGE_STUDIO -> {
                        viewModel.selectTab(0)
                        viewModel.openRootKnowledgeLibrary()
                    }
                    GuideDestination.VOCABULARY_HUB -> viewModel.openVocabularyHub()
                    GuideDestination.HEADWORD_INBOX -> viewModel.openHeadwordInboxOverlay()
                    GuideDestination.STUDY_PLANNER -> viewModel.openStudyPlanner()
                    GuideDestination.ANALYTICS -> onOpenHistoricalAnalyticsDialog()
                    GuideDestination.BACKUP_VAULT -> viewModel.selectTab(6)
                    GuideDestination.COUNTDOWNS -> {
                        viewModel.selectTab(0)
                        onOpenCountdownsDialog()
                    }
                    GuideDestination.BRAIN_LAB -> viewModel.openBrainLab()
                    GuideDestination.PDF_STUDIO -> viewModel.selectTab(8)
                }
            },
            scrollMemory = viewModel.routeScrollMemory
        )
    }

    if (viewModel.showBrainLab) {
        BrainLabScreen(
            viewModel = viewModel,
            initialActivity = viewModel.brainLabInitialActivity,
            onDismiss = { viewModel.closeBrainLab() },
            scrollMemory = viewModel.routeScrollMemory
        )
    }

    if (viewModel.showVoicePractice) {
        VoicePracticeScreen(
            folders = folders,
            studyNotes = studyNotes,
            papers = savedPapers,
            initialFolderId = lastActiveFolderId,
            fontScaleMode = fontScaleMode,
            onSelectFontScaleMode = { mode -> viewModel.setFontScaleMode(mode) },
            onLogStudySeconds = { secs -> viewModel.recordStudySeconds(secs) },
            onParsePaper = { entity -> viewModel.parsePaperForVoicePractice(entity) },
            onOpenTypographyStudio = onOpenTypographyStudio,
            onDismiss = { viewModel.closeVoicePractice() },
            scrollMemory = viewModel.routeScrollMemory
        )
    }
}
