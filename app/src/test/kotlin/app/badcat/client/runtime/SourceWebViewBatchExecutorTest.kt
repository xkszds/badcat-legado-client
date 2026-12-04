package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.SourceWebViewBatchClient
import app.badcat.engine.SourceWebViewRequest
import com.google.gson.JsonParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SourceWebViewBatchExecutorTest {
    private fun source() = BookSource(
        id = "source-batch",
        name = "Batch source",
        baseUrl = "https://reader.example.test/",
        rawJson = """{"concurrentRate":"0"}""",
    )

    private fun template() = SourceHttpRequest(
        sourceId = "source-batch",
        url = "https://reader.example.test/",
    )

    @Test
    fun ajaxAllRoutesWebViewUrlOptionThroughTheParentSessionBatchChannel() = runBlocking {
        var ordinaryHttpCalls = 0
        var nestedCalls = 0
        var capturedParentId: String? = null
        var capturedRequest: SourceWebViewRequest? = null
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                ordinaryHttpCalls += 1
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "http"))
            }
        }
        val nestedClient = object : SourceWebViewBatchClient {
            override suspend fun executeBatchChild(
                parentRequestId: String,
                request: SourceWebViewRequest,
            ): EngineResult<SourceHttpResponse> {
                nestedCalls += 1
                capturedParentId = parentRequestId
                capturedRequest = request
                return EngineResult.Success(
                    SourceHttpResponse(200, request.httpRequest.url, body = "<html>rendered by nested WebView</html>"),
                )
            }
        }
        val result = SourceWebViewBatchExecutor.execute(
            source = source(),
            template = template(),
            client = client,
            urlsJson = """["/render,{\"webView\":true,\"webJs\":\"window.__batchRendered=true;\",\"webViewDelayTime\":1200}"]""",
            skipRateLimit = true,
            ruleContext = SourceAnalyzeRuleContext(key = "keyword", page = 3),
            batchWebViewClient = nestedClient,
            parentRequestId = "parent-session-1",
        )
        val records = JsonParser.parseString(assertIs<EngineResult.Success<String>>(result).value).asJsonArray
        assertEquals(1, records.size())
        assertEquals("<html>rendered by nested WebView</html>", records[0].asJsonObject.get("body").asString)
        assertEquals(0, ordinaryHttpCalls)
        assertEquals(1, nestedCalls)
        assertEquals("parent-session-1", capturedParentId)
        assertEquals("https://reader.example.test/render", capturedRequest?.httpRequest?.url)
        assertEquals("keyword", capturedRequest?.ruleContext?.key)
        assertEquals(3, capturedRequest?.ruleContext?.page)
        assertEquals("window.__batchRendered=true;", capturedRequest?.javaScript)
        assertEquals(1_200L, capturedRequest?.delayMillis)
    }

    @Test
    fun ajaxAllWebViewPostFetchesHtmlBeforeOpeningTheNestedSession() = runBlocking {
        var ordinaryCalls = 0
        var nestedRequest: SourceWebViewRequest? = null
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                ordinaryCalls += 1
                assertEquals("POST", request.method)
                assertEquals("q=cat", request.body)
                return EngineResult.Success(
                    SourceHttpResponse(
                        201,
                        "https://reader.example.test/submit/final",
                        headers = mapOf("X-Post" to listOf("ok")),
                        body = "<html>post result</html>",
                        contentType = "text/html; charset=utf-8",
                        statusMessage = "Created",
                    ),
                )
            }
        }
        val nestedClient = object : SourceWebViewBatchClient {
            override suspend fun executeBatchChild(
                parentRequestId: String,
                request: SourceWebViewRequest,
            ): EngineResult<SourceHttpResponse> {
                nestedRequest = request
                return EngineResult.Success(
                    SourceHttpResponse(200, request.preloadedResponse?.finalUrl.orEmpty(), body = "rendered post"),
                )
            }
        }
        val result = SourceWebViewBatchExecutor.execute(
            source = source(),
            template = template(),
            client = client,
            urlsJson = """["/submit,{\"method\":\"POST\",\"body\":\"q=cat\",\"webView\":true}"]""",
            skipRateLimit = true,
            batchWebViewClient = nestedClient,
            parentRequestId = "parent-session-post",
        )
        val record = JsonParser.parseString(assertIs<EngineResult.Success<String>>(result).value)
            .asJsonArray[0].asJsonObject
        assertEquals(1, ordinaryCalls)
        assertEquals("rendered post", record.get("body").asString)
        assertEquals("POST", nestedRequest?.httpRequest?.method)
        assertEquals("https://reader.example.test/submit/final", nestedRequest?.preloadedResponse?.finalUrl)
        assertEquals(201, nestedRequest?.preloadedResponse?.statusCode)
        assertEquals("Created", nestedRequest?.preloadedResponse?.statusMessage)
    }

    @Test
    fun ajaxAllPreservesInputOrderAndFullResponseMetadata() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                if (request.url.endsWith("/first")) delay(30)
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = if (request.url.endsWith("/second")) 201 else 200,
                        finalUrl = request.url,
                        headers = mapOf("X-Test" to listOf("one", "two")),
                        body = "body:" + request.url.substringAfterLast('/'),
                        statusMessage = if (request.url.endsWith("/second")) "Created" else "OK",
                    ),
                )
            }
        }
        val result = SourceWebViewBatchExecutor.execute(
            source(), template(), client,
            """["/first","/second"]""",
            skipRateLimit = true,
        )
        val json = assertIs<EngineResult.Success<String>>(result).value
        val array = JsonParser.parseString(json).asJsonArray
        assertEquals(2, array.size())
        assertEquals("body:first", array[0].asJsonObject.get("body").asString)
        assertEquals("body:second", array[1].asJsonObject.get("body").asString)
        assertEquals(201, array[1].asJsonObject.get("code").asInt)
        assertEquals("Created", array[1].asJsonObject.get("message").asString)
        assertEquals("https://reader.example.test/second", array[1].asJsonObject.get("url").asString)
        assertEquals("one", array[1].asJsonObject.getAsJsonObject("headers").getAsJsonArray("X-Test")[0].asString)
        assertTrue(array[1].asJsonObject.get("successful").asBoolean)
        assertTrue(array[1].asJsonObject.get("callTime").asInt >= 0)
    }

    @Test
    fun rawRequestFacadeMetadataPreservesMethodHeadersAndBodyShape() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        201, request.url, body = "created",
                        actualRequestMethod = "POST",
                        actualRequestHeaders = mapOf(
                            "X-Request" to listOf("wire-value"),
                            "Content-Type" to listOf("text/plain"),
                        ),
                        actualRequestBodyLength = "猫".toByteArray(Charsets.UTF_8).size.toLong(),
                        actualRequestBodyContentType = "text/plain",
                        rawResponse = app.badcat.engine.SourceHttpResponseMetadata(
                            code = 201,
                            message = "Created",
                            protocol = "HTTP_1_1",
                            headers = mapOf("X-Response" to listOf("one")),
                            requestUrl = "https://reader.example.test/submit",
                            requestMethod = "POST",
                            requestHeaders = mapOf("X-Request" to listOf("wire-value")),
                            requestBodyLength = "猫".toByteArray(Charsets.UTF_8).size.toLong(),
                            requestBodyContentType = "text/plain",
                            bodyContentLength = 7L,
                            bodyContentType = "text/plain",
                            sentRequestAtMillis = 100L,
                            receivedResponseAtMillis = 125L,
                            priorResponse = app.badcat.engine.SourceHttpResponseMetadata(
                                code = 302,
                                message = "Found",
                                protocol = "HTTP_1_1",
                                headers = mapOf("Location" to listOf("https://reader.example.test/submit")),
                                requestUrl = "https://reader.example.test/start",
                                requestMethod = "GET",
                                sentRequestAtMillis = 50L,
                                receivedResponseAtMillis = 60L,
                            ),
                        ),
                    ),
                )
        }
        val result = SourceWebViewBatchExecutor.execute(
            source(), template(), client,
            """["https://reader.example.test/submit, {\"method\":\"POST\",\"headers\":{\"X-Request\":\"yes\",\"Content-Type\":\"text/plain\"},\"body\":\"猫\"}"]""",
            skipRateLimit = true,
        )
        val item = JsonParser.parseString(assertIs<EngineResult.Success<String>>(result).value)
            .asJsonArray[0].asJsonObject
        assertEquals("POST", item.get("requestMethod").asString)
        assertEquals("wire-value", item.getAsJsonObject("requestHeaders").getAsJsonArray("X-Request")[0].asString)
        assertEquals("text/plain", item.get("requestBodyContentType").asString)
        assertEquals("猫".toByteArray(Charsets.UTF_8).size.toLong(), item.get("requestBodyLength").asLong)
        val raw = item.getAsJsonObject("rawResponse")
        assertEquals("https://reader.example.test/submit", raw.get("requestUrl").asString)
        assertEquals(125L, raw.get("receivedResponseAtMillis").asLong)
        assertEquals(302, raw.getAsJsonObject("priorResponse").get("code").asInt)
        assertEquals("https://reader.example.test/start", raw.getAsJsonObject("priorResponse").get("requestUrl").asString)
    }

    @Test
    fun ajaxTestAllMapsSocketTimeoutToNegativeCallTimeResponse() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                if (request.url.endsWith("/timeout")) {
                    return EngineResult.Failure(
                        EngineErrorCode.NETWORK,
                        "request timed out",
                        java.net.SocketTimeoutException("timeout"),
                    )
                }
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "ok"))
            }
        }
        val result = SourceWebViewBatchExecutor.execute(
            source(), template(), client,
            """["/timeout","/ok"]""",
            timeoutMillis = 2_000,
            skipRateLimit = true,
            testMode = true,
        )
        val array = JsonParser.parseString(assertIs<EngineResult.Success<String>>(result).value).asJsonArray
        assertEquals(200, array[0].asJsonObject.get("code").asInt)
        assertEquals("OK", array[0].asJsonObject.get("message").asString)
        assertEquals("timeout", array[0].asJsonObject.get("body").asString)
        assertEquals(-2, array[0].asJsonObject.get("callTime").asInt)
        assertTrue(array[0].asJsonObject.get("successful").asBoolean)
        assertEquals("ok", array[1].asJsonObject.get("body").asString)
    }

    @Test
    fun batchRejectsOversizedListsAndNonStringItems() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(SourceHttpResponse(200, request.url, body = "ok"))
        }
        val tooMany = (0..SourceWebViewBatchExecutor.MAX_URLS).joinToString(",") { "\"/entry\"" }
        val oversized = SourceWebViewBatchExecutor.execute(
            source(), template(), client, "[$tooMany]", skipRateLimit = true,
        )
        assertIs<EngineResult.Failure>(oversized)

        val invalidItem = SourceWebViewBatchExecutor.execute(
            source(), template(), client, """["/ok",42]""", skipRateLimit = true,
        )
        assertIs<EngineResult.Failure>(invalidItem)
        Unit
    }


    @Test
    fun batchAppliesUrlOptionJsBodyJsAndBinaryType() = runBlocking {
        val requests = mutableListOf<SourceHttpRequest>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "raw-body",
                        bodyBytes = byteArrayOf(0x0f, 0x10),
                    ),
                )
            }
        }
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success(script)
            override suspend fun evaluateAnalyzeRuleWithResult(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
                result: Any?,
            ): EngineResult<String> = when (script) {
                "rewrite-url" -> EngineResult.Success("https://reader.example.test/rewritten")
                "rewrite-body" -> EngineResult.Success("processed:" + result.toString())
                else -> EngineResult.Success(result.toString())
            }
        }
        val context = SourceAnalyzeRuleContext(key = "keyword", page = 2)
        val result = SourceWebViewBatchExecutor.execute(
            source(), template(), client,
            """[
                "https://reader.example.test/start,{\"js\":\"rewrite-url\"}",
                "https://reader.example.test/body,{\"bodyJs\":\"rewrite-body\"}",
                "https://reader.example.test/file,{\"type\":\"bin\"}"
            ]""",
            skipRateLimit = true,
            scriptRuntime = runtime,
            ruleContext = context,
        )
        val array = JsonParser.parseString(assertIs<EngineResult.Success<String>>(result).value).asJsonArray
        assertEquals("https://reader.example.test/rewritten", requests[0].url)
        assertEquals("raw-body", array[0].asJsonObject.get("body").asString)
        assertEquals("processed:raw-body", array[1].asJsonObject.get("body").asString)
        assertTrue(requests[2].preserveBodyBytes)
        assertEquals("0f10", array[2].asJsonObject.get("body").asString)
        Unit
    }


    @Test
    fun ajaxTestAllKeepsUrlReadTimeoutSeparateFromCallTimeout() = runBlocking {
        var captured: SourceHttpRequest? = null
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                captured = request
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "ok"))
            }
        }
        val result = SourceWebViewBatchExecutor.execute(
            source(), template(), client,
            """["https://reader.example.test/search, {'timeout':4500}"]""",
            timeoutMillis = 2_000,
            skipRateLimit = true,
            testMode = true,
        )
        assertIs<EngineResult.Success<String>>(result)
        assertEquals(4_500L, captured?.readTimeoutMillis)
        assertEquals(2_000L, captured?.callTimeoutMillis)
        assertEquals(null, captured?.timeoutMillis)
    }

    @Test
    fun ajaxAllPropagatesTransportFailureInsteadOfFlatteningIt() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Failure(EngineErrorCode.NETWORK, "connection refused", java.net.ConnectException("refused"))
        }
        val result = SourceWebViewBatchExecutor.execute(
            source(), template(), client, """["/fail"]""", skipRateLimit = true,
        )
        assertIs<EngineResult.Failure>(result)
        assertEquals("refused", result.message)
    }
    @Test
    fun batchRejectsResponseBodiesThatCouldOverflowMessengerBinder() = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "x".repeat(SourceWebViewBatchExecutor.MAX_RESPONSE_CHARS + 1),
                    ),
                )
        }
        val result = SourceWebViewBatchExecutor.execute(
            source(), template(), client, """["/large"]""", skipRateLimit = true,
        )
        assertIs<EngineResult.Failure>(result)
        Unit
    }

}
