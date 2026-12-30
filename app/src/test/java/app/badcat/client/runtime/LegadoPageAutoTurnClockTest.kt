package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageAutoTurnClockTest {
    @Test fun pagedRevealAdvancesAtConfiguredPageDurationAndClampsAtViewportEnd() {
        assertEquals(50f, LegadoPageAutoTurnClock.advanceProgress(0f, 1000f, 500L, 10), 0.001f)
        assertEquals(1000f, LegadoPageAutoTurnClock.advanceProgress(950f, 1000f, 1000L, 10), 0.001f)
    }
    @Test fun continuousScrollUsesViewportPerConfiguredDuration() {
        assertEquals(50f, LegadoPageAutoTurnClock.scrollDistance(1000f, 500L, 10), 0.001f)
        assertEquals(0f, LegadoPageAutoTurnClock.scrollDistance(1000f, 0L, 10), 0.001f)
    }
    @Test fun invalidSpeedUsesMinimumOneSecondAndInvalidViewportDoesNotAdvance() {
        assertEquals(100f, LegadoPageAutoTurnClock.advanceProgress(0f, 100f, 1000L, 0), 0.001f)
        assertEquals(0f, LegadoPageAutoTurnClock.scrollDistance(0f, 1000L, 10), 0.001f)
    }
}
