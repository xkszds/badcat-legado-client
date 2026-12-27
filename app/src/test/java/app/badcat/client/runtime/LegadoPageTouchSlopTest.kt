package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageTouchSlopTest {
    @Test
    fun usesStrictEuclideanTouchSlopBoundaryForHorizontalVerticalAndDiagonalMoves() {
        assertFalse(LegadoPageTouchSlop.hasCrossedSlop(6f, 8f, 10))
        assertFalse(LegadoPageTouchSlop.hasCrossedSlop(5f, 5f, 10))
        assertTrue(LegadoPageTouchSlop.hasCrossedSlop(7f, 8f, 10))
        assertTrue(LegadoPageTouchSlop.hasCrossedSlop(0f, 11f, 10))
        assertTrue(LegadoPageTouchSlop.hasCrossedSlop(11f, 0f, 10))
        assertTrue(LegadoPageTouchSlop.hasCrossedSlop(-11f, 0f, 10))
    }

    @Test
    fun truncatesFloatDeltasToIntBeforeComparingSquaredDistance() {
        assertFalse(LegadoPageTouchSlop.hasCrossedSlop(10.99f, 0f, 10))
        assertTrue(LegadoPageTouchSlop.hasCrossedSlop(11f, 0f, 10))
    }
}
