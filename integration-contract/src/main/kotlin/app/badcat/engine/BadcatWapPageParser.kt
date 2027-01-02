package app.badcat.engine

import java.net.URI
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.CoroutineContext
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
 * The original novel TransEngine.transList/transContent path is static: it
 * consumes pageRule through the RE/XPath helper and does not execute comic
 * pageJs fields. The separate extractNovelNextPageUrls adapter interprets an
 * explicit contentRule.nextPageRule only as a same-chapter continuation; it
 * never adds those continuation URLs to the novel TOC.
 */
object BadcatWapPageParser {
    const val MAX_DOCUMENT_CHARS = 4 * 1024 * 1024

    fun parseBookIdentity(
        document: SourceDocument,
        config: BadcatPpConfigItem,
        fallbackBookName: String? = null,
        coroutineContext: CoroutineContext? = null,
        fallbackAuthor: String? = null,
    ): EngineResult<BadcatWapBookIdentity> {
        coroutineContext?.ensureActive()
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
            when (val result = BadcatPpRuleEvaluator.extractScalar(document, rule, coroutineContext)) {
                is EngineResult.Success -> result.value?.trim()?.takeIf(String::isNotEmpty)
                is EngineResult.Failure -> null
            }
        } ?: fallbackBookName?.trim()?.takeIf(String::isNotEmpty)
        if (name.isNullOrBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "The selected Host PPRule did not identify a book name",
            )
        }
        val ruleAuthor = config.authorRule?.takeIf { it.pageRule.isNotBlank() }?.let { rule ->
            when (val result = BadcatPpRuleEvaluator.extractScalar(document, rule, coroutineContext)) {
                is EngineResult.Success -> result.value?.trim()?.takeIf(String::isNotEmpty)
                is EngineResult.Failure -> null
            }
        }
        val author = ruleAuthor ?: fallbackAuthor?.trim()?.takeIf(String::isNotEmpty)
        coroutineContext?.ensureActive()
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
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<BadcatWapChapterLink>> {
        coroutineContext?.ensureActive()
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
        val elements = when (val result = BadcatPpRuleEvaluator.extractNovelListElements(document, rule, coroutineContext)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val seen = HashSet<String>()
        val chapters = ArrayList<BadcatWapChapterLink>()
        elements.forEach { element ->
            coroutineContext?.ensureActive()
            val title = element.text().trim()
            val href = element.attr("href").trim()
            if (title.isBlank() || href.isBlank()) return@forEach
            val absolute = resolveSafeHttpUrl(document.url, href) ?: return@forEach
            if (seen.add(absolute)) {
                chapters += BadcatWapChapterLink(chapters.size, title, absolute)
            }
        }
        coroutineContext?.ensureActive()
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
     * Returns a static HTML fragment safe for the current Canvas text/image/link
     * model. Unsafe links and embedded controls are rejected rather than stripped
     * or flattened; safe HTTP(S) anchors are preserved for the native link path.
     */
    fun extractSafeNovelContentHtml(
        document: SourceDocument,
        config: BadcatPpConfigItem,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<String> {
        coroutineContext?.ensureActive()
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
        val html = when (val result = BadcatPpRuleEvaluator.extractContentHtml(document, rule, coroutineContext)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        } ?: return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND,
            "The selected Host PPRule contentRule did not match this chapter",
        )
        val root = try {
            Jsoup.parseBodyFragment(html, document.url).body().also { coroutineContext?.ensureActive() }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Badcat WAP chapter fragment could not be parsed",
                error,
            )
        }
        var unsafeLink = false
        val blockedTags = setOf("area", "form", "input", "button", "select", "textarea", "video", "audio", "iframe", "object", "embed", "script", "style", "noscript", "xmp", "noembed", "noframes", "plaintext", "template", "svg", "math", "source")
        for (element in root.getAllElements()) {
            coroutineContext?.ensureActive()
            if (element.normalName() in blockedTags) { unsafeLink = true; break }
            for (attribute in element.attributes().asList()) {
                coroutineContext?.ensureActive()
                if (attribute.key.lowercase().startsWith("on")) { unsafeLink = true; break }
            }
            if (unsafeLink) break
            if (element.normalName() == "a" && element.hasAttr("href")) {
                val href = element.attr("href").trim()
                if (href.isBlank() || resolveSafeHttpUrl(document.url, href) == null) { unsafeLink = true; break }
            }
        }
        coroutineContext?.ensureActive()
        if (unsafeLink) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "The chapter contains unsafe links or embedded controls not yet represented by Canvas",
            )
        }
        coroutineContext?.ensureActive()
        when (val images = BadcatPpRuleEvaluator.normalizeSafeNovelImageElements(root, document.url, coroutineContext)) {
            is EngineResult.Failure -> return images
            is EngineResult.Success -> Unit
        }
        coroutineContext?.ensureActive()
        if (root.text().isBlank() && root.select("img[src]").isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "The selected Badcat PPRule content container is empty",
            )
        }
        return EngineResult.Success(root.html())
    }

    /**
     * Infer a display title for a standalone chapter opened without a preceding TOC session.
     * Prefer a visible heading; document title and browser title are bounded fallbacks.
     */
    fun inferStandaloneChapterTitle(
        document: SourceDocument,
        fallbackTitle: String? = null,
    ): String {
        val parsed = Jsoup.parse(document.body, document.url)
        val segments = runCatching { URI(document.url).path.orEmpty().split('/').filter(String::isNotBlank) }
            .getOrDefault(emptyList())
        val knowPathsChapterTitle = if (segments.size == 4 &&
            segments[0].equals("works", true) && segments[2].equals("chapters", true)
        ) {
            parsed.select("h2, h3").firstOrNull {
                Regex("""^第[0-9零〇一二两三四五六七八九十百千万]+章(?:[\s　].*)?$""")
                    .containsMatchIn(it.text().trim())
            }?.text()?.trim()
        } else null
        val numericBookChapterTitle = if (segments.size == 2 &&
            segments[0].matches(Regex("""\d{4,12}""")) &&
            segments[1].matches(Regex("""\d{1,12}\.html"""))
        ) {
            Regex("""^(第[0-9零一二三四五六七八九十百千万]+[章节回卷]\s*[^,，|_]{1,80})""")
                .find(parsed.title().trim())?.groupValues?.getOrNull(1)?.trim()
        } else null
        val opaqueSlugChapterTitle = if (segments.size == 2 &&
            segments[0].matches(Regex("""[a-z0-9-]{2,120}""", RegexOption.IGNORE_CASE)) &&
            segments[1].matches(Regex("""[a-z0-9]{6,24}\.html""", RegexOption.IGNORE_CASE))
        ) {
            val chapterMarker = Regex("""第[0-9零〇一二三四五六七八九十百千万]+章""")
            val source = listOf(parsed.selectFirst("h1")?.text().orEmpty(), parsed.title().orEmpty())
                .firstOrNull { chapterMarker.containsMatchIn(it) }
            source?.let {
                val marker = chapterMarker.find(it) ?: return@let null
                it.substring(marker.range.first)
                    .substringBefore("（第")
                    .substringBefore("(第")
                    .substringBefore("_")
                    .trim()
                    .takeIf { title -> title.length in 2..120 }
            }
        } else null
        val tingyuChapterTitle = if (segments.size == 3 &&
            segments[0].equals("info", true) &&
            segments[1].matches(Regex("""\d{1,12}""")) &&
            segments[2].matches(Regex("""\d{1,12}\.html"""))
        ) {
            val chapterMarker = Regex("""第[0-9零〇一二两三四五六七八九十百千万]+章""")
            val visibleHeading = parsed.selectFirst("h1")?.text().orEmpty()
            val titleSource = listOf(visibleHeading, parsed.title().orEmpty())
                .firstOrNull { chapterMarker.containsMatchIn(it) }
            titleSource?.let { source ->
                val marker = chapterMarker.find(source) ?: return@let null
                if (chapterMarker.containsMatchIn(visibleHeading)) {
                    source.substring(marker.range.first).trim()
                } else {
                    marker.value
                }
            }
        } else null
        val candidates = listOfNotNull(
            knowPathsChapterTitle,
            tingyuChapterTitle,
            opaqueSlugChapterTitle,
            numericBookChapterTitle,
            parsed.selectFirst("h1")?.text()?.trim(),
            parsed.selectFirst("h2")?.text()?.trim(),
            parsed.title()?.trim(),
            fallbackTitle?.trim(),
        )
        return candidates.firstOrNull { candidate ->
            candidate.length in 2..120 &&
                candidate.any { it.isLetterOrDigit() } &&
                candidate.lowercase() !in setOf("home", "index", "首页", "目录", "最新章节", "阅读器")
        } ?: "网页章节"
    }

    /**
     * Prefer the configured Badcat TOC rule, but recover a conservative full-book
     * list when that rule only selects one volume/section. Discovered candidates
     * are used for this page only; they are not persisted until the normal
     * multi-page rule verification path approves them.
     */
    fun parseNovelTocWithConservativeExpansion(
        document: SourceDocument,
        config: BadcatPpConfigItem,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<BadcatWapChapterLink>> {
        coroutineContext?.ensureActive()
        val configured = parseNovelToc(document, config, coroutineContext)
        if (config.dataTypeValue != 0) return configured
        val configuredChapters = (configured as? EngineResult.Success)?.value.orEmpty()
        val candidates = when (val discovered = BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(
            document, limit = 10, coroutineContext = coroutineContext,
        )) {
            is EngineResult.Failure -> return if (configuredChapters.isNotEmpty()) configured else discovered
            is EngineResult.Success -> discovered.value
        }
        var best = configuredChapters
        for (candidate in candidates) {
            coroutineContext?.ensureActive()
            val parsed = parseNovelToc(document, config.copy(listRule = candidate.rule), coroutineContext)
            val chapters = (parsed as? EngineResult.Success)?.value ?: continue
            if (chapters.size <= best.size || chapters.size < 3) continue
            if (!chapters.all { isLikelyNovelChapterTitle(it.title) }) continue
            best = chapters
        }
        coroutineContext?.ensureActive()
        return if (best.isNotEmpty()) EngineResult.Success(
            best.mapIndexed { index, chapter -> chapter.copy(index = index) },
        ) else configured
    }

    private fun isLikelyNovelChapterTitle(value: String): Boolean {
        val title = value.trim()
        if (title.length !in 2..120) return false
        return Regex(
            """^(?:第[0-9零〇一二两三四五六七八九十百千万]+[章节回卷]|序章|前言|楔子|终章|尾声|番外)""",
        ).containsMatchIn(title) || Regex(
            """^(?:chapter|ch\\.?|episode|ep\\.?)\\s*[-:#]?\\s*\\d+""",
            RegexOption.IGNORE_CASE,
        ).containsMatchIn(title)
    }

    fun extractNovelNextPageUrls(
        document: SourceDocument,
        config: BadcatPpConfigItem,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<String>> {
        coroutineContext?.ensureActive()
        val contentRule = config.contentRule ?: return EngineResult.Success(emptyList())
        val expression = contentRule.nextPageRule.trim()
        if (expression.isEmpty()) return EngineResult.Success(emptyList())
        val candidates = when (contentRule.ruleType) {
            BadcatPpRuleType.XPATH -> when (val result = BadcatPpRuleEvaluator.extractNovelListElements(
                document,
                BadcatPpRule(ruleTypeValue = contentRule.ruleTypeValue, pageRule = expression),
                coroutineContext,
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.map { it.attr("href").trim() to it.text().trim() }
            }
            BadcatPpRuleType.RE -> when (val result = BadcatPpRuleEvaluator.extractScalar(
                document,
                BadcatPpRule(ruleTypeValue = contentRule.ruleTypeValue, pageRule = expression),
                coroutineContext,
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> listOfNotNull(result.value?.trim()?.takeIf(String::isNotBlank)?.let { it to "" })
            }
            BadcatPpRuleType.UNRECOGNIZED -> return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Pagination uses an unknown Badcat PPRule type",
            )
        }
        val host = BadcatWapRuleCandidateAnalyzer.normalizedHost(document.url)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Pagination requires a safe HTTP(S) chapter URL")
        val seen = LinkedHashSet<String>()
        candidates.forEach { (href, label) ->
            coroutineContext?.ensureActive()
            if (Regex("下一章|下一回|下章|next chapter", RegexOption.IGNORE_CASE).containsMatchIn(label)) return@forEach
            val absolute = resolveSafeHttpUrl(document.url, href) ?: return@forEach
            if (BadcatWapRuleCandidateAnalyzer.normalizedHost(absolute) == host &&
                absolute != document.url && isLikelySameChapterPageUrl(document.url, absolute)
            ) seen += absolute
        }
        return EngineResult.Success(seen.toList())
    }

    private fun isLikelySameChapterPageUrl(currentUrl: String, nextUrl: String): Boolean = runCatching {
        val current = URI(currentUrl).normalize()
        val next = URI(nextUrl).normalize()
        val pageSuffix = Regex("""(?i)(?:[_-](?:page)?\d+)(?=\.[^/]+$|$)""")
        val samePathIdentity = current.path == next.path ||
            pageSuffix.replace(current.path.orEmpty(), "") == pageSuffix.replace(next.path.orEmpty(), "")
        if (!samePathIdentity) return false
        val paginationKeys = setOf("page", "p", "pageno", "pagenum", "pageindex", "chapterpage", "cp")
        fun queryParameters(uri: URI): Map<String, List<String>> =
            uri.rawQuery.orEmpty().takeIf(String::isNotBlank)?.split("&")
                ?.map { it.substringBefore("=").lowercase() to it.substringAfter("=", "") }
                ?.groupBy({ it.first }, { it.second })
                .orEmpty()
        val currentQuery = queryParameters(current)
        val nextQuery = queryParameters(next)
        val changedKeys = (currentQuery.keys + nextQuery.keys).filter { currentQuery[it] != nextQuery[it] }
        changedKeys.isEmpty() || (changedKeys.size == 1 && changedKeys.single() in paginationKeys)
    }.getOrDefault(false)

    fun parsePage(
        document: SourceDocument,
        config: BadcatPpConfigItem,
        fallbackBookName: String? = null,
        coroutineContext: CoroutineContext? = null,
        fallbackAuthor: String? = null,
    ): EngineResult<BadcatWapPageSnapshot> {
        coroutineContext?.ensureActive()
        val identity = when (val result = parseBookIdentity(document, config, fallbackBookName, coroutineContext, fallbackAuthor)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        coroutineContext?.ensureActive()
        val toc = parseNovelTocWithConservativeExpansion(document, config, coroutineContext)
        coroutineContext?.ensureActive()
        return when (toc) {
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

    private fun resolveSafeHttpUrl(baseUrl: String, href: String): String? = runCatching {
        val base = URI(baseUrl)
        if (base.scheme?.lowercase() !in setOf("http", "https") ||
            base.host.isNullOrBlank() || base.userInfo != null
        ) return null
        val reference = URI(href)
        val target = when {
            reference.isAbsolute -> reference
            href.startsWith("?") -> URI(base.toString().substringBefore("#").substringBefore("?") + href)
            href.startsWith("#") -> URI(base.toString().substringBefore("#") + href)
            else -> base.resolve(reference)
        }.normalize()
        val scheme = target.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (target.host.isNullOrBlank() || target.userInfo != null) return null
        target.toASCIIString()
    }.getOrNull()
}
