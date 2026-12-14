package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RhinoSourceCacheExtensionsTest {
    @Test
    fun aCacheFileNamesUsePinnedStringHashCodeIdentity() {
        assertEquals("2112", aCacheFileName("Aa"))
        assertEquals(aCacheFileName("Aa"), aCacheFileName("BB"))
    }

    @Test
    fun cacheManagerStringAndFileEntriesAreSharedAcrossSources() {
        val keyStore = InMemorySourceScriptKeyValueStore
        val fileStore = InMemorySourceScriptFileCacheStore
        val suffix = System.nanoTime().toString()
        val key = "global-$suffix"
        val fileKey = "global-file-$suffix"
        val first = RhinoSourceCacheExtensions(keyStore, fileStore)
        val second = RhinoSourceCacheExtensions(keyStore, fileStore)

        first.put(key, "shared-value")
        first.putFile(key, "same-key-file-value")
        first.putFile(fileKey, "shared-file-value")
        val memoryOnlyKey = "memory-only-$suffix"
        first.putMemory(memoryOnlyKey, "memory-only-value")

        assertEquals("shared-value", second.get(key))
        assertNull(second.get(memoryOnlyKey, true))
        assertEquals("memory-only-value", second.get(memoryOnlyKey))
        assertEquals("same-key-file-value", second.getFile(key))
        assertEquals("shared-file-value", second.getFile(fileKey))

        second.delete(key)
        second.delete(fileKey)
        second.deleteMemory(memoryOnlyKey)
        assertNull(first.get(key))
        assertNull(first.getFile(key))
        assertNull(first.getFile(fileKey))
    }

    private fun fileStoreCleanup(key: String) {
        InMemorySourceScriptFileCacheStore.remove(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key)
    }

    @Test
    fun cacheExpiryAndMemoryEntriesAreAlsoGlobal() {
        val keyStore = InMemorySourceScriptKeyValueStore
        val fileStore = InMemorySourceScriptFileCacheStore
        val suffix = System.nanoTime().toString()
        val key = "expires-$suffix"
        val memoryKey = "memory-$suffix"
        var now = 10_000L
        val first = RhinoSourceCacheExtensions(keyStore, fileStore, nowMillis = { now })
        val second = RhinoSourceCacheExtensions(keyStore, fileStore, nowMillis = { now })

        val negativeKey = "negative-$suffix"
        val negativeFileKey = "negative-file-$suffix"
        val expiringFileKey = "expiring-file-$suffix"
        first.put(key, "temporary", 2)
        first.put(negativeKey, "already-expired", -1)
        first.putFile(negativeFileKey, "already-expired-file", -1)
        first.putFile(expiringFileKey, "temporary-file", 2)
        assertEquals(
            "0000000100000-2 temporary-file",
            fileStore.get(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, expiringFileKey),
        )
        first.putMemory(memoryKey, "memory-value")
        assertEquals("temporary", second.get(key))
        assertEquals("temporary-file", second.getFile(expiringFileKey))
        assertEquals("memory-value", second.getFromMemory(memoryKey))
        assertNull(second.get(negativeKey))
        assertNull(second.getFile(negativeFileKey))

        now += 2_001L
        assertNull(second.get(key))
        assertNull(second.getFile(expiringFileKey))
        assertEquals("memory-value", first.getFromMemory(memoryKey))

        first.deleteMemory(memoryKey)
        keyStore.clearSource(LEGADO_GLOBAL_CACHE_NAMESPACE)
        fileStoreCleanup(negativeFileKey)
    }
}
