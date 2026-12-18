package com.example.util

import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.net.URLDecoder
import java.util.Locale
import java.util.zip.ZipFile

/**
 * Chunk 4D-2: pulls readable text out of a DRM-free EPUB as lightweight Markdown.
 * Entries are only held in memory (never written to disk) and no markup or script is run.
 */
object EpubTextExtractor {
    // Safety ceilings only (memory / zip-bomb protection), set far above normal books.
    private const val MAX_FILE = 500L * 1024 * 1024
    private const val MAX_ENTRY = 40 * 1024 * 1024
    private const val MAX_TEXT_CHARS = 20 * 1024 * 1024

    /** Starts a line that the PDF renderer replaces with the image at the path that follows. */
    const val IMAGE_MARK = '\u0001'

    data class Chapter(val title: String?, val markdown: String)

    fun isEpub(name: String, mimeType: String?): Boolean =
        name.lowercase(Locale.ROOT).endsWith(".epub") || mimeType == "application/epub+zip"

    /** Holds the book in a temp file so large image-heavy books are read one entry at a time. */
    class Book(input: InputStream, tempDir: File?) : Closeable {
        private val file = File.createTempFile("epub_", ".tmp", tempDir)
        private val zip: ZipFile
        val chapters: List<Chapter>

        init {
            var opened: ZipFile? = null
            try {
                var total = 0L
                file.outputStream().use { out ->
                    val chunk = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(chunk)
                        if (read < 0) break
                        total += read
                        require(total <= MAX_FILE) { "EPUB files over 500 MB are not supported." }
                        out.write(chunk, 0, read)
                    }
                }
                opened = ZipFile(file)
                zip = opened
                chapters = readChapters()
            } catch (e: Throwable) {
                opened?.close()
                file.delete()
                throw e
            }
        }

        fun bytes(path: String): ByteArray? {
            val entry = zip.getEntry(path) ?: return null
            val out = ByteArrayOutputStream()
            zip.getInputStream(entry).use { stream ->
                val chunk = ByteArray(16 * 1024)
                while (true) {
                    val read = stream.read(chunk)
                    if (read < 0) break
                    require(out.size() + read <= MAX_ENTRY) { "An item inside this EPUB is too large." }
                    out.write(chunk, 0, read)
                }
            }
            return out.toByteArray()
        }

        private fun text(path: String): String? = bytes(path)?.toString(Charsets.UTF_8)

        private fun readChapters(): List<Chapter> {
            requireNoDrm(zip.getEntry("META-INF/rights.xml") != null, text("META-INF/encryption.xml"))
            val opfPath = text("META-INF/container.xml")?.let {
                Regex("""full-path\s*=\s*["']([^"']+)""").find(it)?.groupValues?.get(1)
            }
            val opf = requireNotNull(opfPath?.let { text(it) }) { "This is not a valid EPUB file." }
            val baseDir = opfPath.orEmpty().substringBeforeLast('/', "")
            val items = Regex("""<(?:\w+:)?item\b[^>]*>""").findAll(opf).map { it.value }.toList()
            val manifest = items.mapNotNull { tag ->
                val id = attribute(tag, "id") ?: return@mapNotNull null
                val href = attribute(tag, "href") ?: return@mapNotNull null
                id to resolve(baseDir, href)
            }.toMap()

            // Chapter titles from the EPUB 3 nav document or the EPUB 2 NCX.
            val titles = HashMap<String, String>()
            items.forEach { tag ->
                val path = manifest[attribute(tag, "id")] ?: return@forEach
                val isNav = attribute(tag, "properties")?.split(' ')?.contains("nav") == true
                val isNcx = path.endsWith(".ncx")
                if (!isNav && !isNcx) return@forEach
                val toc = text(path) ?: return@forEach
                val dir = path.substringBeforeLast('/', "")
                val pattern = if (isNcx) {
                    Regex("""(?s)<text>(.*?)</text>.*?<content\b[^>]*?src\s*=\s*["']([^"']+)""")
                } else {
                    Regex("""(?s)<a\b[^>]*?href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""")
                }
                pattern.findAll(toc).forEach { match ->
                    val (first, second) = match.destructured
                    val label = htmlToMarkdown(if (isNcx) first else second, dir).replace('\n', ' ')
                    val target = resolve(dir, if (isNcx) second else first)
                    if (label.isNotBlank()) titles.getOrPut(target) { label }
                }
            }

            val coverId = Regex("""<meta\b[^>]*>""").findAll(opf)
                .firstOrNull { attribute(it.value, "name") == "cover" }
                ?.let { attribute(it.value, "content") }
            val cover = items.firstOrNull { attribute(it, "properties")?.contains("cover-image") == true }
                ?.let { manifest[attribute(it, "id")] }
                ?: manifest[coverId]

            val result = mutableListOf<Chapter>()
            // The cover becomes page 1, which is also what the Library thumbnail shows.
            if (cover != null) result += Chapter("Cover", "$IMAGE_MARK$cover")
            var size = 0
            Regex("""<(?:\w+:)?itemref\b[^>]*>""").findAll(opf).forEach { tag ->
                val path = manifest[attribute(tag.value, "idref")] ?: return@forEach
                val html = text(path) ?: return@forEach
                var markdown = htmlToMarkdown(html, path.substringBeforeLast('/', ""))
                if (result.size == 1 && cover != null) {
                    markdown = markdown.replace("$IMAGE_MARK$cover", "").trim()
                }
                if (markdown.isBlank()) return@forEach
                size += markdown.length
                require(size <= MAX_TEXT_CHARS) { "This book has too much text to import." }
                val heading = markdown.lineSequence().firstOrNull { it.startsWith("#") }
                    ?.trimStart('#', ' ')
                result += Chapter(titles[path] ?: heading, markdown)
            }
            require(result.isNotEmpty()) { "No readable content was found in this EPUB." }
            return result
        }

        override fun close() {
            zip.close()
            file.delete()
        }
    }

    private fun requireNoDrm(hasRights: Boolean, encryption: String?) {
        // encryption.xml alone can just mean obfuscated fonts; encrypted chapters mean DRM.
        val encryptedText = encryption
            ?.contains(Regex("""URI\s*=\s*["'][^"']+\.x?html?["']""", RegexOption.IGNORE_CASE)) == true
        require(!hasRights && !encryptedText) { "DRM-protected format not supported" }
    }

    private fun attribute(tag: String, name: String): String? =
        Regex("""(?<![\w-])$name\s*=\s*["']([^"']*)["']""").find(tag)?.groupValues?.get(1)

    private fun resolve(baseDir: String, href: String): String {
        val decoded = URLDecoder.decode(href.substringBefore('#').replace("+", "%2B"), "UTF-8")
        val parts = ArrayList<String>()
        "$baseDir/$decoded".split('/').forEach {
            when (it) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(it)
            }
        }
        return parts.joinToString("/")
    }

    private fun htmlToMarkdown(html: String, dir: String): String {
        val body = html
            .replace(Regex("""(?is)<(head|script|style)\b[^>]*>.*?</\1>"""), "")
            .replace(Regex("""\s+"""), " ")
            // <img src> and SVG <image href> become marker lines.
            .replace(Regex("""(?i)<(?:img|image)\b[^>]*?(?:src|href)\s*=\s*["']([^"']+)["'][^>]*>""")) {
                "\n$IMAGE_MARK${resolve(dir, it.groupValues[1])}\n"
            }
            .replace(Regex("""(?i)<h1\b[^>]*>"""), "\n\n# ")
            .replace(Regex("""(?i)<h2\b[^>]*>"""), "\n\n## ")
            .replace(Regex("""(?i)<h[3-6]\b[^>]*>"""), "\n\n### ")
            .replace(Regex("""(?i)<li\b[^>]*>"""), "\n- ")
            .replace(Regex("""(?i)</(p|div|h[1-6]|ul|ol|tr|blockquote)>|<br\b[^>]*>"""), "\n")
            .replace(Regex("""<[^>]+>"""), "")
        val named = mapOf(
            "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ",
            "mdash" to "—", "ndash" to "–", "hellip" to "…",
            "lsquo" to "‘", "rsquo" to "’", "ldquo" to "“", "rdquo" to "”"
        )
        val decoded = Regex("""&(#x[0-9a-fA-F]+|#\d+|\w+);""").replace(body) { match ->
            val key = match.groupValues[1]
            val code = when {
                key.startsWith("#x") -> key.drop(2).toIntOrNull(16)
                key.startsWith("#") -> key.drop(1).toIntOrNull()
                else -> null
            }
            if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code))
            else named[key] ?: match.value
        }
        return decoded.lines().joinToString("\n") { it.trim() }
            .replace(Regex("""\n{3,}"""), "\n\n").trim()
    }
}
