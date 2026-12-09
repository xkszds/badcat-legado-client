package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestFactory

/**
 * One bounded java.ajax request path shared by both Android composition roots.
 *
 * URL option parsing and request construction stay in the platform-neutral
 * Legado contract module; the supplied client determines whether durable
 * login-session/cookie behavior is applied by the host.
 */
class LegadoJavaAjaxRequestAdapter(
    private val client: SourceRequestClient,
) {
    suspend fun execute(
        source: BookSource,
        baseUrl: String,
        urlAndOptions: String,
    ): String {
        val resolved = when (val parsed = LegadoUrlResolver.resolve(baseUrl, urlAndOptions)) {
            is EngineResult.Failure -> throw RhinoHostFailure(parsed.code, parsed.message, parsed.cause)
            is EngineResult.Success -> parsed.value
        }
        // The shared URI resolver can parse these fields, but this synchronous
        // java.ajax adapter has no approved nested-Rhino evaluator yet. Never
        // silently drop script options and send a different request than the rule
        // author specified. Production support remains gated by PoC-3.
        if (resolved.js != null) {
            throw RhinoHostFailure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "java.ajax URL option js requires the approved nested Rhino evaluator",
            )
        }
        if (resolved.bodyJs != null) {
            throw RhinoHostFailure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "java.ajax URL option bodyJs requires the approved nested Rhino evaluator",
            )
        }
        val request = when (val created = SourceRequestFactory.create(source, resolved)) {
            is EngineResult.Failure -> throw RhinoHostFailure(created.code, created.message, created.cause)
            is EngineResult.Success -> created.value
        }
        val response = when (val result = client.execute(request)) {
            is EngineResult.Failure -> throw RhinoHostFailure(result.code, result.message, result.cause)
            is EngineResult.Success -> result.value
        }
        if (response.statusCode !in 200..299) {
            throw RhinoHostFailure(EngineErrorCode.NETWORK, "java.ajax returned HTTP ${response.statusCode}")
        }
        if (response.body.length > MAX_RESPONSE_CHARS) {
            throw RhinoHostFailure(EngineErrorCode.UNSUPPORTED_RULE, "java.ajax response exceeds the size limit")
        }
        return response.body
    }

    companion object {
        const val MAX_RESPONSE_CHARS = 8 * 1024 * 1024
    }
}
