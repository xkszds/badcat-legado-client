package io.legado.app.utils

import app.badcat.engine.CssChapterContentParser
import app.badcat.engine.EngineResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URL

class HtmlFormatterTest {

    @Test
    fun epubFormatterPreservesCssResourceDeclarationsAndStripsUnrelatedMarkup() {
        val formatted = HtmlFormatter.formatKeepImgAndCssResources(
            """<base href="Text/chapter.xhtml"><link rel="stylesheet" href="../Styles/book.css"><style>p { color: red }</style><script>alert(1)</script><p>正文</p>""",
        )
        assertTrue(formatted.contains("""<base href="Text/chapter.xhtml">"""))
        assertTrue(formatted.contains("""<link rel="stylesheet" href="../Styles/book.css">"""))
        assertTrue(formatted.contains("""<style>p { color: red }</style>"""))
        assertFalse(formatted.contains("<script"))
        assertTrue(formatted.contains("正文"))
    }


    @Test
    fun imageFormatterPreservesSafeLayoutAndAlternativeTextAttributes() {
        val formatted = HtmlFormatter.formatKeepImg(
            """<img src="/diagram.png" alt="Diagram label" title="Figure" width="320" height="180" style="max-width:100%;margin:auto" class="epub-figure" align="center" onclick="alert(1)" data-private="discard">""",
            URL("https://reader.example/chapter/1"),
        )
        assertTrue(formatted.contains("""src="https://reader.example/diagram.png""""))
        assertTrue(formatted.contains("""alt="Diagram label""""))
        assertTrue(formatted.contains("""title="Figure""""))
        assertTrue(formatted.contains("""width="320""""))
        assertTrue(formatted.contains("""height="180""""))
        assertTrue(formatted.contains("""style="max-width:100%;margin:auto""""))
        assertTrue(formatted.contains("""class="epub-figure""""))
        assertTrue(formatted.contains("""align="center""""))
        assertFalse(formatted.contains("onclick"))
        assertFalse(formatted.contains("data-private"))
    }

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
        assertTrue(formatted.contains("第一项\n　　第二项"))
        assertTrue(formatted.contains("第二项\n　　第三项"))
    }

    @Test
    fun ppruleFormatterPreservesTableCellAndSemanticBlockBoundaries() {
        val formatted = HtmlFormatter.formatKeepImgAndSafeAnchors(
            """<table><tr><td>左单元格</td><td>右单元格</td></tr></table><blockquote>引用段落</blockquote><section>章节附注</section>""",
            URL("https://reader.example/chapter/1"),
        )
        assertTrue(formatted.contains("左单元格\n　　右单元格"))
        assertTrue(formatted.contains("右单元格\n　　引用段落"))
        assertTrue(formatted.contains("引用段落\n　　章节附注"))
    }

    @Test
    fun ordinaryFormatterRetainsItsLegacyListTagStrippingBehavior() {
        val formatted = HtmlFormatter.format("<ul><li>第一项</li><li>第二项</li></ul>")
        assertTrue(formatted.contains("第一项第二项"))
        assertFalse(formatted.contains("第一项\n"))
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


    @Test
    fun ppruleBlockTagMatchingHandlesMixedCaseAndMultilineAttributes() {
        val formatted = HtmlFormatter.formatKeepImgAndSafeAnchors(
            """<SeCtIoN
 data-note='left > right'
 aria-label="chapter > body">正文一</sEcTiOn><P>正文二</p>""",
            URL("https://reader.example/chapter/1"),
        )
        assertTrue(formatted.contains("正文一"))
        assertTrue(formatted.contains("正文二"))
        assertFalse(formatted.contains("right'"))
        assertFalse(formatted.contains("body\">"))
    }

    @Test
    fun ppruleSafeTagStrippingDoesNotLeakQuotedGreaterThanAttributes() {
        val formatted = HtmlFormatter.formatKeepImgAndSafeAnchors(
            """<section><span data-note="left > right">正文</span></section>""",
            URL("https://reader.example/chapter/1"),
        )
        assertEquals("　　正文", formatted)
        assertFalse(formatted.contains("right\">"))
    }

    @Test
    fun ppruleBlockTagMatchingDoesNotConsumeTagNamePrefixes() {
        val formatted = HtmlFormatter.formatKeepImgAndSafeAnchors(
            """<sectional>普通文本</sectional><section>正文</section>""",
            URL("https://reader.example/chapter/1"),
        )
        assertEquals("普通文本\n　　正文", formatted)
    }

    @Test
    fun ppruleFormatterRemovesMultilineAndUnclosedCommentsWithoutLeakingCommentText() {
        val closed = HtmlFormatter.formatKeepImgAndSafeAnchors(
            "<p>前文</p><!-- note > marker\nsecond line --><p>后文</p>",
            URL("https://reader.example/chapter/1"),
        )
        assertEquals("　　前文\n　　后文", closed)
        assertFalse(closed.contains("note"))
        assertFalse(closed.contains("second line"))

        val unclosed = HtmlFormatter.formatKeepImgAndSafeAnchors(
            "<p>正文</p><!-- unfinished > marker\ncomment tail",
            URL("https://reader.example/chapter/1"),
        )
        assertEquals("　　正文", unclosed)
        assertFalse(unclosed.contains("unfinished"))
        assertFalse(unclosed.contains("comment tail"))
    }

    @Test
    fun ppruleCommentsAreRemovedBeforeTheirMarkupCanCreateBlockSeparators() {
        val formatted = HtmlFormatter.formatKeepImgAndSafeAnchors(
            "<span>前文</span><!-- <p>注释里的伪段落</p> --><span>后文</span>",
            URL("https://reader.example/chapter/1"),
        )
        assertEquals("　　前文后文", formatted)
        assertFalse(formatted.contains("注释里的伪段落"))
    }

    @Test
    fun ppruleBlockSeparatorsKeepCanvasAnchorAndMediaOffsetsAligned() {
        val projected = HtmlFormatter.formatKeepImgAndSafeAnchors(
            """<section id="chapter-start"><p>甲😀<a id="link-start" href="/next">下一章</a><img src="/cover.jpg"></p><pre>  code
    indented

  end  </pre><p id="chapter-end">乙</p></section>""",
            URL("https://reader.example/chapter/1"),
        )
        val result = CssChapterContentParser().parseRenderedContent(
            projected,
            "https://reader.example/chapter/1",
            "第一章",
        )
        assertTrue(result is EngineResult.Success)
        val chapter = (result as EngineResult.Success).value

        // <pre> remains a block, but the existing novel text projection intentionally
        // normalizes indentation and drops whitespace-only lines.
        assertEquals("甲😀下一章\ncode\nindented\nend\n乙", chapter.text)
        assertEquals(3, chapter.linkAnchors.single().startOffsetUtf16)
        assertEquals(6, chapter.linkAnchors.single().endOffsetUtf16)
        assertEquals(6, chapter.imageAnchors.single().textOffsetUtf16)
        assertEquals("https://reader.example/cover.jpg", chapter.imageAnchors.single().sourceUrl)
        assertEquals(0, chapter.documentAnchors.single { it.id == "chapter-start" }.textOffsetUtf16)
        assertEquals(3, chapter.documentAnchors.single { it.id == "link-start" }.textOffsetUtf16)
        assertEquals(
            chapter.text.indexOf("乙"),
            chapter.documentAnchors.single { it.id == "chapter-end" }.textOffsetUtf16,
        )
        assertTrue(chapter.linkAnchorsComplete)
        assertTrue(chapter.imageAnchorsComplete)
    }

    @Test
    fun ppruleProjectionCollapsesConsecutiveBreaksAndWhitespaceOnlyParagraphs() {
        val projected = HtmlFormatter.formatKeepImgAndSafeAnchors(
            "<p>甲<br><br> \n \t </p><p>乙</p>",
            URL("https://reader.example/chapter/1"),
        )
        val result = CssChapterContentParser().parseRenderedContent(
            projected,
            "https://reader.example/chapter/1",
            "第一章",
        )
        assertTrue(result is EngineResult.Success)
        assertEquals("甲\n乙", (result as EngineResult.Success).value.text)
    }
}
