package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPagePullBookmarkGestureTest {
    @Test fun onlyDownwardDominantMotionCanEnterPullState() {
        assertEquals(LegadoPagePullBookmarkState.NONE, LegadoPagePullBookmarkGesture.classify(20f, 8f, 8, 48))
        assertEquals(LegadoPagePullBookmarkState.NONE, LegadoPagePullBookmarkGesture.classify(40f, 30f, 8, 48))
        assertEquals(LegadoPagePullBookmarkState.PULLING, LegadoPagePullBookmarkGesture.classify(4f, 20f, 8, 48))
        assertEquals(LegadoPagePullBookmarkState.READY, LegadoPagePullBookmarkGesture.classify(4f, 48f, 8, 48))
    }
    @Test fun configuredDistanceFallsBackToSixTouchSlops() {
        assertEquals(80, LegadoPagePullBookmarkGesture.resolveDistance(80, 8))
        assertEquals(48, LegadoPagePullBookmarkGesture.resolveDistance(0, 8))
    }
    @Test fun pageTranslationIsHalfDragAndCappedAtThirtyFivePercentHeight() {
        assertEquals(20f, LegadoPagePullBookmarkGesture.pageOffset(40f, 1000), 0.001f)
        assertEquals(350f, LegadoPagePullBookmarkGesture.pageOffset(1000f, 1000), 0.001f)
        assertEquals(0f, LegadoPagePullBookmarkGesture.pageOffset(-20f, 1000), 0.001f)
    }
}
