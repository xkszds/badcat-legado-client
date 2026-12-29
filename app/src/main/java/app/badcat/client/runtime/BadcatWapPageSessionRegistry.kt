package app.badcat.client.runtime

import app.badcat.engine.BadcatWapPageSnapshot

/**
 * Bounded process-local handoff from the WAP WebView page parser to the native
 * reading flow. It intentionally stores no account identifier or raw page HTML.
 */
object BadcatWapPageSessionRegistry {
    private const val MAX_SESSIONS = 8
    private val lock = Any()
    private val sessions = LinkedHashMap<String, BadcatWapPageSnapshot>(MAX_SESSIONS, 0.75f, true)

    fun put(snapshot: BadcatWapPageSnapshot) {
        synchronized(lock) {
            sessions[snapshot.detailUrl] = snapshot.copy(chapters = snapshot.chapters.toList())
            while (sessions.size > MAX_SESSIONS) {
                val oldest = sessions.entries.iterator()
                if (!oldest.hasNext()) break
                oldest.next()
                oldest.remove()
            }
        }
    }

    fun get(detailUrl: String): BadcatWapPageSnapshot? = synchronized(lock) {
        sessions[detailUrl]?.let { it.copy(chapters = it.chapters.toList()) }
    }

    fun clear(detailUrl: String) {
        synchronized(lock) { sessions.remove(detailUrl) }
    }

    internal fun clearForTests() {
        synchronized(lock) { sessions.clear() }
    }
}
