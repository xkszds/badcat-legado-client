package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import me.zhanghai.android.libarchive.ArchiveException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Small archive fixtures adapted from libarchive/libarchive's BSD-2-Clause test suite:
 * test_read_format_rar5_stored.rar.uu, test_read_format_7zip_copy.7z.uu and
 * test_read_format_7zip_encryption.7z.uu.
 */
@RunWith(AndroidJUnit4::class)
class SourceScriptArchiveSupportFixtureTest {
    @Test
    fun readsPinnedRar5And7zFixturesAndPreservesEncryptedEntryBehavior() {
        val support = SourceScriptArchiveSupport(InMemorySourceScriptLocalFileStore())

        val rar = Base64.getDecoder().decode(RAR5_STORED)
        val rarEntry = support.readEntry(rar, "helloworld.txt")
        assertNotNull(rarEntry)
        assertEquals("hello libarchive test suite!\n", String(rarEntry!!, StandardCharsets.UTF_8))

        val sevenZip = Base64.getDecoder().decode(SEVEN_ZIP_COPY)
        val sevenZipEntry = support.readEntry(sevenZip, "file1")
        assertNotNull(sevenZipEntry)
        assertTrue(String(sevenZipEntry!!, StandardCharsets.UTF_8).endsWith("file 1 contents\nhello\nhello\nhello\n"))

        val encrypted = Base64.getDecoder().decode(SEVEN_ZIP_ENCRYPTED)
        val encryptedEntry = support.readEntry(encrypted, "bar.txt")
        assertNotNull(encryptedEntry)
        assertEquals(0, encryptedEntry!!.size)
    }

    @Test
    fun zipCrcFailurePropagatesNativeArchiveException() {
        // Official libarchive ZIP fixture: file1 has a valid CRC; file2 has an invalid CRC.
        val zip = Base64.getDecoder().decode(ZIP_CRC_FAILURE)
        val support = SourceScriptArchiveSupport(InMemorySourceScriptLocalFileStore())

        val validEntry = support.readEntry(zip, "file1")
        assertNotNull(validEntry)
        assertEquals("hello\nhello\nhello\n", String(validEntry!!, StandardCharsets.UTF_8))

        val error = try {
            support.readEntry(zip, "file2")
            null
        } catch (failure: ArchiveException) {
            failure
        }
        assertNotNull(error)
    }

    @Test
    fun truncatedArchivePropagatesNativeArchiveException() {
        val rar = Base64.getDecoder().decode(RAR5_STORED).copyOf(16)
        val support = SourceScriptArchiveSupport(InMemorySourceScriptLocalFileStore())

        val error = try {
            support.readEntry(rar, "helloworld.txt")
            null
        } catch (failure: ArchiveException) {
            failure
        }
        assertNotNull(error)
    }

    @Test
    fun archiveReadFailureRemainsPrimaryAndInputCloseFailureIsSuppressed() {
        val delegate = InMemorySourceScriptLocalFileStore()
        val store = object : SourceScriptLocalFileStore by delegate {
            override fun openInputStream(path: String): InputStream =
                object : InputStream() {
                    override fun read(): Int = throw IOException("archive read failure")
                    override fun read(bytes: ByteArray, offset: Int, length: Int): Int =
                        throw IOException("archive read failure")
                    override fun close() {
                        throw IOException("archive close failure")
                    }
                }
        }

        val error = org.junit.Assert.assertThrows(ArchiveException::class.java) {
            SourceScriptArchiveSupport(store).extract("broken.rar")
        }
        assertTrue(error.message.orEmpty().contains("InputStream.read"))
        assertTrue(error.suppressed.any { it is IOException && it.message == "archive close failure" })
    }

    @Test
    fun extractsZipEntriesThroughTheAndroidFileStoreAndNativeLibarchive() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = context.externalCacheDir ?: context.cacheDir
        val archiveFile = File(root, "source-script-extract-${System.nanoTime()}.zip")
        val archiveBytes = ByteArrayOutputStream().also { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("nested/chapter.txt"))
                zip.write("native-extract-content".toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
        }.toByteArray()
        archiveFile.writeBytes(archiveBytes)

        val store = FileSourceScriptLocalFileStore(context)
        var outputDirectory: String? = null
        try {
            outputDirectory = SourceScriptArchiveSupport(store).extract("/${archiveFile.name}")
            val extracted = store.resolveFile("$outputDirectory/nested/chapter.txt")
            assertTrue("Expected native extraction to create the nested chapter file", extracted.isFile)
            assertEquals(
                "native-extract-content",
                extracted.readText(StandardCharsets.UTF_8.name()),
            )
        } finally {
            outputDirectory?.let(store::deleteFile)
            archiveFile.delete()
        }
    }

    private companion object {
        const val ZIP_CRC_FAILURE = "UEsDBAoACAAAAFlmszYAAAAAAAAAAAAAAAAEABUAZGlyL1VUCQADGVVPRtRZ/UhVeAQA6APoA1BLBwgAAAAAAAAAAAAAAABQSwMEFAAAAAgAb2azNjo3Zj0KAAAAEgAAAAUAFQBmaWxlMVVUCQADQVVPRsBZ/UhVeAQA6APoA8tIzcnJ58pAIgFQSwMEFAAIAAgAWmqzNgAAAAAAAAAAEgAAAAUAFQBmaWxlMlVUCQADrFtPRsBZ/UhVeAQA6APoA8tIzcnJ58pAIgFQSwcIOjdmEgoAAAASAAAAUEsBAhcDCgAIAAAAWWazNgAAAAAAAAAAAAAAAAQADQAAAAAAAAAQAO1BAAAAAGRpci9VVAUAAxlVT0ZVeAAAUEsBAhcDFAAIAAgAb2azNjo3Zj0KAAAAEgAAAAUADQAAAAAAAQAAAO2BRwAAAGZpbGUxVVQFAANBVU9GVXgAAFBLAQIXAxQACAAIAFpqszZ4eHh4CgAAABIAAAAFAA0AAAAAAAEAAADtgYkAAABmaWxlMlVUBQADrFtPRlV4AABQSwUGAAAAAAMAAwC/AAAA2wAAAAAA"
        const val RAR5_STORED = "UmFyIRoHAQAzkrXlCgEFBgAFAQGAgAA4MAZjLAIDC50ABJ0ApIMCtEOglYAAAQ5oZWxsb3dvcmxkLnR4dAoDE34Oq1tW6Q4aaGVsbG8gbGliYXJjaGl2ZSB0ZXN0IHN1aXRlIQodd1ZRAwUEAA=="
        const val SEVEN_ZIP_COPY = "N3q8ryccAANBxn2IPAAAAAAAAABCAAAAAAAAAIPbi2MgICAgICAgICAgICAgICAgICAgICAgICAgIGZpbGUgMSBjb250ZW50cwpoZWxsbwpoZWxsbwpoZWxsbwoBBAYAAQk8AAcLAQABAQAMPAAICgGqHd4PAAAFARENAGYAaQBsAGUAMQAAABQKAQCA1kAAqLKdARUGAQAgAAAAAAA="
        const val SEVEN_ZIP_ENCRYPTED = "N3q8ryccAAOCr+qIEAAAAAAAAABhAAAAAAAAAFj/bGq5DYjQrC1ro1q75TXf0UHZAQQGAAEJEAAHCwEAAiQG8QcBClMH2WRtZJq/DtUjAwEBBV0AAAEAAQAMCAQACAoBqGUyfgAABQEREQBiAGEAcgAuAHQAeAB0AAAAFAoBAACGNqh5sM4BFQYBACCAtIEAAA=="
    }
}
