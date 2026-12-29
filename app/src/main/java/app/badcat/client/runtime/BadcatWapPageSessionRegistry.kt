package app.badcat.client.runtime

import app.badcat.engine.BadcatWapPageSnapshot
import app.badcat.engine.ChapterContent

/**
 * Bounded process-local handoff from the WAP WebView page parser to the native
 * reading flow. It intentionally stores no account identifier or raw page HTML.
 */
object BadcatWapPageSessionRegistry {
    private const val MAX_SESSIONS = 8
    private val lock = Any()
    private val sessions = LinkedHashMap<String, BadcatWapPageSnapshot>(MAX_SESSIONS, 0.75f, true)
    private const val MAX_CHAPTER_CONTENTS = 16
    private val chapterContents = LinkedHashMap<String, ChapterContent>(MAX_CHAPTER_CONTENTS, 0.75f, true)

    fun put(snapshot: BadcatWapPageSnapshot) {
        synchronized(lock) {
            chapterContents.keys.removeAll { it.startsWith(chapterContentPrefix(snapshot.detailUrl)) }
            sessions[snapshot.detailUrl] = snapshot.copy(chapters = snapshot.chapters.toList())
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
        sessions[detailUrl]?.let { it.copy(chapters = it.chapters.toList()) }
    }

    fun putChapterContent(detailUrl: String, chapterUrl: String, content: ChapterContent) {
        require(detailUrl.isNotBlank() && chapterUrl.isNotBlank())
        require(content.text.length <= 4 * 1024 * 1024 && content.imageAnchors.size <= 8192) { "Badcat WAP chapter content exceeds the session limit" }
        synchronized(lock) {
            if (detailUrl !in sessions) return
            chapterContents[chapterContentKey(detailUrl, chapterUrl)] = content.copy(
                imageAnchors = content.imageAnchors.toList(), nextPageUrls = content.nextPageUrls.toList(),
            )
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
            chapterContents[chapterContentKey(detailUrl, chapterUrl)]?.let {
                it.copy(imageAnchors = it.imageAnchors.toList(), nextPageUrls = it.nextPageUrls.toList())
            }
        }

    fun clear(detailUrl: String) {
        synchronized(lock) {
            sessions.remove(detailUrl)
            chapterContents.keys.removeAll { it.startsWith(chapterContentPrefix(detailUrl)) }
        }
    }

    private fun chapterContentKey(detailUrl: String, chapterUrl: String): String =
        chapterContentPrefix(detailUrl) + chapterUrl

    private fun chapterContentPrefix(detailUrl: String): String = detailUrl + '\u0000'

    internal fun clearForTests() {
        synchronized(lock) { sessions.clear(); chapterContents.clear() }
    }
}
