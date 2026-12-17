package io.legado.app.help.book

import io.legado.app.data.entities.BookChapter
import org.junit.Assert.assertEquals
import org.junit.Test

class BookChapterMigrationTest {
    @Test
    fun keepsPinnedEarlyChapterAndEmptyTocBehavior() {
        val toc = listOf(BookChapter(title = "Chapter 1"), BookChapter(title = "Chapter 2"))
        assertEquals(0, BookChapterMigration.getDurChapter(0, "Chapter 2", toc))
        assertEquals(17, BookChapterMigration.getDurChapter(17, "Chapter 17", emptyList()))
    }

    @Test
    fun matchesNormalizedChapterTitleBeforeFallingBackToIndex() {
        val toc = listOf(
            BookChapter(title = "序章"),
            BookChapter(title = "第一章 开始"),
            BookChapter(title = "第七章　夜色"),
            BookChapter(title = "第八章 清晨"),
            BookChapter(title = "终章"),
        )
        assertEquals(2, BookChapterMigration.getDurChapter(7, "第七章 夜色", toc, oldChapterListSize = 20))
    }

    @Test
    fun matchesChapterNumberInsidePinnedSearchWindow() {
        val toc = (1..30).map { BookChapter(title = "第" + it + "章") }
        assertEquals(12, BookChapterMigration.getDurChapter(12, "第13章 不同标题", toc, oldChapterListSize = 30))
    }
}
