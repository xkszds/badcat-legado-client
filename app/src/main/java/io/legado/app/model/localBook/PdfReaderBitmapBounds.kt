package io.legado.app.model.localBook

import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Bounds reader-owned PDF page bitmaps to the native reader's 8 MiB image LRU.
 * ARGB_8888 uses four bytes per pixel, so a 2 Mi-pixel ceiling fits one entry.
 */
internal object PdfReaderBitmapBounds {
    const val MAX_PIXELS: Long = 2L * 1024L * 1024L
    const val MAX_EDGE: Int = 8192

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

        // Rounding both dimensions can exceed the pixel ceiling by a few pixels.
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
