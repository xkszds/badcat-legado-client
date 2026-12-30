package io.legado.app.model.webBook

import io.legado.app.data.entities.SearchBook
import org.junit.Assert.assertEquals
import org.junit.Test

class BookListOrderingTest {
    @Test
    fun resultOrderDeduplicatesByBookUrlAndAppliesReverseAfterDeduplication() {
        val books = listOf(
            SearchBook(bookUrl = "a", name = "first A"),
            SearchBook(bookUrl = "b", name = "B"),
            SearchBook(bookUrl = "a", name = "duplicate A"),
            SearchBook(bookUrl = "c", name = "C"),
        )

        assertEquals(
            listOf("a", "b", "c"),
            normalizeSearchBookOrder(books, reverse = false).map { it.bookUrl },
        )
        assertEquals(
            listOf("c", "b", "a"),
            normalizeSearchBookOrder(books, reverse = true).map { it.bookUrl },
        )
    }
}
