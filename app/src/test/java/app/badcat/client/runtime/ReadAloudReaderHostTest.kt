package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAloudReaderHostTest {

    @Test
    fun currentSnapshotComesFromTheAttachedReader() {
        val snapshot = ReadAloudReaderSnapshot(
            sessionId = 11L,
            sourceId = "source",
            bookUrl = "book",
            bookName = "Novel",
            chapterUrl = "chapter",
            chapterTitle = "Chapter 1",
            chapterIndex = 0,
            chapterCount = 3,
            text = "paragraph",
        )
        val host = FakeHost(snapshot)

        ReadAloudReaderHostRegistry.attach(host)

        assertSame(host, ReadAloudReaderHostRegistry.current())
        assertEquals(snapshot, ReadAloudReaderHostRegistry.currentSnapshot())
        ReadAloudReaderHostRegistry.detach(host)
        assertNull(ReadAloudReaderHostRegistry.current())
    }

    @Test
    fun detachingAnOlderReaderCannotClearTheNewerReader() {
        val first = FakeHost(null)
        val second = FakeHost(null)

        ReadAloudReaderHostRegistry.attach(first)
        ReadAloudReaderHostRegistry.attach(second)
        ReadAloudReaderHostRegistry.detach(first)

        assertSame(second, ReadAloudReaderHostRegistry.current())
        ReadAloudReaderHostRegistry.detach(second)
        assertNull(ReadAloudReaderHostRegistry.current())
    }

    @Test
    fun chapterRequestsAreDelegatedWithoutChangingTheHostSnapshot() {
        val snapshot = ReadAloudReaderSnapshot(
            sessionId = 12L,
            sourceId = "source",
            bookUrl = "book",
            bookName = "Novel",
            chapterUrl = "chapter",
            chapterTitle = "Chapter",
            chapterIndex = 1,
            chapterCount = 4,
            text = "body",
        )
        val host = FakeHost(snapshot)
        var requested = -1
        var callbackSnapshot: ReadAloudReaderSnapshot? = null
        assertTrue(host.requestReadAloudChapter(2) {
            requested = 2
            callbackSnapshot = it
        })

        assertEquals(2, requested)
        assertEquals(snapshot, callbackSnapshot)
        assertTrue(host.lastStatus.isEmpty())
    }

    private class FakeHost(
        private val value: ReadAloudReaderSnapshot?,
    ) : ReadAloudReaderHost {
        var lastStatus: String = ""
        var requestAccepted = true

        override fun readAloudSnapshot(): ReadAloudReaderSnapshot? = value

        override fun requestReadAloudChapter(
            index: Int,
            onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
        ): Boolean {
            onLoaded(value)
            return requestAccepted
        }

        override fun showReadAloudStatus(message: String) {
            lastStatus = message
        }
    }
}
