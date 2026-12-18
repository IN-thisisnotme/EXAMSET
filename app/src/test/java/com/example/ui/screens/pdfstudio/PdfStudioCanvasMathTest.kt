package com.example.ui.screens.pdfstudio

import com.example.model.CanvasObjectAnnotation
import com.example.model.CanvasObjectKind
import com.example.model.HighlightAnnotation
import com.example.model.HighlightKind
import com.example.model.InkStrokeAnnotation
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.ShapeBoxAnnotation
import com.example.model.ShapeKind
import com.example.model.TextNoteAnnotation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfStudioCanvasMathTest {

    @Test
    fun snapToStraightLine_reducesMultiPointStrokeToEndpoints() {
        val raw = listOf(
            NormalizedPoint(0.1f, 0.2f),
            NormalizedPoint(0.3f, 0.25f),
            NormalizedPoint(0.5f, 0.18f),
            NormalizedPoint(0.8f, 0.2f)
        )
        val snapped = PdfStudioCanvasMath.snapToStraightLine(raw)
        assertEquals(2, snapped.size)
        assertEquals(raw.first(), snapped.first())
        assertEquals(raw.last(), snapped.last())
    }

    @Test
    fun partialErasePolyline_splitsHorizontalLineIntoTwoPieces() {
        val stroke = listOf(
            NormalizedPoint(0.1f, 0.5f),
            NormalizedPoint(0.9f, 0.5f)
        )
        val pieces = PdfStudioCanvasMath.partialErasePolyline(
            points = stroke,
            center = NormalizedPoint(0.5f, 0.5f),
            radiusNorm = 0.08f
        )
        assertEquals(2, pieces.size)
        assertEquals(0.1f, pieces[0].first().x, 0.001f)
        assertEquals(0.42f, pieces[0].last().x, 0.005f)
        assertEquals(0.58f, pieces[1].first().x, 0.005f)
        assertEquals(0.9f, pieces[1].last().x, 0.001f)
    }

    @Test
    fun partialErasePolyline_dropsLineCompletelyInsideEraserAndKeepsUnhitLine() {
        val shortLine = listOf(
            NormalizedPoint(0.49f, 0.5f),
            NormalizedPoint(0.51f, 0.5f)
        )
        assertTrue(
            PdfStudioCanvasMath.partialErasePolyline(
                shortLine,
                NormalizedPoint(0.5f, 0.5f),
                0.08f
            ).isEmpty()
        )

        val farLine = listOf(
            NormalizedPoint(0.1f, 0.1f),
            NormalizedPoint(0.4f, 0.1f)
        )
        val intact = PdfStudioCanvasMath.partialErasePolyline(
            farLine,
            NormalizedPoint(0.5f, 0.8f),
            0.05f
        )
        assertEquals(1, intact.size)
        assertEquals(2, intact[0].size)
    }

    @Test
    fun recognizeAutoShape_detectsCircleTriangleRectPentagonStraightAndCurve() {
        // Circle (36 points around radius 0.15)
        val circlePts = (0..36).map { i ->
            val ang = (2.0 * PI * i / 36.0)
            NormalizedPoint(
                (0.5 + 0.15 * cos(ang)).toFloat(),
                (0.5 + 0.15 * sin(ang)).toFloat()
            )
        }
        assertEquals(ShapeKind.CIRCLE, PdfStudioCanvasMath.recognizeAutoShape(circlePts).shapeKind)

        // Triangle
        val triPts = listOf(
            NormalizedPoint(0.5f, 0.2f),
            NormalizedPoint(0.6f, 0.35f),
            NormalizedPoint(0.7f, 0.5f),
            NormalizedPoint(0.5f, 0.5f),
            NormalizedPoint(0.3f, 0.5f),
            NormalizedPoint(0.4f, 0.35f),
            NormalizedPoint(0.5f, 0.2f)
        )
        assertEquals(ShapeKind.TRIANGLE, PdfStudioCanvasMath.recognizeAutoShape(triPts).shapeKind)

        // Rectangle
        val rectPts = listOf(
            NormalizedPoint(0.2f, 0.2f),
            NormalizedPoint(0.4f, 0.2f),
            NormalizedPoint(0.6f, 0.2f),
            NormalizedPoint(0.6f, 0.5f),
            NormalizedPoint(0.4f, 0.5f),
            NormalizedPoint(0.2f, 0.5f),
            NormalizedPoint(0.2f, 0.35f),
            NormalizedPoint(0.2f, 0.2f)
        )
        assertEquals(ShapeKind.RECT, PdfStudioCanvasMath.recognizeAutoShape(rectPts).shapeKind)

        // Pentagon
        val pentPts = (0..5).map { i ->
            val ang = -PI / 2.0 + (2.0 * PI * i / 5.0)
            NormalizedPoint(
                (0.5 + 0.2 * cos(ang)).toFloat(),
                (0.5 + 0.2 * sin(ang)).toFloat()
            )
        }
        assertEquals(ShapeKind.PENTAGON, PdfStudioCanvasMath.recognizeAutoShape(pentPts).shapeKind)

        // Straight Line (diagonal so it does not trigger flat-horizontal UNDERLINE snapping)
        val linePts = listOf(
            NormalizedPoint(0.1f, 0.2f),
            NormalizedPoint(0.3f, 0.3f),
            NormalizedPoint(0.5f, 0.4f),
            NormalizedPoint(0.7f, 0.5f)
        )
        assertEquals(ShapeKind.STRAIGHT_LINE, PdfStudioCanvasMath.recognizeAutoShape(linePts).shapeKind)

        // Flat Horizontal Underline
        val underlinePts = listOf(
            NormalizedPoint(0.1f, 0.2f),
            NormalizedPoint(0.3f, 0.2f),
            NormalizedPoint(0.6f, 0.2f),
            NormalizedPoint(0.8f, 0.2f)
        )
        val underlineGeo = PdfStudioCanvasMath.recognizeAutoShape(underlinePts)
        assertEquals(ShapeKind.UNDERLINE, underlineGeo.shapeKind)
        assertEquals(0.2f, underlineGeo.start.y, 0.001f)
        assertEquals(0.2f, underlineGeo.end.y, 0.001f)

        // Curve Line
        val curvePts = listOf(
            NormalizedPoint(0.1f, 0.6f),
            NormalizedPoint(0.3f, 0.35f),
            NormalizedPoint(0.5f, 0.25f),
            NormalizedPoint(0.7f, 0.35f),
            NormalizedPoint(0.9f, 0.6f)
        )
        val curveGeo = PdfStudioCanvasMath.recognizeAutoShape(curvePts)
        assertEquals(ShapeKind.CURVE_LINE, curveGeo.shapeKind)
        assertNotNull(curveGeo.controlPoint)
    }

    @Test
    fun lassoOperations_selectTranslateDuplicateRecolorAndDeleteAcrossLayers() {
        val payload = PageAnnotationsPayload(
            inkStrokes = listOf(
                InkStrokeAnnotation(
                    id = "ink_in",
                    colorHex = "#000000",
                    strokeWidthNorm = 0.003f,
                    points = listOf(NormalizedPoint(0.25f, 0.25f), NormalizedPoint(0.35f, 0.35f))
                ),
                InkStrokeAnnotation(
                    id = "ink_out",
                    colorHex = "#000000",
                    strokeWidthNorm = 0.003f,
                    points = listOf(NormalizedPoint(0.85f, 0.85f), NormalizedPoint(0.92f, 0.90f))
                )
            ),
            highlights = listOf(
                HighlightAnnotation(
                    id = "hl_in",
                    kind = HighlightKind.BOX,
                    colorHex = "#FFFF00",
                    rect = NormalizedRect(0.22f, 0.22f, 0.1f, 0.05f)
                )
            ),
            shapes = listOf(
                ShapeBoxAnnotation(
                    id = "sh_in",
                    shape = ShapeKind.RECT,
                    rect = NormalizedRect(0.3f, 0.3f, 0.1f, 0.1f),
                    colorHex = "#000000",
                    strokeWidthNorm = 0.003f
                )
            ),
            textNotes = listOf(
                TextNoteAnnotation(
                    id = "note_in",
                    position = NormalizedPoint(0.32f, 0.32f),
                    text = "Key Point",
                    isMinimized = true
                )
            ),
            canvasObjects = listOf(
                CanvasObjectAnnotation(
                    id = "stk_in",
                    kind = CanvasObjectKind.STICKER,
                    rect = NormalizedRect(0.26f, 0.26f, 0.08f, 0.05f),
                    assetRef = "STAR"
                )
            )
        )
        val masks = listOf(
            MaskTapeBox(id = "mask_in", rect = NormalizedRect(0.28f, 0.28f, 0.06f, 0.04f))
        )

        val lassoPoly = listOf(
            NormalizedPoint(0.15f, 0.15f),
            NormalizedPoint(0.55f, 0.15f),
            NormalizedPoint(0.55f, 0.55f),
            NormalizedPoint(0.15f, 0.55f)
        )

        val sel = PdfLassoOperations.computeSelection(lassoPoly, payload, masks)
        assertFalse(sel.isEmpty)
        assertEquals(setOf("ink_in"), sel.inkIds)
        assertEquals(setOf("hl_in"), sel.highlightIds)
        assertEquals(setOf("sh_in"), sel.shapeIds)
        assertEquals(setOf("note_in"), sel.noteIds)
        assertEquals(setOf("stk_in"), sel.canvasObjectIds)
        assertEquals(setOf("mask_in"), sel.maskIds)
        assertNotNull(sel.bounds)

        val (translatedPayload, translatedMasks) =
            PdfLassoOperations.translateSelection(payload, masks, sel, 0.1f, 0.1f)
        assertEquals(0.35f, translatedPayload.inkStrokes.first { it.id == "ink_in" }.points.first().x, 0.001f)
        assertEquals(0.85f, translatedPayload.inkStrokes.first { it.id == "ink_out" }.points.first().x, 0.001f)
        assertEquals(0.38f, translatedMasks.first().rect.x, 0.001f)

        var seq = 0
        val (dupPayload, dupMasks) =
            PdfLassoOperations.duplicateSelection(payload, masks, sel) { "${it}_dup_${++seq}" }
        assertEquals(3, dupPayload.inkStrokes.size)
        assertEquals(2, dupPayload.canvasObjects.size)
        assertEquals(2, dupMasks.size)

        val recolored = PdfLassoOperations.recolorSelection(payload, sel, "#DC2626")
        assertEquals("#DC2626", recolored.inkStrokes.first { it.id == "ink_in" }.colorHex)
        assertEquals("#000000", recolored.inkStrokes.first { it.id == "ink_out" }.colorHex)

        val (delPayload, delMasks) = PdfLassoOperations.deleteSelection(payload, masks, sel)
        assertEquals(1, delPayload.inkStrokes.size)
        assertEquals("ink_out", delPayload.inkStrokes.first().id)
        assertTrue(delPayload.canvasObjects.isEmpty())
        assertTrue(delMasks.isEmpty())
    }

    private fun edgePoints(vs: List<Pair<Float, Float>>, perEdge: Int = 30): List<NormalizedPoint> {
        val out = mutableListOf<NormalizedPoint>()
        val ring = vs + vs.first()
        for (e in 0 until ring.size - 1) {
            val (ax, ay) = ring[e]
            val (bx, by) = ring[e + 1]
            for (i in 0 until perEdge) {
                val t = i / perEdge.toFloat()
                out += NormalizedPoint(ax + (bx - ax) * t, ay + (by - ay) * t)
            }
        }
        return out
    }

    @Test
    fun recognizeAutoShape_rectangleWithOvershootIsStillRectangle() {
        val base = edgePoints(listOf(0.30f to 0.30f, 0.60f to 0.30f, 0.60f to 0.50f, 0.30f to 0.50f))
        // The pen keeps going past the start point along the first edge (typical when closing a rectangle).
        val withOvershoot = base + base.take(8)
        assertEquals(ShapeKind.RECT, PdfStudioCanvasMath.recognizeAutoShape(withOvershoot).shapeKind)
    }

    @Test
    fun recognizeAutoShape_squareAndTriangleWithOvershootKeepTheirKind() {
        val sq = edgePoints(listOf(0.30f to 0.30f, 0.50f to 0.30f, 0.50f to 0.50f, 0.30f to 0.50f))
        assertEquals(ShapeKind.RECT, PdfStudioCanvasMath.recognizeAutoShape(sq + sq.take(8)).shapeKind)
        val tri = edgePoints(listOf(0.40f to 0.30f, 0.55f to 0.55f, 0.25f to 0.55f))
        assertEquals(ShapeKind.TRIANGLE, PdfStudioCanvasMath.recognizeAutoShape(tri + tri.take(8)).shapeKind)
    }
}
