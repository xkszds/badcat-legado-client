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
            "@jsonpath:$.missing[*]||$.books[*]",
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
    fun typedPayloadConsumerReadsNativeMapWithoutStringifyingIt() {
        val payload = mapOf(
            "books" to listOf(
                mapOf("title" to "Alpha", "rank" to 1),
                mapOf("title" to "Beta", "rank" to 2),
            ),
        )
        val values = assertIs<EngineResult.Success<List<Any?>>>(
            JsonPathRuleEvaluator.evaluateValuesFromPayload(payload, "$.books[*].title"),
        ).value
        assertEquals(listOf("Alpha", "Beta"), values)
    }

    @Test
    fun typedPayloadConsumerParsesStringAndPreservesPrimitiveTypes() {
        val values = assertIs<EngineResult.Success<List<Any?>>>(
            JsonPathRuleEvaluator.evaluateValuesFromPayload(
                """{"items":[2,true,"x"]}""",
                "$.items[*]",
            ),
        ).value
        assertEquals(2, values[0])
        assertEquals(true, values[1])
        assertEquals("x", values[2])
    }

    @Test
    fun typedPayloadConsumerAcceptsNativeListAndMissingPathIsEmpty() {
        val payload = listOf(mapOf("name" to "Alpha"), mapOf("name" to "Beta"))
        val values = assertIs<EngineResult.Success<List<Any?>>>(
            JsonPathRuleEvaluator.evaluateValuesFromPayload(payload, "$[*].name"),
        ).value
        assertEquals(listOf("Alpha", "Beta"), values)
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<Any?>>>(
                JsonPathRuleEvaluator.evaluateValuesFromPayload(
                    mapOf("array" to arrayOf("A", "B")),
                    "$.array",
                ),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<Any?>>>(
                JsonPathRuleEvaluator.evaluateValuesFromPayload(
                    mapOf("count" to 2),
                    "$.count",
                ),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<Any?>>>(
                JsonPathRuleEvaluator.evaluateValuesFromPayload(payload, "$[*].missing"),
            ).value,
        )
    }

    @Test
    fun sourceRuleGetStringListInterpolatesEmbeddedRulesButGetListDoesNot() {
        val payload = """{"book":{"title":"Alpha"},"items":[{"title":"Alpha"},{"title":"Beta"}]}"""
        val rule = "$.items[?(@.title == '{$.book.title}')].title"
        assertEquals(
            listOf("$.items[?(@.title == 'Alpha')].title"),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluateSourceRuleFromPayload(payload, rule),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<Any?>>>(
                JsonPathRuleEvaluator.evaluateSourceRuleValuesFromPayload(payload, rule),
            ).value,
        )
    }

    @Test
    fun getListCompatibilityTreatsPathReadErrorsAsEmptyAndPayloadParseErrorsAsFailures() {
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<Any?>>>(
                JsonPathRuleEvaluator.evaluateValues(document, "$.books[99]"),
            ).value,
        )
        assertIs<EngineResult.Failure>(
            JsonPathRuleEvaluator.evaluateValuesFromPayload("{", "$.items"),
        )
    }

    @Test
    fun sourceRuleGetStringListReturnsEmptyForAnEmptyRule() {
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluateSourceRuleFromPayload(
                    """{"items":["Alpha"]}""",
                    "",
                ),
            ).value,
        )
    }

    @Test
    fun interpolatesBalancedEmbeddedJsonPathValuesInsideScalarTextRules() {
        val source = SourceDocument(
            "https://example.test/book.json",
            """{"book":{"title":"Alpha","author":"Writer"}}""",
            contentType = "application/json",
        )
        val result = JsonPathRuleEvaluator.evaluate(
            source,
            "Book: {$.book.title} by {$.book.author}",
        )
        assertEquals(
            listOf("Book: Alpha by Writer"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun embeddedJsonPathInterpolationSupportsNestedJsonPathFilters() {
        val source = SourceDocument(
            "https://example.test/books.json",
            """{"books":[{"name":"Alpha"},{"name":"Beta"}]}""",
            contentType = "application/json",
        )
        val result = JsonPathRuleEvaluator.evaluate(
            source,
            "Selected: {$.books[?(@.name == 'Beta')].name}",
        )
        assertEquals(
            listOf("Selected: Beta"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun embeddedJsonPathInterpolationSkipsEscapedClosingBracketInsideRegex() {
        val source = SourceDocument(
            "https://example.test/books.json",
            """{"books":[{"name":"Alpha"},{"name":"Beta]}"}]}""",
            contentType = "application/json",
        )
        val result = JsonPathRuleEvaluator.evaluate(
            source,
            """Selected: {$.books[?(@.name =~ /Beta\]}/)].name}; first: {$.books[0].name}""",
        )
        assertEquals(
            listOf("Selected: Beta]}; first: Alpha"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun embeddedJsonPathInterpolationKeepsBracesInsideQuotedFilterValues() {
        val source = SourceDocument(
            "https://example.test/books.json",
            """{"books":[{"name":"Alpha"},{"name":"Beta}"}]}""",
            contentType = "application/json",
        )
        val result = JsonPathRuleEvaluator.evaluate(
            source,
            """Selected: {$.books[?(@.name == 'Beta}')].name}""",
        )
        assertEquals(
            listOf("Selected: Beta}"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun malformedEmbeddedJsonPathDoesNotBlockLaterBalancedRules() {
        val source = SourceDocument(
            "https://example.test/book.json",
            """{"book":{"title":"Alpha","author":"Writer"}}""",
            contentType = "application/json",
        )

        val firstMarkerUnclosed = JsonPathRuleEvaluator.evaluate(
            source,
            "Broken: {$.book.title; recovered: {$.book.author}",
        )
        assertEquals(
            listOf("Broken: {$.book.title; recovered: Writer"),
            assertIs<EngineResult.Success<List<String>>>(firstMarkerUnclosed).value,
        )

        val successfulThenUnclosedThenValid = JsonPathRuleEvaluator.evaluate(
            source,
            "First: {$.book.title}; broken: {$.book.author; recovered: {$.book.title}",
        )
        assertEquals(
            listOf("First: Alpha; broken: {$.book.author; recovered: Alpha"),
            assertIs<EngineResult.Success<List<String>>>(successfulThenUnclosedThenValid).value,
        )

        val unclosedThenMultipleValid = JsonPathRuleEvaluator.evaluate(
            source,
            "Broken: {$.book.title; one: {$.book.title}; two: {$.book.author}",
        )
        assertEquals(
            listOf("Broken: {$.book.title; one: Alpha; two: Writer"),
            assertIs<EngineResult.Success<List<String>>>(unclosedThenMultipleValid).value,
        )
    }

    @Test
    fun unresolvedBalancedEmbeddedRuleSkipsMarkerLengthBeforeNextScan() {
        val source = SourceDocument(
            "https://example.test/book.json",
            """{"book":{"title":"Alpha","author":"Writer"}}""",
            contentType = "application/json",
        )
        val result = JsonPathRuleEvaluator.evaluate(
            source,
            "Broken: {$.missing {$.book.title}}; recovered: {$.book.author}",
        )
        assertEquals(
            listOf("Broken: $.missing Alpha; recovered: Writer"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun unresolvedEmbeddedRuleDoesNotSkipAnImmediatelyAdjacentBalancedRule() {
        val source = SourceDocument(
            "https://example.test/book.json",
            """{"book":{"title":"Alpha","author":"Writer"}}""",
            contentType = "application/json",
        )
        val expression = "Missing: {$.missing}{$.book.title}"

        assertEquals(
            listOf("Missing: {$.missing}Alpha"),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluate(source, expression),
            ).value,
        )
        assertEquals(
            "Missing: {$.missing}Alpha",
            assertIs<EngineResult.Success<String?>>(
                JsonPathRuleEvaluator.evaluateSourceRuleString(source, expression),
            ).value,
        )
    }

    @Test
    fun unresolvedEmbeddedJsonPathDoesNotSilentlyInventAValue() {
        val result = JsonPathRuleEvaluator.evaluate(
            document,
            "Missing: {$.books[99].name}",
        )
        when (result) {
            is EngineResult.Failure -> Unit
            is EngineResult.Success -> assertEquals(emptyList(), result.value)
        }
    }

    @Test
    fun embeddedJsonPathInterpolationWorksInsideCombinedSelectorBranches() {
        val result = JsonPathRuleEvaluator.evaluate(
            document,
            "{\$.books[0].name} && {\$.books[1].name}",
        )
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun successfulJsonPathFallbackDoesNotParseLaterMalformedBranch() {
        val expression = "$.books[0].name || $.books[0 && $.meta.count"
        assertEquals(
            listOf("Alpha"),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluate(document, expression),
            ).value,
        )
        assertEquals(
            "Alpha",
            assertIs<EngineResult.Success<String?>>(
                JsonPathRuleEvaluator.evaluateSourceRuleString(document, expression),
            ).value,
        )
    }

    @Test
    fun scalarJsonPathListPreservesEmptyStringItemsAndTheirOrder() {
        val source = SourceDocument(
            "https://example.test/items.json",
            """{"items":["A","","B"]}""",
            contentType = "application/json",
        )
        val result = JsonPathRuleEvaluator.evaluate(source, "$.items[*]")
        assertEquals(
            listOf("A", "", "B"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun jsonPathCollectionKeepsPrimitiveValuesUnquotedAndCompoundValuesAsJsonFragments() {
        assertEquals(
            listOf("Alpha", "Beta"),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluateElements(document, "$.books[*].name"),
            ).value,
        )
        assertEquals(
            listOf(
                """{"name":"Alpha","author":"A"}""",
                """{"name":"Beta","author":"B"}""",
            ),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluateElements(document, "$.books[*]"),
            ).value,
        )
        assertEquals(
            listOf("2", "true"),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluateElements(
                    SourceDocument("https://example.test/flags.json", """{"flags":[2,true]}"""),
                    "$.flags[*]",
                ),
            ).value,
        )
    }


    @Test
    fun jsonPathCollectionPreservesNullSlotsAndDuplicatesButInterleaveSkipsNull() {
        val source = SourceDocument(
            "https://example.test/nullable.json",
            """{"items":["A",null,"A","B"],"left":[1,null,3],"right":["x","y","z"]}""",
            contentType = "application/json",
        )
        assertEquals(
            listOf("A", "null", "A", "B"),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluateElements(source, "$.items[*]"),
            ).value,
        )
        assertEquals(
            listOf("1", "x", "y", "3", "z"),
            assertIs<EngineResult.Success<List<String>>>(
                JsonPathRuleEvaluator.evaluateElements(source, "$.left[*] %% $.right[*]"),
            ).value,
        )
    }

    @Test
    fun jsonPathCollectionRejectsScalarAndObjectResultsInsteadOfWrappingThem() {
        assertIs<EngineResult.Failure>(
            JsonPathRuleEvaluator.evaluateElements(document, "$.meta.count"),
        )
        assertIs<EngineResult.Failure>(
            JsonPathRuleEvaluator.evaluateElements(document, "$.books[0]"),
        )
    }

    @Test
    fun typedPayloadConsumerPreservesCombinationOrderAndNativeValueTypes() {
        val payload = listOf(
            mapOf("title" to "One", "rank" to 1),
            mapOf("title" to "Two", "rank" to 2),
        )

        val result = JsonPathRuleEvaluator.evaluateValuesFromPayload(
            payload,
            "$[*].title && $[*].rank",
        )
        val values = assertIs<EngineResult.Success<List<Any?>>>(result).value

        assertEquals(listOf("One", "Two", 1, 2), values)
    }

    @Test
    fun typedPayloadConsumerUsesFirstNonEmptyFallbackBranch() {
        val payload = mapOf("books" to listOf(mapOf("title" to "Fallback")))

        val result = JsonPathRuleEvaluator.evaluateValuesFromPayload(
            payload,
            "$.missing[*] || $.books[*].title",
        )

        assertEquals(
            listOf("Fallback"),
            assertIs<EngineResult.Success<List<Any?>>>(result).value,
        )
    }

}
