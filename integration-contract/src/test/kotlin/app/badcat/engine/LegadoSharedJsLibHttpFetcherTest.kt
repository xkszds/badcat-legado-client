package app.badcat.engine

import okhttp3.Interceptor
import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.nio.charset.Charset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertFailsWith

class LegadoSharedJsLibHttpFetcherTest {
    @Test
    fun usesPinnedDefaultHeadersWithoutLoadingOrSavingCookiesAndReturnsErrorBodies() {
        var observed: Request? = null
        val fetcher = LegadoSharedJsLibHttpFetcher(
            userAgentProvider = { "Pinned-Test-UA" },
            additionalInterceptors = {
                listOf(Interceptor { chain ->
                    observed = chain.request()
                    Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                        .code(503).message("Service Unavailable")
                        .body("remote-js-lib".toResponseBody("text/plain; charset=UTF-8".toMediaType()))
                        .build()
                })
            },
        )
        assertEquals("remote-js-lib", fetcher.fetch("https://js.example.test/lib.js"))
        val request = requireNotNull(observed)
        assertEquals("Pinned-Test-UA", request.header("User-Agent"))
        assertEquals("300", request.header("Keep-Alive"))
        assertEquals("Keep-Alive", request.header("Connection"))
        assertEquals("no-cache", request.header("Cache-Control"))
        assertNull(request.header("Cookie"))
        assertNull(request.header("CookieJar"))
    }

    @Test
    fun decodesHtmlMetaCharsetWhenResponseHasNoCharset() {
        val html = """<html><head><meta charset="GBK"></head><body>猫</body></html>"""
        val bytes = html.toByteArray(Charset.forName("GBK"))
        val fetcher = LegadoSharedJsLibHttpFetcher(additionalInterceptors = {
            listOf(Interceptor { chain ->
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(200).message("OK")
                    .body(bytes.toResponseBody("text/html".toMediaType())).build()
            })
        })
        assertEquals(html, fetcher.fetch("https://js.example.test/gbk.js"))
    }

    @Test
    fun injectedCharsetDetectorIsUsedAsFinalFallback() {
        val expected = "café"
        val bytes = expected.toByteArray(Charset.forName("windows-1252"))
        var detectorCalls = 0
        val fetcher = LegadoSharedJsLibHttpFetcher(
            responseCharsetDetector = { detectorCalls++; "windows-1252" },
            additionalInterceptors = {
                listOf(Interceptor { chain ->
                    Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                        .code(200).message("OK")
                        .body(bytes.toResponseBody("text/plain".toMediaType())).build()
                })
            },
        )
        assertEquals(expected, fetcher.fetch("https://js.example.test/icu.js"))
        assertEquals(1, detectorCalls)
    }

    @Test
    fun normalizesNonIoInterceptorFailuresToIOExceptionLikePinnedHttpHelper() {
        val fetcher = LegadoSharedJsLibHttpFetcher(
            additionalInterceptors = {
                listOf(Interceptor { throw IllegalStateException("unexpected interceptor failure") })
            },
        )
        val failure = assertFailsWith<IOException> {
            fetcher.fetch("https://js.example.test/failure.js")
        }
        assertEquals("unexpected interceptor failure", failure.cause?.message)
    }
}
