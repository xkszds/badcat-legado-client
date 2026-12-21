package io.legado.app.help.source

import io.legado.app.constant.SourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class SourceVerificationHelpTest {

    private class TestUiHost : SourceVerificationUiHost {
        override fun openVerificationCode(source: io.legado.app.data.entities.BaseSource, imageUrl: String, verificationResultKey: String) = Unit
        override fun openBrowser(
            source: io.legado.app.data.entities.BaseSource,
            url: String,
            title: String,
            saveResult: Boolean,
            refetchAfterSuccess: Boolean,
            html: String?,
            verificationResultKey: String?,
        ) = Unit
        override fun showBrowser(
            source: io.legado.app.data.entities.BaseSource,
            url: String,
            html: String?,
            preloadJs: String?,
            config: String?,
        ) = Unit
    }

    @Test
    fun cancellingVerificationUnparksWaiterAndRetainsEmptyResultUntilCleanup() {
        val key = SourceVerificationHelp.registerVerificationAttempt(Thread.currentThread())
        var closed = false
        assertTrue(SourceVerificationHelp.attachVerificationUi(key) { closed = true })

        SourceVerificationHelp.cancelVerificationAttempt(key)

        assertEquals("" to "", SourceVerificationHelp.getResult(key))
        assertTrue(closed)
        SourceVerificationHelp.clearResult(key)
        assertNull(SourceVerificationHelp.getVerificationResultForTest(key))
    }

    @Test
    fun cancellationClosesUiBeforeWokenWaiterCanClearAttempt() {
        repeat(64) {
            val ready = CountDownLatch(1)
            val keyHolder = arrayOfNulls<String>(1)
            var closed = false
            val waiter = Thread {
                val key = keyHolder[0] ?: error("verification key missing")
                ready.countDown()
                while (SourceVerificationHelp.getResult(key) == null) {
                    Thread.yield()
                }
                SourceVerificationHelp.clearResult(key)
            }
            val key = SourceVerificationHelp.registerVerificationAttempt(waiter)
            keyHolder[0] = key
            assertTrue(SourceVerificationHelp.attachVerificationUi(key) { closed = true })
            waiter.start()
            assertTrue(ready.await(1, TimeUnit.SECONDS))

            SourceVerificationHelp.cancelVerificationAttempt(key)
            waiter.join(1_000)

            assertFalse("waiter should finish", waiter.isAlive)
            assertTrue("cancellation must close the attached UI before cleanup", closed)
            SourceVerificationHelp.clearResult(key)
        }
    }

    @Test
    fun lateVerificationUiAttachmentIsRejectedAfterCancellation() {
        val key = SourceVerificationHelp.registerVerificationAttempt(Thread.currentThread())
        SourceVerificationHelp.cancelVerificationAttempt(key)
        var closeCalled = false

        assertFalse(SourceVerificationHelp.attachVerificationUi(key) { closeCalled = true })
        assertFalse(closeCalled)
        assertEquals("" to "", SourceVerificationHelp.getResult(key))

        SourceVerificationHelp.clearResult(key)
        assertNull(SourceVerificationHelp.getVerificationResultForTest(key))
    }

    @Test
    fun lifecycleHostClearCannotRemoveAReplacementHost() {
        val first = TestUiHost()
        val second = TestUiHost()
        SourceVerificationUiHostRegistry.install(first)
        SourceVerificationUiHostRegistry.install(second)

        SourceVerificationUiHostRegistry.clear(first)
        assertSame(second, SourceVerificationUiHostRegistry.requireHost())

        SourceVerificationUiHostRegistry.clear(second)
        assertTrue(runCatching { SourceVerificationUiHostRegistry.requireHost() }.isFailure)
    }

    @Test
    fun concurrentRequestsShareAndReleaseOneFlight() {
        val registry = VerificationFlightRegistry()
        val owner = registry.acquire("same-source-host")
        val waiter = registry.acquire("same-source-host")

        assertTrue(owner.owner)
        assertFalse(waiter.owner)
        registry.complete(owner)
        assertEquals(
            VerificationFlightWaitResult.Completed,
            registry.await(waiter, 1_000_000_000L),
        )
        assertFalse(registry.release("same-source-host", owner))
        assertTrue(registry.release("same-source-host", waiter))
    }

    @Test
    fun abandonedOwnerMakesWaitersRetry() {
        val registry = VerificationFlightRegistry()
        val owner = registry.acquire("retry-key")
        val waiter = registry.acquire("retry-key")
        registry.abandon(owner)

        assertEquals(
            VerificationFlightWaitResult.Retry,
            registry.await(waiter, 1_000_000_000L),
        )
        registry.release("retry-key", owner)
        registry.release("retry-key", waiter)
    }

    @Test
    fun failedOwnerPropagatesTheSameFailureToWaiters() {
        val registry = VerificationFlightRegistry()
        val owner = registry.acquire("failure-key")
        val waiter = registry.acquire("failure-key")
        val expected = IllegalStateException("verification fixture")
        registry.fail(owner, expected)

        val actual = runCatching {
            registry.await(waiter, 1_000_000_000L)
        }.exceptionOrNull()
        assertTrue(actual === expected)
        registry.release("failure-key", owner)
        registry.release("failure-key", waiter)
    }

    @Test
    fun flightKeyIsScopedBySourceAndOriginHostNotPath() {
        val first = verificationFlightKey("source-a", SourceType.book, "https://example.test/a")
        val second = verificationFlightKey("source-a", SourceType.book, "https://example.test/b")
        val otherSource = verificationFlightKey("source-b", SourceType.book, "https://example.test/a")
        val otherType = verificationFlightKey("source-a", SourceType.rss, "https://example.test/a")

        assertEquals(first, second)
        assertFalse(first == otherSource)
        assertFalse(first == otherType)
        assertNull(verificationFlightKey("source-a", SourceType.book, "not a URL"))
    }

    @Test
    fun onlyBrowserRefetchWithoutCustomHtmlCanJoinAFlight() {
        assertTrue(canJoinVerificationFlight(true, true, null))
        assertFalse(canJoinVerificationFlight(false, true, null))
        assertFalse(canJoinVerificationFlight(true, false, null))
        assertFalse(canJoinVerificationFlight(true, true, "<html/>"))
    }
}
