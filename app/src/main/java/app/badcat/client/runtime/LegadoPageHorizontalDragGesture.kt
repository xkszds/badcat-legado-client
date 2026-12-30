package app.badcat.client.runtime

/** Horizontal-page direction mapping; shared Euclidean slop lives in LegadoPageTouchSlop. */
internal object LegadoPageHorizontalDragGesture {
    /** Positive movement selects PREV (-1); zero/negative movement selects NEXT (+1). */
    fun direction(deltaX: Float): Int = if (deltaX > 0f) -1 else 1
}
