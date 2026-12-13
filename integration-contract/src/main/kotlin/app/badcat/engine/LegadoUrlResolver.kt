package app.badcat.engine

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.Strictness
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.util.LinkedHashMap
import kotlin.math.ceil

/**
 * Resolves the deterministic, non-script subset of Legado AnalyzeUrl syntax.
 *
 * Upstream reference: LegadoTeam/legado AnalyzeUrl.kt at
 * 330e606c4d57e08adc056ff8ab7a4132c784da9.
 *
 * The HTTP gateway evaluates URL JavaScript before calling this AnalyzeUrl reference resolver; HTTP(S) transport validation happens later in SourceRequestFactory.
 * Any script/template marker that reaches this layer is rejected rather than sent literally.
 */
object LegadoUrlResolver {

    // Pinned AnalyzeUrl tries GSONStrict first and then the app's default GSON
    // (LEGACY_STRICT). JsonParser.parseString() is fully LENIENT in Gson 2.14
    // and therefore accepts syntax that the upstream fallback rejects.
    private val strictOptionsGson = GsonBuilder()
        .setStrictness(Strictness.STRICT)
        .create()
    private val legacyOptionsGson = strictOptionsGson.newBuilder()
        .setStrictness(Strictness.LEGACY_STRICT)
        .create()

    fun resolve(
        baseUrl: String,
        ruleUrl: String,
        page: Int? = null,
        scriptsAlreadyEvaluated: Boolean = false,
        loginHeaderCheckUrl: String = ruleUrl,
    ): EngineResult<LegadoResolvedUrl> {

        if (!scriptsAlreadyEvaluated && containsScript(ruleUrl)) {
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

            val parsedOptions = if (optionJson == null) null else parseOptions(optionJson)
            val options = parsedOptions?.value
            val type = options?.string("type")
            val isDataUri = expanded.startsWith("data:")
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
                // NetworkUtils.getAbsoluteURL preserves valid data URLs. The request
                // factory separately enforces the supported base64+type transport path.
                resolvedText = expanded.trim()
                urlForScript = resolvedText
                absolute = resolvedText
                resolvedBaseUrl = LegadoAnalyzeUrlAddressResolver.getBaseUrl(resolvedText) ?: normalizedBaseUrl ?: normalizedBaseUrl
            } else {
                // Build a URI-safe query for the reference resolver, but retain the raw
                // query for AnalyzeUrl's URL-option js stage and the later request encoder.
                // This first pass only makes the intermediate URL URI-safe. AnalyzeUrl
                // runs URL-option js before its real query/form encoding, so an
                // unsupported charset must not fail until the post-script encoder runs.
                expanded = encodeQueryForUri(expanded, options?.string("charset"))
                resolvedText = LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl(normalizedBaseUrl, expanded)
                urlForScript = restoreRawQueryForScript(resolvedText, referenceForScript)
                absolute = resolvedText
                // NetworkUtils.getBaseUrl updates baseUrl only for HTTP(S) destinations;
                // non-web/invalid references remain for the transport gate to reject.
                resolvedBaseUrl = LegadoAnalyzeUrlAddressResolver.getBaseUrl(resolvedText)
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
            val retry = options?.get("retry")
                ?.takeIf {
                    it.isJsonPrimitive &&
                        (it.asJsonPrimitive.isNumber || it.asJsonPrimitive.isString)
                }
                ?.let(::retryCount) ?: 0
            val charset = options?.string("charset")
            // origin/serverID are AnalyzeUrl metadata consumed by higher-level
            // source/WebDAV flows; retain them without turning them into HTTP headers.
            val origin = options?.string("origin")
            val serverId = options?.get("serverID")?.takeUnless { it.isJsonNull }?.let(::longValue)
            val dnsIp = parsedOptions?.dnsIp
            val webView = isWebViewEnabled(options?.get("webView"))
            val js = options?.string("js")
            val bodyJs = options?.string("bodyJs")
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
                    webView = webView,
                    webJs = options?.string("webJs"),
                    // AnalyzeUrl updates baseUrl from the initially resolved URL,
                    // retaining the source base when the destination has no HTTP base.
                    baseUrl = resolvedBaseUrl ?: normalizedBaseUrl,
                    // AnalyzeUrl clamps the optional WebView delay to a non-negative
                    // millisecond value before passing it to BackstageWebView.
                    webViewDelayTimeMillis = options?.get("webViewDelayTime")
                        ?.takeUnless { it.isJsonNull }
                        ?.let(::longValue)
                        ?.coerceAtLeast(0L) ?: 0L,
                    loginHeaderCheckUrl = loginHeaderCheckUrl,
                    // AnalyzeUrl checks login-header eligibility in its constructor,
                    // before initUrl resolves the rule URL or runs URL-option JS.
                    loginHeaderBaseUrl = normalizedBaseUrl,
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

    private fun parseOptions(raw: String): ParsedUrlOptions? {
        // Match AnalyzeUrl.analyzeUrl(): first strict GSON, then the application's
        // default LEGACY_STRICT GSON. Do not use JsonParser.parseString(), which
        // explicitly switches to fully LENIENT mode and accepts extra syntax.
        val parsed = runCatching {
            strictOptionsGson.fromJson(raw, JsonObject::class.java)
        }.getOrNull()?.let { it to strictOptionsGson } ?: runCatching {
            legacyOptionsGson.fromJson(raw, JsonObject::class.java)
        }.getOrNull()?.let { it to legacyOptionsGson } ?: return null
        val (objectValue, gson) = parsed

        // UrlOption.serverID and webViewDelayTime are Long? fields. Gson rejects
        // the entire options object when either has an incompatible JSON type.
        if (!hasValidLongOptionFields(objectValue) ||
            !hasValidIntOptionFields(objectValue) ||
            !hasValidAnyOptionFields(objectValue)
        ) return null

        // JsonObject collapses duplicate keys. Replay fields in source order:
        // boxed retry/Long adapters can reject an invalid earlier duplicate,
        // while StringJsonDeserializer coercions are non-failing and are projected
        // from JsonElement below. dnsIp/resolveIp still uses the last occurrence.
        val dnsIp = try {
            readLastDnsIpOccurrence(raw, gson)
        } catch (_: Exception) {
            return null
        }
        return ParsedUrlOptions(objectValue, dnsIp)
    }

    private fun readLastDnsIpOccurrence(raw: String, gson: com.google.gson.Gson): String? {
        val intAdapter = gson.getAdapter(Int::class.javaObjectType)
        val longAdapter = gson.getAdapter(Long::class.javaObjectType)
        val valueAdapter = gson.getAdapter(JsonElement::class.java)
        var lastDnsIp: JsonElement? = null
        gson.newJsonReader(java.io.StringReader(raw)).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "dnsIp", "resolveIp" -> lastDnsIp = valueAdapter.read(reader)
                    "retry" -> intAdapter.read(reader)
                    "serverID", "webViewDelayTime" -> longAdapter.read(reader)
                    "headers", "body", "webView", "timeout", "followRedirects" ->
                        validateLongOrDoubleAny(reader)
                    else -> valueAdapter.read(reader)
                }
            }
            reader.endObject()
        }
        return lastDnsIp?.takeUnless { it.isJsonNull }?.let(::scalarString)
    }

    private data class ParsedUrlOptions(
        val value: JsonObject,
        val dnsIp: String?,
    )

    private fun hasValidLongOptionFields(options: JsonObject): Boolean =
        listOf("serverID", "webViewDelayTime").all { name ->
            val value = options.get(name)
            value == null || value.isJsonNull || runCatching { longValue(value) }.isSuccess
        }

    // UrlOption uses Gson StringJsonDeserializer: primitives use asString(),
    // while arrays/objects become compact JSON text. Null remains null.
    private fun scalarString(value: JsonElement): String = when {
        value.isJsonPrimitive -> value.asString
        value.isJsonObject || value.isJsonArray -> value.toString()
        else -> throw IllegalArgumentException("URL option string value must not be null")
    }
    // Validate every occurrence, not only the final JsonObject value: Gson
    // deserializes duplicate Any? fields in order and rejects non-finite numbers
    // even when a later duplicate would otherwise overwrite them.
    private fun validateLongOrDoubleAny(reader: JsonReader) {
        when (reader.peek()) {
            JsonToken.BEGIN_ARRAY -> {
                reader.beginArray()
                while (reader.hasNext()) validateLongOrDoubleAny(reader)
                reader.endArray()
            }
            JsonToken.BEGIN_OBJECT -> {
                reader.beginObject()
                while (reader.hasNext()) {
                    reader.nextName()
                    validateLongOrDoubleAny(reader)
                }
                reader.endObject()
            }
            JsonToken.STRING -> reader.nextString()
            JsonToken.NUMBER -> {
                val raw = reader.nextString()
                if (raw.toLongOrNull() == null) {
                    val value = raw.toDouble()
                    require(value.isFinite()) {
                        "URL option Any number must be finite"
                    }
                }
            }
            JsonToken.BOOLEAN -> reader.nextBoolean()
            JsonToken.NULL -> reader.nextNull()
            else -> throw IllegalArgumentException("Unexpected URL option Any token")
        }
    }

    // UrlOption Any? fields use the pinned GSON LONG_OR_DOUBLE Object adapter.
    // Reject non-finite numeric tokens before later option-specific coercion.
    private fun hasValidAnyOptionFields(options: JsonObject): Boolean =
        listOf("headers", "body", "webView", "timeout", "followRedirects").all { name ->
            val value = options.get(name)
            value == null || value.isJsonNull ||
                (name == "headers" && value.isJsonPrimitive && value.asJsonPrimitive.isString) ||
                runCatching { gsonAnyValue(value) }.isSuccess
        }

    // Gson's Integer adapter delegates to JsonReader.nextInt(): quoted numeric
    // strings and integral decimal/exponent forms are accepted, while fractional
    // and out-of-range values reject the whole UrlOption object.
    private fun hasValidIntOptionFields(options: JsonObject): Boolean {
        val value = options.get("retry") ?: return true
        return value.isJsonNull || runCatching { intValue(value) }.isSuccess
    }

    private fun encodeQueryForUri(rule: String, charsetName: String?): String {
        // AnalyzeUrl splits at the first '?' and treats the entire remaining
        // suffix as query text, even when it contains a '#'. Encode that exact
        // suffix for URI resolution; the original suffix is restored for URL js.
        val queryAt = rule.indexOf('?')
        if (queryAt < 0) return rule
        val query = rule.substring(queryAt + 1)
        val encoded = try {
            LegadoUrlParameterEncoder.encodeQuery(query, charsetName)
        } catch (_: java.nio.charset.IllegalCharsetNameException) {
            // Keep URL resolution available to URL-option js. The request factory
            // applies the configured charset after js and reports errors only if
            // the resulting request still needs parameter encoding.
            LegadoUrlParameterEncoder.encodeQuery(query, null)
        } catch (_: java.nio.charset.UnsupportedCharsetException) {
            LegadoUrlParameterEncoder.encodeQuery(query, null)
        }
        // Preserve an explicit empty '?' marker; HttpUrl.Builder.encodedQuery("")
        // does the same in the pinned upstream request path.
        return rule.substring(0, queryAt + 1) + encoded
    }

    /**
     * Restores the complete original suffix after the first '?' only for
     * AnalyzeUrl's URL-option js input. This includes any '#' text that upstream
     * still treats as part of the query at this stage.
     */
    private fun restoreRawQueryForScript(resolvedUrl: String, originalReference: String): String {
        val queryAt = originalReference.indexOf('?')
        if (queryAt < 0) return resolvedUrl
        val rawQuery = originalReference.substring(queryAt + 1)
        val resolvedQueryAt = resolvedUrl.indexOf('?')
        if (resolvedQueryAt < 0) return resolvedUrl
        return resolvedUrl.substring(0, resolvedQueryAt + 1) + rawQuery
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
            values[(page - 1).coerceAtMost(values.lastIndex)].trim { it <= ' ' }
        }
    }

    private fun containsScript(value: String): Boolean =
        LegadoUrlScriptRule.containsRule(value) ||
            Regex("\\{\\{[\\w\\W]*?\\}\\}").containsMatchIn(value)

    private fun parseHeaders(value: JsonElement?): Map<String, String> {
        if (value == null || value.isJsonNull) return emptyMap()
        val objectValue = when {
            value.isJsonObject -> value.asJsonObject
            value.isJsonPrimitive && value.asJsonPrimitive.isString -> {
                if (value.asString.isBlank()) return emptyMap()
                runCatching { legacyOptionsGson.fromJson(value.asString, JsonObject::class.java) }
                    .getOrNull()
                    ?: return emptyMap()
            }
            else -> return emptyMap()
        }
        val encodedMapValue = value.isJsonPrimitive && value.asJsonPrimitive.isString
        return buildMap {
            objectValue.entrySet().forEach { (name, headerValue) ->
                // A JSON object assigned directly to UrlOption.headers is first
                // deserialized as Any by Gson's LONG_OR_DOUBLE ObjectTypeAdapter.
                // A JSON string is reparsed by getHeaderMap() as Map<String, Any>,
                // which uses the registered MapDeserializerDoubleAsIntFix instead.
                // Keep these two upstream paths distinct (notably for 3.0 -> "3.0"
                // versus 3.0 -> "3").
                val headerValueObject = if (encodedMapValue) {
                    legadoUrlOptionValue(headerValue)
                } else {
                    gsonAnyValue(headerValue)
                }
                put(name, headerValueObject.toString())
            }
        }
    }

    private fun legadoUrlOptionValue(value: JsonElement): Any? = when {
        value.isJsonNull -> null
        value.isJsonPrimitive -> {
            val primitive = value.asJsonPrimitive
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
        value.isJsonArray -> value.asJsonArray.map(::legadoUrlOptionValue)
        value.isJsonObject -> LinkedHashMap<String, Any?>().apply {
            value.asJsonObject.entrySet().forEach { (key, nested) ->
                put(key, legadoUrlOptionValue(nested))
            }
        }
        else -> null
    }

    private fun bodyValue(value: JsonElement): String? = when {
        value.isJsonNull -> null
        value.isJsonPrimitive && value.asJsonPrimitive.isString -> value.asString
        else -> BODY_GSON.toJson(gsonAnyValue(value))
    }

    /**
     * URL-option body is deserialized as Gson Any? upstream, then serialized again by
     * UrlOption.getBody(). Match LONG_OR_DOUBLE numbers, insertion-ordered maps,
     * pretty printing and disabled HTML escaping from the pinned GSON instance.
     */
    private fun gsonAnyValue(value: JsonElement): Any? = when {
        value.isJsonNull -> null
        value.isJsonPrimitive -> {
            val primitive = value.asJsonPrimitive
            when {
                primitive.isBoolean -> primitive.asBoolean
                primitive.isNumber -> {
                    val raw = primitive.asString
                    raw.toLongOrNull() ?: raw.toDouble().also {
                        require(it.isFinite()) { "URL option Any number must be finite" }
                    }
                }
                else -> primitive.asString
            }
        }
        value.isJsonArray -> value.asJsonArray.map(::gsonAnyValue)
        value.isJsonObject -> LinkedHashMap<String, Any?>().apply {
            value.asJsonObject.entrySet().forEach { (key, nested) ->
                put(key, gsonAnyValue(nested))
            }
        }
        else -> null
    }

    private fun longValue(value: JsonElement): Long {
        require(
            value.isJsonPrimitive &&
                (value.asJsonPrimitive.isNumber || value.asJsonPrimitive.isString),
        ) { "URL option long fields must be numeric or numeric strings" }
        val raw = value.asString.trim()
        return raw.toLongOrNull() ?: run {
            // Gson JsonReader.nextLong() falls back to Double.parseDouble and
            // accepts values whose cast back to Long compares exactly.
            val doubleValue = raw.toDouble()
            val longValue = doubleValue.toLong()
            require(doubleValue == longValue.toDouble()) {
                "URL option long value is not an exact Long"
            }
            longValue
        }
    }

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
    private fun intValue(value: JsonElement): Int {
        require(
            value.isJsonPrimitive &&
                (value.asJsonPrimitive.isNumber || value.asJsonPrimitive.isString),
        ) { "URL option retry must be numeric" }
        val raw = value.asString
        return raw.toIntOrNull() ?: run {
            // Gson JsonReader.nextInt() falls back to Double.parseDouble and
            // accepts only values exactly representable as an Int.
            val doubleValue = raw.toDouble()
            val intValue = doubleValue.toInt()
            require(doubleValue == intValue.toDouble()) {
                "URL option retry is not an exact Int"
            }
            intValue
        }
    }

    private fun retryCount(value: JsonElement): Int = intValue(value)

    private fun scalarString(value: JsonElement): String = when {
        value.isJsonPrimitive &&
            (value.asJsonPrimitive.isString || value.asJsonPrimitive.isNumber) -> value.asString
        else -> throw IllegalArgumentException("URL option string value must be a string or number")
    }

    private fun JsonObject.string(name: String): String? =
        get(name)?.takeUnless { it.isJsonNull }?.let(::scalarString)

    private fun failure(message: String) =
        EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, message)

    private val BODY_GSON = GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create()

    private val PAGE_TOKEN = Regex("<(.*?)>")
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
    /** UrlOption.useWebView() truthiness, preserved for the host execution layer. */
    val webView: Boolean = false,
    /** UrlOption webJs source, retained without evaluating it in the resolver. */
    val webJs: String? = null,
    /** AnalyzeUrl's current baseUrl after resolving the initial URL, before option js runs. */
    val baseUrl: String? = null,
    /** Original mUrl used by BaseSource.isLoginHeaderSite before URL-option js rewrites it. */
    val loginHeaderCheckUrl: String? = null,
    /** Normalized source baseUrl used when original mUrl is relative or non-http. */
    val loginHeaderBaseUrl: String? = null,
    /** AnalyzeUrl UrlOption.webViewDelayTime after its max(0, value) normalization. */
    val webViewDelayTimeMillis: Long = 0L,
)
