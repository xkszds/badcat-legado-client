package app.badcat.client.runtime

import android.graphics.BitmapFactory
import android.os.ParcelFileDescriptor
import android.util.Size
import io.legado.app.data.entities.Book
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.isMobi
import io.legado.app.utils.SvgUtils
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

private const val MAX_MOBI_METADATA_BYTES = 1024 * 1024
private const val MAX_MOBI_IMAGE_BYTES = 16 * 1024 * 1024
private const val PDB_HEADER_BYTES = 78
private const val PDB_RECORD_ENTRY_BYTES = 8

/**
 * Read-only, image-only MOBI/PDB access. Never constructs MobiFile/MobiBook:
 * their initialization may write a cover and the full reader decompresses every
 * text record. Only the PDB index, bounded MOBI metadata and one image record
 * are read. Malformed, unsupported and oversized inputs fail closed.
 */
internal object LegadoMobiImageDimensions {

    fun read(book: Book, href: String): Size? = readInfo(book, href)?.size

    fun readInfo(book: Book, href: String): LegadoCachedImageDimensions.ImageInfo? = runCatching {
        if (href.isBlank()) return null
        val descriptor = BookHelp.getBookPFD(book) ?: return null
        ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { input ->
            val channel = input.channel
            val fileSize = channel.size()
            if (fileSize < PDB_HEADER_BYTES) return null

            val pdbHeader = readRange(channel, 0L, PDB_HEADER_BYTES)
            val recordCount = uint16(pdbHeader, 76)
            if (recordCount <= 0) return null

            val tableLength = recordCount.toLong() * PDB_RECORD_ENTRY_BYTES
            val tableEnd = PDB_HEADER_BYTES.toLong() + tableLength
            if (tableEnd > fileSize || tableLength > Int.MAX_VALUE) return null
            val table = readRange(channel, PDB_HEADER_BYTES.toLong(), tableLength.toInt())
            val offsets = LongArray(recordCount) { index ->
                uint32(table, index * PDB_RECORD_ENTRY_BYTES)
            }
            if (offsets.any { it < tableEnd || it >= fileSize }) return null
            for (index in 1 until offsets.size) {
                if (offsets[index] <= offsets[index - 1]) return null
            }

            fun recordRange(index: Int): LongRange? {
                if (index !in offsets.indices) return null
                val start = offsets[index]
                val end = if (index == offsets.lastIndex) fileSize else offsets[index + 1]
                if (end <= start) return null
                return start until end
            }

            fun readRecord(index: Int, limit: Int): ByteArray? {
                val range = recordRange(index) ?: return null
                val length = range.last - range.first + 1L
                if (length <= 0 || length > limit) return null
                return readRange(channel, range.first, length.toInt())
            }

            val record0 = readRecord(0, MAX_MOBI_METADATA_BYTES) ?: return null
            val header = parseMobiHeader(record0) ?: return null
            var isKf8 = header.version >= 8L
            if (!isKf8) {
                val boundary = header.boundaryRecord
                if (boundary != null && boundary != 0xFFFF_FFFFL &&
                    boundary < recordCount.toLong()
                ) {
                    val boundaryRecord = readRecord(boundary.toInt(), MAX_MOBI_METADATA_BYTES)
                    val boundaryHeader = boundaryRecord?.let(::parseMobiHeader)
                    // Pinned MobiReader switches to KF8 only when the boundary record parses.
                    isKf8 = boundaryHeader != null && boundaryHeader.version >= 8L
                }
            }

            if (header.resourceStart > Int.MAX_VALUE.toLong()) return null
            val recordIndex = LegadoMobiResourceLocator.recordIndex(
                href = href,
                isKf8 = isKf8,
                resourceStart = header.resourceStart.toInt(),
                recordCount = recordCount,
            ) ?: return null
            val imageBytes = readRecord(recordIndex, MAX_MOBI_IMAGE_BYTES) ?: return null
            decodeSize(imageBytes)?.let {
                LegadoCachedImageDimensions.ImageInfo(it, LegadoPageImageFormat.isAnimatedBytes(imageBytes))
            }
        }
    }.getOrNull()

    private data class MobiHeader(
        val version: Long,
        val resourceStart: Long,
        val boundaryRecord: Long?,
    )

    private fun parseMobiHeader(record: ByteArray): MobiHeader? = runCatching {
        if (record.size < 132) return null
        if (String(record, 16, 4, Charsets.US_ASCII) != "MOBI") return null
        val headerLength = uint32(record, 20)
        if (headerLength < 116L || 16L + headerLength > record.size.toLong()) return null

        val version = uint32(record, 36)
        val resourceStart = uint32(record, 108)
        val exthFlags = uint32(record, 128)
        var boundary: Long? = null

        if (exthFlags and 0x40L != 0L) {
            val exthStart = 16L + headerLength
            if (exthStart + 12L > record.size.toLong()) return null
            val start = exthStart.toInt()
            if (String(record, start, 4, Charsets.US_ASCII) != "EXTH") return null
            val exthLength = uint32(record, start + 4)
            val count = uint32(record, start + 8)
            val exthEnd = exthStart + exthLength
            if (exthLength < 12L || exthEnd > record.size.toLong()) return null
            if (count > (exthLength - 12L) / 8L) return null

            var cursor = exthStart + 12L
            repeat(count.toInt()) {
                if (cursor + 8L > exthEnd) return null
                val entryOffset = cursor.toInt()
                val type = uint32(record, entryOffset)
                val length = uint32(record, entryOffset + 4)
                if (length < 8L || cursor + length > exthEnd) return null
                if (type == 121L && length >= 12L) {
                    boundary = uint32(record, entryOffset + 8)
                }
                cursor += length
            }
        }

        MobiHeader(version, resourceStart, boundary)
    }.getOrNull()

    private fun decodeSize(bytes: ByteArray): Size? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        if (options.outWidth > 0 && options.outHeight > 0) {
            return Size(options.outWidth, options.outHeight)
        }
        return SvgUtils.getSize(ByteArrayInputStream(bytes))
    }

    private fun readRange(channel: FileChannel, position: Long, length: Int): ByteArray {
        require(position >= 0L && length >= 0)
        val buffer = ByteBuffer.allocate(length)
        var cursor = position
        var emptyReads = 0
        while (buffer.hasRemaining()) {
            val count = channel.read(buffer, cursor)
            if (count < 0) throw EOFException("Unexpected end of PDB file")
            if (count == 0) {
                if (++emptyReads > 8) throw IOException("PDB positional read made no progress")
                continue
            }
            emptyReads = 0
            cursor += count
        }
        return buffer.array()
    }

    private fun uint16(bytes: ByteArray, offset: Int): Int {
        require(offset >= 0 && offset + 2 <= bytes.size)
        return ByteBuffer.wrap(bytes, offset, 2).order(ByteOrder.BIG_ENDIAN).short.toInt() and 0xFFFF
    }

    private fun uint32(bytes: ByteArray, offset: Int): Long {
        require(offset >= 0 && offset + 4 <= bytes.size)
        return Integer.toUnsignedLong(
            ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.BIG_ENDIAN).int
        )
    }
}

/** Exact pinned KF6/KF8 href-to-PDB-record mapping, with overflow and bounds checks. */
internal object LegadoMobiResourceLocator {
    private val kf8ResourcePattern =
        Regex("""kindle:(flow|embed):(\w+)(?:\?mime=(\w+/[-+.\w]+))?""")

    fun recordIndex(
        href: String,
        isKf8: Boolean,
        resourceStart: Int,
        recordCount: Int,
    ): Int? {
        if (resourceStart < 0 || recordCount <= 0 || href.isBlank()) return null
        val resourceId = if (isKf8) {
            val match = kf8ResourcePattern.find(href) ?: return null
            if (match.groupValues[1] == "flow") return null
            match.groupValues[2].toIntOrNull(32) ?: return null
        } else {
            href.substringAfter("recindex:", missingDelimiterValue = "")
                .toIntOrNull() ?: return null
        }
        if (resourceId <= 0) return null
        val record = resourceStart.toLong() + resourceId.toLong() - 1L
        return record.takeIf { it in 0 until recordCount.toLong() }?.toInt()
    }
}
