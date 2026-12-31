package app.badcat.client.runtime

import app.badcat.engine.BadcatWapPageSnapshot
import app.badcat.engine.ChapterContent

/**
 * Bounded process-local handoff from the WAP WebView page parser to the native
 * reading flow. It intentionally stores no account identifier or raw page HTML.
 */
object BadcatWapPageSessionRegistry {
    private const val MAX_SESSIONS = 8
    private fun <T> immutableList(values: List<T>): List<T> =
        java.util.Collections.unmodifiableList(ArrayList(values))
    private val lock = Any()
    private val sessions = LinkedHashMap<String, BadcatWapPageSnapshot>(MAX_SESSIONS, 0.75f, true)
    private const val MAX_CHAPTER_CONTENTS = 16
    private val chapterContents = LinkedHashMap<String, ChapterContent>(MAX_CHAPTER_CONTENTS, 0.75f, true)

    fun put(snapshot: BadcatWapPageSnapshot) {
        synchronized(lock) {
            chapterContents.keys.removeAll { it.startsWith(chapterContentPrefix(snapshot.detailUrl)) }
            sessions[snapshot.detailUrl] = snapshot.copy(chapters = immutableList(snapshot.chapters))
            while (sessions.size > MAX_SESSIONS) {
                val oldest = sessions.entries.iterator()
                if (!oldest.hasNext()) break
                val evicted = oldest.next().key
                oldest.remove()
                chapterContents.keys.removeAll { it.startsWith(chapterContentPrefix(evicted)) }
            }
        }
    }

    fun get(detailUrl: String): BadcatWapPageSnapshot? = synchronized(lock) {
        sessions[detailUrl]?.let { it.copy(chapters = immutableList(it.chapters)) }
    }

    /** Resolve a user-opened chapter URL to the bounded detail-page session that discovered it. */
    fun findDetailUrlForChapter(chapterUrl: String): String? = synchronized(lock) {
        sessions.values.firstOrNull { snapshot -> snapshot.chapters.any { it.url == chapterUrl } }?.detailUrl
    }

    fun putChapterContent(detailUrl: String, chapterUrl: String, content: ChapterContent) {
        require(detailUrl.isNotBlank() && chapterUrl.isNotBlank())
        require(
            content.text.length <= 4 * 1024 * 1024 &&
                content.imageAnchors.size <= 8192 &&
                content.linkAnchors.size <= 8192 &&
                content.documentAnchors.size <= 8192 &&
                content.nextPageUrls.size <= 256,
        ) { "Badcat WAP chapter content exceeds the session limit" }
        synchronized(lock) {
            if (detailUrl !in sessions) return
            chapterContents[chapterContentKey(detailUrl, chapterUrl)] = content.toSessionSnapshot()
            while (chapterContents.size > MAX_CHAPTER_CONTENTS) {
                val oldest = chapterContents.entries.iterator()
                if (!oldest.hasNext()) break
                oldest.next()
                oldest.remove()
            }
        }
    }

    fun getChapterContent(detailUrl: String, chapterUrl: String): ChapterContent? =
        synchronized(lock) {
            chapterContents[chapterContentKey(detailUrl, chapterUrl)]?.toSessionSnapshot()
        }

    fun clear(detailUrl: String) {
        synchronized(lock) {
            sessions.remove(detailUrl)
            chapterContents.keys.removeAll { it.startsWith(chapterContentPrefix(detailUrl)) }
        }
    }

    private fun ChapterContent.toSessionSnapshot(): ChapterContent = copy(
        imageAnchors = immutableList(imageAnchors),
        nextPageUrls = immutableList(nextPageUrls),
        linkAnchors = immutableList(linkAnchors),
        documentAnchors = immutableList(documentAnchors),
        bookContent = bookContent?.immutableCopy(),
    )

    private fun chapterContentKey(detailUrl: String, chapterUrl: String): String =
        chapterContentPrefix(detailUrl) + chapterUrl

    private fun chapterContentPrefix(detailUrl: String): String = detailUrl + '\u0000'

    internal fun clearForTests() {
        synchronized(lock) { sessions.clear(); chapterContents.clear() }
    }
}
