package com.example.util

import android.content.ComponentCallbacks2
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.DocumentAnnotationEntity
import com.example.model.ImportPolicyPreset
import com.example.model.ImportQuotaState
import com.example.model.LimitExceededReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class AppPrivateDocumentStoreTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    private val fakeProber = object : DocumentIntegrityProber {
        override fun probe(file: File, expectedKind: StudyDocumentKind): DocumentProbeResult {
            return DocumentProbeResult(
                pageCount = if (expectedKind == StudyDocumentKind.PDF) 5 else 1,
                kind = expectedKind
            )
        }
    }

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

    private fun validPdfBytes(extraTag: String = "1"): ByteArray =
        ("%PDF-1.4\n% ExamSet test $extraTag\n1 0 obj<<>>endobj\n%%EOF\n").toByteArray(Charsets.UTF_8)

    private fun validPngBytes(): ByteArray =
        byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D)

    private fun syntheticPdfStream(totalBytes: Long, onChunkRead: (Long) -> Unit = {}): InputStream {
        return object : InputStream() {
            private val header = "%PDF-1.7\n".toByteArray()
            private var pos = 0L

            override fun read(): Int {
                val b = ByteArray(1)
                val n = read(b, 0, 1)
                return if (n <= 0) -1 else b[0].toInt() and 0xFF
            }

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (pos >= totalBytes) return -1
                if (pos < header.size) {
                    val c = minOf(len, (header.size - pos).toInt(), (totalBytes - pos).toInt())
                    System.arraycopy(header, pos.toInt(), b, off, c)
                    pos += c
                    onChunkRead(pos)
                    return c
                }
                val remaining = totalBytes - pos
                val chunk = minOf(len.toLong(), minOf(64L * 1024L, remaining)).toInt()
                for (i in 0 until chunk) {
                    b[off + i] = 0x20
                }
                pos += chunk
                onChunkRead(pos)
                return chunk
            }
        }
    }

    @Test
    fun `rejects invalid magic bytes and MIME mismatches cleanly`() = runBlocking {
        try {
            AppPrivateDocumentStore.importFromStream(
                context = context,
                db = db,
                input = ByteArrayInputStream("<script>alert(1)</script>".toByteArray()),
                displayName = "evil.pdf",
                declaredMimeType = "application/pdf",
                prober = fakeProber
            )
            fail("Expected rejection of non-PDF signature")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("signature", ignoreCase = true) == true)
        }

        try {
            AppPrivateDocumentStore.importFromStream(
                context = context,
                db = db,
                input = ByteArrayInputStream(validPngBytes()),
                displayName = "mismatch.pdf",
                declaredMimeType = "application/pdf",
                prober = fakeProber
            )
            fail("Expected rejection of MIME/signature mismatch")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("MIME", ignoreCase = true) == true)
        }
    }

    @Test
    fun `imports files larger than 32MB via streaming and enforces configurable cap and override`() = runBlocking {
        // 1. 34 MB PDF imports cleanly under Standard (100 MB) policy
        val size34Mb = 34L * 1024L * 1024L
        var progressCallbacks = 0
        val quota100Mb = ImportQuotaState(policyPreset = ImportPolicyPreset.STANDARD)

        val largeOutcome = AppPrivateDocumentStore.importFromStream(
            context = context,
            db = db,
            input = syntheticPdfStream(size34Mb),
            displayName = "LargeTextbook.pdf",
            declaredMimeType = "application/pdf",
            expectedTotalBytes = size34Mb,
            quotaState = quota100Mb,
            availableStorageBytes = 5L * 1024L * 1024L * 1024L,
            onProgress = { progressCallbacks++ },
            prober = fakeProber
        )
        assertTrue(largeOutcome is DocumentImportOutcome.Imported)
        assertEquals(size34Mb, (largeOutcome as DocumentImportOutcome.Imported).document.byteSize)
        assertTrue("Expected streaming progress updates", progressCallbacks >= 2)

        // 2. Under Custom 10 MB cap without override, 12 MB stream returns LimitExceeded and cleans temp .part
        val quota10Mb = ImportQuotaState(
            policyPreset = ImportPolicyPreset.CUSTOM,
            customPerFileLimitBytes = 10L * 1024L * 1024L
        )
        val size12Mb = 12L * 1024L * 1024L
        val blocked = AppPrivateDocumentStore.importFromStream(
            context = context,
            db = db,
            input = syntheticPdfStream(size12Mb),
            displayName = "OverCustom.pdf",
            declaredMimeType = "application/pdf",
            expectedTotalBytes = size12Mb,
            quotaState = quota10Mb,
            allowOneTimeOverride = false,
            availableStorageBytes = 5L * 1024L * 1024L * 1024L,
            prober = fakeProber
        )
        assertTrue(blocked is DocumentImportOutcome.LimitExceeded)
        assertEquals(LimitExceededReason.PER_FILE_CAP, (blocked as DocumentImportOutcome.LimitExceeded).details.reason)

        // Ensure no .part files remain
        val dirFilesAfterBlock = AppPrivateDocumentStore.getStudyDocsDir(context).listFiles().orEmpty()
        assertFalse(dirFilesAfterBlock.any { it.name.endsWith(".part") })

        // 3. Same stream with allowOneTimeOverride = true succeeds cleanly
        val overridden = AppPrivateDocumentStore.importFromStream(
            context = context,
            db = db,
            input = syntheticPdfStream(size12Mb),
            displayName = "OverCustom.pdf",
            declaredMimeType = "application/pdf",
            expectedTotalBytes = size12Mb,
            quotaState = quota10Mb,
            allowOneTimeOverride = true,
            allowDuplicate = true,
            availableStorageBytes = 5L * 1024L * 1024L * 1024L,
            prober = fakeProber
        )
        assertTrue(overridden is DocumentImportOutcome.Imported)
    }

    @Test
    fun `preflight blocks monthly lock and mid-stream cancel removes temp file`() = runBlocking {
        val monthlyLocked = ImportQuotaState(
            policyPreset = ImportPolicyPreset.LARGE,
            monthlyBudgetEnabled = true,
            monthlyBudgetBytes = 50L * 1024L * 1024L,
            monthlyUsedBytes = 45L * 1024L * 1024L,
            monthlyLockEnabled = true
        )
        val exceeded = AppPrivateDocumentStore.evaluateImportQuotaPreflight(
            fileName = "MockBundle.pdf",
            fileSizeBytes = 10L * 1024L * 1024L,
            availableStorageBytes = 2L * 1024L * 1024L * 1024L,
            quotaState = monthlyLocked,
            allowOneTimeOverride = false
        )
        assertNotNull(exceeded)
        assertEquals(LimitExceededReason.MONTHLY_BUDGET_LOCKED, exceeded?.reason)

        // Insufficient disk space has higher priority and disallows one-time override
        val diskFull = AppPrivateDocumentStore.evaluateImportQuotaPreflight(
            fileName = "HugeArchive.pdf",
            fileSizeBytes = 800L * 1024L * 1024L,
            availableStorageBytes = 400L * 1024L * 1024L,
            quotaState = ImportQuotaState(policyPreset = ImportPolicyPreset.ADVANCED),
            allowOneTimeOverride = false
        )
        assertNotNull(diskFull)
        assertEquals(LimitExceededReason.INSUFFICIENT_STORAGE, diskFull?.reason)
        assertFalse(diskFull!!.canOneTimeOverride)

        // Cancelling coroutine mid-stream removes any .part temp files
        val cancelScope = kotlinx.coroutines.CoroutineScope(kotlin.coroutines.EmptyCoroutineContext)
        try {
            kotlinx.coroutines.withContext(cancelScope.coroutineContext) {
                AppPrivateDocumentStore.importFromStream(
                    context = context,
                    db = db,
                    input = syntheticPdfStream(5L * 1024L * 1024L) { copied ->
                        if (copied > 128L * 1024L) {
                            cancelScope.cancel("User cancelled")
                        }
                    },
                    displayName = "Cancelled.pdf",
                    declaredMimeType = "application/pdf",
                    prober = fakeProber
                )
            }
            fail("Expected cancellation exception")
        } catch (_: CancellationException) {
            // Expected
        }
        val leftovers = AppPrivateDocumentStore.getStudyDocsDir(context).listFiles().orEmpty()
        assertTrue("Cancelled import must remove temp part files", leftovers.none { it.name.endsWith(".part") })
    }

    @Test
    fun `blocks path traversal storage refs and zip-slip entries`() {
        assertNull(AppPrivateDocumentStore.sanitizeStorageRef("../secret.pdf"))
        assertNull(AppPrivateDocumentStore.sanitizeStorageRef("sub/doc-12345678.pdf"))
        assertNotNull(AppPrivateDocumentStore.sanitizeStorageRef("12345678-1234-1234-1234-1234567890ab.pdf"))

        assertNull(AppPrivateDocumentStore.sanitizeZipEntryPath("../evil.pdf"))
        assertNull(AppPrivateDocumentStore.sanitizeZipEntryPath("/etc/passwd"))
        assertNull(AppPrivateDocumentStore.sanitizeZipEntryPath("C:\\Windows\\system.ini"))
        assertNull(AppPrivateDocumentStore.sanitizeZipEntryPath("documents/../../pwn.pdf"))
        assertEquals(
            "documents/12345678-abcd-ef01-2345-6789abcdef01.pdf",
            AppPrivateDocumentStore.sanitizeZipEntryPath("documents/12345678-abcd-ef01-2345-6789abcdef01.pdf")
        )
    }

    @Test
    fun `detects duplicate SHA-256 and cascade-deletes annotations and binary`() = runBlocking {
        val pdf = validPdfBytes("unique-42")
        val first = AppPrivateDocumentStore.importFromStream(
            context = context,
            db = db,
            input = ByteArrayInputStream(pdf),
            displayName = "../../Laxmikanth Polity.pdf",
            declaredMimeType = "application/pdf",
            linkedSubject = "Indian Polity & Governance",
            prober = fakeProber
        )
        assertTrue(first is DocumentImportOutcome.Imported)
        val doc = (first as DocumentImportOutcome.Imported).document
        assertEquals("Laxmikanth Polity.pdf", doc.title)
        assertEquals(5, doc.pageCount)

        val storedFile = AppPrivateDocumentStore.resolvePrivateFile(context, doc.storageRef)
        assertTrue(storedFile.exists())

        val dup = AppPrivateDocumentStore.importFromStream(
            context = context,
            db = db,
            input = ByteArrayInputStream(pdf),
            displayName = "Copy of Polity.pdf",
            declaredMimeType = "application/pdf",
            prober = fakeProber
        )
        assertTrue(dup is DocumentImportOutcome.DuplicateDetected)

        db.studyDocumentDao().upsertPageAnnotation(
            DocumentAnnotationEntity(
                documentId = doc.id,
                pageNumber = 0,
                annotationsJson = "{\"highlights\":[{\"id\":\"h1\"}]}",
                masksJson = "[]"
            )
        )
        assertEquals(1, db.studyDocumentDao().getAnnotationsForDocumentOnce(doc.id).size)

        AppPrivateDocumentStore.deleteDocumentCompletely(context, db, doc.id)
        assertNull(db.studyDocumentDao().getDocumentById(doc.id))
        assertTrue(db.studyDocumentDao().getAnnotationsForDocumentOnce(doc.id).isEmpty())
        assertEquals(0, db.studyDocumentDao().countOrphanAnnotations())
        assertFalse(storedFile.exists())
    }
}
