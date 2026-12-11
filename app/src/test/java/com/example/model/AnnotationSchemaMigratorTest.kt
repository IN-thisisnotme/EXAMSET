package com.example.model

import android.graphics.Bitmap
import android.graphics.Canvas
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.example.util.AnnotatedDocumentExporter

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnnotationSchemaMigratorTest {

    @Test
    fun v0AndV1Payloads_upgradeToV2LosslesslyAndIdempotently() {
        val legacyJson = JSONObject().apply {
            put("highlights", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "hl_1")
                    put("kind", "BOX")
                    put("colorHex", "#FACC15")
                    put("opacity", 0.35)
                    put("rect", JSONObject().apply {
                        put("x", 0.1)
                        put("y", 0.2)
                        put("width", 0.4)
                        put("height", 0.05)
                    })
                    put("createdAt", 1000L)
                })
            })
            put("inkStrokes", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "ink_1")
                    put("colorHex", "#0F766E")
                    put("strokeWidthNorm", 0.004)
                    put("points", JSONArray().apply {
                        put(JSONObject().apply { put("x", 0.2); put("y", 0.3) })
                        put(JSONObject().apply { put("x", 0.5); put("y", 0.4) })
                    })
                    put("createdAt", 2000L)
                })
            })
            put("textNotes", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "note_1")
                    put("position", JSONObject().apply { put("x", 0.3); put("y", 0.6) })
                    put("text", "Revise Article 21")
                    put("colorHex", "#FEF08A")
                    put("createdAt", 3000L)
                })
            })
        }.toString()

        val first = AnnotationSchemaMigrator.migrateJson(legacyJson)
        assertTrue(first.didMigrate)
        assertEquals(0, first.sourceVersion)
        assertEquals(0, first.quarantinedEntries)
        assertEquals(ANNOTATION_SCHEMA_VERSION, first.payload.schemaVersion)
        assertEquals(1, first.payload.highlights.size)
        assertEquals(1, first.payload.inkStrokes.size)
        assertEquals(InkPenFamily.BALLPOINT, first.payload.inkStrokes[0].penFamily)
        assertEquals(AnnotationLineStyle.SOLID, first.payload.inkStrokes[0].lineStyle)
        assertEquals(1.0f, first.payload.inkStrokes[0].opacity, 0.001f)
        assertEquals(NoteAnchorType.FLOATING, first.payload.textNotes[0].anchorType)

        // Second migration pass must be strictly idempotent
        val encoded = AnnotationSchemaMigrator.encodePayload(first.payload)
        val second = AnnotationSchemaMigrator.migrateJson(encoded)
        assertFalse(second.didMigrate)
        assertEquals(ANNOTATION_SCHEMA_VERSION, second.sourceVersion)
        assertEquals(0, second.quarantinedEntries)
        assertEquals(first.payload, second.payload)
    }

    @Test
    fun corruptEntriesAndNaNCoordinates_areQuarantinedOrClampedWithoutWipingValidData() {
        val mixedJson = """
            {
              "schemaVersion": 1,
              "highlights": [
                "not-an-object",
                {"id": "hl_no_geom"},
                {"id": "hl_ok", "kind": "BOX", "rect": {"x": -0.3, "y": 1.4, "width": 0.25, "height": 0.1}}
              ],
              "inkStrokes": [
                {"id": "ink_empty", "points": []},
                {
                  "id": "ink_ok",
                  "colorHex": "#1E293B",
                  "strokeWidthNorm": 0.005,
                  "points": [{"x": 1.25, "y": -0.2}, {"x": 0.5, "y": 0.5}],
                  "pressures": [1.8, -0.5, 0.9],
                  "timestampsMs": [500, 300]
                }
              ],
              "textNotes": [
                {"id": "bad_note", "text": "missing pos"}
              ]
            }
        """.trimIndent()

        val res = AnnotationSchemaMigrator.migrateJson(mixedJson)
        assertTrue(res.didMigrate)
        assertEquals(4, res.quarantinedEntries)
        assertEquals(1, res.payload.highlights.size)
        val hl = res.payload.highlights[0]
        assertEquals(0f, hl.rect!!.x, 0.001f)
        assertEquals(1f, hl.rect!!.y, 0.001f)

        assertEquals(1, res.payload.inkStrokes.size)
        val ink = res.payload.inkStrokes[0]
        assertEquals(1f, ink.points[0].x, 0.001f)
        assertEquals(0f, ink.points[0].y, 0.001f)
        assertEquals(2, ink.pressures.size)
        assertEquals(1f, ink.pressures[0], 0.001f)
        assertEquals(0f, ink.pressures[1], 0.001f)
        assertEquals(listOf(500L, 500L), ink.timestampsMs)

        // Totally malformed JSON does not throw
        val totalGarbage = AnnotationSchemaMigrator.migrateJson("{not valid json")
        assertTrue(totalGarbage.didMigrate)
        assertEquals(1, totalGarbage.quarantinedEntries)
        assertTrue(totalGarbage.payload.isEmpty)
    }

    @Test
    fun unknownTopLevelExtensionFields_roundTripLosslessly() {
        val futureJson = JSONObject().apply {
            put("schemaVersion", 3)
            put("highlights", JSONArray())
            put("inkStrokes", JSONArray())
            put("textNotes", JSONArray())
            put("shapes", JSONArray())
            put("textMarkups", JSONArray())
            put("canvasObjects", JSONArray())
            put("futureAiOverlay", JSONObject().put("model", "gemini-future").put("confidence", 0.97))
            put("futureFlags", JSONArray().put("pin_top").put("voice_sync"))
            put("futureRevision", 42)
        }.toString()

        val migrated = AnnotationSchemaMigrator.migrateJson(futureJson)
        assertFalse(migrated.didMigrate)
        assertTrue(migrated.payload.unknownExtensions.containsKey("futureAiOverlay"))
        assertTrue(migrated.payload.unknownExtensions.containsKey("futureFlags"))
        assertTrue(migrated.payload.unknownExtensions.containsKey("futureRevision"))
        assertFalse(migrated.payload.isEmpty)

        val reEncoded = JSONObject(AnnotationSchemaMigrator.encodePayload(migrated.payload))
        assertEquals(ANNOTATION_SCHEMA_VERSION, reEncoded.getInt("schemaVersion"))
        assertEquals("gemini-future", reEncoded.getJSONObject("futureAiOverlay").getString("model"))
        assertEquals("voice_sync", reEncoded.getJSONArray("futureFlags").getString(1))
        assertEquals(42, reEncoded.getInt("futureRevision"))
    }

    @Test
    fun textMarkupsCanvasObjectsAndExporter_renderCleanlyWithoutCrash() {
        val payload = PageAnnotationsPayload(
            schemaVersion = ANNOTATION_SCHEMA_VERSION,
            textMarkups = listOf(
                TextMarkupAnnotation(
                    id = "tm_1",
                    kind = TextMarkupKind.SQUIGGLY,
                    colorHex = "#EF4444",
                    opacity = 0.85f,
                    quads = listOf(
                        NormalizedQuad(
                            NormalizedPoint(0.1f, 0.2f),
                            NormalizedPoint(0.6f, 0.2f),
                            NormalizedPoint(0.6f, 0.24f),
                            NormalizedPoint(0.1f, 0.24f)
                        )
                    ),
                    strokeWidthNorm = 0.004f
                ),
                TextMarkupAnnotation(
                    id = "tm_2",
                    kind = TextMarkupKind.STRIKETHROUGH,
                    colorHex = "#0284C7",
                    opacity = 0.9f,
                    rect = NormalizedRect(0.15f, 0.35f, 0.5f, 0.03f),
                    strokeWidthNorm = 0.004f
                )
            ),
            inkStrokes = listOf(
                InkStrokeAnnotation(
                    id = "ink_p",
                    colorHex = "#0F766E",
                    strokeWidthNorm = 0.005f,
                    points = listOf(NormalizedPoint(0.1f, 0.5f), NormalizedPoint(0.4f, 0.55f), NormalizedPoint(0.7f, 0.52f)),
                    penFamily = InkPenFamily.FOUNTAIN,
                    opacity = 0.85f,
                    lineStyle = AnnotationLineStyle.SOLID,
                    pressureSensitivityEnabled = true,
                    pressures = listOf(0.2f, 0.9f, 0.4f),
                    timestampsMs = listOf(100L, 120L, 140L)
                ),
                InkStrokeAnnotation(
                    id = "ink_dashed",
                    colorHex = "#1E293B",
                    strokeWidthNorm = 0.004f,
                    points = listOf(NormalizedPoint(0.1f, 0.65f), NormalizedPoint(0.6f, 0.65f)),
                    lineStyle = AnnotationLineStyle.DASHED
                )
            ),
            textNotes = listOf(
                TextNoteAnnotation(
                    id = "note_v2",
                    position = NormalizedPoint(0.2f, 0.75f),
                    text = "Cross-ref note",
                    anchorType = NoteAnchorType.ANCHORED,
                    anchorRect = NormalizedRect(0.15f, 0.2f, 0.4f, 0.04f),
                    topicTags = listOf("Polity", "FR"),
                    backlinks = listOf("doc_2:4"),
                    audioCueIds = listOf("cue_1")
                )
            ),
            canvasObjects = listOf(
                CanvasObjectAnnotation(
                    id = "co_1",
                    kind = CanvasObjectKind.CALLOUT,
                    rect = NormalizedRect(0.2f, 0.8f, 0.3f, 0.08f),
                    colorHex = "#0F766E",
                    fillColorHex = "#CCFBF1",
                    text = "Key Principle",
                    label = "Callout",
                    metadata = mapOf("author" to "test")
                )
            )
        )

        val encoded = AnnotationSchemaMigrator.encodePayload(payload)
        val decoded = AnnotationSchemaMigrator.migrateJson(encoded).payload
        assertEquals(2, decoded.textMarkups.size)
        assertEquals(TextMarkupKind.SQUIGGLY, decoded.textMarkups[0].kind)
        assertEquals(listOf("Polity", "FR"), decoded.textNotes[0].topicTags)
        assertEquals(1, decoded.canvasObjects.size)
        assertEquals("Key Principle", decoded.canvasObjects[0].text)

        val bmp = Bitmap.createBitmap(400, 600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        AnnotatedDocumentExporter.drawAnnotationsOnAndroidCanvas(
            canvas = canvas,
            width = 400f,
            height = 600f,
            payload = decoded,
            masks = emptyList(),
            viewerPrefs = DocumentViewerPrefs()
        )
        assertNotNull(bmp)
        bmp.recycle()
    }
}
