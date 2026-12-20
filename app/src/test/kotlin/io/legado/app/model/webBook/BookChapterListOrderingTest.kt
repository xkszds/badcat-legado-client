package io.legado.app.model.webBook

import io.legado.app.data.entities.BookChapter
import org.junit.Assert.assertEquals
import org.junit.Test

class BookChapterListOrderingTest {
    @Test
    fun sourceReverseAndBookReverseFlagsMatchPinnedOrderAndDeduplicateByUrl() {
        val chapters = listOf(
            BookChapter(url = "a", title = "A"),
            BookChapter(url = "b", title = "B"),
            BookChapter(url = "a", title = "A duplicate"),
            BookChapter(url = "c", title = "C"),
        )

        val sourceReversed = normalizeChapterOrder(
            chapters = chapters,
            reverseSourceOrder = false,
            reverseBookToc = true,
        )
        assertEquals(listOf("c", "a", "b"), sourceReversed.map { it.url })
        assertEquals(listOf(0, 1, 2), sourceReversed.map { it.index })

        val bookReversed = normalizeChapterOrder(
            chapters = chapters,
            reverseSourceOrder = true,
            reverseBookToc = false,
        )
        assertEquals(listOf("c", "b", "a"), bookReversed.map { it.url })
        assertEquals(listOf(0, 1, 2), bookReversed.map { it.index })
    }
}
