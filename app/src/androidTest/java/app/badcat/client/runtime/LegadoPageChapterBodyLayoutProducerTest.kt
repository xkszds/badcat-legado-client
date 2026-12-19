package app.badcat.client.runtime

import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PunctuationCompressMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageChapterBodyLayoutProducerTest {

    @Test
    fun measuresPlainTextAndKeepsNewPageDirectiveOutOfLayoutOffsets() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("第一段", "[newpage]", "Second paragraph"),
            adaptSpecialStyle = true,
        )
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 37,
            firstParagraphNumber = 5,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )

        assertTrue(result.isComplete)
        assertEquals(listOf(37, 41), result.measuredLines.map { it.chapterPosition })
        assertEquals(listOf(41), result.pageBreakOffsets)
        assertEquals(59, result.nextLayoutPositionUtf16)
        assertEquals(7, result.nextParagraphNumber)
        assertEquals("第一段Second paragraph", result.measuredLines.joinToString("") { it.text })
    }

    @Test
    fun stopsBeforeHtmlInsteadOfFlatteningItIntoPlainText() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("plain", "<usehtml><b>rich</b></usehtml>", "later"),
            adaptSpecialStyle = true,
        )
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan, TextPaint().apply { textSize = 20f }, 0, 0, 0f, 240, 28f, 1f,
            PunctuationCompressMode.None, false,
        )

        assertFalse(result.isComplete)
        assertEquals(1, result.unsupportedBlockIndex)
        assertEquals(6, result.nextLayoutPositionUtf16)
        assertEquals(listOf(0), result.measuredLines.map { it.chapterPosition })
    }

    @Test
    fun stopsBeforeInlineImageUntilImageColumnsCanBeMeasured() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("before <img src=\"cover.png\"> after", "later"),
            adaptSpecialStyle = true,
        )
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan, TextPaint().apply { textSize = 20f }, 0, 0, 0f, 240, 28f, 1f,
            PunctuationCompressMode.None, false,
        )

        assertEquals(0, result.unsupportedBlockIndex)
        assertTrue(result.measuredLines.isEmpty())
        assertEquals(0, result.nextLayoutPositionUtf16)
    }
}
