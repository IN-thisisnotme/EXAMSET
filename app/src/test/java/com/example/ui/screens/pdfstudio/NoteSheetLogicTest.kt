package com.example.ui.screens.pdfstudio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chunk 4B-3: Save-enable rules for the Library Quick Note / New Note sheet. */
class NoteSheetLogicTest {
    @Test
    fun `quick note needs a body`() {
        assertFalse(canSaveNote(LibraryNoteMode.QUICK, "ignored title", "   "))
        assertTrue(canSaveNote(LibraryNoteMode.QUICK, "", "buy notes"))
    }

    @Test
    fun `new note needs a title or a body`() {
        assertFalse(canSaveNote(LibraryNoteMode.NEW, "  ", ""))
        assertFalse(canSaveNote(LibraryNoteMode.NEW, "/:", ""))
        assertTrue(canSaveNote(LibraryNoteMode.NEW, "Polity", ""))
        assertTrue(canSaveNote(LibraryNoteMode.NEW, "", "text"))
    }

    @Test
    fun `oversize bodies cannot be saved`() {
        assertFalse(canSaveNote(LibraryNoteMode.NEW, "T", "x".repeat(200_001)))
    }
}
