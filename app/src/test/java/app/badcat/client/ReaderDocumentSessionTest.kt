package app.badcat.client

import org.junit.Assert.*
import org.junit.Test

class ReaderDocumentSessionTest {
    @Test
    fun onlyLatestBaseUrlCanMarkDocumentReady() {
        val session = ReaderDocumentSession()
        val first = session.begin("chapter-1", "https://reader.invalid/1/")
        val second = session.begin("chapter-2", "https://reader.invalid/2/")

        assertNull(session.markReady("https://reader.invalid/1/"))
        assertFalse(session.isReady("chapter-2"))
        assertEquals(second, session.markReady("https://reader.invalid/2/"))
        assertTrue(session.isCurrent(second, "chapter-2"))
        assertTrue(session.isReady("chapter-2"))
        assertFalse(session.isCurrent(first, "chapter-1"))
    }

    @Test
    fun rerenderInvalidatesOldReadyStateAndCallbacks() {
        val session = ReaderDocumentSession()
        val first = session.begin("chapter-1", "https://reader.invalid/1/")
        session.markReady("https://reader.invalid/1/")
        assertTrue(session.isReady("chapter-1"))

        val second = session.begin("chapter-1", "https://reader.invalid/2/")
        assertFalse(session.isReady("chapter-1"))
        assertFalse(session.isCurrent(first, "chapter-1"))
        assertTrue(session.isCurrent(second, "chapter-1"))
        assertEquals(second, session.markReady("https://reader.invalid/2/"))
    }

    @Test
    fun readinessRequiresMatchingChapterUrl() {
        val session = ReaderDocumentSession()
        session.begin("chapter-a", "https://reader.invalid/a/")
        session.markReady("https://reader.invalid/a/")
        assertTrue(session.isReady("chapter-a"))
        assertFalse(session.isReady("chapter-b"))
    }
}
