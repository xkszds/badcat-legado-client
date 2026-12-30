package io.legado.app.ui.association

import io.legado.app.data.entities.RssSource
import io.legado.app.exception.NoStackTraceException
import io.legado.app.data.entities.ReplaceRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RssSourceImportContractTest {
    @Test
    fun parsesSingleArrayAndSourceUrlsWrapper() {
        val single = parseRssSourceJson("""{"sourceUrl":"https://example.test/rss","sourceName":"Feed"}""")
        val array = parseRssSourceJson("""[{"sourceUrl":"https://example.test/a"},{"sourceUrl":"https://example.test/b"}]""")
        val wrapper = parseRssSourceJson("""{"sourceUrls":["https://example.test/a","content://imports/b"]}""")
        assertEquals("https://example.test/rss", (single as RssSourceImportJson.Sources).items.single().sourceUrl)
        assertEquals(2, (array as RssSourceImportJson.Sources).items.size)
        assertEquals(2, (wrapper as RssSourceImportJson.SourceUrls).items.size)
    }


    @Test
    fun rssSourceUsesTheSingleRoomOwnerAndForwardMigration() {
        val room = projectFile("src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt").readText()
        val facade = projectFile("src/main/java/io/legado/app/data/appDb.kt").readText()
        val dao = projectFile("src/main/java/io/legado/app/data/dao/RssSourceDao.kt").readText()
        assertTrue(room.contains("Migration(6, 7)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `rssSources`"))
        assertTrue(room.contains("version = 11"))
        assertTrue(room.contains("Migration(10, 11)"))
        assertTrue(room.contains("auto_task_rules"))
        assertTrue(room.contains("Migration(9, 10)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `dictRules`"))
        assertTrue(room.contains("Migration(8, 9)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `txtTocRules`"))
        assertTrue(room.contains("Migration(7, 8)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `httpTTS`"))
        assertTrue(room.contains("RssSource::class"))
        assertTrue(room.contains("RssArticle::class"))
        assertTrue(room.contains("RssStar::class"))
        assertTrue(room.contains("RssReadRecord::class"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `rssArticles`"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `rssStars`"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `rssReadRecords`"))
        assertTrue(facade.contains("rssSourceDao = coreDatabase.rssSources()"))
        assertTrue(facade.contains("rssArticleDao = coreDatabase.rssArticles()"))
        assertTrue(facade.contains("rssStarDao = coreDatabase.rssStars()"))
        assertTrue(facade.contains("rssReadRecordDao = coreDatabase.rssReadRecords()"))
        assertTrue(facade.contains("httpTTSDao = coreDatabase.httpTTS()"))
        assertTrue(facade.contains("txtTocRuleDao = coreDatabase.txtTocRules()"))
        assertTrue(facade.contains("dictRuleDao = coreDatabase.dictRules()"))
        assertTrue(facade.contains("autoTaskRuleDao = coreDatabase.autoTaskRules()"))
        assertTrue(dao.contains("fun getRssSources(vararg sourceUrls: String)"))
    }


    @Test
    fun sourceReplacementUsesOnlyMatchingSourceRulesAndKeepsOriginal() {
        val source = RssSource(sourceUrl = "https://example.test/feed", sourceName = "Old feed")
        val rule = ReplaceRule(
            name = "source-name",
            pattern = "Old feed",
            replacement = "New feed",
            isRegex = false,
            scopeSource = true,
        )
        val candidate = prepareRssSourceImportCandidate(source, listOf(rule))
        assertEquals("Old feed", candidate.original.sourceName)
        assertEquals("New feed", candidate.replaced?.sourceName)
        assertTrue(candidate.canImport(true))
    }


    @Test
    fun jsSourceReplacementReceivesOnlyMatchAndRestrictedJavaHelper() {
        val source = RssSource(sourceUrl = "https://example.test/feed", sourceName = "Feed")
        val rule = ReplaceRule(
            name = "js-source-rule",
            pattern = "Feed",
            replacement = "@js:result + '-updated'",
            isRegex = true,
            scopeSource = true,
        )
        val candidate = prepareRssSourceImportCandidate(source, listOf(rule))
        assertEquals("Feed-updated", candidate.replaced?.sourceName)
        assertTrue(candidate.canImport(true))
    }

    @Test
    fun invalidOrUnsupportedSourceReplacementFailsClosed() {
        val source = RssSource(sourceUrl = "https://example.test/feed", sourceName = "Feed")
        val jsRule = ReplaceRule(
            name = "js-source-rule",
            pattern = "Feed",
            replacement = "@js:throw new Error('unsupported')",
            isRegex = true,
            scopeSource = true,
        )
        val candidate = prepareRssSourceImportCandidate(source, listOf(jsRule))
        assertTrue(!candidate.canImport(true))
        assertTrue(candidate.canImport(false))
    }

    @Test
    fun rejectsInvalidSourcesAndSelectsOnlyNewerEntries() {
        assertThrows(NoStackTraceException::class.java) {
            parseRssSourceJson("""{"sourceName":"missing url"}""")
        }
        val incoming = listOf(
            RssSource(sourceUrl = "new", lastUpdateTime = 1),
            RssSource(sourceUrl = "old", lastUpdateTime = 2),
        )
        val existing = RssSource(sourceUrl = "old", lastUpdateTime = 3, customOrder = 8)
        val result = compareImportedRssSources(incoming) { urls ->
            listOf(existing).filter { it.sourceUrl in urls }
        }
        assertEquals(listOf(true, false), result.selectStatus)
        assertEquals(8, result.existingSources[1]?.customOrder)
        assertTrue((parseRssSourceJson("""{"sourceUrls":[]}""") as RssSourceImportJson.SourceUrls).items.isEmpty())
    }

    private fun projectFile(pathInApp: String): java.io.File =
        sequenceOf(java.io.File(pathInApp), java.io.File("app/$pathInApp"))
            .firstOrNull(java.io.File::isFile)
            ?: error("Missing project file: $pathInApp")

}
