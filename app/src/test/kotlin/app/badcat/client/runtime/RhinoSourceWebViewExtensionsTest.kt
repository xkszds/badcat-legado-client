package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.EmptyCoroutineContext

class RhinoSourceWebViewExtensionsTest {
    private fun bridge(
        capture: (SourceWebViewRequest) -> Unit,
    ) = RhinoSafeSourceJavaExtensions(
        sourceId = "source-webview",
        sourceTag = "测试书源",
        store = InMemorySourceScriptKeyValueStore,
        webViewUserAgent = "Badcat-Test-UA",
        evaluationCoroutineContext = EmptyCoroutineContext,
        webViewExecutor = { request ->
            capture(request)
            SourceWebViewResponse(
                requestedUrl = request.url,
                finalUrl = request.url,
                body = "webview-result",
            )
        },
    )

    @Test
    fun webViewDefaultOverloadUsesPinnedDefaultCachePolicy() {
        var captured: SourceWebViewRequest? = null
        val result = bridge { captured = it }.webView(
            "<html><body>fixture</body></html>",
            "https://reader.example/book/1",
            "document.body.innerText",
        )

        assertEquals("webview-result", result)
        val request = requireNotNull(captured)
        assertEquals("source-webview", request.sourceId)
        assertEquals("测试书源", request.sourceName)
        assertEquals("https://reader.example/book/1", request.url)
        assertEquals("document.body.innerText", request.javascript)
        assertEquals("Badcat-Test-UA", request.userAgent)
        assertFalse(request.cacheFirst)
        assertEquals(0L, request.delayMillis)
        assertEquals(60_000L, request.timeoutMillis)
    }

    @Test
    fun webViewGetSourceSixArgumentOverloadPreservesRegexCacheAndDelay() {
        var captured: SourceWebViewRequest? = null
        val result = bridge { captured = it }.webViewGetSource(
            null,
            "https://reader.example/list",
            "document.title",
            "https://cdn\\.example/.*\\.m3u8",
            true,
            1_250L,
        )

        assertEquals("webview-result", result)
        val request = requireNotNull(captured)
        assertEquals("https://cdn\\.example/.*\\.m3u8", request.sourceRegex)
        assertTrue(request.cacheFirst)
        assertEquals(1_250L, request.delayMillis)
        assertEquals(null, request.overrideUrlRegex)
    }

    @Test
    fun webViewGetOverrideUrlFourArgumentOverloadUsesPinnedDefaults() {
        var captured: SourceWebViewRequest? = null
        bridge { captured = it }.webViewGetOverrideUrl(
            null,
            "https://reader.example/start",
            null,
            "https://reader\\.example/redirect/.*",
        )

        val request = requireNotNull(captured)
        assertEquals("https://reader\\.example/redirect/.*", request.overrideUrlRegex)
        assertFalse(request.cacheFirst)
        assertEquals(0L, request.delayMillis)
    }


    @Test
    fun startBrowserForwardsSourceIdentityAndHtmlToHost() {
        var captured: SourceBrowserRequest? = null
        val extension = RhinoSafeSourceJavaExtensions(
            sourceId = "source-webview",
            sourceTag = "测试书源",
            store = InMemorySourceScriptKeyValueStore,
            sourceType = 2,
            webViewUserAgent = "Badcat-Test-UA",
            evaluationCoroutineContext = EmptyCoroutineContext,
            browserLauncher = { captured = it },
        )

        extension.startBrowser(
            "https://reader.example/verify",
            "验证页面",
            "<html>challenge</html>",
        )

        val request = requireNotNull(captured)
        assertEquals("source-webview", request.sourceId)
        assertEquals("测试书源", request.sourceName)
        assertEquals(2, request.sourceType)
        assertEquals("https://reader.example/verify", request.url)
        assertEquals("<html>challenge</html>", request.html)
        assertEquals("Badcat-Test-UA", request.userAgent)
    }

    @Test
    fun startBrowserAwaitRefetchesThroughInjectedSourceTransport() {
        var browserRequest: SourceBrowserRequest? = null
        var refetchedUrl: String? = null
        val extension = RhinoSafeSourceJavaExtensions(
            sourceId = "source-webview",
            sourceTag = "测试书源",
            store = InMemorySourceScriptKeyValueStore,
            evaluationCoroutineContext = EmptyCoroutineContext,
            browserAwaiter = { request ->
                browserRequest = request
                SourceBrowserResult.Refetch()
            },
            browserRefetcher = { url ->
                refetchedUrl = url
                SourceWebViewResponse(url, "https://reader.example/final", "fresh-body", true)
            },
        )

        val response = extension.startBrowserAwait(
            "https://reader.example/start",
            "验证页面",
            true,
            null,
        )

        assertEquals("https://reader.example/start", browserRequest?.url)
        assertTrue(browserRequest?.refetchAfterSuccess == true)
        assertEquals("https://reader.example/start", refetchedUrl)
        assertEquals("https://reader.example/final", response.url)
        assertEquals("fresh-body", response.body)
        assertEquals(200, response.code())
        assertEquals(302, response.raw().priorResponse?.code)
        assertEquals("https://reader.example/start", response.raw().priorResponse?.request?.url.toString())
    }

    @Test
    fun imageCaptchaReturnsTheUserEnteredValue() {
        var requested: SourceVerificationCodeRequest? = null
        val extension = RhinoSafeSourceJavaExtensions(
            sourceId = "source-webview",
            sourceTag = "测试书源",
            store = InMemorySourceScriptKeyValueStore,
            sourceType = 2,
            evaluationCoroutineContext = EmptyCoroutineContext,
            verificationCodeRequester = { request ->
                requested = request
                "8K2P"
            },
        )

        assertEquals("8K2P", extension.getVerificationCode("https://reader.example/captcha.png"))
        assertEquals("https://reader.example/captcha.png", requested?.imageUrl)
        assertEquals("source-webview", requested?.sourceId)
        assertEquals(2, requested?.sourceType)
    }

    @Test
    fun startBrowserRespectsTheInjectedSourceUiGate() {
        var launched = false
        val extension = RhinoSafeSourceJavaExtensions(
            sourceId = "source-webview",
            store = InMemorySourceScriptKeyValueStore,
            evaluationCoroutineContext = EmptyCoroutineContext,
            sourceUiNavigationAllowed = { false },
            browserLauncher = { launched = true },
        )

        extension.startBrowser("https://reader.example/verify", "验证")
        assertFalse(launched)
    }


    @Test
    fun startBrowserAwaitResponseUsesPinnedStrResponseObject() {
        val extension = RhinoSafeSourceJavaExtensions(
            sourceId = "source-webview",
            sourceTag = "测试书源",
            store = InMemorySourceScriptKeyValueStore,
            evaluationCoroutineContext = EmptyCoroutineContext,
            browserAwaiter = {
                SourceBrowserResult.Response(
                    url = "https://reader.example/verified",
                    body = "<html>verified</html>",
                )
            },
        )

        val response = extension.startBrowserAwait(
            "https://reader.example/start",
            "验证页面",
            false,
            null,
        )

        assertEquals("https://reader.example/verified", response.url)
        assertEquals("<html>verified</html>", response.body)
        assertEquals(200, response.code())
        assertTrue(response.isSuccessful())
    }

    @Test
    fun sourceWebViewResponseMapsRedirectAndHttpMetadataToPinnedStrResponse() {
        val response = SourceWebViewResponse(
            requestedUrl = "https://reader.example/start",
            finalUrl = "https://reader.example/final",
            body = "final body",
            redirected = true,
            statusCode = 200,
            statusMessage = "OK",
            headers = mapOf("Content-Type" to listOf("text/html")),
            callTime = 321,
        ).toStrResponse()

        assertEquals("https://reader.example/final", response.url)
        assertEquals("final body", response.body)
        assertEquals("text/html", response.headers().get("Content-Type"))
        assertEquals(321, response.callTime())
        assertEquals(302, response.raw().priorResponse?.code)
    }

    @Test
    fun sourceWebViewRequestRejectsUnsafeSchemesAndUnboundedInputs() {
        val unsafeUrl = runCatching {
            SourceWebViewRequest(
                sourceId = "source",
                sourceName = "source",
                url = "file:///data/data/private.html",
                html = null,
                javascript = null,
                userAgent = "ua",
            )
        }.exceptionOrNull()
        assertTrue(unsafeUrl is IllegalArgumentException)

        val invalidDelay = runCatching {
            SourceWebViewRequest(
                sourceId = "source",
                sourceName = "source",
                url = "https://reader.example/",
                html = null,
                javascript = null,
                userAgent = "ua",
                delayMillis = 60_001L,
            )
        }.exceptionOrNull()
        assertTrue(invalidDelay is IllegalArgumentException)
    }
}
