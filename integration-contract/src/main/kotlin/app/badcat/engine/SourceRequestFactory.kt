package app.badcat.engine

import com.google.gson.JsonParser
import java.net.URI

/**
 * Converts source-level request settings into the transport contract.
 *
 * This handles static source headers, per-request overrides and the cookie policy
 * flag. The resolved URL overload also carries static HTTP options supported by
 * the transport. Script-generated options remain outside this factory.
 */
object SourceRequestFactory {

    fun create(
        source: BookSource,
        url: String,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
        sourceHeaders: Map<String, String>? = null,
    ): EngineResult<SourceHttpRequest> = createRequest(
        source = source,
        url = url,
        method = method,
        headers = headers,
        body = body,
        sourceHeaders = sourceHeaders,
    )

    fun create(
        source: BookSource,
        resolved: LegadoResolvedUrl,
        sourceHeaders: Map<String, String>? = null,
    ): EngineResult<SourceHttpRequest> = createRequest(
        source = source,
        url = resolved.url,
        method = resolved.method,
        headers = resolved.headers,
        body = resolved.body,
        timeoutMillis = resolved.timeoutMillis,
        followRedirects = resolved.followRedirects,
        retryCount = resolved.retryCount,
        responseCharset = resolved.charset,
        dnsIp = resolved.dnsIp,
        queryAlreadyEncoded = true,
        sourceHeaders = sourceHeaders,
    )

    private fun createRequest(
        source: BookSource,
        url: String,
        method: String,
        headers: Map<String, String>,
        body: String?,
        timeoutMillis: Long? = null,
        followRedirects: Boolean? = null,
        retryCount: Int = 0,
        responseCharset: String? = null,
        dnsIp: String? = null,
        queryAlreadyEncoded: Boolean = false,
        sourceHeaders: Map<String, String>? = null,
    ): EngineResult<SourceHttpRequest> {
        if (source.id.isBlank() || url.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source identity and request URL must not be blank",
            )
        }
        if (url.length > MAX_REQUEST_URL_CHARS) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Request URL exceeds the configured character limit",
            )
        }

        if (retryCount !in 0..5 ||
            timeoutMillis?.let { it <= 0 || it > Int.MAX_VALUE } == true
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Retry count must be 0..5 and timeout must be within the supported millisecond range",
            )
        }
        if (responseCharset != null && responseCharset != "escape") {
            val validCharset = runCatching { java.nio.charset.Charset.forName(responseCharset) }.isSuccess
            if (!validCharset) {
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Unsupported response charset '$responseCharset'",
                )
            }
        }

        val normalizedMethod = method.uppercase()
        if (normalizedMethod !in SUPPORTED_METHODS) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "HTTP method '$normalizedMethod' is not supported by the source transport",
            )
        }

        if (headers.size > MAX_HEADER_COUNT) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Request headers exceed the configured count limit",
            )
        }

        val parsedSourceHeaders = sourceHeaders ?: (parseHeaders(source.header)
            ?: return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source header must be a JSON object with string values",
            ))

        // HTTP field names are case-insensitive. Normalize collisions from the
        // imported source JSON as well as per-request overrides so OkHttp never
        // receives two differently-cased values for the same logical header.
        val merged = LinkedHashMap<String, String>()
        fun putHeader(name: String, value: String) {
            val existing = merged.keys.firstOrNull { it.equals(name, ignoreCase = true) }
            if (existing != null) merged.remove(existing)
            merged[name] = value
        }
        parsedSourceHeaders.forEach { (name, value) -> putHeader(name, value) }
        headers.forEach { (name, value) -> putHeader(name, value) }
        if (merged.any { (name, value) -> !isValidHeader(name, value) }) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Request headers contain an invalid name or control character",
            )
        }
        if (!headersWithinLimits(merged)) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Request headers exceed the configured count or size limits",
            )
        }

        val prepared = LegadoUrlParameterEncoder.prepareRequest(
            url = url,
            method = normalizedMethod,
            body = body,
            headers = merged,
            charsetName = responseCharset,
            queryAlreadyEncoded = queryAlreadyEncoded,
        )

        val preparedUri = runCatching { URI(prepared.url) }.getOrNull()
        if (preparedUri == null ||
            preparedUri.scheme?.lowercase() !in setOf("http", "https") ||
            preparedUri.host.isNullOrBlank() ||
            preparedUri.rawUserInfo != null ||
            preparedUri.port == 0 ||
            preparedUri.port > 65_535
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Prepared request URL must remain an absolute HTTP(S) URL without embedded credentials",
            )
        }

        return EngineResult.Success(
            SourceHttpRequest(
                sourceId = source.id,
                url = prepared.url,
                method = normalizedMethod,
                headers = merged,
                body = prepared.body,
                useCookieJar = source.enabledCookieJar == true,
                timeoutMillis = timeoutMillis,
                followRedirects = followRedirects,
                retryCount = retryCount,
                responseCharset = responseCharset,
                dnsIp = dnsIp,
            ),
        )
    }

    /** Resolve pinned BaseSource.getHeaderMap behavior before transport dispatch. */
    suspend fun resolveSourceHeaders(
        source: BookSource,
        scriptRuntime: SourceScriptRuntime,
        defaultUserAgent: String,
    ): EngineResult<Map<String, String>> {
        if (source.id.isBlank()) return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Source identity must not be blank")
        val raw = source.header?.trim().orEmpty()
        var json = raw
        if (raw.length > MAX_HEADER_JSON_CHARS) {
            json = ""
        } else {
            val inline = INLINE_HEADER_JS.matchEntire(raw)
            if (inline != null) {
                val js = inline.groups[1]?.value ?: inline.groups[2]?.value
                if (js.isNullOrBlank()) {
                    json = ""
                } else {
                    val encoded = com.google.gson.Gson().toJson(js)
                    when (val evaluated = scriptRuntime.evaluate(source, "JSON.stringify(eval($encoded))")) {
                        is EngineResult.Success -> {
                            val value = runCatching { JsonParser.parseString(evaluated.value) }.getOrNull()
                            json = if (value?.isJsonPrimitive == true && value.asJsonPrimitive.isString) value.asString else evaluated.value
                        }
                        is EngineResult.Failure -> {
                            if (evaluated.code == EngineErrorCode.CANCELLED || evaluated.cause is kotlinx.coroutines.CancellationException) {
                                throw evaluated.cause as? kotlinx.coroutines.CancellationException
                                    ?: kotlinx.coroutines.CancellationException("Source header evaluation cancelled")
                            }
                            json = ""
                        }
                    }
                }
            }
        }
        val parsed = runCatching {
            if (json.isBlank() || json.length > MAX_HEADER_JSON_CHARS) return@runCatching emptyMap()
            val root = JsonParser.parseString(json)
            if (!root.isJsonObject || root.asJsonObject.size() > MAX_HEADER_COUNT) return@runCatching emptyMap()
            buildMap {
                root.asJsonObject.entrySet().forEach { (name, value) ->
                    require(value.isJsonPrimitive && !value.isJsonNull)
                    put(name, value.asJsonPrimitive.asString)
                }
            }
        }.getOrDefault(emptyMap())
        val result = LinkedHashMap<String, String>()
        parsed.forEach { (name, value) -> result[name] = value }
        if (defaultUserAgent.isNotBlank() && result.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            result["User-Agent"] = defaultUserAgent
        }
        return EngineResult.Success(result)
    }

    private val INLINE_HEADER_JS = Regex("(?is)^<js>(.*?)</js>$|^@js:([\\s\\S]*)$")
    private const val MAX_REQUEST_URL_CHARS = 16 * 1024
    private val SUPPORTED_METHODS = setOf(
        "GET", "HEAD", "POST", "PUT", "PATCH", "PROPPATCH", "REPORT",
    )

    private fun headersWithinLimits(headers: Map<String, String>): Boolean {
        if (headers.size > MAX_HEADER_COUNT) return false
        var totalChars = 0
        headers.forEach { (name, value) ->
            if (name.length > MAX_HEADER_NAME_CHARS || value.length > MAX_HEADER_VALUE_CHARS) return false
            totalChars += name.length + value.length
            if (totalChars > MAX_HEADER_TOTAL_CHARS) return false
        }
        return true
    }

    private fun isValidHeader(name: String, value: String): Boolean {
        if (name.isEmpty() || name.any { it !in HEADER_NAME_CHARS }) return false
        return value.none { char ->
            char == '\r' || char == '\n' ||
                (char.code < 0x20 && char != '\t') || char.code == 0x7f
        }
    }

    private val HEADER_NAME_CHARS =
        "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!#$%&'*+-.^_`|~"
    private const val MAX_HEADER_COUNT = 100
    private const val MAX_HEADER_NAME_CHARS = 256
    private const val MAX_HEADER_VALUE_CHARS = 8 * 1024
    private const val MAX_HEADER_TOTAL_CHARS = 32 * 1024
    private const val MAX_HEADER_JSON_CHARS = 32 * 1024

    private fun parseHeaders(raw: String?): Map<String, String>? {
        if (raw.isNullOrBlank()) return emptyMap()
        if (raw.length > MAX_HEADER_JSON_CHARS) return null
        return runCatching {
            val root = JsonParser.parseString(raw)
            require(root.isJsonObject)
            require(root.asJsonObject.size() <= MAX_HEADER_COUNT)
            buildMap {
                root.asJsonObject.entrySet().forEach { (name, value) ->
                    require(value.isJsonPrimitive && value.asJsonPrimitive.isString)
                    put(name, value.asString)
                }
            }
        }.getOrNull()
    }
}
