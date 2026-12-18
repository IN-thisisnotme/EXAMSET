package com.example.util

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.model.ReadingAppearance
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class StudyDocRenderErrorReason {
    CORRUPTED,
    PASSWORD_PROTECTED,
    BAD_PASSWORD,
    UNSUPPORTED_ENCRYPTION,
    MISSING_FILE,
    ZERO_PAGES,
    UNSUPPORTED,
    IO_ERROR,
    RENDERER_CRASH
}

class StudyDocumentRenderException(
    val reason: StudyDocRenderErrorReason,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

interface ByteSizedSurface {
    val byteCount: Long
    fun dispose()
}

/**
 * Memory-budgeted LRU cache for rendered document pages.
 * Supports pinning active pages, memory pressure trimming, and safe eviction cleanup.
 */
class PageBitmapLruCache<T>(
    val maxBudgetBytes: Long = DEFAULT_BUDGET_BYTES,
    private val sizeOf: (T) -> Long,
    private val onEvict: (String, T) -> Unit = { _, _ -> }
) {
    companion object {
        const val DEFAULT_BUDGET_BYTES = 48L * 1024L * 1024L

        fun makeKey(docId: String, pageNumber: Int, bucketWidthPx: Int): String =
            "$docId:$pageNumber:${bucketWidthPx.coerceAtLeast(1)}"
    }

    private data class Entry<T>(val value: T, val bytes: Long)

    private val lock = Any()
    private val map = LinkedHashMap<String, Entry<T>>(16, 0.75f, true)
    private val pinnedKeys = HashSet<String>()
    private var totalBytes = 0L

    val currentBytes: Long
        get() = synchronized(lock) { totalBytes }

    val size: Int
        get() = synchronized(lock) { map.size }

    fun keys(): List<String> = synchronized(lock) { map.keys.toList() }

    fun pin(key: String) {
        synchronized(lock) {
            pinnedKeys.clear()
            pinnedKeys.add(key)
        }
    }

    fun pinWindow(keysToPin: Collection<String>) {
        synchronized(lock) {
            pinnedKeys.clear()
            pinnedKeys.addAll(keysToPin)
        }
    }

    fun clearPins() {
        synchronized(lock) {
            pinnedKeys.clear()
        }
    }

    fun get(key: String): T? = synchronized(lock) {
        map[key]?.value
    }

    fun put(key: String, value: T): Boolean {
        val itemBytes = sizeOf(value).coerceAtLeast(1L)
        if (itemBytes > maxBudgetBytes) {
            return false
        }
        val evicted = ArrayList<Pair<String, T>>()
        synchronized(lock) {
            val prev = map.remove(key)
            if (prev != null) {
                totalBytes = (totalBytes - prev.bytes).coerceAtLeast(0L)
                if (prev.value !== value) {
                    evicted.add(key to prev.value)
                }
            }
            while (totalBytes + itemBytes > maxBudgetBytes && map.isNotEmpty()) {
                val candidate = map.entries.firstOrNull { !pinnedKeys.contains(it.key) }
                    ?: map.entries.first()
                val evKey = candidate.key
                val evEntry = candidate.value
                map.remove(evKey)
                totalBytes = (totalBytes - evEntry.bytes).coerceAtLeast(0L)
                evicted.add(evKey to evEntry.value)
            }
            map[key] = Entry(value, itemBytes)
            totalBytes += itemBytes
        }
        evicted.forEach { (k, v) -> runCatching { onEvict(k, v) } }
        return true
    }

    fun trimToBytes(targetBytes: Long): Int {
        val safeTarget = targetBytes.coerceAtLeast(0L)
        val evicted = ArrayList<Pair<String, T>>()
        synchronized(lock) {
            while (totalBytes > safeTarget && map.isNotEmpty()) {
                val candidate = map.entries.firstOrNull { !pinnedKeys.contains(it.key) }
                    ?: map.entries.first()
                map.remove(candidate.key)
                totalBytes = (totalBytes - candidate.value.bytes).coerceAtLeast(0L)
                evicted.add(candidate.key to candidate.value.value)
            }
        }
        evicted.forEach { (k, v) -> runCatching { onEvict(k, v) } }
        return evicted.size
    }

    fun invalidateDocument(docId: String): Int {
        val prefix = "$docId:"
        val removed = ArrayList<Pair<String, T>>()
        synchronized(lock) {
            val iter = map.entries.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                if (entry.key.startsWith(prefix)) {
                    totalBytes = (totalBytes - entry.value.bytes).coerceAtLeast(0L)
                    pinnedKeys.remove(entry.key)
                    removed.add(entry.key to entry.value.value)
                    iter.remove()
                }
            }
        }
        removed.forEach { (k, v) -> runCatching { onEvict(k, v) } }
        return removed.size
    }

    fun evictInactiveDocuments(
        activeDocIds: Set<String>,
        maxRetainedInactiveBytes: Long = 0L
    ): Int {
        val safeMax = maxRetainedInactiveBytes.coerceAtLeast(0L)
        val evicted = ArrayList<Pair<String, T>>()
        synchronized(lock) {
            var inactiveBytes = 0L
            val inactiveEntries = ArrayList<Map.Entry<String, Entry<T>>>()
            for (entry in map.entries) {
                val docId = entry.key.substringBefore(':')
                if (docId !in activeDocIds) {
                    inactiveBytes += entry.value.bytes
                    inactiveEntries.add(entry)
                }
            }
            for (entry in inactiveEntries) {
                if (inactiveBytes <= safeMax) break
                val docId = entry.key.substringBefore(':')
                if (docId in activeDocIds) continue
                map.remove(entry.key)
                pinnedKeys.remove(entry.key)
                totalBytes = (totalBytes - entry.value.bytes).coerceAtLeast(0L)
                inactiveBytes = (inactiveBytes - entry.value.bytes).coerceAtLeast(0L)
                evicted.add(entry.key to entry.value.value)
            }
        }
        evicted.forEach { (k, v) -> runCatching { onEvict(k, v) } }
        return evicted.size
    }

    fun clear() {
        val removed = ArrayList<Pair<String, T>>()
        synchronized(lock) {
            map.entries.forEach { removed.add(it.key to it.value.value) }
            map.clear()
            pinnedKeys.clear()
            totalBytes = 0L
        }
        removed.forEach { (k, v) -> runCatching { onEvict(k, v) } }
    }
}

class AndroidBitmapPageCache(
    maxBudgetBytes: Long = PageBitmapLruCache.DEFAULT_BUDGET_BYTES
) {
    private val delegate = PageBitmapLruCache<Bitmap>(
        maxBudgetBytes = maxBudgetBytes,
        sizeOf = { bmp ->
            bmp.allocationByteCount.toLong().coerceAtLeast((bmp.width.toLong() * bmp.height.toLong() * 4L))
        },
        onEvict = { _, _ ->
            // Leave evicted Bitmaps non-recycled until GC so Compose ImageBitmap snapshots never crash mid-draw
        }
    )

    val maxBudgetBytes: Long get() = delegate.maxBudgetBytes
    val currentBytes: Long get() = delegate.currentBytes
    val size: Int get() = delegate.size

    fun get(docId: String, pageNumber: Int, bucketWidthPx: Int): Bitmap? {
        val key = PageBitmapLruCache.makeKey(docId, pageNumber, bucketWidthPx)
        return delegate.get(key)?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
    }

    fun put(docId: String, pageNumber: Int, bucketWidthPx: Int, bitmap: Bitmap) {
        val key = PageBitmapLruCache.makeKey(docId, pageNumber, bucketWidthPx)
        delegate.put(key, bitmap)
    }

    fun pinVisibleWindow(docId: String, pages: Collection<Int>, bucketWidthPx: Int) {
        val bucket = StudyDocumentRenderer.quantizeWidthBucket(bucketWidthPx)
        delegate.pinWindow(pages.map { PageBitmapLruCache.makeKey(docId, it, bucket) })
    }

    fun pinMultiDocumentWindows(windows: Collection<Triple<String, Collection<Int>, Int>>) {
        val keys = buildList {
            for ((docId, pages, widthPx) in windows) {
                val bucket = StudyDocumentRenderer.quantizeWidthBucket(widthPx)
                pages.forEach { p -> add(PageBitmapLruCache.makeKey(docId, p, bucket)) }
            }
        }
        delegate.pinWindow(keys)
    }

    fun evictInactiveDocuments(
        activeDocIds: Set<String>,
        maxRetainedInactiveBytes: Long = 0L
    ): Int = delegate.evictInactiveDocuments(activeDocIds, maxRetainedInactiveBytes)

    @Suppress("DEPRECATION")
    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> delegate.clear()
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> delegate.trimToBytes(maxBudgetBytes / 3L)
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> delegate.trimToBytes(maxBudgetBytes / 2L)
        }
    }

    fun invalidateDocument(docId: String) {
        delegate.invalidateDocument(docId)
    }

    fun clear() {
        delegate.clear()
    }
}

/**
 * Thread-safe, cancellation-friendly renderer adapter over Android's PdfRenderer & BitmapFactory.
 */
object StudyDocumentRenderer {
    private val pdfMutex = Mutex()

    /** Selects existing PDF text between two points given as 0..1 page fractions (Android 15+). */
    @androidx.annotation.RequiresApi(35)
    suspend fun selectPageText(
        file: File,
        pageNumber: Int,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float
    ): Pair<String, List<com.example.model.NormalizedRect>>? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        pdfMutex.withLock {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.openPage(pageNumber).use { page ->
                        val w = page.width.toFloat()
                        val h = page.height.toFloat()
                        fun boundary(x: Float, y: Float) = android.graphics.pdf.models.selection.SelectionBoundary(
                            android.graphics.Point((x * w).toInt(), (y * h).toInt())
                        )
                        val contents = page.selectContent(boundary(startX, startY), boundary(endX, endY))
                            ?.selectedTextContents.orEmpty()
                        val rects = contents.flatMap { it.bounds }.map {
                            com.example.model.NormalizedRect(it.left / w, it.top / h, it.width() / w, it.height() / h)
                        }
                        if (rects.isEmpty()) null else contents.joinToString("\n") { it.text } to rects
                    }
                }
            }
        }
    }
    private val pageAspectCache = ConcurrentHashMap<String, Float>()

    fun getCachedPageAspectRatio(docId: String, pageNumber: Int): Float? =
        pageAspectCache["$docId:$pageNumber"]

    private fun recordPageAspectRatio(docId: String, pageNumber: Int, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        if (pageAspectCache.size > 2048) {
            pageAspectCache.clear()
        }
        pageAspectCache["$docId:$pageNumber"] = (width.toFloat() / height.toFloat()).coerceIn(0.25f, 4.0f)
    }

    internal fun openNativePdfRenderer(
        descriptor: ParcelFileDescriptor,
        password: String?
    ): PdfRenderer {
        return try {
            if (!password.isNullOrBlank()) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    val loadParams = android.graphics.pdf.LoadParams.Builder()
                        .setPassword(password)
                        .build()
                    PdfRenderer(descriptor, loadParams)
                } else {
                    throw StudyDocumentRenderException(
                        StudyDocRenderErrorReason.UNSUPPORTED_ENCRYPTION,
                        "Encrypted PDF decryption requires Android 15+ (API 35+) on this device."
                    )
                }
            } else {
                PdfRenderer(descriptor)
            }
        } catch (already: StudyDocumentRenderException) {
            throw already
        } catch (sec: SecurityException) {
            val lowerMsg = sec.message.orEmpty().lowercase()
            when {
                lowerMsg.contains("unsupported encryption") ||
                    lowerMsg.contains("cipher") ||
                    lowerMsg.contains("security handler") -> {
                    throw StudyDocumentRenderException(
                        StudyDocRenderErrorReason.UNSUPPORTED_ENCRYPTION,
                        "This PDF uses an encryption cipher unsupported by Android PdfRenderer.",
                        sec
                    )
                }
                !password.isNullOrBlank() -> {
                    throw StudyDocumentRenderException(
                        StudyDocRenderErrorReason.BAD_PASSWORD,
                        "Incorrect PDF password. Please verify and try again.",
                        sec
                    )
                }
                else -> {
                    throw StudyDocumentRenderException(
                        StudyDocRenderErrorReason.PASSWORD_PROTECTED,
                        "This PDF is password-protected. Enter the password to unlock it for this session.",
                        sec
                    )
                }
            }
        } catch (io: IOException) {
            val lowerMsg = io.message.orEmpty().lowercase()
            if (lowerMsg.contains("password")) {
                throw StudyDocumentRenderException(
                    if (!password.isNullOrBlank()) StudyDocRenderErrorReason.BAD_PASSWORD else StudyDocRenderErrorReason.PASSWORD_PROTECTED,
                    if (!password.isNullOrBlank()) "Incorrect PDF password." else "This PDF requires a password to unlock.",
                    io
                )
            }
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.CORRUPTED,
                "PDF file appears corrupted or malformed.",
                io
            )
        } catch (oom: OutOfMemoryError) {
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.RENDERER_CRASH,
                "PdfRenderer ran out of memory opening this PDF.",
                oom
            )
        } catch (t: Throwable) {
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.RENDERER_CRASH,
                StudyDocumentDiagnostics.sanitizeNoSecrets(t.message, password)
                    .ifBlank { "Native PdfRenderer failed unexpectedly." },
                t
            )
        }
    }

    suspend fun readPageAspectRatio(
        docId: String,
        file: File,
        mimeType: String,
        pageNumber: Int,
        password: String? = null
    ): Float? {
        pageAspectCache["$docId:$pageNumber"]?.let { return it }
        coroutineContext.ensureActive()
        val ratio = withContext(Dispatchers.IO) {
            if (!file.exists() || file.length() <= 0L) return@withContext null
            if (mimeType.equals("application/pdf", ignoreCase = true)) {
                if (password.isNullOrBlank() && PdfStructureParser.detectEncryption(file)) {
                    return@withContext null
                }
                pdfMutex.withLock {
                    runCatching {
                        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                            openNativePdfRenderer(pfd, password).use { renderer ->
                                val total = renderer.pageCount
                                if (total <= 0) return@use null
                                val safeIdx = pageNumber.coerceIn(0, total - 1)
                                renderer.openPage(safeIdx).use { page ->
                                    val w = page.width
                                    val h = page.height
                                    if (w > 0 && h > 0) (w.toFloat() / h.toFloat()).coerceIn(0.25f, 4.0f) else null
                                }
                            }
                        }
                    }.getOrNull()
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    (bounds.outWidth.toFloat() / bounds.outHeight.toFloat()).coerceIn(0.25f, 4.0f)
                } else null
            }
        }
        if (ratio != null) {
            if (pageAspectCache.size > 2048) pageAspectCache.clear()
            pageAspectCache["$docId:$pageNumber"] = ratio
        }
        return ratio
    }

    fun quantizeWidthBucket(targetWidthPx: Int): Int =
        ((targetWidthPx.coerceIn(200, 2200) + 119) / 120) * 120

    fun computeAdaptiveCacheBudgetBytes(context: Context): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memClassMb = am?.memoryClass?.takeIf { it > 0 } ?: 192
        val targetBytes = (memClassMb.toLong() * 1024L * 1024L) / 6L
        return targetBytes.coerceIn(32L * 1024L * 1024L, 96L * 1024L * 1024L)
    }

    fun buildAppearanceColorMatrix(
        appearance: ReadingAppearance,
        brightness: Float,
        contrast: Float
    ): ColorMatrix? {
        val b = brightness.coerceIn(0.65f, 1.4f)
        val c = contrast.coerceIn(0.65f, 1.4f)

        val base = when (appearance) {
            ReadingAppearance.LIGHT -> {
                if (b == 1f && c == 1f) return null
                ColorMatrix()
            }
            ReadingAppearance.DARK -> {
                // Scan/diagram-safe luminance-inverting matrix:
                // Turns white paper into soft slate (#141821) and dark ink to readable light gray
                // without blowing out saturated colors or muddy chart gradients.
                ColorMatrix(
                    floatArrayOf(
                        -0.86f, 0f, 0f, 0f, 232f,
                        0f, -0.86f, 0f, 0f, 235f,
                        0f, 0f, -0.82f, 0f, 240f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ReadingAppearance.SEPIA -> {
                ColorMatrix(
                    floatArrayOf(
                        0.96f, 0.04f, 0.02f, 0f, 0f,
                        0.04f, 0.90f, 0.02f, 0f, -2f,
                        0.02f, 0.03f, 0.76f, 0f, -12f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ReadingAppearance.PAPER -> {
                ColorMatrix(
                    floatArrayOf(
                        0.98f, 0.01f, 0f, 0f, 2f,
                        0.01f, 0.96f, 0.01f, 0f, -1f,
                        0f, 0.01f, 0.90f, 0f, -4f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
        }

        if (b != 1f || c != 1f) {
            val translate = (1f - c) * 128f + (b - 1f) * 85f
            val bcMatrix = ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, translate,
                    0f, c, 0f, 0f, translate,
                    0f, 0f, c, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            base.postConcat(bcMatrix)
        }
        return base
    }

    suspend fun renderPage(
        docId: String,
        file: File,
        mimeType: String,
        pageNumber: Int,
        targetWidthPx: Int,
        cache: AndroidBitmapPageCache? = null,
        password: String? = null
    ): Bitmap {
        val bucketW = quantizeWidthBucket(targetWidthPx)
        cache?.get(docId, pageNumber, bucketW)?.let { return it }

        coroutineContext.ensureActive()

        val rendered = withContext(Dispatchers.IO) {
            coroutineContext.ensureActive()
            if (!file.exists() || !file.isFile) {
                throw StudyDocumentRenderException(
                    StudyDocRenderErrorReason.MISSING_FILE,
                    "Study document file could not be located in private storage."
                )
            }
            if (file.length() <= 0L) {
                throw StudyDocumentRenderException(
                    StudyDocRenderErrorReason.CORRUPTED,
                    "Study document file is empty (0 bytes) and appears damaged."
                )
            }
            if (mimeType.equals("application/pdf", ignoreCase = true)) {
                renderPdfPageInternal(file, pageNumber, bucketW, password)
            } else {
                renderImageInternal(file, mimeType, bucketW)
            }
        }

        coroutineContext.ensureActive()
        StudyDocumentDiagnostics.validateRenderedBitmap(rendered, pageNumber)
        recordPageAspectRatio(docId, pageNumber, rendered.width, rendered.height)
        cache?.put(docId, pageNumber, bucketW, rendered)
        return rendered
    }

    private suspend fun renderPdfPageInternal(
        file: File,
        pageNumber: Int,
        targetWidthPx: Int,
        password: String?
    ): Bitmap = pdfMutex.withLock {
        coroutineContext.ensureActive()
        if (password.isNullOrBlank() && PdfStructureParser.detectEncryption(file)) {
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.PASSWORD_PROTECTED,
                "This PDF is password-protected. Enter its password to unlock it in memory."
            )
        }
        val pfd = try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        } catch (e: java.io.FileNotFoundException) {
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.MISSING_FILE,
                "Document file is missing from private storage.",
                e
            )
        } catch (e: IOException) {
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.IO_ERROR,
                "Unable to open PDF descriptor.",
                e
            )
        }

        pfd.use { descriptor ->
            val renderer = openNativePdfRenderer(descriptor, password)
            renderer.use { r ->
                val total = r.pageCount
                if (total <= 0) {
                    throw StudyDocumentRenderException(
                        StudyDocRenderErrorReason.ZERO_PAGES,
                        "PDF contains zero pages."
                    )
                }
                val safeIndex = pageNumber.coerceIn(0, total - 1)
                try {
                    r.openPage(safeIndex).use { page ->
                        val srcW = page.width
                        val srcH = page.height
                        if (srcW <= 0 || srcH <= 0) {
                            throw StudyDocumentRenderException(
                                StudyDocRenderErrorReason.CORRUPTED,
                                "Page ${safeIndex + 1} has invalid zero dimensions."
                            )
                        }
                        val scale = (targetWidthPx.toFloat() / srcW.toFloat()).coerceIn(0.20f, 3.2f)
                        val outW = (srcW * scale).toInt().coerceIn(48, 2400)
                        val outH = (srcH * scale).toInt().coerceIn(48, 3400)

                        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        canvas.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        StudyDocumentDiagnostics.validateRenderedBitmap(bmp, safeIndex)
                    }
                } catch (known: StudyDocumentRenderException) {
                    throw known
                } catch (oom: OutOfMemoryError) {
                    throw StudyDocumentRenderException(
                        StudyDocRenderErrorReason.RENDERER_CRASH,
                        "Out of memory while rendering page ${safeIndex + 1}.",
                        oom
                    )
                } catch (t: Throwable) {
                    throw StudyDocumentRenderException(
                        StudyDocRenderErrorReason.RENDERER_CRASH,
                        StudyDocumentDiagnostics.sanitizeNoSecrets(t.message, password)
                            .ifBlank { "Renderer failed while drawing page ${safeIndex + 1}." },
                        t
                    )
                }
            }
        }
    }

    private fun renderImageInternal(
        file: File,
        mimeType: String,
        targetWidthPx: Int
    ): Bitmap {
        val kind = StudyDocumentKind.fromMimeOrExtension(mimeType, file.extension)
        if (kind == null || kind == StudyDocumentKind.PDF) {
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.UNSUPPORTED,
                "Unsupported study image format: $mimeType"
            )
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) {
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.CORRUPTED,
                "Image file appears corrupted or empty."
            )
        }

        var inSampleSize = 1
        while ((rawW / (inSampleSize * 2)) >= targetWidthPx && inSampleSize < 16) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            ?: throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.CORRUPTED,
                "Failed to decode study image."
            )

        if (decoded.width > targetWidthPx) {
            val scaledH = ((targetWidthPx.toFloat() / decoded.width) * decoded.height).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(decoded, targetWidthPx, scaledH, true)
            if (scaled !== decoded) decoded.recycle()
            return scaled
        }
        return decoded
    }
}
