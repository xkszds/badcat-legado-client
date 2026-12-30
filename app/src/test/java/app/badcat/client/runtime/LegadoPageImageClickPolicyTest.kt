package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageImageClickPolicyTest {
    @Test
    fun previewModeAlwaysPreviewsAndDisabledModeNeverDispatches() {
        val preview = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.PREVIEW, preview.decide("1", true, true, 1_000L))
        assertEquals(LegadoPageImageClickPolicy.Decision.PREVIEW, preview.decide("1", true, false, 1_050L))
        val disabled = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.IGNORE, disabled.decide("3", true, true, 1_000L))
    }

    @Test
    fun compatibilityModeDebouncesRapidClicksAndAllowsFallbackPreview() {
        val policy = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decide("2", true, false, 1_000L))
        assertEquals(LegadoPageImageClickPolicy.Decision.IGNORE, policy.decide("2", true, true, 1_299L))
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decide("2", true, true, 1_300L))
    }

    @Test
    fun doubleTapModeConsumesFirstTapAndDispatchesScriptOnSecondTap() {
        val policy = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.CONSUME, policy.decide("4", true, true, 1_000L))
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decide("4", true, true, 1_200L))
        assertEquals(LegadoPageImageClickPolicy.Decision.CONSUME, policy.decide("4", true, true, 1_250L))
    }

    @Test
    fun doubleTapWithoutClickScriptFallsThroughOnSecondTap() {
        val policy = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.CONSUME, policy.decide("4", true, false, 1_000L))
        assertEquals(LegadoPageImageClickPolicy.Decision.IGNORE, policy.decide("4", true, false, 1_200L))
    }

    @Test
    fun defaultModeOnlyDispatchesClickScriptsAndDebouncesSecondTap() {
        val policy = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.IGNORE, policy.decide(null, true, false, 1_000L))
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decide(null, true, true, 1_400L))
        assertEquals(LegadoPageImageClickPolicy.Decision.IGNORE, policy.decide(null, true, true, 1_500L))
    }

    @Test
    fun nonImageTapStillAdvancesThePinnedGlobalDoubleTapWindow() {
        val policy = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.CONSUME, policy.decide("4", true, true, 1_000L))
        assertEquals(LegadoPageImageClickPolicy.Decision.IGNORE, policy.decide("4", false, false, 1_200L))
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decide("4", true, true, 1_250L))
    }

    @Test
    fun accessibilityUsesSemanticActivationForConfiguredImageModes() {
        val policy = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.PREVIEW, policy.decideAccessibility("1", false))
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decideAccessibility("2", false))
        assertEquals(LegadoPageImageClickPolicy.Decision.IGNORE, policy.decideAccessibility("3", true))
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decideAccessibility("4", true))
        assertEquals(LegadoPageImageClickPolicy.Decision.IGNORE, policy.decideAccessibility("4", false))
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decideAccessibility(null, true))
        assertEquals(LegadoPageImageClickPolicy.Decision.IGNORE, policy.decideAccessibility(null, false))
    }

    @Test
    fun accessibilityActivationDoesNotConsumeThePhysicalTouchDoubleTapWindow() {
        val policy = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decideAccessibility("4", true))
        assertEquals(
            LegadoPageImageClickPolicy.Decision.CONSUME,
            policy.decide("4", true, true, 1_000L),
        )
        assertEquals(
            LegadoPageImageClickPolicy.Decision.DISPATCH,
            policy.decide("4", true, true, 1_200L),
        )
    }

    @Test
    fun exactlyThreeHundredMillisecondsIsOutsideDebounceWindow() {
        val policy = LegadoPageImageClickPolicy()
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decide("2", true, true, 1_000L))
        assertEquals(LegadoPageImageClickPolicy.Decision.DISPATCH, policy.decide("2", true, true, 1_300L))
    }
}
