package io.legado.app.constant

import org.junit.Assert.assertEquals
import org.junit.Test

class PageAnimTest {
    @Test
    fun valuesMatchPinnedLegadoPageAnimationIds() {
        assertEquals(0, PageAnim.coverPageAnim)
        assertEquals(1, PageAnim.slidePageAnim)
        assertEquals(2, PageAnim.simulationPageAnim)
        assertEquals(3, PageAnim.scrollPageAnim)
        assertEquals(4, PageAnim.noAnim)
    }
}
