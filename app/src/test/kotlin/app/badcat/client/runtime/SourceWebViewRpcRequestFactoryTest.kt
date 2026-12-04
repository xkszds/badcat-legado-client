package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceWebViewRpcRequestFactoryTest {
    private val source = BookSource(
        id = "https://reader.example/source.json",
        name = "Fixture",
        baseUrl = "https://reader.example/",
        header = """{"X-Source":"source-value"}""",
    )
    private val template = SourceHttpRequest(
        sourceId = source.id,
        url = "https://reader.example/current",
        sourceBaseUrl = source.baseUrl,
        automaticLoginHeaders = mapOf("X-Login" to "session"),
    )

    @Test
    fun ajaxAwaitUsesAnalyzeUrlOptionsAndSourceTransportContext() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "ajaxAwait",
            listOf(
                """https://reader.example/search, {'method':'POST','body':'q=cat','headers':{'X-Rule':'rule-value'},'timeout':4500,'followRedirects':false,'retry':0}""",
            ),
        )

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("POST", request.method)
        assertEquals("q=cat", request.body)
        assertEquals(4_500L, request.readTimeoutMillis)
        assertEquals(9_000L, request.callTimeoutMillis)
        assertFalse(request.followRedirects ?: true)
        assertEquals(0, request.retryCount)
        assertEquals("source-value", request.headers["X-Source"])
        assertEquals("rule-value", request.headers["X-Rule"])
        assertEquals("session", request.automaticLoginHeaders["X-Login"])
    }

    @Test
    fun analyzeUrlWebViewHelpersUseZeroRetriesByDefault() {
        val ajax = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "ajaxAwait",
            listOf("https://reader.example/search"),
        )
        val connect = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "connectAwait",
            listOf("https://reader.example/search"),
        )

        assertTrue(ajax is EngineResult.Success)
        assertTrue(connect is EngineResult.Success)
        val ajaxRequest = (ajax as EngineResult.Success).value
        val connectRequest = (connect as EngineResult.Success).value
        assertEquals(0, ajaxRequest.retryCount)
        assertEquals(0, connectRequest.retryCount)
        assertEquals("session", ajaxRequest.automaticLoginHeaders["X-Login"])
        assertEquals("session", connectRequest.automaticLoginHeaders["X-Login"])
    }

    @Test
    fun explicitAjaxAwaitTimeoutOverridesUrlOptionTimeout() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "ajaxAwait",
            listOf(
                """https://reader.example/search, {'timeout':4500}""",
                "9000",
            ),
        )

        assertTrue(result is EngineResult.Success)
        assertEquals(4_500L, (result as EngineResult.Success).value.readTimeoutMillis)
        assertEquals(9_000L, (result as EngineResult.Success).value.callTimeoutMillis)
    }


    @Test
    fun ajaxAllAwaitKeepsUrlReadTimeoutWithoutAddingCallTimeout() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "ajaxAllAwait",
            listOf("""https://reader.example/search, {'timeout':4500}"""),
        )

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals(4_500L, request.readTimeoutMillis)
        assertEquals(null, request.callTimeoutMillis)
    }

    @Test
    fun getAwaitRetainsRedirectResponseInsteadOfFollowingIt() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "getAwait",
            listOf("https://reader.example/redirect", """{"X-Test":"yes"}""", "7000"),
        )

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("GET", request.method)
        assertEquals(7000L, request.timeoutMillis)
        assertFalse(request.followRedirects ?: true)
        assertEquals(0, request.retryCount)
        assertEquals("yes", request.headers["X-Test"])
    }

    @Test
    fun connectAwaitParsesAnalyzeUrlOptionsAndHonorsExplicitHeaderOverride() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "connectAwait",
            listOf(
                """https://reader.example/api, {'method':'POST','body':'q=cat','headers':{'X-Option':'option'},'timeout':4500,'followRedirects':false,'retry':0}""",
                """{"X-Explicit":"explicit"}""",
                "9000",
            ),
        )

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("POST", request.method)
        assertEquals("q=cat", request.body)
        assertEquals(4_500L, request.readTimeoutMillis)
        assertEquals(9_000L, request.callTimeoutMillis)
        assertFalse(request.followRedirects ?: true)
        assertEquals(0, request.retryCount)
        assertEquals("explicit", request.headers["X-Explicit"])
        assertEquals("option", request.headers["X-Option"])
        assertEquals(null, request.headers["X-Source"])
        assertEquals(emptyMap<String, String>(), request.automaticLoginHeaders)
    }

    @Test
    fun connectAwaitUsesSourceHeadersWhenExplicitHeaderIsOmitted() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "connectAwait",
            listOf("https://reader.example/api"),
        )

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("source-value", request.headers["X-Source"])
        assertEquals("session", request.automaticLoginHeaders["X-Login"])
    }

    @Test
    fun getAwaitUsesOnlyItsExplicitJsoupHeaderMap() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "getAwait",
            listOf("https://reader.example/book", """{"X-Explicit":"yes"}"""),
        )

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("yes", request.headers["X-Explicit"])
        assertEquals(null, request.headers["X-Source"])
        assertEquals(emptyMap<String, String>(), request.automaticLoginHeaders)
    }

    @Test
    fun jsoupHelpersDefaultToPinnedNineSecondTimeout() {
        val cases = listOf(
            "getAwait" to listOf("https://reader.example/book", """{}"""),
            "headAwait" to listOf("https://reader.example/book", """{}"""),
            "postAwait" to listOf("https://reader.example/book", "q=cat", """{}"""),
        )

        cases.forEach { (functionName, params) ->
            val result = SourceWebViewRpcRequestFactory.create(source, template, functionName, params)
            assertTrue(result is EngineResult.Success)
            val request = (result as EngineResult.Success).value
            assertEquals(9_000L, request.timeoutMillis)
            assertEquals(emptyMap<String, String>(), request.automaticLoginHeaders)
        }
    }

    @Test
    fun postAwaitUsesExplicitBodyHeadersAndNoRedirectFollowing() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "postAwait",
            listOf("https://reader.example/post", "q=cat", """{"Content-Type":"application/x-www-form-urlencoded"}""", "8000"),
        )

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("POST", request.method)
        assertEquals("q=cat", request.body)
        assertEquals(8000L, request.timeoutMillis)
        assertEquals(null, request.headers["X-Source"])
        assertEquals(emptyMap<String, String>(), request.automaticLoginHeaders)
        assertFalse(request.followRedirects ?: true)
    }
    @Test
    fun ajaxAwaitRejectsNestedWebViewAndScriptOptionsWithoutAnalyzeRuleContext() {
        val nestedWebView = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "ajaxAwait",
            listOf("""https://reader.example/page, {'webView':true}"""),
        )
        val scriptedUrl = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "ajaxAwait",
            listOf("""https://reader.example/page, {'js':'return result'}"""),
        )

        assertTrue(nestedWebView is EngineResult.Failure)
        assertTrue(scriptedUrl is EngineResult.Failure)
    }

    @Test
    fun connectAwaitUsesOptionalHeadersAndPinnedNineSecondDefault() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "connectAwait",
            listOf("https://reader.example/api", """{"X-Connect":"yes"}"""),
        )

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("GET", request.method)
        assertEquals(9_000L, request.callTimeoutMillis)
        assertEquals(null, request.timeoutMillis)
        assertEquals(null, request.followRedirects)
        assertEquals(0, request.retryCount)
        assertEquals("yes", request.headers["X-Connect"])
        assertEquals(emptyMap<String, String>(), request.automaticLoginHeaders)
    }

    @Test
    fun connectAwaitAcceptsExplicitCallTimeout() {
        val result = SourceWebViewRpcRequestFactory.create(
            source,
            template,
            "connectAwait",
            listOf("https://reader.example/api", "{}", "15000"),
        )

        assertTrue(result is EngineResult.Success)
        assertEquals(15_000L, (result as EngineResult.Success).value.callTimeoutMillis)
    }



    @Test
    fun analyzeUrlHelpersUsePinnedNineSecondDefaultAndMalformedTimeoutFallsBack() {
        val cases = listOf(
            "ajaxAwait" to listOf("https://reader.example/ajax"),
            "connectAwait" to listOf("https://reader.example/connect"),
            "ajaxAwait" to listOf("https://reader.example/ajax", "not-a-number"),
            "connectAwait" to listOf("https://reader.example/connect", null, "not-a-number"),
        )
        cases.forEach { (functionName, params) ->
            val result = SourceWebViewRpcRequestFactory.create(source, template, functionName, params)
            assertTrue(result is EngineResult.Success)
            val request = (result as EngineResult.Success).value
            assertEquals(9_000L, request.callTimeoutMillis)
        }
    }

    @Test
    fun jsoupHelpersTreatMalformedHeaderJsonAsAnEmptyMapLikeUpstream() {
        val cases = listOf(
            "getAwait" to listOf("https://reader.example/book", "not-json"),
            "headAwait" to listOf("https://reader.example/book", "{\"X\":"),
            "postAwait" to listOf("https://reader.example/book", "q=cat", "not-json"),
        )
        cases.forEach { (functionName, params) ->
            val result = SourceWebViewRpcRequestFactory.create(source, template, functionName, params)
            assertTrue(result is EngineResult.Success)
            val request = (result as EngineResult.Success).value
            assertEquals(setOf("User-Agent"), request.headers.keys)
            assertEquals(
                app.badcat.engine.SourceRequestFactory.LEGADO_DEFAULT_USER_AGENT,
                request.headers["User-Agent"],
            )
            assertEquals(emptyMap<String, String>(), request.automaticLoginHeaders)
        }
    }

    @Test
    fun jsoupHelpersRequireTheirPinnedNonNullHeaderArgument() {
        val cases = listOf(
            "getAwait" to listOf("https://reader.example/book"),
            "headAwait" to listOf("https://reader.example/book"),
            "postAwait" to listOf("https://reader.example/book", "q=cat"),
        )
        cases.forEach { (functionName, params) ->
            val result = SourceWebViewRpcRequestFactory.create(source, template, functionName, params)
            assertTrue(result is EngineResult.Failure)
        }
    }

    @Test
    fun ajaxAwaitUsesLongTimeoutParsingButOtherHelpersUseIntParsing() {
        val ajax = SourceWebViewRpcRequestFactory.create(
            source, template, "ajaxAwait",
            listOf("https://reader.example/ajax", "2147483648"),
        )
        assertTrue(ajax is EngineResult.Failure)

        val intHelpers = listOf(
            "connectAwait" to listOf("https://reader.example/connect", null, "2147483648"),
            "getAwait" to listOf("https://reader.example/get", """{}""", "2147483648"),
            "headAwait" to listOf("https://reader.example/head", """{}""", "2147483648"),
            "postAwait" to listOf("https://reader.example/post", "q=cat", """{}""", "2147483648"),
        )
        intHelpers.forEach { (name, args) ->
            val result = SourceWebViewRpcRequestFactory.create(source, template, name, args)
            assertTrue(result is EngineResult.Success)
            val request = (result as EngineResult.Success).value
            if (name == "connectAwait") {
                assertEquals(9_000L, request.callTimeoutMillis)
            } else {
                assertEquals(9_000L, request.timeoutMillis)
            }
        }
    }

    @Test
    fun intTimeoutHelpersAcceptValuesWithinIntRangeAndRetainSafetyBounds() {
        val cases = listOf(
            "connectAwait" to listOf("https://reader.example/connect", null, "15000"),
            "getAwait" to listOf("https://reader.example/get", """{}""", "15000"),
            "headAwait" to listOf("https://reader.example/head", """{}""", "15000"),
            "postAwait" to listOf("https://reader.example/post", "q=cat", """{}""", "15000"),
        )
        cases.forEach { (name, args) ->
            val result = SourceWebViewRpcRequestFactory.create(source, template, name, args)
            assertTrue(result is EngineResult.Success)
            val request = (result as EngineResult.Success).value
            if (name == "connectAwait") {
                assertEquals(15_000L, request.callTimeoutMillis)
            } else {
                assertEquals(15_000L, request.timeoutMillis)
            }
        }
    }

}
