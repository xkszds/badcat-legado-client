package io.legado.app.help.book

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookHelpInstrumentedTest {
    @Test
    fun contentSaveTokenReadsCacheAndRejectsLateWriteAfterDelete() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "content-save-$suffix", name = "Saved $suffix", author = "Author")
        val chapter = BookChapter(url = "chapter-1", title = "Chapter One", bookUrl = book.bookUrl, index = 4)
        val token = BookHelp.contentSaveToken(book, chapter)
        assertTrue(BookHelp.isContentSaveCurrent(token))
        assertTrue(BookHelp.saveContent(book, chapter, "cached chapter", token))
        assertEquals("cached chapter", BookHelp.getContent(book, chapter, token))
        assertTrue(BookHelp.hasContent(book, chapter))
        BookHelp.delContent(book, chapter)
        assertFalse(BookHelp.isContentSaveCurrent(token))
        assertFalse(BookHelp.hasContent(book, chapter))
        BookHelp.clearCache(book)
    }

    @Test
    fun updateCacheFolderMovesContentAndInvalidatesOldToken() {
        val suffix = System.nanoTime()
        val oldBook = Book(bookUrl = "cache-old-$suffix", name = "Cache $suffix", author = "Author")
        val newBook = Book(bookUrl = "cache-new-$suffix", name = oldBook.name, author = oldBook.author)
        val oldChapter = BookChapter(url = "chapter-1", title = "Chapter One", bookUrl = oldBook.bookUrl)
        val token = BookHelp.contentSaveToken(oldBook, oldChapter)
        try {
            assertTrue(BookHelp.saveContent(oldBook, oldChapter, "moved content", token))
            BookHelp.updateCacheFolder(oldBook, newBook)
            val newChapter = oldChapter.copy(bookUrl = newBook.bookUrl)
            assertEquals("moved content", BookHelp.getContent(newBook, newChapter))
            assertFalse(BookHelp.isContentSaveCurrent(token))
        } finally {
            BookHelp.clearCache(oldBook)
            BookHelp.clearCache(newBook)
        }
    }


    @Test
    fun ordinaryCacheReadDoesNotRegisterAnOutstandingSaveToken() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "read-without-token-$suffix", name = "Read $suffix", author = "Author")
        val chapter = BookChapter(
            url = "chapter-1",
            title = "Chapter One",
            bookUrl = book.bookUrl,
            index = 10,
        )

        try {
            assertEquals(null, BookHelp.getContent(book, chapter))
            BookHelp.clearCache(book)
            // A read-only lookup must not leave a phantom key for invalidation.
            assertEquals(0L, BookHelp.contentSaveToken(book, chapter).version)
        } finally {
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun cacheClearRejectsBatchTokenIssuedBeforeAnyContentWrite() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "clear-before-save-$suffix", name = "Clear $suffix", author = "Author")
        val chapter = BookChapter(
            url = "chapter-1",
            title = "Chapter One",
            bookUrl = book.bookUrl,
            index = 11,
        )
        val token = BookHelp.contentSaveToken(book, chapter)

        try {
            BookHelp.clearCache(book)
            assertFalse(BookHelp.isContentSaveCurrent(token))
            assertFalse(BookHelp.saveContent(book, chapter, "stale batch content", token))
            assertFalse(BookHelp.hasContent(book, chapter))
        } finally {
            BookHelp.clearCache(book)
        }
    }


    @Test
    fun sourceAwareSavePublishesPinnedSaveContentEventOnlyAfterSuccessfulWrite() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "save-event-$suffix", name = "Event $suffix", author = "Author")
        val chapter = BookChapter(
            url = "chapter-1",
            title = "Chapter One",
            bookUrl = book.bookUrl,
            index = 12,
        )
        val source = io.legado.app.data.entities.BookSource(
            bookSourceUrl = "https://source-$suffix.example",
            bookSourceName = "Test source",
        )
        val events = mutableListOf<Any?>()
        val subscription = io.legado.app.constant.EventBus.register(
            io.legado.app.constant.EventBus.SAVE_CONTENT
        ) { event ->
            if ((event as? Pair<*, *>)?.first == book) events += event
        }
        val token = BookHelp.contentSaveToken(book, chapter)

        try {
            assertTrue(BookHelp.saveContent(source, book, chapter, "event content", token))
            assertEquals(listOf(Pair(book, chapter)), events)
            BookHelp.clearCache(book)
            assertFalse(BookHelp.saveContent(source, book, chapter, "stale event", token))
            assertEquals(1, events.size)
        } finally {
            subscription.close()
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun localTxtContentReadsPinnedByteRangeFromFileUri() {
        val suffix = System.nanoTime()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = java.io.File(context.cacheDir, "local-txt-$suffix.txt")
        val bytes = "　　第一章\n正文内容\n下一行".toByteArray(Charsets.UTF_8)
        file.writeBytes(bytes)
        val book = Book(
            type = io.legado.app.constant.BookType.text or io.legado.app.constant.BookType.local,
            bookUrl = android.net.Uri.fromFile(file).toString(),
            name = "Local $suffix",
            author = "Author",
            origin = io.legado.app.constant.BookType.localTag,
            originName = "local.txt",
            charset = "UTF-8",
        )
        val content = "正文内容\n下一行"
        val start = bytes.indexOf(content.toByteArray(Charsets.UTF_8))
        val chapter = BookChapter(
            url = "local-chapter",
            title = "第一章",
            bookUrl = book.bookUrl,
            start = start.toLong(),
            end = bytes.size.toLong(),
        )
        try {
            assertEquals("正文内容\n下一行", BookHelp.getContent(book, chapter)?.trim())
            assertTrue(BookHelp.hasContent(book, chapter))
            assertTrue(BookHelp.getChapterFiles(book).isEmpty())
        } finally {
            BookHelp.clearCache(book)
            file.delete()
        }
    }
    @Test
    fun imageCacheWritesAtomicallyAndRejectsInvalidCachedImage() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "image-cache-$suffix", name = "Image $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://example.test/chapter",
            title = "Image chapter",
            bookUrl = book.bookUrl,
            index = 9,
        )
        val imageUrl = "https://example.test/image.svg"
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" width="12" height="8"><rect width="12" height="8"/></svg>"""
            .toByteArray(Charsets.UTF_8)
        val invalid = "not-an-image".toByteArray(Charsets.UTF_8)
        val token = BookHelp.contentSaveToken(book, chapter)
        try {
            assertTrue(BookHelp.saveContent(
                book,
                chapter,
                """<img src="$imageUrl">""",
                token,
            ))
            assertTrue(BookHelp.checkImage(svg))
            val initialImageVersion = BookHelp.imageSaveVersion(book, imageUrl)
            BookHelp.writeImage(book, imageUrl, svg)
            assertEquals(initialImageVersion + 1L, BookHelp.imageSaveVersion(book, imageUrl))
            val imageFile = BookHelp.getImage(book, imageUrl)
            assertTrue(imageFile.isFile)
            assertTrue(imageFile.readBytes().contentEquals(svg))
            assertTrue(BookHelp.hasImageContent(book, chapter))

            BookHelp.writeImage(book, imageUrl, invalid)
            assertEquals(initialImageVersion + 2L, BookHelp.imageSaveVersion(book, imageUrl))
            assertFalse(BookHelp.checkImage(invalid))
            assertFalse(BookHelp.hasImageContent(book, chapter))
            assertEquals(initialImageVersion + 3L, BookHelp.imageSaveVersion(book, imageUrl))
            assertFalse(imageFile.exists())
        } finally {
            BookHelp.clearCache(book)
        }
    }

}
