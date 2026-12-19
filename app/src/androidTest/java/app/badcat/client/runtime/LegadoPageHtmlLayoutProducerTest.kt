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

    @Test
    fun htmlStandaloneImageUsesPinnedImagePageGeometryAndRetainsClick() {
        val source = """diagram.png,{"style":"SINGLE","click":"open-diagram"}"""
        val encodedSource = source.replace('"', "&quot;")
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = """before<img src="$encodedSource">after""",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 7,
            paragraphNumber = 4,
            topPx = 12f,
            lineWidthPx = 300,
            imageStyle = "FULL",
            imageSizes = mapOf(source to LegadoPageImageSize(120, 60)),
            visibleWidthPx = 300,
            visibleHeightPx = 200,
        )
        assertTrue(result.isComplete)
        val imageLine = result.measuredLines.filter { it.isImage }.single()
        val imageColumn = imageLine.columns.filterIsInstance<LegadoPageImageColumn>().single()
        assertEquals(7 + "before".length, imageLine.chapterPosition)
        assertEquals("open-diagram", imageColumn.click)
        assertEquals(150f, imageLine.lineBottomPx - imageLine.lineTopPx, 1f)
        assertTrue(imageLine.startsNewPage)
        assertTrue(result.measuredLines.any { it.text.contains("before") })
        assertTrue(result.measuredLines.any { it.text.contains("after") })
        assertTrue(result.measuredLines.zipWithNext().all { (a, b) -> b.chapterPosition >= a.chapterPosition })
    }


    @Test
    fun htmlInlineStyleSpansSurviveMeasurementAsNativeColumnMetadata() {
        val result = LegadoPageHtmlLayoutProducer.produce(
            html = "<b>Bold</b><i>Italic</i><u>Under</u><strike>Strike</strike><font bgcolor='#ffeeaa'>Mark</font><sup>Up</sup><sub>Down</sub><font face='monospace'>Mono</font>",
            paint = TextPaint().apply { textSize = 20f },
            chapterStartUtf16 = 5,
            paragraphNumber = 2,
            topPx = 0f,
            lineWidthPx = 500,
            imageStyle = null,
            imageSizes = emptyMap(),
            visibleWidthPx = 500,
        )
        assertTrue(result.isComplete)
        val columns = result.measuredLines.flatMap { it.columns }.filterIsInstance<LegadoPageHtmlColumn>()
        assertTrue(columns.any { it.text == "B" && it.isBold })
        assertTrue(columns.any { it.text == "I" && it.isItalic })
        assertTrue(columns.any { it.text == "U" && it.isUnderline })
        assertTrue(columns.any { it.text == "S" && it.isStrikeThrough })
        assertTrue(columns.any { it.text == "M" && it.backgroundColor != null })
        assertTrue(columns.any { it.text == "U" && it.baselineShiftPx < 0f })
        assertTrue(columns.any { it.text == "D" && it.baselineShiftPx > 0f })
        assertTrue(columns.any { it.text == "M" && it.typeface != null })
    }

}
