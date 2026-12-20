package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestFactory

/** Parsed request plan; script stages stay outside suspend HTTP transport. */
internal data class PreparedLegadoJavaAjaxRequest(
    val request: SourceHttpRequest,
    val bodyJs: String?,
)

/**
 * Shared bounded java.ajax path. prepare/complete are synchronous so a Rhino
 * host can run them on its owning thread; only executeTransport is suspendable.
 */
class LegadoJavaAjaxRequestAdapter(
    private val client: SourceRequestClient,
) {
    internal fun prepare(
        source: BookSource,
        baseUrl: String,
        urlAndOptions: String,
        evaluateUrlJs: ((script: String, result: String) -> String?)? = null,
        evaluateBodyJs: ((script: String, result: String) -> String)? = null,
    ): PreparedLegadoJavaAjaxRequest {
        var resolved = when (val parsed = LegadoUrlResolver.resolve(baseUrl, urlAndOptions)) {
            is EngineResult.Failure -> throw RhinoHostFailure(parsed.code, parsed.message, parsed.cause)
            is EngineResult.Success -> parsed.value
        }
        if (resolved.bodyJs != null && evaluateBodyJs == null) {
            throw unsupportedScriptOption("bodyJs")
        }
        val urlJs = resolved.js
        if (urlJs != null) {
            val evaluator = evaluateUrlJs ?: throw unsupportedScriptOption("js")
            // Pinned AnalyzeUrl replaces the URL only when evalJS returns non-null.
            // It does not trim or reject blank results here; URL construction owns
            // any subsequent invalid-URL failure.
            val transformed = evaluator(urlJs, resolved.url)
            if (transformed != null) {
                resolved = resolved.copy(url = transformed, urlForScript = transformed)
            }
        }
        val request = when (val created = SourceRequestFactory.create(source, resolved)) {
            is EngineResult.Failure -> throw RhinoHostFailure(created.code, created.message, created.cause)
            is EngineResult.Success -> created.value
        }
        return PreparedLegadoJavaAjaxRequest(request, resolved.bodyJs)
    }

    internal suspend fun executeTransport(prepared: PreparedLegadoJavaAjaxRequest): SourceHttpResponse {
        val response = when (val result = client.execute(prepared.request)) {
            is EngineResult.Failure -> throw RhinoHostFailure(result.code, result.message, result.cause)
            is EngineResult.Success -> result.value
        }
        if (response.statusCode !in 200..299) {
            throw RhinoHostFailure(EngineErrorCode.NETWORK, "java.ajax returned HTTP ${response.statusCode}")
        }
        if (response.body.length > MAX_RESPONSE_CHARS) {
            throw RhinoHostFailure(EngineErrorCode.UNSUPPORTED_RULE, "java.ajax response exceeds the size limit")
        }
        return response
    }

    internal fun complete(
        prepared: PreparedLegadoJavaAjaxRequest,
        response: SourceHttpResponse,
        evaluateBodyJs: ((script: String, result: String) -> String)? = null,
    ): String {
        val script = prepared.bodyJs ?: return response.body
        val evaluator = evaluateBodyJs ?: throw unsupportedScriptOption("bodyJs")
        return evaluator(script, response.body)
    }

    suspend fun execute(source: BookSource, baseUrl: String, urlAndOptions: String): String {
        val prepared = prepare(source, baseUrl, urlAndOptions)
        val response = executeTransport(prepared)
        return complete(prepared, response)
    }

    private fun unsupportedScriptOption(name: String) = RhinoHostFailure(
        EngineErrorCode.UNSUPPORTED_RULE,
        "java.ajax URL option $name requires the approved nested Rhino evaluator",
    )

    companion object {
        const val MAX_RESPONSE_CHARS = 8 * 1024 * 1024
    }
}
