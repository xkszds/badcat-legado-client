package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderTextSelectMenuConfigTest {

    @Test
    fun defaultAndLegacyExpandedModeMatchPinnedLegadoDefaults() {
        val config = ReaderTextSelectMenuConfig.default()
        assertEquals(listOf("replace", "copy", "bookmark", "highlight", "aloud", "aloudFromHere"), config.bar)
        assertEquals(listOf("dict", "search", "browser", "share", "processText"), config.more)
        assertEquals(ReaderTextSelectMenuConfig.ALL_KEYS, ReaderTextSelectMenuConfig.migrateFrom(true).bar)
        assertTrue(ReaderTextSelectMenuConfig.migrateFrom(true).more.isEmpty())
    }

    @Test
    fun normalizedRemovesUnknownAndDuplicateKeysAndKeepsEveryKnownAction() {
        val normalized = ReaderTextSelectMenuConfig(
            bar = listOf("copy", "copy", "unknown"),
            more = listOf("share", "copy"),
        ).normalized()
        assertEquals(listOf("copy"), normalized.bar)
        assertEquals(
            listOf("share") + ReaderTextSelectMenuConfig.ALL_KEYS.filter { it != "copy" && it != "share" },
            normalized.more,
        )
    }

    @Test
    fun partitionHonorsBarAndMoreOrderAndKeepsProcessTextItemsTogether() {
        val config = ReaderTextSelectMenuConfig(bar = listOf("copy", "processText"), more = listOf("share", "bookmark"))
        val partition = config.partitionItems(
            builtInItems = mapOf("copy" to "copy", "share" to "share", "bookmark" to "bookmark"),
            processTextItems = listOf("external"),
            allItems = emptyList(),
        )
        assertEquals(listOf("copy", "external"), partition.bar)
        assertEquals(listOf("share", "bookmark"), partition.more)
    }

    @Test
    fun malformedJsonFallsBackToDefaultAndValidJsonRoundTrips() {
        assertEquals(ReaderTextSelectMenuConfig.default(), ReaderTextSelectMenuConfig.fromJson("{"))
        val config = ReaderTextSelectMenuConfig(bar = listOf("bookmark", "copy"), more = listOf("share"))
        assertEquals(config, ReaderTextSelectMenuConfig.fromJson(config.toJson()))
    }
}
