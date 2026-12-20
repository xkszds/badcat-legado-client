package io.legado.app.help

import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.SourceRequestRateLimiter
import io.legado.app.data.entities.BaseSource

/**
 * Pinned BaseSource-facing rate-limit API backed by the shared request limiter.
 *
 * The shared limiter owns the process-wide source-keyed window, so AnalyzeUrl,
 * source HTTP gateway calls and the source host do not maintain divergent counters.
 */
class ConcurrentRateLimiter private constructor(
    source: BaseSource?,
    private val delegate: SourceRequestRateLimiter,
) {
    private val sourceKey = source?.getKey().orEmpty()
    private val concurrentRate = source?.concurrentRate

    constructor(source: BaseSource?) : this(source, LegadoConcurrentRateLimiter())

    companion object {
        fun updateConcurrentRate(key: String, concurrentRate: String) {
            LegadoConcurrentRateLimiter.updateConcurrentRate(key, concurrentRate)
        }

        /** Deterministic adapter seam for proving the BaseSource-facing API wiring. */
        internal fun withDelegate(
            source: BaseSource?,
            delegate: SourceRequestRateLimiter,
        ): ConcurrentRateLimiter = ConcurrentRateLimiter(source, delegate)
    }

    /** Reserve the batch's source slot; requests issued inside the batch still acquire separately. */
    suspend fun getConcurrentRecord() {
        delegate.reserveBatch(sourceKey, concurrentRate)
    }

    /** Pinned synchronous counterpart to getConcurrentRecord(). */
    fun getConcurrentRecordBlocking() {
        delegate.reserveBatchBlocking(sourceKey, concurrentRate)
    }

    suspend fun <T> withLimit(block: suspend () -> T): T {
        getConcurrentRecord()
        return block()
    }

    /** Keep the caller blocked while the shared limiter waits, as pinned JsExtensions does. */
    fun <T> withLimitBlocking(block: () -> T): T {
        getConcurrentRecordBlocking()
        return block()
    }
}
