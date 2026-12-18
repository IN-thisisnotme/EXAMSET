package com.example.util

import com.example.util.MarkdownPdfConverter.Block
import com.example.util.MarkdownPdfConverter.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chunk 4D-2: reflow tables and bookmarks (pure JVM). */
class ReflowTablesAndMarksTest {
    private fun body(vararg lines: String) = lines.map { Block(Style.BODY, it) }

    @Test
    fun `pipe table becomes one grid item and keeps surrounding blocks`() {
        val blocks = listOf(Block(Style.H1, "Data")) +
            body("| Name | Marks |", "|------|:-----:|", "| Ravi | 91 |", "| Mira | 88 |", "after")
        val items = ReflowTables.group(blocks)
        assertEquals(3, items.size)
        val table = items[1] as ReflowTables.Table
        assertEquals(listOf("Name", "Marks"), table.header)
        assertEquals(listOf(listOf("Ravi", "91"), listOf("Mira", "88")), table.rows)
        assertEquals(1, table.startIndex)
        assertEquals(4, table.count)
        assertEquals(5, (items[2] as ReflowTables.Single).startIndex)
    }

    @Test
    fun `short rows are padded and a lone pipe line is not a table`() {
        val padded = ReflowTables.group(body("| A | B | C |", "| --- | --- | --- |", "| 1 |"))
        assertEquals(listOf(listOf("1", "", "")), (padded.single() as ReflowTables.Table).rows)
        val plain = ReflowTables.group(body("a | b", "just text"))
        assertTrue(plain.all { it is ReflowTables.Single })
    }

    @Test
    fun `horizontal rule and bullets are never table starts`() {
        val items = ReflowTables.group(body("•  a | b", "---", "text"))
        assertTrue(items.all { it is ReflowTables.Single })
    }

    @Test
    fun `block index maps to the item that contains it`() {
        val items = ReflowTables.group(body("x", "| A |", "| - |", "| 1 |", "y"))
        // "| - |" is not a valid separator (needs 3 dashes) so nothing is grouped
        assertEquals(5, items.size)
        val grouped = ReflowTables.group(body("x", "| A |", "|---|", "| 1 |", "y"))
        assertEquals(3, grouped.size)
        assertEquals(1, ReflowTables.itemIndexForBlock(grouped, 3))
        assertEquals(2, ReflowTables.itemIndexForBlock(grouped, 4))
    }

    @Test
    fun `mark resolves by snippet after text moved`() {
        val mark = ReflowMarks.Mark(2, "Preamble")
        assertEquals(2, ReflowMarks.resolve(listOf("a", "b", "Preamble text"), mark))
        assertEquals(4, ReflowMarks.resolve(listOf("n1", "n2", "a", "b", "Preamble text"), mark))
        assertNull(ReflowMarks.resolve(listOf("a", "b"), mark))
    }

    @Test
    fun `nearest repeated snippet wins`() {
        val mark = ReflowMarks.Mark(7, "Note")
        val texts = listOf("Note", "x", "x", "x", "x", "x", "x", "x", "Note")
        // index 7 is "x" now; candidates are 0 and 8, nearest is 8
        assertEquals(8, ReflowMarks.resolve(texts, mark))
    }

    @Test
    fun `toggle adds sorted and removes the same mark`() {
        val a = ReflowMarks.Mark(5, "five")
        val b = ReflowMarks.Mark(1, "one")
        val added = ReflowMarks.toggle(ReflowMarks.toggle(emptyList(), a), b)
        assertEquals(listOf(b, a), added)
        assertEquals(listOf(a), ReflowMarks.toggle(added, b))
    }

    @Test
    fun `encode and decode round trip including pipes in the snippet`() {
        val mark = ReflowMarks.Mark(12, "a | b")
        assertEquals(mark, ReflowMarks.decode(ReflowMarks.encode(mark)))
        assertNull(ReflowMarks.decode("garbage"))
        assertNull(ReflowMarks.decode("x|1"))
    }
}
