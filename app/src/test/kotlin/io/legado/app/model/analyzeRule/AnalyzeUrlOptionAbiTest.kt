package io.legado.app.model.analyzeRule

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AnalyzeUrlOptionAbiTest {
    @Test
    fun initUrlCanBeCalledExplicitlyAfterConstruction() {
        val analyze = AnalyzeUrl("https://reader.example/path")
        val initialUrl = analyze.url

        analyze.initUrl()

        assertEquals(initialUrl, analyze.url)
    }

    @Test
    fun explicitInitUrlAndWebViewRuleOptionsUseTheSharedBackstageHost() {
        val source = File("src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt").readText()
        assertTrue(source.contains("fun initUrl()"))
        assertTrue(source.contains("if (webView && useWebView)"))
        assertTrue(source.contains("BackstageWebView("))
        assertTrue(source.contains("javaScript = webJs ?: jsStr"))
        assertTrue(source.contains("sourceRegex = sourceRegex"))
        assertFalse(source.contains("AnalyzeUrl WebView host is not installed"))
    }

    @Test
    fun urlOptionPreservesPinnedTimeoutRedirectDnsAndBodyCoercion() {
        val option = AnalyzeUrl.UrlOption()
        option.setTimeout("5000")
        option.setFollowRedirects("false")
        option.setDnsIp(" 1.1.1.1, 2001:4860:4860::8888 ")
        option.setBody("{\"name\":\"reader\"}")
        assertEquals(5000L, option.getTimeout())
        assertFalse(option.getFollowRedirects()!!)
        assertEquals("1.1.1.1, 2001:4860:4860::8888", option.getDnsIp())
        assertEquals(
            JsonParser.parseString("{\"name\":\"reader\"}"),
            JsonParser.parseString(option.getBody()),
        )
    }

    @Test
    fun urlOptionRejectsInvalidTimeoutAndUnknownBooleanTokens() {
        val option = AnalyzeUrl.UrlOption()
        option.setTimeout("0")
        option.setFollowRedirects("sometimes")
        assertNull(option.getTimeout())
        assertNull(option.getFollowRedirects())
    }

    @Test
    fun resolverHelpersRetainNumericAndStringCoercions() {
        assertEquals(5_000L, parseRequestTimeoutMillis(5_000.0))
        assertEquals(5_000L, parseRequestTimeoutMillis(" 5000 "))
        assertNull(parseRequestTimeoutMillis(Double.NaN))
        assertTrue(parseBooleanOption(1)!!)
        assertFalse(parseBooleanOption("0")!!)
        assertNull(parseBooleanOption(2))
    }
}
