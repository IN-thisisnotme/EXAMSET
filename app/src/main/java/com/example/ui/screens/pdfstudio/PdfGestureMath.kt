package com.example.ui.screens.pdfstudio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.launch

internal object PdfGestureMath {
    const val MIN_ZOOM = 0.5f
    const val MAX_ZOOM = 4.0f

    data class FocalTransform(
        val scale: Float = 1f,
        val tx: Float = 0f,
        val ty: Float = 0f
    )

    data class CommittedZoomScroll(
        val zoomScale: Float,
        val scrollX: Float,
        val scrollY: Float
    )

    fun stepFocalPinch(
        current: FocalTransform,
        centroidX: Float,
        centroidY: Float,
        zoomChange: Float,
        panX: Float,
        panY: Float,
        minRelScale: Float,
        maxRelScale: Float
    ): FocalTransform {
        val prevScale = current.scale.coerceAtLeast(0.05f)
        val safeMin = minRelScale.coerceAtMost(maxRelScale)
        val nextScale = (prevScale * zoomChange).coerceIn(safeMin, maxRelScale)
        val ratio = nextScale / prevScale
        val nextTx = (centroidX + panX) - ratio * (centroidX - current.tx)
        val nextTy = (centroidY + panY) - ratio * (centroidY - current.ty)
        return FocalTransform(scale = nextScale, tx = nextTx, ty = nextTy)
    }

    fun commitPinchToZoomScroll(
        baseZoom: Float,
        scrollX: Float,
        scrollY: Float,
        viewportW: Float,
        viewportH: Float,
        stageW: Float,
        stageH: Float,
        visual: FocalTransform
    ): CommittedZoomScroll {
        val safeBase = baseZoom.coerceAtLeast(0.1f)
        val newZoom = (safeBase * visual.scale).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val ratio = newZoom / safeBase
        val newStageW = stageW * ratio
        val newStageH = stageH * ratio

        val oldCenterOffsetX = ((viewportW - stageW) * 0.5f).coerceAtLeast(0f)
        val newCenterOffsetX = ((viewportW - newStageW) * 0.5f).coerceAtLeast(0f)
        val rawScrollX = newCenterOffsetX - (oldCenterOffsetX - scrollX) * ratio - visual.tx
        val rawScrollY = scrollY * ratio - visual.ty

        val maxScrollX = (newStageW - viewportW).coerceAtLeast(0f)
        val maxScrollY = (newStageH - viewportH).coerceAtLeast(0f)
        return CommittedZoomScroll(
            zoomScale = newZoom,
            scrollX = rawScrollX.coerceIn(0f, maxScrollX),
            scrollY = rawScrollY.coerceIn(0f, maxScrollY)
        )
    }

    fun rubberBandOffset(overScrollPx: Float, viewportExtentPx: Float): Float {
        if (overScrollPx == 0f) return 0f
        val d = abs(overScrollPx)
        val dim = viewportExtentPx.coerceAtLeast(100f)
        val c = 0.55f
        return sign(overScrollPx) * (d * dim * c) / (dim + c * d)
    }

    fun nextDoubleTapZoom(currentZoom: Float): Float =
        if (currentZoom < 1.5f) 2.0f else 1.0f

    fun computeDoubleTapScroll(
        viewportW: Float,
        viewportH: Float,
        oldStageW: Float,
        oldStageH: Float,
        oldScrollX: Float,
        oldScrollY: Float,
        tapViewportX: Float,
        tapViewportY: Float,
        oldZoom: Float,
        newZoom: Float
    ): Pair<Float, Float> {
        val safeOldZoom = oldZoom.coerceAtLeast(0.1f)
        val ratio = newZoom / safeOldZoom
        val newStageW = oldStageW * ratio
        val newStageH = oldStageH * ratio

        val oldCenterOffsetX = ((viewportW - oldStageW) * 0.5f).coerceAtLeast(0f)
        val newCenterOffsetX = ((viewportW - newStageW) * 0.5f).coerceAtLeast(0f)

        val contentX = tapViewportX - (oldCenterOffsetX - oldScrollX)
        val contentY = tapViewportY + oldScrollY

        val maxScrollX = (newStageW - viewportW).coerceAtLeast(0f)
        val maxScrollY = (newStageH - viewportH).coerceAtLeast(0f)

        val targetSX = (newCenterOffsetX + contentX * ratio - tapViewportX).coerceIn(0f, maxScrollX)
        val targetSY = (contentY * ratio - tapViewportY).coerceIn(0f, maxScrollY)
        return targetSX to targetSY
    }
}

internal fun Modifier.pdfTwoFingerPinchZoom(
    zoomScale: Float,
    onPinchCommit: (nextZoom: Float, focalDx: Float, focalDy: Float) -> Unit
): Modifier = composed {
    val currentZoom by rememberUpdatedState(zoomScale)
    val currentOnCommit by rememberUpdatedState(onPinchCommit)
    var visualPinch by remember { mutableStateOf(PdfGestureMath.FocalTransform()) }
    var isPinching by remember { mutableStateOf(false) }

    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val first = awaitPointerEvent(PointerEventPass.Initial)
                    if (first.changes.count { it.pressed } >= 2) {
                        isPinching = true
                        var transform = PdfGestureMath.FocalTransform()
                        visualPinch = transform
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } < 2) break
                            val zc = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = false)
                            if (centroid != Offset.Unspecified) {
                                val safeBase = currentZoom.coerceAtLeast(0.1f)
                                val minRel = PdfGestureMath.MIN_ZOOM / safeBase
                                val maxRel = PdfGestureMath.MAX_ZOOM / safeBase
                                transform = PdfGestureMath.stepFocalPinch(
                                    current = transform,
                                    centroidX = centroid.x,
                                    centroidY = centroid.y,
                                    zoomChange = zc,
                                    panX = pan.x,
                                    panY = pan.y,
                                    minRelScale = minRel,
                                    maxRelScale = maxRel
                                )
                                visualPinch = transform
                            }
                            event.changes.forEach { it.consume() }
                        }
                        val nextZoom = (currentZoom * transform.scale)
                            .coerceIn(PdfGestureMath.MIN_ZOOM, PdfGestureMath.MAX_ZOOM)
                        isPinching = false
                        visualPinch = PdfGestureMath.FocalTransform()
                        currentOnCommit(nextZoom, transform.tx, transform.ty)
                    }
                }
            }
        }
        .graphicsLayer {
            if (isPinching) {
                scaleX = visualPinch.scale
                scaleY = visualPinch.scale
                transformOrigin = TransformOrigin(0f, 0f)
                translationX = visualPinch.tx
                translationY = visualPinch.ty
            }
        }
}

internal fun Modifier.iosVerticalRubberBandBounce(
    viewportHeightPx: () -> Float,
    enabled: Boolean = true
): Modifier = composed {
    val currentEnabled by rememberUpdatedState(enabled)
    val currentHeightProvider by rememberUpdatedState(viewportHeightPx)
    val scope = rememberCoroutineScope()
    val bounceAnim = remember { Animatable(0f) }
    var rawOverScrollY by remember { mutableFloatStateOf(0f) }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!currentEnabled || source != NestedScrollSource.UserInput || rawOverScrollY == 0f) {
                    return Offset.Zero
                }
                val dy = available.y
                val pullingBack = (rawOverScrollY > 0f && dy < 0f) || (rawOverScrollY < 0f && dy > 0f)
                if (!pullingBack) return Offset.Zero
                val consumedY = if (abs(dy) >= abs(rawOverScrollY)) {
                    val c = -rawOverScrollY
                    rawOverScrollY = 0f
                    c
                } else {
                    rawOverScrollY += dy
                    dy
                }
                val target = PdfGestureMath.rubberBandOffset(rawOverScrollY, currentHeightProvider())
                scope.launch { bounceAnim.snapTo(target) }
                return Offset(0f, consumedY)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!currentEnabled || source != NestedScrollSource.UserInput || available.y == 0f) {
                    return Offset.Zero
                }
                rawOverScrollY += available.y
                val target = PdfGestureMath.rubberBandOffset(rawOverScrollY, currentHeightProvider())
                scope.launch { bounceAnim.snapTo(target) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawOverScrollY != 0f || bounceAnim.value != 0f) {
                    rawOverScrollY = 0f
                    bounceAnim.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 360f))
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (rawOverScrollY != 0f || bounceAnim.value != 0f) {
                    rawOverScrollY = 0f
                    bounceAnim.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 360f))
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer {
            translationY = if (currentEnabled) bounceAnim.value else 0f
        }
}
