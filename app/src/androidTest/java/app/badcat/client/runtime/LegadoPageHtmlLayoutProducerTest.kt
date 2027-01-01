package app.badcat.client.runtime

import android.text.TextPaint
import android.text.StaticLayout
import android.text.Layout
import io.legado.app.help.HighlightStyle
import android.os.LocaleList
import android.os.Build
import org.junit.Assert.assertFalse
import android.text.SpannableString
import android.text.Spanned
import android.text.style.MetricAffectingSpan
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageHtmlLayoutProducerTest {
    private class MismatchedMetricSpan : MetricAffectingSpan() {
        override fun updateMeasureState(paint: TextPaint) { paint.textScaleX = 1.1f }
        override fun updateDrawState(paint: TextPaint) { paint.textScaleX = 1.3f }
    }

    private class MismatchedWordSpacingSpan : MetricAffectingSpan() {
        override fun updateMeasureState(paint: TextPaint) { paint.wordSpacing = 2f }
        override fun updateDrawState(paint: TextPaint) { paint.wordSpacing = 3f }
    }

    private class ExtendedMetricSpan : MetricAffectingSpan() {
        override fun updateMeasureState(paint: TextPaint) {
            paint.textScaleX = 1.25f
            paint.textSkewX = -0.12f
            paint.letterSpacing = 0.08f
            if (Build.VERSION.SDK_INT >= 26) paint.wordSpacing = 2.75f
            paint.isFakeBoldText = true
            paint.fontFeatureSettings = "kern"
            paint.fontVariationSettings = "'wght' 650"
            paint.textLocales = LocaleList.forLanguageTags("ja")
        }
        override fun updateDrawState(paint: TextPaint) = updateMeasureState(paint)
    }
    @Test
    fun measuresStyledTextLinksButtonsAndHorizontalRulesAsTypedColumns() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = "<b>Bold</b> <a href='https://example.test'>link</a><button>Open@onclick:open()</button><hr>",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 12,
            paragraphNumber = 3,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
        )

        assertTrue(result.isComplete)
        assertEquals(
            12 + result.measuredLines.sumOf { it.text.length } + 1,
            result.nextLayoutPositionUtf16,
        )
        val columns = result.measuredLines.flatMap { it.columns }
        assertTrue(columns.filterIsInstance<LegadoPageHtmlColumn>().any { it.text == "B" })
        val linkedColumns = columns.filterIsInstance<LegadoPageHtmlColumn>()
            .filter { it.linkUrl == "https://example.test" }
        assertTrue(linkedColumns.isNotEmpty())
        assertTrue(linkedColumns.all {
            it.linkSpanStartUtf16 != null && it.linkSpanEndUtf16 != null
        })
        assertTrue(columns.filterIsInstance<LegadoPageButtonColumn>()
            .any { it.action == "open()" && it.label.isNotBlank() })
        assertTrue(columns.filterIsInstance<LegadoPageHtmlColumn>()
            .any { it.isHorizontalRule })
    }
    @Test
    fun buttonReplacementSpanProducesOneCanvasActionColumnForTheWholeLabel() {
        val label = "打开阅读目录"
        val chapterStart = 73
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = "<button>${label}@onclick:openToc()</button>",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = chapterStart,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )

        assertTrue(result.isComplete)
        val buttons = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageButtonColumn>()
        assertEquals(1, buttons.size)
        assertEquals(label, buttons.single().label)
        assertEquals("openToc()", buttons.single().action)
        assertEquals(chapterStart, buttons.single().chapterStart)
        assertTrue(buttons.single().endPx > buttons.single().startPx)
        assertEquals(chapterStart + label.length, result.nextLayoutPositionUtf16)
        assertEquals(label, result.measuredLines.joinToString("") { it.text })
    }

    @Test
    fun zeroAdvanceCombiningMarkStaysInItsBaseGlyphCanvasColumn() {
        val html = "e\u0301"
        val paint = TextPaint().apply { textSize = 24f }
        val advances = FloatArray(html.length)
        paint.getTextWidths(html, 0, html.length, advances)
        assertEquals(0f, advances[1], 0.001f)

        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = paint,
            chapterStartUtf16 = 41,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 240,
        )
        val columns = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
        assertTrue(result.isComplete)
        assertEquals(1, columns.size)
        assertEquals(html, columns.single().text)
        assertEquals(41, columns.single().chapterStart)
        assertEquals(43, columns.single().chapterEnd)
        assertEquals(43, result.nextLayoutPositionUtf16)
    }

    @Test
    fun customMetricAffectingSpanPaintStateSurvivesIntoCanvasColumns() {
        val html = "<span>Wide</span>"
        val paint = TextPaint().apply { textSize = 20f }
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, 1f, emptyMap(), 300)
        val styled = SpannableString(parsed.spanned)
        val start = styled.toString().indexOf("Wide")
        styled.setSpan(ExtendedMetricSpan(), start, start + 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = paint,
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
            parsedOverride = parsed.copy(spanned = styled),
        )
        assertTrue(result.isComplete)
        val wide = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().first { it.text == "W" }
        assertEquals(1.25f, wide.textScaleX, 0.001f)
        assertEquals(-0.12f, wide.textSkewX, 0.001f)
        assertEquals(0.08f, wide.letterSpacing, 0.001f)
        if (Build.VERSION.SDK_INT >= 26) assertEquals(2.75f, wide.wordSpacingPx, 0.001f)
        assertTrue(wide.isFakeBoldText)
        assertEquals("kern", wide.fontFeatureSettings)
        assertEquals("'wght' 650", wide.fontVariationSettings)
        assertEquals("ja", wide.textLocales?.toLanguageTags())
    }

    @Test
    fun paragraphEdgeInsetIsAppliedBeforeStaticLayoutWithoutChangingUtf16Offsets() {
        val html = "A paragraph whose wrapping must respect highlight clearance"
        val paint = TextPaint().apply { textSize = 20f }
        val base = LegadoPageHtmlLayoutProducer.produce(
            html, paint, 31, 4, 0f, 90, null, emptyMap(), 90,
        )
        val spaced = LegadoPageHtmlLayoutProducer.produce(
            html, paint, 31, 4, 0f, 90, null, emptyMap(), 90,
            paragraphEdges = listOf(
                LegadoPageHighlightSpacing.ParagraphEdge(
                    startUtf16 = 31,
                    endUtf16 = 31 + html.length,
                    paddingPx = 8f,
                    explicit = false,
                ),
            ),
        )
        val baseFirst = base.measuredLines.first().columns.filterIsInstance<LegadoPageHtmlColumn>().first()
        val spacedFirst = spaced.measuredLines.first().columns.filterIsInstance<LegadoPageHtmlColumn>().first()
        assertTrue(base.isComplete && spaced.isComplete)
        assertEquals(16f, spacedFirst.startPx - baseFirst.startPx, 1f)
        assertEquals(base.nextLayoutPositionUtf16, spaced.nextLayoutPositionUtf16)
        assertEquals(base.sourceLayoutMap?.layoutLengthUtf16, spaced.sourceLayoutMap?.layoutLengthUtf16)
        assertTrue(spaced.measuredLines.size >= base.measuredLines.size)
    }

    @Test
    fun htmlParagraphsAdvanceParagraphIdentityAtActualNewlines() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            "<p>first paragraph</p><p>second paragraph</p>",
            TextPaint().apply { textSize = 20f },
            0, 7, 0f, 300, null, emptyMap(), 300,
        )
        val first = result.measuredLines.first { it.text.contains("first") }
        val second = result.measuredLines.first { it.text.contains("second") }
        assertTrue(result.isComplete)
        assertTrue(second.paragraphNumber > first.paragraphNumber)
    }

    @Test
    fun reservedHorizontalPaddingUsesBreakableHtmlGlyphSpansAndPreservesSourceOffsets() {
        val html = "ABCD"
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val style = HighlightStyle(horizontalPadding = 6f, reserveTextSpace = true)
        val edge = LegadoPageHighlightSpacing.ParagraphEdge(
            startUtf16 = 11, endUtf16 = 13, paddingPx = 9f, explicit = true,
        )
        val base = LegadoPageHtmlLayoutProducer.produce(
            html, paint, 10, 1, 0f, 300, null, emptyMap(), 300,
            paragraphEdges = listOf(edge),
        )
        val spaced = LegadoPageHtmlLayoutProducer.produce(
            html, paint, 10, 1, 0f, 300, null, emptyMap(), 300,
            paragraphEdges = listOf(edge),
            highlightRanges = listOf(LegadoPageHighlightRange(11, 13, style)),
        )
        val baseColumns = base.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        val spacedColumns = spaced.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        val baseB = baseColumns.single { it.chapterStart == 11 }
        val spacedB = spacedColumns.single { it.chapterStart == 11 }
        val baseD = baseColumns.single { it.chapterStart == 13 }
        val spacedD = spacedColumns.single { it.chapterStart == 13 }
        assertTrue(base.isComplete && spaced.isComplete)
        assertEquals(baseB.startPx + 8f, spacedB.startPx, 1f)
        assertEquals(baseD.startPx + 16f, spacedD.startPx, 1f)
        assertEquals(base.nextLayoutPositionUtf16, spaced.nextLayoutPositionUtf16)
        assertEquals(base.sourceLayoutMap?.layoutLengthUtf16, spaced.sourceLayoutMap?.layoutLengthUtf16)
    }

    @Test
    fun fontSizeHighlightReflowsHtmlStaticLayoutWithoutChangingUtf16Offsets() {
        val html = "MMMMMMMM"
        val paint = TextPaint().apply { textSize = 16f; density = 1f }
        val base = LegadoPageHtmlLayoutProducer.produce(
            html, paint, 0, 1, 0f, 140, null, emptyMap(), 140,
        )
        val styled = LegadoPageHtmlLayoutProducer.produce(
            html, paint, 0, 1, 0f, 140, null, emptyMap(), 140,
            highlightRanges = listOf(
                LegadoPageHighlightRange(0, html.length, HighlightStyle(fontSize = 32f)),
            ),
        )
        val firstColumn = styled.measuredLines.first().columns.filterIsInstance<LegadoPageHtmlColumn>().first()
        assertTrue(base.isComplete && styled.isComplete)
        assertTrue(styled.measuredLines.size > base.measuredLines.size)
        assertEquals(16f, firstColumn.textSizePx, 0.01f)
        assertEquals(base.nextLayoutPositionUtf16, styled.nextLayoutPositionUtf16)
        assertEquals(base.sourceLayoutMap?.layoutLengthUtf16, styled.sourceLayoutMap?.layoutLengthUtf16)
    }

    @Test
    fun metricSpanWithDifferentMeasureAndDrawStateFailsClosed() {
        val html = "Mismatched"
        val paint = TextPaint().apply { textSize = 20f }
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, 1f, emptyMap(), 300)
        val styled = SpannableString(parsed.spanned)
        styled.setSpan(MismatchedMetricSpan(), 0, styled.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = paint,
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
            parsedOverride = parsed.copy(spanned = styled),
        )
        assertFalse(result.isComplete)
        assertEquals("html-metric-span-measure-draw-mismatch", result.unsupportedReason)
    }


    @Test
    fun wordSpacingMeasureDrawMismatchFailsClosedOnApi26Plus() {
        if (Build.VERSION.SDK_INT < 26) return
        val html = "Word spacing"
        val paint = TextPaint().apply { textSize = 20f }
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, 1f, emptyMap(), 300)
        val styled = SpannableString(parsed.spanned)
        styled.setSpan(
            MismatchedWordSpacingSpan(), 0, styled.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = paint,
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
            parsedOverride = parsed.copy(spanned = styled),
        )
        assertFalse(result.isComplete)
        assertEquals("html-metric-span-measure-draw-mismatch", result.unsupportedReason)
    }

    @Test
    fun userProfileBlockInsetsChangeNativeColumnAndMeasuredLineGeometry() {
        val html = "<p>Inset geometry</p>"
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val base = LegadoPageHtmlLayoutProducer.produce(html, paint, 0, 1, 0f, 300, null, emptyMap(), 300)
        val inset = LegadoPageHtmlLayoutProducer.produce(
            html, paint, 0, 1, 0f, 300, null, emptyMap(), 300,
            additionalCss = "p { margin-left: 12px; padding-left: 4px; margin-top: 6px; padding-bottom: 8px; }",
        )
        val baseColumn = base.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>().first()
        val insetColumn = inset.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>().first()
        assertTrue(base.isComplete && inset.isComplete)
        assertEquals(16f, insetColumn.startPx - baseColumn.startPx, 1f)
        assertTrue(inset.nextTopPx > base.nextTopPx)
        assertEquals(base.nextLayoutPositionUtf16, inset.nextLayoutPositionUtf16)
        assertEquals(base.sourceLayoutMap?.layoutLengthUtf16, inset.sourceLayoutMap?.layoutLengthUtf16)
    }

    @Test
    fun htmlWithInlineOrLinkedCssFailsClosedAsUnsupportedNativeLayout() {
        val inputs = listOf(
            "<p style='margin-left:12px;color:red'>styled</p>",
            "<div class='poem'>line one</div>",
            "<link rel='stylesheet' href='reader.css'><p>styled</p>",
        )
        inputs.forEach { html ->
            val result = LegadoPageHtmlLayoutProducer.produce(
                html = html,
                paint = TextPaint().apply { textSize = 20f },
                chapterStartUtf16 = 0,
                paragraphNumber = 1,
                topPx = 0f,
                lineWidthPx = 300,
                imageStyle = null,
                imageSizes = emptyMap(),
                visibleWidthPx = 300,
            )
            assertFalse("HTML CSS must not be silently dropped by the native parser: $html", result.isComplete)
        }
    }

    @Test
    fun bulletAndQuoteSpansProduceNativeParagraphDecorations() {
        val cases = listOf(
            "<ul><li>bullet item</li></ul>" to LegadoPageParagraphDecoration.Kind.BULLET,
            "<blockquote>quoted paragraph</blockquote>" to LegadoPageParagraphDecoration.Kind.QUOTE,
        )
        cases.forEach { (html, expectedKind) ->
            val result = LegadoPageHtmlLayoutProducer.produce(
                html = html,
                paint = TextPaint().apply { textSize = 20f },
                chapterStartUtf16 = 0,
                paragraphNumber = 1,
                topPx = 0f,
                lineWidthPx = 300,
                imageStyle = null,
                imageSizes = emptyMap(),
                visibleWidthPx = 300,
            )
            assertTrue("Supported paragraph span should publish native lines: $html (${result.unsupportedReason})", result.isComplete)
            assertTrue(result.measuredLines.flatMap { it.paragraphDecorations }.any { it.kind == expectedKind })
        }
    }

    @Test
    fun mathMlSuperscriptAndSubscriptReachMeasuredCanvasBaselineShift() {
        val html = """<math><msup><mi>x</mi><mn>2</mn></msup><mo>+</mo><msub><mi>a</mi><mi>i</mi></msub><mover><mo>∑</mo><mi>n</mi></mover><munder><mo>∑</mo><mi>j</mi></munder></math>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertTrue(columns.any { it.text == "2" && it.baselineShiftPx < 0f })
        assertTrue(columns.any { it.text == "i" && it.baselineShiftPx > 0f })
        assertTrue(columns.any { it.text == "x" && it.baselineShiftPx == 0f })
        assertTrue(columns.any { it.text == "a" && it.baselineShiftPx == 0f })
        assertTrue(columns.any { it.text == "n" && it.baselineShiftPx < 0f })
        assertTrue(columns.any { it.text == "j" && it.baselineShiftPx > 0f })
        assertTrue(columns.any { it.text == "∑" && it.baselineShiftPx == 0f })
    }

    @Test
    fun mathMlGroupedScriptBaseKeepsOnlyTheScriptTokenOnShiftedBaseline() {
        val html = """<math><msup><mrow><mi>x</mi><mo>+</mo><mi>y</mi></mrow><mn>2</mn></msup><msub><mrow><mi>a</mi><mo>+</mo><mi>b</mi></mrow><mi>i</mi></msub></math>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue("Grouped script base should remain native: ${result.unsupportedReason}", result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertTrue(columns.any { it.text.contains("(x+y)") && it.baselineShiftPx == 0f })
        assertTrue(columns.any { it.text == "2" && it.baselineShiftPx < 0f })
        assertTrue(columns.any { it.text.contains("(a+b)") && it.baselineShiftPx == 0f })
        assertTrue(columns.any { it.text == "i" && it.baselineShiftPx > 0f })
    }

    @Test
    fun mathMlFractionAndSquareRootGlyphsReachMeasuredHtmlColumns() {
        val html = """<math><mfrac><mrow><mi>a</mi><mo>+</mo><mi>b</mi></mrow><mrow><mi>c</mi></mrow></mfrac><msqrt><mrow><mi>x</mi><mn>2</mn></mrow></msqrt></math>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        val measuredText = columns.joinToString("") { it.text }
        assertTrue(measuredText.contains("(a+b)⁄(c)"))
        assertTrue(measuredText.contains("√(x2)"))
        assertTrue(columns.any { it.text == "⁄" })
        assertTrue(columns.any { it.text == "√" })
        assertTrue(columns.any { it.text == "a" })
        assertTrue(columns.any { it.text == "b" })
        assertTrue(columns.any { it.text == "x" })
        assertTrue(columns.any { it.text == "+" })
        assertTrue(columns.any { it.text == "c" })
        assertTrue(columns.any { it.text == "2" })
    }

    @Test
    fun mathMlMspaceWidthIsMeasuredAsAnInvisibleCanvasColumn() {
        val html = """<math><mspace width="0.5em"/></math>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue("mspace should remain native: ${result.unsupportedReason}", result.isComplete)
        val space = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .single { it.text == "\u200B" }
        assertTrue(space.endPx - space.startPx in 11f..13f)
        val explicitHtml = """<math><mi>a</mi><mspace width="0.5em"></mspace><mi>b</mi></math>"""
        val explicitResult = LegadoPageHtmlLayoutProducer.produce(
            html = explicitHtml,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue("explicit mspace should remain native: ${explicitResult.unsupportedReason}", explicitResult.isComplete)
        assertTrue(explicitResult.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().any { it.text == "\u200B" && it.endPx - it.startPx in 11f..13f })
    }

    @Test
    fun mathMlMspaceHeightAndDepthExpandMeasuredCanvasLineMetrics() {
        val baseline = LegadoPageHtmlLayoutProducer.produce(
            html = """<math><mi>x</mi></math>""", paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 320,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 320,
        )
        val expanded = LegadoPageHtmlLayoutProducer.produce(
            html = """<math><mi>x</mi><mspace width="0.5em" height="2em" depth="0.5em"/></math>""",
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 320,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 320,
        )
        assertTrue("vertical mspace should remain native: ${expanded.unsupportedReason}", expanded.isComplete)
        val baselineHeight = baseline.measuredLines.single().lineBottomPx - baseline.measuredLines.single().lineTopPx
        val expandedHeight = expanded.measuredLines.single().lineBottomPx - expanded.measuredLines.single().lineTopPx
        assertTrue(expandedHeight >= baselineHeight + 24f)
        val space = expanded.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>().single { it.text == "\u200B" }
        assertTrue(space.endPx - space.startPx in 11f..13f)

        val compact = LegadoPageHtmlLayoutProducer.produce(
            html = "<math><mi>x</mi><mspace height=\"0.25em\" depth=\"0.25em\"/></math>",
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 320,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 320,
        )
        assertTrue("compact vertical mspace should remain native: " + compact.unsupportedReason, compact.isComplete)
        val compactHeight = compact.measuredLines.single().lineBottomPx - compact.measuredLines.single().lineTopPx
        assertTrue("mspace must not shrink the surrounding text line", compactHeight >= baselineHeight)

        val exPaint = TextPaint().apply { textSize = 24f }
        val exBounds = android.graphics.Rect()
        exPaint.getTextBounds("x", 0, 1, exBounds)
        val xHeight = exBounds.height().toFloat().takeIf { it > 0f } ?: exPaint.textSize * 0.5f
        val exResult = LegadoPageHtmlLayoutProducer.produce(
            html = """<math><mi>x</mi><mspace width="0.5ex" height="3ex" depth="2ex"/></math>""",
            paint = exPaint,
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 320,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 320,
        )
        assertTrue("ex mspace should remain native: " + exResult.unsupportedReason, exResult.isComplete)
        val exColumn = exResult.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().single { it.text == "\u200B" }
        assertTrue("ex width should use the active font x-height", kotlin.math.abs((exColumn.endPx - exColumn.startPx) - Math.round(xHeight * 0.5f)) <= 1f)
        val exHeight = exResult.measuredLines.single().lineBottomPx - exResult.measuredLines.single().lineTopPx
        assertTrue("ex height/depth must expand measured Canvas line geometry", exHeight > baselineHeight)
    }

    @Test
    fun mathMlMphantomUsesTransparentMeasuredHtmlColumnsWithoutRemovingTextMetrics() {
        val html = """<math><mphantom><mrow><mi>x</mi><mo>+</mo><mi>y</mi></mrow></mphantom><mo>+</mo><mi>z</mi></math>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue("mphantom should remain native: ${result.unsupportedReason}", result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertTrue(columns.any { it.text.contains("x+y") && it.textColor == android.graphics.Color.TRANSPARENT && !it.isUnderline && !it.isStrikeThrough && it.linkUrl == null })
        assertTrue(columns.any { it.text.contains("z") && it.textColor != android.graphics.Color.TRANSPARENT })
    }

    @Test
    fun mathMlMfencedDefaultOperandsReachMeasuredCanvasColumns() {
        val html = """<math><mfenced><mi>a</mi> <mi>b</mi> <mi>c</mi></mfenced></math>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue(result.isComplete)
        val measuredText = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .joinToString("") { it.text }
        assertTrue(measuredText.contains("(a, b, c)"))
    }

    @Test
    fun mathMlMfencedCompositeOperandsReachMeasuredCanvasColumns() {
        val html = """<math><mfenced><mrow><mi>a</mi><mo>+</mo><mi>b</mi></mrow><mfrac><mi>c</mi><mi>d</mi></mfrac></mfenced></math>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue("Composite mfenced operands should remain native: ${result.unsupportedReason}", result.isComplete)
        val measuredText = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .joinToString("") { it.text }
        assertTrue(measuredText.contains("(a+b,c⁄d)"))
    }

    @Test
    fun nestedMathMlFractionReachesMeasuredCanvasColumnsWithGrouping() {
        val html = """<math><mfrac><mrow><mi>a</mi><mfrac><mi>b</mi><mi>c</mi></mfrac></mrow><mi>d</mi></mfrac></math>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue(result.isComplete)
        val measuredText = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .joinToString("") { it.text }
        assertTrue(measuredText.contains("(a(b⁄c))⁄d"))
    }

    @Test
    fun indexedMathMlRootNotationReachesMeasuredCanvasTextColumns() {
        val html = """<math><mroot><mrow><mi>x</mi><mo>+</mo><mi>y</mi></mrow><mn>3</mn></mroot></math>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 24f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 320,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 320,
        )
        assertTrue(result.isComplete)
        val measuredText = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .joinToString("") { it.text }
        assertTrue(measuredText.contains("root(x+y,3)"))
    }

    @Test
    fun htmlInlineImageUsesCapturedDimensionsDuringStaticLayoutMeasurement() {
        val source = """cover.png,{"style":"text","width":"50%","click":"open"}"""
        val encodedSource = source.replace("\"", "&quot;")
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<img src="$encodedSource">""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = mapOf(source to LegadoPageImageSize(80, 40)),
            visibleWidthPx = 300,
        )
        val image = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(result.isComplete)
        assertEquals(LegadoPageImageSize(150, 75), image.imageSize)
        assertEquals("open", image.click)
        assertEquals(150f, image.endPx - image.startPx, 1f)
    }

    @Test
    fun safeInlineSvgFlowsThroughHtmlProducerIntoNativeImageColumn() {
        val html = """<p>Before <svg xmlns="http://www.w3.org/2000/svg" width="24" height="12" viewBox="0 0 24 12"><rect x="1" y="1" width="22" height="10" fill="#336699"/></svg> after</p>"""
        val source = LegadoPageHtmlSpannedParser.collectImageSources(listOf(html))
            .single { io.legado.app.utils.SvgUtils.isInlineSvgSource(it) }
        val size = requireNotNull(io.legado.app.utils.SvgUtils.getSizeFromInlineSvgSource(source))
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 7,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = "TEXT",
            imageSizes = mapOf(source to LegadoPageImageSize(size.width, size.height)),
            visibleWidthPx = 300,
        )
        val image = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        val sourceLayoutPosition = requireNotNull(result.sourceLayoutMap?.sourceToLayout(html.indexOf("<svg")))
        assertTrue(result.isComplete)
        assertEquals(source, image.source)
        assertEquals(LegadoPageImageSize(size.width, size.height), image.imageSize)
        assertEquals(7 + sourceLayoutPosition, image.chapterStart)
    }

    @Test
    fun htmlStandaloneImageUsesPinnedImagePageGeometryAndRetainsClick() {
        val source = """diagram.png,{"style":"SINGLE","click":"open-diagram"}"""
        val encodedSource = source.replace("\"", "&quot;")
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """before<img src="$encodedSource">after""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 7,
            paragraphNumber = 4,
            topPx = 12f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = mapOf(source to LegadoPageImageSize(120, 60)),
            visibleWidthPx = 300,
            visibleHeightPx = 200,
        )
        assertTrue(result.isComplete)
        val imageLine = result.measuredLines.filter { it.isImage }.single()
        val imageColumn = imageLine.columns.filterIsInstance<LegadoPageImageColumn>().single()
        assertEquals(7 + "before".length, imageLine.chapterPosition)
        assertEquals("open-diagram", imageColumn.click)
        assertEquals(150f, imageLine.lineBottomPx - imageLine.lineTopPx, 1f)
        assertTrue(imageLine.startsNewPage)
        assertTrue(result.measuredLines.any { it.text.contains("before") })
        assertTrue(result.measuredLines.any { it.text.contains("after") })
        assertTrue(result.measuredLines.zipWithNext().all { (a, b) -> b.chapterPosition >= a.chapterPosition })
    }


    @Test
    fun htmlInlineStyleSpansSurviveMeasurementAsNativeColumnMetadata() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = "<b>Bold</b><i>Italic</i><u>Under</u><strike>Strike</strike><span style='text-decoration:overline'>Over</span><font bgcolor='#ffeeaa'>Mark</font><sup>Up</sup><sub>Down</sub><font face='monospace'>Mono</font>",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 5,
            paragraphNumber = 2,
            topPx = 0f,
            lineWidthPx = 500,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 500,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertTrue(columns.any { it.text == "B" && it.isBold })
        assertTrue(columns.any { it.text == "I" && it.isItalic })
        assertTrue(columns.any { it.text == "U" && it.isUnderline })
        assertTrue(columns.any { it.text == "S" && it.isStrikeThrough })
        assertTrue(columns.any { it.text == "O" && it.isOverline })
        assertTrue(columns.any { it.text == "M" && it.backgroundColor != null })
        assertTrue(columns.any { it.text == "U" && it.baselineShiftPx < 0f })
        assertTrue(columns.any { it.text == "D" && it.baselineShiftPx > 0f })
        assertTrue(columns.any { it.text == "M" && it.typeface != null })
    }


    @Test
    fun cssDecorationColorFlowsFromSpannedMarkerIntoMeasuredCanvasColumns() {
        val html = """<span style="text-decoration: underline overline; text-decoration-color: #123456">Red</span>
            <span style="color:#654321; text-decoration: underline; text-decoration-color: currentColor">Blue</span>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        val red = columns.first { it.text == "R" }
        val blue = columns.first { it.text == "B" }
        assertEquals(0xff123456.toInt(), red.decorationColor)
        assertTrue(red.isUnderline && red.isOverline)
        assertEquals(null, blue.decorationColor)
        assertTrue(blue.isUnderline)
    }

    @Test
    fun cssDecorationStyleFlowsIntoMeasuredCanvasColumnsWithoutChangingTextCoordinates() {
        val html = """<span style="text-decoration:underline; text-decoration-style:dotted">Dots</span>
            <span style="text-decoration:overline; text-decoration-style:dashed">Dashes</span>
            <span style="text-decoration:underline; text-decoration-style:double">Double</span>
            <span style="text-decoration:overline; text-decoration-style:wavy">Wave</span>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f }, chapterStartUtf16 = 0,
            paragraphNumber = 1, topPx = 0f, lineWidthPx = 300, imageStyle = null,
            imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertEquals("dotted", columns.first { it.text == "D" }.decorationStyle)
        assertEquals("dashed", columns.first { it.text == "D" && it.chapterStart > 4 }.decorationStyle)
        assertEquals("double", columns.first { it.text == "D" && it.chapterStart > 10 }.decorationStyle)
        assertEquals("wavy", columns.first { it.text == "W" }.decorationStyle)
        assertEquals(html.indexOf("Dots"), result.sourceLayoutMap?.layoutToSource(0))
    }

    @Test
    fun textDecorationShorthandValuesReachMeasuredColumnsWithoutChangingSourceOffsets() {
        val html = """<span style="text-decoration:underline wavy #123456 2px">Wave</span>
            <span style="text-decoration:overline dotted rgba(1, 2, 3, 0.5) 25%">Dots</span>
            <span style="text-decoration:none wavy rgba(12, 34, 56, .5) 1pt">NoLine</span>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 300,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        val wave = columns.first { it.text == "W" }
        val dots = columns.first { it.text == "D" }
        assertEquals("wavy", wave.decorationStyle)
        assertEquals(0xff123456.toInt(), wave.decorationColor)
        assertEquals(2f, requireNotNull(wave.decorationThicknessPx))
        assertEquals("dotted", dots.decorationStyle)
        assertEquals(0x80010203.toInt(), dots.decorationColor)
        assertEquals(5f, requireNotNull(dots.decorationThicknessPx), 0.01f)
        val noLine = columns.first { it.text == "N" }
        assertFalse(noLine.isUnderline || noLine.isStrikeThrough || noLine.isOverline)
        assertEquals("wavy", noLine.decorationStyle)
        assertEquals(0x800c2238.toInt(), noLine.decorationColor)
        assertEquals(1f * 96f / 72f, noLine.decorationThicknessPx ?: -1f, 0.01f)
        assertEquals(html.indexOf("Wave"), result.sourceLayoutMap?.layoutToSource(0))
    }

    @Test
    fun textShadowFlowsIntoMeasuredColumnsWithoutChangingSourceOffsets() {
        val html = """<span style="text-shadow:1px 2px 3px rgba(1, 2, 3, .5)">Shadow</span>
            <span style="text-shadow:none">Plain</span>
            <span style="text-shadow:1px 2px red, 3px 4px blue">Multiple</span>""".trimIndent()
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 300,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        val shadow = columns.first { it.text.contains("S") }
        assertEquals(1f, shadow.textShadow?.dxPx ?: -1f, 0.001f)
        assertEquals(2f, shadow.textShadow?.dyPx ?: -1f, 0.001f)
        assertEquals(3f, shadow.textShadow?.blurPx ?: -1f, 0.001f)
        assertEquals(0x80010203.toInt(), shadow.textShadow?.color)
        val plain = columns.first { it.text.contains("P") }
        assertEquals(null, plain.textShadow)
        val multiple = columns.first { it.text == "M" }
        assertEquals(2, multiple.textShadows?.size)
        assertEquals(0xffff0000.toInt(), multiple.textShadows?.get(0)?.color)
        assertEquals(0xff0000ff.toInt(), multiple.textShadows?.get(1)?.color)
        assertEquals(html.indexOf("Shadow"), result.sourceLayoutMap?.layoutToSource(0))
    }

    @Test
    fun obliqueFontStyleFlowsIntoMeasuredCanvasColumns() {
        val html = """<span style="font-style:oblique 10deg">Oblique</span>
            <span style="font-style:italic">Italic</span>""".trimIndent()
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 300,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertEquals((-kotlin.math.tan(Math.toRadians(10.0))).toFloat(),
            columns.first { it.text == "O" }.textSkewX, 0.001f)
        assertEquals(0f, columns.first { it.text == "I" }.textSkewX, 0.001f)
    }

    @Test
    fun emTextShadowUsesEachMeasuredTextRunFontSizeWhenInherited() {
        val html = """<div style="font-size:20px;text-shadow:0.5em 1px 0.1em currentColor">Parent
            <span style="font-size:40px">Big</span>
        </div>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 16f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 300,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        val parent = columns.first { it.text == "P" }
        val child = columns.first { it.text == "B" }
        assertEquals(0.5f, parent.textShadow?.dxEm ?: -1f, 0.001f)
        assertEquals(0.5f, child.textShadow?.dxEm ?: -1f, 0.001f)
        assertEquals(10f, parent.textShadow?.resolve(parent.textSizePx)?.dxPx ?: -1f, 0.001f)
        assertEquals(20f, child.textShadow?.resolve(child.textSizePx)?.dxPx ?: -1f, 0.001f)
        assertEquals(2f, parent.textShadow?.resolve(parent.textSizePx)?.blurPx ?: -1f, 0.001f)
        assertEquals(4f, child.textShadow?.resolve(child.textSizePx)?.blurPx ?: -1f, 0.001f)
    }

    @Test
    fun inheritedTextShadowCurrentColorUsesEachElementColor() {
        val html = """<div style="color:#ff0000;text-shadow:1px 1px">parent
            <span style="color:#0000ff">inherited</span>
            <span style="color:#00ff00;text-shadow:1px 1px">own</span>
        </div>""".trimIndent()
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f; density = 1f; color = 0xff222222.toInt() },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 300,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        // CSS Color 4 keeps currentColor as a keyword when inherited, so the child resolves it
        // against its own color even though the text-shadow declaration came from the parent.
        assertEquals(0xff0000ff.toInt(), columns.first { it.text.contains("i") }.textShadow?.color)
        assertEquals(0xff00ff00.toInt(), columns.first { it.text.contains("o") }.textShadow?.color)
    }

    @Test
    fun cssDecorationThicknessFlowsIntoMeasuredColumnsAsAbsoluteAndFontRelativePixels() {
        val html = """<span style="text-decoration:underline; text-decoration-thickness:2px">Pixels</span>
            <span style="text-decoration:underline; text-decoration-thickness:0.5em">Em</span>
            <span style="text-decoration:underline; text-decoration-thickness:10%">Percent</span>
            <span style="text-decoration:underline; text-decoration-thickness:auto">Auto</span>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 300,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertEquals(2f, columns.first { it.text == "P" }.decorationThicknessPx)
        assertEquals(10f, columns.first { it.text == "E" }.decorationThicknessPx)
        assertEquals(2f, columns.first { it.text == "P" && it.chapterStart > 5 }.decorationThicknessPx)
        assertEquals(null, columns.first { it.text == "A" }.decorationThicknessPx)
        assertEquals(html.indexOf("Pixels"), result.sourceLayoutMap?.layoutToSource(0))
    }

    @Test
    fun relativeDecorationThicknessUsesTheOriginatingElementFontSizeAcrossChildren() {
        val html = """<div style="font-size:20px;text-decoration:underline;text-decoration-thickness:0.5em">Parent
            <span style="font-size:40px">Big</span>
            <span style="font-size:10px">Small</span>
        </div>
        <span style="font-size:40px;text-decoration:underline;text-decoration-thickness:0.5em">Own</span>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 16f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 300,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertEquals(10f, requireNotNull(columns.first { it.text == "P" }.decorationThicknessPx), 0.001f)
        assertEquals(10f, requireNotNull(columns.first { it.text == "B" }.decorationThicknessPx), 0.001f)
        assertEquals(10f, requireNotNull(columns.first { it.text == "S" }.decorationThicknessPx), 0.001f)
        assertEquals(20f, requireNotNull(columns.first { it.text == "O" }.decorationThicknessPx), 0.001f)

        val nestedOnlyHtml = """<div style="font-size:20px">
            <span style="text-decoration:underline;text-decoration-thickness:0.5em">
                <span style="font-size:40px">Only</span>
            </span>
        </div>"""
        val nestedOnly = LegadoPageHtmlLayoutProducer.produce(
            html = nestedOnlyHtml, paint = TextPaint().apply { textSize = 16f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 300,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(nestedOnly.isComplete)
        val nestedColumns = nestedOnly.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
        assertEquals(10f, requireNotNull(nestedColumns.first { it.text == "O" }.decorationThicknessPx), 0.001f)
    }

    @Test
    fun cssTextUnderlineOffsetFlowsIntoCanvasColumnsAsAbsoluteAndFontRelativePixels() {
        val html = """<span style="text-decoration:underline;text-underline-offset:2px">Pixels</span>
            <span style="text-decoration:underline;text-underline-offset:0.25em">Em</span>
            <span style="text-decoration:underline;text-underline-offset:10%">Percent</span>
            <span style="text-decoration:underline;text-underline-offset:auto">Auto</span>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 300,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertEquals(2f, columns.first { it.text == "P" }.decorationOffsetPx, 0.001f)
        assertEquals(5f, columns.first { it.text == "E" }.decorationOffsetPx, 0.001f)
        assertEquals(2f, columns.first { it.text == "P" && it.chapterStart > 5 }.decorationOffsetPx, 0.001f)
        assertEquals(0f, columns.first { it.text == "A" }.decorationOffsetPx, 0.001f)
        assertEquals(html.indexOf("Pixels"), result.sourceLayoutMap?.layoutToSource(0))
    }

    @Test
    fun cssTextDecorationLineLonghandFlowsIntoCanvasColumnsWithoutChangingSourceOffsets() {
        val html = """<span style="text-decoration-line:underline overline line-through">Lines</span>"""
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f }, chapterStartUtf16 = 7,
            paragraphNumber = 1, topPx = 0f, lineWidthPx = 300, imageStyle = null,
            imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        val first = columns.first { it.text == "L" }
        assertTrue(first.isUnderline && first.isOverline && first.isStrikeThrough)
        assertEquals(html.indexOf("Lines"), result.sourceLayoutMap?.layoutToSource(0))
    }

    @Test
    fun htmlTextInlineImageWithoutIntrinsicSizeUsesMeasuredPlaceholderAndKeepsNativeLayout() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val source = """inline.png,{"style":"text","click":"open-inline"}"""
        val encodedSource = source.replace("\"", "&quot;")
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<p>before<img src="$encodedSource">after</p>""",
            paint = paint,
            chapterStartUtf16 = 19,
            paragraphNumber = 2,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
        )
        val image = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(result.isComplete)
        assertEquals(null, image.imageSize)
        assertEquals("open-inline", image.click)
        assertEquals(paint.measureText("袮"), image.endPx - image.startPx, 1f)
        assertTrue(result.sourceLayoutMap != null)
        assertTrue(result.nextLayoutPositionUtf16 > 19)
    }

    @Test
    fun htmlStandaloneImageWithoutIntrinsicSizeStillFailsClosed() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<img src="standalone-without-size.png">""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
            visibleHeightPx = 500,
        )
        assertFalse(result.isComplete)
        assertEquals("html-image-unresolved", result.unsupportedReason)
    }

    @Test
    fun html5ImageSourceUsesCanonicalPrefetchKeyAndAltOnCanvasColumn() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<img src="covers&sol;first.png" alt="Chapter diagram">""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = mapOf("covers/first.png" to LegadoPageImageSize(120, 60)),
            visibleWidthPx = 300,
            visibleHeightPx = 500,
        )
        val image = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()

        assertTrue(result.isComplete)
        assertEquals("covers/first.png", image.source)
        assertEquals(LegadoPageImageSize(120, 60), image.imageSize)
        assertEquals("Chapter diagram", image.altText)
    }

    @Test
    fun repeatedHtmlImageSourceKeepsOccurrenceSpecificAltText() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<img src="same.png" alt="First"><img src="same.png" alt="Second"><img src="same.png">""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = mapOf("same.png" to LegadoPageImageSize(120, 60)),
            visibleWidthPx = 300,
            visibleHeightPx = 500,
        )
        val images = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>()

        assertTrue(result.isComplete)
        assertEquals(listOf("First", "Second", null), images.map { it.altText })
    }

    @Test
    fun htmlImageAltTextFlowsIntoMeasuredImageColumn() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<img src="diagram.png" alt="Chapter diagram">""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = mapOf("diagram.png" to LegadoPageImageSize(120, 60)),
            visibleWidthPx = 300,
            visibleHeightPx = 500,
        )
        val image = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(result.isComplete)
        assertEquals("Chapter diagram", image.altText)
    }

    @Test
    fun urlSpanIdentitySurvivesLineWrappingAndSeparatesRepeatedDestinations() {
        val destination = "https://example.test/same"
        val linkText = "link words wrap across several lines for screen readers"
        val chapterStart = 37
        val wrapped = LegadoPageHtmlLayoutProducer.produce(
            html = "<a href='$destination'>$linkText</a>",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = chapterStart,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 82,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 82,
        )
        val linkedColumns = wrapped.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .filter { it.linkUrl == destination }
        assertTrue(wrapped.isComplete)
        assertTrue(wrapped.measuredLines.count { line ->
            line.columns.filterIsInstance<LegadoPageHtmlColumn>().any { it.linkUrl == destination }
        } > 1)
        assertTrue(linkedColumns.isNotEmpty())
        assertTrue(linkedColumns.all {
            it.linkSpanStartUtf16 == chapterStart &&
                it.linkSpanEndUtf16 == chapterStart + linkText.length
        })
        assertEquals(setOf(chapterStart), linkedColumns.mapNotNull { it.linkSpanStartUtf16 }.toSet())
        assertEquals(
            setOf(chapterStart + linkText.length),
            linkedColumns.mapNotNull { it.linkSpanEndUtf16 }.toSet(),
        )

        val repeated = LegadoPageHtmlLayoutProducer.produce(
            html = "<a href='$destination'>first</a> middle <a href='$destination'>second</a>",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = chapterStart,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 400,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 400,
        )
        val repeatedRanges = repeated.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .filter { it.linkUrl == destination }
            .map { it.linkSpanStartUtf16 to it.linkSpanEndUtf16 }
            .toSet()
        assertTrue(repeated.isComplete)
        assertEquals(2, repeatedRanges.size)
    }

    @Test
    fun htmlImageUrlNormalizationAndAltWhitespaceReachCanvasColumns() {
        val nbspSource = "\u00A0nbsp-cover.png\u00A0"
        val html = "<img src=\" \tcovers&sol;/first.png\r\n \" alt=\"  Chapter diagram  \">" +
            "<img src=\"$nbspSource\" alt=\"   \">"
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = mapOf(
                "covers/first.png" to LegadoPageImageSize(120, 60),
                nbspSource to LegadoPageImageSize(80, 40),
            ),
            visibleWidthPx = 300,
            visibleHeightPx = 500,
        )
        val images = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageImageColumn>()
        assertTrue(result.isComplete)
        assertEquals(listOf("covers/first.png", nbspSource), images.map { it.source })
        assertEquals(listOf("  Chapter diagram  ", "   "), images.map { it.altText })
        assertEquals(listOf(LegadoPageImageSize(120, 60), LegadoPageImageSize(80, 40)),
            images.map { it.imageSize })
    }

    @Test
    fun rtlCssTextAlignJustifyRemainsFailClosed() {
        val text = "مرحبا بالعالم هذا اختبار طويل لتقسيم السطر في القارئ"
        val result = LegadoPageHtmlLayoutProducer.produce(
            "<p style=\"text-align:justify\">$text</p>",
            TextPaint().apply { textSize = 18f; density = 1f },
            0, 1, 0f, 72, null, emptyMap(), 72,
        )
        assertFalse(result.isComplete)
        assertEquals("html-justify-rtl-unsupported", result.unsupportedReason)
    }

    @Test
    fun cssTextIndentEmUsesInheritedComputedFontSizeOnFirstLineOnly() {
        val text = "One two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen"
        val result = LegadoPageHtmlLayoutProducer.produce(
            "<div style=\"font-size:1.5em\"><p style=\"text-indent:2em\">$text</p></div>",
            TextPaint().apply { textSize = 16f; density = 1f },
            0, 1, 0f, 160, null, emptyMap(), 160,
        )
        assertTrue("relative text-indent should remain native", result.isComplete)
        assertTrue(result.measuredLines.size > 1)
        val firstLineStart = result.measuredLines.first().columns.first().startPx
        val secondLineStart = result.measuredLines[1].columns.first().startPx
        assertTrue("2em of inherited 1.5em text should indent the first line", firstLineStart > 35f)
        assertTrue("text-indent must not indent wrapped continuation lines", secondLineStart < 10f)
    }

    @Test
    fun cssTextIndentPercentUsesContainerWidthOnFirstLineOnly() {
        val text = "One two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen"
        val result = LegadoPageHtmlLayoutProducer.produce(
            "<p style=\"text-indent:10%\">$text</p>",
            TextPaint().apply { textSize = 16f; density = 1f },
            0, 1, 0f, 160, null, emptyMap(), 160,
        )
        assertTrue("percentage text-indent should remain native", result.isComplete)
        assertTrue(result.measuredLines.size > 1)
        val firstLineStart = result.measuredLines.first().columns.first().startPx
        val secondLineStart = result.measuredLines[1].columns.first().startPx
        assertTrue("10% of 160px container should indent by about 16px", firstLineStart in 12f..22f)
        assertTrue("percentage text-indent must not indent continuation lines", secondLineStart < 10f)
    }

    @Test
    fun explicitNormalWhiteSpaceRemainsNativeThroughMeasuredHtmlLayout() {
        val html = "<p style=\"white-space:normal\">Alpha  Beta Gamma Delta Epsilon Zeta Eta Theta</p>"
        val result = LegadoPageHtmlLayoutProducer.produce(
            html, TextPaint().apply { textSize = 18f; density = 1f },
            0, 1, 0f, 110, null, emptyMap(), 110,
        )
        assertTrue("white-space:normal should stay on the Canvas path", result.isComplete)
        assertTrue(result.measuredLines.isNotEmpty())
        assertTrue(result.sourceLayoutMap?.layoutLengthUtf16 != null)
    }

    @Test
    fun explicitNormalWordBreakAndOverflowWrapRemainNativeThroughMeasuredHtmlLayout() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            """<p style="word-break:normal;overflow-wrap:normal">A long unbrokenword followed by ordinary words</p>""",
            TextPaint().apply { textSize = 18f; density = 1f }, 0, 1, 0f, 110, null, emptyMap(), 110,
        )
        assertTrue("normal line breaking should stay on Canvas: ${result.unsupportedReason}", result.isComplete)
        assertTrue(result.measuredLines.isNotEmpty())
        assertTrue(result.sourceLayoutMap?.layoutLengthUtf16 != null)
    }

    @Test
    fun hangingTextIndentMovesContinuationLinesInsteadOfTheFirstLine() {
        val text = "One two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen"
        val result = LegadoPageHtmlLayoutProducer.produce(
            "<p style=\"text-indent:2em hanging\">$text</p>",
            TextPaint().apply { textSize = 20f; density = 1f },
            0, 1, 0f, 160, null, emptyMap(), 160,
        )
        assertTrue("hanging text-indent should remain native", result.isComplete)
        assertTrue(result.measuredLines.size > 1)
        val firstLineStart = result.measuredLines.first().columns.first().startPx
        val secondLineStart = result.measuredLines[1].columns.first().startPx
        assertTrue("the first line must remain flush", firstLineStart < 10f)
        assertTrue("2em hanging indent should move continuation lines", secondLineStart > 30f)
        assertTrue(result.sourceLayoutMap?.layoutLengthUtf16 == text.length)
    }

    @Test
    fun cssTextAlignJustifyExpandsOnlyNonFinalHtmlLines() {
        val text = "One two three four five six seven eight nine ten eleven twelve"
        val paint = TextPaint().apply { textSize = 16f; density = 1f }
        val natural = LegadoPageHtmlLayoutProducer.produce(
            "<p>$text</p>", paint, 0, 1, 0f, 120, null, emptyMap(), 120,
        )
        val justified = LegadoPageHtmlLayoutProducer.produce(
            "<p style=\"text-align:justify\">$text</p>",
            paint, 0, 1, 0f, 120, null, emptyMap(), 120,
        )
        assertTrue(natural.isComplete && justified.isComplete)
        val naturalFirst = natural.measuredLines.first()
        val justifiedFirst = justified.measuredLines.first()
        assertFalse(justifiedFirst.isParagraphEnd)
        assertTrue(justifiedFirst.columns.last().endPx > naturalFirst.columns.last().endPx + 1f)
        assertEquals(120f, justifiedFirst.columns.last().endPx, 1f)
        val naturalLast = natural.measuredLines.last()
        val justifiedLast = justified.measuredLines.last()
        assertTrue(justifiedLast.isParagraphEnd)
        assertEquals(naturalLast.columns.last().endPx, justifiedLast.columns.last().endPx, 1f)
    }
    @Test
    fun mathMlMspaceLinebreakAutoCanWrapButNoBreakKeepsTheWholeSequenceTogether() {
        val paint = TextPaint().apply { textSize = 24f; density = 1f }
        val lineWidth = kotlin.math.ceil(
            paint.measureText("a") + 12f + paint.measureText("b") / 2f,
        ).toInt()
        val auto = LegadoPageHtmlLayoutProducer.produce(
            html = """<math><mi>a</mi><mspace width="0.5em" linebreak="auto"/><mi>b</mi></math>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = lineWidth, imageStyle = null, imageSizes = emptyMap(),
            visibleWidthPx = lineWidth,
        )
        val noBreak = LegadoPageHtmlLayoutProducer.produce(
            html = """<math><mi>a</mi><mspace width="0.5em" linebreak="nobreak"/><mi>b</mi></math>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = lineWidth, imageStyle = null, imageSizes = emptyMap(),
            visibleWidthPx = lineWidth,
        )
        assertTrue("auto mspace should remain native: ${auto.unsupportedReason}", auto.isComplete)
        assertTrue("nobreak mspace should remain native: ${noBreak.unsupportedReason}", noBreak.isComplete)
        assertTrue("auto mspace should expose a StaticLayout break opportunity", auto.measuredLines.size >= 2)
        assertEquals("nobreak must not split the surrounding tokens", 1, noBreak.measuredLines.size)
        val noBreakColumns = noBreak.measuredLines.single().columns.filterIsInstance<LegadoPageHtmlColumn>()
        assertEquals(2, noBreakColumns.count { it.text == "\u2060" })
        assertTrue(noBreakColumns.any { it.text == "\u200B" })
    }

    @Test
    fun mathMlMspaceNoBreakMarkerRemainsAMeasuredCanvasSpace() {
        val result = LegadoPageHtmlLayoutProducer.produce(html = """<math><mi>a</mi><mspace width="0.5em" linebreak="nobreak"/><mi>b</mi></math>""",
            paint = TextPaint().apply { textSize = 24f }, chapterStartUtf16 = 0, paragraphNumber = 1,
            topPx = 0f, lineWidthPx = 320, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 320)
        assertTrue("nobreak mspace should remain native: ${result.unsupportedReason}", result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        val column = columns.single { it.text == "\u200B" }
        assertTrue(columns.count { it.text == "\u2060" } == 2)
        assertTrue(column.endPx - column.startPx in 11f..13f)
    }
    @Test
    fun htmlPreformattedWhitespaceIsMeasuredAndKeptOnCanvas() {
        val html = "<pre>Alpha  \tBeta\n  Gamma</pre>"
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 18f; density = 1f },
            chapterStartUtf16 = 23,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 180,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 180,
        )
        assertTrue("HTML pre should remain native: ${result.unsupportedReason}", result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
        val measuredText = columns.joinToString("") { it.text }
        assertTrue(measuredText.contains("Alpha  \tBeta"))
        assertTrue(measuredText.contains("Gamma"))
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

    @Test
    fun cssNoWrapModesStayNativeOnlyWhenTheirMeasuredRunsFitTheViewport() {
        val paint = TextPaint().apply { textSize = 18f; density = 1f }
        val fittingPre = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="white-space:pre">Short  code</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 300, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        val fittingNowrap = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="white-space:nowrap">Short  code</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 300, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        val overflowingPre = LegadoPageHtmlLayoutProducer.produce(
            html = """<pre>WWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWW</pre>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 48, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 48,
        )
        val rtlOverflow = LegadoPageHtmlLayoutProducer.produce(
            html = "<pre>" + "\u0627".repeat(40) + "</pre>",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 48, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 48,
        )
        val mixedOverflow = LegadoPageHtmlLayoutProducer.produce(
            html = """<p>normal words must still wrap</p><pre>WWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWW</pre>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 48, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 48,
        )
        assertTrue("fitting pre should remain native: ${fittingPre.unsupportedReason}", fittingPre.isComplete)
        assertTrue("fitting nowrap should remain native: ${fittingNowrap.unsupportedReason}", fittingNowrap.isComplete)
        assertTrue("an all-pre block should retain its long line natively: ${overflowingPre.unsupportedReason}",
            overflowingPre.isComplete && overflowingPre.measuredLines.size == 1)
        val wideColumns = overflowingPre.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
        assertTrue(wideColumns.maxOf { it.endPx } > 48f)
        assertTrue("RTL no-wrap overflow must be reported as unsupported",
            !rtlOverflow.isComplete &&
                rtlOverflow.unsupportedReason == "html-white-space-no-wrap-rtl-overflow-unsupported")
        assertTrue("mixed normal/pre content must not widen normal paragraphs",
            !mixedOverflow.isComplete &&
                mixedOverflow.unsupportedReason == "html-white-space-no-wrap-overflows-viewport")
        val preColumns = fittingPre.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
        assertTrue(preColumns.joinToString("") { it.text }.contains("Short  code"))
        val nowrapColumns = fittingNowrap.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
        assertTrue(nowrapColumns.joinToString("") { it.text }.contains("Short code"))
    }

    @Test
    fun breakSpacesUsesCanvasForIsolatedInteriorSpacesAndRejectsComplexRuns() {
        val paint = TextPaint().apply { textSize = 18f; density = 1f }
        val safe = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="white-space:break-spaces">one two three four</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 300, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 300,
        )
        val wrapped = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="white-space:break-spaces">one two three four</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 72, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 72,
        )
        val complex = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="white-space:break-spaces">one  two</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 72, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 72,
        )
        assertTrue("isolated interior spaces should remain native: ${safe.unsupportedReason}", safe.isComplete)
        assertTrue("an automatic line break after a preserved space is unsupported",
            !wrapped.isComplete &&
                wrapped.unsupportedReason == "html-white-space-break-spaces-complex-whitespace-unsupported")
        assertTrue("consecutive spaces are unsupported",
            !complex.isComplete &&
                complex.unsupportedReason == "html-white-space-break-spaces-complex-whitespace-unsupported")
    }

    @Test
    fun preformattedTabStopsCoverUnbreakableTextWiderThanViewport() {
        val paint = TextPaint().apply { textSize = 18f; density = 1f }
        val prefix = "W".repeat(120)
        val source = SpannableString(prefix + "\tB")
        val measured = requireNotNull(
            LegadoPageHtmlLayoutProducer.applyPreformattedTabStops(source, paint, 48),
        )
        val prefixWidth = Layout.getDesiredWidth(prefix, paint)
        val interval = paint.measureText(" ") * 8f
        val stops = measured.getSpans(0, measured.length, android.text.style.TabStopSpan.Standard::class.java)
            .map { measured.getSpanStart(it) to it.tabStop }
            .sortedBy { it.second }
        assertTrue("the test prefix must overflow the viewport", prefixWidth > 48f)
        assertTrue("the explicit tab grid must extend beyond the overwide prefix",
            stops.any { it.first == 0 && it.second > prefixWidth })
        assertEquals(source.length, measured.length)
        assertEquals(source.toString(), measured.toString())
    }

    @Test
    fun preformattedTabsUseEightSpaceStopsWithoutChangingUtf16Offsets() {
        val paint = TextPaint().apply { textSize = 18f; density = 1f }
        val source = SpannableString("A\tB")
        val measured = requireNotNull(
            LegadoPageHtmlLayoutProducer.applyPreformattedTabStops(source, paint, 500),
        )
        assertEquals(source.length, measured.length)
        assertEquals(source.toString(), measured.toString())
        val layout = StaticLayout.Builder.obtain(
            measured, 0, measured.length, paint, 500,
        ).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        val expectedStop = paint.measureText(" ") * 8f
        assertEquals(expectedStop, layout.getPrimaryHorizontal(2), 0.75f)

        val html = "<pre>A\tB</pre>"
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1,
            topPx = 0f, lineWidthPx = 500, imageStyle = null,
            imageSizes = emptyMap(), visibleWidthPx = 500,
        )
        assertTrue("preformatted TAB should stay native: ${result.unsupportedReason}", result.isComplete)
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
        assertTrue((result.sourceLayoutMap?.layoutLengthUtf16 ?: 0) > 0)

        val mixed = SpannableString("A\tB\tC")
        // Change the second TAB's own font metrics; the paragraph cannot share
        // one CSS tab grid between the two differently styled TAB characters.
        mixed.setSpan(android.text.style.AbsoluteSizeSpan(36), 3, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        assertEquals(null, LegadoPageHtmlLayoutProducer.applyPreformattedTabStops(mixed, paint, 500))
    }

    @Test
    fun explicitCssTabSizeControlsPreformattedCanvasTabStops() {
        val paint = TextPaint().apply { textSize = 18f; density = 1f }
        val html = "<p style=\"white-space:pre-wrap;tab-size:4\">A\tB</p>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val measured = requireNotNull(
            LegadoPageHtmlLayoutProducer.applyPreformattedTabStops(parsed.spanned, paint, 500),
        )
        val layout = StaticLayout.Builder.obtain(
            measured, 0, measured.length, paint, 500,
        ).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        val bIndex = measured.indexOf("B")
        assertTrue(bIndex >= 0)
        assertEquals(paint.measureText(" ") * 4f, layout.getPrimaryHorizontal(bIndex), 0.75f)

        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1,
            topPx = 0f, lineWidthPx = 500, imageStyle = null,
            imageSizes = emptyMap(), visibleWidthPx = 500,
        )
        assertTrue("explicit tab-size should remain native: ${result.unsupportedReason}", result.isComplete)
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

    @Test
    fun cssPreWrapAndPreLineReachCanvasMeasuredColumns() {
        val paint = TextPaint().apply { textSize = 18f; density = 1f }
        val preWrap = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="white-space:pre-wrap">One  two three four five six seven eight nine ten</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 90, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 90,
        )
        val preLine = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="white-space:pre-line">One  two three
            four five six seven eight nine ten</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 90, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 90,
        )
        assertTrue("pre-wrap should remain native: ${preWrap.unsupportedReason}", preWrap.isComplete)
        assertTrue("pre-line should remain native: ${preLine.unsupportedReason}", preLine.isComplete)
        val wrapText = preWrap.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(wrapText.contains("One  two"))
        assertTrue(preWrap.measuredLines.size > 1)
        assertTrue(preLine.measuredLines.size > 1)
    }


    @Test
    fun rightInsetsNarrowEachStyledParagraphAndKeepSourceLayoutOffsets() {
        val thirdText = "A final unstyled paragraph must not inherit the previous block's trailing inset when later lines are reflowed."
        val html = """<p style="margin:4px 24px 6px 12px;padding:2px 8px 3px 4px">A long paragraph whose available line width is reduced by its right margin and padding.</p><p style="padding-right:30px">A second paragraph also has its own trailing content inset.</p><p>$thirdText</p>"""
        val plainHtml = """<p>A long paragraph whose available line width is reduced by its right margin and padding.</p><p>A second paragraph also has its own trailing content inset.</p><p>$thirdText</p>"""
        val paint = TextPaint().apply { textSize = 20f }
        val plain = LegadoPageHtmlLayoutProducer.produce(
            html = plainHtml,
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 240,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        val inset = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue("right inset should be measured natively: ${inset.unsupportedReason}", inset.isComplete)
        assertTrue(inset.measuredLines.size > plain.measuredLines.size)
        val plainFirstColumn = plain.measuredLines.first().columns.filterIsInstance<LegadoPageHtmlColumn>().first()
        val insetFirstColumn = inset.measuredLines.first().columns.filterIsInstance<LegadoPageHtmlColumn>().first()
        assertEquals(16f, insetFirstColumn.startPx - plainFirstColumn.startPx, 1f)
        assertTrue(inset.nextTopPx > plain.nextTopPx)
        assertEquals(html.length, inset.sourceLayoutMap?.sourceLengthUtf16)
        val insetThirdStart = requireNotNull(requireNotNull(inset.sourceLayoutMap).sourceToLayout(html.indexOf(thirdText)))
        val plainThirdStart = requireNotNull(requireNotNull(plain.sourceLayoutMap).sourceToLayout(plainHtml.indexOf(thirdText)))
        val insetThirdLines = inset.measuredLines.filter { it.chapterPosition >= insetThirdStart }
        val plainThirdLines = plain.measuredLines.filter { it.chapterPosition >= plainThirdStart }
        assertEquals("unstyled paragraph must keep its original line count", plainThirdLines.size, insetThirdLines.size)
        val exhaustedWidth = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="margin-left:200px;margin-right:60px">Combined left and right insets exhaust the line box.</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 240,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue(!exhaustedWidth.isComplete)
        val imageOverflow = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="margin-right:60px"><img src="wide.png" width="220" height="40"></p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 240,
            imageStyle = null, imageSizes = mapOf("wide.png" to LegadoPageImageSize(220, 40)),
            visibleWidthPx = 240,
        )
        assertTrue(!imageOverflow.isComplete)
        val percentIndent = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="margin-right:12px;text-indent:10%">Percentage indent width depends on the reduced content box.</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 240,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue(!percentIndent.isComplete &&
            percentIndent.unsupportedReason == "html-right-inset-percent-text-indent-unsupported")
        val inline = LegadoPageHtmlLayoutProducer.produce(
            html = """<p>before <span style="margin-right:12px">inline</span> after</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 240,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue(!inline.isComplete && inline.unsupportedReason == "html-css-property-unsupported")
    }

    @Test
    fun zeroMarginPaddingShorthandAndRightSidesReachNativeCanvas() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="margin:0;padding:0;margin-right:0;padding-right:0">Zero box spacing</p>""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 240,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue("zero margin/padding should be native: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("Zero box spacing"))
    }

    @Test
    fun defaultBackgroundClipWithNoImageRemainsNative() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="background-clip:border-box;background-image:none">Default background clip</p>""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 240,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue("default background clip should be native: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("Default background clip"))
    }

    @Test
    fun layoutNeutralCssDefaultsReachCanvasMeasuredColumns() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="visibility:visible;opacity:1;overflow:visible;box-sizing:content-box;text-overflow:clip;border:none;outline:none">Native layout defaults</p>""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
        )
        assertTrue("layout-neutral defaults must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("Native layout defaults"))
    }

    @Test
    fun manualHyphenationUsesCanvasOnlyWithoutSoftHyphen() {
        val paint = TextPaint().apply { textSize = 20f }
        val plain = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="hyphens:manual">No discretionary hyphen</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        val soft = LegadoPageHtmlLayoutProducer.produce(
            html = "<p style=\"hyphens:manual\">discretionary\u00ADbreak</p>",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue("manual hyphens without SHY should remain native: ${plain.unsupportedReason}", plain.isComplete)
        assertTrue("manual SHY is unsupported",
            !soft.isComplete && soft.unsupportedReason == "html-hyphens-manual-soft-hyphen-unsupported")
    }

    @Test
    fun unicodeBidiNormalFlowsThroughNativeMeasuredColumns() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="unicode-bidi:normal">Plain bidi flow</p>""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f, lineWidthPx = 240,
            imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue("unicode-bidi:normal should be native: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("Plain bidi flow"))
    }

    @Test
    fun explicitDirectionLtrUsesCanvasOnlyForLtrText() {
        val paint = TextPaint().apply { textSize = 20f }
        val ltr = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="direction:ltr">Plain left-to-right</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        val rtl = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="direction:ltr">العربية</p>""",
            paint = paint, chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue("LTR text should remain native: ${ltr.unsupportedReason}", ltr.isComplete)
        assertTrue("RTL/bidi content must be reported as unsupported",
            !rtl.isComplete && rtl.unsupportedReason == "html-direction-ltr-bidi-content-unsupported")
    }

    @Test
    fun explicitTextTransformNoneReachesNativeMeasuredColumns() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="text-transform:none">Unchanged native glyphs</p>""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 240,
        )
        assertTrue("text-transform:none must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val text = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .joinToString("") { it.text }
        assertTrue(text.contains("Unchanged native glyphs"))
    }

    @Test
    fun explicitHorizontalWritingModeReachesNativeMeasuredColumns() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<p style="writing-mode:horizontal-tb">Horizontal native flow</p>""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 240,
        )
        assertTrue("explicit horizontal-tb must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val text = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .joinToString("") { it.text }
        assertTrue(text.contains("Horizontal native flow"))
    }

}
