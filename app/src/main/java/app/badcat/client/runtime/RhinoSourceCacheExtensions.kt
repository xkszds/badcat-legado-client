package app.badcat.client.runtime

import java.util.LinkedHashMap

/**
 * Legado CacheManager-compatible helpers.
 *
 * CacheManager keys are app-global. String values use the global durable cache
 * namespace; file values use the global ACache namespace and its shared 50 MB
 * eviction budget. They are deliberately not cleared with one source's scope.
 */
class RhinoSourceCacheExtensions(
    private val store: SourceScriptKeyValueStore,
    private val fileStore: SourceScriptFileCacheStore = InMemorySourceScriptFileCacheStore,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    fun getFromMemory(key: String): Any? = LegadoCacheMemoryStore.get(key)

    fun putMemory(key: String, value: Any?): Any? {
        if (value == null) LegadoCacheMemoryStore.remove(key)
        else LegadoCacheMemoryStore.put(key, value)
        return value
    }

    fun deleteMemory(key: String) {
        LegadoCacheMemoryStore.remove(key)
    }

    fun get(key: String): String? =
        getLegadoGlobalCacheValue(store, key, nowMillis())

    fun put(key: String, value: String): String = put(key, value, 0L)

    /** saveTime follows Legado's seconds unit; zero means no expiry. */
    fun put(key: String, value: String, saveTime: Number): String {
        putLegadoGlobalCacheValue(store, key, value, saveTime.toLong(), nowMillis())
        return value
    }

    fun delete(key: String) {
        deleteLegadoGlobalCacheValue(store, key)
        LegadoCacheMemoryStore.remove(key)
        fileStore.remove(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key)
    }

    fun putFile(key: String, value: String): String = putFile(key, value, 0L)

    /** ACache-compatible global file cache; the store enforces its shared 50 MB LRU budget. */
    fun putFile(key: String, value: String, saveTime: Number): String {
        val seconds = saveTime.toLong()
        val raw = if (seconds == 0L) {
            value
        } else {
            createACacheDateInfo(nowMillis(), seconds) + value
        }
        fileStore.put(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key, raw)
        return value
    }

    fun getFile(key: String): String? {
        val raw = fileStore.get(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key) ?: return null
        if (!hasACacheDateInfo(raw)) return raw
        val separator = raw.indexOf(' ')
        val savedAt = raw.substring(0, 13).toLongOrNull()
        val saveTime = raw.substring(14, separator).toLongOrNull()
        if (savedAt != null && saveTime != null &&
            nowMillis() > savedAt + saveTime * 1_000L
        ) {
            fileStore.remove(LEGADO_GLOBAL_FILE_CACHE_NAMESPACE, key)
            return null
        }
        return raw.substring(separator + 1)
    }

    /** Source-scope disposal must not erase CacheManager's app-global entries. */
    fun clear() = Unit
}

internal const val LEGADO_GLOBAL_CACHE_NAMESPACE = "__legado_cache_manager__"
internal const val LEGADO_GLOBAL_FILE_CACHE_NAMESPACE = "__legado_acache__"

internal fun getLegadoGlobalCacheValue(
    store: SourceScriptKeyValueStore,
    key: String,
    now: Long,
): String? {
    (LegadoCacheMemoryStore.get(key) as? String)?.let { return it }
    val raw = store.get(LEGADO_GLOBAL_CACHE_NAMESPACE, key) ?: return null
    val separator = raw.indexOf('\n')
    if (separator < 0) {
        store.remove(LEGADO_GLOBAL_CACHE_NAMESPACE, key)
        return null
    }
    val expiresAt = raw.substring(0, separator).toLongOrNull()
    if (expiresAt == null || (expiresAt != 0L && now >= expiresAt)) {
        store.remove(LEGADO_GLOBAL_CACHE_NAMESPACE, key)
        LegadoCacheMemoryStore.remove(key)
        return null
    }
    val value = raw.substring(separator + 1)
    if (expiresAt == 0L) LegadoCacheMemoryStore.put(key, value)
    return value
}

internal fun putLegadoGlobalCacheValue(
    store: SourceScriptKeyValueStore,
    key: String,
    value: String,
    saveTimeSeconds: Long,
    now: Long,
) {
    val expiresAt = cacheExpiry(now, saveTimeSeconds)
    store.put(LEGADO_GLOBAL_CACHE_NAMESPACE, key, "$expiresAt\n$value")
    if (expiresAt == 0L) LegadoCacheMemoryStore.put(key, value)
    else LegadoCacheMemoryStore.remove(key)
}

internal fun deleteLegadoGlobalCacheValue(store: SourceScriptKeyValueStore, key: String) {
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

/** Process-global LRU with the pinned CacheManager 50 MiB value-size accounting. */
private object LegadoCacheMemoryStore {
    private const val MAX_BYTES = 50L * 1024L * 1024L
    private val values = LinkedHashMap<String, Any>(16, 0.75f, true)
    private var currentBytes = 0L

    @Synchronized
    fun get(key: String): Any? = values[key]

    @Synchronized
    fun put(key: String, value: Any) {
        values.remove(key)?.let { currentBytes -= sizeOf(it) }
        val valueBytes = sizeOf(value)
        if (valueBytes > MAX_BYTES) return
        values[key] = value
        currentBytes += valueBytes
        val iterator = values.entries.iterator()
        while (currentBytes > MAX_BYTES && iterator.hasNext()) {
            val eldest = iterator.next()
            currentBytes -= sizeOf(eldest.value)
            iterator.remove()
        }
    }

    @Synchronized
    fun remove(key: String) {
        values.remove(key)?.let { currentBytes -= sizeOf(it) }
    }

    private fun sizeOf(value: Any): Long = 40L + 2L * value.toString().length
}
