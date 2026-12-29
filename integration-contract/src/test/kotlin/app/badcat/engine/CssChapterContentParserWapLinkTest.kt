package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CssChapterContentParserWapLinkTest {
    @Test
    fun preservesSafeLinkTextAndUtf16RangeFromRenderedHtml() {
        val parsed = assertIs<EngineResult.Success<ChapterContent>>(
            CssChapterContentParser().parseRenderedContent(
                "<p>前😀<a href='/next?a=1&amp;b=2'>下一章</a>后</p>",
                "https://book.example/chapter/1",
                "第一章",
            ),
        ).value
        assertEquals("前😀下一章后", parsed.text)
        assertEquals(1, parsed.linkAnchors.size)
        val link = parsed.linkAnchors.single()
        assertEquals("https://book.example/next?a=1&b=2", link.targetUrl)
        assertEquals(3, link.startOffsetUtf16)
        assertEquals(6, link.endOffsetUtf16)
        assertEquals(true, parsed.linkAnchorsComplete)
    }

    @Test
    fun marksUnsafeLinksIncompleteInsteadOfPublishingThemAsClickable() {
        val parsed = assertIs<EngineResult.Success<ChapterContent>>(
            CssChapterContentParser().parseRenderedContent(
                "<p><a href='javascript:alert(1)'>危险</a></p>",
                "https://book.example/chapter/1",
                "第一章",
            ),
        ).value
        assertEquals(false, parsed.linkAnchorsComplete)
    }
}
