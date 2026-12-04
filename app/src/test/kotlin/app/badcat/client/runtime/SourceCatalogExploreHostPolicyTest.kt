package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourceCatalogExploreHostPolicyTest {
    @Test
    fun sourceEventsMustMatchTheActiveExploreSource() {
        assertTrue(SourceCatalogExploreHostPolicy.matchesSource("source-a", "source-a"))
        assertFalse(SourceCatalogExploreHostPolicy.matchesSource("source-b", "source-a"))
        assertFalse(SourceCatalogExploreHostPolicy.matchesSource("", "source-a"))
        assertFalse(SourceCatalogExploreHostPolicy.matchesSource("source-a", ""))
    }

    @Test
    fun openSearchOriginUsesPinnedSingleSourceScopeEncoding() {
        assertEquals("::source-a", SourceCatalogExploreHostPolicy.searchScopeForOpenOrigin("source-a"))
        assertEquals("::source-a", SourceCatalogExploreHostPolicy.searchScopeForOpenOrigin(" source-a "))
        assertNull(SourceCatalogExploreHostPolicy.searchScopeForOpenOrigin(null))
        assertNull(SourceCatalogExploreHostPolicy.searchScopeForOpenOrigin(""))
    }

    @Test
    fun customExploreRequiresAnExplicitNonBlankUrlAndPreservesItExactly() {
        assertEquals(" https://example.com/rule ", SourceCatalogExploreHostPolicy.customExploreUrl(" https://example.com/rule "))
        assertNull(SourceCatalogExploreHostPolicy.customExploreUrl(null))
        assertNull(SourceCatalogExploreHostPolicy.customExploreUrl("  "))
    }
}
