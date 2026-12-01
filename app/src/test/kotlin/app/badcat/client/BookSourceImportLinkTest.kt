package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookSourceImportLinkTest {
    @Test
    fun parsesLegadoOneClickBookSourceLink() {
        val result = BookSourceImportLink.sourceUrl(
            "legado://import/bookSource?src=https%3A%2F%2Fexample.com%2Fsources.json%3Ftoken%3Da%252Bb",
        )

        assertEquals("https://example.com/sources.json?token=a%2Bb", result)
    }

    @Test
    fun parsesYueduAlias() {
        assertEquals(
            "https://example.com/book-sources.json",
            BookSourceImportLink.sourceUrl(
                "yuedu://import/bookSource?src=https%3A%2F%2Fexample.com%2Fbook-sources.json",
            ),
        )
    }

    @Test
    fun parsesLegacyImportOnlineRoute() {
        assertEquals(
            "https://example.com/source.json",
            BookSourceImportLink.sourceUrl(
                "legado://booksource/importonline?src=https%3A%2F%2Fexample.com%2Fsource.json",
            ),
        )
    }

    @Test
    fun rejectsUnsupportedRouteAndMalformedLinks() {
        assertNull(BookSourceImportLink.sourceUrl("https://example.com/source.json"))
        assertNull(BookSourceImportLink.sourceUrl("legado://import/replaceRule?src=https%3A%2F%2Fexample.com%2Frules.json"))
        assertNull(BookSourceImportLink.sourceUrl("legado://import/bookSource"))
        assertNull(BookSourceImportLink.sourceUrl("not a uri"))
    }

    @Test
    fun rejectsAmbiguousDuplicateSourceParameters() {
        assertNull(
            BookSourceImportLink.sourceUrl(
                "legado://import/bookSource?src=https%3A%2F%2Fa.example%2Fa.json&src=https%3A%2F%2Fb.example%2Fb.json",
            ),
        )
    }
}
