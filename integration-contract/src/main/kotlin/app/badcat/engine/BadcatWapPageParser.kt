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
)

/**
 * Conservative static subset of the original TransEngine/TransUtils webpage path.
 * The caller must select the exact Host config from the offline catalog first.
 * No PPRule JavaScript, next-page script, URL conversion, or generic Legado
 * ReplaceRule execution is performed here.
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
        if (config.dataTypeValue != 0) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "The WAP novel reader does not apply novel PPRule to comic/video hosts",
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
     * first-occurrence URL de-duplication. Unsupported nextPageRule is explicit.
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
        if (hasUnrecoveredPageBehavior(rule)) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat novel TOC pagination/script fields have not been recovered for the webpage path",
            )
        }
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
     * Returns only a static HTML fragment safe for the current Canvas text/image
     * model. Until native link anchors exist, interactive or embedded content
     * is rejected rather than silently stripped or flattened.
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
        if (hasUnrecoveredPageBehavior(rule)) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat novel body pagination/script fields have not been recovered for the webpage path",
            )
        }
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

    fun parsePage(
        document: SourceDocument,
        config: BadcatPpConfigItem,
        fallbackBookName: String? = null,
    ): EngineResult<BadcatWapPageSnapshot> {
        val identity = when (val result = parseBookIdentity(document, config, fallbackBookName)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return when (val toc = parseNovelToc(document, config)) {
            is EngineResult.Success -> EngineResult.Success(
                BadcatWapPageSnapshot(
                    detailUrl = document.url,
                    bookName = identity.name,
                    author = identity.author,
                    chapters = toc.value,
                ),
            )
            is EngineResult.Failure -> EngineResult.Success(
                BadcatWapPageSnapshot(
                    detailUrl = document.url,
                    bookName = identity.name,
                    author = identity.author,
                    chapters = emptyList(),
                    tocErrorCode = toc.code,
                    tocErrorMessage = toc.message,
                ),
            )
        }
    }

    private fun hasUnrecoveredPageBehavior(rule: BadcatPpRule): Boolean =
        rule.nextPageRule.isNotBlank() ||
            rule.pageJs.isNotBlank() ||
            rule.pageJsForSingleHtml.isNotBlank()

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
