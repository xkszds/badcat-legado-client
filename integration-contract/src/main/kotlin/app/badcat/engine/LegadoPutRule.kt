package app.badcat.engine

/**
 * Resolves Legado's AnalyzeRule @put:{key:rule,...} directives.
 * Upstream syntax is not necessarily JSON: keys and selector expressions are
 * commonly unquoted (for example @put:{cid:chapter_id}).
 */
object LegadoPutRule {
    data class Assignment(val key: String, val rule: String, val literal: Boolean)
    data class Parsed(val expression: String, val assignments: List<Assignment>)

    fun parse(expression: String): EngineResult<Parsed> {
        val assignments = mutableListOf<Assignment>()
        val ranges = mutableListOf<IntRange>()
        var searchFrom = 0
        while (searchFrom < expression.length) {
            val marker = expression.indexOf("@put:", searchFrom, ignoreCase = true)
            if (marker < 0) break
            val start = marker + 5
            if (start >= expression.length || expression[start] != '{') {
                return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Malformed Legado @put directive")
            }
            val end = findClosingBrace(expression, start)
                ?: return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unclosed Legado @put directive")
            val entries = splitTopLevel(expression.substring(start + 1, end), ',')
            val parsedEntries = entries.mapNotNull { entry ->
                val separator = findTopLevelColon(entry)
                if (separator <= 0) null else {
                    val key = unquote(entry.substring(0, separator).trim())
                    val rawRule = entry.substring(separator + 1).trim()
                    // Quotes delimit a rule value; they do not make it a literal.
                    // Upstream AnalyzeRule evaluates quoted selectors through getString too.
                    val rule = unquote(rawRule)
                    if (key.isBlank() || rule.isBlank()) null else Assignment(key, rule, literal = false)
                }
            }
            if (parsedEntries.isEmpty() || parsedEntries.size != entries.size) {
                return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Invalid Legado @put assignments")
            }
            assignments += parsedEntries
            ranges += marker..end
            searchFrom = end + 1
            if (assignments.size > MAX_VARIABLE_OPERATIONS) {
                return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Too many Legado @put assignments in one rule")
            }
        }
        var cleaned = expression
        ranges.asReversed().forEach { cleaned = cleaned.removeRange(it) }
        return EngineResult.Success(Parsed(cleaned.trim(), assignments))
    }
    /** A sole @get token yields a stored value, not another selector expression. */
    fun isDirectGet(expression: String): Boolean {
        val parsed = parse(expression.trim())
        return parsed is EngineResult.Success && GET_PATTERN.matches(parsed.value.expression.trim())
    }

    suspend fun resolve(
        source: BookSource,
        expression: String,
        document: SourceDocument,
        runtime: SourceScriptRuntime,
        regexGroups: List<String>? = null,
        localVariables: MutableMap<String, String>? = null,
        bookUrl: String? = null,
        chapterUrl: String? = null,
        analyzeRuleContext: SourceAnalyzeRuleContext? = null,
    ): EngineResult<String> {
        val parsed = when (val result = parse(expression)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        for (assignment in parsed.assignments) {
            val value = when {
                assignment.literal -> assignment.rule
                assignment.rule.startsWith("@js:", true) ||
                    assignment.rule.startsWith("javascript:", true) -> {
                    val script = assignment.rule.substringAfter(':').trim()
                    if (script.isBlank()) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Legado @put JavaScript assignment '${assignment.key}' is blank",
                        )
                    }
                    val context = analyzeRuleContext?.copy(
                        localVariables = localVariables ?: analyzeRuleContext.localVariables,
                    ) ?: SourceAnalyzeRuleContext(
                        key = document.key,
                        page = document.page,
                        book = bookUrl?.let { mapOf("bookUrl" to it) }.orEmpty(),
                        chapter = chapterUrl?.let { mapOf("url" to it) }.orEmpty(),
                        bookUrl = bookUrl,
                        chapterUrl = chapterUrl,
                        localVariables = localVariables ?: java.util.concurrent.ConcurrentHashMap(),
                    )
                    when (val evaluated = runtime.evaluateAnalyzeRule(
                        source,
                        script,
                        mapOf(
                            "result" to document.body,
                            "baseUrl" to document.url,
                            "sourceUrl" to source.id,
                            "sourceId" to source.id,
                            "sourceName" to source.name,
                            "ruleName" to "put:${assignment.key}",
                            "key" to document.key,
                            "page" to document.page.toString(),
                        ),
                        context,
                    )) {
                        is EngineResult.Failure -> return evaluated
                        is EngineResult.Success -> evaluated.value
                    }
                }
                else -> {
                    val rule = normalizeJsonRule(document.body, assignment.rule)
                    when (val result = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                        is EngineResult.Failure -> return result
                        is EngineResult.Success -> LegadoRuleExpressionDispatcher.firstScalarValue(rule, result.value)
                            ?.trim()?.takeIf(String::isNotEmpty)
                    } ?: continue
                }
            }
            localVariables?.set(assignment.key, value)
            val scopedKey = variableStorageKey(bookUrl, chapterUrl, assignment.key)
            if (scopedKey != null || localVariables == null) {
                when (val stored = runtime.putString(source, scopedKey ?: assignment.key, value)) {
                    is EngineResult.Failure -> return stored
                    is EngineResult.Success -> Unit
                }
            }
        }
        // SourceRule.makeUpRule() expands capture placeholders from the
        // current regex row, but only after @put directives have been split
        // out. Expand the rule expression before @get values are inserted so
        // literal "$1" text stored in a variable is not reinterpreted.
        val captureParsed = LegadoRuleReplacement.parse(parsed.expression)
        var expanded = if (regexGroups == null) {
            // Upstream SourceRule.makeUpRule leaves $n untouched when the
            // previous stage did not produce a List<String?> result.
            parsed.expression
        } else {
            // Legado's regexPattern is exactly \\$\\d{1,2}: $100 is
            // interpreted as capture 10 followed by the literal "0".
            // A missing capture on a list result contributes an empty string.
            val captureToken = Regex("""\\$(\\d{1,2})""")
            val captureExpanded = captureToken.replace(captureParsed.expression) { match ->
                regexGroups.getOrNull(match.groupValues[1].toIntOrNull() ?: -1).orEmpty()
            }
            captureParsed.withExpression(captureExpanded).toRuleString()
        }
        val getMatches = GET_PATTERN.findAll(expanded).toList()
        if (getMatches.size > MAX_VARIABLE_OPERATIONS) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Too many Legado @get operations in one rule")
        }
        for (match in getMatches.asReversed()) {
            val key = match.groupValues[1].trim()
            if (key.isBlank() || key.length > MAX_VARIABLE_KEY_CHARS) {
                return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Invalid Legado @get variable name")
            }
            val localValue = localVariables?.get(key)
            val loaded = if (localValue != null) EngineResult.Success(localValue)
                else when {
                    key == "bookName" -> EngineResult.Success(analyzeRuleContext?.book?.get("name").orEmpty())
                    key == "title" -> EngineResult.Success(
                        analyzeRuleContext?.title ?: analyzeRuleContext?.chapter?.get("title").orEmpty(),
                    )
                    else -> readScopedVariable(runtime, source, key, bookUrl, chapterUrl)
                }
            val value = when (loaded) {
                is EngineResult.Failure -> return loaded
                is EngineResult.Success -> loaded.value
            }
            expanded = expanded.replaceRange(match.range, value)
        }
        return EngineResult.Success(expanded)
    }

    private suspend fun readScopedVariable(
        runtime: SourceScriptRuntime,
        source: BookSource,
        key: String,
        bookUrl: String?,
        chapterUrl: String?,
    ): EngineResult<String> {
        val scopedKeys = buildList {
            if (!chapterUrl.isNullOrBlank()) add(variableStorageKey(bookUrl, chapterUrl, key))
            if (!bookUrl.isNullOrBlank()) add(variableStorageKey(bookUrl, null, key))
            add(key)
        }.filterNotNull().distinct()
        for (scopedKey in scopedKeys) {
            when (val loaded = runtime.getString(source, scopedKey)) {
                is EngineResult.Failure -> return loaded
                is EngineResult.Success -> loaded.value?.takeIf(String::isNotEmpty)?.let {
                    return EngineResult.Success(it)
                }
            }
        }
        return EngineResult.Success("")
    }

    fun variableStorageKey(bookUrl: String?, chapterUrl: String?, key: String): String? {
        if (bookUrl.isNullOrBlank()) return null
        val encoder = java.util.Base64.getUrlEncoder().withoutPadding()
        fun encode(value: String) = encoder.encodeToString(value.toByteArray(Charsets.UTF_8))
        val scope = if (chapterUrl.isNullOrBlank()) "book" else "chapter"
        val identity = if (chapterUrl.isNullOrBlank()) bookUrl else bookUrl + "\u0000" + chapterUrl
        return "__legado_" + scope + "_variable__:" + encode(identity) + ":" + encode(key)
    }

    private fun normalizeJsonRule(body: String, rule: String): String {
        val value = rule.trim()
        val json = body.trimStart().let { it.startsWith("{") || it.startsWith("[") }
        val barePath = value.matches(Regex("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*"))
        return if (json && barePath && !value.startsWith("$")) "$.$value" else value
    }

    private fun findClosingBrace(value: String, start: Int): Int? {
        var depth = 0
        var quote: Char? = null
        var escaped = false
        for (index in start until value.length) {
            val char = value[index]
            if (quote != null) {
                if (escaped) escaped = false
                else if (char == '\\') escaped = true
                else if (char == quote) quote = null
            } else when (char) {
                '\'', '"' -> quote = char
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return index
                }
            }
        }
        return null
    }

    private fun splitTopLevel(value: String, delimiter: Char): List<String> {
        val parts = mutableListOf<String>()
        var quote: Char? = null
        var escaped = false
        var depth = 0
        var start = 0
        value.forEachIndexed { index, char ->
            if (quote != null) {
                if (escaped) escaped = false
                else if (char == '\\') escaped = true
                else if (char == quote) quote = null
            } else when (char) {
                '\'', '"' -> quote = char
                '{', '[', '(' -> depth++
                '}', ']', ')' -> if (depth > 0) depth--
                delimiter -> if (depth == 0) {
                    parts += value.substring(start, index).trim()
                    start = index + 1
                }
            }
        }
        parts += value.substring(start).trim()
        return parts
    }

    private fun findTopLevelColon(value: String): Int {
        var quote: Char? = null
        var escaped = false
        var depth = 0
        value.forEachIndexed { index, char ->
            if (quote != null) {
                if (escaped) escaped = false
                else if (char == '\\') escaped = true
                else if (char == quote) quote = null
            } else when (char) {
                '\'', '"' -> quote = char
                '{', '[', '(' -> depth++
                '}', ']', ')' -> if (depth > 0) depth--
                ':' -> if (depth == 0) return index
            }
        }
        return -1
    }

    private const val MAX_VARIABLE_OPERATIONS = 32
    private const val MAX_VARIABLE_KEY_CHARS = 256
    private val GET_PATTERN = Regex("""@get:\{([^}]+?)\}""", RegexOption.IGNORE_CASE)

    private fun unquote(value: String): String =
        if (value.length >= 2 && (value.first() == '"' || value.first() == '\'') && value.last() == value.first()) {
            value.substring(1, value.length - 1)
        } else value
}
