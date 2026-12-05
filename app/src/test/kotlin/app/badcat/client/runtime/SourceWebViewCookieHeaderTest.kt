package app.badcat.client.runtime

import app.badcat.client.sourcePhotoRequestContext
import app.badcat.engine.BookSource

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl

class SourceWebViewCookieHeaderTest {
    @Test
    fun concurrentCookieCallbacksKeepTheFirstBaselineForEachUrl() {
        val baselines = java.util.concurrent.ConcurrentHashMap<String, Triple<String, String, Long>>()
        val sourceReads = java.util.concurrent.atomic.AtomicInteger()
        val webViewReads = java.util.concurrent.atomic.AtomicInteger()
        val start = java.util.concurrent.CountDownLatch(1)
        val pool = java.util.concurrent.Executors.newFixedThreadPool(2)
        try {
            val first = pool.submit<Triple<String, String, Long>> {
                start.await()
                recordSourceWebViewCookieBaseline(
                    baselines,
                    "https://example.com/",
                    { sourceReads.incrementAndGet(); "sid=source" },
                    { webViewReads.incrementAndGet(); "sid=webview-first" },
                    { 1L },
                )
            }
            val second = pool.submit<Triple<String, String, Long>> {
                start.await()
                recordSourceWebViewCookieBaseline(
                    baselines,
                    "https://example.com/",
                    { sourceReads.incrementAndGet(); "sid=source-later" },
                    { webViewReads.incrementAndGet(); "sid=webview-later" },
                    { 2L },
                )
            }
            start.countDown()
            val firstResult = first.get()
            val secondResult = second.get()
            assertEquals(firstResult, secondResult)
            assertEquals(1, sourceReads.get())
            assertEquals(1, webViewReads.get())
            assertEquals(firstResult, baselines["https://example.com/"])
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun webViewAdditionalHeadersStripLegadoOptionsAndBrowserManagedHeaders() {
        val filtered = sourceWebViewAdditionalHeaders(
            linkedMapOf(
                "X-Source-Token" to "keep",
                "User-Agent" to "source-agent",
                "cOoKiEjAr" to "1",
                "PrOxY" to "http://user:secret@proxy.example",
                "Cookie" to "sid=source",
                "Host" to "example.org",
                "Content-Length" to "123",
                "Connection" to "keep-alive",
                "Proxy-Authorization" to "secret",
                "Sec-WebSocket-Key" to "key",
            ),
        )
        assertEquals(
            linkedMapOf("X-Source-Token" to "keep", "Cookie" to "sid=source"),
            filtered,
        )
    }

    @Test
    fun cookieSyncedNavigationReplayDropsCookieAndBrowserManagedHeaders() {
        val filtered = sourceWebViewNavigationReplayHeaders(
            linkedMapOf(
                "X-First" to "one",
                "User-Agent" to "browser-agent",
                "CookieJar" to "internal",
                "proxy" to "http://proxy.example",
                "Cookie" to "sid=already-synced",
                "Host" to "example.org",
                "Connection" to "keep-alive",
                "Proxy-Authorization" to "secret",
                "Sec-WebSocket-Key" to "key",
                "X-Second" to "two",
            ),
        )
        assertEquals(linkedMapOf("X-First" to "one", "X-Second" to "two"), filtered)
    }

    @Test
    fun webViewAdditionalHeaderFilteringPreservesCustomHeaderOrder() {
        val filtered = sourceWebViewAdditionalHeaders(
            linkedMapOf(
                "X-First" to "one",
                "CookieJar" to "1",
                "X-Second" to "two",
                "proxy" to "http://proxy.example",
                "X-Third" to "three",
            ),
        )
        assertEquals(listOf("X-First", "X-Second", "X-Third"), filtered.keys.toList())
    }

    @Test
    fun sourcePhotoContextFiltersInternalOptionsAndMovesExplicitCookieToCookieJar() {
        val source = BookSource(
            id = "source-id",
            name = "Source",
            baseUrl = "https://example.org",
            header = """{"CookieJar":"1","proxy":"http://proxy.example","X-Source":"kept"}""",
        )
        val context = sourcePhotoRequestContext(
            source = source,
            cookieJarHeader = "sid=jar",
            storedLoginHeader = """{"Cookie":"sid=login; extra=one","User-Agent":"source-agent","proxy":"http://login-proxy"}""",
            defaultUserAgent = "default-agent",
        )
        assertEquals(mapOf("X-Source" to "kept"), context.headers)
        assertEquals("sid=login; extra=one", context.cookieHeader)
        assertEquals("source-agent", context.userAgent)
    }

    @Test
    fun splitsCookiePairsAndPreservesAdditionalEqualsInValues() {
        assertEquals(
            listOf("session=abc", "token=part=two==", "theme=dark"),
            parseSourceWebViewCookiePairs("session=abc; token=part=two==; theme=dark"),
        )
    }

    @Test
    fun blankCookieHeaderProducesNoCookieWrites() {
        assertEquals(emptyList<String>(), parseSourceWebViewCookiePairs(""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun malformedCookiePairIsRejectedInsteadOfSilentlyDropped() {
        parseSourceWebViewCookiePairs("session=abc; malformed; theme=dark")
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidCookieNameIsRejected() {
        parseSourceWebViewCookiePairs("bad name=value")
    }

    @Test(expected = IllegalArgumentException::class)
    fun cookieHeaderWithTooManyPairsIsRejected() {
        parseSourceWebViewCookiePairs((1..129).joinToString(";") { "c$it=v" })
    }

    @Test
    fun cookieDeltaOnlyWritesChangedValuesAndRemovesExpiredSourceKeys() {
        val delta = diffSourceWebViewCookieHeaders(
            sourceBefore = "sid=old; expired=gone",
            webViewBefore = "sid=old; expired=gone; other=unrelated",
            webViewAfter = "sid=new; other=unrelated; fresh=created",
        )
        assertEquals(mapOf("sid" to "new", "fresh" to "created"), delta.upserts)
        assertEquals(setOf("expired"), delta.removedKeys)
    }

    @Test
    fun sourceCookieHeaderCreatesHostScopedRootPathCookiesAndPreservesEmbeddedEquals() {
        val url = "https://example.com/reader/chapter/1".toHttpUrl()
        val cookies = sourceWebViewCookies(url, "sid=one=two; theme=dark")
        assertEquals(2, cookies.size)
        assertEquals("one=two", cookies.single { it.name == "sid" }.value)
        assertTrue(cookies.all { it.domain == "example.com" && it.path == "/" && it.matches(url) })
    }

    @Test
    fun redirectResponseCookiesKeepDomainPathAndSecureMatching() {
        val baselines = linkedMapOf<String, Triple<String, String, Long>>()
        val webCookies = mutableListOf<Cookie>()
        fun webHeader(target: String): String {
            val url = target.toHttpUrl()
            return webCookies.filter { it.matches(url) && it.expiresAt > System.currentTimeMillis() }
                .joinToString("; ") { "${it.name}=${it.value}" }
        }
        fun record(target: String) {
            if (!baselines.containsKey(target)) {
                baselines[target] = Triple("sid=source", webHeader(target), System.currentTimeMillis())
            }
        }
        val jar = SourceWebViewCookieJar(
            cookieBaselines = baselines,
            sourceCookieSnapshot = { "sid=source" },
            webViewCookieReader = ::webHeader,
            webViewCookieWriter = { target, setCookie ->
                val url = target.toHttpUrl()
                val cookie = requireNotNull(Cookie.parse(url, setCookie))
                webCookies.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
                if (cookie.expiresAt > System.currentTimeMillis()) webCookies += cookie
            },
            recordCookieBaseline = ::record,
        )
        val cookie = Cookie.Builder()
            .name("session")
            .value("redirect")
            .domain("example.com")
            .path("/private")
            .secure()
            .build()
        jar.saveFromResponse("https://example.com/start".toHttpUrl(), listOf(cookie))

        val secureMatch = jar.loadForRequest("https://example.com/private/chapter".toHttpUrl())
        assertEquals("redirect", secureMatch.single { it.name == "session" }.value)
        val insecureMismatch = jar.loadForRequest("http://example.com/private/chapter".toHttpUrl())
        assertTrue(insecureMismatch.none { it.name == "session" })
        val pathMismatch = jar.loadForRequest("https://example.com/public/chapter".toHttpUrl())
        assertTrue(pathMismatch.none { it.name == "session" })
    }

    @Test
    fun mergeSourceCookieHeaderExcludesUnchangedProcessCookiesAndKeepsSourceValues() {
        assertEquals(
            "sid=new; stable=source; fresh=created",
            mergeSourceWebViewCookieHeaders(
                sourceBefore = "sid=old; stable=source",
                webViewBefore = "sid=old; stable=source; thirdParty=untouched",
                webViewAfter = "sid=new; stable=source; thirdParty=untouched; fresh=created",
            ),
        )
    }

    @Test
    fun cookieDeltaDoesNotImportUnchangedProcessCookies() {
        val delta = diffSourceWebViewCookieHeaders(
            sourceBefore = "sid=source",
            webViewBefore = "sid=source; thirdParty=untouched",
            webViewAfter = "sid=source; thirdParty=untouched",
        )
        assertEquals(emptyMap<String, String>(), delta.upserts)
        assertEquals(emptySet<String>(), delta.removedKeys)
    }

    @Test(expected = IllegalArgumentException::class)
    fun oversizedCookieHeaderIsRejected() {
        parseSourceWebViewCookiePairs("x=" + "a".repeat(16_384))
    }

    @Test
    fun webViewCookieImportUsesThePinnedOriginRootForDeepPageUrls() {
        assertEquals(
            "https://example.com",
            sourceWebViewCookieBaseUrl("https://example.com/login/deep/page?next=%2Freader#form"),
        )
        assertEquals(
            "http://example.com:8080",
            sourceWebViewCookieBaseUrl("http://example.com:8080/account/login?from=reader"),
        )
        assertEquals(
            "https://example.com",
            sourceWebViewCookieBaseUrl("https://example.com/login@js:'data:text/html'"),
        )
        assertEquals(
            "https://example.com",
            sourceWebViewCookieBaseUrl("https://example.com/login@JS:'data:text/html'"),
        )
    }

    @Test
    fun webViewCookieImportRejectsNonHttpAndMalformedUrls() {
        assertEquals(null, sourceWebViewCookieBaseUrl("javascript:alert(1)"))
        assertEquals(null, sourceWebViewCookieBaseUrl("file:///tmp/login.html"))
        assertEquals(null, sourceWebViewCookieBaseUrl("not a URL"))
    }

    @Test
    fun newSourceSessionClearsBeforeSeedingAndNavigation() {
        val events = mutableListOf<String>()
        val port = object : SourceWebViewCookieSessionPort {
            override fun clearSessionCookies(onComplete: () -> Unit) {
                events += "clear"
                onComplete()
            }

            override fun seedCookies(
                url: String,
                cookieHeader: String,
                onComplete: () -> Unit,
                onFailure: (Throwable) -> Unit,
            ) {
                events += "seed:$url:$cookieHeader"
                onComplete()
            }
        }

        prepareSourceWebViewCookieSession(
            port = port,
            url = "https://example.com/deep/login",
            cookieHeader = "sid=source",
            onComplete = { events += "navigate" },
            onFailure = { events += "failure:${it.message}" },
        )

        assertEquals(
            listOf("clear", "seed:https://example.com/deep/login:sid=source", "navigate"),
            events,
        )
    }

    @Test
    fun newSourceSessionClearsEvenWhenCookieHeaderIsBlank() {
        val events = mutableListOf<String>()
        val port = object : SourceWebViewCookieSessionPort {
            override fun clearSessionCookies(onComplete: () -> Unit) {
                events += "clear"
                onComplete()
            }

            override fun seedCookies(
                url: String,
                cookieHeader: String,
                onComplete: () -> Unit,
                onFailure: (Throwable) -> Unit,
            ) {
                events += "seed"
                onComplete()
            }
        }

        prepareSourceWebViewCookieSession(
            port = port,
            url = "https://example.com/",
            cookieHeader = "",
            onComplete = { events += "navigate" },
            onFailure = { events += "failure" },
        )

        assertEquals(listOf("clear", "navigate"), events)
    }

    @Test
    fun newSourceSessionDoesNotNavigateWhenCookieSeedingFails() {
        val events = mutableListOf<String>()
        val port = object : SourceWebViewCookieSessionPort {
            override fun clearSessionCookies(onComplete: () -> Unit) {
                events += "clear"
                onComplete()
            }

            override fun seedCookies(
                url: String,
                cookieHeader: String,
                onComplete: () -> Unit,
                onFailure: (Throwable) -> Unit,
            ) {
                events += "seed"
                onFailure(IllegalStateException("seed failed"))
            }
        }

        prepareSourceWebViewCookieSession(
            port = port,
            url = "https://example.com/",
            cookieHeader = "sid=source",
            onComplete = { events += "navigate" },
            onFailure = { events += "failure:${it.message}" },
        )

        assertEquals(listOf("clear", "seed", "failure:seed failed"), events)
    }

    @Test
    fun newSourceSessionWaitsForAsynchronousCookieClearBeforeSeeding() {
        val events = mutableListOf<String>()
        var completeClear: (() -> Unit)? = null
        val port = object : SourceWebViewCookieSessionPort {
            override fun clearSessionCookies(onComplete: () -> Unit) {
                events += "clear-start"
                completeClear = onComplete
            }

            override fun seedCookies(
                url: String,
                cookieHeader: String,
                onComplete: () -> Unit,
                onFailure: (Throwable) -> Unit,
            ) {
                events += "seed"
                onComplete()
            }
        }

        prepareSourceWebViewCookieSession(
            port = port,
            url = "https://example.com/",
            cookieHeader = "sid=source",
            onComplete = { events += "navigate" },
            onFailure = { events += "failure" },
        )
        assertEquals(listOf("clear-start"), events)

        completeClear?.invoke()

        assertEquals(listOf("clear-start", "seed", "navigate"), events)
    }

    @Test
    fun newSourceSessionDoesNotSeedOrNavigateWhenSessionClearThrows() {
        val events = mutableListOf<String>()
        val port = object : SourceWebViewCookieSessionPort {
            override fun clearSessionCookies(onComplete: () -> Unit) {
                events += "clear"
                throw IllegalStateException("clear failed")
            }

            override fun seedCookies(
                url: String,
                cookieHeader: String,
                onComplete: () -> Unit,
                onFailure: (Throwable) -> Unit,
            ) {
                events += "seed"
                onComplete()
            }
        }

        prepareSourceWebViewCookieSession(
            port = port,
            url = "https://example.com/",
            cookieHeader = "sid=source",
            onComplete = { events += "navigate" },
            onFailure = { events += "failure:${it.message}" },
        )

        assertEquals(listOf("clear", "failure:clear failed"), events)
    }
}
