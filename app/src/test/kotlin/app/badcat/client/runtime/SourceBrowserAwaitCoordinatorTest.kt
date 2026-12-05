package app.badcat.client.runtime

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SourceBrowserAwaitCoordinatorTest {
    @Test
    fun verificationFlightKeyMatchesSameOriginAndSourceButNotDifferentOrigin() {
        val first = SourceBrowserAwaitCoordinator.flightKey("source-A", "https://reader.example.test/a")
        val sameOrigin = SourceBrowserAwaitCoordinator.flightKey("source-A", "https://reader.example.test:443/other")
        val otherSource = SourceBrowserAwaitCoordinator.flightKey("source-B", "https://reader.example.test/a")
        val otherHost = SourceBrowserAwaitCoordinator.flightKey("source-A", "https://cdn.example.test/a")

        assertNotNull(first)
        assertEquals(first, sameOrigin)
        assertEquals(false, first == otherSource)
        assertEquals(false, first == otherHost)
        assertNull(SourceBrowserAwaitCoordinator.flightKey("source-A", "javascript:alert(1)"))
    }

    @Test
    fun sameOriginRefetchRequestsShareOneBrowserUiAndFollowersRefetch() = runBlocking {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var launches = 0
        val owner = async {
            SourceBrowserAwaitCoordinator.await(
                "source-flight-test",
                "https://flight.example.test/challenge/one",
                refetchAfterSuccess = true,
                html = null,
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
                "source-flight-test",
                "https://flight.example.test/challenge/two",
                refetchAfterSuccess = true,
                html = null,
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
}
