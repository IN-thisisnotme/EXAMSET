package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnnotationLineStyle
import com.example.model.CoverSheetOrientation
import com.example.model.CoverSheetState
import com.example.model.DocumentViewerPrefs
import com.example.model.HighlightAnnotation
import com.example.model.HighlightKind
import com.example.model.InkPenFamily
import com.example.model.InkStrokeAnnotation
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.PdfInteractionBehavior
import com.example.model.PdfLinkAction
import com.example.model.PdfLinkHitbox
import com.example.model.PenFamily
import com.example.model.PenPresetItem
import com.example.model.ReadingAppearance
import com.example.model.ReadingRulerState
import com.example.model.ShapeBoxAnnotation
import com.example.model.ShapeKind
import com.example.model.StrokeInputSource
import com.example.model.StudioTool
import com.example.model.StudyDocumentGeometry
import com.example.model.TextMarkupKind
import com.example.model.TextNoteAnnotation
import com.example.model.ZoomMode
import com.example.model.resolvePdfInteractionBehavior
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.StudyDocDiagnosticKind
import com.example.util.StudyDocRenderDiagnostic
import com.example.util.StudyDocumentRenderer
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.flow.distinctUntilChanged

private fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)

private fun rectFromNormPoints(a: NormalizedPoint, b: NormalizedPoint): NormalizedRect {
    val x1 = clamp01(min(a.x, b.x))
    val y1 = clamp01(min(a.y, b.y))
    val x2 = clamp01(max(a.x, b.x))
    val y2 = clamp01(max(a.y, b.y))
    return NormalizedRect(
        x = x1,
        y = y1,
        width = max(0.002f, x2 - x1),
        height = max(0.002f, y2 - y1)
    )
}

private fun rotateRectForDisplay(r: NormalizedRect, rotationDeg: Int): NormalizedRect {
    val normDeg = StudyDocumentGeometry.normalizeRotationDegrees(rotationDeg)
    if (normDeg == 0) return r
    val p1 = StudyDocumentGeometry.rotateNormPoint(NormalizedPoint(r.x, r.y), normDeg)
    val p2 = StudyDocumentGeometry.rotateNormPoint(
        NormalizedPoint(r.x + r.width, r.y + r.height),
        normDeg
    )
    return rectFromNormPoints(p1, p2)
}

private fun makeAnnoId(prefix: String): String =
    "${prefix}_${System.currentTimeMillis()}_${(100..999).random()}"

private fun pointNearRect(pt: NormalizedPoint, r: NormalizedRect, pad: Float = 0.025f): Boolean {
    return pt.x >= r.x - pad &&
        pt.x <= r.x + r.width + pad &&
        pt.y >= r.y - pad &&
        pt.y <= r.y + r.height + pad
}

private fun pointNearSegment(
    p: NormalizedPoint,
    a: NormalizedPoint,
    b: NormalizedPoint,
    tol: Float = 0.03f
): Boolean {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 1e-8f) return hypot(p.x - a.x, p.y - a.y) <= tol
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * dx
    val projY = a.y + t * dy
    return hypot(p.x - projX, p.y - projY) <= tol
}

private fun pointNearPolyline(
    pt: NormalizedPoint,
    points: List<NormalizedPoint>,
    tol: Float = 0.03f
): Boolean {
    if (points.isEmpty()) return false
    if (points.size == 1) return hypot(pt.x - points[0].x, pt.y - points[0].y) <= tol
    for (i in 1 until points.size) {
        if (pointNearSegment(pt, points[i - 1], points[i], tol)) return true
    }
    return false
}

private fun paperSurfaceColorForAppearance(appearance: ReadingAppearance): Color = when (appearance) {
    ReadingAppearance.LIGHT -> Color.White
    ReadingAppearance.DARK -> Color(0xFF141821)
    ReadingAppearance.SEPIA -> Color(0xFFF4ECD8)
    ReadingAppearance.PAPER -> Color(0xFFFAF8F2)
}

@Composable
internal fun PdfStudioCanvasView(
    documentKey: String,
    bitmap: Bitmap?,
    isRendering: Boolean,
    renderError: String?,
    zoomScale: Float,
    initialScrollOffset: Float,
    activeTool: StudioTool,
    shapeVariant: ShapeKind,
    highlightVariant: HighlightKind,
    activeColorHex: String,
    strokeWidthNorm: Float,
    payload: PageAnnotationsPayload,
    masks: List<MaskTapeBox>,
    viewerPrefs: DocumentViewerPrefs,
    onRetryRender: () -> Unit,
    onScrollOffsetChanged: (Float) -> Unit,
    onMutatePage: (PageAnnotationsPayload, List<MaskTapeBox>) -> Unit,
    onToggleMaskReveal: (String) -> Unit,
    onUpdateCoverSheet: (CoverSheetState) -> Unit,
    onOcrCropSelected: (NormalizedRect) -> Unit = {},
    modifier: Modifier = Modifier,
    rotationDeg: Int = 0,
    zoomMode: ZoomMode = ZoomMode.FIT_WIDTH,
    readingAppearance: ReadingAppearance = ReadingAppearance.LIGHT,
    brightness: Float = 1.0f,
    contrast: Float = 1.0f,
    pdfLinks: List<PdfLinkHitbox> = emptyList(),
    readingRuler: ReadingRulerState = ReadingRulerState(),
    onUpdateReadingRuler: (ReadingRulerState) -> Unit = {},
    onGoToInternalPage: (Int) -> Unit = {},
    onOpenExternalUri: (String) -> Unit = {},
    onZoomChange: ((Float) -> Unit)? = null,
    embeddedInScrollFeed: Boolean = false,
    maxAvailableWidthDp: Dp? = null,
    onStageSingleTap: (() -> Unit)? = null,
    cachedAspectRatio: Float? = null,
    onMeaningfulScrollDelta: (() -> Unit)? = null,
    interactionBehavior: PdfInteractionBehavior? = null,
    renderDiagnostic: StudyDocRenderDiagnostic? = null,
    onUnlockDocument: (() -> Unit)? = null,
    activePenPreset: PenPresetItem? = null
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val density = LocalDensity.current
    val behavior = interactionBehavior ?: remember(viewerPrefs) {
        resolvePdfInteractionBehavior(
            mode = PdfAnnotationInteractionMode.READING_ANNOTATION,
            viewerPrefs = viewerPrefs
        )
    }
    val effectiveTool = behavior.effectiveCanvasTool(activeTool)

    val normRot = StudyDocumentGeometry.normalizeRotationDegrees(rotationDeg)

    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    var restoredScrollDocKey by remember { mutableStateOf<String?>(null) }

    if (!embeddedInScrollFeed) {
        LaunchedEffect(documentKey, bitmap) {
            if (bitmap != null && restoredScrollDocKey != documentKey) {
                vScroll.scrollTo(initialScrollOffset.roundToInt().coerceAtLeast(0))
                restoredScrollDocKey = documentKey
            }
        }

        val deltaThresholdPx = with(density) { 12.dp.toPx() }
        LaunchedEffect(documentKey) {
            var lastReportedForHud = -1f
            snapshotFlow { vScroll.value.toFloat() }
                .distinctUntilChanged()
                .collect { offset ->
                    if (restoredScrollDocKey == documentKey) {
                        onScrollOffsetChanged(offset)
                        if (lastReportedForHud < 0f) {
                            lastReportedForHud = offset
                        } else if (kotlin.math.abs(offset - lastReportedForHud) >= deltaThresholdPx) {
                            lastReportedForHud = offset
                            onMeaningfulScrollDelta?.invoke()
                        }
                    }
                }
        }
    }

    var dragStart by remember { mutableStateOf<NormalizedPoint?>(null) }
    var dragCurrent by remember { mutableStateOf<NormalizedPoint?>(null) }
    var livePoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    var stagePixelSize by remember { mutableStateOf(IntSize(760, 1075)) }

    var pendingNotePos by remember { mutableStateOf<NormalizedPoint?>(null) }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var noteDraftText by remember { mutableStateOf("") }

    val currentPayload by rememberUpdatedState(payload)
    val currentMasks by rememberUpdatedState(masks)
    val currentTool by rememberUpdatedState(effectiveTool)
    val currentAnnotationsEditable by rememberUpdatedState(behavior.annotationsEditable)
    val currentShapeKind by rememberUpdatedState(shapeVariant)
    val currentHighlightKind by rememberUpdatedState(highlightVariant)
    val currentColor by rememberUpdatedState(activeColorHex)
    val currentStrokeNorm by rememberUpdatedState(strokeWidthNorm)
    val currentPenPreset by rememberUpdatedState(activePenPreset)
    val currentCover by rememberUpdatedState(viewerPrefs.coverSheet.clamped())
    val currentRot by rememberUpdatedState(normRot)
    val currentRuler by rememberUpdatedState(readingRuler.clamped())
    val currentZoom by rememberUpdatedState(zoomScale)

    val rotatedDisplayBitmap = remember(bitmap, normRot) {
        if (bitmap == null || bitmap.isRecycled) {
            null
        } else if (normRot == 0) {
            bitmap.asImageBitmap()
        } else {
            val matrix = Matrix().apply { postRotate(normRot.toFloat()) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                .asImageBitmap()
        }
    }

    val appearanceFilter = remember(readingAppearance, brightness, contrast) {
        StudyDocumentRenderer.buildAppearanceColorMatrix(readingAppearance, brightness, contrast)
            ?.let { ColorFilter.colorMatrix(ColorMatrix(it.array)) }
    }

    fun dispPt(pt: NormalizedPoint): NormalizedPoint =
        StudyDocumentGeometry.rotateNormPoint(pt, currentRot)

    fun unrotPt(pt: NormalizedPoint): NormalizedPoint =
        StudyDocumentGeometry.unrotateNormPoint(pt, currentRot)

    fun eraseAt(canonicalPt: NormalizedPoint) {
        val m = currentMasks
        val p = currentPayload
        val maskIdx = m.indexOfFirst { pointNearRect(canonicalPt, it.rect, 0.02f) }
        if (maskIdx >= 0) {
            onMutatePage(p, m.filterIndexed { i, _ -> i != maskIdx })
            return
        }
        val noteIdx = p.textNotes.indexOfFirst {
            hypot(canonicalPt.x - it.position.x, canonicalPt.y - it.position.y) <= 0.055f
        }
        if (noteIdx >= 0) {
            onMutatePage(p.copy(textNotes = p.textNotes.filterIndexed { i, _ -> i != noteIdx }), m)
            return
        }
        val shapeIdx = p.shapes.indexOfFirst { sh ->
            if (sh.shape == ShapeKind.ARROW || sh.shape == ShapeKind.UNDERLINE) {
                val a = sh.start ?: NormalizedPoint(sh.rect.x, sh.rect.y)
                val b = sh.end ?: NormalizedPoint(sh.rect.x + sh.rect.width, sh.rect.y + sh.rect.height)
                pointNearSegment(canonicalPt, a, b, 0.035f) || pointNearRect(canonicalPt, sh.rect, 0.015f)
            } else {
                pointNearRect(canonicalPt, sh.rect, 0.025f)
            }
        }
        if (shapeIdx >= 0) {
            onMutatePage(p.copy(shapes = p.shapes.filterIndexed { i, _ -> i != shapeIdx }), m)
            return
        }
        val inkIdx = p.inkStrokes.indexOfFirst { pointNearPolyline(canonicalPt, it.points, 0.032f) }
        if (inkIdx >= 0) {
            onMutatePage(p.copy(inkStrokes = p.inkStrokes.filterIndexed { i, _ -> i != inkIdx }), m)
            return
        }
        val hlIdx = p.highlights.indexOfFirst { hl ->
            if (hl.kind == HighlightKind.BOX && hl.rect != null) {
                pointNearRect(canonicalPt, hl.rect, 0.015f)
            } else {
                pointNearPolyline(canonicalPt, hl.points, 0.038f)
            }
        }
        if (hlIdx >= 0) {
            onMutatePage(p.copy(highlights = p.highlights.filterIndexed { i, _ -> i != hlIdx }), m)
            return
        }
        val tmIdx = p.textMarkups.indexOfFirst { tm ->
            val rectHit = tm.rect != null && pointNearRect(canonicalPt, tm.rect, 0.015f)
            val quadHit = tm.quads.any { q ->
                val minX = minOf(q.p1.x, q.p2.x, q.p3.x, q.p4.x)
                val minY = minOf(q.p1.y, q.p2.y, q.p3.y, q.p4.y)
                val maxX = maxOf(q.p1.x, q.p2.x, q.p3.x, q.p4.x)
                val maxY = maxOf(q.p1.y, q.p2.y, q.p3.y, q.p4.y)
                pointNearRect(canonicalPt, NormalizedRect(minX, minY, max(0.002f, maxX - minX), max(0.002f, maxY - minY)), 0.015f)
            }
            rectHit || quadHit
        }
        if (tmIdx >= 0) {
            onMutatePage(p.copy(textMarkups = p.textMarkups.filterIndexed { i, _ -> i != tmIdx }), m)
        }
    }

    val vis = behavior.effectiveVisibility
    val cover = viewerPrefs.coverSheet.clamped()
    val ruler = readingRuler.clamped()
    val paperBg = paperSurfaceColorForAppearance(readingAppearance)

    BoxWithConstraints(
        modifier = modifier
            .then(if (embeddedInScrollFeed) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
            .background(colors.background)
    ) {
        val containerMaxW = maxAvailableWidthDp ?: maxWidth
        val rawAspect = if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
            bitmap.width.toFloat() / bitmap.height.toFloat()
        } else {
            cachedAspectRatio?.takeIf { it > 0.1f } ?: 0.707f
        }
        val displayAspect = if (normRot == 90 || normRot == 270) {
            1f / rawAspect.coerceAtLeast(0.1f)
        } else {
            rawAspect
        }

        val fitBaseWidthDp = if (!embeddedInScrollFeed && zoomMode == ZoomMode.FIT_PAGE && maxHeight.value > 0f && maxHeight.value < 4000f) {
            val availH = (maxHeight - 16.dp).coerceAtLeast(200.dp)
            minOf((containerMaxW - 16.dp).coerceAtLeast(220.dp), availH * displayAspect)
        } else {
            (containerMaxW - 16.dp).coerceAtLeast(220.dp)
        }

        val effectiveZoom = if (zoomMode == ZoomMode.ACTUAL_100) 1.0f else zoomScale.coerceIn(0.5f, 4.0f)
        val stageWidthDp = fitBaseWidthDp * effectiveZoom
        val stageHeightDp = stageWidthDp / displayAspect

        val effectiveDiagnostic: StudyDocRenderDiagnostic? = when {
            renderDiagnostic != null -> renderDiagnostic
            renderError != null -> StudyDocRenderDiagnostic(
                kind = StudyDocDiagnosticKind.RENDERER_CRASH,
                message = renderError
            )
            !isRendering && rotatedDisplayBitmap == null -> StudyDocRenderDiagnostic(
                kind = StudyDocDiagnosticKind.RENDERER_CRASH,
                message = "Renderer returned an empty page surface instead of readable content."
            )
            else -> null
        }

        val pageTagSuffix = remember(documentKey) {
            documentKey.replace(Regex("""[^A-Za-z0-9_-]"""), "_")
        }

        val hasPageAnnotations = remember(payload, masks) {
            payload.inkStrokes.isNotEmpty() ||
                payload.highlights.isNotEmpty() ||
                payload.textNotes.isNotEmpty() ||
                payload.shapes.isNotEmpty() ||
                payload.textMarkups.isNotEmpty() ||
                payload.canvasObjects.isNotEmpty() ||
                masks.isNotEmpty()
        }

        if (effectiveDiagnostic != null && !hasPageAnnotations) {
            Box(
                modifier = Modifier
                    .then(
                        if (embeddedInScrollFeed) {
                            Modifier
                                .width(stageWidthDp)
                                .heightIn(min = 240.dp)
                                .background(colors.background)
                        } else {
                            Modifier.fillMaxSize()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                PdfPageDiagnosticCard(
                    diagnostic = effectiveDiagnostic,
                    pageTagSuffix = pageTagSuffix,
                    onRetryRender = onRetryRender,
                    onUnlockDocument = onUnlockDocument
                )
            }
        } else if (rotatedDisplayBitmap == null && effectiveDiagnostic == null) {
            Box(
                modifier = Modifier
                    .then(
                        if (embeddedInScrollFeed) {
                            Modifier
                                .width(stageWidthDp)
                                .height(stageHeightDp.coerceAtLeast(180.dp))
                                .background(paperBg)
                                .border(1.dp, colors.border)
                        } else {
                            Modifier.fillMaxSize()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = colors.teal)
                    Text(
                        text = "Rendering study page…",
                        fontSize = 12.5.sp,
                        color = colors.inkMuted,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            val panEnabled = effectiveTool == StudioTool.PAN_ZOOM
            val scrollWrapperModifier = if (embeddedInScrollFeed) {
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(hScroll, enabled = panEnabled && effectiveZoom > 1.02f)
                    .padding(vertical = 6.dp, horizontal = 8.dp)
            } else {
                Modifier
                    .fillMaxSize()
                    .verticalScroll(vScroll, enabled = panEnabled)
                    .horizontalScroll(hScroll, enabled = panEnabled)
                    .padding(8.dp)
            }

            Column(
                modifier = scrollWrapperModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (effectiveDiagnostic != null) {
                    PdfPageDiagnosticCard(
                        diagnostic = effectiveDiagnostic,
                        pageTagSuffix = pageTagSuffix,
                        onRetryRender = onRetryRender,
                        onUnlockDocument = onUnlockDocument
                    )
                }
                Box(
                    modifier = Modifier
                        .width(stageWidthDp)
                        .height(stageHeightDp)
                        .background(paperBg)
                        .border(1.dp, colors.border)
                        .onSizeChanged { stagePixelSize = it }
                        .then(
                            if (panEnabled && (onZoomChange != null || onStageSingleTap != null)) {
                                Modifier.pointerInput(documentKey, onZoomChange, onStageSingleTap) {
                                    detectTapGestures(
                                        onTap = if (onStageSingleTap != null) {
                                            { onStageSingleTap.invoke() }
                                        } else null,
                                        onDoubleTap = if (onZoomChange != null) {
                                            {
                                                val nextZ = if (currentZoom > 1.35f) 1.0f else 2.0f
                                                onZoomChange.invoke(nextZ)
                                            }
                                        } else null
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                        .pointerInput(panEnabled, normRot, behavior.annotationsEditable) {
                            if (panEnabled || !currentAnnotationsEditable) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val w = size.width.coerceAtLeast(1).toFloat()
                                val h = size.height.coerceAtLeast(1).toFloat()
                                fun normCanonical(pos: Offset): NormalizedPoint =
                                    unrotPt(NormalizedPoint(clamp01(pos.x / w), clamp01(pos.y / h)))

                                val startPt = normCanonical(down.position)
                                val tool = currentTool
                                val pts = mutableListOf(startPt)
                                val downPressure = down.pressure.let { if (it.isNaN() || it <= 0f) 0.5f else it.coerceIn(0f, 1f) }
                                val pressures = mutableListOf(downPressure)
                                val timestamps = mutableListOf(down.uptimeMillis.coerceAtLeast(0L))
                                val inputSource = when (down.type) {
                                    PointerType.Stylus, PointerType.Eraser -> StrokeInputSource.STYLUS
                                    PointerType.Touch -> StrokeInputSource.TOUCH
                                    PointerType.Mouse -> StrokeInputSource.MOUSE
                                    else -> StrokeInputSource.UNKNOWN
                                }
                                var lastPt = startPt

                                if (tool == StudioTool.ERASER) {
                                    eraseAt(startPt)
                                } else if (tool == StudioTool.INK || (tool == StudioTool.HIGHLIGHT && currentHighlightKind == HighlightKind.FREEHAND)) {
                                    livePoints = pts.toList()
                                } else if (tool == StudioTool.HIGHLIGHT || tool == StudioTool.SHAPE_BOX || tool == StudioTool.MASK_TAPE || tool == StudioTool.OCR_CROP) {
                                    dragStart = startPt
                                    dragCurrent = startPt
                                }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    change.consume()
                                    val curPt = normCanonical(change.position)
                                    lastPt = curPt
                                    when (tool) {
                                        StudioTool.ERASER -> eraseAt(curPt)
                                        StudioTool.INK, StudioTool.HIGHLIGHT -> {
                                            if (tool == StudioTool.INK || currentHighlightKind == HighlightKind.FREEHAND) {
                                                val prev = pts.lastOrNull()
                                                if (prev == null || hypot(curPt.x - prev.x, curPt.y - prev.y) >= 0.0035f) {
                                                    pts.add(curPt)
                                                    val pSample = change.pressure.let { if (it.isNaN() || it <= 0f) 0.5f else it.coerceIn(0f, 1f) }
                                                    pressures.add(pSample)
                                                    val prevTs = timestamps.lastOrNull() ?: 0L
                                                    timestamps.add(maxOf(prevTs, change.uptimeMillis.coerceAtLeast(0L)))
                                                    livePoints = pts.toList()
                                                }
                                            } else {
                                                dragCurrent = curPt
                                            }
                                        }
                                        StudioTool.SHAPE_BOX, StudioTool.MASK_TAPE, StudioTool.OCR_CROP -> {
                                            dragCurrent = curPt
                                        }
                                        else -> Unit
                                    }
                                }

                                when (tool) {
                                    StudioTool.TEXT_NOTE -> {
                                        if (hypot(lastPt.x - startPt.x, lastPt.y - startPt.y) <= 0.03f) {
                                            editingNoteId = null
                                            noteDraftText = ""
                                            pendingNotePos = startPt
                                        }
                                    }
                                    StudioTool.INK -> {
                                        val finalPts = pts.toList()
                                        livePoints = emptyList()
                                        if (finalPts.isNotEmpty()) {
                                            val preset = currentPenPreset
                                            val hasVariedPressure = pressures.any { kotlin.math.abs(it - 0.5f) > 0.02f }
                                            val stroke = InkStrokeAnnotation(
                                                id = makeAnnoId("ink"),
                                                colorHex = currentColor,
                                                strokeWidthNorm = currentStrokeNorm,
                                                points = finalPts,
                                                penFamily = preset?.family?.mappedInkPenFamily() ?: InkPenFamily.BALLPOINT,
                                                opacity = preset?.opacity?.coerceIn(0.05f, 1.0f) ?: 1.0f,
                                                lineStyle = AnnotationLineStyle.SOLID,
                                                inputSource = inputSource,
                                                pressureSensitivityEnabled = preset?.family == PenFamily.FOUNTAIN || hasVariedPressure,
                                                straightLineEnabled = preset?.straightLineEnabled ?: false,
                                                pressures = pressures.toList(),
                                                timestampsMs = timestamps.toList()
                                            )
                                            onMutatePage(
                                                currentPayload.copy(inkStrokes = currentPayload.inkStrokes + stroke),
                                                currentMasks
                                            )
                                        }
                                    }
                                    StudioTool.HIGHLIGHT -> {
                                        if (currentHighlightKind == HighlightKind.FREEHAND) {
                                            val finalPts = pts.toList()
                                            livePoints = emptyList()
                                            if (finalPts.isNotEmpty()) {
                                                val hl = HighlightAnnotation(
                                                    id = makeAnnoId("hl"),
                                                    kind = HighlightKind.FREEHAND,
                                                    colorHex = currentColor,
                                                    opacity = 0.36f,
                                                    points = finalPts,
                                                    strokeWidthNorm = (currentStrokeNorm * 4.5f).coerceIn(0.015f, 0.055f)
                                                )
                                                onMutatePage(
                                                    currentPayload.copy(highlights = currentPayload.highlights + hl),
                                                    currentMasks
                                                )
                                            }
                                        } else {
                                            val s = dragStart
                                            val e = dragCurrent
                                            dragStart = null
                                            dragCurrent = null
                                            if (s != null && e != null) {
                                                val r = rectFromNormPoints(s, e)
                                                if (r.width >= 0.01f || r.height >= 0.01f) {
                                                    val hl = HighlightAnnotation(
                                                        id = makeAnnoId("hl"),
                                                        kind = HighlightKind.BOX,
                                                        colorHex = currentColor,
                                                        opacity = 0.34f,
                                                        rect = r
                                                    )
                                                    onMutatePage(
                                                        currentPayload.copy(highlights = currentPayload.highlights + hl),
                                                        currentMasks
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    StudioTool.SHAPE_BOX -> {
                                        val s = dragStart
                                        val e = dragCurrent
                                        dragStart = null
                                        dragCurrent = null
                                        if (s != null && e != null && hypot(e.x - s.x, e.y - s.y) >= 0.012f) {
                                            val sh = ShapeBoxAnnotation(
                                                id = makeAnnoId("sh"),
                                                shape = currentShapeKind,
                                                rect = rectFromNormPoints(s, e),
                                                start = s,
                                                end = e,
                                                colorHex = currentColor,
                                                strokeWidthNorm = currentStrokeNorm
                                            )
                                            onMutatePage(
                                                currentPayload.copy(shapes = currentPayload.shapes + sh),
                                                currentMasks
                                            )
                                        }
                                    }
                                    StudioTool.MASK_TAPE -> {
                                        val s = dragStart
                                        val e = dragCurrent
                                        dragStart = null
                                        dragCurrent = null
                                        if (s != null && e != null) {
                                            val r = rectFromNormPoints(s, e)
                                            if (r.width >= 0.02f && r.height >= 0.015f) {
                                                val box = MaskTapeBox(
                                                    id = makeAnnoId("mask"),
                                                    rect = r,
                                                    label = "Tap to reveal",
                                                    colorHex = "#0F172A",
                                                    isRevealed = false
                                                )
                                                onMutatePage(currentPayload, currentMasks + box)
                                            }
                                        }
                                    }
                                    StudioTool.OCR_CROP -> {
                                        val s = dragStart
                                        val e = dragCurrent
                                        dragStart = null
                                        dragCurrent = null
                                        if (s != null && e != null) {
                                            val r = rectFromNormPoints(s, e)
                                            if (r.width >= 0.025f && r.height >= 0.018f) {
                                                onOcrCropSelected(r)
                                            }
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                        .testTag("pdf_studio_canvas_stage")
                ) {
                    // 1. Rendered base bitmap (with appearance & rotation already applied)
                    if (rotatedDisplayBitmap != null) {
                        Image(
                            bitmap = rotatedDisplayBitmap,
                            contentDescription = "Rendered document page",
                            contentScale = ContentScale.FillBounds,
                            colorFilter = appearanceFilter,
                            modifier = Modifier.matchParentSize()
                        )
                    }

                    // 2. Non-destructive vector annotations + live stroke preview (display-rotated coordinates)
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height

                        if (vis.highlights) {
                            payload.highlights.forEach { hl ->
                                val c = parsePdfStudioHexColor(hl.colorHex, Color(0xFFFACC15))
                                    .copy(alpha = hl.opacity.coerceIn(0.1f, 0.7f))
                                if (hl.kind == HighlightKind.BOX && hl.rect != null) {
                                    val dr = rotateRectForDisplay(hl.rect, normRot)
                                    drawRect(
                                        color = c,
                                        topLeft = Offset(dr.x * w, dr.y * h),
                                        size = Size(dr.width * w, dr.height * h)
                                    )
                                } else if (hl.points.isNotEmpty()) {
                                    val path = Path()
                                    hl.points.forEachIndexed { i, rawPt ->
                                        val pt = StudyDocumentGeometry.rotateNormPoint(rawPt, normRot)
                                        if (i == 0) path.moveTo(pt.x * w, pt.y * h)
                                        else path.lineTo(pt.x * w, pt.y * h)
                                    }
                                    drawPath(
                                        path = path,
                                        color = c,
                                        style = Stroke(
                                            width = (hl.strokeWidthNorm * w).coerceAtLeast(10f),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                            payload.textMarkups.forEach { tm ->
                                val base = parsePdfStudioHexColor(tm.colorHex, Color(0xFFFACC15))
                                val c = base.copy(alpha = tm.opacity.coerceIn(0.1f, 1.0f))
                                val lineWidth = (tm.strokeWidthNorm * w).coerceAtLeast(3f)
                                val quadRects = if (tm.quads.isNotEmpty()) {
                                    tm.quads.map { q ->
                                        val pMin = NormalizedPoint(
                                            minOf(q.p1.x, q.p2.x, q.p3.x, q.p4.x),
                                            minOf(q.p1.y, q.p2.y, q.p3.y, q.p4.y)
                                        )
                                        val pMax = NormalizedPoint(
                                            maxOf(q.p1.x, q.p2.x, q.p3.x, q.p4.x),
                                            maxOf(q.p1.y, q.p2.y, q.p3.y, q.p4.y)
                                        )
                                        rectFromNormPoints(
                                            StudyDocumentGeometry.rotateNormPoint(pMin, normRot),
                                            StudyDocumentGeometry.rotateNormPoint(pMax, normRot)
                                        )
                                    }
                                } else {
                                    listOfNotNull(tm.rect?.let { rotateRectForDisplay(it, normRot) })
                                }
                                quadRects.forEach { dr ->
                                    val x1 = dr.x * w
                                    val y1 = dr.y * h
                                    val x2 = (dr.x + dr.width) * w
                                    val y2 = (dr.y + dr.height) * h
                                    when (tm.kind) {
                                        TextMarkupKind.HIGHLIGHT -> {
                                            drawRect(
                                                color = c,
                                                topLeft = Offset(x1, y1),
                                                size = Size(x2 - x1, y2 - y1)
                                            )
                                        }
                                        TextMarkupKind.UNDERLINE -> {
                                            drawLine(
                                                color = c,
                                                start = Offset(x1, y2),
                                                end = Offset(x2, y2),
                                                strokeWidth = lineWidth,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        TextMarkupKind.STRIKETHROUGH -> {
                                            val midY = (y1 + y2) * 0.5f
                                            drawLine(
                                                color = c,
                                                start = Offset(x1, midY),
                                                end = Offset(x2, midY),
                                                strokeWidth = lineWidth,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        TextMarkupKind.SQUIGGLY -> {
                                            val path = Path()
                                            val step = max(6f, lineWidth * 2.2f)
                                            val amp = max(2f, lineWidth * 0.7f)
                                            var curX = x1
                                            var up = true
                                            path.moveTo(curX, y2)
                                            while (curX < x2) {
                                                val nextX = min(x2, curX + step)
                                                val midX = (curX + nextX) * 0.5f
                                                path.lineTo(midX, if (up) y2 - amp else y2 + amp)
                                                path.lineTo(nextX, y2)
                                                curX = nextX
                                                up = !up
                                            }
                                            drawPath(
                                                path = path,
                                                color = c,
                                                style = Stroke(width = max(1.8f, lineWidth * 0.85f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (vis.ink) {
                            payload.inkStrokes.forEach { st ->
                                if (st.points.isEmpty()) return@forEach
                                val c = parsePdfStudioHexColor(st.colorHex, Color(0xFF0F766E))
                                    .copy(alpha = st.opacity.coerceIn(0.05f, 1.0f))
                                val baseSw = (st.strokeWidthNorm * w).coerceAtLeast(2.5f)
                                val pathEffect = when (st.lineStyle) {
                                    AnnotationLineStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(baseSw * 3.5f, baseSw * 2.2f), 0f)
                                    AnnotationLineStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(baseSw, baseSw * 2f), 0f)
                                    AnnotationLineStyle.SOLID -> null
                                }
                                if (st.points.size == 1) {
                                    val p = StudyDocumentGeometry.rotateNormPoint(st.points.first(), normRot)
                                    val pr = st.pressures.firstOrNull()?.coerceIn(0.25f, 1.5f) ?: 1f
                                    drawCircle(c, radius = (baseSw * pr) / 2f, center = Offset(p.x * w, p.y * h))
                                } else if (st.pressureSensitivityEnabled && st.pressures.size == st.points.size && pathEffect == null) {
                                    for (i in 1 until st.points.size) {
                                        val a = StudyDocumentGeometry.rotateNormPoint(st.points[i - 1], normRot)
                                        val b = StudyDocumentGeometry.rotateNormPoint(st.points[i], normRot)
                                        val avgP = ((st.pressures[i - 1] + st.pressures[i]) * 0.5f).coerceIn(0f, 1f)
                                        val segSw = (baseSw * (0.55f + avgP * 0.9f)).coerceAtLeast(1.8f)
                                        drawLine(
                                            color = c,
                                            start = Offset(a.x * w, a.y * h),
                                            end = Offset(b.x * w, b.y * h),
                                            strokeWidth = segSw,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                } else {
                                    val path = Path()
                                    st.points.forEachIndexed { i, rawPt ->
                                        val pt = StudyDocumentGeometry.rotateNormPoint(rawPt, normRot)
                                        if (i == 0) path.moveTo(pt.x * w, pt.y * h)
                                        else path.lineTo(pt.x * w, pt.y * h)
                                    }
                                    drawPath(
                                        path = path,
                                        color = c,
                                        style = Stroke(width = baseSw, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pathEffect)
                                    )
                                }
                            }
                        }

                        if (vis.shapes) {
                            payload.shapes.forEach { sh ->
                                val c = parsePdfStudioHexColor(sh.colorHex, Color(0xFF0284C7))
                                val sw = (sh.strokeWidthNorm * w).coerceAtLeast(3f)
                                val dr = rotateRectForDisplay(sh.rect, normRot)
                                val dStart = sh.start?.let { StudyDocumentGeometry.rotateNormPoint(it, normRot) }
                                val dEnd = sh.end?.let { StudyDocumentGeometry.rotateNormPoint(it, normRot) }
                                drawShapeBox(
                                    sh.copy(rect = dr, start = dStart, end = dEnd),
                                    c,
                                    sw,
                                    w,
                                    h
                                )
                            }
                        }

                        // Live drag previews while drawing
                        if (livePoints.isNotEmpty()) {
                            val c = parsePdfStudioHexColor(activeColorHex, colors.teal)
                            val isHl = activeTool == StudioTool.HIGHLIGHT
                            val sw = if (isHl) {
                                (strokeWidthNorm * 4.5f * w).coerceAtLeast(12f)
                            } else {
                                (strokeWidthNorm * w).coerceAtLeast(2.5f)
                            }
                            val path = Path()
                            livePoints.forEachIndexed { i, rawPt ->
                                val pt = StudyDocumentGeometry.rotateNormPoint(rawPt, normRot)
                                if (i == 0) path.moveTo(pt.x * w, pt.y * h)
                                else path.lineTo(pt.x * w, pt.y * h)
                            }
                            drawPath(
                                path = path,
                                color = if (isHl) c.copy(alpha = 0.36f) else c,
                                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        val ds = dragStart
                        val dc = dragCurrent
                        if (ds != null && dc != null) {
                            val dStart = StudyDocumentGeometry.rotateNormPoint(ds, normRot)
                            val dEnd = StudyDocumentGeometry.rotateNormPoint(dc, normRot)
                            val r = rectFromNormPoints(dStart, dEnd)
                            val c = parsePdfStudioHexColor(activeColorHex, colors.teal)
                            val sw = (strokeWidthNorm * w).coerceAtLeast(3f)
                            when (activeTool) {
                                StudioTool.HIGHLIGHT -> {
                                    drawRect(
                                        color = c.copy(alpha = 0.34f),
                                        topLeft = Offset(r.x * w, r.y * h),
                                        size = Size(r.width * w, r.height * h)
                                    )
                                }
                                StudioTool.SHAPE_BOX -> {
                                    val previewShape = ShapeBoxAnnotation(
                                        id = "preview",
                                        shape = shapeVariant,
                                        rect = r,
                                        start = dStart,
                                        end = dEnd,
                                        colorHex = activeColorHex,
                                        strokeWidthNorm = strokeWidthNorm
                                    )
                                    drawShapeBox(previewShape, c, sw, w, h)
                                }
                                StudioTool.MASK_TAPE -> {
                                    drawRect(
                                        color = Color(0xCC0F172A),
                                        topLeft = Offset(r.x * w, r.y * h),
                                        size = Size(r.width * w, r.height * h)
                                    )
                                    drawRect(
                                        color = Color(0xFF38BDF8),
                                        topLeft = Offset(r.x * w, r.y * h),
                                        size = Size(r.width * w, r.height * h),
                                        style = Stroke(width = 3f)
                                    )
                                }
                                StudioTool.OCR_CROP -> {
                                    drawRect(
                                        color = Color(0x260F766E),
                                        topLeft = Offset(r.x * w, r.y * h),
                                        size = Size(r.width * w, r.height * h)
                                    )
                                    drawRect(
                                        color = Color(0xFF0F766E),
                                        topLeft = Offset(r.x * w, r.y * h),
                                        size = Size(r.width * w, r.height * h),
                                        style = Stroke(
                                            width = 4f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                        )
                                    )
                                }
                                else -> Unit
                            }
                        }
                    }

                    val stageW = stagePixelSize.width.coerceAtLeast(1).toFloat()
                    val stageH = stagePixelSize.height.coerceAtLeast(1).toFloat()

                    // 2.5 Interactive PDF internal / external links in PAN_ZOOM mode
                    if (panEnabled && pdfLinks.isNotEmpty()) {
                        pdfLinks.forEachIndexed { idx, link ->
                            val dr = rotateRectForDisplay(link.rect, normRot)
                            val lx = (dr.x * stageW).roundToInt()
                            val ly = (dr.y * stageH).roundToInt()
                            val lwDp = with(density) { (dr.width * stageW).toDp() }.coerceAtLeast(48.dp)
                            val lhDp = with(density) { (dr.height * stageH).toDp() }.coerceAtLeast(24.dp)
                            val desc = when (val act = link.action) {
                                is PdfLinkAction.GoToPage -> "Jump to page ${act.pageNumber + 1}"
                                is PdfLinkAction.ExternalUri -> "Open link ${act.uri}"
                            }
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(lx, ly) }
                                    .width(lwDp)
                                    .height(lhDp)
                                    .background(Color(0x180284C7), RoundedCornerShape(3.dp))
                                    .border(0.8.dp, Color(0x550284C7), RoundedCornerShape(3.dp))
                                    .semantics { contentDescription = desc }
                                    .clickable {
                                        when (val act = link.action) {
                                            is PdfLinkAction.GoToPage -> onGoToInternalPage(act.pageNumber)
                                            is PdfLinkAction.ExternalUri -> onOpenExternalUri(act.uri)
                                        }
                                    }
                                    .testTag("pdf_link_hitbox_$idx")
                            )
                        }
                    }

                    // 3. Interactive Text Notes overlay
                    if (vis.textNotes) {
                        payload.textNotes.forEach { note ->
                            val dPos = dispPt(note.position)
                            val xPx = (dPos.x.coerceIn(0f, 0.85f) * stageW).roundToInt()
                            val yPx = (dPos.y.coerceIn(0f, 0.90f) * stageH).roundToInt()
                            val bg = parsePdfStudioHexColor(note.colorHex, Color(0xFFFEF08A))
                            Surface(
                                onClick = {
                                    if (!currentAnnotationsEditable) return@Surface
                                    if (effectiveTool == StudioTool.ERASER) {
                                        onMutatePage(
                                            payload.copy(textNotes = payload.textNotes.filter { it.id != note.id }),
                                            masks
                                        )
                                    } else {
                                        pendingNotePos = null
                                        editingNoteId = note.id
                                        noteDraftText = note.text
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = bg,
                                border = BorderStroke(1.dp, Color(0xFF92400E)),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .offset { IntOffset(xPx, yPx) }
                                    .widthIn(min = 48.dp, max = 180.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_text_note_${note.id}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = note.text.ifBlank { "Note" },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 4. Interactive Tap-to-Reveal Mask Tape boxes
                    if (vis.masks) {
                        masks.forEach { mask ->
                            val dr = rotateRectForDisplay(mask.rect, normRot)
                            val xPx = (dr.x * stageW).roundToInt()
                            val yPx = (dr.y * stageH).roundToInt()
                            val boxW = with(density) { (dr.width * stageW).toDp() }.coerceAtLeast(48.dp)
                            val boxH = with(density) { (dr.height * stageH).toDp() }.coerceAtLeast(48.dp)
                            val maskBg = if (mask.isRevealed) {
                                Color(0x180F172A)
                            } else {
                                parsePdfStudioHexColor(mask.colorHex, Color(0xFF0F172A))
                            }
                            Surface(
                                onClick = {
                                    if (!currentAnnotationsEditable) return@Surface
                                    if (effectiveTool == StudioTool.ERASER) {
                                        onMutatePage(payload, masks.filter { it.id != mask.id })
                                    } else {
                                        onToggleMaskReveal(mask.id)
                                    }
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = maskBg,
                                border = BorderStroke(
                                    width = 1.5.dp,
                                    color = if (mask.isRevealed) Color(0xFF0284C7) else Color(0xFF38BDF8)
                                ),
                                modifier = Modifier
                                    .offset { IntOffset(xPx, yPx) }
                                    .width(boxW)
                                    .height(boxH)
                                    .testTag("pdf_mask_tape_${mask.id}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(4.dp)
                                ) {
                                    Text(
                                        text = if (mask.isRevealed) "Tap to hide" else (mask.label.ifBlank { "Tap to reveal" }),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (mask.isRevealed) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 4.5 Draggable Reading Ruler overlay
                    if (ruler.enabled) {
                        val yPx = (ruler.yNorm * stageH).roundToInt()
                        val bandHeightDp = with(density) { (ruler.heightNorm * stageH).toDp() }.coerceAtLeast(48.dp)
                        Surface(
                            color = colors.teal.copy(alpha = ruler.opacity),
                            border = BorderStroke(1.dp, colors.tealDark.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .offset { IntOffset(0, yPx) }
                                .fillMaxWidth()
                                .height(bandHeightDp)
                                .pointerInput(ruler.heightNorm, stageH) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val nextY = (currentRuler.yNorm + dragAmount.y / stageH).coerceIn(0.02f, 0.90f)
                                        onUpdateReadingRuler(currentRuler.copy(yNorm = nextY))
                                    }
                                }
                                .testTag("pdf_reading_ruler_bar")
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(end = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = "Drag reading ruler vertically",
                                    tint = colors.tealDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // 5. Independent Answer-Key Cover Sheet overlay
                    if (cover.enabled) {
                        val isHoriz = cover.orientation == CoverSheetOrientation.HORIZONTAL
                        val coverModifier = if (isHoriz) {
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(1f - cover.fraction)
                                .align(Alignment.BottomCenter)
                        } else {
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(1f - cover.fraction)
                                .align(Alignment.CenterEnd)
                        }
                        Surface(
                            color = colors.navyBanner.copy(alpha = cover.opacity),
                            border = BorderStroke(2.dp, colors.teal),
                            modifier = coverModifier
                                .pointerInput(cover.orientation) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val deltaFraction = if (cover.orientation == CoverSheetOrientation.HORIZONTAL) {
                                            dragAmount.y / stageH
                                        } else {
                                            dragAmount.x / stageW
                                        }
                                        val nextFrac = (currentCover.fraction + deltaFraction).coerceIn(0.1f, 0.9f)
                                        onUpdateCoverSheet(currentCover.copy(fraction = nextFrac))
                                    }
                                }
                                .testTag("pdf_studio_cover_sheet")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = "Drag Answer-Key Cover Sheet",
                                    tint = colors.teal,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "COVER SHEET (${((1f - cover.fraction) * 100f).roundToInt()}%)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.navyBannerText,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Drag to slide • Independent of layers",
                                    fontSize = 10.sp,
                                    color = colors.navyBannerText.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            if (isRendering) {
                Surface(
                    shape = RoundedCornerShape(tokens.pillRadius),
                    color = colors.navyBanner,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Updating…",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.navyBannerText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    // Create / Edit / Delete Text Note Dialog
    if (behavior.annotationsEditable && (pendingNotePos != null || editingNoteId != null)) {
        AlertDialog(
            onDismissRequest = {
                pendingNotePos = null
                editingNoteId = null
            },
            containerColor = colors.surface,
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = true)
                    Text(
                        text = if (editingNoteId != null) "Edit Text Note" else "Add Text Note",
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBold
                    )
                }
            },
            text = {
                OutlinedTextField(
                    value = noteDraftText,
                    onValueChange = { noteDraftText = it },
                    label = { Text("Note text") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_text_note_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = noteDraftText.trim()
                        if (trimmed.isNotEmpty()) {
                            val existingId = editingNoteId
                            if (existingId != null) {
                                onMutatePage(
                                    payload.copy(
                                        textNotes = payload.textNotes.map { n ->
                                            if (n.id == existingId) n.copy(text = trimmed) else n
                                        }
                                    ),
                                    masks
                                )
                            } else {
                                val pos = pendingNotePos
                                if (pos != null) {
                                    val created = TextNoteAnnotation(
                                        id = makeAnnoId("note"),
                                        position = pos,
                                        text = trimmed,
                                        colorHex = if (activeColorHex.equals("#1E293B", true)) "#FEF08A" else activeColorHex
                                    )
                                    onMutatePage(
                                        payload.copy(textNotes = payload.textNotes + created),
                                        masks
                                    )
                                }
                            }
                        }
                        pendingNotePos = null
                        editingNoteId = null
                        noteDraftText = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_text_note_save_btn")
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (editingNoteId != null) {
                        TextButton(
                            onClick = {
                                val idToDelete = editingNoteId
                                onMutatePage(
                                    payload.copy(textNotes = payload.textNotes.filter { it.id != idToDelete }),
                                    masks
                                )
                                editingNoteId = null
                                noteDraftText = ""
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_text_note_delete_btn")
                        ) {
                            Text("Delete", color = colors.red, fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(
                        onClick = {
                            pendingNotePos = null
                            editingNoteId = null
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", color = colors.inkMuted)
                    }
                }
            }
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawShapeBox(
    sh: ShapeBoxAnnotation,
    color: Color,
    strokeWidthPx: Float,
    w: Float,
    h: Float
) {
    val style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val left = sh.rect.x * w
    val top = sh.rect.y * h
    val boxW = sh.rect.width * w
    val boxH = sh.rect.height * h

    when (sh.shape) {
        ShapeKind.RECT -> {
            drawRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                style = style
            )
        }
        ShapeKind.CIRCLE -> {
            drawOval(
                color = color,
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                style = style
            )
        }
        ShapeKind.ARROW -> {
            val sx = (sh.start?.x ?: sh.rect.x) * w
            val sy = (sh.start?.y ?: sh.rect.y) * h
            val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * w
            val ey = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * h
            drawLine(color = color, start = Offset(sx, sy), end = Offset(ex, ey), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
            val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
            val headLen = (strokeWidthPx * 4.5f).coerceIn(14f, 36f)
            val wing = Math.toRadians(28.0)
            val x1 = ex - headLen * cos(angle - wing).toFloat()
            val y1 = ey - headLen * sin(angle - wing).toFloat()
            val x2 = ex - headLen * cos(angle + wing).toFloat()
            val y2 = ey - headLen * sin(angle + wing).toFloat()
            drawLine(color = color, start = Offset(ex, ey), end = Offset(x1, y1), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
            drawLine(color = color, start = Offset(ex, ey), end = Offset(x2, y2), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
        }
        ShapeKind.UNDERLINE -> {
            val sx = (sh.start?.x ?: sh.rect.x) * w
            val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * w
            val uy = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * h
            drawLine(
                color = color,
                start = Offset(min(sx, ex), uy),
                end = Offset(max(sx, ex), uy),
                strokeWidth = (strokeWidthPx * 1.3f).coerceAtLeast(4f),
                cap = StrokeCap.Round
            )
        }
    }
}
