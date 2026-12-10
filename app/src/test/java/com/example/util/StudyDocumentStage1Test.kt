package com.example.util

import android.content.ComponentCallbacks2
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ExamSetPreferences
import com.example.model.ImportPolicyPreset
import com.example.model.ImportQuotaState
import com.example.model.NormalizedPoint
import com.example.model.PdfLinkAction
import com.example.model.ReadingAppearance
import com.example.model.StudyDocumentGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class StudyDocumentStage1Test {

    private lateinit var context: Context
    private lateinit var prefs: ExamSetPreferences

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("examset_preferences", Context.MODE_PRIVATE).edit().clear().commit()
        prefs = ExamSetPreferences(context)
    }

    @Test
    fun `pdf structure parser detects encryption, outlines, and internal plus external links`() {
        val encryptedPdf = """
            %PDF-1.6
            1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj
            trailer << /Root 1 0 R /Encrypt 9 0 R >>
            %%EOF
        """.trimIndent().toByteArray(Charsets.ISO_8859_1)

        val encMeta = PdfStructureParser.parseBytes(encryptedPdf)
        assertTrue("Must detect /Encrypt dictionary reference", encMeta.isEncrypted)

        val structuredPdf = """
            %PDF-1.5
            1 0 obj << /Type /Catalog /Pages 2 0 R /Outlines 10 0 R >> endobj
            2 0 obj << /Type /Pages /Kids [3 0 R 4 0 R 5 0 R] /Count 3 >> endobj
            3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 600 800] /Annots [20 0 R 21 0 R] >> endobj
            4 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 600 800] >> endobj
            5 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 600 800] >> endobj
            10 0 obj << /Type /Outlines /First 11 0 R /Last 12 0 R >> endobj
            11 0 obj << /Title (Chapter 1: Preamble) /Dest [3 0 R /Fit] /Next 12 0 R >> endobj
            12 0 obj << /Title (Chapter 2: Fundamental Rights) /Dest [5 0 R /XYZ 0 700 0] >> endobj
            20 0 obj << /Type /Annot /Subtype /Link /Rect [60 640 300 680] /Dest [5 0 R /Fit] >> endobj
            21 0 obj << /Type /Annot /Subtype /Link /Rect [60 120 360 160] /A << /S /URI /URI (https://upsc.gov.in) >> >> endobj
            trailer << /Root 1 0 R >>
            %%EOF
        """.trimIndent().toByteArray(Charsets.ISO_8859_1)

        val meta = PdfStructureParser.parseBytes(structuredPdf)
        assertFalse(meta.isEncrypted)
        assertEquals(2, meta.outlines.size)
        assertEquals("Chapter 1: Preamble", meta.outlines[0].title)
        assertEquals(0, meta.outlines[0].pageNumber)
        assertEquals("Chapter 2: Fundamental Rights", meta.outlines[1].title)
        assertEquals(2, meta.outlines[1].pageNumber)

        val page0Links = meta.linksByPage[0].orEmpty()
        assertEquals(2, page0Links.size)
        val gotoLink = page0Links[0]
        assertTrue(gotoLink.action is PdfLinkAction.GoToPage)
        assertEquals(2, (gotoLink.action as PdfLinkAction.GoToPage).pageNumber)
        assertEquals(0.1f, gotoLink.rect.x, 0.01f)
        // PDF bottom-up [640..680] inside 800 height => top-left [0.15..0.20]
        assertEquals(0.15f, gotoLink.rect.y, 0.01f)

        val extLink = page0Links[1]
        assertTrue(extLink.action is PdfLinkAction.ExternalUri)
        assertEquals("https://upsc.gov.in", (extLink.action as PdfLinkAction.ExternalUri).uri)
    }

    @Test
    fun `exam preferences handle quota rollover, commit, and reset accurately`() {
        val novCal = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 15, 10, 0) }
        val decCal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 2, 10, 0) }

        val novKey = ImportQuotaState.currentMonthKey(novCal.timeInMillis)
        assertEquals("2026-11", novKey)

        prefs.savePdfImportQuotaState(
            ImportQuotaState(
                policyPreset = ImportPolicyPreset.LARGE,
                monthlyBudgetEnabled = true,
                monthlyBudgetBytes = 500L * 1024L * 1024L,
                monthlyLockEnabled = true,
                monthlyUsedBytes = 120L * 1024L * 1024L,
                periodKey = novKey
            )
        )

        val added = prefs.recordSuccessfulPdfImportBytes(30L * 1024L * 1024L, novCal.timeInMillis)
        assertEquals(150L * 1024L * 1024L, added.monthlyUsedBytes)

        // Crossing into December automatically rolls over used counter to 0
        val rolled = prefs.getPdfImportQuotaState(decCal.timeInMillis)
        assertEquals("2026-12", rolled.periodKey)
        assertEquals(0L, rolled.monthlyUsedBytes)

        // Reset counter on active month
        val afterDecImport = prefs.recordSuccessfulPdfImportBytes(10L * 1024L * 1024L, decCal.timeInMillis)
        assertEquals(10L * 1024L * 1024L, afterDecImport.monthlyUsedBytes)
        val afterReset = prefs.resetPdfMonthlyQuota(decCal.timeInMillis)
        assertEquals(0L, afterReset.monthlyUsedBytes)
    }

    @Test
    fun `study document geometry validates jumps, two-page cover spreads, rotation roundtrip, and focal zoom`() {
        // Two-page spread with page 0 solo cover
        val spreads = StudyDocumentGeometry.buildTwoPageSpreads(5)
        assertEquals(3, spreads.size)
        assertEquals(0, spreads[0].leftPage)
        assertNull(spreads[0].rightPage)
        assertEquals(1, spreads[1].leftPage)
        assertEquals(2, spreads[1].rightPage)
        assertEquals(3, spreads[2].leftPage)
        assertEquals(4, spreads[2].rightPage)

        assertEquals(0, StudyDocumentGeometry.spreadIndexForPage(0, 5))
        assertEquals(1, StudyDocumentGeometry.spreadIndexForPage(2, 5))
        assertEquals(2, StudyDocumentGeometry.spreadIndexForPage(4, 5))

        // Strict page input validation
        val valid = StudyDocumentGeometry.validateDirectPageInput("4", 10)
        assertTrue(valid is StudyDocumentGeometry.DirectPageParseResult.Valid)
        assertEquals(3, (valid as StudyDocumentGeometry.DirectPageParseResult.Valid).zeroBasedPage)

        assertTrue(StudyDocumentGeometry.validateDirectPageInput("0", 10) is StudyDocumentGeometry.DirectPageParseResult.Invalid)
        assertTrue(StudyDocumentGeometry.validateDirectPageInput("11", 10) is StudyDocumentGeometry.DirectPageParseResult.Invalid)
        assertTrue(StudyDocumentGeometry.validateDirectPageInput("abc", 10) is StudyDocumentGeometry.DirectPageParseResult.Invalid)

        // Rotation [0, 90, 180, 270] point transform exact roundtrip
        val origin = NormalizedPoint(0.22f, 0.78f)
        listOf(0, 90, 180, 270).forEach { deg ->
            val rot = StudyDocumentGeometry.rotateNormPoint(origin, deg)
            val back = StudyDocumentGeometry.unrotateNormPoint(rot, deg)
            assertEquals("X roundtrip failed at $deg", origin.x, back.x, 0.0001f)
            assertEquals("Y roundtrip failed at $deg", origin.y, back.y, 0.0001f)
        }

        // Focal zoom preserves focal point underneath cursor
        val offsetAfter = StudyDocumentGeometry.computeFocalOffsetAfterZoom(
            currentOffsetPx = 100f,
            focalCoordInViewportPx = 300f,
            oldScale = 1.0f,
            newScale = 2.0f
        )
        // Content coord = 100 + 300 = 400 at 1x -> 800 at 2x -> scrollOffset = 800 - 300 = 500
        assertEquals(500f, offsetAfter, 0.01f)

        // Color matrix builds for dark/sepia/paper and returns null for unmodified light
        assertNull(StudyDocumentRenderer.buildAppearanceColorMatrix(ReadingAppearance.LIGHT, 1f, 1f))
        assertNotNull(StudyDocumentRenderer.buildAppearanceColorMatrix(ReadingAppearance.DARK, 1f, 1f))
        assertNotNull(StudyDocumentRenderer.buildAppearanceColorMatrix(ReadingAppearance.SEPIA, 1f, 1f))
        assertNotNull(StudyDocumentRenderer.buildAppearanceColorMatrix(ReadingAppearance.PAPER, 1f, 1f))
    }

    @Test
    fun `page bitmap lru cache pins active window and trims under memory pressure`() {
        val evicted = mutableListOf<String>()
        val cache = PageBitmapLruCache<ByteArray>(
            maxBudgetBytes = 300L,
            sizeOf = { it.size.toLong() },
            onEvict = { k, _ -> evicted.add(k) }
        )
        cache.put("d1:0:1080", ByteArray(100))
        cache.put("d1:1:1080", ByteArray(100))
        cache.pinWindow(listOf("d1:0:1080", "d1:1:1080"))
        cache.put("d1:2:1080", ByteArray(100))
        // Exceeding 300B must prefer unpinned d1:2 or oldest unpinned before pinned
        cache.put("d1:3:1080", ByteArray(100))
        assertTrue(evicted.isNotEmpty())
        assertTrue(cache.currentBytes <= 300L)

        cache.trimToBytes(0L)
        assertEquals(0L, cache.currentBytes)
        assertEquals(0, cache.size)
    }
}
