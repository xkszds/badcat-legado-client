package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReaderTapNavigationTest {
    @Test
    fun leftAndRightZonesScrollUntilTheDocumentBoundary() {
        assertEquals(
            ReaderTapAction.SCROLL_UP,
            ReaderTapNavigation.decide(10f, 400, 300, 900, true, true),
        )
        assertEquals(
            ReaderTapAction.SCROLL_DOWN,
            ReaderTapNavigation.decide(390f, 400, 300, 900, true, true),
        )
    }

    @Test
    fun documentBoundariesNavigateOnlyWhenAdjacentChapterExists() {
        assertEquals(
            ReaderTapAction.PREVIOUS_CHAPTER,
            ReaderTapNavigation.decide(10f, 400, 0, 900, true, true),
        )
        assertEquals(
            ReaderTapAction.NEXT_CHAPTER,
            ReaderTapNavigation.decide(390f, 400, 900, 900, true, true),
        )
        assertEquals(
            ReaderTapAction.SCROLL_UP,
            ReaderTapNavigation.decide(10f, 400, 0, 900, false, true),
        )
        assertEquals(
            ReaderTapAction.SCROLL_DOWN,
            ReaderTapNavigation.decide(390f, 400, 900, 900, true, false),
        )
    }

    @Test
    fun centerZoneTogglesControlsAndInvalidGeometryIsIgnored() {
        assertEquals(
            ReaderTapAction.TOGGLE_CONTROLS,
            ReaderTapNavigation.decide(200f, 400, 100, 900, true, true),
        )
        assertNull(ReaderTapNavigation.decide(10f, 0, 0, 0, false, false))
        assertNull(ReaderTapNavigation.decide(Float.NaN, 400, 0, 0, false, false))
    }
}
