package com.example.util

import org.robolectric.annotation.GraphicsMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Chunk 4D-2: the converter reports the page each Markdown heading lands on. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MarkdownHeadingPagesRobolectricTest {
    @Test
    fun headings_areReportedInOrderWithLevels() {
        val r = MarkdownPdfConverter.renderWithHeadings("# One\ntext\n## Two\ntext\n### Three\ntext")
        assertEquals(listOf("One", "Two", "Three"), r.headings.map { it.title })
        assertEquals(listOf(1, 2, 3), r.headings.map { it.level })
        assertTrue(r.headings.all { it.page == 0 })
    }

    @Test
    fun headingAfterLongBody_landsOnALaterPage() {
        val filler = (1..400).joinToString("\n") { "Line $it of filler text for pagination." }
        val r = MarkdownPdfConverter.renderWithHeadings("# Start\n$filler\n# End")
        assertEquals(0, r.headings.first().page)
        assertTrue(r.headings.last().page > 0)
    }
}
