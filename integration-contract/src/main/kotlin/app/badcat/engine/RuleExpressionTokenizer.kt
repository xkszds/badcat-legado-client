package app.badcat.engine

/**
 * Port of the delimiter-scanning part of Legado's RuleAnalyzer.
 * Rule separators inside XPath/CSS bracket or parenthesis groups and quoted
 * strings are ignored. Embedded JS/JSON rule expansion is a separate phase
 * in upstream and is intentionally not handled here.
 */
data class RuleExpressionParts(
    val operator: String?,
    val rules: List<String>,
)

object RuleExpressionTokenizer {

    private val supportedDelimiters = setOf("&&", "||", "%%")

    fun splitByFirstTopLevelOperator(
        expression: String,
        allowLeadingColonRegex: Boolean = false,
        codeMode: Boolean = false,
    ): RuleExpressionParts = splitByFirstTopLevelOperator(
        expression,
        supportedDelimiters.toList(),
        allowLeadingColonRegex,
        codeMode,
    )

    /**
     * Match RuleAnalyzer.splitRule(vararg): locate the earliest requested
     * separator first, then balance only selector groups before that separator.
     * This matters for lazy || evaluation: a malformed selector in a later,
     * not-yet-evaluated branch must not invalidate an earlier successful branch.
     */
    fun splitByFirstTopLevelOperator(
        expression: String,
        delimiters: List<String>,
        allowLeadingColonRegex: Boolean = false,
        codeMode: Boolean = false,
    ): RuleExpressionParts {
        require(delimiters.isNotEmpty() && delimiters.all { it in supportedDelimiters }) {
            "Unsupported rule delimiters: $delimiters"
        }

        val trimmed = expression.trimStart()
        val regexBranch = trimmed.startsWith("@regex:", ignoreCase = true) ||
            (allowLeadingColonRegex && trimmed.startsWith(":"))
        if (regexBranch) {
            val candidates = delimiters.mapNotNull { delimiter ->
                val parts = splitTopLevel(expression, delimiter, allowLeadingColonRegex, codeMode)
                if (parts.size > 1) Triple(parts.first().length, delimiter, parts) else null
            }
            val first = candidates.minByOrNull { it.first }
                ?: return RuleExpressionParts(null, listOf(expression.trim()))
            return RuleExpressionParts(first.second, first.third)
        }

        var scanFrom = 0
        while (scanFrom < expression.length) {
            val next = delimiters.mapIndexedNotNull { order, delimiter ->
                val position = expression.indexOf(delimiter, scanFrom)
                if (position < 0) null else Triple(position, order, delimiter)
            }.minWithOrNull(compareBy<Triple<Int, Int, String>> { it.first }.thenBy { it.second })
                ?: return RuleExpressionParts(null, listOf(expression.trim()))

            val bracketAt = expression.indexOf('[', scanFrom)
                .takeIf { it >= 0 && it < next.first }
            val parenthesisAt = expression.indexOf('(', scanFrom)
                .takeIf { it >= 0 && it < next.first }
            val selectorAt = listOfNotNull(bracketAt, parenthesisAt).minOrNull()
            if (selectorAt == null) {
                val parts = splitTopLevel(expression, next.third, allowLeadingColonRegex, codeMode)
                return RuleExpressionParts(next.third, parts)
            }

            val open = expression[selectorAt]
            val close = if (open == '[') ']' else ')'
            val groupEnd = findBalancedSelectorEnd(expression, selectorAt, open, close, codeMode)
            require(groupEnd >= 0) { "Unclosed group in rule expression" }
            scanFrom = groupEnd + 1
        }
        return RuleExpressionParts(null, listOf(expression))
    }

    fun splitTopLevel(
        expression: String,
        delimiter: String,
        allowLeadingColonRegex: Boolean = false,
        codeMode: Boolean = false,
    ): List<String> {
        require(delimiter in supportedDelimiters) {
            "Unsupported rule delimiter: $delimiter"
        }

        val parts = mutableListOf<String>()
        var start = 0
        var index = 0
        // Determine the current branch mode once; recompute only after a split.
        fun isRegexBranch(value: String): Boolean {
            val trimmed = value.trimStart()
            return trimmed.startsWith("@regex:", ignoreCase = true) ||
                (allowLeadingColonRegex && trimmed.startsWith(":"))
        }
        val sourceRuleRegex = isRegexBranch(expression)
        var regexBranch = sourceRuleRegex
        var regexParentheses = 0
        var regexBrackets = 0
        var regexQuote: Char? = null

        while (index < expression.length) {
            val char = expression[index]
            if (regexBranch) {
                // Regex SourceRules have their own staged matcher semantics. Protect
                // regex groups/classes and quoted HTML attributes from false splits.
                when {
                    char == '\\' -> index = (index + 2).coerceAtMost(expression.length)
                    char == '(' -> { regexParentheses++; index++ }
                    char == ')' -> { regexParentheses = (regexParentheses - 1).coerceAtLeast(0); index++ }
                    char == '[' -> { regexBrackets++; index++ }
                    char == ']' -> { regexBrackets = (regexBrackets - 1).coerceAtLeast(0); index++ }
                    char == '"' || char == '\'' -> {
                        if (regexParentheses == 0 && regexBrackets == 0) {
                            if (regexQuote == null) regexQuote = char
                            else if (regexQuote == char) regexQuote = null
                        }
                        index++
                    }
                    regexQuote == null && regexParentheses == 0 && regexBrackets == 0 &&
                        !(delimiter == "&&" && expression.substring(start).trimStart().startsWith("@regex:", ignoreCase = true)) &&
                        expression.startsWith(delimiter, index) -> {
                        parts += expression.substring(start, index).trim()
                        index += delimiter.length
                        start = index
                        regexParentheses = 0
                        regexBrackets = 0
                        regexQuote = null
                        regexBranch = isRegexBranch(expression.substring(start))
                    }
                    else -> index++
                }
                continue
            }

            // RuleAnalyzer first locates a separator. It validates a selector
            // group only when that group occurs before a separator; a lone
            // malformed path with no combination operator is passed to the
            // underlying selector engine unchanged.
            val delimiterAt = expression.indexOf(delimiter, index)
            if (delimiterAt < 0) {
                index = expression.length
                continue
            }
            val bracketAt = expression.indexOf('[', index).takeIf { it >= 0 && it < delimiterAt }
            val parenthesisAt = expression.indexOf('(', index).takeIf { it >= 0 && it < delimiterAt }
            val selectorAt = listOfNotNull(bracketAt, parenthesisAt).minOrNull()
            if (selectorAt != null) {
                val open = expression[selectorAt]
                val close = if (open == '[') ']' else ')'
                val groupEnd = findBalancedSelectorEnd(expression, selectorAt, open, close, codeMode)
                require(groupEnd >= 0) { "Unclosed group in rule expression" }
                index = groupEnd + 1
            } else {
                val part = expression.substring(start, delimiterAt)
                parts += if (sourceRuleRegex) part.trim() else part
                index = delimiterAt + delimiter.length
                start = index
                regexBranch = isRegexBranch(expression.substring(start))
            }
        }

        if (regexBranch) {
            require(regexParentheses == 0) { "Unclosed regex group in rule expression" }
            require(regexBrackets == 0) { "Unclosed regex character class in rule expression" }
        }

        val tail = expression.substring(start)
        parts += if (sourceRuleRegex) tail.trim() else tail
        return parts
    }
    /**
     * Reproduce RuleAnalyzer.chompBalanced rather than applying a generic
     * cross-kind delimiter stack. Upstream balances only the active selector
     * pair; code mode additionally tracks square brackets while balancing
     * parentheses and skips escaped characters even inside quoted strings.
     */
    private fun findBalancedSelectorEnd(
        expression: String,
        openIndex: Int,
        open: Char,
        close: Char,
        codeMode: Boolean,
    ): Int {
        var index = openIndex
        var depth = 0
        var otherDepth = 0
        var inSingleQuote = false
        var inDoubleQuote = false

        if (!codeMode) {
            while (index < expression.length) {
                val char = expression[index++]
                if (char == '\'' && !inDoubleQuote) inSingleQuote = !inSingleQuote
                else if (char == '"' && !inSingleQuote) inDoubleQuote = !inDoubleQuote

                if (inSingleQuote || inDoubleQuote) continue
                if (char == '\\') {
                    index = (index + 1).coerceAtMost(expression.length)
                    continue
                }
                if (char == open) depth++
                else if (char == close) depth--
                if (depth == 0) return index - 1
            }
            return -1
        }

        while (index < expression.length) {
            val char = expression[index++]
            if (char != '\\') {
                if (char == '\'' && !inDoubleQuote) inSingleQuote = !inSingleQuote
                else if (char == '"' && !inSingleQuote) inDoubleQuote = !inDoubleQuote
                if (inSingleQuote || inDoubleQuote) continue

                if (char == '[') depth++
                else if (char == ']') depth--
                else if (depth == 0) {
                    if (char == open) otherDepth++
                    else if (char == close) otherDepth--
                }
            } else {
                index = (index + 1).coerceAtMost(expression.length)
            }
            if (depth <= 0 && otherDepth <= 0) return index - 1
        }
        return -1
    }

}
