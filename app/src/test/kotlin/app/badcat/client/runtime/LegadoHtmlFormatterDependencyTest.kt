package app.badcat.client.runtime

import io.legado.app.utils.HtmlFormatter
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
        assertEquals("正文", HtmlFormatter.format("<p>正文</p>").trim())
    }
}
