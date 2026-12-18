package app.badcat.client.runtime

import app.badcat.engine.BookCandidate
import app.badcat.engine.BookChapter
import app.badcat.engine.BookDetail
import app.badcat.engine.BookSource
import app.badcat.engine.ChapterContent
import app.badcat.engine.ChapterImageAnchor
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import app.badcat.engine.ProcessedBookContent
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertIs
import org.junit.Test

class ReadAloudReaderSessionTest {

    @Test
    fun retainedSessionLoadsNextChapterUsingTheExistingReadingEngine() = runBlocking {
        val engine = object : ReadingEngine {
            override suspend fun sources(): EngineResult<List<BookSource>> =
                EngineResult.Success(emptyList())

            override suspend fun search(sourceId: String, keyword: String): EngineResult<List<BookCandidate>> =
                EngineResult.Success(emptyList())

            override suspend fun bookDetail(sourceId: String, bookUrl: String): EngineResult<BookDetail> =
                EngineResult.Failure(EngineErrorCode.NOT_FOUND, "unused")

            override suspend fun chapters(sourceId: String, bookUrl: String): EngineResult<List<BookChapter>> =
                EngineResult.Success(emptyList())

            override suspend fun chapterContent(
                sourceId: String,
                bookUrl: String,
                chapterUrl: String,
                bookName: String?,
            ): EngineResult<ChapterContent> = EngineResult.Success(
                ChapterContent(
                    "Loaded $chapterUrl",
                    "A😀\nNext paragraph",
                    imageAnchors = listOf(ChapterImageAnchor("cover", "https://example.test/cover.jpg", "Cover", 3)),
                    bookContent = ProcessedBookContent(
                        sameTitleRemoved = true,
                        textList = listOf("A😀", "Next paragraph"),
                        effectiveReplaceRules = emptyList(),
                        titleLength = 4,
                        displayTitle = "Loaded chapter-2",
                    ),
                ),
            )
        }
        val session = ReadAloudReaderSession(
            sessionId = 71L,
            engine = engine,
            sourceId = "source",
            bookUrl = "book",
            bookName = "Novel",
        )
        session.updateChapters(
            listOf(
                BookChapter(0, "One", "chapter-1"),
                BookChapter(1, "Two", "chapter-2"),
            ),
        )
        session.updateSnapshot(
            ReadAloudReaderSnapshot(
                sessionId = 71L,
                sourceId = "source",
                bookUrl = "book",
                bookName = "Novel",
                chapterUrl = "chapter-1",
                chapterTitle = "One",
                chapterIndex = 0,
                chapterCount = 2,
                text = "Current",
                paragraphs = ReadAloudTextMap.paragraphs("Current"),
            ),
        )

        val result = session.loadNext()
        assertTrue(result is EngineResult.Success)
        val loaded = (result as EngineResult.Success<ReadAloudReaderSnapshot>).value

        assertEquals("chapter-2", loaded.chapterUrl)
        assertEquals(1, loaded.chapterIndex)
        assertEquals("Loaded chapter-2", loaded.chapterTitle)
        assertEquals(3, loaded.paragraphs.first().endUtf16)
        assertEquals(0, loaded.progressUtf16)
        assertEquals(1, loaded.imageAnchors.size)
        assertEquals(3, loaded.imageAnchors.single().textOffsetUtf16)
        assertEquals(true, loaded.bookContent?.sameTitleRemoved)
        assertEquals(listOf("A😀", "Next paragraph"), loaded.bookContent?.textList)
        assertEquals(4, loaded.bookContent?.titleLength)
        assertEquals("Loaded chapter-2", loaded.bookContent?.displayTitle)
    }

    @Test
    fun progressIsClampedToTheCurrentChapterUtf16Length() {
        val session = ReadAloudReaderSession(
            sessionId = 72L,
            engine = object : ReadingEngine {
                override suspend fun sources(): EngineResult<List<BookSource>> = EngineResult.Success(emptyList<BookSource>())
                override suspend fun search(sourceId: String, keyword: String): EngineResult<List<BookCandidate>> =
                    EngineResult.Success(emptyList<BookCandidate>())
                override suspend fun bookDetail(sourceId: String, bookUrl: String): EngineResult<BookDetail> =
                    EngineResult.Failure(EngineErrorCode.NOT_FOUND, "unused")
                override suspend fun chapters(sourceId: String, bookUrl: String): EngineResult<List<BookChapter>> =
                    EngineResult.Success(emptyList<BookChapter>())
                override suspend fun chapterContent(
                    sourceId: String,
                    bookUrl: String,
                    chapterUrl: String,
                    bookName: String?,
                ): EngineResult<ChapterContent> = EngineResult.Success(ChapterContent("Title", "A😀"))
            },
            sourceId = "source",
            bookUrl = "book",
            bookName = "Novel",
        )
        session.updateSnapshot(
            ReadAloudReaderSnapshot(
                sessionId = 72L,
                sourceId = "source",
                bookUrl = "book",
                bookName = "Novel",
                chapterUrl = "chapter",
                chapterTitle = "Title",
                chapterIndex = 0,
                chapterCount = 1,
                text = "A😀",
                paragraphs = ReadAloudTextMap.paragraphs("A😀"),
            ),
        )

        assertEquals(3, session.updateProgress(100))
        assertEquals(3, session.currentSnapshot()?.progressUtf16)
    }

    @Test
    fun speculativeNextChapterPrefetchDoesNotMoveTheCurrentSessionSnapshot() = runBlocking {
        val engine = object : ReadingEngine {
            override suspend fun sources(): EngineResult<List<BookSource>> = EngineResult.Success(emptyList())
            override suspend fun search(sourceId: String, keyword: String): EngineResult<List<BookCandidate>> =
                EngineResult.Success(emptyList())
            override suspend fun bookDetail(sourceId: String, bookUrl: String): EngineResult<BookDetail> =
                EngineResult.Failure(EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun chapters(sourceId: String, bookUrl: String): EngineResult<List<BookChapter>> =
                EngineResult.Success(emptyList())
            override suspend fun chapterContent(
                sourceId: String,
                bookUrl: String,
                chapterUrl: String,
                bookName: String?,
            ): EngineResult<ChapterContent> = EngineResult.Success(ChapterContent("Loaded $chapterUrl", "next body"))
        }
        val current = ReadAloudReaderSnapshot(
            sessionId = 73L, sourceId = "source", bookUrl = "book", bookName = "Novel",
            chapterUrl = "chapter-1", chapterTitle = "One", chapterIndex = 0, chapterCount = 2,
            text = "current body", paragraphs = ReadAloudTextMap.paragraphs("current body"),
        )
        val session = ReadAloudReaderSession(73L, engine, "source", "book", "Novel").apply {
            updateChapters(listOf(BookChapter(0, "One", "chapter-1"), BookChapter(1, "Two", "chapter-2")))
            updateSnapshot(current)
        }

        val prefetched = session.prefetchChapter(1)

        assertTrue(prefetched is EngineResult.Success)
        assertEquals("chapter-2", (prefetched as EngineResult.Success<ReadAloudReaderSnapshot>).value.chapterUrl)
        assertEquals("chapter-1", session.currentSnapshot()?.chapterUrl)
        assertEquals("current body", session.currentSnapshot()?.text)
    }

}
