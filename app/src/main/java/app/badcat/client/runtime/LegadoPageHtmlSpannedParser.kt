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
        val normalized = normalizeHtmlCss(html)
        val spanned = parseNormalized(normalized, density, imageSizes, visibleWidthPx)
        return Parsed(spanned, createSourceLayoutMap(html, spanned))
    }

    fun parse(
        html: String,
        density: Float,
        imageSizes: Map<String, LegadoPageImageSize> = emptyMap(),
        visibleWidthPx: Int = 1,
    ): Spanned = parseNormalized(normalizeHtmlCss(html), density, imageSizes, visibleWidthPx)

    private fun parseNormalized(
        html: String,
        density: Float,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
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


    private data class CssElement(
        val tag: String,
        val id: String?,
        val classes: Set<String>,
    )

    private data class CssCompound(
        val tag: String?,
        val id: String?,
        val classes: Set<String>,
    ) {
        fun matches(element: CssElement): Boolean =
            (tag == null || tag.equals(element.tag, ignoreCase = true)) &&
                (id == null || id == element.id) && classes.all(element.classes::contains)
    }

    private data class CssSelector(
        val compounds: List<CssCompound>,
        val combinators: List<Char>,
        val specificity: Int,
    ) {
        fun matches(ancestors: List<CssElement>, current: CssElement): Boolean {
            val path = ancestors + current
            var pathIndex = path.lastIndex
            if (!compounds.last().matches(path[pathIndex])) return false
            for (compoundIndex in compounds.lastIndex - 1 downTo 0) {
                if (combinators[compoundIndex] == '>') {
                    pathIndex--
                    if (pathIndex < 0 || !compounds[compoundIndex].matches(path[pathIndex])) return false
                } else {
                    var found = -1
                    for (candidate in pathIndex - 1 downTo 0) {
                        if (compounds[compoundIndex].matches(path[candidate])) {
                            found = candidate
                            break
                        }
                    }
                    if (found < 0) return false
                    pathIndex = found
                }
            }
            return true
        }
    }

    private data class CssDeclaration(val value: String, val important: Boolean)

    private data class CssRule(
        val selector: CssSelector,
        val declarations: List<Pair<String, CssDeclaration>>,
        val order: Int,
    )

    /** Resolve simple e-book stylesheet selectors without changing visible text anchors. */
    private fun normalizeHtmlCss(html: String): String {
        val styleBlocks = Regex("""(?is)<style\b[^>]*>(.*?)</style\s*>""")
        val cssText = styleBlocks.findAll(html).joinToString("\n") { it.groupValues[1] }
            .replace(Regex("""(?s)/\*.*?\*/"""), "")
        val rules = ArrayList<CssRule>()
        var order = 0
        Regex("""(?s)([^{}]+)\{([^{}]*)\}""").findAll(cssText).forEach { match ->
            val declarations = parseCssDeclarations(match.groupValues[2])
            splitCssTopLevel(match.groupValues[1], ',').forEach { rawSelector ->
                parseCssSelector(rawSelector)?.let { selector ->
                    if (declarations.isNotEmpty()) rules += CssRule(selector, declarations, order++)
                }
            }
        }
        val withoutStyleBlocks = Regex("""(?is)<script\b[^>]*>.*?</script\s*>""")
            .replace(styleBlocks.replace(html, ""), "")
        if (rules.isEmpty()) return withoutStyleBlocks
        val output = StringBuilder(withoutStyleBlocks.length + 128)
        val ancestors = ArrayList<CssElement>()
        val voidTags = setOf("area", "base", "br", "col", "embed", "hr", "img", "input",
            "link", "meta", "param", "source", "track", "wbr")
        var cursor = 0
        while (cursor < withoutStyleBlocks.length) {
            val open = withoutStyleBlocks.indexOf('<', cursor)
            if (open < 0) {
                output.append(withoutStyleBlocks, cursor, withoutStyleBlocks.length)
                break
            }
            output.append(withoutStyleBlocks, cursor, open)
            val end = findTagEnd(withoutStyleBlocks, open)
            if (end == null) {
                output.append(withoutStyleBlocks[open])
                cursor = open + 1
                continue
            }
            val tag = withoutStyleBlocks.substring(open, end)
            val name = tagName(tag)
            if (tag.startsWith("</")) {
                output.append(tag)
                val ancestorIndex = ancestors.indexOfLast { it.tag.equals(name, ignoreCase = true) }
                if (ancestorIndex >= 0) while (ancestors.size > ancestorIndex) ancestors.removeAt(ancestors.lastIndex)
            } else {
                val element = CssElement(
                    tag = name,
                    id = attribute(tag, "id")?.let(::decodeEntities),
                    classes = attribute(tag, "class")?.let(::decodeEntities)
                        ?.split(Regex("""\s+"""))?.filter(String::isNotBlank)?.toSet().orEmpty(),
                )
                output.append(applyCssRulesToTag(tag, rules, ancestors, element))
                if (name.isNotEmpty() && name.lowercase() !in voidTags && !tag.endsWith("/>")) {
                    ancestors += element
                }
            }
            cursor = end
        }
        return output.toString()
    }

    private fun parseCssSelector(raw: String): CssSelector? {
        val selector = raw.trim()
        if (selector.isEmpty() || selector.any { it in "+~:[" || it == ':' }) return null
        val compounds = ArrayList<CssCompound>()
        val combinators = ArrayList<Char>()
        var pendingCombinator = ' '
        var index = 0
        while (index < selector.length) {
            while (index < selector.length && selector[index].isWhitespace()) index++
            if (index >= selector.length) break
            if (selector[index] == '>') {
                pendingCombinator = '>'
                index++
                continue
            }
            val start = index
            while (index < selector.length && !selector[index].isWhitespace() && selector[index] != '>') index++
            val value = selector.substring(start, index)
            if (value == "*") {
                if (compounds.isNotEmpty()) combinators += pendingCombinator
                compounds += CssCompound(null, null, emptySet())
                pendingCombinator = ' '
                continue
            }
            val tag = value.takeWhile { it != '.' && it != '#' }.takeIf { it.isNotEmpty() && it != "*" }
            val ids = Regex("""#([A-Za-z_][A-Za-z0-9_-]*)""").findAll(value)
                .map { it.groupValues[1] }.toList()
            if (ids.size > 1) return null
            val classes = Regex("""\.([A-Za-z_][A-Za-z0-9_-]*)""").findAll(value)
                .map { it.groupValues[1] }.toSet()
            val consumed = (tag?.length ?: 0) + ids.sumOf { it.length + 1 } + classes.sumOf { it.length + 1 }
            if (consumed != value.length) return null
            if (compounds.isNotEmpty()) combinators += pendingCombinator
            compounds += CssCompound(tag, ids.singleOrNull(), classes)
            pendingCombinator = ' '
        }
        if (compounds.isEmpty() || combinators.size != compounds.size - 1) return null
        val specificity = compounds.sumOf { (if (it.id != null) 100 else 0) +
            it.classes.size * 10 + if (it.tag != null) 1 else 0 }
        return CssSelector(compounds, combinators, specificity)
    }

    private fun parseCssDeclarations(source: String): List<Pair<String, CssDeclaration>> =
        splitCssTopLevel(source, ';').mapNotNull { raw ->
            val colon = raw.indexOf(':')
            if (colon <= 0) return@mapNotNull null
            val property = raw.substring(0, colon).trim().lowercase()
            if (property.isEmpty()) return@mapNotNull null
            var value = raw.substring(colon + 1).trim()
            if (value.isEmpty()) return@mapNotNull null
            val important = value.endsWith("!important", ignoreCase = true)
            if (important) value = value.dropLast("!important".length).trim()
            property to CssDeclaration(value, important)
        }

    private fun splitCssTopLevel(source: String, delimiter: Char): List<String> {
        val result = ArrayList<String>()
        var quote: Char? = null
        var depth = 0
        var escaped = false
        var start = 0
        source.forEachIndexed { index, char ->
            if (escaped) {
                escaped = false
                return@forEachIndexed
            }
            if (char == '\\') {
                escaped = true
                return@forEachIndexed
            }
            if (quote != null) {
                if (char == quote) quote = null
                return@forEachIndexed
            }
            when (char) {
                '\'', '"' -> quote = char
                '(' -> depth++
                ')' -> if (depth > 0) depth--
                delimiter -> if (depth == 0) {
                    result += source.substring(start, index)
                    start = index + 1
                }
            }
        }
        result += source.substring(start)
        return result
    }

    private fun applyCssRulesToTag(
        tag: String,
        rules: List<CssRule>,
        ancestors: List<CssElement>,
        element: CssElement,
    ): String {
        if (tag.startsWith("</") || tag.startsWith("<!") || tag.startsWith("<?") || element.tag.isEmpty()) return tag
        val matching = rules.asSequence()
            .filter { it.selector.matches(ancestors, element) }
            .sortedWith(compareBy<CssRule> { it.selector.specificity }.thenBy { it.order })
            .toList()
        if (matching.isEmpty()) return tag
        val merged = linkedMapOf<String, CssDeclaration>()
        fun merge(declarations: List<Pair<String, CssDeclaration>>) {
            declarations.forEach { (property, declaration) ->
                val old = merged[property]
                if (old == null || !old.important || declaration.important) merged[property] = declaration
            }
        }
        matching.forEach { merge(it.declarations) }
        attribute(tag, "style")?.let { merge(parseCssDeclarations(decodeEntities(it))) }
        if (merged.isEmpty()) return tag
        val styleValue = merged.entries.joinToString("; ") { (property, declaration) ->
            property + ": " + declaration.value + if (declaration.important) " !important" else ""
        }
        val escaped = styleValue.replace("&", "&amp;").replace("\"", "&quot;")
        val styleAttribute = " style=\"$escaped\""
        val existing = Regex("""(?is)\sstyle\s*=\s*("[^"]*"|'[^']*'|[^\s>]+)""")
        if (existing.containsMatchIn(tag)) return existing.replaceFirst(tag, styleAttribute)
        val insertion = if (tag.endsWith("/>")) tag.length - 2 else tag.length - 1
        return tag.substring(0, insertion) + styleAttribute + tag.substring(insertion)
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
                    if ((name.equals("style", true) || name.equals("script", true)) &&
                        !tag.startsWith("</") && !tag.endsWith("/>")) {
                        val closingPattern = Regex("(?is)</\\s*" + Regex.escape(name) + "\\s*>")
                        val closing = closingPattern.find(html, tagEnd)
                        if (closing != null) {
                            val afterBlock = closing.range.last + 1
                            builder.skipSource(afterBlock - sourceCursor)
                            sourceCursor = afterBlock
                            continue
                        }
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
        val pattern = Regex("(?is)(?:^|\\s)" + Regex.escape(name) +
            "\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))")
        val match = pattern.find(tag) ?: return null
        return match.groups[1]?.value ?: match.groups[2]?.value ?: match.groups[3]?.value
    }

    private fun decodeEntities(value: String): String {
        val pattern = Regex("""&(?:#(?:x[0-9a-fA-F]+|[0-9]+)|[A-Za-z][A-Za-z0-9]+);""")
        return pattern.replace(value) { Html.fromHtml(it.value, Html.FROM_HTML_MODE_COMPACT).toString() }
    }

    private fun dp(value: Int, density: Float): Int = (value * density).roundToInt()
}
