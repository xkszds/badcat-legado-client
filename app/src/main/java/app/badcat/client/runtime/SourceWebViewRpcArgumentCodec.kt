package app.badcat.client.runtime

import com.google.gson.JsonElement

/** Preserves structured JavaScript RPC arguments as JSON for the request factory. */
internal object SourceWebViewRpcArgumentCodec {
    fun decode(value: JsonElement): List<String?> {
        require(value.isJsonArray) { "WebView RPC parameters must be a JSON array" }
        return value.asJsonArray.map { item ->
            when {
                item.isJsonNull -> null
                item.isJsonPrimitive -> item.asJsonPrimitive.asString
                else -> item.toString()
            }
        }
    }
}
