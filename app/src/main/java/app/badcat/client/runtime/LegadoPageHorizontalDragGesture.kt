package app.badcat.client.runtime

/** Mirrors the pinned HorizontalPageDelegate's squared-distance drag-start gate. */
internal object LegadoPageHorizontalDragGesture {
    fun hasCrossedSlop(deltaX: Float, deltaY: Float, touchSlopPx: Int): Boolean {
        val dx = deltaX.toInt().toLong()
        val dy = deltaY.toInt().toLong()
        val slop = touchSlopPx.coerceAtLeast(0).toLong()
        return dx * dx + dy * dy > slop * slop
    }

    /** Positive movement selects PREV (-1); zero/negative movement selects NEXT (+1). */
    fun direction(deltaX: Float): Int = if (deltaX > 0f) -1 else 1
}
