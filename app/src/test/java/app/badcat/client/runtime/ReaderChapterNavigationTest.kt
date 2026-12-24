package app.badcat.client.runtime

import app.badcat.engine.BookChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReaderChapterNavigationTest {

    @Test
    fun adjacentNavigationSkipsVolumeHeadingsAndBlankChapterUrlsInBothDirections() {
        val chapters = listOf(
            chapter(0, "卷一", "", isVolume = true),
            chapter(1, "第一章", "chapter-1"),
            chapter(2, "卷二", "", isVolume = true),
            chapter(3, "第二章", "chapter-2"),
            chapter(4, "无效章节", "  "),
            chapter(5, "第三章", "chapter-3"),
        )

        assertEquals(3, ReaderChapterNavigation.adjacentReadableIndex(chapters, 1, 1))
        assertEquals(1, ReaderChapterNavigation.adjacentReadableIndex(chapters, 3, -1))
        assertEquals(5, ReaderChapterNavigation.adjacentReadableIndex(chapters, 3, 1))
    }

    @Test
    fun volumeSelectionResolvesToFirstReadableChapterAfterTheHeading() {
        val chapters = listOf(
            chapter(0, "第一章", "chapter-1"),
            chapter(1, "卷二", "", isVolume = true),
            chapter(2, "卷二说明", "", isVolume = true),
            chapter(3, "第二章", "chapter-2"),
        )

        assertEquals(3, ReaderChapterNavigation.resolveRequestedIndex(chapters, 1))
        assertEquals(3, ReaderChapterNavigation.resolveRequestedIndex(chapters, 3))
    }

    @Test
    fun navigationReturnsNoTargetAtBoundariesOrForInvalidRequests() {
        val chapters = listOf(
            chapter(0, "卷一", "", isVolume = true),
            chapter(1, "第一章", "chapter-1"),
            chapter(2, "卷二", "", isVolume = true),
        )

        assertNull(ReaderChapterNavigation.adjacentReadableIndex(chapters, 1, -1))
        assertNull(ReaderChapterNavigation.adjacentReadableIndex(chapters, 1, 1))
        assertNull(ReaderChapterNavigation.adjacentReadableIndex(chapters, 1, 0))
        assertNull(ReaderChapterNavigation.resolveRequestedIndex(chapters, -1))
        assertNull(ReaderChapterNavigation.resolveRequestedIndex(chapters, 2))
    }

    private fun chapter(
        index: Int,
        title: String,
        url: String,
        isVolume: Boolean = false,
    ) = BookChapter(index = index, title = title, url = url, isVolume = isVolume)
}
