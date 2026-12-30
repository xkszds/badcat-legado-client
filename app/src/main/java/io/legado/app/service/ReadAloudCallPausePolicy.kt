package io.legado.app.service

import android.telephony.TelephonyManager

internal enum class ReadAloudCallAction { NONE, PAUSE, RESUME }

/** Mirrors the pinned BaseReadAloudService call-state policy without coupling it to Android service state. */
internal class ReadAloudCallPausePolicy {
    private var resumeWhenIdle = false

    fun onCallState(state: Int, isPlaying: Boolean): ReadAloudCallAction = when (state) {
        TelephonyManager.CALL_STATE_RINGING -> {
            if (isPlaying) {
                resumeWhenIdle = true
                ReadAloudCallAction.PAUSE
            } else ReadAloudCallAction.NONE
        }
        TelephonyManager.CALL_STATE_IDLE -> {
            if (resumeWhenIdle) {
                resumeWhenIdle = false
                ReadAloudCallAction.RESUME
            } else ReadAloudCallAction.NONE
        }
        TelephonyManager.CALL_STATE_OFFHOOK -> ReadAloudCallAction.NONE
        else -> ReadAloudCallAction.NONE
    }

    fun reset() { resumeWhenIdle = false }
}
