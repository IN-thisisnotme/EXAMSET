package com.example.ui.screens.pdfstudio

import org.junit.Assert.assertEquals
import org.junit.Test

class PdfStudioInspectorDetentTest {
    @Test
    fun portraitStepsThroughAllThreeHeights() {
        assertEquals(InspectorDetent.HALF, InspectorDetent.opening(landscape = false))
        assertEquals(InspectorDetent.FULL, InspectorDetent.HALF.swiped(up = true, landscape = false))
        assertEquals(InspectorDetent.HALF, InspectorDetent.FULL.swiped(up = false, landscape = false))
        assertEquals(InspectorDetent.PEEK, InspectorDetent.HALF.swiped(up = false, landscape = false))
        assertEquals(InspectorDetent.HALF, InspectorDetent.PEEK.swiped(up = true, landscape = false))
        assertEquals(null, InspectorDetent.PEEK.swiped(up = false, landscape = false))
    }

    @Test
    fun landscapeSkipsHalf() {
        assertEquals(InspectorDetent.FULL, InspectorDetent.opening(landscape = true))
        assertEquals(InspectorDetent.FULL, InspectorDetent.HALF.fitted(landscape = true))
        assertEquals(InspectorDetent.PEEK, InspectorDetent.FULL.swiped(up = false, landscape = true))
        assertEquals(InspectorDetent.FULL, InspectorDetent.PEEK.swiped(up = true, landscape = true))
    }
}
