package io.legado.app.help.book

import android.net.Uri
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import splitties.init.appCtx
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset

/** Reads the exact byte range stored by the pinned TXT chapter parser. */
internal object LocalTextBookReader {
    private val leadingPadding = Regex("""^[\n\s]+""")

    fun getContent(book: Book, chapter: BookChapter): String? {
        val start = chapter.start ?: return null
        val end = chapter.end ?: return null
        if (start < 0L || end < start || end - start > Int.MAX_VALUE) return null
        val uri = Uri.parse(book.bookUrl).let { parsed ->
            if (parsed.scheme.isNullOrBlank()) Uri.fromFile(File(book.bookUrl)) else parsed
        }
        val bytes = if (uri.scheme.equals("content", ignoreCase = true)) {
            val descriptor = appCtx.contentResolver.openFileDescriptor(uri, "r") ?: return null
            try {
                FileInputStream(descriptor.fileDescriptor).use { input ->
                    readRange(input, start, (end - start).toInt())
                }
            } finally {
                descriptor.close()
            }
        } else {
            val path = uri.path ?: return null
            FileInputStream(File(path)).use { input ->
                readRange(input, start, (end - start).toInt())
            }
        }
        val charset = runCatching { Charset.forName(book.charset ?: "UTF-8") }.getOrDefault(Charsets.UTF_8)
        return String(bytes, charset).replaceFirst(leadingPadding, "　　")
    }

    private fun readRange(input: FileInputStream, start: Long, length: Int): ByteArray {
        val channel = input.channel
        channel.position(start)
        val buffer = ByteBuffer.allocate(length)
        while (buffer.hasRemaining()) {
            if (channel.read(buffer) < 0) break
        }
        return if (buffer.position() == length) buffer.array() else buffer.array().copyOf(buffer.position())
    }
}
