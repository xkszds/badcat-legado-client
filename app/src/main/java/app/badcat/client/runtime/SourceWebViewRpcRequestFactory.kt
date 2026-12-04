package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceRequestFactory
import app.badcat.engine.WebUrlResolver
import com.google.gson.Gson
import com.google.gson.JsonParser

/**
 * Builds WebJsExtensions network requests on the foreground process.
 *
 * ajaxAwait/connectAwait use AnalyzeUrl URL-option parsing and its zero-retry
 * default. Jsoup-style get/head/post use only their explicit header map, do not
 * follow redirects, and do not inherit source automatic-login headers.
 */
internal object SourceWebViewRpcRequestFactory {
    fun create(
        source: BookSource,
        template: SourceHttpRequest,
        functionName: String,
        params: List<String?>,
    ): EngineResult<SourceHttpRequest> {
        fun arg(index: Int): String? = params.getOrNull(index)

        fun timeout(index: Int, default: Long, parseAsInt: Boolean = false): EngineResult<Long> {
            val raw = arg(index)?.takeIf { it.isNotBlank() } ?: return EngineResult.Success(default)
            // Pinned WebJsExtensions converts timeout arguments with toLongOrNull()/toIntOrNull();
            // malformed text therefore falls back to the helper default.
            val parsed = (if (parseAsInt) raw.toIntOrNull()?.toLong() else raw.toLongOrNull())
                ?: return EngineResult.Success(default)
            val value = parsed.takeIf { it in 1L..120_000L }
                ?: return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "WebView RPC timeout must be from 1 to 120000 milliseconds",
                )
            return EngineResult.Success(value)
        }

        if (functionName == "ajaxAwait" || functionName == "ajaxAllAwait" || functionName == "connectAwait") {
            val url = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "WebView RPC URL is missing",
                )
            // Both methods use AnalyzeUrl; its retry default is zero, unlike the
            // broader source HTTP resolver default used by ordinary source stages.
            val resolved = when (
                val parsed = LegadoUrlResolver.resolve(
                    source.baseUrl,
                    url,
                    defaultRetryCount = 0,
                )
            ) {
                is EngineResult.Failure -> return parsed
                is EngineResult.Success -> parsed.value
            }
            if (resolved.webView || resolved.js != null || resolved.bodyJs != null) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "$functionName URL scripts and nested WebView options require the active AnalyzeRule context",
                )
            }

            val explicitHeaders = if (functionName == "connectAwait" && !arg(1).isNullOrBlank()) {
                when (val parsed = parseHeaders(arg(1))) {
                    is EngineResult.Failure -> return parsed
                    is EngineResult.Success -> parsed.value
                }
            } else {
                null
            }
            // AnalyzeUrl headerMapF replaces the source header map when supplied;
            // URL-option headers are then merged over that map by SourceRequestFactory.
            val requestSource = explicitHeaders?.let {
                source.copy(header = Gson().toJson(it))
            } ?: source
            val request = when (val created = SourceRequestFactory.create(requestSource, resolved)) {
                is EngineResult.Failure -> return created
                is EngineResult.Success -> created.value
            }
            val effectiveTimeout = if (functionName == "ajaxAllAwait") {
                // Pinned JsExtensions.ajaxAll constructs AnalyzeUrl without an explicit
                // callTimeout; preserve only URL-option timeout settings from the request.
                request.timeoutMillis
            } else {
                val timeoutIndex = if (functionName == "ajaxAwait") 1 else 2
                val defaultTimeout = 9_000L
                when (
                    val parsed = timeout(
                        timeoutIndex,
                        request.timeoutMillis ?: defaultTimeout,
                        parseAsInt = functionName == "connectAwait",
                    )
                ) {
                    is EngineResult.Failure -> return parsed
                    is EngineResult.Success -> parsed.value
                }
            }
            val automaticLoginHeaders = if (explicitHeaders != null) {
                emptyMap()
            } else {
                template.automaticLoginHeaders
            }
            return EngineResult.Success(
                request.copy(
                    timeoutMillis = effectiveTimeout,
                    automaticLoginHeaders = automaticLoginHeaders,
                ),
            )
        }

        val url = arg(0)?.takeIf { it.isNotBlank() }
            ?: return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "WebView RPC URL is missing",
            )
        val method: String
        val body: String?
        val headerIndex: Int
        val timeoutIndex: Int
        val defaultTimeout: Long
        when (functionName) {
            "getAwait" -> {
                method = "GET"
                body = null
                headerIndex = 1
                timeoutIndex = 2
                defaultTimeout = 9_000L
            }
            "headAwait" -> {
                method = "HEAD"
                body = null
                headerIndex = 1
                timeoutIndex = 2
                defaultTimeout = 9_000L
            }
            "postAwait" -> {
                method = "POST"
                body = arg(1) ?: return EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "WebView RPC POST body is missing",
                )
                headerIndex = 2
                timeoutIndex = 3
                defaultTimeout = 9_000L
            }
            else -> return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "WebView JavaScript RPC '$functionName' is not implemented in this host",
            )
        }
        val rawHeaders = arg(headerIndex) ?: return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE,
            "WebView Jsoup helper header argument is missing",
        )
        // Upstream falls back to an empty map when its JSON header decoder fails.
        val headers = parseJsoupHeaders(rawHeaders)
        val resolvedUrl = runCatching {
            WebUrlResolver.resolve(source.baseUrl, url)
        }.getOrElse {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "WebView RPC URL is invalid",
                it,
            )
        }
        val timeoutMillis = when (val parsed = timeout(timeoutIndex, defaultTimeout, parseAsInt = true)) {
            is EngineResult.Failure -> return parsed
            is EngineResult.Success -> parsed.value
        }
        // Jsoup get/head/post helpers use only their explicit header map (plus
        // CookieJar behavior), not BookSource defaults or AnalyzeUrl login headers.
        val requestSource = source.copy(header = Gson().toJson(headers))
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
                followRedirects = false,
                retryCount = 0,
                automaticLoginHeaders = emptyMap(),
            ),
        )
    }

    private fun parseJsoupHeaders(raw: String): Map<String, String> =
        when (val parsed = parseHeaders(raw)) {
            is EngineResult.Success -> parsed.value
            is EngineResult.Failure -> emptyMap()
        }

    private fun parseHeaders(raw: String?): EngineResult<Map<String, String>> {
        if (raw.isNullOrBlank()) return EngineResult.Success(emptyMap())
        return runCatching {
            val json = JsonParser.parseString(raw)
            require(json.isJsonObject)
            buildMap {
                json.asJsonObject.entrySet().forEach { (name, value) ->
                    require(value.isJsonPrimitive && !value.isJsonNull)
                    // Gson Map<String, String> coerces JSON number/boolean primitives to strings.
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
