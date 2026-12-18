package com.example.util

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Chunk 4B-3: Library `Quick Note` / `New Note`.
 *
 * A note is written as a Markdown draft file and then handed to the existing import pipeline
 * (the same path used for picked `.md` files), so it gets the normal PDF conversion, reflow
 * source, duplicate check and Library entry without any new storage code.
 */
object NoteDraftFiles {
    const val MAX_TITLE_CHARS = 80
    const val MAX_BODY_CHARS = 200_000
    private const val DRAFT_DIR = "note_drafts"
    private const val STALE_AFTER_MS = 24L * 60L * 60L * 1000L

    private val illegalFileChars = Regex("""[\\/:*?"<>|\u0000-\u001F\u007F]""")

    /** `Quick Note 2026.12.17 14.05` — no characters that are unsafe in file names. */
    fun quickNoteTitle(nowMs: Long = System.currentTimeMillis()): String =
        "Quick Note " + SimpleDateFormat("yyyy.MM.dd HH.mm", Locale.US).format(Date(nowMs))

    /** Safe display/file title, or `""` when nothing usable is left. */
    fun sanitizeTitle(raw: String): String =
        raw.replace(illegalFileChars, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trimStart('.')
            .take(MAX_TITLE_CHARS)
            .trim()
            .trimEnd('.')

    /** Save rule: a body is required for Quick Note; New Note needs a usable title or a body. */
    fun canSave(requireBody: Boolean, title: String, body: String): Boolean {
        if (body.length > MAX_BODY_CHARS) return false
        return if (requireBody) body.isNotBlank() else sanitizeTitle(title).isNotEmpty() || body.isNotBlank()
    }

    /** Markdown body with a leading `# Title` heading unless the text already starts with one. */
    fun compose(title: String, body: String): String {
        val text = body.replace("\r\n", "\n").trim('\n')
        if (text.trimStart().startsWith("# ")) return text + "\n"
        return if (text.isBlank()) "# $title\n" else "# $title\n\n$text\n"
    }

    /**
     * Writes `<cache>/note_drafts/<uuid>/<title>.md` and returns it. The per-draft folder keeps the
     * readable title as the file name (the importer derives the Library title from it).
     * Drafts older than 24 h are removed on each call.
     */
    fun writeDraft(cacheDir: File, title: String, body: String, nowMs: Long = System.currentTimeMillis()): File {
        require(body.length <= MAX_BODY_CHARS) { "Notes are limited to $MAX_BODY_CHARS characters." }
        val safeTitle = sanitizeTitle(title).ifBlank { quickNoteTitle(nowMs) }
        val root = File(cacheDir, DRAFT_DIR).apply { mkdirs() }
        purgeStale(root, nowMs)
        val folder = File(root, UUID.randomUUID().toString()).apply { mkdirs() }
        return File(folder, "$safeTitle.md").also {
            it.writeText(compose(safeTitle, body), Charsets.UTF_8)
        }
    }

    internal fun purgeStale(root: File, nowMs: Long) {
        root.listFiles()?.forEach { child ->
            if (nowMs - child.lastModified() > STALE_AFTER_MS) child.deleteRecursively()
        }
    }
}
