package io.legado.app.help.book

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.model.localBook.EpubFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EpubRuntimeInstrumentedTest {
    @Test
    fun localEpubOpfNcxChapterAndBookHelpCacheRoundTrip() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "epub-runtime-${System.nanoTime()}.epub")
        try {
            ZipOutputStream(file.outputStream()).use { zip ->
                fun entry(name: String, body: String) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(body.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
                entry("mimetype", "application/epub+zip")
                entry("META-INF/container.xml", """<?xml version="1.0" encoding="UTF-8"?>
                    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                      <rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles>
                    </container>""".trimIndent())
                entry("OEBPS/content.opf", """<?xml version="1.0" encoding="UTF-8"?>
                    <package xmlns="http://www.idpf.org/2007/opf" version="2.0" unique-identifier="BookId">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:identifier id="BookId">urn:badcat:epub-test</dc:identifier>
                        <dc:title>Fixture EPUB</dc:title>
                        <dc:creator>Test Author</dc:creator>
                      </metadata>
                      <manifest>
                        <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
                        <item id="chapter" href="chapter.xhtml" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine toc="ncx"><itemref idref="chapter"/></spine>
                    </package>""".trimIndent())
                entry("OEBPS/toc.ncx", """<?xml version="1.0" encoding="UTF-8"?>
                    <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
                      <head/><docTitle><text>Fixture EPUB</text></docTitle>
                      <navMap><navPoint id="nav-1" playOrder="1">
                        <navLabel><text>Chapter One</text></navLabel>
                        <content src="chapter.xhtml"/>
                      </navPoint></navMap>
                    </ncx>""".trimIndent())
                entry("OEBPS/chapter.xhtml", """<?xml version="1.0" encoding="UTF-8"?>
                    <html xmlns="http://www.w3.org/1999/xhtml"><head>
                      <title>Chapter One</title>
                      <link rel="stylesheet" href="../Styles/book.css">
                      <style>p { color: red }</style>
                    </head>
                    <body><h1>Chapter One</h1><p>Hello EPUB body.</p></body></html>""".trimIndent())
            }
            val book = Book(
                bookUrl = Uri.fromFile(file).toString(),
                origin = BookType.localTag,
                originName = file.name,
                name = "Fixture EPUB",
                author = "Test Author",
                type = BookType.text or BookType.local,
            )
            val chapters = EpubFile.getChapterList(book)
            assertEquals("Chapter One", chapters.first().title)
            val content = BookHelp.getContent(book, chapters.first()).orEmpty()
            assertTrue(content.contains("Hello EPUB body."))
            assertTrue(content.contains("""<link rel="stylesheet" href="../Styles/book.css">"""))
            assertTrue(content.contains("""<style>p { color: red }</style>"""))
            assertTrue(BookHelp.hasContent(book, chapters.first()))
            BookHelp.getEpubFile(book).use { zip ->
                assertTrue(zip.getEntry("mimetype") != null)
            }
        } finally {
            EpubFile.clear()
            file.delete()
        }
    }
}
