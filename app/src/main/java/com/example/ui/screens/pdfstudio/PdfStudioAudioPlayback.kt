package com.example.ui.screens.pdfstudio

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PdfStudioAudioClip
import com.example.model.formatElapsedMmSs
import com.example.ui.components.IosAlertDialog
import com.example.ui.components.IosTextField
import com.example.ui.theme.resolvePdfAnnotationUiTokens
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

/*
 * Chunk 4H — audio study playback (Android): transport, speeds, waveform, rename, live pill.
 * Clip titles and waveforms live in a JSON sidecar next to each clip (`<clip>.m4a.meta.json`),
 * the same approach as the Chunk 4I cue sidecar, so no Room migration is needed.
 */

/** Pure helpers (no Android dependencies) so they can be unit tested on the JVM. */
internal object PdfAudioPlaybackMath {
    val SPEED_CHOICES = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
    const val SKIP_MS = 10_000L
    const val WAVEFORM_BUCKETS = 64
    const val MAX_TITLE_LENGTH = 80

    fun clampPosition(positionMs: Long, durationMs: Long): Long =
        positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))

    /** Returns [speed] when it is one of the offered choices, otherwise normal speed. */
    fun sanitizeSpeed(speed: Float): Float = if (speed in SPEED_CHOICES) speed else 1f

    fun speedLabel(speed: Float): String = speed.toString().removeSuffix(".0") + "×"

    /**
     * Reduces raw recorder amplitudes to at most [buckets] peaks in 0..1, relative to the loudest
     * sample. Returns an empty list when nothing audible was measured, so no fake shape is drawn.
     */
    fun waveform(samples: List<Int>, buckets: Int = WAVEFORM_BUCKETS): List<Float> {
        if (samples.isEmpty() || buckets <= 0) return emptyList()
        val peak = samples.maxOf { it }
        if (peak <= 0) return emptyList()
        val count = minOf(buckets, samples.size)
        return List(count) { i ->
            val from = (i.toLong() * samples.size / count).toInt()
            val to = ((i + 1).toLong() * samples.size / count).toInt()
            samples.subList(from, to).maxOf { it }.coerceAtLeast(0).toFloat() / peak
        }
    }

    /** Trimmed single-line title, or null to fall back to the default clip name. */
    fun cleanTitle(raw: String): String? =
        raw.replace('\n', ' ').trim().take(MAX_TITLE_LENGTH).trim().ifEmpty { null }
}

internal data class PdfAudioClipMeta(
    val title: String? = null,
    val waveform: List<Float> = emptyList()
)

/** Atomic, corruption-tolerant sidecar persistence for clip titles and waveforms. */
internal object PdfAudioClipMetaStore {
    private const val SUFFIX = ".meta.json"

    fun sidecarFor(clipFile: File): File = File(clipFile.parentFile, clipFile.name + SUFFIX)

    fun write(clipFile: File, meta: PdfAudioClipMeta): Boolean {
        val target = sidecarFor(clipFile)
        if (meta.title == null && meta.waveform.isEmpty()) {
            return !target.exists() || target.delete()
        }
        val tmp = File(target.parentFile, target.name + ".tmp")
        return runCatching {
            val json = JSONObject().put("version", 1)
            meta.title?.let { json.put("title", it) }
            val levels = JSONArray()
            meta.waveform.forEach { levels.put(it.toDouble()) }
            json.put("waveform", levels)
            tmp.writeText(json.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }.onFailure { runCatching { tmp.delete() } }.isSuccess
    }

    fun read(clipFile: File): PdfAudioClipMeta {
        val source = sidecarFor(clipFile)
        if (!source.isFile) return PdfAudioClipMeta()
        return runCatching {
            val json = JSONObject(source.readText(Charsets.UTF_8))
            val levels = json.optJSONArray("waveform")
            PdfAudioClipMeta(
                title = PdfAudioPlaybackMath.cleanTitle(json.optString("title")),
                waveform = if (levels == null) {
                    emptyList()
                } else {
                    List(levels.length()) { levels.optDouble(it, 0.0).toFloat().coerceIn(0f, 1f) }
                }
            )
        }.getOrDefault(PdfAudioClipMeta())
    }

    fun cleanupOrphans(dir: File) {
        dir.listFiles { f -> f.isFile && f.name.endsWith(SUFFIX) }?.forEach { side ->
            if (!File(dir, side.name.removeSuffix(SUFFIX)).exists()) runCatching { side.delete() }
        }
        dir.listFiles { f -> f.isFile && f.name.endsWith("$SUFFIX.tmp") }?.forEach { runCatching { it.delete() } }
    }
}

private fun cueKindLabel(kind: PdfAudioCueKind): String = when (kind) {
    PdfAudioCueKind.PAGE_CHANGE -> "Page"
    PdfAudioCueKind.BOOKMARK -> "Bookmark"
    PdfAudioCueKind.ANNOTATION -> "Note"
    PdfAudioCueKind.MANUAL -> "Cue"
}

/** Player for the loaded clip: waveform, seek bar, -10s / play / +10s, speeds and cue list. */
@Composable
internal fun PdfStudioAudioPlayerCard(controller: PdfAudioRecorderController) {
    val clipId = controller.playingClipId ?: return
    val uiTokens = remember { resolvePdfAnnotationUiTokens(isLight = false) }
    val duration = controller.playbackDurationMs.coerceAtLeast(1L)
    // While the thumb is dragged it shows the drag value; the seek happens on release.
    var dragMs by remember(clipId) { mutableStateOf<Float?>(null) }
    val shownMs = dragMs?.toLong() ?: controller.playbackPositionMs.coerceIn(0L, duration)
    val levels = controller.waveformByClip[clipId].orEmpty()
    val cues = controller.cuesByClip[clipId].orEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(uiTokens.tileSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("pdf_audio_player_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (levels.isNotEmpty()) {
            val latestDuration by rememberUpdatedState(duration)
            val played = shownMs.toFloat() / duration
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .pointerInput(clipId) {
                        detectTapGestures { pos ->
                            val fraction = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            controller.seekTo((fraction * latestDuration).toLong())
                        }
                    }
                    .semantics { contentDescription = "Audio waveform, tap to seek" }
                    .testTag("pdf_audio_waveform")
            ) {
                val slot = size.width / levels.size
                val barWidth = (slot * 0.6f).coerceAtLeast(1f)
                levels.forEachIndexed { i, level ->
                    val barHeight = (size.height * level).coerceAtLeast(2f)
                    drawRoundRect(
                        color = if ((i + 0.5f) / levels.size <= played) uiTokens.amberAccent
                        else uiTokens.textSecondary.copy(alpha = 0.4f),
                        topLeft = Offset(i * slot + (slot - barWidth) / 2f, (size.height - barHeight) / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
        }
        Slider(
            value = shownMs.toFloat(),
            onValueChange = { dragMs = it },
            onValueChangeFinished = {
                dragMs?.let { controller.seekTo(it.toLong()) }
                dragMs = null
            },
            valueRange = 0f..duration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = uiTokens.amberAccent,
                activeTrackColor = uiTokens.amberAccent,
                inactiveTrackColor = uiTokens.textSecondary.copy(alpha = 0.3f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Playback position" }
                .testTag("pdf_audio_seek_bar")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatElapsedMmSs((shownMs / 1000L).toInt()), fontSize = 12.sp, color = uiTokens.textSecondary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { controller.skipBy(-PdfAudioPlaybackMath.SKIP_MS) },
                    modifier = Modifier.size(48.dp).testTag("pdf_audio_back10_btn")
                ) {
                    Icon(Icons.Default.Replay10, contentDescription = "Back 10 seconds", tint = uiTokens.textPrimary)
                }
                IconButton(
                    onClick = { controller.togglePause() },
                    modifier = Modifier.size(48.dp).testTag("pdf_audio_pause_btn")
                ) {
                    Icon(
                        imageVector = if (controller.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (controller.isPaused) "Resume playback" else "Pause playback",
                        tint = uiTokens.amberAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(
                    onClick = { controller.skipBy(PdfAudioPlaybackMath.SKIP_MS) },
                    modifier = Modifier.size(48.dp).testTag("pdf_audio_forward10_btn")
                ) {
                    Icon(Icons.Default.Forward10, contentDescription = "Forward 10 seconds", tint = uiTokens.textPrimary)
                }
                IconButton(
                    onClick = { controller.stopPlayback() },
                    modifier = Modifier.size(48.dp).testTag("pdf_audio_stop_play_btn")
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop playback", tint = uiTokens.textSecondary)
                }
            }
            Text(formatElapsedMmSs((duration / 1000L).toInt()), fontSize = 12.sp, color = uiTokens.textSecondary)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PdfAudioPlaybackMath.SPEED_CHOICES.forEach { speed ->
                val selected = controller.playbackSpeed == speed
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) uiTokens.amberMutedContainer else uiTokens.sheetSurface)
                        .clickable { controller.setSpeed(speed) }
                        .testTag("pdf_audio_speed_$speed")
                ) {
                    Text(
                        text = PdfAudioPlaybackMath.speedLabel(speed),
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) uiTokens.amberAccent else uiTokens.textSecondary
                    )
                }
            }
        }
        if (cues.isNotEmpty()) {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 144.dp)) {
                items(cues, key = { it.id }) { cue ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { controller.seekTo(cue.offsetMs) }
                            .testTag("pdf_audio_cue_${cue.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            formatElapsedMmSs((cue.offsetMs / 1000L).toInt()),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = uiTokens.amberAccent
                        )
                        // Reader pages are zero-based internally.
                        val pageText = if (cue.page >= 0) " · p. ${cue.page + 1}" else ""
                        Text(cueKindLabel(cue.kind) + pageText, fontSize = 12.sp, color = uiTokens.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfStudioAudioRenameDialog(
    clip: PdfStudioAudioClip,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(clip.id) { mutableStateOf(clip.displayName) }
    IosAlertDialog(
        title = "Rename recording",
        onDismissRequest = onDismiss,
        confirmLabel = "Save",
        onConfirm = {
            onRename(draft)
            onDismiss()
        },
        confirmTestTag = "pdf_audio_rename_save"
    ) {
        IosTextField(
            value = draft,
            onValueChange = { draft = it.take(PdfAudioPlaybackMath.MAX_TITLE_LENGTH) },
            placeholder = "Recording name",
            modifier = Modifier.fillMaxWidth().testTag("pdf_audio_rename_field")
        )
    }
}

/** Draggable recording pill shown over the reader while the audio sheet is closed. */
@Composable
internal fun PdfStudioAudioLivePill(
    elapsedSeconds: Int,
    onOpen: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var pillSize by remember { mutableStateOf(IntSize.Zero) }
    val pulse = rememberInfiniteTransition(label = "mic_pulse")
    val micAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 700), RepeatMode.Reverse),
        label = "mic_alpha"
    )
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val topGap = with(density) { 96.dp.toPx() }
        // Starts centred below the reader chrome; clamped so it can never leave the screen.
        val freeX = (constraints.maxWidth - pillSize.width).coerceAtLeast(0).toFloat()
        val freeY = (constraints.maxHeight - pillSize.height).coerceAtLeast(0).toFloat()
        val homeX = freeX / 2f
        val homeY = topGap.coerceAtMost(freeY)
        val x = (homeX + dragX).coerceIn(0f, freeX)
        val y = (homeY + dragY).coerceIn(0f, freeY)
        val latestFree by rememberUpdatedState(Offset(freeX, freeY))
        val latestHome by rememberUpdatedState(Offset(homeX, homeY))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .onSizeChanged { pillSize = it }
                .clip(RoundedCornerShape(percent = 50))
                .background(Color(0xF2171717))
                .pointerInput(Unit) {
                    detectDragGestures { change, amount ->
                        change.consume()
                        dragX = (dragX + amount.x).coerceIn(-latestHome.x, latestFree.x - latestHome.x)
                        dragY = (dragY + amount.y).coerceIn(-latestHome.y, latestFree.y - latestHome.y)
                    }
                }
                .clickable(onClick = onOpen)
                .padding(start = 14.dp)
                .semantics { contentDescription = "Recording in progress, open audio notes" }
                .testTag("pdf_audio_live_pill")
        ) {
            Icon(
                Icons.Default.Mic,
                contentDescription = null,
                tint = Color(0xFFEF4444).copy(alpha = micAlpha),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = formatElapsedMmSs(elapsedSeconds),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(start = 8.dp)
            )
            IconButton(onClick = onStop, modifier = Modifier.size(48.dp).testTag("pdf_audio_live_stop_btn")) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFEF4444))
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
