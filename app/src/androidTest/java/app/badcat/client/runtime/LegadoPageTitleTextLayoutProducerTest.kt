package app.badcat.client.runtime

import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.help.HighlightStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageTitleTextLayoutProducerTest {

    private fun paint() = TextPaint().apply { textSize = 20f }

    @Test
    fun titleTextUsesTitleModeUtf16PositionsAndConfiguredTopSpacing() {
        val result = LegadoPageTitleTextLayoutProducer.produce(
            text = "Chapter 😀 title",
            paint = paint(),
            chapterStartUtf16 = 0,
            topPx = 12f,
            lineWidthPx = 320,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1.1f,
            titleTopSpacingPx = 18f,
            paragraphSpacingTenths = 5f,
            visibleHeightPx = 600,
            punctuationMode = PunctuationCompressMode.All,
            useZhLayout = false,
        )

        assertEquals("Chapter 😀 title", result.measuredLines.joinToString("") { it.text })
        assertEquals(16, result.titleLayoutLengthUtf16)
        assertEquals(18f, result.measuredLines.first().lineTopPx)
        assertTrue(result.measuredLines.all { it.isTitle })
        assertTrue(result.measuredLines.all { it.paragraphNumber == 0 })
    }

    @Test
    fun titleMetricHighlightIsMeasuredBeforeNativeTitleColumnsArePublished() {
        val plain = LegadoPageTitleTextLayoutProducer.produce(
            text = "W", paint = paint(), chapterStartUtf16 = 0, topPx = 0f,
            lineWidthPx = 300, lineHeightPx = 28f, lineSpacingMultiplier = 1f,
            titleTopSpacingPx = 0f, paragraphSpacingTenths = 0f, visibleHeightPx = 600,
            punctuationMode = PunctuationCompressMode.None, useZhLayout = false,
        )
        val highlighted = LegadoPageTitleTextLayoutProducer.produce(
            text = "W", paint = paint(), chapterStartUtf16 = 0, topPx = 0f,
            lineWidthPx = 300, lineHeightPx = 28f, lineSpacingMultiplier = 1f,
            titleTopSpacingPx = 0f, paragraphSpacingTenths = 0f, visibleHeightPx = 600,
            punctuationMode = PunctuationCompressMode.None, useZhLayout = false,
            highlightRanges = listOf(LegadoPageHighlightRange(0, 1, HighlightStyle(fontSize = 40f))),
        )
        val plainColumn = plain.measuredLines.single().columns.filterIsInstance<LegadoPageTextColumn>().single()
        val highlightedColumn = highlighted.measuredLines.single().columns.filterIsInstance<LegadoPageTextColumn>().single()
        assertTrue(highlightedColumn.endPx - highlightedColumn.startPx > plainColumn.endPx - plainColumn.startPx)
        assertTrue(highlighted.measuredLines.single().lineBottomPx > plain.measuredLines.single().lineBottomPx)
        assertEquals(1, highlighted.titleLayoutLengthUtf16)
    }

    @Test
    fun centeredTitleMovesMeasuredColumnsWithoutChangingChapterOffsets() {
        val result = LegadoPageTitleTextLayoutProducer.produce(
            text = "Title",
            paint = paint(),
            chapterStartUtf16 = 7,
            topPx = 0f,
            lineWidthPx = 300,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            titleTopSpacingPx = 0f,
            paragraphSpacingTenths = 0f,
            visibleHeightPx = 600,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            alignment = LegadoPageTitleTextLayoutProducer.Alignment.CENTER,
        )

        val line = result.measuredLines.single()
        val columns = line.columns.filterIsInstance<LegadoPageTextColumn>()
        assertEquals(7, line.chapterPosition)
        assertEquals(7, columns.first().chapterStart)
        assertTrue(columns.first().startPx > 0f)
        assertEquals(300f, line.columns.maxOf { it.endPx } + line.columns.minOf { it.startPx }, 0.01f)
    }

    @Test
    fun emptyContentCentersTitleVerticallyButHonorsTopSpacingFloor() {
        val centered = LegadoPageTitleTextLayoutProducer.produce(
            text = "Title",
            paint = paint(),
            chapterStartUtf16 = 0,
            topPx = 0f,
            lineWidthPx = 300,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            titleTopSpacingPx = 10f,
            paragraphSpacingTenths = 0f,
            visibleHeightPx = 600,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            centerVertically = true,
        )
        assertEquals(286f, centered.measuredLines.single().lineTopPx, 0.01f)

        val floored = LegadoPageTitleTextLayoutProducer.produce(
            text = "Title",
            paint = paint(),
            chapterStartUtf16 = 0,
            topPx = 0f,
            lineWidthPx = 300,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            titleTopSpacingPx = 300f,
            paragraphSpacingTenths = 0f,
            visibleHeightPx = 600,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            centerVertically = true,
        )
        assertEquals(300f, floored.measuredLines.single().lineTopPx, 0.01f)
    }
}
