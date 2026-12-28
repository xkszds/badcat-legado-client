package app.badcat.client.runtime

/** Shared, deterministic geometry for horizontal overflow in the native reader. */
internal object LegadoPageHorizontalScrollGeometry {
    fun maxOffset(contentRightPx: Float, viewportWidthPx: Float): Float {
        if (!contentRightPx.isFinite() || !viewportWidthPx.isFinite()) return 0f
        return (contentRightPx - viewportWidthPx.coerceAtLeast(0f)).coerceAtLeast(0f)
    }

    /** A leftward finger drag reveals content to the right. */
    fun offsetForDrag(startOffsetPx: Float, deltaXPx: Float, maxOffsetPx: Float): Float {
        if (!startOffsetPx.isFinite() || !deltaXPx.isFinite() || !maxOffsetPx.isFinite()) return 0f
        return (startOffsetPx - deltaXPx).coerceIn(0f, maxOffsetPx.coerceAtLeast(0f))
    }

    fun accessibilityTarget(
        currentOffsetPx: Float,
        forward: Boolean,
        viewportWidthPx: Float,
        maxOffsetPx: Float,
    ): Float {
        if (!currentOffsetPx.isFinite() || !viewportWidthPx.isFinite() || !maxOffsetPx.isFinite()) return 0f
        val distance = (viewportWidthPx * 0.8f).coerceAtLeast(1f)
        return (currentOffsetPx + if (forward) distance else -distance)
            .coerceIn(0f, maxOffsetPx.coerceAtLeast(0f))
    }
}
