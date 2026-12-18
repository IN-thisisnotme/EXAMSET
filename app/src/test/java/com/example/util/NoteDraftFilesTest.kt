package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Chunk 4B-3: Quick Note / New Note draft helper (pure JVM). */
class NoteDraftFilesTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `quick note title uses a file-safe timestamp`() {
        val prev = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        try {
            val ms = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
                clear(); set(2026, Calendar.DECEMBER, 17, 14, 5)
            }.timeInMillis
            assertEquals("Quick Note 2026.12.17 14.05", NoteDraftFiles.quickNoteTitle(ms))
        } finally {
            TimeZone.setDefault(prev)
        }
    }

    @Test
    fun `sanitizeTitle removes unsafe characters and collapses whitespace`() {
        assertEquals("a b c d e f g h i", NoteDraftFiles.sanitizeTitle("a/b\\c:d*e?f\"g<h>i"))
        assertEquals("Polity notes", NoteDraftFiles.sanitizeTitle("  Polity    notes \n"))
        assertEquals("hidden", NoteDraftFiles.sanitizeTitle("..hidden.."))
        assertEquals("", NoteDraftFiles.sanitizeTitle(" / \\ : "))
    }

    @Test
    fun `sanitizeTitle caps length`() {
        assertEquals(NoteDraftFiles.MAX_TITLE_CHARS, NoteDraftFiles.sanitizeTitle("x".repeat(500)).length)
    }

    @Test
    fun `compose adds a title heading unless the body already has one`() {
        assertEquals("# T\n\nhello\n", NoteDraftFiles.compose("T", "hello"))
        assertEquals("# T\n", NoteDraftFiles.compose("T", "  \n"))
        assertEquals("# Mine\n\ntext\n", NoteDraftFiles.compose("T", "# Mine\n\ntext"))
        assertEquals("# T\n\na\nb\n", NoteDraftFiles.compose("T", "a\r\nb"))
    }

    @Test
    fun `writeDraft keeps the readable title as md file name`() {
        val file = NoteDraftFiles.writeDraft(tmp.root, "Ethics: Case 1", "body")
        assertEquals("Ethics Case 1.md", file.name)
        assertEquals("# Ethics Case 1\n\nbody\n", file.readText())
    }

    @Test
    fun `writeDraft falls back to a quick note title when the title is blank`() {
        val file = NoteDraftFiles.writeDraft(tmp.root, "   ", "x", nowMs = 0L)
        assertTrue(file.name.startsWith("Quick Note "))
        assertTrue(file.name.endsWith(".md"))
    }

    @Test
    fun `writeDraft gives every draft its own folder`() {
        val a = NoteDraftFiles.writeDraft(tmp.root, "Same", "1")
        val b = NoteDraftFiles.writeDraft(tmp.root, "Same", "2")
        assertFalse(a.parentFile == b.parentFile)
        assertTrue(a.exists() && b.exists())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `writeDraft rejects oversize bodies`() {
        NoteDraftFiles.writeDraft(tmp.root, "Big", "x".repeat(NoteDraftFiles.MAX_BODY_CHARS + 1))
    }

    @Test
    fun `stale drafts are purged and fresh ones kept`() {
        val root = File(tmp.root, "note_drafts").apply { mkdirs() }
        val old = File(root, "old").apply { mkdirs() }
        val fresh = File(root, "fresh").apply { mkdirs() }
        old.setLastModified(1_000L)
        fresh.setLastModified(10L * 24 * 60 * 60 * 1000)
        NoteDraftFiles.purgeStale(root, nowMs = 10L * 24 * 60 * 60 * 1000 + 1000)
        assertFalse(old.exists())
        assertTrue(fresh.exists())
    }
}
