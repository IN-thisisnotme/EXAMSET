package com.example.util

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.HierarchicalBookmarkEntity
import com.example.data.PageSearchIndexEntity
import com.example.data.StudyDocumentEntity
import com.example.model.BookmarkImportance
import com.example.model.DocumentOutlineNode
import com.example.model.HierarchicalBookmarkModel
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.PageBookmarkItem
import com.example.model.PageIndexStatus
import com.example.model.StudyDocSearchFilters
import com.example.model.StudyDocSearchScope
import com.example.model.StudyDocSearchSource
import com.example.model.StudyDocStage3Codec
import com.example.model.TextNoteAnnotation
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.Deflater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class StudyDocumentStage3Test {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        AppPrivateDocumentStore.getStudyDocsDir(context).listFiles()?.forEach { it.delete() }
    }

    @After
    fun tearDown() {
        db.close()
        AppPrivateDocumentStore.getStudyDocsDir(context).listFiles()?.forEach { it.delete() }
    }

    private fun deflateBytes(raw: ByteArray): ByteArray {
        val deflater = Deflater()
        deflater.setInput(raw)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            out.write(buf, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun buildSyntheticTextPdf(
        page1ContentStream: String,
        page2FlateStream: String? = null,
        toUnicodeCMap: String? = null
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        fun writeAscii(s: String) = baos.write(s.toByteArray(Charsets.ISO_8859_1))

        val hasPage2 = page2FlateStream != null
        val pageKids = if (hasPage2) "3 0 R 5 0 R" else "3 0 R"
        val pageCount = if (hasPage2) 2 else 1
        val fontDict = if (toUnicodeCMap != null) "<< /F1 7 0 R >>" else "<< /F1 << /Type /Font /Subtype /Type1 >> >>"

        writeAscii("%PDF-1.4\n")
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        writeAscii("2 0 obj\n<< /Type /Pages /Count $pageCount /Kids [ $pageKids ] >>\nendobj\n")
        writeAscii("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font $fontDict >> /Contents 4 0 R >>\nendobj\n")

        val p1Bytes = page1ContentStream.toByteArray(Charsets.ISO_8859_1)
        writeAscii("4 0 obj\n<< /Length ${p1Bytes.size} >>\nstream\n")
        baos.write(p1Bytes)
        writeAscii("\nendstream\nendobj\n")

        if (page2FlateStream != null) {
            val compressed = deflateBytes(page2FlateStream.toByteArray(Charsets.ISO_8859_1))
            writeAscii("5 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 6 0 R >>\nendobj\n")
            writeAscii("6 0 obj\n<< /Length ${compressed.size} /Filter /FlateDecode >>\nstream\n")
            baos.write(compressed)
            writeAscii("\nendstream\nendobj\n")
        }

        if (toUnicodeCMap != null) {
            val cmapBytes = deflateBytes(toUnicodeCMap.toByteArray(Charsets.ISO_8859_1))
            writeAscii("7 0 obj\n<< /Type /Font /Subtype /Type0 /ToUnicode 8 0 R >>\nendobj\n")
            writeAscii("8 0 obj\n<< /Length ${cmapBytes.size} /Filter /FlateDecode >>\nstream\n")
            baos.write(cmapBytes)
            writeAscii("\nendstream\nendobj\n")
        }

        writeAscii("%%EOF\n")
        return baos.toByteArray()
    }

    @Test
    fun `PdfStructureParser extracts uncompressed FlateDecode and ToUnicode native PDF text`() {
        val cmap = """
            /CIDInit /ProcSet findresource begin
            beginbfchar
            <0001> <0055>
            <0002> <0050>
            <0003> <0053>
            <0004> <0043>
            endbfchar
            end
        """.trimIndent()
        val pdfBytes = buildSyntheticTextPdf(
            page1ContentStream = "BT (Constitutional Remedies ) Tj <0001000200030004> Tj [(Article ) -200 (32)] TJ ET",
            page2FlateStream = "BT (Directive Principles State Policy) Tj ET",
            toUnicodeCMap = cmap
        )

        val extracted = PdfStructureParser.extractDocumentNativeTextsFromBytes(pdfBytes)
        assertEquals(2, extracted.size)
        assertTrue(extracted[0].orEmpty().contains("Constitutional Remedies"))
        assertTrue(extracted[0].orEmpty().contains("UPSC"))
        assertTrue(extracted[0].orEmpty().contains("Article 32"))
        assertTrue(extracted[1].orEmpty().contains("Directive Principles State Policy"))
    }

    @Test
    fun `incremental indexer handles native text, OCR fallback, no-selectable-text, pause-resume, and page-only invalidation`() {
        runBlocking {
            val docId = "stage3-doc-1234"
            val storageRef = "stage3doc1234.pdf"
            val docFile = AppPrivateDocumentStore.resolvePrivateFile(context, storageRef)
            docFile.writeBytes(buildSyntheticTextPdf("BT (Fake) ET"))
            val doc = StudyDocumentEntity(
                id = docId,
                title = "Polity Workbook",
                mimeType = "application/pdf",
                sha256Hash = "abc",
                byteSize = docFile.length(),
                pageCount = 4,
                storageRef = storageRef
            )
            val dao = db.studyDocumentDao()
            dao.upsertDocument(doc)

            val extractCalls = AtomicInteger(0)
            // Start indexing and cancel after page 1 is stored so pages 2..3 remain pending
            val job = launch {
                StudyDocOcrEngine.indexDocumentIncremental(
                    context = context,
                    dao = dao,
                    document = doc,
                    nativePageExtractor = { _, _, page ->
                        extractCalls.incrementAndGet()
                        if (page == 0) "Native preamble text" else ""
                    },
                    ocrPageExtractor = { _, _, page ->
                        if (page == 1) {
                            "Scanned basic structure doctrine"
                        } else {
                            // Delay slightly and trigger cancellation from coroutine
                            kotlinx.coroutines.delay(50)
                            ""
                        }
                    },
                    onProgress = { progress ->
                        if (progress.statusMessage.startsWith("Indexed page 2/")) {
                            this.coroutineContext.cancel()
                        }
                    }
                )
            }
            job.join()

            val afterCancel = dao.getPageIndexesForDocumentOnce(docId)
            assertEquals(2, afterCancel.size)
            assertEquals(PageIndexStatus.INDEXED_NATIVE.wireName, afterCancel[0].status)
            assertEquals(PageIndexStatus.INDEXED_OCR.wireName, afterCancel[1].status)

            // Resume indexing: pages 0 & 1 should NOT be re-extracted!
            val resumedCalls = mutableListOf<Int>()
            val summary = StudyDocOcrEngine.indexDocumentIncremental(
                context = context,
                dao = dao,
                document = doc,
                nativePageExtractor = { _, _, page ->
                    resumedCalls += page
                    ""
                },
                ocrPageExtractor = { _, _, page ->
                    if (page == 2) "Emergency Provisions" else ""
                }
            )
            assertEquals(listOf(2, 3), resumedCalls)
            assertEquals(4, summary.totalPages)
            assertEquals(1, summary.indexedNativePages)
            assertEquals(2, summary.indexedOcrPages)
            assertEquals(1, summary.noSelectableTextPages)
            assertEquals(0, summary.notIndexedPages)
            assertTrue(summary.isFullyProcessed)

            // Invalidate page 2 only -> only page 2 is NOT_INDEXED, others preserved
            StudyDocOcrEngine.invalidatePageIndex(context, dao, docId, 2)
            val afterInvalidate = StudyDocOcrEngine.computeIndexSummary(
                docId,
                doc.pageCount,
                dao.getPageIndexesForDocumentOnce(docId)
            )
            assertEquals(1, afterInvalidate.notIndexedPages)
            assertEquals(1, afterInvalidate.indexedNativePages)
            assertEquals(1, afterInvalidate.indexedOcrPages)
            assertEquals(1, afterInvalidate.noSelectableTextPages)

            // Re-running incremental index processes only invalidated page 2
            val reindexCalls = mutableListOf<Int>()
            StudyDocOcrEngine.indexDocumentIncremental(
                context = context,
                dao = dao,
                document = doc,
                nativePageExtractor = { _, _, page ->
                    reindexCalls += page
                    "Updated Article 352 text"
                },
                ocrPageExtractor = { _, _, _ -> "" }
            )
            assertEquals(listOf(2), reindexCalls)
        }
    }

    @Test
    fun `search engine honors all 5 scopes, exact phrase, whole word, case sensitivity, source filters, and highlight ranges`() {
        val docA = StudyDocumentEntity(
            id = "doc-a",
            title = "Polity",
            mimeType = "application/pdf",
            sha256Hash = "h1",
            byteSize = 100L,
            pageCount = 5,
            storageRef = "docaaaaaaa.pdf"
        )
        val docB = StudyDocumentEntity(
            id = "doc-b",
            title = "Economy",
            mimeType = "application/pdf",
            sha256Hash = "h2",
            byteSize = 100L,
            pageCount = 3,
            storageRef = "docbbbbbbb.pdf"
        )
        val docC = StudyDocumentEntity(
            id = "doc-c",
            title = "Environment",
            mimeType = "application/pdf",
            sha256Hash = "h3",
            byteSize = 100L,
            pageCount = 2,
            storageRef = "docccccccc.pdf"
        )
        val indexByDoc = mapOf(
            "doc-a" to listOf(
                PageSearchIndexEntity("doc-a", 0, "The Act regulates taxation", "NATIVE", "INDEXED_NATIVE"),
                PageSearchIndexEntity("doc-a", 2, "Reacting to Fiscal Deficit Act of 2003", "OCR", "INDEXED_OCR"),
                PageSearchIndexEntity("doc-a", 4, "Judicial review act power", "NATIVE", "INDEXED_NATIVE")
            ),
            "doc-b" to listOf(
                PageSearchIndexEntity("doc-b", 1, "FRBM Act Fiscal Deficit Act targets", "NATIVE", "INDEXED_NATIVE")
            ),
            "doc-c" to listOf(
                PageSearchIndexEntity("doc-c", 0, "Wildlife Protection Act 1972 Fiscal", "OCR", "INDEXED_OCR")
            )
        )
        val notesByDoc = mapOf(
            "doc-a" to mapOf(
                1 to PageAnnotationsPayload(
                    textNotes = listOf(TextNoteAnnotation("n1", NormalizedPoint(0.2f, 0.2f), "Remember Fiscal Act revision"))
                )
            )
        )
        val bookmarksByDoc = mapOf(
            "doc-a" to listOf(
                HierarchicalBookmarkEntity(
                    id = "bm1",
                    documentId = "doc-a",
                    pageNumber = 3,
                    title = "Act Overview",
                    anchorSnippet = "Parliamentary Fiscal review"
                )
            )
        )

        // Whole word + case-sensitive distinguishes "Act" from "Reacting" and "act"
        val wholeWordMatches = StudyDocOcrEngine.searchInMemorySnapshots(
            documents = listOf(docA, docB, docC),
            activeDocumentId = "doc-a",
            currentPage = 0,
            openTabDocumentIds = setOf("doc-a", "doc-b"),
            query = "Act",
            filters = StudyDocSearchFilters(
                scope = StudyDocSearchScope.CURRENT_DOCUMENT,
                wholeWord = true,
                caseSensitive = true,
                sources = setOf(StudyDocSearchSource.NATIVE, StudyDocSearchSource.OCR)
            ),
            indexEntriesByDoc = indexByDoc,
            annotationsByDoc = notesByDoc,
            hierarchicalBookmarksByDoc = bookmarksByDoc
        )
        assertEquals(listOf(0, 2), wholeWordMatches.map { it.pageNumber })
        assertTrue(wholeWordMatches.all { it.highlightRanges.isNotEmpty() })

        // Exact phrase filters out non-adjacent terms
        val phraseMatches = StudyDocOcrEngine.searchInMemorySnapshots(
            documents = listOf(docA, docB, docC),
            activeDocumentId = "doc-a",
            currentPage = 2,
            openTabDocumentIds = setOf("doc-a", "doc-b"),
            query = "Fiscal Deficit",
            filters = StudyDocSearchFilters(
                scope = StudyDocSearchScope.ALL_OPEN_TABS,
                exactPhrase = true
            ),
            indexEntriesByDoc = indexByDoc,
            annotationsByDoc = notesByDoc,
            hierarchicalBookmarksByDoc = bookmarksByDoc
        )
        assertEquals(setOf("doc-a", "doc-b"), phraseMatches.map { it.documentId }.toSet())
        assertFalse(phraseMatches.any { it.documentId == "doc-c" })

        // Page range scope (1-based pages 2..3 => 0-based 1..2) + Note source only
        val noteMatches = StudyDocOcrEngine.searchInMemorySnapshots(
            documents = listOf(docA, docB, docC),
            activeDocumentId = "doc-a",
            currentPage = 0,
            openTabDocumentIds = setOf("doc-a"),
            query = "Fiscal",
            filters = StudyDocSearchFilters(
                scope = StudyDocSearchScope.PAGE_RANGE,
                pageRangeStart = 2,
                pageRangeEnd = 3,
                sources = setOf(StudyDocSearchSource.NOTE)
            ),
            indexEntriesByDoc = indexByDoc,
            annotationsByDoc = notesByDoc,
            hierarchicalBookmarksByDoc = bookmarksByDoc
        )
        assertEquals(1, noteMatches.size)
        assertEquals(1, noteMatches.first().pageNumber)
        assertEquals(StudyDocSearchSource.NOTE, noteMatches.first().sourceKind)

        // Entire library + Bookmark source
        val entireBookmarkMatches = StudyDocOcrEngine.searchInMemorySnapshots(
            documents = listOf(docA, docB, docC),
            activeDocumentId = "doc-a",
            currentPage = 0,
            openTabDocumentIds = setOf("doc-a"),
            query = "Fiscal",
            filters = StudyDocSearchFilters(
                scope = StudyDocSearchScope.ENTIRE_LIBRARY,
                sources = setOf(StudyDocSearchSource.BOOKMARK, StudyDocSearchSource.OCR)
            ),
            indexEntriesByDoc = indexByDoc,
            annotationsByDoc = notesByDoc,
            hierarchicalBookmarksByDoc = bookmarksByDoc
        )
        assertTrue(entireBookmarkMatches.any { it.documentId == "doc-c" && it.sourceKind == StudyDocSearchSource.OCR })
        assertTrue(entireBookmarkMatches.any { it.documentId == "doc-a" && it.sourceKind == StudyDocSearchSource.BOOKMARK })

        // Current page scope strictly limits to active page 0
        val currentPageMatches = StudyDocOcrEngine.searchInMemorySnapshots(
            documents = listOf(docA, docB, docC),
            activeDocumentId = "doc-a",
            currentPage = 0,
            openTabDocumentIds = setOf("doc-a"),
            query = "Constitutional".lowercase().let { "taxation" },
            filters = StudyDocSearchFilters(scope = StudyDocSearchScope.CURRENT_PAGE),
            indexEntriesByDoc = indexByDoc,
            annotationsByDoc = notesByDoc,
            hierarchicalBookmarksByDoc = bookmarksByDoc
        )
        assertEquals(1, currentPageMatches.size)
        assertEquals(0, currentPageMatches.first().pageNumber)
    }

    @Test
    fun `hierarchical bookmarks tree cycle rejection legacy migration JSON and Markdown round-trip cleanly`() {
        val folderA = HierarchicalBookmarkModel(
            id = "fld-a",
            documentId = "doc-1",
            isFolder = true,
            title = "Constitutional Bodies",
            category = "Polity",
            colorHex = "#0F766E"
        )
        val folderB = HierarchicalBookmarkModel(
            id = "fld-b",
            documentId = "doc-1",
            parentId = "fld-a",
            isFolder = true,
            title = "Election Commission",
            colorHex = "#0284C7"
        )
        val item1 = HierarchicalBookmarkModel(
            id = "bm-1",
            documentId = "doc-1",
            parentId = "fld-b",
            isFolder = false,
            pageNumber = 14,
            title = "Article 324 Powers",
            description = "Superintendence, direction and control",
            category = "Prelims",
            importance = BookmarkImportance.CRITICAL,
            anchorSnippet = "Election Commission of India",
            anchorRect = NormalizedRect(0.1f, 0.2f, 0.5f, 0.1f)
        )
        val allById = listOf(folderA, folderB, item1).associateBy { it.id }

        assertTrue(StudyDocStage3Codec.wouldCreateBookmarkCycle("fld-a", "fld-b", allById))
        assertTrue(StudyDocStage3Codec.wouldCreateBookmarkCycle("fld-a", "fld-a", allById))
        assertTrue(StudyDocStage3Codec.wouldCreateBookmarkCycle("fld-a", "bm-1", allById)) // non-folder parent
        assertFalse(StudyDocStage3Codec.wouldCreateBookmarkCycle("bm-new", "fld-b", allById))

        val tree = StudyDocStage3Codec.buildBookmarkTree(listOf(item1, folderB, folderA))
        assertEquals(1, tree.size)
        assertEquals("fld-a", tree.first().bookmark.id)
        assertEquals("fld-b", tree.first().children.first().bookmark.id)
        assertEquals("bm-1", tree.first().children.first().children.first().bookmark.id)

        // Legacy migration skips already covered page 14, imports page 4 cleanly
        val migrated = StudyDocStage3Codec.legacyBookmarksToHierarchical(
            documentId = "doc-1",
            legacyItems = listOf(PageBookmarkItem(4, "Preamble", 500L), PageBookmarkItem(14, "Dup Page", 600L)),
            existingBookmarks = listOf(folderA, folderB, item1)
        )
        assertEquals(1, migrated.size)
        assertEquals(4, migrated.first().pageNumber)
        assertEquals("Preamble", migrated.first().title)

        // JSON & Markdown export/import round-trip + sanitization
        val jsonOut = StudyDocStage3Codec.exportBookmarksToJson("Laxmikanth", listOf(folderA, folderB, item1))
        val parsedJson = StudyDocStage3Codec.parseImportedBookmarksJson(jsonOut, "doc-target", maxPages = 10)
        assertEquals(3, parsedJson.imported.size)
        val clampedItem = parsedJson.imported.first { it.id == "bm-1" }
        assertEquals(9, clampedItem.pageNumber) // clamped to maxPages - 1
        assertEquals("doc-target", clampedItem.documentId)

        val mdOut = StudyDocStage3Codec.exportBookmarksToMarkdown("Laxmikanth", listOf(folderA, folderB, item1))
        val parsedMd = StudyDocStage3Codec.parseImportedBookmarksMarkdown(mdOut, "doc-md", maxPages = 50)
        assertTrue(parsedMd.imported.any { it.isFolder && it.title.contains("Constitutional Bodies") })
        assertTrue(parsedMd.imported.any { !it.isFolder && it.pageNumber == 14 && it.importance == BookmarkImportance.CRITICAL })

        // Nested custom outlines CRUD
        val root = DocumentOutlineNode(id = "out-1", title = "Part I", pageNumber = 0, isCustom = true)
        val child = DocumentOutlineNode(id = "out-2", title = "Union & Territory", pageNumber = 2, isCustom = true)
        val withChild = StudyDocStage3Codec.insertCustomOutlineChild(listOf(root), "out-1", child)
        assertEquals(1, withChild.first().children.size)
        assertEquals(1, withChild.first().children.first().level)
        val renamed = StudyDocStage3Codec.renameCustomOutlineRecursive(withChild, "out-2", "Articles 1-4")
        assertEquals("Articles 1-4", renamed.first().children.first().title)
        val deleted = StudyDocStage3Codec.deleteCustomOutlineRecursive(renamed, "out-2")
        assertTrue(deleted.first().children.isEmpty())
    }
}
