package app.badcat.client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SourceBrowserAwaitActivityRegistryTest {
    @Test
    fun doesNotPublishAnActivityWhenItsRpcIsAlreadyCancelled() {
        val registry = SourceBrowserAwaitActivityRegistry<Any>()
        val activity = Any()

        assertFalse(registry.register("callback-1", activity) { false })
        assertEquals(null, registry.remove("callback-1"))
    }

    @Test
    fun removesPublishedActivityWhenCancellationWinsTheRegistrationRace() {
        val registry = SourceBrowserAwaitActivityRegistry<Any>()
        val activity = Any()
        var checks = 0

        assertFalse(registry.register("callback-2", activity) { ++checks == 1 })
        assertEquals(null, registry.remove("callback-2"))
    }

    @Test
    fun registersOnlyOneActivityPerCallbackAndSupportsExpectedRemoval() {
        val registry = SourceBrowserAwaitActivityRegistry<Any>()
        val activity = Any()
        val otherActivity = Any()

        assertTrue(registry.register("callback-3", activity) { true })
        assertFalse(registry.register("callback-3", otherActivity) { true })
        assertFalse(registry.remove("callback-3", otherActivity))
        assertSame(activity, registry.remove("callback-3"))
    }
}
