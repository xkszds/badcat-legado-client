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

    @Test
    fun ppruleFormatterPreservesElementIdsAsCanvasNamedAnchors() {
        val formatted = HtmlFormatter.formatKeepImgAndSafeAnchors(
            """<section id="chapter-start"><p id="paragraph-start">正文</p><a id="link-start" href="/next">下一章</a></section>""",
            URL("https://reader.example/chapter/1"),
        )
        assertTrue(formatted.contains("""<a name="chapter-start"></a>"""))
        assertTrue(formatted.contains("""<a name="paragraph-start"></a>"""))
        assertTrue(formatted.contains("""<a name="link-start"></a>"""))
        assertTrue(formatted.contains("""<a href="/next">下一章</a>"""))
    }
}
