package app.badcat.client.runtime

/** Pure page-offset math matching Legado's variable-height TextPage scroll stack. */
internal object LegadoPageScrollGeometry {
    private fun starts(heights: List<Float>): FloatArray {
        require(heights.all { it.isFinite() && it >= 0f })
        return FloatArray(heights.size).also { result ->
            for (index in 1 until heights.size) {
                result[index] = result[index - 1] + heights[index - 1].coerceAtLeast(1f)
            }
        }
    }

    fun pageOffset(pageIndex: Int, pageHeightsPx: List<Float>): Float {
        require(pageIndex in pageHeightsPx.indices)
        return starts(pageHeightsPx)[pageIndex]
    }

    fun maxOffset(pageHeightsPx: List<Float>, viewportHeightPx: Float): Float {
        require(viewportHeightPx.isFinite() && viewportHeightPx > 0f)
        if (pageHeightsPx.isEmpty()) return 0f
        val pageStarts = starts(pageHeightsPx)
        val lastIndex = pageStarts.lastIndex
        val contentHeight = pageStarts[lastIndex] + pageHeightsPx[lastIndex].coerceAtLeast(1f)
        return (contentHeight - viewportHeightPx).coerceAtLeast(0f)
    }

    /**
     * Keep the absolute scroll anchor when the viewport is resized. The new viewport may
     * reduce the legal maximum near the chapter end, so clamp only when the old offset
     * no longer fits; never snap to the active page's start.
     */
    fun preserveOffsetForViewportResize(
        previousOffsetPx: Float,
        pageHeightsPx: List<Float>,
        newViewportHeightPx: Float,
    ): Float = clampOffset(previousOffsetPx, pageHeightsPx, newViewportHeightPx)

    fun clampOffset(offsetPx: Float, pageHeightsPx: List<Float>, viewportHeightPx: Float): Float {
        require(offsetPx.isFinite())
        return offsetPx.coerceIn(0f, maxOffset(pageHeightsPx, viewportHeightPx))
    }

    /** Scroll so a measured line's top remains at its saved viewport-relative pixel offset. */
    fun offsetForViewportAnchor(
        lineTopPx: Float,
        viewportOffsetPx: Float,
        pageHeightsPx: List<Float>,
        viewportHeightPx: Float,
        topInsetPx: Float = 0f,
    ): Float {
        require(lineTopPx.isFinite() && viewportOffsetPx.isFinite() && topInsetPx.isFinite())
        // Canvas line coordinates start inside the View's top padding; the saved
        // RecyclerView offset is relative to the outer viewport.
        return clampOffset(lineTopPx + topInsetPx - viewportOffsetPx, pageHeightsPx, viewportHeightPx)
    }

    /**
     * Anchor selection must retain any line intersecting the viewport, even when most of
     * it is clipped. The TextLine drawing/touch visibility threshold is intentionally
     * stricter and must not be reused for reading-position persistence.
     */
    fun intersectsViewport(
        lineTopPx: Float,
        lineBottomPx: Float,
        relativeOffsetPx: Float,
        viewportHeightPx: Float,
    ): Boolean {
        require(lineTopPx.isFinite() && lineBottomPx.isFinite() &&
            relativeOffsetPx.isFinite() && viewportHeightPx.isFinite())
        require(lineBottomPx >= lineTopPx && viewportHeightPx > 0f)
        val top = lineTopPx + relativeOffsetPx
        val bottom = lineBottomPx + relativeOffsetPx
        return top < viewportHeightPx && bottom > 0f
    }

    /** A measured line's top expressed in the outer viewport coordinates. */
    fun viewportOffsetForLine(
        lineTopPx: Float,
        pageStartPx: Float,
        scrollOffsetPx: Float,
        topInsetPx: Float,
    ): Float {
        require(lineTopPx.isFinite() && pageStartPx.isFinite() &&
            scrollOffsetPx.isFinite() && topInsetPx.isFinite())
        return topInsetPx + pageStartPx + lineTopPx - scrollOffsetPx
    }

    /** Active page is the last measured page whose start is not after the scroll offset. */
    fun pageIndexForOffset(offsetPx: Float, pageHeightsPx: List<Float>, viewportHeightPx: Float): Int {
        require(offsetPx.isFinite())
        require(pageHeightsPx.isNotEmpty())
        val pageStarts = starts(pageHeightsPx)
        val clamped = clampOffset(offsetPx, pageHeightsPx, viewportHeightPx)
        var low = 0
        var high = pageStarts.lastIndex
        var result = 0
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (pageStarts[middle] <= clamped) {
                result = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return result
    }

    fun visiblePages(offsetPx: Float, viewportHeightPx: Float, pageHeightsPx: List<Float>): IntRange? {
        require(offsetPx.isFinite())
        require(viewportHeightPx.isFinite() && viewportHeightPx > 0f)
        if (pageHeightsPx.isEmpty()) return null
        val pageStarts = starts(pageHeightsPx)
        val clamped = clampOffset(offsetPx, pageHeightsPx, viewportHeightPx)
        val bottom = clamped + viewportHeightPx
        val first = pageIndexForOffset(clamped, pageHeightsPx, viewportHeightPx)
        var last = first
        while (last + 1 < pageStarts.size && pageStarts[last + 1] < bottom) last++
        return first..last
    }

}
