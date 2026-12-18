package com.example.ui.screens.pdfstudio

import com.example.model.InkStrokeAnnotation
import com.example.model.NormalizedPoint
import com.example.model.PageAnnotationsPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chunk 4F-3: lasso scaling and stroke-width resize. */
class PdfLassoResizeTest {

    private fun stroke(id: String, width: Float, vararg pts: Pair<Float, Float>) =
        InkStrokeAnnotation(id = id, strokeWidthNorm = width, points = pts.map { NormalizedPoint(it.first, it.second) })

    private val selection = PdfLassoSelectionSet(inkIds = setOf("a"))

    @Test
    fun `scaling grows about the centre and leaves unselected strokes alone`() {
        val payload = PageAnnotationsPayload(
            inkStrokes = listOf(stroke("a", 0.004f, 0.4f to 0.4f, 0.6f to 0.6f), stroke("b", 0.004f, 0.1f to 0.1f))
        )
        val (next, _) = PdfLassoOperations.scaleSelection(payload, emptyList(), selection, 2f)
        val pts = next.inkStrokes[0].points
        assertEquals(0.3f, pts[0].x, 1e-4f)
        assertEquals(0.7f, pts[1].y, 1e-4f)
        assertEquals(payload.inkStrokes[1], next.inkStrokes[1])
    }

    @Test
    fun `scaled group stays on the page without distortion`() {
        val payload = PageAnnotationsPayload(
            inkStrokes = listOf(stroke("a", 0.004f, 0.0f to 0.0f, 0.4f to 0.2f))
        )
        val (next, _) = PdfLassoOperations.scaleSelection(payload, emptyList(), selection, 10f)
        val pts = next.inkStrokes[0].points
        assertTrue(pts.all { it.x in 0f..1f && it.y in 0f..1f })
        assertEquals(1f, pts[1].x - pts[0].x, 1e-4f)
        assertEquals(0.5f, pts[1].y - pts[0].y, 1e-4f)
    }

    @Test
    fun `stroke width changes are bounded and never move the wrong way`() {
        val payload = PageAnnotationsPayload(inkStrokes = listOf(stroke("a", 0.045f, 0.2f to 0.2f)))
        val thicker = PdfLassoOperations.scaleSelectionStrokeWidth(payload, selection, 1.25f)
        assertEquals(0.05f, thicker.inkStrokes[0].strokeWidthNorm, 1e-6f)

        val wide = PageAnnotationsPayload(inkStrokes = listOf(stroke("a", 0.09f, 0.2f to 0.2f)))
        val stillWide = PdfLassoOperations.scaleSelectionStrokeWidth(wide, selection, 1.25f)
        assertEquals(0.09f, stillWide.inkStrokes[0].strokeWidthNorm, 1e-6f)
    }
}
