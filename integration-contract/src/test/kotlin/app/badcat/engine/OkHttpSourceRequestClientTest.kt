package app.badcat.engine

import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.Request
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import java.net.ServerSocket
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

class OkHttpSourceRequestClientTest {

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
    fun defaultTimeoutsBoundConnectReadAndWholeCall() {
        val client = OkHttpSourceRequestClient().clientFor(
            SourceHttpRequest(sourceId = "default-timeout-fixture", url = "https://reader.example/"),
        )
        assertEquals(20_000, client.connectTimeoutMillis)
        assertEquals(45_000, client.readTimeoutMillis)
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

        assertEquals(timeoutMillis.toInt(), client.connectTimeoutMillis)
        assertEquals(timeoutMillis.toInt(), client.readTimeoutMillis)
        assertEquals(timeoutMillis.toInt(), client.writeTimeoutMillis)
        assertEquals(timeoutMillis.toInt(), client.callTimeoutMillis)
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
        assertTrue(!isSameRegistrableDomain("https://reader.example.com./", "https://reader.example.com/".toHttpUrl()))
    }

    @Test
    fun crossSiteRedirectHopDropsOnlyAutomaticCredentialsAndRestoresExplicitHeaders() {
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
        )
        val firstHop = applySourceLoginHeaders(
            Request.Builder().url("https://reader.example.com/start").build(),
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
        assertEquals("Basic explicitly-configured", redirected.header("Authorization"))
        assertEquals(null, redirected.header("Cookie"))
        assertEquals(null, redirected.header("X-Session"))
        assertEquals("text/html", redirected.header("Accept"))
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

}
