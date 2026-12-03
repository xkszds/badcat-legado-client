package app.badcat.engine

/**
 * Resolves explicit parser prefixes and unambiguous path syntax used by imported
 * Legado rule fields. Unprefixed selectors default to CSS, matching the common
 * Legado selector form. Regex and JavaScript are deliberately not guessed as
 * selectors; callers receive a typed unsupported-rule result instead.
 */
data class ResolvedLegadoRuleExpression(
    val type: SelectorRuleType,
    val expression: String,
)

object LegadoRuleExpressionDispatcher {
    /** One collection result, retaining regex group context when the leaf is a regex rule. */
    data class CollectionElement(
        val value: String,
        val regexGroups: List<String>? = null,
        val typedValue: LegadoRuleElementValue? = null,
    )

    /** Backwards-compatible string collection API for consumers that do not need capture context. */
    fun evaluateElements(document: SourceDocument, expression: String): EngineResult<List<String>> =
        when (val result = evaluateElementsWithCaptures(document, expression)) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> EngineResult.Success(result.value.mapNotNull { element ->
                if (element.typedValue is LegadoRuleElementValue.JsonValue && element.typedValue.value == null) null else element.value
            })
        }

    /**
     * Capture-aware counterpart to AnalyzeByRegex.getElements(). Every collection
     * operator carries the originating row metadata rather than flattening it away.
     */
    fun evaluateElementsWithCaptures(
        document: SourceDocument,
        expression: String,
        regexTimeoutMilliseconds: Long = LegadoRegexElementEvaluator.DEFAULT_TIMEOUT_MILLISECONDS,
    ): EngineResult<List<CollectionElement>> {
        val parsed = LegadoRuleReplacement.parse(expression)
        val rule = parsed.expression.trim()
        val allowUnprefixedRegexFallback = rule.contains("@regex:", ignoreCase = true) || rule.startsWith(":")
        val evaluated = evaluateCollectionBranchesWithCaptures(document, rule, allowUnprefixedRegexFallback, regexTimeoutMilliseconds)
        return when (evaluated) {
            is EngineResult.Failure -> evaluated
            is EngineResult.Success -> {
                val replaced = parsed.apply(evaluated.value.map { it.value })
                when (replaced) {
                    is EngineResult.Failure -> replaced
                    is EngineResult.Success -> EngineResult.Success(
                        evaluated.value.zip(replaced.value) { element, value -> element.copy(value = value) },
                    )
                }
            }
        }
    }

    private fun evaluateCollectionBranchesWithCaptures(
        document: SourceDocument,
        expression: String,
        allowUnprefixedRegexFallback: Boolean,
        regexTimeoutMilliseconds: Long,
    ): EngineResult<List<CollectionElement>> {
        val normalized = expression.trim()
        if (normalized.isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Legado collection rule is blank",
            )
        }
        val split = try {
            RuleExpressionTokenizer.splitByFirstTopLevelOperator(
                normalized,
                allowLeadingColonRegex = true,
            )
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Invalid combined Legado collection rule",
                error,
            )
        }

        if (split.operator == null) {
            val leaf = normalized.trim()
            if (leaf.startsWith("-") && !leaf.startsWith("@css:", ignoreCase = true)) {
                return when (val result = evaluateCollectionBranchesWithCaptures(
                    document,
                    leaf.drop(1).trim(),
                    allowUnprefixedRegexFallback,
                    regexTimeoutMilliseconds,
                )) {
                    is EngineResult.Failure -> result
                    is EngineResult.Success -> EngineResult.Success(result.value.reversed())
                }
            }
            if (leaf.startsWith("@regex:", ignoreCase = true) || leaf.startsWith(":")) {
                val regex = if (leaf.startsWith("@regex:", ignoreCase = true)) {
                    leaf.substringAfter(':')
                } else {
                    leaf.substring(1)
                }
                return when (val result = LegadoRegexElementEvaluator.evaluateGroups(document.body, regex, regexTimeoutMilliseconds)) {
                    is EngineResult.Failure -> result
                    is EngineResult.Success -> EngineResult.Success(
                        result.value.map { groups -> val capture = LegadoRuleElementValue.RegexCapture(groups.firstOrNull().orEmpty(), groups); CollectionElement(capture.legacyValue(), groups, capture) },
                    )
                }
            }
            val selectorResult: EngineResult<List<LegadoRuleElementValue>> = when (val resolved = resolve(leaf)) {
                is EngineResult.Failure -> resolved
                is EngineResult.Success -> when (resolved.value.type) {
                    SelectorRuleType.CSS -> when (val selected = CssRuleEvaluator.evaluateElements(document, resolved.value.expression)) {
                        is EngineResult.Failure -> selected
                        is EngineResult.Success -> EngineResult.Success(selected.value.map { LegadoRuleElementValue.CssElement(it) })
                    }
                    SelectorRuleType.XPATH -> XPathRuleEvaluator.evaluateTypedElements(document, resolved.value.expression)
                    SelectorRuleType.JSON_PATH -> JsonPathRuleEvaluator.evaluateTypedElements(document, resolved.value.expression)
                }
            }
            return if (allowUnprefixedRegexFallback && selectorResult is EngineResult.Failure) {
                when (val regexResult = LegadoRegexElementEvaluator.evaluateGroups(document.body, leaf, regexTimeoutMilliseconds)) {
                    // A timeout is an execution failure, not evidence that the
                    // selector branch was merely invalid. Preserve it so source
                    // diagnostics identify the parser's actual failure.
                    is EngineResult.Failure ->
                        if (regexResult.code == EngineErrorCode.RULE_TIMEOUT) regexResult else selectorResult
                    is EngineResult.Success -> EngineResult.Success(
                        regexResult.value.map { groups ->
                            val capture = LegadoRuleElementValue.RegexCapture(groups.firstOrNull().orEmpty(), groups)
                            CollectionElement(capture.legacyValue(), groups, capture)
                        },
                    )
                }
            } else {
                when (selectorResult) {
                    is EngineResult.Failure -> selectorResult
                    is EngineResult.Success -> EngineResult.Success(
                        selectorResult.value.map { value -> CollectionElement(value.legacyValue(), typedValue = value) },
                    )
                }
            }
        }

        if (split.operator == "||") {
            var firstFailure: EngineResult.Failure? = null
            for (branch in split.rules) {
                when (val result = evaluateCollectionBranchesWithCaptures(document, branch, allowUnprefixedRegexFallback, regexTimeoutMilliseconds)) {
                    is EngineResult.Failure -> if (firstFailure == null) firstFailure = result
                    is EngineResult.Success -> if (result.value.isNotEmpty()) return result
                }
            }
            return firstFailure ?: EngineResult.Success(emptyList())
        }

        val branches = ArrayList<List<CollectionElement>>()
        for (branch in split.rules) {
            when (val result = evaluateCollectionBranchesWithCaptures(document, branch, allowUnprefixedRegexFallback, regexTimeoutMilliseconds)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> if (result.value.isNotEmpty()) branches += result.value
            }
        }
        if (branches.isEmpty()) return EngineResult.Success(emptyList())
        val combined = if (split.operator == "%%") {
            buildList {
                val rows = branches.maxOfOrNull { it.size } ?: 0
                for (index in 0 until rows) {
                    branches.forEach { it.getOrNull(index)?.let(::add) }
                }
            }
        } else {
            branches.flatten()
        }
        return EngineResult.Success(combined)
    }

    fun evaluate(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val parsed = LegadoRuleReplacement.parse(expression)
        val evaluated = evaluateCombined(parsed.expression) { branch ->
            val scalarRule = branch.trim()
            if (scalarRule.startsWith("@regex:", ignoreCase = true) || scalarRule.startsWith(":")) {
                LegadoRegexElementEvaluator.evaluateScalar(
                    document.body,
                    if (scalarRule.startsWith("@regex:", ignoreCase = true)) {
                        scalarRule.substringAfter(':')
                    } else {
                        scalarRule.substring(1)
                    },
                )
            } else {
                when (val resolved = resolve(branch)) {
                    is EngineResult.Failure -> resolved
                    is EngineResult.Success ->
                        SelectorRuleEvaluator.evaluate(document, resolved.value.type, resolved.value.expression)
                }
            }
        }
        return when (evaluated) {
            is EngineResult.Failure -> evaluated
            is EngineResult.Success -> parsed.apply(evaluated.value)
        }
    }

    /**
     * Evaluate combined selectors through the same dispatcher used by search,
     * detail, TOC and content parsing. The first non-empty || branch wins;
     * && concatenates results and %% interleaves rows.
     */
    private fun evaluateCombined(
        expression: String,
        evaluateBranch: (String) -> EngineResult<List<String>>,
    ): EngineResult<List<String>> {
        val split = try {
            RuleExpressionTokenizer.splitByFirstTopLevelOperator(
                expression,
                allowLeadingColonRegex = true,
            )
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Invalid combined Legado rule expression",
                error,
            )
        }
        if (split.operator == null) return evaluateBranch(split.rules.single())

        if (split.operator == "||") {
            var firstFailure: EngineResult.Failure? = null
            for (part in split.rules) {
                when (val result = evaluateCombined(part, evaluateBranch)) {
                    is EngineResult.Failure -> if (firstFailure == null) firstFailure = result
                    is EngineResult.Success -> if (result.value.isNotEmpty()) return result
                }
            }
            return firstFailure ?: EngineResult.Success(emptyList())
        }

        val branches = ArrayList<List<String>>()
        for (part in split.rules) {
            when (val result = evaluateCombined(part, evaluateBranch)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> if (result.value.isNotEmpty()) branches += result.value
            }
        }
        if (branches.isEmpty()) return EngineResult.Success(emptyList())
        val combined = if (split.operator == "%%") {
            buildList {
                val rows = branches.maxOfOrNull { it.size } ?: 0
                for (index in 0 until rows) {
                    branches.forEach { it.getOrNull(index)?.let(::add) }
                }
            }
        } else {
            branches.flatten()
        }
        return EngineResult.Success(combined)
    }

    fun firstScalarValue(expression: String, values: List<String>): String? {
        if (values.isEmpty()) return null
        val normalized = expression.trim()
        return if (normalized.startsWith("@regex:", ignoreCase = true) || normalized.startsWith(":")) {
            values.getOrNull(1) ?: values.firstOrNull()
        } else {
            values.firstOrNull()
        }
    }

    fun resolve(expression: String): EngineResult<ResolvedLegadoRuleExpression> {
        val raw = expression.trim()
        if (raw.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado rule expression is blank")
        }
        // In upstream AnalyzeRule, a leading "@@" forces the default
        // JSoup/CSS mode and is removed before selector evaluation.
        if (raw.startsWith("@@")) {
            val body = raw.substring(2).trim()
            if (body.isEmpty()) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Legado forced-CSS expression is blank",
                )
            }
            return EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.CSS, body))
        }
        val prefixes = listOf(
            "@css:" to SelectorRuleType.CSS,
            "@xpath:" to SelectorRuleType.XPATH,
            "@jsonpath:" to SelectorRuleType.JSON_PATH,
            "@json:" to SelectorRuleType.JSON_PATH,
        )
        val prefix = prefixes.firstOrNull { raw.startsWith(it.first, ignoreCase = true) }
        if (prefix != null) {
            val body = raw.substring(prefix.first.length).trim()
            if (body.isEmpty()) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Legado ${prefix.second.name.lowercase()} expression is blank",
                )
            }
            return EngineResult.Success(ResolvedLegadoRuleExpression(prefix.second, body))
        }
        if (raw.startsWith("@regex:", ignoreCase = true) || raw.startsWith("@js:", ignoreCase = true)) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Regex and JavaScript rule expressions require their dedicated Legado runtime",
            )
        }
        // Legado's default JSoup mode uses a single leading '@' to mark a
        // selector rule (for example @.w_txt li.4@textNodes). Strip that
        // marker here, before the expression is dispatched to any evaluator;
        // it is not a Rhino/JavaScript expression.
        val legacyCss = raw.startsWith("@") && !raw.startsWith("@@")
        val normalized = if (legacyCss) raw.substring(1).trim() else raw
        if (normalized.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado CSS selector is blank")
        }
        val inferred = when {
            normalized.startsWith("$") -> SelectorRuleType.JSON_PATH
            normalized.startsWith("/") || normalized.startsWith("(") && normalized.contains("/") ->
                SelectorRuleType.XPATH
            else -> SelectorRuleType.CSS
        }
        return EngineResult.Success(ResolvedLegadoRuleExpression(inferred, normalized))
    }
}
