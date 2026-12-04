package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import app.badcat.engine.LegadoRuleElementValue
import org.seimicrawler.xpath.JXNode
import java.util.Date

class SourceWebViewAnalyzeRuleContextTest {
    private val baseUrl = "https://reader.example/book/1"

    @Test
    fun scalarResultsUnescapeHtml4EntitiesButListsRemainUnchanged() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """{"title":"A&amp;B &copy;","items":["A&amp;B"]}""",
            baseUrl = baseUrl,
            contentType = "application/json",
        )

        assertEquals("A&B ©", context.getString("@Json:$.title"))
        assertEquals(listOf("A&amp;B"), context.getStringList("@Json:$.items[*]").toList())
    }

    @Test
    fun variableReadsAndPutAssignmentsMatchNestedGetStringUnescaping() {
        val values = linkedMapOf<String, String>()
        val context = SourceWebViewAnalyzeRuleContext(
            content = """{"title":"A&amp;amp;B","other":"body","selector":"$['A&amp;B']","A&B":"C&amp;D"}""",
            baseUrl = baseUrl,
            contentType = "application/json",
            variableReader = { values[it] },
            variableWriter = { key, value -> values[key] = value },
        )

        assertEquals("body", context.getString("@put:{saved:@Json:$.title} @Json:$.other"))
        assertEquals("A&amp;B", values["saved"])
        assertEquals("A&B", context.getString("@get:{saved}"))
        assertEquals("C&D", context.getString("@Json:{{@Json:$.selector}}"))
    }

    @Test
    fun evaluatesPutSelectorAndReadsItBackThroughDirectGet() {
        val values = linkedMapOf<String, String>()
        val context = context(
            html = """<div class="chapter">Chapter One</div>""",
            values = values,
        )

        assertEquals(
            "Chapter One",
            context.getString("@put:{cid:div.chapter@text} div.chapter@text"),
        )
        assertEquals("Chapter One", context.getString("@get:{cid}"))
        assertEquals("Chapter One", values["cid"])
    }

    @Test
    fun acceptsUnquotedAndQuotedKeysAndQuotedSelectorRules() {
        val values = linkedMapOf<String, String>()
        val context = context(
            html = """<h1>Novel Title</h1><div class="chapter">Chapter Two</div>""",
            values = values,
        )

        assertEquals(
            "Novel Title",
            context.getString("@put:{cid:div.chapter@text, 'title-key': 'h1@text'} h1@text"),
        )
        assertEquals("Chapter Two", context.getString("@get:{cid}"))
        assertEquals("Novel Title", context.getString("@get:{title-key}"))
    }

    @Test
    fun parsesNestedSelectorPunctuationInsidePutAssignment() {
        val values = linkedMapOf<String, String>()
        val context = context(
            html = """<meta property="book,name" content="Nested Metadata"><p>Body</p>""",
            values = values,
        )

        assertEquals(
            "Body",
            context.getString("@put:{meta:meta[property='book,name']@content} p@text"),
        )
        assertEquals("Nested Metadata", context.getString("@get:{meta}"))
    }

    @Test
    fun appliesAssignmentsInSourceOrderAndRepeatedKeysUseLastWrite() {
        val values = linkedMapOf<String, String>()
        val writes = mutableListOf<Pair<String, String>>()
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<h1>Title</h1><span>First</span><p>Last</p>""",
            baseUrl = baseUrl,
            variableReader = { values[it] },
            variableWriter = { key, value ->
                writes += key to value
                values[key] = value
            },
        )

        assertEquals(
            "Last",
            context.getString("@put:{first:h1@text, second:span@text, first:p@text} p@text"),
        )
        assertEquals(
            listOf("first" to "Title", "second" to "First", "first" to "Last"),
            writes,
        )
        assertEquals("Last", context.getString("@get:{first}"))
        assertEquals("First", context.getString("@get:{second}"))
    }

    @Test
    fun noMatchStoresAnEmptyValueAndMalformedPutFailsClosed() {
        val values = linkedMapOf<String, String>()
        val context = context("<p>Body</p>", values)

        assertEquals("Body", context.getString("@put:{missing:.not-found@text} p@text"))
        assertEquals("", values["missing"])
        assertFailsWith<IllegalArgumentException> {
            context.getString("@put:{missing} p@text")
        }
    }

    @Test
    fun scriptAssignmentsAreRejectedInsteadOfStoredAsSourceText() {
        val values = linkedMapOf<String, String>()
        val context = context("<p>Body</p>", values)

        assertFailsWith<IllegalArgumentException> {
            context.getString("@put:{script:@js:1 + 1} p@text")
        }
        assertTrue("script" !in values)
    }

    @Test
    fun enforcesVariableKeyAndValueLimits() {
        val values = linkedMapOf<String, String>()
        val context = context(
            html = "<p>" + "x".repeat(64 * 1024 + 1) + "</p>",
            values = values,
        )

        assertFailsWith<IllegalArgumentException> {
            context.getString("@put:{" + "k".repeat(129) + ":p@text} p@text")
        }
        assertFailsWith<IllegalArgumentException> {
            context.getString("@put:{large:p@text} p@text")
        }
        assertTrue(values.isEmpty())
    }

    @Test
    fun enforcesInitialRequestLocalVariableCountLimit() {
        assertFailsWith<IllegalArgumentException> {
            SourceWebViewAnalyzeRuleContext(
                content = "<p/>",
                baseUrl = baseUrl,
                initialLocalVariables = (0..256).associate { "k$it" to "v" },
            )
        }
    }

    @Test
    fun getElementsSkipsSourceRuleMakeupAndPreservesNativeJsonRows() {
        val writes = linkedMapOf<String, String>()
        val context = SourceWebViewAnalyzeRuleContext(
            content = """{"books":[{"title":"A"},{"title":"B"}]}""",
            baseUrl = baseUrl,
            contentType = "application/json",
            variableWriter = { key, value -> writes[key] = value },
        )

        val rows = context.getElements("@Json:$.books")
        assertEquals(2, rows.size)
        assertTrue(rows.all { it is Map<*, *> })
        assertEquals(listOf("A", "B"), rows.map { (it as Map<*, *>)["title"] })
        assertTrue(writes.isEmpty())

        val root = context.getElement("@Json:$.books")
        assertTrue(root is List<*>)
        assertEquals(listOf("A", "B"), (root as List<*>).map { (it as Map<*, *>)["title"] })
    }

    @Test
    fun getStringAndGetStringListInterpolatePreviousCaptureGroups() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<i data-key="foo">Foo</i><i data-key="bar">Bar</i>""",
            baseUrl = baseUrl,
        )
        val captures = listOf("whole", "foo")

        assertEquals("Foo", context.getString("@CSS:[data-key='$1']@text", captures))
        assertEquals(
            listOf("Foo"),
            context.getStringList("@CSS:[data-key='$1']@text", captures).toList(),
        )
        assertEquals(
            "Bar",
            context.getString("@CSS:[data-key='$1']@text", "<i data-key='bar'>Bar</i>", false, listOf("whole", "bar")),
        )
    }

    @Test
    fun getElementInterpolatesCaptureReferencesOnlyFromPreviousStringLists() {
        val content = "<ul><li data-key='foo'>Foo</li><li data-key='$1'>Literal</li></ul>"
        val context = SourceWebViewAnalyzeRuleContext(content, baseUrl)

        val fromCaptures = context.getElement("@CSS:[data-key='$1']", listOf("whole", "foo"))
            as LegadoSourceElementList
        assertEquals("Foo", fromCaptures.text())

        val literalWithoutList = context.getElement("@CSS:[data-key='$1']")
            as LegadoSourceElementList
        assertEquals("Literal", literalWithoutList.text())

        val missingCapture = context.getElement("@CSS:[data-key='$1']", listOf("whole"))
            as LegadoSourceElementList
        assertEquals(0, missingCapture.size)
    }

    @Test
    fun getElementInterpolatesMultiDigitCaptureReferencesThroughGroupNinetyNine() {
        val captures = (0..99).map { "capture-$it" }
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<i data-key="capture-10">Ten</i><i data-key="capture-99">Ninety Nine</i>""",
            baseUrl = baseUrl,
        )

        val tenth = context.getElement("@CSS:[data-key='$10']", captures) as LegadoSourceElementList
        val ninetyNinth = context.getElement("@CSS:[data-key='$99']", captures) as LegadoSourceElementList

        assertEquals("Ten", tenth.text())
        assertEquals("Ninety Nine", ninetyNinth.text())
    }


    @Test
    fun getElementsExecutesPutAssignmentsButDoesNotApplyGetInterpolation() {
        val writes = linkedMapOf<String, String>()
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<ul><li>A</li></ul>",
            baseUrl = baseUrl,
            variableReader = { writes[it] },
            variableWriter = { key, value -> writes[key] = value },
        )

        val rows = context.getElements("@put:{saved:li@text} li")
        assertEquals(1, rows.size)
        assertEquals("A", (rows.single() as LegadoSourceElement).text())
        assertEquals("A", writes["saved"])

        assertFailsWith<IllegalArgumentException> {
            context.getElements("@get:{saved} li")
        }
        assertEquals("A", writes["saved"])
    }

    @Test
    fun getElementsFiltersTopLevelNullsButPreservesNestedNullAndGetElementNull() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """{"rows":[{"name":"A","optional":null},null,{"name":"B"}]}""",
            baseUrl = baseUrl,
            contentType = "application/json",
        )

        val rows = context.getElements("@Json:$.rows")
        assertEquals(2, rows.size)
        assertEquals(listOf("A", "B"), rows.map { (it as Map<*, *>)["name"] })
        assertTrue((rows.first() as Map<*, *>).containsKey("optional"))
        assertEquals(null, (rows.first() as Map<*, *>)["optional"])
        assertEquals(null, context.getElement("@Json:$.rows[1]"))
    }

    @Test
    fun cssCollectionNativeBridgeExposesIsEmpty() {
        val context = context("<ul><li>A</li></ul>", linkedMapOf())
        val nonEmpty = context.registerCssNode(context.getElement("li")!!)
        val empty = context.registerCssNode(context.getElement(".missing")!!)

        assertEquals(false, context.callCssNode(nonEmpty, "isEmpty", emptyList()))
        assertEquals(true, context.callCssNode(empty, "isEmpty", emptyList()))
    }

    @Test
    fun getElementsReturnsXPathParserNodesRatherThanFlattenedStrings() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<root><item>A</item><item>B</item></root>",
            baseUrl = baseUrl,
        )

        val nodes = context.getElements("@xpath://item")
        assertEquals(2, nodes.size)
        assertTrue(nodes.none { it is String })
        assertTrue(nodes.all { it is LegadoXPathNodeValue })
        assertEquals(listOf("A", "B"), nodes.map { (it as LegadoXPathNodeValue).asElement()?.text() })
    }


    @Test
    fun typedCssCollectionInitialResultIsRehydratedWithNativeHandlesAndSelectionContext() {
        val html = "<ul><li>one</li><li>two</li></ul>"
        val selected = LegadoSourceElement.fromSelection(
            listOf("<li>one</li>", "<li>two</li>"),
            baseUrl,
            sourceHtml = html,
        )
        val wireJson = SourceWebViewElementCodec.encode(selected, baseUrl)
        val context = SourceWebViewAnalyzeRuleContext(content = html, baseUrl = baseUrl)

        val restored = com.google.gson.JsonParser.parseString(
            context.hydrateInitialResult(wireJson),
        ).asJsonObject
        assertEquals("cssCollection", restored.get("__badcatType").asString)
        val collectionHandle = restored.get("nodeToken").asString
        assertEquals(2, context.callCssNode(collectionHandle, "size", emptyList()))

        val first = context.callCssNode(collectionHandle, "get", listOf(0)) as LegadoSourceElement
        assertEquals("one", first.text())
        assertEquals("two", first.next()?.text())
        assertEquals("ul", first.parent()?.tagName())

        // A returned WebJS descriptor must be restorable in a fresh service request.
        val nextContext = SourceWebViewAnalyzeRuleContext(content = html, baseUrl = baseUrl)
        val nextDescriptor = com.google.gson.JsonParser.parseString(
            nextContext.hydrateInitialResult(restored.toString()),
        ).asJsonObject
        val nextCollection = nextDescriptor.get("nodeToken").asString
        val nextFirst = nextContext.callCssNode(nextCollection, "get", listOf(0)) as LegadoSourceElement
        assertEquals("one", nextFirst.text())
        assertEquals("two", nextFirst.next()?.text())
        assertEquals("ul", nextFirst.parent()?.tagName())
    }

    @Test
    fun detachedCssSelectionContextSurvivesTypedWebViewHandoff() {
        val detached = LegadoSourceElement("<ul><li>one</li><li>two</li></ul>", baseUrl).children()
        val wireJson = SourceWebViewElementCodec.encode(detached, baseUrl)
        val context = SourceWebViewAnalyzeRuleContext(content = "<main>different document</main>", baseUrl = baseUrl)
        val restored = com.google.gson.JsonParser.parseString(context.hydrateInitialResult(wireJson)).asJsonObject
        val handle = restored.get("nodeToken").asString
        val first = context.callCssNode(handle, "get", listOf(0)) as LegadoSourceElement

        assertEquals("one", first.text())
        assertEquals("two", first.next()?.text())
        assertEquals("ul", first.parent()?.tagName())
    }

    @Test
    fun xpathElementAndTextNodesSurviveTypedWebViewHandoffAndKeepNativeSelection() {
        val html = "<root><item id='one'>direct<child>A</child></item><item id='two'>direct-two<child>B</child></item></root>"
        val context = SourceWebViewAnalyzeRuleContext(content = html, baseUrl = baseUrl)
        val original = context.getElements("@xpath://item").first() as LegadoXPathNodeValue
        val wire = SourceWebViewElementCodec.encode(original, baseUrl)
        val restored = com.google.gson.JsonParser.parseString(context.hydrateInitialResult(wire)).asJsonObject

        assertTrue(restored.get("nodeToken").asString.startsWith("x"))
        assertTrue(restored.get("isElement").asBoolean)
        val children = context.selectXPathNode(restored.get("nodeToken").asString, ".//child", false) as List<*>
        assertEquals("A", (children.first() as LegadoXPathNodeValue).asElement()?.text())

        val text = context.getElements("@xpath://item/text()").first() as LegadoXPathNodeValue
        assertTrue(text.isText())
        val textRestored = com.google.gson.JsonParser.parseString(
            context.hydrateInitialResult(SourceWebViewElementCodec.encode(text, baseUrl)),
        ).asJsonObject
        assertTrue(textRestored.get("isText").asBoolean)
        assertTrue(textRestored.get("nodeHtml").asString.contains("JX_TEXT", ignoreCase = true))
        assertEquals("direct", textRestored.get("text").asString)

        // Rehydrate the already-restored descriptor again: text() must not turn
        // into the synthetic JX_TEXT markup on a second process handoff.
        val textRoundTrip = com.google.gson.JsonParser.parseString(
            context.hydrateInitialResult(textRestored.toString()),
        ).asJsonObject
        assertTrue(textRoundTrip.get("isText").asBoolean)
        assertEquals(text.asString(), textRoundTrip.get("text").asString)

        // A new WebView service must reconstruct the node and mint a fresh handle.
        val nextContext = SourceWebViewAnalyzeRuleContext(content = html, baseUrl = baseUrl)
        val nextText = com.google.gson.JsonParser.parseString(
            nextContext.hydrateInitialResult(textRoundTrip.toString()),
        ).asJsonObject
        assertTrue(nextText.get("nodeToken").asString.startsWith("x"))
        assertTrue(nextText.get("isText").asBoolean)
        assertEquals("direct", nextText.get("text").asString)
    }

    @Test
    fun xpathScalarKindsAndLongPrecisionSurviveTypedWebViewHandoff() {
        val context = SourceWebViewAnalyzeRuleContext(content = "<root/>", baseUrl = baseUrl)
        val instant = Date(1_700_000_000_123L)
        val nodes = listOf(
            xpathValue(JXNode.create("text-value"), isString = true, scalar = "text-value"),
            xpathValue(JXNode.create(9_007_199_254_740_993L), isNumber = true, scalar = 9_007_199_254_740_993L),
            xpathValue(JXNode.create(3.125), isNumber = true, scalar = 3.125),
            xpathValue(JXNode.create(true), isBoolean = true, scalar = true),
            xpathValue(JXNode.create(instant), isDate = true, scalar = instant),
        )

        nodes.forEach { original ->
            val wire = SourceWebViewElementCodec.encode(original, baseUrl)
            val restored = com.google.gson.JsonParser.parseString(context.hydrateInitialResult(wire)).asJsonObject
            assertTrue(restored.get("nodeToken").asString.startsWith("x"))
            when {
                original.isString() -> {
                    assertTrue(restored.get("isString").asBoolean)
                    assertEquals("text-value", restored.get("text").asString)
                }
                original.isNumber() && original.numberWireKind() == "long" -> {
                    assertTrue(restored.get("isNumber").asBoolean)
                    assertEquals("9007199254740993", restored.get("numberExact").asString)
                    assertEquals("long", restored.get("numberKind").asString)
                }
                original.isNumber() -> {
                    assertTrue(restored.get("isNumber").asBoolean)
                    assertEquals("3.125", restored.get("numberExact").asString)
                    assertEquals("double", restored.get("numberKind").asString)
                }
                original.isBoolean() -> {
                    assertTrue(restored.get("isBoolean").asBoolean)
                    assertTrue(restored.get("booleanValue").asBoolean)
                }
                original.isDate() -> {
                    assertTrue(restored.get("isDate").asBoolean)
                    assertEquals(instant.time, restored.get("dateMillis").asLong)
                }
            }
        }
    }

    @Test
    fun javascriptInterpolationReceivesExpressionAndTypedPreviousCaptureJson() {
        var receivedExpression: String? = null
        var receivedPreviousResult: String? = null
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<p>Book: Novel</p>",
            baseUrl = baseUrl,
            javascriptEvaluator = { expression, previousResultJson ->
                receivedExpression = expression
                receivedPreviousResult = previousResultJson
                "p@text##Book: ##Title"
            },
        )

        assertEquals("TitleNovel", context.getString("{{ book.title }}", listOf("whole", null, "A\"B")))
        assertEquals("book.title", receivedExpression)
        assertEquals("""["whole",null,"A\"B"]""", receivedPreviousResult)
    }

    @Test
    fun javascriptRegexLiteralInterpolationIsNotMisclassifiedAsNestedXPathRule() {
        var receivedExpression: String? = null
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<p>Result</p>",
            baseUrl = baseUrl,
            javascriptEvaluator = { expression, _ ->
                receivedExpression = expression
                "p@text"
            },
        )

        // The interpolation is JavaScript, but its returned string is then parsed as an AnalyzeRule selector.
        assertEquals("Result", context.getString("{{/foo/.test('foo')}}"))
        assertEquals("/foo/.test('foo')", receivedExpression)
    }

    @Test
    fun javascriptInterpolationDistinguishesMissingAndEmptyPreviousResults() {
        val previousResults = mutableListOf<String?>()
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<p>Result</p>",
            baseUrl = baseUrl,
            javascriptEvaluator = { _, previousResultJson ->
                previousResults += previousResultJson
                "p@text"
            },
        )

        assertEquals("Result", context.getString("{{getTitle()}}"))
        assertEquals("Result", context.getString("{{getTitle()}}", emptyList()))
        assertEquals(listOf<String?>("null", "[]"), previousResults)
    }

    @Test
    fun javascriptInterpolationPropagatesRhinoCallbackFailuresWithoutFallback() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<p>Result</p>",
            baseUrl = baseUrl,
            javascriptEvaluator = { _, _ ->
                throw IllegalStateException("Rhino expression rejected")
            },
        )

        val error = assertFailsWith<IllegalStateException> {
            context.getString("{{getTitle()}}")
        }
        assertEquals("Rhino expression rejected", error.message)
    }

    @Test
    fun javascriptInterpolationFailsClosedWhenRhinoCallbackIsUnavailable() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = "<p>Result</p>",
            baseUrl = baseUrl,
        )

        assertFailsWith<UnsupportedOperationException> {
            context.getString("{{getTitle()}}")
        }
    }

    private fun xpathValue(
        node: JXNode,
        isString: Boolean = false,
        isNumber: Boolean = false,
        isBoolean: Boolean = false,
        isDate: Boolean = false,
        scalar: Any?,
    ) = LegadoXPathNodeValue(
        LegadoRuleElementValue.XPathNode(
            node = node,
            isElement = false,
            isText = false,
            isString = isString,
            isNumber = isNumber,
            isBoolean = isBoolean,
            isDate = isDate,
            scalarValue = scalar,
            legacy = node.asString(),
        ),
    )

    private fun context(html: String, values: MutableMap<String, String>) =
        SourceWebViewAnalyzeRuleContext(
            content = html,
            baseUrl = baseUrl,
            variableReader = { values[it] },
            variableWriter = { key, value -> values[key] = value },
        )
}
