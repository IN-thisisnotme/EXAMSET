package com.example.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.MainViewModel
import com.example.ui.components.ExamSetOverlayHost
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.LocalAdaptiveUiMetrics
import com.example.ui.theme.resolveAdaptiveUiMetrics
import com.example.util.ExamNumberGenerator
import com.example.util.FolderPathHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens

    val currentPaper by viewModel.currentPaper.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val studentAnswers by viewModel.studentAnswers.collectAsStateWithLifecycle()
    val isExamSubmitted by viewModel.isExamSubmitted.collectAsStateWithLifecycle()
    val examConfig by viewModel.examConfig.collectAsStateWithLifecycle()
    val isExamStarted by viewModel.isExamStarted.collectAsStateWithLifecycle()
    val savedPapers by viewModel.savedPapers.collectAsStateWithLifecycle()
    val allAttempts by viewModel.allAttempts.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val lastActiveFolderId by viewModel.lastActiveFolderId.collectAsStateWithLifecycle()
    val isLoadingPaper by viewModel.isLoadingPaper.collectAsStateWithLifecycle()
    val currentPaperEntityId by viewModel.currentPaperEntityId.collectAsStateWithLifecycle()
    val fontScaleMode by viewModel.fontScaleMode.collectAsStateWithLifecycle()
    val colorSchemePreset by viewModel.colorSchemePreset.collectAsStateWithLifecycle()
    val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
    val promptPresets by viewModel.promptPresets.collectAsStateWithLifecycle()
    val flashcardSrsByNote by viewModel.flashcardSrsByNote.collectAsStateWithLifecycle()
    val knowledgeEditorDraft by viewModel.knowledgeEditorDraft.collectAsStateWithLifecycle()
    val activeKnowledgeReaderNoteId by viewModel.activeKnowledgeReaderNoteId.collectAsStateWithLifecycle()
    val isEditMetadataOverlayOpen by viewModel.isEditMetadataOverlayOpen.collectAsStateWithLifecycle()
    val editMetadataEnterQuestionEditAction by viewModel.editMetadataEnterQuestionEditAction.collectAsStateWithLifecycle()
    val isAddQuestionOverlayOpen by viewModel.isAddQuestionOverlayOpen.collectAsStateWithLifecycle()
    val examCountdowns by viewModel.examCountdowns.collectAsStateWithLifecycle()
    val countdownNowMillis by viewModel.countdownNowMillis.collectAsStateWithLifecycle()
    val defaultCountdownAlertMinutes by viewModel.defaultCountdownAlertMinutes.collectAsStateWithLifecycle()
    val activeInAppCountdownAlert by viewModel.activeInAppCountdownAlert.collectAsStateWithLifecycle()
    val studyTodos by viewModel.studyTodos.collectAsStateWithLifecycle()
    val studyDueSuggestions by viewModel.studyDueSuggestions.collectAsStateWithLifecycle()
    val dismissedFormatTips by viewModel.dismissedFormatTips.collectAsStateWithLifecycle()
    val vocabDecks by viewModel.vocabularyDecks.collectAsStateWithLifecycle()
    val showRootKnowledgeLibrary by viewModel.showRootKnowledgeLibrary.collectAsStateWithLifecycle()
    val selectedKnowledgeCourse by viewModel.selectedKnowledgeCourse.collectAsStateWithLifecycle()
    val selectedKnowledgeSubject by viewModel.selectedKnowledgeSubject.collectAsStateWithLifecycle()
    val knowledgeCoursesMap by viewModel.knowledgeCoursesMap.collectAsStateWithLifecycle()
    val pendingKnowledgeReturnNoteId by viewModel.pendingKnowledgeReturnNoteId.collectAsStateWithLifecycle()
    val examMode by viewModel.examMode.collectAsStateWithLifecycle()
    val upscProfileState by viewModel.upscProfileState.collectAsStateWithLifecycle()
    val activeStudyDocument by viewModel.activeStudyDocument.collectAsStateWithLifecycle()
    val tabBackStack by viewModel.tabBackStack.collectAsStateWithLifecycle()

    val isFullScreenTestActive = selectedTab == 2 && isExamStarted && !isExamSubmitted && currentPaper != null
    // Stage 4A: Single authoritative source of active full-bleed PDF reader state.
    val isPdfReaderShellActive = selectedTab == 8 && activeStudyDocument != null
    val isGlobalChromeHidden = isFullScreenTestActive || isPdfReaderShellActive

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var masterScrollToTopTrigger by remember { mutableIntStateOf(0) }

    var showInputSheet by remember { mutableStateOf(false) }
    var inputSheetInitialText by remember { mutableStateOf("") }
    var creationTargetFolderId by remember { mutableStateOf<String?>(null) }
    var pendingFileTargetFolderId by remember { mutableStateOf<String?>(null) }
    val pendingInputSheetDraft by viewModel.pendingInputSheetDraft.collectAsStateWithLifecycle()

    LaunchedEffect(pendingInputSheetDraft) {
        val draft = pendingInputSheetDraft
        if (!draft.isNullOrBlank()) {
            inputSheetInitialText = draft
            showInputSheet = true
            viewModel.consumeInputSheetDraft()
        }
    }
    var showPrintDialog by remember { mutableStateOf(false) }
    var showOmrScannerDialog by remember { mutableStateOf(false) }
    var showSavedDialog by remember { mutableStateOf(false) }
    // [DEPRECATED 2026-12-03] Reason: Unified FontSizeSelectorDialog into ThemePaletteDialog(initialTab = 1) (Appearance Studio). Restore if: separate standalone scaling popup is requested.
    // var showFontSizeDialog by remember { mutableStateOf(false) }
    var showThemePaletteDialog by remember { mutableStateOf(false) }
    var themePaletteInitialTab by remember { mutableIntStateOf(0) }
    var showHistoricalAnalyticsDialog by remember { mutableStateOf(false) }
    var showPsychometricDialog by remember { mutableStateOf(false) }
    var showCountdownsDialog by remember { mutableStateOf(false) }
    // [DEPRECATED 2026-12-10] Reason: Chunk 4B-2a retired TopBar overflow menu; Appearance & Countdowns live directly in Settings / More drawer. Restore if: topBar overflow menu is re-introduced.
    // var showTopBarOverflowMenu by remember { mutableStateOf(false) }
    var selectedSubjectFolder by remember { mutableStateOf<String?>(null) }
    var showConfirmExitDialog by remember { mutableStateOf(false) }
    var rootKnowledgeSearchQuery by rememberSaveable { mutableStateOf("") }
    var lastBackPressTime by remember { mutableStateOf(0L) }

    // Accidental Back Navigation Prevention
    BackHandler {
        when {
            drawerState.isOpen -> {
                coroutineScope.launch { drawerState.close() }
            }
            viewModel.showHeadwordInboxOverlay -> viewModel.closeHeadwordInboxOverlay()
            viewModel.showAppGuide -> viewModel.closeAppGuide()
            viewModel.showVoicePractice -> viewModel.closeVoicePractice()
            viewModel.showBrainLab -> viewModel.closeBrainLab()
            viewModel.showStudyPlanner -> viewModel.closeStudyPlanner()
            activeInAppCountdownAlert != null -> viewModel.dismissInAppCountdownAlert()
            showCountdownsDialog -> showCountdownsDialog = false
            showPsychometricDialog -> showPsychometricDialog = false
            showHistoricalAnalyticsDialog -> showHistoricalAnalyticsDialog = false
            showConfirmExitDialog -> showConfirmExitDialog = false
            selectedSubjectFolder != null -> selectedSubjectFolder = null
            showInputSheet -> {
                showInputSheet = false
                inputSheetInitialText = ""
                creationTargetFolderId = null
            }
            showPrintDialog -> showPrintDialog = false
            showOmrScannerDialog -> showOmrScannerDialog = false
            showSavedDialog -> showSavedDialog = false
            showThemePaletteDialog -> showThemePaletteDialog = false
            isAddQuestionOverlayOpen -> viewModel.closeAddQuestionOverlay()
            isEditMetadataOverlayOpen -> viewModel.closeEditMetadataOverlay()
            selectedTab == 4 && pendingKnowledgeReturnNoteId != null && viewModel.returnFromKnowledgeMcqDraft() -> Unit
            viewModel.navigateBackTab() -> Unit
            currentPaper != null && !isFullScreenTestActive -> showConfirmExitDialog = true
            selectedTab != 0 -> viewModel.selectTab(0, pushHistory = false)
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressTime < 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressTime = now
                    Toast.makeText(context, "Press back again to exit ExamSet", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // File picker launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetFolder = pendingFileTargetFolderId
        pendingFileTargetFolderId = null
        if (uri != null) {
            viewModel.loadFromUri(uri, customFolderId = targetFolder)
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val showJob = coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = msg,
                    duration = SnackbarDuration.Indefinite
                )
            }
            viewModel.clearStatusMessage()
            kotlinx.coroutines.delay(2200L)
            showJob.cancel()
        }
    }

    val pendingTodoCount = remember(studyTodos) { studyTodos.count { !it.isCompleted } }

    ExamSetOverlayHost(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val currentDensity = LocalDensity.current
            val containerAdaptive = remember(
                maxWidth,
                maxHeight,
                currentDensity.density,
                currentDensity.fontScale,
                tokens.fontChoice
            ) {
                resolveAdaptiveUiMetrics(
                    windowWidthDp = maxWidth.value,
                    windowHeightDp = maxHeight.value,
                    density = currentDensity.density,
                    fontScale = currentDensity.fontScale,
                    fontChoice = tokens.fontChoice
                )
            }
            val drawerCloseTrigger = isPdfReaderShellActive
            LaunchedEffect(drawerCloseTrigger) {
                if (drawerCloseTrigger && drawerState.isOpen) {
                    drawerState.close()
                }
            }
            CompositionLocalProvider(LocalAdaptiveUiMetrics provides containerAdaptive) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    // [DEPRECATED 2026-12-01] Reason: Allowing edge-swipe opening caused accidental drawer triggers while scrolling or navigating back. Explicit menu button opens drawer; swipe-left closes when open. Restore if: edge-swipe open is requested.
                    // gesturesEnabled = !isFullScreenTestActive && !showPsychometricDialog && ...
                    // [DEPRECATED 2026-12-09] Reason: Stage 4A full-bleed PDF reader shell prevents parent HomeScreen drawer swipe/focus interference while actively reading.
                    gesturesEnabled = !isPdfReaderShellActive && (drawerState.isOpen || drawerState.isAnimationRunning),
                    drawerContent = {
                        HomeStudioDrawerSheet(
                            savedPapersCount = savedPapers.size,
                            foldersCount = folders.size,
                            colorSchemeTitle = colorSchemePreset.title,
                            appearanceProfileTitle = tokens.profile.title,
                            fontScaleShortTitle = fontScaleMode.title.substringBefore(" "),
                            selectedTab = selectedTab,
                            examMode = examMode,
                            upscTargetYear = upscProfileState.targetYear,
                            pendingTodoCount = pendingTodoCount,
                            dueSuggestionsCount = studyDueSuggestions.size,
                            showStudyPlanner = viewModel.showStudyPlanner,
                            showBrainLab = viewModel.showBrainLab,
                            showVoicePractice = viewModel.showVoicePractice,
                            showAppGuide = viewModel.showAppGuide,
                            onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
                            onToggleExamMode = { viewModel.toggleExamMode() },
                            onToggleThemeMode = { viewModel.toggleThemeMode() },
                            onOpenThemePalette = {
                                themePaletteInitialTab = 0
                                showThemePaletteDialog = true
                            },
                            onOpenFontSize = {
                                themePaletteInitialTab = 1
                                showThemePaletteDialog = true
                            },
                            onOpenOmrScanner = { showOmrScannerDialog = true },
                            onSelectTab = { tabIdx -> viewModel.selectTab(tabIdx) },
                            onOpenHistoricalAnalytics = { showHistoricalAnalyticsDialog = true },
                            onOpenPsychometrics = { showPsychometricDialog = true },
                            onOpenStudyPlanner = { viewModel.openStudyPlanner() },
                            onOpenBrainLab = { viewModel.openBrainLab() },
                            onOpenVoicePractice = { viewModel.openVoicePractice() },
                            onOpenAppGuide = { viewModel.openAppGuide() },
                            onOpenCountdowns = { showCountdownsDialog = true },
                            onOpenRootKnowledge = { viewModel.openRootKnowledgeLibrary() },
                            onOpenVocabulary = { viewModel.openVocabularyHub() },
                            hasActivePaper = currentPaper != null,
                            onEditActivePaperDetails = { viewModel.openEditMetadataOverlay() },
                            onShareActivePaper = {
                                currentPaper?.let { activePaper ->
                                    val safeName = activePaper.metadata.title
                                        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                        .take(36)
                                        .ifBlank { "examset" }
                                    viewModel.shareTextAsFile(
                                        context = context,
                                        content = activePaper.rawText,
                                        fileName = "${safeName}.txt",
                                        title = activePaper.metadata.title,
                                        mimeType = "text/plain"
                                    )
                                }
                            }
                        )
                    }
                ) {
                    val isRailLayout = containerAdaptive.shouldUseRail(tokens.navigationLayout)
                    val isCompactHeightLandscape = maxWidth >= 600.dp && maxHeight < 500.dp
                    val stableTopInset = rememberStableSafeDrawingTopDp(isLandscape = maxWidth > maxHeight)
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = colors.background,
                        // [DEPRECATED 2026-12-10] Reason: Default ScaffoldDefaults.contentWindowInsets injected systemBars padding on Active Test / PDF Reader frames causing flicker while system bars hide. Zero out insets when isGlobalChromeHidden. Restore if: global Scaffold manages fullscreen insets.
                        contentWindowInsets = if (isGlobalChromeHidden) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
                        snackbarHost = { HomeStatusSnackbarHost(snackbarHostState = snackbarHostState) },
                        topBar = {
                            // [DEPRECATED 2026-12-10] Reason: Chunk 4B-2a Flexcil-style minimal Home shell removes ExamSet title, subtitle, Std/UPSC chip, timer chip, Guide icon, and overflow text menu from topBar (moved to More drawer), keeping only conditional < Back, Search, and Settings icons in ~44dp. Restore if: verbose branded header is requested.
                            if (!isGlobalChromeHidden) {
                                val canShowTopBack = drawerState.isOpen ||
                                    selectedSubjectFolder != null ||
                                    currentPaper != null ||
                                    selectedTab != 0 ||
                                    tabBackStack.isNotEmpty()
                                Surface(
                                    color = colors.surface,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_minimal_top_bar")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = stableTopInset)
                                                .heightIn(min = if (isCompactHeightLandscape) 42.dp else 44.dp)
                                                .padding(horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AnimatedVisibility(
                                                visible = canShowTopBack,
                                                enter = fadeIn() + expandHorizontally(),
                                                exit = fadeOut() + shrinkHorizontally()
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        when {
                                                            drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
                                                            selectedSubjectFolder != null -> selectedSubjectFolder = null
                                                            selectedTab == 4 && pendingKnowledgeReturnNoteId != null && viewModel.returnFromKnowledgeMcqDraft() -> Unit
                                                            viewModel.navigateBackTab() -> Unit
                                                            currentPaper != null && !isFullScreenTestActive -> showConfirmExitDialog = true
                                                            selectedTab != 0 -> viewModel.selectTab(0, pushHistory = false)
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("topbar_back_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = stringResource(R.string.cd_topbar_back),
                                                        tint = colors.inkBold,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }

                                            if (!canShowTopBack) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(start = 12.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .background(colors.teal, CircleShape)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = stringResource(R.string.app_name),
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = colors.inkBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.weight(1f))

                                            if (selectedTab == 0 && examCountdowns.none { it.isPinned }) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .clickable { showCountdownsDialog = true }
                                                        .padding(horizontal = 4.dp)
                                                        .testTag("topbar_exam_countdowns_button")
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(16.dp),
                                                        color = colors.surfaceVariant,
                                                        border = BorderStroke(0.7.dp, colors.border)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = if (examCountdowns.isEmpty()) Icons.Default.Add else Icons.Default.Event,
                                                                contentDescription = null,
                                                                tint = colors.teal,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = if (examCountdowns.isEmpty()) "Exam Date" else "Dates (${examCountdowns.size})",
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = colors.inkBold,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            IconButton(
                                                onClick = { showSavedDialog = true },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("topbar_search_papers_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Search,
                                                    contentDescription = stringResource(R.string.cd_topbar_search),
                                                    tint = colors.inkBold,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = {
                                                    themePaletteInitialTab = 0
                                                    showThemePaletteDialog = true
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("topbar_settings_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = stringResource(R.string.cd_topbar_settings),
                                                    tint = colors.inkBold,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = colors.border.copy(alpha = 0.45f), thickness = 0.6.dp)
                                    }
                                }
                            }
                        },
                        floatingActionButton = {
                            if (!isGlobalChromeHidden && selectedTab == 0) {
                                FloatingActionButton(
                                    onClick = {
                                        creationTargetFolderId = lastActiveFolderId.takeIf { id ->
                                            id != "all" && folders.any { it.id == id }
                                        }
                                        showInputSheet = true
                                    },
                                    containerColor = colors.navyBanner,
                                    contentColor = colors.navyBannerText,
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("add_paste_fab")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add or Paste MCQ",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        },
                        bottomBar = {
                            // [DEPRECATED 2026-12-10] Reason: Chunk 4B-2a replaces tall M3 NavigationBar (80dp) and Dictate bottom shortcut with sleek 54dp 5-tab Sets / Review / Test / Library / More bar at uniform 10.5sp. Restore if: Dictate tab shortcut in bottom bar is requested.
                            if (!isGlobalChromeHidden && !isRailLayout) {
                                val navItems = listOf(
                                    Triple(0, stringResource(R.string.nav_sets_tab_label), Icons.Default.FolderOpen),
                                    Triple(1, stringResource(R.string.nav_review_tab_label), Icons.AutoMirrored.Filled.Assignment),
                                    Triple(2, stringResource(R.string.nav_test_tab_label), Icons.Default.School),
                                    Triple(8, stringResource(R.string.nav_library_tab_label), Icons.Default.Description),
                                    Triple(-1, stringResource(R.string.nav_more_tab_label), Icons.Default.Menu)
                                )
                                val isCoreTab = selectedTab == 0 || selectedTab == 1 || selectedTab == 2 || selectedTab == 8
                                Surface(
                                    color = colors.surface,
                                    tonalElevation = 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_compact_bottom_nav")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 0.6.dp)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                                                .height(54.dp)
                                                .padding(horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            navItems.forEach { (index, label, icon) ->
                                                val isMoreItem = index == -1
                                                val isSelected = if (isMoreItem) {
                                                    drawerState.isOpen || !isCoreTab
                                                } else {
                                                    !drawerState.isOpen && selectedTab == index
                                                }
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .clickable {
                                                            if (isMoreItem) {
                                                                coroutineScope.launch {
                                                                    if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                                                }
                                                            } else {
                                                                if (drawerState.isOpen) {
                                                                    coroutineScope.launch { drawerState.close() }
                                                                }
                                                                if (selectedTab == index && index == 1) {
                                                                    masterScrollToTopTrigger++
                                                                } else {
                                                                    viewModel.selectTab(index)
                                                                }
                                                            }
                                                        }
                                                        .testTag(if (isMoreItem) "bottom_nav_tab_more" else "bottom_nav_tab_$index")
                                                ) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .width(44.dp)
                                                                .height(24.dp)
                                                                .background(
                                                                    color = if (isSelected) colors.tealLight else androidx.compose.ui.graphics.Color.Transparent,
                                                                    shape = RoundedCornerShape(12.dp)
                                                                )
                                                        ) {
                                                            Icon(
                                                                imageVector = icon,
                                                                contentDescription = label,
                                                                tint = if (isSelected) colors.teal else colors.muted,
                                                                modifier = Modifier.size(19.dp)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = label,
                                                            fontSize = 10.5.sp,
                                                            lineHeight = 12.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSelected) colors.teal else colors.muted,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            textAlign = TextAlign.Center,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        val railNavItems = listOf(
                            Triple(0, stringResource(R.string.nav_sets_tab_label), Icons.Default.FolderOpen),
                            Triple(1, stringResource(R.string.nav_review_tab_label), Icons.AutoMirrored.Filled.Assignment),
                            Triple(2, stringResource(R.string.nav_test_tab_label), Icons.Default.School),
                            Triple(8, stringResource(R.string.nav_library_tab_label), Icons.Default.Description),
                            Triple(-1, stringResource(R.string.nav_more_tab_label), Icons.Default.Menu)
                        )
                        val isParentOverlayBlocking = drawerState.isOpen ||
                            isFullScreenTestActive ||
                            showCountdownsDialog ||
                            showPsychometricDialog ||
                            showHistoricalAnalyticsDialog ||
                            showConfirmExitDialog ||
                            selectedSubjectFolder != null ||
                            showInputSheet ||
                            showPrintDialog ||
                            showOmrScannerDialog ||
                            showSavedDialog ||
                            showThemePaletteDialog ||
                            isAddQuestionOverlayOpen ||
                            isEditMetadataOverlayOpen ||
                            knowledgeEditorDraft != null ||
                            activeKnowledgeReaderNoteId != null ||
                            viewModel.showVocabularyHub ||
                            viewModel.showAppGuide ||
                            viewModel.showVoicePractice ||
                            viewModel.showBrainLab ||
                            viewModel.showStudyPlanner ||
                            viewModel.showHeadwordInboxOverlay ||
                            showRootKnowledgeLibrary

                        val renderTabContent: @Composable (Modifier) -> Unit = { contentModifier ->
                            HomeMainTabContent(
                                viewModel = viewModel,
                                selectedTab = selectedTab,
                                currentPaper = currentPaper,
                                studentAnswers = studentAnswers,
                                isExamSubmitted = isExamSubmitted,
                                examConfig = examConfig,
                                isExamStarted = isExamStarted,
                                savedPapers = savedPapers,
                                folders = folders,
                                studyNotes = studyNotes,
                                lastActiveFolderId = lastActiveFolderId,
                                isLoadingPaper = isLoadingPaper,
                                currentPaperEntityId = currentPaperEntityId,
                                fontScaleMode = fontScaleMode,
                                examCountdowns = examCountdowns,
                                countdownNowMillis = countdownNowMillis,
                                dismissedFormatTips = dismissedFormatTips,
                                isFullScreenTestActive = isFullScreenTestActive,
                                isParentOverlayBlocking = isParentOverlayBlocking,
                                masterScrollToTopTrigger = masterScrollToTopTrigger,
                                onCreateNewQuestionSet = { folderId ->
                                    creationTargetFolderId = folderId
                                    showInputSheet = true
                                },
                                onShowPrintDialog = { showPrintDialog = true },
                                onShowOmrScannerDialog = { showOmrScannerDialog = true },
                                onShowPsychometricDialog = { showPsychometricDialog = true },
                                onShowCountdownsDialog = { showCountdownsDialog = true },
                                onOpenTypographyStudio = {
                                    themePaletteInitialTab = 1
                                    showThemePaletteDialog = true
                                },
                                onOpenAppearanceSettings = {
                                    themePaletteInitialTab = 0
                                    showThemePaletteDialog = true
                                },
                                modifier = contentModifier
                            )
                        }

                        // [DEPRECATED 2026-12-09] Reason: Hide global NavigationRail while Stage 4A full-bleed PDF Reader is active (isGlobalChromeHidden). Restore if: rail should remain visible while reading PDFs.
                        // if (!isFullScreenTestActive && isRailLayout) {
                        if (!isGlobalChromeHidden && isRailLayout) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                NavigationRail(
                                    containerColor = colors.surface,
                                    contentColor = colors.inkBold
                                ) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val isCoreRailTab = selectedTab == 0 || selectedTab == 1 || selectedTab == 2 || selectedTab == 8
                                    railNavItems.forEach { (index, label, icon) ->
                                        val isMoreItem = index == -1
                                        val isSelected = if (isMoreItem) {
                                            drawerState.isOpen || !isCoreRailTab
                                        } else {
                                            !drawerState.isOpen && selectedTab == index
                                        }
                                        NavigationRailItem(
                                            selected = isSelected,
                                            onClick = {
                                                if (isMoreItem) {
                                                    coroutineScope.launch {
                                                        if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                                    }
                                                } else {
                                                    if (drawerState.isOpen) {
                                                        coroutineScope.launch { drawerState.close() }
                                                    }
                                                    if (selectedTab == index && index == 1) {
                                                        masterScrollToTopTrigger++
                                                    } else {
                                                        viewModel.selectTab(index)
                                                    }
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = label,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = label,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    textAlign = TextAlign.Center,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = colors.teal,
                                                selectedTextColor = colors.teal,
                                                unselectedIconColor = colors.muted,
                                                unselectedTextColor = colors.muted,
                                                indicatorColor = colors.tealLight
                                            )
                                        )
                                    }
                                }
                                VerticalDivider(color = colors.border, thickness = 0.8.dp)
                                renderTabContent(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        } else {
                            renderTabContent(
                                // [DEPRECATED 2026-12-10] Reason: Previously skipped innerPadding only for isPdfReaderShellActive; applying fillMaxSize for both PDF Reader and Fullscreen Test eliminates inset jump on entry. Restore if: Scaffold padding is needed in fullscreen test.
                                if (isGlobalChromeHidden) {
                                    Modifier.fillMaxSize()
                                } else {
                                    Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                }
                            )
                        }
                    }
                }

                HomeScreenOverlaysHost(
                    viewModel = viewModel,
                    currentPaper = currentPaper,
                    savedPapers = savedPapers,
                    allAttempts = allAttempts,
                    folders = folders,
                    lastActiveFolderId = lastActiveFolderId,
                    fontScaleMode = fontScaleMode,
                    studyNotes = studyNotes,
                    promptPresets = promptPresets,
                    flashcardSrsByNote = flashcardSrsByNote,
                    knowledgeEditorDraft = knowledgeEditorDraft,
                    activeKnowledgeReaderNoteId = activeKnowledgeReaderNoteId,
                    isEditMetadataOverlayOpen = isEditMetadataOverlayOpen,
                    editMetadataEnterQuestionEditAction = editMetadataEnterQuestionEditAction,
                    isAddQuestionOverlayOpen = isAddQuestionOverlayOpen,
                    examConfig = examConfig,
                    isExamStarted = isExamStarted,
                    isExamSubmitted = isExamSubmitted,
                    examCountdowns = examCountdowns,
                    countdownNowMillis = countdownNowMillis,
                    defaultCountdownAlertMinutes = defaultCountdownAlertMinutes,
                    activeInAppCountdownAlert = activeInAppCountdownAlert,
                    studyTodos = studyTodos,
                    studyDueSuggestions = studyDueSuggestions,
                    dismissedFormatTips = dismissedFormatTips,
                    vocabDecks = vocabDecks,
                    showRootKnowledgeLibrary = showRootKnowledgeLibrary,
                    selectedKnowledgeCourse = selectedKnowledgeCourse,
                    selectedKnowledgeSubject = selectedKnowledgeSubject,
                    knowledgeCoursesMap = knowledgeCoursesMap,
                    selectedSubjectFolder = selectedSubjectFolder,
                    onDismissSubjectFolder = { selectedSubjectFolder = null },
                    showHistoricalAnalyticsDialog = showHistoricalAnalyticsDialog,
                    onOpenHistoricalAnalyticsDialog = { showHistoricalAnalyticsDialog = true },
                    onDismissHistoricalAnalyticsDialog = { showHistoricalAnalyticsDialog = false },
                    showConfirmExitDialog = showConfirmExitDialog,
                    onDismissConfirmExitDialog = { showConfirmExitDialog = false },
                    showInputSheet = showInputSheet,
                    inputSheetInitialText = inputSheetInitialText,
                    creationTargetFolderId = creationTargetFolderId,
                    onDismissInputSheet = {
                        showInputSheet = false
                        inputSheetInitialText = ""
                        creationTargetFolderId = null
                    },
                    onLaunchFilePicker = { targetFolderId ->
                        pendingFileTargetFolderId = targetFolderId
                        filePickerLauncher.launch(arrayOf("text/plain", "text/markdown", "*/*"))
                    },
                    showPrintDialog = showPrintDialog,
                    onDismissPrintDialog = { showPrintDialog = false },
                    showOmrScannerDialog = showOmrScannerDialog,
                    onDismissOmrScannerDialog = { showOmrScannerDialog = false },
                    showPsychometricDialog = showPsychometricDialog,
                    onDismissPsychometricDialog = { showPsychometricDialog = false },
                    showSavedDialog = showSavedDialog,
                    onDismissSavedDialog = { showSavedDialog = false },
                    showThemePaletteDialog = showThemePaletteDialog,
                    themePaletteInitialTab = themePaletteInitialTab,
                    onOpenTypographyStudio = {
                        themePaletteInitialTab = 1
                        showThemePaletteDialog = true
                    },
                    onOpenThemePaletteStudio = {
                        themePaletteInitialTab = 0
                        showThemePaletteDialog = true
                    },
                    onDismissThemePaletteDialog = { showThemePaletteDialog = false },
                    showCountdownsDialog = showCountdownsDialog,
                    onOpenCountdownsDialog = { showCountdownsDialog = true },
                    onDismissCountdownsDialog = { showCountdownsDialog = false },
                    onOpenInputSheetForGuide = { showInputSheet = true },
                    rootKnowledgeSearchQuery = rootKnowledgeSearchQuery,
                    onRootKnowledgeSearchQueryChange = { rootKnowledgeSearchQuery = it },
                    isDrawerOpen = drawerState.isOpen
                )
            }
        }
    }
}
