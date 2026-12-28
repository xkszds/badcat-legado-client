package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoPageImageFormatTest {
    @Test
    fun detectsGifApngAndAnimatedWebpButNotTheirStaticCounterparts() {
        assertTrue(LegadoPageImageFormat.isAnimatedBytes(gif87a()))
        assertTrue(LegadoPageImageFormat.isAnimatedBytes(gif89a()))
        assertTrue(LegadoPageImageFormat.isAnimatedBytes(apng()))
        assertFalse(LegadoPageImageFormat.isAnimatedBytes(staticPng()))
        assertTrue(LegadoPageImageFormat.isAnimatedBytes(webp(animated = true)))
        assertFalse(LegadoPageImageFormat.isAnimatedBytes(webp(animated = false)))
    }

    @Test
    fun animatedDataUrlsAreDetectedByPayloadRatherThanSharedMimeExtension() {
        val apngUrl = "data:image/png," + percentEncoded(apng())
        val animatedWebpUrl = "data:image/webp," + percentEncoded(webp(animated = true))
        val staticWebpUrl = "data:image/webp," + percentEncoded(webp(animated = false))
        assertTrue(LegadoPageImageFormat.isAnimatedSource(apngUrl))
        assertTrue(LegadoPageImageFormat.isAnimatedSource(animatedWebpUrl))
        assertFalse(LegadoPageImageFormat.isAnimatedSource(staticWebpUrl))
        assertTrue(LegadoPageImageFormat.isAnimatedSource("data:image/gif;base64,broken"))
    }

    @Test
    fun extensionlessCachedFilesAreSniffedWithoutDecodingPixels() {
        val file = File.createTempFile("reader-animated-", ".cache")
        try {
            file.writeBytes(apng())
            assertTrue(LegadoPageImageFormat.isAnimatedFile(file))
            file.writeBytes(webp(animated = true))
            assertTrue(LegadoPageImageFormat.isAnimatedFile(file))
            file.writeBytes(staticPng())
            assertFalse(LegadoPageImageFormat.isAnimatedFile(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun pngAnimationMetadataBeyondChunkBudgetFailsClosedToBrowser() {
        val precedingChunks = buildList {
            add(chunk("IHDR", ByteArray(13)))
            repeat(1023) { add(chunk("tEXt", ByteArray(0))) }
        }.fold(ByteArray(0)) { acc, value -> acc + value }
        val lateAnimationControl = chunk("acTL", ByteArray(8))
        val lateApng = PNG_SIGNATURE + precedingChunks + lateAnimationControl +
            chunk("IDAT", byteArrayOf(1, 2, 3))
        assertTrue(LegadoPageImageFormat.isAnimatedBytes(lateApng))
    }

    @Test
    fun pngAnimationMetadataBeyondByteBudgetFailsClosedToBrowser() {
        val largeMetadata = chunk("iTXt", ByteArray(1024 * 1024))
        val lateApng = PNG_SIGNATURE + chunk("IHDR", ByteArray(13)) + largeMetadata +
            chunk("acTL", ByteArray(8)) + chunk("IDAT", byteArrayOf(1))
        assertTrue(LegadoPageImageFormat.isAnimatedBytes(lateApng))
    }

    @Test
    fun webpProbeFailsClosedWhenDeclaredAnimationMetadataIsBeyondByteBudget() {
        val largeStaticMetadata = "XMP ".toByteArray() + littleEndian(1024 * 1024) +
            ByteArray(1024 * 1024)
        val animation = "ANIM".toByteArray() + littleEndian(6) + ByteArray(6)
        val chunks = largeStaticMetadata + animation
        val lateWebp = "RIFF".toByteArray() + littleEndian(4 + chunks.size) +
            "WEBP".toByteArray() + chunks
        assertTrue(LegadoPageImageFormat.isAnimatedBytes(lateWebp))
    }


    @Test
    fun cachedPngProbeFailsClosedWhenNextChunkStartsExactlyAfterOneMiBPrefix() {
        val prefixBudget = 1024 * 1024
        val header = PNG_SIGNATURE + chunk("IHDR", ByteArray(13))
        val metadataPayloadSize = prefixBudget - header.size - 12
        val metadata = chunk("iTXt", ByteArray(metadataPayloadSize))
        val prefix = header + metadata
        assertTrue(prefix.size == prefixBudget)
        assertFalse(LegadoPageImageFormat.isAnimatedBytes(prefix))
        val file = File.createTempFile("reader-late-apng-", ".cache")
        try {
            file.writeBytes(prefix + chunk("acTL", ByteArray(8)) + chunk("IDAT", byteArrayOf(1)))
            assertTrue(LegadoPageImageFormat.isAnimatedFile(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun malformedChunkLengthsDoNotCauseOutOfBoundsReads() {
        val malformedPng = PNG_SIGNATURE + chunk("acTL", ByteArray(8)).copyOfRange(0, 13)
        val malformedWebp = "RIFF".toByteArray() + littleEndian(18) +
            "WEBPVP8X".toByteArray() + littleEndian(0x7fff_ffff) + ByteArray(10)
        assertFalse(LegadoPageImageFormat.isAnimatedBytes(malformedPng))
        assertFalse(LegadoPageImageFormat.isAnimatedBytes(malformedWebp))
    }

    private fun percentEncoded(bytes: ByteArray): String =
        bytes.joinToString("") { byte ->
            "%" + (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        }

    private fun gif87a() = byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x37, 0x61)
    private fun gif89a() = byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x39, 0x61)
    private fun staticPng(): ByteArray = PNG_SIGNATURE +
        chunk("IHDR", ByteArray(13)) + chunk("IDAT", byteArrayOf(1, 2, 3)) + chunk("IEND", byteArrayOf())
    private fun apng(): ByteArray = PNG_SIGNATURE +
        chunk("IHDR", ByteArray(13)) + chunk("acTL", ByteArray(8)) +
        chunk("fcTL", ByteArray(26)) + chunk("IDAT", byteArrayOf(1, 2, 3)) + chunk("IEND", byteArrayOf())
    private fun chunk(type: String, data: ByteArray): ByteArray =
        bigEndian(data.size) + type.toByteArray(Charsets.US_ASCII) + data + ByteArray(4)
    private fun webp(animated: Boolean): ByteArray {
        val flags = if (animated) 0x02.toByte() else 0x00.toByte()
        val vp8x = byteArrayOf(flags) + ByteArray(9)
        val chunk = "VP8X".toByteArray() + littleEndian(vp8x.size) + vp8x
        return "RIFF".toByteArray() + littleEndian(4 + chunk.size) + "WEBP".toByteArray() + chunk
    }
    private fun bigEndian(value: Int) = byteArrayOf(
        (value ushr 24).toByte(), (value ushr 16).toByte(), (value ushr 8).toByte(), value.toByte(),
    )
    private fun littleEndian(value: Int) = byteArrayOf(
        value.toByte(), (value ushr 8).toByte(), (value ushr 16).toByte(), (value ushr 24).toByte(),
    )
    private companion object {
        val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
    }
}
