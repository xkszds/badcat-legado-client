package app.badcat.engine

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.net.URI
import org.jsoup.Jsoup
import org.jsoup.nodes.TextNode

/**
 * Bounded adapters for novel bodies delivered outside the initial HTML document.
 * JSON extraction is field-name driven; page aggregation requires one chapter
 * identity and exact same-origin URLs.
 */
object BadcatWapDynamicContent {
    const val MAX_JSON_PAYLOADS = 16
    const val MAX_JSON_PAYLOAD_CHARS = 2 * 1024 * 1024
    const val MAX_JSON_TOTAL_CHARS = 4 * 1024 * 1024
    const val MAX_CHAPTER_PAGES = 32
    const val MAX_MERGED_CONTENT_CHARS = 4 * 1024 * 1024

    data class ChapterPage(val url: String, val title: String, val html: String)

    private val contentKeys = setOf(
        "content", "chaptercontent", "contenthtml", "chapterhtml",
        "contenttext", "chaptertext", "bodytext", "bodyhtml", "chapterbody", "novelcontent", "body",
    )
    private val pageSuffix = Regex(
        """\s*[（(]\s*(?:第\s*\d+\s*页|\d+\s*/\s*\d+|page\s*\d+(?:\s*/\s*\d+)?)\s*[）)]\s*$""",
        RegexOption.IGNORE_CASE,
    )

    fun extractJsonPayloadFromDocument(documentUrl: String, html: String): String? {
        if (!isSafeHttpUrl(documentUrl) || html.length > MAX_JSON_PAYLOAD_CHARS) return null
        val text = Jsoup.parse(html, documentUrl).body().text().trim()
        if (text.length !in 2..MAX_JSON_PAYLOAD_CHARS ||
            !(text.startsWith("{") || text.startsWith("["))
        ) return null
        return runCatching { JsonParser.parseString(text); text }.getOrNull()
    }

    fun extractJsonNovelContentHtml(documentUrl: String, payloads: List<String>): EngineResult<String> {
        if (payloads.size > MAX_JSON_PAYLOADS || payloads.any { it.length > MAX_JSON_PAYLOAD_CHARS } || payloads.sumOf { it.length.toLong() } > MAX_JSON_TOTAL_CHARS.toLong()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Dynamic JSON payload exceeds configured limits")
        }
        if (!isSafeHttpUrl(documentUrl)) return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE, "Dynamic JSON content requires a safe HTTP(S) chapter URL",
        )
        val candidates = ArrayList<Pair<Int, String>>()
        var visited = 0
        fun visit(node: JsonElement?, depth: Int) {
            if (node == null || node.isJsonNull || depth > 24 || visited++ > 50_000) return
            when {
                node.isJsonObject -> node.asJsonObject.entrySet().forEach { (key, value) ->
                    val normalized = key.lowercase().replace(Regex("[^a-z0-9]"), "")
                    if (normalized in contentKeys) {
                        val raw = when {
                            value.isJsonPrimitive && value.asJsonPrimitive.isString -> value.asString.trim()
                            value.isJsonArray -> value.asJsonArray.mapNotNull { item ->
                                item.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString?.trim()
                            }.filter(String::isNotBlank).joinToString("\n")
                            else -> ""
                        }
                        if (raw.length in 400..MAX_MERGED_CONTENT_CHARS) {
                            val htmlLike = Regex(
                                """</?(?:p|div|article|section|br|span|h[1-6])\b""",
                                RegexOption.IGNORE_CASE,
                            ).containsMatchIn(raw)
                            candidates += (if (htmlLike) 100 else 50) to raw
                        }
                    }
                    if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                        val nested = value.asString.trim()
                        if ((nested.startsWith("{") || nested.startsWith("[")) && nested.length <= MAX_JSON_PAYLOAD_CHARS) {
                            runCatching { JsonParser.parseString(nested) }.getOrNull()?.let { visit(it, depth + 1) }
                        }
                    } else {
                        visit(value, depth + 1)
                    }
                }
                node.isJsonArray -> node.asJsonArray.forEach { visit(it, depth + 1) }
            }
        }
        payloads.forEach { raw ->
            val parsed = runCatching { JsonParser.parseString(raw) }.getOrNull() ?: return@forEach
            visit(parsed, 0)
        }
        val selected = candidates.distinctBy { it.second }.maxByOrNull { it.first }
            ?: return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND, "No explicit novel chapter-body field was found in captured JSON responses",
            )
        val body = Jsoup.parseBodyFragment(selected.second, documentUrl).body()
        val chapterHeadings = Regex("""第[0-9零〇一二两三四五六七八九十百千万]+章""")
            .findAll(body.select("h1,h2,h3,h4").text()).map { it.value }.distinct().toList()
        if (chapterHeadings.size > 1) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE, "JSON chapter payload crosses multiple chapter boundaries",
        )
        if (body.text().length < 400) return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND, "Captured JSON chapter body is too short after HTML parsing",
        )
        val blockedTags = setOf(
            "area", "form", "input", "button", "select", "textarea", "video", "audio",
            "iframe", "object", "embed", "script", "style", "noscript", "xmp", "noembed",
            "noframes", "plaintext", "template", "svg", "math", "source",
        )
        body.getAllElements().forEach { element ->
            if (element.normalName() in blockedTags ||
                element.attributes().asList().any { it.key.lowercase().startsWith("on") }
            ) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Captured JSON chapter body contains unsafe embedded content or event handlers",
            )
            if (element.normalName() == "a" && element.hasAttr("href") &&
                !isSafeResolvedHttpUrl(documentUrl, element.attr("href"))
            ) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Captured JSON chapter body contains an unsafe link",
            )
        }
        when (val images = BadcatPpRuleEvaluator.normalizeSafeNovelImageElements(body, documentUrl)) {
            is EngineResult.Failure -> return images
            is EngineResult.Success -> Unit
        }
        return EngineResult.Success(body.html())
    }

    fun extractJsonNovelToc(
        detailUrl: String,
        payloads: List<String>,
        fallbackBookName: String? = null,
    ): EngineResult<BadcatWapPageSnapshot> {
        if (!isSafeHttpUrl(detailUrl) || payloads.size > MAX_JSON_PAYLOADS ||
            payloads.any { it.length > MAX_JSON_PAYLOAD_CHARS } || payloads.sumOf { it.length.toLong() } > MAX_JSON_TOTAL_CHARS
        ) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE, "Dynamic JSON TOC payload is invalid or exceeds its bound",
        )
        val origin = normalizedOrigin(detailUrl)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Invalid novel detail origin")
        val candidates = ArrayList<List<BadcatWapChapterLink>>()
        var bookName: String? = null
        var author: String? = null
        var visited = 0
        fun field(obj: com.google.gson.JsonObject, keys: Set<String>): String? =
            obj.entrySet().firstOrNull { it.key.lowercase().replace(Regex("[^a-z0-9]"), "") in keys }
                ?.value?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString?.trim()
                ?.takeIf(String::isNotBlank)
        fun visit(node: JsonElement?, depth: Int) {
            if (node == null || node.isJsonNull || depth > 24 || visited++ > 50_000) return
            when {
                node.isJsonObject -> {
                    val obj = node.asJsonObject
                    bookName = bookName ?: field(obj, setOf("bookname", "novelname", "booktitle"))
                    author = author ?: field(obj, setOf("author", "authorname", "writer"))
                    obj.entrySet().forEach { (_, value) -> visit(value, depth + 1) }
                }
                node.isJsonArray -> {
                    val rows = node.asJsonArray.mapNotNull { it.takeIf { row -> row.isJsonObject }?.asJsonObject }
                    val chapters = rows.mapNotNull { row ->
                        val title = field(row, setOf("chaptertitle", "chaptername", "title", "name")) ?: return@mapNotNull null
                        val href = field(row, setOf("chapterurl", "url", "link", "href")) ?: return@mapNotNull null
                        if (!isLikelyChapterTitle(title)) return@mapNotNull null
                        val target = runCatching { resolveRelativeUrl(detailUrl, href)?.normalize()?.toString() }.getOrNull()
                            ?: return@mapNotNull null
                        if (normalizedOrigin(target) != origin || target == detailUrl) return@mapNotNull null
                        BadcatWapChapterLink(0, title, target)
                    }.distinctBy { it.url }
                    if (chapters.isNotEmpty()) candidates += chapters
                    node.asJsonArray.forEach { visit(it, depth + 1) }
                }
            }
        }
        payloads.forEach { raw ->
            runCatching { JsonParser.parseString(raw) }.getOrNull()?.let { visit(it, 0) }
        }
        val chapters = candidates.maxByOrNull { it.size }
            ?: return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND, "No explicit same-origin chapter list was found in captured JSON responses",
            )
        val resolvedName = bookName ?: fallbackBookName?.trim()?.takeIf(String::isNotBlank)
            ?: return EngineResult.Failure(EngineErrorCode.NOT_FOUND, "JSON novel detail did not expose a book name")
        return EngineResult.Success(
            BadcatWapPageSnapshot(
                detailUrl = detailUrl,
                bookName = resolvedName,
                author = author,
                chapters = chapters.mapIndexed { index, chapter -> chapter.copy(index = index) },
            ),
        )
    }

    private fun isLikelyChapterTitle(value: String): Boolean {
        val title = value.trim()
        return title.length in 2..120 && (
            Regex("""^(?:第[0-9零〇一二两三四五六七八九十百千万]+[章节回卷]|序章|前言|楔子|终章|尾声|番外)""").containsMatchIn(title) ||
                Regex("""^(?:chapter|ch\.?|episode|ep\.?)\s*[-:#]?\s*\d+""", RegexOption.IGNORE_CASE).containsMatchIn(title)
            )
    }

    fun extractJsonNextPageUrls(documentUrl: String, payloads: List<String>): EngineResult<List<String>> {
        if (!isSafeHttpUrl(documentUrl) || payloads.size > MAX_JSON_PAYLOADS ||
            payloads.any { it.length > MAX_JSON_PAYLOAD_CHARS } ||
            payloads.sumOf { it.length.toLong() } > MAX_JSON_TOTAL_CHARS.toLong()
        ) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE, "Dynamic JSON pagination payload is invalid or exceeds its bound",
        )
        val keys = setOf("nextpageurl", "nextcontenturl", "nextpage", "nexturl", "paginationnext")
        val origin = normalizedOrigin(documentUrl)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Invalid chapter origin")
        val results = LinkedHashSet<String>()
        var visited = 0
        fun visit(node: JsonElement?, depth: Int) {
            if (node == null || node.isJsonNull || depth > 20 || visited++ > 20_000) return
            when {
                node.isJsonObject -> node.asJsonObject.entrySet().forEach { (key, value) ->
                    val normalized = key.lowercase().replace(Regex("[^a-z0-9]"), "")
                    if (normalized in keys && value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                        val raw = value.asString.trim()
                        val target = runCatching { resolveRelativeUrl(documentUrl, raw)?.normalize()?.toString() }.getOrNull()
                        if (!target.isNullOrBlank() && normalizedOrigin(target) == origin && target != documentUrl && isLikelySameChapterPageUrl(documentUrl, target)) {
                            results += target
                        }
                    }
                    visit(value, depth + 1)
                }
                node.isJsonArray -> node.asJsonArray.forEach { visit(it, depth + 1) }
            }
        }
        payloads.forEach { raw -> runCatching { JsonParser.parseString(raw) }.getOrNull()?.let { visit(it, 0) } }
        return EngineResult.Success(results.toList())
    }

    /**
     * Validates a continuation URL before the WebView follows it. A continuation
     * must stay on the same HTTP(S) origin and preserve chapter identity; only
     * an explicit pagination query parameter or numeric page suffix may vary.
     */
    fun isSameOriginSameChapterPage(currentUrl: String, nextUrl: String): Boolean =
        isSafeHttpUrl(currentUrl) &&
            isSafeHttpUrl(nextUrl) &&
            normalizedOrigin(currentUrl) == normalizedOrigin(nextUrl) &&
            currentUrl != nextUrl &&
            isLikelySameChapterPageUrl(currentUrl, nextUrl)

    fun mergeChapterPages(chapterUrl: String, pages: List<ChapterPage>): EngineResult<ChapterPage> {
        if (!isSafeHttpUrl(chapterUrl) || pages.isEmpty() || pages.size > MAX_CHAPTER_PAGES) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Same-chapter pagination exceeded its page or URL limits",
            )
        }
        val expectedOrigin = normalizedOrigin(chapterUrl)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Invalid chapter origin")
        val expectedTitle = normalizePageTitle(pages.first().title)
        if (expectedTitle.isBlank()) return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND, "Same-chapter pagination requires a stable chapter title",
        )
        val seenUrls = HashSet<String>()
        val seenBodies = HashSet<String>()
        val merged = StringBuilder()
        pages.forEach { page ->
            if (!isSafeHttpUrl(page.url) || normalizedOrigin(page.url) != expectedOrigin ||
                !isLikelySameChapterPageUrl(chapterUrl, page.url) ||
                normalizePageTitle(page.title) != expectedTitle
            ) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Pagination crossed a chapter title or origin boundary",
            )
            if (!seenUrls.add(page.url)) return@forEach
            val text = Jsoup.parseBodyFragment(page.html, page.url).body().text()
                .replace(Regex("\\s+"), " ").trim()
            if (text.isBlank() || !seenBodies.add(text.lowercase())) return@forEach
            if (merged.length + page.html.length > MAX_MERGED_CONTENT_CHARS) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Merged chapter pages exceed the content size limit",
            )
            if (merged.isNotEmpty()) merged.append("\n")
            merged.append(page.html)
        }
        if (merged.isEmpty()) return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND, "No unique readable page content was found for this chapter",
        )
        return EngineResult.Success(ChapterPage(chapterUrl, expectedTitle, merged.toString()))
    }

    fun mergeChapterContentPages(
        chapterUrl: String,
        pages: List<Pair<String, ChapterContent>>,
    ): EngineResult<ChapterContent> {
        if (pages.isEmpty() || pages.size > MAX_CHAPTER_PAGES || !isSafeHttpUrl(chapterUrl)) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Same-chapter content sequence is empty or exceeds its bound",
            )
        }
        val origin = normalizedOrigin(chapterUrl)
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Invalid chapter origin")
        val title = normalizePageTitle(pages.first().second.title)
        val seenUrls = HashSet<String>()
        val seenText = HashSet<String>()
        val text = StringBuilder()
        val images = ArrayList<ChapterImageAnchor>()
        val links = ArrayList<ChapterLinkAnchor>()
        val documents = ArrayList<ChapterDocumentAnchor>()
        var imageComplete = true
        var linkComplete = true
        var documentComplete = true
        pages.forEachIndexed { index, (url, content) ->
            if (!isSafeHttpUrl(url) || normalizedOrigin(url) != origin ||
                !isLikelySameChapterPageUrl(chapterUrl, url) ||
                normalizePageTitle(content.title) != title
            ) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Same-chapter content crossed an origin or chapter-title boundary",
            )
            if (!seenUrls.add(url)) return@forEachIndexed
            val paragraphs = content.text.split(Regex("\\n+")).map(String::trim).filter(String::isNotBlank)
            val uniqueParagraphs = paragraphs.filter { seenText.add(it.replace(Regex("\\s+"), " ").lowercase()) }
            if (uniqueParagraphs.isEmpty() && content.imageAnchors.isEmpty()) return@forEachIndexed
            val unchanged = uniqueParagraphs.size == paragraphs.size
            val pageText = if (uniqueParagraphs.size == paragraphs.size) content.text else uniqueParagraphs.joinToString("\n")
            val offset = text.length + if (text.isNotEmpty() && pageText.isNotBlank()) 2 else 0
            if (pageText.isNotBlank()) {
                if (text.isNotEmpty()) text.append("\n\n")
                text.append(pageText)
            }
            if (unchanged) {
                images += content.imageAnchors.map { it.copy(id = "page:$index:${it.id}", textOffsetUtf16 = it.textOffsetUtf16 + offset) }
                links += content.linkAnchors.map {
                    it.copy(id = "page:$index:${it.id}", startOffsetUtf16 = it.startOffsetUtf16 + offset, endOffsetUtf16 = it.endOffsetUtf16 + offset)
                }
                documents += content.documentAnchors.map {
                    it.copy(id = "page:$index:${it.id}", textOffsetUtf16 = it.textOffsetUtf16 + offset)
                }
            } else {
                imageComplete = false
                linkComplete = false
                documentComplete = false
            }
            imageComplete = imageComplete && content.imageAnchorsComplete
            linkComplete = linkComplete && content.linkAnchorsComplete
            documentComplete = documentComplete && content.documentAnchorsComplete
            if (text.length > MAX_MERGED_CONTENT_CHARS) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Merged chapter text exceeds the content size limit",
            )
        }
        if (text.isEmpty()) return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND, "Same-chapter pages contain no unique readable text",
        )
        return EngineResult.Success(
            ChapterContent(
                title = title,
                text = text.toString(),
                imageAnchors = images,
                imageAnchorsComplete = imageComplete,
                linkAnchors = links,
                linkAnchorsComplete = linkComplete,
                documentAnchors = documents,
                documentAnchorsComplete = documentComplete,
            ),
        )
    }

    fun mergeSafeNovelFragments(documentUrl: String, fragments: List<String>): EngineResult<String> {
        if (!isSafeHttpUrl(documentUrl) || fragments.isEmpty() || fragments.size > 8) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE, "Dynamic novel fragment sequence is invalid or exceeds its bound",
        )
        val seen = HashSet<String>()
        val body = Jsoup.parseBodyFragment("").body()
        var total = 0
        fragments.forEach { fragment ->
            if (fragment.length > MAX_MERGED_CONTENT_CHARS) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Dynamic novel fragment exceeds its size limit",
            )
            val parsed = Jsoup.parseBodyFragment(fragment, documentUrl).body()
            val chapterHeadings = Regex("""第[0-9零〇一二两三四五六七八九十百千万]+章""")
                .findAll(parsed.select("h1,h2,h3,h4").text()).map { it.value }.distinct().toList()
            if (chapterHeadings.size > 1) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Dynamic content contains multiple chapter boundaries",
            )
            val selectedBlocks = parsed.select("p,li,blockquote,pre,h1,h2,h3,h4,figure,table").toList()
                .ifEmpty { parsed.children().toList() }
            selectedBlocks.forEach { child ->
                val normalized = child.text().replace(Regex("\\s+"), " ").trim()
                val fingerprint = if (normalized.isNotBlank()) normalized.lowercase() else child.outerHtml().lowercase()
                if (fingerprint.isNotBlank() && seen.add(fingerprint)) {
                    total += child.outerHtml().length
                    if (total > MAX_MERGED_CONTENT_CHARS) return EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE, "Merged dynamic novel fragments exceed the size limit",
                    )
                    body.appendChild(child)
                }
            }
        }
        if (body.childrenSize() == 0) return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND, "Dynamic DOM snapshots did not yield unique safe novel fragments",
        )
        return EngineResult.Success(body.html())
    }

    fun mergeDynamicDomSnapshots(documentUrl: String, snapshots: List<String>): EngineResult<String> {
        if (!isSafeHttpUrl(documentUrl) || snapshots.isEmpty() || snapshots.size > 64) return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE, "Dynamic DOM snapshot sequence is invalid or exceeds its bound",
        )
        val seen = HashSet<String>()
        val output = StringBuilder()
        snapshots.forEach { snapshot ->
            if (snapshot.length > MAX_MERGED_CONTENT_CHARS) return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE, "Dynamic DOM snapshot exceeds the content size limit",
            )
            val body = Jsoup.parse(snapshot, documentUrl).body()
            body.select("script,style,noscript,iframe,nav,header,footer,form").remove()
            val blocks = body.select("p,li,blockquote,pre,h1,h2,h3,h4,article,section,div")
                .map { it.text().trim() }.filter { it.length >= 2 }
            val candidates = if (blocks.isEmpty()) body.text().split(Regex("\\n+")) else blocks
            candidates.forEach { block ->
                val normalized = block.replace(Regex("\\s+"), " ").trim()
                if (normalized.isNotBlank() && seen.add(normalized.lowercase())) {
                    if (output.length + normalized.length > MAX_MERGED_CONTENT_CHARS) return EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE, "Dynamic DOM accumulation exceeds the content size limit",
                    )
                    if (output.isNotEmpty()) output.append("\n")
                    output.append(normalized)
                }
            }
        }
        if (output.isEmpty()) return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND, "Dynamic DOM snapshots did not contain readable text blocks",
        )
        val body = Jsoup.parseBodyFragment("").body()
        output.toString().lineSequence().forEach { body.appendElement("p").appendChild(TextNode(it)) }
        return EngineResult.Success(body.html())
    }

    fun normalizePageTitle(title: String): String =
        pageSuffix.replace(title.trim(), "").replace(Regex("\\s+"), " ").trim()

    private fun isLikelySameChapterPageUrl(currentUrl: String, nextUrl: String): Boolean = runCatching {
        if (currentUrl == nextUrl) return true
        val current = URI(currentUrl).normalize()
        val next = URI(nextUrl).normalize()
        if (current.rawFragment != null || next.rawFragment != null) return false
        val currentPath = current.path.orEmpty()
        val nextPath = next.path.orEmpty()
        val samePath = currentPath == nextPath
        val pageSuffix = Regex("""(?i)(?:[_-](?:page)?\d+)(?=\.[^/]+$|$)""")
        val samePathIdentity = samePath ||
            pageSuffix.replace(currentPath, "") == pageSuffix.replace(nextPath, "")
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
        if (samePath) {
            changedKeys.size == 1 && changedKeys.single() in paginationKeys
        } else {
            changedKeys.isEmpty()
        }
    }.getOrDefault(false)

    private fun resolveRelativeUrl(baseUrl: String, href: String): URI? = runCatching {
        val base = URI(baseUrl)
        val reference = URI(href)
        when {
            reference.isAbsolute -> reference
            href.startsWith("?") -> URI(base.toString().substringBefore("#").substringBefore("?") + href)
            href.startsWith("#") -> URI(base.toString().substringBefore("#") + href)
            else -> base.resolve(reference)
        }
    }.getOrNull()

    private fun normalizedOrigin(value: String): String? = runCatching {
        val uri = URI(value)
        if (uri.scheme?.lowercase() !in setOf("http", "https") || uri.host.isNullOrBlank() || uri.userInfo != null) null
        else "${uri.scheme.lowercase()}://${uri.host.lowercase()}:${if (uri.port == -1) if (uri.scheme.equals("https", true)) 443 else 80 else uri.port}"
    }.getOrNull()

    private fun isSafeHttpUrl(value: String): Boolean = normalizedOrigin(value) != null

    private fun isSafeResolvedHttpUrl(base: String, href: String): Boolean = runCatching {
        val resolved = URI(base).resolve(URI(href)).normalize()
        normalizedOrigin(resolved.toString()) != null && resolved.userInfo == null
    }.getOrDefault(false)


}
