package com.example.ui.screens.pdfstudio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Chunk 4H: clip title / waveform sidecar. Robolectric supplies org.json. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfAudioClipMetaStoreTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `title and waveform round trip`() {
        val clip = temp.newFile("note_1_d3.m4a")
        val meta = PdfAudioClipMeta(title = "Optics", waveform = listOf(0.25f, 1f))
        PdfAudioClipMetaStore.write(clip, meta)
        assertEquals(meta, PdfAudioClipMetaStore.read(clip))
    }

    @Test
    fun `corrupt sidecar reads as empty and orphans are removed`() {
        val clip = temp.newFile("note_2_d3.m4a")
        PdfAudioClipMetaStore.sidecarFor(clip).writeText("not json")
        assertEquals(PdfAudioClipMeta(), PdfAudioClipMetaStore.read(clip))
        clip.delete()
        PdfAudioClipMetaStore.cleanupOrphans(temp.root)
        assertFalse(PdfAudioClipMetaStore.sidecarFor(clip).exists())
    }
}
