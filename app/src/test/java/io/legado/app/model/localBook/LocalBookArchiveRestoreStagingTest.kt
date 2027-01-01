package io.legado.app.model.localBook

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalBookArchiveRestoreStagingTest {
    @Test
    fun concurrentRestoresUseDistinctDirectoriesAndCleanupAfterCompletion() {
        val cacheDir = Files.createTempDirectory("local-archive-restore").toFile()
        var firstRoot: File? = null
        var secondRoot: File? = null
        try {
            withLocalArchiveRestoreStaging(cacheDir) { first ->
                firstRoot = first
                val firstExtracted = File(first, "ArchiveTemp/shared.zip/book.txt").apply {
                    parentFile!!.mkdirs()
                    writeText("first archive")
                }
                withLocalArchiveRestoreStaging(cacheDir) { second ->
                    secondRoot = second
                    assertNotEquals(first.canonicalPath, second.canonicalPath)
                    val secondExtracted = File(second, "ArchiveTemp/shared.zip/book.txt").apply {
                        parentFile!!.mkdirs()
                        writeText("second archive")
                    }
                    assertTrue(firstExtracted.readText() == "first archive")
                    assertTrue(secondExtracted.readText() == "second archive")
                }
                assertFalse(secondRoot!!.exists())
                assertTrue(firstExtracted.exists())
            }
            assertFalse(firstRoot!!.exists())
        } finally {
            cacheDir.deleteRecursively()
        }
    }

    @Test
    fun stagingDirectoryIsRemovedWhenRestoreFails() {
        val cacheDir = Files.createTempDirectory("local-archive-restore-failure").toFile()
        var stagingRoot: File? = null
        try {
            try {
                withLocalArchiveRestoreStaging(cacheDir) { root ->
                    stagingRoot = root
                    File(root, "partial.txt").writeText("partial")
                    throw IllegalStateException("simulated extraction failure")
                }
            } catch (expected: IllegalStateException) {
                assertTrue(expected.message!!.contains("simulated"))
            }
            assertFalse(stagingRoot!!.exists())
        } finally {
            cacheDir.deleteRecursively()
        }
    }
}
