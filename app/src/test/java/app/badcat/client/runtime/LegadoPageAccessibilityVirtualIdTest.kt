package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LegadoPageAccessibilityVirtualIdTest {
    @Test
    fun preservesCompleteUtf16CoordinateAcrossFormerTwentyFourBitBoundary() {
        val positions = listOf(0, 0x00ffffff, 0x01000000, 0x01ffffff, Int.MAX_VALUE - 1)
        val ids = positions.map(LegadoPageAccessibilityVirtualId::fromChapterPosition)

        assertEquals(listOf(1, 0x01000000, 0x01000001, 0x02000000, Int.MAX_VALUE), ids)
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun rejectsNegativeAndOverflowingCoordinates() {
        assertThrows(IllegalArgumentException::class.java) {
            LegadoPageAccessibilityVirtualId.fromChapterPosition(-1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            LegadoPageAccessibilityVirtualId.fromChapterPosition(Int.MAX_VALUE)
        }
    }
}
