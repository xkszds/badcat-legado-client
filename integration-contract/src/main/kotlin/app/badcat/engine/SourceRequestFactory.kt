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

    /**
     * Pinned Legado AppConfig.getPrefUserAgent() default for this upstream
     * revision (CronetMainVersion=152.0.0.0). BaseSource/HttpHelper adds it
     * whenever an imported source does not define a User-Agent.
     */
    const val LEGADO_DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/152.0.0.0 Safari/537.36"

    fun create(
        source: BookSource,
        url: String,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
    ): EngineResult<SourceHttpRequest> = createRequest(
        source = source,
        url = url,
        method = method,
        headers = headers,
        body = body,
    )

    fun create(
        source: BookSource,
        resolved: LegadoResolvedUrl,
    ): EngineResult<SourceHttpRequest> = createRequest(
        source = source,
        url = resolved.url,
        method = resolved.method,
        headers = resolved.headers,
        body = resolved.body,
        readTimeoutMillis = resolved.timeoutMillis,
        followRedirects = resolved.followRedirects,
        retryCount = resolved.retryCount,
        parameterCharset = resolved.charset,
        dnsIp = resolved.dnsIp,
    )

    private fun createRequest(
        source: BookSource,
        url: String,
        method: String,
        headers: Map<String, String>,
        body: String?,
        readTimeoutMillis: Long? = null,
        followRedirects: Boolean? = null,
        retryCount: Int = 0,
        parameterCharset: String? = null,
        dnsIp: String? = null,
    ): EngineResult<SourceHttpRequest> {
        if (source.id.isBlank() || url.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source identity and request URL must not be blank",
            )
        }

        if (retryCount !in 0..5 ||
            readTimeoutMillis?.let { it <= 0 || it > Int.MAX_VALUE } == true
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Retry count must be 0..5 and timeout must be within the supported millisecond range",
            )
        }
        if (parameterCharset != null && parameterCharset != "escape") {
            val validCharset = runCatching { java.nio.charset.Charset.forName(parameterCharset) }.isSuccess
            if (!validCharset) {
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Unsupported URL parameter charset '$parameterCharset'",
                )
            }
        }
        val validatedDnsIp = dnsIp?.takeIf { it.isNotBlank() }?.also {
            runCatching { parseDnsIpAddresses(it) }.getOrElse { failure ->
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Invalid Legado dnsIp/resolveIp option: ${failure.message}",
                    failure,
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

        val sourceHeaders = parseHeaders(source.header)
            ?: return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source header must be a JSON object with string values",
            )

        // HTTP field names are case-insensitive. Normalize collisions from the
        // imported source JSON as well as per-request overrides so OkHttp never
        // receives two differently-cased values for the same logical header.
        val merged = LinkedHashMap<String, String>()
        fun putHeader(name: String, value: String) {
            val existing = merged.keys.firstOrNull { it.equals(name, ignoreCase = true) }
            if (existing != null) merged.remove(existing)
            merged[name] = value
        }
        sourceHeaders.forEach { (name, value) -> putHeader(name, value) }
        headers.forEach { (name, value) -> putHeader(name, value) }

        // Legado treats proxy as a transport option, never as a destination header.
        val proxyHeader = merged.entries.firstOrNull { it.key.equals("proxy", ignoreCase = true) }
        val proxyConfig = proxyHeader?.value?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { parseProxyConfig(raw) }.getOrElse { failure ->
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Invalid Legado proxy configuration: ${failure.message}",
                    failure,
                )
            }
        }
        proxyHeader?.key?.let(merged::remove)
        runCatching { validateDnsIpProxyCompatibility(proxyConfig, validatedDnsIp) }
            .getOrElse { failure ->
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    failure.message ?: "Invalid DNS/proxy combination",
                    failure,
                )
            }

        if (merged.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            putHeader("User-Agent", LEGADO_DEFAULT_USER_AGENT)
        }
        if (merged.any { (name, value) -> !isValidHeader(name, value) }) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Request headers contain an invalid name or control character",
            )
        }

        val prepared = LegadoUrlParameterEncoder.prepareRequest(
            url = url,
            method = normalizedMethod,
            body = body,
            headers = merged,
            charsetName = parameterCharset,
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
                sourceBaseUrl = source.baseUrl,
                method = normalizedMethod,
                headers = merged,
                body = prepared.body,
                useCookieJar = source.enabledCookieJar != false,
                readTimeoutMillis = readTimeoutMillis,
                followRedirects = followRedirects,
                retryCount = retryCount,
                parameterCharset = parameterCharset,
                dnsIp = validatedDnsIp,
                proxyConfig = proxyConfig,
            ),
        )
    }

    private val SUPPORTED_METHODS = setOf(
        "GET", "HEAD", "POST", "PUT", "PATCH", "PROPPATCH", "REPORT",
    )

    private fun isValidHeader(name: String, value: String): Boolean {
        if (name.isEmpty() || name.any { it !in HEADER_NAME_CHARS }) return false
        return value.none { char ->
            char == '\r' || char == '\n' ||
                (char.code < 0x20 && char != '\t') || char.code == 0x7f
        }
    }

    private val HEADER_NAME_CHARS =
        "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!#$%&'*+-.^_`|~"

    private fun parseHeaders(raw: String?): Map<String, String>? {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JsonParser.parseString(raw)
            require(root.isJsonObject)
            buildMap {
                root.asJsonObject.entrySet().forEach { (name, value) ->
                    require(value.isJsonPrimitive && value.asJsonPrimitive.isString)
                    put(name, value.asString)
                }
            }
        }.getOrNull()
    }
}
