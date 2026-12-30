package io.legado.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapExtensionsTest {
    @Test
    fun caseInsensitiveLookupMatchesPinnedMapHelpers() {
        val values = hashMapOf("Content-Type" to "text/html")

        assertTrue(values.has("content-type", ignoreCase = true))
        assertEquals("text/html", values.get("content-type", ignoreCase = true))
        assertFalse(values.has("content-type"))
        assertNull(values.get("missing", ignoreCase = true))
    }

    @Test
    fun boundedGetOrPutDoesNotGrowPastLimitButReturnsComputedValue() {
        val values = linkedMapOf("first" to 1, "second" to 2)
        var creations = 0

        assertEquals(1, values.getOrPutLimit("third", 2) { ++creations })
        assertEquals(2, values.getOrPutLimit("third", 2) { ++creations })
        assertEquals(2, values.size)
        assertEquals(2, creations)

        assertEquals(2, values.getOrPutLimit("second", 2) { error("existing key must be reused") })
        assertEquals(2, values.size)
    }
}
