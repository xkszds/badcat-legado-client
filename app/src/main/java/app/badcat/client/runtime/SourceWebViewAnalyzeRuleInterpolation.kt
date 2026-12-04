package app.badcat.client.runtime

import com.google.gson.Gson

/**
 * Builds the bounded Rhino script used by SourceRule.makeUpRule() for
 * {{JavaScript}} interpolation. Upstream omits a null result, but stringifies
 * JavaScript Undefined as the literal "undefined".
 */
internal object SourceWebViewAnalyzeRuleInterpolation {
    private val gson = Gson()

    fun build(expression: String, previousResultJson: String): String {
        require(expression.isNotBlank()) { "AnalyzeRule JavaScript interpolation is missing" }
        require(expression.length <= MAX_EXPRESSION_CHARS) {
            "AnalyzeRule JavaScript interpolation exceeds the size limit"
        }
        require(previousResultJson.length <= MAX_PREVIOUS_RESULT_CHARS) {
            "AnalyzeRule previous result exceeds the size limit"
        }
        return """
            result = JSON.parse(${gson.toJson(previousResultJson)});
            var __badcatInterpolationValue = eval(${gson.toJson(expression)});
            if (__badcatInterpolationValue === null) {
                "";
            } else {
                String(__badcatInterpolationValue);
            }
        """.trimIndent()
    }

    private const val MAX_EXPRESSION_CHARS = 64 * 1024
    private const val MAX_PREVIOUS_RESULT_CHARS = 64 * 1024
}
