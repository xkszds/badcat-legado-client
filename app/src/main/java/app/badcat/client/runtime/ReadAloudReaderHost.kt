package app.badcat.client.runtime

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

    /** Synchronizes the spoken UTF-16 text offset to the existing reader's scroll position. */
    fun syncReadAloudProgress(positionUtf16: Int)

    fun showReadAloudStatus(message: String)
}

/**
 * Weakly owns only the currently attached Activity. The last immutable snapshot survives
 * Activity destruction so a foreground service can finish the current chapter safely.
 */
object ReadAloudReaderHostRegistry {
    private var hostReference: WeakReference<ReadAloudReaderHost>? = null
    private var lastSnapshot: ReadAloudReaderSnapshot? = null

    @Synchronized
    fun attach(host: ReadAloudReaderHost) {
        hostReference = WeakReference(host)
        lastSnapshot = host.readAloudSnapshot()
    }

    @Synchronized
    fun detach(host: ReadAloudReaderHost) {
        if (hostReference?.get() === host) {
            host.readAloudSnapshot()?.let { lastSnapshot = it }
            hostReference = null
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
        if (host == null) {
            hostReference = null
            return ReadAloudReaderHostState(lastSnapshot, hostAvailable = false)
        }
        val snapshot = host.readAloudSnapshot()
        if (snapshot != null) lastSnapshot = snapshot
        return ReadAloudReaderHostState(snapshot ?: lastSnapshot, hostAvailable = true)
    }

    fun currentSnapshot(): ReadAloudReaderSnapshot? = currentState().snapshot

    @Synchronized
    fun clearSession(sessionId: Long) {
        if (lastSnapshot?.sessionId == sessionId) lastSnapshot = null
    }
}
