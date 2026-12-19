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

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPaintMetricsThatCannotFitTheRequestedLineHeight() {
        LegadoPageParagraphLayoutProducer.produce(
            "正文", paint(), 0, 0, 0f, 100, 1f, 1f,
            PunctuationCompressMode.None, false,
        )
    }
}
