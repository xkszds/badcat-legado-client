package app.badcat.client.runtime

import android.system.OsConstants
import io.legado.app.lib.icu4j.CharsetDetector
import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import me.zhanghai.android.libarchive.ArchiveException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Pinned Legado-compatible ZIP/RAR/7z reader and extractor.
 *
 * Extraction streams the archive file and entry data through the app-private
 * file store. Entry-content helpers accept bytes supplied by AnalyzeUrl or hex.
 * Canonical child-path checks prevent archive entries escaping their temp folder.
 */
class SourceScriptArchiveSupport(
    private val fileStore: SourceScriptLocalFileStore,
) {
    fun extract(archivePath: String): String {
        if (archivePath.isEmpty()) return ""
        val archiveName = archivePath.substringAfterLast('/').substringAfterLast('\\')
        require(isSupportedArchive(archiveName)) {
            "Unexpected file suffix: Only 7z rar zip Accepted"
        }
        val outputDir = "ArchiveTemp/${md5Encode16(archiveName)}"
        fileStore.createDirectory(outputDir)
        val input = fileStore.openInputStream(archivePath)
            ?: throw IllegalArgumentException("Archive file not found: $archivePath")
        forEachEntry(input) { entryName, isDirectory, writeEntry ->
            val safeName = validateEntryName(entryName)
            val target = fileStore.resolveChildPath(outputDir, safeName)
            if (isDirectory) {
                fileStore.createDirectory(target)
            } else {
                fileStore.writeFile(target, writeEntry)
            }
            true
        }
        return outputDir
    }

    fun readEntry(bytes: ByteArray, path: String): ByteArray? {
        var found: ByteArray? = null
        forEachEntry(ByteArrayInputStream(bytes)) { entryName, isDirectory, writeEntry ->
            if (!isDirectory && entryName == path) {
                val output = ByteArrayOutputStream()
                writeEntry(output)
                found = output.toByteArray()
                false
            } else {
                true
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
        input: InputStream,
        block: (name: String, isDirectory: Boolean, writeEntry: (OutputStream) -> Unit) -> Boolean,
    ) {
        var archive = 0L
        var opened = false
        try {
            archive = Archive.readNew()
            Archive.setCharset(archive, StandardCharsets.UTF_8.name().toByteArray())
            Archive.readSupportFilterAll(archive)
            Archive.readSupportFormatAll(archive)
            Archive.readSetCallbackData(archive, input)
            val readBuffer = ByteBuffer.allocate(DEFAULT_BUFFER_SIZE)
            Archive.readSetReadCallback<Any?>(archive) { _, data ->
                val stream = data as InputStream
                readBuffer.clear()
                val count = try {
                    stream.read(readBuffer.array())
                } catch (error: IOException) {
                    throw ArchiveException(Archive.ERRNO_FATAL, "InputStream.read", error)
                }
                if (count < 0) null else readBuffer.apply { limit(count) }
            }
            Archive.readSetSkipCallback<Any?>(archive) { _, data, request ->
                try {
                    (data as InputStream).skip(request)
                } catch (error: IOException) {
                    throw ArchiveException(Archive.ERRNO_FATAL, "InputStream.skip", error)
                }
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
                val shouldContinue = block(name, isDirectory) { output ->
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
                }
                if (!shouldContinue) break
            }
        } finally {
            if (opened) runCatching { Archive.readClose(archive) }
            if (archive != 0L) runCatching { Archive.free(archive) }
            runCatching { input.close() }
        }
    }

    private fun validateEntryName(name: String): String {
        if (name.isBlank() || name.startsWith('/') || name.startsWith('\\') ||
            Regex("^[A-Za-z]:.*").matches(name) || File(name).isAbsolute
        ) {
            throw SecurityException("压缩文件只能解压到指定路径")
        }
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
