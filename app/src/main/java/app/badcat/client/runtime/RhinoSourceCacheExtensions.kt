package app.badcat.client.runtime

import io.legado.app.help.CacheManagerBackend
import java.util.LinkedHashMap

/**
 * Pinned WebCacheManager surface backed by app-global CacheManager/ACache state.
 * Entries are not owned by an individual book source and survive source-scope disposal.
 */
class RhinoSourceCacheExtensions(
    private val store: SourceScriptKeyValueStore,
    private val fileStore: SourceScriptFileCacheStore = InMemorySourceScriptFileCacheStore,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : CacheManagerBackend {
    override fun getFromMemory(key: String): Any? = LegadoCacheMemoryStore.get(key)

    override fun putMemory(key: String, value: Any) {
        LegadoCacheMemoryStore.put(key, value)
    }

    override fun deleteMemory(key: String) {
        LegadoCacheMemoryStore.remove(key)
    }

    override fun get(key: String): String? =
        getLegadoGlobalCacheValue(store, key, nowMillis())

    override fun get(key: String, onlyDisk: Boolean): String? =
        if (onlyDisk) getLegadoGlobalCacheValue(store, key, nowMillis(), includeMemory = false)
        else get(key)

    override fun put(key: String, value: Any, saveTime: Int) = synchronized(LegadoCacheManagerMonitor) {
        require(
            !key.startsWith("sourceVariable_") || value.toString().length <= MAX_SOURCE_VARIABLE_CHARS,
        ) { "Source variable exceeds $MAX_SOURCE_VARIABLE_CHARS characters" }
        if (value is ByteArray) {
            fileStore.putBytes(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key, value, saveTime)
        } else {
            putLegadoGlobalCacheValue(store, key, value.toString(), saveTime.toLong(), nowMillis())
        }
    }

    fun put(key: String, value: Any) = put(key, value, 0)

    override fun getInt(key: String): Int? =
        (getFromMemory(key) as? Int) ?: get(key, true)?.toIntOrNull()

    override fun getLong(key: String): Long? =
        (getFromMemory(key) as? Long) ?: get(key, true)?.toLongOrNull()

    override fun getDouble(key: String): Double? =
        (getFromMemory(key) as? Double) ?: get(key, true)?.toDoubleOrNull()

    override fun getFloat(key: String): Float? =
        (getFromMemory(key) as? Float) ?: get(key, true)?.toFloatOrNull()

    override fun getByteArray(key: String): ByteArray? =
        fileStore.getBytes(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key)

    override fun putFile(key: String, value: String, saveTime: Int) {
        val seconds = saveTime.toLong()
        val raw = if (seconds == 0L) {
            value
        } else {
            createACacheDateInfo(nowMillis(), seconds) + value
        }
        fileStore.put(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key, raw)
    }

    override fun getFile(key: String): String? {
        val raw = fileStore.get(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key) ?: return null
        if (!hasACacheDateInfo(raw)) return raw
        val separator = raw.indexOf(' ')
        var savedAtText = raw.substring(0, 13)
        while (savedAtText.startsWith("0")) {
            savedAtText = savedAtText.substring(1)
        }
        val savedAt = savedAtText.toLongOrNull()
        val saveTime = raw.substring(14, separator).toLongOrNull()
        if (savedAt != null && saveTime != null &&
            nowMillis() > savedAt + saveTime * 1_000L
        ) {
            fileStore.remove(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key)
            return null
        }
        return raw.substring(separator + 1)
    }

    @kotlin.jvm.JvmSynthetic
    override fun clearSourceVariables() = LegadoCacheMemoryStore.clearSourceVariables()

    override fun delete(key: String) = synchronized(LegadoCacheManagerMonitor) {
        deleteLegadoGlobalCacheValue(store, key)
        fileStore.remove(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key)
    }
}

private const val MAX_SOURCE_VARIABLE_CHARS = 16 * 1024

private object LegadoCacheManagerMonitor

internal const val LEGADO_GLOBAL_CACHE_NAMESPACE = "__legado_cache_manager__"
internal const val LEGADO_GLOBAL_FILE_CACHE_NAMESPACE = "__legado_acache__"

internal fun getLegadoGlobalCacheValue(
    store: SourceScriptKeyValueStore,
    key: String,
    now: Long,
    includeMemory: Boolean = true,
): String? = synchronized(LegadoCacheManagerMonitor) {
    if (includeMemory) {
        (LegadoCacheMemoryStore.get(key) as? String)?.let { return@synchronized it }
    }
    val raw = store.get(LEGADO_GLOBAL_CACHE_NAMESPACE, key) ?: return@synchronized null
    val separator = raw.indexOf('\n')
    if (separator < 0) return@synchronized null
    val expiresAt = raw.substring(0, separator).toLongOrNull() ?: return@synchronized null
    if (expiresAt != 0L && now >= expiresAt) return@synchronized null
    val value = raw.substring(separator + 1)
    if (includeMemory && expiresAt == 0L) LegadoCacheMemoryStore.put(key, value)
    value
}

internal fun putLegadoGlobalCacheValue(
    store: SourceScriptKeyValueStore,
    key: String,
    value: String,
    saveTimeSeconds: Long,
    now: Long,
) = synchronized(LegadoCacheManagerMonitor) {
    val expiresAt = cacheExpiry(now, saveTimeSeconds)
    store.put(LEGADO_GLOBAL_CACHE_NAMESPACE, key, "$expiresAt\n$value")
    if (expiresAt == 0L) LegadoCacheMemoryStore.put(key, value)
    else LegadoCacheMemoryStore.remove(key)
}

internal fun deleteLegadoGlobalCacheValue(store: SourceScriptKeyValueStore, key: String) =
    synchronized(LegadoCacheManagerMonitor) {
        store.remove(LEGADO_GLOBAL_CACHE_NAMESPACE, key)
        LegadoCacheMemoryStore.remove(key)
    }

private fun hasACacheDateInfo(value: String): Boolean =
    value.length > 15 && value[13] == '-' && value.indexOf(' ') > 14

private fun createACacheDateInfo(now: Long, saveTimeSeconds: Long): String {
    val timestamp = now.toString().padStart(13, '0')
    return "$timestamp-$saveTimeSeconds "
}

private fun cacheExpiry(now: Long, saveTimeSeconds: Long): Long =
    if (saveTimeSeconds == 0L) 0L else now + saveTimeSeconds * 1_000L

/** Access-ordered LRU matching AndroidX LruCache.put() and CacheManager's 50 MiB budget. */
internal class LegadoMemoryLruCache(
    private val maxBytes: Long = 50L * 1024L * 1024L,
) {
    private val values = LinkedHashMap<String, Any>(16, 0.75f, true)
    private var currentBytes = 0L

    init {
        require(maxBytes > 0L)
    }

    @Synchronized
    fun get(key: String): Any? = values[key]

    @Synchronized
    fun put(key: String, value: Any) {
        // LinkedHashMap is access ordered: replacing a key also makes it most recently used.
        // AndroidX LruCache inserts first and trims afterwards, even when the new value alone
        // exceeds maxSize. In that case older entries and finally the new entry are evicted.
        val previous = values.put(key, value)
        if (previous != null) currentBytes -= sizeOf(previous)
        currentBytes += sizeOf(value)
        trimToSize()
    }

    @Synchronized
    fun remove(key: String) {
        values.remove(key)?.let { currentBytes -= sizeOf(it) }
    }

    @Synchronized
    fun removeMatching(predicate: (String) -> Boolean) {
        val iterator = values.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (predicate(entry.key)) {
                currentBytes -= sizeOf(entry.value)
                iterator.remove()
            }
        }
    }

    private fun trimToSize() {
        val iterator = values.entries.iterator()
        while (currentBytes > maxBytes && iterator.hasNext()) {
            val eldest = iterator.next()
            currentBytes -= sizeOf(eldest.value)
            iterator.remove()
        }
    }

    private fun sizeOf(value: Any): Long = 40L + 2L * value.toString().length
}

internal object LegadoCacheMemoryStore {
    private val cache = LegadoMemoryLruCache()

    fun get(key: String): Any? = cache.get(key)

    fun put(key: String, value: Any) = cache.put(key, value)

    fun remove(key: String) = cache.remove(key)

    fun clearSourceVariables() = cache.removeMatching { key ->
        key.startsWith("v_") || key.startsWith("userInfo_") ||
            key.startsWith("loginHeader_") || key.startsWith("sourceVariable_") ||
            key.startsWith("infoMap_")
    }
}
