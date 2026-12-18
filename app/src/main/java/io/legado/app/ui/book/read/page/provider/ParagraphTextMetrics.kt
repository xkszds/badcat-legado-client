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
) {

    /** Original chapter-text UTF-16 offset for a code-point boundary; size maps to text end. */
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
            chapterStartUtf16 = utf16OffsetAt(wordStart),
            chapterEndUtf16 = utf16OffsetAt(wordEnd),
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
        val lineCount = layout.lineCount
        if (lineCount == 0) return emptyList()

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
            error("ZhLayout returned a boundary inside a Unicode code point: $utf16Offset")
        }

        return List(lineCount) { lineIndex ->
            val startOffset = layout.getLineStart(lineIndex)
            val endOffset = if (lineIndex + 1 < lineCount) {
                layout.getLineStart(lineIndex + 1)
            } else {
                text.length
            }
            require(startOffset < endOffset) { "ZhLayout returned an empty or reversed line" }
            val startWord = wordBoundary(startOffset)
            val endWord = wordBoundary(endOffset)
            measureLine(
                wordStart = startWord,
                wordEnd = endWord,
                compressAtLineEnd = lineIndex < lineCount - 1,
            )
        }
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
        ): ParagraphTextMetrics {
            require(excludedPositions == null || excludedPositions.size == text.length) {
                "Excluded punctuation positions must use UTF-16 chapter-text offsets"
            }
            val (measuredWords, measuredWidths) = TextMeasure(paint).measureTextSplit(text)
            val words = measuredWords.toList()
            val utf16Starts = IntArray(words.size)
            val utf16Widths = FloatArray(text.length)
            var utf16Offset = 0
            for (index in words.indices) {
                utf16Starts[index] = utf16Offset
                // TextMeasure returns one width per code point. A supplementary code
                // point occupies two UTF-16 slots; only its leading slot is measurable.
                utf16Widths[utf16Offset] = measuredWidths[index]
                utf16Offset += words[index].length
            }
            check(utf16Offset == text.length) { "TextMeasure tokenization lost UTF-16 positions" }

            val compressor = PunctuationCompressor(paint)
            compressor.beginParagraph(
                text = text,
                widths = utf16Widths,
                mode = mode,
                excludedPositions = excludedPositions?.copyOf(),
            )
            val widths = words.indices.map { utf16Widths[utf16Starts[it]] }.toMutableList()
            return ParagraphTextMetrics(words, widths, utf16Starts, compressor, mode, text.length)
        }
    }
}
