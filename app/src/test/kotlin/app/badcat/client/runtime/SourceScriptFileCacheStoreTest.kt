package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceScriptFileCacheStoreTest {
    @Test
    fun inMemoryScriptCacheHonorsSaveTimeSecondsAndZeroMeansNoExpiry() {
        val source = "cache-ttl-source"
        InMemorySourceScriptFileCacheStore.put(source, "forever", "persistent", 0)
        InMemorySourceScriptFileCacheStore.put(source, "expired", "temporary", -1)

        assertEquals("persistent", InMemorySourceScriptFileCacheStore.get(source, "forever"))
        assertNull(InMemorySourceScriptFileCacheStore.get(source, "expired"))
        InMemorySourceScriptFileCacheStore.clearSource(source)
    }
}
