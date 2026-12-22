package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestRateLimiter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class LegadoJavaAjaxRequestAdapterTest {
    @Test
    fun nestedAnalyzeUrlLoginHeaderEligibilityMatchesPinnedInitialUrlPolicy() {
        val sourceKey = "https://reader.example.com/source.json"

        assertTrue(
            isNestedAnalyzeUrlLoginHeaderSite(
                sourceKey,
                "https://reader.example.com/search",
                "https://reader.example.com/",
            ),
        )
        assertTrue(
            isNestedAnalyzeUrlLoginHeaderSite(
                sourceKey,
                "/search",
                "https://reader.example.com/",
            ),
        )
        assertFalse(
            isNestedAnalyzeUrlLoginHeaderSite(
                sourceKey,
                "https://cdn.other.example.com/image",
                "https://reader.example.com/",
            ),
        )
        assertTrue(
            isNestedAnalyzeUrlLoginHeaderSite(
                sourceKey,
                "https://reader.example.com@js:'data:text/plain;base64,QQ=='",
                "https://reader.example.com/",
            ),
        )
        // The pinned implementation fails open when either registrable domain is unknown.
        assertTrue(isNestedAnalyzeUrlLoginHeaderSite("source-key", "/search", ""))
    }
    private class RecordingClient(
        private val response: SourceHttpResponse = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://ajax.example.com/search",
            body = "ok",
        ),
    ) : SourceRequestClient {
        val requests = mutableListOf<SourceHttpRequest>()

        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            requests += request
            return EngineResult.Success(response.copy(finalUrl = request.url))
        }
    }

    private fun source() = BookSource(
        id = "https://ajax.example.com/source.json",
        name = "Ajax fixture",
        baseUrl = "https://ajax.example.com/",
    )

    @Test
    fun nestedAnalyzeUrlLoginHeaderEligibilityUsesOriginalUrlBeforeTemplateExpansion() {
        val adapter = LegadoJavaAjaxRequestAdapter(RecordingClient())
        val activeSource = source()

        val originalCrossSite = adapter.prepare(
            source = activeSource,
            baseUrl = activeSource.baseUrl,
            urlAndOptions = "https://ajax.example.com/rewritten-by-template",
            loginHeaderCheckUrl = "https://cdn.other.example.com/original-template-url",
        )
        assertEquals("https://ajax.example.com/rewritten-by-template", originalCrossSite.request.url)
        assertEquals(false, originalCrossSite.request.loginHeaderEligible)

        val originalSameSite = adapter.prepare(
            source = activeSource,
            baseUrl = activeSource.baseUrl,
            urlAndOptions = "https://cdn.other.example.com/rewritten-by-url-js",
            loginHeaderCheckUrl = "https://ajax.example.com/original-rule-url",
        )
        assertEquals("https://cdn.other.example.com/rewritten-by-url-js", originalSameSite.request.url)
        assertEquals(true, originalSameSite.request.loginHeaderEligible)
    }

    @Test
    fun explicitCallTimeoutIsForwardedIntoTheSharedRequestContract() {
        val adapter = LegadoJavaAjaxRequestAdapter(RecordingClient())
        val prepared = adapter.prepare(
            source = source(),
            baseUrl = "https://ajax.example.com/",
            urlAndOptions = "/chapter",
            callTimeoutMillis = 1_234L,
        )
        assertEquals(1_234L, prepared.request.callTimeoutMillis)
    }

    @Test
    fun transportStartCallbackRunsAfterRateAdmissionAndBeforeHttpExecution() = runBlocking {
        val events = mutableListOf<String>()
        val limiter = object : SourceRequestRateLimiter {
            override suspend fun acquire(sourceKey: String, concurrentRate: String?) {
                events += "rate-limit"
            }
        }
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                events += "transport"
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "ok"))
            }
        }
        val adapter = LegadoJavaAjaxRequestAdapter(client, limiter)
        val prepared = adapter.prepare(source(), source().baseUrl, "/timed")

        adapter.executeTransport(prepared) { events += "started" }

        assertEquals(listOf("rate-limit", "started", "transport"), events)
    }

    @Test
    fun defaultOptionsProduceTheSameLegadoGetPolicyForEveryHost() = runBlocking {
        val client = RecordingClient()
        val adapter = LegadoJavaAjaxRequestAdapter(client)

        assertEquals("ok", adapter.execute(source(), source().baseUrl, "/search?q=cat"))

        val request = client.requests.single()
        assertEquals("GET", request.method)
        assertEquals(0, request.retryCount)
        assertEquals(null, request.timeoutMillis)
        assertEquals(null, request.followRedirects)
    }

    @Test
    fun explicitOptionsArePassedThroughWithoutHostSpecificOverrides() = runBlocking {
        val client = RecordingClient()
        val adapter = LegadoJavaAjaxRequestAdapter(client)

        adapter.execute(
            source(),
            source().baseUrl,
            """/api,{"method":"POST","timeout":7200,"followRedirects":false,"retry":4,"body":"q=cat","headers":{"X-Request":"yes"}}""",
        )

        val request = client.requests.single()
        assertEquals("POST", request.method)
        assertEquals("q=cat", request.body)
        assertEquals("yes", request.headers["X-Request"])
        assertEquals(7_200L, request.timeoutMillis)
        assertEquals(false, request.followRedirects)
        assertEquals(4, request.retryCount)
    }

    @Test
    fun nonSuccessHttpStatusPreservesThePinnedStrResponseBody() = runBlocking {
        val client = RecordingClient(
            SourceHttpResponse(503, "https://ajax.example.com/search", body = "unavailable"),
        )
        val adapter = LegadoJavaAjaxRequestAdapter(client)

        assertEquals("unavailable", adapter.execute(source(), source().baseUrl, "/search"))
    }

    @Test
    fun binaryTypeIgnoresBodyJsAndWebJsBeforeTransport() = runBlocking {
        val client = RecordingClient(
            SourceHttpResponse(200, "https://ajax.example.com/image", body = "00ff"),
        )
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/image,{"type":"base64","bodyJs":"throw new Error('ignored')","webJs":"throw new Error('ignored')}""",
        )

        assertEquals(null, prepared.bodyJs)
        assertEquals(null, prepared.webJs)
        val response = adapter.executeTransport(prepared)
        assertEquals("00ff", adapter.complete(prepared, response))
    }

    @Test
    fun xmlDeclarationIsInsertedBeforeBodyJsLikePinnedAnalyzeUrl() = runBlocking {
        val client = RecordingClient(
            SourceHttpResponse(
                statusCode = 200,
                finalUrl = "https://ajax.example.com/feed",
                body = "<feed/>",
                contentType = "application/atom+xml; charset=utf-8",
            ),
        )
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/feed,{"bodyJs":"return 'transformed'"}""",
            evaluateBodyJs = { _, _, _ -> "transformed" },
        )
        val response = adapter.executeTransport(prepared)

        assertEquals("""<?xml version="1.0"?><feed/>""", adapter.complete(prepared, response))
    }

    @Test
    fun xmlBodyWithExistingDeclarationStillRunsBodyJsLikePinnedAnalyzeUrl() = runBlocking {
        val client = RecordingClient(
            SourceHttpResponse(
                statusCode = 200,
                finalUrl = "https://ajax.example.com/feed",
                body = """<?xml version="1.0"?><feed/>""",
                contentType = "application/atom+xml; charset=utf-8",
            ),
        )
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/feed,{"bodyJs":"return 'transformed'"}""",
            evaluateBodyJs = { script, body, _ ->
                assertEquals("return 'transformed'", script)
                assertTrue(body.startsWith("<?xml"))
                "transformed"
            },
        )
        val response = adapter.executeTransport(prepared)
        assertEquals("transformed", adapter.complete(prepared, response) { script, body, _ ->
            assertEquals("return 'transformed'", script)
            assertTrue(body.startsWith("<?xml"))
            "transformed"
        })
    }

    @Test
    fun oversizedResponseIsRejectedBeforeReturningToRhino() = runBlocking {
        val client = RecordingClient(
            SourceHttpResponse(
                200,
                "https://ajax.example.com/search",
                body = "x".repeat(LegadoJavaAjaxRequestAdapter.MAX_RESPONSE_CHARS + 1),
            ),
        )
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val error = runCatching {
            adapter.execute(source(), source().baseUrl, "/search")
        }.exceptionOrNull()

        assertTrue(error is RhinoHostFailure)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (error as RhinoHostFailure).code)
        assertTrue(error.message.orEmpty().contains("size limit"))
    }
    @Test
    fun javaAjaxFailsClosedForUnwiredUrlAndBodyScriptsBeforeTransport() = runBlocking {
        val rules = listOf(
            """/search,{"js":"return result + '/v2'"}""",
            """/search,{"bodyJs":"return result.trim()"}""",
        )

        rules.forEach { rule ->
            val client = RecordingClient()
            val error = runCatching {
                LegadoJavaAjaxRequestAdapter(client).execute(source(), source().baseUrl, rule)
            }.exceptionOrNull()

            assertTrue("Expected typed unsupported-rule failure for $rule, got $error", error is RhinoHostFailure)
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (error as RhinoHostFailure).code)
            assertTrue("Unsupported script option must not issue a request: $rule", client.requests.isEmpty())
        }
    }


    @Test
    fun optInWebViewPreparationRetainsWebJsAndDelayForTheBackstageHost() {
        val prepared = LegadoJavaAjaxRequestAdapter(RecordingClient()).prepare(
            source(),
            source().baseUrl,
            """/search,{"webView":true,"webJs":"return document.body.innerText","webViewDelayTime":250}""",
            useWebView = true,
        )

        assertTrue(prepared.webView)
        assertEquals("return document.body.innerText", prepared.webJs)
        assertEquals(250L, prepared.webViewDelayTimeMillis)
    }

    @Test
    fun webJsWithoutWebViewIsIgnoredLikePinnedAnalyzeUrl() = runBlocking {
        val client = RecordingClient()
        val adapter = LegadoJavaAjaxRequestAdapter(client)

        assertEquals(
            "ok",
            adapter.execute(
                source(),
                source().baseUrl,
                """ /search,{"webJs":"return result"} """.trim(),
            ),
        )
        assertEquals(1, client.requests.size)
    }

    @Test
    fun dnsIpAndResolveIpAreForwardedToTheSharedRequestFactory() {
        val adapter = LegadoJavaAjaxRequestAdapter(RecordingClient())
        val dnsIp = adapter.prepare(source(), source().baseUrl, """/search,{"dnsIp":"1.1.1.1"}""")
        val resolveIp = adapter.prepare(source(), source().baseUrl, """/search,{"resolveIp":"8.8.8.8"}""")

        assertEquals("1.1.1.1", dnsIp.request.dnsIp)
        assertEquals("8.8.8.8", resolveIp.request.dnsIp)
    }

    @Test
    fun binaryTypeTakesPrecedenceOverTheWebViewFlag() {
        val prepared = LegadoJavaAjaxRequestAdapter(RecordingClient()).prepare(
            source(),
            source().baseUrl,
            """/image,{"method":"HEAD","type":"base64","webView":true}""",
            useWebView = true,
        )

        assertEquals("base64", prepared.request.type)
        assertFalse(prepared.webView)
        assertEquals("GET", prepared.request.method)
    }

    @Test
    fun binaryTypeIsForwardedAndUsesUpstreamHeadToGetNormalization() {
        val adapter = LegadoJavaAjaxRequestAdapter(RecordingClient())
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/image,{"method":"HEAD","type":"base64"}""",
        )

        assertEquals("base64", prepared.request.type)
        assertEquals("GET", prepared.request.method)
    }

    @Test
    fun javaAjaxFailsClosedForUnwiredWebViewBeforeTransport() = runBlocking {
        val client = RecordingClient()
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val error = runCatching {
            adapter.execute(
                source(),
                source().baseUrl,
                """/search,{"webView":true,"webJs":"document.title = 'fixture'"}""",
            )
        }.exceptionOrNull()

        assertTrue(error is RhinoHostFailure)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (error as RhinoHostFailure).code)
        assertTrue("Unsupported WebView options must not issue a request", client.requests.isEmpty())
    }

    @Test
    fun urlJsIsEvaluatedDuringPrepareBeforeTransportDispatch() = runBlocking {
        val client = RecordingClient()
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val events = mutableListOf<String>()

        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/search,{"js":"return result + '&v=2'"}""",
            evaluateUrlJs = { script, result, scriptBaseUrl ->
                assertEquals("https://ajax.example.com", scriptBaseUrl)
                events += "url-js:$script:$result"
                result + "&v=2"
            },
        )
        events += "transport"
        val response = adapter.executeTransport(prepared)
        val body = adapter.complete(prepared, response)

        assertEquals(listOf("url-js:return result + '&v=2':https://ajax.example.com/search", "transport"), events)
        assertEquals("https://ajax.example.com/search&v=2", client.requests.single().url)
        assertEquals("ok", body)
    }

    @Test
    fun urlOptionAndBodyJsReceiveTheBaseUrlUpdatedByAnalyzeUrl() = runBlocking {
        val adapter = LegadoJavaAjaxRequestAdapter(RecordingClient())
        val observedBaseUrls = mutableListOf<String?>()
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """https://cdn.example/search,{"js":"return result","bodyJs":"return result"}""",
            evaluateUrlJs = { _, result, baseUrl ->
                observedBaseUrls += baseUrl
                result
            },
            evaluateBodyJs = { _, result, baseUrl ->
                observedBaseUrls += baseUrl
                result
            },
        )

        val response = adapter.executeTransport(prepared)
        adapter.complete(prepared, response) { _, result, baseUrl ->
            observedBaseUrls += baseUrl
            result
        }

        assertEquals(listOf("https://cdn.example", "https://cdn.example"), observedBaseUrls)
    }

    @Test
    fun urlJsNullResultPreservesTheOriginalResolvedUrl() = runBlocking {
        val client = RecordingClient()
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/search,{"js":"return null"}""",
            evaluateUrlJs = { _, result, _ ->
                assertEquals("https://ajax.example.com/search", result)
                null
            },
        )

        assertEquals("https://ajax.example.com/search", prepared.request.url)
        assertTrue(client.requests.isEmpty())
    }

    @Test
    fun urlJsResultIsNotTrimmedBeforeUrlResolution() = runBlocking {
        val client = RecordingClient()
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val scriptResult = "https://ajax.example.com/search?q=%20value%20"
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/search,{"js":"return result"}""",
            evaluateUrlJs = { _, _, _ -> scriptResult },
        )

        assertEquals(scriptResult, prepared.request.url)
        assertTrue(client.requests.isEmpty())
    }

    @Test
    fun bodyJsIsEvaluatedOnlyAfterTransportResponse() = runBlocking {
        val client = RecordingClient(response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://ajax.example.com/search",
            body = " raw body ",
        ))
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val events = mutableListOf<String>()
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/search,{"bodyJs":"return result.trim()"}""",
            evaluateBodyJs = { _, _, scriptBaseUrl ->
                assertEquals("https://ajax.example.com", scriptBaseUrl)
                "evaluator-availability-probe"
            },
        )

        assertTrue(client.requests.isEmpty())
        val response = adapter.executeTransport(prepared)
        assertEquals(1, client.requests.size)
        val body = adapter.complete(prepared, response) { _, result, _ ->
            events += "body-js:$result"
            result.trim()
        }

        assertEquals(listOf("body-js: raw body "), events)
        assertEquals("raw body", body)
        assertEquals(1, client.requests.size)
    }

    @Test
    fun urlJsFailureStopsBeforeTransport() = runBlocking {
        val client = RecordingClient()
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val error = runCatching {
            val prepared = adapter.prepare(
                source(),
                source().baseUrl,
                """/search,{"js":"throw new Error('bad url')"}""",
                evaluateUrlJs = { _, _, _ ->
                    throw RhinoHostFailure(EngineErrorCode.UNSUPPORTED_RULE, "url js failed")
                },
            )
            adapter.executeTransport(prepared)
        }.exceptionOrNull()

        assertTrue(error is RhinoHostFailure)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (error as RhinoHostFailure).code)
        assertTrue(client.requests.isEmpty())
    }

    @Test
    fun bodyJsFailureOccursAfterExactlyOneTransport() = runBlocking {
        val client = RecordingClient()
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/search,{"bodyJs":"throw new Error('bad body')"}""",
            evaluateBodyJs = { _, _, _ -> "evaluator-availability-probe" },
        )
        val response = adapter.executeTransport(prepared)
        val error = runCatching {
            adapter.complete(prepared, response) { _, _, _ ->
                throw RhinoHostFailure(EngineErrorCode.UNSUPPORTED_RULE, "body js failed")
            }
        }.exceptionOrNull()

        assertTrue(error is RhinoHostFailure)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (error as RhinoHostFailure).code)
        assertEquals(1, client.requests.size)
    }

    @Test
    fun non2xxHttpStatusKeepsResponseBodyAndStillRunsBodyJs() = runBlocking {
        val client = RecordingClient(
            response = SourceHttpResponse(
                statusCode = 503,
                finalUrl = "https://ajax.example.com/search",
                body = "service unavailable",
                statusMessage = "Service Unavailable",
            ),
        )
        val adapter = LegadoJavaAjaxRequestAdapter(client)
        val prepared = adapter.prepare(
            source(),
            source().baseUrl,
            """/search,{"bodyJs":"return result.toUpperCase()"}""",
            evaluateBodyJs = { _, _, _ -> "evaluator-availability-probe" },
        )

        val response = adapter.executeTransport(prepared)
        assertEquals(503, response.statusCode)
        assertEquals("Service Unavailable", response.statusMessage)
        assertEquals("service unavailable", response.body)
        val body = adapter.complete(prepared, response) { _, result, _ -> result.uppercase() }

        assertEquals("SERVICE UNAVAILABLE", body)
        assertEquals(1, client.requests.size)
    }

    @Test
    fun transportFailureRetainsItsEngineCodeAndOriginalCause() = runBlocking {
        val cause = java.io.IOException("socket closed")
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Failure(EngineErrorCode.NETWORK, "transport failed", cause)
        }
        val error = runCatching {
            LegadoJavaAjaxRequestAdapter(client).execute(source(), source().baseUrl, "/search")
        }.exceptionOrNull()
        assertTrue(error is RhinoHostFailure)
        assertEquals(EngineErrorCode.NETWORK, (error as RhinoHostFailure).code)
        assertEquals(cause, error.cause)
    }

    @Test
    fun readingAndGatewayAdapterInstancesProduceIdenticalRequestsForSameOptions() = runBlocking {
        // Reading root wraps its transport with durable login-session handling;
        // gateway root uses its injected client. Both roots instantiate this same
        // adapter, so request construction must not depend on the client wrapper.
        val readingRootClient = RecordingClient()
        val gatewayRootClient = RecordingClient()
        val source = source()
        val raw = """/chapter,{"method":"POST","body":"chapter=7","headers":{"X-Source":"fixture"},"timeout":6400,"followRedirects":false,"retry":2}"""

        val readingResult = LegadoJavaAjaxRequestAdapter(readingRootClient)
            .execute(source, source.baseUrl, raw)
        val gatewayResult = LegadoJavaAjaxRequestAdapter(gatewayRootClient)
            .execute(source, source.baseUrl, raw)

        assertEquals("ok", readingResult)
        assertEquals("ok", gatewayResult)
        assertEquals(readingRootClient.requests.single(), gatewayRootClient.requests.single())
        assertEquals("POST", readingRootClient.requests.single().method)
    }


    @Test
    fun javaAjaxAcquiresTheSourceRateLimitExactlyOnceBeforeTransport() = runBlocking {
        val events = mutableListOf<String>()
        val source = source().copy(concurrentRate = "2/100")
        val limiter = object : SourceRequestRateLimiter {
            override suspend fun acquire(sourceKey: String, concurrentRate: String?) {
                events += "limit:$sourceKey:$concurrentRate"
            }
        }
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                events += "transport"
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "ok"))
            }
        }

        val result = LegadoJavaAjaxRequestAdapter(client, limiter)
            .execute(source, source.baseUrl, "/search")

        assertEquals("ok", result)
        assertEquals(listOf("limit:${source.id}:2/100", "transport"), events)
    }

    @Test
    fun binaryBase64DataUriKeepsPinnedAnalyzeUrlLimiterBypass() = runBlocking {
        val events = mutableListOf<String>()
        val source = source().copy(concurrentRate = "1/100")
        val limiter = object : SourceRequestRateLimiter {
            override suspend fun acquire(sourceKey: String, concurrentRate: String?) {
                events += "limit:$sourceKey:$concurrentRate"
            }
        }
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                events += "transport"
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "bytes"))
            }
        }

        LegadoJavaAjaxRequestAdapter(client, limiter).execute(
            source,
            source.baseUrl,
            """data:image/png;base64,AAECAw==, {"type":"image"}""",
        )

        assertEquals(listOf("transport"), events)
    }

    @Test
    fun nonBase64BinaryTypeStillAcquiresTheSourceRateLimit() = runBlocking {
        val events = mutableListOf<String>()
        val source = source().copy(concurrentRate = "1/100")
        val limiter = object : SourceRequestRateLimiter {
            override suspend fun acquire(sourceKey: String, concurrentRate: String?) {
                events += "limit:$sourceKey:$concurrentRate"
            }
        }
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                events += "transport"
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = "bytes"))
            }
        }

        LegadoJavaAjaxRequestAdapter(client, limiter).execute(
            source,
            source.baseUrl,
            """https://ajax.example.com/image, {"type":"image"}""",
        )

        assertEquals(listOf("limit:${source.id}:1/100", "transport"), events)
    }
}
