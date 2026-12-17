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
            originName = file.name,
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
            val token = BookHelp.contentSaveToken(book, chapter)
            assertEquals("正文内容\n下一行", BookHelp.getContent(book, chapter)?.trim())
            assertEquals("正文内容\n下一行", BookHelp.getContent(book, chapter, token)?.trim())
            assertTrue(BookHelp.isContentSaveCurrent(token))
            assertTrue(BookHelp.hasContent(book, chapter))
            assertTrue(BookHelp.getChapterFiles(book).isEmpty())
        } finally {
            BookHelp.clearCache(book)
            file.delete()
        }
    }
}
