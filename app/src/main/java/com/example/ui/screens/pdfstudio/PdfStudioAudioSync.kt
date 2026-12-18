package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NormalizedPoint
import com.example.model.PageAnnotationsPayload
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

/*
 * Chunk 4I — Bidirectional Audio & PDF Synchronisation (Android).
 *
 * Cues are stored as a small JSON sidecar next to each voice clip
 * (`<clip>.m4a.cues.json`). The original PDF is never touched and no Room schema change is needed.
 */

enum class PdfAudioCueKind { PAGE_CHANGE, BOOKMARK, ANNOTATION, MANUAL }

data class PdfAudioCue(
    val id: String,
    val clipId: String,
    val offsetMs: Long,
    val page: Int,
    val kind: PdfAudioCueKind,
    val annotationId: String? = null
)

/** Where an annotation's audio starts: which clip and at what offset. */
data class PdfAudioAnnotationLink(
    val clipId: String,
    val offsetMs: Long,
    val page: Int
)

/** Pure helpers (no Android dependencies) so they can be unit tested on the JVM. */
internal object PdfAudioCueMath {
    const val DEFAULT_PRE_ROLL_MS = 1500L
    val PRE_ROLL_CHOICES_MS = listOf(0L, 1500L, 3000L)

    fun preRollSeekMs(cueOffsetMs: Long, preRollMs: Long = DEFAULT_PRE_ROLL_MS): Long =
        (cueOffsetMs - preRollMs.coerceAtLeast(0L)).coerceAtLeast(0L)

    /** Page the recording was on at [positionMs]: the last cue at or before that time. */
    fun pageAt(cues: List<PdfAudioCue>, positionMs: Long): Int? {
        var best: PdfAudioCue? = null
        for (cue in cues) {
            if (cue.page < 0 || cue.offsetMs > positionMs) continue
            if (best == null || cue.offsetMs >= best.offsetMs) best = cue
        }
        return best?.page
    }

    /** True when a new page-change cue adds information (page differs from the last cue's page). */
    fun shouldAddPageCue(existing: List<PdfAudioCue>, page: Int): Boolean {
        if (page < 0) return false
        val last = existing.lastOrNull { it.page >= 0 } ?: return true
        return last.page != page
    }

    /** Earliest cue per annotation id, so a badge always seeks to where the annotation was made. */
    fun linksFromCues(cues: List<PdfAudioCue>): Map<String, PdfAudioAnnotationLink> {
        val out = LinkedHashMap<String, PdfAudioAnnotationLink>()
        for (cue in cues.sortedBy { it.offsetMs }) {
            val annotationId = cue.annotationId ?: continue
            if (annotationId !in out) {
                out[annotationId] = PdfAudioAnnotationLink(cue.clipId, cue.offsetMs, cue.page)
            }
        }
        return out
    }
}

/** Atomic, corruption-tolerant sidecar persistence. */
internal object PdfAudioCueStore {
    private const val SUFFIX = ".cues.json"

    fun sidecarFor(clipFile: File): File = File(clipFile.parentFile, clipFile.name + SUFFIX)

    fun isSidecar(file: File): Boolean = file.name.endsWith(SUFFIX)

    fun clipNameOfSidecar(file: File): String = file.name.removeSuffix(SUFFIX)

    fun write(clipFile: File, cues: List<PdfAudioCue>) {
        val target = sidecarFor(clipFile)
        if (cues.isEmpty()) {
            runCatching { target.delete() }
            return
        }
        val arr = JSONArray()
        cues.sortedBy { it.offsetMs }.forEach { cue ->
            arr.put(
                JSONObject()
                    .put("id", cue.id)
                    .put("offsetMs", cue.offsetMs)
                    .put("page", cue.page)
                    .put("kind", cue.kind.name)
                    .apply { cue.annotationId?.let { put("annotationId", it) } }
            )
        }
        val tmp = File(target.parentFile, target.name + ".tmp")
        runCatching {
            tmp.writeText(JSONObject().put("version", 1).put("cues", arr).toString(), Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }.onFailure { runCatching { tmp.delete() } }
    }

    fun read(clipFile: File): List<PdfAudioCue> {
        val source = sidecarFor(clipFile)
        if (!source.isFile) return emptyList()
        return runCatching {
            val arr = JSONObject(source.readText(Charsets.UTF_8)).optJSONArray("cues") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val kind = runCatching { PdfAudioCueKind.valueOf(o.optString("kind")) }
                        .getOrDefault(PdfAudioCueKind.MANUAL)
                    add(
                        PdfAudioCue(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            clipId = clipFile.name,
                            offsetMs = o.optLong("offsetMs", 0L).coerceAtLeast(0L),
                            page = o.optInt("page", -1),
                            kind = kind,
                            annotationId = o.optString("annotationId").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }.sortedBy { it.offsetMs }
        }.getOrDefault(emptyList())
    }

    /** Remove sidecars whose clip no longer exists (crash recovery / manual deletes). */
    fun cleanupOrphans(dir: File) {
        dir.listFiles { f -> f.isFile && isSidecar(f) }?.forEach { side ->
            if (!File(dir, clipNameOfSidecar(side)).exists()) runCatching { side.delete() }
        }
        dir.listFiles { f -> f.isFile && f.name.endsWith("$SUFFIX.tmp") }?.forEach { runCatching { it.delete() } }
    }
}

/** Provided once by the reader screen; read by the canvas to draw tiny audio badges. */
@Immutable
internal class PdfAudioAnnotationLinks(
    val linkedIds: Set<String>,
    val onPlay: (annotationId: String) -> Unit
)

internal val LocalPdfAudioAnnotationLinks = staticCompositionLocalOf<PdfAudioAnnotationLinks?> { null }

/**
 * Compact (12dp) audio badges anchored to linked annotations on one page.
 * Visual size is 12dp; the hit target is 24dp. Only annotations that currently exist get a badge,
 * so deleted annotations simply lose theirs.
 */
@Composable
internal fun PdfAudioAnnotationBadges(
    payload: PageAnnotationsPayload,
    links: PdfAudioAnnotationLinks,
    stageW: Float,
    stageH: Float,
    displayPoint: (NormalizedPoint) -> NormalizedPoint
) {
    val anchors = remember(payload, links.linkedIds) {
        val out = LinkedHashMap<String, NormalizedPoint>()
        payload.textNotes.forEach { n ->
            if (n.id in links.linkedIds) {
                out[n.id] = NormalizedPoint(
                    n.position.x.coerceIn(0f, 0.85f),
                    n.position.y.coerceIn(0f, 0.90f)
                )
            }
        }
        payload.shapes.forEach { s ->
            if (s.id in links.linkedIds) out[s.id] = NormalizedPoint(s.rect.x + s.rect.width, s.rect.y)
        }
        payload.highlights.forEach { h ->
            if (h.id in links.linkedIds) {
                val r = h.rect
                val p = if (r != null) NormalizedPoint(r.x + r.width, r.y) else h.points.lastOrNull()
                if (p != null) out[h.id] = p
            }
        }
        payload.inkStrokes.forEach { s ->
            if (s.id in links.linkedIds) s.points.lastOrNull()?.let { out[s.id] = it }
        }
        out
    }
    if (anchors.isEmpty()) return
    val density = LocalDensity.current
    val halfHit = with(density) { 12.dp.roundToPx() }
    anchors.forEach { (annotationId, anchor) ->
        val d = displayPoint(anchor)
        val xPx = (d.x.coerceIn(0f, 1f) * stageW).roundToInt() - halfHit
        val yPx = (d.y.coerceIn(0f, 1f) * stageH).roundToInt() - halfHit
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(xPx, yPx) }
                .size(24.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { links.onPlay(annotationId) }
                .semantics { contentDescription = "Play linked audio" }
                .testTag("pdf_audio_badge_$annotationId")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF59E0B))
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(8.dp)
                )
            }
        }
    }
}

/** Subtle pill shown after a manual scroll paused Follow Mode. */
@Composable
internal fun PdfStudioAudioResumeFollowPill(
    onResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(Color(0xE6171717))
            .clickable(onClick = onResume)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = "Resume following audio" }
            .testTag("pdf_audio_resume_follow_pill")
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            tint = Color(0xFFF59E0B),
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "Resume follow",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}
