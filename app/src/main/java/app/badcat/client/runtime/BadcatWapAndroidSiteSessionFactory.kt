package app.badcat.client.runtime

import android.content.Context
import android.view.ViewGroup
import io.legado.app.ui.browser.WebViewModel
import okhttp3.OkHttpClient

/**
 * Android composition root for one isolated WAP site session at a time.
 * The caller supplies a dedicated, attached crawler container, never the foreground reader WebView.
 */
class BadcatWapAndroidSiteSessionFactory(
    private val context: Context,
    private val crawlerContainer: ViewGroup,
    private val viewModel: WebViewModel,
    private val robotsHttpClient: OkHttpClient? = null,
) : BadcatWapMultiSiteCrawler.SiteSessionFactory {

    override fun create(
        target: BadcatWapMultiSiteCrawler.SiteTarget,
    ): BadcatWapMultiSiteCrawler.SiteSession {
        val loader = BadcatWapCrawlerWebViewPageLoader(context, crawlerContainer, target.allowedOrigins)
        val robots = robotsHttpClient?.let(::BadcatWapRobotsTxtPolicy)
            ?: BadcatWapRobotsTxtPolicy()
        val crawler = BadcatWapSiteCrawler(
            pageLoader = loader,
            robotsPolicy = robots,
            observer = BadcatWapLearningPageObserver(viewModel),
            allowedOriginsForEntry = { target.allowedOrigins },
            allowedOriginsForEntry = { target.allowedOrigins },
        )
        return object : BadcatWapMultiSiteCrawler.SiteSession {
            override suspend fun crawl(entryUrl: String): BadcatWapSiteCrawler.CrawlReport =
                crawler.crawl(entryUrl)

            override fun close() {
                loader.close()
            }
        }
    }
}
