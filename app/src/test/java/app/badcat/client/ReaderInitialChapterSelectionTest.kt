package app.badcat.client

import app.badcat.engine.BookChapter
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderInitialChapterSelectionTest {
    @Test
    fun resolvesRequestedChapterAndItsRealCatalogIndex() {
        val chapters = listOf(
            BookChapter(index = 0, title = "第一章", url = "https://book.test/1"),
            BookChapter(index = 1, title = "第二章", url = "https://book.test/2"),
            BookChapter(index = 2, title = "第三章", url = "https://book.test/3"),
        )

        val selected = resolveReaderInitialChapterSelection(
            chapters = chapters,
            chapterUrl = "https://book.test/3",
            fallbackTitle = "启动时标题",
            bookName = "测试书",
        )

        assertEquals(2, selected.index)
        assertEquals(chapters[2], selected.chapter)
    }

    @Test
    fun missingCatalogEntryKeepsRequestedUrlAsRetryFallback() {
        val selected = resolveReaderInitialChapterSelection(
            chapters = emptyList(),
            chapterUrl = "https://book.test/current",
            fallbackTitle = "当前章节",
            bookName = "测试书",
        )

        assertEquals(-1, selected.index)
        assertEquals("https://book.test/current", selected.chapter.url)
        assertEquals("当前章节", selected.chapter.title)
    }

    @Test
    fun blankFallbackTitleUsesBookName() {
        val selected = resolveReaderInitialChapterSelection(
            chapters = emptyList(),
            chapterUrl = "https://book.test/current",
            fallbackTitle = "",
            bookName = "测试书",
        )

        assertEquals("测试书", selected.chapter.title)
    }
}
