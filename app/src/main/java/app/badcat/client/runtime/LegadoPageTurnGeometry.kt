package app.badcat.client.runtime

import io.legado.app.constant.PageAnim

internal data class LegadoPageTurnFrameOffsets(
    val currentOffsetPx: Float,
    val targetOffsetPx: Float,
)

/** Canvas offsets matching the pinned horizontal CoverPageDelegate and SlidePageDelegate. */
internal object LegadoPageTurnGeometry {
    fun offsets(
        pageAnimMode: Int,
        direction: Int,
        dragOffsetPx: Float,
        pageWidthPx: Float,
    ): LegadoPageTurnFrameOffsets {
        require(direction == -1 || direction == 1)
        require(dragOffsetPx.isFinite())
        require(pageWidthPx.isFinite() && pageWidthPx > 0f)
        val targetStart = if (direction > 0) pageWidthPx else -pageWidthPx
        val current = if (pageAnimMode == PageAnim.coverPageAnim) 0f else dragOffsetPx
        return LegadoPageTurnFrameOffsets(current, targetStart + dragOffsetPx)
    }
}
