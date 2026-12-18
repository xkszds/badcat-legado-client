package app.badcat.client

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
    fun nonZeroPageIsRejectedWithoutPageOffsetMap() {
        assertNull(resolveReadAloudEventStartPosition(1, 12, 20))
    }
}
