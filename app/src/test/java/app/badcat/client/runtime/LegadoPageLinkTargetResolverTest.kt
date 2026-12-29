package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageLinkTargetResolverTest {
    private val base = "https://reader.example/book/chapters/1.html"

    @Test
    fun resolvesRelativeAndProtocolRelativeLinksAgainstTheCurrentChapter() {
        assertEquals(
            "https://reader.example/book/chapters/2.html",
            LegadoPageLinkTargetResolver.resolve(base, "2.html")?.documentUrl,
        )
        assertEquals(
            "https://reader.example/book/images/cover.png",
            LegadoPageLinkTargetResolver.resolve(base, "../images/cover.png")?.documentUrl,
        )
        assertEquals(
            "https://cdn.example/assets/cover.png",
            LegadoPageLinkTargetResolver.resolve(base, "//cdn.example/assets/cover.png")?.documentUrl,
        )
    }

    @Test
    fun preservesFragmentWithoutChangingTheDocumentLookupUrl() {
        val resolved = LegadoPageLinkTargetResolver.resolve(base, "#section-2")
        assertEquals("https://reader.example/book/chapters/1.html", resolved?.documentUrl)
        assertEquals("section-2", resolved?.fragment)
        assertEquals(
            "https://reader.example/book/chapters/2.html",
            LegadoPageLinkTargetResolver.canonicalDocumentUrl(base, "../chapters/2.html#top"),
        )
    }

    @Test
    fun treatsEmptyFragmentAsTheCurrentDocumentRatherThanAnUnknownAnchor() {
        val resolved = LegadoPageLinkTargetResolver.resolve(base, "#")
        assertEquals("https://reader.example/book/chapters/1.html", resolved?.documentUrl)
        assertNull(resolved?.fragment)
    }

    @Test
    fun rejectsNonWebSchemesCredentialsAndMalformedTargets() {
        listOf(
            "javascript:alert(1)",
            "file:///data/local/page.html",
            "content://provider/page",
            "https://user:pass@reader.example/private",
            "not a valid url [",
        ).forEach { target ->
            assertNull(LegadoPageLinkTargetResolver.resolve(base, target))
        }
    }

    @Test
    fun rejectsNonWebBaseDocuments() {
        assertNull(LegadoPageLinkTargetResolver.resolve("file:///tmp/chapter.html", "next.html"))
        assertTrue(LegadoPageLinkTargetResolver.resolve(base, "https://external.example/page") != null)
    }
    @Test
    fun decodesPercentEncodedFragmentAndPreservesPlus() {
        assertEquals(
            "章节/一+二",
            LegadoPageLinkTargetResolver.decodeFragment("%E7%AB%A0%E8%8A%82%2F%E4%B8%80+%E4%BA%8C"),
        )
    }

}
