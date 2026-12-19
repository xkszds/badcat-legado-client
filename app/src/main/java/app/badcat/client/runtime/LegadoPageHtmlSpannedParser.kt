package app.badcat.client.runtime

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.Paint
import android.text.Editable
import android.text.Html
import android.text.Spanned
import android.text.style.ImageSpan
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

    data class Parsed(val spanned: Spanned, val sourceLayoutMap: LegadoPageSourceLayoutMap?)

    fun parseWithSourceMap(html: String, density: Float, imageSizes: Map<String, LegadoPageImageSize> = emptyMap(), visibleWidthPx: Int = 1): Parsed {
        val spanned = parse(html, density, imageSizes, visibleWidthPx)
        return Parsed(spanned, createSourceLayoutMap(html, spanned))
    }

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


    private fun createSourceLayoutMap(html: String, spanned: Spanned): LegadoPageSourceLayoutMap? {
        return runCatching {
            val builder = LegadoPageSourceLayoutMap.Builder(html.length)
            val imageSpans = spanned.getSpans(0, spanned.length, ImageSpan::class.java).filter { it.source != null }.sortedBy { spanned.getSpanStart(it) }
            val ruleSpans = spanned.getSpans(0, spanned.length, HorizontalRuleSpan::class.java).sortedBy { spanned.getSpanStart(it) }
            val consumedImages = HashSet<ImageSpan>()
            val consumedRules = HashSet<HorizontalRuleSpan>()
            var sourceCursor = 0
            var layoutCursor = 0
            var buttonDepth = 0
            var buttonActionStarted = false
            val plain = spanned.toString()
            fun appendOutputGap(target: Int) {
                require(target >= layoutCursor && target <= plain.length)
                if (target > layoutCursor) {
                    require(plain.substring(layoutCursor, target).all { it == '\n' })
                    builder.appendSynthetic(target - layoutCursor)
                    layoutCursor = target
                }
            }
            fun appendTextRange(start: Int, end: Int): Boolean {
                if (start >= end) return true
                if (buttonActionStarted) {
                    builder.skipSource(end - start)
                    return true
                }
                val marker = if (buttonDepth > 0) html.indexOf(BUTTON_SPLIT, start).takeIf { it in start until end } else null
                val visibleEnd = marker ?: end
                if (visibleEnd > start && !appendTextUnits(html, start, visibleEnd, builder, plain, { layoutCursor }, { layoutCursor = it })) return false
                if (marker != null) {
                    builder.skipSource(end - marker)
                    buttonActionStarted = true
                }
                return true
            }
            while (sourceCursor < html.length) {
                if (html[sourceCursor] == '<') {
                    val tagEnd = findTagEnd(html, sourceCursor)
                    if (tagEnd == null) {
                        if (!appendTextRange(sourceCursor, sourceCursor + 1)) return null
                        sourceCursor++
                        continue
                    }
                    val tag = html.substring(sourceCursor, tagEnd)
                    val name = tagName(tag)
                    if (name.isEmpty() && !tag.startsWith("<!--") && !tag.startsWith("<!")) {
                        if (!appendTextRange(sourceCursor, sourceCursor + 1)) return null
                        sourceCursor++
                        continue
                    }
                    if (name.equals("button", true)) {
                        if (tag.startsWith("</")) {
                            buttonDepth = (buttonDepth - 1).coerceAtLeast(0)
                            if (buttonDepth == 0) buttonActionStarted = false
                        } else if (!tag.endsWith("/>")) buttonDepth++
                    }
                    when {
                        name.equals("img", true) && !tag.startsWith("</") -> {
                            val source = attribute(tag, "src")?.let(::decodeEntities)
                            val span = imageSpans.firstOrNull { it !in consumedImages && it.source == source }
                            if (span == null) builder.skipSource(tagEnd - sourceCursor)
                            else {
                                val spanStart = spanned.getSpanStart(span).coerceAtLeast(0)
                                val spanEnd = spanned.getSpanEnd(span).coerceAtLeast(spanStart + 1).coerceAtMost(spanned.length)
                                require(spanStart >= layoutCursor && spanEnd > spanStart)
                                appendOutputGap(spanStart)
                                builder.appendReplacement(tagEnd - sourceCursor, spanEnd - spanStart)
                                layoutCursor = spanEnd
                                consumedImages += span
                            }
                        }
                        name.equals("hr", true) && !tag.startsWith("</") -> {
                            val span = ruleSpans.firstOrNull { it !in consumedRules }
                            if (span == null) builder.skipSource(tagEnd - sourceCursor)
                            else {
                                val spanStart = spanned.getSpanStart(span).coerceAtLeast(0)
                                val spanEnd = spanned.getSpanEnd(span).coerceAtLeast(spanStart + 1).coerceAtMost(spanned.length)
                                require(spanStart >= layoutCursor && spanEnd > spanStart)
                                appendOutputGap(spanStart)
                                builder.appendReplacement(tagEnd - sourceCursor, 1)
                                layoutCursor = spanStart + 1
                                if (spanEnd > layoutCursor) {
                                    builder.appendSynthetic(spanEnd - layoutCursor)
                                    layoutCursor = spanEnd
                                }
                                consumedRules += span
                            }
                        }
                        else -> builder.skipSource(tagEnd - sourceCursor)
                    }
                    sourceCursor = tagEnd
                    continue
                }
                val nextTag = html.indexOf('<', sourceCursor).let { if (it < 0) html.length else it }
                if (!appendTextRange(sourceCursor, nextTag)) return null
                sourceCursor = nextTag
            }
            require(consumedImages.size == imageSpans.size && consumedRules.size == ruleSpans.size)
            appendOutputGap(plain.length)
            builder.build().also { require(it.layoutLengthUtf16 == spanned.length) }
        }.getOrNull()
    }

    private fun appendTextUnits(sourceHtml: String, start: Int, end: Int, builder: LegadoPageSourceLayoutMap.Builder, output: String, getLayoutCursor: () -> Int, setLayoutCursor: (Int) -> Unit): Boolean {
        var index = start
        while (index < end) {
            val sourceStart = index
            val rawLength: Int
            val decoded: String
            var replacement = false
            if (sourceHtml[index] == '&') {
                val semicolon = sourceHtml.indexOf(';', index + 1)
                if (semicolon in (index + 2)..(index + 64) && semicolon < end) {
                    val entity = sourceHtml.substring(index, semicolon + 1)
                    val value = decodeEntities(entity)
                    if (value != entity) {
                        rawLength = entity.length
                        decoded = value
                        replacement = true
                    } else {
                        rawLength = Character.charCount(Character.codePointAt(sourceHtml, index))
                        decoded = sourceHtml.substring(index, index + rawLength)
                    }
                } else {
                    rawLength = Character.charCount(Character.codePointAt(sourceHtml, index))
                    decoded = sourceHtml.substring(index, index + rawLength)
                }
            } else if (sourceHtml[index] == '\r') {
                rawLength = if (index + 1 < end && sourceHtml[index + 1] == '\n') 2 else 1
                decoded = " "
                replacement = true
            } else if (sourceHtml[index] == '\n') {
                rawLength = 1
                decoded = " "
                replacement = true
            } else {
                rawLength = Character.charCount(Character.codePointAt(sourceHtml, index))
                decoded = sourceHtml.substring(index, index + rawLength)
            }
            val cursor = getLayoutCursor()
            val collapsible = decoded.length == 1 && (decoded[0] == ' ' || decoded[0] == '\n')
            val previousIsWhitespace = cursor == 0 || output[cursor - 1] == ' ' || output[cursor - 1] == '\n'
            val generatedBreakAhead = cursor < output.length && output[cursor] == '\n'
            if (collapsible && (previousIsWhitespace || generatedBreakAhead)) {
                builder.skipSource(rawLength)
                index += rawLength
                continue
            }
            val found = output.indexOf(decoded, cursor)
            if (found < 0) {
                if (collapsible) {
                    builder.skipSource(rawLength)
                    index += rawLength
                    continue
                }
                return false
            }
            if (found > cursor) {
                if (!output.substring(cursor, found).all { it == '\n' }) return false
                builder.appendSynthetic(found - cursor)
                setLayoutCursor(found)
            }
            val raw = sourceHtml.substring(sourceStart, sourceStart + rawLength)
            if (!replacement && raw == decoded && rawLength == decoded.length) builder.appendSource(rawLength)
            else builder.appendReplacement(rawLength, decoded.length)
            setLayoutCursor(found + decoded.length)
            index += rawLength
        }
        return true
    }

    private fun findTagEnd(value: String, start: Int): Int? {
        if (value.startsWith("<!--", start)) {
            val close = value.indexOf("-->", start + 4)
            return if (close < 0) null else close + 3
        }
        var quote: Char? = null
        for (index in start + 1 until value.length) {
            val char = value[index]
            if (quote != null) {
                if (char == quote) quote = null
            } else when (char) {
                '\'', '"' -> quote = char
                '>' -> return index + 1
            }
        }
        return null
    }

    private fun tagName(tag: String): String {
        var index = 1
        while (index < tag.length && tag[index].isWhitespace()) index++
        if (index < tag.length && tag[index] == '/') index++
        while (index < tag.length && tag[index].isWhitespace()) index++
        val start = index
        while (index < tag.length && (tag[index].isLetterOrDigit() || tag[index] == '-' || tag[index] == ':')) index++
        return tag.substring(start, index)
    }

    private fun attribute(tag: String, name: String): String? {
        if (!name.equals("src", true)) return null
        val match = Regex("""(?is)\bsrc\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""").find(tag) ?: return null
        return match.groups[1]?.value ?: match.groups[2]?.value ?: match.groups[3]?.value
    }

    private fun decodeEntities(value: String): String {
        val pattern = Regex("""&(?:#(?:x[0-9a-fA-F]+|[0-9]+)|[A-Za-z][A-Za-z0-9]+);""")
        return pattern.replace(value) { Html.fromHtml(it.value, Html.FROM_HTML_MODE_COMPACT).toString() }
    }

    private fun dp(value: Int, density: Float): Int = (value * density).roundToInt()
}
