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
        val tokenVersion = fence.register(key).version

        assertTrue(fence.writeIfCurrent(key, tokenVersion, "00007-chapter.nb") {})
        assertEquals(ContentSaveState(tokenVersion, "00007-chapter.nb"), fence.state(key))

        fence.invalidateAll()

        assertFalse(fence.writeIfCurrent(key, tokenVersion, "00007-chapter.nb") {})
        assertEquals(tokenVersion + 1L, fence.state(key).version)
    }

    @Test
    fun invalidationRejectsARequestTokenBeforeItsFirstWrite() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 9)
        val requestToken = fence.register(key)

        fence.invalidateBook(key.bookUrl)

        assertFalse(fence.writeIfCurrent(key, requestToken.version, "00009-chapter.nb") {})
        assertEquals(requestToken.version + 1L, fence.state(key).version)
    }

    @Test
    fun globalInvalidationRejectsARequestTokenBeforeItsFirstWrite() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 10)
        val requestToken = fence.register(key)

        fence.invalidateAll()

        assertFalse(fence.writeIfCurrent(key, requestToken.version, "00010-chapter.nb") {})
        assertEquals(requestToken.version + 1L, fence.state(key).version)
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
            val request = executor.submit<Long> {
                val version = fence.register(key).version
                registered.countDown()
                version
            }
            assertFalse(registered.await(100, TimeUnit.MILLISECONDS))
            finishMutation.countDown()
            assertTrue(registered.await(5, TimeUnit.SECONDS))
            mutation.get(5, TimeUnit.SECONDS)
            val version = request.get(5, TimeUnit.SECONDS)
            assertEquals(1L, version)
            assertTrue(fence.writeIfCurrent(key, version, "00011-chapter.nb") {})
        } finally {
            finishMutation.countDown()
            executor.shutdownNow()
        }
    }
}
