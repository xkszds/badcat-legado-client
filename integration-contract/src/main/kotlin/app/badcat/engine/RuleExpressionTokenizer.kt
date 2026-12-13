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
    ): RuleExpressionParts {
        val candidates = supportedDelimiters.mapNotNull { delimiter ->
            val parts = splitTopLevel(expression, delimiter, allowLeadingColonRegex, codeMode)
            if (parts.size > 1) Triple(parts.first().length, delimiter, parts) else null
        }
        val first = candidates.minByOrNull { it.first }
            ?: return RuleExpressionParts(null, listOf(expression.trim()))
        return RuleExpressionParts(first.second, first.third)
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
        val stack = ArrayDeque<Pair<Char, Int>>()
        var quote: Char? = null
        var quoteStart = -1
        var start = 0
        var index = 0
        // Determine the current branch mode once; recompute only after a split.
        // Avoid allocating a growing substring for every scanned character.
        fun isRegexBranch(value: String): Boolean {
            val trimmed = value.trimStart()
            return trimmed.startsWith("@regex:", ignoreCase = true) ||
                (allowLeadingColonRegex && trimmed.startsWith(":"))
        }
        var regexBranch = isRegexBranch(expression)
        var regexParentheses = 0
        var regexBrackets = 0

        while (index < expression.length) {
            val char = expression[index]
            // Pinned RuleAnalyzer only balances quotes while scanning a bracket or
            // parenthesis selector group; braces are handled later by innerRule().
            val quoteContext = stack.isNotEmpty()

            // Regex rules contain literal quotes around HTML attributes and
            // character classes such as [^"]. Track quotes only to protect
            // separators, while still tracking regex groups inside attributes.
            if (regexBranch) {
                // Regex syntax is not CSS/XPath syntax. Keep separator detection
                // bounded without rejecting escaped quotes in regex character classes.
                when {
                    char == '\\' -> index = (index + 2).coerceAtMost(expression.length)
                    // Regex groups/classes remain structural even inside an HTML
                    // attribute value. Quotes inside those groups are regex
                    // literals (for example [^"]) rather than HTML delimiters.
                    char == '(' -> { regexParentheses++; index++ }
                    char == ')' -> { regexParentheses = (regexParentheses - 1).coerceAtLeast(0); index++ }
                    char == '[' -> { regexBrackets++; index++ }
                    char == ']' -> { regexBrackets = (regexBrackets - 1).coerceAtLeast(0); index++ }
                    char == '"' || char == '\'' -> {
                        if (regexParentheses == 0 && regexBrackets == 0) {
                            if (quote == null) quote = char
                            else if (quote == char) quote = null
                        }
                        index++
                    }
                    quote == null && regexParentheses == 0 && regexBrackets == 0 &&
                        !(delimiter == "&&" && expression.substring(start).trimStart().startsWith("@regex:", ignoreCase = true)) &&
                        expression.startsWith(delimiter, index) -> {
                        parts += expression.substring(start, index).trim()
                        index += delimiter.length
                        start = index
                        regexParentheses = 0
                        regexBrackets = 0
                        regexBranch = isRegexBranch(expression.substring(start))
                    }
                    else -> index++
                }
                continue
            }

            if (quote != null) {
                when {
                    codeMode && char == '\\' -> index = (index + 2).coerceAtMost(expression.length)
                    char == quote -> { quote = null; quoteStart = -1; index++ }
                    else -> index++
                }
                continue
            }

            when {
                quoteContext && (char == '"' || char == '\'') -> {
                    quote = char
                    quoteStart = index
                    index++
                }
                char == '\\' && stack.isNotEmpty() -> {
                    // RuleAnalyzer only applies escape skipping while consuming a
                    // balanced selector group; its top-level consumeToAny/findToAny
                    // scans do not treat a backslash as escaping an operator.
                    index = (index + 2).coerceAtMost(expression.length)
                }
                char == '(' || char == '[' -> {
                    stack.addLast(char to index)
                    index++
                }
                char == ')' || char == ']' -> {
                    val expected = if (char == ')') '(' else '['
                    // Pinned RuleAnalyzer only consumes a closing delimiter when
                    // it matches the currently active balanced group; stray or
                    // cross-kind closers remain literal rule characters.
                    if (stack.lastOrNull()?.first == expected) stack.removeLast()
                    index++
                }
                stack.isEmpty() && expression.startsWith(delimiter, index) -> {
                    parts += expression.substring(start, index).trim()
                    index += delimiter.length
                    start = index
                    regexBranch = isRegexBranch(expression.substring(start))
                }
                else -> index++
            }
        }

        val incompleteStart = listOfNotNull(
            stack.firstOrNull()?.second,
            quoteStart.takeIf { it >= 0 },
        ).minOrNull()
        if (incompleteStart != null && expression.indexOf(delimiter, incompleteStart) >= 0) {
            throw IllegalArgumentException("Unclosed selector group before rule separator")
        }
        if (regexBranch) {
            require(regexParentheses == 0) { "Unclosed regex group in rule expression" }
            require(regexBrackets == 0) { "Unclosed regex character class in rule expression" }
        }

        parts += expression.substring(start).trim()
        return parts
    }
}
