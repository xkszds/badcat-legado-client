package app.badcat.engine

import okhttp3.Cookie
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import java.net.ServerSocket
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

class OkHttpSourceRequestClientTest {

    @Test
    fun routesHttpRequestsThroughConfiguredPerSourceProxy() = runBlocking {
        val server = ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())
        server.soTimeout = 5_000
        val requestLine = AtomicReference<String?>()
        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val reader = java.io.BufferedReader(
                        java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                    )
                    requestLine.set(reader.readLine())
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    socket.getOutputStream().write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok".toByteArray(Charsets.UTF_8),
                    )
                    socket.getOutputStream().flush()
                }
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "http-proxy-fixture",
                    url = "http://reader.invalid/chapter?id=7",
                    proxyConfig = parseProxyConfig("http://127.0.0.1:${server.localPort}"),
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(200, response.statusCode)
            assertEquals("ok", response.body)
            assertEquals("GET http://reader.invalid/chapter?id=7 HTTP/1.1", requestLine.get())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun responseBodyUsesContentTypeCharsetNotLegadoParameterCharset() = runBlocking {
        val server = ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())
        server.soTimeout = 5_000
        val body = "café".toByteArray(Charsets.ISO_8859_1)
        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val reader = java.io.BufferedReader(
                        java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                    )
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    val headers = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: text/plain; charset=ISO-8859-1\r\n" +
                        "Content-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                    socket.getOutputStream().write(headers.toByteArray(Charsets.US_ASCII) + body)
                    socket.getOutputStream().flush()
                }
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient(
                    connectTimeoutSeconds = 3,
                    readTimeoutSeconds = 3,
                    writeTimeoutSeconds = 3,
                ).execute(
                    SourceHttpRequest(
                        sourceId = "response-charset-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        parameterCharset = "UTF-16",
                        preserveBodyBytes = true,
                    ),
                ),
            ).value
            assertEquals("café", response.body)
            assertContentEquals(body, response.bodyBytes)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun htmlResponseUsesMetaCharsetWhenHttpHeaderOmitsIt() = runBlocking {
        val server = ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())
        server.soTimeout = 5_000
        val html = """<html><head><meta http-equiv="Content-Type" content="text/html; charset=gbk"></head><body>中文书名</body></html>"""
        val body = html.toByteArray(java.nio.charset.Charset.forName("GBK"))
        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val reader = java.io.BufferedReader(
                        java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                    )
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    val headers = listOf(
                        "HTTP/1.1 200 OK",
                        "Content-Type: text/html",
                        "Content-Length: ${body.size}",
                        "Connection: close",
                        "",
                        "",
                    ).joinToString("\r\n")
                    socket.getOutputStream().write(headers.toByteArray(Charsets.US_ASCII) + body)
                    socket.getOutputStream().flush()
                }
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient(
                    connectTimeoutSeconds = 3,
                    readTimeoutSeconds = 3,
                    writeTimeoutSeconds = 3,
                ).execute(
                    SourceHttpRequest(
                        sourceId = "html-meta-charset-fixture",
                        url = "http://127.0.0.1:${server.localPort}/search",
                        preserveBodyBytes = true,
                    ),
                ),
            ).value
            assertEquals(html, response.body)
            assertContentEquals(body, response.bodyBytes)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun retriesTransientConnectionFailuresOnlyForIdempotentReads() {
        val timeout = java.net.SocketTimeoutException("connect timed out")
        val reset = java.net.SocketException("connection reset")
        val dns = java.net.UnknownHostException("temporary DNS failure")
        val tls = javax.net.ssl.SSLHandshakeException("certificate rejected")
        assertTrue(shouldRetryIOException("GET", timeout))
        assertTrue(shouldRetryIOException("HEAD", reset))
        assertTrue(shouldRetryIOException("GET", dns))
        assertTrue(!shouldRetryIOException("GET", tls))
        assertTrue(!shouldRetryIOException("POST", timeout))
        assertTrue(!shouldRetryIOException("PUT", reset))
        assertTrue(!shouldRetryIOException("GET", java.net.ProtocolException("malformed response")))
    }


    @Test
    fun productionTransportSendsLegadoDefaultUserAgentAndHonorsNullOptOut() = runBlocking {
        val server = ServerSocket(0, 2, java.net.InetAddress.getLoopbackAddress())
        server.soTimeout = 5_000
        val received = java.util.Collections.synchronizedList(mutableListOf<String?>())
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                repeat(2) {
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = java.io.BufferedReader(
                            java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                        )
                        reader.readLine()
                        var userAgent: String? = null
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            if (line.substringBefore(':').equals("User-Agent", ignoreCase = true)) {
                                userAgent = line.substringAfter(':').trim()
                            }
                        }
                        received += userAgent
                        val response = "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        socket.getOutputStream().write(response.toByteArray(Charsets.UTF_8))
                        socket.getOutputStream().flush()
                    }
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val port = server.localPort
            val baseUrl = "http://127.0.0.1:$port/"
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
            )
            val defaultSource = BookSource(
                id = "http://127.0.0.1:$port/default",
                name = "default UA",
                baseUrl = baseUrl,
            )
            val disabledSource = defaultSource.copy(
                id = "http://127.0.0.1:$port/disabled",
                header = """{"User-Agent":"null"}""",
            )
            val defaultRequest = assertIs<EngineResult.Success<SourceHttpRequest>>(
                SourceRequestFactory.create(defaultSource, baseUrl),
            ).value
            val disabledRequest = assertIs<EngineResult.Success<SourceHttpRequest>>(
                SourceRequestFactory.create(disabledSource, baseUrl),
            ).value

            assertIs<EngineResult.Success<SourceHttpResponse>>(transport.execute(defaultRequest))
            assertIs<EngineResult.Success<SourceHttpResponse>>(transport.execute(disabledRequest))
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "User-Agent fixture server did not finish")
            serverFailure.get()?.let { throw AssertionError("User-Agent fixture failed", it) }
            assertEquals(SourceRequestFactory.LEGADO_DEFAULT_USER_AGENT, received.first())
            // OkHttp's BridgeInterceptor may add its own fallback User-Agent after
            // our source-level "null" opt-out; the pinned Legado UA and literal
            // "null" must not be sent in that case.
            assertTrue(received.last() != SourceRequestFactory.LEGADO_DEFAULT_USER_AGENT)
            assertTrue(received.last() != "null")
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun observerReportsEveryActualHttpRetryAttempt() = runBlocking {
        val server = ServerSocket(0, 2, java.net.InetAddress.getLoopbackAddress())
        server.soTimeout = 5_000
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                repeat(2) { index ->
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = java.io.BufferedReader(
                            java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                        )
                        reader.readLine()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val response = if (index == 0) {
                            "HTTP/1.1 503 Service Unavailable\r\nContent-Length: 4\r\nConnection: close\r\n\r\nbusy"
                        } else {
                            "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        }
                        socket.getOutputStream().write(response.toByteArray(Charsets.UTF_8))
                        socket.getOutputStream().flush()
                    }
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        val attempts = java.util.Collections.synchronizedList(
            mutableListOf<Triple<Int, Int?, Long>>(),
        )
        try {
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
                attemptObserver = { _, number, elapsed, status, _ ->
                    attempts += Triple(number, status, elapsed)
                },
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "retry-observer-fixture",
                    url = "http://127.0.0.1:${server.localPort}/search",
                    retryCount = 1,
                ),
            )
            assertEquals(200, assertIs<EngineResult.Success<SourceHttpResponse>>(result).value.statusCode)
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "retry fixture server did not finish")
            serverFailure.get()?.let { throw AssertionError("retry fixture failed", it) }
            assertEquals(listOf(1, 2), attempts.map { it.first })
            assertEquals(listOf(503, 200), attempts.map { it.second })
            assertTrue(attempts.all { it.third >= 0L })
            assertTrue(attempts.all { it.third >= 0L })
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun legadoDnsIpOverrideResolvesInitialRequestAndRedirectsToLiteralHost(): Unit = runBlocking {
        val loopback = java.net.InetAddress.getByName("127.0.0.1")
        val server = ServerSocket(0, 2, loopback)
        server.soTimeout = 5_000
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                repeat(2) { index ->
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = java.io.BufferedReader(java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                        reader.readLine()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val response = if (index == 0) {
                            "HTTP/1.1 302 Found\r\nLocation: http://127.0.0.1:${server.localPort}/final\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                        } else {
                            "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        }
                        socket.getOutputStream().write(response.toByteArray(Charsets.UTF_8))
                        socket.getOutputStream().flush()
                    }
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }
        try {
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "dns-override-fixture",
                    url = "http://source.fixture.test:${server.localPort}/start",
                    dnsIp = "127.0.0.1",
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(200, response.statusCode)
            assertTrue(response.finalUrl.endsWith("/final"))
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "DNS override fixture server did not finish")
            serverFailure.get()?.let { throw AssertionError("DNS override fixture failed", it) }
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun redirectObserverCapturesIntermediateLocationBeforeFollowUp() = runBlocking {
        val server = ServerSocket(0, 2, java.net.InetAddress.getLoopbackAddress())
        server.soTimeout = 5_000
        val serverFailure = AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                repeat(2) { index ->
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = java.io.BufferedReader(
                            java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                        )
                        reader.readLine()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val response = if (index == 0) {
                            "HTTP/1.1 302 Found\r\nLocation: /final\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                        } else {
                            "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        }
                        socket.getOutputStream().write(response.toByteArray(Charsets.UTF_8))
                        socket.getOutputStream().flush()
                    }
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        val redirects = java.util.Collections.synchronizedList(
            mutableListOf<String>(),
        )
        try {
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
                redirectObserver = { request, fromUrl, status, location ->
                    redirects += "${request.sourceId}|${request.method}|$status|$fromUrl|$location"
                },
            )
            val result = transport.execute(
                SourceHttpRequest(
                    sourceId = "redirect-trace-fixture",
                    url = "http://127.0.0.1:${server.localPort}/start",
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(200, response.statusCode)
            assertTrue(response.finalUrl.endsWith("/final"))
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "redirect trace fixture server did not finish")
            serverFailure.get()?.let { throw AssertionError("redirect trace fixture failed", it) }
            assertEquals(
                listOf("redirect-trace-fixture|GET|302|http://127.0.0.1:${server.localPort}/start|/final"),
                redirects,
            )
        } finally {
            server.close()
            serverThread.join(1_000)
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
    fun clientRoutesRequestsThroughConfiguredProxyWithoutChangingDestinationHeaders() {
        val transport = OkHttpSourceRequestClient()
        val http = transport.clientFor(
            SourceHttpRequest(
                sourceId = "http-proxy-fixture",
                url = "http://reader.example/search",
                proxyConfig = parseProxyConfig("http://proxy.example:8080"),
            ),
        )
        assertEquals(java.net.Proxy.Type.HTTP, http.proxy?.type())

        val socks4 = transport.clientFor(
            SourceHttpRequest(
                sourceId = "socks4-proxy-fixture",
                url = "http://reader.example/search",
                proxyConfig = parseProxyConfig("socks4://proxy.example:1080"),
            ),
        )
        assertEquals(java.net.Proxy.NO_PROXY, socks4.proxy)
        assertTrue(socks4.socketFactory is Socks4SocketFactory)

        val socks5Auth = transport.clientFor(
            SourceHttpRequest(
                sourceId = "socks5-auth-proxy-fixture",
                url = "http://reader.example/search",
                proxyConfig = parseProxyConfig("socks5://reader:secret@proxy.example:1080"),
            ),
        )
        assertEquals(java.net.Proxy.NO_PROXY, socks5Auth.proxy)
        assertTrue(socks5Auth.socketFactory is Socks5SocketFactory)

        val socks5NoAuth = transport.clientFor(
            SourceHttpRequest(
                sourceId = "socks5-no-auth-proxy-fixture",
                url = "http://reader.example/search",
                proxyConfig = parseProxyConfig("socks5://proxy.example:1080"),
            ),
        )
        assertEquals(java.net.Proxy.NO_PROXY, socks5NoAuth.proxy)
        assertTrue(socks5NoAuth.socketFactory is Socks5SocketFactory)
    }

    @Test
    fun proxyClientCacheUsesFullCredentialsRatherThanHashCodeOnly() {
        val transport = OkHttpSourceRequestClient()
        val firstConfig = parseProxyConfig("socks5://Aa:pass@proxy.example:1080")
        val secondConfig = parseProxyConfig("socks5://BB:pass@proxy.example:1080")

        // Java/Kotlin String hashing gives "Aa" and "BB" the same hash. The
        // complete proxy data classes therefore collide under the old cache key.
        assertEquals(firstConfig.hashCode(), secondConfig.hashCode())

        val first = transport.clientFor(
            SourceHttpRequest(
                sourceId = "same-source",
                url = "http://reader.example/search",
                proxyConfig = firstConfig,
            ),
        )
        val second = transport.clientFor(
            SourceHttpRequest(
                sourceId = "same-source",
                url = "http://reader.example/search",
                proxyConfig = secondConfig,
            ),
        )

        assertTrue(first !== second, "Different proxy credentials must not share a cached client")
        assertTrue(
            first.socketFactory !== second.socketFactory,
            "Authenticated SOCKS5 socket factories must remain bound to their own credentials",
        )
    }

    @Test
    fun defaultTimeoutsBoundConnectReadAndWholeCall() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(sourceId = "default-timeout-fixture", url = "https://reader.example/"),
        )
        assertEquals(20_000, client.connectTimeoutMillis)
        assertEquals(45_000, client.readTimeoutMillis)
        assertEquals(30_000, client.writeTimeoutMillis)
        assertEquals(60_000, client.callTimeoutMillis)
        // Match the pinned Legado connection fallback order and retry policy.
        assertEquals(
            listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS, ConnectionSpec.CLEARTEXT),
            client.connectionSpecs,
        )
        assertTrue(client.retryOnConnectionFailure)
        // SafeRedirectInterceptor permits HTTP -> HTTPS upgrades while blocking HTTPS -> HTTP.
        assertTrue(client.followSslRedirects)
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

        assertEquals(timeoutMillis.toInt(), client.connectTimeoutMillis)
        assertEquals(timeoutMillis.toInt(), client.readTimeoutMillis)
        assertEquals(timeoutMillis.toInt(), client.writeTimeoutMillis)
        assertEquals(timeoutMillis.toInt(), client.callTimeoutMillis)
    }


    @Test
    fun independentReadAndCallTimeoutOverridesDoNotChangeConnectOrWriteTimeout() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "split-timeout-fixture",
                url = "https://reader.example/",
                readTimeoutMillis = 4_000,
                callTimeoutMillis = 2_000,
            ),
        )
        assertEquals(20_000, client.connectTimeoutMillis)
        assertEquals(4_000, client.readTimeoutMillis)
        assertEquals(30_000, client.writeTimeoutMillis)
        assertEquals(2_000, client.callTimeoutMillis)
    }

    @Test
    fun retriesOnlyTransientResponsesForIdempotentReadMethods() {
        listOf(408, 425, 429, 500, 502, 503, 504, 520, 521, 522, 524).forEach { status ->
            assertTrue(shouldRetryHttpResponse("GET", status), "GET $status should be retryable")
            assertTrue(shouldRetryHttpResponse("HEAD", status), "HEAD $status should be retryable")
        }
        listOf(400, 401, 403, 404, 501, 523).forEach { status ->
            assertTrue(!shouldRetryHttpResponse("GET", status), "GET $status must not be retried")
        }
        assertTrue(!shouldRetryHttpResponse("POST", 503))
        assertTrue(!shouldRetryHttpResponse("PUT", 502))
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
        assertTrue(!shouldRetryIOException("GET", java.net.ProtocolException("malformed HTTP response")))
        assertTrue(shouldRetryIOException("GET", java.net.UnknownHostException("temporary DNS failure")))
        assertTrue(!shouldRetryIOException("GET", javax.net.ssl.SSLHandshakeException("certificate verify failed")))
        assertTrue(!shouldRetryIOException("POST", java.net.SocketTimeoutException("write timed out")))
    }

    @Test
    fun savedLoginHeadersAllowSameRegistrableDomainIncludingSubdomains() {
        val request = Request.Builder().url("https://cdn.reader.example.com/book").build()
        val context = SourceLoginHeaderContext(
            sourceBaseUrl = "https://reader.example.com/",
            automaticHeaders = mapOf("Authorization" to "Bearer saved"),
            explicitHeaders = emptyMap(),
        )

        val scoped = applySourceLoginHeaders(request, context)
        assertEquals("Bearer saved", scoped.header("Authorization"))
        assertTrue(isSameRegistrableDomain("https://reader.example.com/", request.url))
    }

    @Test
    fun savedLoginHeadersAreRemovedForDeceptiveAndUnrelatedDomains() {
        val context = SourceLoginHeaderContext(
            sourceBaseUrl = "https://reader.example.com/",
            automaticHeaders = mapOf("Authorization" to "Bearer saved", "Cookie" to "sid=secret"),
            explicitHeaders = emptyMap(),
        )
        listOf(
            "https://reader-example.com/",
            "https://reader.example.com.evil.test/",
            "https://attacker.test/",
        ).forEach { target ->
            val scoped = applySourceLoginHeaders(Request.Builder().url(target).build(), context)
            assertEquals(null, scoped.header("Authorization"), target)
            assertEquals(null, scoped.header("Cookie"), target)
        }
    }

    @Test
    fun publicSuffixAndIdnRegistrableDomainsAreComparedByThePsl() {
        assertTrue(
            isSameRegistrableDomain(
                "https://reader.example.co.uk/",
                "https://cdn.example.co.uk/".toHttpUrl(),
            ),
        )
        assertTrue(
            isSameRegistrableDomain(
                "https://bücher.de/",
                "https://shop.xn--bcher-kva.de/".toHttpUrl(),
            ),
        )
        assertTrue(
            !isSameRegistrableDomain(
                "https://reader.example.co.uk/",
                "https://other.co.uk/".toHttpUrl(),
            ),
        )
    }

    @Test
    fun invalidPublicSuffixAndIpOriginsFailClosed() {
        val ipTarget = "https://127.0.0.1/".toHttpUrl()
        val publicSuffix = "https://com/".toHttpUrl()
        assertTrue(!isSameRegistrableDomain("https://127.0.0.1/", ipTarget))
        assertTrue(!isSameRegistrableDomain("not a URL", ipTarget))
        assertTrue(!isSameRegistrableDomain("https://com/", publicSuffix))
        assertTrue(!isSameRegistrableDomain(null, "https://reader.example.com/".toHttpUrl()))
        assertTrue(isSameRegistrableDomain("https://reader.example.com./", "https://reader.example.com/".toHttpUrl()))
    }

    @Test
    fun crossSiteRedirectHopDropsCredentialHeadersButRetainsNonCredentialHeaders() {
        val context = SourceLoginHeaderContext(
            sourceBaseUrl = "https://reader.example.com/",
            automaticHeaders = mapOf(
                "Authorization" to "Bearer saved",
                "Cookie" to "sid=saved",
                "X-Session" to "saved-session",
            ),
            explicitHeaders = mapOf(
                "Authorization" to "Basic explicitly-configured",
                "Accept" to "text/html",
            ),
            initialRequestUrl = "https://reader.example.com/start".toHttpUrl(),
        )
        val firstHop = applySourceLoginHeaders(
            Request.Builder().url("https://reader.example.com/start").header("Accept", "text/html").build(),
            context,
        )
        assertEquals("Bearer saved", firstHop.header("Authorization"))
        assertEquals("sid=saved", firstHop.header("Cookie"))
        assertEquals("saved-session", firstHop.header("X-Session"))

        // SafeRedirectInterceptor applies the same tag to each OkHttp network exchange.
        val redirected = applySourceLoginHeaders(
            firstHop.newBuilder().url("https://third-party.test/landing").build(),
            context,
        )
        assertEquals(null, redirected.header("Authorization"))
        assertEquals(null, redirected.header("Cookie"))
        assertEquals(null, redirected.header("X-Session"))
        assertEquals("text/html", redirected.header("Accept"))
    }


    @Test
    fun explicitCredentialHeadersWithoutSavedLoginAreRestrictedToOriginalOrigin() {
        val originalUrl = "https://reader.example.com/start".toHttpUrl()
        val context = SourceLoginHeaderContext(
            sourceBaseUrl = "https://reader.example.com/",
            automaticHeaders = emptyMap(),
            explicitHeaders = mapOf(
                "Authorization" to "Bearer explicit",
                "Cookie" to "sid=explicit",
                "X-API-Key" to "key-secret",
                "Accept" to "text/html",
            ),
            initialRequestUrl = originalUrl,
        )
        val original = Request.Builder()
            .url(originalUrl)
            .header("Authorization", "Bearer explicit")
            .header("Cookie", "sid=explicit")
            .header("X-API-Key", "key-secret")
            .header("Accept", "text/html")
            .build()
        val sameOrigin = applySourceLoginHeaders(original, context)
        assertEquals("Bearer explicit", sameOrigin.header("Authorization"))
        assertEquals("sid=explicit", sameOrigin.header("Cookie"))
        assertEquals("key-secret", sameOrigin.header("X-API-Key"))

        val crossOrigin = applySourceLoginHeaders(
            original.newBuilder().url("https://attacker.test/landing").build(),
            context,
        )
        assertEquals(null, crossOrigin.header("Authorization"))
        assertEquals(null, crossOrigin.header("Cookie"))
        assertEquals(null, crossOrigin.header("X-API-Key"))
        assertEquals("text/html", crossOrigin.header("Accept"))
    }

    @Test
    fun capturesOkHttpRawResponsePriorRedirectAndFinalRequestMetadata() = runBlocking {
        val server = ServerSocket(0, 2, java.net.InetAddress.getLoopbackAddress())
        server.soTimeout = 5_000
        val port = server.localPort
        val requests = java.util.Collections.synchronizedList(mutableListOf<String>())
        val serverThread = Thread {
            try {
                repeat(2) { index ->
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = java.io.BufferedReader(
                            java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                        )
                        requests += reader.readLine().orEmpty()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val response = if (index == 0) {
                            "HTTP/1.1 302 Found\\r\\nLocation: /final\\r\\nContent-Length: 0\\r\\nConnection: close\\r\\n\\r\\n"
                        } else {
                            "HTTP/1.1 200 OK\\r\\nContent-Type: text/plain\\r\\nContent-Length: 2\\r\\nConnection: close\\r\\n\\r\\nok"
                        }
                        socket.getOutputStream().write(response.toByteArray(Charsets.US_ASCII))
                        socket.getOutputStream().flush()
                    }
                }
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val result = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
            ).execute(
                SourceHttpRequest(
                    sourceId = "raw-response-redirect-fixture",
                    url = "http://127.0.0.1:$port/start",
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            val raw = response.rawResponse ?: error("OkHttp raw response metadata was not captured")
            assertEquals(200, raw.code)
            assertEquals("HTTP_1_1", raw.protocol)
            assertEquals("http://127.0.0.1:$port/final", raw.requestUrl)
            assertEquals("GET", raw.requestMethod)
            assertTrue(raw.sentRequestAtMillis > 0L)
            assertTrue(raw.receivedResponseAtMillis >= raw.sentRequestAtMillis)
            assertEquals(302, raw.priorResponse?.code)
            assertEquals("Found", raw.priorResponse?.message)
            assertEquals("http://127.0.0.1:$port/start", raw.priorResponse?.requestUrl)
            assertEquals(listOf("GET /start HTTP/1.1", "GET /final HTTP/1.1"), requests.toList())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun automaticLoginHeaderContextSurvivesRedirectRequestRebuilding() {
        val context = SourceLoginHeaderContext(
            sourceBaseUrl = "https://reader.example.com/",
            automaticHeaders = mapOf("Authorization" to "Bearer saved"),
            explicitHeaders = emptyMap(),
        )
        val original = Request.Builder()
            .url("https://reader.example.com/start")
            .tag(SourceLoginHeaderContext::class.java, context)
            .build()

        val followUp = original.newBuilder()
            .url("https://cdn.reader.example.com/next")
            .build()

        assertEquals(context, followUp.tag(SourceLoginHeaderContext::class.java))
        assertEquals(
            "Bearer saved",
            applySourceLoginHeaders(
                followUp,
                followUp.tag(SourceLoginHeaderContext::class.java),
            ).header("Authorization"),
        )
    }


    @Test
    fun actualCrossRegistrableDomainRedirectDoesNotForwardAutomaticLoginHeaders() {
        val server = java.net.ServerSocket(0, 2, java.net.InetAddress.getLoopbackAddress())
        server.soTimeout = 5_000
        val port = server.localPort
        val receivedHeaders = java.util.Collections.synchronizedList(mutableListOf<Map<String, String>>())
        val serverFailure = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)
        val serverThread = Thread {
            try {
                repeat(2) { index ->
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = java.io.BufferedReader(
                            java.io.InputStreamReader(socket.getInputStream(), Charsets.UTF_8),
                        )
                        reader.readLine() // request line
                        val headers = linkedMapOf<String, String>()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            val separator = line.indexOf(':')
                            if (separator > 0) {
                                headers[line.substring(0, separator).lowercase()] =
                                    line.substring(separator + 1).trim()
                            }
                        }
                        receivedHeaders += headers
                        val response = if (index == 0) {
                            "HTTP/1.1 302 Found\r\n" +
                                "Location: http://attacker.test:$port/landing\r\n" +
                                "Content-Length: 0\r\nConnection: close\r\n\r\n"
                        } else {
                            "HTTP/1.1 200 OK\r\n" +
                                "Content-Length: 2\r\nConnection: close\r\n\r\nok"
                        }
                        socket.getOutputStream().write(response.toByteArray(Charsets.UTF_8))
                        socket.getOutputStream().flush()
                    }
                }
            } catch (failure: Throwable) {
                serverFailure.set(failure)
            } finally {
                server.close()
            }
        }.apply { isDaemon = true; start() }

        try {
            val client = okhttp3.OkHttpClient.Builder()
                .dns { java.util.List.of(java.net.InetAddress.getLoopbackAddress()) }
                .followRedirects(true)
                .addNetworkInterceptor(SafeRedirectInterceptor)
                .callTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val context = SourceLoginHeaderContext(
                sourceBaseUrl = "http://reader.example.com:$port/",
                automaticHeaders = mapOf(
                    "Authorization" to "Bearer saved-secret",
                    "Cookie" to "sid=saved-secret",
                ),
                explicitHeaders = mapOf(
                    "Authorization" to "Basic explicit-secret",
                    "X-API-Key" to "explicit-api-key",
                ),
                initialRequestUrl = "http://reader.example.com:$port/start".toHttpUrl(),
            )
            val request = Request.Builder()
                .url("http://reader.example.com:$port/start")
                .header("Authorization", "Basic explicit-secret")
                .header("X-API-Key", "explicit-api-key")
                .tag(SourceLoginHeaderContext::class.java, context)
                .build()

            client.newCall(request).execute().use { response ->
                assertEquals(200, response.code)
                assertEquals("ok", response.body?.string())
            }
            serverThread.join(5_000)
            assertTrue(!serverThread.isAlive, "redirect fixture server did not finish")
            serverFailure.get()?.let { throw AssertionError("redirect fixture failed", it) }
            assertEquals(2, receivedHeaders.size)
            assertEquals("Bearer saved-secret", receivedHeaders[0]["authorization"])
            assertEquals("sid=saved-secret", receivedHeaders[0]["cookie"])
            assertEquals("explicit-api-key", receivedHeaders[0]["x-api-key"])
            assertEquals(null, receivedHeaders[1]["authorization"])
            assertEquals(null, receivedHeaders[1]["cookie"])
            assertEquals(null, receivedHeaders[1]["x-api-key"])
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

}
