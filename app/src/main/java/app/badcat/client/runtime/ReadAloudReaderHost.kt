package app.badcat.client.runtime

import java.lang.ref.WeakReference

/**
 * Immutable snapshot of the active Badcat reader state consumed by read-aloud services.
 * This deliberately describes the current WebView reader, not Legado's Canvas TextChapter.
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

    fun showReadAloudStatus(message: String)
}

/** Weakly owns only the currently attached reader; services never retain an Activity. */
object ReadAloudReaderHostRegistry {
    private var hostReference: WeakReference<ReadAloudReaderHost>? = null

    @Synchronized
    fun attach(host: ReadAloudReaderHost) {
        hostReference = WeakReference(host)
    }

    @Synchronized
    fun detach(host: ReadAloudReaderHost) {
        if (hostReference?.get() === host) hostReference = null
    }

    @Synchronized
    fun current(): ReadAloudReaderHost? {
        val host = hostReference?.get()
        if (host == null) hostReference = null
        return host
    }

    fun currentSnapshot(): ReadAloudReaderSnapshot? = current()?.readAloudSnapshot()
}
