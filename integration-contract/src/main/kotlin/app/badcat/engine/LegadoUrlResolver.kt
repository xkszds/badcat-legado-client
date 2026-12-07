package app.badcat.engine

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.Strictness
import com.google.gson.ToNumberPolicy
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type
import java.net.URI
import kotlin.math.ceil

/**
 * Resolves the deterministic, non-script subset of Legado AnalyzeUrl syntax.
 *
 * Upstream reference: LegadoTeam/legado AnalyzeUrl.kt at
 * 330e606c4d57e08adc056ff8ab7a4132c784da9.
 *
 * The HTTP gateway evaluates URL JavaScript before calling this URI-only resolver.
 * Any script/template marker that reaches this layer is rejected rather than sent literally.
 */
object LegadoUrlResolver {

    fun resolve(
        baseUrl: String,
        ruleUrl: String,
        page: Int? = null,
    ): EngineResult<LegadoResolvedUrl> {
        if (ruleUrl.isBlank()) {
            return failure("Rule URL must not be blank")
        }
        if (page != null && page < 1) {
            return failure("Page number must be 1 or greater")
        }
        if (containsScript(ruleUrl)) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Unresolved Legado URL script/template marker reached URI parsing; URL preprocessing did not complete",
            )
        }

        return runCatching {
            var expanded = replacePageTokens(ruleUrl, page)
            val optionStart = OPTION_SEPARATOR.find(expanded)
            val optionJson = optionStart?.let { match ->
                expanded.substring(match.range.last + 1).trim()
            }
            if (optionStart != null) {
                expanded = expanded.substring(0, optionStart.range.first).trim()
            }

            val options = if (optionJson == null) null else parseOptions(optionJson)
            // URI rejects raw Unicode and spaces in query values; Legado encodes them later.
            expanded = encodeQueryForUri(expanded, options?.charset)
            // Validate baseUrl only for relative references; absolute URLs stand alone.
            val resolvedUri = URI(WebUrlResolver.resolve(baseUrl, expanded))
            require(
                (resolvedUri.scheme.equals("http", true) ||
                    resolvedUri.scheme.equals("https", true)) &&
                    !resolvedUri.host.isNullOrBlank() &&
                    resolvedUri.rawUserInfo == null,
            ) { "Resolved URL must be an absolute HTTP(S) URL without embedded credentials" }
            val absolute = resolvedUri.toString()

            val headers = parseHeaders(options?.headers)
            // Pinned AnalyzeUrl maps only POST and HEAD explicitly; all other
            // method values resolve to GET.
            val method = when (options?.method?.uppercase()) {
                "POST" -> "POST"
                "HEAD" -> "HEAD"
                else -> "GET"
            }
            val body = options?.body?.let(::bodyValue)
            val timeout = options?.timeout?.let(::parseRequestTimeoutMillis)
            val redirects = options?.followRedirects?.let(::parseBooleanOption)
            val retry = options?.retry ?: 0
            require(retry in 0..5) { "URL option retry must be between 0 and 5" }
            val charset = options?.charset
            val dnsIp = options?.dnsIp?.trim()?.takeIf(String::isNotEmpty)
            if (options?.type?.isNotBlank() == true || options?.serverID != null) {
                throw UnsupportedOperationException(
                    "URL options type and serverID are not implemented by the current request runtime",
                )
            }
            val webView = options?.webView?.let(::useWebViewOption) ?: false
            val js = options?.js
            // Pinned AnalyzeUrl stores webJs even when webView is false; it is
            // only executed by BackstageWebView when the webView option is enabled.
            val webJs = options?.webJs?.takeIf(String::isNotBlank)
            val bodyJs = options?.bodyJs
            val webViewDelayMillis = options?.webViewDelayTime?.coerceAtLeast(0L) ?: 0L
            require(webViewDelayMillis <= MAX_WEBVIEW_DELAY_MILLIS) {
                "URL option webViewDelayTime exceeds the supported 60000ms limit"
            }
            if (charset != null && !charset.equals("escape", ignoreCase = true)) {
                java.nio.charset.Charset.forName(charset)
            }

            EngineResult.Success(
                LegadoResolvedUrl(
                    url = absolute,
                    method = method,
                    headers = headers,
                    body = body,
                    timeoutMillis = timeout,
                    followRedirects = redirects,
                    retryCount = retry,
                    charset = charset,
                    js = js,
                    bodyJs = bodyJs,
                    webView = webView,
                    webJs = webJs,
                    webViewDelayMillis = webViewDelayMillis,
                    dnsIp = dnsIp,
                ),
            )
        }.getOrElse { error ->
            if (error is UnsupportedOperationException) {
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, error.message ?: "Unsupported URL option", error)
            } else {
                EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, error.message ?: "Invalid Legado URL rule", error)
            }
        }
    }

    private fun parseOptions(raw: String): PinnedUrlOption? {
        parseTypedOptions(STRICT_OPTIONS_GSON, raw)?.let { return it }
        parseTypedOptions(LEGACY_OPTIONS_GSON, raw)?.let { return it }
        val normalized = runCatching { normalizeSingleQuotedObject(raw) }.getOrNull()
        if (normalized != null) {
            parseTypedOptions(STRICT_OPTIONS_GSON, normalized)?.let { return it }
        }
        // Pinned AnalyzeUrl skips the entire option block if both Gson passes fail.
        return null
    }

    private fun parseTypedOptions(gson: Gson, raw: String): PinnedUrlOption? =
        runCatching { gson.fromJson(raw, PinnedUrlOption::class.java) }.getOrNull()

    private fun normalizeSingleQuotedObject(raw: String): String {
        val output = StringBuilder(raw.length + 8)
        var inSingle = false
        var inDouble = false
        var escaped = false
        raw.forEach { char ->
            when {
                inSingle && escaped -> {
                    when (char) {
                        '\\' -> output.append("\\\\")
                        '\'' -> output.append('\'')
                        '"' -> output.append("\\\"")
                        else -> output.append("\\\\").append(char)
                    }
                    escaped = false
                }
                inSingle && char == '\\' -> escaped = true
                inSingle && char == '\'' -> {
                    output.append('"')
                    inSingle = false
                }
                inSingle && char == '"' -> output.append("\\\"")
                inSingle && char == '\n' -> output.append("\\n")
                inSingle && char == '\r' -> output.append("\\r")
                inSingle && char == '\t' -> output.append("\\t")
                inSingle -> output.append(char)
                inDouble && escaped -> {
                    output.append(char)
                    escaped = false
                }
                inDouble && char == '\\' -> {
                    output.append(char)
                    escaped = true
                }
                inDouble && char == '"' -> {
                    output.append(char)
                    inDouble = false
                }
                !inDouble && char == '\'' -> {
                    output.append('"')
                    inSingle = true
                }
                !inDouble && char == '"' -> {
                    output.append(char)
                    inDouble = true
                }
                else -> output.append(char)
            }
        }
        require(!inSingle && !escaped) { "Unterminated single-quoted URL option string" }
        return output.toString()
    }

    private fun encodeQueryForUri(rule: String, charsetName: String?): String {
        val fragmentAt = rule.indexOf('#').let { if (it < 0) rule.length else it }
        val queryAt = rule.indexOf('?')
        if (queryAt < 0 || queryAt >= fragmentAt) return rule
        val query = rule.substring(queryAt + 1, fragmentAt)
        val encoded = LegadoUrlParameterEncoder.encodeQuery(query, charsetName)
        // EncoderUtils.escape emits %uXXXX. Protect non-triplet percent signs
        // for URI parsing; one URL decode restores the upstream %uXXXX text.
        val uriSafeEncoded = if (charsetName == "escape") {
            Regex("%(?![0-9A-Fa-f]{2})").replace(encoded, "%25")
        } else encoded
        return rule.substring(0, queryAt) +
            if (uriSafeEncoded.isEmpty()) rule.substring(fragmentAt) else "?$uriSafeEncoded" + rule.substring(fragmentAt)
    }
    private fun replacePageTokens(rule: String, page: Int?): String {
        if (page == null) return rule
        return PAGE_TOKEN.replace(rule) { match ->
            val values = match.groupValues[1].split(',')
            values[(page - 1).coerceAtMost(values.lastIndex)].trim()
        }
    }

    private fun containsScript(value: String): Boolean =
        Regex("@js\\s*:|<js>", RegexOption.IGNORE_CASE).containsMatchIn(value) ||
            value.contains("{{")

    private fun parseHeaders(value: Any?): Map<String, String> = when (value) {
        is Map<*, *> -> value.entries.associate { (name, headerValue) ->
            name.toString() to headerValue.toString()
        }
        is String -> runCatching {
            val type = object : TypeToken<Map<String, Any?>>() {}.type
            URL_OPTIONS_GSON.fromJson<Map<String, Any?>>(value, type)
                ?.entries?.associate { (name, headerValue) -> name to headerValue.toString() }
                .orEmpty()
        }.getOrDefault(emptyMap())
        else -> emptyMap()
    }

    private fun bodyValue(value: Any?): String? = when (value) {
        null -> null
        is String -> value
        else -> URL_OPTIONS_GSON.toJson(value)
    }

    private fun parseRequestTimeoutMillis(value: Any?): Long? {
        val timeout = when (value) {
            is Byte, is Short, is Int, is Long -> (value as Number).toLong()
            is Float, is Double -> value.toDouble().takeIf {
                it.isFinite() && it % 1.0 == 0.0 && it <= Long.MAX_VALUE.toDouble()
            }?.toLong()
            is Number -> value.toLong()
            is String -> value.trim().toLongOrNull()
            else -> null
        }
        return timeout?.takeIf { it in 1..Int.MAX_VALUE.toLong() }
    }

    private fun parseBooleanOption(value: Any?): Boolean? = when (value) {
        is Boolean -> value
        is Number -> when (value.toDouble()) {
            0.0 -> false
            1.0 -> true
            else -> null
        }
        is String -> when (value.trim().lowercase()) {
            "true", "1" -> true
            "false", "0" -> false
            else -> null
        }
        else -> null
    }

    private fun useWebViewOption(value: Any?): Boolean = when (value) {
        null, "", false, "false" -> false
        else -> true
    }

    private data class PinnedUrlOption(
        val method: String? = null,
        val charset: String? = null,
        val headers: Any? = null,
        val body: Any? = null,
        val origin: String? = null,
        val retry: Int? = null,
        val type: String? = null,
        val webView: Any? = null,
        val webJs: String? = null,
        val timeout: Any? = null,
        val followRedirects: Any? = null,
        @SerializedName(value = "dnsIp", alternate = ["resolveIp"])
        val dnsIp: String? = null,
        val js: String? = null,
        val bodyJs: String? = null,
        val serverID: Long? = null,
        val webViewDelayTime: Long? = null,
    )

    /**
     * Pinned GSON's MapDeserializerDoubleAsIntFix is used when headers are
     * supplied as a JSON string and parsed as Map<String, Any>. Keep this
     * separate from Any?-typed object fields, which use ObjectTypeAdapter.
     */
    private class PinnedMapJsonDeserializer : JsonDeserializer<Map<String, Any?>?> {
        override fun deserialize(
            json: JsonElement,
            typeOfT: Type,
            context: JsonDeserializationContext,
        ): Map<String, Any?>? = read(json) as? Map<String, Any?>

        private fun read(json: JsonElement): Any? = when {
            json.isJsonArray -> json.asJsonArray.map(::read)
            json.isJsonObject -> LinkedHashMap<String, Any?>().apply {
                json.asJsonObject.entrySet().forEach { (key, value) -> put(key, read(value)) }
            }
            json.isJsonPrimitive -> {
                val primitive = json.asJsonPrimitive
                when {
                    primitive.isBoolean -> primitive.asBoolean
                    primitive.isString -> primitive.asString
                    primitive.isNumber -> {
                        val number = primitive.asNumber
                        if (ceil(number.toDouble()) == number.toLong().toDouble()) {
                            number.toLong()
                        } else {
                            number.toDouble()
                        }
                    }
                    else -> null
                }
            }
            else -> null
        }
    }

    private class PinnedStringJsonDeserializer : JsonDeserializer<String?> {
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): String? =
            when {
                json.isJsonPrimitive -> json.asString
                json.isJsonNull -> null
                else -> json.toString()
            }
    }

    private class PinnedIntJsonDeserializer : JsonDeserializer<Int?> {
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): Int? =
            if (json.isJsonPrimitive && json.asJsonPrimitive.isNumber) {
                runCatching { json.asInt }.getOrNull()
            } else null
    }

    private fun failure(message: String) =
        EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, message)

    private val MAP_ANY_TYPE = object : TypeToken<Map<String?, Any?>?>() {}.type
    private val URL_OPTIONS_GSON = GsonBuilder()
        .registerTypeAdapter(MAP_ANY_TYPE, PinnedMapJsonDeserializer())
        .setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE)
        .registerTypeAdapter(String::class.java, PinnedStringJsonDeserializer())
        .registerTypeAdapter(Int::class.java, PinnedIntJsonDeserializer())
        .disableHtmlEscaping()
        .create()
    private val STRICT_OPTIONS_GSON = URL_OPTIONS_GSON.newBuilder()
        .setStrictness(Strictness.STRICT)
        .create()
    private val LEGACY_OPTIONS_GSON = URL_OPTIONS_GSON
    private val PAGE_TOKEN = Regex("<([^<>]*)>")
    private val OPTION_SEPARATOR = Regex("\\s*,\\s*(?=\\{)")
    private const val MAX_WEBVIEW_DELAY_MILLIS = 60_000L
}

data class LegadoResolvedUrl(
    val url: String,
    val method: String = "GET",
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
    val timeoutMillis: Long? = null,
    val followRedirects: Boolean? = null,
    val retryCount: Int = 0,
    val charset: String? = null,
    val js: String? = null,
    val bodyJs: String? = null,
    val webView: Boolean = false,
    val webJs: String? = null,
    val webViewDelayMillis: Long = 0L,
    val dnsIp: String? = null,
)
