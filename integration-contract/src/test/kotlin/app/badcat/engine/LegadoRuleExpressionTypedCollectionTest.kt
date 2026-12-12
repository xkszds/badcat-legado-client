package app.badcat.engine

import org.jsoup.nodes.Element
import org.seimicrawler.xpath.JXNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LegadoRuleExpressionTypedCollectionTest {

    private open class Context : LegadoSourceRuleContext {
        val variables = linkedMapOf<String, String>()
        override fun getVariable(name: String): String = variables[name].orEmpty()
        override fun putVariable(name: String, value: String) {
            variables[name] = value
        }
        override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
            EngineResult.Success("nested:$rule")
        override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> =
            EngineResult.Success("encoded-js-result")
    }

    @Test
    fun cssCollectionStageReturnsNativeJsoupElements() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument("https://reader.example/list", "<ul><li>A</li><li>B</li></ul>"),
            "@CSS: li",
            Context(),
        )
        val stage = assertIs<LegadoCollectionStageValue.CssElements>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue>>(result).value,
        )
        assertEquals(listOf("A", "B"), stage.value.map(Element::text))
        assertEquals(2, assertIs<EngineResult.Success<List<Any>>>(stage.unwrapFinalValues()).value.size)
    }

    @Test
    fun xpathCollectionStageReturnsOriginalJxNodes() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument("https://reader.example/book", "<main><p>A</p><p>B</p></main>"),
            "@XPath: //p/text()",
            Context(),
        )
        val stage = assertIs<LegadoCollectionStageValue.XPathNodes>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue>>(result).value,
        )
        assertEquals(listOf("A", "B"), stage.value.map(JXNode::asString))
    }

    @Test
    fun jsonCollectionStagePreservesNumbersAndObjects() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument(
                "https://reader.example/list.json",
                """{"items":[{"count":7},{"count":9}]}""",
                "application/json",
            ),
            "$.items[*].count",
            Context(),
            contentIsJson = true,
        )
        val stage = assertIs<LegadoCollectionStageValue.JsonValues>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue>>(result).value,
        )
        assertEquals(listOf(7, 9), stage.value)
        assertIs<Number>(stage.value.first())
    }

    @Test
    fun regexCollectionStageRetainsNestedCaptureRows() {
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument("https://reader.example/search", "Book 12; Book 34"),
            """:Book (\d+)""",
            Context(),
        )
        val stage = assertIs<LegadoCollectionStageValue.RegexCaptureRows>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue>>(result).value,
        )
        assertEquals(listOf(listOf("Book 12", "12"), listOf("Book 34", "34")), stage.value)
    }

    @Test
    fun collectionStageAppliesPutButDoesNotUseScalarPreparation() {
        val context = Context()
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument("https://reader.example/list", "<ul><li>A</li></ul>"),
            """@put:{"page":"page-rule"}@CSS: li""",
            context,
        )
        assertIs<EngineResult.Success<LegadoCollectionStageValue>>(result)
        assertEquals("nested:page-rule", context.variables["page"])
    }

    @Test
    fun typedRegexCollectionStagePreservesRawMakeUpTokensAndReplacementSuffix() {
        val literal = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument("https://reader.example/search", """Book$1"""),
            """:Book\$1""",
            Context(),
        )
        val literalRows = assertIs<LegadoCollectionStageValue.RegexCaptureRows>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue>>(literal).value,
        )
        assertEquals(listOf(listOf("Book$1")), literalRows.value)

        val suffix = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument("https://reader.example/search", "Book 12##foo##bar"),
            """:Book (\d+)##foo##bar""",
            Context(),
        )
        val suffixRows = assertIs<LegadoCollectionStageValue.RegexCaptureRows>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue>>(suffix).value,
        )
        assertEquals(listOf(listOf("Book 12##foo##bar", "12")), suffixRows.value)
    }

    @Test
    fun typedCollectionStageRejectsScriptStringsAndCombinedMixedTypes() {
        val context = Context()
        val js = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument("https://reader.example/", "<main/>"),
            "@js:return ['A']",
            context,
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(js).code,
        )
        val combined = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument("https://reader.example/", "<ul><li>A</li></ul>"),
            "@CSS: li || @XPath: //li",
            context,
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(combined).code,
        )
    }

    @Test
    fun typedCollectionStageUsesOriginalLinkedTreeMapPayloadForPutAndJsonDispatch() {
        val raw = com.google.gson.internal.LinkedTreeMap<String, Any?>().apply {
            put(
                "items",
                listOf(
                    linkedMapOf("count" to 7),
                    linkedMapOf("count" to 9),
                ),
            )
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val context = Context()
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionStage(
            SourceDocument(
                url = "https://reader.example/list.json",
                body = "body-is-not-the-original-map",
                contentType = "application/json",
                initialPayload = payload,
            ),
            """@put:{"page":"page-rule"}@Json: $.items[*].count""",
            context,
            contentIsJson = true,
        )

        val stage = assertIs<LegadoCollectionStageValue.JsonValues>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue>>(result).value,
        )
        assertEquals("nested:page-rule", context.variables["page"])
        assertEquals(listOf(7, 9), stage.value)
        assertIs<Number>(stage.value.first())
    }


    @Test
    fun typedRegexRowsUseOriginalLinkedTreeMapPayload() {
        val raw = com.google.gson.internal.LinkedTreeMap<String, Any?>().apply {
            put("line", "Book 12")
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val context = Context()
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleRegexRows(
            SourceDocument(
                url = "https://reader.example/search",
                body = "body-is-not-the-original-map",
                initialPayload = payload,
            ),
            """:Book (\d+)""",
            context,
        )

        assertEquals(listOf(listOf("Book 12", "12")), assertIs<EngineResult.Success<List<List<String>>>>(result).value)
    }


    @Test
    fun getElementPreservesEachModeSpecificRawResultShape() {
        val context = object : Context() {
            override fun evaluateJavaScriptResult(script: String, content: Any?): EngineResult<Any?> =
                EngineResult.Success(listOf("raw-js", 2))
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success("""{"title":"Web object"}""")
        }
        val html = SourceDocument(
            "https://reader.example/list",
            """<ul><li>One</li><li>Two</li></ul>""",
        )

        val css = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(html, "li", context),
        ).value
        assertIs<org.jsoup.select.Elements>(css)

        val xpath = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(html, "@XPath: //li/text()", context),
        ).value
        assertIs<List<*>>(xpath)
        assertIs<JXNode>((xpath as List<*>).first())

        val json = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                SourceDocument("https://reader.example/data.json", """{"items":[1,2]}""", "application/json"),
                "$.items",
                context,
                contentIsJson = true,
            ),
        ).value
        assertEquals(listOf(1, 2), json)

        val js = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(html, "<js>returnRaw</js>", context),
        ).value
        assertEquals(listOf("raw-js", 2), js)

        val webJs = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(html, "@webjs:returnObject", context),
        ).value
        assertEquals("Web object", assertIs<Map<*, *>>(webJs)["title"])

        val regex = assertIs<EngineResult.Success<Any?>>(
            LegadoRuleExpressionDispatcher.evaluateSourceRuleElement(
                SourceDocument("https://reader.example/search", "Book 12"),
                """:Book (\d+)""",
                context,
            ),
        ).value
        assertEquals(listOf("Book 12", "12"), regex)
    }


    @Test
    fun legacyStringCollectionProjectionRejectsTypedInitialPayload() {
        val raw = com.google.gson.internal.LinkedTreeMap<String, Any?>().apply {
            put("items", listOf("from-initial-payload"))
        }
        val document = SourceDocument(
            "https://reader.example/list",
            """{"items":["decoy-body"]}""",
            "application/json",
            initialPayload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
                LegadoInitialPayload.linkedTreeMap(raw),
            ).value,
        )
        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleElements(
            document,
            "$.items",
            Context(),
            contentIsJson = true,
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
    }

}
