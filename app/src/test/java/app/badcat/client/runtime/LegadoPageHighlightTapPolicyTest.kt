package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageHighlightTapPolicyTest {
    private val target = LegadoPageHighlightTapPolicy.Target(2, 40, 52)

    @Test
    fun clickTriggerOpensOnTheFirstTap() {
        val policy = LegadoPageHighlightTapPolicy()
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.OPEN,
            policy.onTap("click", target, 100L, 20f, 30f, 300L, 24f),
        )
    }

    @Test
    fun longPressAndOffModesDoNotOpenOnTapAndClearPendingDoubleTap() {
        val policy = LegadoPageHighlightTapPolicy()
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", target, 100L, 20f, 30f, 300L, 24f),
        )
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.NOT_HANDLED,
            policy.onTap("longPress", target, 150L, 20f, 30f, 300L, 24f),
        )
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.OPEN,
            policy.onTap("click", target, 170L, 20f, 30f, 300L, 24f),
        )
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.NOT_HANDLED,
            policy.onTap("off", target, 180L, 20f, 30f, 300L, 24f),
        )
    }

    @Test
    fun doubleTapConsumesFirstTapAndOpensOnlyTheSameTargetWithinTimeAndSlop() {
        val policy = LegadoPageHighlightTapPolicy()
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", target, 100L, 20f, 30f, 300L, 24f),
        )
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.OPEN,
            policy.onTap("doubleTap", target, 250L, 24f, 33f, 300L, 24f),
        )
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", target, 500L, 20f, 30f, 300L, 24f),
        )
    }

    @Test
    fun differentTargetsExpiredTapsAndExcessMovementRestartTheDoubleTapWindow() {
        val policy = LegadoPageHighlightTapPolicy()
        val other = LegadoPageHighlightTapPolicy.Target(2, 60, 72)
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", target, 100L, 20f, 30f, 300L, 24f),
        )
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", other, 120L, 20f, 30f, 300L, 24f),
        )
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", target, 500L, 20f, 30f, 300L, 24f),
        )
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", target, 550L, 60f, 30f, 300L, 24f),
        )
    }

    @Test
    fun explicitCancellationPreventsAStaleSecondTapFromOpening() {
        val policy = LegadoPageHighlightTapPolicy()
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", target, 100L, 20f, 30f, 300L, 24f),
        )
        policy.cancel()
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", target, 150L, 20f, 30f, 300L, 24f),
        )
    }

    @Test
    fun doubleTapTreatsDifferentRuleIdsAsDifferentHighlightTargets() {
        val policy = LegadoPageHighlightTapPolicy()
        val ruleA = LegadoPageHighlightTapPolicy.Target(2, 40, 52, ruleId = 11L)
        val ruleB = LegadoPageHighlightTapPolicy.Target(2, 40, 52, ruleId = 12L)
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", ruleA, 100L, 20f, 30f, 300L, 24f),
        )
        assertEquals(
            LegadoPageHighlightTapPolicy.Decision.CONSUMED,
            policy.onTap("doubleTap", ruleB, 150L, 20f, 30f, 300L, 24f),
        )
    }

    @Test
    fun longPressUsesPinnedLinkExceptionAndNeverOpensWithoutAHighlight() {
        assertTrue(LegadoPageHighlightTapPolicy.shouldOpenOnLongPress("longPress", false, true))
        assertFalse(LegadoPageHighlightTapPolicy.shouldOpenOnLongPress("click", false, true))
        assertTrue(LegadoPageHighlightTapPolicy.shouldOpenOnLongPress("click", true, true))
        assertFalse(LegadoPageHighlightTapPolicy.shouldOpenOnLongPress("doubleTap", true, true))
        assertFalse(LegadoPageHighlightTapPolicy.shouldOpenOnLongPress("off", true, true))
        assertFalse(LegadoPageHighlightTapPolicy.shouldOpenOnLongPress("longPress", false, false))
    }
}
