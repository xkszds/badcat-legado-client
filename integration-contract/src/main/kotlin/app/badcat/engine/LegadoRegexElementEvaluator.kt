package app.badcat.engine

import java.util.regex.Pattern

/** Pinned AnalyzeByRegex.getElement uses !! for an unmatched optional capture. */
internal class LegadoUpstreamNullCaptureException(message: String) : NullPointerException(message)

/**
 * Bounded port of Legado AnalyzeByRegex.getElements for all-in-one collection
 * rules. Regex is available only for element collections, not guessed for scalar
 * selectors. Each && stage consumes the concatenated full matches of the prior
 * stage, matching the upstream multi-stage extraction shape.
 */
object LegadoRegexElementEvaluator {
    const val DEFAULT_TIMEOUT_MILLISECONDS = 250L
    const val MAX_INPUT_CHARACTERS = 8 * 1024 * 1024
    const val MAX_PATTERN_CHARACTERS = 2_000
    const val MAX_STAGES = 8
    const val MAX_MATCHES = 10_000
    const val MAX_CAPTURE_GROUPS = 64
    const val MAX_OUTPUT_CHARACTERS = 8 * 1024 * 1024

    fun evaluate(
        input: String,
        expression: String,
        timeoutMilliseconds: Long = DEFAULT_TIMEOUT_MILLISECONDS,
    ): EngineResult<List<String>> {
        val rule = expression.trim()
        if (rule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado regex collection rule is blank")
        }
        if (input.length > MAX_INPUT_CHARACTERS) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex input exceeds the configured limit")
        }
        if (timeoutMilliseconds !in 1..5_000) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Regex timeout must be between 1 and 5000ms")
        }
        val stages = try {
            splitRegexStages(rule)
        } catch (error: Exception) {
            return EngineResult.Failure(EngineErrorCode.PARSE, "Malformed regex collection rule", error)
        }
        if (stages.size > MAX_STAGES || stages.any { it.isBlank() || it.length > MAX_PATTERN_CHARACTERS }) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex rule exceeds stage or pattern limits")
        }

        val started = System.nanoTime()
        val deadline = timeoutMilliseconds * 1_000_000L
        var current = input
        return try {
            for ((stageIndex, sourcePattern) in stages.withIndex()) {
                val pattern = Pattern.compile(sourcePattern)
                val bounded = DeadlineCharSequence(current, started, deadline)
                val matcher = pattern.matcher(bounded)
                val matches = ArrayList<String>()
                val nextInput = StringBuilder()
                var count = 0
                while (matcher.find()) {
                    if (++count > MAX_MATCHES) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Regex collection produced too many matches",
                        )
                    }
                    val match = matcher.group()
                    if (nextInput.length.toLong() + match.length > MAX_OUTPUT_CHARACTERS) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Regex collection output exceeds the configured limit",
                        )
                    }
                    if (stageIndex == stages.lastIndex) matches += match else nextInput.append(match)
                }
                if (stageIndex != stages.lastIndex) {
                    if (count == 0) return EngineResult.Success(emptyList())
                    current = nextInput.toString()
                } else return EngineResult.Success(matches)
            }
            EngineResult.Success(emptyList())
        } catch (timeout: RegexDeadlineExceeded) {
            EngineResult.Failure(EngineErrorCode.RULE_TIMEOUT, "Legado regex collection rule exceeded its time budget", timeout)
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "Legado regex collection rule could not be evaluated", error)
        }
    }


    /**
     * Bounded port of pinned AnalyzeByRegex.getElements. The final stage retains
     * each match as a row containing group 0 followed by every capture group;
     * intermediate stages concatenate full matches before evaluating the next
     * pattern, exactly as upstream does.
     */
    fun evaluateRows(
        input: String,
        expression: String,
        timeoutMilliseconds: Long = DEFAULT_TIMEOUT_MILLISECONDS,
    ): EngineResult<List<List<String>>> {
        val rule = expression.trim()
        if (rule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado regex collection rule is blank")
        }
        val stages = try {
            splitRegexStages(rule)
        } catch (error: Exception) {
            return EngineResult.Failure(EngineErrorCode.PARSE, "Malformed regex collection rule", error)
        }
        return evaluateRowsWithStages(input, stages, timeoutMilliseconds)
    }

    /** SourceRule's AnalyzeByRegex path splits stages literally on "&&" upstream. */
    fun evaluateSourceRuleRows(
        input: String,
        expression: String,
        timeoutMilliseconds: Long = DEFAULT_TIMEOUT_MILLISECONDS,
    ): EngineResult<List<List<String>>> {
        val rule = expression.trim()
        if (rule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado regex collection rule is blank")
        }
        // AnalyzeRule.getElement/getElements call splitNotBlank("&&") before
        // AnalyzeByRegex; discard empty and whitespace-only stages here.
        val stages = rule.split("&&").map { it.trim() }.filterNot { it.isBlank() }
        if (stages.isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Legado regex collection rule contains no non-blank stages",
            )
        }
        return evaluateRowsWithStages(input, stages, timeoutMilliseconds)
    }

    /**
     * AnalyzeRule passes Regex collection input through res.toString(), even when
     * the previous stage returned a non-String object. Keep that conversion at
     * this mode-specific boundary rather than in a generic stage normalizer.
     */
    fun evaluateSourceRuleRowsFromPayload(
        payload: Any?,
        expression: String,
        timeoutMilliseconds: Long = DEFAULT_TIMEOUT_MILLISECONDS,
    ): EngineResult<List<List<String>>> =
        evaluateSourceRuleRows(payload.toString(), expression, timeoutMilliseconds)

    /**
     * Pinned AnalyzeByRegex.getElement: intermediate && stages concatenate full
     * matches; the final stage returns only its first match and all capture groups.
     * Null optional captures become a typed failure rather than an uncaught NPE.
     */
    fun evaluateSourceRuleElementRow(payload: Any?, expression: String, timeoutMilliseconds: Long = DEFAULT_TIMEOUT_MILLISECONDS): EngineResult<List<String>?> {
        val rule = expression.trim()
        if (rule.isEmpty()) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado regex element rule is blank")
        // Match AnalyzeRule.getElement's splitNotBlank("&&") stage list.
        val stages = rule.split("&&").map { it.trim() }.filterNot { it.isBlank() }
        if (stages.isEmpty() || stages.size > MAX_STAGES || stages.any { it.length > MAX_PATTERN_CHARACTERS }) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex element rule exceeds the configured stage or pattern limit")
        }
        if (timeoutMilliseconds !in 1..5_000) return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Regex timeout must be between 1 and 5000ms")
        var current = payload.toString()
        if (current.length > MAX_INPUT_CHARACTERS) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex input exceeds the configured limit")
        val started = System.nanoTime()
        val deadline = timeoutMilliseconds * 1_000_000L
        return try {
            for ((stageIndex, sourcePattern) in stages.withIndex()) {
                val matcher = Pattern.compile(sourcePattern).matcher(DeadlineCharSequence(current, started, deadline))
                if (stageIndex == stages.lastIndex) {
                    if (matcher.groupCount() > MAX_CAPTURE_GROUPS) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex element rule exceeds the configured capture-group limit")
                    if (!matcher.find()) return EngineResult.Success(null)
                    val row = ArrayList<String>(matcher.groupCount() + 1)
                    for (groupIndex in 0..matcher.groupCount()) {
                        val value = matcher.group(groupIndex) ?: throw LegadoUpstreamNullCaptureException("AnalyzeByRegex.getElement capture group $groupIndex was null")
                        row += value
                    }
                    if (row.sumOf { it.length.toLong() } > MAX_OUTPUT_CHARACTERS) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex element capture output exceeds the configured limit")
                    return EngineResult.Success(row)
                }
                val nextInput = StringBuilder()
                var matches = 0
                while (matcher.find()) {
                    if (++matches > MAX_MATCHES) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex element intermediate stage produced too many matches")
                    val value = matcher.group()
                    if (nextInput.length.toLong() + value.length > MAX_OUTPUT_CHARACTERS) return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex element intermediate output exceeds the configured limit")
                    nextInput.append(value)
                }
                if (matches == 0) return EngineResult.Success(null)
                current = nextInput.toString()
            }
            EngineResult.Success(null)
        } catch (timeout: RegexDeadlineExceeded) {
            EngineResult.Failure(EngineErrorCode.RULE_TIMEOUT, "Legado regex element rule exceeded its time budget", timeout)
        } catch (error: LegadoUpstreamNullCaptureException) {
            throw error
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "Legado regex element rule could not be evaluated", error)
        }
    }

    private fun evaluateRowsWithStages(
        input: String,
        stages: List<String>,
        timeoutMilliseconds: Long,
    ): EngineResult<List<List<String>>> {
        if (input.length > MAX_INPUT_CHARACTERS) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex input exceeds the configured limit")
        }
        if (timeoutMilliseconds !in 1..5_000) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Regex timeout must be between 1 and 5000ms")
        }
        if (stages.size > MAX_STAGES || stages.any { it.isBlank() || it.length > MAX_PATTERN_CHARACTERS }) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex rule exceeds stage or pattern limits")
        }

        val started = System.nanoTime()
        val deadline = timeoutMilliseconds * 1_000_000L
        var current = input
        return try {
            for ((stageIndex, sourcePattern) in stages.withIndex()) {
                val matcher = Pattern.compile(sourcePattern).matcher(
                    DeadlineCharSequence(current, started, deadline),
                )
                if (stageIndex == stages.lastIndex) {
                    if (matcher.groupCount() > MAX_CAPTURE_GROUPS) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Regex collection exceeds the configured capture-group limit",
                        )
                    }
                    val rows = ArrayList<List<String>>()
                    var outputCharacters = 0L
                    while (matcher.find()) {
                        if (rows.size >= MAX_MATCHES) {
                            return EngineResult.Failure(
                                EngineErrorCode.UNSUPPORTED_RULE,
                                "Regex collection produced too many capture rows",
                            )
                        }
                        val row = (0..matcher.groupCount()).map { matcher.group(it).orEmpty() }
                        outputCharacters += row.sumOf { it.length.toLong() }
                        if (outputCharacters > MAX_OUTPUT_CHARACTERS) {
                            return EngineResult.Failure(
                                EngineErrorCode.UNSUPPORTED_RULE,
                                "Regex collection capture output exceeds the configured limit",
                            )
                        }
                        rows += row
                    }
                    return EngineResult.Success(rows)
                }
                val nextInput = StringBuilder()
                var count = 0
                while (matcher.find()) {
                    if (++count > MAX_MATCHES) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Regex collection intermediate stage produced too many matches",
                        )
                    }
                    val match = matcher.group()
                    if (nextInput.length.toLong() + match.length > MAX_OUTPUT_CHARACTERS) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Regex collection intermediate output exceeds the configured limit",
                        )
                    }
                    nextInput.append(match)
                }
                if (count == 0) return EngineResult.Success(emptyList())
                current = nextInput.toString()
            }
            EngineResult.Success(emptyList())
        } catch (timeout: RegexDeadlineExceeded) {
            EngineResult.Failure(EngineErrorCode.RULE_TIMEOUT, "Legado regex collection rule exceeded its time budget", timeout)
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "Legado regex collection rule could not be evaluated", error)
        }
    }

    fun evaluateScalar(
        input: String,
        expression: String,
        timeoutMilliseconds: Long = DEFAULT_TIMEOUT_MILLISECONDS,
    ): EngineResult<List<String>> {
        val rule = expression.trim()
        if (rule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Legado regex scalar rule is blank")
        }
        if (input.length > MAX_INPUT_CHARACTERS) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex input exceeds the configured limit")
        }
        if (timeoutMilliseconds !in 1..5_000) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Regex timeout must be between 1 and 5000ms")
        }
        val stages = try {
            splitRegexStages(rule)
        } catch (error: Exception) {
            return EngineResult.Failure(EngineErrorCode.PARSE, "Malformed regex scalar rule", error)
        }
        if (stages.size > MAX_STAGES || stages.any { it.isBlank() || it.length > MAX_PATTERN_CHARACTERS }) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex rule exceeds stage or pattern limits")
        }

        val started = System.nanoTime()
        val deadline = timeoutMilliseconds * 1_000_000L
        var current = input
        return try {
            for ((stageIndex, sourcePattern) in stages.withIndex()) {
                val matcher = Pattern.compile(sourcePattern).matcher(
                    DeadlineCharSequence(current, started, deadline),
                )
                if (stageIndex == stages.lastIndex) {
                    if (!matcher.find()) return EngineResult.Success(emptyList())
                    return EngineResult.Success(
                        (0..matcher.groupCount()).map { matcher.group(it).orEmpty() },
                    )
                }
                val nextInput = StringBuilder()
                var count = 0
                while (matcher.find()) {
                    if (++count > MAX_MATCHES) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Regex scalar stage produced too many matches",
                        )
                    }
                    val match = matcher.group()
                    if (nextInput.length.toLong() + match.length > MAX_OUTPUT_CHARACTERS) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Regex scalar intermediate output exceeds the configured limit",
                        )
                    }
                    nextInput.append(match)
                }
                if (count == 0) return EngineResult.Success(emptyList())
                current = nextInput.toString()
            }
            EngineResult.Success(emptyList())
        } catch (timeout: RegexDeadlineExceeded) {
            EngineResult.Failure(EngineErrorCode.RULE_TIMEOUT, "Legado regex scalar rule exceeded its time budget", timeout)
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "Legado regex scalar rule could not be evaluated", error)
        }
    }

    /**
     * Evaluate one regex predicate without the multi-stage AnalyzeRule syntax.
     * Used by legacy URL matchers that call Pattern.matcher(url).find().
     */
    fun matches(
        input: String,
        expression: String,
        timeoutMilliseconds: Long = DEFAULT_TIMEOUT_MILLISECONDS,
    ): EngineResult<Boolean> {
        if (input.length > MAX_INPUT_CHARACTERS) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex input exceeds the configured limit")
        }
        if (expression.isEmpty() || expression.length > MAX_PATTERN_CHARACTERS) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex predicate is blank or exceeds the configured limit")
        }
        if (timeoutMilliseconds !in 1..5_000) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Regex timeout must be between 1 and 5000ms")
        }
        val pattern = try {
            Pattern.compile(expression)
        } catch (error: Exception) {
            return EngineResult.Failure(EngineErrorCode.PARSE, "Regex predicate could not be compiled", error)
        }
        val started = System.nanoTime()
        val deadline = timeoutMilliseconds * 1_000_000L
        return try {
            EngineResult.Success(pattern.matcher(DeadlineCharSequence(input, started, deadline)).find())
        } catch (timeout: RegexDeadlineExceeded) {
            EngineResult.Failure(EngineErrorCode.RULE_TIMEOUT, "Regex predicate exceeded its time budget", timeout)
        } catch (error: Exception) {
            EngineResult.Failure(EngineErrorCode.PARSE, "Regex predicate could not be evaluated", error)
        }
    }

    /**
     * Bounded implementation of AnalyzeRule's `##regex##replacement` suffix.
     * The deadline-aware CharSequence prevents a pathological replacement
     * expression from monopolizing the source parser thread.
     */
    fun replace(
        input: String,
        expression: String,
        replacement: String,
        replaceFirst: Boolean = false,
        timeoutMilliseconds: Long = DEFAULT_TIMEOUT_MILLISECONDS,
    ): EngineResult<String> {
        if (input.length > MAX_INPUT_CHARACTERS) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex replacement input exceeds the configured limit")
        }
        if (expression.length > MAX_PATTERN_CHARACTERS) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Regex replacement pattern exceeds the configured limit")
        }
        if (expression.isEmpty()) return EngineResult.Success(input)
        if (timeoutMilliseconds !in 1..5_000) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Regex timeout must be between 1 and 5000ms")
        }
        val compiled = try {
            Pattern.compile(expression)
        } catch (_: Exception) {
            val literal = if (replaceFirst) {
                input.replaceFirst(expression, replacement)
            } else {
                input.replace(expression, replacement)
            }
            return if (literal.length <= MAX_OUTPUT_CHARACTERS) {
                EngineResult.Success(literal)
            } else {
                EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Regex replacement output exceeds the configured limit",
                )
            }
        }
        val started = System.nanoTime()
        val deadline = timeoutMilliseconds * 1_000_000L
        return try {
            val matcher = compiled.matcher(DeadlineCharSequence(input, started, deadline))
            val output = StringBuffer()
            if (replaceFirst) {
                if (!matcher.find()) return EngineResult.Success(input)
                matcher.appendReplacement(output, replacement)
            } else {
                while (matcher.find()) {
                    matcher.appendReplacement(output, replacement)
                    if (output.length > MAX_OUTPUT_CHARACTERS) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Regex replacement output exceeds the configured limit",
                        )
                    }
                }
            }
            // appendTail is required in both modes; without it replaceFirst
            // silently truncates everything after the first match.
            matcher.appendTail(output)
            if (output.length > MAX_OUTPUT_CHARACTERS) {
                EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Regex replacement output exceeds the configured limit",
                )
            } else {
                EngineResult.Success(output.toString())
            }
        } catch (timeout: RegexDeadlineExceeded) {
            EngineResult.Failure(EngineErrorCode.RULE_TIMEOUT, "Legado regex replacement exceeded its time budget", timeout)
        } catch (_: Exception) {
            // Upstream falls back to literal replacement if regex replacement syntax fails.
            EngineResult.Success(
                if (replaceFirst) input.replaceFirst(expression, replacement)
                else input.replace(expression, replacement),
            )
        }
    }

    /**
     * Exact SourceRule suffix behavior from the pinned AnalyzeRule.replaceRegex:
     * normal mode replaces across the input; the ### mode returns only the first
     * matched substring after replacement, and returns an empty string on no match.
     */
    fun replaceSourceRule(
        input: String,
        expression: String,
        replacement: String,
    ): EngineResult<String> = replaceSourceRule(input, expression, replacement, false)

    fun replaceSourceRule(
        input: String,
        expression: String,
        replacement: String,
        replaceFirst: Boolean,
    ): EngineResult<String> {
        if (!replaceFirst) return replace(
            input = input,
            expression = expression,
            replacement = replacement,
            replaceFirst = false,
        )
        if (input.length > MAX_INPUT_CHARACTERS || expression.length > MAX_PATTERN_CHARACTERS) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "SourceRule first-replacement input or pattern exceeds the configured limit",
            )
        }
        if (expression.isEmpty()) return EngineResult.Success(input)
        if (replacement.length > MAX_OUTPUT_CHARACTERS) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "SourceRule first-replacement output exceeds the configured limit",
            )
        }
        val pattern = try {
            Pattern.compile(expression)
        } catch (_: Exception) {
            return EngineResult.Success(replacement)
        }
        val started = System.nanoTime()
        return try {
            val matcher = pattern.matcher(DeadlineCharSequence(
                input,
                started,
                DEFAULT_TIMEOUT_MILLISECONDS * 1_000_000L,
            ))
            if (!matcher.find()) {
                EngineResult.Success("")
            } else {
                val matchedText = matcher.group()
                val replaced = try {
                    pattern.matcher(DeadlineCharSequence(
                    matchedText,
                    started,
                    DEFAULT_TIMEOUT_MILLISECONDS * 1_000_000L,
                )).replaceFirst(replacement)
                } catch (_: Exception) {
                    replacement
                }
                if (replaced.length > MAX_OUTPUT_CHARACTERS) {
                    EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "SourceRule first-replacement output exceeds the configured limit",
                    )
                } else {
                    EngineResult.Success(replaced)
                }
            }
        } catch (timeout: RegexDeadlineExceeded) {
            EngineResult.Failure(
                EngineErrorCode.RULE_TIMEOUT,
                "Legado SourceRule first replacement exceeded its time budget",
                timeout,
            )
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Legado SourceRule first replacement could not be evaluated",
                error,
            )
        }
    }

    /** Split Legado regex stages without treating quote characters as tokenizer strings. */
    private fun splitRegexStages(expression: String): List<String> {
        val stages = ArrayList<String>()
        var start = 0
        var index = 0
        var escaped = false
        var characterClassDepth = 0
        var groupDepth = 0
        while (index < expression.length) {
            val char = expression[index]
            if (escaped) {
                escaped = false
                index++
                continue
            }
            if (char == '\\') {
                escaped = true
                index++
                continue
            }
            if (characterClassDepth > 0) {
                when (char) {
                    '[' -> characterClassDepth++
                    ']' -> characterClassDepth--
                }
                index++
                continue
            }
            when (char) {
                '[' -> { characterClassDepth = 1; index++ }
                '(' -> { groupDepth++; index++ }
                ')' -> { if (groupDepth > 0) groupDepth--; index++ }
                '&' -> if (groupDepth == 0 && expression.startsWith("&&", index)) {
                    stages += expression.substring(start, index).trim()
                    index += 2
                    start = index
                } else index++
                else -> index++
            }
        }
        stages += expression.substring(start).trim()
        return stages
    }


    private class RegexDeadlineExceeded : RuntimeException("Regex evaluation deadline exceeded")

    private class DeadlineCharSequence(
        private val delegate: CharSequence,
        private val startedAt: Long,
        private val budgetNanos: Long,
    ) : CharSequence {
        override val length: Int
            get() { checkDeadline(); return delegate.length }

        override fun get(index: Int): Char {
            checkDeadline()
            return delegate[index]
        }

        override fun subSequence(startIndex: Int, endIndex: Int): CharSequence {
            checkDeadline()
            return DeadlineCharSequence(delegate.subSequence(startIndex, endIndex), startedAt, budgetNanos)
        }

        override fun toString(): String {
            checkDeadline()
            return delegate.toString()
        }

        private fun checkDeadline() {
            if (System.nanoTime() - startedAt >= budgetNanos) throw RegexDeadlineExceeded()
        }
    }
}
