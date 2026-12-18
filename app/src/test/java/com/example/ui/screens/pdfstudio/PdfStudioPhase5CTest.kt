package com.example.ui.screens.pdfstudio

import com.example.model.AnnotationLineStyle
import com.example.model.AnnotationSchemaMigrator
import com.example.model.BottomQuickActionConfig
import com.example.model.CanvasObjectAnnotation
import com.example.model.CanvasObjectKind
import com.example.model.GLOW_PEN_FADE_MS
import com.example.model.GLOW_PEN_HOLD_FRACTION
import com.example.model.GlowPenDurationPreset
import com.example.model.GlowPenSettingsConfig
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.StudyDocumentGeometry
import com.example.model.StudyDocumentJsonCodec
import com.example.util.AppPrivateDocumentStore
import com.example.util.StudyDocumentKind
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfStudioPhase5CTest {

    @Test
    fun glowPenDefaultsAndDurationPresets_match2500msHoldFadeSpecAndRoundTrip() {
        assertEquals(2500L, GLOW_PEN_FADE_MS)
        assertEquals(0.34f, GLOW_PEN_HOLD_FRACTION, 0.0001f)
        assertEquals(1500L, GlowPenDurationPreset.SHORT.durationMs)
        assertEquals(2500L, GlowPenDurationPreset.STANDARD.durationMs)
        assertEquals(4000L, GlowPenDurationPreset.LONG.durationMs)

        val defaultGlow = GlowPenSettingsConfig()
        assertEquals(GlowPenDurationPreset.STANDARD, defaultGlow.durationPreset)
        assertEquals(2500L, defaultGlow.effectiveFadeMs)

        val cfg = BottomQuickActionConfig(
            glowPenConfig = GlowPenSettingsConfig(
                durationPreset = GlowPenDurationPreset.LONG,
                fadeMs = 4000L,
                colorHex = "#38BDF8",
                strokeWidthNorm = 0.008f
            )
        )
        val encoded = StudyDocumentJsonCodec.encodeQuickActionConfig(cfg)
        val decoded = StudyDocumentJsonCodec.parseQuickActionConfig(encoded)
        assertEquals(GlowPenDurationPreset.LONG, decoded.glowPenConfig.durationPreset)
        assertEquals(4000L, decoded.glowPenConfig.effectiveFadeMs)
        assertEquals("#38BDF8", decoded.glowPenConfig.colorHex)
    }

    @Test
    fun magicBytesAndAssetRefSanitizer_enforceRasterAllowlistAndTraversalProtection() {
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val jpgHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val webpHeader = "RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray(Charsets.US_ASCII)
        val pdfHeader = "%PDF-1.7".toByteArray(Charsets.US_ASCII)
        val svgHeader = "<svg></svg>".toByteArray(Charsets.UTF_8)

        assertEquals(StudyDocumentKind.PNG, AppPrivateDocumentStore.detectKindFromMagicBytes(pngHeader))
        assertEquals(StudyDocumentKind.JPEG, AppPrivateDocumentStore.detectKindFromMagicBytes(jpgHeader))
        assertEquals(StudyDocumentKind.WEBP, AppPrivateDocumentStore.detectKindFromMagicBytes(webpHeader))
        assertEquals(StudyDocumentKind.PDF, AppPrivateDocumentStore.detectKindFromMagicBytes(pdfHeader))
        assertNull(AppPrivateDocumentStore.detectKindFromMagicBytes(svgHeader))

        assertEquals(
            "12345678-abcd-ef01.png",
            AppPrivateDocumentStore.sanitizeAssetRef("12345678-abcd-ef01.png")
        )
        assertNull(AppPrivateDocumentStore.sanitizeAssetRef("../evil.png"))
        assertNull(AppPrivateDocumentStore.sanitizeAssetRef("subdir/asset.jpg"))
        assertNull(AppPrivateDocumentStore.sanitizeAssetRef("vector.svg"))
    }

    @Test
    fun annotationMigrator_parsesWebImageSnippetAliasAndCurveControlPoints() {
        val webJson = """
            {
              "schemaVersion": 2,
              "shapes": [
                {
                  "id": "curve_1",
                  "shape": "CURVE_LINE",
                  "rect": { "x": 0.1, "y": 0.2, "width": 0.5, "height": 0.3 },
                  "start": { "x": 0.1, "y": 0.5 },
                  "end": { "x": 0.6, "y": 0.2 },
                  "points": [{ "x": 0.35, "y": 0.1 }],
                  "colorHex": "#0284C7",
                  "strokeWidthNorm": 0.004,
                  "createdAt": 1000
                }
              ],
              "canvasObjects": [
                {
                  "id": "img_from_web",
                  "kind": "IMAGE_SNIPPET",
                  "rect": { "x": 0.2, "y": 0.2, "width": 0.4, "height": 0.3 },
                  "assetRef": "99887766-5544-3322.webp",
                  "metadata": { "widthPx": "1200", "heightPx": "900", "mimeType": "image/webp" },
                  "colorHex": "#0284C7",
                  "strokeWidthNorm": 0.004,
                  "opacity": 1.0,
                  "lineStyle": "SOLID",
                  "createdAt": 1001
                }
              ]
            }
        """.trimIndent()

        val result = AnnotationSchemaMigrator.migrateJson(webJson)
        assertEquals(1, result.payload.shapes.size)
        assertEquals(1, result.payload.shapes[0].points.size)
        assertEquals(0.35f, result.payload.shapes[0].points[0].x, 0.001f)

        assertEquals(1, result.payload.canvasObjects.size)
        val obj = result.payload.canvasObjects[0]
        assertEquals(CanvasObjectKind.IMAGE_OBJECT, obj.kind)
        assertEquals("99887766-5544-3322.webp", obj.assetRef)
        assertEquals("1200", obj.metadata["widthPx"])
    }

    @Test
    fun rotateNormRectAndPoint_areFourTurnIdentityConsistent() {
        val orig = NormalizedRect(0.15f, 0.25f, 0.30f, 0.10f)
        val rot90 = StudyDocumentGeometry.rotateNormRect(orig, 90)
        assertEquals(orig.height, rot90.width, 0.0001f)
        assertEquals(orig.width, rot90.height, 0.0001f)

        var cur = orig
        repeat(4) { cur = StudyDocumentGeometry.rotateNormRect(cur, 90) }
        assertTrue(abs(cur.x - orig.x) < 0.0001f)
        assertTrue(abs(cur.y - orig.y) < 0.0001f)
        assertTrue(abs(cur.width - orig.width) < 0.0001f)
        assertTrue(abs(cur.height - orig.height) < 0.0001f)

        val ctrl = NormalizedPoint(0.35f, 0.12f)
        var cRot = ctrl
        repeat(4) { cRot = StudyDocumentGeometry.rotateNormPoint(cRot, 90) }
        assertEquals(ctrl.x, cRot.x, 0.0001f)
        assertEquals(ctrl.y, cRot.y, 0.0001f)
    }

    @Test
    fun lassoOperations_selectMoveDuplicateAndDeleteImageObjects() {
        val imgIn = CanvasObjectAnnotation(
            id = "img_1",
            kind = CanvasObjectKind.IMAGE_OBJECT,
            rect = NormalizedRect(0.25f, 0.25f, 0.20f, 0.20f),
            assetRef = "imgasset1234.png",
            lineStyle = AnnotationLineStyle.SOLID
        )
        val imgOut = CanvasObjectAnnotation(
            id = "img_2",
            kind = CanvasObjectKind.IMAGE_OBJECT,
            rect = NormalizedRect(0.75f, 0.75f, 0.15f, 0.15f),
            assetRef = "imgasset5678.jpg",
            lineStyle = AnnotationLineStyle.SOLID
        )
        val payload = PageAnnotationsPayload(canvasObjects = listOf(imgIn, imgOut))
        val poly = listOf(
            NormalizedPoint(0.2f, 0.2f),
            NormalizedPoint(0.5f, 0.2f),
            NormalizedPoint(0.5f, 0.5f),
            NormalizedPoint(0.2f, 0.5f)
        )

        val sel = PdfLassoOperations.computeSelection(poly, payload, emptyList())
        assertEquals(setOf("img_1"), sel.canvasObjectIds)

        val (moved, _) = PdfLassoOperations.translateSelection(payload, emptyList(), sel, 0.10f, 0.05f)
        assertEquals(0.35f, moved.canvasObjects[0].rect.x, 0.0001f)
        assertEquals(0.30f, moved.canvasObjects[0].rect.y, 0.0001f)

        var seq = 0
        val (duped, _) = PdfLassoOperations.duplicateSelection(payload, emptyList(), sel) { prefix ->
            "${prefix}_dup_${++seq}"
        }
        assertEquals(3, duped.canvasObjects.size)
        assertEquals("imgasset1234.png", duped.canvasObjects[2].assetRef)

        val (deleted, _) = PdfLassoOperations.deleteSelection(payload, emptyList(), sel)
        assertEquals(listOf("img_2"), deleted.canvasObjects.map { it.id })
    }
}
