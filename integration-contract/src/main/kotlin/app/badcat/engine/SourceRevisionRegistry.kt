package app.badcat.engine

import java.security.MessageDigest

/** Process-wide snapshot of complete source descriptors observed from the durable catalog. */
class SourceRevisionRegistry {
    private val lock = Any()
    private var initialized = false
    private var revisions: Map<String, String> = emptyMap()

    companion object {
        val processWide = SourceRevisionRegistry()
    }

    fun revisionOf(source: BookSource): String? {
        val raw = source.rawJson?.takeIf(String::isNotBlank) ?: return null
        return revisionOfRawJson(raw)
    }

    fun revisionOfRawJson(rawJson: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(rawJson.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    fun publishSnapshot(sources: List<BookSource>) {
        val snapshot = sources.mapNotNull { source -> revisionOf(source)?.let { source.id to it } }.toMap()
        publishRevisions(snapshot)
    }

    /** Publish lightweight identity/revision data without materializing full BookSource descriptors. */
    fun publishRevisions(snapshot: Map<String, String>) {
        synchronized(lock) {
            revisions = snapshot.toMap()
            initialized = true
        }
    }

    fun isCurrent(source: BookSource): Boolean {
        val revision = revisionOf(source) ?: return true
        synchronized(lock) { return !initialized || revisions[source.id] == revision }
    }
}
