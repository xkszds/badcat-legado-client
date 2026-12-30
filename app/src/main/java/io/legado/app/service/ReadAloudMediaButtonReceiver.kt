package io.legado.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.KeyEvent

/** Routes headset/media-button events only to an already-running read-aloud service. */
class ReadAloudMediaButtonReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MEDIA_BUTTON) return
        val event = mediaKeyEvent(intent) ?: return
        if (event.action != KeyEvent.ACTION_DOWN) return
        val command = when (event.keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY -> ReadAloudMediaKey.PLAY
            KeyEvent.KEYCODE_MEDIA_PAUSE -> ReadAloudMediaKey.PAUSE
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK -> ReadAloudMediaKey.TOGGLE
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> ReadAloudMediaKey.PREVIOUS
            KeyEvent.KEYCODE_MEDIA_NEXT -> ReadAloudMediaKey.NEXT
            KeyEvent.KEYCODE_MEDIA_STOP -> ReadAloudMediaKey.STOP
            else -> null
        } ?: return
        ReadAloudPlaybackService.dispatchMediaKey(command)
    }

    @Suppress("DEPRECATION")
    private fun mediaKeyEvent(intent: Intent): KeyEvent? =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
        }
}
