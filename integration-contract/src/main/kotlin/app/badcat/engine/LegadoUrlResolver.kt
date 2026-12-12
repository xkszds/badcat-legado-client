package app.badcat.engine

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.URI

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
            val type = options?.string("type")?.takeIf { it.isNotBlank() }
            val isDataUri = expanded.startsWith("data:")
            if (isDataUri) {
                require(type != null) { "Base64 data URI requires a nonblank URL option type" }
                require(LegadoBase64DataUri.isBase64(expanded)) {
                    "Only base64 data URIs are supported by the AnalyzeUrl type path"
                }
            } else {
                require(baseUrl.isNotBlank()) { "Base URL must not be blank" }
            }
            // Preserve the pre-encoding reference for AnalyzeUrl's URL-option js stage.
            val referenceForScript = expanded
            // AnalyzeUrl strips the first options suffix from the source base URL before
            // resolving a rule URL; the base-URL options are not request options here.
            val normalizedBaseUrl = stripBaseUrlOptions(baseUrl)
            val resolvedText: String
            val urlForScript: String
            val absolute: String
            val resolvedBaseUrl: String?
            if (isDataUri) {
                // getByteArrayIfDataUri runs before getResponseAwait and must not pass
                // the data URI through URI query encoding or the HTTP URL resolver.
                resolvedText = expanded
                urlForScript = expanded
                absolute = expanded
                resolvedBaseUrl = null
            } else {
                // URI rejects raw Unicode and spaces in query values. Build a safe URI now,
                // but retain the raw query separately because upstream URL-option js runs
                // before AnalyzeUrl encodes query/form parameters.
                expanded = encodeQueryForUri(expanded, options?.string("charset"))
                val base = URI(normalizedBaseUrl)
                require(
                    base.scheme.equals("http", true) &&
                        !base.host.isNullOrBlank() ||
                        base.scheme.equals("https", true) && !base.host.isNullOrBlank(),
                ) { "Base URL must be an absolute HTTP(S) URL" }
                require(base.rawUserInfo == null) { "Base URL must not contain embedded credentials" }

                // Apply the shared fragment sanitizer as well as URI resolution.
                resolvedText = WebUrlResolver.resolve(normalizedBaseUrl, expanded)
                val resolvedUri = URI(resolvedText)
                urlForScript = restoreRawQueryForScript(resolvedText, referenceForScript)
                require(
                    (resolvedUri.scheme.equals("http", true) ||
                        resolvedUri.scheme.equals("https", true)) &&
                        !resolvedUri.host.isNullOrBlank() &&
                        resolvedUri.rawUserInfo == null,
                ) { "Resolved URL must be an absolute HTTP(S) URL without embedded credentials" }
                absolute = resolvedUri.toString()
                // AnalyzeUrl updates its baseUrl to the resolved URL's origin before
                // evaluating URL-option js and later bodyJs.
                resolvedBaseUrl = "${resolvedUri.scheme}://${resolvedUri.rawAuthority}"
            }

            val headers = parseHeaders(options?.get("headers"))
            // Match pinned Legado AnalyzeUrl: POST and HEAD are special cases;
            // all other or unknown method values fall back to GET.
            val method = when (options?.string("method")?.uppercase()) {
                "POST" -> "POST"
                "HEAD" -> "HEAD"
                else -> "GET"
            }
            val body = options?.get("body")?.let(::bodyValue)
            val timeout = options?.get("timeout")?.let(::requestTimeoutMillis)
            val redirects = options?.get("followRedirects")?.let(::booleanOption)
            // Legado UrlOption.retry defaults to zero; sources must explicitly opt in to retries.
            val retry = options?.get("retry")?.takeUnless { it.isJsonNull }?.let(::retryCount) ?: 0
            val charset = options?.string("charset")?.takeIf { it.isNotBlank() }
            // origin/serverID are AnalyzeUrl metadata consumed by higher-level
            // source/WebDAV flows; retain them without turning them into HTTP headers.
            val origin = options?.string("origin")?.takeIf { it.isNotBlank() }
            val serverId = options?.get("serverID")?.takeUnless { it.isJsonNull }?.let(::longValue)
            // UrlOption declares dnsIp with resolveIp as its legacy JSON alias.
            // Preserve the trimmed literal list until the request host is known.
            val dnsIp = (options?.string("dnsIp") ?: options?.string("resolveIp"))
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val webView = isWebViewEnabled(options?.get("webView"))
            val js = options?.string("js")?.takeIf { it.isNotBlank() }
            val bodyJs = options?.string("bodyJs")?.takeIf { it.isNotBlank() }
            if (type == null && (options?.string("webJs")?.isNotBlank() == true || webView)) {
                throw UnsupportedOperationException(
                    "URL options webJs and webView require the Legado WebView runtime",
                )
            }
            if (type == null && charset != null && charset != "escape") {
                // AnalyzeUrl charset configures query/form parameter encoding only.
                // ResponseBody.text() still uses HTTP/meta/EncodingDetect fallback;
                // the exact lowercase "escape" sentinel is valid for request encoding.
                java.nio.charset.Charset.forName(charset)
            }

            EngineResult.Success(
                LegadoResolvedUrl(
                    url = absolute,
                    urlForScript = urlForScript,
                    method = method,
                    headers = headers,
                    body = body,
                    timeoutMillis = timeout,
                    followRedirects = redirects,
                    retryCount = retry,
                    charset = charset,
                    js = js,
                    bodyJs = bodyJs,
                    origin = origin,
                    serverId = serverId,
                    type = type,
                    dnsIp = dnsIp,
                    baseUrl = resolvedBaseUrl,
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

    private fun parseOptions(raw: String): JsonObject {
        val parsed = runCatching { JsonParser.parseString(raw) }.getOrNull()
        if (parsed != null && parsed.isJsonObject) return parsed.asJsonObject

        // Many established Legado sources use the historical Python/JS-style
        // single-quoted option dictionary: {'method':'POST','body':'q={{key}}'}.
        // Convert only quoted-string delimiters, preserving escaped content,
        // then let Gson validate the resulting JSON structure and value types.
        val normalized = normalizeSingleQuotedObject(raw)
        return JsonParser.parseString(normalized).takeIf { it.isJsonObject }?.asJsonObject
            ?: throw IllegalArgumentException("URL options must be an object")
    }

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
        return rule.substring(0, queryAt) +
            if (encoded.isEmpty()) rule.substring(fragmentAt) else "?$encoded" + rule.substring(fragmentAt)
    }
    /**
     * Restores the original query only for AnalyzeUrl's URL-option js input.
     * The transport URL remains URI-safe and is encoded after the script stage.
     */
    private fun restoreRawQueryForScript(resolvedUrl: String, originalReference: String): String {
        val fragmentAt = originalReference.indexOf('#').let { if (it < 0) originalReference.length else it }
        val queryAt = originalReference.indexOf('?')
        if (queryAt < 0 || queryAt >= fragmentAt) return resolvedUrl
        val rawQuery = originalReference.substring(queryAt + 1, fragmentAt)

        val resolvedFragmentAt = resolvedUrl.indexOf('#').let { if (it < 0) resolvedUrl.length else it }
        val resolvedWithoutFragment = resolvedUrl.substring(0, resolvedFragmentAt)
        val resolvedQueryAt = resolvedWithoutFragment.indexOf('?')
        if (resolvedQueryAt < 0) return resolvedUrl
        return resolvedWithoutFragment.substring(0, resolvedQueryAt + 1) +
            rawQuery + resolvedUrl.substring(resolvedFragmentAt)
    }

    /** Mirrors AnalyzeUrl.init's removal of the first comma-plus-object suffix on baseUrl. */
    private fun stripBaseUrlOptions(value: String): String {
        val optionStart = OPTION_SEPARATOR.find(value) ?: return value
        return value.substring(0, optionStart.range.first)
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

    private fun parseHeaders(value: JsonElement?): Map<String, String> {
        if (value == null || value.isJsonNull) return emptyMap()
        val objectValue = when {
            value.isJsonObject -> value.asJsonObject
            value.isJsonPrimitive && value.asJsonPrimitive.isString -> {
                if (value.asString.isBlank()) return emptyMap()
                JsonParser.parseString(value.asString).takeIf { it.isJsonObject }?.asJsonObject
                    ?: throw IllegalArgumentException("URL option headers string must contain a JSON object")
            }
            else -> throw IllegalArgumentException("URL option headers must be an object or JSON object string")
        }
        return buildMap {
            objectValue.entrySet().forEach { (name, headerValue) ->
                // Upstream UrlOption.getHeaderMap() stringifies each Map value,
                // including null, before inserting it into AnalyzeUrl.headerMap.
                require(headerValue.isJsonPrimitive || headerValue.isJsonNull) {
                    "Header values must be scalar"
                }
                put(name, if (headerValue.isJsonNull) "null" else headerValue.asString)
            }
        }
    }

    private fun bodyValue(value: JsonElement): String? = when {
        value.isJsonNull -> null
        value.isJsonPrimitive && value.asJsonPrimitive.isString ->
            value.asString.takeIf { it.isNotBlank() }
        else -> value.toString()
    }

    private fun longValue(value: JsonElement): Long = scalarString(value).toLongOrNull()
        ?: throw IllegalArgumentException("URL option serverID must be an integer")

    /** Mirrors the pinned AnalyzeUrlNetworkOptions timeout parser. */
    private fun requestTimeoutMillis(value: JsonElement): Long? {
        val timeout = when {
            value.isJsonPrimitive && value.asJsonPrimitive.isNumber -> {
                val number = value.asString.toDoubleOrNull() ?: return null
                if (!number.isFinite() || number % 1.0 != 0.0 ||
                    number > Int.MAX_VALUE.toDouble()
                ) return null
                number.toLong()
            }
            value.isJsonPrimitive && value.asJsonPrimitive.isString ->
                value.asString.trim().toLongOrNull()
            else -> null
        }
        return timeout?.takeIf { it in 1..Int.MAX_VALUE.toLong() }
    }

    /** Mirrors the pinned AnalyzeUrlNetworkOptions nullable boolean parser. */
    private fun booleanOption(value: JsonElement): Boolean? = when {
        value.isJsonNull -> null
        value.isJsonPrimitive && value.asJsonPrimitive.isBoolean -> value.asBoolean
        value.isJsonPrimitive && value.asJsonPrimitive.isNumber ->
            when (value.asString.toDoubleOrNull()) {
                0.0 -> false
                1.0 -> true
                else -> null
            }
        value.isJsonPrimitive && value.asJsonPrimitive.isString ->
            when (value.asString.trim().lowercase()) {
                "true", "1" -> true
                "false", "0" -> false
                else -> null
            }
        else -> null
    }

    /** Upstream UrlOption.useWebView treats only null, empty, false and "false" as disabled. */
    private fun isWebViewEnabled(value: JsonElement?): Boolean = when {
        value == null || value.isJsonNull -> false
        value.isJsonPrimitive && value.asJsonPrimitive.isBoolean -> value.asBoolean
        value.isJsonPrimitive && value.asJsonPrimitive.isString ->
            value.asString != "" && value.asString != "false"
        else -> true
    }

    /** Mirrors Gson UrlOption Int? parsing; the transport clamps negative retries to zero. */
    private fun retryCount(value: JsonElement): Int {
        require(value.isJsonPrimitive) { "URL option retry must be an integer" }
        return value.asInt
    }

    private fun scalarString(value: JsonElement): String {
        require(value.isJsonPrimitive) { "URL option must be a scalar" }
        return value.asString
    }

    private fun JsonObject.string(name: String): String? =
        get(name)?.takeUnless { it.isJsonNull }?.let(::scalarString)

    private fun failure(message: String) =
        EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, message)

    private val PAGE_TOKEN = Regex("<([^<>]*)>")
    private val OPTION_SEPARATOR = Regex("\\s*,\\s*(?=\\{)")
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
    /** AnalyzeUrl origin metadata; deliberately not sent as an HTTP request field. */
    val origin: String? = null,
    /** AnalyzeUrl server/WebDAV metadata; deliberately not sent as an HTTP request field. */
    val serverId: Long? = null,
    /** Absolute URL with the original, unencoded query for AnalyzeUrl's pre-encoding js stage. */
    val urlForScript: String? = null,
    /** Nonblank AnalyzeUrl type selects raw-byte lowercase-hex string responses. */
    val type: String? = null,
    /** AnalyzeUrl dnsIp/resolveIp override, scoped to this URL's host. */
    val dnsIp: String? = null,
    /** AnalyzeUrl's current baseUrl after resolving the initial URL, before option js runs. */
    val baseUrl: String? = null,
)
