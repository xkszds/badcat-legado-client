package app.badcat.engine

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoConcurrentRateLimiterBlockingTest {

    @Test
    fun blockingAdmissionWaitsForThePinnedWindowRollover() {
        var now = 1_000L
        val waits = mutableListOf<Long>()
        val limiter = LegadoConcurrentRateLimiter(
            nowMillis = { now },
            wait = { millis ->
                waits += millis
                now += millis
            },
            blockingWait = { millis ->
                waits += millis
                now += millis
            },
        )

        runBlocking { limiter.acquire("source", "1/100") }
        limiter.acquireBlocking("source", "1/100")

        assertEquals(listOf(100L), waits)
        assertEquals(1_100L, now)
    }

    @Test
    fun batchReservationAndNestedRequestsConsumeSeparateSlots() = runBlocking {
        var now = 2_000L
        val waits = mutableListOf<Long>()
        val limiter = LegadoConcurrentRateLimiter(
            nowMillis = { now },
            wait = { millis ->
                waits += millis
                now += millis
            },
            blockingWait = { millis ->
                waits += millis
                now += millis
            },
        )

        limiter.reserveBatch("source", "1/75")
        // A java.ajax request issued by the batch must still be independently admitted.
        limiter.acquire("source", "1/75")

        assertEquals(listOf(75L), waits)
        assertEquals(2_075L, now)
    }

    @Test
    fun blockingBatchReservationUsesTheSameSourceRecordAsNestedRequests() {
        var now = 3_000L
        val waits = mutableListOf<Long>()
        val limiter = LegadoConcurrentRateLimiter(
            nowMillis = { now },
            wait = { millis ->
                waits += millis
                now += millis
            },
            blockingWait = { millis ->
                waits += millis
                now += millis
            },
        )

        limiter.reserveBatchBlocking("source", "1/50")
        limiter.acquireBlocking("source", "1/50")

        assertEquals(listOf(50L), waits)
        assertEquals(3_050L, now)
    }
}
