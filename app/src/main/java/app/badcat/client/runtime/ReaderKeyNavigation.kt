package app.badcat.client.runtime

import android.view.KeyEvent

internal enum class ReaderKeyDirection { PREVIOUS, NEXT }

/** Mirrors Legado's configured previous/next keys and built-in reader paging keys. */
internal object ReaderKeyNavigation {
    fun directionForKey(
        keyCode: Int,
        previousKeyCodes: String?,
        nextKeyCodes: String?,
        volumeKeyEnabled: Boolean,
    ): ReaderKeyDirection? {
        if (keyCode == KeyEvent.KEYCODE_UNKNOWN) return null
        val encoded = keyCode.toString()
        if (previousKeyCodes?.split(",")?.contains(encoded) == true) return ReaderKeyDirection.PREVIOUS
        if (nextKeyCodes?.split(",")?.contains(encoded) == true) return ReaderKeyDirection.NEXT
        return when (keyCode) {
            KeyEvent.KEYCODE_PAGE_UP -> ReaderKeyDirection.PREVIOUS
            KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_SPACE -> ReaderKeyDirection.NEXT
            KeyEvent.KEYCODE_VOLUME_UP -> if (volumeKeyEnabled) ReaderKeyDirection.PREVIOUS else null
            KeyEvent.KEYCODE_VOLUME_DOWN -> if (volumeKeyEnabled) ReaderKeyDirection.NEXT else null
            else -> null
        }
    }

    fun shouldDispatch(repeatCount: Int, keyPageOnLongPress: Boolean): Boolean =
        repeatCount <= 0 || keyPageOnLongPress

    fun isVolumeKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
}
