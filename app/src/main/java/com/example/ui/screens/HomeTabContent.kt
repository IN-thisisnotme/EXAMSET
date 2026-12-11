package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppFontScaleMode
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.model.ExamConfig
import com.example.model.ExamCountdownTarget
import com.example.model.ExamMode
import com.example.model.FolderItem
import com.example.model.QuestionPaper
import com.example.ui.MainViewModel
import com.example.ui.components.PinnedExamCountdownsStrip
import com.example.ui.screens.pdfstudio.PdfStudioScreen
import com.example.ui.screens.upsc.UpscWorkspaceScreen
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.ExamNumberGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeStatusSnackbarHost(
    snackbarHostState: SnackbarHostState
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    SnackbarHost(hostState = snackbarHostState) { snackbarData ->
        val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { target ->
                if (target == SwipeToDismissBoxValue.StartToEnd ||
                    target == SwipeToDismissBoxValue.EndToStart
                ) {
                    snackbarData.dismiss()
                    true
                } else {
                    false
                }
            }
        )
        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {},
            enableDismissFromStartToEnd = true,
            enableDismissFromEndToStart = true
        ) {
            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = if (colors.isDark) colors.surfaceElevated else colors.navyBanner,
                contentColor = if (colors.isDark) colors.inkBold else colors.navyBannerText,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (colors.isDark) colors.teal.copy(alpha = 0.45f) else colors.teal.copy(alpha = 0.35f)
                ),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .testTag("app_status_snackbar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = colors.teal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = snackbarData.visuals.message,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (colors.isDark) colors.inkBold else colors.navyBannerText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { snackbarData.dismiss() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("app_status_snackbar_dismiss")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss notification",
                            tint = (if (colors.isDark) colors.inkMuted else colors.navyBannerText.copy(alpha = 0.78f)),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeMainTabContent(
    viewModel: MainViewModel,
    selectedTab: Int,
    currentPaper: QuestionPaper?,
    studentAnswers: Map<Int, String>,
    isExamSubmitted: Boolean,
    examConfig: ExamConfig,
    isExamStarted: Boolean,
    savedPapers: List<PaperEntity>,
    folders: List<FolderItem>,
    studyNotes: List<StudyNoteEntity>,
    lastActiveFolderId: String,
    isLoadingPaper: Boolean,
    currentPaperEntityId: Long?,
    fontScaleMode: AppFontScaleMode,
    examCountdowns: List<ExamCountdownTarget>,
    countdownNowMillis: Long,
    dismissedFormatTips: Set<String>,
    isFullScreenTestActive: Boolean,
    isParentOverlayBlocking: Boolean,
    masterScrollToTopTrigger: Int,
    onCreateNewQuestionSet: (folderId: String?) -> Unit,
    onShowPrintDialog: () -> Unit,
    onShowOmrScannerDialog: () -> Unit,
    onShowPsychometricDialog: () -> Unit,
    onShowCountdownsDialog: () -> Unit,
    onOpenTypographyStudio: () -> Unit,
    onOpenAppearanceSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val examMode by viewModel.examMode.collectAsStateWithLifecycle()
    val upscProfileState by viewModel.upscProfileState.collectAsStateWithLifecycle()
    var showLibraryFoldersInUpsc by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier) {
        // Creator Tools Sub-Navigation Pills (when opened via Drawer)
        if (!isFullScreenTestActive && selectedTab in 4..6) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val creatorSubTabs = listOf(
                    Triple(4, "Exam Tools", Icons.Default.Tune),
                    Triple(5, "AI Prompt", Icons.Default.AutoAwesome),
                    Triple(6, "Share & Export", Icons.Default.Share)
                )
                creatorSubTabs.forEach { (tabIdx, label, icon) ->
                    val isSubSelected = selectedTab == tabIdx
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { viewModel.selectTab(tabIdx) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSubSelected) colors.tealLight else colors.surfaceVariant,
                        border = BorderStroke(1.dp, if (isSubSelected) colors.teal else colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSubSelected) colors.teal else colors.muted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSubSelected) colors.teal else colors.inkBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Quick Stats & Chips Row
        if (!isFullScreenTestActive && !(selectedTab == 2 && isExamSubmitted) && selectedTab != 7 && selectedTab != 8) {
            currentPaper?.let { paper ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.navyBanner
                    ) {
                        Text(
                            text = ExamNumberGenerator.formatSetDisplayLabel(paper.metadata.setNumber).uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.navyBannerText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.tealLight,
                        border = BorderStroke(0.6.dp, colors.border)
                    ) {
                        Text(
                            text = "${paper.questions.size} Questions",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (paper.quickAnswersCount > 0) colors.greenLight else colors.amberLight,
                        border = BorderStroke(0.6.dp, colors.border)
                    ) {
                        Text(
                            text = "${paper.quickAnswersCount} Answer Keys",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (paper.quickAnswersCount > 0) colors.green else colors.amber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }

                    val expCount = paper.questions.count { !it.explanation.isNullOrBlank() }
                    if (expCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.tealLight.copy(alpha = 0.5f),
                            border = BorderStroke(0.6.dp, colors.border)
                        ) {
                            Text(
                                text = "$expCount Explanations",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.tealDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Pinned Exam-Day Countdowns & Dismissible Welcome Tip on Library Tab
        if (!isFullScreenTestActive && selectedTab == 0) {
            if (examCountdowns.any { it.isPinned }) {
                PinnedExamCountdownsStrip(
                    countdowns = examCountdowns,
                    nowMillis = countdownNowMillis,
                    onManageCountdowns = onShowCountdownsDialog
                )
            }
            if (savedPapers.isEmpty() && "empty_library_welcome" !in dismissedFormatTips) {
                DismissibleFormatTipBanner(
                    tipId = "empty_library_welcome",
                    title = "Welcome to ExamSet",
                    body = "Tap '+' to paste MCQs (numbered, Aiken, JSON, or Markdown table), track exam dates above, or tap '?' anytime for the searchable App Guide.",
                    isDismissed = false,
                    onDismissTip = { viewModel.dismissFormatTip("empty_library_welcome") },
                    onOpenGuide = { viewModel.openAppGuide() },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
        }

        // Main Tab Body with smooth tab slide/fade transition
        val paper = currentPaper
        val motionMs = tokens.motionDurationMs(180)
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                if (motionMs == 0) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(animationSpec = tween(motionMs)) +
                        slideInHorizontally(animationSpec = tween(motionMs)) { width ->
                            if (targetState >= initialState) width / 14 else -width / 14
                        }) togetherWith fadeOut(animationSpec = tween((motionMs / 2).coerceAtLeast(1)))
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            label = "home_main_tab_transition"
        ) { targetTab ->
            when (targetTab) {
            0 -> {
                if (examMode == ExamMode.UPSC_CSE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            false to "UPSC CSE Studio",
                            true to "Library Folders"
                        ).forEach { (isFolders, label) ->
                            val selected = showLibraryFoldersInUpsc == isFolders
                            Surface(
                                onClick = { showLibraryFoldersInUpsc = isFolders },
                                shape = RoundedCornerShape(tokens.controlRadius),
                                color = if (selected) colors.teal else colors.surfaceVariant,
                                border = BorderStroke(1.dp, if (selected) colors.teal else colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag(if (isFolders) "tab0_switch_folders" else "tab0_switch_upsc")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) contrastOn(colors.teal) else colors.inkBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (!showLibraryFoldersInUpsc) {
                        UpscWorkspaceScreen(
                            viewModel = viewModel,
                            onCreateNewSet = { onCreateNewQuestionSet(null) },
                            onOpenAppearanceSettings = onOpenAppearanceSettings,
                            onSwitchToLibraryFolders = { showLibraryFoldersInUpsc = true }
                        )
                    } else {
                        FolderManagerTab(
                            viewModel = viewModel,
                            onNavigateToMaster = { viewModel.selectTab(1) },
                            onNavigateToStudent = { viewModel.selectTab(2) },
                            onNavigateToPrint = { viewModel.selectTab(3) },
                            onCreateNewQuestionSet = onCreateNewQuestionSet,
                            isParentOverlayBlocking = isParentOverlayBlocking,
                            scrollMemory = viewModel.routeScrollMemory
                        )
                    }
                } else {
                    FolderManagerTab(
                        viewModel = viewModel,
                        onNavigateToMaster = { viewModel.selectTab(1) },
                        onNavigateToStudent = { viewModel.selectTab(2) },
                        onNavigateToPrint = { viewModel.selectTab(3) },
                        onCreateNewQuestionSet = onCreateNewQuestionSet,
                        isParentOverlayBlocking = isParentOverlayBlocking,
                        scrollMemory = viewModel.routeScrollMemory
                    )
                }
            }
            1 -> MasterViewTab(
                viewModel = viewModel,
                scrollMemory = viewModel.routeScrollMemory,
                scrollToTopTrigger = masterScrollToTopTrigger
            )
            2 -> if (isLoadingPaper && (paper == null || (currentPaperEntityId != null && paper.id != currentPaperEntityId))) {
                PaperLoadingPlaceholder(title = "Student Test Series")
            } else if (paper != null && paper.questions.isNotEmpty()) {
                val parsedPapersForRelated by produceState(
                    initialValue = listOf(paper),
                    key1 = savedPapers,
                    key2 = isExamSubmitted
                ) {
                    value = if (isExamSubmitted && savedPapers.isNotEmpty()) {
                        withContext(Dispatchers.Default) {
                            savedPapers.map { viewModel.parsePaperForVoicePractice(it) }
                        }
                    } else {
                        listOf(paper)
                    }
                }
                StudentTestTab(
                    paper = paper,
                    answers = studentAnswers,
                    config = examConfig,
                    submittedStats = viewModel.submittedStats.collectAsStateWithLifecycle().value,
                    submittedAnswers = viewModel.submittedAnswers.collectAsStateWithLifecycle().value,
                    incorrectQuestionLog = viewModel.incorrectQuestionLog.collectAsStateWithLifecycle().value,
                    unattendedQuestionLog = viewModel.unattendedQuestionLog.collectAsStateWithLifecycle().value,
                    isExamStarted = isExamStarted,
                    isSubmitted = isExamSubmitted,
                    retryQuestionNumbers = viewModel.retryQuestionNumbers.collectAsStateWithLifecycle().value,
                    timeSpentSeconds = 0L,
                    timeRemainingSeconds = 0L,
                    timerMode = viewModel.timerMode.collectAsStateWithLifecycle().value,
                    customTimeLimitMinutes = viewModel.customTimeLimitMinutes.collectAsStateWithLifecycle().value,
                    attempts = viewModel.attempts.collectAsStateWithLifecycle().value,
                    todayTestSeconds = 0L,
                    todayAnalytics = viewModel.todayStudyAnalytics.collectAsStateWithLifecycle().value,
                    historicalRecords = viewModel.allDailyAnalytics.collectAsStateWithLifecycle().value,
                    dailyGoalMinutes = viewModel.dailyGoalMinutes.collectAsStateWithLifecycle().value,
                    onSetDailyGoalMinutes = { viewModel.setDailyGoalMinutes(it) },
                    onSetTimerMode = { viewModel.setTimerMode(it) },
                    onSetCustomTimeLimit = { viewModel.setCustomTimeLimitMinutes(it) },
                    onStartExam = { qNums, mins -> viewModel.startExam(qNums, mins) },
                    onResumeExam = { viewModel.resumeExam() },
                    onExitToOverview = { viewModel.exitToExamOverview() },
                    onSelectAnswer = { qNum, opt -> viewModel.selectAnswer(qNum, opt) },
                    onSubmitExam = { viewModel.submitExam() },
                    onResetExam = { viewModel.resetStudentExam() },
                    onLoadAttempt = { viewModel.loadOldAttempt(it) },
                    shuffleOptions = viewModel.shuffleOptions.collectAsStateWithLifecycle().value,
                    sessionSeed = viewModel.examSessionSeed.collectAsStateWithLifecycle().value,
                    onToggleShuffleOptions = { viewModel.setShuffleOptions(it) },
                    onScanOmr = onShowOmrScannerDialog,
                    onOpenPsychometrics = onShowPsychometricDialog,
                    onSaveWeakAreasToKnowledgeSet = { p, inc, unatt, ans ->
                        viewModel.createWeakAreaKnowledgeSetFromTest(p, inc, unatt, ans)
                    },
                    timeSpentSecondsFlow = viewModel.timeSpentSeconds,
                    timeRemainingSecondsFlow = viewModel.timeRemainingSeconds,
                    todayTestSecondsFlow = viewModel.todayTestSeconds,
                    questionTimesFlow = viewModel.currentQuestionTimes,
                    onActiveQuestionChanged = { viewModel.onActiveExamQuestionChanged(it) },
                    cbtFontScaleStep = viewModel.cbtFontScaleStep.collectAsStateWithLifecycle().value,
                    onSetCbtFontScaleStep = { viewModel.setCbtFontScaleStep(it) },
                    scrollMemory = viewModel.routeScrollMemory,
                    upscProfileState = upscProfileState,
                    allParsedPapers = parsedPapersForRelated,
                    submittedSecondThoughts = viewModel.submittedSecondThoughts.collectAsStateWithLifecycle().value,
                    onToggleUpscBookmark = { viewModel.toggleUpscQuestionBookmark(it) },
                    onToggleUpscMistakeResolved = { viewModel.toggleUpscMistakeResolved(it) }
                )
            } else {
                val lastPaperForPlaceholder = viewModel.lastOpenedPaper.collectAsStateWithLifecycle().value
                NoPaperPlaceholder(
                    title = "Student Test Series",
                    onBrowseFolders = { viewModel.selectTab(0) },
                    onGoToCreator = { viewModel.selectTab(4) },
                    lastOpenedPaper = lastPaperForPlaceholder,
                    onOpenLastPaper = { viewModel.loadSavedPaper(it) }
                )
            }
            3 -> if (isLoadingPaper && (paper == null || (currentPaperEntityId != null && paper.id != currentPaperEntityId))) {
                PaperLoadingPlaceholder(title = "Print & OMR Generator")
            } else if (paper != null && paper.questions.isNotEmpty()) {
                PrintablePaperTab(
                    paper = paper,
                    config = examConfig,
                    onOpenConfig = onShowPrintDialog,
                    scrollMemory = viewModel.routeScrollMemory
                )
            } else {
                val lastPaperForPlaceholder = viewModel.lastOpenedPaper.collectAsStateWithLifecycle().value
                NoPaperPlaceholder(
                    title = "Print & OMR Generator",
                    onBrowseFolders = { viewModel.selectTab(0) },
                    onGoToCreator = { viewModel.selectTab(4) },
                    lastOpenedPaper = lastPaperForPlaceholder,
                    onOpenLastPaper = { viewModel.loadSavedPaper(it) }
                )
            }
            4 -> CreatorTab(
                viewModel = viewModel,
                onNavigateToMaster = { viewModel.selectTab(1) },
                onNavigateToTests = { viewModel.selectTab(2) },
                onNavigateToPrint = { viewModel.selectTab(3) },
                onEditMetadata = { viewModel.openEditMetadataOverlay() },
                onScanOmr = onShowOmrScannerDialog,
                scrollMemory = viewModel.routeScrollMemory
            )
            5 -> PromptGeneratorTab(
                viewModel = viewModel,
                onNavigateToCreator = { viewModel.selectTab(4) },
                onOpenKnowledgeStudio = { noteTitle, noteSubject, collectionType, rule ->
                    viewModel.openKnowledgeEditor(
                        prefillTitle = noteTitle,
                        defaultSubject = noteSubject,
                        defaultCollectionType = collectionType,
                        defaultFormatRule = rule
                    )
                },
                onOpenVocabularyHub = { lang ->
                    viewModel.openVocabularyHub(lang)
                },
                scrollMemory = viewModel.routeScrollMemory
            )
            6 -> ShareSystemTab(
                viewModel = viewModel,
                onNavigateToMaster = { viewModel.selectTab(1) },
                onOpenPsychometrics = onShowPsychometricDialog,
                scrollMemory = viewModel.routeScrollMemory
            )
            7 -> VoicePracticeScreen(
                folders = folders,
                studyNotes = studyNotes,
                papers = savedPapers,
                initialFolderId = lastActiveFolderId,
                fontScaleMode = fontScaleMode,
                onSelectFontScaleMode = { mode -> viewModel.setFontScaleMode(mode) },
                onLogStudySeconds = { secs -> viewModel.recordStudySeconds(secs) },
                onParsePaper = { entity -> viewModel.parsePaperForVoicePractice(entity) },
                onOpenTypographyStudio = onOpenTypographyStudio,
                embeddedInTab = true,
                onDismiss = { viewModel.selectTab(0) },
                scrollMemory = viewModel.routeScrollMemory
            )
            8 -> PdfStudioScreen(
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize()
            )
            }
        }
    }
}
