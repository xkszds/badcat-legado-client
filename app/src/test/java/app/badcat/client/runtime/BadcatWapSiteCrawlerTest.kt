package app.badcat.client.runtime

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BadcatWapSiteCrawlerTest {
    @Test
    fun classifiesNovelDetailTocChapterAndChallengePages() {
        val crawler = crawler(pageLoader = { error("classification does not load pages") })
        assertEquals(BadcatWapSiteCrawler.PageType.BOOK_DETAIL,
            crawler.classifyForTests("<html><body><h1>测试小说</h1><a href='/read/1'>第一章</a></body></html>", "https://example.test/book/1"))
        assertEquals(BadcatWapSiteCrawler.PageType.TABLE_OF_CONTENTS,
            crawler.classifyForTests("<html><body><div id='list'><a href='/read/1'>第一章</a></div></body></html>", "https://example.test/book/1"))
        assertEquals(BadcatWapSiteCrawler.PageType.CHAPTER,
            crawler.classifyForTests("<html><body><article><p>${"正文内容".repeat(220)}</p></article></body></html>", "https://example.test/read/1"))
        assertEquals(BadcatWapSiteCrawler.PageType.BLOCKED,
            crawler.classifyForTests("<html><body><div id='challenge-form'>captcha</div></body></html>", "https://example.test/"))
    }

    @Test
    fun crawlDiscoversSameOriginLinksAndStopsAtThePageLimit() = runBlocking {
        val entry = "https://example.test/"
        val requested = mutableListOf<String>()
        val crawler = crawler(pageLoader = { url ->
            requested += url
            BadcatWapSiteCrawler.RenderedPage(url, "<html><body><a href='/book/1'>小说详情</a><a href='https://other.test/book/2'>外站</a></body></html>")
        }, limits = onePageLimits())
        val report = crawler.crawl(entry)
        assertEquals(listOf(entry), requested)
        assertEquals(1, report.visited)
        assertEquals(2, report.discovered)
        assertEquals(BadcatWapSiteCrawler.Outcome.PAGE_LIMIT_REACHED, report.outcome)
    }

    @Test
    fun robotsErrorsFailClosedBeforeAnyPageLoad() = runBlocking {
        var loaded = false
        val crawler = crawler(
            pageLoader = { loaded = true; BadcatWapSiteCrawler.RenderedPage(it, "<html><body>no page</body></html>") },
            robotsPolicy = { throw IllegalStateException("robots unavailable") },
            limits = onePageLimits(),
        )
        val report = crawler.crawl("https://example.test/")
        assertFalse(loaded)
        assertEquals(0, report.visited)
        assertEquals(1, report.rejectedLinks)
    }

    @Test
    fun redirectsOutsideTheEntryOriginAreRejectedBeforeObservation() = runBlocking {
        var observed = false
        val crawler = BadcatWapSiteCrawler(
            pageLoader = { BadcatWapSiteCrawler.RenderedPage("https://other.test/", "<html><body>external</body></html>") },
            robotsPolicy = { true },
            observer = object : BadcatWapSiteCrawler.PageObserver {
                override suspend fun onPage(url: String, html: String, type: BadcatWapSiteCrawler.PageType) { observed = true }
            },
            limits = onePageLimits(),
        )
        val report = crawler.crawl("https://example.test/")
        assertFalse(observed)
        assertEquals(1, report.rejectedLinks)
    }

    @Test
    fun originPolicyAllowsOnlyExplicitlyAssociatedReadingHost() {
        val origins = BadcatWapSiteOriginPolicy.allowedOrigins("https://www.zongheng.com/")
        assertTrue("https://www.zongheng.com:443" in origins)
        assertTrue("https://read.zongheng.com:443" in origins)
        assertFalse("https://anything.zongheng.com:443" in origins)
    }

    private fun crawler(
        pageLoader: BadcatWapSiteCrawler.PageLoader,
        robotsPolicy: BadcatWapSiteCrawler.RobotsPolicy = BadcatWapSiteCrawler.RobotsPolicy { true },
        limits: BadcatWapSiteCrawler.Limits = onePageLimits(),
    ) = BadcatWapSiteCrawler(
        pageLoader = pageLoader,
        robotsPolicy = robotsPolicy,
        observer = object : BadcatWapSiteCrawler.PageObserver {
            override suspend fun onPage(url: String, html: String, type: BadcatWapSiteCrawler.PageType) = Unit
        },
        limits = limits,
    )

    private fun onePageLimits() = BadcatWapSiteCrawler.Limits(
        maxPages = 1, maxDepth = 1, maxSessionMillis = 10_000L,
        minRequestIntervalMillis = 1_000L, maxHtmlChars = 64 * 1024, maxLinksPerPage = 10,
    )
}
