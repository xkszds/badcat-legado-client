package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageScrollGeometryTest {
    private val heights = listOf(500f, 700f, 900f)

    @Test
    fun variablePageHeightsProduceContinuousVisibleOffsets() {
        assertEquals(500f, LegadoPageScrollGeometry.pageOffset(1, heights), 0.001f)
        assertEquals(1200f, LegadoPageScrollGeometry.pageOffset(2, heights), 0.001f)
        assertEquals(0..1, LegadoPageScrollGeometry.visiblePages(0f, 600f, heights))
        assertEquals(1..1, LegadoPageScrollGeometry.visiblePages(500f, 600f, heights))
        assertEquals(1..2, LegadoPageScrollGeometry.visiblePages(800f, 600f, heights))
        assertEquals(0, LegadoPageScrollGeometry.pageIndexForOffset(499f, heights, 600f))
        assertEquals(1, LegadoPageScrollGeometry.pageIndexForOffset(500f, heights, 600f))
    }

    @Test
    fun longFinalImagePageCanScrollToItsBottom() {
        assertEquals(1500f, LegadoPageScrollGeometry.maxOffset(heights, 600f), 0.001f)
        assertEquals(1500f, LegadoPageScrollGeometry.clampOffset(1700f, heights, 600f), 0.001f)
    }

    @Test
    fun shortFinalPageClampsAtContentEndWithoutTrailingBlankViewport() {
        val shortFinalPages = listOf(500f, 700f, 300f)
        assertEquals(700f, LegadoPageScrollGeometry.maxOffset(shortFinalPages, 800f), 0.001f)
        assertEquals(
            700f,
            LegadoPageScrollGeometry.clampOffset(1400f, shortFinalPages, 800f),
            0.001f,
        )
        assertEquals(1..2, LegadoPageScrollGeometry.visiblePages(700f, 800f, shortFinalPages))
    }

    @Test
    fun emptyChapterHasNoVisiblePages() {
        assertNull(LegadoPageScrollGeometry.visiblePages(0f, 600f, emptyList()))
        assertEquals(0f, LegadoPageScrollGeometry.maxOffset(emptyList(), 600f), 0.001f)
    }
    @Test
    fun viewportResizePreservesAbsoluteScrollAnchorInsteadOfSnappingToPageStart() {
        // The old scroll position is inside page 2 and remains below the new legal max offset.
        assertEquals(
            1260f,
            LegadoPageScrollGeometry.preserveOffsetForViewportResize(
                previousOffsetPx = 1260f,
                pageHeightsPx = heights,
                newViewportHeightPx = 800f,
            ),
            0.001f,
        )
        // A taller viewport may reduce the legal end offset; clamp only at the chapter boundary.
        assertEquals(
            1300f,
            LegadoPageScrollGeometry.preserveOffsetForViewportResize(
                previousOffsetPx = 1450f,
                pageHeightsPx = heights,
                newViewportHeightPx = 800f,
            ),
            0.001f,
        )
        // Shrinking the viewport must not reset the reading position either.
        assertEquals(
            1450f,
            LegadoPageScrollGeometry.preserveOffsetForViewportResize(
                previousOffsetPx = 1450f,
                pageHeightsPx = heights,
                newViewportHeightPx = 400f,
            ),
            0.001f,
        )
    }

    @Test
    fun viewportAnchorKeepsMostlyClippedFirstLineInsteadOfSkippingToNextLine() {
        // Only 2px of this 20px line remains visible. The TextLine's >60% display
        // threshold rejects it, but an anchor must still preserve this first intersecting line.
        assertTrue(
            LegadoPageScrollGeometry.intersectsViewport(
                lineTopPx = 0f,
                lineBottomPx = 20f,
                relativeOffsetPx = -18f,
                viewportHeightPx = 600f,
            ),
        )
        assertFalse(
            LegadoPageScrollGeometry.intersectsViewport(
                lineTopPx = 0f,
                lineBottomPx = 20f,
                relativeOffsetPx = -20f,
                viewportHeightPx = 600f,
            ),
        )
        assertTrue(
            LegadoPageScrollGeometry.intersectsViewport(
                lineTopPx = 590f,
                lineBottomPx = 610f,
                relativeOffsetPx = 0f,
                viewportHeightPx = 600f,
            ),
        )
    }

    @Test
    fun viewportOffsetForLineIncludesPageStackScrollAndTopInset() {
        assertEquals(
            -23f,
            LegadoPageScrollGeometry.viewportOffsetForLine(
                lineTopPx = 120f,
                pageStartPx = 700f,
                scrollOffsetPx = 859f,
                topInsetPx = 16f,
            ),
            0.001f,
        )
    }

    @Test
    fun viewportAnchorRestoresItsSignedPixelOffsetAcrossVariableHeightPages() {
        assertEquals(
            724f,
            LegadoPageScrollGeometry.offsetForViewportAnchor(700f, -24f, heights, 600f),
            0.001f,
        )
        assertEquals(
            676f,
            LegadoPageScrollGeometry.offsetForViewportAnchor(700f, 24f, heights, 600f),
            0.001f,
        )
    }

    @Test
    fun viewportAnchorIncludesCanvasTopInsetWhenMatchingRecyclerViewport() {
        // Canvas draws at paddingTop + lineTop - scrollOffset; keep the outer
        // viewport-relative line top (-24px) unchanged after restoring.
        assertEquals(
            740f,
            LegadoPageScrollGeometry.offsetForViewportAnchor(
                700f, -24f, heights, 600f, topInsetPx = 16f,
            ),
            0.001f,
        )
    }

    @Test
    fun viewportAnchorClampsAtChapterBoundaries() {
        assertEquals(
            0f,
            LegadoPageScrollGeometry.offsetForViewportAnchor(10f, 30f, heights, 600f),
            0.001f,
        )
        assertEquals(
            1500f,
            LegadoPageScrollGeometry.offsetForViewportAnchor(1700f, -50f, heights, 600f),
            0.001f,
        )
    }
}
