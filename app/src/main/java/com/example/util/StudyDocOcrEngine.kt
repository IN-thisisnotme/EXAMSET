package com.example.util

import android.content.Context
import android.graphics.Bitmap
import com.example.data.StudyDocumentEntity
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.StudyDocSearchMatch
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject

object StudyDocOcrEngine {

    private fun cacheDir(context: Context): File =
        File(context.filesDir, "study_docs_ocr").apply { mkdirs() }

    private fun cacheFile(context: Context, docId: String): File {
        val safe = docId.replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
        return File(cacheDir(context), "$safe.json")
    }

    fun deleteOcrCache(context: Context, docId: String) {
        runCatching {
            val f = cacheFile(context, docId)
            if (f.exists()) f.delete()
        }
    }

    private fun readCachedPageTexts(context: Context, docId: String): MutableMap<Int, String> {
        val file = cacheFile(context, docId)
        if (!file.exists()) return mutableMapOf()
        return runCatching {
            val obj = JSONObject(file.readText())
            val map = mutableMapOf<Int, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val page = k.toIntOrNull()
                if (page != null && page >= 0) {
                    map[page] = obj.optString(k, "")
                }
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    private fun writeCachedPageTexts(context: Context, docId: String, pageTexts: Map<Int, String>) {
        runCatching {
            val obj = JSONObject()
            pageTexts.toSortedMap().forEach { (page, text) ->
                obj.put(page.toString(), text)
            }
            cacheFile(context, docId).writeText(obj.toString())
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }

    private suspend fun recognizeBitmapText(bitmap: Bitmap): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val visionText = recognizer.process(InputImage.fromBitmap(bitmap, 0)).awaitResult()
            visionText.text.trim()
        } finally {
            runCatching { recognizer.close() }
        }
    }

    /**
     * Renders an isolated page bitmap outside the display LRU cache, crops the normalized
     * marquee selection into a temporary bitmap, runs ML Kit OCR off-main-thread, and recycles
     * only its own temporary bitmaps in finally.
     */
    suspend fun extractTextFromCrop(
        file: File,
        mimeType: String,
        docId: String,
        pageNumber: Int,
        normRect: NormalizedRect
    ): String {
        val pageBmp = StudyDocumentRenderer.renderPage(
            docId = docId,
            file = file,
            mimeType = mimeType,
            pageNumber = pageNumber,
            targetWidthPx = 1440,
            cache = null
        )
        var cropBmp: Bitmap? = null
        return try {
            withContext(Dispatchers.Default) {
                coroutineContext.ensureActive()
                val pw = pageBmp.width.coerceAtLeast(1)
                val ph = pageBmp.height.coerceAtLeast(1)
                val left = (normRect.x.coerceIn(0f, 0.98f) * pw).toInt().coerceIn(0, pw - 1)
                val top = (normRect.y.coerceIn(0f, 0.98f) * ph).toInt().coerceIn(0, ph - 1)
                val cropW = (normRect.width.coerceIn(0.02f, 1f) * pw).toInt().coerceIn(1, pw - left)
                val cropH = (normRect.height.coerceIn(0.02f, 1f) * ph).toInt().coerceIn(1, ph - top)

                cropBmp = Bitmap.createBitmap(pageBmp, left, top, cropW, cropH)
                recognizeBitmapText(cropBmp!!)
            }
        } finally {
            runCatching {
                val created = cropBmp
                if (created != null && created !== pageBmp && !created.isRecycled) {
                    created.recycle()
                }
            }
            runCatching {
                if (!pageBmp.isRecycled) {
                    pageBmp.recycle()
                }
            }
        }
    }

    /**
     * Builds snippets cleanly for unit-testing & UI display without Android framework dependencies.
     */
    fun buildSnippet(sourceText: String, query: String, maxChars: Int = 110): String {
        val collapsed = sourceText.replace(Regex("""\s+"""), " ").trim()
        if (collapsed.isEmpty()) return ""
        val q = query.trim()
        if (q.isEmpty()) return collapsed.take(maxChars)
        val idx = collapsed.indexOf(q, ignoreCase = true)
        if (idx < 0) return collapsed.take(maxChars)
        val start = (idx - 28).coerceAtLeast(0)
        val end = (idx + q.length + 64).coerceAtMost(collapsed.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < collapsed.length) "…" else ""
        return "$prefix${collapsed.substring(start, end)}$suffix"
    }

    /**
     * Searches both annotation text notes and cached/background-OCR page text cleanly,
     * streaming progress as pages are scanned and respecting coroutine cancellation.
     */
    suspend fun searchDocument(
        context: Context,
        document: StudyDocumentEntity,
        annotationsByPage: Map<Int, PageAnnotationsPayload>,
        query: String,
        onProgress: (scannedPages: Int, totalPages: Int) -> Unit,
        onPartialResults: (List<StudyDocSearchMatch>) -> Unit
    ): List<StudyDocSearchMatch> {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isBlank()) {
            onProgress(0, document.pageCount)
            onPartialResults(emptyList())
            return emptyList()
        }
        val lowerQuery = trimmedQuery.lowercase(Locale.ROOT)
        val totalPages = document.pageCount.coerceAtLeast(1)
        val matches = mutableListOf<StudyDocSearchMatch>()

        // 1. Immediate hits from annotation sticky notes across all pages
        annotationsByPage.toSortedMap().forEach { (pageNum, payload) ->
            payload.textNotes.forEach { note ->
                if (note.text.lowercase(Locale.ROOT).contains(lowerQuery)) {
                    matches.add(
                        StudyDocSearchMatch(
                            pageNumber = pageNum,
                            source = "Note",
                            snippet = buildSnippet(note.text, trimmedQuery)
                        )
                    )
                }
            }
        }
        onPartialResults(matches.toList())

        // 2. Cached + incremental ML Kit page OCR index (cancellable per page)
        val cached = withContext(Dispatchers.IO) {
            readCachedPageTexts(context, document.id)
        }
        val file = AppPrivateDocumentStore.resolvePrivateFile(context, document.storageRef)
        var dirtyCache = false

        for (pageIdx in 0 until totalPages) {
            kotlin.coroutines.coroutineContext.ensureActive()
            val pageText = cached[pageIdx] ?: run {
                val bmp = StudyDocumentRenderer.renderPage(
                    docId = document.id,
                    file = file,
                    mimeType = document.mimeType,
                    pageNumber = pageIdx,
                    targetWidthPx = 960,
                    cache = null
                )
                val extracted = try {
                    recognizeBitmapText(bmp)
                } finally {
                    runCatching { if (!bmp.isRecycled) bmp.recycle() }
                }
                cached[pageIdx] = extracted
                dirtyCache = true
                extracted
            }

            if (pageText.lowercase(Locale.ROOT).contains(lowerQuery)) {
                matches.add(
                    StudyDocSearchMatch(
                        pageNumber = pageIdx,
                        source = "OCR",
                        snippet = buildSnippet(pageText, trimmedQuery)
                    )
                )
                onPartialResults(matches.sortedBy { it.pageNumber }.toList())
            }
            onProgress(pageIdx + 1, totalPages)
        }

        if (dirtyCache) {
            withContext(Dispatchers.IO) {
                writeCachedPageTexts(context, document.id, cached)
            }
        }

        val sorted = matches.sortedWith(compareBy<StudyDocSearchMatch> { it.pageNumber }.thenBy { it.source })
        onPartialResults(sorted)
        return sorted
    }
}
