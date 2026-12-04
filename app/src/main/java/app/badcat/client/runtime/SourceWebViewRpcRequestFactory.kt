package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceRequestFactory
import app.badcat.engine.WebUrlResolver
import com.google.gson.JsonParser

/**
 * Builds WebJsExtensions network-await requests on the foreground process.
 *
 * ajaxAwait and connectAwait follow AnalyzeUrl URL-option parsing. The Jsoup-style
 * get/head/post helpers deliberately do not follow redirects and use only their
 * explicit header map, matching the pinned WebJsExtensions response-interception
 * contract. All requests still use the source-scoped transport and cookie policy.
 */
internal object SourceWebViewRpcRequestFactory {
    fun create(
        source: BookSource,
        template: SourceHttpRequest,
        functionName: String,
        params: List<String?>,
    ): EngineResult<SourceHttpRequest> {
        fun arg(index: Int): String? = params.getOrNull(index)
        fun timeout(index: Int, default: Long): EngineResult<Long> {
            val raw = arg(index)?.takeIf { it.isNotBlank() } ?: return EngineResult.Success(default)
            val value = raw.toLongOrNull()?.takeIf { it in 1L..120_000L }
                ?: return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "WebView RPC timeout must be an integer from 1 to 120000 milliseconds",
                )
            return EngineResult.Success(value)
        }

        if (functionName == "ajaxAwait") {
            val url = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WebView RPC URL is missing")
            val resolved = when (val parsed = LegadoUrlResolver.resolve(source.baseUrl, url)) {
                is EngineResult.Failure -> return parsed
                is EngineResult.Success -> parsed.value
            }
            if (resolved.webView || resolved.js != null || resolved.bodyJs != null) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "ajaxAwait URL scripts and nested WebView options require the active AnalyzeRule context",
                )
            }
            val request = when (val created = SourceRequestFactory.create(source, resolved)) {
                is EngineResult.Failure -> return created
                is EngineResult.Success -> created.value
            }
            val explicitTimeout = when (val parsed = timeout(1, request.timeoutMillis ?: 15_000L)) {
                is EngineResult.Failure -> return parsed
                is EngineResult.Success -> parsed.value
            }
            return EngineResult.Success(
                request.copy(
                    timeoutMillis = explicitTimeout,
                    automaticLoginHeaders = template.automaticLoginHeaders,
                ),
            )
        }

        // connectAwait delegates to AnalyzeUrl, so URL method/body/headers/charset/
        // redirect/retry options must be parsed before transport request creation.
        if (functionName == "connectAwait") {
            val url = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WebView RPC URL is missing")
            val resolved = when (val parsed = LegadoUrlResolver.resolve(source.baseUrl, url)) {
                is EngineResult.Failure -> return parsed
                is EngineResult.Success -> parsed.value
            }
            if (resolved.webView || resolved.js != null || resolved.bodyJs != null) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "connectAwait URL scripts and nested WebView options require the active AnalyzeRule context",
                )
            }
            val explicitHeaders = if (arg(1).isNullOrBlank()) null else when (val parsed = parseHeaders(arg(1))) {
                is EngineResult.Failure -> return parsed
                is EngineResult.Success -> parsed.value
            }
            // Upstream AnalyzeUrl headerMapF replaces source headers when explicitly
            // supplied; URL-option headers are then merged over that explicit map.
            val requestSource = explicitHeaders?.let {
                source.copy(header = com.google.gson.Gson().toJson(it))
            } ?: source
            val request = when (val created = SourceRequestFactory.create(requestSource, resolved)) {
                is EngineResult.Failure -> return created
                is EngineResult.Success -> created.value
            }
            val explicitTimeout = when (val parsed = timeout(2, request.timeoutMillis ?: 9_000L)) {
                is EngineResult.Failure -> return parsed
                is EngineResult.Success -> parsed.value
            }
            return EngineResult.Success(
                request.copy(
                    timeoutMillis = explicitTimeout,
                    automaticLoginHeaders = template.automaticLoginHeaders,
                ),
            )
        }

        val url = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WebView RPC URL is missing")
            val resolved = when (val parsed = LegadoUrlResolver.resolve(source.baseUrl, url)) {
                is EngineResult.Failure -> return parsed
                is EngineResult.Success -> parsed.value
            }
            if (resolved.webView || resolved.js != null || resolved.bodyJs != null) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "ajaxAwait URL scripts and nested WebView options require the active AnalyzeRule context",
                )
            }
            val request = when (val created = SourceRequestFactory.create(source, resolved)) {
                is EngineResult.Failure -> return created
                is EngineResult.Success -> created.value
            }
            val explicitTimeout = when (val parsed = timeout(1, request.timeoutMillis ?: 15_000L)) {
                is EngineResult.Failure -> return parsed
                is EngineResult.Success -> parsed.value
            }
            return EngineResult.Success(
                request.copy(
                    timeoutMillis = explicitTimeout,
                    automaticLoginHeaders = template.automaticLoginHeaders,
                ),
            )
        }

        val url = arg(0)?.takeIf { it.isNotBlank() }
            ?: return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "WebView RPC URL is missing")
        val method: String
        val body: String?
        val headerIndex: Int
        val timeoutIndex: Int
        val defaultTimeout: Long
        when (functionName) {
            "connectAwait" -> {
                method = "GET"; body = null; headerIndex = 1; timeoutIndex = 2
                defaultTimeout = 9_000L
            }
            "getAwait" -> {
                method = "GET"; body = null; headerIndex = 1; timeoutIndex = 2
                defaultTimeout = 30_000L
            }
            "headAwait" -> {
                method = "HEAD"; body = null; headerIndex = 1; timeoutIndex = 2
                defaultTimeout = 30_000L
            }
            "postAwait" -> {
                method = "POST"
                body = arg(1) ?: return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE, "WebView RPC POST body is missing",
                )
                headerIndex = 2; timeoutIndex = 3
                defaultTimeout = 30_000L
            }
            else -> return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "WebView JavaScript RPC '$functionName' is not implemented in this host",
            )
        }
        val headers = when (val parsed = parseHeaders(arg(headerIndex))) {
            is EngineResult.Failure -> return parsed
            is EngineResult.Success -> parsed.value
        }
        val resolvedUrl = runCatching { WebUrlResolver.resolve(source.baseUrl, url) }.getOrElse {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "WebView RPC URL is invalid",
                it,
            )
        }
        val timeoutMillis = when (val parsed = timeout(timeoutIndex, defaultTimeout)) {
            is EngineResult.Failure -> return parsed
            is EngineResult.Success -> parsed.value
        }
        // Pinned Jsoup get/head/post helpers use only their explicit header map
        // (and the source CookieJar), not the BookSource default header map.
        val requestSource = source.copy(header = com.google.gson.Gson().toJson(headers))
        val request = when (val created = SourceRequestFactory.create(
            source = requestSource,
            url = resolvedUrl,
            method = method,
            body = body,
        )) {
            is EngineResult.Failure -> return created
            is EngineResult.Success -> created.value
        }
        return EngineResult.Success(
            request.copy(
                timeoutMillis = timeoutMillis,
                followRedirects = if (functionName == "connectAwait") null else false,
                retryCount = 0,
                automaticLoginHeaders = template.automaticLoginHeaders,
            ),
        )
    }

    private fun parseHeaders(raw: String?): EngineResult<Map<String, String>> {
        if (raw.isNullOrBlank()) return EngineResult.Success(emptyMap())
        return runCatching {
            val json = JsonParser.parseString(raw)
            require(json.isJsonObject)
            buildMap {
                json.asJsonObject.entrySet().forEach { (name, value) ->
                    require(value.isJsonPrimitive && value.asJsonPrimitive.isString)
                    put(name, value.asString)
                }
            }
        }.fold(
            onSuccess = { EngineResult.Success(it) },
            onFailure = {
                EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "WebView RPC headers must be a JSON object of strings",
                    it,
                )
            },
        )
    }
}
