package app.badcat.client

import android.telephony.TelephonyManager
import io.legado.app.service.ReadAloudCallAction
import io.legado.app.service.ReadAloudCallPausePolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadAloudCallPausePolicyTest {
    @Test
    fun ringingPausesAndIdleResumesOnlyWhenPlaybackWasActive() {
        val policy = ReadAloudCallPausePolicy()
        assertEquals(ReadAloudCallAction.PAUSE, policy.onCallState(TelephonyManager.CALL_STATE_RINGING, true))
        assertEquals(ReadAloudCallAction.NONE, policy.onCallState(TelephonyManager.CALL_STATE_OFFHOOK, false))
        assertEquals(ReadAloudCallAction.RESUME, policy.onCallState(TelephonyManager.CALL_STATE_IDLE, false))
        assertEquals(ReadAloudCallAction.NONE, policy.onCallState(TelephonyManager.CALL_STATE_IDLE, false))
    }

    @Test
    fun alreadyPausedPlaybackDoesNotAutoResumeAfterCall() {
        val policy = ReadAloudCallPausePolicy()
        assertEquals(ReadAloudCallAction.NONE, policy.onCallState(TelephonyManager.CALL_STATE_RINGING, false))
        assertEquals(ReadAloudCallAction.NONE, policy.onCallState(TelephonyManager.CALL_STATE_IDLE, false))
    }

    @Test
    fun resetClearsPendingResume() {
        val policy = ReadAloudCallPausePolicy()
        policy.onCallState(TelephonyManager.CALL_STATE_RINGING, true)
        policy.reset()
        assertEquals(ReadAloudCallAction.NONE, policy.onCallState(TelephonyManager.CALL_STATE_IDLE, false))
    }
}
