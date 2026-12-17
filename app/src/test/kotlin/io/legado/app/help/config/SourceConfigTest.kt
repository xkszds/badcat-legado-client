package io.legado.app.help.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceConfigTest {
    @Test
    fun cleanupRemovesOnlyKeysOwnedByRemovedSource() {
        val keys = listOf(
            "source-A",
            "source-A_book_author",
            "source-A_book_author_note",
            "source-A-longer_book_author",
            "unrelated_key",
        )
        assertEquals(
            setOf("source-A", "source-A_book_author", "source-A_book_author_note"),
            sourceConfigKeysToRemove(keys, listOf("source-A"), listOf("source-A-longer")),
        )
    }

    @Test
    fun longestKnownSourcePrefixProtectsOverlappingSourceKeys() {
        assertFalse(
            belongsToSource(
                key = "https://host/source_book_author",
                origin = "https://host/source",
                protectedOrigins = listOf("https://host/source_book"),
            ),
        )
        assertTrue(
            belongsToSource(
                key = "https://host/source_title_author",
                origin = "https://host/source",
                protectedOrigins = emptyList(),
            ),
        )
    }

    @Test
    fun emptyRemovalDoesNotSelectAnyKeys() {
        assertEquals(
            emptySet<String>(),
            sourceConfigKeysToRemove(listOf("source", "source_book_author"), emptyList(), emptyList()),
        )
    }
}
