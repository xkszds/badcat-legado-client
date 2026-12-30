package app.badcat.client.runtime

/**
 * Mirrors ScrollPageDelegate's use of the last remaining pointer after ACTION_POINTER_UP.
 * MotionEvent.pointerCount still includes the lifted pointer for the POINTER_UP event itself.
 */
internal object LegadoPageScrollPointerHandoff {
    fun lastRemainingPointerIndex(pointerCount: Int, liftedIndex: Int): Int? {
        if (pointerCount < 2 || liftedIndex !in 0 until pointerCount) return null
        return if (liftedIndex == pointerCount - 1) pointerCount - 2 else pointerCount - 1
    }
}
