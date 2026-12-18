package com.example.ui.screens.pdfstudio

import com.example.model.HighlightAnnotation
import com.example.model.InkStrokeAnnotation
import com.example.model.MaskTapeBox
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.ShapeBoxAnnotation
import com.example.model.TextMarkupAnnotation
import com.example.model.TextNoteAnnotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfStudioInspectorItemsTest {
    private val rect = NormalizedRect(0.1f, 0.1f, 0.5f, 0.02f)
    private fun mask(id: String) = MaskTapeBox(id = id, rect = rect)

    @Test
    fun textMaskLinesGroupBySelection() {
        val groups = groupMasks(
            listOf(mask("texttape_a_1"), mask("texttape_a_2"), mask("texttape_b_1"), mask("texttape_old"), mask("mask_x_y"))
        )
        assertEquals(listOf(2, 1, 1, 1), groups.map { it.size })
    }

    @Test
    fun filtersCombine() {
        val filter = InspectorFilter(type = "Highlight", colorHex = "#FEEF88", page = 2)
        assertTrue(filter.matches("Highlight", "#feef88", 2))
        assertFalse(filter.matches("Underline", "#FEEF88", 2))
        assertFalse(filter.matches("Highlight", "#C3EEFF", 2))
        assertFalse(filter.matches("Highlight", "#FEEF88", 3))
        assertFalse(filter.matches("Highlight", null, 2))
        assertTrue(InspectorFilter().matches("Link", null, 0))
    }

    @Test
    fun deleteRemovesOnlyListedIds() {
        val payload = PageAnnotationsPayload(
            textMarkups = listOf(TextMarkupAnnotation(id = "m1"), TextMarkupAnnotation(id = "m2"))
        )
        val (next, masks) = deleteFromPage(payload, listOf(mask("texttape_a_1"), mask("keep")), setOf("m1", "texttape_a_1"))
        assertEquals(listOf("m2"), next.textMarkups.map { it.id })
        assertEquals(listOf("keep"), masks.map { it.id })
    }

    @Test
    fun topicFilterIgnoresCaseAndNeedsATag() {
        val filter = InspectorFilter(topic = "Polity")
        assertTrue(filter.matches("Text", null, 0, entryTopics = listOf("history", "polity")))
        assertFalse(filter.matches("Text", null, 0, entryTopics = listOf("history")))
        assertFalse(filter.matches("Text", null, 0))
    }

    @Test
    fun audioFilterKeepsOnlyLinkedEntries() {
        val filter = InspectorFilter(audioOnly = true)
        assertTrue(filter.matches("Text", null, 0, entryHasAudio = true))
        assertFalse(filter.matches("Text", null, 0, entryHasAudio = false))
        assertTrue(InspectorFilter().matches("Text", null, 0, entryHasAudio = false))
    }

    @Test
    fun topicsAreSplitTrimmedAndDeduplicated() {
        assertEquals(listOf("Polity", "Art 21", "rights"), parseTopicTags(" #Polity, Art 21 ;\nrights,, polity , RIGHTS "))
        assertEquals(emptyList<String>(), parseTopicTags(" , ;\n# "))
    }

    @Test
    fun topicsAreCappedInCountAndLength() {
        assertEquals(MAX_TOPIC_TAGS, parseTopicTags((1..20).joinToString(",") { "t$it" }).size)
        val long = parseTopicTags("x".repeat(100)).single()
        assertEquals(MAX_TOPIC_LENGTH, long.length)
    }

    @Test
    fun topicOptionsAreDistinctAndSorted() {
        assertEquals(
            listOf("Economy", "polity", "Rights"),
            topicOptions(listOf(listOf("polity", "Rights"), listOf("Polity", "Economy"), emptyList()))
        )
    }

    @Test
    fun editingTopicsTouchesOnlyThatNote() {
        val payload = PageAnnotationsPayload(
            textNotes = listOf(
                TextNoteAnnotation(id = "n1", position = NormalizedPoint(0.1f, 0.1f), text = "a", topicTags = listOf("old")),
                TextNoteAnnotation(id = "n2", position = NormalizedPoint(0.2f, 0.2f), text = "b", topicTags = listOf("keep"))
            ),
            textMarkups = listOf(TextMarkupAnnotation(id = "m1"))
        )
        val next = withNoteTopics(payload, "n1", listOf("new", "tags"))
        assertEquals(listOf("new", "tags"), next.textNotes.first { it.id == "n1" }.topicTags)
        assertEquals(listOf("keep"), next.textNotes.first { it.id == "n2" }.topicTags)
        assertEquals(payload.textMarkups, next.textMarkups)
        assertEquals(payload, withNoteTopics(payload, "missing", listOf("x")))
    }

    @Test
    fun audioPlaysTheEarliestLinkedAnnotation() {
        val links = mapOf(
            "ink1" to PdfAudioAnnotationLink("clip_b.m4a", 9_000L, 2),
            "hl1" to PdfAudioAnnotationLink("clip_a.m4a", 4_000L, 2),
            "tie" to PdfAudioAnnotationLink("clip_a.m4a", 4_000L, 2)
        )
        assertEquals("hl1", earliestAudioLink(setOf("ink1", "hl1", "tie", "unlinked"), links))
        assertEquals("ink1", earliestAudioLink(setOf("ink1", "unlinked"), links))
        assertNull(earliestAudioLink(setOf("unlinked"), links))
        assertNull(earliestAudioLink(emptySet(), links))
    }

    @Test
    fun drawingIdsCoverOnlyWhatTheRecorderLinks() {
        val payload = PageAnnotationsPayload(
            inkStrokes = listOf(InkStrokeAnnotation(id = "ink1", points = emptyList())),
            highlights = listOf(HighlightAnnotation(id = "hl1")),
            shapes = listOf(ShapeBoxAnnotation(id = "sh1", rect = rect)),
            textNotes = listOf(TextNoteAnnotation(id = "n1", position = NormalizedPoint(0f, 0f), text = "a")),
            textMarkups = listOf(TextMarkupAnnotation(id = "m1"))
        )
        assertEquals(setOf("ink1", "hl1", "sh1"), drawingAnnotationIds(payload))
        assertEquals(emptySet<String>(), drawingAnnotationIds(PageAnnotationsPayload()))
    }
}
