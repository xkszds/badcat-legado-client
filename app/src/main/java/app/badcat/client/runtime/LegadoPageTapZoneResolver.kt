package app.badcat.client.runtime

internal enum class LegadoPageTapZone {
    TOP_LEFT, TOP_CENTER, TOP_RIGHT,
    MIDDLE_LEFT, MIDDLE_CENTER, MIDDLE_RIGHT,
    BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT,
}

/** Resolves the same configurable 3×3 tap grid used by the pinned Legado reader. */
internal object LegadoPageTapZoneResolver {
    fun zoneAt(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        edgeInsetPx: Float,
    ): LegadoPageTapZone? {
        if (!x.isFinite() || !y.isFinite() || !width.isFinite() || !height.isFinite() ||
            width <= 0f || height <= 0f || x < 0f || y < 0f || x >= width || y >= height
        ) return null
        val leftEdge = edgeInsetPx.coerceAtLeast(0f)
        val rightEdge = (width - edgeInsetPx.coerceAtLeast(0f)).coerceAtLeast(0f)
        val column = when {
            x < width / 3f -> {
                if (x < leftEdge) return null
                0
            }
            x < width * 2f / 3f -> 1
            else -> {
                if (x >= rightEdge) return null
                2
            }
        }
        val row = when {
            y < height / 3f -> 0
            y < height * 2f / 3f -> 1
            else -> 2
        }
        return when (row * 3 + column) {
            0 -> LegadoPageTapZone.TOP_LEFT
            1 -> LegadoPageTapZone.TOP_CENTER
            2 -> LegadoPageTapZone.TOP_RIGHT
            3 -> LegadoPageTapZone.MIDDLE_LEFT
            4 -> LegadoPageTapZone.MIDDLE_CENTER
            5 -> LegadoPageTapZone.MIDDLE_RIGHT
            6 -> LegadoPageTapZone.BOTTOM_LEFT
            7 -> LegadoPageTapZone.BOTTOM_CENTER
            else -> LegadoPageTapZone.BOTTOM_RIGHT
        }
    }
}
