package app.badcat.client.runtime

import android.content.Context
import java.io.File

/**
 * Shared app-private filesystem exposed through Legado's relative externalCache paths.
 * It is deliberately separate from SourceScriptFileCacheStore: upstream file helpers are
 * app-cache-relative and are not source-scoped key/value entries.
 */
interface SourceScriptLocalFileStore {
    fun readFile(path: String): ByteArray?
    fun writeFile(path: String, bytes: ByteArray)
    fun deleteFile(path: String): Boolean
    fun listFiles(path: String): List<String>?
}

/** In-memory implementation for JVM/runtime tests. */
class InMemorySourceScriptLocalFileStore(
    root: File = File(System.getProperty("java.io.tmpdir"), "badcat-legado-script-files"),
) : SourceScriptLocalFileStore {
    private val root = root.absoluteFile
    private val values = linkedMapOf<String, ByteArray>()

    @Synchronized
    override fun readFile(path: String): ByteArray? {
        val file = resolve(path)
        values[file.path]?.let { return it.copyOf() }
        val prefix = file.path.trimEnd(File.separatorChar) + File.separator
        check(values.keys.none { it.startsWith(prefix) }) { "Is a directory" }
        return null
    }

    @Synchronized
    override fun writeFile(path: String, bytes: ByteArray) {
        val file = resolve(path)
        values[file.path] = bytes.copyOf()
    }

    @Synchronized
    override fun deleteFile(path: String): Boolean {
        val target = resolve(path)
        val prefix = target.path + File.separator
        val keys = values.keys.filter { it == target.path || it.startsWith(prefix) }
        keys.forEach { key -> values.remove(key) }
        return keys.isNotEmpty()
    }

    @Synchronized
    override fun listFiles(path: String): List<String>? {
        val folder = resolve(path)
        val prefix = folder.path.trimEnd(File.separatorChar) + File.separator
        if (values.keys.none { it.startsWith(prefix) }) return null
        return values.keys.asSequence()
            .filter { it.startsWith(prefix) }
            .map { it.removePrefix(prefix).substringBefore(File.separator) }
            .distinct()
            .map { child -> if (path.endsWith(File.separator)) path + child else path + File.separator + child }
            .toList()
    }

    private fun resolve(path: String): File {
        val raw = if (path.startsWith(File.separator)) File(root.absolutePath + path) else File(root, path)
        val target = raw.canonicalFile
        val safeDir = (root.parentFile ?: root).canonicalFile
        require(target.path == safeDir.path || target.path.startsWith(safeDir.path + File.separator)) {
            "非法路径"
        }
        return target
    }
}

/** Production implementation rooted at Context.externalCacheDir, falling back to cacheDir. */
class FileSourceScriptLocalFileStore(context: Context) : SourceScriptLocalFileStore {
    private val root = (context.applicationContext.externalCacheDir
        ?: context.applicationContext.cacheDir).absoluteFile
    private val safeDir = (root.parentFile ?: root).canonicalFile

    override fun readFile(path: String): ByteArray? {
        val file = resolve(path)
        return if (file.exists()) file.readBytes() else null
    }

    override fun writeFile(path: String, bytes: ByteArray) {
        val file = resolve(path)
        file.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) error("Unable to create parent directory")
        }
        file.writeBytes(bytes)
    }

    override fun deleteFile(path: String): Boolean {
        val file = resolve(path)
        if (!file.exists()) return false
        return file.deleteRecursively()
    }

    override fun listFiles(path: String): List<String>? {
        val folder = resolve(path)
        val children = folder.listFiles() ?: return null
        return children.map { child ->
            val relative = child.absoluteFile.relativeTo(root.absoluteFile).path
            File.separator + relative
        }
    }

    private fun resolve(path: String): File {
        val rawPath = if (path.startsWith(File.separator)) {
            root.absolutePath + path
        } else {
            root.absolutePath + File.separator + path
        }
        val target = File(rawPath).canonicalFile
        require(target.path == safeDir.path || target.path.startsWith(safeDir.path + File.separator)) {
            "非法路径"
        }
        return target
    }
}
