package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.annotation.RequiresApi
import com.example.data.HierarchicalBookmarkEntity
import com.example.data.PageSearchIndexEntity
import com.example.data.StudyDocumentDao
import com.example.data.StudyDocumentEntity
import com.example.model.NormalizedRect
import com.example.model.PageAnnotationsPayload
import com.example.model.PageIndexStatus
import com.example.model.SearchSnippetHighlight
import com.example.model.StudyDocIndexSummary
import com.example.model.StudyDocSearchFilters
import com.example.model.StudyDocSearchMatch
import com.example.model.StudyDocSearchProgress
import com.example.model.StudyDocSearchScope
import com.example.model.StudyDocSearchSource
import com.example.model.StudyDocumentJsonCodec
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.util.Locale
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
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

    fun deleteOcrCachePage(context: Context, docId: String, pageNumber: Int) {
        runCatching {
            val cached = readCachedPageTexts(context, docId)
            if (cached.remove(pageNumber) != null) {
                writeCachedPageTexts(context, docId, cached)
            }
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
        normRect: NormalizedRect,
        password: String? = null
    ): String {
        val pageBmp = StudyDocumentRenderer.renderPage(
            docId = docId,
            file = file,
            mimeType = mimeType,
            pageNumber = pageNumber,
            targetWidthPx = 1440,
            cache = null,
            password = password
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

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun extractNativeTextViaPdfRendererApi35(
        file: File,
        pageNumber: Int,
        password: String? = null
    ): String {
        if (!file.exists() || !file.isFile || file.length() <= 0L) return ""
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                StudyDocumentRenderer.openNativePdfRenderer(pfd, password).use { renderer ->
                    if (pageNumber !in 0 until renderer.pageCount) return@use ""
                    renderer.openPage(pageNumber).use { page ->
                        page.textContents
                            .mapNotNull { it.text?.trim()?.takeIf(String::isNotEmpty) }
                            .joinToString("\n")
                            .trim()
                    }
                }
            }
        }.getOrDefault("")
    }

    fun extractNativePageText(
        file: File,
        mimeType: String,
        pageNumber: Int,
        preParsedNativeTexts: Map<Int, String>? = null,
        password: String? = null
    ): String {
        if (!mimeType.equals("application/pdf", ignoreCase = true)) return ""
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val api35Text = extractNativeTextViaPdfRendererApi35(file, pageNumber, password)
            if (api35Text.isNotBlank()) return api35Text
        }
        val cached = preParsedNativeTexts?.get(pageNumber)
        if (!cached.isNullOrBlank()) return cached
        return PdfStructureParser.extractPageNativeText(file, pageNumber)
    }

    fun computeIndexSummary(
        documentId: String,
        totalPages: Int,
        entries: List<PageSearchIndexEntity>,
        isIndexing: Boolean = false,
        isPaused: Boolean = false
    ): StudyDocIndexSummary {
        val safeTotal = totalPages.coerceAtLeast(0)
        val byPage = entries.associateBy { it.pageNumber }
        var nativeCount = 0
        var ocrCount = 0
        var noTextCount = 0
        var failedCount = 0
        var notIndexedCount = 0
        for (p in 0 until safeTotal) {
            when (PageIndexStatus.fromWire(byPage[p]?.status)) {
                PageIndexStatus.INDEXED_NATIVE -> nativeCount++
                PageIndexStatus.INDEXED_OCR -> ocrCount++
                PageIndexStatus.NO_SELECTABLE_TEXT -> noTextCount++
                PageIndexStatus.FAILED -> failedCount++
                PageIndexStatus.NOT_INDEXED -> notIndexedCount++
            }
        }
        return StudyDocIndexSummary(
            documentId = documentId,
            totalPages = safeTotal,
            indexedNativePages = nativeCount,
            indexedOcrPages = ocrCount,
            noSelectableTextPages = noTextCount,
            failedPages = failedCount,
            notIndexedPages = notIndexedCount,
            isIndexing = isIndexing,
            isPaused = isPaused
        )
    }

    /**
     * Incrementally indexes [document] pages into Room `page_search_index`, preserving already-indexed
     * pages so interrupted jobs can resume cleanly, and honoring page-level invalidations.
     */
    suspend fun indexDocumentIncremental(
        context: Context,
        dao: StudyDocumentDao,
        document: StudyDocumentEntity,
        forceReindex: Boolean = false,
        pageNumbers: List<Int>? = null,
        onProgress: (StudyDocSearchProgress) -> Unit = {},
        nativePageExtractor: ((File, String, Int) -> String)? = null,
        ocrPageExtractor: (suspend (File, String, Int) -> String)? = null
    ): StudyDocIndexSummary {
        val totalPages = document.pageCount.coerceAtLeast(1)
        val targetPages = (pageNumbers ?: (0 until totalPages).toList())
            .filter { it in 0 until totalPages }
            .distinct()
            .sorted()

        val file = runCatching {
            AppPrivateDocumentStore.resolvePrivateFile(context, document.storageRef)
        }.getOrNull()

        val existingList = withContext(Dispatchers.IO) {
            dao.getPageIndexesForDocumentOnce(document.id)
        }
        val existingMap = existingList.associateBy { it.pageNumber }.toMutableMap()
        val legacyOcrCache = withContext(Dispatchers.IO) {
            readCachedPageTexts(context, document.id)
        }
        var dirtyOcrFileCache = false

        val preParsedNative = withContext(Dispatchers.IO) {
            if (file != null && document.mimeType.equals("application/pdf", ignoreCase = true) && nativePageExtractor == null) {
                PdfStructureParser.extractDocumentNativeTexts(file)
            } else emptyMap()
        }

        val initialSummary = computeIndexSummary(document.id, totalPages, existingMap.values.toList(), isIndexing = true)
        onProgress(
            StudyDocSearchProgress(
                scannedPages = initialSummary.indexedPages,
                totalPages = totalPages,
                indexedNativePages = initialSummary.indexedNativePages,
                indexedOcrPages = initialSummary.indexedOcrPages,
                noSelectableTextPages = initialSummary.noSelectableTextPages,
                notIndexedPages = initialSummary.notIndexedPages,
                statusMessage = "Indexing ${targetPages.size} page(s)…"
            )
        )

        for (pageIdx in targetPages) {
            coroutineContext.ensureActive()
            val prev = existingMap[pageIdx]
            val prevStatus = PageIndexStatus.fromWire(prev?.status)
            if (!forceReindex &&
                prev != null &&
                (prevStatus == PageIndexStatus.INDEXED_NATIVE ||
                    prevStatus == PageIndexStatus.INDEXED_OCR ||
                    prevStatus == PageIndexStatus.NO_SELECTABLE_TEXT)
            ) {
                continue
            }

            val updatedEntry = try {
                val nativeText = if (file != null) {
                    withContext(Dispatchers.IO) {
                        nativePageExtractor?.invoke(file, document.mimeType, pageIdx)
                            ?: extractNativePageText(file, document.mimeType, pageIdx, preParsedNative)
                    }.trim()
                } else ""

                if (nativeText.isNotEmpty()) {
                    PageSearchIndexEntity(
                        documentId = document.id,
                        pageNumber = pageIdx,
                        textContent = nativeText,
                        sourceType = "NATIVE",
                        status = PageIndexStatus.INDEXED_NATIVE.wireName,
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    val cachedLegacyOcr = if (!forceReindex) legacyOcrCache[pageIdx]?.trim().orEmpty() else ""
                    val ocrText = if (cachedLegacyOcr.isNotEmpty()) {
                        cachedLegacyOcr
                    } else if (file != null) {
                        if (ocrPageExtractor != null) {
                            ocrPageExtractor.invoke(file, document.mimeType, pageIdx).trim()
                        } else {
                            val bmp = StudyDocumentRenderer.renderPage(
                                docId = document.id,
                                file = file,
                                mimeType = document.mimeType,
                                pageNumber = pageIdx,
                                targetWidthPx = 960,
                                cache = null
                            )
                            try {
                                recognizeBitmapText(bmp)
                            } finally {
                                runCatching { if (!bmp.isRecycled) bmp.recycle() }
                            }
                        }
                    } else ""

                    if (ocrText.isNotEmpty()) {
                        legacyOcrCache[pageIdx] = ocrText
                        dirtyOcrFileCache = true
                        PageSearchIndexEntity(
                            documentId = document.id,
                            pageNumber = pageIdx,
                            textContent = ocrText,
                            sourceType = "OCR",
                            status = PageIndexStatus.INDEXED_OCR.wireName,
                            updatedAt = System.currentTimeMillis()
                        )
                    } else {
                        PageSearchIndexEntity(
                            documentId = document.id,
                            pageNumber = pageIdx,
                            textContent = "",
                            sourceType = "NONE",
                            status = PageIndexStatus.NO_SELECTABLE_TEXT.wireName,
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                }
            } catch (ce: CancellationException) {
                if (dirtyOcrFileCache) {
                    withContext(Dispatchers.IO) {
                        writeCachedPageTexts(context, document.id, legacyOcrCache)
                    }
                }
                throw ce
            } catch (_: Exception) {
                PageSearchIndexEntity(
                    documentId = document.id,
                    pageNumber = pageIdx,
                    textContent = "",
                    sourceType = "NONE",
                    status = PageIndexStatus.FAILED.wireName,
                    updatedAt = System.currentTimeMillis()
                )
            }

            withContext(Dispatchers.IO) {
                dao.upsertPageIndex(updatedEntry)
            }
            existingMap[pageIdx] = updatedEntry

            val progressSummary = computeIndexSummary(
                document.id,
                totalPages,
                existingMap.values.toList(),
                isIndexing = true
            )
            onProgress(
                StudyDocSearchProgress(
                    scannedPages = progressSummary.indexedPages,
                    totalPages = totalPages,
                    indexedNativePages = progressSummary.indexedNativePages,
                    indexedOcrPages = progressSummary.indexedOcrPages,
                    noSelectableTextPages = progressSummary.noSelectableTextPages,
                    notIndexedPages = progressSummary.notIndexedPages,
                    statusMessage = "Indexed page ${pageIdx + 1}/$totalPages"
                )
            )
        }

        if (dirtyOcrFileCache) {
            withContext(Dispatchers.IO) {
                writeCachedPageTexts(context, document.id, legacyOcrCache)
            }
        }

        val finalSummary = computeIndexSummary(document.id, totalPages, existingMap.values.toList(), isIndexing = false)
        onProgress(
            StudyDocSearchProgress(
                scannedPages = finalSummary.indexedPages,
                totalPages = totalPages,
                indexedNativePages = finalSummary.indexedNativePages,
                indexedOcrPages = finalSummary.indexedOcrPages,
                noSelectableTextPages = finalSummary.noSelectableTextPages,
                notIndexedPages = finalSummary.notIndexedPages,
                statusMessage = if (finalSummary.noSelectableTextPages == totalPages) {
                    "No selectable text or OCR text detected."
                } else {
                    "Indexed ${finalSummary.indexedPages}/$totalPages pages"
                }
            )
        )
        return finalSummary
    }

    suspend fun invalidatePageIndex(
        context: Context,
        dao: StudyDocumentDao,
        documentId: String,
        pageNumber: Int
    ) {
        withContext(Dispatchers.IO) {
            dao.invalidatePageIndex(documentId, pageNumber)
            deleteOcrCachePage(context, documentId, pageNumber)
        }
    }

    // =====================================================================
    // Stage 3: Pure Filtering & Snippet Highlighting
    // =====================================================================

    private fun buildSearchRegex(term: String, filters: StudyDocSearchFilters): Regex {
        val escaped = Regex.escape(term)
        val pattern = if (filters.wholeWord) {
            """(?<![\p{L}\p{N}_])$escaped(?![\p{L}\p{N}_])"""
        } else {
            escaped
        }
        val opts = if (filters.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
        return Regex(pattern, opts)
    }

    private fun extractSearchTerms(query: String, filters: StudyDocSearchFilters): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return if (filters.exactPhrase) {
            listOf(trimmed)
        } else {
            trimmed.split(Regex("""\s+"""))
                .filter { it.isNotEmpty() }
                .distinctBy { if (filters.caseSensitive) it else it.lowercase(Locale.ROOT) }
        }
    }

    fun findHighlightRanges(
        text: String,
        query: String,
        filters: StudyDocSearchFilters = StudyDocSearchFilters()
    ): List<SearchSnippetHighlight> {
        val terms = extractSearchTerms(query, filters)
        if (terms.isEmpty() || text.isEmpty()) return emptyList()
        val rawMatches = mutableListOf<SearchSnippetHighlight>()
        for (term in terms) {
            val regex = buildSearchRegex(term, filters)
            val hits = regex.findAll(text).toList()
            if (hits.isEmpty()) return emptyList()
            hits.forEach { m ->
                rawMatches += SearchSnippetHighlight(m.range.first, m.range.last + 1)
            }
        }
        val sorted = rawMatches.sortedWith(compareBy<SearchSnippetHighlight> { it.start }.thenBy { it.endExclusive })
        val merged = mutableListOf<SearchSnippetHighlight>()
        for (h in sorted) {
            val prev = merged.lastOrNull()
            if (prev == null || h.start > prev.endExclusive) {
                merged += h
            } else {
                merged[merged.lastIndex] = SearchSnippetHighlight(prev.start, maxOf(prev.endExclusive, h.endExclusive))
            }
        }
        return merged
    }

    fun matchesFilteredText(
        text: String,
        query: String,
        filters: StudyDocSearchFilters = StudyDocSearchFilters()
    ): Boolean = findHighlightRanges(text, query, filters).isNotEmpty()

    fun buildHighlightedSnippet(
        sourceText: String,
        query: String,
        filters: StudyDocSearchFilters = StudyDocSearchFilters(),
        maxChars: Int = 120
    ): Pair<String, List<SearchSnippetHighlight>> {
        val collapsed = sourceText.replace(Regex("""\s+"""), " ").trim()
        if (collapsed.isEmpty()) return "" to emptyList()
        val allRanges = findHighlightRanges(collapsed, query, filters)
        if (allRanges.isEmpty()) return collapsed.take(maxChars) to emptyList()
        val first = allRanges.first()
        val start = (first.start - 28).coerceAtLeast(0)
        val end = maxOf(first.endExclusive + 56, start + maxChars).coerceAtMost(collapsed.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < collapsed.length) "…" else ""
        val snippet = "$prefix${collapsed.substring(start, end)}$suffix"
        val snippetRanges = findHighlightRanges(snippet, query, filters)
        return snippet to snippetRanges
    }

    /**
     * Builds snippets cleanly for unit-testing & UI display without Android framework dependencies.
     */
    fun buildSnippet(sourceText: String, query: String, maxChars: Int = 110): String {
        return buildHighlightedSnippet(
            sourceText = sourceText,
            query = query,
            filters = StudyDocSearchFilters(exactPhrase = true, caseSensitive = false),
            maxChars = maxChars
        ).first
    }

    fun searchInMemorySnapshots(
        documents: List<StudyDocumentEntity>,
        activeDocumentId: String?,
        currentPage: Int,
        openTabDocumentIds: Set<String>,
        query: String,
        filters: StudyDocSearchFilters,
        indexEntriesByDoc: Map<String, List<PageSearchIndexEntity>>,
        annotationsByDoc: Map<String, Map<Int, PageAnnotationsPayload>>,
        hierarchicalBookmarksByDoc: Map<String, List<HierarchicalBookmarkEntity>>
    ): List<StudyDocSearchMatch> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        val activeDoc = documents.firstOrNull { it.id == activeDocumentId }
        val normalizedFilters = filters.normalized(activeDoc?.pageCount ?: 1)
        val targetDocs = when (normalizedFilters.scope) {
            StudyDocSearchScope.CURRENT_PAGE,
            StudyDocSearchScope.CURRENT_DOCUMENT,
            StudyDocSearchScope.PAGE_RANGE -> listOfNotNull(activeDoc)
            StudyDocSearchScope.ALL_OPEN_TABS -> {
                val filtered = documents.filter { it.id in openTabDocumentIds }
                filtered.ifEmpty { listOfNotNull(activeDoc) }
            }
            StudyDocSearchScope.ENTIRE_LIBRARY -> documents
        }

        val matches = mutableListOf<StudyDocSearchMatch>()
        for (doc in targetDocs) {
            val allowedPages: IntRange = when (normalizedFilters.scope) {
                StudyDocSearchScope.CURRENT_PAGE -> {
                    val cp = currentPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
                    cp..cp
                }
                StudyDocSearchScope.PAGE_RANGE -> {
                    val s = (normalizedFilters.pageRangeStart - 1).coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
                    val e = (normalizedFilters.pageRangeEnd - 1).coerceIn(s, (doc.pageCount - 1).coerceAtLeast(0))
                    s..e
                }
                else -> 0 until doc.pageCount.coerceAtLeast(1)
            }

            // 1. Page index entries (Native PDF + OCR)
            val entries = indexEntriesByDoc[doc.id].orEmpty()
            for (entry in entries) {
                if (entry.pageNumber !in allowedPages) continue
                val status = PageIndexStatus.fromWire(entry.status)
                val sourceKind = when (status) {
                    PageIndexStatus.INDEXED_NATIVE -> StudyDocSearchSource.NATIVE
                    PageIndexStatus.INDEXED_OCR -> StudyDocSearchSource.OCR
                    else -> continue
                }
                if (sourceKind !in normalizedFilters.sources) continue
                val fullRanges = findHighlightRanges(entry.textContent, trimmed, normalizedFilters)
                if (fullRanges.isEmpty()) continue
                val (snippet, snippetRanges) = buildHighlightedSnippet(entry.textContent, trimmed, normalizedFilters)
                matches += StudyDocSearchMatch(
                    pageNumber = entry.pageNumber,
                    source = sourceKind.label,
                    snippet = snippet,
                    documentId = doc.id,
                    documentTitle = doc.title,
                    sourceKind = sourceKind,
                    matchCount = fullRanges.size,
                    highlightRanges = snippetRanges
                )
            }

            // 2. Sticky notes on pages
            if (StudyDocSearchSource.NOTE in normalizedFilters.sources) {
                val pageMap = annotationsByDoc[doc.id].orEmpty()
                pageMap.toSortedMap().forEach { (pageNum, payload) ->
                    if (pageNum !in allowedPages) return@forEach
                    payload.textNotes.forEach { note ->
                        val fullRanges = findHighlightRanges(note.text, trimmed, normalizedFilters)
                        if (fullRanges.isNotEmpty()) {
                            val (snippet, snippetRanges) = buildHighlightedSnippet(note.text, trimmed, normalizedFilters)
                            matches += StudyDocSearchMatch(
                                pageNumber = pageNum,
                                source = "Note",
                                snippet = snippet,
                                documentId = doc.id,
                                documentTitle = doc.title,
                                sourceKind = StudyDocSearchSource.NOTE,
                                matchCount = fullRanges.size,
                                highlightRanges = snippetRanges
                            )
                        }
                    }
                }
            }

            // 3. Bookmarks (Hierarchical + legacy fallback)
            if (StudyDocSearchSource.BOOKMARK in normalizedFilters.sources) {
                val hierList = hierarchicalBookmarksByDoc[doc.id].orEmpty()
                val coveredPages = mutableSetOf<Int>()
                hierList.forEach { bm ->
                    if (!bm.isFolder && bm.pageNumber !in allowedPages) return@forEach
                    if (bm.isFolder && normalizedFilters.scope in setOf(
                            StudyDocSearchScope.CURRENT_PAGE,
                            StudyDocSearchScope.PAGE_RANGE
                        )
                    ) {
                        return@forEach
                    }
                    val composite = listOf(bm.title, bm.category, bm.description, bm.anchorSnippet)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    val fullRanges = findHighlightRanges(composite, trimmed, normalizedFilters)
                    if (fullRanges.isNotEmpty()) {
                        if (!bm.isFolder) coveredPages += bm.pageNumber
                        val (snippet, snippetRanges) = buildHighlightedSnippet(composite, trimmed, normalizedFilters)
                        matches += StudyDocSearchMatch(
                            pageNumber = bm.pageNumber.coerceAtLeast(0),
                            source = StudyDocSearchSource.BOOKMARK.label,
                            snippet = snippet,
                            documentId = doc.id,
                            documentTitle = doc.title,
                            sourceKind = StudyDocSearchSource.BOOKMARK,
                            matchCount = fullRanges.size,
                            highlightRanges = snippetRanges
                        )
                    }
                }

                StudyDocumentJsonCodec.parseNamedBookmarks(doc.bookmarksJson).forEach { legacy ->
                    if (legacy.page !in allowedPages || legacy.page in coveredPages) return@forEach
                    val lbl = legacy.label.ifBlank { "Page ${legacy.page + 1}" }
                    val fullRanges = findHighlightRanges(lbl, trimmed, normalizedFilters)
                    if (fullRanges.isNotEmpty()) {
                        val (snippet, snippetRanges) = buildHighlightedSnippet(lbl, trimmed, normalizedFilters)
                        matches += StudyDocSearchMatch(
                            pageNumber = legacy.page,
                            source = StudyDocSearchSource.BOOKMARK.label,
                            snippet = snippet,
                            documentId = doc.id,
                            documentTitle = doc.title,
                            sourceKind = StudyDocSearchSource.BOOKMARK,
                            matchCount = fullRanges.size,
                            highlightRanges = snippetRanges
                        )
                    }
                }
            }
        }

        return matches.sortedWith(
            compareBy<StudyDocSearchMatch> { it.documentId != activeDocumentId }
                .thenBy { it.documentTitle.lowercase(Locale.ROOT) }
                .thenBy { it.pageNumber }
                .thenBy { it.sourceKind.ordinal }
        )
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

        annotationsByPage.toSortedMap().forEach { (pageNum, payload) ->
            payload.textNotes.forEach { note ->
                if (note.text.lowercase(Locale.ROOT).contains(lowerQuery)) {
                    matches.add(
                        StudyDocSearchMatch(
                            pageNumber = pageNum,
                            source = "Note",
                            snippet = buildSnippet(note.text, trimmedQuery),
                            documentId = document.id,
                            documentTitle = document.title,
                            sourceKind = StudyDocSearchSource.NOTE
                        )
                    )
                }
            }
        }
        onPartialResults(matches.toList())

        val cached = withContext(Dispatchers.IO) {
            readCachedPageTexts(context, document.id)
        }
        val file = AppPrivateDocumentStore.resolvePrivateFile(context, document.storageRef)
        var dirtyCache = false

        for (pageIdx in 0 until totalPages) {
            coroutineContext.ensureActive()
            val pageText = cached[pageIdx] ?: run {
                val native = extractNativePageText(file, document.mimeType, pageIdx)
                val extracted = if (native.isNotBlank()) native else {
                    val bmp = StudyDocumentRenderer.renderPage(
                        docId = document.id,
                        file = file,
                        mimeType = document.mimeType,
                        pageNumber = pageIdx,
                        targetWidthPx = 960,
                        cache = null
                    )
                    try {
                        recognizeBitmapText(bmp)
                    } finally {
                        runCatching { if (!bmp.isRecycled) bmp.recycle() }
                    }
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
                        snippet = buildSnippet(pageText, trimmedQuery),
                        documentId = document.id,
                        documentTitle = document.title,
                        sourceKind = StudyDocSearchSource.OCR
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

