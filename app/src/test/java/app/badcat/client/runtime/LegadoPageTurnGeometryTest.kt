package app.badcat.client.runtime

import io.legado.app.constant.PageAnim
import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageTurnGeometryTest {
    @Test
    fun coverKeepsCurrentPageFixedWhileNextPageMovesOverIt() {
        assertEquals(
            LegadoPageTurnFrameOffsets(0f, 300f),
            LegadoPageTurnGeometry.offsets(PageAnim.coverPageAnim, 1, 0f, 300f),
        )
        assertEquals(
            LegadoPageTurnFrameOffsets(0f, 120f),
            LegadoPageTurnGeometry.offsets(PageAnim.coverPageAnim, 1, -180f, 300f),
        )
    }

    @Test
    fun slideMovesBothPagesAndSupportsPreviousDirection() {
        assertEquals(
            LegadoPageTurnFrameOffsets(-120f, 180f),
            LegadoPageTurnGeometry.offsets(PageAnim.slidePageAnim, 1, -120f, 300f),
        )
        assertEquals(
            LegadoPageTurnFrameOffsets(120f, -180f),
            LegadoPageTurnGeometry.offsets(PageAnim.slidePageAnim, -1, 120f, 300f),
        )
    }

    @Test
    fun coverPreviousPageMovesFromTheLeftWithoutMovingCurrentPage() {
        assertEquals(
            LegadoPageTurnFrameOffsets(0f, -180f),
            LegadoPageTurnGeometry.offsets(PageAnim.coverPageAnim, -1, 120f, 300f),
        )
    }
}
