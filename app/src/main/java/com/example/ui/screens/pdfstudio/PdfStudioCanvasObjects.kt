package com.example.ui.screens.pdfstudio

import com.example.ui.components.rememberStableSafeDrawingBottomDp
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LineWeight
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.StickyNote2
// [DEPRECATED 2026-12-16] Reason: Converted PdfCanvasTextBoxBottomSheet to native iOS sheet/input/button primitives. Restore if: reverting text box sheet to Material3 components.
// import androidx.compose.material3.Button
// import androidx.compose.material3.ButtonDefaults
// import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// import androidx.compose.material3.ModalBottomSheet
// import androidx.compose.material3.OutlinedButton
// import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
// import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
// import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosTextField
import com.example.ui.components.IosTintedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.R
import com.example.model.CanvasObjectAnnotation
import com.example.model.CanvasObjectKind
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.StudioTool
import com.example.model.StudyDocumentGeometry
import com.example.model.TextNoteAnnotation
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.AppPrivateDocumentStore
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class PdfLassoSelectionSet(
    val inkIds: Set<String> = emptySet(),
    val highlightIds: Set<String> = emptySet(),
    val shapeIds: Set<String> = emptySet(),
    val noteIds: Set<String> = emptySet(),
    val canvasObjectIds: Set<String> = emptySet(),
    val maskIds: Set<String> = emptySet(),
    val bounds: NormalizedRect? = null
) {
    val isEmpty: Boolean
        get() = inkIds.isEmpty() &&
            highlightIds.isEmpty() &&
            shapeIds.isEmpty() &&
            noteIds.isEmpty() &&
            canvasObjectIds.isEmpty() &&
            maskIds.isEmpty()

    val totalCount: Int
        get() = inkIds.size + highlightIds.size + shapeIds.size + noteIds.size + canvasObjectIds.size + maskIds.size
}

internal object PdfLassoOperations {
    fun computeSelection(
        poly: List<NormalizedPoint>,
        payload: PageAnnotationsPayload,
        masks: List<MaskTapeBox>
    ): PdfLassoSelectionSet {
        if (poly.size < 3) return PdfLassoSelectionSet()
        val inkIds = payload.inkStrokes
            .filter { PdfStudioCanvasMath.polylineIntersectsPolygon(it.points, poly) }
            .map { it.id }.toSet()
        val hlIds = payload.highlights.filter { hl ->
            (hl.rect != null && PdfStudioCanvasMath.rectIntersectsPolygon(hl.rect, poly)) ||
                PdfStudioCanvasMath.polylineIntersectsPolygon(hl.points, poly)
        }.map { it.id }.toSet()
        val shapeIds = payload.shapes
            .filter { PdfStudioCanvasMath.rectIntersectsPolygon(it.rect, poly) }
            .map { it.id }.toSet()
        val noteIds = payload.textNotes
            .filter { PdfStudioCanvasMath.pointInPolygon(it.position, poly) }
            .map { it.id }.toSet()
        val objIds = payload.canvasObjects
            .filter { PdfStudioCanvasMath.rectIntersectsPolygon(it.rect, poly) }
            .map { it.id }.toSet()
        val maskIds = masks
            .filter { PdfStudioCanvasMath.rectIntersectsPolygon(it.rect, poly) }
            .map { it.id }.toSet()

        val bounds = computeSelectionBounds(payload, masks, inkIds, hlIds, shapeIds, noteIds, objIds, maskIds)
        return PdfLassoSelectionSet(inkIds, hlIds, shapeIds, noteIds, objIds, maskIds, bounds)
    }

    fun computeSelectionBounds(
        payload: PageAnnotationsPayload,
        masks: List<MaskTapeBox>,
        inkIds: Set<String>,
        highlightIds: Set<String>,
        shapeIds: Set<String>,
        noteIds: Set<String>,
        objIds: Set<String>,
        maskIds: Set<String>
    ): NormalizedRect? {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var any = false

        fun expandPt(x: Float, y: Float) {
            minX = min(minX, x)
            minY = min(minY, y)
            maxX = max(maxX, x)
            maxY = max(maxY, y)
            any = true
        }

        fun expandRect(r: NormalizedRect) {
            expandPt(r.x, r.y)
            expandPt(r.x + r.width, r.y + r.height)
        }

        payload.inkStrokes.filter { it.id in inkIds }.forEach { st ->
            st.points.forEach { expandPt(it.x, it.y) }
        }
        payload.highlights.filter { it.id in highlightIds }.forEach { hl ->
            hl.rect?.let { expandRect(it) }
            hl.points.forEach { expandPt(it.x, it.y) }
        }
        payload.shapes.filter { it.id in shapeIds }.forEach { expandRect(it.rect) }
        payload.textNotes.filter { it.id in noteIds }.forEach { n ->
            expandPt(n.position.x - 0.02f, n.position.y - 0.02f)
            expandPt(n.position.x + 0.08f, n.position.y + 0.05f)
        }
        payload.canvasObjects.filter { it.id in objIds }.forEach { expandRect(it.rect) }
        masks.filter { it.id in maskIds }.forEach { expandRect(it.rect) }

        if (!any) return null
        return NormalizedRect(
            x = minX.coerceIn(0f, 0.98f),
            y = minY.coerceIn(0f, 0.98f),
            width = (maxX - minX).coerceIn(0.02f, 1f),
            height = (maxY - minY).coerceIn(0.02f, 1f)
        )
    }

    fun translateSelection(
        payload: PageAnnotationsPayload,
        masks: List<MaskTapeBox>,
        selection: PdfLassoSelectionSet,
        dx: Float,
        dy: Float
    ): Pair<PageAnnotationsPayload, List<MaskTapeBox>> {
        fun shiftPt(p: NormalizedPoint) = NormalizedPoint((p.x + dx).coerceIn(0f, 1f), (p.y + dy).coerceIn(0f, 1f))
        fun shiftRect(r: NormalizedRect) = r.copy(
            x = (r.x + dx).coerceIn(0f, (1f - r.width).coerceAtLeast(0f)),
            y = (r.y + dy).coerceIn(0f, (1f - r.height).coerceAtLeast(0f))
        )

        val nextPayload = payload.copy(
            inkStrokes = payload.inkStrokes.map { st ->
                if (st.id in selection.inkIds) st.copy(points = st.points.map(::shiftPt)) else st
            },
            highlights = payload.highlights.map { hl ->
                if (hl.id in selection.highlightIds) {
                    hl.copy(
                        rect = hl.rect?.let(::shiftRect),
                        points = hl.points.map(::shiftPt)
                    )
                } else hl
            },
            shapes = payload.shapes.map { sh ->
                if (sh.id in selection.shapeIds) {
                    sh.copy(
                        rect = shiftRect(sh.rect),
                        start = sh.start?.let(::shiftPt),
                        end = sh.end?.let(::shiftPt),
                        points = sh.points.map(::shiftPt)
                    )
                } else sh
            },
            textNotes = payload.textNotes.map { n ->
                if (n.id in selection.noteIds) n.copy(position = shiftPt(n.position)) else n
            },
            canvasObjects = payload.canvasObjects.map { obj ->
                if (obj.id in selection.canvasObjectIds) {
                    obj.copy(rect = shiftRect(obj.rect), points = obj.points.map(::shiftPt))
                } else obj
            }
        )
        val nextMasks = masks.map { m ->
            if (m.id in selection.maskIds) m.copy(rect = shiftRect(m.rect)) else m
        }
        return nextPayload to nextMasks
    }

    fun duplicateSelection(
        payload: PageAnnotationsPayload,
        masks: List<MaskTapeBox>,
        selection: PdfLassoSelectionSet,
        makeId: (String) -> String
    ): Pair<PageAnnotationsPayload, List<MaskTapeBox>> {
        val d = 0.03f
        fun offsetPt(p: NormalizedPoint) = NormalizedPoint((p.x + d).coerceIn(0f, 1f), (p.y + d).coerceIn(0f, 1f))
        fun offsetRect(r: NormalizedRect) = r.copy(
            x = (r.x + d).coerceIn(0f, (1f - r.width).coerceAtLeast(0f)),
            y = (r.y + d).coerceIn(0f, (1f - r.height).coerceAtLeast(0f))
        )

        val dupInk = payload.inkStrokes.filter { it.id in selection.inkIds }.map {
            it.copy(id = makeId("ink"), points = it.points.map(::offsetPt))
        }
        val dupHl = payload.highlights.filter { it.id in selection.highlightIds }.map {
            it.copy(id = makeId("hl"), rect = it.rect?.let(::offsetRect), points = it.points.map(::offsetPt))
        }
        val dupShapes = payload.shapes.filter { it.id in selection.shapeIds }.map {
            it.copy(
                id = makeId("sh"),
                rect = offsetRect(it.rect),
                start = it.start?.let(::offsetPt),
                end = it.end?.let(::offsetPt),
                points = it.points.map(::offsetPt)
            )
        }
        val dupNotes = payload.textNotes.filter { it.id in selection.noteIds }.map {
            it.copy(id = makeId("note"), position = offsetPt(it.position))
        }
        val dupObjs = payload.canvasObjects.filter { it.id in selection.canvasObjectIds }.map {
            it.copy(id = makeId("obj"), rect = offsetRect(it.rect), points = it.points.map(::offsetPt))
        }
        val dupMasks = masks.filter { it.id in selection.maskIds }.map {
            it.copy(id = makeId("mask"), rect = offsetRect(it.rect))
        }
        return payload.copy(
            inkStrokes = payload.inkStrokes + dupInk,
            highlights = payload.highlights + dupHl,
            shapes = payload.shapes + dupShapes,
            textNotes = payload.textNotes + dupNotes,
            canvasObjects = payload.canvasObjects + dupObjs
        ) to (masks + dupMasks)
    }

    /**
     * Chunk 4F-3: uniformly scale the selected objects about the centre of their geometry.
     * The factor is limited so the group stays on the page, and the group is shifted (not clamped
     * point by point) when it would cross an edge, so shapes are never distorted.
     * Stroke widths are unchanged; see [scaleSelectionStrokeWidth].
     */
    fun scaleSelection(
        payload: PageAnnotationsPayload,
        masks: List<MaskTapeBox>,
        selection: PdfLassoSelectionSet,
        factor: Float
    ): Pair<PageAnnotationsPayload, List<MaskTapeBox>> {
        val xs = mutableListOf<Float>()
        val ys = mutableListOf<Float>()
        fun addPt(p: NormalizedPoint) {
            xs += p.x
            ys += p.y
        }
        fun addRect(r: NormalizedRect) {
            xs += r.x
            xs += r.x + r.width
            ys += r.y
            ys += r.y + r.height
        }
        payload.inkStrokes.filter { it.id in selection.inkIds }.forEach { it.points.forEach(::addPt) }
        payload.highlights.filter { it.id in selection.highlightIds }.forEach { hl ->
            hl.rect?.let(::addRect)
            hl.points.forEach(::addPt)
        }
        payload.shapes.filter { it.id in selection.shapeIds }.forEach { sh ->
            addRect(sh.rect)
            sh.start?.let(::addPt)
            sh.end?.let(::addPt)
            sh.points.forEach(::addPt)
        }
        payload.textNotes.filter { it.id in selection.noteIds }.forEach { addPt(it.position) }
        payload.canvasObjects.filter { it.id in selection.canvasObjectIds }.forEach { obj ->
            addRect(obj.rect)
            obj.points.forEach(::addPt)
        }
        masks.filter { it.id in selection.maskIds }.forEach { addRect(it.rect) }

        if (xs.isEmpty() || factor <= 0f) return payload to masks
        val minX = xs.minOf { it }
        val maxX = xs.maxOf { it }
        val minY = ys.minOf { it }
        val maxY = ys.maxOf { it }
        val w = maxX - minX
        val h = maxY - minY
        val largest = max(w, h)
        if (largest <= 0f) return payload to masks

        val maxFactor = max(1f, min(if (w > 0f) 1f / w else Float.MAX_VALUE, if (h > 0f) 1f / h else Float.MAX_VALUE))
        val minFactor = min(1f, MIN_SELECTION_SIZE / largest)
        val f = factor.coerceIn(minFactor, maxFactor)
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f

        fun edgeShift(centre: Float, size: Float): Float {
            val low = centre - size / 2f
            val high = centre + size / 2f
            return when {
                low < 0f -> -low
                high > 1f -> 1f - high
                else -> 0f
            }
        }
        val shiftX = edgeShift(cx, w * f)
        val shiftY = edgeShift(cy, h * f)
        fun mapX(x: Float) = (cx + (x - cx) * f + shiftX).coerceIn(0f, 1f)
        fun mapY(y: Float) = (cy + (y - cy) * f + shiftY).coerceIn(0f, 1f)
        fun mapPt(p: NormalizedPoint) = NormalizedPoint(mapX(p.x), mapY(p.y))
        fun mapRect(r: NormalizedRect) = NormalizedRect(mapX(r.x), mapY(r.y), r.width * f, r.height * f)

        val nextPayload = payload.copy(
            inkStrokes = payload.inkStrokes.map { st ->
                if (st.id in selection.inkIds) st.copy(points = st.points.map(::mapPt)) else st
            },
            highlights = payload.highlights.map { hl ->
                if (hl.id in selection.highlightIds) {
                    hl.copy(rect = hl.rect?.let(::mapRect), points = hl.points.map(::mapPt))
                } else hl
            },
            shapes = payload.shapes.map { sh ->
                if (sh.id in selection.shapeIds) {
                    sh.copy(
                        rect = mapRect(sh.rect),
                        start = sh.start?.let(::mapPt),
                        end = sh.end?.let(::mapPt),
                        points = sh.points.map(::mapPt)
                    )
                } else sh
            },
            textNotes = payload.textNotes.map { n ->
                if (n.id in selection.noteIds) n.copy(position = mapPt(n.position)) else n
            },
            canvasObjects = payload.canvasObjects.map { obj ->
                if (obj.id in selection.canvasObjectIds) {
                    obj.copy(rect = mapRect(obj.rect), points = obj.points.map(::mapPt))
                } else obj
            }
        )
        val nextMasks = masks.map { m ->
            if (m.id in selection.maskIds) m.copy(rect = mapRect(m.rect)) else m
        }
        return nextPayload to nextMasks
    }

    /** Chunk 4F-3: make selected strokes thicker (factor > 1) or thinner (factor < 1). */
    fun scaleSelectionStrokeWidth(
        payload: PageAnnotationsPayload,
        selection: PdfLassoSelectionSet,
        factor: Float
    ): PageAnnotationsPayload {
        // The limits never push a width the opposite way from what was asked.
        fun next(width: Float, lowest: Float, highest: Float): Float =
            if (factor >= 1f) min(width * factor, max(width, highest))
            else max(width * factor, min(width, lowest))
        return payload.copy(
            inkStrokes = payload.inkStrokes.map {
                if (it.id in selection.inkIds) it.copy(strokeWidthNorm = next(it.strokeWidthNorm, 0.001f, 0.05f)) else it
            },
            highlights = payload.highlights.map {
                if (it.id in selection.highlightIds) it.copy(strokeWidthNorm = next(it.strokeWidthNorm, 0.005f, 0.08f)) else it
            },
            shapes = payload.shapes.map {
                if (it.id in selection.shapeIds) it.copy(strokeWidthNorm = next(it.strokeWidthNorm, 0.001f, 0.05f)) else it
            },
            canvasObjects = payload.canvasObjects.map {
                if (it.id in selection.canvasObjectIds) it.copy(strokeWidthNorm = next(it.strokeWidthNorm, 0.001f, 0.05f)) else it
            }
        )
    }

    private const val MIN_SELECTION_SIZE = 0.02f

    fun recolorSelection(
        payload: PageAnnotationsPayload,
        selection: PdfLassoSelectionSet,
        hex: String
    ): PageAnnotationsPayload = payload.copy(
        inkStrokes = payload.inkStrokes.map { if (it.id in selection.inkIds) it.copy(colorHex = hex) else it },
        highlights = payload.highlights.map { if (it.id in selection.highlightIds) it.copy(colorHex = hex) else it },
        shapes = payload.shapes.map { if (it.id in selection.shapeIds) it.copy(colorHex = hex) else it },
        canvasObjects = payload.canvasObjects.map { if (it.id in selection.canvasObjectIds) it.copy(colorHex = hex) else it }
    )

    fun deleteSelection(
        payload: PageAnnotationsPayload,
        masks: List<MaskTapeBox>,
        selection: PdfLassoSelectionSet
    ): Pair<PageAnnotationsPayload, List<MaskTapeBox>> = payload.copy(
        inkStrokes = payload.inkStrokes.filterNot { it.id in selection.inkIds },
        highlights = payload.highlights.filterNot { it.id in selection.highlightIds },
        shapes = payload.shapes.filterNot { it.id in selection.shapeIds },
        textNotes = payload.textNotes.filterNot { it.id in selection.noteIds },
        canvasObjects = payload.canvasObjects.filterNot { it.id in selection.canvasObjectIds }
    ) to masks.filterNot { it.id in selection.maskIds }
}

private fun unrotateDeltaToCanonical(
    dxDisp: Float,
    dyDisp: Float,
    normRot: Int
): NormalizedPoint {
    val p0 = StudyDocumentGeometry.unrotateNormPoint(NormalizedPoint(0.5f, 0.5f), normRot)
    val p1 = StudyDocumentGeometry.unrotateNormPoint(NormalizedPoint(0.5f + dxDisp, 0.5f + dyDisp), normRot)
    return NormalizedPoint(p1.x - p0.x, p1.y - p0.y)
}

private fun unrotateDispRectToCanonical(
    dispRect: NormalizedRect,
    normRot: Int
): NormalizedRect {
    val a = StudyDocumentGeometry.unrotateNormPoint(NormalizedPoint(dispRect.x, dispRect.y), normRot)
    val b = StudyDocumentGeometry.unrotateNormPoint(
        NormalizedPoint(dispRect.x + dispRect.width, dispRect.y + dispRect.height),
        normRot
    )
    val x1 = min(a.x, b.x).coerceIn(0f, 0.96f)
    val y1 = min(a.y, b.y).coerceIn(0f, 0.96f)
    val x2 = max(a.x, b.x).coerceIn(0.04f, 1f)
    val y2 = max(a.y, b.y).coerceIn(0.04f, 1f)
    return NormalizedRect(
        x = x1,
        y = y1,
        width = (x2 - x1).coerceIn(0.04f, 0.96f),
        height = (y2 - y1).coerceIn(0.04f, 0.96f)
    )
}

private fun rotateDrag(drag: androidx.compose.ui.geometry.Offset, degrees: Float): androidx.compose.ui.geometry.Offset {
    val r = Math.toRadians(degrees.toDouble())
    val c = kotlin.math.cos(r).toFloat()
    val n = kotlin.math.sin(r).toFloat()
    return androidx.compose.ui.geometry.Offset(drag.x * c - drag.y * n, drag.x * n + drag.y * c)
}

@Composable
private fun CanvasImageObjectOverlayItem(
    obj: CanvasObjectAnnotation,
    effectiveTool: StudioTool,
    annotationsEditable: Boolean,
    normRot: Int,
    stageW: Float,
    stageH: Float,
    density: Density,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onUpdate: (CanvasObjectAnnotation) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val assetRef = obj.assetRef.orEmpty()
    val loadedBitmap by produceState<Bitmap?>(initialValue = null, assetRef) {
        value = if (assetRef.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = AppPrivateDocumentStore.resolvePrivateAssetFile(context, assetRef)
                    if (file.exists() && file.isFile) {
                        BitmapFactory.decodeFile(file.absolutePath)
                    } else {
                        null
                    }
                }.getOrNull()
            }
        }
    }
    val imageBitmap = remember(loadedBitmap) { loadedBitmap?.asImageBitmap() }
    var draftRect by remember(obj.id, obj.rect) { mutableStateOf(obj.rect) }
    val latestObj by rememberUpdatedState(obj)
    val latestTool by rememberUpdatedState(effectiveTool)
    val latestEditable by rememberUpdatedState(annotationsEditable)
    val latestStageW by rememberUpdatedState(stageW)
    val latestStageH by rememberUpdatedState(stageH)
    val latestRot by rememberUpdatedState(normRot)

    val dispRect = StudyDocumentGeometry.rotateNormRect(draftRect, normRot)
    val xPx = (dispRect.x.coerceIn(0f, 0.96f) * stageW).roundToInt()
    val yPx = (dispRect.y.coerceIn(0f, 0.96f) * stageH).roundToInt()
    val boxWDp = with(density) { (dispRect.width.coerceIn(0.04f, 0.96f) * stageW).toDp() }.coerceAtLeast(32.dp)
    val boxHDp = with(density) { (dispRect.height.coerceIn(0.04f, 0.96f) * stageH).toDp() }.coerceAtLeast(32.dp)

    val imageCd = stringResource(R.string.cd_pdf_inserted_image)
    val resizeCd = stringResource(R.string.cd_pdf_image_resize_handle)

    val isLaserPointer = effectiveTool == StudioTool.GLOW_PEN
    Box(
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .width(boxWDp)
            .height(boxHDp)
            .graphicsLayer { rotationZ = obj.rotationDeg }
            .border(
                width = if (isSelected && !isLaserPointer) 2.dp else 1.dp,
                color = if (isSelected && !isLaserPointer) Color(0xFF38BDF8) else Color(0x6694A3B8),
                shape = RoundedCornerShape(4.dp)
            )
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (!isLaserPointer) {
                    Modifier
                        .clickable {
                            if (!latestEditable) return@clickable
                            if (latestTool == StudioTool.ERASER) {
                                onDelete()
                            } else {
                                onSelect()
                            }
                        }
                        .pointerInput(obj.id) {
                            detectDragGestures(
                                onDragStart = {
                                    if (latestEditable && latestTool != StudioTool.ERASER) {
                                        onSelect()
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (!latestEditable || latestTool == StudioTool.ERASER) return@detectDragGestures
                                    change.consume()
                                    val move = rotateDrag(dragAmount, latestObj.rotationDeg)
                                    val dxDisp = move.x / latestStageW.coerceAtLeast(1f)
                                    val dyDisp = move.y / latestStageH.coerceAtLeast(1f)
                                    val dc = unrotateDeltaToCanonical(dxDisp, dyDisp, latestRot)
                                    draftRect = draftRect.copy(
                                        x = (draftRect.x + dc.x).coerceIn(0f, (1f - draftRect.width).coerceAtLeast(0f)),
                                        y = (draftRect.y + dc.y).coerceIn(0f, (1f - draftRect.height).coerceAtLeast(0f))
                                    )
                                },
                                onDragEnd = {
                                    if (latestEditable && latestTool != StudioTool.ERASER && draftRect != latestObj.rect) {
                                        onUpdate(latestObj.copy(rect = draftRect))
                                    }
                                },
                                onDragCancel = {
                                    draftRect = latestObj.rect
                                }
                            )
                        }
                } else {
                    Modifier
                }
            )
            .testTag("pdf_image_obj_${obj.id}")
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = imageCd,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x2294A3B8)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Image",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B)
                )
            }
        }

        if (isSelected && annotationsEditable && effectiveTool != StudioTool.ERASER && !isLaserPointer) {
            listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart).forEach { corner ->
                val left = corner != Alignment.TopEnd
                val top = corner != Alignment.BottomStart
                Box(
                    contentAlignment = corner,
                    modifier = Modifier
                        .align(corner)
                        .size(32.dp)
                        .pointerInput(obj.id, corner) {
                            var active = dispRect
                            detectDragGestures(
                                onDragStart = { active = StudyDocumentGeometry.rotateNormRect(draftRect, latestRot) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    val dx = amount.x / latestStageW.coerceAtLeast(1f)
                                    val dy = amount.y / latestStageH.coerceAtLeast(1f)
                                    val right = active.x + active.width
                                    val bottom = active.y + active.height
                                    val x = if (left) (active.x + dx).coerceIn(0f, (right - 0.04f).coerceAtLeast(0f)) else active.x
                                    val y = if (top) (active.y + dy).coerceIn(0f, (bottom - 0.04f).coerceAtLeast(0f)) else active.y
                                    val w = if (left) right - x else (active.width + dx).coerceIn(0.04f, (1f - x).coerceAtLeast(0.04f))
                                    val h = if (top) bottom - y else (active.height + dy).coerceIn(0.04f, (1f - y).coerceAtLeast(0.04f))
                                    active = active.copy(x = x, y = y, width = w, height = h)
                                    draftRect = unrotateDispRectToCanonical(active, latestRot)
                                },
                                onDragEnd = { onUpdate(latestObj.copy(rect = draftRect)) },
                                onDragCancel = { draftRect = latestObj.rect }
                            )
                        }
                ) {
                    Box(Modifier.size(14.dp).background(Color(0xFFFBBF24)).border(1.dp, Color.White))
                }
            }
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .semantics { contentDescription = resizeCd }
                    .pointerInput(obj.id, "resize") {
                        var activeDispRect = dispRect
                        detectDragGestures(
                            onDragStart = {
                                activeDispRect = StudyDocumentGeometry.rotateNormRect(draftRect, latestRot)
                            },
                            onDrag = { change, dragAmount ->
                                if (!latestEditable || latestTool == StudioTool.ERASER) return@detectDragGestures
                                change.consume()
                                val dxDisp = dragAmount.x / latestStageW.coerceAtLeast(1f)
                                val dyDisp = dragAmount.y / latestStageH.coerceAtLeast(1f)
                                val maxW = (1f - activeDispRect.x).coerceIn(0.04f, 0.96f)
                                val maxH = (1f - activeDispRect.y).coerceIn(0.04f, 0.96f)
                                activeDispRect = activeDispRect.copy(
                                    width = (activeDispRect.width + dxDisp).coerceIn(0.04f, maxW),
                                    height = (activeDispRect.height + dyDisp).coerceIn(0.04f, maxH)
                                )
                                draftRect = unrotateDispRectToCanonical(activeDispRect, latestRot)
                            },
                            onDragEnd = {
                                if (latestEditable && latestTool != StudioTool.ERASER && draftRect != latestObj.rect) {
                                    onUpdate(latestObj.copy(rect = draftRect))
                                }
                            },
                            onDragCancel = {
                                draftRect = latestObj.rect
                            }
                        )
                    }
                    .testTag("pdf_image_resize_${obj.id}")
            ) {
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF38BDF8))
                        .border(2.dp, Color.White, CircleShape)
                )
            }
        }
    }
}

@Composable
internal fun CanvasTextBoxOverlayItem(
    obj: CanvasObjectAnnotation,
    effectiveTool: StudioTool,
    annotationsEditable: Boolean,
    normRot: Int,
    stageW: Float,
    stageH: Float,
    density: Density,
    isSelected: Boolean,
    isEditingInline: Boolean,
    onSelect: () -> Unit,
    onStartInlineEdit: () -> Unit,
    onFinishInlineEdit: (String) -> Unit,
    onUpdate: (CanvasObjectAnnotation) -> Unit,
    onDelete: () -> Unit
) {
    val strokeColor = parsePdfStudioHexColor(obj.colorHex, Color(0xFF0F172A))
    val fillColor = obj.fillColorHex?.let { parsePdfStudioHexColor(it, Color.White) } ?: Color(0xEEFFFFFF)
    var draftRect by remember(obj.id, obj.rect) { mutableStateOf(obj.rect) }
    var draftText by remember(obj.id, obj.text) { mutableStateOf(obj.text) }
    val focusRequester = remember { FocusRequester() }

    val latestObj by rememberUpdatedState(obj)
    val latestDraftText by rememberUpdatedState(draftText)
    val latestTool by rememberUpdatedState(effectiveTool)
    val latestEditable by rememberUpdatedState(annotationsEditable)
    val latestStageW by rememberUpdatedState(stageW)
    val latestStageH by rememberUpdatedState(stageH)
    val latestRot by rememberUpdatedState(normRot)
    val latestEditingInline by rememberUpdatedState(isEditingInline)

    LaunchedEffect(isEditingInline) {
        if (isEditingInline) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val dispRect = StudyDocumentGeometry.rotateNormRect(draftRect, normRot)
    val xPx = (dispRect.x.coerceIn(0f, 0.94f) * stageW).roundToInt()
    val yPx = (dispRect.y.coerceIn(0f, 0.94f) * stageH).roundToInt()
    val boxWDp = with(density) { (dispRect.width.coerceIn(0.08f, 0.96f) * stageW).toDp() }.coerceAtLeast(96.dp)
    val boxHDp = with(density) { (dispRect.height.coerceIn(0.045f, 0.90f) * stageH).toDp() }.coerceAtLeast(48.dp)

    val isLaserPointer = effectiveTool == StudioTool.GLOW_PEN
    Box(
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .width(boxWDp)
            .heightIn(min = boxHDp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = fillColor,
            border = BorderStroke(
                width = if ((isSelected || isEditingInline) && !isLaserPointer) 1.8.dp else 1.2.dp,
                color = if ((isSelected || isEditingInline) && !isLaserPointer) Color(0xFFF5B731) else strokeColor
            ),
            shadowElevation = if (isSelected && !isLaserPointer) 4.dp else 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = boxHDp)
                .then(
                    if (!isLaserPointer) {
                        Modifier
                            .clickable {
                                if (!latestEditable) return@clickable
                                if (latestTool == StudioTool.ERASER) {
                                    onDelete()
                                } else if (!isSelected) {
                                    onSelect()
                                } else if (!latestEditingInline) {
                                    onStartInlineEdit()
                                }
                            }
                            .pointerInput(obj.id, isEditingInline) {
                                if (isEditingInline) return@pointerInput
                                detectDragGestures(
                                    onDragStart = {
                                        if (latestEditable && latestTool != StudioTool.ERASER) {
                                            onSelect()
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        if (!latestEditable || latestTool == StudioTool.ERASER) return@detectDragGestures
                                        change.consume()
                                        val dxDisp = dragAmount.x / latestStageW.coerceAtLeast(1f)
                                        val dyDisp = dragAmount.y / latestStageH.coerceAtLeast(1f)
                                        val dc = unrotateDeltaToCanonical(dxDisp, dyDisp, latestRot)
                                        draftRect = draftRect.copy(
                                            x = (draftRect.x + dc.x).coerceIn(0f, (1f - draftRect.width).coerceAtLeast(0f)),
                                            y = (draftRect.y + dc.y).coerceIn(0f, (1f - draftRect.height).coerceAtLeast(0f))
                                        )
                                    },
                                    onDragEnd = {
                                        if (latestEditable && latestTool != StudioTool.ERASER && draftRect != latestObj.rect) {
                                            onUpdate(latestObj.copy(rect = draftRect))
                                        }
                                    },
                                    onDragCancel = {
                                        draftRect = latestObj.rect
                                    }
                                )
                            }
                    } else {
                        Modifier
                    }
                )
                .testTag("pdf_textbox_obj_${obj.id}")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                if (isEditingInline && annotationsEditable && !isLaserPointer) {
                    BasicTextField(
                        value = draftText,
                        onValueChange = { next ->
                            draftText = next
                            onUpdate(latestObj.copy(rect = draftRect, text = next))
                        },
                        textStyle = TextStyle(
                            color = strokeColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 17.sp
                        ),
                        cursorBrush = SolidColor(Color(0xFFF5B731)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("pdf_textbox_inline_input_${obj.id}"),
                        decorationBox = { inner ->
                            if (draftText.isEmpty()) {
                                Text(
                                    text = "Type text…",
                                    fontSize = 12.5.sp,
                                    color = strokeColor.copy(alpha = 0.45f)
                                )
                            }
                            inner()
                        }
                    )
                } else {
                    Text(
                        text = obj.text.ifBlank { "Tap to edit text" },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 17.sp,
                        color = if (obj.text.isBlank()) strokeColor.copy(alpha = 0.50f) else strokeColor
                    )
                }
            }
        }

        if ((isSelected || isEditingInline) && annotationsEditable && effectiveTool != StudioTool.ERASER && !isLaserPointer) {
            // Top mini action pill: Move drag handle + Edit/Done + Delete
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF1F2024),
                border = BorderStroke(1.dp, Color(0xFFF5B731)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = (-42).dp)
                    .testTag("pdf_textbox_controls_${obj.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .semantics { contentDescription = "Move text box" }
                            .pointerInput(obj.id, "tb_move_handle") {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        if (!latestEditable) return@detectDragGestures
                                        change.consume()
                                        val dxDisp = dragAmount.x / latestStageW.coerceAtLeast(1f)
                                        val dyDisp = dragAmount.y / latestStageH.coerceAtLeast(1f)
                                        val dc = unrotateDeltaToCanonical(dxDisp, dyDisp, latestRot)
                                        draftRect = draftRect.copy(
                                            x = (draftRect.x + dc.x).coerceIn(0f, (1f - draftRect.width).coerceAtLeast(0f)),
                                            y = (draftRect.y + dc.y).coerceIn(0f, (1f - draftRect.height).coerceAtLeast(0f))
                                        )
                                    },
                                    onDragEnd = {
                                        if (latestEditable && draftRect != latestObj.rect) {
                                            onUpdate(latestObj.copy(rect = draftRect, text = latestDraftText))
                                        }
                                    }
                                )
                            }
                            .testTag("pdf_textbox_move_${obj.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = "Drag to move text box",
                            tint = Color(0xFFF5B731),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (isEditingInline) {
                                onFinishInlineEdit(draftText)
                            } else {
                                onStartInlineEdit()
                            }
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("pdf_textbox_edit_done_btn_${obj.id}")
                    ) {
                        Icon(
                            imageVector = if (isEditingInline) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = if (isEditingInline) "Finish editing text box" else "Edit text box",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("pdf_textbox_inline_delete_btn_${obj.id}")
                    ) {
                        LiddedTrashIcon(
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Bottom-right corner resize handle
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 16.dp, y = 16.dp)
                    .size(48.dp)
                    .semantics { contentDescription = "Resize text box" }
                    .pointerInput(obj.id, "tb_resize") {
                        var activeDispRect = dispRect
                        detectDragGestures(
                            onDragStart = {
                                activeDispRect = StudyDocumentGeometry.rotateNormRect(draftRect, latestRot)
                            },
                            onDrag = { change, dragAmount ->
                                if (!latestEditable || latestTool == StudioTool.ERASER) return@detectDragGestures
                                change.consume()
                                val dxDisp = dragAmount.x / latestStageW.coerceAtLeast(1f)
                                val dyDisp = dragAmount.y / latestStageH.coerceAtLeast(1f)
                                val maxW = (1f - activeDispRect.x).coerceIn(0.08f, 0.96f)
                                val maxH = (1f - activeDispRect.y).coerceIn(0.045f, 0.90f)
                                activeDispRect = activeDispRect.copy(
                                    width = (activeDispRect.width + dxDisp).coerceIn(0.08f, maxW),
                                    height = (activeDispRect.height + dyDisp).coerceIn(0.045f, maxH)
                                )
                                draftRect = unrotateDispRectToCanonical(activeDispRect, latestRot)
                            },
                            onDragEnd = {
                                if (latestEditable && latestTool != StudioTool.ERASER && draftRect != latestObj.rect) {
                                    onUpdate(latestObj.copy(rect = draftRect, text = latestDraftText))
                                }
                            },
                            onDragCancel = {
                                draftRect = latestObj.rect
                            }
                        )
                    }
                    .testTag("pdf_textbox_resize_${obj.id}")
            ) {
                Box(
                    modifier = Modifier
                        .padding(14.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF5B731))
                        .border(2.dp, Color.White, CircleShape)
                )
            }
        }
    }
}

@Composable
internal fun PdfCanvasStickersAndTextBoxesOverlay(
    canvasObjects: List<CanvasObjectAnnotation>,
    effectiveTool: StudioTool,
    annotationsEditable: Boolean,
    normRot: Int,
    stageW: Float,
    stageH: Float,
    density: Density,
    selectedObjectId: String? = null,
    editingTextBoxId: String? = null,
    onSelectObject: (String?) -> Unit = {},
    onStartInlineEditTextBox: (String?) -> Unit = {},
    onFinishInlineEditTextBox: (CanvasObjectAnnotation, String) -> Unit = { _, _ -> },
    onUpdateObject: (CanvasObjectAnnotation) -> Unit = {},
    onDeleteObject: (String) -> Unit,
    onEditTextBox: (CanvasObjectAnnotation) -> Unit
) {
    canvasObjects.forEach { obj ->
        // [DEPRECATED 2026-12-12] Reason: Use rotateNormRect instead of rotating only top-left point so stickers, text boxes, and images align at all 90/180/270 rotations. Restore if: reverting full-rect object rotation.
        // val dr = StudyDocumentGeometry.rotateNormPoint(NormalizedPoint(obj.rect.x, obj.rect.y), normRot)
        val drRect = StudyDocumentGeometry.rotateNormRect(obj.rect, normRot)
        val xPx = (drRect.x.coerceIn(0f, 0.90f) * stageW).roundToInt()
        val yPx = (drRect.y.coerceIn(0f, 0.90f) * stageH).roundToInt()

        when (obj.kind) {
            CanvasObjectKind.STICKER -> {
                val item = PDF_STICKER_CATALOG.firstOrNull {
                    it.id.equals(obj.assetRef, ignoreCase = true)
                } ?: PDF_STICKER_CATALOG.first()
                val bg = parsePdfStudioHexColor(item.bgHex, Color(0xFFFACC15))
                val stickerModifier = Modifier
                    .offset { IntOffset(xPx, yPx) }
                    .minimumInteractiveComponentSize()
                    .testTag("pdf_sticker_obj_${obj.id}")
                val stickerContent: @Composable () -> Unit = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(item.glyph, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                        Text(item.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    }
                }
                if (effectiveTool == StudioTool.GLOW_PEN) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.2.dp, Color(0xFF0F172A)),
                        shadowElevation = 3.dp,
                        modifier = stickerModifier,
                        content = stickerContent
                    )
                } else {
                    Surface(
                        onClick = {
                            if (annotationsEditable && effectiveTool == StudioTool.ERASER) {
                                onDeleteObject(obj.id)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.2.dp, Color(0xFF0F172A)),
                        shadowElevation = 3.dp,
                        modifier = stickerModifier,
                        content = stickerContent
                    )
                }
            }

            CanvasObjectKind.TEXT_BOX -> {
                // [DEPRECATED 2026-12-13] Reason: Replaced static tap-to-open-sheet TEXT_BOX with movable, resizable, and inline-editable CanvasTextBoxOverlayItem matching Flexcil behavior. Restore if: reverting to bottom-sheet-only text box editing.
                CanvasTextBoxOverlayItem(
                    obj = obj,
                    effectiveTool = effectiveTool,
                    annotationsEditable = annotationsEditable,
                    normRot = normRot,
                    stageW = stageW,
                    stageH = stageH,
                    density = density,
                    isSelected = selectedObjectId == obj.id,
                    isEditingInline = editingTextBoxId == obj.id,
                    onSelect = {
                        onSelectObject(obj.id)
                        onStartInlineEditTextBox(null)
                    },
                    onStartInlineEdit = {
                        onSelectObject(obj.id)
                        onStartInlineEditTextBox(obj.id)
                    },
                    onFinishInlineEdit = { finalText ->
                        onFinishInlineEditTextBox(obj, finalText)
                    },
                    onUpdate = onUpdateObject,
                    onDelete = { onDeleteObject(obj.id) }
                )
            }

            CanvasObjectKind.IMAGE_OBJECT -> {
                CanvasImageObjectOverlayItem(
                    obj = obj,
                    effectiveTool = effectiveTool,
                    annotationsEditable = annotationsEditable,
                    normRot = normRot,
                    stageW = stageW,
                    stageH = stageH,
                    density = density,
                    isSelected = selectedObjectId == obj.id,
                    onSelect = { onSelectObject(if (selectedObjectId == obj.id) null else obj.id) },
                    onUpdate = onUpdateObject,
                    onDelete = { onDeleteObject(obj.id) }
                )
            }

            else -> Unit
        }
    }
}

/**
 * Compact folded-corner yellow sticky note icon rendered on the PDF page with zero text labels.
 */
@Composable
internal fun PdfYellowRetroStickyNoteMarkerIcon(
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(18.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val fold = w * 0.24f
            val body = Path().apply {
                moveTo(w * 0.10f, h * 0.10f)
                lineTo(w * 0.90f, h * 0.10f)
                lineTo(w * 0.90f, h - fold)
                lineTo(w - fold, h * 0.90f)
                lineTo(w * 0.10f, h * 0.90f)
                close()
            }
            drawPath(body, color = Color(0xFFFEF08A))
            // Dark yellow top strip
            drawRect(
                color = Color(0xFFD49B00),
                topLeft = Offset(w * 0.10f, h * 0.10f),
                size = Size(w * 0.80f, h * 0.20f)
            )
            // Folded corner flap
            val flap = Path().apply {
                moveTo(w - fold, h * 0.90f)
                lineTo(w - fold, h - fold)
                lineTo(w * 0.90f, h - fold)
                close()
            }
            drawPath(flap, color = Color(0xFFEAB308))
            drawPath(
                body,
                color = Color(0xFFB45309),
                style = Stroke(width = 1.4f, join = StrokeJoin.Round)
            )
            val lineColor = Color(0xFF78350F).copy(alpha = 0.72f)
            drawLine(lineColor, Offset(w * 0.22f, h * 0.48f), Offset(w * 0.76f, h * 0.48f), strokeWidth = 1.3f, cap = StrokeCap.Round)
            drawLine(lineColor, Offset(w * 0.22f, h * 0.66f), Offset(w * 0.60f, h * 0.66f), strokeWidth = 1.3f, cap = StrokeCap.Round)
        }
        if (badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF78350F))
                    .border(0.8.dp, Color(0xFFFEF08A), CircleShape)
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFEF08A)
                )
            }
        }
    }
}

@Composable
internal fun PdfCollapsibleYellowStickyNote(
    text: String,
    @Suppress("UNUSED_PARAMETER") isMinimized: Boolean = true,
    xPx: Int,
    yPx: Int,
    noteId: String,
    interactive: Boolean = true,
    onOpenEditor: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleMinimized: () -> Unit = {}
) {
    val a11yDescription = if (text.isBlank()) {
        "Open sticky note"
    } else {
        "Open sticky note: ${text.take(40)}"
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { IntOffset(xPx - 16, yPx - 16) }
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (interactive) Modifier.clickable(onClick = onOpenEditor) else Modifier)
            .semantics { contentDescription = a11yDescription }
            .testTag("pdf_text_note_$noteId")
    ) {
        PdfYellowRetroStickyNoteMarkerIcon(modifier = Modifier.size(18.dp))
    }
}

/**
 * Flexcil-style bottom ~50% edge-to-edge sticky note panel (Screenshot_20261214_005250).
 * - Full width edge-to-edge, 0dp corners, anchored at the bottom half of the screen.
 * - Warm yellow header (#FCE38A) with Left Close (X) to close & keep content, Right Red Trash to delete.
 * - Soft cream-yellow body (#FEF9C3) with full-height scrollable editable area and IME padding.
 */
@Composable
internal fun PdfFloatingStickyNoteBox(
    isEditing: Boolean,
    initialText: String,
    pageNumberOneBased: Int,
    existingNotes: List<TextNoteAnnotation> = emptyList(),
    selectedNoteId: String? = null,
    onSelectExistingNote: ((TextNoteAnnotation) -> Unit)? = null,
    onCreateNewMode: (() -> Unit)? = null,
    onCloseAndKeep: (String) -> Unit,
    onDelete: () -> Unit
) {
    var draft by remember(selectedNoteId, isEditing, initialText) { mutableStateOf(initialText) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(selectedNoteId, isEditing) {
        runCatching { focusRequester.requestFocus() }
    }

    // [DEPRECATED 2026-12-13] Reason: Replaced small floating top dialog box with Flexcil edge-to-edge bottom ~50% panel per Screenshot_20261214_005250. Restore if: compact upper pop-up box is requested again.
    // val headerDarkYellow = Color(0xFFD49B00)
    val headerYellow = Color(0xFFFCE38A)
    val bodyLightYellow = Color(0xFFFEF9C3)
    val inkColor = Color(0xFF1F2937)
    val trashRed = Color(0xFFDC2626)

    Dialog(
        onDismissRequest = { onCloseAndKeep(draft.trim()) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            // [DEPRECATED 2026-12-17] Reason: DialogProperties + fillMaxSize already size the dialog; the manual override is suspected of hiding the header in tests. Restore if: the panel no longer spans the screen on a device.
            // window.setLayout(MATCH_PARENT, MATCH_PARENT)
            // window.setGravity(Gravity.BOTTOM)
            @Suppress("DEPRECATION")
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            window.setBackgroundDrawableResource(android.R.color.transparent)
            window.setDimAmount(0.18f)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { onCloseAndKeep(draft.trim()) }
        ) {
            Surface(
                shape = RectangleShape,
                color = bodyLightYellow,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.50f)
                    .imePadding()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {}
                    .testTag("pdf_sticky_note_floating_box")
            ) {
                val density = LocalDensity.current
                val imeVisible = WindowInsets.ime.getBottom(density) > 0
                val liveNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val stableBottom = rememberStableSafeDrawingBottomDp()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = if (imeVisible) 0.dp else maxOf(liveNavBottom, stableBottom))
                ) {
                    // Warm yellow header strip: Left = X (close & keep), Right = Red Trash (delete)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(headerYellow)
                            .padding(horizontal = 4.dp)
                            .testTag("pdf_sticky_note_header"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onCloseAndKeep(draft.trim()) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_sticky_note_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close sticky note and keep content",
                                tint = inkColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (existingNotes.isNotEmpty() && onSelectExistingNote != null && onCreateNewMode != null) {
                            val activeIdx = existingNotes.indexOfFirst { it.id == selectedNoteId }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (existingNotes.size > 1) {
                                    IconButton(
                                        onClick = {
                                            val prev = if (activeIdx <= 0) existingNotes.lastIndex else activeIdx - 1
                                            onSelectExistingNote(existingNotes[prev])
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous note", tint = inkColor, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = if (activeIdx >= 0) "${activeIdx + 1}/${existingNotes.size}" else "+/${existingNotes.size}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = inkColor
                                    )
                                    IconButton(
                                        onClick = {
                                            val next = if (activeIdx < 0 || activeIdx >= existingNotes.lastIndex) 0 else activeIdx + 1
                                            onSelectExistingNote(existingNotes[next])
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(Icons.Default.ChevronRight, contentDescription = "Next note", tint = inkColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = onCreateNewMode,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("pdf_sticky_note_new_chip")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "New note on page $pageNumberOneBased", tint = inkColor, modifier = Modifier.size(18.dp))
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_text_note_delete_btn")
                        ) {
                            LiddedTrashIcon(
                                tint = trashRed,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Edge-to-edge soft yellow body with editable text area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(bodyLightYellow)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("pdf_sticky_note_body")
                    ) {
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            textStyle = TextStyle(
                                color = inkColor,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            ),
                            cursorBrush = SolidColor(Color(0xFFB45309)),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .focusRequester(focusRequester)
                                .testTag("pdf_text_note_input"),
                            decorationBox = { innerTextField ->
                                if (draft.isEmpty()) {
                                    Text(
                                        text = "Write a note…",
                                        fontSize = 15.sp,
                                        color = inkColor.copy(alpha = 0.40f)
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfLassoFloatingActionPill(
    selection: PdfLassoSelectionSet,
    displayBounds: NormalizedRect,
    stageW: Float,
    stageH: Float,
    onDuplicate: () -> Unit,
    onRecolor: (String) -> Unit,
    onScale: (Float) -> Unit,
    onStrokeWidth: (Float) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onCopy: () -> Unit = {},
    onCut: () -> Unit = {},
    onSticker: () -> Unit = {},
    onBack: () -> Unit = {},
    onFront: () -> Unit = {}
) {
    var showRecolor by remember { mutableStateOf(false) }
    var showResize by remember { mutableStateOf(false) }
    // Five 48dp buttons plus the count label; measured in dp so dense screens keep the pill on screen.
    val pillWidthPx = with(LocalDensity.current) { 312.dp.toPx() }
    val xPx = (displayBounds.x * stageW).roundToInt().coerceIn(8, (stageW - pillWidthPx).roundToInt().coerceAtLeast(8))
    val preferAboveY = (displayBounds.y * stageH - with(LocalDensity.current) { 120.dp.toPx() }).roundToInt()
    val yPx = if (preferAboveY >= 8) preferAboveY else ((displayBounds.y + displayBounds.height) * stageH + 8f).roundToInt()

    Column(
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .testTag("pdf_lasso_action_pill"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1E1F23),
            border = BorderStroke(1.dp, Color(0xFFFFC244)),
            shadowElevation = 8.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("${selection.totalCount} sel", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFC244))
                IconButton(onClick = onDuplicate, modifier = Modifier.size(48.dp).testTag("pdf_lasso_duplicate_btn")) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate selection", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = {
                        showResize = !showResize
                        showRecolor = false
                    },
                    modifier = Modifier.size(48.dp).testTag("pdf_lasso_resize_btn")
                ) {
                    Icon(Icons.Default.OpenInFull, contentDescription = "Resize selection", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = {
                    showRecolor = !showRecolor
                    showResize = false
                }, modifier = Modifier.size(48.dp).testTag("pdf_lasso_recolor_btn")) {
                    Icon(Icons.Default.Palette, contentDescription = "Recolor selection", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp).testTag("pdf_lasso_delete_btn")) {
                    LiddedTrashIcon(tint = Color(0xFFEF4444))
                }
                IconButton(onClick = onClear, modifier = Modifier.size(48.dp).testTag("pdf_lasso_clear_btn")) {
                    Icon(Icons.Default.Close, contentDescription = "Clear lasso selection", tint = Color(0xFFA8B1BF), modifier = Modifier.size(18.dp))
                }
            }
        }
        Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF1E1F23), shadowElevation = 8.dp) {
            Row {
                listOf("Copy" to onCopy, "Cut" to onCut, "Sticker" to onSticker, "Back" to onBack, "Front" to onFront)
                    .forEach { (label, action) ->
                        Text(
                            label,
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable(onClick = action).padding(horizontal = 11.dp, vertical = 14.dp)
                        )
                    }
            }
        }
        if (showResize) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1E1F23),
                border = BorderStroke(1.dp, Color(0xFF484B52)),
                shadowElevation = 6.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(onClick = { onScale(1f / 1.15f) }, modifier = Modifier.size(48.dp).testTag("pdf_lasso_shrink_btn")) {
                        Icon(Icons.Default.CloseFullscreen, contentDescription = "Make selection smaller", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onScale(1.15f) }, modifier = Modifier.size(48.dp).testTag("pdf_lasso_grow_btn")) {
                        Icon(Icons.Default.OpenInFull, contentDescription = "Make selection larger", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Icon(Icons.Default.LineWeight, contentDescription = null, tint = Color(0xFFA8B1BF), modifier = Modifier.size(18.dp))
                    IconButton(onClick = { onStrokeWidth(0.8f) }, modifier = Modifier.size(48.dp).testTag("pdf_lasso_thinner_btn")) {
                        Icon(Icons.Default.Remove, contentDescription = "Thinner strokes", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onStrokeWidth(1.25f) }, modifier = Modifier.size(48.dp).testTag("pdf_lasso_thicker_btn")) {
                        Icon(Icons.Default.Add, contentDescription = "Thicker strokes", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        if (showRecolor) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1E1F23),
                border = BorderStroke(1.dp, Color(0xFF484B52)),
                shadowElevation = 6.dp
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    listOf("#DC2626", "#FFC244", "#22C55E", "#2563EB", "#1E293B").forEach { hex ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    onRecolor(hex)
                                    showRecolor = false
                                }
                                .semantics { contentDescription = "Recolor selection $hex" }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(parsePdfStudioHexColor(hex, Color.Black))
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }
}

/*
 * [DEPRECATED 2026-12-12]
 * Reason: Stage 6 (Chunk 4C-2 Part K) aligned TEXT_BOX editing with Sticky Notes using a sliding ~50% IME-safe ModalBottomSheet (PdfCanvasTextBoxBottomSheet) and 48dp touch targets.
 * Restore if: reverting to centered AlertDialog text box editing.
 *
 * @Composable
 * internal fun PdfCanvasTextBoxDialog(...) { AlertDialog(...) }
 */
// [DEPRECATED 2026-12-16] Reason: Replaced Material ModalBottomSheet/OutlinedTextField with IosBottomSheetDialog, IosSheetHeader, IosTextField, and IosTintedButton. Restore if: reverting to M3 ModalBottomSheet.
@Composable
internal fun PdfCanvasTextBoxBottomSheet(
    initialText: String,
    isEditing: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = ExamTheme.colors
    var draft by remember(initialText, isEditing) { mutableStateOf(initialText) }

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = "pdf_textbox_bottom_sheet",
        immersiveSystemBars = true,
        maxHeightFraction = 0.80f
    ) {
        IosSheetHeader(
            title = if (isEditing) "Edit Text Box" else "Add Text Box",
            onClose = onDismiss,
            closeTestTag = "pdf_textbox_close_btn"
        )
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IosTextField(
                value = draft,
                onValueChange = { draft = it },
                label = "Text box content",
                placeholder = "Enter text box content…",
                singleLine = false,
                minLines = 3,
                maxLines = 7,
                modifier = Modifier.testTag("pdf_textbox_dialog_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDelete != null) {
                    IosTintedButton(
                        onClick = onDelete,
                        contentColor = colors.red,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_textbox_delete_btn")
                    ) {
                        Text("Delete", color = colors.red, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IosTintedButton(
                    onClick = onDismiss,
                    contentColor = colors.inkMuted,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_textbox_cancel_btn")
                ) {
                    Text("Cancel", color = colors.inkBold, fontWeight = FontWeight.Medium)
                }
                IosTintedButton(
                    onClick = { onSave(draft.trim()) },
                    enabled = draft.trim().isNotEmpty(),
                    contentColor = colors.teal,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_textbox_save_btn")
                ) {
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
