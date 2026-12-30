package app.badcat.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChapterIdentityResolutionTest {
    private val first = BookChapter(index = 4, title = "first", url = "https://book.test/shared", bookUrl = "book")
    private val second = BookChapter(index = 9, title = "second", url = "https://book.test/shared", bookUrl = "book")
    private val unique = BookChapter(index = 12, title = "unique", url = "https://book.test/unique", bookUrl = "book")

    @Test
    fun exactIndexAndUrlSelectTheRequestedDuplicateChapter() {
        assertEquals(second, resolveChapterIdentity(listOf(first, second), second.url, second.index))
    }

    @Test
    fun urlOnlyLegacyLookupRequiresExactlyOneMatchingChapter() {
        assertNull(resolveChapterIdentity(listOf(first, second), first.url))
        assertEquals(unique, resolveChapterIdentity(listOf(first, unique), unique.url))
    }

    @Test
    fun staleIndexDoesNotFallBackToAnotherChapterWithTheSameUrl() {
        assertNull(resolveChapterIdentity(listOf(first, second), first.url, 77))
    }

    @Test
    fun volumeRowsNeverResolveAsReadableChapters() {
        val volume = BookChapter(index = 1, title = "volume", url = "https://book.test/shared", bookUrl = "book", isVolume = true)
        assertEquals(first, resolveChapterIdentity(listOf(volume, first), first.url, first.index))
    }
}
