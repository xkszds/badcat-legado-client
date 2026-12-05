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
    fun webViewRedirectProducesPinnedLegadoPriorResponseMetadata() {
        assertEquals(
            SourceHttpPriorResponse(302, "https://reader.example/start", "Found"),
            legadoWebViewPriorResponse("https://reader.example/start", redirected = true),
        )
        assertEquals(
            null,
            legadoWebViewPriorResponse("https://reader.example/start", redirected = false),
        )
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
    fun webViewUrlOptionsAreDispatchedOnlyToTheInjectedWebViewClient() = kotlinx.coroutines.runBlocking {
        val httpClient = RecordingClient()
        val webViewClient = object : SourceWebViewClient {
            var captured: SourceWebViewRequest? = null
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                captured = request
                return EngineResult.Success(
                    SourceHttpResponse(200, request.httpRequest.url, body = "<html>rendered</html>"),
                )
            }
        }
        val result = SourceHttpGateway(
            client = httpClient,
            webViewClient = webViewClient,
        ).execute(
            source(),
            """/search,{"method":"POST","body":"q=cat","webView":true,"webJs":"document.documentElement.outerHTML","webViewDelayTime":1200}""",
            page = 4,
            key = "cat",
        )

        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
        val request = requireNotNull(webViewClient.captured)
        assertEquals("<html>rendered</html>", response.body)
        assertEquals("POST", request.httpRequest.method)
        assertEquals("q=cat", request.httpRequest.body)
        assertEquals("cat", request.ruleContext.key)
        assertEquals(4, request.ruleContext.page)
        assertEquals("document.documentElement.outerHTML", request.javaScript)
        assertEquals(1200L, request.delayMillis)
        assertEquals(source(), request.source)
        // Pinned Legado performs POST through the HTTP transport first, then
        // hands the returned document to BackstageWebView.
        assertEquals("POST", requireNotNull(httpClient.captured).method)
        assertEquals("q=cat", requireNotNull(httpClient.captured).body)
    }

    @Test
    fun browserVerificationRefetchCanForceOrdinaryHttpEvenWhenUrlOptionRequestsWebView() = kotlinx.coroutines.runBlocking {
        val httpClient = RecordingClient()
        var webViewCalled = false
        val webViewClient = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                webViewCalled = true
                return EngineResult.Success(SourceHttpResponse(200, request.httpRequest.url, body = "webview"))
            }
        }
        val result = SourceHttpGateway(httpClient, webViewClient = webViewClient).execute(
            source(),
            """/challenge,{"webView":true,"webJs":"document.documentElement.outerHTML"}""",
            useWebView = false,
        )

        assertEquals("<html>ok</html>", assertIs<EngineResult.Success<SourceHttpResponse>>(result).value.body)
        assertEquals("https://reader.example/challenge", requireNotNull(httpClient.captured).url)
        assertEquals(false, webViewCalled)
    }

    @Test
    fun webViewUrlOptionsFailClosedWhenNoAdapterIsInstalled() = kotlinx.coroutines.runBlocking {
        val httpClient = RecordingClient()
        val result = SourceHttpGateway(httpClient).execute(
            source(),
            """/search,{"webView":true}""",
        )

        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
        assertTrue(httpClient.captured == null)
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

}
