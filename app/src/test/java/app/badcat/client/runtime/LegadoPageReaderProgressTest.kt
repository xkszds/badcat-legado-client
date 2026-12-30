package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageReaderProgressTest {

    @Test
    fun scrollPositionWithinTheSameMeasuredPageUpdatesSourceProgress() {
        val sourceMap = LegadoPageSourceLayoutMap.Builder(100)
            .appendSource(100)
            .build()

        val position = LegadoPageReaderProgress.sourcePosition(
            chapterPositionUtf16 = 42,
            titleLayoutLengthUtf16 = 12,
            sourceLayoutMap = sourceMap,
            fallbackSourcePositionUtf16 = 0,
        )

        assertEquals(30, position)
        assertEquals(30, LegadoPageReaderProgress.percent(position, 100))
    }

    @Test
    fun sourceProgressMapsPastReplacedHtmlAndUsesFallbackWhenMapCannotResolve() {
        val sourceMap = LegadoPageSourceLayoutMap.Builder(11)
            .appendSource(3)
            .appendReplacement(sourceLengthUtf16 = 5, layoutLengthUtf16 = 1)
            .appendSource(3)
            .build()

        assertEquals(
            9,
            LegadoPageReaderProgress.sourcePosition(
                chapterPositionUtf16 = 7,
                titleLayoutLengthUtf16 = 2,
                sourceLayoutMap = sourceMap,
                fallbackSourcePositionUtf16 = 0,
            ),
        )
        assertEquals(
            7,
            LegadoPageReaderProgress.sourcePosition(
                chapterPositionUtf16 = 7,
                titleLayoutLengthUtf16 = 2,
                sourceLayoutMap = null,
                fallbackSourcePositionUtf16 = 7,
            ),
        )
    }

    @Test
    fun bookmarkSourcePositionMapsBackToMeasuredLayoutAcrossReplacedHtml() {
        val sourceMap = LegadoPageSourceLayoutMap.Builder(11)
            .appendSource(3)
            .appendReplacement(sourceLengthUtf16 = 5, layoutLengthUtf16 = 1)
            .appendSource(3)
            .build()

        assertEquals(7, LegadoPageReaderProgress.layoutPosition(9, 2, sourceMap))
        assertNull(LegadoPageReaderProgress.layoutPosition(9, 2, null))
    }

    @Test
    fun percentClampsInvalidPositionsAndEmptyChapterLengths() {
        assertEquals(0, LegadoPageReaderProgress.percent(-4, 100))
        assertEquals(100, LegadoPageReaderProgress.percent(120, 100))
        assertEquals(0, LegadoPageReaderProgress.percent(0, 0))
    }
}
