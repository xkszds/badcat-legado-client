package app.badcat.client.runtime

import android.text.TextPaint
import android.text.style.ImageSpan
import android.text.style.LeadingMarginSpan
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageHtmlSpannedParserTest {
    @Test
    fun imageSourceAndAltExtractionIgnoreInertAndForeignMarkup() {
        val html = """
            <!-- <img src="cover.png" alt="comment"> -->
            <script>const fake = '<img src="cover.png" alt="script">';</script>
            <style>.fake::before { content: '<img src="cover.png">'; }</style>
            <template>
                <img src="cover.png" alt="template">
                <template><img src="nested.png" alt="nested"></template>
            </template>
            <noscript><img src="cover.png" alt="noscript"></noscript>
            <svg><img src="cover.png" alt="svg"></svg>
            <math><img src="cover.png" alt="math"></math>
            <img src="cover.png" alt="visible first">
            <img src="cover.png" alt="visible second">
            <img src="other.png" alt="other">
        """.trimIndent()

        assertEquals(
            listOf("cover.png", "other.png"),
            LegadoPageHtmlSpannedParser.collectImageSources(listOf(html)),
        )
        assertEquals(
            mapOf(
                "cover.png" to listOf("visible first", "visible second"),
                "other.png" to listOf("other"),
            ),
            LegadoPageHtmlSpannedParser.collectImageAltTexts(html),
        )
    }

    @Test
    fun imageSpanSourceAndDrawableUseSharedHtml5AttributeSemantics() {
        val html = """<img src="covers&sol;first.png" alt="First"><img src="literal&amp;sol;second.png" alt="Second">"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html,
            density = 1f,
            imageSizes = mapOf(
                "covers/first.png" to LegadoPageImageSize(120, 60),
                "literal&sol;second.png" to LegadoPageImageSize(80, 40),
            ),
            visibleWidthPx = 300,
        )
        val images = parsed.spanned.getSpans(0, parsed.spanned.length, ImageSpan::class.java)
            .sortedBy { parsed.spanned.getSpanStart(it) }

        assertEquals(null, parsed.unsupportedReason)
        assertTrue(parsed.sourceLayoutMap != null)
        assertEquals(listOf("covers/first.png", "literal&sol;second.png"), images.map { it.source })
        assertEquals(listOf(120, 80), images.map { it.drawable.bounds.width() })
        assertEquals(listOf(60, 40), images.map { it.drawable.bounds.height() })
        assertEquals(
            mapOf(
                "covers/first.png" to listOf("First"),
                "literal&sol;second.png" to listOf("Second"),
            ),
            parsed.imageAltTexts,
        )
    }

    @Test
    fun imageAttributesUseSharedHtmlEntityAndDuplicateAttributeSemantics() {
        val html = """
            <img src="covers&sol;first&#46;png" alt="A &amp; B">
            <img src="covers&#47;first.png" alt="Second">
            <img src="duplicate.png" src="ignored.png" alt="First attribute wins">
        """.trimIndent()

        assertEquals(
            listOf("covers/first.png", "duplicate.png"),
            LegadoPageHtmlSpannedParser.collectImageSources(listOf(html)),
        )
        assertEquals(
            mapOf(
                "covers/first.png" to listOf("A & B", "Second"),
                "duplicate.png" to listOf("First attribute wins"),
            ),
            LegadoPageHtmlSpannedParser.collectImageAltTexts(html),
        )
    }

    @Test
    fun cssAttributeDetectionIgnoresCommentsRawTextTemplatesAndForeignContent() {
        val inertOnly = """
            <!-- <p class="comment-only" id="fake" style="color:red">ignored</p> -->
            <script>const fake = '<p class="script-only" id="fake" style="color:red">';</script>
            <template>
                <p class="template-only" id="fake" style="color:red">ignored</p>
                <svg><g class="svg-only" id="fake" style="color:red"></g></svg>
                <math><mi class="math-only" id="fake" style="color:red"></mi></math>
            </template>
            <p>Visible text</p>
        """.trimIndent()
        val parsedInertOnly = LegadoPageHtmlSpannedParser.parseWithSourceMap(inertOnly, density = 1f)
        assertEquals(null, parsedInertOnly.unsupportedReason)

        val activeClassWithoutStylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p class="active-class">Visible text</p>""",
            density = 1f,
        )
        assertEquals("html-class-without-embedded-css", activeClassWithoutStylesheet.unsupportedReason)
    }

    @Test
    fun externalSvgImageRemainsEligibleForNativeImageColumn() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p>Before <img src="diagram.svg" alt="Diagram"> after</p>""",
            density = 1f,
            imageSizes = mapOf("diagram.svg" to LegadoPageImageSize(240, 120)),
        )
        assertEquals(null, parsed.unsupportedReason)
        assertEquals(
            listOf("diagram.svg"),
            LegadoPageHtmlSpannedParser.collectImageSources(listOf("""<img src="diagram.svg" alt="Diagram">""")),
        )
    }

    @Test
    fun safeInlineSvgUsesNativeImageSpanAndPreservesOriginalSourceCoordinates() {
        val html = """<p>Before <svg xmlns="http://www.w3.org/2000/svg" width="24" height="12" viewBox="0 0 24 12"><title>Blue mark</title><rect x="1" y="1" width="22" height="10" fill="#336699"/></svg> after</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val image = parsed.spanned.getSpans(0, parsed.spanned.length, android.text.style.ImageSpan::class.java).single()
        val source = requireNotNull(image.source)
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(io.legado.app.utils.SvgUtils.isInlineSvgSource(source))
        assertEquals(
            listOf(source),
            LegadoPageHtmlSpannedParser.collectImageSources(listOf(html)).filter {
                io.legado.app.utils.SvgUtils.isInlineSvgSource(it)
            },
        )
        assertEquals(listOf("Blue mark"), parsed.imageAltTexts[source])
        val bitmap = io.legado.app.utils.SvgUtils.createBitmapFromInlineSvgSource(source, 48, 24)
        assertTrue(bitmap != null && bitmap.width > 0 && bitmap.height > 0)
        bitmap?.recycle()
        val svgStart = html.indexOf("<svg")
        val svgEnd = html.indexOf("</svg>") + "</svg>".length
        val map = requireNotNull(parsed.sourceLayoutMap)
        val placeholder = requireNotNull(map.sourceToLayout(svgStart))
        assertEquals(placeholder, map.sourceToLayout(svgEnd - 1))
        assertEquals(svgStart, map.layoutToSource(placeholder))
    }

    @Test
    fun unsafeInlineSvgAndSvgWithExternalCssRemainOnCompatibilityRenderer() {
        val unsafe = """<svg xmlns="http://www.w3.org/2000/svg"><script>alert(1)</script><path d="M0 0"/></svg>"""
        assertEquals("html-svg-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(unsafe, density = 1f).unsupportedReason)
        val textSvg = """<svg xmlns="http://www.w3.org/2000/svg" width="20" height="10"><text x="1" y="8">not native yet</text></svg>"""
        assertEquals(
            "html-svg-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(textSvg, density = 1f).unsupportedReason,
        )
        val css = """<style>svg path { fill: red; }</style><svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"><path d="M0 0L10 10"/></svg>"""
        assertEquals("html-svg-css-cascade-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(css, density = 1f).unsupportedReason)
    }

    @Test
    fun inlineSvgTitleAndDescriptionAreCombinedForCanvasAccessibility() {
        val html = """<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"><title>Sales chart</title><desc>Monthly revenue rises steadily.</desc><circle cx="5" cy="5" r="4"/></svg>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("Sales chart. Monthly revenue rises steadily.", parsed.imageAltTexts.values.single().single())

        val descriptionOnly = """<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"><desc>Decorative diagram description.</desc><circle cx="5" cy="5" r="4"/></svg>"""
        val descriptionParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(descriptionOnly, density = 1f)
        assertEquals(null, descriptionParsed.unsupportedReason)
        assertEquals("Decorative diagram description.", descriptionParsed.imageAltTexts.values.single().single())
    }

    @Test
    fun authoredInlineSvgCacheSchemeCannotBypassSvgAllowlist() {
        val html = """<img src="badcat-inline-svg:PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIxMCIgaGVpZ2h0PSIxMCI+PC9zdmc+">"""
        assertEquals(
            "html-svg-inline-source-forged",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f).unsupportedReason,
        )
        assertTrue(
            LegadoPageHtmlSpannedParser.collectImageSources(listOf(html))
                .none { io.legado.app.utils.SvgUtils.isInlineSvgSource(it) },
        )
    }

    @Test
    fun inlineSvgInsideInteractiveAnchorReportsUnsupportedNativeLayout() {
        val html = """<a href="https://example.test"><svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"><circle cx="5" cy="5" r="4"/></svg></a>"""
        assertEquals(
            "html-svg-interactive-wrapper-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f).unsupportedReason,
        )
    }

    @Test
    fun inlineSvgIntrinsicSizeIsBoundedBeforeChapterPagination() {
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" width="100000" height="100000" viewBox="0 0 100000 100000"><rect x="0" y="0" width="100000" height="100000"/></svg>"""
        val source = requireNotNull(io.legado.app.utils.SvgUtils.inlineSvgSource(svg))
        val size = requireNotNull(io.legado.app.utils.SvgUtils.getSizeFromInlineSvgSource(source))
        assertTrue(size.width <= 4096 && size.height <= 4096)
        assertTrue(size.width.toLong() * size.height.toLong() <= 4_194_304L)
    }

    @Test
    fun inlineSvgAggregateLimitFailsClosedAcrossHtmlBlocks() {
        val documents = (0 until 33).map { index ->
            """<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"><rect id="shape-$index" x="0" y="0" width="10" height="10"/></svg>"""
        }
        assertTrue(
            LegadoPageHtmlSpannedParser.collectImageSources(documents).single() ==
                LegadoPageHtmlSpannedParser.INLINE_SVG_RESOURCE_LIMIT_SENTINEL,
        )
    }

    @Test
    fun safeMathMlTokenRowsUseCanvasAndPreserveSourceCoordinates() {
        val inert = """<template><math><mi>x</mi></math><svg><path d="M0 0"/></svg></template><p>visible</p>"""
        assertEquals(null, LegadoPageHtmlSpannedParser.parseWithSourceMap(inert, density = 1f).unsupportedReason)

        val math = """<p>before</p><math xmlns="http://www.w3.org/1998/Math/MathML"><mrow><mi>x</mi><mo>+</mo><mn>1</mn></mrow></math><p>after</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(math, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(parsed.spanned.toString().contains("x+1"))
        val sourcePosition = math.indexOf("x</mi>")
        val layoutPosition = requireNotNull(requireNotNull(parsed.sourceLayoutMap).sourceToLayout(sourcePosition))
        assertEquals('x', parsed.spanned[layoutPosition])
        assertTrue(
            parsed.spanned.getSpans(
                layoutPosition, layoutPosition + 1, android.text.style.StyleSpan::class.java,
            ).any { it.style == android.graphics.Typeface.ITALIC },
        )
    }

    @Test
    fun mathMlSuperscriptAndSubscriptTokensUseNativeMetricSpans() {
        val html = """<math><msup><mi>x</mi><mn>2</mn></msup><mo>+</mo><msub><mi>a</mi><mi>i</mi></msub></math>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(parsed.sourceLayoutMap != null)

        val x = requireNotNull(requireNotNull(parsed.sourceLayoutMap).sourceToLayout(html.indexOf("x</mi>")))
        val two = requireNotNull(requireNotNull(parsed.sourceLayoutMap).sourceToLayout(html.indexOf("2</mn>")))
        val a = requireNotNull(requireNotNull(parsed.sourceLayoutMap).sourceToLayout(html.indexOf("a</mi>")))
        val i = requireNotNull(requireNotNull(parsed.sourceLayoutMap).sourceToLayout(html.indexOf("i</mi>", html.indexOf("<msub>"))))
        assertTrue(parsed.spanned.getSpans(two, two + 1, android.text.style.SuperscriptSpan::class.java).isNotEmpty())
        assertTrue(parsed.spanned.getSpans(i, i + 1, android.text.style.SubscriptSpan::class.java).isNotEmpty())
        assertTrue(parsed.spanned.getSpans(x, x + 1, android.text.style.SuperscriptSpan::class.java).isEmpty())
        assertTrue(parsed.spanned.getSpans(a, a + 1, android.text.style.SubscriptSpan::class.java).isEmpty())
        assertTrue(parsed.spanned.getSpans(i, i + 1, android.text.style.StyleSpan::class.java).any {
            it.style == android.graphics.Typeface.ITALIC
        })
    }

    @Test
    fun mathMlMfencedUsesDefaultParenthesesAndCommaWithSourceAnchors() {
        val html = """<math><mfenced><mi>a</mi><mi>b</mi></mfenced></math>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("(a,b)", parsed.spanned.toString())
        val map = requireNotNull(parsed.sourceLayoutMap)
        val text = parsed.spanned.toString()
        assertEquals(
            html.indexOf("<mfenced>") + "<mfenced>".length,
            map.layoutToSource(text.indexOf('(')),
        )
        assertEquals(
            html.indexOf("</mi>") + "</mi>".length,
            map.layoutToSource(text.indexOf(',')),
        )
        assertEquals(
            html.indexOf("</mfenced>") + "</mfenced>".length,
            map.layoutToSource(text.indexOf(')')),
        )

        val fraction = """<math><mfrac><mfenced><mi>a</mi><mi>b</mi></mfenced><mi>c</mi></mfrac></math>"""
        val fractionParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(fraction, density = 1f)
        assertEquals(null, fractionParsed.unsupportedReason)
        assertEquals("(a,b)⁄c", fractionParsed.spanned.toString())

        val oneChild = """<math><mfenced><mi>a</mi></mfenced></math>"""
        val oneParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(oneChild, density = 1f)
        assertEquals(null, oneParsed.unsupportedReason)
        assertEquals("(a)", oneParsed.spanned.toString())

        val threeChildren = """<math><mfenced><mi>a</mi> <mi>b</mi> <mi>c</mi></mfenced></math>"""
        val threeParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(threeChildren, density = 1f)
        assertEquals(null, threeParsed.unsupportedReason)
        assertEquals("(a, b, c)", threeParsed.spanned.toString())
        val threeMap = requireNotNull(threeParsed.sourceLayoutMap)
        val commaPositions = listOf(threeParsed.spanned.indexOf(','), threeParsed.spanned.indexOf(',', threeParsed.spanned.indexOf(',') + 1))
        val firstClose = threeChildren.indexOf("</mi>")
        val secondClose = threeChildren.indexOf("</mi>", firstClose + "</mi>".length)
        assertEquals(firstClose + "</mi>".length, threeMap.layoutToSource(commaPositions[0]))
        assertEquals(secondClose + "</mi>".length, threeMap.layoutToSource(commaPositions[1]))

        val groupedOperand = """<math><mfenced><mrow><mi>a</mi><mo>+</mo><mi>b</mi></mrow><mi>c</mi></mfenced></math>"""
        val groupedParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(groupedOperand, density = 1f)
        assertEquals(null, groupedParsed.unsupportedReason)
        assertEquals("(a+b,c)", groupedParsed.spanned.toString())

        val fractionOperand = """<math><mfenced><mfrac><mi>a</mi><mi>b</mi></mfrac><mi>c</mi></mfenced></math>"""
        val fractionOperandParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(fractionOperand, density = 1f)
        assertEquals(null, fractionOperandParsed.unsupportedReason)
        assertEquals("(a⁄b,c)", fractionOperandParsed.spanned.toString())

        val nestedRowOperand = """<math><mfenced><mrow><mrow><mi>a</mi></mrow><mi>b</mi></mrow><mi>c</mi></mfenced></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(nestedRowOperand, density = 1f).unsupportedReason,
        )

        val tooManyChildren = "<math><mfenced>" +
            List(33) { "<mi>x</mi>" }.joinToString("") +
            "</mfenced></math>"
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(tooManyChildren, density = 1f).unsupportedReason,
        )
        val emptyFence = """<math><mfenced></mfenced></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(emptyFence, density = 1f).unsupportedReason,
        )
        val customDelimiters = """<math><mfenced open="[" close="]"><mi>a</mi><mi>b</mi></mfenced></math>"""
        val customParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(customDelimiters, density = 1f)
        assertEquals(null, customParsed.unsupportedReason)
        assertEquals("[a,b]", customParsed.spanned.toString())
        val customMap = requireNotNull(customParsed.sourceLayoutMap)
        assertEquals(
            customDelimiters.indexOf("<mfenced") + customDelimiters.substring(customDelimiters.indexOf("<mfenced")).indexOf('>') + 1,
            customMap.layoutToSource(customParsed.spanned.indexOf('[')),
        )
        assertEquals(
            customDelimiters.indexOf("</mfenced>") + "</mfenced>".length,
            customMap.layoutToSource(customParsed.spanned.indexOf(']')),
        )

        val customSeparators = """<math><mfenced open="{" close="}" separators=";|"><mi>a</mi><mi>b</mi><mi>c</mi></mfenced></math>"""
        val separatorsParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(customSeparators, density = 1f)
        assertEquals(null, separatorsParsed.unsupportedReason)
        assertEquals("{a;b|c}", separatorsParsed.spanned.toString())

        val repeatedSeparator = """<math><mfenced separators=";:"><mi>a</mi><mi>b</mi><mi>c</mi><mi>d</mi></mfenced></math>"""
        assertEquals(
            "(a;b:c;d)",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(repeatedSeparator, density = 1f).spanned.toString(),
        )

        val oversizedDelimiter = """<math><mfenced open="123456789"><mi>a</mi></mfenced></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(oversizedDelimiter, density = 1f).unsupportedReason,
        )
    }

    @Test
    fun mathMlMspaceUsesBoundedReplacementAdvanceAndSourceAnchor() {
        val html = """<math><mi>a</mi><mspace width="0.5em"></mspace><mi>b</mi></math>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val marker = parsed.spanned.indexOf('\u200B')
        assertTrue(marker >= 0)
        val span = parsed.spanned.getSpans(
            marker, marker + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java,
        ).single()
        assertEquals(
            12,
            span.getSize(android.text.TextPaint().apply { textSize = 24f }, parsed.spanned, marker, marker + 1, null),
        )
        assertEquals(
            html.indexOf(">") + 1,
            requireNotNull(parsed.sourceLayoutMap).layoutToSource(marker),
        )
        val map = requireNotNull(parsed.sourceLayoutMap)
        assertEquals('a', parsed.spanned[requireNotNull(map.sourceToLayout(html.indexOf("a</mi>")))])
        assertEquals('b', parsed.spanned[requireNotNull(map.sourceToLayout(html.indexOf("b</mi>")))])

        val outsideMath = """<mspace width="2em"></mspace><math><mspace width="0.5em"></mspace></math>"""
        val outsideParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(outsideMath, density = 1f)
        assertEquals(null, outsideParsed.unsupportedReason)
        assertEquals(1, outsideParsed.spanned.toString().count { it == '\u200B' })
        val activeSpace = outsideParsed.spanned.indexOf('\u200B')
        assertEquals(
            12,
            outsideParsed.spanned.getSpans(
                activeSpace, activeSpace + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java,
            ).single().getSize(android.text.TextPaint().apply { textSize = 24f }, outsideParsed.spanned, activeSpace, activeSpace + 1, null),
        )

        val inertMath = """<template><math><mspace width="2em"></mspace></math></template><math><mspace width="0.5em"></mspace></math>"""
        val inertParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(inertMath, density = 1f)
        assertEquals(null, inertParsed.unsupportedReason)
        assertEquals(1, inertParsed.spanned.toString().count { it == '\u200B' })
        val inertActive = inertParsed.spanned.indexOf('\u200B')
        assertEquals(
            12,
            inertParsed.spanned.getSpans(
                inertActive, inertActive + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java,
            ).single().getSize(android.text.TextPaint().apply { textSize = 24f }, inertParsed.spanned, inertActive, inertActive + 1, null),
        )

        val selfClosing = """<math><mi>a</mi><mspace width="0.5em"/><mi>b</mi></math>"""
        val selfClosingParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(selfClosing, density = 1f)
        assertEquals(null, selfClosingParsed.unsupportedReason)
        val selfClosingMarker = selfClosingParsed.spanned.indexOf('\u200B')
        assertTrue(selfClosingMarker >= 0)
        val selfClosingMap = requireNotNull(selfClosingParsed.sourceLayoutMap)
        assertTrue(
            selfClosingMap.layoutToSource(selfClosingMarker) in
                selfClosing.indexOf("<mspace")..selfClosing.indexOf("/>"),
        )
        assertEquals(
            12,
            selfClosingParsed.spanned.getSpans(
                selfClosingMarker, selfClosingMarker + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java,
            ).single().getSize(android.text.TextPaint().apply { textSize = 24f }, selfClosingParsed.spanned, selfClosingMarker, selfClosingMarker + 1, null),
        )

        val namedSpacing = """<math><mspace width="thinmathspace"/></math>"""
        val namedParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(namedSpacing, density = 1f)
        assertEquals(null, namedParsed.unsupportedReason)
        val namedMarker = namedParsed.spanned.indexOf('\u200B')
        assertEquals(
            4,
            namedParsed.spanned.getSpans(
                namedMarker, namedMarker + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java,
            ).single().getSize(android.text.TextPaint().apply { textSize = 24f }, namedParsed.spanned, namedMarker, namedMarker + 1, null),
        )

        val adjacentSpaces = """<math><mi>a</mi><mspace width="0.5em"/><mspace width="1em"/><mi>b</mi></math>"""
        val adjacentParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(adjacentSpaces, density = 1f)
        assertEquals(null, adjacentParsed.unsupportedReason)
        val adjacentMarkers = adjacentParsed.spanned.toString().indices.filter {
            adjacentParsed.spanned[it] == '\u200B'
        }
        assertEquals(2, adjacentMarkers.size)
        val adjacentWidths = adjacentMarkers.map { position ->
            adjacentParsed.spanned.getSpans(
                position, position + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java,
            ).single().getSize(
                android.text.TextPaint().apply { textSize = 24f },
                adjacentParsed.spanned, position, position + 1, null,
            )
        }
        assertEquals(listOf(12, 24), adjacentWidths)
        val adjacentMap = requireNotNull(adjacentParsed.sourceLayoutMap)
        assertTrue(adjacentMap.layoutToSource(adjacentMarkers[0]) in adjacentSpaces.indexOf("<mspace")..adjacentSpaces.indexOf("/>"))
        val secondSpaceStart = adjacentSpaces.indexOf("<mspace", adjacentSpaces.indexOf("<mspace") + 1)
        assertTrue(adjacentMap.layoutToSource(adjacentMarkers[1]) in secondSpaceStart..adjacentSpaces.indexOf("/>", secondSpaceStart))

        val trailingWhitespace = """<math><mi>a</mi><mspace width="0.5em"/> <mi>b</mi></math>"""
        val whitespaceParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(trailingWhitespace, density = 1f)
        assertEquals(null, whitespaceParsed.unsupportedReason)
        val whitespaceMarker = whitespaceParsed.spanned.indexOf('\u200B')
        val whitespaceB = whitespaceParsed.spanned.indexOf('b')
        assertTrue(whitespaceMarker in 0 until whitespaceB)
        assertEquals(12, whitespaceParsed.spanned.getSpans(
            whitespaceMarker, whitespaceMarker + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java,
        ).single().getSize(
            android.text.TextPaint().apply { textSize = 24f },
            whitespaceParsed.spanned, whitespaceMarker, whitespaceMarker + 1, null,
        ))

        val fractionWithSpace = """<math><mfrac><mspace width="0.5em"/><mi>x</mi></mfrac></math>"""
        val fractionWithSpaceParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(fractionWithSpace, density = 1f)
        assertEquals(null, fractionWithSpaceParsed.unsupportedReason)
        assertEquals("\u200B⁄x", fractionWithSpaceParsed.spanned.toString())

        val rootWithSpace = """<math><mroot><mspace width="0.5em"/><mn>3</mn></mroot></math>"""
        val rootWithSpaceParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(rootWithSpace, density = 1f)
        assertEquals(null, rootWithSpaceParsed.unsupportedReason)
        assertEquals("root(\u200B,3)", rootWithSpaceParsed.spanned.toString())

        val fenceWithSpace = """<math><mfenced><mspace width="0.5em"/><mi>x</mi></mfenced></math>"""
        val fenceWithSpaceParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(fenceWithSpace, density = 1f)
        assertEquals(null, fenceWithSpaceParsed.unsupportedReason)
        assertEquals("(\u200B,x)", fenceWithSpaceParsed.spanned.toString())

        val unsupportedUnit = """<math><mi>a</mi><mspace width="2px"></mspace><mi>b</mi></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(unsupportedUnit, density = 1f).unsupportedReason,
        )
        val verticalSpace = """<math><mspace width="0.5em" height="2em" depth="0.5em"/></math>"""
        val verticalParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(verticalSpace, density = 1f)
        assertEquals(null, verticalParsed.unsupportedReason)
        val verticalMarker = verticalParsed.spanned.indexOf('\u200B')
        val verticalSpan = verticalParsed.spanned.getSpans(verticalMarker, verticalMarker + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java).single()
        val verticalPaint = android.text.TextPaint().apply { textSize = 24f }
        val verticalBaseMetrics = verticalPaint.fontMetricsInt
        val verticalMetrics = android.graphics.Paint.FontMetricsInt().apply {
            top = verticalBaseMetrics.top
            ascent = verticalBaseMetrics.ascent
            descent = verticalBaseMetrics.descent
            bottom = verticalBaseMetrics.bottom
            leading = verticalBaseMetrics.leading
        }
        assertEquals(12, verticalSpan.getSize(verticalPaint, verticalParsed.spanned, verticalMarker, verticalMarker + 1, verticalMetrics))
        assertTrue(verticalMetrics.ascent <= minOf(verticalBaseMetrics.ascent, -48))
        assertTrue(verticalMetrics.descent >= maxOf(verticalBaseMetrics.descent, 12))
        assertTrue(verticalMetrics.top <= verticalBaseMetrics.top)
        assertTrue(verticalMetrics.bottom >= verticalBaseMetrics.bottom)
        assertEquals(verticalBaseMetrics.leading, verticalMetrics.leading)

        val compactSpace = "<math><mspace height=\"0.25em\" depth=\"0.25em\"/></math>"
        val compactParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(compactSpace, density = 1f)
        assertEquals(null, compactParsed.unsupportedReason)
        val compactMarker = compactParsed.spanned.indexOf(0x200B.toChar())
        val compactPaint = android.text.TextPaint().apply { textSize = 24f }
        val compactBase = compactPaint.fontMetricsInt
        val compactMetrics = android.graphics.Paint.FontMetricsInt().apply {
            top = compactBase.top
            ascent = compactBase.ascent
            descent = compactBase.descent
            bottom = compactBase.bottom
            leading = compactBase.leading
        }
        compactParsed.spanned.getSpans(compactMarker, compactMarker + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java).single()
            .getSize(compactPaint, compactParsed.spanned, compactMarker, compactMarker + 1, compactMetrics)
        assertTrue(compactMetrics.ascent <= compactBase.ascent)
        assertTrue(compactMetrics.descent >= compactBase.descent)
        assertEquals(compactBase.top, compactMetrics.top)
        assertEquals(compactBase.bottom, compactMetrics.bottom)
        assertEquals(compactBase.leading, compactMetrics.leading)
        assertTrue(requireNotNull(verticalParsed.sourceLayoutMap).layoutToSource(verticalMarker) in verticalSpace.indexOf("<mspace")..verticalSpace.indexOf("/>"))

        val exSpace = """<math><mspace width="0.5ex" height="2ex" depth="0.5ex"/></math>"""
        val exParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(exSpace, density = 1f)
        assertEquals(null, exParsed.unsupportedReason)
        val exMarker = exParsed.spanned.indexOf(0x200B.toChar())
        val exPaint = android.text.TextPaint().apply { textSize = 24f }
        val exBounds = android.graphics.Rect()
        exPaint.getTextBounds("x", 0, 1, exBounds)
        val xHeight = exBounds.height().toFloat().takeIf { it > 0f } ?: exPaint.textSize * 0.5f
        val exMetrics = android.graphics.Paint.FontMetricsInt()
        val exSpan = exParsed.spanned.getSpans(
            exMarker, exMarker + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java,
        ).single()
        assertEquals(Math.round(xHeight * 0.5f), exSpan.getSize(exPaint, exParsed.spanned, exMarker, exMarker + 1, null))
        exSpan.getSize(exPaint, exParsed.spanned, exMarker, exMarker + 1, exMetrics)
        assertTrue(exMetrics.ascent <= -Math.round(xHeight * 2f))
        assertTrue(exMetrics.descent >= Math.round(xHeight * 0.5f))

        val heightOnly = """<math><mspace height="1em"/></math>"""
        val heightOnlyParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(heightOnly, density = 1f)
        assertEquals(null, heightOnlyParsed.unsupportedReason)
        val heightOnlyMarker = heightOnlyParsed.spanned.indexOf('\u200B')
        val heightOnlyMetrics = android.graphics.Paint.FontMetricsInt()
        heightOnlyParsed.spanned.getSpans(heightOnlyMarker, heightOnlyMarker + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java).single()
            .getSize(android.text.TextPaint().apply { textSize = 24f }, heightOnlyParsed.spanned, heightOnlyMarker, heightOnlyMarker + 1, heightOnlyMetrics)
        assertTrue(heightOnlyMetrics.ascent <= -24)

        listOf(
            """<math><mspace height="1px"/></math>""",
            """<math><mspace depth="-0.5em"/></math>""",
            """<math><mspace depth="17em"/></math>""",
            """<math><mspace width="1em" linebreak="newline"/></math>""",
        ).forEach { unsupported ->
            assertEquals("html-mathml-inline-unsupported",
                LegadoPageHtmlSpannedParser.parseWithSourceMap(unsupported, density = 1f).unsupportedReason)
        }

        val unsupportedBlankWidth = """<math><mi>a</mi><mspace width=""></mspace></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(unsupportedBlankWidth, density = 1f).unsupportedReason,
        )
    }

    @Test
    fun mathMlMphantomKeepsLayoutAndSourceMapButMakesItsInkTransparent() {
        val html = """<math><mphantom><mrow><mi>x</mi><mo>+</mo><mi>y</mi></mrow></mphantom><mo>+</mo><mi>z</mi></math>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("x+y+z", parsed.spanned.toString())
        val map = requireNotNull(parsed.sourceLayoutMap)
        val x = requireNotNull(map.sourceToLayout(html.indexOf("x</mi>")))
        val z = requireNotNull(map.sourceToLayout(html.indexOf("z</mi>")))
        val phantomColor = parsed.spanned.getSpans(
            x, x + 1, LegadoPageHtmlSpannedParser.MathMlPhantomSpan::class.java,
        ).firstOrNull()
        assertTrue(phantomColor != null)
        assertTrue(
            parsed.spanned.getSpans(
                z, z + 1, LegadoPageHtmlSpannedParser.MathMlPhantomSpan::class.java,
            ).isEmpty(),
        )
        assertEquals('x', parsed.spanned[x])
        assertEquals('z', parsed.spanned[z])

        val empty = """<math><mphantom></mphantom></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(empty, density = 1f).unsupportedReason,
        )
        val tooMany = "<math><mphantom>" +
            List(33) { "<mi>x</mi>" }.joinToString("") +
            "</mphantom></math>"
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(tooMany, density = 1f).unsupportedReason,
        )
    }

    @Test
    fun mathMlMoverAndMunderUseNativeMetricSpansForNonAccentScripts() {
        val html = """<math><mover><mo>∑</mo><mi>n</mi></mover><munder><mo>∑</mo><mi>i</mi></munder></math>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("∑n∑i", parsed.spanned.toString())
        val map = requireNotNull(parsed.sourceLayoutMap)
        val n = requireNotNull(map.sourceToLayout(html.indexOf("n</mi>")))
        val i = requireNotNull(map.sourceToLayout(html.indexOf("i</mi>")))
        assertTrue(parsed.spanned.getSpans(n, n + 1, android.text.style.SuperscriptSpan::class.java).isNotEmpty())
        assertTrue(parsed.spanned.getSpans(i, i + 1, android.text.style.SubscriptSpan::class.java).isNotEmpty())
        assertEquals('n', parsed.spanned[n])
        assertEquals('i', parsed.spanned[i])

        val accentOver = """<math><mover><mi>x</mi><mo>¯</mo></mover></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(accentOver, density = 1f).unsupportedReason,
        )
    }

    @Test
    fun mathMlScriptsAcceptOneLevelGroupedBaseAndPreserveSourceCoordinates() {
        val html = """<math><msup><mrow><mi>x</mi><mo>+</mo><mi>y</mi></mrow><mn>2</mn></msup><msub><mrow><mi>a</mi><mo>+</mo><mi>b</mi></mrow><mi>i</mi></msub></math>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("(x+y)2(a+b)i", parsed.spanned.toString())
        val map = requireNotNull(parsed.sourceLayoutMap)

        val sourceTokens = listOf(
            "x</mi>" to 'x',
            "y</mi>" to 'y',
            "2</mn>" to '2',
            "a</mi>" to 'a',
            "b</mi>" to 'b',
            "i</mi>" to 'i',
        )
        val layoutPositions = sourceTokens.map { (suffix, expected) ->
            val sourcePosition = html.indexOf(suffix)
            assertTrue(sourcePosition >= 0)
            requireNotNull(map.sourceToLayout(sourcePosition)).also { layoutPosition ->
                assertEquals(expected, parsed.spanned[layoutPosition])
            }
        }
        val x = layoutPositions[0]
        val y = layoutPositions[1]
        val two = layoutPositions[2]
        val a = layoutPositions[3]
        val b = layoutPositions[4]
        val i = layoutPositions[5]
        assertTrue(parsed.spanned.getSpans(two, two + 1, android.text.style.SuperscriptSpan::class.java).isNotEmpty())
        assertTrue(parsed.spanned.getSpans(i, i + 1, android.text.style.SubscriptSpan::class.java).isNotEmpty())
        listOf(x, y, a, b).forEach { position ->
            assertTrue(parsed.spanned.getSpans(position, position + 1, android.text.style.SuperscriptSpan::class.java).isEmpty())
            assertTrue(parsed.spanned.getSpans(position, position + 1, android.text.style.SubscriptSpan::class.java).isEmpty())
        }

        val nestedRowBase = """<math><msup><mrow><mrow><mi>x</mi></mrow></mrow><mn>2</mn></msup></math>"""
        val structuredRowBase = """<math><msup><mrow><mi>x</mi><mfrac><mi>a</mi><mi>b</mi></mfrac></mrow><mn>2</mn></msup></math>"""
        val groupedScriptToken = """<math><msup><mi>x</mi><mrow><mn>2</mn></mrow></msup></math>"""
        listOf(nestedRowBase, structuredRowBase, groupedScriptToken).forEach { invalid ->
            assertEquals(
                "html-mathml-inline-unsupported",
                LegadoPageHtmlSpannedParser.parseWithSourceMap(invalid, density = 1f).unsupportedReason,
            )
        }
    }

    @Test
    fun safeMathMlFractionsAndSquareRootsUseNativeLinearGlyphsAndPreserveSourceMap() {
        val fraction = """<math><mfrac><mi>a</mi><mi>b</mi></mfrac></math>"""
        val fractionParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(fraction, density = 1f)
        assertEquals(null, fractionParsed.unsupportedReason)
        assertEquals("a⁄b", fractionParsed.spanned.toString())
        val fractionMap = requireNotNull(fractionParsed.sourceLayoutMap)
        assertEquals('a', fractionParsed.spanned[requireNotNull(fractionMap.sourceToLayout(fraction.indexOf("a</mi>")))])
        assertEquals('b', fractionParsed.spanned[requireNotNull(fractionMap.sourceToLayout(fraction.indexOf("b</mi>")))])
        val slashLayout = fractionParsed.spanned.indexOf("⁄")
        assertEquals(fraction.indexOf("</mi>") + "</mi>".length, fractionMap.layoutToSource(slashLayout))

        val radical = """<math><msqrt><mi>x</mi><mn>2</mn></msqrt></math>"""
        val radicalParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(radical, density = 1f)
        assertEquals(null, radicalParsed.unsupportedReason)
        assertEquals("√x2", radicalParsed.spanned.toString())
        val radicalMap = requireNotNull(radicalParsed.sourceLayoutMap)
        assertEquals('x', radicalParsed.spanned[requireNotNull(radicalMap.sourceToLayout(radical.indexOf("x</mi>")))])
        assertEquals('2', radicalParsed.spanned[requireNotNull(radicalMap.sourceToLayout(radical.indexOf("2</mn>")))])
        val radicalLayout = radicalParsed.spanned.indexOf("√")
        assertEquals(radical.indexOf("<msqrt>") + "<msqrt>".length, radicalMap.layoutToSource(radicalLayout))
    }

    @Test
    fun indexedRootsUseExplicitLinearNotationAndPreserveEverySourceAnchor() {
        val html = """<math><mroot><mrow><mi>x</mi><mo>+</mo><mi>y</mi></mrow><mn>3</mn></mroot></math>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("root(x+y,3)", parsed.spanned.toString())

        val map = requireNotNull(parsed.sourceLayoutMap)
        val xLayout = requireNotNull(map.sourceToLayout(html.indexOf("x</mi>")))
        val yLayout = requireNotNull(map.sourceToLayout(html.indexOf("y</mi>")))
        val indexLayout = requireNotNull(map.sourceToLayout(html.indexOf("3</mn>")))
        assertEquals('x', parsed.spanned[xLayout])
        assertEquals('y', parsed.spanned[yLayout])
        assertEquals('3', parsed.spanned[indexLayout])

        val prefixLayout = parsed.spanned.indexOf("root(")
        val commaLayout = parsed.spanned.indexOf(',')
        val suffixLayout = parsed.spanned.indexOf(')')
        assertEquals(html.indexOf("<mroot>") + "<mroot>".length, map.layoutToSource(prefixLayout))
        assertEquals(html.indexOf("</mrow>") + "</mrow>".length, map.layoutToSource(commaLayout))
        assertEquals(html.indexOf("</mroot>") + "</mroot>".length, map.layoutToSource(suffixLayout))

        val direct = """<math><mroot><mi>x</mi><mn>2</mn></mroot></math>"""
        val directParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(direct, density = 1f)
        assertEquals(null, directParsed.unsupportedReason)
        assertEquals("root(x,2)", directParsed.spanned.toString())
    }

    @Test
    fun emptyMathMlTokensCannotSilentlyEraseRequiredOperands() {
        val malformed = listOf(
            """<math><mfrac><mi></mi><mi>b</mi></mfrac></math>""",
            """<math><mfrac><mi>a</mi><mi></mi></mfrac></math>""",
            """<math><mfrac><mrow><mi></mi></mrow><mi>b</mi></mfrac></math>""",
            """<math><msqrt><mi></mi></msqrt></math>""",
            """<math><msup><mi>x</mi><mn></mn></msup></math>""",
            """<math><msub><mi></mi><mn>2</mn></msub></math>""",
            """<math><mrow><mi></mi></mrow></math>""",
        )
        malformed.forEach { html ->
            assertEquals(
                "html-mathml-inline-unsupported",
                LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f).unsupportedReason,
                html,
            )
        }

        val whitespaceFraction = """<math><mfrac><mtext> </mtext><mi>b</mi></mfrac></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(whitespaceFraction, density = 1f).unsupportedReason,
        )
        val whitespaceRadical = """<math><msqrt><mtext> </mtext></msqrt></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(whitespaceRadical, density = 1f).unsupportedReason,
        )
    }

    @Test
    fun complexOrStyledMathMlReportsUnsupportedNativeLayout() {
        val malformedScript = """<math><msup><mi>x</mi><mn>2</mn><mn>3</mn></msup></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(malformedScript, density = 1f).unsupportedReason,
        )
        val nestedFraction = """<math><mfrac><mrow><mi>a</mi><mo>+</mo><mi>b</mi></mrow><mrow><mi>c</mi></mrow></mfrac></math>"""
        val nestedFractionParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(nestedFraction, density = 1f)
        assertEquals(null, nestedFractionParsed.unsupportedReason)
        assertEquals("(a+b)⁄(c)", nestedFractionParsed.spanned.toString())
        val groupedFractionMap = requireNotNull(nestedFractionParsed.sourceLayoutMap)
        assertEquals(
            nestedFraction.indexOf("<mrow>") + "<mrow>".length,
            groupedFractionMap.layoutToSource(nestedFractionParsed.spanned.toString().indexOf('(')),
        )
        assertEquals(
            nestedFraction.indexOf("</mrow>") + "</mrow>".length,
            groupedFractionMap.layoutToSource(nestedFractionParsed.spanned.toString().indexOf(')')),
        )

        val nestedMath = """<math><mfrac><mrow><mi>a</mi><mfrac><mi>b</mi><mi>c</mi></mfrac></mrow><mi>d</mi></mfrac></math>"""
        val nestedMathParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(nestedMath, density = 1f)
        assertEquals(null, nestedMathParsed.unsupportedReason)
        assertEquals("(a(b⁄c))⁄d", nestedMathParsed.spanned.toString())
        val nestedMathMap = requireNotNull(nestedMathParsed.sourceLayoutMap)
        val nestedMathText = nestedMathParsed.spanned.toString()
        val outerGroupOpen = nestedMathText.indexOf('(')
        val innerGroupOpen = nestedMathText.indexOf('(', outerGroupOpen + 1)
        val innerGroupClose = nestedMathText.indexOf(')')
        val outerGroupClose = nestedMathText.indexOf(')', innerGroupClose + 1)
        assertEquals(
            nestedMath.indexOf("<mrow>") + "<mrow>".length,
            nestedMathMap.layoutToSource(outerGroupOpen),
        )
        assertEquals(
            nestedMath.indexOf("<mfrac>", nestedMath.indexOf("<mrow>")) + "<mfrac>".length,
            nestedMathMap.layoutToSource(innerGroupOpen),
        )
        assertEquals(
            nestedMath.indexOf("</mfrac>") + "</mfrac>".length,
            nestedMathMap.layoutToSource(innerGroupClose),
        )
        assertEquals(
            nestedMath.indexOf("</mrow>") + "</mrow>".length,
            nestedMathMap.layoutToSource(outerGroupClose),
        )

        val paragraphFormula = """<p>lead</p><p><math><mfrac><mi>a</mi><mi>b</mi></mfrac></math></p>"""
        val paragraphFormulaParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(paragraphFormula, density = 1f)
        assertEquals(null, paragraphFormulaParsed.unsupportedReason)
        val paragraphFormulaMap = requireNotNull(paragraphFormulaParsed.sourceLayoutMap)
        assertEquals(
            paragraphFormula.indexOf("</mi>") + "</mi>".length,
            paragraphFormulaMap.layoutToSource(paragraphFormulaParsed.spanned.toString().indexOf('⁄')),
        )

        val nestedRadical = """<math><msqrt><mfrac><mi>a</mi><mi>b</mi></mfrac></msqrt></math>"""
        val nestedRadicalParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(nestedRadical, density = 1f)
        assertEquals(null, nestedRadicalParsed.unsupportedReason)
        assertEquals("√(a⁄b)", nestedRadicalParsed.spanned.toString())

        val nestedIndexedRoot = """<math><mroot><mfrac><mi>a</mi><mi>b</mi></mfrac><mn>3</mn></mroot>"""
        val nestedIndexedRootParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(nestedIndexedRoot, density = 1f)
        assertEquals(null, nestedIndexedRootParsed.unsupportedReason)
        assertEquals("root((a⁄b),3)", nestedIndexedRootParsed.spanned.toString())

        val excessiveNesting = """<math><mfrac><mfrac><mfrac><mi>a</mi><mi>b</mi></mfrac><mi>c</mi></mfrac><mi>d</mi></mfrac></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(excessiveNesting, density = 1f).unsupportedReason,
        )
        val extraFractionChild = """<math><mfrac><mi>a</mi><mi>b</mi><mi>c</mi></mfrac></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(extraFractionChild, density = 1f).unsupportedReason,
        )
        val emptyRadical = """<math><msqrt></msqrt></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(emptyRadical, density = 1f).unsupportedReason,
        )
        val missingRootIndex = """<math><mroot><mi>x</mi></mroot></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(missingRootIndex, density = 1f).unsupportedReason,
        )
        val extraRootChild = """<math><mroot><mi>x</mi><mn>2</mn><mn>3</mn></mroot></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(extraRootChild, density = 1f).unsupportedReason,
        )
        val emptyRootIndex = """<math><mroot><mi>x</mi><mn></mn></mroot></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(emptyRootIndex, density = 1f).unsupportedReason,
        )
        val nestedRoot = """<math><mroot><mfrac><mi>x</mi><mi>y</mi></mfrac><mn>2</mn></mroot></math>"""
        val nestedRootParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(nestedRoot, density = 1f)
        assertEquals(null, nestedRootParsed.unsupportedReason)
        assertEquals("root((x⁄y),2)", nestedRootParsed.spanned.toString())
        val groupedRootIndex = """<math><mroot><mi>x</mi><mrow><mn>3</mn></mrow></mroot></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(groupedRootIndex, density = 1f).unsupportedReason,
        )
        val unsafe = """<math><mi onclick="run()">x</mi></math>"""
        assertEquals(
            "html-mathml-inline-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(unsafe, density = 1f).unsupportedReason,
        )
        val styled = """<style>mi { color: red; }</style><math><mi>x</mi></math>"""
        assertEquals(
            "html-mathml-css-cascade-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(styled, density = 1f).unsupportedReason,
        )
    }

    @Test
    fun cssStructuralFactsIgnoreCommentRawTextTemplateAndForeignMarkup() {
        val html = """
            <style>
                .target { color: #0000ff; }
                .empty-target:empty::before { content: "EMPTY"; }
                script:empty::before { content: "RAW-EMPTY"; }
            </style>
            <div>
                <!-- <p class="fake">comment sibling</p> -->
                <script>const fake = '<p class="fake">script sibling</p>';</script>
                <template><p class="fake">template sibling</p></template>
                <noscript><p class="target">noscript fake</p></noscript>
                <svg><p class="fake">foreign sibling</p></svg>
                <ul><li>First<li class="target">Second</ul>
                <p class="empty-target"><!-- <span>comment is not a child element</span> --></p>
            </div>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val text = parsed.spanned.toString()
        val second = text.indexOf("Second")
        val colors = parsed.spanned.getSpans(
            second, second + "Second".length,
            android.text.style.ForegroundColorSpan::class.java,
        )

        assertEquals("html-svg-inline-unsupported", parsed.unsupportedReason)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.BLUE })
        assertTrue(text.contains("EMPTY"))
        assertFalse(text.contains("RAW-EMPTY"))
        assertFalse(text.contains("script sibling"))
        val noscriptText = text.indexOf("noscript fake")
        val noscriptColors = parsed.spanned.getSpans(
            noscriptText, noscriptText + "noscript fake".length,
            android.text.style.ForegroundColorSpan::class.java,
        )
        assertFalse(noscriptColors.any { it.foregroundColor == android.graphics.Color.BLUE })

        val implicitBodyParent = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<html><style>html > div { color: #ff0000; }</style><div>Implicit body</div></html>",
            density = 1f,
        )
        assertEquals("html-css-implicit-parent-unsupported", implicitBodyParent.unsupportedReason)
    }

    @Test
    fun inlineStylesheetsIgnoreMarkupOutsideTheActiveHtmlDocument() {
        val html = """
            <style>.target { color: #0000ff; }</style>
            <!-- <style>.target { color: #ff0000; }</style> -->
            <script>const fake = '<style>.target { color: #ff0000; }</style>';</script>
            <template><style>.target { color: #ff0000; }</style></template>
            <svg><style>.target { color: #ff0000; }</style></svg>
            <p class="target">Active content</p>
        """.trimIndent()

        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val start = parsed.spanned.toString().indexOf("Active content")
        val colors = parsed.spanned.getSpans(
            start, start + "Active content".length,
            android.text.style.ForegroundColorSpan::class.java,
        )

        assertEquals("html-svg-inline-unsupported", parsed.unsupportedReason)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.BLUE })
        assertFalse(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertFalse(parsed.spanned.toString().contains("const fake"))
    }

    @Test
    fun cssAttributesAndFragmentAnchorsUseSharedHtmlEntityAndDuplicateSemantics() {
        val html = """
            <style>p[data-path="covers/first.png"] { color: #ff0000; }</style>
            <p id="chapter&sol;one" data-path="covers&sol;first.png" data-path="wrong.png">Target</p>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val target = parsed.spanned.toString().indexOf("Target")
        val colors = parsed.spanned.getSpans(
            target, target + "Target".length,
            android.text.style.ForegroundColorSpan::class.java,
        )

        assertEquals(null, parsed.unsupportedReason)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertEquals(html.indexOf("Target"), parsed.anchorSourceOffsets["chapter/one"])
    }

    @Test
    fun cssClassAndAttributeWordMatchingUseHtmlAsciiWhitespaceOnly() {
        val html = """
            <style>.featured { color: #0000ff; } p[data-tags~="featured"] { text-decoration: underline; }</style>
            <p class="notice featured" data-tags="notice featured">Not a token</p>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val start = parsed.spanned.toString().indexOf("Not a token")
        val colors = parsed.spanned.getSpans(
            start, start + "Not a token".length,
            android.text.style.ForegroundColorSpan::class.java,
        )
        val underline = parsed.spanned.getSpans(
            start, start + "Not a token".length,
            android.text.style.UnderlineSpan::class.java,
        )

        assertEquals(null, parsed.unsupportedReason)
        assertFalse(colors.any { it.foregroundColor == android.graphics.Color.BLUE })
        assertTrue(underline.isEmpty())
    }

    @Test
    fun cssTextDecorationOverlineIsPreservedWithoutChangingSourceCoordinates() {
        val html = """<style>.top { text-decoration: overline; }</style>
            <p class="top">Top line</p>
            <p style="text-decoration: overline underline line-through">All lines</p>
            <p style="text-decoration: overline; text-decoration: none">Cleared</p>""".trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        val top = text.indexOf("Top line")
        val all = text.indexOf("All lines")
        val cleared = text.indexOf("Cleared")
        assertTrue(parsed.spanned.getSpans(top, top + 1,
            LegadoPageHtmlSpannedParser.CssTextOverlineSpan::class.java).isNotEmpty())
        assertTrue(parsed.spanned.getSpans(all, all + 1,
            LegadoPageHtmlSpannedParser.CssTextOverlineSpan::class.java).isNotEmpty())
        assertTrue(parsed.spanned.getSpans(cleared, cleared + 1,
            LegadoPageHtmlSpannedParser.CssTextOverlineSpan::class.java).isEmpty())
        val map = requireNotNull(parsed.sourceLayoutMap)
        assertEquals(text.length, map.layoutLengthUtf16)
        assertEquals(html.indexOf("Top line"), map.layoutToSource(top))
    }

    @Test
    fun cssTextDecorationColorIsCarriedAsNonMetricMarkerWithoutChangingSourceCoordinates() {
        val html = """<style>.colored { text-decoration: overline underline; text-decoration-color: #123456; }</style>
            <p class="colored">Colored</p>
            <p style="color:#654321; text-decoration: underline; text-decoration-color: currentColor">Current</p>""".trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        val colored = text.indexOf("Colored")
        val current = text.indexOf("Current")
        val explicit = parsed.spanned.getSpans(
            colored, colored + 1, LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java,
        ).single()
        val inherited = parsed.spanned.getSpans(
            current, current + 1, LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java,
        ).single()
        assertEquals(0xff123456.toInt(), explicit.color)
        assertEquals(null, inherited.color)
        assertTrue(parsed.spanned.getSpans(
            colored, colored + 1, LegadoPageHtmlSpannedParser.CssTextOverlineSpan::class.java,
        ).isNotEmpty())
        val map = requireNotNull(parsed.sourceLayoutMap)
        assertEquals(text.length, map.layoutLengthUtf16)
        assertEquals(html.indexOf("Colored"), map.layoutToSource(colored))
        assertEquals(html.indexOf("Current"), map.layoutToSource(current))
    }

    @Test
    fun cssTextDecorationStyleIsCarriedAsNonMetricMarkerAndRejectsUnownedStyle() {
        val html = """<style>.dots { text-decoration: underline; text-decoration-style: dotted; }</style>
            <p class="dots">Dots</p>
            <p style="text-decoration: overline; text-decoration-style: dashed">Dashes</p>
            <p style="text-decoration: underline; text-decoration-style: double">Double</p>
            <p style="text-decoration: underline; text-decoration-style: wavy">Wave</p>
            <p style="text-decoration: underline; text-decoration-style: solid">Solid</p>""".trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        val dots = text.indexOf("Dots")
        val dashes = text.indexOf("Dashes")
        val double = text.indexOf("Double")
        val wave = text.indexOf("Wave")
        val solid = text.indexOf("Solid")
        fun styleAt(start: Int) = parsed.spanned.getSpans(
            start, start + 1, LegadoPageHtmlSpannedParser.CssTextDecorationStyleSpan::class.java,
        ).single().style
        assertEquals("dotted", styleAt(dots))
        assertEquals("dashed", styleAt(dashes))
        assertEquals("double", styleAt(double))
        assertEquals("wavy", styleAt(wave))
        assertEquals("solid", styleAt(solid))
        val map = requireNotNull(parsed.sourceLayoutMap)
        assertEquals(text.length, map.layoutLengthUtf16)
        assertEquals(html.indexOf("Dots"), map.layoutToSource(dots))

        val unowned = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<p style=\"text-decoration-style:dotted\">No line</p>", density = 1f,
        )
        assertTrue(unowned.unsupportedReason != null)
        val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<p style=\"text-decoration:underline; text-decoration-style:blink\">Unsupported</p>", density = 1f,
        )
        assertTrue(unsupported.unsupportedReason != null)
    }

    @Test
    fun textShadowIsCarriedAsANonMetricMarkerAndExplicitNoneOverridesInheritance() {
        val html = """<div style="text-shadow:1px 2px 3px #123456">parent
            <span style="text-shadow:none">none</span>
            <span style="text-shadow:-1pt 0 2px currentColor">current</span>
            <span style="text-shadow:0.5em 1px 0.1em #123456">Em</span>
        </div>""".trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        fun nearestShadow(label: String): LegadoPageCssTextShadow? {
            val start = text.indexOf(label)
            return parsed.spanned.getSpans(
                start, start + 1, LegadoPageHtmlSpannedParser.CssTextShadowSpan::class.java,
            ).minByOrNull { span ->
                parsed.spanned.getSpanEnd(span) - parsed.spanned.getSpanStart(span)
            }?.shadow
        }
        val parent = requireNotNull(nearestShadow("parent"))
        assertEquals(1f, parent.dxPx, 0.001f)
        assertEquals(2f, parent.dyPx, 0.001f)
        assertEquals(3f, parent.blurPx, 0.001f)
        assertEquals(0xff123456.toInt(), parent.color)
        val noneStart = text.indexOf("none")
        val noneSpans = parsed.spanned.getSpans(
            noneStart, noneStart + 1, LegadoPageHtmlSpannedParser.CssTextShadowSpan::class.java,
        )
        assertTrue(noneSpans.isNotEmpty())
        assertEquals(null, noneSpans.minByOrNull { span ->
            parsed.spanned.getSpanEnd(span) - parsed.spanned.getSpanStart(span)
        }?.shadow)
        val current = requireNotNull(nearestShadow("current"))
        assertEquals(-96f / 72f, current.dxPx, 0.001f)
        assertEquals(0f, current.dyPx, 0.001f)
        assertEquals(2f, current.blurPx, 0.001f)
        assertEquals(null, current.color)
        val relative = requireNotNull(nearestShadow("Em"))
        assertEquals(0.5f, relative.dxEm, 0.001f)
        assertEquals(1f, relative.dyPx, 0.001f)
        assertEquals(0.1f, relative.blurEm, 0.001f)
        val resolvedRelative = relative.resolve(20f)
        assertEquals(10f, resolvedRelative.dxPx, 0.001f)
        assertEquals(2f, resolvedRelative.blurPx, 0.001f)
        val map = requireNotNull(parsed.sourceLayoutMap)
        assertEquals(text.length, map.layoutLengthUtf16)
        assertEquals(html.indexOf("parent"), map.layoutToSource(text.indexOf("parent")))

        val multipleHtml = """<p style="text-shadow:1px 2px red, 3px 4px rgba(1, 2, 3, .5)">multiple</p>"""
        val multiple = LegadoPageHtmlSpannedParser.parseWithSourceMap(multipleHtml, density = 1f)
        assertEquals(null, multiple.unsupportedReason)
        val multipleText = multiple.spanned.toString()
        val multipleStart = multipleText.indexOf("multiple")
        val multipleSpan = multiple.spanned.getSpans(
            multipleStart, multipleStart + 1, LegadoPageHtmlSpannedParser.CssTextShadowSpan::class.java,
        ).minByOrNull { multiple.spanned.getSpanEnd(it) - multiple.spanned.getSpanStart(it) }
        val layers = requireNotNull(multipleSpan?.shadows)
        assertEquals(2, layers.size)
        assertEquals(1f, layers[0].dxPx, 0.001f)
        assertEquals(2f, layers[0].dyPx, 0.001f)
        assertEquals(0xffff0000.toInt(), layers[0].color)
        assertEquals(3f, layers[1].dxPx, 0.001f)
        assertEquals(4f, layers[1].dyPx, 0.001f)
        assertEquals(0x80010203.toInt(), layers[1].color)
        assertEquals(multipleText.length, multiple.sourceLayoutMap?.layoutLengthUtf16)
        assertEquals(multipleHtml.indexOf("multiple"), multiple.sourceLayoutMap?.layoutToSource(multipleStart))
    }

    @Test
    fun textDecorationShorthandParsesLineStyleColorAndThicknessInAnyOrder() {
        val html = """
            <p style="text-decoration: underline wavy #123456 2px">Combined</p>
            <p style="text-decoration: overline dotted rgba(1, 2, 3, 0.5) 25%">Function</p>
            <p style="text-decoration: line-through 1.5pt dashed red">Order</p>
            <p style="text-decoration: underline currentColor solid auto">Current</p>
            <p style="text-decoration: wavy">StyleOnly</p>
            <p style="text-decoration: 2px">ThicknessOnly</p>
            <p style="text-decoration: red">ColorOnly</p>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        fun styleAt(label: String) = parsed.spanned.getSpans(
            text.indexOf(label), text.indexOf(label) + 1,
            LegadoPageHtmlSpannedParser.CssTextDecorationStyleSpan::class.java,
        ).single().style
        fun colorAt(label: String) = parsed.spanned.getSpans(
            text.indexOf(label), text.indexOf(label) + 1,
            LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java,
        ).single().color
        fun thicknessAt(label: String) = parsed.spanned.getSpans(
            text.indexOf(label), text.indexOf(label) + 1,
            LegadoPageHtmlSpannedParser.CssTextDecorationThicknessSpan::class.java,
        ).single()
        assertEquals("wavy", styleAt("Combined"))
        assertEquals(0xff123456.toInt(), colorAt("Combined"))
        assertEquals(2f, thicknessAt("Combined").absolutePx)
        assertEquals("dotted", styleAt("Function"))
        assertEquals(0x80010203.toInt(), colorAt("Function"))
        assertEquals(0.25f, thicknessAt("Function").fraction)
        assertEquals("dashed", styleAt("Order"))
        assertEquals(0xffff0000.toInt(), colorAt("Order"))
        assertEquals(2f, requireNotNull(thicknessAt("Order").absolutePx), 0.01f)
        assertEquals("solid", styleAt("Current"))
        assertEquals(null, colorAt("Current"))
        assertEquals(null, thicknessAt("Current").absolutePx)
        assertEquals("wavy", styleAt("StyleOnly"))
        assertEquals(2f, thicknessAt("ThicknessOnly").absolutePx)
        assertEquals(0xffff0000.toInt(), colorAt("ColorOnly"))
        assertEquals(text.length, requireNotNull(parsed.sourceLayoutMap).layoutLengthUtf16)

        listOf(
            "underline double dotted",
            "underline red blue",
            "none underline",
            "underline 2px 3px",
            "underline blink",
        ).forEach { declaration ->
            val rejected = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                "<p style=\"text-decoration:$declaration\">Bad</p>", density = 1f,
            )
            assertTrue(rejected.unsupportedReason != null)
        }
    }

    @Test
    fun textDecorationShorthandResetsEarlierStyleAndColorButAllowsLaterLonghands() {
        val html = """
            <p style="text-decoration-style:dotted; text-decoration-color:#123456; text-decoration-thickness:3px; text-decoration:underline">Reset</p>
            <p style="text-decoration-style:dotted; text-decoration-color:#123456; text-decoration-thickness:3px; text-decoration:none">None</p>
            <p style="text-decoration:underline; text-decoration-style:dashed; text-decoration-color:#654321; text-decoration-thickness:1.5px">Override</p>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        val reset = text.indexOf("Reset")
        val none = text.indexOf("None")
        val override = text.indexOf("Override")

        assertTrue(parsed.spanned.getSpans(
            reset, reset + 1, LegadoPageHtmlSpannedParser.CssTextDecorationStyleSpan::class.java,
        ).isEmpty())
        assertTrue(parsed.spanned.getSpans(
            reset, reset + 1, LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java,
        ).isEmpty())
        assertTrue(parsed.spanned.getSpans(
            reset, reset + 1, LegadoPageHtmlSpannedParser.CssTextDecorationThicknessSpan::class.java,
        ).isEmpty())
        assertTrue(parsed.spanned.getSpans(
            none, none + 1, LegadoPageHtmlSpannedParser.CssTextDecorationStyleSpan::class.java,
        ).isEmpty())
        assertTrue(parsed.spanned.getSpans(
            none, none + 1, LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java,
        ).isEmpty())
        assertTrue(parsed.spanned.getSpans(
            none, none + 1, LegadoPageHtmlSpannedParser.CssTextDecorationThicknessSpan::class.java,
        ).isEmpty())

        assertEquals(
            "dashed",
            parsed.spanned.getSpans(
                override, override + 1, LegadoPageHtmlSpannedParser.CssTextDecorationStyleSpan::class.java,
            ).single().style,
        )
        assertEquals(
            0xff654321.toInt(),
            parsed.spanned.getSpans(
                override, override + 1, LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java,
            ).single().color,
        )
        assertEquals(
            1.5f,
            parsed.spanned.getSpans(
                override, override + 1, LegadoPageHtmlSpannedParser.CssTextDecorationThicknessSpan::class.java,
            ).single().absolutePx,
        )
        assertEquals(text.length, requireNotNull(parsed.sourceLayoutMap).layoutLengthUtf16)
    }

    @Test
    fun cssTextDecorationThicknessIsCarriedWithoutMetricChangesAndRequiresDecorationOwner() {
        val html = """
            <span style="text-decoration:underline; text-decoration-thickness:2px">Px</span>
            <span style="text-decoration:underline; text-decoration-thickness:1.5pt">Pt</span>
            <span style="text-decoration:underline; text-decoration-thickness:0.5em">Em</span>
            <span style="text-decoration:underline; text-decoration-thickness:25%">Percent</span>
            <span style="text-decoration:underline; text-decoration-thickness:auto">Auto</span>
            <span style="text-decoration:underline; text-decoration-thickness:0">Zero</span>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        fun thicknessAt(label: String) = parsed.spanned.getSpans(
            text.indexOf(label), text.indexOf(label) + 1,
            LegadoPageHtmlSpannedParser.CssTextDecorationThicknessSpan::class.java,
        ).single()
        assertEquals(2f, thicknessAt("Px").absolutePx)
        assertEquals(2f, requireNotNull(thicknessAt("Pt").absolutePx), 0.01f)
        assertEquals(0.5f, thicknessAt("Em").fraction)
        assertEquals(0.25f, thicknessAt("Percent").fraction)
        assertEquals(null, thicknessAt("Auto").absolutePx)
        assertEquals(null, thicknessAt("Auto").fraction)
        assertEquals(0f, thicknessAt("Zero").absolutePx)
        assertEquals(text.length, requireNotNull(parsed.sourceLayoutMap).layoutLengthUtf16)
        assertFalse((thicknessAt("Px") as Any) is android.text.style.MetricAffectingSpan)

        val fromFont = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<span style=\"text-decoration:underline; text-decoration-thickness:from-font\">Font</span>", density = 1f,
        )
        assertTrue(fromFont.unsupportedReason != null)

        val unowned = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<span style=\"text-decoration-thickness:2px\">No decoration</span>", density = 1f,
        )
        assertTrue(unowned.unsupportedReason != null)
    }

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
        val html = "<style>.notice { color: #ff0000; font-size: 24px; } p#headline { font-weight: bold; } div.article > p#headline { background-color: #00ff00; } p[data-kind='chapter'] { text-decoration: line-through; } div.article > p:nth-child(2) { color: #0000ff; } p:not(.ad) { font-style: italic; } p[class~=notice] { text-decoration: underline; }</style>" +
            "<div class='article'><p id='headline' class='notice' data-kind='chapter'>Hello</p><p class='notice'>Second</p></div><span style='text-decoration: underline; color: #0000ff'>World</span><script>window.foo = 1;</script>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val map = requireNotNull(parsed.sourceLayoutMap)
        val text = parsed.spanned.toString()
        val hello = text.indexOf("Hello")
        val world = text.indexOf("World")
        val second = text.indexOf("Second")
        val red = parsed.spanned.getSpans(hello, hello + 5, android.text.style.ForegroundColorSpan::class.java)
        val size = parsed.spanned.getSpans(hello, hello + 5, android.text.style.AbsoluteSizeSpan::class.java)
        val bold = parsed.spanned.getSpans(hello, hello + 5, android.text.style.StyleSpan::class.java)
        val green = parsed.spanned.getSpans(hello, hello + 5, android.text.style.BackgroundColorSpan::class.java)
        val blue = parsed.spanned.getSpans(world, world + 5, android.text.style.ForegroundColorSpan::class.java)
        val underline = parsed.spanned.getSpans(world, world + 5, android.text.style.UnderlineSpan::class.java)
        val secondBlue = parsed.spanned.getSpans(second, second + 6, android.text.style.ForegroundColorSpan::class.java)
        val lineThrough = parsed.spanned.getSpans(hello, hello + 5, android.text.style.StrikethroughSpan::class.java)
        val italic = parsed.spanned.getSpans(hello, hello + 5, android.text.style.StyleSpan::class.java)
        val secondUnderline = parsed.spanned.getSpans(second, second + 6, android.text.style.UnderlineSpan::class.java)
        assertTrue("Hello" in text && "World" in text)
        assertFalse(text.contains("window.foo"))
        assertTrue(red.any { it.foregroundColor == android.graphics.Color.RED })
        assertTrue(size.any { it.size == 24 })
        assertTrue(bold.any { it.style and android.graphics.Typeface.BOLD != 0 })
        assertTrue(green.any { it.backgroundColor == android.graphics.Color.GREEN })
        assertTrue(lineThrough.isNotEmpty())
        assertTrue(italic.any { it.style and android.graphics.Typeface.ITALIC != 0 })
        assertTrue(secondUnderline.isNotEmpty())
        assertTrue(secondBlue.any { it.foregroundColor == android.graphics.Color.BLUE })
        assertTrue(blue.any { it.foregroundColor == android.graphics.Color.BLUE })
        assertTrue(underline.isNotEmpty())
        assertEquals(hello, map.sourceToLayout(html.indexOf("Hello")))
        assertEquals(html.indexOf("Hello"), map.layoutToSource(hello))
        assertEquals(text.length, map.layoutLengthUtf16)
    }

    @Test
    fun fontStyleAcceptsNormalItalicAndObliqueInStylesheetsAndInlineCss() {
        val supported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                .normal { font-style: normal; }
                .italic { font-style: italic; }
                .oblique { font-style: oblique; }
                .angled { font-style: oblique 10deg; }
            </style>
                <p class="normal">Normal</p>
                <p class="italic">Italic</p>
                <p class="oblique">Oblique</p>
                <p class="angled">Angled oblique</p>
                <p style="font-style: oblique -12deg">Inline oblique</p>""".trimIndent(),
            density = 1f,
        )
        assertEquals(null, supported.unsupportedReason)
        val text = supported.spanned.toString()
        fun paintFor(label: String): TextPaint {
            val start = text.indexOf(label)
            require(start >= 0)
            return TextPaint().also { paint ->
                supported.spanned.getSpans(
                    start, start + label.length, android.text.style.MetricAffectingSpan::class.java,
                ).forEach { it.updateMeasureState(paint) }
            }
        }
        val normal = paintFor("Normal")
        assertEquals(0f, normal.textSkewX, 0.001f)
        assertEquals(0, (normal.typeface?.style ?: 0) and android.graphics.Typeface.ITALIC)
        val italic = paintFor("Italic")
        assertEquals(0f, italic.textSkewX, 0.001f)
        assertTrue(((italic.typeface?.style ?: 0) and android.graphics.Typeface.ITALIC) != 0)
        assertEquals(
            (-kotlin.math.tan(Math.toRadians(14.0))).toFloat(),
            paintFor("Oblique").textSkewX,
            0.001f,
        )
        assertEquals(
            (-kotlin.math.tan(Math.toRadians(10.0))).toFloat(),
            paintFor("Angled oblique").textSkewX,
            0.001f,
        )
        assertEquals(
            kotlin.math.tan(Math.toRadians(12.0)).toFloat(),
            paintFor("Inline oblique").textSkewX,
            0.001f,
        )

        val unsupportedHtml = listOf(
            """<style>p { font-style: oblique 31deg; }</style><p>Out of range</p>""",
            """<style>p { font-style: oblique 10deg 20deg; }</style><p>Multiple angles</p>""",
            """<p style="font-style: oblique 10rad">Unsupported unit</p>""",
        )
        unsupportedHtml.forEach { html ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
            assertTrue("Expected unsupported native layout for: $html", parsed.unsupportedReason != null)
        }
    }

    @Test
    fun inheritedObliqueStyleIsAppliedWhenDescendantChangesOnlyFontFamily() {
        val parentObliqueFace = android.graphics.Typeface.create(
            "sans-serif", android.graphics.Typeface.NORMAL,
        )
        val childNormalFace = android.graphics.Typeface.create(
            "serif", android.graphics.Typeface.NORMAL,
        )
        val childObliqueFace = android.graphics.Typeface.create(
            "monospace", android.graphics.Typeface.NORMAL,
        )
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<div style="font-family: Parent; font-style: oblique 10deg">
                <span style="font-family: Child">Inherited oblique family</span>
            </div>""".trimIndent(),
            density = 1f,
            cssTypefaces = mapOf(
                "parent|400|oblique:10.0" to parentObliqueFace,
                "child|400|normal" to childNormalFace,
                "child|400|oblique:10.0" to childObliqueFace,
            ),
        )
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        val start = text.indexOf("Inherited oblique family")
        require(start >= 0)
        val paint = TextPaint()
        parsed.spanned.getSpans(
            start, start + "Inherited oblique family".length,
            android.text.style.MetricAffectingSpan::class.java,
        ).forEach { it.updateMeasureState(paint) }

        assertEquals(
            android.graphics.Typeface.create(childObliqueFace, 400, false),
            paint.typeface,
        )
        assertEquals(0f, paint.textSkewX, 0.001f)
    }

    @Test
    fun textIndentUsesFirstLineLeadingMarginWithDensityAwareAbsoluteUnits() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                p.px { text-indent: 12px; }
                p.pt { text-indent: 9pt; }
            </style><p class="px">Pixel indent</p><p class="pt">Point indent</p>""",
            density = 2f,
        )
        val text = parsed.spanned.toString()
        val pixelStart = text.indexOf("Pixel indent")
        val pointStart = text.indexOf("Point indent")
        val pixelSpans = parsed.spanned.getSpans(pixelStart, pixelStart + 1, LeadingMarginSpan::class.java)
        val pointSpans = parsed.spanned.getSpans(pointStart, pointStart + 1, LeadingMarginSpan::class.java)
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(pixelSpans.any { it.getLeadingMargin(true) == 24 && it.getLeadingMargin(false) == 0 })
        assertTrue(pointSpans.any { it.getLeadingMargin(true) == 24 && it.getLeadingMargin(false) == 0 })
    }

    @Test
    fun relativeTextIndentUnitsAreDeferredAndInlineTextIndentFailsClosed() {
        val relative = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { text-indent: 2em; }</style><p>Relative indent</p>""",
            density = 1f,
        )
        assertEquals(null, relative.unsupportedReason)
        val relativeStart = relative.spanned.toString().indexOf("Relative indent")
        assertTrue(relative.spanned.getSpans(relativeStart, relativeStart + 1,
            LegadoPageHtmlSpannedParser.CssTextIndentEmSpan::class.java).isNotEmpty())
        val percent = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { text-indent: 10%; }</style><p>Percent indent</p>""",
            density = 1f,
        )
        val percentStart = percent.spanned.toString().indexOf("Percent indent")
        assertEquals(null, percent.unsupportedReason)
        assertEquals(0.1f, percent.spanned.getSpans(percentStart, percentStart + 1,
            LegadoPageHtmlSpannedParser.CssTextIndentPercentSpan::class.java).single().fraction, 0.0001f)
        val cascade = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="text-indent:2em;text-indent:10%">Cascade indent</p>""",
            density = 1f,
        )
        val cascadeStart = cascade.spanned.toString().indexOf("Cascade indent")
        assertTrue(cascade.spanned.getSpans(cascadeStart, cascadeStart + 1,
            LegadoPageHtmlSpannedParser.CssTextIndentEmSpan::class.java).isEmpty())
        assertEquals(1, cascade.spanned.getSpans(cascadeStart, cascadeStart + 1,
            LegadoPageHtmlSpannedParser.CssTextIndentPercentSpan::class.java).size)
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>span { text-indent: 12px; }</style><p><span>Inline</span></p>""",
            density = 1f,
        )
        assertEquals("html-css-text-indent-inline-unsupported", inline.unsupportedReason)
    }

    @Test
    fun whiteSpaceNormalUsesCanvasWhitespaceCollapseAndKeepsSourceOffsets() {
        val source = "Alpha  \t\n  Beta&#9;  Gamma&#160;Delta\u000C Epsilon"
        val plain = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<p>$source</p>", density = 1f,
        )
        val styled = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<style>p { white-space: normal; }</style><p>$source</p>", density = 1f,
        )
        assertEquals(null, plain.unsupportedReason)
        assertEquals(null, styled.unsupportedReason)
        assertEquals(plain.spanned.toString(), styled.spanned.toString())
        assertTrue(styled.spanned.toString().contains("Gamma\u00a0Delta"))
        assertTrue(styled.spanned.toString().contains("Alpha Beta Gamma\u00a0Delta Epsilon"))
        val sourceMap = requireNotNull(styled.sourceLayoutMap)
        assertEquals(styled.spanned.length, sourceMap.layoutLengthUtf16)
        // Collapsed source whitespace must remain addressable without shifting the
        // following visible text used by bookmarks, selection and reading progress.
        val sourceBeta = "<style>p { white-space: normal; }</style><p>$source</p>".indexOf("Beta")
        val layoutBeta = styled.spanned.toString().indexOf("Beta")
        assertTrue(sourceBeta >= 0 && layoutBeta >= 0)
        assertEquals(layoutBeta, sourceMap.sourceToLayout(sourceBeta))
        assertEquals(sourceBeta, sourceMap.layoutToSource(layoutBeta))
        val sourceSecondSpace = "<style>p { white-space: normal; }</style><p>$source</p>".indexOf("Alpha") + "Alpha ".length
        val layoutAfterCollapsedRun = styled.spanned.toString().indexOf("Beta")
        assertEquals(layoutAfterCollapsedRun, sourceMap.sourceToLayout(sourceSecondSpace))

        val preHtml = "<pre>Alpha  \tBeta\r\n  Gamma&#9;Delta\u000CEnd</pre>"
        val preElement = LegadoPageHtmlSpannedParser.parseWithSourceMap(preHtml, density = 1f)
        assertEquals(null, preElement.unsupportedReason)
        val preText = preElement.spanned.toString()
        assertTrue(preText.contains("Alpha  \tBeta\n  Gamma\tDelta\u000CEnd"))
        val preMap = requireNotNull(preElement.sourceLayoutMap)
        assertEquals(preElement.spanned.length, preMap.layoutLengthUtf16)
        assertEquals(preHtml.length, preMap.sourceLengthUtf16)
        val sourcePreBeta = preHtml.indexOf("Beta")
        val layoutPreBeta = preText.indexOf("Beta")
        assertEquals(layoutPreBeta, preMap.sourceToLayout(sourcePreBeta))
        assertEquals(sourcePreBeta, preMap.layoutToSource(layoutPreBeta))
        val sourcePreSecondSpace = preHtml.indexOf("Alpha") + "Alpha ".length
        val layoutPreSecondSpace = preText.indexOf("Alpha") + "Alpha ".length
        assertEquals(layoutPreSecondSpace, preMap.sourceToLayout(sourcePreSecondSpace))
        val sourcePreNewline = preHtml.indexOf("\r\n")
        val layoutPreNewline = preText.indexOf('\n', layoutPreBeta)
        assertEquals(layoutPreNewline, preMap.sourceToLayout(sourcePreNewline))
        assertEquals(layoutPreNewline, preMap.sourceToLayout(sourcePreNewline + 1))
        assertEquals(sourcePreNewline, preMap.layoutToSource(layoutPreNewline))
        val sourcePreFormFeed = preHtml.indexOf('\u000C')
        val layoutPreFormFeed = preText.indexOf('\u000C')
        assertEquals(layoutPreFormFeed, preMap.sourceToLayout(sourcePreFormFeed))
        assertEquals(sourcePreFormFeed, preMap.layoutToSource(layoutPreFormFeed))

        val preCssOverride = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<style>pre { white-space: normal; }</style><pre>Preserve  spaces</pre>",
            density = 1f,
        )
        assertEquals(null, preCssOverride.unsupportedReason)
        assertTrue(preCssOverride.spanned.toString().contains("Preserve spaces"))
        val preOverrideIndex = preCssOverride.spanned.toString().indexOf("Preserve")
        assertTrue(preCssOverride.spanned.getSpans(
            preOverrideIndex, preOverrideIndex + 1,
            LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan::class.java,
        ).any { it.mode == "normal" })
        val inlinePreCssOverride = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<pre style=\"white-space:normal\">Preserve  spaces</pre>",
            density = 1f,
        )
        assertEquals(null, inlinePreCssOverride.unsupportedReason)
        assertTrue(inlinePreCssOverride.spanned.toString().contains("Preserve spaces"))
        val inlinePreOverrideIndex = inlinePreCssOverride.spanned.toString().indexOf("Preserve")
        assertTrue(inlinePreCssOverride.spanned.getSpans(
            inlinePreOverrideIndex, inlinePreOverrideIndex + 1,
            LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan::class.java,
        ).any { it.mode == "normal" })

        listOf("unknown-value")
            .forEach { value ->
                val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                    "<p style=\"white-space:$value\">Unsupported</p>", density = 1f,
                )
                assertTrue(value, unsupported.unsupportedReason != null)
            }

        val cssPre = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<p style=\"white-space:pre\">Keep  spaces\nAnd line</p>", density = 1f,
        )
        assertEquals(null, cssPre.unsupportedReason)
        assertTrue(cssPre.spanned.toString().contains("Keep  spaces\nAnd line"))
        val preMarkerIndex = cssPre.spanned.toString().indexOf("Keep")
        assertTrue(cssPre.spanned.getSpans(
            preMarkerIndex, preMarkerIndex + 1, LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan::class.java,
        ).any { it.mode == "pre" })
        val nowrap = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<p style=\"white-space:nowrap\">Collapse  spaces\nAnd line</p>", density = 1f,
        )
        assertEquals(null, nowrap.unsupportedReason)
        assertTrue(nowrap.spanned.toString().contains("Collapse spaces And line"))
        val nowrapIndex = nowrap.spanned.toString().indexOf("Collapse")
        assertTrue(nowrap.spanned.getSpans(
            nowrapIndex, nowrapIndex + 1, LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan::class.java,
        ).any { it.mode == "nowrap" })

        val breakSpacesHtml = "<p style=\"white-space:break-spaces\">A  B</p>"
        val breakSpaces = LegadoPageHtmlSpannedParser.parseWithSourceMap(breakSpacesHtml, density = 1f)
        assertEquals(null, breakSpaces.unsupportedReason)
        assertTrue(breakSpaces.spanned.toString().contains("A  B"))
        val breakSpacesIndex = breakSpaces.spanned.toString().indexOf("A")
        assertTrue(breakSpaces.spanned.getSpans(
            breakSpacesIndex, breakSpacesIndex + 1,
            LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan::class.java,
        ).any { it.mode == "break-spaces" })
        val breakSpacesMap = requireNotNull(breakSpaces.sourceLayoutMap)
        val breakSpacesSourceB = breakSpacesHtml.indexOf("B")
        val breakSpacesLayoutB = breakSpaces.spanned.toString().indexOf("B")
        assertEquals(breakSpacesLayoutB, breakSpacesMap.sourceToLayout(breakSpacesSourceB))
        assertEquals(breakSpacesSourceB, breakSpacesMap.layoutToSource(breakSpacesLayoutB))

        val defaultPreMarker = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<pre>Default  pre</pre>", density = 1f,
        )
        assertEquals(null, defaultPreMarker.unsupportedReason)
        val defaultPreIndex = defaultPreMarker.spanned.toString().indexOf("Default")
        assertTrue(defaultPreMarker.spanned.getSpans(
            defaultPreIndex, defaultPreIndex + 1, LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan::class.java,
        ).any { it.mode == "pre" })
    }

    @Test
    fun cssPreWrapAndPreLinePreserveTheirDistinctWhitespaceSemanticsAndSourceOffsets() {
        val source = "Alpha  \tBeta\r\n  Gamma&#9;Delta"
        val preWrapHtml = "<style>p { white-space: pre-wrap; }</style><p>$source</p>"
        val preWrap = LegadoPageHtmlSpannedParser.parseWithSourceMap(preWrapHtml, density = 1f)
        assertEquals(null, preWrap.unsupportedReason)
        val preWrapText = preWrap.spanned.toString()
        assertTrue(preWrapText.contains("Alpha  \tBeta\n  Gamma\tDelta"))
        val preWrapMap = requireNotNull(preWrap.sourceLayoutMap)
        val sourceBeta = preWrapHtml.indexOf("Beta")
        val layoutBeta = preWrapText.indexOf("Beta")
        assertEquals(layoutBeta, preWrapMap.sourceToLayout(sourceBeta))
        assertEquals(sourceBeta, preWrapMap.layoutToSource(layoutBeta))

        val preLineHtml = "<style>p { white-space: pre-line; }</style><p>$source</p>"
        val preLine = LegadoPageHtmlSpannedParser.parseWithSourceMap(preLineHtml, density = 1f)
        assertEquals(null, preLine.unsupportedReason)
        val preLineText = preLine.spanned.toString()
        assertTrue(preLineText.contains("Alpha Beta\nGamma Delta"))
        val preLineMap = requireNotNull(preLine.sourceLayoutMap)
        val preLineBetaSource = preLineHtml.indexOf("Beta")
        val preLineBetaLayout = preLineText.indexOf("Beta")
        assertEquals(preLineBetaLayout, preLineMap.sourceToLayout(preLineBetaSource))
        assertEquals(preLineBetaSource, preLineMap.layoutToSource(preLineBetaLayout))

        // The second block begins after a TagSoup-generated LF; its CSS marker
        // starts at the first source-backed character, not necessarily at layoutCursor.
        val afterBlockHtml = "<p>First block</p><p style=\"white-space:pre-wrap\">Second  block</p>"
        val afterBlock = LegadoPageHtmlSpannedParser.parseWithSourceMap(afterBlockHtml, density = 1f)
        assertEquals(null, afterBlock.unsupportedReason)
        assertTrue(afterBlock.spanned.toString().contains("Second  block"))

        val tabSizeHtml = "<style>div { white-space:pre-wrap; tab-size:8; } span { tab-size:4; }</style>" +
            "<div>A<span>\tB</span></div>"
        val tabSizeParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(tabSizeHtml, density = 1f)
        assertEquals(null, tabSizeParsed.unsupportedReason)
        val tabIndex = tabSizeParsed.spanned.indexOf("\t")
        assertTrue(tabIndex >= 0)
        val tabSizeSpans = tabSizeParsed.spanned.getSpans(
            tabIndex, tabIndex + 1, LegadoPageHtmlSpannedParser.CssTabSizeSpan::class.java,
        )
        assertTrue(tabSizeSpans.any { it.spaces == 8 })
        assertEquals(4, tabSizeSpans.maxByOrNull { it.depth }?.spaces)
        val sourceTabIndex = tabSizeHtml.indexOf("\t")
        val tabSizeMap = requireNotNull(tabSizeParsed.sourceLayoutMap)
        assertEquals(tabIndex, tabSizeMap.sourceToLayout(sourceTabIndex))
        assertEquals(sourceTabIndex, tabSizeMap.layoutToSource(tabIndex))
        val sourceBIndex = tabSizeHtml.indexOf("B")
        val layoutBIndex = tabSizeParsed.spanned.toString().indexOf("B")
        assertEquals(layoutBIndex, tabSizeMap.sourceToLayout(sourceBIndex))
        assertEquals(sourceBIndex, tabSizeMap.layoutToSource(layoutBIndex))
        assertEquals(tabSizeParsed.spanned.length, tabSizeMap.layoutLengthUtf16)

        val inheritedHtml = "<style>div { white-space: pre-wrap; } span { white-space: normal; }</style>" +
            "<div>Outer  <span>Inner  Text</span> Tail  End</div>"
        val inherited = LegadoPageHtmlSpannedParser.parseWithSourceMap(inheritedHtml, density = 1f)
        assertEquals(null, inherited.unsupportedReason)
        assertTrue(inherited.spanned.toString().contains("Outer  Inner Text Tail  End"))
    }


    @Test
    fun normalWordBreakAndOverflowWrapUseNativeDefaultLineBreaking() {
        val html = """<style>p { word-break: normal; overflow-wrap: normal; }</style><p>LongWord and ordinary words</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("LongWord and ordinary words", parsed.spanned.toString().trim())
        assertTrue(parsed.sourceLayoutMap?.layoutLengthUtf16 == parsed.spanned.length)
        listOf("""<p style="word-break:break-all">Unsupported</p>""",
            """<p style="word-break:keep-all">Unsupported</p>""",
            """<p style="overflow-wrap:anywhere">Unsupported</p>""",
            """<p style="overflow-wrap:break-word">Unsupported</p>""").forEach {
            assertTrue(LegadoPageHtmlSpannedParser.parseWithSourceMap(it, density = 1f).unsupportedReason != null)
        }
    }

    @Test
    fun hangingTextIndentKeepsTheFirstLineFlushAndIndentsContinuationLines() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p.em { text-indent: hanging 2em; } p.percent { text-indent: 10% hanging; } p.px { text-indent: 12px hanging; }</style>
                <p class="em">Em hanging</p><p class="percent">Percent hanging</p><p class="px">Pixel hanging</p>""".trimIndent(),
            density = 1f,
        )
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        val emStart = text.indexOf("Em hanging")
        val percentStart = text.indexOf("Percent hanging")
        val pixelStart = text.indexOf("Pixel hanging")
        assertTrue(parsed.spanned.getSpans(emStart, emStart + 1,
            LegadoPageHtmlSpannedParser.CssTextIndentEmSpan::class.java).single().hanging)
        assertTrue(parsed.spanned.getSpans(percentStart, percentStart + 1,
            LegadoPageHtmlSpannedParser.CssTextIndentPercentSpan::class.java).single().hanging)
        val pixelMargin = parsed.spanned.getSpans(pixelStart, pixelStart + 1, LeadingMarginSpan::class.java).single()
        assertEquals(0, pixelMargin.getLeadingMargin(true))
        assertEquals(12, pixelMargin.getLeadingMargin(false))

        val cascade = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="text-indent:2em hanging;text-indent:10%">Cascade reset</p>""", density = 1f,
        )
        val cascadeStart = cascade.spanned.toString().indexOf("Cascade reset")
        assertFalse(cascade.spanned.getSpans(cascadeStart, cascadeStart + 1,
            LegadoPageHtmlSpannedParser.CssTextIndentPercentSpan::class.java).single().hanging)
        assertTrue(cascade.sourceLayoutMap?.layoutLengthUtf16 == cascade.spanned.length)

        val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { text-indent: 2em each-line; }</style><p>Unsupported flag</p>""", density = 1f,
        )
        assertTrue(unsupported.unsupportedReason != null)
    }

    @Test
    fun quotedBracesInsideAttributeSelectorsDoNotTerminateCssRules() {
        val html = """<style>p[data-token="a{b}"] { color: #ff0000; }</style><p data-token="a{b}">Quoted</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val start = parsed.spanned.toString().indexOf("Quoted")
        val colors = parsed.spanned.getSpans(
            start, start + "Quoted".length,
            android.text.style.ForegroundColorSpan::class.java,
        )
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertEquals(html.indexOf("Quoted"), parsed.sourceLayoutMap?.layoutToSource(start))
    }

    @Test
    fun malformedEmbeddedCssRuleFailsClosedInsteadOfPublishingPartialStyles() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<style>p { color: #ff0000; </style><p>Visible</p>",
            density = 1f,
        )
        assertEquals("html-css-rule-syntax-unsupported", parsed.unsupportedReason)
    }

    @Test
    fun notPseudoUsesItsArgumentSpecificityDuringCascade() {
        val parsed = LegadoPageHtmlSpannedParser.parse(
            "<style>#headline { color: #ff0000; } p:not(#excluded) { color: #0000ff; }</style>" +
                "<p id='headline'>Specificity</p>",
            density = 1f,
        )
        val start = parsed.toString().indexOf("Specificity")
        val colors = parsed.getSpans(
            start, start + "Specificity".length,
            android.text.style.ForegroundColorSpan::class.java,
        )
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.BLUE })
        assertFalse(colors.any { it.foregroundColor == android.graphics.Color.RED })
    }

    @Test
    fun cssImportantFlagAllowsWhitespaceBetweenBangAndKeywordAndPreservesCascadePriority() {
        val html = """
            <style>
                p { color: #0000ff ! important; }
                #specific { color: #ff0000; }
                #inline { color: #ff0000 !important; }
            </style>
            <p id="specific">Stylesheet important</p>
            <p id="inline" style="color: #0000ff ! important">Inline important</p>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val text = parsed.spanned.toString()

        fun colorsFor(value: String): List<Int> {
            val start = text.indexOf(value)
            assertTrue(start >= 0)
            return parsed.spanned.getSpans(
                start, start + value.length,
                android.text.style.ForegroundColorSpan::class.java,
            ).map { it.foregroundColor }
        }

        assertEquals(null, parsed.unsupportedReason)
        assertTrue(colorsFor("Stylesheet important").contains(android.graphics.Color.BLUE))
        assertFalse(colorsFor("Stylesheet important").contains(android.graphics.Color.RED))
        assertTrue(colorsFor("Inline important").contains(android.graphics.Color.BLUE))
        assertFalse(colorsFor("Inline important").contains(android.graphics.Color.RED))
    }

    @Test
    fun adjacentAndGeneralSiblingSelectorsMatchTheLiveHtmlTree() {
        val parsed = LegadoPageHtmlSpannedParser.parse(
            "<style>.lead + p { color: #ff0000; } .lead ~ p { font-style: italic; }</style>" +
                "<div><p class='lead'>Lead</p><p>Adjacent</p><p>Later</p></div>",
            density = 1f,
        )
        val text = parsed.toString()
        val adjacent = text.indexOf("Adjacent")
        val later = text.indexOf("Later")
        val adjacentColors = parsed.getSpans(
            adjacent, adjacent + "Adjacent".length,
            android.text.style.ForegroundColorSpan::class.java,
        )
        val adjacentStyles = parsed.getSpans(
            adjacent, adjacent + "Adjacent".length,
            android.text.style.StyleSpan::class.java,
        )
        val laterColors = parsed.getSpans(
            later, later + "Later".length,
            android.text.style.ForegroundColorSpan::class.java,
        )
        val laterStyles = parsed.getSpans(
            later, later + "Later".length,
            android.text.style.StyleSpan::class.java,
        )
        assertTrue(adjacentColors.any { it.foregroundColor == android.graphics.Color.RED })
        assertTrue(adjacentStyles.any { it.style and android.graphics.Typeface.ITALIC != 0 })
        assertFalse(laterColors.any { it.foregroundColor == android.graphics.Color.RED })
        assertTrue(laterStyles.any { it.style and android.graphics.Typeface.ITALIC != 0 })
    }

    @Test
    fun beforeAndAfterPseudoElementsGenerateStyledSyntheticTextWithStableSourceOffsets() {
        val html = """<style>p::before { content: "["; color: #ff0000; } p::after { content: "]"; }</style><p>Body</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val text = parsed.spanned.toString()
        val bodyStart = text.indexOf("Body")
        val beforeStart = text.indexOf('[')
        val afterStart = text.indexOf(']')
        val map = requireNotNull(parsed.sourceLayoutMap)
        val synthetic = parsed.spanned.getSpans(
            0, parsed.spanned.length,
            LegadoPageHtmlSpannedParser.SyntheticSourceSpan::class.java,
        )
        val before = synthetic.single { !it.after }
        val after = synthetic.single { it.after }
        val colors = parsed.spanned.getSpans(
            beforeStart, beforeStart + 1,
            android.text.style.ForegroundColorSpan::class.java,
        )
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(text.contains("[Body]"))
        assertEquals(2, before.elementIndex)
        assertEquals(2, after.elementIndex)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertEquals(html.indexOf("<p>") + "<p>".length, map.layoutToSource(beforeStart))
        assertEquals(html.indexOf("</p>"), map.layoutToSource(afterStart))
        assertEquals(bodyStart, map.sourceToLayout(html.indexOf("Body")))
        assertEquals(html.indexOf("Body"), map.layoutToSource(bodyStart))
    }

    @Test
    fun pseudoElementAttributeContentResolvesAgainstTheMatchedElement() {
        val parsed = LegadoPageHtmlSpannedParser.parse(
            """<style>p::before { content: "[" attr(data-label) "]"; }</style><p data-label="Chapter">Body</p>""",
            density = 1f,
        )
        assertTrue(parsed.toString().contains("[Chapter]Body"))
    }

    @Test
    fun pseudoElementMustBeTerminalInItsSelectorCompound() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p::before.extra { content: "x"; }</style><p class="extra">Body</p>""",
            density = 1f,
        )
        assertEquals("html-css-selector-unsupported", parsed.unsupportedReason)
    }

    @Test
    fun pseudoElementCounterContentUsesScopedCounterResetAndIncrement() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                section { counter-reset: chapter; }
                section > div { counter-increment: chapter; }
                section > div::before { content: counter(chapter, decimal-leading-zero) ". "; }
            </style><section><div>First</div><div>Second</div></section>""",
            density = 1f,
        )
        val text = parsed.spanned.toString()
        assertTrue(text.contains("01. First"))
        assertTrue(text.contains("02. Second"))
        assertEquals(null, parsed.unsupportedReason)
    }

    @Test
    fun pseudoElementCounterIncrementRunsBeforeBeforeContentAndPersistsAcrossSiblings() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                ol { counter-reset: item; }
                li::before { counter-increment: item; content: counter(item) ". "; }
            </style><ol><li>One</li><li>Two</li></ol>""",
            density = 1f,
        )
        val text = parsed.spanned.toString()
        assertTrue(text.contains("1. One"))
        assertTrue(text.contains("2. Two"))
        assertEquals(null, parsed.unsupportedReason)
    }

    @Test
    fun pseudoElementCounterIncrementRunsAfterChildrenBeforeFollowingSibling() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                section { counter-reset: item; }
                div::after { counter-increment: item; content: counter(item); }
                p::before { content: counter(item) ". "; }
            </style><section><div>First</div><p>Next</p></section>""",
            density = 1f,
        )
        val text = parsed.spanned.toString()
        assertTrue(text.contains("First1"))
        assertTrue(text.contains("1. Next"))
        assertEquals(null, parsed.unsupportedReason)
    }

    @Test
    fun pseudoElementCounterSetUpdatesTheNearestExistingScope() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                section { counter-reset: item 2; }
                p:first-child::before { counter-set: item 7; content: counter(item) ". "; }
                p + p::before { content: counter(item) ". "; }
            </style><section><p>Seven</p><p>Still seven</p></section>""",
            density = 1f,
        )
        val text = parsed.spanned.toString()
        assertTrue(text.contains("7. Seven"))
        assertTrue(text.contains("7. Still seven"))
        assertEquals(null, parsed.unsupportedReason)
    }

    @Test
    fun pseudoElementCounterResetCreatesOnlyPseudoScopedCounter() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                p::before { counter-reset: local 9; content: counter(local) ". "; }
            </style><p>Nine</p>""",
            density = 1f,
        )
        assertTrue(parsed.spanned.toString().contains("9. Nine"))
        assertEquals(null, parsed.unsupportedReason)
    }

    @Test
    fun pseudoElementCountersFunctionIncludesNestedCounterScopes() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                section { counter-reset: chapter 1; }
                section > div { counter-reset: chapter 2; }
                section > div::before { content: counters(chapter, ".") " "; }
            </style><section><div>Nested</div></section>""",
            density = 1f,
        )
        assertTrue(parsed.toString().contains("1.2 Nested"))
        assertEquals(null, parsed.unsupportedReason)
    }

    @Test
    fun pseudoElementQuoteKeywordsRespectBeforeAndAfterOrder() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                p { quotes: "«" "»" "‹" "›"; }
                p::before { content: open-quote; }
                p::after { content: close-quote; }
            </style><p>Quoted</p>""",
            density = 1f,
        )
        assertTrue(parsed.spanned.toString().contains("«Quoted»"))
        assertEquals(null, parsed.unsupportedReason)
    }

    @Test
    fun nestedPseudoElementQuoteKeywordsUseNestedQuotePairs() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>
                p { quotes: "«" "»" "‹" "›"; }
                p::before { content: open-quote; }
                p::after { content: close-quote; }
                span::before { content: open-quote; }
                span::after { content: close-quote; }
            </style><p><span>Nested</span></p>""",
            density = 1f,
        )
        assertTrue(parsed.spanned.toString().contains("«‹Nested›»"))
        assertEquals(null, parsed.unsupportedReason)
    }

    @Test
    fun unsupportedPseudoElementContentStillFailsClosedForUnknownFunctions() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p::before { content: counter(item, unknown-style); }</style><p>Body</p>""",
            density = 1f,
        )
        assertEquals("html-css-pseudo-content-unsupported", parsed.unsupportedReason)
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
        val encodedSource = source.replace("\"", "&quot;")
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


    @Test
    fun imageSourceCollectorMatchesHtmlParserQuotesEntitiesAndIgnoresNonHtmlText() {
        val sources = LegadoPageHtmlSpannedParser.collectImageSources(
            listOf(
                "<img src='single.png'><IMG ALT=x SRC=unquoted.png>" +
                    "<img data-src='lazy.png' src=\"entity&amp;name.png\">",
                "<!-- <img src='comment.png'> -->" +
                    "<script>const x = \"<img src='script.png'>\";</script>" +
                    "<style>.x:after{content:\"<img src='css.png'>\"}</style>" +
                    "<img src='single.png'>",
            ),
        )
        assertEquals(listOf("single.png", "unquoted.png", "entity&name.png"), sources)
    }

    @Test
    fun htmlIdAndLegacyAnchorNameMapToVisibleSourceOffsets() {
        val html = "<p id='sec&amp;tion'>Alpha &amp; beta</p><a name='legacy'></a>" +
            "<p>Tail</p><p id='duplicate'>first duplicate</p><p id='duplicate'>second duplicate</p>" +
            "<script><p id='ignored'>not visible</p></script>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val anchors = parsed.anchorSourceOffsets
        assertEquals(html.indexOf("Alpha"), anchors["sec&tion"])
        assertEquals(html.indexOf("Tail"), anchors["legacy"])
        assertEquals(html.indexOf("first duplicate"), anchors["duplicate"])
        assertFalse(anchors.containsKey("ignored"))
        val sourceMap = requireNotNull(parsed.sourceLayoutMap)
        val measured = sourceMap.sourceToLayout(anchors.getValue("sec&tion"))
        assertEquals(parsed.spanned.toString().indexOf("Alpha"), measured)
    }

    @Test
    fun htmlFragmentAttributesAcceptWhitespaceAroundEqualsAndUnquotedValues() {
        val html = "<p id = unquoted>Alpha</p><a name = 'legacy'>Beta</a>"
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)

        assertEquals(html.indexOf("Alpha"), parsed.anchorSourceOffsets["unquoted"])
        assertEquals(html.indexOf("Beta"), parsed.anchorSourceOffsets["legacy"])
    }


    @Test
    fun screenAndAllMediaRulesAreAppliedWhilePrintRulesAreIgnored() {
        val html = """<style>
            @media screen { p { color: #ff0000; } }
            @media all { p { font-weight: bold; } }
            @media print { p { color: #0000ff; } }
            @media only screen, print { p { text-decoration: underline; } }
        </style><p>Media text</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val start = parsed.spanned.toString().indexOf("Media text")
        val colors = parsed.spanned.getSpans(
            start, start + "Media text".length,
            android.text.style.ForegroundColorSpan::class.java,
        )
        val styles = parsed.spanned.getSpans(
            start, start + "Media text".length,
            android.text.style.StyleSpan::class.java,
        )
        val decorations = parsed.spanned.getSpans(
            start, start + "Media text".length,
            android.text.style.UnderlineSpan::class.java,
        )

        assertEquals(null, parsed.unsupportedReason)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertFalse(colors.any { it.foregroundColor == android.graphics.Color.BLUE })
        assertTrue(styles.any { it.style and android.graphics.Typeface.BOLD != 0 })
        assertTrue(decorations.isNotEmpty())
        assertEquals(html.indexOf("Media text"), parsed.sourceLayoutMap?.layoutToSource(start))
    }

    @Test
    fun negatedMediaTypesUseTheSameScreenClassificationAsStylesheetResources() {
        val html = """<style>
            @media not print { p { color: #ff0000; } }
            @media not screen { p { background-color: #0000ff; } }
            @media not all { p { font-weight: bold; } }
            @media not screen, not print { p { text-decoration: underline; } }
        </style><p>Negated media</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val start = parsed.spanned.toString().indexOf("Negated media")
        val end = start + "Negated media".length
        val colors = parsed.spanned.getSpans(
            start, end, android.text.style.ForegroundColorSpan::class.java,
        )
        val backgrounds = parsed.spanned.getSpans(
            start, end, android.text.style.BackgroundColorSpan::class.java,
        )
        val styles = parsed.spanned.getSpans(
            start, end, android.text.style.StyleSpan::class.java,
        )
        val decorations = parsed.spanned.getSpans(
            start, end, android.text.style.UnderlineSpan::class.java,
        )

        assertEquals(null, parsed.unsupportedReason)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertFalse(backgrounds.any { it.backgroundColor == android.graphics.Color.BLUE })
        assertFalse(styles.any { it.style and android.graphics.Typeface.BOLD != 0 })
        assertTrue(decorations.isNotEmpty())
        assertEquals(html.indexOf("Negated media"), parsed.sourceLayoutMap?.layoutToSource(start))
    }

    @Test
    fun nestedNegatedMediaRulesUseTheSameScreenClassificationRecursively() {
        val html = """<style>
            @media not print { @media not all { p { color: #ff0000; } } }
            @media not print { @media screen { p { font-weight: bold; } } }
        </style><p>Nested negation</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val start = parsed.spanned.toString().indexOf("Nested negation")
        val colors = parsed.spanned.getSpans(
            start, start + "Nested negation".length,
            android.text.style.ForegroundColorSpan::class.java,
        )
        val styles = parsed.spanned.getSpans(
            start, start + "Nested negation".length,
            android.text.style.StyleSpan::class.java,
        )

        assertEquals(null, parsed.unsupportedReason)
        assertFalse(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertTrue(styles.any { it.style and android.graphics.Typeface.BOLD != 0 })
    }

    @Test
    fun nonScreenMediaTypesAreIgnoredAndNegatedTypesApplyToCanvas() {
        val html = """<style>
            @media speech { p { color: #0000ff; } }
            @media only projection { p { font-weight: bold; } }
            @media not speech { p { color: #ff0000; } }
            @media not projection, only print { p { text-decoration: underline; } }
        </style><p>Media type fallback</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val start = parsed.spanned.toString().indexOf("Media type fallback")
        val end = start + "Media type fallback".length
        val colors = parsed.spanned.getSpans(
            start, end, android.text.style.ForegroundColorSpan::class.java,
        )
        val styles = parsed.spanned.getSpans(
            start, end, android.text.style.StyleSpan::class.java,
        )
        val decorations = parsed.spanned.getSpans(
            start, end, android.text.style.UnderlineSpan::class.java,
        )

        assertEquals(null, parsed.unsupportedReason)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertFalse(colors.any { it.foregroundColor == android.graphics.Color.BLUE })
        assertFalse(styles.any { it.style and android.graphics.Typeface.BOLD != 0 })
        assertTrue(decorations.isNotEmpty())
        assertEquals(html.indexOf("Media type fallback"), parsed.sourceLayoutMap?.layoutToSource(start))
    }

    @Test
    fun mediaTypeCommentsDoNotMarkNativeLayoutUnsupported() {
        val html = """<style>
            @media /* leading */ screen /* trailing */ { p { color: #ff0000; } }
            @media not /* split */ print { p { text-decoration: underline; } }
            @media /* unterminated { p { font-weight: bold; } }
        </style><p>CSS comment media</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val start = parsed.spanned.toString().indexOf("CSS comment media")
        val end = start + "CSS comment media".length
        val colors = parsed.spanned.getSpans(
            start, end, android.text.style.ForegroundColorSpan::class.java,
        )
        val decorations = parsed.spanned.getSpans(
            start, end, android.text.style.UnderlineSpan::class.java,
        )

        assertTrue(parsed.unsupportedReason != null)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertTrue(decorations.isNotEmpty())
    }

    @Test
    fun nestedScreenMediaRulesAreFlattenedWithoutChangingSourceOffsets() {
        val html = """<style>@media screen { @media all { p { color: #ff0000; } } }</style><p>Nested media</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val start = parsed.spanned.toString().indexOf("Nested media")
        val colors = parsed.spanned.getSpans(
            start, start + "Nested media".length,
            android.text.style.ForegroundColorSpan::class.java,
        )

        assertEquals(null, parsed.unsupportedReason)
        assertTrue(colors.any { it.foregroundColor == android.graphics.Color.RED })
        assertEquals(html.indexOf("Nested media"), parsed.sourceLayoutMap?.layoutToSource(start))
    }

    @Test
    fun conditionalMediaFeaturesRemainFailClosedUntilViewportEvaluationExists() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>@media screen and (min-width: 600px) { p { color: #ff0000; } }</style><p>Conditional</p>""",
            density = 1f,
        )

        assertEquals("html-css-media-query-unsupported", parsed.unsupportedReason)
    }


    @Test
    fun htmlImageAltTextIsPreservedWithDecodedImageSource() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<img src="diagram&amp;detail.png" alt="Diagram &amp; detail">""",
            density = 1f,
        )
        assertEquals(listOf("Diagram & detail"), parsed.imageAltTexts["diagram&detail.png"])
    }

    @Test
    fun repeatedImageSourceRetainsNonEmptyDecorativeAndMissingAltSlots() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<img src="same.png" alt="First &amp; primary"><img src="same.png" alt="Second"><img src="same.png" alt=""><img src="same.png">""",
            density = 1f,
        )

        assertEquals(
            listOf("First & primary", "Second", "", null),
            parsed.imageAltTexts["same.png"],
        )
    }

    @Test
    fun imageUrlPreprocessingStripsOnlyC0AndSpaceAndPreservesAltWhitespace() {
        val html = "<img src=\" \tcover.png\r\n \" alt=\"  Diagram  \">"
        assertEquals(listOf("cover.png"), LegadoPageHtmlSpannedParser.collectImageSources(listOf(html)))
        assertEquals(mapOf("cover.png" to listOf("  Diagram  ")),
            LegadoPageHtmlSpannedParser.collectImageAltTexts(html))

        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html,
            density = 1f,
            imageSizes = mapOf("cover.png" to LegadoPageImageSize(90, 45)),
            visibleWidthPx = 300,
        )
        val image = parsed.spanned.getSpans(0, parsed.spanned.length, ImageSpan::class.java).single()
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("cover.png", image.source)
        assertEquals(90, image.drawable.bounds.width())
        assertTrue(parsed.sourceLayoutMap != null)
        assertEquals(listOf("  Diagram  "), parsed.imageAltTexts["cover.png"])
    }

    @Test
    fun imageUrlAndWhitespaceOnlyAltPreserveNbspAsData() {
        val source = "\u00A0cover.png\u00A0"
        assertEquals("\u00A0", LegadoPageExternalStylesheetResolver.normalizeHtmlUrlAttribute("\u00A0"))
        val html = "<img src=\"$source\" alt=\"   \">"
        assertEquals(listOf(source), LegadoPageHtmlSpannedParser.collectImageSources(listOf(html)))
        assertEquals(mapOf(source to listOf("   ")), LegadoPageHtmlSpannedParser.collectImageAltTexts(html))

        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html,
            density = 1f,
            imageSizes = mapOf(source to LegadoPageImageSize(70, 35)),
            visibleWidthPx = 300,
        )
        val image = parsed.spanned.getSpans(0, parsed.spanned.length, ImageSpan::class.java).single()
        assertEquals(null, parsed.unsupportedReason)
        assertEquals(source, image.source)
        assertEquals(70, image.drawable.bounds.width())
        assertTrue(parsed.sourceLayoutMap != null)
        assertEquals(listOf("   "), parsed.imageAltTexts[source])
    }

    @Test
    fun cssTextAlignJustifyProducesAParagraphScopedNativeMarker() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<p style=\"text-align: justify\">one two three</p>",
            density = 1f,
        )
        val start = parsed.spanned.toString().indexOf("one")
        val end = parsed.spanned.toString().indexOf("three") + "three".length
        assertEquals(null, parsed.unsupportedReason)
        assertTrue(parsed.spanned.getSpans(
            start, end, LegadoPageHtmlSpannedParser.FullJustifySpan::class.java,
        ).isNotEmpty())
        assertTrue(parsed.spanned.getSpans(
            start, end, android.text.style.AlignmentSpan::class.java,
        ).any { it.alignment == android.text.Layout.Alignment.ALIGN_NORMAL })

        val profileParsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<p class=\"reader-paragraph\">profile styled paragraph</p>",
            density = 1f,
            additionalCss = ".reader-paragraph { text-align: justify; }",
        )
        val profileStart = profileParsed.spanned.toString().indexOf("profile")
        assertEquals(null, profileParsed.unsupportedReason)
        assertTrue(profileParsed.spanned.getSpans(
            profileStart, profileStart + "profile".length,
            LegadoPageHtmlSpannedParser.FullJustifySpan::class.java,
        ).isNotEmpty())
    }

    @Test
    fun cssTextIndentEmIsDeferredAsAComputedFontRelativeMarker() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<div style=\"font-size:1.5em\"><p style=\"text-indent:2em\">Indented</p></div>",
            density = 1f,
        )
        val start = parsed.spanned.toString().indexOf("Indented")
        assertEquals(null, parsed.unsupportedReason)
        val marker = parsed.spanned.getSpans(
            start, start + "Indented".length,
            LegadoPageHtmlSpannedParser.CssTextIndentEmSpan::class.java,
        ).single()
        assertEquals(2f, marker.em, 0f)
    }

    @Test
    fun inlineTextAlignJustifyRemainsFailClosed() {
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            "<p><span style=\"text-align:justify\">inline</span></p>",
            density = 1f,
        )
        assertEquals("html-css-justify-inline-unsupported", parsed.unsupportedReason)
    }
    @Test
    fun cssTextDecorationLineLonghandReachesNativeSpansAndObeysShorthandOrder() {
        val html = """
            <style>
                .sheet { text-decoration-line: underline overline line-through;
                    text-decoration-color: #123456; text-decoration-style: dotted;
                    text-decoration-thickness: 2px; }
            </style>
            <p class="sheet">Sheet</p>
            <p style="text-decoration-line: underline; text-decoration: overline">Shorthand</p>
            <p style="text-decoration: underline; text-decoration-line: line-through">Longhand</p>
            <p style="text-decoration-line: none">None</p>
            <p><u style="text-decoration-line: none">TagSoup</u></p>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        fun <T> hasSpan(word: String, type: Class<T>): Boolean {
            val start = text.indexOf(word)
            assertTrue("Missing fixture text: $word", start >= 0)
            return parsed.spanned.getSpans(start, start + 1, type).isNotEmpty()
        }
        assertTrue(hasSpan("Sheet", android.text.style.UnderlineSpan::class.java))
        assertTrue(hasSpan("Sheet", android.text.style.StrikethroughSpan::class.java))
        assertTrue(hasSpan("Sheet", LegadoPageHtmlSpannedParser.CssTextOverlineSpan::class.java))
        assertTrue(hasSpan("Sheet", LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java))
        assertEquals("dotted", parsed.spanned.getSpans(text.indexOf("Sheet"), text.indexOf("Sheet") + 1,
            LegadoPageHtmlSpannedParser.CssTextDecorationStyleSpan::class.java).single().style)
        val thickness = parsed.spanned.getSpans(text.indexOf("Sheet"), text.indexOf("Sheet") + 1,
            LegadoPageHtmlSpannedParser.CssTextDecorationThicknessSpan::class.java).single()
        assertEquals(2f, thickness.absolutePx ?: -1f, 0.001f)
        assertFalse(hasSpan("Shorthand", android.text.style.UnderlineSpan::class.java))
        assertTrue(hasSpan("Shorthand", LegadoPageHtmlSpannedParser.CssTextOverlineSpan::class.java))
        assertFalse(hasSpan("Longhand", android.text.style.UnderlineSpan::class.java))
        assertTrue(hasSpan("Longhand", android.text.style.StrikethroughSpan::class.java))
        assertFalse(hasSpan("None", android.text.style.UnderlineSpan::class.java))
        assertFalse(hasSpan("TagSoup", android.text.style.UnderlineSpan::class.java))
        val map = requireNotNull(parsed.sourceLayoutMap)
        assertEquals(text.length, map.layoutLengthUtf16)
        assertEquals(html.indexOf("Sheet"), map.layoutToSource(text.indexOf("Sheet")))
    }

    @Test
    fun cssTextUnderlineOffsetUsesBoundedAbsoluteAndFontRelativeMarkersWithoutChangingSourceOffsets() {
        val html = """
            <p style="text-decoration:underline;text-underline-offset:2px">Pixels</p>
            <p style="text-underline-offset:0.25em;text-decoration:underline">Em</p>
            <p style="text-decoration:underline;text-underline-offset:10%">Percent</p>
            <p style="text-decoration:underline;text-underline-offset:auto">Auto</p>
            <p style="text-decoration:underline;text-underline-offset:-1.5pt">Negative</p>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 2f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        fun offset(word: String) = parsed.spanned.getSpans(
            text.indexOf(word), text.indexOf(word) + 1,
            LegadoPageHtmlSpannedParser.CssTextUnderlineOffsetSpan::class.java,
        ).single()
        assertEquals(4f, offset("Pixels").absolutePx ?: -1f, 0.001f)
        assertEquals(0.25f, offset("Em").fraction ?: -1f, 0.001f)
        assertEquals(0.1f, offset("Percent").fraction ?: -1f, 0.001f)
        assertEquals(0f, offset("Auto").absolutePx ?: -1f, 0.001f)
        assertEquals(-4f, offset("Negative").absolutePx ?: 1f, 0.001f)
        val map = requireNotNull(parsed.sourceLayoutMap)
        assertEquals(text.length, map.layoutLengthUtf16)
        assertEquals(html.indexOf("Pixels"), map.layoutToSource(text.indexOf("Pixels")))
        val invalid = listOf("1", "from-font", "calc(2px)", "4097px", "17em", "1601%")
        invalid.forEach { value ->
            val rejected = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<span style="text-underline-offset:$value">Invalid</span>""", density = 1f,
            )
            assertTrue(value, rejected.unsupportedReason != null)
        }
    }


    @Test
    fun textDecorationShorthandAllowsNoneWithNonLineComponentsAndRejectsInvalidRgbColors() {
        val html = """
            <p style="text-decoration:none wavy #123456 2px">NoneStyle</p>
            <p style="text-decoration:none rgba(12, 34, 56, .5) 1pt">NoneColor</p>
            <p style="text-decoration:underline rgba(12, 34, 56, 1.)">AlphaOne</p>
        """.trimIndent()
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val text = parsed.spanned.toString()
        fun <T> spans(word: String, type: Class<T>) = parsed.spanned.getSpans(
            text.indexOf(word), text.indexOf(word) + word.length, type,
        )
        assertTrue(spans("NoneStyle", android.text.style.UnderlineSpan::class.java).isEmpty())
        assertEquals("wavy", spans("NoneStyle", LegadoPageHtmlSpannedParser.CssTextDecorationStyleSpan::class.java).single().style)
        assertEquals(2f, spans("NoneStyle", LegadoPageHtmlSpannedParser.CssTextDecorationThicknessSpan::class.java).single().absolutePx ?: -1f, 0.001f)
        assertEquals(0x800c2238.toInt(), spans("NoneColor", LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java).single().color)
        assertEquals(0xff0c2238.toInt(), spans("AlphaOne", LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java).single().color)
        assertEquals(text.length, parsed.sourceLayoutMap?.layoutLengthUtf16)
        val invalid = listOf("none underline", "none overline", "none none", "rgba(12, 34, 56, 1.5)", "rgba(12, 34, 56, 0..5)", "rgb(256, 34, 56)")
        invalid.forEach { value ->
            val rejected = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="text-decoration:$value">Invalid</p>""", density = 1f,
            )
            assertTrue(value, rejected.unsupportedReason != null)
        }
    }

    @Test
    fun mathMlMspaceNoBreakUsesWordJoinerAndRejectsUnmodeledBreakModes() {
        val html = """<math><mi>a</mi><mspace width="0.5em" linebreak="nobreak"/><mi>b</mi></math>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        assertEquals(null, parsed.unsupportedReason)
        val marker = parsed.spanned.indexOf('\u200B')
        assertTrue(marker > 0)
        assertEquals('\u2060', parsed.spanned[marker - 1])
        assertEquals('\u2060', parsed.spanned[marker + 1])
        assertEquals(12, parsed.spanned.getSpans(marker, marker + 1, LegadoPageHtmlSpannedParser.MathMlSpaceSpan::class.java).single().getSize(android.text.TextPaint().apply { textSize = 24f }, parsed.spanned, marker, marker + 1, null))
        val sourceMap = requireNotNull(parsed.sourceLayoutMap)
        assertTrue(sourceMap.layoutToSource(marker) in html.indexOf("<mspace")..html.indexOf("/>"))
        val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<math><mi>a</mi><mspace linebreak="newline"/><mi>b</mi></math>""", density = 1f,
        )
        assertEquals("html-mathml-inline-unsupported", unsupported.unsupportedReason)

        val nested = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<math><mrow><mi>a</mi><mspace width="0.5em" linebreak="nobreak"/><mi>b</mi></mrow></math>""",
            density = 1f,
        )
        assertEquals(null, nested.unsupportedReason)
        val nestedMarker = nested.spanned.indexOf('\u200B')
        assertTrue(nestedMarker > 0)
        assertEquals('\u2060', nested.spanned[nestedMarker - 1])
        assertEquals('\u2060', nested.spanned[nestedMarker + 1])

        val nestedUnsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<math><mrow><mi>a</mi><mspace linebreak="newline"/><mi>b</mi></mrow></math>""",
            density = 1f,
        )
        assertEquals("html-mathml-inline-unsupported", nestedUnsupported.unsupportedReason)
    }

    @Test
    fun layoutNeutralCssDefaultsPassParserAndNonDefaultsFailClosed() {
        val defaults = listOf(
            "visibility:visible", "opacity:1", "overflow:visible", "overflow-x:visible",
            "overflow-y:visible", "box-sizing:content-box", "text-overflow:clip",
            "border:none", "outline:none",
        )
        defaults.forEach { declaration ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="$declaration">Native default</p>""",
                density = 1f,
            )
            assertEquals(declaration, null, parsed.unsupportedReason)
            assertTrue(declaration, parsed.spanned.toString().contains("Native default"))
            val index = parsed.spanned.toString().indexOf("Native")
            assertTrue(declaration, parsed.spanned.getSpans(
                index, index + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
            ).any { it.property == declaration.substringBefore(':') })
        }
        listOf("visibility:hidden", "opacity:0.5", "overflow:hidden",
            "box-sizing:border-box", "text-overflow:ellipsis", "border:1px solid red")
            .forEach { declaration ->
                val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                    """<p style="$declaration">Unsupported</p>""",
                    density = 1f,
                )
                assertTrue(declaration, parsed.unsupportedReason != null)
            }
    }

    @Test
    fun explicitHyphensManualIsNativeButOtherModesFailClosed() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="hyphens:manual">Manual hyphenation default</p>""",
            density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        val index = inline.spanned.toString().indexOf("Manual")
        assertTrue(inline.spanned.getSpans(
            index, index + 1, LegadoPageHtmlSpannedParser.CssHyphensManualSpan::class.java,
        ).any { it.depth > 0 })

        listOf("none", "auto", "inherit").forEach { mode ->
            val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="hyphens:$mode">Hyphenation</p>""",
                density = 1f,
            )
            assertTrue("$mode must remain unsupported", unsupported.unsupportedReason != null)
        }
    }

    @Test
    fun explicitDirectionLtrIsNativeButRtlDirectionRemainsUnsupported() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="direction:ltr">Plain left-to-right</p>""",
            density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        val index = inline.spanned.toString().indexOf("Plain")
        assertTrue(inline.spanned.getSpans(
            index, index + 1, LegadoPageHtmlSpannedParser.CssDirectionLtrSpan::class.java,
        ).any { it.depth > 0 })

        val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="direction:rtl">RTL</p>""",
            density = 1f,
        )
        assertTrue(unsupported.unsupportedReason != null)
    }

    @Test
    fun explicitTextTransformNoneIsNativeButVisualTransformsFailClosed() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="text-transform:none">Unchanged glyphs</p>""",
            density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        assertTrue(inline.spanned.toString().contains("Unchanged glyphs"))
        assertEquals(inline.spanned.length, inline.sourceLayoutMap?.layoutLengthUtf16)

        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { text-transform:none; }</style><p>Unchanged stylesheet glyphs</p>""",
            density = 1f,
        )
        assertEquals(null, stylesheet.unsupportedReason)
        assertTrue(stylesheet.spanned.toString().contains("Unchanged stylesheet glyphs"))

        listOf("uppercase", "lowercase", "capitalize", "full-width").forEach { transform ->
            val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="text-transform:$transform">Transform</p>""",
                density = 1f,
            )
            assertTrue("$transform must remain fail-closed", unsupported.unsupportedReason != null)
        }
    }

    @Test
    fun explicitHorizontalWritingModeIsNativeDefaultWhileVerticalModesFailClosed() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="writing-mode:horizontal-tb">Horizontal inline</p>""",
            density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        assertTrue(inline.spanned.toString().contains("Horizontal inline"))
        assertEquals(inline.spanned.length, inline.sourceLayoutMap?.layoutLengthUtf16)

        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { writing-mode: horizontal-tb; }</style><p>Horizontal stylesheet</p>""",
            density = 1f,
        )
        assertEquals(null, stylesheet.unsupportedReason)
        assertTrue(stylesheet.spanned.toString().contains("Horizontal stylesheet"))
        assertEquals(stylesheet.spanned.length, stylesheet.sourceLayoutMap?.layoutLengthUtf16)

        listOf("vertical-rl", "vertical-lr", "sideways-rl", "sideways-lr").forEach { mode ->
            val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="writing-mode:$mode">Vertical flow</p>""",
                density = 1f,
            )
            assertTrue("$mode must remain fail-closed", unsupported.unsupportedReason != null)
        }
    }

    @Test
    fun textOrientationMixedIsNativeNoOpOnlyForHorizontalWritingMode() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="writing-mode:horizontal-tb;text-orientation:mixed">Horizontal mixed orientation</p>""",
            density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        assertTrue(inline.spanned.toString().contains("Horizontal mixed orientation"))
        val index = inline.spanned.toString().indexOf("Horizontal")
        assertTrue(inline.spanned.getSpans(
            index, index + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).any { it.property == "text-orientation" })

        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { writing-mode:horizontal-tb; text-orientation:mixed; }</style><p>Mixed stylesheet orientation</p>""",
            density = 1f,
        )
        assertEquals(null, stylesheet.unsupportedReason)
        assertTrue(stylesheet.spanned.toString().contains("Mixed stylesheet orientation"))
        assertEquals(stylesheet.spanned.length, stylesheet.sourceLayoutMap?.layoutLengthUtf16)

        listOf("upright", "sideways", "use-glyph-orientation", "inherit").forEach { mode ->
            val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="text-orientation:$mode">Unsupported orientation</p>""", density = 1f,
            )
            assertTrue("$mode must remain fail-closed", unsupported.unsupportedReason != null)
        }
    }

    @Test
    fun unicodeBidiNormalIsNativeNoOpAndOtherModesFailClosed() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="unicode-bidi:normal">Plain bidi flow</p>""", density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        val inlineIndex = inline.spanned.toString().indexOf("Plain")
        assertTrue(inline.spanned.getSpans(
            inlineIndex, inlineIndex + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).any { it.property == "unicode-bidi" })

        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { unicode-bidi:normal; }</style><p>Stylesheet bidi default</p>""", density = 1f,
        )
        assertEquals(null, stylesheet.unsupportedReason)
        listOf("embed", "bidi-override", "isolate", "isolate-override", "plaintext", "inherit")
            .forEach { mode ->
                val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                    """<p style="unicode-bidi:$mode">Unsupported</p>""", density = 1f,
                )
                assertTrue(mode, unsupported.unsupportedReason != null)
            }
    }

    @Test
    fun textAlignLastAutoIsNativeNoOpAndExplicitAlignmentModesFailClosed() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="text-align:justify;text-align-last:auto">Automatic final line</p>""",
            density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        assertTrue(inline.spanned.toString().contains("Automatic final line"))
        val index = inline.spanned.toString().indexOf("Automatic")
        assertTrue(inline.spanned.getSpans(
            index, index + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).any { it.property == "text-align-last" })
        assertEquals(inline.spanned.length, inline.sourceLayoutMap?.layoutLengthUtf16)

        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { text-align-last:auto; }</style><p>Automatic stylesheet alignment</p>""",
            density = 1f,
        )
        assertEquals(null, stylesheet.unsupportedReason)
        assertTrue(stylesheet.spanned.toString().contains("Automatic stylesheet alignment"))
        assertEquals(stylesheet.spanned.length, stylesheet.sourceLayoutMap?.layoutLengthUtf16)

        listOf("start", "end", "left", "right", "center", "justify", "inherit").forEach { mode ->
            val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="text-align-last:$mode">Unsupported last-line alignment</p>""", density = 1f,
            )
            assertTrue("$mode must remain fail-closed", unsupported.unsupportedReason != null)
        }
    }

    @Test
    fun textEmphasisStyleNoneIsNativeNoOpAndVisibleMarkStylesFailClosed() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="text-emphasis-style:none">No emphasis marks</p>""",
            density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        assertTrue(inline.spanned.toString().contains("No emphasis marks"))
        val index = inline.spanned.toString().indexOf("No emphasis")
        assertTrue(inline.spanned.getSpans(
            index, index + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).any { it.property == "text-emphasis-style" })
        assertEquals(inline.spanned.length, inline.sourceLayoutMap?.layoutLengthUtf16)

        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { text-emphasis-style:none; }</style><p>No emphasis stylesheet</p>""",
            density = 1f,
        )
        assertEquals(null, stylesheet.unsupportedReason)
        assertTrue(stylesheet.spanned.toString().contains("No emphasis stylesheet"))
        assertEquals(stylesheet.spanned.length, stylesheet.sourceLayoutMap?.layoutLengthUtf16)

        listOf("filled", "open", "dot", "circle", "sesame", "double-circle", "inherit").forEach { style ->
            val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="text-emphasis-style:$style">Visible emphasis</p>""", density = 1f,
            )
            assertTrue("$style must remain fail-closed", unsupported.unsupportedReason != null)
        }
    }

    @Test
    fun backgroundClipBorderBoxIsNativeNoOpAndOtherClipsFailClosed() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="background-clip:border-box">Rectangular default clip</p>""",
            density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        val index = inline.spanned.toString().indexOf("Rectangular")
        assertTrue(inline.spanned.getSpans(
            index, index + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).any { it.property == "background-clip" })

        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { background-clip:border-box; }</style><p>Stylesheet clip default</p>""",
            density = 1f,
        )
        assertEquals(null, stylesheet.unsupportedReason)
        listOf("padding-box", "content-box", "text", "inherit").forEach { value ->
            val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="background-clip:$value">Clip</p>""",
                density = 1f,
            )
            assertTrue(value, unsupported.unsupportedReason != null)
        }
    }

    @Test
    fun backgroundImageNoneIsNativeNoOpAndActualImageLayersFailClosed() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="background-image:none">No background image layer</p>""", density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        assertTrue(inline.spanned.toString().contains("No background image layer"))
        val index = inline.spanned.toString().indexOf("No background")
        assertTrue(inline.spanned.getSpans(
            index, index + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).any { it.property == "background-image" })
        assertEquals(inline.spanned.length, inline.sourceLayoutMap?.layoutLengthUtf16)

        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>p { background-image:none; }</style><p>No background stylesheet</p>""", density = 1f,
        )
        assertEquals(null, stylesheet.unsupportedReason)
        assertTrue(stylesheet.spanned.toString().contains("No background stylesheet"))
        assertEquals(stylesheet.spanned.length, stylesheet.sourceLayoutMap?.layoutLengthUtf16)

        listOf("url(cover.png)", "linear-gradient(red, blue)", "inherit").forEach { layer ->
            val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="background-image:$layer">Must render image layer</p>""", density = 1f,
            )
            assertTrue("$layer must remain fail-closed", unsupported.unsupportedReason != null)
        }
    }

    @Test
    fun backgroundLayerInitialValuesAreNativeNoOpsAndNonDefaultsFailClosed() {
        val defaults = listOf(
            "background-image:none", "background-repeat:repeat",
            "background-position:0% 0%", "background-size:auto",
            "background-attachment:scroll", "background-origin:padding-box",
        )
        defaults.forEach { declaration ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="$declaration">No background image layer</p>""", density = 1f,
            )
            assertEquals(declaration, null, parsed.unsupportedReason)
            val index = parsed.spanned.toString().indexOf("No background")
            assertTrue(declaration, parsed.spanned.getSpans(
                index, index + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
            ).any { it.property == declaration.substringBefore(':') })
            assertEquals(parsed.spanned.length, parsed.sourceLayoutMap?.layoutLengthUtf16)
        }
        val unsupported = listOf(
            "background-repeat:no-repeat", "background-repeat:space",
            "background-position:center", "background-position:10px 20px",
            "background-size:cover", "background-size:contain",
            "background-attachment:fixed", "background-attachment:local",
            "background-origin:border-box", "background-origin:content-box",
        )
        unsupported.forEach { declaration ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="$declaration">Unsupported background layer</p>""", density = 1f,
            )
            assertTrue(declaration, parsed.unsupportedReason != null)
        }
    }

    @Test
    fun boundedMarginPaddingShorthandExpandsAndPreservesDeclarationOrder() {
        val zero = listOf("margin:0", "margin:0px", "margin:0pt", "margin:0%", "margin-right:0", "margin-right:0%",
            "padding:0", "padding:0px", "padding:0pt", "padding:0%", "padding-right:0", "padding-right:0%")
        zero.forEach { declaration ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="$declaration">Zero box spacing</p>""", density = 1f)
            assertEquals(declaration, null, parsed.unsupportedReason)
            val index = parsed.spanned.toString().indexOf("Zero")
            assertTrue(declaration, parsed.spanned.getSpans(index, index + 1,
                LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java)
                .any { it.property == declaration.substringBefore(':') })
        }
        val expanded = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin:4px 8px 12px 16px;padding:2pt 3pt">Expanded spacing</p>""", density = 1f)
        assertEquals(null, expanded.unsupportedReason)
        val textStart = expanded.spanned.toString().indexOf("Expanded")
        val right = expanded.spanned.getSpans(textStart, textStart + 1,
            LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java).single()
        assertEquals(12, right.insetPx)
        val left = expanded.spanned.getSpans(textStart, textStart + 1,
            android.text.style.LeadingMarginSpan.Standard::class.java).single()
        assertEquals(20, left.getLeadingMargin(true))
        val order = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin:4px 8px;margin-right:2px;padding:2px 3px;padding-left:1px">Order</p>""", density = 1f)
        assertEquals(null, order.unsupportedReason)
        val orderStart = order.spanned.toString().indexOf("Order")
        val orderRight = order.spanned.getSpans(orderStart, orderStart + 1,
            LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java).single()
        assertEquals(5, orderRight.insetPx)
        val orderLeft = order.spanned.getSpans(orderStart, orderStart + 1,
            android.text.style.LeadingMarginSpan.Standard::class.java).single()
        assertEquals(9, orderLeft.getLeadingMargin(true))
        val resetMarker = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin:0;margin-right:2px;padding:0;padding-right:3px">Reset no-op marker</p>""", density = 1f)
        assertEquals(null, resetMarker.unsupportedReason)
        val resetStart = resetMarker.spanned.toString().indexOf("Reset")
        assertTrue(resetMarker.spanned.getSpans(resetStart, resetStart + 1,
            LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java)
            .none { it.property == "margin" || it.property == "padding" })
        assertEquals(5, resetMarker.spanned.getSpans(resetStart, resetStart + 1,
            LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java).single().insetPx)

        val shorthandClearsEarlierSideNoOps = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin-left:0;margin-right:0;margin-top:0;margin-bottom:0;padding-left:0;padding-right:0;padding-top:0;padding-bottom:0;margin:4px 8px 12px 16px;padding:2px 3px">Shorthand clears old no-op markers</p>""",
            density = 1f,
        )
        assertEquals(null, shorthandClearsEarlierSideNoOps.unsupportedReason)
        val shorthandStart = shorthandClearsEarlierSideNoOps.spanned.toString().indexOf("Shorthand")
        val staleSideMarkers = shorthandClearsEarlierSideNoOps.spanned.getSpans(
            shorthandStart, shorthandStart + 1,
            LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).map { it.property }.toSet()
        assertTrue(staleSideMarkers.intersect(
            setOf(
                "margin-left", "margin-right", "margin-top", "margin-bottom",
                "padding-left", "padding-right", "padding-top", "padding-bottom",
            ),
        ).isEmpty())
        assertTrue("margin" !in staleSideMarkers)
        assertTrue("padding" !in staleSideMarkers)
        val zeroSideLonghands = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin-left:0;padding-left:0;margin-top:0;padding-top:0;margin-bottom:0;padding-bottom:0">Zero side declarations</p>""",
            density = 1f,
        )
        assertEquals(null, zeroSideLonghands.unsupportedReason)
        val zeroSideStart = zeroSideLonghands.spanned.toString().indexOf("Zero side")
        val expectedSideMarkers = setOf(
            "margin-left", "padding-left", "margin-top",
            "padding-top", "margin-bottom", "padding-bottom",
        )
        val actualSideMarkers = zeroSideLonghands.spanned.getSpans(
            zeroSideStart, zeroSideStart + 1,
            LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).map { it.property }.toSet()
        assertTrue(actualSideMarkers.containsAll(expectedSideMarkers))

        val sideLonghandOverrides = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin-left:0;margin-left:4px;padding-left:0;padding-left:2px;margin-top:0;margin-top:3px;padding-top:0;padding-top:2px;margin-bottom:0;margin-bottom:3px;padding-bottom:0;padding-bottom:2px">Non-zero side overrides</p>""",
            density = 1f,
        )
        assertEquals(null, sideLonghandOverrides.unsupportedReason)
        val overrideStart = sideLonghandOverrides.spanned.toString().indexOf("Non-zero")
        val overrideMarkers = sideLonghandOverrides.spanned.getSpans(
            overrideStart, overrideStart + 1,
            LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).map { it.property }.toSet()
        assertTrue(overrideMarkers.intersect(expectedSideMarkers).isEmpty())
        val overrideLeft = sideLonghandOverrides.spanned.getSpans(
            overrideStart, overrideStart + 1,
            android.text.style.LeadingMarginSpan.Standard::class.java,
        ).single()
        assertEquals(6, overrideLeft.getLeadingMargin(true))

        val inlineZeroNoOp = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p><span style="margin:0">Inline no-op shorthand</span></p>""", density = 1f,
        )
        assertEquals(null, inlineZeroNoOp.unsupportedReason)
        val inlineZeroRight = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p><span style="margin:4px 0">Inline block shorthand</span></p>""", density = 1f,
        )
        assertEquals("html-css-block-inset-inline-unsupported", inlineZeroRight.unsupportedReason)
        val maxInset = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p style="margin-right:4096px">Maximum supported absolute inset</p>""", density = 1f,
        )
        assertEquals(null, maxInset.unsupportedReason)
        assertEquals(4096, maxInset.spanned.getSpans(0, maxInset.spanned.length,
            LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java).single().insetPx)
        listOf("margin:4px 2%", "padding:3px 2% 1px", "margin:1px 2px 3px 4px 5px",
            "padding:-1px 2px", "margin:1em", "margin:4097px", "padding:4097px").forEach { declaration ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="$declaration">Unsupported spacing</p>""", density = 1f)
            assertTrue(declaration, parsed.unsupportedReason != null)
        }
    }

    @Test
    fun noShadowAndZeroBorderDefaultsAreNativeNoOps() {
        val defaults = listOf("box-shadow:none", "border-radius:0px", "border-width:0")
        defaults.forEach { declaration ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="$declaration">No visible box decoration</p>""", density = 1f,
            )
            assertEquals(declaration, null, parsed.unsupportedReason)
            val index = parsed.spanned.toString().indexOf("No visible")
            assertTrue(declaration, parsed.spanned.getSpans(
                index, index + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
            ).any { it.property == declaration.substringBefore(':') })
            assertEquals(parsed.spanned.length, parsed.sourceLayoutMap?.layoutLengthUtf16)
        }
        listOf(
            "box-shadow:0 2px 4px #000", "border-radius:4px",
            "border-radius:0 4px", "border-width:1px", "border-width:0%",
        ).forEach { declaration ->
            val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<p style="$declaration">Must render box decoration</p>""", density = 1f,
            )
            assertTrue(declaration, parsed.unsupportedReason != null)
        }
    }



    @Test
    fun simpleRubyAnnotationUsesMeasuredNativeSpanAndPreservesSourceCoordinates() {
        val html = """<p>Before <ruby>漢<rp>(</rp><rt>かん</rt><rp>)</rp></ruby> after</p>"""
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, density = 1f)
        val ruby = parsed.spanned.getSpans(0, parsed.spanned.length, LegadoPageHtmlSpannedParser.RubySpan::class.java).single()
        assertEquals(null, parsed.unsupportedReason)
        assertEquals("漢", ruby.baseText)
        assertEquals("かん", ruby.annotationText)
        assertTrue(parsed.sourceLayoutMap != null)
        val start = parsed.spanned.getSpanStart(ruby)
        val end = parsed.spanned.getSpanEnd(ruby)
        assertTrue(start >= 0 && end > start)
        val paint = TextPaint().apply { textSize = 20f }
        val metrics = android.graphics.Paint.FontMetricsInt()
        assertTrue(ruby.getSize(paint, parsed.spanned, start, end, metrics) > 0)
        assertTrue(metrics.ascent < paint.fontMetricsInt.ascent)
    }

    @Test
    fun rubyOverAndCenteredAlignmentDefaultsUseNativeCanvasSpan() {
        val inline = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<p><ruby style="ruby-position:over;ruby-align:center">漢<rt>かん</rt></ruby></p>""",
            density = 1f,
        )
        assertEquals(null, inline.unsupportedReason)
        val ruby = inline.spanned.getSpans(0, inline.spanned.length, LegadoPageHtmlSpannedParser.RubySpan::class.java).single()
        assertEquals("漢", ruby.baseText)
        assertEquals("かん", ruby.annotationText)
        val rubyStart = inline.spanned.getSpanStart(ruby)
        assertTrue(inline.spanned.getSpans(
            rubyStart, rubyStart + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).any { it.property == "ruby-position" })
        assertTrue(inline.spanned.getSpans(
            rubyStart, rubyStart + 1, LegadoPageHtmlSpannedParser.CssDefaultNoOpSpan::class.java,
        ).any { it.property == "ruby-align" })
        assertEquals(inline.spanned.length, inline.sourceLayoutMap?.layoutLengthUtf16)

        val stylesheet = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>ruby { ruby-position:over; ruby-align:center; }</style><p><ruby>漢<rt>かん</rt></ruby></p>""",
            density = 1f,
        )
        assertEquals(null, stylesheet.unsupportedReason)
        assertTrue(stylesheet.spanned.getSpans(
            0, stylesheet.spanned.length, LegadoPageHtmlSpannedParser.RubySpan::class.java,
        ).size == 1)
        assertEquals(stylesheet.spanned.length, stylesheet.sourceLayoutMap?.layoutLengthUtf16)

        listOf("under", "inter-character", "inherit").forEach { value ->
            val unsupported = LegadoPageHtmlSpannedParser.parseWithSourceMap(
                """<ruby style="ruby-position:$value">漢<rt>かん</rt></ruby>""", density = 1f,
            )
            assertTrue("$value must remain fail-closed", unsupported.unsupportedReason != null)
        }
        val unsupportedAlign = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            """<style>ruby { ruby-align:space-around; }</style><ruby>漢<rt>かん</rt></ruby>""", density = 1f,
        )
        assertTrue(unsupportedAlign.unsupportedReason != null)
    }

    @Test
    fun complexRubyAndRubySpecificCssRemainOnCompatibilityRenderer() {
        val complex = """<ruby><rb>漢</rb><rt>かん</rt><rt>カン</rt></ruby>"""
        assertEquals("html-ruby-structure-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(complex, density = 1f).unsupportedReason)
        val styled = """<style>rt { font-size: 0.5em; }</style><ruby>漢<rt>かん</rt></ruby>"""
        assertEquals("html-ruby-css-cascade-unsupported",
            LegadoPageHtmlSpannedParser.parseWithSourceMap(styled, density = 1f).unsupportedReason)
        val inert = """<template><ruby>漢<rt>かん</rt></ruby></template><p>Visible</p>"""
        assertEquals(null, LegadoPageHtmlSpannedParser.parseWithSourceMap(inert, density = 1f).unsupportedReason)
    }

}
