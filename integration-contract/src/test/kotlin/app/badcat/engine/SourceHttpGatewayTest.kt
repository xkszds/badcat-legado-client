package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SourceHttpGatewayTest {
    private class RecordingClient : SourceRequestClient {
        var captured: SourceHttpRequest? = null
        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            captured = request
            return EngineResult.Success(SourceHttpResponse(200, request.url, body = "<html>ok</html>"))
        }
    }

    private fun source(enabled: Boolean = true) = BookSource(
        id = "fixture-source", name = "Fixture", baseUrl = "https://reader.example/",
        enabled = enabled, header = """{"User-Agent":"BadcatFixture"}""",
        searchUrl = "/search?q={{key}}",
    )


    @Test
    fun webViewGetUsesTypedHostAndSkipsHttpTransport() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        var captured: LegadoWebViewRequest? = null
        val gateway = SourceHttpGateway(
            client = client,
            sourceWebViewExecutor = { _, request ->
                captured = request
                EngineResult.Success(SourceHttpResponse(200, request.url.orEmpty(), body = "<html>rendered</html>"))
            },
        )

        val result = gateway.execute(
            source(),
            """/search, {"webView":true,"webJs":"return document.title","webViewDelayTime":1500,"timeout":5000}""",
            webViewJavaScript = "return fallback",
        )
        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
        assertEquals(null, client.captured)
        assertEquals("https://reader.example/search", captured?.url)
        assertEquals(null, captured?.html)
        assertEquals("return document.title", captured?.javascript)
        assertEquals(1500L, captured?.delayMillis)
        // URL-option timeout belongs to the HTTP client; BackstageWebView has its own 60s timeout.
        assertEquals(60_000L, captured?.timeoutMillis)
        assertEquals("<html>rendered</html>", response.body)
    }

    @Test
    fun webViewPostLoadsTheHttpResponseHtmlAtItsFinalUrl() = kotlinx.coroutines.runBlocking {
        var capturedRequest: SourceHttpRequest? = null
        var capturedWebView: LegadoWebViewRequest? = null
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                capturedRequest = request
                return EngineResult.Success(
                    SourceHttpResponse(200, "https://reader.example/search/result", body = "<html>post result</html>"),
                )
            }
        }
        val gateway = SourceHttpGateway(
            client = client,
            sourceWebViewExecutor = { _, request ->
                capturedWebView = request
                EngineResult.Success(SourceHttpResponse(200, request.url.orEmpty(), body = "<html>rendered post</html>"))
            },
        )

        val result = gateway.execute(
            source(),
            """/search, {"method":"POST","body":"q=cat","webView":true,"webJs":"return document.body.innerHTML","timeout":5000}""",
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals("POST", capturedRequest?.method)
        assertEquals("q=cat", capturedRequest?.body)
        assertEquals(5_000L, capturedRequest?.timeoutMillis)
        assertEquals(60_000L, capturedWebView?.timeoutMillis)
        assertEquals("https://reader.example/search/result", capturedWebView?.url)
        assertEquals("<html>post result</html>", capturedWebView?.html)
        assertEquals("return document.body.innerHTML", capturedWebView?.javascript)
    }

    @Test
    fun webViewUsesGetStrResponseJsFallbackAndForwardsSourceRegex() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        var captured: LegadoWebViewRequest? = null
        val gateway = SourceHttpGateway(
            client = client,
            sourceWebViewExecutor = { _, request ->
                captured = request
                EngineResult.Success(SourceHttpResponse(200, request.url.orEmpty(), body = "captured"))
            },
        )

        val result = gateway.execute(
            source = source(),
            ruleUrl = """/search, {"webView":true}""",
            webViewJavaScript = "return document.title",
            sourceRegex = "https://cdn\\.example/.*\\.js",
        )

        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals("return document.title", captured?.javascript)
        assertEquals("https://cdn\\.example/.*\\.js", captured?.sourceRegex)
        assertEquals(60_000L, captured?.timeoutMillis)
        assertEquals(null, client.captured)
    }

    @Test
    fun blankWebJsTakesPrecedenceOverGetStrResponseJsFallback() = kotlinx.coroutines.runBlocking {
        var captured: LegadoWebViewRequest? = null
        val gateway = SourceHttpGateway(
            client = RecordingClient(),
            sourceWebViewExecutor = { _, request ->
                captured = request
                EngineResult.Success(SourceHttpResponse(200, request.url.orEmpty(), body = "captured"))
            },
        )

        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(
                source(),
                """/search, {"webView":true,"webJs":""}""",
                webViewJavaScript = "return document.title",
            ),
        )
        assertEquals("", captured?.javascript)
    }

    @Test
    fun webViewPostReturnsRedirectWhenPinnedRedirectOptionIsFalse() = kotlinx.coroutines.runBlocking {
        var webViewCalled = false
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(SourceHttpResponse(302, request.url, body = "redirect"))
        }
        val gateway = SourceHttpGateway(
            client = client,
            sourceWebViewExecutor = { _, request ->
                webViewCalled = true
                EngineResult.Success(SourceHttpResponse(200, request.url.orEmpty(), body = "unexpected"))
            },
        )

        val result = gateway.execute(
            source(),
            """/search, {"method":"POST","body":"q=cat","webView":true,"followRedirects":false}""",
        )
        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
        assertEquals(302, response.statusCode)
        assertEquals("redirect", response.body)
        assertEquals(false, webViewCalled)
    }

    @Test
    fun webViewWithoutAHostFailsClosedBeforeNetworkDispatch() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val result = SourceHttpGateway(client).execute(
            source(),
            """/search, {"webView":true}""",
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        assertEquals(null, client.captured)
    }

    @Test
    fun resolvesPageAndOptionsThenExecutesTransportRequest() {
        val client = RecordingClient()
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client).execute(
                source(),
                "/search?page=<1,2,3>,{\"method\":\"POST\",\"headers\":{\"X-Test\":\"yes\"},\"body\":\"q=cat\"}",
                page = 2,
            )
        }
        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
        val request = requireNotNull(client.captured)
        assertEquals(200, response.statusCode)
        assertEquals("https://reader.example/search?page=2", request.url)
        assertEquals("POST", request.method)
        assertEquals("BadcatFixture", request.headers["User-Agent"])
        assertEquals("yes", request.headers["X-Test"])
        assertEquals("q=cat", request.body)
    }

    @Test
    fun searchGatewayCarriesResolvedDnsOptionToTransport() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val result = SourceHttpGateway(client).execute(
            source(),
            """/search, {"resolveIp":"192.0.2.10"}""",
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals("192.0.2.10", requireNotNull(client.captured).dnsIp)
    }

    @Test
    fun disabledSourceDoesNotReachTransport() {
        val client = RecordingClient()
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client).execute(source(enabled = false), "/search")
        }
        assertIs<EngineResult.Failure>(result)
        assertTrue(client.captured == null)
    }

    @Test
    fun unsupportedScriptRuleDoesNotReachTransportWithoutOptInEvaluator() {
        val client = RecordingClient()
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client).execute(source(), "/search?key={{key}}", key = "cat")
        }
        assertIs<EngineResult.Failure>(result)
        assertTrue(client.captured == null)
    }

    @Test
    fun expandsKeyBeforeUriEncodingAndRequestExecution() {
        val client = RecordingClient()
        val evaluator = LegadoEmbeddedScriptEvaluator { script, key, _ ->
            assertEquals("key", script)
            EngineResult.Success(key)
        }
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client, evaluator).execute(source(), "/search?q={{key}}", key = "雪 猫")
        }
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals("https://reader.example/search?q=%E9%9B%AA%20%E7%8C%AB", requireNotNull(client.captured).url)
    }

    @Test
    fun searchUrlDollarTemplateIsEvaluatedAsJavaScriptNotJsonPath() {
        val client = RecordingClient()
        val seenScripts = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String, page: Int): EngineResult<Any?> {
                seenScripts += script
                return EngineResult.Success("javascript-value")
            }
        }
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client, evaluator).execute(
                source(),
                "/search?filter={{$.filter}}",
                resolveJsonPathUrlTemplates = false,
            )
        }

        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals(listOf("$.filter"), seenScripts)
        assertEquals(
            "https://reader.example/search?filter=javascript-value",
            requireNotNull(client.captured).url,
        )
    }

    @Test
    fun evaluatorProviderUsesTheCurrentSourceForEveryRequest() {
        val client = RecordingClient()
        val seenContexts = mutableListOf<String>()
        val gateway = SourceHttpGateway(
            client = client,
            embeddedScriptEvaluatorProvider = { currentSource ->
                LegadoEmbeddedScriptEvaluator { script, key, page ->
                    assertEquals("key", script)
                    seenContexts += "${currentSource.id}:${key}:${page}"
                    EngineResult.Success("${currentSource.id}-$key-$page")
                }
            },
        )
        kotlinx.coroutines.runBlocking {
            assertIs<EngineResult.Success<SourceHttpResponse>>(
                gateway.execute(source().copy(id = "source-a"), "/s?q={{key}}", key = "x"),
            )
            assertIs<EngineResult.Success<SourceHttpResponse>>(
                gateway.execute(source().copy(id = "source-b"), "/s?q={{key}}", key = "y"),
            )
        }
        assertEquals(listOf("source-a:x:1", "source-b:y:1"), seenContexts)
        assertTrue(requireNotNull(client.captured).url.contains("source-b-y"))
    }

    @Test
    fun templateEvaluationFailureNeverReachesTransport() {
        val client = RecordingClient()
        val evaluator = LegadoEmbeddedScriptEvaluator { _, _, _ ->
            EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "blocked")
        }
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client, evaluator).execute(source(), "/search?q={{key}}", key = "cat")
        }
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        assertTrue(client.captured == null)
    }

    @Test
    fun incompleteInterpolationMarkerNeverReachesTransport() {
        val client = RecordingClient()
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client).execute(source(), "/search?q={{key")
        }
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
        assertTrue(client.captured == null)
    }

    @Test
    fun evaluatesUpstreamAtJsUrlRulesBeforeUriResolution() {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String, page: Int): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateWithResult(
                script: String,
                key: String,
                page: Int,
                result: String,
            ): EngineResult<Any?> {
                assertEquals("return result + key + '-' + page", script)
                assertEquals("https://reader.example/search?q=", result)
                return EngineResult.Success("$result$key-$page")
            }
        }
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client, evaluator).execute(
                source(),
                "https://reader.example/search?q=@js:return result + key + '-' + page",
                key = "cat",
                page = 2,
            )
        }
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals("https://reader.example/search?q=cat-2", requireNotNull(client.captured).url)
    }

    @Test
    fun evaluatesJsTagWithCurrentResultBindingAndPreservesSuffix() {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String, page: Int): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateWithResult(
                script: String,
                key: String,
                page: Int,
                result: String,
            ): EngineResult<Any?> {
                assertEquals("return result + '/next'", script)
                assertEquals("https://reader.example/chapter/1", result)
                return EngineResult.Success("$result/next")
            }
        }
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client, evaluator).execute(
                source(),
                "https://reader.example/chapter/1<js>return result + '/next'</js>",
            )
        }
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals("https://reader.example/chapter/1/next", requireNotNull(client.captured).url)
    }

    @Test
    fun executesUrlOptionJsBeforeRequestAndBodyJsAfterResponse() = kotlinx.coroutines.runBlocking {
        val seen = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                seen += request.url
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "  response  "))
            }
        }
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String, page: Int): EngineResult<Any?> =
                EngineResult.Success(script)

            override suspend fun evaluateWithResult(
                script: String,
                key: String,
                page: Int,
                result: String,
            ): EngineResult<Any?> = EngineResult.Success(
                when (script) {
                    "url" -> "$result/v2"
                    "body" -> result.trim()
                    else -> result
                }
            )
        }
        val gateway = SourceHttpGateway(client, evaluator)
        val result = gateway.execute(
            source = source(),
            ruleUrl = """/search,{"js":"url","bodyJs":"body"}""",
        )
        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
        assertEquals("https://reader.example/search/v2", seen.single())
        assertEquals("response", response.body)
    }

    @Test
    fun resolvedSourceHeaderRulesAreAppliedBeforeTransport() {
        val client = RecordingClient()
        val gateway = SourceHttpGateway(
            client = client,
            sourceHeaderResolver = { source -> EngineResult.Success(mapOf("User-Agent" to "Legado-UA", "X-Source" to source.id)) },
        )
        val result = kotlinx.coroutines.runBlocking { gateway.execute(source(), "/search") }
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals("Legado-UA", requireNotNull(client.captured).headers["User-Agent"])
        assertEquals("fixture-source", requireNotNull(client.captured).headers["X-Source"])
    }
}
