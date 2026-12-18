package com.example.ui.screens.pdfstudio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
// [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed inside Dialog windows; replaced with decorView-backed safe floor. Restore if: reverting to raw navigationBarsPadding.
// import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.model.PdfStudioAudioClip
import com.example.model.formatElapsedMmSs
import com.example.model.stripDocumentExtension
import com.example.ui.theme.LocalPdfReaderTokens
import com.example.ui.theme.resolvePdfAnnotationUiTokens
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay

/** One-shot instruction from audio playback to the reader: show [page]. */
internal data class PdfAudioFollowCommand(val page: Int, val nonce: Int)

@Stable
internal class PdfAudioRecorderController(
    private val context: Context,
    initialDocumentId: String
) {
    var documentId by mutableStateOf(initialDocumentId)
        private set
    var isRecording by mutableStateOf(false)
        private set
    var elapsedSeconds by mutableIntStateOf(0)
        private set
    val recordingElapsedSec: Int
        get() = elapsedSeconds
    var clips by mutableStateOf<List<PdfStudioAudioClip>>(emptyList())
        private set
    var playingClipId by mutableStateOf<String?>(null)
        private set
    var statusError by mutableStateOf<String?>(null)
        private set

    // ---- Chunk 4H: playback transport, speed and waveform ----
    var isPaused by mutableStateOf(false)
        private set
    var playbackDurationMs by mutableLongStateOf(0L)
        private set
    var playbackSpeed by mutableFloatStateOf(1f)
        private set
    var waveformByClip by mutableStateOf<Map<String, List<Float>>>(emptyMap())
        private set
    private val amplitudeSamples = mutableListOf<Int>()

    // ---- Chunk 4I: audio <-> PDF synchronisation state ----
    /** Per-document Follow Mode toggle (default OFF). */
    var followEnabled by mutableStateOf(false)
        private set
    /** True after a manual page change paused following; shows the `Resume follow` pill. */
    var followPaused by mutableStateOf(false)
        private set
    /** Pre-roll applied when seeking from an annotation badge (default 1.5s). */
    var preRollMs by mutableLongStateOf(PdfAudioCueMath.DEFAULT_PRE_ROLL_MS)
        private set
    var playbackPositionMs by mutableLongStateOf(0L)
        private set
    /** One-shot page command for the reader; consumed by [consumeFollowCommand]. */
    var followCommand by mutableStateOf<PdfAudioFollowCommand?>(null)
        private set
    /** Cues of every clip of the bound document, keyed by clip id. */
    var cuesByClip by mutableStateOf<Map<String, List<PdfAudioCue>>>(emptyMap())
        private set
    /** annotation id -> where its audio starts. Only clips whose file still exists. */
    var annotationLinks by mutableStateOf<Map<String, PdfAudioAnnotationLink>>(emptyMap())
        private set

    private val syncPrefs by lazy {
        context.getSharedPreferences("pdf_audio_sync", Context.MODE_PRIVATE)
    }
    private val activeCues = mutableListOf<PdfAudioCue>()
    private var lastKnownPage: Int = -1
    private var lastFollowedPage: Int? = null
    private var lastFollowCommandPage: Int = -1
    private var lastFollowCommandAtMs: Long = 0L
    private var followNonce: Int = 0

    val isFollowActive: Boolean
        get() = playingClipId != null && !isPaused && followEnabled && !followPaused
    val showResumeFollowPill: Boolean
        get() = playingClipId != null && followEnabled && followPaused

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeRecordingFile: File? = null
    private var recordingStartedAtMs: Long = 0L

    init {
        playbackSpeed = PdfAudioPlaybackMath.sanitizeSpeed(syncPrefs.getFloat("speed", 1f))
        loadSyncPrefs(initialDocumentId)
        refreshClips(initialDocumentId)
    }

    private fun loadSyncPrefs(docId: String) {
        followEnabled = syncPrefs.getBoolean("follow_$docId", false)
        preRollMs = syncPrefs.getLong("preroll_ms", PdfAudioCueMath.DEFAULT_PRE_ROLL_MS)
            .coerceIn(0L, 10_000L)
        followPaused = false
        lastFollowedPage = null
    }

    fun updateFollowEnabled(enabled: Boolean) {
        followEnabled = enabled
        followPaused = false
        lastFollowedPage = null
        syncPrefs.edit().putBoolean("follow_$documentId", enabled).apply()
    }

    fun setPreRoll(ms: Long) {
        preRollMs = ms.coerceIn(0L, 10_000L)
        syncPrefs.edit().putLong("preroll_ms", preRollMs).apply()
    }

    fun pauseFollow() {
        if (isFollowActive) followPaused = true
    }

    fun resumeFollow() {
        followPaused = false
        lastFollowedPage = null
        tickPlayback()
    }

    fun consumeFollowCommand(command: PdfAudioFollowCommand) {
        if (followCommand?.nonce == command.nonce) followCommand = null
    }

    /**
     * Called by the reader when the visible page changes. Returns true when this change should be
     * treated as a manual scroll that pauses Follow Mode (it was not caused by our own command).
     */
    fun onReaderPageChanged(page: Int): Boolean {
        lastKnownPage = page
        if (isRecording && PdfAudioCueMath.shouldAddPageCue(activeCues, page)) {
            addCue(PdfAudioCueKind.PAGE_CHANGE, page, null)
        }
        if (!isFollowActive) return false
        val sinceCommand = System.currentTimeMillis() - lastFollowCommandAtMs
        if (page != lastFollowCommandPage && sinceCommand > 1_200L) {
            followPaused = true
            return true
        }
        return false
    }

    fun dropManualCue() {
        if (isRecording) addCue(PdfAudioCueKind.MANUAL, lastKnownPage, null)
    }

    fun noteBookmarkAdded(page: Int) {
        if (isRecording) addCue(PdfAudioCueKind.BOOKMARK, page, null)
    }

    fun noteAnnotationCreated(page: Int, annotationId: String) {
        if (isRecording && activeCues.none { it.annotationId == annotationId }) {
            addCue(PdfAudioCueKind.ANNOTATION, page, annotationId)
        }
    }

    /** Cues captured so far in the active recording (for the live counter). */
    var recordingCueCount by mutableIntStateOf(0)
        private set

    private fun addCue(kind: PdfAudioCueKind, page: Int, annotationId: String?) {
        activeCues += PdfAudioCue(
            id = UUID.randomUUID().toString(),
            clipId = "",
            offsetMs = (System.currentTimeMillis() - recordingStartedAtMs).coerceAtLeast(0L),
            page = page,
            kind = kind,
            annotationId = annotationId
        )
        recordingCueCount = activeCues.size
    }

    /**
     * Seek to the audio linked to an annotation (with pre-roll). Returns false when the clip or
     * link no longer exists so the caller can tell the person.
     */
    fun playFromAnnotation(annotationId: String): Boolean {
        val link = annotationLinks[annotationId]
        val clip = link?.let { l -> clips.firstOrNull { it.id == l.clipId } }
        if (link == null || clip == null || !File(clip.filePath).exists()) {
            statusError = "Linked audio is no longer available."
            refreshClips()
            return false
        }
        if (isRecording) stopRecording()
        return playClip(clip, PdfAudioCueMath.preRollSeekMs(link.offsetMs, preRollMs))
    }

    /** Advances Follow Mode from the current playback position. Safe to call often. */
    fun tickPlayback() {
        val player = mediaPlayer ?: return
        val clipId = playingClipId ?: return
        val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
        playbackPositionMs = pos
        if (!followEnabled || followPaused) return
        val page = PdfAudioCueMath.pageAt(cuesByClip[clipId].orEmpty(), pos) ?: return
        if (page != lastFollowedPage) {
            lastFollowedPage = page
            lastFollowCommandPage = page
            lastFollowCommandAtMs = System.currentTimeMillis()
            followNonce++
            followCommand = PdfAudioFollowCommand(page, followNonce)
        }
    }

    fun bindDocument(docId: String) {
        if (docId == documentId) return
        if (isRecording) stopRecording()
        stopPlayback()
        documentId = docId
        statusError = null
        activeCues.clear()
        recordingCueCount = 0
        lastKnownPage = -1
        followCommand = null
        loadSyncPrefs(docId)
        refreshClips(docId)
    }

    private fun safeDocFolder(docId: String): File {
        val cleanDoc = docId.replace(Regex("""[^a-zA-Z0-9._-]"""), "_").ifBlank { "doc" }
        return File(context.filesDir, "pdf_audio_notes/$cleanDoc").apply {
            if (!exists()) mkdirs()
        }
    }

    fun refreshClips(targetDocId: String = documentId) {
        val dir = safeDocFolder(targetDocId)
        PdfAudioCueStore.cleanupOrphans(dir)
        PdfAudioClipMetaStore.cleanupOrphans(dir)
        // `rec_*` is an unfinished capture (in progress, or left by a crash) and is not playable.
        val files = dir.listFiles { f ->
            f.isFile && f.extension.equals("m4a", ignoreCase = true) && !f.name.startsWith("rec_")
        }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        val loadedCues = files.associate { it.name to PdfAudioCueStore.read(it) }
        cuesByClip = loadedCues
        annotationLinks = PdfAudioCueMath.linksFromCues(
            files.flatMap { loadedCues[it.name].orEmpty() }
        )
        val meta = files.associate { it.name to PdfAudioClipMetaStore.read(it) }
        waveformByClip = meta.mapValues { it.value.waveform }
        clips = files.map { f ->
            val parsedDuration = parseDurationFromFileName(f.name)
            val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                .format(Date(f.lastModified()))
            PdfStudioAudioClip(
                id = f.name,
                documentId = targetDocId,
                filePath = f.absolutePath,
                displayName = meta[f.name]?.title ?: "Voice Note • $stamp",
                durationSeconds = parsedDuration,
                createdAtMs = f.lastModified()
            )
        }
    }

    private fun parseDurationFromFileName(name: String): Int {
        val match = Regex("""_d(\d+)\.m4a$""").find(name) ?: return 0
        return match.groupValues[1].toIntOrNull() ?: 0
    }

    fun startRecording(): Boolean {
        if (isRecording) return true
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            statusError = "Microphone permission is required to record voice notes."
            return false
        }
        stopPlayback()
        statusError = null
        val dir = safeDocFolder(documentId)
        val ts = System.currentTimeMillis()
        val tempFile = File(dir, "rec_$ts.m4a")

        val created = runCatching {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(tempFile.absolutePath)
                prepare()
                start()
            }
            recorder
        }
        return created.fold(
            onSuccess = { rec ->
                mediaRecorder = rec
                activeRecordingFile = tempFile
                recordingStartedAtMs = ts
                elapsedSeconds = 0
                activeCues.clear()
                recordingCueCount = 0
                amplitudeSamples.clear()
                isRecording = true
                if (lastKnownPage >= 0) addCue(PdfAudioCueKind.PAGE_CHANGE, lastKnownPage, null)
                true
            },
            onFailure = { err ->
                runCatching { tempFile.delete() }
                statusError = err.message?.takeIf { it.isNotBlank() }
                    ?: "Could not start microphone recording on this device."
                isRecording = false
                false
            }
        )
    }

    fun stopRecording() {
        val recorder = mediaRecorder
        val file = activeRecordingFile
        val duration = elapsedSeconds.coerceAtLeast(1)
        mediaRecorder = null
        activeRecordingFile = null
        isRecording = false
        elapsedSeconds = 0

        if (recorder != null) {
            runCatching { recorder.stop() }
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
        }
        if (file != null && file.exists() && file.length() > 0L) {
            val finalFile = File(file.parentFile, "note_${recordingStartedAtMs}_d${duration}.m4a")
            val renamed = file.renameTo(finalFile)
            if (!renamed && !finalFile.exists()) {
                file.copyTo(finalFile, overwrite = true)
                file.delete()
            }
            PdfAudioCueStore.write(finalFile, activeCues.map { it.copy(clipId = finalFile.name) })
            PdfAudioClipMetaStore.write(
                finalFile,
                PdfAudioClipMeta(waveform = PdfAudioPlaybackMath.waveform(amplitudeSamples))
            )
        } else {
            runCatching { file?.delete() }
        }
        activeCues.clear()
        recordingCueCount = 0
        amplitudeSamples.clear()
        refreshClips(documentId)
    }

    fun tickRecordingElapsed() {
        if (isRecording) {
            // maxAmplitude reports the peak since the previous call.
            runCatching { mediaRecorder?.maxAmplitude }.getOrNull()?.let { amplitudeSamples += it }
            elapsedSeconds = ((System.currentTimeMillis() - recordingStartedAtMs) / 1000L)
                .toInt()
                .coerceAtLeast(0)
        }
    }

    fun togglePlayClip(clip: PdfStudioAudioClip) {
        if (playingClipId == clip.id) {
            togglePause()
            return
        }
        if (isRecording) stopRecording()
        playClip(clip, startMs = 0L)
    }

    private fun playClip(clip: PdfStudioAudioClip, startMs: Long): Boolean {
        stopPlayback()
        statusError = null
        val target = File(clip.filePath)
        if (!target.exists()) {
            statusError = "Audio clip file no longer exists."
            refreshClips()
            return false
        }
        lastFollowedPage = null
        followPaused = false
        val started = runCatching {
            val player = MediaPlayer().apply {
                setDataSource(target.absolutePath)
                setOnCompletionListener {
                    playingClipId = null
                    isPaused = false
                    playbackPositionMs = 0L
                    followPaused = false
                    runCatching { release() }
                    if (mediaPlayer === this) mediaPlayer = null
                }
                prepare()
                if (startMs > 0L) seekTo(startMs.coerceAtMost(duration.toLong()).toInt())
                start()
            }
            mediaPlayer = player
            playingClipId = clip.id
            playbackPositionMs = startMs
            playbackDurationMs = player.duration.toLong().coerceAtLeast(0L)
            applySpeed(player)
        }.onFailure { err ->
            statusError = err.message ?: "Unable to play audio clip."
            stopPlayback()
        }.isSuccess
        if (started) tickPlayback()
        return started
    }

    fun stopPlayback() {
        val player = mediaPlayer
        mediaPlayer = null
        playingClipId = null
        isPaused = false
        playbackPositionMs = 0L
        playbackDurationMs = 0L
        followPaused = false
        followCommand = null
        if (player != null) {
            runCatching { player.stop() }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    /** Only call while playing: setting a speed on a paused MediaPlayer would resume it. */
    private fun applySpeed(player: MediaPlayer) {
        runCatching { player.playbackParams = player.playbackParams.setSpeed(playbackSpeed) }
            .onFailure { statusError = "This device cannot change playback speed." }
    }

    fun setSpeed(speed: Float) {
        playbackSpeed = PdfAudioPlaybackMath.sanitizeSpeed(speed)
        syncPrefs.edit().putFloat("speed", playbackSpeed).apply()
        val player = mediaPlayer ?: return
        if (!isPaused) applySpeed(player)
    }

    fun togglePause() {
        val player = mediaPlayer ?: return
        if (isPaused) {
            val resumed = runCatching { player.start() }.isSuccess
            if (!resumed) return
            isPaused = false
            applySpeed(player)
            lastFollowedPage = null
            tickPlayback()
        } else if (runCatching { player.pause() }.isSuccess) {
            isPaused = true
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        val target = PdfAudioPlaybackMath.clampPosition(positionMs, playbackDurationMs)
        if (runCatching { player.seekTo(target.toInt()) }.isFailure) return
        lastFollowedPage = null
        tickPlayback()
        playbackPositionMs = target
    }

    fun skipBy(deltaMs: Long) {
        val player = mediaPlayer ?: return
        val now = runCatching { player.currentPosition.toLong() }.getOrDefault(playbackPositionMs)
        seekTo(now + deltaMs)
    }

    fun renameClip(clip: PdfStudioAudioClip, rawTitle: String) {
        val file = File(clip.filePath)
        if (!file.exists()) return
        val meta = PdfAudioClipMetaStore.read(file)
        val saved = PdfAudioClipMetaStore.write(file, meta.copy(title = PdfAudioPlaybackMath.cleanTitle(rawTitle)))
        if (!saved) statusError = "Could not rename the recording."
        refreshClips(documentId)
    }

    fun deleteClip(clip: PdfStudioAudioClip) {
        if (playingClipId == clip.id) stopPlayback()
        val file = File(clip.filePath)
        runCatching { file.delete() }
        runCatching { PdfAudioCueStore.sidecarFor(file).delete() }
        runCatching { PdfAudioClipMetaStore.sidecarFor(file).delete() }
        refreshClips(documentId)
    }

    fun release() {
        if (isRecording) {
            runCatching { stopRecording() }
        }
        stopPlayback()
    }
}

@Composable
internal fun rememberPdfAudioRecorderController(documentId: String): PdfAudioRecorderController {
    val context = LocalContext.current.applicationContext
    val controller = remember(context) {
        PdfAudioRecorderController(context = context, initialDocumentId = documentId)
    }
    LaunchedEffect(documentId) {
        controller.bindDocument(documentId)
    }
    LaunchedEffect(controller.isRecording) {
        while (controller.isRecording) {
            delay(150L)
            controller.tickRecordingElapsed()
        }
    }
    LaunchedEffect(controller.playingClipId) {
        while (controller.playingClipId != null) {
            controller.tickPlayback()
            delay(250L)
        }
    }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }
    return controller
}

@Composable
internal fun PdfStudioAudioRecorderSheet(
    documentTitle: String,
    controller: PdfAudioRecorderController,
    onDismiss: () -> Unit
) {
    val tokens = LocalPdfReaderTokens.current
    val uiTokens = remember { resolvePdfAnnotationUiTokens(isLight = false) }
    val context = LocalContext.current
    var permissionDeniedExplicitly by remember { mutableStateOf(false) }
    var renamingClip by remember { mutableStateOf<PdfStudioAudioClip?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedExplicitly = false
            controller.startRecording()
        } else {
            permissionDeniedExplicitly = true
        }
    }

    val startOrRequestMic: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            permissionDeniedExplicitly = false
            controller.startRecording()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        SyncPdfDialogSystemBars()
        renamingClip?.let { clip ->
            PdfStudioAudioRenameDialog(
                clip = clip,
                onRename = { controller.renameClip(clip, it) },
                onDismiss = { renamingClip = null }
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val isWide = maxWidth >= 600.dp
            val density = LocalDensity.current
            val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
            val composeNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val sheetBottomInset = if (imeBottomDp > 0.dp) 0.dp else maxOf(composeNavBottom, 12.dp)
            val topSafeInset = maxOf(
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
            )
            // [DEPRECATED 2026-12-16] Reason: Uncapped sheetMaxHeight and raw navigationBarsPadding() could clip status/gesture bars. Restore if: reverting custom detent sizing.
            // val sheetMaxHeight = (maxHeight * 0.85f).coerceAtLeast(300.dp)
            val availableSheetHeight = (maxHeight - topSafeInset - 12.dp).coerceAtLeast(220.dp)
            val sheetMaxHeight = minOf(maxHeight * 0.86f, availableSheetHeight)
            val sheetShape = if (isWide) {
                RoundedCornerShape(26.dp)
            } else {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            }
            val outerBottomPadding = if (isWide) maxOf(24.dp, sheetBottomInset + 12.dp) else 0.dp
            val innerBottomPadding = if (isWide) 0.dp else sheetBottomInset

            Surface(
                shape = sheetShape,
                color = uiTokens.sheetSurface,
                contentColor = uiTokens.textPrimary,
                border = BorderStroke(0.6.dp, uiTokens.border.copy(alpha = 0.65f)),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .padding(bottom = outerBottomPadding)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = sheetMaxHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("pdf_audio_recorder_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // .navigationBarsPadding()
                        .padding(bottom = innerBottomPadding)
                ) {
                    // iOS Sheet Header: Grabber + Centered Title/Doc + Trailing Done Pill
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(width = 36.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(uiTokens.textSecondary.copy(alpha = 0.38f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 4.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (controller.isRecording) tokens.dangerContainer
                                        else uiTokens.amberMutedContainer
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = if (controller.isRecording) uiTokens.danger else uiTokens.amberAccent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 64.dp)
                            ) {
                                Text(
                                    text = "Voice Notes",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = uiTokens.textPrimary
                                )
                                Text(
                                    text = stripDocumentExtension(documentTitle),
                                    fontSize = 11.sp,
                                    color = uiTokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onDismiss)
                                    .padding(horizontal = 10.dp)
                                    .semantics { contentDescription = "Close audio notes sheet" }
                                    .testTag("pdf_audio_sheet_close_btn")
                            ) {
                                Text(
                                    text = "Done",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = uiTokens.amberAccent
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Inset Grouped Recorder Card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (controller.isRecording) tokens.dangerContainer else uiTokens.tileSurface
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (controller.isRecording) "Recording" else "Ready",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (controller.isRecording) uiTokens.danger else uiTokens.textSecondary
                                )
                                Text(
                                    text = formatElapsedMmSs(controller.elapsedSeconds),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (controller.isRecording) uiTokens.danger else uiTokens.amberAccent,
                                    modifier = Modifier.testTag("pdf_audio_sheet_timer_text")
                                )
                            }

                            if (controller.isRecording) {
                                Button(
                                    onClick = { controller.stopRecording() },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = uiTokens.danger,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_audio_stop_record_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stop", fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Button(
                                    onClick = startOrRequestMic,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.accentAmber,
                                        contentColor = tokens.onAccent
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_audio_start_record_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FiberManualRecord,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Record", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Chunk 4I: Follow Mode, cue drop and annotation pre-roll
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(uiTokens.tileSurface)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Follow pages",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = uiTokens.textPrimary
                                    )
                                    Text(
                                        text = "Turn pages while a recording plays",
                                        fontSize = 11.sp,
                                        color = uiTokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = controller.followEnabled,
                                    onCheckedChange = { controller.updateFollowEnabled(it) },
                                    modifier = Modifier
                                        .semantics { contentDescription = "Follow pages during playback" }
                                        .testTag("pdf_audio_follow_switch")
                                )
                            }
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = uiTokens.divider.copy(alpha = 0.45f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Pre-roll",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = uiTokens.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                PdfAudioCueMath.PRE_ROLL_CHOICES_MS.forEach { choice ->
                                    val selected = controller.preRollMs == choice
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selected) uiTokens.amberMutedContainer
                                                else uiTokens.sheetSurface
                                            )
                                            .clickable { controller.setPreRoll(choice) }
                                            .padding(horizontal = 12.dp)
                                            .testTag("pdf_audio_preroll_$choice")
                                    ) {
                                        Text(
                                            text = if (choice == 0L) "Off" else "${choice / 1000.0}s".replace(".0s", "s"),
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (selected) uiTokens.amberAccent else uiTokens.textSecondary
                                        )
                                    }
                                }
                            }
                            if (controller.isRecording) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { controller.dropManualCue() }
                                        .semantics { contentDescription = "Drop a cue at this moment" }
                                        .testTag("pdf_audio_drop_cue_btn"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Flag,
                                        contentDescription = null,
                                        tint = uiTokens.amberAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Drop cue (${controller.recordingCueCount})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = uiTokens.amberAccent
                                    )
                                }
                            }
                        }

                        if (permissionDeniedExplicitly) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.dangerContainer)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "Allow Microphone permission to record voice notes.",
                                    fontSize = 12.sp,
                                    color = uiTokens.danger
                                )
                            }
                        } else if (!controller.statusError.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.dangerContainer)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = controller.statusError.orEmpty(),
                                    fontSize = 12.sp,
                                    color = uiTokens.danger
                                )
                            }
                        }

                        PdfStudioAudioPlayerCard(controller)

                        // Inset Grouped Clips Card
                        if (controller.clips.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(uiTokens.tileSurface)
                                    .padding(horizontal = 16.dp, vertical = 20.dp)
                            ) {
                                Text(
                                    text = "No voice clips yet",
                                    fontSize = 13.sp,
                                    color = uiTokens.textSecondary
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(uiTokens.tileSurface)
                            ) {
                                itemsIndexed(controller.clips, key = { _, it -> it.id }) { idx, clip ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            thickness = 0.6.dp,
                                            color = uiTokens.divider.copy(alpha = 0.45f)
                                        )
                                    }
                                    val isLoaded = controller.playingClipId == clip.id
                                    val isPlaying = isLoaded && !controller.isPaused
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isLoaded) uiTokens.amberMutedContainer else Color.Transparent
                                            )
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IconButton(
                                            onClick = { controller.togglePlayClip(clip) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_audio_play_${clip.id}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(uiTokens.sheetSurface)
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    contentDescription = if (isPlaying) "Pause ${clip.displayName}" else "Play ${clip.displayName}",
                                                    tint = uiTokens.amberAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clickable(onClickLabel = "Rename recording") { renamingClip = clip }
                                                .testTag("pdf_audio_rename_${clip.id}")
                                        ) {
                                            Text(
                                                text = clip.displayName,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = uiTokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val cueCount = controller.cuesByClip[clip.id].orEmpty().size
                                            Text(
                                                text = formatElapsedMmSs(clip.durationSeconds) +
                                                    if (cueCount > 0) " · $cueCount cues" else "",
                                                fontSize = 11.5.sp,
                                                color = uiTokens.textSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = { controller.deleteClip(clip) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_audio_delete_${clip.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete ${clip.displayName}",
                                                tint = uiTokens.danger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
