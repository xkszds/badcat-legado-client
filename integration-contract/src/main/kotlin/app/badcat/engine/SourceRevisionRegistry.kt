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

    /**
     * Hash canonical JSON incrementally. String.toByteArray() duplicates the complete
     * descriptor as a UTF-8 byte array, which can be a sizeable transient allocation
     * for rule/script-heavy sources. REPLACE matches String.toByteArray(UTF_8) for
     * malformed surrogate input while the fixed buffer bounds additional memory.
     */
    fun revisionOfRawJson(rawJson: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val encoder = Charsets.UTF_8.newEncoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPLACE)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPLACE)
        val input = java.nio.CharBuffer.wrap(rawJson)
        val output = java.nio.ByteBuffer.allocate(8 * 1024)
        while (true) {
            val result = encoder.encode(input, output, true)
            output.flip()
            digest.update(output)
            output.clear()
            if (result.isUnderflow) break
            if (result.isError) result.throwException()
        }
        while (true) {
            val result = encoder.flush(output)
            output.flip()
            digest.update(output)
            output.clear()
            if (result.isUnderflow) break
            if (result.isError) result.throwException()
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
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
