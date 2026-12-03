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
     * Mirrors the pinned upstream splitSourceRule ordering:
     * 1. extract <js> / @js stages,
     * 2. extract @webjs stages,
     * 3. append the remaining selector/regex segment.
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

        for (match in jsPattern.findAll(rule)) {
            if (match.range.first > start) {
                addStage(stages, rule.substring(start, match.range.first), currentMode)
            }
            val script = match.groups[2]?.value ?: match.groups[1]?.value.orEmpty()
            addStage(stages, script, LegadoSourceRuleMode.JAVASCRIPT)
            start = match.range.last + 1
        }

        for (match in webJsPattern.findAll(rule)) {
            if (match.range.first > start) {
                addStage(stages, rule.substring(start, match.range.first), currentMode)
            }
            addStage(
                stages,
                match.groups[1]?.value.orEmpty(),
                LegadoSourceRuleMode.WEB_JAVASCRIPT,
            )
            start = match.range.last + 1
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
