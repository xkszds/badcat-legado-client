package app.badcat.client.runtime

import app.badcat.engine.ChapterImageAnchor
import java.lang.ref.WeakReference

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
)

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
    fun syncReadAloudProgress(positionUtf16: Int)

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
        lastSnapshot = snapshot?.copy(
            paragraphs = snapshot.paragraphs.toList(),
            imageAnchors = snapshot.imageAnchors.toList(),
        )
    }

    @Synchronized
    fun detach(host: ReadAloudReaderHost) {
        if (hostReference?.get() !== host) return
        val sessionId = activeSessionId
        val snapshot = host.readAloudSnapshot() ?: sessionId?.let(sessions::get)?.currentSnapshot()
        snapshot?.let {
            lastSnapshot = it
            sessions[it.sessionId]?.updateSnapshot(it)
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
            val snapshot = host.readAloudSnapshot() ?: session?.currentSnapshot()
            if (snapshot != null) {
                lastSnapshot = snapshot
                session?.updateSnapshot(snapshot)
            }
            return ReadAloudReaderHostState(snapshot ?: lastSnapshot, hostAvailable = true)
        }
        hostReference = null
        val sessionId = activeSessionId ?: retainedSessionIds.lastOrNull()
        val sessionSnapshot = sessionId?.let(sessions::get)?.currentSnapshot()
        if (sessionSnapshot != null) lastSnapshot = sessionSnapshot
        return ReadAloudReaderHostState(sessionSnapshot ?: lastSnapshot, hostAvailable = false)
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
        session.currentSnapshot()?.let { lastSnapshot = it }
        if (syncVisibleReader && activeSessionId == sessionId) {
            hostReference?.get()?.syncReadAloudProgress(position)
        }
    }
}
