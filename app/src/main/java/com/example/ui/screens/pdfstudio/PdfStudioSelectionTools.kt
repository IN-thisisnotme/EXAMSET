package com.example.ui.screens.pdfstudio

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.AnnotationSchemaMigrator
import com.example.model.CanvasObjectKind
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.StudyDocumentJsonCodec
import com.example.util.AppPrivateDocumentStore
import java.io.File
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Copy, paste and reusable stickers for a lasso selection (mask tape is not copied). */
internal object PdfSelectionClip {
    var copied by mutableStateOf<PageAnnotationsPayload?>(null)
    var pending by mutableStateOf<PageAnnotationsPayload?>(null)

    private fun subset(p: PageAnnotationsPayload, s: PdfLassoSelectionSet) = PageAnnotationsPayload(
        inkStrokes = p.inkStrokes.filter { it.id in s.inkIds },
        highlights = p.highlights.filter { it.id in s.highlightIds },
        shapes = p.shapes.filter { it.id in s.shapeIds },
        textNotes = p.textNotes.filter { it.id in s.noteIds },
        canvasObjects = p.canvasObjects.filter { it.id in s.canvasObjectIds }
    )

    private fun folder(context: Context, name: String) = File(context.filesDir, name).apply { mkdirs() }

    /** Unused image files are swept from the asset folder, so keep a second copy. */
    private fun keepImages(context: Context, items: PageAnnotationsPayload) {
        items.canvasObjects.filter { it.kind == CanvasObjectKind.IMAGE_OBJECT }.forEach {
            runCatching {
                AppPrivateDocumentStore.resolvePrivateAssetFile(context, it.assetRef)
                    .copyTo(File(folder(context, "selection_images"), it.assetRef), overwrite = true)
            }
        }
    }

    private fun restoreImages(context: Context, items: PageAnnotationsPayload) {
        items.canvasObjects.filter { it.kind == CanvasObjectKind.IMAGE_OBJECT }.forEach {
            runCatching {
                val target = AppPrivateDocumentStore.resolvePrivateAssetFile(context, it.assetRef)
                if (!target.exists()) File(folder(context, "selection_images"), it.assetRef).copyTo(target)
            }
        }
    }

    private fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun copy(context: Context, payload: PageAnnotationsPayload, selection: PdfLassoSelectionSet) {
        val items = subset(payload, selection)
        keepImages(context, items)
        copied = items
        toast(context, "Copied. Paste it from the image tool.")
    }

    fun saveSticker(context: Context, payload: PageAnnotationsPayload, selection: PdfLassoSelectionSet) {
        val items = subset(payload, selection)
        keepImages(context, items)
        val saved = runCatching {
            File(folder(context, "selection_stickers"), "${System.currentTimeMillis()}.json")
                .writeText(AnnotationSchemaMigrator.encodePayload(items))
        }.isSuccess
        toast(context, if (saved) "Sticker saved" else "Could not save sticker")
    }

    fun stickers(context: Context): List<PageAnnotationsPayload> {
        val items = folder(context, "selection_stickers").listFiles().orEmpty().sortedBy { it.name }
            .map { StudyDocumentJsonCodec.parsePageAnnotations(it.readText()) }
        items.forEach { restoreImages(context, it) }
        copied?.let { restoreImages(context, it) }
        return items
    }
}

/** Adds the items with new ids, centred on the tapped point. */
internal fun pastePdfSelection(
    page: PageAnnotationsPayload,
    items: PageAnnotationsPayload,
    at: NormalizedPoint
): PageAnnotationsPayload {
    fun id() = "paste_" + UUID.randomUUID()
    val fresh = items.copy(
        inkStrokes = items.inkStrokes.map { it.copy(id = id()) },
        highlights = items.highlights.map { it.copy(id = id()) },
        shapes = items.shapes.map { it.copy(id = id()) },
        textNotes = items.textNotes.map { it.copy(id = id()) },
        canvasObjects = items.canvasObjects.map { it.copy(id = id()) }
    )
    val all = PdfLassoSelectionSet(
        inkIds = fresh.inkStrokes.map { it.id }.toSet(),
        highlightIds = fresh.highlights.map { it.id }.toSet(),
        shapeIds = fresh.shapes.map { it.id }.toSet(),
        noteIds = fresh.textNotes.map { it.id }.toSet(),
        canvasObjectIds = fresh.canvasObjects.map { it.id }.toSet()
    )
    val b = PdfLassoOperations.computeSelectionBounds(
        fresh, emptyList(), all.inkIds, all.highlightIds, all.shapeIds, all.noteIds, all.canvasObjectIds, emptySet()
    ) ?: return page
    val moved = PdfLassoOperations.translateSelection(
        fresh, emptyList(), all, at.x - (b.x + b.width / 2), at.y - (b.y + b.height / 2)
    ).first
    return page.copy(
        inkStrokes = page.inkStrokes + moved.inkStrokes,
        highlights = page.highlights + moved.highlights,
        shapes = page.shapes + moved.shapes,
        textNotes = page.textNotes + moved.textNotes,
        canvasObjects = page.canvasObjects + moved.canvasObjects
    )
}

/** Order changes within each kind of item; the kinds themselves keep their fixed layers. */
internal fun reorderPdfSelection(
    p: PageAnnotationsPayload,
    s: PdfLassoSelectionSet,
    toFront: Boolean
): PageAnnotationsPayload {
    fun <T> List<T>.moved(selected: (T) -> Boolean): List<T> {
        val (chosen, rest) = partition(selected)
        return if (toFront) rest + chosen else chosen + rest
    }
    return p.copy(
        inkStrokes = p.inkStrokes.moved { it.id in s.inkIds },
        highlights = p.highlights.moved { it.id in s.highlightIds },
        shapes = p.shapes.moved { it.id in s.shapeIds },
        canvasObjects = p.canvasObjects.moved { it.id in s.canvasObjectIds }
    )
}

/** Turns strokes exactly and images with their centre; boxes, notes and tape move but stay upright. */
internal fun rotatePdfSelection(
    p: PageAnnotationsPayload,
    masks: List<MaskTapeBox>,
    s: PdfLassoSelectionSet,
    degrees: Float,
    stage: IntSize,
    pageRotation: Int
): Pair<PageAnnotationsPayload, List<MaskTapeBox>> {
    val bounds = s.bounds ?: return p to masks
    // Page pixels are not square in normalized units, so turn in the unrotated page's pixels.
    val sideways = pageRotation == 90 || pageRotation == 270
    val w = (if (sideways) stage.height else stage.width).coerceAtLeast(1).toFloat()
    val h = (if (sideways) stage.width else stage.height).coerceAtLeast(1).toFloat()
    val cx = (bounds.x + bounds.width / 2) * w
    val cy = (bounds.y + bounds.height / 2) * h
    val c = cos(Math.toRadians(degrees.toDouble())).toFloat()
    val n = sin(Math.toRadians(degrees.toDouble())).toFloat()
    fun turn(pt: NormalizedPoint): NormalizedPoint {
        val x = pt.x * w - cx
        val y = pt.y * h - cy
        return NormalizedPoint(
            ((cx + x * c - y * n) / w).coerceIn(0f, 1f),
            ((cy + x * n + y * c) / h).coerceIn(0f, 1f)
        )
    }
    fun move(r: NormalizedRect): NormalizedRect {
        val centre = turn(NormalizedPoint(r.x + r.width / 2, r.y + r.height / 2))
        return r.copy(
            x = (centre.x - r.width / 2).coerceIn(0f, (1f - r.width).coerceAtLeast(0f)),
            y = (centre.y - r.height / 2).coerceIn(0f, (1f - r.height).coerceAtLeast(0f))
        )
    }
    val next = p.copy(
        inkStrokes = p.inkStrokes.map { if (it.id in s.inkIds) it.copy(points = it.points.map(::turn)) else it },
        highlights = p.highlights.map {
            if (it.id in s.highlightIds) it.copy(rect = it.rect?.let(::move), points = it.points.map(::turn)) else it
        },
        shapes = p.shapes.map {
            if (it.id in s.shapeIds) {
                it.copy(
                    rect = move(it.rect),
                    start = it.start?.let(::turn),
                    end = it.end?.let(::turn),
                    points = it.points.map(::turn)
                )
            } else it
        },
        textNotes = p.textNotes.map { if (it.id in s.noteIds) it.copy(position = turn(it.position)) else it },
        canvasObjects = p.canvasObjects.map {
            if (it.id in s.canvasObjectIds) {
                it.copy(rect = move(it.rect), rotationDeg = (it.rotationDeg + degrees) % 360f)
            } else it
        }
    )
    return next to masks.map { if (it.id in s.maskIds) it.copy(rect = move(it.rect)) else it }
}

/** Dashed box with four resize corners and a rotate handle. Changes apply when the finger lifts. */
@Composable
internal fun PdfSelectionFrame(
    bounds: NormalizedRect,
    stageSize: IntSize,
    onScale: (Float) -> Unit,
    onRotate: (Float) -> Unit
) {
    val left = bounds.x * stageSize.width
    val top = bounds.y * stageSize.height
    val right = left + bounds.width * stageSize.width
    val bottom = top + bounds.height * stageSize.height
    val centre = Offset((left + right) / 2, (top + bottom) / 2)
    val amber = Color(0xFFFBBF24)

    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            color = amber,
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top),
            style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
        )
    }
    listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom)).forEach { corner ->
        PdfSelectionHandle(corner, centre, round = false) { end ->
            val before = hypot(corner.x - centre.x, corner.y - centre.y)
            if (before > 1f) onScale(hypot(end.x - centre.x, end.y - centre.y) / before)
        }
    }
    val gap = with(LocalDensity.current) { 28.dp.toPx() }
    val start = Offset((right + gap).coerceAtMost(stageSize.width - gap / 2), centre.y)
    PdfSelectionHandle(start, centre, round = true) { end ->
        onRotate(Math.toDegrees(atan2(end.y - centre.y, end.x - centre.x).toDouble()).toFloat())
    }
}

@Composable
private fun PdfSelectionHandle(at: Offset, centre: Offset, round: Boolean, onDrop: (Offset) -> Unit) {
    val half = with(LocalDensity.current) { 18.dp.toPx() }
    var drag by remember(at) { mutableStateOf(Offset.Zero) }
    val latestDrop by rememberUpdatedState(onDrop)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { IntOffset((at.x + drag.x - half).roundToInt(), (at.y + drag.y - half).roundToInt()) }
            .size(36.dp)
            .pointerInput(at, centre) {
                detectDragGestures(
                    onDrag = { change, amount ->
                        change.consume()
                        drag += amount
                    },
                    onDragEnd = {
                        latestDrop(at + drag)
                        drag = Offset.Zero
                    },
                    onDragCancel = { drag = Offset.Zero }
                )
            }
    ) {
        if (round) {
            Box(Modifier.size(34.dp).background(Color(0xFFFBBF24), CircleShape), Alignment.Center) {
                Text("\u21bb", color = Color.Black)
            }
        } else {
            Box(Modifier.size(18.dp).background(Color(0xFFFBBF24)).border(1.dp, Color.White))
        }
    }
}

@Composable
internal fun BoxScope.PdfSelectionPasteLayer(
    toCanonical: (NormalizedPoint) -> NormalizedPoint,
    onPaste: (PageAnnotationsPayload, NormalizedPoint) -> Unit
) {
    val items = PdfSelectionClip.pending ?: return
    val latestPaste by rememberUpdatedState(onPaste)
    val latestToCanonical by rememberUpdatedState(toCanonical)
    Box(
        Modifier.matchParentSize().pointerInput(items) {
            detectTapGestures { tap ->
                PdfSelectionClip.pending = null
                latestPaste(items, latestToCanonical(NormalizedPoint(tap.x / size.width, tap.y / size.height)))
            }
        }
    )
    Surface(color = Color(0xCC555555), modifier = Modifier.align(Alignment.Center)) {
        TextButton(onClick = { PdfSelectionClip.pending = null }) {
            Text("Tap where you want to paste. Tap here to cancel.", color = Color.White)
        }
    }
}
