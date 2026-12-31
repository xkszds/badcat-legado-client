package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageHorizontalDragGestureTest {
    @Test
    fun dragStartUsesStrictEuclideanTouchSlopBoundary() {
        assertFalse(LegadoPageTouchSlop.hasCrossedSlop(6f, 8f, 10))
        assertFalse(LegadoPageTouchSlop.hasCrossedSlop(5f, 5f, 10))
        assertTrue(LegadoPageTouchSlop.hasCrossedSlop(7f, 8f, 10))
        assertTrue(LegadoPageTouchSlop.hasCrossedSlop(0f, 11f, 10))
        assertTrue(LegadoPageTouchSlop.hasCrossedSlop(11f, 0f, 10))
    }

    @Test
    fun configuredSlopAndDirectionMatchPinnedDelegate() {
        assertFalse(LegadoPageTouchSlop.hasCrossedSlop(9f, 0f, 10))
        assertTrue(LegadoPageTouchSlop.hasCrossedSlop(11f, 0f, 10))
        assertEquals(-1, LegadoPageHorizontalDragGesture.direction(0.01f))
        assertEquals(1, LegadoPageHorizontalDragGesture.direction(0f))
        assertEquals(1, LegadoPageHorizontalDragGesture.direction(-0.01f))
    }
}
