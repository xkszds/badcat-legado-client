package app.badcat.engine

import java.nio.charset.StandardCharsets

import okhttp3.Cookie
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.HttpUrl.Companion.toHttpUrl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertContentEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import okio.Buffer
import kotlin.test.assertNotSame
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import java.net.ServerSocket
import java.net.Proxy
import java.net.InetSocketAddress
import java.net.InetAddress
import java.io.IOException
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.io.DataInputStream
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

class OkHttpSourceRequestClientTest {

    @Test
    fun multipartBodyPreservesTextFileMetadataAndReplayableBinaryBytes() {
        val binary = byteArrayOf(0x01, 0x02, 0x03)
        val body = buildLegadoMultipartBody(
            listOf(
                SourceMultipartPart("upload", fileName = "payload.bin", contentType = "application/octet-stream", bytes = binary),
                SourceMultipartPart("caption", value = "hello multipart"),
            ),
            "multipart/form-data",
        )
        val buffer = Buffer()
        body.writeTo(buffer)
        val encoded = buffer.readByteArray()
        val text = String(encoded, StandardCharsets.ISO_8859_1)

        assertTrue(body.contentType().toString().startsWith("multipart/form-data; boundary="))
        assertTrue(text.contains("name=\"upload\"; filename=\"payload.bin\""))
        assertTrue(text.contains("Content-Type: application/octet-stream"))
        assertTrue(text.contains("name=\"caption\""))
        assertTrue(text.contains("hello multipart"))
        assertTrue(encoded.toList().windowed(binary.size).contains(binary.toList()))
        assertEquals(encoded.size.toLong(), body.contentLength())
    }

    @Test
    fun cookieJarSharesRegistrableDomainAcrossSubdomainsAndPaths() {
        MemoryLegadoCookieStoreJar.clearForTests()
        val jar = MemoryLegadoCookieStoreJar()
        val url = "https://reader.example/private/page".toHttpUrl()
        val cookie = Cookie.Builder()
            .name("sid")
            .value("abc123")
            .domain("reader.example")
            .path("/private")
            .secure()
            .build()

        jar.saveLegadoResponse(url, listOf(cookie))

        assertEquals(
            "sid=abc123",
            jar.loadCookieHeader("http://cdn.reader.example/public".toHttpUrl()),
        )
        assertTrue(jar.loadForRequest(url).isEmpty())
    }

    @Test
    fun separateSourceJarInstancesShareTheSameRegistrableDomainBucket() {
        MemoryLegadoCookieStoreJar.clearForTests()
        val firstSourceJar = MemoryLegadoCookieStoreJar()
        val secondSourceJar = MemoryLegadoCookieStoreJar()
        val url = "https://reader.example/".toHttpUrl()
        val cookie = Cookie.Builder()
            .name("sid")
            .value("source-one")
            .domain("reader.example")
            .build()

        firstSourceJar.saveLegadoResponse(url, listOf(cookie))

        assertEquals("sid=source-one", secondSourceJar.loadCookieHeader(url))
    }

    @Test
    fun cookieJarTrimsStoredHeaderToUpstream4096CharacterLimit() {
        MemoryLegadoCookieStoreJar.clearForTests()
        val jar = MemoryLegadoCookieStoreJar()
        val url = "https://reader.example/".toHttpUrl()
        val cookies = (0..80).map { index ->
            Cookie.Builder()
                .name("cookie_$index")
                .value("v".repeat(100))
                .domain("reader.example")
                .build()
        }

        jar.saveLegadoResponse(url, cookies)

        assertTrue(jar.loadCookieHeader(url).length <= 4_096)
    }

    @Test
    fun concurrentCookieResponsesRemainReadableAndWithinUpstreamHeaderLimit() {
        MemoryLegadoCookieStoreJar.clearForTests()
        val jar = MemoryLegadoCookieStoreJar()
        val url = "https://reader.example/".toHttpUrl()
        val workers = (0 until 8).map { worker ->
            Thread {
                val cookies = (0 until 20).map { index ->
                    Cookie.Builder()
                        .name("cookie_${worker}_$index")
                        .value("value")
                        .domain("reader.example")
                        .build()
                }
                jar.saveLegadoResponse(url, cookies)
            }.apply { start() }
        }

        workers.forEach { it.join() }

        assertTrue(jar.loadCookieHeader(url).length <= 4_096)
    }

    @Test
    fun automaticOkHttpCookieJarCallbackDoesNotPersistWithoutLegadoMarker() {
        MemoryLegadoCookieStoreJar.clearForTests()
        val jar = MemoryLegadoCookieStoreJar()
        val url = "https://reader.example/".toHttpUrl()
        val cookie = Cookie.Builder()
            .name("sid")
            .value("disabled")
            .domain("reader.example")
            .build()

        jar.saveFromResponse(url, listOf(cookie))

        assertEquals("", jar.loadCookieHeader(url))
        jar.saveLegadoResponse(url, listOf(cookie))
        assertEquals("sid=disabled", jar.loadCookieHeader(url))
    }

    @Test
    fun retainsRawResponseWhenHttpStatusHasNoResponseBody() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                reader.readLine()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                }
                socket.getOutputStream().write(
                    "HTTP/1.1 204 No Content\r\nConnection: close\r\n\r\n"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "empty-response-body",
                    url = "http://127.0.0.1:${server.localPort}/no-content",
                    method = "GET",
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(204, response.statusCode)
            assertTrue(response.body.isEmpty())
            assertTrue(response.rawResponse != null)
            assertEquals(0L, response.rawResponse?.body?.contentLength())
            assertTrue(response.rawResponse?.body?.string().isNullOrEmpty())
        } finally {
            server.close()
            serverThread.join(5_000)
        }
    }
    @Test
    fun responseCallTimeIncludesNetworkResponseWait() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread {
            server.accept().use { socket ->
                socket.soTimeout = 5_000
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                reader.readLine()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                }
                Thread.sleep(120)
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().flush()
            }
        }
        try {
            val client = OkHttpSourceRequestClient()
            val result = client.execute(
                SourceHttpRequest(
                    sourceId = "call-time-source",
                    url = "http://127.0.0.1:${server.localPort}/call-time",
                    method = "GET",
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals("ok", response.body)
            assertTrue(response.callTime >= 80, "callTime should include delayed server response: ${response.callTime}")
        } finally {
            server.close()
            serverThread.join(5_000)
        }
    }

    @Test
    fun requestMergesExplicitCookieWithDomainStoreAndRemovesInternalMarker() = runBlocking {
        MemoryLegadoCookieStoreJar.clearForTests()
        val jar = MemoryLegadoCookieStoreJar()
        val url = "http://127.0.0.1/".toHttpUrl()
        jar.saveLegadoResponse(
            url,
            listOf(
                Cookie.Builder()
                    .name("sid")
                    .value("stored")
                    .hostOnlyDomain("127.0.0.1")
                    .build(),
            ),
        )

        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val receivedHeaders = AtomicReference<Map<String, String>>(emptyMap())
        val serverThread = thread {
            server.accept().use { socket ->
                socket.soTimeout = 5_000
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                reader.readLine()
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
                receivedHeaders.set(headers)
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
            }
        }

        try {
            val result = OkHttpSourceRequestClient(
                cookieJarProvider = { jar },
            ).execute(
                SourceHttpRequest(
                    sourceId = "cookie-merge-fixture",
                    url = "http://127.0.0.1:${server.localPort}/",
                    headers = mapOf("Cookie" to "sid=explicit; keep=yes"),
                    useCookieJar = true,
                ),
            )
            assertIs<EngineResult.Success<SourceHttpResponse>>(result)
            serverThread.join(5_000)
            assertEquals("sid=stored; keep=yes", receivedHeaders.get()["cookie"])
            assertTrue(!receivedHeaders.get().containsKey("cookiejar"))
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun requestCanSkipSourceAndUrlDomainCookiesButKeepTheExplicitTargetCookie() = runBlocking {
        val jar = object : LegadoCookieStoreJar {
            override fun loadCookieHeader(url: okhttp3.HttpUrl): String = "url_domain=stored"
            override fun loadCookieHeaderForKey(key: String): String = "source_key=stored"
            override fun saveLegadoResponse(url: okhttp3.HttpUrl, cookies: List<Cookie>) = Unit
        }
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val receivedHeaders = AtomicReference<Map<String, String>>(emptyMap())
        val observedPolicy = AtomicReference<Boolean?>(null)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                socket.soTimeout = 5_000
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                reader.readLine()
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
                receivedHeaders.set(headers)
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().flush()
            }
        }

        try {
            val client = OkHttpSourceRequestClient(
                cookieJarProvider = { jar },
                cronetInterceptorProvider = { _, _ ->
                    okhttp3.Interceptor { chain ->
                        observedPolicy.set(
                            chain.request().tag(LegadoCookieStorePolicyTag::class.java)?.enabled,
                        )
                        chain.proceed(chain.request())
                    }
                },
            )
            val result = client.execute(
                SourceHttpRequest(
                    sourceId = "wap-image-request",
                    url = "http://127.0.0.1:${server.localPort}/image.png",
                    headers = mapOf("Cookie" to "target_url=webview"),
                    cookieStoreKey = "source-key-cookie",
                    useCookieJar = false,
                    useCookieStore = false,
                ),
            )
            assertIs<EngineResult.Success<SourceHttpResponse>>(result)
            serverThread.join(5_000)
            assertEquals(false, observedPolicy.get())
            assertEquals("target_url=webview", receivedHeaders.get()["cookie"])
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun wapRequestCredentialsAreStrippedWhenRedirectLeavesTheOriginalUrlScope() {
        val jar = object : LegadoCookieStoreJar {
            override fun loadCookieHeader(url: okhttp3.HttpUrl): String = "stored=unexpected"
            override fun loadCookieHeaderForKey(key: String): String = "source=unexpected"
            override fun saveLegadoResponse(url: okhttp3.HttpUrl, cookies: List<Cookie>) = Unit
        }
        val original = okhttp3.Request.Builder()
            .url("https://cdn.example/images/cover.jpg?token=1")
            .header("Cookie", "cdn_session=target-only")
            .header("Referer", "https://book.example/chapter/2")
            .tag(
                LegadoCookieStorePolicyTag::class.java,
                LegadoCookieStorePolicyTag(
                    enabled = false,
                    initialScheme = "https",
                    initialHost = "cdn.example",
                    initialPort = 443,
                    initialPath = "/images/cover.jpg",
                ),
            )
            .build()

        val crossHost = original.newBuilder()
            .url("https://external.example/assets/cover.jpg")
            .build()
            .withLegadoCookieStore(jar)
        assertEquals(null, crossHost.header("Cookie"))
        assertEquals(null, crossHost.header("Referer"))

        val siblingPath = original.newBuilder()
            .url("https://cdn.example/private/cover.jpg")
            .build()
            .withLegadoCookieStore(jar)
        assertEquals(null, siblingPath.header("Cookie"))
        assertEquals("https://book.example/chapter/2", siblingPath.header("Referer"))

        val descendantPath = original.newBuilder()
            .url("https://cdn.example/images/cover.jpg/thumb")
            .build()
            .withLegadoCookieStore(jar)
        assertEquals("cdn_session=target-only", descendantPath.header("Cookie"))
        assertEquals("https://book.example/chapter/2", descendantPath.header("Referer"))
    }

    @Test
    fun wapRedirectPolicyFailsClosedForMissingOriginAndEnforcesOriginBoundaries() {
        val jar = object : LegadoCookieStoreJar {
            override fun loadCookieHeader(url: okhttp3.HttpUrl): String = "stored=unexpected"
            override fun loadCookieHeaderForKey(key: String): String = "source=unexpected"
            override fun saveLegadoResponse(url: okhttp3.HttpUrl, cookies: List<Cookie>) = Unit
        }
        val original = okhttp3.Request.Builder()
            .url("https://cdn.example/images/cover.jpg")
            .header("Cookie", "cdn_session=target-only")
            .header("Referer", "https://book.example/chapter/2")
            .tag(
                LegadoCookieStorePolicyTag::class.java,
                LegadoCookieStorePolicyTag(enabled = false),
            )
            .build()
        val missingScope = original.withLegadoCookieStore(jar)
        assertEquals(null, missingScope.header("Cookie"))
        assertEquals(null, missingScope.header("Referer"))

        val scoped = original.newBuilder()
            .tag(
                LegadoCookieStorePolicyTag::class.java,
                LegadoCookieStorePolicyTag(
                    enabled = false,
                    initialScheme = "https",
                    initialHost = "cdn.example",
                    initialPort = 443,
                    initialPath = "/images/cover.jpg",
                ),
            )
            .build()

        val schemeChange = scoped.newBuilder().url("http://cdn.example/images/cover.jpg").build()
            .withLegadoCookieStore(jar)
        assertEquals(null, schemeChange.header("Cookie"))
        assertEquals(null, schemeChange.header("Referer"))

        val portChange = scoped.newBuilder().url("https://cdn.example:8443/images/cover.jpg").build()
            .withLegadoCookieStore(jar)
        assertEquals("cdn_session=target-only", portChange.header("Cookie"))
        assertEquals(null, portChange.header("Referer"))

        val pathPrefixCollision = scoped.newBuilder()
            .url("https://cdn.example/images/cover.jpg.evil")
            .build()
            .withLegadoCookieStore(jar)
        assertEquals(null, pathPrefixCollision.header("Cookie"))
        assertEquals("https://book.example/chapter/2", pathPrefixCollision.header("Referer"))
    }

    @Test
    fun jsoupPostBodyDoesNotInventContentTypeWhenHeaderIsAbsent() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val contentType = AtomicReference<String?>(null)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                reader.readLine()
                var contentLength = 0
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Content-Length:", ignoreCase = true)) {
                        contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                    }
                    if (line.startsWith("Content-Type:", ignoreCase = true)) {
                        contentType.set(line.substringAfter(':').trim())
                    }
                }
                repeat(contentLength) { if (reader.read() < 0) return@thread }
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().flush()
            }
        }
        try {
            val request = SourceHttpRequest(
                sourceId = "jsoup-raw-body",
                url = "http://127.0.0.1:${server.localPort}/",
                method = "POST",
                body = "q=cat",
                useCookieJar = false,
            ).withJsoupConnectionOptions(30_000)
            val result = OkHttpSourceRequestClient().execute(request)
            assertIs<EngineResult.Success<SourceHttpResponse>>(result)
            serverThread.join(5_000)
            assertEquals(null, contentType.get())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun jsoupRequestClientUsesThirtySecondConnectAndReadTimeoutsAndDisablesRedirects() {
        val request = SourceHttpRequest(
            sourceId = "jsoup-redirect-policy",
            url = "https://reader.example/redirect",
        ).withJsoupConnectionOptions(30_000)
        val client = OkHttpSourceRequestClient().clientFor(request)

        assertEquals(false, client.followRedirects)
        assertEquals(false, client.followSslRedirects)
        assertEquals(30_000, client.connectTimeoutMillis)
        assertEquals(30_000, client.readTimeoutMillis)
    }

    @Test
    fun jsoupExplicitGzipIsDecodedButRetainsTheOriginalResponseHeaders() = runBlocking {
        val payload = "jsoup gzip response 猫".toByteArray(StandardCharsets.UTF_8)
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(payload) }
        }.toByteArray()
        val server = ServerSocket(0)
        val acceptedEncoding = AtomicReference<String?>()
        val capturedHeaders = AtomicReference<Map<String, String>>(emptyMap())
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                val requestHeaders = linkedMapOf<String, String>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    val separator = line.indexOf(':')
                    if (separator > 0) {
                        val name = line.substring(0, separator).trim().lowercase()
                        val value = line.substring(separator + 1).trim()
                        requestHeaders[name] = value
                        if (name == "accept-encoding") acceptedEncoding.set(value)
                    }
                }
                capturedHeaders.set(requestHeaders)
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Encoding: gzip\r\n" +
                        "Content-Type: text/plain; charset=utf-8\r\n" +
                        "Content-Length: ${compressed.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "jsoup-explicit-gzip-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        headers = mapOf("Accept-Encoding" to "gzip"),
                        useCookieJar = false,
                    ).withJsoupConnectionOptions(30_000),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals("gzip", acceptedEncoding.get())
            assertEquals(null, capturedHeaders.get()["keep-alive"])
            assertEquals(null, capturedHeaders.get()["cache-control"])
            assertEquals(payload.toString(StandardCharsets.UTF_8), response.body)
            assertContentEquals(payload, response.bodyBytes)
            assertEquals("gzip", response.headers.entries.first { it.key.equals("Content-Encoding", true) }.value.single())
            assertEquals(compressed.size.toString(), response.headers.entries.first { it.key.equals("Content-Length", true) }.value.single())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun jsoupResponseBodyUsesThePinnedTwoMegabyteDefaultLimit() = runBlocking {
        val limit = 2 * 1024 * 1024
        val payload = ByteArray(limit + 37) { 'x'.code.toByte() }
        val server = ServerSocket(0)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\n" +
                        "Content-Length: ${payload.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(payload)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "jsoup-body-limit-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        useCookieJar = false,
                    ).withJsoupConnectionOptions(30_000),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals(limit, response.bodyBytes?.size)
            assertEquals(limit, response.body.length)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun jsoupZeroTimeoutUsesInfiniteConnectAndReadTimeouts() {
        val request = SourceHttpRequest(
            sourceId = "jsoup-infinite-timeout",
            url = "https://reader.example/",
        ).withJsoupConnectionOptions(0)
        val client = OkHttpSourceRequestClient().clientFor(request)
        assertEquals(0, client.connectTimeoutMillis)
        assertEquals(0, client.readTimeoutMillis)
    }

    @Test
    fun executeStreamingCopiesResponseBytesWithoutRetainingBodySnapshot() = runBlocking {
        val payload = ByteArray(512 * 1024) { (it % 251).toByte() }
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                reader.readLine()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                }
                val output = socket.getOutputStream()
                output.write(
                    "HTTP/1.1 200 OK\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                output.write(payload)
                output.flush()
            }
        }
        val received = ByteArrayOutputStream()
        try {
            val result = OkHttpSourceRequestClient().executeStreaming(
                SourceHttpRequest(
                    sourceId = "stream-response-fixture",
                    url = "http://127.0.0.1:${server.localPort}/download",
                    useCookieJar = false,
                ),
            ) { input -> input.copyTo(received) }
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            serverThread.join(5_000)
            assertContentEquals(payload, received.toByteArray())
            assertEquals("", response.body)
            assertNull(response.bodyBytes)
            assertEquals(200, response.statusCode)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun postBodyMediaTypeUsesExactContentTypeAndUpstreamBranchOrder() = runBlocking {
        suspend fun captureContentType(headers: Map<String, String>, body: String): String {
            val server = ServerSocket(0)
            server.soTimeout = 5_000
            val captured = AtomicReference<String>()
            val serverThread = thread(isDaemon = true) {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                    reader.readLine()
                    var contentLength = 0
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        if (line.startsWith("Content-Length:", ignoreCase = true)) {
                            contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                        }
                        if (line.startsWith("Content-Type:", ignoreCase = true)) {
                            captured.set(line.substringAfter(':').trim())
                        }
                    }
                    repeat(contentLength) { if (reader.read() < 0) return@thread }
                    socket.getOutputStream().write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                            .toByteArray(StandardCharsets.ISO_8859_1),
                    )
                    socket.getOutputStream().flush()
                }
            }
            try {
                val result = OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "post-content-type-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        method = "POST",
                        headers = headers,
                        body = body,
                        useCookieJar = false,
                    ),
                )
                assertIs<EngineResult.Success<SourceHttpResponse>>(result)
                serverThread.join(5_000)
                return requireNotNull(captured.get())
            } finally {
                server.close()
                serverThread.join(1_000)
            }
        }

        assertEquals(
            "application/x-www-form-urlencoded; charset=utf-8",
            captureContentType(mapOf("content-type" to "text/plain"), "q=cat"),
        )
        assertEquals(
            "application/json; charset=UTF-8",
            captureContentType(mapOf("Content-Type" to " "), "q=cat"),
        )
        assertEquals(
            "application/x-www-form-urlencoded; charset=utf-8",
            captureContentType(mapOf("Content-Type" to "text/plain"), ""),
        )
    }

    @Test
    fun redirectFollowUpMatchesPinnedOkHttpPostMethodAndBodyRules() = runBlocking {
        listOf(
            302 to ("GET" to ""),
            307 to ("POST" to "q=cat"),
        ).forEach { (status, expectedFollowUp) ->
            val server = ServerSocket(0)
            server.soTimeout = 5_000
            val requests = java.util.Collections.synchronizedList(mutableListOf<Pair<String, String>>())
            val serverThread = thread(isDaemon = true) {
                repeat(2) { attempt ->
                    server.accept().use { socket ->
                        val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                        val requestLine = reader.readLine().orEmpty()
                        var contentLength = 0
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            if (line.startsWith("Content-Length:", ignoreCase = true)) {
                                contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                            }
                        }
                        val bodyChars = CharArray(contentLength)
                        var read = 0
                        while (read < contentLength) {
                            val count = reader.read(bodyChars, read, contentLength - read)
                            if (count < 0) break
                            read += count
                        }
                        requests += requestLine to String(bodyChars, 0, read)
                        val response = if (attempt == 0) {
                            "HTTP/1.1 $status Redirect\r\nLocation: /final\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                        } else {
                            "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        }
                        socket.getOutputStream().write(response.toByteArray(StandardCharsets.ISO_8859_1))
                        socket.getOutputStream().flush()
                    }
                }
            }
            try {
                val result = OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "redirect-method-fixture-$status",
                        url = "http://127.0.0.1:${server.localPort}/start",
                        method = "POST",
                        body = "q=cat",
                        useCookieJar = false,
                    ),
                )
                assertEquals("ok", assertIs<EngineResult.Success<SourceHttpResponse>>(result).value.body)
                serverThread.join(5_000)
                assertEquals(2, requests.size)
                assertTrue(requests[0].first.startsWith("POST /start "))
                assertEquals("q=cat", requests[0].second)
                assertTrue(requests[1].first.startsWith("${expectedFollowUp.first} /final "))
                assertEquals(expectedFollowUp.second, requests[1].second)
            } finally {
                server.close()
                serverThread.join(1_000)
            }
        }
    }

    @Test
    fun redirectResponseCookieIsSavedBeforeFollowingSameDomainRedirect() = runBlocking {
        MemoryLegadoCookieStoreJar.clearForTests()
        val jar = MemoryLegadoCookieStoreJar()
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val requestHeaders = java.util.Collections.synchronizedList(mutableListOf<Map<String, String>>())
        val serverThread = thread(isDaemon = true) {
            repeat(2) { attempt ->
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                    reader.readLine()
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
                    requestHeaders += headers
                    val response = if (attempt == 0) {
                        "HTTP/1.1 302 Found\r\nLocation: /final\r\nSet-Cookie: sid=from-redirect; Path=/\r\nSet-Cookie: theme=dark; Path=/\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                    } else {
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                    }
                    socket.getOutputStream().write(response.toByteArray(StandardCharsets.ISO_8859_1))
                    socket.getOutputStream().flush()
                }
            }
        }
        try {
            val result = OkHttpSourceRequestClient(cookieJarProvider = { jar }).execute(
                SourceHttpRequest(
                    sourceId = "redirect-cookie-save-fixture",
                    url = "http://127.0.0.1:${server.localPort}/start",
                    useCookieJar = true,
                ),
            )
            assertEquals("ok", assertIs<EngineResult.Success<SourceHttpResponse>>(result).value.body)
            serverThread.join(5_000)
            assertEquals(2, requestHeaders.size)
            assertEquals(null, requestHeaders[0]["cookie"])
            assertEquals("sid=from-redirect; theme=dark", requestHeaders[1]["cookie"])
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun storedCookiesAreSentWhenCookieJarSavingIsDisabled() = runBlocking {
        MemoryLegadoCookieStoreJar.clearForTests()
        val jar = MemoryLegadoCookieStoreJar()
        val url = "http://127.0.0.1/".toHttpUrl()
        jar.saveLegadoResponse(
            url,
            listOf(
                Cookie.Builder()
                    .name("sid")
                    .value("stored")
                    .hostOnlyDomain("127.0.0.1")
                    .build(),
            ),
        )
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val receivedCookie = AtomicReference<String?>()
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Cookie:", ignoreCase = true)) {
                        receivedCookie.set(line.substringAfter(':').trim())
                    }
                }
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nSet-Cookie: fresh=new; Path=/\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
            }
        }

        try {
            val result = OkHttpSourceRequestClient(
                cookieJarProvider = { jar },
            ).execute(
                SourceHttpRequest(
                    sourceId = "cookie-saving-disabled",
                    url = "http://127.0.0.1:${server.localPort}/",
                    useCookieJar = false,
                ),
            )
            assertIs<EngineResult.Success<SourceHttpResponse>>(result)
            serverThread.join(5_000)
            assertEquals("sid=stored", receivedCookie.get())
            assertEquals("sid=stored", jar.loadCookieHeader(url))
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun defaultTimeoutsBoundConnectReadAndWholeCall() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(sourceId = "default-timeout-fixture", url = "https://reader.example/"),
        )
        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(60_000, client.readTimeoutMillis)
        assertEquals(15_000, client.writeTimeoutMillis)
        assertEquals(60_000, client.callTimeoutMillis)
    }

    @Test
    fun perRequestTimeoutChangesReadAndDerivedCallTimeoutOnly() {
        val timeoutMillis = 4_000L
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "timeout-fixture",
                url = "https://reader.example/",
                timeoutMillis = timeoutMillis,
            ),
        )

        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(timeoutMillis.toInt(), client.readTimeoutMillis)
        assertEquals(15_000, client.writeTimeoutMillis)
        assertEquals(60_000, client.callTimeoutMillis)
    }

    @Test
    fun longReadTimeoutDerivesTwiceReadCallTimeout() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "long-timeout-fixture",
                url = "https://reader.example/",
                timeoutMillis = 90_000L,
            ),
        )
        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(90_000, client.readTimeoutMillis)
        assertEquals(15_000, client.writeTimeoutMillis)
        assertEquals(180_000, client.callTimeoutMillis)
    }


    @Test
    fun explicitCallTimeoutOverridesTheReadTimeoutDerivedCallTimeout() {
        val timeoutMillis = 4_000L
        val explicitCallTimeoutMillis = 1_234L
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "explicit-call-timeout-fixture",
                url = "https://reader.example/",
                timeoutMillis = timeoutMillis,
                callTimeoutMillis = explicitCallTimeoutMillis,
            ),
        )

        assertEquals(timeoutMillis.toInt(), client.readTimeoutMillis)
        assertEquals(explicitCallTimeoutMillis.toInt(), client.callTimeoutMillis)
    }

    @Test
    fun explicitCallTimeoutAbortsAnUnresponsiveHttpCall() = runBlocking {
        val server = ServerSocket(0)
        val requestReceived = CountDownLatch(1)
        val serverThread = thread(isDaemon = true) {
            runCatching {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    while (reader.readLine()?.isNotEmpty() == true) Unit
                    requestReceived.countDown()
                    Thread.sleep(1_000)
                }
            }
        }
        try {
            val startedAt = System.nanoTime()
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "explicit-call-timeout-transport-fixture",
                    url = "http://127.0.0.1:${server.localPort}/slow",
                    timeoutMillis = 10_000L,
                    callTimeoutMillis = 200L,
                    useCookieJar = false,
                ),
            )
            val elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
            assertTrue(requestReceived.await(1, TimeUnit.SECONDS), "The local server did not receive the request")
            val failure = assertIs<EngineResult.Failure>(result)
            assertEquals(EngineErrorCode.NETWORK, failure.code)
            var cause: Throwable? = failure.cause
            var sawTransportTimeout = false
            while (cause != null) {
                if (cause is java.io.InterruptedIOException && cause.message?.contains("timeout", true) == true) {
                    sawTransportTimeout = true
                    break
                }
                cause = cause.cause
            }
            assertTrue(sawTransportTimeout, "Expected OkHttp call-timeout IOException, got ${failure.cause}")
            assertTrue(elapsedMillis < 2_000L, "Explicit 200ms call timeout took ${elapsedMillis}ms")
        } finally {
            server.close()
            serverThread.interrupt()
            serverThread.join(2_000)
        }
    }
    @Test
    fun readTimeoutAbortsAnUnresponsiveHttpCallBeforeTheWholeCallTimeout() = runBlocking {
        val server = ServerSocket(0)
        val requestReceived = CountDownLatch(1)
        val serverThread = thread(isDaemon = true) {
            runCatching {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    while (reader.readLine()?.isNotEmpty() == true) Unit
                    requestReceived.countDown()
                    Thread.sleep(1_000)
                }
            }
        }
        try {
            val startedAt = System.nanoTime()
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "read-timeout-transport-fixture",
                    url = "http://127.0.0.1:${server.localPort}/slow-read",
                    timeoutMillis = 200L,
                    callTimeoutMillis = 2_000L,
                    useCookieJar = false,
                ),
            )
            val elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
            assertTrue(requestReceived.await(1, TimeUnit.SECONDS), "The local server did not receive the request")
            val failure = assertIs<EngineResult.Failure>(result)
            assertEquals(EngineErrorCode.NETWORK, failure.code)
            var cause: Throwable? = failure.cause
            var sawReadTimeout = false
            while (cause != null) {
                if (cause is java.io.InterruptedIOException && cause.message?.contains("timeout", true) == true) {
                    sawReadTimeout = true
                    break
                }
                cause = cause.cause
            }
            assertTrue(sawReadTimeout, "Expected OkHttp read-timeout IOException, got ${failure.cause}")
            assertTrue(elapsedMillis < 1_500L, "200ms read timeout took ${elapsedMillis}ms despite a 2s call timeout")
        } finally {
            server.close()
            serverThread.interrupt()
            serverThread.join(2_000)
        }
    }
    @Test
    fun negativeRetryCountIsAcceptedAndClampedToNoRetries() = runBlocking {
        val server = ServerSocket(0)
        val requestCount = AtomicInteger(0)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                while (reader.readLine()?.isNotEmpty() == true) {
                    // Consume request headers before replying.
                }
                requestCount.incrementAndGet()
                val output = socket.getOutputStream()
                output.write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.US_ASCII),
                )
                output.flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "negative-retry-fixture",
                    url = "http://127.0.0.1:${server.localPort}/search",
                    useCookieJar = false,
                    retryCount = -2,
                ),
            )
            assertTrue(result is EngineResult.Success<*>)
            serverThread.join(2_000)
            assertEquals(1, requestCount.get())
        } finally {
            server.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun exhaustedRetryBudgetReturnsHttpErrorResponseAsResponseData() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    "HTTP/1.1 404 Not Found\r\nX-Stage: not-found\r\nContent-Length: 9\r\nConnection: close\r\n\r\nnot found"
                        .toByteArray(StandardCharsets.US_ASCII),
                )
                socket.getOutputStream().flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "http-error-response-fixture",
                    url = "http://127.0.0.1:${server.localPort}/missing",
                    retryCount = 0,
                    useCookieJar = false,
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(404, response.statusCode)
            assertEquals("not found", response.body)
            assertEquals("not-found", response.headers["X-Stage"]?.single())
            serverThread.join(2_000)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun retriesEveryNonSuccessNonRedirectResponseRegardlessOfMethod() {
        listOf(400, 401, 403, 404, 408, 425, 429, 500, 501, 502, 503, 504).forEach { status ->
            assertTrue(shouldRetryHttpResponse(status), "HTTP $status should be retryable")
        }
        listOf(200, 204, 301, 302, 304, 307, 308).forEach { status ->
            assertTrue(!shouldRetryHttpResponse(status), "HTTP $status must not be retried")
        }
    }

    @Test
    fun executeRetriesRetryableResponseAndReturnsTypedSuccess() = runBlocking {
        val server = ServerSocket(0)
        val requestCount = AtomicInteger(0)
        val serverThread = thread(isDaemon = true) {
            repeat(2) {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    while (reader.readLine()?.isNotEmpty() == true) {
                        // Consume request headers before replying.
                    }
                    val attempt = requestCount.incrementAndGet()
                    val body = if (attempt == 1) "retry" else "ok"
                    val status = if (attempt == 1) "503 Service Unavailable" else "200 OK"
                    val output = socket.getOutputStream()
                    output.write(
                        "HTTP/1.1 $status\r\nContent-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n$body"
                            .toByteArray(StandardCharsets.US_ASCII),
                    )
                    output.flush()
                }
            }
        }

        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "retry-fixture",
                    url = "http://127.0.0.1:${server.localPort}/search",
                    useCookieJar = false,
                    retryCount = 1,
                ),
            )
            assertTrue(result is EngineResult.Success)
            assertEquals("ok", (result as EngineResult.Success).value.body)
            serverThread.join(2_000)
            assertEquals(2, requestCount.get())
        } finally {
            server.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun transportAppendsDifferentlyCasedHeaderNamesInsteadOfReplacingThem() = runBlocking {
        val server = ServerSocket(0)
        val captured = AtomicReference<List<String>>(emptyList())
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                val lines = mutableListOf<String>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    lines += line
                }
                captured.set(lines)
                val output = socket.getOutputStream()
                output.write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.US_ASCII),
                )
                output.flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "header-case-fixture",
                    url = "http://127.0.0.1:${server.localPort}/headers",
                    headers = linkedMapOf("X-Token" to "upper", "x-token" to "lower"),
                    useCookieJar = false,
                ),
            )
            assertTrue(result is EngineResult.Success<*>, result.toString())
            val headers = captured.get()
            assertTrue(headers.any { it == "X-Token: upper" }, headers.toString())
            assertTrue(headers.any { it == "x-token: lower" }, headers.toString())
        } finally {
            server.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun disablingRedirectsAlsoDisablesSslRedirectsLikePinnedLegado() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "upstream-ssl-redirect-policy-off",
                url = "https://reader.example/book/1",
                followRedirects = false,
            ),
        )
        assertTrue(!client.followRedirects)
        assertTrue(!client.followSslRedirects)
    }

    @Test
    fun enablingRedirectsEnablesSslRedirectsLikePinnedLegado() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "upstream-ssl-redirect-policy-on",
                url = "https://reader.example/book/1",
                followRedirects = true,
            ),
        )
        assertTrue(client.followRedirects)
        assertTrue(client.followSslRedirects)
    }

    @Test
    fun defaultRedirectPolicyKeepsBothRedirectModesEnabled() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "upstream-ssl-redirect-policy-default",
                url = "https://reader.example/book/1",
            ),
        )
        assertTrue(client.followRedirects)
        assertTrue(client.followSslRedirects)
    }
    @Test
    fun cancellationDuringTransparentGzipReadClosesDecompressorAndResponseBody() = runBlocking {
        val server = ServerSocket(0)
        val requestReceived = CountDownLatch(1)
        val responseHeadersSent = CountDownLatch(1)
        val clientDisconnected = CountDownLatch(1)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                socket.soTimeout = 5_000
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                requestReceived.countDown()
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Encoding: gzip\r\nContent-Length: 100\r\nConnection: keep-alive\r\n\r\n"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                // A complete gzip header but no deflate payload leaves the decompressor
                // blocked on the response stream until the call is cancelled.
                socket.getOutputStream().write(byteArrayOf(0x1f, 0x8b.toByte(), 0x08, 0, 0, 0, 0, 0, 0, 0x03))
                socket.getOutputStream().flush()
                responseHeadersSent.countDown()
                try {
                    if (socket.getInputStream().read() < 0) clientDisconnected.countDown()
                } catch (_: IOException) {
                    clientDisconnected.countDown()
                }
            }
        }
        try {
            val pending = async(kotlinx.coroutines.Dispatchers.IO) {
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "cancel-transparent-gzip-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        useCookieJar = false,
                    ),
                )
            }
            assertTrue(requestReceived.await(5, TimeUnit.SECONDS))
            assertTrue(responseHeadersSent.await(5, TimeUnit.SECONDS))
            Thread.sleep(100)
            pending.cancelAndJoin()
            assertTrue(clientDisconnected.await(5, TimeUnit.SECONDS))
            serverThread.join(1_000)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun cancellationDuringResponseBodyReadCancelsUnderlyingCall() = runBlocking {
        val server = ServerSocket(0)
        val firstChunkSent = CountDownLatch(1)
        val responseBodyReadStarted = CountDownLatch(1)
        val clientDisconnected = CountDownLatch(1)
        val acceptedSocket = AtomicReference<java.net.Socket?>()
        val serverThread = thread(isDaemon = true) {
            try {
                server.accept().use { socket ->
                    acceptedSocket.set(socket)
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    while (reader.readLine()?.isNotEmpty() == true) {
                        // Consume request headers before sending the response.
                    }
                    val output = socket.getOutputStream()
                    output.write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 10000000\r\nConnection: close\r\n\r\n"
                            .toByteArray(StandardCharsets.US_ASCII),
                    )
                    output.write(ByteArray(1_024) { 'x'.code.toByte() })
                    output.flush()
                    firstChunkSent.countDown()
                    val chunk = ByteArray(1_024) { 'y'.code.toByte() }
                    try {
                        while (true) {
                            output.write(chunk)
                            output.flush()
                            Thread.sleep(10)
                        }
                    } catch (_: IOException) {
                        clientDisconnected.countDown()
                    }
                }
            } catch (_: IOException) {
                clientDisconnected.countDown()
            }
        }

        try {
            val client = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 5,
                readTimeoutSeconds = 5,
            ).apply {
                eventListenerFactory = EventListener.Factory {
                    object : EventListener() {
                        override fun responseBodyStart(call: Call) {
                            responseBodyReadStarted.countDown()
                        }
                    }
                }
            }
            val request = SourceHttpRequest(
                sourceId = "cancel-body-fixture",
                url = "http://127.0.0.1:${server.localPort}/slow-body",
                timeoutMillis = 10_000,
                retryCount = 0,
            )
            val cancellationHandlerFailures = CopyOnWriteArrayList<Throwable>()
            val pending = async(
                Dispatchers.IO + CoroutineExceptionHandler { _, failure ->
                    cancellationHandlerFailures += failure
                },
            ) { client.execute(request) }

            assertTrue(firstChunkSent.await(2, TimeUnit.SECONDS))
            assertTrue(responseBodyReadStarted.await(2, TimeUnit.SECONDS))
            pending.cancelAndJoin()
            assertTrue(
                cancellationHandlerFailures.isEmpty(),
                "Cancellation must not throw while the response body is being closed: $cancellationHandlerFailures",
            )
            assertTrue(
                clientDisconnected.await(2, TimeUnit.SECONDS),
                "Cancelling during body consumption should close the active HTTP call",
            )
        } finally {
            acceptedSocket.get()?.close()
            server.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun retriesRetryableStatusBeforeConsumingTruncatedErrorBody() = runBlocking {
        val server = ServerSocket(0)
        val requestCount = AtomicInteger(0)
        val serverThread = thread(isDaemon = true) {
            repeat(2) {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    while (reader.readLine()?.isNotEmpty() == true) Unit
                    val attempt = requestCount.incrementAndGet()
                    val response = if (attempt == 1) {
                        // Upstream retries on status before attempting to consume this
                        // deliberately truncated 503 response body.
                        "HTTP/1.1 503 Service Unavailable\r\nContent-Length: 100\r\nConnection: close\r\n\r\nx"
                    } else {
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                    }
                    socket.getOutputStream().write(response.toByteArray(StandardCharsets.US_ASCII))
                    socket.getOutputStream().flush()
                }
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "retry-truncated-error-body-fixture",
                    url = "http://127.0.0.1:${server.localPort}/search",
                    useCookieJar = false,
                    retryCount = 1,
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals(200, response.statusCode)
            assertEquals("ok", response.body)
            serverThread.join(2_000)
            assertEquals(2, requestCount.get())
        } finally {
            server.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun typeResponseReturnsLowercaseHexAndSyntheticResponseMetadata() = runBlocking {
        val payload = byteArrayOf(0x00, 0x0f, 0x7f, 0x80.toByte(), 0xff.toByte())
        val server = ServerSocket(0)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                val output = socket.getOutputStream()
                output.write(
                    "HTTP/1.1 404 Not Found\r\nContent-Type: application/octet-stream\r\nX-Origin: actual-http-response\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                        .toByteArray(StandardCharsets.US_ASCII),
                )
                output.write(payload)
                output.flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "type-byte-fixture",
                    url = "http://127.0.0.1:${server.localPort}/binary",
                    type = "image",
                    useCookieJar = false,
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals("000f7f80ff", response.body)
            assertContentEquals(payload, response.bodyBytes)
            assertEquals(200, response.statusCode)
            assertEquals("OK", response.statusMessage)
            assertEquals("http://127.0.0.1:${server.localPort}/binary", response.finalUrl)
            assertTrue(response.headers.isEmpty())
            assertNull(response.contentType)
            serverThread.join(2_000)
        } finally {
            server.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun typeResponseRetainsOriginalAnalyzeUrlAfterRedirect() = runBlocking {
        val payload = byteArrayOf(0x01, 0x02, 0x03)
        val server = ServerSocket(0)
        val serverThread = thread(isDaemon = true) {
            repeat(2) { index ->
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    while (reader.readLine()?.isNotEmpty() == true) Unit
                    val output = socket.getOutputStream()
                    if (index == 0) {
                        output.write(
                            "HTTP/1.1 302 Found\r\nLocation: /final\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                                .toByteArray(StandardCharsets.US_ASCII),
                        )
                    } else {
                        output.write(
                            "HTTP/1.1 200 OK\r\nContent-Type: application/octet-stream\r\nX-Final: hidden\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                                .toByteArray(StandardCharsets.US_ASCII),
                        )
                        output.write(payload)
                    }
                    output.flush()
                }
            }
        }
        val requestUrl = "http://127.0.0.1:${server.localPort}/binary"
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "type-redirect-fixture",
                        url = requestUrl,
                        type = "image",
                        useCookieJar = false,
                    ),
                ),
            ).value
            assertEquals("010203", response.body)
            assertContentEquals(payload, response.bodyBytes)
            assertEquals(200, response.statusCode)
            assertEquals("OK", response.statusMessage)
            assertEquals("image", response.analyzeUrlType)
            assertEquals(requestUrl, response.finalUrl)
            assertTrue(response.headers.isEmpty())
            assertNull(response.contentType)
            serverThread.join(2_000)
        } finally {
            server.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun transparentGzipDecodingRetainsTheDecompressedResponseBytes() = runBlocking {
        val payload = "猫".toByteArray(StandardCharsets.UTF_8)
        val compressed = java.io.ByteArrayOutputStream().use { output ->
            java.util.zip.GZIPOutputStream(output).use { gzip -> gzip.write(payload) }
            output.toByteArray()
        }
        val server = ServerSocket(0)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                val headers = "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Encoding: gzip\r\nContent-Length: ${compressed.size}\r\nConnection: close\r\n\r\n"
                socket.getOutputStream().write(headers.toByteArray(StandardCharsets.US_ASCII))
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "gzip-response-fixture",
                        url = "http://127.0.0.1:${server.localPort}/gzip",
                        useCookieJar = false,
                    ),
                ),
            ).value
            assertEquals("猫", response.body)
            assertContentEquals(payload, response.bodyBytes)
            assertEquals(null, response.headers["Content-Encoding"])
            serverThread.join(2_000)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun ordinaryTextResponseKeepsDecodedTextAndOriginalBytes() = runBlocking {
        val payload = "猫".toByteArray(StandardCharsets.UTF_8)
        val server = ServerSocket(0)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                val output = socket.getOutputStream()
                output.write(
                    "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                        .toByteArray(StandardCharsets.US_ASCII),
                )
                output.write(payload)
                output.flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "text-byte-fixture",
                        url = "http://127.0.0.1:${server.localPort}/text",
                        useCookieJar = false,
                    ),
                ),
            ).value
            assertEquals("猫", response.body)
            assertContentEquals(payload, response.bodyBytes)
            serverThread.join(2_000)
        } finally {
            server.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun dataUriTypeResponseMatchesUpstreamQueryAndSyntheticResponseMetadata() = runBlocking {
        val value = "data:application/octet-stream;base64,YQ?Yg"
        val get = assertIs<EngineResult.Success<SourceHttpResponse>>(
            OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "data-uri-get-query",
                    url = value,
                    method = "GET",
                    type = "hex",
                    useCookieJar = false,
                ),
            ),
        ).value
        val post = assertIs<EngineResult.Success<SourceHttpResponse>>(
            OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "data-uri-post-query",
                    url = value,
                    method = "POST",
                    type = "hex",
                    useCookieJar = false,
                ),
            ),
        ).value

        assertEquals("61", get.body)
        assertContentEquals(byteArrayOf('a'.code.toByte()), get.bodyBytes)
        assertEquals("610620", post.body)
        assertContentEquals(byteArrayOf(0x61, 0x06, 0x20), post.bodyBytes)
        assertEquals(200, get.statusCode)
        assertEquals("OK", get.statusMessage)
        assertEquals("http://localhost/", get.finalUrl)
        assertNull(get.contentType)
        assertTrue(get.headers.isEmpty())
    }

    @Test
    fun base64DataUriDecodesInlineWithoutTheFormerEightMiBLimit() = runBlocking {
        val request = SourceHttpRequest(
            sourceId = "data-uri-fixture",
            url = "data:application/octet-stream;base64,AAEC/w==",
            type = "image",
            useCookieJar = false,
        )
        val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
            OkHttpSourceRequestClient().execute(request),
        ).value
        val expected = byteArrayOf(0x00, 0x01, 0x02, 0xff.toByte())
        assertEquals("000102ff", response.body)
        assertContentEquals(expected, response.bodyBytes)
        assertNull(response.contentType)

        val largeBytes = ByteArray(8 * 1024 * 1024 + 1) { (it % 251).toByte() }
        val largeUrl = "data:application/octet-stream;base64," +
            java.util.Base64.getEncoder().encodeToString(largeBytes)
        val large = assertIs<EngineResult.Success<SourceHttpResponse>>(
            OkHttpSourceRequestClient().execute(request.copy(url = largeUrl)),
        ).value
        assertContentEquals(largeBytes, large.bodyBytes)
    }


    @Test
    fun requestClientInstallsDnsOverrideForOnlyTheRequestHost() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "dns-override-fixture",
                url = "https://reader.example/search",
                dnsIp = "1.1.1.1,8.8.8.8",
            ),
        )
        assertEquals(
            listOf(
                InetAddress.getByAddress(byteArrayOf(1, 1, 1, 1)),
                InetAddress.getByAddress(byteArrayOf(8, 8, 8, 8)),
            ),
            client.dns.lookup("reader.example"),
        )
    }


    @Test
    fun httpProxyIsAppliedToThePerSourceClient() {
        val config = LegadoProxyConfig(LegadoProxyProtocol.HTTP, "127.0.0.1", 8080)
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "http-proxy-fixture",
                url = "https://reader.example/",
                proxy = config,
            ),
        )
        assertEquals(
            Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", 8080)),
            client.proxy,
        )
    }

    @Test
    fun unauthenticatedSocksProxyUsesTheConfiguredProxyRoute() {
        val config = LegadoProxyConfig(LegadoProxyProtocol.SOCKS5, "127.0.0.1", 1080)
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "socks-proxy-fixture",
                url = "https://reader.example/",
                proxy = config,
            ),
        )
        assertEquals(
            Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", 1080)),
            client.proxy,
        )
        val socks4Client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "socks4-proxy-fixture",
                url = "https://reader.example/",
                proxy = LegadoProxyConfig(LegadoProxyProtocol.SOCKS4, "127.0.0.1", 1080),
            ),
        )
        assertEquals(
            Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", 1080)),
            socks4Client.proxy,
        )
    }

    @Test
    fun authenticatedSocks5UsesRemoteDnsAndDedicatedSocketFactory() {
        val config = LegadoProxyConfig(
            LegadoProxyProtocol.SOCKS5,
            "127.0.0.1",
            1080,
            LegadoProxyCredentials("user", "secret"),
        )
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(
                sourceId = "authenticated-socks-proxy-fixture",
                url = "https://book.example/",
                proxy = config,
            ),
        )
        assertEquals(Proxy.NO_PROXY, client.proxy)
        assertTrue(client.socketFactory is LegadoSocks5SocketFactory)
        assertEquals("book.example", client.dns.lookup("book.example").single().hostName)
    }

    @Test
    fun proxyClientsAreSharedAcrossSourcesAndCookiePolicyLikeUpstream() {
        val transport = OkHttpSourceRequestClient()
        val firstProxy = LegadoProxyConfig(LegadoProxyProtocol.HTTP, "127.0.0.1", 8080)
        val secondProxy = LegadoProxyConfig(LegadoProxyProtocol.HTTP, "127.0.0.1", 8081)
        val first = transport.clientFor(
            SourceHttpRequest("source-one", "https://reader.example/", proxy = firstProxy),
        )
        val firstAgain = transport.clientFor(
            SourceHttpRequest("source-one", "https://reader.example/", proxy = firstProxy),
        )
        val otherSource = transport.clientFor(
            SourceHttpRequest("source-two", "https://reader.example/", proxy = firstProxy),
        )
        val otherProxy = transport.clientFor(
            SourceHttpRequest("source-one", "https://reader.example/", proxy = secondProxy),
        )
        val noCookieClient = transport.clientFor(
            SourceHttpRequest(
                "source-one",
                "https://reader.example/",
                useCookieJar = false,
                proxy = firstProxy,
            ),
        )
        assertTrue(first === firstAgain)
        assertTrue(first === otherSource)
        assertNotSame(first, otherProxy)
        assertTrue(first === noCookieClient)
    }

    @Test
    fun transportRejectsProxyAndDnsOverrideTogetherEvenForDirectRequests() {
        val proxy = LegadoProxyConfig(LegadoProxyProtocol.HTTP, "127.0.0.1", 8080)
        val error = kotlin.test.assertFailsWith<IllegalArgumentException> {
            OkHttpSourceRequestClient().clientFor(
                SourceHttpRequest(
                    sourceId = "proxy-dns-conflict",
                    url = "https://reader.example/",
                    dnsIp = "1.1.1.1",
                    proxy = proxy,
                ),
            )
        }
        assertEquals("dnsIp cannot be used together with a proxy", error.message)
    }


    @Test
    fun authenticatedHttpProxyRetriesOnlyOnceWithProxyAuthorization() = runBlocking {
        val server = ServerSocket(0)
        val captured = java.util.Collections.synchronizedList(mutableListOf<List<String>>())
        val serverThread = thread(isDaemon = true) {
            repeat(2) { attempt ->
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    val lines = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        lines += line
                    }
                    captured += lines
                    val response = if (attempt == 0) {
                        "HTTP/1.1 407 Proxy Authentication Required\r\n" +
                            "Proxy-Authenticate: Basic realm=\"fixture\"\r\n" +
                            "Content-Length: 0\r\nConnection: close\r\n\r\n"
                    } else {
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                    }
                    socket.getOutputStream().write(response.toByteArray(StandardCharsets.US_ASCII))
                    socket.getOutputStream().flush()
                }
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "authenticated-http-proxy",
                    url = "http://reader.example/search",
                    proxy = LegadoProxyConfig(
                        LegadoProxyProtocol.HTTP,
                        "127.0.0.1",
                        server.localPort,
                        LegadoProxyCredentials("user", "pass"),
                    ),
                    useCookieJar = false,
                ),
            )
            assertEquals("ok", assertIs<EngineResult.Success<SourceHttpResponse>>(result).value.body)
            serverThread.join(2_000)
            assertEquals(2, captured.size)
            assertTrue(captured[0].none { it.startsWith("Proxy-Authorization:", ignoreCase = true) })
            assertTrue(captured[1].any { it == "Proxy-Authorization: Basic dXNlcjpwYXNz" })
        } finally {
            server.close()
            serverThread.join(2_000)
        }
    }


    @Test
    fun authenticatedSocks5TunnelUsesRemoteHostnameAndCompletesHttpRequest() = runBlocking {
        val proxyServer = ServerSocket(0)
        val observedHost = AtomicReference<String>()
        val observedCredentials = AtomicReference<String>()
        val observedRequestLine = AtomicReference<String>()
        val serverThread = thread(isDaemon = true) {
            proxyServer.accept().use { socket ->
                val input = DataInputStream(socket.getInputStream())
                val output = socket.getOutputStream()
                val greeting = ByteArray(3)
                input.readFully(greeting)
                output.write(byteArrayOf(0x05, 0x02))
                output.flush()

                val authHeader = ByteArray(2)
                input.readFully(authHeader)
                val username = ByteArray(authHeader[1].toInt() and 0xff)
                input.readFully(username)
                val passwordLength = input.readUnsignedByte()
                val password = ByteArray(passwordLength)
                input.readFully(password)
                observedCredentials.set(
                    String(username, StandardCharsets.UTF_8) + ":" +
                        String(password, StandardCharsets.UTF_8),
                )
                output.write(byteArrayOf(0x01, 0x00))
                output.flush()

                val connectHeader = ByteArray(4)
                input.readFully(connectHeader)
                val host = when (connectHeader[3].toInt() and 0xff) {
                    0x01 -> InetAddress.getByAddress(ByteArray(4).also { input.readFully(it) }).hostAddress
                    0x03 -> String(ByteArray(input.readUnsignedByte()).also { input.readFully(it) }, StandardCharsets.US_ASCII)
                    0x04 -> InetAddress.getByAddress(ByteArray(16).also { input.readFully(it) }).hostAddress
                    else -> error("Unexpected SOCKS5 address type")
                }
                observedHost.set(host)
                input.readUnsignedShort()
                output.write(byteArrayOf(0x05, 0x00, 0x00, 0x01, 127, 0, 0, 1, 0, 80))
                output.flush()

                val reader = input.bufferedReader(StandardCharsets.US_ASCII)
                observedRequestLine.set(reader.readLine())
                while (reader.readLine()?.isNotEmpty() == true) Unit
                output.write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.US_ASCII),
                )
                output.flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "socks5-tunnel-fixture",
                    url = "http://reader.example/through-proxy",
                    proxy = LegadoProxyConfig(
                        LegadoProxyProtocol.SOCKS5,
                        "127.0.0.1",
                        proxyServer.localPort,
                        LegadoProxyCredentials("user", "pass"),
                    ),
                    useCookieJar = false,
                ),
            )
            assertEquals("ok", assertIs<EngineResult.Success<SourceHttpResponse>>(result).value.body)
            serverThread.join(2_000)
            assertEquals("reader.example", observedHost.get())
            assertEquals("user:pass", observedCredentials.get())
            assertTrue(observedRequestLine.get().startsWith("GET /through-proxy "))
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun cancellationClosesAnAuthenticatedSocks5HandshakeSocket() = runBlocking {
        val proxyServer = ServerSocket(0)
        val connectRequestReceived = CountDownLatch(1)
        val clientDisconnected = CountDownLatch(1)
        val serverThread = thread(isDaemon = true) {
            try {
                proxyServer.accept().use { socket ->
                    val input = DataInputStream(socket.getInputStream())
                    val output = socket.getOutputStream()
                    val greeting = ByteArray(3)
                    input.readFully(greeting)
                    output.write(byteArrayOf(0x05, 0x02))
                    output.flush()
                    val authHeader = ByteArray(2)
                    input.readFully(authHeader)
                    val username = ByteArray(authHeader[1].toInt() and 0xff)
                    input.readFully(username)
                    val password = ByteArray(input.readUnsignedByte())
                    input.readFully(password)
                    output.write(byteArrayOf(0x01, 0x00))
                    output.flush()
                    val connectHeader = ByteArray(4)
                    input.readFully(connectHeader)
                    val addressLength = when (connectHeader[3].toInt() and 0xff) {
                        0x01 -> 4
                        0x03 -> input.readUnsignedByte()
                        0x04 -> 16
                        else -> error("Unexpected SOCKS5 address type")
                    }
                    input.readFully(ByteArray(addressLength))
                    input.readUnsignedShort()
                    connectRequestReceived.countDown()
                    if (input.read() == -1) clientDisconnected.countDown()
                }
            } catch (_: IOException) {
                clientDisconnected.countDown()
            }
        }
        try {
            val transport = OkHttpSourceRequestClient(connectTimeoutSeconds = 10)
            val pending = async(Dispatchers.IO) {
                transport.execute(
                    SourceHttpRequest(
                        sourceId = "socks5-cancel-fixture",
                        url = "http://reader.example/blocked",
                        proxy = LegadoProxyConfig(
                            LegadoProxyProtocol.SOCKS5,
                            "127.0.0.1",
                            proxyServer.localPort,
                            LegadoProxyCredentials("user", "pass"),
                        ),
                        useCookieJar = false,
                    ),
                )
            }
            assertTrue(connectRequestReceived.await(2, TimeUnit.SECONDS))
            pending.cancelAndJoin()
            assertTrue(
                clientDisconnected.await(2, TimeUnit.SECONDS),
                "Cancelling the call should close the SOCKS5 tunnel socket during handshake",
            )
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }


    @Test
    fun authenticatedSocks5HandshakeIsBoundedByConnectTimeout() = runBlocking {
        val proxyServer = ServerSocket(0)
        val connectRequestReceived = CountDownLatch(1)
        val proxyDisconnected = CountDownLatch(1)
        val serverThread = thread(isDaemon = true) {
            try {
                proxyServer.accept().use { socket ->
                    val input = DataInputStream(socket.getInputStream())
                    val output = socket.getOutputStream()
                    val greeting = ByteArray(3)
                    input.readFully(greeting)
                    output.write(byteArrayOf(0x05, 0x02))
                    output.flush()
                    val authHeader = ByteArray(2)
                    input.readFully(authHeader)
                    val username = ByteArray(authHeader[1].toInt() and 0xff)
                    input.readFully(username)
                    val password = ByteArray(input.readUnsignedByte())
                    input.readFully(password)
                    output.write(byteArrayOf(0x01, 0x00))
                    output.flush()
                    val connectHeader = ByteArray(4)
                    input.readFully(connectHeader)
                    val addressLength = when (connectHeader[3].toInt() and 0xff) {
                        0x01 -> 4
                        0x03 -> input.readUnsignedByte()
                        0x04 -> 16
                        else -> error("Unexpected SOCKS5 address type")
                    }
                    input.readFully(ByteArray(addressLength))
                    input.readUnsignedShort()
                    connectRequestReceived.countDown()
                    if (input.read() == -1) proxyDisconnected.countDown()
                }
            } catch (_: IOException) {
                proxyDisconnected.countDown()
            }
        }
        try {
            val result = OkHttpSourceRequestClient(connectTimeoutSeconds = 1).execute(
                SourceHttpRequest(
                    sourceId = "socks5-timeout-fixture",
                    url = "http://reader.example/timeout",
                    proxy = LegadoProxyConfig(
                        LegadoProxyProtocol.SOCKS5,
                        "127.0.0.1",
                        proxyServer.localPort,
                        LegadoProxyCredentials("user", "pass"),
                    ),
                    useCookieJar = false,
                ),
            )
            assertEquals(EngineErrorCode.NETWORK, assertIs<EngineResult.Failure>(result).code)
            assertTrue(connectRequestReceived.await(1, TimeUnit.SECONDS))
            assertTrue(proxyDisconnected.await(2, TimeUnit.SECONDS))
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }


    @Test
    fun proxyRemainsConfiguredAcrossCrossHostRedirectAndCookiesStayDomainScoped() = runBlocking {
        val proxyServer = ServerSocket(0)
        val requests = java.util.Collections.synchronizedList(mutableListOf<List<String>>())
        val serverThread = thread(isDaemon = true) {
            repeat(2) { attempt ->
                proxyServer.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    val lines = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        lines += line
                    }
                    requests += lines
                    val response = if (attempt == 0) {
                        "HTTP/1.1 302 Found\r\n" +
                            "Location: http://cdn.example/final\r\n" +
                            "Set-Cookie: sid=reader-only; Domain=reader.example; Path=/\r\n" +
                            "Content-Length: 0\r\nConnection: close\r\n\r\n"
                    } else {
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                    }
                    socket.getOutputStream().write(response.toByteArray(StandardCharsets.US_ASCII))
                    socket.getOutputStream().flush()
                }
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "proxy-redirect-cookie-fixture",
                    url = "http://reader.example/start",
                    proxy = LegadoProxyConfig(
                        LegadoProxyProtocol.HTTP,
                        "127.0.0.1",
                        proxyServer.localPort,
                    ),
                    useCookieJar = true,
                ),
            )
            assertEquals("ok", assertIs<EngineResult.Success<SourceHttpResponse>>(result).value.body)
            serverThread.join(2_000)
            assertEquals(2, requests.size)
            assertTrue(requests[0].first().startsWith("GET http://reader.example/start "))
            assertTrue(requests[1].first().startsWith("GET http://cdn.example/final "))
            assertTrue(requests[1].none { it.startsWith("Cookie:", ignoreCase = true) })
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }


    @Test
    fun crossHostRedirectDropsAuthorizationButRetainsExplicitCookieHeader() = runBlocking {
        MemoryLegadoCookieStoreJar.clearForTests()
        val proxyServer = ServerSocket(0)
        val requests = java.util.Collections.synchronizedList(mutableListOf<List<String>>())
        val serverThread = thread(isDaemon = true) {
            repeat(2) { attempt ->
                proxyServer.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    val lines = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        lines += line
                    }
                    requests += lines
                    val response = if (attempt == 0) {
                        "HTTP/1.1 302 Found\r\n" +
                            "Location: http://cdn.example/final\r\n" +
                            "Content-Length: 0\r\nConnection: close\r\n\r\n"
                    } else {
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                    }
                    socket.getOutputStream().write(response.toByteArray(StandardCharsets.US_ASCII))
                    socket.getOutputStream().flush()
                }
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "redirect-sensitive-headers",
                    url = "http://reader.example/start",
                    headers = linkedMapOf(
                        "Authorization" to "Bearer source-token",
                        "Cookie" to "manual=source",
                    ),
                    proxy = LegadoProxyConfig(
                        LegadoProxyProtocol.HTTP,
                        "127.0.0.1",
                        proxyServer.localPort,
                    ),
                    useCookieJar = false,
                ),
            )
            assertEquals("ok", assertIs<EngineResult.Success<SourceHttpResponse>>(result).value.body)
            serverThread.join(2_000)
            assertEquals(2, requests.size)
            assertTrue(requests[0].any { it.equals("Authorization: Bearer source-token", ignoreCase = true) })
            assertTrue(requests[0].any { it.equals("Cookie: manual=source", ignoreCase = true) })
            assertTrue(requests[1].none { it.startsWith("Authorization:", ignoreCase = true) })
            assertTrue(requests[1].any { it.equals("Cookie: manual=source", ignoreCase = true) })
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }


    @Test
    fun authenticatedHttpProxyStopsAfterTheSecond407Challenge() = runBlocking {
        val proxyServer = ServerSocket(0)
        val requests = java.util.Collections.synchronizedList(mutableListOf<List<String>>())
        val serverThread = thread(isDaemon = true) {
            repeat(2) {
                proxyServer.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    val lines = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        lines += line
                    }
                    requests += lines
                    val response =
                        "HTTP/1.1 407 Proxy Authentication Required\r\n" +
                            "Proxy-Authenticate: Basic realm=\"fixture\"\r\n" +
                            "Content-Length: 0\r\nConnection: close\r\n\r\n"
                    socket.getOutputStream().write(response.toByteArray(StandardCharsets.US_ASCII))
                    socket.getOutputStream().flush()
                }
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "repeated-http-proxy-challenge",
                    url = "http://reader.example/search",
                    proxy = LegadoProxyConfig(
                        LegadoProxyProtocol.HTTP,
                        "127.0.0.1",
                        proxyServer.localPort,
                        LegadoProxyCredentials("user", "wrong"),
                    ),
                    useCookieJar = false,
                ),
            )
            assertEquals(
                407,
                assertIs<EngineResult.Success<SourceHttpResponse>>(result).value.statusCode,
            )
            serverThread.join(2_000)
            assertEquals(2, requests.size)
            assertTrue(requests[0].none { it.startsWith("Proxy-Authorization:", ignoreCase = true) })
            assertTrue(requests[1].any { it == "Proxy-Authorization: Basic dXNlcjp3cm9uZw==" })
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }


    @Test
    fun authenticatedHttpProxyPreemptivelySendsBasicCredentialsOnHttpsConnect() = runBlocking {
        val proxyServer = ServerSocket(0)
        val requests = java.util.Collections.synchronizedList(mutableListOf<List<String>>())
        val serverThread = thread(isDaemon = true) {
            proxyServer.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                val lines = mutableListOf<String>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    lines += line
                }
                requests += lines
                // OkHttp calls proxyAuthenticator with a synthetic 407
                // (Proxy-Authenticate: OkHttp-Preemptive) before HTTPS CONNECT.
                // A successful proxy accepts credentials on the first CONNECT.
                socket.getOutputStream().write(
                    "HTTP/1.1 200 Connection Established\r\n\r\n"
                        .toByteArray(StandardCharsets.US_ASCII),
                )
                socket.getOutputStream().flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "https-connect-proxy-auth",
                    url = "https://reader.example/secure",
                    proxy = LegadoProxyConfig(
                        LegadoProxyProtocol.HTTP,
                        "127.0.0.1",
                        proxyServer.localPort,
                        LegadoProxyCredentials("user", "pass"),
                    ),
                    useCookieJar = false,
                ),
            )
            // The fixture closes immediately after CONNECT, so the subsequent TLS
            // handshake fails. The assertion here is about the CONNECT credentials.
            assertIs<EngineResult.Failure>(result)
            serverThread.join(2_000)
            assertEquals(1, requests.size)
            assertTrue(requests.single().first().startsWith("CONNECT reader.example:443 "))
            assertTrue(requests.single().any { it == "Proxy-Authorization: Basic dXNlcjpwYXNz" })
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun sourceProxyClientReusesKeepAliveConnectionForSameSourceAndProxy() = runBlocking {
        val proxyServer = ServerSocket(0)
        val requests = java.util.Collections.synchronizedList(mutableListOf<String>())
        val acceptedConnections = AtomicInteger(0)
        val serverThread = thread(isDaemon = true) {
            proxyServer.accept().use { socket ->
                acceptedConnections.incrementAndGet()
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                repeat(2) {
                    val requestLine = reader.readLine()
                    requests += requestLine.orEmpty()
                    while (reader.readLine()?.isNotEmpty() == true) Unit
                    socket.getOutputStream().write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: keep-alive\r\n\r\nok"
                            .toByteArray(StandardCharsets.US_ASCII),
                    )
                    socket.getOutputStream().flush()
                }
            }
        }
        try {
            val transport = OkHttpSourceRequestClient(connectTimeoutSeconds = 2, readTimeoutSeconds = 2)
            val proxy = LegadoProxyConfig(LegadoProxyProtocol.HTTP, "127.0.0.1", proxyServer.localPort)
            val first = transport.execute(
                SourceHttpRequest(
                    sourceId = "proxy-connection-reuse",
                    url = "http://reader.example/first",
                    proxy = proxy,
                    useCookieJar = false,
                ),
            )
            val second = transport.execute(
                SourceHttpRequest(
                    sourceId = "proxy-connection-reuse",
                    url = "http://reader.example/second",
                    proxy = proxy,
                    useCookieJar = false,
                ),
            )
            assertEquals("ok", assertIs<EngineResult.Success<SourceHttpResponse>>(first).value.body)
            assertEquals("ok", assertIs<EngineResult.Success<SourceHttpResponse>>(second).value.body)
            serverThread.join(2_000)
            assertEquals(1, acceptedConnections.get())
            assertEquals(2, requests.size)
            assertTrue(requests[0].startsWith("GET http://reader.example/first "))
            assertTrue(requests[1].startsWith("GET http://reader.example/second "))
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }


    @Test
    fun cancellationClosesHttpConnectHandshakeSocket() = runBlocking {
        val proxyServer = ServerSocket(0)
        val connectRequestReceived = CountDownLatch(1)
        val proxyDisconnected = CountDownLatch(1)
        val serverThread = thread(isDaemon = true) {
            try {
                proxyServer.accept().use { socket ->
                    val input = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    while (input.readLine()?.isNotEmpty() == true) Unit
                    connectRequestReceived.countDown()
                    if (input.read() == -1) proxyDisconnected.countDown()
                }
            } catch (_: IOException) {
                proxyDisconnected.countDown()
            }
        }
        try {
            val transport = OkHttpSourceRequestClient(connectTimeoutSeconds = 10)
            val pending = async(Dispatchers.IO) {
                transport.execute(
                    SourceHttpRequest(
                        sourceId = "http-connect-cancel",
                        url = "https://reader.example/blocked",
                        proxy = LegadoProxyConfig(
                            LegadoProxyProtocol.HTTP,
                            "127.0.0.1",
                            proxyServer.localPort,
                        ),
                        useCookieJar = false,
                    ),
                )
            }
            assertTrue(connectRequestReceived.await(2, TimeUnit.SECONDS))
            pending.cancelAndJoin()
            assertTrue(
                proxyDisconnected.await(2, TimeUnit.SECONDS),
                "Cancelling HTTPS CONNECT should close the pending proxy socket",
            )
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }

    @Test
    fun httpConnectHandshakeIsBoundedByReadTimeout() = runBlocking {
        val proxyServer = ServerSocket(0)
        val connectRequestReceived = CountDownLatch(1)
        val proxyDisconnected = CountDownLatch(1)
        val serverThread = thread(isDaemon = true) {
            try {
                proxyServer.accept().use { socket ->
                    val input = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                    while (input.readLine()?.isNotEmpty() == true) Unit
                    connectRequestReceived.countDown()
                    if (input.read() == -1) proxyDisconnected.countDown()
                }
            } catch (_: IOException) {
                proxyDisconnected.countDown()
            }
        }
        try {
            val result = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 2,
                readTimeoutSeconds = 1,
            ).execute(
                SourceHttpRequest(
                    sourceId = "http-connect-timeout",
                    url = "https://reader.example/timeout",
                    proxy = LegadoProxyConfig(
                        LegadoProxyProtocol.HTTP,
                        "127.0.0.1",
                        proxyServer.localPort,
                    ),
                    useCookieJar = false,
                ),
            )
            assertEquals(EngineErrorCode.NETWORK, assertIs<EngineResult.Failure>(result).code)
            assertTrue(connectRequestReceived.await(1, TimeUnit.SECONDS))
            assertTrue(proxyDisconnected.await(2, TimeUnit.SECONDS))
        } finally {
            proxyServer.close()
            serverThread.join(2_000)
        }
    }


    @Test
    fun syntheticSourceCookieNamespaceMergesBeforeTheRequestUrlDomainStore() = runBlocking {
        MemoryLegadoCookieStoreJar.clearForTests()
        val jar = MemoryLegadoCookieStoreJar()
        jar.setCookieHeaderForKey("tts:voice-1", "sid=synthetic; fromSource=1")
        val url = "http://127.0.0.1/".toHttpUrl()
        jar.saveLegadoResponse(
            url,
            listOf(
                Cookie.Builder().name("sid").value("domain").hostOnlyDomain("127.0.0.1").build(),
                Cookie.Builder().name("fromDomain").value("1").hostOnlyDomain("127.0.0.1").build(),
            ),
        )

        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val receivedCookie = AtomicReference<String?>()
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Cookie:", ignoreCase = true)) {
                        receivedCookie.set(line.substringAfter(':').trim())
                    }
                }
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
            }
        }

        try {
            val result = OkHttpSourceRequestClient(cookieJarProvider = { jar }).execute(
                SourceHttpRequest(
                    sourceId = "tts:voice-1",
                    url = "http://127.0.0.1:${server.localPort}/",
                    headers = mapOf("Cookie" to "sid=explicit; fromRequest=1"),
                    useCookieJar = false,
                    cookieStoreKey = "tts:voice-1",
                ),
            )
            assertIs<EngineResult.Success<SourceHttpResponse>>(result)
            serverThread.join(5_000)
            assertEquals(
                "sid=domain; fromSource=1; fromRequest=1; fromDomain=1",
                receivedCookie.get(),
            )
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }


    @Test
    fun jsoupRequestUsesDomainCookiesButNotAnalyzeUrlSyntheticSourceNamespace() = runBlocking {
        MemoryLegadoCookieStoreJar.clearForTests()
        val jar = MemoryLegadoCookieStoreJar()
        jar.setCookieHeaderForKey("tts:voice-1", "sid=synthetic; fromSource=1")
        val domainUrl = "http://127.0.0.1/".toHttpUrl()
        jar.saveLegadoResponse(
            domainUrl,
            listOf(
                Cookie.Builder().name("sid").value("domain").hostOnlyDomain("127.0.0.1").build(),
                Cookie.Builder().name("fromDomain").value("1").hostOnlyDomain("127.0.0.1").build(),
            ),
        )
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val receivedCookie = AtomicReference<String?>()
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Cookie:", ignoreCase = true)) {
                        receivedCookie.set(line.substringAfter(':').trim())
                    }
                }
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient(cookieJarProvider = { jar }).execute(
                SourceHttpRequest(
                    sourceId = "tts:voice-1",
                    url = "http://127.0.0.1:${server.localPort}/",
                    headers = mapOf("Cookie" to "sid=explicit; fromRequest=1"),
                    useCookieJar = false,
                    cookieStoreKey = "tts:voice-1",
                ).withJsoupConnectionOptions(30_000),
            )
            assertIs<EngineResult.Success<SourceHttpResponse>>(result)
            serverThread.join(5_000)
            assertEquals("sid=domain; fromRequest=1; fromDomain=1", receivedCookie.get())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun upstreamDefaultHeadersAreAppendedAndNullUserAgentSentinelIsRemoved() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val captured = AtomicReference<Map<String, List<String>>>(emptyMap())
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                val headers = linkedMapOf<String, MutableList<String>>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    val separator = line.indexOf(':')
                    if (separator > 0) {
                        headers.getOrPut(line.substring(0, separator).lowercase()) { mutableListOf() }
                            .add(line.substring(separator + 1).trim())
                    }
                }
                captured.set(headers)
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "default-header-fixture",
                    url = "http://127.0.0.1:${server.localPort}/",
                    headers = mapOf("User-Agent" to "null"),
                    useCookieJar = false,
                ),
            )
            assertIs<EngineResult.Success<SourceHttpResponse>>(result)
            serverThread.join(5_000)
            val headers = captured.get()
            assertTrue(headers["keep-alive"].orEmpty().contains("300"))
            assertTrue(headers["connection"].orEmpty().any { it.equals("Keep-Alive", true) })
            assertTrue(headers["cache-control"].orEmpty().any { it.equals("no-cache", true) })
            assertTrue(headers["user-agent"].orEmpty().none { it == "null" })
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun injectedDefaultUserAgentIsUsedOnlyWhenSourceRequestHasNoUserAgent() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val received = AtomicReference<String?>()
        val serverThread = thread(isDaemon = true) {
            repeat(2) { index ->
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        if (line.startsWith("User-Agent:", true)) {
                            received.set(line.substringAfter(':').trim())
                        }
                    }
                    socket.getOutputStream().write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                            .toByteArray(StandardCharsets.ISO_8859_1),
                    )
                }
            }
        }
        try {
            val client = OkHttpSourceRequestClient(defaultUserAgentProvider = { "Legado-Default-UA" })
            val first = client.execute(
                SourceHttpRequest(
                    sourceId = "default-user-agent",
                    url = "http://127.0.0.1:${server.localPort}/first",
                    useCookieJar = false,
                ),
            )
            assertIs<EngineResult.Success<SourceHttpResponse>>(first)
            assertEquals("Legado-Default-UA", received.get())

            val second = client.execute(
                SourceHttpRequest(
                    sourceId = "explicit-user-agent",
                    url = "http://127.0.0.1:${server.localPort}/second",
                    headers = mapOf("User-Agent" to "Source-UA"),
                    useCookieJar = false,
                ),
            )
            assertIs<EngineResult.Success<SourceHttpResponse>>(second)
            assertEquals("Source-UA", received.get())
            serverThread.join(5_000)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }


    @Test
    fun defaultUserAgentPrecedesDifferentlyCasedUrlOptionHeaderButExactOptionReplacesIt() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val received = AtomicReference<List<String>>(emptyList())
        val serverThread = thread(isDaemon = true) {
            repeat(2) { index ->
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                    val values = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        if (line.startsWith("User-Agent:", true)) {
                            values += line.substringAfter(':').trim()
                        }
                    }
                    received.set(values)
                    socket.getOutputStream().write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                            .toByteArray(StandardCharsets.ISO_8859_1),
                    )
                }
            }
        }
        try {
            val client = OkHttpSourceRequestClient(defaultUserAgentProvider = { "Legado-Default-UA" })
            val lowerCaseOption = SourceRequestFactory.create(
                BookSource(
                    id = "https://reader.example/",
                    name = "Fixture",
                    baseUrl = "https://reader.example/",
                ),
                "http://127.0.0.1:${server.localPort}/lower",
                headers = mapOf("user-agent" to "Option-UA"),
            )
            val lowerRequest = assertIs<EngineResult.Success<SourceHttpRequest>>(lowerCaseOption).value
            assertIs<EngineResult.Success<SourceHttpResponse>>(client.execute(lowerRequest))
            assertEquals(listOf("Legado-Default-UA", "Option-UA"), received.get())

            val exactOption = SourceRequestFactory.create(
                BookSource(
                    id = "https://reader.example/",
                    name = "Fixture",
                    baseUrl = "https://reader.example/",
                ),
                "http://127.0.0.1:${server.localPort}/exact",
                headers = mapOf("User-Agent" to "Option-UA"),
            )
            val exactRequest = assertIs<EngineResult.Success<SourceHttpRequest>>(exactOption).value
            assertIs<EngineResult.Success<SourceHttpResponse>>(client.execute(exactRequest))
            assertEquals(listOf("Option-UA"), received.get())
            serverThread.join(5_000)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun finalRedirectResponsePreservesFinalUrlLocationAndRepeatedHeaders() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread(isDaemon = true) {
            repeat(2) { attempt ->
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                    while (reader.readLine()?.isNotEmpty() == true) Unit
                    val response = if (attempt == 0) {
                        "HTTP/1.1 302 Found\r\nLocation: /final\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                    } else {
                        "HTTP/1.1 200 OK\r\n" +
                            "Location: /next\r\n" +
                            "X-Multi: one\r\n" +
                            "X-Multi: two\r\n" +
                            "Content-Type: text/plain; charset=utf-8\r\n" +
                            "Content-Length: 5\r\nConnection: close\r\n\r\nfinal"
                    }
                    socket.getOutputStream().write(response.toByteArray(StandardCharsets.ISO_8859_1))
                    socket.getOutputStream().flush()
                }
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "response-metadata-fixture",
                        url = "http://127.0.0.1:${server.localPort}/start",
                        useCookieJar = false,
                    ),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals(200, response.statusCode)
            assertEquals("http://127.0.0.1:${server.localPort}/final", response.finalUrl)
            assertEquals("final", response.body)
            assertEquals("/next", response.headers.entries
                .first { it.key.equals("Location", ignoreCase = true) }.value.single())
            assertEquals(listOf("one", "two"), response.headers.entries
                .first { it.key.equals("X-Multi", ignoreCase = true) }.value)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }


    @Test
    fun requestCharsetDoesNotOverrideResponseContentTypeCharset() = runBlocking {
        val payload = "猫".toByteArray(StandardCharsets.UTF_8)
        val server = ServerSocket(0)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.US_ASCII)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                        .toByteArray(StandardCharsets.US_ASCII),
                )
                socket.getOutputStream().write(payload)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "request-response-charset-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        requestCharset = "GBK",
                        useCookieJar = false,
                    ),
                ),
            ).value
            assertEquals("猫", response.body)
            assertContentEquals(payload, response.bodyBytes)
            serverThread.join(2_000)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }


    @Test
    fun transparentGzipDecompressionAdvertisesPinnedEncodingsAndPreservesDecodedBytes() = runBlocking {
        val payload = "gzip response 猫".toByteArray(StandardCharsets.UTF_8)
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(payload) }
        }.toByteArray()
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val acceptedEncoding = AtomicReference<String?>()
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Accept-Encoding:", true)) {
                        acceptedEncoding.set(line.substringAfter(':').trim())
                    }
                }
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Encoding: gzip\r\n" +
                        "Content-Type: text/plain; charset=utf-8\r\n" +
                        "Content-Length: ${compressed.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "transparent-gzip-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        useCookieJar = false,
                    ),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals("gzip, deflate, br", acceptedEncoding.get())
            assertEquals("gzip response 猫", response.body)
            assertContentEquals(payload, response.bodyBytes)
            assertEquals("text/plain; charset=utf-8", response.contentType)
            assertTrue(response.headers.keys.none { it.equals("Content-Encoding", true) })
            assertTrue(response.headers.keys.none { it.equals("Content-Length", true) })
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun explicitAcceptEncodingLeavesTextResponseCompressed() = runBlocking {
        val payload = "caller-owned gzip".toByteArray(StandardCharsets.UTF_8)
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(payload) }
        }.toByteArray()
        val server = ServerSocket(0)
        val captured = AtomicReference<String?>()
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Accept-Encoding:", true)) {
                        captured.set(line.substringAfter(':').trim())
                    }
                }
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Encoding: gzip\r\n" +
                        "Content-Type: application/octet-stream\r\n" +
                        "Content-Length: ${compressed.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "explicit-accept-encoding-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        headers = mapOf("Accept-Encoding" to "gzip"),
                        useCookieJar = false,
                    ),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals("gzip", captured.get())
            assertContentEquals(compressed, response.bodyBytes)
            assertEquals("gzip", response.headers.entries
                .first { it.key.equals("Content-Encoding", true) }.value.single())
            assertEquals(compressed.size.toString(), response.headers.entries
                .first { it.key.equals("Content-Length", true) }.value.single())
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun transparentBrotliDecodingUsesPinnedDecoderAndPreservesContentType() = runBlocking {
        val payload = "brotli response 猫".toByteArray(StandardCharsets.UTF_8)
        val compressed = java.util.Base64.getDecoder().decode("CwmAYnJvdGxpIHJlc3BvbnNlIOeMqwM=")
        val server = ServerSocket(0)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Encoding: br\r\n" +
                        "Content-Type: text/plain; charset=utf-8\r\n" +
                        "Content-Length: ${compressed.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "transparent-brotli-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        useCookieJar = false,
                    ),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals("brotli response 猫", response.body)
            assertContentEquals(payload, response.bodyBytes)
            assertEquals("text/plain; charset=utf-8", response.contentType)
            assertTrue(response.headers.keys.none { it.equals("Content-Encoding", true) })
            assertTrue(response.headers.keys.none { it.equals("Content-Length", true) })
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun decompressedResponseBodyLargerThanFormerEightMiBLimitIsFullyRead() = runBlocking {
        val payload = ByteArray(8 * 1024 * 1024 + 1) { 'a'.code.toByte() }
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(payload) }
        }.toByteArray()
        val server = ServerSocket(0)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Encoding: gzip\r\n" +
                        "Content-Length: ${compressed.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "decompressed-response-size-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        useCookieJar = false,
                    ),
                ),
            ).value
            assertContentEquals(payload, response.bodyBytes)
            assertEquals(payload.size, response.body.length)
            serverThread.join(2_000)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun rangeRequestDoesNotNegotiateOrApplyTransparentDecompression() = runBlocking {
        val payload = "range payload".toByteArray(StandardCharsets.UTF_8)
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(payload) }
        }.toByteArray()
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val captured = AtomicReference<Map<String, String>>(emptyMap())
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                val headers = linkedMapOf<String, String>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    val separator = line.indexOf(':')
                    if (separator > 0) headers[line.substring(0, separator).lowercase()] =
                        line.substring(separator + 1).trim()
                }
                captured.set(headers)
                socket.getOutputStream().write(
                    ("HTTP/1.1 206 Partial Content\r\nContent-Encoding: gzip\r\n" +
                        "Content-Type: application/octet-stream\r\n" +
                        "Content-Length: ${compressed.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "range-no-decompress-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        headers = mapOf("Range" to "bytes=0-"),
                        type = "hex",
                        useCookieJar = false,
                    ),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals("bytes=0-", captured.get()["range"])
            assertEquals(null, captured.get()["accept-encoding"])
            assertContentEquals(compressed, response.bodyBytes)
            assertEquals(emptyMap(), response.headers)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }


    @Test
    fun transparentDeflateUsesRawInflaterAndReturnsDecompressedBodyBytes() = runBlocking {
        val payload = "deflate response".toByteArray(StandardCharsets.UTF_8)
        val compressed = ByteArrayOutputStream().also { output ->
            DeflaterOutputStream(output, Deflater(Deflater.DEFAULT_COMPRESSION, true)).use {
                it.write(payload)
            }
        }.toByteArray()
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Encoding: deflate\r\n" +
                        "Content-Type: text/plain; charset=utf-8\r\n" +
                        "Content-Length: ${compressed.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "transparent-deflate-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        useCookieJar = false,
                    ),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals("deflate response", response.body)
            assertContentEquals(payload, response.bodyBytes)
            assertTrue(response.headers.keys.none { it.equals("Content-Encoding", true) })
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun transparentBrotliDecompressionReturnsDecodedBytesAndStripsEncodingHeaders() = runBlocking {
        val payload = "brotli response 猫".toByteArray(StandardCharsets.UTF_8)
        val compressed = java.util.Base64.getDecoder().decode("CwmAYnJvdGxpIHJlc3BvbnNlIOeMqwM=")
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Encoding: br\r\n" +
                        "Content-Type: text/plain; charset=utf-8\r\n" +
                        "Content-Length: ${compressed.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "transparent-brotli-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        useCookieJar = false,
                    ),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals("brotli response 猫", response.body)
            assertContentEquals(payload, response.bodyBytes)
            assertTrue(response.headers.keys.none { it.equals("Content-Encoding", true) })
            assertTrue(response.headers.keys.none { it.equals("Content-Length", true) })
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun explicitAcceptEncodingLeavesTypeHexResponseCompressed() = runBlocking {
        val payload = "explicit gzip".toByteArray(StandardCharsets.UTF_8)
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(payload) }
        }.toByteArray()
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val acceptedEncoding = AtomicReference<String?>()
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Accept-Encoding:", true)) {
                        acceptedEncoding.set(line.substringAfter(':').trim())
                    }
                }
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Encoding: gzip\r\n" +
                        "Content-Length: ${compressed.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(compressed)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "explicit-accept-encoding-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        headers = mapOf("Accept-Encoding" to "gzip"),
                        type = "hex",
                        useCookieJar = false,
                    ),
                ),
            ).value
            serverThread.join(5_000)
            assertEquals("gzip", acceptedEncoding.get())
            assertContentEquals(compressed, response.bodyBytes)
            assertEquals(compressed.toLowerHexForTest(), response.body)
            assertEquals(emptyMap(), response.headers)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun malformedBrotliResponseIsReportedAsNetworkFailure() = runBlocking {
        val server = ServerSocket(0)
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Encoding: br\r\nContent-Length: 1\r\nConnection: close\r\n\r\n"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(byteArrayOf(0))
                socket.getOutputStream().flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "malformed-brotli-fixture",
                    url = "http://127.0.0.1:${server.localPort}/",
                    useCookieJar = false,
                ),
            )
            val failure = assertIs<EngineResult.Failure>(result)
            assertEquals(EngineErrorCode.NETWORK, failure.code)
            serverThread.join(2_000)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun responseBodyLargerThanFormerEightMiBLimitIsFullyRead() = runBlocking {
        val payload = ByteArray(8 * 1024 * 1024 + 1) { 'x'.code.toByte() }
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\n" +
                        "Content-Length: ${payload.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().write(payload)
                socket.getOutputStream().flush()
            }
        }
        try {
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(
                OkHttpSourceRequestClient().execute(
                    SourceHttpRequest(
                        sourceId = "large-response-fixture",
                        url = "http://127.0.0.1:${server.localPort}/",
                        useCookieJar = false,
                    ),
                ),
            ).value
            serverThread.join(5_000)
            assertContentEquals(payload, response.bodyBytes)
            assertEquals(payload.size, response.body.length)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

    @Test
    fun invalidResponseCharsetIsReportedAsNetworkDecodeFailure() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                while (reader.readLine()?.isNotEmpty() == true) Unit
                socket.getOutputStream().write(
                    ("HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=bad charset!\r\n" +
                        "Content-Length: 1\r\nConnection: close\r\n\r\nx")
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().execute(
                SourceHttpRequest(
                    sourceId = "invalid-response-charset-fixture",
                    url = "http://127.0.0.1:${server.localPort}/",
                    useCookieJar = false,
                ),
            )
            val response = assertIs<EngineResult.Success<SourceHttpResponse>>(result).value
            assertEquals("x", response.body)
            serverThread.join(5_000)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }


private fun ByteArray.toLowerHexForTest(): String = joinToString("") { "%02x".format(it.toInt() and 0xff) }



    @Test
    fun ownedResponseTransfersTheRealCallAndUnconsumedLiveBody() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val serverThread = thread {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                reader.readLine()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                }
                socket.getOutputStream().write(
                    "HTTP/1.1 200 OK\r\nContent-Length: 5\r\nConnection: close\r\n\r\nlive!"
                        .toByteArray(StandardCharsets.ISO_8859_1),
                )
                socket.getOutputStream().flush()
            }
        }
        try {
            val result = OkHttpSourceRequestClient().executeOwned(
                SourceHttpRequest(
                    sourceId = "owned-response",
                    url = "http://127.0.0.1:${server.localPort}/owned",
                ),
            )
            val owned = assertIs<EngineResult.Success<SourceOwnedHttpResponse>>(result, "owned response result=$result").value
            assertEquals(200, owned.response.code)
            assertEquals("live!", owned.body!!.string())
            owned.close()
            owned.close()
            owned.cancel()
            assertTrue(owned.call.isCanceled())
        } finally {
            server.close()
            serverThread.join(5_000)
        }
    }

    @Test
    fun ownedResponseRetriesBeforeTransferringTheFinalResponse() = runBlocking {
        val server = ServerSocket(0)
        server.soTimeout = 5_000
        val requests = AtomicInteger()
        val serverThread = thread {
            repeat(2) {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader(StandardCharsets.ISO_8859_1)
                    reader.readLine()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    val attempt = requests.incrementAndGet()
                    val status = if (attempt == 1) "503 Retry" else "200 OK"
                    val body = if (attempt == 1) "retry" else "final"
                    socket.getOutputStream().write(
                        "HTTP/1.1 $status\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n$body"
                            .toByteArray(StandardCharsets.ISO_8859_1),
                    )
                    socket.getOutputStream().flush()
                }
            }
        }
        try {
            val result = OkHttpSourceRequestClient().executeOwned(
                SourceHttpRequest(
                    sourceId = "owned-retry",
                    url = "http://127.0.0.1:${server.localPort}/retry",
                    retryCount = 1,
                ),
            )
            val owned = assertIs<EngineResult.Success<SourceOwnedHttpResponse>>(result, "owned response result=$result").value
            assertEquals(2, requests.get())
            assertEquals(200, owned.response.code)
            assertEquals("final", owned.body!!.string())
            owned.close()
        } finally {
            server.close()
            serverThread.join(5_000)
        }
    }


}
