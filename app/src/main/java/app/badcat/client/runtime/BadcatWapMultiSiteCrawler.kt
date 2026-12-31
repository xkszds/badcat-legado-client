package app.badcat.client.runtime

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/**
 * Runs independent website-entry crawls sequentially.
 *
 * Each target gets a fresh SiteSession so cookies, WebView state, robots cache and discovery
 * frontier cannot leak between unrelated origins. A failed site is recorded and does not prevent
 * later sites from running. This class accepts entry URLs only; it never asks callers to enumerate
 * detail, catalog or chapter URLs.
 */
class BadcatWapMultiSiteCrawler(
    private val sessionFactory: SiteSessionFactory,
) {
    data class SiteTarget(
        val id: String,
        val entryUrl: String,
        val allowedOrigins: Set<String> = BadcatWapSiteOriginPolicy.allowedOrigins(entryUrl),
    ) {
        init {
            require(id.isNotBlank() && id.length <= 128)
            require(entryUrl.isNotBlank() && entryUrl.length <= 16 * 1024)
        }
    }

    data class SiteResult(
        val target: SiteTarget,
        val report: BadcatWapSiteCrawler.CrawlReport?,
        val failure: String?,
    )

    data class BatchReport(
        val results: List<SiteResult>,
        val visited: Int,
        val discovered: Int,
        val rejectedLinks: Int,
        val failures: Int,
        val classified: Map<BadcatWapSiteCrawler.PageType, Int>,
    )

    interface SiteSession : AutoCloseable {
        suspend fun crawl(entryUrl: String): BadcatWapSiteCrawler.CrawlReport
    }

    fun interface SiteSessionFactory {
        fun create(target: SiteTarget): SiteSession
    }

    suspend fun crawl(targets: List<SiteTarget>): BatchReport {
        require(targets.isNotEmpty()) { "At least one website entry is required" }
        require(targets.size <= 50) { "A batch is limited to 50 website entries" }
        require(targets.map { it.id }.distinct().size == targets.size) {
            "Website entry IDs must be unique"
        }

        val results = ArrayList<SiteResult>(targets.size)
        for (target in targets) {
            coroutineContext.ensureActive()
            var session: SiteSession? = null
            try {
                session = sessionFactory.create(target)
                val report = session.crawl(target.entryUrl)
                results += SiteResult(target, report, null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                results += SiteResult(
                    target = target,
                    report = null,
                    failure = error.message?.take(512) ?: error.javaClass.simpleName,
                )
            } finally {
                try {
                    session?.close()
                } catch (_: Exception) {
                    // Cleanup failure must not mask the site's crawl result or caller cancellation.
                }
            }
        }

        val reports = results.mapNotNull { it.report }
        val classified = BadcatWapSiteCrawler.PageType.values().associateWith { type ->
            reports.sumOf { it.classified[type] ?: 0 }
        }
        return BatchReport(
            results = results,
            visited = reports.sumOf { it.visited },
            discovered = reports.sumOf { it.discovered },
            rejectedLinks = reports.sumOf { it.rejectedLinks },
            failures = results.count { it.failure != null } + reports.sumOf { it.failures },
            classified = classified,
        )
    }
}
