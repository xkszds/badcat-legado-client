package app.badcat.engine

import com.google.gson.JsonParser
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.seimicrawler.xpath.JXDocument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.CoroutineContext

data class BadcatVideoLink(val title: String, val url: String)

/**
 * Executes the recovered PPRule pageRule extraction subset.
 *
 * RE is the original Matcher.find()/group(1) scalar path. XPATH selects the
 * first node; meta nodes yield their content attribute and other elements
 * yield text. JavaScript fields and nextPageRule pagination remain opaque.
 */
object BadcatPpRuleEvaluator {

    fun extractScalar(
        document: SourceDocument,
        rule: BadcatPpRule,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<String?> {
        coroutineContext?.ensureActive()
        if (rule.pageRule.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat PPRule pageRule is blank",
            )
        }
        return when (rule.ruleType) {
            BadcatPpRuleType.RE -> {
                val result = LegadoRegexElementEvaluator.evaluateScalar(document.body, rule.pageRule)
                coroutineContext?.ensureActive()
                when (result) {
                    is EngineResult.Failure -> result
                    is EngineResult.Success -> {
                        if (result.value.size < 2) {
                            EngineResult.Failure(
                                EngineErrorCode.PARSE,
                                "Badcat RE PPRule requires capture group 1",
                            )
                        } else {
                            EngineResult.Success(result.value[1])
                        }
                    }
                }
            }
            BadcatPpRuleType.XPATH -> try {
                val context = JXDocument.create(Jsoup.parse(document.body, document.url))
                coroutineContext?.ensureActive()
                val nodes = context.selN(rule.pageRule).orEmpty()
                coroutineContext?.ensureActive()
                val node = nodes.firstOrNull() ?: return EngineResult.Success(null)
                val value = if (node.isElement) {
                    val element = node.asElement()
                    if (element.tagName().equals("meta", ignoreCase = true)) {
                        element.attr("content")
                    } else {
                        element.text()
                    }
                } else {
                    node.asString()
                }
                coroutineContext?.ensureActive()
                EngineResult.Success(value)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "Badcat XPath PPRule could not be evaluated",
                    error,
                )
            }
            BadcatPpRuleType.UNRECOGNIZED -> EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat PPRule uses an unknown ruleType value",
            )
        }
    }

    /**
     * Select the original Badcat novel TOC list nodes from the raw response.
     * The selected Elements are handed to Legado's existing TocRule field
     * extractors; this method does not invent chapter title/URL or ordering
     * semantics. Novel list rules recovered from the packaged catalog are XPath.
     */
    fun extractNovelListElements(
        document: SourceDocument,
        rule: BadcatPpRule,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<List<Element>> {
        coroutineContext?.ensureActive()
        if (rule.pageRule.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat novel list PPRule pageRule is blank",
            )
        }
        if (rule.ruleType != BadcatPpRuleType.XPATH) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat novel list extraction currently requires a verified XPath rule",
            )
        }
        return when (val selected = XPathRuleEvaluator.evaluateNodes(document, rule.pageRule, coroutineContext)) {
            is EngineResult.Failure -> {
                coroutineContext?.ensureActive()
                selected
            }
            is EngineResult.Success -> {
                val elements = ArrayList<Element>(selected.value.size)
                selected.value.forEach { node ->
                    coroutineContext?.ensureActive()
                    if (!node.isElement) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Badcat novel list XPath must select DOM elements",
                        )
                    }
                    elements.add(node.asElement())
                }
                coroutineContext?.ensureActive()
                EngineResult.Success(elements)
            }
        }
    }
    /**
     * Extracts a novel body using the recovered TransUtils text-node traversal subset.
     *
     * Only XPath rules are accepted here: the recovered original novel content rules
     * use XPath, and the regex path has not been proven to share this DOM traversal.
     * Text nodes retain their wholeText; <br> and <p> create line boundaries. Other
     * elements are traversed without inventing block-layout semantics.
     */
    fun extractContentText(
        document: SourceDocument,
        rule: BadcatPpRule,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<String?> {
        coroutineContext?.ensureActive()
        if (rule.pageRule.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat content PPRule pageRule is blank",
            )
        }
        if (rule.ruleType != BadcatPpRuleType.XPATH) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat novel content text extraction currently requires a verified XPath rule",
            )
        }
        return try {
            val context = JXDocument.create(Jsoup.parse(document.body, document.url))
            coroutineContext?.ensureActive()
            val selected = context.selN(rule.pageRule).orEmpty().firstOrNull()
            coroutineContext?.ensureActive()
            if (selected == null) return EngineResult.Success(null)
            if (!selected.isElement) return EngineResult.Success(selected.asString())
            val output = StringBuilder()
            appendTransUtilsText(selected.asElement(), output, coroutineContext)
            coroutineContext?.ensureActive()
            EngineResult.Success(output.toString())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Badcat XPath content PPRule could not be evaluated",
                error,
            )
        }
    }

    fun normalizeSafeNovelImageElements(
        root: Element,
        baseUrl: String,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<Unit> {
        val base = runCatching { java.net.URI(baseUrl) }.getOrNull()
            ?.takeIf { it.toSafeHttpUrl() != null }
            ?: return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Badcat novel image base URL is not a safe HTTP(S) URL",
            )
        for (image in root.select("img")) {
            coroutineContext?.ensureActive()
            // Canvas stores one resolved image URL per anchor; it cannot choose a
            // responsive candidate from srcset descriptors or viewport conditions.
            if (sequenceOf("srcset", "data-srcset").any { image.hasAttr(it) && image.attr(it).isNotBlank() }) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "The novel fragment contains responsive srcset candidates not represented by Canvas",
                )
            }
            val candidates = sequenceOf("data-original", "data-src", "data-url", "src")
            val sourceAttribute = candidates.firstOrNull { image.hasAttr(it) && image.attr(it).isNotBlank() }
            if (sourceAttribute == null) {
                if (candidates.any(image::hasAttr)) {
                    return EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "The novel fragment contains an empty image source",
                    )
                }
                continue
            }
            val parsedSource = splitSafeNovelImageUrlOptions(image.attr(sourceAttribute))
                ?: return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "The novel fragment contains malformed Legado image URL options",
                )
            val safeSource = resolveSafeNovelImageUrl(base, parsedSource.url)
                ?: return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "The novel fragment contains a non-HTTP(S), credential-bearing, or unsupported image source",
                )
            // Validate only the URL portion. Preserve the complete JSON option
            // suffix verbatim for the downstream Legado image request/layout path;
            // this normalizer never evaluates option scripts.
            image.attr("src", safeSource + parsedSource.optionSuffix)
            image.removeAttr("data-original")
            image.removeAttr("data-src")
            image.removeAttr("data-url")
            image.removeAttr("srcset")
            image.removeAttr("data-srcset")
        }
        return EngineResult.Success(Unit)
    }

    /**
     * Selects the first verified XPath content node as HTML. Callers that forward
     * this fragment into a native reader must use extractSafeNovelContentHtml()
     * so links, event attributes and embedded controls are validated first.
     */
    fun extractContentHtml(
        document: SourceDocument,
        rule: BadcatPpRule,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<String?> {
        coroutineContext?.ensureActive()
        if (rule.pageRule.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat content PPRule pageRule is blank",
            )
        }
        if (rule.ruleType != BadcatPpRuleType.XPATH) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat novel content HTML extraction currently requires a verified XPath rule",
            )
        }
        return when (val selected = XPathRuleEvaluator.evaluateNodes(document, rule.pageRule, coroutineContext)) {
            is EngineResult.Failure -> {
                coroutineContext?.ensureActive()
                selected
            }
            is EngineResult.Success -> {
                coroutineContext?.ensureActive()
                val first = selected.value.firstOrNull()
                    ?: return EngineResult.Success(null)
                val html = if (first.isElement) {
                    first.asElement().outerHtml()
                } else {
                    // XPath text()/scalar results are data, not markup. Escape them before
                    // the downstream fragment parser so literal HTML-looking prose cannot
                    // become injected elements during the safe HTML projection.
                    org.jsoup.nodes.TextNode(first.asString()).outerHtml()
                }
                coroutineContext?.ensureActive()
                EngineResult.Success(html.takeIf(String::isNotBlank))
            }
        }
    }
    /**
     * Extracts and validates the static novel fragment before it enters the
     * ordinary Legado formatter. Safe HTTP(S) anchors are canonicalized so the
     * downstream native HTML parser can retain link and document-anchor offsets.
     */
    fun extractSafeNovelContentHtml(
        document: SourceDocument,
        rule: BadcatPpRule,
        coroutineContext: CoroutineContext? = null,
    ): EngineResult<String?> {
        coroutineContext?.ensureActive()
        val selected = when (val result = extractContentHtml(document, rule, coroutineContext)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value ?: return EngineResult.Success(null)
        }
        return try {
            val base = java.net.URI(document.url)
            if (base.toSafeHttpUrl() == null) {
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Badcat novel content base URL is not a safe HTTP(S) URL",
                )
            }
            val root = Jsoup.parseBodyFragment(selected, document.url).body()
            coroutineContext?.ensureActive()
            sanitizeKnownNovelCopyNoise(root, coroutineContext)
            val visibleText = root.text()
            if (containsIncompleteNovelPageMarker(visibleText)) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "The selected novel fragment is paginated or explicitly truncated; refusing to save an incomplete chapter",
                )
            }
            if (containsMultipleChapterHeadingMarkers(root, coroutineContext)) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "The selected novel fragment contains multiple standalone chapter headings; refusing a potentially mixed chapter body",
                )
            }
            deduplicateRepeatedNovelParagraphBlock(root, coroutineContext)
            val blockedTags = setOf("area", "form", "input", "button", "select", "textarea", "video", "audio", "iframe", "object", "embed", "script", "style", "noscript", "xmp", "noembed", "noframes", "plaintext", "template", "svg", "math", "source")
            for (element in root.getAllElements()) {
                coroutineContext?.ensureActive()
                if (element.normalName() in blockedTags) {
                    return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "The novel fragment contains interactive or executable elements not represented by Canvas")
                }
                for (attribute in element.attributes().asList()) {
                    coroutineContext?.ensureActive()
                    if (attribute.key.lowercase().startsWith("on")) {
                        return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "The novel fragment contains event-handler attributes")
                    }
                }
            }
            when (val images = normalizeSafeNovelImageElements(root, document.url, coroutineContext)) {
                is EngineResult.Failure -> return images
                is EngineResult.Success -> Unit
            }
            for (link in root.select("a[href]")) {
                coroutineContext?.ensureActive()
                val href = link.attr("href").trim()
                if (href.isBlank()) {
                    return EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "The novel fragment contains an empty link target",
                    )
                }
                val absolute = runCatching {
                    base.resolve(href).normalize().toSafeHttpUrl()
                }.getOrNull() ?: return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "The novel fragment contains a non-HTTP(S) or credential-bearing link",
                )
                link.attr("href", absolute)
            }
            coroutineContext?.ensureActive()
            val hasText = root.text().isNotBlank()
            coroutineContext?.ensureActive()
            val hasImages = root.select("img").isNotEmpty()
            coroutineContext?.ensureActive()
            if (!hasText && !hasImages) {
                EngineResult.Success(null)
            } else {
                val html = root.html()
                coroutineContext?.ensureActive()
                EngineResult.Success(html.takeIf(String::isNotBlank))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Badcat novel content fragment could not be validated",
                error,
            )
        }
    }

    /**
     * High-risk page guards for the three observed chapter layouts:
     * - repeated preview/full-body paragraphs are collapsed only as a long contiguous block;
     * - explicit login/VIP truncation and numbered same-chapter pagination fail closed;
     * - the known Zongheng anti-copy watermark is removed from text nodes before projection.
     * No next-page request is made here: the captured DOM and its request context are the only inputs.
     */
    private fun containsIncompleteNovelPageMarker(text: String): Boolean {
        val normalized = text.replace(Regex("\\s+"), " ").trim()
        val truncationMarkers = listOf(
            Regex("本章需要登录才能继续阅读|登录后(?:继续阅读|查看完整内容|阅读全文)|请登录后(?:继续阅读|阅读完整章节)"),
            Regex("(?:VIP|付费)章节.{0,18}(?:解锁|订阅|登录|剩余)|(?:剩余|后续)章节.{0,12}(?:登录|订阅|解锁)"),
            Regex("看全文|查看完整章节|继续阅读完整章节"),
        )
        if (truncationMarkers.any { it.containsMatchIn(normalized) }) return true
        val pageCounter = Regex("第\\s*[（(]?\\s*\\d+\\s*/\\s*\\d+\\s*[）)]?\\s*页")
        return pageCounter.containsMatchIn(normalized)
    }

    private fun sanitizeKnownNovelCopyNoise(root: Element, coroutineContext: CoroutineContext?) {
        val watermark = Regex("下{1,3}[\\s、，,·|丨]*载{2,}[\\s、，,·|丨]*纵{2,}[\\s、，,·|丨]*横{2,}[\\s、，,·|丨]*小{2,}[\\s、，,·|丨]*说{2,}")
        val legacyWatermark = Regex("纵{2,}[\\s、，,·|丨]*横{2,}[\\s、，,·|丨]*小{2,}[\\s、，,·|丨]*说{2,}")
        val watermarkPrefixBeforeLegacySuffix = Regex("载{2,}[\\s、，,·|丨]*$")
        // HTML block-level elements split text runs so watermarks cannot be
        // synthesized across separate sections, quotations, cells, or containers.
        val blockNames = setOf(
            "address", "article", "aside", "blockquote", "body", "caption",
            "dd", "details", "dialog", "dir", "div", "dl", "dt", "fieldset",
            "figcaption", "figure", "footer", "form", "h1", "h2", "h3", "h4",
            "h5", "h6", "header", "hgroup", "hr", "li", "main", "menu",
            "nav", "ol", "p", "pre", "section", "table", "tbody", "td",
            "tfoot", "th", "thead", "tr", "ul",
        )
        val textRuns = mutableListOf<List<TextNode>>()
        var currentRun = mutableListOf<TextNode>()

        fun flushRun() {
            if (currentRun.isNotEmpty()) {
                textRuns += currentRun.toList()
                currentRun = mutableListOf()
            }
        }

        fun collectTextRuns(node: Node, isRoot: Boolean = false) {
            coroutineContext?.ensureActive()
            if (node is TextNode) {
                currentRun += node
                return
            }
            if (node is Element) {
                val name = node.normalName()
                if (name == "br") {
                    flushRun()
                    return
                }
                val isBlockBoundary = !isRoot && name in blockNames
                if (isBlockBoundary) flushRun()
                node.childNodes().forEach { collectTextRuns(it) }
                if (isBlockBoundary) flushRun()
                return
            }
            node.childNodes().forEach { collectTextRuns(it) }
        }

        // Inline elements may split a watermark into several TextNodes. Group only
        // adjacent inline text; block elements and <br> are hard boundaries.
        collectTextRuns(root, isRoot = true)
        flushRun()

        for (textNodes in textRuns) {
            coroutineContext?.ensureActive()
            val spans = mutableListOf<Triple<TextNode, Int, Int>>()
            val combined = buildString {
                for (textNode in textNodes) {
                    coroutineContext?.ensureActive()
                    val spanStart = length
                    append(textNode.wholeText)
                    spans += Triple(textNode, spanStart, length)
                }
            }
            val legacyRanges = legacyWatermark.findAll(combined).filter { match ->
                val prefix = combined.substring(0, match.range.first).takeLast(12)
                !watermarkPrefixBeforeLegacySuffix.containsMatchIn(prefix)
            }.map { it.range }
            val candidateRanges = (
                watermark.findAll(combined).map { it.range } + legacyRanges
                ).sortedBy { it.first }
            // The full watermark also contains the legacy suffix. Merge overlapping
            // matches before mutating nodes so no later removal uses stale offsets.
            val mergedRanges = mutableListOf<Pair<Int, Int>>()
            for (range in candidateRanges) {
                coroutineContext?.ensureActive()
                val rangeStart = range.first
                val rangeEnd = range.last + 1
                val previous = mergedRanges.lastOrNull()
                if (previous != null && rangeStart < previous.second) {
                    mergedRanges[mergedRanges.lastIndex] = previous.first to maxOf(previous.second, rangeEnd)
                } else {
                    mergedRanges += rangeStart to rangeEnd
                }
            }
            for ((matchStart, matchEnd) in mergedRanges.asReversed()) {
                coroutineContext?.ensureActive()
                for ((textNode, spanStart, spanEnd) in spans.asReversed()) {
                    coroutineContext?.ensureActive()
                    val overlapStart = maxOf(matchStart, spanStart)
                    val overlapEnd = minOf(matchEnd, spanEnd)
                    if (overlapStart < overlapEnd) {
                        val localStart = overlapStart - spanStart
                        val localEnd = overlapEnd - spanStart
                        val currentText = textNode.wholeText
                        if (localEnd <= currentText.length) {
                            textNode.text(currentText.removeRange(localStart, localEnd))
                        }
                    }
                }
            }
            // Exact full and legacy watermark spellings are handled by the run-scoped
            // matches above. Do not strip a legacy suffix when it is preceded by the
            // "载载..." tail of a watermark split across an HTML block boundary.
        }
    }

    /**
     * Reject fragments containing multiple explicit standalone chapter headings.
     * This is narrower than semantic paragraph classification: short dialogue/prose
     * is never judged by vocabulary or paragraph length.
     */
    private fun containsMultipleChapterHeadingMarkers(root: Element, coroutineContext: CoroutineContext?): Boolean {
        val heading = Regex("^(?:第[零〇一二三四五六七八九十百千万\\d]+章(?:[：:、.．\\s-].*)?|第[零〇一二三四五六七八九十百千万\\d]+回(?:[：:、.．\\s-].*)?)$")
        var matches = 0
        for (element in root.select("p, h1, h2, h3, h4, h5, h6")) {
            coroutineContext?.ensureActive()
            val text = element.text().replace(Regex("\\s+"), " ").trim()
            if (text.length in 2..64 && heading.matches(text)) {
                matches++
                if (matches >= 2) return true
            }
        }
        return false
    }

    /**
     * Removes only a repeated contiguous run of at least three substantial paragraphs.
     * A short repeated sentence or isolated paragraph is left untouched. If the later
     * occurrence continues into additional paragraphs (preview followed by full text),
     * the earlier preview block is removed and the later complete sequence is retained.
     */
    private fun deduplicateRepeatedNovelParagraphBlock(root: Element, coroutineContext: CoroutineContext?) {
        // Only compare consecutive direct-child paragraphs. Flattening root.select("p")
        // can make unrelated sections or paragraphs separated by an aside look adjacent.
        for (parent in root.getAllElements()) {
            coroutineContext?.ensureActive()
            val run = ArrayList<Element>()
            fun flushRun() {
                deduplicateRepeatedNovelParagraphRun(run, coroutineContext)
                run.clear()
            }
            for (child in parent.childNodes()) {
                coroutineContext?.ensureActive()
                when {
                    child is Element && child.normalName() == "p" -> run.add(child)
                    child is TextNode && child.wholeText.isBlank() -> Unit
                    else -> flushRun()
                }
            }
            flushRun()
        }
    }

    private fun deduplicateRepeatedNovelParagraphRun(
        paragraphs: List<Element>,
        coroutineContext: CoroutineContext?,
    ) {
        if (paragraphs.size !in 6..600) return
        val normalized = paragraphs.map { paragraph ->
            paragraph.text().replace(Regex("\\s+"), "").trim()
        }
        val totalTextLength = normalized.sumOf(String::length).coerceAtLeast(1)
        var bestStart = -1
        var bestLength = 0
        var bestCharacters = 0
        var bestRemoveLater = true
        for (first in 0 until normalized.size - 2) {
            coroutineContext?.ensureActive()
            if (normalized[first].length < 8) continue
            for (second in first + 1 until normalized.size - 2) {
                coroutineContext?.ensureActive()
                if (normalized[first] != normalized[second]) continue
                var run = 0
                var characters = 0
                while (first + run < second && second + run < normalized.size &&
                    normalized[first + run].length >= 8 && normalized[first + run] == normalized[second + run]
                ) {
                    characters += normalized[first + run].length
                    run++
                }
                if (run >= 3 && characters >= 120 && characters > bestCharacters) {
                    bestStart = first
                    bestLength = run
                    bestCharacters = characters
                    bestRemoveLater = second + run >= normalized.size || first + run >= normalized.size
                }
            }
        }
        if (bestStart < 0 || bestCharacters.toDouble() / totalTextLength < 0.25) return
        val removeStart = if (bestRemoveLater) bestStart + bestLength else bestStart
        for (index in removeStart + bestLength - 1 downTo removeStart) {
            coroutineContext?.ensureActive()
            paragraphs[index].remove()
        }
    }

    private fun appendTransUtilsText(
        node: Node,
        output: StringBuilder,
        coroutineContext: CoroutineContext?,
    ) {
        coroutineContext?.ensureActive()
        if (node is TextNode) {
            output.append(node.wholeText)
            return
        }
        if (node is Element) {
            when (node.normalName()) {
                "br" -> {
                    output.append('\n')
                    return
                }
                "p" -> {
                    appendLineBoundary(output)
                    node.childNodes().forEach { appendTransUtilsText(it, output, coroutineContext) }
                    appendLineBoundary(output)
                    return
                }
            }
        }
        node.childNodes().forEach { appendTransUtilsText(it, output, coroutineContext) }
    }

    private fun appendLineBoundary(output: StringBuilder) {
        if (output.isNotEmpty() && output.last() != '\n') {
            output.append('\n')
        }
    }

    /** Returns selected node fragments for list/comic adapters without guessing their ordering. */
    fun selectElements(
        document: SourceDocument,
        rule: BadcatPpRule,
    ): EngineResult<List<String>> {
        if (rule.pageRule.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat PPRule pageRule is blank",
            )
        }
        return when (rule.ruleType) {
            BadcatPpRuleType.RE ->
                LegadoRegexElementEvaluator.evaluate(document.body, rule.pageRule)
            BadcatPpRuleType.XPATH ->
                XPathRuleEvaluator.evaluateElements(document, rule.pageRule)
            BadcatPpRuleType.UNRECOGNIZED -> EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat PPRule uses an unknown ruleType value",
            )
        }
    }

    /**
     * Extracts the href/text pair from nodes selected by a recovered video
     * path/episode rule. The caller supplies the rule explicitly because the
     * original runtime's grouping/order semantics are not fully recovered.
     */
    fun extractVideoLinks(
        document: SourceDocument,
        rule: BadcatPpRule,
    ): EngineResult<List<BadcatVideoLink>> {
        val selected = when (val result = selectElements(document, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return extractVideoLinksFromFragments(document.url, selected)
    }

    /**
     * Bounded two-stage adapter for the separately recovered videoPathRule and
     * videoEpisodeRule fields. The path rule selects containers first; the
     * episode rule is then evaluated against each selected container. This
     * preserves container grouping while returning a flattened, URL-deduped
     * list. It does not claim to reproduce the original player's UI ordering.
     */
    fun extractVideoLinks(
        document: SourceDocument,
        ruleTypeValue: Int,
        videoPathRule: String,
        videoEpisodeRule: String,
    ): EngineResult<List<BadcatVideoLink>> {
        if (videoPathRule.isBlank() || videoEpisodeRule.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat video path and episode rules must both be present",
            )
        }
        val pathRule = BadcatPpRule(ruleTypeValue = ruleTypeValue, pageRule = videoPathRule)
        val episodeRule = BadcatPpRule(ruleTypeValue = ruleTypeValue, pageRule = videoEpisodeRule)
        val containers = when (val result = selectElements(document, pathRule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val episodes = mutableListOf<String>()
        for (container in containers) {
            when (val result = selectElements(SourceDocument(document.url, container), episodeRule)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> episodes += result.value
            }
        }
        return extractVideoLinksFromFragments(document.url, episodes)
    }

    private fun extractVideoLinksFromFragments(
        baseUrl: String,
        selected: List<String>,
    ): EngineResult<List<BadcatVideoLink>> = try {
        val base = java.net.URI(baseUrl)
        if (base.toSafeHttpUrl() == null) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Badcat video base URL is not a safe HTTP(S) URL",
            )
        }
        val links = selected.flatMap { fragment ->
            val root = Jsoup.parseBodyFragment(fragment, baseUrl).body()
            root.select("a[href]").mapNotNull { element ->
                val href = element.attr("href").trim()
                val resolved = runCatching {
                    val target = base.resolve(href).normalize()
                    target.takeIf {
                        it.toSafeHttpUrl() != null
                    }?.toSafeHttpUrl()
                }.getOrNull() ?: return@mapNotNull null
                val label = sequenceOf(
                    element.attr("title"),
                    element.attr("aria-label"),
                    element.text(),
                ).map { it.trim() }.firstOrNull(String::isNotEmpty).orEmpty()
                if (label.isBlank()) null else BadcatVideoLink(label, resolved)
            }
        }.distinctBy { it.url }
        EngineResult.Success(links)
    } catch (error: Exception) {
        EngineResult.Failure(
            EngineErrorCode.PARSE,
            "Badcat video link rule could not be evaluated",
            error,
        )
    }
    /**
     * Extract comic page image URLs using the recovered original preference:
     * data-original first, then src. Only absolute HTTP(S) targets are returned.
     */
    fun extractComicImageUrls(
        document: SourceDocument,
        rule: BadcatPpRule,
    ): EngineResult<List<String>> {
        val selected = when (val result = selectElements(document, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return try {
            val base = java.net.URI(document.url)
            if (base.toSafeHttpUrl() == null) {
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Badcat comic image base URL is not a safe HTTP(S) URL",
                )
            }
            val urls = selected.flatMap { fragment ->
                val root = Jsoup.parseBodyFragment(fragment, document.url).body()
                root.select("img[data-original], img[src]").mapNotNull { image ->
                    sequenceOf(image.attr("data-original").trim(), image.attr("src").trim())
                        .filter(String::isNotBlank)
                        .mapNotNull { raw ->
                            runCatching {
                                val target = java.net.URI(document.url).resolve(raw).normalize()
                                target.toSafeHttpUrl()
                            }.getOrNull()
                        }
                        .firstOrNull()
                }
            }.distinct()
            EngineResult.Success(urls)
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Badcat comic image rule could not be evaluated",
                error,
            )
        }
    }

    /**
     * Parses the JSON-array result returned by a trusted, separately sandboxed
     * pageJsForSingleHtml adapter. This method never evaluates PPRule JavaScript.
     * Relative image URLs are resolved against the page URL and unsafe schemes
     * or credential-bearing authorities are discarded.
     */
    fun extractComicImageUrlsFromScriptResult(
        resultJson: String,
        pageUrl: String,
    ): EngineResult<List<String>> {
        if (resultJson.length > MAX_SCRIPT_RESULT_CHARS) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Badcat comic script result exceeds the configured size limit",
            )
        }
        return try {
            val root = JsonParser.parseString(resultJson)
            if (!root.isJsonArray) {
                return EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "Badcat comic script result must be a JSON array",
                )
            }
            val base = java.net.URI(pageUrl)
            if (base.toSafeHttpUrl() == null) {
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Badcat comic script base URL is not a safe HTTP(S) URL",
                )
            }
            val urls = root.asJsonArray.mapNotNull { item ->
                if (!item.isJsonPrimitive || !item.asJsonPrimitive.isString) return@mapNotNull null
                val raw = item.asString.trim()
                if (raw.isEmpty()) return@mapNotNull null
                runCatching {
                    val target = base.resolve(raw).normalize()
                    target.toSafeHttpUrl()
                }.getOrNull()
            }.distinct()
            EngineResult.Success(urls)
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Badcat comic script result could not be parsed",
                error,
            )
        }
    }


    private data class SafeNovelImageUrlOptions(val url: String, val optionSuffix: String)

    /**
     * Legado appends a JSON UrlOption object after ", " on image URLs. Preserve
     * the full object for downstream AnalyzeUrl/image-layout consumers, but reject
     * malformed JSON and non-string click values before URL normalization.
     */
    private fun splitSafeNovelImageUrlOptions(raw: String): SafeNovelImageUrlOptions? {
        val value = raw.trim()
        val match = LEGADO_IMAGE_URL_OPTION_PATTERN.find(value)
            ?: return SafeNovelImageUrlOptions(value, "")
        val url = value.substring(0, match.range.first).trim()
        val suffix = value.substring(match.range.last + 1)
        if (url.isBlank()) return null
        val options = runCatching { JsonParser.parseString(suffix.trim()) }.getOrNull()
            ?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val click = options.get("click")
        if (click != null && !click.isJsonNull &&
            (!click.isJsonPrimitive || !click.asJsonPrimitive.isString)
        ) return null
        for (name in listOf("style", "width", "reviewCount")) {
            val option = options.get(name) ?: continue
            if (!option.isJsonNull &&
                (!option.isJsonPrimitive || (
                    !option.asJsonPrimitive.isString &&
                        !option.asJsonPrimitive.isNumber &&
                        !option.asJsonPrimitive.isBoolean
                    ))
            ) return null
        }
        if (hasUnsupportedImageUrlOptions(options)) return null
        return SafeNovelImageUrlOptions(url, value.substring(match.range.first))
    }

    /**
     * ImageProvider.cacheImage uses AnalyzeUrl.getByteArrayAwait, not the text/WebView
     * response path. Keep only URL options with an actual byte-image owner. In
     * particular, do not silently ignore webView/webJs/bodyJs or unknown future keys.
     */
    private fun hasUnsupportedImageUrlOptions(options: com.google.gson.JsonObject): Boolean {
        val supported = setOf(
            "style", "width", "click", "reviewCount",
            "method", "charset", "headers", "body", "retry", "timeout",
            "followRedirects", "dnsIp", "resolveIp", "js", "origin", "serverID", "type",
        )
        val textOnly = setOf("webView", "webJs", "bodyJs", "webViewDelayTime")
        if (options.entrySet().any { it.key !in supported && it.key !in textOnly }) return true

        fun hasNonBlankString(name: String): Boolean {
            val value = options.get(name) ?: return false
            if (value.isJsonNull) return false
            return !value.isJsonPrimitive || !value.asJsonPrimitive.isString ||
                value.asString.isNotBlank()
        }
        if (listOf("webJs", "bodyJs").any(::hasNonBlankString)) return true

        val webView = options.get("webView")
        val webViewEnabled = when {
            webView == null || webView.isJsonNull -> false
            webView.isJsonPrimitive && webView.asJsonPrimitive.isBoolean -> webView.asBoolean
            webView.isJsonPrimitive && webView.asJsonPrimitive.isString ->
                webView.asString.isNotEmpty() && webView.asString != "false"
            else -> true
        }
        if (webViewEnabled) return true

        val delay = options.get("webViewDelayTime")?.takeUnless { it.isJsonNull }
        if (delay != null) {
            val millis = runCatching { delay.asLong }.getOrNull() ?: return true
            if (millis > 0L) return true
        }

        val methodValue = options.get("method")?.takeUnless { it.isJsonNull }
        val method = methodValue?.takeIf { it.isJsonPrimitive }?.asString
            ?.takeIf(String::isNotBlank)?.uppercase() ?: "GET"
        if (method !in setOf("GET", "POST")) return true
        val body = options.get("body")?.takeUnless { it.isJsonNull }
        val hasBody = body != null && (!body.isJsonPrimitive ||
            (body.asJsonPrimitive.isString && body.asString.isNotEmpty()) ||
            !body.asJsonPrimitive.isString)
        if (hasBody && method != "POST") return true
        return false
    }

    private val LEGADO_IMAGE_URL_OPTION_PATTERN = Regex("""\s*,\s*(?=\{)""")

    private fun resolveSafeNovelImageUrl(base: java.net.URI, raw: String): String? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        if (value.startsWith("data:", ignoreCase = true)) {
            val match = SAFE_INLINE_IMAGE_DATA_URL.matchEntire(value) ?: return null
            if (value.length > MAX_INLINE_IMAGE_DATA_URL_CHARS) return null
            val decoded = runCatching {
                java.util.Base64.getDecoder().decode(match.groupValues[1])
            }.getOrNull() ?: return null
            return value.takeIf { decoded.isNotEmpty() && decoded.size <= MAX_INLINE_IMAGE_DATA_BYTES }
        }
        return runCatching {
            base.resolve(value).normalize().toSafeHttpUrl()
        }.getOrNull()
    }

    /** Canonicalizes the case-insensitive URI scheme while rejecting unsafe authorities. */
    private fun java.net.URI.toSafeHttpUrl(): String? {
        val normalizedScheme = scheme?.lowercase() ?: return null
        if (normalizedScheme != "http" && normalizedScheme != "https") return null
        if (host.isNullOrBlank() || userInfo != null) return null
        val serialized = toASCIIString()
        return "$normalizedScheme:${serialized.substringAfter(':')}"
    }

    private val SAFE_INLINE_IMAGE_DATA_URL =
        Regex("^data:image/(?:png|jpeg|gif|webp|avif);base64,([A-Za-z0-9+/]+={0,2})$", RegexOption.IGNORE_CASE)
    private const val MAX_INLINE_IMAGE_DATA_BYTES = 2 * 1024 * 1024
    private const val MAX_INLINE_IMAGE_DATA_URL_CHARS = 3 * MAX_INLINE_IMAGE_DATA_BYTES / 2

    const val MAX_SCRIPT_RESULT_CHARS = 2 * 1024 * 1024

    /**
     * Applies the verified chapterIsReverse flag to an already-extracted
     * chapter/list sequence. This is deliberately separate from element
     * selection so callers cannot accidentally reverse comic pages or video
     * episodes whose ordering contract has not been recovered.
     */
    fun applyChapterListOrder(
        chapters: List<String>,
        rule: BadcatPpRule,
    ): List<String> = if (rule.chapterIsReverse) chapters.asReversed() else chapters


}
