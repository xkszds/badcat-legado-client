package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RhinoSafeSourceJavaExtensionsHttpOverloadTest {
    @Test
    fun directHttpTimeoutOverloadsForwardMethodAndTimeout() {
        val calls = mutableListOf<Triple<String, String, Long>>()
        val extensions = RhinoSafeSourceJavaExtensions(
            sourceId = "timeout-overloads",
            store = InMemorySourceScriptKeyValueStore,
            httpRequestWithTimeout = { method, url, _, _, timeout ->
                calls += Triple(method, url, timeout)
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "ok",
                )
            },
        )

        extensions.get("https://example.test/get", emptyMap<String, String>(), 101)
        extensions.head("https://example.test/head", emptyMap<String, String>(), 202)
        extensions.post("https://example.test/post", "body", emptyMap<String, String>(), 303)

        assertEquals(
            listOf(
                Triple("GET", "https://example.test/get", 101L),
                Triple("HEAD", "https://example.test/head", 202L),
                Triple("POST", "https://example.test/post", 303L),
            ),
            calls,
        )
    }

    @Test
    fun jsonHeaderValuesUsePinnedGsonMapStringification() {
        val capturedHeaders = linkedMapOf<String, String>()
        val extensions = RhinoSafeSourceJavaExtensions(
            sourceId = "json-header-values",
            store = InMemorySourceScriptKeyValueStore,
            httpRequestWithTimeout = { _, url, _, headers, _ ->
                capturedHeaders.putAll(headers)
                SourceHttpResponse(statusCode = 200, finalUrl = url, body = "ok")
            },
        )

        extensions.get(
            "https://example.test/json-headers",
            """{"X-Nested":{"enabled":true},"X-Array":["a","b"],"X-Number":3}""",
        )

        assertEquals(
            mapOf(
                "X-Nested" to "{enabled=true}",
                "X-Array" to "[a, b]",
                "X-Number" to "3",
            ),
            capturedHeaders.filterKeys { it.startsWith("X-") },
        )
        assertTrue(capturedHeaders.containsKey("Accept-Encoding"))
        assertTrue(capturedHeaders.containsKey("User-Agent"))
    }

    @Test
    fun jsonHeaderNullValuesKeepPinnedValidation() {
        val extensions = RhinoSafeSourceJavaExtensions(
            sourceId = "null-json-header",
            store = InMemorySourceScriptKeyValueStore,
        )

        try {
            extensions.get("https://example.test/null-header", """{"X-Null":null}""")
            throw AssertionError("null header values must be rejected")
        } catch (expected: IllegalArgumentException) {
            assertEquals("Request header names and values cannot be null", expected.message)
        }
    }
    @Test
    fun ajaxTestAllMapsNetworkFailuresToPinnedCallTimeCodesAndPreservesHttpStatuses() {
        val failures = linkedMapOf(
            "https://test.example/socket-timeout" to java.net.SocketTimeoutException("socket timeout"),
            "https://test.example/dns" to java.net.UnknownHostException("unknown host"),
            "https://test.example/connect" to java.net.ConnectException("connection refused"),
            "https://test.example/socket" to java.net.SocketException("socket reset"),
            "https://test.example/tls" to javax.net.ssl.SSLException("tls failure"),
            "https://test.example/interrupted-timeout" to java.io.InterruptedIOException("timeout"),
            "https://test.example/interrupted" to java.io.InterruptedIOException("interrupted"),
            "https://test.example/other" to java.io.IOException("other failure"),
        )
        val statusUrl = "https://test.example/server-error"
        val urls = (failures.keys + statusUrl).toTypedArray()
        val extensions = RhinoSafeSourceJavaExtensions(
            sourceId = "ajax-test-error-codes",
            store = InMemorySourceScriptKeyValueStore,
            httpRequestWithTimeout = { _, url, _, _, timeout ->
                assertEquals(4321L, timeout)
                if (url == statusUrl) {
                    SourceHttpResponse(
                        statusCode = 503,
                        finalUrl = url,
                        body = "server error",
                        statusMessage = "Service Unavailable",
                        callTime = 73,
                    )
                } else {
                    throw failures.getValue(url)
                }
            },
        )

        val responses = extensions.ajaxTestAll(urls, 4321)

        assertEquals(listOf(-2, -3, -4, -5, -6, -1, -7, -7, 73), responses.map { it.callTime() })
        assertEquals(List(8) { 200 } + 503, responses.map { it.code() })
        assertEquals(List(8) { "OK" } + "Service Unavailable", responses.map { it.message() })
        assertEquals(
            listOf("socket timeout", "unknown host", "connection refused", "socket reset", "tls failure",
                "timeout", "interrupted", "other failure", "server error"),
            responses.map { it.body() },
        )
        assertEquals(urls.toList(), responses.map { it.url() })
    }

    @Test
    fun ajaxAllStillPropagatesTransportFailuresInsteadOfReturningTestModeStrResponse() {
        val failure = java.net.SocketTimeoutException("socket timeout")
        val extensions = RhinoSafeSourceJavaExtensions(
            sourceId = "ajax-all-error-propagation",
            store = InMemorySourceScriptKeyValueStore,
            httpRequest = { _, _, _, _ -> throw failure },
        )

        try {
            extensions.ajaxAll(arrayOf("https://test.example/socket-timeout"))
            throw AssertionError("ajaxAll must propagate non-test transport errors")
        } catch (actual: Throwable) {
            assertEquals(failure, actual)
        }
    }

}
