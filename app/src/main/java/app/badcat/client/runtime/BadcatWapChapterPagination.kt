package app.badcat.client.runtime

import app.badcat.engine.ChapterContent
import java.net.URI
import org.jsoup.Jsoup

/**
 * Conservative WAP same-chapter pagination evidence and content merger.
 * Only explicit rel=next or unambiguous next-page labels establish a page relation.
 */
internal object BadcatWapChapterPagination {
    private const val MAX_PAGE_URL_CHARS = 16 * 1024
    private const val MAX_MERGED_TEXT_CHARS = 4 * 1024 * 1024

    fun isSameOriginPage(pageUrl: String, chapterUrl: String): Boolean {
        val page = safeUri(pageUrl) ?: return false
        val chapter = safeUri(chapterUrl) ?: return false
        return isSafeSameOrigin(page, chapter)
    }

    fun findNextPageUrl(pageUrl: String, html: String, chapterUrls: Set<String>): String? {
        if (html.length > MAX_MERGED_TEXT_CHARS) return null
        val base = safeUri(pageUrl) ?: return null
        val document = runCatching { Jsoup.parse(html, pageUrl) }.getOrNull() ?: return null
        for (anchor in document.select("a[href]")) {
            val labels = sequenceOf(anchor.text(), anchor.attr("aria-label"), anchor.attr("title"))
                .map(String::trim)
                .filter(String::isNotEmpty)
                .map(String::lowercase)
                .toList()
            val labelledNext = labels.any { it in NEXT_LABELS }
            val chapterNavigation = labels.any { it.contains("章") || it.contains("chapter") }
            if (chapterNavigation || !labelledNext) continue
            val raw = anchor.attr("href").trim()
            if (raw.isEmpty() || raw.length > MAX_PAGE_URL_CHARS) continue
            val target = runCatching { base.resolve(URI(raw)).normalize() }.getOrNull() ?: continue
            if (!isSafeSameOrigin(base, target)) continue
            val resolved = target.toASCIIString()
            if (resolved == pageUrl || resolved in chapterUrls) continue
            return resolved
        }
        return null
    }

    fun merge(previous: ChapterContent, next: ChapterContent, pageIndex: Int): ChapterContent? {
        val separator = if (previous.text.isNotBlank() && next.text.isNotBlank()) "\n\n" else ""
        val offset = previous.text.length + separator.length
        if (offset + next.text.length > MAX_MERGED_TEXT_CHARS) return null
        return ChapterContent(
            title = previous.title.ifBlank { next.title },
            text = previous.text + separator + next.text,
            nextPageUrl = next.nextPageUrl,
            previousChapterUrl = previous.previousChapterUrl ?: next.previousChapterUrl,
            imageAnchors = previous.imageAnchors + next.imageAnchors.map {
                it.copy(id = "page:$pageIndex:${it.id}", textOffsetUtf16 = it.textOffsetUtf16 + offset)
            },
            imageAnchorsComplete = previous.imageAnchorsComplete && next.imageAnchorsComplete,
            bookContent = previous.bookContent ?: next.bookContent,
            nextPageUrls = (previous.nextPageUrls + next.nextPageUrls).distinct().take(256),
            linkAnchors = previous.linkAnchors + next.linkAnchors.map {
                it.copy(id = "page:$pageIndex:${it.id}", startOffsetUtf16 = it.startOffsetUtf16 + offset, endOffsetUtf16 = it.endOffsetUtf16 + offset)
            },
            linkAnchorsComplete = previous.linkAnchorsComplete && next.linkAnchorsComplete,
            documentAnchors = previous.documentAnchors + next.documentAnchors.map {
                it.copy(id = "page:$pageIndex:${it.id}", textOffsetUtf16 = it.textOffsetUtf16 + offset)
            },
            documentAnchorsComplete = previous.documentAnchorsComplete && next.documentAnchorsComplete,
        )
    }

    private fun safeUri(raw: String): URI? = runCatching {
        URI(raw).also {
            require(it.scheme.equals("http", true) || it.scheme.equals("https", true))
            require(!it.host.isNullOrBlank() && it.rawUserInfo == null)
        }
    }.getOrNull()

    private fun isSafeSameOrigin(base: URI, target: URI): Boolean {
        if (target.scheme?.lowercase() !in setOf("http", "https") ||
            target.host.isNullOrBlank() || target.rawUserInfo != null || target.fragment != null
        ) return false
        fun port(uri: URI) = if (uri.port >= 0) uri.port else if (uri.scheme.equals("https", true)) 443 else 80
        return base.scheme.equals(target.scheme, true) &&
            base.host.equals(target.host, true) && port(base) == port(target)
    }

    private val NEXT_LABELS = setOf("下一页", "下页", "下一頁", "next page")
}
