package app.badcat.client.runtime

import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint

/**
 * Immutable snapshot of text-paint inputs that affect shaping and highlight
 * geometry. A layout never retains a shared mutable ChapterProvider paint.
 */
internal data class LegadoPageTextPaintMetrics(
    val textSizePx: Float,
    val textScaleX: Float,
    val textSkewX: Float,
    val letterSpacing: Float,
    val density: Float,
    val ascentPx: Float,
    val descentPx: Float,
    val topPx: Float,
    val bottomPx: Float,
    val color: Int,
    val alpha: Int,
    val flags: Int,
    val typeface: Typeface?,
    val fontFeatureSettings: String?,
    val fontVariationSettings: String?,
    val wordSpacingPx: Float?,
) {
    init {
        require(listOf(textSizePx, textScaleX, textSkewX, letterSpacing, density,
            ascentPx, descentPx, topPx, bottomPx).all { it.isFinite() })
        require(textSizePx > 0f && textScaleX > 0f && density > 0f)
        require(alpha in 0..255)
        require(wordSpacingPx == null || wordSpacingPx.isFinite())
    }

    /** Rebuilds a private paint for downstream measurement/drawing. */
    fun createTextPaint(): TextPaint = TextPaint(flags).apply {
        textSize = textSizePx
        textScaleX = this@LegadoPageTextPaintMetrics.textScaleX
        textSkewX = this@LegadoPageTextPaintMetrics.textSkewX
        letterSpacing = this@LegadoPageTextPaintMetrics.letterSpacing
        density = this@LegadoPageTextPaintMetrics.density
        color = this@LegadoPageTextPaintMetrics.color
        alpha = this@LegadoPageTextPaintMetrics.alpha
        typeface = this@LegadoPageTextPaintMetrics.typeface
        fontFeatureSettings = this@LegadoPageTextPaintMetrics.fontFeatureSettings
        if (Build.VERSION.SDK_INT >= 26) {
            fontVariationSettings = this@LegadoPageTextPaintMetrics.fontVariationSettings
        }
        if (Build.VERSION.SDK_INT >= 26 && wordSpacingPx != null) wordSpacing = wordSpacingPx
    }

    companion object {
        fun capture(paint: TextPaint): LegadoPageTextPaintMetrics {
            val metrics = paint.fontMetrics
            return LegadoPageTextPaintMetrics(
                textSizePx = paint.textSize,
                textScaleX = paint.textScaleX,
                textSkewX = paint.textSkewX,
                letterSpacing = paint.letterSpacing,
                density = paint.density,
                ascentPx = metrics.ascent,
                descentPx = metrics.descent,
                topPx = metrics.top,
                bottomPx = metrics.bottom,
                color = paint.color,
                alpha = paint.alpha,
                flags = paint.flags,
                typeface = paint.typeface,
                fontFeatureSettings = paint.fontFeatureSettings,
                fontVariationSettings = if (Build.VERSION.SDK_INT >= 26) paint.fontVariationSettings else null,
                wordSpacingPx = if (Build.VERSION.SDK_INT >= 26) paint.wordSpacing else null,
            )
        }
    }
}
