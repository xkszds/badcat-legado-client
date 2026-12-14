package app.badcat.client.runtime

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/** App-global ACache backing used by Legado cache.putFile/getFile and shared script-file entries. */
interface SourceScriptFileCacheStore {
    fun get(sourceId: String, key: String): String?
    fun put(sourceId: String, key: String, value: String)
    fun remove(sourceId: String, key: String)
    fun clearSource(sourceId: String)
}

/** JVM fallback for tests; production uses the app-private disk implementation. */
object InMemorySourceScriptFileCacheStore : SourceScriptFileCacheStore {
    private val values = ConcurrentHashMap<String, String>()
    override fun get(sourceId: String, key: String): String? = values[storageKey(sourceId, key)]
    override fun put(sourceId: String, key: String, value: String) {
        values[storageKey(sourceId, key)] = value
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
 * App-private, atomic file cache with the pinned ACache 50,000,000-byte global budget.
 * The first key component is a logical namespace, not source ownership. All namespaces share
 * one global LRU budget, matching Legado's single ACache instance.
 */
class FileSourceScriptCacheStore(context: Context) : SourceScriptFileCacheStore {
    private val directory = File(context.applicationContext.cacheDir, CACHE_DIRECTORY).apply { mkdirs() }

    @Synchronized
    override fun get(sourceId: String, key: String): String? {
        val target = AtomicFile(cacheFile(sourceId, key))
        if (!target.baseFile.isFile) return null
        target.baseFile.setLastModified(System.currentTimeMillis())
        return runCatching {
            target.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull()
    }

    @Synchronized
    override fun put(sourceId: String, key: String, value: String) {
        val encoded = value.toByteArray(Charsets.UTF_8)
        val target = AtomicFile(cacheFile(sourceId, key))
        val output = target.startWrite()
        try {
            output.write(encoded)
            output.flush()
            target.finishWrite(output)
            prune()
        } catch (error: Exception) {
            target.failWrite(output)
            throw error
        }
    }

    @Synchronized
    override fun remove(sourceId: String, key: String) {
        AtomicFile(cacheFile(sourceId, key)).delete()
    }

    @Synchronized
    override fun clearSource(sourceId: String) {
        val prefix = digest(sourceId) + "_"
        directory.listFiles()?.filter { it.isFile && it.name.startsWith(prefix) }?.forEach { it.delete() }
    }

    private fun cacheFile(sourceId: String, key: String): File =
        File(directory, digest(sourceId) + "_" + digest(key) + ".cache")

    private fun prune() {
        val files = directory.listFiles()?.filter { it.isFile && it.extension == "cache" } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_CACHE_BYTES) return
        files.sortedBy { it.lastModified() }.forEach { file ->
            if (total <= MAX_CACHE_BYTES) return
            val size = file.length()
            if (file.delete()) total -= size
        }
    }

    private fun digest(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }

    private companion object {
        const val CACHE_DIRECTORY = "legado_source_file_cache"
        const val MAX_CACHE_BYTES = 50L * 1000L * 1000L
    }
}
