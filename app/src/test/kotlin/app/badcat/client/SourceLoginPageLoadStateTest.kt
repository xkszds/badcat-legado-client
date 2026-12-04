package app.badcat.client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SourceLoginPageLoadStateTest {
    @Test
    fun checkCannotBeStartedTwiceWhileReloadIsInFlight() {
        val state = SourceLoginPageLoadState()
        assertTrue(state.beginCheck())
        assertFalse(state.beginCheck())

        state.completeCheck()
        assertTrue(state.beginCheck())
    }

    @Test
    fun mainFrameFailurePreventsCheckFromFinishingActivity() {
        val state = SourceLoginPageLoadState()
        assertTrue(state.beginCheck())

        state.onLoadFailure("登录页面返回 HTTP 503")

        assertEquals("登录页面返回 HTTP 503", state.failureMessage)
        assertFalse(state.isChecking)
        assertFalse(state.shouldFinishCheck())
    }

    @Test
    fun navigationRetryClearsPreviousFailureAndCanBeCheckedAgain() {
        val state = SourceLoginPageLoadState()
        assertTrue(state.beginCheck())
        state.onLoadFailure("TLS failed")

        assertTrue(state.beginCheck())
        state.onNavigationStarted()

        assertEquals(null, state.failureMessage)
        assertTrue(state.shouldFinishCheck())
    }

    @Test
    fun latePageTitleCannotOverwriteMainFrameFailure() {
        val state = SourceLoginPageLoadState()
        state.onLoadFailure("登录页面返回 HTTP 503")

        assertFalse(state.canUpdatePageTitle())
        state.onNavigationStarted()
        assertTrue(state.canUpdatePageTitle())
    }

    @Test
    fun resetClearsCheckAndFailureWhenSwitchingSources() {
        val state = SourceLoginPageLoadState()
        assertTrue(state.beginCheck())
        state.onLoadFailure("network failed")

        state.reset()

        assertFalse(state.isChecking)
        assertEquals(null, state.failureMessage)
    }
}
