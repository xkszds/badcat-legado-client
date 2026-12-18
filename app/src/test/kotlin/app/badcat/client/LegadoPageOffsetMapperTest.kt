package app.badcat.client

import app.badcat.client.runtime.LegadoPageOffsetMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LegadoPageOffsetMapperTest {

    @Test
    fun removesTitlePrefixAndOnlyImagePlaceholdersBeforeMeasuredPageStarts() {
        val table = LegadoPageOffsetMapper.fromMeasuredPages(
            chapterLength = 300,
            pageChapterPositions = listOf(0, 130, 255),
            titleLayoutLength = 10,
            imageSourceOffsets = listOf(20, 80, 200),
            complete = true,
        )

        assertEquals(listOf(0, 118, 242), table?.pageStarts)
        assertTrue(table?.complete == true)
    }

    @Test
    fun keepsPageStartAtAnImageAnchorBeforeThatImageIsConsumed() {
        val table = LegadoPageOffsetMapper.fromMeasuredPages(
            chapterLength = 100,
            pageChapterPositions = listOf(0, 31, 52),
            titleLayoutLength = 10,
            imageSourceOffsets = listOf(20, 40),
            complete = true,
        )

        assertEquals(listOf(0, 20, 40), table?.pageStarts)
    }

    @Test
    fun preservesIncompleteStatusWhenAnyImageCouldNotBeMeasured() {
        val table = LegadoPageOffsetMapper.fromMeasuredPages(
            chapterLength = 100,
            pageChapterPositions = listOf(0, 60),
            titleLayoutLength = 0,
            imageSourceOffsets = listOf(30),
            complete = false,
        )

        assertFalse(table?.complete == true)
    }

    @Test
    fun rejectsNonMonotonicOrOutOfRangeMeasurementsInsteadOfEstimating() {
        assertNull(
            LegadoPageOffsetMapper.fromMeasuredPages(
                chapterLength = 100,
                pageChapterPositions = listOf(0, 60, 50),
                titleLayoutLength = 0,
                imageSourceOffsets = emptyList(),
                complete = true,
            ),
        )
        assertNull(
            LegadoPageOffsetMapper.fromMeasuredPages(
                chapterLength = 100,
                pageChapterPositions = listOf(0, 60),
                titleLayoutLength = 0,
                imageSourceOffsets = listOf(101),
                complete = true,
            ),
        )
    }
}
