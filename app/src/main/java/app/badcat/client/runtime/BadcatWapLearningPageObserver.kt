package app.badcat.client.runtime

import io.legado.app.ui.browser.WebViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jsoup.Jsoup
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import app.badcat.engine.ChapterContent

/**
 * Bridges discovered rendered WAP pages into the existing production PPRule parser/learner.
 *
 * Detail and TOC pages are parsed through WebViewModel.parseBadcatWapPage. Chapter pages must
 * either exactly match a TOC URL or be reached through an explicit same-origin next-page link
 * from an already-associated page; pagination URLs are mapped back to the TOC chapter identity.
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
    private data class ChapterAssembly(var content: ChapterContent, val pages: MutableSet<String>)
    private val paginationAliases = LinkedHashMap<String, Pair<String, String>>()
    private val chapterAssemblies = LinkedHashMap<String, ChapterAssembly>()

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
                cancellationJob = coroutineContext[Job],
            )
        } ?: return

        synchronized(knownSnapshots) {
            knownSnapshots[url] = snapshot
            while (knownSnapshots.size > MAX_KNOWN_DETAILS) {
                val oldest = knownSnapshots.entries.iterator()
                if (!oldest.hasNext()) break
                val evictedDetail = oldest.next().key
                oldest.remove()
                paginationAliases.entries.removeAll { it.value.first == evictedDetail }
                chapterAssemblies.keys.removeAll { it.startsWith(evictedDetail + '\u0000') }
            }
        }
    }

    private suspend fun observeChapter(url: String, html: String) {
        val resolved = synchronized(knownSnapshots) {
            val direct = knownSnapshots.entries.lastOrNull { (_, snapshot) ->
                snapshot.chapters.any { chapter -> chapter.url == url }
            }?.let { (detail, snapshot) ->
                detail to snapshot.chapters.singleOrNull { it.url == url }?.url
            }
            direct ?: paginationAliases[url]?.let { it.first to it.second }
        } ?: return
        val detailUrl = resolved.first
        val chapterUrl = resolved.second ?: return
        val snapshot = synchronized(knownSnapshots) { knownSnapshots[detailUrl] } ?: return
        val chapterUrls = snapshot.chapters.map { it.url }.toSet()
        val nextPage = BadcatWapChapterPagination.findNextPageUrl(url, html, chapterUrls)
        if (nextPage != null) {
            synchronized(knownSnapshots) {
                val existing = paginationAliases[nextPage]
                val candidate = detailUrl to chapterUrl
                if ((existing == null || existing == candidate) &&
                    paginationAliases.size < MAX_PAGINATION_ALIASES
                ) paginationAliases[nextPage] = candidate
            }
        }

        val assemblyKey = detailUrl + '\u0000' + chapterUrl
        val shouldParsePage = synchronized(knownSnapshots) {
            val assembly = chapterAssemblies[assemblyKey]
            assembly == null || (url !in assembly.pages && assembly.pages.size < MAX_PAGES_PER_CHAPTER)
        }
        if (!shouldParsePage) return

        suspendCancellableCoroutine<Unit> { continuation ->
            viewModel.parseBadcatWapChapter(
                detailUrl = detailUrl,
                chapterUrl = chapterUrl,
                html = html,
                pageUrl = url,
                onParsed = { pageContent ->
                    synchronized(knownSnapshots) {
                        val key = detailUrl + '\u0000' + chapterUrl
                        val assembly = chapterAssemblies[key]
                        when {
                            assembly == null -> {
                                chapterAssemblies[key] = ChapterAssembly(pageContent, linkedSetOf(url))
                                while (chapterAssemblies.size > MAX_CHAPTER_ASSEMBLIES) {
                                    val oldest = chapterAssemblies.entries.iterator()
                                    if (!oldest.hasNext()) break
                                    oldest.next()
                                    oldest.remove()
                                }
                                BadcatWapPageSessionRegistry.putChapterContent(detailUrl, chapterUrl, pageContent)
                            }
                            url !in assembly.pages && assembly.pages.size < MAX_PAGES_PER_CHAPTER -> {
                                val merged = BadcatWapChapterPagination.merge(assembly.content, pageContent, assembly.pages.size + 1)
                                if (merged != null) {
                                    assembly.pages += url
                                    assembly.content = merged
                                    BadcatWapPageSessionRegistry.putChapterContent(detailUrl, chapterUrl, merged)
                                } else {
                                    BadcatWapPageSessionRegistry.putChapterContent(detailUrl, chapterUrl, assembly.content)
                                }
                            }
                            else -> BadcatWapPageSessionRegistry.putChapterContent(detailUrl, chapterUrl, assembly.content)
                        }
                    }
                    if (continuation.isActive) continuation.resume(Unit)
                },
                onFailure = {
                    if (continuation.isActive) continuation.resume(Unit)
                },
                pageUrl = url,
                cancellationJob = coroutineContext[Job],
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
        private const val MAX_PAGINATION_ALIASES = 256
        private const val MAX_PAGES_PER_CHAPTER = 8
        private const val MAX_CHAPTER_ASSEMBLIES = 16
        private val GENERIC_TITLES = setOf(
            "首页", "小说首页", "搜索", "搜索结果", "排行榜", "分类", "目录", "阅读",
            "Home", "Search", "Search Results", "Novel",
        )
    }
}
