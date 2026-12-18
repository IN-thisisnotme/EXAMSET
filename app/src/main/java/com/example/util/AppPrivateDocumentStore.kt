package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.LoadParams
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.StatFs
import android.provider.OpenableColumns
import com.example.data.AppDatabase
import com.example.data.StudyDocumentEntity
import com.example.model.CanvasObjectKind
import com.example.model.DocumentViewerPrefs
import com.example.model.ImportQuotaState
import com.example.model.LimitExceededDetails
import com.example.model.LimitExceededReason
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.StudyDocumentGeometry
import com.example.model.StudyDocumentJsonCodec
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

enum class StudyDocumentKind(val mimeType: String, val extension: String) {
    PDF("application/pdf", "pdf"),
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg"),
    WEBP("image/webp", "webp");

    val isPdf: Boolean get() = this == PDF

    companion object {
        fun fromMimeOrExtension(mime: String?, extension: String?): StudyDocumentKind? {
            val m = mime?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return when {
                m == "application/pdf" || extension.equals("pdf", ignoreCase = true) -> PDF
                m == "image/png" || extension.equals("png", ignoreCase = true) -> PNG
                m == "image/jpeg" || m == "image/jpg" || extension.equals("jpg", ignoreCase = true) || extension.equals("jpeg", ignoreCase = true) -> JPEG
                m == "image/webp" || extension.equals("webp", ignoreCase = true) -> WEBP
                else -> null
            }
        }
    }
}

data class DocumentProbeResult(
    val pageCount: Int,
    val kind: StudyDocumentKind
)

data class DocumentImportProgress(
    val bytesCopied: Long,
    val totalBytes: Long,
    val stageLabel: String
)

class DocumentPasswordRequiredException(
    message: String = "This PDF is password-protected.",
    val isBadPassword: Boolean = false
) : SecurityException(message)

interface DocumentIntegrityProber {
    fun probe(file: File, expectedKind: StudyDocumentKind): DocumentProbeResult
    fun probeWithPassword(file: File, expectedKind: StudyDocumentKind, password: String?): DocumentProbeResult =
        probe(file, expectedKind)
}

object DefaultAndroidDocumentProber : DocumentIntegrityProber {
    override fun probe(file: File, expectedKind: StudyDocumentKind): DocumentProbeResult =
        probeWithPassword(file, expectedKind, null)

    override fun probeWithPassword(
        file: File,
        expectedKind: StudyDocumentKind,
        password: String?
    ): DocumentProbeResult {
        if (!file.exists() || !file.isFile) {
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.MISSING_FILE,
                "Document file is missing or unreadable."
            )
        }
        if (file.length() <= 0L) {
            throw StudyDocumentRenderException(
                StudyDocRenderErrorReason.CORRUPTED,
                "Document file is empty (0 bytes) and appears malformed."
            )
        }
        return if (expectedKind == StudyDocumentKind.PDF) {
            val hasEncryptMarker = PdfStructureParser.detectEncryption(file)
            if (password.isNullOrBlank() && hasEncryptMarker) {
                throw DocumentPasswordRequiredException(
                    message = "This PDF requires a password to unlock.",
                    isBadPassword = false
                )
            }
            if (!password.isNullOrBlank() && hasEncryptMarker && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                throw StudyDocumentRenderException(
                    StudyDocRenderErrorReason.UNSUPPORTED_ENCRYPTION,
                    "Encrypted PDF decryption requires Android 15+ (API 35+) on this device."
                )
            }
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd.use { descriptor ->
                val renderer = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && !password.isNullOrBlank()) {
                        val loadParams = LoadParams.Builder().setPassword(password).build()
                        PdfRenderer(descriptor, loadParams)
                    } else {
                        PdfRenderer(descriptor)
                    }
                } catch (sec: SecurityException) {
                    val lowerMsg = sec.message.orEmpty().lowercase(Locale.ROOT)
                    when {
                        lowerMsg.contains("unsupported encryption") ||
                            lowerMsg.contains("cipher") ||
                            lowerMsg.contains("security handler") -> {
                            throw StudyDocumentRenderException(
                                StudyDocRenderErrorReason.UNSUPPORTED_ENCRYPTION,
                                "This PDF uses an unsupported encryption scheme.",
                                sec
                            )
                        }
                        !password.isNullOrBlank() && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM -> {
                            throw StudyDocumentRenderException(
                                StudyDocRenderErrorReason.UNSUPPORTED_ENCRYPTION,
                                "Encrypted PDF decryption requires Android 15+ (API 35+) on this device.",
                                sec
                            )
                        }
                        else -> {
                            val bad = !password.isNullOrBlank()
                            throw DocumentPasswordRequiredException(
                                message = if (bad) {
                                    "Incorrect PDF password. Please verify and try again."
                                } else {
                                    "This PDF is password-protected. Enter the password to unlock and import."
                                },
                                isBadPassword = bad
                            )
                        }
                    }
                }
                renderer.use { r ->
                    val count = r.pageCount
                    if (count <= 0) {
                        throw StudyDocumentRenderException(
                            StudyDocRenderErrorReason.ZERO_PAGES,
                            "PDF document contains zero readable pages."
                        )
                    }
                    r.openPage(0).use { page ->
                        if (page.width <= 0 || page.height <= 0) {
                            throw StudyDocumentRenderException(
                                StudyDocRenderErrorReason.CORRUPTED,
                                "PDF first page has invalid zero dimensions."
                            )
                        }
                    }
                    DocumentProbeResult(pageCount = count, kind = StudyDocumentKind.PDF)
                }
            }
        } else {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) {
                throw StudyDocumentRenderException(
                    StudyDocRenderErrorReason.CORRUPTED,
                    "Image file is corrupted or unsupported."
                )
            }
            DocumentProbeResult(pageCount = 1, kind = expectedKind)
        }
    }
}

sealed class DocumentImportOutcome {
    data class Imported(val document: StudyDocumentEntity) : DocumentImportOutcome()
    data class DuplicateDetected(
        val existingDocument: StudyDocumentEntity,
        val proposedTitle: String,
        val sha256Hash: String
    ) : DocumentImportOutcome()
    data class LimitExceeded(val details: LimitExceededDetails) : DocumentImportOutcome()
    data class PasswordRequired(
        val displayName: String,
        val uriString: String,
        val declaredMimeType: String?,
        val message: String,
        val isBadPassword: Boolean = false
    ) : DocumentImportOutcome()
}

data class UriPreflightInfo(
    val declaredSizeBytes: Long,
    val availableStorageBytes: Long
)

data class ImportedCanvasImageAsset(
    val assetRef: String,
    val widthPx: Int,
    val heightPx: Int,
    val mimeType: String
)

object AppPrivateDocumentStore {
    const val STUDY_DOCS_DIR_NAME = "study_docs"
    const val STUDY_DOC_ASSETS_DIR_NAME = "study_doc_assets"
    const val MAX_CANVAS_IMAGE_DIM_PX = 1600
    const val MAX_CANVAS_IMAGE_INPUT_BYTES = 25L * 1024L * 1024L
    const val MAX_CANVAS_IMAGE_STORED_BYTES = 4L * 1024L * 1024L
    private const val STORAGE_SAFETY_MARGIN_BYTES = 16L * 1024L * 1024L

    fun getStudyDocsDir(context: Context): File {
        val dir = File(context.filesDir, STUDY_DOCS_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getStudyDocAssetsDir(context: Context): File {
        val dir = File(context.filesDir, STUDY_DOC_ASSETS_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getAvailableStorageBytes(context: Context): Long {
        return runCatching {
            val dir = getStudyDocsDir(context)
            val stat = StatFs(dir.absolutePath)
            stat.availableBytes
        }.getOrDefault(0L)
    }

    fun inspectUriPreflight(context: Context, uri: Uri): UriPreflightInfo {
        var declaredSize = -1L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !c.isNull(idx)) {
                        declaredSize = c.getLong(idx)
                    }
                }
            }
        }
        if (declaredSize <= 0L) {
            runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    if (pfd.statSize > 0L) declaredSize = pfd.statSize
                }
            }
        }
        return UriPreflightInfo(
            declaredSizeBytes = declaredSize,
            availableStorageBytes = getAvailableStorageBytes(context)
        )
    }

    fun evaluateImportQuotaPreflight(
        fileName: String,
        fileSizeBytes: Long,
        availableStorageBytes: Long,
        quotaState: ImportQuotaState,
        allowOneTimeOverride: Boolean = false,
        uriString: String = "",
        declaredMimeType: String? = null
    ): LimitExceededDetails? {
        val perFileCap = quotaState.effectivePerFileLimitBytes

        if (fileSizeBytes > 0L && availableStorageBytes > 0L &&
            fileSizeBytes > (availableStorageBytes - STORAGE_SAFETY_MARGIN_BYTES).coerceAtLeast(0L)
        ) {
            return LimitExceededDetails(
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                configuredCapBytes = perFileCap,
                availableStorageBytes = availableStorageBytes,
                reason = LimitExceededReason.INSUFFICIENT_STORAGE,
                explanation = "Only ${StudyDocumentGeometry.formatBytesHuman(availableStorageBytes)} of device storage is available for this ${StudyDocumentGeometry.formatBytesHuman(fileSizeBytes)} document.",
                canOneTimeOverride = false,
                pendingUriString = uriString,
                pendingDisplayName = fileName,
                pendingDeclaredMime = declaredMimeType
            )
        }

        if (!allowOneTimeOverride && fileSizeBytes > 0L && fileSizeBytes > perFileCap) {
            return LimitExceededDetails(
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                configuredCapBytes = perFileCap,
                availableStorageBytes = availableStorageBytes,
                reason = LimitExceededReason.PER_FILE_CAP,
                explanation = "\"$fileName\" (${StudyDocumentGeometry.formatBytesHuman(fileSizeBytes)}) exceeds your ${quotaState.policyPreset.label} per-file limit (${StudyDocumentGeometry.formatBytesHuman(perFileCap)}).",
                canOneTimeOverride = true,
                pendingUriString = uriString,
                pendingDisplayName = fileName,
                pendingDeclaredMime = declaredMimeType
            )
        }

        // [DEPRECATED 2026-12-13] Reason: MONTHLY_BUDGET_LOCKED preflight check retired with Monthly Budget removal. Restore if: monthly quota tracking returns.
        return null
    }

    /**
     * Validates a storage filename strictly (UUID.<ext>, no slashes or traversal).
     */
    fun resolvePrivateFile(context: Context, storageRef: String): File {
        val clean = sanitizeStorageRef(storageRef)
            ?: throw SecurityException("Unsafe document storage reference: $storageRef")
        val dir = getStudyDocsDir(context).canonicalFile
        val target = File(dir, clean).canonicalFile
        if (target.parentFile != dir) {
            throw SecurityException("Path escape detected for storageRef: $storageRef")
        }
        return target
    }

    fun sanitizeStorageRef(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains("..")) return null
        val safeRegex = Regex("""^[A-Za-z0-9_-]{8,64}\.(pdf|png|jpg|jpeg|webp)$""", RegexOption.IGNORE_CASE)
        return if (safeRegex.matches(trimmed)) trimmed else null
    }

    fun sanitizeAssetRef(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains("..")) return null
        val safeRegex = Regex("""^[A-Za-z0-9_-]{8,96}\.(png|jpg|jpeg|webp)$""", RegexOption.IGNORE_CASE)
        return if (safeRegex.matches(trimmed)) trimmed else null
    }

    fun resolvePrivateAssetFile(context: Context, assetRef: String): File {
        val clean = sanitizeAssetRef(assetRef)
            ?: throw SecurityException("Unsafe canvas image asset reference: $assetRef")
        val dir = getStudyDocAssetsDir(context).canonicalFile
        val target = File(dir, clean).canonicalFile
        if (target.parentFile != dir) {
            throw SecurityException("Path escape detected for assetRef: $assetRef")
        }
        return target
    }

    fun sanitizeDisplayTitle(rawName: String?, fallback: String = "Study Document"): String {
        val base = rawName.orEmpty()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("""[\u0000-\u001F\u007F]"""), "")
            .trim()
        return base.ifBlank { fallback }.take(120)
    }

    /**
     * Sanitizes a relative ZIP entry name to block Zip-Slip traversal, Windows drives, backslashes, and control chars.
     */
    fun sanitizeZipEntryPath(rawEntryName: String?): String? {
        if (rawEntryName.isNullOrBlank()) return null
        val trimmed = rawEntryName.trim()
        if (trimmed.startsWith("/") || trimmed.startsWith("\\")) return null
        if (trimmed.contains('\\')) return null
        if (trimmed.any { it.code < 0x20 || it.code == 0x7F }) return null
        if (Regex("""^[A-Za-z]:""").containsMatchIn(trimmed)) return null
        val segments = trimmed.split('/')
        if (segments.any { it.isEmpty() || it == "." || it == ".." }) return null
        return segments.joinToString("/")
    }

    fun detectKindFromMagicBytes(header: ByteArray): StudyDocumentKind? {
        if (header.size >= 5 &&
            header[0] == 0x25.toByte() && // %
            header[1] == 0x50.toByte() && // P
            header[2] == 0x44.toByte() && // D
            header[3] == 0x46.toByte() && // F
            header[4] == 0x2D.toByte()    // -
        ) {
            return StudyDocumentKind.PDF
        }
        if (header.size >= 8 &&
            header[0] == 0x89.toByte() &&
            header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() &&
            header[3] == 0x47.toByte() &&
            header[4] == 0x0D.toByte() &&
            header[5] == 0x0A.toByte() &&
            header[6] == 0x1A.toByte() &&
            header[7] == 0x0A.toByte()
        ) {
            return StudyDocumentKind.PNG
        }
        if (header.size >= 3 &&
            header[0] == 0xFF.toByte() &&
            header[1] == 0xD8.toByte() &&
            header[2] == 0xFF.toByte()
        ) {
            return StudyDocumentKind.JPEG
        }
        if (header.size >= 12 &&
            header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() &&
            header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() &&
            header[11] == 'P'.code.toByte()
        ) {
            return StudyDocumentKind.WEBP
        }
        return null
    }

    suspend fun importFromUri(
        context: Context,
        db: AppDatabase,
        uri: Uri,
        displayName: String,
        declaredMimeType: String?,
        linkedSubject: String = "",
        allowDuplicate: Boolean = false,
        quotaState: ImportQuotaState? = null,
        allowOneTimeOverride: Boolean = false,
        password: String? = null,
        defaultReadingAppearance: ReadingAppearance = ReadingAppearance.LIGHT,
        defaultReadingMode: ReadingMode = ReadingMode.CONTINUOUS,
        onProgress: (DocumentImportProgress) -> Unit = {},
        prober: DocumentIntegrityProber = DefaultAndroidDocumentProber
    ): DocumentImportOutcome {
        val cleanName = sanitizeDisplayTitle(displayName)
        val preflight = inspectUriPreflight(context, uri)
        if (quotaState != null) {
            val exceeded = evaluateImportQuotaPreflight(
                fileName = cleanName,
                fileSizeBytes = preflight.declaredSizeBytes,
                availableStorageBytes = preflight.availableStorageBytes,
                quotaState = quotaState,
                allowOneTimeOverride = allowOneTimeOverride,
                uriString = uri.toString(),
                declaredMimeType = declaredMimeType
            )
            if (exceeded != null) {
                return DocumentImportOutcome.LimitExceeded(exceeded)
            }
        }

        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open selected document.")
        return try {
            stream.use {
                // Markdown / text / EPUB is converted first, then imported through the normal PDF checks.
                val asEpub = EpubTextExtractor.isEpub(cleanName, declaredMimeType)
                val asText = asEpub || MarkdownPdfConverter.isTextDocument(cleanName, declaredMimeType)
                val kept = if (asText) ReflowSources.stage(context, it) else null
                val raw = kept?.inputStream() ?: it
                val epub = if (asEpub) EpubPdfImport.convert(raw, context.cacheDir) else null
                val markdown = if (asText && !asEpub) MarkdownPdfConverter.toRendered(raw) else null
                val source = when {
                    epub != null -> epub.pdf.inputStream()
                    markdown != null -> markdown.pdf.inputStream()
                    else -> it
                }
                if (kept != null) raw.close()
                val outcome = importFromStream(
                    context = context,
                    db = db,
                    input = source,
                    initialOutline = epub?.outline
                        ?: markdown?.let { md -> MarkdownOutline.build(md.headings) }.orEmpty(),
                    displayName = cleanName,
                    declaredMimeType = if (asText) "application/pdf" else declaredMimeType,
                    linkedSubject = linkedSubject,
                    allowDuplicate = allowDuplicate,
                    expectedTotalBytes = if (asText) -1L else preflight.declaredSizeBytes,
                    quotaState = quotaState,
                    allowOneTimeOverride = allowOneTimeOverride,
                    availableStorageBytes = preflight.availableStorageBytes,
                    uriString = uri.toString(),
                    password = password,
                    defaultReadingAppearance = defaultReadingAppearance,
                    defaultReadingMode = defaultReadingMode,
                    onProgress = onProgress,
                    prober = prober
                )
                if (kept != null) {
                    if (outcome is DocumentImportOutcome.Imported) {
                        ReflowSources.commit(context, kept, outcome.document.id, asEpub)
                    } else {
                        kept.delete()
                    }
                }
                outcome
            }
        } catch (pw: DocumentPasswordRequiredException) {
            DocumentImportOutcome.PasswordRequired(
                displayName = cleanName,
                uriString = uri.toString(),
                declaredMimeType = declaredMimeType,
                message = pw.message ?: "This PDF is password-protected.",
                isBadPassword = pw.isBadPassword
            )
        }
    }

    suspend fun importFromStream(
        context: Context,
        db: AppDatabase,
        input: InputStream,
        displayName: String,
        declaredMimeType: String?,
        linkedSubject: String = "",
        allowDuplicate: Boolean = false,
        expectedTotalBytes: Long = -1L,
        quotaState: ImportQuotaState? = null,
        allowOneTimeOverride: Boolean = false,
        availableStorageBytes: Long = getAvailableStorageBytes(context),
        uriString: String = "",
        password: String? = null,
        defaultReadingAppearance: ReadingAppearance = ReadingAppearance.LIGHT,
        defaultReadingMode: ReadingMode = ReadingMode.CONTINUOUS,
        onProgress: (DocumentImportProgress) -> Unit = {},
        prober: DocumentIntegrityProber = DefaultAndroidDocumentProber,
        initialOutline: List<com.example.model.DocumentOutlineNode> = emptyList()
    ): DocumentImportOutcome {
        val cleanName = sanitizeDisplayTitle(displayName)
        val dir = getStudyDocsDir(context)
        val tempFile = File(dir, "tmp_${UUID.randomUUID()}.part")
        try {
            coroutineContext.ensureActive()
            val header = ByteArray(16)
            var headerLen = 0
            while (headerLen < header.size) {
                coroutineContext.ensureActive()
                val r = input.read(header, headerLen, header.size - headerLen)
                if (r <= 0) break
                headerLen += r
            }
            if (headerLen < 4) {
                throw IllegalArgumentException("File is too small or empty to be a valid PDF or image.")
            }

            val detectedKind = detectKindFromMagicBytes(header.copyOf(headerLen))
                ?: throw IllegalArgumentException("Unsupported or mismatched file signature. Only valid PDF, PNG, JPEG, or WebP files are accepted.")

            if (!declaredMimeType.isNullOrBlank()) {
                val normalizedMime = declaredMimeType.trim().lowercase(Locale.ROOT)
                val mimeMatches = when (detectedKind) {
                    StudyDocumentKind.PDF -> normalizedMime == "application/pdf"
                    StudyDocumentKind.PNG -> normalizedMime == "image/png"
                    StudyDocumentKind.JPEG -> normalizedMime == "image/jpeg" || normalizedMime == "image/jpg"
                    StudyDocumentKind.WEBP -> normalizedMime == "image/webp"
                }
                if (!mimeMatches && normalizedMime != "application/octet-stream") {
                    throw IllegalArgumentException("File MIME type ($normalizedMime) does not match actual ${detectedKind.extension.uppercase(Locale.ROOT)} content.")
                }
            }

            val hardCapBytes: Long? = if (quotaState != null && !allowOneTimeOverride) {
                quotaState.effectivePerFileLimitBytes
            } else null

            val digest = MessageDigest.getInstance("SHA-256")
            var totalBytes = 0L
            var lastReportedBytes = 0L
            onProgress(DocumentImportProgress(0L, expectedTotalBytes, "Streaming file into private storage…"))

            FileOutputStream(tempFile).use { out ->
                out.write(header, 0, headerLen)
                digest.update(header, 0, headerLen)
                totalBytes += headerLen

                val buf = ByteArray(64 * 1024)
                while (true) {
                    coroutineContext.ensureActive()
                    val read = input.read(buf)
                    if (read <= 0) break
                    totalBytes += read
                    if (hardCapBytes != null && totalBytes > hardCapBytes && quotaState != null) {
                        val exceeded = evaluateImportQuotaPreflight(
                            fileName = cleanName,
                            fileSizeBytes = totalBytes,
                            availableStorageBytes = availableStorageBytes,
                            quotaState = quotaState,
                            allowOneTimeOverride = false,
                            uriString = uriString,
                            declaredMimeType = declaredMimeType
                        )
                        if (exceeded != null) {
                            return DocumentImportOutcome.LimitExceeded(exceeded)
                        }
                    }
                    // [DEPRECATED 2026-12-13] Reason: Monthly Budget stream guard retired with Monthly Budget removal.
                    out.write(buf, 0, read)
                    digest.update(buf, 0, read)
                    if (totalBytes - lastReportedBytes >= 256L * 1024L) {
                        lastReportedBytes = totalBytes
                        onProgress(
                            DocumentImportProgress(
                                bytesCopied = totalBytes,
                                totalBytes = expectedTotalBytes,
                                stageLabel = "Copying & hashing…"
                            )
                        )
                    }
                }
            }

            coroutineContext.ensureActive()
            onProgress(DocumentImportProgress(totalBytes, maxOf(totalBytes, expectedTotalBytes), "Verifying document integrity…"))

            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            val probeResult = prober.probeWithPassword(tempFile, detectedKind, password)

            coroutineContext.ensureActive()
            if (!allowDuplicate) {
                val existing = db.studyDocumentDao().findDocumentBySha256(sha256)
                if (existing != null) {
                    return DocumentImportOutcome.DuplicateDetected(
                        existingDocument = existing,
                        proposedTitle = cleanName,
                        sha256Hash = sha256
                    )
                }
            }

            val docId = UUID.randomUUID().toString()
            val storageRef = "$docId.${detectedKind.extension}"
            val finalFile = resolvePrivateFile(context, storageRef)
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            val initialPrefs = DocumentViewerPrefs(
                customOutline = initialOutline,
                readingAppearance = defaultReadingAppearance,
                readingMode = defaultReadingMode
            )
            val now = System.currentTimeMillis()
            val entity = StudyDocumentEntity(
                id = docId,
                title = cleanName,
                mimeType = detectedKind.mimeType,
                sha256Hash = sha256,
                byteSize = totalBytes,
                pageCount = probeResult.pageCount,
                storageRef = storageRef,
                linkedSubject = linkedSubject.trim(),
                lastOpenedPage = 0,
                bookmarksJson = "[]",
                readingScrollOffset = 0f,
                viewerPrefsJson = StudyDocumentJsonCodec.encodeViewerPrefs(initialPrefs),
                createdAt = now,
                updatedAt = now
            )
            db.studyDocumentDao().upsertDocument(entity)
            return DocumentImportOutcome.Imported(entity)
        } finally {
            if (tempFile.exists()) {
                runCatching { tempFile.delete() }
            }
        }
    }

    suspend fun deleteDocumentCompletely(context: Context, db: AppDatabase, documentId: String) {
        val doc = db.studyDocumentDao().getDocumentById(documentId)
        db.studyDocumentDao().deleteDocumentById(documentId)
        if (doc != null) {
            runCatching {
                val file = resolvePrivateFile(context, doc.storageRef)
                if (file.exists()) file.delete()
            }
        }
        runCatching { sweepOrphanImageAssets(context, db) }
    }

    suspend fun importAnnotationImageFromUri(
        context: Context,
        uri: Uri
    ): ImportedCanvasImageAsset {
        val preflight = inspectUriPreflight(context, uri)
        if (preflight.declaredSizeBytes > MAX_CANVAS_IMAGE_INPUT_BYTES) {
            throw IllegalArgumentException("Selected image exceeds the 25 MB upload limit.")
        }
        val assetsDir = getStudyDocAssetsDir(context)
        val rawTempFile = File(assetsDir, "tmp_raw_${UUID.randomUUID()}.part")
        val outTempFile = File(assetsDir, "tmp_out_${UUID.randomUUID()}.part")
        var decodedBitmap: Bitmap? = null
        var scaledBitmap: Bitmap? = null
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to open selected image.")
            val detectedKind: StudyDocumentKind = stream.use { input ->
                val header = ByteArray(16)
                var headerLen = 0
                while (headerLen < header.size) {
                    coroutineContext.ensureActive()
                    val r = input.read(header, headerLen, header.size - headerLen)
                    if (r <= 0) break
                    headerLen += r
                }
                val kind = if (headerLen >= 4) {
                    detectKindFromMagicBytes(header.copyOf(headerLen))
                } else null
                if (kind == null || kind == StudyDocumentKind.PDF) {
                    throw IllegalArgumentException("Only valid PNG, JPEG, or WebP raster images are supported.")
                }
                var totalBytes = 0L
                FileOutputStream(rawTempFile).use { fos ->
                    fos.write(header, 0, headerLen)
                    totalBytes += headerLen
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buf)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_CANVAS_IMAGE_INPUT_BYTES) {
                            throw IllegalArgumentException("Selected image exceeds the 25 MB upload limit.")
                        }
                        fos.write(buf, 0, read)
                    }
                }
                kind
            }

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(rawTempFile.absolutePath, boundsOpts)
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) {
                throw IllegalArgumentException("Selected image is corrupted or unreadable.")
            }

            var sampleSize = 1
            while ((rawW / sampleSize) > MAX_CANVAS_IMAGE_DIM_PX * 2 ||
                (rawH / sampleSize) > MAX_CANVAS_IMAGE_DIM_PX * 2
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decodedBitmap = BitmapFactory.decodeFile(rawTempFile.absolutePath, decodeOpts)
                ?: throw IllegalArgumentException("Failed to decode selected raster image.")

            val curW = decodedBitmap.width
            val curH = decodedBitmap.height
            val longest = maxOf(curW, curH)
            val targetBitmap: Bitmap
            if (longest > MAX_CANVAS_IMAGE_DIM_PX) {
                val scale = MAX_CANVAS_IMAGE_DIM_PX.toFloat() / longest.toFloat()
                val dstW = (curW * scale).toInt().coerceAtLeast(1)
                val dstH = (curH * scale).toInt().coerceAtLeast(1)
                scaledBitmap = Bitmap.createScaledBitmap(decodedBitmap, dstW, dstH, true)
                targetBitmap = scaledBitmap
            } else {
                targetBitmap = decodedBitmap
            }

            val outExt: String
            val outMime: String
            val encodedBytes = ByteArrayOutputStream()
            if (detectedKind == StudyDocumentKind.PNG) {
                targetBitmap.compress(Bitmap.CompressFormat.PNG, 100, encodedBytes)
                if (encodedBytes.size() <= MAX_CANVAS_IMAGE_STORED_BYTES) {
                    outExt = "png"
                    outMime = StudyDocumentKind.PNG.mimeType
                } else {
                    encodedBytes.reset()
                    targetBitmap.compress(Bitmap.CompressFormat.JPEG, 88, encodedBytes)
                    outExt = "jpg"
                    outMime = StudyDocumentKind.JPEG.mimeType
                }
            } else {
                targetBitmap.compress(Bitmap.CompressFormat.JPEG, 90, encodedBytes)
                outExt = "jpg"
                outMime = StudyDocumentKind.JPEG.mimeType
            }

            val finalBytes = encodedBytes.toByteArray()
            if (finalBytes.isEmpty() || finalBytes.size > MAX_CANVAS_IMAGE_STORED_BYTES) {
                throw IllegalArgumentException("Processed image exceeds the 4 MB size budget.")
            }
            FileOutputStream(outTempFile).use { it.write(finalBytes) }

            val assetRef = "${UUID.randomUUID()}.$outExt"
            val destFile = resolvePrivateAssetFile(context, assetRef)
            if (!outTempFile.renameTo(destFile)) {
                outTempFile.copyTo(destFile, overwrite = true)
                outTempFile.delete()
            }
            return ImportedCanvasImageAsset(
                assetRef = assetRef,
                widthPx = targetBitmap.width,
                heightPx = targetBitmap.height,
                mimeType = outMime
            )
        } finally {
            if (scaledBitmap != null && scaledBitmap !== decodedBitmap && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
            if (decodedBitmap != null && !decodedBitmap.isRecycled) {
                decodedBitmap.recycle()
            }
            if (rawTempFile.exists()) runCatching { rawTempFile.delete() }
            if (outTempFile.exists()) runCatching { outTempFile.delete() }
        }
    }

    suspend fun sweepOrphanFiles(context: Context, db: AppDatabase): Int {
        val dir = getStudyDocsDir(context)
        val activeRefs = db.studyDocumentDao().getAllDocumentsOnce().mapNotNull { sanitizeStorageRef(it.storageRef) }.toSet()
        var removed = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.startsWith("tmp_") || file.name !in activeRefs)) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    removed++
                }
            }
        }
        return removed
    }

    suspend fun sweepOrphanImageAssets(context: Context, db: AppDatabase): Int {
        val dir = getStudyDocAssetsDir(context)
        val allAnnotations = db.studyDocumentDao().getAllAnnotationsOnce()
        val activeAssetRefs = mutableSetOf<String>()
        for (entity in allAnnotations) {
            val payload = StudyDocumentJsonCodec.parsePageAnnotations(entity.annotationsJson)
            for (obj in payload.canvasObjects) {
                if (obj.kind == CanvasObjectKind.IMAGE_OBJECT) {
                    sanitizeAssetRef(obj.assetRef)?.let { activeAssetRefs.add(it) }
                }
            }
        }
        var removed = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.startsWith("tmp_") || file.name !in activeAssetRefs)) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    removed++
                }
            }
        }
        return removed
    }
}
