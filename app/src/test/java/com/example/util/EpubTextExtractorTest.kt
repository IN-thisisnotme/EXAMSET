package com.example.util

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Test

class EpubTextExtractorTest {
    private fun epub(vararg extra: Pair<String, String>): ByteArray {
        val files = listOf(
            "META-INF/container.xml" to """<rootfile full-path="OPS/book.opf"/>""",
            "OPS/book.opf" to """<item id="b" href="b.xhtml"/><item id="a" href="a.xhtml"/>
                <itemref idref="a"/><itemref idref="b"/>""",
            "OPS/a.xhtml" to "<h1>One</h1><script>bad()</script>",
            "OPS/b.xhtml" to "<p>Two &amp; three</p>"
        ) + extra
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            files.forEach { (name, body) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(body.toByteArray())
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun chapters(bytes: ByteArray) =
        EpubTextExtractor.Book(bytes.inputStream(), null).use { it.chapters }

    @Test
    fun readsChaptersInSpineOrderWithoutScripts() {
        assertEquals(listOf("# One", "Two & three"), chapters(epub()).map { it.markdown })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDrm() {
        chapters(epub("META-INF/rights.xml" to "<rights/>"))
    }
}
