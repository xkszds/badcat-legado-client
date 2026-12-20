package io.legado.app.ui.book.read.page.provider

import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode

/**
 * Immutable paragraph tokenization plus the mutable width/position state used while
 * placing its lines. Word indexes are Unicode code points; compressor positions are
 * UTF-16 offsets, matching Legado's BookContent and TextPage position contract.
 *
 * This is the narrow adapter between TextMeasure and the pinned punctuation compressor.
 * The page producer can retain one instance for a paragraph and ask it for line-end
 * compression and glyph offsets without reconstructing positions from rendered widths.
 */
internal class ParagraphTextMetrics private constructor(
    val words: List<String>,
    val widths: MutableList<Float>,
    private val utf16Starts: IntArray,
    private val compressor: PunctuationCompressor,
    private val mode: PunctuationCompressMode,
    private val textLength: Int,
    private val chapterStartUtf16Base: Int,
) {

    /** Paragraph-local UTF-16 offset for a code-point boundary; size maps to paragraph end. */
    fun utf16OffsetAt(wordIndex: Int): Int {
        require(wordIndex in 0..words.size)
        return if (wordIndex == words.size) textLength else utf16Starts[wordIndex]
    }

    /**
     * Builds the measured data for one line selected by the paragraph line breaker.
     *
     * Line ranges are half-open code-point indexes. The returned chapter offsets are
     * original UTF-16 positions, not rendered-width sums. Call this in source line
     * order because line-end compression updates the paragraph's shared width state.
     */
    fun measureLine(
        wordStart: Int,
        wordEnd: Int,
        compressAtLineEnd: Boolean = false,
    ): ParagraphLineMetrics {
        require(wordStart in 0..words.size && wordEnd in wordStart..words.size)
        require(wordStart < wordEnd) { "A measured text line must contain at least one code point" }
        val compressed = compressAtLineEnd && this.compressLineEnd(wordStart, wordEnd)
        val lineWidths = widths.subList(wordStart, wordEnd).toList()
        val drawOffsets = lineDrawOffsets(wordStart, wordEnd)
        return ParagraphLineMetrics(
            text = words.subList(wordStart, wordEnd).joinToString(separator = ""),
            chapterStartUtf16 = chapterStartUtf16Base + utf16OffsetAt(wordStart),
            chapterEndUtf16 = chapterStartUtf16Base + utf16OffsetAt(wordEnd),
            wordWidths = lineWidths,
            measuredWidth = lineWidths.sum(),
            drawOffsets = drawOffsets,
            compressedPunctuation = compressed || drawOffsets != null,
        )
    }

    /**
     * Runs the pinned Chinese line breaker and turns its UTF-16 line boundaries into
     * measured source-aligned line records. The breaker is fed the same paragraph
     * widths that punctuation compression initialized; non-final lines then receive
     * the upstream line-end compression in reading order.
     */
    fun breakIntoZhLines(
        paint: TextPaint,
        lineWidth: Int,
        indentSize: Int,
        firstLineExtra: Float = 0f,
    ): List<ParagraphLineMetrics> {
        require(lineWidth > 0)
        require(indentSize >= 0)
        if (words.isEmpty()) return emptyList()
        val text = words.joinToString(separator = "")
        val layout = ZhLayout(
            text = text,
            textPaint = paint,
            width = lineWidth,
            words = words,
            widths = widths,
            indentSize = indentSize,
            firstLineExtra = firstLineExtra,
        )
        return measureLayoutLines(layout)
    }

    /**
     * Adapts the exact UTF-16 line ranges emitted by Android Layout or ZhLayout.
     * This keeps StaticLayout and Chinese punctuation-aware wrapping on one measured
     * line path, including the original non-final-line compression rule.
     */
    fun measureLayoutLines(layout: android.text.Layout): List<ParagraphLineMetrics> {
        val text = words.joinToString(separator = "")
        require(layout.text.toString() == text) {
            "Layout text must match the measured paragraph exactly"
        }
        if (layout.lineCount == 0) return emptyList()

        fun wordBoundary(utf16Offset: Int): Int {
            var low = 0
            var high = words.size
            while (low <= high) {
                val middle = (low + high) ushr 1
                val candidate = utf16OffsetAt(middle)
                when {
                    candidate < utf16Offset -> low = middle + 1
                    candidate > utf16Offset -> high = middle - 1
                    else -> return middle
                }
            }
            error("Layout returned a boundary inside a Unicode code point: $utf16Offset")
        }

        val measuredLines = ArrayList<ParagraphLineMetrics>(layout.lineCount)
        for (lineIndex in 0 until layout.lineCount) {
            val startOffset = layout.getLineStart(lineIndex)
            val endOffset = layout.getLineEnd(lineIndex)
            require(startOffset in 0..text.length && endOffset in startOffset..text.length) {
                "Layout returned an invalid UTF-16 line range: $startOffset..$endOffset"
            }
            if (startOffset == endOffset) continue
            val startWord = wordBoundary(startOffset)
            val endWord = wordBoundary(endOffset)
            measuredLines += measureLine(
                wordStart = startWord,
                wordEnd = endWord,
                compressAtLineEnd = lineIndex < layout.lineCount - 1,
            )
        }
        return measuredLines
    }

    /** Applies pinned line-end compression to a half-open range of code-point indexes. */
    fun compressLineEnd(wordStart: Int, wordEnd: Int): Boolean {
        require(wordStart in 0..words.size && wordEnd in wordStart..words.size)
        if (!mode.compressLineEnd || wordStart == wordEnd) return false
        return compressor.compressLineEnd(
            words.subList(wordStart, wordEnd),
            widths.subList(wordStart, wordEnd),
            utf16Starts[wordStart],
        )
    }

    /** Returns glyph offsets for a half-open line range after paragraph/line compression. */
    fun lineDrawOffsets(wordStart: Int, wordEnd: Int): FloatArray? {
        require(wordStart in 0..words.size && wordEnd in wordStart..words.size)
        if (wordStart == wordEnd) return null
        return compressor.lineDrawOffsets(
            words.subList(wordStart, wordEnd),
            utf16Starts[wordStart],
        )
    }

    companion object {
        fun measure(
            paint: TextPaint,
            text: String,
            mode: PunctuationCompressMode,
            excludedPositions: BooleanArray? = null,
            chapterStartUtf16: Int = 0,
            widthOverrides: Map<Int, Float> = emptyMap(),
        ): ParagraphTextMetrics {
            require(chapterStartUtf16 >= 0 && chapterStartUtf16 <= Int.MAX_VALUE - text.length) {
                "Paragraph chapter start must fit the absolute UTF-16 chapter range"
            }
            require(excludedPositions == null || excludedPositions.size == text.length) {
                "Excluded punctuation positions must use paragraph-local UTF-16 offsets"
            }
            require(widthOverrides.all { (offset, width) ->
                offset in 0 until text.length && width.isFinite() && width >= 0f
            }) { "Width overrides must target valid UTF-16 offsets and finite non-negative widths" }
            val (measuredWords, measuredWidths) = TextMeasure(paint).measureTextSplit(text)
            val words = measuredWords.toList()
            val adjustedWidths = measuredWidths.toMutableList()
            val utf16Starts = IntArray(words.size)
            val utf16Widths = FloatArray(text.length)
            var utf16Offset = 0
            for (index in words.indices) {
                utf16Starts[index] = utf16Offset
                widthOverrides[utf16Offset]?.let { adjustedWidths[index] = it }
                // TextMeasure returns one width per code point. A supplementary code
                // point occupies two UTF-16 slots; only its leading slot is measurable.
                utf16Widths[utf16Offset] = adjustedWidths[index]
                utf16Offset += words[index].length
            }
            check(utf16Offset == text.length) { "TextMeasure tokenization lost UTF-16 positions" }
            require(widthOverrides.keys.all { it in utf16Starts }) {
                "Width overrides must target the start of a Unicode code point"
            }

            val compressor = PunctuationCompressor(paint)
            compressor.beginParagraph(
                text = text,
                widths = utf16Widths,
                mode = mode,
                excludedPositions = excludedPositions?.copyOf(),
            )
            val widths = words.indices.map { utf16Widths[utf16Starts[it]] }.toMutableList()
            return ParagraphTextMetrics(
                words, widths, utf16Starts, compressor, mode, text.length, chapterStartUtf16
            )
        }
    }
}


/** One source-aligned measured line emitted by the pinned paragraph line breaker. */
internal data class ParagraphLineMetrics(
    val text: String,
    val chapterStartUtf16: Int,
    val chapterEndUtf16: Int,
    val wordWidths: List<Float>,
    val measuredWidth: Float,
    val drawOffsets: FloatArray?,
    val compressedPunctuation: Boolean,
) {
    init {
        require(chapterStartUtf16 >= 0)
        require(chapterEndUtf16 > chapterStartUtf16)
        require(wordWidths.isNotEmpty())
        require(measuredWidth >= 0f)
    }
}
