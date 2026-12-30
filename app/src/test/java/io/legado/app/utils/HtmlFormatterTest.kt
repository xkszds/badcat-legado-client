package io.legado.app.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URL

class HtmlFormatterTest {
    @Test
    fun ppruleFormatterPreservesValidatedAnchorsAndImages() {
        val formatted = HtmlFormatter.formatKeepImgAndSafeAnchors(
            """<p>Before <a href="https://reader.example/next">next</a><img src="/cover.jpg"></p>""",
            URL("https://reader.example/chapter/1"),
        )
        assertTrue(formatted.contains("""<a href="https://reader.example/next">next</a>"""))
        assertTrue(formatted.contains("""<img src="https://reader.example/cover.jpg">"""))
        assertFalse(formatted.contains("<p"))
    }

    @Test
    fun ordinaryFormatterKeepsItsExistingAnchorStrippingBehavior() {
        val formatted = HtmlFormatter.formatKeepImg(
            """<p>Before <a href="https://reader.example/next">next</a><img src="/cover.jpg"></p>""",
            URL("https://reader.example/chapter/1"),
        )
        assertFalse(formatted.contains("<a"))
        assertTrue(formatted.contains("next"))
        assertTrue(formatted.contains("""<img src="https://reader.example/cover.jpg">"""))
    }
}
