package app.badcat.client.runtime

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class SourceWebViewInteractionCoordinatorTest {
    @Test
    fun extractionTimeoutIncludesTimeWaitingForTheWebViewMutex() = runBlocking {
        val mutex = Mutex()
        mutex.lock()
        val entered = java.util.concurrent.atomic.AtomicBoolean(false)

        val timedOut = async {
            try {
                withSourceWebViewLock(mutex, 50L) {
                    entered.set(true)
                }
                false
            } catch (_: TimeoutCancellationException) {
                true
            }
        }

        assertTrue(timedOut.await())
        assertFalse(entered.get())
        mutex.unlock()
    }

    private fun request(
        sourceId: String,
        url: String = "https://reader.example/challenge",
        refetch: Boolean = true,
        html: String? = null,
    ) = SourceBrowserRequest(
        sourceId = sourceId,
        sourceName = "fixture",
        sourceType = 0,
        url = url,
        title = "verify",
        html = html,
        userAgent = "Badcat-Test-UA",
        refetchAfterSuccess = refetch,
    )

    @Test
    fun sameSourceAndOriginBrowserVerificationSharesOneUiFlight() = runBlocking {
        val source = request("flight-${System.nanoTime()}")
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val launches = AtomicInteger()

        val owner = async {
            SourceWebViewInteractionCoordinator.awaitBrowser(source) {
                launches.incrementAndGet()
                entered.complete(Unit)
                release.await()
                SourceBrowserResult.Response(source.url, "<html>verified</html>", "session=verified; Path=/; HttpOnly")
            }
        }
        entered.await()

        val follower = async {
            SourceWebViewInteractionCoordinator.awaitBrowser(
                source.copy(url = "https://reader.example/another-path"),
            ) {
                launches.incrementAndGet()
                SourceBrowserResult.Response(source.url, "unexpected second UI")
            }
        }
        delay(50)
        assertEquals(1, launches.get())
        release.complete(Unit)

        assertTrue(owner.await() is SourceBrowserResult.Response)
        val followerResult = follower.await()
        assertTrue(followerResult is SourceBrowserResult.Refetch)
        assertEquals("session=verified; Path=/; HttpOnly", (followerResult as SourceBrowserResult.Refetch).cookieHeader)
        assertEquals(1, launches.get())
    }

    @Test
    fun cancelledBrowserOwnerAllowsWaitingCallerToRetryAsOwner() = runBlocking {
        val source = request("retry-${System.nanoTime()}")
        val entered = CompletableDeferred<Unit>()
        val launches = AtomicInteger()

        val owner = async {
            SourceWebViewInteractionCoordinator.awaitBrowser(source) {
                entered.complete(Unit)
                kotlinx.coroutines.awaitCancellation()
            }
        }
        entered.await()

        val follower = async {
            SourceWebViewInteractionCoordinator.awaitBrowser(source) {
                launches.incrementAndGet()
                SourceBrowserResult.Response(source.url, "<html>retry-owner</html>")
            }
        }
        delay(50)
        owner.cancelAndJoin()

        val result = withTimeout(2_000) { follower.await() }
        assertTrue(result is SourceBrowserResult.Response)
        assertEquals(1, launches.get())
    }

    @Test
    fun browserFlightsAreNotSharedAcrossSourcesOrWhenHtmlIsPreloaded() = runBlocking {
        val first = request("source-a-${System.nanoTime()}")
        val second = first.copy(sourceId = "source-b-${System.nanoTime()}")
        val html = first.copy(sourceId = "source-html-${System.nanoTime()}", html = "<html/>")
        val launches = AtomicInteger()

        listOf(first, second, html).forEach { request ->
            val result = SourceWebViewInteractionCoordinator.awaitBrowser(request) {
                launches.incrementAndGet()
                SourceBrowserResult.Response(request.url, "ok")
            }
            assertTrue(result is SourceBrowserResult.Response)
        }
        assertEquals(3, launches.get())
    }

    @Test
    fun interactiveUiIsSerializedAcrossBrowserAndCaptchaCallers() = runBlocking {
        val active = AtomicInteger()
        val maximum = AtomicInteger()
        val firstEntered = CompletableDeferred<Unit>()
        val releaseFirst = CompletableDeferred<Unit>()
        val secondEntered = CompletableDeferred<Unit>()

        val first = async {
            SourceWebViewInteractionCoordinator.withInteractiveUi {
                val now = active.incrementAndGet()
                maximum.updateAndGet { maxOf(it, now) }
                firstEntered.complete(Unit)
                releaseFirst.await()
                active.decrementAndGet()
            }
        }
        firstEntered.await()

        val second = async {
            SourceWebViewInteractionCoordinator.withInteractiveUi {
                val now = active.incrementAndGet()
                maximum.updateAndGet { maxOf(it, now) }
                secondEntered.complete(Unit)
                active.decrementAndGet()
            }
        }
        delay(50)
        assertEquals(1, maximum.get())
        assertTrue(!secondEntered.isCompleted)
        releaseFirst.complete(Unit)
        first.await()
        second.await()
        assertTrue(secondEntered.isCompleted)
        assertEquals(1, maximum.get())
    }
}
