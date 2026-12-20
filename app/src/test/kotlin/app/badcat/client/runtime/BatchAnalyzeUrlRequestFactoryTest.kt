package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchAnalyzeUrlRequestFactoryTest {
    private val source = BookSource(
        id = "https://batch.example/",
        name = "Batch AnalyzeUrl",
        baseUrl = "https://batch.example/",
        header = """{"X-Source":"source-header"}""",
    )

    @Test
    fun appliesStaticAnalyzeUrlMethodHeadersBodyTimeoutRedirectRetryAndType() {
        val url = """https://batch.example/api,{"method":"POST","headers":{"X-Option":"option-header"},"body":"payload","timeout":4321,"followRedirects":false,"retry":2,"type":"text/plain"}"""
        val result = createBatchAnalyzeUrlRequest(
            source = source,
            baseUrl = source.baseUrl,
            method = "GET",
            url = url,
            body = null,
            headers = emptyMap(),
        )

        assertTrue("static URL options should be supported: $result", result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("POST", request.method)
        assertEquals("payload", request.body)
        assertEquals(4321L, request.timeoutMillis)
        assertEquals(false, request.followRedirects)
        assertEquals(2, request.retryCount)
        assertEquals("text/plain", request.type)
        assertEquals("option-header", request.headers["X-Option"])
        assertEquals("source-header", request.headers["X-Source"])
        assertFalse(request.bypassLoginHeaders)
    }

    @Test
    fun explicitAjaxTestTimeoutOverridesUrlOptionTimeout() {
        val url = """https://batch.example/api,{"timeout":1000}"""
        val result = createBatchAnalyzeUrlRequest(
            source = source,
            baseUrl = source.baseUrl,
            method = "GET",
            url = url,
            body = null,
            headers = emptyMap(),
            timeoutMillis = 9876L,
        )
        assertTrue(result is EngineResult.Success)
        assertEquals(9876L, (result as EngineResult.Success).value.timeoutMillis)
    }

    @Test
    fun bodyAndWebScriptsAndWebViewRemainFailClosed() {
        val unsupportedOptions = listOf(
            """{"bodyJs":"result = result + 'x'"}""",
            """{"webJs":"document.title"}""",
            """{"webView":true}""",
        )
        unsupportedOptions.forEach { options ->
            val result = createBatchAnalyzeUrlRequest(
                source = source,
                baseUrl = source.baseUrl,
                method = "GET",
                url = "https://batch.example/api,$options",
                body = null,
                headers = emptyMap(),
            )
            assertTrue("unsupported batch option must fail closed: $options", result is EngineResult.Failure)
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (result as EngineResult.Failure).code)
        }
    }

    @Test
    fun unresolvedUrlOptionScriptsRemainFailClosed() {
        val url = """https://batch.example/api,{"js":"url = url + '/dynamic'"}"""
        val result = createBatchAnalyzeUrlRequest(
            source = source,
            baseUrl = source.baseUrl,
            method = "GET",
            url = url,
            body = null,
            headers = emptyMap(),
        )
        assertTrue(result is EngineResult.Failure)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (result as EngineResult.Failure).code)
    }
}
