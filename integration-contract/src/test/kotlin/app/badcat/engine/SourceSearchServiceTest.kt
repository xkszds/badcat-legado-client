package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CancellationException

class SourceSearchServiceTest {
    private class FixtureClient(
        private val response: EngineResult<SourceHttpResponse> = EngineResult.Success(
            SourceHttpResponse(
                statusCode = 200,
                finalUrl = "https://reader.example/search",
                body = """<div class="book"><h3>Search Novel</h3><a href="/book/1">Read</a></div>""",
                callTime = 123,
            ),
        ),
    ) : SourceRequestClient {
        var requestCount = 0

        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            requestCount++
            return response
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
    fun reportsSeparateRequestAndParserTimingsAndTransportCallTime() = runBlocking {
        val events = mutableListOf<SourceSearchPhaseDiagnostic>()
        val diagnostics = object : SourceRuntimeDiagnostics {
            override fun onSearchPhase(event: SourceSearchPhaseDiagnostic) {
                events += event
            }
        }
        val client = FixtureClient()
        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            SourceSearchService(
                SourceHttpGateway(client),
                diagnostics = diagnostics,
            ).search(source(), "https://reader.example/search?q=private-query", keyword = "cat"),
        )

        assertEquals(1, result.value.size)
        assertEquals(sourceIdentityHashForDiagnostics(source().id), events.first().sourceIdentityHash)
        assertTrue(events.none { it.toString().contains(source().id) })
        assertEquals(
            listOf(SourceSearchDiagnosticPhase.REQUEST, SourceSearchDiagnosticPhase.PARSE),
            events.map { it.phase },
        )
        assertEquals(200, events[0].httpStatusCode)
        assertEquals(123L, events[0].transportCallTimeMillis)
        assertEquals(1, events[1].candidateCount)
        assertTrue(events.all { it.elapsedMillis >= 0L })
        assertTrue(events.none { it.toString().contains("private-query") })
    }

    @Test
    fun reportsTypedRequestFailureWithoutRunningParser() = runBlocking {
        val events = mutableListOf<SourceSearchPhaseDiagnostic>()
        val diagnostics = object : SourceRuntimeDiagnostics {
            override fun onSearchPhase(event: SourceSearchPhaseDiagnostic) {
                events += event
            }
        }
        val client = FixtureClient(EngineResult.Failure(EngineErrorCode.NETWORK, "network failed", java.net.SocketTimeoutException("timeout")))
        val result = assertIs<EngineResult.Failure>(
            SourceSearchService(SourceHttpGateway(client), diagnostics = diagnostics)
                .search(source(), "https://reader.example/search?q=cat"),
        )

        assertEquals(EngineErrorCode.NETWORK, result.code)
        assertEquals(listOf(SourceSearchDiagnosticPhase.REQUEST), events.map { it.phase })
        assertEquals("NETWORK:SocketTimeoutException", events.single().errorCode)
    }


    @Test
    fun reportsHttpStatusBeforeReturningNetworkFailure() = runBlocking {
        val events = mutableListOf<SourceSearchPhaseDiagnostic>()
        val diagnostics = object : SourceRuntimeDiagnostics {
            override fun onSearchPhase(event: SourceSearchPhaseDiagnostic) {
                events += event
            }
        }
        val response = SourceHttpResponse(
            statusCode = 403,
            finalUrl = "https://reader.example/search",
            body = "blocked",
            callTime = 45,
        )
        val result = assertIs<EngineResult.Failure>(
            SourceSearchService(
                SourceHttpGateway(FixtureClient(EngineResult.Success(response))),
                diagnostics = diagnostics,
            ).search(source(), "https://reader.example/search?q=cat"),
        )

        assertEquals(EngineErrorCode.NETWORK, result.code)
        assertEquals(403, events.single().httpStatusCode)
        assertEquals("HTTP_STATUS", events.single().errorCode)
        assertEquals(45L, events.single().transportCallTimeMillis)
    }

    @Test
    fun reportsParserFailureSeparatelyFromSuccessfulTransport() = runBlocking {
        val events = mutableListOf<SourceSearchPhaseDiagnostic>()
        val diagnostics = object : SourceRuntimeDiagnostics {
            override fun onSearchPhase(event: SourceSearchPhaseDiagnostic) {
                events += event
            }
        }
        val invalidRules = source().copy(ruleSearchJson = """{"name":"h3@text","bookUrl":"a@href"}""")
        val result = assertIs<EngineResult.Failure>(
            SourceSearchService(
                SourceHttpGateway(FixtureClient()),
                diagnostics = diagnostics,
            ).search(invalidRules, "https://reader.example/search?q=cat"),
        )

        assertEquals(listOf(SourceSearchDiagnosticPhase.REQUEST, SourceSearchDiagnosticPhase.PARSE), events.map { it.phase })
        assertEquals(200, events.first().httpStatusCode)
        assertEquals(result.code.name, events.last().errorCode)
    }


    @Test
    fun requestCancellationIsReportedAndStillPropagates() = runBlocking {
        val events = mutableListOf<SourceSearchPhaseDiagnostic>()
        val diagnostics = object : SourceRuntimeDiagnostics {
            override fun onSearchPhase(event: SourceSearchPhaseDiagnostic) {
                events += event
            }
        }
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                throw CancellationException("fixture cancellation")
            }
        }

        try {
            SourceSearchService(SourceHttpGateway(client), diagnostics = diagnostics)
                .search(source(), "https://reader.example/search?q=cat")
            throw AssertionError("Expected request cancellation to propagate")
        } catch (cancelled: CancellationException) {
            assertEquals("fixture cancellation", cancelled.message)
        }

        assertEquals(1, events.size)
        assertEquals("CANCELLED", events.single().errorCode)
        assertEquals(SourceSearchDiagnosticPhase.REQUEST, events.single().phase)
    }

    @Test
    fun diagnosticObserverExceptionsDoNotChangeSearchResult() {
        runBlocking {
            val diagnostics = object : SourceRuntimeDiagnostics {
                override fun onSearchPhase(event: SourceSearchPhaseDiagnostic) {
                    error("diagnostic sink unavailable")
                }
            }
            val result = SourceSearchService(
                SourceHttpGateway(FixtureClient()),
                diagnostics = diagnostics,
            ).search(source(), "https://reader.example/search?q=cat")

            assertIs<EngineResult.Success<List<BookCandidate>>>(result)
        }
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
