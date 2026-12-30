package app.badcat.client.runtime

import app.badcat.engine.ChapterImageAnchor
import app.badcat.engine.ProcessedBookContent
import java.lang.ref.WeakReference

/**
 * Immutable page-start coordinates measured from the pinned TextPage.chapterPosition values.
 * Offsets use UTF-16 chapter coordinates, the same coordinate system as the chapter text.
 */
class ReadAloudPageOffsetTable private constructor(
    val chapterLength: Int,
    pageStarts: List<Int>,
    val complete: Boolean,
) {
    val pageStarts: List<Int> = pageStarts.toList()

    fun immutableCopy(): ReadAloudPageOffsetTable =
        ReadAloudPageOffsetTable(chapterLength, pageStarts, complete)

    /** Returns the greatest measured page start not exceeding the chapter UTF-16 position. */
    fun pageIndexForPosition(positionUtf16: Int): Int {
        if (pageStarts.isEmpty() || positionUtf16 < 0) return -1
        var low = 0
        var high = pageStarts.lastIndex
        var result = 0
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (pageStarts[middle] <= positionUtf16) {
                result = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return result
    }

    companion object {
        fun fromMeasuredPageStarts(
            chapterLength: Int,
            pageStarts: List<Int>,
            complete: Boolean,
        ): ReadAloudPageOffsetTable? {
            if (chapterLength < 0 || pageStarts.isEmpty() || pageStarts.first() != 0) return null
            if (pageStarts.any { it < 0 || it > chapterLength }) return null
            if (pageStarts.zipWithNext().any { (previous, next) -> next <= previous }) return null
            return ReadAloudPageOffsetTable(chapterLength, pageStarts, complete)
        }
    }
}

/**
 * Immutable snapshot of the active Badcat reader state consumed by read-aloud services.
 * Paragraph offsets are UTF-16 coordinates into [text], matching WebView/JavaScript.
 */
data class ReadAloudReaderSnapshot(
    val sessionId: Long,
    val sourceId: String,
    val bookUrl: String,
    val bookName: String,
    val chapterUrl: String,
    val chapterTitle: String,
    val chapterIndex: Int,
    val chapterCount: Int,
    val text: String,
    val paragraphs: List<ReadAloudParagraphRange>,
    val imageAnchors: List<ChapterImageAnchor> = emptyList(),
    val imageAnchorsComplete: Boolean = true,
    val progressUtf16: Int = 0,
    /** Null until the reader has actual measured TextPage chapter positions. */
    val pageOffsetTable: ReadAloudPageOffsetTable? = null,
    /** Exact processed Legado BookContent metadata needed by the isolated page-layout bridge. */
    val bookContent: ProcessedBookContent? = null,
) {
    fun immutableCopy(): ReadAloudReaderSnapshot = copy(
        paragraphs = paragraphs.toList(),
        imageAnchors = imageAnchors.toList(),
        pageOffsetTable = pageOffsetTable?.immutableCopy(),
        bookContent = bookContent?.immutableCopy(),
    )
}

data class ReadAloudReaderHostState(
    val snapshot: ReadAloudReaderSnapshot?,
    val hostAvailable: Boolean,
)

/**
 * Narrow host bridge between the existing reader and background read-aloud services.
 * Chapter callbacks are delivered on the reader's main thread.
 */
interface ReadAloudReaderHost {
    fun readAloudSnapshot(): ReadAloudReaderSnapshot?

    fun requestReadAloudChapter(
        index: Int,
        onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
    ): Boolean

    fun requestPreviousReadAloudChapter(
        onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
    ): Boolean

    fun requestNextReadAloudChapter(
        onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
    ): Boolean

    /** Cancels the most recently accepted reader-host chapter request, if one is pending. */
    fun cancelReadAloudChapterRequest() {}

    /** Moves only the visible reader when speech follow is detached or unavailable. */
    fun requestVisibleChapter(next: Boolean): Boolean = false

    /** Synchronizes the spoken UTF-16 text offset to the existing reader's scroll position. */
    fun syncReadAloudProgress(positionUtf16: Int, chapterUrl: String, chapterIndex: Int)

    fun showReadAloudStatus(message: String)
}

/**
 * Holds a weak UI host plus process-scoped sessions. A retained session owns the existing
 * ReadingEngine/TOC, never an Activity, and remains usable after the reader is destroyed.
 */
object ReadAloudReaderHostRegistry {
    private var hostReference: WeakReference<ReadAloudReaderHost>? = null
    private var lastSnapshot: ReadAloudReaderSnapshot? = null
    private var activeSessionId: Long? = null
    private val sessions = linkedMapOf<Long, ReadAloudReaderSession>()
    private val retainedSessionIds = linkedSetOf<Long>()

    @Synchronized
    fun attach(host: ReadAloudReaderHost, session: ReadAloudReaderSession) {
        val previousId = activeSessionId
        if (previousId != null && previousId != session.sessionId &&
            previousId !in retainedSessionIds
        ) {
            sessions.remove(previousId)
            if (lastSnapshot?.sessionId == previousId) lastSnapshot = null
        }
        sessions[session.sessionId] = session
        activeSessionId = session.sessionId
        hostReference = WeakReference(host)
        val snapshot = host.readAloudSnapshot() ?: session.currentSnapshot()
        if (snapshot == null) {
            lastSnapshot = null
        } else {
            session.updateSnapshot(snapshot)
            lastSnapshot = session.currentSnapshot() ?: snapshot.immutableCopy()
        }
    }

    @Synchronized
    fun detach(host: ReadAloudReaderHost) {
        if (hostReference?.get() !== host) return
        val sessionId = activeSessionId
        val snapshot = host.readAloudSnapshot() ?: sessionId?.let(sessions::get)?.currentSnapshot()
        snapshot?.let {
            val session = sessions[it.sessionId]
            session?.updateSnapshot(it)
            lastSnapshot = session?.currentSnapshot() ?: it.immutableCopy()
        }
        hostReference = null
        activeSessionId = null
        if (sessionId != null && sessionId !in retainedSessionIds) {
            sessions.remove(sessionId)
            if (lastSnapshot?.sessionId == sessionId) lastSnapshot = null
        }
    }

    @Synchronized
    fun current(): ReadAloudReaderHost? {
        val host = hostReference?.get()
        if (host == null) hostReference = null
        return host
    }

    @Synchronized
    fun currentState(): ReadAloudReaderHostState {
        val host = hostReference?.get()
        if (host != null) {
            val session = activeSessionId?.let(sessions::get)
            val hostSnapshot = host.readAloudSnapshot() ?: session?.currentSnapshot()
            val snapshot = hostSnapshot?.let { candidate ->
                session?.updateSnapshot(candidate)
                session?.currentSnapshot() ?: candidate.immutableCopy()
            }
            if (snapshot != null) lastSnapshot = snapshot
            return ReadAloudReaderHostState(snapshot ?: lastSnapshot?.immutableCopy(), hostAvailable = true)
        }
        hostReference = null
        val sessionId = activeSessionId ?: retainedSessionIds.lastOrNull()
        val sessionSnapshot = sessionId?.let(sessions::get)?.currentSnapshot()?.immutableCopy()
        if (sessionSnapshot != null) lastSnapshot = sessionSnapshot
        return ReadAloudReaderHostState(sessionSnapshot ?: lastSnapshot?.immutableCopy(), hostAvailable = false)
    }

    fun currentSnapshot(): ReadAloudReaderSnapshot? = currentState().snapshot

    @Synchronized
    fun currentSession(): ReadAloudReaderSession? = (activeSessionId ?: retainedSessionIds.lastOrNull())?.let(sessions::get)

    @Synchronized
    fun session(sessionId: Long): ReadAloudReaderSession? = sessions[sessionId]

    @Synchronized
    fun retainSession(sessionId: Long): ReadAloudReaderSession? {
        val session = sessions[sessionId] ?: return null
        retainedSessionIds += sessionId
        return session
    }

    @Synchronized
    fun releaseSession(sessionId: Long) {
        retainedSessionIds -= sessionId
        if (activeSessionId != sessionId) {
            sessions.remove(sessionId)
            if (lastSnapshot?.sessionId == sessionId) lastSnapshot = null
        }
    }

    @Synchronized
    fun updateProgress(
        sessionId: Long,
        positionUtf16: Int,
        syncVisibleReader: Boolean = true,
    ) {
        val session = sessions[sessionId] ?: return
        val position = session.updateProgress(positionUtf16)
        session.currentSnapshot()?.let { lastSnapshot = it.immutableCopy() }
        if (syncVisibleReader && activeSessionId == sessionId) {
            val snapshot = session.currentSnapshot() ?: return
            hostReference?.get()?.syncReadAloudProgress(
                position, snapshot.chapterUrl, snapshot.chapterIndex,
            )
        }
    }
}
