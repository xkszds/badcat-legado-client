package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SourceWebViewRuleBridgesTest {
    @Test
    fun cacheAndSourceValuesAreIsolatedBySource() {
        val values = InMemorySourceScriptKeyValueStore
        val logins = InMemorySourceLoginSessionStore
        val files = InMemorySourceScriptFileCacheStore
        val first = SourceWebViewRuleBridges("source-A", values, logins, files)
        val second = SourceWebViewRuleBridges("source-B", values, logins, files)

        first.source.put("marker", "A")
        first.cache.put("page", "cached-A")
        first.cache.putFile("large", "file-A")

        assertEquals("A", first.source.get("marker"))
        assertEquals("", second.source.get("marker"))
        assertEquals("cached-A", first.cache.get("page"))
        assertNull(second.cache.get("page"))
        assertEquals("file-A", first.cache.getFile("large"))
        assertNull(second.cache.getFile("large"))
    }

    @Test
    fun sourceLoginHelpersDelegateToSourceScopedSessionStore() {
        val bridges = SourceWebViewRuleBridges(
            "source-A",
            InMemorySourceScriptKeyValueStore,
            InMemorySourceLoginSessionStore,
            InMemorySourceScriptFileCacheStore,
        )

        bridges.source.putLoginInfo("""{"account":"reader"}""")
        bridges.source.putLoginHeader("""{"Authorization":"Bearer token"}""")

        assertEquals("""{"account":"reader"}""", bridges.source.getLoginInfo())
        assertEquals("""{"Authorization":"Bearer token"}""", bridges.source.getLoginHeader())
        bridges.source.removeLoginInfo()
        bridges.source.removeLoginHeader()
        assertEquals("", bridges.source.getLoginInfo())
        assertEquals("", bridges.source.getLoginHeader())
    }
}
