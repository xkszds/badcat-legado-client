package io.legado.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkUtilsContractTest {
    @Test
    fun resolvesRelativeAndJsWrappedSourceUrls() {
        assertEquals("https://example.com/book/1", NetworkUtils.getAbsoluteURL("https://example.com/catalog/index.html", "../book/1"))
        assertEquals("https://example.com:8443", NetworkUtils.getBaseUrl("https://example.com:8443/path@js:'data:text/plain;base64,QQ=='"))
        assertTrue("https://example.com".isAbsUrl())
        assertFalse("data:text/plain;base64,QQ==".isAbsUrl())
        assertTrue("data:text/plain;base64,QQ==".isDataUrl())
    }

    @Test
    fun encodedQueryAndFormUseTheirDifferentSafeCharacterSets() {
        assertTrue(NetworkUtils.encodedQuery("q=hello%20world"))
        assertFalse(NetworkUtils.encodedQuery("q=hello world"))
        assertTrue(NetworkUtils.encodedForm("q=hello%20world"))
        assertFalse(NetworkUtils.encodedForm("q=hello+world"))
        assertFalse(NetworkUtils.encodedForm("q=hello world"))
    }
}
