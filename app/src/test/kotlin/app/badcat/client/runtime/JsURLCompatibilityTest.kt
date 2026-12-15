package app.badcat.client.runtime

import io.legado.app.utils.JsURL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class JsURLCompatibilityTest {
    @Test
    fun exposesPinnedJsUrlPropertiesAndRelativeResolution() {
        val url = JsURL("../chapter/2?q=hello+world&token=a%2Fb", "https://reader.example/books/1/index")

        assertEquals("reader.example", url.host)
        assertEquals("https://reader.example", url.origin)
        assertEquals("/books/chapter/2", url.pathname)
        assertNotNull(url.searchParams)
        assertEquals("hello world", url.searchParams?.get("q"))
        assertEquals("a/b", url.searchParams?.get("token"))
    }

    @Test
    fun absentQueryKeepsSearchParamsNull() {
        assertNull(JsURL("https://reader.example/path").searchParams)
    }

    @Test
    fun javaToUrlReturnsPinnedJsUrlType() {
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "js-url",
            store = InMemorySourceScriptKeyValueStore,
        )
        val value = bridge.toURL("/chapter/1", "https://reader.example/book/")

        assertEquals(JsURL::class.java, value.javaClass)
        assertEquals("https://reader.example", value.origin)
    }
}
