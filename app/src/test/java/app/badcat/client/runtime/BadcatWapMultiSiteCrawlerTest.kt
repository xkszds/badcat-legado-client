package app.badcat.client.runtime

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BadcatWapMultiSiteCrawlerTest {
    @Test
    fun sessionsAreCreatedAndClosedPerSiteAndOneFailureDoesNotStopTheBatch() = runBlocking {
        val created = mutableListOf<String>()
        val closed = mutableListOf<String>()
        val crawler = BadcatWapMultiSiteCrawler(BadcatWapMultiSiteCrawler.SiteSessionFactory { target ->
            created += target.id
            object : BadcatWapMultiSiteCrawler.SiteSession {
                override suspend fun crawl(entryUrl: String): BadcatWapSiteCrawler.CrawlReport {
                    if (target.id == "first") throw IllegalStateException("site unavailable")
                    val classified = BadcatWapSiteCrawler.PageType.values()
                        .associateWith { if (it == BadcatWapSiteCrawler.PageType.BOOK_DETAIL) 1 else 0 }
                    return BadcatWapSiteCrawler.CrawlReport(
                        origin = entryUrl, outcome = BadcatWapSiteCrawler.Outcome.COMPLETED,
                        visited = 1, discovered = 1, classified = classified, rejectedLinks = 0, failures = 0,
                    )
                }
                override fun close() { closed += target.id }
            }
        })
        val report = crawler.crawl(listOf(
            BadcatWapMultiSiteCrawler.SiteTarget("first", "https://first.test/"),
            BadcatWapMultiSiteCrawler.SiteTarget("second", "https://second.test/"),
        ))
        assertEquals(listOf("first", "second"), created)
        assertEquals(listOf("first", "second"), closed)
        assertEquals(2, report.results.size)
        assertEquals("site unavailable", report.results.first().failure)
        assertNull(report.results.last().failure)
        assertEquals(1, report.visited)
        assertEquals(1, report.failures)
    }
}
