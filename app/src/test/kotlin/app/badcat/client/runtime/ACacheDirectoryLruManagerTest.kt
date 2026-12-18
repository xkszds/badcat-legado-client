package app.badcat.client.runtime

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ACacheDirectoryLruManagerTest {
    @Test
    fun accessOrderEvictsTheLeastRecentlyUsedFile() {
        val directory = createTempDirectory("badcat-acache-lru")
        var now = 1_000L
        val manager = ACacheDirectoryLruManager(
            cacheDir = directory,
            sizeLimit = 120L,
            startInitialization = { it.run() },
            nowMillis = { ++now },
        )
        val first = manager["first"].apply { writeBytes(ByteArray(60)) }
        manager.put(first)
        val second = manager["second"].apply { writeBytes(ByteArray(60)) }
        manager.put(second)
        manager["first"]
        val third = manager["third"].apply { writeBytes(ByteArray(60)) }
        manager.put(third)

        assertTrue(first.exists())
        assertFalse(second.exists())
        assertTrue(third.exists())
        directory.deleteRecursively()
    }

    @Test
    fun replacingSameKeyRetainsPinnedACacheManagerAccountingBehavior() {
        val directory = createTempDirectory("badcat-acache-replace")
        var now = 2_000L
        val manager = ACacheDirectoryLruManager(
            cacheDir = directory,
            sizeLimit = 100L,
            startInitialization = { it.run() },
            nowMillis = { ++now },
        )
        val file = manager["same-key"].apply { writeBytes(ByteArray(60)) }
        manager.put(file)
        val replacement = manager["same-key"].apply { writeBytes(ByteArray(60)) }
        manager.put(replacement)

        // Pinned ACacheManager does not subtract the old size on replacement.
        // Its LRU trim therefore evicts the just-replaced file before accounting the new size.
        assertFalse(file.exists())
        directory.deleteRecursively()
    }

    @Test
    fun initialDirectoryScanSeedsUsageDatesAndSizeBeforeNewInsertions() {
        val directory = createTempDirectory("badcat-acache-init")
        val oldFile = File(directory, aCacheFileName("old")).apply {
            writeBytes(ByteArray(70))
            setLastModified(1_000L)
        }
        var now = 2_000L
        val manager = ACacheDirectoryLruManager(
            cacheDir = directory,
            sizeLimit = 100L,
            startInitialization = { it.run() },
            nowMillis = { ++now },
        )
        val newFile = manager["new"].apply { writeBytes(ByteArray(70)) }
        manager.put(newFile)

        assertFalse(oldFile.exists())
        assertTrue(newFile.exists())
        directory.deleteRecursively()
    }

    @Test
    fun staleZeroByteUsageEntryCannotSpinTheEvictionLoop() {
        val directory = createTempDirectory("badcat-acache-stale")
        var now = 3_000L
        val manager = ACacheDirectoryLruManager(
            cacheDir = directory,
            sizeLimit = 10L,
            startInitialization = { it.run() },
            nowMillis = { ++now },
        )
        manager.remove("missing")

        val newFile = manager["large"].apply { writeBytes(ByteArray(20)) }
        manager.put(newFile)

        // Upstream's stale missing-file record reports zero bytes and can spin forever.
        // The host keeps the cache write bounded when the eviction pass cannot make progress.
        assertTrue(newFile.exists())
        directory.deleteRecursively()
    }

    @Test
    fun failedWritePathIsNotRegisteredAsAnLruAccess() {
        val directory = createTempDirectory("badcat-acache-failed-write")
        val manager = ACacheDirectoryLruManager(
            cacheDir = directory,
            sizeLimit = 100L,
            startInitialization = { it.run() },
        )
        val failedWritePath = manager.newFile("failed-write").apply {
            mkdirs()
            File(this, "keep").writeText("not deletable as a file")
        }

        // ACache.put() resolves newFile() before I/O and only registers it after a
        // successful write followed by ACacheManager.put(file).
        assertTrue(runCatching { failedWritePath.writeBytes(ByteArray(60)) }.isFailure)

        val old = manager.newFile("old").apply { writeBytes(ByteArray(60)) }
        manager.put(old)
        val newest = manager.newFile("newest").apply { writeBytes(ByteArray(60)) }
        manager.put(newest)

        assertTrue(failedWritePath.isDirectory)
        assertFalse(old.exists())
        assertTrue(newest.exists())
        directory.deleteRecursively()
    }

    @Test
    fun successfulZeroByteEvictionContinuesToTheNextLruEntry() {
        val directory = createTempDirectory("badcat-acache-zero")
        var now = 4_000L
        val manager = ACacheDirectoryLruManager(
            cacheDir = directory,
            sizeLimit = 100L,
            startInitialization = { it.run() },
            nowMillis = { ++now },
        )
        val zero = manager["zero"].apply { writeBytes(byteArrayOf()) }
        manager.put(zero)
        val older = manager["older"].apply { writeBytes(ByteArray(60)) }
        manager.put(older)
        val newest = manager["newest"].apply { writeBytes(ByteArray(60)) }
        manager.put(newest)

        assertFalse(zero.exists())
        assertFalse(older.exists())
        assertTrue(newest.exists())
        directory.deleteRecursively()
    }

    private fun createTempDirectory(prefix: String): File =
        kotlin.io.path.createTempDirectory(prefix).toFile()
}
