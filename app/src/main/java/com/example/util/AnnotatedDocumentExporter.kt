package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
import com.example.model.DocumentViewerPrefs
import com.example.model.HighlightKind
import com.example.model.MaskTapeBox
import com.example.model.PageAnnotationsPayload
import com.example.model.ShapeKind
import com.example.model.StudyDocumentJsonCodec
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AnnotatedDocumentExporter {

    private fun parseHexColorSafe(hex: String, fallback: Int): Int {
        return runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
    }

    fun drawAnnotationsOnAndroidCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        payload: PageAnnotationsPayload,
        masks: List<MaskTapeBox>,
        viewerPrefs: DocumentViewerPrefs
    ) {
        val vis = viewerPrefs.effectiveVisibility()

        // 1. Highlights
        if (vis.highlights) {
            payload.highlights.forEach { hl ->
                val baseColor = parseHexColorSafe(hl.colorHex, Color.YELLOW)
                val alpha = (hl.opacity.coerceIn(0.1f, 0.7f) * 255f).toInt()
                val argb = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = argb }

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
        }

        // 2. Ink strokes
        if (vis.ink) {
            payload.inkStrokes.forEach { st ->
                if (st.points.isEmpty()) return@forEach
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = parseHexColorSafe(st.colorHex, Color.rgb(15, 118, 110))
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = (st.strokeWidthNorm * width).coerceAtLeast(2.5f)
                }
                if (st.points.size == 1) {
                    val p = st.points.first()
                    canvas.drawPoint(p.x * width, p.y * height, paint)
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

        // 3. Geometric shapes (RECT, CIRCLE, ARROW, UNDERLINE)
        if (vis.shapes) {
            payload.shapes.forEach { sh ->
                val color = parseHexColorSafe(sh.colorHex, Color.rgb(2, 132, 199))
                val sw = (sh.strokeWidthNorm * width).coerceAtLeast(3f)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = sw
                }
                val rectF = RectF(
                    sh.rect.x * width,
                    sh.rect.y * height,
                    (sh.rect.x + sh.rect.width) * width,
                    (sh.rect.y + sh.rect.height) * height
                )
                when (sh.shape) {
                    ShapeKind.RECT -> canvas.drawRect(rectF, strokePaint)
                    ShapeKind.CIRCLE -> canvas.drawOval(rectF, strokePaint)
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
                        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            this.color = color
                            style = Paint.Style.FILL
                        }
                        canvas.drawPath(arrowPath, fillPaint)
                    }
                    ShapeKind.UNDERLINE -> {
                        val sx = (sh.start?.x ?: sh.rect.x) * width
                        val ex = (sh.end?.x ?: (sh.rect.x + sh.rect.width)) * width
                        val uy = (sh.end?.y ?: (sh.rect.y + sh.rect.height)) * height
                        canvas.drawLine(sx, uy, ex, uy, strokePaint)
                    }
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
                canvas.drawRoundRect(rect, 6f, 6f, maskPaint)
                canvas.drawRoundRect(rect, 6f, 6f, maskBorder)
                if (mw > 56f && mh > 22f) {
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
        password: String? = null
    ) = withContext(Dispatchers.IO) {
        val file = AppPrivateDocumentStore.resolvePrivateFile(context, document.storageRef)
        val viewerPrefs = StudyDocumentJsonCodec.parseViewerPrefs(document.viewerPrefsJson)
        val pdfDocument = PdfDocument()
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

                    val entity = annotationsByPage[pageIdx]
                    val payload = StudyDocumentJsonCodec.parsePageAnnotations(entity?.annotationsJson)
                    val masks = StudyDocumentJsonCodec.parseMasks(entity?.masksJson)
                    drawAnnotationsOnAndroidCanvas(
                        canvas = page.canvas,
                        width = baseBitmap.width.toFloat(),
                        height = baseBitmap.height.toFloat(),
                        payload = payload,
                        masks = masks,
                        viewerPrefs = viewerPrefs
                    )
                    pdfDocument.finishPage(page)
                } finally {
                    if (!baseBitmap.isRecycled) baseBitmap.recycle()
                }
            }
            pdfDocument.writeTo(output)
        } finally {
            pdfDocument.close()
        }
    }

    suspend fun exportToShareUri(
        context: Context,
        document: StudyDocumentEntity,
        annotationsByPage: Map<Int, DocumentAnnotationEntity>,
        password: String? = null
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
            exportToStream(context, document, annotationsByPage, fos, password = password)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }
}
