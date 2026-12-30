package io.legado.app.data.entities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookSourcePartContractTest {
    @Test
    fun identityAndDisplayNameMatchPinnedSourcePart() {
        val first = BookSourcePart(bookSourceUrl = "https://source.example/a", bookSourceName = "Source", bookSourceGroup = "A")
        val sameIdentity = BookSourcePart(bookSourceUrl = "https://source.example/a", bookSourceName = "Renamed")
        val other = BookSourcePart(bookSourceUrl = "https://source.example/b", bookSourceName = "Source")
        assertEquals(first, sameIdentity)
        assertEquals(first.hashCode(), sameIdentity.hashCode())
        assertNotEquals(first, other)
        assertEquals("Source (A)", first.getDisPlayNameGroup())
    }

    @Test
    fun groupMutationPreservesDistinctOrderAndRemovesRequestedGroups() {
        val part = BookSourcePart(bookSourceUrl = "source", bookSourceGroup = "A, B")
        part.addGroup("B,C")
        assertEquals("A,B,C", part.bookSourceGroup)
        part.removeGroup("A,C")
        assertEquals("B", part.bookSourceGroup)
        part.removeGroup("B")
        assertEquals("", part.bookSourceGroup)
    }

    @Test
    fun sourceKeyChunksDeduplicateWithoutReordering() {
        val parts = listOf("a", "b", "a", "c").map { BookSourcePart(bookSourceUrl = it) }
        assertEquals(listOf(listOf("a", "b", "c")), parts.bookSourceKeyChunks())
        val large = (0 until 901).map { BookSourcePart(bookSourceUrl = "source-$it") }
        val chunks = large.bookSourceKeyChunks()
        assertEquals(listOf(900, 1), chunks.map { it.size })
        assertTrue(chunks.flatten().first() == "source-0")
    }
}
