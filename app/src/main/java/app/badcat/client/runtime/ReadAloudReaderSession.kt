package app.badcat.client.runtime

import app.badcat.engine.BookChapter
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Process-scoped, Activity-free read-aloud state. It retains the existing ReadingEngine
 * instance and TOC so a foreground playback service can load following chapters after
 * SourceChapterActivity has been destroyed.
 */
class ReadAloudReaderSession(
    val sessionId: Long,
    private val engine: ReadingEngine,
    val sourceId: String,
    val bookUrl: String,
    val bookName: String,
) {
    private val loadMutex = Mutex()
    private var chapters: List<BookChapter> = emptyList()
    private var snapshot: ReadAloudReaderSnapshot? = null

    @Synchronized
    fun updateChapters(value: List<BookChapter>) {
        chapters = value.toList()
        snapshot = snapshot?.copy(chapterCount = chapters.size)
    }

    @Synchronized
    fun updateSnapshot(value: ReadAloudReaderSnapshot?) {
        if (value == null) {
            snapshot = null
            return
        }
        if (value.sessionId != sessionId) return
        val previous = snapshot
        val retainedPageOffsets = value.pageOffsetTable ?: previous?.pageOffsetTable?.takeIf { table ->
            previous.sessionId == value.sessionId &&
                previous.sourceId == value.sourceId &&
                previous.bookUrl == value.bookUrl &&
                previous.chapterUrl == value.chapterUrl &&
                previous.chapterIndex == value.chapterIndex &&
                previous.text == value.text &&
                table.chapterLength == value.text.length
        }
        snapshot = value.copy(pageOffsetTable = retainedPageOffsets).immutableCopy()
    }

    @Synchronized
    fun currentSnapshot(): ReadAloudReaderSnapshot? = snapshot?.immutableCopy()

    @Synchronized
    fun chapterCount(): Int = chapters.size

    @Synchronized
    fun updateProgress(positionUtf16: Int): Int {
        val current = snapshot ?: return 0
        val position = positionUtf16.coerceIn(0, current.text.length)
        snapshot = current.copy(progressUtf16 = position)
        return position
    }

    suspend fun loadChapter(index: Int): EngineResult<ReadAloudReaderSnapshot> =
        loadChapterInternal(index, updateCurrent = true)

    /** Loads a chapter for speculative prefetch without moving the live reader/speech cursor. */
    suspend fun prefetchChapter(index: Int): EngineResult<ReadAloudReaderSnapshot> =
        loadChapterInternal(index, updateCurrent = false)

    private suspend fun loadChapterInternal(
        index: Int,
        updateCurrent: Boolean,
    ): EngineResult<ReadAloudReaderSnapshot> = loadMutex.withLock {
        val chapter = synchronized(this) { chapters.getOrNull(index) }
            ?: return@withLock EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "Read-aloud chapter index is outside the current TOC",
            )
        val content = try {
            engine.chapterContent(sourceId, bookUrl, chapter, bookName)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return@withLock EngineResult.Failure(
                EngineErrorCode.UNKNOWN,
                "Unable to load chapter for read-aloud session",
                error,
            )
        }
        when (content) {
            is EngineResult.Failure -> content
            is EngineResult.Success -> {
                val text = ReadAloudTextMap.normalizeText(content.value.text)
                val loaded = ReadAloudReaderSnapshot(
                    sessionId = sessionId,
                    sourceId = sourceId,
                    bookUrl = bookUrl,
                    bookName = bookName,
                    chapterUrl = chapter.url,
                    chapterTitle = content.value.title.ifBlank { chapter.title },
                    chapterIndex = index,
                    chapterCount = synchronized(this) { chapters.size },
                    text = text,
                    paragraphs = ReadAloudTextMap.paragraphs(text),
                    imageAnchors = content.value.imageAnchors.toList(),
                    imageAnchorsComplete = content.value.imageAnchorsComplete,
                    progressUtf16 = 0,
                    bookContent = content.value.bookContent?.immutableCopy(),
                )
                val immutable = loaded.immutableCopy()
                if (updateCurrent) synchronized(this) { snapshot = immutable }
                EngineResult.Success(immutable)
            }
        }
    }

    suspend fun loadPrevious(): EngineResult<ReadAloudReaderSnapshot> {
        val current = currentSnapshot() ?: return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND,
            "No current read-aloud chapter",
        )
        return loadChapter(current.chapterIndex - 1)
    }

    suspend fun loadNext(): EngineResult<ReadAloudReaderSnapshot> {
        val current = currentSnapshot() ?: return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND,
            "No current read-aloud chapter",
        )
        return loadChapter(current.chapterIndex + 1)
    }
}
