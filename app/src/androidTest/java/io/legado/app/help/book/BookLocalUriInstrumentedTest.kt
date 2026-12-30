package io.legado.app.help.book

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.config.AppConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BookLocalUriInstrumentedTest {

    @Test
    fun directLocalFileUriAndRuntimeCacheKeepPersistentBookIdentity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "direct-local-" + System.nanoTime() + ".txt")
            .apply { writeText("direct") }
        val book = localBook(file.absolutePath, file.name)
        try {
            val expected = Uri.fromFile(file)
            assertEquals(expected, book.getLocalUri())
            val alternate = Uri.fromFile(File(context.cacheDir, "cached-uri.txt"))
            book.cacheLocalUri(alternate)
            assertEquals(alternate, book.getLocalUri())
            book.removeLocalUriCache()
            assertEquals(expected, book.getLocalUri())
        } finally {
            book.removeLocalUriCache()
            file.delete()
        }
    }

    @Test
    fun staleBookUrlResolvesFromConfiguredDefaultAndImportDirectories() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = AppConfig.defaultBookTreeUri
        val oldImport = AppConfig.importBookPath
        val root = File(context.cacheDir, "local-book-roots-" + System.nanoTime())
        val nested = File(root, "nested").apply { mkdirs() }
        val actual = File(nested, "moved-book.txt").apply { writeText("header\n正文内容") }
        val stale = File(root, "old-location.txt")
        val book = localBook(Uri.fromFile(stale).toString(), actual.name)
        val chapter = BookChapter(
            url = "local-chapter",
            title = "第一章",
            bookUrl = book.bookUrl,
            index = 0,
            start = "header\n".toByteArray(Charsets.UTF_8).size.toLong(),
            end = actual.length(),
        )
        try {
            AppConfig.defaultBookTreeUri = Uri.fromFile(root).toString()
            AppConfig.importBookPath = null
            assertEquals(Uri.fromFile(actual), book.getLocalUri())
            book.removeLocalUriCache()

            AppConfig.defaultBookTreeUri = null
            AppConfig.importBookPath = root.absolutePath
            assertEquals(Uri.fromFile(actual), book.getLocalUri())
            book.removeLocalUriCache()

            assertEquals("正文内容", LocalTextBookReader.getContent(book, chapter)?.trim())
            BookHelp.clearCache(book)
            assertEquals("正文内容", BookHelp.getContent(book, chapter)?.trim())
            assertTrue(BookHelp.hasContent(book, chapter))
            assertTrue(BookHelp.getChapterFiles(book).isEmpty())
        } finally {
            book.removeLocalUriCache()
            AppConfig.defaultBookTreeUri = oldDefault
            AppConfig.importBookPath = oldImport
            root.deleteRecursively()
        }
    }

    @Test
    fun localFileTypePredicatesAndNonLocalGuardMatchPinnedIdentity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val txt = File(context.cacheDir, "type-" + System.nanoTime() + ".txt")
        val book = localBook(txt.absolutePath, txt.name)
        assertTrue(book.isLocalTxt)
        assertFalse(book.copy(originName = "book.epub").isLocalTxt)
        assertTrue(book.copy(originName = "book.umd").isUmd)
        assertTrue(book.copy(originName = "book.pdf").isPdf)
        assertTrue(book.copy(originName = "book.azw3").isMobi)

        val remote = Book(
            bookUrl = "https://example.invalid/book",
            name = "Remote",
            author = "Author",
            origin = "https://example.invalid/source",
            type = BookType.text,
        )
        var rejected = false
        try {
            remote.getLocalUri()
        } catch (_: NoStackTraceException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    private fun localBook(bookUrl: String, originName: String) = Book(
        bookUrl = bookUrl,
        name = "Local " + System.nanoTime(),
        author = "Author",
        origin = BookType.localTag,
        originName = originName,
        type = BookType.local or BookType.text,
        charset = "UTF-8",
    )
}
