package app.badcat.client

import app.badcat.client.runtime.LegadoPageOffsetMapper
import app.badcat.client.runtime.LegadoPageChapterContentPlan
import app.badcat.client.runtime.LegadoPageChapterSourceLayoutMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun mapsMeasuredPagePositionsThroughExactRemovedMarkupAndSyntheticNewlines() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("first", "[newpage]", "second"),
            adaptSpecialStyle = true,
        )
        val sourceLayoutMap = LegadoPageChapterSourceLayoutMapper.create(plan)!!
        val table = LegadoPageOffsetMapper.fromMeasuredPages(
            chapterLength = plan.sourceLengthUtf16,
            pageChapterPositions = listOf(0, 10),
            titleLayoutLength = 4,
            sourceLayoutMap = sourceLayoutMap,
            complete = true,
        )

        assertEquals(22, plan.sourceLengthUtf16)
        assertEquals(13, sourceLayoutMap.layoutLengthUtf16)
        assertEquals(listOf(0, 16), table?.pageStarts)
        assertTrue(table?.complete == true)
    }

    @Test
    fun rejectsSourceLayoutMapsForAnotherChapterOrUnmappedPagePositions() {
        val plan = LegadoPageChapterContentPlan.create(listOf("first", "second"), adaptSpecialStyle = true)
        val sourceLayoutMap = LegadoPageChapterSourceLayoutMapper.create(plan)!!
        assertNull(
            LegadoPageOffsetMapper.fromMeasuredPages(
                chapterLength = plan.sourceLengthUtf16 + 1,
                pageChapterPositions = listOf(0, 8),
                titleLayoutLength = 0,
                sourceLayoutMap = sourceLayoutMap,
                complete = true,
            ),
        )
        assertNull(
            LegadoPageOffsetMapper.fromMeasuredPages(
                chapterLength = plan.sourceLengthUtf16,
                pageChapterPositions = listOf(0, 999),
                titleLayoutLength = 0,
                sourceLayoutMap = sourceLayoutMap,
                complete = true,
            ),
        )
    }

    @Test
    fun rejectsMeasuredPagesThatDoNotStartAtChapterOffsetZero() {
        val plan = LegadoPageChapterContentPlan.create(listOf("first"), adaptSpecialStyle = true)
        val sourceLayoutMap = LegadoPageChapterSourceLayoutMapper.create(plan)!!
        assertNull(
            LegadoPageOffsetMapper.fromMeasuredPages(
                chapterLength = plan.sourceLengthUtf16,
                pageChapterPositions = listOf(1, 6),
                titleLayoutLength = 0,
                sourceLayoutMap = sourceLayoutMap,
                complete = true,
            ),
        )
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
