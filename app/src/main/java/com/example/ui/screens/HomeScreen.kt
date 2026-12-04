package com.example.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.model.DueSuggestionCategory
import com.example.model.TodoLinkType
import com.example.ui.MainViewModel
import com.example.ui.components.EditMetadataDialog
import com.example.ui.components.ExamCountdownsDialog
import com.example.ui.components.ExamSetOverlayHost
import com.example.ui.components.HeadwordInboxDialog
import com.example.ui.components.InputBottomSheet
import com.example.ui.components.OmrScannerDialog
import com.example.ui.components.PinnedExamCountdownsStrip
import com.example.ui.components.PrintConfigDialog
import com.example.ui.components.PsychometricAnalysisDialog
import com.example.ui.components.SavedPapersDialog
import com.example.ui.components.StudentHistoricalAnalysisDialog
import com.example.ui.components.SubjectFolderDialog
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

    val isFullScreenTestActive = selectedTab == 2 && isExamStarted && !isExamSubmitted && currentPaper != null

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var masterScrollToTopTrigger by remember { mutableIntStateOf(0) }

    var showInputSheet by remember { mutableStateOf(false) }
    var creationTargetFolderId by remember { mutableStateOf<String?>(null) }
    var pendingFileTargetFolderId by remember { mutableStateOf<String?>(null) }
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
    var showTopBarOverflowMenu by remember { mutableStateOf(false) }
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
            viewModel.showHeadwordInboxOverlay -> {
                viewModel.closeHeadwordInboxOverlay()
            }
            viewModel.showAppGuide -> {
                viewModel.closeAppGuide()
            }
            viewModel.showVoicePractice -> {
                viewModel.closeVoicePractice()
            }
            viewModel.showBrainLab -> {
                viewModel.closeBrainLab()
            }
            viewModel.showStudyPlanner -> {
                viewModel.closeStudyPlanner()
            }
            activeInAppCountdownAlert != null -> {
                viewModel.dismissInAppCountdownAlert()
            }
            showCountdownsDialog -> {
                showCountdownsDialog = false
            }
            showPsychometricDialog -> {
                showPsychometricDialog = false
            }
            showHistoricalAnalyticsDialog -> {
                showHistoricalAnalyticsDialog = false
            }
            showConfirmExitDialog -> {
                showConfirmExitDialog = false
            }
            selectedSubjectFolder != null -> {
                selectedSubjectFolder = null
            }
            showInputSheet -> {
                showInputSheet = false
                creationTargetFolderId = null
            }
            showPrintDialog -> {
                showPrintDialog = false
            }
            showOmrScannerDialog -> {
                showOmrScannerDialog = false
            }
            showSavedDialog -> {
                showSavedDialog = false
            }
            showThemePaletteDialog -> {
                showThemePaletteDialog = false
            }
            isAddQuestionOverlayOpen -> {
                viewModel.closeAddQuestionOverlay()
            }
            isEditMetadataOverlayOpen -> {
                viewModel.closeEditMetadataOverlay()
            }
            selectedTab == 4 && pendingKnowledgeReturnNoteId != null && viewModel.returnFromKnowledgeMcqDraft() -> {
                Unit
            }
            viewModel.navigateBackTab() -> {
                Unit
            }
            currentPaper != null && !isFullScreenTestActive -> {
                showConfirmExitDialog = true
            }
            selectedTab != 0 -> {
                viewModel.selectTab(0, pushHistory = false)
            }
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
    val tokens = ExamTheme.tokens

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
    CompositionLocalProvider(LocalAdaptiveUiMetrics provides containerAdaptive) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        // [DEPRECATED 2026-12-01] Reason: Allowing edge-swipe opening caused accidental drawer triggers while scrolling or navigating back. Explicit menu button opens drawer; swipe-left closes when open. Restore if: edge-swipe open is requested.
        // gesturesEnabled = !isFullScreenTestActive && !showPsychometricDialog && ...
        gesturesEnabled = drawerState.isOpen || drawerState.isAnimationRunning,
        drawerContent = {
            HomeStudioDrawerSheet(
                savedPapersCount = savedPapers.size,
                foldersCount = folders.size,
                colorSchemeTitle = colorSchemePreset.title,
                appearanceProfileTitle = tokens.profile.title,
                fontScaleShortTitle = fontScaleMode.title.substringBefore(" "),
                selectedTab = selectedTab,
                pendingTodoCount = pendingTodoCount,
                dueSuggestionsCount = studyDueSuggestions.size,
                showStudyPlanner = viewModel.showStudyPlanner,
                showBrainLab = viewModel.showBrainLab,
                showVoicePractice = viewModel.showVoicePractice,
                showAppGuide = viewModel.showAppGuide,
                onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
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
                onOpenVocabulary = { viewModel.openVocabularyHub() }
            )
        }
    ) {
        val isRailLayout = containerAdaptive.shouldUseRail(tokens.navigationLayout)
        val isCompactHeightLandscape = maxWidth >= 600.dp && maxHeight < 500.dp
        val stableTopInset = rememberStableSafeDrawingTopDp(isLandscape = maxWidth > maxHeight)
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            snackbarHost = {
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
            },
            topBar = {
                if (!isFullScreenTestActive) {
                    Surface(
                        color = colors.surface,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // [DEPRECATED 2026-11-30] Reason: Raw .statusBarsPadding() can transiently read 0dp on OEM/rotation frames; use remembered per-orientation non-zero safeDrawing top floor. Restore if: reverting to raw statusBarsPadding.
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = stableTopInset)
                                    .heightIn(min = if (isCompactHeightLandscape) 48.dp else 56.dp)
                                    .padding(horizontal = 4.dp, vertical = if (isCompactHeightLandscape) 2.dp else 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { coroutineScope.launch { drawerState.open() } },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("drawer_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Open Studio Menu",
                                        tint = colors.inkBold
                                    )
                                }
                                if (currentPaper != null) {
                                    IconButton(
                                        onClick = { showConfirmExitDialog = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("exit_paper_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Return to Subject Overview",
                                            tint = colors.inkBold
                                        )
                                    }
                                }

                                val activeFolderPath = remember(lastActiveFolderId, folders) {
                                    if (lastActiveFolderId == "all") null
                                    else FolderPathHelper.getFolderHierarchyPath(lastActiveFolderId, folders).ifBlank { null }
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = "ExamSet",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 20.sp
                                    )
                                    val activePaperSnapshot = currentPaper
                                    val subtitle = when {
                                        selectedTab == 7 -> activeFolderPath ?: "Dictation & Version Stack"
                                        activePaperSnapshot != null -> "${ExamNumberGenerator.formatSetDisplayLabel(activePaperSnapshot.metadata.setNumber)} • ${FolderPathHelper.formatDisplayPath(activePaperSnapshot.metadata.subject)}"
                                        !activeFolderPath.isNullOrBlank() -> activeFolderPath
                                        else -> "Exam Studio"
                                    }
                                    Text(
                                        text = subtitle,
                                        fontSize = 11.5.sp,
                                        color = if (currentPaper != null || !activeFolderPath.isNullOrBlank()) colors.tealDark else colors.muted,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    )
                                }

                                TopBarStudyTimerChip(
                                    viewModel = viewModel,
                                    isExamRunning = isExamStarted && !isExamSubmitted,
                                    onClick = { showHistoricalAnalyticsDialog = true }
                                )

                                IconButton(
                                    onClick = { showSavedDialog = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("topbar_search_papers_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search & Open Saved Question Sets",
                                        tint = colors.inkBold
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.openAppGuide() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("topbar_app_guide_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = "Open App Guide & Feature Finder",
                                        tint = colors.teal
                                    )
                                }

                                Box {
                                    IconButton(
                                        onClick = { showTopBarOverflowMenu = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("topbar_overflow_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Settings and options",
                                            tint = colors.inkBold
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showTopBarOverflowMenu,
                                        onDismissRequest = { showTopBarOverflowMenu = false }
                                    ) {
                                        // [DEPRECATED 2026-12-03] Reason: Merged duplicate Typography & Theme menu items into single Appearance & Typography row opening Appearance Studio. Restore if: split menus are desired.
                                        DropdownMenuItem(
                                            text = { Text("Appearance & Typography", fontSize = 13.sp) },
                                            onClick = {
                                                showTopBarOverflowMenu = false
                                                themePaletteInitialTab = 0
                                                showThemePaletteDialog = true
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Palette, contentDescription = null, tint = colors.teal, modifier = Modifier.size(18.dp))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Exam Countdowns", fontSize = 13.sp) },
                                            onClick = {
                                                showTopBarOverflowMenu = false
                                                showCountdownsDialog = true
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = colors.amber, modifier = Modifier.size(18.dp))
                                            }
                                        )
                                        val activePaper = currentPaper
                                        if (activePaper != null) {
                                            HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                                            DropdownMenuItem(
                                                text = { Text("Edit Paper Details", fontSize = 13.sp) },
                                                onClick = {
                                                    showTopBarOverflowMenu = false
                                                    viewModel.openEditMetadataOverlay()
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Default.Edit, contentDescription = null, tint = colors.teal, modifier = Modifier.size(18.dp))
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Share Question Set", fontSize = 13.sp) },
                                                onClick = {
                                                    showTopBarOverflowMenu = false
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
                                                },
                                                leadingIcon = {
                                                    Icon(Icons.Default.Share, contentDescription = null, tint = colors.inkBold, modifier = Modifier.size(18.dp))
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = colors.border.copy(alpha = 0.5f), thickness = 0.6.dp)
                        }
                    }
                }
            },
            floatingActionButton = {
                if (!isFullScreenTestActive && selectedTab == 0) {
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
                if (!isFullScreenTestActive && !isRailLayout) {
                    NavigationBar(
                        containerColor = colors.surface,
                        contentColor = colors.inkBold,
                        tonalElevation = 8.dp
                    ) {
                        val dictateTabLabel = stringResource(R.string.voice_dictate_tab_label)
                        val navItems = listOf(
                            Triple(0, "Exams", Icons.Default.FolderOpen),
                            Triple(1, "Master", Icons.AutoMirrored.Filled.Assignment),
                            Triple(2, "Test", Icons.Default.School),
                            Triple(7, dictateTabLabel, Icons.Default.RecordVoiceOver)
                        )

                        navItems.forEach { (index, label, icon) ->
                            val isSelected = selectedTab == index
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (selectedTab == index && index == 1) {
                                        masterScrollToTopTrigger++
                                    } else {
                                        viewModel.selectTab(index)
                                    }
                                },
                                modifier = Modifier.testTag("bottom_nav_tab_$index"),
                                alwaysShowLabel = true,
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            val badgePaper = currentPaper
                                            if (index == 1 && badgePaper != null && badgePaper.questions.isNotEmpty()) {
                                                Badge(containerColor = colors.teal) {
                                                    Text("${badgePaper.questions.size}")
                                                }
                                            } else if (index == 0 && savedPapers.isNotEmpty()) {
                                                Badge(containerColor = colors.surfaceVariant) {
                                                    Text("${savedPapers.size}", color = colors.inkBold)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.teal,
                                    selectedTextColor = colors.teal,
                                    unselectedIconColor = colors.muted,
                                    unselectedTextColor = colors.muted,
                                    indicatorColor = colors.tealLight
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val dictateRailLabel = stringResource(R.string.voice_dictate_tab_label)
            val railNavItems = listOf(
                Triple(0, "Exams", Icons.Default.FolderOpen),
                Triple(1, "Master", Icons.AutoMirrored.Filled.Assignment),
                Triple(2, "Test", Icons.Default.School),
                Triple(7, dictateRailLabel, Icons.Default.RecordVoiceOver)
            )
            val mainTabColumn: @Composable (Modifier) -> Unit = { columnModifier ->
            Column(
                modifier = columnModifier
            ) {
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
                if (!isFullScreenTestActive && !(selectedTab == 2 && isExamSubmitted) && selectedTab != 7) {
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
                    PinnedExamCountdownsStrip(
                        countdowns = examCountdowns,
                        nowMillis = countdownNowMillis,
                        onManageCountdowns = { showCountdownsDialog = true }
                    )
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

                // Main Tab Body
                val paper = currentPaper
                when (selectedTab) {
                    0 -> FolderManagerTab(
                        viewModel = viewModel,
                        onNavigateToMaster = { viewModel.selectTab(1) },
                        onNavigateToStudent = { viewModel.selectTab(2) },
                        onNavigateToPrint = { viewModel.selectTab(3) },
                        onCreateNewQuestionSet = { folderId ->
                            creationTargetFolderId = folderId
                            showInputSheet = true
                        },
                        isParentOverlayBlocking = drawerState.isOpen ||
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
                            showRootKnowledgeLibrary,
                        scrollMemory = viewModel.routeScrollMemory
                    )
                    1 -> MasterViewTab(
                        viewModel = viewModel,
                        scrollMemory = viewModel.routeScrollMemory,
                        scrollToTopTrigger = masterScrollToTopTrigger
                    )
                    2 -> if (isLoadingPaper && (paper == null || (currentPaperEntityId != null && paper.id != currentPaperEntityId))) {
                        PaperLoadingPlaceholder(title = "Student Test Series")
                    } else if (paper != null && paper.questions.isNotEmpty()) {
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
                            onScanOmr = { showOmrScannerDialog = true },
                            onOpenPsychometrics = { showPsychometricDialog = true },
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
                            scrollMemory = viewModel.routeScrollMemory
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
                        onOpenConfig = { showPrintDialog = true },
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
                    onScanOmr = { showOmrScannerDialog = true },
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
                    onOpenPsychometrics = { showPsychometricDialog = true },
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
                    onOpenTypographyStudio = {
                        themePaletteInitialTab = 1
                        showThemePaletteDialog = true
                    },
                    embeddedInTab = true,
                    onDismiss = { viewModel.selectTab(0) },
                    scrollMemory = viewModel.routeScrollMemory
                )
            }
            }
            }
            if (!isFullScreenTestActive && isRailLayout) {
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
                        railNavItems.forEach { (index, label, icon) ->
                            val isSelected = selectedTab == index
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = {
                                    if (selectedTab == index && index == 1) {
                                        masterScrollToTopTrigger++
                                    } else {
                                        viewModel.selectTab(index)
                                    }
                                },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            val railBadgePaper = currentPaper
                                            if (index == 1 && railBadgePaper != null && railBadgePaper.questions.isNotEmpty()) {
                                                Badge(containerColor = colors.teal) {
                                                    Text("${railBadgePaper.questions.size}")
                                                }
                                            } else if (index == 0 && savedPapers.isNotEmpty()) {
                                                Badge(containerColor = colors.surfaceVariant) {
                                                    Text("${savedPapers.size}", color = colors.inkBold)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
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
                    mainTabColumn(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                mainTabColumn(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }

    selectedSubjectFolder?.let { subjectName ->
        SubjectFolderDialog(
            subjectName = subjectName,
            papers = savedPapers,
            allAttempts = allAttempts,
            onSelectPaper = { paper ->
                viewModel.loadSavedPaper(paper)
                viewModel.selectTab(1)
                selectedSubjectFolder = null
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
                selectedSubjectFolder = null
            },
            onDeletePaper = { paper -> viewModel.deleteSavedPaper(paper) },
            onDismiss = { selectedSubjectFolder = null }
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
            onDismiss = { showHistoricalAnalyticsDialog = false },
            todayTestSecondsFlow = viewModel.todayTestSeconds,
            pacingSummary = viewModel.resolveCurrentPaperPacingSummary()
        )
    }

    if (showConfirmExitDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmExitDialog = false },
            icon = {
                Icon(Icons.Default.Warning, contentDescription = null, tint = colors.teal)
            },
            title = {
                Text(
                    text = "Exit Question Set?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.inkBold
                )
            },
            text = {
                Text(
                    text = "Your progress, selected answers, and elapsed time are automatically saved in your local database. Do you want to return to the Subject Overview dashboard?",
                    fontSize = 13.5.sp,
                    color = colors.ink,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmExitDialog = false
                        viewModel.closeCurrentPaper()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.navyBanner,
                        contentColor = colors.navyBannerText
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Exit to Overview", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmExitDialog = false },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkBold),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text("Keep Working")
                }
            },
            containerColor = colors.surface,
            shape = RoundedCornerShape(16.dp)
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
            initialText = "",
            initialSubject = activeTargetFolderId?.let { viewModel.getFullFolderPath(it) } ?: "",
            initialFolderId = activeTargetFolderId,
            savedPapers = savedPapers,
            folders = folders,
            onDismiss = {
                showInputSheet = false
                creationTargetFolderId = null
            },
            onGenerate = { text, title, subject, topic, setNumber, targetFolderId, duration, posMarks, negMarks, unkMarks, manualCategory ->
                creationTargetFolderId = null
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
                pendingFileTargetFolderId = activeTargetFolderId
                filePickerLauncher.launch(arrayOf("text/plain", "text/markdown", "*/*"))
                showInputSheet = false
                creationTargetFolderId = null
            },
            onLoadSample = { sampleIdx ->
                creationTargetFolderId = null
                viewModel.loadSample(sampleIdx)
            },
            onOpenPromptBuilder = {
                showInputSheet = false
                creationTargetFolderId = null
                viewModel.selectTab(5)
            },
            promptPresets = promptPresets,
            activeQuestionPresetId = viewModel.activeQuestionPresetId,
            onSelectQuestionPreset = { preset -> viewModel.selectPromptPreset(preset, applyToMainBuilder = true) },
            onSaveNewQuestionPreset = { name, cfg ->
                viewModel.saveNewPromptPreset(
                    mode = com.example.model.PromptPresetMode.QUESTION_SET,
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
            onClearQuestionPreset = { viewModel.setActivePromptPresetId(com.example.model.PromptPresetMode.QUESTION_SET, null) },
            showFormatTip = "input_mcq_formats" !in dismissedFormatTips,
            onDismissFormatTip = { viewModel.dismissFormatTip("input_mcq_formats") },
            onOpenAppGuide = {
                showInputSheet = false
                creationTargetFolderId = null
                viewModel.openAppGuide()
            }
        )
    }

    currentPaper?.takeIf { showPrintDialog }?.let { activePrintPaper ->
        PrintConfigDialog(
            paper = activePrintPaper,
            initialConfig = examConfig,
            onDismiss = { showPrintDialog = false },
            onPrintTriggered = { newConfig -> viewModel.updateExamConfig(newConfig) }
        )
    }

    if (showOmrScannerDialog) {
        val lastOpenedForScanner by viewModel.lastOpenedPaper.collectAsStateWithLifecycle()
        val fallbackScannerPaper = remember {
            com.example.model.QuestionPaper(
                metadata = com.example.model.PaperMetadata(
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
            onDismiss = { showOmrScannerDialog = false },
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
            onDismiss = { showPsychometricDialog = false }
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
            onDismiss = { showSavedDialog = false }
        )
    }

    // [DEPRECATED 2026-12-03] Reason: FontSizeSelectorDialog consolidated into ThemePaletteDialog(initialTab = 1). Restore if: separate font scale popup is requested.
    if (showThemePaletteDialog) {
        com.example.ui.components.ThemePaletteDialog(
            viewModel = viewModel,
            initialTab = themePaletteInitialTab,
            onDismiss = { showThemePaletteDialog = false }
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
            onRootKnowledgeSearchQueryChange = { rootKnowledgeSearchQuery = it },
            isChildOverlayBlocking = activeKnowledgeReaderNoteId != null ||
                knowledgeEditorDraft != null ||
                viewModel.showAppGuide ||
                viewModel.showVocabularyHub ||
                drawerState.isOpen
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
                onOpenFontSize = {
                    themePaletteInitialTab = 1
                    showThemePaletteDialog = true
                },
                onOpenThemePalette = {
                    themePaletteInitialTab = 0
                    showThemePaletteDialog = true
                },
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
                    mode = com.example.model.PromptPresetMode.KNOWLEDGE_SET,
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
            onClearKnowledgePreset = { viewModel.setActivePromptPresetId(com.example.model.PromptPresetMode.KNOWLEDGE_SET, null) }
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
            onDismiss = { showCountdownsDialog = false }
        )
    }

    activeInAppCountdownAlert?.let { alert ->
        val leadLabel = com.example.model.ExamCountdownTarget.formatLeadDuration(alert.leadMinutes)
        val stageTitle = when (alert.stage) {
            com.example.util.CountdownAlertStage.EARLY -> "Countdown Alert — in $leadLabel"
            com.example.util.CountdownAlertStage.ZERO -> "Countdown Reached — Starting Now!"
            com.example.util.CountdownAlertStage.SNOOZE -> "Snoozed Countdown Reminder"
        }
        AlertDialog(
            onDismissRequest = { viewModel.dismissInAppCountdownAlert() },
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            icon = {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = colors.teal,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(text = alert.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stageTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark
                    )
                    if (alert.customMessage.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.tealLight.copy(alpha = 0.55f),
                            border = BorderStroke(0.8.dp, colors.teal.copy(alpha = 0.4f)),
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
                    Text(
                        text = "Scheduled: ${alert.scheduleText}",
                        fontSize = 12.sp,
                        color = colors.muted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissInAppCountdownAlert() },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal, contentColor = Color.White),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dismiss_in_app_countdown_alert")
                ) {
                    Text("Dismiss", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { viewModel.snoozeInAppCountdownAlert(alert, 10) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("snooze_in_app_countdown_alert")
                ) {
                    Text("Snooze 10m", fontWeight = FontWeight.SemiBold, color = colors.inkBold)
                }
            }
        )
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
                viewModel.openBrainLab(com.example.model.BrainLabActivity.GUIDED_BREATHING)
            },
            hasEnabledCountdownAlerts = examCountdowns.any { it.alertEnabled },
            onOpenCountdowns = {
                viewModel.closeStudyPlanner()
                showCountdownsDialog = true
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
                        showInputSheet = true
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
                    GuideDestination.ANALYTICS -> showHistoricalAnalyticsDialog = true
                    GuideDestination.BACKUP_VAULT -> viewModel.selectTab(6)
                    GuideDestination.COUNTDOWNS -> {
                        viewModel.selectTab(0)
                        showCountdownsDialog = true
                    }
                    GuideDestination.BRAIN_LAB -> viewModel.openBrainLab()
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
            onOpenTypographyStudio = {
                themePaletteInitialTab = 1
                showThemePaletteDialog = true
            },
            onDismiss = { viewModel.closeVoicePractice() },
            scrollMemory = viewModel.routeScrollMemory
        )
    }
    }
    }
    }
}
