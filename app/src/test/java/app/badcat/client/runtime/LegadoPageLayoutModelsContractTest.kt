package app.badcat.client.runtime

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.File

class LegadoPageLayoutModelsContractTest {
    @Test
    fun pageLayoutBridgeResolvesTheRealPinnedModelsAndFailsClosedOnIdentityMismatch() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageLayoutModels.kt").readText()

        assertTrue(source.contains("SourceHelp.getSource(sourceId) as? BookSource"))
        assertTrue(source.contains("appDb.bookDao.getBook(bookUrl)"))
        assertTrue(source.contains("appDb.bookChapterDao.getChapterList(bookUrl)"))
        assertTrue(source.contains("source.bookSourceUrl == sourceId"))
        assertTrue(source.contains("book.bookUrl == bookUrl && book.origin == sourceId"))
        assertTrue(source.contains("chapter.bookUrl == bookUrl && !chapter.isVolume"))
        assertTrue(source.contains("singleOrNull { it.url == chapterUrl }"))
        assertTrue(source.contains("content?.immutableCopy()"))
        assertTrue(source.contains("withContext(Dispatchers.IO)"))
        assertTrue(source.contains("catch (cancelled: CancellationException)"))
        assertTrue(source.contains("data class LegadoPageLayoutModels("))
        assertTrue(source.contains("val book: Book"))
        assertTrue(source.contains("val chapter: BookChapter"))
        assertTrue(source.contains("val source: BookSource"))
        assertTrue(source.contains("val content: ProcessedBookContent"))
        assertTrue(source.contains("val nativeContent: BookContent"))
        assertTrue(source.contains("content.toPinnedBookContentWithoutEmbeddedTitle()"))
    }


    @Test
    fun localBookGetsEphemeralDisabledLayoutSourceWithoutSourceCatalogLookup() {
        val book = io.legado.app.data.entities.Book(
            bookUrl = "content://provider/books/reader.epub",
            origin = io.legado.app.constant.BookType.localTag + "::backup.zip",
            originName = "reader.epub",
            type = io.legado.app.constant.BookType.local or io.legado.app.constant.BookType.text or
                io.legado.app.constant.BookType.archive,
        )
        var lookedUp = false
        val source = resolvePageLayoutSource(book.origin, book) {
            lookedUp = true
            null
        }
        assertEquals(book.origin, source.bookSourceUrl)
        assertEquals("本地书籍", source.bookSourceName)
        assertFalse(source.enabled)
        assertFalse(source.enabledExplore)
        assertFalse(lookedUp)
        assertTrue(isLocalPageLayoutBook(book.origin, book))
    }

    @Test
    fun localLayoutSourceRejectsMismatchedBookIdentityAndOnlineLookupRemainsStrict() {
        val localBook = io.legado.app.data.entities.Book(
            bookUrl = "content://provider/books/a.txt",
            origin = io.legado.app.constant.BookType.localTag,
            originName = "a.txt",
            type = io.legado.app.constant.BookType.local or io.legado.app.constant.BookType.text,
        )
        assertThrows(IllegalStateException::class.java) {
            resolvePageLayoutSource(
                io.legado.app.constant.BookType.localTag + "::different.zip",
                localBook,
            ) { null }
        }
        val onlineBook = io.legado.app.data.entities.Book(
            bookUrl = "https://example.invalid/book",
            origin = "source-a",
        )
        val source = io.legado.app.data.entities.BookSource(bookSourceUrl = "source-a")
        assertSame(source, resolvePageLayoutSource("source-a", onlineBook) { source })
        assertThrows(IllegalStateException::class.java) {
            resolvePageLayoutSource("source-b", onlineBook) { source }
        }
    }

    @Test
    fun localStylesheetResolutionNeverFallsThroughToNetworkResources() {
        assertEquals(
            emptyMap<String, String>(),
            LegadoPageExternalStylesheetResolver.resolveLocalInlineStylesheets(
                listOf("<p>plain local chapter</p>"),
            ),
        )
        assertNull(
            LegadoPageExternalStylesheetResolver.resolveLocalInlineStylesheets(
                listOf("<link rel='stylesheet' href='Styles/book.css'><p>text</p>"),
            ),
        )
        assertNull(
            LegadoPageExternalStylesheetResolver.resolveLocalInlineStylesheets(
                listOf("<style>@import 'theme.css'; p { color:red }</style><p>text</p>"),
            ),
        )
        assertNull(
            LegadoPageExternalStylesheetResolver.resolveLocalInlineStylesheets(
                listOf("<style>@font-face { font-family:'Reader'; src:url('font.ttf') }</style><p>text</p>"),
            ),
        )
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
