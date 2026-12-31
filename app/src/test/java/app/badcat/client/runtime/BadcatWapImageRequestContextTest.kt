package app.badcat.client.runtime

import io.legado.app.data.entities.BookSource
import io.legado.app.model.analyzeRule.AnalyzeUrl
import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BadcatWapImageRequestContextTest {
    @Test
    fun imageHeadersAreScopedToTheExactTargetAndChapterReferer() {
        val original = BookSource(
            bookSourceUrl = "https://book.example/detail/123",
            bookSourceName = "坏坏猫网页书源",
        )
        val imageSource = BadcatWapImageRequestContext.forImage(
            source = original,
            imageUrl = "https://cdn.example/image/cover.jpg?token=1",
            pageUrl = "https://book.example/chapter/2#content",
            cookieHeader = "cdn_session=target-host-cookie",
            userAgent = "WAP-Test-Agent",
        )

        assertNotNull(imageSource)
        assertTrue(imageSource.bookSourceUrl == "https://cdn.example/image/cover.jpg?token=1")
        assertFalse(imageSource.enabledCookieJar == true)
        val headers = JsonParser.parseString(imageSource.header.orEmpty()).asJsonObject
        assertTrue(headers.has(AnalyzeUrl.HEADER_SKIP_STORED_COOKIES))
        assertTrue(headers.get("Referer").asString == "https://book.example/chapter/2")
        assertTrue(headers.get("Cookie").asString == "cdn_session=target-host-cookie")
        assertTrue(headers.get("User-Agent").asString == "WAP-Test-Agent")
        assertTrue(original.bookSourceUrl == "https://book.example/detail/123")
        assertTrue(original.header == null)
    }

    @Test
    fun invalidUrlsAndHeaderInjectionAreRejected() {
        val source = BookSource(bookSourceUrl = "https://book.example/")
        assertNull(BadcatWapImageRequestContext.forImage(
            source, "file:///etc/passwd", "https://book.example/chapter", null, "Agent"
        ))
        assertNull(BadcatWapImageRequestContext.forImage(
            source, "https://cdn.example/image.png", "javascript:alert(1)", null, "Agent"
        ))
        assertNull(BadcatWapImageRequestContext.forImage(
            source, "https://cdn.example/image.png", "https://book.example/chapter",
            "session=abc\r\nX-Injected: yes", "Agent"
        ))
        assertNull(BadcatWapImageRequestContext.forImage(
            source, "https://cdn.example/image.png", "https://book.example/chapter",
            null, "Agent\nX-Injected: yes"
        ))
    }

    @Test
    fun missingTargetCookieDoesNotBorrowTheBookHostCookie() {
        val imageSource = BadcatWapImageRequestContext.forImage(
            source = BookSource(bookSourceUrl = "https://book.example/"),
            imageUrl = "https://cdn.example/image.png",
            pageUrl = "https://book.example/chapter",
            cookieHeader = null,
            userAgent = "Agent",
        )
        assertNotNull(imageSource)
        val headers = JsonParser.parseString(imageSource.header.orEmpty()).asJsonObject
        assertFalse(headers.has("Cookie"))
        assertTrue(headers.get("Referer").asString == "https://book.example/chapter")
    }
    @Test
    fun chapterRequestSourceUsesTargetChapterIdentityAndCurrentChapterReferer() {
        val original = BookSource(bookSourceUrl = "https://book.example/detail")
        val request = BadcatWapImageRequestContext.forPage(
            source = original,
            pageUrl = "https://book.example/chapter/3",
            refererUrl = "https://book.example/chapter/2#page",
            cookieHeader = "chapter_session=target",
            userAgent = "WAP-Test-Agent",
        )
        assertNotNull(request)
        assertTrue(request.bookSourceUrl == "https://book.example/chapter/3")
        assertFalse(request.enabledCookieJar == true)
        val headers = JsonParser.parseString(request.header.orEmpty()).asJsonObject
        assertTrue(headers.has(AnalyzeUrl.HEADER_SKIP_STORED_COOKIES))
        assertTrue(headers.get("Referer").asString == "https://book.example/chapter/2")
        assertTrue(headers.get("Cookie").asString == "chapter_session=target")
        assertTrue(original.bookSourceUrl == "https://book.example/detail")
    }

}
