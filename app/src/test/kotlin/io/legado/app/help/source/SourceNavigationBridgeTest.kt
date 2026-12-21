package io.legado.app.help.source

import app.badcat.engine.SourceHttpResponse
import app.badcat.client.runtime.toStrResponse
import io.legado.app.data.entities.BookSource
import kotlin.coroutines.EmptyCoroutineContext
import org.jsoup.HttpStatusException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class SourceNavigationBridgeTest {
    @Test
    fun sourceBoundWrapperReentersEverySourceSensitivePinnedDefaultOnItsOwnReceiver() {
        val methods = SourceNavigationBoundBaseSource::class.java.declaredMethods
            .map { it.name }
            .toSet()
        listOf(
            "getSource", "getSourceNavigationContext", "getBatchContext", "login",
            "refreshExplore", "refreshJSLib", "evalJS", "getHeaderMap", "getLoginInfoMap",
            "evalLoginUiV2", "evalLoginActionV2", "ajax", "ajaxAll", "ajaxTestAll",
            "connect", "get", "head", "post", "webView", "webViewGetSource",
            "webViewGetOverrideUrl", "startBrowser", "startBrowserAwait",
            "getVerificationCode", "downloadFile", "cacheFile", "importScript",
            "cacheContent", "getZipStringContent", "getRarStringContent",
            "get7zStringContent", "getZipByteArrayContent", "getRarByteArrayContent",
            "get7zByteArrayContent", "queryBase64TTF", "queryTTF", "showBrowser",
            "openVideoPlayer", "openUrl",
        ).forEach { method ->
            org.junit.Assert.assertTrue(
                "SourceNavigationBoundBaseSource must override $method so pinned defaults run on the bound receiver",
                method in methods,
            )
        }
    }
    @Test
    fun nestedAjaxHostReceivesTheSourceBoundBaseSourceAndNavigationContext() {
        val original = BookSource(
            bookSourceUrl = "https://nested-host.example/source.json",
            bookSourceName = "Nested host fixture",
        )
        var receivedSource: io.legado.app.data.entities.BaseSource? = null
        val bound = SourceNavigationBoundBaseSource(
            original = original,
            navigationContext = EmptyCoroutineContext,
            sourceNestedAjaxRequest = SourceNestedAjaxRequest { source, urlAndOptions, callTimeoutMillis ->
                receivedSource = source
                assertEquals("/nested", urlAndOptions)
                assertEquals(1_234L, callTimeoutMillis)
                "nested-response"
            },
        )

        // Enter through the real pinned JsExtensions API. Calling the delegated
        // default on 'original' would lose this wrapper and bypass SourceNestedAjaxHost.
        assertEquals("nested-response", bound.ajax("/nested", 1_234L))
        assertSame(bound, receivedSource)
        assertSame(EmptyCoroutineContext, receivedSource?.getSourceNavigationContext())
        assertEquals(io.legado.app.constant.SourceType.book, bound.getSourceType())
        assertEquals(original.getKey(), bound.evalJS("java.getSource().getKey()"))
    }

    @Test
    fun ajaxAllAndAjaxTestAllUseTheSourceBoundBatchHostAndPreserveOrderAndFlags() {
        val original = BookSource(
            bookSourceUrl = "https://nested-batch.example/source.json",
            bookSourceName = "Nested batch fixture",
        )
        var receivedSource: io.legado.app.data.entities.BaseSource? = null
        val bound = SourceNavigationBoundBaseSource(
            original = original,
            navigationContext = EmptyCoroutineContext,
            sourceNestedAjaxBatchRequest = SourceNestedAjaxBatchRequest { source, urls, skipRateLimit, callTimeoutMillis, isTest ->
                receivedSource = source
                assertEquals(listOf("/a", "/b"), urls.toList())
                assertEquals(true, skipRateLimit)
                assertEquals(null, callTimeoutMillis)
                assertEquals(false, isTest)
                urls.map { url ->
                    SourceHttpResponse(statusCode = 200, finalUrl = "https://nested-batch.example${url}", body = url).toStrResponse()
                }.toTypedArray()
            },
        )

        assertEquals(true, bound.hasNestedAjaxBatchHost)
        val responses = bound.ajaxAll(arrayOf("/a", "/b"), true)
        assertSame(bound, receivedSource)
        assertEquals(listOf("/a", "/b"), responses.map { it.body })

        var testBound: SourceNavigationBoundBaseSource? = null
        testBound = SourceNavigationBoundBaseSource(
            original = original,
            navigationContext = EmptyCoroutineContext,
            sourceNestedAjaxBatchRequest = SourceNestedAjaxBatchRequest { source, urls, skipRateLimit, callTimeoutMillis, isTest ->
                assertSame(testBound, source)
                assertEquals(1_234L, callTimeoutMillis)
                assertEquals(true, isTest)
                assertEquals(false, skipRateLimit)
                urls.map { url ->
                    SourceHttpResponse(statusCode = 200, finalUrl = "https://nested-batch.example${url}", body = "test:$url").toStrResponse()
                }.toTypedArray()
            },
        )
        assertEquals(listOf("test:/c"), testBound!!.ajaxTestAll(arrayOf("/c"), 1_234).map { it.body })
    }

    @Test
    fun pinnedJsoupHelpersThrowHttpStatusExceptionForNonSuccessfulHttpResponses() {
        val url = "https://status.example/missing"
        val source = BookSource(bookSourceUrl = "https://status.example/source.json", bookSourceName = "HTTP status fixture")
        val bound = SourceNavigationBoundBaseSource(
            original = source,
            navigationContext = EmptyCoroutineContext,
            sourceJsoupRequest = { _, requestUrl, _, _, _ ->
                SourceHttpResponse(statusCode = 404, finalUrl = requestUrl, statusMessage = "Not Found", body = "missing")
            },
        )
        val failure = assertThrows(HttpStatusException::class.java) {
            bound.get(url, emptyMap<String, String>())
        }
        assertEquals(404, failure.statusCode)
        assertEquals(url, failure.url)
    }

    @Test
    fun pinnedJsoupHelpersReturnRedirectResponsesWhenRedirectFollowingIsDisabled() {
        val url = "https://status.example/redirect"
        val source = BookSource(bookSourceUrl = "https://status.example/source.json", bookSourceName = "HTTP redirect fixture")
        val bound = SourceNavigationBoundBaseSource(
            original = source,
            navigationContext = EmptyCoroutineContext,
            sourceJsoupRequest = { _, requestUrl, _, _, _ ->
                SourceHttpResponse(statusCode = 302, finalUrl = requestUrl, statusMessage = "Found", headers = mapOf("Location" to listOf("/next")), body = "")
            },
        )
        assertEquals(302, bound.get(url, emptyMap<String, String>()).statusCode())
    }
}
) }
            .toSet()
        listOf(
            "evalJS", "getHeaderMap", "getLoginInfoMap", "evalLoginUiV2", "evalLoginActionV2",
            "getSource", "getSourceNavigationContext", "getBatchContext", "login", "refreshExplore", "refreshJSLib",
            "ajax", "ajaxAll", "ajaxTestAll", "connect", "get", "head", "post", "webView",
            "webViewGetSource", "webViewGetOverrideUrl", "startBrowser", "startBrowserAwait",
            "getVerificationCode", "downloadFile", "cacheFile", "importScript", "cacheContent",
            "getZipStringContent", "getRarStringContent", "get7zStringContent",
            "getZipByteArrayContent", "getRarByteArrayContent", "get7zByteArrayContent",
            "queryBase64TTF", "queryTTF", "showBrowser", "openVideoPlayer", "openUrl",
        ).forEach { method ->
            org.junit.Assert.assertTrue(
                "SourceNavigationBoundBaseSource must override $method so pinned defaults run on the bound receiver",
                method in methods,
            )
        }
    }

    @Test
    fun nestedAjaxHostReceivesTheSourceBoundBaseSourceAndNavigationContext() {
        val original = BookSource(
            bookSourceUrl = "https://nested-host.example/source.json",
            bookSourceName = "Nested host fixture",
        )
        var receivedSource: io.legado.app.data.entities.BaseSource? = null
        val bound = SourceNavigationBoundBaseSource(
            original = original,
            navigationContext = EmptyCoroutineContext,
            sourceNestedAjaxRequest = SourceNestedAjaxRequest { source, urlAndOptions, callTimeoutMillis ->
                receivedSource = source
                assertEquals("/nested", urlAndOptions)
                assertEquals(1_234L, callTimeoutMillis)
                "nested-response"
            },
        )

        // Enter through the real pinned JsExtensions API. Calling the delegated
        // default on 'original' would lose this wrapper and bypass SourceNestedAjaxHost.
        assertEquals("nested-response", bound.ajax("/nested", 1_234L))
        assertSame(bound, receivedSource)
        assertSame(EmptyCoroutineContext, receivedSource?.getSourceNavigationContext())
        assertEquals(io.legado.app.constant.SourceType.book, bound.getSourceType())
        assertEquals(original.getKey(), bound.evalJS("java.getSource().getKey()"))
    }

    @Test
    fun ajaxAllAndAjaxTestAllUseTheSourceBoundBatchHostAndPreserveOrderAndFlags() {
        val original = BookSource(
            bookSourceUrl = "https://nested-batch.example/source.json",
            bookSourceName = "Nested batch fixture",
        )
        var receivedSource: io.legado.app.data.entities.BaseSource? = null
        val bound = SourceNavigationBoundBaseSource(
            original = original,
            navigationContext = EmptyCoroutineContext,
            sourceNestedAjaxBatchRequest = SourceNestedAjaxBatchRequest { source, urls, skipRateLimit, callTimeoutMillis, isTest ->
                receivedSource = source
                assertEquals(listOf("/a", "/b"), urls.toList())
                assertEquals(true, skipRateLimit)
                assertEquals(null, callTimeoutMillis)
                assertEquals(false, isTest)
                urls.map { url ->
                    SourceHttpResponse(statusCode = 200, finalUrl = "https://nested-batch.example${url}", body = url).toStrResponse()
                }.toTypedArray()
            },
        )

        assertEquals(true, bound.hasNestedAjaxBatchHost)
        val responses = bound.ajaxAll(arrayOf("/a", "/b"), true)
        assertSame(bound, receivedSource)
        assertEquals(listOf("/a", "/b"), responses.map { it.body })

        var testBound: SourceNavigationBoundBaseSource? = null
        testBound = SourceNavigationBoundBaseSource(
            original = original,
            navigationContext = EmptyCoroutineContext,
            sourceNestedAjaxBatchRequest = SourceNestedAjaxBatchRequest { source, urls, skipRateLimit, callTimeoutMillis, isTest ->
                assertSame(testBound, source)
                assertEquals(1_234L, callTimeoutMillis)
                assertEquals(true, isTest)
                assertEquals(false, skipRateLimit)
                urls.map { url ->
                    SourceHttpResponse(statusCode = 200, finalUrl = "https://nested-batch.example${url}", body = "test:$url").toStrResponse()
                }.toTypedArray()
            },
        )
        assertEquals(listOf("test:/c"), testBound!!.ajaxTestAll(arrayOf("/c"), 1_234).map { it.body })
    }

    @Test
    fun pinnedJsoupHelpersThrowHttpStatusExceptionForNonSuccessfulHttpResponses() {
        val url = "https://status.example/missing"
        val source = BookSource(bookSourceUrl = "https://status.example/source.json", bookSourceName = "HTTP status fixture")
        val bound = SourceNavigationBoundBaseSource(
            original = source,
            navigationContext = EmptyCoroutineContext,
            sourceJsoupRequest = { _, requestUrl, _, _, _ ->
                SourceHttpResponse(statusCode = 404, finalUrl = requestUrl, statusMessage = "Not Found", body = "missing")
            },
        )
        val failure = assertThrows(HttpStatusException::class.java) {
            bound.get(url, emptyMap<String, String>())
        }
        assertEquals(404, failure.statusCode)
        assertEquals(url, failure.url)
    }

    @Test
    fun pinnedJsoupHelpersReturnRedirectResponsesWhenRedirectFollowingIsDisabled() {
        val url = "https://status.example/redirect"
        val source = BookSource(bookSourceUrl = "https://status.example/source.json", bookSourceName = "HTTP redirect fixture")
        val bound = SourceNavigationBoundBaseSource(
            original = source,
            navigationContext = EmptyCoroutineContext,
            sourceJsoupRequest = { _, requestUrl, _, _, _ ->
                SourceHttpResponse(statusCode = 302, finalUrl = requestUrl, statusMessage = "Found", headers = mapOf("Location" to listOf("/next")), body = "")
            },
        )
        assertEquals(302, bound.get(url, emptyMap<String, String>()).statusCode())
    }
}
