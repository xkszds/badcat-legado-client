package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BadcatWapSearchPageMatcherTest {
    @Test
    fun matchesOriginalBaiduSearchPage() {
        assertTrue(BadcatWapSearchPageMatcher.isSupportedSearchPage("https://m.baidu.com/s?word=novel"))
    }

    @Test
    fun matchesOriginal360SearchPage() {
        assertTrue(BadcatWapSearchPageMatcher.isSupportedSearchPage("https://m.so.com/nextpage?kw=novel"))
    }

    @Test
    fun matchesOriginalSogouSearchPage() {
        assertTrue(BadcatWapSearchPageMatcher.isSupportedSearchPage("https://m.sogou.com/web/search/?query=novel"))
    }

    @Test
    fun matchesOriginalShenmaHtmlSearchPage() {
        assertTrue(BadcatWapSearchPageMatcher.isSupportedSearchPage("https://m.sm.cn/s?layout=html&q=novel"))
    }

    @Test
    fun rejectsLookalikeHostsAndUnsupportedPages() {
        assertFalse(BadcatWapSearchPageMatcher.isSupportedSearchPage("https://baidu.com.example/s?word=novel"))
        assertFalse(BadcatWapSearchPageMatcher.isSupportedSearchPage("https://book.example/s?word=novel"))
        assertFalse(BadcatWapSearchPageMatcher.isSupportedSearchPage("https://m.sm.cn/s?q=novel"))
        assertFalse(BadcatWapSearchPageMatcher.isSupportedSearchPage("file:///android_asset/index.html"))
    }
}
