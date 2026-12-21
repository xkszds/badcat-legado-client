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
        val tokenVersion = fence.register(key).version

        assertTrue(fence.writeIfCurrent(key, tokenVersion, "00007-chapter.nb") {})
        assertEquals(ContentSaveState(tokenVersion, "00007-chapter.nb"), fence.state(key))

        fence.invalidateAll()

        assertFalse(fence.writeIfCurrent(key, tokenVersion, "00007-chapter.nb") {})
        assertEquals(tokenVersion + 1L, fence.register(key).version)
    }
    @Test
    fun invalidationRejectsOutstandingTokenBeforeItsFirstWrite() {
        val bookUrl = "book-${System.nanoTime()}"
        val perBookFence = ContentSaveFence()
        val perBookKey = ContentSaveKey(bookUrl, 8)
        val perBookVersion = perBookFence.register(perBookKey).version

        perBookFence.invalidateBook(bookUrl)

        assertFalse(perBookFence.writeIfCurrent(perBookKey, perBookVersion, "00008-chapter.nb") {})
        assertEquals(perBookVersion + 1L, perBookFence.register(perBookKey).version)

        val globalFence = ContentSaveFence()
        val globalKey = ContentSaveKey("$bookUrl-global", 9)
        val globalVersion = globalFence.register(globalKey).version

        globalFence.invalidateAll()

        assertFalse(globalFence.writeIfCurrent(globalKey, globalVersion, "00009-chapter.nb") {})
        assertEquals(globalVersion + 1L, globalFence.register(globalKey).version)
    }

}
