package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
// [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding()/.navigationBarsPadding() drops to 0dp on HyperOS overlays; use rememberStableSafeDrawingTopDp/BottomDp. Restore if: reverting to raw inset modifiers.
// import androidx.compose.foundation.layout.navigationBarsPadding
// import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.AppFontScaleMode
import com.example.data.PaperEntity
import com.example.data.StudyNoteEntity
import com.example.data.toQuestionPaper
import com.example.model.FolderItem
import com.example.model.QuestionPaper
import com.example.model.VocabularyLanguageVariants
import com.example.model.VoiceAnalysisUiState
import com.example.model.VoiceComparisonTolerance
import com.example.model.VoiceFolderPromptResult
import com.example.model.VoicePracticeMode
import com.example.model.VoicePromptItem
import com.example.model.VoiceSourceFilter
import com.example.ui.components.FontSizeSelectorDialog
import com.example.ui.components.RouteScrollMemoryStore
import com.example.ui.components.VoiceLocalTakesPlayerCard
import com.example.ui.components.rememberRouteScrollState
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.util.DEFAULT_MAX_VOICE_TAKES_IN_SET
import com.example.util.FolderPathHelper
import com.example.util.VoiceFluencyEngine
import com.example.util.VoiceLanguageHelper
import com.example.util.VoiceLocalAudioStore
import com.example.util.VoiceStackPlaybackQueue
import com.example.util.rememberVoiceAudioPlayer
import com.example.util.rememberVoiceSpeechSessionController
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private data class VoicePromptLoadState(
    val isLoading: Boolean = true,
    val result: VoiceFolderPromptResult = VoiceFolderPromptResult(
        prompts = emptyList(),
        skippedFormulaItems = 0,
        matchedFolderCount = 0
    )
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun VoicePracticeScreen(
    folders: List<FolderItem>,
    studyNotes: List<StudyNoteEntity>,
    papers: List<PaperEntity>,
    initialFolderId: String,
    fontScaleMode: AppFontScaleMode,
    onSelectFontScaleMode: (AppFontScaleMode) -> Unit,
    onLogStudySeconds: (Long) -> Unit = {},
    onParsePaper: (PaperEntity) -> QuestionPaper = { it.toQuestionPaper() },
    onOpenTypographyStudio: (() -> Unit)? = null,
    embeddedInTab: Boolean = false,
    onDismiss: () -> Unit,
    scrollMemory: RouteScrollMemoryStore = remember { RouteScrollMemoryStore() }
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    // [DEPRECATED 2026-11-26] Reason: Sound recording/playback (VoiceCaptureController) and online Gemini AI analysis (FirebaseVoiceAiAnalyzer) were excluded to make Speak to Test 100% sound-free and non-AI. Restore if: re-enabling WAV recording, audio playback, or cloud Gemini vocal-filler analysis.
    // val captureController = rememberVoiceCaptureController()
    // val aiAnalyzer = remember { FirebaseVoiceAiAnalyzer() }

    val speechController = rememberVoiceSpeechSessionController()
    val audioPlayer = rememberVoiceAudioPlayer()
    val sttSupported = remember(speechController) { speechController.isRecognitionAvailable }
    val postAudioSttSupported = remember(speechController) { speechController.isPostAudioTranscriptionSupported }
    var captureBehavior by remember(speechController) {
        mutableStateOf(
            when {
                speechController.isPostAudioTranscriptionSupported -> VoiceCaptureBehavior.ZERO_BEEP_STUDIO
                speechController.isRecognitionAvailable -> VoiceCaptureBehavior.LIVE_SILENT_MIC
                else -> VoiceCaptureBehavior.AUDIO_ONLY
            }
        )
    }

    var selectedFolderId by remember(initialFolderId) {
        mutableStateOf(
            if (initialFolderId.isNotBlank() && (initialFolderId == "all" || folders.any { it.id == initialFolderId })) {
                initialFolderId
            } else {
                "all"
            }
        )
    }
    var sourceFilter by remember { mutableStateOf(VoiceSourceFilter.ALL) }
    var includeFormulas by remember { mutableStateOf(true) }
    var practiceMode by remember { mutableStateOf(VoicePracticeMode.DICTATE_COMPARE) }
    var promptIndex by remember { mutableIntStateOf(0) }
    var shuffleNonce by remember { mutableIntStateOf(0) }
    var revealReference by remember { mutableStateOf(false) }
    var showDictateText by remember { mutableStateOf(true) }
    var showStudioOptions by remember { mutableStateOf(false) }
    var showReadContextDrawer by remember { mutableStateOf(false) }
    var showFolderDropdown by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var selectedLanguageOverride by rememberSaveable { mutableStateOf<String?>(null) }
    var englishVariant by rememberSaveable { mutableStateOf(VocabularyLanguageVariants.DEFAULT_ENGLISH_VARIANT) }
    var savedClips by remember { mutableStateOf(VoiceLocalAudioStore.loadClips(context)) }
    var lastRegisteredClipPath by remember { mutableStateOf<String?>(null) }
    var selectedStackClipId by remember { mutableStateOf<String?>(null) }

    fun checkMicGranted(): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    var hasMicPermission by remember { mutableStateOf(checkMicGranted()) }
    var micPermissionDenied by remember { mutableStateOf(false) }
    var micPermanentlyDenied by remember { mutableStateOf(false) }
    var autoPromptedMicOnce by rememberSaveable { mutableStateOf(false) }
    var analysisState by remember { mutableStateOf<VoiceAnalysisUiState>(VoiceAnalysisUiState.Idle) }
    var showManualInput by remember { mutableStateOf(false) }
    var manualSpokenText by remember { mutableStateOf("") }
    var comparisonTolerance by remember { mutableStateOf(VoiceComparisonTolerance.SMART_STT_TOLERANT) }

    LaunchedEffect(Unit) {
        VoiceLocalAudioStore.pruneOrphanWavs(context)
        savedClips = VoiceLocalAudioStore.loadClips(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = checkMicGranted()
                hasMicPermission = nowGranted
                if (nowGranted) {
                    micPermissionDenied = false
                    micPermanentlyDenied = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(view, speechController.status) {
        view.keepScreenOn = speechController.isSessionActive
        onDispose {
            view.keepScreenOn = false
        }
    }

    // Propagate terminal SpeechRecognizer error state cleanly into analysisState once
    LaunchedEffect(speechController.lastErrorMessage) {
        val err = speechController.lastErrorMessage
        if (!err.isNullOrBlank() && !speechController.isSessionActive) {
            showManualInput = true
            analysisState = VoiceAnalysisUiState.Error(err)
        }
    }

    val folderSuggestions = remember(folders) {
        FolderPathHelper.buildUserFolderSuggestions(folders)
    }
    val folderIdByPath = remember(folders) {
        folders.associateBy { folder ->
            FolderPathHelper.getFolderHierarchyPath(folder.id, folders).ifBlank { folder.name.trim() }
        }
    }

    val promptLoadState by produceState(
        initialValue = VoicePromptLoadState(isLoading = true),
        selectedFolderId, folders, studyNotes, papers, sourceFilter, includeFormulas
    ) {
        value = value.copy(isLoading = true)
        val built = try {
            withContext(Dispatchers.Default) {
                val buildContext = currentCoroutineContext()
                val promptCap = if (selectedFolderId == "all") 300 else 600
                VoiceFluencyEngine.buildPromptsForFolder(
                    selectedFolderId = selectedFolderId,
                    folders = folders,
                    studyNotes = studyNotes,
                    papers = papers,
                    sourceFilter = sourceFilter,
                    includeFormulas = includeFormulas,
                    maxTotalPrompts = promptCap,
                    maxPromptsPerPaper = 80,
                    maxPromptsPerNote = 100,
                    paperParser = onParsePaper,
                    onItemProcessed = { buildContext.ensureActive() }
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            VoiceFolderPromptResult(
                prompts = emptyList(),
                skippedFormulaItems = 0,
                matchedFolderCount = 0
            )
        }
        value = VoicePromptLoadState(isLoading = false, result = built)
    }

    val isBuildingPrompts = promptLoadState.isLoading
    val folderResult = promptLoadState.result

    val orderedPrompts = remember(folderResult.prompts, shuffleNonce) {
        if (shuffleNonce == 0) folderResult.prompts else folderResult.prompts.shuffled()
    }

    LaunchedEffect(orderedPrompts.size, selectedFolderId, sourceFilter, includeFormulas) {
        promptIndex = 0
        revealReference = false
        showReadContextDrawer = false
    }

    val safePromptIndex = promptIndex.coerceIn(0, (orderedPrompts.size - 1).coerceAtLeast(0))
    val currentPrompt: VoicePromptItem? = orderedPrompts.getOrNull(safePromptIndex)

    val libraryLanguages = remember(studyNotes, orderedPrompts) {
        (studyNotes.mapNotNull { it.parsedFormatRule().language.trim().takeIf { l -> l.isNotBlank() } } +
            orderedPrompts.map { it.language.trim() })
            .filter { it.isNotBlank() }
            .distinct()
    }
    val detectedPromptLanguage = currentPrompt?.language?.takeIf { it.isNotBlank() } ?: "English"
    val effectiveLanguage = remember(detectedPromptLanguage, selectedLanguageOverride) {
        VoiceLanguageHelper.normalizeLanguageDisplayName(
            selectedLanguageOverride?.takeIf { it.isNotBlank() } ?: detectedPromptLanguage
        )
    }
    val effectiveBcp47Tag = remember(effectiveLanguage, englishVariant) {
        VoiceLanguageHelper.resolveBcp47Tag(effectiveLanguage, englishVariant)
    }
    val effectiveLanguageBadge = remember(effectiveLanguage, englishVariant) {
        VoiceLanguageHelper.formatCompactLanguageBadge(effectiveLanguage, englishVariant)
    }

    val readAloudScript = remember(currentPrompt?.id, currentPrompt?.referenceSummary, currentPrompt?.formulaExpressions) {
        currentPrompt?.let { VoiceFluencyEngine.resolveReadAloudPassage(it) }.orEmpty()
    }
    val readAloudWordCount = remember(readAloudScript) {
        if (readAloudScript.isBlank()) 0 else VoiceFluencyEngine.countAlignmentWords(readAloudScript)
    }

    val biasingVocabulary = remember(currentPrompt?.id) {
        currentPrompt?.let { VoiceFluencyEngine.extractBiasingVocabulary(it) }.orEmpty()
    }
    val currentStackKey = remember(currentPrompt?.id, currentPrompt?.title) {
        currentPrompt?.let { VoiceLocalAudioStore.deriveStackKey(it.id, it.title) } ?: "default_stack"
    }
    val currentStackClips = remember(savedClips, currentStackKey) {
        VoiceStackPlaybackQueue.orderedStackClips(
            savedClips.filter { it.effectiveStackKey() == currentStackKey }
        )
    }
    val currentStackLabel = remember(currentPrompt?.id, currentPrompt?.title, currentStackKey) {
        when {
            currentPrompt == null -> "General Stack"
            currentStackKey.startsWith("note_") -> "Note Stack • ${currentPrompt.title}"
            else -> "Prompt Stack • ${currentPrompt.title}"
        }
    }

    val rerankingReferenceText = remember(currentPrompt?.id, readAloudScript, practiceMode) {
        if (practiceMode == VoicePracticeMode.DICTATE_COMPARE || practiceMode == VoicePracticeMode.READ_ALOUD) {
            readAloudScript
        } else {
            currentPrompt?.referenceSummary?.ifBlank { readAloudScript }.orEmpty()
        }
    }

    fun registerRecordedTakeIfAvailable(
        transcript: String,
        durationMs: Long,
        matchPercent: Int?,
        estimatedWpm: Int
    ) {
        val wavPath = speechController.lastRecordedWavPath ?: return
        val prompt = currentPrompt ?: return
        val updated = VoiceLocalAudioStore.addTakeToRollingSet(
            context = context,
            sourceWavPath = wavPath,
            promptId = prompt.id,
            promptTitle = prompt.title,
            languageLabel = effectiveLanguageBadge,
            durationMs = durationMs,
            transcriptPreview = transcript,
            matchPercent = matchPercent,
            estimatedWpm = estimatedWpm,
            maxTakesInSet = DEFAULT_MAX_VOICE_TAKES_IN_SET,
            stackKey = currentStackKey
        )
        savedClips = updated
        lastRegisteredClipPath = wavPath
        selectedStackClipId = updated.firstOrNull { it.filePath == wavPath }?.id
    }

    val analysisErrorFallback = stringResource(R.string.voice_analysis_error)
    fun evaluateSpokenText(
        transcript: String,
        durationMs: Long,
        engineLabel: String,
        toleranceOverride: VoiceComparisonTolerance = comparisonTolerance,
        clipPathOverride: String? = null
    ) {
        val prompt = currentPrompt ?: return
        val cleaned = transcript.trim()
        if (cleaned.isBlank()) {
            analysisState = VoiceAnalysisUiState.Error(
                "No spoken words were detected yet. Tap Start Speaking or enter text below."
            )
            return
        }
        if (durationMs >= 1000L) {
            onLogStudySeconds((durationMs / 1000L).coerceAtLeast(1L))
        }
        runCatching {
            VoiceFluencyEngine.evaluateOfflineSpeechCheck(
                spokenTranscript = cleaned,
                prompt = prompt,
                durationMs = durationMs,
                mode = practiceMode,
                engineLabel = engineLabel,
                tolerance = toleranceOverride
            )
        }.onSuccess { result ->
            analysisState = VoiceAnalysisUiState.Success(result)
            val matchPct = result.metrics.comparison?.matchPercent
            val wpm = result.metrics.estimatedWpm
            val preferredClipPath = clipPathOverride ?: lastRegisteredClipPath
            if (!preferredClipPath.isNullOrBlank() && savedClips.any { it.filePath == preferredClipPath }) {
                savedClips = VoiceLocalAudioStore.updateTakeEvaluation(
                    context = context,
                    filePath = preferredClipPath,
                    transcriptPreview = cleaned,
                    matchPercent = matchPct,
                    estimatedWpm = wpm
                )
            } else if (!speechController.lastRecordedWavPath.isNullOrBlank()) {
                registerRecordedTakeIfAvailable(
                    transcript = cleaned,
                    durationMs = result.metrics.durationMs.coerceAtLeast(durationMs),
                    matchPercent = matchPct,
                    estimatedWpm = wpm
                )
            }
        }.onFailure {
            analysisState = VoiceAnalysisUiState.Error(analysisErrorFallback)
        }
    }

    LaunchedEffect(currentPrompt?.id, selectedFolderId, sourceFilter, includeFormulas) {
        speechController.clearAll()
        audioPlayer.stopAndRelease()
        manualSpokenText = ""
        lastRegisteredClipPath = null
        showReadContextDrawer = false
        selectedStackClipId = currentStackClips.firstOrNull { it.isFinal }?.id ?: currentStackClips.lastOrNull()?.id
        if (analysisState != VoiceAnalysisUiState.Idle) {
            analysisState = VoiceAnalysisUiState.Idle
        }
    }

    val selectedFolderLabel = remember(selectedFolderId, folders) {
        if (selectedFolderId == "all") {
            "All Subject Folders"
        } else {
            FolderPathHelper.getFolderHierarchyPath(selectedFolderId, folders)
                .ifBlank { folders.firstOrNull { it.id == selectedFolderId }?.name ?: "Selected Folder" }
        }
    }

    fun transcribeSavedClipSilently(
        wavPath: String,
        durationMs: Long
    ) {
        val expectedPromptId = currentPrompt?.id ?: return
        analysisState = VoiceAnalysisUiState.Analyzing
        speechController.transcribeSavedWavFile(
            wavPath = wavPath,
            languageTag = effectiveBcp47Tag,
            languageDisplayName = effectiveLanguage,
            biasingVocabulary = biasingVocabulary,
            referenceTextForReranking = rerankingReferenceText,
            onFinished = { spoken, engineLabel ->
                if (currentPrompt?.id != expectedPromptId) return@transcribeSavedWavFile
                if (spoken.isNotBlank()) {
                    manualSpokenText = spoken
                    speechController.replaceTranscript(spoken)
                    lastRegisteredClipPath = wavPath
                    evaluateSpokenText(
                        transcript = spoken,
                        durationMs = durationMs,
                        engineLabel = engineLabel,
                        clipPathOverride = wavPath
                    )
                } else {
                    analysisState = VoiceAnalysisUiState.RecordedReady(durationMs)
                }
            }
        )
    }

    fun completeRecordedAudioTake(
        wavPath: String?,
        durationMs: Long,
        autoReadWords: Boolean
    ) {
        if (wavPath.isNullOrBlank()) {
            analysisState = VoiceAnalysisUiState.Error(
                "No audio clip could be saved. Ensure microphone access is enabled and try again."
            )
            return
        }
        registerRecordedTakeIfAvailable(
            transcript = "",
            durationMs = durationMs,
            matchPercent = null,
            estimatedWpm = 0
        )
        if (durationMs >= 1000L) {
            onLogStudySeconds((durationMs / 1000L).coerceAtLeast(1L))
        }
        if (autoReadWords && postAudioSttSupported) {
            transcribeSavedClipSilently(wavPath = wavPath, durationMs = durationMs)
        } else {
            analysisState = VoiceAnalysisUiState.RecordedReady(durationMs)
        }
    }

    fun beginMicSession(
        seedExistingText: String = "",
        behaviorOverride: VoiceCaptureBehavior = captureBehavior
    ) {
        audioPlayer.stopAndRelease()
        speechController.cancelWavTranscription()
        lastRegisteredClipPath = null
        val useAudioFirstCapture = behaviorOverride != VoiceCaptureBehavior.LIVE_SILENT_MIC
        val autoReadAfterStop = behaviorOverride == VoiceCaptureBehavior.ZERO_BEEP_STUDIO && postAudioSttSupported
        analysisState = VoiceAnalysisUiState.Recording
        speechController.startSession(
            initialSeedText = seedExistingText,
            languageTag = effectiveBcp47Tag,
            languageDisplayName = effectiveLanguage,
            biasingVocabulary = biasingVocabulary,
            referenceTextForReranking = rerankingReferenceText,
            audioOnly = useAudioFirstCapture,
            onAutoFinishOnSilence = { transcript, durMs, engine ->
                manualSpokenText = transcript
                if (useAudioFirstCapture && transcript.isBlank()) {
                    completeRecordedAudioTake(
                        wavPath = speechController.lastRecordedWavPath,
                        durationMs = durMs,
                        autoReadWords = autoReadAfterStop
                    )
                } else {
                    evaluateSpokenText(transcript, durMs, engine)
                }
            },
            onNoSpeechTimeout = { msg ->
                analysisState = VoiceAnalysisUiState.Error(msg)
            }
        )
    }

    fun finishAndEvaluateMicSession() {
        val wasAudioOnly = speechController.isAudioOnlySession
        val autoReadAfterStop = wasAudioOnly &&
            captureBehavior == VoiceCaptureBehavior.ZERO_BEEP_STUDIO &&
            postAudioSttSupported
        val (transcript, durMs) = speechController.finishSession()
        manualSpokenText = transcript
        if (wasAudioOnly && transcript.isBlank()) {
            completeRecordedAudioTake(
                wavPath = speechController.lastRecordedWavPath,
                durationMs = durMs,
                autoReadWords = autoReadAfterStop
            )
        } else {
            evaluateSpokenText(
                transcript = transcript,
                durationMs = durMs,
                engineLabel = speechController.activeEngineLabel
            )
        }
    }

    // [DEPRECATED 2026-11-26] Reason: Google Voice Input pop-up dialog (ACTION_RECOGNIZE_SPEECH activity) always triggers system earcon beep chimes on open/pause/finish; replaced with Zero-Beep Studio (record cleanly first, then read words via EXTRA_AUDIO_SOURCE) and session-wide muted Live Silent Mic. Restore if: explicitly re-adding system popup dictation modal.
    // val systemSpeechLauncher = rememberLauncherForActivityResult(...) { ... }
    // fun launchSystemVoiceDialog() { ... }

    val settingsErrorFallback = stringResource(R.string.voice_mic_settings_error)
    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                analysisState = VoiceAnalysisUiState.Error(settingsErrorFallback)
            }
    }

    var pendingActionAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val actuallyGranted = granted || checkMicGranted()
        hasMicPermission = actuallyGranted
        micPermissionDenied = !actuallyGranted
        if (actuallyGranted) {
            micPermanentlyDenied = false
            pendingActionAfterPermission?.invoke()
        } else {
            val activity = context.findActivity()
            val canShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
            micPermanentlyDenied = !canShowRationale
            showManualInput = true
        }
        pendingActionAfterPermission = null
    }

    // Prompt once on opening Speak to Test if microphone permission is not yet granted
    LaunchedEffect(Unit) {
        if (!checkMicGranted() && !autoPromptedMicOnce) {
            autoPromptedMicOnce = true
            runCatching {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }.onFailure {
                micPermissionDenied = true
                showManualInput = true
            }
        }
    }

    fun runWithMicPermission(action: () -> Unit) {
        val grantedNow = checkMicGranted()
        hasMicPermission = grantedNow
        if (grantedNow) {
            micPermissionDenied = false
            micPermanentlyDenied = false
            action()
        } else {
            pendingActionAfterPermission = action
            runCatching {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }.onFailure {
                pendingActionAfterPermission = null
                micPermissionDenied = true
                micPermanentlyDenied = true
                showManualInput = true
            }
        }
    }

    BackHandler(enabled = !embeddedInTab || showFontDialog || speechController.isSessionActive) {
        when {
            showFontDialog -> showFontDialog = false
            speechController.isSessionActive -> {
                speechController.cancelSession()
                audioPlayer.stopAndRelease()
            }
            !embeddedInTab -> {
                audioPlayer.stopAndRelease()
                onDismiss()
            }
        }
    }

    // [DEPRECATED 2026-12-03] Reason: Standalone FontSizeSelectorDialog retired in favor of unified Appearance Studio (ThemePaletteDialog tab 1) when host provides onOpenTypographyStudio. Restore if: offline standalone dialog is required without HomeScreen host.
    if (showFontDialog && onOpenTypographyStudio == null) {
        @Suppress("DEPRECATION")
        FontSizeSelectorDialog(
            currentMode = fontScaleMode,
            onModeSelected = onSelectFontScaleMode,
            onDismissRequest = { showFontDialog = false }
        )
    }

    val stableTopInset = rememberStableSafeDrawingTopDp()
    val stableBottomInset = rememberStableSafeDrawingBottomDp()
    val rootContainerModifier = if (embeddedInTab) {
        Modifier
            .fillMaxSize()
            .testTag("voice_practice_screen")
    } else {
        Modifier
            .fillMaxSize()
            // [DEPRECATED 2026-12-01] Reason: Raw .statusBarsPadding()/.navigationBarsPadding() drops to 0dp on HyperOS full-screen overlays; use stable decorView inset floor. Restore if: reverting to raw inset modifiers.
            // .statusBarsPadding()
            // .navigationBarsPadding()
            .padding(top = stableTopInset, bottom = stableBottomInset)
            .testTag("voice_practice_screen")
    }

    Surface(
        modifier = rootContainerModifier,
        color = colors.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Studio Header
            Surface(
                color = colors.surface,
                shadowElevation = if (embeddedInTab) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (embeddedInTab) 16.dp else 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!embeddedInTab) {
                            IconButton(
                                onClick = {
                                    speechController.cancelSession()
                                    audioPlayer.stopAndRelease()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("voice_practice_back_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Exit Dictation Studio",
                                    tint = colors.inkBold
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.voice_studio_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.inkBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.tealLight
                                ) {
                                    Text(
                                        text = "Offline Stack",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = selectedFolderLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            )
                        }

                        IconButton(
                            onClick = {
                                if (onOpenTypographyStudio != null) {
                                    onOpenTypographyStudio()
                                } else {
                                    showFontDialog = true
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("voice_practice_font_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatSize,
                                contentDescription = "Appearance & Typography",
                                tint = colors.teal
                            )
                        }
                    }

                    // Clean M3 Mode TabRow (Dictate | Read Aloud | Memory Recall | Free Speak)
                    ScrollableTabRow(
                        selectedTabIndex = VoicePracticeMode.entries.indexOf(practiceMode).coerceAtLeast(0),
                        containerColor = colors.surface,
                        contentColor = colors.tealDark,
                        edgePadding = 12.dp,
                        indicator = { tabPositions ->
                            val idx = VoicePracticeMode.entries.indexOf(practiceMode).coerceAtLeast(0)
                            if (idx in tabPositions.indices) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[idx]),
                                    color = colors.teal
                                )
                            }
                        },
                        divider = {
                            HorizontalDivider(color = colors.borderLight)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_mode_tab_row")
                    ) {
                        VoicePracticeMode.entries.forEach { mode ->
                            val selected = practiceMode == mode
                            Tab(
                                selected = selected,
                                onClick = { practiceMode = mode },
                                text = {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.tealDark else colors.inkMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("voice_mode_${mode.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isWide = maxWidth >= 720.dp

                val renderFolderAndPromptPane: @Composable () -> Unit = {
                    VoiceFolderAndPromptPane(
                        selectedFolderId = selectedFolderId,
                        selectedFolderLabel = selectedFolderLabel,
                        showFolderDropdown = showFolderDropdown,
                        onShowFolderDropdownChange = { showFolderDropdown = it },
                        onSelectFolderId = { selectedFolderId = it },
                        folderSuggestions = folderSuggestions,
                        folderIdByPath = folderIdByPath,
                        sourceFilter = sourceFilter,
                        onSelectSourceFilter = { sourceFilter = it },
                        includeFormulas = includeFormulas,
                        onToggleIncludeFormulas = { includeFormulas = !includeFormulas },
                        isBuildingPrompts = isBuildingPrompts,
                        folderResult = folderResult,
                        orderedPrompts = orderedPrompts,
                        safePromptIndex = safePromptIndex,
                        currentPrompt = currentPrompt,
                        practiceMode = practiceMode,
                        readAloudScript = readAloudScript,
                        readAloudWordCount = readAloudWordCount,
                        showDictateText = showDictateText,
                        onToggleDictateText = { showDictateText = !showDictateText },
                        showReadContextDrawer = showReadContextDrawer,
                        onToggleReadContextDrawer = { showReadContextDrawer = !showReadContextDrawer },
                        revealReference = revealReference,
                        onToggleRevealReference = { revealReference = !revealReference },
                        currentStackClips = currentStackClips,
                        selectedStackClipId = selectedStackClipId,
                        audioPlayer = audioPlayer,
                        onPrevPrompt = {
                            if (safePromptIndex > 0) {
                                promptIndex = safePromptIndex - 1
                                revealReference = false
                            }
                        },
                        onShufflePrompts = {
                            shuffleNonce++
                            promptIndex = 0
                            revealReference = false
                        },
                        onNextPrompt = {
                            if (safePromptIndex < orderedPrompts.lastIndex) {
                                promptIndex = safePromptIndex + 1
                                revealReference = false
                            }
                        }
                    )
                }

                val renderCheckAndResultsPane: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(tokens.spacingMd)) {
                        VoiceRecorderStudioCard(
                            speechController = speechController,
                            captureBehavior = captureBehavior,
                            onSelectCaptureBehavior = { captureBehavior = it },
                            sttSupported = sttSupported,
                            postAudioSttSupported = postAudioSttSupported,
                            detectedPromptLanguage = detectedPromptLanguage,
                            selectedLanguageOverride = selectedLanguageOverride,
                            englishVariant = englishVariant,
                            libraryLanguages = libraryLanguages,
                            effectiveLanguageBadge = effectiveLanguageBadge,
                            onSelectLanguageOverride = { selectedLanguageOverride = it },
                            onSelectEnglishVariant = { englishVariant = it },
                            showStudioOptions = showStudioOptions,
                            onToggleStudioOptions = { showStudioOptions = !showStudioOptions },
                            comparisonTolerance = comparisonTolerance,
                            onSelectComparisonTolerance = { tol ->
                                comparisonTolerance = tol
                                val currentSuccess = analysisState as? VoiceAnalysisUiState.Success
                                val textToRecheck = manualSpokenText.ifBlank { speechController.liveTranscript }
                                if (currentSuccess != null && textToRecheck.isNotBlank()) {
                                    evaluateSpokenText(
                                        transcript = textToRecheck,
                                        durationMs = currentSuccess.result.metrics.durationMs,
                                        engineLabel = currentSuccess.result.engineLabel,
                                        toleranceOverride = tol
                                    )
                                }
                            },
                            hasMicPermission = hasMicPermission,
                            micPermissionDenied = micPermissionDenied,
                            micPermanentlyDenied = micPermanentlyDenied,
                            onRequestMicPermission = { runWithMicPermission {} },
                            onOpenAppSettings = { openAppSettings() },
                            currentPrompt = currentPrompt,
                            onStartMainMic = { runWithMicPermission { beginMicSession() } },
                            onStartAudioOnlyMic = {
                                runWithMicPermission {
                                    beginMicSession(behaviorOverride = VoiceCaptureBehavior.AUDIO_ONLY)
                                }
                            },
                            onResumeMic = { runWithMicPermission { speechController.resumeByUser() } },
                            onFinishMicSession = { finishAndEvaluateMicSession() },
                            onCancelSession = {
                                speechController.cancelSession()
                                analysisState = VoiceAnalysisUiState.Idle
                            },
                            showManualInput = showManualInput,
                            onToggleManualInput = { showManualInput = !showManualInput },
                            manualSpokenText = manualSpokenText,
                            onManualSpokenTextChange = { manualSpokenText = it },
                            onEditLiveWords = { liveText ->
                                manualSpokenText = liveText
                                showManualInput = true
                            },
                            onEvaluateManualText = { text ->
                                speechController.replaceTranscript(text)
                                evaluateSpokenText(
                                    transcript = text,
                                    durationMs = speechController.activeSpeakingMs,
                                    engineLabel = "Offline Text Comparison"
                                )
                            },
                            analysisState = analysisState,
                            onResetAll = {
                                speechController.clearAll()
                                manualSpokenText = ""
                                analysisState = VoiceAnalysisUiState.Idle
                            }
                        )

                        VoicePracticeResultsSection(
                            uiState = analysisState,
                            onRetryAnalyze = {
                                val retrySource = manualSpokenText.ifBlank { speechController.liveTranscript }
                                if (retrySource.isNotBlank()) {
                                    evaluateSpokenText(
                                        transcript = retrySource,
                                        durationMs = speechController.activeSpeakingMs,
                                        engineLabel = "Offline Text Comparison"
                                    )
                                } else {
                                    runWithMicPermission { beginMicSession() }
                                }
                            }
                        )

                        VoiceLocalTakesPlayerCard(
                            clips = currentStackClips,
                            selectedClipId = selectedStackClipId,
                            stackLabel = currentStackLabel,
                            audioPlayer = audioPlayer,
                            onSelectClip = { clip ->
                                selectedStackClipId = clip.id
                                if (audioPlayer.isSequenceMode && audioPlayer.activeClipId != clip.id) {
                                    audioPlayer.playSequence(
                                        clips = currentStackClips,
                                        startFromClipId = clip.id
                                    )
                                }
                            },
                            onPlaySequence = { startClip ->
                                if (speechController.isSessionActive) {
                                    speechController.cancelSession()
                                }
                                audioPlayer.playSequence(
                                    clips = currentStackClips,
                                    startFromClipId = startClip?.id ?: selectedStackClipId
                                )
                            },
                            onPauseOrResumePlayback = {
                                audioPlayer.toggleSequencePlayPause(
                                    clips = currentStackClips,
                                    preferredClipId = selectedStackClipId
                                )
                            },
                            onSkipPrevious = {
                                audioPlayer.skipToPreviousInSequence()
                            },
                            onSkipNext = {
                                audioPlayer.skipToNextInSequence()
                            },
                            onStopPlayback = {
                                audioPlayer.stopAndRelease()
                            },
                            onPlayPauseClip = { clip ->
                                selectedStackClipId = clip.id
                                audioPlayer.playClip(clip)
                            },
                            onSeekClip = { posMs ->
                                audioPlayer.seekTo(posMs)
                            },
                            onSelectFinalClip = { clip ->
                                selectedStackClipId = clip.id
                                savedClips = VoiceLocalAudioStore.setFinalClip(context, clip.id)
                                lastRegisteredClipPath = clip.filePath
                            },
                            onClearNonFinalDrafts = {
                                audioPlayer.stopAndRelease()
                                savedClips = VoiceLocalAudioStore.clearNonFinalDrafts(context, currentStackKey)
                                selectedStackClipId = savedClips.firstOrNull {
                                    it.effectiveStackKey() == currentStackKey && it.isFinal
                                }?.id
                            },
                            onDeleteClip = { clip ->
                                if (audioPlayer.activeFilePath == clip.filePath || audioPlayer.isSequenceMode) {
                                    audioPlayer.stopAndRelease()
                                }
                                val updated = VoiceLocalAudioStore.deleteClip(context, clip.id)
                                savedClips = updated
                                if (lastRegisteredClipPath == clip.filePath) {
                                    lastRegisteredClipPath = null
                                }
                                if (selectedStackClipId == clip.id) {
                                    selectedStackClipId = updated
                                        .filter { it.effectiveStackKey() == currentStackKey }
                                        .lastOrNull()?.id
                                }
                            },
                            onClearAllClips = {
                                audioPlayer.stopAndRelease()
                                savedClips = VoiceLocalAudioStore.deleteStack(context, currentStackKey)
                                lastRegisteredClipPath = null
                                selectedStackClipId = null
                            },
                            isTranscribing = speechController.isTranscribingWav || speechController.isSessionActive,
                            onTranscribeClip = if (postAudioSttSupported) {
                                { clip ->
                                    audioPlayer.stopAndRelease()
                                    selectedStackClipId = clip.id
                                    transcribeSavedClipSilently(
                                        wavPath = clip.filePath,
                                        durationMs = clip.durationMs
                                    )
                                }
                            } else {
                                null
                            }
                        )
                    }
                }

                if (isWide) {
                    val leftPaneScroll = rememberRouteScrollState(
                        memory = scrollMemory,
                        routeKey = "tab:voice:left"
                    )
                    val rightPaneScroll = rememberRouteScrollState(
                        memory = scrollMemory,
                        routeKey = "tab:voice:right"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(leftPaneScroll)
                        ) {
                            renderFolderAndPromptPane()
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rightPaneScroll)
                        ) {
                            renderCheckAndResultsPane()
                        }
                    }
                } else {
                    val portraitScroll = rememberRouteScrollState(
                        memory = scrollMemory,
                        routeKey = "tab:voice:portrait"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(portraitScroll)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            renderFolderAndPromptPane()
                            renderCheckAndResultsPane()
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}
