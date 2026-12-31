package app.badcat.client.runtime

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lifecycle-friendly start/stop facade for a caller-owned Activity/ViewModel scope.
 * The caller must provide an attached, dedicated crawler container to the session factory.
 */
class BadcatWapSiteCrawlController(
    private val scope: CoroutineScope,
    private val crawler: BadcatWapMultiSiteCrawler,
) {
    private val lock = Any()
    private var activeJob: Job? = null
    private val running = AtomicBoolean(false)

    fun isRunning(): Boolean = running.get()

    fun start(
        targets: List<BadcatWapMultiSiteCrawler.SiteTarget>,
        onCompleted: (BadcatWapMultiSiteCrawler.BatchReport) -> Unit,
        onFailed: (Throwable) -> Unit,
    ): Boolean = synchronized(lock) {
        if (activeJob?.isActive == true) return@synchronized false
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                val report = crawler.crawl(targets)
                if (kotlin.coroutines.coroutineContext[Job]?.isActive == true) {
                    onCompleted(report)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onFailed(error)
            }
        }
        activeJob = job
        running.set(true)
        job.invokeOnCompletion {
            synchronized(lock) {
                if (activeJob === job) {
                    activeJob = null
                    running.set(false)
                }
            }
        }
        job.start()
        true
    }

    fun stop() {
        synchronized(lock) {
            // Keep the job registered until its finally/completion path has closed the current
            // SiteSession; a new batch must not overlap teardown of the previous WebView.
            activeJob?.cancel()
        }
    }
}
