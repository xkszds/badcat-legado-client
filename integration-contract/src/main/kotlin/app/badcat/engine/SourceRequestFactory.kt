package app.badcat.engine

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
        sourceHeaders: Map<String, String>? = null,
        callTimeoutMillis: Long? = null,
        extractProxyHeader: Boolean = true,
        allowWebView: Boolean = false,
    ): EngineResult<SourceHttpRequest> = createRequest(
        source = source,
        url = url,
        method = method,
        headers = if (headerMapOverride) emptyMap() else headers,
        headerMap = if (headerMapOverride) headers else emptyMap(),
        body = body,
        headerMapOverride = headerMapOverride,
        sourceHeaders = sourceHeaders,
        loginHeaderCheckUrl = url,
        callTimeoutMillis = callTimeoutMillis,
        extractProxyHeader = extractProxyHeader,
    )

    fun create(
        source: BookSource,
        resolved: LegadoResolvedUrl,
        useWebView: Boolean = true,
        sourceHeaders: Map<String, String>? = null,
        headerMapOverride: Boolean = false,
        headerMap: Map<String, String> = emptyMap(),
        callTimeoutMillis: Long? = null,
        allowWebView: Boolean = false,
    ): EngineResult<SourceHttpRequest> = createRequest(
        source = source,
        // The resolver keeps a URI-safe encoded URL plus the same absolute URL
        // with its raw query. Always hand the raw query to the factory so AnalyzeUrl
        // applies charset/escape encoding exactly once, after URL-option JS has run.
        url = resolved.urlForScript ?: resolved.url,
        method = resolved.method,
        headers = resolved.headers,
        headerMap = headerMap,
        body = resolved.body,
        timeoutMillis = resolved.timeoutMillis,
        followRedirects = resolved.followRedirects,
        retryCount = resolved.retryCount,
        requestCharset = resolved.charset,
        origin = resolved.origin,
        serverId = resolved.serverId,
        type = resolved.type,
        dnsIp = resolved.dnsIp,
        webView = resolved.webView && useWebView && resolved.type == null,
        allowWebView = allowWebView,
        headerMapOverride = headerMapOverride,
        loginHeaderCheckUrl = resolved.loginHeaderCheckUrl ?: resolved.url,
        baseUrlForLoginCheck = resolved.loginHeaderBaseUrl,
        sourceHeaders = sourceHeaders,
        callTimeoutMillis = callTimeoutMillis,
    )

    private fun createRequest(
        source: BookSource,
        url: String,
        method: String,
        headers: Map<String, String>,
        headerMap: Map<String, String> = emptyMap(),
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
        allowWebView: Boolean = false,
        headerMapOverride: Boolean = false,
        loginHeaderCheckUrl: String? = null,
        baseUrlForLoginCheck: String? = null,
        sourceHeaders: Map<String, String>? = null,
        callTimeoutMillis: Long? = null,
        extractProxyHeader: Boolean = true,
    ): EngineResult<SourceHttpRequest> {
        if (source.id.isBlank() || url.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Source identity and request URL must not be blank",
            )
        }

        if (!headerMapOverride && sourceHeaders == null && extractSourceHeaderScript(source.header) != null) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Dynamic BaseSource header requires the bounded source JavaScript runtime",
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
        if (type == null && webView && !allowWebView) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "AnalyzeUrl WebView requests require the Legado WebView host",
            )
        }

        if (callTimeoutMillis?.let { it < 0 || it > Int.MAX_VALUE } == true) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Call timeout must be within the supported millisecond range",
                IllegalArgumentException("Call timeout must be within the supported millisecond range"),
            )
        }
        if (timeoutMillis?.let { it <= 0 || it > Int.MAX_VALUE } == true) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Timeout must be within the supported millisecond range",
            )
        }
        // A non-null AnalyzeUrl headerMapF (including an empty map) replaces
        // BaseSource.getHeaderMap() entirely. URL-option headers are still applied
        // afterwards; only headerMapF is eligible for exact lowercase "proxy" extraction.
        val selectedHeaders = if (headerMapOverride) {
            LinkedHashMap(headerMap)
        } else {
            LinkedHashMap(sourceHeaders ?: parseHeaders(source.header))
        }
        // AnalyzeUrl extracts exact lowercase "proxy" from the selected header map
        // before URL-option headers are applied. URL-option "proxy" therefore stays
        // an ordinary HTTP header in both headerMapF and BaseSource-header branches.
        val sourceProxy = if (extractProxyHeader) selectedHeaders.remove("proxy") else null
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
        val urlOptionHeaders = LinkedHashMap(headers)
        val injectDefaultUserAgentBeforeHeaders =
            !headerMapOverride &&
                selectedHeaders.keys.none { it.equals("User-Agent", ignoreCase = true) } &&
                "User-Agent" !in headers
        val merged = LinkedHashMap<String, String>()
        merged.putAll(selectedHeaders)
        headers.forEach { (name, value) -> merged[name] = value }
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

        // OkHttp's URL parser is the transport capability gate. Mask legacy
        // %uXXXX escapes while parsing because AnalyzeUrl's EncoderUtils.escape
        // emits that non-RFC form; keep those raw escapes until the transport
        // Request.Builder canonicalizes them. Ordinary URLs can be stored in
        // canonical HttpUrl form immediately, matching AnalyzeUrl's URL parser.
        // Do not reject URL userinfo: pinned AnalyzeUrl/OkHttp accepts it.
        val hasLegacyUnicodeEscape = preparedUrl.contains("%u", ignoreCase = true)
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
                url = if (hasLegacyUnicodeEscape) preparedUrl else parsedHttpUrl.toString(),
                method = normalizedMethod,
                headers = merged,
                body = preparedBody,
                useCookieJar = source.enabledCookieJar == true,
                timeoutMillis = timeoutMillis,
                callTimeoutMillis = callTimeoutMillis,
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

    /** Parse source header JSON with the pinned BaseSource StringJsonDeserializer semantics. */
    fun parseSourceHeaders(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val parsed = LegadoGsonCompatibility.parseSourceHeaderMap(raw) ?: return emptyMap()
        // AnalyzeUrl.init() calls entry.value.toString(), so JSON null becomes
        // the literal "null" header value. Object/array values are compact JSON.
        return parsed.mapValues { (_, value) -> value.toString() }
    }

    /** Extract the exact whole-value BaseSource JS_PATTERN forms, case-insensitively. */
    fun extractSourceHeaderScript(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isBlank()) return null
        val match = SOURCE_HEADER_JS_PATTERN.matchEntire(text) ?: return null
        return (match.groups[1]?.value ?: match.groups[2]?.value)?.trim()
    }

    private val SOURCE_HEADER_JS_PATTERN = Regex(
        "<js>(.*?)</js>|@js:(.*)",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private fun parseHeaders(raw: String?): Map<String, String> = parseSourceHeaders(raw)
}
