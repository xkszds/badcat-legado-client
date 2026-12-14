package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class LegadoSourceLockTest {
    @Test
    fun tickReturnsPreviousCounterAndIncrements() {
        val key = "tick-\${System.nanoTime()}"
        assertEquals(0, LegadoSourceLock.tick(key))
        assertEquals(1, LegadoSourceLock.tick(key))
        assertEquals(2, LegadoSourceLock.tick(key))
    }

    @Test
    fun lockSerializesConcurrentActions() {
        val key = "lock-\${System.nanoTime()}"
        val executor = Executors.newFixedThreadPool(2)
        val active = AtomicInteger()
        val maximum = AtomicInteger()
        try {
            val tasks = (0 until 2).map {
                executor.submit {
                    LegadoSourceLock.lock(key, 2_000) {
                        val now = active.incrementAndGet()
                        maximum.updateAndGet { old -> maxOf(old, now) }
                        Thread.sleep(60)
                        active.decrementAndGet()
                    }
                }
            }
            tasks.forEach { it.get(3, TimeUnit.SECONDS) }
            assertEquals(1, maximum.get())
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun singleFlightCoalescesConcurrentCallsStartedInSameEpoch() {
        val key = "flight-\${System.nanoTime()}"
        val executor = Executors.newFixedThreadPool(2)
        val firstStarted = CountDownLatch(1)
        val secondStarted = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val calls = AtomicInteger()
        try {
            val first = executor.submit {
                LegadoSourceLock.singleFlight(key, 2_000) {
                    calls.incrementAndGet()
                    firstStarted.countDown()
                    releaseFirst.await(2, TimeUnit.SECONDS)
                }
            }
            assertTrue(firstStarted.await(2, TimeUnit.SECONDS))
            val second = executor.submit {
                secondStarted.countDown()
                LegadoSourceLock.singleFlight(key, 2_000) {
                    calls.incrementAndGet()
                }
            }
            assertTrue(secondStarted.await(2, TimeUnit.SECONDS))
            Thread.sleep(80)
            releaseFirst.countDown()
            first.get(3, TimeUnit.SECONDS)
            second.get(3, TimeUnit.SECONDS)
            assertEquals(1, calls.get())
        } finally {
            releaseFirst.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun timeoutMustBeWithinPinnedBounds() {
        val invalid = runCatching {
            LegadoSourceLock.lock("invalid-timeout", 300_001) {}
        }.exceptionOrNull()
        assertTrue(invalid is IllegalArgumentException)
    }
}
