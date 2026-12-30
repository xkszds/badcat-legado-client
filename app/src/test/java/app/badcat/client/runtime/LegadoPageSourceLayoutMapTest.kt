package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageSourceLayoutMapTest {

    @Test
    fun mapsUtf16TextAroundAnImageTagReplacement() {
        val source = "A😀<img src=\"image://cover\">B\n"
        val imageStart = source.indexOf("<img")
        val imageTagLength = "<img src=\"image://cover\">".length
        val newlineOffset = source.length - 1
        val map = LegadoPageSourceLayoutMap.Builder(source.length)
            .appendSource(imageStart)
            .appendReplacement(imageTagLength)
            .appendSource(newlineOffset - imageStart - imageTagLength)
            .skipSource(1)
            .appendSynthetic(1, newlineOffset)
            .build()

        assertEquals(source.length - imageTagLength + 1, map.layoutLengthUtf16)
        assertEquals(imageStart, map.sourceToLayout(imageStart + 4))
        assertEquals(imageStart, map.layoutToSource(imageStart))
        assertEquals(imageStart + imageTagLength, map.layoutToSource(imageStart + 1))
        assertEquals(newlineOffset, map.layoutToSource(map.layoutLengthUtf16))
    }

    @Test
    fun removedPageBreakMarkupDoesNotConsumeLayoutCoordinates() {
        val map = LegadoPageSourceLayoutMap.Builder(18)
            .appendSource(3)
            .skipSource(11)
            .appendSource(3)
            .skipSource(1)
            .build()

        assertEquals(6, map.layoutLengthUtf16)
        assertEquals(3, map.sourceToLayout(7))
        assertEquals(14, map.layoutToSource(3))
        assertEquals(6, map.sourceToLayout(18))
        assertEquals(17, map.layoutToSource(6))
    }

    @Test
    fun syntheticNewlineKeepsItsSourceAnchorAndRemovedSeparatorStaysDistinct() {
        val map = LegadoPageSourceLayoutMap.Builder(3)
            .appendSource(2)
            .skipSource(1)
            .appendSynthetic(1, 2)
            .build()

        assertEquals(2, map.layoutToSource(2))
        assertEquals(2, map.layoutToSource(3))
        assertEquals(2, map.sourceToLayout(2))
        assertEquals(3, map.sourceToLayout(3))
    }

    @Test
    fun finalSyntheticNewlineAnchorsAtTheEndOfNativeBookContent() {
        val map = LegadoPageSourceLayoutMap.Builder(2)
            .appendSource(2)
            .appendSynthetic(1, sourceAnchorUtf16 = 2)
            .build()

        assertEquals(2, map.sourceLengthUtf16)
        assertEquals(3, map.layoutLengthUtf16)
        assertEquals(3, map.sourceToLayout(2))
        assertEquals(2, map.layoutToSource(3))
    }

    @Test
    fun rejectsIncompleteAndOutOfRangeMaps() {
        try {
            LegadoPageSourceLayoutMap.Builder(2).appendSource(1).build()
            throw AssertionError("Incomplete source map was accepted")
        } catch (_: IllegalArgumentException) {
        }

        assertNull(
            LegadoPageSourceLayoutMap.Builder(1)
                .appendSource(1)
                .build()
                .sourceToLayout(2),
        )
        assertNull(
            LegadoPageSourceLayoutMap.Builder(1)
                .appendSource(1)
                .build()
                .layoutToSource(2),
        )
    }
    @Test
    fun appendsHtmlLocalMapWithoutLosingReplacementOrSyntheticSegments() {
        val htmlMap = LegadoPageSourceLayoutMap.Builder(9)
            .appendSource(1)
            .skipSource(3)
            .appendReplacement(5, 1)
            .appendSynthetic(1, sourceAnchorUtf16 = 9)
            .build()
        val chapterMap = LegadoPageSourceLayoutMap.Builder(11)
            .appendSource(2)
            .appendMap(htmlMap)
            .build()

        assertEquals(11, chapterMap.sourceLengthUtf16)
        assertEquals(5, chapterMap.layoutLengthUtf16)
        assertEquals(3, chapterMap.sourceToLayout(5))
        assertEquals(6, chapterMap.layoutToSource(3))
        assertEquals(11, chapterMap.layoutToSource(4))
    }

}
