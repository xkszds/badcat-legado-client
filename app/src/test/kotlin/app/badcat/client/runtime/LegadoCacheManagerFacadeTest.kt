package app.badcat.client.runtime

import android.webkit.JavascriptInterface
import io.legado.app.help.CacheManager
import io.legado.app.help.CacheManagerBackend
import io.legado.app.help.WebCacheManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoCacheManagerFacadeTest {
    @Test
    fun upstreamFacadeDelegatesTypedAndFileCacheOperations() {
        val backend = FakeBackend()
        CacheManager.install(backend)
        try {
            CacheManager.put("k", "value", 12)
            CacheManager.put("k-default", "default-value")
            CacheManager.putMemory("memory", 42)
            CacheManager.putFile("file", "payload", 3)
            assertEquals("value", CacheManager.get("k"))
            assertEquals("default-value", CacheManager.get("k-default"))
            assertEquals(42, CacheManager.getFromMemory("memory"))
            assertEquals(42, CacheManager.getInt("memory"))
            assertEquals("payload", CacheManager.getFile("file"))
            assertEquals(listOf(12, 0), backend.saveTimes)
            assertEquals(3, backend.lastFileSaveTime)
        } finally {
            CacheManager.install(null)
        }
    }

    @Test
    fun webCacheManagerPreservesJavascriptOverloadsAndSharedBackingStore() {
        val backend = FakeBackend()
        CacheManager.install(backend)
        try {
            WebCacheManager.putMemory("memory", "cached")
            assertEquals("cached", WebCacheManager.getFromMemory("memory"))

            WebCacheManager.put("value", "persisted", 17)
            assertEquals("persisted", WebCacheManager.get("value"))
            assertEquals(17, backend.lastSaveTime)
            assertEquals("persisted", WebCacheManager.get("value", true))
            assertEquals(true, backend.lastOnlyDisk)

            WebCacheManager.putFile("file", "file-body", 9)
            assertEquals("file-body", WebCacheManager.getFile("file"))
            assertEquals(9, backend.lastFileSaveTime)

            WebCacheManager.deleteMemory("memory")
            assertNull(WebCacheManager.getFromMemory("memory"))
            WebCacheManager.delete("value")
            assertNull(WebCacheManager.get("value"))

            val cacheManagerPutDefault = CacheManager::class.java.getMethod(
                "put", String::class.java, Any::class.java,
            )
            assertNotNull(cacheManagerPutDefault)
            val put = WebCacheManager::class.java.getMethod(
                "put", String::class.java, String::class.java, Int::class.javaPrimitiveType!!,
            )
            val putDefault = WebCacheManager::class.java.getMethod(
                "put", String::class.java, String::class.java,
            )
            val getDisk = WebCacheManager::class.java.getMethod(
                "get", String::class.java, Boolean::class.javaPrimitiveType!!,
            )
            val putFile = WebCacheManager::class.java.getMethod(
                "putFile", String::class.java, String::class.java, Int::class.javaPrimitiveType!!,
            )
            val putFileWithoutSaveTime = runCatching {
                WebCacheManager::class.java.getMethod(
                    "putFile", String::class.java, String::class.java,
                )
            }.getOrNull()
            assertNull(putFileWithoutSaveTime)
            assertNotNull(put.getAnnotation(JavascriptInterface::class.java))
            assertNotNull(putDefault.getAnnotation(JavascriptInterface::class.java))
            assertNotNull(getDisk.getAnnotation(JavascriptInterface::class.java))
            assertNotNull(putFile.getAnnotation(JavascriptInterface::class.java))
        } finally {
            CacheManager.install(null)
        }
    }

    private class FakeBackend : CacheManagerBackend {
        private val values = mutableMapOf<String, String>()
        private val memory = mutableMapOf<String, Any>()
        private val files = mutableMapOf<String, String>()
        var lastSaveTime = -1
        val saveTimes = mutableListOf<Int>()
        var lastFileSaveTime = -1
        var lastOnlyDisk = false
        override fun put(key: String, value: Any, saveTime: Int) { lastSaveTime = saveTime; saveTimes += saveTime; values[key] = value.toString() }
        override fun putMemory(key: String, value: Any) { memory[key] = value }
        override fun getFromMemory(key: String): Any? = memory[key]
        override fun deleteMemory(key: String) { memory.remove(key) }
        override fun get(key: String): String? = values[key]
        override fun get(key: String, onlyDisk: Boolean): String? {
            lastOnlyDisk = onlyDisk
            return values[key]
        }
        override fun getInt(key: String): Int? = (memory[key] as? Int) ?: values[key]?.toIntOrNull()
        override fun getLong(key: String): Long? = (memory[key] as? Long) ?: values[key]?.toLongOrNull()
        override fun getDouble(key: String): Double? = (memory[key] as? Double) ?: values[key]?.toDoubleOrNull()
        override fun getFloat(key: String): Float? = (memory[key] as? Float) ?: values[key]?.toFloatOrNull()
        override fun getByteArray(key: String): ByteArray? = null
        override fun putFile(key: String, value: String, saveTime: Int) { lastFileSaveTime = saveTime; files[key] = value }
        override fun getFile(key: String): String? = files[key]
        override fun delete(key: String) { values.remove(key); files.remove(key); memory.remove(key) }
        override fun clearSourceVariables() { memory.keys.removeAll { it.startsWith("v_") || it.startsWith("userInfo_") || it.startsWith("loginHeader_") || it.startsWith("sourceVariable_") || it.startsWith("infoMap_") } }
    }
}
