package app.badcat.client.runtime

import app.badcat.engine.BookChapter
import app.badcat.engine.BookDetail
import app.badcat.engine.ChapterContent
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import app.badcat.engine.ProcessedBookContent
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
        bookContent = ProcessedBookContent(
            sameTitleRemoved = true,
            textList = listOf("A😀", "Second"),
            effectiveReplaceRules = emptyList(),
            titleLength = 3,
            displayTitle = "Chapter 1",
        ),
    )

    private fun session(value: ReadAloudReaderSnapshot): ReadAloudReaderSession =
        ReadAloudReaderSession(value.sessionId, fakeEngine(), value.sourceId, value.bookUrl, value.bookName)
            .apply {
                updateChapters(
                    (0 until value.chapterCount).map { BookChapter(it, "Chapter $it", "chapter-$it") },
                )
                updateSnapshot(value)
            }

    private fun fakeEngine() = object : ReadingEngine {
        override suspend fun sources(): EngineResult<List<app.badcat.engine.BookSource>> =
            EngineResult.Success(emptyList())

        override suspend fun search(
            sourceId: String,
            keyword: String,
        ): EngineResult<List<app.badcat.engine.BookCandidate>> = EngineResult.Success(emptyList())

        override suspend fun bookDetail(
            sourceId: String,
            bookUrl: String,
        ): EngineResult<BookDetail> = EngineResult.Failure(EngineErrorCode.NOT_FOUND, "unused")

        override suspend fun chapters(
            sourceId: String,
            bookUrl: String,
        ): EngineResult<List<BookChapter>> = EngineResult.Success(emptyList())

        override suspend fun chapterContent(
            sourceId: String,
            bookUrl: String,
            chapterUrl: String,
            bookName: String?,
        ): EngineResult<ChapterContent> =
            EngineResult.Success(ChapterContent("Chapter", "body"))
    }

    @Test
    fun hostSnapshotsWithoutMeasuredOffsetsRetainOffsetsOnlyForTheSameChapter() {
        val measuredOffsets = ReadAloudPageOffsetTable.fromMeasuredPageStarts(
            chapterLength = 10,
            pageStarts = listOf(0, 4, 8),
            complete = true,
        )!!
        val measured = snapshot().copy(pageOffsetTable = measuredOffsets)
        val retainedSession = session(measured)
        val host = FakeHost(snapshot())

        ReadAloudReaderHostRegistry.attach(host, retainedSession)
        val attached = ReadAloudReaderHostRegistry.currentState().snapshot
        assertEquals(listOf(0, 4, 8), attached?.pageOffsetTable?.pageStarts)
        assertEquals(listOf(0, 4, 8), retainedSession.currentSnapshot()?.pageOffsetTable?.pageStarts)

        val nextChapter = snapshot().copy(
            chapterUrl = "chapter-2",
            chapterTitle = "Chapter 2",
            chapterIndex = 1,
        )
        retainedSession.updateSnapshot(nextChapter)
        assertNull(retainedSession.currentSnapshot()?.pageOffsetTable)
        ReadAloudReaderHostRegistry.detach(host)
    }

    @Test
    fun currentSnapshotComesFromTheAttachedReader() {
        val value = snapshot()
        val host = FakeHost(value)
        val session = session(value)

        ReadAloudReaderHostRegistry.attach(host, session)

        assertSame(host, ReadAloudReaderHostRegistry.current())
        assertEquals(value, ReadAloudReaderHostRegistry.currentSnapshot())
        val attachedState = ReadAloudReaderHostRegistry.currentState()
        assertTrue(attachedState.hostAvailable)
        assertEquals(value.bookContent, attachedState.snapshot?.bookContent)
        ReadAloudReaderHostRegistry.detach(host)
    }

    @Test
    fun retainedSessionAndLastSnapshotSurviveActivityDetach() {
        val value = snapshot()
        val host = FakeHost(value)
        val session = session(value)
        ReadAloudReaderHostRegistry.attach(host, session)
        assertSame(session, ReadAloudReaderHostRegistry.retainSession(value.sessionId))

        ReadAloudReaderHostRegistry.detach(host)

        val state = ReadAloudReaderHostRegistry.currentState()
        assertEquals(value, state.snapshot)
        assertEquals(value.bookContent, state.snapshot?.bookContent)
        assertFalse(state.hostAvailable)
        assertSame(session, ReadAloudReaderHostRegistry.session(value.sessionId))
        ReadAloudReaderHostRegistry.releaseSession(value.sessionId)
        assertNull(ReadAloudReaderHostRegistry.session(value.sessionId))
        assertNull(ReadAloudReaderHostRegistry.currentSnapshot())
    }

    @Test
    fun detachingAnOlderReaderCannotClearTheNewerReader() {
        val firstValue = snapshot(1L)
        val secondValue = snapshot(2L)
        val first = FakeHost(firstValue)
        val second = FakeHost(secondValue)

        ReadAloudReaderHostRegistry.attach(first, session(firstValue))
        ReadAloudReaderHostRegistry.attach(second, session(secondValue))
        ReadAloudReaderHostRegistry.detach(first)

        assertSame(second, ReadAloudReaderHostRegistry.current())
        assertEquals(2L, ReadAloudReaderHostRegistry.currentSnapshot()?.sessionId)
        ReadAloudReaderHostRegistry.detach(second)
    }

    @Test
    fun readerHostDelegatesChapterAndProgressCommands() {
        val value = snapshot()
        val host = FakeHost(value)
        val retainedSession = session(value)
        ReadAloudReaderHostRegistry.attach(host, retainedSession)
        var loaded: ReadAloudReaderSnapshot? = null

        assertTrue(host.requestReadAloudChapter(2) { loaded = it })
        assertEquals(value, loaded)
        assertTrue(host.requestPreviousReadAloudChapter { loaded = it })
        assertTrue(host.requestNextReadAloudChapter { loaded = it })
        host.syncReadAloudProgress(3, value.chapterUrl, value.chapterIndex)
        host.showReadAloudStatus("朗读中")
        host.cancelReadAloudChapterRequest()
        assertTrue(host.requestVisibleChapter(next = true))
        assertEquals(1, host.visibleChapterDelta)

        assertEquals(1, host.cancelReadAloudRequestCount)
        assertEquals(3, host.lastProgress)
        ReadAloudReaderHostRegistry.updateProgress(value.sessionId, 2, syncVisibleReader = true)
        assertEquals(2, host.lastProgress)
        assertEquals("chapter", host.lastProgressChapterUrl)
        assertEquals(0, host.lastProgressChapterIndex)
        assertEquals(2, retainedSession.currentSnapshot()?.progressUtf16)
        assertEquals("朗读中", host.lastStatus)
        ReadAloudReaderHostRegistry.detach(host)
    }

    private class FakeHost(
        private val value: ReadAloudReaderSnapshot?,
    ) : ReadAloudReaderHost {
        var lastStatus: String = ""
        var lastProgress: Int = -1
        var lastProgressChapterUrl: String? = null
        var lastProgressChapterIndex: Int = -1
        var cancelReadAloudRequestCount: Int = 0
        var visibleChapterDelta: Int = 0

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

        override fun cancelReadAloudChapterRequest() {
            cancelReadAloudRequestCount++
        }

        override fun requestVisibleChapter(next: Boolean): Boolean {
            visibleChapterDelta += if (next) 1 else -1
            return true
        }

        override fun syncReadAloudProgress(positionUtf16: Int, chapterUrl: String, chapterIndex: Int) {
            lastProgress = positionUtf16
            lastProgressChapterUrl = chapterUrl
            lastProgressChapterIndex = chapterIndex
        }

        override fun showReadAloudStatus(message: String) {
            lastStatus = message
        }
    }
    @Test
    fun pageOffsetTableFindsTheGreatestStartNotExceedingThePosition() {
        val table = ReadAloudPageOffsetTable.fromMeasuredPageStarts(
            chapterLength = 100,
            pageStarts = listOf(0, 20, 55, 80),
            complete = true,
        )!!
        assertEquals(0, table.pageIndexForPosition(0))
        assertEquals(0, table.pageIndexForPosition(19))
        assertEquals(1, table.pageIndexForPosition(20))
        assertEquals(2, table.pageIndexForPosition(79))
        assertEquals(3, table.pageIndexForPosition(100))
        assertEquals(-1, table.pageIndexForPosition(-1))
    }

}
