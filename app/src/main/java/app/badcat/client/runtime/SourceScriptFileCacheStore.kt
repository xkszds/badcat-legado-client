package app.badcat.client.runtime

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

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

private object ACacheDirectoryLockRegistry {
    private val locks = ConcurrentHashMap<String, Any>()

    fun lockFor(directory: File): Any {
        val path = runCatching { directory.canonicalPath }.getOrElse { directory.absolutePath }
        return locks.computeIfAbsent(path) { Any() }
    }
}

internal fun aCacheDirectoryLock(directory: File): Any = ACacheDirectoryLockRegistry.lockFor(directory)

@Suppress("UNUSED_PARAMETER")
class FileSourceScriptCacheStore(
    context: Context,
    directoryName: String = "ACache",
) : SourceScriptFileCacheStore {
    private val directory = File(context.applicationContext.cacheDir, directoryName).apply { mkdirs() }
    private val directoryLock = aCacheDirectoryLock(directory)

    @Synchronized
    override fun get(sourceId: String, key: String): String? = synchronized(directoryLock) {
        val target = AtomicFile(cacheFile(key))
        target.baseFile.setLastModified(System.currentTimeMillis())
        if (!target.baseFile.isFile) return@synchronized null
        try {
            target.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: IOException) {
            null
        }
    }

    @Synchronized
    override fun put(sourceId: String, key: String, value: String) = synchronized(directoryLock) {
        val target = AtomicFile(cacheFile(key))
        var output: java.io.FileOutputStream? = null
        var finished = false
        try {
            val stream = target.startWrite()
            output = stream
            stream.write(value.toByteArray(Charsets.UTF_8))
            stream.flush()
            target.finishWrite(stream)
            finished = true
            prune()
        } catch (_: Exception) {
            if (!finished) output?.let { stream -> runCatching { target.failWrite(stream) } }
            // ACache.put catches and logs storage failures instead of failing the source script.
        }
    }

    @Synchronized
    override fun getBytes(sourceId: String, key: String): ByteArray? = synchronized(directoryLock) {
        val target = AtomicFile(cacheFile(key))
        target.baseFile.setLastModified(System.currentTimeMillis())
        if (!target.baseFile.isFile) return@synchronized null
        try {
            val raw = target.openRead().use { it.readBytes() }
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
        val bytes = prefix + value
        val target = AtomicFile(cacheFile(key))
        var output: java.io.FileOutputStream? = null
        var finished = false
        try {
            val stream = target.startWrite()
            output = stream
            stream.write(bytes)
            stream.flush()
            target.finishWrite(stream)
            finished = true
            prune()
        } catch (error: Exception) {
            if (!finished) {
                try {
                    output?.let(target::failWrite)
                } catch (cleanup: Exception) {
                    error.addSuppressed(cleanup)
                }
            }
            throw error
        }
    }

    @Synchronized
    override fun remove(sourceId: String, key: String) = synchronized(directoryLock) {
        val file = cacheFile(key)
        file.setLastModified(System.currentTimeMillis())
        AtomicFile(file).delete()
    }

    @Synchronized
    override fun clearSource(sourceId: String) {
        // ACache entries are owned by this cache directory, not by an individual source.
    }

    private fun cacheFile(key: String): File =
        File(directory, aCacheFileName(key))

    private fun prune() {
        val files = directory.listFiles()?.filter { it.isFile } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_CACHE_BYTES) return
        files.sortedBy { it.lastModified() }.forEach { file ->
            if (total <= MAX_CACHE_BYTES) return
            val size = file.length()
            if (file.delete()) total -= size
        }
    }

    private companion object {
        const val MAX_CACHE_BYTES = 50L * 1000L * 1000L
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
