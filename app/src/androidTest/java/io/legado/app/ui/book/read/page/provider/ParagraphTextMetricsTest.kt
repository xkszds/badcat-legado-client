package io.legado.app.ui.book.read.page.provider

import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PunctuationCompressMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ParagraphTextMetricsTest {

    private fun paint() = TextPaint().apply { textSize = 24f }

    @Test
    fun codePointWidthsStayAlignedWithUtf16CompressorPositions() {
        val metrics = ParagraphTextMetrics.measure(
            paint(), "甲😀」「乙", PunctuationCompressMode.Adjacent
        )

        assertEquals(listOf("甲", "😀", "」", "「", "乙"), metrics.words)
        assertEquals(metrics.words.size, metrics.widths.size)
        assertEquals(listOf(0, 1, 3, 4, 5, 6), (0..metrics.words.size).map(metrics::utf16OffsetAt))
        assertTrue(metrics.widths[2] < 24f)
        assertTrue(metrics.widths[3] < 24f)
        assertNotNull(metrics.lineDrawOffsets(2, 4))
    }

    @Test
    fun lineEndCompressionUsesTheOriginalParagraphOffsetAfterSupplementaryCharacters() {
        val metrics = ParagraphTextMetrics.measure(
            paint(), "甲😀乙。", PunctuationCompressMode.LineEnd
        )
        val before = metrics.widths.last()

        assertTrue(metrics.compressLineEnd(0, metrics.words.size))
        assertTrue(metrics.widths.last() < before)
        assertNotNull(metrics.lineDrawOffsets(3, 4))
    }



    @Test
    fun zhLineBreakerProducesContiguousUtf16AlignedMeasuredLines() {
        val text = "春眠不觉晓，处处闻啼鸟。"
        val metrics = ParagraphTextMetrics.measure(
            paint(), text, PunctuationCompressMode.LineEnd
        )

        val lines = metrics.breakIntoZhLines(
            paint = paint(),
            lineWidth = 78,
            indentSize = 2,
        )

        assertTrue(lines.size > 1)
        assertEquals(text, lines.joinToString(separator = "") { it.text })
        assertEquals(0, lines.first().chapterStartUtf16)
        assertEquals(text.length, lines.last().chapterEndUtf16)
        lines.zipWithNext().forEach { (left, right) ->
            assertEquals(left.chapterEndUtf16, right.chapterStartUtf16)
        }
        assertTrue(lines.dropLast(1).all { it.compressedPunctuation })
    }

    @Test
    fun zhLineBreakerKeepsSupplementaryCharactersOnCodePointBoundaries() {
        val text = "甲😀乙，丙丁。"
        val metrics = ParagraphTextMetrics.measure(
            paint(), text, PunctuationCompressMode.None
        )

        val lines = metrics.breakIntoZhLines(
            paint = paint(),
            lineWidth = 48,
            indentSize = 0,
        )

        assertEquals(text, lines.joinToString(separator = "") { it.text })
        assertTrue(lines.all { line ->
            line.chapterStartUtf16 !in 2 until 3 && line.chapterEndUtf16 !in 2 until 3
        })
    }


    @Test
    fun staticLayoutLinesUseTheSameMeasuredUtf16Adapter() {
        val text = "A paragraph with 😀 supplementary text that wraps."
        val paint = paint()
        val metrics = ParagraphTextMetrics.measure(
            paint, text, PunctuationCompressMode.None
        )
        val layout = android.text.StaticLayout.Builder
            .obtain(text, 0, text.length, paint, 72)
            .setIncludePad(true)
            .setLineSpacing(0f, 1f)
            .build()

        val lines = metrics.measureLayoutLines(layout)

        assertTrue(lines.size > 1)
        assertEquals(text, lines.joinToString(separator = "") { it.text })
        assertEquals(0, lines.first().chapterStartUtf16)
        assertEquals(text.length, lines.last().chapterEndUtf16)
        lines.zipWithNext().forEach { (left, right) ->
            assertEquals(left.chapterEndUtf16, right.chapterStartUtf16)
        }
        assertTrue(lines.all { line ->
            line.chapterStartUtf16 !in 35 until 36 && line.chapterEndUtf16 !in 35 until 36
        })
    }

    @Test
    fun measuredLineRetainsChapterUtf16OffsetsAndCompressedGlyphMetrics() {
        val metrics = ParagraphTextMetrics.measure(
            paint(), "甲😀乙。", PunctuationCompressMode.LineEnd
        )

        val line = metrics.measureLine(wordStart = 1, wordEnd = 4, compressAtLineEnd = true)

        assertEquals("😀乙。", line.text)
        assertEquals(1, line.chapterStartUtf16)
        assertEquals(5, line.chapterEndUtf16)
        assertEquals(3, line.wordWidths.size)
        assertEquals(line.wordWidths.sum(), line.measuredWidth, 0.001f)
        assertTrue(line.compressedPunctuation)
        assertNotNull(line.drawOffsets)
    }


    @Test
    fun measuredLineAddsAbsoluteChapterBaseWithoutChangingParagraphLocalCompressionOffsets() {
        val text = "甲😀乙。"
        val metrics = ParagraphTextMetrics.measure(
            paint(), text, PunctuationCompressMode.LineEnd, chapterStartUtf16 = 41
        )

        val line = metrics.measureLine(wordStart = 1, wordEnd = 4, compressAtLineEnd = true)

        assertEquals("😀乙。", line.text)
        assertEquals(42, line.chapterStartUtf16)
        assertEquals(46, line.chapterEndUtf16)
        assertEquals(1, metrics.utf16OffsetAt(1))
        assertTrue(line.compressedPunctuation)
    }

    @Test
    fun staticLayoutAdapterAddsChapterBaseToEveryWrappedLineBoundary() {
        val text = "A later paragraph with 😀 text that wraps."
        val paint = paint()
        val metrics = ParagraphTextMetrics.measure(
            paint, text, PunctuationCompressMode.None, chapterStartUtf16 = 120
        )
        val layout = android.text.StaticLayout.Builder
            .obtain(text, 0, text.length, paint, 72)
            .setIncludePad(true)
            .setLineSpacing(0f, 1f)
            .build()

        val lines = metrics.measureLayoutLines(layout)

        assertTrue(lines.size > 1)
        assertEquals(120, lines.first().chapterStartUtf16)
        assertEquals(120 + text.length, lines.last().chapterEndUtf16)
        lines.zipWithNext().forEach { (left, right) ->
            assertEquals(left.chapterEndUtf16, right.chapterStartUtf16)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun measuredLineRejectsEmptyRange() {
        val metrics = ParagraphTextMetrics.measure(
            paint(), "正文", PunctuationCompressMode.None
        )
        metrics.measureLine(1, 1)
    }

    @Test
    fun excludedUtf16PositionsAreNotCompressed() {
        val text = "甲😀」「乙"
        val excluded = BooleanArray(text.length).apply { this[3] = true }
        val metrics = ParagraphTextMetrics.measure(
            paint(), text, PunctuationCompressMode.All, excluded
        )

        assertTrue(metrics.widths[2] < 24f)
        assertEquals(24f, metrics.widths[3], 0.01f)
        assertFalse(metrics.compressLineEnd(0, metrics.words.size))
    }


    @Test
    fun excludedPunctuationPositionsStayParagraphLocalWhenChapterBaseIsNonZero() {
        val text = "甲😀」「乙"
        val excluded = BooleanArray(text.length).apply { this[3] = true }
        val metrics = ParagraphTextMetrics.measure(
            paint(), text, PunctuationCompressMode.All, excluded,
            chapterStartUtf16 = 100
        )

        assertTrue(metrics.widths[2] < 24f)
        assertEquals(24f, metrics.widths[3], 0.01f)
        val line = metrics.measureLine(0, metrics.words.size)
        assertEquals(100, line.chapterStartUtf16)
        assertEquals(106, line.chapterEndUtf16)
    }

    @Test(expected = IllegalArgumentException::class)
    fun excludedPositionsMustUseChapterUtf16Offsets() {
        ParagraphTextMetrics.measure(
            paint(), "😀。", PunctuationCompressMode.All, booleanArrayOf(false, false)
        )
    }
}
