package app.badcat.client.runtime

import io.legado.app.ui.browser.WebViewModel
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jsoup.Jsoup
import java.net.URI
import kotlin.coroutines.resume

/**
 * Bridges discovered rendered WAP pages into the existing production PPRule parser/learner.
 *
 * Detail and TOC pages are parsed through WebViewModel.parseBadcatWapPage; chapter pages are
 * parsed only when their exact URL belongs to a TOC snapshot discovered earlier in this crawl.
 * Raw HTML is passed through for the duration of the callback and is never retained here.
 *
 * This observer is deliberately WAP-only. Legado JS/raw-response source parsing is not invoked.
 */
class BadcatWapLearningPageObserver(
    private val viewModel: WebViewModel,
) : BadcatWapSiteCrawler.PageObserver {
    private val knownSnapshots = LinkedHashMap<String, app.badcat.engine.BadcatWapPageSnapshot>(
        MAX_KNOWN_DETAILS, 0.75f, true,
    )

    override suspend fun onPage(
        url: String,
        html: String,
        type: BadcatWapSiteCrawler.PageType,
    ) {
        when (type) {
            BadcatWapSiteCrawler.PageType.BOOK_DETAIL,
            BadcatWapSiteCrawler.PageType.TABLE_OF_CONTENTS -> observeDetailOrToc(url, html)
            BadcatWapSiteCrawler.PageType.CHAPTER -> observeChapter(url, html)
            else -> Unit
        }
    }

    private suspend fun observeDetailOrToc(url: String, html: String) {
        val title = runCatching { Jsoup.parse(html, url).title().trim() }.getOrDefault("")
        val fallbackBookName = normalizeFallbackTitle(title) ?: return
        val snapshot = suspendCancellableCoroutine<app.badcat.engine.BadcatWapPageSnapshot?> { continuation ->
            viewModel.parseBadcatWapPage(
                url = url,
                html = html,
                fallbackBookName = fallbackBookName,
                onParsed = { value ->
                    if (continuation.isActive) continuation.resume(value)
                },
                onFailure = {
                    if (continuation.isActive) continuation.resume(null)
                },
            )
        } ?: return

        synchronized(knownSnapshots) {
            knownSnapshots[url] = snapshot
            while (knownSnapshots.size > MAX_KNOWN_DETAILS) {
                val oldest = knownSnapshots.entries.iterator()
                if (!oldest.hasNext()) break
                oldest.next()
                oldest.remove()
            }
        }
    }

    private suspend fun observeChapter(url: String, html: String) {
        val detailUrl = synchronized(knownSnapshots) {
            knownSnapshots.entries.lastOrNull { (_, snapshot) ->
                snapshot.chapters.any { chapter -> chapter.url == url }
            }?.key
        } ?: return

        suspendCancellableCoroutine<Unit> { continuation ->
            viewModel.parseBadcatWapChapter(
                detailUrl = detailUrl,
                chapterUrl = url,
                html = html,
                onParsed = {
                    if (continuation.isActive) continuation.resume(Unit)
                },
                onFailure = {
                    if (continuation.isActive) continuation.resume(Unit)
                },
            )
        }
    }

    private fun normalizeFallbackTitle(raw: String): String? {
        val value = raw
            .replace(Regex("\\s*[-_|｜].{1,40}$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (value.length !in 2..120) return null
        if (value in GENERIC_TITLES) return null
        return value
    }

    companion object {
        private const val MAX_KNOWN_DETAILS = 8
        private val GENERIC_TITLES = setOf(
            "首页", "小说首页", "搜索", "搜索结果", "排行榜", "分类", "目录", "阅读",
            "Home", "Search", "Search Results", "Novel",
        )
    }
}
