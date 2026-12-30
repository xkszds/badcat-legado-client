package io.legado.app.model.rss

import org.junit.Assert.assertEquals
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class RssParserDefaultTest {
    @Test
    fun parsesItemMetadataAndImageEnclosure() {
        val xml = """
            <rss><channel><item>
              <title>Example title</title>
              <link>https://example.test/article</link>
              <pubDate>Wed, 18 Dec 2026 10:00:00 GMT</pubDate>
              <description><![CDATA[An article description]]></description>
              <enclosure url="https://example.test/cover.jpg" type="image/jpeg"/>
            </item></channel></rss>
        """.trimIndent()

        val (articles, nextUrl) = RssParserDefault.parseXML(
            sortName = "Technology",
            xml = xml,
            sourceUrl = "https://example.test/feed.xml",
        )

        assertEquals(null, nextUrl)
        assertEquals(1, articles.size)
        assertEquals("Example title", articles.single().title)
        assertEquals("https://example.test/article", articles.single().link)
        assertEquals("Technology", articles.single().sort)
        assertEquals("https://example.test/feed.xml", articles.single().origin)
        assertEquals("https://example.test/cover.jpg", articles.single().image)
    }
}
