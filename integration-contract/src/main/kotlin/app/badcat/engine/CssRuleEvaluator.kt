package app.badcat.engine

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import org.jsoup.parser.Tag
import org.jsoup.parser.TagSet
import org.jsoup.select.Collector
import org.jsoup.select.Evaluator

/**
 * A bounded Legado CSS selector evaluator.
 *
 * Supports @CSS: rules and CSS selectors followed by @text, @textNodes, @ownText, @html, @all,
 * literal attribute suffixes (including href/src), default-mode chained selector steps,
 * and top-level &&, || and %% operators. It does not implement the full RuleAnalyzer grammar,
 * all ElementsSingle filters, XPath, JSONPath, regex suffixes or JavaScript.
 */
object CssRuleEvaluator {

    fun evaluate(
        document: SourceDocument,
        expression: String,
        resolveUrls: Boolean = true,
        sourceRuleSemantics: Boolean = false,
    ): EngineResult<List<String>> = evaluateFromPayload(
        payload = document.body,
        expression = expression,
        baseUri = document.url,
        resolveUrls = resolveUrls,
        sourceRuleSemantics = sourceRuleSemantics,
    )

    /** Preserve AnalyzeByJSoup.parse(Any) Element/JXNode context across SourceRule stages. */
    fun evaluateFromPayload(
        payload: Any?,
        expression: String,
        baseUri: String? = null,
        resolveUrls: Boolean = true,
        sourceRuleSemantics: Boolean = false,
    ): EngineResult<List<String>> {
        val root = try {
            when (payload) {
                is Element -> payload
                is org.seimicrawler.xpath.JXNode ->
                    if (payload.isElement) payload.asElement() else parsePayloadRoot(payload.toString(), baseUri)
                else -> parsePayloadRoot(payload?.toString() ?: "null", baseUri)
            }
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "CSS typed payload could not be parsed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
        return evaluateFromRoot(root, expression, resolveUrls, sourceRuleSemantics)
    }

    private fun evaluateFromRoot(
        root: Element,
        expression: String,
        resolveUrls: Boolean,
        sourceRuleSemantics: Boolean,
    ): EngineResult<List<String>> {
        val rawRule = if (sourceRuleSemantics) expression else expression.trim()
        val explicitCss = rawRule.startsWith("@CSS:", ignoreCase = true)
        val rule = when {
            explicitCss -> if (sourceRuleSemantics) rawRule.substring(5) else rawRule.substring(5).trim()
            rawRule.startsWith("@@") -> rawRule.dropWhile { it == '@' || it < '!' }
            else -> normalizeLegacyRootMarker(rawRule)
        }
        if (rule.isEmpty()) {
            return when {
                rawRule.isEmpty() && sourceRuleSemantics -> EngineResult.Success(emptyList())
                explicitCss && sourceRuleSemantics -> EngineResult.Success(listOf(root.data()))
                sourceRuleSemantics -> EngineResult.Success(emptyList())
                else -> EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "CSS rule is blank")
            }
        }
        return try {
            RuleCombinationEvaluator.evaluateSplitResult(
                expression = rule,
                failOnOrBranchError = true,
            ) { part ->
                evaluateSingle(
                    root,
                    part,
                    allowChainedSelectors = !explicitCss,
                    resolveUrls = resolveUrls,
                    sourceRuleSemantics = sourceRuleSemantics,
                    explicitCss = explicitCss,
                )
            }
        } catch (error: Error) {
            EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Malformed CSS selector group: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "CSS rule evaluation failed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    /**
     * Select element nodes for collection fields such as bookList/chapterList.
     * Unlike scalar @html/@all extraction, collection parsing must retain one
     * HTML fragment per matched node so callers can evaluate each item in isolation.
     */
    /** Select native Jsoup Element nodes for the typed AnalyzeRule collection pipeline. */
    internal fun evaluateElementNodes(
        document: SourceDocument,
        expression: String,
    ): EngineResult<List<Element>> =
        evaluateElementNodesFromRoot(Jsoup.parse(document.body, document.url), expression)

    /**
     * Consume a preceding AnalyzeRule stage's native payload. Element and
     * Element-backed JXNode inputs retain their node identity; other payloads
     * follow the pinned AnalyzeByJSoup toString()-then-parse behavior.
     */
    fun evaluateElementNodesFromPayload(
        payload: Any?,
        expression: String,
    ): EngineResult<List<Element>> {
        val root = try {
            when (payload) {
                is Element -> payload
                is org.seimicrawler.xpath.JXNode ->
                    if (payload.isElement) payload.asElement() else parsePayloadRoot(payload.toString())
                else -> parsePayloadRoot(payload.toString())
            }
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "CSS typed payload could not be parsed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
        return evaluateElementNodesFromRoot(root, expression)
    }

    private fun parsePayloadRoot(source: String, baseUri: String? = null): Element {
        if (source.startsWith("<?xml", ignoreCase = true)) {
            runCatching { Jsoup.parse(source, baseUri.orEmpty(), Parser.xmlParser()) }
                .getOrNull()
                ?.let { return it }
        }
        // Match pinned SourceHtmlParser: legacy book sources rely on HTML
        // non-void tags such as <a/> closing immediately rather than nesting
        // following text/anchors inside the previous element.
        val tags = TagSet.Html().onNewTag { tag ->
            if (tag.namespace() == Parser.NamespaceHtml) tag.set(Tag.SelfClose)
        }
        return Jsoup.parse(source, baseUri.orEmpty(), Parser.htmlParser().tagSet(tags))
    }

    private fun evaluateElementNodesFromRoot(
        root: Element,
        expression: String,
    ): EngineResult<List<Element>> {
        // SourceRule.getElements preserves non-ASCII whitespace; the
        // ElementsSingle stage later trims only ASCII characters <= ' '.
        val rawRule = expression
        val explicitCss = rawRule.startsWith("@CSS:", ignoreCase = true)
        val forcedDefaultCss = rawRule.startsWith("@@")
        val rule = when {
            explicitCss -> rawRule.substring(5).trim { it <= ' ' }
            forcedDefaultCss -> rawRule.dropWhile { it == '@' || it < '!' }
            else -> normalizeLegacyRootMarker(rawRule)
        }
        if (rule.isEmpty()) {
            return when {
                rawRule.isEmpty() -> EngineResult.Success(emptyList())
                forcedDefaultCss -> EngineResult.Success(root.children().toList())
                explicitCss -> runCatching { root.select(rule).toList() }
                    .fold(
                        onSuccess = { EngineResult.Success(it) },
                        onFailure = {
                            EngineResult.Failure(
                                EngineErrorCode.PARSE,
                                "CSS collection selection failed: " + (it.message ?: it::class.java.simpleName),
                                it,
                            )
                        },
                    )
                else -> EngineResult.Success(root.children().toList())
            }
        }
        return try {
            RuleCombinationEvaluator.evaluateSplitResult(
                expression = rule,
                failOnOrBranchError = true,
            ) { rawPart ->
                val part = if (explicitCss) rawPart else normalizeLegacyRootMarker(
                    rawPart,
                    preserveForcedCssMarker = false,
                )
                if (part.isEmpty()) return@evaluateSplitResult EngineResult.Success(emptyList())
                try {
                    val selected: List<Element> = if (explicitCss) {
                        // Upstream AnalyzeByJSoup.getElements() sends the entire
                        // outer explicit-CSS rule directly to Jsoup. Inner
                        // branches do not create another SourceRule declaration.
                        root.select(part).toList()
                    } else {
                        // getElements does not use getResultLast's scalar @suffix
                        // extraction. Every @-separated part remains an element-selection
                        // stage, including names such as text, href and attr(data-id).
                        val selectorSteps = splitRuleChain(part)
                        if (selectorSteps.isEmpty()) return@evaluateSplitResult EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Unsupported CSS collection rule: $part",
                        )
                        var current: List<Element> = listOf(root)
                        for (step in selectorSteps) {
                            if (step.isEmpty()) {
                                current = emptyList()
                                break
                            }
                            val indexedRule = LegadoElementIndex.parse(step)
                            val selector = indexedRule?.selector ?: step
                            val matched = current.flatMap { parent -> selectLegadoStep(parent, selector) }
                            current = if (indexedRule == null) matched
                                else LegadoElementIndex.apply(matched, indexedRule)
                            if (current.isEmpty()) break
                        }
                        current
                    }
                    EngineResult.Success(selected)
                } catch (error: Exception) {
                    EngineResult.Failure(
                        EngineErrorCode.PARSE,
                        "CSS collection selection failed: ${error.message ?: error::class.java.simpleName}",
                        error,
                    )
                }
            }
        } catch (error: Error) {
            EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Malformed CSS collection selector group: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "CSS collection rule evaluation failed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    /** Compatibility adapter for existing callers that require serialized HTML fragments. */
    internal fun evaluateElements(
        document: SourceDocument,
        expression: String,
    ): EngineResult<List<String>> =
        when (val nodes = evaluateElementNodes(document, expression)) {
            is EngineResult.Failure -> nodes
            is EngineResult.Success -> EngineResult.Success(nodes.value.map { it.outerHtml() })
        }

    /**
     * Legado's default JSoup selector grammar permits a leading '@' before
     * the selector itself (for example @.w_txt li.4@textNodes). It is a
     * selector-mode marker, not a JavaScript prefix. Keep explicit parser
     * directives and the forced-CSS @@ form untouched.
     */
    private fun normalizeLegacyRootMarker(
        rule: String,
        preserveForcedCssMarker: Boolean = true,
    ): String {
        val reserved = buildList {
            if (preserveForcedCssMarker) add("@@")
            addAll(listOf("@css:", "@xpath:", "@json:", "@jsonpath:", "@regex:", "@js:"))
        }
        // RuleAnalyzer.trim() always removes leading ASCII control/space
        // before inspecting legacy @ markers, but never trims the branch tail.
        val leadingTrimmed = rule.dropWhile { it < '!' }
        return if (leadingTrimmed.startsWith("@") &&
            reserved.none { leadingTrimmed.startsWith(it, ignoreCase = true) }
        ) {
            leadingTrimmed.dropWhile { it == '@' || it < '!' }
        } else {
            leadingTrimmed
        }
    }

    private fun evaluateSingle(
        root: Element,
        expression: String,
        allowChainedSelectors: Boolean,
        resolveUrls: Boolean,
        sourceRuleSemantics: Boolean,
        explicitCss: Boolean,
    ): EngineResult<List<String>> {
        val branchExpression = if (explicitCss) expression else normalizeLegacyRootMarker(
            expression,
            preserveForcedCssMarker = false,
        )
        if (branchExpression.isEmpty()) return EngineResult.Success(emptyList())
        val chain = splitRuleChain(branchExpression)
        if (allowChainedSelectors && chain.size >= 2 && chain.first().isNotBlank()) {
            return evaluateChained(
                root,
                chain,
                branchExpression,
                resolveUrls,
                sourceRuleSemantics,
            )
        }

        val parsed = parseExpression(branchExpression, explicitCss)
            ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Unsupported CSS rule expression: $expression",
            )
        val hasSourceRuleSuffix = if (explicitCss) {
            branchExpression.lastIndexOf('@') >= 0
        } else {
            findSuffixMarker(branchExpression) >= 0
        }
        if (sourceRuleSemantics && !hasSourceRuleSuffix && explicitCss) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Explicit @CSS SourceRule requires a final value suffix",
            )
        }

        return runCatching {
            val doc = root
            // getResultList() starts with the current root and only runs selector
            // stages before the final @-separated token. With no suffix stage,
            // RuleAnalyzer.trim() leaves a root-level getResultLast() token:
            // special modes read the root; every other token is a literal attribute.
            val rootValueMode = if (sourceRuleSemantics && !hasSourceRuleSuffix && !explicitCss) {
                parseRootValueMode(branchExpression)
            } else {
                null
            }
            // Do not parse a root-level attribute token as an ElementsSingle index.
            // Index syntax belongs only to selector stages before getResultLast().
            val indexedRule = if (allowChainedSelectors && rootValueMode == null) {
                LegadoElementIndex.parse(parsed.selector)
            } else {
                null
            }
            val selector = indexedRule?.selector ?: parsed.selector
            val selected = if (rootValueMode != null) {
                listOf(doc)
            } else if (allowChainedSelectors) {
                selectLegadoStep(doc, selector)
            } else {
                doc.select(selector).toList()
            }
            val elements = if (indexedRule == null || rootValueMode != null) {
                selected
            } else {
                LegadoElementIndex.apply(selected, indexedRule)
            }
            val parsedValueMode = parsed.valueMode to parsed.attribute
            val sourceRuleValueMode = if (sourceRuleSemantics) {
                normalizeSourceRuleValueMode(parsedValueMode)
            } else {
                parsedValueMode
            }
            val effectiveValue = rootValueMode
                ?: (if (sourceRuleSemantics && !hasSourceRuleSuffix) {
                    parseRootValueMode(branchExpression)
                } else {
                    sourceRuleValueMode
                })
                ?: return@runCatching EngineResult.Success(emptyList())
            val values = when (effectiveValue.first) {
                ValueMode.ALL -> {
                    val html = elements.joinToString(separator = "") { it.outerHtml() }
                    if (sourceRuleSemantics) listOf(html) else listOf(html).filter(String::isNotEmpty)
                }
                ValueMode.HTML -> {
                    elements.forEach { it.select("script, style").remove() }
                    listOf(elements.joinToString(separator = "") { it.outerHtml() })
                        .filter(String::isNotEmpty)
                }
                ValueMode.ATTRIBUTE, ValueMode.HREF, ValueMode.SRC ->
                    elements.map { extract(it, effectiveValue.first, effectiveValue.second, resolveUrls) }
                        .filter(String::isNotBlank)
                        .distinct()
                else -> elements.map { extract(it, effectiveValue.first, effectiveValue.second, resolveUrls) }
                    .filter(String::isNotEmpty)
            }
            EngineResult.Success(values)
        }.getOrElse {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "CSS selector evaluation failed: ${it.message ?: it::class.java.simpleName}",
                it,
            )
        }
    }

    /**
     * Default-mode Legado rules may chain selector steps with '@', for example
     * div.book@a.0@href. Each intermediate step selects descendants and applies
     * the same bounded ElementsSingle index suffix used by collection rules.
     * Explicit @CSS: rules intentionally keep their direct-selector behavior.
     */
    private fun evaluateChained(
        root: Element,
        parts: List<String>,
        original: String,
        resolveUrls: Boolean,
        sourceRuleSemantics: Boolean,
    ): EngineResult<List<String>> = runCatching {
        var elements: List<Element> = listOf(root)
        for (step in parts.dropLast(1)) {
            if (step.isEmpty()) {
                elements = emptyList()
                break
            }
            val indexRule = LegadoElementIndex.parse(step)
            val selector = indexRule?.selector ?: step
            elements = elements.flatMap { parent ->
                val matched = selectLegadoStep(parent, selector)
                if (indexRule == null) matched else LegadoElementIndex.apply(matched, indexRule)
            }
            if (elements.isEmpty()) break
        }
        // getResultList() returns null before getResultLast() when an intermediate
        // selector stage produces no elements. In particular, default @all must
        // not manufacture a one-item list containing an empty string.
        if (elements.isEmpty()) return EngineResult.Success(emptyList())
        if (parts.last().isEmpty()) return EngineResult.Success(emptyList())
        val parsedValueMode = parseValueMode(parts.last())
            ?: throw IllegalArgumentException("Unsupported CSS value suffix: ${parts.last()}")
        val (mode, attribute) = if (sourceRuleSemantics) {
            normalizeSourceRuleValueMode(parsedValueMode)
        } else {
            parsedValueMode
        }
        val values = when (mode) {
            ValueMode.ATTRIBUTE, ValueMode.HREF, ValueMode.SRC ->
                elements.map { extract(it, mode, attribute, resolveUrls) }
                    .filter(String::isNotBlank)
                    .distinct()
            ValueMode.HTML -> {
                elements.forEach { it.select("script, style").remove() }
                listOf(elements.joinToString(separator = "") { it.outerHtml() })
                    .filter(String::isNotEmpty)
            }
            ValueMode.ALL -> {
                val html = elements.joinToString(separator = "") { it.outerHtml() }
                if (sourceRuleSemantics) listOf(html) else listOf(html).filter(String::isNotEmpty)
            }
            else -> elements.map { extract(it, mode, attribute, resolveUrls) }.filter(String::isNotEmpty)
        }
        EngineResult.Success(values)
    }.getOrElse {
        EngineResult.Failure(
            EngineErrorCode.PARSE,
            "Legado chained CSS rule failed ($original): ${it.message ?: it::class.java.simpleName}",
            it,
        )
    }

    /**
     * Legado's default JSoup mode accepts legacy selector heads in addition to
     * CSS: children, class.name, tag.name, id.name and text.value.
     */
    private fun selectLegadoStep(parent: Element, selector: String): List<Element> {
        val value = selector.trim { it <= ' ' }
        if (value.isEmpty()) return parent.children().toList()
        // Upstream ElementsSingle splits the legacy head on literal dots and
        // dispatches only rules[0]/rules[1] for these special selector types.
        val rules = value.split(".")
        val type = rules[0]
        return when (type) {
            "children" -> parent.children().toList()
            // Pinned ElementsSingle directly indexes rules[1] for these legacy
            // heads. A bare "text"/"class"/"tag"/"id" therefore fails instead
            // of silently becoming an empty result.
            "class" -> parent.getElementsByClass(rules[1]).toList()
            "tag" -> parent.getElementsByTag(rules[1]).toList()
            "id" -> Collector.collect(Evaluator.Id(rules[1]), parent).toList()
            "text" -> parent.getElementsContainingOwnText(rules[1]).toList()
            else -> parent.select(value).toList()
        }
    }

    /** Splits '@' only outside CSS attribute brackets, parentheses and quotes. */
    /** Port RuleAnalyzer.splitRule("@"): locate @ first, then balance only a
     * preceding selector group. Top-level escapes/quotes are not special. */
    private fun splitRuleChain(expression: String): List<String> {
        val parts = ArrayList<String>()
        var segmentStart = 0
        var scanFrom = 0
        while (scanFrom < expression.length) {
            val delimiterAt = expression.indexOf('@', scanFrom)
            if (delimiterAt < 0) break

            val bracketAt = expression.indexOf('[', scanFrom)
                .takeIf { it >= 0 && it < delimiterAt }
            val parenthesisAt = expression.indexOf('(', scanFrom)
                .takeIf { it >= 0 && it < delimiterAt }
            val selectorAt = listOfNotNull(bracketAt, parenthesisAt).minOrNull()

            if (selectorAt == null) {
                parts += expression.substring(segmentStart, delimiterAt)
                segmentStart = delimiterAt + 1
                scanFrom = segmentStart
            } else {
                val open = expression[selectorAt]
                val close = if (open == '[') ']' else ')'
                val groupEnd = findBalancedRuleGroupEnd(expression, selectorAt, open, close)
                if (groupEnd < 0) throw Error("Unclosed selector group before @ rule separator")
                scanFrom = groupEnd + 1
            }
        }
        if (parts.isEmpty()) return listOf(expression)
        parts += expression.substring(segmentStart)
        return parts
    }

    /** Mirrors RuleAnalyzer.chompRuleBalanced(open, close), not a generic bracket stack. */
    private fun findBalancedRuleGroupEnd(
        expression: String,
        openIndex: Int,
        open: Char,
        close: Char,
    ): Int {
        var depth = 0
        var quote: Char? = null
        var index = openIndex
        while (index < expression.length) {
            val char = expression[index]
            if (quote != null) {
                if (char == quote) quote = null
                index++
                continue
            }
            when {
                char == '"' || char == '\'' -> { quote = char; index++ }
                char == '\\' -> index = (index + 2).coerceAtMost(expression.length)
                char == open -> { depth++; index++ }
                char == close -> {
                    depth--
                    if (depth <= 0) return index
                    index++
                }
                else -> index++
            }
        }
        return -1
    }


    /** Root getResultLast() treats only its five named modes specially; href/src are attributes here. */
    private fun parseRootValueMode(value: String): Pair<ValueMode, String?>? = when (value) {
        "text" -> ValueMode.TEXT to null
        "textNodes" -> ValueMode.TEXT_NODES to null
        "ownText" -> ValueMode.OWN_TEXT to null
        "html" -> ValueMode.HTML to null
        "all" -> ValueMode.ALL to null
        else -> value.takeIf(String::isNotEmpty)?.let { ValueMode.ATTRIBUTE to it }
    }

    private fun parseValueMode(suffix: String): Pair<ValueMode, String?>? {
        val value = suffix
        return when {
            value == "text" -> ValueMode.TEXT to null
            value == "textNodes" -> ValueMode.TEXT_NODES to null
            value == "ownText" -> ValueMode.OWN_TEXT to null
            value == "html" -> ValueMode.HTML to null
            value == "all" -> ValueMode.ALL to null
            value == "href" -> ValueMode.HREF to null
            value == "src" -> ValueMode.SRC to null
            value.isNotEmpty() -> ValueMode.ATTRIBUTE to value
            else -> null
        }
    }

    /** AnalyzeByJSoup.getResultLast() returns href/src suffixes as raw attributes. */
    private fun normalizeSourceRuleValueMode(
        value: Pair<ValueMode, String?>,
    ): Pair<ValueMode, String?> = when (value.first) {
        ValueMode.HREF -> ValueMode.ATTRIBUTE to "href"
        ValueMode.SRC -> ValueMode.ATTRIBUTE to "src"
        else -> value
    }

    private data class ParsedExpression(
        val selector: String,
        val valueMode: ValueMode,
        val attribute: String? = null,
    )

    private enum class ValueMode { TEXT, TEXT_NODES, OWN_TEXT, HTML, ALL, HREF, SRC, ATTRIBUTE }

    private fun findSuffixMarker(expression: String): Int {
        var quote: Char? = null
        var escaped = false
        var bracketDepth = 0
        var parenthesisDepth = 0
        var marker = -1

        expression.forEachIndexed { index, char ->
            if (escaped) {
                escaped = false
                return@forEachIndexed
            }
            if (char == '\\') {
                escaped = true
                return@forEachIndexed
            }
            if (quote != null) {
                if (char == quote) quote = null
                return@forEachIndexed
            }
            when {
                char == 39.toChar() || char == '"' -> quote = char
                char == '[' -> bracketDepth++
                char == ']' -> if (bracketDepth > 0) bracketDepth--
                char == '(' -> parenthesisDepth++
                char == ')' -> if (parenthesisDepth > 0) parenthesisDepth--
                char == '@' && bracketDepth == 0 && parenthesisDepth == 0 -> marker = index
            }
        }
        return marker
    }

    private fun parseExpression(expression: String, explicitCss: Boolean): ParsedExpression? {
        // AnalyzeByJSoup's explicit @CSS scalar path uses lastIndexOf('@')
        // directly; default mode reaches this fallback only after RuleAnalyzer
        // splitRule("@") found no top-level suffix separator.
        val marker = if (explicitCss) expression.lastIndexOf('@') else findSuffixMarker(expression)
        if (marker < 0) {
            return ParsedExpression(expression, ValueMode.TEXT)
        }

        val selector = if (explicitCss) expression.substring(0, marker) else expression.substring(0, marker).trim()
        val suffix = expression.substring(marker + 1)
        if (selector.isEmpty()) {
            val rootAttribute = suffix.takeIf(String::isNotEmpty) ?: return null
            return ParsedExpression("", ValueMode.ATTRIBUTE, rootAttribute)
        }

        return when {
            suffix == "text" ->
                ParsedExpression(selector, ValueMode.TEXT)
            suffix == "textNodes" ->
                ParsedExpression(selector, ValueMode.TEXT_NODES)
            suffix == "ownText" ->
                ParsedExpression(selector, ValueMode.OWN_TEXT)
            suffix == "html" ->
                ParsedExpression(selector, ValueMode.HTML)
            suffix == "all" ->
                ParsedExpression(selector, ValueMode.ALL)
            suffix == "href" ->
                ParsedExpression(selector, ValueMode.HREF)
            suffix == "src" ->
                ParsedExpression(selector, ValueMode.SRC)
            suffix.isNotEmpty() ->
                ParsedExpression(selector, ValueMode.ATTRIBUTE, suffix)
            else -> null
        }
    }

    private fun extract(
        element: Element,
        mode: ValueMode,
        attribute: String?,
        resolveUrls: Boolean,
    ): String = when (mode) {
        ValueMode.TEXT -> element.text()
        ValueMode.TEXT_NODES -> element.textNodes().map { it.text().trim { char -> char <= ' ' } }.filter(String::isNotEmpty).joinToString("\n")
        ValueMode.OWN_TEXT -> element.ownText()
        ValueMode.HTML -> element.html()
        ValueMode.ALL -> element.outerHtml()
        ValueMode.HREF -> if (resolveUrls) element.absUrl("href").ifEmpty { element.attr("href") } else element.attr("href")
        ValueMode.SRC -> if (resolveUrls) element.absUrl("src").ifEmpty { element.attr("src") } else element.attr("src")
        ValueMode.ATTRIBUTE -> element.attr(attribute.orEmpty())
    }
}
