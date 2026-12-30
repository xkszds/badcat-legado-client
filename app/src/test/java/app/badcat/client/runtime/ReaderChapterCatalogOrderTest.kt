package app.badcat.client.runtime

import app.badcat.engine.BookChapter
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderChapterCatalogOrderTest {

    @Test
    fun persistedCatalogKeepsAscendingIndexOrderWhenReverseTocIsDisabled() {
        val chapters = chaptersInStorageOrder()

        assertEquals(
            listOf(0, 1, 3),
            ReaderChapterCatalogOrder.inReadingOrder(chapters, reverseBookToc = false).map { it.index },
        )
    }

    @Test
    fun persistedCatalogReversesReadableChaptersWhenReverseTocIsEnabled() {
        val chapters = chaptersInStorageOrder()

        assertEquals(
            listOf(3, 1, 0),
            ReaderChapterCatalogOrder.inReadingOrder(chapters, reverseBookToc = true).map { it.index },
        )
    }

    private fun chaptersInStorageOrder() = listOf(
        BookChapter(index = 3, title = "第三章", url = "chapter-3"),
        BookChapter(index = 2, title = "卷二", url = "", isVolume = true),
        BookChapter(index = 0, title = "第一章", url = "chapter-1"),
        BookChapter(index = 1, title = "第二章", url = "chapter-2"),
    )
}
