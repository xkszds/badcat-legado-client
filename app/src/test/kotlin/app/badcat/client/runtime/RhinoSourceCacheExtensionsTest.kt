package app.badcat.client.runtime

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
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

    @Test
    fun memoryLruEvictsLeastRecentlyUsedEntryAfterAccess() {
        val cache = LegadoMemoryLruCache(maxBytes = 130L)
        cache.put("a", "a".repeat(10)) // 60 bytes
        cache.put("b", "b".repeat(10)) // 60 bytes
        assertEquals("aaaaaaaaaa", cache.get("a")) // a becomes most recently used

        cache.put("c", "c".repeat(10)) // evicts b

        assertEquals("aaaaaaaaaa", cache.get("a"))
        assertNull(cache.get("b"))
        assertEquals("cccccccccc", cache.get("c"))
    }

    @Test
    fun memoryLruOversizedValueEvictsOlderEntriesAndThenItself() {
        val cache = LegadoMemoryLruCache(maxBytes = 100L)
        cache.put("oldest", "a".repeat(5)) // 50 bytes
        cache.put("newer", "b".repeat(5)) // 50 bytes

        cache.put("oversized", "x".repeat(40)) // 120 bytes

        assertNull(cache.get("oldest"))
        assertNull(cache.get("newer"))
        assertNull(cache.get("oversized"))
    }

    @Test
    fun memoryLruReplacementUpdatesRecencyBeforeTrimming() {
        val cache = LegadoMemoryLruCache(maxBytes = 100L)
        cache.put("replace", "a".repeat(5)) // 50 bytes
        cache.put("other", "b".repeat(5)) // 50 bytes

        cache.put("replace", "x".repeat(40)) // replacement moves key to MRU, then trims

        assertNull(cache.get("replace"))
        assertNull(cache.get("other"))
    }

    private fun fileStoreCleanup(key: String) {
        InMemorySourceScriptFileCacheStore.remove(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key)
    }

    @Test
    fun cacheManagerSupportsAnyValuesTypedMemoryAndBinaryAffectingAFileCache() {
        val keyStore = InMemorySourceScriptKeyValueStore
        val fileStore = InMemorySourceScriptFileCacheStore
        val first = RhinoSourceCacheExtensions(keyStore, fileStore)
        val second = RhinoSourceCacheExtensions(keyStore, fileStore)
        val suffix = System.nanoTime().toString()
        val binaryKey = "binary-$suffix"
        val numericKey = "numeric-$suffix"
        val memoryKey = "typed-memory-$suffix"
        val bytes = byteArrayOf(0, 1, -1, 42)

        first.put(binaryKey, bytes)
        first.put(numericKey, 42)
        first.putMemory(memoryKey, 7)

        assertArrayEquals(bytes, second.getByteArray(binaryKey))
        assertEquals("42", second.get(numericKey))
        assertEquals(42, second.getInt(numericKey))
        assertEquals(7, second.getInt(memoryKey))
        assertEquals(7, second.getFromMemory(memoryKey))
    }

    @Test
    fun binaryCacheWriteFailurePropagatesLikeACache() {
        val failure = java.io.IOException("binary cache write failed")
        val failingFileStore = object : SourceScriptFileCacheStore by InMemorySourceScriptFileCacheStore {
            override fun putBytes(
                sourceId: String,
                key: String,
                value: ByteArray,
                saveTimeSeconds: Int,
            ) {
                throw failure
            }
        }
        val cache = RhinoSourceCacheExtensions(
            InMemorySourceScriptKeyValueStore,
            failingFileStore,
        )
        assertEquals(failure, assertThrows(java.io.IOException::class.java) {
            cache.put("binary-failure", byteArrayOf(1, 2, 3))
        })
    }

    @Test
    fun aCacheExpiryParsesLeadingZeroTimestampAndZeroTtlLikeUpstream() {
        val fileStore = InMemorySourceScriptFileCacheStore
        val key = "zero-ttl-${System.nanoTime()}"
        fileStore.put(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key, "0000000100000-000 expired")
        val cache = RhinoSourceCacheExtensions(
            InMemorySourceScriptKeyValueStore,
            fileStore,
            nowMillis = { 100_001L },
        )
        assertNull(cache.getFile(key))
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
            "0000000010000-2 temporary-file",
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
