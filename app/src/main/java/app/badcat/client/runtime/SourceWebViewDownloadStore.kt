package app.badcat.client.runtime

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.security.MessageDigest
import java.nio.charset.Charset

/** Source-isolated app-private binary files exposed through opaque relative paths. */
internal class SourceWebViewDownloadStore(context: Context) {
    private val root = File(context.applicationContext.cacheDir, "legado_webview_downloads")

    @Synchronized
    fun write(sourceId: String, url: String, extension: String, bytes: ByteArray): String {
        require(bytes.size <= MAX_FILE_BYTES) { "Downloaded file exceeds the 8 MiB limit" }
        val safeExtension = extension.lowercase().takeIf { it.matches(Regex("[a-z0-9]{1,10}")) } ?: "bin"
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
    fun read(sourceId: String, relativePath: String, charsetName: String? = null): String {
        val sourceKey = digest(sourceId)
        require(relativePath.startsWith("/$sourceKey/") && !relativePath.contains("..") && !relativePath.contains('\\')) {
            "File path is outside this source's private download directory"
        }
        val directory = File(root, sourceKey).canonicalFile
        val file = File(directory, relativePath.removePrefix("/$sourceKey/")).canonicalFile
        require(file.toPath().startsWith(directory.toPath())) { "Invalid file path" }
        if (!file.isFile || file.length() > MAX_FILE_BYTES) return ""
        val bytes = file.readBytes()
        val charset = charsetName?.takeIf { it.isNotBlank() }?.let(Charset::forName) ?: detectCharset(bytes)
        return String(stripBom(bytes), charset)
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

    private fun detectCharset(bytes: ByteArray): Charset = when {
        bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() -> Charsets.UTF_8
        bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() -> Charsets.UTF_16LE
        bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() -> Charsets.UTF_16BE
        else -> Charsets.UTF_8
    }

    private fun stripBom(bytes: ByteArray): ByteArray = when {
        bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() -> bytes.copyOfRange(3, bytes.size)
        bytes.size >= 2 && ((bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) || (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte())) -> bytes.copyOfRange(2, bytes.size)
        else -> bytes
    }

    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private companion object {
        const val MAX_FILE_BYTES = 8L * 1024L * 1024L
        const val MAX_SOURCE_BYTES = 32L * 1024L * 1024L
    }
}