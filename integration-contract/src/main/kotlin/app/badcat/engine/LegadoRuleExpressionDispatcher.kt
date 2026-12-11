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

    /**
     * Adapts only a single, static upstream SourceRule to the existing selector
     * dispatcher. Dynamic segments, variable writes, regex replacement and
     * execution modes remain fail-closed until their runtime semantics exist.
     */
    fun resolveSourceRule(
        sourceRule: String,
        contentIsJson: Boolean = false,
    ): EngineResult<ResolvedLegadoRuleExpression> {
        val segments = LegadoSourceRuleParser.splitSourceRule(sourceRule, contentIsJson = contentIsJson)
        if (segments.size != 1) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Multi-segment Legado SourceRule requires the complete AnalyzeRule runtime",
            )
        }
        val parsed = segments.single()
        if (parsed.putValues.isNotEmpty() ||
            parsed.parts.any { it.kind != LegadoRulePartKind.LITERAL } ||
            parsed.replaceRegex.isNotEmpty() ||
            parsed.replacement.isNotEmpty() ||
            parsed.replaceFirst
        ) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Dynamic variables, expressions and replacement suffixes require the complete AnalyzeRule runtime",
            )
        }
        val expression = parsed.rule.trim()
        if (expression.isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Legado SourceRule selector is blank",
            )
        }
        val combined = try {
            RuleExpressionTokenizer.splitByFirstTopLevelOperator(
                expression,
                allowLeadingColonRegex = false,
            )
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Invalid combined Legado SourceRule expression",
                error,
            )
        }
        if (combined.operator != null) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Combined SourceRule expressions require the full AnalyzeRule dispatcher",
            )
        }
        return when (parsed.mode) {
            LegadoRuleMode.XPATH ->
                EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.XPATH, expression))
            LegadoRuleMode.JSON ->
                EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.JSON_PATH, expression))
            LegadoRuleMode.DEFAULT -> resolve(expression)
            LegadoRuleMode.JS, LegadoRuleMode.REGEX, LegadoRuleMode.WEB_JS ->
                EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Legado ${parsed.mode.name} SourceRule requires its dedicated runtime",
                )
        }
    }

    /** Evaluate the safe static subset of one upstream SourceRule. */
    fun evaluateSourceRule(
        document: SourceDocument,
        sourceRule: String,
        contentIsJson: Boolean = false,
    ): EngineResult<List<String>> =
        when (val resolved = resolveSourceRule(sourceRule, contentIsJson)) {
            is EngineResult.Failure -> resolved
            is EngineResult.Success ->
                SelectorRuleEvaluator.evaluate(document, resolved.value.type, resolved.value.expression)
        }

    /** Evaluate a static SourceRule in upstream collection-root context. */
    fun evaluateSourceRuleElements(
        document: SourceDocument,
        sourceRule: String,
        contentIsJson: Boolean = false,
    ): EngineResult<List<String>> =
        when (val resolved = resolveSourceRule(sourceRule, contentIsJson)) {
            is EngineResult.Failure -> resolved
            is EngineResult.Success -> when (resolved.value.type) {
                SelectorRuleType.CSS ->
                    CssRuleEvaluator.evaluateElements(document, resolved.value.expression)
                SelectorRuleType.XPATH ->
                    XPathRuleEvaluator.evaluateElements(document, resolved.value.expression)
                SelectorRuleType.JSON_PATH ->
                    JsonPathRuleEvaluator.evaluateElements(document, resolved.value.expression)
            }
        }

    /** Collection-root rules support CSS/XPath/JSONPath and bounded regex branches. */
    fun evaluateElements(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val parsed = LegadoRuleReplacement.parse(expression)
        val rule = parsed.expression.trim()
        val allowUnprefixedRegexFallback = rule.contains("@regex:", ignoreCase = true) || rule.startsWith(":")
        val evaluated = evaluateCollectionBranches(document, rule, allowUnprefixedRegexFallback)
        return when (evaluated) {
            is EngineResult.Failure -> evaluated
            is EngineResult.Success -> parsed.apply(evaluated.value)
        }
    }

    private fun evaluateCollectionBranches(
        document: SourceDocument,
        expression: String,
        allowUnprefixedRegexFallback: Boolean,
    ): EngineResult<List<String>> {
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
            if (leaf.startsWith("@regex:", ignoreCase = true)) {
                return LegadoRegexElementEvaluator.evaluate(document.body, leaf.substringAfter(':'))
            }
            if (leaf.startsWith(":")) {
                return LegadoRegexElementEvaluator.evaluate(document.body, leaf.substring(1))
            }
            val selectorResult = when (val resolved = resolve(leaf)) {
                is EngineResult.Failure -> resolved
                is EngineResult.Success -> when (resolved.value.type) {
                    // Always pass the normalized expression. In particular, a
                    // single leading '@' is Legado's CSS mode marker, not part
                    // of the selector text.
                    SelectorRuleType.CSS -> CssRuleEvaluator.evaluateElements(document, resolved.value.expression)
                    SelectorRuleType.XPATH -> XPathRuleEvaluator.evaluateElements(document, resolved.value.expression)
                    SelectorRuleType.JSON_PATH -> JsonPathRuleEvaluator.evaluateElements(document, resolved.value.expression)
                }
            }
            // In a mixed rule whose root explicitly opts into regex, later branches
            // may be legacy unprefixed regex fragments. Prefer a valid selector;
            // only retry as regex when selector parsing itself fails.
            return if (allowUnprefixedRegexFallback && selectorResult is EngineResult.Failure) {
                val regexResult = LegadoRegexElementEvaluator.evaluate(document.body, leaf)
                if (regexResult is EngineResult.Success) regexResult else selectorResult
            } else {
                selectorResult
            }
        }

        if (split.operator == "||") {
            var firstFailure: EngineResult.Failure? = null
            for (branch in split.rules) {
                when (val result = evaluateCollectionBranches(document, branch, allowUnprefixedRegexFallback)) {
                    is EngineResult.Failure -> if (firstFailure == null) firstFailure = result
                    is EngineResult.Success -> if (result.value.isNotEmpty()) return result
                }
            }
            return firstFailure ?: EngineResult.Success(emptyList())
        }

        val branches = ArrayList<List<String>>()
        for (branch in split.rules) {
            when (val result = evaluateCollectionBranches(document, branch, allowUnprefixedRegexFallback)) {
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
        // A leading @ followed only by an attribute suffix addresses the
        // current record element itself (for example @data-volume or
        // @attr(data-update)). Preserve it for CssRuleEvaluator's root-element
        // extraction path; treating it as the legacy selector marker would
        // turn the attribute name into a descendant CSS selector.
        val rootAttributeSuffix = raw.removePrefix("@").let { suffix ->
            suffix.matches(Regex("[A-Za-z_:][A-Za-z0-9_.:-]*")) ||
                (suffix.startsWith("attr(", ignoreCase = true) && suffix.endsWith(")"))
        }
        if (raw.startsWith("@") && rootAttributeSuffix) {
            return EngineResult.Success(ResolvedLegadoRuleExpression(SelectorRuleType.CSS, raw))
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
