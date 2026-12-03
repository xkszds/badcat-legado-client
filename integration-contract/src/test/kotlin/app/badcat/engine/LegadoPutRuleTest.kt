package app.badcat.engine

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LegadoPutRuleTest {
    @Test
    fun parsesUnquotedAssignmentsAndKeepsNestedSelectorPunctuation() {
        val parsed = assertIs<EngineResult.Success<LegadoPutRule.Parsed>>(
            LegadoPutRule.parse("""@put:{name:"meta[property='book,name']@content",author:'span.author@text'} @get:{name}"""),
        ).value

        assertEquals(2, parsed.assignments.size)
        assertEquals("name", parsed.assignments[0].key)
        assertEquals("meta[property='book,name']@content", parsed.assignments[0].rule)
        assertEquals("author", parsed.assignments[1].key)
        assertEquals("span.author@text", parsed.assignments[1].rule)
        assertEquals("@get:{name}", parsed.expression)
    }

    @Test
    fun evaluatesJavaScriptPutAssignmentsAndExpandsGetTokens() = runBlocking {
        val source = BookSource(
            id = "https://put-js.example/",
            name = "Put JS",
            baseUrl = "https://put-js.example/",
        )
        val values = mutableMapOf<String, String>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success(
                when (script) {
                    "result + ':' + page" -> bindings.getValue("result") + ":" + bindings.getValue("page")
                    else -> script
                },
            )
            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(values[key])
            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
        }
        val document = SourceDocument(
            url = "https://put-js.example/book/1",
            body = "<h1>Novel</h1>",
            page = 3,
        )

        val result = LegadoPutRule.resolve(
            source,
            "@put:{payload:@js:result + ':' + page} @get:{payload}",
            document,
            runtime,
        )

        assertEquals("<h1>Novel</h1>:3", (result as EngineResult.Success).value)
        assertEquals("<h1>Novel</h1>:3", values["payload"])
    }
    @Test
    fun parsesMultiplePutDirectivesInOneExpression() {
        val parsed = assertIs<EngineResult.Success<LegadoPutRule.Parsed>>(
            LegadoPutRule.parse("@put:{first:'one'} .item @put:{second:'two'} @get:{first}"),
        ).value
        assertEquals(listOf("first", "second"), parsed.assignments.map { it.key })
        assertEquals(".item  @get:{first}", parsed.expression)
    }

    @Test
    fun requestLocalVariablesAreSharedAcrossPutAndGetWithoutPersistingToSource() = runBlocking {
        val source = BookSource(id = "s", name = "source", baseUrl = "https://example.com")
        val local = mutableMapOf<String, String>()
        var persisted = false
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                EngineResult.Success(bindings["result"].orEmpty() + ":" + bindings["page"].orEmpty())
            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(null)
            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                persisted = true
                return EngineResult.Success(Unit)
            }
        }
        val document = SourceDocument("https://example.com/p/2", "<html/>", key = "keyword", page = 2)
        val first = LegadoPutRule.resolve(
            source, "@put:{token:@js:result + ':' + page} @get:{token}",
            document, runtime, localVariables = local,
        )
        assertEquals(EngineResult.Success("<html/>:2"), first)
        assertEquals("<html/>:2", local["token"])
        assertEquals(false, persisted)
        val second = LegadoPutRule.resolve(
            source, "@get:{token}", document, runtime, localVariables = local,
        )
        assertEquals(EngineResult.Success("<html/>:2"), second)
    }
    @Test
    fun bookAndChapterVariablesPersistInTheirAnalyzeRuleScopes() = runBlocking {
        val source = BookSource(id = "scope", name = "Scope", baseUrl = "https://scope.example/")
        val values = mutableMapOf<String, String>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                EngineResult.Success(script.substringAfter("return:"))
            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(values[key])
            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
        }
        val bookUrl = "https://scope.example/book/1"
        val chapterUrl = "https://scope.example/chapter/1"
        val document = SourceDocument(chapterUrl, "<html/>")

        assertIs<EngineResult.Success<String>>(
            LegadoPutRule.resolve(
                source, "@put:{marker:@js:return:chapter-value}", document, runtime,
                bookUrl = bookUrl, chapterUrl = chapterUrl,
            ),
        )
        assertIs<EngineResult.Success<String>>(
            LegadoPutRule.resolve(
                source, "@put:{marker:@js:return:book-value}", document, runtime,
                bookUrl = bookUrl,
            ),
        )
        assertEquals(
            "chapter-value",
            assertIs<EngineResult.Success<String>>(
                LegadoPutRule.resolve(source, "@get:{marker}", document, runtime, bookUrl = bookUrl, chapterUrl = chapterUrl),
            ).value,
        )
        assertEquals(
            "book-value",
            assertIs<EngineResult.Success<String>>(
                LegadoPutRule.resolve(source, "@get:{marker}", document, runtime, bookUrl = bookUrl),
            ).value,
        )
        assertEquals(2, values.size)
    }


    @Test
    fun captureReferencesMatchPinnedAnalyzeRuleListSemantics() = runBlocking {
        val source = BookSource(id = "capture", name = "Capture", baseUrl = "https://capture.example/")
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                EngineResult.Success(script)
            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(null)
            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> =
                EngineResult.Success(Unit)
        }
        val document = SourceDocument("https://capture.example/item", "<p/>")

        val listResult = LegadoPutRule.resolve(
            source,
            "$" + "1|$" + "2|$" + "0|$" + "3",
            document,
            runtime,
            regexGroups = listOf("whole", "first", "second"),
        )
        assertEquals(EngineResult.Success("first|second|whole|"), listResult)

        // If the prior result is not a list, upstream retains the literal token.
        val nonListResult = LegadoPutRule.resolve(
            source,
            "$" + "1",
            document,
            runtime,
            regexGroups = null,
        )
        assertEquals(EngineResult.Success("$" + "1"), nonListResult)

        // Upstream only tokenizes one or two digits; a third digit remains literal.
        val groups = (0..10).map { "g$it" }
        val twoDigitResult = LegadoPutRule.resolve(
            source,
            "$" + "100",
            document,
            runtime,
            regexGroups = groups,
        )
        assertEquals(EngineResult.Success("g100"), twoDigitResult)
    }

    @Test
    fun captureExpansionDoesNotRewriteReplacementSuffix() = runBlocking {
        val source = BookSource(id = "capture-suffix", name = "Capture suffix", baseUrl = "https://capture.example/")
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                EngineResult.Success(script)
            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(null)
            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> =
                EngineResult.Success(Unit)
        }
        val result = LegadoPutRule.resolve(
            source,
            "prefix-" + "$" + "1##old##" + "$" + "1",
            SourceDocument("https://capture.example/item", "<p/>"),
            runtime,
            regexGroups = listOf("whole", "captured"),
        )
        assertEquals(EngineResult.Success("prefix-captured##old##" + "$" + "1"), result)
    }

}
