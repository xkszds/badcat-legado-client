package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageExternalStylesheetResolverTest {

    @Test
    fun extractsActiveStylesheetsInDocumentOrderAndDecodesHrefEntities() {
        val links = LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
            listOf(
                """
                <link rel="stylesheet" href="theme&amp;dark.css">
                <link rel="alternate stylesheet" href="alternate.css">
                <link rel="stylesheet" media="print" href="print.css">
                <link rel="stylesheet" media="screen" href="screen.css">
                <link rel="stylesheet" href="disabled.css" disabled>
                """.trimIndent(),
            ),
        )
        assertEquals(listOf("theme&dark.css", "screen.css"), links)
    }

    @Test
    fun resourceExtractionIgnoresCommentsAndScriptMarkupStrings() {
        val html = """
            <!-- <base href="https://fake.example.test/"> -->
            <!-- <link rel="stylesheet" href="comment.css"> -->
            <script>
                const markup = '<base href="https://script.example.test/"><link rel="stylesheet" href="script.css"><style>.fake{color:red}</style>';
            </script>
            <base target="_blank">
            <base href="https://real.example.test/book/">
            <link rel="stylesheet" href="real.css">
            <style>.real { color: red; }</style>
        """.trimIndent()
        assertEquals(
            "https://real.example.test/book/",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(listOf(html)),
        )
        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)),
        )
    }

    @Test
    fun noscriptRawTextDoesNotContributeDocumentBaseOrStylesheets() {
        val realCss = ".real { color: green; }"
        val realKey = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(realCss)
        val html = """
            <noscript>
                <base href="https://fake.example.test/">
                <link rel="stylesheet" href="noscript.css">
                <style>.fake { color: red; }</style>
            </noscript>
            <base href="https://real.example.test/book/">
            <style>$realCss</style>
            <link rel="stylesheet" href="real.css">
        """.trimIndent()

        assertEquals(
            "https://real.example.test/book/",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(listOf(html)),
        )
        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)),
        )
        val ordered = LegadoPageExternalStylesheetResolver.orderedStylesheets(
            listOf(html),
            mapOf(realKey to realCss, "real.css" to "linked"),
        )
        assertEquals(listOf(realKey, "real.css"), ordered?.keys?.toList())
    }

    @Test
    fun rawTextEndTagsFollowHtmlNameBoundariesAndQuotedAttributes() {
        val html = """
            <script>
                const fake = "</scriptx>< /script></script ><link rel='stylesheet' href='fake.css'>";
            </script data-note=">">
            <link rel="stylesheet" href="real.css">
        """.trimIndent()

        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)),
        )
    }

    @Test
    fun htmlAttributeQuotesAreNotEscapedByBackslashesWhenScanningTags() {
        val html = """
            <div data-note="ends-with-backslash\">ignored</div>
            <link rel="stylesheet" href="real.css">
        """.trimIndent()

        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)),
        )
    }

    @Test
    fun templateContentsDoNotContributeDocumentBaseOrStylesheets() {
        val realCss = ".real { color: green; }"
        val realKey = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(realCss)
        val html = """
            <template>
                <base href="https://fake.example.test/">
                <link rel="stylesheet" href="template.css">
                <style>.template { color: red; }</style>
                <template>
                    <base href="https://nested.example.test/">
                    <link rel="stylesheet" href="nested-template.css">
                    <style>.nested { color: blue; }</style>
                </template>
            </template>
            <base href="https://real.example.test/book/">
            <style>$realCss</style>
            <link rel="stylesheet" href="real.css">
        """.trimIndent()

        assertEquals(
            "https://real.example.test/book/",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(listOf(html)),
        )
        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)),
        )
        val ordered = LegadoPageExternalStylesheetResolver.orderedStylesheets(
            listOf(html),
            mapOf(realKey to realCss, "real.css" to "linked"),
        )
        assertEquals(listOf(realKey, "real.css"), ordered?.keys?.toList())
    }

    @Test
    fun plaintextElementEndsResourceScanningAtDocumentEof() {
        val css = ".before { color: green; }"
        val key = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css)
        val html = """
            <base href="https://real.example.test/book/">
            <link rel="stylesheet" href="before.css">
            <style>$css</style>
            <plaintext>
            <base href="https://fake.example.test/">
            <link rel="stylesheet" href="after.css">
            <style>.fake { color: red; }</style>
        """.trimIndent()

        assertEquals(
            "https://real.example.test/book/",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(listOf(html)),
        )
        assertEquals(
            listOf("before.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)),
        )
        val ordered = LegadoPageExternalStylesheetResolver.orderedStylesheets(
            listOf(html),
            mapOf("before.css" to "linked", key to css),
        )
        assertEquals(listOf("before.css", key), ordered?.keys?.toList())
    }

    @Test
    fun plaintextLikeElementInForeignContentFailsClosed() {
        assertNull(
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf("""<svg><plaintext><link rel="stylesheet" href="fake.css"></plaintext></svg><link rel="stylesheet" href="real.css">"""),
            ),
        )
    }

    @Test
    fun foreignContentDoesNotContributeDocumentBaseOrStylesheets() {
        val realCss = ".real { color: green; }"
        val realKey = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(realCss)
        val html = """
            <base href="https://real.example.test/book/">
            <svg>
                <base href="https://svg-fake.example.test/">
                <link rel="stylesheet" href="svg-fake.css">
                <style>
                    .svg-only { fill: red; }
                    <link rel="stylesheet" href="svg-style-fake.css">
                </style>
            </svg>
            <math>
                <base href="https://math-fake.example.test/">
                <link rel="stylesheet" href="math-fake.css">
                <style>.math-only { color: blue; }</style>
            </math>
            <style>$realCss</style>
            <link rel="stylesheet" href="real.css">
        """.trimIndent()

        assertEquals(
            "https://real.example.test/book/",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(listOf(html)),
        )
        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)),
        )
        val ordered = LegadoPageExternalStylesheetResolver.orderedStylesheets(
            listOf(html),
            mapOf(realKey to realCss, "real.css" to "linked"),
        )
        assertEquals(listOf(realKey, "real.css"), ordered?.keys?.toList())
    }

    @Test
    fun mismatchedForeignEndTagsDoNotReactivateSvgOrMathResources() {
        val svgCss = ".svg-fake { color: red; }"
        val mathCss = ".math-fake { color: blue; }"
        val realCss = ".real { color: green; }"
        val svgKey = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(svgCss)
        val mathKey = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(mathCss)
        val realKey = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(realCss)
        val html = """
            <svg>
                <g></math>
                <base href="https://svg-fake.example.test/">
                <link rel="stylesheet" href="svg-fake.css">
                <style>$svgCss</style>
            </g>
            </svg>
            <math>
                <mrow></svg>
                <base href="https://math-fake.example.test/">
                <link rel="stylesheet" href="math-fake.css">
                <style>$mathCss</style>
            </mrow>
            </math>
            <base href="https://real.example.test/book/">
            <style>$realCss</style>
            <link rel="stylesheet" href="real.css">
        """.trimIndent()

        assertEquals(
            "https://real.example.test/book/",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(listOf(html)),
        )
        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)),
        )
        val ordered = LegadoPageExternalStylesheetResolver.orderedStylesheets(
            listOf(html),
            mapOf(
                svgKey to svgCss,
                mathKey to mathCss,
                realKey to realCss,
                "svg-fake.css" to "svg-linked",
                "math-fake.css" to "math-linked",
                "real.css" to "real-linked",
            ),
        )
        assertEquals(listOf(realKey, "real.css"), ordered?.keys?.toList())
    }

    @Test
    fun orderedStylesheetsIgnoresCommentedAndScriptEmbeddedResourceMarkup() {
        val css = ".real { color: red; }"
        val key = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css)
        val html = """
            <!-- <style>.comment { color: black; }</style><link rel="stylesheet" href="fake.css"> -->
            <script>const fake = '<style>.script { color: blue; }</style>';</script>
            <style>$css</style>
            <link rel="stylesheet" href="real.css">
        """.trimIndent()
        val ordered = LegadoPageExternalStylesheetResolver.orderedStylesheets(
            listOf(html), mapOf(key to css, "real.css" to "linked"),
        )
        assertEquals(listOf(key, "real.css"), ordered?.keys?.toList())
    }

    @Test
    fun disabledStylesheetAttributeUsesExactHtmlAttributeName() {
        assertFalse(
            LegadoPageExternalStylesheetResolver.isStylesheetLink(
                """<link rel="stylesheet" href="disabled.css" disabled>""",
            ),
        )
        assertFalse(
            LegadoPageExternalStylesheetResolver.isStylesheetLink(
                """<link rel="stylesheet" href="disabled.css" disabled="false">""",
            ),
        )
        assertTrue(
            LegadoPageExternalStylesheetResolver.isStylesheetLink(
                """<link rel="stylesheet" href="real.css" data-disabled="true" aria-disabled="true" title="disabled">""",
            ),
        )
        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf(
                    """<link rel="stylesheet" href="real.css" data-disabled="true" aria-disabled="true">""",
                    """<link rel="stylesheet" href="fake.css" disabled>""",
                ),
            ),
        )
    }

    @Test
    fun disabledAttributeScannerUsesOnlyHtmlAsciiWhitespace() {
        val nonBreakingSpaceInsideUnquotedValue =
            "<link rel=\"stylesheet\" href=\"real.css\" title=keep\u00A0disabled>"
        assertTrue(
            LegadoPageExternalStylesheetResolver.isStylesheetLink(nonBreakingSpaceInsideUnquotedValue),
        )
        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf(nonBreakingSpaceInsideUnquotedValue),
            ),
        )

        val tabSeparatesARealBooleanAttribute =
            "<link rel=\"stylesheet\" href=\"disabled.css\" title=keep\t disabled>"
        assertFalse(LegadoPageExternalStylesheetResolver.isStylesheetLink(tabSeparatesARealBooleanAttribute))
        assertEquals(
            emptyList<String>(),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(tabSeparatesARealBooleanAttribute)),
        )
    }

    @Test
    fun htmlAttributeParsingUsesAsciiBoundariesAndFirstDuplicateWins() {
        val unquotedValueKeepsNbspAndDoesNotInventMediaAttribute =
            "<link rel=stylesheet href=real.css title=keep\u00A0media=print>"
        assertTrue(
            LegadoPageExternalStylesheetResolver.isStylesheetLink(
                unquotedValueKeepsNbspAndDoesNotInventMediaAttribute,
            ),
        )
        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf(unquotedValueKeepsNbspAndDoesNotInventMediaAttribute),
            ),
        )

        // rel is an ASCII-whitespace-separated token list: NBSP does not split tokens.
        val nonAsciiRelSeparator = "<link rel=stylesheet\u00A0alternate href=not-a-stylesheet.css>"
        assertFalse(LegadoPageExternalStylesheetResolver.isStylesheetLink(nonAsciiRelSeparator))
        assertEquals(
            emptyList<String>(),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(nonAsciiRelSeparator)),
        )

        // HTML ignores later duplicate attributes; the first rel/href value wins.
        val duplicateAttributes = """<link rel="stylesheet" rel="alternate" href="first.css" href="second.css">"""
        assertTrue(LegadoPageExternalStylesheetResolver.isStylesheetLink(duplicateAttributes))
        assertEquals(
            listOf("first.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(duplicateAttributes)),
        )

        // A slash inside an attribute name is not a self-closing marker or a new attribute.
        val slashInAttributeName = """<link rel=stylesheet href=real.css data/disabled=true>"""
        assertTrue(LegadoPageExternalStylesheetResolver.isStylesheetLink(slashInAttributeName))
        assertEquals(
            listOf("real.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(slashInAttributeName)),
        )
    }

    @Test
    fun htmlAttributeValuesDecodeNamedAndNumericCharacterReferences() {
        val numericHref = """<link rel="stylesheet" href="theme&#x2e;css">"""
        assertEquals("theme.css", LegadoPageExternalStylesheetResolver.stylesheetHref(numericHref))
        assertEquals(
            listOf("theme.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(numericHref)),
        )

        val namedHref = """<link rel="stylesheet" href="theme&sol;dark.css">"""
        assertEquals("theme/dark.css", LegadoPageExternalStylesheetResolver.stylesheetHref(namedHref))

        val encodedRel = """<link rel="style&#115;heet" href="real.css">"""
        assertTrue(LegadoPageExternalStylesheetResolver.isStylesheetLink(encodedRel))

        val encodedAlternate = """<link rel="stylesheet&#32;alternate" href="alternate.css">"""
        assertFalse(LegadoPageExternalStylesheetResolver.isStylesheetLink(encodedAlternate))

        val encodedBase = """<base href="https://example.test/books&#x2f;">"""
        assertEquals(
            "https://example.test/books/",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(listOf(encodedBase)),
        )
    }

    @Test
    fun unsupportedMediaAndMissingHrefFailClosed() {
        assertNull(
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf("""<link rel="stylesheet" media="screen and (min-width: 500px)" href="wide.css">"""),
            ),
        )
        assertNull(
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf("""<link rel="stylesheet">"""),
            ),
        )
    }

    @Test
    fun screenMediaClassificationUsesOnlyCssAsciiWhitespace() {
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.UNSUPPORTED,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("\u00A0screen"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.UNSUPPORTED,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("screen\u00A0"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("\t screen \n"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.UNSUPPORTED,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("not\u000Bprint"),
        )
        assertNull(
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf("<link rel=\"stylesheet\" media=\"\u00A0screen\" href=\"ambiguous.css\">"),
            ),
        )
    }

    @Test
    fun screenMediaListsAreConsistentAcrossLinksStylesAndImports() {
        val links = LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
            listOf(
                """<link rel="stylesheet" media="only screen" href="only-screen.css">""",
                """<link rel="stylesheet" media="screen, print" href="screen-print.css">""",
                """<link rel="stylesheet" media="only print" href="only-print.css">""",
                """<link rel="stylesheet" media="print, only print" href="print-list.css">""",
                """<link rel="stylesheet" media="speech" href="speech.css">""",
                """<link rel="stylesheet" media="not speech" href="not-speech.css">""",
            ),
        )
        assertEquals(listOf("only-screen.css", "screen-print.css", "not-speech.css"), links)

        val imports = LegadoPageExternalStylesheetResolver.findCssImports(
            """@import url("only-screen.css") only screen;
                @import url("screen-print.css") screen, print;
                @import url("only-print.css") only print;
                @import url("speech.css") speech;
                @import url("not-speech.css") not speech;""",
        )
        assertEquals(listOf("only-screen.css", "screen-print.css", "", "", "not-speech.css"), imports?.map { it.href })

        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("only screen, print"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.INACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("print, only print"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.UNSUPPORTED,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("screen and (min-width: 500px)"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("not print"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.INACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("not screen"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.INACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("not all"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("not print, only print"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.UNSUPPORTED,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("not (color)"),
        )
        assertEquals(LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.INACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("speech"))
        assertEquals(LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.INACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("only projection"))
        assertEquals(LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("not speech"))
        assertEquals(LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("not projection, only print"))
        assertNull(
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf("""<link rel="stylesheet" media="screen and (min-width: 500px)" href="wide.css">"""),
            ),
        )
    }

    @Test
    fun cssCommentsAreRemovedBeforeMediaTypeClassification() {
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("/* leading */ screen /* trailing */"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("not /* split token */ print"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("speech /* branch */, /* branch */ screen"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.UNSUPPORTED,
            LegadoPageExternalStylesheetResolver.classifyScreenMedia("screen /* unterminated"),
        )
        assertEquals(
            listOf("screen.css"),
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf("""<link rel="stylesheet" media="/*css*/ screen /*tail*/" href="screen.css">"""),
            ),
        )
        assertEquals(
            listOf("screen.css"),
            LegadoPageExternalStylesheetResolver.findCssImports(
                """@import url("screen.css") /* before media */ screen /* after media */;""",
            )?.map { it.href },
        )
        val css = ".reader { color: red; }"
        assertEquals(
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "screen"),
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "/* css */ screen"),
        )
    }

    @Test
    fun printOnlyInlineStyleKeysShareTheInactiveMediaIdentity() {
        val css = ".print { color: black; }"
        assertEquals(
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "print"),
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "only print, print"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "screen"),
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "screen, print"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "screen"),
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "not print"),
        )
        assertEquals(
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "print"),
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "not screen"),
        )
        assertEquals(LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "print"),
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "speech"))
        assertEquals(LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "screen"),
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css, "not speech"))
    }

    @Test
    fun stylesheetCountIsBounded() {
        val html = (1..9).joinToString("") { """<link rel="stylesheet" href="s$it.css">""" }
        assertNull(LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)))
    }

    @Test
    fun findsTopLevelImportsWithoutMatchingQuotedOrCommentedText() {
        val css = """
            /* @import "comment.css"; */
            .before { content: "@import url(quoted.css);"; }
            @import url("first.css") screen;
            @import 'second.css';
            @import url(print.css) print;
        """.trimIndent()
        val imports = LegadoPageExternalStylesheetResolver.findCssImports(css)
        assertEquals(listOf("first.css", "second.css", ""), imports?.map { it.href })
    }

    @Test
    fun unsupportedImportMediaAndMalformedStatementsFailClosed() {
        assertNull(
            LegadoPageExternalStylesheetResolver.findCssImports(
                """@import url("wide.css") screen and (min-width: 500px);""",
            ),
        )
        assertNull(LegadoPageExternalStylesheetResolver.findCssImports("""@import "broken.css""""))
    }


    @Test
    fun inlineStylesheetKeysAreStableAndDistinct() {
        val css = "@import 'theme.css'; .reader { color: red; }"
        assertEquals(
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css),
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css),
        )
        assertEquals(
            false,
            LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css) ==
                LegadoPageExternalStylesheetResolver.inlineStylesheetKey(css + " "),
        )
    }

    @Test
    fun fontFaceUrlsAreResolvedAgainstTheirStylesheetBase() {
        val css = """@font-face { font-family: "Reader"; src: url("../fonts/reader.ttf") format("truetype"); }"""
        val resolved = LegadoPageExternalStylesheetResolver.absolutizeFontFaceUrls(
            css, "https://cdn.example.test/css/theme.css",
        )
        assertEquals(true, resolved.contains("https://cdn.example.test/fonts/reader.ttf"))
    }


    @Test
    fun fontFaceScannerIgnoresAtRuleTextInsideQuotedCssContent() {
        val css = """.label::after { content: "@font-face { not a font rule }"; }
            @font-face { font-family: "Reader"; src: url("reader.ttf"); }"""
        val blocks = LegadoPageExternalStylesheetResolver.findFontFaceBlocks(css)
        assertEquals(1, blocks?.size)
        assertEquals(true, blocks?.single()?.body?.contains("font-family:"))
    }


    @Test
    fun stylesheetMapPreservesDocumentOrderAndSeparatesPrintStyleKeys() {
        val inline = ".first { color: red; }"
        val print = ".print { color: black; }"
        val inlineKey = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(inline)
        val printKey = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(print, "print")
        val activePrintContentKey = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(print, "screen")
        assertEquals(false, printKey == activePrintContentKey)
        val ordered = LegadoPageExternalStylesheetResolver.orderedStylesheets(
            listOf(
                """<style>$inline</style><link rel="stylesheet" href="theme.css"><style media="print">$print</style>""",
            ),
            mapOf(inlineKey to "inline", "theme.css" to "linked", printKey to ""),
        )
        assertEquals(listOf(inlineKey, "theme.css", printKey), ordered?.keys?.toList())
    }

    @Test
    fun documentBaseHrefUsesFirstHrefAttributeAndDecodesEntities() {
        val html = listOf(
            """<head><base target="_blank"><base href="https://cdn.example.test/book/?a=1&amp;b=2">""" +
                """<base href="https://ignored.example.test/"></head>""",
        )
        assertEquals(
            "https://cdn.example.test/book/?a=1&b=2",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(html),
        )
    }

    @Test
    fun firstEmptyBaseHrefRemainsActiveAndDoesNotFallThroughToLaterBase() {
        val emptyHref = listOf(
            """<head><base target="_blank"><base href=""><base href="https://must-not-win.example.test/"></head>""",
        )
        assertEquals(
            "",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(emptyHref),
        )

        val booleanHref = listOf(
            """<head><base href><base href="https://must-not-win.example.test/"></head>""",
        )
        assertEquals(
            "",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(booleanHref),
        )

        val decodedWhitespaceHref = listOf(
            """<head><base href="&#32;&#9;"><base href="https://must-not-win.example.test/"></head>""",
        )
        assertEquals(
            "",
            LegadoPageExternalStylesheetResolver.extractDocumentBaseHref(decodedWhitespaceHref),
        )
    }

    @Test
    fun documentBaseHrefRejectsNonHttpSchemes() {
        assertEquals(false, LegadoPageExternalStylesheetResolver.isHttpUrl("javascript:alert(1)"))
        assertEquals(false, LegadoPageExternalStylesheetResolver.isHttpUrl("data:text/css,body{}"))
        assertEquals(true, LegadoPageExternalStylesheetResolver.isHttpUrl("https://cdn.example.test/"))
    }

}
