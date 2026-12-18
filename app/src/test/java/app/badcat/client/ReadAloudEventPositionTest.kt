package app.badcat.client

import app.badcat.client.runtime.ReadAloudPageOffsetTable
import io.legado.app.model.resolveReadAloudEventStartPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadAloudEventPositionTest {
    @Test
    fun pageZeroUsesChapterUtf16OffsetAndClampsToChapterBounds() {
        assertEquals(0, resolveReadAloudEventStartPosition(0, -4, 20) ?: -1)
        assertEquals(12, resolveReadAloudEventStartPosition(0, 12, 20) ?: -1)
        assertEquals(20, resolveReadAloudEventStartPosition(0, 40, 20) ?: -1)
    }

    @Test
    fun nonZeroPageUsesMeasuredChapterOffsetPlusPageLocalStart() {
        val offsets = ReadAloudPageOffsetTable.fromMeasuredPageStarts(
            chapterLength = 40,
            pageStarts = listOf(0, 10, 25),
            complete = true,
        )
        assertEquals(17, resolveReadAloudEventStartPosition(1, 7, 40, offsets) ?: -1)
        assertEquals(28, resolveReadAloudEventStartPosition(2, 3, 40, offsets) ?: -1)
    }

    @Test
    fun nonZeroPageIsRejectedWithoutCompleteMatchingOffsetTable() {
        val incomplete = ReadAloudPageOffsetTable.fromMeasuredPageStarts(
            chapterLength = 40,
            pageStarts = listOf(0, 10),
            complete = false,
        )
        val wrongLength = ReadAloudPageOffsetTable.fromMeasuredPageStarts(
            chapterLength = 39,
            pageStarts = listOf(0, 10),
            complete = true,
        )
        val missingPage = ReadAloudPageOffsetTable.fromMeasuredPageStarts(
            chapterLength = 40,
            pageStarts = listOf(0, 10),
            complete = true,
        )
        assertNull(resolveReadAloudEventStartPosition(1, 2, 40))
        assertNull(resolveReadAloudEventStartPosition(1, 2, 40, incomplete))
        assertNull(resolveReadAloudEventStartPosition(1, 2, 40, wrongLength))
        assertNull(resolveReadAloudEventStartPosition(2, 2, 40, missingPage))
    }

    @Test
    fun pageOffsetTableRejectsInvalidOrNonMonotonicMeasurements() {
        assertNull(ReadAloudPageOffsetTable.fromMeasuredPageStarts(20, emptyList(), true))
        assertNull(ReadAloudPageOffsetTable.fromMeasuredPageStarts(20, listOf(1, 10), true))
        assertNull(ReadAloudPageOffsetTable.fromMeasuredPageStarts(20, listOf(0, 10, 9), true))
        assertNull(ReadAloudPageOffsetTable.fromMeasuredPageStarts(20, listOf(0, 21), true))
        assertNull(ReadAloudPageOffsetTable.fromMeasuredPageStarts(-1, listOf(0), true))
    }

    @Test
    fun negativePageIndexIsRejectedAndPageLocalStartIsClamped() {
        val offsets = ReadAloudPageOffsetTable.fromMeasuredPageStarts(20, listOf(0, 12), true)
        assertNull(resolveReadAloudEventStartPosition(-1, 2, 20, offsets))
        assertEquals(20, resolveReadAloudEventStartPosition(1, 99, 20, offsets) ?: -1)
    }
}
