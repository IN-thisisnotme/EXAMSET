package com.example.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CropMarginPreviewPrefsTest {
    @Test
    fun cropMarginPreview_defaultsOffAndSurvivesRoundTrip() {
        assertFalse(DocumentViewerPrefs().cropMarginPreview)
        val json = StudyDocumentJsonCodec.encodeViewerPrefs(DocumentViewerPrefs(cropMarginPreview = true))
        assertTrue(StudyDocumentJsonCodec.parseViewerPrefs(json).cropMarginPreview)
    }
}
