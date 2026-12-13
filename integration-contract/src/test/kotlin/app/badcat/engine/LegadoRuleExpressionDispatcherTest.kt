package app.badcat.engine

import java.net.URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.jsoup.Jsoup
import org.seimicrawler.xpath.JXDocument

class LegadoRuleExpressionDispatcherTest {
    // Authorized test-only Stage 1 validation rerun after upstream parity corrections.

    @Test
    fun resolvesExplicitLegadoSelectorPrefixesCaseInsensitively() {
        val css = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolve("@CSS: div.book"),
        ).value
        assertEquals(SelectorRuleType.CSS, css.type)
        assertEquals("div.book", css.expression)

        val xpath = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolve("@XPath: //div[@class='book']"),
        ).value
        assertEquals(SelectorRuleType.XPATH, xpath.type)
        assertEquals("//div[@class='book']", xpath.expression)

        val jsonPath = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolve("@Json: $.books[*].name"),
        ).value
        assertEquals(SelectorRuleType.JSON_PATH, jsonPath.type)
        assertEquals("$.books[*].name", jsonPath.expression)
    }

    @Test
    fun preservesEmptyExplicitAndLegacySourceRuleSelectorBodies() {
        val css = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolve("@CSS:"),
        ).value
        assertEquals(SelectorRuleType.CSS, css.type)
        assertEquals("", css.expression)
        assertEquals(true, css.directCss)

        val forcedDefault = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolve("@@"),
        ).value
        assertEquals(SelectorRuleType.CSS, forcedDefault.type)
        assertEquals("", forcedDefault.expression)

        val legacyRoot = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolve("@"),
        ).value
        assertEquals(SelectorRuleType.CSS, legacyRoot.type)
        assertEquals("@", legacyRoot.expression)

        assertEquals(
            "",
            assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
                LegadoRuleExpressionDispatcher.resolve("@XPath:"),
            ).value.expression,
        )
        assertEquals(
            "",
            assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
                LegadoRuleExpressionDispatcher.resolve("@Json:"),
            ).value.expression,
        )
    }

    @Test
    fun infersOnlyUnambiguousUnprefixedSelectorForms() {
        assertEquals(
            SelectorRuleType.CSS,
            assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
                LegadoRuleExpressionDispatcher.resolve("div.book > a.title"),
            ).value.type,
        )
        assertEquals(
            SelectorRuleType.XPATH,
            assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
                LegadoRuleExpressionDispatcher.resolve("//div[@class='book']"),
            ).value.type,
        )
        assertEquals(
            SelectorRuleType.JSON_PATH,
            assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
                LegadoRuleExpressionDispatcher.resolve("$.books[*].name"),
            ).value.type,
        )
    }

    @Test
    fun explicitCssSourceRuleWithEmptyElementsRuleReturnsElementData() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = "<script>raw-data</script><p>Visible</p>",
        )
        assertEquals(
            listOf("raw-data"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(document, "@CSS:"),
            ).value,
        )
    }

    @Test
    fun leadingAtAttributeLikeRuleUsesRuleAnalyzerTrimInsteadOfRootAttributeShortcut() {
        val document = SourceDocument(
            url = "https://reader.example/attributes",
            body = "<a href=\"/root\"></a><href href=\"/tag-value\"></href>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRule(document, "@href")
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun forcedDefaultSourceRuleWithEmptyRuleReturnsOriginalStringContent() {
        val body = "<div>first</div>\n<div>second</div>"
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            SourceDocument("https://reader.example/search", body),
            "@@",
        )
        assertEquals(
            listOf("<div>first</div>", "<div>second</div>"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun normalizesLegacySingleAtCssRootMarkerBeforeDispatch() {
        val resolved = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolve("@.w_txt li.4"),
        ).value
        assertEquals(SelectorRuleType.CSS, resolved.type)
        assertEquals(".w_txt li.4", resolved.expression)
    }




    @Test
    fun matchesUpstreamColonSeparatedLegacyIndexListsAndExclusions() {
        val document = SourceDocument(
            url = "https://reader.example/catalog",
            body = """
                <div id="list"><dl>
                  <dd>zero</dd><dd>one</dd><dd>two</dd><dd>three</dd><dd>four</dd>
                  <dd>five</dd><dd>six</dd><dd>seven</dd><dd>eight</dd><dd>nine</dd>
                </dl></div>
            """.trimIndent(),
        )
        val selected = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "id.list@tag.dl@tag.dd.0:2:4",
        )
        assertEquals(
            listOf("<dd>zero</dd>", "<dd>two</dd>", "<dd>four</dd>"),
            assertIs<EngineResult.Success<List<String>>>(selected).value,
        )
        val excluded = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "id.list@tag.dl@tag.dd!0:1:2:3:4:5:6:7:8",
        )
        assertEquals(
            listOf("<dd>nine</dd>"),
            assertIs<EngineResult.Success<List<String>>>(excluded).value,
        )
    }

    @Test
    fun evaluatesRealWorldLegadoChainedCollectionRoots() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = """
                <div class="list">
                  <ul>
                    <li><a href="/book/1">Book One</a></li>
                    <li><a href="/book/2">Book Two</a></li>
                  </ul>
                </div>
                <div id="readerlist">
                  <ul><li><a href="/chapter/1">Chapter One</a></li></ul>
                </div>
            """.trimIndent(),
        )
        val bixiange = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "class.list@tag.ul@tag.li",
        )
        assertEquals(
            listOf(
                """<li><a href="/book/1">Book One</a></li>""",
                """<li><a href="/book/2">Book Two</a></li>""",
            ),
            assertIs<EngineResult.Success<List<String>>>(bixiange).value,
        )
        val xuanhuange = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "id.readerlist@tag.li",
        )
        assertEquals(
            listOf("""<li><a href="/chapter/1">Chapter One</a></li>"""),
            assertIs<EngineResult.Success<List<String>>>(xuanhuange).value,
        )
    }

    @Test
    fun evaluatesLegacyIndexedTextNodesInScalarRuleContext() {
        val document = SourceDocument(
            url = "https://reader.example/book/7",
            body = """
                <div class="w">
                  <txt>
                    <li>zero</li><li>one</li><li>two</li><li>three</li>
                    <li>Novel title</li>
                  </txt>
                </div>
            """.trimIndent(),
        )
        val result = LegadoRuleExpressionDispatcher.evaluate(
            document,
            "@.w txt li.4@textNodes",
        )
        assertEquals(
            listOf("Novel title"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun evaluatesLegacySingleAtIndexedTextNodesRuleAsCollectionRoot() {
        val document = SourceDocument(
            url = "https://reader.example/book/7",
            body = """
                <ul class="w_txt">
                  <li>zero</li><li>one</li><li>two</li><li>three</li>
                  <li>Novel title</li>
                </ul>
            """.trimIndent(),
        )
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "@.w_txt li.4",
        )
        val values = assertIs<EngineResult.Success<List<String>>>(result).value
        assertEquals(1, values.size)
        kotlin.test.assertTrue(values.single().contains("Novel title"))
    }

    @Test
    fun leadingAtMarkerIsTrimmedBeforeDefaultSelectorEvaluation() {
        val record = SourceDocument(
            url = "https://reader.example/catalog",
            body = """<a href="/root"></a><href href="/tag-value"></href>""",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRule(record, "@href")
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun combinedDefaultSourceRulePreservesTrailingWhitespaceBeforeSpecialModeDispatch() {
        val document = SourceDocument(
            url = "https://reader.example/modes.xml",
            body = """<root><text>First text</text><missing missing="fallback">Fallback</missing></root>""",
            contentType = "application/xml",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@text || @missing",
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun resolvesDoubleAtAsLegadoForcedCssMode() {
        val forcedCss = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolve("@@div.book > a.title"),
        ).value
        assertEquals(SelectorRuleType.CSS, forcedCss.type)
        assertEquals("div.book > a.title", forcedCss.expression)

        val emptyForcedCss = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolve("@@"),
        ).value
        assertEquals(SelectorRuleType.CSS, emptyForcedCss.type)
        assertEquals("", emptyForcedCss.expression)
    }

    @Test
    fun javascriptAndRegexAreNotMisclassifiedAsSelectors() {
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(
                LegadoRuleExpressionDispatcher.resolve("@js:result"),
            ).code,
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(
                LegadoRuleExpressionDispatcher.resolve("@regex:(\\d+)"),
            ).code,
        )
    }


    @Test
    fun combinesLeadingColonRegexWithOtherScalarBranches() {
        val document = SourceDocument(
            url = "https://reader.example/detail",
            body = "<h1>Book: Alpha</h1><p>Summary</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluate(
            document,
            ":Book: (\\w+) && p@text",
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun evaluatesLeadingColonRegexForScalarRulesAndSelectsCaptureGroup() {
        val document = SourceDocument(
            url = "https://reader.example/detail",
            body = "<h1>Book: Alpha</h1>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluate(document, ":Book: (\\w+)")
        val values = assertIs<EngineResult.Success<List<String>>>(result).value
        assertEquals(listOf("Book: Alpha", "Alpha"), values)
        assertEquals("Alpha", LegadoRuleExpressionDispatcher.firstScalarValue(":Book: (\\w+)", values))
    }

    @Test
    fun keepsQuotedAndNestedOperatorsInsideCombinedSelectorExpressions() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = """<div data-label="left&&right"><a href="/a||b">A</a></div>
                <div data-label="other"><a href="/c">C</a></div>""",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            """div[data-label="left&&right"] a[href="/a||b"]""",
        )
        assertEquals(
            listOf("""<a href="/a||b">A</a>"""),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )

        val sourceRule = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            """@CSS: div[data-label="left&&right"] a[href="/a||b"]""",
        )
        assertEquals(
            listOf("""<a href="/a||b">A</a>"""),
            assertIs<EngineResult.Success<List<String>>>(sourceRule).value,
        )
    }


    @Test
    fun collectionDispatcherPropagatesAnEarlierInvalidSelectorBranch() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = """<div class="second">Beta</div>""",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "@CSS: div:unsupported-pseudo || div.second",
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun usesFirstNonEmptyFallbackBranchAndInterleavesParallelCollections() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = """<ul><li>A1</li><li>A2</li></ul>
                <ol><li>B1</li><li>B2</li><li>B3</li></ol>""",
        )
        val fallback = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            """@CSS: .missing || ul > li""",
        )
        assertEquals(
            listOf("<li>A1</li>", "<li>A2</li>"),
            assertIs<EngineResult.Success<List<String>>>(fallback).value,
        )

        val interleaved = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            """@CSS: ul > li %% ol > li""",
        )
        assertEquals(
            listOf("<li>A1</li>", "<li>B1</li>", "<li>A2</li>", "<li>B2</li>"),
            assertIs<EngineResult.Success<List<String>>>(interleaved).value,
        )
    }

    @Test
    fun adaptsStaticUpstreamSourceRulesIntoTheExistingSelectorDispatcher() {
        val xpath = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolveSourceRule("@XPath: //h1"),
        ).value
        assertEquals(SelectorRuleType.XPATH, xpath.type)
        assertEquals("//h1", xpath.expression)

        val json = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolveSourceRule("$.items[*].name", contentIsJson = true),
        ).value
        assertEquals(SelectorRuleType.JSON_PATH, json.type)

        val jsonByContext = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolveSourceRule("items", contentIsJson = true),
        ).value
        assertEquals(SelectorRuleType.JSON_PATH, jsonByContext.type)
        assertEquals("items", jsonByContext.expression)

        val document = SourceDocument(
            url = "https://reader.example/detail",
            body = "<main><h1>Static title</h1></main>",
        )
        val values = LegadoRuleExpressionDispatcher.evaluateSourceRule(document, "@CSS: main > h1@text")
        assertEquals(
            listOf("Static title"),
            assertIs<EngineResult.Success<List<String>>>(values).value,
        )
    }

    @Test
    fun jsonModePrefixIsConsumedOnlyByTheOuterSourceRule() {
        val document = SourceDocument(
            url = "https://reader.example/books.json",
            body = """{"books":[{"name":"Alpha"},{"name":"Beta"}],"backup":[{"name":"Fallback"}]}""",
            contentType = "application/json",
        )
        val context = SourceRuleContext()
        val innerPrefix = "@Json: $.missing[*].name || @Json: $.books[*].name"

        // AnalyzeRule consumes only the first outer @Json declaration. The
        // inner branch is passed unchanged to AnalyzeByJSonPath, whose ctx.read
        // does not parse a second SourceRule prefix; read failures yield empty.
        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRule(document, innerPrefix)
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(scalar).value)

        val contextScalar = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document,
            innerPrefix,
            context,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>?>>(contextScalar).value,
        )

        val collection = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(document, innerPrefix)
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(collection).value)

        val contextCollection = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            innerPrefix,
            context,
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(contextCollection).value)

        val typedCollection = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline(
            document,
            innerPrefix,
            context,
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(typedCollection).value)

        val outerOnly = "@Json: $.missing[*].name || $.books[*].name"
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(document, outerOnly),
            ).value,
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(document, outerOnly),
            ).value,
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<Any>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline(
                    document, outerOnly, context,
                ),
            ).value,
        )

        // contentIsJson selects JSON mode at the outer SourceRule boundary too;
        // a later @Json token remains part of the raw branch, not a new mode.
        val contentJsonInner = "$.missing[*].name || @Json: $.books[*].name"
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(
                    document, contentJsonInner, contentIsJson = true,
                ),
            ).value,
        )
        val contentJsonOuter = "$.missing[*].name || $.books[*].name"
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(
                    document, contentJsonOuter, contentIsJson = true,
                ),
            ).value,
        )
    }

    @Test
    fun evaluatesSourceRuleUrlUsingFirstRawHrefAndRedirectUrl() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = """
                <a href="/book/first">First</a>
                <a href="/book/second">Second</a>
            """.trimIndent(),
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = document,
            sourceRule = "@CSS: a@href",
            baseUrl = "https://reader.example/base/",
            redirectUrl = URL("https://reader.example/search/page"),
        )
        assertEquals(
            "https://reader.example/book/first",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun emptySourceRuleUrlResultFallsBackToBaseUrlAndEmptyRuleStaysEmpty() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = "<a href='/book/1'>One</a>",
        )
        val noMatch = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = document,
            sourceRule = "@CSS: .missing@href",
            baseUrl = "https://reader.example/base/",
            redirectUrl = URL("https://reader.example/search/page"),
        )
        assertEquals(
            "https://reader.example/base/",
            assertIs<EngineResult.Success<String>>(noMatch).value,
        )
        assertEquals(
            "",
            assertIs<EngineResult.Success<String>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
                    document = document,
                    sourceRule = "",
                    baseUrl = "https://reader.example/base/",
                    redirectUrl = null,
                ),
            ).value,
        )
    }

    @Test
    fun evaluatesSourceRuleUrlListWithAbsoluteResolutionAndPostResolutionDeduplication() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = """
                <a href="/book/one">One</a>
                <a href="https://reader.example/book/one">Duplicate</a>
                <a href="../book/two">Two</a>
            """.trimIndent(),
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = "@CSS: a@href",
            redirectUrl = URL("https://reader.example/search/page"),
        )
        assertEquals(
            listOf("https://reader.example/book/one", "https://reader.example/book/two"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun emptyUrlListDoesNotFallbackToBaseUrl() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = "<a href='/book/one'>One</a>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = "@CSS: .missing@href",
            redirectUrl = URL("https://reader.example/search/page"),
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(result).value)
    }

    @Test
    fun contextUrlListRunsPutNestedRuleReplacementAndFollowingJavaScriptBeforeResolving() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = """
                <a href="/book/one">One</a>
                <a href="https://reader.example/book/one">Duplicate</a>
                <a href="../book/two">Two</a>
            """.trimIndent(),
        )
        val scriptInputs = mutableListOf<Pair<String, Any?>>()
        val context = object : SourceRuleContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
                if (rule == "@CSS: selector-rule") {
                    nestedRuleInputs += rule to content
                    EngineResult.Success("urls")
                } else {
                    super.evaluateNestedRule(rule, content)
                }

            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                scriptInputs += script to content
                return if (script == "return urls") {
                    EngineResult.Success(
                        listOf("/book/one", "https://reader.example/book/one", "../book/two"),
                    )
                } else {
                    EngineResult.Success(content)
                }
            }
        }

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = """@put:{"page":"page-rule"}<js>return {{@CSS: selector-rule}}##/book/##/novel/</js><js>identity</js>""",
            redirectUrl = URL("https://reader.example/search/page"),
            context = context,
        )

        assertEquals(
            listOf(
                "https://reader.example/novel/one",
                "https://reader.example/novel/two",
            ),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
        assertEquals("chapter-2", context.variables["page"])
        assertEquals(2, context.nestedRuleInputs.size)
        assertEquals(true, context.nestedRuleInputs.all { it.second == document.body })
        assertEquals(listOf("return urls", "identity"), scriptInputs.map { it.first })
        assertEquals(document.body, scriptInputs.first().second)
        assertEquals(
            listOf("/novel/one", "https://reader.example/novel/one", "../novel/two"),
            scriptInputs.last().second,
        )
    }

    @Test
    fun contextUrlListExpandsGetVariableInsideJavaScriptAndSplitsStringResults() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val scripts = mutableListOf<String>()
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                scripts += script
                return EngineResult.Success("/book/one\n/book/two")
            }
        }

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = """@put:{"path":"page-rule"}<js>return @get:{path}</js>""",
            redirectUrl = URL("https://reader.example/search/page"),
            context = context,
        )

        assertEquals(
            listOf(
                "https://reader.example/book/one",
                "https://reader.example/book/two",
            ),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
        assertEquals("chapter-2", context.variables["path"])
        assertEquals(1, scripts.size)
        assertEquals(true, scripts.single().contains("chapter-2"))
    }

    @Test
    fun contextUrlListReplacesScalarStringBeforeSplittingAndDoesNotHtmlUnescape() {
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> = EngineResult.Success(
                "/book/one?a=1&amp;b=2\n/book/two",
            )
        }

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = SourceDocument("https://reader.example/search", "<main/>"),
            sourceRule = "@js:fetchBooks##/book/##/novel/",
            redirectUrl = URL("https://reader.example/search"),
            context = context,
        )

        assertEquals(
            listOf(
                "https://reader.example/novel/one?a=1&amp;b=2",
                "https://reader.example/novel/two",
            ),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun contextWebJsUrlListDecodesStringArraysAndKeepsUpstreamRawStringFallback() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val context = object : SourceRuleContext() {
            var response = """["/book/one","/book/two"]"""
            override fun evaluateWebJavaScript(
                script: String,
                content: Any?,
            ): EngineResult<String> = EngineResult.Success(response)
        }

        val arrayResult = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = "@webjs:fetchBooks",
            redirectUrl = URL("https://reader.example/search"),
            context = context,
        )
        assertEquals(
            listOf(
                "https://reader.example/book/one",
                "https://reader.example/book/two",
            ),
            assertIs<EngineResult.Success<List<String>>>(arrayResult).value,
        )

        context.response = "/book/three\n/book/four"
        val stringResult = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = "@webjs:fetchBooks",
            redirectUrl = URL("https://reader.example/search"),
            context = context,
        )
        assertEquals(
            listOf(
                "https://reader.example/book/three",
                "https://reader.example/book/four",
            ),
            assertIs<EngineResult.Success<List<String>>>(stringResult).value,
        )
    }

    @Test
    fun webJsStringListUsesUpstreamGsonStringDeserializerAndStrictness() {
        val context = object : SourceRuleContext() {
            var response = """[{"id":1},["x",true]]"""
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success(response)
        }
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val decoded = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document,
            "@webjs:fetchBooks",
            context,
        )
        assertEquals(
            listOf("""{"id":1}""", """["x",true]"""),
            assertIs<EngineResult.Success<List<String>?>>(decoded).value,
        )

        context.response = "['/book/one']"
        val legacySyntax = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document,
            "@webjs:fetchBooks",
            context,
        )
        assertEquals(
            listOf("['/book/one']"),
            assertIs<EngineResult.Success<List<String>?>>(legacySyntax).value,
        )
    }

    @Test
    fun contextUrlListKeepsEmptySelectorResultEmptyWithoutScalarFallback() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = "<a href='/book/one'>One</a>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = "@CSS: .missing@href",
            redirectUrl = URL("https://reader.example/search/page"),
            context = SourceRuleContext(),
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(result).value)
    }

    @Test
    fun dynamicUrlSourceRuleRemainsFailClosedUntilFullAnalyzeRuleRuntime() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = SourceDocument(
                url = "https://reader.example/search",
                body = "<a href='/book/1'>One</a>",
            ),
            sourceRule = "@js:result",
            baseUrl = "https://reader.example/base/",
            redirectUrl = URL("https://reader.example/search"),
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun refusesDynamicAndExecutionModesInsteadOfMisroutingThemAsSelectors() {
        val unsupportedRules = listOf(
            """@put:{"page":"2"}div.book""",
            "@get:{token}",
            "{{page + 1}}",
            "<js>result</js>",
            "@webjs:window.document.title",
            """@XPath: //a##old##new""",
        )
        unsupportedRules.forEach { rule ->
            assertEquals(
                EngineErrorCode.UNSUPPORTED_RULE,
                assertIs<EngineResult.Failure>(
                    LegadoRuleExpressionDispatcher.resolveSourceRule(rule),
                ).code,
                rule,
            )
        }
    }

    @Test
    fun refusesMultipleSourceRuleSegmentsUntilTheFullRuleChainExists() {
        val result = LegadoRuleExpressionDispatcher.resolveSourceRule(
            """@XPath: //a<js>result</js>"""
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun evaluatesStaticSourceRuleInBothScalarAndCollectionRootContexts() {
        val document = SourceDocument(
            url = "https://reader.example/catalog",
            body = "<ul><li>One</li><li>Two</li></ul>",
        )
        val collection = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            "@CSS: ul > li",
        )
        assertEquals(
            listOf("<li>One</li>", "<li>Two</li>"),
            assertIs<EngineResult.Success<List<String>>>(collection).value,
        )
    }

    @Test
    fun evaluatesCombinedSourceRuleBranchesWithFallbackConcatenationAndInterleave() {
        val document = SourceDocument(
            url = "https://reader.example/catalog",
            body = """<div class="primary"><span>P1</span><span>P2</span></div>
                <ul><li>A1</li><li>A2</li><li>A3</li></ul>""",
        )

        val pseudoSelector = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            ":root > body",
        )
        assertIs<EngineResult.Success<List<String>>>(pseudoSelector)

        val fallback = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@CSS: .missing@text || ul > li@text",
        )
        assertEquals(
            listOf("A1", "A2", "A3"),
            assertIs<EngineResult.Success<List<String>>>(fallback).value,
        )

        // SourceRule chooses XPath once; inner || branches are still XPath.
        // An @CSS prefix inside the branch cannot switch the active selector engine.
        val mixedModeFallback = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@XPath: //missing || @CSS: ul > li",
        )
        assertIs<EngineResult.Success<List<String>>>(mixedModeFallback)

        val concatenated = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@CSS: .primary > span@text&&ul > li@text",
        )
        assertEquals(
            listOf("P1", "P2", "A1", "A2", "A3"),
            assertIs<EngineResult.Success<List<String>>>(concatenated).value,
        )

        val interleaved = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@CSS: .primary > span@text%%ul > li@text",
        )
        assertEquals(
            listOf("P1", "A1", "P2", "A2"),
            assertIs<EngineResult.Success<List<String>>>(interleaved).value,
        )

        val collection = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            "@CSS: .primary > span %% ul > li",
        )
        assertEquals(
            listOf("<span>P1</span>", "<li>A1</li>", "<span>P2</span>", "<li>A2</li>"),
            assertIs<EngineResult.Success<List<String>>>(collection).value,
        )
    }

    @Test
    fun sourceRuleFallbackPropagatesAnEarlierInvalidCssBranch() {
        val document = SourceDocument(
            url = "https://reader.example/catalog",
            body = "<main><p class='name'>Alpha</p></main>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@CSS: div:unsupported-pseudo || p.name@text",
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun combinedDefaultSourceRuleBranchesKeepTheOuterCssMode() {
        val document = SourceDocument(
            url = "https://reader.example/catalog",
            body = """<main><a href="/book/1">Book One</a></main>""",
        )
        val rule = "div.missing || //a"

        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRule(document, rule)
        assertIs<EngineResult.Failure>(scalar)

        val collection = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(document, rule)
        assertIs<EngineResult.Failure>(collection)

        val element = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            rule,
            SourceRuleContext(),
        )
        assertIs<EngineResult.Failure>(element)

        val xpathInnerPrefix = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@XPath: //missing || @XPath: //a",
        )
        assertIs<EngineResult.Success<List<String>>>(xpathInnerPrefix)
    }

    @Test
    fun cssPrefixIsConsumedOnlyAtTheOuterSourceRuleBoundary() {
        val document = SourceDocument(
            url = "https://reader.example/catalog",
            body = """
                <main>
                  <ul><li>A1</li><li>A2</li></ul>
                  <ol><li>B1</li></ol>
                </main>
            """.trimIndent(),
        )
        val combined = "div.missing || @CSS: ul > li"

        // getStringList uses one outer SourceRule. Its inner branch is sent to
        // getResultList, where RuleAnalyzer.trim removes '@' but does not parse
        // another @CSS mode declaration.
        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRule(document, combined)
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(scalar).value,
        )

        // getElements trims the leading '@' before its selector path; it does
        // not create a new SourceRule for an inner @CSS branch either.
        val collection = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(document, combined)
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(collection).value)

        val context = SourceRuleContext()
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>?>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(document, combined, context),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(document, combined, context),
            ).value,
        )
        val emptyElementResult = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(document, combined, context),
        ).value
        assertTrue(assertIs<org.jsoup.select.Elements>(emptyElementResult).isEmpty())

        // An outer @CSS declaration is consumed once and applies to every branch.
        val outerCss = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@CSS: div.missing@text || ul > li@text",
        )
        assertEquals(
            listOf("A1", "A2"),
            assertIs<EngineResult.Success<List<String>>>(outerCss).value,
        )
        assertEquals(
            listOf("A1", "A2"),
            assertIs<EngineResult.Success<List<String>?>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
                    document, "@CSS: div.missing@text || ul > li@text", context,
                ),
            ).value,
        )
        val outerCssCollection = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            "@CSS: div.missing || ul > li",
        )
        assertEquals(
            listOf("<li>A1</li>", "<li>A2</li>"),
            assertIs<EngineResult.Success<List<String>>>(outerCssCollection).value,
        )

        // The object-preserving getElements pipeline follows the same outer
        // SourceRule boundary while retaining Jsoup Element instances.
        val objectInnerPrefix = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline(
            document,
            combined,
            SourceRuleContext(),
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(objectInnerPrefix).value)

        val objectOuterCss = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline(
            document,
            "@CSS: div.missing || ul > li",
            SourceRuleContext(),
        )
        val objectElements = assertIs<EngineResult.Success<List<Any>>>(objectOuterCss).value
        assertEquals(
            listOf("<li>A1</li>", "<li>A2</li>"),
            objectElements.map(Any::toString),
        )
    }

    @Test
    fun evaluatesCombinedJsonSourceRuleBranchesUsingInheritedJsonMode() {
        val document = SourceDocument(
            url = "https://reader.example/books.json",
            body = """{"books":[{"name":"Alpha"},{"name":"Beta"}],"backup":[{"name":"Fallback"}]}""",
            contentType = "application/json",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "$.missing[*].name || $.books[*].name",
            contentIsJson = true,
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )

        val interleaved = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "$.books[*].name %% $.backup[*].name",
            contentIsJson = true,
        )
        assertEquals(
            listOf("Alpha", "Fallback", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(interleaved).value,
        )
    }



    @Test
    fun getElementPreservesModeNativeResultShapes() {
        val html = SourceDocument(
            url = "https://reader.example/",
            body = """<main><div class="book">Alpha</div><div class="book">Beta</div></main>""",
        )
        val context = SourceRuleContext()

        val css = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                html,
                "@CSS: div.book",
                context,
            ),
        ).value
        assertEquals(listOf("Alpha", "Beta"), (css as List<org.jsoup.nodes.Element>).map { it.text() })

        val xpath = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                html,
                "@XPath: //div[@class='book']",
                context,
            ),
        ).value
        assertEquals(
            listOf("Alpha", "Beta"),
            (xpath as List<org.seimicrawler.xpath.JXNode>).map { it.asElement().text() },
        )

        val json = SourceDocument(
            url = "https://reader.example/book.json",
            body = """{"book":{"title":"Alpha","author":"Writer"}}""",
            contentType = "application/json",
        )
        val objectValue = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                json,
                "@Json: $.book",
                context,
                contentIsJson = true,
            ),
        ).value
        assertEquals("Alpha", (objectValue as Map<*, *>)["title"])
    }

    @Test
    fun regexGetElementReturnsOnlyTheFirstCaptureRow() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "Book Alpha\\nBook Beta",
        )
        val value = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                document,
                ":Book (\\w+)",
                SourceRuleContext(),
            ),
        ).value
        assertEquals(listOf("Book Alpha", "Alpha"), value)
    }

    @Test
    fun getElementRunsMultipleSegmentsAndPreservesNativeSelectorPayload() {
        val document = SourceDocument("https://reader.example/", """<main><div class="book"><a class="title">Alpha</a></div></main>""")
        val jsInputs = mutableListOf<Any?>()
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(script: String, content: Any?): EngineResult<Any?> { jsInputs += content; return EngineResult.Success(content) }
        }
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(document, "@CSS: div.book<js>identity</js>@XPath: //a[@class='title']/text()", context)
        val nodes = assertIs<EngineResult.Success<Any?>>(result).value
        assertEquals(1, jsInputs.size)
        assertIs<org.jsoup.select.Elements>(jsInputs.single())
        assertEquals(listOf("Alpha"), (nodes as List<org.seimicrawler.xpath.JXNode>).map { it.asString() })
    }

    @Test
    fun getElementEmptyXPathStagePreservesNullAndSkipsFollowingJavaScript() {
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(script: String, content: Any?): EngineResult<Any?> {
                javascriptCalls += script to content.toString()
                return EngineResult.Success("unexpected")
            }
        }
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            SourceDocument("https://reader.example/", "<main><h1>Alpha</h1></main>"),
            """@XPath:<js>@put:{"page":"page-rule"}return 'unexpected'</js>""",
            context,
        )

        assertEquals(null, assertIs<EngineResult.Success<Any?>>(result).value)
        assertEquals(emptyList(), context.javascriptCalls)
        assertEquals("chapter-2", context.variables["page"])
    }

    @Test
    fun getElementRunsPutForFollowingSegmentAfterNullIntermediate() {
        val calls = mutableListOf<Pair<String, Any?>>()
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(script: String, content: Any?): EngineResult<Any?> { calls += script to content; return EngineResult.Success(null) }
        }
        val original = "<main><h1>Alpha</h1></main>"
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(SourceDocument("https://reader.example/", original), """<js>return null</js>@put:{"page":"page-rule"}@XPath: //h1""", context)
        assertEquals(null, assertIs<EngineResult.Success<Any?>>(result).value)
        assertEquals<List<Pair<String, Any?>>>(listOf("return null" to original), calls)
        assertEquals("chapter-2", context.variables["page"])
    }
    @Test
    fun getElementUsesExplicitInitialPayloadAndOriginalPayloadForPut() {
        val raw = com.google.gson.Gson().fromJson<Any>("""{"book":{"title":"Alpha"}}""", Any::class.java)
        val initial = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(LegadoInitialPayload.linkedTreeMap(raw)).value
        val context = object : SourceRuleContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                nestedRuleInputs += rule to content
                return EngineResult.Success("stored")
            }
        }
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            SourceDocument("https://reader.example/", "ignored", initialPayload = initial),
            """@Json: $.book@put:{"page":"page-rule"}""",
            context,
        )
        val value = assertIs<EngineResult.Success<Any?>>(result).value
        assertEquals("Alpha", assertIs<Map<*, *>>(value)["title"])
        assertSame(raw, context.nestedRuleInputs.single().second)
    }

    @Test
    fun webJsGetElementUsesUpstreamGsonMapNumberAndStrictJsonSemantics() {
        val context = object : SourceRuleContext() {
            var response = """{"rank":1.0}"""
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success(response)
        }
        val document = SourceDocument("https://reader.example/", "<main/>")
        val parsed = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "@webjs:fetchBook",
            context,
        )
        val parsedMap = assertIs<Map<*, *>>(assertIs<EngineResult.Success<Any?>>(parsed).value)
        assertEquals(1L, parsedMap["rank"])
        assertEquals("com.google.gson.internal.LinkedTreeMap", parsedMap.javaClass.name)

        context.response = "{'rank':1}"
        val invalidLegacyJson = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "@webjs:fetchBook",
            context,
        )
        assertEquals(null, assertIs<EngineResult.Success<Any?>>(invalidLegacyJson).value)
    }

    @Test
    fun regexGetElementReturnsNullForNoMatchAndFailsOnNullOptionalCapture() {
        val context = SourceRuleContext()
        val noMatch = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            SourceDocument("https://reader.example/", "No title here"), ":Book (\\w+)", context,
        )
        assertEquals(null, assertIs<EngineResult.Success<Any?>>(noMatch).value)
        assertFailsWith<NullPointerException> {
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                SourceDocument("https://reader.example/", "Book"), ":Book(\\s+(Beta))?", context,
            )
        }
    }

    @Test
    fun getElementCombinesCssAndXPathBranchesWithUpstreamOrdering() {
        val document = SourceDocument(
            "https://reader.example/",
            """<main><div class="alpha">A1</div><div class="alpha">A2</div><div class="beta">B1</div></main>""",
        )
        val context = SourceRuleContext()

        val cssFallback = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                document,
                "@CSS: div.missing || div.alpha",
                context,
            ),
        ).value
        assertIs<org.jsoup.select.Elements>(cssFallback)
        assertEquals(listOf("A1", "A2"), (cssFallback as org.jsoup.select.Elements).map { it.text() })

        val cssInterleave = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                document,
                "@CSS: div.alpha %% div.beta",
                context,
            ),
        ).value
        assertIs<org.jsoup.select.Elements>(cssInterleave)
        assertEquals(listOf("A1", "B1", "A2"), (cssInterleave as org.jsoup.select.Elements).map { it.text() })

        val xpathFallback = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                document,
                "@XPath: //div[@class='missing'] || //div[@class='beta']",
                context,
            ),
        ).value
        assertIs<List<org.seimicrawler.xpath.JXNode>>(xpathFallback)
        assertEquals(listOf("B1"), (xpathFallback as List<org.seimicrawler.xpath.JXNode>).map { it.asElement().text() })

        val xpathInterleave = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                document,
                "@XPath: //div[@class='alpha'] %% //div[@class='beta']",
                context,
            ),
        ).value
        assertIs<List<org.seimicrawler.xpath.JXNode>>(xpathInterleave)
        assertEquals(
            listOf("A1", "B1", "A2"),
            (xpathInterleave as List<org.seimicrawler.xpath.JXNode>).map { it.asElement().text() },
        )
    }

    @Test
    fun getElementReplacementConvertsNativeSelectorResultsToString() {
        val document = SourceDocument(
            "https://reader.example/",
            """<main><div class="alpha">Alpha title</div></main>""",
        )
        val context = SourceRuleContext()

        val css = assertIs<String>(
            assertIs<EngineResult.Success<Any?>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                    document,
                    "@CSS: div.alpha##Alpha##Novel",
                    context,
                ),
            ).value,
        )
        assertEquals(true, css.contains("Novel"))
        assertEquals(false, css.contains("Alpha"))

        val xpath = assertIs<String>(
            assertIs<EngineResult.Success<Any?>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                    document,
                    "@XPath: //div[@class='alpha']##Alpha##Novel",
                    context,
                ),
            ).value,
        )
    }

    private open class SourceRuleContext : LegadoSourceRuleContext {
        override val sourceRuleParserSession = LegadoSourceRuleParser.Session()
        val variables = linkedMapOf<String, String>()
        val javascriptCalls = mutableListOf<Pair<String, String>>()
        val webJavaScriptCalls = mutableListOf<Pair<String, String>>()
        val nestedRuleInputs = mutableListOf<Pair<String, Any?>>()

        override fun getVariable(name: String): String = variables[name].orEmpty()
        override fun putVariable(name: String, value: String) {
            variables[name] = value
        }

        override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
            nestedRuleInputs += rule to content
            return when (rule) {
                "page-rule" -> EngineResult.Success("chapter-2")
                "@XPath: //a" -> EngineResult.Success("nested-rule-result")
                else -> EngineResult.Success("nested:$rule")
            }
        }

        override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
            javascriptCalls += script to content.toString()
            return EngineResult.Success("js:$script")
        }

        override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> {
            webJavaScriptCalls += script to content.toString()
            return EngineResult.Success("web:$script")
        }
    }

    @Test
    fun stickyRegexModeSurvivesDispatcherCallsWithinOneAnalyzeRuleContext() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<main><h1>Title</h1></main>",
        )
        val sameContext = SourceRuleContext()
        val collection = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            ":Book",
            sameContext,
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(collection).value)

        val inherited = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: //h1/text()",
            sameContext,
        )
        assertEquals(
            "@XPath: //h1/text()",
            assertIs<EngineResult.Success<String>>(inherited).value,
        )

        val freshContext = SourceRuleContext()
        val fresh = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: //h1/text()",
            freshContext,
        )
        assertEquals("Title", assertIs<EngineResult.Success<String>>(fresh).value)
    }

    @Test
    fun executesPutGetAndNestedRuleReferencesThroughTheIntegratedScalarDispatcher() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<main><h1>Book</h1></main>",
        )
        val context = SourceRuleContext()
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            """@put:{"page":"page-rule"}@get:{page}""",
            context,
        )
        assertEquals("chapter-2", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals("chapter-2", context.variables["page"])

        val nested = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "{{@XPath: //a}}",
            context,
        )
        assertEquals(
            "nested-rule-result",
            assertIs<EngineResult.Success<String>>(nested).value,
        )
    }

    @Test
    fun scalarJavaScriptNullRemainsNullAndSkipsLaterSelectorsAndReplacement() {
        val calls = mutableListOf<Pair<String, Any?>>()
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                calls += script to content
                return EngineResult.Success(null)
            }
        }
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/", "<main/>"),
            "<js>return null</js>##old##new@put:{\"page\":\"page-rule\"}@CSS: h1@text",
            context,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals<List<Pair<String, Any?>>>(listOf("return null" to "<main/>"), calls)
        assertEquals("chapter-2", context.variables["page"])
    }

    @Test
    fun scalarJavaScriptPreservesNativeObjectForTheNextJavaScriptStage() {
        val nativeValue = linkedMapOf<String, Any?>("title" to "Book", "count" to 2)
        val calls = mutableListOf<Pair<String, Any?>>()
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                calls += script to content
                return when (script) {
                    "produce" -> EngineResult.Success(nativeValue)
                    "consume" -> EngineResult.Success((content as Map<*, *>)["title"])
                    else -> EngineResult.Success(null)
                }
            }
        }
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/", "<main/>"),
            "<js>produce</js><js>consume</js>",
            context,
        )
        assertEquals("Book", assertIs<EngineResult.Success<String>>(result).value)
        assertSame(nativeValue, calls[1].second)
    }

    @Test
    fun dispatchesInlineJavaScriptAndWebJavaScriptOnlyThroughExplicitHostCallbacks() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<h1>Book</h1>",
        )
        val context = SourceRuleContext()
        val js = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "<js>return 'book'</js>",
            context,
        )
        assertEquals("js:return 'book'", assertIs<EngineResult.Success<String>>(js).value)
        assertEquals(listOf("return 'book'"), context.javascriptCalls.map { it.first })

        val webJs = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@webjs:document.title",
            context,
        )
        assertEquals("web:document.title", assertIs<EngineResult.Success<String>>(webJs).value)
        assertEquals(listOf("document.title"), context.webJavaScriptCalls.map { it.first })
    }

    @Test
    fun executesSequentialSourceRuleSegmentsAndPassesPreviousResultToNextScript() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<main><h1>Book title</h1></main>",
        )
        val context = SourceRuleContext()
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS: main > h1@text<js>append</js>",
            context,
        )
        assertEquals("js:append", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals("Book title", context.javascriptCalls.single().second)
    }

    @Test
    fun appliesDynamicSourceRuleReplacementAfterSelectorExtraction() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<h1>Old title</h1>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS: h1@text##Old##New",
            SourceRuleContext(),
        )
        assertEquals("New title", assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun keepsWebJsFailClosedWhenNoWebViewHostIsProvided() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/", "<h1>Book</h1>"),
            "@webjs:document.title",
            object : LegadoSourceRuleContext {
                override fun getVariable(name: String) = ""
                override fun putVariable(name: String, value: String) = Unit
                override fun evaluateNestedRule(rule: String, content: Any?) =
                    EngineResult.Success(rule)
                override fun evaluateJavaScript(script: String, content: Any?) =
                    EngineResult.Success(script)
            },
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun propagatesSourceRulePreparationAndScriptHostFailures() {
        val context = object : SourceRuleContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
                EngineResult.Failure(EngineErrorCode.PARSE, "nested rule failed")
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "script host disabled")
        }
        val nested = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/", "<h1>Book</h1>"),
            "{{@XPath: //missing}}",
            context,
        )
        assertEquals(EngineErrorCode.PARSE, assertIs<EngineResult.Failure>(nested).code)

        val script = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/", "<h1>Book</h1>"),
            "<js>return 1</js>",
            context,
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(script).code)
    }


    @Test
    fun collectionRootAppliesPutValuesButDoesNotExpandScalarMakeUpTokens() {
        val document = SourceDocument(
            url = "https://reader.example/catalog",
            body = "<ul><li>One</li><li>Two</li></ul>",
        )
        val context = SourceRuleContext()
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            """@put:{"page":"page-rule"}@CSS: ul > li""",
            context,
        )
        assertEquals(
            listOf("<li>One</li>", "<li>Two</li>"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
        assertEquals("chapter-2", context.variables["page"])
    }

    @Test
    fun collectionRootUsesOnlyJsonArrayScriptResultsAndPreservesWebJsGate() {
        val document = SourceDocument("https://reader.example/", "<ul><li>A</li></ul>")
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success("""["A","B"]""")
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success("""[{"title":"A"},{"title":"B"}]""")
        }
        val js = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            "@js:return ['A', 'B']",
            context,
        )
        assertEquals(
            listOf("A", "B"),
            assertIs<EngineResult.Success<List<String>>>(js).value,
        )
        val webJs = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            "@webjs:document.querySelectorAll('li')",
            context,
        )
        assertEquals(
            listOf("""{"title":"A"}""", """{"title":"B"}"""),
            assertIs<EngineResult.Success<List<String>>>(webJs).value,
        )
    }

    @Test
    fun collectionRootKeepsUpstreamGetElementsWithoutMakeUpOrReplacement() {
        val document = SourceDocument("https://reader.example/", "<ul><li>A</li></ul>")
        val context = SourceRuleContext()

        val variableToken = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            "@get:{token}",
            context,
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(variableToken).value)

        val dynamicInterpolation = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            "{{page + 1}}",
            context,
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(dynamicInterpolation).value)

        for (rule in listOf("@CSS: li##old##new", "@CSS: li##")) {
            val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
                document,
                rule,
                context,
            )
            assertEquals(
                listOf("<li>A</li>"),
                assertIs<EngineResult.Success<List<String>>>(result, "rule=$rule result=$result").value,
                rule,
            )
        }
    }
    @Test
    fun collectionRootRejectsNonArrayScriptResultsInsteadOfTreatingThemAsElements() {
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success("single-value")
        }
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            SourceDocument("https://reader.example/", "<main/>"),
            "@js:return 'single-value'",
            context,
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
    }


    @Test
    fun suffixOnlySegmentReplacesThePreviousJavaScriptResult() {
        val context = SourceRuleContext()
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/", "<main/>"),
            "<js>original</js>##js##done",
            context,
        )
        assertEquals("done:original", assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun integratedScalarSourceRuleSupportsJsonPathAndXPathStages() {
        val context = SourceRuleContext()
        val json = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument(
                "https://reader.example/books.json",
                """{"books":[{"name":"Alpha"}]}""",
                contentType = "application/json",
            ),
            "$.books[0].name",
            context,
            contentIsJson = true,
        )
        assertEquals("Alpha", assertIs<EngineResult.Success<String>>(json).value)

        val xpath = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument(
                "https://reader.example/book",
                "<main><h1>XPath title</h1></main>",
            ),
            "@XPath: //h1/text()",
            context,
        )
        assertEquals("XPath title", assertIs<EngineResult.Success<String>>(xpath).value)
    }


    @Test
    fun dispatchesAllInOneRegexSourceRulesWithoutFlatteningCaptureRows() {
        val document = SourceDocument(
            "https://reader.example/search",
            "Book 12; Book 34",
        )
        val rows = LegadoRuleExpressionDispatcher.evaluateSourceRuleRegexRows(
            document,
            """:(Book) (\d+)""",
            SourceRuleContext(),
        )
        assertEquals(
            listOf(
                listOf("Book 12", "Book", "12"),
                listOf("Book 34", "Book", "34"),
            ),
            assertIs<EngineResult.Success<List<List<String>>>>(rows).value,
        )
    }

    @Test
    fun regexCollectionSourceRuleAppliesPutValuesAndRejectsUnsupportedShapes() {
        val document = SourceDocument(
            "https://reader.example/search",
            "Book 12; Book 34",
        )
        val context = SourceRuleContext()
        val rows = LegadoRuleExpressionDispatcher.evaluateSourceRuleRegexRows(
            document,
            """:@put:{"page":"page-rule"}Book (\d+)""",
            context,
        )
        assertEquals(
            listOf(listOf("Book 12", "12"), listOf("Book 34", "34")),
            assertIs<EngineResult.Success<List<List<String>>>>(rows).value,
        )
        assertEquals("chapter-2", context.variables["page"])

        val wrongMode = LegadoRuleExpressionDispatcher.evaluateSourceRuleRegexRows(
            document,
            "@CSS: book",
            SourceRuleContext(),
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(wrongMode).code,
        )
    }


    @Test
    fun regexCollectionRowsKeepMakeUpTokensAndReplacementSuffixLiteral() {
        val literal = LegadoRuleExpressionDispatcher.evaluateSourceRuleRegexRows(
            SourceDocument("https://reader.example/search", """Book$1"""),
            """:Book\$1""",
            SourceRuleContext(),
        )
        assertEquals(
            listOf(listOf("Book$1")),
            assertIs<EngineResult.Success<List<List<String>>>>(literal).value,
        )

        val suffix = LegadoRuleExpressionDispatcher.evaluateSourceRuleRegexRows(
            SourceDocument("https://reader.example/search", "Book 12##foo##bar"),
            """:Book (\d+)##foo##bar""",
            SourceRuleContext(),
        )
        assertEquals(
            listOf(listOf("Book 12##foo##bar", "12")),
            assertIs<EngineResult.Success<List<List<String>>>>(suffix).value,
        )
    }

    @Test
    fun sourceRuleRegexRowsUsePinnedLiteralAndAndStageSplitting() {
        val document = SourceDocument(
            "https://reader.example/search",
            "Book 12; Book 34",
        )
        val chained = LegadoRuleExpressionDispatcher.evaluateSourceRuleRegexRows(
            document,
            """:Book (\d+) && (\d+)""",
            SourceRuleContext(),
        )
        assertEquals(
            listOf(listOf("12", "12"), listOf("34", "34")),
            assertIs<EngineResult.Success<List<List<String>>>>(chained).value,
        )

        val characterClassIntersection = LegadoRuleExpressionDispatcher.evaluateSourceRuleRegexRows(
            SourceDocument("https://reader.example/", "abcxyz"),
            """:[a-z&&[^m-p]]+""",
            SourceRuleContext(),
        )
        assertEquals(
            EngineErrorCode.PARSE,
            assertIs<EngineResult.Failure>(characterClassIntersection).code,
        )
    }


    @Test
    fun SourceRuleCssHrefExtractionReturnsRawAttributeAndLeavesUrlResolutionToAnalyzeUrl() {
        val document = SourceDocument(
            url = "https://reader.example/catalog",
            body = """<a class="book" href="/book/1">One</a><a class="book" href="/book/2">Two</a>""",
        )
        val values = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@CSS: a.book@href",
        )
        assertEquals(
            listOf("/book/1", "/book/2"),
            assertIs<EngineResult.Success<List<String>>>(values).value,
        )

        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS: a.book@href",
            SourceRuleContext(),
        )
        assertEquals(
            "/book/1\n/book/2",
            assertIs<EngineResult.Success<String>>(scalar).value,
        )

        // The older generic CSS adapter keeps its optional URL-normalizing mode.
        assertEquals(
            listOf("https://reader.example/book/1", "https://reader.example/book/2"),
            assertIs<EngineResult.Success<List<String>>>(
                CssRuleEvaluator.evaluate(document, "a.book@href"),
            ).value,
        )
    }


    @Test
    fun scalarSourceRuleJoinsCssXPathAndJsonPathListsWithUpstreamNewlines() {
        val context = SourceRuleContext()
        val html = SourceDocument(
            "https://reader.example/",
            "<main><h1>A</h1><h1>B</h1><p>A</p><p>B</p></main>",
        )
        val css = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "@CSS: h1@text",
            context,
        )
        assertEquals("A\nB", assertIs<EngineResult.Success<String>>(css).value)

        val xpath = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "@XPath: //p/text()",
            context,
        )
        assertEquals("A\nB", assertIs<EngineResult.Success<String>>(xpath).value)

        val json = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument(
                "https://reader.example/list.json",
                """{"items":[{"name":"A"},{"name":"B"}]}""",
                contentType = "application/json",
            ),
            "$.items[*].name",
            context,
            contentIsJson = true,
        )
        assertEquals("A\nB", assertIs<EngineResult.Success<String>>(json).value)
    }


    @Test
    fun preservesExplicitCssModeInsteadOfTreatingItAsDefaultChainedGrammar() {
        val document = SourceDocument(
            "https://reader.example/book",
            """<div class="book"><a class="title">Book title</a></div>""",
        )
        val defaultMode = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "div.book@a.title@text",
            SourceRuleContext(),
        )
        assertEquals("Book title", assertIs<EngineResult.Success<String>>(defaultMode).value)

        val explicitCss = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS: div.book@a.title@text",
            SourceRuleContext(),
        )
        assertIs<EngineResult.Failure>(explicitCss)

        val resolved = assertIs<EngineResult.Success<ResolvedLegadoRuleExpression>>(
            LegadoRuleExpressionDispatcher.resolveSourceRule("@CSS: div.book"),
        ).value
        assertEquals(true, resolved.directCss)
    }


    @Test
    fun scalarSourceRuleRunsUpstreamEmbeddedJsonPathInterpolation() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument(
                "https://reader.example/book.json",
                """{"book":{"title":"Alpha","author":"Writer"}}""",
                contentType = "application/json",
            ),
            "Book: {\$.book.title} by {\$.book.author}",
            SourceRuleContext(),
            contentIsJson = true,
        )
        assertEquals("Book: Alpha by Writer", assertIs<EngineResult.Success<String>>(result).value)
    }


    @Test
    fun blankSourceRuleScalarAndCollectionEntrypointsReturnEmptyResults() {
        val document = SourceDocument("https://reader.example/", "<main/>")
        val context = SourceRuleContext()
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(document, ""),
            ).value,
        )
        assertEquals(
            "",
            assertIs<EngineResult.Success<String>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleString(document, "", context),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(document, ""),
            ).value,
        )
    }


    @Test
    fun scalarContextExplicitCssEmptyRuleReturnsElementData() {
        val document = SourceDocument(
            "https://reader.example/",
            "<script>/cover.jpg</script><p>Visible</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS:",
            SourceRuleContext(),
        )
        assertEquals(
            "/cover.jpg",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun forcedDefaultEmptySourceRuleUrlReturnsBaseUrlInsteadOfFirstContentLine() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            SourceDocument(
                "https://reader.example/",
                "<p>first content line</p>\n<p>second content line</p>",
            ),
            "@@",
            baseUrl = "https://reader.example/book",
            redirectUrl = null,
        )
        assertEquals(
            "https://reader.example/book",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun scalarSourceRuleCssRequiresAnExplicitValueSuffixLikeUpstream() {
        val document = SourceDocument(
            "https://reader.example/",
            """<div class="book">Book title</div>""",
        )
        val defaultBare = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "div.book",
            SourceRuleContext(),
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(defaultBare).value)

        val explicitCssBare = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS: div.book",
            SourceRuleContext(),
        )
        assertIs<EngineResult.Failure>(explicitCssBare)

        // Generic CSS helper keeps its older convenience behavior.
        assertEquals(
            listOf("Book title"),
            assertIs<EngineResult.Success<List<String>>>(
                CssRuleEvaluator.evaluate(document, "div.book"),
            ).value,
        )
    }


    @Test
    fun scalarPutRulesUseOriginalDocumentWhileLaterStagesUseCurrentContent() {
        val original = "<main><h1>Book title</h1></main>"
        val document = SourceDocument(
            url = "https://reader.example/",
            body = original,
        )
        val context = SourceRuleContext()

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            """@CSS: main > h1@text<js>append</js>@put:{"page":"page-rule"}@CSS: body@text""",
            context,
        )

        assertEquals("js:append", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals(original, context.nestedRuleInputs.single().second)
        assertEquals("chapter-2", context.variables["page"])
    }

    @Test
    fun scalarStringDispatcherUnescapesHtml4EntitiesAfterTheFullRuleChain() {
        val document = SourceDocument(
            url = "https://reader.example/detail",
            body = "<h1>Tom &amp;amp; Jerry &#x4E2D;</h1>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = "@CSS: h1@text",
            context = object : LegadoSourceRuleContext {
                override fun getVariable(name: String) = ""
                override fun putVariable(name: String, value: String) = Unit
                override fun evaluateNestedRule(rule: String, content: Any?) =
                    EngineResult.Success("")
                override fun evaluateJavaScript(script: String, content: Any?) =
                    EngineResult.Success("")
            },
        )
        assertEquals(
            "Tom & Jerry 中",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }


    @Test
    fun allInOneRegexModeIsUsedByGetElementAndCollectionButNotGetString() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "chapter 123",
        )
        val context = SourceRuleContext()

        val scalarString = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            ":(\\d+)",
            context,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(scalarString).value)

        val scalarElement = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            ":(\\d+)",
            context,
        )
        assertEquals(
            listOf("123", "123"),
            assertIs<EngineResult.Success<Any?>>(scalarElement).value,
        )

        val collection = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            ":(\\d+)",
            context,
        )
        assertEquals(
            listOf(listOf("123", "123")),
            assertIs<EngineResult.Success<List<Any>>>(collection).value,
        )

        // The same AnalyzeRule context keeps isRegex=true for later getString calls.
        val inheritedString = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: //div",
            context,
        )
        assertEquals(
            "@XPath: //div",
            assertIs<EngineResult.Success<String>>(inheritedString).value,
        )
    }

    @Test
    fun scalarDispatcherPreservesUpstreamJsWebJsOverlapOrder() {
        val jsCalls = mutableListOf<Pair<String, Any?>>()
        val webCalls = mutableListOf<Pair<String, Any?>>()
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                jsCalls += script to content
                return EngineResult.Success("from-js")
            }

            override fun evaluateWebJavaScript(
                script: String,
                content: Any?,
            ): EngineResult<String> {
                webCalls += script to content
                return EngineResult.Success("from-web:$script")
            }
        }
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/", "<main/>"),
            "@js:alpha@webjs:bravo",
            context,
        )
        assertEquals("from-web:bravo", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals<List<Pair<String, Any?>>>(listOf("alpha@webjs:bravo" to "<main/>"), jsCalls)
        assertEquals<List<Pair<String, Any?>>>(listOf("bravo" to "from-js"), webCalls)
    }


    @Test
    fun getStringCacheHitKeepsOriginalModeAfterGetElementSetsStickyRegex() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<span>cached</span><p>fresh</p>cache",
        )
        val context = SourceRuleContext()

        val first = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: //span/text()",
            context,
        )
        assertEquals("cached", assertIs<EngineResult.Success<String>>(first).value)

        assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                document,
                ":cache",
                context,
            ),
        )

        // Same stringRuleCache key: the first XPath parse remains cached.
        val cachedHit = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: //span/text()",
            context,
        )
        assertEquals("cached", assertIs<EngineResult.Success<String>>(cachedHit).value)

        // New key: sticky isRegex now wins over the @XPath prefix.
        val cacheMiss = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: //p/text()",
            context,
        )
        assertEquals("@XPath: //p/text()", assertIs<EngineResult.Success<String>>(cacheMiss).value)
    }


    @Test
    fun scalarStringPassesContentJsonModeIntoPutRuleNestedStringCache() {
        val document = SourceDocument(
            "https://reader.example/",
            """{"items":"json-value"}""",
        )
        val nestedModes = mutableListOf<LegadoRuleMode>()
        val context = object : SourceRuleContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                nestedModes += sourceRuleParserSession
                    .splitSourceRuleCacheString(rule)
                    .single()
                    .mode
                return EngineResult.Success("put-value")
            }
        }

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            """@put:{"token":"items"}{{dynamic}}""",
            context,
            contentIsJson = true,
        )

        assertEquals(listOf(LegadoRuleMode.JSON), nestedModes)
        assertEquals("put-value", context.variables["token"])
        assertEquals("js:dynamic", assertIs<EngineResult.Success<String>>(result).value)
    }


    @Test
    fun scalarStringPassesTypedOriginalInitialPayloadToPutRuleCallback() {
        val original = com.google.gson.internal.LinkedTreeMap<String, Any?>().apply {
            put("source", "original")
        }
        val observedContent = mutableListOf<Any?>()
        val context = object : SourceRuleContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                observedContent += content
                return EngineResult.Success("put-value")
            }
        }
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<body>display body</body>",
            initialPayload = LegadoInitialPayload.LinkedTreeMapPayload(original),
        )

        LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            """@XPath: //a@put:{"saved":"@XPath: //a"}""",
            context,
        )

        assertEquals(0, observedContent.size)
        assertEquals(null, context.variables["saved"])
    }

    @Test
    fun nestedGetStringUnescapesBeforeOuterScalarStringUnescape() {
        val observed = mutableListOf<Pair<String, Any?>>()
        val context = object : SourceRuleContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                observed += rule to content
                // Nested getString(ruleList) defaults to isUrl=false, unescape=true.
                return EngineResult.Success(LegadoAnalyzeRuleUrl.unescapeHtml4("&amp;lt;"))
            }
        }
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<main><span>value</span></main>",
        )

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "{{@XPath: //span}}",
            context,
        )

        // The nested getString returns &lt; after its own unescape; outer getString
        // performs its separate final unescape and therefore returns <.
        assertEquals("<", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals<List<Pair<String, Any?>>>(listOf("@XPath: //span" to document.body), observed)
    }

    @Test
    fun nestedRuleUrlUsesNestedDefaultModeAndOuterFirstHrefResolution() {
        val observedContent = mutableListOf<Any?>()
        val context = object : SourceRuleContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                observedContent += content
                // Nested getString(ruleList) returns a selector expression; it is
                // not URL-normalized. The outer Default URL stage selects only href #1.
                return EngineResult.Success("@CSS: a@href")
            }
        }
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = """
                <div class="rule">selector placeholder</div>
                <a href="/book/first?a=1&amp;amp;b=2">First</a>
                <a href="/book/second">Second</a>
            """.trimIndent(),
        )

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = document,
            sourceRule = "{{@XPath: //div[@class='rule']/text()}}",
            baseUrl = "https://reader.example/base/",
            redirectUrl = URL("https://reader.example/search/page"),
            context = context,
        )

        assertEquals(
            "https://reader.example/search/@CSS: a@href",
            assertIs<EngineResult.Success<String>>(result).value,
        )
        assertEquals<List<Any?>>(listOf(document.body), observedContent)
    }

    @Test
    fun scalarUrlModeUsesFirstDefaultSelectorValueWhileStringModeJoinsAll() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = """
                <a href="/book/first">First</a>
                <a href="/book/second">Second</a>
            """.trimIndent(),
        )
        val urlContext = SourceRuleContext()
        val url = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = document,
            sourceRule = "@CSS: a@href",
            baseUrl = null,
            redirectUrl = URL("https://reader.example/search/page"),
            context = urlContext,
        )
        val string = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = "a@href",
            SourceRuleContext(),
        )

        assertEquals(
            "https://reader.example/book/first",
            assertIs<EngineResult.Success<String>>(url).value,
        )
        assertEquals(
            "/book/first\n/book/second",
            assertIs<EngineResult.Success<String>>(string).value,
        )
    }

    @Test
    fun scalarUrlModeKeepsXPathGetStringJoiningInsteadOfDefaultGetString0() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = """
                <a href="/book/first">First</a>
                <a href="/book/second">Second</a>
            """.trimIndent(),
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = document,
            sourceRule = "@XPath: //a/@href",
            baseUrl = null,
            redirectUrl = null,
            context = SourceRuleContext(),
        )

        // AnalyzeRule uses getString0 only for Default mode; XPath still uses
        // getString and therefore joins all selected values before URL handling.
        assertEquals(
            "/book/first\n/book/second",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun staticXPathUrlModeKeepsGetStringJoiningWithoutHostContext() {
        val document = SourceDocument(
            url = "https://reader.example/search",
            body = """
                <a href="/book/first">First</a>
                <a href="/book/second">Second</a>
            """.trimIndent(),
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = document,
            sourceRule = "@XPath: //a/@href",
            baseUrl = null,
            redirectUrl = null,
        )

        assertEquals(
            "/book/first\n/book/second",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun collectionCombinationSkipsEmptyBranchesThroughSharedResultReducer() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<ul><li>A</li></ul><ol><li>B</li></ol>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "@CSS: .missing && ol > li",
        )

        assertEquals(
            listOf("<li>B</li>"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun webJsGetElementMalformedOrNonObjectJsonMatchesUpstreamNullResult() {
        val context = object : SourceRuleContext() {
            var response = "not-json"
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success(response)
        }
        val document = SourceDocument("https://reader.example/", "<main/>")

        val malformed = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "@webjs:fetchBook",
            context,
        )
        assertEquals(null, assertIs<EngineResult.Success<Any?>>(malformed).value)

        context.response = "[]"
        val arrayRoot = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "@webjs:fetchBook",
            context,
        )
        assertEquals(null, assertIs<EngineResult.Success<Any?>>(arrayRoot).value)

        context.response = "null"
        val jsonNull = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "@webjs:fetchBook",
            context,
        )
        assertEquals(null, assertIs<EngineResult.Success<Any?>>(jsonNull).value)
    }

    @Test
    fun getElementAppliesReplacementToStringifiedNativeAndNullResults() {
        val document = SourceDocument(
            "https://reader.example/book.json",
            """{"book":{"title":"Alpha Alpha"}}""",
            contentType = "application/json",
        )
        val context = SourceRuleContext()

        val global = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "@Json: $.book.title##Alpha##Beta",
            context,
            contentIsJson = true,
        )
        assertEquals("Beta Beta", assertIs<EngineResult.Success<Any?>>(global).value)

        val first = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "@Json: $.book.title##Alpha##Beta###",
            context,
            contentIsJson = true,
        )
        // Upstream first-match replacement returns only the replaced match, not the suffix.
        assertEquals("Beta", assertIs<EngineResult.Success<Any?>>(first).value)

        val missing = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "@Json: $.missing##null##was-null",
            context,
            contentIsJson = true,
        )
        assertIs<EngineResult.Failure>(missing)
    }

    @Test
    fun getElementPropagatesUpstreamRegexNullCaptureException() {
        kotlin.test.assertFailsWith<NullPointerException> {
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                SourceDocument("https://reader.example/", "book"),
                ":(a)?book",
                SourceRuleContext(),
            )
        }
    }



    @Test
    fun forcedDefaultCssModeSurvivesOuterAndInnerCombinedBranches() {
        val document = SourceDocument(
            url = "https://reader.example/catalog",
            body = """
                <main>
                  <div class="book">Alpha</div>
                  <div class="book">Beta</div>
                </main>
            """.trimIndent(),
        )

        // The outer @@ declaration must override JSON content mode and remain
        // the single mode decision for every scalar combination branch.
        val outerScalar = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "@@div.missing@text || div.book@text",
            contentIsJson = true,
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(outerScalar).value,
        )

        val outerContextScalar = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document,
            "@@div.missing@text || div.book@text",
            SourceRuleContext(),
            contentIsJson = true,
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>?>>(outerContextScalar).value,
        )

        val outerCollection = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            "@@div.missing || div.book",
            contentIsJson = true,
        )
        assertEquals(
            listOf("<div class=\"book\">Alpha</div>", "<div class=\"book\">Beta</div>"),
            assertIs<EngineResult.Success<List<String>>>(outerCollection).value,
        )

        val outerPipeline = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline(
            document,
            "@@div.missing || div.book",
            SourceRuleContext(),
            contentIsJson = true,
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<Any>>>(outerPipeline).value.map {
                (it as org.jsoup.nodes.Element).text()
            },
        )
        val outerElement = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "@@div.missing || div.book",
            SourceRuleContext(),
            contentIsJson = true,
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<org.jsoup.select.Elements>(
                assertIs<EngineResult.Success<Any?>>(outerElement).value,
            ).map { it.text() },
        )

        // A branch-local @@ is only a RuleAnalyzer root marker; it does not
        // create a second mode declaration, and is trimmed before CSS dispatch.
        val innerScalar = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            "div.missing@text || @@div.book@text",
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(innerScalar).value,
        )

        val innerCollection = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline(
            document,
            "div.missing || @@div.book",
            SourceRuleContext(),
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<Any>>>(innerCollection).value.map {
                (it as org.jsoup.nodes.Element).text()
            },
        )

        val innerElement = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document,
            "div.missing || @@div.book",
            SourceRuleContext(),
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<org.jsoup.select.Elements>(
                assertIs<EngineResult.Success<Any?>>(innerElement).value,
            ).map { it.text() },
        )
    }


    @Test
    fun jsonSourceRulePreservesStringListListAndObjectResultShapes() {
        val document = SourceDocument(
            url = "https://reader.example/results.json",
            body = """{"nil":null,"count":7,"object":{"name":"A"},"items":[{"name":"B"},null,2]}""",
            contentType = "application/json",
        )
        val context = SourceRuleContext()

        assertEquals(
            listOf("null"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(document, "@Json: $.nil"),
            ).value,
        )
        assertEquals(
            listOf("7"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(document, "@Json: $.count"),
            ).value,
        )
        assertEquals(
            listOf("{name=A}"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(document, "@Json: $.object"),
            ).value,
        )
        assertEquals(
            listOf("{name=B}", "null", "2"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(document, "@Json: $.items"),
            ).value,
        )

        assertEquals(
            null,
            assertIs<EngineResult.Success<Any?>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(document, "@Json: $.nil", context),
            ).value,
        )
        assertEquals(
            7,
            assertIs<EngineResult.Success<Any?>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(document, "@Json: $.count", context),
            ).value,
        )
        assertEquals(
            "A",
            assertIs<Map<*, *>>(
                assertIs<EngineResult.Success<Any?>>(
                    LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(document, "@Json: $.object", context),
                ).value,
            )["name"],
        )

        val list = assertIs<EngineResult.Success<List<Any>>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline(document, "@Json: $.items", context),
        ).value
        assertEquals(2, list.size)
        assertEquals("B", assertIs<Map<*, *>>(list[0])["name"])
        assertEquals(2, list[1])
        for (path in listOf("$.nil", "$.count", "$.object")) {
            assertEquals(
                emptyList(),
                assertIs<EngineResult.Success<List<Any>>>(
                    LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline(
                        document,
                        "@Json: $path",
                        context,
                    ),
                ).value,
                path,
            )
        }
    }


    @Test
    fun sourceRuleNestedJsonGetStringSupportsAndOrAndUpstreamFallback() {
        val document = SourceDocument(
            url = "https://reader.example/nested.json",
            body = """{"book":{"title":"Alpha","author":"Writer","subtitle":null},"books":[{"name":"A"},{"name":"B"}]}""",
            contentType = "application/json",
        )
        val context = SourceRuleContext()

        val nestedOr = "Book: {$.missing.title || $.book.title}"
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRule(
                    document,
                    nestedOr,
                    contentIsJson = true,
                ),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>?>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
                    document,
                    nestedOr,
                    context,
                    contentIsJson = true,
                ),
            ).value,
        )

        val nestedAnd = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "Book: {$.book.title && $.book.author}",
            context,
            contentIsJson = true,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(nestedAnd).value)

        val nestedList = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "Books: {$.books[*].name}",
            context,
            contentIsJson = true,
        )
        assertEquals("Books: A\nB", assertIs<EngineResult.Success<String>>(nestedList).value)

        val nestedNull = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "Null: {$.book.subtitle}",
            context,
            contentIsJson = true,
        )
        assertEquals("Null: null", assertIs<EngineResult.Success<String>>(nestedNull).value)

        val missingAndResolved = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "Book: {$.missing.title} / {$.book.title}",
            context,
            contentIsJson = true,
        )
        assertEquals(
            "Book: {$.missing.title} / Alpha",
            assertIs<EngineResult.Success<String>>(missingAndResolved).value,
        )

        val missingOnly = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "Book: {$.missing.title}",
            context,
            contentIsJson = true,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(missingOnly).value)

        // Upstream nested getString splits only && and ||; %% remains part of
        // the nested JSONPath text and therefore does not produce a value.
        val nestedPercent = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "Book: {$.missing.title %% $.book.title}",
            context,
            contentIsJson = true,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(nestedPercent).value)

        val malformedEmbedded = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "Book: {$.missing.title",
            context,
            contentIsJson = true,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(malformedEmbedded).value)
    }


    @Test
    fun jsonGetStringAndGetStringListUseDifferentTopLevelOperators() {
        val document = SourceDocument(
            url = "https://reader.example/operators.json",
            body = """{"first":["A","B"],"second":["C","D"],"empty":[]}""",
            contentType = "application/json",
        )
        val context = SourceRuleContext()
        val rule = "@Json: $.first %% $.second"

        val scalarPercent = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            rule,
            context,
            contentIsJson = false,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(scalarPercent).value)

        val listPercent = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document,
            rule,
            context,
            contentIsJson = false,
        )
        assertEquals(
            listOf("A", "C", "B", "D"),
            assertIs<EngineResult.Success<List<String>?>>(listPercent).value,
        )

        val scalarOr = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@Json: $.empty || $.second",
            context,
            contentIsJson = false,
        )
        assertEquals("C\nD", assertIs<EngineResult.Success<String>>(scalarOr).value)

        val scalarAnd = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@Json: $.first && $.second",
            context,
            contentIsJson = false,
        )
        assertEquals("A\nB\nC\nD", assertIs<EngineResult.Success<String>>(scalarAnd).value)

        val baseUrl = "https://reader.example/search"
        val staticUrl = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document,
            "@Json: $.missing %% $.first",
            baseUrl = baseUrl,
            redirectUrl = null,
            contentIsJson = false,
            context = null,
        )
        assertEquals(baseUrl, assertIs<EngineResult.Success<String>>(staticUrl).value)
    }

    @Test
    fun jsonPathGetStringIgnoresPercentPercentWhileGetStringListInterleavesIt() {
        val document = SourceDocument(
            url = "https://reader.example/combined.json",
            body = """{"left":[{"name":"L1"},{"name":"L2"}],"right":[{"name":"R1"},{"name":"R2"}]}""",
            contentType = "application/json",
        )
        val rule = "$.left[*].name %% $.right[*].name"

        // AnalyzeByJsonPath.getString splits only && and ||. %% remains part of
        // the single JSONPath expression and the upstream read failure defaults to "".
        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            rule,
            SourceRuleContext(),
            contentIsJson = true,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(scalar).value)

        // getStringList additionally splits %% and interleaves branch values by row.
        val list = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document,
            rule,
            SourceRuleContext(),
            contentIsJson = true,
        )
        assertEquals(
            listOf("L1", "R1", "L2", "R2"),
            assertIs<EngineResult.Success<List<String>?>>(list).value,
        )
    }

    @Test
    fun xpathScalarGetStringExcludesPercentPercentButStringListInterleavesIt() {
        val document = SourceDocument(
            url = "https://reader.example/xpath",
            body = """
                <div><p class="left">L1</p><p class="left">L2</p></div>
                <div><p class="right">R1</p><p class="right">R2</p></div>
            """.trimIndent(),
        )
        val context = SourceRuleContext()
        val percentRule = "@XPath: //p[@class='left']/text() %% //p[@class='right']/text()"

        val scalarAnd = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: //p[@class='left']/text() && //p[@class='right']/text()",
            context,
        )
        assertEquals("L1\nL2\nR1\nR2", assertIs<EngineResult.Success<String>>(scalarAnd).value)

        val scalarOr = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: //p[@class='missing']/text() || //p[@class='right']/text()",
            context,
        )
        assertEquals("R1\nR2", assertIs<EngineResult.Success<String>>(scalarOr).value)

        val scalarPercent = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            percentRule,
            context,
        )
        assertTrue(
            scalarPercent is EngineResult.Failure ||
                (scalarPercent as EngineResult.Success<String?>).value.isNullOrEmpty(),
            "XPath scalar getString must not split %% into list branches",
        )

        val list = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document,
            percentRule,
            context,
        )
        assertEquals(
            listOf("L1", "R1", "L2", "R2"),
            assertIs<EngineResult.Success<List<String>?>>(list).value,
        )

        val baseUrl = "https://reader.example/base"
        val contextUrl = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document,
            percentRule,
            baseUrl,
            null,
            context = context,
        )
        assertTrue(
            contextUrl is EngineResult.Failure ||
                (contextUrl as EngineResult.Success<String>).value == baseUrl,
            "context scalar URL XPath must retain getString rather than getStringList semantics",
        )

        val staticUrl = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document,
            percentRule,
            baseUrl,
            null,
        )
        assertTrue(
            staticUrl is EngineResult.Failure ||
                (staticUrl as EngineResult.Success<String>).value == baseUrl,
            "static scalar URL XPath must retain getString rather than getStringList semantics",
        )
    }

    @Test
    fun emptyDefaultCssScalarResultStopsLaterStagesButUrlModeKeepsGetString0Fallback() {
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = "<main><h1>Present</h1></main>",
        )
        val context = SourceRuleContext()

        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS: .missing@text<js>shouldNotRun</js>",
            context,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(scalar).value)
        assertEquals(
            emptyList(),
            context.javascriptCalls,
            "AnalyzeByJSoup.getString returns null for an empty getStringList; later stages must be skipped",
        )

        val baseUrl = "https://reader.example/base/"
        val urlModeContext = SourceRuleContext()
        LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS: .missing@text<js>shouldRun</js>",
            urlModeContext,
            isUrl = true,
            baseUrl = baseUrl,
        )
        assertEquals(
            listOf("shouldRun"),
            urlModeContext.javascriptCalls.map { it.first },
            "getString0 returns an empty string, not null, so URL-mode stages continue",
        )

        val url = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrl(
            document = document,
            sourceRule = "@CSS: .missing@text",
            baseUrl = baseUrl,
            redirectUrl = null,
            context = SourceRuleContext(),
        )
        assertEquals(baseUrl, assertIs<EngineResult.Success<String>>(url).value)
    }

    @Test
    fun scalarModeEmptyAndNullResultsKeepModeSpecificNextStageGates() {
        val html = SourceDocument(
            url = "https://reader.example/modes",
            body = "<main><p class='present'>Present</p></main>",
        )

        val xpathContext = SourceRuleContext()
        val xpath = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "@XPath: //p[@class='missing']/text()<js>afterXPath</js>",
            xpathContext,
        )
        assertEquals("js:afterXPath", assertIs<EngineResult.Success<String>>(xpath).value)
        assertEquals(listOf("afterXPath"), xpathContext.javascriptCalls.map { it.first })

        val jsonContext = SourceRuleContext()
        val json = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument(
                "https://reader.example/modes.json",
                """{"present":"value"}""",
                contentType = "application/json",
            ),
            "$.missing<js>afterJson</js>",
            jsonContext,
            contentIsJson = true,
        )
        assertEquals("js:afterJson", assertIs<EngineResult.Success<String>>(json).value)
        assertEquals(listOf("afterJson"), jsonContext.javascriptCalls.map { it.first })

        val jsCalls = mutableListOf<String>()
        val nullJsContext = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                jsCalls += script
                return EngineResult.Success(if (script == "returnNull") null else "unexpected")
            }
        }
        val nullJs = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "<js>returnNull</js><js>mustNotRun</js>",
            nullJsContext,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(nullJs).value)
        assertEquals(listOf("returnNull"), jsCalls)

        val webContext = object : SourceRuleContext() {
            override fun evaluateWebJavaScript(
                script: String,
                content: Any?,
            ): EngineResult<String> = EngineResult.Success("")
        }
        val web = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "@webjs:empty<js>afterWebJs</js>",
            webContext,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(web).value)
        assertTrue(webContext.javascriptCalls.isEmpty())
    }

    @Test
    fun scalarModeNullAndEmptyResultsKeepTheirOwnNextStageSemantics() {
        val document = SourceDocument(
            "https://reader.example/",
            """{"book":{"name":"Book"}}<main><p>Present</p></main>""",
        )
        val jsCalls = mutableListOf<Pair<String, Any?>>()
        val webCalls = mutableListOf<Pair<String, Any?>>()
        val nestedCalls = mutableListOf<Pair<String, Any?>>()
        val puts = linkedMapOf<String, String>()
        val context = object : SourceRuleContext() {
            override fun getVariable(name: String) = puts[name].orEmpty()
            override fun putVariable(name: String, value: String) {
                puts[name] = value
            }
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                nestedCalls += rule to content
                return EngineResult.Success("stored")
            }
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success("legacy:$script")
            override fun evaluateJavaScriptResult(script: String, content: Any?): EngineResult<Any?> {
                jsCalls += script to content
                return when (script) {
                    "null-result" -> EngineResult.Success<Any?>(null)
                    "empty-result" -> EngineResult.Success<Any?>("")
                    else -> EngineResult.Success<Any?>("js:$script")
                }
            }
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> {
                webCalls += script to content
                return EngineResult.Success("")
            }
        }

        val css = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS: .missing@text<js>after-css</js>",
            context,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(css).value)
        assertEquals(emptyList<Pair<String, Any?>>(), jsCalls, "CSS getString with no matches produces a null intermediate")

        val emptyCssRule = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS: <js>after-empty-css</js>",
            context,
        )
        assertEquals("js:after-empty-css", assertIs<EngineResult.Success<String>>(emptyCssRule).value)
        assertEquals(listOf<Pair<String, Any?>>("after-empty-css" to ""), jsCalls, "an empty CSS rule is an empty string, not null")

        val emptyXPathRule = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: <js>after-empty-xpath</js>",
            context,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(emptyXPathRule).value)
        assertEquals(listOf<Pair<String, Any?>>("after-empty-css" to ""), jsCalls, "blank XPath returns null and skips only its following script")

        val xpath = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath: //missing/text()<js>after-xpath</js>",
            context,
        )
        assertEquals("js:after-xpath", assertIs<EngineResult.Success<String>>(xpath).value)
        assertEquals("after-xpath", jsCalls.last().first, "XPath empty selection is an empty string, not null")

        val json = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/data.json", """{"book":{"name":"Book"}}"""),
            "@Json: $.missing<js>after-json</js>",
            context,
        )
        assertEquals("js:after-json", assertIs<EngineResult.Success<String>>(json).value)
        assertEquals("after-json", jsCalls.last().first, "JSONPath read failure becomes an empty string")

        val jsonNullValue = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/data.json", """{"book":{"nil":null}}"""),
            "@Json: $.book.nil<js>after-json-null</js>",
            context,
        )
        assertEquals("js:after-json-null", assertIs<EngineResult.Success<String>>(jsonNullValue).value)
        assertEquals("null", jsCalls.last().second, "JSON null is stringified by upstream getString")

        val emptyJsonRule = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@Json: <js>after-empty-json-rule</js>",
            context,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(emptyJsonRule).value)
        assertTrue(
            jsCalls.none { it.first == "after-empty-json-rule" },
            "AnalyzeByJsonPath.getString returns null for an empty rule",
        )

        val jsNull = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "<js>null-result</js><js>after-js-null</js>",
            context,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(jsNull).value)
        assertEquals("null-result", jsCalls.last().first)
        assertTrue(jsCalls.none { it.first == "after-js-null" }, "a raw JS null stops later mode execution")

        val jsEmpty = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "<js>empty-result</js><js>after-js-empty</js>",
            context,
        )
        assertEquals("js:after-js-empty", assertIs<EngineResult.Success<String>>(jsEmpty).value)
        assertEquals("after-js-empty", jsCalls.last().first, "an empty JS string is not a null intermediate")

        val webEmpty = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@webjs:empty-result<js>after-web-empty</js>",
            context,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(webEmpty).value)
        assertEquals("empty-result", webCalls.last().first)
        assertTrue(jsCalls.none { it.first == "after-web-empty" }, "empty WebJS output stops later scalar execution")

        val regexContext = object : SourceRuleContext() {
            override val sourceRuleParserSession = LegadoSourceRuleParser.Session(initialIsRegex = true)
            override fun getVariable(name: String) = ""
            override fun putVariable(name: String, value: String) = Unit
            override fun evaluateNestedRule(rule: String, content: Any?) = EngineResult.Success(rule)
            override fun evaluateJavaScript(script: String, content: Any?) = EngineResult.Success("regex-next:$content")
        }
        val regex = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "literal-regex<js>after-regex</js>",
            regexContext,
        )
        assertEquals("regex-next:literal-regex", assertIs<EngineResult.Success<String>>(regex).value)

        val nullPutCalls = mutableListOf<String>()
        val nullPutContext = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(script: String, content: Any?): EngineResult<Any?> {
                nullPutCalls += script
                return if (script == "null-result") EngineResult.Success<Any?>(null)
                else EngineResult.Success<Any?>("unexpected")
            }
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                nestedCalls += rule to content
                return EngineResult.Success("put-value")
            }
        }
        val nullWithPut = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            """<js>null-result</js>@put:{"after":"page-rule"}<js>must-not-run</js>""",
            nullPutContext,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(nullWithPut).value)
        assertEquals(listOf("null-result"), nullPutCalls)
        assertEquals("put-value", nullPutContext.getVariable("after"))
        assertTrue(nestedCalls.any { it.first == "page-rule" }, "later @put still prepares after a null stage")
    }

    @Test
    fun blankJsWebJsAndRegexRulesWithReplacementSkipModeExecution() {
        val document = SourceDocument("https://reader.example/", "old")
        val jsCalls = mutableListOf<String>()
        val webCalls = mutableListOf<String>()
        val jsContext = object : SourceRuleContext() {
            override fun getVariable(name: String) = ""
            override fun putVariable(name: String, value: String) = Unit
            override fun evaluateNestedRule(rule: String, content: Any?) = EngineResult.Success(rule)
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                jsCalls += script
                return EngineResult.Success("script-ran")
            }
        }
        val js = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@js:##old##new",
            jsContext,
        )
        assertEquals("new", assertIs<EngineResult.Success<String>>(js).value)
        assertEquals(emptyList<String>(), jsCalls)

        val webContext = object : SourceRuleContext() {
            override fun getVariable(name: String) = ""
            override fun putVariable(name: String, value: String) = Unit
            override fun evaluateNestedRule(rule: String, content: Any?) = EngineResult.Success(rule)
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                jsCalls += script
                return EngineResult.Success("script-ran")
            }
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> {
                webCalls += script
                return EngineResult.Success("web-ran")
            }
        }
        val web = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@webjs:##old##new",
            webContext,
        )
        assertEquals("new", assertIs<EngineResult.Success<String>>(web).value)
        assertEquals(emptyList<String>(), webCalls)

        val regexContext = object : SourceRuleContext() {
            override val sourceRuleParserSession = LegadoSourceRuleParser.Session(initialIsRegex = true)
            override fun getVariable(name: String) = ""
            override fun putVariable(name: String, value: String) = Unit
            override fun evaluateNestedRule(rule: String, content: Any?) = EngineResult.Success(rule)
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                jsCalls += script
                return EngineResult.Success("script-ran")
            }
        }
        val regex = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "##old##new",
            regexContext,
        )
        assertEquals("new", assertIs<EngineResult.Success<String>>(regex).value)
        assertEquals(emptyList<String>(), jsCalls)
    }

    @Test
    fun scalarUrlModePreservesModeSpecificNullEmptyGatesAndResolvesOnlyFinalValue() {
        val redirect = URL("https://reader.example/search/page")
        val baseUrl = "https://reader.example/source/base"
        val html = SourceDocument(
            "https://reader.example/search",
            "<main><p class='present'>Present</p></main>",
        )

        fun scriptContext(
            resultFor: (String) -> String,
        ): Pair<SourceRuleContext, MutableList<Pair<String, Any?>>> {
            val calls = mutableListOf<Pair<String, Any?>>()
            val context = object : SourceRuleContext() {
                override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                    calls += script to content
                    return EngineResult.Success(resultFor(script))
                }
            }
            return context to calls
        }

        val (cssContext, cssCalls) = scriptContext { "/book/css" }
        val css = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "@CSS: .missing@text<js>after-css-url</js>",
            cssContext,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals("https://reader.example/book/css", assertIs<EngineResult.Success<String>>(css).value)
        assertEquals(listOf<Pair<String, Any?>>("after-css-url" to ""), cssCalls)

        val (xpathContext, xpathCalls) = scriptContext { "/book/xpath" }
        val xpath = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "@XPath: //p[@class='missing']/text()<js>after-xpath-url</js>",
            xpathContext,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals("https://reader.example/book/xpath", assertIs<EngineResult.Success<String>>(xpath).value)
        assertEquals(listOf<Pair<String, Any?>>("after-xpath-url" to ""), xpathCalls)

        val (jsonContext, jsonCalls) = scriptContext { "/book/json" }
        val json = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            SourceDocument("https://reader.example/data.json", """{"present":"value"}"""),
            "@Json: $.missing<js>after-json-url</js>",
            jsonContext,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals("https://reader.example/book/json", assertIs<EngineResult.Success<String>>(json).value)
        assertEquals(listOf<Pair<String, Any?>>("after-json-url" to ""), jsonCalls)

        val emptyJsonCalls = mutableListOf<String>()
        val emptyJsonContext = object : SourceRuleContext() {
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                emptyJsonCalls += script
                return EngineResult.Success("/book/should-not-run")
            }
        }
        val emptyJson = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "@Json: <js>after-empty-json-url</js>",
            emptyJsonContext,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals(baseUrl, assertIs<EngineResult.Success<String>>(emptyJson).value)
        assertEquals(emptyList(), emptyJsonCalls)

        val nullJsCalls = mutableListOf<String>()
        val nullJsContext = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(script: String, content: Any?): EngineResult<Any?> {
                nullJsCalls += script
                return if (script == "return-null-url") EngineResult.Success<Any?>(null)
                else EngineResult.Success<Any?>("/book/should-not-run")
            }
        }
        val nullJs = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "<js>return-null-url</js><js>after-null-url</js>",
            nullJsContext,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals(baseUrl, assertIs<EngineResult.Success<String>>(nullJs).value)
        assertEquals(listOf("return-null-url"), nullJsCalls)

        val (emptyJsContext, emptyJsCalls) = scriptContext {
            if (it == "empty-url-result") "" else "/book/js-empty"
        }
        val emptyJs = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "<js>empty-url-result</js><js>after-empty-url</js>",
            emptyJsContext,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals("https://reader.example/book/js-empty", assertIs<EngineResult.Success<String>>(emptyJs).value)
        assertEquals(listOf<Pair<String, Any?>>("empty-url-result" to html.body, "after-empty-url" to ""), emptyJsCalls)

        val webCalls = mutableListOf<Pair<String, Any?>>()
        val webJsCalls = mutableListOf<Pair<String, Any?>>()
        val webWithEmpty = object : SourceRuleContext() {
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> {
                webCalls += script to content
                return EngineResult.Success("")
            }
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                webJsCalls += script to content
                return EngineResult.Success("/book/web-empty")
            }
        }
        val web = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "@webjs:empty<js>after-web-url</js>",
            webWithEmpty,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals(baseUrl, assertIs<EngineResult.Success<String>>(web).value)
        assertEquals(listOf<Pair<String, Any?>>("empty<js>after-web-url</js>" to "/book/web-empty"), webCalls)
        assertEquals(listOf<Pair<String, Any?>>("after-web-url" to ""), webJsCalls)
        val regexCalls = mutableListOf<Pair<String, Any?>>()
        val regexContext = object : SourceRuleContext() {
            override val sourceRuleParserSession = LegadoSourceRuleParser.Session(initialIsRegex = true)
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                regexCalls += script to content
                return EngineResult.Success("/book/regex")
            }
        }
        val regex = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            html,
            "literal-regex<js>after-regex-url</js>",
            regexContext,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals("https://reader.example/book/regex", assertIs<EngineResult.Success<String>>(regex).value)
        assertEquals(listOf<Pair<String, Any?>>("after-regex-url" to "literal-regex"), regexCalls)
    }

    @Test
    fun nestedGetStringUnescapesBeforeOuterReplacementAndFinalUrlResolution() {
        val document = SourceDocument(
            url = "https://reader.example/search/page",
            body = "<main><span>nested rule</span></main>",
        )
        val nestedCalls = mutableListOf<Pair<String, Any?>>()
        val scriptCalls = mutableListOf<Pair<String, Any?>>()
        val context = object : SourceRuleContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                nestedCalls += rule to content
                // Nested AnalyzeRule.getString defaults to unescape=true and isUrl=false.
                return EngineResult.Success(
                    LegadoAnalyzeRuleUrl.unescapeHtml4("\"../book?x=1&amp;lt;\""),
                )
            }

            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                scriptCalls += script to content
                return EngineResult.Success(script.removeSurrounding("\""))
            }
        }

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = "<js>{{@XPath: //span}}</js>##&lt;##X",
            context = context,
            isUrl = true,
            baseUrl = "https://reader.example/source/base",
            redirectUrl = URL("https://reader.example/search/page"),
        )

        // Nested getString first turns &amp;lt; into &lt;. The outer replacement
        // then matches &lt; before the final outer HTML4 unescape. Only after that
        // final unescape is the remaining relative URL resolved against redirectUrl.
        assertEquals(
            "https://reader.example/book?x=1X",
            assertIs<EngineResult.Success<String>>(result).value,
        )
        assertEquals(listOf<Pair<String, Any?>>("@XPath: //span" to document.body), nestedCalls)
        assertEquals(listOf<Pair<String, Any?>>("\"../book?x=1&lt;\"" to document.body), scriptCalls)
    }


    @Test
    fun blankCssAndXPathScalarRulesKeepUrlModeSpecificNullGates() {
        val document = SourceDocument(
            "https://reader.example/search",
            "<main><p>Book</p></main>",
        )
        val baseUrl = "https://reader.example/source/base"
        val redirect = URL("https://reader.example/search/page")

        val cssNonUrlCalls = mutableListOf<String>()
        val cssNonUrlContext = object : SourceRuleContext() {
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                cssNonUrlCalls += script
                return EngineResult.Success("../book/should-not-run")
            }
        }
        val cssNonUrl = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS:<js>after-blank-css</js>",
            cssNonUrlContext,
        )
        assertEquals("../book/should-not-run", assertIs<EngineResult.Success<String>>(cssNonUrl).value)
        assertEquals(listOf("after-blank-css"), cssNonUrlCalls)

        val cssUrlCalls = mutableListOf<String>()
        val cssUrlContext = object : SourceRuleContext() {
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                cssUrlCalls += script
                return EngineResult.Success("../book/blank-css")
            }
        }
        val cssUrl = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@CSS:<js>after-blank-css</js>",
            cssUrlContext,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals(
            "https://reader.example/book/blank-css",
            assertIs<EngineResult.Success<String>>(cssUrl).value,
        )
        assertEquals(listOf("after-blank-css"), cssUrlCalls)

        val xpathNonUrlCalls = mutableListOf<String>()
        val xpathNonUrlContext = object : SourceRuleContext() {
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                xpathNonUrlCalls += script
                return EngineResult.Success("../book/should-not-run")
            }
        }
        val xpathNonUrl = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath:<js>after-blank-xpath</js>",
            xpathNonUrlContext,
        )
        assertEquals("", assertIs<EngineResult.Success<String>>(xpathNonUrl).value)
        assertEquals(emptyList(), xpathNonUrlCalls)

        val xpathUrlCalls = mutableListOf<String>()
        val xpathUrlContext = object : SourceRuleContext() {
            override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
                xpathUrlCalls += script
                return EngineResult.Success("../book/should-not-run")
            }
        }
        val xpathUrl = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document,
            "@XPath:<js>after-blank-xpath</js>",
            xpathUrlContext,
            isUrl = true,
            baseUrl = baseUrl,
            redirectUrl = redirect,
        )
        assertEquals(baseUrl, assertIs<EngineResult.Success<String>>(xpathUrl).value)
        assertEquals(emptyList(), xpathUrlCalls)
    }

    @Test
    fun webJsStringListMatchesGsonStringAdapterAndRawFallbackForNullOrComplexItems() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val redirect = URL("https://reader.example/search/page")
        val context = object : SourceRuleContext() {
            var response = "[]"
            override fun evaluateWebJavaScript(
                script: String,
                content: Any?,
            ): EngineResult<String> = EngineResult.Success(response)
        }

        fun evaluate(response: String): List<String> {
            context.response = response
            return assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
                    document = document,
                    sourceRule = "@webjs:fetchBooks",
                    redirectUrl = redirect,
                    context = context,
                ),
            ).value
        }

        assertEquals(
            listOf(
                "https://reader.example/book/one",
                "https://reader.example/search/123",
                "https://reader.example/search/true",
            ),
            evaluate("""["/book/one",123,true]"""),
        )
        assertEquals(
            listOf("https://reader.example/book/one"),
            evaluate("""["/book/one","/book/one"]"""),
            "URL-list resolution keeps first occurrence and removes duplicates",
        )

        val nullElementFallback = evaluate("""["/book/one",null,"/book/two"]""")
        assertEquals(1, nullElementFallback.size)
        assertTrue(
            nullElementFallback.single().contains("/book/one") &&
                nullElementFallback.single().contains("null") &&
                nullElementFallback.single().contains("/book/two"),
            "Gson fromJsonArray<String> rejects null items and falls back to the raw JSON string",
        )

        val complexElementFallback = evaluate("""["/book/one",{"href":"/book/two"}]""")
        assertEquals(2, complexElementFallback.size)
        assertTrue(complexElementFallback.last().contains("href"))
        
        val objectRootFallback = evaluate("""{"books":["/book/one"]}""")
        assertEquals(1, objectRootFallback.size)
        assertTrue(objectRootFallback.single().contains("books"))

        val malformedFallback = evaluate("""["/book/one",""")
        assertEquals(1, malformedFallback.size)
        assertTrue(malformedFallback.single().contains("/book/one"))
    }

    @Test
    fun jsNativeListKeepsNullItemsWhileWebJsJsonArrayFallsBackAsRawString() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val redirect = URL("https://reader.example/search/page")
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> = EngineResult.Success(listOf("/book/one", null, 123, true))

            override fun evaluateWebJavaScript(
                script: String,
                content: Any?,
            ): EngineResult<String> = EngineResult.Success("""["/book/one",null,123,true]""")
        }

        val jsList = assertIs<EngineResult.Success<List<String>>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
                document = document,
                sourceRule = "@js:fetchBooks",
                redirectUrl = redirect,
                context = context,
            ),
        ).value
        assertEquals(
            listOf(
                "https://reader.example/book/one",
                "https://reader.example/search/null",
                "https://reader.example/search/123",
                "https://reader.example/search/true",
            ),
            jsList,
        )

        val webJsRawFallback = assertIs<EngineResult.Success<List<String>>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
                document = document,
                sourceRule = "@webjs:fetchBooks",
                redirectUrl = redirect,
                context = context,
            ),
        ).value
        assertEquals(1, webJsRawFallback.size)
        assertTrue(
            webJsRawFallback.single().contains("/book/one") &&
                webJsRawFallback.single().contains("null") &&
                webJsRawFallback.single().contains("123") &&
                webJsRawFallback.single().contains("true"),
            "JS native List preserves null items; WebJS Gson string-array decoding rejects null and falls back to raw JSON",
        )
    }

    @Test
    fun jsonSourceRuleStagesReceiveNativePayloadsFromPriorJavaScriptStages() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val nativeObject = linkedMapOf("title" to "Alpha")
        val nativeList = listOf(
            mapOf("title" to "Alpha"),
            mapOf("title" to "Beta"),
        )
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> = when (script) {
                "produceObject" -> EngineResult.Success(nativeObject)
                "produceList" -> EngineResult.Success(nativeList)
                else -> EngineResult.Success(null)
            }
        }

        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = "<js>produceObject</js>@Json: $.title",
            context = context,
        )
        assertEquals("Alpha", assertIs<EngineResult.Success<String>>(scalar).value)

        val list = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document = document,
            sourceRule = "<js>produceList</js>@Json: $[*].title",
            context = context,
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>?>>(list).value,
        )
    }

    @Test
    fun xpathSourceRuleStagesPreserveNativeJxNodePayloadsFromJavaScript() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val nativeNode = JXDocument.create(
            Jsoup.parse("<main><article><h2>Native title</h2><a href='/chapter'>Read</a></article></main>"),
        ).selN("//article")!!.single()
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> =
                if (script == "produceNode") EngineResult.Success(nativeNode)
                else EngineResult.Success(null)
        }

        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = "<js>produceNode</js>@XPath: .//h2/text()",
            context = context,
        )
        assertEquals("Native title", assertIs<EngineResult.Success<String>>(scalar).value)

        val list = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document = document,
            sourceRule = "<js>produceNode</js>@XPath: .//a/@href",
            context = context,
        )
        assertEquals(
            listOf("/chapter"),
            assertIs<EngineResult.Success<List<String>?>>(list).value,
        )
    }

    @Test
    fun defaultCssSourceRuleStagesPreserveNativeJxNodePayloadsFromJavaScript() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val nativeNode = JXDocument.create(
            Jsoup.parse("<main><article><h2>Native title</h2><a href='/chapter'>Read</a></article></main>"),
        ).selN("//article")!!.single()
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> =
                if (script == "produceNode") EngineResult.Success(nativeNode)
                else EngineResult.Success(null)
        }

        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = "<js>produceNode</js>h2@text",
            context = context,
        )
        assertEquals("Native title", assertIs<EngineResult.Success<String>>(scalar).value)

        val list = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document = document,
            sourceRule = "<js>produceNode</js>a@href",
            context = context,
        )
        assertEquals(
            listOf("/chapter"),
            assertIs<EngineResult.Success<List<String>?>>(list).value,
        )
    }

    @Test
    fun defaultCssSourceRuleStagesUsePinnedSelfClosingHtmlParserForRawPayloads() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val html = "<main><a href='/first'/>tail<a href='/second'>two</a></main>"
        val context = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> =
                if (script == "produceHtml") EngineResult.Success(html)
                else EngineResult.Success(null)
        }

        val scalar = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = "<js>produceHtml</js>a@text",
            context = context,
        )
        assertEquals("two", assertIs<EngineResult.Success<String>>(scalar).value)

        val list = LegadoRuleExpressionDispatcher.evaluateSourceRuleStringList(
            document = document,
            sourceRule = "<js>produceHtml</js>a@text",
            context = context,
        )
        assertEquals(
            listOf("two"),
            assertIs<EngineResult.Success<List<String>?>>(list).value,
        )
    }

    @Test
    fun jsStringListPipelinePreservesNativeIdentityAndDefersStringSplittingUntilFinalization() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val redirect = URL("https://reader.example/search/page")
        val nativeList = mutableListOf<Any?>("a", null, 2)

        var identityContent: Any? = null
        val identityContext = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> = when (script) {
                "first" -> EngineResult.Success(nativeList)
                "second" -> {
                    identityContent = content
                    EngineResult.Success("done")
                }
                else -> EngineResult.Success(null)
            }
        }
        val identityResult = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = "<js>first</js><js>second</js>",
            redirectUrl = redirect,
            context = identityContext,
        )
        assertSame(nativeList, identityContent)
        assertEquals(
            listOf("https://reader.example/search/done"),
            assertIs<EngineResult.Success<List<String>>>(identityResult).value,
        )

        var replacedContent: Any? = null
        val replacementContext = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> = when (script) {
                "first" -> EngineResult.Success(nativeList)
                "second" -> {
                    replacedContent = content
                    EngineResult.Success("done")
                }
                else -> EngineResult.Success(null)
            }
        }
        val replacementResult = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = "<js>first</js>##a##x<js>second</js>",
            redirectUrl = redirect,
            context = replacementContext,
        )
        assertTrue(replacedContent !== nativeList)
        assertEquals(listOf("x", "null", "2"), replacedContent)
        assertEquals(
            listOf("https://reader.example/search/done"),
            assertIs<EngineResult.Success<List<String>>>(replacementResult).value,
        )

        var newlineContent: Any? = null
        val newlineContext = object : SourceRuleContext() {
            override fun evaluateJavaScriptResult(
                script: String,
                content: Any?,
            ): EngineResult<Any?> = when (script) {
                "first" -> EngineResult.Success("one\ntwo")
                "second" -> {
                    newlineContent = content
                    EngineResult.Success("done\nlast")
                }
                else -> EngineResult.Success(null)
            }
        }
        val newlineResult = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
            document = document,
            sourceRule = "<js>first</js><js>second</js>",
            redirectUrl = redirect,
            context = newlineContext,
        )
        assertEquals("one\ntwo", newlineContent)
        assertEquals(
            listOf(
                "https://reader.example/search/done",
                "https://reader.example/search/last",
            ),
            assertIs<EngineResult.Success<List<String>>>(newlineResult).value,
        )
    }


    @Test
    fun getStringListBlankSourceRuleSkipsEveryModeButStillAppliesReplacement() {
        val document = SourceDocument("https://reader.example/search", "<main/>")
        val redirect = URL("https://reader.example/search/")
        val blankStages = listOf(
            "@@",
            "{{@CSS: empty-rule}}",
        )

        for (blankStage in blankStages) {
            for (withReplacement in listOf(false, true)) {
                val stage = if (withReplacement) {
                    when {
                        blankStage == "<js></js>" -> "<js>##Alpha##Beta</js>"
                        blankStage == "{{@CSS: empty-rule}}" -> "{{@CSS: empty-rule}}##Alpha##Beta"
                        else -> "$blankStage##Alpha##Beta"
                    }
                } else {
                    blankStage
                }
                val jsCalls = mutableListOf<Pair<String, Any?>>()
                val webCalls = mutableListOf<Pair<String, Any?>>()
                val context = object : SourceRuleContext() {
                    override fun evaluateJavaScriptResult(
                        script: String,
                        content: Any?,
                    ): EngineResult<Any?> {
                        jsCalls += script to content
                        return when (script) {
                            "first" -> EngineResult.Success("Alpha Alpha")
                            "second" -> EngineResult.Success("done")
                            else -> EngineResult.Success(null)
                        }
                    }

                    override fun evaluateWebJavaScript(
                        script: String,
                        content: Any?,
                    ): EngineResult<String> {
                        webCalls += script to content
                        return EngineResult.Success("""["unexpected"]""")
                    }

                    override fun evaluateNestedRule(
                        rule: String,
                        content: Any?,
                    ): EngineResult<String> =
                        if (rule == "@CSS: empty-rule") EngineResult.Success("")
                        else super.evaluateNestedRule(rule, content)
                }
                val sourceRule = "<js>first</js>$stage<js>second</js>"
                val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleUrls(
                    document = document,
                    sourceRule = sourceRule,
                    redirectUrl = redirect,
                    context = context,
                )
                val expectedStageValue = if (blankStage == "@@" && withReplacement) "Beta Beta" else "Alpha Alpha"
                assertEquals(
                    listOf("https://reader.example/search/done"),
                    assertIs<EngineResult.Success<List<String>>>(result).value,
                    "blank stage '$blankStage', replacement=$withReplacement",
                )
                assertEquals(listOf("first", "second"), jsCalls.map { it.first })
                assertTrue(webCalls.isEmpty())
                assertEquals(
                    listOf(document.body, expectedStageValue),
                    jsCalls.map { it.second },
                    "blank stage '$blankStage', replacement=$withReplacement",
                )
            }
        }
            
        // WebJS's parser uses a separate second scan. Exercise its blank expanded
        // SourceRule at the preparation boundary without conflating that scan order
        // with the normal multi-segment pipeline fixture above.
        val webJsContext = SourceRuleContext()
        val preparedBlankWebJs = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(
                parsed = LegadoSourceRuleParser.parseSingle("     ", LegadoRuleMode.WEB_JS),
                content = "Alpha Alpha",
                context = webJsContext,
                putContent = "Alpha Alpha",
            ),
        ).value
        assertEquals("", preparedBlankWebJs.expression)
        assertEquals(
            listOf("Alpha Alpha"),
            assertIs<EngineResult.Success<List<String>>>(
                preparedBlankWebJs.applyReplacement(listOf("Alpha Alpha")),
            ).value,
        )

        val preparedWebJs = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(
                parsed = LegadoSourceRuleParser.parseSingle(
                    "     ##Alpha##Beta",
                    LegadoRuleMode.WEB_JS,
                ),
                content = "Alpha Alpha",
                context = webJsContext,
                putContent = "Alpha Alpha",
            ),
        ).value
        assertEquals("", preparedWebJs.expression)
        assertEquals(
            listOf("Beta Beta"),
            assertIs<EngineResult.Success<List<String>>>(
                preparedWebJs.applyReplacement(listOf("Alpha Alpha")),
            ).value,
        )
    }

    @Test
    fun defaultSourceRuleScalarDoesNotRecursivelySplitMixedOperators() {
        val document = SourceDocument(
            "https://reader.example/search",
            "<span>One</span><p>Two</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRule(
            document,
            ".missing@text && span %% p@text",
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun defaultSourceRuleCollectionDoesNotRecursivelySplitMixedOperators() {
        val document = SourceDocument(
            "https://reader.example/search",
            "<span>One</span><p>Two</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            ".missing && span %% p",
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun contextSourceRuleScalarDoesNotRecursivelySplitMixedOperators() {
        val document = SourceDocument(
            "https://reader.example/search",
            "<span>One</span><p>Two</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleString(
            document = document,
            sourceRule = ".missing@text && span %% p@text",
            context = SourceRuleContext(),
        )
        assertIs<EngineResult.Failure>(result)
    }


    @Test
    fun genericCssScalarDoesNotRecursivelySplitMixedOperators() {
        val document = SourceDocument(
            "https://reader.example/search",
            "<span>One</span><p>Two</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluate(
            document,
            ".missing@text && span %% p@text",
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun genericCssCollectionDoesNotRecursivelySplitMixedOperators() {
        val document = SourceDocument(
            "https://reader.example/search",
            "<span>One</span><p>Two</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            ".missing && span %% p",
        )
        assertIs<EngineResult.Failure>(result)
    }


    @Test
    fun genericRegexScalarUsesRegexAndStagesWithoutSelectorCombinationFallback() {
        val document = SourceDocument(
            "https://reader.example/search",
            "<p>AlphaBeta</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluate(
            document,
            "@regex:Alpha&&Beta",
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun genericRegexCollectionUsesRegexAndStagesWithoutSelectorCombinationFallback() {
        val document = SourceDocument(
            "https://reader.example/search",
            "<p>AlphaBeta</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "@regex:Alpha&&Beta",
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun typedGetElementDefaultCssDoesNotRecursivelySplitMixedOperators() {
        val document = SourceDocument(
            "https://reader.example/search",
            "<span>One</span><p>Two</p>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
            document = document,
            sourceRule = ".missing && span %% p",
            context = SourceRuleContext(),
        )
        assertIs<EngineResult.Failure>(result)
    }


}
