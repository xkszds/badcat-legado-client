package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RhinoSourceCacheExtensionsTest {
    @Test
    fun cacheManagerStringAndFileEntriesAreSharedAcrossSources() {
        val keyStore = InMemorySourceScriptKeyValueStore
        val fileStore = InMemorySourceScriptFileCacheStore
        val suffix = System.nanoTime().toString()
        val key = "global-$suffix"
        val fileKey = "global-file-$suffix"
        val first = RhinoSourceCacheExtensions("source-one-$suffix", keyStore, fileStore)
        val second = RhinoSourceCacheExtensions("source-two-$suffix", keyStore, fileStore)

        first.put(key, "shared-value")
        first.putFile(fileKey, "shared-file-value")

        assertEquals("shared-value", second.get(key))
        assertEquals("shared-file-value", second.getFile(fileKey))

        second.delete(key)
        second.delete(fileKey)
        assertNull(first.get(key))
        assertNull(first.getFile(fileKey))
    }

    @Test
    fun cacheExpiryAndMemoryEntriesAreAlsoGlobal() {
        val keyStore = InMemorySourceScriptKeyValueStore
        val suffix = System.nanoTime().toString()
        val key = "expires-$suffix"
        val memoryKey = "memory-$suffix"
        var now = 10_000L
        val first = RhinoSourceCacheExtensions("source-one-$suffix", keyStore, nowMillis = { now })
        val second = RhinoSourceCacheExtensions("source-two-$suffix", keyStore, nowMillis = { now })

        first.put(key, "temporary", 2)
        first.putMemory(memoryKey, "memory-value")
        assertEquals("temporary", second.get(key))
        assertEquals("memory-value", second.getFromMemory(memoryKey))

        now += 2_000L
        assertNull(second.get(key))
        second.clear()
        assertEquals("memory-value", first.getFromMemory(memoryKey))

        first.deleteMemory(memoryKey)
        keyStore.clearSource(LEGADO_GLOBAL_CACHE_NAMESPACE)
    }
}
