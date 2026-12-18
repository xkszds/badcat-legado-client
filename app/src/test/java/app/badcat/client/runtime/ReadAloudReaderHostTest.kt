package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAloudReaderHostTest {

    private fun snapshot(sessionId: Long = 11L) = ReadAloudReaderSnapshot(
        sessionId = sessionId,
        sourceId = "source",
        bookUrl = "book",
        bookName = "Novel",
        chapterUrl = "chapter",
        chapterTitle = "Chapter 1",
        chapterIndex = 0,
        chapterCount = 3,
        text = "A😀\nSecond",
        paragraphs = ReadAloudTextMap.paragraphs("A😀\nSecond"),
    )

    @Test
    fun currentSnapshotComesFromTheAttachedReader() {
        val value = snapshot()
        val host = FakeHost(value)

        ReadAloudReaderHostRegistry.attach(host)

        assertSame(host, ReadAloudReaderHostRegistry.current())
        assertEquals(value, ReadAloudReaderHostRegistry.currentSnapshot())
        assertTrue(ReadAloudReaderHostRegistry.currentState().hostAvailable)
        ReadAloudReaderHostRegistry.detach(host)
        assertNull(ReadAloudReaderHostRegistry.current())
    }

    @Test
    fun lastImmutableSnapshotSurvivesActivityDetachAsHostUnavailableState() {
        val value = snapshot()
        val host = FakeHost(value)
        ReadAloudReaderHostRegistry.attach(host)
        ReadAloudReaderHostRegistry.detach(host)

        val state = ReadAloudReaderHostRegistry.currentState()
        assertEquals(value, state.snapshot)
        assertFalse(state.hostAvailable)
        ReadAloudReaderHostRegistry.clearSession(value.sessionId)
        assertNull(ReadAloudReaderHostRegistry.currentSnapshot())
    }

    @Test
    fun detachingAnOlderReaderCannotClearTheNewerReader() {
        val first = FakeHost(snapshot(1L))
        val second = FakeHost(snapshot(2L))

        ReadAloudReaderHostRegistry.attach(first)
        ReadAloudReaderHostRegistry.attach(second)
        ReadAloudReaderHostRegistry.detach(first)

        assertSame(second, ReadAloudReaderHostRegistry.current())
        assertEquals(2L, ReadAloudReaderHostRegistry.currentSnapshot()?.sessionId)
        ReadAloudReaderHostRegistry.detach(second)
    }

    @Test
    fun readerHostDelegatesChapterAndProgressCommands() {
        val value = snapshot()
        val host = FakeHost(value)
        var loaded: ReadAloudReaderSnapshot? = null

        assertTrue(host.requestReadAloudChapter(2) { loaded = it })
        assertEquals(value, loaded)
        assertTrue(host.requestPreviousReadAloudChapter { loaded = it })
        assertTrue(host.requestNextReadAloudChapter { loaded = it })
        host.syncReadAloudProgress(3)
        host.showReadAloudStatus("朗读中")

        assertEquals(3, host.lastProgress)
        assertEquals("朗读中", host.lastStatus)
    }

    private class FakeHost(
        private val value: ReadAloudReaderSnapshot?,
    ) : ReadAloudReaderHost {
        var lastStatus: String = ""
        var lastProgress: Int = -1

        override fun readAloudSnapshot(): ReadAloudReaderSnapshot? = value

        override fun requestReadAloudChapter(
            index: Int,
            onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
        ): Boolean {
            onLoaded(value)
            return true
        }

        override fun requestPreviousReadAloudChapter(
            onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
        ): Boolean {
            onLoaded(value)
            return true
        }

        override fun requestNextReadAloudChapter(
            onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
        ): Boolean {
            onLoaded(value)
            return true
        }

        override fun syncReadAloudProgress(positionUtf16: Int) {
            lastProgress = positionUtf16
        }

        override fun showReadAloudStatus(message: String) {
            lastStatus = message
        }
    }
}
