package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageReviewIdTest {
    @Test
    fun titleAndBodyIdsMatchPinnedReviewCallbackResolution() {
        assertEquals(-1, LegadoPageReviewId.resolve(0, isTitle = true))
        assertEquals(1, LegadoPageReviewId.resolve(1, isTitle = false))
        assertEquals(1, LegadoPageReviewId.resolve(2, isTitle = false))
        assertEquals(2, LegadoPageReviewId.resolve(3, isTitle = false))
        assertEquals(9, LegadoPageReviewId.resolve(9, isTitle = false))
        assertEquals(4, LegadoPageReviewId.resolve(4, isTitle = false, titleOffset = 0))
        assertEquals(2, LegadoPageReviewId.resolve(4, isTitle = false, titleOffset = 2))
        assertEquals(4, LegadoPageReviewId.resolve(1, isTitle = false, titleOffset = 2))
    }
}
