package app.badcat.engine

import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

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
        headerMapOverride: Boolean = false,
    ): EngineResult<SourceHttpRequest> = createRequest(
        source = source,
        url = url,
        method = method,
        headers = headers,
        body = body,
        headerMapOverride = headerMapOverride,
        loginHeaderCheckUrl = url,
    )

    fun create(
        source: BookSource,
        resolved: LegadoResolvedUrl,
        useWebView: Boolean = true,
    ): EngineResult<SourceHttpRequest> = createRequest(
        source = source,
        // The resolver keeps a URI-safe encoded URL plus the same absolute URL
        // with its raw query. Always hand the raw query to the factory so AnalyzeUrl
        // applies charset/escape encoding exactly once, after URL-option JS has run.
        url = resolved.urlForScript ?: resolved.url,
        method = resolved.method,
        headers = resolved.headers,
        body = resolved.body,
        timeoutMillis = resolved.timeoutMillis,
        followRedirects = resolved.followRedirects,
        retryCount = resolved.retryCount,
        requestCharset = resolved.charset,
        origin = resolved.origin,
        serverId = resolved.serverId,
        type = resolved.type,
        dnsIp = resolved.dnsIp,
        webView = resolved.webView && useWebView,
        loginHeaderCheckUrl = resolved.loginHeaderCheckUrl ?: resolved.url,
        baseUrlForLoginCheck = resolved.loginHeaderBaseUrl,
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
        requestCharset: String? = null,
        origin: String? = null,
        serverId: Long? = null,
        type: String? = null,
        dnsIp: String? = null,
        webView: Boolean = false,
        headerMapOverride: Boolean = false,
        loginHeaderCheckUrl: String? = null,
        baseUrlForLoginCheck: String? = null,
    ): EngineResult<SourceHttpRequest> {
        if (source.id.isBlank() || url.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source identity and request URL must not be blank",
            )
        }

        // AnalyzeUrl normalizes the method before deriving urlNoQuery.
        val requestedMethod = method.uppercase()
        val normalizedMethod = when (requestedMethod) {
            "POST" -> "POST"
            "HEAD" -> if (type != null) "GET" else "HEAD"
            else -> "GET"
        }

        if (url.startsWith("data:")) {
            if (type == null || !LegadoBase64DataUri.isBase64(url, normalizedMethod)) {
                val message = "Only a valid base64 data URI with a non-null AnalyzeUrl type is supported"
                val requestUrlFailure = runCatching {
                    okhttp3.Request.Builder().url(url).build()
                }.exceptionOrNull()
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    message,
                    requestUrlFailure ?: IllegalArgumentException(message),
                )
            }
            // AnalyzeUrl.getByteArrayIfDataUri returns before cookies, headers,
            // request options, query/form encoding or HTTP transport are used.
            return EngineResult.Success(
                SourceHttpRequest(
                    sourceId = source.id,
                    url = url,
                    method = normalizedMethod,
                    type = type,
                    useCookieJar = false,
                ),
            )
        }

        // AnalyzeUrl returns type/binary responses before considering its WebView branch.
        // Ordinary text requests must not silently fall back to OkHttp when WebView is unavailable.
        if (type == null && webView) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "AnalyzeUrl WebView requests require the Legado WebView host",
            )
        }

        if (timeoutMillis?.let { it <= 0 || it > Int.MAX_VALUE } == true) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Timeout must be within the supported millisecond range",
            )
        }
        // A non-null AnalyzeUrl headerMapF (including an empty map) replaces
        // BaseSource.getHeaderMap() entirely. In that branch, only the supplied
        // map is eligible for the exact lowercase "proxy" extraction.
        val selectedHeaders = if (headerMapOverride) {
            LinkedHashMap(headers)
        } else {
            val parsedSourceHeaders = parseHeaders(source.header)
                ?: return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Source header must be a JSON object with string values",
                )
            LinkedHashMap(parsedSourceHeaders)
        }
        // AnalyzeUrl extracts exact lowercase "proxy" from the selected header map
        // before URL-option headers are applied. URL-option "proxy" therefore stays
        // an ordinary HTTP header in the non-override branch.
        val sourceProxy = selectedHeaders.remove("proxy")
        val proxyConfig = sourceProxy?.takeIf { it.isNotBlank() }?.let { rawProxy ->
            try {
                parseLegadoProxyConfig(rawProxy)
            } catch (invalid: IllegalArgumentException) {
                return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    invalid.message ?: "Invalid source proxy configuration",
                    invalid,
                )
            }
        }
        if (proxyConfig != null && !dnsIp.isNullOrBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "dnsIp cannot be used together with a proxy",
                IllegalArgumentException("dnsIp cannot be used together with a proxy"),
            )
        }

        // AnalyzeUrl uses a case-sensitive LinkedHashMap: URL-option headers
        // replace source headers only when the key spelling is exactly equal.
        // Preserve differently-cased keys as distinct entries, then let the
        // transport append them in insertion order like Request.Builder.addHeader.
        // BaseSource adds the default User-Agent after source headers but before
        // AnalyzeUrl applies URL-option headers. An exact "User-Agent" option key
        // therefore replaces the default, while a differently-cased key coexists.
        val baseHeaders = LinkedHashMap(selectedHeaders)
        val urlOptionHeaders = if (headerMapOverride) emptyMap() else LinkedHashMap(headers)
        val injectDefaultUserAgentBeforeHeaders =
            !headerMapOverride &&
                selectedHeaders.keys.none { it.equals("User-Agent", ignoreCase = true) } &&
                "User-Agent" !in headers
        val merged = LinkedHashMap<String, String>()
        merged.putAll(selectedHeaders)
        if (!headerMapOverride) {
            headers.forEach { (name, value) -> merged[name] = value }
        }
        val invalidHeader = merged.entries.firstOrNull { (name, value) -> !isValidHeader(name, value) }
        if (invalidHeader != null) {
            val message = "Request headers contain an invalid name or control character"
            val requestBuilderFailure = runCatching {
                okhttp3.Request.Builder().addHeader(invalidHeader.key, invalidHeader.value)
            }.exceptionOrNull()
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                message,
                requestBuilderFailure ?: IllegalArgumentException(message),
            )
        }

        val prepared = try {
            LegadoUrlParameterEncoder.prepareRequest(
                url = url,
                method = normalizedMethod,
                body = body,
                headers = merged,
                charsetName = requestCharset,
            )
        } catch (error: Exception) {
            val failure = AnalyzeUrlParameterEncodingException(error)
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                failure.message ?: "Unable to encode AnalyzeUrl request parameters",
                failure,
            )
        }
        val preparedUrl = prepared.url
        val preparedBody = prepared.body

        // OkHttp's URL parser is the transport capability gate. Validate a copy
        // with legacy %uXXXX escapes masked as literal percent text: AnalyzeUrl's
        // EncoderUtils.escape emits that non-RFC form and the actual request URL
        // must remain unchanged until OkHttp canonicalizes it.
        // Do not reject URL userinfo here: pinned AnalyzeUrl/OkHttp accepts it
        // and may send those credentials to the selected host. This compatibility
        // behavior is intentionally distinct from WebUrlResolver's untrusted-link gate.
        val validationUrl = preparedUrl.replace("%u", "%25u", ignoreCase = true)
        val parsedHttpUrl = validationUrl.toHttpUrlOrNull()
        if (parsedHttpUrl == null || parsedHttpUrl.scheme !in setOf("http", "https")) {
            val message = "Prepared request URL must be an absolute HTTP(S) URL"
            val requestUrlFailure = runCatching {
                okhttp3.Request.Builder().url(validationUrl).build()
            }.exceptionOrNull()
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                message,
                requestUrlFailure ?: IllegalArgumentException(message),
            )
        }

        return EngineResult.Success(
            SourceHttpRequest(
                sourceId = source.id,
                url = preparedUrl,
                method = normalizedMethod,
                headers = merged,
                body = preparedBody,
                useCookieJar = source.enabledCookieJar == true,
                timeoutMillis = timeoutMillis,
                followRedirects = followRedirects,
                retryCount = retryCount,
                type = type,
                // AnalyzeUrl charset is only for query/form encoding; response decoding
                // follows ResponseBody.text(): HTTP charset, HTML meta, then detection.
                requestCharset = requestCharset,
                origin = origin,
                serverId = serverId,
                dnsIp = dnsIp,
                proxy = proxyConfig,
                // Preserve BaseSource default-UA insertion before URL-option headers.
                injectDefaultUserAgentBeforeHeaders = injectDefaultUserAgentBeforeHeaders,
                bypassLoginHeaders = headerMapOverride,
                loginHeaderEligible = if (headerMapOverride) false else isLoginHeaderSite(
                    sourceKey = source.id,
                    requestUrl = loginHeaderCheckUrl ?: url,
                    baseUrl = baseUrlForLoginCheck ?: source.baseUrl,
                ),
                baseHeaders = baseHeaders,
                urlOptionHeaders = urlOptionHeaders,
                // AnalyzeUrl uses source.getKey() as CookieStore namespace when it is not a URL.
                cookieStoreKey = source.id.takeIf { it.toHttpUrlOrNull() == null },
            ),
        )
    }

    /** Mirrors AnalyzeUrl.isLoginHeaderSite(mUrl): unknown domains fail open, valid domains compare registrable domains. */
    private fun isLoginHeaderSite(sourceKey: String, requestUrl: String, baseUrl: String): Boolean {
        val sourceDomain = registrableDomain(sourceKey) ?: return true
        val target = requestUrl.takeIf { it.startsWith("http", ignoreCase = true) }
            ?: baseUrl.takeIf { it.isNotBlank() }
            ?: return true
        val targetDomain = registrableDomain(target) ?: return true
        return targetDomain.equals(sourceDomain, ignoreCase = true)
    }

    private fun registrableDomain(value: String): String? {
        // Match NetworkUtils.getBaseUrl(): source URLs may append an @js: payload
        // after the transport host, which must not participate in domain parsing.
        val jsIndex = value.indexOf("@js:", ignoreCase = true)
        val urlValue = if (jsIndex >= 0) value.substring(0, jsIndex) else value
        if (!urlValue.startsWith("http://", ignoreCase = true) &&
            !urlValue.startsWith("https://", ignoreCase = true)
        ) return null
        val host = urlValue.toHttpUrlOrNull()?.host ?: return null
        val isIpv4 = host.matches(Regex("^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$"))
        if (':' in host || isIpv4) return host
        // Upstream returns null when the input is itself a public suffix or
        // cannot be reduced to a registrable domain; the caller then fails open.
        return runCatching {
            okhttp3.internal.publicsuffix.PublicSuffixDatabase.get().getEffectiveTldPlusOne(host)
        }.getOrNull()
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

    private fun parseHeaders(raw: String?): Map<String, String>? {
        if (raw.isNullOrBlank()) return emptyMap()
        // BaseSource.getHeaderMap() catches malformed JSON and continues with
        // its default headers; only a parsed null value remains a request error.
        val root = runCatching { JsonParser.parseString(raw) }.getOrNull()
            ?.takeIf { it.isJsonObject }
            ?: return emptyMap()
        return runCatching {
            buildMap {
                root.asJsonObject.entrySet().forEach { (name, value) ->
                    // BaseSource StringJsonDeserializer maps JSON null to null,
                    // and AnalyzeUrl.init() then calls entry.value.toString(), yielding
                    // the literal "null" header value rather than rejecting the source.
                    put(
                        name,
                        if (value.isJsonNull) "null"
                        else if (value.isJsonPrimitive) value.asString
                        else value.toString(),
                    )
                }
            }
        }.getOrNull()
    }
}
