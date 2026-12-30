package io.legado.app.utils.compress

import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibArchiveUtilsAndroidTest {
    @Test
    fun readsZipEntryBytesAndListsFileNames() {
        val bytes = zipBytes("nested/file.txt" to "reader-content")
        val content = LibArchiveUtils.getByteArrayContent(
            ByteArrayInputStream(bytes),
            "nested/file.txt",
        )
        assertArrayEquals("reader-content".toByteArray(), content)

        withArchiveFile(bytes) { file ->
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                assertEquals(
                    listOf("nested/file.txt"),
                    LibArchiveUtils.getFilesName(pfd) { true },
                )
            }
        }
    }

    @Test
    fun extractsSafeEntriesAndRejectsPathTraversal() {
        val bytes = zipBytes(
            "nested/file.txt" to "safe",
            "../escape.txt" to "outside",
        )
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "libarchive-extract-${System.nanoTime()}")
        assertTrue(root.mkdirs())
        val archive = File(context.cacheDir, "libarchive-input-${System.nanoTime()}.zip")
        archive.writeBytes(bytes)
        try {
            assertThrows(SecurityException::class.java) {
                ParcelFileDescriptor.open(archive, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    LibArchiveUtils.unArchive(pfd, root)
                }
            }
            assertEquals("safe", File(root, "nested/file.txt").readText())
            assertFalse(File(root.parentFile, "escape.txt").exists())
        } finally {
            root.deleteRecursively()
            archive.delete()
        }
    }

    private fun withArchiveFile(bytes: ByteArray, block: (File) -> Unit) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "libarchive-list-${System.nanoTime()}.zip")
        file.writeBytes(bytes)
        try {
            block(file)
        } finally {
            file.delete()
        }
    }

    private fun zipBytes(vararg entries: Pair<String, String>): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, value) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(value.toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }
}
