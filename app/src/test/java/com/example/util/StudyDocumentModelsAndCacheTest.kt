package com.example.util

import android.graphics.Bitmap
import com.example.model.CoverSheetOrientation
import com.example.model.CoverSheetState
import com.example.model.DocumentViewerPrefs
import com.example.model.HighlightAnnotation
import com.example.model.HighlightKind
import com.example.model.InkStrokeAnnotation
import com.example.model.LayerVisibilityPrefs
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.PageBookmarkItem
import com.example.model.ShapeBoxAnnotation
import com.example.model.ShapeKind
import com.example.model.StudyDocumentJsonCodec
import com.example.model.TextNoteAnnotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class StudyDocumentModelsAndCacheTest {

    @Test
    fun `viewer prefs JSON upgrades legacy inkAndNotes and preserves 5 independent layer toggles`() {
        val legacyJson = """
            {
              "showAllAnnotations": false,
              "layerVisibility": {
                "highlights": true,
                "inkAndNotes": false,
                "masks": true
              },
              "coverSheet": {
                "enabled": true,
                "orientation": "VERTICAL",
                "fraction": 0.99,
                "opacity": 0.4
              }
            }
        """.trimIndent()

        val parsed = StudyDocumentJsonCodec.parseViewerPrefs(legacyJson)
        assertFalse(parsed.showAllAnnotations)
        assertTrue(parsed.layerVisibility.highlights)
        assertFalse(parsed.layerVisibility.ink)
        assertFalse(parsed.layerVisibility.textNotes)
        assertFalse(parsed.layerVisibility.shapes)
        assertTrue(parsed.layerVisibility.masks)
        assertEquals(CoverSheetOrientation.VERTICAL, parsed.coverSheet.orientation)
        assertEquals(0.9f, parsed.coverSheet.fraction, 0.0001f)
        assertEquals(0.75f, parsed.coverSheet.opacity, 0.0001f)

        // Master toggle off hides effective visibility without clobbering individual flags
        val hidden = parsed.effectiveVisibility()
        assertFalse(hidden.highlights)
        assertFalse(hidden.masks)

        val shown = parsed.copy(showAllAnnotations = true).effectiveVisibility()
        assertTrue(shown.highlights)
        assertFalse(shown.ink)
        assertFalse(shown.textNotes)
        assertFalse(shown.shapes)
        assertTrue(shown.masks)

        // Re-encode and parse cleanly
        val reEncoded = StudyDocumentJsonCodec.encodeViewerPrefs(
            DocumentViewerPrefs(
                showAllAnnotations = true,
                layerVisibility = LayerVisibilityPrefs(
                    highlights = true,
                    ink = true,
                    textNotes = false,
                    shapes = true,
                    masks = false
                ),
                coverSheet = CoverSheetState(
                    enabled = true,
                    orientation = CoverSheetOrientation.HORIZONTAL,
                    fraction = 0.55f,
                    opacity = 0.92f
                )
            )
        )
        val roundTrip = StudyDocumentJsonCodec.parseViewerPrefs(reEncoded)
        assertTrue(roundTrip.showAllAnnotations)
        assertTrue(roundTrip.layerVisibility.ink)
        assertFalse(roundTrip.layerVisibility.textNotes)
        assertTrue(roundTrip.layerVisibility.shapes)
        assertFalse(roundTrip.layerVisibility.masks)
        assertEquals(CoverSheetOrientation.HORIZONTAL, roundTrip.coverSheet.orientation)
        assertEquals(0.55f, roundTrip.coverSheet.fraction, 0.001f)
    }

    @Test
    fun `page annotations and masks JSON codec round-trips ARROW, UNDERLINE, notes, highlights, and mask reveal`() {
        val payload = PageAnnotationsPayload(
            highlights = listOf(
                HighlightAnnotation(
                    id = "hl1",
                    kind = HighlightKind.BOX,
                    colorHex = "#FACC15",
                    opacity = 0.34f,
                    rect = NormalizedRect(0.1f, 0.2f, 0.5f, 0.06f),
                    createdAt = 100L
                )
            ),
            inkStrokes = listOf(
                InkStrokeAnnotation(
                    id = "ink1",
                    colorHex = "#0F766E",
                    strokeWidthNorm = 0.004f,
                    points = listOf(NormalizedPoint(0.2f, 0.3f), NormalizedPoint(0.4f, 0.35f)),
                    createdAt = 200L
                )
            ),
            textNotes = listOf(
                TextNoteAnnotation(
                    id = "note1",
                    position = NormalizedPoint(0.25f, 0.45f),
                    text = "Article 368 procedure",
                    colorHex = "#FEF08A",
                    createdAt = 300L
                )
            ),
            shapes = listOf(
                ShapeBoxAnnotation(
                    id = "sh1",
                    shape = ShapeKind.ARROW,
                    rect = NormalizedRect(0.1f, 0.1f, 0.3f, 0.2f),
                    start = NormalizedPoint(0.1f, 0.1f),
                    end = NormalizedPoint(0.4f, 0.3f),
                    colorHex = "#DC2626",
                    strokeWidthNorm = 0.004f,
                    createdAt = 400L
                ),
                ShapeBoxAnnotation(
                    id = "sh2",
                    shape = ShapeKind.UNDERLINE,
                    rect = NormalizedRect(0.2f, 0.6f, 0.5f, 0.01f),
                    start = NormalizedPoint(0.2f, 0.6f),
                    end = NormalizedPoint(0.7f, 0.6f),
                    colorHex = "#2563EB",
                    strokeWidthNorm = 0.005f,
                    createdAt = 500L
                )
            )
        )
        val masks = listOf(
            MaskTapeBox(
                id = "m1",
                rect = NormalizedRect(0.15f, 0.75f, 0.4f, 0.08f),
                label = "Option C",
                colorHex = "#0F172A",
                isRevealed = true,
                createdAt = 600L
            )
        )

        val rawPayload = StudyDocumentJsonCodec.encodePageAnnotations(payload)
        val parsedPayload = StudyDocumentJsonCodec.parsePageAnnotations(rawPayload)
        assertEquals(1, parsedPayload.highlights.size)
        assertEquals(1, parsedPayload.inkStrokes.size)
        assertEquals(1, parsedPayload.textNotes.size)
        assertEquals("Article 368 procedure", parsedPayload.textNotes.first().text)
        assertEquals(2, parsedPayload.shapes.size)
        assertEquals(ShapeKind.ARROW, parsedPayload.shapes[0].shape)
        assertEquals(0.4f, parsedPayload.shapes[0].end?.x ?: 0f, 0.001f)
        assertEquals(ShapeKind.UNDERLINE, parsedPayload.shapes[1].shape)

        val rawMasks = StudyDocumentJsonCodec.encodeMasks(masks)
        val parsedMasks = StudyDocumentJsonCodec.parseMasks(rawMasks)
        assertEquals(1, parsedMasks.size)
        assertTrue(parsedMasks.first().isRevealed)
        assertEquals("Option C", parsedMasks.first().label)
    }

    @Test
    fun `PageBitmapLruCache enforces byte budget, protects pinned page, and invalidates per document`() {
        val evicted = mutableListOf<String>()
        val cache = PageBitmapLruCache<Bitmap>(
            maxBudgetBytes = 4000L,
            sizeOf = { 1000L },
            onEvict = { k, _ -> evicted.add(k) }
        )

        val b0 = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)
        val b1 = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)
        val b2 = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)
        val b3 = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)
        val b4 = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)

        val k0 = PageBitmapLruCache.makeKey("doc1", 0, 720)
        val k1 = PageBitmapLruCache.makeKey("doc1", 1, 720)
        val k2 = PageBitmapLruCache.makeKey("doc1", 2, 720)
        val k3 = PageBitmapLruCache.makeKey("doc1", 3, 720)
        val k4 = PageBitmapLruCache.makeKey("doc2", 0, 720)

        cache.put(k0, b0)
        cache.put(k1, b1)
        cache.put(k2, b2)
        cache.put(k3, b3)
        // Pin k0 so putting k4 evicts unpinned LRU k1 instead of active k0
        cache.pin(k0)
        cache.put(k4, b4)

        assertNotNull(cache.get(k0))
        assertNull(cache.get(k1))
        assertTrue(evicted.contains(k1))
        assertEquals(4000L, cache.currentBytes)

        val removedDoc1 = cache.invalidateDocument("doc1")
        assertEquals(3, removedDoc1)
        assertEquals(1, cache.size)
        assertNotNull(cache.get(k4))
    }

    @Test
    fun `named bookmarks upgrade legacy integer arrays and reading progress computes percentage cleanly`() {
        val legacyParsed = StudyDocumentJsonCodec.parseNamedBookmarks("[0, 4, 2, -1]")
        assertEquals(listOf(0, 2, 4), legacyParsed.map { it.page })
        assertTrue(legacyParsed.all { it.label.isBlank() })

        val mixedParsed = StudyDocumentJsonCodec.parseNamedBookmarks(
            """[1, {"page":1,"label":"Article 368 Notes","createdAt":500}, {"page":5,"label":"Writs Summary","createdAt":900}]"""
        )
        assertEquals(2, mixedParsed.size)
        assertEquals("Article 368 Notes", mixedParsed[0].label)
        assertEquals("Writs Summary", mixedParsed[1].label)

        val encoded = StudyDocumentJsonCodec.encodeNamedBookmarks(
            listOf(
                PageBookmarkItem(page = 5, label = "Writs Summary", createdAt = 900L),
                PageBookmarkItem(page = 1, label = "Article 368 Notes", createdAt = 500L)
            )
        )
        val roundTrip = StudyDocumentJsonCodec.parseNamedBookmarks(encoded)
        assertEquals(listOf(1, 5), roundTrip.map { it.page })
        assertEquals("Article 368 Notes", roundTrip[0].label)
        assertEquals(900L, roundTrip[1].createdAt)

        // Reading progress uses max(highestPageReached, lastOpenedPage)
        val prefs = DocumentViewerPrefs(highestPageReached = 7)
        assertEquals(80, prefs.progressPercent(pageCount = 10, lastOpenedPage = 2))
        assertEquals(100, prefs.progressPercent(pageCount = 10, lastOpenedPage = 9))
        assertEquals(0, prefs.progressPercent(pageCount = 0, lastOpenedPage = 0))
    }

    @Test
    fun `ocr search snippet highlights matched phrase with context ellipsis`() {
        val text = "In the Indian Constitution, Part III Articles 12 to 35 guarantee Fundamental Rights and remedies."
        val snippet = StudyDocOcrEngine.buildSnippet(text, "Fundamental Rights", maxChars = 80)
        assertTrue(snippet.contains("Fundamental Rights"))
        assertTrue(snippet.startsWith("…"))
    }
}
