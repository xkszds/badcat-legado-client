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
    const val MAX_STANDALONE_LINKS = 2_000
    const val MIN_CONTENT_TEXT_CHARS = 160
    const val MIN_VERIFICATION_TEXT_CHARS = MIN_CONTENT_TEXT_CHARS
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
            it in setOf("chapter", "chapters", "read", "reader", "episode", "episodes")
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

    /** Recognize observed non-standard standalone chapter layouts only after inspecting the opened DOM. */
    fun isStandaloneChapterDocument(document: SourceDocument, coroutineContext: CoroutineContext? = null): Boolean {
        coroutineContext?.ensureActive()
        if (document.body.length > MAX_DOCUMENT_CHARS) return false
        val host = normalizedHost(document.url) ?: return false
        val base = runCatching { URI(document.url) }.getOrNull() ?: return false
        return try {
            val parsed = Jsoup.parse(document.body, document.url)
            if (parsed.getAllElements().size > MAX_ELEMENTS) return false
            val anchors = parsed.select("a[href]")
            if (anchors.size > MAX_STANDALONE_LINKS) return false
            val segments = base.path.orEmpty().split('/').filter(String::isNotBlank)
            // Zhulang mobile pages expose the numbered chapter title in <title>;
            // their visible H2 is only the work title / sort control. Keep this
            // fallback behind the strict numeric book/chapter route and nav checks.
            val numericBookChapterRoute = segments.size == 2 &&
                segments[0].matches(Regex("""\d{4,12}""")) &&
                segments[1].matches(Regex("""\d{1,12}\.html"""))
            val pageTitle = parsed.title().trim()
            // Tingyu uses /info/{bookId}/{chapterIndex}.html for standalone
            // chapter pages. The numeric route alone is insufficient: the visible
            // heading and same-book chapter navigation below must also agree.
            val tingyuNumericChapterRoute = segments.size == 3 &&
                segments[0].equals("info", ignoreCase = true) &&
                segments[1].matches(Regex("""\d{1,12}""")) &&
                segments[2].matches(Regex("""\d{1,12}\.html"""))
            // 猫扑中文 opaque chapter IDs require a numbered heading and same-work navigation.
            val opaqueSlugChapterRoute = segments.size == 2 &&
                segments[0].matches(Regex("""[a-z0-9-]{2,120}""", RegexOption.IGNORE_CASE)) &&
                segments[1].matches(Regex("""[a-z0-9]{6,24}\.html""", RegexOption.IGNORE_CASE))
            val visibleHeading = parsed.selectFirst("h1")?.text()?.trim()?.takeIf { it.length in 3..180 }
            val numberedChineseChapter = Regex("""第[0-9零〇一二两三四五六七八九十百千万]+章""")
            val heading = when {
                tingyuNumericChapterRoute ->
                    visibleHeading?.takeIf { numberedChineseChapter.containsMatchIn(it) }
                        ?: pageTitle.takeIf { numberedChineseChapter.containsMatchIn(it) }
                opaqueSlugChapterRoute ->
                    visibleHeading?.takeIf { numberedChineseChapter.containsMatchIn(it) }
                        ?: pageTitle.takeIf { numberedChineseChapter.containsMatchIn(it) }
                numericBookChapterRoute ->
                    visibleHeading?.takeIf {
                        Regex("""^第[0-9零一二三四五六七八九十百千万]+[章节回卷].{0,160}$""").containsMatchIn(it)
                    } ?: pageTitle.takeIf {
                        Regex("""^第[0-9零一二三四五六七八九十百千万]+[章节回卷].{0,160}$""").containsMatchIn(it)
                    }
                else -> visibleHeading ?: pageTitle.takeIf { it.length in 3..180 }
            } ?: return false
            val content = discoverContentCandidates(document, 1, coroutineContext)
            if (content !is EngineResult.Success || content.value.isEmpty()) return false
            val novelSlugRoute = segments.size == 2 &&
                segments.all { it.length in 2..120 && it.matches(Regex("[a-z0-9-]+", RegexOption.IGNORE_CASE)) }
            val bookBreadcrumb = if (novelSlugRoute) anchors.firstOrNull { anchor ->
                val target = safeTocTarget(base, anchor.attr("href"), host) ?: return@firstOrNull false
                val targetUri = runCatching { URI(target) }.getOrNull() ?: return@firstOrNull false
                val targetSegments = targetUri.path.orEmpty().split('/').filter(String::isNotBlank)
                val breadcrumb = anchor.parents().any { parent ->
                    val marker = (parent.id() + " " + parent.className() + " " + parent.attr("aria-label")).lowercase()
                    parent.normalName() == "nav" || marker.contains("breadcrumb")
                }
                breadcrumb && targetSegments.size == 2 && targetSegments[0].equals("novel", true) &&
                    targetSegments[1].equals(segments[0], true) && anchor.text().trim().length in 3..180
            } else null
            val month = segments.getOrNull(1)?.toIntOrNull()
            val day = segments.getOrNull(2)?.toIntOrNull()
            val datePath = segments.size == 4 && segments[0].matches(Regex("\\d{4}")) &&
                month != null && month in 1..12 && day != null && day in 1..31
            val numberedChapterTitle = Regex("""(?:^|[\s;:–—-])\d{1,3}\.\d{1,3}$""").containsMatchIn(heading)
            val currentSeriesSlug = segments.lastOrNull().orEmpty().lowercase()
                .replace(Regex("""-\d{1,3}-\d{1,3}$"""), "")
                .replace(Regex("""-\d{1,3}$"""), "")
            val headingPrefix = Regex("""^(.*?)\s*[–—-]\s*\d{1,3}\.\d{1,3}$""")
                .find(heading)?.groupValues?.getOrNull(1)?.lowercase()
                ?.replace(Regex("[^a-z0-9]+"), "-")?.trim('-')
            val titleMatchesSeries = headingPrefix?.let { prefix ->
                currentSeriesSlug.replace("-", "").contains(prefix.replace("-", "").take(8))
            } == true
            val nextChapterLink = datePath && numberedChapterTitle && titleMatchesSeries &&
                currentSeriesSlug.length >= 4 && anchors.any { anchor ->
                    val label = anchor.text().trim().lowercase()
                    if (!(label == "next" || label.contains("next chapter") || label.contains("下一章"))) {
                        return@any false
                    }
                    val target = safeTocTarget(base, anchor.attr("href"), host) ?: return@any false
                    val targetSlug = runCatching { URI(target).path.orEmpty().split('/').filter(String::isNotBlank).lastOrNull().orEmpty().lowercase() }.getOrDefault("")
                    val targetSeries = targetSlug.replace(Regex("""-\d{1,3}-\d{1,3}$"""), "")
                        .replace(Regex("""-\d{1,3}$"""), "")
                    targetSeries == currentSeriesSlug
                }
            // Zhulang-style mobile routes use /{bookId}/{chapterId}.html. Require
            // a numbered Chinese chapter heading and both previous/next links to
            // same-book chapter documents; a numeric URL or long body alone is not enough.
            val numberedChineseChapterTitle = Regex(
                """^第[0-9零一二三四五六七八九十百千万]+[章节回卷].{0,160}$""",
            ).containsMatchIn(heading)
            fun isSameBookChapterLink(anchor: org.jsoup.nodes.Element): Boolean {
                val target = safeTocTarget(base, anchor.attr("href"), host) ?: return false
                if (target == document.url) return false
                val targetSegments = runCatching {
                    URI(target).path.orEmpty().split('/').filter(String::isNotBlank)
                }.getOrNull() ?: return false
                return targetSegments.size == 2 &&
                    targetSegments[0] == segments[0] &&
                    targetSegments[1].matches(Regex("""\d{1,12}\.html"""))
            }
            val hasPreviousChapterLink = anchors.any { anchor ->
                anchor.text().trim().contains("上一章") && isSameBookChapterLink(anchor)
            }
            val hasNextChapterLink = anchors.any { anchor ->
                anchor.text().trim().contains("下一章") && isSameBookChapterLink(anchor)
            }
            val numericBookChapter = numericBookChapterRoute && numberedChineseChapterTitle &&
                hasPreviousChapterLink && hasNextChapterLink
            // Current KnowPaths reader pages use /works/{workSlug}/chapters/{chapterSlug}/.
            // Their h1 is the work name; a numbered h2/h3 and same-work next link distinguish chapters.
            val knowPathsChapterRoute = segments.size == 4 &&
                segments[0].equals("works", ignoreCase = true) &&
                segments[1].length in 2..160 &&
                segments[2].equals("chapters", ignoreCase = true) &&
                segments[3].length in 2..200
            val knowPathsChapterHeading = parsed.select("h2, h3").any { element ->
                Regex("""^第[0-9零〇一二两三四五六七八九十百千万]+章(?:[\s　].*)?$""")
                    .containsMatchIn(element.text().trim())
            }
            val knowPathsNextChapter = anchors.any { anchor ->
                if (!anchor.text().contains("下一章")) return@any false
                val target = safeTocTarget(base, anchor.attr("href"), host) ?: return@any false
                val targetSegments = runCatching {
                    URI(target).path.orEmpty().split('/').filter(String::isNotBlank)
                }.getOrNull() ?: return@any false
                targetSegments.size == 4 &&
                    targetSegments[0].equals("works", ignoreCase = true) &&
                    targetSegments[1] == segments[1] &&
                    targetSegments[2].equals("chapters", ignoreCase = true) &&
                    targetSegments[3] != segments[3]
            }
            val knowPathsChapter = knowPathsChapterRoute && knowPathsChapterHeading && knowPathsNextChapter
            fun isTingyuSameBookChapterLink(anchor: org.jsoup.nodes.Element): Boolean {
                val target = safeTocTarget(base, anchor.attr("href"), host) ?: return false
                val targetSegments = runCatching {
                    URI(target).path.orEmpty().split('/').filter(String::isNotBlank)
                }.getOrNull() ?: return false
                return targetSegments.size == 3 &&
                    targetSegments[0].equals("info", ignoreCase = true) &&
                    targetSegments[1] == segments[1] &&
                    targetSegments[2].matches(Regex("""\d{1,12}\.html"""))
            }
            val tingyuNumberedChapter = tingyuNumericChapterRoute &&
                Regex("""第[0-9零〇一二两三四五六七八九十百千万]+章""").containsMatchIn(heading)
            val tingyuChapter = tingyuNumberedChapter &&
                anchors.any { it.text().trim().contains("上一章") && isTingyuSameBookChapterLink(it) } &&
                anchors.any { it.text().trim().contains("下一章") && isTingyuSameBookChapterLink(it) }
            fun isSameOpaqueSlugChapterLink(anchor: org.jsoup.nodes.Element): Boolean {
                val target = safeTocTarget(base, anchor.attr("href"), host) ?: return false
                if (target == document.url) return false
                val targetSegments = runCatching {
                    URI(target).path.orEmpty().split('/').filter(String::isNotBlank)
                }.getOrNull() ?: return false
                return targetSegments.size == 2 &&
                    targetSegments[0].equals(segments[0], ignoreCase = true) &&
                    targetSegments[1].matches(Regex("""[a-z0-9]{6,24}\.html""", RegexOption.IGNORE_CASE))
            }
            val opaqueSlugChapter = opaqueSlugChapterRoute &&
                numberedChineseChapter.containsMatchIn(heading) &&
                anchors.any { it.text().trim().contains("上一章") && isSameOpaqueSlugChapterLink(it) } &&
                anchors.any { it.text().trim().contains("下一章") && isSameOpaqueSlugChapterLink(it) }
            (novelSlugRoute && bookBreadcrumb != null) || nextChapterLink || numericBookChapter || knowPathsChapter || tingyuChapter || opaqueSlugChapter
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
    }

    /** Infer a book label from a supported chapter breadcrumb or title prefix. */
    fun inferStandaloneBookName(document: SourceDocument): String? {
        if (document.body.length > MAX_DOCUMENT_CHARS) return null
        val base = runCatching { URI(document.url) }.getOrNull() ?: return null
        val host = normalizedHost(document.url) ?: return null
        val segments = base.path.orEmpty().split('/').filter(String::isNotBlank)
        val parsed = runCatching { Jsoup.parse(document.body, document.url) }.getOrNull() ?: return null
        if (parsed.getAllElements().size > MAX_ELEMENTS) return null
        if (segments.size == 4 && segments[0].equals("works", true) &&
            segments[2].equals("chapters", true)
        ) {
            return parsed.selectFirst("h1")?.text()?.trim()?.takeIf { it.length in 2..180 }
        }
        if (segments.size == 3 && segments[0].equals("info", true) &&
            segments[1].matches(Regex("""\d{1,12}""")) &&
            segments[2].matches(Regex("""\d{1,12}\.html"""))
        ) {
            val chapterMarker = Regex("""第[0-9零〇一二三四五六七八九十百千万]+章""")
            val title = listOf(
                parsed.selectFirst("h1")?.text()?.trim().orEmpty(),
                parsed.title().trim(),
            ).firstOrNull { chapterMarker.containsMatchIn(it) } ?: return null
            val marker = chapterMarker.find(title) ?: return null
            return title.substring(0, marker.range.first).trim().trimEnd('_', '-', '|')
                .takeIf { it.length in 2..180 }
        }
        if (segments.size == 2 &&
            segments[0].matches(Regex("""[a-z0-9-]{2,120}""", RegexOption.IGNORE_CASE)) &&
            segments[1].matches(Regex("""[a-z0-9]{6,24}\.html""", RegexOption.IGNORE_CASE))
        ) {
            return parsed.select("a[href]").firstNotNullOfOrNull { anchor ->
                val target = safeTocTarget(base, anchor.attr("href"), host) ?: return@firstNotNullOfOrNull null
                val targetSegments = runCatching {
                    URI(target).path.orEmpty().split('/').filter(String::isNotBlank)
                }.getOrNull() ?: return@firstNotNullOfOrNull null
                anchor.text().trim().takeIf {
                    targetSegments.size == 1 && targetSegments[0].equals(segments[0], ignoreCase = true) &&
                        it.length in 2..180
                }
            }
        }
        if (segments.size != 2) return null
        return parsed.select("a[href]").firstNotNullOfOrNull { anchor ->
            val target = safeTocTarget(base, anchor.attr("href"), host) ?: return@firstNotNullOfOrNull null
            val targetUri = runCatching { URI(target) }.getOrNull() ?: return@firstNotNullOfOrNull null
            val targetSegments = targetUri.path.orEmpty().split('/').filter(String::isNotBlank)
            val breadcrumb = anchor.parents().any { parent ->
                val marker = (parent.id() + " " + parent.className() + " " + parent.attr("aria-label")).lowercase()
                parent.normalName() == "nav" || marker.contains("breadcrumb")
            }
            anchor.text().trim().takeIf {
                breadcrumb && targetSegments.size == 2 && targetSegments[0].equals("novel", true) &&
                    targetSegments[1].equals(segments[0], true) && it.length in 3..180
            }
        }
    }

    /** Isolate generated content rules by the work/series slug encoded in supported chapter routes. */
    fun contentRuleStorageKey(value: String): String? {
        val host = normalizedHost(value) ?: return null
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        val parts = uri.path.orEmpty().split('/').filter(String::isNotBlank)
        if (parts.size == 4 && parts[0].equals("works", ignoreCase = true) &&
            parts[2].equals("chapters", ignoreCase = true) &&
            parts[1].length in 2..160 && parts[3].length in 2..200
        ) return host + "#content-work:" + parts[1].lowercase()
        // Tingyu detail and chapter routes share /info/{bookId}/; isolate rules
        // by the numeric work ID rather than the generic "info" path segment.
        if (parts.size in 2..3 && parts[0].equals("info", ignoreCase = true) &&
            parts[1].matches(Regex("""\d{1,12}"""))
        ) return host + "#content-work:" + parts[1]
        // /novel/chapter is a shared query-parameter chapter endpoint, not a
        // NovelStella-style /novel/{workSlug} route. Keep its generated rule
        // scoped to the host instead of treating "chapter" as a work slug.
        if (parts.size == 2 && parts[0].equals("novel", ignoreCase = true) &&
            parts[1].equals("chapter", ignoreCase = true)
        ) return host
        // Opaque chapter IDs are scoped to their work slug, not the whole Host.
        if (parts.size == 2 &&
            parts[0].matches(Regex("""[a-z0-9-]{2,120}""", RegexOption.IGNORE_CASE)) &&
            parts[1].matches(Regex("""[a-z0-9]{6,24}\.html""", RegexOption.IGNORE_CASE))
        ) return "$host#content-work:${parts[0].lowercase()}"
        if (parts.size == 2 && parts.all { it.matches(Regex("[a-z0-9-]+", RegexOption.IGNORE_CASE)) })
            return "$host#content-work:${parts[0].lowercase()}"
        val dated = parts.size == 4 && parts[0].matches(Regex("\\d{4}")) &&
            parts[1].toIntOrNull() in 1..12 && parts[2].toIntOrNull() in 1..31
        if (dated) {
            val series = parts[3].lowercase().replace(Regex("-\\d{1,3}-\\d{1,3}$"), "")
                .replace(Regex("-\\d{1,3}$"), "")
            if (series.length >= 4) return "$host#content-series:$series"
        }
        return host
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
                    title.length in 2..100 && safeTocTarget(base, anchor.attr("href"), host) != null
                }
                // Match parseNovelToc: distinct chapter count is based on the resolved absolute URL,
                // not the source href spelling (relative and absolute forms may point to one chapter).
                val unique = anchors.distinctBy { anchor ->
                    safeTocTarget(base, anchor.attr("href"), host)
                }
                if (unique.isEmpty() || unique.size > 20_000) continue
                // A one- or two-chapter work may expose only a single explicit reading entry.
                // Keep this narrow: generic one-link cards must not become a learned TOC.
                if (unique.size < 3 && unique.any { anchor ->
                    val title = anchor.text().trim()
                    val target = safeTocTarget(base, anchor.attr("href"), host)
                    target == null || !isExplicitChapterEntry(title, target)
                }) continue
                val containerPath = absoluteXPath(container) ?: continue
                val xpath = "$containerPath//a[@href]"
                val selected = when (val result = XPathRuleEvaluator.evaluateNodes(document, xpath, coroutineContext)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value
                }
                val selectedCount = selected.mapNotNull { node ->
                    if (!node.isElement || node.asElement().normalName() != "a") return@mapNotNull null
                    val anchor = node.asElement()
                    if (anchor.text().trim().length !in 2..100) return@mapNotNull null
                    safeTocTarget(base, anchor.attr("href"), host)
                }.distinct().size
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
            val valid = selected.mapNotNull { node ->
                if (!node.isElement || node.asElement().normalName() != "a") return@mapNotNull null
                val anchor = node.asElement()
                if (anchor.text().trim().length !in 2..100) return@mapNotNull null
                safeTocTarget(base, anchor.attr("href"), hosts.single())?.let { target -> anchor to target }
            }.distinctBy { it.second }.map { it.first }
            val requiredCount = candidate.chapterCount.coerceAtMost(3)
            if (valid.size < requiredCount) return EngineResult.Success(false)
            if (candidate.chapterCount < 3 && valid.any { anchor ->
                val target = safeTocTarget(base, anchor.attr("href"), hosts.single())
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
                if (element.normalName() !in CONTENT_TAGS || isExcluded(element) || hasExcludedDescendant(element)) continue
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
        val standaloneFlags = samples.map { isStandaloneChapterDocument(it, coroutineContext) }
        if (standaloneFlags.any { it }) {
            if (standaloneFlags.any { !it }) return EngineResult.Success(false)
            val scopes = samples.map { contentRuleStorageKey(it.url) }
            if (scopes.any { it == null } || scopes.distinct().size != 1) return EngineResult.Success(false)
        }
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
            val paragraphs = element.select("p").size
            if (textLength < MIN_VERIFICATION_TEXT_CHARS ||
                (paragraphs < 2 && textLength < MIN_CONTENT_TEXT_CHARS * 2)) return EngineResult.Success(false)
            val linkChars = element.select("a").sumOf { it.text().length }
            if (linkChars.toDouble() / textLength > MAX_LINK_TEXT_RATIO || isExcluded(element) || hasExcludedDescendant(element)) {
                return EngineResult.Success(false)
            }
        }
        coroutineContext?.ensureActive()
        return EngineResult.Success(true)
    }

    /**
     * Re-check a persisted generated XPath against the live page before using it.
     * Two-page verification proves a rule on its samples; it does not prove that
     * later pages have not added paywall, synopsis, recommendation or other noise.
     */
    fun validateCurrentContentCandidate(
        document: SourceDocument,
        rule: BadcatPpRule,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<Boolean> {
        coroutineContext?.ensureActive()
        if (document.body.length > MAX_DOCUMENT_CHARS) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE, "WAP content candidate page exceeds the configured size limit",
        )
        if (normalizedHost(document.url) == null) return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE, "WAP content candidate requires a safe HTTP(S) page URL",
        )
        if (rule.ruleType != BadcatPpRuleType.XPATH || rule.pageRule.isBlank() || rule.pageRule.length > MAX_XPATH_CHARS) {
            return EngineResult.Success(false)
        }
        val selected = when (val result = XPathRuleEvaluator.evaluateNodes(document, rule.pageRule, coroutineContext)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (selected.size != 1 || !selected.single().isElement) return EngineResult.Success(false)
        val element = selected.single().asElement()
        val textLength = element.text().trim().length
        val paragraphs = element.select("p").size
        val linkChars = element.select("a").sumOf { it.text().length }
        val linkRatio = (linkChars.toDouble() / textLength.coerceAtLeast(1)).coerceIn(0.0, 1.0)
        coroutineContext?.ensureActive()
        return EngineResult.Success(
            element.normalName() in CONTENT_TAGS &&
                textLength >= MIN_VERIFICATION_TEXT_CHARS &&
                !(paragraphs < 2 && textLength < MIN_CONTENT_TEXT_CHARS * 2) &&
                linkRatio <= MAX_LINK_TEXT_RATIO &&
                !isExcluded(element) &&
                !hasExcludedDescendant(element),
        )
    }

    /**
     * Resolve and validate a candidate TOC href using the same URL identity that the
     * novel TransList adapter stores. The returned string is also the de-duplication key.
     */
    private fun safeTocTarget(base: URI, href: String, expectedHost: String): String? = runCatching {
        val target = base.resolve(URI(href)).normalize()
        val resolved = target.toASCIIString()
        if (target.scheme?.lowercase() !in setOf("http", "https") ||
            target.rawUserInfo != null ||
            normalizedHost(resolved) != expectedHost ||
            resolved == base.normalize().toASCIIString() ||
            (target.path == base.path && target.query == base.query && target.fragment != null)
        ) null else resolved
    }.getOrNull()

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

    /**
     * A broad reader wrapper must not be selected when it contains excluded content.
     * Otherwise its generated XPath would include recommendation, comment or ad text.
     */
    private fun hasExcludedDescendant(element: Element): Boolean =
        element.getAllElements().drop(1).any { descendant ->
            descendant.normalName() in EXCLUDED_TAGS || hasExcludedMarker(descendant)
        }

    private fun hasExcludedMarker(element: Element, allowChapterList: Boolean = false): Boolean {
        val marker = listOf(
            element.id(), element.className(), element.attr("role"), element.attr("aria-label"),
            element.attr("data-vip"), element.attr("data-paywall"), element.attr("data-locked"),
            element.attr("data-status"),
        ).joinToString(" ").lowercase()
        val ownText = element.ownText().trim().lowercase().takeIf { it.length <= 120 }.orEmpty()
        val paywallText = listOf(
            "vip章节", "本章为vip", "订阅本章", "购买本章", "解锁本章",
            "付费阅读", "登录后阅读", "剩余内容", "剩余章节", "查看完整章节",
            "章节试看", "收费章节", "看全文",
        ).any(ownText::contains)
        return paywallText || EXCLUDED_MARKERS.any {
            marker.contains(it) && !(allowChapterList && it == "chapter-list")
        }
    }

    private fun isExcluded(element: Element, allowChapterList: Boolean = false): Boolean {
        var current: Element? = element
        while (current != null) {
            if (current.normalName() in EXCLUDED_TAGS || hasExcludedMarker(current, allowChapterList)) return true
            current = current.parent()
        }
        return false
    }

    private fun absoluteXPath(element: Element): String? {
        // Walk parent pointers directly. The observed Element.parents() result on
        // multi-paragraph documents included preceding siblings as path ancestors,
        // producing invalid XPath such as article/h1/p[1]/p[2]/...
        val path = buildList {
            var current: Element? = element
            while (current != null && current.normalName() != "#root") {
                if (current.normalName().isNotBlank()) add(current)
                current = current.parent()
            }
        }.asReversed()
        // JXDocument.create(Document) uses Document.children() (the html element) as
        // its XPath context. Absolute paths therefore start at html's direct
        // children (head/body), not at a second html element.
        if (path.size < 2 || path.first().normalName() != "html") return null
        val segments = ArrayList<String>(path.size - 1)
        for (node in path.drop(1)) {
                val parent = node.parent() ?: return null
                val siblings = parent.children().filter { it.normalName() == node.normalName() }
                val index = siblings.indexOf(node) + 1
                if (index <= 0) return null
                segments += "/${node.normalName()}[$index]"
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
        "recommendation", "recommend-list", "related-books", "comment-list", "book-comment",
        "ad-box", "ad_box", "ad-container", "guanggao", "tuijian", "pinglun", "shuyouquan",
        "book-info", "book-intro", "book-description", "book-summary", "synopsis", "introduction",
        "vip", "vip-content", "vip-lock", "paywall", "pay-wall", "locked-content", "subscribe", "subscription", "purchase", "unlock",
        "广告", "广告位", "广告区", "推荐", "猜你喜欢", "相关推荐",
        "评论", "评论区", "书友圈", "热评", "打赏", "排行榜",
        "书籍简介", "作品简介", "内容简介", "作者简介", "作品介绍",
        "付费章节", "订阅区", "购买章节", "解锁章节", "章节试看",
    )
}
