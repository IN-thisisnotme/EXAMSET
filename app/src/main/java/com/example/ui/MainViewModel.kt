package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnimationIntensity
import com.example.data.AppDatabase
import com.example.data.AppFontChoice
import com.example.data.AppFontScaleMode
import com.example.data.AppearanceProfile
import com.example.data.AppearanceSettings
import com.example.data.AttemptEntity
import com.example.data.AttemptPacingSummary
import com.example.data.BackupSnapshotEntity
import com.example.data.CardSurfaceStyle
import com.example.data.CloudAuthStore
import com.example.data.ColorSchemePreset
import com.example.data.ContentDensity
import com.example.data.CornerRadiusPreset
import com.example.data.DailyStudyAnalyticsEntity
import com.example.data.DashboardPreferences
import com.example.data.ExamSetPreferences
import com.example.data.NavigationLayoutPreference
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.data.ThemeMode
import com.example.data.ThemePreferences
import com.example.model.AutoBackupSchedule
import com.example.model.AutoSaveStatus
import com.example.model.BackupOperationState
import com.example.model.BatchImportItem
import com.example.model.BatchImportResult
import com.example.model.CloudAccountStatus
import com.example.model.CloudProviderType
import com.example.model.ExamConfig
import com.example.model.ExamCountdownTarget
import com.example.model.FlashcardPromptConfig
import com.example.model.FlashcardSrsState
import com.example.model.FolderItem
import com.example.model.HeadwordFilterResult
import com.example.model.HeadwordQueueItem
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgePromptConfig
import com.example.model.LinkedCloudFileStatus
import com.example.model.McqQuestion
import com.example.model.MsqScoringPolicy
import com.example.model.PaperCategory
import com.example.model.ParseResult
import com.example.model.PromptPreset
import com.example.model.PromptPresetMode
import com.example.model.QuestionPaper
import com.example.model.QuestionPromptConfig
import com.example.model.RemoteCloudBackupFile
import com.example.model.RestoreMode
import com.example.model.RestorePreview
import com.example.model.SrsRating
import com.example.model.StudyDueSuggestion
import com.example.model.StudyTodoItem
import com.example.model.TodoLinkType
import com.example.model.TodoPriority
import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyFolder
import com.example.model.VocabularyFolderPathHelper
import com.example.model.VocabularyGlossaryDetails
import com.example.model.VocabularyPromptConfig
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.coordinators.AppearancePrefsCoordinator
import com.example.ui.coordinators.ExamPaperExportImportCoordinator
import com.example.ui.coordinators.ExamSessionCoordinator
import com.example.ui.coordinators.FolderHierarchyCoordinator
import com.example.ui.coordinators.KnowledgeStudioCoordinator
import com.example.ui.coordinators.KnowledgeWeakAreaContext
import com.example.ui.coordinators.PaperEditorCoordinator
import com.example.ui.coordinators.PlannerCountdownCoordinator
import com.example.ui.coordinators.PromptPresetCoordinator
import com.example.ui.coordinators.VaultSyncCoordinator
import com.example.ui.coordinators.VocabularyCoordinator
import com.example.ui.screens.FlashcardPromptState
import com.example.ui.screens.KnowledgePromptState
import com.example.ui.screens.PromptBuilderMode
import com.example.ui.screens.QuestionPromptState
import com.example.ui.screens.VocabularyPromptState
import com.example.util.AnswerKeyMatcher
import com.example.util.CategorizationApplyOutcome
import com.example.util.CategorizedAssignmentPreview
import com.example.util.FocusPomodoroController
import com.example.util.InAppCountdownAlert
import com.example.util.MicroFolderConsolidationOutcome
import com.example.util.OmrVisionProcessor
import com.example.util.PomodoroUiState
import com.example.util.PsychometricEngine
import com.example.util.TrustedTimeManager
import com.example.util.UncategorizableDecisionPreview
import com.example.util.VocabularyAuditFinding
import com.example.util.VocabularyImportAnalysis
import com.example.util.VocabularyMergeDecision
import com.example.util.VocabularySmartRouteTargetChoice
import com.example.util.WordOfTheDayUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class KnowledgeEditorDraft(
    val note: StudyNoteEntity? = null,
    val defaultFolderId: String? = null,
    val defaultCourse: String = "",
    val defaultSubject: String = "",
    val defaultLinkedPaperId: Long? = null,
    val prefillTitle: String = "",
    val prefillContent: String = "",
    val defaultCollectionType: KnowledgeCollectionType = KnowledgeCollectionType.ONE_LINERS,
    val defaultFormatRule: KnowledgeFormatRule? = null
)

data class LibraryIndexState(
    val attemptsByPaperId: Map<Long, List<AttemptEntity>> = emptyMap(),
    val completedPaperIds: Set<Long> = emptySet(),
    val inProgressPaperIds: Set<Long> = emptySet(),
    val latestSubmittedAttemptByPaperId: Map<Long, AttemptEntity> = emptyMap(),
    val folderDirectCounts: Map<String, Int> = emptyMap(),
    val folderTotalCounts: Map<String, Int> = emptyMap(),
    val folderCompletedCounts: Map<String, Int> = emptyMap(),
    val folderMonthlyCounts: Map<String, Int> = emptyMap(),
    val folderNotesCounts: Map<String, Int> = emptyMap(),
    val folderLanguages: Map<String, List<String>> = emptyMap(),
    val paperLanguagesById: Map<Long, List<String>> = emptyMap(),
    val suggestedNextPaper: PaperEntity? = null,
    val attemptedPapers: List<PaperEntity> = emptyList(),
    val weakAccuracyPapers: List<PaperEntity> = emptyList(),
    val mockPapers: List<PaperEntity> = emptyList(),
    val pyqPapers: List<PaperEntity> = emptyList()
)

enum class ExamTimerMode {
    COUNTDOWN,
    STOPWATCH
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val paperDao = db.paperDao()
    private val studyNoteDao = db.studyNoteDao()
    private val backupSnapshotDao = db.backupSnapshotDao()
    private val themePreferences = ThemePreferences(application)
    private val appPreferences = ExamSetPreferences(application)
    private val cloudAuthStore = CloudAuthStore(application)

    private val appearancePrefsCoordinator = AppearancePrefsCoordinator(themePreferences, appPreferences)

    val themeMode: StateFlow<ThemeMode> get() = appearancePrefsCoordinator.themeMode
    val colorSchemePreset: StateFlow<ColorSchemePreset> get() = appearancePrefsCoordinator.colorSchemePreset
    val appearanceSettings: StateFlow<AppearanceSettings> get() = appearancePrefsCoordinator.appearanceSettings
    val customizedProfiles: StateFlow<Set<AppearanceProfile>> get() = appearancePrefsCoordinator.customizedProfiles
    val dashboardPreferences: StateFlow<DashboardPreferences> get() = appearancePrefsCoordinator.dashboardPreferences
    val isCardBoxed: StateFlow<Boolean> get() = appearancePrefsCoordinator.isCardBoxed
    val fontScaleMode: StateFlow<AppFontScaleMode> get() = appearancePrefsCoordinator.fontScaleMode
    val fontSizeScale: StateFlow<Float> get() = appearancePrefsCoordinator.fontSizeScale
    val cbtFontScaleStep: StateFlow<Int> get() = appearancePrefsCoordinator.cbtFontScaleStep
    val dismissedFormatTips: StateFlow<Set<String>> get() = appearancePrefsCoordinator.dismissedFormatTips

    val savedPapers: StateFlow<List<PaperEntity>> = paperDao.getAllPapers()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allAttempts: StateFlow<List<AttemptEntity>> = paperDao.getAllAttempts()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val studyNotes: StateFlow<List<StudyNoteEntity>> = studyNoteDao.getAllStudyNotes()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allDailyAnalytics: StateFlow<List<DailyStudyAnalyticsEntity>> = paperDao.getAllDailyAnalytics()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val backupSnapshots: StateFlow<List<BackupSnapshotEntity>> = backupSnapshotDao.getAllSnapshots()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val routeScrollMemory = RouteScrollMemoryStore()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Active Tab & History Stack:
    // 0: Library, 1: Master View, 2: Student Portal, 3: Print & OMR, 4: Exam Tools, 5: AI Prompt, 6: Share, 7: Dictate
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _tabBackStack = MutableStateFlow<List<Int>>(emptyList())
    val tabBackStack: StateFlow<List<Int>> = _tabBackStack.asStateFlow()

    private val promptPresetCoordinator = PromptPresetCoordinator(appPreferences)
    private val vocabularyCoordinator = VocabularyCoordinator(
        application = application,
        scope = viewModelScope,
        db = db,
        appPreferences = appPreferences,
        promptPresetCoordinator = promptPresetCoordinator,
        onStatusMessage = { msg -> _statusMessage.value = msg }
    )
    private val folderCoordinator: FolderHierarchyCoordinator = FolderHierarchyCoordinator(
        scope = viewModelScope,
        paperDao = paperDao,
        appPreferences = appPreferences,
        savedPapersFlow = savedPapers,
        allAttemptsFlow = allAttempts,
        studyNotesFlow = studyNotes,
        activePaperIdProvider = { paperEditorCoordinator.currentPaperEntityId.value },
        currentPaperProvider = { paperEditorCoordinator.currentPaper.value },
        onUpdateCurrentPaper = { updated -> paperEditorCoordinator.updateCurrentPaper(updated) },
        onStatusMessage = { msg -> _statusMessage.value = msg }
    )
    private val knowledgeStudioCoordinator: KnowledgeStudioCoordinator = KnowledgeStudioCoordinator(
        scope = viewModelScope,
        paperDao = paperDao,
        studyNoteDao = studyNoteDao,
        appPreferences = appPreferences,
        routeScrollMemory = routeScrollMemory,
        foldersProvider = { folderCoordinator.folders.value },
        fullFolderPathProvider = folderCoordinator::getFullFolderPath,
        paperExporter = { entity -> paperEditorCoordinator.buildQuestionPaperForExport(entity) },
        weakAreaContextProvider = {
            KnowledgeWeakAreaContext(
                currentPaperEntityId = paperEditorCoordinator.currentPaperEntityId.value,
                currentAttemptId = sessionCoordinator.currentAttemptId.value,
                attempts = sessionCoordinator.attempts.value,
                examConfig = sessionCoordinator.examConfig.value
            )
        },
        onStatusMessage = { msg -> _statusMessage.value = msg },
        onOpenMcqDraftText = { draft ->
            paperEditorCoordinator.openMcqDraftText(draft)
            selectTab(4)
        },
        onNavigateBackFromMcqDraft = {
            if (!navigateBackTab()) {
                selectTab(0, pushHistory = false)
            }
        }
    )
    private val plannerCoordinator: PlannerCountdownCoordinator = PlannerCountdownCoordinator(
        application = application,
        scope = viewModelScope,
        paperDao = paperDao,
        appPreferences = appPreferences,
        studyNotesFlow = studyNotes,
        flashcardSrsFlow = knowledgeStudioCoordinator.flashcardSrsByNote,
        vocabularyDecksFlow = vocabularyCoordinator.vocabularyDecks,
        vocabularySrsFlow = vocabularyCoordinator.vocabularySrsByDeck,
        headwordInboxFlow = vocabularyCoordinator.headwordInbox,
        savedPapersFlow = savedPapers,
        libraryIndexFlow = folderCoordinator.libraryIndex,
        onStatusMessage = { msg -> _statusMessage.value = msg }
    )
    private val sessionCoordinator: ExamSessionCoordinator = ExamSessionCoordinator(
        scope = viewModelScope,
        paperDao = paperDao,
        appPreferences = appPreferences,
        plannerCoordinator = plannerCoordinator,
        savedPapersFlow = savedPapers,
        allAttemptsFlow = allAttempts,
        currentPaperProvider = { paperEditorCoordinator.currentPaper.value },
        currentPaperEntityIdProvider = { paperEditorCoordinator.currentPaperEntityId.value },
        onUpdateCurrentPaper = { updated -> paperEditorCoordinator.updateCurrentPaper(updated) },
        onSchedulePaperAutoSave = { updatedPaper -> paperEditorCoordinator.schedulePaperAutoSave(updatedPaper) },
        onFindMatchingPaperForScannedSheet = { b, c, r ->
            exportImportCoordinator.findMatchingPaperForScannedSheet(b, c, r)
        },
        onLoadSavedPaper = { entity, onComplete -> loadSavedPaper(entity, onComplete) },
        onSelectTab = { idx -> _selectedTab.value = idx },
        onStatusMessage = { msg -> _statusMessage.value = msg }
    )
    private val exportImportCoordinator: ExamPaperExportImportCoordinator = ExamPaperExportImportCoordinator(
        application = application,
        scope = viewModelScope,
        paperDao = paperDao,
        appPreferences = appPreferences,
        folderCoordinator = folderCoordinator,
        savedPapersFlow = savedPapers,
        allAttemptsFlow = allAttempts,
        currentPaperProvider = { paperEditorCoordinator.currentPaper.value },
        currentPaperEntityIdProvider = { paperEditorCoordinator.currentPaperEntityId.value },
        paperExporter = { entity -> paperEditorCoordinator.buildQuestionPaperForExport(entity) },
        onActivateImportedPaper = { activePaper, insertedId ->
            paperEditorCoordinator.activateImportedPaper(activePaper, insertedId)
        },
        onParseAndSetPaper = { text, customTitle, customSubject, customTopic, customSetNumber, customRollNumber, customBookletNumber, customFolderId, customDurationMinutes, customPositiveMarks, customNegativeMarks, customUnattendedMarks, customManualCategory, customMsqScoringPolicy ->
            parseAndSetPaper(
                text = text,
                customTitle = customTitle,
                customSubject = customSubject,
                customTopic = customTopic,
                customSetNumber = customSetNumber,
                customRollNumber = customRollNumber,
                customBookletNumber = customBookletNumber,
                customFolderId = customFolderId,
                customDurationMinutes = customDurationMinutes,
                customPositiveMarks = customPositiveMarks,
                customNegativeMarks = customNegativeMarks,
                customUnattendedMarks = customUnattendedMarks,
                customManualCategory = customManualCategory,
                customMsqScoringPolicy = customMsqScoringPolicy
            )
        },
        onStatusMessage = { msg -> _statusMessage.value = msg }
    )
    private val paperEditorCoordinator: PaperEditorCoordinator = PaperEditorCoordinator(
        scope = viewModelScope,
        paperDao = paperDao,
        appPreferences = appPreferences,
        savedPapersFlow = savedPapers,
        foldersProvider = { folderCoordinator.folders.value },
        findFolderByPath = folderCoordinator::findFolderByPath,
        resolveOrCreateFolderPath = { path -> folderCoordinator.resolveOrCreateFolderPath(path) },
        getFullFolderPath = folderCoordinator::getFullFolderPath,
        syncLinkedKnowledgeSetTitles = knowledgeStudioCoordinator::syncLinkedKnowledgeSetTitles,
        examConfigProvider = { sessionCoordinator.examConfig.value },
        applyMetadataToExamConfig = sessionCoordinator::applyMetadataToExamConfig,
        recalculateAttemptsForPaper = sessionCoordinator::recalculateAttemptsForPaper,
        resetSessionOnParseAndSet = sessionCoordinator::resetSessionOnParseAndSet,
        applyPreLoadDuration = sessionCoordinator::applyPreLoadDuration,
        applyLoadedPaperSession = sessionCoordinator::applyLoadedPaperSession,
        loadAttemptHistory = sessionCoordinator::loadAttemptHistory,
        clearSessionOnPaperClear = sessionCoordinator::clearSessionOnPaperClear,
        migrateVocabularyOnStartup = vocabularyCoordinator::migrateAndLoadFromRoomOnStartup,
        onRestoreSelectedTab = { tab -> _selectedTab.value = tab },
        onSelectMasterViewTab = { _selectedTab.value = 1 },
        onNavigateAfterClosePaper = {
            if (_selectedTab.value in listOf(1, 2, 3)) {
                if (!navigateBackTab()) {
                    selectTab(0, pushHistory = false)
                }
            }
        },
        onStatusMessage = { msg -> _statusMessage.value = msg }
    )
    private val vaultSyncCoordinator: VaultSyncCoordinator = VaultSyncCoordinator(
        application = application,
        scope = viewModelScope,
        db = db,
        paperDao = paperDao,
        backupSnapshotDao = backupSnapshotDao,
        appPreferences = appPreferences,
        themePreferences = themePreferences,
        cloudAuthStore = cloudAuthStore,
        paperExporter = { entity -> paperEditorCoordinator.buildQuestionPaperForExport(entity) },
        onStatusMessage = { msg -> _statusMessage.value = msg },
        onApplyRestoredUiState = { data ->
            folderCoordinator.applyRestoredFolders(
                refreshedFolders = data.refreshedFolders,
                refreshedActiveFolderId = data.refreshedActiveFolderId
            )
            promptPresetCoordinator.reloadFromPreferences()
            promptPresetCoordinator.applyDraftsFromPreferences()
            vocabularyCoordinator.applyRestoredSnapshot(
                decks = data.refreshedVocabDecks,
                folders = data.refreshedVocabFolders,
                links = data.refreshedVocabLinks,
                srsByDeck = data.refreshedVocabSrs,
                preferredVariant = data.refreshedVariant,
                reminderEnabled = data.refreshedReminder
            )
            knowledgeStudioCoordinator.setFlashcardSrsByNote(data.refreshedFlashcardSrs)
            appearancePrefsCoordinator.reloadAfterVaultRestore(data.refreshedDismissedTips)
            plannerCoordinator.reloadPreferencesAfterRestore()
            sessionCoordinator.applyRestoredShuffleOption(data.refreshedShuffle)
        },
        onPromptPresetsImported = {
            promptPresetCoordinator.reloadFromPreferences()
            promptPresetCoordinator.applyDraftsFromPreferences()
        }
    )

    val rawInputText: StateFlow<String> get() = paperEditorCoordinator.rawInputText
    val currentPaper: StateFlow<QuestionPaper?> get() = paperEditorCoordinator.currentPaper
    val currentPaperEntityId: StateFlow<Long?> get() = paperEditorCoordinator.currentPaperEntityId
    val parseResult: StateFlow<ParseResult?> get() = paperEditorCoordinator.parseResult
    val isLoadingPaper: StateFlow<Boolean> get() = paperEditorCoordinator.isLoadingPaper
    val autoSaveStatus: StateFlow<AutoSaveStatus> get() = paperEditorCoordinator.autoSaveStatus
    val lastSavedTime: StateFlow<String> get() = paperEditorCoordinator.lastSavedTime
    val lastOpenedPaper: StateFlow<PaperEntity?> get() = paperEditorCoordinator.lastOpenedPaper

    val backupOpState: StateFlow<BackupOperationState> get() = vaultSyncCoordinator.backupOpState
    val restorePreview: StateFlow<RestorePreview?> get() = vaultSyncCoordinator.restorePreview
    val driveStatus: StateFlow<CloudAccountStatus> get() = vaultSyncCoordinator.driveStatus
    val oneDriveStatus: StateFlow<CloudAccountStatus> get() = vaultSyncCoordinator.oneDriveStatus
    val linkedCloudFileStatus: StateFlow<LinkedCloudFileStatus> get() = vaultSyncCoordinator.linkedCloudFileStatus
    val isNetworkTimeSynced: StateFlow<Boolean> = TrustedTimeManager.isNetworkTimeSynced
    val remoteCloudBackups: StateFlow<List<RemoteCloudBackupFile>> get() = vaultSyncCoordinator.remoteCloudBackups
    val autoBackupSchedule: StateFlow<AutoBackupSchedule> get() = vaultSyncCoordinator.autoBackupSchedule

    var promptBuilderMode: PromptBuilderMode
        get() = promptPresetCoordinator.promptBuilderMode
        set(value) { promptPresetCoordinator.promptBuilderMode = value }

    val promptPresets: StateFlow<List<PromptPreset>> get() = promptPresetCoordinator.promptPresets

    var activeQuestionPresetId: String?
        get() = promptPresetCoordinator.activeQuestionPresetId
        set(value) { promptPresetCoordinator.activeQuestionPresetId = value }
    var activeKnowledgePresetId: String?
        get() = promptPresetCoordinator.activeKnowledgePresetId
        set(value) { promptPresetCoordinator.activeKnowledgePresetId = value }
    var activeFlashcardPresetId: String?
        get() = promptPresetCoordinator.activeFlashcardPresetId
        set(value) { promptPresetCoordinator.activeFlashcardPresetId = value }
    var activeVocabularyPresetId: String?
        get() = promptPresetCoordinator.activeVocabularyPresetId
        set(value) { promptPresetCoordinator.activeVocabularyPresetId = value }

    val questionPromptState: QuestionPromptState get() = promptPresetCoordinator.questionPromptState
    val knowledgePromptState: KnowledgePromptState get() = promptPresetCoordinator.knowledgePromptState
    val flashcardPromptState: FlashcardPromptState get() = promptPresetCoordinator.flashcardPromptState
    val vocabularyPromptState: VocabularyPromptState get() = promptPresetCoordinator.vocabularyPromptState

    val vocabularyDecks: StateFlow<List<VocabularyDeck>> get() = vocabularyCoordinator.vocabularyDecks
    val vocabularyFolders: StateFlow<List<VocabularyFolder>> get() = vocabularyCoordinator.vocabularyFolders
    val vocabularyEntryFolderLinks: StateFlow<List<com.example.model.VocabularyEntryFolderLink>> get() = vocabularyCoordinator.vocabularyEntryFolderLinks
    val vocabularySrsByDeck: StateFlow<Map<String, Map<String, FlashcardSrsState>>> get() = vocabularyCoordinator.vocabularySrsByDeck
    val vocabCategorizationExclusions: StateFlow<List<VocabularyCategorizationExclusion>> get() = vocabularyCoordinator.vocabCategorizationExclusions
    val approvedCategorizationRecheckIds: StateFlow<Set<String>> get() = vocabularyCoordinator.approvedCategorizationRecheckIds
    val preferredEnglishVariant: StateFlow<String> get() = vocabularyCoordinator.preferredEnglishVariant
    val vocabularyReminderEnabled: StateFlow<Boolean> get() = vocabularyCoordinator.vocabularyReminderEnabled
    val headwordInbox: StateFlow<List<HeadwordQueueItem>> get() = vocabularyCoordinator.headwordInbox
    val dismissedWordKeys: StateFlow<Set<String>> get() = vocabularyCoordinator.dismissedWordKeys
    val wordOfTheDayState: StateFlow<WordOfTheDayUiState> get() = vocabularyCoordinator.wordOfTheDayState
    val recentVocabLookupsByLang: StateFlow<Map<String, List<com.example.util.RecentVocabularyLookupItem>>>
        get() = vocabularyCoordinator.recentVocabLookupsByLang

    var showVocabularyHub by mutableStateOf(false)
        private set
    var vocabularyHubInitialLanguage by mutableStateOf<String?>(null)
        private set
    var showAppGuide by mutableStateOf(false)
        private set
    var showStudyPlanner by mutableStateOf(false)
        private set
    var showHeadwordInboxOverlay by mutableStateOf(false)
        private set
    var headwordInboxInitialLanguage by mutableStateOf<String?>(null)
        private set
    var showBrainLab by mutableStateOf(false)
        private set
    var brainLabInitialActivity by mutableStateOf<com.example.model.BrainLabActivity?>(null)
        private set
    var showVoicePractice by mutableStateOf(false)
        private set

    fun openVocabularyHub(languageFilter: String? = null) {
        val cleanLang = languageFilter?.trim()?.ifBlank { null }?.takeUnless { it.equals("All", ignoreCase = true) }
        if (cleanLang != null) {
            routeScrollMemory.markForward("vocab:lang:$cleanLang")
        } else {
            routeScrollMemory.markForward("vocab:root")
        }
        vocabularyHubInitialLanguage = cleanLang
        showVocabularyHub = true
        loadWordOfTheDayForLanguage(cleanLang, cycleNext = false)
    }

    fun closeVocabularyHub() { showVocabularyHub = false }
    fun openAppGuide() { showAppGuide = true }
    fun closeAppGuide() { showAppGuide = false }
    fun openStudyPlanner() {
        focusPomodoroController.refreshDndAccessStatus()
        showStudyPlanner = true
    }
    fun closeStudyPlanner() { showStudyPlanner = false }
    fun openHeadwordInboxOverlay(languageFilter: String? = null) {
        headwordInboxInitialLanguage = languageFilter?.trim()?.ifBlank { null }
        showHeadwordInboxOverlay = true
    }
    fun closeHeadwordInboxOverlay() { showHeadwordInboxOverlay = false }
    fun openBrainLab(initialActivity: com.example.model.BrainLabActivity? = null) {
        brainLabInitialActivity = initialActivity
        showBrainLab = true
    }
    fun closeBrainLab() {
        showBrainLab = false
        brainLabInitialActivity = null
    }
    fun openVoicePractice() {
        showVoicePractice = false
        selectTab(7)
    }
    fun closeVoicePractice() { showVoicePractice = false }

    fun setVocabularyReminderEnabled(enabled: Boolean) =
        vocabularyCoordinator.setVocabularyReminderEnabled(enabled)

    fun onAppResumed() {
        TrustedTimeManager.syncWithNetworkAsync(viewModelScope)
        vocabularyCoordinator.refreshActiveWordOfTheDay()
        plannerCoordinator.onAppResumed()
        syncExamTickerWithClock()
    }

    fun setPreferredEnglishVariant(variant: String) = vocabularyCoordinator.setPreferredEnglishVariant(variant)
    fun loadWordOfTheDayForLanguage(language: String?, cycleNext: Boolean = false) =
        vocabularyCoordinator.loadWordOfTheDayForLanguage(language, cycleNext)
    fun recordRecentVocabularyLookup(language: String, deckId: String, entry: VocabularyEntry) =
        vocabularyCoordinator.recordRecentVocabularyLookup(language, deckId, entry)
    fun clearRecentVocabularyLookups(language: String) =
        vocabularyCoordinator.clearRecentVocabularyLookups(language)
    private fun refreshActiveWordOfTheDay() = vocabularyCoordinator.refreshActiveWordOfTheDay()
    fun existingVocabularyWordsForLanguage(language: String): List<String> =
        vocabularyCoordinator.existingVocabularyWordsForLanguage(language)
    fun existingVocabularyAndQueuedWordsForLanguage(language: String): List<String> =
        vocabularyCoordinator.existingVocabularyAndQueuedWordsForLanguage(language)
    fun existingVocabularyAndQueuedWords(language: String, levelCode: String, customLevelLabel: String = ""): List<String> =
        vocabularyCoordinator.existingVocabularyAndQueuedWords(language, levelCode, customLevelLabel)

    fun commitVocabularyImport(
        targetDeckId: String?,
        title: String,
        language: String,
        translationLanguage: String,
        levelCode: String,
        customLevelLabel: String,
        domain: String,
        analysis: VocabularyImportAnalysis,
        decisions: Map<String, VocabularyMergeDecision>,
        languageVariant: String = ""
    ): VocabularyDeck = vocabularyCoordinator.commitVocabularyImport(
        targetDeckId = targetDeckId, title = title, language = language,
        translationLanguage = translationLanguage, levelCode = levelCode,
        customLevelLabel = customLevelLabel, domain = domain, analysis = analysis,
        decisions = decisions, languageVariant = languageVariant
    )

    fun commitSmartRoutedVocabularyImport(
        targets: List<VocabularySmartRouteTargetChoice>,
        entryBucketById: Map<String, String>,
        analysis: VocabularyImportAnalysis,
        decisions: Map<String, VocabularyMergeDecision>
    ): List<VocabularyDeck> = vocabularyCoordinator.commitSmartRoutedVocabularyImport(targets, entryBucketById, analysis, decisions)

    fun renameVocabularyDeck(
        deckId: String,
        newTitle: String,
        language: String,
        translationLanguage: String,
        levelCode: String,
        customLevelLabel: String,
        languageVariant: String = ""
    ) = vocabularyCoordinator.renameVocabularyDeck(deckId, newTitle, language, translationLanguage, levelCode, customLevelLabel, languageVariant)

    fun deleteVocabularyDeck(deckId: String) = vocabularyCoordinator.deleteVocabularyDeck(deckId)
    fun toggleVocabularyEntryBookmark(deckId: String, entryId: String) = vocabularyCoordinator.toggleVocabularyEntryBookmark(deckId, entryId)
    fun deleteVocabularyEntry(deckId: String, entryId: String) = vocabularyCoordinator.deleteVocabularyEntry(deckId, entryId)
    fun rateVocabularyEntry(deckId: String, entryId: String, rating: SrsRating) = vocabularyCoordinator.rateVocabularyEntry(deckId, entryId, rating)
    fun resetVocabularyDeckSrs(deckId: String) = vocabularyCoordinator.resetVocabularyDeckSrs(deckId)
    fun resetVocabularyLevelSrs(language: String, levelCode: String, customLevelLabel: String = "") =
        vocabularyCoordinator.resetVocabularyLevelSrs(language, levelCode, customLevelLabel)
    fun deleteVocabularyLevelFolder(language: String, levelCode: String, customLevelLabel: String = "") =
        vocabularyCoordinator.deleteVocabularyLevelFolder(language, levelCode, customLevelLabel)
    fun upsertVocabularyFolderPath(language: String, rawPath: String, description: String = "", parentFolderId: String? = null): VocabularyFolder? =
        vocabularyCoordinator.upsertVocabularyFolderPath(language, rawPath, description, parentFolderId)
    fun renameVocabularyFolder(folderId: String, newName: String, description: String = "") =
        vocabularyCoordinator.renameVocabularyFolder(folderId, newName, description)
    fun deleteVocabularyFolder(folderId: String) = vocabularyCoordinator.deleteVocabularyFolder(folderId)
    fun unlinkVocabularyEntryFromFolder(entryId: String, folderId: String) =
        vocabularyCoordinator.unlinkVocabularyEntryFromFolder(entryId, folderId)
    fun assignVocabularyEntryFoldersAndGlossary(
        deckId: String,
        entryId: String,
        selectedFolderIds: List<String>,
        folderNotesByFolderId: Map<String, String>,
        glossaryDetails: VocabularyGlossaryDetails
    ) = vocabularyCoordinator.assignVocabularyEntryFoldersAndGlossary(deckId, entryId, selectedFolderIds, folderNotesByFolderId, glossaryDetails)
    fun unlockCategorizationRecheck(entryIds: Set<String>) = vocabularyCoordinator.unlockCategorizationRecheck(entryIds)
    fun consumeCategorizationRecheck(entryIds: Set<String> = emptySet()) = vocabularyCoordinator.consumeCategorizationRecheck(entryIds)
    fun applyVocabularyCategorizationPlan(
        language: String,
        acceptedAssignments: List<CategorizedAssignmentPreview>,
        acceptedDiscards: List<UncategorizableDecisionPreview>,
        subcategorizeParentFolderId: String? = null
    ): CategorizationApplyOutcome = vocabularyCoordinator.applyVocabularyCategorizationPlan(language, acceptedAssignments, acceptedDiscards, subcategorizeParentFolderId)
    fun consolidateSmallVocabularySubfolders(language: String, minWords: Int = VocabularyFolderPathHelper.MIN_SUBFOLDER_WORDS_THRESHOLD): MicroFolderConsolidationOutcome =
        vocabularyCoordinator.consolidateSmallVocabularySubfolders(language, minWords)
    fun removeVocabularyEntryTag(deckId: String, entryId: String, tag: String) = vocabularyCoordinator.removeVocabularyEntryTag(deckId, entryId, tag)
    fun removeCategorizationExclusion(exclusionId: String) = vocabularyCoordinator.removeCategorizationExclusion(exclusionId)
    fun clearLanguageCategorizationExclusions(language: String) = vocabularyCoordinator.clearLanguageCategorizationExclusions(language)
    fun resetVocabularyLanguageSrs(language: String) = vocabularyCoordinator.resetVocabularyLanguageSrs(language)
    fun applyVocabularyAuditFixes(deckId: String, findings: List<VocabularyAuditFinding>) =
        vocabularyCoordinator.applyVocabularyAuditFixes(deckId, findings)
    fun applyMixedVocabularyAuditFixes(originDeckIdByEntryId: Map<String, String>, findings: List<VocabularyAuditFinding>) =
        vocabularyCoordinator.applyMixedVocabularyAuditFixes(originDeckIdByEntryId, findings)
    fun importHeadwordsJson(rawJson: String, defaultLanguage: String = "English", requiredLevelCode: String? = null, requiredCustomLevelLabel: String = ""): HeadwordFilterResult =
        vocabularyCoordinator.importHeadwordsJson(rawJson, defaultLanguage, requiredLevelCode, requiredCustomLevelLabel)
    fun addQuickHeadwordsToInbox(rawInput: String, defaultLanguage: String = "English", defaultLevelCode: String = "B2"): HeadwordFilterResult =
        vocabularyCoordinator.addQuickHeadwordsToInbox(rawInput, defaultLanguage, defaultLevelCode)
    fun dismissHeadword(queueItemId: String) = vocabularyCoordinator.dismissHeadword(queueItemId)
    fun removeHeadwordFromInbox(queueItemId: String) = vocabularyCoordinator.removeHeadwordFromInbox(queueItemId)
    fun clearHeadwordInbox() = vocabularyCoordinator.clearHeadwordInbox()
    fun generateEnrichmentPromptForBatch(
        language: String,
        maxCount: Int = 15,
        translationLanguage: String = vocabularyPromptState.translationLanguage,
        levelCodeFilter: String? = null,
        categoryFilter: String? = null
    ): String = vocabularyCoordinator.generateEnrichmentPromptForBatch(language, maxCount, translationLanguage, levelCodeFilter, categoryFilter)
    fun importEnrichedStage2CardsFromInbox(rawInput: String, defaultLanguage: String = "English"): Int =
        vocabularyCoordinator.importEnrichedStage2CardsFromInbox(rawInput, defaultLanguage)
    fun promoteEnrichedEntryToDeck(entry: VocabularyEntry, queueItemId: String? = null) =
        vocabularyCoordinator.promoteEnrichedEntryToDeck(entry, queueItemId)

    fun getActivePromptPreset(mode: PromptPresetMode): PromptPreset? = promptPresetCoordinator.getActivePromptPreset(mode)
    fun setActivePromptPresetId(mode: PromptPresetMode, presetId: String?) = promptPresetCoordinator.setActivePromptPresetId(mode, presetId)
    fun persistPromptDraft(mode: PromptPresetMode) = promptPresetCoordinator.persistPromptDraft(mode)
    fun selectPromptPreset(preset: PromptPreset, applyToMainBuilder: Boolean = true) = promptPresetCoordinator.selectPromptPreset(preset, applyToMainBuilder)
    fun saveNewPromptPreset(
        mode: PromptPresetMode,
        rawName: String,
        questionConfig: QuestionPromptConfig? = null,
        knowledgeConfig: KnowledgePromptConfig? = null,
        flashcardConfig: FlashcardPromptConfig? = null,
        vocabularyConfig: VocabularyPromptConfig? = null
    ): PromptPreset = promptPresetCoordinator.saveNewPromptPreset(mode, rawName, questionConfig, knowledgeConfig, flashcardConfig, vocabularyConfig)
    fun updatePromptPreset(
        presetId: String,
        newName: String? = null,
        questionConfig: QuestionPromptConfig? = null,
        knowledgeConfig: KnowledgePromptConfig? = null,
        flashcardConfig: FlashcardPromptConfig? = null,
        vocabularyConfig: VocabularyPromptConfig? = null
    ) = promptPresetCoordinator.updatePromptPreset(presetId, newName, questionConfig, knowledgeConfig, flashcardConfig, vocabularyConfig)
    fun renamePromptPreset(presetId: String, newName: String) = promptPresetCoordinator.renamePromptPreset(presetId, newName)
    fun duplicatePromptPreset(presetId: String): PromptPreset? = promptPresetCoordinator.duplicatePromptPreset(presetId)
    fun togglePinPromptPreset(presetId: String) = promptPresetCoordinator.togglePinPromptPreset(presetId)
    fun deletePromptPreset(presetId: String) = promptPresetCoordinator.deletePromptPreset(presetId)
    fun clearPromptModeState(mode: PromptPresetMode) = promptPresetCoordinator.clearPromptModeState(mode)

    val flashcardSrsByNote: StateFlow<Map<Long, Map<Int, FlashcardSrsState>>> get() = knowledgeStudioCoordinator.flashcardSrsByNote
    val knowledgeEditorDraft: StateFlow<KnowledgeEditorDraft?> get() = knowledgeStudioCoordinator.knowledgeEditorDraft
    val activeKnowledgeReaderNoteId: StateFlow<Long?> get() = knowledgeStudioCoordinator.activeKnowledgeReaderNoteId
    val showRootKnowledgeLibrary: StateFlow<Boolean> get() = knowledgeStudioCoordinator.showRootKnowledgeLibrary
    val selectedKnowledgeCourse: StateFlow<String?> get() = knowledgeStudioCoordinator.selectedKnowledgeCourse
    val selectedKnowledgeSubject: StateFlow<String?> get() = knowledgeStudioCoordinator.selectedKnowledgeSubject
    val knowledgeCoursesMap: StateFlow<Map<String, List<String>>> get() = knowledgeStudioCoordinator.knowledgeCoursesMap
    val pendingKnowledgeReturnNoteId: StateFlow<Long?> get() = knowledgeStudioCoordinator.pendingKnowledgeReturnNoteId

    private val _isEditMetadataOverlayOpen = MutableStateFlow(false)
    val isEditMetadataOverlayOpen: StateFlow<Boolean> = _isEditMetadataOverlayOpen.asStateFlow()
    private val _editMetadataEnterQuestionEditAction = MutableStateFlow<(() -> Unit)?>(null)
    val editMetadataEnterQuestionEditAction: StateFlow<(() -> Unit)?> = _editMetadataEnterQuestionEditAction.asStateFlow()
    private val _isAddQuestionOverlayOpen = MutableStateFlow(false)
    val isAddQuestionOverlayOpen: StateFlow<Boolean> = _isAddQuestionOverlayOpen.asStateFlow()

    val todayStudyAnalytics: StateFlow<DailyStudyAnalyticsEntity?> get() = plannerCoordinator.todayStudyAnalytics
    val todayTestSeconds: StateFlow<Long> get() = plannerCoordinator.todayTestSeconds
    val dailyGoalMinutes: StateFlow<Int> get() = plannerCoordinator.dailyGoalMinutes

    val folders: StateFlow<List<FolderItem>> get() = folderCoordinator.folders
    val lastActiveFolderId: StateFlow<String> get() = folderCoordinator.lastActiveFolderId
    val libraryIndex: StateFlow<LibraryIndexState> get() = folderCoordinator.libraryIndex

    fun setLastActiveFolderId(folderId: String) = folderCoordinator.setLastActiveFolderId(folderId)

    val currentAttemptId: StateFlow<Long?> get() = sessionCoordinator.currentAttemptId
    val attempts: StateFlow<List<AttemptEntity>> get() = sessionCoordinator.attempts
    val studentAnswers: StateFlow<Map<Int, String>> get() = sessionCoordinator.studentAnswers
    val timeSpentSeconds: StateFlow<Long> get() = sessionCoordinator.timeSpentSeconds
    val timerMode: StateFlow<ExamTimerMode> get() = sessionCoordinator.timerMode
    val customTimeLimitMinutes: StateFlow<Int> get() = sessionCoordinator.customTimeLimitMinutes
    val timeRemainingSeconds: StateFlow<Long> get() = sessionCoordinator.timeRemainingSeconds
    val currentQuestionTimes: StateFlow<Map<Int, Long>> get() = sessionCoordinator.currentQuestionTimes
    val isExamSubmitted: StateFlow<Boolean> get() = sessionCoordinator.isExamSubmitted
    val shuffleOptions: StateFlow<Boolean> get() = sessionCoordinator.shuffleOptions
    val examSessionSeed: StateFlow<Long> get() = sessionCoordinator.examSessionSeed
    val submittedAnswers: StateFlow<Map<Int, String>> get() = sessionCoordinator.submittedAnswers
    val submittedStats: StateFlow<TestStats?> get() = sessionCoordinator.submittedStats
    val incorrectQuestionLog: StateFlow<Set<Int>> get() = sessionCoordinator.incorrectQuestionLog
    val unattendedQuestionLog: StateFlow<Set<Int>> get() = sessionCoordinator.unattendedQuestionLog
    val isExamStarted: StateFlow<Boolean> get() = sessionCoordinator.isExamStarted
    val retryQuestionNumbers: StateFlow<List<Int>?> get() = sessionCoordinator.retryQuestionNumbers
    val examConfig: StateFlow<ExamConfig> get() = sessionCoordinator.examConfig

    val brainLabStats: StateFlow<com.example.model.BrainLabStats> get() = plannerCoordinator.brainLabStats
    val brainLabSettings: StateFlow<com.example.model.BrainLabSettings> get() = plannerCoordinator.brainLabSettings
    val examCountdowns: StateFlow<List<ExamCountdownTarget>> get() = plannerCoordinator.examCountdowns
    val countdownNowMillis: StateFlow<Long> get() = plannerCoordinator.countdownNowMillis
    val defaultCountdownAlertMinutes: StateFlow<Int> get() = plannerCoordinator.defaultCountdownAlertMinutes
    val activeInAppCountdownAlert: StateFlow<InAppCountdownAlert?> get() = plannerCoordinator.activeInAppCountdownAlert
    val studyTodos: StateFlow<List<StudyTodoItem>> get() = plannerCoordinator.studyTodos
    val focusPomodoroController: FocusPomodoroController get() = plannerCoordinator.focusPomodoroController
    val pomodoroState: StateFlow<PomodoroUiState> get() = plannerCoordinator.pomodoroState
    val studyDueSuggestions: StateFlow<List<StudyDueSuggestion>> get() = plannerCoordinator.studyDueSuggestions

    init {
        paperEditorCoordinator.restoreAutosavedState()
        paperEditorCoordinator.backfillLegacyPaperNumbers()
        TrustedTimeManager.registerNetworkObserver(application)
        TrustedTimeManager.syncWithNetworkAsync(viewModelScope)
        viewModelScope.launch {
            var wasSynced = TrustedTimeManager.isNetworkTimeSynced.value
            TrustedTimeManager.isNetworkTimeSynced.collect { synced ->
                if (synced && !wasSynced) {
                    refreshActiveWordOfTheDay()
                    plannerCoordinator.onNetworkTimeSynced()
                }
                wasSynced = synced
            }
        }
        plannerCoordinator.startAlertMonitor()
    }

    override fun onCleared() {
        super.onCleared()
        plannerCoordinator.onCleared()
    }

    suspend fun getParsedQuestionPaper(entity: PaperEntity): QuestionPaper =
        paperEditorCoordinator.getParsedQuestionPaper(entity)

    fun parsePaperForVoicePractice(entity: PaperEntity): QuestionPaper =
        paperEditorCoordinator.parsePaperForVoicePractice(entity)

    fun setFontScaleMode(mode: AppFontScaleMode) = appearancePrefsCoordinator.setFontScaleMode(mode)
    fun setFontSizeScale(scale: Float) = appearancePrefsCoordinator.setFontSizeScale(scale)
    fun setCbtFontScaleStep(step: Int) = appearancePrefsCoordinator.setCbtFontScaleStep(step)
    fun isFormatTipDismissed(tipId: String): Boolean = appearancePrefsCoordinator.isFormatTipDismissed(tipId)
    fun dismissFormatTip(tipId: String) = appearancePrefsCoordinator.dismissFormatTip(tipId)

    fun updateBrainLabSettings(transform: (com.example.model.BrainLabSettings) -> com.example.model.BrainLabSettings) =
        plannerCoordinator.updateBrainLabSettings(transform)
    fun updateBrainLabStats(transform: (com.example.model.BrainLabStats) -> com.example.model.BrainLabStats) =
        plannerCoordinator.updateBrainLabStats(transform)
    fun recordBrainLabActiveSeconds(activity: com.example.model.BrainLabActivity, seconds: Long) =
        plannerCoordinator.recordBrainLabActiveSeconds(activity, seconds)
    fun setDefaultCountdownAlertMinutes(minutes: Int) = plannerCoordinator.setDefaultCountdownAlertMinutes(minutes)
    fun dismissInAppCountdownAlert() = plannerCoordinator.dismissInAppCountdownAlert()
    fun snoozeInAppCountdownAlert(alert: InAppCountdownAlert, snoozeMinutes: Int = 10) =
        plannerCoordinator.snoozeInAppCountdownAlert(alert, snoozeMinutes)
    fun testCountdownAlert(title: String, message: String, leadMinutes: Int, vibrate: Boolean, sound: Boolean): String =
        plannerCoordinator.testCountdownAlert(title, message, leadMinutes, vibrate, sound)
    fun addOrUpdateExamCountdown(
        id: String? = null, title: String, targetDateStr: String, subject: String = "",
        colorHex: String = "#0D9488", isPinned: Boolean = true, targetTimeStr: String = "",
        timezoneMode: String = "LOCAL", alertEnabled: Boolean = true,
        alertLeadMinutes: Int = defaultCountdownAlertMinutes.value, alertMessage: String = "",
        vibrateOnAlert: Boolean = true, alertSoundEnabled: Boolean = true, alertAtZero: Boolean = true
    ): Boolean = plannerCoordinator.addOrUpdateExamCountdown(
        id, title, targetDateStr, subject, colorHex, isPinned, targetTimeStr, timezoneMode,
        alertEnabled, alertLeadMinutes, alertMessage, vibrateOnAlert, alertSoundEnabled, alertAtZero
    )
    fun deleteExamCountdown(id: String) = plannerCoordinator.deleteExamCountdown(id)
    fun togglePinExamCountdown(id: String) = plannerCoordinator.togglePinExamCountdown(id)
    fun addStudyTodo(
        title: String, priority: TodoPriority = TodoPriority.MEDIUM, dueDateStr: String = "",
        targetPomodoros: Int = 1, linkedType: TodoLinkType = TodoLinkType.NONE,
        linkedPaperId: Long? = null, linkedNoteId: Long? = null,
        linkedDeckLanguage: String = "", linkedLabel: String = ""
    ): Boolean = plannerCoordinator.addStudyTodo(title, priority, dueDateStr, targetPomodoros, linkedType, linkedPaperId, linkedNoteId, linkedDeckLanguage, linkedLabel)
    fun toggleTodoCompleted(id: String) = plannerCoordinator.toggleTodoCompleted(id)
    fun deleteTodoItem(id: String) = plannerCoordinator.deleteTodoItem(id)
    fun incrementTodoPomodoro(id: String) = plannerCoordinator.incrementTodoPomodoro(id)
    fun startFocusForTodo(item: StudyTodoItem) = plannerCoordinator.startFocusForTodo(item)

    fun onRawInputChanged(text: String) = paperEditorCoordinator.onRawInputChanged(text)
    fun normalizeQuestionText(text: String): String = paperEditorCoordinator.normalizeQuestionText(text)
    fun findDuplicateQuestionNumber(questionText: String): Int? = paperEditorCoordinator.findDuplicateQuestionNumber(questionText)
    fun addCustomQuestion(
        questionText: String, optionA: String, optionB: String, optionC: String, optionD: String,
        correctAnswer: String?, explanation: String?, questionType: String = "Direct Fact",
        diagramUrl: String? = null, diagramLabel: String? = null, formula: String? = null,
        allowDuplicate: Boolean = false, optionE: String = ""
    ): Pair<Boolean, Int> = paperEditorCoordinator.addCustomQuestion(
        questionText, optionA, optionB, optionC, optionD, correctAnswer, explanation,
        questionType, diagramUrl, diagramLabel, formula, allowDuplicate, optionE
    )
    fun appendQuestionsFromRawText(rawText: String): Pair<Int, Int> = paperEditorCoordinator.appendQuestionsFromRawText(rawText)
    fun updateQuestion(updatedQ: McqQuestion) = paperEditorCoordinator.updateQuestion(updatedQ)
    fun batchUpdateKeysAndExplanations(fixes: List<Pair<Int, Pair<String, String>>>) = paperEditorCoordinator.batchUpdateKeysAndExplanations(fixes)
    fun bulkMergeAnswersAndExplanations(rawText: String): Pair<Int, Int> = paperEditorCoordinator.bulkMergeAnswersAndExplanations(rawText)
    fun deleteQuestion(qNum: Int) = paperEditorCoordinator.deleteQuestion(qNum)
    fun duplicateQuestion(q: McqQuestion) = paperEditorCoordinator.duplicateQuestion(q)
    fun moveQuestion(fromIndex: Int, directionUp: Boolean) = paperEditorCoordinator.moveQuestion(fromIndex, directionUp)
    fun restorePaperQuestions(restoredQuestions: List<McqQuestion>) = paperEditorCoordinator.restorePaperQuestions(restoredQuestions)
    fun saveAllPaperQuestions(savedQuestions: List<McqQuestion>) = paperEditorCoordinator.saveAllPaperQuestions(savedQuestions)
    fun addNewQuestion() = paperEditorCoordinator.addNewQuestion()
    fun updatePaperMetadata(
        title: String, subject: String, topic: String, setNumber: String,
        rollNumber: String? = null, bookletNumber: String? = null, durationMinutes: Int? = null,
        positiveMarks: Double? = null, negativeMarks: Double? = null, unattendedMarks: Double? = null,
        manualCategory: String? = null, msqScoringPolicy: MsqScoringPolicy? = null
    ) = paperEditorCoordinator.updatePaperMetadata(
        title, subject, topic, setNumber, rollNumber, bookletNumber, durationMinutes,
        positiveMarks, negativeMarks, unattendedMarks, manualCategory, msqScoringPolicy
    )

    fun parseAndSetPaper(
        text: String, customTitle: String? = null, customSubject: String? = null, customTopic: String? = null,
        customSetNumber: String? = null, customRollNumber: String? = null, customBookletNumber: String? = null,
        customFolderId: String? = null, customDurationMinutes: Int? = null, customPositiveMarks: Double? = null,
        customNegativeMarks: Double? = null, customUnattendedMarks: Double? = null,
        customManualCategory: String? = null, customMsqScoringPolicy: MsqScoringPolicy? = null
    ) = paperEditorCoordinator.parseAndSetPaper(
        text, customTitle, customSubject, customTopic, customSetNumber, customRollNumber, customBookletNumber,
        customFolderId, customDurationMinutes, customPositiveMarks, customNegativeMarks, customUnattendedMarks,
        customManualCategory, customMsqScoringPolicy
    )

    fun loadSavedPaper(entity: PaperEntity, onComplete: (() -> Unit)? = null) = paperEditorCoordinator.loadSavedPaper(entity, onComplete)
    fun loadStarterSample(key: String) = paperEditorCoordinator.loadStarterSample(key)
    fun loadSample(key: String) = loadStarterSample(key)
    fun loadSample(index: Int) = paperEditorCoordinator.loadSample(index)
    fun loadCurrentPaperIntoCreator() = paperEditorCoordinator.loadCurrentPaperIntoCreator()
    fun startNewBlankDraft() = paperEditorCoordinator.startNewBlankDraft()

    fun loadFromUri(uri: Uri, customTitle: String? = null, customSubject: String? = null, customTopic: String? = null, customSetNumber: String? = null, customFolderId: String? = null) =
        exportImportCoordinator.loadFromUri(uri, customTitle, customSubject, customTopic, customSetNumber, customFolderId)
    fun importPaperFromJson(jsonStr: String): Boolean = exportImportCoordinator.importPaperFromJson(jsonStr)
    fun findMatchingPaperForScannedSheet(bookletNumber: String, setCode: String, rollNumber: String): PaperEntity? =
        exportImportCoordinator.findMatchingPaperForScannedSheet(bookletNumber, setCode, rollNumber)
    fun exportScannedOmrEvaluationJson(
        result: OmrVisionProcessor.OmrScanOutput, paper: QuestionPaper,
        candidateRollNumber: String? = null, candidateBookletNumber: String? = null, candidateBookletCode: String? = null
    ): String = exportImportCoordinator.exportScannedOmrEvaluationJson(result, paper, candidateRollNumber, candidateBookletNumber, candidateBookletCode)
    fun exportCurrentPaperAsJson(): String? = exportImportCoordinator.exportCurrentPaperAsJson()
    fun exportAllPapersAsJson(): String? = exportImportCoordinator.exportAllPapersAsJson()
    fun exportSelectedPapersAsJson(selectedPaperIds: Set<Long>): String? = exportImportCoordinator.exportSelectedPapersAsJson(selectedPaperIds)
    fun exportFolderPapersAsJson(folderId: String): String? = exportImportCoordinator.exportFolderPapersAsJson(folderId)
    fun exportFolderPapersAsFormattedText(folderId: String): String? = exportImportCoordinator.exportFolderPapersAsFormattedText(folderId)
    fun exportSubtreeAsJson(folderId: String): String? = exportImportCoordinator.exportSubtreeAsJson(folderId)
    fun exportSubtreeAsFormattedText(folderId: String): String? = exportImportCoordinator.exportSubtreeAsFormattedText(folderId)
    fun exportSinglePaperAsJson(paper: PaperEntity): String = exportImportCoordinator.exportSinglePaperAsJson(paper)
    fun exportPapersAsFormattedText(selectedPaperIds: Set<Long>? = null): String? = exportImportCoordinator.exportPapersAsFormattedText(selectedPaperIds)
    suspend fun importMultiplePapersFromJson(jsonStr: String): Pair<Int, Int> = exportImportCoordinator.importMultiplePapersFromJson(jsonStr)
    fun batchValidateUris(uris: List<Uri>, onResult: (List<BatchImportItem>) -> Unit) = exportImportCoordinator.batchValidateUris(uris, onResult)
    fun batchValidateJsonString(jsonStr: String, sourceName: String = "Pasted JSON", onResult: (List<BatchImportItem>) -> Unit) =
        exportImportCoordinator.batchValidateJsonString(jsonStr, sourceName, onResult)
    suspend fun importValidatedBatch(
        items: List<BatchImportItem>, targetFolder: String? = null, sequentialCohortNumbers: Boolean = false,
        startingRollNumber: Long = 2026100001L, startingBookletNumber: Long = 7100001L
    ): BatchImportResult = exportImportCoordinator.importValidatedBatch(items, targetFolder, sequentialCohortNumbers, startingRollNumber, startingBookletNumber)
    fun exportOmrCohortManifestCsv(selectedPaperIds: List<Long>? = null): String = exportImportCoordinator.exportOmrCohortManifestCsv(selectedPaperIds)
    fun generatePsychometricReport(targetPaperId: Long? = null, paperOverride: QuestionPaper? = null, forceSimulation: Boolean = false, allowSimulationFallback: Boolean = true): PsychometricEngine.CohortPsychometricReport? =
        exportImportCoordinator.generatePsychometricReport(targetPaperId, paperOverride, forceSimulation, allowSimulationFallback)
    fun exportPsychometricReportCsv(paperOverride: QuestionPaper? = null, forceSimulation: Boolean = false, allowSimulationFallback: Boolean = true): String =
        exportImportCoordinator.exportPsychometricReportCsv(paperOverride, forceSimulation, allowSimulationFallback)
    fun exportCandidateScorecardsCsv(paperOverride: QuestionPaper? = null, forceSimulation: Boolean = false, allowSimulationFallback: Boolean = true): String =
        exportImportCoordinator.exportCandidateScorecardsCsv(paperOverride, forceSimulation, allowSimulationFallback)
    fun getCandidateSubmissions(targetPaperId: Long? = null, paperOverride: QuestionPaper? = null, forceSimulation: Boolean = false, allowSimulationFallback: Boolean = true): List<PsychometricEngine.CandidateSubmission> =
        exportImportCoordinator.getCandidateSubmissions(targetPaperId, paperOverride, forceSimulation, allowSimulationFallback)
    fun exportSingleStudentReportCard(candidate: PsychometricEngine.CandidateScorecard, paperOverride: QuestionPaper? = null, forceSimulation: Boolean = false, allowSimulationFallback: Boolean = true): String =
        exportImportCoordinator.exportSingleStudentReportCard(candidate, paperOverride, forceSimulation, allowSimulationFallback)
    fun exportAllStudentReportCardsText(paperOverride: QuestionPaper? = null, forceSimulation: Boolean = false, allowSimulationFallback: Boolean = true): String =
        exportImportCoordinator.exportAllStudentReportCardsText(paperOverride, forceSimulation, allowSimulationFallback)

    fun createFolderDirect(name: String, color: String, parentId: String? = null): FolderItem? = folderCoordinator.createFolderDirect(name, color, parentId)
    fun createFolder(name: String, color: String, parentId: String? = null): FolderItem? = folderCoordinator.createFolder(name, color, parentId)
    fun getSubfolders(parentId: String?): List<FolderItem> = folderCoordinator.getSubfolders(parentId)
    fun getAllDescendantFolderIds(folderId: String): Set<String> = folderCoordinator.getAllDescendantFolderIds(folderId)
    fun getBreadcrumbPath(folderId: String?): List<FolderItem> = folderCoordinator.getBreadcrumbPath(folderId)
    fun getFullFolderPath(folderId: String?): String = folderCoordinator.getFullFolderPath(folderId)
    fun renameFolder(folderId: String, newName: String): Boolean = folderCoordinator.renameFolder(folderId, newName)
    fun recolorFolder(folderId: String, newColor: String) = folderCoordinator.recolorFolder(folderId, newColor)
    fun reparentFolder(folderId: String, newParentId: String?): Boolean = folderCoordinator.reparentFolder(folderId, newParentId)
    fun deleteFolder(folderId: String) = folderCoordinator.deleteFolder(folderId)
    fun duplicateFolder(sourceFolderId: String, newName: String, includePapers: Boolean = true, includeSubfolders: Boolean = true): Boolean =
        folderCoordinator.duplicateFolder(sourceFolderId, newName, includePapers, includeSubfolders)
    fun assignPaperToFolder(paper: PaperEntity, folderId: String?, displaySubject: String) = folderCoordinator.assignPaperToFolder(paper, folderId, displaySubject)
    fun assignPaperToFolder(paper: PaperEntity, folderName: String) = folderCoordinator.assignPaperToFolder(paper, folderName)
    fun movePapersToFolder(paperIds: Set<Long>, folderId: String?, displaySubject: String) = folderCoordinator.movePapersToFolder(paperIds, folderId, displaySubject)
    fun updatePaperCategory(paperId: Long, category: PaperCategory) = folderCoordinator.updatePaperCategory(paperId, category)
    fun batchUpdatePaperCategory(paperIds: Set<Long>, category: PaperCategory) = folderCoordinator.batchUpdatePaperCategory(paperIds, category)

    fun openKnowledgeEditor(
        note: StudyNoteEntity? = null, defaultFolderId: String? = null, defaultCourse: String = "",
        defaultSubject: String = "", defaultLinkedPaperId: Long? = null, prefillTitle: String = "",
        prefillContent: String = "", defaultCollectionType: KnowledgeCollectionType = KnowledgeCollectionType.ONE_LINERS,
        defaultFormatRule: KnowledgeFormatRule? = null
    ) = knowledgeStudioCoordinator.openKnowledgeEditor(
        note, defaultFolderId, defaultCourse, defaultSubject, defaultLinkedPaperId,
        prefillTitle, prefillContent, defaultCollectionType, defaultFormatRule
    )
    fun closeKnowledgeEditor() = knowledgeStudioCoordinator.closeKnowledgeEditor()
    fun openKnowledgeReader(noteId: Long) = knowledgeStudioCoordinator.openKnowledgeReader(noteId)
    fun closeKnowledgeReader() = knowledgeStudioCoordinator.closeKnowledgeReader()
    fun openRootKnowledgeLibrary() = knowledgeStudioCoordinator.openRootKnowledgeLibrary()
    fun closeRootKnowledgeLibrary() = knowledgeStudioCoordinator.closeRootKnowledgeLibrary()
    fun selectKnowledgeCourse(course: String?) = knowledgeStudioCoordinator.selectKnowledgeCourse(course)
    fun selectKnowledgeSubject(subject: String?) = knowledgeStudioCoordinator.selectKnowledgeSubject(subject)
    fun resolveRootFolderName(folderId: String?): String = knowledgeStudioCoordinator.resolveRootFolderName(folderId)
    fun createKnowledgeCourse(rawCourseName: String): Boolean = knowledgeStudioCoordinator.createKnowledgeCourse(rawCourseName)
    fun addSubjectToKnowledgeCourse(courseName: String, rawSubjectName: String): Boolean =
        knowledgeStudioCoordinator.addSubjectToKnowledgeCourse(courseName, rawSubjectName)
    fun renameKnowledgeCourse(oldCourse: String, newCourse: String) = knowledgeStudioCoordinator.renameKnowledgeCourse(oldCourse, newCourse)
    fun renameKnowledgeSubject(courseName: String, oldSubject: String, newSubject: String) =
        knowledgeStudioCoordinator.renameKnowledgeSubject(courseName, oldSubject, newSubject)
    fun assignNoteCourseAndSubject(noteId: Long, courseName: String, subjectName: String) =
        knowledgeStudioCoordinator.assignNoteCourseAndSubject(noteId, courseName, subjectName)

    fun openEditMetadataOverlay(onEnterQuestionEditMode: (() -> Unit)? = null) {
        _editMetadataEnterQuestionEditAction.value = onEnterQuestionEditMode
        _isEditMetadataOverlayOpen.value = true
    }
    fun closeEditMetadataOverlay() {
        _isEditMetadataOverlayOpen.value = false
        _editMetadataEnterQuestionEditAction.value = null
    }
    fun openAddQuestionOverlay() { _isAddQuestionOverlayOpen.value = true }
    fun closeAddQuestionOverlay() { _isAddQuestionOverlayOpen.value = false }

    fun saveStudyNote(
        id: Long = 0L, title: String, subject: String, sourceAi: String, rawContent: String,
        folderId: String?, collectionType: KnowledgeCollectionType = KnowledgeCollectionType.ONE_LINERS,
        customLabel: String = "", linkedPaperId: Long? = null,
        formatRule: KnowledgeFormatRule = KnowledgeFormatRule(collectionType = collectionType),
        course: String = "", onSaved: (Long) -> Unit = {}
    ) = knowledgeStudioCoordinator.saveStudyNote(
        id, title, subject, sourceAi, rawContent, folderId, collectionType,
        customLabel, linkedPaperId, formatRule, course, onSaved
    )
    fun appendToStudyNote(noteId: Long, rawAppendText: String, skipDuplicates: Boolean = true, onCompleted: (Int, Int) -> Unit = { _, _ -> }) =
        knowledgeStudioCoordinator.appendToStudyNote(noteId, rawAppendText, skipDuplicates, onCompleted)
    fun toggleStudyNoteLineBookmark(note: StudyNoteEntity, blockIndex: Int) = knowledgeStudioCoordinator.toggleStudyNoteLineBookmark(note, blockIndex)
    fun toggleStudyNoteBlockMastered(note: StudyNoteEntity, blockIndex: Int) = knowledgeStudioCoordinator.toggleStudyNoteBlockMastered(note, blockIndex)
    fun reviewFlashcard(note: StudyNoteEntity, blockIndex: Int, rating: SrsRating) = knowledgeStudioCoordinator.reviewFlashcard(note, blockIndex, rating)
    fun resetFlashcardSrsProgress(note: StudyNoteEntity) = knowledgeStudioCoordinator.resetFlashcardSrsProgress(note)
    fun deleteStudyNote(note: StudyNoteEntity) = knowledgeStudioCoordinator.deleteStudyNote(note)
    fun assignStudyNoteToFolder(noteId: Long, folderId: String?) = knowledgeStudioCoordinator.assignStudyNoteToFolder(noteId, folderId)
    fun createWeakAreaKnowledgeSetFromTest(
        paper: QuestionPaper, incorrectNums: Set<Int>, unattendedNums: Set<Int>, answers: Map<Int, String>,
        rollNumber: String? = null, bookletNumber: String? = null, bookletCode: String? = null, attemptId: Long? = null
    ) = knowledgeStudioCoordinator.createWeakAreaKnowledgeSetFromTest(paper, incorrectNums, unattendedNums, answers, rollNumber, bookletNumber, bookletCode, attemptId)
    fun syncLinkedKnowledgeSetTitles(paperId: Long, oldTitle: String, newTitle: String) =
        knowledgeStudioCoordinator.syncLinkedKnowledgeSetTitles(paperId, oldTitle, newTitle)
    fun compileActiveRecallSetForSubjectOrFolder(folderId: String?, subjectName: String, courseName: String = "") =
        knowledgeStudioCoordinator.compileActiveRecallSetForSubjectOrFolder(folderId, subjectName, courseName)
    fun openMcqDraftFromKnowledgeSet(note: StudyNoteEntity) = knowledgeStudioCoordinator.openMcqDraftFromKnowledgeSet(note)
    fun returnFromKnowledgeMcqDraft(): Boolean = knowledgeStudioCoordinator.returnFromKnowledgeMcqDraft()

    fun refreshNetworkTimeSync() = vaultSyncCoordinator.refreshNetworkTimeSync()
    fun getCloudClientId(provider: CloudProviderType): String = vaultSyncCoordinator.getCloudClientId(provider)
    fun configureCloudClientId(provider: CloudProviderType, clientId: String) = vaultSyncCoordinator.configureCloudClientId(provider, clientId)
    fun startCloudOAuth(context: Context, provider: CloudProviderType) = vaultSyncCoordinator.startCloudOAuth(context, provider)
    fun handleOAuthRedirectUri(uri: Uri) = vaultSyncCoordinator.handleOAuthRedirectUri(uri)
    fun disconnectCloud(provider: CloudProviderType) = vaultSyncCoordinator.disconnectCloud(provider)
    fun setAutoBackupSchedule(schedule: AutoBackupSchedule) = vaultSyncCoordinator.setAutoBackupSchedule(schedule)
    fun clearBackupOpState() = vaultSyncCoordinator.clearBackupOpState()
    fun createLocalVaultSnapshot() = vaultSyncCoordinator.createLocalVaultSnapshot()
    fun deleteLocalBackupSnapshot(snapshot: BackupSnapshotEntity) = vaultSyncCoordinator.deleteLocalBackupSnapshot(snapshot)
    fun exportVaultToUri(uri: Uri) = vaultSyncCoordinator.exportVaultToUri(uri)
    fun shareVaultArchive(context: Context) = vaultSyncCoordinator.shareVaultArchive(context)
    fun shareTextAsFile(context: Context, content: String, fileName: String, title: String, mimeType: String = "application/json") =
        vaultSyncCoordinator.shareTextAsFile(context, content, fileName, title, mimeType)
    fun shareAllPapersAsJsonFile(context: Context, selectedPaperIds: Set<Long>? = null, customTitle: String? = null) =
        vaultSyncCoordinator.shareAllPapersAsJsonFile(context, selectedPaperIds, customTitle)
    fun shareAllPapersAsTextFile(context: Context, selectedPaperIds: Set<Long>? = null, customTitle: String? = null) =
        vaultSyncCoordinator.shareAllPapersAsTextFile(context, selectedPaperIds, customTitle)
    fun exportAllPapersToUriAsJson(uri: Uri, selectedPaperIds: Set<Long>? = null) = vaultSyncCoordinator.exportAllPapersToUriAsJson(uri, selectedPaperIds)
    fun exportAllPapersToUriAsText(uri: Uri, selectedPaperIds: Set<Long>? = null) = vaultSyncCoordinator.exportAllPapersToUriAsText(uri, selectedPaperIds)
    fun inspectBackupUri(uri: Uri) = vaultSyncCoordinator.inspectBackupUri(uri)
    fun inspectLocalBackupSnapshot(snapshot: BackupSnapshotEntity) = vaultSyncCoordinator.inspectLocalBackupSnapshot(snapshot)
    fun dismissRestorePreview() = vaultSyncCoordinator.dismissRestorePreview()
    fun confirmRestore(mode: RestoreMode, mergeAppSettings: Boolean = true) = vaultSyncCoordinator.confirmRestore(mode, mergeAppSettings)
    fun syncAllConnectedTargets() = vaultSyncCoordinator.syncAllConnectedTargets()
    fun exportPromptPresetsPackToUri(uri: Uri) = vaultSyncCoordinator.exportPromptPresetsPackToUri(uri)
    fun importPromptPresetsPackFromUri(uri: Uri) = vaultSyncCoordinator.importPromptPresetsPackFromUri(uri)
    fun syncVaultToCloud(provider: CloudProviderType) = vaultSyncCoordinator.syncVaultToCloud(provider)
    fun loadRemoteBackups(provider: CloudProviderType) = vaultSyncCoordinator.loadRemoteBackups(provider)
    fun restoreFromRemoteBackup(remoteFile: RemoteCloudBackupFile) = vaultSyncCoordinator.restoreFromRemoteBackup(remoteFile)
    fun linkAndSyncCloudFile(uri: Uri) = vaultSyncCoordinator.linkAndSyncCloudFile(uri)
    fun syncLinkedCloudFileNow() = vaultSyncCoordinator.syncLinkedCloudFileNow()
    fun restoreFromLinkedCloudFile() = vaultSyncCoordinator.restoreFromLinkedCloudFile()
    fun unlinkCloudFile() = vaultSyncCoordinator.unlinkCloudFile()

    fun findFolderByPath(path: String): FolderItem? = folderCoordinator.findFolderByPath(path)
    fun resolveOrCreateFolderPath(path: String, baseParentId: String? = null, preferredColor: String? = null): FolderItem? =
        folderCoordinator.resolveOrCreateFolderPath(path, baseParentId, preferredColor)
    fun loadCuratedUpscGs1Series(onComplete: (folderId: String) -> Unit = {}) =
        exportImportCoordinator.loadCuratedUpscGs1Series(onComplete)

    fun selectTab(index: Int, pushHistory: Boolean = true) {
        val current = _selectedTab.value
        if (current == index) return
        if (pushHistory) {
            val stack = _tabBackStack.value.toMutableList()
            if (stack.lastOrNull() != current) {
                stack.add(current)
            }
            if (stack.size > 20) {
                stack.removeAt(0)
            }
            _tabBackStack.value = stack
        }
        if (index != 4) {
            knowledgeStudioCoordinator.clearPendingKnowledgeReturnNoteId()
        }
        _selectedTab.value = index
        appPreferences.setActiveTabIndex(index)
    }

    fun navigateBackTab(): Boolean {
        val stack = _tabBackStack.value.toMutableList()
        while (stack.isNotEmpty()) {
            val previous = stack.removeAt(stack.lastIndex)
            if (previous != _selectedTab.value) {
                routeScrollMemory.markBack("tab:$previous")
                _tabBackStack.value = stack
                selectTab(previous, pushHistory = false)
                return true
            }
        }
        _tabBackStack.value = emptyList()
        return false
    }

    fun selectAnswer(qNum: Int, option: String) = sessionCoordinator.selectAnswer(qNum, option)
    fun toggleMultiAnswerOption(qNum: Int, option: String) = sessionCoordinator.toggleMultiAnswerOption(qNum, option)
    fun updateTimeSpent(seconds: Long) = sessionCoordinator.updateTimeSpent(seconds)
    fun setTimerMode(mode: ExamTimerMode) = sessionCoordinator.setTimerMode(mode)
    fun setCustomTimeLimitMinutes(minutes: Int) = sessionCoordinator.setCustomTimeLimitMinutes(minutes)
    fun setShuffleOptions(enabled: Boolean) = sessionCoordinator.setShuffleOptions(enabled)
    fun onActiveExamQuestionChanged(qNum: Int?) = sessionCoordinator.onActiveExamQuestionChanged(qNum)
    fun resolveCurrentPaperPacingSummary(): AttemptPacingSummary? = sessionCoordinator.resolveCurrentPaperPacingSummary()
    fun syncExamTickerWithClock() = sessionCoordinator.syncExamTickerWithClock()
    fun submitExam() = sessionCoordinator.submitExam()
    fun submitScannedOmrResult(
        result: OmrVisionProcessor.OmrScanOutput,
        candidateRollNumber: String? = null,
        candidateBookletNumber: String? = null,
        candidateBookletCode: String? = null
    ) = sessionCoordinator.submitScannedOmrResult(result, candidateRollNumber, candidateBookletNumber, candidateBookletCode)
    fun startExam(questionNumbers: List<Int>? = null, customMinutes: Int? = null) = sessionCoordinator.startExam(questionNumbers, customMinutes)
    fun resumeExam() = sessionCoordinator.resumeExam()
    fun exitToExamOverview() = sessionCoordinator.exitToExamOverview()
    fun resetStudentExam() = sessionCoordinator.resetStudentExam()
    fun loadAttemptHistory(paperId: Long) = sessionCoordinator.loadAttemptHistory(paperId)
    fun loadOldAttempt(attempt: AttemptEntity) = sessionCoordinator.loadOldAttempt(attempt)
    fun reviewCompletedPaperAttempt(paper: PaperEntity) = sessionCoordinator.reviewCompletedPaperAttempt(paper)
    fun updateExamConfig(config: ExamConfig) = sessionCoordinator.updateExamConfig(config)
    fun deleteSavedPaper(entity: PaperEntity) = paperEditorCoordinator.deleteSavedPaper(entity)

    fun setThemeMode(mode: ThemeMode) = appearancePrefsCoordinator.setThemeMode(mode)
    fun toggleThemeMode() = appearancePrefsCoordinator.toggleThemeMode()
    fun setColorSchemePreset(preset: ColorSchemePreset) = appearancePrefsCoordinator.setColorSchemePreset(preset)
    fun selectAppearanceProfile(profile: AppearanceProfile, resetToDefaults: Boolean = false) =
        appearancePrefsCoordinator.selectAppearanceProfile(profile, resetToDefaults)
    fun savedSettingsForProfile(profile: AppearanceProfile): AppearanceSettings =
        appearancePrefsCoordinator.savedSettingsForProfile(profile)
    fun setAppFontChoice(choice: AppFontChoice) = appearancePrefsCoordinator.setAppFontChoice(choice)
    fun setContentDensity(density: ContentDensity) = appearancePrefsCoordinator.setContentDensity(density)
    fun setCardSurfaceStyle(style: CardSurfaceStyle) = appearancePrefsCoordinator.setCardSurfaceStyle(style)
    fun setCornerRadiusPreset(preset: CornerRadiusPreset) = appearancePrefsCoordinator.setCornerRadiusPreset(preset)
    fun setNavigationLayoutPreference(pref: NavigationLayoutPreference) = appearancePrefsCoordinator.setNavigationLayoutPreference(pref)
    fun setAnimationIntensity(intensity: AnimationIntensity) = appearancePrefsCoordinator.setAnimationIntensity(intensity)
    fun setDistractionFreeReading(enabled: Boolean) = appearancePrefsCoordinator.setDistractionFreeReading(enabled)
    fun resetAppearanceToProfile(profile: AppearanceProfile = appearanceSettings.value.profile) =
        appearancePrefsCoordinator.resetAppearanceToProfile(profile)
    fun applyAppearanceStudioSelection(
        themeMode: ThemeMode,
        colorSchemePreset: ColorSchemePreset,
        appearanceSettings: AppearanceSettings,
        fontScaleMode: AppFontScaleMode
    ) = appearancePrefsCoordinator.applyAppearanceStudioSelection(themeMode, colorSchemePreset, appearanceSettings, fontScaleMode)
    fun updateDashboardPreferences(prefs: DashboardPreferences) = appearancePrefsCoordinator.updateDashboardPreferences(prefs)
    fun resetDashboardPreferences() = appearancePrefsCoordinator.resetDashboardPreferences()
    fun toggleCardBoxed() = appearancePrefsCoordinator.toggleCardBoxed()

    fun clearStatusMessage() { _statusMessage.value = null }
    fun closeCurrentPaper() = paperEditorCoordinator.closeCurrentPaper()
    fun clearCurrentPaper() = paperEditorCoordinator.clearCurrentPaper()

    fun getTodayDateString(): String = plannerCoordinator.getTodayDateString()
    fun saveTodayDailyAnalytics() = plannerCoordinator.saveTodayDailyAnalytics()
    fun recordStudySeconds(additionalSeconds: Long) = plannerCoordinator.recordStudySeconds(additionalSeconds)
    fun setDailyGoalMinutes(minutes: Int) = plannerCoordinator.setDailyGoalMinutes(minutes)

    companion object {
        data class TestStats(
            val total: Int,
            val correct: Int,
            val incorrect: Int,
            val unanswered: Int,
            val score: Double,
            val rawScore: Double = 0.0,
            val penaltyIncorrect: Double = 0.0,
            val penaltyUnattended: Double = 0.0,
            val maxPossibleMarks: Double = total * 1.0,
            val positiveMarks: Double = 1.0,
            val negativeMarks: Double = 0.0,
            val unattendedMarks: Double = 0.0,
            val partial: Int = 0,
            val msqScoringPolicy: MsqScoringPolicy = MsqScoringPolicy.ALL_OR_NOTHING
        ) {
            val formattedScore: String
                get() = String.format(java.util.Locale.US, "%.2f", score)

            val percentage: Int
                get() = if (maxPossibleMarks > 0) ((score / maxPossibleMarks) * 100.0).toInt().coerceIn(0, 100)
                        else if (total > 0) ((score / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                        else 0
        }

        fun calculateTestStats(
            paper: QuestionPaper,
            answers: Map<Int, String>,
            positiveMarks: Double = paper.metadata.positiveMarks,
            negativeMarks: Double = paper.metadata.negativeMarks,
            unattendedMarks: Double = paper.metadata.unattendedMarks,
            msqScoringPolicy: MsqScoringPolicy = paper.metadata.msqScoringPolicy
        ): TestStats {
            val pos = if (positiveMarks > 0.0) positiveMarks else 4.0
            val neg = if (negativeMarks >= 0.0) negativeMarks else 1.0
            val unk = if (unattendedMarks >= 0.0) unattendedMarks else 0.0

            var correct = 0
            var partial = 0
            var incorrect = 0
            var rawScore = 0.0
            var penaltyIncorrect = 0.0
            var penaltyUnattended = 0.0

            paper.questions.forEach { q ->
                val result = AnswerKeyMatcher.scoreQuestion(
                    question = q,
                    userAnswer = answers[q.num],
                    positiveMarks = pos,
                    negativeMarks = neg,
                    unattendedMarks = unk,
                    msqPolicy = msqScoringPolicy
                )
                rawScore += result.marks
                when (result.status) {
                    AnswerKeyMatcher.QuestionGradeStatus.NEUTRALIZED,
                    AnswerKeyMatcher.QuestionGradeStatus.CORRECT -> correct++
                    AnswerKeyMatcher.QuestionGradeStatus.PARTIAL -> partial++
                    AnswerKeyMatcher.QuestionGradeStatus.INCORRECT -> {
                        incorrect++
                        penaltyIncorrect += neg
                    }
                    AnswerKeyMatcher.QuestionGradeStatus.UNANSWERED -> {
                        penaltyUnattended += unk
                    }
                }
            }
            val unanswered = paper.questions.size - (correct + partial + incorrect)

            val penaltyIncorrectRounded = Math.round(penaltyIncorrect * 100.0) / 100.0
            val penaltyUnattendedRounded = Math.round(penaltyUnattended * 100.0) / 100.0
            val rawScoreRounded = Math.round(rawScore * 100.0) / 100.0
            val maxMarks = Math.round((paper.questions.size * pos) * 100.0) / 100.0

            return TestStats(
                total = paper.questions.size,
                correct = correct,
                incorrect = incorrect,
                unanswered = unanswered,
                score = rawScoreRounded,
                rawScore = rawScoreRounded,
                penaltyIncorrect = penaltyIncorrectRounded,
                penaltyUnattended = penaltyUnattendedRounded,
                maxPossibleMarks = maxMarks,
                positiveMarks = pos,
                negativeMarks = neg,
                unattendedMarks = unk,
                partial = partial,
                msqScoringPolicy = msqScoringPolicy
            )
        }
    }
}
