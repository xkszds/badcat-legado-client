package app.badcat.engine

import java.net.URL
import kotlin.test.Test
import kotlin.test.assertEquals

class LegadoAnalyzeRuleUrlTest {
    private val redirect = URL("https://example.com/books/redirected/page.html")

    @Test
    fun usesOnlyTheFirstJsoupStringResult() {
        assertEquals(
            "https://example.com/books/first",
            LegadoAnalyzeRuleUrl.resolveStringResult(
                listOf("first", "second"),
                "https://example.com/source/",
                redirect,
            ),
        )
    }

    @Test
    fun blankOrMissingScalarResultFallsBackToBaseUrl() {
        assertEquals(
            "https://example.com/source/",
            LegadoAnalyzeRuleUrl.resolveStringResult(emptyList(), "https://example.com/source/", redirect),
        )
        assertEquals(
            "https://example.com/source/",
            LegadoAnalyzeRuleUrl.resolveStringResult(listOf("  "), "https://example.com/source/", redirect),
        )
        assertEquals("", LegadoAnalyzeRuleUrl.resolveStringResult(emptyList(), null, redirect))
    }

    @Test
    fun resolvesRelativeScalarAgainstFinalRedirectUrl() {
        assertEquals(
            "https://example.com/books/redirected/chapter/1",
            LegadoAnalyzeRuleUrl.resolveStringResult(listOf("../chapter/1"), null, redirect),
        )
    }

    @Test
    fun preservesAbsoluteHttpAndBase64DataUrls() {
        assertEquals(
            "https://cdn.example/image.png",
            LegadoAnalyzeRuleUrl.getAbsoluteUrl(redirect, " https://cdn.example/image.png "),
        )
        assertEquals(
            "data:image/png;base64,AAAA",
            LegadoAnalyzeRuleUrl.getAbsoluteUrl(redirect, "data:image/png;base64,AAAA"),
        )
    }

    @Test
    fun javascriptPrefixIsDroppedOnlyWhenRedirectBaseExists() {
        assertEquals("", LegadoAnalyzeRuleUrl.getAbsoluteUrl(redirect, "javascript:alert(1)"))
        assertEquals("javascript:alert(1)", LegadoAnalyzeRuleUrl.getAbsoluteUrl(null, "javascript:alert(1)"))
    }

    @Test
    fun trimsWhenNoRedirectBaseExistsAndKeepsMalformedRelativeValueOnResolutionFailure() {
        assertEquals("chapter/1", LegadoAnalyzeRuleUrl.getAbsoluteUrl(null, "  chapter/1  "))
        assertEquals(
            "http://[invalid",
            LegadoAnalyzeRuleUrl.getAbsoluteUrl(redirect, "http://[invalid"),
        )
    }
}
