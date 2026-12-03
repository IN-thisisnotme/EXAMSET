package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AttemptEntity
import com.example.data.BackupSnapshotEntity
import com.example.data.CloudAuthStore
import com.example.data.DailyStudyAnalyticsEntity
import com.example.data.DashboardPreferences
import com.example.data.ExamSetPreferences
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.data.effectiveCategory
import com.example.data.inferDefaultPaperCategory
import com.example.data.toQuestionPaper
import com.example.data.SampleData
import com.example.data.ThemeMode
import com.example.data.AnimationIntensity
import com.example.data.AppFontChoice
import com.example.data.AppearanceProfile
import com.example.data.AppearanceSettings
import com.example.data.CardSurfaceStyle
import com.example.data.ContentDensity
import com.example.data.CornerRadiusPreset
import com.example.data.NavigationLayoutPreference
import com.example.data.ThemePreferences
import com.example.data.ColorSchemePreset
import com.example.data.AppFontScaleMode
import com.example.data.VocabularyRepository
import com.example.model.AutoBackupSchedule
import com.example.model.AutoSaveStatus
import com.example.model.BackupOperationState
import com.example.model.BatchImportItem
import com.example.model.BatchImportResult
import com.example.model.BatchItemStatus
import com.example.model.CloudAccountStatus
import com.example.model.CloudProviderType
import com.example.model.ExamConfig
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.model.FlashcardPromptConfig
import com.example.model.FlashcardSrsState
import com.example.model.FolderItem
import com.example.model.KnowledgeCollectionType
import com.example.model.KnowledgeFormatRule
import com.example.model.KnowledgePromptConfig
import com.example.model.LinkedCloudFileStatus
import com.example.model.HeadwordQueueItem
import com.example.model.HeadwordFilterResult
import com.example.model.McqQuestion
import com.example.model.MsqScoringPolicy
import com.example.model.PaperCategory
import com.example.model.PaperMetadata
import com.example.model.ParseResult
import com.example.model.PromptPreset
import com.example.model.PromptPresetMode
import com.example.model.QuestionOptions
import com.example.model.QuestionPaper
import com.example.model.QuestionPromptConfig
import com.example.model.RemoteCloudBackupFile
import com.example.model.RestoreMode
import com.example.model.RestorePreview
import com.example.model.SrsRating
import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import com.example.model.VocabularyFolderPathHelper
import com.example.model.VocabularyGlossaryDetails
import com.example.model.VocabularyLanguageVariants
import com.example.model.VocabularyLevel
import com.example.model.VocabularyPromptConfig
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.computeNextSetForSubject
import com.example.ui.components.isSetNumberMatch
import com.example.ui.components.paperBelongsToDestination
import com.example.ui.components.resolveFolderBySubjectPath
import com.example.ui.coordinators.ExamPaperExportImportCoordinator
import com.example.ui.coordinators.ExamSessionCoordinator
import com.example.ui.coordinators.FolderHierarchyCoordinator
import com.example.ui.coordinators.KnowledgeStudioCoordinator
import com.example.ui.coordinators.KnowledgeWeakAreaContext
import com.example.ui.coordinators.PlannerCountdownCoordinator
import com.example.ui.coordinators.PromptPresetCoordinator
import com.example.ui.coordinators.VaultRestoreUiData
import com.example.ui.coordinators.VaultSyncCoordinator
import com.example.ui.coordinators.VocabularyCoordinator
import com.example.ui.screens.FlashcardPromptState
import com.example.ui.screens.KnowledgePromptState
import com.example.ui.screens.PromptBuilderMode
import com.example.ui.screens.QuestionPromptState
import com.example.ui.screens.VocabularyPromptState
import com.example.util.AnswerKeyMatcher
import com.example.util.CloudBackupClients
import com.example.util.McqParser
import com.example.util.BatchExamImporter
import com.example.util.ExamJsonHelper
import com.example.util.ExamNumberGenerator
import com.example.util.OmrVisionProcessor
import com.example.util.PaperLanguageDetector
import com.example.util.PsychometricEngine
import com.example.util.SpacedRepetitionEngine
import com.example.util.CategorizationApplyOutcome
import com.example.util.CategorizedAssignmentPreview
import com.example.util.MicroFolderConsolidationOutcome
import com.example.util.UncategorizableDecisionPreview
import com.example.util.VocabularyAuditFinding
import com.example.util.VocabularyCategorizationEngine
import com.example.util.VocabularyDuplicateAction
import com.example.util.VocabularyEngine
import com.example.util.VocabularyImportAnalysis
import com.example.util.VocabularyMergeDecision
import com.example.util.VocabularySmartRouteTargetChoice
import com.example.util.WordOfTheDayService
import com.example.util.WordOfTheDayUiState
import android.os.SystemClock
import com.example.data.AttemptPacingSummary
import com.example.data.QuestionPacingAnalyzer
import com.example.model.DueSuggestionCategory
import com.example.model.ExamCountdownTarget
import com.example.model.PomodoroDndMode
import com.example.model.PomodoroPhase
import com.example.model.PomodoroPreset
import com.example.model.StudyDateUtils
import com.example.model.StudyDueSuggestion
import com.example.model.StudyTodoItem
import com.example.model.TodoLinkType
import com.example.model.TodoPriority
import com.example.util.CountdownAlertScheduler
import com.example.util.FocusPomodoroController
import com.example.util.InAppCountdownAlert
import com.example.util.PomodoroUiState
import com.example.util.StudyNoteBlock
import com.example.util.StudyNoteParser
import com.example.util.TrustedTimeManager
import com.example.util.VaultArchiveEngine
import com.example.util.VaultAutoBackupWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

    // Dark Mode preference
    private val _themeMode = MutableStateFlow(themePreferences.getThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    // Color Scheme preset preference
    private val _colorSchemePreset = MutableStateFlow(themePreferences.getColorSchemePreset())
    val colorSchemePreset: StateFlow<ColorSchemePreset> = _colorSchemePreset.asStateFlow()

    // Centralized Appearance & Personalization settings (profiles, typography, density, layout, motion, reading)
    private val _appearanceSettings = MutableStateFlow(themePreferences.getAppearanceSettings())
    val appearanceSettings: StateFlow<AppearanceSettings> = _appearanceSettings.asStateFlow()

    private val _customizedProfiles = MutableStateFlow(themePreferences.getCustomizedProfiles())
    val customizedProfiles: StateFlow<Set<AppearanceProfile>> = _customizedProfiles.asStateFlow()

    private val _dashboardPreferences = MutableStateFlow(appPreferences.getDashboardPreferences())
    val dashboardPreferences: StateFlow<DashboardPreferences> = _dashboardPreferences.asStateFlow()

    // Question card layout style: true for rounded cards, false for borderless exam paper
    private val _isCardBoxed = MutableStateFlow(true)
    val isCardBoxed: StateFlow<Boolean> = _isCardBoxed.asStateFlow()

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

    private val _rawInputText = MutableStateFlow("")
    val rawInputText: StateFlow<String> = _rawInputText.asStateFlow()

    private val _currentPaper = MutableStateFlow<QuestionPaper?>(null)
    val currentPaper: StateFlow<QuestionPaper?> = _currentPaper.asStateFlow()

    private val _currentPaperEntityId = MutableStateFlow<Long?>(null)
    val currentPaperEntityId: StateFlow<Long?> = _currentPaperEntityId.asStateFlow()

    private val _parseResult = MutableStateFlow<ParseResult?>(null)
    val parseResult: StateFlow<ParseResult?> = _parseResult.asStateFlow()

    private val promptPresetCoordinator = PromptPresetCoordinator(appPreferences)
    private val vocabularyCoordinator = VocabularyCoordinator(
        application = application,
        scope = viewModelScope,
        db = db,
        appPreferences = appPreferences,
        promptPresetCoordinator = promptPresetCoordinator,
        onStatusMessage = { msg -> _statusMessage.value = msg }
    )
    private val folderCoordinator = FolderHierarchyCoordinator(
        scope = viewModelScope,
        paperDao = paperDao,
        appPreferences = appPreferences,
        savedPapersFlow = savedPapers,
        allAttemptsFlow = allAttempts,
        studyNotesFlow = studyNotes,
        activePaperIdProvider = { _currentPaperEntityId.value },
        currentPaperProvider = { _currentPaper.value },
        onUpdateCurrentPaper = { updated -> _currentPaper.value = updated },
        onStatusMessage = { msg -> _statusMessage.value = msg }
    )
    private val knowledgeStudioCoordinator = KnowledgeStudioCoordinator(
        scope = viewModelScope,
        paperDao = paperDao,
        studyNoteDao = studyNoteDao,
        appPreferences = appPreferences,
        routeScrollMemory = routeScrollMemory,
        foldersProvider = { folderCoordinator.folders.value },
        fullFolderPathProvider = folderCoordinator::getFullFolderPath,
        paperExporter = ::buildQuestionPaperForExport,
        weakAreaContextProvider = {
            KnowledgeWeakAreaContext(
                currentPaperEntityId = _currentPaperEntityId.value,
                currentAttemptId = sessionCoordinator.currentAttemptId.value,
                attempts = sessionCoordinator.attempts.value,
                examConfig = sessionCoordinator.examConfig.value
            )
        },
        onStatusMessage = { msg -> _statusMessage.value = msg },
        onOpenMcqDraftText = { draft ->
            _rawInputText.value = draft
            _parseResult.value = McqParser.parseWithResult(draft)
            appPreferences.setDraftRawText(draft)
            selectTab(4)
        },
        onNavigateBackFromMcqDraft = {
            if (!navigateBackTab()) {
                selectTab(0, pushHistory = false)
            }
        }
    )
    private val plannerCoordinator = PlannerCountdownCoordinator(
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
        currentPaperProvider = { _currentPaper.value },
        currentPaperEntityIdProvider = { _currentPaperEntityId.value },
        onUpdateCurrentPaper = { updated -> _currentPaper.value = updated },
        onSchedulePaperAutoSave = ::schedulePaperAutoSave,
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
        currentPaperProvider = { _currentPaper.value },
        currentPaperEntityIdProvider = { _currentPaperEntityId.value },
        paperExporter = ::buildQuestionPaperForExport,
        onActivateImportedPaper = { activePaper, insertedId ->
            _currentPaper.value = activePaper
            _currentPaperEntityId.value = insertedId
            appPreferences.setLastActivePaperId(insertedId)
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
    private val vaultSyncCoordinator = VaultSyncCoordinator(
        application = application,
        scope = viewModelScope,
        db = db,
        paperDao = paperDao,
        backupSnapshotDao = backupSnapshotDao,
        appPreferences = appPreferences,
        themePreferences = themePreferences,
        cloudAuthStore = cloudAuthStore,
        paperExporter = ::buildQuestionPaperForExport,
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
            _themeMode.value = themePreferences.getThemeMode()
            _colorSchemePreset.value = themePreferences.getColorSchemePreset()
            _appearanceSettings.value = themePreferences.getAppearanceSettings()
            plannerCoordinator.reloadPreferencesAfterRestore()
            _fontScaleMode.value = appPreferences.getFontScaleMode()
            _fontSizeScale.value = appPreferences.getFontSizeScale()
            _cbtFontScaleStep.value = appPreferences.getCbtFontScaleStep()
            sessionCoordinator.applyRestoredShuffleOption(data.refreshedShuffle)
            _dismissedFormatTips.value = data.refreshedDismissedTips
        },
        onPromptPresetsImported = {
            promptPresetCoordinator.reloadFromPreferences()
            promptPresetCoordinator.applyDraftsFromPreferences()
        }
    )

    val backupOpState: StateFlow<BackupOperationState> get() = vaultSyncCoordinator.backupOpState
    val restorePreview: StateFlow<RestorePreview?> get() = vaultSyncCoordinator.restorePreview
    val driveStatus: StateFlow<CloudAccountStatus> get() = vaultSyncCoordinator.driveStatus
    val oneDriveStatus: StateFlow<CloudAccountStatus> get() = vaultSyncCoordinator.oneDriveStatus
    val linkedCloudFileStatus: StateFlow<LinkedCloudFileStatus> get() = vaultSyncCoordinator.linkedCloudFileStatus
    val isNetworkTimeSynced: StateFlow<Boolean> = TrustedTimeManager.isNetworkTimeSynced
    val remoteCloudBackups: StateFlow<List<RemoteCloudBackupFile>> get() = vaultSyncCoordinator.remoteCloudBackups
    val autoBackupSchedule: StateFlow<AutoBackupSchedule> get() = vaultSyncCoordinator.autoBackupSchedule

    // Hoisted AI Prompt Builder state + saved presets (delegated to PromptPresetCoordinator)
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

    // Dedicated Vocabulary Hub state (delegated to VocabularyCoordinator)
    val vocabularyDecks: StateFlow<List<VocabularyDeck>> get() = vocabularyCoordinator.vocabularyDecks
    val vocabularyFolders: StateFlow<List<VocabularyFolder>> get() = vocabularyCoordinator.vocabularyFolders
    val vocabularyEntryFolderLinks: StateFlow<List<VocabularyEntryFolderLink>> get() = vocabularyCoordinator.vocabularyEntryFolderLinks
    val vocabularySrsByDeck: StateFlow<Map<String, Map<String, FlashcardSrsState>>> get() = vocabularyCoordinator.vocabularySrsByDeck
    val vocabCategorizationExclusions: StateFlow<List<VocabularyCategorizationExclusion>> get() = vocabularyCoordinator.vocabCategorizationExclusions
    val approvedCategorizationRecheckIds: StateFlow<Set<String>> get() = vocabularyCoordinator.approvedCategorizationRecheckIds
    val preferredEnglishVariant: StateFlow<String> get() = vocabularyCoordinator.preferredEnglishVariant
    val vocabularyReminderEnabled: StateFlow<Boolean> get() = vocabularyCoordinator.vocabularyReminderEnabled
    val headwordInbox: StateFlow<List<HeadwordQueueItem>> get() = vocabularyCoordinator.headwordInbox
    val dismissedWordKeys: StateFlow<Set<String>> get() = vocabularyCoordinator.dismissedWordKeys
    val wordOfTheDayState: StateFlow<WordOfTheDayUiState> get() = vocabularyCoordinator.wordOfTheDayState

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

    fun closeVocabularyHub() {
        showVocabularyHub = false
    }

    fun openAppGuide() {
        showAppGuide = true
    }

    fun closeAppGuide() {
        showAppGuide = false
    }

    fun openStudyPlanner() {
        focusPomodoroController.refreshDndAccessStatus()
        showStudyPlanner = true
    }

    fun closeStudyPlanner() {
        showStudyPlanner = false
    }

    fun openHeadwordInboxOverlay(languageFilter: String? = null) {
        headwordInboxInitialLanguage = languageFilter?.trim()?.ifBlank { null }
        showHeadwordInboxOverlay = true
    }

    fun closeHeadwordInboxOverlay() {
        showHeadwordInboxOverlay = false
    }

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

    fun closeVoicePractice() {
        showVoicePractice = false
    }

    fun setVocabularyReminderEnabled(enabled: Boolean) =
        vocabularyCoordinator.setVocabularyReminderEnabled(enabled)

    fun onAppResumed() {
        com.example.util.TrustedTimeManager.syncWithNetworkAsync(viewModelScope)
        vocabularyCoordinator.refreshActiveWordOfTheDay()
        plannerCoordinator.onAppResumed()
        syncExamTickerWithClock()
    }

    fun setPreferredEnglishVariant(variant: String) =
        vocabularyCoordinator.setPreferredEnglishVariant(variant)

    fun loadWordOfTheDayForLanguage(language: String?, cycleNext: Boolean = false) =
        vocabularyCoordinator.loadWordOfTheDayForLanguage(language, cycleNext)

    private fun refreshActiveWordOfTheDay() = vocabularyCoordinator.refreshActiveWordOfTheDay()

    fun existingVocabularyWordsForLanguage(language: String): List<String> =
        vocabularyCoordinator.existingVocabularyWordsForLanguage(language)

    fun existingVocabularyAndQueuedWordsForLanguage(language: String): List<String> =
        vocabularyCoordinator.existingVocabularyAndQueuedWordsForLanguage(language)

    fun existingVocabularyAndQueuedWords(
        language: String,
        levelCode: String,
        customLevelLabel: String = ""
    ): List<String> = vocabularyCoordinator.existingVocabularyAndQueuedWords(language, levelCode, customLevelLabel)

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
        targetDeckId = targetDeckId,
        title = title,
        language = language,
        translationLanguage = translationLanguage,
        levelCode = levelCode,
        customLevelLabel = customLevelLabel,
        domain = domain,
        analysis = analysis,
        decisions = decisions,
        languageVariant = languageVariant
    )

    fun commitSmartRoutedVocabularyImport(
        targets: List<VocabularySmartRouteTargetChoice>,
        entryBucketById: Map<String, String>,
        analysis: VocabularyImportAnalysis,
        decisions: Map<String, VocabularyMergeDecision>
    ): List<VocabularyDeck> = vocabularyCoordinator.commitSmartRoutedVocabularyImport(
        targets = targets,
        entryBucketById = entryBucketById,
        analysis = analysis,
        decisions = decisions
    )

    fun renameVocabularyDeck(
        deckId: String,
        newTitle: String,
        language: String,
        translationLanguage: String,
        levelCode: String,
        customLevelLabel: String,
        languageVariant: String = ""
    ) = vocabularyCoordinator.renameVocabularyDeck(
        deckId = deckId,
        newTitle = newTitle,
        language = language,
        translationLanguage = translationLanguage,
        levelCode = levelCode,
        customLevelLabel = customLevelLabel,
        languageVariant = languageVariant
    )

    fun deleteVocabularyDeck(deckId: String) = vocabularyCoordinator.deleteVocabularyDeck(deckId)

    fun toggleVocabularyEntryBookmark(deckId: String, entryId: String) =
        vocabularyCoordinator.toggleVocabularyEntryBookmark(deckId, entryId)

    fun deleteVocabularyEntry(deckId: String, entryId: String) =
        vocabularyCoordinator.deleteVocabularyEntry(deckId, entryId)

    fun rateVocabularyEntry(deckId: String, entryId: String, rating: SrsRating) =
        vocabularyCoordinator.rateVocabularyEntry(deckId, entryId, rating)

    fun resetVocabularyDeckSrs(deckId: String) = vocabularyCoordinator.resetVocabularyDeckSrs(deckId)

    fun resetVocabularyLevelSrs(
        language: String,
        levelCode: String,
        customLevelLabel: String = ""
    ) = vocabularyCoordinator.resetVocabularyLevelSrs(language, levelCode, customLevelLabel)

    fun deleteVocabularyLevelFolder(
        language: String,
        levelCode: String,
        customLevelLabel: String = ""
    ) = vocabularyCoordinator.deleteVocabularyLevelFolder(language, levelCode, customLevelLabel)

    fun upsertVocabularyFolderPath(
        language: String,
        rawPath: String,
        description: String = "",
        parentFolderId: String? = null
    ): VocabularyFolder? = vocabularyCoordinator.upsertVocabularyFolderPath(language, rawPath, description, parentFolderId)

    fun renameVocabularyFolder(
        folderId: String,
        newName: String,
        description: String = ""
    ) = vocabularyCoordinator.renameVocabularyFolder(folderId, newName, description)

    fun deleteVocabularyFolder(folderId: String) = vocabularyCoordinator.deleteVocabularyFolder(folderId)

    fun unlinkVocabularyEntryFromFolder(entryId: String, folderId: String) =
        vocabularyCoordinator.unlinkVocabularyEntryFromFolder(entryId, folderId)

    fun assignVocabularyEntryFoldersAndGlossary(
        deckId: String,
        entryId: String,
        selectedFolderIds: List<String>,
        folderNotesByFolderId: Map<String, String>,
        glossaryDetails: VocabularyGlossaryDetails
    ) = vocabularyCoordinator.assignVocabularyEntryFoldersAndGlossary(
        deckId = deckId,
        entryId = entryId,
        selectedFolderIds = selectedFolderIds,
        folderNotesByFolderId = folderNotesByFolderId,
        glossaryDetails = glossaryDetails
    )

    fun unlockCategorizationRecheck(entryIds: Set<String>) =
        vocabularyCoordinator.unlockCategorizationRecheck(entryIds)

    fun consumeCategorizationRecheck(entryIds: Set<String> = emptySet()) =
        vocabularyCoordinator.consumeCategorizationRecheck(entryIds)

    fun applyVocabularyCategorizationPlan(
        language: String,
        acceptedAssignments: List<CategorizedAssignmentPreview>,
        acceptedDiscards: List<UncategorizableDecisionPreview>,
        subcategorizeParentFolderId: String? = null
    ): CategorizationApplyOutcome = vocabularyCoordinator.applyVocabularyCategorizationPlan(
        language = language,
        acceptedAssignments = acceptedAssignments,
        acceptedDiscards = acceptedDiscards,
        subcategorizeParentFolderId = subcategorizeParentFolderId
    )

    fun consolidateSmallVocabularySubfolders(
        language: String,
        minWords: Int = VocabularyFolderPathHelper.MIN_SUBFOLDER_WORDS_THRESHOLD
    ): MicroFolderConsolidationOutcome = vocabularyCoordinator.consolidateSmallVocabularySubfolders(language, minWords)

    fun removeVocabularyEntryTag(deckId: String, entryId: String, tag: String) =
        vocabularyCoordinator.removeVocabularyEntryTag(deckId, entryId, tag)

    fun removeCategorizationExclusion(exclusionId: String) =
        vocabularyCoordinator.removeCategorizationExclusion(exclusionId)

    fun clearLanguageCategorizationExclusions(language: String) =
        vocabularyCoordinator.clearLanguageCategorizationExclusions(language)

    fun resetVocabularyLanguageSrs(language: String) =
        vocabularyCoordinator.resetVocabularyLanguageSrs(language)

    fun applyVocabularyAuditFixes(deckId: String, findings: List<VocabularyAuditFinding>) =
        vocabularyCoordinator.applyVocabularyAuditFixes(deckId, findings)

    fun applyMixedVocabularyAuditFixes(
        originDeckIdByEntryId: Map<String, String>,
        findings: List<VocabularyAuditFinding>
    ) = vocabularyCoordinator.applyMixedVocabularyAuditFixes(originDeckIdByEntryId, findings)

    fun importHeadwordsJson(
        rawJson: String,
        defaultLanguage: String = "English",
        requiredLevelCode: String? = null,
        requiredCustomLevelLabel: String = ""
    ): HeadwordFilterResult = vocabularyCoordinator.importHeadwordsJson(
        rawJson = rawJson,
        defaultLanguage = defaultLanguage,
        requiredLevelCode = requiredLevelCode,
        requiredCustomLevelLabel = requiredCustomLevelLabel
    )

    fun addQuickHeadwordsToInbox(
        rawInput: String,
        defaultLanguage: String = "English",
        defaultLevelCode: String = "B2"
    ): HeadwordFilterResult = vocabularyCoordinator.addQuickHeadwordsToInbox(rawInput, defaultLanguage, defaultLevelCode)

    fun dismissHeadword(queueItemId: String) = vocabularyCoordinator.dismissHeadword(queueItemId)

    fun removeHeadwordFromInbox(queueItemId: String) = vocabularyCoordinator.removeHeadwordFromInbox(queueItemId)

    fun clearHeadwordInbox() = vocabularyCoordinator.clearHeadwordInbox()

    fun generateEnrichmentPromptForBatch(
        language: String,
        maxCount: Int = 15,
        translationLanguage: String = vocabularyPromptState.translationLanguage,
        levelCodeFilter: String? = null,
        categoryFilter: String? = null
    ): String = vocabularyCoordinator.generateEnrichmentPromptForBatch(
        language = language,
        maxCount = maxCount,
        translationLanguage = translationLanguage,
        levelCodeFilter = levelCodeFilter,
        categoryFilter = categoryFilter
    )

    fun importEnrichedStage2CardsFromInbox(
        rawInput: String,
        defaultLanguage: String = "English"
    ): Int = vocabularyCoordinator.importEnrichedStage2CardsFromInbox(rawInput, defaultLanguage)

    fun promoteEnrichedEntryToDeck(entry: VocabularyEntry, queueItemId: String? = null) =
        vocabularyCoordinator.promoteEnrichedEntryToDeck(entry, queueItemId)

    fun getActivePromptPreset(mode: PromptPresetMode): PromptPreset? =
        promptPresetCoordinator.getActivePromptPreset(mode)

    fun setActivePromptPresetId(mode: PromptPresetMode, presetId: String?) =
        promptPresetCoordinator.setActivePromptPresetId(mode, presetId)

    fun persistPromptDraft(mode: PromptPresetMode) =
        promptPresetCoordinator.persistPromptDraft(mode)

    fun selectPromptPreset(preset: PromptPreset, applyToMainBuilder: Boolean = true) =
        promptPresetCoordinator.selectPromptPreset(preset, applyToMainBuilder)

    fun saveNewPromptPreset(
        mode: PromptPresetMode,
        rawName: String,
        questionConfig: QuestionPromptConfig? = null,
        knowledgeConfig: KnowledgePromptConfig? = null,
        flashcardConfig: FlashcardPromptConfig? = null,
        vocabularyConfig: VocabularyPromptConfig? = null
    ): PromptPreset = promptPresetCoordinator.saveNewPromptPreset(
        mode = mode,
        rawName = rawName,
        questionConfig = questionConfig,
        knowledgeConfig = knowledgeConfig,
        flashcardConfig = flashcardConfig,
        vocabularyConfig = vocabularyConfig
    )

    fun updatePromptPreset(
        presetId: String,
        newName: String? = null,
        questionConfig: QuestionPromptConfig? = null,
        knowledgeConfig: KnowledgePromptConfig? = null,
        flashcardConfig: FlashcardPromptConfig? = null,
        vocabularyConfig: VocabularyPromptConfig? = null
    ) = promptPresetCoordinator.updatePromptPreset(
        presetId = presetId,
        newName = newName,
        questionConfig = questionConfig,
        knowledgeConfig = knowledgeConfig,
        flashcardConfig = flashcardConfig,
        vocabularyConfig = vocabularyConfig
    )

    fun renamePromptPreset(presetId: String, newName: String) =
        promptPresetCoordinator.renamePromptPreset(presetId, newName)

    fun duplicatePromptPreset(presetId: String): PromptPreset? =
        promptPresetCoordinator.duplicatePromptPreset(presetId)

    fun togglePinPromptPreset(presetId: String) =
        promptPresetCoordinator.togglePinPromptPreset(presetId)

    fun deletePromptPreset(presetId: String) =
        promptPresetCoordinator.deletePromptPreset(presetId)

    fun clearPromptModeState(mode: PromptPresetMode) =
        promptPresetCoordinator.clearPromptModeState(mode)

    // Spaced Repetition (SM-2) & Knowledge Sets Studio state (delegated to KnowledgeStudioCoordinator)
    val flashcardSrsByNote: StateFlow<Map<Long, Map<Int, FlashcardSrsState>>> get() = knowledgeStudioCoordinator.flashcardSrsByNote
    val knowledgeEditorDraft: StateFlow<KnowledgeEditorDraft?> get() = knowledgeStudioCoordinator.knowledgeEditorDraft
    val activeKnowledgeReaderNoteId: StateFlow<Long?> get() = knowledgeStudioCoordinator.activeKnowledgeReaderNoteId
    val showRootKnowledgeLibrary: StateFlow<Boolean> get() = knowledgeStudioCoordinator.showRootKnowledgeLibrary
    val selectedKnowledgeCourse: StateFlow<String?> get() = knowledgeStudioCoordinator.selectedKnowledgeCourse
    val selectedKnowledgeSubject: StateFlow<String?> get() = knowledgeStudioCoordinator.selectedKnowledgeSubject
    val knowledgeCoursesMap: StateFlow<Map<String, List<String>>> get() = knowledgeStudioCoordinator.knowledgeCoursesMap
    val pendingKnowledgeReturnNoteId: StateFlow<Long?> get() = knowledgeStudioCoordinator.pendingKnowledgeReturnNoteId

    // Full-screen Edit Metadata & Add Question overlay states (rendered outside Dialog windows so IME/nav insets never clip)
    private val _isEditMetadataOverlayOpen = MutableStateFlow(false)
    val isEditMetadataOverlayOpen: StateFlow<Boolean> = _isEditMetadataOverlayOpen.asStateFlow()

    private val _editMetadataEnterQuestionEditAction = MutableStateFlow<(() -> Unit)?>(null)
    val editMetadataEnterQuestionEditAction: StateFlow<(() -> Unit)?> = _editMetadataEnterQuestionEditAction.asStateFlow()

    private val _isAddQuestionOverlayOpen = MutableStateFlow(false)
    val isAddQuestionOverlayOpen: StateFlow<Boolean> = _isAddQuestionOverlayOpen.asStateFlow()

    val todayStudyAnalytics: StateFlow<DailyStudyAnalyticsEntity?> get() = plannerCoordinator.todayStudyAnalytics
    val todayTestSeconds: StateFlow<Long> get() = plannerCoordinator.todayTestSeconds
    val dailyGoalMinutes: StateFlow<Int> get() = plannerCoordinator.dailyGoalMinutes

    // Autosave tracking
    private val _autoSaveStatus = MutableStateFlow(AutoSaveStatus.IDLE)
    val autoSaveStatus: StateFlow<AutoSaveStatus> = _autoSaveStatus.asStateFlow()

    private val _lastSavedTime = MutableStateFlow("")
    val lastSavedTime: StateFlow<String> = _lastSavedTime.asStateFlow()

    // Folders list & library index (delegated to FolderHierarchyCoordinator)
    val folders: StateFlow<List<FolderItem>> get() = folderCoordinator.folders
    val lastActiveFolderId: StateFlow<String> get() = folderCoordinator.lastActiveFolderId
    val libraryIndex: StateFlow<LibraryIndexState> get() = folderCoordinator.libraryIndex

    fun setLastActiveFolderId(folderId: String) = folderCoordinator.setLastActiveFolderId(folderId)

    // Active Tab & History Stack:
    // 0: Library, 1: Master View, 2: Student Portal, 3: Print & OMR, 4: Exam Tools, 5: AI Prompt, 6: Share, 7: Dictate
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _tabBackStack = MutableStateFlow<List<Int>>(emptyList())
    val tabBackStack: StateFlow<List<Int>> = _tabBackStack.asStateFlow()

    // Attempt tracking & exam session state (delegated to ExamSessionCoordinator)
    val currentAttemptId: StateFlow<Long?> get() = sessionCoordinator.currentAttemptId
    val attempts: StateFlow<List<AttemptEntity>> get() = sessionCoordinator.attempts
    val studentAnswers: StateFlow<Map<Int, String>> get() = sessionCoordinator.studentAnswers
    val timeSpentSeconds: StateFlow<Long> get() = sessionCoordinator.timeSpentSeconds
    val timerMode: StateFlow<ExamTimerMode> get() = sessionCoordinator.timerMode
    val customTimeLimitMinutes: StateFlow<Int> get() = sessionCoordinator.customTimeLimitMinutes
    val timeRemainingSeconds: StateFlow<Long> get() = sessionCoordinator.timeRemainingSeconds

    private var loadPaperJob: Job? = null

    private val parsedPaperCache = object : LinkedHashMap<String, ParseResult>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ParseResult>?): Boolean {
            return size > 16
        }
    }

    private fun parsePaperWithCache(entity: PaperEntity): ParseResult {
        val key = "${entity.id}|${entity.updatedAt}|${entity.rawText.length}|${entity.rawText.hashCode()}"
        synchronized(parsedPaperCache) {
            parsedPaperCache[key]?.let { return it }
        }
        val parsed = McqParser.parseWithResult(entity.rawText)
        synchronized(parsedPaperCache) {
            parsedPaperCache[key] = parsed
        }
        return parsed
    }

    /**
     * Parses a PaperEntity on Dispatchers.Default using the in-memory LRU cache.
     * Prevents synchronous McqParser execution on the main/UI thread in Compose dialogs.
     */
    suspend fun getParsedQuestionPaper(entity: PaperEntity): QuestionPaper = withContext(Dispatchers.Default) {
        val freshEntity = if (entity.id > 0L) paperDao.getPaperById(entity.id) ?: entity else entity
        val result = parsePaperWithCache(freshEntity)
        val savedDuration = if (freshEntity.durationMinutes > 0) freshEntity.durationMinutes else 60
        val savedPositive = if (freshEntity.positiveMarks > 0.0) freshEntity.positiveMarks else 4.0
        val savedNegative = if (freshEntity.negativeMarks >= 0.0) freshEntity.negativeMarks else 1.0
        val savedUnattended = if (freshEntity.unattendedMarks >= 0.0) freshEntity.unattendedMarks else 0.0
        result.paper.copy(
            id = freshEntity.id,
            metadata = PaperMetadata(
                id = "paper-${freshEntity.id}",
                title = freshEntity.title,
                subject = freshEntity.subject,
                topic = freshEntity.topic,
                setNumber = freshEntity.setNumber.ifBlank { "Set 1" },
                exam = freshEntity.exam,
                folderId = freshEntity.folderId,
                manualCategory = freshEntity.manualCategory,
                rollNumber = freshEntity.rollNumber,
                bookletNumber = freshEntity.bookletNumber,
                durationMinutes = savedDuration,
                positiveMarks = savedPositive,
                negativeMarks = savedNegative,
                unattendedMarks = savedUnattended,
                msqScoringPolicy = appPreferences.getPaperMsqPolicy(freshEntity.id),
                createdAt = freshEntity.createdAt
            )
        )
    }

    /**
     * Thread-safe, cache-backed QuestionPaper parser for background prompt builders (e.g. Speak to Test).
     * Call from a background dispatcher (Dispatchers.Default); avoids Room DB queries per item.
     */
    fun parsePaperForVoicePractice(entity: PaperEntity): QuestionPaper {
        val result = parsePaperWithCache(entity)
        val savedDuration = if (entity.durationMinutes > 0) entity.durationMinutes else 60
        val savedPositive = if (entity.positiveMarks > 0.0) entity.positiveMarks else 4.0
        val savedNegative = if (entity.negativeMarks >= 0.0) entity.negativeMarks else 1.0
        val savedUnattended = if (entity.unattendedMarks >= 0.0) entity.unattendedMarks else 0.0
        return result.paper.copy(
            id = entity.id,
            metadata = PaperMetadata(
                id = "paper-${entity.id}",
                title = entity.title,
                subject = entity.subject,
                topic = entity.topic,
                setNumber = entity.setNumber.ifBlank { "Set 1" },
                exam = entity.exam,
                folderId = entity.folderId,
                manualCategory = entity.manualCategory,
                rollNumber = entity.rollNumber,
                bookletNumber = entity.bookletNumber,
                durationMinutes = savedDuration,
                positiveMarks = savedPositive,
                negativeMarks = savedNegative,
                unattendedMarks = savedUnattended,
                msqScoringPolicy = appPreferences.getPaperMsqPolicy(entity.id),
                createdAt = entity.createdAt
            )
        )
    }

    private val _isLoadingPaper = MutableStateFlow(false)
    val isLoadingPaper: StateFlow<Boolean> = _isLoadingPaper.asStateFlow()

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

    // Reading font scale (Standard 100% Fixed, Compact 88%, Large 115%, Extra Large 125%, Follow System)
    private val _fontScaleMode = MutableStateFlow(appPreferences.getFontScaleMode())
    val fontScaleMode: StateFlow<AppFontScaleMode> = _fontScaleMode.asStateFlow()

    private val _fontSizeScale = MutableStateFlow(appPreferences.getFontSizeScale())
    val fontSizeScale: StateFlow<Float> = _fontSizeScale.asStateFlow()

    fun setFontScaleMode(mode: AppFontScaleMode) {
        _fontScaleMode.value = mode
        appPreferences.setFontScaleMode(mode)
        _fontSizeScale.value = mode.scaleFactor
    }

    fun setFontSizeScale(scale: Float) {
        _fontSizeScale.value = scale
        appPreferences.setFontSizeScale(scale)
    }

    // Persisted CBT active reading scale step (-1 = compact, 0 = default, +1 = large)
    private val _cbtFontScaleStep = MutableStateFlow(appPreferences.getCbtFontScaleStep())
    val cbtFontScaleStep: StateFlow<Int> = _cbtFontScaleStep.asStateFlow()

    fun setCbtFontScaleStep(step: Int) {
        val clamped = step.coerceIn(-1, 1)
        _cbtFontScaleStep.value = clamped
        appPreferences.setCbtFontScaleStep(clamped)
    }

    // Autosave debouncing jobs
    private var inputDebounceJob: Job? = null
    private var paperDebounceJob: Job? = null

    private val _lastOpenedPaper = MutableStateFlow<PaperEntity?>(null)
    val lastOpenedPaper: StateFlow<PaperEntity?> = _lastOpenedPaper.asStateFlow()

    // Dismissible contextual format tips
    private val _dismissedFormatTips = MutableStateFlow(
        listOf("input_mcq_formats", "empty_library_welcome", "study_planner_tip")
            .filter { appPreferences.isFormatTipDismissed(it) }
            .toSet()
    )
    val dismissedFormatTips: StateFlow<Set<String>> = _dismissedFormatTips.asStateFlow()

    fun isFormatTipDismissed(tipId: String): Boolean {
        return tipId in _dismissedFormatTips.value || appPreferences.isFormatTipDismissed(tipId)
    }

    fun dismissFormatTip(tipId: String) {
        appPreferences.dismissFormatTip(tipId)
        _dismissedFormatTips.value = _dismissedFormatTips.value + tipId
    }

    // Per-question pacing telemetry (delegated to ExamSessionCoordinator)
    val currentQuestionTimes: StateFlow<Map<Int, Long>> get() = sessionCoordinator.currentQuestionTimes

    // Brain & Calm Lab, Exam Countdowns, Study Todos, Focus Pomodoro & Due Suggestions (delegated to PlannerCountdownCoordinator)
    val brainLabStats: StateFlow<com.example.model.BrainLabStats> get() = plannerCoordinator.brainLabStats
    val brainLabSettings: StateFlow<com.example.model.BrainLabSettings> get() = plannerCoordinator.brainLabSettings

    fun updateBrainLabSettings(transform: (com.example.model.BrainLabSettings) -> com.example.model.BrainLabSettings) =
        plannerCoordinator.updateBrainLabSettings(transform)

    fun updateBrainLabStats(transform: (com.example.model.BrainLabStats) -> com.example.model.BrainLabStats) =
        plannerCoordinator.updateBrainLabStats(transform)

    fun recordBrainLabActiveSeconds(activity: com.example.model.BrainLabActivity, seconds: Long) =
        plannerCoordinator.recordBrainLabActiveSeconds(activity, seconds)

    val examCountdowns: StateFlow<List<ExamCountdownTarget>> get() = plannerCoordinator.examCountdowns
    val countdownNowMillis: StateFlow<Long> get() = plannerCoordinator.countdownNowMillis
    val defaultCountdownAlertMinutes: StateFlow<Int> get() = plannerCoordinator.defaultCountdownAlertMinutes
    val activeInAppCountdownAlert: StateFlow<InAppCountdownAlert?> get() = plannerCoordinator.activeInAppCountdownAlert

    fun setDefaultCountdownAlertMinutes(minutes: Int) =
        plannerCoordinator.setDefaultCountdownAlertMinutes(minutes)

    fun dismissInAppCountdownAlert() = plannerCoordinator.dismissInAppCountdownAlert()

    fun snoozeInAppCountdownAlert(alert: InAppCountdownAlert, snoozeMinutes: Int = 10) =
        plannerCoordinator.snoozeInAppCountdownAlert(alert, snoozeMinutes)

    fun testCountdownAlert(
        title: String,
        message: String,
        leadMinutes: Int,
        vibrate: Boolean,
        sound: Boolean
    ): String = plannerCoordinator.testCountdownAlert(title, message, leadMinutes, vibrate, sound)

    fun addOrUpdateExamCountdown(
        id: String? = null,
        title: String,
        targetDateStr: String,
        subject: String = "",
        colorHex: String = "#0D9488",
        isPinned: Boolean = true,
        targetTimeStr: String = "",
        timezoneMode: String = "LOCAL",
        alertEnabled: Boolean = true,
        alertLeadMinutes: Int = defaultCountdownAlertMinutes.value,
        alertMessage: String = "",
        vibrateOnAlert: Boolean = true,
        alertSoundEnabled: Boolean = true,
        alertAtZero: Boolean = true
    ): Boolean = plannerCoordinator.addOrUpdateExamCountdown(
        id = id,
        title = title,
        targetDateStr = targetDateStr,
        subject = subject,
        colorHex = colorHex,
        isPinned = isPinned,
        targetTimeStr = targetTimeStr,
        timezoneMode = timezoneMode,
        alertEnabled = alertEnabled,
        alertLeadMinutes = alertLeadMinutes,
        alertMessage = alertMessage,
        vibrateOnAlert = vibrateOnAlert,
        alertSoundEnabled = alertSoundEnabled,
        alertAtZero = alertAtZero
    )

    fun deleteExamCountdown(id: String) = plannerCoordinator.deleteExamCountdown(id)

    fun togglePinExamCountdown(id: String) = plannerCoordinator.togglePinExamCountdown(id)

    val studyTodos: StateFlow<List<StudyTodoItem>> get() = plannerCoordinator.studyTodos

    fun addStudyTodo(
        title: String,
        priority: TodoPriority = TodoPriority.MEDIUM,
        dueDateStr: String = "",
        targetPomodoros: Int = 1,
        linkedType: TodoLinkType = TodoLinkType.NONE,
        linkedPaperId: Long? = null,
        linkedNoteId: Long? = null,
        linkedDeckLanguage: String = "",
        linkedLabel: String = ""
    ): Boolean = plannerCoordinator.addStudyTodo(
        title = title,
        priority = priority,
        dueDateStr = dueDateStr,
        targetPomodoros = targetPomodoros,
        linkedType = linkedType,
        linkedPaperId = linkedPaperId,
        linkedNoteId = linkedNoteId,
        linkedDeckLanguage = linkedDeckLanguage,
        linkedLabel = linkedLabel
    )

    fun toggleTodoCompleted(id: String) = plannerCoordinator.toggleTodoCompleted(id)

    fun deleteTodoItem(id: String) = plannerCoordinator.deleteTodoItem(id)

    fun incrementTodoPomodoro(id: String) = plannerCoordinator.incrementTodoPomodoro(id)

    val focusPomodoroController: FocusPomodoroController get() = plannerCoordinator.focusPomodoroController
    val pomodoroState: StateFlow<PomodoroUiState> get() = plannerCoordinator.pomodoroState

    fun startFocusForTodo(item: StudyTodoItem) = plannerCoordinator.startFocusForTodo(item)

    val studyDueSuggestions: StateFlow<List<StudyDueSuggestion>> get() = plannerCoordinator.studyDueSuggestions

    init {
        restoreAutosavedState()
        backfillLegacyPaperNumbers()
        com.example.util.TrustedTimeManager.registerNetworkObserver(application)
        com.example.util.TrustedTimeManager.syncWithNetworkAsync(viewModelScope)
        viewModelScope.launch {
            var wasSynced = com.example.util.TrustedTimeManager.isNetworkTimeSynced.value
            com.example.util.TrustedTimeManager.isNetworkTimeSynced.collect { synced ->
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

    private fun backfillLegacyPaperNumbers() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Targeted query: returns 0 rows on normal launches instead of loading all papers' rawText blobs
                val missing = paperDao.getPapersMissingNumbers()
                if (missing.isEmpty()) return@launch
                val toUpdate = missing.map { paper ->
                    val updatedRoll = if (paper.rollNumber.isBlank()) ExamNumberGenerator.generateRollNumber() else paper.rollNumber
                    val updatedBooklet = if (paper.bookletNumber.isBlank()) ExamNumberGenerator.generateBookletNumber() else paper.bookletNumber
                    paper.copy(
                        rollNumber = updatedRoll,
                        bookletNumber = updatedBooklet
                    )
                }
                paperDao.updatePapersBatch(toUpdate)
            } catch (e: Exception) {
                // Ignore transient errors during first launch
            }
        }
    }

    private fun restoreAutosavedState() {
        viewModelScope.launch(Dispatchers.IO) {
            // One-time cleanup of legacy starter samples (avoids scanning every paper's rawText on every cold launch)
            if (!appPreferences.hasCleanedLegacySamples()) {
                try {
                    val allPapers = paperDao.getAllPapersOnce()
                    for (p in allPapers) {
                        val isBoringSample = p.rawText == SampleData.SAMPLE_STARTER_PROMPT ||
                                p.rawText == SampleData.SAMPLE_SCIENCE_PAPER ||
                                p.title == "National Science & Technology Olympiad" ||
                                p.rawText.contains("Which chemical compound is commonly known as dry ice") ||
                                (p.title == "UPSC / SSC CGL Combined General Studies" && p.subject == "General Science")
                        if (isBoringSample) {
                            paperDao.deletePaperWithAttempts(p)
                            if (appPreferences.getLastActivePaperId() == p.id) {
                                appPreferences.setLastActivePaperId(-1L)
                            }
                        }
                    }
                    appPreferences.setLegacySamplesCleaned(true)
                } catch (e: Exception) {
                    // Ignore
                }
            }

            vocabularyCoordinator.migrateAndLoadFromRoomOnStartup()

            try {
                val lastPaperId = appPreferences.getLastActivePaperId()
                if (lastPaperId > 0) {
                    val entity = paperDao.getPaperById(lastPaperId)
                    if (entity != null) {
                        _lastOpenedPaper.value = entity
                    }
                } else {
                    // Fetch only the single most recently updated paper instead of all papers
                    _lastOpenedPaper.value = paperDao.getLatestPaper()
                }
            } catch (_: Exception) {
                // Ignore transient database errors during startup recovery
            }

            // Continuously synchronize _lastOpenedPaper with Room updates
            launch {
                savedPapers
                    .catch { emit(emptyList()) }
                    .collect { papers ->
                        if (papers.isNotEmpty()) {
                            val activeId = _currentPaperEntityId.value ?: appPreferences.getLastActivePaperId()
                            val matched = if (activeId > 0) papers.find { it.id == activeId } else null
                            val freshest = matched ?: papers.maxByOrNull { it.updatedAt }
                            _lastOpenedPaper.value = freshest
                        } else {
                            _lastOpenedPaper.value = null
                        }
                    }
            }

            // Preserve Set Opening on Minimize, But Not on App Restart / New Process:
            // When the app is minimized (Activity paused/stopped while process is alive),
            // the ViewModel retains in-memory state (_currentPaper stays populated).
            // On fresh process start / cold restart, _currentPaper remains null.
            // The user arrives at the clean Home/Library screen where the "Last Opened Set"
            // banner provides clear visibility and quick one-tap restoration.

            // Restore saved tab if valid, or default to Library (0)
            val savedTab = runCatching { appPreferences.getActiveTabIndex() }.getOrDefault(0)
            withContext(Dispatchers.Main) {
                if (savedTab in 0..7) {
                    _selectedTab.value = savedTab
                } else {
                    _selectedTab.value = 0
                }
            }
        }
    }

    private fun updateTimestamp() {
        val format = SimpleDateFormat("HH:mm", Locale.getDefault())
        _lastSavedTime.value = format.format(Date())
    }

    // --- Autosave Debounce Implementations ---

    /**
     * Debounced live input typing in Creator Tab:
     * Saves raw draft, parses with telemetry, and auto-persists to Room database.
     */
    fun onRawInputChanged(text: String) {
        val paperIdAtSchedule = _currentPaperEntityId.value
        _rawInputText.value = text
        _autoSaveStatus.value = AutoSaveStatus.SAVING

        inputDebounceJob?.cancel()
        inputDebounceJob = viewModelScope.launch(Dispatchers.Default) {
            delay(500) // 500ms debounce
            if (_currentPaperEntityId.value != paperIdAtSchedule) {
                return@launch
            }
            appPreferences.setDraftRawText(text)

            val result = McqParser.parseWithResult(text)
            withContext(Dispatchers.Main) {
                _parseResult.value = result
            }

            if (result.paper.questions.isNotEmpty()) {
                val cleanText = text.trim()
                val existing = paperDao.findPaperByRawText(cleanText)
                val paperId: Long = if (existing != null) {
                    val updated = existing.copy(
                        title = result.paper.metadata.title,
                        subject = result.paper.metadata.subject,
                        topic = result.paper.metadata.topic,
                        setNumber = result.paper.metadata.setNumber,
                        questionCount = result.paper.questions.size,
                        answerKeyCount = result.paper.quickAnswersCount,
                        explanationCount = result.paper.explanationsCount,
                        updatedAt = System.currentTimeMillis()
                    )
                    paperDao.updatePaper(updated)
                    existing.id
                } else {
                    val newEntity = PaperEntity(
                        title = result.paper.metadata.title,
                        subject = result.paper.metadata.subject,
                        topic = result.paper.metadata.topic,
                        setNumber = result.paper.metadata.setNumber,
                        exam = result.paper.metadata.exam,
                        questionCount = result.paper.questions.size,
                        answerKeyCount = result.paper.quickAnswersCount,
                        explanationCount = result.paper.explanationsCount,
                        rawText = cleanText,
                        folderId = result.paper.metadata.folderId,
                        rollNumber = result.paper.metadata.rollNumber,
                        bookletNumber = result.paper.metadata.bookletNumber
                    )
                    paperDao.insertPaper(newEntity)
                }

                if (_currentPaperEntityId.value != paperIdAtSchedule) {
                    return@launch
                }

                appPreferences.setLastActivePaperId(paperId)

                withContext(Dispatchers.Main) {
                    if (_currentPaperEntityId.value == paperIdAtSchedule) {
                        _currentPaperEntityId.value = paperId
                        _currentPaper.value = result.paper.copy(id = paperId)
                        _autoSaveStatus.value = AutoSaveStatus.SAVED
                        updateTimestamp()
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    if (_currentPaperEntityId.value == paperIdAtSchedule) {
                        _autoSaveStatus.value = AutoSaveStatus.SAVED
                        updateTimestamp()
                    }
                }
            }
        }
    }

    /**
     * Debounced autosave when user modifies questions, reorders, or alters paper details.
     */
    private fun schedulePaperAutoSave(updatedPaper: QuestionPaper) {
        val paperIdAtSchedule = _currentPaperEntityId.value
        _currentPaper.value = updatedPaper
        _autoSaveStatus.value = AutoSaveStatus.SAVING

        paperDebounceJob?.cancel()
        paperDebounceJob = viewModelScope.launch(Dispatchers.IO) {
            delay(500) // 500ms debounce

            // Identity Binding Guard:
            // Abort immediately if the active paper changed or was cleared while debounce was waiting
            if (_currentPaperEntityId.value != paperIdAtSchedule) {
                return@launch
            }

            val raw = McqParser.reconstructToRaw(updatedPaper)
            appPreferences.setDraftRawText(raw)

            val targetId: Long = if (paperIdAtSchedule != null && paperIdAtSchedule > 0) {
                val existing = paperDao.getPaperById(paperIdAtSchedule)
                if (existing != null) {
                    val updated = existing.copy(
                        title = updatedPaper.metadata.title,
                        subject = updatedPaper.metadata.subject,
                        topic = updatedPaper.metadata.topic,
                        setNumber = updatedPaper.metadata.setNumber,
                        questionCount = updatedPaper.questions.size,
                        answerKeyCount = updatedPaper.questions.count { it.correctAnswer != null },
                        explanationCount = updatedPaper.questions.count { !it.explanation.isNullOrBlank() },
                        rawText = raw,
                        folderId = updatedPaper.metadata.folderId ?: existing.folderId,
                        manualCategory = updatedPaper.metadata.manualCategory.ifBlank { existing.manualCategory },
                        durationMinutes = updatedPaper.metadata.durationMinutes,
                        positiveMarks = updatedPaper.metadata.positiveMarks,
                        negativeMarks = updatedPaper.metadata.negativeMarks,
                        unattendedMarks = updatedPaper.metadata.unattendedMarks,
                        updatedAt = System.currentTimeMillis()
                    )
                    paperDao.updatePaper(updated)
                    existing.id
                } else {
                    val newEntity = PaperEntity(
                        title = updatedPaper.metadata.title,
                        subject = updatedPaper.metadata.subject,
                        topic = updatedPaper.metadata.topic,
                        setNumber = updatedPaper.metadata.setNumber,
                        exam = updatedPaper.metadata.exam,
                        questionCount = updatedPaper.questions.size,
                        answerKeyCount = updatedPaper.questions.count { it.correctAnswer != null },
                        explanationCount = updatedPaper.questions.count { !it.explanation.isNullOrBlank() },
                        rawText = raw,
                        folderId = updatedPaper.metadata.folderId,
                        manualCategory = updatedPaper.metadata.manualCategory,
                        rollNumber = updatedPaper.metadata.rollNumber,
                        bookletNumber = updatedPaper.metadata.bookletNumber,
                        durationMinutes = updatedPaper.metadata.durationMinutes,
                        positiveMarks = updatedPaper.metadata.positiveMarks,
                        negativeMarks = updatedPaper.metadata.negativeMarks,
                        unattendedMarks = updatedPaper.metadata.unattendedMarks
                    )
                    paperDao.insertPaper(newEntity)
                }
            } else {
                val cleanText = raw.trim()
                val existingByRaw = paperDao.findPaperByRawText(cleanText)
                val existingByMeta = paperDao.findPaperByMetadata(
                    updatedPaper.metadata.title,
                    updatedPaper.metadata.subject,
                    updatedPaper.metadata.setNumber
                )
                val match = existingByRaw ?: existingByMeta
                val targetId: Long = if (match != null) {
                    val updated = match.copy(
                        title = updatedPaper.metadata.title,
                        subject = updatedPaper.metadata.subject,
                        topic = updatedPaper.metadata.topic,
                        setNumber = updatedPaper.metadata.setNumber,
                        questionCount = updatedPaper.questions.size,
                        answerKeyCount = updatedPaper.questions.count { it.correctAnswer != null },
                        explanationCount = updatedPaper.questions.count { !it.explanation.isNullOrBlank() },
                        rawText = raw,
                        folderId = updatedPaper.metadata.folderId ?: match.folderId,
                        manualCategory = updatedPaper.metadata.manualCategory.ifBlank { match.manualCategory },
                        rollNumber = if (match.rollNumber.isNotBlank()) match.rollNumber else updatedPaper.metadata.rollNumber,
                        bookletNumber = if (match.bookletNumber.isNotBlank()) match.bookletNumber else updatedPaper.metadata.bookletNumber,
                        durationMinutes = updatedPaper.metadata.durationMinutes,
                        positiveMarks = updatedPaper.metadata.positiveMarks,
                        negativeMarks = updatedPaper.metadata.negativeMarks,
                        unattendedMarks = updatedPaper.metadata.unattendedMarks,
                        updatedAt = System.currentTimeMillis()
                    )
                    paperDao.updatePaper(updated)
                    match.id
                } else {
                    val newEntity = PaperEntity(
                        title = updatedPaper.metadata.title,
                        subject = updatedPaper.metadata.subject,
                        topic = updatedPaper.metadata.topic,
                        setNumber = updatedPaper.metadata.setNumber,
                        exam = updatedPaper.metadata.exam,
                        questionCount = updatedPaper.questions.size,
                        answerKeyCount = updatedPaper.questions.count { it.correctAnswer != null },
                        explanationCount = updatedPaper.questions.count { !it.explanation.isNullOrBlank() },
                        rawText = raw,
                        folderId = updatedPaper.metadata.folderId,
                        manualCategory = updatedPaper.metadata.manualCategory,
                        rollNumber = updatedPaper.metadata.rollNumber,
                        bookletNumber = updatedPaper.metadata.bookletNumber,
                        durationMinutes = updatedPaper.metadata.durationMinutes,
                        positiveMarks = updatedPaper.metadata.positiveMarks,
                        negativeMarks = updatedPaper.metadata.negativeMarks,
                        unattendedMarks = updatedPaper.metadata.unattendedMarks
                    )
                    paperDao.insertPaper(newEntity)
                }
                targetId
            }

            // Identity Binding Guard after database write
            if (_currentPaperEntityId.value != paperIdAtSchedule) {
                return@launch
            }

            appPreferences.setLastActivePaperId(targetId)

            // Recalculate any submitted attempts for this paper so scores/breakdown stay 100% accurate
            sessionCoordinator.recalculateAttemptsForPaper(targetId, updatedPaper)

            val freshSavedEntity = if (targetId > 0) paperDao.getPaperById(targetId) else null

            withContext(Dispatchers.Main) {
                if (_currentPaperEntityId.value == paperIdAtSchedule) {
                    if (freshSavedEntity != null) {
                        _lastOpenedPaper.value = freshSavedEntity
                    }
                    _currentPaperEntityId.value = targetId
                    _rawInputText.value = raw
                    _autoSaveStatus.value = AutoSaveStatus.SAVED
                    updateTimestamp()
                }
            }
        }
    }

    // --- Master View Actions with Automatic Debounced Persistence & Duplicate Protection ---

    fun normalizeQuestionText(text: String): String {
        val withoutPrefix = text.trim().replace(Regex("^(?:Q\\s*\\d+|\\d+)[.:)\\-\\s]+", RegexOption.IGNORE_CASE), "")
        return withoutPrefix.lowercase().replace(Regex("[^a-z0-9]"), "")
    }

    fun findDuplicateQuestionNumber(questionText: String): Int? {
        val active = _currentPaper.value ?: return null
        val norm = normalizeQuestionText(questionText)
        if (norm.isBlank()) return null
        val match = active.questions.firstOrNull { normalizeQuestionText(it.question) == norm }
        return match?.num
    }

    /**
     * Adds a custom question with duplicate protection.
     * Returns Pair(isSuccess, questionNumberOrDuplicateNumber)
     */
    fun addCustomQuestion(
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswer: String?,
        explanation: String?,
        questionType: String = "Direct Fact",
        diagramUrl: String? = null,
        diagramLabel: String? = null,
        formula: String? = null,
        allowDuplicate: Boolean = false,
        optionE: String = ""
    ): Pair<Boolean, Int> {
        val active = _currentPaper.value ?: QuestionPaper(
            metadata = PaperMetadata(title = "Practice Set", subject = "General Knowledge"),
            questions = emptyList()
        )

        if (!allowDuplicate) {
            val duplicateNum = findDuplicateQuestionNumber(questionText)
            if (duplicateNum != null) {
                _statusMessage.value = "Duplicate of Q$duplicateNum detected! Not added."
                return Pair(false, duplicateNum)
            }
        }

        val nextNum = active.questions.size + 1
        val normalizedAnswer = AnswerKeyMatcher.normalizeKey(correctAnswer).takeIf { it.isNotBlank() }
        val resolvedType = when {
            AnswerKeyMatcher.parseSelectedLetters(normalizedAnswer).size >= 2 -> "MSQ"
            AnswerKeyMatcher.isExplicitMsqType(questionType) -> "MSQ"
            else -> questionType.ifBlank { "Direct Fact" }
        }
        val newQ = McqQuestion(
            num = nextNum,
            question = questionText.trim(),
            options = QuestionOptions(
                a = optionA.trim().ifBlank { "Option A" },
                b = optionB.trim().ifBlank { "Option B" },
                c = optionC.trim().ifBlank { "Option C" },
                d = optionD.trim().ifBlank { "Option D" },
                e = optionE.trim()
            ),
            correctAnswer = normalizedAnswer,
            explanation = explanation?.trim()?.takeIf { it.isNotBlank() },
            questionType = resolvedType,
            diagramUrl = diagramUrl?.trim()?.ifBlank { null },
            diagramLabel = diagramLabel?.trim()?.ifBlank { null },
            formula = formula?.trim()?.ifBlank { null }
        )

        val updatedList = active.questions + newQ
        val updatedPaper = active.copy(
            questions = updatedList,
            quickAnswersCount = updatedList.count { it.correctAnswer != null },
            explanationsCount = updatedList.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        _statusMessage.value = "Added Question Q$nextNum successfully"
        return Pair(true, nextNum)
    }

    /**
     * Parses raw MCQ text and appends new questions to the current paper,
     * automatically filtering out duplicate questions.
     * Returns Pair(addedCount, duplicatesSkipped)
     */
    fun appendQuestionsFromRawText(rawText: String): Pair<Int, Int> {
        val active = _currentPaper.value ?: QuestionPaper(
            metadata = PaperMetadata(title = "Practice Set", subject = "General Knowledge"),
            questions = emptyList()
        )

        val parsed = McqParser.parseWithResult(rawText)
        val newQuestions = parsed.paper.questions
        if (newQuestions.isEmpty()) {
            _statusMessage.value = "No valid MCQ questions found to append"
            return Pair(0, 0)
        }

        val existingNorms = active.questions.map { normalizeQuestionText(it.question) }.filter { it.isNotBlank() }.toMutableSet()
        val questionsToAdd = mutableListOf<McqQuestion>()
        var duplicatesSkipped = 0

        for (q in newQuestions) {
            val norm = normalizeQuestionText(q.question)
            if (norm.isNotBlank() && existingNorms.contains(norm)) {
                duplicatesSkipped++
            } else {
                if (norm.isNotBlank()) existingNorms.add(norm)
                val renumbered = q.copy(num = active.questions.size + questionsToAdd.size + 1)
                questionsToAdd.add(renumbered)
            }
        }

        if (questionsToAdd.isNotEmpty()) {
            val combined = active.questions + questionsToAdd
            val updatedPaper = active.copy(
                questions = combined,
                quickAnswersCount = combined.count { it.correctAnswer != null },
                explanationsCount = combined.count { !it.explanation.isNullOrBlank() }
            )
            schedulePaperAutoSave(updatedPaper)
        }

        val msg = if (duplicatesSkipped > 0) {
            "Added ${questionsToAdd.size} questions (${duplicatesSkipped} duplicates skipped)"
        } else {
            "Added ${questionsToAdd.size} questions"
        }
        _statusMessage.value = msg
        return Pair(questionsToAdd.size, duplicatesSkipped)
    }

    fun updateQuestion(updatedQ: McqQuestion) {
        val active = _currentPaper.value ?: return
        val updatedQuestions = active.questions.map { if (it.num == updatedQ.num) updatedQ else it }
        val updatedPaper = active.copy(
            questions = updatedQuestions,
            quickAnswersCount = updatedQuestions.count { it.correctAnswer != null },
            explanationsCount = updatedQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
    }

    fun batchUpdateKeysAndExplanations(fixes: List<Pair<Int, Pair<String, String>>>) {
        val active = _currentPaper.value ?: return
        val fixMap = fixes.associate { it.first to it.second }
        val updatedQuestions = active.questions.map { q ->
            val fix = fixMap[q.num]
            if (fix != null) {
                q.copy(
                    correctAnswer = fix.first,
                    explanation = if (fix.second.isNotBlank()) fix.second else q.explanation
                )
            } else q
        }
        val updatedPaper = active.copy(
            questions = updatedQuestions,
            quickAnswersCount = updatedQuestions.count { it.correctAnswer != null },
            explanationsCount = updatedQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        _statusMessage.value = "Updated ${fixes.size} answer keys and explanations"
    }

    /**
     * Parses raw pasted answer keys, detailed explanations, or combined tables,
     * and merges them into the current active paper matching by question number.
     * Supports arbitrary question number subsets (e.g. 1..N, middle missing Q25..Q40, etc.).
     * Returns Pair(answersUpdatedCount, explanationsUpdatedCount).
     */
    fun bulkMergeAnswersAndExplanations(rawText: String): Pair<Int, Int> {
        val active = _currentPaper.value ?: return Pair(0, 0)
        val sanitized = McqParser.sanitizePastedText(rawText)
        val (parsedAnswers, parsedExplanations, parsedTypes) = McqParser.parseAnswersAndExplanations(sanitized)
        if (parsedAnswers.isEmpty() && parsedExplanations.isEmpty()) {
            _statusMessage.value = "No answer keys or explanations found in pasted text"
            return Pair(0, 0)
        }

        var ansUpdated = 0
        var expUpdated = 0

        val updatedQuestions = active.questions.map { q ->
            val newAns = parsedAnswers[q.num]
            val newExp = parsedExplanations[q.num]
            val newType = parsedTypes[q.num]
            var qCopy = q

            if (newAns != null) {
                if (qCopy.correctAnswer != newAns) ansUpdated++
                qCopy = qCopy.copy(correctAnswer = newAns)
            }
            if (!newExp.isNullOrBlank()) {
                if (qCopy.explanation != newExp) expUpdated++
                qCopy = qCopy.copy(explanation = newExp)
            }
            if (!newType.isNullOrBlank() && qCopy.questionType == null) {
                qCopy = qCopy.copy(questionType = newType)
            }
            qCopy
        }

        val updatedPaper = active.copy(
            questions = updatedQuestions,
            quickAnswersCount = updatedQuestions.count { it.correctAnswer != null },
            explanationsCount = updatedQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        _statusMessage.value = "Bulk merged: $ansUpdated answer keys and $expUpdated explanations updated"
        return Pair(ansUpdated, expUpdated)
    }

    fun deleteQuestion(qNum: Int) {
        val active = _currentPaper.value ?: return
        val filtered = active.questions.filter { it.num != qNum }
        val renumbered = filtered.mapIndexed { idx, q -> q.copy(num = idx + 1) }
        val updatedPaper = active.copy(
            questions = renumbered,
            quickAnswersCount = renumbered.count { it.correctAnswer != null },
            explanationsCount = renumbered.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        _statusMessage.value = "Question Q$qNum deleted"
    }

    fun duplicateQuestion(q: McqQuestion) {
        val active = _currentPaper.value ?: return
        val newQ = q.copy(
            num = active.questions.size + 1,
            question = "${q.question} (Copy)"
        )
        val updatedList = active.questions + newQ
        val updatedPaper = active.copy(
            questions = updatedList,
            quickAnswersCount = updatedList.count { it.correctAnswer != null },
            explanationsCount = updatedList.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        _statusMessage.value = "Duplicated as Q${newQ.num}"
    }

    fun moveQuestion(fromIndex: Int, directionUp: Boolean) {
        val active = _currentPaper.value ?: return
        val targetIndex = if (directionUp) fromIndex - 1 else fromIndex + 1
        if (targetIndex < 0 || targetIndex >= active.questions.size) return

        val mutable = active.questions.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(targetIndex, item)

        val renumbered = mutable.mapIndexed { idx, q -> q.copy(num = idx + 1) }
        val updatedPaper = active.copy(questions = renumbered)
        schedulePaperAutoSave(updatedPaper)
    }

    fun restorePaperQuestions(restoredQuestions: List<McqQuestion>) {
        val active = _currentPaper.value ?: return
        val updatedPaper = active.copy(
            questions = restoredQuestions,
            quickAnswersCount = restoredQuestions.count { it.correctAnswer != null },
            explanationsCount = restoredQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        _statusMessage.value = "Edits discarded"
    }

    fun saveAllPaperQuestions(savedQuestions: List<McqQuestion>) {
        val active = _currentPaper.value ?: return
        val updatedPaper = active.copy(
            questions = savedQuestions,
            quickAnswersCount = savedQuestions.count { it.correctAnswer != null },
            explanationsCount = savedQuestions.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        _statusMessage.value = "Changes confirmed & saved"
    }

    fun addNewQuestion() {
        val active = _currentPaper.value ?: QuestionPaper(
            metadata = PaperMetadata(title = "New Assessment", subject = "General Knowledge"),
            questions = emptyList()
        )
        val nextNum = active.questions.size + 1
        val newQ = McqQuestion(
            num = nextNum,
            question = "Enter new question statement here...",
            options = QuestionOptions(
                a = "First option",
                b = "Second option",
                c = "Third option",
                d = "Fourth option"
            ),
            correctAnswer = "A",
            explanation = "Pedagogical explanation for the correct option.",
            questionType = "Direct Fact"
        )
        val updatedList = active.questions + newQ
        val updatedPaper = active.copy(
            questions = updatedList,
            quickAnswersCount = updatedList.count { it.correctAnswer != null },
            explanationsCount = updatedList.count { !it.explanation.isNullOrBlank() }
        )
        schedulePaperAutoSave(updatedPaper)
        _statusMessage.value = "Added Question Q$nextNum"
    }

    fun updatePaperMetadata(
        title: String,
        subject: String,
        topic: String,
        setNumber: String,
        rollNumber: String? = null,
        bookletNumber: String? = null,
        durationMinutes: Int? = null,
        positiveMarks: Double? = null,
        negativeMarks: Double? = null,
        unattendedMarks: Double? = null,
        manualCategory: String? = null,
        msqScoringPolicy: MsqScoringPolicy? = null
    ) {
        val active = _currentPaper.value ?: return
        val cleanTitle = title.trim().ifBlank { "MCQ Practice Set" }
        val cleanSubject = subject.trim().ifBlank { "General Studies" }
        val cleanTopic = topic.trim()
        val rawSet = setNumber.trim().ifBlank { active.metadata.setNumber.ifBlank { "01" } }
        val setDigits = rawSet.filter { it.isDigit() }
        val cleanSet = if (setDigits.isNotEmpty() && setDigits.length <= 4) {
            val n = setDigits.toIntOrNull() ?: 1
            String.format(java.util.Locale.US, "%02d", n)
        } else rawSet
        val cleanRoll = rollNumber?.filter { it.isDigit() }?.take(10)?.ifBlank { null }
            ?: active.metadata.rollNumber.ifBlank { ExamNumberGenerator.generateRollNumber() }
        val cleanBooklet = bookletNumber?.filter { it.isDigit() }?.take(7)?.ifBlank { null }
            ?: active.metadata.bookletNumber.ifBlank { ExamNumberGenerator.generateBookletNumber() }

        val resolvedFolder = findFolderByPath(cleanSubject)
            ?: if (cleanSubject.replace("//", "\u0000").let { it.contains("/") || it.contains(">") }) {
                resolveOrCreateFolderPath(cleanSubject)
            } else null
        val targetFolderId = resolvedFolder?.id ?: active.metadata.folderId

        val finalDuration = durationMinutes ?: active.metadata.durationMinutes
        val finalPosMarks = positiveMarks ?: active.metadata.positiveMarks
        val finalNegMarks = negativeMarks ?: active.metadata.negativeMarks
        val finalUnkMarks = unattendedMarks ?: active.metadata.unattendedMarks
        val finalCategory = manualCategory?.trim() ?: active.metadata.manualCategory
        val finalMsqPolicy = msqScoringPolicy ?: active.metadata.msqScoringPolicy

        val newMetadata = active.metadata.copy(
            title = cleanTitle,
            subject = cleanSubject,
            topic = cleanTopic,
            setNumber = cleanSet,
            rollNumber = cleanRoll,
            bookletNumber = cleanBooklet,
            folderId = targetFolderId,
            manualCategory = finalCategory,
            durationMinutes = finalDuration,
            positiveMarks = finalPosMarks,
            negativeMarks = finalNegMarks,
            unattendedMarks = finalUnkMarks,
            msqScoringPolicy = finalMsqPolicy
        )
        val updatedPaper = active.copy(metadata = newMetadata)

        sessionCoordinator.applyMetadataToExamConfig(updatedPaper)

        val oldTitle = active.metadata.title
        val linkedId = _currentPaperEntityId.value ?: (if (active.id > 0L) active.id else null)
        if (linkedId != null && linkedId > 0L && msqScoringPolicy != null) {
            appPreferences.setPaperMsqPolicy(linkedId, finalMsqPolicy)
        }
        schedulePaperAutoSave(updatedPaper)
        if (linkedId != null && oldTitle.isNotBlank() && oldTitle != cleanTitle) {
            syncLinkedKnowledgeSetTitles(linkedId, oldTitle, cleanTitle)
        }
        _statusMessage.value = "Updated: $cleanTitle ($cleanSet)"
    }

    // --- Loading & Parsing Papers ---

    fun parseAndSetPaper(
        text: String,
        customTitle: String? = null,
        customSubject: String? = null,
        customTopic: String? = null,
        customSetNumber: String? = null,
        customRollNumber: String? = null,
        customBookletNumber: String? = null,
        customFolderId: String? = null,
        customDurationMinutes: Int? = null,
        customPositiveMarks: Double? = null,
        customNegativeMarks: Double? = null,
        customUnattendedMarks: Double? = null,
        customManualCategory: String? = null,
        customMsqScoringPolicy: MsqScoringPolicy? = null
    ) {
        // Immediately cancel any running or scheduled auto-save debounces and decouple active paper ID
        paperDebounceJob?.cancel()
        paperDebounceJob = null
        inputDebounceJob?.cancel()
        inputDebounceJob = null
        _currentPaperEntityId.value = null

        viewModelScope.launch(Dispatchers.Default) {
            val result = McqParser.parseWithResult(text)
            val parsed = result.paper
            val rawCustomSet = if (!customSetNumber.isNullOrBlank()) customSetNumber.trim() else parsed.metadata.setNumber
            val customDigits = rawCustomSet.filter { it.isDigit() }
            val formattedSet = if (customDigits.isNotEmpty() && customDigits.length <= 4) {
                val n = customDigits.toIntOrNull() ?: 1
                String.format(java.util.Locale.US, "%02d", n)
            } else rawCustomSet

            val finalRoll = if (!customRollNumber.isNullOrBlank()) customRollNumber.trim() else parsed.metadata.rollNumber
            val finalBooklet = if (!customBookletNumber.isNullOrBlank()) customBookletNumber.trim() else parsed.metadata.bookletNumber
            val rawSubject = if (!customSubject.isNullOrBlank()) customSubject.trim() else parsed.metadata.subject

            // Automatically resolve single-level or multi-level folder hierarchies (e.g. UPSC CSE > Prelims > GS 1)
            val effectiveFolderId: String? = if (!customFolderId.isNullOrBlank()) {
                customFolderId.trim()
            } else if (rawSubject.isNotBlank() &&
                !rawSubject.equals("General", ignoreCase = true) &&
                !rawSubject.equals("General Studies", ignoreCase = true)
            ) {
                val placeholder = "\u0000LITERAL_SLASH\u0000"
                val normalizedCheck = rawSubject.replace("//", placeholder)
                findFolderByPath(rawSubject)?.id ?: if (normalizedCheck.contains("/") || normalizedCheck.contains(">")) {
                    resolveOrCreateFolderPath(rawSubject)?.id ?: parsed.metadata.folderId
                } else {
                    parsed.metadata.folderId
                }
            } else {
                parsed.metadata.folderId
            }

            val resolvedFolderPath = effectiveFolderId?.let { id ->
                if (folderCoordinator.folders.value.any { it.id == id }) getFullFolderPath(id) else null
            }
            val finalSubject = if (customSubject.isNullOrBlank() && !resolvedFolderPath.isNullOrBlank()) {
                resolvedFolderPath
            } else {
                rawSubject
            }

            val existing = paperDao.findPaperByRawText(text.trim())
            val allExistingPapers = if (existing == null && customSetNumber.isNullOrBlank()) {
                paperDao.getAllPapers().first()
            } else {
                emptyList()
            }
            val initialFormattedSet = formattedSet.ifBlank { "01" }
            val resolvedSetForNewPaper = if (existing == null && customSetNumber.isNullOrBlank()) {
                val destPapers = allExistingPapers.filter { p ->
                    paperBelongsToDestination(
                        paper = p,
                        subject = finalSubject,
                        targetFolderId = effectiveFolderId,
                        folders = folderCoordinator.folders.value
                    )
                }
                val hasCollision = destPapers.any { isSetNumberMatch(it.setNumber, initialFormattedSet) }
                if (hasCollision || (initialFormattedSet == "01" && destPapers.isNotEmpty())) {
                    computeNextSetForSubject(
                        subject = finalSubject,
                        papers = allExistingPapers,
                        targetFolderId = effectiveFolderId,
                        folders = folderCoordinator.folders.value
                    )
                } else {
                    initialFormattedSet
                }
            } else {
                initialFormattedSet
            }

            val activeConfig = sessionCoordinator.examConfig.value
            val effectiveDuration = customDurationMinutes ?: activeConfig.durationMinutes.takeIf { it > 0 } ?: 60
            val effectivePositiveMarks = customPositiveMarks ?: activeConfig.positiveMarks.takeIf { it > 0.0 } ?: 4.0
            val effectiveNegativeMarks = customNegativeMarks ?: activeConfig.negativeMarks.takeIf { it >= 0.0 } ?: 1.0
            val effectiveUnattendedMarks = customUnattendedMarks ?: activeConfig.unattendedMarks.takeIf { it >= 0.0 } ?: 0.0
            val effectiveTitle = if (!customTitle.isNullOrBlank()) customTitle.trim() else parsed.metadata.title
            val effectiveTopic = if (!customTopic.isNullOrBlank()) customTopic.trim() else parsed.metadata.topic
            val resolvedCategory = when {
                !customManualCategory.isNullOrBlank() && PaperCategory.fromCode(customManualCategory) != PaperCategory.AUTO ->
                    PaperCategory.fromCode(customManualCategory).code
                parsed.metadata.manualCategory.isNotBlank() -> parsed.metadata.manualCategory
                else -> inferDefaultPaperCategory(
                    title = effectiveTitle,
                    subject = finalSubject,
                    topic = effectiveTopic,
                    setNumber = resolvedSetForNewPaper,
                    questionCount = parsed.questions.size
                ).code
            }

            val resolvedMsqPolicy = customMsqScoringPolicy
                ?: if (existing != null) appPreferences.getPaperMsqPolicy(existing.id)
                else if (parsed.metadata.msqScoringPolicy != MsqScoringPolicy.ALL_OR_NOTHING) parsed.metadata.msqScoringPolicy
                else appPreferences.getDefaultMsqScoringPolicy()

            val finalMetadata = parsed.metadata.copy(
                title = effectiveTitle,
                subject = finalSubject,
                topic = effectiveTopic,
                setNumber = resolvedSetForNewPaper,
                folderId = effectiveFolderId,
                manualCategory = resolvedCategory,
                rollNumber = finalRoll,
                bookletNumber = finalBooklet,
                durationMinutes = effectiveDuration,
                positiveMarks = effectivePositiveMarks,
                negativeMarks = effectiveNegativeMarks,
                unattendedMarks = effectiveUnattendedMarks,
                msqScoringPolicy = resolvedMsqPolicy
            )
            val finalPaper = parsed.copy(metadata = finalMetadata)

            if (finalPaper.questions.isEmpty()) {
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "No valid questions detected. Please verify your format (JSON array or Q1. (A)..(D))."
                }
                return@launch
            }

            val entityId: Long = if (existing != null) {
                // When an existing set is re-saved or moved to another folder, preserve its existing set number
                // so it remains tightly coupled to booklet and roll numbers
                val preservedSet = if (!customSetNumber.isNullOrBlank()) formattedSet else (if (existing.setNumber.isNotBlank()) existing.setNumber else finalMetadata.setNumber)
                val updated = existing.copy(
                    title = finalMetadata.title,
                    subject = finalMetadata.subject,
                    topic = finalMetadata.topic,
                    setNumber = preservedSet,
                    questionCount = finalPaper.questions.size,
                    answerKeyCount = finalPaper.quickAnswersCount,
                    explanationCount = finalPaper.explanationsCount,
                    folderId = finalMetadata.folderId ?: existing.folderId,
                    manualCategory = if (!customManualCategory.isNullOrBlank()) resolvedCategory else existing.manualCategory.ifBlank { resolvedCategory },
                    rollNumber = if (!customRollNumber.isNullOrBlank()) customRollNumber.trim() else (if (existing.rollNumber.isNotBlank()) existing.rollNumber else finalMetadata.rollNumber),
                    bookletNumber = if (!customBookletNumber.isNullOrBlank()) customBookletNumber.trim() else (if (existing.bookletNumber.isNotBlank()) existing.bookletNumber else finalMetadata.bookletNumber),
                    durationMinutes = effectiveDuration,
                    positiveMarks = effectivePositiveMarks,
                    negativeMarks = effectiveNegativeMarks,
                    unattendedMarks = effectiveUnattendedMarks,
                    updatedAt = System.currentTimeMillis()
                )
                paperDao.updatePaper(updated)
                if (existing.title.isNotBlank() && existing.title != finalMetadata.title) {
                    syncLinkedKnowledgeSetTitles(existing.id, existing.title, finalMetadata.title)
                }
                existing.id
            } else if (finalPaper.questions.isNotEmpty()) {
                val newEntity = PaperEntity(
                    title = finalMetadata.title,
                    subject = finalMetadata.subject,
                    topic = finalMetadata.topic,
                    setNumber = finalMetadata.setNumber,
                    exam = finalMetadata.exam,
                    questionCount = finalPaper.questions.size,
                    answerKeyCount = finalPaper.quickAnswersCount,
                    explanationCount = finalPaper.explanationsCount,
                    rawText = text.trim(),
                    folderId = finalMetadata.folderId,
                    manualCategory = resolvedCategory,
                    rollNumber = finalMetadata.rollNumber,
                    bookletNumber = finalMetadata.bookletNumber,
                    durationMinutes = effectiveDuration,
                    positiveMarks = effectivePositiveMarks,
                    negativeMarks = effectiveNegativeMarks,
                    unattendedMarks = effectiveUnattendedMarks
                )
                paperDao.insertPaper(newEntity)
            } else {
                0L
            }

            if (entityId > 0) {
                appPreferences.setLastActivePaperId(entityId)
                if (customMsqScoringPolicy != null || resolvedMsqPolicy != MsqScoringPolicy.ALL_OR_NOTHING) {
                    appPreferences.setPaperMsqPolicy(entityId, resolvedMsqPolicy)
                }
            }
            appPreferences.setDraftRawText(text)

            val freshSavedEntity = if (entityId > 0) paperDao.getPaperById(entityId) else null

            withContext(Dispatchers.Main) {
                if (freshSavedEntity != null) {
                    _lastOpenedPaper.value = freshSavedEntity
                }
                val savedPaperCopy = finalPaper.copy(id = entityId)
                _currentPaperEntityId.value = if (entityId > 0) entityId else null
                _currentPaper.value = savedPaperCopy
                _rawInputText.value = text
                _parseResult.value = result
                sessionCoordinator.resetSessionOnParseAndSet(savedPaperCopy)
                _autoSaveStatus.value = AutoSaveStatus.SAVED
                updateTimestamp()
                _statusMessage.value = "Loaded ${finalPaper.questions.size} questions successfully!"
            }
        }
    }

    fun loadSavedPaper(entity: PaperEntity, onComplete: (() -> Unit)? = null) {
        // Cancel pending debounced autosaves and any superseded paper-load job
        paperDebounceJob?.cancel()
        paperDebounceJob = null
        inputDebounceJob?.cancel()
        inputDebounceJob = null
        loadPaperJob?.cancel()

        _isLoadingPaper.value = true
        _currentPaperEntityId.value = entity.id
        // Immediately synchronize timer limits and countdown to prevent lag/stale timer display
        val initialMinutes = if (entity.durationMinutes > 0) entity.durationMinutes else 60
        sessionCoordinator.applyPreLoadDuration(initialMinutes)

        val job = viewModelScope.launch(Dispatchers.Default) {
            try {
                loadSavedPaperInternal(entity)
                withContext(Dispatchers.Main) {
                    _isLoadingPaper.value = false
                    onComplete?.invoke()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    _isLoadingPaper.value = false
                }
            }
        }
        loadPaperJob = job
    }

    private suspend fun loadSavedPaperInternal(entity: PaperEntity) {
        val freshEntity = if (entity.id > 0) {
            paperDao.getPaperById(entity.id) ?: entity
        } else {
            entity
        }
        val result = parsePaperWithCache(freshEntity)
        val finalRoll = if (freshEntity.rollNumber.isNotBlank()) freshEntity.rollNumber else ExamNumberGenerator.generateRollNumber()
        val finalBooklet = if (freshEntity.bookletNumber.isNotBlank()) freshEntity.bookletNumber else ExamNumberGenerator.generateBookletNumber()
        val savedDuration = if (freshEntity.durationMinutes > 0) freshEntity.durationMinutes else 60
        val savedPositive = if (freshEntity.positiveMarks > 0.0) freshEntity.positiveMarks else 4.0
        val savedNegative = if (freshEntity.negativeMarks >= 0.0) freshEntity.negativeMarks else 1.0
        val savedUnattended = if (freshEntity.unattendedMarks >= 0.0) freshEntity.unattendedMarks else 0.0
        val savedMsqPolicy = appPreferences.getPaperMsqPolicy(freshEntity.id)

        val parsed = result.paper.copy(
            id = freshEntity.id,
            metadata = PaperMetadata(
                id = "paper-${freshEntity.id}",
                title = freshEntity.title,
                subject = freshEntity.subject,
                topic = freshEntity.topic,
                setNumber = freshEntity.setNumber.ifBlank { "Set 1" },
                exam = freshEntity.exam,
                folderId = freshEntity.folderId,
                manualCategory = freshEntity.manualCategory,
                rollNumber = finalRoll,
                bookletNumber = finalBooklet,
                durationMinutes = savedDuration,
                positiveMarks = savedPositive,
                negativeMarks = savedNegative,
                unattendedMarks = savedUnattended,
                msqScoringPolicy = savedMsqPolicy,
                createdAt = freshEntity.createdAt
            )
        )
        val unsubmittedAttempt = paperDao.getLatestUnsubmittedAttempt(freshEntity.id)
        appPreferences.setLastActivePaperId(freshEntity.id)

        if (freshEntity.rollNumber.isBlank() || freshEntity.bookletNumber.isBlank()) {
            val updatedWithNumbers = freshEntity.copy(
                rollNumber = finalRoll,
                bookletNumber = finalBooklet
            )
            paperDao.updatePaper(updatedWithNumbers)
            _lastOpenedPaper.value = updatedWithNumbers
        }

        withContext(Dispatchers.Main) {
            _lastOpenedPaper.value = freshEntity
            _currentPaperEntityId.value = freshEntity.id
            _currentPaper.value = parsed
            // Keep creator tab clean so opening a paper does not overwrite user's creator draft
            _parseResult.value = result

            sessionCoordinator.applyLoadedPaperSession(
                paper = parsed,
                entityTitle = entity.title,
                entitySubject = entity.subject,
                entitySetNumber = entity.setNumber,
                unsubmittedAttempt = unsubmittedAttempt
            )
            _autoSaveStatus.value = AutoSaveStatus.SAVED
            val savedTimestamp = if (freshEntity.updatedAt > 0) freshEntity.updatedAt else freshEntity.createdAt
            val format = SimpleDateFormat("HH:mm", Locale.getDefault())
            _lastSavedTime.value = format.format(Date(if (savedTimestamp > 0) savedTimestamp else System.currentTimeMillis()))
            _statusMessage.value = "Loaded: ${entity.title}"
        }

        loadAttemptHistory(entity.id)
    }

    fun loadStarterSample(key: String) {
        val (text, fallbackSubject) = when (key.lowercase()) {
            "civil", "engineering", "gate" -> Pair(SampleData.SAMPLE_CIVIL_MIXED_PATTERN, "Civil & Environmental Engineering")
            "bio" -> Pair(SampleData.SAMPLE_BIOLOGY_ADVANCED, "Biological Sciences")
            "patterns" -> Pair(SampleData.SAMPLE_NEXT_PATTERN, "Advanced MCQs")
            "hangul", "korean" -> Pair(SampleData.SAMPLE_KOREAN_EXAM, "World Languages")
            "hindi" -> Pair(SampleData.SAMPLE_HINDI_PAPER, "Hindi Literature & Grammar")
            "upsc", "mock" -> Pair(SampleData.SAMPLE_UPSC_GS1_FULL_MOCK_1, "UPSC CSE")
            else -> Pair(SampleData.SAMPLE_CIVIL_MIXED_PATTERN, "Civil & Environmental Engineering")
        }
        parseAndSetPaper(
            text = text,
            customSubject = fallbackSubject
        )
        // Switch immediately to Master View (Tab 1) so loaded questions are visible right away
        _selectedTab.value = 1
    }

    fun loadSample(key: String) = loadStarterSample(key)

    fun loadSample(index: Int) {
        val key = when (index) {
            0 -> "civil"
            1 -> "hindi"
            2 -> "hangul"
            3 -> "bio"
            4 -> "patterns"
            5 -> "upsc"
            else -> "civil"
        }
        loadStarterSample(key)
    }

    fun loadCurrentPaperIntoCreator() {
        val paper = _currentPaper.value ?: return
        val raw = if (paper.rawText.isNotBlank()) paper.rawText else McqParser.reconstructToRaw(paper)
        _rawInputText.value = raw
        _parseResult.value = McqParser.parseWithResult(raw)
        _statusMessage.value = "Loaded active paper into Creator workspace"
    }

    fun startNewBlankDraft() {
        _rawInputText.value = ""
        _parseResult.value = null
        appPreferences.setDraftRawText("")
        _statusMessage.value = "Started new blank creator draft"
    }

    // --- URI Load, JSON/Text/CSV Import & Export, OMR Match & Psychometrics (delegated to ExamPaperExportImportCoordinator) ---

    fun loadFromUri(
        uri: Uri,
        customTitle: String? = null,
        customSubject: String? = null,
        customTopic: String? = null,
        customSetNumber: String? = null,
        customFolderId: String? = null
    ) = exportImportCoordinator.loadFromUri(uri, customTitle, customSubject, customTopic, customSetNumber, customFolderId)

    fun importPaperFromJson(jsonStr: String): Boolean =
        exportImportCoordinator.importPaperFromJson(jsonStr)

    fun findMatchingPaperForScannedSheet(bookletNumber: String, setCode: String, rollNumber: String): PaperEntity? =
        exportImportCoordinator.findMatchingPaperForScannedSheet(bookletNumber, setCode, rollNumber)

    fun exportScannedOmrEvaluationJson(
        result: OmrVisionProcessor.OmrScanOutput,
        paper: QuestionPaper,
        candidateRollNumber: String? = null,
        candidateBookletNumber: String? = null,
        candidateBookletCode: String? = null
    ): String = exportImportCoordinator.exportScannedOmrEvaluationJson(
        result = result,
        paper = paper,
        candidateRollNumber = candidateRollNumber,
        candidateBookletNumber = candidateBookletNumber,
        candidateBookletCode = candidateBookletCode
    )

    fun exportCurrentPaperAsJson(): String? = exportImportCoordinator.exportCurrentPaperAsJson()

    fun exportAllPapersAsJson(): String? = exportImportCoordinator.exportAllPapersAsJson()

    fun exportSelectedPapersAsJson(selectedPaperIds: Set<Long>): String? =
        exportImportCoordinator.exportSelectedPapersAsJson(selectedPaperIds)

    fun exportFolderPapersAsJson(folderId: String): String? =
        exportImportCoordinator.exportFolderPapersAsJson(folderId)

    fun exportFolderPapersAsFormattedText(folderId: String): String? =
        exportImportCoordinator.exportFolderPapersAsFormattedText(folderId)

    fun exportSubtreeAsJson(folderId: String): String? =
        exportImportCoordinator.exportSubtreeAsJson(folderId)

    fun exportSubtreeAsFormattedText(folderId: String): String? =
        exportImportCoordinator.exportSubtreeAsFormattedText(folderId)

    fun exportSinglePaperAsJson(paper: PaperEntity): String =
        exportImportCoordinator.exportSinglePaperAsJson(paper)

    fun exportPapersAsFormattedText(selectedPaperIds: Set<Long>? = null): String? =
        exportImportCoordinator.exportPapersAsFormattedText(selectedPaperIds)

    suspend fun importMultiplePapersFromJson(jsonStr: String): Pair<Int, Int> =
        exportImportCoordinator.importMultiplePapersFromJson(jsonStr)

    fun batchValidateUris(uris: List<Uri>, onResult: (List<BatchImportItem>) -> Unit) =
        exportImportCoordinator.batchValidateUris(uris, onResult)

    fun batchValidateJsonString(jsonStr: String, sourceName: String = "Pasted JSON", onResult: (List<BatchImportItem>) -> Unit) =
        exportImportCoordinator.batchValidateJsonString(jsonStr, sourceName, onResult)

    suspend fun importValidatedBatch(
        items: List<BatchImportItem>,
        targetFolder: String? = null,
        sequentialCohortNumbers: Boolean = false,
        startingRollNumber: Long = 2026100001L,
        startingBookletNumber: Long = 7100001L
    ): BatchImportResult = exportImportCoordinator.importValidatedBatch(
        items = items,
        targetFolder = targetFolder,
        sequentialCohortNumbers = sequentialCohortNumbers,
        startingRollNumber = startingRollNumber,
        startingBookletNumber = startingBookletNumber
    )

    fun exportOmrCohortManifestCsv(selectedPaperIds: List<Long>? = null): String =
        exportImportCoordinator.exportOmrCohortManifestCsv(selectedPaperIds)

    fun generatePsychometricReport(
        targetPaperId: Long? = null,
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): PsychometricEngine.CohortPsychometricReport? = exportImportCoordinator.generatePsychometricReport(
        targetPaperId = targetPaperId,
        paperOverride = paperOverride,
        forceSimulation = forceSimulation,
        allowSimulationFallback = allowSimulationFallback
    )

    fun exportPsychometricReportCsv(
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): String = exportImportCoordinator.exportPsychometricReportCsv(paperOverride, forceSimulation, allowSimulationFallback)

    fun exportCandidateScorecardsCsv(
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): String = exportImportCoordinator.exportCandidateScorecardsCsv(paperOverride, forceSimulation, allowSimulationFallback)

    fun getCandidateSubmissions(
        targetPaperId: Long? = null,
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): List<PsychometricEngine.CandidateSubmission> = exportImportCoordinator.getCandidateSubmissions(
        targetPaperId = targetPaperId,
        paperOverride = paperOverride,
        forceSimulation = forceSimulation,
        allowSimulationFallback = allowSimulationFallback
    )

    fun exportSingleStudentReportCard(
        candidate: PsychometricEngine.CandidateScorecard,
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): String = exportImportCoordinator.exportSingleStudentReportCard(
        candidate = candidate,
        paperOverride = paperOverride,
        forceSimulation = forceSimulation,
        allowSimulationFallback = allowSimulationFallback
    )

    fun exportAllStudentReportCardsText(
        paperOverride: QuestionPaper? = null,
        forceSimulation: Boolean = false,
        allowSimulationFallback: Boolean = true
    ): String = exportImportCoordinator.exportAllStudentReportCardsText(
        paperOverride = paperOverride,
        forceSimulation = forceSimulation,
        allowSimulationFallback = allowSimulationFallback
    )

    // --- Folders Management & Classification (delegated to FolderHierarchyCoordinator) ---

    fun createFolderDirect(name: String, color: String, parentId: String? = null): FolderItem? =
        folderCoordinator.createFolderDirect(name, color, parentId)

    fun createFolder(name: String, color: String, parentId: String? = null): FolderItem? =
        folderCoordinator.createFolder(name, color, parentId)

    fun getSubfolders(parentId: String?): List<FolderItem> = folderCoordinator.getSubfolders(parentId)

    fun getAllDescendantFolderIds(folderId: String): Set<String> = folderCoordinator.getAllDescendantFolderIds(folderId)

    fun getBreadcrumbPath(folderId: String?): List<FolderItem> = folderCoordinator.getBreadcrumbPath(folderId)

    fun getFullFolderPath(folderId: String?): String = folderCoordinator.getFullFolderPath(folderId)

    fun renameFolder(folderId: String, newName: String): Boolean = folderCoordinator.renameFolder(folderId, newName)

    fun recolorFolder(folderId: String, newColor: String) = folderCoordinator.recolorFolder(folderId, newColor)

    fun reparentFolder(folderId: String, newParentId: String?): Boolean =
        folderCoordinator.reparentFolder(folderId, newParentId)

    fun deleteFolder(folderId: String) = folderCoordinator.deleteFolder(folderId)

    fun duplicateFolder(
        sourceFolderId: String,
        newName: String,
        includePapers: Boolean = true,
        includeSubfolders: Boolean = true
    ): Boolean = folderCoordinator.duplicateFolder(sourceFolderId, newName, includePapers, includeSubfolders)

    fun assignPaperToFolder(paper: PaperEntity, folderId: String?, displaySubject: String) =
        folderCoordinator.assignPaperToFolder(paper, folderId, displaySubject)

    fun assignPaperToFolder(paper: PaperEntity, folderName: String) =
        folderCoordinator.assignPaperToFolder(paper, folderName)

    fun movePapersToFolder(paperIds: Set<Long>, folderId: String?, displaySubject: String) =
        folderCoordinator.movePapersToFolder(paperIds, folderId, displaySubject)

    fun updatePaperCategory(paperId: Long, category: PaperCategory) =
        folderCoordinator.updatePaperCategory(paperId, category)

    fun batchUpdatePaperCategory(paperIds: Set<Long>, category: PaperCategory) =
        folderCoordinator.batchUpdatePaperCategory(paperIds, category)

    // --- Knowledge Sets Studio CRUD & Synergy (delegated to KnowledgeStudioCoordinator) ---

    fun openKnowledgeEditor(
        note: StudyNoteEntity? = null,
        defaultFolderId: String? = null,
        defaultCourse: String = "",
        defaultSubject: String = "",
        defaultLinkedPaperId: Long? = null,
        prefillTitle: String = "",
        prefillContent: String = "",
        defaultCollectionType: KnowledgeCollectionType = KnowledgeCollectionType.ONE_LINERS,
        defaultFormatRule: KnowledgeFormatRule? = null
    ) = knowledgeStudioCoordinator.openKnowledgeEditor(
        note = note,
        defaultFolderId = defaultFolderId,
        defaultCourse = defaultCourse,
        defaultSubject = defaultSubject,
        defaultLinkedPaperId = defaultLinkedPaperId,
        prefillTitle = prefillTitle,
        prefillContent = prefillContent,
        defaultCollectionType = defaultCollectionType,
        defaultFormatRule = defaultFormatRule
    )

    fun closeKnowledgeEditor() = knowledgeStudioCoordinator.closeKnowledgeEditor()

    fun openKnowledgeReader(noteId: Long) = knowledgeStudioCoordinator.openKnowledgeReader(noteId)

    fun closeKnowledgeReader() = knowledgeStudioCoordinator.closeKnowledgeReader()

    fun openRootKnowledgeLibrary() = knowledgeStudioCoordinator.openRootKnowledgeLibrary()

    fun closeRootKnowledgeLibrary() = knowledgeStudioCoordinator.closeRootKnowledgeLibrary()

    fun selectKnowledgeCourse(course: String?) = knowledgeStudioCoordinator.selectKnowledgeCourse(course)

    fun selectKnowledgeSubject(subject: String?) = knowledgeStudioCoordinator.selectKnowledgeSubject(subject)

    fun resolveRootFolderName(folderId: String?): String = knowledgeStudioCoordinator.resolveRootFolderName(folderId)

    fun createKnowledgeCourse(rawCourseName: String): Boolean =
        knowledgeStudioCoordinator.createKnowledgeCourse(rawCourseName)

    fun addSubjectToKnowledgeCourse(courseName: String, rawSubjectName: String): Boolean =
        knowledgeStudioCoordinator.addSubjectToKnowledgeCourse(courseName, rawSubjectName)

    fun renameKnowledgeCourse(oldCourse: String, newCourse: String) =
        knowledgeStudioCoordinator.renameKnowledgeCourse(oldCourse, newCourse)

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

    fun openAddQuestionOverlay() {
        _isAddQuestionOverlayOpen.value = true
    }

    fun closeAddQuestionOverlay() {
        _isAddQuestionOverlayOpen.value = false
    }

    fun saveStudyNote(
        id: Long = 0L,
        title: String,
        subject: String,
        sourceAi: String,
        rawContent: String,
        folderId: String?,
        collectionType: KnowledgeCollectionType = KnowledgeCollectionType.ONE_LINERS,
        customLabel: String = "",
        linkedPaperId: Long? = null,
        formatRule: KnowledgeFormatRule = KnowledgeFormatRule(collectionType = collectionType),
        course: String = "",
        onSaved: (Long) -> Unit = {}
    ) = knowledgeStudioCoordinator.saveStudyNote(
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
        course = course,
        onSaved = onSaved
    )

    fun appendToStudyNote(
        noteId: Long,
        rawAppendText: String,
        skipDuplicates: Boolean = true,
        onCompleted: (addedUnits: Int, skippedDuplicates: Int) -> Unit = { _, _ -> }
    ) = knowledgeStudioCoordinator.appendToStudyNote(noteId, rawAppendText, skipDuplicates, onCompleted)

    fun toggleStudyNoteLineBookmark(note: StudyNoteEntity, blockIndex: Int) =
        knowledgeStudioCoordinator.toggleStudyNoteLineBookmark(note, blockIndex)

    fun toggleStudyNoteBlockMastered(note: StudyNoteEntity, blockIndex: Int) =
        knowledgeStudioCoordinator.toggleStudyNoteBlockMastered(note, blockIndex)

    fun reviewFlashcard(note: StudyNoteEntity, blockIndex: Int, rating: SrsRating) =
        knowledgeStudioCoordinator.reviewFlashcard(note, blockIndex, rating)

    fun resetFlashcardSrsProgress(note: StudyNoteEntity) =
        knowledgeStudioCoordinator.resetFlashcardSrsProgress(note)

    fun deleteStudyNote(note: StudyNoteEntity) = knowledgeStudioCoordinator.deleteStudyNote(note)

    fun assignStudyNoteToFolder(noteId: Long, folderId: String?) =
        knowledgeStudioCoordinator.assignStudyNoteToFolder(noteId, folderId)

    fun createWeakAreaKnowledgeSetFromTest(
        paper: QuestionPaper,
        incorrectNums: Set<Int>,
        unattendedNums: Set<Int>,
        answers: Map<Int, String>,
        rollNumber: String? = null,
        bookletNumber: String? = null,
        bookletCode: String? = null,
        attemptId: Long? = null
    ) = knowledgeStudioCoordinator.createWeakAreaKnowledgeSetFromTest(
        paper = paper,
        incorrectNums = incorrectNums,
        unattendedNums = unattendedNums,
        answers = answers,
        rollNumber = rollNumber,
        bookletNumber = bookletNumber,
        bookletCode = bookletCode,
        attemptId = attemptId
    )

    fun syncLinkedKnowledgeSetTitles(paperId: Long, oldTitle: String, newTitle: String) =
        knowledgeStudioCoordinator.syncLinkedKnowledgeSetTitles(paperId, oldTitle, newTitle)

    fun compileActiveRecallSetForSubjectOrFolder(
        folderId: String?,
        subjectName: String,
        courseName: String = ""
    ) = knowledgeStudioCoordinator.compileActiveRecallSetForSubjectOrFolder(folderId, subjectName, courseName)

    fun openMcqDraftFromKnowledgeSet(note: StudyNoteEntity) =
        knowledgeStudioCoordinator.openMcqDraftFromKnowledgeSet(note)

    fun returnFromKnowledgeMcqDraft(): Boolean = knowledgeStudioCoordinator.returnFromKnowledgeMcqDraft()

    private fun buildQuestionPaperForExport(entity: PaperEntity): QuestionPaper {
        val parsed = McqParser.parse(entity.rawText)
        return parsed.copy(
            id = entity.id,
            metadata = PaperMetadata(
                id = "paper-${entity.id}",
                title = entity.title,
                subject = entity.subject,
                topic = entity.topic,
                setNumber = entity.setNumber.ifBlank { "Set 1" },
                exam = entity.exam,
                folderId = entity.folderId,
                manualCategory = entity.manualCategory,
                rollNumber = if (entity.rollNumber.isNotBlank()) entity.rollNumber else ExamNumberGenerator.generateRollNumber(),
                bookletNumber = if (entity.bookletNumber.isNotBlank()) entity.bookletNumber else ExamNumberGenerator.generateBookletNumber(),
                durationMinutes = if (entity.durationMinutes > 0) entity.durationMinutes else 60,
                positiveMarks = if (entity.positiveMarks > 0.0) entity.positiveMarks else 4.0,
                negativeMarks = if (entity.negativeMarks >= 0.0) entity.negativeMarks else 1.0,
                unattendedMarks = if (entity.unattendedMarks >= 0.0) entity.unattendedMarks else 0.0,
                msqScoringPolicy = appPreferences.getPaperMsqPolicy(entity.id),
                createdAt = entity.createdAt
            )
        )
    }

    // --- Backup Vault & Cloud Sync (delegated to VaultSyncCoordinator) ---

    fun refreshNetworkTimeSync() = vaultSyncCoordinator.refreshNetworkTimeSync()

    fun getCloudClientId(provider: CloudProviderType): String = vaultSyncCoordinator.getCloudClientId(provider)

    fun configureCloudClientId(provider: CloudProviderType, clientId: String) =
        vaultSyncCoordinator.configureCloudClientId(provider, clientId)

    fun startCloudOAuth(context: Context, provider: CloudProviderType) =
        vaultSyncCoordinator.startCloudOAuth(context, provider)

    fun handleOAuthRedirectUri(uri: Uri) = vaultSyncCoordinator.handleOAuthRedirectUri(uri)

    fun disconnectCloud(provider: CloudProviderType) = vaultSyncCoordinator.disconnectCloud(provider)

    fun setAutoBackupSchedule(schedule: AutoBackupSchedule) = vaultSyncCoordinator.setAutoBackupSchedule(schedule)

    fun clearBackupOpState() = vaultSyncCoordinator.clearBackupOpState()

    fun createLocalVaultSnapshot() = vaultSyncCoordinator.createLocalVaultSnapshot()

    fun deleteLocalBackupSnapshot(snapshot: BackupSnapshotEntity) =
        vaultSyncCoordinator.deleteLocalBackupSnapshot(snapshot)

    fun exportVaultToUri(uri: Uri) = vaultSyncCoordinator.exportVaultToUri(uri)

    fun shareVaultArchive(context: Context) = vaultSyncCoordinator.shareVaultArchive(context)

    fun shareTextAsFile(
        context: Context,
        content: String,
        fileName: String,
        title: String,
        mimeType: String = "application/json"
    ) = vaultSyncCoordinator.shareTextAsFile(context, content, fileName, title, mimeType)

    fun shareAllPapersAsJsonFile(
        context: Context,
        selectedPaperIds: Set<Long>? = null,
        customTitle: String? = null
    ) = vaultSyncCoordinator.shareAllPapersAsJsonFile(context, selectedPaperIds, customTitle)

    fun shareAllPapersAsTextFile(
        context: Context,
        selectedPaperIds: Set<Long>? = null,
        customTitle: String? = null
    ) = vaultSyncCoordinator.shareAllPapersAsTextFile(context, selectedPaperIds, customTitle)

    fun exportAllPapersToUriAsJson(uri: Uri, selectedPaperIds: Set<Long>? = null) =
        vaultSyncCoordinator.exportAllPapersToUriAsJson(uri, selectedPaperIds)

    fun exportAllPapersToUriAsText(uri: Uri, selectedPaperIds: Set<Long>? = null) =
        vaultSyncCoordinator.exportAllPapersToUriAsText(uri, selectedPaperIds)

    fun inspectBackupUri(uri: Uri) = vaultSyncCoordinator.inspectBackupUri(uri)

    fun inspectLocalBackupSnapshot(snapshot: BackupSnapshotEntity) =
        vaultSyncCoordinator.inspectLocalBackupSnapshot(snapshot)

    fun dismissRestorePreview() = vaultSyncCoordinator.dismissRestorePreview()

    fun confirmRestore(mode: RestoreMode, mergeAppSettings: Boolean = true) =
        vaultSyncCoordinator.confirmRestore(mode, mergeAppSettings)

    fun syncAllConnectedTargets() = vaultSyncCoordinator.syncAllConnectedTargets()

    fun exportPromptPresetsPackToUri(uri: Uri) = vaultSyncCoordinator.exportPromptPresetsPackToUri(uri)

    fun importPromptPresetsPackFromUri(uri: Uri) = vaultSyncCoordinator.importPromptPresetsPackFromUri(uri)

    fun syncVaultToCloud(provider: CloudProviderType) = vaultSyncCoordinator.syncVaultToCloud(provider)

    fun loadRemoteBackups(provider: CloudProviderType) = vaultSyncCoordinator.loadRemoteBackups(provider)

    fun restoreFromRemoteBackup(remoteFile: RemoteCloudBackupFile) =
        vaultSyncCoordinator.restoreFromRemoteBackup(remoteFile)

    fun linkAndSyncCloudFile(uri: Uri) = vaultSyncCoordinator.linkAndSyncCloudFile(uri)

    fun syncLinkedCloudFileNow() = vaultSyncCoordinator.syncLinkedCloudFileNow()

    fun restoreFromLinkedCloudFile() = vaultSyncCoordinator.restoreFromLinkedCloudFile()

    fun unlinkCloudFile() = vaultSyncCoordinator.unlinkCloudFile()

    fun findFolderByPath(path: String): FolderItem? = folderCoordinator.findFolderByPath(path)

    fun resolveOrCreateFolderPath(
        path: String,
        baseParentId: String? = null,
        preferredColor: String? = null
    ): FolderItem? = folderCoordinator.resolveOrCreateFolderPath(path, baseParentId, preferredColor)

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

    // --- Student Test Interactions & Attempt Persistence (delegated to ExamSessionCoordinator) ---

    fun selectAnswer(qNum: Int, option: String) = sessionCoordinator.selectAnswer(qNum, option)

    fun toggleMultiAnswerOption(qNum: Int, option: String) = sessionCoordinator.toggleMultiAnswerOption(qNum, option)

    fun updateTimeSpent(seconds: Long) = sessionCoordinator.updateTimeSpent(seconds)

    fun setTimerMode(mode: ExamTimerMode) = sessionCoordinator.setTimerMode(mode)

    fun setCustomTimeLimitMinutes(minutes: Int) = sessionCoordinator.setCustomTimeLimitMinutes(minutes)

    fun setShuffleOptions(enabled: Boolean) = sessionCoordinator.setShuffleOptions(enabled)

    fun onActiveExamQuestionChanged(qNum: Int?) = sessionCoordinator.onActiveExamQuestionChanged(qNum)

    fun resolveCurrentPaperPacingSummary(): AttemptPacingSummary? =
        sessionCoordinator.resolveCurrentPaperPacingSummary()

    fun syncExamTickerWithClock() = sessionCoordinator.syncExamTickerWithClock()

    fun submitExam() = sessionCoordinator.submitExam()

    fun submitScannedOmrResult(
        result: OmrVisionProcessor.OmrScanOutput,
        candidateRollNumber: String? = null,
        candidateBookletNumber: String? = null,
        candidateBookletCode: String? = null
    ) = sessionCoordinator.submitScannedOmrResult(result, candidateRollNumber, candidateBookletNumber, candidateBookletCode)

    fun startExam(questionNumbers: List<Int>? = null, customMinutes: Int? = null) =
        sessionCoordinator.startExam(questionNumbers, customMinutes)

    fun resumeExam() = sessionCoordinator.resumeExam()

    fun exitToExamOverview() = sessionCoordinator.exitToExamOverview()

    fun resetStudentExam() = sessionCoordinator.resetStudentExam()

    fun loadAttemptHistory(paperId: Long) = sessionCoordinator.loadAttemptHistory(paperId)

    fun loadOldAttempt(attempt: AttemptEntity) = sessionCoordinator.loadOldAttempt(attempt)

    fun reviewCompletedPaperAttempt(paper: PaperEntity) = sessionCoordinator.reviewCompletedPaperAttempt(paper)

    fun updateExamConfig(config: ExamConfig) = sessionCoordinator.updateExamConfig(config)

    fun deleteSavedPaper(entity: PaperEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            paperDao.deletePaper(entity)
            if (_currentPaperEntityId.value == entity.id) {
                withContext(Dispatchers.Main) {
                    _currentPaperEntityId.value = null
                }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        themePreferences.setThemeMode(mode)
    }

    fun toggleThemeMode() {
        val nextMode = when (_themeMode.value) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        setThemeMode(nextMode)
    }

    fun setColorSchemePreset(preset: ColorSchemePreset) {
        _colorSchemePreset.value = preset
        themePreferences.setColorSchemePreset(preset)
    }

    private fun updateAppearanceSettings(transform: (AppearanceSettings) -> AppearanceSettings) {
        val next = transform(_appearanceSettings.value)
        _appearanceSettings.value = next
        themePreferences.setAppearanceSettings(next)
        _customizedProfiles.value = themePreferences.getCustomizedProfiles()
    }

    fun selectAppearanceProfile(
        profile: AppearanceProfile,
        resetToDefaults: Boolean = false
    ) {
        // [DEPRECATED 2026-12-03] Reason: Unconditionally overwriting AppearanceSettings with defaultsFor(profile) wiped user customisations on profile switches. Restore saved per-profile customisations unless resetToDefaults=true. Restore if: profile switch must always discard custom overrides.
        // val next = AppearanceSettings.defaultsFor(profile)
        val next = if (resetToDefaults) {
            themePreferences.resetProfileToDefaults(profile)
        } else {
            themePreferences.getSavedSettingsForProfile(profile)
        }
        _appearanceSettings.value = next
        themePreferences.setAppearanceSettings(next)
        _customizedProfiles.value = themePreferences.getCustomizedProfiles()
    }

    fun savedSettingsForProfile(profile: AppearanceProfile): AppearanceSettings =
        themePreferences.getSavedSettingsForProfile(profile)

    fun setAppFontChoice(choice: AppFontChoice) = updateAppearanceSettings { it.copy(fontChoice = choice) }
    fun setContentDensity(density: ContentDensity) = updateAppearanceSettings { it.copy(density = density) }
    fun setCardSurfaceStyle(style: CardSurfaceStyle) = updateAppearanceSettings { it.copy(cardStyle = style) }
    fun setCornerRadiusPreset(preset: CornerRadiusPreset) = updateAppearanceSettings { it.copy(cornerRadius = preset) }
    fun setNavigationLayoutPreference(pref: NavigationLayoutPreference) = updateAppearanceSettings { it.copy(navigationLayout = pref) }
    fun setAnimationIntensity(intensity: AnimationIntensity) = updateAppearanceSettings { it.copy(animationIntensity = intensity) }
    fun setDistractionFreeReading(enabled: Boolean) = updateAppearanceSettings { it.copy(distractionFreeReading = enabled) }

    fun resetAppearanceToProfile(profile: AppearanceProfile = _appearanceSettings.value.profile) {
        selectAppearanceProfile(profile = profile, resetToDefaults = true)
    }

    fun applyAppearanceStudioSelection(
        themeMode: ThemeMode,
        colorSchemePreset: ColorSchemePreset,
        appearanceSettings: AppearanceSettings,
        fontScaleMode: AppFontScaleMode
    ) {
        _themeMode.value = themeMode
        themePreferences.setThemeMode(themeMode)
        _colorSchemePreset.value = colorSchemePreset
        themePreferences.setColorSchemePreset(colorSchemePreset)
        _appearanceSettings.value = appearanceSettings
        themePreferences.setAppearanceSettings(appearanceSettings)
        _customizedProfiles.value = themePreferences.getCustomizedProfiles()
        setFontScaleMode(fontScaleMode)
    }

    fun updateDashboardPreferences(prefs: DashboardPreferences) {
        _dashboardPreferences.value = prefs
        appPreferences.saveDashboardPreferences(prefs)
    }

    fun resetDashboardPreferences() {
        _dashboardPreferences.value = appPreferences.resetDashboardPreferences()
    }

    fun toggleCardBoxed() {
        _isCardBoxed.value = !_isCardBoxed.value
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun closeCurrentPaper() {
        clearCurrentPaper()
        if (_selectedTab.value in listOf(1, 2, 3)) {
            if (!navigateBackTab()) {
                selectTab(0, pushHistory = false)
            }
        }
    }

    fun clearCurrentPaper() {
        sessionCoordinator.clearSessionOnPaperClear()
        _currentPaper.value = null
        _currentPaperEntityId.value = null
        _rawInputText.value = ""
        appPreferences.setLastActivePaperId(-1L)
        appPreferences.setDraftRawText("")
    }

    // --- Student Test & Study Analytics Persistence (delegated to PlannerCountdownCoordinator) ---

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
