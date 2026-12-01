package app.badcat.client

/** Actions produced by the reader's left/center/right tap zones. */
internal enum class ReaderTapAction {
    SCROLL_UP,
    SCROLL_DOWN,
    PREVIOUS_CHAPTER,
    NEXT_CHAPTER,
    TOGGLE_CONTROLS,
}

/**
 * Maps a single tap to a page movement without intercepting vertical swipes.
 * Chapter navigation is offered only when the reader is already at the matching
 * document boundary and the target chapter exists.
 */
internal object ReaderTapNavigation {
    fun decide(
        x: Float,
        width: Int,
        scrollY: Int,
        maxScroll: Int,
        canGoPrevious: Boolean,
        canGoNext: Boolean,
        edgeFraction: Float = 0.25f,
        boundaryTolerancePx: Int = 24,
    ): ReaderTapAction? {
        if (width <= 0 || !x.isFinite()) return null
        val edge = (width * edgeFraction.coerceIn(0.05f, 0.45f))
        val position = scrollY.coerceAtLeast(0)
        val maximum = maxScroll.coerceAtLeast(0)
        return when {
            x <= edge -> if (position <= boundaryTolerancePx && canGoPrevious) {
                ReaderTapAction.PREVIOUS_CHAPTER
            } else {
                ReaderTapAction.SCROLL_UP
            }
            x >= width - edge -> if (maximum - position <= boundaryTolerancePx && canGoNext) {
                ReaderTapAction.NEXT_CHAPTER
            } else {
                ReaderTapAction.SCROLL_DOWN
            }
            else -> ReaderTapAction.TOGGLE_CONTROLS
        }
    }
}
