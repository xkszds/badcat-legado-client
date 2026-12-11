package app.badcat.engine

/**
 * Runtime callbacks required to prepare one upstream AnalyzeRule.SourceRule.
 * The callbacks deliberately keep JS execution and persistent variable ownership
 * outside the syntax/parser layer.
 */
interface LegadoSourceRuleContext {
    fun getVariable(name: String): String
    fun putVariable(name: String, value: String)
    fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String>
    fun evaluateJavaScript(script: String, content: Any?): EngineResult<String>

    /** WebView-backed @webjs remains unavailable unless the host explicitly supplies it. */
    fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Legado @webjs requires an explicitly configured WebView script host",
        )
}

data class PreparedLegadoSourceRule(
    val mode: LegadoRuleMode,
    val expression: String,
    val replacement: ParsedLegadoRule,
) {
    /** Apply the SourceRule suffix after selector/regex extraction has produced its values. */
    fun applyReplacement(values: List<String>): EngineResult<List<String>> {
        val regex = replacement.replaceRegex?.takeIf(String::isNotEmpty)
            ?: return EngineResult.Success(values)
        val output = ArrayList<String>(values.size)
        for (value in values) {
            when (val replaced = LegadoRegexElementEvaluator.replaceSourceRule(
                input = value,
                expression = regex,
                replacement = replacement.replacement,
                replaceFirst = replacement.replaceFirst,
            )) {
                is EngineResult.Failure -> return replaced
                is EngineResult.Success -> output += replaced.value
            }
        }
        return EngineResult.Success(output)
    }
}

/**
 * Executes SourceRule's non-selector preparation steps in pinned upstream order:
 * @put values are evaluated and stored first, then @get/{{ }} and capture-group
 * references are expanded, and only then is the ## replacement suffix separated.
 */
object LegadoSourceRulePreparer {

    fun applyPutValues(
        parsed: ParsedLegadoSourceRule,
        content: Any?,
        context: LegadoSourceRuleContext,
    ): EngineResult<Unit> {
        for ((key, valueRule) in parsed.putValues) {
            when (val value = context.evaluateNestedRule(valueRule, content)) {
                is EngineResult.Failure -> return value
                is EngineResult.Success -> context.putVariable(key, value.value)
            }
        }
        return EngineResult.Success(Unit)
    }

    fun prepare(
        parsed: ParsedLegadoSourceRule,
        content: Any?,
        context: LegadoSourceRuleContext,
    ): EngineResult<PreparedLegadoSourceRule> {
        when (val putResult = applyPutValues(parsed, content, context)) {
            is EngineResult.Failure -> return putResult
            is EngineResult.Success -> Unit
        }

        val expanded = StringBuilder()
        for (part in parsed.parts) {
            val value = when (part.kind) {
                LegadoRulePartKind.LITERAL -> EngineResult.Success(part.value)
                LegadoRulePartKind.CAPTURE_GROUP -> {
                    val index = part.value.toIntOrNull()
                    val values = content as? List<*>
                    val capture = if (values == null) {
                        "$" + part.value
                    } else if (index != null && values.size > index) {
                        values[index]?.toString().orEmpty()
                    } else {
                        ""
                    }
                    EngineResult.Success(capture)
                }
                LegadoRulePartKind.GET_VARIABLE ->
                    EngineResult.Success(context.getVariable(part.value))
                LegadoRulePartKind.JAVASCRIPT -> {
                    if (isRuleReference(part.value)) {
                        context.evaluateNestedRule(part.value, content)
                    } else {
                        context.evaluateJavaScript(part.value, content)
                    }
                }
            }
            when (value) {
                is EngineResult.Failure -> return value
                is EngineResult.Success -> expanded.append(value.value)
            }
        }

        val expandedRule = if (parsed.parts.isEmpty()) parsed.rule else expanded.toString()
        val replacement = LegadoRuleReplacement.parse(expandedRule)
        return EngineResult.Success(
            PreparedLegadoSourceRule(
                mode = parsed.mode,
                expression = replacement.expression.trim(),
                replacement = replacement,
            ),
        )
    }

    private fun isRuleReference(value: String): Boolean =
        value.startsWith("@") || value.startsWith("$.") ||
            value.startsWith("$[") || value.startsWith("//")
}
