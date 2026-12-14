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
}
