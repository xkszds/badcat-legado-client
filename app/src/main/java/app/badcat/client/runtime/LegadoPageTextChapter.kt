package app.badcat.client.runtime

import java.util.Collections
import android.graphics.Typeface
import android.os.LocaleList

/**
 * Measured page-column contracts for the isolated Legado pagination model.
 * Concrete columns preserve upstream distinctions without retaining global
 * ContentTextView, ChapterProvider, ReadBook, or image-cache dependencies.
 */
internal interface LegadoPageTypedColumn : LegadoPageMeasuredColumn {
    val chapterStart: Int
    val chapterEnd: Int
}

internal data class LegadoPageTextColumn(
    override val startPx: Float,
    override val endPx: Float,
    override val chapterStart: Int,
    override val chapterEnd: Int,
    val text: String,
    /** Per-glyph punctuation compression offset supplied by the pinned compressor. */
    val drawOffsetPx: Float = 0f,
    /** Mirrors pinned TextColumn.isParagraphIndent for highlight-range exclusion. */
    val isParagraphIndent: Boolean = false,
) : LegadoPageTypedColumn {
    init {
        requireValidColumnRange(startPx, endPx, chapterStart, chapterEnd)
        require(text.length == chapterEnd - chapterStart)
        require(drawOffsetPx.isFinite())
    }
    override fun isTouch(xPx: Float, yPx: Float, relativeOffsetPx: Float): Boolean =
        xPx.isFinite() && xPx > startPx && xPx < endPx
}

/** One CSS text-shadow layer carried from Spanned to the native Canvas text painter. */
internal data class LegadoPageCssTextShadow(
    val dxPx: Float,
    val dyPx: Float,
    val blurPx: Float,
    /** Relative lengths are retained until the measured text run supplies its computed font size. */
    val dxEm: Float = 0f,
    val dyEm: Float = 0f,
    val blurEm: Float = 0f,
    /** Null means CSS currentColor and is resolved after the final text color is selected. */
    val color: Int?,
) {
    init {
        require(dxPx.isFinite() && dyPx.isFinite() && blurPx.isFinite())
        require(dxEm.isFinite() && dyEm.isFinite() && blurEm.isFinite())
        require(blurPx >= 0f && blurEm >= 0f)
    }

    fun resolve(textSizePx: Float): LegadoPageCssTextShadow {
        require(textSizePx.isFinite() && textSizePx >= 0f)
        return copy(
            dxPx = dxPx + dxEm * textSizePx,
            dyPx = dyPx + dyEm * textSizePx,
            blurPx = blurPx + blurEm * textSizePx,
            dxEm = 0f, dyEm = 0f, blurEm = 0f,
        )
    }
}

/** Styled HTML text remains a distinct column, as in the pinned page model. */
internal data class LegadoPageHtmlColumn(
    override val startPx: Float,
    override val endPx: Float,
    override val chapterStart: Int,
    override val chapterEnd: Int,
    val text: String,
    val textSizePx: Float,
    val textColor: Int?,
    val linkUrl: String?,
    val isHorizontalRule: Boolean = false,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isStrikeThrough: Boolean = false,
    val backgroundColor: Int? = null,
    /** Android SuperscriptSpan/SubscriptSpan baseline shift captured during StaticLayout measurement. */
    val baselineShiftPx: Float = 0f,
    /** Typeface resolved by Android MetricAffectingSpan (e.g. HTML font face). */
    val typeface: Typeface? = null,
    /** Complete shaping state captured from the same MetricAffectingSpan pass as StaticLayout. */
    val textScaleX: Float = 1f,
    val textSkewX: Float = 0f,
    val letterSpacing: Float = 0f,
    /** API 26+ word spacing captured from the HTML MetricAffectingSpan paint. */
    val wordSpacingPx: Float = 0f,
    val isFakeBoldText: Boolean = false,
    val fontFeatureSettings: String? = null,
    val fontVariationSettings: String? = null,
    val textLocales: LocaleList? = null,
    /** Absolute chapter-layout UTF-16 range of the originating URLSpan. */
    val linkSpanStartUtf16: Int? = null,
    val linkSpanEndUtf16: Int? = null,
    /** CSS text-decoration overline is drawn by the Canvas column renderer. */
    val isOverline: Boolean = false,
    /** Explicit CSS decoration color; null means currentColor. */
    val decorationColor: Int? = null,
    /** CSS text-decoration-style supported by the Canvas decoration painter. */
    val decorationStyle: String = "solid",
    /** CSS text-decoration-thickness in measured pixels; null uses auto/from-font fallback. */
    val decorationThicknessPx: Float? = null,
    /** CSS text-underline-offset in measured pixels; positive moves the underline away from the baseline. */
    val decorationOffsetPx: Float = 0f,
    val textShadows: List<LegadoPageCssTextShadow>? = null,
    val rubyBaseText: String? = null,
    val rubyAnnotationText: String? = null,
) : LegadoPageTypedColumn {
    /** First CSS layer, retained for callers that only need a single-layer summary. */
    val textShadow: LegadoPageCssTextShadow? get() = textShadows?.firstOrNull()
    init {
        requireValidColumnRange(startPx, endPx, chapterStart, chapterEnd)
        require(text.length == chapterEnd - chapterStart)
        require(textSizePx.isFinite() && textSizePx > 0f && baselineShiftPx.isFinite())
        require(textScaleX.isFinite() && textScaleX > 0f && textSkewX.isFinite() &&
            letterSpacing.isFinite() && wordSpacingPx.isFinite())
        require(decorationStyle in setOf("solid", "double", "dotted", "dashed", "wavy"))
        require(decorationThicknessPx == null || (decorationThicknessPx.isFinite() && decorationThicknessPx >= 0f))
        require(decorationOffsetPx.isFinite())
        require(textShadows == null || textShadows.size <= 4)
        require((rubyBaseText == null) == (rubyAnnotationText == null))
        require(rubyBaseText == null || (rubyBaseText.isNotBlank() && rubyAnnotationText!!.isNotBlank()))
    }
    override fun isTouch(xPx: Float, yPx: Float, relativeOffsetPx: Float): Boolean =
        xPx.isFinite() && xPx > startPx && xPx < endPx
}

/** An image occupies one layout placeholder in the chapter's UTF-16 coordinate space. */
internal data class LegadoPageImageColumn(
    override val startPx: Float,
    override val endPx: Float,
    override val chapterStart: Int,
    val source: String,
    val imageSize: LegadoPageImageSize?,
    val touchExtensionPx: Float,
    val click: String? = null,
    val reviewCount: Int? = null,
    val reviewIconHeightPx: Float? = null,
    val altText: String? = null,
) : LegadoPageTypedColumn {
    override val chapterEnd: Int get() = chapterStart + 1
    init {
        requireValidColumnRange(startPx, endPx, chapterStart, chapterEnd)
        require(source.isNotBlank())
        require(touchExtensionPx.isFinite() && touchExtensionPx >= 0f)
        require(reviewCount == null || reviewCount > 0)
        require(reviewIconHeightPx == null || (reviewIconHeightPx.isFinite() && reviewIconHeightPx > 0f))
    }
    override fun isTouch(xPx: Float, yPx: Float, relativeOffsetPx: Float): Boolean =
        xPx.isFinite() && xPx > startPx && xPx < endPx + touchExtensionPx
}

/** Upstream ButtonColumn consumes no chapter text but retains the BaseColumn hit area. */
internal data class LegadoPageButtonColumn(
    override val startPx: Float,
    override val endPx: Float,
    override val chapterStart: Int,
    val action: String? = null,
    val label: String = "",
) : LegadoPageTypedColumn {
    override val chapterEnd: Int get() = chapterStart
    init { requireValidColumnRange(startPx, endPx, chapterStart, chapterEnd) }
    override fun isTouch(xPx: Float, yPx: Float, relativeOffsetPx: Float): Boolean =
        xPx.isFinite() && xPx > startPx && xPx < endPx
}

private fun requireValidColumnRange(
    startPx: Float,
    endPx: Float,
    chapterStart: Int,
    chapterEnd: Int,
) {
    require(startPx.isFinite() && endPx.isFinite() && endPx >= startPx)
    require(chapterStart >= 0 && chapterEnd >= chapterStart)
}

internal data class LegadoPageTextParagraph(
    val paragraphNumber: Int,
    val lines: List<LegadoPageTextLine>,
) {
    init {
        require(paragraphNumber > 0 && lines.isNotEmpty())
    }
    val text: String get() = lines.joinToString(separator = "") { it.text }
    val chapterStart: Int get() = lines.first().chapterPosition
    val chapterEnd: Int get() = lines.last().chapterPosition + lines.last().charSize
}

/**
 * Immutable page entity. chapterPosition is taken from the first measured line,
 * never reconstructed by summing page text lengths.
 */
internal class LegadoPageTextPage(
    val index: Int,
    lines: List<LegadoPageTextLine>,
    val heightPx: Float,
    val renderHeightPx: Int = 0,
    val leftLineSize: Int = 0,
    val isComplete: Boolean = false,
    val doublePage: Boolean = false,
) {
    val lines: List<LegadoPageTextLine> = Collections.unmodifiableList(lines.toList())
    val text: String = this.lines.joinToString(separator = "") { it.text }
    val chapterPosition: Int = this.lines.firstOrNull()?.chapterPosition
        ?: error("A measured page must contain at least one line")
    val charSize: Int get() = text.length.coerceAtLeast(1)
    val lineSize: Int get() = lines.size
    val paragraphs: List<LegadoPageTextParagraph> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        buildParagraphsFromLines(lines)
    }

    init {
        require(index >= 0 && lines.isNotEmpty())
        require(heightPx.isFinite() && heightPx >= 0f)
        require(renderHeightPx >= 0 && leftLineSize in 0..lines.size)
        require(lines.zipWithNext().all { (a, b) -> b.chapterPosition >= a.chapterPosition })
    }

    fun getLine(index: Int): LegadoPageTextLine = lines.getOrElse(index) { lines.last() }
}

/**
 * Chapter-scoped pagination state. Pages are immutable snapshots and all source
 * coordinates use UTF-16 offsets, matching Android String and pinned Legado.
 */
internal class LegadoPageTextChapter(
    val chapterIndex: Int,
    val chapterUrl: String,
    val title: String,
    val chapterTextLength: Int,
    val titleLayoutLength: Int,
    pages: List<LegadoPageTextPage>,
    val isCompleted: Boolean,
) {
    val pages: List<LegadoPageTextPage> = Collections.unmodifiableList(pages.toList())
    val pageSize: Int get() = pages.size
    val lastIndex: Int get() = pages.lastIndex
    val lastPage: LegadoPageTextPage? get() = pages.lastOrNull()
    val lastReadLength: Int get() = getReadLength(lastIndex)
    val paragraphs: List<LegadoPageTextParagraph> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        buildParagraphsFromLines(pages.flatMap { it.lines })
    }
    val pageParagraphs: List<LegadoPageTextParagraph> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        // Pinned TextChapter.pageParagraphsInternal keeps one paragraph segment
        // per page and renumbers those segments for page-list navigation.
        pages.flatMap { it.paragraphs }.mapIndexed { index, paragraph ->
            LegadoPageTextParagraph(index + 1, paragraph.lines)
        }
    }

    init {
        require(chapterIndex >= 0 && chapterUrl.isNotBlank())
        require(chapterTextLength >= 0 && titleLayoutLength >= 0)
        require(pages.zipWithNext().all { (a, b) -> b.chapterPosition >= a.chapterPosition })
        require(pages.isEmpty() || pages.first().chapterPosition == 0) {
            "The first measured page must begin at layout offset zero"
        }
        val layoutLength = titleLayoutLength.toLong() + chapterTextLength.toLong()
        require(pages.all { page ->
            page.lines.all { line ->
                line.chapterPosition.toLong() + line.charSize.toLong() <= layoutLength
            }
        }) { "Measured page lines exceed the chapter's UTF-16 layout range" }

        // Page/line builders remain mutable through measurement, review-column
        // attachment and double-page composition. Freeze only at the final
        // chapter boundary so the published page graph is actually immutable.
        this.pages.forEach { page -> page.lines.forEach(LegadoPageTextLine::freeze) }
    }

    fun getPage(index: Int): LegadoPageTextPage? = pages.getOrNull(index)
    fun getPageByReadPos(readPos: Int): LegadoPageTextPage? = getPage(getPageIndexByCharIndex(readPos))

    /** Returns the page whose measured start is the greatest offset <= readPos. */
    fun getPageIndexByCharIndex(readPos: Int): Int {
        if (pages.isEmpty()) return -1
        var low = 0
        var high = pages.lastIndex
        var result = 0
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (pages[middle].chapterPosition <= readPos) {
                result = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return result
    }

    /** Pinned contract: page read length is its actual TextPage.chapterPosition. */
    fun getReadLength(pageIndex: Int): Int {
        if (pageIndex < 0 || pages.isEmpty()) return 0
        return pages[pageIndex.coerceAtMost(lastIndex)].chapterPosition
    }

    fun getNextPageLength(readPosition: Int): Int {
        val next = getPageIndexByCharIndex(readPosition) + 1
        return if (next in pages.indices) getReadLength(next) else -1
    }

    fun getPrevPageLength(readPosition: Int): Int {
        val previous = getPageIndexByCharIndex(readPosition) - 1
        return if (previous in pages.indices) getReadLength(previous) else -1
    }

    fun getContent(): String = pages.joinToString(separator = "") { it.text }
    fun getUnRead(pageIndex: Int): String =
        pages.drop(pageIndex.coerceAtLeast(0)).joinToString(separator = "") { it.text }

    fun isLastIndex(index: Int): Boolean = isCompleted && index >= lastIndex
    fun isLastIndexCurrent(index: Int): Boolean = index >= lastIndex
}

private fun buildParagraphsFromLines(lines: List<LegadoPageTextLine>): List<LegadoPageTextParagraph> {
    val grouped = LinkedHashMap<Int, MutableList<LegadoPageTextLine>>()
    lines.filter { it.paragraphNumber > 0 }.forEach { line ->
        grouped.getOrPut(line.paragraphNumber) { ArrayList() }.add(line)
    }
    return grouped.map { (number, paragraphLines) ->
        LegadoPageTextParagraph(number, Collections.unmodifiableList(paragraphLines.toList()))
    }
}
