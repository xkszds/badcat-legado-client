package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class JsonPathRuleEvaluatorTest {

    private val document = SourceDocument(
        url = "https://example.test/books.json",
        body = """{"books":[{"name":"Alpha","author":"A"},{"name":"Beta","author":"B"}],"meta":{"count":2}}""",
        contentType = "application/json",
    )

    @Test
    fun evaluatesMixedNestedCombinationOperators() {
        val result = JsonPathRuleEvaluator.evaluate(
            document,
            "$.books[*].name && $.books[*].author || $.missing",
        )
        assertEquals(
            listOf("Alpha", "Beta", "A", "B"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun extractsScalarFieldsFromStandaloneJsonObjects() {
        val item = SourceDocument(
            url = "https://example.test/book.json",
            body = """{"title":"Single item","id":"42"}""",
            contentType = "application/json",
        )
        assertEquals(
            listOf("Single item"),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluate(item, "$.title"),
            ).value,
        )
        assertEquals(
            listOf("42"),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluate(item, "$.id"),
            ).value,
        )
    }

    @Test
    fun extractsJsonPathList() {
        val result = JsonPathRuleEvaluator.evaluate(document, "$.books[*].name")
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun combinesJsonPathFallbackRules() {
        val result = JsonPathRuleEvaluator.evaluate(
            document,
            "$.missing[*] || $.books[*].name",
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun selectsJsonCollectionEntriesAsIndependentFragments() {
        val result = JsonPathRuleEvaluator.evaluateElements(document, "$.books[*]")
        assertEquals(
            listOf(
                """{"name":"Alpha","author":"A"}""",
                """{"name":"Beta","author":"B"}""",
            ),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun appliesFallbackToJsonPathCollectionRules() {
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "@jsonpath:$.missing[*]||@jsonpath:$.books[*]",
        )
        assertEquals(
            listOf(
                """{"name":"Alpha","author":"A"}""",
                """{"name":"Beta","author":"B"}""",
            ),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun typedSelectionPreservesJsonObjectsAndPrimitiveValues() {
        val objectValues = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedElements(document, "$.books[*]"),
        ).value
        val firstObject = assertIs<LegadoRuleElementValue.JsonValue>(objectValues.first()).value
        assertIs<Map<*, *>>(firstObject)
        assertEquals("Alpha", (firstObject as Map<*, *>)["name"])

        val count = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedElements(document, "$.meta.count"),
        ).value.single()
        assertEquals(2, (assertIs<LegadoRuleElementValue.JsonValue>(count).value as Number).toInt())
    }



    @Test
    fun typedObjectKeepsRootArrayWhileTypedListRequiresArrayResults() {
        val objectValue = assertIs<EngineResult.Success<LegadoRuleElementValue.JsonValue>>(
            JsonPathRuleEvaluator.evaluateTypedObject(document, "$.books"),
        ).value.value
        assertEquals(2, assertIs<List<*>>(objectValue).size)

        val rows = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedList(document, "$.books"),
        ).value
        assertEquals(2, rows.size)
        assertIs<Map<*, *>>(assertIs<LegadoRuleElementValue.JsonValue>(rows.first()).value)

        val scalarRows = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedList(document, "$.meta.count"),
        ).value
        assertEquals(emptyList(), scalarRows)
    }

    @Test
    fun typedSelectionPreservesObjectsArraysPrimitivesAndNull() {
        val objectValues = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedElements(document, "$.books[*]"),
        ).value
        val firstObject = assertIs<LegadoRuleElementValue.JsonValue>(objectValues.first()).value
        assertIs<Map<*, *>>(firstObject)
        assertEquals("Alpha", (firstObject as Map<*, *>)["name"])

        val count = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedElements(document, "$.meta.count"),
        ).value.single()
        assertEquals(2, (assertIs<LegadoRuleElementValue.JsonValue>(count).value as Number).toInt())

        val rootArrayRows = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedElements(document, "$.books"),
        ).value
        assertEquals(2, rootArrayRows.size)
        assertIs<Map<*, *>>(assertIs<LegadoRuleElementValue.JsonValue>(rootArrayRows.first()).value)

        val nullableDocument = SourceDocument(
            url = "https://example.test/null.json",
            body = """{"value":null}""",
            contentType = "application/json",
        )
        val nullValue = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedElements(nullableDocument, "$.value"),
        ).value.single()
        assertEquals(null, assertIs<LegadoRuleElementValue.JsonValue>(nullValue).value)
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<String>>>(
            LegadoRuleExpressionDispatcher.evaluateElements(nullableDocument, "$.value"),
        ).value)
    }


    @Test
    fun typedSelectionPreservesNestedArraysAndExplicitNullWhileExpandingCollectionRows() {
        val nested = SourceDocument(
            url = "https://example.test/nested.json",
            body = """{"books":[{"title":"Alpha","tags":["fantasy","action"]}],"value":null}""",
            contentType = "application/json",
        )
        val row = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedElements(nested, "$.books[*]"),
        ).value.single()
        val rowMap = assertIs<Map<*, *>>(assertIs<LegadoRuleElementValue.JsonValue>(row).value)
        assertEquals(listOf("fantasy", "action"), rowMap["tags"])

        val explicitNull = assertIs<EngineResult.Success<List<LegadoRuleElementValue>>>(
            JsonPathRuleEvaluator.evaluateTypedElements(nested, "$.value"),
        ).value.single()
        assertEquals(null, assertIs<LegadoRuleElementValue.JsonValue>(explicitNull).value)
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRuleExpressionDispatcher.evaluateElements(nested, "$.value"),
            ).value,
        )
    }

    @Test
    fun reportsMalformedJsonPath() {
        val result = JsonPathRuleEvaluator.evaluate(document, "$.books[")
        assertIs<EngineResult.Failure>(result)
    }
}
