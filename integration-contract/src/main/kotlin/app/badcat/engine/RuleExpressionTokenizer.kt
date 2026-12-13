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
        val stack = ArrayDeque<Char>()
        var quote: Char? = null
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
        // Code-mode {$...} interpolation blocks protect separators, but an
        // unmatched brace remains part of the raw rule (upstream chompCodeBalanced
        // declines the group rather than throwing a tokenizer error).
        var codeBraceDepth = 0

        while (index < expression.length) {
            val char = expression[index]
            // Pinned RuleAnalyzer only balances quotes while scanning a bracket or
            // parenthesis group (or a code-mode interpolation block).
            val quoteContext = stack.isNotEmpty() || (codeMode && codeBraceDepth > 0)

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
                    char == quote -> { quote = null; index++ }
                    else -> index++
                }
                continue
            }

            when {
                quoteContext && (char == '"' || char == '\'') -> {
                    quote = char
                    index++
                }
                char == '\\' -> {
                    // RuleAnalyzer treats an escape outside a quoted string
                    // as escaping the following character.
                    index = (index + 2).coerceAtMost(expression.length)
                }
                codeMode && char == '{' && '[' !in stack -> {
                    codeBraceDepth++
                    index++
                }
                codeMode && char == '}' && codeBraceDepth > 0 && '[' !in stack -> {
                    codeBraceDepth--
                    index++
                }
                char == '(' || char == '[' -> {
                    stack.addLast(char)
                    index++
                }
                char == ')' || char == ']' -> {
                    val expected = if (char == ')') '(' else '['
                    // Pinned RuleAnalyzer only consumes a closing delimiter when
                    // it matches the currently active balanced group; stray or
                    // cross-kind closers remain literal rule characters.
                    if (stack.lastOrNull() == expected) stack.removeLast()
                    index++
                }
                stack.isEmpty() && codeBraceDepth == 0 && expression.startsWith(delimiter, index) -> {
                    parts += expression.substring(start, index).trim()
                    index += delimiter.length
                    start = index
                    regexBranch = isRegexBranch(expression.substring(start))
                }
                else -> index++
            }
        }

        require(quote == null) { "Unterminated quoted string in rule expression" }
        if (!codeMode) require(stack.isEmpty()) { "Unclosed group in rule expression" }
        if (regexBranch) {
            require(regexParentheses == 0) { "Unclosed regex group in rule expression" }
            require(regexBrackets == 0) { "Unclosed regex character class in rule expression" }
        }

        parts += expression.substring(start).trim()
        return parts
    }
}
