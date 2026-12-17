package io.legado.app.help.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentSaveFenceInstrumentedTest {
    @Test
    fun firstSuccessfulWritePublishesStateAndGlobalInvalidationRejectsOldToken() {
        val fence = ContentSaveFence()
        val key = ContentSaveKey("book-${System.nanoTime()}", 7)
        val tokenVersion = fence.state(key).version

        assertTrue(fence.writeIfCurrent(key, tokenVersion, "00007-chapter.nb") {})
        assertEquals(ContentSaveState(tokenVersion, "00007-chapter.nb"), fence.state(key))

        fence.invalidateAll()

        assertFalse(fence.writeIfCurrent(key, tokenVersion, "00007-chapter.nb") {})
        assertEquals(tokenVersion + 1L, fence.state(key).version)
    }
}
