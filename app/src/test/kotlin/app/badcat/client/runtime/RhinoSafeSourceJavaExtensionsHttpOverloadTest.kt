package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.junit.Assert.assertEquals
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
            capturedHeaders,
        )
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
}
