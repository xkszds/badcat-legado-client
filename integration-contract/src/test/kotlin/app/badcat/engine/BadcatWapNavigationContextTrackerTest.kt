package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BadcatWapNavigationContextTrackerTest {
    @Test
    fun bindsBookInfoToTargetNavigationAndTracksRedirectHost() {
        val tracker = BadcatWapNavigationContextTracker("https://m.baidu.com/s?word=novel")
        tracker.observe("https://m.baidu.com/s?word=novel")
        tracker.accept(BadcatWapBridgeProtocol.BookInfo("Novel", "Author"))

        val first = tracker.observe("http://book.example/detail/1")
        assertEquals("book.example", first?.targetHost)
        assertEquals("Novel", first?.bookName)
        assertEquals("http://book.example/detail/1", first?.detailUrl)

        val redirected = tracker.observe("https://wap.book.example/detail/1", isRedirect = true)
        assertEquals("wap.book.example", redirected?.targetHost)
        assertEquals("https://wap.book.example/detail/1", redirected?.targetUrl)
        assertEquals("https://wap.book.example/detail/1", redirected?.detailUrl)
        assertNull(tracker.pendingBookInfo)
    }

    @Test
    fun bindsLateOnBookInfoToTargetNavigationAlreadyStartedByWebView() {
        val tracker = BadcatWapNavigationContextTracker("https://m.baidu.com/s?word=novel")
        tracker.observe("https://m.baidu.com/s?word=novel")
        tracker.observe("https://novel.example/book/123")

        tracker.accept(BadcatWapBridgeProtocol.BookInfo("Novel", "Author"))

        val context = tracker.observe("https://novel.example/book/123")
        assertEquals("Novel", context?.bookName)
        assertEquals("Author", context?.author)
        assertEquals("novel.example", context?.targetHost)
        assertEquals("https://novel.example/book/123", context?.targetUrl)
        assertNull(tracker.pendingBookInfo)
    }


    @Test
    fun sameHostBookPageIsNotMistakenForTheSearchResultsPage() {
        val tracker = BadcatWapNavigationContextTracker("https://m.baidu.com/s?word=novel")
        tracker.observe("https://m.baidu.com/s?word=novel")
        tracker.accept(BadcatWapBridgeProtocol.BookInfo("Novel", "Author"))

        val context = tracker.observe("https://m.baidu.com/book/123")
        assertEquals("m.baidu.com", context?.targetHost)
        assertEquals("https://m.baidu.com/book/123", context?.targetUrl)
    }

    @Test
    fun chapterNavigationPreservesCanonicalDetailUrl() {
        val tracker = BadcatWapNavigationContextTracker("https://m.baidu.com/s?word=novel")
        tracker.observe("https://m.baidu.com/s?word=novel")
        tracker.accept(BadcatWapBridgeProtocol.BookInfo("Novel", "Author"))
        tracker.observe("https://book.example/detail/1")
        val detail = tracker.pageContext?.detailUrl
        val chapter = tracker.observeChapter("https://book.example/chapter/2")
        assertEquals("https://book.example/chapter/2", chapter?.targetUrl)
        assertEquals(detail, chapter?.detailUrl)
        val redirect = tracker.observe("https://cdn.book.example/chapter/2", isRedirect = true)
        assertEquals(detail, redirect?.detailUrl)
    }

    @Test
    fun userNavigationDoesNotRewriteTheSelectedNovelRedirectContext() {
        val tracker = BadcatWapNavigationContextTracker("https://m.baidu.com/s?word=novel")
        tracker.observe("https://m.baidu.com/s?word=novel")
        tracker.accept(BadcatWapBridgeProtocol.BookInfo("Novel", "Author"))
        tracker.observe("https://book.example/detail/1")

        val unrelated = tracker.observe("https://other.example/article/2")
        assertEquals("book.example", unrelated?.targetHost)
        assertEquals("https://book.example/detail/1", unrelated?.targetUrl)
    }

    @Test
    fun returningToSearchResultsDoesNotReplaceSelectedNovelHost() {
        val searchUrl = "https://m.baidu.com/s?word=novel"
        val tracker = BadcatWapNavigationContextTracker(searchUrl)
        tracker.observe(searchUrl)
        tracker.accept(BadcatWapBridgeProtocol.BookInfo("Novel", "Author"))
        tracker.observe("https://book.example/detail/1")

        val afterBack = tracker.observe(searchUrl)
        assertEquals("book.example", afterBack?.targetHost)
        assertEquals("https://book.example/detail/1", afterBack?.targetUrl)
    }

    @Test
    fun tracksSearchRedirectBeforeBookSelectionWithoutCreatingBookContext() {
        val tracker = BadcatWapNavigationContextTracker("http://m.baidu.com/s")
        tracker.observe("http://m.baidu.com/s")
        tracker.observe("https://m.baidu.com/s?word=novel")
        assertNull(tracker.pageContext)
        tracker.accept(BadcatWapBridgeProtocol.BookInfo("Novel", "Author"))
        assertEquals(
            "book.example",
            tracker.observe("https://book.example/detail")?.targetHost,
        )
    }
}
