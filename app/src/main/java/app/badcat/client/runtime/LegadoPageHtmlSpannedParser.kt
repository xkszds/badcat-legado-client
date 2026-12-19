package app.badcat.client.runtime

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.Paint
import android.text.Editable
import android.text.Html
import android.text.Spanned
import android.text.style.ReplacementSpan
import org.xml.sax.XMLReader
import kotlin.math.roundToInt

/**
 * Parses the pinned <usehtml> custom tags without flattening Spanned offsets.
 * ReplacementSpan metadata is retained for the later HTML column renderer.
 */
internal object LegadoPageHtmlSpannedParser {
    const val HR_PLACE_CHAR = "—"
    const val HR_PLACE_STR = "———"
    private const val BUTTON_SPLIT = "@onclick:"

    fun parse(
        html: String,
        density: Float,
        imageSizes: Map<String, LegadoPageImageSize> = emptyMap(),
        visibleWidthPx: Int = 1,
    ): Spanned {
        require(density.isFinite() && density > 0f)
        require(visibleWidthPx > 0)
        val imageGetter = Html.ImageGetter { source ->
            val size = LegadoPageImageOptionsParser.resolveHtmlImageSize(
                source, imageSizes, visibleWidthPx,
            )
            ColorDrawable(Color.TRANSPARENT).apply {
                setBounds(
                    0, 0,
                    size?.widthPx ?: dp(1, density),
                    size?.heightPx ?: dp(1, density),
                )
            }
        }
        return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT, imageGetter, TagHandler(density))
    }

    internal class ButtonSpan(
        val name: String,
        val click: String,
        private val density: Float,
    ) : ReplacementSpan() {
        override fun getSize(
            paint: Paint, text: CharSequence?, start: Int, end: Int,
            fm: Paint.FontMetricsInt?,
        ): Int {
            val margin = dp(8, density)
            val padding = dp(8, density)
            fm?.let {
                val metrics = paint.fontMetricsInt
                it.ascent = metrics.ascent - margin
                it.descent = metrics.descent + margin
            }
            val textWidth = (paint.measureText(text, start, end) + 2 * padding).toInt()
            return textWidth + 2 * margin
        }

        // The HTML column renderer paints the button from this span's metadata.
        override fun draw(
            canvas: Canvas, text: CharSequence?, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint,
        ) = Unit
    }

    internal class HorizontalRuleSpan(private val density: Float) : ReplacementSpan() {
        override fun getSize(
            paint: Paint, text: CharSequence?, start: Int, end: Int,
            fm: Paint.FontMetricsInt?,
        ): Int {
            val margin = dp(8, density)
            fm?.let {
                it.ascent = -margin
                it.descent = margin
            }
            return text?.let { paint.measureText(it, start, end).toInt() } ?: 0
        }

        // The HTML column renderer draws the rule across the measured line.
        override fun draw(
            canvas: Canvas, text: CharSequence?, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint,
        ) = Unit
    }

    private class TagHandler(private val density: Float) : Html.TagHandler {
        private val buttonStarts = ArrayList<Int>()

        override fun handleTag(
            opening: Boolean, tag: String?, output: Editable?, xmlReader: XMLReader?,
        ) {
            if (output == null || tag == null) return
            when {
                tag.equals("button", ignoreCase = true) -> {
                    if (opening) {
                        buttonStarts += output.length
                    } else if (buttonStarts.isNotEmpty()) {
                        val start = buttonStarts.removeAt(buttonStarts.lastIndex)
                        val parts = output.substring(start, output.length).split(BUTTON_SPLIT, limit = 2)
                        if (parts.size == 2) {
                            val (name, click) = parts
                            output.replace(start, output.length, name)
                            output.setSpan(
                                ButtonSpan(name, click, density), start, output.length,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                            )
                        }
                    }
                }
                tag.equals("hr", ignoreCase = true) && opening -> {
                    if (output.isNotEmpty() && output.last() != '\n') output.append('\n')
                    val start = output.length
                    output.append(HR_PLACE_CHAR)
                    output.append('\n')
                    output.setSpan(
                        HorizontalRuleSpan(density), start, output.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                }
            }
        }
    }

    private fun dp(value: Int, density: Float): Int = (value * density).roundToInt()
}
