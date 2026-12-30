package io.legado.app.constant

import org.junit.Assert.assertEquals
import org.junit.Test

class EventBusTest {

    @Test
    fun safePostContinuesDeliveryAfterAnObserverThrows() {
        val event = "safe-post-${System.nanoTime()}"
        val received = mutableListOf<Any?>()
        val failing = EventBus.register(event) {
            throw IllegalStateException("observer failed")
        }
        val succeeding = EventBus.register(event) {
            received += it
        }
        try {
            val failures = EventBus.postSafely(event, "saved")
            assertEquals(1, failures.size)
            assertEquals("observer failed", failures.single().message)
            assertEquals(listOf("saved"), received)
        } finally {
            succeeding.close()
            failing.close()
        }
    }
}
