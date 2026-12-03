package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoAnalyzeRuleStageHost
import app.badcat.engine.LegadoRuleElementValue
import app.badcat.engine.LegadoSourceElement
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
        val body = input as? String ?: document.body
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

    private fun evaluateRegex(expression: String, input: Any?): EngineResult<Any?> {
        val text = input as? String ?: document.body
        val regex = expression.removePrefix("@regex:").removePrefix(":").trim()
        return when (val result = app.badcat.engine.LegadoRegexElementEvaluator.evaluateGroups(text, regex)) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> EngineResult.Success(
                result.value.map { groups ->
                    LegadoRuleElementValue.RegexCapture(groups.firstOrNull().orEmpty(), groups)
                },
            )
        }
    }

    private suspend fun evaluateRhino(expression: String, input: Any?): EngineResult<Any?> {
        val resultValue = when (input) {
            null -> ""
            is String, is Number, is Boolean -> input.toString()
            else -> return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Typed AnalyzeRule values cannot yet cross the string-only Rhino binding boundary",
            )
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
        return when (val result = scriptRuntime.evaluateAnalyzeRule(source, expression, bindings, ruleContext)) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> EngineResult.Success(result.value)
        }
    }

    private suspend fun evaluateWebJs(expression: String, input: Any?): EngineResult<Any?> {
        val stageDocument = when (input) {
            is String -> document.copy(body = input)
            is Map<*, *>, is List<*> -> document.copy(
                body = com.google.gson.Gson().toJson(input),
                contentType = "application/json",
            )
            is LegadoRuleElementValue.CssElement -> document.copy(body = input.html)
            is LegadoRuleElementValue.XPathNode -> document.copy(body = input.legacyValue())
            is LegadoRuleElementValue.RegexCapture -> document.copy(body = input.groups.joinToString("\\n"))
            else -> document
        }
        return webJsExecutor.evaluate(
            source = source,
            request = request,
            document = stageDocument,
            ruleContext = ruleContext,
            expression = expression,
            initialResult = input,
        )
    }
}
