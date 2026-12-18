package com.example.util

import com.example.util.MarkdownOutline.Heading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chunk 4D-2: Outline built from Markdown headings (pure JVM). */
class MarkdownOutlineTest {
    private fun ids(): () -> String { var n = 0; return { "id${n++}" } }

    @Test
    fun `nests h2 and h3 under the preceding shallower heading`() {
        val out = MarkdownOutline.build(
            listOf(Heading(1, "Polity", 0), Heading(2, "Preamble", 0), Heading(3, "Keywords", 1), Heading(2, "Rights", 2), Heading(1, "Geography", 4)),
            ids()
        )
        assertEquals(listOf("Polity", "Geography"), out.map { it.title })
        assertEquals(listOf("Preamble", "Rights"), out[0].children.map { it.title })
        assertEquals(listOf("Keywords"), out[0].children[0].children.map { it.title })
        assertEquals(4, out[1].pageNumber)
        assertTrue(out.all { it.isCustom })
    }

    @Test
    fun `skipped levels attach to the nearest shallower heading`() {
        val out = MarkdownOutline.build(listOf(Heading(1, "A", 0), Heading(3, "Deep", 1)), ids())
        assertEquals(listOf("Deep"), out[0].children.map { it.title })
    }

    @Test
    fun `a document starting with h2 still produces roots`() {
        val out = MarkdownOutline.build(listOf(Heading(2, "First", 0), Heading(2, "Second", 1), Heading(3, "Sub", 1)), ids())
        assertEquals(listOf("First", "Second"), out.map { it.title })
        assertEquals(listOf("Sub"), out[1].children.map { it.title })
    }

    @Test
    fun `blank titles are skipped and long titles are capped`() {
        val out = MarkdownOutline.build(listOf(Heading(1, "   ", 0), Heading(1, "x".repeat(300), 0)), ids())
        assertEquals(1, out.size)
        assertEquals(MarkdownOutline.MAX_TITLE_CHARS, out[0].title.length)
    }

    @Test
    fun `negative pages are clamped and node count is bounded`() {
        assertEquals(0, MarkdownOutline.build(listOf(Heading(1, "T", -3)), ids())[0].pageNumber)
        val many = List(MarkdownOutline.MAX_NODES + 50) { Heading(1, "H$it", 0) }
        assertEquals(MarkdownOutline.MAX_NODES, MarkdownOutline.build(many, ids()).size)
    }

    @Test
    fun `empty input gives empty outline`() {
        assertTrue(MarkdownOutline.build(emptyList()).isEmpty())
    }
}
