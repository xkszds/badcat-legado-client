package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking

class SourceSearchServiceTest {
    private class FixtureClient : SourceRequestClient {
        var requestCount = 0

        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            requestCount++
            return EngineResult.Success(
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = request.url,
                    body = """<div class="book"><h3>Search Novel</h3><a href="/book/1">Read</a></div>""",
                ),
            )
        }
    }

    private fun source(enabled: Boolean = true) = BookSource(
        id = "https://reader.example/",
        name = "Fixture",
        baseUrl = "https://reader.example/",
        enabled = enabled,
        searchUrl = "https://reader.example/search?q={{key}}",
        ruleSearchJson = """{"bookList":"div.book","name":"h3@text","bookUrl":"a@href"}""",
    )

    @Test
    fun parsesDirectDetailWhenFinalResponseUrlMatchesBookUrlPattern() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = "https://reader.example/book/42",
                        body = """<h1>Direct novel</h1><p class="author">Writer</p>
                            <p class="kind">Fantasy</p><p class="count">10万字</p>
                            <a class="toc" href="/book/42/catalog">Catalog</a>""",
                    ),
                )
        }
        val source = source().copy(
            bookUrlPattern = """.*/book/\d+$""",
            ruleBookInfoJson = """{"name":"h1@text","author":"p.author@text","kind":".kind@text","wordCount":".count@text","tocUrl":"a.toc@href"}""",
        )

        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            SourceSearchService(SourceHttpGateway(client)).search(
                source,
                "https://reader.example/search?q=direct",
                keyword = "direct",
            ),
        )

        assertEquals(1, result.value.size)
        assertEquals("Direct novel", result.value.single().name)
        assertEquals("Writer", result.value.single().author)
        assertEquals("https://reader.example/book/42", result.value.single().bookUrl)
        assertEquals("Fantasy", result.value.single().kind)
        assertEquals("10万字", result.value.single().wordCount)
        assertEquals("https://reader.example/book/42/catalog", result.value.single().tocUrl)
        assertEquals(true, result.value.single().isDirectDetail)
    }

    @Test
    fun storesDirectDetailResponseWhenTocDefaultsToTheSameResponseUrl() = runBlocking {
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/book/42",
            body = "<h1>Direct novel</h1>",
        )
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(response)
        }
        var stored: SourceHttpResponse? = null
        val store = object : InitialTocResponseStore {
            override suspend fun store(response: SourceHttpResponse): String? {
                stored = response
                return "initial-toc-token"
            }

            override suspend fun consume(token: String, expectedUrl: String): SourceHttpResponse? = null
        }
        val source = source().copy(
            bookUrlPattern = """.*/book/\d+$""",
            ruleBookInfoJson = """{"name":"h1@text"}""",
        )

        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            SourceSearchService(
                SourceHttpGateway(client),
                initialTocResponseStore = store,
            ).search(source, "https://reader.example/search?q=direct", keyword = "direct"),
        )

        assertEquals("initial-toc-token", result.value.single().initialTocResponseToken)
        assertEquals(response.finalUrl, stored?.finalUrl)
        assertEquals(response.body, stored?.body)
        assertEquals(response.finalUrl, result.value.single().tocUrl)
    }

    @Test
    fun fallsBackToDetailWhenBookListIsEmptyAndNoPatternIsConfigured() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = """<h1>Fallback novel</h1><p class="author">Fallback writer</p>""",
                    ),
                )
        }
        val source = source().copy(
            ruleSearchJson = """{"bookList":".missing","name":"h2@text","bookUrl":"a@href"}""",
            ruleBookInfoJson = """{"name":"h1@text","author":"p.author@text"}""",
        )

        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            SourceSearchService(SourceHttpGateway(client)).search(
                source,
                "https://reader.example/search?q=fallback",
                keyword = "fallback",
            ),
        )

        assertEquals(listOf("Fallback novel"), result.value.map { it.name })
        assertEquals("Fallback writer", result.value.single().author)
    }

    @Test
    fun missingBookListRuleUsesDetailFallbackWhenNoPatternIsConfigured() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "<h1>Detail only source</h1>"),
                )
        }
        val source = source().copy(
            ruleSearchJson = null,
            ruleBookInfoJson = """{"name":"h1@text"}""",
        )

        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            SourceSearchService(SourceHttpGateway(client)).search(
                source,
                "https://reader.example/search?q=detail",
                keyword = "detail",
            ),
        )

        assertEquals("Detail only source", result.value.single().name)
    }

    @Test
    fun doesNotUseEmptyListDetailFallbackWhenBookUrlPatternIsConfiguredButDoesNotMatch() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "<h1>Not a detail URL</h1>"),
                )
        }
        val source = source().copy(
            bookUrlPattern = """.*/book/\d+$""",
            ruleSearchJson = """{"bookList":".missing","name":"h2@text","bookUrl":"a@href"}""",
            ruleBookInfoJson = """{"name":"h1@text"}""",
        )

        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            SourceSearchService(SourceHttpGateway(client)).search(
                source,
                "https://reader.example/search?q=none",
                keyword = "none",
            ),
        )

        assertEquals(emptyList(), result.value)
    }

    @Test
    fun malformedBookUrlPatternReturnsTypedParseFailure() = runBlocking {
        val client = FixtureClient()
        val result = assertIs<EngineResult.Failure>(
            SourceSearchService(SourceHttpGateway(client)).search(
                source().copy(bookUrlPattern = "["),
                "https://reader.example/search?q=bad",
                keyword = "bad",
            ),
        )

        assertEquals(EngineErrorCode.PARSE, result.code)
        assertEquals(1, client.requestCount)
    }

    @Test
    fun rejectsDisabledSourceBeforeNetworkRequest() = runBlocking {
        val client = FixtureClient()
        val result = SourceSearchService(SourceHttpGateway(client)).search(
            source(enabled = false),
            "https://reader.example/search?q=cat",
        )
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
        assertEquals(0, client.requestCount)
    }

    @Test
    fun executesJavaScriptFieldRulesOnEachSearchCardThroughProductionService() = runBlocking {
        val client = FixtureClient()
        val calls = mutableListOf<Pair<String, String>>()
        val scriptRuntime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                calls += script to bindings["result"].orEmpty()
                return EngineResult.Success("Script title")
            }
        }
        val scriptedSource = source().copy(
            ruleSearchJson = """{"bookList":"div.book","name":"@js:extractTitle(result)","bookUrl":"a@href"}""",
        )
        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            SourceSearchService(SourceHttpGateway(client), scriptRuntime = scriptRuntime).search(
                scriptedSource,
                "https://reader.example/search?q=cat",
            ),
        )
        assertEquals(listOf("Script title"), result.value.map { it.name })
        assertEquals(1, calls.size)
        assertEquals("extractTitle(result)", calls.single().first)
        assertEquals(true, calls.single().second.contains("Search Novel"))
    }

    @Test
    fun acceptsMainJsSourceWhenBoundedRuntimeIsConfigured() = runBlocking {
        val client = FixtureClient()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("MainJs title")
        }
        val scriptedSource = source().copy(
            mainJs = "function sharedHelper() { return 'ready'; }",
            ruleSearchJson = """{"bookList":"div.book","name":"@js:sharedHelper()","bookUrl":"a@href"}""",
        )

        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            SourceSearchService(SourceHttpGateway(client), scriptRuntime = runtime).search(
                scriptedSource,
                "https://reader.example/search?q=cat",
            ),
        )

        assertEquals(listOf("MainJs title"), result.value.map { it.name })
        assertEquals(1, client.requestCount)
    }

    @Test
    fun rejectsMainJsSourceWhenNoRuntimeIsConfigured() = runBlocking {
        val client = FixtureClient()
        val result = assertIs<EngineResult.Failure>(
            SourceSearchService(SourceHttpGateway(client)).search(
                source().copy(mainJs = "function sharedHelper() { return 'ready'; }"),
                "https://reader.example/search?q=cat",
            ),
        )

        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, result.code)
        assertEquals(0, client.requestCount)
    }

    @Test
    fun evaluatesDollarExpressionsInSearchUrlAsJavaScript() = runBlocking {
        val client = FixtureClient()
        val seenScripts = mutableListOf<String>()
        val evaluator = LegadoEmbeddedScriptEvaluator { script, _, _ ->
            seenScripts += script
            EngineResult.Success("javascript-filter")
        }

        val result = SourceSearchService(
            SourceHttpGateway(client, embeddedScriptEvaluator = evaluator),
        ).search(
            source(),
            "/search?filter={{$.filter}}",
        )

        assertIs<EngineResult.Success<List<BookCandidate>>>(result)
        assertEquals(listOf("$.filter"), seenScripts)
        assertEquals(1, client.requestCount)
    }

    @Test
    fun parsesEnabledSourceSearchResults() = runBlocking {
        val client = FixtureClient()
        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            SourceSearchService(SourceHttpGateway(client)).search(
                source(),
                "https://reader.example/search?q=cat",
            ),
        )
        assertEquals(1, client.requestCount)
        assertEquals(listOf("Search Novel"), result.value.map { it.name })
        assertEquals(listOf("https://reader.example/book/1"), result.value.map { it.bookUrl })
    }
}
