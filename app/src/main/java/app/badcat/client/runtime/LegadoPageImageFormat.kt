package app.badcat.client.runtime

import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Identifies animated formats before images enter Glide.asBitmap. Canvas currently
 * owns one Bitmap per image and cannot preserve animation frame timing.
 */
internal object LegadoPageImageFormat {
    private const val MAX_HEADER_SCAN_BYTES = 1024 * 1024
    private const val MAX_CHUNKS = 1024

    fun isGifSource(source: String): Boolean {
        val value = source.trim()
        if (value.startsWith("data:", ignoreCase = true)) {
            val metadata = value.substringAfter("data:", "").substringBefore(',')
            return metadata.substringBefore(';').equals("image/gif", ignoreCase = true)
        }
        val path = value.substringBefore('#').substringBefore('?')
        return path.endsWith(".gif", ignoreCase = true)
    }

    fun isAnimatedSource(source: String): Boolean {
        val value = source.trim()
        if (value.startsWith("data:", ignoreCase = true)) {
            val mime = value.substringAfter("data:", "").substringBefore(',').substringBefore(';')
            if (mime.equals("image/gif", ignoreCase = true)) return true
            return LegadoPageDataImage.isAnimated(value)
        }
        val path = value.substringBefore('#').substringBefore('?')
        return path.endsWith(".gif", ignoreCase = true) ||
            path.endsWith(".apng", ignoreCase = true)
    }

    fun isGifBytes(bytes: ByteArray): Boolean =
        bytes.size >= 6 && bytes[0] == 0x47.toByte() && bytes[1] == 0x49.toByte() &&
            bytes[2] == 0x46.toByte() && bytes[3] == 0x38.toByte() &&
            ((bytes[4] == 0x37.toByte() && bytes[5] == 0x61.toByte()) ||
                (bytes[4] == 0x39.toByte() && bytes[5] == 0x61.toByte()))

    fun isAnimatedBytes(bytes: ByteArray, hasMoreBytes: Boolean = false): Boolean =
        isGifBytes(bytes) || isAnimatedPng(bytes, hasMoreBytes) || isAnimatedWebp(bytes, hasMoreBytes)

    fun isAnimatedFile(file: File?): Boolean {
        if (file == null || !file.isFile || file.length() < 6L) return false
        return runCatching {
            file.inputStream().use { input ->
                val output = ByteArrayOutputStream(minOf(file.length(), MAX_HEADER_SCAN_BYTES.toLong()).toInt())
                val buffer = ByteArray(8 * 1024)
                var remaining = MAX_HEADER_SCAN_BYTES
                while (remaining > 0) {
                    val count = input.read(buffer, 0, minOf(buffer.size, remaining))
                    if (count < 0) break
                    if (count == 0) continue
                    output.write(buffer, 0, count)
                    remaining -= count
                }
                isAnimatedBytes(output.toByteArray(), hasMoreBytes = file.length() > output.size().toLong())
            }
        }.getOrDefault(false)
    }

    /** Compatibility helper for callers/tests that specifically need GIF sniffing. */
    fun isGifFile(file: File?): Boolean {
        if (file == null || !file.isFile || file.length() < 6L) return false
        return runCatching {
            file.inputStream().use { input ->
                val signature = ByteArray(6)
                var offset = 0
                while (offset < signature.size) {
                    val count = input.read(signature, offset, signature.size - offset)
                    if (count < 0) return@use false
                    if (count == 0) continue
                    offset += count
                }
                isGifBytes(signature)
            }
        }.getOrDefault(false)
    }

    private fun isAnimatedPng(bytes: ByteArray, hasMoreBytes: Boolean): Boolean {
        if (!startsWith(bytes, PNG_SIGNATURE)) return false
        var cursor = PNG_SIGNATURE.size
        var chunks = 0
        while (cursor + 12 <= bytes.size && cursor < MAX_HEADER_SCAN_BYTES && chunks < MAX_CHUNKS) {
            chunks++
            val length = uint32BigEndian(bytes, cursor)
            if (length > Int.MAX_VALUE.toLong()) return false
            val chunkEnd = cursor.toLong() + 12L + length
            if (chunkEnd > bytes.size.toLong()) {
                // A large pre-IDAT metadata chunk makes this bounded probe inconclusive.
                return bytes.size >= MAX_HEADER_SCAN_BYTES && cursor < MAX_HEADER_SCAN_BYTES
            }
            val type = ascii(bytes, cursor + 4, 4)
            if (type == "acTL") return length == 8L
            if (type == "IDAT" || type == "IEND") return false
            cursor = chunkEnd.toInt()
        }
        // If the bounded probe stopped while bytes remain before IDAT/IEND, the
        // format is inconclusive. Prefer WebView over silently flattening a late
        // APNG animation-control chunk.
        return (cursor < bytes.size &&
            (cursor >= MAX_HEADER_SCAN_BYTES || chunks >= MAX_CHUNKS)) ||
            // File probes intentionally read only a prefix. If that prefix ends
            // exactly on a chunk boundary, unseen bytes may still contain acTL.
            (hasMoreBytes && cursor >= bytes.size)
    }

    private fun isAnimatedWebp(bytes: ByteArray, hasMoreBytes: Boolean): Boolean {
        if (bytes.size < 12 || ascii(bytes, 0, 4) != "RIFF" || ascii(bytes, 8, 4) != "WEBP") return false
        val declaredRiffEnd = uint32LittleEndian(bytes, 4) + 8L
        val riffEnd = minOf(bytes.size.toLong(), declaredRiffEnd, MAX_HEADER_SCAN_BYTES.toLong())
        var cursor = 12L
        var chunks = 0
        var sawExtendedHeader = false
        while (cursor + 8L <= riffEnd && chunks < MAX_CHUNKS) {
            chunks++
            val offset = cursor.toInt()
            val length = uint32LittleEndian(bytes, offset + 4)
            val dataStart = cursor + 8L
            val dataEnd = dataStart + length
            if (dataEnd > riffEnd) {
                // The declared chunk is present in the source but extends beyond
                // our bounded prefix: its following animation metadata is unknown.
                return dataEnd <= bytes.size.toLong() &&
                    dataEnd <= declaredRiffEnd &&
                    declaredRiffEnd > MAX_HEADER_SCAN_BYTES.toLong()
            }
            when (ascii(bytes, offset, 4)) {
                "VP8X" -> {
                    if (length < 10L) return false
                    sawExtendedHeader = true
                    if ((bytes[dataStart.toInt()].toInt() and 0x02) != 0) return true
                }
                "ANIM", "ANMF" -> return true
            }
            cursor = dataEnd + (length and 1L)
        }
        // An animation control chunk may follow bounded metadata. If the scan
        // ended at its byte/chunk budget while the RIFF payload continues, fail
        // closed to the browser rather than interpreting the prefix as static.
        return (cursor + 8L <= riffEnd && chunks >= MAX_CHUNKS) ||
            (declaredRiffEnd > MAX_HEADER_SCAN_BYTES.toLong() &&
                ((bytes.size.toLong() > MAX_HEADER_SCAN_BYTES.toLong() &&
                    cursor >= MAX_HEADER_SCAN_BYTES) ||
                    (hasMoreBytes && cursor >= bytes.size && !sawExtendedHeader)))
    }

    private fun startsWith(bytes: ByteArray, prefix: ByteArray): Boolean =
        bytes.size >= prefix.size && prefix.indices.all { bytes[it] == prefix[it] }

    private fun ascii(bytes: ByteArray, offset: Int, length: Int): String =
        if (offset < 0 || length < 0 || offset + length > bytes.size) "" else
            String(bytes, offset, length, Charsets.US_ASCII)

    private fun uint32BigEndian(bytes: ByteArray, offset: Int): Long =
        ((bytes[offset].toLong() and 0xffL) shl 24) or
            ((bytes[offset + 1].toLong() and 0xffL) shl 16) or
            ((bytes[offset + 2].toLong() and 0xffL) shl 8) or
            (bytes[offset + 3].toLong() and 0xffL)

    private fun uint32LittleEndian(bytes: ByteArray, offset: Int): Long =
        (bytes[offset].toLong() and 0xffL) or
            ((bytes[offset + 1].toLong() and 0xffL) shl 8) or
            ((bytes[offset + 2].toLong() and 0xffL) shl 16) or
            ((bytes[offset + 3].toLong() and 0xffL) shl 24)

    private val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
}
