package app.badcat.engine

import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.Strictness
import com.google.gson.reflect.TypeToken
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
    private val putMapType = object : TypeToken<Map<String, String?>>() {}.type
    private val strictPutGson = createPutGson(Strictness.STRICT)
    private val lenientPutGson = strictPutGson.newBuilder()
        .setStrictness(Strictness.LEGACY_STRICT)
        .create()

    private fun createPutGson(strictness: Strictness) = GsonBuilder()
        .registerTypeAdapter(
            String::class.java,
            JsonDeserializer<String> { json, _, _ ->
                if (json.isJsonPrimitive) json.asString else json.toString()
            },
        )
        .setStrictness(strictness)
        .create()

    /**
     * Pinned splitPutRule first parses Map<String, String> strictly, then retries
     * with lenient GSON. Primitive/object conversion matches StringJsonDeserializer;
     * null values become empty strings when putRule calls getString(null).
     */
    private fun parsePutValues(json: String): Map<String, String> {
        val parsed = runCatching {
            strictPutGson.fromJson<Map<String, String?>>(json, putMapType)
        }.getOrNull() ?: runCatching {
            lenientPutGson.fromJson<Map<String, String?>>(json, putMapType)
        }.getOrNull() ?: return emptyMap()
        // Pinned SourceRule.putMap is a java.util.HashMap. mapValues() materializes
        // an insertion-ordered LinkedHashMap and changes observable @put side effects.
        return HashMap<String, String>().apply {
            parsed.forEach { (key, value) -> put(key, value.orEmpty()) }
        }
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

        val js = jsPattern.matcher(rule)
        while (js.find()) {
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
            // Upstream tries GSONStrict first and retries with lenient GSON.
            // Invalid blocks are still removed from the rule but contribute no variables.
            parsePutValues(putMatcher.group(1)).forEach { (key, value) ->
                putValues[key] = value
            }
            putMatcher.appendReplacement(withoutPut, "")
        }
        putMatcher.appendTail(withoutPut)
        rule = withoutPut.toString()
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
        // Upstream splitRegex() scans each literal segment before its own first
        // ## suffix. Capture references inside @get/{{ }} tokens are not scanned,
        // while a literal capture after an earlier dynamic token can still switch
        // the SourceRule mode to Regex.
        val hasLiteralCapture = parts.any { part ->
            when (part.kind) {
                LegadoRulePartKind.CAPTURE_GROUP -> true
                LegadoRulePartKind.LITERAL ->
                    capturePattern.matcher(part.value.substringBefore("##")).find()
                else -> false
            }
        }
        if (mode != LegadoRuleMode.JS && mode != LegadoRuleMode.REGEX && hasLiteralCapture) {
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
