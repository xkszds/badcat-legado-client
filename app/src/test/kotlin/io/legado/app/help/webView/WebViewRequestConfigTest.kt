package io.legado.app.help.webView

import io.legado.app.constant.AppConst
import io.legado.app.help.http.CookieManager
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebViewRequestConfigTest {
    @Test
    fun userAgentMovesToWebSettingsAndInternalHeadersAreFiltered() {
        val headers = linkedMapOf(
            AppConst.UA_NAME to "source-user-agent",
            CookieManager.cookieJarHeader to "internal-cookie-marker",
            "proxy" to "http://127.0.0.1:8080",
            "Referer" to "https://reader.example/",
            "X-Source" to "book-source",
        )
        val config = headers.toWebViewRequestConfig("default-agent")
        assertEquals("source-user-agent", config.userAgent)
        assertEquals(
            linkedMapOf("Referer" to "https://reader.example/", "X-Source" to "book-source"),
            config.additionalHeaders,
        )
    }

    @Test
    fun preloadInjectionRejectsAttachmentsAndNonHtmlContent() {
        assertTrue(shouldInjectPreloadJs("text/html".toMediaType(), null))
        assertTrue(shouldInjectPreloadJs("application/xhtml+xml".toMediaType(), null))
        assertFalse(shouldInjectPreloadJs("text/html".toMediaType(), "attachment; filename=page.html"))
        assertFalse(shouldInjectPreloadJs("image/png".toMediaType(), null))
    }
}
