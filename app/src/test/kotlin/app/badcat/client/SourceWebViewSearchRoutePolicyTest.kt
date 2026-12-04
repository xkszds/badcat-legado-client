package app.badcat.client

import app.badcat.engine.BookCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceWebViewSearchRoutePolicyTest {
    @Test
    fun sourceActionsRequireAResolvedEnabledSource() {
        val ids = setOf("source-a", "source-b")
        assertTrue(SourceWebViewSearchRoutePolicy.isKnownSource("source-a", ids))
        assertFalse(SourceWebViewSearchRoutePolicy.isKnownSource("", ids))
        assertFalse(SourceWebViewSearchRoutePolicy.isKnownSource("unknown", ids))
    }

    @Test
    fun exploreAndDetailHostActionsRequireTheExactCurrentSource() {
        assertTrue(SourceWebViewSearchRoutePolicy.matchesCurrentSource("source-a", "source-a"))
        assertFalse(SourceWebViewSearchRoutePolicy.matchesCurrentSource("source-b", "source-a"))
        assertFalse(SourceWebViewSearchRoutePolicy.matchesCurrentSource("", "source-a"))
    }

    @Test
    fun openSearchOriginPreservesSourceScopeAndUnknownOriginCanRemainGlobal() {
        assertEquals("::https://reader.example/", SourceWebViewSearchRoutePolicy.scopeForOpenOrigin(" https://reader.example/ "))
        assertEquals("::source-a", SourceWebViewSearchRoutePolicy.scopeForOpenOrigin("source-a"))
        assertNull(SourceWebViewSearchRoutePolicy.scopeForOpenOrigin(null))
        assertNull(SourceWebViewSearchRoutePolicy.scopeForOpenOrigin("  "))
    }

    @Test
    fun addBookOnlyResolvesAnExactVisibleSourceAndBookPair() {
        val visible = BookCandidate(
            sourceId = "source-a",
            name = "Visible Novel",
            bookUrl = "https://reader.example/book/1",
        )
        val results = listOf(visible)
        assertSame(
            visible,
            SourceWebViewSearchRoutePolicy.findVisibleBook(
                "source-a",
                "https://reader.example/book/1",
                results,
            ),
        )
        assertNull(SourceWebViewSearchRoutePolicy.findVisibleBook("source-b", visible.bookUrl, results))
        assertNull(SourceWebViewSearchRoutePolicy.findVisibleBook("source-a", "https://reader.example/book/2", results))
        assertNull(SourceWebViewSearchRoutePolicy.findVisibleBook("source-a", "", results))
    }
}
