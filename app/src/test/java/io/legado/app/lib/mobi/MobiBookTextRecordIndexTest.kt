package io.legado.app.lib.mobi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MobiBookTextRecordIndexTest {
    @Test
    fun acceptsOnlyIndexesInsideTheTextRecordRange() {
        validateMobiTextRecordIndex(0, 3)
        validateMobiTextRecordIndex(2, 3)
    }

    @Test
    fun rejectsNegativeAndPastEndIndexes() {
        val negative = assertThrows(IndexOutOfBoundsException::class.java) {
            validateMobiTextRecordIndex(-1, 3)
        }
        val pastEnd = assertThrows(IndexOutOfBoundsException::class.java) {
            validateMobiTextRecordIndex(3, 3)
        }

        assertEquals("Text record index out of bounds", negative.message)
        assertEquals("Text record index out of bounds", pastEnd.message)
    }

    @Test
    fun rejectsEveryIndexWhenThereAreNoTextRecords() {
        assertThrows(IndexOutOfBoundsException::class.java) {
            validateMobiTextRecordIndex(0, 0)
        }
    }
}
