package app.badcat.engine

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicIntegerArray
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoundedOperationQueueTest {
    @Test
    fun all1572OperationsAreClaimedExactlyOnceWithAtMostSixWorkers() {
        val queue = BoundedOperationQueue(1_572)
        val workers = 6
        val counts = AtomicIntegerArray(1_572)
        val active = AtomicInteger()
        val maxActive = AtomicInteger()
        val pool = Executors.newFixedThreadPool(workers)
        try {
            val futures = (0 until workers).map {
                pool.submit {
                    while (true) {
                        val index = queue.nextIndex() ?: break
                        counts.incrementAndGet(index)
                        val now = active.incrementAndGet()
                        maxActive.updateAndGet { previous -> maxOf(previous, now) }
                        Thread.yield()
                        active.decrementAndGet()
                    }
                }
            }
            futures.forEach { it.get(10, TimeUnit.SECONDS) }
            assertEquals(1_572, (0 until counts.length()).sumOf { counts.get(it) })
            for (index in 0 until counts.length()) assertEquals(1, counts.get(index))
            assertTrue(maxActive.get() <= workers)
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun oneOperationFailureDoesNotPreventOtherWorkersFromClaimingRemainingItems() {
        val queue = BoundedOperationQueue(1_572)
        val failures = AtomicInteger()
        val processed = AtomicInteger()
        val pool = Executors.newFixedThreadPool(6)
        try {
            val futures = (0 until 6).map {
                pool.submit {
                    while (true) {
                        val index = queue.nextIndex() ?: break
                        try {
                            if (index == 17) error("simulated source failure")
                            processed.incrementAndGet()
                        } catch (_: Exception) {
                            failures.incrementAndGet()
                        }
                    }
                }
            }
            futures.forEach { it.get(10, TimeUnit.SECONDS) }
            assertEquals(1, failures.get())
            assertEquals(1_571, processed.get())
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun cancellationStopsAWorkerFromClaimingMoreOperations() {
        val queue = BoundedOperationQueue(1_572)
        val cancelled = AtomicBoolean(false)
        val firstOperationStarted = CountDownLatch(1)
        val releaseWorker = CountDownLatch(1)
        val claimed = AtomicInteger()
        val pool = Executors.newSingleThreadExecutor()
        try {
            val future = pool.submit {
                while (!cancelled.get()) {
                    val index = queue.nextIndex() ?: break
                    claimed.incrementAndGet()
                    if (index == 0) {
                        firstOperationStarted.countDown()
                        releaseWorker.await()
                    }
                }
            }
            assertTrue(firstOperationStarted.await(5, TimeUnit.SECONDS))
            cancelled.set(true)
            releaseWorker.countDown()
            future.get(5, TimeUnit.SECONDS)
            assertEquals(1, claimed.get())
        } finally {
            releaseWorker.countDown()
            pool.shutdownNow()
        }
    }

    @Test
    fun emptyQueueHasNoClaimableOperations() {
        assertEquals(null, BoundedOperationQueue(0).nextIndex())
    }
}
