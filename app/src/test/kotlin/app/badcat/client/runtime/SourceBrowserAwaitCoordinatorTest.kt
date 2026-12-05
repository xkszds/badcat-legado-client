package app.badcat.client.runtime

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SourceBrowserAwaitCoordinatorTest {
    @Test
    fun verificationFlightKeyMatchesSourceTypeAndNormalizedRequestOrigin() {
        val first = SourceBrowserAwaitCoordinator.flightKey(
            "source-A", 0, "https://reader.example.test/a",
        )
        val sameOriginAndType = SourceBrowserAwaitCoordinator.flightKey(
            "source-A", 0, "https://reader.example.test:443/other",
        )
        val withUrlOptions = SourceBrowserAwaitCoordinator.flightKey(
            "source-A", 0, """https://reader.example.test/challenge,{"method":"GET"}""",
        )
        val otherSource = SourceBrowserAwaitCoordinator.flightKey(
            "source-B", 0, "https://reader.example.test/a",
        )
        val otherType = SourceBrowserAwaitCoordinator.flightKey(
            "source-A", 1, "https://reader.example.test/a",
        )
        val otherHost = SourceBrowserAwaitCoordinator.flightKey(
            "source-A", 0, "https://cdn.example.test/a",
        )

        assertNotNull(first)
        assertEquals(first, sameOriginAndType)
        assertEquals(first, withUrlOptions)
        assertFalse(first == otherSource)
        assertFalse(first == otherType)
        assertFalse(first == otherHost)
        assertNull(SourceBrowserAwaitCoordinator.flightKey("source-A", 0, "javascript:alert(1)"))
        assertNull(SourceBrowserAwaitCoordinator.flightKey("source-A", 0, "https://user:pass@example.test/a"))
    }

    @Test
    fun sameOriginRefetchRequestsShareOneBrowserUiAndFollowersRefetch() = runBlocking {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var launches = 0
        val owner = async {
            SourceBrowserAwaitCoordinator.await(
                "source-flight-test", 0, "https://flight.example.test/challenge/one",
                refetchAfterSuccess = true, html = null,
            ) {
                launches++
                entered.complete(Unit)
                release.await()
                "browser-result"
            }
        }
        entered.await()
        val followerStarted = CompletableDeferred<Unit>()
        val follower = async {
            followerStarted.complete(Unit)
            SourceBrowserAwaitCoordinator.await(
                "source-flight-test", 0, "https://flight.example.test/challenge/two",
                refetchAfterSuccess = true, html = null,
            ) {
                launches++
                "unexpected-second-browser"
            }
        }
        followerStarted.await()
        yield()
        release.complete(Unit)

        assertEquals("browser-result", owner.await())
        assertNull(follower.await())
        assertEquals(1, launches)
    }

    @Test
    fun sameOriginFollowerReceivesOrdinaryOwnerFailureWithoutOpeningAnotherBrowser() = runBlocking {
        supervisorScope {
            val entered = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            var launches = 0
            val owner = async {
                SourceBrowserAwaitCoordinator.await(
                    "source-flight-failure", 0, "https://flight.example.test/challenge/one",
                    refetchAfterSuccess = true, html = null,
                ) {
                    launches++
                    entered.complete(Unit)
                    release.await()
                    error("browser result failed")
                }
            }
            entered.await()
            val followerStarted = CompletableDeferred<Unit>()
            val follower = async {
                followerStarted.complete(Unit)
                SourceBrowserAwaitCoordinator.await(
                    "source-flight-failure", 0, "https://flight.example.test/challenge/two",
                    refetchAfterSuccess = true, html = null,
                ) {
                    launches++
                    "unexpected-second-browser"
                }
            }
            followerStarted.await()
            yield()
            release.complete(Unit)

            assertFailsWith<IllegalStateException> { owner.await() }
            assertFailsWith<IllegalStateException> { follower.await() }
            assertEquals(1, launches)
        }
    }

    @Test
    fun sameOriginFollowerRetriesWhenOwnerIsCancelled() = runBlocking {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var launches = 0
        val owner = async {
            SourceBrowserAwaitCoordinator.await(
                "source-flight-cancel", 0, "https://flight.example.test/challenge/one",
                refetchAfterSuccess = true, html = null,
            ) {
                launches++
                entered.complete(Unit)
                release.await()
                throw CancellationException("browser await cancelled")
            }
        }
        entered.await()
        val followerStarted = CompletableDeferred<Unit>()
        val follower = async {
            followerStarted.complete(Unit)
            SourceBrowserAwaitCoordinator.await(
                "source-flight-cancel", 0, "https://flight.example.test/challenge/two",
                refetchAfterSuccess = true, html = null,
            ) {
                launches++
                "retry-browser-result"
            }
        }
        followerStarted.await()
        yield()
        release.complete(Unit)

        assertFailsWith<CancellationException> { owner.await() }
        assertEquals("retry-browser-result", follower.await())
        assertEquals(2, launches)
    }

    @Test
    fun independentBrowserFlowsAreSerializedAndExplicitNonRefetchDoesNotCoalesce() = runBlocking {
        val firstEntered = CompletableDeferred<Unit>()
        val releaseFirst = CompletableDeferred<Unit>()
        val secondEntered = CompletableDeferred<Unit>()
        var active = 0
        var maxActive = 0
        var launches = 0
        val first = async {
            SourceBrowserAwaitCoordinator.await(
                "source-serial-test", 0, "https://first.example.test/challenge",
                refetchAfterSuccess = false, html = null,
            ) {
                launches++
                active++
                maxActive = maxOf(maxActive, active)
                firstEntered.complete(Unit)
                releaseFirst.await()
                active--
                "first"
            }
        }
        firstEntered.await()
        val secondStarted = CompletableDeferred<Unit>()
        val second = async {
            secondStarted.complete(Unit)
            SourceBrowserAwaitCoordinator.await(
                "source-serial-test", 0, "https://second.example.test/challenge",
                refetchAfterSuccess = false, html = null,
            ) {
                launches++
                active++
                maxActive = maxOf(maxActive, active)
                secondEntered.complete(Unit)
                active--
                "second"
            }
        }
        secondStarted.await()
        yield()
        assertFalse(secondEntered.isCompleted)
        releaseFirst.complete(Unit)

        assertEquals("first", first.await())
        secondEntered.await()
        assertEquals("second", second.await())
        assertEquals(2, launches)
        assertEquals(1, maxActive)
    }
}
