package app.badcat.client.runtime

import android.text.style.ImageSpan
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageHtmlSpannedParserTest {
    @Test
    fun buttonTagReplacesMarkupAndRetainsClickActionAndRange() {
        val parsed = LegadoPageHtmlSpannedParser.parse(
            "<button>打开目录@onclick:openToc()</button>", density = 1f,
        )
        val spans = parsed.getSpans(0, parsed.length, LegadoPageHtmlSpannedParser.ButtonSpan::class.java)
        assertEquals("打开目录", parsed.toString())
        assertEquals(1, spans.size)
        assertEquals("打开目录", spans.single().name)
        assertEquals("openToc()", spans.single().click)
        assertEquals(0, parsed.getSpanStart(spans.single()))
        assertEquals(parsed.length, parsed.getSpanEnd(spans.single()))
    }

    @Test
    fun horizontalRuleRetainsPlaceholderAndTrailingNewlineSpanRange() {
        val parsed = LegadoPageHtmlSpannedParser.parse("<hr>", density = 1f)
        val spans = parsed.getSpans(0, parsed.length, LegadoPageHtmlSpannedParser.HorizontalRuleSpan::class.java)
        assertTrue(parsed.startsWith(LegadoPageHtmlSpannedParser.HR_PLACE_CHAR))
        assertTrue(parsed.endsWith("\n"))
        assertEquals(1, spans.size)
        assertEquals(0, parsed.getSpanStart(spans.single()))
        assertEquals(parsed.length, parsed.getSpanEnd(spans.single()))
    }

    @Test
    fun simpleStyleSheetSelectorsAndInlineCssApplyWithoutChangingSourceAnchors() {
        val html = "<style>.notice { color: #ff0000; font-size: 24px; } p#headline { font-weight: bold; } div.article > p#headline { background-color: #00ff00; }</style>" +
            "<div class='article'><p id='headline' class='notice'>Hello</p></div><span style='text-decoration: underline; color: #0000ff'>World</span><script>window.foo = 1;</script>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val map = requireNotNull(parsed.sourceLayoutMap)
        val text = parsed.spanned.toString()
        val hello = text.indexOf("Hello")
        val world = text.indexOf("World")
        val red = parsed.spanned.getSpans(hello, hello + 5, android.text.style.ForegroundColorSpan::class.java)
        val size = parsed.spanned.getSpans(hello, hello + 5, android.text.style.AbsoluteSizeSpan::class.java)
        val bold = parsed.spanned.getSpans(hello, hello + 5, android.text.style.StyleSpan::class.java)
        val green = parsed.spanned.getSpans(hello, hello + 5, android.text.style.BackgroundColorSpan::class.java)
        val blue = parsed.spanned.getSpans(world, world + 5, android.text.style.ForegroundColorSpan::class.java)
        val underline = parsed.spanned.getSpans(world, world + 5, android.text.style.UnderlineSpan::class.java)
        assertTrue("Hello" in text && "World" in text)
        assertFalse(text.contains("window.foo"))
        assertTrue(red.any { it.foregroundColor == android.graphics.Color.RED })
        assertTrue(size.any { it.size == 24 })
        assertTrue(bold.any { it.style and android.graphics.Typeface.BOLD != 0 })
        assertTrue(green.any { it.backgroundColor == android.graphics.Color.GREEN })
        assertTrue(blue.any { it.foregroundColor == android.graphics.Color.BLUE })
        assertTrue(underline.isNotEmpty())
        assertEquals(hello, map.sourceToLayout(html.indexOf("Hello")))
        assertEquals(html.indexOf("Hello"), map.layoutToSource(hello))
        assertEquals(text.length, map.layoutLengthUtf16)
    }

    @Test
    fun buttonWithoutActionDelimiterRemainsPlainText() {
        val parsed = LegadoPageHtmlSpannedParser.parse("<button>普通文本</button>", density = 1f)
        assertEquals("普通文本", parsed.toString())
        assertEquals(
            0,
            parsed.getSpans(0, parsed.length, LegadoPageHtmlSpannedParser.ButtonSpan::class.java).size,
        )
    }
    @Test
    fun imageGetterAppliesCapturedAndPerUrlScaledDimensionsBeforeLayout() {
        val source = """cover.png,{"style":"TEXT","width":"50%"}"""
        val encodedSource = source.replace('"', "&quot;")
        val parsed = LegadoPageHtmlSpannedParser.parse(
            """<img src="$encodedSource">""",
            density = 1f,
            imageSizes = mapOf(source to LegadoPageImageSize(80, 40)),
            visibleWidthPx = 300,
        )
        val span = parsed.getSpans(0, parsed.length, android.text.style.ImageSpan::class.java).single()
        assertEquals(source, span.source)
        assertEquals(150, span.drawable.bounds.width())
        assertEquals(75, span.drawable.bounds.height())
    }

    @Test
    fun sourceMapTracksEntitiesGeneratedBreaksAndSupplementaryUnicodeInUtf16() {
        val html = "A &amp; B<br>C&#x1F600;"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val map = requireNotNull(parsed.sourceLayoutMap)
        val entityStart = html.indexOf("&amp;")
        val emojiStart = html.indexOf("&#x1F600;")
        val entityLayout = parsed.spanned.toString().indexOf('&')
        val emojiLayout = parsed.spanned.toString().indexOf("😀")

        assertEquals("A & B\nC😀", parsed.spanned.toString())
        assertEquals(entityLayout, map.sourceToLayout(entityStart))
        assertEquals(entityStart, map.layoutToSource(entityLayout))
        assertEquals(emojiLayout, map.sourceToLayout(emojiStart))
        assertEquals(emojiLayout, map.sourceToLayout(emojiStart + 4))
        assertEquals(emojiStart, map.layoutToSource(emojiLayout))
        assertEquals(parsed.spanned.length, map.layoutLengthUtf16)
    }

    @Test
    fun sourceMapReplacesImageTagAndMarksBreakAsSynthetic() {
        val html = "left<img src='cover.png'>right<br>end"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html, density = 1f, imageSizes = mapOf("cover.png" to LegadoPageImageSize(40, 30)),
        )
        val map = requireNotNull(parsed.sourceLayoutMap)
        val imageStart = html.indexOf("<img")
        val image = parsed.spanned.getSpans(0, parsed.spanned.length, ImageSpan::class.java).single()
        val imageLayout = parsed.spanned.getSpanStart(image)
        val breakLayout = parsed.spanned.toString().indexOf('\n')

        assertEquals(imageLayout, map.sourceToLayout(imageStart + 5))
        assertEquals(imageStart, map.layoutToSource(imageLayout))
        assertEquals("left\uFFFCright\nend", parsed.spanned.toString())
        assertEquals(imageLayout, map.sourceToLayout(imageStart))
        assertEquals(html.indexOf("end"), map.layoutToSource(breakLayout))
    }

}
