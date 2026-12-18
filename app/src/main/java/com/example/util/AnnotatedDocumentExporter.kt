package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.DocumentAnnotationEntity
import com.example.data.StudyDocumentEntity
import com.example.model.AnnotationLineStyle
import com.example.model.CanvasObjectKind
import com.example.model.DocumentViewerPrefs
import com.example.model.HighlightKind
import com.example.model.MaskTapeBox
import com.example.model.PageAnnotationsPayload
import com.example.model.ShapeKind
import com.example.model.StudyDocumentJsonCodec
import com.example.model.TextMarkupKind
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AnnotatedDocumentExporter {

    private fun parseHexColorSafe(hex: String, fallback: Int): Int {
        return runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
    }

    private fun stickerBadgeSpec(stickerRef: String): Triple<String, String, Int> {
        return when (stickerRef.uppercase()) {
            "REVISE" -> Triple("↻", "Revise", Color.rgb(219, 234, 254))
            "IMP" -> Triple("!", "Important", Color.rgb(254, 226, 226))
            "DOUBT" -> Triple("?", "Doubt", Color.rgb(243, 232, 255))
            "TICK" -> Triple("✓", "Done", Color.rgb(220, 252, 231))
            "MNEMONIC" -> Triple("✦", "Mnemonic", Color.rgb(254, 243, 199))
            else -> Triple("★", "High Yield", Color.rgb(254, 240, 138))
        }
    }

    fun drawAnnotationsOnAndroidCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        payload: PageAnnotationsPayload,
        masks: List<MaskTapeBox>,
        viewerPrefs: DocumentViewerPrefs,
        assetResolver: ((String) -> Bitmap?)? = null
    ) {
        val vis = viewerPrefs.effectiveVisibility()

        // 1. Highlights
        if (vis.highlights) {
            // Union per colour/opacity group: strokes are drawn opaque into one layer whose alpha is applied
            // once, so overlapping passes match the on-screen result and never darken in the exported PDF.
            payload.highlights
                .groupBy { it.colorHex.lowercase() to it.opacity.coerceIn(0.1f, 0.7f) }
                .forEach { (key, group) ->
                    val baseColor = parseHexColorSafe(group.first().colorHex, Color.YELLOW)
                    val opaque = Color.argb(255, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = opaque }
                    val layerAlpha = (key.second * 255f).toInt().coerceIn(1, 255)
                    val saveCount = canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), layerAlpha)
                    group.forEach { hl ->
                        if (hl.kind == HighlightKind.BOX && hl.rect != null) {
                            paint.style = Paint.Style.FILL
                            val r = hl.rect
                            canvas.drawRect(
                                r.x * width,
                                r.y * height,
                                (r.x + r.width) * width,
                                (r.y + r.height) * height,
                                paint
                            )
                        } else if (hl.points.isNotEmpty()) {
                            paint.style = Paint.Style.STROKE
                            paint.strokeCap = Paint.Cap.ROUND
                            paint.strokeJoin = Paint.Join.ROUND
                            paint.strokeWidth = (hl.strokeWidthNorm * width).coerceAtLeast(10f)
                            val path = Path()
                            hl.points.forEachIndexed { i, pt ->
                                val px = pt.x * width
                                val py = pt.y * height
                                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            canvas.drawPath(path, paint)
                        }
                    }
                    canvas.restoreToCount(saveCount)
                }
            payload.textMarkups.forEach { tm ->
                val baseColor = parseHexColorSafe(tm.colorHex, Color.YELLOW)
                val alpha = (tm.opacity.coerceIn(0.1f, 1.0f) * 255f).toInt()
                val argb = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                val lw = (tm.strokeWidthNorm * width).coerceAtLeast(3f)
                val rects = if (tm.quads.isNotEmpty()) {
                    tm.quads.map { q ->
                        RectF(
                            minOf(q.p1.x, q.p2.x, q.p3.x, q.p4.x) * width,
                            minOf(q.p1.y, q.p2.y, q.p3.y, q.p4.y) * height,
                            maxOf(q.p1.x, q.p2.x, q.p3.x, q.p4.x) * width,
                            maxOf(q.p1.y, q.p2.y, q.p3.y, q.p4.y) * height
                        )
                    }
                } else {
                    listOfNotNull(tm.rect?.let { r ->
                        RectF(r.x * width, r.y * height, (r.x + r.width) * width, (r.y + r.height) * height)
                    })
                }
                rects.forEach { rf ->
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = argb
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    when (tm.kind) {
                        TextMarkupKind.HIGHLIGHT -> {
                            paint.style = Paint.Style.FILL
                            if (tm.opacity >= 1f) {
                                paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DARKEN)
                            }
                            canvas.drawRect(rf, paint)
                        }
                        TextMarkupKind.UNDERLINE -> {
                            paint.style = Paint.Style.STROKE
                            paint.strokeWidth = lw
                            canvas.drawLine(rf.left, rf.bottom, rf.right, rf.bottom, paint)
                        }
                        TextMarkupKind.STRIKETHROUGH -> {
                            paint.style = Paint.Style.STROKE
                            paint.strokeWidth = lw
                            val midY = (rf.top + rf.bottom) * 0.5f
                            canvas.drawLine(rf.left, midY, rf.right, midY, paint)
                        }
                        TextMarkupKind.SQUIGGLY -> {
                            paint.style = Paint.Style.STROKE
                            paint.strokeWidth = max(1.8f, lw * 0.85f)
                            val path = Path()
                            val step = max(6f, lw * 2.2f)
                            val amp = max(2f, lw * 0.7f)
                            var curX = rf.left
                            var up = true
                            path.moveTo(curX, rf.bottom)
                            while (curX < rf.right) {
                                val nextX = min(rf.right, curX + step)
                                val midX = (curX + nextX) * 0.5f
                                path.lineTo(midX, if (up) rf.bottom - amp else rf.bottom + amp)
                                path.lineTo(nextX, rf.bottom)
                                curX = nextX
                                up = !up
                            }
                            canvas.drawPath(path, paint)
                        }
                    }
                }
            }
        }

        // 2. Ink strokes
        if (vis.ink) {
            payload.inkStrokes.forEach { st ->
                if (st.points.isEmpty()) return@forEach
                val baseColor = parseHexColorSafe(st.colorHex, Color.rgb(15, 118, 110))
                val alpha = (st.opacity.coerceIn(0.05f, 1.0f) * Color.alpha(baseColor)).toInt()
                val baseSw = (st.strokeWidthNorm * width).coerceAtLeast(2.5f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = baseSw
                    pathEffect = when (st.lineStyle) {
                        AnnotationLineStyle.DASHED -> DashPathEffect(floatArrayOf(baseSw * 3.5f, baseSw * 2.2f), 0f)
                        AnnotationLineStyle.DOTTED -> DashPathEffect(floatArrayOf(baseSw, baseSw * 2f), 0f)
                        AnnotationLineStyle.SOLID -> null
                    }
                }
                if (st.points.size == 1) {
                    val p = st.points.first()
                    val pr = st.pressures.firstOrNull()?.coerceIn(0.25f, 1.5f) ?: 1f
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(p.x * width, p.y * height, (baseSw * pr) / 2f, paint)
                } else if (st.pressureSensitivityEnabled && st.pressures.size == st.points.size && st.lineStyle == AnnotationLineStyle.SOLID) {
                    for (i in 1 until st.points.size) {
                        val a = st.points[i - 1]
                        val b = st.points[i]
                        val avgP = ((st.pressures[i - 1] + st.pressures[i]) * 0.5f).coerceIn(0f, 1f)
                        paint.strokeWidth = (baseSw * (0.55f + avgP * 0.9f)).coerceAtLeast(1.8f)
                        canvas.drawLine(a.x * width, a.y * height, b.x * width, b.y * height, paint)
                    }
                } else {
                    val path = Path()
                    st.points.forEachIndexed { i, pt ->
                        val px = pt.x * width
                        val py = pt.y * height
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }

        // 3. Geometric shapes (RECT, CIRCLE, TRIANGLE, PENTAGON, STRAIGHT_LINE, ARROW, CURVE_LINE, UNDERLINE)
        if (vis.shapes) {
            payload.shapes.forEach { sh ->
                val rawStroke = parseHexColorSafe(sh.colorHex, Color.rgb(2, 132, 199))
                val alphaFactor = sh.opacity.coerceIn(0.05f, 1.0f)
                val strokeArgb = Color.argb(
                    (alphaFactor * Color.alpha(rawStroke)).toInt(),
                    Color.red(rawStroke),
                    Color.green(rawStroke),
                    Color.blue(rawStroke)
                )
                val sw = (sh.strokeWidthNorm * width).coerceAtLeast(3f)
                val dashEffect = when (sh.lineStyle) {
                    AnnotationLineStyle.DASHED -> DashPathEffect(floatArrayOf(sw * 3.5f, sw * 2.2f), 0f)
                    AnnotationLineStyle.DOTTED -> DashPathEffect(floatArrayOf(sw, sw * 2f), 0f)
                    AnnotationLineStyle.SOLID -> null
                }
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = strokeArgb
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = sw
                    pathEffect = dashEffect
                }
                val fillPaintOrNull = sh.fillColorHex?.takeIf { it.isNotBlank() }?.let { hex ->
                    val rawFill = parseHexColorSafe(hex, Color.TRANSPARENT)
                    if (Color.alpha(rawFill) == 0) null else Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(
                            (alphaFactor * Color.alpha(rawFill)).toInt(),
                            Color.red(rawFill),
                            Color.green(rawFill),
                            Color.blue(rawFill)
                        )
                        style = Paint.Style.FILL
                    }
                }
                val rectF = RectF(
                    sh.rect.x * width,
                    sh.rect.y * height,
                    (sh.rect.x + sh.rect.width) * width,
                    (sh.rect.y + sh.rect.height) * height
                )
                when (sh.shape) {
                    ShapeKind.RECT, ShapeKind.AUTO -> {
                        fillPaintOrNull?.let { canvas.drawRect(rectF, it) }
                        canvas.drawRect(rectF, strokePaint)
                    }
                    ShapeKind.CIRCLE -> {
                        fillPaintOrNull?.let { canvas.drawOval(rectF, it) }
                        canvas.drawOval(rectF, strokePaint)
                    }
                    ShapeKind.TRIANGLE -> {
                        val tri = Path().apply {
                            moveTo(rectF.centerX(), rectF.top)
                            lineTo(rectF.right, rectF.bottom)
                            lineTo(rectF.left, rectF.bottom)
                            close()
                        }
                        fillPaintOrNull?.let { canvas.drawPath(tri, it) }
                        canvas.drawPath(tri, strokePaint)
                    }
                    ShapeKind.PENTAGON -> {
                        val cx = rectF.centerX()
                        val cy = rectF.centerY()
                        val rx = rectF.width() * 0.5f
                        val ry = rectF.height() * 0.5f
                        val pent = Path().apply {
                            for (i in 0 until 5) {
                                val a = -Math.PI / 2.0 + i * (2.0 * Math.PI / 5.0)
                                val px = cx + (rx * cos(a)).toFloat()
                                val py = cy + (ry * sin(a)).toFloat()
                                if (i == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        fillPaintOrNull?.let { canvas.drawPath(pent, it) }
                        canvas.drawPath(pent, strokePaint)
                    }
                    ShapeKind.STRAIGHT_LINE -> {
                        val sx = (sh.start?.x ?: sh.rect.x) * width
                        val sy = (sh.start?.y ?: sh.rect.y) * height
                        val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * width
                        val ey = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * height
                        canvas.drawLine(sx, sy, ex, ey, strokePaint)
                    }
                    ShapeKind.CURVE_LINE -> {
                        val sx = (sh.start?.x ?: sh.rect.x) * width
                        val sy = (sh.start?.y ?: sh.rect.y) * height
                        val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * width
                        val ey = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * height
                        val ctrl = sh.points.firstOrNull()
                        val cx = if (ctrl != null) ctrl.x * width else (sx + ex) * 0.5f
                        val cy = if (ctrl != null) ctrl.y * height else min(sy, ey) - kotlin.math.abs(ex - sx) * 0.25f
                        val path = Path().apply {
                            moveTo(sx, sy)
                            quadTo(cx, cy, ex, ey)
                        }
                        canvas.drawPath(path, strokePaint)
                    }
                    ShapeKind.ARROW -> {
                        val sx = (sh.start?.x ?: sh.rect.x) * width
                        val sy = (sh.start?.y ?: sh.rect.y) * height
                        val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * width
                        val ey = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * height
                        canvas.drawLine(sx, sy, ex, ey, strokePaint)
                        val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                        val headLen = (sw * 4.2f).coerceAtLeast(14f)
                        val arrowPath = Path().apply {
                            moveTo(ex, ey)
                            lineTo(
                                ex - (headLen * cos(angle - Math.PI / 6.0)).toFloat(),
                                ey - (headLen * sin(angle - Math.PI / 6.0)).toFloat()
                            )
                            lineTo(
                                ex - (headLen * cos(angle + Math.PI / 6.0)).toFloat(),
                                ey - (headLen * sin(angle + Math.PI / 6.0)).toFloat()
                            )
                            close()
                        }
                        val arrowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            this.color = strokeArgb
                            style = Paint.Style.FILL
                        }
                        canvas.drawPath(arrowPath, arrowFill)
                    }
                    ShapeKind.UNDERLINE -> {
                        val sx = (sh.start?.x ?: sh.rect.x) * width
                        val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * width
                        val uy = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * height
                        canvas.drawLine(sx, uy, ex, uy, strokePaint)
                    }
                }
            }

            // 3b. Canvas objects (IMAGE_OBJECT, STICKER, TEXT_BOX)
            if (payload.canvasObjects.isNotEmpty()) {
                payload.canvasObjects.forEach { obj ->
                    val ox = obj.rect.x * width
                    val oy = obj.rect.y * height
                    val ow = max(8f, obj.rect.width * width)
                    val oh = max(8f, obj.rect.height * height)
                    val alpha = (obj.opacity.coerceIn(0.05f, 1.0f) * 255f).toInt()
                    val objRect = RectF(ox, oy, ox + ow, oy + oh)

                    canvas.save()
                    if (obj.rotationDeg != 0f) {
                        canvas.rotate(obj.rotationDeg, objRect.centerX(), objRect.centerY())
                    }
                    when (obj.kind) {
                        CanvasObjectKind.IMAGE_OBJECT -> {
                            val bmp = if (obj.assetRef.isNotBlank()) assetResolver?.invoke(obj.assetRef) else null
                            if (bmp != null && !bmp.isRecycled) {
                                val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                                    this.alpha = alpha
                                }
                                canvas.drawBitmap(bmp, null, objRect, imgPaint)
                            } else {
                                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = Color.argb((alpha * 0.85f).toInt(), 226, 232, 240)
                                    style = Paint.Style.FILL
                                }
                                val bdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    val base = parseHexColorSafe(obj.colorHex, Color.rgb(100, 116, 139))
                                    color = Color.argb(alpha, Color.red(base), Color.green(base), Color.blue(base))
                                    style = Paint.Style.STROKE
                                    strokeWidth = max(1.5f, width * 0.002f)
                                }
                                canvas.drawRect(objRect, bgPaint)
                                canvas.drawRect(objRect, bdPaint)
                            }
                        }
                        CanvasObjectKind.STICKER -> {
                            val (glyph, label, bgColor) = stickerBadgeSpec(obj.assetRef)
                            val text = "$glyph $label"
                            val fs = max(13f, width * 0.015f)
                            val tPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(alpha, 15, 23, 42)
                                textSize = fs
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            }
                            val padX = max(10f, fs * 0.7f)
                            val padY = max(6f, fs * 0.45f)
                            val bw = max(ow, tPaint.measureText(text) + padX * 2f)
                            val bh = max(28f, fs + padY * 2f)
                            val pillRect = RectF(ox, oy, ox + bw, oy + bh)
                            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(alpha, Color.red(bgColor), Color.green(bgColor), Color.blue(bgColor))
                                style = Paint.Style.FILL
                            }
                            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(alpha, 15, 23, 42)
                                style = Paint.Style.STROKE
                                strokeWidth = 1.8f
                            }
                            canvas.drawRoundRect(pillRect, 8f, 8f, bgPaint)
                            canvas.drawRoundRect(pillRect, 8f, 8f, borderPaint)
                            canvas.drawText(text, ox + padX, oy + bh * 0.5f + fs * 0.35f, tPaint)
                        }
                        CanvasObjectKind.TEXT_BOX -> {
                            val fs = max(13f, width * 0.016f)
                            val rawStroke = parseHexColorSafe(obj.colorHex, Color.rgb(15, 23, 42))
                            val tPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(alpha, Color.red(rawStroke), Color.green(rawStroke), Color.blue(rawStroke))
                                textSize = fs
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            }
                            val content = obj.text.trim().ifBlank { "Text" }.take(240)
                            val padX = max(8f, fs * 0.6f)
                            val padY = max(6f, fs * 0.45f)
                            val bw = max(96f, ow)
                            val innerW = (bw - padX * 2f).toInt().coerceAtLeast(40)
                            val staticLayout = StaticLayout.Builder
                                .obtain(content, 0, content.length, tPaint, innerW)
                                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                                .setIncludePad(false)
                                .build()
                            val bh = max(oh, staticLayout.height + padY * 2f)
                            val boxRect = RectF(ox, oy, ox + bw, oy + bh)
                            val fillRaw = obj.fillColorHex?.takeIf { it.isNotBlank() }?.let {
                                parseHexColorSafe(it, Color.argb(235, 255, 255, 255))
                            } ?: Color.argb(235, 255, 255, 255)
                            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(
                                    ((alpha / 255f) * Color.alpha(fillRaw)).toInt(),
                                    Color.red(fillRaw),
                                    Color.green(fillRaw),
                                    Color.blue(fillRaw)
                                )
                                style = Paint.Style.FILL
                            }
                            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(alpha, Color.red(rawStroke), Color.green(rawStroke), Color.blue(rawStroke))
                                style = Paint.Style.STROKE
                                strokeWidth = max(1.8f, obj.strokeWidthNorm * width)
                            }
                            canvas.drawRoundRect(boxRect, 6f, 6f, bgPaint)
                            canvas.drawRoundRect(boxRect, 6f, 6f, borderPaint)
                            canvas.translate(ox + padX, oy + padY)
                            staticLayout.draw(canvas)
                        }
                        else -> Unit
                    }
                    canvas.restore()
                }
            }
        }

        // 4. Text notes
        if (vis.textNotes) {
            val fontSize = (width * 0.017f).coerceAtLeast(16f)
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = fontSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.rgb(146, 64, 14)
            }
            payload.textNotes.forEach { note ->
                val text = note.text.trim().ifBlank { "Note" }.take(180)
                val maxW = (width * 0.45f).toInt().coerceAtLeast(140)
                val staticLayout = StaticLayout.Builder
                    .obtain(text, 0, text.length, textPaint, maxW)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false)
                    .build()

                val pad = (fontSize * 0.55f).coerceAtLeast(8f)
                val contentW = (0 until staticLayout.lineCount)
                    .maxOfOrNull { staticLayout.getLineWidth(it) }
                    ?.coerceAtLeast(60f) ?: 80f
                val boxW = contentW + pad * 2f
                val boxH = staticLayout.height + pad * 2f
                val x = (note.position.x * width).coerceIn(6f, (width - boxW - 6f).coerceAtLeast(6f))
                val y = (note.position.y * height).coerceIn(6f, (height - boxH - 6f).coerceAtLeast(6f))

                bgPaint.color = parseHexColorSafe(note.colorHex, Color.rgb(254, 240, 138))
                val boxRect = RectF(x, y, x + boxW, y + boxH)
                canvas.drawRoundRect(boxRect, 8f, 8f, bgPaint)
                canvas.drawRoundRect(boxRect, 8f, 8f, borderPaint)

                canvas.save()
                canvas.translate(x + pad, y + pad)
                staticLayout.draw(canvas)
                canvas.restore()
            }
        }

        // 5. Unrevealed Mask Tape boxes
        if (vis.masks) {
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val maskBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.rgb(56, 189, 248)
                strokeWidth = (width * 0.0022f).coerceAtLeast(2f)
            }
            val maskText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(248, 250, 252)
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            masks.filter { !it.isRevealed }.forEach { m ->
                val mx = m.rect.x * width
                val my = m.rect.y * height
                val mw = m.rect.width * width
                val mh = m.rect.height * height
                maskPaint.color = parseHexColorSafe(m.colorHex, Color.rgb(15, 23, 42))
                val rect = RectF(mx, my, mx + mw, my + mh)
                val isTextTape = m.id.startsWith("texttape_")
                if (isTextTape) {
                    val tooth = minOf(mh * 0.16f, mw * 0.2f)
                    val torn = android.graphics.Path().apply {
                        moveTo(rect.left, rect.top)
                        lineTo(rect.right, rect.top)
                        for (i in 1..6) lineTo(if (i % 2 == 1) rect.right - tooth else rect.right, rect.top + mh * i / 6f)
                        lineTo(rect.left, rect.bottom)
                        close()
                    }
                    val edge = Paint(maskBorder).apply {
                        color = Color.rgb(135, 15, 16)
                        strokeJoin = Paint.Join.ROUND
                    }
                    canvas.drawPath(torn, maskPaint)
                    canvas.drawPath(torn, edge)
                } else {
                    canvas.drawRoundRect(rect, 6f, 6f, maskPaint)
                    canvas.drawRoundRect(rect, 6f, 6f, maskBorder)
                }
                if (!isTextTape && mw > 56f && mh > 22f) {
                    maskText.textSize = (mh * 0.42f).coerceIn(12f, 22f)
                    val label = m.label.ifBlank { "MASKED" }
                    canvas.drawText(label, rect.centerX(), rect.centerY() + maskText.textSize * 0.35f, maskText)
                }
            }
        }
    }

    suspend fun exportToStream(
        context: Context,
        document: StudyDocumentEntity,
        annotationsByPage: Map<Int, DocumentAnnotationEntity>,
        output: OutputStream,
        targetWidthPx: Int = 1200,
        password: String? = null,
        includeAnnotations: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val file = AppPrivateDocumentStore.resolvePrivateFile(context, document.storageRef)
        val viewerPrefs = StudyDocumentJsonCodec.parseViewerPrefs(document.viewerPrefsJson)
        val pdfDocument = PdfDocument()
        val cachedAssetBitmaps = mutableMapOf<String, Bitmap?>()
        val resolveAssetBitmap: (String) -> Bitmap? = { rawRef ->
            val safeRef = AppPrivateDocumentStore.sanitizeAssetRef(rawRef)
            if (safeRef == null) {
                null
            } else {
                cachedAssetBitmaps.getOrPut(safeRef) {
                    runCatching {
                        val assetFile = AppPrivateDocumentStore.resolvePrivateAssetFile(context, safeRef)
                        if (!assetFile.exists() || !assetFile.isFile) {
                            null
                        } else {
                            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeFile(assetFile.absolutePath, opts)
                            var sample = 1
                            while ((opts.outWidth / sample) > AppPrivateDocumentStore.MAX_CANVAS_IMAGE_DIM_PX * 2 ||
                                (opts.outHeight / sample) > AppPrivateDocumentStore.MAX_CANVAS_IMAGE_DIM_PX * 2
                            ) {
                                sample *= 2
                            }
                            BitmapFactory.decodeFile(
                                assetFile.absolutePath,
                                BitmapFactory.Options().apply {
                                    inSampleSize = sample
                                    inPreferredConfig = Bitmap.Config.ARGB_8888
                                }
                            )
                        }
                    }.getOrNull()
                }
            }
        }
        try {
            val totalPages = document.pageCount.coerceAtLeast(1)
            for (pageIdx in 0 until totalPages) {
                val baseBitmap = StudyDocumentRenderer.renderPage(
                    docId = document.id,
                    file = file,
                    mimeType = document.mimeType,
                    pageNumber = pageIdx,
                    targetWidthPx = targetWidthPx,
                    cache = null,
                    password = password
                )
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(
                        baseBitmap.width.coerceAtLeast(1),
                        baseBitmap.height.coerceAtLeast(1),
                        pageIdx + 1
                    ).create()
                    val page = pdfDocument.startPage(pageInfo)
                    page.canvas.drawBitmap(baseBitmap, 0f, 0f, null)

                    if (includeAnnotations) {
                        val entity = annotationsByPage[pageIdx]
                        val payload = StudyDocumentJsonCodec.parsePageAnnotations(entity?.annotationsJson)
                        val masks = StudyDocumentJsonCodec.parseMasks(entity?.masksJson)
                        drawAnnotationsOnAndroidCanvas(
                            canvas = page.canvas,
                            width = baseBitmap.width.toFloat(),
                            height = baseBitmap.height.toFloat(),
                            payload = payload,
                            masks = masks,
                            viewerPrefs = viewerPrefs,
                            assetResolver = resolveAssetBitmap
                        )
                    }
                    pdfDocument.finishPage(page)
                } finally {
                    if (!baseBitmap.isRecycled) baseBitmap.recycle()
                }
            }
            pdfDocument.writeTo(output)
        } finally {
            cachedAssetBitmaps.values.forEach { bmp ->
                if (bmp != null && !bmp.isRecycled) bmp.recycle()
            }
            pdfDocument.close()
        }
    }

    suspend fun exportToShareUri(
        context: Context,
        document: StudyDocumentEntity,
        annotationsByPage: Map<Int, DocumentAnnotationEntity>,
        password: String? = null,
        includeAnnotations: Boolean = true
    ): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "annotated_exports")
        if (!dir.exists()) dir.mkdirs()
        val safeBase = document.title
            .substringBeforeLast('.')
            .replace(Regex("""[^A-Za-z0-9._-]+"""), "_")
            .trim('_')
            .ifBlank { "study_document" }
            .take(64)
        val outFile = File(dir, "${safeBase}_annotated_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { fos ->
            exportToStream(
                context = context,
                document = document,
                annotationsByPage = annotationsByPage,
                output = fos,
                password = password,
                includeAnnotations = includeAnnotations
            )
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }
}
