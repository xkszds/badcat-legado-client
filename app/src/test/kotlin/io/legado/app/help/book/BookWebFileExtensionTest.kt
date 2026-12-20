package io.legado.app.help.book

import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookWebFileExtensionTest {
    @Test
    fun webFilePredicateUsesPinnedBitFlagWithoutTreatingOtherTypesAsWebFiles() {
        assertTrue(Book(type = BookType.webFile).isWebFile)
        assertTrue(Book(type = BookType.webFile or BookType.local).isWebFile)
        assertFalse(Book(type = BookType.text).isWebFile)
        assertFalse(Book(type = 0).isWebFile)
    }
}
