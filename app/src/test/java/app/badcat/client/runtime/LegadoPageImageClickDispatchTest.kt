package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageImageClickDispatchTest {
    @Test
    fun previewAndScriptDecisionsRequireTheirActualCallbacks() {
        assertFalse(LegadoPageImageClickDispatch.dispatch(
            LegadoPageImageClickPolicy.Decision.PREVIEW, false, null, null,
        ))
        assertFalse(LegadoPageImageClickDispatch.dispatch(
            LegadoPageImageClickPolicy.Decision.DISPATCH, false, null, null,
        ))

        var previewCalls = 0
        assertTrue(LegadoPageImageClickDispatch.dispatch(
            LegadoPageImageClickPolicy.Decision.PREVIEW, false, { previewCalls++ }, null,
        ))
        assertEquals(1, previewCalls)

        var scriptCalls = 0
        assertTrue(LegadoPageImageClickDispatch.dispatch(
            LegadoPageImageClickPolicy.Decision.DISPATCH, false, null, { scriptCalls++ },
        ))
        assertEquals(1, scriptCalls)
    }

    @Test
    fun physicalTouchConsumesFirstDoubleTapButAccessibilityDoesNotReportItAsClicked() {
        assertTrue(LegadoPageImageClickDispatch.dispatch(
            LegadoPageImageClickPolicy.Decision.CONSUME, true, null, null,
        ))
        assertFalse(LegadoPageImageClickDispatch.dispatch(
            LegadoPageImageClickPolicy.Decision.CONSUME, false, null, null,
        ))
    }

    @Test
    fun ignoredDecisionNeverReportsClickOrRunsCallbacks() {
        assertFalse(LegadoPageImageClickDispatch.dispatch(
            LegadoPageImageClickPolicy.Decision.IGNORE, true,
            { error("preview must not run") }, { error("script must not run") },
        ))
    }
}
