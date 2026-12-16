package app.badcat.client.runtime

import io.legado.app.help.CacheManager
import io.legado.app.help.CacheManagerBackend
import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoCacheManagerFacadeTest {
    @Test
    fun upstreamFacadeDelegatesTypedAndFileCacheOperations() {
        val backend = FakeBackend()
        CacheManager.install(backend)
        try {
            CacheManager.put("k", "value", 12)
            CacheManager.putMemory("memory", 42)
            CacheManager.putFile("file", "payload", 3)
            assertEquals("value", CacheManager.get("k"))
            assertEquals(42, CacheManager.getFromMemory("memory"))
            assertEquals(42, CacheManager.getInt("memory"))
            assertEquals("payload", CacheManager.getFile("file"))
            assertEquals(12, backend.lastSaveTime)
            assertEquals(3, backend.lastFileSaveTime)
        } finally {
            CacheManager.install(null)
        }
    }

    private class FakeBackend : CacheManagerBackend {
        private val values = mutableMapOf<String, String>()
        private val memory = mutableMapOf<String, Any>()
        private val files = mutableMapOf<String, String>()
        var lastSaveTime = -1
        var lastFileSaveTime = -1
        override fun put(key: String, value: Any, saveTime: Int) { lastSaveTime = saveTime; values[key] = value.toString() }
        override fun putMemory(key: String, value: Any) { memory[key] = value }
        override fun getFromMemory(key: String): Any? = memory[key]
        override fun deleteMemory(key: String) { memory.remove(key) }
        override fun get(key: String): String? = values[key]
        override fun get(key: String, onlyDisk: Boolean): String? = values[key]
        override fun getInt(key: String): Int? = (memory[key] as? Int) ?: values[key]?.toIntOrNull()
        override fun getLong(key: String): Long? = (memory[key] as? Long) ?: values[key]?.toLongOrNull()
        override fun getDouble(key: String): Double? = (memory[key] as? Double) ?: values[key]?.toDoubleOrNull()
        override fun getFloat(key: String): Float? = (memory[key] as? Float) ?: values[key]?.toFloatOrNull()
        override fun getByteArray(key: String): ByteArray? = null
        override fun putFile(key: String, value: String, saveTime: Int) { lastFileSaveTime = saveTime; files[key] = value }
        override fun getFile(key: String): String? = files[key]
        override fun delete(key: String) { values.remove(key); files.remove(key); memory.remove(key) }
    }
}
