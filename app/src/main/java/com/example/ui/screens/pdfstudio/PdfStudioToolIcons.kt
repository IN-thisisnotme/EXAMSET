package com.example.ui.screens.pdfstudio

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate as drawScopeRotate
import androidx.compose.ui.graphics.drawscope.scale as drawScopeScale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PenFamily
import com.example.model.ShapeKind
import kotlin.math.roundToInt

// [DEPRECATED 2026-12-15] Reason: Part A replaced non-uniform reach scaling (PEN_ICON_UNSELECTED_REACH_SCALE_X / PEN_ICON_UNSELECTED_SCALE_Y) with uniform scale (1.0f..1.06f) and ~6dp slide translation over 170ms. Restore if: non-uniform nib reach scaling is requested again.
// internal const val PEN_ICON_FULL_REACH_FRACTION = 0.76f
// internal const val PEN_ICON_UNSELECTED_MAX_REACH_FRACTION = 0.50f
// internal const val PEN_ICON_UNSELECTED_REACH_SCALE_X = PEN_ICON_UNSELECTED_MAX_REACH_FRACTION / PEN_ICON_FULL_REACH_FRACTION
// internal const val PEN_ICON_UNSELECTED_SCALE_Y = 0.84f

internal const val PEN_ICON_VISUAL_SIZE_DP = 28f
internal const val PEN_ICON_HIT_TARGET_DP = 44f
internal const val PEN_ICON_SLIDE_DP = 6f
internal const val PEN_ICON_UNSELECTED_SCALE = 1.0f
internal const val PEN_ICON_SELECTED_SCALE = 1.06f
internal const val PEN_ICON_ANIM_MS = 170

/**
 * Computes human-readable nib thickness badge text (e.g. "0.5", "15", "4.2").
 */
internal fun formatPenThicknessBadge(family: PenFamily, strokeWidthNorm: Float): String {
    val pxVal = when (family) {
        PenFamily.BALLPOINT, PenFamily.FOUNTAIN -> (strokeWidthNorm * 400f).coerceIn(0.1f, 10f)
        PenFamily.HIGHLIGHTER_STRAIGHT, PenFamily.HIGHLIGHTER_ROUND -> (strokeWidthNorm * 1000f).coerceIn(1f, 40f)
        PenFamily.MASK_TAPE -> (strokeWidthNorm * 1200f).coerceIn(1f, 40f)
    }
    return if (pxVal >= 10f || kotlin.math.abs(pxVal - pxVal.toInt()) < 0.05f) {
        pxVal.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", pxVal)
    }
}

private fun glossyCylinderBrush(base: Color, topY: Float, bottomY: Float): Brush {
    val topShadow = lerp(base, Color.Black, 0.24f)
    val specular = lerp(base, Color.White, 0.50f)
    val midTone = base
    val deepShadow = lerp(base, Color.Black, 0.38f)
    val rimBounce = lerp(base, Color.White, 0.16f)
    return Brush.verticalGradient(
        0.0f to topShadow.copy(alpha = base.alpha),
        0.22f to specular.copy(alpha = base.alpha),
        0.52f to midTone,
        0.86f to deepShadow.copy(alpha = base.alpha),
        1.0f to rimBounce.copy(alpha = base.alpha),
        startY = topY,
        endY = bottomY
    )
}

/**
 * Designed vector art for the 5 PenFamily tips at 28.dp visual size inside a 44.dp hit target,
 * minimum 1.dp outlines, uniform 1.0 -> 1.06 scaling + 6.dp slide (170ms), light & dark surface
 * variants, and a 3/4 perspective crepe-paper beige Masking Tape roll.
 */
@Composable
internal fun PenNibIllustrationCanvas(
    family: PenFamily,
    colorHex: String,
    thicknessText: String? = null,
    verticalCapsule: Boolean = true,
    selected: Boolean = false,
    straightLineEnabled: Boolean = false,
    visualSizeDp: Float = PEN_ICON_VISUAL_SIZE_DP,
    isLightSurface: Boolean = false,
    surfaceColor: Color = if (isLightSurface) Color(0xFFF8FAFC) else Color(0xFF171717),
    modifier: Modifier = Modifier
) {
    val tipColor = parsePdfStudioHexColor(colorHex, Color(0xFFFACC15))
    val barrelLight = if (isLightSurface) Color(0xFF64748B) else Color(0xFFE2E8F0)
    val collarLight = if (isLightSurface) Color(0xFFCBD5E1) else Color(0xFFF1F5F9)
    val outlineColor = if (isLightSurface) {
        Color(0xFF0F172A).copy(alpha = 0.82f)
    } else {
        Color(0xFF020617).copy(alpha = 0.78f)
    }
    val rimLightColor = if (isLightSurface) {
        Color.White.copy(alpha = 0.62f)
    } else {
        Color.White.copy(alpha = 0.42f)
    }
    val ambientShadowColor = Color.Black.copy(alpha = if (isLightSurface) 0.16f else 0.38f)
    val crispInkEdge = if (isLightSurface) Color(0xFF0F172A) else Color(0xFF1E293B)
    val textTint = if (selected) {
        if (isLightSurface) Color(0xFFB45309) else Color(0xFFFACC15)
    } else {
        if (isLightSurface) Color(0xFF1E293B) else Color(0xFFE5E7EB)
    }

    val slideProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(durationMillis = PEN_ICON_ANIM_MS, easing = FastOutSlowInEasing),
        label = "penSlide"
    )
    val uniformScale by animateFloatAsState(
        targetValue = if (selected) PEN_ICON_SELECTED_SCALE else PEN_ICON_UNSELECTED_SCALE,
        animationSpec = tween(durationMillis = PEN_ICON_ANIM_MS, easing = FastOutSlowInEasing),
        label = "penUniformScale"
    )

    BoxWithConstraints(
        modifier = modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        // Full 6dp slide inside 44dp cells; proportional inside tighter 22dp picker pills
        val slideScaleRatio = (minOf(maxWidth.value, maxHeight.value) / PEN_ICON_HIT_TARGET_DP).coerceIn(0.4f, 1f)
        val slideDp = (slideProgress - 0.5f) * PEN_ICON_SLIDE_DP * slideScaleRatio
        val visualSize = minOf(maxWidth, maxHeight, visualSizeDp.dp)

        Canvas(
            modifier = Modifier
                .size(visualSize)
                .offset {
                    val px = slideDp.dp.toPx()
                    if (verticalCapsule) IntOffset(px.roundToInt(), 0)
                    else IntOffset(0, (-px).roundToInt())
                }
        ) {
            val w = size.width
            val h = size.height
            val minDim = minOf(w, h)
            val outlinePx = maxOf(1.dp.toPx(), minDim * 0.038f)
            val thinStrokePx = maxOf(0.85.dp.toPx(), minDim * 0.028f)

            drawScopeRotate(
                degrees = if (verticalCapsule) 0f else -90f,
                pivot = Offset(w * 0.5f, h * 0.5f)
            ) {
                drawScopeScale(
                    scaleX = uniformScale,
                    scaleY = uniformScale,
                    pivot = Offset(w * 0.5f, h * 0.5f)
                ) {
                    // [DEPRECATED 2026-12-18] Glossy gradient pen artwork replaced by flat vector art in PdfStudioPenArtwork.kt (matches reference toolbar screenshot).
                    drawPenFamilyArtwork(
                        family = family,
                        colorHex = colorHex,
                        ink = tipColor,
                        isLightSurface = isLightSurface,
                        linePx = thinStrokePx
                    )

                    if (straightLineEnabled) {
                        // White upright rule standing beside the pen
                        val left = if (family == PenFamily.MASK_TAPE) -w * 0.04f else w * 0.82f
                        val top = h * 0.06f
                        val size = Size(w * 0.20f, h * 0.76f)
                        val corner = CornerRadius(thinStrokePx, thinStrokePx)
                        val edge = Color(0xFF64748B)
                        drawRoundRect(Color.White, Offset(left, top), size, corner)
                        drawRoundRect(edge, Offset(left, top), size, corner, style = Stroke(width = thinStrokePx * 0.7f))
                        for (i in 1..9) {
                            val y = top + size.height * i / 10f
                            val reach = size.width * if (i % 5 == 0) 0.65f else 0.38f
                            drawLine(edge, Offset(left, y), Offset(left + reach, y), strokeWidth = thinStrokePx * 0.6f)
                        }
                    }
                }
            }
        }
        if (!thicknessText.isNullOrBlank()) {
            Text(
                text = thicknessText,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Normal,
                color = textTint,
                maxLines = 1,
                modifier = if (verticalCapsule) {
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .rotate(90f)
                } else {
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp)
                }
            )
        }
    }
}

@Composable
private fun PenNibPreviewSurfaceRow(
    isLightSurface: Boolean,
    surfaceColor: Color
) {
    val samples = listOf(
        PenFamily.BALLPOINT to "#1D4ED8",
        PenFamily.FOUNTAIN to "#7C3AED",
        PenFamily.HIGHLIGHTER_STRAIGHT to "#FACC15",
        PenFamily.HIGHLIGHTER_ROUND to "#38BDF8",
        PenFamily.MASK_TAPE to "#EF4444"
    )
    Column(
        modifier = Modifier
            .background(surfaceColor, RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(false, true).forEach { isSelected ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                samples.forEach { (family, colorHex) ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(PEN_ICON_HIT_TARGET_DP.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) Color(0xFFFACC15).copy(alpha = if (isLightSurface) 0.20f else 0.16f)
                                else Color.Transparent
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) Color(0xFFF59E0B) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        PenNibIllustrationCanvas(
                            family = family,
                            colorHex = colorHex,
                            thicknessText = if (family == PenFamily.BALLPOINT) "0.7" else "12",
                            verticalCapsule = true,
                            selected = isSelected,
                            isLightSurface = isLightSurface,
                            surfaceColor = surfaceColor,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Part A Pen & Masking-Tape Gallery (Light & Dark)", widthDp = 300, heightDp = 240)
@Composable
private fun PenNibIllustrationGalleryPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PenNibPreviewSurfaceRow(isLightSurface = true, surfaceColor = Color(0xFFF8FAFC))
        PenNibPreviewSurfaceRow(isLightSurface = false, surfaceColor = Color(0xFF171717))
    }
}

/**
 * Pen Mode (tilted pen) <-> Gesture Mode (smooth sinuous scroll wave).
 */
@Composable
internal fun ModeSwitchVectorIcon(
    isPenMode: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = (minOf(w, h) * 0.11f).coerceIn(1.5f, 2.4f)
        if (isPenMode) {
            val pen = Path().apply {
                moveTo(w * 0.20f, h * 0.80f)
                lineTo(w * 0.24f, h * 0.56f)
                lineTo(w * 0.68f, h * 0.12f)
                lineTo(w * 0.88f, h * 0.32f)
                lineTo(w * 0.44f, h * 0.76f)
                close()
            }
            drawPath(pen, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(
                color = tint,
                start = Offset(w * 0.58f, h * 0.22f),
                end = Offset(w * 0.78f, h * 0.42f),
                strokeWidth = sw * 0.9f
            )
        } else {
            // Smooth Gesture S-wave icon
            val wave = Path().apply {
                moveTo(w * 0.15f, h * 0.26f)
                cubicTo(w * 0.45f, h * 0.08f, w * 0.22f, h * 0.55f, w * 0.52f, h * 0.46f)
                cubicTo(w * 0.82f, h * 0.36f, w * 0.58f, h * 0.88f, w * 0.86f, h * 0.72f)
            }
            drawPath(wave, color = tint, style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun EraserToolIcon(
    tint: Color,
    surfaceColor: Color = Color(0xFF171717),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.0f
        val body = Path().apply {
            moveTo(w * 0.14f, h * 0.62f)
            lineTo(w * 0.56f, h * 0.16f)
            lineTo(w * 0.88f, h * 0.42f)
            lineTo(w * 0.46f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.86f)
            close()
        }
        drawPath(body, color = tint)
        drawLine(
            color = surfaceColor,
            start = Offset(w * 0.34f, h * 0.39f),
            end = Offset(w * 0.68f, h * 0.65f),
            strokeWidth = sw * 1.05f,
            cap = StrokeCap.Butt
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.46f, h * 0.86f),
            end = Offset(w * 0.86f, h * 0.86f),
            strokeWidth = sw * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun ShapeToolGroupIcon(
    tint: Color,
    surfaceColor: Color = Color(0xFF171717),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.0f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.38f, h * 0.14f),
            size = Size(w * 0.48f, h * 0.48f),
            cornerRadius = CornerRadius(3.5f, 3.5f),
            style = Stroke(width = sw, join = StrokeJoin.Round)
        )
        val circleCenter = Offset(w * 0.38f, h * 0.62f)
        val circleRadius = w * 0.25f
        drawCircle(
            color = surfaceColor,
            radius = circleRadius,
            center = circleCenter
        )
        drawCircle(
            color = tint,
            radius = circleRadius,
            center = circleCenter,
            style = Stroke(width = sw)
        )
    }
}

@Composable
internal fun LassoToolIcon(tint: Color, showBadgeDot: Boolean = false, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.9f
        val oval = Path().apply {
            moveTo(w * 0.20f, h * 0.42f)
            cubicTo(w * 0.16f, h * 0.22f, w * 0.48f, h * 0.16f, w * 0.72f, h * 0.26f)
            cubicTo(w * 0.88f, h * 0.34f, w * 0.82f, h * 0.64f, w * 0.56f, h * 0.72f)
            cubicTo(w * 0.30f, h * 0.76f, w * 0.18f, h * 0.60f, w * 0.20f, h * 0.42f)
            close()
        }
        drawPath(
            oval,
            color = tint,
            style = Stroke(
                width = sw,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.8f, 3.4f), 0f)
            )
        )
        val tail = Path().apply {
            moveTo(w * 0.46f, h * 0.73f)
            quadraticTo(w * 0.38f, h * 0.88f, w * 0.54f, h * 0.89f)
        }
        drawPath(tail, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round))
        drawCircle(
            color = Color(0xFFEF4444),
            radius = if (showBadgeDot) w * 0.145f else w * 0.105f,
            center = Offset(w * 0.81f, h * 0.19f)
        )
    }
}

@Composable
internal fun StickerToolIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.9f
        val body = Path().apply {
            moveTo(w * 0.52f, h * 0.86f)
            cubicTo(w * 0.22f, h * 0.86f, w * 0.12f, h * 0.64f, w * 0.14f, h * 0.44f)
            cubicTo(w * 0.16f, h * 0.22f, w * 0.36f, h * 0.12f, w * 0.56f, h * 0.14f)
            cubicTo(w * 0.78f, h * 0.16f, w * 0.88f, h * 0.36f, w * 0.85f, h * 0.56f)
            lineTo(w * 0.52f, h * 0.86f)
            close()
        }
        drawPath(body, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawCircle(color = tint, radius = 1.6f, center = Offset(w * 0.38f, h * 0.43f))
        drawCircle(color = tint, radius = 1.6f, center = Offset(w * 0.60f, h * 0.43f))
        val smile = Path().apply {
            moveTo(w * 0.35f, h * 0.57f)
            quadraticTo(w * 0.49f, h * 0.70f, w * 0.62f, h * 0.56f)
        }
        drawPath(smile, color = tint, style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round))
        val peel = Path().apply {
            moveTo(w * 0.52f, h * 0.86f)
            lineTo(w * 0.54f, h * 0.60f)
            lineTo(w * 0.85f, h * 0.56f)
        }
        drawPath(peel, color = tint, style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun StickyNoteToolIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.9f
        val bubble = Path().apply {
            moveTo(w * 0.22f, h * 0.18f)
            lineTo(w * 0.78f, h * 0.18f)
            quadraticTo(w * 0.88f, h * 0.18f, w * 0.88f, h * 0.28f)
            lineTo(w * 0.88f, h * 0.60f)
            quadraticTo(w * 0.88f, h * 0.70f, w * 0.78f, h * 0.70f)
            lineTo(w * 0.45f, h * 0.70f)
            lineTo(w * 0.26f, h * 0.85f)
            lineTo(w * 0.30f, h * 0.70f)
            lineTo(w * 0.22f, h * 0.70f)
            quadraticTo(w * 0.12f, h * 0.70f, w * 0.12f, h * 0.60f)
            lineTo(w * 0.12f, h * 0.28f)
            quadraticTo(w * 0.12f, h * 0.18f, w * 0.22f, h * 0.18f)
            close()
        }
        drawPath(bubble, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.27f, h * 0.33f), Offset(w * 0.73f, h * 0.33f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.27f, h * 0.44f), Offset(w * 0.73f, h * 0.44f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.27f, h * 0.55f), Offset(w * 0.58f, h * 0.55f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
    }
}

@Composable
internal fun TextBoxTtIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val barThickLarge = (h * 0.135f).coerceIn(2.0f, 3.2f)
        val barThickSmall = (h * 0.115f).coerceIn(1.7f, 2.7f)
        drawRect(tint, topLeft = Offset(w * 0.08f, h * 0.17f), size = Size(w * 0.48f, barThickLarge))
        drawRect(tint, topLeft = Offset(w * 0.32f - barThickLarge * 0.5f, h * 0.17f), size = Size(barThickLarge, h * 0.66f))
        drawRect(tint, topLeft = Offset(w * 0.55f, h * 0.43f), size = Size(w * 0.36f, barThickSmall))
        drawRect(tint, topLeft = Offset(w * 0.73f - barThickSmall * 0.5f, h * 0.43f), size = Size(barThickSmall, h * 0.40f))
    }
}

/**
 * X-Y Orientation flip icon matching Part C: top + right L-corner edges, dotted curved arc,
 * and single solid rightward arrowhead (no page outline).
 */
@Composable
internal fun XYFlipAxisIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.0f
        drawLine(tint, Offset(w * 0.34f, h * 0.20f), Offset(w * 0.82f, h * 0.20f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.82f, h * 0.20f), Offset(w * 0.82f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
        val arc = Path().apply {
            moveTo(w * 0.24f, h * 0.42f)
            quadraticTo(w * 0.26f, h * 0.78f, w * 0.62f, h * 0.78f)
        }
        drawPath(
            arc,
            color = tint,
            style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.8f, 3.0f), 0f))
        )
        val arrowHead = Path().apply {
            moveTo(w * 0.56f, h * 0.68f)
            lineTo(w * 0.71f, h * 0.78f)
            lineTo(w * 0.56f, h * 0.88f)
            close()
        }
        drawPath(arrowHead, color = tint)
    }
}

@Composable
internal fun LineTypeWaveIcon(
    lineStyle: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 34.dp, height = 18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.4f
        val wave = Path().apply {
            moveTo(w * 0.08f, h * 0.52f)
            cubicTo(w * 0.30f, h * 0.14f, w * 0.44f, h * 0.14f, w * 0.52f, h * 0.52f)
            cubicTo(w * 0.60f, h * 0.88f, w * 0.76f, h * 0.88f, w * 0.92f, h * 0.52f)
        }
        val pe = when (lineStyle.uppercase()) {
            "DASHED" -> PathEffect.dashPathEffect(floatArrayOf(7f, 4.5f), 0f)
            "DOTTED" -> PathEffect.dashPathEffect(floatArrayOf(1.6f, 4.2f), 0f)
            else -> null
        }
        drawPath(wave, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, pathEffect = pe))
    }
}

@Composable
internal fun StraightLineRulerIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.0f
        val ruler = Path().apply {
            moveTo(w * 0.14f, h * 0.40f)
            lineTo(w * 0.38f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.64f)
            lineTo(w * 0.62f, h * 0.88f)
            close()
        }
        drawPath(ruler, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.36f, h * 0.38f), Offset(w * 0.44f, h * 0.30f), strokeWidth = sw * 0.85f)
        drawLine(tint, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.58f, h * 0.44f), strokeWidth = sw * 0.85f)
        drawLine(tint, Offset(w * 0.64f, h * 0.66f), Offset(w * 0.72f, h * 0.58f), strokeWidth = sw * 0.85f)
    }
}

@Composable
internal fun LineTypePenIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.0f
        drawLine(tint, Offset(w * 0.24f, h * 0.74f), Offset(w * 0.52f, h * 0.18f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.36f, h * 0.78f), Offset(w * 0.84f, h * 0.78f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.24f, h * 0.74f), Offset(w * 0.40f, h * 0.64f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
    }
}

@Composable
internal fun ShapeKindVectorIcon(kind: ShapeKind, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.2f
        when (kind) {
            ShapeKind.AUTO -> {
                drawCircle(tint, radius = w * 0.24f, center = Offset(w * 0.34f, h * 0.64f), style = Stroke(width = sw))
                drawRect(tint, Offset(w * 0.46f, h * 0.38f), Size(w * 0.36f, h * 0.36f), style = Stroke(width = sw, join = StrokeJoin.Round))
                drawLine(tint, Offset(w * 0.56f, h * 0.44f), Offset(w * 0.84f, h * 0.16f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            ShapeKind.CIRCLE -> {
                drawCircle(tint, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(width = sw))
            }
            ShapeKind.TRIANGLE -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.80f)
                    lineTo(w * 0.14f, h * 0.80f)
                    close()
                }
                drawPath(p, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
            }
            ShapeKind.RECT -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(w * 0.18f, h * 0.20f),
                    size = Size(w * 0.64f, h * 0.60f),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = sw)
                )
            }
            ShapeKind.PENTAGON -> {
                val p = Path().apply {
                    for (i in 0 until 5) {
                        val a = -Math.PI / 2.0 + i * 2.0 * Math.PI / 5.0
                        val px = (w * 0.50f + w * 0.36f * kotlin.math.cos(a)).toFloat()
                        val py = (h * 0.52f + h * 0.36f * kotlin.math.sin(a)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(p, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
            }
            ShapeKind.STRAIGHT_LINE, ShapeKind.UNDERLINE -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.80f), Offset(w * 0.82f, h * 0.20f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            ShapeKind.ARROW -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.80f, h * 0.20f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.52f, h * 0.20f), Offset(w * 0.80f, h * 0.20f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.80f, h * 0.48f), Offset(w * 0.80f, h * 0.20f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            ShapeKind.CURVE_LINE -> {
                val p = Path().apply {
                    moveTo(w * 0.22f, h * 0.82f)
                    quadraticTo(w * 0.22f, h * 0.22f, w * 0.82f, h * 0.22f)
                }
                drawPath(p, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
internal fun GlowPenToolIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.0f
        drawLine(tint, Offset(w * 0.40f, h * 0.60f), Offset(w * 0.82f, h * 0.18f), strokeWidth = sw * 1.15f, cap = StrokeCap.Round)
        drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.83f, h * 0.17f))
        val squiggle = Path().apply {
            moveTo(w * 0.14f, h * 0.82f)
            cubicTo(w * 0.20f, h * 0.66f, w * 0.28f, h * 0.86f, w * 0.34f, h * 0.70f)
            quadraticTo(w * 0.38f, h * 0.60f, w * 0.42f, h * 0.60f)
        }
        drawPath(squiggle, color = tint, style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round))
    }
}

@Composable
internal fun ImageInsertToolIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.2f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.18f),
            size = Size(w * 0.72f, h * 0.64f),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = sw)
        )
        drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.35f, h * 0.38f))
        val mountain = Path().apply {
            moveTo(w * 0.21f, h * 0.72f)
            lineTo(w * 0.43f, h * 0.48f)
            lineTo(w * 0.57f, h * 0.63f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.80f, h * 0.72f)
            close()
        }
        drawPath(mountain, color = tint)
    }
}

@Composable
internal fun LiddedTrashIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.9f
        drawLine(tint, Offset(w * 0.16f, h * 0.24f), Offset(w * 0.84f, h * 0.24f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.36f, h * 0.14f), Offset(w * 0.64f, h * 0.14f), strokeWidth = sw, cap = StrokeCap.Round)
        val bin = Path().apply {
            moveTo(w * 0.24f, h * 0.28f)
            lineTo(w * 0.30f, h * 0.86f)
            lineTo(w * 0.70f, h * 0.86f)
            lineTo(w * 0.76f, h * 0.28f)
        }
        drawPath(bin, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round, cap = StrokeCap.Round))
        drawLine(tint, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.44f, h * 0.74f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.56f, h * 0.74f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
    }
}
