package app.badcat.engine

import java.net.URI
import kotlinx.coroutines.ensureActive
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import kotlin.coroutines.CoroutineContext

/** Conservative WAP DOM candidate discovery. Candidates remain inactive until multi-page verification. */
object BadcatWapRuleCandidateAnalyzer {
    const val MAX_DOCUMENT_CHARS = 4 * 1024 * 1024
    const val MAX_ELEMENTS = 50_000
    const val MAX_XPATH_CHARS = 16_384
    const val MAX_CANDIDATE_EVALUATIONS = 512
    const val MAX_TOC_CANDIDATE_EVALUATIONS = 256
    const val MIN_CONTENT_TEXT_CHARS = 160
    const val MIN_VERIFICATION_TEXT_CHARS = 120
    const val MAX_LINK_TEXT_RATIO = 0.35

    data class ContentCandidate(
        val rule: BadcatPpRule,
        val confidence: Double,
        val textLength: Int,
        val paragraphCount: Int,
        val linkTextRatio: Double,
        val xpath: String,
    )

    data class TocCandidate(
        val rule: BadcatPpRule,
        val confidence: Double,
        val chapterCount: Int,
        val xpath: String,
    )

    /**
     * Promote an unassociated page only when its URL carries an explicit chapter route signal.
     * Text length alone is insufficient because detail pages can contain long descriptions.
     */
    fun isExplicitChapterUrl(value: String): Boolean {
        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        if (normalizedHost(value) == null) return false
        val path = uri.path.orEmpty().lowercase()
        val segments = path.split('/').filter(String::isNotBlank)
        val hasNamedSegment = segments.any {
            it in setOf("chapter", "chapters", "read", "reader", "episode", "episodes", "content")
        }
        val hasPrefixedChapterFile = Regex(
            """(?:^|/)(?:chapter|chapters|ch|episode|ep)[-_]?\d+(?:\.[a-z0-9]+)?$""",
        ).containsMatchIn(path)
        val query = uri.rawQuery.orEmpty().lowercase()
        val hasChapterQuery = Regex(
            """(?:^|[&;])(?:chapterid|chapter_id|chapter|episodeid|episode_id|ep|cid)=([^&;]+)""",
        ).containsMatchIn(query)
        return hasNamedSegment || hasPrefixedChapterFile || hasChapterQuery
    }

    /** Discover same-host chapter links in a detail-page DOM; this candidate is not active yet. */
    fun discoverTocCandidates(
        document: SourceDocument,
        limit: Int = 5,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<TocCandidate>> {
        coroutineContext?.ensureActive()
        if (document.body.length > MAX_DOCUMENT_CHARS || limit !in 1..10) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "WAP TOC candidate analysis exceeds configured limits")
        }
        val base = runCatching { URI(document.url) }.getOrNull()
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WAP TOC candidate analysis requires a valid detail URL")
        val host = normalizedHost(document.url)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WAP TOC candidate analysis requires a safe HTTP(S) detail URL")
        return try {
            val parsed = Jsoup.parse(document.body, document.url)
            val elements = parsed.getAllElements()
            if (elements.size > MAX_ELEMENTS) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "WAP TOC DOM contains too many elements",
            )
            val candidates = ArrayList<TocCandidate>()
            var evaluatedContainers = 0
            for (container in elements) {
                coroutineContext?.ensureActive()
                if (container.normalName() !in TOC_CONTAINER_TAGS || isExcluded(container, allowChapterList = true)) continue
                evaluatedContainers++
                if (evaluatedContainers > MAX_TOC_CANDIDATE_EVALUATIONS) break
                val anchors = container.select("a[href]").filter { anchor ->
                    val title = anchor.text().trim()
                    if (title.length !in 2..100) return@filter false
                    val target = runCatching { base.resolve(URI(anchor.attr("href"))).normalize() }.getOrNull()
                        ?: return@filter false
                    target.scheme?.lowercase() in setOf("http", "https") &&
                        target.userInfo == null &&
                        normalizedHost(target.toASCIIString()) == host &&
                        target.toASCIIString() != base.normalize().toASCIIString() &&
                        !(target.path == base.path && target.query == base.query && target.fragment != null)
                }
                val unique = anchors.distinctBy { it.attr("href") }
                if (unique.isEmpty() || unique.size > 20_000) continue
                // A one- or two-chapter work may expose only a single explicit reading entry.
                // Keep this narrow: generic one-link cards must not become a learned TOC.
                if (unique.size < 3 && unique.any { anchor ->
                    val title = anchor.text().trim()
                    val target = runCatching { base.resolve(URI(anchor.attr("href"))).normalize().toASCIIString() }.getOrNull()
                    target == null || !isExplicitChapterEntry(title, target)
                }) continue
                val containerPath = absoluteXPath(container) ?: continue
                val xpath = "$containerPath//a[@href]"
                val selected = when (val result = XPathRuleEvaluator.evaluateNodes(document, xpath, coroutineContext)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value
                }
                val selectedCount = selected.count { node ->
                    if (!node.isElement || node.asElement().normalName() != "a") return@count false
                    val anchor = node.asElement()
                    val title = anchor.text().trim()
                    val target = runCatching { base.resolve(URI(anchor.attr("href"))).normalize() }.getOrNull()
                    title.length in 2..100 && target != null &&
                        target.scheme?.lowercase() in setOf("http", "https") &&
                        target.userInfo == null &&
                        normalizedHost(target.toASCIIString()) == host
                }
                if (selectedCount != unique.size) continue
                val confidence = (0.55 + unique.size.coerceAtMost(20) / 100.0 + 0.20)
                    .coerceAtMost(0.95)
                candidates += TocCandidate(
                    rule = BadcatPpRule(ruleTypeValue = BadcatPpRuleType.XPATH.wireValue, pageRule = xpath),
                    confidence = confidence,
                    chapterCount = unique.size,
                    xpath = xpath,
                )
            }
            val ranked = candidates.distinctBy { it.xpath }.sortedByDescending { it.confidence }.take(limit)
            if (ranked.isEmpty()) EngineResult.Failure(
                EngineErrorCode.NOT_FOUND, "No stable same-host chapter-link container was found",
            ) else EngineResult.Success(ranked)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "WAP TOC candidate analysis failed", error)
        }
    }

    /** A TOC XPath must select its observed safe chapter links on two distinct detail pages. */
    fun verifyTocCandidate(
        candidate: TocCandidate,
        samples: List<SourceDocument>,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<Boolean> {
        coroutineContext?.ensureActive()
        if (samples.size < 2 || samples.map { it.url }.distinct().size < 2) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE, "A generated WAP TOC rule requires two distinct detail-page samples",
        )
        val hosts = samples.map { normalizedHost(it.url) ?: return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE, "WAP TOC verification requires safe HTTP(S) samples",
        ) }.distinct()
        if (hosts.size != 1) return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE, "WAP TOC verification samples must share one exact Host",
        )
        for (sample in samples) {
            coroutineContext?.ensureActive()
            if (sample.body.length > MAX_DOCUMENT_CHARS) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "WAP TOC verification sample exceeds the configured document size limit",
            )
            val base = URI(sample.url)
            val selected = when (val result = XPathRuleEvaluator.evaluateNodes(sample, candidate.xpath, coroutineContext)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            val valid = selected.filter { node ->
                if (!node.isElement || node.asElement().normalName() != "a") return@filter false
                val anchor = node.asElement()
                val target = runCatching { base.resolve(URI(anchor.attr("href"))).normalize() }.getOrNull()
                anchor.text().trim().length in 2..100 && target != null &&
                    target.scheme?.lowercase() in setOf("http", "https") &&
                    target.userInfo == null &&
                    target.toASCIIString() != base.normalize().toASCIIString() &&
                    !(target.path == base.path && target.query == base.query && target.fragment != null) &&
                    normalizedHost(target.toASCIIString()) == hosts.single()
            }.distinctBy { it.asElement().attr("href") }
            val requiredCount = candidate.chapterCount.coerceAtMost(3)
            if (valid.size < requiredCount) return EngineResult.Success(false)
            if (candidate.chapterCount < 3 && valid.any { anchor ->
                val target = runCatching { base.resolve(URI(anchor.attr("href"))).normalize().toASCIIString() }.getOrNull()
                target == null || !isExplicitChapterEntry(anchor.text().trim(), target)
            }) return EngineResult.Success(false)
        }
        coroutineContext?.ensureActive()
        return EngineResult.Success(true)
    }

    enum class IdentityField { BOOK_NAME, AUTHOR }

    data class IdentityCandidate(
        val field: IdentityField,
        val rule: BadcatPpRule,
        val confidence: Double,
        val value: String,
        val xpath: String,
    )

    /** Discover conservative book-name/author scalar selectors from a detail DOM. */
    fun discoverIdentityCandidates(
        document: SourceDocument,
        field: IdentityField,
        limit: Int = 5,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<IdentityCandidate>> {
        coroutineContext?.ensureActive()
        if (document.body.length > MAX_DOCUMENT_CHARS || limit !in 1..10) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE, "WAP identity candidate analysis exceeds configured limits",
        )
        if (normalizedHost(document.url) == null) return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE, "WAP identity analysis requires a safe HTTP(S) detail URL",
        )
        return try {
            val parsed = Jsoup.parse(document.body, document.url)
            val elements = parsed.getAllElements()
            if (elements.size > MAX_ELEMENTS) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "WAP identity DOM contains too many elements",
            )
            val candidates = ArrayList<IdentityCandidate>()
            var evaluated = 0
            for (element in elements) {
                coroutineContext?.ensureActive()
                if (element.normalName() !in setOf("h1", "h2", "title", "meta", "span", "div", "a", "strong", "p")) continue
                if (isExcluded(element)) continue
                val marker = listOf(element.id(), element.className(), element.attr("itemprop"),
                    element.attr("property"), element.attr("name")).joinToString(" ").lowercase()
                val semantic = when (field) {
                    IdentityField.BOOK_NAME -> element.normalName() == "h1" ||
                        (element.normalName() == "meta" && element.attr("property").equals("og:title", true)) ||
                        marker.contains("book-title") || marker.contains("novel-title") || marker.contains("bookname")
                    IdentityField.AUTHOR -> (element.normalName() == "meta" &&
                        (element.attr("name").equals("author", true) || element.attr("property").equals("book:author", true))) ||
                        marker.contains("author") || marker.contains("writer")
                }
                if (!semantic) continue
                evaluated++
                if (evaluated > 128) break
                val value = if (element.normalName() == "meta") element.attr("content").trim() else element.text().trim()
                val minLength = if (field == IdentityField.BOOK_NAME) 2 else 1
                val maxLength = if (field == IdentityField.BOOK_NAME) 120 else 80
                if (value.length !in minLength..maxLength || value.any { it == '\n' || it == '\r' }) continue
                if (value.lowercase() in setOf("首页", "目录", "最新章节", "作者", "未知", "佚名", "none", "null")) continue
                val xpath = absoluteXPath(element) ?: continue
                val rule = BadcatPpRule(ruleTypeValue = BadcatPpRuleType.XPATH.wireValue, pageRule = xpath)
                val extracted = BadcatPpRuleEvaluator.extractScalar(document, rule, coroutineContext)
                if (extracted !is EngineResult.Success || extracted.value?.trim() != value) continue
                val confidence = when {
                    element.normalName() == "meta" && (element.attr("property") == "og:title" || element.attr("name") == "author") -> 0.98
                    element.normalName() == "h1" && field == IdentityField.BOOK_NAME -> 0.95
                    marker.contains("book-title") || marker.contains("author") -> 0.90
                    else -> 0.75
                }
                candidates += IdentityCandidate(field, rule, confidence, value, xpath)
            }
            val ranked = candidates.distinctBy { it.xpath }.sortedByDescending { it.confidence }.take(limit)
            if (ranked.isEmpty()) EngineResult.Failure(
                EngineErrorCode.NOT_FOUND, "No semantic WAP ${field.name.lowercase()} selector was found",
            ) else EngineResult.Success(ranked)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "WAP identity candidate analysis failed", error)
        }
    }

    /** Reject generic page labels and malformed scalars before a learned identity rule can override bridge metadata. */
    fun isPlausibleIdentityValue(field: IdentityField, rawValue: String?): Boolean {
        val value = rawValue?.trim() ?: return false
        val minLength = if (field == IdentityField.BOOK_NAME) 2 else 1
        val maxLength = if (field == IdentityField.BOOK_NAME) 120 else 80
        if (value.length !in minLength..maxLength || value.any { it.isISOControl() }) return false
        val normalized = value.lowercase().trimEnd(':', '：').trim()
        if (normalized in setOf(
                "首页", "目录", "最新章节", "作者", "未知", "佚名", "排行榜",
                "搜索", "登录", "注册", "书架", "全部分类", "热门小说",
                "none", "null", "undefined",
            )
        ) return false
        return true
    }

    /** Identity XPath must produce a plausible scalar on two distinct detail pages of one Host. */
    fun verifyIdentityCandidate(
        candidate: IdentityCandidate,
        samples: List<SourceDocument>,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<Boolean> {
        coroutineContext?.ensureActive()
        if (samples.size < 2 || samples.map { it.url }.distinct().size < 2) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE, "A generated WAP identity rule requires two distinct detail-page samples",
        )
        val hosts = samples.map { normalizedHost(it.url) ?: return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE, "WAP identity verification requires safe HTTP(S) samples",
        ) }.distinct()
        if (hosts.size != 1) return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE, "WAP identity samples must share one exact Host",
        )
        for (sample in samples) {
            coroutineContext?.ensureActive()
            if (sample.body.length > MAX_DOCUMENT_CHARS) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "WAP identity sample exceeds the configured document size limit",
            )
            val value = when (val result = BadcatPpRuleEvaluator.extractScalar(sample, candidate.rule, coroutineContext)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value?.trim()
            }
            if (!isPlausibleIdentityValue(candidate.field, value)) return EngineResult.Success(false)
        }
        coroutineContext?.ensureActive()
        return EngineResult.Success(true)
    }

    fun discoverContentCandidates(
        document: SourceDocument,
        limit: Int = 5,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<ContentCandidate>> {
        coroutineContext?.ensureActive()
        if (document.body.length > MAX_DOCUMENT_CHARS || limit !in 1..10) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "WAP DOM candidate analysis exceeds configured limits")
        }
        if (normalizedHost(document.url) == null) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WAP DOM candidate analysis requires a safe HTTP(S) page URL")
        }
        return try {
            val parsed = Jsoup.parse(document.body, document.url)
            coroutineContext?.ensureActive()
            val elements = parsed.getAllElements()
            if (elements.size > MAX_ELEMENTS) {
                return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "WAP DOM contains too many elements for candidate analysis")
            }
            val candidates = ArrayList<ContentCandidate>()
            var evaluatedElements = 0
            for (element in elements) {
                coroutineContext?.ensureActive()
                if (element.normalName() !in CONTENT_TAGS || isExcluded(element)) continue
                evaluatedElements++
                if (evaluatedElements > MAX_CANDIDATE_EVALUATIONS) break
                val text = element.text().trim()
                if (text.length < MIN_CONTENT_TEXT_CHARS) continue
                val paragraphs = element.select("p").size
                val linkChars = element.select("a").sumOf { it.text().length }
                val linkRatio = (linkChars.toDouble() / text.length).coerceIn(0.0, 1.0)
                if (linkRatio > MAX_LINK_TEXT_RATIO) continue
                val xpath = absoluteXPath(element) ?: continue
                val selected = when (val result = XPathRuleEvaluator.evaluateNodes(document, xpath, coroutineContext)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value
                }
                if (selected.size != 1 || !selected.single().isElement) continue
                if (selected.single().asElement().text().trim().length < MIN_CONTENT_TEXT_CHARS) continue
                candidates += ContentCandidate(
                    rule = BadcatPpRule(ruleTypeValue = BadcatPpRuleType.XPATH.wireValue, pageRule = xpath),
                    confidence = score(element, text.length, paragraphs, linkRatio),
                    textLength = text.length,
                    paragraphCount = paragraphs,
                    linkTextRatio = linkRatio,
                    xpath = xpath,
                )
            }
            coroutineContext?.ensureActive()
            val ranked = candidates.distinctBy { it.xpath }.sortedByDescending { it.confidence }.take(limit)
            if (ranked.isEmpty()) EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "No sufficiently strong novel content container candidate was found",
            ) else EngineResult.Success(ranked)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "WAP DOM content candidate analysis failed", error)
        }
    }

    /** Verify one XPath on at least two distinct pages from one exact safe host. */
    fun verifyContentCandidate(
        candidate: ContentCandidate,
        samples: List<SourceDocument>,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<Boolean> {
        coroutineContext?.ensureActive()
        if (samples.size < 2 || samples.map { it.url }.distinct().size < 2) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "A generated WAP content rule requires at least two page samples",
        )
        val hosts = samples.map { normalizedHost(it.url) ?: return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE,
            "WAP content rule verification requires safe HTTP(S) sample URLs",
        ) }.distinct()
        if (hosts.size != 1) return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE,
            "WAP content rule verification samples must share one exact host",
        )
        for (sample in samples) {
            coroutineContext?.ensureActive()
            if (sample.body.length > MAX_DOCUMENT_CHARS) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "WAP verification sample exceeds the configured document size limit",
            )
            val selected = when (val result = XPathRuleEvaluator.evaluateNodes(sample, candidate.xpath, coroutineContext)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            if (selected.size != 1 || !selected.single().isElement) return EngineResult.Success(false)
            val element = selected.single().asElement()
            val textLength = element.text().trim().length
            if (textLength < MIN_VERIFICATION_TEXT_CHARS) return EngineResult.Success(false)
            val linkChars = element.select("a").sumOf { it.text().length }
            if (linkChars.toDouble() / textLength > MAX_LINK_TEXT_RATIO || isExcluded(element)) {
                return EngineResult.Success(false)
            }
        }
        coroutineContext?.ensureActive()
        return EngineResult.Success(true)
    }

    /**
     * Small works sometimes expose only one "Start reading" entry instead of a chapter list.
     * Require an explicit chapter/read signal for those short lists to avoid learning generic
     * navigation links as a table of contents.
     */
    private fun isExplicitChapterEntry(title: String, targetUrl: String): Boolean {
        val normalizedTitle = title.lowercase()
        val targetUri = runCatching { URI(targetUrl) }.getOrNull()
        val path = targetUri?.path.orEmpty().lowercase()
        val query = targetUri?.rawQuery.orEmpty().lowercase()
        val hasChapterQuery = Regex("""(?:^|[&;])(?:chapterid|chapter_id|chapter|episodeid|episode_id|ep)=([^&;]+)""")
            .containsMatchIn(query)
        val numberedEnglish = Regex("""(?:^|\b)(?:chapter|ch\.?|episode|ep\.?|part)\s*[-:#]?\s*\d+(?:\b|$)""")
            .containsMatchIn(normalizedTitle)
        val numberedChinese = Regex("""第\s*[0-9一二三四五六七八九十百千零〇两]+\s*章""")
            .containsMatchIn(title)
        val readLabel = listOf(
            "start reading", "read chapter", "read now", "read online",
            "开始阅读", "点击阅读", "立即阅读", "阅读本章",
        ).any(normalizedTitle::contains)
        val chapterPath = listOf("/read/", "/reader/", "/chapter/", "/chapters/", "/novel/chapter/")
            .any(path::contains)
        return numberedEnglish || numberedChinese || readLabel || chapterPath || hasChapterQuery
    }

    private fun score(element: Element, textLength: Int, paragraphs: Int, linkRatio: Double): Double {
        val lengthScore = (textLength.toDouble() / 2_000.0).coerceAtMost(1.0) * 0.45
        val paragraphScore = (paragraphs.toDouble() / 12.0).coerceAtMost(1.0) * 0.25
        val linkScore = (1.0 - linkRatio / MAX_LINK_TEXT_RATIO).coerceIn(0.0, 1.0) * 0.20
        val semanticScore = when (element.normalName()) {
            "article" -> 0.12
            "main" -> 0.10
            "section" -> 0.06
            else -> 0.05
        }
        return (lengthScore + paragraphScore + linkScore + semanticScore).coerceIn(0.0, 1.0)
    }

    private fun isExcluded(element: Element, allowChapterList: Boolean = false): Boolean {
        var current: Element? = element
        while (current != null) {
            if (current.normalName() in EXCLUDED_TAGS) return true
            val marker = listOf(current.id(), current.className(), current.attr("role")).joinToString(" ").lowercase()
            if (EXCLUDED_MARKERS.any { marker.contains(it) && !(allowChapterList && it == "chapter-list") }) return true
            current = current.parent()
        }
        return false
    }

    private fun absoluteXPath(element: Element): String? {
        // jsoup Element.parents() is closest-ancestor first; reverse it to build root-to-leaf XPath.
        val path = element.parents().asReversed().filter { it.normalName().isNotBlank() } + element
        if (path.isEmpty() || path.first().normalName() != "html") return null
        val segments = ArrayList<String>(path.size)
        for (node in path) {
            if (node.normalName() == "html") {
                segments += "/html[1]"
            } else {
                val parent = node.parent() ?: return null
                val siblings = parent.children().filter { it.normalName() == node.normalName() }
                val index = siblings.indexOf(node) + 1
                if (index <= 0) return null
                segments += "/${node.normalName()}[$index]"
            }
        }
        return segments.joinToString("").takeIf { it.isNotBlank() && it.length <= MAX_XPATH_CHARS }
    }

    fun normalizedHost(value: String): String? = runCatching {
        if (value.length > 16 * 1024) return null
        val uri = URI(value)
        if (uri.scheme?.lowercase() !in setOf("http", "https") || uri.rawUserInfo != null) return null
        val authority = uri.rawAuthority ?: return null
        if (authority.isBlank() || authority.contains('@')) return null
        val rawHost = when {
            authority.startsWith("[") -> {
                val closing = authority.indexOf(']')
                if (closing <= 1) return null
                val suffix = authority.substring(closing + 1)
                if (suffix.isNotEmpty()) {
                    if (!suffix.startsWith(":")) return null
                    val port = suffix.drop(1).toIntOrNull() ?: return null
                    if (port !in 1..65535) return null
                }
                authority.substring(1, closing).lowercase()
            }
            authority.count { it == ':' } > 1 -> return null
            authority.contains(':') -> {
                val parts = authority.split(':', limit = 2)
                if (parts[1].isEmpty()) return null
                val port = parts[1].toIntOrNull() ?: return null
                if (port !in 1..65535) return null
                parts[0]
            }
            else -> authority
        }
        val host = if (rawHost.endsWith('.')) rawHost.dropLast(1) else rawHost
        if (host.isBlank() || host.endsWith('.') || host.contains('%')) return null
        if (host.contains(':')) return host
        java.net.IDN.toASCII(host, java.net.IDN.USE_STD3_ASCII_RULES)
            .lowercase()
            .takeIf { it.isNotBlank() && it.length <= 253 }
    }.getOrNull()

    private val CONTENT_TAGS = setOf("article", "main", "section", "div")
    private val TOC_CONTAINER_TAGS = setOf("ul", "ol", "div", "section", "dl", "table")
    private val EXCLUDED_TAGS = setOf("header", "footer", "nav", "aside", "form", "script", "style", "noscript")
    private val EXCLUDED_MARKERS = listOf(
        "nav", "menu", "header", "footer", "sidebar", "recommend", "related",
        "comment", "advert", "ads", "toolbar", "pagination", "chapter-list",
    )
}
