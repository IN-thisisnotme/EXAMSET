package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import com.example.model.PenFamily

/*
 * Flat vector pen artwork for the floating annotation toolbar (2026-12-18).
 *
 * Matches the reference toolbar screenshot: pens lie horizontally, the back end is cut off by the
 * toolbar wall (x = 0) and the tip points right toward the rotated size label.
 *   BALLPOINT          ink-coloured back cap + white cone + ink tip
 *   FOUNTAIN           white barrel/grip, ink ring, white nib with breather hole and slit
 *   HIGHLIGHTER_STRAIGHT  yellow body with label window + neck + slanted chisel tip
 *   HIGHLIGHTER_ROUND  light-blue bottle body, shoulder, neck + white rounded cap
 *   MASK_TAPE          pink band with serrated torn edge over a spiral roll cut off at the bottom
 *
 * Everything is drawn with Compose Path/DrawScope (the SVG-equivalent), no icon library.
 * All coordinates are fractions of the canvas, so the art scales with PEN_ICON_VISUAL_SIZE_DP.
 *
 * [DEPRECATED 2026-12-18] Reason: replaced the glossy gradient artwork that used to live inside
 * PenNibIllustrationCanvas. Restore if: the glossy 3D look is requested again (see git history).
 */

private val PenPaper = Color(0xFFFFFFFF)
private val PenNibSilver = Color(0xFFF4F4F5)

private fun DrawScope.poly(vararg p: Pair<Float, Float>): Path = Path().apply {
    moveTo(p[0].first * size.width, p[0].second * size.height)
    for (i in 1 until p.size) lineTo(p[i].first * size.width, p[i].second * size.height)
    close()
}

internal fun DrawScope.drawPenFamilyArtwork(
    family: PenFamily,
    colorHex: String,
    ink: Color,
    isLightSurface: Boolean,
    linePx: Float
) {
    val edge = if (isLightSurface) Color(0xFF0F172A).copy(alpha = 0.85f) else Color(0xFF111111).copy(alpha = 0.90f)
    // Faint rim so dark ink-coloured parts stay visible on the #171717 toolbar.
    val rim = if (isLightSurface) Color(0xFF0F172A).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.25f)
    when (family) {
        PenFamily.BALLPOINT -> drawBallpoint(ink, edge, rim, linePx)
        PenFamily.FOUNTAIN -> drawFountain(ink, edge, linePx)
        PenFamily.HIGHLIGHTER_STRAIGHT -> {
            val body = if (colorHex.equals("#FACC15", ignoreCase = true)) Color(0xFFFDE047) else ink
            drawChiselMarker(body, edge, linePx)
        }
        PenFamily.HIGHLIGHTER_ROUND -> {
            val body = if (colorHex.equals("#2563EB", ignoreCase = true)) Color(0xFF38BDF8) else ink
            drawBottleMarker(body, edge, linePx)
        }
        PenFamily.MASK_TAPE -> drawMaskTape(ink, edge, linePx)
    }
}

private fun DrawScope.drawBallpoint(ink: Color, edge: Color, rim: Color, line: Float) {
    val w = size.width
    val h = size.height
    // Back cap (cut by the toolbar wall on the left)
    drawRect(ink, Offset(0f, h * 0.20f), Size(w * 0.22f, h * 0.60f))
    drawRect(rim, Offset(0f, h * 0.20f), Size(w * 0.22f, h * 0.60f), style = Stroke(line))
    // White tapered cone
    val cone = poly(0.22f to 0.20f, 0.90f to 0.465f, 0.90f to 0.535f, 0.22f to 0.80f)
    drawPath(cone, PenPaper)
    drawPath(cone, edge.copy(alpha = 0.55f), style = Stroke(line, join = StrokeJoin.Round))
    // Ink tip
    drawPath(poly(0.80f to 0.455f, 0.98f to 0.50f, 0.80f to 0.545f), ink)
}

private fun DrawScope.drawFountain(ink: Color, edge: Color, line: Float) {
    val w = size.width
    val h = size.height
    // Barrel end
    drawRect(PenPaper, Offset(0f, h * 0.24f), Size(w * 0.20f, h * 0.52f))
    drawRect(edge, Offset(0f, h * 0.24f), Size(w * 0.20f, h * 0.52f), style = Stroke(line))
    // Ink ring
    drawRect(ink, Offset(w * 0.20f, h * 0.24f), Size(w * 0.035f, h * 0.52f))
    drawRect(edge, Offset(w * 0.20f, h * 0.24f), Size(w * 0.035f, h * 0.52f), style = Stroke(line))
    // Grip section
    drawRect(PenPaper, Offset(w * 0.235f, h * 0.31f), Size(w * 0.185f, h * 0.38f))
    drawRect(edge, Offset(w * 0.235f, h * 0.31f), Size(w * 0.185f, h * 0.38f), style = Stroke(line))
    // Nib
    val nib = Path().apply {
        moveTo(w * 0.42f, h * 0.30f)
        cubicTo(w * 0.58f, h * 0.22f, w * 0.72f, h * 0.30f, w * 0.97f, h * 0.50f)
        cubicTo(w * 0.72f, h * 0.70f, w * 0.58f, h * 0.78f, w * 0.42f, h * 0.70f)
        close()
    }
    drawPath(nib, PenNibSilver)
    drawPath(nib, edge, style = Stroke(line, join = StrokeJoin.Round))
    // Slit + breather hole
    drawLine(edge, Offset(w * 0.64f, h * 0.50f), Offset(w * 0.97f, h * 0.50f), strokeWidth = line, cap = StrokeCap.Round)
    drawCircle(edge, radius = minOf(w, h) * 0.045f, center = Offset(w * 0.61f, h * 0.50f))
}

private fun DrawScope.drawChiselMarker(body: Color, edge: Color, line: Float) {
    val w = size.width
    val h = size.height
    // Barrel
    drawRoundRect(body, Offset(0f, h * 0.22f), Size(w * 0.42f, h * 0.56f), CornerRadius(w * 0.04f))
    drawRoundRect(edge, Offset(0f, h * 0.22f), Size(w * 0.42f, h * 0.56f), CornerRadius(w * 0.04f), style = Stroke(line))
    // Label window
    drawRect(lerp(body, Color.White, 0.55f), Offset(w * 0.06f, h * 0.36f), Size(w * 0.24f, h * 0.28f))
    // Neck
    val neckColor = lerp(body, Color.White, 0.35f)
    drawRect(neckColor, Offset(w * 0.42f, h * 0.30f), Size(w * 0.12f, h * 0.40f))
    drawRect(edge, Offset(w * 0.42f, h * 0.30f), Size(w * 0.12f, h * 0.40f), style = Stroke(line))
    // Slanted chisel tip with dark writing edge
    val tip = poly(0.54f to 0.30f, 0.90f to 0.34f, 0.98f to 0.62f, 0.54f to 0.70f)
    drawPath(tip, lerp(body, Color.White, 0.60f))
    clipPath(tip) {
        drawRect(lerp(body, Color.Black, 0.65f), Offset(w * 0.86f, 0f), Size(w * 0.20f, h))
    }
    drawPath(tip, edge, style = Stroke(line, join = StrokeJoin.Round))
}

private fun DrawScope.drawBottleMarker(body: Color, edge: Color, line: Float) {
    val w = size.width
    val h = size.height
    // Bottle body with shoulder narrowing to the neck
    val shell = Path().apply {
        moveTo(0f, h * 0.22f)
        lineTo(w * 0.40f, h * 0.22f)
        cubicTo(w * 0.50f, h * 0.22f, w * 0.50f, h * 0.36f, w * 0.58f, h * 0.36f)
        lineTo(w * 0.58f, h * 0.64f)
        cubicTo(w * 0.50f, h * 0.64f, w * 0.50f, h * 0.78f, w * 0.40f, h * 0.78f)
        lineTo(0f, h * 0.78f)
        close()
    }
    drawPath(shell, body)
    drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.04f, h * 0.32f), Offset(w * 0.36f, h * 0.32f), strokeWidth = line, cap = StrokeCap.Round)
    drawPath(shell, edge, style = Stroke(line, join = StrokeJoin.Round))
    // White rounded cap / nib
    drawRoundRect(PenPaper, Offset(w * 0.58f, h * 0.34f), Size(w * 0.36f, h * 0.32f), CornerRadius(h * 0.12f))
    drawRoundRect(edge, Offset(w * 0.58f, h * 0.34f), Size(w * 0.36f, h * 0.32f), CornerRadius(h * 0.12f), style = Stroke(line))
}

private fun DrawScope.drawMaskTape(band: Color, edge: Color, line: Float) {
    val w = size.width
    val h = size.height
    val roll = lerp(band, Color.Black, 0.35f)
    val ring = lerp(band, Color.Black, 0.60f)
    // Spiral roll underneath, cut off by the cell bottom
    val cx = w * 0.30f
    val cy = h * 0.80f
    drawOval(roll, Offset(cx - w * 0.30f, cy - h * 0.22f), Size(w * 0.60f, h * 0.44f))
    for (k in 1..3) {
        val f = 1f - k * 0.22f
        drawOval(
            color = ring,
            topLeft = Offset(cx - w * 0.30f * f, cy - h * 0.22f * f),
            size = Size(w * 0.60f * f, h * 0.44f * f),
            style = Stroke(line * 0.8f)
        )
    }
    drawOval(Color(0xFF171717), Offset(cx - w * 0.05f, cy - h * 0.035f), Size(w * 0.10f, h * 0.07f))
    // Tape band with serrated torn right edge
    val top = h * 0.14f
    val bottom = h * 0.60f
    val steps = 5
    val step = (bottom - top) / steps
    val strip = Path().apply {
        moveTo(0f, top)
        lineTo(w * 0.66f, top)
        for (i in 0 until steps) {
            val y0 = top + step * i
            lineTo(w * 0.74f, y0 + step * 0.5f)
            lineTo(w * 0.66f, y0 + step)
        }
        lineTo(0f, bottom)
        close()
    }
    drawPath(strip, band)
    drawLine(Color.White.copy(alpha = 0.28f), Offset(0f, h * 0.22f), Offset(w * 0.64f, h * 0.22f), strokeWidth = line, cap = StrokeCap.Round)
    drawPath(strip, edge.copy(alpha = 0.50f), style = Stroke(line, join = StrokeJoin.Round))
}

/** Thin white-style "+" used by the toolbar's Add Pen slot (reference screenshot). */
@androidx.compose.runtime.Composable
internal fun ThinPlusIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val stroke = maxOf(1.5f * density, s * 0.09f)
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = s * 0.46f
        drawLine(tint, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}
