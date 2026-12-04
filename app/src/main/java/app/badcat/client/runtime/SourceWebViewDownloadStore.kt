package app.badcat.client.runtime

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.security.MessageDigest

/** Source-isolated app-private binary files exposed through opaque relative paths. */
internal class SourceWebViewDownloadStore(context: Context) {
    private val root = File(context.applicationContext.cacheDir, "legado_webview_downloads")

    @Synchronized
    fun write(sourceId: String, url: String, extension: String, bytes: ByteArray): String {
        require(bytes.size <= MAX_FILE_BYTES) { "Downloaded file exceeds the 8 MiB limit" }
        val safeExtension = extension.lowercase().takeIf { it.matches(Regex("[a-z0-9]{1,10}")) } ?: "ext"
        val sourceKey = digest(sourceId)
        val fileKey = digest(url)
        val directory = File(root, sourceKey).apply { check(mkdirs() || isDirectory) }
        val file = File(directory, "$fileKey.$safeExtension")
        val atomic = AtomicFile(file)
        val output = atomic.startWrite()
        try {
            output.write(bytes)
            output.flush()
            atomic.finishWrite(output)
        } catch (error: Throwable) {
            atomic.failWrite(output)
            throw error
        }
        prune(directory, file)
        return "/$sourceKey/$fileKey.$safeExtension"
    }

    @Synchronized
    fun unzip(sourceId: String, relativePath: String): String {
        val archive = resolveFile(sourceId, relativePath)
        require(archive.isFile && archive.length() <= MAX_FILE_BYTES) {
            "Archive is missing or exceeds the 8 MiB input limit"
        }
        val sourceKey = digest(sourceId)
        val archiveKey = digest(relativePath)
        val archiveRoot = File(File(root, sourceKey), "archives").canonicalFile
        check(archiveRoot.mkdirs() || archiveRoot.isDirectory)
        val destination = File(archiveRoot, archiveKey).canonicalFile
        require(destination.toPath().startsWith(archiveRoot.toPath())) { "Invalid archive destination" }
        destination.deleteRecursively()
        try {
            SourceWebViewArchivePolicy.extractZip(archive, destination)
        } catch (error: Throwable) {
            destination.deleteRecursively()
            throw error
        }
        return "/$sourceKey/archives/$archiveKey"
    }

    @Synchronized
    fun readTxtInFolder(sourceId: String, relativePath: String): String {
        val sourceKey = digest(sourceId)
        require(relativePath.matches(Regex("/$sourceKey/archives/[a-f0-9]{64}"))) {
            "Folder path is outside this source's private archive namespace"
        }
        val sourceRoot = File(root, sourceKey).canonicalFile
        val folder = File(sourceRoot, relativePath.removePrefix("/$sourceKey/")).canonicalFile
        require(folder.toPath().startsWith(sourceRoot.toPath()) && folder.isDirectory) {
            "Archive folder does not exist"
        }
        try {
            val children = folder.listFiles()?.filter { it.isFile }?.sortedBy { it.name }.orEmpty()
            require(children.size <= SourceWebViewArchivePolicy.MAX_ENTRIES) {
                "Archive folder contains too many files"
            }
            val result = StringBuilder()
            children.forEachIndexed { index, file ->
                require(file.length() <= MAX_FILE_BYTES) { "Archive text file exceeds the 8 MiB limit" }
                if (index > 0) result.append('\n')
                result.append(SourceWebViewTextDecoder.decode(file.readBytes()))
                require(result.length <= SourceWebViewArchivePolicy.MAX_FOLDER_TEXT_CHARS) {
                    "Archive folder text exceeds the output limit"
                }
            }
            return result.toString()
        } finally {
            folder.deleteRecursively()
        }
    }

    @Synchronized
    fun readBytes(sourceId: String, relativePath: String): ByteArray {
        val file = resolveFile(sourceId, relativePath)
        require(file.isFile && file.length() <= MAX_FILE_BYTES) {
            "Source-private archive file is missing or exceeds the 8 MiB limit"
        }
        return file.readBytes()
    }

    @Synchronized
    fun read(sourceId: String, relativePath: String, charsetName: String? = null): String {
        val file = resolveFile(sourceId, relativePath)
        if (!file.isFile || file.length() > MAX_FILE_BYTES) return ""
        return SourceWebViewTextDecoder.decode(file.readBytes(), charsetName)
    }

    @Synchronized
    fun delete(sourceId: String, relativePath: String): Boolean {
        val file = resolveFile(sourceId, relativePath)
        if (!file.exists()) return false
        AtomicFile(file).delete()
        return !file.exists()
    }

    private fun resolveFile(sourceId: String, relativePath: String): File {
        val sourceKey = digest(sourceId)
        require(relativePath.startsWith("/$sourceKey/") && !relativePath.contains("..") && !relativePath.contains('\\')) {
            "File path is outside this source's private download directory"
        }
        val directory = File(root, sourceKey).canonicalFile
        val file = File(directory, relativePath.removePrefix("/$sourceKey/")).canonicalFile
        require(file.toPath().startsWith(directory.toPath())) { "Invalid file path" }
        return file
    }

    private fun prune(directory: File, keep: File) {
        val files = directory.listFiles()?.filter { it.isFile } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_SOURCE_BYTES) return
        files.filter { it != keep }.sortedBy { it.lastModified() }.forEach { file ->
            if (total <= MAX_SOURCE_BYTES) return
            val size = file.length()
            if (file.delete()) total -= size
        }
    }

    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private companion object {
        const val MAX_FILE_BYTES = 8L * 1024L * 1024L
        const val MAX_SOURCE_BYTES = 32L * 1024L * 1024L
    }
}