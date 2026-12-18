package com.example.util

import android.content.Context
import java.io.File
import java.io.InputStream

/** Chunk 4D-2: keeps the original Markdown / text / EPUB file so it can be read reflowed. */
object ReflowSources {
    private fun dir(context: Context) = File(context.filesDir, "reflow_sources").apply { mkdirs() }

    fun stage(context: Context, input: InputStream): File =
        File.createTempFile("reflow_", ".tmp", context.cacheDir).also { file ->
            file.outputStream().use { input.copyTo(it) }
        }

    fun commit(context: Context, staged: File, documentId: String, isEpub: Boolean) {
        val target = File(dir(context), documentId + if (isEpub) ".epub" else ".md")
        staged.copyTo(target, overwrite = true)
        staged.delete()
    }

    fun find(context: Context, documentId: String): File? =
        listOf(".epub", ".md").map { File(dir(context), documentId + it) }.firstOrNull { it.isFile }

    fun delete(context: Context, documentId: String) {
        find(context, documentId)?.delete()
        context.getSharedPreferences("pdf_reflow_marks", Context.MODE_PRIVATE)
            .edit().remove("marks_$documentId").apply()
    }

    /** Largest editable text, same ceiling as the Markdown converter. */
    const val MAX_EDIT_CHARS = 20 * 1024 * 1024

    /** Replaces the Markdown/text source atomically. EPUB sources are read-only. */
    fun writeText(context: Context, documentId: String, text: String): Boolean {
        val current = find(context, documentId) ?: return false
        if (current.extension == "epub" || text.length > MAX_EDIT_CHARS) return false
        val tmp = File(current.parentFile, current.name + ".tmp")
        return runCatching {
            tmp.writeText(text, Charsets.UTF_8)
            if (!tmp.renameTo(current)) {
                tmp.copyTo(current, overwrite = true)
                tmp.delete()
            }
            true
        }.getOrElse {
            runCatching { tmp.delete() }
            false
        }
    }
}
