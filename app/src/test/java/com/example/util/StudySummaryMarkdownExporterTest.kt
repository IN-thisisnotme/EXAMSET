package com.example.util

import com.example.model.HierarchicalBookmarkModel
import com.example.model.NormalizedPoint
import com.example.model.PageAnnotationsPayload
import com.example.model.TextMarkupAnnotation
import com.example.model.TextMarkupKind
import com.example.model.TextNoteAnnotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudySummaryMarkdownExporterTest {
    private fun bm(id: String, page: Int, title: String, folder: Boolean = false, snippet: String = "") =
        HierarchicalBookmarkModel(
            id = id, documentId = "d", isFolder = folder, pageNumber = page,
            title = title, anchorSnippet = snippet
        )

    private fun note(id: String, text: String, tags: List<String> = emptyList(), links: List<String> = emptyList(), at: Long = 1L) =
        TextNoteAnnotation(
            id = id, position = NormalizedPoint(0.1f, 0.1f), text = text,
            topicTags = tags, backlinks = links, createdAt = at
        )

    private fun mark(id: String, text: String, kind: TextMarkupKind = TextMarkupKind.HIGHLIGHT, at: Long = 1L) =
        TextMarkupAnnotation(id = id, kind = kind, text = text, createdAt = at)

    @Test
    fun emptyInputsProduceFriendlyPlaceholder() {
        val md = StudySummaryMarkdownExporter.build("Polity", 10, emptyList(), emptyMap())
        assertTrue(md.startsWith("# Study Summary — Polity"))
        assertTrue(md.contains("No bookmarks, notes or highlighted text"))
        assertFalse(md.contains("## Bookmarks"))
    }

    @Test
    fun blankTitleFallsBack() {
        val md = StudySummaryMarkdownExporter.build("   ", 0, emptyList(), emptyMap())
        assertTrue(md.startsWith("# Study Summary — Study Document"))
    }

    @Test
    fun bookmarksSkipFoldersAndAreOrderedByPageWithOneBasedNumbers() {
        val md = StudySummaryMarkdownExporter.build(
            "T", 20,
            listOf(bm("2", 9, "Later"), bm("f", 0, "Folder", folder = true), bm("1", 2, "Early", snippet = "key line")),
            emptyMap()
        )
        val early = md.indexOf("**p.3** Early")
        val later = md.indexOf("**p.10** Later")
        assertTrue(early in 0 until later)
        assertFalse(md.contains("Folder"))
        assertTrue(md.contains("  > key line"))
    }

    @Test
    fun notesCarryTopicsLinksAndAudioTimestamp() {
        val payload = PageAnnotationsPayload(
            textNotes = listOf(note("n1", "Article 21\nright to life", tags = listOf("rights", "key idea"), links = listOf("[[pdf:doc#p=4]]")))
        )
        val md = StudySummaryMarkdownExporter.build(
            "T", 5, emptyList(), mapOf(0 to payload),
            audioByAnnotationId = mapOf("n1" to StudySummaryAudioRef("Lecture 1", 3_725_000L))
        )
        assertTrue(md.contains("- **p.1** Article 21 right to life #rights #key_idea — audio Lecture 1 @ 1:02:05"))
        assertTrue(md.contains("  - Link: [[pdf:doc#p=4]]"))
    }

    @Test
    fun highlightsListSelectedTextAndSkipOnesWithoutText() {
        val payload = PageAnnotationsPayload(
            textMarkups = listOf(
                mark("m1", "Federalism is a basic feature"),
                mark("m2", "", TextMarkupKind.UNDERLINE),
                mark("m3", "Separation of powers", TextMarkupKind.UNDERLINE, at = 2L)
            )
        )
        val md = StudySummaryMarkdownExporter.build("T", 5, emptyList(), mapOf(3 to payload))
        assertTrue(md.contains("- **p.4** (highlight)\n  > Federalism is a basic feature"))
        assertTrue(md.contains("(underline)\n  > Separation of powers"))
        assertEquals(2, Regex("\\*\\*p\\.4\\*\\*").findAll(md).count())
    }

    @Test
    fun timestampFormatting() {
        assertEquals("0:00", StudySummaryMarkdownExporter.formatTimestamp(-5))
        assertEquals("0:59", StudySummaryMarkdownExporter.formatTimestamp(59_999))
        assertEquals("1:05", StudySummaryMarkdownExporter.formatTimestamp(65_000))
        assertEquals("1:00:00", StudySummaryMarkdownExporter.formatTimestamp(3_600_000))
    }

    @Test
    fun outputEndsWithSingleNewlineAndIsDeterministic() {
        val payload = PageAnnotationsPayload(textNotes = listOf(note("n", "x")))
        val a = StudySummaryMarkdownExporter.build("T", 1, emptyList(), mapOf(0 to payload), exportedOn = "2026-12-17")
        val b = StudySummaryMarkdownExporter.build("T", 1, emptyList(), mapOf(0 to payload), exportedOn = "2026-12-17")
        assertEquals(a, b)
        assertTrue(a.endsWith("x\n"))
        assertTrue(a.contains("_1 page · Exported 2026-12-17_"))
    }
}
