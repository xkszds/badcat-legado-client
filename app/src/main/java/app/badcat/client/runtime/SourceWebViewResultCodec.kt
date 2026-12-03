package app.badcat.client.runtime

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** Decodes the explicit result envelope returned by the isolated WebView rule bridge. */
internal object SourceWebViewResultCodec {
    data class Evaluation(
        val state: State,
        val value: JsonElement? = null,
        val undefinedValue: Boolean = false,
        val error: String? = null,
    )

    enum class State { PENDING, RESOLVED, REJECTED }

    fun parseEncoded(encoded: String?): Evaluation? {
        if (encoded.isNullOrBlank() || encoded == "null") return null
        val callbackValue = runCatching { JsonParser.parseString(encoded) }.getOrNull() ?: return null
        val decoded = if (callbackValue.isJsonPrimitive && callbackValue.asJsonPrimitive.isString) {
            callbackValue.asString
        } else {
            callbackValue.toString()
        }
        val root = runCatching { JsonParser.parseString(decoded) }.getOrNull()
            ?.takeIf(JsonElement::isJsonObject)?.asJsonObject ?: return null
        if (root.get("__badcatAnalyzeRuleResult")?.asBoolean != true) return null
        val state = when (root.get("state")?.asString) {
            "pending" -> State.PENDING
            "resolved" -> State.RESOLVED
            "rejected" -> State.REJECTED
            else -> return null
        }
        return Evaluation(
            state = state,
            value = root.get("value"),
            undefinedValue = root.get("undefinedValue")?.asBoolean == true,
            error = root.get("error")?.takeUnless { it.isJsonNull }?.asString,
        )
    }

    fun responseBody(evaluation: Evaluation): String? {
        if (evaluation.state != State.RESOLVED || evaluation.undefinedValue) return null
        val value = evaluation.value ?: return "null"
        if (value.isJsonNull) return "null"
        if (value.isJsonPrimitive && value.asJsonPrimitive.isString) return value.asString
        return value.toString()
    }

    fun resolvedEnvelope(value: JsonElement?): JsonObject = JsonObject().apply {
        addProperty("__badcatAnalyzeRuleResult", true)
        addProperty("state", "resolved")
        add("value", value)
    }
}
