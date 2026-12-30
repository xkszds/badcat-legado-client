package app.badcat.client.runtime

import android.content.Context
import java.io.File
import java.io.IOException
import java.util.Collections
import java.util.HashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** App-global ACache backing used by Legado cache.putFile/getFile and shared script-file entries. */
interface SourceScriptFileCacheStore {
    fun get(sourceId: String, key: String): String?
    fun put(sourceId: String, key: String, value: String)
    fun getBytes(sourceId: String, key: String): ByteArray? = null
    fun putBytes(sourceId: String, key: String, value: ByteArray, saveTimeSeconds: Int = 0) {
        throw UnsupportedOperationException("Binary ACache storage is not connected")
    }
    fun remove(sourceId: String, key: String)
    fun clearSource(sourceId: String)
}

/** JVM fallback for tests; production uses the app-private disk implementation. */
object InMemorySourceScriptFileCacheStore : SourceScriptFileCacheStore {
    private val values = ConcurrentHashMap<String, Any>()
    override fun get(sourceId: String, key: String): String? = values[storageKey(sourceId, key)] as? String
    override fun put(sourceId: String, key: String, value: String) {
        values[storageKey(sourceId, key)] = value
    }
    override fun getBytes(sourceId: String, key: String): ByteArray? {
        val storageKey = storageKey(sourceId, key)
        val raw = (values[storageKey] as? ByteArray)?.clone() as? ByteArray ?: return null
        val separator = raw.indexOf(0x20)
        if (!hasACacheDateInfo(raw) || separator <= 14) return raw
        var timestamp = String(raw, 0, 13, Charsets.UTF_8)
        while (timestamp.startsWith("0")) timestamp = timestamp.substring(1)
        val savedAt = timestamp.toLongOrNull()
        val ttl = String(raw, 14, separator - 14, Charsets.UTF_8).toLongOrNull()
        if (savedAt != null && ttl != null &&
            System.currentTimeMillis() > savedAt + ttl * 1_000L
        ) {
            values.remove(storageKey)
            return null
        }
        return raw.copyOfRange(separator + 1, raw.size)
    }
    override fun putBytes(sourceId: String, key: String, value: ByteArray, saveTimeSeconds: Int) {
        val prefix = if (saveTimeSeconds == 0) byteArrayOf()
        else createACacheDateInfoBytes(System.currentTimeMillis(), saveTimeSeconds)
        values[storageKey(sourceId, key)] = prefix + value
    }
    override fun remove(sourceId: String, key: String) {
        values.remove(storageKey(sourceId, key))
    }
    override fun clearSource(sourceId: String) {
        val prefix = "$sourceId\n"
        values.keys.removeAll { it.startsWith(prefix) }
    }
    private fun storageKey(sourceId: String, key: String) = "$sourceId\n$key"
}

/**
 * App-private ACache-compatible file cache. The directory is the cache owner (ACache instance);
 * keys map to String.hashCode filenames and all entries share the 50,000,000-byte LRU budget.
 */
internal fun aCacheFileName(key: String): String = key.hashCode().toString()

private data class ACacheEvictionResult(
    val freedBytes: Long,
    val removed: Boolean,
)

private data class ACacheDirectoryState(
    val lock: Any,
    val manager: ACacheDirectoryLruManager,
)

private object ACacheDirectoryStateRegistry {
    private val states = ConcurrentHashMap<String, ACacheDirectoryState>()

    fun stateFor(directory: File): ACacheDirectoryState {
        val path = runCatching { directory.canonicalPath }.getOrElse { directory.absolutePath }
        return states.computeIfAbsent(path) {
            ACacheDirectoryState(Any(), ACacheDirectoryLruManager(directory))
        }
    }
}

internal fun aCacheDirectoryLock(directory: File): Any =
    ACacheDirectoryStateRegistry.stateFor(directory).lock

internal fun aCacheDirectoryLruManager(directory: File): ACacheDirectoryLruManager =
    ACacheDirectoryStateRegistry.stateFor(directory).manager

/**
 * Process-global ACacheManager state for one canonical cache directory.
 *
 * The asynchronous initial scan, access-date map, atomic byte/count accounting, and
 * put/remove quirks intentionally follow the pinned ACacheManager implementation.
 */
internal class ACacheDirectoryLruManager(
    private val cacheDir: File,
    private val sizeLimit: Long = MAX_CACHE_BYTES,
    private val countLimit: Int = Int.MAX_VALUE,
    private val startInitialization: (Runnable) -> Unit = { task -> Thread(task).start() },
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val cacheSize = AtomicLong()
    private val cacheCount = AtomicInteger()
    private val lastUsageDates = Collections.synchronizedMap(HashMap<File, Long>())

    init {
        startInitialization(Runnable { calculateCacheSizeAndCacheCount() })
    }

    /** Resolve a cache path without marking it as accessed; upstream put() uses newFile(). */
    fun newFile(key: String): File = File(cacheDir, aCacheFileName(key))

    operator fun get(key: String): File {
        val file = newFile(key)
        val currentTime = nowMillis()
        file.setLastModified(currentTime)
        lastUsageDates[file] = currentTime
        return file
    }

    fun put(file: File) {
        try {
            var currentCount = cacheCount.get()
            while (currentCount + 1 > countLimit) {
                val eviction = removeNext()
                if (!eviction.removed) break
                cacheSize.addAndGet(-eviction.freedBytes)
                currentCount = cacheCount.addAndGet(-1)
            }
            cacheCount.addAndGet(1)

            val valueSize = calculateSize(file)
            var currentSize = cacheSize.get()
            while (currentSize + valueSize > sizeLimit) {
                val eviction = removeNext()
                // Upstream can spin forever if its usage map contains no deletable file.
                // Stop only that no-progress failure case; successful zero-byte deletes still
                // advance to the next LRU entry.
                if (!eviction.removed) break
                currentSize = cacheSize.addAndGet(-eviction.freedBytes)
            }
            cacheSize.addAndGet(valueSize)

            val currentTime = nowMillis()
            file.setLastModified(currentTime)
            lastUsageDates[file] = currentTime
        } catch (_: Exception) {
            // Pinned ACacheManager suppresses cache bookkeeping failures.
        }
    }

    fun remove(key: String): Boolean = get(key).delete()

    fun clear() {
        try {
            lastUsageDates.clear()
            cacheSize.set(0L)
            val files = cacheDir.listFiles()
            if (files != null) files.forEach { it.delete() }
        } catch (_: Exception) {
            // Pinned ACacheManager suppresses clear failures.
        }
    }

    private fun calculateCacheSizeAndCacheCount() {
        try {
            var size = 0
            var count = 0
            val cachedFiles = cacheDir.listFiles()
            if (cachedFiles != null) {
                for (cachedFile in cachedFiles) {
                    size += calculateSize(cachedFile).toInt()
                    count += 1
                    lastUsageDates[cachedFile] = cachedFile.lastModified()
                }
                cacheSize.set(size.toLong())
                cacheCount.set(count)
            }
        } catch (_: Exception) {
            // Pinned ACacheManager suppresses scan failures.
        }
    }

    private fun removeNext(): ACacheEvictionResult {
        try {
            if (lastUsageDates.isEmpty()) return ACacheEvictionResult(0L, false)
            var oldestUsage: Long? = null
            var oldestFile: File? = null
            val entries = lastUsageDates.entries
            synchronized(lastUsageDates) {
                for ((file, lastUsed) in entries) {
                    if (oldestFile == null || lastUsed < oldestUsage!!) {
                        oldestUsage = lastUsed
                        oldestFile = file
                    }
                }
            }
            if (oldestFile != null) {
                val fileSize = calculateSize(oldestFile)
                val removed = oldestFile.delete()
                if (removed) lastUsageDates.remove(oldestFile)
                return ACacheEvictionResult(fileSize, removed)
            }
            return ACacheEvictionResult(0L, false)
        } catch (_: Exception) {
            return ACacheEvictionResult(0L, false)
        }
    }

    private fun calculateSize(file: File): Long = file.length()

    private companion object {
        const val MAX_CACHE_BYTES = 50L * 1000L * 1000L
    }
}

@Suppress("UNUSED_PARAMETER")
class FileSourceScriptCacheStore(
    context: Context,
    directoryName: String = "ACache",
) : SourceScriptFileCacheStore {
    private val directory = File(context.applicationContext.cacheDir, directoryName).apply { mkdirs() }
    private val directoryLock = aCacheDirectoryLock(directory)
    private val cacheManager = aCacheDirectoryLruManager(directory)

    @Synchronized
    override fun get(sourceId: String, key: String): String? = synchronized(directoryLock) {
        val file = cacheManager[key]
        if (!file.isFile) return@synchronized null
        try {
            file.readText(Charsets.UTF_8)
        } catch (_: IOException) {
            null
        }
    }

    @Synchronized
    override fun put(sourceId: String, key: String, value: String) = synchronized(directoryLock) {
        try {
            val file = cacheManager.newFile(key)
            file.writeText(value, Charsets.UTF_8)
            cacheManager.put(file)
        } catch (_: Exception) {
            // ACache.put catches and logs storage failures instead of failing the source script.
        }
    }

    @Synchronized
    override fun getBytes(sourceId: String, key: String): ByteArray? = synchronized(directoryLock) {
        val file = cacheManager[key]
        if (!file.isFile) return@synchronized null
        try {
            val raw = file.readBytes()
            val separator = raw.indexOf(0x20)
            if (hasACacheDateInfo(raw) && separator > 14) {
                var timestamp = String(raw, 0, 13, Charsets.UTF_8)
                while (timestamp.startsWith("0")) timestamp = timestamp.substring(1)
                val savedAt = timestamp.toLongOrNull()
                val ttl = String(raw, 14, separator - 14, Charsets.UTF_8).toLongOrNull()
                if (savedAt != null && ttl != null &&
                    System.currentTimeMillis() > savedAt + ttl * 1_000L
                ) {
                    remove(sourceId, key)
                    null
                } else {
                    raw.copyOfRange(separator + 1, raw.size)
                }
            } else raw
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    override fun putBytes(sourceId: String, key: String, value: ByteArray, saveTimeSeconds: Int) = synchronized(directoryLock) {
        val prefix = if (saveTimeSeconds == 0) byteArrayOf()
        else createACacheDateInfoBytes(System.currentTimeMillis(), saveTimeSeconds)
        val file = cacheManager.newFile(key)
        file.writeBytes(prefix + value)
        cacheManager.put(file)
    }

    @Synchronized
    override fun remove(sourceId: String, key: String) {
        synchronized(directoryLock) { cacheManager.remove(key) }
    }

    @Synchronized
    override fun clearSource(sourceId: String) {
        // ACache entries are owned by this cache directory, not by an individual source.
    }

}

private fun hasACacheDateInfo(data: ByteArray): Boolean =
    data.size > 15 && data[13] == '-'.code.toByte() && data.indexOf(0x20) > 14

private fun createACacheDateInfoBytes(nowMillis: Long, saveTimeSeconds: Int): ByteArray =
    (nowMillis.toString().padStart(13, '0') + "-$saveTimeSeconds ").toByteArray(Charsets.UTF_8)

private fun ByteArray.indexOf(value: Int): Int {
    for (index in indices) if ((this[index].toInt() and 0xff) == value) return index
    return -1
}
