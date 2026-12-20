package io.legado.app.help

import android.webkit.JavascriptInterface
import androidx.annotation.Keep

/** App-runtime contract for the pinned Legado global CacheManager API. */
interface CacheManagerBackend {
    fun put(key: String, value: Any, saveTime: Int = 0)
    fun putMemory(key: String, value: Any)
    fun getFromMemory(key: String): Any?
    fun deleteMemory(key: String)
    fun get(key: String): String?
    fun get(key: String, onlyDisk: Boolean): String?
    fun getInt(key: String): Int?
    fun getLong(key: String): Long?
    fun getDouble(key: String): Double?
    fun getFloat(key: String): Float?
    fun getByteArray(key: String): ByteArray?
    fun putFile(key: String, value: String, saveTime: Int = 0)
    fun getFile(key: String): String?
    fun delete(key: String)
    fun clearSourceVariables()
}

@Keep
@Suppress("unused")
object CacheManager {
    @Volatile private var backend: CacheManagerBackend? = null
    internal fun install(value: CacheManagerBackend?) { synchronized(this) { backend = value } }
    internal fun currentBackend(): CacheManagerBackend? = backend
    internal fun installIfAbsent(value: CacheManagerBackend) {
        synchronized(this) {
            if (backend == null) backend = value
        }
    }
    private fun backend(): CacheManagerBackend =
        checkNotNull(backend) { "Legado CacheManager host is not initialized" }

    @JvmOverloads fun put(key: String, value: Any, saveTime: Int = 0) = backend().put(key, value, saveTime)
    fun putMemory(key: String, value: Any) = backend().putMemory(key, value)
    fun getFromMemory(key: String): Any? = backend().getFromMemory(key)
    fun deleteMemory(key: String) = backend().deleteMemory(key)
    fun get(key: String): String? = backend().get(key)
    fun get(key: String, onlyDisk: Boolean): String? = backend().get(key, onlyDisk)
    fun getInt(key: String): Int? = backend().getInt(key)
    fun getLong(key: String): Long? = backend().getLong(key)
    fun getDouble(key: String): Double? = backend().getDouble(key)
    fun getFloat(key: String): Float? = backend().getFloat(key)
    fun getByteArray(key: String): ByteArray? = backend().getByteArray(key)
    @JvmOverloads fun putFile(key: String, value: String, saveTime: Int = 0) = backend().putFile(key, value, saveTime)
    fun getFile(key: String): String? = backend().getFile(key)
    fun delete(key: String) = backend().delete(key)
    fun clearSourceVariables() { backend?.clearSourceVariables() }
}

/**
 * Pinned WebView-facing cache facade. This is intentionally separate from the
 * app/runtime CacheManager object while sharing its app-global backing stores.
 */
@Keep
@Suppress("unused")
object WebCacheManager {
    @JvmOverloads
    @JavascriptInterface
    fun put(key: String, value: String, saveTime: Int = 0) {
        CacheManager.put(key, value, saveTime)
    }

    @JavascriptInterface
    fun putMemory(key: String, value: String) {
        CacheManager.putMemory(key, value)
    }

    @JavascriptInterface
    fun getFromMemory(key: String): String? =
        CacheManager.getFromMemory(key)?.toString()

    @JavascriptInterface
    fun deleteMemory(key: String) {
        CacheManager.deleteMemory(key)
    }

    @JavascriptInterface
    fun get(key: String): String? = CacheManager.get(key)

    @JavascriptInterface
    fun get(key: String, onlyDisk: Boolean): String? =
        CacheManager.get(key, onlyDisk)

    @JavascriptInterface
    fun putFile(key: String, value: String, saveTime: Int = 0) {
        CacheManager.putFile(key, value, saveTime)
    }

    @JavascriptInterface
    fun getFile(key: String): String? = CacheManager.getFile(key)

    @JavascriptInterface
    fun delete(key: String) {
        CacheManager.delete(key)
    }
}
