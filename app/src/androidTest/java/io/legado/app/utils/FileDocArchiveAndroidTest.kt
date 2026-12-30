package io.legado.app.utils

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FileDocArchiveAndroidTest {
    @Test
    fun fileDocReadsWritesAndListsLocalFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "file-doc-${System.nanoTime()}")
        assertTrue(root.mkdirs())
        try {
            val file = File(root, "chapter.txt").apply { writeText("first") }
            val doc = FileDoc.fromFile(file)
            assertEquals("chapter.txt", doc.name)
            assertEquals("first", doc.readText())
            doc.writeText("second")
            assertEquals("second", file.readText())

            val listed = FileDoc.fromDir(root.absolutePath).list().orEmpty()
            assertEquals(listOf("chapter.txt"), listed.map { it.name })
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun archiveFacadeListsAndExtractsThroughFileDocAndLibArchive() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "archive-doc-${System.nanoTime()}")
        assertTrue(root.mkdirs())
        try {
            val archive = File(root, "novel.zip").apply {
                writeBytes(zipBytes("chapter.txt" to "chapter-body"))
            }
            val doc = FileDoc.fromFile(archive)
            assertTrue(ArchiveUtils.isArchive(doc.name))
            assertEquals(
                listOf("chapter.txt"),
                ArchiveUtils.getArchiveFilesName(doc) { true }
            )

            val output = File(root, "expanded")
            val files = ArchiveUtils.deCompress(doc, output.absolutePath)
            assertEquals(1, files.size)
            assertEquals("chapter-body", files.single().readText())
            assertTrue(files.single().canonicalPath.startsWith(output.canonicalPath))
        } finally {
            root.deleteRecursively()
        }
    }

    private fun zipBytes(vararg entries: Pair<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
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
