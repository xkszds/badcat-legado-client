package app.badcat.client.runtime

import android.graphics.RectF

/**
 * Destination geometry for the pinned Legado ImageColumn.draw contract.
 *
 * Standalone image lines fill their measured line bounds. Inline images use
 * their measured width as the scale basis and retain the bitmap aspect ratio,
 * centered vertically even when they overflow the text line.
 */
internal object LegadoPageImageGeometry {
    fun destinationRect(
        leftPx: Float,
        topPx: Float,
        rightPx: Float,
        bottomPx: Float,
        bitmapWidth: Int,
        bitmapHeight: Int,
        isStandaloneLine: Boolean,
    ): RectF? {
        if (!listOf(leftPx, topPx, rightPx, bottomPx).all(Float::isFinite) ||
            rightPx <= leftPx || bottomPx <= topPx ||
            bitmapWidth <= 0 || bitmapHeight <= 0
        ) return null

        if (isStandaloneLine) return RectF(leftPx, topPx, rightPx, bottomPx)

        val imageHeight = (rightPx - leftPx) / bitmapWidth.toFloat() * bitmapHeight.toFloat()
        if (!imageHeight.isFinite() || imageHeight <= 0f) return null
        val verticalInset = (bottomPx - topPx - imageHeight) / 2f
        val result = RectF(leftPx, topPx + verticalInset, rightPx, bottomPx - verticalInset)
        return result.takeIf {
            listOf(it.left, it.top, it.right, it.bottom).all(Float::isFinite) &&
                it.right > it.left && it.bottom > it.top
        }
    }
}
