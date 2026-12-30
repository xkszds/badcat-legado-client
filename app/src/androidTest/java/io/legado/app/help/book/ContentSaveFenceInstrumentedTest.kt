package io.legado.app.help.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class ContentSaveFenceInstrumentedTest {
    @Test
    fun firstSuccessfulWritePublishesStateAndGlobalInvalidationRejectsOldToken() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 7)
        val token = fence.register(key, "folder")
        val tokenVersion = token.version

        assertTrue(fence.writeIfCurrent(token, "00007-chapter.nb") {})
        assertEquals(ContentSaveState(tokenVersion, "00007-chapter.nb"), fence.state(key))

        fence.invalidateAll()

        assertFalse(fence.writeIfCurrent(token, "00007-chapter.nb") {})
        assertEquals(tokenVersion + 1L, fence.state(key).version)
        fence.release(token)
    }

    @Test
    fun invalidationRejectsARequestTokenBeforeItsFirstWrite() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 9)
        val requestToken = fence.register(key, "folder")

        fence.invalidateBook(key.bookUrl)

        assertFalse(fence.writeIfCurrent(requestToken, "00009-chapter.nb") {})
        assertEquals(requestToken.version + 1L, fence.state(key).version)
        fence.release(requestToken)
        assertEquals(0, fence.trackedKeyCount())
    }

    @Test
    fun globalInvalidationRejectsARequestTokenBeforeItsFirstWrite() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 10)
        val requestToken = fence.register(key, "folder")

        fence.invalidateAll()

        assertFalse(fence.writeIfCurrent(requestToken, "00010-chapter.nb") {})
        assertEquals(requestToken.version + 1L, fence.state(key).version)
        fence.release(requestToken)
        assertEquals(0, fence.trackedKeyCount())
    }

    @Test
    fun fileNameSelectionAndOperationAreAtomicAgainstCacheReplacement() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 22)
        fence.replace(key, "old-title.nb") {}
        val operationEntered = CountDownLatch(1)
        val finishOperation = CountDownLatch(1)
        val replacementFinished = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)
        try {
            val operation = executor.submit<String> {
                fence.withCurrentFileName(key, "fallback.nb") { fileName ->
                    operationEntered.countDown()
                    check(finishOperation.await(5, TimeUnit.SECONDS))
                    fileName
                }
            }
            assertTrue(operationEntered.await(5, TimeUnit.SECONDS))
            val replacement = executor.submit {
                fence.replace(key, "new-title.nb") {}
                replacementFinished.countDown()
            }
            assertFalse(replacementFinished.await(100, TimeUnit.MILLISECONDS))
            finishOperation.countDown()
            assertEquals("old-title.nb", operation.get(5, TimeUnit.SECONDS))
            assertTrue(replacementFinished.await(5, TimeUnit.SECONDS))
            replacement.get(5, TimeUnit.SECONDS)
            assertEquals("new-title.nb", fence.state(key).fileName)
        } finally {
            finishOperation.countDown()
            executor.shutdownNow()
        }
    }
    @Test
    fun releasedUnwrittenRequestTokensArePrunedAndReleaseIsIdempotent() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 12)
        val token = fence.register(key, "folder")

        assertEquals(1, fence.activeRequestCount())
        assertEquals(1, fence.trackedKeyCount())
        fence.release(token)
        fence.release(token)

        assertEquals(0, fence.activeRequestCount())
        assertEquals(0, fence.trackedKeyCount())
    }

    @Test
    fun successfulWriteRetainsPersistedMappingAfterRequestRelease() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 13)
        val token = fence.register(key, "folder")

        assertTrue(fence.writeIfCurrent(token, "00013-chapter.nb") {})
        fence.release(token)

        assertEquals(0, fence.activeRequestCount())
        assertEquals("00013-chapter.nb", fence.state(key).fileName)
        assertEquals(1, fence.trackedKeyCount())
    }

    @Test
    fun exclusiveCacheMutationBlocksNewRequestTokenRegistration() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 11)
        val mutationEntered = CountDownLatch(1)
        val finishMutation = CountDownLatch(1)
        val registered = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)
        try {
            val mutation = executor.submit {
                fence.exclusive {
                    fence.invalidateBook(key.bookUrl)
                    mutationEntered.countDown()
                    check(finishMutation.await(5, TimeUnit.SECONDS))
                }
            }
            assertTrue(mutationEntered.await(5, TimeUnit.SECONDS))
            val request = executor.submit<ContentSaveToken> {
                val token = fence.register(key, "folder")
                registered.countDown()
                token
            }
            assertFalse(registered.await(100, TimeUnit.MILLISECONDS))
            finishMutation.countDown()
            assertTrue(registered.await(5, TimeUnit.SECONDS))
            mutation.get(5, TimeUnit.SECONDS)
            val token = request.get(5, TimeUnit.SECONDS)
            assertEquals(1L, token.version)
            assertTrue(fence.writeIfCurrent(token, "00011-chapter.nb") {})
            fence.release(token)
        } finally {
            finishMutation.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun reconstructedTokenCannotReleaseOrWriteThroughAnotherRequestsLease() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 19)
        val owner = fence.register(key, "folder")
        val reconstructed = ContentSaveToken(key, "folder", owner.version)

        assertFalse(fence.isCurrent(reconstructed))
        assertFalse(fence.writeIfCurrent(reconstructed, "forged.nb") {})
        fence.release(reconstructed)
        assertFalse(reconstructed.released.get())

        assertEquals(1, fence.activeRequestCount())
        assertEquals(1, fence.trackedKeyCount())
        assertTrue(fence.isCurrent(owner))
        assertTrue(fence.writeIfCurrent(owner, "owned.nb") {})
        fence.release(owner)
        assertEquals(0, fence.activeRequestCount())
        assertEquals(1, fence.trackedKeyCount())
    }

    @Test
    fun foreignFenceCannotReleaseOrRevokeAnotherFencesToken() {
        val ownerFence = ContentSaveFence()
        val foreignFence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 20)
        val token = ownerFence.register(key, "folder")

        foreignFence.release(token)

        assertFalse(token.released.get())
        assertTrue(ownerFence.isCurrent(token))
        assertEquals(1, ownerFence.activeRequestCount())
        assertTrue(ownerFence.writeIfCurrent(token, "owned.nb") {})
        ownerFence.release(token)
        assertEquals(0, ownerFence.activeRequestCount())
    }

    @Test
    fun readThroughMaintenanceWriteCannotBypassAnActiveRequestLease() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 21)
        val token = fence.register(key, "folder")
        var writeCount = 0

        assertFalse(
            fence.writeIfCurrentMaintenance(key, token.version, "repair.nb") {
                writeCount++
            }
        )
        assertEquals(0, writeCount)
        assertTrue(fence.isCurrent(token))

        fence.release(token)
        assertTrue(
            fence.writeIfCurrentMaintenance(key, token.version, "repair.nb") {
                writeCount++
            }
        )
        assertEquals(1, writeCount)
        assertEquals(ContentSaveState(token.version, "repair.nb"), fence.state(key))
    }

    @Test
    fun concurrentRequestLeasesForOneChapterKeyReleaseIndependently() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 14)
        val first = fence.register(key, "folder")
        val second = fence.register(key, "folder")

        assertEquals(2, fence.activeRequestCount())
        assertEquals(1, fence.trackedKeyCount())
        fence.invalidateBook(key.bookUrl)

        fence.release(first)
        assertEquals(1, fence.activeRequestCount())
        assertEquals(1, fence.trackedKeyCount())
        assertEquals(1L, fence.state(key).version)
        assertFalse(fence.writeIfCurrent(first, "stale.nb") {})

        fence.release(second)
        assertEquals(0, fence.activeRequestCount())
        assertEquals(0, fence.trackedKeyCount())
    }

}
