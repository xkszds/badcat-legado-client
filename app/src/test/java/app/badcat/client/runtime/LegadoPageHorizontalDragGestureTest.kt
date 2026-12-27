package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageHorizontalDragGestureTest {
    @Test
    fun dragStartUsesStrictEuclideanTouchSlopBoundary() {
        assertFalse(LegadoPageHorizontalDragGesture.hasCrossedSlop(6f, 8f, 10))
        assertFalse(LegadoPageHorizontalDragGesture.hasCrossedSlop(5f, 5f, 10))
        assertTrue(LegadoPageHorizontalDragGesture.hasCrossedSlop(7f, 8f, 10))
        assertTrue(LegadoPageHorizontalDragGesture.hasCrossedSlop(0f, 11f, 10))
        assertTrue(LegadoPageHorizontalDragGesture.hasCrossedSlop(11f, 0f, 10))
    }

    @Test
    fun configuredSlopAndDirectionMatchPinnedDelegate() {
        assertFalse(LegadoPageHorizontalDragGesture.hasCrossedSlop(9f, 0f, 10))
        assertTrue(LegadoPageHorizontalDragGesture.hasCrossedSlop(11f, 0f, 10))
        assertEquals(-1, LegadoPageHorizontalDragGesture.direction(0.01f))
        assertEquals(1, LegadoPageHorizontalDragGesture.direction(0f))
        assertEquals(1, LegadoPageHorizontalDragGesture.direction(-0.01f))
    }
}
