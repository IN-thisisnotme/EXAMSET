package com.example.ui.screens.pdfstudio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Chunk 4I: pure cue maths (pre-roll, page-at-position, annotation links). */
class PdfAudioCueMathTest {
    private fun cue(offset: Long, page: Int, kind: PdfAudioCueKind = PdfAudioCueKind.PAGE_CHANGE, ann: String? = null, clip: String = "c1") =
        PdfAudioCue(id = "$clip-$offset", clipId = clip, offsetMs = offset, page = page, kind = kind, annotationId = ann)

    @Test
    fun `pre-roll subtracts 1_5s and never goes below zero`() {
        assertEquals(8_500L, PdfAudioCueMath.preRollSeekMs(10_000L))
        assertEquals(0L, PdfAudioCueMath.preRollSeekMs(900L))
        assertEquals(10_000L, PdfAudioCueMath.preRollSeekMs(10_000L, preRollMs = 0L))
        assertEquals(7_000L, PdfAudioCueMath.preRollSeekMs(10_000L, preRollMs = 3_000L))
    }

    @Test
    fun `pageAt returns the last cue at or before the position`() {
        val cues = listOf(cue(0, 2), cue(5_000, 3), cue(9_000, 7))
        assertEquals(2, PdfAudioCueMath.pageAt(cues, 0))
        assertEquals(2, PdfAudioCueMath.pageAt(cues, 4_999))
        assertEquals(3, PdfAudioCueMath.pageAt(cues, 5_000))
        assertEquals(7, PdfAudioCueMath.pageAt(cues, 60_000))
    }

    @Test
    fun `pageAt is null before the first cue and ignores pages below zero`() {
        assertNull(PdfAudioCueMath.pageAt(listOf(cue(2_000, 4)), 1_000))
        assertNull(PdfAudioCueMath.pageAt(listOf(cue(0, -1)), 500))
        assertNull(PdfAudioCueMath.pageAt(emptyList(), 500))
    }

    @Test
    fun `page cue is skipped when the page did not change`() {
        assertTrue(PdfAudioCueMath.shouldAddPageCue(emptyList(), 0))
        assertFalse(PdfAudioCueMath.shouldAddPageCue(listOf(cue(0, 3)), 3))
        assertTrue(PdfAudioCueMath.shouldAddPageCue(listOf(cue(0, 3)), 4))
        assertFalse(PdfAudioCueMath.shouldAddPageCue(emptyList(), -1))
    }

    @Test
    fun `annotation links keep the earliest cue per annotation`() {
        val links = PdfAudioCueMath.linksFromCues(
            listOf(
                cue(8_000, 1, PdfAudioCueKind.ANNOTATION, "a1"),
                cue(3_000, 1, PdfAudioCueKind.ANNOTATION, "a1"),
                cue(4_000, 2, PdfAudioCueKind.ANNOTATION, "a2", clip = "c2"),
                cue(100, 0)
            )
        )
        assertEquals(setOf("a1", "a2"), links.keys)
        assertEquals(3_000L, links.getValue("a1").offsetMs)
        assertEquals("c2", links.getValue("a2").clipId)
    }
}
