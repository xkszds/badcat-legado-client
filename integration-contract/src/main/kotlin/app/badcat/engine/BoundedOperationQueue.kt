package app.badcat.engine

import java.util.concurrent.atomic.AtomicInteger

/**
 * Thread-safe, non-blocking index allocator for a fixed number of worker loops.
 * The caller owns worker count and cancellation; this queue never creates tasks.
 */
class BoundedOperationQueue(operationCount: Int) {
    private val size = operationCount.also { require(it >= 0) }
    private val next = AtomicInteger(0)

    /** Returns each index in [0, operationCount) at most once, then null. */
    fun nextIndex(): Int? {
        val index = next.getAndIncrement()
        return index.takeIf { it < size }
    }
}
