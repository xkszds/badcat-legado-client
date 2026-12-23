package app.badcat.client.runtime

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * Chapter-scoped ReviewColumn port. All reader state and SVG bitmap generation
 * are supplied by the caller; this class owns only measured geometry, hit
 * testing and the pinned Canvas drawing contract.
 */
internal class LegadoPageReviewColumn(
    val bounds: LegadoPageReviewColumnBounds,
    private val metrics: LegadoPageReviewLayoutMetrics,
    private val isTitle: Boolean,
    private val isImage: Boolean,
    private val lineTopPx: Float,
    private val lineBasePx: Float,
    private val lineHeightPx: Float,
    /** ChapterProvider review key captured with the same count snapshot. */
    val reviewKey: String? = null,
    /** Pinned callback ID: title -1, body paragraph number minus the title offset. */
    val reviewId: Int = if (isTitle) LegadoPageReviewSnapshot.TITLE_REVIEW_ID else 0,
) : LegadoPageMeasuredColumn {
    override val startPx: Float get() = bounds.startPx
    override val endPx: Float get() = bounds.endPx
    val count: Int get() = bounds.count
    val countText: String get() = metrics.countText(count)

    fun iconSize(): LegadoPageReviewIconSize? {
        val effectiveHeight = metrics.effectiveDrawHeight(isTitle, isImage, lineHeightPx)
        return metrics.iconSize(count, bounds.widthPx, effectiveHeight)
    }

    init {
        require(reviewId >= LegadoPageReviewSnapshot.TITLE_REVIEW_ID)
        require(lineTopPx.isFinite() && lineBasePx.isFinite() && lineHeightPx.isFinite())
        require(lineHeightPx >= 0f)
    }

    /** Mirrors the pinned ReviewColumn two-axis touch contract. */
    override fun isTouch(xPx: Float, yPx: Float, relativeOffsetPx: Float): Boolean {
        if (!bounds.isTouch(xPx, lineHeightPx, isImage)) return false
        if (!isImage) return true
        if (!relativeOffsetPx.isFinite()) return false
        val touchHeight = metrics.imageTouchHeight(lineHeightPx)
        val baseline = lineBasePx - lineTopPx
        val localY = yPx - lineTopPx - relativeOffsetPx
        return touchHeight > 0f && localY.isFinite() && localY in (baseline - touchHeight)..baseline
    }

    /**
     * Draws the exact upstream SVG bitmap rectangle or its vector/text fallback.
     * [bitmap] must already be generated from this layout's captured SVG template;
     * no global cache, network, reader cursor, or mutable configuration is read.
     */
    fun draw(canvas: Canvas, bitmap: Bitmap?, reviewPaint: Paint) {
        if (count <= 0) return
        val configuredHeight = metrics.height(isTitle)
        val effectiveHeight = if (isImage) minOf(configuredHeight, lineHeightPx) else configuredHeight
        if (effectiveHeight <= 0f) return
        val baseline = lineBasePx - lineTopPx
        if (bitmap != null && !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
            val drawBounds = bounds.bitmapDrawBounds(
                bitmapWidthPx = bitmap.width,
                bitmapHeightPx = bitmap.height,
                effectiveHeightPx = effectiveHeight,
                baselinePx = baseline,
                containerHeightPx = if (isImage) null else lineHeightPx,
            )
            if (drawBounds != null) {
                val destination = RectF(
                    drawBounds.leftPx, drawBounds.topPx,
                    drawBounds.rightPx, drawBounds.bottomPx,
                )
                canvas.drawBitmap(bitmap, null, destination, null)
                return
            }
        }
        drawFallback(canvas, reviewPaint, baseline, effectiveHeight)
    }

    private fun drawFallback(canvas: Canvas, paint: Paint, baseline: Float, height: Float) {
        val path = Path().apply {
            moveTo(bounds.startPx + 1f, baseline - height * 2f / 5f)
            lineTo(bounds.startPx + height / 6f, baseline - height * 0.55f)
            lineTo(bounds.startPx + height / 6f, baseline - height * 0.8f)
            lineTo(bounds.endPx - 1f, baseline - height * 0.8f)
            lineTo(bounds.endPx - 1f, baseline)
            lineTo(bounds.startPx + height / 6f, baseline)
            lineTo(bounds.startPx + height / 6f, baseline - height / 4f)
            close()
        }
        val originalStyle = paint.style
        try {
            paint.style = Paint.Style.STROKE
            canvas.drawPath(path, paint)
            paint.style = Paint.Style.FILL
            canvas.drawText(
                countText,
                (bounds.startPx + height / 9f + bounds.endPx) / 2f,
                baseline - height * 0.23f,
                paint,
            )
        } finally {
            paint.style = originalStyle
        }
    }
}
