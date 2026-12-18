package com.example.util

import android.graphics.Bitmap
import android.os.Build
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

enum class StudyDocDiagnosticKind(
    val badgeLabel: String,
    val defaultTitle: String,
    val isUnlockable: Boolean = false
) {
    PASSWORD_REQUIRED(
        badgeLabel = "LOCKED PDF",
        defaultTitle = "Password Required",
        isUnlockable = true
    ),
    BAD_PASSWORD(
        badgeLabel = "WRONG PASSWORD",
        defaultTitle = "Incorrect PDF Password",
        isUnlockable = true
    ),
    UNSUPPORTED_ENCRYPTION(
        badgeLabel = "UNSUPPORTED ENCRYPTION",
        defaultTitle = "Encryption Not Supported on This Renderer",
        isUnlockable = false
    ),
    MALFORMED_PDF(
        badgeLabel = "MALFORMED FILE",
        defaultTitle = "Corrupted or Malformed Document",
        isUnlockable = false
    ),
    MISSING_FILE(
        badgeLabel = "MISSING FILE",
        defaultTitle = "Document File Missing",
        isUnlockable = false
    ),
    ZERO_PAGES(
        badgeLabel = "EMPTY PDF",
        defaultTitle = "Document Has Zero Pages",
        isUnlockable = false
    ),
    UNSUPPORTED_FORMAT(
        badgeLabel = "UNSUPPORTED FORMAT",
        defaultTitle = "Unsupported File Format",
        isUnlockable = false
    ),
    RENDERER_CRASH(
        badgeLabel = "RENDERER ERROR",
        defaultTitle = "Page Renderer Failed",
        isUnlockable = false
    )
}

data class StudyDocRenderDiagnostic(
    val kind: StudyDocDiagnosticKind,
    val title: String = kind.defaultTitle,
    val message: String,
    val platformHint: String = defaultPlatformHint(kind),
    val pageNumber: Int? = null,
    val canRetry: Boolean = true
) {
    val isUnlockable: Boolean get() = kind.isUnlockable

    companion object {
        fun defaultPlatformHint(kind: StudyDocDiagnosticKind): String = when (kind) {
            StudyDocDiagnosticKind.PASSWORD_REQUIRED,
            StudyDocDiagnosticKind.BAD_PASSWORD ->
                "Android PdfRenderer keeps your unlocked handle in active session memory only and never writes passwords to storage."
            StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION ->
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    "Android PdfRenderer natively decrypts password-protected PDFs only on Android 15+ (API 35+); this device runs API ${Build.VERSION.SDK_INT}."
                } else {
                    "This PDF uses a proprietary or unsupported encryption handler rejected by Android PdfRenderer."
                }
            StudyDocDiagnosticKind.MALFORMED_PDF ->
                "PDF header, cross-reference table, or compressed object stream failed native PdfRenderer validation."
            StudyDocDiagnosticKind.MISSING_FILE ->
                "Private study storage reference could not be located on disk."
            StudyDocDiagnosticKind.ZERO_PAGES ->
                "Renderer reported zero readable pages in the catalog."
            StudyDocDiagnosticKind.UNSUPPORTED_FORMAT ->
                "Supported formats are PDF, PNG, JPEG, and WebP."
            StudyDocDiagnosticKind.RENDERER_CRASH ->
                "Android PdfRenderer or bitmap decoder returned an invalid/empty surface. Your annotations and session remain intact."
        }
    }
}

data class StudyDocPageRenderResult(
    val bitmap: Bitmap? = null,
    val diagnostic: StudyDocRenderDiagnostic? = null
) {
    val isSuccess: Boolean get() = bitmap != null && !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0 && diagnostic == null
}

/**
 * Process-memory-only password holder for encrypted PDFs active in the current session.
 * Passwords are never persisted to Room, SharedPreferences, DataStore, or files,
 * and byte/char arrays are zero-filled when cleared or replaced.
 */
class SessionPasswordVault {
    private val entries = ConcurrentHashMap<String, CharArray>()

    @Synchronized
    fun put(documentId: String, password: String) {
        if (documentId.isBlank() || password.isEmpty()) return
        entries.remove(documentId)?.fill('\u0000')
        entries[documentId] = password.toCharArray()
    }

    @Synchronized
    fun getOrNull(documentId: String): String? {
        val chars = entries[documentId] ?: return null
        return if (chars.isEmpty()) null else String(chars)
    }

    @Synchronized
    fun hasPassword(documentId: String): Boolean =
        entries[documentId]?.isNotEmpty() == true

    @Synchronized
    fun clearDocument(documentId: String) {
        entries.remove(documentId)?.fill('\u0000')
    }

    @Synchronized
    fun clearAll() {
        entries.values.forEach { it.fill('\u0000') }
        entries.clear()
    }

    @Synchronized
    fun size(): Int = entries.size
}

object StudyDocumentDiagnostics {

    fun sanitizeNoSecrets(rawMessage: String?, sensitiveSecret: String? = null): String {
        var sanitized = (rawMessage ?: "").trim()
        if (!sensitiveSecret.isNullOrEmpty()) {
            sanitized = sanitized.replace(sensitiveSecret, "[redacted]")
        }
        return sanitized
            .replace(Regex("""(?i)password\s*[:=]\s*\S+"""), "password=[redacted]")
            .take(280)
    }

    fun validateRenderedBitmap(bitmap: Bitmap?, pageNumber: Int? = null): Bitmap {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            throw StudyDocumentRenderException(
                reason = StudyDocRenderErrorReason.RENDERER_CRASH,
                message = buildString {
                    append("Renderer produced an empty or invalid surface")
                    if (pageNumber != null) append(" on page ${pageNumber + 1}")
                    append(".")
                }
            )
        }
        return bitmap
    }

    fun classifyThrowable(
        throwable: Throwable,
        pageNumber: Int? = null,
        passwordSupplied: Boolean = false,
        apiLevel: Int = Build.VERSION.SDK_INT
    ): StudyDocRenderDiagnostic {
        val pageLabel = pageNumber?.let { "page ${it + 1}" } ?: "this document"
        if (throwable is DocumentPasswordRequiredException) {
            val isUnsupportedApi = passwordSupplied && apiLevel < Build.VERSION_CODES.VANILLA_ICE_CREAM
            if (isUnsupportedApi) {
                return StudyDocRenderDiagnostic(
                    kind = StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION,
                    message = "Encrypted PDF decryption is not supported natively below Android 15 (current API $apiLevel).",
                    pageNumber = pageNumber
                )
            }
            val badPw = throwable.isBadPassword || passwordSupplied
            return StudyDocRenderDiagnostic(
                kind = if (badPw) StudyDocDiagnosticKind.BAD_PASSWORD else StudyDocDiagnosticKind.PASSWORD_REQUIRED,
                message = if (badPw) {
                    "Incorrect password for $pageLabel. Please re-enter the PDF password."
                } else {
                    "This PDF is encrypted. Unlock it for the active session without modifying your file."
                },
                pageNumber = pageNumber
            )
        }

        if (throwable is StudyDocumentRenderException) {
            val kind = when (throwable.reason) {
                StudyDocRenderErrorReason.PASSWORD_PROTECTED ->
                    if (passwordSupplied && apiLevel < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION
                    } else if (passwordSupplied) {
                        StudyDocDiagnosticKind.BAD_PASSWORD
                    } else {
                        StudyDocDiagnosticKind.PASSWORD_REQUIRED
                    }
                StudyDocRenderErrorReason.BAD_PASSWORD -> StudyDocDiagnosticKind.BAD_PASSWORD
                StudyDocRenderErrorReason.UNSUPPORTED_ENCRYPTION -> StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION
                StudyDocRenderErrorReason.CORRUPTED -> StudyDocDiagnosticKind.MALFORMED_PDF
                StudyDocRenderErrorReason.MISSING_FILE -> StudyDocDiagnosticKind.MISSING_FILE
                StudyDocRenderErrorReason.IO_ERROR -> StudyDocDiagnosticKind.MISSING_FILE
                StudyDocRenderErrorReason.ZERO_PAGES -> StudyDocDiagnosticKind.ZERO_PAGES
                StudyDocRenderErrorReason.UNSUPPORTED -> StudyDocDiagnosticKind.UNSUPPORTED_FORMAT
                StudyDocRenderErrorReason.RENDERER_CRASH -> StudyDocDiagnosticKind.RENDERER_CRASH
            }
            return StudyDocRenderDiagnostic(
                kind = kind,
                message = sanitizeNoSecrets(throwable.message).ifBlank { kind.defaultTitle },
                pageNumber = pageNumber
            )
        }

        val lower = "${throwable::class.java.simpleName} ${throwable.message.orEmpty()}".lowercase()
        val kind = when {
            throwable is FileNotFoundException ||
                lower.contains("enoent") ||
                lower.contains("missing") ||
                lower.contains("not found") -> StudyDocDiagnosticKind.MISSING_FILE
            lower.contains("unsupported encryption") ||
                lower.contains("cipher") ||
                lower.contains("security handler") -> StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION
            throwable is SecurityException || lower.contains("password") ->
                if (passwordSupplied && apiLevel < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION
                } else if (passwordSupplied) {
                    StudyDocDiagnosticKind.BAD_PASSWORD
                } else {
                    StudyDocDiagnosticKind.PASSWORD_REQUIRED
                }
            lower.contains("zero") && lower.contains("page") -> StudyDocDiagnosticKind.ZERO_PAGES
            lower.contains("unsupported") || lower.contains("mime") -> StudyDocDiagnosticKind.UNSUPPORTED_FORMAT
            throwable is IOException ||
                lower.contains("corrupt") ||
                lower.contains("malformed") ||
                lower.contains("cannot create document") ||
                lower.contains("not in pdf format") ||
                lower.contains("invalid") -> StudyDocDiagnosticKind.MALFORMED_PDF
            else -> StudyDocDiagnosticKind.RENDERER_CRASH
        }
        val safeMsg = sanitizeNoSecrets(throwable.message).ifBlank {
            when (kind) {
                StudyDocDiagnosticKind.PASSWORD_REQUIRED -> "This PDF requires a password to view $pageLabel."
                StudyDocDiagnosticKind.BAD_PASSWORD -> "Incorrect PDF password for $pageLabel."
                StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION -> "Encrypted PDF algorithm or Android API $apiLevel is unsupported for native decryption."
                StudyDocDiagnosticKind.MALFORMED_PDF -> "PDF stream for $pageLabel appears damaged or malformed."
                StudyDocDiagnosticKind.MISSING_FILE -> "Document binary could not be found in private storage."
                StudyDocDiagnosticKind.ZERO_PAGES -> "This PDF reports zero readable pages."
                StudyDocDiagnosticKind.UNSUPPORTED_FORMAT -> "Unsupported file format."
                StudyDocDiagnosticKind.RENDERER_CRASH -> "Renderer failed unexpectedly on $pageLabel."
            }
        }
        return StudyDocRenderDiagnostic(
            kind = kind,
            message = safeMsg,
            pageNumber = pageNumber
        )
    }
}
