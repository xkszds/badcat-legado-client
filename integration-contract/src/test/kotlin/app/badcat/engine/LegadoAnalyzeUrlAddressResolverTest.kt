package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LegadoAnalyzeUrlAddressResolverTest {
    @Test
    fun trimsRelativeReferencesWhenBaseUrlIsMissingOrInvalid() {
        assertEquals(
            "chapter/1",
            LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl(null as String?, "  chapter/1  "),
        )
        assertEquals(
            "chapter/1",
            LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl("/not/a/url", "  chapter/1  "),
        )
    }

    @Test
    fun preservesAbsoluteHttpAndBase64DataUrls() {
        assertEquals(
            "https://cdn.example/image.png",
            LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl(
                "https://reader.example/",
                " https://cdn.example/image.png ",
            ),
        )
        assertEquals(
            "data:image/png;base64,AAAA",
            LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl(
                "https://reader.example/",
                "data:image/png;base64,AAAA",
            ),
        )
    }

    @Test
    fun resolvesQueryAndFragmentOnlyReferencesAgainstTheCurrentPage() {
        val base = "https://reader.example/books/page.html?old=1"
        assertEquals(
            "https://reader.example/books/page.html?page=2",
            LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl(base, "?page=2"),
        )
        assertEquals(
            "https://reader.example/books/page.html?old=1#chapter-2",
            LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl(base, "#chapter-2"),
        )
    }

    @Test
    fun dropsJavascriptOnlyWhenAValidBaseUrlExists() {
        assertEquals(
            "",
            LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl(
                "https://reader.example/",
                "javascript:alert(1)",
            ),
        )
        assertEquals(
            "javascript:alert(1)",
            LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl(null as String?, "javascript:alert(1)"),
        )
    }

    @Test
    fun returnsUpstreamBaseOriginIncludingAuthorityAndCredentials() {
        assertEquals(
            "https://user:pass@reader.example:8443",
            LegadoAnalyzeUrlAddressResolver.getBaseUrl(
                "https://user:pass@reader.example:8443/books/1",
            ),
        )
        assertNull(LegadoAnalyzeUrlAddressResolver.getBaseUrl("ftp://reader.example/books/1"))
    }
}
