package app.badcat.engine

import okhttp3.Cookie
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

class OkHttpSourceRequestClientTest {

    @Test
    fun successfulResponseIncludesElapsedCallTime() = runBlocking {
        ServerSocket(0).use { server ->
            server.soTimeout = 5_000
            val worker = thread {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.UTF_8)
                    while (reader.readLine()?.isNotEmpty() == true) Unit
                    Thread.sleep(25)
                    val payload = "ok".toByteArray(StandardCharsets.UTF_8)
                    socket.getOutputStream().apply {
                        write("HTTP/1.1 200 OK\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n".toByteArray(StandardCharsets.US_ASCII))
                        write(payload)
                        flush()
                    }
                }
            }
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "call-time-fixture",
                    url = "http://127.0.0.1:${server.localPort}/",
                    useCookieJar = false,
                ),
            )
            worker.join(5_000)
            assertTrue(!worker.isAlive, "HTTP fixture server should finish")
            val response = (result as EngineResult.Success).value
            assertEquals("ok", response.body)
            assertTrue(response.callTime >= 10, "callTime should include the delayed server response")
        }
    }

    @Test
    fun absentAndPresentEmptyHttpBodiesRemainDistinguishable() = runBlocking {
        ServerSocket(0).use { server ->
            server.soTimeout = 5_000
            val worker = thread {
                repeat(5) { index ->
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = socket.getInputStream().bufferedReader(StandardCharsets.UTF_8)
                        while (reader.readLine()?.isNotEmpty() == true) Unit
                        val response = when (index) {
                            0 -> "HTTP/1.1 204 No Content\r\nConnection: close\r\n\r\n"
                            1 -> "HTTP/1.1 205 Reset Content\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                            2 -> "HTTP/1.1 304 Not Modified\r\nConnection: close\r\n\r\n"
                            3 -> "HTTP/1.1 200 OK\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                            else -> "HTTP/1.1 200 OK\r\nContent-Length: 10\r\nConnection: close\r\n\r\n"
                        }
                        socket.getOutputStream().apply {
                            write(response.toByteArray(StandardCharsets.US_ASCII))
                            flush()
                        }
                    }
                }
            }
            val client = OkHttpSourceRequestClient()
            suspend fun fetch(path: String, method: String = "GET") =
                (client.execute(
                    SourceHttpRequest(
                        sourceId = "body-fixture-$path",
                        url = "http://127.0.0.1:${server.localPort}/$path",
                        method = method,
                        useCookieJar = false,
                    ),
                ) as EngineResult.Success).value

            val absent204 = fetch("no-content-204")
            val absent205 = fetch("no-content-205")
            val absent304 = fetch("no-content-304")
            val empty = fetch("empty-200")
            val head = fetch("head", "HEAD")
            worker.join(5_000)
            assertTrue(!worker.isAlive, "HTTP fixture server should finish")

            listOf(absent204, absent205, absent304, head).forEach { response ->
                assertEquals("", response.body)
                assertEquals(false, response.bodyPresent)
            }
            assertEquals("", empty.body)
            assertEquals(true, empty.bodyPresent)
        }
    }

    @Test
    fun explicitCookieHeaderMergesWithCookieStoreOnEveryRedirectExchange() = runBlocking {
        ServerSocket(0).use { server ->
            server.soTimeout = 5_000
            val receivedCookies = java.util.concurrent.CopyOnWriteArrayList<String>()
            val worker = thread {
                repeat(2) { index ->
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = socket.getInputStream().bufferedReader(StandardCharsets.UTF_8)
                        var cookie = ""
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            if (line.startsWith("Cookie:", ignoreCase = true)) {
                                cookie = line.substringAfter(':').trim()
                            }
                        }
                        receivedCookies += cookie
                        val output = socket.getOutputStream()
                        if (index == 0) {
                            output.write(
                                ("HTTP/1.1 302 Found\r\n" +
                                    "Location: /final\r\n" +
                                    "Set-Cookie: sid=jar; Path=/\r\n" +
                                    "Content-Length: 0\r\n" +
                                    "Connection: close\r\n\r\n")
                                    .toByteArray(StandardCharsets.US_ASCII),
                            )
                        } else {
                            val payload = "ok".toByteArray(StandardCharsets.UTF_8)
                            output.write(
                                ("HTTP/1.1 200 OK\r\nContent-Length: ${payload.size}\r\n" +
                                    "Connection: close\r\n\r\n")
                                    .toByteArray(StandardCharsets.US_ASCII),
                            )
                            output.write(payload)
                        }
                        output.flush()
                    }
                }
            }
            val jar = MemorySourceCookieJar()
            val result = OkHttpSourceRequestClient(
                cookieJarProvider = { jar },
            ).execute(
                SourceHttpRequest(
                    sourceId = "http://127.0.0.1/source.json",
                    url = "http://127.0.0.1:${server.localPort}/start",
                    headers = mapOf("Cookie" to "sid=explicit; theme=dark"),
                ),
            )
            worker.join(5_000)
            assertTrue(!worker.isAlive, "redirect fixture server should finish")
            assertEquals("ok", (result as EngineResult.Success).value.body)
            assertEquals(
                listOf("sid=explicit; theme=dark", "sid=jar; theme=dark"),
                receivedCookies,
            )
        }
    }

    @Test
    fun rejectsOversizedUrlsWhenTransportIsCalledDirectly() = runBlocking {
        val result = OkHttpSourceRequestClient().execute(
            SourceHttpRequest(
                sourceId = "oversized-url-fixture",
                url = "https://example.com/" + "a".repeat(16 * 1024),
                useCookieJar = false,
            ),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
    }

    @Test
    fun rejectsDirectTransportUrlsOutsideCredentialFreeHttpAndHttps() = runBlocking {
        val client = OkHttpSourceRequestClient()
        listOf(
            "file:///etc/passwd",
            "javascript:alert(1)",
            "http://user:pass@127.0.0.1/",
            "https://@127.0.0.1/",
        ).forEach { url ->
            val result = client.execute(
                SourceHttpRequest(
                    sourceId = "unsafe-url-fixture",
                    url = url,
                    useCookieJar = false,
                ),
            )
            assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code, url)
        }
    }

    @Test
    fun rejectsDirectTransportHeadersOutsideConfiguredLimits() = runBlocking {
        val client = OkHttpSourceRequestClient()
        val invalidHeaders = listOf(
            (0..100).associate { "X-$it" to "v" },
            mapOf("X-Large" to "v".repeat(8 * 1024 + 1)),
            mapOf("X-Test" to "safe\r\nInjected: yes"),
        )
        invalidHeaders.forEach { headers ->
            val result = client.execute(
                SourceHttpRequest(
                    sourceId = "direct-header-fixture",
                    url = "http://127.0.0.1:1/",
                    headers = headers,
                    useCookieJar = false,
                ),
            )
            assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
        }
    }

    @Test
    fun rejectsUnsupportedMethodsWhenTransportIsCalledDirectly() = runBlocking {
        val result = OkHttpSourceRequestClient().execute(
            SourceHttpRequest(
                sourceId = "unsupported-method-fixture",
                url = "https://example.com/",
                method = "DELETE",
                useCookieJar = false,
            ),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, (result as EngineResult.Failure).code)
    }

    @Test
    fun rejectsRequestBodiesThatExceedTheConfiguredByteLimit() = runBlocking {
        val result = OkHttpSourceRequestClient(maxRequestBytes = 4).execute(
            SourceHttpRequest(
                sourceId = "request-size-fixture",
                url = "http://127.0.0.1:1/",
                method = "POST",
                body = "ééé",
                useCookieJar = false,
            ),
        )

        val failure = result as EngineResult.Failure
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
    }

    @Test
    fun utf8EncodedLengthCountsSupplementaryAndUnpairedSurrogates() {
        assertEquals(1L, utf8EncodedLength("a"))
        assertEquals(2L, utf8EncodedLength("é"))
        assertEquals(3L, utf8EncodedLength("中"))
        assertEquals(4L, utf8EncodedLength("😀"))
        assertEquals(1L, utf8EncodedLength("\uD800"))
    }

    @Test
    fun rejectsUtf8RequestBodiesByEncodedByteSizeBeforeBuildingRequestBody() = runBlocking {
        val result = OkHttpSourceRequestClient(maxRequestBytes = 4).execute(
            SourceHttpRequest(
                sourceId = "utf8-request-size-fixture",
                url = "http://127.0.0.1:1/",
                method = "POST",
                body = "ééé",
                useCookieJar = false,
            ),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
    }

    @Test
    fun rejectsBodiesForMethodsThatDoNotSupportRequestBodies() = runBlocking {
        listOf("GET", "HEAD").forEach { method ->
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "body-forbidden-$method",
                    url = "http://127.0.0.1:1/",
                    method = method,
                    body = "unexpected",
                    useCookieJar = false,
                ),
            )
            assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
        }
    }

    @Test
    fun cookieJarStoresAndReturnsMatchingCookies() {
        val jar = MemorySourceCookieJar()
        val url = "https://reader.example/path/page".toHttpUrl()
        val cookie = Cookie.Builder()
            .name("sid")
            .value("abc123")
            .domain("reader.example")
            .path("/")
            .build()

        jar.saveFromResponse(url, listOf(cookie))

        assertEquals(listOf(cookie), jar.loadForRequest(url))
        assertTrue(jar.loadForRequest("https://other.example/".toHttpUrl()).isEmpty())
    }

    @Test
    fun cookieJarKeepsPathAndSecureScope() {
        val jar = MemorySourceCookieJar()
        val secureUrl = "https://reader.example/private/login".toHttpUrl()
        val cookie = Cookie.Builder()
            .name("token")
            .value("secret")
            .domain("reader.example")
            .path("/private")
            .secure()
            .build()

        jar.saveFromResponse(secureUrl, listOf(cookie))

        assertEquals(listOf(cookie), jar.loadForRequest(secureUrl))
        assertTrue(jar.loadForRequest("https://reader.example/public".toHttpUrl()).isEmpty())
        assertTrue(jar.loadForRequest("http://reader.example/private".toHttpUrl()).isEmpty())
    }

    @Test
    fun separateSourceJarsDoNotShareCookies() {
        val firstSourceJar = MemorySourceCookieJar()
        val secondSourceJar = MemorySourceCookieJar()
        val url = "https://reader.example/".toHttpUrl()
        val cookie = Cookie.Builder()
            .name("sid")
            .value("source-one")
            .domain("reader.example")
            .build()

        firstSourceJar.saveFromResponse(url, listOf(cookie))

        assertEquals(listOf(cookie), firstSourceJar.loadForRequest(url))
        assertTrue(secondSourceJar.loadForRequest(url).isEmpty())
    }

    @Test
    fun cookieJarBoundsStorageWhenSourceEmitsManyDistinctCookies() {
        val jar = MemorySourceCookieJar()
        val url = "https://reader.example/".toHttpUrl()
        val cookies = (0..3_100).map { index ->
            Cookie.Builder()
                .name("cookie_$index")
                .value("value")
                .domain("reader.example")
                .build()
        }

        jar.saveFromResponse(url, cookies)

        assertTrue(jar.size <= 3_000)
        assertTrue(jar.loadForRequest(url).size <= 3_000)
    }

    @Test
    fun cookieJarLimitRemainsEnforcedAcrossConcurrentResponses() {
        val jar = MemorySourceCookieJar()
        val url = "https://reader.example/".toHttpUrl()
        val workers = (0 until 8).map { worker ->
            Thread {
                val cookies = (0 until 500).map { index ->
                    Cookie.Builder()
                        .name("cookie_${worker}_$index")
                        .value("value")
                        .domain("reader.example")
                        .build()
                }
                jar.saveFromResponse(url, cookies)
            }.apply { start() }
        }

        workers.forEach { it.join() }

        assertTrue(jar.size <= 3_000)
        assertTrue(jar.loadForRequest(url).size <= 3_000)
    }

    @Test
    fun parsesOnlyLiteralIpv4AndIpv6DnsAddresses() {
        val addresses = parseDnsIpAddresses("192.0.2.10, [2001:db8::10]")
        assertEquals(
            listOf(
                InetAddress.getByName("192.0.2.10"),
                InetAddress.getByName("2001:db8::10"),
            ),
            addresses,
        )
        listOf(
            "",
            "reader.example",
            "192.0.2.1/24",
            "192.0.2.999",
            "2001:db8::1%eth0",
            "[2001:db8::1",
        ).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> { parseDnsIpAddresses(invalid) }
        }
    }

    @Test
    fun scopedDnsOverridesOnlyTheRequestHostAndDelegatesOtherHosts() {
        val fallbackLookups = mutableListOf<String>()
        val fallbackAddress = InetAddress.getByName("198.51.100.7")
        val fallback = Dns { hostname ->
            fallbackLookups += hostname
            listOf(fallbackAddress)
        }
        val overrideAddress = InetAddress.getByName("192.0.2.10")
        val scoped = buildScopedDns("reader.example", listOf(overrideAddress), fallback)

        assertEquals(listOf(overrideAddress), scoped.lookup("reader.example"))
        assertEquals(listOf(overrideAddress), scoped.lookup("READER.EXAMPLE"))
        assertEquals(listOf(fallbackAddress), scoped.lookup("cdn.example"))
        assertEquals(listOf("cdn.example"), fallbackLookups)
    }

    @Test
    fun perRequestDnsOptionIsAppliedToTheResolvedHostOnly() {
        val client = OkHttpSourceRequestClient()
        val configured = client.clientFor(
            SourceHttpRequest(
                sourceId = "dns-option-source",
                url = "https://reader.example/search",
                dnsIp = "192.0.2.10",
            ),
        )
        assertEquals(
            listOf(InetAddress.getByName("192.0.2.10")),
            configured.dns.lookup("reader.example"),
        )
    }

    @Test
    fun invalidDnsOptionFailsBeforeAnyNetworkRequest() = runBlocking {
        val result = OkHttpSourceRequestClient().execute(
            SourceHttpRequest(
                sourceId = "invalid-dns-option-source",
                url = "http://127.0.0.1:1/search",
                dnsIp = "not-an-ip-address",
                useCookieJar = false,
            ),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, (result as EngineResult.Failure).code)
    }

    @Test
    fun defaultTimeoutsBoundConnectReadAndWholeCall() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(sourceId = "default-timeout-fixture", url = "https://reader.example/"),
        )
        assertEquals(20_000, client.connectTimeoutMillis)
        // The pinned Legado HttpHelper configures a 60-second read timeout.
        assertEquals(60_000, client.readTimeoutMillis)
        assertEquals(30_000, client.writeTimeoutMillis)
        assertEquals(60_000, client.callTimeoutMillis)
    }

    @Test
    fun perRequestTimeoutAppliesToConnectReadWriteAndWholeCall() {
        val timeoutMillis = 4_000L
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "timeout-fixture",
                url = "https://reader.example/",
                timeoutMillis = timeoutMillis,
            ),
        )

        // AnalyzeUrlNetworkOptions changes readTimeout and derives callTimeout;
        // shared connect/write timeout values remain those of the base client.
        assertEquals(20_000, client.connectTimeoutMillis)
        assertEquals(timeoutMillis.toInt(), client.readTimeoutMillis)
        assertEquals(30_000, client.writeTimeoutMillis)
        assertEquals(60_000, client.callTimeoutMillis)
    }

    @Test
    fun derivesWholeCallTimeoutLikePinnedAnalyzeUrlNetworkOptions() {
        assertEquals(60_000L, derivedCallTimeoutMillis(1_000L))
        assertEquals(60_000L, derivedCallTimeoutMillis(30_000L))
        assertEquals(120_000L, derivedCallTimeoutMillis(60_000L))
        assertEquals(Int.MAX_VALUE.toLong(), derivedCallTimeoutMillis(Int.MAX_VALUE.toLong()))
    }

    @Test
    fun retriesOnlyTransientResponsesForIdempotentReadMethods() {
        listOf(408, 425, 429, 500, 502, 503, 504).forEach { status ->
            assertTrue(shouldRetryHttpResponse("GET", status), "GET $status should be retryable")
            assertTrue(shouldRetryHttpResponse("HEAD", status), "HEAD $status should be retryable")
        }
        listOf(400, 401, 403, 404, 501).forEach { status ->
            assertTrue(!shouldRetryHttpResponse("GET", status), "GET $status must not be retried")
        }
        assertTrue(!shouldRetryHttpResponse("POST", 503))
        assertTrue(!shouldRetryHttpResponse("PUT", 502))
    }

    @Test
    fun clientAllowsProtocolUpgradesWhileKeepingTheHttpsDowngradeGuard() {
        val transport = OkHttpSourceRequestClient()
        val request = SourceHttpRequest(
            sourceId = "redirect-policy-fixture",
            url = "http://reader.example/search",
            useCookieJar = false,
        )
        val defaultClient = transport.clientFor(request)
        assertTrue(defaultClient.followRedirects)
        assertTrue(defaultClient.followSslRedirects)
        assertTrue(defaultClient.networkInterceptors.contains(SafeRedirectInterceptor))

        val explicitRedirectClient = transport.clientFor(request.copy(followRedirects = true))
        assertTrue(explicitRedirectClient.followRedirects)
        assertTrue(explicitRedirectClient.followSslRedirects)
        assertTrue(explicitRedirectClient.networkInterceptors.contains(SafeRedirectInterceptor))

        val noRedirectClient = transport.clientFor(request.copy(followRedirects = false))
        assertTrue(!noRedirectClient.followRedirects)
        // Pinned AnalyzeUrlNetworkOptions applies the same option to both flags.
        assertTrue(!noRedirectClient.followSslRedirects)
        assertTrue(noRedirectClient.networkInterceptors.contains(SafeRedirectInterceptor))
    }

    @Test
    fun redirectValidatorAllowsSafeRelativeAndCrossHostHttpsRedirects() {
        val from = "https://reader.example/book/1".toHttpUrl()
        assertTrue(isSafeRedirectTarget(from, "../login"))
        assertTrue(isSafeRedirectTarget(from, "https://cdn.example/book/1"))
    }

    @Test
    fun redirectValidatorRejectsCredentialsAndHttpsDowngrades() {
        val from = "https://reader.example/book/1".toHttpUrl()
        assertTrue(!isSafeRedirectTarget(from, "https://user:pass@cdn.example/book/1"))
        assertTrue(!isSafeRedirectTarget(from, "http://reader.example/book/1"))
        assertTrue(!isSafeRedirectTarget(from, "javascript:alert(1)"))
        assertTrue(!isSafeRedirectTarget(from, "file:///etc/passwd"))
    }

    @Test
    fun redirectValidatorAllowsHttpToHttpsUpgrade() {
        val from = "http://reader.example/book/1".toHttpUrl()
        assertTrue(isSafeRedirectTarget(from, "https://reader.example/book/1"))
    }
    @Test
    fun retriesTransientReadAndDnsFailuresButNeverTlsOrWrites() {
        assertTrue(shouldRetryIOException("GET", java.net.SocketTimeoutException("read timed out")))
        assertTrue(shouldRetryIOException("HEAD", java.io.EOFException("unexpected end of stream")))
        assertTrue(shouldRetryIOException("GET", java.net.ProtocolException("unexpected end of stream")))
        assertTrue(shouldRetryIOException("GET", java.net.UnknownHostException("temporary DNS failure")))
        assertTrue(!shouldRetryIOException("GET", javax.net.ssl.SSLHandshakeException("certificate verify failed")))
        assertTrue(!shouldRetryIOException("POST", java.net.SocketTimeoutException("write timed out")))
    }
}
