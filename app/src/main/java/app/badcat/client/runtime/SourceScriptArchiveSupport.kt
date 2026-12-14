package app.badcat.client.runtime

import android.system.OsConstants
import io.legado.app.lib.icu4j.CharsetDetector
import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import me.zhanghai.android.libarchive.ArchiveException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/** Close archive state before its owned input, preserving primary/suppressed failures. */
internal fun <T : AutoCloseable, R> withArchiveInput(
    input: InputStream,
    createArchive: () -> T,
    block: (InputStream, T) -> R,
): R = input.use { stream ->
    createArchive().use { archive -> block(stream, archive) }
}

/** Native archive handle whose close operation deliberately propagates Archive.free failures. */
internal class ArchiveHandle(
    val pointer: Long,
) : AutoCloseable {
    override fun close() {
        if (pointer != 0L) Archive.free(pointer)
    }
}

/** Android File.name uses '/' as its path separator; backslashes remain filename bytes. */
internal fun archiveFileName(path: String): String = File(path).name

/** Match pinned LibArchiveUtils.getEntryString/newStringFromBytes. */
internal fun decodeArchiveEntryName(bytes: ByteArray): String {
    val charset = CharsetDetector().setText(bytes).detectAll().first().name
    return String(bytes, Charset.forName(charset))
}

/**
 * Pinned Legado-compatible ZIP/RAR/7z reader and extractor using libarchive.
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
        if (fileStore.isDirectory(archivePath)) {
            throw IllegalArgumentException("Unexpected Folder input")
        }
        val archiveName = archiveFileName(archivePath)
        if (!ARCHIVE_FILE_PATTERN.matches(archiveName)) {
            throw IllegalArgumentException("Unexpected file suffix: Only 7z rar zip Accepted")
        }
        val outputDir = "ArchiveTemp/${md5Encode16(archiveName)}"
        fileStore.createDirectory(outputDir)
        val input = fileStore.openInputStream(archivePath)
            ?: throw FileNotFoundException(archivePath)
        forEachEntry(input) { entryName, isDirectory, writeEntry ->
            if (isDirectory) {
                fileStore.createArchiveDirectory(outputDir, entryName)
            } else {
                fileStore.writeArchiveEntry(outputDir, entryName, writeEntry)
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
        input.use { stream ->
            val archive = Archive.readNew()
            try {
                Archive.setCharset(archive, StandardCharsets.UTF_8.name().toByteArray())
                Archive.readSupportFilterAll(archive)
                Archive.readSupportFormatAll(archive)
                Archive.readSetCallbackData(archive, null)
                val readBuffer = ByteBuffer.allocate(DEFAULT_BUFFER_SIZE)
                Archive.readSetReadCallback<Any?>(archive) { _, _ ->
                    readBuffer.clear()
                    val count = try {
                        stream.read(readBuffer.array())
                    } catch (error: IOException) {
                        throw ArchiveException(Archive.ERRNO_FATAL, "InputStream.read", error)
                    }
                    if (count < 0) null else readBuffer.apply { limit(count) }
                }
                Archive.readSetSkipCallback<Any?>(archive) { _, _, request ->
                    try {
                        stream.skip(request)
                    } catch (error: IOException) {
                        throw ArchiveException(Archive.ERRNO_FATAL, "InputStream.skip", error)
                    }
                }
                Archive.readOpen1(archive)

                while (true) {
                    val entry = Archive.readNextHeader(archive)
                    if (entry == 0L) break
                    val name = ArchiveEntry.pathnameUtf8(entry)
                        ?: decodeArchiveEntryName(ArchiveEntry.pathname(entry) ?: continue)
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
                Archive.free(archive)
            }
        }
    }


    private companion object {
        val ARCHIVE_FILE_PATTERN = Regex(".*\\.(zip|rar|7z)$", RegexOption.IGNORE_CASE)
        const val DEFAULT_BUFFER_SIZE = 8192
        const val HEX = "0123456789abcdef"
    }
}
