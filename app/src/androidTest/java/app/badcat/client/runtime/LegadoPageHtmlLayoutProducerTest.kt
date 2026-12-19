package app.badcat.client.runtime

import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageHtmlLayoutProducerTest {
    @Test
    fun measuresStyledTextLinksButtonsAndHorizontalRulesAsTypedColumns() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = "<b>Bold</b> <a href='https://example.test'>link</a><button>Open@onclick:open()</button><hr>",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 12,
            paragraphNumber = 3,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 300,
        )

        assertTrue(result.isComplete)
        assertEquals(
            12 + result.measuredLines.sumOf { it.text.length } + 1,
            result.nextLayoutPositionUtf16,
        )
        val columns = result.measuredLines.flatMap { it.columns }
        assertTrue(columns.filterIsInstance<LegadoPageHtmlColumn>().any { it.text == "B" })
        assertTrue(columns.filterIsInstance<LegadoPageHtmlColumn>()
            .any { it.linkUrl == "https://example.test" })
        assertTrue(columns.filterIsInstance<LegadoPageButtonColumn>()
            .any { it.action == "open()" })
        assertTrue(columns.filterIsInstance<LegadoPageHtmlColumn>()
            .any { it.isHorizontalRule })
    }
    @Test
    fun htmlInlineImageUsesCapturedDimensionsDuringStaticLayoutMeasurement() {
        val source = """cover.png,{"style":"text","width":"50%","click":"open"}"""
        val encodedSource = source.replace('"', "&quot;")
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """<img src="$encodedSource">""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = mapOf(source to LegadoPageImageSize(80, 40)),
            visibleWidthPx = 300,
        )
        val image = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(result.isComplete)
        assertEquals(LegadoPageImageSize(150, 75), image.imageSize)
        assertEquals("open", image.click)
        assertEquals(150f, image.endPx - image.startPx, 1f)
    }

}
