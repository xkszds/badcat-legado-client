package app.badcat.engine

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class CssRuleEvaluatorTest {
    // Authorized test-only Stage 1 validation rerun after fixture correction.

    private val document = SourceDocument(
        url = "https://reader.example/search",
        body = """
            <html><body>
              <div class="book"><a class="title" href="/book/1">  Alpha <b>Novel</b> </a>
                <img src="/covers/1.jpg" data-id="one" data-label="@cover">
                <p class="intro">First intro</p>
              </div>
              <div class="book"><a class="title" href="/book/2">Beta Novel</a>
                <img src="/covers/2.jpg" data-id="two">
                <p class="intro">Second intro</p>
              </div>
            </body></html>
        """.trimIndent(),
    )

    @Test
    fun evaluatesLegacyAtRootMarkerWithIndexedTextNodesSuffix() {
        val page = SourceDocument(
            url = "https://reader.example/book/7",
            body = """
                <ul class="w_txt">
                  <li>zero</li><li>one</li><li>two</li><li>three</li>
                  <li>four <b>nested</b> ignored-direct-node</li>
                </ul>
            """.trimIndent(),
        )
        val result = LegadoRuleExpressionDispatcher.evaluate(
            page,
            "@.w_txt li.4@textNodes",
        )
        assertEquals(
            listOf("four\nignored-direct-node"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun forcedDefaultCssPrefixUsesJsoupAndKeepsCollectionIndexSuffix() {
        val scalar = CssRuleEvaluator.evaluate(document, "@@a.title@text")
        assertEquals(
            listOf("Alpha Novel", "Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(scalar).value,
        )

        val indexed = CssRuleEvaluator.evaluateElements(document, "@@div.book.-1")
        val fragments = assertIs<EngineResult.Success<List<String>>>(indexed).value
        assertEquals(1, fragments.size)
        kotlin.test.assertTrue(fragments.single().contains("Beta Novel"))
        kotlin.test.assertFalse(fragments.single().contains("Alpha"))
    }

    @Test
    fun parsesXmlDeclaredPayloadWithTheUpstreamXmlParser() {
        val xml = SourceDocument(
            url = "https://reader.example/catalog.xml",
            body = """<?xml version="1.0"?><Catalog><Book id="one">Alpha</Book></Catalog>""",
        )
        val result = CssRuleEvaluator.evaluate(xml, "Catalog > Book@text")
        assertEquals(
            listOf("Alpha"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )

        // The collection entrypoint must preserve XML's case-sensitive names too.
        val collection = CssRuleEvaluator.evaluateElementNodes(xml, "Catalog > Book")
        val nodes = assertIs<EngineResult.Success<List<Element>>>(collection).value
        assertEquals(1, nodes.size)
        assertEquals("Catalog", nodes.single().parent()?.tagName())
        assertEquals("Book", nodes.single().tagName())
    }
    @Test
    fun extractsTextFromAllCssMatches() {
        val result = CssRuleEvaluator.evaluate(document, "a.title@text")
        val prefixed = CssRuleEvaluator.evaluate(document, "@CSS: a.title@text")
        assertEquals(
            listOf("Alpha Novel", "Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(prefixed).value,
        )
        assertEquals(
            listOf("Alpha Novel", "Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun leadingAtMarkerIsTrimmedAndExplicitSelectorReadsRecordAttributes() {
        val record = SourceDocument(
            url = "https://reader.example/catalog",
            body = """<a href="/root"></a><href href="/tag-value"></href>""",
        )
        val result = CssRuleEvaluator.evaluate(record, "@href", sourceRuleSemantics = true)
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )

        val nativeElement = org.jsoup.Jsoup.parseBodyFragment(
            """<li data-volume="1"><a>卷一</a></li>""",
        ).body().children().first()
        val nativePayload = CssRuleEvaluator.evaluateFromPayload(
            nativeElement,
            "li@data-volume",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf("1"),
            assertIs<EngineResult.Success<List<String>>>(nativePayload).value,
        )
    }

    @Test
    fun leadingAtTrimStillUsesGetResultLastSpecialModes() {
        val root = Jsoup.parseBodyFragment(
            """<div><text>Alpha</text><text>Beta</text><all><b>Combined</b></all></div>""",
        ).selectFirst("div")!!

        val text = CssRuleEvaluator.evaluateFromPayload(
            root,
            "@text",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf("AlphaBetaCombined"),
            assertIs<EngineResult.Success<List<String>>>(text).value,
        )

        val all = CssRuleEvaluator.evaluateFromPayload(
            root,
            "@all",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf(root.outerHtml()),
            assertIs<EngineResult.Success<List<String>>>(all).value,
        )
    }

    @Test
    fun sourceRuleResultModeTokensAreCaseSensitive() {
        val root = Jsoup.parse(
            """<root TEXT="leading-attribute"><TEXT TEXT="child-attribute">leading-content</TEXT></root>""",
            "",
            org.jsoup.parser.Parser.xmlParser(),
        ).selectFirst("root")!!
        val leadingAt = CssRuleEvaluator.evaluateFromPayload(
            root,
            "@TEXT",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf("leading-attribute"),
            assertIs<EngineResult.Success<List<String>>>(leadingAt).value,
        )

        val suffixRoot = Jsoup.parse(
            """<root><item HTML="suffix-attribute">suffix-content</item></root>""",
            "",
            org.jsoup.parser.Parser.xmlParser(),
        ).selectFirst("root")!!
        val suffix = CssRuleEvaluator.evaluateFromPayload(
            suffixRoot,
            "item@HTML",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf("suffix-attribute"),
            assertIs<EngineResult.Success<List<String>>>(suffix).value,
        )
    }

    @Test
    fun sourceRuleHrefAndSrcSuffixesReturnRawAttributes() {
        val root = Jsoup.parseBodyFragment(
            """<div><a href="/relative"><img src="/cover.jpg"/></a></div>""",
        ).selectFirst("div")!!
        val href = CssRuleEvaluator.evaluateFromPayload(
            root,
            "a@href",
            sourceRuleSemantics = true,
        )
        val src = CssRuleEvaluator.evaluateFromPayload(
            root,
            "a@img@src",
            sourceRuleSemantics = true,
        )
        val explicitCssHref = CssRuleEvaluator.evaluateFromPayload(
            root,
            "@CSS: a@href",
            sourceRuleSemantics = true,
        )
        assertEquals(listOf("/relative"), assertIs<EngineResult.Success<List<String>>>(href).value)
        assertEquals(listOf("/cover.jpg"), assertIs<EngineResult.Success<List<String>>>(src).value)
        assertEquals(listOf("/relative"), assertIs<EngineResult.Success<List<String>>>(explicitCssHref).value)
    }

    @Test
    fun extractsAttributesAndResolvesRelativeUrls() {
        val href = CssRuleEvaluator.evaluate(document, "a.title@href")
        val src = CssRuleEvaluator.evaluate(document, "img@src")
        assertEquals(
            listOf("https://reader.example/book/1", "https://reader.example/book/2"),
            assertIs<EngineResult.Success<List<String>>>(href).value,
        )
        assertEquals(
            listOf("https://reader.example/covers/1.jpg", "https://reader.example/covers/2.jpg"),
            assertIs<EngineResult.Success<List<String>>>(src).value,
        )
    }

    @Test
    fun extractsHtmlAndNamedAttribute() {
        val html = CssRuleEvaluator.evaluate(document, "a.title@html")
        val literalWrapperName = CssRuleEvaluator.evaluate(document, "img@attr(data-id)")
        val directIds = CssRuleEvaluator.evaluate(document, "img@data-id")
        val htmlValues = assertIs<EngineResult.Success<List<String>>>(html).value
        assertEquals(1, htmlValues.size)
        kotlin.test.assertTrue(htmlValues.single().contains("<a class=\"title\""))
        kotlin.test.assertTrue(htmlValues.single().contains("<b>Novel</b>"))
        kotlin.test.assertTrue(htmlValues.single().contains("Beta Novel"))
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(literalWrapperName).value,
        )
        assertEquals(
            listOf("one", "two"),
            assertIs<EngineResult.Success<List<String>>>(directIds).value,
        )
    }

    @Test
    fun evaluatesUpstreamDefaultModeChainedSelectorsAndIndexes() {
        val chainedText = CssRuleEvaluator.evaluate(
            document,
            "div.book@a.title@text",
        )
        assertEquals(
            listOf("Alpha Novel", "Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(chainedText).value,
        )

        val chainedIndexedHref = CssRuleEvaluator.evaluate(
            document,
            "div.book@a.title.0@href",
        )
        assertEquals(
            listOf("https://reader.example/book/1", "https://reader.example/book/2"),
            assertIs<EngineResult.Success<List<String>>>(chainedIndexedHref).value,
        )
    }

    @Test
    fun scalarDefaultModeAppliesLegacyTagClassAndIndexSyntax() {
        val firstAnchor = CssRuleEvaluator.evaluate(
            document,
            "@@tag.a.0@href",
        )
        assertEquals(
            listOf("https://reader.example/book/1"),
            assertIs<EngineResult.Success<List<String>>>(firstAnchor).value,
        )

        val nestedAnchor = CssRuleEvaluator.evaluate(
            document,
            "@@class.book@tag.a.0@href",
        )
        assertEquals(
            listOf("https://reader.example/book/1", "https://reader.example/book/2"),
            assertIs<EngineResult.Success<List<String>>>(nestedAnchor).value,
        )
    }

    @Test
    fun chainedSelectorTokenizerDoesNotSplitAtSignsInsideCssAttributes() {
        val result = CssRuleEvaluator.evaluate(
            document,
            """div.book@img[data-label="@cover"]@data-id""",
        )
        assertEquals(
            listOf("one"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun chainedRuleSplittingMatchesUpstreamSelectorBalanceAndSuffixWhitespace() {
        assertIs<EngineResult.Failure>(
            CssRuleEvaluator.evaluate(
                document,
                "div[unfinished@text",
                sourceRuleSemantics = true,
            ),
        )

        val escapedTopLevelAt = CssRuleEvaluator.evaluate(
            document,
            """div\@text""",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf("Alpha Novel First intro", "Beta Novel Second intro"),
            assertIs<EngineResult.Success<List<String>>>(escapedTopLevelAt).value,
        )

        val combined = CssRuleEvaluator.evaluate(
            document,
            "div.book@text && div.book@text",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf("Alpha Novel First intro", "Beta Novel Second intro"),
            assertIs<EngineResult.Success<List<String>>>(combined).value,
        )
    }

    @Test
    fun ignoresAtSignsInsideQuotedCssAttributeValues() {
        val result = CssRuleEvaluator.evaluate(
            document,
            """img[data-label="@cover"]@data-id""",
        )
        assertEquals(
            listOf("one"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun treatsTagAndAttrParenthesesAsLiteralAttributeNames() {
        val source = SourceDocument(
            url = "https://reader.example/book/1",
            body = """<a tag="custom-tag" attr(data-id)="literal-wrapper-name" data-id="actual-id">Alpha</a>""",
        )
        val tag = CssRuleEvaluator.evaluate(source, "a@tag", resolveUrls = false)
        val wrapped = CssRuleEvaluator.evaluate(source, "a@attr(data-id)", resolveUrls = false)
        val direct = CssRuleEvaluator.evaluate(source, "a@data-id", resolveUrls = false)
        assertEquals(
            listOf("custom-tag"),
            assertIs<EngineResult.Success<List<String>>>(tag).value,
        )
        assertEquals(
            listOf("literal-wrapper-name"),
            assertIs<EngineResult.Success<List<String>>>(wrapped).value,
        )
        assertEquals(
            listOf("actual-id"),
            assertIs<EngineResult.Success<List<String>>>(direct).value,
        )
    }

    @Test
    fun extractsOwnTextAndUsesLiteralTagAttributeSuffix() {
        val ownText = CssRuleEvaluator.evaluate(document, "a.title@ownText")
        val tag = CssRuleEvaluator.evaluate(document, "a.title@tag")
        assertEquals(
            listOf("Alpha", "Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(ownText).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(tag).value,
        )
    }


    @Test
    fun extractsLegadoTextNodesAndAllModes() {
        val textNodes = CssRuleEvaluator.evaluate(document, "a.title@textNodes")
        assertEquals(
            listOf("Alpha", "Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(textNodes).value,
        )

        val all = CssRuleEvaluator.evaluate(document, "a.title:first-child@all")
        val markup = assertIs<EngineResult.Success<List<String>>>(all).value.single()
        kotlin.test.assertTrue(markup.contains("<a class=\"title\""))
        kotlin.test.assertTrue(markup.contains("<b>Novel</b>"))
        kotlin.test.assertTrue(markup.contains("Beta Novel"))
    }

    @Test
    fun acceptsLeadingLegadoCssMarkerWithIndexedTextNodes() {
        val source = SourceDocument(
            url = "https://reader.example/book/1",
            body = """
                <ul class="w_txt">
                  <li>Chapter 0</li>
                  <li>Chapter 1</li>
                  <li>Chapter 2</li>
                  <li>Chapter 3</li>
                  <li>Chapter 4</li>
                </ul>
            """.trimIndent(),
        )

        val scalar = CssRuleEvaluator.evaluate(source, "@.w_txt li.4@textNodes")
        assertEquals(
            listOf("Chapter 4"),
            assertIs<EngineResult.Success<List<String>>>(scalar).value,
        )

        val collection = CssRuleEvaluator.evaluateElements(source, "@.w_txt li.4")
        val fragments = assertIs<EngineResult.Success<List<String>>>(collection).value
        assertEquals(1, fragments.size)
        kotlin.test.assertTrue(fragments.single().contains("Chapter 4"))
        kotlin.test.assertFalse(fragments.single().contains("Chapter 3"))
    }

    @Test
    fun combinesCssRulesWithLegadoOperators() {
        val fallback = CssRuleEvaluator.evaluate(
            document,
            "a.missing@text || p.intro@text",
        )
        assertEquals(
            listOf("First intro", "Second intro"),
            assertIs<EngineResult.Success<List<String>>>(fallback).value,
        )

        val concatenated = CssRuleEvaluator.evaluate(
            document,
            "a.title@text && p.intro@text",
        )
        assertEquals(
            listOf("First intro", "Second intro"),
            assertIs<EngineResult.Success<List<String>>>(concatenated).value,
        )
    }

    @Test
    fun evaluatesMixedNestedCombinationOperatorsRecursively() {
        val leftNested = CssRuleEvaluator.evaluate(
            document,
            "a.title@text && p.intro@text || a.missing@text",
        )
        val rightNested = CssRuleEvaluator.evaluate(
            document,
            "a.missing@text || p.intro@text && a.title@text",
        )

        assertIs<EngineResult.Failure>(leftNested)
        assertIs<EngineResult.Failure>(rightNested)
    }

    @Test
    fun treatsUnknownSuffixesAsLiteralAttributeNamesAndStillRejectsMalformedSelectors() {
        val literalAttribute = CssRuleEvaluator.evaluate(document, "a.title@attr()")
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(literalAttribute).value,
        )

        val malformed = CssRuleEvaluator.evaluate(document, "a[")
        assertIs<EngineResult.Failure>(malformed)
    }

    @Test
    fun selectsCollectionElementsAsIndependentHtmlFragments() {
        val items = CssRuleEvaluator.evaluateElements(document, "div.book")
        val fragments = assertIs<EngineResult.Success<List<String>>>(items).value

        assertEquals(2, fragments.size)
        kotlin.test.assertTrue(fragments[0].contains("Alpha"))
        kotlin.test.assertTrue(fragments[0].contains("First intro"))
        kotlin.test.assertFalse(fragments[0].contains("Beta Novel"))
        kotlin.test.assertTrue(fragments[1].contains("Beta Novel"))
        kotlin.test.assertTrue(fragments[1].contains("Second intro"))
        kotlin.test.assertFalse(fragments[1].contains("Alpha"))
    }

    @Test
    fun collectionSourceRuleDoesNotUnicodeTrimIndexSuffixBeforeElementsSingle() {
        val html = """<ul><li class="item">first</li><li class="item">second</li></ul>"""
        val result = CssRuleEvaluator.evaluateElementNodesFromPayload(
            html,
            "li.item[1]\u00A0",
        )
        val selected = (result as? EngineResult.Success<List<org.jsoup.nodes.Element>>)
            ?.value.orEmpty()
        assertEquals(emptyList(), selected.map { it.text() })
    }

    @Test
    fun collectionAtChainPreservesElementsSingleMissingArgumentFailure() {
        // getElements recursively calls ElementsSingle for each @ stage.
        // A bare "text" legacy head reaches rules[1] in the pinned upstream
        // and fails; it is not a successful empty collection.
        val textSuffix = CssRuleEvaluator.evaluateElementNodes(document, "div.book@text")
        assertIs<EngineResult.Failure>(textSuffix)

        // "href" is not a special ElementsSingle head; it is a tag selector.
        val hrefSuffix = CssRuleEvaluator.evaluateElementNodes(document, "a.title@href")
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(hrefSuffix).value,
        )
    }

    @Test
    fun scalarFallbackPropagatesAnEarlierCssSelectorError() {
        val result = CssRuleEvaluator.evaluate(
            document,
            "div:unsupported-pseudo || p.name",
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun collectionAtChainAppliesElementsSingleIndexBeforeNestedSelectorAndOrFallback() {
        val result = CssRuleEvaluator.evaluateElementNodes(
            document,
            "div.book.9@a.title || div.book.1@a.title",
        )
        val selected = assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(result).value
        assertEquals(1, selected.size)
        assertEquals("Beta Novel", selected.single().text())
    }

    @Test
    fun collectionExtractionKeepsTopLevelCombinationBranchesSeparate() {
        val items = CssRuleEvaluator.evaluateElements(document, "div.book && div.book")
        val fragments = assertIs<EngineResult.Success<List<String>>>(items).value

        assertEquals(4, fragments.size)
        assertEquals(2, fragments.count { it.contains("Alpha") })
        assertEquals(2, fragments.count { it.contains("Beta Novel") })
    }


    @Test
    fun explicitCssAndForcedDefaultModesKeepDifferentSelectorAndSuffixContracts() {
        val explicitScalar = CssRuleEvaluator.evaluate(
            document,
            "@CSS: a.title@text",
            sourceRuleSemantics = true,
        )
        val forcedDefaultScalar = CssRuleEvaluator.evaluate(
            document,
            "@@div.book@a.title@text",
            sourceRuleSemantics = true,
        )
        val explicitCssChain = CssRuleEvaluator.evaluate(
            document,
            "@CSS: div.book@a.title@text",
            sourceRuleSemantics = true,
        )
        val explicitCssWithoutScalarSuffix = CssRuleEvaluator.evaluate(
            document,
            "@CSS: div.book",
            sourceRuleSemantics = true,
        )

        assertEquals(
            listOf("Alpha Novel", "Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(explicitScalar).value,
        )
        assertEquals(
            listOf("Alpha Novel", "Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(forcedDefaultScalar).value,
        )
        assertIs<EngineResult.Failure>(explicitCssChain)
        assertIs<EngineResult.Failure>(explicitCssWithoutScalarSuffix)

        val explicitCollection = CssRuleEvaluator.evaluateElementNodes(
            document,
            "@CSS: div.book",
        )
        assertEquals(
            2,
            assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(explicitCollection).value.size,
        )

        val collectionWithScalarSuffix = CssRuleEvaluator.evaluateElementNodes(
            document,
            "@CSS: div.book@text",
        )
        when (collectionWithScalarSuffix) {
            is EngineResult.Failure -> Unit
            is EngineResult.Success -> kotlin.test.assertTrue(collectionWithScalarSuffix.value.isEmpty())
        }
    }

    @Test
    fun appliesLegadoIndexSuffixesOnlyToCollectionExtraction() {
        val last = CssRuleEvaluator.evaluateElements(document, "div.book.-1")
        val selected = assertIs<EngineResult.Success<List<String>>>(last).value
        assertEquals(1, selected.size)
        kotlin.test.assertTrue(selected.single().contains("Beta Novel"))

        val bracket = CssRuleEvaluator.evaluateElements(document, "div.book[0]")
        val first = assertIs<EngineResult.Success<List<String>>>(bracket).value
        assertEquals(1, first.size)
        kotlin.test.assertTrue(first.single().contains("Alpha"))

        // Upstream @CSS: rules bypass ElementsSingle index processing.
        val explicitCss = CssRuleEvaluator.evaluateElements(document, "@CSS: div.book.0")
        val explicitCssValues = (explicitCss as? EngineResult.Success)?.value.orEmpty()
        kotlin.test.assertFalse(explicitCssValues.any { it.contains("Alpha") })

        // Default-mode scalar rules use ElementsSingle index suffixes.
        val scalar = CssRuleEvaluator.evaluate(document, "div.book.-1@a.title@text")
        assertEquals(
            listOf("Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(scalar).value,
        )

        // Explicit @CSS: remains a direct CSS selector and bypasses legacy indexes.
        val explicitCssScalar = CssRuleEvaluator.evaluate(document, "@CSS: div.book.-1@text")
        val explicitCssScalarValues = (explicitCssScalar as? EngineResult.Success)?.value.orEmpty()
        kotlin.test.assertFalse(explicitCssScalarValues.contains("Beta Novel"))
    }
    @Test
    fun scalarDefaultModeSupportsLegacyHeadsWithoutExplicitValueSuffix() {
        val classes = CssRuleEvaluator.evaluate(document, "class.book")
        val tags = CssRuleEvaluator.evaluate(document, "tag.a")
        assertEquals(
            listOf("Alpha Novel First intro", "Beta Novel Second intro"),
            assertIs<EngineResult.Success<List<String>>>(classes).value,
        )
        assertEquals(
            listOf("Alpha Novel", "Beta Novel"),
            assertIs<EngineResult.Success<List<String>>>(tags).value,
        )
    }



    @Test
    fun legacyClassSelectorMatchesEveryWhitespaceSeparatedClassToken() {
        val source = SourceDocument(
            url = "https://reader.example/search",
            body = """
                <div class="pure-u-1-1 pure-u-xl-1-3 pure-u-lg-1-3 novel_cell">
                  <h3>Multi-class Novel</h3>
                </div>
                <div class="pure-u-1-1 pure-u-xl-1-3 novel_cell">
                  <h3>Other Novel</h3>
                </div>
                <div class="pure-u-1-1 pure-u-xl-1-3">
                  <h3>Not a result card</h3>
                </div>
            """.trimIndent(),
        )

        val scalar = CssRuleEvaluator.evaluate(
            source,
            "class.pure-u-1-1 pure-u-xl-1-3 pure-u-lg-1-3 novel_cell",
        )
        assertEquals(
            listOf("Multi-class Novel"),
            assertIs<EngineResult.Success<List<String>>>(scalar).value.map {
                org.jsoup.Jsoup.parse(it).text()
            },
        )

        val collection = CssRuleEvaluator.evaluateElements(
            source,
            "class.pure-u-1-1 pure-u-xl-1-3 pure-u-lg-1-3 novel_cell",
        )
        val fragments = assertIs<EngineResult.Success<List<String>>>(collection).value
        assertEquals(1, fragments.size)
        kotlin.test.assertTrue(fragments.single().contains("Multi-class Novel"))
    }


    @Test
    fun deduplicatesRepeatedHrefAndSrcAttributesLikeUpstream() {
        val source = SourceDocument(
            url = "https://reader.example/catalog",
            body = """
                <a href="/same">First</a><a href="/same">Second</a>
                <img src="/cover.jpg"><img src="/cover.jpg">
            """.trimIndent(),
        )
        assertEquals(
            listOf("https://reader.example/same"),
            assertIs<EngineResult.Success<List<String>>>(
                CssRuleEvaluator.evaluate(source, "a@href"),
            ).value,
        )
        assertEquals(
            listOf("https://reader.example/cover.jpg"),
            assertIs<EngineResult.Success<List<String>>>(
                CssRuleEvaluator.evaluate(source, "img@src"),
            ).value,
        )
        assertEquals(
            listOf("/same"),
            assertIs<EngineResult.Success<List<String>>>(
                CssRuleEvaluator.evaluate(source, "a@href", resolveUrls = false),
            ).value,
        )
    }


    @Test
    fun collectionCombinationPropagatesBranchFailuresButAllowsFallback() {
        val concatenated = CssRuleEvaluator.evaluateElements(
            document,
            "div:unsupported-pseudo && div.book",
        )
        assertIs<EngineResult.Failure>(concatenated)

        val interleaved = CssRuleEvaluator.evaluateElements(
            document,
            "div:unsupported-pseudo %% div.book",
        )
        assertIs<EngineResult.Failure>(interleaved)

        val failedFallback = CssRuleEvaluator.evaluateElements(
            document,
            "div:unsupported-pseudo || div.book",
        )
        assertIs<EngineResult.Failure>(failedFallback)

        // An empty successful branch still falls through to the next || branch.
        val emptyFallback = CssRuleEvaluator.evaluateElements(
            document,
            "div.missing || div.book",
        )
        assertEquals(
            2,
            assertIs<EngineResult.Success<List<String>>>(emptyFallback).value.size,
        )
    }


    @Test
    fun typedPayloadReusesNativeElementAndPreservesSelectedNodeIdentity() {
        val root = org.jsoup.Jsoup.parse(
            """<section><div class="book">One</div><div class="book">Two</div></section>""",
        ).selectFirst("section")!!
        val expected = root.selectFirst("div.book")!!

        val result = CssRuleEvaluator.evaluateElementNodesFromPayload(root, "div.book")
        val nodes = assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(result).value

        assertEquals(2, nodes.size)
        kotlin.test.assertSame(expected, nodes.first())
    }

    @Test
    fun typedPayloadReusesElementBackedXPathNode() {
        val source = org.jsoup.Jsoup.parse(
            """<section><div class="book">Native</div></section>""",
        )
        val xpathNode = org.seimicrawler.xpath.JXDocument.create(source)
            .selN("//section")
            .single()
        val expected = xpathNode.asElement().selectFirst("div.book")!!

        val result = CssRuleEvaluator.evaluateElementNodesFromPayload(xpathNode, "div.book")
        val nodes = assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(result).value

        assertEquals(1, nodes.size)
        kotlin.test.assertSame(expected, nodes.single())
    }

    @Test
    fun typedPayloadParsesOtherObjectsFromTheirStringRepresentation() {
        val payload = object {
            override fun toString(): String =
                """<section><div class="book">Serialized</div></section>"""
        }

        val result = CssRuleEvaluator.evaluateElementNodesFromPayload(payload, "div.book")
        val nodes = assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(result).value

        assertEquals(1, nodes.size)
        assertEquals("Serialized", nodes.single().text())
    }

    @Test
    fun legacySpecialSelectorHeadsUseOnlyTheFirstArgumentAndAllowRootIndexes() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = """<div class="card featured"><span id="inside">first</span></div><div class="card">second</div>""",
        )
        val tag = assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(
            CssRuleEvaluator.evaluateElementNodes(document, "tag.div.ignored"),
        ).value
        val expectedClass = org.jsoup.Jsoup.parse(document.body, document.url)
            .getElementsByClass("card featured").toList()
        val actualClass = assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(
            CssRuleEvaluator.evaluateElementNodes(document, "class.card featured"),
        ).value
        val rootIndex = assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(
            CssRuleEvaluator.evaluateElementNodes(document, ".0"),
        ).value

        assertEquals(2, tag.size)
        assertEquals(expectedClass.map { it.outerHtml() }, actualClass.map { it.outerHtml() })
        assertEquals(1, rootIndex.size)
        assertEquals("html", rootIndex.single().tagName())
    }


    @Test
    fun textNodesUseJsoupTextNormalizationBeforeAsciiTrimLikeUpstream() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<div>\u00A0alpha\u00A0</div>",
        )
        val result = CssRuleEvaluator.evaluate(document, "div@textNodes")
        assertEquals(
            listOf("alpha"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun legacyRootMarkerTrimsRepeatedAtAndAsciiWhitespace() {
        val expected = CssRuleEvaluator.evaluate(document, "div.book@text")
        val repeated = CssRuleEvaluator.evaluate(document, "@@@ div.book@text")
        val spaced = CssRuleEvaluator.evaluate(document, "@ \t div.book@text")

        assertEquals(
            assertIs<EngineResult.Success<List<String>>>(expected).value,
            assertIs<EngineResult.Success<List<String>>>(repeated).value,
        )
        assertEquals(
            assertIs<EngineResult.Success<List<String>>>(expected).value,
            assertIs<EngineResult.Success<List<String>>>(spaced).value,
        )
    }


    @Test
    fun trimsRuleAnalyzerPrefixInsideNestedCombinationBranches() {
        val result = CssRuleEvaluator.evaluate(
            document,
            "missing.book@text || @@@ \t div.book@text",
        )
        assertEquals(
            listOf("Alpha Novel First intro", "Beta Novel Second intro"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun consecutiveOrTrailingAtProducesAnEmptySelectorStageLikeUpstream() {
        val consecutiveScalar = CssRuleEvaluator.evaluate(document, "div.book@@text")
        val trailingScalar = CssRuleEvaluator.evaluate(document, "div.book@")
        val consecutiveCollection = CssRuleEvaluator.evaluateElementNodes(document, "div.book@@text")
        val trailingCollection = CssRuleEvaluator.evaluateElementNodes(document, "div.book@")

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(consecutiveScalar).value)
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(trailingScalar).value)
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(consecutiveCollection).value)
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(trailingCollection).value)
    }

    @Test
    fun emptyForcedDefaultCssCollectionSelectsCurrentElementChildren() {
        val root = Jsoup.parseBodyFragment("<div>One</div><span>Two</span>").body()
        val result = CssRuleEvaluator.evaluateElementNodesFromPayload(root, "@@")
        assertEquals(
            listOf("<div>One</div>", "<span>Two</span>"),
            assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(result).value.map { it.outerHtml() },
        )
    }

    @Test
    fun explicitCssAllSuffixKeepsTheEmptyHtmlItem() {
        val result = CssRuleEvaluator.evaluate(
            document,
            "@CSS: .missing@all",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf(""),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun defaultSourceRuleWithoutSuffixReadsTheTrimmedTokenAsARootAttribute() {
        val noSuffix = CssRuleEvaluator.evaluate(
            document,
            "@.book",
            sourceRuleSemantics = true,
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(noSuffix).value)

        // With no @-separated selector stage, even malformed-looking text is
        // passed to getResultLast() as a literal root attribute name.
        val malformed = CssRuleEvaluator.evaluate(
            document,
            "@.book[",
            sourceRuleSemantics = true,
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(malformed).value)
    }

    @Test
    fun defaultCssAllSuffixReturnsEmptyWhenAnIntermediateSelectorMisses() {
        val result = CssRuleEvaluator.evaluate(
            document,
            "div.missing@all",
            sourceRuleSemantics = true,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun defaultSourceRuleWithoutSuffixReadsTheRootAttribute() {
        val root = Jsoup.parseBodyFragment(
            """<div href="/root"><href href="/tag-value"></href></div>""",
        ).selectFirst("div")!!
        val result = CssRuleEvaluator.evaluateFromPayload(
            root,
            "href",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf("/root"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun legacyRootMarkerWithNoSelectorDoesNotReturnElementData() {
        val root = Jsoup.parseBodyFragment("<script>raw-data</script><p>Visible</p>").body()
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                CssRuleEvaluator.evaluateFromPayload(
                    root,
                    "@",
                    sourceRuleSemantics = true,
                ),
            ).value,
        )
    }

    @Test
    fun leadingAttributeLikeMarkerIsTrimmedBeforeRootAttributeEvaluation() {
        val root = Jsoup.parseBodyFragment(
            """<div href="/root"><href href="/tag-value"></href></div>""",
        ).selectFirst("div")!!
        val result = CssRuleEvaluator.evaluateFromPayload(
            root,
            "@href",
            sourceRuleSemantics = true,
        )
        assertEquals(
            listOf("/root"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun sourceRuleEmptyElementsRuleReturnsElementDataButBlankInputReturnsEmptyList() {
        val root = Jsoup.parseBodyFragment("<script>raw-data</script><p>Visible</p>").body()

        assertEquals(
            listOf("raw-data"),
            assertIs<EngineResult.Success<List<String>>>(
                CssRuleEvaluator.evaluateFromPayload(
                    root,
                    "@CSS:",
                    sourceRuleSemantics = true,
                ),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                CssRuleEvaluator.evaluateFromPayload(
                    root,
                    "",
                    sourceRuleSemantics = true,
                ),
            ).value,
        )
    }

    @Test
    fun scalarCssDoesNotRecursivelySplitMixedCombinationOperators() {
        val result = CssRuleEvaluator.evaluate(
            document,
            ".missing@text && span %% p@text",
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun collectionCssDoesNotRecursivelySplitMixedCombinationOperators() {
        val result = CssRuleEvaluator.evaluateElementNodes(
            document,
            ".missing && span %% p",
        )
        assertIs<EngineResult.Failure>(result)
    }

}
