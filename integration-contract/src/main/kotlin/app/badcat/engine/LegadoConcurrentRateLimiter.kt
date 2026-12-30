package app.badcat.engine

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.delay

/**
 * Pinned Legado ConcurrentRateLimiter semantics for AnalyzeUrl HTTP calls.
 *
 * This is a request-frequency window, not an in-flight semaphore. Records are
 * process-global and keyed by the upstream source key.
 */
class LegadoConcurrentRateLimiter(
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val wait: suspend (Long) -> Unit = { delay(it) },
    private val blockingWait: (Long) -> Unit = { Thread.sleep(it) },
) : SourceRequestRateLimiter {

    override fun updateConcurrentRate(sourceKey: String, concurrentRate: String) {
        Companion.updateConcurrentRate(sourceKey, concurrentRate)
    }

    override suspend fun acquire(sourceKey: String, concurrentRate: String?) {
        if (sourceKey.isBlank() || concurrentRate.isNullOrEmpty() || concurrentRate == "0") return
        while (true) {
            val waitTime = fetchStart(sourceKey, concurrentRate)
            if (waitTime <= 0L) return
            wait(waitTime)
        }
    }

    /** Match upstream ConcurrentRateLimiter.getConcurrentRecordBlocking(). */
    override fun acquireBlocking(sourceKey: String, concurrentRate: String?) {
        if (sourceKey.isBlank() || concurrentRate.isNullOrEmpty() || concurrentRate == "0") return
        while (true) {
            val waitTime = fetchStart(sourceKey, concurrentRate)
            if (waitTime <= 0L) return
            blockingWait(waitTime)
        }
    }

    private fun fetchStart(sourceKey: String, concurrentRate: String): Long {
        var isNewRecord = false
        val record = records.computeIfAbsent(sourceKey) {
            isNewRecord = true
            val rateIndex = concurrentRate.indexOf('/')
            if (rateIndex > 0) {
                val accessLimit = concurrentRate.take(rateIndex).toIntOrNull() ?: 1
                val interval = concurrentRate.substring(rateIndex + 1).toIntOrNull() ?: 0
                ConcurrentRecord(nowMillis(), accessLimit, interval, 1)
            } else {
                ConcurrentRecord(
                    nowMillis(),
                    1,
                    concurrentRate.toIntOrNull() ?: 0,
                    1,
                )
            }
        }
        if (isNewRecord) return 0L

        return synchronized(record) {
            val nextTime = record.time + record.interval.toLong()
            val now = nowMillis()
            when {
                now >= nextTime -> {
                    record.time = now
                    record.frequency = 1
                    0L
                }
                record.frequency < record.accessLimit -> {
                    record.frequency++
                    0L
                }
                else -> nextTime - now
            }
        }
    }

    companion object {
        private val records = ConcurrentHashMap<String, ConcurrentRecord>()

        /** Mirrors BaseSource.putConcurrent/updateConcurrentRate for later host wiring. */
        fun updateConcurrentRate(sourceKey: String, concurrentRate: String) {
            records.compute(sourceKey) { _, record ->
                try {
                    val rateIndex = concurrentRate.indexOf('/')
                    when {
                        rateIndex > 0 -> {
                            val accessLimit = concurrentRate.take(rateIndex).toInt()
                            val interval = concurrentRate.substring(rateIndex + 1).toInt()
                            require(accessLimit > 0 && interval > 0)
                            ConcurrentRecord(
                                record?.time ?: System.currentTimeMillis(),
                                accessLimit,
                                interval,
                                record?.frequency ?: 0,
                            )
                        }
                        concurrentRate.toInt() > 0 -> ConcurrentRecord(
                            record?.time ?: System.currentTimeMillis(),
                            1,
                            concurrentRate.toInt(),
                            record?.frequency ?: 0,
                        )
                        else -> record
                    }
                } catch (_: NumberFormatException) {
                    record
                } catch (_: IllegalArgumentException) {
                    record
                }
            }
        }

        internal fun clearForTests() {
            records.clear()
        }
    }

    private data class ConcurrentRecord(
        var time: Long,
        val accessLimit: Int,
        val interval: Int,
        var frequency: Int,
    )
}