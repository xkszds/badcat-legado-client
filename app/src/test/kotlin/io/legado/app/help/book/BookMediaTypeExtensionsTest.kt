package io.legado.app.help.book

import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookMediaTypeExtensionsTest {
    @Test
    fun mediaPredicatesUseIndependentPinnedTypeBits() {
        assertTrue(Book(type = BookType.audio).isAudio)
        assertTrue(Book(type = BookType.video).isVideo)
        assertTrue(Book(type = BookType.text).isOnLineTxt)
        assertTrue(Book(type = BookType.text or BookType.audio).isOnLineTxt)
        assertFalse(Book(type = BookType.local or BookType.text).isOnLineTxt)
        assertFalse(Book(type = BookType.text).isAudio)
        assertFalse(Book(type = BookType.text).isVideo)
    }
}
