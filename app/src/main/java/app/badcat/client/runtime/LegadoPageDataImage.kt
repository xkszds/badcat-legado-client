package app.badcat.client.runtime

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Size

/**
 * Bounded decoder for browser-style raster data URLs used by the native reader.
 *
 * It deliberately shares one byte parser between intrinsic-size measurement and
 * final bitmap decoding so Canvas never measures a resource using different bytes.
 */
internal object LegadoPageDataImage {
    private const val MAX_URI_CHARS = 8 * 1024 * 1024
    private const val MAX_DECODED_BYTES = 4 * 1024 * 1024
    private const val MAX_DIMENSION = 16_384
    private const val MAX_PIXELS = 32L * 1024 * 1024

    private data class Payload(val bytes: ByteArray, val mime: String)

    fun isDataImage(source: String): Boolean =
        source.trimStart().startsWith("data:image/", ignoreCase = true)

    fun readSize(source: String): Size? {
        val payload = readPayload(source) ?: return null
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        return try {
            BitmapFactory.decodeByteArray(payload.bytes, 0, payload.bytes.size, options)
            if (!validDimensions(options.outWidth, options.outHeight)) null
            else Size(options.outWidth, options.outHeight)
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    fun decode(source: String, targetWidthPx: Int, targetHeightPx: Int): Bitmap? {
        if (targetWidthPx <= 0 || targetHeightPx <= 0) return null
        val payload = readPayload(source) ?: return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(payload.bytes, 0, payload.bytes.size, bounds)
            if (!validDimensions(bounds.outWidth, bounds.outHeight)) return null
            val sample = sampleSize(
                bounds.outWidth, bounds.outHeight, targetWidthPx, targetHeightPx,
            )
            BitmapFactory.decodeByteArray(
                payload.bytes,
                0,
                payload.bytes.size,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            )
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun readPayload(source: String): Payload? {
        val value = source.trim()
        if (value.length !in 1..MAX_URI_CHARS || !value.startsWith("data:", ignoreCase = true)) return null
        val comma = value.indexOf(',')
        if (comma <= 5 || comma == value.lastIndex) return null
        val metadata = value.substring(5, comma).split(';')
        val mime = metadata.firstOrNull()?.lowercase() ?: return null
        if (mime !in SUPPORTED_MIME_TYPES) return null
        val base64 = metadata.drop(1).any { it.equals("base64", ignoreCase = true) }
        val encoded = value.substring(comma + 1)
        val bytes = if (base64) {
            runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull()
        } else {
            decodePercentBytes(encoded)
        } ?: return null
        if (bytes.isEmpty() || bytes.size > MAX_DECODED_BYTES) return null
        return Payload(bytes, mime)
    }

    private fun decodePercentBytes(value: String): ByteArray? {
        val output = ByteArray(value.length.coerceAtMost(MAX_DECODED_BYTES))
        var count = 0
        var index = 0
        while (index < value.length) {
            if (count >= MAX_DECODED_BYTES) return null
            val char = value[index]
            val byte = if (char == '%') {
                if (index + 2 >= value.length) return null
                val high = value[index + 1].digitToIntOrNull(16) ?: return null
                val low = value[index + 2].digitToIntOrNull(16) ?: return null
                index += 3
                ((high shl 4) or low).toByte()
            } else {
                if (char.code > 0x7f) return null
                index++
                char.code.toByte()
            }
            output[count++] = byte
        }
        return output.copyOf(count)
    }

    private fun validDimensions(width: Int, height: Int): Boolean =
        width in 1..MAX_DIMENSION &&
            height in 1..MAX_DIMENSION &&
            width.toLong() * height.toLong() <= MAX_PIXELS

    private fun sampleSize(width: Int, height: Int, targetWidth: Int, targetHeight: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= targetWidth &&
            height / (sample * 2) >= targetHeight
        ) {
            sample *= 2
        }
        return sample
    }

    private val SUPPORTED_MIME_TYPES = setOf(
        "image/png", "image/jpeg", "image/jpg", "image/gif", "image/webp",
    )
}
