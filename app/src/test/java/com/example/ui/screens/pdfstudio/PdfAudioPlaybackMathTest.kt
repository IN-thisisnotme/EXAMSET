package com.example.ui.screens.pdfstudio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chunk 4H: pure playback helpers. */
class PdfAudioPlaybackMathTest {

    @Test
    fun `position is clamped to the clip`() {
        assertEquals(0L, PdfAudioPlaybackMath.clampPosition(-5_000L, 20_000L))
        assertEquals(20_000L, PdfAudioPlaybackMath.clampPosition(25_000L, 20_000L))
        assertEquals(0L, PdfAudioPlaybackMath.clampPosition(100L, -1L))
    }

    @Test
    fun `unknown speed falls back to normal`() {
        assertEquals(1.5f, PdfAudioPlaybackMath.sanitizeSpeed(1.5f), 0f)
        assertEquals(1f, PdfAudioPlaybackMath.sanitizeSpeed(9f), 0f)
        assertEquals("1×", PdfAudioPlaybackMath.speedLabel(1f))
        assertEquals("0.75×", PdfAudioPlaybackMath.speedLabel(0.75f))
    }

    @Test
    fun `waveform keeps bucket peaks relative to the loudest sample`() {
        assertEquals(listOf(0.5f, 1f), PdfAudioPlaybackMath.waveform(listOf(10, 50, 100, 20), buckets = 2))
        assertEquals(64, PdfAudioPlaybackMath.waveform(List(1_000) { it + 1 }).size)
        assertEquals(3, PdfAudioPlaybackMath.waveform(listOf(1, 2, 3)).size)
    }

    @Test
    fun `silence or no samples gives no waveform`() {
        assertTrue(PdfAudioPlaybackMath.waveform(emptyList()).isEmpty())
        assertTrue(PdfAudioPlaybackMath.waveform(listOf(0, 0, 0)).isEmpty())
    }

    @Test
    fun `titles are trimmed, bounded and blank means default`() {
        assertEquals("Lecture 1 part", PdfAudioPlaybackMath.cleanTitle("  Lecture 1\npart  "))
        assertEquals(80, PdfAudioPlaybackMath.cleanTitle("a".repeat(200))?.length)
        assertNull(PdfAudioPlaybackMath.cleanTitle("   "))
    }
}
