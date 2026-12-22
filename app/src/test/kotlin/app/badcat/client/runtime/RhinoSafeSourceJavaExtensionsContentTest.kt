package app.badcat.client.runtime

import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.SourceHttpResponse
import io.legado.app.utils.NetworkUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class RhinoSafeSourceJavaExtensionsContentTest {
    @Test
    fun setContentBaseUrlUpdatesRelativeElementResolution() {
        var content = ""
        var currentBaseUrl = "https://origin.example/"
        val helper = RhinoSafeSourceJavaExtensions(
            sourceId = "content-element-base-url",
            store = InMemorySourceScriptKeyValueStore,
            contentWriter = { content = it },
            baseUrlWriter = { currentBaseUrl = it ?: currentBaseUrl },
            baseUrlProvider = { currentBaseUrl },
            ruleElementReader = { rule ->
                LegadoSourceElement(content, currentBaseUrl).selectFirst(rule)
            },
        )

        helper.setContent(
            """<a href="../chapter/2">chapter</a>""",
            "https://reader.example/book/1",
        )

        assertEquals(
            "https://reader.example/chapter/2",
            helper.getElement("a")?.absUrl("href"),
        )
    }

    @Test
    fun setContentBaseUrlIsUsedForSubsequentRelativeHttpRequests() {
        var currentBaseUrl = "https://origin.example/"
        var capturedUrl: String? = null
        var capturedMethod: String? = null
        val helper = RhinoSafeSourceJavaExtensions(
            sourceId = "content-http-base-url",
            store = InMemorySourceScriptKeyValueStore,
            contentWriter = {},
            baseUrlWriter = { currentBaseUrl = it ?: currentBaseUrl },
            baseUrlProvider = { currentBaseUrl },
            httpRequestForJsoup = { method, url, _, _, _ ->
                capturedMethod = method
                val absoluteUrl = NetworkUtils.getAbsoluteURL(currentBaseUrl, url)
                capturedUrl = absoluteUrl
                SourceHttpResponse(statusCode = 200, finalUrl = absoluteUrl, body = "chapter-body")
            },
        )

        helper.setContent("<p>book content</p>", "https://reader.example/book/1")
        val response = helper.get("/chapter/2", emptyMap<String, String>())

        assertEquals("GET", capturedMethod)
        assertEquals("https://reader.example/chapter/2", capturedUrl)
        assertEquals("https://reader.example/chapter/2", response.url().toString())
        assertEquals("chapter-body", response.body())
    }
}
