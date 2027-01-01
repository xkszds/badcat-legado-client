package io.legado.app.model.analyzeRule

import app.badcat.engine.EngineResult
import app.badcat.client.runtime.RhinoSharedJsScopeManager
import app.badcat.client.runtime.RhinoSharedJsScopeRegistry
import app.badcat.client.runtime.InMemorySourceScriptFileCacheStore
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceOwnedHttpResponse
import okhttp3.OkHttpClient
import app.badcat.engine.SourceRequestRateLimiter
import com.bumptech.glide.load.model.GlideUrl
import io.legado.app.data.entities.BookSource
import io.legado.app.help.http.CookieStore
import io.legado.app.help.http.CookieStoreBackend
import okhttp3.Cookie
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class AnalyzeUrlSharedTransportTest {
    @Before
    fun resetRuntimeBeforeTest() {
        AnalyzeUrlHttpRuntime.resetForTests()
        RhinoSharedJsScopeRegistry.resetForTests()
        RhinoSharedJsScopeRegistry.install(
            RhinoSharedJsScopeManager(
                cryptoJsTextProvider = { null },
                remoteJsLibCacheStore = InMemorySourceScriptFileCacheStore,
            ),
        )
    }

    @After
    fun resetCookieStore() {
        CookieStore.install(null)
        AnalyzeUrlHttpRuntime.resetForTests()
        RhinoSharedJsScopeRegistry.resetForTests()
    }

    @Test
    fun constructorResolvesStaticUrlOptionsAndUsesTheInstalledSharedClient() = runBlocking {
        val limiterCalls = java.util.concurrent.atomic.AtomicInteger()
        val captured = mutableListOf<SourceHttpRequest>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                captured += request
                val rawRequest = Request.Builder().url(request.url).build()
                val raw = Response.Builder()
                    .request(rawRequest)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("fixture response".toResponseBody("text/plain".toMediaType()))
                    .build()
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "fixture response",
                        statusMessage = "OK",
                        rawResponse = raw,
                    ),
                )
            }
        }
        val limiter = SourceRequestRateLimiter { _, _ -> limiterCalls.incrementAndGet() }
        installEmptyCookieStore()
        AnalyzeUrlHttpRuntime.install(client, limiter)

        val analyze = AnalyzeUrl(
            "https://reader.example/search?q=hello world, {\"method\":\"GET\",\"retry\":2}",
            nestedAjaxHostCall = true,
        )
        val response = analyze.getStrResponseAwait()

        assertEquals("https://reader.example/search", analyze.urlNoQuery)
        assertEquals("fixture response", response.body)
        assertEquals(1, limiterCalls.get())
        assertEquals(1, captured.size)
        assertTrue(captured.single().url.contains("q=hello%20world") || captured.single().url.contains("q=hello+world"))
        assertEquals(2, captured.single().retryCount)
    }

    @Test
    fun binaryUrlOptionsReachTheOwnedSharedTransportBeforeBytesAreConsumed() = runBlocking {
        val captured = mutableListOf<SourceHttpRequest>()
        val limiterCalls = java.util.concurrent.atomic.AtomicInteger()
        installEmptyCookieStore()
        AnalyzeUrlHttpRuntime.install(
            recordingClient(captured, responseBody = "binary-fixture"),
            SourceRequestRateLimiter { _, _ -> limiterCalls.incrementAndGet() },
        )

        val bytes = AnalyzeUrl(
            """https://reader.example/image.png, {"method":"POST","charset":"UTF-8","headers":{"X-Image-Rule":"option"},"body":"q=中文","timeout":7200,"followRedirects":false,"retry":3,"dnsIp":"127.0.0.1","js":"result + '/signed'","origin":"https://origin.example/book/7","serverID":42,"type":"image"}""",
            source = BookSource(bookSourceUrl = "https://reader.example/"),
            callTimeout = 9_000L,
        ).getByteArrayAwait()

        assertArrayEquals("binary-fixture".toByteArray(), bytes)
        assertEquals(1, limiterCalls.get())
        val request = captured.single()
        assertEquals("https://reader.example/image.png/signed", request.url)
        assertEquals("POST", request.method)
        assertEquals("q=%E4%B8%AD%E6%96%87", request.body)
        assertEquals("option", request.headers["X-Image-Rule"])
        assertEquals("UTF-8", request.requestCharset)
        assertEquals(7_200L, request.timeoutMillis)
        assertEquals(9_000L, request.callTimeoutMillis)
        assertEquals(false, request.followRedirects)
        assertEquals(3, request.retryCount)
        assertEquals("127.0.0.1", request.dnsIp)
        assertEquals("https://origin.example/book/7", request.origin)
        assertEquals(42L, request.serverId)
        assertEquals("image", request.type)
    }

    @Test
    fun glideUrlCarriesResolvedUrlOptionHeadersAndSourceHeaders() {
        installEmptyCookieStore()
        val analyze = AnalyzeUrl(
            """https://reader.example/cover.png, {"headers":{"X-Rule-Image":"rule-value"}}""",
            headerMapF = linkedMapOf(
                "Referer" to "https://reader.example/book/1",
                "User-Agent" to "Badcat-Test-Agent",
            ),
        )

        val glideUrl = analyze.getGlideUrl()

        assertEquals("https://reader.example/cover.png", glideUrl.toStringUrl())
        assertEquals("https://reader.example/book/1", glideUrl.headers["Referer"])
        assertEquals("Badcat-Test-Agent", glideUrl.headers["User-Agent"])
        assertEquals("rule-value", glideUrl.headers["X-Rule-Image"])
    }

    @Test
    fun internalMarkerSuppressesDomainGlobalCookiesWithoutLeakingToTransport() = runBlocking {
        val captured = mutableListOf<SourceHttpRequest>()
        CookieStore.install(object : CookieStoreBackend {
            override fun getCookie(url: String): String = "domain_global=must_not_leak"
            override fun getPersistentCookie(url: String): String = "domain_global=must_not_leak"
            override fun getSessionCookie(url: String): String = ""
            override fun saveResponseCookies(url: String, cookies: List<Cookie>) = Unit
            override fun removeCookieKey(url: String, key: String) = Unit
            override fun setCookie(url: String, cookie: String) = Unit
            override fun replaceCookie(url: String, cookie: String) = Unit
            override fun removeForUrl(url: String) = Unit
            override fun clearPersistentCookies() = Unit
        })
        AnalyzeUrlHttpRuntime.install(
            recordingClient(captured),
            SourceRequestRateLimiter { _, _ -> Unit },
        )

        AnalyzeUrl(
            "https://cdn.example/image.png",
            source = BookSource(
                bookSourceUrl = "https://cdn.example/",
                header = """{"Referer":"https://book.example/chapter/2","Cookie":"target_url_cookie=webview","X-Badcat-Internal-Skip-Stored-Cookies":"true"}""",
            ),
        ).getByteArrayAwait()

        assertEquals(false, captured.single().useCookieStore)
        assertTrue(captured.single().bypassLoginHeaders)
        assertEquals(false, captured.single().loginHeaderEligible)
        val headers = captured.single().headers
        assertEquals("target_url_cookie=webview", headers["Cookie"])
        assertNull(headers[AnalyzeUrl.HEADER_SKIP_STORED_COOKIES])
    }

    @Test
    fun skipRateLimitOnlySkipsTextRequestAdmission() = runBlocking {
        val limiterCalls = java.util.concurrent.atomic.AtomicInteger()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                val raw = Response.Builder()
                    .request(Request.Builder().url(request.url).build())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("ok".toResponseBody())
                    .build()
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "ok", statusMessage = "OK", rawResponse = raw),
                )
            }
        }
        installEmptyCookieStore()
        AnalyzeUrlHttpRuntime.install(client, SourceRequestRateLimiter { _, _ -> limiterCalls.incrementAndGet() })
        AnalyzeUrl("https://reader.example/").getStrResponseAwait(skipRateLimit = true)
        assertEquals(0, limiterCalls.get())
    }
    @Test
    fun responseAwaitMapsHeadOptionToGetLikePinnedUpstream() = runBlocking {
        val captured = mutableListOf<SourceHttpRequest>()
        val limiterCalls = java.util.concurrent.atomic.AtomicInteger()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                error("getResponseAwait must retain the live owned-response path")

            override suspend fun executeOwned(request: SourceHttpRequest): EngineResult<SourceOwnedHttpResponse> {
                captured += request
                val rawRequest = Request.Builder().url(request.url).method(request.method, request.body?.toRequestBody()).build()
                val rawResponse = Response.Builder()
                    .request(rawRequest)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("ok".toResponseBody())
                    .build()
                return EngineResult.Success(SourceOwnedHttpResponse(OkHttpClient().newCall(rawRequest), rawResponse))
            }
        }
        installEmptyCookieStore()
        AnalyzeUrlHttpRuntime.install(client, SourceRequestRateLimiter { _, _ -> limiterCalls.incrementAndGet() })

        AnalyzeUrl("""https://reader.example/resource, {"method":"HEAD"}""")
            .getResponseAwait()
            .close()

        assertEquals(1, limiterCalls.get())
        assertEquals("GET", captured.single().method)
    }

    @Test
    fun errorResponseDoesNotReplaceInvalidRequestUrlWithLocalhost() {
        val analyze = AnalyzeUrl("https://reader.example/")
        val urlField = AnalyzeUrl::class.java.getDeclaredField("url").apply { isAccessible = true }
        urlField.set(analyze, "not a valid URL")

        val failure = runCatching { analyze.getErrResponse(IllegalStateException("request failed")) }

        assertTrue(failure.isFailure)
        assertTrue(failure.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun textResponseHeadOptionStillUsesHead() = runBlocking {
        val captured = mutableListOf<SourceHttpRequest>()
        installEmptyCookieStore()
        AnalyzeUrlHttpRuntime.install(
            recordingClient(captured),
            SourceRequestRateLimiter { _, _ -> Unit },
        )

        AnalyzeUrl("""https://reader.example/resource, {"method":"HEAD"}""")
            .getStrResponseAwait(useWebView = false)

        assertEquals("HEAD", captured.single().method)
    }

    @Test
    fun byteArrayAndInputStreamMethodsUseResponseAwaitPostOrGetFallback() = runBlocking {
        val captured = mutableListOf<SourceHttpRequest>()
        val limiterCalls = java.util.concurrent.atomic.AtomicInteger()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                error("binary response methods must retain the live owned-response path")

            override suspend fun executeOwned(request: SourceHttpRequest): EngineResult<SourceOwnedHttpResponse> {
                captured += request
                val rawRequest = Request.Builder().url(request.url).method(request.method, request.body?.toRequestBody()).build()
                val rawResponse = Response.Builder()
                    .request(rawRequest)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("payload".toResponseBody())
                    .build()
                return EngineResult.Success(SourceOwnedHttpResponse(OkHttpClient().newCall(rawRequest), rawResponse))
            }
        }
        installEmptyCookieStore()
        AnalyzeUrlHttpRuntime.install(client, SourceRequestRateLimiter { _, _ -> limiterCalls.incrementAndGet() })

        val bytes = AnalyzeUrl("""https://reader.example/bytes, {"method":"HEAD"}""").getByteArrayAwait()
        val stream = AnalyzeUrl("""https://reader.example/stream, {"method":"HEAD"}""").getInputStreamAwait()
        val streamed = stream.use { it.readBytes() }
        val postBytes = AnalyzeUrl("""https://reader.example/post, {"method":"POST","body":"payload"}""").getByteArrayAwait()

        assertArrayEquals("payload".toByteArray(), bytes)
        assertArrayEquals("payload".toByteArray(), streamed)
        assertArrayEquals("payload".toByteArray(), postBytes)
        assertEquals(listOf("GET", "GET", "POST"), captured.map { it.method })
        assertEquals(3, limiterCalls.get())
    }

    @Test
    fun uploadUsesSharedTransportAndPreservesMultipartFieldsAndFilePayload() = runBlocking {
        val captured = mutableListOf<SourceHttpRequest>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                captured += request
                val rawRequest = Request.Builder().url(request.url)
                    .method("POST", ByteArray(0).toRequestBody()).build()
                val raw = Response.Builder().request(rawRequest).protocol(Protocol.HTTP_1_1)
                    .code(200).message("OK").body("uploaded".toResponseBody()).build()
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "uploaded", statusMessage = "OK", rawResponse = raw),
                )
            }
        }
        val limiterCalls = java.util.concurrent.atomic.AtomicInteger()
        CookieStore.install(object : CookieStoreBackend {
            override fun getCookie(url: String): String = "session=stored"
            override fun getPersistentCookie(url: String): String = "session=stored"
            override fun getSessionCookie(url: String): String = ""
            override fun saveResponseCookies(url: String, cookies: List<Cookie>) = Unit
            override fun removeCookieKey(url: String, key: String) = Unit
            override fun setCookie(url: String, cookie: String) = Unit
            override fun replaceCookie(url: String, cookie: String) = Unit
            override fun removeForUrl(url: String) = Unit
            override fun clearPersistentCookies() = Unit
        })
        AnalyzeUrlHttpRuntime.install(client, SourceRequestRateLimiter { _, _ -> limiterCalls.incrementAndGet() })
        val analyze = AnalyzeUrl(
            """https://reader.example/upload?discard=1, {"method":"GET","headers":{"X-Option":"must-not-be-sent"},"body":"{\"avatar\":\"fileRequest\",\"caption\":\"hello\"}"}""",
            headerMapF = mapOf("Referer" to "https://reader.example/source", "Cookie" to "session=explicit"),
        )
        val response = analyze.upload("cover.bin", byteArrayOf(1, 2, 3), "application/octet-stream")

        assertEquals("uploaded", response.body)
        assertEquals("upload must bypass the ordinary source rate limiter", 0, limiterCalls.get())
        val request = captured.single()
        assertEquals("POST", request.method)
        assertEquals("https://reader.example/upload", request.url)
        assertTrue(request.headers.isEmpty())
        assertTrue(!request.useCookieJar)
        assertEquals(true, request.injectDefaultUserAgentBeforeHeaders)
        assertNull(request.body)
        assertEquals(2, request.multipartParts.size)
        val upload = request.multipartParts.single { it.name == "avatar" }
        val caption = request.multipartParts.single { it.name == "caption" }
        assertEquals("avatar", upload.name)
        assertEquals("cover.bin", upload.fileName)
        assertEquals("application/octet-stream", upload.contentType)
        assertArrayEquals(byteArrayOf(1, 2, 3), upload.bytes)
        assertEquals("hello", caption.value)
    }


    private fun recordingClient(
        captured: MutableList<SourceHttpRequest>,
        responseBody: String = "fixture response",
    ): SourceRequestClient = object : SourceRequestClient {
        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            captured += request
            val rawRequest = Request.Builder().url(request.url).build()
            val raw = Response.Builder()
                .request(rawRequest)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(responseBody.toResponseBody("text/plain".toMediaType()))
                .build()
            return EngineResult.Success(
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = request.url,
                    body = responseBody,
                    statusMessage = "OK",
                    rawResponse = raw,
                ),
            )
        }

        override suspend fun executeOwned(request: SourceHttpRequest): EngineResult<SourceOwnedHttpResponse> {
            captured += request
            val rawRequest = Request.Builder()
                .url(request.url)
                .method(request.method, request.body?.toRequestBody())
                .build()
            val raw = Response.Builder()
                .request(rawRequest)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(responseBody.toResponseBody("text/plain".toMediaType()))
                .build()
            return EngineResult.Success(SourceOwnedHttpResponse(OkHttpClient().newCall(rawRequest), raw))
        }
    }

    @Test
    fun nestedAjaxUrlJsFailsBeforeTransport() {
        val captured = mutableListOf<SourceHttpRequest>()
        installEmptyCookieStore()
        AnalyzeUrlHttpRuntime.install(recordingClient(captured), SourceRequestRateLimiter { _, _ -> })

        val result = runCatching {
            AnalyzeUrl(
                """https://reader.example/path, {"js":"result + '/rewritten'"}""",
                nestedAjaxHostCall = true,
            )
        }

        assertTrue(result.isFailure)
        assertEquals(0, captured.size)
    }

    @Test
    fun nestedAjaxBodyJsFailsAfterExactlyOneTransportRequest() = runBlocking {
        val captured = mutableListOf<SourceHttpRequest>()
        installEmptyCookieStore()
        AnalyzeUrlHttpRuntime.install(recordingClient(captured), SourceRequestRateLimiter { _, _ -> })
        val analyze = AnalyzeUrl(
            """https://reader.example/path, {"bodyJs":"result.toUpperCase()"}""",
            nestedAjaxHostCall = true,
        )

        val result = runCatching { analyze.getStrResponseAwait() }

        assertTrue(result.isFailure)
        assertEquals(1, captured.size)
    }

    @Test
    fun nestedAjaxWebViewFailsBeforeTransport() = runBlocking {
        val captured = mutableListOf<SourceHttpRequest>()
        installEmptyCookieStore()
        AnalyzeUrlHttpRuntime.install(recordingClient(captured), SourceRequestRateLimiter { _, _ -> })
        val analyze = AnalyzeUrl(
            """https://reader.example/path, {"webView":true}""",
            nestedAjaxHostCall = true,
        )

        val result = runCatching { analyze.getStrResponseAwait() }

        assertTrue(result.isFailure)
        assertEquals(0, captured.size)
    }

    private fun installEmptyCookieStore() {
        CookieStore.install(object : CookieStoreBackend {
            override fun getCookie(url: String): String = ""
            override fun getPersistentCookie(url: String): String = ""
            override fun getSessionCookie(url: String): String = ""
            override fun saveResponseCookies(url: String, cookies: List<Cookie>) = Unit
            override fun removeCookieKey(url: String, key: String) = Unit
            override fun setCookie(url: String, cookie: String) = Unit
            override fun replaceCookie(url: String, cookie: String) = Unit
            override fun removeForUrl(url: String) = Unit
            override fun clearPersistentCookies() = Unit
        })
    }

}
