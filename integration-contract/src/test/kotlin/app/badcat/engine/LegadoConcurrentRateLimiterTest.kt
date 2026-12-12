package app.badcat.engine

import java.util.concurrent.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.runBlocking

class LegadoConcurrentRateLimiterTest {
    @Test
    fun appliesQuotaPerSourceAndResetsAfterTheWindow() = runBlocking {
        LegadoConcurrentRateLimiter.clearForTests()
        var now = 1_000L
        val waits = mutableListOf<Long>()
        val limiter = LegadoConcurrentRateLimiter(
            nowMillis = { now },
            wait = { duration ->
                waits += duration
                now += duration
            },
        )

        limiter.acquire("source-a", "1/100")
        limiter.acquire("source-b", "1/100")
        limiter.acquire("source-a", "1/100")

        assertEquals(listOf(100L), waits)
    }

    @Test
    fun twoRequestsAreAllowedBeforeTheConfiguredWindowWaits() = runBlocking {
        LegadoConcurrentRateLimiter.clearForTests()
        var now = 5_000L
        val waits = mutableListOf<Long>()
        val limiter = LegadoConcurrentRateLimiter(
            nowMillis = { now },
            wait = { duration ->
                waits += duration
                now += duration
            },
        )

        repeat(2) { limiter.acquire("source", "2/250") }
        assertEquals(emptyList(), waits)
        limiter.acquire("source", "2/250")
        assertEquals(listOf(250L), waits)
    }

    @Test
    fun updateConcurrentRatePreservesExistingWindowAndFrequency() = runBlocking {
        LegadoConcurrentRateLimiter.clearForTests()
        var now = 8_000L
        val waits = mutableListOf<Long>()
        val limiter = LegadoConcurrentRateLimiter(
            nowMillis = { now },
            wait = { duration ->
                waits += duration
                now += duration
            },
        )

        limiter.acquire("source", "1/100")
        LegadoConcurrentRateLimiter.updateConcurrentRate("source", "2/200")
        limiter.acquire("source", "2/200")
        assertEquals(emptyList(), waits)
        limiter.acquire("source", "2/200")
        assertEquals(listOf(200L), waits)
    }

    @Test
    fun cancellationWhileWaitingPropagatesToCaller() {
        LegadoConcurrentRateLimiter.clearForTests()
        val limiter = LegadoConcurrentRateLimiter(
            nowMillis = { 10_000L },
            wait = { throw CancellationException("cancelled") },
        )
        runBlocking {
            limiter.acquire("source", "1/100")
            assertFailsWith<CancellationException> {
                limiter.acquire("source", "1/100")
            }
        }
    }

    @Test
    fun zeroAndMissingRatesDoNotCreateWaits() = runBlocking {
        LegadoConcurrentRateLimiter.clearForTests()
        var now = 12_000L
        val waits = mutableListOf<Long>()
        val limiter = LegadoConcurrentRateLimiter(
            nowMillis = { now },
            wait = { duration ->
                waits += duration
                now += duration
            },
        )
        limiter.acquire("source-a", null)
        limiter.acquire("source-a", "")
        limiter.acquire("source-a", "0")
        assertEquals(emptyList(), waits)
    }
}
