package app.badcat.client.runtime

import java.io.File

/**
 * Identifies GIF resources before they enter the reader's Glide.asBitmap pipeline.
 * The native Canvas image cache stores a single Bitmap and cannot preserve GIF timing.
 */
internal object LegadoPageImageFormat {
    fun isGifSource(source: String): Boolean {
        val value = source.trim()
        if (value.startsWith("data:", ignoreCase = true)) {
            val metadata = value.substringAfter("data:", "").substringBefore(',')
            return metadata.substringBefore(';').equals("image/gif", ignoreCase = true)
        }
        val path = value.substringBefore('#').substringBefore('?')
        return path.endsWith(".gif", ignoreCase = true)
    }

    fun isGifBytes(bytes: ByteArray): Boolean =
        bytes.size >= 6 && bytes.copyOfRange(0, 6).let { it.contentEquals(GIF87A) || it.contentEquals(GIF89A) }

    /** Reads only the six-byte GIF signature; does not decode or allocate image pixels. */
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

    private val GIF87A = byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x37, 0x61)
    private val GIF89A = byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x39, 0x61)
}
