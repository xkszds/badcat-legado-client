package app.badcat.client.runtime

import java.net.URI
import java.util.ArrayDeque
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import kotlin.coroutines.coroutineContext

/**
 * Bounded WAP site exploration. A WebView-backed PageLoader supplies rendered DOM;
 * exact per-entry origin allowlists may include explicitly associated reading hosts. The
 * coordinator never persists HTML/DOM and never activates a rule by itself.
 *
 * The caller must provide a robots-policy implementation. Unknown robots state must fail closed.
 */
class BadcatWapSiteCrawler(
    private val pageLoader: PageLoader,
    private val robotsPolicy: RobotsPolicy,
    private val observer: PageObserver,
    private val limits: Limits = Limits(),
    private val allowedOriginsForEntry: (String) -> Set<String> = BadcatWapSiteOriginPolicy::allowedOrigins,
) {
    data class Limits(
        val maxPages: Int = 120,
        val maxDepth: Int = 3,
        val maxSessionMillis: Long = 15 * 60 * 1000L,
        val minRequestIntervalMillis: Long = 2_000L,
        val maxHtmlChars: Int = 4 * 1024 * 1024,
        val maxLinksPerPage: Int = 300,
    ) {
        init {
            require(maxPages in 1..500)
            require(maxDepth in 0..8)
            require(maxSessionMillis in 10_000L..60 * 60 * 1000L)
            require(minRequestIntervalMillis in 1_000L..60_000L)
            require(maxHtmlChars in 64 * 1024..8 * 1024 * 1024)
            require(maxLinksPerPage in 1..1_000)
        }
    }

    enum class PageType { SEARCH_OR_LIST, BOOK_DETAIL, TABLE_OF_CONTENTS, CHAPTER, BLOCKED, UNKNOWN }
    enum class Outcome { COMPLETED, PAGE_LIMIT_REACHED, TIME_LIMIT_REACHED }

    data class CrawlReport(
        val origin: String,
        val outcome: Outcome,
        val visited: Int,
        val discovered: Int,
        val classified: Map<PageType, Int>,
        val rejectedLinks: Int,
        val failures: Int,
    )

    data class RenderedPage(val finalUrl: String, val html: String, val title: String = "")

    fun interface PageLoader {
        suspend fun load(url: String): RenderedPage
    }

    fun interface RobotsPolicy {
        /** Must return true only when robots.txt explicitly permits this URL; unknown/error => false. */
        suspend fun isAllowed(url: String): Boolean
    }

    interface PageObserver {
        /** Called synchronously while the page HTML is in memory; do not retain or persist html. */
        suspend fun onPage(url: String, html: String, type: PageType)
    }

    private data class FrontierItem(val url: String, val depth: Int)

    suspend fun crawl(entryUrl: String): CrawlReport {
        val origin = safeOrigin(entryUrl) ?: throw IllegalArgumentException("入口必须是无凭据的 HTTP(S) URL")
        val allowedOrigins = allowedOriginsForEntry(entryUrl).mapNotNull(::normalizeOrigin).toSet()
        require(origin in allowedOrigins) { "入口 origin 不在当前站点 allowlist 中" }
        val queue = ArrayDeque<FrontierItem>()
        val queued = LinkedHashSet<String>()
        val visited = LinkedHashSet<String>()
        val counts = PageType.values().associateWith { 0 }.toMutableMap()
        var discovered = 0
        var rejected = 0
        var failures = 0
        var lastRequestAt = 0L
        val startedAt = System.currentTimeMillis()
        val deadline = startedAt + limits.maxSessionMillis
        val seed = canonicalize(entryUrl) ?: throw IllegalArgumentException("入口 URL 无效")
        queue.add(FrontierItem(seed, 0))
        queued.add(seed)
        discovered++

        try {
            withTimeout(limits.maxSessionMillis) {
                while (queue.isNotEmpty() && visited.size < limits.maxPages) {
                    coroutineContext.ensureActive()
                    if (System.currentTimeMillis() >= deadline) break
                    val item = queue.removeFirst()
                    if (item.url in visited) continue
                    if (safeOrigin(item.url) !in allowedOrigins || !isAllowedByRobots(item.url)) {
                        rejected++
                        continue
                    }
                    visited.add(item.url)
                    val waitFor = limits.minRequestIntervalMillis - (System.currentTimeMillis() - lastRequestAt)
                    if (lastRequestAt > 0 && waitFor > 0) delay(waitFor)
                    lastRequestAt = System.currentTimeMillis()

                    val rendered = try {
                        pageLoader.load(item.url)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Throwable) {
                        failures++
                        continue
                    }
                    val finalUrl = canonicalize(rendered.finalUrl)
                    if (
                        finalUrl == null ||
                        safeOrigin(finalUrl) !in allowedOrigins ||
                        rendered.html.length > limits.maxHtmlChars ||
                        (finalUrl != item.url && !isAllowedByRobots(finalUrl))
                    ) {
                        rejected++
                        continue
                    }
                    val document = try {
                        Jsoup.parse(rendered.html, finalUrl)
                    } catch (_: Throwable) {
                        failures++
                        continue
                    }
                    val type = classify(document, finalUrl)
                    counts[type] = (counts[type] ?: 0) + 1
                    try {
                        observer.onPage(finalUrl, rendered.html, type)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Throwable) {
                        // A learning/parser failure must not stop link discovery for this site.
                        // Count it, but continue crawling the already-rendered page.
                        failures++
                    }

                    if (item.depth >= limits.maxDepth || type == PageType.BLOCKED) continue
                    val links = extractLinks(document, allowedOrigins, limits.maxLinksPerPage)
                    for (link in prioritize(links, type)) {
                        coroutineContext.ensureActive()
                        if (link in queued || link in visited) continue
                        if (queued.size + visited.size >= limits.maxPages * 4) break
                        queued.add(link)
                        queue.add(FrontierItem(link, item.depth + 1))
                        discovered++
                    }
                }
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            return report(origin, Outcome.TIME_LIMIT_REACHED, visited.size, discovered, counts, rejected, failures)
        } catch (cancelled: CancellationException) {
            throw cancelled
        }
        val outcome = when {
            visited.size >= limits.maxPages && queue.isNotEmpty() -> Outcome.PAGE_LIMIT_REACHED
            System.currentTimeMillis() >= deadline -> Outcome.TIME_LIMIT_REACHED
            else -> Outcome.COMPLETED
        }
        return report(origin, outcome, visited.size, discovered, counts, rejected, failures)
    }

    private suspend fun isAllowedByRobots(url: String): Boolean = try {
        robotsPolicy.isAllowed(url)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Throwable) {
        false
    }

    private fun report(
        origin: String, outcome: Outcome, visited: Int, discovered: Int,
        counts: Map<PageType, Int>, rejected: Int, failures: Int,
    ) = CrawlReport(origin, outcome, visited, discovered, counts.toMap(), rejected, failures)

    private fun classify(doc: Document, url: String): PageType {
        val text = doc.body()?.text().orEmpty()
        val lowerUrl = url.lowercase(Locale.ROOT)
        val title = doc.title().lowercase(Locale.ROOT)
        val bodyText = text.lowercase(Locale.ROOT)
        if (listOf("cf-challenge", "人机验证", "访问验证", "安全检查", "captcha").any {
                doc.select("#challenge-form, .cf-challenge, iframe[src*=captcha]").isNotEmpty() || bodyText.contains(it)
            }
        ) return PageType.BLOCKED

        val anchors = doc.select("a[href]")
        val chapterAnchors = anchors.count { a ->
            val label = a.text().trim().lowercase(Locale.ROOT)
            label.matches(Regex(".*(第.{1,12}[章节回]|chapter\\s*\\d+|正文|开始阅读).*")) ||
                a.attr("href").lowercase(Locale.ROOT).matches(Regex(".*(chapter|read|/\\d+/?$).*"))
        }
        val hasTocMarker = doc.select("#list, #catalog, #chapterlist, .chapter-list, .catalog, .book-chapter-list").isNotEmpty()
        if (hasTocMarker || (chapterAnchors >= 8 && anchors.size >= 8)) return PageType.TABLE_OF_CONTENTS

        val hasBookMeta = doc.select("meta[property=og:type][content*=book], meta[property=og:novel:book_name], meta[name=book_name]").isNotEmpty()
        val hasBookTitle = doc.select("h1, .book-title, .bookname, .book-info h2").any { it.text().isNotBlank() }
        if ((hasBookMeta || hasBookTitle) && (chapterAnchors >= 1 || lowerUrl.contains("/book/") || lowerUrl.contains("/novel/"))) {
            return PageType.BOOK_DETAIL
        }

        val listMarker = doc.select(".search-result, .book-list, .booklist, .result-list, .rank-list, .list-books").isNotEmpty()
        if (listMarker) return PageType.SEARCH_OR_LIST

        // A site-wide search form may coexist with a standalone literary article. Prefer
        // strong long-form body evidence over the mere presence of a search input.
        val paragraphs = doc.select("article p, main p, .content p, #content p, .read-content p").count { it.text().trim().length >= 20 }
        val article = doc.select("article, main, #content, .content, .read-content, .chapter-content").maxByOrNull { it.text().length }
        val articleLength = article?.text()?.trim()?.length ?: 0
        if (article != null && articleLength >= 500 && (paragraphs >= 2 || articleLength >= 900)) return PageType.CHAPTER

        val searchForm = doc.select("form input[type=search], form input[name*=keyword], form input[name*=search]").isNotEmpty()
        if (searchForm || title.contains("搜索") || lowerUrl.contains("search") || lowerUrl.contains("/category/")) {
            return PageType.SEARCH_OR_LIST
        }
        return PageType.UNKNOWN
    }

    private fun extractLinks(doc: Document, allowedOrigins: Set<String>, limit: Int): List<String> {
        val result = LinkedHashSet<String>()
        for (anchor in doc.select("a[href]")) {
            if (result.size >= limit) break
            val raw = anchor.attr("abs:href")
            val normalized = canonicalize(raw) ?: continue
            if (safeOrigin(normalized) !in allowedOrigins || isClearlyNonContentPath(normalized)) continue
            result.add(normalized)
        }
        return result.toList()
    }

    private fun prioritize(links: List<String>, type: PageType): List<String> = when (type) {
        PageType.SEARCH_OR_LIST, PageType.BOOK_DETAIL, PageType.TABLE_OF_CONTENTS -> links.sortedByDescending {
            val value = it.lowercase(Locale.ROOT)
            when {
                value.contains("book") || value.contains("novel") -> 5
                value.contains("catalog") || value.contains("list") || value.contains("toc") -> 4
                value.contains("chapter") || value.contains("read") -> 3
                value.contains("search") -> 2
                else -> 1
            }
        }
        else -> links
    }

    private fun isClearlyNonContentPath(url: String): Boolean {
        val path = URI(url).path.orEmpty().lowercase(Locale.ROOT)
        return listOf("/login", "/logout", "/register", "/user/", "/account/", "/cart", "/comment/", "/api/").any(path::contains)
    }

    private fun canonicalize(raw: String): String? {
        return try {
            val uri = URI(raw.trim()).normalize()
            if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https") || uri.host.isNullOrBlank() ||
                uri.rawUserInfo != null || uri.port !in -1..65535
            ) return null
            val query = uri.rawQuery?.split('&')?.filterNot { part ->
                val key = part.substringBefore('=').lowercase(Locale.ROOT)
                key.startsWith("utm_") || key in setOf("fbclid", "gclid", "spm", "from")
            }?.joinToString("&")?.takeIf { it.isNotBlank() }
            buildString {
                append(uri.scheme.lowercase(Locale.ROOT)).append("://").append(uri.rawAuthority.substringAfterLast('@'))
                append(uri.rawPath.ifBlank { "/" })
                if (query != null) append('?').append(query)
            }
        } catch (_: Exception) { null }
    }

    internal fun classifyForTests(html: String, url: String): PageType = classify(Jsoup.parse(html, url), url)

    private fun normalizeOrigin(origin: String): String? = safeOrigin(origin)

    internal fun classifyForTests(html: String, url: String): PageType = classify(Jsoup.parse(html, url), url)

    private fun safeOrigin(raw: String): String? = try {
        val uri = URI(raw)
        if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https") || uri.host.isNullOrBlank() || uri.rawUserInfo != null) null
        else "${uri.scheme.lowercase(Locale.ROOT)}://${uri.host.lowercase(Locale.ROOT)}:${effectivePort(uri)}"
    } catch (_: Exception) { null }

    private fun effectivePort(uri: URI): Int = if (uri.port >= 0) uri.port else if (uri.scheme.equals("https", true)) 443 else 80
}


/**
 * Explicit, exact-origin aliases for known site-owned reading hosts. This is deliberately
 * not a wildcard/subdomain rule: unrelated hosts and ports remain outside the crawl boundary.
 */
internal object BadcatWapSiteOriginPolicy {
    fun allowedOrigins(entryUrl: String): Set<String> {
        val entry = runCatching { URI(entryUrl) }.getOrNull() ?: return emptySet()
        val scheme = entry.scheme?.lowercase(Locale.ROOT) ?: return emptySet()
        val host = entry.host?.lowercase(Locale.ROOT) ?: return emptySet()
        val port = if (entry.port >= 0) entry.port else if (scheme == "https") 443 else 80
        val origin = "$scheme://$host:$port"
        return when {
            scheme == "https" && host == "www.zongheng.com" && port == 443 ->
                setOf(origin, "https://read.zongheng.com:443")
            else -> setOf(origin)
        }
    }
}


/** Exact-origin allowlist; no wildcard subdomain matching is permitted. */
internal object BadcatWapSiteOriginPolicy {
    fun allowedOrigins(entryUrl: String): Set<String> {
        val uri = runCatching { URI(entryUrl) }.getOrNull() ?: return emptySet()
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return emptySet()
        val host = uri.host?.lowercase(Locale.ROOT) ?: return emptySet()
        val port = if (uri.port >= 0) uri.port else if (scheme == "https") 443 else 80
        val entryOrigin = "$scheme://$host:$port"
        return if (scheme == "https" && host == "www.zongheng.com" && port == 443) {
            setOf(entryOrigin, "https://read.zongheng.com:443")
        } else setOf(entryOrigin)
    }
}
