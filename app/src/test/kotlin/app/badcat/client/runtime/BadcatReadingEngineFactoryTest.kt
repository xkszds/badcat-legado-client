package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceRuntimeDiagnostics
import app.badcat.engine.SourceScriptEvaluationDiagnostic
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.sourceIdentityHashForDiagnostics
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class BadcatReadingEngineFactoryTest {

    @Test
    fun observedScriptRuntimeReportsElapsedTimeAndTypedFailureWithoutScriptData() = runBlocking {
        val events = mutableListOf<SourceScriptEvaluationDiagnostic>()
        val diagnostics = object : SourceRuntimeDiagnostics {
            override fun onScriptEvaluation(event: SourceScriptEvaluationDiagnostic) {
                events += event
            }
        }
        val delegate = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Failure(
                EngineErrorCode.RULE_TIMEOUT,
                "fixture timeout",
            )
        }
        val runtime = ObservedSourceScriptRuntime(delegate, diagnostics)
        val source = BookSource(
            id = "https://reader.example/source",
            name = "Fixture",
            baseUrl = "https://reader.example/",
        )

        val result = runtime.evaluate(source, "secret-script-content", mapOf("result" to "private-body"))

        assertEquals(EngineErrorCode.RULE_TIMEOUT, (result as EngineResult.Failure).code)
        assertEquals(1, events.size)
        assertEquals(sourceIdentityHashForDiagnostics(source.id), events.single().sourceIdentityHash)
        assertEquals("RULE_TIMEOUT", events.single().errorCode)
        org.junit.Assert.assertTrue(events.single().elapsedMillis >= 0L)
        assertEquals(false, events.single().toString().contains("secret-script-content"))
        assertEquals(false, events.single().toString().contains("private-body"))
    }


    @Test
    fun observedScriptRuntimePreservesCoroutineCancellation() = runBlocking {
        val events = mutableListOf<SourceScriptEvaluationDiagnostic>()
        val diagnostics = object : SourceRuntimeDiagnostics {
            override fun onScriptEvaluation(event: SourceScriptEvaluationDiagnostic) {
                events += event
            }
        }
        val delegate = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                throw kotlinx.coroutines.CancellationException("fixture cancellation")
            }
        }
        val source = BookSource(
            id = "https://reader.example/source",
            name = "Fixture",
            baseUrl = "https://reader.example/",
        )

        try {
            ObservedSourceScriptRuntime(delegate, diagnostics).evaluate(source, "cancel-me", emptyMap())
            throw AssertionError("Expected coroutine cancellation to propagate")
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            assertEquals("fixture cancellation", cancelled.message)
        }

        assertEquals("CANCELLED", events.single().errorCode)
    }

    @Test
    fun observedScriptRuntimeIgnoresDiagnosticSinkFailures() = runBlocking {
        val diagnostics = object : SourceRuntimeDiagnostics {
            override fun onScriptEvaluation(event: SourceScriptEvaluationDiagnostic) {
                error("diagnostic sink unavailable")
            }
        }
        val delegate = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("ok")
        }
        val source = BookSource("https://reader.example/source", "Fixture", "https://reader.example/")

        val result = ObservedSourceScriptRuntime(delegate, diagnostics)
            .evaluate(source, "return 'ok'", emptyMap())

        assertEquals(EngineResult.Success("ok"), result)
    }

    @Test
    fun ajaxReturnsNullWhenTheHttpResponseHasNoBodyEntity() {
        val response = SourceHttpResponse(
            statusCode = 204,
            finalUrl = "https://example.com/empty",
            body = "",
            bodyPresent = false,
        )

        assertEquals(null, sourceAjaxResponseBody(response))
    }

    @Test
    fun ajaxReturnsResponseBodyForNonSuccessfulHttpStatus() {
        val response = SourceHttpResponse(
            statusCode = 404,
            finalUrl = "https://example.com/missing",
            body = "source-specific not-found page",
        )

        assertEquals("source-specific not-found page", sourceAjaxResponseBody(response))
    }
    @Test
    fun forwardsAnalyzeUrlSourceRegexAndWebViewRequestContextToAndroidHost() {
        val source = app.badcat.engine.BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
        )
        val request = app.badcat.engine.LegadoWebViewRequest(
            sourceId = source.id,
            sourceName = source.name,
            url = "https://reader.example/search",
            html = null,
            javascript = "return document.title",
            headers = mapOf("User-Agent" to "FixtureAgent"),
            delayMillis = 1500L,
            timeoutMillis = 60_000L,
            sourceRegex = """https://cdn\.example/.*\.js""",
        )

        val hostRequest = createSourceWebViewRequest(
            source = source,
            request = request,
            defaultUserAgent = "DefaultAgent",
            cookieHeader = "sid=fixture",
        )

        assertEquals(source.id, hostRequest.sourceId)
        assertEquals(source.name, hostRequest.sourceName)
        assertEquals(request.url, hostRequest.url)
        assertEquals(request.javascript, hostRequest.javascript)
        assertEquals("FixtureAgent", hostRequest.userAgent)
        assertEquals("sid=fixture", hostRequest.cookieHeader)
        assertEquals(1500L, hostRequest.delayMillis)
        assertEquals(60_000L, hostRequest.timeoutMillis)
        assertEquals(request.sourceRegex, hostRequest.sourceRegex)
    }

}
