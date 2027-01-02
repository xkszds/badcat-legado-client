package app.badcat.client.runtime

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.Paint
import android.text.Editable
import android.text.Html
import android.text.Spanned
import android.text.style.CharacterStyle
import android.text.Layout
import android.text.TextPaint
import android.graphics.Typeface
import android.os.Build
import android.text.style.AlignmentSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.StrikethroughSpan
import android.text.style.UnderlineSpan
import android.text.style.ImageSpan
import android.text.style.LeadingMarginSpan
import android.text.style.ReplacementSpan
import android.text.style.StyleSpan
import android.text.style.SuperscriptSpan
import android.text.style.SubscriptSpan
import java.util.ArrayDeque
import org.xml.sax.XMLReader
import kotlin.math.roundToInt
import org.jsoup.nodes.Comment
import org.jsoup.nodes.DataNode
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser
import io.legado.app.utils.SvgUtils

/**
 * Parses the pinned <usehtml> custom tags without flattening Spanned offsets.
 * ReplacementSpan metadata is retained for the later HTML column renderer.
 */
internal object LegadoPageHtmlSpannedParser {
    const val HR_PLACE_CHAR = "—"
    const val HR_PLACE_STR = "———"
    private const val BUTTON_SPLIT = "@onclick:"
    internal const val INLINE_SVG_RESOURCE_LIMIT_SENTINEL = "badcat-inline-svg-limit-exceeded"
    private const val MAX_CSS_METRIC_VALUE = 4096f
    private const val MAX_CSS_RELATIVE_SCALE = 16f
    private val DEFAULT_CSS_QUOTES = listOf("“" to "”", "‘" to "’")

    data class Parsed(
        val spanned: Spanned,
        val sourceLayoutMap: LegadoPageSourceLayoutMap?,
        val unsupportedReason: String? = null,
        /** First visible measured-source UTF-16 position for each HTML id/name fragment. */
        val anchorSourceOffsets: Map<String, Int> = emptyMap(),
        /** Per-occurrence decoded alt values keyed by img[src]; null means missing, empty means explicitly decorative. */
        val imageAltTexts: Map<String, List<String?>> = emptyMap(),
    )

    private data class InlineSvgRecord(val sourceStartUtf16: Int, val sourceEndUtf16: Int, val source: String, val altText: String?)
    private data class InlineSvgPreparation(val html: String, val records: List<InlineSvgRecord>, val unsupportedReason: String? = null)
    internal data class MathMlSpaceDimension(val em: Float, val ex: Float)
    internal data class MathMlSpaceMetrics(
        val width: MathMlSpaceDimension,
        val height: MathMlSpaceDimension,
        val depth: MathMlSpaceDimension,
        val linebreak: String,
    )

    private data class MathMlFenceConfig(val open: String, val close: String, val separators: String)
    private data class MathMlPreparation(
        val html: String,
        val rootCount: Int,
        val unsupportedReason: String? = null,
        val spaceMetrics: List<MathMlSpaceMetrics?> = emptyList(),
        val fenceConfigs: List<MathMlFenceConfig?> = emptyList(),
    )
    private data class RubyPreparation(val rootCount: Int, val unsupportedReason: String? = null)

    /** Bounded MathML lengths; em/ex resolve against the actual TextPaint, mu is legacy 1/18em. */
    private fun parseMathMlSpaceDimension(raw: String?): MathMlSpaceDimension? {
        if (raw == null) return MathMlSpaceDimension(0f, 0f)
        if (raw.isBlank()) return null
        val value = raw.trim().lowercase()
        val named = mapOf(
            "veryverythinmathspace" to (1f / 18f),
            "verythinmathspace" to (2f / 18f),
            "thinmathspace" to (3f / 18f),
            "mediummathspace" to (4f / 18f),
            "thickmathspace" to (5f / 18f),
            "verythickmathspace" to (6f / 18f),
            "veryverythickmathspace" to (7f / 18f),
        )[value]
        if (named != null) return MathMlSpaceDimension(named, 0f)
        if (value in setOf("0", "0em", "0ex", "0mu")) return MathMlSpaceDimension(0f, 0f)
        val match = Regex("""^([+]?(?:\d+(?:\.\d*)?|\.\d+))(em|ex|mu)$""").matchEntire(value)
            ?: return null
        val amount = match.groupValues[1].toFloatOrNull() ?: return null
        val dimension = when (match.groupValues[2]) {
            "em" -> MathMlSpaceDimension(amount, 0f)
            "ex" -> MathMlSpaceDimension(0f, amount)
            "mu" -> MathMlSpaceDimension(amount / 18f, 0f)
            else -> return null
        }
        val boundedAmount = dimension.em + dimension.ex
        return dimension.takeIf { boundedAmount.isFinite() && boundedAmount in 0f..16f }
    }
    private data class NormalizedHtml(
        val html: String,
        val unsupportedReason: String?,
        val inlineSvgRecords: List<InlineSvgRecord> = emptyList(),
        val mathMlSpaceMetrics: List<MathMlSpaceMetrics?> = emptyList(),
        val mathMlFenceConfigs: List<MathMlFenceConfig?> = emptyList(),
    )

    private data class NormalizedSpanned(
        val spanned: Spanned,
        val imageSourcesConsistent: Boolean,
    )

    fun parseWithSourceMap(
        html: String,
        density: Float,
        imageSizes: Map<String, LegadoPageImageSize> = emptyMap(),
        visibleWidthPx: Int = 1,
        externalStylesheets: Map<String, String> = emptyMap(),
        cssTypefaces: Map<String, android.graphics.Typeface> = emptyMap(),
        additionalCss: String = "",
        inlineImagePlaceholderWidthPx: Int = 1,
        inlineImagePlaceholderHeightPx: Int = 1,
    ): Parsed {
        require(inlineImagePlaceholderWidthPx > 0 && inlineImagePlaceholderHeightPx > 0)
        val normalized = normalizeHtmlCss(html, density, externalStylesheets, cssTypefaces, additionalCss)
        val parsedHtml = parseNormalized(
            normalized.html, density, imageSizes, visibleWidthPx, cssTypefaces,
            inlineImagePlaceholderWidthPx, inlineImagePlaceholderHeightPx, normalized.mathMlSpaceMetrics,
            normalized.mathMlFenceConfigs,
        )
        val spanned = parsedHtml.spanned
        return Parsed(
            spanned = spanned,
            sourceLayoutMap = if (parsedHtml.imageSourcesConsistent) createSourceLayoutMap(html, spanned, normalized.inlineSvgRecords) else null,
            unsupportedReason = normalized.unsupportedReason
                ?: if (parsedHtml.imageSourcesConsistent) null else "html-image-source-mismatch",
            anchorSourceOffsets = collectAnchorSourceOffsets(html),
            imageAltTexts = collectImageAltTexts(normalized.html),
        )
    }

    fun parse(
        html: String,
        density: Float,
        imageSizes: Map<String, LegadoPageImageSize> = emptyMap(),
        visibleWidthPx: Int = 1,
        externalStylesheets: Map<String, String> = emptyMap(),
        cssTypefaces: Map<String, android.graphics.Typeface> = emptyMap(),
        inlineImagePlaceholderWidthPx: Int = 1,
        inlineImagePlaceholderHeightPx: Int = 1,
    ): Spanned {
        require(inlineImagePlaceholderWidthPx > 0 && inlineImagePlaceholderHeightPx > 0)
        val normalized = normalizeHtmlCss(html, density, externalStylesheets, cssTypefaces, "")
        val parsed = parseNormalized(
            normalized.html,
            density, imageSizes, visibleWidthPx, cssTypefaces,
            inlineImagePlaceholderWidthPx, inlineImagePlaceholderHeightPx, normalized.mathMlSpaceMetrics,
            normalized.mathMlFenceConfigs,
        )
        require(parsed.imageSourcesConsistent) { "html-image-source-mismatch" }
        return parsed.spanned
    }

    /**
     * Collect canonical active-document img[src] values for image prefetch and post-TagSoup
     * ImageSpan normalization. Reuse the stylesheet resolver's HTML tokenizer so inert
     * template/noscript and foreign-content markup cannot trigger image requests or shift
     * the active ImageSpan occurrence sequence. If the chapter-wide inline SVG budget is
     * exceeded, return a sentinel that makes the layout resolver reject the whole chapter
     * instead of silently dropping vector images and publishing a partial page.
     */
    internal fun collectImageSources(htmlDocuments: Iterable<String>): List<String> {
        val sources = LinkedHashSet<String>()
        var inlineSvgCount = 0
        var inlineSvgEncodedChars = 0
        for (html in htmlDocuments) {
            val prepared = prepareInlineSvgHtml(html)
            val resources = LegadoPageExternalStylesheetResolver.scanHtmlResourceTags(prepared.html) ?: continue
            for (resource in resources) {
                if (resource.name != "img") continue
                val source = resource.attributes["src"]
                    ?.let { LegadoPageExternalStylesheetResolver.normalizeHtmlUrlAttribute(it) }
                    ?.takeIf(String::isNotEmpty) ?: continue
                if (SvgUtils.isInlineSvgSource(source)) {
                    if (prepared.records.none { it.source == source }) continue
                    if (sources.add(source)) {
                        inlineSvgCount++
                        inlineSvgEncodedChars += source.length
                        if (inlineSvgCount > 32 || inlineSvgEncodedChars > 2 * 1024 * 1024) {
                            // Do not partially paginate a chapter after dropping a vector image.
                            return listOf(INLINE_SVG_RESOURCE_LIMIT_SENTINEL)
                        }
                    }
                } else {
                    sources.add(source)
                }
            }
        }
        return sources.toList()
    }

    /**
     * Preserve active-document img alt metadata before Html.fromHtml turns the element
     * into ImageSpan. Keep missing alt (null) distinct from explicit alt="" (decorative).
     * The shared scanner excludes inert/foreign occurrences from the source-keyed queue.
     */
    internal fun collectImageAltTexts(html: String): Map<String, List<String?>> {
        val descriptions = LinkedHashMap<String, MutableList<String?>>()
        val prepared = prepareInlineSvgHtml(html)
        val resources = LegadoPageExternalStylesheetResolver.scanHtmlResourceTags(prepared.html)
            ?: return emptyMap()
        resources.asSequence()
            .filter { it.name == "img" }
            .forEach { resource ->
                val source = resource.attributes["src"]
                    ?.let { LegadoPageExternalStylesheetResolver.normalizeHtmlUrlAttribute(it) }
                val alt = resource.attributes["alt"]
                if (!source.isNullOrEmpty()) descriptions.getOrPut(source) { ArrayList() }.add(alt)
            }
        return descriptions.mapValues { (_, values) -> values.toList() }
    }

    private fun parseNormalized(
        html: String,
        density: Float,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
        cssTypefaces: Map<String, android.graphics.Typeface>,
        inlineImagePlaceholderWidthPx: Int,
        inlineImagePlaceholderHeightPx: Int,
        mathMlSpaceMetrics: List<MathMlSpaceMetrics?> = emptyList(),
        mathMlFenceConfigs: List<MathMlFenceConfig?> = emptyList(),
    ): NormalizedSpanned {
        require(density.isFinite() && density > 0f)
        require(inlineImagePlaceholderWidthPx > 0 && inlineImagePlaceholderHeightPx > 0)
        require(visibleWidthPx > 0)
        // Html.fromHtml uses the platform TagSoup entity table. Its ImageGetter source and
        // ImageSpan.source can therefore differ from the shared HTML5 attribute tokenizer
        // (for example, named references added after HTML4). Resolve final source identity
        // only after TagSoup has produced its ordered ImageSpan occurrences.
        val imageGetter = Html.ImageGetter {
            ColorDrawable(Color.TRANSPARENT).apply {
                setBounds(0, 0, inlineImagePlaceholderWidthPx, inlineImagePlaceholderHeightPx)
            }
        }
        val spanned = Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT, imageGetter, TagHandler(density, cssTypefaces, mathMlSpaceMetrics, mathMlFenceConfigs))
        return normalizeImageSpanSources(
            html = html,
            spanned = spanned,
            imageSizes = imageSizes,
            visibleWidthPx = visibleWidthPx,
            placeholderWidthPx = inlineImagePlaceholderWidthPx,
            placeholderHeightPx = inlineImagePlaceholderHeightPx,
        )
    }

    /**
     * Make the ImageGetter/ImageSpan identity agree with the same active-document HTML
     * attribute tokenizer used for prefetch, alt metadata and source-layout mapping. If
     * TagSoup emits a different image occurrence set (for example from inert/foreign markup),
     * do not guess at occurrence alignment: retain the Spanned only for diagnostics and
     * return an unsupported reason so the caller can show the explicit Canvas-reader unavailable state.
     */
    private fun normalizeImageSpanSources(
        html: String,
        spanned: Spanned,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
        placeholderWidthPx: Int,
        placeholderHeightPx: Int,
    ): NormalizedSpanned {
        val imageTags = LegadoPageExternalStylesheetResolver.scanHtmlResourceTags(html)
            ?.filter { it.name == "img" }
            ?: return NormalizedSpanned(spanned, false)
        val imageSpans = spanned.getSpans(0, spanned.length, ImageSpan::class.java)
            .sortedBy { spanned.getSpanStart(it) }
        if (imageSpans.size != imageTags.size) return NormalizedSpanned(spanned, false)

        val sources = imageTags.map { tag ->
            tag.attributes["src"]
                ?.let { LegadoPageExternalStylesheetResolver.normalizeHtmlUrlAttribute(it) }
        }
        if (sources.any { it.isNullOrEmpty() }) return NormalizedSpanned(spanned, false)
        val mutable = android.text.SpannableStringBuilder(spanned)
        imageSpans.forEachIndexed { index, oldSpan ->
            val source = requireNotNull(sources[index])
            val size = LegadoPageImageOptionsParser.resolveHtmlImageSize(
                source, imageSizes, visibleWidthPx,
            )
            val drawable = oldSpan.drawable
            drawable.setBounds(
                0, 0,
                size?.widthPx ?: placeholderWidthPx,
                size?.heightPx ?: placeholderHeightPx,
            )
            val start = spanned.getSpanStart(oldSpan)
            val end = spanned.getSpanEnd(oldSpan)
            val flags = spanned.getSpanFlags(oldSpan)
            mutable.removeSpan(oldSpan)
            mutable.setSpan(ImageSpan(drawable, source), start, end, flags)
        }
        return NormalizedSpanned(mutable, true)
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

    internal class MathMlSpaceSpan(private val metrics: MathMlSpaceMetrics) : ReplacementSpan() {
        override fun getSize(
            paint: Paint, text: CharSequence?, start: Int, end: Int,
            fm: Paint.FontMetricsInt?,
        ): Int {
            val textSize = paint.textSize
            val needsEx = metrics.width.ex > 0f || metrics.height.ex > 0f || metrics.depth.ex > 0f
            val xHeightPx = if (needsEx) {
                val xBounds = android.graphics.Rect()
                paint.getTextBounds("x", 0, 1, xBounds)
                xBounds.height().toFloat().takeIf { it > 0f } ?: textSize * 0.5f
            } else 0f
            fun resolvePx(dimension: MathMlSpaceDimension): Int =
                (textSize * dimension.em + xHeightPx * dimension.ex).roundToInt().coerceAtLeast(0)
            val widthPx = resolvePx(metrics.width)
            val heightPx = resolvePx(metrics.height)
            val depthPx = resolvePx(metrics.depth)
            if (heightPx > 0 || depthPx > 0) fm?.let {
                // The invisible mspace box participates in StaticLayout's baseline metrics.
                // Resolve ex from this run's actual font, then expand (never shrink) its metrics.
                it.ascent = minOf(it.ascent, -heightPx)
                it.descent = maxOf(it.descent, depthPx)
                it.top = minOf(it.top, it.ascent)
                it.bottom = maxOf(it.bottom, it.descent)
            }
            return widthPx
        }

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

    internal class RubySpan(val baseText: String, val annotationText: String) : ReplacementSpan() {
        private fun annotationPaint(paint: Paint) = TextPaint(paint).apply {
            textSize = (paint.textSize * 0.5f).coerceAtLeast(1f)
            isUnderlineText = false
            isStrikeThruText = false
        }
        private fun annotationGap(paint: Paint): Int = (paint.textSize * 0.08f).roundToInt().coerceAtLeast(1)
        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            val rubyPaint = annotationPaint(paint)
            val baseWidth = paint.measureText(baseText)
            val annotationWidth = rubyPaint.measureText(annotationText)
            fm?.let {
                val baseMetrics = paint.fontMetricsInt
                val annotationMetrics = rubyPaint.fontMetricsInt
                val annotationTop = baseMetrics.ascent + annotationMetrics.ascent - annotationGap(paint)
                it.ascent = minOf(it.ascent, annotationTop)
                it.top = minOf(it.top, it.ascent)
            }
            return kotlin.math.ceil(maxOf(baseWidth, annotationWidth).toDouble()).toInt().coerceAtLeast(1)
        }
        override fun draw(canvas: Canvas, text: CharSequence?, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint) {
            val rubyPaint = annotationPaint(paint)
            val width = getSize(paint, text, start, end, null).toFloat()
            val baseWidth = paint.measureText(baseText)
            val annotationWidth = rubyPaint.measureText(annotationText)
            canvas.drawText(baseText, x + (width - baseWidth) / 2f, y.toFloat(), paint)
            canvas.drawText(annotationText, x + (width - annotationWidth) / 2f,
                y.toFloat() + paint.fontMetricsInt.ascent - annotationGap(paint), rubyPaint)
        }
    }

    private class TagHandler(
        private val density: Float,
        private val cssTypefaces: Map<String, android.graphics.Typeface>,
        private val mathMlSpaceMetrics: List<MathMlSpaceMetrics?>,
        private val mathMlFenceConfigs: List<MathMlFenceConfig?>,
    ) : Html.TagHandler {
        private data class RubyFrame(val start: Int, var annotationStart: Int? = null, var annotationEnd: Int? = null,
            var annotationText: String? = null, val rpStarts: ArrayDeque<Int> = ArrayDeque(),
            val rpRanges: MutableList<Pair<Int, Int>> = ArrayList())
        private val rubyFrames = ArrayList<RubyFrame>()

        private data class MathMlFrame(
            val tag: String,
            val start: Int,
            var directChildCount: Int = 0,
            var scriptStart: Int? = null,
            var pendingSeparatorOffset: Int? = null,
            val needsGrouping: Boolean = false,
            val fenceConfig: MathMlFenceConfig? = null,
        )

        private val mathMlTags = setOf("mi", "mn", "mo", "mtext", "ms", "mspace", "mrow", "msup", "msub", "mover", "munder", "mfrac", "msqrt", "mroot", "mfenced", "mphantom")
        private val mathMlFrames = ArrayList<MathMlFrame>()
        private var nextMathMlSpaceWidthIndex = 0
        private var nextMathMlFenceConfigIndex = 0
        private val buttonStarts = ArrayList<Int>()
        private val cssStarts = HashMap<String, ArrayDeque<Int>>()
        private var cssNestingDepth = 0
        private val syntheticStarts = HashMap<String, ArrayDeque<Int>>()

        private fun appendGeneratedMathText(output: Editable, value: String) {
            val start = output.length
            output.append(value)
            output.setSpan(
                MathMlGeneratedSpan(), start, output.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        private fun appendGeneratedMathSpace(output: Editable, metrics: MathMlSpaceMetrics) {
            val start = output.length
            val noBreak = metrics.linebreak == "nobreak"
            // Android's MeasuredParagraph masks ReplacementSpan characters as U+FFFC
            // before line breaking. Keep WORD JOINER controls outside the measured span
            // so they remain visible to StaticLayout's Unicode line-break algorithm.
            if (noBreak) output.append('\u2060')
            val markerStart = output.length
            output.append('\u200B')
            if (noBreak) output.append('\u2060')
            output.setSpan(MathMlGeneratedSpan(), start, output.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            output.setSpan(
                MathMlSpaceSpan(metrics), markerStart, markerStart + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }

        private fun insertGeneratedMathText(output: Editable, start: Int, value: String) {
            require(start in 0..output.length)
            output.insert(start, value)
            output.setSpan(
                MathMlGeneratedSpan(), start, start + value.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }

        override fun handleTag(
            opening: Boolean, tag: String?, output: Editable?, xmlReader: XMLReader?,
        ) {
            if (output == null || tag == null) return
            val mathTag = tag.lowercase()
            if (mathTag in mathMlTags) {
                if (opening) {
                    val parent = mathMlFrames.lastOrNull()
                    if (parent != null && (parent.tag == "msup" || parent.tag == "msub" || parent.tag == "mover" || parent.tag == "munder" || parent.tag == "mfrac" || parent.tag == "mroot" || parent.tag == "mfenced")) {
                        if (parent.tag == "mfenced" && parent.directChildCount > 0) {
                            val separatorOffset = parent.pendingSeparatorOffset ?: output.length
                            val separators = parent.fenceConfig?.separators.orEmpty()
                            if (separators.isNotEmpty()) {
                                val separatorIndex = (parent.directChildCount - 1).coerceAtMost(separators.lastIndex)
                                insertGeneratedMathText(output, separatorOffset, separators[separatorIndex].toString())
                            }
                            parent.pendingSeparatorOffset = null
                        }
                        parent.directChildCount++
                        if (parent.directChildCount == 2) parent.scriptStart = output.length
                    }
                    val structuredTags = setOf("mfrac", "msqrt", "mroot")
                    val nestedStructured = mathTag in structuredTags &&
                        mathMlFrames.any { it.tag in setOf("mrow", "mfrac", "msqrt", "mroot") }
                    val groupedRowOperand = mathTag == "mrow" &&
                        (parent?.tag == "mfrac" || parent?.tag == "msqrt" ||
                            (parent != null &&
                                parent.tag in setOf("msup", "msub", "mover", "munder") &&
                                parent.directChildCount == 1)
                        )
                    val needsGrouping = nestedStructured || groupedRowOperand
                    if (needsGrouping) appendGeneratedMathText(output, "(")
                    when (mathTag) {
                        "mfenced" -> {
                            val config = mathMlFenceConfigs.getOrNull(nextMathMlFenceConfigIndex++)
                            if (config?.open?.isNotEmpty() == true) appendGeneratedMathText(output, config.open)
                        }
                        "msqrt" -> appendGeneratedMathText(output, "√")
                        // MathML mroot stores radicand first and index second. Keep both
                        // operands explicit in a readable linear form instead of pretending
                        // the text-column renderer can draw a two-dimensional indexed radical.
                        "mroot" -> appendGeneratedMathText(output, "root(")
                    }
                    if (mathTag == "mspace") {
                        // MathML mspace is an empty element. Html.fromHtml uses TagSoup's
                        // HTML parsing rules, which do not reliably emit an end callback for
                        // self-closing foreign elements. Emit its measured marker at the
                        // opening boundary instead of waiting for a synthetic closing tag.
                        val metrics = mathMlSpaceMetrics.getOrNull(nextMathMlSpaceWidthIndex++)
                        val childStart = output.length
                        if (metrics != null) appendGeneratedMathSpace(output, metrics)
                        val parentFrame = mathMlFrames.lastOrNull()
                        if (parentFrame != null && output.length > childStart) {
                            when {
                                parentFrame.tag == "mfrac" && parentFrame.directChildCount == 1 ->
                                    appendGeneratedMathText(output, "⁄")
                                parentFrame.tag == "mroot" && parentFrame.directChildCount == 1 ->
                                    appendGeneratedMathText(output, ",")
                                parentFrame.tag == "mfenced" ->
                                    parentFrame.pendingSeparatorOffset = output.length
                            }
                        }
                        return
                    }
                    val fenceConfig = if (mathTag == "mfenced") {
                        mathMlFenceConfigs.getOrNull(nextMathMlFenceConfigIndex - 1)
                    } else null
                    mathMlFrames += MathMlFrame(
                        mathTag, output.length, needsGrouping = needsGrouping, fenceConfig = fenceConfig,
                    )
                } else {
                    val frameIndex = mathMlFrames.indexOfLast { it.tag == mathTag }
                    if (frameIndex >= 0) {
                        while (mathMlFrames.lastIndex > frameIndex) mathMlFrames.removeAt(mathMlFrames.lastIndex)
                        val frame = mathMlFrames.removeAt(mathMlFrames.lastIndex)
                        if (mathTag == "mphantom" && output.length > frame.start) {
                            output.setSpan(
                                LegadoPageHtmlSpannedParser.MathMlPhantomSpan(),
                                frame.start, output.length,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                            )
                        }
                        if (mathTag == "mroot") appendGeneratedMathText(output, ")")
                        if (mathTag == "mfenced") frame.fenceConfig?.close
                            ?.takeIf(String::isNotEmpty)?.let { appendGeneratedMathText(output, it) }
                        if (frame.needsGrouping) appendGeneratedMathText(output, ")")
                        if (mathTag == "mi" && output.length > frame.start) {
                            output.setSpan(
                                StyleSpan(Typeface.ITALIC), frame.start, output.length,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                            )
                        }
                        val parent = mathMlFrames.lastOrNull()
                        if (parent != null &&
                            (parent.tag == "msup" || parent.tag == "msub" ||
                                parent.tag == "mover" || parent.tag == "munder") &&
                            parent.directChildCount == 2 && parent.scriptStart == frame.start &&
                            output.length > frame.start
                        ) {
                            val scriptSpan = when (parent.tag) {
                                "msup", "mover" -> SuperscriptSpan()
                                else -> SubscriptSpan()
                            }
                            output.setSpan(
                                scriptSpan, frame.start, output.length,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                            )
                        } else if (parent?.tag == "mfrac" && parent.directChildCount == 1 &&
                            output.length > frame.start
                        ) {
                            appendGeneratedMathText(output, "⁄")
                        } else if (parent?.tag == "mroot" && parent.directChildCount == 1 &&
                            output.length > frame.start
                        ) {
                            appendGeneratedMathText(output, ",")
                        } else if (parent?.tag == "mfenced" && output.length > frame.start) {
                            parent.pendingSeparatorOffset = output.length

                    }
                }
                return
            }
            if (tag.startsWith(LegadoPageHtmlSpannedParser.SYNTHETIC_TAG_PREFIX)) {
                val token = tag.removePrefix(LegadoPageHtmlSpannedParser.SYNTHETIC_TAG_PREFIX).split('-')
                val elementIndex = token.getOrNull(0)?.toIntOrNull() ?: return
                val after = when (token.getOrNull(1)) {
                    "before" -> false
                    "after" -> true
                    else -> return
                }
                val starts = syntheticStarts.getOrPut(tag) { ArrayDeque() }
                if (opening) starts.addLast(output.length)
                else if (starts.isNotEmpty()) {
                    val start = starts.removeLast()
                    if (output.length > start) output.setSpan(
                        SyntheticSourceSpan(elementIndex, after), start, output.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    if (starts.isEmpty()) syntheticStarts.remove(tag)
                }
                return
            }
            if (tag.startsWith(LegadoPageHtmlSpannedParser.CSS_SPAN_TAG_PREFIX)) {
                val starts = cssStarts.getOrPut(tag) { ArrayDeque() }
                if (opening) {
                    starts.addLast(output.length)
                    cssNestingDepth++
                } else if (starts.isNotEmpty()) {
                    val start = starts.removeLast()
                    val spec = LegadoPageHtmlSpannedParser.decodeCssSpanTag(tag)?.let { LegadoPageHtmlSpannedParser.parseCssSpanSpec(it, density, cssTypefaces) }
                    if (spec != null && output.length > start) {
                        LegadoPageHtmlSpannedParser.applyCssSpanSpec(
                            output, start, output.length, spec, cssTypefaces, cssNestingDepth,
                        )
                    }
                    cssNestingDepth = (cssNestingDepth - 1).coerceAtLeast(0)
                    if (starts.isEmpty()) cssStarts.remove(tag)
                }
                return
            }
            when {
                tag.equals("rbyx", ignoreCase = true) || tag.equals("ruby", ignoreCase = true) -> {
                    if (opening) rubyFrames += RubyFrame(output.length)
                    else if (rubyFrames.isNotEmpty()) {
                        val frame = rubyFrames.removeAt(rubyFrames.lastIndex)
                        val aStart = frame.annotationStart
                        val aEnd = frame.annotationEnd
                        val annotation = frame.annotationText
                        if (aStart != null && aEnd != null && aEnd > aStart &&
                            !annotation.isNullOrBlank() && frame.start < output.length
                        ) {
                            val baseEnd = aStart.coerceIn(frame.start, output.length)
                            val base = buildString {
                                var cursor = frame.start
                                frame.rpRanges.sortedBy { it.first }.forEach { (rpStart, rpEnd) ->
                                    if (rpStart >= cursor && rpStart < baseEnd) {
                                        append(output.substring(cursor, rpStart))
                                        cursor = rpEnd.coerceAtMost(baseEnd)
                                    }
                                }
                                if (cursor < baseEnd) append(output.substring(cursor, baseEnd))
                            }
                            var rubyEnd = output.length
                            while (rubyEnd > frame.start && output[rubyEnd - 1].isWhitespace()) rubyEnd--
                            if (base.isNotBlank() && rubyEnd > frame.start) output.setSpan(
                                RubySpan(base, annotation.trim()), frame.start, rubyEnd,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                            )
                        }
                    }
                }
                tag.equals("rx", ignoreCase = true) || tag.equals("rt", ignoreCase = true) -> {
                    val frame = rubyFrames.lastOrNull()
                    if (frame != null) {
                        if (opening) frame.annotationStart = output.length
                        else {
                            frame.annotationEnd = output.length
                            frame.annotationText = frame.annotationStart?.let { output.substring(it, output.length) }
                        }
                    }
                }
                tag.equals("ry", ignoreCase = true) || tag.equals("rp", ignoreCase = true) -> {
                    val frame = rubyFrames.lastOrNull()
                    if (frame != null) {
                        if (opening) frame.rpStarts.addLast(output.length)
                        else if (frame.rpStarts.isNotEmpty()) frame.rpRanges += frame.rpStarts.removeLast() to output.length
                    }
                }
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
    }


    private class CssElement(
        val tag: String,
        val sourceStart: Int,
        val id: String?,
        val classes: Set<String>,
        val attributes: Map<String, String>,
        val childIndex: Int,
        val typeIndex: Int,
        val siblingCount: Int,
        val typeSiblingCount: Int,
        val isEmpty: Boolean,
        val previousSibling: CssElement?,
    ) {
        /** Computed inherited font-style used when a descendant changes only font-family. */
        var computedFontStyle: String = "normal"
    }

    private data class CssAttribute(
        val name: String,
        val operator: String?,
        val value: String?,
    ) {
        fun matches(attributes: Map<String, String>): Boolean {
            val actual = attributes[name] ?: return false
            val expected = value.orEmpty()
            return when (operator) {
                null -> true
                "=" -> actual == expected
                "~=" -> LegadoPageExternalStylesheetResolver.splitHtmlSpaceSeparatedTokens(actual).contains(expected)
                "|=" -> actual == expected || actual.startsWith("$expected-")
                "^=" -> actual.startsWith(expected)
                "$=" -> actual.endsWith(expected)
                "*=" -> actual.contains(expected)
                else -> false
            }
        }
    }

    private data class CssPseudo(val name: String, val argument: String?)

    private data class CssCompound(
        val tag: String?,
        val id: String?,
        val classes: Set<String>,
        val attributes: List<CssAttribute>,
        val pseudos: List<CssPseudo>,
        val pseudoElement: String? = null,
    ) {
        /**
         * CSS :not() contributes the specificity of its most specific argument,
         * not the fixed specificity of an ordinary pseudo-class.
         */
        val specificity: Int
            get() = (if (id != null) 100 else 0) +
                classes.size * 10 +
                attributes.size * 10 +
                pseudos.sumOf { pseudo ->
                    if (pseudo.name == "not") {
                        pseudo.argument?.let { argument ->
                            splitCssTopLevel(argument, ',')
                                .mapNotNull(::parseCssCompound)
                                .maxOfOrNull { it.specificity }
                        } ?: 0
                    } else 10
                } +
                (if (pseudoElement != null) 1 else 0) +
                if (tag != null) 1 else 0

        fun matches(element: CssElement, ancestors: List<CssElement>): Boolean {
            if (tag != null && !tag.equals(element.tag, ignoreCase = true)) return false
            if (id != null && id != element.id) return false
            if (!classes.all(element.classes::contains)) return false
            if (!attributes.all { it.matches(element.attributes) }) return false
            return pseudos.all { pseudo ->
                when (pseudo.name) {
                    "first-child" -> element.childIndex == 1
                    "last-child" -> element.childIndex == element.siblingCount
                    "only-child" -> element.siblingCount == 1
                    "nth-child" -> pseudo.argument?.let { matchesNth(element.childIndex, it) } == true
                    "nth-last-child" -> pseudo.argument?.let {
                        matchesNth(element.siblingCount - element.childIndex + 1, it)
                    } == true
                    "first-of-type" -> element.typeIndex == 1
                    "last-of-type" -> element.typeIndex == element.typeSiblingCount
                    "only-of-type" -> element.typeSiblingCount == 1
                    "nth-of-type" -> pseudo.argument?.let { matchesNth(element.typeIndex, it) } == true
                    "nth-last-of-type" -> pseudo.argument?.let {
                        matchesNth(element.typeSiblingCount - element.typeIndex + 1, it)
                    } == true
                    "empty" -> element.isEmpty
                    "root" -> ancestors.isEmpty() && element.tag.equals("html", true)
                    "not" -> {
                        val excluded = pseudo.argument?.let { splitCssTopLevel(it, ',') }
                            ?.mapNotNull(::parseCssCompound).orEmpty()
                        excluded.isNotEmpty() && excluded.none { it.matches(element, ancestors) }
                    }
                    else -> false
                }
            }
        }
    }

    private data class CssSelector(
        val compounds: List<CssCompound>,
        val combinators: List<Char>,
        val specificity: Int,
    ) {
        val pseudoElement: String?
            get() = compounds.lastOrNull()?.pseudoElement

        fun matches(ancestors: List<CssElement>, current: CssElement): Boolean {
            fun matchesAt(
                compoundIndex: Int,
                element: CssElement,
                elementAncestors: List<CssElement>,
            ): Boolean {
                if (!compounds[compoundIndex].matches(element, elementAncestors)) return false
                if (compoundIndex == 0) return true
                return when (combinators[compoundIndex - 1]) {
                    '>' -> {
                        val parentIndex = elementAncestors.lastIndex
                        parentIndex >= 0 && matchesAt(
                            compoundIndex - 1,
                            elementAncestors[parentIndex],
                            elementAncestors.take(parentIndex),
                        )
                    }
                    ' ' -> elementAncestors.indices.reversed().any { candidate ->
                        matchesAt(
                            compoundIndex - 1,
                            elementAncestors[candidate],
                            elementAncestors.take(candidate),
                        )
                    }
                    '+' -> element.previousSibling?.let { previous ->
                        matchesAt(compoundIndex - 1, previous, elementAncestors)
                    } == true
                    '~' -> {
                        var previous = element.previousSibling
                        var matched = false
                        while (previous != null && !matched) {
                            matched = matchesAt(compoundIndex - 1, previous, elementAncestors)
                            previous = previous.previousSibling
                        }
                        matched
                    }
                    else -> false
                }
            }
            return matchesAt(compounds.lastIndex, current, ancestors)
        }
    }

    private class CssSiblingCounter {
        private var childCount = 0
        private val typeCounts = HashMap<String, Int>()
        private var lastSibling: CssElement? = null

        fun next(tag: String): Pair<Int, Int> {
            childCount++
            val typeKey = tag.lowercase()
            val typeCount = (typeCounts[typeKey] ?: 0) + 1
            typeCounts[typeKey] = typeCount
            return childCount to typeCount
        }

        fun previousSibling(): CssElement? = lastSibling

        fun add(element: CssElement) {
            lastSibling = element
        }
    }

    private data class CssElementFacts(
        val siblingCount: Int,
        val typeSiblingCount: Int,
        val isEmpty: Boolean,
        val parentSourceStart: Int?,
        val hasImplicitParent: Boolean,
    )

    private data class CssPrepassFacts(
        val facts: Map<Int, CssElementFacts>,
        val activeStartOffsets: Set<Int>,
        val activeEndOffsets: Set<Int>,
    )

    /**
     * Build structural selector facts from an HTML5 tree, not an angle-bracket scan.
     * The previous scanner counted tag-shaped text in comments, raw-text, template,
     * and foreign-content subtrees as real DOM siblings/children.
     */
    private fun buildCssElementFacts(
        html: String,
        removedRawTextRanges: List<Pair<Int, Int>>,
    ): CssPrepassFacts {
        val document = Parser.htmlParser().setTrackPosition(true).parseInput(html, "")
        val elements = document.getAllElements()
        fun isActiveHtmlElement(element: Element): Boolean {
            var current: Element? = element
            while (current != null) {
                if (current.normalName() in setOf("template", "svg", "math")) return false
                if (current !== element && current.normalName() == "noscript") return false
                current = current.parent()
            }
            return true
        }
        val orderedRemovedRanges = removedRawTextRanges.sortedBy { it.first }
        fun normalizedOffset(sourceOffset: Int): Int? {
            var removedLength = 0
            orderedRemovedRanges.forEach { (start, end) ->
                if (sourceOffset < start) return@forEach
                if (sourceOffset < end) return null
                removedLength += end - start
            }
            return sourceOffset - removedLength
        }
        fun sourcePosition(element: Element, end: Boolean): Int? {
            val range = if (end) element.endSourceRange() else element.sourceRange()
            if (!range.isTracked || range.isImplicit) return null
            val sourceOffset = range.start().pos()
            if (sourceOffset !in html.indices) return null
            return normalizedOffset(sourceOffset)
        }
        val activeElements = elements.filter(::isActiveHtmlElement)
        val starts = activeElements.mapNotNull { sourcePosition(it, end = false) }.toSet()
        val ends = activeElements.mapNotNull { sourcePosition(it, end = true) }.toSet()
        val facts = LinkedHashMap<Int, CssElementFacts>()
        activeElements.forEach { element ->
            val sourceStart = sourcePosition(element, end = false) ?: return@forEach
            val siblings = (element.parent()?.children() ?: document.children())
                .filter(::isActiveHtmlElement)
            val hasContentChild = element.childNodes().any { child ->
                child is Element ||
                    (child is TextNode && child.getWholeText().isNotEmpty()) ||
                    (child is DataNode && child.getWholeData().isNotEmpty())
            }
            facts[sourceStart] = CssElementFacts(
                siblingCount = siblings.size,
                typeSiblingCount = siblings.count { it.normalName() == element.normalName() },
                isEmpty = !hasContentChild,
                parentSourceStart = element.parent()?.let { sourcePosition(it, end = false) },
                hasImplicitParent = element.parent()?.let { it.normalName() != "#root" && sourcePosition(it, end = false) == null } == true,
            )
        }
        return CssPrepassFacts(facts, starts, ends)
    }

    private data class CssDeclaration(val value: String, val important: Boolean)

    private data class CssRule(
        val selector: CssSelector,
        val declarations: List<Pair<String, CssDeclaration>>,
        val order: Int,
    )

    private data class CssRuleBlock(val selectorText: String, val declarationsText: String)

    /** Remove comments only outside strings; comment markers inside quoted values are literal. */
    internal fun stripCssComments(source: String): Pair<String, Boolean> {
        val output = StringBuilder(source.length)
        var quote: Char? = null
        var escaped = false
        var complete = true
        var index = 0
        while (index < source.length) {
            val char = source[index]
            if (quote != null) {
                output.append(char)
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
                index++
                continue
            }
            if (char == '"' || char == '\'') {
                quote = char
                output.append(char)
                index++
                continue
            }
            if (char == '/' && source.getOrNull(index + 1) == '*') {
                val close = source.indexOf("*/", index + 2)
                if (close < 0) {
                    complete = false
                    break
                }
                output.append(' ')
                index = close + 2
                continue
            }
            output.append(char)
            index++
        }
        if (quote != null) complete = false
        return output.toString() to complete
    }

    /** Scan rule blocks while respecting quoted/escaped delimiters and selector nesting. */
    private fun parseCssRuleBlocks(source: String): Pair<List<CssRuleBlock>, Boolean> {
        val blocks = ArrayList<CssRuleBlock>()
        var ruleStart = 0
        var blockStart = -1
        var braceDepth = 0
        var parenthesisDepth = 0
        var bracketDepth = 0
        var quote: Char? = null
        var escaped = false
        var complete = true
        for (index in source.indices) {
            val char = source[index]
            if (quote != null) {
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
                continue
            }
            if (escaped) {
                escaped = false
                continue
            }
            when (char) {
                '\\' -> escaped = true
                '"', '\'' -> quote = char
                '(' -> parenthesisDepth++
                ')' -> if (parenthesisDepth > 0) parenthesisDepth-- else complete = false
                '[' -> bracketDepth++
                ']' -> if (bracketDepth > 0) bracketDepth-- else complete = false
                '{' -> if (parenthesisDepth == 0 && bracketDepth == 0) {
                    if (blockStart < 0) {
                        blockStart = index
                        braceDepth = 1
                    } else braceDepth++
                }
                '}' -> if (parenthesisDepth == 0 && bracketDepth == 0) {
                    if (blockStart < 0) {
                        if (source.substring(ruleStart, index).isNotBlank()) complete = false
                    } else {
                        braceDepth--
                        if (braceDepth == 0) {
                            val selector = source.substring(ruleStart, blockStart).trim()
                            if (selector.isEmpty()) complete = false
                            else blocks += CssRuleBlock(selector, source.substring(blockStart + 1, index))
                            ruleStart = index + 1
                            blockStart = -1
                        }
                    }
                }
            }
        }
        if (quote != null || parenthesisDepth != 0 || bracketDepth != 0 ||
            blockStart >= 0 || source.substring(ruleStart).isNotBlank()
        ) complete = false
        return blocks to complete
    }

    /**
     * Flatten only media conditions whose result is deterministic for the reader's screen
     * document. Print-only rules are omitted; width/orientation/feature queries fail closed
     * because this parser does not receive a complete CSS media environment.
     */
    private fun expandSupportedMediaRules(css: String, depth: Int = 0): Pair<String, String?> {
        if (depth > 4) return css to "html-css-media-query-depth-unsupported"
        val output = StringBuilder(css.length)
        var cursor = 0
        var index = 0
        var braceDepth = 0
        var quote: Char? = null
        var escaped = false
        while (index < css.length) {
            val char = css[index]
            if (quote != null) {
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
                index++
                continue
            }
            if (escaped) {
                escaped = false
                index++
                continue
            }
            when (char) {
                '\\' -> escaped = true
                '"', '\'' -> quote = char
            }
            if (braceDepth == 0 &&
                css.regionMatches(index, "@media", 0, 6, ignoreCase = true) &&
                css.getOrNull(index + 6)?.let { it.isLetterOrDigit() || it == '-' || it == '_' } != true &&
                css.getOrNull(index - 1)?.let { it.isWhitespace() || it == '}' || it == ';' } != false
            ) {
                val openBrace = findCssMediaOpeningBrace(css, index + 6)
                    ?: return css to "html-css-media-rule-syntax-unsupported"
                val closeBrace = findBalancedEnd(css, openBrace, '{', '}')
                    ?: return css to "html-css-media-rule-syntax-unsupported"
                val media = css.substring(index + 6, openBrace).trim()
                val applicability = LegadoPageExternalStylesheetResolver.classifyScreenMedia(media)
                if (applicability == LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.UNSUPPORTED) {
                    return css to "html-css-media-query-unsupported"
                }
                output.append(css, cursor, index)
                if (applicability == LegadoPageExternalStylesheetResolver.ScreenMediaApplicability.ACTIVE) {
                    val (expanded, error) = expandSupportedMediaRules(
                        css.substring(openBrace + 1, closeBrace), depth + 1,
                    )
                    if (error != null) return css to error
                    output.append(expanded)
                }
                cursor = closeBrace + 1
                index = cursor
                braceDepth = 0
                quote = null
                escaped = false
                continue
            }
            when (char) {
                '{' -> braceDepth++
                '}' -> if (braceDepth > 0) braceDepth--
            }
            index++
        }
        // General CSS brace/quote validity remains owned by parseCssRuleBlocks below.
        output.append(css.substring(cursor))
        return output.toString() to null
    }

    private fun findCssMediaOpeningBrace(css: String, start: Int): Int? {
        var quote: Char? = null
        var escaped = false
        var parentheses = 0
        for (index in start until css.length) {
            val char = css[index]
            if (quote != null) {
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
                continue
            }
            if (escaped) {
                escaped = false
                continue
            }
            when (char) {
                '\\' -> escaped = true
                '"', '\'' -> quote = char
                '(' -> parentheses++
                ')' -> {
                    parentheses--
                    if (parentheses < 0) return null
                }
                '{' -> if (parentheses == 0) return index
                ';', '}' -> if (parentheses == 0) return null
            }
        }
        return null
    }

    /** Convert only bounded, inert-safe SVG fragments to self-contained native image sources. */
    private fun prepareInlineSvgHtml(html: String): InlineSvgPreparation {
        val document = Parser.htmlParser().setTrackPosition(true).parseInput(html, "")
        fun isActive(element: Element): Boolean {
            var current: Element? = element
            while (current != null) {
                if (current.normalName() == "template") return false
                if (current !== element && current.normalName() == "noscript") return false
                current = current.parent()
            }
            return true
        }
        val roots = document.getAllElements().filter { element ->
            element.normalName() == "svg" && isActive(element) &&
                element.parents().none { it.normalName() == "svg" }
        }
        if (roots.isEmpty()) {
            val forged = hasUntrustedInlineSvgImageSource(html, emptySet())
            return InlineSvgPreparation(
                html, emptyList(),
                if (forged) "html-svg-inline-source-forged" else null,
            )
        }
        val records = ArrayList<InlineSvgRecord>(roots.size)
        for (element in roots) {
            if (element.parents().any { it.normalName() in setOf("a", "button") }) {
                return InlineSvgPreparation(html, emptyList(), "html-svg-interactive-wrapper-unsupported")
            }
            val startRange = element.sourceRange()
            val endRange = element.endSourceRange()
            if (!startRange.isTracked || startRange.isImplicit ||
                !endRange.isTracked || endRange.isImplicit
            ) return InlineSvgPreparation(html, emptyList(), "html-svg-source-range-unsupported")
            val start = startRange.start().pos()
            val closeStart = endRange.start().pos()
            if (start !in html.indices || closeStart !in start until html.length) {
                return InlineSvgPreparation(html, emptyList(), "html-svg-source-range-invalid")
            }
            val closeTagEnd = findTagEnd(html, closeStart)
                ?: return InlineSvgPreparation(html, emptyList(), "html-svg-closing-tag-invalid")
            if (!html.substring(closeStart, closeTagEnd).startsWith("</svg", ignoreCase = true)) {
                return InlineSvgPreparation(html, emptyList(), "html-svg-closing-tag-invalid")
            }
            val svgText = html.substring(start, closeTagEnd)
            if (!isSafeInlineSvg(svgText)) {
                return InlineSvgPreparation(html, emptyList(), "html-svg-inline-unsupported")
            }
            val source = SvgUtils.inlineSvgSource(svgText)
                ?: return InlineSvgPreparation(html, emptyList(), "html-svg-inline-size-limit")
            val altText = listOf("title", "desc").mapNotNull { name ->
                element.children().firstOrNull { it.normalName() == name }
                    ?.text()?.trim()?.takeIf(String::isNotEmpty)
            }.distinct().joinToString(". ").takeIf(String::isNotEmpty)
            records += InlineSvgRecord(start, closeTagEnd, source, altText)
        }
        if (records.size > 32 || records.sumOf { it.sourceEndUtf16 - it.sourceStartUtf16 } > 2 * 1024 * 1024) {
            return InlineSvgPreparation(html, emptyList(), "html-svg-inline-resource-limit")
        }
        var normalized = html
        records.sortedByDescending { it.sourceStartUtf16 }.forEach { record ->
            val alt = record.altText.orEmpty()
                .replace("&", "&amp;").replace("\"", "&quot;")
                .replace("<", "&lt;").replace(">", "&gt;")
            val imageTag = if (alt.isEmpty()) {
                "<img src=\"\${record.source}\" />"
            } else {
                "<img src=\"\${record.source}\" alt=\"\${alt}\" />"
            }
            normalized = normalized.replaceRange(record.sourceStartUtf16, record.sourceEndUtf16, imageTag)
        }
        val allowedSources = records.mapTo(HashSet()) { it.source }
        if (hasUntrustedInlineSvgImageSource(normalized, allowedSources)) {
            return InlineSvgPreparation(html, emptyList(), "html-svg-inline-source-forged")
        }
        return InlineSvgPreparation(normalized, records)
    }

    private fun hasUntrustedInlineSvgImageSource(html: String, allowedSources: Set<String>): Boolean {
        val resources = LegadoPageExternalStylesheetResolver.scanHtmlResourceTags(html) ?: return false
        return resources.asSequence()
            .filter { it.name == "img" }
            .mapNotNull { resource ->
                resource.attributes["src"]
                    ?.let { LegadoPageExternalStylesheetResolver.normalizeHtmlUrlAttribute(it) }
            }
            .any { source -> SvgUtils.isInlineSvgSource(source) && source !in allowedSources }
    }

    private fun isSafeInlineSvg(svgText: String): Boolean {
        if (svgText.length !in 1..(512 * 1024) ||
            Regex("""(?is)<!\s*(?:DOCTYPE|ENTITY)\b""").containsMatchIn(svgText)
        ) return false
        val document = runCatching { Parser.xmlParser().parseInput(svgText, "") }.getOrNull() ?: return false
        val roots = document.children()
        if (roots.size != 1) return false
        val root = roots.firstOrNull() ?: return false
        if (root.normalName() != "svg") return false
        val allowedElements = setOf(
            "svg", "g", "defs", "path", "rect", "circle", "ellipse", "line",
            "polyline", "polygon", "lineargradient", "radialgradient", "stop",
            "clippath", "mask", "title", "desc",
        )
        val allowedAttributes = setOf(
            "xmlns", "version", "id", "viewbox", "width", "height", "x", "y", "cx", "cy", "r", "rx", "ry",
            "x1", "y1", "x2", "y2", "dx", "dy", "rotate", "d", "points", "fill", "fill-rule",
            "fill-opacity", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin",
            "stroke-miterlimit", "stroke-dasharray", "stroke-dashoffset", "stroke-opacity",
            "opacity", "transform", "preserveaspectratio", "offset", "stop-color", "stop-opacity",
            "gradientunits", "gradienttransform", "spreadmethod", "clip-path", "clip-rule", "mask",
            "display", "visibility", "color", "shape-rendering", "vector-effect", "xml:space",
        )
        val elements = root.getAllElements()
        if (elements.size > 2048) return false
        for (element in elements) {
            if (element.normalName() !in allowedElements || element.attributes().size() > 32) return false
            var depth = 0
            var parent = element.parent()
            while (parent != null && parent !== document) {
                depth++
                parent = parent.parent()
            }
            if (depth > 32) return false
            for (attribute in element.attributes()) {
                val key = attribute.key.lowercase()
                val value = attribute.value
                if (key !in allowedAttributes || key.startsWith("on") ||
                    value.length > 8192 || value.any { it.code < 0x20 && it != '\n' && it != '\r' && it != '\t' }
                ) return false
                if (key == "xmlns" && value != "http://www.w3.org/2000/svg") return false
                if (value.contains("url(", ignoreCase = true)) {
                    val urls = Regex("""(?i)url\s*\(([^)]*)\)""").findAll(value).toList()
                    if (urls.isEmpty() || urls.any { match ->
                        val reference = match.groupValues[1].trim().trim('\'', '"')
                        !reference.matches(Regex("""#[A-Za-z_][A-Za-z0-9_.:-]*"""))
                    }) return false
                }
                if (key != "xmlns" &&
                    Regex("""(?i)(?:javascript:|https?:|file:|content:|data:|//)""").containsMatchIn(value)
                ) return false
                if (Regex("""(?i)(?:\\bcurrentcolor\\b|\\binherit\\b|var\\s*\\()""").containsMatchIn(value)) return false
            }
            element.childNodes().filterIsInstance<TextNode>().forEach { textNode ->
                if (textNode.getWholeText().isNotBlank() &&
                    element.normalName() !in setOf("title", "desc")
                ) return false
            }
        }
        val size = runCatching { SvgUtils.getSizeFromSvgText(svgText) }.getOrNull() ?: return false
        val validationBitmap = SvgUtils.createBitmapFromSvgText(
            svgText,
            size.width.coerceAtMost(64).coerceAtLeast(1),
            size.height.coerceAtMost(64).coerceAtLeast(1),
        ) ?: return false
        validationBitmap.recycle()
        return true
    }

    /**
     * Admit only a deliberately small, text-preserving MathML presentation subset.
     *
     * MathML token/row tags are not interpreted by Android Html.fromHtml. Normalize
     * math/mrow to neutral spans and mi to italic while keeping every tag length
     * unchanged; this preserves the original source-to-layout coordinate walk.
     * Constructs needing two-dimensional layout remain on the compatibility renderer.
     */
    private fun prepareMathMlHtml(html: String): MathMlPreparation {
        val document = Parser.htmlParser().setTrackPosition(true).parseInput(html, "")
        fun isActive(element: Element): Boolean {
            var current: Element? = element
            while (current != null) {
                if (current.normalName() == "template") return false
                if (current !== element && current.normalName() == "noscript") return false
                current = current.parent()
            }
            return true
        }
        val roots = document.getAllElements().filter { element ->
            element.normalName() == "math" && isActive(element) &&
                element.parents().none { it.normalName() == "math" }
        }
        if (roots.isEmpty()) return MathMlPreparation(html, 0)
        fun unsupported(reason: String) = MathMlPreparation(html, roots.size, reason)
        if (roots.size > 32) return unsupported("html-mathml-resource-limit")

        val allowedElements = setOf(
            "math", "mrow", "mi", "mn", "mo", "mtext", "ms",
            "msup", "msub", "mover", "munder", "mfrac", "msqrt", "mroot", "mfenced", "mphantom", "mspace",
        )
        val tokenElements = setOf("mi", "mn", "mo", "mtext", "ms")
        val structuredElements = setOf("mfrac", "msqrt", "mroot")
        val rewrites = ArrayList<Triple<Int, Int, String>>()
        var totalElements = 0
        var totalTextChars = 0
        val mathMlSpaceMetricsByElement = java.util.IdentityHashMap<Element, MathMlSpaceMetrics>()
        val mathMlFenceConfigsByElement = java.util.IdentityHashMap<Element, MathMlFenceConfig>()

        fun hasNonWhitespaceText(element: Element): Boolean =
            element.textNodes().any { it.getWholeText().isNotBlank() }

        fun hasVisibleContent(element: Element): Boolean = element.text().isNotBlank()

        fun validToken(element: Element, allowWhitespaceMtext: Boolean = false): Boolean {
            val name = element.normalName()
            if (name !in tokenElements || element.children().isNotEmpty() ||
                element.attributes().size() != 0 || element.textNodes().isEmpty()
            ) return false
            return (name == "mtext" && allowWhitespaceMtext) || hasVisibleContent(element)
        }
        fun validScriptBase(element: Element): Boolean {
            if (validToken(element)) return true
            if (element.normalName() != "mrow" || element.attributes().size() != 0 ||
                hasNonWhitespaceText(element)
            ) return false
            val children = element.children()
            return children.isNotEmpty() &&
                children.all { validToken(it, allowWhitespaceMtext = true) } &&
                children.any { hasVisibleContent(it) }
        }

        fun validExpression(
            element: Element,
            structuredDepth: Int,
            allowWhitespaceMtext: Boolean = false,
            allowMrow: Boolean = true,
        ): Boolean {
            val name = element.normalName()
            if (name in tokenElements) return validToken(element, allowWhitespaceMtext)
            if (name == "mspace") {
                if (element.children().isNotEmpty() || element.textNodes().isNotEmpty() ||
                    element.attributes().any { it.key.lowercase() !in setOf("width", "height", "depth", "linebreak") }
                ) return false
                val linebreak = element.attributes()
                    .firstOrNull { it.key.equals("linebreak", ignoreCase = true) }
                    ?.value?.trim()?.lowercase() ?: "auto"
                if (linebreak !in setOf("auto", "nobreak")) return false
                fun dimension(attribute: String): MathMlSpaceDimension? =
                    parseMathMlSpaceDimension(
                        element.attributes().firstOrNull { it.key.equals(attribute, ignoreCase = true) }?.value,
                    )
                return dimension("width") != null && dimension("height") != null && dimension("depth") != null
            }
            if (name == "mrow") {
                if (!allowMrow) return false
                val children = element.children()
                return children.isNotEmpty() && !hasNonWhitespaceText(element) &&
                    children.all {
                        validExpression(
                            it, structuredDepth, allowWhitespaceMtext = true, allowMrow = false,
                        )
                    } && children.any { hasVisibleContent(it) }
            }
            if (name == "msup" || name == "msub" || name == "mover" || name == "munder") {
                val children = element.children()
                return children.size == 2 && !hasNonWhitespaceText(element) &&
                    validScriptBase(children[0]) && validToken(children[1]) &&
                    (name == "msup" || name == "msub" || children[1].normalName() != "mo")
            }
            if (name == "mphantom") {
                val children = element.children()
                return children.size in 1..32 && !hasNonWhitespaceText(element) &&
                    children.all {
                        validExpression(it, structuredDepth, allowMrow = true)
                    } && children.any { hasVisibleContent(it) }
            }
            if (name == "mfenced") {
                val children = element.children()
                return children.size in 1..32 && !hasNonWhitespaceText(element) &&
                    children.all {
                        validExpression(it, structuredDepth, allowMrow = true)
                    } && children.any { hasVisibleContent(it) }
            }
            if (name !in structuredElements || structuredDepth >= 2 || hasNonWhitespaceText(element)) {
                return false
            }
            val children = element.children()
            val nextDepth = structuredDepth + 1
            return when (name) {
                "mfrac" -> children.size == 2 &&
                    children.all { validExpression(it, nextDepth) }
                "msqrt" -> children.isNotEmpty() &&
                    children.all { validExpression(it, nextDepth, allowWhitespaceMtext = true) } &&
                    children.any { hasVisibleContent(it) }
                "mroot" -> children.size == 2 &&
                    validExpression(children[0], nextDepth) && validToken(children[1])
                else -> false
            }
        }

        fun rewrittenTag(tag: String, sourceName: String): String? {
            val targetName = when (sourceName) {
                "math" -> "span"
                // Preserve mrow as a TagHandler boundary so grouping and separators
                // remain attached to the original operand boundary.
                else -> sourceName
            }
            val pattern = Regex(
                """^(<\s*/?\s*)""" + Regex.escape(sourceName) + """(?=[\s/>])""",
                RegexOption.IGNORE_CASE,
            )
            val match = pattern.find(tag) ?: return null
            val paddedName = targetName.padEnd(sourceName.length, ' ')
            if (paddedName.length != sourceName.length) return null
            return tag.replaceRange(match.range, match.groupValues[1] + paddedName)
        }

        for (root in roots) {
            if (root.parents().any { it.normalName() in setOf("a", "button", "svg") }) {
                return unsupported("html-mathml-interactive-wrapper-unsupported")
            }
            val elements = root.getAllElements()
            totalElements += elements.size
            if (totalElements > 2048) return unsupported("html-mathml-resource-limit")
            totalTextChars += elements.sumOf { element ->
                element.textNodes().sumOf { node -> node.getWholeText().length }
            }
            if (totalTextChars > 256 * 1024) return unsupported("html-mathml-resource-limit")
            if (root.children().isEmpty() || hasNonWhitespaceText(root) ||
                root.children().any { !validExpression(it, structuredDepth = 0) }
            ) return unsupported("html-mathml-inline-unsupported")

            val rootStartRange = root.sourceRange()
            val rootEndRange = root.endSourceRange()
            if (!rootStartRange.isTracked || rootStartRange.isImplicit ||
                !rootEndRange.isTracked || rootEndRange.isImplicit
            ) return unsupported("html-mathml-source-range-unsupported")
            val rootStart = rootStartRange.start().pos()
            val rootCloseStart = rootEndRange.start().pos()
            val rootCloseEnd = findTagEnd(html, rootCloseStart)
                ?: return unsupported("html-mathml-source-range-unsupported")
            if (rootStart !in html.indices || rootCloseEnd - rootStart > 512 * 1024) {
                return unsupported("html-mathml-resource-limit")
            }

            for (element in elements) {
                val name = element.normalName()
                if (name !in allowedElements || (element !== root && name == "math")) {
                    return unsupported("html-mathml-inline-unsupported")
                }
                if (element === root) {
                    for (attribute in element.attributes()) {
                        when (attribute.key.lowercase()) {
                            "xmlns" -> if (attribute.value != "http://www.w3.org/1998/Math/MathML") {
                                return unsupported("html-mathml-inline-unsupported")
                            }
                            "display" -> if (!attribute.value.equals("inline", ignoreCase = true)) {
                                return unsupported("html-mathml-inline-unsupported")
                            }
                            else -> return unsupported("html-mathml-inline-unsupported")
                        }
                    }
                } else if (name == "mfenced") {
                    if (element.attributes().any { it.key.lowercase() !in setOf("open", "close", "separators") }) {
                        return unsupported("html-mathml-inline-unsupported")
                    }
                    fun fenceValue(attribute: String, default: String): String? {
                        val raw = element.attributes().firstOrNull { it.key.equals(attribute, ignoreCase = true) }?.value ?: return default
                        val value = if (attribute == "separators") raw.filterNot(Char::isWhitespace) else raw
                        if (value.length > 8 || value.any { it.code < 0x20 || it.code == 0x7f || it.code in 0xD800..0xDFFF }) return null
                        return value
                    }
                    mathMlFenceConfigsByElement[element] = MathMlFenceConfig(
                        open = fenceValue("open", "(") ?: return unsupported("html-mathml-inline-unsupported"),
                        close = fenceValue("close", ")") ?: return unsupported("html-mathml-inline-unsupported"),
                        separators = fenceValue("separators", ",") ?: return unsupported("html-mathml-inline-unsupported"),
                    )
                } else if (name == "mspace") {
                    if (element.attributes().any { it.key.lowercase() !in setOf("width", "height", "depth", "linebreak") }) {
                        return unsupported("html-mathml-inline-unsupported")
                    }
                    fun dimension(attribute: String): MathMlSpaceDimension? =
                        parseMathMlSpaceDimension(
                            element.attributes().firstOrNull { it.key.equals(attribute, ignoreCase = true) }?.value,
                        )
                    val linebreak = element.attributes()
                        .firstOrNull { it.key.equals("linebreak", ignoreCase = true) }
                        ?.value?.trim()?.lowercase() ?: "auto"
                    // Forced newline and good/bad break priorities are not equivalent to
                    // Android StaticLayout's available text-break controls.
                    if (linebreak !in setOf("auto", "nobreak")) {
                        return unsupported("html-mathml-inline-unsupported")
                    }
                    val metrics = MathMlSpaceMetrics(
                        width = dimension("width") ?: return unsupported("html-mathml-inline-unsupported"),
                        height = dimension("height") ?: return unsupported("html-mathml-inline-unsupported"),
                        depth = dimension("depth") ?: return unsupported("html-mathml-inline-unsupported"),
                        linebreak = linebreak,
                    )
                    mathMlSpaceMetricsByElement[element] = metrics
                } else if (element.attributes().size() != 0) {
                    return unsupported("html-mathml-inline-unsupported")
                }
                if (name in tokenElements &&
                    (element.children().isNotEmpty() || element.textNodes().isEmpty())
                ) {
                    return unsupported("html-mathml-inline-unsupported")
                }
                if (element.childNodes().any { it !is Element && it !is TextNode && it !is Comment }) {
                    return unsupported("html-mathml-inline-unsupported")
                }
                if (element.textNodes().any { node ->
                        node.getWholeText().any { char ->
                            char.code == 0 || (char.code < 0x20 && char !in listOf('\t', '\n', '\r', '\u000C'))
                        }
                    }
                ) return unsupported("html-mathml-inline-unsupported")

                if (name == "mspace") {
                    val startRange = element.sourceRange()
                    if (!startRange.isTracked || startRange.isImplicit) {
                        return unsupported("html-mathml-source-range-unsupported")
                    }
                    val openStart = startRange.start().pos()
                    if (openStart !in html.indices) return unsupported("html-mathml-source-range-unsupported")
                    val openEnd = findTagEnd(html, openStart)
                        ?: return unsupported("html-mathml-source-range-unsupported")
                    val endRange = element.endSourceRange()
                    if ((!endRange.isTracked || endRange.isImplicit) &&
                        !html.substring(openStart, openEnd).trimEnd().endsWith("/>")) {
                        return unsupported("html-mathml-source-range-unsupported")
                    }
                    // mspace is an empty MathML element; keep its original tag bytes intact.
                    continue
                }

                var depth = 0
                var parent = element.parent()
                while (parent != null && parent !== root.parent()) {
                    depth++
                    parent = parent.parent()
                }
                if (depth > 32) return unsupported("html-mathml-resource-limit")

                val startRange = element.sourceRange()
                val endRange = element.endSourceRange()
                if (!startRange.isTracked || startRange.isImplicit ||
                    !endRange.isTracked || endRange.isImplicit
                ) return unsupported("html-mathml-source-range-unsupported")
                val openStart = startRange.start().pos()
                val openEnd = findTagEnd(html, openStart)
                    ?: return unsupported("html-mathml-source-range-unsupported")
                val closeStart = endRange.start().pos()
                val closeEnd = findTagEnd(html, closeStart)
                    ?: return unsupported("html-mathml-source-range-unsupported")
                if (openStart !in html.indices || closeStart !in html.indices ||
                    !html.substring(closeStart, closeEnd).trimStart().startsWith("</", ignoreCase = true)
                ) return unsupported("html-mathml-source-range-unsupported")

                val opening = html.substring(openStart, openEnd)
                val closing = html.substring(closeStart, closeEnd)
                val rewrittenOpening = rewrittenTag(opening, name)
                    ?: return unsupported("html-mathml-source-range-unsupported")
                val rewrittenClosing = rewrittenTag(closing, name)
                    ?: return unsupported("html-mathml-source-range-unsupported")
                if (rewrittenOpening.length != openEnd - openStart ||
                    rewrittenClosing.length != closeEnd - closeStart
                ) return unsupported("html-mathml-source-range-unsupported")
                if (rewrittenOpening != opening) rewrites += Triple(openStart, openEnd, rewrittenOpening)
                if (rewrittenClosing != closing) rewrites += Triple(closeStart, closeEnd, rewrittenClosing)
            }
        }

        var normalized = html
        rewrites.sortedByDescending { it.first }.forEach { (start, end, replacement) ->
            normalized = normalized.replaceRange(start, end, replacement)
        }
        val orderedSpaceMetrics = document.getAllElements()
            .filter { it.normalName() == "mspace" }
            .map { mathMlSpaceMetricsByElement[it] }
        val orderedFenceConfigs = document.getAllElements()
            .filter { it.normalName() == "mfenced" }
            .map { mathMlFenceConfigsByElement[it] }
        return MathMlPreparation(normalized, roots.size, spaceMetrics = orderedSpaceMetrics, fenceConfigs = orderedFenceConfigs)
    }

    /** Resolve supported inline/embedded e-book CSS without changing visible UTF-16 anchors. */
    private fun hasActivePreElement(html: String): Boolean {
        val document = Parser.htmlParser().parseInput(html, "")
        return document.getAllElements().any { element ->
            if (element.normalName() != "pre") return@any false
            var current: Element? = element
            while (current != null) {
                val name = current.normalName()
                if (name == "template" || name == "svg" || name == "math" ||
                    (current !== element && name == "noscript")
                ) return@any false
                current = current.parent()
            }
            true
        }
    }

    private fun prepareRubyHtml(html: String): RubyPreparation {
        val document = Parser.htmlParser().setTrackPosition(true).parseInput(html, "")
        fun isActive(element: Element): Boolean {
            var current: Element? = element
            while (current != null) {
                if (current.normalName() == "template") return false
                if (current !== element && current.normalName() == "noscript") return false
                current = current.parent()
            }
            return true
        }
        fun hasExplicitRange(element: Element): Boolean {
            val start = element.sourceRange()
            val end = element.endSourceRange()
            return start.isTracked && !start.isImplicit && end.isTracked && !end.isImplicit
        }
        fun hasOnlyNativeRubyDefaults(element: Element): Boolean {
            val attributes = element.attributes()
            if (attributes.size() == 0) return true
            if (attributes.size() != 1 || !attributes.hasKey("style")) return false
            val declarations = parseCssDeclarations(attributes["style"].orEmpty())
            return declarations.isNotEmpty() && declarations.all { (property, declaration) ->
                when (property.lowercase()) {
                    "ruby-position" -> declaration.value.equals("over", ignoreCase = true)
                    "ruby-align" -> declaration.value.equals("center", ignoreCase = true)
                    else -> false
                }
            }
        }
        val active = document.getAllElements().filter(::isActive)
        val roots = active.filter { element ->
            element.normalName() == "ruby" &&
                element.parents().none { it.normalName() == "ruby" && isActive(it) }
        }
        val annotations = active.filter { it.normalName() == "rt" || it.normalName() == "rp" }
        fun unsupported() = RubyPreparation(roots.size, "html-ruby-structure-unsupported")
        if (roots.size > 128) return RubyPreparation(roots.size, "html-ruby-resource-limit")
        if (annotations.any { node -> node.parents().none { it.normalName() == "ruby" && isActive(it) } }) return unsupported()
        var nativeRootCount = 0
        for (root in roots) {
            if (!hasOnlyNativeRubyDefaults(root) || !hasExplicitRange(root)) return unsupported()
            val baseText = StringBuilder()
            var annotationCount = 0
            var annotationText = ""
            var seenRubyParenthesis = false
            var seenAnnotation = false
            var parenthesisCount = 0
            for (node in root.childNodes()) {
                when (node) {
                    is TextNode -> {
                        val value = node.getWholeText()
                        if (seenAnnotation && value.isNotBlank()) return unsupported()
                        if (seenRubyParenthesis && !seenAnnotation && value.isNotBlank()) return unsupported()
                        if (!seenRubyParenthesis && !seenAnnotation) baseText.append(value)
                    }
                    is Element -> when (node.normalName()) {
                        "rb" -> {
                            if (seenRubyParenthesis || seenAnnotation || !hasOnlyNativeRubyDefaults(node) ||
                                !hasExplicitRange(node) || node.childNodes().any { it !is TextNode && it !is Comment }
                            ) return unsupported()
                            baseText.append(node.text())
                        }
                        "rp" -> {
                            if (!hasOnlyNativeRubyDefaults(node) || ++parenthesisCount > 2 ||
                                !hasExplicitRange(node) || node.childNodes().any { it !is TextNode && it !is Comment }
                            ) return unsupported()
                            seenRubyParenthesis = true
                        }
                        "rt" -> {
                            if (seenAnnotation || !hasOnlyNativeRubyDefaults(node) || !hasExplicitRange(node) ||
                                node.childNodes().any { it !is TextNode && it !is Comment }
                            ) return unsupported()
                            annotationCount++
                            annotationText = node.text()
                            seenAnnotation = true
                        }
                        else -> return unsupported()
                    }
                    is Comment -> Unit
                    else -> return unsupported()
                }
            }
            if (annotationCount == 0) {
                if (parenthesisCount > 0) return unsupported()
                continue
            }
            if (annotationCount != 1 || baseText.isBlank() || annotationText.isBlank() ||
                baseText.length > 256 || annotationText.length > 256
            ) return unsupported()
            nativeRootCount++
        }
        return RubyPreparation(nativeRootCount)
    }

    /** Rename ruby tags to same-length unknown TagSoup names so Html.TagHandler owns them. */
    private fun rewriteRubyTagNamesForTagSoup(html: String): String {
        val document = Parser.htmlParser().setTrackPosition(true).parseInput(html, "")
        fun isActive(element: Element): Boolean {
            var current: Element? = element
            while (current != null) {
                if (current.normalName() == "template") return false
                if (current !== element && current.normalName() == "noscript") return false
                current = current.parent()
            }
            return true
        }
        val replacements = ArrayList<Pair<IntRange, String>>()
        fun addTagName(tagStart: Int, alias: String) {
            val tagEnd = findTagEnd(html, tagStart) ?: return
            val raw = html.substring(tagStart, tagEnd)
            var cursor = 1
            while (cursor < raw.length && raw[cursor].isWhitespace()) cursor++
            if (cursor < raw.length && raw[cursor] == '/') cursor++
            while (cursor < raw.length && raw[cursor].isWhitespace()) cursor++
            val nameStart = cursor
            while (cursor < raw.length && (raw[cursor].isLetterOrDigit() || raw[cursor] == '-' || raw[cursor] == ':')) cursor++
            if (cursor > nameStart && cursor - nameStart == alias.length) {
                replacements += (tagStart + nameStart until tagStart + cursor) to alias
            }
        }
        document.getAllElements().filter(::isActive).forEach { element ->
            val name = element.normalName()
            val alias = when (name) { "ruby" -> "rbyx"; "rb" -> "rz"; "rt" -> "rx"; "rp" -> "ry"; else -> null } ?: return@forEach
            if (name != "ruby" && element.parents().none { it.normalName() == "ruby" && isActive(it) }) return@forEach
            val start = element.sourceRange()
            val end = element.endSourceRange()
            if (!start.isTracked || start.isImplicit || !end.isTracked || end.isImplicit) return@forEach
            addTagName(start.start().pos(), alias)
            addTagName(end.start().pos(), alias)
        }
        var result = html
        replacements.sortedByDescending { it.first.first }.forEach { (range, alias) ->
            result = result.replaceRange(range.first, range.last + 1, alias)
        }
        return result
    }

    private fun normalizeHtmlCss(
        html: String,
        density: Float,
        externalStylesheets: Map<String, String>,
        cssTypefaces: Map<String, android.graphics.Typeface>,
        additionalCss: String,
    ): NormalizedHtml {
        val inlineSvg = prepareInlineSvgHtml(html)
        val mathMl = prepareMathMlHtml(inlineSvg.html)
        val ruby = prepareRubyHtml(mathMl.html)
        val sourceHtml = mathMl.html
        val htmlResources = LegadoPageExternalStylesheetResolver.scanHtmlResourceTags(sourceHtml)
            ?: return NormalizedHtml(sourceHtml, "html-css-resource-syntax-unsupported", inlineSvg.records, mathMl.spaceMetrics)
        // Safe inline SVG images and a bounded text-only MathML presentation subset
        // enter Canvas; unsupported foreign-content remains fail-closed and is surfaced as unsupported.
        var unsupportedReason: String? = inlineSvg.unsupportedReason ?: mathMl.unsupportedReason ?: ruby.unsupportedReason
        fun normalizeRubyForTagSoup(value: String): String =
            if (ruby.rootCount > 0 && ruby.unsupportedReason == null && unsupportedReason == null) {
                rewriteRubyTagNamesForTagSoup(value)
            } else value
        val cssParts = ArrayList<String>()
        htmlResources.forEach { resource ->
            when (resource.name) {
                "style" -> if (resource.isActiveDocumentResource) {
                    val rawCss = resource.content
                    if (rawCss == null) {
                        unsupportedReason = unsupportedReason ?: "html-inline-stylesheet-content-unavailable"
                    } else {
                        val media = resource.attributes["media"]
                        val key = LegadoPageExternalStylesheetResolver.inlineStylesheetKey(rawCss, media)
                        cssParts += externalStylesheets[key] ?: rawCss
                    }
                }
                "link" -> if (LegadoPageExternalStylesheetResolver.isStylesheetLink(resource.openingTag)) {
                    val href = LegadoPageExternalStylesheetResolver.stylesheetHref(resource.openingTag)
                    val css = href?.let(externalStylesheets::get)
                    if (css == null) unsupportedReason = unsupportedReason ?: "html-external-stylesheet-unavailable"
                    else cssParts += css
                }
            }
        }
        if (additionalCss.isNotBlank()) cssParts += additionalCss
        val rawCssText = cssParts.joinToString("\n")
        if (inlineSvg.records.isNotEmpty() && rawCssText.isNotBlank()) {
            unsupportedReason = unsupportedReason ?: "html-svg-css-cascade-unsupported"
        }
        if (mathMl.rootCount > 0 && rawCssText.isNotBlank()) {
            unsupportedReason = unsupportedReason ?: "html-mathml-css-cascade-unsupported"
        }
        val (cssText, commentsComplete) = stripCssComments(rawCssText)
        if (!commentsComplete) unsupportedReason = unsupportedReason ?: "html-css-comment-syntax-unsupported"
        val (mediaExpandedCss, mediaError) = expandSupportedMediaRules(cssText)
        if (mediaError != null) unsupportedReason = unsupportedReason ?: mediaError
        val (cssWithoutFontFaces, fontFacesComplete) = stripCssFontFaceRules(mediaExpandedCss)
        if (!fontFacesComplete) {
            unsupportedReason = unsupportedReason ?: "html-css-font-face-unsupported"
        }
        if (Regex("""(?is)@(?:import|supports)\b""").containsMatchIn(cssWithoutFontFaces)) {
            unsupportedReason = unsupportedReason ?: "html-css-at-rule-unsupported"
        }
        val effectiveCssText = cssWithoutFontFaces
        val rules = ArrayList<CssRule>()
        // HTML's user-agent stylesheet gives <pre> white-space:pre. Author rules
        // retain precedence through specificity, source order, importance and inline style.
        if (hasActivePreElement(html)) {
            val preSelector = parseCssSelector("pre")
                ?: return NormalizedHtml(html, "html-css-pre-default-selector-unsupported",
                    inlineSvg.records, mathMl.spaceMetrics)
            rules += CssRule(
                preSelector, listOf("white-space" to CssDeclaration("pre", important = false)), -1,
            )
        }
        var order = 0
        val (ruleBlocks, rulesComplete) = parseCssRuleBlocks(effectiveCssText)
        if (!rulesComplete) unsupportedReason = unsupportedReason ?: "html-css-rule-syntax-unsupported"
        if (ruby.rootCount > 0 && ruleBlocks.any { block ->
                val targetsRuby = Regex("""(?i)(?:^|[,\s>+~])(?:ruby|rt|rp|rb|\*)(?=$|[\s.#:\[>+~,*])|:not\(|:has\(|:(?:first|last|only|nth)-(?:last-)?(?:child|of-type)\b|:empty\b""")
                    .containsMatchIn(block.selectorText)
                val declarations = parseCssDeclarations(block.declarationsText)
                targetsRuby && (declarations.isEmpty() || declarations.any { (property, declaration) ->
                    when (property.lowercase()) {
                        "ruby-position" -> !declaration.value.equals("over", ignoreCase = true)
                        "ruby-align" -> !declaration.value.equals("center", ignoreCase = true)
                        else -> true
                    }
                })
            }
        ) unsupportedReason = unsupportedReason ?: "html-ruby-css-cascade-unsupported"
        ruleBlocks.forEach { block ->
            if (block.selectorText.startsWith("@")) {
                unsupportedReason = unsupportedReason ?: "html-css-at-rule-unsupported"
                return@forEach
            }
            val declarations = parseCssDeclarations(block.declarationsText)
            val declarationCount = splitCssTopLevel(block.declarationsText, ';').count { it.isNotBlank() }
            if (declarationCount != declarations.size) {
                unsupportedReason = unsupportedReason ?: "html-css-declaration-syntax-unsupported"
            }
            splitCssTopLevel(block.selectorText, ',').forEach { rawSelector ->
                val selector = parseCssSelector(rawSelector)
                if (selector == null) {
                    if (rawSelector.isNotBlank()) unsupportedReason = unsupportedReason ?: "html-css-selector-unsupported"
                } else if (declarations.isNotEmpty()) rules += CssRule(selector, declarations, order++)
            }
        }
        // Remove raw-text bodies from the Spanned input, but collect CSS only from
        // active-document style elements above. Descending offsets keep every range
        // anchored to the original document and never rewrite tag-shaped text inside
        // comments or raw-text content.
        var normalizedHtml = mathMl.html
        htmlResources.asSequence()
            .filter { it.name == "style" || it.name == "script" }
            .sortedByDescending { it.contentStart ?: -1 }
            .forEach { resource ->
                val start = resource.contentStart ?: return@forEach
                val end = resource.contentEnd ?: return@forEach
                if (start in 0..end && end <= normalizedHtml.length) {
                    normalizedHtml = normalizedHtml.removeRange(start, end)
                } else {
                    unsupportedReason = unsupportedReason ?: "html-css-resource-range-invalid"
                }
            }
        // Use tokenizer-confirmed active element attributes. Regex checks over the
        // source also see tag-shaped text inside comments and other inert subtrees,
        // which can spuriously enter the CSS pass or mark an otherwise supported document as unsupported.
        val activeElements = htmlResources.filter { it.isActiveDocumentResource }
        val hasInlineStyle = activeElements.any { !it.attributes["style"].isNullOrBlank() }
        if (inlineSvg.records.isNotEmpty() && hasInlineStyle) {
            unsupportedReason = unsupportedReason ?: "html-svg-css-cascade-unsupported"
        }
        if (mathMl.rootCount > 0 && hasInlineStyle) {
            unsupportedReason = unsupportedReason ?: "html-mathml-css-cascade-unsupported"
        }
        val hasClassOrId = activeElements.any {
            "class" in it.attributes || "id" in it.attributes
        }
        val removedRawTextRanges = htmlResources.asSequence()
            .filter { it.name == "style" || it.name == "script" }
            .mapNotNull { resource ->
                val start = resource.contentStart
                val end = resource.contentEnd
                if (start != null && end != null && start <= end) start to end else null
            }
            .toList()
        val cssPrepass = buildCssElementFacts(html, removedRawTextRanges)
        val elementFacts = cssPrepass.facts
        if (rules.isEmpty() && !hasInlineStyle) {
            if (hasClassOrId && cssText.isBlank()) unsupportedReason = unsupportedReason ?: "html-class-without-embedded-css"
            return NormalizedHtml(
            normalizeRubyForTagSoup(normalizedHtml), unsupportedReason, inlineSvg.records,
            mathMl.spaceMetrics, mathMl.fenceConfigs,
        )
        }
        data class StyledFrame(val tag: String, val wrapper: String?, val afterMarkup: (() -> String?)?)
        val frames = ArrayList<StyledFrame>()
        val ancestors = ArrayList<CssElement>()
        // Counter and quote scopes mirror the open HTML element stack.
        val counterScopes = arrayListOf(mutableMapOf<String, Int>())
        val quoteScopes = arrayListOf<List<Pair<String, String>>?>(DEFAULT_CSS_QUOTES)
        var quoteDepth = 0
        fun counterValues(name: String): List<Int> = counterScopes.mapNotNull { it[name] }
        fun currentQuotes(): List<Pair<String, String>> =
            quoteScopes.lastOrNull { it != null } ?: DEFAULT_CSS_QUOTES
        fun applyCounterDirectives(declarations: Map<String, CssDeclaration>) {
            declarations["counter-reset"]?.value?.let { value ->
                val parsed = parseCssCounterDirective(value, defaultValue = 0)
                if (parsed == null) unsupportedReason = unsupportedReason ?: "html-css-counter-unsupported"
                else parsed.forEach { (counter, initial) -> counterScopes.last()[counter] = initial }
            }
            declarations["counter-increment"]?.value?.let { value ->
                val parsed = parseCssCounterDirective(value, defaultValue = 1)
                if (parsed == null) unsupportedReason = unsupportedReason ?: "html-css-counter-unsupported"
                else parsed.forEach { (counter, amount) ->
                    val target = counterScopes.indexOfLast { counter in it }.takeIf { it >= 0 }
                        ?: counterScopes.lastIndex
                    val next = (counterScopes[target][counter] ?: 0).toLong() + amount.toLong()
                    if (next !in -1_000_000_000L..1_000_000_000L) {
                        unsupportedReason = unsupportedReason ?: "html-css-counter-unsupported"
                    } else counterScopes[target][counter] = next.toInt()
                }
            }
            declarations["counter-set"]?.value?.let { value ->
                val parsed = parseCssCounterDirective(value, defaultValue = 0)
                if (parsed == null) unsupportedReason = unsupportedReason ?: "html-css-counter-unsupported"
                else parsed.forEach { (counter, nextValue) ->
                    val target = counterScopes.indexOfLast { counter in it }.takeIf { it >= 0 }
                        ?: counterScopes.lastIndex
                    counterScopes[target][counter] = nextValue
                }
            }
        }
        fun resolveQuoteAction(action: String): String? {
            val pairs = currentQuotes()
            return when (action) {
                "open-quote" -> {
                    val result = pairs.getOrNull(quoteDepth.coerceAtMost((pairs.size - 1).coerceAtLeast(0)))?.first.orEmpty()
                    quoteDepth++
                    result
                }
                "close-quote" -> {
                    if (quoteDepth > 0) quoteDepth--
                    pairs.getOrNull(quoteDepth.coerceAtMost((pairs.size - 1).coerceAtLeast(0)))?.second.orEmpty()
                }
                "no-open-quote" -> { quoteDepth++; "" }
                "no-close-quote" -> { if (quoteDepth > 0) quoteDepth--; "" }
                else -> null
            }
        }
        var elementIndex = 0
        fun pseudoMarkup(
            element: CssElement, pseudo: String, index: Int, elementAncestors: List<CssElement>,
        ): String? {
            val matching = rules.asSequence()
                .filter { it.selector.pseudoElement == pseudo && it.selector.matches(elementAncestors, element) }
                .sortedWith(compareBy<CssRule> { it.selector.specificity }.thenBy { it.order })
                .toList()
            if (matching.isEmpty()) return null
            val merged = linkedMapOf<String, CssDeclaration>()
            matching.forEach { rule ->
                rule.declarations.forEach { (property, declaration) ->
                    val old = merged[property]
                    if (old == null || !old.important || declaration.important) merged[property] = declaration
                }
            }
            val content = merged["content"]?.value ?: return null
            counterScopes += mutableMapOf()
            quoteScopes += null
            try {
                applyCounterDirectives(merged)
                merged["quotes"]?.value?.let { value ->
                    val parsed = parseCssQuotes(value)
                    if (parsed == null) unsupportedReason = unsupportedReason ?: "html-css-quotes-unsupported"
                    else quoteScopes[quoteScopes.lastIndex] = parsed
                }
                val generated = parseCssContent(content, element.attributes, ::counterValues, ::resolveQuoteAction)
                if (generated == null) {
                    unsupportedReason = unsupportedReason ?: "html-css-pseudo-content-unsupported"
                    return null
                }
                if (generated.isEmpty()) return null
                val visualProperties = setOf(
                    "content", "counter-reset", "counter-increment", "counter-set", "quotes",
                )
                val styleValue = merged.filterKeys { it !in visualProperties }.entries.joinToString("; ") { (property, declaration) ->
                    property + ": " + declaration.value + if (declaration.important) " !important" else ""
                }
                val wrapper = styleValue.takeIf { it.isNotBlank() }?.let { cssSpanTag(it, density, cssTypefaces) }
                if (styleValue.isNotBlank() && wrapper == null) {
                    unsupportedReason = unsupportedReason ?: "html-css-pseudo-style-unsupported"
                    return null
                }
                val escaped = escapeHtmlText(generated)
                val inner = if (wrapper == null) escaped else "<$wrapper>$escaped</$wrapper>"
                val syntheticTag = syntheticTagName(index, pseudo)
                return "<$syntheticTag>$inner</$syntheticTag>"
            } finally {
                if (counterScopes.size > 1) counterScopes.removeAt(counterScopes.lastIndex)
                if (quoteScopes.size > 1) quoteScopes.removeAt(quoteScopes.lastIndex)
            }
        }
        val output = StringBuilder(normalizedHtml.length + 160)
        val siblingCounters = ArrayList<CssSiblingCounter>()
        val rootCounter = CssSiblingCounter()
        val voidTags = setOf("area", "base", "br", "col", "embed", "hr", "img", "input",
            "link", "meta", "param", "source", "track", "wbr")
        fun closeFramesThrough(index: Int) {
            while (frames.size > index) {
                val frame = frames.removeAt(frames.lastIndex)
                frame.afterMarkup?.invoke()?.let(output::append)
                frame.wrapper?.let { output.append("</").append(it).append('>') }
                if (counterScopes.size > 1) counterScopes.removeAt(counterScopes.lastIndex)
                if (quoteScopes.size > 1) quoteScopes.removeAt(quoteScopes.lastIndex)
            }
        }
        var cursor = 0
        while (cursor < normalizedHtml.length) {
            val open = normalizedHtml.indexOf('<', cursor)
            if (open < 0) {
                output.append(normalizedHtml, cursor, normalizedHtml.length)
                break
            }
            output.append(normalizedHtml, cursor, open)
            val end = findTagEnd(normalizedHtml, open)
            if (end == null) {
                output.append(normalizedHtml[open])
                cursor = open + 1
                continue
            }
            // Only transform tags identified by the HTML5 tree builder as active HTML.
            // Markup-shaped text in comments, raw-text, template, and foreign subtrees
            // must remain byte-for-byte unchanged and must not affect CSS matching.
            val isActiveStartTag = open in cssPrepass.activeStartOffsets
            val isActiveEndTag = open in cssPrepass.activeEndOffsets
            if (!isActiveStartTag && !isActiveEndTag) {
                output.append(normalizedHtml[open])
                cursor = open + 1
                continue
            }
            val tag = normalizedHtml.substring(open, end)
            val name = tagName(tag)
            if (tag.startsWith("<!") || tag.startsWith("<?") || name.isEmpty()) {
                output.append(tag)
            } else if (tag.startsWith("</")) {
                val frameIndex = frames.indexOfLast { it.tag.equals(name, ignoreCase = true) }
                if (frameIndex >= 0) closeFramesThrough(frameIndex)
                output.append(tag)
                val ancestorIndex = ancestors.indexOfLast { it.tag.equals(name, ignoreCase = true) }
                if (ancestorIndex >= 0) {
                    while (ancestors.size > ancestorIndex) {
                        ancestors.removeAt(ancestors.lastIndex)
                        siblingCounters.removeAt(siblingCounters.lastIndex)
                    }
                }
            } else {
                if (name.equals("p", ignoreCase = true)) {
                    val openParagraph = ancestors.indexOfLast { it.tag.equals("p", ignoreCase = true) }
                    if (openParagraph >= 0) {
                        val frameIndex = frames.indexOfLast { it.tag.equals("p", ignoreCase = true) }
                        if (frameIndex >= 0) closeFramesThrough(frameIndex)
                        while (ancestors.size > openParagraph) {
                            ancestors.removeAt(ancestors.lastIndex)
                            siblingCounters.removeAt(siblingCounters.lastIndex)
                        }
                    }
                }
                val attributes = parseCssAttributes(tag)
                val currentElementIndex = ++elementIndex
                // Reconcile with the HTML5 tree's actual parent, including implicit closures.
                val currentFacts = elementFacts[open]
                val expectedParentStart = currentFacts?.parentSourceStart
                if (currentFacts?.hasImplicitParent == true && ancestors.isNotEmpty()) {
                    unsupportedReason = unsupportedReason ?: "html-css-implicit-parent-unsupported"
                }
                val expectedAncestorCount = if (expectedParentStart == null) 0 else {
                    ancestors.indexOfLast { it.sourceStart == expectedParentStart }
                        .let { if (it >= 0) it + 1 else 0 }
                }
                if (ancestors.size > expectedAncestorCount) {
                    closeFramesThrough(expectedAncestorCount)
                    while (ancestors.size > expectedAncestorCount) {
                        ancestors.removeAt(ancestors.lastIndex)
                        siblingCounters.removeAt(siblingCounters.lastIndex)
                    }
                }
                val parentCounter = siblingCounters.lastOrNull() ?: rootCounter
                val (childIndex, typeIndex) = parentCounter.next(name)
                val facts = elementFacts[open]
                val element = CssElement(
                    tag = name, sourceStart = open, id = attributes["id"],
                    classes = attributes["class"]?.let { LegadoPageExternalStylesheetResolver.splitHtmlSpaceSeparatedTokens(it).toSet() }.orEmpty(),
                    attributes = attributes, childIndex = childIndex, typeIndex = typeIndex,
                    siblingCount = facts?.siblingCount ?: childIndex,
                    typeSiblingCount = facts?.typeSiblingCount ?: typeIndex,
                    isEmpty = facts?.isEmpty ?: false,
                    previousSibling = parentCounter.previousSibling(),
                )
                parentCounter.add(element)
                val styledTag = applyCssRulesToTag(tag, rules, ancestors, element)
                val styleValue = attribute(styledTag, "style")
                counterScopes += mutableMapOf()
                quoteScopes += null
                val declarations = styleValue?.let(::parseCssDeclarations).orEmpty()
                val declarationMap = declarations.associate { it.first to it.second }
                val inheritedFontStyle = ancestors.lastOrNull()?.computedFontStyle ?: "normal"
                val computedFontStyle = declarationMap["font-style"]?.value?.trim()?.lowercase()
                    ?: inheritedFontStyle
                element.computedFontStyle = computedFontStyle
                val blockElement = name.lowercase() in CSS_BLOCK_TAGS
                val hasBoxInsetDeclarations = declarationMap.keys.any { it in CSS_BLOCK_INSET_PROPERTIES }
                val boxInsetSpec = if (hasBoxInsetDeclarations) parseCssSpanSpec(styleValue.orEmpty(), density) else null
                val hasBlockInsetGeometry = boxInsetSpec?.let {
                    it.leftInsetPx != null || it.topInsetPx != null ||
                        it.bottomInsetPx != null || it.rightInsetPx != null
                } == true
                if (("text-indent" in declarationMap || hasBlockInsetGeometry) && !blockElement
                ) unsupportedReason = unsupportedReason ?: "html-css-block-inset-inline-unsupported"
                if (declarationMap["text-align"]?.value?.equals("justify", ignoreCase = true) == true && !blockElement) {
                    unsupportedReason = unsupportedReason ?: "html-css-justify-inline-unsupported"
                }
                applyCounterDirectives(declarationMap)
                declarationMap["quotes"]?.value?.let { value ->
                    val parsed = parseCssQuotes(value)
                    if (parsed == null) unsupportedReason = unsupportedReason ?: "html-css-quotes-unsupported"
                    else quoteScopes[quoteScopes.lastIndex] = parsed
                }
                val visualDeclarations = declarations.filterNot {
                    it.first == "counter-reset" || it.first == "counter-increment" ||
                        it.first == "counter-set" || it.first == "quotes"
                }.toMutableList()
                // font-style is inherited independently from font-family. When a child
                // changes only its family, materialize an inherited oblique value on the
                // child's span so the @font-face resolver selects that family's oblique
                // face (or synthesizes the same angle) instead of reusing the parent's
                // slant on the child's normal face.
                if ("font-family" in declarationMap &&
                    "font-style" !in declarationMap &&
                    inheritedFontStyle.startsWith("oblique")
                ) {
                    visualDeclarations += "font-style" to CssDeclaration(inheritedFontStyle, false)
                }
                val visualStyle = visualDeclarations.joinToString("; ") { (property, declaration) ->
                    property + ": " + declaration.value + if (declaration.important) " !important" else ""
                }
                val wrapper = visualStyle.takeIf { it.isNotBlank() }?.let { cssSpanTag(it, density, cssTypefaces, name) }
                if (visualStyle.isNotBlank() && wrapper == null) {
                    unsupportedReason = unsupportedReason ?: "html-css-property-unsupported"
                }
                val isVoid = name.lowercase() in voidTags || tag.endsWith("/>")
                val elementAncestors = ancestors.toList()
                val beforeMarkup = pseudoMarkup(element, "before", currentElementIndex, elementAncestors)
                val afterMarkup = if (isVoid) pseudoMarkup(element, "after", currentElementIndex, elementAncestors) else null
                if (wrapper != null && isVoid) unsupportedReason = unsupportedReason ?: "html-css-void-element-unsupported"
                if (isVoid && (beforeMarkup != null || afterMarkup != null)) {
                    unsupportedReason = unsupportedReason ?: "html-css-pseudo-void-element-unsupported"
                }
                val outputTag = if (wrapper != null && !isVoid) removeStyleAttribute(styledTag) else styledTag
                output.append(outputTag)
                if (wrapper != null && !isVoid) output.append('<').append(wrapper).append('>')
                if (!isVoid) {
                    beforeMarkup?.let(output::append)
                    frames += StyledFrame(name, wrapper, { pseudoMarkup(element, "after", currentElementIndex, elementAncestors) })
                    ancestors += element
                    siblingCounters += CssSiblingCounter()
                } else {
                    if (counterScopes.size > 1) counterScopes.removeAt(counterScopes.lastIndex)
                    if (quoteScopes.size > 1) quoteScopes.removeAt(quoteScopes.lastIndex)
                }
            }
            cursor = end
        }
        closeFramesThrough(0)
        return NormalizedHtml(
            normalizeRubyForTagSoup(output.toString()), unsupportedReason,
            inlineSvgRecords = inlineSvg.records, mathMlSpaceMetrics = mathMl.spaceMetrics,
            mathMlFenceConfigs = mathMl.fenceConfigs,
        )
    }

    private data class CssSpanSpec(
        val color: Int? = null, val backgroundColor: Int? = null, val fontFamily: String? = null,
        val bold: Boolean? = null, val fontWeight: Int? = null, val italic: Boolean? = null,
        val obliqueAngleDegrees: Float? = null, val obliqueSpecified: Boolean = false,
        val absoluteSizePx: Int? = null,
        val relativeSize: Float? = null, val letterSpacingPx: Float? = null, val letterSpacingEm: Float? = null,
        val wordSpacingPx: Float? = null, val wordSpacingEm: Float? = null,
        val lineHeightPx: Int? = null, val lineHeightMultiplier: Float? = null,
        val lineHeightSpecified: Boolean = false, val verticalAlign: String? = null, val fontFeatureSettings: String? = null,
        val textIndentPx: Int? = null, val textIndentEm: Float? = null,
        val textIndentPercent: Float? = null, val textIndentHanging: Boolean = false,
        val whiteSpaceMode: String? = null,
        val tabSizeSpaces: Int? = null,
        val wordBreakNormalSpecified: Boolean = false,
        val overflowWrapNormalSpecified: Boolean = false,
        val directionLtrSpecified: Boolean = false,
        val hyphensManualSpecified: Boolean = false,
        val noOpDefaults: Set<String> = emptySet(),
        val leftInsetPx: Int? = null, val topInsetPx: Int? = null, val bottomInsetPx: Int? = null,
        val rightInsetPx: Int? = null,
        val underline: Boolean = false, val strikeThrough: Boolean = false, val overline: Boolean = false,
        val decorationColor: Int? = null, val decorationColorSpecified: Boolean = false,
        val decorationStyle: String? = null, val decorationStyleSpecified: Boolean = false,
        val decorationThicknessPx: Float? = null, val decorationThicknessFraction: Float? = null,
        val decorationThicknessSpecified: Boolean = false,
        val textUnderlineOffsetPx: Float? = null, val textUnderlineOffsetFraction: Float? = null,
        val textUnderlineOffsetSpecified: Boolean = false,
        val textShadows: List<LegadoPageCssTextShadow>? = null, val textShadowSpecified: Boolean = false,
        val hasDecoration: Boolean = false, val alignment: Layout.Alignment? = null,
        val fullJustify: Boolean = false,
    )

    private class CssTypefaceSpan(
        private val family: String?,
        private val bold: Boolean?,
        private val fontWeight: Int?,
        private val italic: Boolean?,
        private val obliqueAngleDegrees: Float?,
        private val obliqueSpecified: Boolean,
        private val cssTypefaces: Map<String, android.graphics.Typeface>,
    ) : MetricAffectingSpan() {
        private fun apply(paint: TextPaint) {
            val resolvedCustom = family?.let { name ->
                LegadoPageCssFontResolver.resolveTypefaceMatch(
                    name,
                    fontWeight ?: if (bold == true) 700 else if (bold == false) 400 else (paint.typeface ?: Typeface.DEFAULT).weight,
                    italic ?: ((paint.typeface ?: Typeface.DEFAULT).style and Typeface.ITALIC != 0),
                    obliqueAngleDegrees.takeIf { obliqueSpecified },
                    cssTypefaces,
                )
            }
            if (resolvedCustom != null) {
                paint.typeface = resolvedCustom.typeface
            } else {
                val existing = paint.typeface ?: Typeface.DEFAULT
                val base = family?.let { Typeface.create(it, Typeface.NORMAL) } ?: existing
                val requestedWeight = fontWeight ?: when (bold) {
                    true -> 700
                    false -> 400
                    null -> existing.weight
                }
                val requestedItalic = italic ?: (existing.style and Typeface.ITALIC != 0)
                paint.typeface = Typeface.create(base, requestedWeight.coerceIn(1, 1000), requestedItalic)
            }
            if (obliqueSpecified) {
                paint.textSkewX = resolvedCustom
                    ?.takeIf { it.matchedObliqueFace }
                    ?.obliqueResidualSkewX
                    ?: obliqueAngleDegrees?.let { angle ->
                        (-kotlin.math.tan(Math.toRadians(angle.toDouble()))).toFloat()
                    }
                    ?: 0f
            }
        }
        override fun updateMeasureState(textPaint: TextPaint) = apply(textPaint)
        override fun updateDrawState(textPaint: TextPaint) = apply(textPaint)
    }

    private class CssFontFeatureSpan(private val settings: String?) : MetricAffectingSpan() {
        private fun apply(textPaint: TextPaint) {
            textPaint.fontFeatureSettings = settings?.takeUnless { it == "normal" }
        }
        override fun updateMeasureState(textPaint: TextPaint) = apply(textPaint)
        override fun updateDrawState(textPaint: TextPaint) = apply(textPaint)
    }

    internal class CssRightInsetSpan(val insetPx: Int)

    private class CssBlockInsetSpan(
        private val spanStart: Int, private val spanEnd: Int,
        private val topInsetPx: Int, private val bottomInsetPx: Int,
    ) : android.text.style.LineHeightSpan {
        override fun chooseHeight(
            text: CharSequence, start: Int, end: Int, spanstartv: Int, v: Int,
            fm: android.graphics.Paint.FontMetricsInt,
        ) {
            if (start <= spanStart && end > spanStart && topInsetPx > 0) {
                fm.ascent -= topInsetPx
                fm.top -= topInsetPx
            }
            if (start < spanEnd && end >= spanEnd && bottomInsetPx > 0) {
                fm.descent += bottomInsetPx
                fm.bottom += bottomInsetPx
            }
        }
    }

    private class CssLineHeightSpan(
        private val heightPx: Int?, private val multiplier: Float?,
    ) : android.text.style.LineHeightSpan {
        override fun chooseHeight(
            text: CharSequence, start: Int, end: Int, spanstartv: Int, v: Int,
            fm: android.graphics.Paint.FontMetricsInt,
        ) {
            val originalHeight = fm.descent - fm.ascent
            val requestedHeight = heightPx ?: multiplier?.let { (originalHeight * it).roundToInt() }
                ?: return
            val difference = requestedHeight - originalHeight
            val ascentAdjustment = difference / 2
            fm.ascent -= ascentAdjustment
            fm.descent += difference - ascentAdjustment
            fm.top = minOf(fm.top, fm.ascent)
            fm.bottom = maxOf(fm.bottom, fm.descent)
        }
    }

    private class CssLetterSpacingSpan(
        private val pixels: Float?, private val em: Float?,
    ) : MetricAffectingSpan() {
        private fun apply(paint: TextPaint) {
            paint.letterSpacing = em ?: (pixels?.div(paint.textSize.takeIf { it > 0f } ?: 1f) ?: 0f)
        }
        override fun updateMeasureState(textPaint: TextPaint) = apply(textPaint)
        override fun updateDrawState(textPaint: TextPaint) = apply(textPaint)
    }

    private class CssWordSpacingSpan(
        private val pixels: Float?, private val em: Float?,
    ) : MetricAffectingSpan() {
        private fun apply(paint: TextPaint) {
            if (Build.VERSION.SDK_INT >= 29) paint.wordSpacing = em?.times(paint.textSize) ?: pixels ?: 0f
        }
        override fun updateMeasureState(textPaint: TextPaint) = apply(textPaint)
        override fun updateDrawState(textPaint: TextPaint) = apply(textPaint)
    }

    internal class CssFontSizeSpan(
        private val absoluteSizePx: Int?, private val relativeSize: Float?,
        val ownerToken: Any,
    ) : MetricAffectingSpan() {
        private fun apply(paint: TextPaint) {
            if (absoluteSizePx != null) paint.textSize = absoluteSizePx.toFloat()
            else relativeSize?.let { paint.textSize *= it }
        }
        override fun updateMeasureState(textPaint: TextPaint) = apply(textPaint)
        override fun updateDrawState(textPaint: TextPaint) = apply(textPaint)
    }

    private fun parseCssFontFamilyList(source: String): List<String>? {
        val families = ArrayList<String>()
        var tokenStart = 0
        var quote: Char? = null
        var escaped = false

        fun appendToken(end: Int): Boolean {
            val token = source.substring(tokenStart, end).trim()
            if (token.isEmpty()) return false
            val first = token.first()
            val family = if (first == '"' || first == '\'') {
                if (token.length < 2 || token.last() != first) return false
                token.substring(1, token.length - 1)
            } else {
                if (token.any { it == '"' || it == '\'' }) return false
                token
            }
            val normalized = family.trim().lowercase()
            if (normalized.isEmpty()) return false
            families += normalized
            return true
        }

        for (index in source.indices) {
            val char = source[index]
            if (quote != null) {
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
            } else {
                when (char) {
                    '"', '\'' -> quote = char
                    ',' -> {
                        if (!appendToken(index)) return null
                        tokenStart = index + 1
                    }
                }
            }
        }
        if (quote != null || escaped || !appendToken(source.length)) return null
        return families
    }

    private fun parseCssSpanSpec(
        source: String,
        density: Float,
        cssTypefaces: Map<String, android.graphics.Typeface> = emptyMap(),
    ): CssSpanSpec? {
        var color: Int? = null
        var background: Int? = null
        var family: String? = null
        var bold: Boolean? = null
        var fontWeight: Int? = null
        var italic: Boolean? = null
        var obliqueAngleDegrees: Float? = null
        var obliqueSpecified = false
        var absoluteSize: Int? = null
        var relativeSize: Float? = null
        var letterSpacingPx: Float? = null
        var letterSpacingEm: Float? = null
        var wordSpacingPx: Float? = null
        var wordSpacingEm: Float? = null
        var lineHeightPx: Int? = null
        var lineHeightMultiplier: Float? = null
        var lineHeightSpecified = false
        var verticalAlign: String? = null
        var fontFeatureSettings: String? = null
        var fontVariantCapsSpecified = false
        var fontFeatureSettingsSpecified = false
        var textIndentPx: Int? = null
        var textIndentEm: Float? = null
        var textIndentPercent: Float? = null
        var textIndentHanging = false
        var whiteSpaceMode: String? = null
        var tabSizeSpaces: Int? = null
        var wordBreakNormalSpecified = false
        var overflowWrapNormalSpecified = false
        var writingModeHorizontalTbSpecified = false
        var textTransformNoneSpecified = false
        var directionLtrSpecified = false
        var hyphensManualSpecified = false
        val noOpDefaults = linkedSetOf<String>()
        var marginLeftPx = 0
        var paddingLeftPx = 0
        var marginTopPx = 0
        var paddingTopPx = 0
        var marginBottomPx = 0
        var paddingBottomPx = 0
        var marginRightPx = 0
        var paddingRightPx = 0
        var underline = false
        var strike = false
        var overline = false
        var decorationColor: Int? = null
        var decorationColorSpecified = false
        var decorationStyle: String? = null
        var decorationStyleSpecified = false
        var decorationThicknessPx: Float? = null
        var decorationThicknessFraction: Float? = null
        var decorationThicknessSpecified = false
        var textUnderlineOffsetPx: Float? = null
        var textUnderlineOffsetFraction: Float? = null
        var textUnderlineOffsetSpecified = false
        var textShadows: List<LegadoPageCssTextShadow>? = null
        var textShadowSpecified = false
        var hasDecoration = false
        var alignment: Layout.Alignment? = null
        var fullJustify = false
        for ((property, declaration) in parseCssDeclarations(source)) {
            val value = declaration.value.trim()
            when (property) {
                "white-space" -> {
                    whiteSpaceMode = value.lowercase()
                    if (whiteSpaceMode !in setOf("normal", "pre", "pre-wrap", "pre-line", "nowrap", "break-spaces")) return null
                }
                "tab-size" -> {
                    tabSizeSpaces = value.toIntOrNull()?.takeIf { it in 1..32 } ?: return null
                }
                "word-break" -> {
                    if (!value.equals("normal", ignoreCase = true)) return null
                    wordBreakNormalSpecified = true
                }
                "overflow-wrap" -> {
                    if (!value.equals("normal", ignoreCase = true)) return null
                    overflowWrapNormalSpecified = true
                }
                "writing-mode" -> {
                    // The native page model is horizontal. Accept only the explicit CSS
                    // initial mode as a no-op; vertical/sideways modes need different
                    // line geometry and must continue through the compatibility renderer.
                    if (!value.equals("horizontal-tb", ignoreCase = true)) return null
                    writingModeHorizontalTbSpecified = true
                }
                "text-transform" -> {
                    // Explicit none is identical to the native text projection. Other
                    // transforms alter visible glyphs/source offsets and remain unsupported.
                    if (!value.equals("none", ignoreCase = true)) return null
                    textTransformNoneSpecified = true
                }
                "direction" -> {
                    // LTR is a no-op only for blocks without RTL/bidi content; the
                    // measured producer enforces that content precondition.
                    if (!value.equals("ltr", ignoreCase = true)) return null
                    directionLtrSpecified = true
                }
                "hyphens" -> {
                    // manual is the CSS initial mode. A visible soft hyphen needs
                    // discretionary line-break handling and is guarded in the producer.
                    if (!value.equals("manual", ignoreCase = true)) return null
                    hyphensManualSpecified = true
                }
                "text-orientation" -> {
                    // The native renderer supports horizontal writing-mode only;
                    // mixed has no glyph-orientation effect in that mode.
                    if (!value.equals("mixed", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "text-align-last" -> {
                    // CSS initial auto follows text-align; Canvas already applies
                    // paragraph alignment and leaves the final paragraph line un-justified.
                    if (!value.equals("auto", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "unicode-bidi" -> {
                    // normal adds no embedding/isolation state; non-normal modes
                    // require a bidi run model that the native reader does not have.
                    if (!value.equals("normal", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "text-emphasis-style" -> {
                    // CSS initial none paints no emphasis marks and does not affect metrics.
                    if (!value.equals("none", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "ruby-position" -> {
                    // The native ruby span places its annotation above the base text.
                    // Only the matching CSS over value is representable without new geometry.
                    if (!value.equals("over", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "ruby-align" -> {
                    // RubySpan centers the annotation over its base run; other alignments
                    // require annotation-specific spacing and remain on the compatibility path.
                    if (!value.equals("center", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "background-image" -> {
                    // CSS initial none contributes no image layer or geometry.
                    if (!value.equals("none", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "background-repeat" -> {
                    if (!value.equals("repeat", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "background-position" -> {
                    if (!value.equals("0% 0%", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "background-size" -> {
                    if (!value.equals("auto", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "background-attachment" -> {
                    if (!value.equals("scroll", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "background-origin" -> {
                    if (!value.equals("padding-box", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "box-shadow" -> {
                    if (!value.equals("none", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "margin" -> {
                    val insets = parseCssBoxInsetShorthandPx(value, density) ?: return null
                    marginTopPx = insets[0]
                    marginRightPx = insets[1]
                    marginBottomPx = insets[2]
                    marginLeftPx = insets[3]
                    noOpDefaults.removeAll(
                        setOf("margin-left", "margin-right", "margin-top", "margin-bottom"),
                    )
                    if (insets.all { it == 0 }) noOpDefaults += property else noOpDefaults -= property
                }
                "margin-right" -> {
                    marginRightPx = parseCssTrailingInsetPx(value, density) ?: return null
                    if (marginRightPx == 0) noOpDefaults += property else {
                        noOpDefaults -= property
                        noOpDefaults -= "margin"
                    }
                }
                "padding" -> {
                    val insets = parseCssBoxInsetShorthandPx(value, density) ?: return null
                    paddingTopPx = insets[0]
                    paddingRightPx = insets[1]
                    paddingBottomPx = insets[2]
                    paddingLeftPx = insets[3]
                    noOpDefaults.removeAll(
                        setOf("padding-left", "padding-right", "padding-top", "padding-bottom"),
                    )
                    if (insets.all { it == 0 }) noOpDefaults += property else noOpDefaults -= property
                }
                "padding-right" -> {
                    paddingRightPx = parseCssTrailingInsetPx(value, density) ?: return null
                    if (paddingRightPx == 0) noOpDefaults += property else {
                        noOpDefaults -= property
                        noOpDefaults -= "padding"
                    }
                }
                "background-clip" -> {
                    // border-box is the CSS initial clip and matches the Canvas
                    // rectangular default when no clipping geometry is requested.
                    if (!value.equals("border-box", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "border-radius" -> {
                    if (!Regex("""^0(?:px|pt|%)?$""", RegexOption.IGNORE_CASE).matches(value)) return null
                    noOpDefaults += property
                }
                "border-width" -> {
                    if (!Regex("""^0(?:px|pt)?$""", RegexOption.IGNORE_CASE).matches(value)) return null
                    noOpDefaults += property
                }
                "visibility" -> {
                    if (!value.equals("visible", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "opacity" -> {
                    if (value.toFloatOrNull() != 1f) return null
                    noOpDefaults += property
                }
                "overflow", "overflow-x", "overflow-y" -> {
                    if (!value.equals("visible", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "box-sizing" -> {
                    if (!value.equals("content-box", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "text-overflow" -> {
                    if (!value.equals("clip", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "border", "border-top", "border-right", "border-bottom", "border-left",
                "border-style", "outline", "outline-style" -> {
                    if (!value.equals("none", ignoreCase = true)) return null
                    noOpDefaults += property
                }
                "color" -> color = parseCssColor(value) ?: return null
                "background-color" -> background = parseCssColor(value) ?: return null
                "font-family" -> {
                    val candidates = parseCssFontFamilyList(value) ?: return null
                    family = candidates.firstNotNullOfOrNull { candidate ->
                        when (candidate) {
                            "sans-serif", "serif", "monospace", "cursive", "fantasy",
                            "sans-serif-condensed", "sans-serif-light", "sans-serif-medium",
                            "sans-serif-black", "casual", "serif-monospace" -> candidate
                            "system-ui" -> "sans-serif"
                            else -> candidate.takeIf { name ->
                                cssTypefaces.keys.any { it.startsWith("$name|") }
                            }
                        }
                    } ?: return null
                }
                "font-weight" -> {
                    fontWeight = when (value.lowercase()) {
                        "normal" -> 400
                        "bold" -> 700
                        else -> value.toIntOrNull()?.takeIf { it in 100..900 && it % 100 == 0 }
                            ?: return null
                    }
                    bold = fontWeight!! >= 600
                }
                "font-style" -> {
                    obliqueSpecified = true
                    when {
                        value.equals("normal", ignoreCase = true) -> {
                            italic = false
                            obliqueAngleDegrees = null
                        }
                        value.equals("italic", ignoreCase = true) -> {
                            italic = true
                            obliqueAngleDegrees = null
                        }
                        value.equals("oblique", ignoreCase = true) -> {
                            italic = false
                            obliqueAngleDegrees = 14f
                        }
                        else -> {
                            obliqueAngleDegrees = parseCssObliqueAngle(value) ?: return null
                            italic = false
                        }
                    }
                }
                "font-variant", "font-variant-caps" -> {
                    if (fontFeatureSettingsSpecified) return null
                    fontVariantCapsSpecified = true
                    fontFeatureSettings = parseCssFontVariantCaps(value) ?: return null
                }
                "font-feature-settings" -> {
                    if (fontVariantCapsSpecified) return null
                    fontFeatureSettingsSpecified = true
                    fontFeatureSettings = parseCssFontFeatureSettings(value) ?: return null
                }
                "vertical-align" -> verticalAlign = when (value.lowercase()) {
                    "baseline" -> "baseline"
                    "super" -> "super"
                    "sub" -> "sub"
                    else -> return null
                }
                "line-height" -> {
                    lineHeightSpecified = true
                    if (!value.equals("normal", ignoreCase = true)) {
                        val match = Regex("""^([0-9]+(?:\.[0-9]+)?)(px|pt|em|%)?$""", RegexOption.IGNORE_CASE)
                            .matchEntire(value) ?: return null
                        val number = match.groupValues[1].toFloatOrNull()?.takeIf {
                            it >= 0f && it <= MAX_CSS_METRIC_VALUE && it.isFinite()
                        } ?: return null
                        when (match.groupValues[2].lowercase()) {
                            "px" -> lineHeightPx = (number * density).roundToInt()
                            "pt" -> lineHeightPx = (number * 96f / 72f * density).roundToInt()
                            "em" -> lineHeightMultiplier = number.takeIf { it <= MAX_CSS_RELATIVE_SCALE } ?: return null
                            "%" -> lineHeightMultiplier = (number / 100f).takeIf { it <= MAX_CSS_RELATIVE_SCALE } ?: return null
                            "" -> lineHeightMultiplier = number.takeIf { it <= MAX_CSS_RELATIVE_SCALE } ?: return null
                            else -> return null
                        }
                    }
                }
                "letter-spacing" -> {
                    if (value.equals("normal", ignoreCase = true)) {
                        letterSpacingEm = 0f
                    } else {
                        val match = Regex("""^(-?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))(px|pt|em)?$""", RegexOption.IGNORE_CASE)
                            .matchEntire(value) ?: return null
                        val number = match.groupValues[1].toFloatOrNull()?.takeIf {
                            it.isFinite() && it >= -MAX_CSS_METRIC_VALUE && it <= MAX_CSS_METRIC_VALUE
                        } ?: return null
                        when (match.groupValues[2].lowercase()) {
                            "px" -> letterSpacingPx = number * density
                            "pt" -> letterSpacingPx = number * 96f / 72f * density
                            "em" -> letterSpacingEm = number.takeIf { it >= -MAX_CSS_RELATIVE_SCALE && it <= MAX_CSS_RELATIVE_SCALE } ?: return null
                            "" -> if (number == 0f) letterSpacingEm = 0f else return null
                            else -> return null
                        }
                    }
                }
                "word-spacing" -> {
                    if (value.equals("normal", ignoreCase = true)) {
                        wordSpacingPx = 0f
                    } else {
                        val match = Regex("""^(-?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))(px|pt|em)?$""", RegexOption.IGNORE_CASE)
                            .matchEntire(value) ?: return null
                        val number = match.groupValues[1].toFloatOrNull()?.takeIf {
                            it.isFinite() && kotlin.math.abs(it) <= MAX_CSS_METRIC_VALUE
                        } ?: return null
                        when (match.groupValues[2].lowercase()) {
                            "px" -> wordSpacingPx = number * density
                            "pt" -> wordSpacingPx = number * 96f / 72f * density
                            "em" -> wordSpacingEm = number.takeIf {
                                kotlin.math.abs(it) <= MAX_CSS_RELATIVE_SCALE
                            } ?: return null
                            "" -> if (number == 0f) wordSpacingPx = 0f else return null
                            else -> return null
                        }
                    }
                }
                "font-size" -> {
                    val match = Regex("""^([0-9]+(?:\.[0-9]+)?)(px|pt|em|%)$""", RegexOption.IGNORE_CASE)
                        .matchEntire(value) ?: return null
                    val number = match.groupValues[1].toFloatOrNull()?.takeIf {
                        it > 0f && it <= MAX_CSS_METRIC_VALUE && it.isFinite()
                    } ?: return null
                    when (match.groupValues[2].lowercase()) {
                        "px" -> absoluteSize = (number * density).roundToInt().coerceAtLeast(1)
                        "pt" -> absoluteSize = (number * 96f / 72f * density).roundToInt().coerceAtLeast(1)
                        "em" -> relativeSize = number.takeIf { it <= MAX_CSS_RELATIVE_SCALE } ?: return null
                        "%" -> relativeSize = (number / 100f).takeIf { it <= MAX_CSS_RELATIVE_SCALE } ?: return null
                    }
                }
                "text-indent" -> {
                    val tokens = splitCssWhitespaceTokens(value)
                    if (tokens.isEmpty() || tokens.size > 2 || tokens.count { it.equals("hanging", true) } > 1) return null
                    val hanging = tokens.any { it.equals("hanging", true) }
                    val dimension = tokens.singleOrNull { !it.equals("hanging", true) } ?: return null
                    val match = Regex("""^(-?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))(px|pt|em|%)?$""", RegexOption.IGNORE_CASE)
                        .matchEntire(dimension) ?: return null
                    val number = match.groupValues[1].toFloatOrNull()?.takeIf {
                        it.isFinite() && kotlin.math.abs(it) <= MAX_CSS_METRIC_VALUE
                    } ?: return null
                    textIndentHanging = hanging
                    when (match.groupValues[2].lowercase()) {
                        "px" -> {
                            textIndentPx = (number * density).roundToInt()
                            textIndentEm = null
                            textIndentPercent = null
                        }
                        "pt" -> {
                            textIndentPx = (number * 96f / 72f * density).roundToInt()
                            textIndentEm = null
                            textIndentPercent = null
                        }
                        "em" -> {
                            textIndentPx = null
                            textIndentPercent = null
                            textIndentEm = number.takeIf { kotlin.math.abs(it) <= MAX_CSS_RELATIVE_SCALE } ?: return null
                        }
                        "%" -> {
                            textIndentPx = null
                            textIndentEm = null
                            textIndentPercent = (number / 100f).takeIf { kotlin.math.abs(it) <= MAX_CSS_RELATIVE_SCALE } ?: return null
                        }
                        "" -> if (number == 0f) {
                            textIndentPx = 0
                            textIndentEm = null
                            textIndentPercent = null
                        } else return null
                        else -> return null
                    }
                }
                "margin-left", "padding-left", "margin-top", "padding-top", "margin-bottom", "padding-bottom" -> {
                    val inset = parseCssBoxInsetPx(value, density) ?: return null
                    when (property) {
                        "margin-left" -> marginLeftPx = inset
                        "padding-left" -> paddingLeftPx = inset
                        "margin-top" -> marginTopPx = inset
                        "padding-top" -> paddingTopPx = inset
                        "margin-bottom" -> marginBottomPx = inset
                        "padding-bottom" -> paddingBottomPx = inset
                    }
                    if (inset == 0) {
                        noOpDefaults += property
                    } else {
                        // A later non-zero longhand replaces this property's earlier
                        // zero-value no-op marker and overrides the shorthand value.
                        noOpDefaults -= property
                        noOpDefaults -= if (property.startsWith("margin")) "margin" else "padding"
                    }
                }
                "text-decoration-line" -> {
                    val tokens = value.lowercase()
                        .split(Regex("""[\t\n\u000C\r ]+"""))
                        .filter(String::isNotEmpty)
                    if (tokens.isEmpty() ||
                        ("none" in tokens && tokens.size != 1) ||
                        tokens.size != tokens.toSet().size ||
                        tokens.any { it !in setOf("none", "underline", "line-through", "overline") }
                    ) return null
                    hasDecoration = true
                    underline = "underline" in tokens
                    strike = "line-through" in tokens
                    overline = "overline" in tokens
                }
                "text-decoration-color" -> {
                    decorationColorSpecified = true
                    decorationColor = if (value.equals("currentColor", ignoreCase = true)) null
                        else parseCssColor(value) ?: return null
                }
                "text-decoration-style" -> {
                    decorationStyleSpecified = true
                    decorationStyle = value.lowercase().takeIf { it in setOf("solid", "double", "dotted", "dashed", "wavy") }
                        ?: return null
                }
                "text-decoration-thickness" -> {
                    decorationThicknessSpecified = true
                    decorationThicknessPx = null
                    decorationThicknessFraction = null
                    when (value.lowercase()) {
                        "auto" -> Unit
                        else -> {
                            val match = Regex("""^([0-9]+(?:\.[0-9]+)?|\.[0-9]+)(px|pt|em|%)?$""", RegexOption.IGNORE_CASE)
                                .matchEntire(value) ?: return null
                            val number = match.groupValues[1].toFloatOrNull()?.takeIf {
                                it.isFinite() && it >= 0f && it <= MAX_CSS_METRIC_VALUE
                            } ?: return null
                            when (match.groupValues[2].lowercase()) {
                                "px" -> decorationThicknessPx = number * density
                                "pt" -> decorationThicknessPx = number * 96f / 72f * density
                                "em" -> decorationThicknessFraction = number
                                    .takeIf { it <= MAX_CSS_RELATIVE_SCALE } ?: return null
                                "%" -> decorationThicknessFraction = (number / 100f)
                                    .takeIf { it <= MAX_CSS_RELATIVE_SCALE } ?: return null
                                "" -> if (number == 0f) decorationThicknessPx = 0f else return null
                                else -> return null
                            }
                        }
                    }
                }
                "text-underline-offset" -> {
                    textUnderlineOffsetSpecified = true
                    textUnderlineOffsetPx = 0f
                    textUnderlineOffsetFraction = null
                    if (!value.equals("auto", ignoreCase = true)) {
                        val match = Regex("""^([+-]?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))(px|pt|em|%)?$""", RegexOption.IGNORE_CASE)
                            .matchEntire(value) ?: return null
                        val number = match.groupValues[1].toFloatOrNull()?.takeIf {
                            it.isFinite() && kotlin.math.abs(it) <= MAX_CSS_METRIC_VALUE
                        } ?: return null
                        when (match.groupValues[2].lowercase()) {
                            "px" -> textUnderlineOffsetPx = number * density
                            "pt" -> textUnderlineOffsetPx = number * 96f / 72f * density
                            "em" -> {
                                textUnderlineOffsetPx = null
                                textUnderlineOffsetFraction = number
                                    .takeIf { kotlin.math.abs(it) <= MAX_CSS_RELATIVE_SCALE } ?: return null
                            }
                            "%" -> {
                                textUnderlineOffsetPx = null
                                textUnderlineOffsetFraction = (number / 100f)
                                    .takeIf { kotlin.math.abs(it) <= MAX_CSS_RELATIVE_SCALE } ?: return null
                            }
                            "" -> if (number == 0f) textUnderlineOffsetPx = 0f else return null
                            else -> return null
                        }
                    }
                }
                "text-shadow" -> {
                    textShadowSpecified = true
                    textShadows = if (value.equals("none", ignoreCase = true)) emptyList()
                        else parseCssTextShadows(value, density) ?: return null
                }
                "text-decoration" -> {
                    // Shorthand resets the longhands first; optional shorthand components
                    // then establish their own markers. Later explicit longhands can override.
                    decorationColor = null
                    decorationColorSpecified = false
                    decorationStyle = null
                    decorationStyleSpecified = false
                    decorationThicknessPx = null
                    decorationThicknessFraction = null
                    decorationThicknessSpecified = false
                    val tokens = splitCssWhitespaceTokens(value)
                    if (tokens.isEmpty()) return null
                    var lineNone = false
                    val lines = mutableSetOf<String>()
                    var shorthandStyle: String? = null
                    var shorthandColor: Int? = null
                    var shorthandColorSpecified = false
                    var shorthandThicknessPx: Float? = null
                    var shorthandThicknessFraction: Float? = null
                    var shorthandThicknessSpecified = false
                    for (token in tokens) {
                        val lower = token.lowercase()
                        when {
                            lower == "none" -> {
                                if (lineNone || lines.isNotEmpty()) return null
                                lineNone = true
                            }
                            lower in setOf("underline", "line-through", "overline") -> {
                                if (lineNone || !lines.add(lower)) return null
                            }
                            lower in setOf("solid", "double", "dotted", "dashed", "wavy") -> {
                                if (shorthandStyle != null) return null
                                shorthandStyle = lower
                            }
                            lower == "auto" || Regex("""^(?:0|(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+)(?:px|pt|%))$""", RegexOption.IGNORE_CASE).matches(token) -> {
                                if (shorthandThicknessSpecified) return null
                                shorthandThicknessSpecified = true
                                if (lower != "auto") {
                                    val match = Regex("""^([0-9]+(?:\.[0-9]+)?|\.[0-9]+)(px|pt|%)?$""", RegexOption.IGNORE_CASE)
                                        .matchEntire(token) ?: return null
                                    val number = match.groupValues[1].toFloatOrNull()?.takeIf {
                                        it.isFinite() && it >= 0f && it <= MAX_CSS_METRIC_VALUE
                                    } ?: return null
                                    when (match.groupValues[2].lowercase()) {
                                        "px" -> shorthandThicknessPx = number * density
                                        "pt" -> shorthandThicknessPx = number * 96f / 72f * density
                                        "%" -> shorthandThicknessFraction = (number / 100f)
                                            .takeIf { it <= MAX_CSS_RELATIVE_SCALE } ?: return null
                                        "" -> if (number == 0f) shorthandThicknessPx = 0f else return null
                                        else -> return null
                                    }
                                }
                            }
                            else -> {
                                if (shorthandColorSpecified) return null
                                shorthandColor = if (lower == "currentcolor") null else parseCssColor(token) ?: return null
                                shorthandColorSpecified = true
                            }
                        }
                    }
                    hasDecoration = true
                    underline = "underline" in lines
                    strike = "line-through" in lines
                    overline = "overline" in lines
                    if (shorthandStyle != null) {
                        decorationStyle = shorthandStyle
                        decorationStyleSpecified = true
                    }
                    if (shorthandColorSpecified) {
                        decorationColor = shorthandColor
                        decorationColorSpecified = true
                    }
                    if (shorthandThicknessSpecified) {
                        decorationThicknessPx = shorthandThicknessPx
                        decorationThicknessFraction = shorthandThicknessFraction
                        decorationThicknessSpecified = true
                    }
                }
                "text-align" -> when (value.lowercase()) {
                    "left", "start" -> alignment = Layout.Alignment.ALIGN_NORMAL
                    "right", "end" -> alignment = Layout.Alignment.ALIGN_OPPOSITE
                    "center" -> alignment = Layout.Alignment.ALIGN_CENTER
                    "justify" -> {
                        alignment = Layout.Alignment.ALIGN_NORMAL
                        fullJustify = true
                    }
                    else -> return null
                }
                else -> return null
            }
        }
        if ((decorationColorSpecified || decorationStyleSpecified || decorationThicknessSpecified) && !hasDecoration) return null
        val leftInsetPx = marginLeftPx + paddingLeftPx
        val topInsetPx = marginTopPx + paddingTopPx
        val bottomInsetPx = marginBottomPx + paddingBottomPx
        val rightInsetPx = marginRightPx + paddingRightPx
        if (color == null && background == null && family == null && bold == null && fontWeight == null && italic == null &&
            absoluteSize == null && relativeSize == null && letterSpacingPx == null && letterSpacingEm == null &&
            wordSpacingPx == null && wordSpacingEm == null && lineHeightPx == null && lineHeightMultiplier == null && !lineHeightSpecified && verticalAlign == null &&
            fontFeatureSettings == null && !obliqueSpecified && textIndentPx == null && textIndentEm == null && textIndentPercent == null && leftInsetPx == 0 && topInsetPx == 0 && bottomInsetPx == 0 && rightInsetPx == 0 &&
            !decorationColorSpecified && !decorationStyleSpecified && !decorationThicknessSpecified &&
            !textUnderlineOffsetSpecified && !textShadowSpecified && !hasDecoration && !overline && alignment == null && !fullJustify &&
            whiteSpaceMode == null && tabSizeSpaces == null && !wordBreakNormalSpecified && !overflowWrapNormalSpecified && !writingModeHorizontalTbSpecified &&
            !textTransformNoneSpecified && !directionLtrSpecified && !hyphensManualSpecified &&
            noOpDefaults.isEmpty()) return null
        return CssSpanSpec(
            color = color, backgroundColor = background, fontFamily = family,
            bold = bold, fontWeight = fontWeight, italic = italic,
            obliqueAngleDegrees = obliqueAngleDegrees, obliqueSpecified = obliqueSpecified,
            absoluteSizePx = absoluteSize, relativeSize = relativeSize,
            letterSpacingPx = letterSpacingPx, letterSpacingEm = letterSpacingEm,
            wordSpacingPx = wordSpacingPx, wordSpacingEm = wordSpacingEm,
            lineHeightPx = lineHeightPx, lineHeightMultiplier = lineHeightMultiplier,
            lineHeightSpecified = lineHeightSpecified, verticalAlign = verticalAlign, fontFeatureSettings = fontFeatureSettings,
            textIndentPx = textIndentPx, textIndentEm = textIndentEm, textIndentPercent = textIndentPercent,
            textIndentHanging = textIndentHanging,
            whiteSpaceMode = whiteSpaceMode,
            tabSizeSpaces = tabSizeSpaces,
            wordBreakNormalSpecified = wordBreakNormalSpecified,
            overflowWrapNormalSpecified = overflowWrapNormalSpecified,
            directionLtrSpecified = directionLtrSpecified,
            hyphensManualSpecified = hyphensManualSpecified,
            noOpDefaults = noOpDefaults,
            leftInsetPx = leftInsetPx.takeIf { it > 0 },
            topInsetPx = topInsetPx.takeIf { it > 0 },
            bottomInsetPx = bottomInsetPx.takeIf { it > 0 },
            rightInsetPx = rightInsetPx.takeIf { it > 0 },
            underline = underline, strikeThrough = strike, overline = overline,
            decorationColor = decorationColor, decorationColorSpecified = decorationColorSpecified,
            decorationStyle = decorationStyle, decorationStyleSpecified = decorationStyleSpecified,
            decorationThicknessPx = decorationThicknessPx,
            decorationThicknessFraction = decorationThicknessFraction,
            decorationThicknessSpecified = decorationThicknessSpecified,
            textUnderlineOffsetPx = textUnderlineOffsetPx,
            textUnderlineOffsetFraction = textUnderlineOffsetFraction,
            textUnderlineOffsetSpecified = textUnderlineOffsetSpecified,
            textShadows = textShadows, textShadowSpecified = textShadowSpecified,
            hasDecoration = hasDecoration,
            alignment = alignment, fullJustify = fullJustify,
        )
    }

    private fun splitCssWhitespaceTokens(value: String): List<String> {
        val tokens = ArrayList<String>()
        var depth = 0
        var quote: Char? = null
        var escaped = false
        var start = -1
        value.forEachIndexed { index, char ->
            if (start < 0 && !char.isWhitespace()) start = index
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
                ')' -> { if (depth == 0) return emptyList(); depth-- }
                else -> if (char.isWhitespace() && depth == 0 && start >= 0) {
                    tokens += value.substring(start, index)
                    start = -1
                }
            }
        }
        if (quote != null || escaped || depth != 0) return emptyList()
        if (start >= 0) tokens += value.substring(start)
        return tokens
    }

    private fun parseCssTrailingInsetPx(value: String, density: Float): Int? =
        if (value.trim().equals("0%", ignoreCase = true)) 0 else parseCssBoxInsetPx(value, density)

    private fun parseCssBoxInsetShorthandPx(value: String, density: Float): List<Int>? {
        val tokens = splitCssWhitespaceTokens(value)
        if (tokens.size !in 1..4) return null
        val parsed = ArrayList<Int>(tokens.size)
        for (token in tokens) {
            parsed += parseCssTrailingInsetPx(token, density) ?: return null
        }
        val top = parsed[0]
        val right = parsed.getOrElse(1) { top }
        val bottom = parsed.getOrElse(2) { top }
        val left = parsed.getOrElse(3) { right }
        return listOf(top, right, bottom, left)
    }

    private fun parseCssBoxInsetPx(value: String, density: Float): Int? {
        val match = Regex("""^([0-9]+(?:\.[0-9]+)?|\.[0-9]+)(px|pt)?$""", RegexOption.IGNORE_CASE)
            .matchEntire(value.trim()) ?: return null
        val number = match.groupValues[1].toFloatOrNull()?.takeIf {
            it.isFinite() && it >= 0f && it <= MAX_CSS_METRIC_VALUE
        } ?: return null
        return when (match.groupValues[2].lowercase()) {
            "px" -> (number * density).roundToInt()
            "pt" -> (number * 96f / 72f * density).roundToInt()
            "" -> if (number == 0f) 0 else null
            else -> null
        }
    }

    private fun parseCssObliqueAngle(value: String): Float? {
        val match = Regex("""^oblique\s+([+-]?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))deg$""", RegexOption.IGNORE_CASE)
            .matchEntire(value.trim()) ?: return null
        return match.groupValues[1].toFloatOrNull()
            ?.takeIf { it.isFinite() && kotlin.math.abs(it) <= 30f }
    }

    private fun parseCssFontVariantCaps(value: String): String? = when (value.trim().lowercase()) {
        "normal" -> "normal"
        "small-caps" -> "'smcp' 1"
        "all-small-caps" -> "'smcp' 1, 'c2sc' 1"
        "petite-caps" -> "'pcap' 1"
        "all-petite-caps" -> "'pcap' 1, 'c2pc' 1"
        "unicase" -> "'unic' 1"
        "titling-caps" -> "'titl' 1"
        else -> null
    }

    private fun parseCssFontFeatureSettings(value: String): String? {
        if (value.equals("normal", ignoreCase = true)) return "normal"
        val entries = value.split(',').map(String::trim)
        if (entries.isEmpty() || entries.size > 16) return null
        val seen = mutableSetOf<String>()
        val parsed = entries.map { entry ->
            val match = Regex("""^(['"])([A-Za-z0-9]{4})\1(?:\s+(on|off|[0-9]{1,5}))?$""", RegexOption.IGNORE_CASE)
                .matchEntire(entry) ?: return null
            val tag = match.groupValues[2]
            if (!seen.add(tag)) return null
            val setting = when (match.groupValues[3].lowercase()) {
                "", "on" -> 1
                "off" -> 0
                else -> match.groupValues[3].toIntOrNull()?.takeIf { it in 0..65535 } ?: return null
            }
            "'$tag' $setting"
        }
        return parsed.joinToString(", ")
    }

    private fun parseCssTextShadows(value: String, density: Float): List<LegadoPageCssTextShadow>? {
        val layers = splitCssCommaSeparated(value)
        if (layers.isEmpty() || layers.size > 4) return null
        return layers.map { layer -> parseCssTextShadowLayer(layer, density) ?: return null }
    }

    private fun splitCssCommaSeparated(value: String): List<String> {
        val parts = ArrayList<String>()
        var depth = 0
        var quote: Char? = null
        var escaped = false
        var start = 0
        for (index in value.indices) {
            val char = value[index]
            if (escaped) { escaped = false; continue }
            if (char == '\\') { escaped = true; continue }
            if (quote != null) { if (char == quote) quote = null; continue }
            when (char) {
                '\'', '"' -> quote = char
                '(' -> depth++
                ')' -> { if (depth == 0) return emptyList(); depth-- }
                ',' -> if (depth == 0) {
                    val part = value.substring(start, index).trim()
                    if (part.isEmpty()) return emptyList()
                    parts += part
                    start = index + 1
                }
            }
        }
        if (depth != 0 || quote != null || escaped) return emptyList()
        val last = value.substring(start).trim()
        if (last.isEmpty()) return emptyList()
        parts += last
        return parts
    }

    private fun parseCssTextShadowLayer(value: String, density: Float): LegadoPageCssTextShadow? {
        val tokens = splitCssWhitespaceTokens(value)
        if (tokens.isEmpty()) return null
        var color: Int? = null
        var colorSeen = false
        val pxLengths = ArrayList<Float>(3)
        val emLengths = ArrayList<Float>(3)
        for (token in tokens) {
            if (token.equals("currentColor", ignoreCase = true) || parseCssColor(token) != null) {
                if (colorSeen) return null
                colorSeen = true
                color = if (token.equals("currentColor", ignoreCase = true)) null
                    else parseCssColor(token) ?: return null
                continue
            }
            val match = Regex("""^([+-]?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+))(px|pt|em)?$""", RegexOption.IGNORE_CASE)
                .matchEntire(token) ?: return null
            val unit = match.groupValues[2].lowercase()
            val limit = if (unit == "em") MAX_CSS_RELATIVE_SCALE else MAX_CSS_METRIC_VALUE
            val number = match.groupValues[1].toFloatOrNull()
                ?.takeIf { it.isFinite() && kotlin.math.abs(it) <= limit } ?: return null
            when (unit) {
                "px" -> { pxLengths += number * density; emLengths += 0f }
                "pt" -> { pxLengths += number * 96f / 72f * density; emLengths += 0f }
                "em" -> { pxLengths += 0f; emLengths += number }
                "" -> if (number == 0f) { pxLengths += 0f; emLengths += 0f } else return null
                else -> return null
            }
            if (pxLengths.size > 3 || (pxLengths.size == 3 &&
                    (pxLengths[2] + emLengths[2] < 0f))) return null
        }
        if (pxLengths.size !in 2..3) return null
        return LegadoPageCssTextShadow(
            dxPx = pxLengths[0], dyPx = pxLengths[1], blurPx = pxLengths.getOrNull(2) ?: 0f,
            dxEm = emLengths[0], dyEm = emLengths[1], blurEm = emLengths.getOrNull(2) ?: 0f,
            color = color,
        )
    }

    private fun parseCssColor(value: String): Int? {
        val rgb = Regex("""(?i)^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*((?:\d+(?:\.\d*)?|\.\d+)))?\s*\)$""")
            .matchEntire(value)
        if (rgb != null) {
            val red = rgb.groupValues[1].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val green = rgb.groupValues[2].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val blue = rgb.groupValues[3].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val alphaText = rgb.groupValues[4]
            val alpha = if (alphaText.isBlank()) 255 else {
                val opacity = alphaText.toFloatOrNull()?.takeIf { it.isFinite() && it in 0f..1f } ?: return null
                (opacity * 255f).roundToInt()
            }
            return Color.argb(alpha, red, green, blue)
        }
        return runCatching { Color.parseColor(value) }.getOrNull()
    }

    private fun parseCssQuotes(source: String): List<Pair<String, String>>? {
        val value = source.trim()
        if (value.equals("none", ignoreCase = true)) return emptyList()
        if (value.equals("auto", ignoreCase = true)) return DEFAULT_CSS_QUOTES
        val strings = ArrayList<String>()
        var index = 0
        while (index < value.length) {
            while (index < value.length && value[index].isWhitespace()) index++
            if (index >= value.length) break
            val parsed = parseCssQuotedString(value, index) ?: return null
            strings += parsed.first
            index = parsed.second
        }
        if (strings.size < 2 || strings.size % 2 != 0) return null
        return strings.chunked(2).map { it[0] to it[1] }
    }

    private fun parseCssCounterDirective(source: String, defaultValue: Int): List<Pair<String, Int>>? {
        val value = source.trim()
        if (value.equals("none", ignoreCase = true)) return emptyList()
        if (value.isEmpty()) return null
        val result = ArrayList<Pair<String, Int>>()
        var index = 0
        val identifier = Regex("""[-_a-zA-Z][-_a-zA-Z0-9]*""")
        while (index < value.length) {
            while (index < value.length && value[index].isWhitespace()) index++
            if (index >= value.length) break
            val match = identifier.find(value, index)?.takeIf { it.range.first == index } ?: return null
            index = match.range.last + 1
            val hadSpace = index < value.length && value[index].isWhitespace()
            while (index < value.length && value[index].isWhitespace()) index++
            val numberStart = index
            if (index < value.length && (value[index] == '+' || value[index] == '-')) index++
            while (index < value.length && value[index].isDigit()) index++
            val number = if (index == numberStart) defaultValue else {
                if (!hadSpace || (index == numberStart + 1 && value[numberStart] in setOf('+', '-'))) return null
                value.substring(numberStart, index).toIntOrNull() ?: return null
            }
            if (number !in -1_000_000_000..1_000_000_000) return null
            result += match.value to number
            if (index < value.length && !value[index].isWhitespace()) return null
        }
        return result.takeIf { it.isNotEmpty() }
    }

    private fun formatCssCounter(value: Int, style: String): String? {
        val negative = value < 0
        val number = kotlin.math.abs(value.toLong())
        val formatted = when (style.lowercase()) {
            "decimal" -> number.toString()
            "decimal-leading-zero" -> if (number in 0L..9L) "0$number" else number.toString()
            "lower-alpha", "lower-latin", "upper-alpha", "upper-latin" -> {
                if (number == 0L) "0" else {
                    var remaining = number
                    val chars = StringBuilder()
                    while (remaining > 0 && chars.length < 32) {
                        remaining--
                        chars.append(('a'.code + (remaining % 26).toInt()).toChar())
                        remaining /= 26
                    }
                    val alpha = chars.reverse().toString()
                    if (style.startsWith("upper", true)) alpha.uppercase() else alpha
                }
            }
            "lower-roman", "upper-roman" -> {
                if (number !in 1L..3999L) number.toString() else {
                    var remaining = number.toInt()
                    val symbols = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD",
                        100 to "C", 90 to "XC", 50 to "L", 40 to "XL", 10 to "X",
                        9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
                    buildString {
                        symbols.forEach { (amount, symbol) ->
                            while (remaining >= amount) { append(symbol); remaining -= amount }
                        }
                    }.let { if (style.startsWith("lower", true)) it.lowercase() else it }
                }
            }
            else -> return null
        }
        return (if (negative) "-" else "") + formatted
    }

    private fun parseCssContent(
        value: String,
        attributes: Map<String, String>,
        counterValues: (String) -> List<Int>,
        quoteAction: (String) -> String?,
    ): String? {
        val source = value.trim()
        if (source.equals("none", true) || source.equals("normal", true)) return ""
        val output = StringBuilder()
        var index = 0
        while (index < source.length) {
            while (index < source.length && source[index].isWhitespace()) index++
            if (index >= source.length) break
            when {
                source[index] == '"' || source[index] == '\'' -> {
                    val parsed = parseCssQuotedString(source, index) ?: return null
                    output.append(parsed.first)
                    index = parsed.second
                }
                source.regionMatches(index, "attr(", 0, 5, ignoreCase = true) -> {
                    val open = index + 4
                    val close = findBalancedEnd(source, open, '(', ')') ?: return null
                    val name = source.substring(open + 1, close).trim().lowercase()
                    if (!name.matches(Regex("""[a-z_:][a-z0-9_:.-]*"""))) return null
                    output.append(attributes[name].orEmpty())
                    index = close + 1
                }
                source.regionMatches(index, "counter(", 0, 8, ignoreCase = true) -> {
                    val open = index + 7
                    val close = findBalancedEnd(source, open, '(', ')') ?: return null
                    val args = splitCssTopLevel(source.substring(open + 1, close), ',').map(String::trim)
                    if (args.size !in 1..2 || !args[0].matches(Regex("""[-_a-zA-Z][-_a-zA-Z0-9]*"""))) return null
                    val current = counterValues(args[0]).lastOrNull() ?: return null
                    output.append(formatCssCounter(current, args.getOrNull(1) ?: "decimal") ?: return null)
                    index = close + 1
                }
                source.regionMatches(index, "counters(", 0, 9, ignoreCase = true) -> {
                    val open = index + 8
                    val close = findBalancedEnd(source, open, '(', ')') ?: return null
                    val args = splitCssTopLevel(source.substring(open + 1, close), ',').map(String::trim)
                    if (args.size !in 2..3 || !args[0].matches(Regex("""[-_a-zA-Z][-_a-zA-Z0-9]*"""))) return null
                    val separator = args[1].let { raw ->
                        parseCssQuotedString(raw, 0)?.takeIf { it.second == raw.length }?.first
                    } ?: return null
                    val values = counterValues(args[0])
                    if (values.isEmpty()) return null
                    val style = args.getOrNull(2) ?: "decimal"
                    val formatted = values.map { formatCssCounter(it, style) ?: return null }
                    output.append(formatted.joinToString(separator))
                    index = close + 1
                }
                source.regionMatches(index, "open-quote", 0, 10, ignoreCase = true) &&
                    (index + 10 == source.length || source[index + 10].isWhitespace()) -> {
                    output.append(quoteAction("open-quote") ?: return null)
                    index += 10
                }
                source.regionMatches(index, "close-quote", 0, 11, ignoreCase = true) &&
                    (index + 11 == source.length || source[index + 11].isWhitespace()) -> {
                    output.append(quoteAction("close-quote") ?: return null)
                    index += 11
                }
                source.regionMatches(index, "no-open-quote", 0, 13, ignoreCase = true) &&
                    (index + 13 == source.length || source[index + 13].isWhitespace()) -> {
                    quoteAction("no-open-quote") ?: return null
                    index += 13
                }
                source.regionMatches(index, "no-close-quote", 0, 14, ignoreCase = true) &&
                    (index + 14 == source.length || source[index + 14].isWhitespace()) -> {
                    quoteAction("no-close-quote") ?: return null
                    index += 14
                }
                else -> return null
            }
        }
        return output.toString()
    }

    private fun parseCssQuotedString(source: String, start: Int): Pair<String, Int>? {
        val quote = source.getOrNull(start)?.takeIf { it == '"' || it == '\'' } ?: return null
        val output = StringBuilder()
        var index = start + 1
        while (index < source.length) {
            val char = source[index]
            if (char == quote) return output.toString() to (index + 1)
            if (char != '\\') {
                output.append(char)
                index++
                continue
            }
            index++
            if (index >= source.length) return null
            if (source[index] == '\n' || source[index] == '\r') {
                if (source[index] == '\r' && source.getOrNull(index + 1) == '\n') index++
                index++
                continue
            }
            val hexStart = index
            while (index < source.length && index - hexStart < 6 &&
                source[index].digitToIntOrNull(16) != null
            ) index++
            if (index > hexStart) {
                val codePoint = source.substring(hexStart, index).toIntOrNull(16) ?: return null
                val safe = if (codePoint in 0..0x10ffff && codePoint !in 0xd800..0xdfff) codePoint else 0xfffd
                output.appendCodePoint(safe)
                if (index < source.length && source[index].isWhitespace()) index++
            } else {
                output.append(source[index])
                index++
            }
        }
        return null
    }

    private fun escapeHtmlText(value: String): String =
        value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun syntheticTagName(elementIndex: Int, pseudoElement: String): String =
        "$SYNTHETIC_TAG_PREFIX$elementIndex-$pseudoElement"

    private fun cssSpanTag(
        style: String,
        density: Float,
        cssTypefaces: Map<String, android.graphics.Typeface>,
        elementTag: String? = null,
    ): String? {
        val spec = parseCssSpanSpec(style, density, cssTypefaces) ?: return null
        val blockTag = elementTag?.lowercase()?.takeIf { it in CSS_BLOCK_TAGS }
        if (spec.rightInsetPx != null && blockTag == null) return null
        val contextTag = blockTag ?: "inline"
        val hex = style.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return CSS_SPAN_TAG_PREFIX + contextTag + "_" + hex
    }

    private fun decodeCssSpanTag(tag: String): String? {
        val encoded = tag.removePrefix(CSS_SPAN_TAG_PREFIX)
        val separator = encoded.indexOf('_')
        val hex = if (separator >= 0) encoded.substring(separator + 1) else encoded
        if (hex.isEmpty() || hex.length % 2 != 0) return null
        val bytes = ByteArray(hex.length / 2)
        for (index in bytes.indices) {
            bytes[index] = hex.substring(index * 2, index * 2 + 2).toIntOrNull(16)?.toByte() ?: return null
        }
        return String(bytes, Charsets.UTF_8)
    }

    private fun stripCssFontFaceRules(css: String): Pair<String, Boolean> {
        val blocks = LegadoPageExternalStylesheetResolver.findFontFaceBlocks(css) ?: return css to false
        if (blocks.isEmpty()) return css to true
        val output = StringBuilder(css.length)
        var cursor = 0
        for (block in blocks) {
            output.append(css, cursor, block.start)
            cursor = block.closeBrace + 1
        }
        output.append(css.substring(cursor))
        return output.toString() to true
    }

    private fun removeStyleAttribute(tag: String): String =
        Regex("""(?is)\sstyle\s*=\s*("[^"]*"|'[^']*'|[^\s>]+)""").replaceFirst(tag, "")

    private fun applyCssSpanSpec(
        output: Editable,
        start: Int,
        end: Int,
        spec: CssSpanSpec,
        cssTypefaces: Map<String, android.graphics.Typeface>,
        cssNestingDepth: Int,
    ) {
        val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        val ownerToken = Any()
        spec.whiteSpaceMode?.let { mode ->
            output.setSpan(CssWhiteSpaceSpan(mode, cssNestingDepth), start, end, flags)
        }
        if (spec.directionLtrSpecified) {
            output.setSpan(CssDirectionLtrSpan(cssNestingDepth), start, end, flags)
        }
        if (spec.hyphensManualSpecified) {
            output.setSpan(CssHyphensManualSpan(cssNestingDepth), start, end, flags)
        }
        spec.noOpDefaults.forEach { property ->
            output.setSpan(CssDefaultNoOpSpan(property, cssNestingDepth), start, end, flags)
        }
        spec.tabSizeSpaces?.let { spaces ->
            output.setSpan(CssTabSizeSpan(spaces, cssNestingDepth), start, end, flags)
        }
        spec.color?.let { output.setSpan(ForegroundColorSpan(it), start, end, flags) }
        spec.backgroundColor?.let { output.setSpan(BackgroundColorSpan(it), start, end, flags) }
        if (spec.fontFamily != null || spec.bold != null || spec.italic != null || spec.obliqueSpecified) {
            output.setSpan(
                CssTypefaceSpan(
                    spec.fontFamily, spec.bold, spec.fontWeight, spec.italic,
                    spec.obliqueAngleDegrees, spec.obliqueSpecified, cssTypefaces,
                ), start, end, flags,
            )
        }
        if (spec.absoluteSizePx != null || spec.relativeSize != null) {
            output.setSpan(CssFontSizeSpan(spec.absoluteSizePx, spec.relativeSize, ownerToken), start, end, flags)
        }
        if (spec.letterSpacingPx != null || spec.letterSpacingEm != null) {
            output.setSpan(CssLetterSpacingSpan(spec.letterSpacingPx, spec.letterSpacingEm), start, end, flags)
        }
        if (spec.wordSpacingPx != null || spec.wordSpacingEm != null) {
            output.setSpan(CssWordSpacingSpan(spec.wordSpacingPx, spec.wordSpacingEm), start, end, flags)
        }
        if (spec.lineHeightPx != null || spec.lineHeightMultiplier != null) {
            output.setSpan(CssLineHeightSpan(spec.lineHeightPx, spec.lineHeightMultiplier), start, end, flags)
        }
        when (spec.verticalAlign) {
            "super" -> output.setSpan(android.text.style.SuperscriptSpan(), start, end, flags)
            "sub" -> output.setSpan(android.text.style.SubscriptSpan(), start, end, flags)
        }
        if (spec.fontFeatureSettings != null) {
            output.setSpan(CssFontFeatureSpan(spec.fontFeatureSettings), start, end, flags)
        }
        spec.textIndentPx?.let { indent ->
            output.setSpan(LeadingMarginSpan.Standard(if (spec.textIndentHanging) 0 else indent, if (spec.textIndentHanging) indent else 0), start, end, flags)
        }
        spec.textIndentEm?.let { em ->
            output.setSpan(CssTextIndentEmSpan(em, spec.textIndentHanging), start, end, flags)
        }
        spec.textIndentPercent?.let { fraction ->
            output.setSpan(CssTextIndentPercentSpan(fraction, spec.textIndentHanging), start, end, flags)
        }
        spec.leftInsetPx?.let { inset -> output.setSpan(LeadingMarginSpan.Standard(inset, inset), start, end, flags) }
        spec.rightInsetPx?.let { output.setSpan(CssRightInsetSpan(it), start, end, flags) }
        if (spec.topInsetPx != null || spec.bottomInsetPx != null) {
            output.setSpan(CssBlockInsetSpan(start, end, spec.topInsetPx ?: 0, spec.bottomInsetPx ?: 0), start, end, flags)
        }
        if (spec.decorationColorSpecified) {
            output.setSpan(CssTextDecorationColorSpan(spec.decorationColor), start, end, flags)
        }
        if (spec.decorationStyleSpecified) {
            output.setSpan(CssTextDecorationStyleSpan(requireNotNull(spec.decorationStyle)), start, end, flags)
        }
        if (spec.decorationThicknessSpecified) {
            output.setSpan(
                CssTextDecorationThicknessSpan(
                    spec.decorationThicknessPx, spec.decorationThicknessFraction, ownerToken,
                ),
                start, end, flags,
            )
        }
        if (spec.textUnderlineOffsetSpecified) {
            output.setSpan(
                CssTextUnderlineOffsetSpan(spec.textUnderlineOffsetPx, spec.textUnderlineOffsetFraction),
                start, end, flags,
            )
        }
        if (spec.textShadowSpecified) {
            output.setSpan(CssTextShadowSpan(spec.textShadows), start, end, flags)
        }
        if (spec.hasDecoration) {
            // CSS on this element replaces TagSoup's presentational <u>/<s>/<strike>
            // spans for the exact same text range. Ancestor decoration spans have
            // a wider range and must continue propagating through descendants.
            output.getSpans(start, end, UnderlineSpan::class.java)
                .filter { output.getSpanStart(it) == start && output.getSpanEnd(it) == end }
                .forEach(output::removeSpan)
            output.getSpans(start, end, StrikethroughSpan::class.java)
                .filter { output.getSpanStart(it) == start && output.getSpanEnd(it) == end }
                .forEach(output::removeSpan)
            output.getSpans(start, end, CssTextOverlineSpan::class.java)
                .filter { output.getSpanStart(it) == start && output.getSpanEnd(it) == end }
                .forEach(output::removeSpan)
            if (spec.underline) output.setSpan(UnderlineSpan(), start, end, flags)
            if (spec.strikeThrough) output.setSpan(StrikethroughSpan(), start, end, flags)
            if (spec.overline) output.setSpan(CssTextOverlineSpan(), start, end, flags)
        }
        spec.alignment?.let { output.setSpan(AlignmentSpan.Standard(it), start, end, flags) }
        if (spec.fullJustify) output.setSpan(FullJustifySpan(), start, end, flags)
    }

    /** Carries inherited CSS white-space mode to the source-map/Canvas text projection. */
    internal class CssDirectionLtrSpan(val depth: Int) : CharacterStyle() {
        override fun updateDrawState(tp: TextPaint) = Unit
    }

    internal class CssHyphensManualSpan(val depth: Int) : CharacterStyle() {
        override fun updateDrawState(tp: TextPaint) = Unit
    }

    internal class CssDefaultNoOpSpan(val property: String, val depth: Int) : CharacterStyle() {
        override fun updateDrawState(tp: TextPaint) = Unit
    }

    internal class CssWhiteSpaceSpan(val mode: String, val depth: Int) : CharacterStyle() {
        init { require(mode in setOf("normal", "pre", "pre-wrap", "pre-line", "nowrap", "break-spaces") && depth > 0) }
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    /** Inherited CSS tab-size value; the measured producer resolves its font-relative width. */
    internal class CssTabSizeSpan(val spaces: Int, val depth: Int) : CharacterStyle() {
        init { require(spaces in 1..32 && depth > 0) }
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    internal class CssTextIndentEmSpan(val em: Float, val hanging: Boolean = false) : CharacterStyle() {
        init { require(em.isFinite()) }
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    internal class CssTextIndentPercentSpan(val fraction: Float, val hanging: Boolean = false) : CharacterStyle() {
        init { require(fraction.isFinite()) }
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    /** Carries CSS overline through Spanned measurement without changing glyph metrics or UTF-16 offsets. */
    internal class CssTextOverlineSpan : CharacterStyle() {
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    /** Carries CSS decoration style to Canvas without changing glyph paint or layout metrics. */
    internal class CssTextDecorationStyleSpan(val style: String) : CharacterStyle() {
        init { require(style in setOf("solid", "double", "dotted", "dashed", "wavy")) }
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    /** Carries CSS decoration thickness to Canvas without changing glyph paint or layout metrics. */
    internal class CssTextDecorationThicknessSpan(
        val absolutePx: Float?, val fraction: Float?, val ownerToken: Any,
    ) : CharacterStyle() {
        init {
            require(absolutePx == null || (absolutePx.isFinite() && absolutePx >= 0f))
            require(fraction == null || (fraction.isFinite() && fraction >= 0f))
        }
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    /** Carries CSS underline offset to Canvas without changing glyph paint or layout metrics. */
    internal class CssTextUnderlineOffsetSpan(val absolutePx: Float?, val fraction: Float?) : CharacterStyle() {
        init {
            require(absolutePx == null || absolutePx.isFinite())
            require(fraction == null || fraction.isFinite())
        }
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    /** Carries CSS shadow layers as non-metric markers; Canvas owns final multi-pass drawing. */
    internal class CssTextShadowSpan(val shadows: List<LegadoPageCssTextShadow>?) : CharacterStyle() {
        /** Compatibility accessor for single-layer callers. */
        val shadow: LegadoPageCssTextShadow? get() = shadows?.firstOrNull()
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    /** Carries CSS decoration color to Canvas without changing glyph paint or layout metrics. */
    internal class CssTextDecorationColorSpan(val color: Int?) : CharacterStyle() {
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    internal class FullJustifySpan : CharacterStyle() {
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    internal class SyntheticSourceSpan(
        val elementIndex: Int,
        val after: Boolean,
    ) : CharacterStyle() {
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    /** Generated MathML glyphs have no literal source characters; the source map anchors them at the adjacent tag boundary. */
    internal class MathMlGeneratedSpan : CharacterStyle() {
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }
    internal class MathMlPhantomSpan : CharacterStyle() {
        override fun updateDrawState(textPaint: TextPaint) = Unit
    }

    private const val CSS_SPAN_TAG_PREFIX = "badcatcss_"
    private val CSS_BLOCK_TAGS = setOf(
        "body", "div", "p", "blockquote", "pre", "li", "ul", "ol", "dl", "dt", "dd",
        "h1", "h2", "h3", "h4", "h5", "h6", "address", "section", "article", "header",
        "footer", "main", "aside", "nav", "figure", "figcaption",
    )
    private val CSS_BLOCK_INSET_PROPERTIES = setOf(
        "margin", "margin-left", "margin-right", "margin-top", "margin-bottom",
        "padding", "padding-left", "padding-right", "padding-top", "padding-bottom",
    )
    private const val SYNTHETIC_TAG_PREFIX = "badcatgen-"

    private fun parseCssAttributes(tag: String): Map<String, String> =
        LegadoPageExternalStylesheetResolver.parseHtmlAttributes(tag)

    private fun findBalancedEnd(value: String, start: Int, open: Char, close: Char): Int? {
        var depth = 0
        var quote: Char? = null
        var escaped = false
        for (index in start until value.length) {
            val char = value[index]
            if (escaped) {
                escaped = false
                continue
            }
            if (char == '\\') {
                escaped = true
                continue
            }
            if (quote != null) {
                if (char == quote) quote = null
                continue
            }
            when (char) {
                '\'', '"' -> quote = char
                open -> depth++
                close -> {
                    depth--
                    if (depth == 0) return index
                }
            }
        }
        return null
    }

    private fun parseCssAttribute(raw: String): CssAttribute? {
        val match = Regex(
            """(?is)^\s*([A-Za-z_:][A-Za-z0-9_:.-]*)\s*(?:(\^=|\$=|\*=|~=|\|=|=)\s*(?:"([^"]*)"|'([^']*)'|([^\s]+)))?\s*$""",
        ).matchEntire(raw) ?: return null
        val value = match.groups[3]?.value ?: match.groups[4]?.value ?: match.groups[5]?.value
        return CssAttribute(
            name = match.groupValues[1].lowercase(),
            operator = match.groups[2]?.value,
            value = value?.let { Parser.unescapeEntities(it, false) },
        )
    }

    private fun parseCssCompound(value: String): CssCompound? {
        if (value.isEmpty()) return null
        var index = 0
        var tag: String? = null
        if (value[index] == '*') {
            index++
        } else if (value[index].isLetter() || value[index] == '_') {
            val start = index
            while (index < value.length &&
                (value[index].isLetterOrDigit() || value[index] == '_' || value[index] == '-')
            ) index++
            tag = value.substring(start, index)
        }
        var id: String? = null
        val classes = linkedSetOf<String>()
        val attributes = ArrayList<CssAttribute>()
        val pseudos = ArrayList<CssPseudo>()
        var pseudoElement: String? = null
        while (index < value.length) {
            if (pseudoElement != null) return null
            when (value[index]) {
                '.', '#' -> {
                    val marker = value[index++]
                    val start = index
                    while (index < value.length &&
                        (value[index].isLetterOrDigit() || value[index] == '_' || value[index] == '-')
                    ) index++
                    if (start == index) return null
                    val name = value.substring(start, index)
                    if (marker == '#') {
                        if (id != null) return null
                        id = name
                    } else classes += name
                }
                '[' -> {
                    val close = findBalancedEnd(value, index, '[', ']') ?: return null
                    val attribute = parseCssAttribute(value.substring(index + 1, close)) ?: return null
                    attributes += attribute
                    index = close + 1
                }
                ':' -> {
                    val doubleColon = index + 1 < value.length && value[index + 1] == ':'
                    index += if (doubleColon) 2 else 1
                    val start = index
                    while (index < value.length &&
                        (value[index].isLetterOrDigit() || value[index] == '-' || value[index] == '_')
                    ) index++
                    if (start == index) return null
                    val name = value.substring(start, index).lowercase()
                    val argument = if (index < value.length && value[index] == '(') {
                        val close = findBalancedEnd(value, index, '(', ')') ?: return null
                        value.substring(index + 1, close).trim().also { index = close + 1 }
                    } else null
                    if (doubleColon || name == "before" || name == "after") {
                        if (pseudoElement != null || name !in setOf("before", "after") || argument != null) return null
                        pseudoElement = name
                    } else {
                        if (pseudoElement != null || name !in setOf(
                                "first-child", "last-child", "only-child", "nth-child", "nth-last-child",
                                "first-of-type", "last-of-type", "only-of-type", "nth-of-type",
                                "nth-last-of-type", "empty", "root", "not",
                            )
                        ) return null
                        if ((name in setOf("nth-child", "nth-last-child", "nth-of-type", "nth-last-of-type", "not")) &&
                            argument.isNullOrBlank()
                        ) return null
                        pseudos += CssPseudo(name, argument)
                    }
                }
                else -> return null
            }
        }
        if (tag == null && id == null && classes.isEmpty() && attributes.isEmpty() &&
            pseudos.isEmpty() && pseudoElement == null
        ) {
            return CssCompound(null, null, emptySet(), emptyList(), emptyList())
        }
        return CssCompound(tag, id, classes, attributes, pseudos, pseudoElement)
    }

    private fun parseCssSelector(raw: String): CssSelector? {
        val selector = raw.trim()
        if (selector.isEmpty()) return null
        val compounds = ArrayList<CssCompound>()
        val combinators = ArrayList<Char>()
        val token = StringBuilder()
        var pendingCombinator = ' '
        var quote: Char? = null
        var bracketDepth = 0
        var parenDepth = 0
        var escaped = false

        fun flushToken(): Boolean {
            if (token.isEmpty()) return true
            val compound = parseCssCompound(token.toString()) ?: return false
            token.clear()
            if (compounds.isNotEmpty()) combinators += pendingCombinator
            compounds += compound
            pendingCombinator = ' '
            return true
        }

        selector.forEach { char ->
            if (escaped) {
                token.append(char)
                escaped = false
                return@forEach
            }
            if (char == '\\') {
                token.append(char)
                escaped = true
                return@forEach
            }
            if (quote != null) {
                token.append(char)
                if (char == quote) quote = null
                return@forEach
            }
            if (bracketDepth > 0) {
                token.append(char)
                when (char) {
                    '\'', '"' -> quote = char
                    '[' -> bracketDepth++
                    ']' -> bracketDepth--
                }
                return@forEach
            }
            if (parenDepth > 0) {
                token.append(char)
                when (char) {
                    '\'', '"' -> quote = char
                    '(' -> parenDepth++
                    ')' -> parenDepth--
                }
                return@forEach
            }
            when (char) {
                '\'', '"' -> {
                    quote = char
                    token.append(char)
                }
                '[' -> {
                    bracketDepth++
                    token.append(char)
                }
                '(' -> {
                    parenDepth++
                    token.append(char)
                }
                '>', '+', '~' -> {
                    if (!flushToken() || compounds.isEmpty() || pendingCombinator in setOf('>', '+', '~')) return null
                    pendingCombinator = char
                }
                else -> if (char.isWhitespace()) {
                    if (!flushToken()) return null
                    if (compounds.isNotEmpty() && pendingCombinator !in setOf('>', '+', '~')) pendingCombinator = ' '
                } else token.append(char)
            }
        }
        if (quote != null || bracketDepth != 0 || parenDepth != 0 ||
            !flushToken() || compounds.isEmpty() || pendingCombinator in setOf('>', '+', '~') ||
            combinators.size != compounds.size - 1 ||
            compounds.dropLast(1).any { it.pseudoElement != null } ||
            compounds.count { it.pseudoElement != null } > 1
        ) return null
        val specificity = compounds.sumOf { it.specificity }
        return CssSelector(compounds, combinators, specificity)
    }

    private fun matchesNth(index: Int, expression: String): Boolean {
        val value = expression.replace(Regex("""\s+"""), "").lowercase()
        if (value == "odd") return index % 2 == 1
        if (value == "even") return index % 2 == 0
        val nIndex = value.indexOf('n')
        if (nIndex < 0) return value.toIntOrNull() == index
        val aText = value.substring(0, nIndex)
        val bText = value.substring(nIndex + 1)
        val a = when (aText) {
            "", "+" -> 1
            "-" -> -1
            else -> aText.toIntOrNull() ?: return false
        }
        val b = if (bText.isBlank()) 0 else bText.toIntOrNull() ?: return false
        val difference = index - b
        return if (a == 0) difference == 0 else difference % a == 0 && difference / a >= 0
    }

    private fun parseCssDeclarations(source: String): List<Pair<String, CssDeclaration>> =
        splitCssTopLevel(source, ';').mapNotNull { raw ->
            val colon = raw.indexOf(':')
            if (colon <= 0) return@mapNotNull null
            val property = raw.substring(0, colon).trim().lowercase()
            if (property.isEmpty()) return@mapNotNull null
            val declaration = parseCssDeclarationValue(raw.substring(colon + 1))
            if (declaration.value.isEmpty()) return@mapNotNull null
            property to declaration
        }

    /**
     * CSS Syntax permits whitespace between the priority delimiter and its keyword:
     * both "!important" and "! important" are the same trailing priority marker.
     * Only recognize a terminal keyword preceded by a delimiter outside the value;
     * otherwise keep the declaration value unchanged.
     */
    private fun parseCssDeclarationValue(source: String): CssDeclaration {
        val value = source.trim()
        var cursor = value.length
        while (cursor > 0 && value[cursor - 1].isWhitespace()) cursor--
        val keywordEnd = cursor
        val keywordStart = keywordEnd - "important".length
        if (keywordStart < 0 ||
            !value.regionMatches(keywordStart, "important", 0, "important".length, ignoreCase = true)
        ) return CssDeclaration(value, false)

        cursor = keywordStart
        while (cursor > 0 && value[cursor - 1].isWhitespace()) cursor--
        if (cursor == 0 || value[cursor - 1] != '!') return CssDeclaration(value, false)

        val declarationValue = value.substring(0, cursor - 1).trimEnd()
        if (declarationValue.isEmpty()) return CssDeclaration(value, false)
        return CssDeclaration(declarationValue, true)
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
            .filter { it.selector.pseudoElement == null && it.selector.matches(ancestors, element) }
            .sortedWith(compareBy<CssRule> { it.selector.specificity }.thenBy { it.order })
            .toList()
        val merged = linkedMapOf<String, CssDeclaration>()
        fun merge(declarations: List<Pair<String, CssDeclaration>>) {
            declarations.forEach { (property, declaration) ->
                val old = merged[property]
                if (old == null || !old.important || declaration.important) merged[property] = declaration
            }
        }
        matching.forEach { merge(it.declarations) }
        attribute(tag, "style")?.let { merge(parseCssDeclarations(it)) }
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

    private fun createSourceLayoutMap(
        html: String,
        spanned: Spanned,
        inlineSvgRecords: List<InlineSvgRecord>,
    ): LegadoPageSourceLayoutMap? {
        return runCatching {
            val builder = LegadoPageSourceLayoutMap.Builder(html.length)
            val imageSpans = spanned.getSpans(0, spanned.length, ImageSpan::class.java).filter { it.source != null }.sortedBy { spanned.getSpanStart(it) }
            val ruleSpans = spanned.getSpans(0, spanned.length, HorizontalRuleSpan::class.java).sortedBy { spanned.getSpanStart(it) }
            val syntheticSpans = spanned.getSpans(0, spanned.length, SyntheticSourceSpan::class.java).toList()
            val syntheticByElement = syntheticSpans.groupBy { it.elementIndex }
            val mathGeneratedSpans = spanned.getSpans(0, spanned.length, MathMlGeneratedSpan::class.java)
                .sortedBy { spanned.getSpanStart(it) }
            val whiteSpaceSpans = spanned.getSpans(0, spanned.length, CssWhiteSpaceSpan::class.java).toList()
            val consumedMathGenerated = HashSet<MathMlGeneratedSpan>()
            val consumedSynthetic = HashSet<SyntheticSourceSpan>()
            val sourceElements = ArrayList<Pair<String, Int>>()
            val consumedImages = HashSet<ImageSpan>()
            val inlineSvgByStart = inlineSvgRecords.associateBy { it.sourceStartUtf16 }
            val consumedRules = HashSet<HorizontalRuleSpan>()
            var elementIndex = 0
            var sourceCursor = 0
            var layoutCursor = 0
            var buttonDepth = 0
            var preformattedDepth = 0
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
            fun appendSyntheticFor(index: Int, after: Boolean) {
                syntheticByElement[index].orEmpty()
                    .filter { it.after == after && it !in consumedSynthetic }
                    .sortedBy { spanned.getSpanStart(it) }
                    .forEach { span ->
                        val start = spanned.getSpanStart(span).coerceAtLeast(0)
                        val end = spanned.getSpanEnd(span).coerceAtLeast(start)
                        require(end > start && start >= layoutCursor)
                        appendOutputGap(start)
                        builder.appendSynthetic(end - start, sourceAnchorUtf16 = sourceCursor)
                        layoutCursor = end
                        consumedSynthetic += span
                    }
            }
            fun appendMathGeneratedAtSourceBoundary(): Boolean {
                while (true) {
                    val span = mathGeneratedSpans.firstOrNull {
                        it !in consumedMathGenerated && spanned.getSpanStart(it) == layoutCursor
                    } ?: break
                    val start = spanned.getSpanStart(span).coerceAtLeast(0)
                    val end = spanned.getSpanEnd(span).coerceAtLeast(start)
                    if (end <= start || start != layoutCursor) return false
                    builder.appendSynthetic(end - start, sourceAnchorUtf16 = sourceCursor)
                    layoutCursor = end
                    consumedMathGenerated += span
                }
                return true
            }
            fun updatePreformattedDepth() {
                preformattedDepth = sourceElements.count { it.first.equals("pre", ignoreCase = true) }
            }
            fun closeSourceElementsThrough(index: Int) {
                while (sourceElements.size > index) {
                    val (_, closedIndex) = sourceElements.removeAt(sourceElements.lastIndex)
                    appendSyntheticFor(closedIndex, after = true)
                }
                updatePreformattedDepth()
            }
            fun whiteSpaceModeAt(layoutOffset: Int): String? {
                if (layoutOffset !in 0 until spanned.length) return null
                var probe = layoutOffset
                while (probe < spanned.length) {
                    val mode = whiteSpaceSpans.asSequence()
                        .filter { span ->
                            spanned.getSpanStart(span) <= probe &&
                                spanned.getSpanEnd(span) > probe
                        }
                        .maxByOrNull { it.depth }
                        ?.mode
                    if (mode != null) return mode
                    // Html.fromHtml may insert block-separating LF characters before the
                    // first source-backed character covered by an element's CSS wrapper.
                    if (spanned[probe] != '\n') return null
                    probe++
                }
                return null
            }
            fun appendTextRange(start: Int, end: Int): Boolean {
                if (start >= end) return true
                if (buttonActionStarted) {
                    builder.skipSource(end - start)
                    return true
                }
                val marker = if (buttonDepth > 0) html.indexOf(BUTTON_SPLIT, start).takeIf { it in start until end } else null
                val visibleEnd = marker ?: end
                val mode = whiteSpaceModeAt(layoutCursor) ?: if (preformattedDepth > 0) "pre" else "normal"
                if (visibleEnd > start && !appendTextUnits(
                        html, start, visibleEnd, builder, plain, mode,
                        { layoutCursor }, { layoutCursor = it },
                    )
                ) return false
                if (marker != null) {
                    builder.skipSource(end - marker)
                    buttonActionStarted = true
                }
                return true
            }
            while (sourceCursor < html.length) {
                if (!appendMathGeneratedAtSourceBoundary()) return null
                if (html[sourceCursor] == '<') {
                    val tagEnd = findTagEnd(html, sourceCursor)
                    if (tagEnd == null) {
                        if (!appendTextRange(sourceCursor, sourceCursor + 1)) return null
                        sourceCursor++
                        continue
                    }
                    val tag = html.substring(sourceCursor, tagEnd)
                    val name = tagName(tag)
                    if (!tag.startsWith("</") && !tag.startsWith("<!") && !tag.startsWith("<?") && name.isNotEmpty()) {
                        if (name.equals("p", true)) {
                            val openParagraph = sourceElements.indexOfLast { it.first.equals("p", true) }
                            if (openParagraph >= 0) closeSourceElementsThrough(openParagraph)
                        }
                        elementIndex++
                    }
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
                    if (tag.startsWith("</")) {
                        val closeIndex = sourceElements.indexOfLast { it.first.equals(name, true) }
                        if (closeIndex >= 0) closeSourceElementsThrough(closeIndex)
                    }
                    if (name.equals("button", true)) {
                        if (tag.startsWith("</")) {
                            buttonDepth = (buttonDepth - 1).coerceAtLeast(0)
                            if (buttonDepth == 0) buttonActionStarted = false
                        } else if (!tag.endsWith("/>")) buttonDepth++
                    }
                    when {
                        name.equals("svg", true) && !tag.startsWith("</") && inlineSvgByStart.containsKey(sourceCursor) -> {
                            val record = inlineSvgByStart[sourceCursor] ?: return null
                            val span = imageSpans.firstOrNull { it !in consumedImages && it.source == record.source }
                                ?: return null
                            val spanStart = spanned.getSpanStart(span).coerceAtLeast(0)
                            val spanEnd = spanned.getSpanEnd(span).coerceAtLeast(spanStart + 1).coerceAtMost(spanned.length)
                            require(spanStart >= layoutCursor && spanEnd > spanStart)
                            appendOutputGap(spanStart)
                            builder.appendReplacement(record.sourceEndUtf16 - sourceCursor, spanEnd - spanStart)
                            layoutCursor = spanEnd
                            consumedImages += span
                            sourceCursor = record.sourceEndUtf16
                            continue
                        }
                        name.equals("img", true) && !tag.startsWith("</") -> {
                            val source = attribute(tag, "src")
                                ?.let { LegadoPageExternalStylesheetResolver.normalizeHtmlUrlAttribute(it) }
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
                    if (!tag.startsWith("</") && !tag.startsWith("<!") && !tag.startsWith("<?") &&
                        name.isNotEmpty() && !tag.endsWith("/>") &&
                        name.lowercase() !in setOf("area", "base", "br", "col", "embed", "hr", "img", "input",
                            "link", "meta", "param", "source", "track", "wbr", "style", "script")
                    ) {
                        sourceElements += name to elementIndex
                        updatePreformattedDepth()
                    }
                    sourceCursor = tagEnd
                    if (!tag.startsWith("</") && !tag.startsWith("<!") && !tag.startsWith("<?") &&
                        name.isNotEmpty() && name.lowercase() !in setOf("area", "base", "br", "col", "embed",
                            "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr", "style", "script")
                    ) appendSyntheticFor(elementIndex, after = false)
                    continue
                }
                val nextTag = html.indexOf('<', sourceCursor).let { if (it < 0) html.length else it }
                if (!appendTextRange(sourceCursor, nextTag)) return null
                sourceCursor = nextTag
            }
            closeSourceElementsThrough(0)
            require(consumedImages.size == imageSpans.size && consumedRules.size == ruleSpans.size)
            require(consumedSynthetic.size == syntheticSpans.size)
            require(consumedMathGenerated.size == mathGeneratedSpans.size)
            appendOutputGap(plain.length)
            builder.build().also { require(it.layoutLengthUtf16 == spanned.length) }
        }.getOrNull()
    }

    /**
     * Records source offsets for HTML fragment targets without deriving them from
     * visible text. The chapter source/layout map later translates these offsets
     * through entity decoding, removed markup, images and synthetic layout text.
     */
    private fun collectAnchorSourceOffsets(html: String): Map<String, Int> {
        val anchors = LinkedHashMap<String, Int>()
        var cursor = 0
        while (cursor < html.length) {
            if (html[cursor] != '<') {
                cursor++
                continue
            }
            val tagEnd = findTagEnd(html, cursor) ?: break
            val tag = html.substring(cursor, tagEnd)
            val name = tagName(tag)
            if (tag.startsWith("<!--") || tag.startsWith("</") || tag.startsWith("<!") || tag.startsWith("<?")) {
                cursor = tagEnd
                continue
            }
            if (name.equals("script", true) || name.equals("style", true)) {
                val closing = Regex("(?is)</\\s*" + Regex.escape(name) + "\\s*>")
                    .find(html, tagEnd)
                cursor = closing?.range?.last?.plus(1) ?: html.length
                continue
            }
            val id = attribute(tag, "id")?.trim()?.takeIf(String::isNotEmpty)
            val legacyName = if (name.equals("a", true)) {
                attribute(tag, "name")?.trim()?.takeIf(String::isNotEmpty)
            } else null
            if (id != null || legacyName != null) {
                val targetOffset = if (name.equals("img", true) || name.equals("hr", true) || name.equals("svg", true)) {
                    cursor
                } else {
                    firstRenderableSourceOffset(html, tagEnd)
                }
                listOfNotNull(id, legacyName).forEach { key ->
                    if (key !in anchors) anchors[key] = targetOffset
                }
            }
            cursor = tagEnd
        }
        return anchors.toMap()
    }

    /** Finds the first text/replacement source position after an anchor element. */
    private fun firstRenderableSourceOffset(html: String, start: Int): Int {
        var cursor = start
        while (cursor < html.length) {
            if (html[cursor] != '<') return cursor
            val tagEnd = findTagEnd(html, cursor) ?: return html.length
            val tag = html.substring(cursor, tagEnd)
            val name = tagName(tag)
            if (!tag.startsWith("</") && (name.equals("img", true) || name.equals("hr", true))) {
                return cursor
            }
            if (!tag.startsWith("</") && (name.equals("script", true) || name.equals("style", true))) {
                val closing = Regex("(?is)</\\s*" + Regex.escape(name) + "\\s*>")
                    .find(html, tagEnd)
                cursor = closing?.range?.last?.plus(1) ?: html.length
            } else {
                cursor = tagEnd
            }
        }
        return html.length
    }

    private fun appendTextUnits(
        sourceHtml: String,
        start: Int,
        end: Int,
        builder: LegadoPageSourceLayoutMap.Builder,
        output: String,
        whiteSpaceMode: String,
        getLayoutCursor: () -> Int,
        setLayoutCursor: (Int) -> Unit,
    ): Boolean {
        val preserveSpaces = whiteSpaceMode == "pre" || whiteSpaceMode == "pre-wrap" || whiteSpaceMode == "break-spaces"
        val preserveLineBreaks = preserveSpaces || whiteSpaceMode == "pre-line"
        var index = start
        while (index < end) {
            val sourceStart = index
            val rawLength: Int
            var decoded: String
            var replacement = false
            if (sourceHtml[index] == '&') {
                val semicolon = sourceHtml.indexOf(';', index + 1)
                if (semicolon in (index + 2)..(index + 64) && semicolon < end) {
                    val entity = sourceHtml.substring(index, semicolon + 1)
                    val value = Parser.unescapeEntities(entity, false)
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
                decoded = if (preserveLineBreaks) "\n" else " "
                replacement = true
            } else if (sourceHtml[index] == '\n' || sourceHtml[index] == '\t' || sourceHtml[index] == '\u000C') {
                rawLength = 1
                decoded = when {
                    sourceHtml[index] == '\n' && preserveLineBreaks -> "\n"
                    sourceHtml[index] == '\t' && preserveSpaces -> "\t"
                    sourceHtml[index] == '\u000C' && preserveSpaces -> "\u000C"
                    else -> " "
                }
                replacement = decoded[0] != sourceHtml[index]
            } else {
                rawLength = Character.charCount(Character.codePointAt(sourceHtml, index))
                decoded = sourceHtml.substring(index, index + rawLength)
            }
            if (preserveLineBreaks) {
                val normalized = decoded.replace("\r\n", "\n").replace('\r', '\n')
                if (normalized != decoded) {
                    decoded = normalized
                    replacement = true
                }
            } else if (decoded.length == 1 &&
                (decoded[0] == '\t' || decoded[0] == '\n' || decoded[0] == '\u000C' || decoded[0] == '\r')
            ) {
                decoded = " "
                replacement = true
            }
            if (!preserveSpaces && decoded == "\t") {
                decoded = " "
                replacement = true
            }
            if (!preserveSpaces && decoded == "\u000C") {
                decoded = " "
                replacement = true
            }
            val cursor = getLayoutCursor()
            val collapsible = whiteSpaceMode == "normal" || whiteSpaceMode == "nowrap" ||
                (whiteSpaceMode == "pre-line" && decoded == " ")
            val previousIsWhitespace = cursor == 0 || output[cursor - 1] == ' ' || output[cursor - 1] == '\n'
            val generatedBreakAhead = cursor < output.length && output[cursor] == '\n'
            if (collapsible && decoded == " " && (previousIsWhitespace || generatedBreakAhead)) {
                builder.skipSource(rawLength)
                index += rawLength
                continue
            }
            val found = output.indexOf(decoded, cursor)
            if (found < 0) {
                if (collapsible && decoded == " ") {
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

    private fun attribute(tag: String, name: String): String? =
        LegadoPageExternalStylesheetResolver.parseHtmlAttributes(tag)[name.lowercase()]

    private fun dp(value: Int, density: Float): Int = (value * density).roundToInt()
}
