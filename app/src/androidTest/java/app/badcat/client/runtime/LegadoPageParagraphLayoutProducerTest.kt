package app.badcat.client.runtime

import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PunctuationCompressMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageParagraphLayoutProducerTest {

    private fun paint() = TextPaint().apply { textSize = 20f }

    @Test
    fun staticLayoutProducerEmitsWrappedLinesWithAbsoluteUtf16Positions() {
        val text = "A paragraph with 😀 supplementary text that wraps."
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = text,
            paint = paint(),
            chapterStartUtf16 = 73,
            paragraphNumber = 4,
            topPx = 12f,
            lineWidthPx = 64,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1.15f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )

        assertTrue(lines.size > 1)
        assertEquals(text, lines.joinToString("") { it.text })
        assertEquals(73, lines.first().chapterPosition)
        assertEquals(73 + text.length, lines.last().chapterPosition + lines.last().text.length)
        assertTrue(lines.all { it.paragraphNumber == 4 })
        assertTrue(lines.all { it.lineBasePx in it.lineTopPx..it.lineBottomPx })
        lines.zipWithNext().forEach { (left, right) ->
            assertTrue(right.lineTopPx > left.lineTopPx)
        }
    }

    @Test
    fun zhLayoutProducerRetainsParagraphLocalCompressionAndTitleOptOut() {
        val text = "春眠不觉晓，处处闻啼鸟。"
        val body = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 20, 2, 0f, 70, 26f, 1f,
            PunctuationCompressMode.LineEnd, true, indentCodePoints = 2,
        )
        val title = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 20, 0, 0f, 70, 26f, 1f,
            PunctuationCompressMode.All, true, isTitle = true,
        )

        assertTrue(body.size > 1)
        assertEquals(text, body.joinToString("") { it.text })
        assertEquals(text, title.joinToString("") { it.text })
        assertEquals(20, body.first().chapterPosition)
        assertTrue(body.zipWithNext().all { (a, b) ->
            a.chapterPosition + a.text.length == b.chapterPosition
        })
        assertTrue(title.all { it.isTitle })
    }

    @Test
    fun naturalMeasuredColumnsRetainUtf16RangesAndPunctuationDrawOffsets() {
        val text = "甲😀乙。"
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = text,
            paint = paint(),
            chapterStartUtf16 = 51,
            paragraphNumber = 3,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.All,
            useZhLayout = false,
        )

        val line = lines.single()
        val columns = line.columns.filterIsInstance<LegadoPageTextColumn>()
        assertEquals(listOf("甲", "😀", "乙", "。"), columns.map { it.text })
        assertEquals(listOf(51, 52, 54, 55), columns.map { it.chapterStart })
        assertEquals(listOf(52, 54, 55, 56), columns.map { it.chapterEnd })
        assertTrue(columns.all { it.endPx >= it.startPx })
        assertTrue(columns.last().drawOffsetPx != 0f)
    }

    @Test
    fun firstBodyLineUsesUpstreamNaturalIndentColumnCoordinates() {
        val text = "甲乙丙丁"
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 200, 28f, 1f,
            PunctuationCompressMode.None, false, indentCodePoints = 2,
        )
        val columns = lines.single().columns.filterIsInstance<LegadoPageTextColumn>()
        assertEquals(4, columns.size)
        assertTrue(columns[1].startPx > columns[0].startPx)
        assertEquals(columns[1].endPx, columns[2].startPx, 0.01f)
    }


    @Test
    fun fullJustificationUsesPinnedFirstAndMiddleLineAlgorithmsButLeavesFinalLineNatural() {
        val text = "天地玄黄宇宙洪荒日月盈昃"
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = text,
            paint = paint(),
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 75,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = true,
            indentCodePoints = 2,
            fullJustify = true,
            isParagraphFinalLine = false,
        )
        assertTrue(lines.size > 1)
        assertTrue(lines.first().indentWidthPx > 0f)
        assertTrue(lines.first().columns.isNotEmpty())
        assertTrue(lines.first().justifyGapPx >= 0f)

        val finalLine = LegadoPageParagraphLayoutProducer.produce(
            text = "天地玄黄",
            paint = paint(),
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 200,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            fullJustify = true,
            isParagraphFinalLine = true,
        ).single()
        assertEquals(0f, finalLine.justifyGapPx, 0f)
        assertEquals(false, finalLine.justifyUsesWordSpacing)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPaintMetricsThatCannotFitTheRequestedLineHeight() {
        LegadoPageParagraphLayoutProducer.produce(
            "正文", paint(), 0, 0, 0f, 100, 1f, 1f,
            PunctuationCompressMode.None, false,
        )
    }
}
