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
)

object LegadoSourceRuleStageParser {
    private val jsPattern = Regex(
        """<js>([\\s\\S]*?)</js>|@js:([\\s\\S]*)""",
        RegexOption.IGNORE_CASE,
    )
    private val webJsPattern = Regex(
        """@webjs:([\\s\\S]{5,})""",
        RegexOption.IGNORE_CASE,
    )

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
        val (mode, expression) = when {
            inheritedMode == LegadoSourceRuleMode.JAVASCRIPT ||
                inheritedMode == LegadoSourceRuleMode.WEB_JAVASCRIPT ||
                inheritedMode == LegadoSourceRuleMode.REGEX ->
                inheritedMode to trimmed
            trimmed.startsWith("@XPath:", ignoreCase = true) ->
                LegadoSourceRuleMode.XPATH to trimmed.substring(7)
            trimmed.startsWith("@Json:", ignoreCase = true) ->
                LegadoSourceRuleMode.JSON to trimmed.substring(6)
            trimmed.startsWith("@CSS:", ignoreCase = true) ->
                LegadoSourceRuleMode.DEFAULT to trimmed
            trimmed.startsWith("@@") ->
                LegadoSourceRuleMode.DEFAULT to trimmed.substring(2)
            trimmed.startsWith("$.") || trimmed.startsWith("$[") ->
                LegadoSourceRuleMode.JSON to trimmed
            trimmed.startsWith("/") ->
                LegadoSourceRuleMode.XPATH to trimmed
            else -> inheritedMode to trimmed
        }
        if (expression.isNotBlank()) target += LegadoSourceRuleStage(mode, expression)
    }
}
