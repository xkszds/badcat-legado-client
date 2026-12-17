package io.legado.app.help

import app.badcat.engine.LegadoConcurrentRateLimiter
import io.legado.app.data.entities.BaseSource
import kotlinx.coroutines.runBlocking

/**
 * Pinned BaseSource-facing rate-limit API backed by the shared request limiter.
 *
 * The shared limiter owns the process-wide source-keyed window, so AnalyzeUrl,
 * source HTTP gateway calls and the source host do not maintain divergent counters.
 */
class ConcurrentRateLimiter(source: BaseSource?) {
    private val sourceKey = source?.getKey().orEmpty()
    private val concurrentRate = source?.concurrentRate
    private val delegate = LegadoConcurrentRateLimiter()

    companion object {
        fun updateConcurrentRate(key: String, concurrentRate: String) {
            LegadoConcurrentRateLimiter.updateConcurrentRate(key, concurrentRate)
        }
    }

    suspend fun <T> withLimit(block: suspend () -> T): T {
        delegate.acquire(sourceKey, concurrentRate)
        return block()
    }

    fun <T> withLimitBlocking(block: () -> T): T = runBlocking {
        delegate.acquire(sourceKey, concurrentRate)
        block()
    }
}
