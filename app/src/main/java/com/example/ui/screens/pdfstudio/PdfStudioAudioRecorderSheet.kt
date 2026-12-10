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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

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

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeRecordingFile: File? = null
    private var recordingStartedAtMs: Long = 0L

    init {
        refreshClips(initialDocumentId)
    }

    fun bindDocument(docId: String) {
        if (docId == documentId) return
        if (isRecording) stopRecording()
        stopPlayback()
        documentId = docId
        statusError = null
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
        val files = dir.listFiles { f -> f.isFile && f.extension.equals("m4a", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        clips = files.map { f ->
            val parsedDuration = parseDurationFromFileName(f.name)
            val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                .format(Date(f.lastModified()))
            PdfStudioAudioClip(
                id = f.name,
                documentId = targetDocId,
                filePath = f.absolutePath,
                displayName = "Voice Note • $stamp",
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
                isRecording = true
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
        } else {
            runCatching { file?.delete() }
        }
        refreshClips(documentId)
    }

    fun tickRecordingElapsed() {
        if (isRecording) {
            elapsedSeconds = ((System.currentTimeMillis() - recordingStartedAtMs) / 1000L)
                .toInt()
                .coerceAtLeast(0)
        }
    }

    fun togglePlayClip(clip: PdfStudioAudioClip) {
        if (playingClipId == clip.id) {
            stopPlayback()
            return
        }
        if (isRecording) stopRecording()
        stopPlayback()
        statusError = null
        val target = File(clip.filePath)
        if (!target.exists()) {
            statusError = "Audio clip file no longer exists."
            refreshClips()
            return
        }
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(target.absolutePath)
                setOnCompletionListener {
                    playingClipId = null
                    runCatching { release() }
                    if (mediaPlayer === this) mediaPlayer = null
                }
                prepare()
                start()
            }
            mediaPlayer = player
            playingClipId = clip.id
        }.onFailure { err ->
            statusError = err.message ?: "Unable to play audio clip."
            stopPlayback()
        }
    }

    fun stopPlayback() {
        val player = mediaPlayer
        mediaPlayer = null
        playingClipId = null
        if (player != null) {
            runCatching { player.stop() }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    fun deleteClip(clip: PdfStudioAudioClip) {
        if (playingClipId == clip.id) stopPlayback()
        runCatching { File(clip.filePath).delete() }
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
            delay(350L)
            controller.tickRecordingElapsed()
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
    val context = LocalContext.current
    var permissionDeniedExplicitly by remember { mutableStateOf(false) }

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
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncPdfDialogSystemBars()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tokens.surfaceElevated,
                border = BorderStroke(1.dp, tokens.border),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_audio_recorder_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (controller.isRecording) tokens.dangerContainer
                                        else tokens.accentMutedContainer
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = if (controller.isRecording) tokens.danger else tokens.accentAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Document Voice Notes",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = stripDocumentExtension(documentTitle),
                                    fontSize = 11.5.sp,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_audio_sheet_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close audio notes sheet",
                                tint = tokens.textPrimary
                            )
                        }
                    }

                    // Active Recorder Control Strip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (controller.isRecording) tokens.dangerContainer else tokens.surfaceSubtle,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (controller.isRecording) tokens.danger else tokens.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (controller.isRecording) "Recording in progress" else "Ready to record",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = formatElapsedMmSs(controller.elapsedSeconds),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (controller.isRecording) tokens.danger else tokens.accentWarmYellow,
                                    modifier = Modifier.testTag("pdf_audio_sheet_timer_text")
                                )
                            }

                            if (controller.isRecording) {
                                Button(
                                    onClick = { controller.stopRecording() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.danger,
                                        contentColor = tokens.onAccent
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_audio_stop_record_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stop & Save", fontWeight = FontWeight.ExtraBold)
                                }
                            } else {
                                Button(
                                    onClick = startOrRequestMic,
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
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Record Clip", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    if (permissionDeniedExplicitly) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.dangerContainer,
                            border = BorderStroke(1.dp, tokens.danger),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Microphone permission denied. Allow Microphone permission to record voice notes while reading.",
                                fontSize = 11.5.sp,
                                color = tokens.danger,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else if (!controller.statusError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.dangerContainer,
                            border = BorderStroke(1.dp, tokens.danger),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = controller.statusError.orEmpty(),
                                fontSize = 11.5.sp,
                                color = tokens.danger,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = tokens.borderSubtle)

                    if (controller.clips.isEmpty()) {
                        Text(
                            text = "No voice clips for this document yet. Tap Record Clip to attach an oral summary or revision memo.",
                            fontSize = 12.sp,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(controller.clips, key = { it.id }) { clip ->
                                val isPlaying = controller.playingClipId == clip.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tokens.surfaceSubtle,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isPlaying) tokens.accentAmber else tokens.border
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconButton(
                                            onClick = { controller.togglePlayClip(clip) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pdf_audio_play_${clip.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause ${clip.displayName}" else "Play ${clip.displayName}",
                                                tint = tokens.accentAmber
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = clip.displayName,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Duration ${formatElapsedMmSs(clip.durationSeconds)}",
                                                fontSize = 11.sp,
                                                color = tokens.textSecondary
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
                                                tint = tokens.danger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Done", color = tokens.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
