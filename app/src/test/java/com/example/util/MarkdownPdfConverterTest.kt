package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownPdfConverterTest {
    @Test
    fun parse_readsHeadingsBulletsAndCode() {
        val blocks = MarkdownPdfConverter.parse("# Title\n- **bold** snake_case\n```\na * b\n```")
        assertEquals(listOf("Title", "•  bold snake_case", "a * b"), blocks.map { it.text })
    }

    @Test
    fun isTextDocument_leavesPdfAlone() {
        assertTrue(MarkdownPdfConverter.isTextDocument("notes.md", "application/octet-stream"))
        assertFalse(MarkdownPdfConverter.isTextDocument("book.pdf", "text/plain"))
    }
}
