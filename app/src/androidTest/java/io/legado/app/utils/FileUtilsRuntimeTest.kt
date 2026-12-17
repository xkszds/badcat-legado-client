package io.legado.app.utils

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.UUID
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FileUtilsRuntimeTest {
    @Test
    fun createWriteReadAndDeleteMatchPinnedHelpers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "file-utils-" + UUID.randomUUID())
        val file = FileUtils.createFileIfNotExist(root, "nested", "sample.txt")
        val content = "  hello Legado\n"

        assertTrue(file.isFile)
        assertTrue(FileUtils.writeText(file.absolutePath, content))
        assertEquals("hello Legado", FileUtils.readText(file.absolutePath))
        assertArrayEquals(content.toByteArray(), FileUtils.readBytes(file.absolutePath))
        assertEquals("txt", FileUtils.getExtension(file.name))
        assertTrue(FileUtils.delete(root, deleteRootDir = true))
        assertFalse(root.exists())
    }

    @Test
    fun fileListingAndSizeFormattingUsePinnedOrderingAndUnits() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "file-utils-sort-" + UUID.randomUUID())
        assertTrue(root.mkdirs())
        assertTrue(FileUtils.writeText(File(root, "b.txt").absolutePath, "bb"))
        assertTrue(FileUtils.writeText(File(root, "a.txt").absolutePath, "a"))

        val sorted = FileUtils.listFiles(
            startDirPath = root.absolutePath,
            sortType = FileUtils.BY_NAME_ASC,
        )
        assertEquals(listOf("a.txt", "b.txt"), sorted.map(File::getName))
        assertEquals("0", ConvertUtils.formatFileSize(0))
        assertEquals("1 kb", ConvertUtils.formatFileSize(1024))
        assertEquals("2 b", FileUtils.getSize(File(root, "b.txt").absolutePath))
        assertTrue(FileUtils.delete(root, deleteRootDir = true))
        assertFalse(root.exists())
    }

    @Test
    fun convertUtilsRetainsPinnedPrimitiveConversions() {
        assertEquals(513, ConvertUtils.toInt(byteArrayOf(1, 2)))
        assertEquals(12, ConvertUtils.toInt("12"))
        assertEquals(-1, ConvertUtils.toInt("not-a-number"))
        assertEquals(1.5f, ConvertUtils.toFloat("1.5"), 0.0001f)
    }
}
