package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoAnalyzeRuleStageHost
import app.badcat.engine.LegadoRuleElementValue
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import app.badcat.engine.LegadoRuleExpressionDispatcher
import app.badcat.engine.LegadoSourceRuleMode
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceDocument
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceScriptRuntime

/**
 * Android production host for the platform-neutral ordered AnalyzeRule pipeline.
 *
 * WebJS is deliberately dispatched only to the isolated WebView executor. Rhino
 * receives only string-compatible values because its current binding contract is
 * string based; typed DOM/JSON values are not silently flattened at that boundary.
 */
internal class AndroidLegadoAnalyzeRuleStageHost(
    private val source: BookSource,
    private val request: SourceHttpRequest,
    private val document: SourceDocument,
    private val ruleContext: SourceAnalyzeRuleContext,
    private val scriptRuntime: SourceScriptRuntime,
    private val webJsExecutor: AndroidWebJsAnalyzeRuleStageExecutor,
) : LegadoAnalyzeRuleStageHost {

    override suspend fun evaluate(
        mode: LegadoSourceRuleMode,
        expression: String,
        input: Any?,
    ): EngineResult<Any?> {
        if (expression.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "AnalyzeRule stage expression is blank",
            )
        }
        return when (mode) {
            LegadoSourceRuleMode.DEFAULT,
            LegadoSourceRuleMode.XPATH,
            LegadoSourceRuleMode.JSON -> evaluateSelector(mode, expression, input)
            LegadoSourceRuleMode.REGEX -> evaluateRegex(expression, input)
            LegadoSourceRuleMode.JAVASCRIPT -> evaluateRhino(expression, input)
            LegadoSourceRuleMode.WEB_JAVASCRIPT -> evaluateWebJs(expression, input)
        }
    }

    private fun evaluateSelector(
        mode: LegadoSourceRuleMode,
        expression: String,
        input: Any?,
    ): EngineResult<Any?> {
        if (mode == LegadoSourceRuleMode.DEFAULT) {
            evaluateNativeCssStage(expression, input)?.let { return it }
        }
        if (mode == LegadoSourceRuleMode.XPATH) {
            val xpathExpression = expression.trim().let {
                if (it.startsWith("@xpath:", ignoreCase = true)) it.substringAfter(':').trim() else it
            }
            when (input) {
                is LegadoXPathNodeValue ->
                    return EngineResult.Success(input.sel(xpathExpression))
                is LegadoRuleElementValue.XPathNode ->
                    return EngineResult.Success(LegadoXPathNodeValue(input).sel(xpathExpression))
                is List<*> -> {
                    if (input.isEmpty()) return EngineResult.Success(emptyList<Any>())
                    if (input.all { it is LegadoXPathNodeValue }) {
                        return EngineResult.Success(input.flatMap { (it as LegadoXPathNodeValue).sel(xpathExpression) })
                    }
                    if (input.all { it is LegadoRuleElementValue.XPathNode }) {
                        return EngineResult.Success(input.flatMap {
                            LegadoXPathNodeValue(it as LegadoRuleElementValue.XPathNode).sel(xpathExpression)
                        })
                    }
                    if (input.any { it is LegadoXPathNodeValue || it is LegadoRuleElementValue.XPathNode }) {
                        return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "A mixed collection cannot be used as native XPath input",
                        )
                    }
                }
            }
        }
        val body = when (input) {
            null -> document.body
            is String -> input
            else -> if (mode == LegadoSourceRuleMode.JSON) {
                val jsonValue = when (input) {
                    is LegadoRuleElementValue.JsonValue -> input.value
                    is LegadoRuleExpressionDispatcher.CollectionElement -> when (val typed = input.typedValue) {
                        is LegadoRuleElementValue.JsonValue -> typed.value
                        null -> input.value
                        else -> return EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "A non-JSON typed value cannot be consumed by a JSONPath stage",
                        )
                    }
                    is List<*> -> input.map { item ->
                        when (item) {
                            is LegadoRuleElementValue.JsonValue -> normalizeJsonInput(item.value)
                            is LegadoRuleExpressionDispatcher.CollectionElement -> {
                                val typed = item.typedValue
                                if (typed != null && typed !is LegadoRuleElementValue.JsonValue) {
                                    return EngineResult.Failure(
                                        EngineErrorCode.UNSUPPORTED_RULE,
                                        "A non-JSON typed collection value cannot be consumed by a JSONPath stage",
                                    )
                                }
                                normalizeJsonInput((typed as? LegadoRuleElementValue.JsonValue)?.value ?: item.value)
                            }
                            else -> normalizeJsonInput(item)
                        }
                    }
                    is LegadoRuleElementValue.JsonValue -> normalizeJsonInput(input.value)
                    is LegadoRuleExpressionDispatcher.CollectionElement -> {
                        val typed = input.typedValue
                        if (typed != null && typed !is LegadoRuleElementValue.JsonValue) {
                            return EngineResult.Failure(
                                EngineErrorCode.UNSUPPORTED_RULE,
                                "A non-JSON typed value cannot be consumed by a JSONPath stage",
                            )
                        }
                        normalizeJsonInput((typed as? LegadoRuleElementValue.JsonValue)?.value ?: input.value)
                    }
                    else -> normalizeJsonInput(input)
                }
                runCatching { com.google.gson.Gson().toJson(jsonValue) }.getOrElse {
                    return EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "Unable to serialize the previous typed JSON stage result",
                        it,
                    )
                }
            } else {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "A structured result cannot be used as CSS/XPath input without native node context",
                )
            }
        }
        val stageDocument = document.copy(body = body)
        val rule = when (mode) {
            LegadoSourceRuleMode.XPATH ->
                if (expression.startsWith("@xpath:", true)) expression else "@xpath:$expression"
            LegadoSourceRuleMode.JSON ->
                if (expression.startsWith("@jsonpath:", true) || expression.startsWith("@json:", true)) expression
                else "@jsonpath:$expression"
            else -> expression
        }
        val selected = when (val result = LegadoRuleExpressionDispatcher.evaluateElementsWithCaptures(stageDocument, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val cssElements = LegadoSourceElement.fromSelection(
            selected.mapNotNull { (it.typedValue as? LegadoRuleElementValue.CssElement)?.html },
            stageDocument.url,
            sourceHtml = stageDocument.body,
        )
        var cssIndex = 0
        val values = selected.map { item ->
            when (val typed = item.typedValue) {
                is LegadoRuleElementValue.JsonValue -> typed.value
                is LegadoRuleElementValue.XPathNode -> LegadoXPathNodeValue(typed)
                is LegadoRuleElementValue.CssElement -> cssElements[cssIndex++]
                is LegadoRuleElementValue.RegexCapture -> typed.groups
                null -> item.value
            }
        }
        return EngineResult.Success(values)
    }

    /**
     * Normalize values from JsonPath's provider (which may return provider-specific
     * Map/List implementations) into plain JVM JSON containers before re-parsing
     * them as the next ordered JSONPath stage's document.
     */
    /**
     * Continue a selector stage from native Jsoup-backed CSS nodes instead of
     * reparsing the original response document. This path intentionally accepts
     * selector-only CSS expressions; extraction suffixes and combined operators
     * remain on the document evaluator until their node-context semantics are
     * implemented explicitly.
     */
    private fun evaluateNativeCssStage(expression: String, input: Any?): EngineResult<Any?>? {
        val resolved = when (val result = LegadoRuleExpressionDispatcher.resolve(expression)) {
            is EngineResult.Failure -> return null
            is EngineResult.Success -> result.value
        }
        if (resolved.type != app.badcat.engine.SelectorRuleType.CSS) return null
        val selector = resolved.expression.trim()
        if (selector.isBlank() || selector.contains('@') || listOf("&&", "||", "%%", "##").any(selector::contains)) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Native CSS node chaining currently requires a selector-only expression",
            )
        }
        return when (input) {
            is LegadoSourceElement ->
                EngineResult.Success(input.select(selector).toArray().toList())
            is LegadoSourceElementList ->
                EngineResult.Success(input.select(selector).toList())
            is List<*> -> {
                if (input.isEmpty()) {
                    EngineResult.Success(emptyList<Any>())
                } else if (input.all { it is LegadoSourceElement }) {
                    EngineResult.Success(input.flatMap {
                        (it as LegadoSourceElement).select(selector).toArray().toList()
                    })
                } else if (input.any { it is LegadoSourceElement }) {
                    EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "A mixed collection cannot be used as native CSS input",
                    )
                } else {
                    null
                }
            }
            else -> null
        }
    }

    private fun normalizeJsonInput(value: Any?): Any? = when (value) {
        is Map<*, *> -> value.entries.associate { (key, item) ->
            key?.toString().orEmpty() to normalizeJsonInput(item)
        }
        is Iterable<*> -> value.map(::normalizeJsonInput)
        is Array<*> -> value.map(::normalizeJsonInput)
        else -> value
    }

    private fun evaluateRegex(expression: String, input: Any?): EngineResult<Any?> {
        val regex = expression.removePrefix("@regex:").removePrefix(":").trim()
        val texts = regexInputTexts(input) ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "This typed AnalyzeRule value cannot be consumed by a regex stage",
        )
        val captures = ArrayList<LegadoRuleElementValue.RegexCapture>()
        for (text in texts) {
            when (val result = app.badcat.engine.LegadoRegexElementEvaluator.evaluateGroups(text, regex)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> captures += result.value.map { groups ->
                    LegadoRuleElementValue.RegexCapture(groups.firstOrNull().orEmpty(), groups)
                }
            }
        }
        return EngineResult.Success(captures)
    }

    /**
     * Regex stages consume the immediately preceding stage result. Never fall
     * back to the original response body when a typed result was supplied:
     * doing so silently changes the meaning of an ordered AnalyzeRule chain.
     */
    private fun regexInputTexts(input: Any?): List<String>? {
        val gson = com.google.gson.Gson()
        fun render(value: Any?): String? = when (value) {
            null -> "null"
            is String -> value
            is LegadoSourceElement -> value.toString()
            is LegadoXPathNodeValue -> value.asString()
            is LegadoRuleElementValue.CssElement -> value.html
            is LegadoRuleElementValue.XPathNode -> LegadoXPathNodeValue(value).asString()
            is LegadoRuleElementValue.JsonValue -> gson.toJson(value.value)
            is LegadoRuleElementValue.RegexCapture -> value.groups.firstOrNull().orEmpty()
            is LegadoRuleExpressionDispatcher.CollectionElement -> when (val typed = value.typedValue) {
                null -> value.value
                else -> render(typed)
            }
            is Number, is Boolean -> value.toString()
            is Map<*, *>, is Iterable<*>, is Array<*> -> gson.toJson(value)
            else -> null
        }
        return when (input) {
            null -> listOf(document.body)
            is LegadoSourceElementList -> input.map(LegadoSourceElement::toString)
            is List<*> -> input.map { render(it) ?: return null }
            else -> listOf(render(input) ?: return null)
        }
    }

    private suspend fun evaluateRhino(expression: String, input: Any?): EngineResult<Any?> {
        val gson = com.google.gson.Gson()
        val nativeResult = when (input) {
            is LegadoSourceElement,
            is LegadoXPathNodeValue,
            is LegadoRuleElementValue.XPathNode -> true
            is List<*> -> input.isNotEmpty() && input.all {
                it is LegadoSourceElement ||
                    it is LegadoXPathNodeValue ||
                    it is LegadoRuleElementValue.XPathNode
            }
            else -> false
        }
        if (nativeResult) {
            val bindings = mapOf(
                "result" to "",
                "baseUrl" to document.url,
                "sourceUrl" to source.id,
                "sourceId" to source.id,
                "sourceName" to source.name,
                "key" to document.key,
                "page" to document.page.toString(),
            )
            val value = when (input) {
                is LegadoRuleElementValue.XPathNode -> LegadoXPathNodeValue(input)
                else -> input
            }
            return when (val result = scriptRuntime.evaluateAnalyzeRuleWithResult(
                source, expression, bindings, ruleContext, value,
            )) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> EngineResult.Success(result.value)
            }
        }
        val (resultValue, hydrateResult) = when (input) {
            is String -> input to false
            null, is Number, is Boolean, is Map<*, *>, is Iterable<*>, is Array<*> ->
                gson.toJson(input) to true
            is LegadoRuleElementValue.JsonValue -> gson.toJson(input.value) to true
            is LegadoRuleElementValue.RegexCapture -> gson.toJson(input.groups) to true
            is LegadoRuleExpressionDispatcher.CollectionElement -> {
                val typed = input.typedValue
                when (typed) {
                    is LegadoRuleElementValue.JsonValue -> gson.toJson(typed.value) to true
                    is LegadoRuleElementValue.RegexCapture -> gson.toJson(typed.groups) to true
                    null -> input.value to false
                    else -> return EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "This typed AnalyzeRule collection value cannot cross the Rhino bridge yet",
                    )
                }
            }
            else -> return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "This typed AnalyzeRule value cannot cross the Rhino bridge yet",
            )
        }
        val rhinoExpression = if (hydrateResult) {
            "result = JSON.parse(result);\n$expression"
        } else {
            expression
        }
        val bindings = mapOf(
            "result" to resultValue,
            "baseUrl" to document.url,
            "sourceUrl" to source.id,
            "sourceId" to source.id,
            "sourceName" to source.name,
            "key" to document.key,
            "page" to document.page.toString(),
        )
        return when (val result = scriptRuntime.evaluateAnalyzeRule(source, rhinoExpression, bindings, ruleContext)) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> EngineResult.Success(result.value)
        }
    }

    private suspend fun evaluateWebJs(expression: String, input: Any?): EngineResult<Any?> {
        // WebJS executes against the original page DOM. The preceding stage's
        // typed value is supplied separately as window.result by the executor;
        // replacing the document body here would destroy selectors and page state.
        return webJsExecutor.evaluate(
            source = source,
            request = request,
            document = document,
            ruleContext = ruleContext,
            expression = expression,
            initialResult = input,
        )
    }
}
