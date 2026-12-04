package app.badcat.client.runtime

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

/** Bounded ZIP handling for the source-private WebView download namespace. */
internal object SourceWebViewArchivePolicy {
    const val MAX_ENTRIES = 256
    const val MAX_ENTRY_BYTES = 8L * 1024L * 1024L
    const val MAX_TOTAL_BYTES = 32L * 1024L * 1024L
    const val MAX_FOLDER_TEXT_CHARS = 2 * 1024 * 1024
    private const val MAX_PATH_CHARS = 512
    private const val MAX_PATH_DEPTH = 16
    private const val BUFFER_SIZE = 8 * 1024

    fun extractZip(archive: File, destination: File): Int =
        archive.inputStream().buffered().use { extractZip(it, destination) }

    fun extractZip(input: InputStream, destination: File): Int {
        require(!destination.exists() || destination.isDirectory) { "Archive destination is not a directory" }
        check(destination.mkdirs() || destination.isDirectory)
        val root = destination.canonicalFile
        var count = 0
        var totalBytes = 0L
        val seen = HashSet<String>()
        try {
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    count += 1
                    require(count <= MAX_ENTRIES) { "Archive contains too many entries" }
                    val relative = normalizeEntryPath(entry.name)
                    require(seen.add(relative)) { "Archive contains duplicate paths" }
                    val output = File(root, relative).canonicalFile
                    require(output.toPath().startsWith(root.toPath())) { "Archive entry escapes destination" }
                    val sink = if (entry.isDirectory) {
                        check(output.mkdirs() || output.isDirectory)
                        null
                    } else {
                        val parent = output.parentFile ?: error("Archive entry has no parent")
                        check(parent.mkdirs() || parent.isDirectory)
                        require(!output.exists()) { "Archive entry collides with an existing path" }
                        output.outputStream().buffered()
                    }
                    try {
                        val buffer = ByteArray(BUFFER_SIZE)
                        var entryBytes = 0L
                        while (true) {
                            val read = zip.read(buffer)
                            if (read < 0) break
                            entryBytes += read
                            totalBytes += read
                            require(entryBytes <= MAX_ENTRY_BYTES) { "Archive entry exceeds the 8 MiB limit" }
                            require(totalBytes <= MAX_TOTAL_BYTES) { "Archive expands beyond the 32 MiB limit" }
                            sink?.write(buffer, 0, read)
                        }
                    } finally {
                        sink?.close()
                    }
                    zip.closeEntry()
                }
            }
            return count
        } catch (error: Throwable) {
            root.deleteRecursively()
            throw error
        }
    }

    fun readZipEntry(archiveBytes: ByteArray, requestedPath: String): ByteArray? {
        require(archiveBytes.size <= MAX_ENTRY_BYTES) { "ZIP input exceeds the 8 MiB limit" }
        val target = normalizeEntryPath(requestedPath)
        val seen = HashSet<String>()
        var totalBytes = 0L
        ZipInputStream(ByteArrayInputStream(archiveBytes)).use { zip ->
            var count = 0
            while (true) {
                val entry = zip.nextEntry ?: return null
                count += 1
                require(count <= MAX_ENTRIES) { "Archive contains too many entries" }
                val name = normalizeEntryPath(entry.name)
                require(seen.add(name)) { "Archive contains duplicate paths" }
                val output = if (!entry.isDirectory && name == target) ByteArrayOutputStream() else null
                val buffer = ByteArray(BUFFER_SIZE)
                var entryBytes = 0L
                while (true) {
                    val size = zip.read(buffer)
                    if (size < 0) break
                    entryBytes += size
                    totalBytes += size
                    require(entryBytes <= MAX_ENTRY_BYTES) { "ZIP entry exceeds the 8 MiB limit" }
                    require(totalBytes <= MAX_TOTAL_BYTES) { "ZIP expands beyond the 32 MiB limit" }
                    output?.write(buffer, 0, size)
                }
                zip.closeEntry()
                if (output != null) return output.toByteArray()
            }
        }
    }

    /** Strict bounded hexadecimal input for the URL-or-hex archive helpers. */
    fun decodeHexArchiveInput(value: String): ByteArray {
        require(value.isNotEmpty() && value.length <= MAX_ENTRY_BYTES * 2) {
            "ZIP hexadecimal input is empty or exceeds the 8 MiB limit"
        }
        require(value.length % 2 == 0 && value.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            "ZIP hexadecimal input is malformed"
        }
        return ByteArray(value.length / 2) { index ->
            value.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }

    internal fun normalizeEntryPath(raw: String): String {
        require(raw.isNotBlank() && raw.length <= MAX_PATH_CHARS) { "Archive entry path is empty or too long" }
        require(!raw.startsWith('/') && !raw.startsWith('\\') && !raw.contains('\\')) {
            "Archive entry uses an absolute or backslash path"
        }
        require(!Regex("^[A-Za-z]:").containsMatchIn(raw) && !raw.contains(':')) {
            "Archive entry uses a drive or alternate-stream path"
        }
        val path = raw.removeSuffix("/")
        val parts = path.split('/')
        require(parts.size <= MAX_PATH_DEPTH && parts.all { it.isNotEmpty() && it != "." && it != ".." }) {
            "Archive entry contains an unsafe path segment"
        }
        return parts.joinToString("/")
    }
}
