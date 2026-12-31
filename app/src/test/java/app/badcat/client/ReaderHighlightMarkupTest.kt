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
        val rule = HighlightRule(id = 42L, pattern = "secret").apply {
            applyStyle(HighlightStyle(fill = 0xFFFFCC00.toInt(), bold = true))
        }
        val markup = ReaderHighlightMarkup.build("Chapter", "A secret & <word>", listOf(rule))
        assertTrue(markup.completed)
        assertTrue(markup.hasHighlights)
        assertEquals(10, markup.highlightRanges.single().startUtf16)
        assertEquals(16, markup.highlightRanges.single().endUtf16)
        assertEquals(42L, markup.highlightRanges.single().ruleId)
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
    fun fontSizeAndLetterSpacingHighlightsUseMeasuredNativePath() {
        val fontRule = HighlightRule(pattern = "secret").apply { applyStyle(HighlightStyle(fontSize = 22f)) }
        assertTrue(ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(fontRule)).hasNativeCompatibleHighlights)

        val spacingRule = HighlightRule(pattern = "secret").apply { applyStyle(HighlightStyle(letterSpacing = 0.1f)) }
        assertTrue(ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(spacingRule)).hasNativeCompatibleHighlights)

        val customMetricRule = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(fontSize = 22f, fontPath = "reader-fonts/custom.ttf"))
        }
        assertTrue(ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(customMetricRule)).hasNativeCompatibleHighlights)
    }

    @Test
    fun metricPillAndOverlappingMetricPillUseMeasuredNativePath() {
        val metricRule = HighlightRule(pattern = "secret").apply { applyStyle(HighlightStyle(fontSize = 22f)) }
        val pillRule = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(fill = 0xFFFF0000.toInt(), fillShape = HighlightStyle.FillShape.PILL))
        }
        val combined = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(fontSize = 22f, fill = 0xFFFF0000.toInt(), fillShape = HighlightStyle.FillShape.PILL))
        }
        assertTrue(ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(combined)).hasNativeCompatibleHighlights)
        assertTrue(ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(metricRule, pillRule)).hasNativeCompatibleHighlights)
        val separatePillRule = HighlightRule(pattern = "body").apply {
            applyStyle(HighlightStyle(fill = 0xFFFF0000.toInt(), fillShape = HighlightStyle.FillShape.PILL))
        }
        assertTrue(ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(metricRule, separatePillRule)).hasNativeCompatibleHighlights)
    }

    @Test
    fun explicitHorizontalPaddingCanUseNativeMeasuredRenderer() {
        val overlay = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(horizontalPadding = 6f, reserveTextSpace = false))
        }
        val reserved = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(horizontalPadding = 6f, reserveTextSpace = true))
        }
        assertTrue(ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(overlay)).hasNativeCompatibleHighlights)
        assertTrue(ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(reserved)).hasNativeCompatibleHighlights)
    }

    @Test
    fun horizontalPaddingKeepsVisualBoundsWithoutReservingInlineAdvance() {
        val reserved = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(
                fill = 0xFFFF0000.toInt(),
                horizontalPadding = 6f,
                reserveTextSpace = true,
            ))
        }
        val reservedMarkup = ReaderHighlightMarkup.build(
            "Chapter", "A secret body", listOf(reserved),
        )
        assertTrue(reservedMarkup.bodyHtml.contains("padding-inline:6.0px"))
        assertTrue(reservedMarkup.bodyHtml.contains("box-decoration-break:clone"))
        assertFalse(reservedMarkup.bodyHtml.contains("margin-inline:-6.0px"))

        val reservedWithoutFill = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(
                textColor = 0xFF123456.toInt(),
                horizontalPadding = 6f,
                reserveTextSpace = true,
            ))
        }
        val reservedWithoutFillMarkup = ReaderHighlightMarkup.build(
            "Chapter", "A secret body", listOf(reservedWithoutFill),
        )
        assertTrue(reservedWithoutFillMarkup.bodyHtml.contains("padding-inline:6.0px"))
        assertFalse(reservedWithoutFillMarkup.bodyHtml.contains("margin-inline:-6.0px"))

        val overlayWithoutFill = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(
                textColor = 0xFF123456.toInt(),
                horizontalPadding = 6f,
                reserveTextSpace = false,
            ))
        }
        val overlayMarkup = ReaderHighlightMarkup.build(
            "Chapter", "A secret body", listOf(overlayWithoutFill),
        )
        assertTrue(overlayMarkup.bodyHtml.contains("padding-inline:6.0px"))
        assertTrue(overlayMarkup.bodyHtml.contains("margin-inline:-6.0px"))
        assertTrue(overlayMarkup.bodyHtml.contains("box-decoration-break:clone"))
        assertTrue(overlayMarkup.bodyHtml.contains("color:rgba("))

        val filledOverlay = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(
                fill = 0xFFFF0000.toInt(),
                horizontalPadding = 6f,
                reserveTextSpace = false,
            ))
        }
        val filledOverlayMarkup = ReaderHighlightMarkup.build(
            "Chapter", "A secret body", listOf(filledOverlay),
        )
        assertTrue(filledOverlayMarkup.bodyHtml.contains("background-color:rgba("))
        assertTrue(filledOverlayMarkup.bodyHtml.contains("padding-inline:6.0px"))
        assertTrue(filledOverlayMarkup.bodyHtml.contains("margin-inline:-6.0px"))
    }

    @Test
    fun pillOverlayPaddingPreservesPinnedAutomaticLayoutAdvance() {
        val pillWithoutExplicitPadding = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(
                fill = 0xFFFF0000.toInt(),
                fillShape = HighlightStyle.FillShape.PILL,
                reserveTextSpace = false,
            ))
        }
        val automaticMarkup = ReaderHighlightMarkup.build(
            "Chapter", "A secret body", listOf(pillWithoutExplicitPadding),
        )
        assertTrue(automaticMarkup.bodyHtml.contains("border-radius:999px"))
        assertTrue(automaticMarkup.bodyHtml.contains("padding-inline:calc(0.53em + 2.0px)"))
        assertTrue(automaticMarkup.bodyHtml.contains("margin-inline:calc(-0.53em - 2.0px)"))

        val pillWithExplicitOverlayPadding = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(
                fill = 0xFFFF0000.toInt(),
                fillShape = HighlightStyle.FillShape.PILL,
                horizontalPadding = 6f,
                reserveTextSpace = false,
            ))
        }
        val explicitOverlayMarkup = ReaderHighlightMarkup.build(
            "Chapter", "A secret body", listOf(pillWithExplicitOverlayPadding),
        )
        assertTrue(explicitOverlayMarkup.bodyHtml.contains("padding-inline:6.0px"))
        assertTrue(explicitOverlayMarkup.bodyHtml.contains("margin-inline:-6.0px"))

        val reservedPill = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(
                fill = 0xFFFF0000.toInt(),
                fillShape = HighlightStyle.FillShape.PILL,
                horizontalPadding = 6f,
                reserveTextSpace = true,
            ))
        }
        val reservedMarkup = ReaderHighlightMarkup.build(
            "Chapter", "A secret body", listOf(reservedPill),
        )
        assertTrue(reservedMarkup.bodyHtml.contains("padding-inline:6.0px"))
        assertFalse(reservedMarkup.bodyHtml.contains("margin-inline:"))
    }

    @Test
    fun overlappingMetricAndCustomFontRemainNativeMeasured() {
        val metricRule = HighlightRule(pattern = "secret").apply { applyStyle(HighlightStyle(fontSize = 22f)) }
        val fontRule = HighlightRule(pattern = "secret").apply { applyStyle(HighlightStyle(fontPath = "reader-fonts/custom.ttf")) }
        assertTrue(ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(metricRule, fontRule)).hasNativeCompatibleHighlights)
    }

    @Test
    fun pillFillUsesNativeRoundedCapGeometry() {
        val rule = HighlightRule(pattern = "secret").apply {
            applyStyle(HighlightStyle(fill = 0xFFFF0000.toInt(), fillShape = HighlightStyle.FillShape.PILL))
        }
        val markup = ReaderHighlightMarkup.build("Chapter", "A secret body", listOf(rule))
        assertTrue(markup.hasHighlights)
        assertTrue(markup.hasNativeCompatibleHighlights)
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

    @Test
    fun selectedTextHighlightUsesExactBodyUtf16RangeForWebViewAndCanvas() {
        val style = HighlightStyle(
            fill = 0x66FFEB3B,
            fillShape = HighlightStyle.FillShape.MARKER,
        )
        val markup = ReaderHighlightMarkup.build(
            chapterTitle = "Chapter",
            bodyText = "a secret body",
            rules = emptyList(),
            selectionHighlights = listOf(
                ReaderHighlightMarkup.SelectionRange(2, 8, style),
            ),
        )
        assertTrue(markup.bodyHtml.contains("background-image:linear-gradient"))
        assertEquals(1, markup.highlightRanges.size)
        assertEquals(10, markup.highlightRanges.single().startUtf16)
        assertEquals(16, markup.highlightRanges.single().endUtf16)
        assertEquals(style, markup.highlightRanges.single().style)
        assertTrue(markup.highlightRanges.single().isSelection)
    }

    @Test
    fun selectedTextHighlightComposesFillTextAndDecorationChannels() {
        val style = HighlightStyle(
            fill = 0x66FFEB3B,
            fillShape = HighlightStyle.FillShape.MARKER,
            textColor = 0xFF1976D2.toInt(),
            bold = true,
            italic = true,
            underline = HighlightStyle.Underline(),
            strike = HighlightStyle.Deco(),
            box = HighlightStyle.Deco(),
            emphasis = HighlightStyle.Deco(),
        )
        val markup = ReaderHighlightMarkup.build(
            chapterTitle = "Chapter",
            bodyText = "styled text",
            rules = emptyList(),
            selectionHighlights = listOf(ReaderHighlightMarkup.SelectionRange(0, 6, style)),
        )
        val html = markup.bodyHtml
        assertTrue(html.contains("font-weight:700"))
        assertTrue(html.contains("font-style:italic"))
        assertTrue(html.contains("text-decoration-line:underline"))
        assertTrue(html.contains("line-through"))
        assertTrue(html.contains("outline:1px solid"))
        assertTrue(html.contains("emphasis"))
        assertEquals(style, markup.highlightRanges.single().style)
    }

    @Test
    fun selectionHighlightNoteDoesNotChangeRendererRangeOrStyle() {
        val style = HighlightStyle(fill = 0x66FFEB3B)
        val range = ReaderHighlightMarkup.SelectionRange(1, 4, style, "important note")
        assertEquals("important note", range.note)
        val markup = ReaderHighlightMarkup.build(
            chapterTitle = "Chapter",
            bodyText = "some body",
            rules = emptyList(),
            selectionHighlights = listOf(range),
        )
        assertEquals(1, markup.highlightRanges.size)
        assertEquals(9, markup.highlightRanges.single().startUtf16)
        assertEquals(12, markup.highlightRanges.single().endUtf16)
        assertEquals(style, markup.highlightRanges.single().style)
    }

    @Test
    fun untrustedChapterMarkupCannotCreateExecutableElementsInTheLegacyDocument() {
        val hostile = """<script>window.readerSecret='stolen'</script><img src=x onerror="steal()"><a href="javascript:steal()">run</a>"""
        val markup = ReaderHighlightMarkup.build(hostile, hostile, emptyList())

        assertTrue(markup.titleHtml.contains("&lt;script&gt;"))
        assertTrue(markup.bodyHtml.contains("&lt;script&gt;"))
        assertTrue(markup.bodyHtml.contains("&lt;img"))
        assertFalse(markup.titleHtml.contains("<script", ignoreCase = true))
        assertFalse(markup.bodyHtml.contains("<script", ignoreCase = true))
        assertFalse(markup.bodyHtml.contains("<img", ignoreCase = true))
        assertFalse(markup.bodyHtml.contains("<a ", ignoreCase = true))
    }
}
