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
    fun ppruleFormatterPreservesListItemBoundaries() {
        val formatted = HtmlFormatter.formatKeepImgAndSafeAnchors(
            """<ul><li>第一项</li><li>第二项</li><li>第三项</li></ul>""",
            URL("https://reader.example/chapter/1"),
        )
        assertTrue(formatted.contains("第一项\\n　　第二项"))
        assertTrue(formatted.contains("第二项\\n　　第三项"))
    }

    @Test
    fun ppruleFormatterPreservesTableCellAndSemanticBlockBoundaries() {
        val formatted = HtmlFormatter.formatKeepImgAndSafeAnchors(
            """<table><tr><td>左单元格</td><td>右单元格</td></tr></table><blockquote>引用段落</blockquote><section>章节附注</section>""",
            URL("https://reader.example/chapter/1"),
        )
        assertTrue(formatted.contains("左单元格\\n　　右单元格"))
        assertTrue(formatted.contains("右单元格\\n　　引用段落"))
        assertTrue(formatted.contains("引用段落\\n　　章节附注"))
    }

    @Test
    fun ordinaryFormatterRetainsItsLegacyListTagStrippingBehavior() {
        val formatted = HtmlFormatter.format("<ul><li>第一项</li><li>第二项</li></ul>")
        assertTrue(formatted.contains("第一项第二项"))
        assertFalse(formatted.contains("第一项\\n"))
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
