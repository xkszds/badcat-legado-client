package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoSourceLogBufferTest {
    @Test
    fun retainsLatestHundredMessagesInInsertionOrder() {
        LegadoSourceLogBuffer.clear()
        repeat(105) { LegadoSourceLogBuffer.put("entry-$it") }
        val entries = LegadoSourceLogBuffer.snapshot()
        assertEquals(100, entries.size)
        assertEquals("entry-5", entries.first())
        assertEquals("entry-104", entries.last())
        LegadoSourceLogBuffer.clear()
        assertEquals(emptyList<String>(), LegadoSourceLogBuffer.snapshot())
    }
}
