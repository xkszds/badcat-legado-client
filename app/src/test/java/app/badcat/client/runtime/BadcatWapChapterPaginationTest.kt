package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BadcatWapChapterPaginationTest {
    @Test
    fun explicitNextPageMustRemainOnTheChapterOrigin() {
        val chapter = "https://example.test/read/1.html"
        assertTrue(BadcatWapChapterPagination.isSameOriginPage("https://example.test/read/1_2.html", chapter))
        assertFalse(BadcatWapChapterPagination.isSameOriginPage("https://other.test/read/1_2.html", chapter))
        assertEquals("https://example.test/read/1_2.html",
            BadcatWapChapterPagination.findNextPageUrl(chapter,
                "<html><body><a rel='next' href='/read/1_2.html'>下一页</a></body></html>", emptySet()))
        assertNull(BadcatWapChapterPagination.findNextPageUrl(chapter,
            "<html><body><a rel='next' href='/read/2.html'></a></body></html>", emptySet()))
        assertNull(BadcatWapChapterPagination.findNextPageUrl(chapter,
            "<html><body><a href='/read/2.html'>下一章</a></body></html>", emptySet()))
    }
}
