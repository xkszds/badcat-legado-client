package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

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
    fun rawByteModeKeepsOriginalBytesAndSkipsTextBodyJs() = kotlinx.coroutines.runBlocking {
        val rawBytes = byteArrayOf(0, 1, 0x7f, 0xff.toByte())
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "original-text",
                        bodyBytes = rawBytes,
                    ),
                )
        }
        val evaluated = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateSourceHeaders(source: BookSource): EngineResult<Map<String, String>> =
                EngineResult.Success(emptyMap())

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> {
                evaluated += script
                return EngineResult.Success("$result:transformed")
            }
        }

        val result = SourceHttpGateway(client, evaluator).execute(
            source(),
            """/font.ttf, {"js":"url-stage","bodyJs":"body-stage","webView":true}""",
            useWebView = false,
            rawBytes = true,
        )
        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
        assertEquals(rawBytes.toList(), requireNotNull(response.bodyBytes).toList())
        assertEquals("original-text", response.body)
        assertEquals(listOf("url-stage"), evaluated)
    }

    @Test
    fun baseSourceDynamicHeadersRunBeforeAnalyzeUrlUrlOptionScripts() = kotlinx.coroutines.runBlocking {
        val events = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> {
                events += "url-template"
                return EngineResult.Success("template")
            }

            override suspend fun evaluateSourceHeaders(source: BookSource): EngineResult<Map<String, String>> {
                events += "source-header"
                return EngineResult.Success(mapOf("X-Source" to "dynamic"))
            }

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> {
                events += "url-option"
                return EngineResult.Success(result)
            }
        }
        val response = SourceHttpGateway(RecordingClient(), evaluator).execute(
            source().copy(header = "<js>({ 'X-Source': 'dynamic' })</js>"),
            """/search?q={{token}}, {"js":"url"}""",
        )

        assertIs<EngineResult.Success<SourceHttpResponse>>(response)
        assertEquals(listOf("source-header", "url-template", "url-option"), events)
    }

    @Test
    fun explicitHeaderMapOverrideSkipsBaseSourceHeadersButKeepsAnalyzeUrlOptions() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        var sourceHeaderEvaluations = 0
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateSourceHeaders(source: BookSource): EngineResult<Map<String, String>> {
                sourceHeaderEvaluations++
                return EngineResult.Success(mapOf("X-Source" to "must-not-appear"))
            }

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> = when (script) {
                "url-stage" -> EngineResult.Success("$result?from=js")
                "body-stage" -> EngineResult.Success("$result!body")
                else -> EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected AnalyzeUrl script")
            }
        }
        val result = SourceHttpGateway(client, evaluator).execute(
            source().copy(header = "<js>({ 'X-Source': 'dynamic' })</js>"),
            """/search, {"method":"POST","headers":{"X-Option":"option"},"body":"q=cat","js":"url-stage","bodyJs":"body-stage"}""",
            headerMapOverride = mapOf("X-Explicit" to "explicit"),
        )

        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
        val request = requireNotNull(client.captured)
        assertEquals(0, sourceHeaderEvaluations)
        assertEquals("POST", request.method)
        assertEquals("https://reader.example/search?from=js", request.url)
        assertEquals("<html>ok</html>!body", response.body)
        assertEquals("q=cat", request.body)
        assertEquals("explicit", request.headers["X-Explicit"])
        assertEquals("option", request.headers["X-Option"])
        assertEquals(null, request.headers["X-Source"])
        assertEquals(true, request.bypassLoginHeaders)
        assertEquals(false, request.injectDefaultUserAgentBeforeHeaders)
    }

    @Test
    fun pageTokensAreExpandedAfterEmbeddedUrlTemplates() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val evaluator = LegadoEmbeddedScriptEvaluator { script, _, _ ->
            assertEquals("generate-token", script)
            EngineResult.Success("<1,2>")
        }
        val response = SourceHttpGateway(client, evaluator).execute(
            source(),
            "/search/<1,2>?generated={{generate-token}}",
            page = 2,
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(response)
        assertEquals(
            "https://reader.example/search/2?generated=2",
            requireNotNull(client.captured).url,
        )
    }

    @Test
    fun analyzeUrlScriptsPreserveNullPageWhenNoPageWasSupplied() = kotlinx.coroutines.runBlocking {
        val seen = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> {
                seen += "$script:$page"
                return EngineResult.Success("template")
            }

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> {
                seen += "$script:$page"
                return EngineResult.Success("$result-at")
            }

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> {
                seen += "$script:$page"
                return EngineResult.Success(result)
            }
        }
        val gateway = SourceHttpGateway(RecordingClient(), evaluator)

        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(source(), "/at?x=@js:return result"),
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(source(), "/template?x={{key}}"),
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(source(), """/scripts, {"js":"url","bodyJs":"body"}"""),
        )

        assertEquals(
            listOf("return result:null", "key:null", "url:null", "body:null"),
            seen,
        )
    }

    @Test
    fun analyzeUrlPreservesNullKeyWhenNoSearchKeyWasSupplied() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val seenKeys = mutableListOf<String?>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> {
                seenKeys += key
                return EngineResult.Success(key == null)
            }
        }
        val result = SourceHttpGateway(client, evaluator).execute(
            source(),
            "/detail?isNull={{key === null}}",
        )

        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals(listOf<String?>(null), seenKeys)
        assertEquals("https://reader.example/detail?isNull=true", requireNotNull(client.captured).url)
    }

    @Test
    fun pageZeroWithoutPageTokenIsNotRejectedByAnalyzeUrl() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val response = SourceHttpGateway(client).execute(source(), "/search", page = 0)
        assertIs<EngineResult.Success<SourceHttpResponse>>(response)
        assertEquals("https://reader.example/search", requireNotNull(client.captured).url)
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
    fun disablingWebViewRunsGetAndPostThroughHttpAndKeepsOnlyBodyJsStage() = kotlinx.coroutines.runBlocking {
        val scripts = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> {
                scripts += script
                return EngineResult.Success("body:$result")
            }
        }

        val getClient = RecordingClient()
        val getResponse = SourceHttpGateway(getClient, evaluator).execute(
            source(),
            """/search, {"webView":true,"webJs":"web-only","bodyJs":"body-only"}""",
            useWebView = false,
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(getResponse)
        assertEquals("GET", requireNotNull(getClient.captured).method)
        assertEquals("body:<html>ok</html>", assertIs<EngineResult.Success<SourceHttpResponse>>(getResponse).value.body)

        val postClient = RecordingClient()
        val postResponse = SourceHttpGateway(postClient, evaluator).execute(
            source(),
            """/search, {"method":"POST","body":"q=cat","headers":{"X-Option":"yes"},"webView":true,"webJs":"web-only","bodyJs":"body-only"}""",
            useWebView = false,
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(postResponse)
        val post = requireNotNull(postClient.captured)
        assertEquals("POST", post.method)
        assertEquals("q=cat", post.body)
        assertEquals("yes", post.headers["X-Option"])
        assertEquals("body:<html>ok</html>", assertIs<EngineResult.Success<SourceHttpResponse>>(postResponse).value.body)
        assertEquals(listOf("body-only", "body-only"), scripts)
    }

    @Test
    fun webViewRequestFailsClosedBeforeOrdinaryGatewayTransport() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val result = SourceHttpGateway(client).execute(
            source(),
            """/search, {"webView":true,"webJs":"document.title = 'fixture'"}""",
        )

        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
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
    fun analyzeUrlDollarTemplateIsEvaluatedAsJavaScriptNotJsonPathByDefault() {
        val client = RecordingClient()
        val seenScripts = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> {
                seenScripts += script
                return EngineResult.Success("javascript-value")
            }
        }
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client, evaluator).execute(
                source(),
                "/search?filter={{$.filter}}",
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
    fun analyzeUrlLeadingAtTemplateUsesJavaScriptEvaluatorNotAnalyzeRule() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val scripts = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> {
                scripts += script
                return EngineResult.Success("script-value")
            }

            override suspend fun evaluateRule(rule: String, key: String?, page: Int?): EngineResult<Any?> =
                error("AnalyzeUrl {{...}} must use evalJS: $rule")
        }

        val result = SourceHttpGateway(client, evaluator).execute(
            source(),
            "/search?value={{ @.selector }}",
        )

        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals(listOf(" @.selector "), scripts)
        assertEquals(
            "https://reader.example/search?value=script-value",
            requireNotNull(client.captured).url,
        )
    }

    @Test
    fun analyzeUrlDoesNotExpandAnalyzeRulePersistentVariableTokens() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        var variableReads = 0
        var variableWrites = 0
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                error("No embedded JavaScript expression is present")

            override suspend fun getString(key: String): EngineResult<String?> {
                variableReads++
                return EngineResult.Success("expanded")
            }

            override suspend fun putString(key: String, value: String): EngineResult<Unit> {
                variableWrites++
                return EngineResult.Success(Unit)
            }
        }

        val result = SourceHttpGateway(client, evaluator).execute(
            source(),
            "/search?token=@get:{saved}",
        )

        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals(0, variableReads)
        assertEquals(0, variableWrites)
        assertEquals(
            "https://reader.example/search?token=@get:{saved}",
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
        assertEquals(listOf("source-a:x:null", "source-b:y:null"), seenContexts)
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
    fun incompleteInterpolationMarkerRemainsLiteralLikeAnalyzeUrl() {
        val client = RecordingClient()
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client).execute(source(), "/search?q={{key")
        }
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertTrue(requireNotNull(client.captured).url.contains("key"))
    }

    @Test
    fun loginHeaderEligibilityUsesInitialSourceBaseForRelativeMUrl() {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> = EngineResult.Success("https://cdn.other.test/final")
        }
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client, evaluator).execute(
                source().copy(id = "https://reader.example/source"),
                """/search,{"js":"rewrite"}""",
            )
        }
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals("https://cdn.other.test/final", requireNotNull(client.captured).url)
        assertEquals(true, requireNotNull(client.captured).loginHeaderEligible)
    }

    @Test
    fun urlOptionJsDoesNotUpdateBaseUrlForFollowingBodyJs() {
        val client = RecordingClient()
        val contexts = mutableListOf<Pair<String, String>>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> {
                contexts += script to baseUrl
                return when (script) {
                    "rewrite" -> EngineResult.Success("https://cdn.other.test/final")
                    "body" -> EngineResult.Success("body:$baseUrl")
                    else -> EngineResult.Success(result)
                }
            }
        }
        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
            kotlinx.coroutines.runBlocking {
                SourceHttpGateway(client, evaluator).execute(
                    source().copy(id = "https://reader.example/source"),
                    """https://reader.example/search,{"js":"rewrite","bodyJs":"body"}""",
                )
            },
        ).value

        assertEquals(
            listOf(
                "rewrite" to "https://reader.example",
                "body" to "https://reader.example",
            ),
            contexts,
        )
        assertEquals("body:https://reader.example", response.body)
    }

    @Test
    fun loginHeaderEligibilityUsesOriginalAnalyzeUrlBeforeUrlScriptRewrite() {
        val client = RecordingClient()
        val evaluator = LegadoEmbeddedScriptEvaluator { _, _, _ ->
            EngineResult.Success("https://cdn.other.test/cover.jpg")
        }
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client, evaluator).execute(
                source().copy(id = "https://reader.example/source"),
                "https://reader.example/search<js>rewrite</js>",
            )
        }
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        val request = requireNotNull(client.captured)
        assertEquals("https://cdn.other.test/cover.jpg", request.url)
        assertEquals(true, request.loginHeaderEligible)
    }

    @Test
    fun protocolRelativeOriginalUrlUsesNormalizedSourceBaseForLoginHeaderEligibility() {
        val client = RecordingClient()
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client).execute(
                source().copy(id = "https://reader.example/source"),
                "//cdn.other.test/cover.jpg",
            )
        }
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        val request = requireNotNull(client.captured)
        assertEquals("https://cdn.other.test/cover.jpg", request.url)
        assertEquals(true, request.loginHeaderEligible)
    }

    @Test
    fun doesNotReevaluateOrRejectScriptMarkersCreatedByAnAnalyzeUrlTemplate() {
        val client = RecordingClient()
        val evaluator = LegadoEmbeddedScriptEvaluator { _, _, _ ->
            EngineResult.Success("{{nested}}")
        }
        val result = kotlinx.coroutines.runBlocking {
            SourceHttpGateway(client, evaluator).execute(
                source(),
                "/search?q={{generate}}",
            )
        }
        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertTrue(requireNotNull(client.captured).url.contains("nested"))
    }

    @Test
    fun evaluatesUpstreamAtJsUrlRulesBeforeUriResolution() {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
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
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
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
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(script)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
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
    fun nullUrlOptionJsResultKeepsThePreviouslyResolvedUrl() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> = EngineResult.Success(null)
        }
        val response = SourceHttpGateway(client, evaluator).execute(
            source(),
            """/search, {"js":"url"}""",
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(response)
        assertEquals("https://reader.example/search", requireNotNull(client.captured).url)
    }

    @Test
    fun nullBodyJsResultUsesTheUpstreamNullStringRepresentation() = kotlinx.coroutines.runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(SourceHttpResponse(200, request.url, body = "body"))
        }
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> = EngineResult.Success(null)
        }
        val response = SourceHttpGateway(client, evaluator).execute(
            source(),
            """/search, {"bodyJs":"body"}""",
        )
        assertEquals(
            "null",
            assertIs<EngineResult.Success<SourceHttpResponse>>(response).value.body,
        )
    }

    @Test
    fun urlOptionJsFailurePreventsTransportExecution() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> = EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "url script rejected",
            )
        }
        val result = SourceHttpGateway(client, evaluator).execute(
            source(),
            """/search, {"js":"url"}""",
        )
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
        assertTrue(failure.cause is AnalyzeUrlInitializationException)
        assertTrue(client.captured == null)
    }

    @Test
    fun urlScriptAndEmbeddedTemplateFailuresAreAnalyzeUrlInitializationFailures() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "AnalyzeUrl initialization rejected: $script",
                    IllegalArgumentException("AnalyzeUrl initialization rejected: $script"),
                )
        }

        val urlScriptFailure = assertIs<EngineResult.Failure>(
            SourceHttpGateway(client, evaluator).execute(
                source(),
                "/search?token=@js:reject-url",
                isTest = true,
            ),
        )
        assertTrue(urlScriptFailure.cause is AnalyzeUrlInitializationException)
        assertTrue(urlScriptFailure.message.contains("reject-url"))

        val templateFailure = assertIs<EngineResult.Failure>(
            SourceHttpGateway(client, evaluator).execute(
                source(),
                "/search?token={{reject-template}}",
                isTest = true,
            ),
        )
        assertTrue(templateFailure.cause is AnalyzeUrlInitializationException)
        assertTrue(templateFailure.message.contains("reject-template"))
        assertTrue(client.captured == null)
    }

    @Test
    fun urlOptionJsFailureIsAnAnalyzeUrlInitializationFailure() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> = EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "URL option script rejected",
                IllegalStateException("URL option script rejected"),
            )
        }
        val result = SourceHttpGateway(client, evaluator).execute(
            source(),
            """/search, {"js":"url"}""",
        )

        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
        assertTrue(failure.cause is AnalyzeUrlInitializationException)
        assertTrue(client.captured == null)
    }

    @Test
    fun bodyJsFailureIsReturnedAfterTransportWithoutHidingTheResponseStage() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> = EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "body script rejected",
            )
        }
        val result = SourceHttpGateway(client, evaluator).execute(
            source(),
            """/search, {"bodyJs":"body"}""",
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        assertEquals("https://reader.example/search", requireNotNull(client.captured).url)
    }

    @Test
    fun urlOptionJsCancellationPropagatesWithoutBecomingAnEngineFailure() {
        assertFailsWith<CancellationException> {
            kotlinx.coroutines.runBlocking {
                val evaluator = object : LegadoEmbeddedScriptEvaluator {
                    override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                        EngineResult.Success(null)

                    override suspend fun evaluateWithResult(
                        script: String,
                        key: String?,
                        page: Int?,
                        result: String,
                    ): EngineResult<Any?> = throw CancellationException("cancel URL js")
                }
                SourceHttpGateway(RecordingClient(), evaluator).execute(
                    source(),
                    """/search, {"js":"url"}""",
                )
            }
        }
    }

    @Test
    fun bodyJsCancellationPropagatesAfterTransport() {
        val client = RecordingClient()
        assertFailsWith<CancellationException> {
            kotlinx.coroutines.runBlocking {
                val evaluator = object : LegadoEmbeddedScriptEvaluator {
                    override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                        EngineResult.Success(null)

                    override suspend fun evaluateWithResult(
                        script: String,
                        key: String?,
                        page: Int?,
                        result: String,
                    ): EngineResult<Any?> = throw CancellationException("cancel body js")
                }
                SourceHttpGateway(client, evaluator).execute(
                    source(),
                    """/search, {"bodyJs":"body"}""",
                )
            }
        }
        assertEquals("https://reader.example/search", requireNotNull(client.captured).url)
    }

    @Test
    fun urlOptionJsSeesRawQueryBeforeConfiguredCharsetEncoding() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> {
                assertEquals("url", script)
                assertEquals("https://reader.example/search?q=中文 x", result)
                return EngineResult.Success(result)
            }
        }
        val response = SourceHttpGateway(client, evaluator).execute(
            source(),
            """/search?q=中文 x, {"charset":"GBK","js":"url"}""",
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(response)
        assertEquals(
            "https://reader.example/search?q=%D6%D0%CE%C4%20x",
            requireNotNull(client.captured).url,
        )
    }

    @Test
    fun typeResponseRunsUrlJsButSkipsBodyJsAndWebViewStages() = kotlinx.coroutines.runBlocking {
        var captured: SourceHttpRequest? = null
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                captured = request
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "00ff"),
                )
            }
        }
        val scripts = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> {
                scripts += script
                return EngineResult.Success("unused")
            }

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> {
                scripts += script
                return EngineResult.Success(result)
            }
        }
        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(client, evaluator).execute(
                source(),
                """/binary, {"type":"image","js":"url","bodyJs":"body","webView":true,"webJs":"web"}""",
            ),
        ).value
        assertEquals("image", requireNotNull(captured).type)
        assertEquals("https://reader.example/binary", captured?.url)
        assertEquals(listOf("url"), scripts)
        assertEquals("00ff", response.body)
    }


    @Test
    fun xmlResponseWithoutDeclarationGetsUpstreamPrologAndSkipsBodyJs() = kotlinx.coroutines.runBlocking {
        var bodyJsCalled = false
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "  <feed/>",
                        contentType = "application/atom+xml; charset=utf-8",
                    ),
                )
        }
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> {
                bodyJsCalled = true
                return EngineResult.Success("body-js-result")
            }
        }

        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(client, evaluator).execute(
                source(),
                """/feed, {"bodyJs":"body"}""",
            ),
        ).value
        assertEquals("<?xml version=\"1.0\"?>  <feed/>", response.body)
        assertTrue(!bodyJsCalled)
    }

    @Test
    fun xmlResponseWithExistingDeclarationStillRunsBodyJs() = kotlinx.coroutines.runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "<?xml version=\"1.0\"?><feed/>",
                        contentType = "text/xml; charset=utf-8",
                    ),
                )
        }
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> = EngineResult.Success("transformed:$result")
        }

        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(client, evaluator).execute(
                source(),
                """/feed, {"bodyJs":"body"}""",
            ),
        ).value
        assertEquals("transformed:<?xml version=\"1.0\"?><feed/>", response.body)
    }


    @Test
    fun xmlAndBodyJsBranchesPreserveResponseMetadataAndOriginalBytes() = kotlinx.coroutines.runBlocking {
        val rawBytes = byteArrayOf(0x3c, 0x66, 0x65, 0x65, 0x64, 0x2f, 0x3e)
        val original = SourceHttpResponse(
            statusCode = 206,
            finalUrl = "https://cdn.example/final-feed",
            headers = linkedMapOf("X-Trace" to listOf("first", "second")),
            body = "  <feed/>",
            contentType = "application/atom+xml; charset=utf-8",
            statusMessage = "Partial Content",
            bodyBytes = rawBytes,
        )
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(original)
        }
        var bodyJsCalls = 0
        var bodyJsInput: String? = null
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> {
                bodyJsCalls += 1
                bodyJsInput = result
                return EngineResult.Success(null)
            }
        }

        val xmlResult = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(client, evaluator).execute(
                source(),
                """/feed, {"bodyJs":"body"}""",
            ),
        ).value
        assertEquals("<?xml version=\"1.0\"?>  <feed/>", xmlResult.body)
        assertEquals(0, bodyJsCalls)
        assertEquals(206, xmlResult.statusCode)
        assertEquals("https://cdn.example/final-feed", xmlResult.finalUrl)
        assertEquals(listOf("first", "second"), xmlResult.headers["X-Trace"])
        assertEquals("application/atom+xml; charset=utf-8", xmlResult.contentType)
        assertEquals("Partial Content", xmlResult.statusMessage)
        assertTrue(xmlResult.bodyBytes === rawBytes)

        val declaredXml = original.copy(body = "<?xml version=\"1.0\"?><feed/>", contentType = "text/xml")
        val declaredXmlClient = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(declaredXml)
        }
        val transformed = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(declaredXmlClient, evaluator).execute(
                source(),
                """/feed, {"bodyJs":"body"}""",
            ),
        ).value
        assertEquals(1, bodyJsCalls)
        assertEquals("<?xml version=\"1.0\"?><feed/>", bodyJsInput)
        assertEquals("null", transformed.body)
        assertEquals(206, transformed.statusCode)
        assertEquals("https://cdn.example/final-feed", transformed.finalUrl)
        assertEquals(listOf("first", "second"), transformed.headers["X-Trace"])
        assertEquals("text/xml", transformed.contentType)
        assertEquals("Partial Content", transformed.statusMessage)
        assertTrue(transformed.bodyBytes === rawBytes)
    }


    @Test
    fun textResponseCallTimeIncludesTransportAndBodyJsWhileTypeResponseKeepsZero() = kotlinx.coroutines.runBlocking {
        var now = 1_000L
        val textClient = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                now += 7
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "raw response"),
                )
            }
        }
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> {
                assertEquals("raw response", result)
                now += 13
                return EngineResult.Success("transformed response")
            }
        }
        val textResponse = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(
                client = textClient,
                embeddedScriptEvaluator = evaluator,
                currentTimeMillis = { now },
            ).execute(source(), """/search, {"bodyJs":"body"}"""),
        ).value
        assertEquals("transformed response", textResponse.body)
        assertEquals(20, textResponse.callTime)

        val typeClient = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "00ff", callTime = 99),
                )
        }
        val typeResponse = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(
                client = typeClient,
                embeddedScriptEvaluator = evaluator,
                currentTimeMillis = { now },
            ).execute(source(), """/binary, {"type":"image","bodyJs":"body"}"""),
        ).value
        assertEquals("00ff", typeResponse.body)
        assertEquals(0, typeResponse.callTime)
    }


    @Test
    fun gatewayMatchesTextAndBinarySourceRateLimitCallChains() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val calls = mutableListOf<String>()
        val limiter = SourceRequestRateLimiter { sourceKey, rate ->
            calls += "$sourceKey:$rate"
        }
        val gateway = SourceHttpGateway(client, requestRateLimiter = limiter)
        val limitedSource = source().copy(concurrentRate = "2/100")

        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(limitedSource, "/text"),
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(limitedSource, "/text-skip", skipRateLimit = true),
        )
        // Type bypasses getStrResponseAwait's limiter but its HTTP byte path
        // calls getResponseAwait(), which acquires the limiter unconditionally.
        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(
                limitedSource,
                """/binary, {"type":"image"}""",
            ),
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(
                limitedSource,
                """/binary-skip, {"type":"image"}""",
                skipRateLimit = true,
            ),
        )
        // Data URI bytes return before getResponseAwait and never reach HTTP limiter.
        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(
                limitedSource,
                """data:image/png;base64,AAECAw==, {"type":"image"}""",
            ),
        )

        assertEquals(
            listOf("fixture-source:2/100", "fixture-source:2/100", "fixture-source:2/100"),
            calls,
        )
    }

    @Test
    fun urlOptionJsReceivesRawFirstQuerySuffixAndRequestEncodesItExactlyOnce() = kotlinx.coroutines.runBlocking {
        val requests = mutableListOf<SourceHttpRequest>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "ok"))
            }
        }
        val scriptInputs = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> {
                scriptInputs += result
                return EngineResult.Success(result)
            }
        }
        val gateway = SourceHttpGateway(client, evaluator)
        val bookSource = source().copy(baseUrl = "https://reader.example/")

        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(
                bookSource,
                """search?q=中文#chapter, {"js":"identity"}""",
            ),
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(
                bookSource,
                """search#chapter?q=中文, {"js":"identity"}""",
            ),
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(bookSource, "search?"),
        )

        assertEquals(
            listOf(
                "https://reader.example/search?q=中文#chapter",
                "https://reader.example/search#chapter?q=中文",
            ),
            scriptInputs,
        )
        assertEquals(
            listOf(
                "https://reader.example/search?q=%E4%B8%AD%E6%96%87%23chapter",
                "https://reader.example/search?q=%E4%B8%AD%E6%96%87#chapter",
                "https://reader.example/search?",
            ),
            requests.map { it.url },
        )
    }

    @Test
    fun urlOptionJsAndBodyJsReceiveBaseUrlUpdatedFromResolvedRequestUrl() = kotlinx.coroutines.runBlocking {
        val requests = mutableListOf<SourceHttpRequest>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "response"))
            }
        }
        val bindings = mutableListOf<Triple<String, String, String>>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> {
                bindings += Triple(script, baseUrl, result)
                return EngineResult.Success(
                    when (script) {
                        "url" -> "$result/v2"
                        "body" -> "$baseUrl|$result"
                        else -> result
                    },
                )
            }
        }

        val response = SourceHttpGateway(client, evaluator).execute(
            source(),
            """https://cdn.example:8443/book, {"js":"url","bodyJs":"body"}""",
        )

        assertEquals("https://cdn.example:8443/book/v2", requests.single().url)
        assertEquals(
            listOf(
                Triple("url", "https://cdn.example:8443", "https://cdn.example:8443/book"),
                Triple("body", "https://cdn.example:8443", "response"),
            ),
            bindings,
        )
        assertEquals(
            "https://cdn.example:8443|response",
            assertIs<EngineResult.Success<SourceHttpResponse>>(response).value.body,
        )
    }


    @Test
    fun isTestDoesNotConvertParameterEncodingFailureThrownDuringAnalyzeUrlInitialization() = kotlinx.coroutines.runBlocking {
        val result = SourceHttpGateway(RecordingClient()).execute(
            source(),
            """/search, {"method":"POST","body":"q=value","charset":"not-a-real-charset"}""",
            isTest = true,
        )

        val failure = assertIs<EngineResult.Failure>(result)
        assertIs<AnalyzeUrlParameterEncodingException>(failure.cause)
        Unit
    }

    @Test
    fun urlOptionJsCanRemoveQueryBeforeUnsupportedCharsetIsUsed() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> = EngineResult.Success("https://example.com/replaced")
        }

        val response = SourceHttpGateway(client, evaluator).execute(
            source(),
            """/search?q=value, {"charset":"not-a-real-charset","js":"replace-url"}""",
        )

        assertIs<EngineResult.Success<SourceHttpResponse>>(response)
        assertEquals("https://example.com/replaced", requireNotNull(client.captured).url)
    }

    @Test
    fun defaultAnalyzeUrlDoubleBraceExpressionsUseJavaScriptNotJsonPath() = kotlinx.coroutines.runBlocking {
        val scripts = mutableListOf<String>()
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> {
                scripts += script
                return EngineResult.Success("script-result")
            }

            override suspend fun evaluateRule(rule: String, key: String?, page: Int?): EngineResult<Any?> =
                error("AnalyzeUrl {{...}} must not be routed to the AnalyzeRule selector evaluator: $rule")
        }

        val result = SourceHttpGateway(client, evaluator).execute(
            source(),
            "/search?filter={{$.filter}}",
        )

        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals(listOf("$.filter"), scripts)
        assertEquals(
            "https://reader.example/search?filter=script-result",
            requireNotNull(client.captured).url,
        )
    }




    @Test
    fun isTestMapsPinnedAnalyzeUrlExceptionsToSyntheticErrorResponses() = kotlinx.coroutines.runBlocking {
        val cases = listOf(
            SocketTimeoutException("socket timeout") to -2,
            UnknownHostException("unknown host") to -3,
            ConnectException("connection refused") to -4,
            SocketException("socket reset") to -5,
            SSLException("ssl handshake failed") to -6,
            InterruptedIOException("request timeout") to -1,
            InterruptedIOException("interrupted read") to -7,
            IOException("unexpected io failure") to -7,
            IOException() to -7,
        )
        for ((error, expectedCallTime) in cases) {
            val client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                    EngineResult.Failure(EngineErrorCode.NETWORK, "wrapped: ${error.message}", error)
            }
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                SourceHttpGateway(client).execute(source(), "/search", isTest = true),
            ).value
            assertEquals(200, response.statusCode)
            assertEquals("OK", response.statusMessage)
            assertEquals("https://reader.example/search", response.finalUrl)
            assertEquals(error.message.orEmpty(), response.body)
            assertEquals(expectedCallTime, response.callTime)
            assertTrue(response.headers.isEmpty())
        }
    }

    @Test
    fun isTestMapsBodyJsExceptionButDoesNotConvertTypeOrPreflightFailures() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> = EngineResult.Failure(
                EngineErrorCode.UNKNOWN,
                "wrapped body script failure",
                UnknownHostException("body script host missing"),
            )
        }
        val bodyFailure = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(client, evaluator).execute(
                source(),
                """/search?q=中文 x, {"bodyJs":"body"}""",
                isTest = true,
            ),
        ).value
        assertEquals(-3, bodyFailure.callTime)
        assertEquals("body script host missing", bodyFailure.body)
        assertEquals("https://reader.example/search?q=%E4%B8%AD%E6%96%87%20x", bodyFailure.finalUrl)

        val cancellingEvaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> = throw CancellationException("body script cancelled")
        }
        val cancelledInTestMode = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(client, cancellingEvaluator).execute(
                source(),
                """/search, {"bodyJs":"body"}""",
                isTest = true,
            ),
        ).value
        // Pinned executeStrRequest catches Exception in test mode, including cancellation.
        assertEquals(-7, cancelledInTestMode.callTime)
        assertEquals("body script cancelled", cancelledInTestMode.body)

        val typeClient = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Failure(
                    EngineErrorCode.NETWORK,
                    "binary request failed",
                    UnknownHostException("binary host missing"),
                )
        }
        val typeResult = SourceHttpGateway(typeClient).execute(
            source(),
            """/binary, {"type":"image"}""",
            isTest = true,
        )
        assertIs<EngineResult.Failure>(typeResult)

        val preflight = SourceHttpGateway(RecordingClient()).execute(
            source(),
            """/search, {"js":"url"}""",
            isTest = true,
        )
        assertIs<EngineResult.Failure>(preflight)

        // Invalid HTTP headers are rejected by the local request builder, but
        // pinned AnalyzeUrl adds them inside executeStrRequest's test-mode try.
        val requestSetupFailure = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(RecordingClient()).execute(
                source().copy(header = """{"Bad Header":"value"}"""),
                "/search",
                isTest = true,
            ),
        ).value
        assertEquals(200, requestSetupFailure.statusCode)
        assertEquals(-7, requestSetupFailure.callTime)
        assertTrue(requestSetupFailure.body.isNotBlank())

        // A type-null data URI follows the ordinary text Request.Builder path in
        // pinned AnalyzeUrl and is therefore converted by isTest's try-catch.
        val dataUriAdmissions = mutableListOf<String>()
        val dataUriRequestFailure = assertIs<EngineResult.Success<SourceHttpResponse>>(
            SourceHttpGateway(
                RecordingClient(),
                requestRateLimiter = SourceRequestRateLimiter { sourceKey, rate ->
                    dataUriAdmissions += "$sourceKey:$rate"
                },
            ).execute(
                source().copy(concurrentRate = "1/100"),
                "data:image/png;base64,AAECAw==",
                isTest = true,
            ),
        ).value
        assertEquals(200, dataUriRequestFailure.statusCode)
        assertEquals("http://localhost/", dataUriRequestFailure.finalUrl)
        assertEquals(-7, dataUriRequestFailure.callTime)
        assertEquals(listOf("fixture-source:1/100"), dataUriAdmissions)
    }

    @Test
    fun requestSetupFailuresFollowTheUpstreamLimiterAdmissionRules() = kotlinx.coroutines.runBlocking {
        val calls = mutableListOf<String>()
        val limiter = SourceRequestRateLimiter { sourceKey, rate ->
            calls += "$sourceKey:$rate"
        }
        val gateway = SourceHttpGateway(RecordingClient(), requestRateLimiter = limiter)
        val invalidHeaderSource = source().copy(
            concurrentRate = "2/100",
            header = """{"Bad Header":"value"}""",
        )

        assertIs<EngineResult.Failure>(gateway.execute(invalidHeaderSource, "/text-invalid-header"))
        assertIs<EngineResult.Failure>(
            gateway.execute(invalidHeaderSource, "/text-invalid-header-skip", skipRateLimit = true),
        )
        assertIs<EngineResult.Failure>(
            gateway.execute(
                invalidHeaderSource,
                """/binary-invalid-header, {"type":"image"}""",
                skipRateLimit = true,
            ),
        )
        assertIs<EngineResult.Failure>(
            gateway.execute(
                source().copy(concurrentRate = "2/100"),
                """data:image/png,not-base64, {"type":"image"}""",
            ),
        )
        assertIs<EngineResult.Failure>(
            gateway.execute(
                source().copy(concurrentRate = "2/100"),
                "data:image/png;base64,AAECAw==",
            ),
        )
        assertIs<EngineResult.Success<SourceHttpResponse>>(
            gateway.execute(
                source().copy(concurrentRate = "2/100"),
                """data:image/png;base64,AAECAw==, {"type":"image"}""",
            ),
        )
        assertIs<EngineResult.Failure>(
            gateway.execute(
                source().copy(concurrentRate = "2/100"),
                """/encoding, {"method":"POST","body":"q=value","charset":"not-a-real-charset"}""",
            ),
        )

        assertEquals(
            listOf(
                "fixture-source:2/100", // text request setup failure still consumes the source slot
                "fixture-source:2/100", // type HTTP ignores skipRateLimit
                "fixture-source:2/100", // non-matching type Data URI falls through to HTTP
                "fixture-source:2/100", // type-null Data URI is still an ordinary text request
            ),
            calls,
        )
    }

    @Test
    fun normalModeKeepsTypedTransportFailure() = kotlinx.coroutines.runBlocking {
        val failure = EngineResult.Failure(
            EngineErrorCode.NETWORK,
            "request failed",
            UnknownHostException("missing host"),
        )
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> = failure
        }
        assertEquals(failure, SourceHttpGateway(client).execute(source(), "/search"))
    }

    @Test
    fun evaluatesDynamicSourceHeadersBeforeCreatingTheRequest() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val source = source().copy(header = "<JS>({ 'X-Dynamic': 'from-script' })</JS>")
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateSourceHeaders(source: BookSource): EngineResult<Map<String, String>> =
                EngineResult.Success(mapOf("X-Dynamic" to "from-script"))
        }
        val result = SourceHttpGateway(
            client = client,
            embeddedScriptEvaluatorProvider = { evaluator },
        ).execute(source, "/search")

        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals("from-script", client.captured?.headers?.get("X-Dynamic"))
        assertEquals(null, client.captured?.headers?.get("X-Static"))
    }

    @Test
    fun dynamicSourceHeadersFailClosedWhenNoScriptHostIsConfigured() = kotlinx.coroutines.runBlocking {
        val result = SourceHttpGateway(RecordingClient()).execute(
            source().copy(header = "@js:({ 'X-Dynamic': 'from-script' })"),
            "/search",
        )
        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
    }

    @Test
    fun explicitCallTimeoutIsForwardedSeparatelyFromUrlReadTimeout() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val result = SourceHttpGateway(client).execute(
            source(),
            "/search",
            callTimeoutMillis = 2_345L,
        )

        assertIs<EngineResult.Success<SourceHttpResponse>>(result)
        assertEquals(2_345L, client.captured?.callTimeoutMillis)
        assertEquals(null, client.captured?.timeoutMillis)
    }

    @Test
    fun negativeExplicitCallTimeoutFailsBeforeTransport() = kotlinx.coroutines.runBlocking {
        val client = RecordingClient()
        val failure = assertIs<EngineResult.Failure>(
            SourceHttpGateway(client).execute(
                source(),
                "/search",
                callTimeoutMillis = -1L,
            ),
        )

        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
        assertEquals(null, client.captured)
    }
}
