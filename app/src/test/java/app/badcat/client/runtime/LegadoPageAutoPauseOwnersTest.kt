package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageAutoPauseOwnersTest {
    @Test fun nestedDialogOwnersRemainPausedUntilTheLastDialogDismisses() {
        val owners = LegadoPageAutoPauseOwners()
        val parent = Any()
        val child = Any()
        assertTrue(owners.acquire(parent))
        assertTrue(owners.acquire(child))
        assertTrue(owners.isPaused)
        assertTrue(owners.release(parent))
        assertTrue(owners.isPaused)
        assertTrue(owners.release(child))
        assertFalse(owners.isPaused)
    }

    @Test fun touchAndLifecycleOwnersDoNotReleaseDialogPause() {
        val owners = LegadoPageAutoPauseOwners()
        val dialog = Any()
        val touch = Any()
        val lifecycle = Any()
        owners.acquire(dialog)
        owners.acquire(touch)
        owners.acquire(lifecycle)
        owners.release(touch)
        owners.release(lifecycle)
        assertTrue(owners.isPaused)
        owners.release(dialog)
        assertFalse(owners.isPaused)
    }

    @Test fun ownersUseIdentityAndReleaseIsIdempotent() {
        data class Owner(val id: Int)
        val owners = LegadoPageAutoPauseOwners()
        val first = Owner(1)
        val equalButDistinct = Owner(1)
        assertTrue(owners.acquire(first))
        assertTrue(owners.acquire(equalButDistinct))
        assertTrue(owners.release(first))
        assertTrue(owners.isPaused)
        assertFalse(owners.release(first))
        assertTrue(owners.release(equalButDistinct))
        assertFalse(owners.isPaused)
    }
}
