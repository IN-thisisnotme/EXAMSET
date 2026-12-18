package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
// [DEPRECATED 2026-12-16] Reason: Mask reveal popup buttons restyled to dark iOS borderless pills. Restore if: OutlinedButton styling is restored.
// import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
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
import com.example.model.CanvasObjectAnnotation
import com.example.model.CanvasObjectKind
import com.example.model.CoverSheetOrientation
import com.example.model.CoverSheetState
import com.example.model.DocumentViewerPrefs
import com.example.model.EraserMode
import com.example.model.EraserSettingsConfig
import com.example.model.GLOW_PEN_HOLD_FRACTION
import com.example.model.GlowPenSettingsConfig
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
import com.example.model.ShapeSettingsConfig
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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

internal data class PdfGlowTrailPoint(
    val x: Float,
    val y: Float,
    val timeMs: Long
)

internal data class PdfGlowTrailStroke(
    val id: String,
    val colorHex: String,
    val strokeWidthNorm: Float,
    val points: List<PdfGlowTrailPoint>,
    val tailAnchor: PdfGlowTrailPoint? = null
)

internal fun pruneExpiredGlowTrails(
    trails: List<PdfGlowTrailStroke>,
    nowMs: Long,
    fadeMs: Long
): List<PdfGlowTrailStroke> {
    if (trails.isEmpty()) return emptyList()
    val safeFadeMs = fadeMs.coerceAtLeast(1L)
    return trails.mapNotNull { trail ->
        var latestExpired: PdfGlowTrailPoint? = trail.tailAnchor
        val alive = mutableListOf<PdfGlowTrailPoint>()
        for (pt in trail.points) {
            val age = nowMs - pt.timeMs
            if (age in 0L until safeFadeMs) {
                alive.add(pt)
            } else if (age >= safeFadeMs) {
                latestExpired = pt
            }
        }
        if (alive.isEmpty()) null else trail.copy(points = alive, tailAnchor = latestExpired)
    }
}

internal fun computeGlowTrailLinearAlpha(
    lastPointTimeMs: Long,
    nowMs: Long,
    fadeMs: Float
): Float {
    val safeFade = fadeMs.coerceAtLeast(1f)
    val holdMs = safeFade * GLOW_PEN_HOLD_FRACTION
    val remMs = (safeFade - holdMs).coerceAtLeast(1f)
    val idleMs = (nowMs - lastPointTimeMs).coerceAtLeast(0L).toFloat()
    val fadeU = ((idleMs - holdMs) / remMs).coerceIn(0f, 1f)
    return (1f - fadeU).coerceIn(0f, 1f)
}

internal fun resolveTranslatedGlowPoints(
    trail: PdfGlowTrailStroke,
    nowMs: Long,
    fadeMs: Float
): List<NormalizedPoint> {
    val safeFadeMs = fadeMs.coerceAtLeast(1f)
    var anchor: PdfGlowTrailPoint? = trail.tailAnchor
    val alive = mutableListOf<PdfGlowTrailPoint>()
    for (pt in trail.points) {
        val age = nowMs - pt.timeMs
        if (age < safeFadeMs) {
            alive.add(pt)
        } else {
            anchor = pt
        }
    }
    if (alive.isEmpty()) return emptyList()
    val firstAlive = alive.first()
    val out = ArrayList<NormalizedPoint>(alive.size + 1)
    if (anchor != null) {
        val spanMs = (firstAlive.timeMs - anchor.timeMs).coerceAtLeast(1L).toFloat()
        val anchorExpiry = anchor.timeMs.toFloat() + safeFadeMs
        val u = ((nowMs.toFloat() - anchorExpiry) / spanMs).coerceIn(0f, 1f)
        if (u < 0.995f) {
            val lx = anchor.x + (firstAlive.x - anchor.x) * u
            val ly = anchor.y + (firstAlive.y - anchor.y) * u
            if (hypot(lx - firstAlive.x, ly - firstAlive.y) > 1e-5f) {
                out.add(NormalizedPoint(lx, ly))
            }
        }
    }
    alive.forEach { pt -> out.add(NormalizedPoint(pt.x, pt.y)) }
    return out
}

internal const val PDF_HIGHLIGHT_OPACITY = 0.36f

/** Single source of truth for freehand highlight width so live preview and committed stroke match. */
internal fun highlightStrokeWidthNorm(strokeNorm: Float): Float = (strokeNorm * 4.5f).coerceIn(0.015f, 0.055f)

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

// [DEPRECATED 2026-12-12] Reason: Delegated to shared StudyDocumentGeometry.rotateNormRect for cross-screen geometry parity. Restore if: canvas display rotation rules diverge.
private fun rotateRectForDisplay(r: NormalizedRect, rotationDeg: Int): NormalizedRect =
    StudyDocumentGeometry.rotateNormRect(r, rotationDeg)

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
    activePenPreset: PenPresetItem? = null,
    eraserConfig: EraserSettingsConfig = EraserSettingsConfig(),
    shapeConfig: ShapeSettingsConfig = ShapeSettingsConfig(),
    glowPenConfig: GlowPenSettingsConfig = GlowPenSettingsConfig(),
    reducedMotion: Boolean = ExamTheme.tokens.motionDurationMs(100) == 0,
    activeStickerRef: String = "STAR",
    onAutoDeselectEraser: (() -> Unit)? = null,
    onLassoSelectionChanged: ((Boolean) -> Unit)? = null,
    isPenGestureMode: Boolean = false,
    useStylusPressure: Boolean = true,
    externalHorizontalScrollState: ScrollState? = null,
    onDoubleTapZoomAt: ((Float, Offset) -> Unit)? = null,
    finerPenThickness: Boolean = false,
    straightAngleCorrection: Boolean = true,
    maskingPenAnswerPopup: Boolean = true,
    referenceLinkEnabled: Boolean = true,
    annotationMarkerEnabled: Boolean = true,
    oneFingerSwipeGesture: Boolean = true,
    oneFingerSwipePen: Boolean = false,
    eraserGestureInPenMode: Boolean = false,
    touchAndHoldInPenMode: Boolean = true,
    scrollingDirectionVertical: Boolean = true,
    onFlipPrevPage: (() -> Unit)? = null,
    onFlipNextPage: (() -> Unit)? = null,
    textSelectionFile: java.io.File? = null,
    textSelectionPage: Int = -1
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val behavior = interactionBehavior ?: remember(viewerPrefs) {
        resolvePdfInteractionBehavior(
            mode = PdfAnnotationInteractionMode.READING_ANNOTATION,
            viewerPrefs = viewerPrefs
        )
    }
    val effectiveTool = behavior.effectiveCanvasTool(activeTool)
    // [DEPRECATED 2026-12-13] Reason: Lasso & auxiliary tools are usable in Gesture Mode; only PAN_ZOOM engages pure pan/zoom. Restore if: Lasso-as-pan is ever re-enabled.
    // val isGestureActive = effectiveTool == StudioTool.PAN_ZOOM || (isPenGestureMode && effectiveTool == StudioTool.LASSO)
    val isGestureActive = effectiveTool == StudioTool.PAN_ZOOM

    val normRot = StudyDocumentGeometry.normalizeRotationDegrees(rotationDeg)

    val internalHScroll = rememberScrollState()
    val hScroll = externalHorizontalScrollState ?: internalHScroll
    val singleScrollX = remember(documentKey) { Animatable(0f) }
    val singleScrollY = remember(documentKey) { Animatable(0f) }
    val singleBounceX = remember(documentKey) { Animatable(0f) }
    val singleBounceY = remember(documentKey) { Animatable(0f) }
    var restoredScrollDocKey by remember { mutableStateOf<String?>(null) }

    if (!embeddedInScrollFeed) {
        LaunchedEffect(documentKey, bitmap) {
            if (bitmap != null && restoredScrollDocKey != documentKey) {
                singleScrollY.snapTo(initialScrollOffset.coerceAtLeast(0f))
                restoredScrollDocKey = documentKey
            }
        }

        val deltaThresholdPx = with(density) { 12.dp.toPx() }
        LaunchedEffect(documentKey) {
            var lastReportedForHud = -1f
            snapshotFlow { singleScrollY.value }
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
    var eraserCursorPt by remember { mutableStateOf<NormalizedPoint?>(null) }
    var eraserPreviewState by remember(documentKey) {
        mutableStateOf<Pair<PageAnnotationsPayload, List<MaskTapeBox>>?>(null)
    }
    var selectedCanvasObjId by remember(documentKey) { mutableStateOf<String?>(null) }

    var glowTrails by remember(documentKey) { mutableStateOf<List<PdfGlowTrailStroke>>(emptyList()) }
    var glowFrameNowMs by remember(documentKey) { mutableLongStateOf(0L) }

    LaunchedEffect(glowTrails.isNotEmpty(), glowPenConfig) {
        if (glowTrails.isEmpty()) return@LaunchedEffect
        while (glowTrails.isNotEmpty()) {
            withFrameNanos {
                val now = System.currentTimeMillis()
                glowFrameNowMs = now
                glowTrails = pruneExpiredGlowTrails(
                    trails = glowTrails,
                    nowMs = now,
                    fadeMs = glowPenConfig.effectiveFadeMs
                )
            }
        }
        glowFrameNowMs = 0L
    }

    DisposableEffect(documentKey) {
        onDispose {
            glowTrails = emptyList()
            glowFrameNowMs = 0L
        }
    }

    var lassoSelection by remember(documentKey) { mutableStateOf(PdfLassoSelectionSet()) }
    var lassoDragOffset by remember { mutableStateOf(NormalizedPoint(0f, 0f)) }

    var pendingNotePos by remember { mutableStateOf<NormalizedPoint?>(null) }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var noteDraftText by remember { mutableStateOf("") }

    // [DEPRECATED 2026-12-17] Reason: pendingTextBoxRect/editingTextBoxObj only fed the unreachable TEXT_BOX bottom sheet; in-place editing uses editingTextBoxId. Restore if: bottom-sheet-only text box editing is requested.
    var editingTextBoxId by remember(documentKey) { mutableStateOf<String?>(null) }
    var revealedMaskPopup by remember(documentKey) { mutableStateOf<MaskTapeBox?>(null) }

    val currentPayload by rememberUpdatedState(payload)
    val currentMasks by rememberUpdatedState(masks)
    val currentTool by rememberUpdatedState(effectiveTool)
    val currentAnnotationsEditable by rememberUpdatedState(behavior.annotationsEditable)
    val currentShapeKind by rememberUpdatedState(shapeVariant)
    val currentHighlightKind by rememberUpdatedState(highlightVariant)
    val currentColor by rememberUpdatedState(activeColorHex)
    val currentStrokeNorm by rememberUpdatedState(strokeWidthNorm)
    val currentPenPreset by rememberUpdatedState(activePenPreset)
    val currentEraserCfg by rememberUpdatedState(eraserConfig)
    val currentShapeCfg by rememberUpdatedState(shapeConfig)
    val currentGlowCfg by rememberUpdatedState(glowPenConfig)
    val currentSticker by rememberUpdatedState(activeStickerRef)
    val currentAutoDeselect by rememberUpdatedState(onAutoDeselectEraser)
    val currentLassoCallback by rememberUpdatedState(onLassoSelectionChanged)
    val currentLassoSel by rememberUpdatedState(lassoSelection)
    val currentCover by rememberUpdatedState(viewerPrefs.coverSheet.clamped())
    val currentRot by rememberUpdatedState(normRot)
    val currentRuler by rememberUpdatedState(readingRuler.clamped())
    val currentZoom by rememberUpdatedState(zoomScale)
    val currentPenGestureMode by rememberUpdatedState(isPenGestureMode)
    val currentUseStylusPressure by rememberUpdatedState(useStylusPressure)
    val currentFinerPen by rememberUpdatedState(finerPenThickness)
    val currentStraightAngle by rememberUpdatedState(straightAngleCorrection)
    val currentMaskPopup by rememberUpdatedState(maskingPenAnswerPopup)
    val currentOneFingerSwipeGesture by rememberUpdatedState(oneFingerSwipeGesture)
    val currentOneFingerSwipePen by rememberUpdatedState(oneFingerSwipePen)
    val currentEraserGestureInPenMode by rememberUpdatedState(eraserGestureInPenMode)
    val currentTouchAndHoldInPenMode by rememberUpdatedState(touchAndHoldInPenMode)
    val currentFlipPrev by rememberUpdatedState(onFlipPrevPage)
    val currentFlipNext by rememberUpdatedState(onFlipNextPage)

    LaunchedEffect(effectiveTool, isPenGestureMode) {
        if (effectiveTool == StudioTool.ERASER || effectiveTool == StudioTool.PAN_ZOOM || effectiveTool == StudioTool.GLOW_PEN) {
            selectedCanvasObjId = null
            editingTextBoxId = null
        }
        if (isGestureActive) {
            livePoints = emptyList()
            dragStart = null
            dragCurrent = null
            if (!lassoSelection.isEmpty) {
                lassoSelection = PdfLassoSelectionSet()
                lassoDragOffset = NormalizedPoint(0f, 0f)
                currentLassoCallback?.invoke(false)
            }
        }
        if (effectiveTool != StudioTool.GLOW_PEN && glowTrails.isNotEmpty()) {
            glowTrails = emptyList()
            glowFrameNowMs = 0L
        }
    }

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

    fun performEraseAt(
        canonicalPt: NormalizedPoint,
        p: PageAnnotationsPayload,
        m: List<MaskTapeBox>
    ): Pair<PageAnnotationsPayload, List<MaskTapeBox>>? {
        val cfg = currentEraserCfg
        val radius = (cfg.strokeWidthNorm.coerceIn(0.008f, 0.08f) * 0.65f).coerceIn(0.014f, 0.065f)

        if (cfg.eraseMaskingPen) {
            val maskIdx = m.indexOfFirst { pointNearRect(canonicalPt, it.rect, radius * 0.6f) }
            if (maskIdx >= 0) {
                return p to m.filterIndexed { i, _ -> i != maskIdx }
            }
        }

        if (cfg.erasePen) {
            val objIdx = p.canvasObjects.indexOfFirst { pointNearRect(canonicalPt, it.rect, radius * 0.6f) }
            if (objIdx >= 0) {
                return p.copy(canvasObjects = p.canvasObjects.filterIndexed { i, _ -> i != objIdx }) to m
            }
            val noteIdx = p.textNotes.indexOfFirst {
                hypot(canonicalPt.x - it.position.x, canonicalPt.y - it.position.y) <= radius * 1.4f
            }
            if (noteIdx >= 0) {
                return p.copy(textNotes = p.textNotes.filterIndexed { i, _ -> i != noteIdx }) to m
            }
        }

        if (cfg.eraseShape) {
            val shapeIdx = p.shapes.indexOfFirst { sh ->
                if (sh.shape == ShapeKind.ARROW || sh.shape == ShapeKind.UNDERLINE || sh.shape == ShapeKind.STRAIGHT_LINE) {
                    val a = sh.start ?: NormalizedPoint(sh.rect.x, sh.rect.y)
                    val b = sh.end ?: NormalizedPoint(sh.rect.x + sh.rect.width, sh.rect.y + sh.rect.height)
                    pointNearSegment(canonicalPt, a, b, radius) || pointNearRect(canonicalPt, sh.rect, radius * 0.4f)
                } else {
                    pointNearRect(canonicalPt, sh.rect, radius * 0.65f)
                }
            }
            if (shapeIdx >= 0) {
                return p.copy(shapes = p.shapes.filterIndexed { i, _ -> i != shapeIdx }) to m
            }
        }

        if (cfg.erasePen) {
            if (cfg.mode == EraserMode.PARTIAL) {
                var changed = false
                val nextStrokes = mutableListOf<InkStrokeAnnotation>()
                p.inkStrokes.forEach { st ->
                    if (pointNearPolyline(canonicalPt, st.points, radius)) {
                        val pieces = PdfStudioCanvasMath.partialErasePolyline(st.points, canonicalPt, radius)
                        changed = true
                        pieces.forEachIndexed { idx, piecePts ->
                            nextStrokes.add(
                                st.copy(
                                    id = if (idx == 0) st.id else makeAnnoId("ink"),
                                    points = piecePts,
                                    pressures = emptyList(),
                                    timestampsMs = emptyList()
                                )
                            )
                        }
                    } else {
                        nextStrokes.add(st)
                    }
                }
                if (changed) {
                    return p.copy(inkStrokes = nextStrokes) to m
                }
            } else {
                val inkIdx = p.inkStrokes.indexOfFirst { pointNearPolyline(canonicalPt, it.points, radius) }
                if (inkIdx >= 0) {
                    return p.copy(inkStrokes = p.inkStrokes.filterIndexed { i, _ -> i != inkIdx }) to m
                }
            }
        }

        if (cfg.eraseHighlighter) {
            if (cfg.mode == EraserMode.PARTIAL) {
                var changed = false
                val nextHighlights = mutableListOf<HighlightAnnotation>()
                p.highlights.forEach { hl ->
                    if (hl.kind == HighlightKind.FREEHAND && hl.points.isNotEmpty() && pointNearPolyline(canonicalPt, hl.points, radius * 1.15f)) {
                        val pieces = PdfStudioCanvasMath.partialErasePolyline(hl.points, canonicalPt, radius * 1.15f)
                        changed = true
                        pieces.forEachIndexed { idx, piecePts ->
                            nextHighlights.add(
                                hl.copy(
                                    id = if (idx == 0) hl.id else makeAnnoId("hl"),
                                    points = piecePts
                                )
                            )
                        }
                    } else if (hl.kind == HighlightKind.BOX && hl.rect != null && pointNearRect(canonicalPt, hl.rect, radius * 0.5f)) {
                        changed = true
                    } else {
                        nextHighlights.add(hl)
                    }
                }
                if (changed) {
                    return p.copy(highlights = nextHighlights) to m
                }
            } else {
                val hlIdx = p.highlights.indexOfFirst { hl ->
                    if (hl.kind == HighlightKind.BOX && hl.rect != null) {
                        pointNearRect(canonicalPt, hl.rect, radius * 0.5f)
                    } else {
                        pointNearPolyline(canonicalPt, hl.points, radius * 1.15f)
                    }
                }
                if (hlIdx >= 0) {
                    return p.copy(highlights = p.highlights.filterIndexed { i, _ -> i != hlIdx }) to m
                }
            }

            val tmIdx = p.textMarkups.indexOfFirst { tm ->
                val rectHit = tm.rect != null && pointNearRect(canonicalPt, tm.rect, radius * 0.5f)
                val quadHit = tm.quads.any { q ->
                    val minX = minOf(q.p1.x, q.p2.x, q.p3.x, q.p4.x)
                    val minY = minOf(q.p1.y, q.p2.y, q.p3.y, q.p4.y)
                    val maxX = maxOf(q.p1.x, q.p2.x, q.p3.x, q.p4.x)
                    val maxY = maxOf(q.p1.y, q.p2.y, q.p3.y, q.p4.y)
                    pointNearRect(canonicalPt, NormalizedRect(minX, minY, max(0.002f, maxX - minX), max(0.002f, maxY - minY)), radius * 0.5f)
                }
                rectHit || quadHit
            }
            if (tmIdx >= 0) {
                return p.copy(textMarkups = p.textMarkups.filterIndexed { i, _ -> i != tmIdx }) to m
            }
        }
        return null
    }

    val vis = behavior.effectiveVisibility
    val cover = viewerPrefs.coverSheet.clamped()
    val ruler = readingRuler.clamped()
    val paperBg = paperSurfaceColorForAppearance(readingAppearance)

    BoxWithConstraints(
        modifier = modifier
            .then(
                when {
                    embeddedInScrollFeed && !scrollingDirectionVertical -> Modifier.wrapContentWidth()
                    embeddedInScrollFeed -> Modifier.fillMaxWidth()
                    else -> Modifier.fillMaxSize()
                }
            )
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
            // Pure pan/scroll is active only when no tool is selected (PAN_ZOOM); visible tools work in Gesture Mode too.
            val panEnabled = effectiveTool == StudioTool.PAN_ZOOM
            val textSelection = rememberPdfTextSelection(documentKey, normRot)
            val viewportWPx = with(density) { maxWidth.toPx() }.coerceAtLeast(120f)
            val viewportHPx = with(density) { maxHeight.toPx() }.coerceAtLeast(120f)
            val padPx = with(density) { 8.dp.toPx() }
            val stageWPxExpected = with(density) { stageWidthDp.toPx() }.coerceAtLeast(120f)
            val stageHPxExpected = with(density) { stageHeightDp.toPx() }.coerceAtLeast(120f)
            val singleMaxScrollX = (stageWPxExpected + padPx * 2f - viewportWPx).coerceAtLeast(0f)
            val singleMaxScrollY = (stageHPxExpected + padPx * 2f - viewportHPx).coerceAtLeast(0f)

            if (!embeddedInScrollFeed) {
                LaunchedEffect(singleMaxScrollX, singleMaxScrollY) {
                    if (singleScrollX.value > singleMaxScrollX) singleScrollX.snapTo(singleMaxScrollX)
                    if (singleScrollY.value > singleMaxScrollY) singleScrollY.snapTo(singleMaxScrollY)
                }
            }

            var singleVisualPinch by remember(documentKey) { mutableStateOf(PdfGestureMath.FocalTransform()) }
            var singleIsPinching by remember(documentKey) { mutableStateOf(false) }

            val singlePagePinchModifier = if (!embeddedInScrollFeed) {
                Modifier.pointerInput(documentKey, viewportWPx, viewportHPx, stageWPxExpected, stageHPxExpected) {
                    awaitPointerEventScope {
                        while (true) {
                            val first = awaitPointerEvent(PointerEventPass.Initial)
                            if (first.changes.count { it.pressed } >= 2) {
                                singleIsPinching = true
                                singleVisualPinch = PdfGestureMath.FocalTransform()
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } < 2) break
                                    val zc = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = false)
                                    if (centroid != Offset.Unspecified) {
                                        val minRel = PdfGestureMath.MIN_ZOOM / currentZoom.coerceAtLeast(0.1f)
                                        val maxRel = PdfGestureMath.MAX_ZOOM / currentZoom.coerceAtLeast(0.1f)
                                        singleVisualPinch = PdfGestureMath.stepFocalPinch(
                                            current = singleVisualPinch,
                                            centroidX = centroid.x,
                                            centroidY = centroid.y,
                                            zoomChange = zc,
                                            panX = pan.x,
                                            panY = pan.y,
                                            minRelScale = minRel,
                                            maxRelScale = maxRel
                                        )
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                                val committed = PdfGestureMath.commitPinchToZoomScroll(
                                    baseZoom = currentZoom,
                                    scrollX = singleScrollX.value,
                                    scrollY = singleScrollY.value,
                                    viewportW = viewportWPx,
                                    viewportH = viewportHPx,
                                    stageW = stageWPxExpected,
                                    stageH = stageHPxExpected,
                                    visual = singleVisualPinch
                                )
                                singleVisualPinch = PdfGestureMath.FocalTransform()
                                singleIsPinching = false
                                coroutineScope.launch {
                                    singleScrollX.snapTo(committed.scrollX)
                                    singleScrollY.snapTo(committed.scrollY)
                                }
                                onZoomChange?.invoke(committed.zoomScale)
                            }
                        }
                    }
                }
            } else {
                Modifier
            }

            val singlePagePanBounceModifier = if (!embeddedInScrollFeed && panEnabled) {
                Modifier.pointerInput(
                    documentKey,
                    panEnabled,
                    singleMaxScrollX,
                    singleMaxScrollY,
                    viewportWPx,
                    viewportHPx
                ) {
                    val decaySpec = exponentialDecay<Float>(frictionMultiplier = 1.55f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val touchSlop = viewConfiguration.touchSlop
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        var prevPos = down.position
                        var dragging = false
                        var rawOverX = 0f
                        var rawOverY = 0f

                        coroutineScope.launch {
                            singleScrollX.stop()
                            singleScrollY.stop()
                            singleBounceX.stop()
                            singleBounceY.stop()
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } >= 2) {
                                break
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                break
                            }
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val dist = (change.position - down.position).getDistance()
                            if (!dragging && dist > touchSlop) {
                                dragging = true
                                prevPos = change.position
                                change.consume()
                            } else if (dragging) {
                                val delta = change.position - prevPos
                                prevPos = change.position
                                change.consume()

                                // X axis: bounce or scroll
                                var remDx = -delta.x
                                if (rawOverX != 0f) {
                                    val pullBack = (rawOverX > 0f && remDx < 0f) || (rawOverX < 0f && remDx > 0f)
                                    if (pullBack) {
                                        if (abs(remDx) >= abs(rawOverX)) {
                                            remDx += rawOverX
                                            rawOverX = 0f
                                        } else {
                                            rawOverX += remDx
                                            remDx = 0f
                                        }
                                    }
                                }
                                val targetSX = singleScrollX.value + remDx
                                val clampedSX = targetSX.coerceIn(0f, singleMaxScrollX)
                                val excessX = targetSX - clampedSX
                                if (excessX != 0f) rawOverX += excessX

                                // Y axis: bounce or scroll
                                var remDy = -delta.y
                                if (rawOverY != 0f) {
                                    val pullBack = (rawOverY > 0f && remDy < 0f) || (rawOverY < 0f && remDy > 0f)
                                    if (pullBack) {
                                        if (abs(remDy) >= abs(rawOverY)) {
                                            remDy += rawOverY
                                            rawOverY = 0f
                                        } else {
                                            rawOverY += remDy
                                            remDy = 0f
                                        }
                                    }
                                }
                                val targetSY = singleScrollY.value + remDy
                                val clampedSY = targetSY.coerceIn(0f, singleMaxScrollY)
                                val excessY = targetSY - clampedSY
                                if (excessY != 0f) rawOverY += excessY

                                coroutineScope.launch {
                                    singleScrollX.snapTo(clampedSX)
                                    singleScrollY.snapTo(clampedSY)
                                    singleBounceX.snapTo(-PdfGestureMath.rubberBandOffset(rawOverX, viewportWPx))
                                    singleBounceY.snapTo(-PdfGestureMath.rubberBandOffset(rawOverY, viewportHPx))
                                }
                            }
                        }

                        if (dragging) {
                            val swipeDelta = prevPos - down.position
                            val canHorizontalPageSwipe = currentOneFingerSwipeGesture &&
                                down.type == PointerType.Touch &&
                                (singleMaxScrollX <= 2f || abs(rawOverX) > 28f) &&
                                abs(swipeDelta.x) >= with(density) { 56.dp.toPx() } &&
                                abs(swipeDelta.x) > abs(swipeDelta.y) * 1.25f
                            if (canHorizontalPageSwipe) {
                                if (swipeDelta.x < 0f) currentFlipNext?.invoke() else currentFlipPrev?.invoke()
                            }
                            val vel = velocityTracker.calculateVelocity()
                            coroutineScope.launch {
                                if (rawOverX != 0f) {
                                    singleBounceX.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 360f))
                                } else if (abs(vel.x) > 80f && singleMaxScrollX > 0f) {
                                    var lastV = singleScrollX.value
                                    var bounced = false
                                    AnimationState(
                                        initialValue = singleScrollX.value,
                                        initialVelocity = -vel.x
                                    ).animateDecay(decaySpec) {
                                        val clamped = value.coerceIn(0f, singleMaxScrollX)
                                        launch { singleScrollX.snapTo(clamped) }
                                        if (!bounced && (value < 0f || value > singleMaxScrollX) && abs(velocity) > 120f) {
                                            bounced = true
                                            val imp = (velocity * 0.04f).coerceIn(-90f, 90f)
                                            launch {
                                                singleBounceX.animateTo(-PdfGestureMath.rubberBandOffset(imp, viewportWPx), tween(80))
                                                singleBounceX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 360f))
                                            }
                                            cancelAnimation()
                                        }
                                        lastV = clamped
                                    }
                                    singleScrollX.snapTo(lastV)
                                }
                            }
                            coroutineScope.launch {
                                if (rawOverY != 0f) {
                                    singleBounceY.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 360f))
                                } else if (abs(vel.y) > 80f) {
                                    var lastV = singleScrollY.value
                                    var bounced = false
                                    AnimationState(
                                        initialValue = singleScrollY.value,
                                        initialVelocity = -vel.y
                                    ).animateDecay(decaySpec) {
                                        val clamped = value.coerceIn(0f, singleMaxScrollY)
                                        launch { singleScrollY.snapTo(clamped) }
                                        if (!bounced && (value < 0f || value > singleMaxScrollY) && abs(velocity) > 120f) {
                                            bounced = true
                                            val imp = (velocity * 0.045f).coerceIn(-110f, 110f)
                                            launch {
                                                singleBounceY.animateTo(-PdfGestureMath.rubberBandOffset(imp, viewportHPx), tween(85))
                                                singleBounceY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 360f))
                                            }
                                            cancelAnimation()
                                        }
                                        lastV = clamped
                                    }
                                    singleScrollY.snapTo(lastV)
                                }
                            }
                        }
                    }
                }
            } else {
                Modifier
            }

            val singlePageDoubleTapModifier = if (!embeddedInScrollFeed && panEnabled && (onZoomChange != null || onStageSingleTap != null)) {
                Modifier.pointerInput(documentKey, viewportWPx, viewportHPx, stageWPxExpected, stageHPxExpected, onZoomChange, onStageSingleTap) {
                    detectTapGestures(
                        onTap = if (onStageSingleTap != null) {
                            { onStageSingleTap.invoke() }
                        } else null,
                        onDoubleTap = if (onZoomChange != null) {
                            { tapPos ->
                                val nextZ = PdfGestureMath.nextDoubleTapZoom(currentZoom)
                                val (targetSX, targetSY) = PdfGestureMath.computeDoubleTapScroll(
                                    viewportW = viewportWPx,
                                    viewportH = viewportHPx,
                                    oldStageW = stageWPxExpected,
                                    oldStageH = stageHPxExpected,
                                    oldScrollX = singleScrollX.value,
                                    oldScrollY = singleScrollY.value,
                                    tapViewportX = tapPos.x,
                                    tapViewportY = tapPos.y,
                                    oldZoom = currentZoom,
                                    newZoom = nextZ
                                )
                                coroutineScope.launch {
                                    singleIsPinching = true
                                    val rel = if (currentZoom > 1e-4f) nextZ / currentZoom else 1f
                                    val endFocal = PdfGestureMath.stepFocalPinch(
                                        current = PdfGestureMath.FocalTransform(1f, 0f, 0f),
                                        centroidX = tapPos.x,
                                        centroidY = tapPos.y,
                                        zoomChange = rel,
                                        panX = 0f,
                                        panY = 0f,
                                        minRelScale = 0.1f,
                                        maxRelScale = 10f
                                    )
                                    val progress = Animatable(0f)
                                    progress.animateTo(1f, tween(durationMillis = 200)) {
                                        val t = value
                                        singleVisualPinch = PdfGestureMath.FocalTransform(
                                            scale = 1f + (endFocal.scale - 1f) * t,
                                            tx = endFocal.tx * t,
                                            ty = endFocal.ty * t
                                        )
                                    }
                                    singleScrollX.snapTo(targetSX)
                                    singleScrollY.snapTo(targetSY)
                                    singleVisualPinch = PdfGestureMath.FocalTransform()
                                    singleIsPinching = false
                                    onZoomChange.invoke(nextZ)
                                }
                            }
                        } else null
                    )
                }
            } else {
                Modifier
            }

            val penTouchSwipeModifier = if (!embeddedInScrollFeed && !panEnabled && effectiveTool == StudioTool.INK && oneFingerSwipePen && (onFlipPrevPage != null || onFlipNextPage != null)) {
                Modifier.pointerInput(documentKey, oneFingerSwipePen) {
                    val minSwipePx = with(density) { 56.dp.toPx() }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.type != PointerType.Touch) return@awaitEachGesture
                        var lastPos = down.position
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.changes.count { it.pressed } >= 2) return@awaitEachGesture
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            lastPos = ch.position
                            if (!ch.pressed) break
                        }
                        val dx = lastPos.x - down.position.x
                        val dy = lastPos.y - down.position.y
                        if (abs(dx) >= minSwipePx && abs(dx) > abs(dy) * 1.25f) {
                            if (dx < 0f) currentFlipNext?.invoke() else currentFlipPrev?.invoke()
                        }
                    }
                }
            } else {
                Modifier
            }

            val outerStageContainerModifier = if (embeddedInScrollFeed) {
                if (scrollingDirectionVertical) {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(hScroll, enabled = panEnabled && effectiveZoom > 1.02f)
                        .padding(vertical = 6.dp, horizontal = 8.dp)
                } else {
                    Modifier
                        .wrapContentWidth()
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                }
            } else {
                Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .then(singlePagePinchModifier)
                    .then(singlePagePanBounceModifier)
                    .then(penTouchSwipeModifier)
                    .then(singlePageDoubleTapModifier)
                    .graphicsLayer {
                        if (singleIsPinching) {
                            scaleX = singleVisualPinch.scale
                            scaleY = singleVisualPinch.scale
                            transformOrigin = TransformOrigin(0f, 0f)
                            translationX = singleVisualPinch.tx
                            translationY = singleVisualPinch.ty
                        }
                    }
            }

            Box(modifier = outerStageContainerModifier) {
                val contentTranslateModifier = if (!embeddedInScrollFeed) {
                    val centerOffsetX = ((viewportWPx - (stageWPxExpected + padPx * 2f)) * 0.5f).coerceAtLeast(0f)
                    Modifier
                        .graphicsLayer {
                            translationX = centerOffsetX - singleScrollX.value + singleBounceX.value
                            translationY = -singleScrollY.value + singleBounceY.value
                        }
                        .padding(8.dp)
                } else {
                    Modifier.fillMaxWidth()
                }

            Column(
                modifier = contentTranslateModifier,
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
                        .pdfTextSelection(
                            state = textSelection,
                            file = textSelectionFile.takeIf { panEnabled && behavior.annotationsEditable },
                            pageNumber = textSelectionPage,
                            toCanonical = ::unrotPt
                        )
                        .then(
                            if (embeddedInScrollFeed && panEnabled && (onDoubleTapZoomAt != null || onZoomChange != null || onStageSingleTap != null)) {
                                Modifier.pointerInput(documentKey, onDoubleTapZoomAt, onZoomChange, onStageSingleTap) {
                                    detectTapGestures(
                                        onTap = {
                                            selectedCanvasObjId = null
                                            editingTextBoxId = null
                                            onStageSingleTap?.invoke()
                                        },
                                        onDoubleTap = if (onDoubleTapZoomAt != null || onZoomChange != null) {
                                            { tapPos ->
                                                val nextZ = PdfGestureMath.nextDoubleTapZoom(currentZoom)
                                                if (onDoubleTapZoomAt != null) {
                                                    onDoubleTapZoomAt.invoke(nextZ, tapPos)
                                                } else {
                                                    onZoomChange?.invoke(nextZ)
                                                }
                                            }
                                        } else null
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                        .pointerInput(panEnabled, normRot, behavior.annotationsEditable, oneFingerSwipePen) {
                            if (panEnabled || !currentAnnotationsEditable) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (currentEvent.changes.count { it.pressed } >= 2) {
                                    return@awaitEachGesture
                                }
                                // When "One Finger Swipe (Pen)" is enabled, allow 1-finger touch to scroll/swipe without drawing ink.
                                if (currentTool == StudioTool.INK && currentOneFingerSwipePen && down.type == PointerType.Touch) {
                                    return@awaitEachGesture
                                }
                                down.consume()
                                val w = size.width.coerceAtLeast(1).toFloat()
                                val h = size.height.coerceAtLeast(1).toFloat()
                                fun normCanonical(pos: Offset): NormalizedPoint =
                                    unrotPt(NormalizedPoint(clamp01(pos.x / w), clamp01(pos.y / h)))

                                val startPt = normCanonical(down.position)
                                val tool = currentTool
                                selectedCanvasObjId = null
                                editingTextBoxId = null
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
                                var workingPayload = currentPayload
                                var workingMasks = currentMasks
                                var didEraseAny = false
                                var activeGlowId: String? = null
                                var abortedByMultiTouch = false
                                var heldStraightActive = false
                                var holdAnchorPt = startPt
                                var holdJob: Job? = null
                                val draggingExistingLasso = tool == StudioTool.LASSO &&
                                    !currentLassoSel.isEmpty &&
                                    currentLassoSel.bounds != null &&
                                    pointNearRect(startPt, currentLassoSel.bounds!!, 0.015f)

                                if (tool == StudioTool.GLOW_PEN) {
                                    val nowMs = System.currentTimeMillis()
                                    val gCfg = currentGlowCfg
                                    val gId = makeAnnoId("glow")
                                    activeGlowId = gId
                                    val stroke = PdfGlowTrailStroke(
                                        id = gId,
                                        colorHex = gCfg.colorHex,
                                        strokeWidthNorm = gCfg.strokeWidthNorm,
                                        points = listOf(PdfGlowTrailPoint(startPt.x, startPt.y, nowMs))
                                    )
                                    glowTrails = glowTrails + stroke
                                    glowFrameNowMs = nowMs
                                } else if (tool == StudioTool.ERASER) {
                                    eraserCursorPt = startPt
                                    performEraseAt(startPt, workingPayload, workingMasks)?.let { (np, nm) ->
                                        workingPayload = np
                                        workingMasks = nm
                                        didEraseAny = true
                                        // [DEPRECATED 2026-12-12] Reason: Batch eraser drag edits into preview state and commit one Undo snapshot on pointer release. Restore if: immediate per-dot Undo commits are wanted.
                                        // onMutatePage(np, nm)
                                        eraserPreviewState = np to nm
                                    }
                                } else if (tool == StudioTool.INK ||
                                    (tool == StudioTool.HIGHLIGHT && currentHighlightKind == HighlightKind.FREEHAND) ||
                                    (tool == StudioTool.SHAPE_BOX && currentShapeKind == ShapeKind.AUTO) ||
                                    (tool == StudioTool.LASSO && !draggingExistingLasso)
                                ) {
                                    if (tool == StudioTool.LASSO && !currentLassoSel.isEmpty) {
                                        lassoSelection = PdfLassoSelectionSet()
                                        currentLassoCallback?.invoke(false)
                                    }
                                    livePoints = pts.toList()
                                    if (tool == StudioTool.SHAPE_BOX) {
                                        dragStart = startPt
                                        dragCurrent = startPt
                                    }
                                } else if (tool == StudioTool.HIGHLIGHT || tool == StudioTool.SHAPE_BOX || tool == StudioTool.MASK_TAPE || tool == StudioTool.TEXT_BOX) {
                                    dragStart = startPt
                                    dragCurrent = startPt
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.changes.count { it.pressed } >= 2) {
                                            abortedByMultiTouch = true
                                            livePoints = emptyList()
                                            dragStart = null
                                            dragCurrent = null
                                            lassoDragOffset = NormalizedPoint(0f, 0f)
                                            if (activeGlowId != null) {
                                                glowTrails = glowTrails.filterNot { it.id == activeGlowId }
                                                activeGlowId = null
                                            }
                                            break
                                        }
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        change.consume()
                                        val curPt = normCanonical(change.position)
                                        lastPt = curPt
                                        when (tool) {
                                            StudioTool.GLOW_PEN -> {
                                                val sid = activeGlowId
                                                if (sid != null) {
                                                    val nowMs = System.currentTimeMillis()
                                                    glowTrails = glowTrails.map { trail ->
                                                        if (trail.id != sid) {
                                                            trail
                                                        } else {
                                                            val lastG = trail.points.lastOrNull()
                                                            if (lastG == null ||
                                                                hypot(curPt.x - lastG.x, curPt.y - lastG.y) >= 0.003f ||
                                                                nowMs - lastG.timeMs >= 45L
                                                            ) {
                                                                trail.copy(points = trail.points + PdfGlowTrailPoint(curPt.x, curPt.y, nowMs))
                                                            } else {
                                                                trail
                                                            }
                                                        }
                                                    }
                                                    glowFrameNowMs = nowMs
                                                }
                                            }
                                            StudioTool.ERASER -> {
                                                eraserCursorPt = curPt
                                                performEraseAt(curPt, workingPayload, workingMasks)?.let { (np, nm) ->
                                                    workingPayload = np
                                                    workingMasks = nm
                                                    didEraseAny = true
                                                    eraserPreviewState = np to nm
                                                }
                                            }
                                            StudioTool.INK, StudioTool.HIGHLIGHT -> {
                                                if (tool == StudioTool.INK || currentHighlightKind == HighlightKind.FREEHAND) {
                                                    if (tool == StudioTool.INK &&
                                                        currentPenPreset?.straightLineEnabled != true &&
                                                        currentTouchAndHoldInPenMode &&
                                                        !heldStraightActive
                                                    ) {
                                                        if (hypot(curPt.x - holdAnchorPt.x, curPt.y - holdAnchorPt.y) > 0.009f || holdJob == null) {
                                                            holdAnchorPt = curPt
                                                            holdJob?.cancel()
                                                            holdJob = coroutineScope.launch {
                                                                delay(420L)
                                                                if (!heldStraightActive && pts.size >= 2 && hypot(lastPt.x - startPt.x, lastPt.y - startPt.y) >= 0.025f) {
                                                                    heldStraightActive = true
                                                                    val snapped = PdfStudioCanvasMath.snapEndpointAngle(
                                                                        pts.first(),
                                                                        lastPt,
                                                                        currentStraightAngle
                                                                    )
                                                                    livePoints = listOf(pts.first(), snapped)
                                                                }
                                                            }
                                                        }
                                                    }
                                                    val prev = pts.lastOrNull()
                                                    if (prev == null || hypot(curPt.x - prev.x, curPt.y - prev.y) >= 0.0035f) {
                                                        pts.add(curPt)
                                                        val pSample = change.pressure.let { if (it.isNaN() || it <= 0f) 0.5f else it.coerceIn(0f, 1f) }
                                                        pressures.add(pSample)
                                                        val prevTs = timestamps.lastOrNull() ?: 0L
                                                        timestamps.add(maxOf(prevTs, change.uptimeMillis.coerceAtLeast(0L)))
                                                        val isStraight = tool == StudioTool.INK && (currentPenPreset?.straightLineEnabled == true || heldStraightActive)
                                                        livePoints = if (isStraight && pts.size >= 2) {
                                                            val snappedEnd = PdfStudioCanvasMath.snapEndpointAngle(pts.first(), pts.last(), currentStraightAngle)
                                                            listOf(pts.first(), snappedEnd)
                                                        } else {
                                                            pts.toList()
                                                        }
                                                    } else if (heldStraightActive && pts.size >= 2) {
                                                        val snappedEnd = PdfStudioCanvasMath.snapEndpointAngle(pts.first(), curPt, currentStraightAngle)
                                                        livePoints = listOf(pts.first(), snappedEnd)
                                                    }
                                                } else {
                                                    dragCurrent = curPt
                                                }
                                            }
                                            StudioTool.SHAPE_BOX -> {
                                                val correctedCur = if (currentShapeKind in listOf(ShapeKind.STRAIGHT_LINE, ShapeKind.ARROW, ShapeKind.UNDERLINE)) {
                                                    PdfStudioCanvasMath.snapEndpointAngle(startPt, curPt, currentStraightAngle)
                                                } else {
                                                    curPt
                                                }
                                                dragCurrent = correctedCur
                                                if (currentShapeKind == ShapeKind.AUTO) {
                                                    val prev = pts.lastOrNull()
                                                    if (prev == null || hypot(curPt.x - prev.x, curPt.y - prev.y) >= 0.004f) {
                                                        pts.add(curPt)
                                                        livePoints = pts.toList()
                                                    }
                                                }
                                            }
                                            StudioTool.LASSO -> {
                                                if (draggingExistingLasso) {
                                                    lassoDragOffset = NormalizedPoint(curPt.x - startPt.x, curPt.y - startPt.y)
                                                } else {
                                                    val prev = pts.lastOrNull()
                                                    if (prev == null || hypot(curPt.x - prev.x, curPt.y - prev.y) >= 0.004f) {
                                                        pts.add(curPt)
                                                        livePoints = pts.toList()
                                                    }
                                                }
                                            }
                                            StudioTool.MASK_TAPE, StudioTool.TEXT_BOX -> {
                                                dragCurrent = curPt
                                            }
                                            else -> Unit
                                        }
                                    }
                                } finally {
                                    holdJob?.cancel()
                                    eraserCursorPt = null
                                    if (tool == StudioTool.ERASER) {
                                        eraserPreviewState = null
                                    }
                                }

                                if (abortedByMultiTouch) return@awaitEachGesture

                                when (tool) {
                                    StudioTool.GLOW_PEN -> Unit
                                    StudioTool.ERASER -> {
                                        if (didEraseAny) {
                                            onMutatePage(workingPayload, workingMasks)
                                            if (currentEraserCfg.autoDeselect) {
                                                currentAutoDeselect?.invoke()
                                            }
                                        }
                                    }
                                    StudioTool.TEXT_NOTE -> {
                                        if (hypot(lastPt.x - startPt.x, lastPt.y - startPt.y) <= 0.03f) {
                                            editingNoteId = null
                                            noteDraftText = ""
                                            pendingNotePos = startPt
                                        }
                                    }
                                    StudioTool.STICKER -> {
                                        if (hypot(lastPt.x - startPt.x, lastPt.y - startPt.y) <= 0.03f) {
                                            val stickerObj = CanvasObjectAnnotation(
                                                id = makeAnnoId("stk"),
                                                kind = CanvasObjectKind.STICKER,
                                                rect = NormalizedRect(
                                                    x = clamp01(startPt.x).coerceAtMost(0.84f),
                                                    y = clamp01(startPt.y).coerceAtMost(0.92f),
                                                    width = 0.14f,
                                                    height = 0.055f
                                                ),
                                                colorHex = currentColor,
                                                assetRef = currentSticker
                                            )
                                            onMutatePage(
                                                currentPayload.copy(canvasObjects = currentPayload.canvasObjects + stickerObj),
                                                currentMasks
                                            )
                                        }
                                    }
                                    StudioTool.TEXT_BOX -> {
                                        val s = dragStart
                                        val e = dragCurrent
                                        dragStart = null
                                        dragCurrent = null
                                        val rect = if (s != null && e != null && hypot(e.x - s.x, e.y - s.y) >= 0.025f) {
                                            rectFromNormPoints(s, e)
                                        } else {
                                            NormalizedRect(
                                                x = clamp01(startPt.x).coerceAtMost(0.70f),
                                                y = clamp01(startPt.y).coerceAtMost(0.86f),
                                                width = 0.28f,
                                                height = 0.09f
                                            )
                                        }
                                        val created = CanvasObjectAnnotation(
                                            id = makeAnnoId("tb"),
                                            kind = CanvasObjectKind.TEXT_BOX,
                                            rect = rect,
                                            colorHex = currentColor,
                                            fillColorHex = "#FFFFFF",
                                            text = ""
                                        )
                                        onMutatePage(
                                            currentPayload.copy(canvasObjects = currentPayload.canvasObjects + created),
                                            currentMasks
                                        )
                                        selectedCanvasObjId = created.id
                                        editingTextBoxId = created.id
                                    }
                                    StudioTool.LASSO -> {
                                        if (draggingExistingLasso) {
                                            val dx = lassoDragOffset.x
                                            val dy = lassoDragOffset.y
                                            lassoDragOffset = NormalizedPoint(0f, 0f)
                                            if (hypot(dx, dy) >= 0.005f) {
                                                val (np, nm) = PdfLassoOperations.translateSelection(currentPayload, currentMasks, currentLassoSel, dx, dy)
                                                onMutatePage(np, nm)
                                                val newBounds = PdfLassoOperations.computeSelectionBounds(
                                                    np, nm,
                                                    currentLassoSel.inkIds, currentLassoSel.highlightIds,
                                                    currentLassoSel.shapeIds, currentLassoSel.noteIds,
                                                    currentLassoSel.canvasObjectIds, currentLassoSel.maskIds
                                                )
                                                lassoSelection = currentLassoSel.copy(bounds = newBounds)
                                            }
                                        } else {
                                            val poly = pts.toList()
                                            livePoints = emptyList()
                                            val sel = PdfLassoOperations.computeSelection(poly, currentPayload, currentMasks)
                                            lassoSelection = sel
                                            currentLassoCallback?.invoke(!sel.isEmpty)
                                        }
                                    }
                                    StudioTool.INK -> {
                                        val rawPts = pts.toList()
                                        livePoints = emptyList()
                                        if (rawPts.isNotEmpty()) {
                                            val preset = currentPenPreset
                                            val straightEnabled = (preset?.straightLineEnabled == true) || heldStraightActive
                                            if (!straightEnabled && currentEraserGestureInPenMode && PdfStudioCanvasMath.isScribbleEraseGesture(rawPts)) {
                                                var scribblePayload = currentPayload
                                                var scribbleMasks = currentMasks
                                                var erasedAny = false
                                                rawPts.forEachIndexed { idx, samplePt ->
                                                    if (idx % 2 == 0 || idx == rawPts.lastIndex) {
                                                        performEraseAt(samplePt, scribblePayload, scribbleMasks)?.let { (np, nm) ->
                                                            scribblePayload = np
                                                            scribbleMasks = nm
                                                            erasedAny = true
                                                        }
                                                    }
                                                }
                                                if (erasedAny) {
                                                    onMutatePage(scribblePayload, scribbleMasks)
                                                    return@awaitEachGesture
                                                }
                                            }
                                            val finalPts = if (straightEnabled && rawPts.size >= 2) {
                                                val snappedEnd = PdfStudioCanvasMath.snapEndpointAngle(rawPts.first(), lastPt, currentStraightAngle)
                                                listOf(rawPts.first(), snappedEnd)
                                            } else if (straightEnabled) {
                                                PdfStudioCanvasMath.snapToStraightLine(rawPts)
                                            } else {
                                                rawPts
                                            }
                                            val effectiveInkWidth = if (currentFinerPen) {
                                                (currentStrokeNorm * 0.62f).coerceAtLeast(0.001f)
                                            } else {
                                                currentStrokeNorm
                                            }
                                            val hasVariedPressure = pressures.any { kotlin.math.abs(it - 0.5f) > 0.02f }
                                            val applyPressure = currentUseStylusPressure &&
                                                !straightEnabled &&
                                                (preset?.family == PenFamily.FOUNTAIN || hasVariedPressure)
                                            val stroke = InkStrokeAnnotation(
                                                id = makeAnnoId("ink"),
                                                colorHex = currentColor,
                                                strokeWidthNorm = effectiveInkWidth,
                                                points = finalPts,
                                                penFamily = preset?.family?.mappedInkPenFamily() ?: InkPenFamily.BALLPOINT,
                                                opacity = preset?.opacity?.coerceIn(0.05f, 1.0f) ?: 1.0f,
                                                lineStyle = preset?.lineStyle ?: AnnotationLineStyle.SOLID,
                                                inputSource = inputSource,
                                                pressureSensitivityEnabled = applyPressure,
                                                straightLineEnabled = straightEnabled,
                                                pressures = if (applyPressure) pressures.toList() else emptyList(),
                                                timestampsMs = if (straightEnabled) emptyList() else timestamps.toList()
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
                                                    opacity = PDF_HIGHLIGHT_OPACITY,
                                                    points = finalPts,
                                                    strokeWidthNorm = highlightStrokeWidthNorm(currentStrokeNorm)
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
                                        val freePts = pts.toList()
                                        dragStart = null
                                        dragCurrent = null
                                        livePoints = emptyList()
                                        val shCfg = currentShapeCfg
                                        if (currentShapeKind == ShapeKind.AUTO && freePts.size >= 2) {
                                            val diagCheck = rectFromNormPoints(
                                                NormalizedPoint(freePts.minOf { it.x }, freePts.minOf { it.y }),
                                                NormalizedPoint(freePts.maxOf { it.x }, freePts.maxOf { it.y })
                                            )
                                            if (hypot(diagCheck.width, diagCheck.height) >= 0.015f) {
                                                val rec = PdfStudioCanvasMath.recognizeAutoShape(freePts)
                                                val sh = ShapeBoxAnnotation(
                                                    id = makeAnnoId("sh"),
                                                    shape = rec.shapeKind,
                                                    rect = rec.rect,
                                                    start = rec.start,
                                                    end = rec.end,
                                                    colorHex = currentColor,
                                                    strokeWidthNorm = currentStrokeNorm,
                                                    fillColorHex = shCfg.fillColorHex,
                                                    opacity = shCfg.opacity,
                                                    lineStyle = shCfg.lineStyle,
                                                    points = listOfNotNull(rec.controlPoint)
                                                )
                                                onMutatePage(
                                                    currentPayload.copy(shapes = currentPayload.shapes + sh),
                                                    currentMasks
                                                )
                                            }
                                        } else if (s != null && e != null && hypot(e.x - s.x, e.y - s.y) >= 0.012f) {
                                            val curvePoints = if (currentShapeKind == ShapeKind.CURVE_LINE) {
                                                listOf(
                                                    NormalizedPoint(
                                                        x = ((s.x + e.x) * 0.5f).coerceIn(0f, 1f),
                                                        y = (min(s.y, e.y) - kotlin.math.abs(e.x - s.x) * 0.25f).coerceIn(0f, 1f)
                                                    )
                                                )
                                            } else {
                                                emptyList()
                                            }
                                            val sh = ShapeBoxAnnotation(
                                                id = makeAnnoId("sh"),
                                                shape = currentShapeKind,
                                                rect = rectFromNormPoints(s, e),
                                                start = s,
                                                end = e,
                                                colorHex = currentColor,
                                                strokeWidthNorm = currentStrokeNorm,
                                                fillColorHex = shCfg.fillColorHex,
                                                opacity = shCfg.opacity,
                                                lineStyle = shCfg.lineStyle,
                                                points = curvePoints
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
                                                    colorHex = currentColor.ifBlank { "#0F172A" },
                                                    isRevealed = false
                                                )
                                                onMutatePage(currentPayload, currentMasks + box)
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

                    val renderPayload = eraserPreviewState?.first ?: payload
                    val renderMasks = eraserPreviewState?.second ?: masks

                    // 2. Non-destructive vector annotations + live stroke preview (display-rotated coordinates)
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height

                        if (vis.highlights) {
                            // Highlights are composited as a UNION per colour/opacity group: all strokes of a group
                            // are drawn opaque into one layer and the group alpha is applied once, so repeated
                            // passes over the same text never darken. The live stroke joins the same layer, so
                            // lifting the pen does not change its appearance (no flick).
                            val liveHl = if (
                                activeTool == StudioTool.HIGHLIGHT &&
                                currentHighlightKind == HighlightKind.FREEHAND &&
                                livePoints.isNotEmpty()
                            ) {
                                HighlightAnnotation(
                                    id = "live_hl",
                                    kind = HighlightKind.FREEHAND,
                                    colorHex = activeColorHex,
                                    opacity = PDF_HIGHLIGHT_OPACITY,
                                    points = livePoints.toList(),
                                    strokeWidthNorm = highlightStrokeWidthNorm(strokeWidthNorm)
                                )
                            } else null
                            val allHighlights = if (liveHl != null) renderPayload.highlights + liveHl else renderPayload.highlights
                            allHighlights
                                .groupBy { it.colorHex.lowercase() to it.opacity.coerceIn(0.1f, 0.7f) }
                                .forEach { (key, group) ->
                                    val groupColor = parsePdfStudioHexColor(group.first().colorHex, Color(0xFFFACC15))
                                        .copy(alpha = 1f)
                                    drawIntoCanvas { canvas ->
                                        val layerPaint = Paint().apply { alpha = key.second }
                                        canvas.saveLayer(Rect(0f, 0f, size.width, size.height), layerPaint)
                                        group.forEach { hl ->
                                            if (hl.kind == HighlightKind.BOX && hl.rect != null) {
                                                val dr = rotateRectForDisplay(hl.rect, normRot)
                                                drawRect(
                                                    color = groupColor,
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
                                                    color = groupColor,
                                                    style = Stroke(
                                                        width = (hl.strokeWidthNorm * w).coerceAtLeast(10f),
                                                        cap = StrokeCap.Round,
                                                        join = StrokeJoin.Round
                                                    )
                                                )
                                            }
                                        }
                                        canvas.restore()
                                    }
                                }
                            renderPayload.textMarkups.forEach { tm ->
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
                                            val solid = tm.opacity >= 1f
                                            val lightPaper = paperBg.luminance() > 0.5f
                                            drawRect(
                                                color = if (solid && !lightPaper) c.copy(alpha = 0.4f) else c,
                                                topLeft = Offset(x1, y1),
                                                size = Size(x2 - x1, y2 - y1),
                                                blendMode = if (solid && lightPaper) androidx.compose.ui.graphics.BlendMode.Darken
                                                    else androidx.compose.ui.graphics.BlendMode.SrcOver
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
                            renderPayload.inkStrokes.forEach { st ->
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
                            renderPayload.shapes.forEach { sh ->
                                val c = parsePdfStudioHexColor(sh.colorHex, Color(0xFF0284C7))
                                val sw = (sh.strokeWidthNorm * w).coerceAtLeast(3f)
                                val dr = rotateRectForDisplay(sh.rect, normRot)
                                val dStart = sh.start?.let { StudyDocumentGeometry.rotateNormPoint(it, normRot) }
                                val dEnd = sh.end?.let { StudyDocumentGeometry.rotateNormPoint(it, normRot) }
                                val dPoints = sh.points.map { StudyDocumentGeometry.rotateNormPoint(it, normRot) }
                                drawShapeBox(
                                    sh.copy(rect = dr, start = dStart, end = dEnd, points = dPoints),
                                    c,
                                    sw,
                                    w,
                                    h
                                )
                            }
                        }

                        // Live drag previews while drawing
                        if (livePoints.isNotEmpty() && !(activeTool == StudioTool.HIGHLIGHT && currentHighlightKind == HighlightKind.FREEHAND)) {
                            val c = parsePdfStudioHexColor(activeColorHex, colors.teal)
                            val isHl = activeTool == StudioTool.HIGHLIGHT
                            val isLasso = activeTool == StudioTool.LASSO
                            val isAutoShape = activeTool == StudioTool.SHAPE_BOX && shapeVariant == ShapeKind.AUTO
                            val inkW = if (finerPenThickness) (strokeWidthNorm * 0.62f).coerceAtLeast(0.001f) else strokeWidthNorm
                            val sw = when {
                                isHl -> (strokeWidthNorm * 4.5f * w).coerceAtLeast(12f)
                                isLasso -> 3.2f
                                activeTool == StudioTool.INK -> (inkW * w).coerceAtLeast(1.8f)
                                else -> (strokeWidthNorm * w).coerceAtLeast(2.5f)
                            }
                            val livePe = when {
                                isLasso || isAutoShape -> PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                                activeTool == StudioTool.INK && activePenPreset?.lineStyle == AnnotationLineStyle.DASHED ->
                                    PathEffect.dashPathEffect(floatArrayOf(sw * 3.5f, sw * 2.2f), 0f)
                                activeTool == StudioTool.INK && activePenPreset?.lineStyle == AnnotationLineStyle.DOTTED ->
                                    PathEffect.dashPathEffect(floatArrayOf(sw, sw * 2f), 0f)
                                else -> null
                            }
                            val path = Path()
                            livePoints.forEachIndexed { i, rawPt ->
                                val pt = StudyDocumentGeometry.rotateNormPoint(rawPt, normRot)
                                if (i == 0) path.moveTo(pt.x * w, pt.y * h)
                                else path.lineTo(pt.x * w, pt.y * h)
                            }
                            drawPath(
                                path = path,
                                color = when {
                                    isLasso -> Color(0xFFFFC244)
                                    isHl -> c.copy(alpha = 0.36f)
                                    else -> c.copy(alpha = activePenPreset?.opacity?.coerceIn(0.05f, 1f) ?: 1f)
                                },
                                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = livePe)
                            )
                        }

                        eraserCursorPt?.let { ept ->
                            val dp = StudyDocumentGeometry.rotateNormPoint(ept, normRot)
                            val radPx = (eraserConfig.strokeWidthNorm.coerceIn(0.008f, 0.08f) * 0.65f) * w
                            drawCircle(
                                color = Color(0xFFFFC244),
                                radius = radPx.coerceAtLeast(10f),
                                center = Offset(dp.x * w, dp.y * h),
                                style = Stroke(width = 2.4f)
                            )
                        }

                        lassoSelection.bounds?.let { b ->
                            val shifted = NormalizedRect(
                                x = (b.x + lassoDragOffset.x).coerceIn(0f, 1f),
                                y = (b.y + lassoDragOffset.y).coerceIn(0f, 1f),
                                width = b.width,
                                height = b.height
                            )
                            val dr = rotateRectForDisplay(shifted, normRot)
                            drawRect(
                                color = Color(0x18FFC244),
                                topLeft = Offset(dr.x * w, dr.y * h),
                                size = Size(dr.width * w, dr.height * h)
                            )
                            drawRect(
                                color = Color(0xFFFFC244),
                                topLeft = Offset(dr.x * w, dr.y * h),
                                size = Size(dr.width * w, dr.height * h),
                                style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f))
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
                                    if (shapeVariant != ShapeKind.AUTO) {
                                        val previewCurvePoints = if (shapeVariant == ShapeKind.CURVE_LINE) {
                                            val rawCtrl = NormalizedPoint(
                                                x = ((ds.x + dc.x) * 0.5f).coerceIn(0f, 1f),
                                                y = (min(ds.y, dc.y) - kotlin.math.abs(dc.x - ds.x) * 0.25f).coerceIn(0f, 1f)
                                            )
                                            listOf(StudyDocumentGeometry.rotateNormPoint(rawCtrl, normRot))
                                        } else {
                                            emptyList()
                                        }
                                        val previewShape = ShapeBoxAnnotation(
                                            id = "preview",
                                            shape = shapeVariant,
                                            rect = r,
                                            start = dStart,
                                            end = dEnd,
                                            colorHex = activeColorHex,
                                            strokeWidthNorm = strokeWidthNorm,
                                            fillColorHex = shapeConfig.fillColorHex,
                                            opacity = shapeConfig.opacity,
                                            lineStyle = shapeConfig.lineStyle,
                                            points = previewCurvePoints
                                        )
                                        drawShapeBox(previewShape, c, sw, w, h)
                                    }
                                }
                                StudioTool.MASK_TAPE -> {
                                    val maskClr = parsePdfStudioHexColor(activeColorHex.ifBlank { "#0F172A" }, Color(0xFF0F172A))
                                    drawRect(
                                        color = maskClr.copy(alpha = 0.8f),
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
                                StudioTool.TEXT_BOX -> {
                                    drawRect(
                                        color = Color(0xFFFFC244),
                                        topLeft = Offset(r.x * w, r.y * h),
                                        size = Size(r.width * w, r.height * h),
                                        style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                                    )
                                }
                                else -> Unit
                            }
                        }

                        // [DEPRECATED 2026-12-14] Reason: Moved ephemeral Glow Pen laser trails into a top-most non-interactive Canvas layer after overlays so laser strokes stay visible above all inserted items. Restore if: trails should render beneath inserted items.
                    }

                    val stageW = stagePixelSize.width.coerceAtLeast(1).toFloat()
                    val stageH = stagePixelSize.height.coerceAtLeast(1).toFloat()

                    // 2.5 Interactive PDF internal / external links in PAN_ZOOM mode (gated by Reference Link setting)
                    if (panEnabled && referenceLinkEnabled && pdfLinks.isNotEmpty()) {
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

                    // 3. Interactive Collapsible Yellow Sticky Notes + Stickers + Text Boxes + Images
                    if (vis.textNotes) {
                        renderPayload.textNotes
                            .filter { note -> annotationMarkerEnabled || !note.isMinimized }
                            .forEach { note ->
                            val dPos = dispPt(note.position)
                            val xPx = (dPos.x.coerceIn(0f, 0.85f) * stageW).roundToInt()
                            val yPx = (dPos.y.coerceIn(0f, 0.90f) * stageH).roundToInt()
                            PdfCollapsibleYellowStickyNote(
                                text = note.text,
                                isMinimized = note.isMinimized,
                                xPx = xPx,
                                yPx = yPx,
                                noteId = note.id,
                                interactive = effectiveTool != StudioTool.GLOW_PEN,
                                onOpenEditor = {
                                    if (!currentAnnotationsEditable) return@PdfCollapsibleYellowStickyNote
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
                                onToggleMinimized = {
                                    if (!currentAnnotationsEditable) return@PdfCollapsibleYellowStickyNote
                                    onMutatePage(
                                        payload.copy(
                                            textNotes = payload.textNotes.map {
                                                if (it.id == note.id) it.copy(isMinimized = !it.isMinimized) else it
                                            }
                                        ),
                                        masks
                                    )
                                }
                            )
                        }
                    }

                    // Chunk 4I: compact audio badges on annotations linked to a voice recording.
                    val audioAnnotationLinks = LocalPdfAudioAnnotationLinks.current
                    if (audioAnnotationLinks != null &&
                        audioAnnotationLinks.linkedIds.isNotEmpty() &&
                        behavior.renderAnnotations
                    ) {
                        PdfAudioAnnotationBadges(
                            payload = renderPayload,
                            links = audioAnnotationLinks,
                            stageW = stageW,
                            stageH = stageH,
                            displayPoint = { dispPt(it) }
                        )
                    }

                    if (vis.ink && renderPayload.canvasObjects.isNotEmpty()) {
                        PdfCanvasStickersAndTextBoxesOverlay(
                            canvasObjects = renderPayload.canvasObjects,
                            effectiveTool = effectiveTool,
                            annotationsEditable = currentAnnotationsEditable,
                            normRot = normRot,
                            stageW = stageW,
                            stageH = stageH,
                            density = density,
                            selectedObjectId = selectedCanvasObjId,
                            editingTextBoxId = editingTextBoxId,
                            onSelectObject = { selectedCanvasObjId = it },
                            onStartInlineEditTextBox = { editingTextBoxId = it },
                            onFinishInlineEditTextBox = { targetObj, finalText ->
                                val trimmed = finalText.trim()
                                if (trimmed.isEmpty()) {
                                    onMutatePage(
                                        payload.copy(canvasObjects = payload.canvasObjects.filterNot { it.id == targetObj.id }),
                                        masks
                                    )
                                } else {
                                    onMutatePage(
                                        payload.copy(
                                            canvasObjects = payload.canvasObjects.map {
                                                if (it.id == targetObj.id) it.copy(text = trimmed) else it
                                            }
                                        ),
                                        masks
                                    )
                                }
                                editingTextBoxId = null
                            },
                            onUpdateObject = { updatedObj ->
                                onMutatePage(
                                    payload.copy(
                                        canvasObjects = payload.canvasObjects.map {
                                            if (it.id == updatedObj.id) updatedObj else it
                                        }
                                    ),
                                    masks
                                )
                            },
                            onDeleteObject = { objId ->
                                if (selectedCanvasObjId == objId) selectedCanvasObjId = null
                                if (editingTextBoxId == objId) editingTextBoxId = null
                                onMutatePage(
                                    payload.copy(canvasObjects = payload.canvasObjects.filterNot { it.id == objId }),
                                    masks
                                )
                            },
                            onEditTextBox = { obj ->
                                selectedCanvasObjId = obj.id
                                editingTextBoxId = obj.id
                            }
                        )
                    }

                    // 3.5 Floating Lasso Selection Action Pill
                    if (!lassoSelection.isEmpty && lassoSelection.bounds != null) {
                        val dispBounds = rotateRectForDisplay(lassoSelection.bounds!!, normRot)
                        fun dropSelection() {
                            lassoSelection = PdfLassoSelectionSet()
                            onLassoSelectionChanged?.invoke(false)
                        }
                        fun applyTransform(next: Pair<PageAnnotationsPayload, List<MaskTapeBox>>) {
                            onMutatePage(next.first, next.second)
                            val sel = lassoSelection
                            lassoSelection = sel.copy(
                                bounds = PdfLassoOperations.computeSelectionBounds(
                                    next.first, next.second, sel.inkIds, sel.highlightIds,
                                    sel.shapeIds, sel.noteIds, sel.canvasObjectIds, sel.maskIds
                                )
                            )
                        }
                        PdfSelectionFrame(
                            bounds = dispBounds,
                            stageSize = stagePixelSize,
                            onScale = { factor ->
                                applyTransform(PdfLassoOperations.scaleSelection(payload, masks, lassoSelection, factor))
                            },
                            onRotate = { degrees ->
                                applyTransform(
                                    rotatePdfSelection(
                                        payload, masks, lassoSelection, degrees,
                                        stagePixelSize, normRot
                                    )
                                )
                            }
                        )
                        val selectionContext = androidx.compose.ui.platform.LocalContext.current
                        PdfLassoFloatingActionPill(
                            onCopy = { PdfSelectionClip.copy(selectionContext, payload, lassoSelection) },
                            onCut = {
                                PdfSelectionClip.copy(selectionContext, payload, lassoSelection)
                                val (np, nm) = PdfLassoOperations.deleteSelection(
                                    payload, masks, lassoSelection.copy(maskIds = emptySet())
                                )
                                onMutatePage(np, nm)
                                dropSelection()
                            },
                            onSticker = { PdfSelectionClip.saveSticker(selectionContext, payload, lassoSelection) },
                            onBack = { onMutatePage(reorderPdfSelection(payload, lassoSelection, toFront = false), masks) },
                            onFront = { onMutatePage(reorderPdfSelection(payload, lassoSelection, toFront = true), masks) },
                            selection = lassoSelection,
                            displayBounds = dispBounds,
                            stageW = stageW,
                            stageH = stageH,
                            onDuplicate = {
                                val (np, nm) = PdfLassoOperations.duplicateSelection(payload, masks, lassoSelection, ::makeAnnoId)
                                onMutatePage(np, nm)
                                lassoSelection = PdfLassoSelectionSet()
                                onLassoSelectionChanged?.invoke(false)
                            },
                            onRecolor = { hex ->
                                val np = PdfLassoOperations.recolorSelection(payload, lassoSelection, hex)
                                onMutatePage(np, masks)
                            },
                            onScale = { factor ->
                                val (np, nm) = PdfLassoOperations.scaleSelection(payload, masks, lassoSelection, factor)
                                if (np != payload || nm != masks) {
                                    onMutatePage(np, nm)
                                    lassoSelection = lassoSelection.copy(
                                        bounds = PdfLassoOperations.computeSelectionBounds(
                                            np, nm,
                                            lassoSelection.inkIds, lassoSelection.highlightIds,
                                            lassoSelection.shapeIds, lassoSelection.noteIds,
                                            lassoSelection.canvasObjectIds, lassoSelection.maskIds
                                        )
                                    )
                                }
                            },
                            onStrokeWidth = { factor ->
                                val np = PdfLassoOperations.scaleSelectionStrokeWidth(payload, lassoSelection, factor)
                                if (np != payload) onMutatePage(np, masks)
                            },
                            onDelete = {
                                val (np, nm) = PdfLassoOperations.deleteSelection(payload, masks, lassoSelection)
                                onMutatePage(np, nm)
                                lassoSelection = PdfLassoSelectionSet()
                                onLassoSelectionChanged?.invoke(false)
                            },
                            onClear = {
                                lassoSelection = PdfLassoSelectionSet()
                                onLassoSelectionChanged?.invoke(false)
                            }
                        )
                    }

                    // 4. Interactive Tap-to-Reveal Mask Tape boxes
                    if (vis.masks) {
                        renderMasks.forEach { mask ->
                            val dr = rotateRectForDisplay(mask.rect, normRot)
                            val xPx = (dr.x * stageW).roundToInt()
                            val yPx = (dr.y * stageH).roundToInt()
                            val isTextTape = mask.id.startsWith("texttape_")
                            val boxW = with(density) { (dr.width * stageW).toDp() }.coerceAtLeast(if (isTextTape) 4.dp else 48.dp)
                            val boxH = with(density) { (dr.height * stageH).toDp() }.coerceAtLeast(if (isTextTape) 4.dp else 48.dp)
                            val maskBg = if (mask.isRevealed) {
                                Color(0x180F172A)
                            } else {
                                parsePdfStudioHexColor(mask.colorHex, Color(0xFF0F172A))
                            }
                            val maskModifier = Modifier
                                .offset { IntOffset(xPx, yPx) }
                                .width(boxW)
                                .height(boxH)
                                .testTag("pdf_mask_tape_${mask.id}")
                            val maskBorder = BorderStroke(
                                width = 1.5.dp,
                                color = when {
                                    isTextTape -> parsePdfStudioHexColor(TEXT_TAPE_EDGE, Color.Black)
                                    mask.isRevealed -> Color(0xFF0284C7)
                                    else -> Color(0xFF38BDF8)
                                }
                            )
                            val maskShape = if (isTextTape) TornTapeShape else RoundedCornerShape(4.dp)
                            val maskContent: @Composable () -> Unit = {
                                if (!isTextTape) Box(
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
                            androidx.compose.runtime.CompositionLocalProvider(
                                androidx.compose.material3.LocalMinimumInteractiveComponentSize provides
                                    if (isTextTape) 0.dp else 48.dp
                            ) {
                            if (effectiveTool == StudioTool.GLOW_PEN) {
                                Surface(
                                    shape = maskShape,
                                    color = maskBg,
                                    border = maskBorder,
                                    modifier = maskModifier,
                                    content = maskContent
                                )
                            } else {
                                Surface(
                                    onClick = {
                                        if (!currentAnnotationsEditable) return@Surface
                                        if (effectiveTool == StudioTool.ERASER) {
                                            if (revealedMaskPopup?.id == mask.id) revealedMaskPopup = null
                                            onMutatePage(payload, masks.filter { it.id != mask.id })
                                        } else {
                                            if (!mask.isRevealed && currentMaskPopup) {
                                                revealedMaskPopup = mask
                                            } else if (revealedMaskPopup?.id == mask.id) {
                                                revealedMaskPopup = null
                                            }
                                            onToggleMaskReveal(mask.id)
                                        }
                                    },
                                    shape = maskShape,
                                    color = maskBg,
                                    border = maskBorder,
                                    modifier = maskModifier,
                                    content = maskContent
                                )
                            }
                            }
                        }
                    }

                    // 4.4 Crop margin guide (visual only, takes no touch input)
                    if (LocalCropMarginPreview.current) {
                        PdfStudioCropMarginGuide(Modifier.fillMaxSize())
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
                                .then(
                                    if (effectiveTool != StudioTool.GLOW_PEN) {
                                        Modifier.pointerInput(ruler.heightNorm, stageH) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val nextY = (currentRuler.yNorm + dragAmount.y / stageH).coerceIn(0.02f, 0.90f)
                                                onUpdateReadingRuler(currentRuler.copy(yNorm = nextY))
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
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
                                .then(
                                    if (effectiveTool != StudioTool.GLOW_PEN) {
                                        Modifier.pointerInput(cover.orientation) {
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
                                    } else {
                                        Modifier
                                    }
                                )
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

                    // 6. Top-most Ephemeral Glow Pen Laser Trails (Rendered above all inserted items, non-interactive)
                    if (glowTrails.isNotEmpty()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("pdf_glow_pen_layer")
                        ) {
                            val w = size.width
                            val h = size.height
                            val nowMs = if (glowFrameNowMs > 0L) glowFrameNowMs else System.currentTimeMillis()
                            val fadeMs = glowPenConfig.effectiveFadeMs.toFloat().coerceAtLeast(1f)
                            val layerPaint = Paint()
                            // [DEPRECATED 2026-12-14] Reason: Replaced per-segment StrokeCap.Round splitting (tailStartMs) and smoothstep/stepped easing with one continuous quadratic-Bezier Path, linear fade, and smooth tail-tip translation inside a bounded saveLayer to eliminate dotted joint artifacts. Restore if: per-segment tail alpha gradient without joint dots is implemented via shader.
                            glowTrails.forEach { trail ->
                                val lastAliveMs = trail.points.lastOrNull { nowMs - it.timeMs < fadeMs }?.timeMs
                                    ?: return@forEach
                                val translatedPts = resolveTranslatedGlowPoints(trail, nowMs, fadeMs)
                                if (translatedPts.isEmpty()) return@forEach
                                val trailAlpha = computeGlowTrailLinearAlpha(
                                    lastPointTimeMs = lastAliveMs,
                                    nowMs = nowMs,
                                    fadeMs = fadeMs
                                )
                                if (trailAlpha <= 0.005f) return@forEach
                                val glowColor = parsePdfStudioHexColor(trail.colorHex, Color(0xFFFF2D55))
                                val baseSw = (trail.strokeWidthNorm * w).coerceAtLeast(4f)
                                val screenPts = translatedPts.map { raw ->
                                    val sp = StudyDocumentGeometry.rotateNormPoint(raw, normRot)
                                    Offset(sp.x * w, sp.y * h)
                                }
                                var minX = Float.POSITIVE_INFINITY
                                var minY = Float.POSITIVE_INFINITY
                                var maxX = Float.NEGATIVE_INFINITY
                                var maxY = Float.NEGATIVE_INFINITY
                                screenPts.forEach { pt ->
                                    if (pt.x < minX) minX = pt.x
                                    if (pt.y < minY) minY = pt.y
                                    if (pt.x > maxX) maxX = pt.x
                                    if (pt.y > maxY) maxY = pt.y
                                }
                                val pad = baseSw * 1.8f
                                val layerBounds = Rect(
                                    left = (minX - pad).coerceIn(0f, w),
                                    top = (minY - pad).coerceIn(0f, h),
                                    right = (maxX + pad).coerceIn(0f, w),
                                    bottom = (maxY + pad).coerceIn(0f, h)
                                )
                                drawIntoCanvas { canvas ->
                                    layerPaint.alpha = trailAlpha
                                    canvas.saveLayer(layerBounds, layerPaint)
                                    try {
                                        if (screenPts.size == 1) {
                                            val center = screenPts.first()
                                            if (!reducedMotion) {
                                                drawCircle(
                                                    color = glowColor.copy(alpha = 0.28f),
                                                    radius = baseSw * 1.4f,
                                                    center = center
                                                )
                                            }
                                            drawCircle(
                                                color = glowColor.copy(alpha = 0.62f),
                                                radius = baseSw * 0.75f,
                                                center = center
                                            )
                                            drawCircle(
                                                color = Color.White.copy(alpha = 0.94f),
                                                radius = (baseSw * 0.3f).coerceAtLeast(1.5f),
                                                center = center
                                            )
                                        } else {
                                            val smoothPath = Path().apply {
                                                moveTo(screenPts.first().x, screenPts.first().y)
                                                if (screenPts.size == 2) {
                                                    lineTo(screenPts[1].x, screenPts[1].y)
                                                } else {
                                                    for (i in 1 until screenPts.size - 1) {
                                                        val p = screenPts[i]
                                                        val next = screenPts[i + 1]
                                                        val midX = (p.x + next.x) * 0.5f
                                                        val midY = (p.y + next.y) * 0.5f
                                                        quadraticTo(p.x, p.y, midX, midY)
                                                    }
                                                    lineTo(screenPts.last().x, screenPts.last().y)
                                                }
                                            }
                                            if (!reducedMotion) {
                                                drawPath(
                                                    path = smoothPath,
                                                    color = glowColor.copy(alpha = 0.28f),
                                                    style = Stroke(width = baseSw * 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                                )
                                            }
                                            drawPath(
                                                path = smoothPath,
                                                color = glowColor.copy(alpha = 0.62f),
                                                style = Stroke(width = baseSw * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                            drawPath(
                                                path = smoothPath,
                                                color = Color.White.copy(alpha = 0.94f),
                                                style = Stroke(width = (baseSw * 0.6f).coerceAtLeast(2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                        }
                                    } finally {
                                        canvas.restore()
                                    }
                                }
                            }
                        }
                    }
                    val selectedImage = currentPayload.canvasObjects.firstOrNull {
                        it.id == selectedCanvasObjId && it.kind == com.example.model.CanvasObjectKind.IMAGE_OBJECT
                    }
                    if (selectedImage != null && currentAnnotationsEditable) {
                        PdfImageActionLayer(
                            image = selectedImage,
                            objects = currentPayload.canvasObjects,
                            normRot = normRot,
                            stageSize = stagePixelSize,
                            onChange = { objects, selectedId ->
                                selectedCanvasObjId = selectedId
                                onMutatePage(currentPayload.copy(canvasObjects = objects), currentMasks)
                            }
                        )
                    }
                    if (textSelectionPage >= 0 && currentAnnotationsEditable) {
                        PdfImagePlacementLayer(page = textSelectionPage, toCanonical = ::unrotPt)
                        PdfSelectionPasteLayer(toCanonical = ::unrotPt) { items, point ->
                            onMutatePage(pastePdfSelection(currentPayload, items, point), currentMasks)
                        }
                    }
                    if (panEnabled && currentAnnotationsEditable) {
                        PdfMarkupTags(
                            markups = currentPayload.textMarkups,
                            stageSize = stagePixelSize,
                            toDisplay = { rotateRectForDisplay(it, normRot) },
                            onDelete = { id ->
                                onMutatePage(
                                    currentPayload.copy(textMarkups = currentPayload.textMarkups.filterNot { it.id == id }),
                                    currentMasks
                                )
                            }
                        )
                    }
                    if (vis.masks) {
                        PdfTapeTags(
                            masks = currentMasks,
                            stageSize = stagePixelSize,
                            toDisplay = { rotateRectForDisplay(it, normRot) },
                            onDelete = { ids ->
                                revealedMaskPopup = null
                                onMutatePage(currentPayload, currentMasks.filterNot { it.id in ids })
                            }
                        )
                    }
                    PdfMarkPulseLayer(page = textSelectionPage, toDisplay = { rotateRectForDisplay(it, normRot) })
                    PdfTextSelectionLayer(
                        state = textSelection,
                        stageSize = stagePixelSize,
                        page = textSelectionPage,
                        onTape = { tape -> onMutatePage(currentPayload, currentMasks + tape) },
                        toDisplay = { rotateRectForDisplay(it, normRot) },
                        onMarkup = { markup ->
                            onMutatePage(currentPayload.copy(textMarkups = currentPayload.textMarkups + markup), currentMasks)
                        }
                    )
                }
            }

            revealedMaskPopup?.let { popupMask ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xEE1C1C1E),
                    border = BorderStroke(1.dp, Color(0xFFF5B731)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp)
                        .widthIn(max = 360.dp)
                        .testTag("pdf_mask_answer_popup")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mask Answer Revealed",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF5B731)
                            )
                            Text(
                                text = popupMask.label.ifBlank { "Mask tape revealed" },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFF5F5F7),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // [DEPRECATED 2026-12-16] Reason: Replaced M3 OutlinedButtons with dark iOS borderless tinted pills. Restore if: OutlinedButton styling is restored.
                        Surface(
                            onClick = {
                                onToggleMaskReveal(popupMask.id)
                                revealedMaskPopup = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF5B731).copy(alpha = 0.20f),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("Hide", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5B731))
                            }
                        }
                        Surface(
                            onClick = { revealedMaskPopup = null },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF2C2C2E),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("Close", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFFF5F5F7))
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
    }

    // Create / Edit / Delete Compact Floating Sticky Note Box (upper half only, dark yellow header, lighter yellow body)
    if (behavior.annotationsEditable && (pendingNotePos != null || editingNoteId != null)) {
        val pageNum1Based = (documentKey.substringAfterLast('_').toIntOrNull() ?: 0) + 1
        val existingId = editingNoteId
        PdfFloatingStickyNoteBox(
            isEditing = existingId != null,
            initialText = noteDraftText,
            pageNumberOneBased = pageNum1Based,
            onCloseAndKeep = { trimmed ->
                if (existingId != null) {
                    if (trimmed.isNotEmpty()) {
                        onMutatePage(
                            payload.copy(
                                textNotes = payload.textNotes.map { n ->
                                    if (n.id == existingId) n.copy(text = trimmed, isMinimized = true) else n
                                }
                            ),
                            masks
                        )
                    }
                } else {
                    val pos = pendingNotePos
                    if (pos != null && trimmed.isNotEmpty()) {
                        val created = TextNoteAnnotation(
                            id = makeAnnoId("note"),
                            position = pos,
                            text = trimmed,
                            colorHex = "#FEF08A",
                            isMinimized = true
                        )
                        onMutatePage(
                            payload.copy(textNotes = payload.textNotes + created),
                            masks
                        )
                    }
                }
                pendingNotePos = null
                editingNoteId = null
                noteDraftText = ""
            },
            onDelete = {
                if (existingId != null) {
                    onMutatePage(
                        payload.copy(textNotes = payload.textNotes.filter { it.id != existingId }),
                        masks
                    )
                }
                pendingNotePos = null
                editingNoteId = null
                noteDraftText = ""
            }
        )
    }

    // [DEPRECATED 2026-12-17] Reason: Chunk 4C-4 Part D — TEXT_BOX is created and edited in place via CanvasTextBoxOverlayItem (BasicTextField, drag/resize); the pendingTextBoxRect/editingTextBoxObj state that opened PdfCanvasTextBoxBottomSheet was never set to a non-null value, so this block was unreachable. PdfCanvasTextBoxBottomSheet remains in PdfStudioCanvasObjects.kt. Restore if: bottom-sheet-only text box editing is requested.
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawShapeBox(
    sh: ShapeBoxAnnotation,
    color: Color,
    strokeWidthPx: Float,
    w: Float,
    h: Float
) {
    val alphaFactor = sh.opacity.coerceIn(0.05f, 1.0f)
    val effectiveStroke = color.copy(alpha = color.alpha * alphaFactor)
    val dashEffect = when (sh.lineStyle) {
        com.example.model.AnnotationLineStyle.DASHED ->
            PathEffect.dashPathEffect(floatArrayOf(strokeWidthPx * 3.5f, strokeWidthPx * 2.2f), 0f)
        com.example.model.AnnotationLineStyle.DOTTED ->
            PathEffect.dashPathEffect(floatArrayOf(strokeWidthPx, strokeWidthPx * 2f), 0f)
        com.example.model.AnnotationLineStyle.SOLID -> null
    }
    val style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashEffect)
    val fillColor = sh.fillColorHex?.takeIf { it.isNotBlank() }?.let { hex ->
        parsePdfStudioHexColor(hex, Color.Transparent).takeIf { it.alpha > 0f }?.let { c ->
            c.copy(alpha = c.alpha * alphaFactor)
        }
    }
    val left = sh.rect.x * w
    val top = sh.rect.y * h
    val boxW = sh.rect.width * w
    val boxH = sh.rect.height * h

    when (sh.shape) {
        ShapeKind.RECT, ShapeKind.AUTO -> {
            fillColor?.let {
                drawRect(color = it, topLeft = Offset(left, top), size = Size(boxW, boxH))
            }
            drawRect(
                color = effectiveStroke,
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                style = style
            )
        }
        ShapeKind.CIRCLE -> {
            fillColor?.let {
                drawOval(color = it, topLeft = Offset(left, top), size = Size(boxW, boxH))
            }
            drawOval(
                color = effectiveStroke,
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                style = style
            )
        }
        ShapeKind.TRIANGLE -> {
            val tri = Path().apply {
                moveTo(left + boxW * 0.5f, top)
                lineTo(left + boxW, top + boxH)
                lineTo(left, top + boxH)
                close()
            }
            fillColor?.let { drawPath(path = tri, color = it) }
            drawPath(path = tri, color = effectiveStroke, style = style)
        }
        ShapeKind.PENTAGON -> {
            val cx = left + boxW * 0.5f
            val cy = top + boxH * 0.5f
            val rx = boxW * 0.5f
            val ry = boxH * 0.5f
            val pent = Path().apply {
                for (i in 0 until 5) {
                    val a = -Math.PI / 2.0 + i * (2.0 * Math.PI / 5.0)
                    val px = cx + (rx * cos(a)).toFloat()
                    val py = cy + (ry * sin(a)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            fillColor?.let { drawPath(path = pent, color = it) }
            drawPath(path = pent, color = effectiveStroke, style = style)
        }
        ShapeKind.STRAIGHT_LINE -> {
            val sx = (sh.start?.x ?: sh.rect.x) * w
            val sy = (sh.start?.y ?: sh.rect.y) * h
            val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * w
            val ey = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * h
            drawLine(
                color = effectiveStroke,
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = strokeWidthPx,
                cap = StrokeCap.Round,
                pathEffect = dashEffect
            )
        }
        ShapeKind.CURVE_LINE -> {
            val sx = (sh.start?.x ?: sh.rect.x) * w
            val sy = (sh.start?.y ?: sh.rect.y) * h
            val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * w
            val ey = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * h
            val ctrl = sh.points.firstOrNull()
            val cx = if (ctrl != null) ctrl.x * w else (sx + ex) * 0.5f
            val cy = if (ctrl != null) ctrl.y * h else min(sy, ey) - kotlin.math.abs(ex - sx) * 0.25f
            val curve = Path().apply {
                moveTo(sx, sy)
                quadraticTo(cx, cy, ex, ey)
            }
            drawPath(path = curve, color = effectiveStroke, style = style)
        }
        ShapeKind.ARROW -> {
            val sx = (sh.start?.x ?: sh.rect.x) * w
            val sy = (sh.start?.y ?: sh.rect.y) * h
            val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * w
            val ey = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * h
            drawLine(
                color = effectiveStroke,
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = strokeWidthPx,
                cap = StrokeCap.Round,
                pathEffect = dashEffect
            )
            val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
            val headLen = (strokeWidthPx * 4.5f).coerceIn(14f, 36f)
            val wing = Math.toRadians(28.0)
            val x1 = ex - headLen * cos(angle - wing).toFloat()
            val y1 = ey - headLen * sin(angle - wing).toFloat()
            val x2 = ex - headLen * cos(angle + wing).toFloat()
            val y2 = ey - headLen * sin(angle + wing).toFloat()
            drawLine(color = effectiveStroke, start = Offset(ex, ey), end = Offset(x1, y1), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
            drawLine(color = effectiveStroke, start = Offset(ex, ey), end = Offset(x2, y2), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
        }
        ShapeKind.UNDERLINE -> {
            val sx = (sh.start?.x ?: sh.rect.x) * w
            val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * w
            val uy = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * h
            drawLine(
                color = effectiveStroke,
                start = Offset(min(sx, ex), uy),
                end = Offset(max(sx, ex), uy),
                strokeWidth = (strokeWidthPx * 1.3f).coerceAtLeast(4f),
                cap = StrokeCap.Round,
                pathEffect = dashEffect
            )
        }
    }
}
