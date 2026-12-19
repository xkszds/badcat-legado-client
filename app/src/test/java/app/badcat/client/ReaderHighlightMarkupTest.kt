package app.badcat.client

import io.legado.app.data.entities.HighlightRule
import io.legado.app.help.HighlightStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderHighlightMarkupTest {
    @Test
    fun bodyMatchesAreEscapedAndStyled() {
        val rule = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(fill = 0xFFFFCC00.toInt(), bold = true))
        }
        val markup = ReaderHighlightMarkup.build("Chapter", "A secret & <word>", listOf(rule))
        assertTrue(markup.completed)
        assertTrue(markup.hasHighlights)
        assertEquals(10, markup.highlightRanges.single().startUtf16)
        assertEquals(16, markup.highlightRanges.single().endUtf16)
        assertTrue(markup.hasNativeCompatibleHighlights)
        assertTrue(markup.bodyHtml.contains("<span style=\"background-color:rgba("))
        assertTrue(markup.bodyHtml.contains("font-weight:700"))
        assertTrue(markup.bodyHtml.contains("secret</span>"))
        assertTrue(markup.bodyHtml.contains("&amp; &lt;word&gt;"))
    }

    @Test
    fun compatibleCustomFontHighlightUsesNativeFontProviderPath() {
        val rule = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(fontPath = "reader-fonts/custom.ttf", underline = HighlightStyle.Underline()))
        }
        val markup = ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(rule))
        assertTrue(markup.hasHighlights)
        assertTrue(markup.hasNativeCompatibleHighlights)
    }

    @Test
    fun metricChangingHighlightStyleRequiresWebViewFallback() {
        val rule = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(fontSize = 22f))
        }
        val markup = ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(rule))
        assertTrue(markup.hasHighlights)
        assertFalse(markup.hasNativeCompatibleHighlights)
    }

    @Test
    fun pillFillUsesWebViewUntilExactCapGeometryIsPorted() {
        val rule = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(fill = 0xFFFF0000.toInt(), fillShape = HighlightStyle.FillShape.PILL))
        }
        val markup = ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(rule))
        assertTrue(markup.hasHighlights)
        assertFalse(markup.hasNativeCompatibleHighlights)
    }

    @Test
    fun titleOnlyRuleDoesNotMarkBody() {
        val rule = HighlightRule(pattern = "Chapter").apply {
            applyToTitle = true
            applyToBody = false
            applyStyle(HighlightStyle(textColor = 0xFF123456.toInt()))
        }
        val markup = ReaderHighlightMarkup.build("Chapter 1", "Chapter body", listOf(rule))
        assertTrue(markup.titleHtml.contains("<span style=\"color:rgba("))
        assertFalse(markup.bodyHtml.contains("<span"))
        assertTrue(markup.hasHighlights)
    }

    @Test
    fun cancellationDiscardsPartialMatches() {
        val rule = HighlightRule(pattern = "x").apply {
            applyStyle(HighlightStyle(fill = 0xFFFF0000.toInt()))
        }
        val markup = ReaderHighlightMarkup.build("Chapter", "x".repeat(100), listOf(rule)) { false }
        assertFalse(markup.completed)
        assertFalse(markup.bodyHtml.contains("<span"))
        assertFalse(markup.hasHighlights)
    }
    @Test
    fun paragraphMarkupExposesStableUtf16OffsetsForReadAloudProgress() {
        val markup = ReaderHighlightMarkup.build("Chapter", "A😀\n\nB", emptyList())
        assertFalse(markup.hasHighlights)

        assertTrue(markup.bodyHtml.contains("data-read-aloud-start=\"0\" data-read-aloud-end=\"3\""))
        assertTrue(markup.bodyHtml.contains("data-read-aloud-start=\"5\" data-read-aloud-end=\"6\""))
    }

}
