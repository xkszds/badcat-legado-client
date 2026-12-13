package app.badcat.engine

import com.google.gson.JsonParser
import java.util.regex.Pattern

/**
 * Syntax-only counterpart of the pinned upstream AnalyzeRule.SourceRule parser.
 *
 * It deliberately does not execute JavaScript or resolve variables. Keeping parsing
 * separate from evaluation lets the runtime add those capabilities without guessing
 * at the upstream wire grammar or accidentally executing imported source code.
 */
enum class LegadoRuleMode { XPATH, JSON, DEFAULT, JS, REGEX, WEB_JS }

enum class LegadoRulePartKind { LITERAL, CAPTURE_GROUP, GET_VARIABLE, JAVASCRIPT }

data class LegadoRulePart(
    val kind: LegadoRulePartKind,
    val value: String,
)

class LegadoSourceRuleExecutionState {
    var replaceRegex: String = ""
        internal set
    var replacement: String = ""
        internal set
    var replaceFirst: Boolean = false
        internal set
}

data class ParsedLegadoSourceRule(
    /** SourceRule.rule immediately after constructor mode-prefix/@put handling, before makeUpRule. */
    val rawRule: String,
    val rule: String,
    val mode: LegadoRuleMode,
    val putValues: Map<String, String>,
    val parts: List<LegadoRulePart>,
    val replaceRegex: String,
    val replacement: String,
    val replacementTail: String,
    val replaceFirst: Boolean,
    val hasReplacementSuffix: Boolean = false,
    /** Mutable SourceRule fields retained only while this parsed instance is cached. */
    val executionState: LegadoSourceRuleExecutionState = LegadoSourceRuleExecutionState(),
)

object LegadoSourceRuleParser {
    /**
     * Stateful counterpart to one upstream AnalyzeRule instance. The pinned
     * implementation sets isRegex=true after an allInOne leading-colon rule
     * and never clears it; a new AnalyzeRule instance is the reset boundary.
     */
    class Session(initialIsRegex: Boolean = false) {
        var isRegex: Boolean = initialIsRegex
            private set

        fun splitSourceRule(
            rule: String?,
            allInOne: Boolean = false,
            contentIsJson: Boolean = false,
        ): List<ParsedLegadoSourceRule> {
            if (rule.isNullOrEmpty()) return emptyList()
            if (allInOne && rule.startsWith(":")) isRegex = true
            return LegadoSourceRuleParser.splitSourceRule(
                rule = rule,
                allInOne = allInOne,
                isRegex = isRegex,
                contentIsJson = contentIsJson,
            )
        }

        /**
         * Mirrors AnalyzeRule.splitSourceRuleCacheString. The exact original
         * rule text is the only key; cache hits do not re-read sticky parser state
         * or content JSON mode. The cache lifetime is this AnalyzeRule Session.
         */
        private val stringRuleCache = HashMap<String, List<ParsedLegadoSourceRule>>()

        /**
         * Mirrors AnalyzeRule.getOrCreateSingleSourceRule: this shares the exact
         * same raw-text cache as getString/getStringList, but stores one SourceRule
         * and only inserts while the shared map has fewer than 16 entries.
         * Existing entries always win, even when they were split into many stages.
         */
        fun getOrCreateSingleSourceRule(
            rule: String,
            contentIsJson: Boolean = false,
        ): List<ParsedLegadoSourceRule> {
            stringRuleCache[rule]?.let { return it }
            val parsed = listOf(LegadoSourceRuleParser.parseSingle(rule, contentIsJson = contentIsJson))
            if (stringRuleCache.size < 16) {
                stringRuleCache[rule] = parsed
            }
            return parsed
        }

        fun splitSourceRuleCacheString(
            rule: String?,
            contentIsJson: Boolean = false,
        ): List<ParsedLegadoSourceRule> {
            if (rule.isNullOrEmpty()) return emptyList()
            return stringRuleCache.getOrPut(rule) {
                LegadoSourceRuleParser.splitSourceRule(
                    rule = rule,
                    isRegex = isRegex,
                    contentIsJson = contentIsJson,
                )
            }
        }

    }

    private fun String.trimUpstreamRuleSegment(): String =
        trim { it <= ' ' }

    private val jsPattern = Pattern.compile(
        "<js>([\\w\\W]*?)</js>|@js:([\\w\\W]*)",
        Pattern.CASE_INSENSITIVE,
    )
    private val webJsPattern = Pattern.compile(
        "@webjs:([\\w\\W]{5,})",
        Pattern.CASE_INSENSITIVE,
    )
    private val putPattern = Pattern.compile("@put:(\\{[^}]+?\\})", Pattern.CASE_INSENSITIVE)
    private val evalPattern = Pattern.compile(
        "@get:\\{[^}]+?\\}|\\{\\{[\\w\\W]*?\\}\\}",
        Pattern.CASE_INSENSITIVE,
    )
    private val capturePattern = Pattern.compile("\\$\\d{1,2}")

    private fun interpolationRanges(source: String): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var index = 0
        var depth = 0
        var start = -1
        while (index < source.length) {
            when {
                source.startsWith("{{", index) -> {
                    if (depth == 0) start = index
                    depth++
                    index += 2
                }
                source.startsWith("}}", index) && depth > 0 -> {
                    depth--
                    if (depth == 0) ranges += start..(index + 1)
                    index += 2
                }
                else -> index++
            }
        }
        return ranges
    }

    /**
     * Mirrors AnalyzeRule.splitSourceRule, including allInOne's leading-colon
     * regex mode and the distinct <js>/@js: and @webjs: rule segments.
     */
    fun splitSourceRule(
        rule: String?,
        allInOne: Boolean = false,
        isRegex: Boolean = false,
        contentIsJson: Boolean = false,
    ): List<ParsedLegadoSourceRule> {
        if (rule.isNullOrEmpty()) return emptyList()
        val output = ArrayList<ParsedLegadoSourceRule>()
        var mode = when {
            allInOne && rule.startsWith(":") -> LegadoRuleMode.REGEX
            isRegex -> LegadoRuleMode.REGEX
            else -> LegadoRuleMode.DEFAULT
        }
        var start = if (allInOne && rule.startsWith(":")) 1 else 0
        val nestedInterpolationRanges = interpolationRanges(rule)

        val js = jsPattern.matcher(rule)
        while (js.find()) {
            if (nestedInterpolationRanges.any { js.start() in it }) continue
            if (js.start() > start) {
                rule.substring(start, js.start()).trimUpstreamRuleSegment().takeIf(String::isNotEmpty)?.let {
                    output += parseSingle(it, mode, contentIsJson)
                }
            }
            output += parseSingle(js.group(2) ?: js.group(1), LegadoRuleMode.JS, contentIsJson)
            start = js.end()
        }

        val webJs = webJsPattern.matcher(rule)
        while (webJs.find()) {
            if (nestedInterpolationRanges.any { webJs.start() in it }) continue
            if (webJs.start() > start) {
                rule.substring(start, webJs.start()).trimUpstreamRuleSegment().takeIf(String::isNotEmpty)?.let {
                    output += parseSingle(it, mode, contentIsJson)
                }
            }
            output += parseSingle(webJs.group(1) ?: "", LegadoRuleMode.WEB_JS, contentIsJson)
            start = webJs.end()
        }
        if (rule.length > start) {
            rule.substring(start).trimUpstreamRuleSegment().takeIf(String::isNotEmpty)?.let {
                output += parseSingle(it, mode, contentIsJson)
            }
        }
        return output
    }

    /** Parse one upstream SourceRule, without executing embedded expressions. */
    fun parseSingle(
        source: String,
        initialMode: LegadoRuleMode = LegadoRuleMode.DEFAULT,
        contentIsJson: Boolean = false,
    ): ParsedLegadoSourceRule {
        var mode = initialMode
        var rule = when {
            mode == LegadoRuleMode.JS || mode == LegadoRuleMode.REGEX -> source
            source.startsWith("@CSS:", ignoreCase = true) -> {
                mode = LegadoRuleMode.DEFAULT
                source
            }
            source.startsWith("@@") -> {
                mode = LegadoRuleMode.DEFAULT
                source.substring(2)
            }
            source.startsWith("@XPath:", ignoreCase = true) -> {
                mode = LegadoRuleMode.XPATH
                source.substring(7)
            }
            source.startsWith("@Json:", ignoreCase = true) -> {
                mode = LegadoRuleMode.JSON
                source.substring(6)
            }
            contentIsJson || source.startsWith("$.") || source.startsWith("$[") -> {
                mode = LegadoRuleMode.JSON
                source
            }
            source.startsWith("/") -> {
                mode = LegadoRuleMode.XPATH
                source
            }
            else -> source
        }

        val putValues = HashMap<String, String>()
        val putMatcher = putPattern.matcher(rule)
        val withoutPut = StringBuffer()
        while (putMatcher.find()) {
            runCatching {
                val json = JsonParser.parseString(putMatcher.group(1)).asJsonObject
                json.entrySet().forEach { (key, value) ->
                    when {
                        // Upstream deserializes @put as Map<String, String>; a JSON null
                        // reaches getString(null), which writes an empty string.
                        value.isJsonNull -> putValues[key] = ""
                        value.isJsonPrimitive -> putValues[key] = value.asString
                        // Pinned StringJsonDeserializer serializes non-primitive JSON values
                        // as compact JSON text. @put currently captures arrays but not nested
                        // object values because its upstream regex stops at the first closing brace.
                        value.isJsonObject || value.isJsonArray -> putValues[key] = value.toString()
                    }
                }
            }
            putMatcher.appendReplacement(withoutPut, "")
        }
        putMatcher.appendTail(withoutPut)
        rule = withoutPut.toString()
        // @put belongs to this SourceRule; after removing it, a following mode
        // marker becomes visible (for example @put:{...}@Json:$.book).
        if (mode == LegadoRuleMode.DEFAULT) {
            when {
                rule.startsWith("@XPath:", ignoreCase = true) -> {
                    mode = LegadoRuleMode.XPATH
                    rule = rule.substringAfter(':').trim()
                }
                rule.startsWith("@Json:", ignoreCase = true) -> {
                    mode = LegadoRuleMode.JSON
                    rule = rule.substringAfter(':').trim()
                }
                rule.startsWith("@webjs:", ignoreCase = true) -> {
                    mode = LegadoRuleMode.WEB_JS
                    rule = rule.substringAfter(':').trim()
                }
                rule.startsWith("@js:", ignoreCase = true) -> {
                    mode = LegadoRuleMode.JS
                    rule = rule.substringAfter(':').trim()
                }
            }
        }
        val rawRule = rule

        val parts = ArrayList<LegadoRulePart>()
        val eval = evalPattern.matcher(rule)
        if (eval.find()) {
            val prefix = rule.substring(0, eval.start())
            if (mode != LegadoRuleMode.JS && mode != LegadoRuleMode.REGEX &&
                (eval.start() == 0 || !prefix.contains("##"))
            ) {
                mode = LegadoRuleMode.REGEX
            }
            var start = 0
            do {
                if (eval.start() > start) {
                    appendLiteralAndGroups(rule.substring(start, eval.start()), parts)
                }
                val token = eval.group()
                when {
                    token.startsWith("@get:", ignoreCase = true) ->
                        parts += LegadoRulePart(LegadoRulePartKind.GET_VARIABLE, token.substring(6, token.lastIndex))
                    token.startsWith("{{") ->
                        parts += LegadoRulePart(LegadoRulePartKind.JAVASCRIPT, token.substring(2, token.length - 2))
                    else -> appendLiteralAndGroups(token, parts)
                }
                start = eval.end()
            } while (eval.find())
            if (rule.length > start) appendLiteralAndGroups(rule.substring(start), parts)
        } else {
            appendLiteralAndGroups(rule, parts)
        }

        val suffixParts = rule.split("##", limit = 4)
        val regexStage = suffixParts.firstOrNull().orEmpty()
        if (mode != LegadoRuleMode.JS && mode != LegadoRuleMode.REGEX &&
            capturePattern.matcher(regexStage).find()
        ) {
            mode = LegadoRuleMode.REGEX
        }
        val expression = suffixParts.firstOrNull().orEmpty().trim()
        return ParsedLegadoSourceRule(
            rawRule = rawRule,
            rule = expression,
            mode = mode,
            putValues = putValues,
            parts = parts,
            replaceRegex = suffixParts.getOrNull(1).orEmpty(),
            replacement = suffixParts.getOrNull(2).orEmpty(),
            replacementTail = suffixParts.getOrNull(3).orEmpty(),
            replaceFirst = suffixParts.size > 3,
            hasReplacementSuffix = rule.contains("##"),
        )
    }

    private fun appendLiteralAndGroups(
        text: String,
        output: MutableList<LegadoRulePart>,
    ) {
        if (text.isEmpty()) return
        val suffix = text.split("##", limit = 2).first()
        val matcher = capturePattern.matcher(suffix)
        var start = 0
        while (matcher.find()) {
            val captureToken = matcher.group()
            val captureIndex = captureToken.substring(1).toIntOrNull()
            if (matcher.start() > start) {
                output += LegadoRulePart(LegadoRulePartKind.LITERAL, text.substring(start, matcher.start()))
            }
            if (captureIndex != null && captureIndex > 0) {
                output += LegadoRulePart(LegadoRulePartKind.CAPTURE_GROUP, captureToken)
            } else {
                // Upstream splitRegex records $0 as a separate default/literal
                // parameter. It is not substituted, but it still contributes to
                // SourceRule.getParamSize() (notably NativeObject shortcut dispatch).
                output += LegadoRulePart(LegadoRulePartKind.LITERAL, captureToken)
            }
            start = matcher.end()
        }
        if (text.length > start) {
            output += LegadoRulePart(LegadoRulePartKind.LITERAL, text.substring(start))
        }
    }
}
