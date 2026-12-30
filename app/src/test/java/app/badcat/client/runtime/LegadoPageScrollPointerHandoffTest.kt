package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageScrollPointerHandoffTest {
    @Test
    fun selectsLastRemainingPointerForEveryLiftedIndex() {
        assertEquals(1, LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(3, 2))
        assertEquals(2, LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(3, 1))
        assertEquals(2, LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(3, 0))
        assertEquals(0, LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(2, 1))
        assertEquals(1, LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(2, 0))
    }

    @Test
    fun rejectsPointerUpEventsWithoutAValidRemainingPointer() {
        assertNull(LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(1, 0))
        assertNull(LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(3, -1))
        assertNull(LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(3, 3))
    }
}
