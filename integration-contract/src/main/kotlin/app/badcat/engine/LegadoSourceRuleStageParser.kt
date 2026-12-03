package app.badcat.engine

/**
 * Ordered SourceRule stages used by Legado AnalyzeRule.
 *
 * This parser only identifies the execution mode and payload of each stage.
 * It deliberately does not execute JavaScript/WebJS or collapse their outputs
 * into strings; execution belongs to the runtime that owns the corresponding
 * Rhino or Android WebView context.
 */
enum class LegadoSourceRuleMode {
    DEFAULT,
    XPATH,
    JSON,
    JAVASCRIPT,
    REGEX,
    WEB_JAVASCRIPT,
}

data class LegadoSourceRuleStage(
    val mode: LegadoSourceRuleMode,
    val rule: String,
    val replacementRegex: String = "",
    val replacement: String = "",
    val replaceFirst: Boolean = false,
)

/**
 * Expands AnalyzeRule's $1-$99 references against the immediately preceding
 * list result. A non-list input keeps the token literal; an out-of-range
 * reference on a list input expands to an empty string, matching upstream
 * SourceRule.makeUpRule().
 */
object LegadoSourceRuleCaptureInterpolator {
    private val capturePattern = Regex("""\$(\d{1,2})""")

    fun interpolate(rule: String, previousResult: Any?): String {
        val previousValues = captureValues(previousResult) ?: return rule
        return capturePattern.replace(rule) { match ->
            val index = match.groupValues[1].toIntOrNull()
                ?: return@replace match.value
            previousValues.getOrNull(index)?.toString().orEmpty()
        }
    }

    /**
     * Regex element selection is represented by typed capture wrappers in the
     * Android stage host. SourceRule.makeUpRule() indexes the capture list,
     * not the wrapper object's toString(). For a collection of regex matches,
     * the scalar interpolation context is the first match's capture list;
     * getElements() itself still retains every match for JS consumers.
     */
    private fun captureValues(previousResult: Any?): List<*>? = when (previousResult) {
        is LegadoRuleElementValue.RegexCapture -> previousResult.groups
        is LegadoRuleExpressionDispatcher.CollectionElement -> previousResult.regexGroups
        is List<*> -> when (val first = previousResult.firstOrNull()) {
            is LegadoRuleElementValue.RegexCapture -> first.groups
            is LegadoRuleExpressionDispatcher.CollectionElement -> first.regexGroups ?: previousResult
            else -> previousResult
        }
        else -> null
    }
}

object LegadoSourceRuleStageParser {
    private val jsPattern = Regex(
        """(?is)<js>(.*?)</js>|@js:(.*)""",
    )
    private val webJsPattern = Regex(
        """(?is)@webjs:(.{5,})""",
    )
    private val CAPTURE_REFERENCE = Regex("""\$\d{1,2}""")

    /**
     * Preserves the textual order of selector, Rhino JS and WebView JS stages.
     * The marker syntax and mode inference follow the pinned upstream parser.
     *
     * [allInOne] enables the upstream leading-colon regex form.
     * [initialRegex] represents AnalyzeRule's existing isRegex state.
     */
    fun split(
        rule: String?,
        allInOne: Boolean = false,
        initialRegex: Boolean = false,
    ): List<LegadoSourceRuleStage> {
        if (rule.isNullOrEmpty()) return emptyList()
        val stages = ArrayList<LegadoSourceRuleStage>()
        var currentMode = if (initialRegex) {
            LegadoSourceRuleMode.REGEX
        } else {
            LegadoSourceRuleMode.DEFAULT
        }
        var start = 0

        if (allInOne && rule.startsWith(":")) {
            currentMode = LegadoSourceRuleMode.REGEX
            start = 1
        }

        data class Marker(
            val start: Int,
            val endExclusive: Int,
            val mode: LegadoSourceRuleMode,
            val payload: String,
        )
        val markers = buildList {
            jsPattern.findAll(rule).forEach { match ->
                add(
                    Marker(
                        start = match.range.first,
                        endExclusive = match.range.last + 1,
                        mode = LegadoSourceRuleMode.JAVASCRIPT,
                        payload = match.groups[2]?.value ?: match.groups[1]?.value.orEmpty(),
                    ),
                )
            }
            webJsPattern.findAll(rule).forEach { match ->
                add(
                    Marker(
                        start = match.range.first,
                        endExclusive = match.range.last + 1,
                        mode = LegadoSourceRuleMode.WEB_JAVASCRIPT,
                        payload = match.groups[1]?.value.orEmpty(),
                    ),
                )
            }
        }.sortedBy(Marker::start)

        for (marker in markers) {
            // @js: consumes the remainder of the expression. Any later marker
            // inside that payload is script text, not a second stage.
            if (marker.start < start) continue
            if (marker.start > start) {
                addStage(stages, rule.substring(start, marker.start), currentMode)
            }
            addStage(stages, marker.payload, marker.mode)
            start = marker.endExclusive
        }

        if (rule.length > start) {
            addStage(stages, rule.substring(start), currentMode)
        }
        return stages
    }

    private fun addStage(
        target: MutableList<LegadoSourceRuleStage>,
        rawRule: String,
        inheritedMode: LegadoSourceRuleMode,
    ) {
        val trimmed = rawRule.trim()
        if (trimmed.isEmpty()) return
        val suffix = trimmed.split("##", limit = 4)
        val rawExpression = suffix.firstOrNull().orEmpty().trim()
        val (inferredMode, expression) = when {
            inheritedMode == LegadoSourceRuleMode.JAVASCRIPT ||
                inheritedMode == LegadoSourceRuleMode.WEB_JAVASCRIPT ||
                inheritedMode == LegadoSourceRuleMode.REGEX ->
                inheritedMode to rawExpression
            rawExpression.startsWith("@XPath:", ignoreCase = true) ->
                LegadoSourceRuleMode.XPATH to rawExpression.substring(7)
            rawExpression.startsWith("@Json:", ignoreCase = true) ->
                LegadoSourceRuleMode.JSON to rawExpression.substring(6)
            rawExpression.startsWith("@CSS:", ignoreCase = true) ->
                LegadoSourceRuleMode.DEFAULT to rawExpression
            rawExpression.startsWith("@@") ->
                LegadoSourceRuleMode.DEFAULT to rawExpression.substring(2)
            rawExpression.startsWith("$.") || rawExpression.startsWith("$[") ->
                LegadoSourceRuleMode.JSON to rawExpression
            rawExpression.startsWith("/") ->
                LegadoSourceRuleMode.XPATH to rawExpression
            else -> inheritedMode to rawExpression
        }
        val mode = if (
            inferredMode != LegadoSourceRuleMode.JAVASCRIPT &&
            inferredMode != LegadoSourceRuleMode.WEB_JAVASCRIPT &&
            CAPTURE_REFERENCE.containsMatchIn(expression)
        ) {
            LegadoSourceRuleMode.REGEX
        } else {
            inferredMode
        }
        if (expression.isNotBlank()) {
            target += LegadoSourceRuleStage(
                mode = mode,
                rule = expression,
                replacementRegex = suffix.getOrNull(1).orEmpty(),
                replacement = suffix.getOrNull(2).orEmpty(),
                replaceFirst = suffix.size > 3,
            )
        }
    }
}
