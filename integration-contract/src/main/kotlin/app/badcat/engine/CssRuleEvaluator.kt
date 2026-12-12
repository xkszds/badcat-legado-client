package app.badcat.engine

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.select.Collector
import org.jsoup.select.Evaluator

/**
 * A bounded Legado CSS selector evaluator.
 *
 * Supports @CSS: rules and CSS selectors followed by @text, @textNodes, @ownText, @html, @all,
 * direct attribute suffixes, @href, @src, @tag or @attr(name), default-mode chained selector steps,
 * and top-level &&, || and %% operators. It does not implement the full RuleAnalyzer grammar,
 * all ElementsSingle filters, XPath, JSONPath, regex suffixes or JavaScript.
 */
object CssRuleEvaluator {

    fun evaluate(
        document: SourceDocument,
        expression: String,
        resolveUrls: Boolean = true,
        sourceRuleSemantics: Boolean = false,
    ): EngineResult<List<String>> {
        val rawRule = expression.trim()
        val explicitCss = rawRule.startsWith("@CSS:", ignoreCase = true)
        val rule = when {
            explicitCss -> rawRule.substring(5).trim()
            rawRule.startsWith("@@") -> rawRule.dropWhile { it == '@' || it < '!' }
            else -> normalizeLegacyRootMarker(rawRule)
        }
        if (rule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "CSS rule is blank")
        }
        return runCatching {
            val outerSplit = RuleExpressionTokenizer.splitByFirstTopLevelOperator(rule)
            var firstFailure: EngineResult.Failure? = null
            val combined = RuleCombinationEvaluator.evaluateNested(rule) { part ->
                when (val result = evaluateSingle(
                    document,
                    part,
                    allowChainedSelectors = !explicitCss,
                    resolveUrls = resolveUrls,
                    sourceRuleSemantics = sourceRuleSemantics,
                    explicitCss = explicitCss,
                )) {
                    is EngineResult.Success -> result.value
                    is EngineResult.Failure -> {
                        if (firstFailure == null) firstFailure = result
                        emptyList()
                    }
                }
            }

            val operator = outerSplit.operator
            if (firstFailure != null && (operator != "||" || combined.isEmpty())) {
                firstFailure!!
            } else {
                EngineResult.Success(combined)
            }
        }.getOrElse {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "CSS rule evaluation failed: ${it.message ?: it::class.java.simpleName}",
                it,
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

    private fun parsePayloadRoot(source: String): Element =
        if (source.startsWith("<?xml", ignoreCase = true)) {
            Jsoup.parse(source, org.jsoup.parser.Parser.xmlParser())
        } else {
            Jsoup.parse(source)
        }

    private fun evaluateElementNodesFromRoot(
        root: Element,
        expression: String,
    ): EngineResult<List<Element>> {
        val rawRule = expression.trim()
        val explicitCss = rawRule.startsWith("@CSS:", ignoreCase = true)
        val forcedDefaultCss = rawRule.startsWith("@@")
        val rule = when {
            explicitCss -> rawRule.substring(5).trim()
            forcedDefaultCss -> rawRule.dropWhile { it == '@' || it < '!' }
            else -> normalizeLegacyRootMarker(rawRule)
        }
        if (rule.isEmpty()) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "CSS rule is blank")
        return try {
            RuleCombinationEvaluator.evaluateNestedResult(rule) { rawPart ->
                // AnalyzeByJSoup.getElements() creates a nested SourceRule for
                // each combination branch. In default mode that nested rule may
                // independently consume @CSS:, unlike scalar getStringList(),
                // which parses only its one outer SourceRule.
                val branchExplicitCss = explicitCss ||
                    (!explicitCss && rawPart.trim().startsWith("@CSS:", ignoreCase = true))
                val part = when {
                    explicitCss -> rawPart
                    branchExplicitCss -> rawPart.trim().substring(5).trim()
                    else -> normalizeLegacyRootMarker(
                        rawPart,
                        preserveForcedCssMarker = false,
                    )
                }
                if (part.isEmpty()) return@evaluateNestedResult EngineResult.Success(emptyList())
                try {
                    val selected: List<Element> = if (branchExplicitCss) {
                        // Explicit CSS branches use Jsoup directly and bypass
                        // ElementsSingle indexing/chained selector extraction.
                        root.select(part).toList()
                    } else {
                        val chain = splitRuleChain(part)
                        val selectorSteps = if (chain.lastOrNull()?.let(::isCollectionValueSuffix) == true) {
                            chain.dropLast(1)
                        } else {
                            chain
                        }
                        if (selectorSteps.isEmpty()) return@evaluateNestedResult EngineResult.Failure(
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
        val rootAttributeSuffix = rule.removePrefix("@").trim().let { suffix ->
            suffix.matches(Regex("[A-Za-z_:][A-Za-z0-9_.:-]*")) ||
                (suffix.startsWith("attr(", ignoreCase = true) && suffix.endsWith(")"))
        }
        return if (rule.startsWith("@") &&
            reserved.none { rule.startsWith(it, ignoreCase = true) } &&
            !rootAttributeSuffix
        ) {
            // Match RuleAnalyzer.trim(): consume every leading @ and ASCII
            // control/space character, not only one marker.
            rule.dropWhile { it == '@' || it < '!' }
        } else {
            rule
        }
    }

    private fun evaluateSingle(
        document: SourceDocument,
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
            return evaluateChained(document, chain, branchExpression, resolveUrls)
        }

        val parsed = parseExpression(branchExpression)
            ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Unsupported CSS rule expression: $expression",
            )
        if (sourceRuleSemantics && findSuffixMarker(branchExpression) < 0) {
            return if (explicitCss) {
                EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Explicit @CSS SourceRule requires a final value suffix",
                )
            } else {
                EngineResult.Success(emptyList())
            }
        }

        return runCatching {
            val doc = Jsoup.parse(document.body, document.url)
            // Legado's default-mode ElementsSingle index suffix is part of the
            // selector head (for example ".w_txt li.4@textNodes"), not a CSS
            // class named "4". Apply it before extracting text/attributes.
            val indexedRule = if (allowChainedSelectors) LegadoElementIndex.parse(parsed.selector) else null
            val selector = indexedRule?.selector ?: parsed.selector
            val selected = if (selector.isBlank() && parsed.valueMode == ValueMode.ATTRIBUTE) {
                // TOC item rules are evaluated against an isolated record fragment.
                // A leading @attr(name) (or @name) reads the current record element,
                // rather than selecting a descendant element first.
                doc.body().children().firstOrNull()?.let(::listOf).orEmpty()
            } else if (allowChainedSelectors) {
                selectLegadoStep(doc, selector)
            } else {
                doc.select(selector).toList()
            }
            val elements = if (indexedRule == null) selected else LegadoElementIndex.apply(selected, indexedRule)
            val values = when (parsed.valueMode) {
                ValueMode.ALL -> listOf(elements.joinToString(separator = "") { it.outerHtml() })
                    .filter(String::isNotEmpty)
                ValueMode.HTML -> {
                    elements.forEach { it.select("script, style").remove() }
                    listOf(elements.joinToString(separator = "") { it.outerHtml() })
                        .filter(String::isNotEmpty)
                }
                ValueMode.ATTRIBUTE, ValueMode.HREF, ValueMode.SRC ->
                    elements.map { extract(it, parsed.valueMode, parsed.attribute, resolveUrls) }
                        .filter(String::isNotBlank)
                        .distinct()
                else -> elements.map { extract(it, parsed.valueMode, parsed.attribute, resolveUrls) }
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
        document: SourceDocument,
        parts: List<String>,
        original: String,
        resolveUrls: Boolean,
    ): EngineResult<List<String>> = runCatching {
        val root = Jsoup.parse(document.body, document.url)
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
        if (parts.last().isEmpty()) return EngineResult.Success(emptyList())
        val (mode, attribute) = parseValueMode(parts.last())
            ?: throw IllegalArgumentException("Unsupported CSS value suffix: ${parts.last()}")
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
            ValueMode.ALL -> listOf(elements.joinToString(separator = "") { it.outerHtml() })
                .filter(String::isNotEmpty)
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
        val value = selector.trim()
        if (value.isEmpty()) return parent.children().toList()
        // Upstream ElementsSingle splits the legacy head on literal dots and
        // dispatches only rules[0]/rules[1] for these special selector types.
        val rules = value.split(".")
        val type = rules[0]
        val argument = rules.getOrNull(1).orEmpty()
        return when (type) {
            "children" -> parent.children().toList()
            "class" -> if (argument.isNotBlank()) parent.getElementsByClass(argument).toList() else emptyList()
            "tag" -> if (argument.isNotBlank()) parent.getElementsByTag(argument).toList() else emptyList()
            "id" -> if (argument.isNotBlank()) Collector.collect(Evaluator.Id(argument), parent).toList() else emptyList()
            "text" -> if (argument.isNotBlank()) parent.getElementsContainingOwnText(argument).toList() else emptyList()
            else -> parent.select(value).toList()
        }
    }

    /** Splits '@' only outside CSS attribute brackets, parentheses and quotes. */
    private fun splitRuleChain(expression: String): List<String> {
        val parts = ArrayList<String>()
        var quote: Char? = null
        var escaped = false
        var bracketDepth = 0
        var parenthesisDepth = 0
        var start = 0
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
                char == '@' && bracketDepth == 0 && parenthesisDepth == 0 -> {
                    parts += expression.substring(start, index).trim()
                    start = index + 1
                }
            }
        }
        if (start > 0) parts += expression.substring(start).trim()
        return if (parts.isEmpty()) listOf(expression.trim()) else parts
    }

    /**
     * A collection selector step such as "tag.li" or "div.book" must not be
     * mistaken for an attribute extraction suffix. Attribute names in Legado's
     * final @suffix form do not contain selector separators.
     */
    private fun isCollectionValueSuffix(value: String): Boolean {
        val suffix = value.trim()
        if (suffix.equals("text", true) || suffix.equals("textNodes", true) ||
            suffix.equals("ownText", true) || suffix.equals("html", true) ||
            suffix.equals("all", true) || suffix.equals("href", true) ||
            suffix.equals("src", true) || suffix.equals("tag", true)
        ) return true
        if (suffix.startsWith("attr(", true) && suffix.endsWith(")")) return true
        // Do not classify bare selector steps like "a", "li" or "title" as
        // arbitrary attributes here. Collection roots are element selectors;
        // only explicit extraction modes are stripped at this boundary.
        return false
    }

    private fun parseValueMode(suffix: String): Pair<ValueMode, String?>? {
        val value = suffix.trim()
        return when {
            value.equals("text", ignoreCase = true) -> ValueMode.TEXT to null
            value.equals("textNodes", ignoreCase = true) -> ValueMode.TEXT_NODES to null
            value.equals("ownText", ignoreCase = true) -> ValueMode.OWN_TEXT to null
            value.equals("html", ignoreCase = true) -> ValueMode.HTML to null
            value.equals("all", ignoreCase = true) -> ValueMode.ALL to null
            value.equals("href", ignoreCase = true) -> ValueMode.HREF to null
            value.equals("src", ignoreCase = true) -> ValueMode.SRC to null
            value.equals("tag", ignoreCase = true) -> ValueMode.TAG to null
            value.startsWith("attr(", ignoreCase = true) && value.endsWith(")") -> {
                val attribute = value.substringAfter('(').dropLast(1).trim()
                    .takeIf(String::isNotEmpty) ?: return null
                ValueMode.ATTRIBUTE to attribute
            }
            value.matches(Regex("[A-Za-z_:][A-Za-z0-9_.:-]*")) -> ValueMode.ATTRIBUTE to value
            else -> null
        }
    }

    private data class ParsedExpression(
        val selector: String,
        val valueMode: ValueMode,
        val attribute: String? = null,
    )

    private enum class ValueMode { TEXT, TEXT_NODES, OWN_TEXT, HTML, ALL, HREF, SRC, TAG, ATTRIBUTE }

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

    private fun parseExpression(expression: String): ParsedExpression? {
        val marker = findSuffixMarker(expression)
        if (marker < 0) {
            return ParsedExpression(expression, ValueMode.TEXT)
        }

        val selector = expression.substring(0, marker).trim()
        val suffix = expression.substring(marker + 1).trim()
        if (selector.isEmpty()) {
            val rootAttribute = when {
                suffix.startsWith("attr(", ignoreCase = true) && suffix.endsWith(")") ->
                    suffix.substringAfter('(').dropLast(1).trim().takeIf(String::isNotEmpty)
                suffix.matches(Regex("[A-Za-z_:][A-Za-z0-9_.:-]*")) -> suffix
                else -> null
            } ?: return null
            return ParsedExpression("", ValueMode.ATTRIBUTE, rootAttribute)
        }

        return when {
            suffix.equals("text", ignoreCase = true) ->
                ParsedExpression(selector, ValueMode.TEXT)
            suffix.equals("textNodes", ignoreCase = true) ->
                ParsedExpression(selector, ValueMode.TEXT_NODES)
            suffix.equals("ownText", ignoreCase = true) ->
                ParsedExpression(selector, ValueMode.OWN_TEXT)
            suffix.equals("html", ignoreCase = true) ->
                ParsedExpression(selector, ValueMode.HTML)
            suffix.equals("all", ignoreCase = true) ->
                ParsedExpression(selector, ValueMode.ALL)
            suffix.equals("href", ignoreCase = true) ->
                ParsedExpression(selector, ValueMode.HREF)
            suffix.equals("src", ignoreCase = true) ->
                ParsedExpression(selector, ValueMode.SRC)
            suffix.equals("tag", ignoreCase = true) ->
                ParsedExpression(selector, ValueMode.TAG)
            suffix.startsWith("attr(", ignoreCase = true) && suffix.endsWith(")") -> {
                val attribute = suffix.substringAfter('(').dropLast(1).trim()
                    .takeIf(String::isNotEmpty) ?: return null
                ParsedExpression(selector, ValueMode.ATTRIBUTE, attribute)
            }
            suffix.matches(Regex("[A-Za-z_:][A-Za-z0-9_.:-]*")) ->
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
        ValueMode.TAG -> element.tagName()
        ValueMode.ATTRIBUTE -> element.attr(attribute.orEmpty())
    }
}
