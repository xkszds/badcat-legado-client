package app.badcat.engine

import java.net.URI
import org.jsoup.Jsoup

data class BadcatWapBookIdentity(
    val name: String,
    val author: String?,
)

data class BadcatWapChapterLink(
    val index: Int,
    val title: String,
    val url: String,
)

data class BadcatWapPageSnapshot(
    val detailUrl: String,
    val bookName: String,
    val author: String?,
    val chapters: List<BadcatWapChapterLink>,
    val tocErrorCode: EngineErrorCode? = null,
    val tocErrorMessage: String? = null,
    /** Original PPConfigItem dataType: 0 novel, 1 comic, 2 video. */
    val dataTypeValue: Int = 0,
)

/**
 * Conservative static subset of the original TransEngine/TransUtils webpage path.
 * The caller must select the exact Host config from the offline catalog first.
 * The original novel TransEngine.transList/transContent path is static: it
 * consumes pageRule through the RE/XPath helper and does not execute the comic
 * pageJs fields or nextPageRule. This adapter intentionally mirrors that
 * single-response novel behavior; it does not invent pagination.
 */
object BadcatWapPageParser {
    const val MAX_DOCUMENT_CHARS = 4 * 1024 * 1024

    fun parseBookIdentity(
        document: SourceDocument,
        config: BadcatPpConfigItem,
        fallbackBookName: String? = null,
    ): EngineResult<BadcatWapBookIdentity> {
        if (document.body.length > MAX_DOCUMENT_CHARS) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat WAP detail document exceeds the configured size limit",
            )
        }
        if (config.dataTypeValue !in setOf(0, 1)) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Book identity PPRule is not supported for this media type",
            )
        }
        val name = config.bookNameRule?.takeIf { it.pageRule.isNotBlank() }?.let { rule ->
            when (val result = BadcatPpRuleEvaluator.extractScalar(document, rule)) {
                is EngineResult.Success -> result.value?.trim()?.takeIf(String::isNotEmpty)
                is EngineResult.Failure -> return result
            }
        } ?: fallbackBookName?.trim()?.takeIf(String::isNotEmpty)
        if (name.isNullOrBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "The selected Host PPRule did not identify a book name",
            )
        }
        val author = config.authorRule?.takeIf { it.pageRule.isNotBlank() }?.let { rule ->
            when (val result = BadcatPpRuleEvaluator.extractScalar(document, rule)) {
                is EngineResult.Success -> result.value?.trim()?.takeIf(String::isNotEmpty)
                is EngineResult.Failure -> return result
            }
        }
        return EngineResult.Success(BadcatWapBookIdentity(name, author))
    }

    /**
     * Reproduces the recovered TransUtils list subset: XPath-selected Elements,
     * direct href attribute, element text, URL resolution, XPath order and
     * first-occurrence URL de-duplication. Extra PPRule fields not consumed by
     * the original novel transList path are preserved in the model but ignored.
     */
    fun parseNovelToc(
        document: SourceDocument,
        config: BadcatPpConfigItem,
    ): EngineResult<List<BadcatWapChapterLink>> {
        if (document.body.length > MAX_DOCUMENT_CHARS) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat WAP TOC document exceeds the configured size limit",
            )
        }
        if (config.dataTypeValue != 0) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "The WAP novel TOC parser cannot consume a comic/video rule",
            )
        }
        val rule = config.listRule ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "The selected Host has no Badcat novel listRule",
        )
        val elements = when (val result = BadcatPpRuleEvaluator.extractNovelListElements(document, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val seen = HashSet<String>()
        val chapters = ArrayList<BadcatWapChapterLink>()
        elements.forEach { element ->
            val title = element.text().trim()
            val href = element.attr("href").trim()
            if (title.isBlank() || href.isBlank()) return@forEach
            val absolute = resolveSafeHttpUrl(document.url, href) ?: return@forEach
            if (seen.add(absolute)) {
                chapters += BadcatWapChapterLink(chapters.size, title, absolute)
            }
        }
        return if (chapters.isEmpty()) {
            EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "The selected Host PPRule listRule produced no safe chapter links on this page",
            )
        } else {
            EngineResult.Success(chapters)
        }
    }

    /**
     * Static comic TOC extraction. The recovered comic TransList path consumes
     * listRule.pageRule and chapterIsReverse; all packaged comic list rules use XPath.
     */
    fun parseComicToc(
        document: SourceDocument,
        config: BadcatPpConfigItem,
    ): EngineResult<List<BadcatWapChapterLink>> {
        if (document.body.length > MAX_DOCUMENT_CHARS) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Badcat WAP comic TOC document exceeds the configured size limit")
        }
        if (config.dataTypeValue != 1) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "The comic TOC parser requires a comic PPRule")
        }
        val rule = config.listRule ?: return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "The selected Host has no Badcat comic listRule")
        val elements = when (val result = BadcatPpRuleEvaluator.extractNovelListElements(document, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val seen = HashSet<String>()
        val chapters = ArrayList<BadcatWapChapterLink>()
        elements.forEach { element ->
            val title = element.text().trim()
            val href = element.attr("href").trim()
            if (title.isBlank() || href.isBlank()) return@forEach
            val absolute = resolveSafeHttpUrl(document.url, href) ?: return@forEach
            if (seen.add(absolute)) chapters += BadcatWapChapterLink(chapters.size, title, absolute)
        }
        if (chapters.isEmpty()) return EngineResult.Failure(EngineErrorCode.NOT_FOUND, "The selected Host comic listRule produced no safe chapter links on this page")
        val ordered = if (rule.chapterIsReverse) chapters.asReversed() else chapters
        return EngineResult.Success(ordered.mapIndexed { index, chapter -> chapter.copy(index = index) })
    }

    /**
     * Returns a static HTML fragment safe for the current Canvas text/image/link
     * model. Unsafe links and embedded controls are rejected rather than stripped
     * or flattened; safe HTTP(S) anchors are preserved for the native link path.
     */
    fun extractSafeNovelContentHtml(
        document: SourceDocument,
        config: BadcatPpConfigItem,
    ): EngineResult<String> {
        if (document.body.length > MAX_DOCUMENT_CHARS) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat WAP chapter document exceeds the configured size limit",
            )
        }
        if (config.dataTypeValue != 0) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "The WAP novel content parser cannot consume a comic/video rule",
            )
        }
        val rule = config.contentRule ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "The selected Host has no Badcat novel contentRule",
        )
        val html = when (val result = BadcatPpRuleEvaluator.extractContentHtml(document, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        } ?: return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND,
            "The selected Host PPRule contentRule did not match this chapter",
        )
        val root = try {
            Jsoup.parseBodyFragment(html, document.url).body()
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Badcat WAP chapter fragment could not be parsed",
                error,
            )
        }
        val unsafeLink = root.select("a").any { link ->
            (link.hasAttr("href") && (link.attr("href").isBlank() || resolveSafeHttpUrl(document.url, link.attr("href").trim()) == null)) ||
                link.attributes().asList().any { it.key.lowercase().startsWith("on") }
        }
        if (unsafeLink || root.select(
                "area, form, input, button, select, textarea, video, audio, iframe, object, embed, [onclick]",
            ).isNotEmpty()
        ) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "The chapter contains unsafe links or embedded controls not yet represented by Canvas",
            )
        }
        return EngineResult.Success(html)
    }

    /** Dispatch only the recovered static novel and comic page paths. */
    fun parsePage(
        document: SourceDocument,
        config: BadcatPpConfigItem,
        fallbackBookName: String? = null,
    ): EngineResult<BadcatWapPageSnapshot> {
        val identity = when (val result = parseBookIdentity(document, config, fallbackBookName)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val toc = when (config.dataTypeValue) {
            0 -> parseNovelToc(document, config)
            1 -> parseComicToc(document, config)
            else -> return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Video PPRule requires the dedicated video path/episode flow")
        }
        return when (toc) {
            is EngineResult.Success -> EngineResult.Success(BadcatWapPageSnapshot(
                detailUrl = document.url, bookName = identity.name, author = identity.author,
                chapters = toc.value, dataTypeValue = config.dataTypeValue,
            ))
            is EngineResult.Failure -> EngineResult.Success(BadcatWapPageSnapshot(
                detailUrl = document.url, bookName = identity.name, author = identity.author,
                chapters = emptyList(), tocErrorCode = toc.code, tocErrorMessage = toc.message,
                dataTypeValue = config.dataTypeValue,
            ))
        }
    }

    /** Static comic pageRule adapter; unimplemented pageJs branches fail closed. */
    fun extractSafeComicContentHtml(
        document: SourceDocument,
        config: BadcatPpConfigItem,
    ): EngineResult<String> {
        if (document.body.length > MAX_DOCUMENT_CHARS) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Badcat WAP comic page exceeds the configured size limit")
        if (config.dataTypeValue != 1) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "The comic content parser requires a comic PPRule")
        val rule = config.contentRule ?: return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "The selected Host has no Badcat comic contentRule")
        if (rule.pageJs.isNotBlank() || rule.pageJsForSingleHtml.isNotBlank()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "This comic Host requires a PPRule JavaScript path that is not enabled")
        }
        val urls = when (val result = BadcatPpRuleEvaluator.extractComicImageUrls(document, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (urls.isEmpty()) return EngineResult.Failure(EngineErrorCode.NOT_FOUND, "The selected Host comic pageRule produced no safe image URLs")
        return EngineResult.Success(buildString {
            urls.forEach { url ->
                append("<img src=\"")
                append(escapeHtmlAttribute(url))
                append("\" />")
            }
        })
    }

    fun extractSafeContentHtml(document: SourceDocument, config: BadcatPpConfigItem): EngineResult<String> =
        when (config.dataTypeValue) {
            0 -> extractSafeNovelContentHtml(document, config)
            1 -> extractSafeComicContentHtml(document, config)
            else -> EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Video PPRule does not use the novel/comic page content path")
        }

    private fun escapeHtmlAttribute(value: String): String = buildString(value.length) {
        value.forEach { character -> append(when (character) {
            '&' -> "&amp;"
            '<' -> "&lt;"
            '>' -> "&gt;"
            '"' -> "&quot;"
            '\'' -> "&#39;"
            else -> character.toString()
        }) }
    }

    private fun resolveSafeHttpUrl(baseUrl: String, href: String): String? = runCatching {
        val base = URI(baseUrl)
        if (base.scheme?.lowercase() !in setOf("http", "https") ||
            base.host.isNullOrBlank() || base.userInfo != null
        ) return null
        val target = base.resolve(URI(href)).normalize()
        val scheme = target.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (target.host.isNullOrBlank() || target.userInfo != null) return null
        target.toASCIIString()
    }.getOrNull()
}
