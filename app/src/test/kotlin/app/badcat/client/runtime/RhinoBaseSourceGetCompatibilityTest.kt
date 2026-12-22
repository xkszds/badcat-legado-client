package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.junit.Assert.assertEquals
import org.junit.Test

class RhinoBaseSourceGetCompatibilityTest {
    @Test
    fun oneArgumentGetReadsBaseSourceKeyAndNeverGuessesHttpFromUrlShape() {
        val source = RhinoSourceLoginExtensions(
            sourceId = "base-source-get",
            store = InMemorySourceLoginSessionStore,
            sourceKeyValueStore = InMemorySourceScriptKeyValueStore,
        )
        val urlLikeKey = "https://example.test/value"
        source.put(urlLikeKey, "stored-value")
        var httpCalls = 0
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "base-source-get",
            store = InMemorySourceScriptKeyValueStore,
            httpRequest = { _, url, _, _ ->
                httpCalls++
                SourceHttpResponse(statusCode = 200, finalUrl = url, body = "network-value")
            },
            sourceContextProvider = { source },
        )

        assertEquals("stored-value", java.get(urlLikeKey))
        assertEquals("", java.get("missing"))
        assertEquals(0, httpCalls)
    }
    @Test
    fun javaGetOverloadsMatchPinnedBaseSourceAndJsExtensionsContracts() {
        val oneArgumentGet = RhinoSafeSourceJavaExtensions::class.java.getDeclaredMethod(
            "get",
            String::class.java,
        )
        assertEquals(String::class.java, oneArgumentGet.returnType)

        val networkGet = RhinoSafeSourceJavaExtensions::class.java.getDeclaredMethod(
            "get",
            String::class.java,
            Any::class.java,
        )
        assertEquals(org.jsoup.Connection.Response::class.java, networkGet.returnType)
    }

}
