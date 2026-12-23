package app.badcat.client.runtime

import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Keeps each reader image below half of the 8 MiB view LRU budget.
 * ARGB_8888 therefore costs at most 4 MiB per retained image.
 */
internal object LegadoPageReaderBitmapBounds {
    const val MAX_PIXELS: Long = 1024L * 1024L
    const val MAX_EDGE: Int = 4096

    data class Size(val widthPx: Int, val heightPx: Int)

    fun resolve(widthPx: Int, heightPx: Int): Size? {
        if (widthPx <= 0 || heightPx <= 0) return null
        val requestedPixels = widthPx.toLong() * heightPx.toLong()
        val scale = minOf(
            1.0,
            MAX_EDGE.toDouble() / widthPx,
            MAX_EDGE.toDouble() / heightPx,
            sqrt(MAX_PIXELS.toDouble() / requestedPixels.toDouble()),
        )
        var targetWidth = (widthPx * scale).roundToInt().coerceIn(1, MAX_EDGE)
        var targetHeight = (heightPx * scale).roundToInt().coerceIn(1, MAX_EDGE)
        while (targetWidth.toLong() * targetHeight.toLong() > MAX_PIXELS) {
            if (targetWidth >= targetHeight && targetWidth > 1) {
                targetWidth--
            } else if (targetHeight > 1) {
                targetHeight--
            } else {
                return null
            }
        }
        return Size(targetWidth, targetHeight)
    }
}
