package app.badcat.client.runtime

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveTempStartupCleanerTest {
    @Test
    fun clearsStaleArchiveTempOncePerCacheRootAndKeepsCurrentProcessFiles() {
        val root = Files.createTempDirectory("badcat-archive-temp-test").toFile()
        try {
            val archiveTemp = File(root, "ArchiveTemp")
            assertTrue(archiveTemp.mkdirs())
            val stale = File(archiveTemp, "stale.txt").apply { writeText("stale") }

            ArchiveTempStartupCleaner.prepare(root)

            assertTrue(archiveTemp.isDirectory)
            assertFalse(stale.exists())

            val current = File(archiveTemp, "current.txt").apply { writeText("current") }
            ArchiveTempStartupCleaner.prepare(root)
            assertTrue(current.exists())
        } finally {
            root.deleteRecursively()
        }
    }
}
