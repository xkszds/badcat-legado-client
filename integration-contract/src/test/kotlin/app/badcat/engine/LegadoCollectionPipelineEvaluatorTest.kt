package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LegadoCollectionPipelineEvaluatorTest {

    private class TestContext : LegadoSourceRuleContext {
        val variables = linkedMapOf<String, String>()
        val nestedRuleInputs = mutableListOf<Any?>()

        override fun getVariable(name: String): String = variables[name].orEmpty()

        override fun putVariable(name: String, value: String) {
            variables[name] = value
        }

        override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
            nestedRuleInputs += content
            return EngineResult.Success("nested:$rule")
        }

        override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> =
            EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JavaScript is not enabled in this fixture")

        override fun evaluateJavaScriptValue(script: String, content: Any?): EngineResult<Any?> {
            if (script == "null") return EngineResult.Success(null)
            if (script == "nativeArray") {
                return EngineResult.Success(LegadoCollectionStageValue.NativeArrayValues(listOf("A", 2)))
            }
            if (script == "identity" && content is org.jsoup.select.Elements) {
                return EngineResult.Success(content)
            }
            if (script == "jsonToHtml" && content is List<*>) {
                return EngineResult.Success("""<div class="title">From JSON</div>""")
            }
            if (script != "toHtml" || content !is org.jsoup.select.Elements) {
                return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected typed JS fixture input")
            }
            return EngineResult.Success("""<div class="title">Mapped</div>""")
        }

        override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
            EngineResult.Success("""[{"title":"Web mapped","rank":1}]""")
    }

    @Test
    fun dispatchesCssCollectionAndReturnsNativeElements() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """<div class="book">One</div><div class="book">Two</div>""",
        )

        val result = LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline(
            document,
            "@CSS: div.book",
            TestContext(),
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value

        assertEquals(2, values.size)
        assertIs<org.jsoup.nodes.Element>(values.first())
        assertEquals("One", (values.first() as org.jsoup.nodes.Element).text())
    }

    @Test
    fun dispatchesXPathCollectionAndRetainsNativeJxNodes() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """<div class="book">One</div><div class="book">Two</div>""",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "@xpath://div[@class='book']/text()",
            TestContext(),
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value

        assertEquals(2, values.size)
        assertIs<org.seimicrawler.xpath.JXNode>(values.first())
        assertEquals(listOf("One", "Two"), values.map { (it as org.seimicrawler.xpath.JXNode).asString() })
    }

    @Test
    fun dispatchesJsonCollectionAndRetainsNativeValues() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """{"books":[{"title":"One","rank":1},{"title":"Two","rank":2}]}""",
            contentType = "application/json",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "$.books",
            TestContext(),
            contentIsJson = true,
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value

        assertEquals(2, values.size)
        assertIs<Map<*, *>>(values.first())
        assertEquals("One", (values.first() as Map<*, *>)["title"])
    }

    @Test
    fun dispatchesRegexCollectionAndRetainsCaptureRows() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "Book 12; Book 34",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            ": (Book) (\\d+)",
            TestContext(),
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value

        assertEquals(
            listOf(listOf("Book 12", "Book", "12"), listOf("Book 34", "Book", "34")),
            values,
        )
    }

    @Test
    fun propagatesUnsupportedRawJavascriptHostResult() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "<div>Book</div>",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "<js>return [1, 2]</js>",
            TestContext(),
        )

        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun passesRawJsResultIntoTheNextTypedCollectionStage() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """<div class="book">Original</div>""",
        )

        val context = TestContext()
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """@put:{"first":"@.book@text"}div.book<js>toHtml</js>@put:{"second":"@.book@text"}div.title""",
            context,
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value

        assertEquals("nested:@.book@text", context.variables["first"])
        assertEquals("nested:@.book@text", context.variables["second"])
        assertEquals(1, values.size)
        assertIs<org.jsoup.nodes.Element>(values.single())
        assertEquals("Mapped", (values.single() as org.jsoup.nodes.Element).text())
    }

    @Test
    fun decodesWebJsCollectionIntoNativeObjectMaps() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "<div>Original</div>",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "@webjs:fetchBooks",
            TestContext(),
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value

        assertEquals(listOf(mapOf("title" to "Web mapped", "rank" to 1.0)), values)
    }



    @Test
    fun nullIntermediateSkipsLaterCollectionStageAfterPut() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "<div>Original</div>",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "<js>null</js>:null",
            TestContext(),
        )

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(result).value)
    }

    @Test
    fun hostRecognizedNativeArrayUsesExplicitFinalUnwrapAdapter() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "<div>Original</div>",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "<js>nativeArray</js>",
            TestContext(),
        )

        assertEquals(listOf("A", 2), assertIs<EngineResult.Success<List<Any>>>(result).value)
    }

    @Test
    fun evaluatesEachStagePutAgainstOriginalSourceContentBeforeSelector() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """<div class="book">Original</div>""",
        )
        val context = TestContext()

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """@put:{"first":"firstRule"}<js>toHtml</js>@put:{"second":"secondRule"}div.title""",
            context,
        )

        assertIs<EngineResult.Success<List<Any>>>(result)
        assertEquals("nested:firstRule", context.variables["first"])
        assertEquals("nested:secondRule", context.variables["second"])
        // Upstream putRule calls getString(valueRule) with AnalyzeRule's original
        // content, not the current intermediate result passed to this selector.
        assertEquals(listOf(document.body, document.body), context.nestedRuleInputs)
    }

    @Test
    fun executesPutForLaterStagesEvenWhenPreviousStageReturnedNull() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "<div>Original</div>",
        )
        val context = TestContext()

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """<js>null</js>@put:{"afterNull":"afterNullRule"}div.book""",
            context,
        )

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(result).value)
        assertEquals("nested:afterNullRule", context.variables["afterNull"])
        assertEquals(listOf(document.body), context.nestedRuleInputs)
    }


    @Test
    fun carriesNativeCssElementsThroughJsIntoXPathConsumer() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """<div class="book">One</div><div class="book">Two</div>""",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """@CSS: div.book<js>identity</js>@XPath: //div[@class='book']""",
            TestContext(),
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value

        assertEquals(2, values.size)
        assertIs<org.seimicrawler.xpath.JXNode>(values.first())
        assertEquals(listOf("One", "Two"), values.map {
            (it as org.seimicrawler.xpath.JXNode).asElement().text()
        })
    }

    @Test
    fun carriesJsonObjectListThroughJsIntoCssConsumer() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """{"books":[{"title":"One"},{"title":"Two"}]}""",
            contentType = "application/json",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """$.books<js>jsonToHtml</js>@CSS: div.title""",
            TestContext(),
            contentIsJson = true,
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value

        assertEquals(1, values.size)
        assertIs<org.jsoup.nodes.Element>(values.single())
        assertEquals("From JSON", (values.single() as org.jsoup.nodes.Element).text())
    }

}
