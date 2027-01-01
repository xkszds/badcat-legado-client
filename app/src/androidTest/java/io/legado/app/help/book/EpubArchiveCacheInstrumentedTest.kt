package io.legado.app.help.book

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.legado.app.data.entities.Book
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EpubArchiveCacheInstrumentedTest {

    private fun newTempDirectory(prefix: String): File {
        val cacheDir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val directory = File.createTempFile(prefix, ".dir", cacheDir)
        check(directory.delete())
        check(directory.mkdir())
        return directory
    }

    @Test
    fun differentLocalBookUrisWithTheSameOriginNameHaveDifferentCacheFiles() {
        val first = Book(
            bookUrl = "content://provider-a/document/42",
            originName = "shared.epub",
            name = "First EPUB",
            author = "Author A",
        )
        val second = Book(
            bookUrl = "content://provider-b/document/42",
            originName = "shared.epub",
            name = "Second EPUB",
            author = "Author B",
        )
        assertEquals(first.originName, second.originName)
        assertEquals(
            EpubArchiveCache.cacheFileName(first.bookUrl),
            EpubArchiveCache.cacheFileName(first.bookUrl),
        )
        assertFalse(
            EpubArchiveCache.cacheFileName(first.bookUrl) ==
                EpubArchiveCache.cacheFileName(second.bookUrl),
        )
    }

    @Test
    fun failedReplacementRestoresThePreviouslyPublishedArchive() {
        val directory = newTempDirectory("epub-cache")
        val target = directory.resolve("sample.epub")
        target.writeText("previous-complete-archive")
        try {
            val failure = runCatching {
                EpubArchiveCache.writeAtomically(target) { output ->
                    output.write("partial-replacement".toByteArray())
                    throw IOException("simulated source read failure")
                }
            }.exceptionOrNull()
            assertTrue(failure is IOException)
            assertEquals("previous-complete-archive", target.readText())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun cleanupKeepsReferencedArchivesAndRemovesOrphans() {
        val directory = newTempDirectory("epub-clean")
        val retained = directory.resolve("kept.epub").apply { writeText("kept") }
        val orphan = directory.resolve("orphan.epub").apply { writeText("orphan") }
        try {
            EpubArchiveCache.removeInvalid(directory, setOf(retained.name))
            assertTrue(retained.isFile)
            assertFalse(orphan.exists())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun archivePublicationAndCleanupShareOneExclusiveOwnerLock() {
        val firstEntered = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val secondEntered = CountDownLatch(1)
        val first = thread {
            EpubArchiveCache.withLock {
                firstEntered.countDown()
                check(releaseFirst.await(5, TimeUnit.SECONDS))
            }
        }
        assertTrue(firstEntered.await(5, TimeUnit.SECONDS))
        val second = thread {
            EpubArchiveCache.withLock { secondEntered.countDown() }
        }
        try {
            assertFalse(secondEntered.await(100, TimeUnit.MILLISECONDS))
        } finally {
            releaseFirst.countDown()
        }
        assertTrue(secondEntered.await(5, TimeUnit.SECONDS))
        first.join(5_000)
        second.join(5_000)
        assertFalse(first.isAlive)
        assertFalse(second.isAlive)
    }
}
