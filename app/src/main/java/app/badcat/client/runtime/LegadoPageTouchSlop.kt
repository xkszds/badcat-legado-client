package app.badcat.client.runtime

/** Mirrors the pinned ReadView pageSlopSquare2 strict Euclidean movement gate. */
internal object LegadoPageTouchSlop {
    fun hasCrossedSlop(deltaX: Float, deltaY: Float, touchSlopPx: Int): Boolean {
        val dx = deltaX.toInt().toLong()
        val dy = deltaY.toInt().toLong()
        val slop = touchSlopPx.coerceAtLeast(0).toLong()
        return dx * dx + dy * dy > slop * slop
    }
}
