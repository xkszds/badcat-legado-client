package app.badcat.client.runtime

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream

private val WINDOWS_DRIVE_ARCHIVE_PATH = Regex("^[A-Za-z]:.*")

/** Match ArchivePathUtils.prepareArchiveEntryFile permissions for newly created entries. */
internal fun createArchiveEntryFile(file: File): Boolean {
    if (!file.exists() && file.createNewFile()) {
        file.setReadable(true)
        file.setExecutable(true)
        return true
    }
    return false
}

/** Match pinned ArchivePathUtils.prepareArchiveEntryFile, including its existing-file behavior. */
internal fun prepareArchiveEntryFile(destDir: File, entryName: String, isDirectory: Boolean): File {
    var entryFile = resolveArchiveEntryPath(destDir, entryName)
    if (isDirectory) {
        if (!entryFile.exists() && !entryFile.mkdirs() && !entryFile.isDirectory) {
            throw java.io.FileNotFoundException("Unable to create archive directory: $entryFile")
        }
        return resolveArchiveEntryPath(destDir, entryName)
    }

    val parent = entryFile.parentFile
    if (parent != null && !parent.exists() && !parent.mkdirs() && !parent.isDirectory) {
        throw java.io.FileNotFoundException("Unable to create archive directory: $parent")
    }
    entryFile = resolveArchiveEntryPath(destDir, entryName)
    createArchiveEntryFile(entryFile)
    return resolveArchiveEntryPath(destDir, entryName)
}

/** ParcelFileDescriptor.MODE_WRITE_ONLY does not imply MODE_TRUNCATE. */
internal fun writeArchiveEntryWithoutTruncating(file: File, writer: (OutputStream) -> Unit) {
    java.nio.channels.FileChannel.open(file.toPath(), java.nio.file.StandardOpenOption.WRITE).use { channel ->
        writer(java.nio.channels.Channels.newOutputStream(channel))
    }
}

/** Match the pinned ArchivePathUtils absolute-path and canonical-child checks. */
internal fun resolveArchiveEntryPath(baseDir: File, entryName: String): File {
    if (entryName.startsWith('/') ||
        entryName.startsWith(92.toChar()) ||
        WINDOWS_DRIVE_ARCHIVE_PATH.matches(entryName) ||
        File(entryName).isAbsolute
    ) {
        throw SecurityException("压缩文件只能解压到指定路径")
    }
    val canonicalBase = baseDir.canonicalFile
    val canonicalEntry = File(canonicalBase, entryName).canonicalFile
    if (canonicalEntry.path != canonicalBase.path &&
        !canonicalEntry.path.startsWith(canonicalBase.path + File.separator)
    ) {
        throw SecurityException("压缩文件只能解压到指定路径")
    }
    return canonicalEntry
}

/**
 * Shared app-private filesystem exposed through Legado's relative externalCache paths.
 * It is deliberately separate from SourceScriptFileCacheStore: upstream file helpers are
 * app-cache-relative and are not source-scoped key/value entries.
 */
interface SourceScriptLocalFileStore {
    fun readAsset(path: String): String? = null
    fun resolveFile(path: String): File
    fun exists(path: String): Boolean
    fun isDirectory(path: String): Boolean
    fun readFile(path: String): ByteArray?
    fun openInputStream(path: String): InputStream?
    fun writeFile(path: String, bytes: ByteArray)
    fun writeFile(path: String, writer: (OutputStream) -> Unit)
    fun moveFile(fromPath: String, toPath: String) {
        val input = openInputStream(fromPath) ?: throw java.io.FileNotFoundException(fromPath)
        input.use { source -> writeFile(toPath) { output -> source.copyTo(output) } }
        deleteFile(fromPath)
    }
    fun createArchiveDirectory(basePath: String, childPath: String)
    fun writeArchiveEntry(basePath: String, childPath: String, writer: (OutputStream) -> Unit)
    fun createDirectory(path: String)
    fun deleteFile(path: String): Boolean
    fun listFiles(path: String): List<String>?
    fun resolveChildPath(basePath: String, childPath: String): String
}

/** In-memory implementation for JVM/runtime tests. */
class InMemorySourceScriptLocalFileStore(
    root: File = File(System.getProperty("java.io.tmpdir"), "badcat-legado-script-files"),
) : SourceScriptLocalFileStore {
    private val root = root.absoluteFile
    private val values = linkedMapOf<String, ByteArray>()
    private val directories = linkedSetOf<String>()

    @Synchronized
    override fun exists(path: String): Boolean {
        val file = resolve(path)
        return file.path in directories || values.containsKey(file.path)
    }

    @Synchronized
    override fun isDirectory(path: String): Boolean {
        val file = resolve(path)
        return file.path in directories ||
            values.keys.any { it.startsWith(file.path + File.separator) }
    }

    override fun readFile(path: String): ByteArray? {
        val file = resolve(path)
        values[file.path]?.let { return it.copyOf() }
        val prefix = file.path.trimEnd(File.separatorChar) + File.separator
        check(file.path !in directories && values.keys.none { it.startsWith(prefix) }) { "Is a directory" }
        return null
    }

    @Synchronized
    override fun openInputStream(path: String): InputStream? =
        readFile(path)?.let { ByteArrayInputStream(it) }

    @Synchronized
    override fun writeFile(path: String, writer: (OutputStream) -> Unit) {
        val output = ByteArrayOutputStream()
        writer(output)
        writeFile(path, output.toByteArray())
    }

    @Synchronized
    override fun createArchiveDirectory(basePath: String, childPath: String) {
        val target = resolveChildPath(basePath, childPath)
        requireArchiveParentDirectories(target)
        if (!exists(target)) createDirectory(target)
    }

    @Synchronized
    override fun writeArchiveEntry(basePath: String, childPath: String, writer: (OutputStream) -> Unit) {
        val path = resolveChildPath(basePath, childPath)
        requireArchiveParentDirectories(path)
        val previous = readFile(path) ?: byteArrayOf()
        val output = ByteArrayOutputStream()
        writer(output)
        val written = output.toByteArray()
        val combined = if (previous.size > written.size) {
            written + previous.copyOfRange(written.size, previous.size)
        } else {
            written
        }
        writeFile(path, combined)
    }

    private fun requireArchiveParentDirectories(path: String) {
        var parent = resolve(path).parentFile
        while (parent != null && parent.path.startsWith(root.path)) {
            if (values.containsKey(parent.path)) {
                throw java.io.FileNotFoundException("Unable to create archive directory: $parent")
            }
            parent = parent.parentFile
        }
    }

    override fun writeFile(path: String, bytes: ByteArray) {
        val file = resolve(path)
        values[file.path] = bytes.copyOf()
        file.parentFile?.let { parent ->
            var current: File? = parent
            while (current != null && current != root.parentFile) {
                directories += current.path
                current = current.parentFile
            }
        }
    }

    @Synchronized
    override fun createDirectory(path: String) {
        val directory = resolve(path)
        directories += directory.path
        var current = directory.parentFile
        while (current != null && current != root.parentFile) {
            directories += current.path
            current = current.parentFile
        }
    }

    @Synchronized
    override fun deleteFile(path: String): Boolean {
        val target = resolve(path)
        val prefix = target.path + File.separator
        val keys = values.keys.filter { it == target.path || it.startsWith(prefix) }
        keys.forEach { key -> values.remove(key) }
        val dirs = directories.filter { it == target.path || it.startsWith(prefix) }
        dirs.forEach { directories.remove(it) }
        return keys.isNotEmpty() || dirs.isNotEmpty()
    }

    @Synchronized
    override fun listFiles(path: String): List<String>? {
        val folder = resolve(path)
        val prefix = folder.path.trimEnd(File.separatorChar) + File.separator
        if (values.keys.none { it.startsWith(prefix) } && folder.path !in directories) return null
        return values.keys.asSequence()
            .filter { it.startsWith(prefix) }
            .map { it.removePrefix(prefix).substringBefore(File.separator) }
            .distinct()
            .map { child -> if (path.endsWith(File.separator)) path + child else path + File.separator + child }
            .toList()
    }

    @Synchronized
    override fun resolveChildPath(basePath: String, childPath: String): String {
        val base = resolve(basePath).canonicalFile
        val target = resolveArchiveEntryPath(base, childPath)
        return File.separator + target.relativeTo(root.canonicalFile).path
    }

    override fun resolveFile(path: String): File = resolve(path)

    private fun resolve(path: String): File {
        val raw = if (path.startsWith(File.separator)) File(root.absolutePath + path) else File(root, path)
        val target = raw.canonicalFile
        val safeDir = (root.parentFile ?: root).canonicalFile
        if (target.path != safeDir.path && !target.path.startsWith(safeDir.path + File.separator)) {
            throw SecurityException("非法路径")
        }
        return target
    }
}

/** Clears the shared archive temp directory once per app process and cache root. */
internal object ArchiveTempStartupCleaner {
    private val initializedRoots = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    @Synchronized
    fun prepare(root: File) {
        val canonicalRoot = root.canonicalFile
        if (initializedRoots.add(canonicalRoot.path)) {
            val temp = File(canonicalRoot, ARCHIVE_TEMP_DIRECTORY)
            if (temp.exists() && !temp.deleteRecursively()) {
                initializedRoots.remove(canonicalRoot.path)
                error("Unable to clear stale archive temp directory")
            }
            if (!temp.mkdirs() && !temp.isDirectory) {
                initializedRoots.remove(canonicalRoot.path)
                error("Unable to create archive temp directory")
            }
        }
    }

    private const val ARCHIVE_TEMP_DIRECTORY = "ArchiveTemp"
}

/** Production implementation rooted at Context.externalCacheDir, falling back to cacheDir. */
class FileSourceScriptLocalFileStore(context: Context) : SourceScriptLocalFileStore {
    private val appContext = context.applicationContext
    private val root = (appContext.externalCacheDir
        ?: appContext.cacheDir).absoluteFile
    private val safeDir = (root.parentFile ?: root).canonicalFile

    init {
        ArchiveTempStartupCleaner.prepare(root)
    }

    override fun readAsset(path: String): String? =
        appContext.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    override fun exists(path: String): Boolean = resolve(path).exists()

    override fun isDirectory(path: String): Boolean = resolve(path).isDirectory

    override fun readFile(path: String): ByteArray? {
        val file = resolve(path)
        return if (file.exists()) file.readBytes() else null
    }

    override fun openInputStream(path: String): InputStream? {
        val file = resolve(path)
        return if (file.exists()) file.inputStream() else null
    }

    override fun writeFile(path: String, writer: (OutputStream) -> Unit) {
        val file = resolve(path)
        file.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) error("Unable to create parent directory")
        }
        file.outputStream().use(writer)
    }

    override fun writeArchiveEntry(basePath: String, childPath: String, writer: (OutputStream) -> Unit) {
        val base = resolve(basePath).canonicalFile
        val file = prepareArchiveEntryFile(base, childPath, isDirectory = false)
        writeArchiveEntryWithoutTruncating(file, writer)
    }

    override fun writeFile(path: String, bytes: ByteArray) {
        val file = resolve(path)
        file.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) error("Unable to create parent directory")
        }
        file.writeBytes(bytes)
    }

    override fun createDirectory(path: String) {
        var directory = resolve(path)
        if (!directory.exists() && !directory.mkdirs()) error("Unable to create directory")
        directory = resolve(path)
        require(directory.isDirectory) { "Path is not a directory" }
    }

    override fun createArchiveDirectory(basePath: String, childPath: String) {
        val base = resolve(basePath).canonicalFile
        prepareArchiveEntryFile(base, childPath, isDirectory = true)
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

    override fun resolveChildPath(basePath: String, childPath: String): String {
        val base = resolve(basePath).canonicalFile
        val target = resolveArchiveEntryPath(base, childPath)
        return File.separator + target.relativeTo(root.canonicalFile).path
    }

    override fun resolveFile(path: String): File = resolve(path)

    private fun resolve(path: String): File {
        val rawPath = if (path.startsWith(File.separator)) {
            root.absolutePath + path
        } else {
            root.absolutePath + File.separator + path
        }
        val target = File(rawPath).canonicalFile
        if (target.path != safeDir.path && !target.path.startsWith(safeDir.path + File.separator)) {
            throw SecurityException("非法路径")
        }
        return target
    }
}
