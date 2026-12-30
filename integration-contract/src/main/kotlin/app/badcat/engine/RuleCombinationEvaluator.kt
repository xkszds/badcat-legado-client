package app.badcat.engine

/**
 * Applies the list-combination behavior used by Legado's CSS/XPath/JSONPath
 * analyzers after their rule strings have been split.
 */
object RuleCombinationEvaluator {

    fun hasNestedTopLevelOperator(
        expression: String,
        codeMode: Boolean = false,
    ): Boolean = runCatching {
        val outer = RuleExpressionTokenizer.splitByFirstTopLevelOperator(expression, codeMode = codeMode)
        outer.operator != null && outer.rules.any { part ->
            RuleExpressionTokenizer.splitByFirstTopLevelOperator(part, codeMode = codeMode).operator != null
        }
    }.getOrDefault(false)

    /**
     * Evaluates mixed nested list operators recursively. Each expression is
     * split at its first top-level operator, then each branch is evaluated
     * independently before the outer operator combines the branch results.
     */
    fun <T> evaluateNested(
        expression: String,
        codeMode: Boolean = false,
        evaluateRule: (String) -> List<T>,
    ): List<T> {
        val split = RuleExpressionTokenizer.splitByFirstTopLevelOperator(expression, codeMode = codeMode)
        if (split.operator == null) {
            val only = split.rules.single()
            return if (only.isEmpty()) emptyList() else evaluateRule(only)
        }
        if (split.operator == "||") {
            // Fallback is intentionally lazy: once a branch produces values,
            // later branches must not run or turn a valid result into a failure.
            for (part in split.rules) {
                val values = evaluateNested(part, codeMode, evaluateRule)
                if (values.isNotEmpty()) return values
            }
            return emptyList()
        }

        val branches = split.rules.map { part -> evaluateNested(part, codeMode, evaluateRule) }
            .filter { it.isNotEmpty() }
        if (branches.isEmpty()) return emptyList()
        return when (split.operator) {
            "%%" -> buildList {
                // Upstream iterates results[0].indices; later branches cannot extend the row count.
                for (index in branches.first().indices) branches.forEach { it.getOrNull(index)?.let(::add) }
            }
            else -> branches.flatten()
        }
    }

    /**
     * Match the single splitRule(vararg) pass used by AnalyzeByJSoup.
     * CSS SourceRule callers evaluate each returned branch as one selector;
     * unlike XPath/JSONPath, CSS does not recursively parse mixed operators
     * inside a branch.
     */
    fun <T> evaluateSplitResult(
        expression: String,
        codeMode: Boolean = false,
        allowLeadingColonRegex: Boolean = false,
        failOnOrBranchError: Boolean = false,
        evaluateRule: (String) -> EngineResult<List<T>>,
    ): EngineResult<List<T>> {
        val split = RuleExpressionTokenizer.splitByFirstTopLevelOperator(
            expression,
            allowLeadingColonRegex = allowLeadingColonRegex,
            codeMode = codeMode,
        )
        if (split.operator == null) {
            val only = split.rules.single()
            return if (only.isEmpty()) EngineResult.Success(emptyList()) else evaluateRule(only)
        }

        val branches = ArrayList<List<T>>()
        for (part in split.rules) {
            when (val result = if (part.isEmpty()) EngineResult.Success(emptyList()) else evaluateRule(part)) {
                is EngineResult.Failure -> {
                    if (split.operator == "||" && !failOnOrBranchError) continue
                    return result
                }
                is EngineResult.Success -> if (result.value.isNotEmpty()) {
                    branches += result.value
                    if (split.operator == "||") break
                }
            }
        }
        if (branches.isEmpty()) return EngineResult.Success(emptyList())
        val combined = if (split.operator == "%%") {
            buildList {
                for (index in branches.first().indices) {
                    branches.forEach { it.getOrNull(index)?.let(::add) }
                }
            }
        } else {
            branches.flatten()
        }
        return EngineResult.Success(combined)
    }

    /**
     * Result-aware variant used by selector runtimes. By default, a failed ||
     * branch may fall through to a later successful branch; callers can opt into
     * fail-fast behavior when the pinned upstream propagates selector exceptions.
     * Failures in &&/%% always remain visible.
     */
    fun <T> evaluateNestedResult(
        expression: String,
        codeMode: Boolean = false,
        allowLeadingColonRegex: Boolean = false,
        failOnOrBranchError: Boolean = false,
        evaluateRule: (String) -> EngineResult<List<T>>,
    ): EngineResult<List<T>> {
        val split = RuleExpressionTokenizer.splitByFirstTopLevelOperator(
            expression,
            allowLeadingColonRegex = allowLeadingColonRegex,
            codeMode = codeMode,
        )
        if (split.operator == null) {
            val only = split.rules.single()
            return if (only.isEmpty()) EngineResult.Success(emptyList()) else evaluateRule(only)
        }

        if (split.operator == "||") {
            var firstFailure: EngineResult.Failure? = null
            for (part in split.rules) {
                when (val result = evaluateNestedResult(part, codeMode, allowLeadingColonRegex, failOnOrBranchError, evaluateRule)) {
                    is EngineResult.Failure -> {
                        if (failOnOrBranchError) return result
                        if (firstFailure == null) firstFailure = result
                    }
                    is EngineResult.Success -> if (result.value.isNotEmpty()) return result
                }
            }
            return firstFailure ?: EngineResult.Success(emptyList())
        }

        val branches = ArrayList<List<T>>()
        for (part in split.rules) {
            when (val result = evaluateNestedResult(part, codeMode, allowLeadingColonRegex, failOnOrBranchError, evaluateRule)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> if (result.value.isNotEmpty()) branches += result.value
            }
        }
        if (branches.isEmpty()) return EngineResult.Success(emptyList())
        val combined = if (split.operator == "%%") {
            buildList {
                // Upstream iterates results[0].indices; later branches cannot extend the row count.
                for (index in branches.first().indices) {
                    branches.forEach { it.getOrNull(index)?.let(::add) }
                }
            }
        } else {
            branches.flatten()
        }
        return EngineResult.Success(combined)
    }

    fun <T> evaluate(
        expression: String,
        codeMode: Boolean = false,
        evaluateRule: (String) -> List<T>,
    ): List<T> {
        val split = RuleExpressionTokenizer.splitByFirstTopLevelOperator(expression, codeMode = codeMode)
        if (split.operator == null) {
            val only = split.rules.single()
            return if (only.isEmpty()) emptyList() else evaluateRule(only)
        }

        val results = mutableListOf<List<T>>()
        for (rule in split.rules) {
            val values = if (rule.isEmpty()) emptyList() else evaluateRule(rule)
            if (values.isNotEmpty()) {
                results += values
                if (split.operator == "||") break
            }
        }

        if (results.isEmpty()) return emptyList()

        return if (split.operator == "%%") {
            buildList {
                // Upstream interleave is bounded by the first non-empty result.
                for (index in results.first().indices) {
                    for (result in results) {
                        result.getOrNull(index)?.let(::add)
                    }
                }
            }
        } else {
            results.flatten()
        }
    }
}
