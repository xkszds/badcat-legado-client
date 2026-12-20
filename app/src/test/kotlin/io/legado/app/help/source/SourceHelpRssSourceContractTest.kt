package io.legado.app.help.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceHelpRssSourceContractTest {

    @Test
    fun rssSourceLookupsAndMutationsUseTheExistingRoomOwners() {
        val source = File("src/main/java/io/legado/app/help/source/SourceHelp.kt").readText()
        val sourceDao = File("src/main/java/io/legado/app/data/dao/RssSourceDao.kt").readText()
        val articleDao = File("src/main/java/io/legado/app/data/dao/RssArticleDao.kt").readText()
        val database = File("src/main/java/io/legado/app/data/appDb.kt").readText()

        listOf(
            "appDb.rssSourceDao.getByKey(key)",
            "appDb.rssSourceDao.insert(*accepted.toTypedArray())",
            "appDb.rssSourceDao.enable(key, enable)",
            "appDb.rssSourceDao.delete(key)",
            "appDb.rssArticleDao.delete(key)",
            "appDb.runInTransaction(block)",
            "clearSharedGlobalStateBySourceKey(RssSource::class.java, key)",
            "clearSourceVariables = { AppCacheManager.clearSourceVariables() }",
        ).forEach { assertTrue("SourceHelp RSS path is missing: $it", source.contains(it)) }

        assertTrue(sourceDao.contains("fun getByKey(key: String): RssSource?"))
        assertTrue(sourceDao.contains("fun insert(vararg rssSource: RssSource)"))
        assertTrue(sourceDao.contains("fun delete(sourceUrl: String)"))
        assertTrue(sourceDao.contains("fun enable(sourceUrl: String, enable: Boolean)"))
        assertTrue(articleDao.contains("fun delete(origin: String)"))
        assertTrue(database.contains("val rssSourceDao: RssSourceDao"))
        assertTrue(database.contains("val rssArticleDao: RssArticleDao"))
        assertFalse(source.contains("RSS source catalog is not installed"))
        assertFalse(source.contains("RSS source catalog writer is not installed"))
    }

    @Test
    fun rssDeletionIsAtomicDeduplicatedAndInvalidatesStateEvenOnFailure() {
        val events = mutableListOf<String>()
        SourceHelp.deleteRssSourceRecords(
            sourceKeys = listOf("rss-a", "", "rss-a", "rss-b"),
            transaction = { block ->
                events += "transaction.begin"
                try {
                    block()
                } finally {
                    events += "transaction.end"
                }
            },
            deleteSource = { events += "source:$it" },
            deleteArticles = { events += "articles:$it" },
            clearSharedGlobalState = { events += "shared:$it" },
            clearSourceVariables = { events += "variables" },
        )

        assertEquals(
            listOf(
                "transaction.begin",
                "source:rss-a", "articles:rss-a",
                "source:rss-b", "articles:rss-b",
                "transaction.end",
                "shared:rss-a", "shared:rss-b",
                "variables",
            ),
            events,
        )

        events.clear()
        runCatching {
            SourceHelp.deleteRssSourceRecords(
                sourceKeys = listOf("rss-failure"),
                transaction = { block -> block() },
                deleteSource = { throw IllegalStateException("database failure") },
                deleteArticles = {},
                clearSharedGlobalState = { events += "shared:$it" },
                clearSourceVariables = { events += "variables" },
            )
        }
        assertEquals(listOf("shared:rss-failure", "variables"), events)
    }

    @Test
    fun emptyRssDeletionDoesNotOpenTransactionOrClearUnrelatedState() {
        val events = mutableListOf<String>()
        SourceHelp.deleteRssSourceRecords(
            sourceKeys = listOf("", "  "),
            transaction = { events += "transaction"; it() },
            deleteSource = { events += "source:$it" },
            deleteArticles = { events += "articles:$it" },
            clearSharedGlobalState = { events += "shared:$it" },
            clearSourceVariables = { events += "variables" },
        )
        assertEquals(emptyList<String>(), events)
    }
}
