package app.badcat.engine

import com.google.gson.Gson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertFailsWith

class LegadoCollectionPipelineEvaluatorTest {

    private open class TestContext : LegadoSourceRuleContext {
        val variables = linkedMapOf<String, String>()
        val nestedRuleInputs = mutableListOf<Any?>()
        val javascriptCalls = mutableListOf<String>()
        val hostNativeArray = Any()
        val sharedJsCollection = listOf<Any>("shared-one", "shared-two")
        val notFound = Any()
        val sharedJavaArray: Array<Any?> = arrayOf("array-one", null, notFound, "array-two")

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
            javascriptCalls += script
            if (script == "sharedList") return EngineResult.Success(sharedJsCollection)
            if (script == "javaArray") return EngineResult.Success(LegadoCollectionStageValue.JavaScriptValue(sharedJavaArray, notFound))
            if (script == "notFound") return EngineResult.Success(LegadoCollectionStageValue.JavaScriptValue(notFound, notFound))
            if (script == "adaptedList") {
                return EngineResult.Success(
                    LegadoCollectionStageValue.JavaScriptValue(listOf("visible", notFound), notFound),
                )
            }
            if (script == "adaptedNativeArray") {
                return when (val adapted = LegadoCollectionStageValue.fromRhinoResult(
                    org.htmlunit.corejs.javascript.NativeArray(),
                    notFound,
                ) { listOf("native-visible", notFound) }) {
                    is EngineResult.Failure -> adapted
                    is EngineResult.Success -> EngineResult.Success(adapted.value)
                }
            }
            if (script == "null") return EngineResult.Success(null)
            if (script == "nativeArray") {
                return EngineResult.Success(LegadoCollectionStageValue.NativeArrayValues(listOf("A", 2)))
            }
            if (script == "nativeArrayObject") {
                return EngineResult.Success(
                    LegadoCollectionStageValue.NativeArrayValues(listOf("intermediate"), hostNativeArray),
                )
            }
            if (script == "assertNativeArray") {
                return if (content === hostNativeArray) {
                    EngineResult.Success(listOf("native-array-identity-preserved"))
                } else {
                    EngineResult.Failure(EngineErrorCode.PARSE, "NativeArray host identity was not preserved")
                }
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
        assertIs<org.jsoup.select.Elements>(values)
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
    fun emptyXPathCollectionStagePreservesNullAndSkipsFollowingJavaScript() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "<div>Original</div>",
        )
        val context = TestContext()
        val sourceRule = """@XPath:<js>@put:{"page":"page-rule"}shouldNotRun</js>"""

        val raw = LegadoCollectionPipelineEvaluator.evaluateRaw(document, sourceRule, context)
        assertEquals(null, assertIs<EngineResult.Success<LegadoCollectionStageValue?>>(raw).value)
        assertEquals(emptyList(), context.javascriptCalls)
        assertEquals("nested:page-rule", context.variables["page"])

        val finalValues = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            sourceRule,
            context,
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(finalValues).value)
        assertEquals(emptyList(), context.javascriptCalls)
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
            """: (Book) (\d+)""",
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

        assertEquals(listOf(mapOf("title" to "Web mapped", "rank" to 1L)), values)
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
    fun pipelineAcceptsExplicitScriptableNotFoundAdapterWithoutDoubleWrapping() {
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<div>ignored</div>"),
            "<js>adaptedList</js>",
            TestContext(),
        )

        assertEquals(
            listOf("visible"),
            assertIs<EngineResult.Success<List<Any>>>(result).value,
        )
    }

    @Test
    fun pipelineAcceptsExplicitNativeArrayAdapterAndUnwrapsOnlyAtTheEnd() {
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<div>ignored</div>"),
            "<js>adaptedNativeArray</js>",
            TestContext(),
        )

        assertEquals(
            listOf("native-visible"),
            assertIs<EngineResult.Success<List<Any>>>(result).value,
        )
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
        assertEquals<List<Any?>>(listOf(document.body, document.body), context.nestedRuleInputs)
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
        assertEquals<List<Any?>>(listOf(document.body), context.nestedRuleInputs)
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


    @Test
    fun appliesCssFallbackAndInterleaveInsideCollectionMode() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """<div class="a">A1</div><div class="a">A2</div><div class="b">B1</div>""",
        )

        val fallback = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "@CSS: div.missing || div.a",
            TestContext(),
        )
        val fallbackValues = assertIs<EngineResult.Success<List<Any>>>(fallback).value
        assertEquals(listOf("A1", "A2"), fallbackValues.map { (it as org.jsoup.nodes.Element).text() })

        val interleaved = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "@CSS: div.a %% div.b",
            TestContext(),
        )
        val interleavedValues = assertIs<EngineResult.Success<List<Any>>>(interleaved).value
        assertEquals(listOf("A1", "B1", "A2"), interleavedValues.map { (it as org.jsoup.nodes.Element).text() })
    }

    @Test
    fun appliesXPathFallbackAndInterleaveInsideCollectionMode() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """<div class="a">A1</div><div class="a">A2</div><div class="b">B1</div>""",
        )

        val fallback = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "@XPath: //div[@class='missing'] || //div[@class='a']",
            TestContext(),
        )
        val fallbackValues = assertIs<EngineResult.Success<List<Any>>>(fallback).value
        assertEquals(listOf("A1", "A2"), fallbackValues.map { (it as org.seimicrawler.xpath.JXNode).asElement().text() })

        val interleaved = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "@XPath: //div[@class='a'] %% //div[@class='b']",
            TestContext(),
        )
        val interleavedValues = assertIs<EngineResult.Success<List<Any>>>(interleaved).value
        assertEquals(listOf("A1", "B1", "A2"), interleavedValues.map {
            (it as org.seimicrawler.xpath.JXNode).asElement().text()
        })
    }

    @Test
    fun appliesJsonPathFallbackAndInterleaveInsideCollectionMode() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """{"a":[1,2],"b":[3]}""",
            contentType = "application/json",
        )

        val fallback = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "$.missing || $.a",
            TestContext(),
            contentIsJson = true,
        )
        assertEquals(listOf(1, 2), assertIs<EngineResult.Success<List<Any>>>(fallback).value)

        val interleaved = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "$.a %% $.b",
            TestContext(),
            contentIsJson = true,
        )
        assertEquals(listOf(1, 3, 2), assertIs<EngineResult.Success<List<Any>>>(interleaved).value)
    }

    @Test
    fun appliesRegexCollectionAndChainedExtractionStagesWithoutTreatingThemAsListOperators() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "Book 12; Book 34",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """:Book (\d+)&&\d+""",
            TestContext(),
        )
        assertEquals(
            listOf(listOf("12"), listOf("34")),
            assertIs<EngineResult.Success<List<Any>>>(result).value,
        )
    }


    @Test
    fun collectionRootKeepsMakeUpRuleTokensLiteralForRegexMode() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """Book$1 Book$1""",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """:Book\$1""",
            TestContext(),
        )

        assertEquals(
            listOf(listOf("""Book$1"""), listOf("""Book$1""")),
            assertIs<EngineResult.Success<List<Any>>>(result).value,
        )
    }

    @Test
    fun collectionRootKeepsReplacementSuffixInsideRawRegexRule() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "Book 12##foo##bar",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """:Book (\d+)##foo##bar""",
            TestContext(),
        )

        assertEquals(
            listOf(listOf("Book 12##foo##bar", "12")),
            assertIs<EngineResult.Success<List<Any>>>(result).value,
        )
    }

    @Test
    fun passesHostRecognizedNativeArrayObjectUnchangedToFollowingJsStage() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "<div>Original</div>",
        )

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "<js>nativeArrayObject</js><js>assertNativeArray</js>",
            TestContext(),
        )

        assertEquals(
            listOf("native-array-identity-preserved"),
            assertIs<EngineResult.Success<List<Any>>>(result).value,
        )
    }


    @Test
    fun startsCollectionPipelineAndPutFromExplicitInitialPayload() {
        val raw = Gson().fromJson<Any>(
            """{"books":[{"title":"Initial book"}]}""",
            Any::class.java,
        )
        val initial = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val document = SourceDocument(
            url = "https://example.test/books",
            body = """{"books":[{"title":"Decoy body"}]}""",
            contentType = "application/json",
            initialPayload = initial,
        )
        val context = TestContext()

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """@put:{"initial":"captureInitial"}$.books""",
            context,
            contentIsJson = true,
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value

        assertEquals(1, values.size)
        assertEquals("Initial book", (assertIs<Map<*, *>>(values.single()))["title"])
        assertEquals(1, context.nestedRuleInputs.size)
        kotlin.test.assertSame(raw, context.nestedRuleInputs.single())
    }
    @Test
    fun collectionPipelinePreservesUpstreamJsWebJsOverlapOrder() {
        val context = object : TestContext() {
            val webScripts = mutableListOf<Pair<String, Any?>>()

            override fun evaluateJavaScriptValue(script: String, content: Any?): EngineResult<Any?> =
                if (script == "alpha@webjs:bravo") EngineResult.Success("from-js")
                else super.evaluateJavaScriptValue(script, content)

            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> {
                webScripts += script to content
                return super.evaluateWebJavaScript(script, content)
            }
        }
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            "@js:alpha@webjs:bravo",
            context,
        )
        val values = assertIs<EngineResult.Success<List<Any>>>(result).value
        assertEquals<List<Pair<String, Any?>>>(listOf("bravo" to "from-js"), context.webScripts)
        assertEquals(1, values.size)
        assertEquals("Web mapped", (values.single() as Map<*, *>)["title"])
    }

    @Test
    fun collectionRawJsCallbackExceptionsBecomeTypedFailures() {
        val context = object : TestContext() {
            override fun evaluateJavaScriptValue(script: String, content: Any?): EngineResult<Any?> {
                throw IllegalStateException("raw JS failed")
            }
        }
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            "@js:boom",
            context,
        )
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNKNOWN, failure.code)
        assertEquals("Collection JavaScript callback failed: raw JS failed", failure.message)
    }

    @Test
    fun collectionWebJsCallbackExceptionsBecomeTypedFailures() {
        val context = object : TestContext() {
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> {
                throw IllegalStateException("WebJS failed")
            }
        }
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            "@webjs:boom!",
            context,
        )
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNKNOWN, failure.code)
        assertEquals("Collection WebJS callback failed: WebJS failed", failure.message)
    }

    @Test
    fun collectionRawJsCancellationPropagatesUnchanged() {
        val context = object : TestContext() {
            override fun evaluateJavaScriptValue(script: String, content: Any?): EngineResult<Any?> {
                throw java.util.concurrent.CancellationException("cancel collection JS")
            }
        }
        val error = assertFailsWith<java.util.concurrent.CancellationException> {
            LegadoCollectionPipelineEvaluator.evaluate(
                SourceDocument("https://example.test/books", "<main/>"),
                "@js:cancel",
                context,
            )
        }
        assertEquals("cancel collection JS", error.message)
    }

    @Test
    fun collectionPutUsesUpstreamHashMapIterationOrder() {
        val context = object : TestContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                nestedRuleInputs += content
                return when (rule) {
                    "seed" -> EngineResult.Success("seed")
                    "@js:readA" -> EngineResult.Success(variables["a"].orEmpty())
                    else -> EngineResult.Success("nested:$rule")
                }
            }
        }
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            """@put:{"z":"@js:readA","a":"seed"}""",
            context,
        )

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(result).value)
        // Upstream SourceRule.putMap is a java.util.HashMap, not insertion-ordered.
        // "a" is visited before "z" for this two-key fixture, so z sees the value.
        assertEquals("seed", context.variables["a"])
        assertEquals("seed", context.variables["z"])
    }

    @Test
    fun collectionPutNullValueWritesEmptyStringLikeUpstreamGetString() {
        val context = object : TestContext() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                if (rule.isBlank()) error("empty getString rules must not invoke the nested evaluator")
                return super.evaluateNestedRule(rule, content)
            }
        }
        context.variables["empty"] = "previous"

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            """@put:{"empty":null}<js>null</js>""",
            context,
        )

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(result).value)
        assertEquals("", context.variables["empty"])
        assertEquals(emptyList(), context.nestedRuleInputs)
    }

    @Test
    fun malformedWebJsCollectionJsonMatchesUpstreamNullResult() {
        val context = object : TestContext() {
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success("not-json")
        }

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            "@webjs:fetchBooks",
            context,
        )

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(result).value)
    }

    @Test
    fun webJsCollectionNullEntriesInvalidateTheWholeGsonArrayLikeUpstream() {
        val context = object : TestContext() {
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success("""[{"title":"Visible"},null]""")
        }

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            "@webjs:fetchBooks",
            context,
        )

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(result).value)
    }

    @Test
    fun webJsCollectionRejectsFullyLenientOnlyJsonSyntax() {
        val context = object : TestContext() {
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
                EngineResult.Success("[{'title':'Visible'}]")
        }

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            "@webjs:fetchBooks",
            context,
        )

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(result).value)
    }

    @Test
    fun collectionWebJsCancellationPropagatesUnchanged() {
        val context = object : TestContext() {
            override fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> {
                throw java.util.concurrent.CancellationException("cancel collection WebJS")
            }
        }
        val error = assertFailsWith<java.util.concurrent.CancellationException> {
            LegadoCollectionPipelineEvaluator.evaluate(
                SourceDocument("https://example.test/books", "<main/>"),
                "@webjs:cancelNow",
                context,
            )
        }
        assertEquals("cancel collection WebJS", error.message)
    }

    @Test
    fun returnsOriginalJavaScriptListWhenFinalUnwrapNeedsNoFiltering() {
        val context = TestContext()
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            "@js:sharedList",
            context,
        )

        val values = assertIs<EngineResult.Success<List<Any>>>(result).value
        kotlin.test.assertSame(context.sharedJsCollection, values)
    }

    @Test
    fun javaArrayFinalUnwrapCopiesAndFiltersNullAndNotFound() {
        val context = TestContext()
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            "@js:javaArray",
            context,
        )

        val values = assertIs<EngineResult.Success<List<Any>>>(result).value
        assertEquals(listOf("array-one", "array-two"), values)
        kotlin.test.assertNotSame(context.sharedJavaArray as Any, values as Any)
    }

    @Test
    fun topLevelScriptableNotFoundUnwrapsToEmptyCollection() {
        val result = LegadoCollectionPipelineEvaluator.evaluate(
            SourceDocument("https://example.test/books", "<main/>"),
            "@js:notFound",
            TestContext(),
        )

        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(result).value)
    }



    @Test
    fun nativeObjectInitialPayloadUsesCollectionDispatchAndFinalUnwrapNotStringListShortcut() {
        val raw = Any()
        var propertyLookups = 0
        val payload = LegadoInitialPayload.NativeObjectPayload(
            raw = raw,
            readProperty = { _, _ ->
                propertyLookups++
                EngineResult.Success(listOf("wrong-shortcut"))
            },
            evaluateJsonPath = { _, _ -> EngineResult.Success(listOf("wrong-json-shortcut")) },
        )
        val document = SourceDocument(
            url = "https://example.test/native-object",
            body = "body-is-not-the-native-object",
            initialPayload = payload,
        )
        var callbackContent: Any? = null
        val context = object : TestContext() {
            override fun evaluateJavaScriptValue(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                assertEquals("assertInitialPayload", script)
                callbackContent = content
                assertEquals("nested:ready", variables["seen"])
                return EngineResult.Success(
                    LegadoCollectionStageValue.JavaScriptValue(
                        listOf("kept", null, notFound),
                        notFound,
                    ),
                )
            }
        }

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            """@put:{"seen":"ready"}<js>assertInitialPayload</js>""",
            context,
        )

        val selected = assertIs<org.jsoup.select.Elements>(callbackContent)
        assertEquals(true, selected.isEmpty())
        assertEquals(false, callbackContent === raw)
        assertEquals(0, propertyLookups)
        assertEquals(listOf("kept"), assertIs<EngineResult.Success<List<Any>>>(result).value)
    }

    @Test
    fun linkedTreeMapInitialPayloadUsesCollectionModeDispatchInsteadOfFirstKeyShortcut() {
        val raw = com.google.gson.internal.LinkedTreeMap<String, Any?>().apply {
            put("items", listOf("must-not-use-getStringList-shortcut"))
        }
        val payload = assertIs<EngineResult.Success<LegadoInitialPayload.LinkedTreeMapPayload>>(
            LegadoInitialPayload.linkedTreeMap(raw),
        ).value
        val document = SourceDocument(
            url = "https://example.test/linked-tree-map",
            body = "body-is-not-the-map",
            initialPayload = payload,
        )
        var callbackContent: Any? = null
        val context = object : TestContext() {
            override fun evaluateJavaScriptValue(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                assertEquals("assertLinkedTreeMap", script)
                callbackContent = content
                return EngineResult.Success(listOf("collection-dispatch"))
            }
        }

        val result = LegadoCollectionPipelineEvaluator.evaluate(
            document,
            "<js>assertLinkedTreeMap</js>",
            context,
        )

        assertSame(raw, callbackContent)
        assertEquals(
            listOf("collection-dispatch"),
            assertIs<EngineResult.Success<List<Any>>>(result).value,
        )
    }


    @Test
    fun rawPipelineExposesModeNativeResultsBeforeGetElementsFinalUnwrap() {
        val context = TestContext()

        val css = assertIs<LegadoCollectionStageValue.CssElements>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue?>>(
                LegadoCollectionPipelineEvaluator.evaluateRaw(
                    SourceDocument("https://example.test/books", """<div class="book">One</div>"""),
                    "@CSS: div.book",
                    context,
                ),
            ).value,
        )
        assertIs<org.jsoup.select.Elements>(css.value)
        assertEquals(listOf("One"), assertIs<EngineResult.Success<List<Any>>>(css.unwrapFinalValues()).value.map {
            (it as org.jsoup.nodes.Element).text()
        })

        val xpath = assertIs<LegadoCollectionStageValue.XPathNodes>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue?>>(
                LegadoCollectionPipelineEvaluator.evaluateRaw(
                    SourceDocument("https://example.test/books", "<p>XPath</p>"),
                    "@XPath: //p/text()",
                    context,
                ),
            ).value,
        )
        assertEquals(listOf("XPath"), xpath.value.map { it.asString() })

        val json = assertIs<LegadoCollectionStageValue.JsonValues>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue?>>(
                LegadoCollectionPipelineEvaluator.evaluateRaw(
                    SourceDocument("https://example.test/books", """{"items":[1,2]}"""),
                    "$.items",
                    context,
                    contentIsJson = true,
                ),
            ).value,
        )
        assertEquals(listOf(1, 2), json.value)
        assertEquals(listOf(1, 2), assertIs<EngineResult.Success<List<Any>>>(json.unwrapFinalValues()).value)

        val regex = assertIs<LegadoCollectionStageValue.RegexCaptureRows>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue?>>(
                LegadoCollectionPipelineEvaluator.evaluateRaw(
                    SourceDocument("https://example.test/books", "Book 12"),
                    """:Book (\d+)""",
                    context,
                ),
            ).value,
        )
        assertEquals(listOf(listOf("Book 12", "12")), regex.value)
        assertEquals(listOf(listOf("Book 12", "12")), assertIs<EngineResult.Success<List<Any>>>(regex.unwrapFinalValues()).value)

        val js = assertIs<LegadoCollectionStageValue.JavaScriptValue>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue?>>(
                LegadoCollectionPipelineEvaluator.evaluateRaw(
                    SourceDocument("https://example.test/books", "<main/>"),
                    "<js>sharedList</js>",
                    context,
                ),
            ).value,
        )
        assertSame(context.sharedJsCollection, js.value)
        assertSame(context.sharedJsCollection, assertIs<EngineResult.Success<List<Any>>>(js.unwrapFinalValues()).value)

        val webJs = assertIs<LegadoCollectionStageValue.WebJavaScriptObjects>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue?>>(
                LegadoCollectionPipelineEvaluator.evaluateRaw(
                    SourceDocument("https://example.test/books", "<main/>"),
                    "@webjs:fetchBooks",
                    context,
                ),
            ).value,
        )
        assertEquals("Web mapped", webJs.value?.single()?.get("title"))
    }

    @Test
    fun rawPipelineKeepsScalarJavascriptRawWhileGetElementsUnwrapsItToEmpty() {
        val context = object : TestContext() {
            override fun evaluateJavaScriptValue(script: String, content: Any?): EngineResult<Any?> =
                EngineResult.Success("scalar-result")
        }
        val document = SourceDocument("https://example.test/books", "<main/>")

        val raw = assertIs<LegadoCollectionStageValue.JavaScriptValue>(
            assertIs<EngineResult.Success<LegadoCollectionStageValue?>>(
                LegadoCollectionPipelineEvaluator.evaluateRaw(document, "<js>scalar</js>", context),
            ).value,
        )
        assertEquals("scalar-result", raw.value)
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<Any>>>(raw.unwrapFinalValues()).value)
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<Any>>>(
                LegadoCollectionPipelineEvaluator.evaluate(document, "<js>scalar</js>", context),
            ).value,
        )
    }

    @Test
    fun rawPipelineReturnsNullForNoStagesWhileGetElementsReturnsEmptyList() {
        val document = SourceDocument("https://example.test/books", "<main/>")
        assertEquals(
            null,
            assertIs<EngineResult.Success<LegadoCollectionStageValue?>>(
                LegadoCollectionPipelineEvaluator.evaluateRaw(document, "", TestContext()),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<Any>>>(
                LegadoCollectionPipelineEvaluator.evaluate(document, "", TestContext()),
            ).value,
        )
    }

}
