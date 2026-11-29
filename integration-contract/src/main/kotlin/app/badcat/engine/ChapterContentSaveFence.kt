package app.badcat.engine

/**
 * In-process version fence for asynchronous chapter cache writes.
 *
 * The key is the upstream-compatible book URL + chapter index, extended with
 * Badcat's source identity. A replace advances the version before executing
 * the write, so even a failed replacement invalidates older in-flight tokens.
 */
class ChapterContentSaveFence {
    private data class BookOwner(val sourceId: String, val bookUrl: String)
    private val versions = HashMap<ChapterContentCacheKey, Long>()
    private val sourceEpochs = HashMap<String, Long>()
    private val bookEpochs = HashMap<BookOwner, Long>()
    private fun versionKey(key: ChapterContentCacheKey) = key.copy(descriptorRevision = null)

    companion object {
        /**
         * Shared by every on-disk chapter cache instance in this process so an
         * invalidation from one reader engine fences requests started by another.
         *
         * Generations are retained for the process lifetime; evicting one while
         * a request token is in flight could allow a stale write to publish.
         */
        val processWide = ChapterContentSaveFence()
    }

    @Synchronized
    fun token(key: ChapterContentCacheKey): ChapterContentSaveToken {
        val owner = BookOwner(key.sourceId, key.bookUrl)
        return ChapterContentSaveToken(key, versions[versionKey(key)] ?: 0L,
            sourceEpochs[key.sourceId] ?: 0L, bookEpochs[owner] ?: 0L)
    }

    @Synchronized
    fun isCurrent(token: ChapterContentSaveToken): Boolean {
        val owner = BookOwner(token.key.sourceId, token.key.bookUrl)
        return (versions[versionKey(token.key)] ?: 0L) == token.version &&
            (sourceEpochs[token.key.sourceId] ?: 0L) == token.sourceEpoch &&
            (bookEpochs[owner] ?: 0L) == token.bookEpoch
    }

    /** Execute publication atomically only if the request generation is current. */
    @Synchronized
    fun publishIfCurrent(token: ChapterContentSaveToken, publish: () -> Unit): Boolean {
        if (!isCurrent(token)) return false
        publish()
        return true
    }

    /** Advance generation before replacement; a throwing write still fences old requests. */
    @Synchronized
    fun replace(key: ChapterContentCacheKey, write: () -> Unit) {
        val normalized = versionKey(key)
        versions[normalized] = (versions[normalized] ?: 0L) + 1L
        write()
    }

    @Synchronized
    fun invalidate(key: ChapterContentCacheKey) {
        val normalized = versionKey(key)
        versions[normalized] = (versions[normalized] ?: 0L) + 1L
    }

    @Synchronized
    fun invalidateSource(sourceId: String) {
        require(sourceId.isNotBlank())
        sourceEpochs[sourceId] = (sourceEpochs[sourceId] ?: 0L) + 1L
    }

    @Synchronized
    fun invalidateBook(sourceId: String, bookUrl: String) {
        require(sourceId.isNotBlank() && bookUrl.isNotBlank())
        val owner = BookOwner(sourceId, bookUrl)
        bookEpochs[owner] = (bookEpochs[owner] ?: 0L) + 1L
    }
}
