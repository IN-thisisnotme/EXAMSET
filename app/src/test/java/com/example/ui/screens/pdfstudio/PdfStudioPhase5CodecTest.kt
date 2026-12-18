package com.example.ui.screens.pdfstudio

import com.example.model.AnnotationLineStyle
import com.example.model.BottomQuickActionConfig
import com.example.model.EraserMode
import com.example.model.EraserSettingsConfig
import com.example.model.ShapeKind
import com.example.model.ShapeSettingsConfig
import com.example.model.StudyDocumentJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfStudioPhase5CodecTest {

    @Test
    fun phase5ConfigsAndActiveSticker_roundTripThroughJsonCodec() {
        val eraser = EraserSettingsConfig(
            strokeWidthNorm = 0.03f,
            mode = EraserMode.PARTIAL,
            erasePen = true,
            eraseHighlighter = false,
            eraseMaskingPen = true,
            eraseShape = false,
            autoDeselect = true
        )
        val shape = ShapeSettingsConfig(
            shapeKind = ShapeKind.PENTAGON,
            strokeWidthNorm = 0.005f,
            opacity = 0.7f,
            lineStyle = AnnotationLineStyle.DASHED,
            strokeColorHex = "#2563EB",
            fillColorHex = "#FEF08A"
        )
        val encoded = StudyDocumentJsonCodec.encodeQuickActionConfig(
            BottomQuickActionConfig(
                eraserConfig = eraser,
                shapeConfig = shape,
                activeStickerRef = "CHECK"
            )
        )
        val decoded = StudyDocumentJsonCodec.parseQuickActionConfig(encoded)
        assertEquals(EraserMode.PARTIAL, decoded.eraserConfig.mode)
        assertFalse(decoded.eraserConfig.eraseHighlighter)
        assertTrue(decoded.eraserConfig.autoDeselect)
        assertEquals(ShapeKind.PENTAGON, decoded.shapeConfig.shapeKind)
        assertEquals("#FEF08A", decoded.shapeConfig.fillColorHex)
        assertEquals(AnnotationLineStyle.DASHED, decoded.shapeConfig.lineStyle)
        assertEquals("CHECK", decoded.activeStickerRef)
    }
}
