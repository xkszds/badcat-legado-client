package app.badcat.client.runtime

import android.system.OsConstants
import io.legado.app.lib.icu4j.CharsetDetector
import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Pinned Legado-compatible ZIP/RAR/7z reader and extractor.
 *
 * The archive bytes are supplied by the existing AnalyzeUrl connect path or a
 * local hex string. Extracted entries are written through the app-private file
 * store, with an additional canonical child-path check to prevent zip-slip.
 */
class SourceScriptArchiveSupport(
    private val fileStore: SourceScriptLocalFileStore,
) {
    fun extract(archivePath: String): String {
        if (archivePath.isEmpty()) return ""
        val bytes = fileStore.readFile(archivePath)
            ?: throw IllegalArgumentException("Archive file not found: $archivePath")
        val archiveName = archivePath.substringAfterLast('/').substringAfterLast('\\')
        require(isSupportedArchive(archiveName)) {
            "Unexpected file suffix: Only 7z rar zip Accepted"
        }
        val outputDir = "ArchiveTemp/${md5Encode16(archiveName)}"
        fileStore.createDirectory(outputDir)
        forEachEntry(bytes) { entryName, isDirectory, readEntry ->
            val safeName = validateEntryName(entryName)
            val target = fileStore.resolveChildPath(outputDir, safeName)
            if (isDirectory) {
                fileStore.createDirectory(target)
            } else {
                fileStore.writeFile(target, readEntry())
            }
        }
        return outputDir
    }

    fun readEntry(bytes: ByteArray, path: String): ByteArray? {
        var found: ByteArray? = null
        forEachEntry(bytes) { entryName, isDirectory, readEntry ->
            if (!isDirectory && entryName == path) {
                found = readEntry()
                return@forEachEntry
            }
        }
        return found
    }

    fun readText(bytes: ByteArray, path: String, charsetName: String? = null): String {
        val content = readEntry(bytes, path) ?: return ""
        val name = charsetName
            ?: CharsetDetector().setText(content).detect()?.name
            ?: StandardCharsets.UTF_8.name()
        return String(content, Charset.forName(name))
    }

    private fun forEachEntry(
        bytes: ByteArray,
        block: (name: String, isDirectory: Boolean, readEntry: () -> ByteArray) -> Unit,
    ) {
        val input = ByteArrayInputStream(bytes)
        val archive = Archive.readNew()
        var opened = false
        try {
            Archive.setCharset(archive, StandardCharsets.UTF_8.name().toByteArray())
            Archive.readSupportFilterAll(archive)
            Archive.readSupportFormatAll(archive)
            Archive.readSetCallbackData(archive, input)
            val readBuffer = ByteBuffer.allocate(DEFAULT_BUFFER_SIZE)
            Archive.readSetReadCallback<Any?>(archive) { _, data ->
                val stream = data as ByteArrayInputStream
                readBuffer.clear()
                val count = stream.read(readBuffer.array())
                if (count < 0) null else readBuffer.apply { limit(count) }
            }
            Archive.readSetSkipCallback<Any?>(archive) { _, data, request ->
                (data as ByteArrayInputStream).skip(request)
            }
            Archive.readOpen1(archive)
            opened = true

            while (true) {
                val entry = Archive.readNextHeader(archive)
                if (entry == 0L) break
                val name = ArchiveEntry.pathnameUtf8(entry)
                    ?: decodeEntryName(ArchiveEntry.pathname(entry) ?: continue)
                val stat = ArchiveEntry.stat(entry)
                val isDirectory = OsConstants.S_ISDIR(stat.stMode)
                block(name, isDirectory) {
                    val output = ByteArrayOutputStream()
                    val buffer = ByteBuffer.allocateDirect(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        buffer.clear()
                        Archive.readData(archive, buffer)
                        buffer.flip()
                        if (!buffer.hasRemaining()) break
                        val chunk = ByteArray(buffer.remaining())
                        buffer.get(chunk)
                        output.write(chunk)
                    }
                    output.toByteArray()
                }
                if (isDirectory) Archive.readDataSkip(archive)
            }
        } finally {
            if (opened) {
                runCatching { Archive.readClose(archive) }
            }
            Archive.free(archive)
            input.close()
        }
    }

    private fun validateEntryName(name: String): String {
        require(name.isNotBlank()) { "压缩文件只能解压到指定路径" }
        require(!name.startsWith('/') && !name.startsWith('\\')) {
            "压缩文件只能解压到指定路径"
        }
        require(!Regex("^[A-Za-z]:.*").matches(name)) {
            "压缩文件只能解压到指定路径"
        }
        require(!File(name).isAbsolute) { "压缩文件只能解压到指定路径" }
        return name
    }

    private fun decodeEntryName(bytes: ByteArray): String {
        val charset = CharsetDetector().setText(bytes).detect()?.name
            ?: StandardCharsets.UTF_8.name()
        return String(bytes, Charset.forName(charset))
    }

    private fun isSupportedArchive(name: String): Boolean =
        name.endsWith(".zip", true) ||
            name.endsWith(".rar", true) ||
            name.endsWith(".7z", true)

    private fun md5Encode16(value: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(value.toByteArray(Charsets.UTF_8))
        val hex = buildString(digest.size * 2) {
            digest.forEach { byte ->
                val v = byte.toInt() and 0xff
                append(HEX[v ushr 4])
                append(HEX[v and 0x0f])
            }
        }
        return hex.substring(8, 24)
    }

    private companion object {
        const val DEFAULT_BUFFER_SIZE = 8192
        const val HEX = "0123456789abcdef"
    }
}
