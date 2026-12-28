package app.badcat.client.runtime

import app.badcat.client.ReaderCssDocument
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageHtmlCssNativeTest {
    @Test
    fun inlineCssBecomesNativeSpansAndKeepsOriginalSourceOffsets() {
        val html = "<span style='color:#ff0000;background-color:#00ff00;font-size:24px;font-family:monospace;font-weight:bold;text-decoration:underline'>Styled</span>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val text = parsed.spanned
        assertEquals("Styled", text.toString())
        assertEquals(null, parsed.unsupportedReason)
        assertEquals(android.graphics.Color.RED, text.getSpans(0, text.length, android.text.style.ForegroundColorSpan::class.java).single().foregroundColor)
        assertEquals(android.graphics.Color.GREEN, text.getSpans(0, text.length, android.text.style.BackgroundColorSpan::class.java).single().backgroundColor)
        val paint = TextPaint().apply { textSize = 20f }
        text.getSpans(0, text.length, MetricAffectingSpan::class.java).forEach { it.updateMeasureState(paint) }
        assertEquals(24f, paint.textSize, 0.01f)
        assertEquals(android.graphics.Typeface.BOLD, paint.typeface.style)
        assertTrue(text.getSpans(0, text.length, android.text.style.UnderlineSpan::class.java).isNotEmpty())
        val map = requireNotNull(parsed.sourceLayoutMap)
        val sourceStart = html.indexOf("Styled")
        assertEquals(0, map.sourceToLayout(sourceStart))
        assertEquals(sourceStart, map.layoutToSource(0))
    }

    @Test
    fun rightMarginAndPaddingBecomeOrderedNativeGeometrySpans() {
        val html = """<p style="margin-right:12px;padding-right:8pt">Trailing inset</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val spans = parsed.spanned.getSpans(0, parsed.spanned.length,
            LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java)
        assertEquals(1, spans.size)
        assertEquals(12 + (8f * 96f / 72f).toInt(), spans.single().insetPx)
        val marginReset = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin-right:12px;padding-right:8px;margin:0">Reset margin only</p>""", 1f,
        )
        assertEquals(8, marginReset.spanned.getSpans(0, marginReset.spanned.length,
            LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java).single().insetPx)
        val paddingReset = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin-right:12px;padding-right:8px;padding:0">Reset padding only</p>""", 1f,
        )
        assertEquals(12, paddingReset.spanned.getSpans(0, paddingReset.spanned.length,
            LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java).single().insetPx)
        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p class="reader-paragraph">Stylesheet inset</p>""", 1f,
            additionalCss = ".reader-paragraph { margin-right: 12px; padding-right: 8px; }",
        )
        assertEquals(20, stylesheet.spanned.getSpans(0, stylesheet.spanned.length,
            LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java).single().insetPx)
        val zeroPercent = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin-right:0%;padding-right:0%">Zero percent</p>""", 1f,
        )
        assertTrue(zeroPercent.spanned.getSpans(0, zeroPercent.spanned.length,
            LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java).isEmpty())
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p>before <span style="margin-right:12px">inline</span> after</p>""", 1f,
        )
        assertEquals("html-css-property-unsupported", inline.unsupportedReason)
    }

    @Test
    fun nativeCssRightInsetsFlowFromProfileProjectionIntoMeasuredCanvasColumns() {
        val text = "A long profile-styled paragraph proves that the right margin and padding reduce the actual StaticLayout line width."
        val html = """<p class="reader-paragraph">$text</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(listOf(
            ".reader-paragraph" to "margin-right:24px; padding-right:12px;",
        )))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html, density = 1f, additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
            parsedOverride = parsed,
        )
        val plain = LegadoPageHtmlLayoutProducer.produce(
            html = html, paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(), visibleWidthPx = 240,
        )
        assertTrue("profile right inset should reach Canvas: ${result.unsupportedReason}", result.isComplete)
        assertTrue(result.measuredLines.size > plain.measuredLines.size)
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains(text))
    }

    @Test
    fun userReaderCssIsAppliedToNativeHtmlSpansWithoutChangingSourceOffsets() {
        val html = """<p class="reader-paragraph">Profile styled</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html, 1f,
            additionalCss = """.reader-paragraph { color: #123456; font-weight: 700; }""",
        )
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("Profile styled", parsed.spanned.toString().trim())
        val colors = parsed.spanned.getSpans(0, parsed.spanned.length,
            android.text.style.ForegroundColorSpan::class.java)
        assertEquals(android.graphics.Color.rgb(18, 52, 86), colors.single().foregroundColor)
        val map = requireNotNull(parsed.sourceLayoutMap)
        val sourceStart = html.indexOf("Profile")
        assertEquals(0, map.sourceToLayout(sourceStart))
        assertEquals(sourceStart, map.layoutToSource(0))
    }

    @Test
    fun unsupportedUserReaderCssKeepsNativeLayoutFailClosed() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p class="reader-paragraph">Profile styled</p>""", 1f,
            additionalCss = """.reader-paragraph { padding: 8px; }""",
        )
        assertTrue(parsed.unsupportedReason != null)
    }

    @Test
    fun cssFontFamilyFallsThroughQuotedUnavailableFamilyToNextSupportedFamily() {
        val html = """<span style="font-family:'Missing, Custom', monospace">Fallback</span>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val paint = TextPaint()
        parsed.spanned.getSpans(
            0, parsed.spanned.length, MetricAffectingSpan::class.java,
        ).forEach { it.updateMeasureState(paint) }
        assertEquals(
            android.graphics.Typeface.create("monospace", android.graphics.Typeface.NORMAL),
            paint.typeface,
        )
    }

    @Test
    fun obliqueFontFaceUsesOnlyTheResidualSkewWhenTheNearestFaceAngleDiffers() {
        val html = """
            <style>
                @font-face {
                    font-family: "Reader Oblique";
                    src: url("reader-oblique.ttf");
                    font-style: oblique 10deg;
                }
                .exact { font-family: "Reader Oblique"; font-style: oblique 10deg; }
                .requested { font-family: "Reader Oblique"; font-style: oblique 20deg; }
            </style>
            <span class="exact">Exact face</span>
            <span class="requested">Requested face</span>
        """.trimIndent()
        val face = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html, density = 1f,
            cssTypefaces = mapOf(LegadoPageCssFontResolver.obliqueFontFaceKey("Reader Oblique", 400, 10f) to face),
        )
        assertEquals(null, parsed.unsupportedReason)
        val exactStart = parsed.spanned.indexOf("Exact face")
        val exactPaint = TextPaint()
        parsed.spanned.getSpans(exactStart, exactStart + "Exact face".length, MetricAffectingSpan::class.java)
            .forEach { it.updateMeasureState(exactPaint) }
        assertEquals(android.graphics.Typeface.create(face, 400, false), exactPaint.typeface)
        assertEquals(0f, exactPaint.textSkewX, 0.001f)

        val requestedStart = parsed.spanned.indexOf("Requested face")
        val requestedPaint = TextPaint()
        parsed.spanned.getSpans(
            requestedStart, requestedStart + "Requested face".length, MetricAffectingSpan::class.java,
        ).forEach { it.updateMeasureState(requestedPaint) }
        assertEquals(android.graphics.Typeface.create(face, 400, false), requestedPaint.typeface)
        val expectedResidual = (-kotlin.math.tan(Math.toRadians(20.0)) +
            kotlin.math.tan(Math.toRadians(10.0))).toFloat()
        assertEquals(expectedResidual, requestedPaint.textSkewX, 0.001f)
    }

    @Test
    fun malformedQuotedCssFontFamilyRemainsFailClosed() {
        val html = """<span style="font-family:'Missing, monospace">No partial fallback</span>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertTrue(parsed.unsupportedReason != null)
    }

    @Test
    fun embeddedClassCssProducesNativeColorAndWeightSpans() {
        val html = "<style>.poem { color: red; font-weight: bold; }</style><span class='poem'>Verse</span>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals("Verse", parsed.spanned.toString())
        assertEquals(null, parsed.unsupportedReason)
        assertEquals(android.graphics.Color.RED, parsed.spanned.getSpans(0, parsed.spanned.length,
            android.text.style.ForegroundColorSpan::class.java).single().foregroundColor)
        val paint = TextPaint()
        parsed.spanned.getSpans(0, parsed.spanned.length, MetricAffectingSpan::class.java)
            .forEach { it.updateMeasureState(paint) }
        assertEquals(android.graphics.Typeface.BOLD, paint.typeface.style)
    }

    @Test
    fun unsupportedLayoutCssAndExternalStylesheetsFailClosed() {
        val unsupported = listOf(
            "<p style='margin-left:12px;color:red'>styled</p>",
            "<link rel='stylesheet' href='reader.css'><p>styled</p>",
            "<span class='poem'>unstyled class</span>",
            "<span style='font-variant-caps:all-small-caps;font-feature-settings:\"liga\" 1'>Mixed features</span>",
            "<span style='font-style:oblique 31deg'>Unsupported angle</span>",
        )
        unsupported.forEach { html ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
            assertTrue("Unsupported CSS must remain fail-closed: " + html, parsed.unsupportedReason != null)
        }
    }

    @Test
    fun cssObliqueFontStyleMapsToTextSkewWithoutUsingItalicTypeface() {
        val html = """
            <span style="font-style:oblique">Default <span style="font-style:normal">Normal</span></span>
            <span style="font-style:oblique -10deg">Negative</span>
            <span style="font-style:italic">Italic</span>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned
        fun paintFor(label: String): TextPaint {
            val start = text.indexOf(label)
            return TextPaint().also { paint ->
                text.getSpans(start, start + label.length, MetricAffectingSpan::class.java)
                    .forEach { it.updateMeasureState(paint) }
            }
        }
        val defaultOblique = paintFor("Default")
        assertEquals((-kotlin.math.tan(Math.toRadians(14.0))).toFloat(), defaultOblique.textSkewX, 0.001f)
        assertEquals(0, (defaultOblique.typeface?.style ?: 0) and android.graphics.Typeface.ITALIC)
        val negativeOblique = paintFor("Negative")
        assertEquals(kotlin.math.tan(Math.toRadians(10.0)).toFloat(), negativeOblique.textSkewX, 0.001f)
        val italic = paintFor("Italic")
        assertEquals(0f, italic.textSkewX, 0.001f)
        assertTrue(((italic.typeface?.style ?: 0) and android.graphics.Typeface.ITALIC) != 0)
        val normal = paintFor("Normal")
        assertEquals(0f, normal.textSkewX, 0.001f)
        assertEquals(0, (normal.typeface?.style ?: 0) and android.graphics.Typeface.ITALIC)
    }

    @Test
    fun cssFontVariantCapsModesReachNativeTypefaceMetrics() {
        val variants = listOf(
            "font-variant:small-caps" to "'smcp' 1",
            "font-variant-caps:all-small-caps" to "'smcp' 1, 'c2sc' 1",
            "font-variant-caps:petite-caps" to "'pcap' 1",
            "font-variant-caps:all-petite-caps" to "'pcap' 1, 'c2pc' 1",
            "font-variant-caps:unicase" to "'unic' 1",
            "font-variant-caps:titling-caps" to "'titl' 1",
            "font-variant-caps:normal" to "normal",
        )
        val html = variants.mapIndexed { index, (style, _) ->
            "<span style='$style'>$index</span>"
        }.joinToString("")
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned
        variants.forEachIndexed { index, (_, expected) ->
            val start = text.indexOf(index.toString())
            val paint = TextPaint()
            text.getSpans(start, start + 1, MetricAffectingSpan::class.java)
                .forEach { it.updateMeasureState(paint) }
            assertEquals(expected, paint.fontFeatureSettings)
        }
    }

    @Test
    fun cssVerticalAlignSuperAndSubReachNativeBaselineMetrics() {
        val html = "<span style='vertical-align:super'>2</span><span style='vertical-align:sub'>2</span>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(parsed.spanned.getSpans(
            0, parsed.spanned.length, android.text.style.SuperscriptSpan::class.java,
        ).isNotEmpty())
        assertTrue(parsed.spanned.getSpans(
            0, parsed.spanned.length, android.text.style.SubscriptSpan::class.java,
        ).isNotEmpty())
        val paint = TextPaint().apply { textSize = 20f }
        val superSpan = parsed.spanned.getSpans(0, 1, android.text.style.SuperscriptSpan::class.java).single()
        superSpan.updateMeasureState(paint)
        val superShift = paint.baselineShift
        paint.baselineShift = 0
        val subSpan = parsed.spanned.getSpans(1, 2, android.text.style.SubscriptSpan::class.java).single()
        subSpan.updateMeasureState(paint)
        assertTrue(superShift != 0)
        assertTrue(paint.baselineShift != 0)
        assertTrue(superShift * paint.baselineShift < 0)
    }

    @Test
    fun normalCssLineHeightIsAcceptedAsTheNativeDefault() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<p style='line-height:normal'>Normal line height</p>", density = 1f,
        )
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(parsed.spanned.getSpans(
            0, parsed.spanned.length, android.text.style.LineHeightSpan::class.java,
        ).isEmpty())
    }

    @Test
    fun cssLineHeightChangesMeasuredNativeLineMetrics() {
        val html = "<p style='font-size:20px;line-height:2'>First<br>Second</p>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(parsed.spanned.getSpans(
            0, parsed.spanned.length, android.text.style.LineHeightSpan::class.java,
        ).isNotEmpty())
        val paint = TextPaint().apply { textSize = 16f; density = 1f }
        val layout = android.text.StaticLayout.Builder.obtain(
            parsed.spanned, 0, parsed.spanned.length, paint, 320,
        ).setIncludePad(false).build()
        assertTrue("line-height:2 should expand the line box", layout.getLineBottom(0) - layout.getLineTop(0) >= 36)
    }

    @Test
    fun cssLetterSpacingIsAppliedAsEmAfterTheResolvedFontSize() {
        val html = """
            <span style='font-size:20px;letter-spacing:2px'>Wide</span>
            <span style='letter-spacing:-0.05em'>Tight</span>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned
        val wideStart = text.indexOf("Wide")
        val widePaint = TextPaint()
        text.getSpans(wideStart, wideStart + 4, MetricAffectingSpan::class.java)
            .forEach { it.updateMeasureState(widePaint) }
        assertEquals(20f, widePaint.textSize, 0.01f)
        assertEquals(0.1f, widePaint.letterSpacing, 0.001f)
        val tightStart = text.indexOf("Tight")
        val tightPaint = TextPaint().apply { textSize = 20f }
        text.getSpans(tightStart, tightStart + 5, MetricAffectingSpan::class.java)
            .forEach { it.updateMeasureState(tightPaint) }
        assertEquals(-0.05f, tightPaint.letterSpacing, 0.001f)
    }

    @Test
    fun numericCssFontWeightsArePreservedByNativeTypefaceSpans() {
        val html = """
            <span style='font-family:"Reader Weight";font-weight:500'>Medium</span>
            <span style='font-family:"Reader Weight";font-weight:800'>Heavy</span>
        """.trimIndent()
        val medium = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
        val heavy = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html,
            density = 1f,
            cssTypefaces = mapOf(
                LegadoPageCssFontResolver.fontFaceKey("Reader Weight", 500, false) to medium,
                LegadoPageCssFontResolver.fontFaceKey("Reader Weight", 800, false) to heavy,
            ),
        )
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned
        val mediumStart = text.indexOf("Medium")
        val mediumPaint = TextPaint()
        text.getSpans(mediumStart, mediumStart + 6, MetricAffectingSpan::class.java)
            .forEach { it.updateMeasureState(mediumPaint) }
        assertEquals(500, mediumPaint.typeface.weight)
        val heavyStart = text.indexOf("Heavy")
        val heavyPaint = TextPaint()
        text.getSpans(heavyStart, heavyStart + 5, MetricAffectingSpan::class.java)
            .forEach { it.updateMeasureState(heavyPaint) }
        assertEquals(800, heavyPaint.typeface.weight)
    }

    @Test
    fun htmlHighlightParagraphInsetsSubtractExistingPageMarginsLikePinnedUpstream() {
        assertEquals(10, LegadoPageHtmlLayoutProducer.paragraphEdgeInsetPx(
            paddingPx = 12f, lineWidthPx = 300,
            pagePaddingLeftPx = 8, pagePaddingRightPx = 6,
        ))
        assertEquals(0, LegadoPageHtmlLayoutProducer.paragraphEdgeInsetPx(
            paddingPx = 12f, lineWidthPx = 300,
            pagePaddingLeftPx = 16, pagePaddingRightPx = 18,
        ))
        assertEquals(99, LegadoPageHtmlLayoutProducer.paragraphEdgeInsetPx(
            paddingPx = 80f, lineWidthPx = 100,
            pagePaddingLeftPx = 0, pagePaddingRightPx = 0,
        ))
        assertEquals(299, LegadoPageHtmlLayoutProducer.paragraphEdgeInsetPx(
            paddingPx = Float.MAX_VALUE, lineWidthPx = 300,
            pagePaddingLeftPx = 0, pagePaddingRightPx = 0,
        ))
    }

    @Test
    fun supportedCssPublishesNativeStyledColumns() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = "<span style='color:#ff0000;background-color:#00ff00;font-size:24px;font-weight:bold'>Styled</span>",
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
        )
        assertTrue("Supported inline CSS should use native spans: " + result.unsupportedReason, result.isComplete)
        val column = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().first()
        assertEquals(android.graphics.Color.RED, column.textColor ?: 0)
        assertEquals(android.graphics.Color.GREEN, column.backgroundColor ?: 0)
        assertEquals(24f, column.textSizePx, 0.5f)
        assertTrue(column.isBold)
    }
    @Test
    fun lastAndNthLastStructuralSelectorsMatchTheCompleteSiblingSet() {
        val html = "<style>.item:last-child { color: red; } .item:nth-last-child(2) { background-color: #00ff00; } .item:only-of-type { font-weight: bold; }</style>" +
            "<div><span class='item'>first</span><span class='item'>second</span><span class='item'>last</span></div>" +
            "<section><span class='item'>only</span></section>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned
        val red = text.getSpans(0, text.length, android.text.style.ForegroundColorSpan::class.java)
            .single { text.subSequence(text.getSpanStart(it), text.getSpanEnd(it)).toString() == "last" }
        assertEquals(android.graphics.Color.RED, red.foregroundColor)
        val green = text.getSpans(0, text.length, android.text.style.BackgroundColorSpan::class.java)
            .single { text.subSequence(text.getSpanStart(it), text.getSpanEnd(it)).toString() == "second" }
        assertEquals(android.graphics.Color.GREEN, green.backgroundColor)
        val paint = TextPaint()
        val onlyStart = text.indexOf("only")
        text.getSpans(onlyStart, onlyStart + 4, MetricAffectingSpan::class.java).forEach {
            it.updateMeasureState(paint)
        }
        assertEquals(android.graphics.Typeface.BOLD, paint.typeface.style)
    }


    @Test
    fun externalStylesheetIsAppliedBeforeNativeColumnMeasurementWithOriginalSourceOffsets() {
        val html = """<link rel="stylesheet" href="theme.css"><p class="headline">External</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html,
            density = 1f,
            externalStylesheets = mapOf("theme.css" to ".headline { color: #ff0000; font-weight: bold; }"),
        )
        val start = parsed.spanned.toString().indexOf("External")
        val colors = parsed.spanned.getSpans(
            start, start + "External".length,
            android.text.style.ForegroundColorSpan::class.java,
        )
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertEquals(html.indexOf("External"), parsed.sourceLayoutMap?.layoutToSource(start))
    }


    @Test
    fun inlineStyleImportsAndFontFaceUseResolvedResourcesWithoutChangingSourceOffsets() {
        val rawCss = """
            @import "reader-theme.css";
            @font-face { font-family: "Reader Fixture"; src: url("fixture.ttf"); }
            p { font-family: "Reader Fixture"; font-weight: bold; color: #ff0000; }
        """.trimIndent()
        val html = "<style>$rawCss</style><p>Font sample</p>"
        val font = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
        val expandedCss = rawCss.replace("""@import "reader-theme.css";""", "")
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html,
            density = 1f,
            externalStylesheets = mapOf(
                LegadoPageExternalStylesheetResolver.inlineStylesheetKey(rawCss) to expandedCss,
            ),
            cssTypefaces = mapOf(
                LegadoPageCssFontResolver.fontFaceKey("Reader Fixture", 400, false) to font,
                LegadoPageCssFontResolver.fontFaceKey("Reader Fixture", 700, false) to font,
            ),
        )
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("Font sample", parsed.spanned.toString().trim())
        val start = parsed.spanned.toString().indexOf("Font sample")
        val paint = TextPaint()
        parsed.spanned.getSpans(start, start + "Font sample".length, MetricAffectingSpan::class.java)
            .forEach { it.updateMeasureState(paint) }
        assertEquals(android.graphics.Typeface.BOLD, paint.typeface.style)
        assertEquals(html.indexOf("Font sample"), parsed.sourceLayoutMap?.layoutToSource(start))
    }

    @Test
    fun nativeBlockInsetsBecomeMeasuredLeadingMarginAndFirstLastLineSpacing() {
        val html = """<style>p { margin-left: 12px; padding-left: 4px; margin-top: 6px; padding-bottom: 8px; }</style><p>Inset block</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val start = parsed.spanned.indexOf("Inset block")
        val end = start + "Inset block".length
        val margins = parsed.spanned.getSpans(start, end, android.text.style.LeadingMarginSpan::class.java)
        assertTrue(margins.filterIsInstance<android.text.style.LeadingMarginSpan.Standard>()
            .any { it.getLeadingMargin(false) == 16 })
        val insetSpan = parsed.spanned.getSpans(start, end, android.text.style.LineHeightSpan::class.java).single()
        val metrics = android.graphics.Paint.FontMetricsInt().apply { top = -20; ascent = -18; descent = 5; bottom = 7 }
        insetSpan.chooseHeight(parsed.spanned, start, end, 0, 0, metrics)
        assertEquals(-24, metrics.ascent)
        assertEquals(-26, metrics.top)
        assertEquals(13, metrics.descent)
        assertEquals(15, metrics.bottom)
    }

    @Test
    fun blockInsetsOnInlineElementsRemainFailClosed() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<span style="margin-left: 8px">Inline inset</span>""", density = 1f,
        )
        assertTrue(parsed.unsupportedReason != null)
    }

    @Test
    fun oversizedCssMetricValuesRemainFailClosed() {
        val invalid = listOf(
            "<span style='line-height:999999px'>Too tall</span>",
            "<span style='letter-spacing:999999px'>Too wide</span>",
            "<span style='font-size:999999px'>Too large</span>",
            "<span style='font-size:4096em'>Relative size too large</span>",
            "<span style='line-height:100em'>Relative line height too large</span>",
            "<span style='letter-spacing:100em'>Relative spacing too large</span>",
            "<span style='vertical-align:top'>Unsupported alignment</span>",
        )
        invalid.forEach { html ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
            assertTrue("Unbounded CSS metrics must fail closed: " + html, parsed.unsupportedReason != null)
        }
    }


    @Test
    fun cssWordSpacingIsAppliedToNativeTextPaintAfterFontSizeAndPreservesSourceOffsets() {
        if (android.os.Build.VERSION.SDK_INT < 26) return
        val html = """
            <span style='font-size:20px;word-spacing:2px'>Wide words</span>
            <span style='font-size:20px;word-spacing:0.1em'>Em words</span>
            <span style='word-spacing:normal'>Normal</span>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned
        fun paintFor(value: String): TextPaint {
            val start = text.indexOf(value)
            return TextPaint().apply {
                textSize = 16f
                text.getSpans(start, start + value.length, MetricAffectingSpan::class.java)
                    .forEach { it.updateMeasureState(this) }
            }
        }
        val pixelPaint = paintFor("Wide words")
        assertEquals(20f, pixelPaint.textSize, 0.01f)
        assertEquals(2f, pixelPaint.wordSpacing, 0.01f)
        val emPaint = paintFor("Em words")
        assertEquals(20f, emPaint.textSize, 0.01f)
        assertEquals(2f, emPaint.wordSpacing, 0.01f)
        assertEquals(0f, paintFor("Normal").wordSpacing, 0.01f)
        val map = requireNotNull(parsed.sourceLayoutMap)
        val sourceStart = html.indexOf("Wide words")
        assertEquals(sourceStart, map.layoutToSource(map.sourceToLayout(sourceStart)!!))

        val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<span style='word-spacing:calc(1px + 1px)'>Unsafe</span>", density = 1f,
        )
        assertTrue(unsupported.unsupportedReason != null)
    }


    @Test
    fun cssFontFeatureSettingsUseBoundedOpenTypeTagsForMeasureAndDraw() {
        val html = """
            <span style="font-feature-settings:'liga' 0, 'kern' on">Features</span>
            <span style="font-feature-settings:normal">Normal</span>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned
        val start = text.indexOf("Features")
        val featurePaint = TextPaint()
        text.getSpans(start, start + 8, MetricAffectingSpan::class.java)
            .forEach { it.updateMeasureState(featurePaint) }
        assertEquals("'liga' 0, 'kern' 1", featurePaint.fontFeatureSettings)
        val drawPaint = TextPaint()
        text.getSpans(start, start + 8, MetricAffectingSpan::class.java)
            .forEach { it.updateDrawState(drawPaint) }
        assertEquals(featurePaint.fontFeatureSettings, drawPaint.fontFeatureSettings)
        val normalStart = text.indexOf("Normal")
        val normalPaint = TextPaint()
        text.getSpans(normalStart, normalStart + 6, MetricAffectingSpan::class.java)
            .forEach { it.updateMeasureState(normalPaint) }
        assertEquals(null, normalPaint.fontFeatureSettings)
        val normalDrawPaint = TextPaint()
        text.getSpans(normalStart, normalStart + 6, MetricAffectingSpan::class.java)
            .forEach { it.updateDrawState(normalDrawPaint) }
        assertEquals(null, normalDrawPaint.fontFeatureSettings)
        val map = requireNotNull(parsed.sourceLayoutMap)
        val sourceStart = html.indexOf("Features")
        assertEquals(sourceStart, map.layoutToSource(map.sourceToLayout(sourceStart)!!))

        listOf(
            "font-feature-settings:'bad' 1",
            "font-feature-settings:'liga' 65536",
            "font-feature-settings:'liga' 1, 'liga' 0",
            "font-feature-settings:calc(1)",
        ).forEach { declaration ->
            val invalid = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                "<span style='$declaration'>Invalid</span>", density = 1f,
            )
            assertTrue(invalid.unsupportedReason != null)
        }
    }


    @Test
    fun nativeTextDecorationOverridesTagSoupDecorationOnTheSameElement() {
        val html = "<p><u>Plain</u> <s>Emphasized</s></p>"
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(
                ".reader-root u" to "text-decoration: none;",
                ".reader-root s" to "text-decoration: underline;",
            ),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html,
            density = 1f,
            additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        val plainStart = html.indexOf("Plain")
        val plainEnd = plainStart + "Plain".length
        val emphasizedStart = html.indexOf("Emphasized")
        val emphasizedEnd = emphasizedStart + "Emphasized".length
        val underlines = parsed.spanned.getSpans(
            0, parsed.spanned.length, android.text.style.UnderlineSpan::class.java,
        )
        val strikes = parsed.spanned.getSpans(
            0, parsed.spanned.length, android.text.style.StrikethroughSpan::class.java,
        )
        assertFalse(underlines.any {
            parsed.spanned.getSpanStart(it) == plainStart && parsed.spanned.getSpanEnd(it) == plainEnd
        })
        assertFalse(strikes.any {
            parsed.spanned.getSpanStart(it) == emphasizedStart && parsed.spanned.getSpanEnd(it) == emphasizedEnd
        })
        assertTrue(underlines.any {
            parsed.spanned.getSpanStart(it) == emphasizedStart && parsed.spanned.getSpanEnd(it) == emphasizedEnd
        })
        val sourceMap = requireNotNull(parsed.sourceLayoutMap)
        assertEquals(plainStart, sourceMap.layoutToSource(sourceMap.sourceToLayout(plainStart)!!))
    }

    @Test
    fun importantReaderCssProfileFlowsThroughPreferencesSanitizerAndNativeCascade() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("reader_css_profiles", android.content.Context.MODE_PRIVATE)
        val hadOriginal = prefs.contains("profiles_v1")
        val original = prefs.getString("profiles_v1", null)
        try {
            val profiles = org.json.JSONArray().put(
                org.json.JSONObject()
                    .put("id", "important-profile")
                    .put("name", "Important profile")
                    .put("note", "")
                    .put("enabled", true)
                    .put(
                        "rules",
                        org.json.JSONArray().put(
                            org.json.JSONObject()
                                .put("name", "Priority rule")
                                .put("note", "")
                                .put("selector", ".reader-paragraph")
                                .put("css", "color: #0000ff ! important;"),
                        ),
                    ),
            )
            assertTrue(prefs.edit().putString("profiles_v1", profiles.toString()).commit())
            val css = requireNotNull(ReaderCssDocument.nativeCss(context))
            val html = """
                <style>#specific { color: #ff0000; }</style>
                <p id="specific" class="reader-paragraph">Stylesheet important</p>
                <p id="inline" class="reader-paragraph" style="color: #ff0000 !important">Inline important</p>
            """.trimIndent()
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                html = html,
                density = 1f,
                additionalCss = css,
            )
            assertEquals(null, parsed.unsupportedReason)
            val text = parsed.spanned.toString()

            fun colorsFor(value: String): List<Int> {
                val start = text.indexOf(value)
                assertTrue(start >= 0)
                return parsed.spanned.getSpans(
                    start, start + value.length,
                    android.text.style.ForegroundColorSpan::class.java,
                ).map { it.foregroundColor }
            }

            assertTrue(colorsFor("Stylesheet important").contains(android.graphics.Color.BLUE))
            assertFalse(colorsFor("Stylesheet important").contains(android.graphics.Color.RED))
            assertTrue(colorsFor("Inline important").contains(android.graphics.Color.RED))
            assertFalse(colorsFor("Inline important").contains(android.graphics.Color.BLUE))
            val map = requireNotNull(parsed.sourceLayoutMap)
            val sourceStart = html.indexOf("Stylesheet important")
            assertEquals(sourceStart, map.layoutToSource(map.sourceToLayout(sourceStart)!!))
        } finally {
            val editor = prefs.edit()
            if (hadOriginal) editor.putString("profiles_v1", original) else editor.remove("profiles_v1")
            assertTrue(editor.commit())
        }
    }

    @Test
    fun readerCssProfileFlowsThroughNativeProjectionParserAndHtmlColumnMetrics() {
        val html = """<p class="reader-paragraph">Styled words</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(
                ".reader-paragraph" to
                    "word-spacing: 2px; font-feature-settings: 'liga' 0, 'kern' 1; text-decoration: underline line-through;",
            ),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html,
            density = 1f,
            additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
            parsedOverride = parsed,
        )
        assertTrue(result.isComplete)
        val styled = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().first { it.text == "S" }
        assertEquals(2f, styled.wordSpacingPx, 0.01f)
        assertEquals("'liga' 0, 'kern' 1", styled.fontFeatureSettings)
        assertTrue(styled.isUnderline)
        assertTrue(styled.isStrikeThrough)
        val map = requireNotNull(result.sourceLayoutMap)
        val sourceStart = html.indexOf("Styled")
        assertEquals(sourceStart, map.layoutToSource(map.sourceToLayout(sourceStart)!!))
    }


    @Test
    fun explicitTextTransformNoneFlowsThroughNativeCssProjectionIntoCanvasColumns() {
        val html = """<p class="reader-paragraph">Preserve Source Glyphs</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-transform:none;"),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html,
            density = 1f,
            additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("Preserve Source Glyphs", parsed.spanned.toString().trim())
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
            parsedOverride = parsed,
        )
        assertTrue("text-transform:none must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("Preserve Source Glyphs"))
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

    @Test
    fun explicitUnicodeBidiNormalFlowsFromCssProfileIntoCanvasColumns() {
        val html = """<p class="reader-paragraph">Normal Unicode Bidi Flow</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "unicode-bidi:normal; direction:ltr;"),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html, density = 1f, additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("Normal Unicode Bidi Flow", parsed.spanned.toString().trim())
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 300, imageStyle = null, imageSizes = emptyMap(),
            visibleWidthPx = 300, parsedOverride = parsed,
        )
        assertTrue("unicode-bidi:normal must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("Normal Unicode Bidi Flow"))
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

    @Test
    fun horizontalTextOrientationMixedFlowsFromCssProfileIntoCanvasColumns() {
        val html = """<p class="reader-paragraph">Horizontal Text Orientation</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "writing-mode:horizontal-tb; text-orientation:mixed;"),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html, density = 1f, additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("Horizontal Text Orientation", parsed.spanned.toString().trim())
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 300, imageStyle = null, imageSizes = emptyMap(),
            visibleWidthPx = 300, parsedOverride = parsed,
        )
        assertTrue("horizontal text-orientation:mixed must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("Horizontal Text Orientation"))
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

    @Test
    fun textAlignLastAutoFlowsFromCssProfileIntoCanvasColumns() {
        val html = """<p class="reader-paragraph">Automatic Last Line Alignment</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-align:justify; text-align-last:auto;"),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html, density = 1f, additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 180, imageStyle = null, imageSizes = emptyMap(),
            visibleWidthPx = 180, parsedOverride = parsed,
        )
        assertTrue("text-align-last:auto must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("Automatic Last Line Alignment"))
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

    @Test
    fun textEmphasisStyleNoneFlowsFromCssProfileIntoCanvasColumns() {
        val html = """<p class="reader-paragraph">No Text Emphasis Marks</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "text-emphasis-style:none;"),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html, density = 1f, additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(),
            visibleWidthPx = 240, parsedOverride = parsed,
        )
        assertTrue("text-emphasis-style:none must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("No Text Emphasis Marks"))
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

    @Test
    fun noShadowAndZeroBorderDefaultsFlowFromCssProfileIntoCanvasColumns() {
        val html = """<p class="reader-paragraph">No Shadow Zero Border Defaults</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "box-shadow:none; border-radius:0; border-width:0px;"),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html, density = 1f, additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 260, imageStyle = null, imageSizes = emptyMap(),
            visibleWidthPx = 260, parsedOverride = parsed,
        )
        assertTrue("box decoration defaults must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("No Shadow Zero Border Defaults"))
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

    @Test
    fun backgroundImageNoneFlowsFromCssProfileIntoCanvasColumns() {
        val html = """<p class="reader-paragraph">No Background Image Layer</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to "background-image:none;"),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html, density = 1f, additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(),
            visibleWidthPx = 240, parsedOverride = parsed,
        )
        assertTrue("background-image:none must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("No Background Image Layer"))
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

    @Test
    fun backgroundImageLayerDefaultsFlowFromCssProfileIntoCanvasColumns() {
        val html = """<p class="reader-paragraph">No Background Image Layer</p>"""
        val css = requireNotNull(ReaderCssDocument.renderNativeRules(
            listOf(".reader-paragraph" to
                "background-image:none; background-repeat:repeat; background-position:0% 0%; " +
                    "background-size:auto; background-attachment:scroll; background-origin:padding-box;"),
        ))
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = html, density = 1f, additionalCss = css,
        )
        assertEquals(null, parsed.unsupportedReason)
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = html,
            paint = TextPaint().apply { textSize = 20f; density = 1f },
            chapterStartUtf16 = 0, paragraphNumber = 1, topPx = 0f,
            lineWidthPx = 240, imageStyle = null, imageSizes = emptyMap(),
            visibleWidthPx = 240, parsedOverride = parsed,
        )
        assertTrue("background layer defaults must remain Canvas eligible: ${result.unsupportedReason}", result.isComplete)
        val rendered = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>().joinToString("") { it.text }
        assertTrue(rendered.contains("No Background Image Layer"))
        assertEquals(html.length, result.sourceLayoutMap?.sourceLengthUtf16)
    }

}
