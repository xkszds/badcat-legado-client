package io.legado.app.help.http

import io.legado.app.utils.Utf8BomUtils
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class OkHttpResponseBodyExtensionsTest {
    @Test
    fun utf8BomHelpersMatchPinnedByteAndStringBehavior() {
        val payload = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "A".toByteArray()
        assertTrue(Utf8BomUtils.hasBom(payload))
        assertArrayEquals("A".toByteArray(), Utf8BomUtils.removeUTF8BOM(payload))
        assertEquals("A", Utf8BomUtils.removeUTF8BOM(String(payload)))
        assertEquals(false, Utf8BomUtils.hasBom(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())))
    }

    @Test
    fun responseBodyTextHonorsExplicitAndContentTypeCharsetsAndRemovesBom() {
        val latin1 = Charset.forName("ISO-8859-1")
        val explicitBytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            "café".toByteArray(latin1)
        val explicit = explicitBytes.toResponseBody("text/plain".toMediaType())
        assertEquals("café", explicit.text("ISO-8859-1"))

        val headerBytes = "café".toByteArray(latin1)
        val fromHeader = headerBytes.toResponseBody(
            "text/plain; charset=ISO-8859-1".toMediaType(),
        )
        assertEquals("café", fromHeader.text())
    }

    @Test
    fun decompressedOnlyWrapsZipAndReadsFirstEntry() {
        val zipBytes = ByteArrayOutputStream().use { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("first.txt"))
                zip.write("first-entry".toByteArray())
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("second.txt"))
                zip.write("second-entry".toByteArray())
                zip.closeEntry()
            }
            output.toByteArray()
        }
        val zipBody = zipBytes.toResponseBody("application/zip".toMediaType())
        val decoded = zipBody.decompressed()
        assertEquals(null, decoded.contentType())
        assertEquals(-1L, decoded.contentLength())
        assertEquals("first-entry", decoded.string())

        val ordinary = "plain".toResponseBody("text/plain".toMediaType())
        assertSame(ordinary, ordinary.decompressed())
    }
}
