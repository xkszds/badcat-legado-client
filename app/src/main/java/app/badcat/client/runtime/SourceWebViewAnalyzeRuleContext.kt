package app.badcat.client.runtime

import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoRegexElementEvaluator
import app.badcat.engine.LegadoRuleExpressionDispatcher
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import app.badcat.engine.SourceDocument
import app.badcat.engine.WebUrlResolver
import com.google.gson.JsonParser

/**
 * Request-local AnalyzeRule adapter for a rule-mode WebView.
 *
 * Implements the synchronous string/list SourceRule path, @put/@get
 * interpolation and ##regex##replacement handling. JS and WebJS still require
 * their real upstream execution hosts and are deliberately rejected here.
 */
internal class SourceWebViewAnalyzeRuleContext(
    content: String,
    baseUrl: String,
    redirectUrl: String? = null,
    private val contentType: String? = "text/html",
    private val variableReader: (String) -> String? = { null },
    private val variableWriter: (String, String) -> Unit = { _, _ -> },
    initialLocalVariables: Map<String, String> = emptyMap(),
) {
    private var currentContent = content
    private var currentBaseUrl = validateHttpUrl(baseUrl)
    private var currentRedirectUrl = redirectUrl?.let(::validateHttpUrl)
    private val localVariables = LinkedHashMap<String, String>().apply {
        require(initialLocalVariables.size <= MAX_LOCAL_VARIABLES) {
            "AnalyzeRule local variable count exceeds the limit"
        }
        initialLocalVariables.forEach { (key, value) ->
            validateVariable(key, value)
            put(key, value)
        }
    }

    @Synchronized fun getString(rule: String): String = getString(rule, null, false)
    @Synchronized fun getString(rule: String, content: String): String = getString(rule, content, false)

    @Synchronized
    fun getString(rule: String, content: String?, isUrl: Boolean): String {
        if (rule.isEmpty()) return ""
        val value = evaluateSourceRule(rule, content ?: currentContent, 0).joinToString("\n")
        if (!isUrl) return value
        return if (value.isBlank()) currentBaseUrl else resolveAgainstRedirect(value)
    }

    @Synchronized fun getStringList(rule: String): Array<String> = getStringList(rule, null, false)
    @Synchronized fun getStringList(rule: String, content: String): Array<String> = getStringList(rule, content, false)

    @Synchronized
    fun getStringList(rule: String, content: String?, isUrl: Boolean): Array<String> {
        if (rule.isEmpty()) return emptyArray()
        val values = evaluateSourceRule(rule, content ?: currentContent, 0)
        if (!isUrl) return values.toTypedArray()
        val seen = LinkedHashSet<String>()
        values.forEach { if (it.isNotBlank()) seen += resolveAgainstRedirect(it) }
        return seen.toTypedArray()
    }

    /** Host-side element APIs preserve CSS wrappers and regex capture arrays. */
    @Synchronized
    fun getElement(rule: String): Any? {
        if (rule.isBlank()) return null
        val prepared = prepareRule(rule, currentContent, 0)
        if (prepared.expression.startsWith(":")) {
            return when (val result = LegadoRegexElementEvaluator.evaluateScalar(
                currentContent,
                prepared.expression.substring(1),
            )) {
                is EngineResult.Failure -> fail(result)
                is EngineResult.Success -> result.value
            }
        }
        val elements = selectElementFragments(prepared.expression, currentContent)
        if (prepared.replacementRegex.isNotEmpty()) return replaceValue(elements.joinToString(""), prepared)
        return LegadoSourceElementList(
            LegadoSourceElement.fromSelection(elements, currentRedirectUrl ?: currentBaseUrl),
        )
    }

    @Synchronized
    fun getElements(rule: String): List<Any> {
        if (rule.isBlank()) return emptyList()
        val prepared = prepareRule(rule, currentContent, 0)
        if (prepared.expression.startsWith(":")) {
            return when (val result = LegadoRegexElementEvaluator.evaluateGroups(
                currentContent,
                prepared.expression.substring(1),
            )) {
                is EngineResult.Failure -> fail(result)
                is EngineResult.Success -> result.value
            }
        }
        return selectElementFragments(prepared.expression, currentContent).map {
            LegadoSourceElement(it, currentRedirectUrl ?: currentBaseUrl)
        }
    }

    @Synchronized
    fun setContent(content: String): String {
        require(content.toByteArray(Charsets.UTF_8).size <= MAX_CONTENT_BYTES) {
            "AnalyzeRule content exceeds the 8 MiB limit"
        }
        currentContent = content
        return content
    }

    @Synchronized
    fun setContent(content: String, baseUrl: String?): String {
        val value = setContent(content)
        if (!baseUrl.isNullOrBlank()) currentBaseUrl = validateHttpUrl(baseUrl)
        return value
    }

    @Synchronized fun setBaseUrl(baseUrl: String): String {
        currentBaseUrl = validateHttpUrl(baseUrl)
        return currentBaseUrl
    }

    @Synchronized fun setRedirectUrl(url: String): String {
        currentRedirectUrl = validateHttpUrl(url)
        return currentRedirectUrl!!
    }

    @Synchronized fun setLocal(key: String, value: String): String {
        validateVariable(key, value)
        localVariables[key] = value
        return value
    }

    @Synchronized fun getVariable(key: String): String =
        localVariables[key] ?: variableReader(key).orEmpty()

    private data class PreparedRule(
        val expression: String,
        val replacementRegex: String,
        val replacement: String,
        val replaceFirst: Boolean,
    )

    private fun evaluateSourceRule(rule: String, content: String, depth: Int): List<String> {
        val prepared = prepareRule(rule, content, depth)
        val values = if (prepared.expression.isBlank()) {
            content.split("\n")
        } else {
            evaluateSelector(prepared.expression, content)
        }
        if (prepared.replacementRegex.isEmpty()) return values
        return values.map { replaceValue(it, prepared) }
    }

    /**
     * Mirrors pinned SourceRule.makeUpRule order: @put writes, @get and nested
     * {{rule}} substitutions, then parsing of the ##regex##replacement suffix.
     */
    private fun prepareRule(rule: String, content: String, depth: Int): PreparedRule {
        require(depth <= MAX_RULE_RECURSION) { "AnalyzeRule nested rule depth exceeded" }
        var expression = rule
        val putRules = extractPutRules(expression)
        expression = putRules.first
        putRules.second.forEach { (key, valueRule) ->
            val value = evaluateSourceRule(valueRule, content, depth + 1).joinToString("\n")
            validateVariable(key, value)
            variableWriter(key, value)
        }

        expression = GET_RULE.replace(expression) { match ->
            getVariable(match.groupValues[1].trim())
        }
        expression = INTERPOLATION.replace(expression) { match ->
            val nested = match.groupValues[1].trim()
            require(nested.isNotEmpty()) { "AnalyzeRule interpolation is blank" }
            if (isNestedRule(nested)) {
                evaluateSourceRule(nested, content, depth + 1).joinToString("\n")
            } else {
                throw UnsupportedOperationException(
                    "AnalyzeRule {{JavaScript}} interpolation requires the pinned Rhino AnalyzeRule host",
                )
            }
        }

        require(!JS_RULE.containsMatchIn(expression)) {
            "AnalyzeRule JavaScript rule segments require the pinned Rhino AnalyzeRule host"
        }
        require(!WEB_JS_RULE.containsMatchIn(expression)) {
            "AnalyzeRule WebJS rule segments require the isolated WebView execution host"
        }

        val pieces = expression.split("##", limit = 4)
        return PreparedRule(
            expression = pieces.firstOrNull().orEmpty().trim(),
            replacementRegex = pieces.getOrNull(1).orEmpty(),
            replacement = pieces.getOrNull(2).orEmpty(),
            replaceFirst = pieces.size > 3,
        )
    }

    private fun extractPutRules(input: String): Pair<String, Map<String, String>> {
        val output = StringBuilder()
        val values = LinkedHashMap<String, String>()
        var index = 0
        while (index < input.length) {
            val marker = input.indexOf("@put:", index, ignoreCase = true)
            if (marker < 0) {
                output.append(input.substring(index))
                break
            }
            output.append(input.substring(index, marker))
            var open = marker + 5
            while (open < input.length && input[open].isWhitespace()) open++
            require(open < input.length && input[open] == '{') {
                "AnalyzeRule @put requires a JSON object"
            }
            val close = findJsonObjectEnd(input, open)
            val json = JsonParser.parseString(input.substring(open, close + 1))
            require(json.isJsonObject) { "AnalyzeRule @put value must be a JSON object" }
            json.asJsonObject.entrySet().forEach { (key, value) ->
                require(value.isJsonPrimitive || value.isJsonNull) {
                    "AnalyzeRule @put values must be scalar"
                }
                values[key] = if (value.isJsonNull) "" else value.asString
            }
            index = close + 1
        }
        return output.toString() to values
    }

    private fun findJsonObjectEnd(value: String, start: Int): Int {
        var depth = 0
        var quoted = false
        var escaped = false
        for (index in start until value.length) {
            val char = value[index]
            if (quoted) {
                if (escaped) escaped = false
                else if (char == '\\') escaped = true
                else if (char == '"') quoted = false
                continue
            }
            when (char) {
                '"' -> quoted = true
                '{' -> depth++
                '}' -> if (--depth == 0) return index
            }
        }
        throw IllegalArgumentException("AnalyzeRule @put JSON object is not closed")
    }

    private fun isNestedRule(value: String): Boolean =
        value.startsWith("@") || value.startsWith("$.") || value.startsWith("$[") ||
            value.startsWith("//") || value.startsWith("/")

    private fun evaluateSelector(expression: String, content: String): List<String> {
        require(!expression.startsWith(":") && !expression.startsWith("@regex:", true)) {
            "Regex capture rules are only valid for AnalyzeRule element APIs"
        }
        val document = SourceDocument(
            url = currentRedirectUrl ?: currentBaseUrl,
            body = content,
            contentType = contentType,
        )
        return when (val result = LegadoRuleExpressionDispatcher.evaluate(document, expression)) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }
    }

    private fun selectElementFragments(expression: String, content: String): List<String> {
        require(!expression.startsWith("@js:", true) && !expression.startsWith("@webjs:", true)) {
            "AnalyzeRule script element rules require their upstream execution host"
        }
        require(!expression.startsWith("@xpath:", true) && !expression.startsWith("@json:", true) &&
            !expression.startsWith("@jsonpath:", true) && !expression.startsWith("$") &&
            !expression.startsWith("/")) {
            "AnalyzeRule XPath/JSON element objects require the upstream parser model"
        }
        val document = SourceDocument(
            url = currentRedirectUrl ?: currentBaseUrl,
            body = content,
            contentType = contentType,
        )
        return when (val result = LegadoRuleExpressionDispatcher.evaluateElements(document, expression)) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }
    }

    private fun replaceValue(value: String, prepared: PreparedRule): String =
        when (val result = LegadoRegexElementEvaluator.replace(
            value,
            prepared.replacementRegex,
            prepared.replacement,
            prepared.replaceFirst,
        )) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }

    private fun resolveAgainstRedirect(value: String): String =
        WebUrlResolver.resolve(currentRedirectUrl ?: currentBaseUrl, value)

    private fun validateVariable(key: String, value: String) {
        require(key.isNotBlank() && key.length <= MAX_VARIABLE_KEY_CHARS) {
            "AnalyzeRule variable key is blank or too long"
        }
        require(value.length <= MAX_VARIABLE_VALUE_CHARS) {
            "AnalyzeRule variable value exceeds the size limit"
        }
    }

    private fun fail(result: EngineResult.Failure): Nothing =
        throw IllegalArgumentException(
            "AnalyzeRule selector failed (" + result.code + "): " + result.message,
            result.cause,
        )

    private fun validateHttpUrl(value: String): String {
        require(value.length <= MAX_URL_CHARS) { "AnalyzeRule URL exceeds the size limit" }
        return WebUrlResolver.resolve(value, value)
    }

    private companion object {
        const val MAX_CONTENT_BYTES = 8 * 1024 * 1024
        const val MAX_URL_CHARS = 8 * 1024
        const val MAX_VARIABLE_KEY_CHARS = 128
        const val MAX_VARIABLE_VALUE_CHARS = 64 * 1024
        const val MAX_LOCAL_VARIABLES = 256
        const val MAX_RULE_RECURSION = 8
        val GET_RULE = Regex("@get:\\{([^{}]+)}", RegexOption.IGNORE_CASE)
        val INTERPOLATION = Regex("\\{\\{([\\s\\S]*?)}}")
        val JS_RULE = Regex("<js>[\\s\\S]*?</js>|@js:[\\s\\S]*", RegexOption.IGNORE_CASE)
        val WEB_JS_RULE = Regex("@webjs:[\\s\\S]+", RegexOption.IGNORE_CASE)
    }
}
