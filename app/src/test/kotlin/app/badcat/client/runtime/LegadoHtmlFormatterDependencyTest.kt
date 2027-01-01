package app.badcat.client.runtime

import io.legado.app.utils.HtmlFormatter
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoHtmlFormatterDependencyTest {
    @Test fun formatterKeepsImagesAndResolvesRelativeImageUrls() {
        val output = HtmlFormatter.formatKeepImg(
            "<p>正文</p><img src=\"../cover.jpg\">",
            java.net.URL("https://example.test/books/chapter.html"),
        )
        assertTrue(output.contains("https://example.test/cover.jpg"))
        assertTrue(output.contains("<img src="))
        val optionOutput = HtmlFormatter.formatKeepImg(
            """<img src="cover.jpg,{"headers":{"X-Test":"1"}}">""",
            java.net.URL("https://example.test/books/chapter.html"),
        )
        assertEquals(
            """https://example.test/books/cover.jpg,{"headers":{"X-Test":"1"}}""",
            Jsoup.parseBodyFragment(optionOutput).selectFirst("img")?.attr("src"),
        )
        val javascriptOutput = HtmlFormatter.formatKeepImg(
            """<img src="javascript:alert(1)">""",
            java.net.URL("https://example.test/books/chapter.html"),
        )
        assertTrue(javascriptOutput.contains("<img src=\"\">"))
        val dataOutput = HtmlFormatter.formatKeepImg(
            """<img src="data:image/png;base64,AAAA">""",
            java.net.URL("https://example.test/books/chapter.html"),
        )
        assertTrue(dataOutput.contains("data:image/png;base64,AAAA"))
        assertEquals("正文", HtmlFormatter.format("<p>正文</p>").trim())
    }
}
