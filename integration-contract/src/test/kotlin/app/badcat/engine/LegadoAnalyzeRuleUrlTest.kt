package app.badcat.engine

import java.net.URL
import kotlin.test.Test
import kotlin.test.assertEquals

class LegadoAnalyzeRuleUrlTest {
    private val redirect = URL("https://example.com/books/redirected/page.html")

    @Test
    fun usesOnlyTheFirstJsoupStringResult() {
        assertEquals(
            "https://example.com/books/redirected/first",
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
    fun scalarUrlUnescapesHtml4EntitiesExactlyOnceBeforeResolution() {
        assertEquals(
            "https://example.com/books/page?a=1&amp;b=2",
            LegadoAnalyzeRuleUrl.resolveStringResult(
                listOf("/books/page?a=1&amp;amp;b=2"),
                null,
                redirect,
            ),
        )
    }

    @Test
    fun resolvesRelativeScalarAgainstFinalRedirectUrl() {
        assertEquals(
            "https://example.com/books/chapter/1",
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
    fun resolvesUrlListsThenDeduplicatesInFirstSeenOrder() {
        assertEquals(
            listOf(
                "https://example.com/books/one",
                "https://example.com/books/two",
            ),
            LegadoAnalyzeRuleUrl.resolveListResults(
                listOf(
                    "/books/one",
                    "https://example.com/books/one",
                    "../books/two",
                    "/books/two",
                ),
                URL("https://example.com/search/page"),
            ),
        )
    }

    @Test
    fun urlListDropsEmptyResolvedValuesAndDropsJavascriptOnlyWithRedirectBase() {
        assertEquals(
            listOf("https://example.com/search/page"),
            LegadoAnalyzeRuleUrl.resolveListResults(
                listOf("", "javascript:alert(1)"),
                URL("https://example.com/search/page"),
            ),
        )
        assertEquals(
            listOf("javascript:alert(1)"),
            LegadoAnalyzeRuleUrl.resolveListResults(
                listOf("", "javascript:alert(1)"),
                null,
            ),
        )
    }

    @Test
    fun urlListPreservesBase64DataUrls() {
        assertEquals(
            listOf("data:image/png;base64,AAAA"),
            LegadoAnalyzeRuleUrl.resolveListResults(
                listOf("data:image/png;base64,AAAA"),
                URL("https://example.com/search/page"),
            ),
        )
    }

    @Test
    fun trimsWithoutRedirectBaseAndPreservesHttpPrefixedValuesLikeUpstream() {
        assertEquals("chapter/1", LegadoAnalyzeRuleUrl.getAbsoluteUrl(null, "  chapter/1  "))
        assertEquals(
            "http://[invalid",
            LegadoAnalyzeRuleUrl.getAbsoluteUrl(redirect, "http://[invalid"),
        )
    }
    @Test
    fun outerUrlResolutionUnescapesNestedDefaultStringResultAgain() {
        // A nested getString(ruleList) first unescapes with its default unescape=true
        // and isUrl=false. The outer URL getString then unescapes once more before
        // resolving the still-relative value against redirectUrl.
        assertEquals(
            "https://example.com/books/page?a=1&b=2",
            LegadoAnalyzeRuleUrl.resolveStringResult(
                listOf("/books/page?a=1&amp;b=2"),
                null,
                redirect,
            ),
        )
    }

}
