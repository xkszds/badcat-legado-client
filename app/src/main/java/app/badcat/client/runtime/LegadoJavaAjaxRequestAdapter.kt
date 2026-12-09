package app.badcat.client.runtime

import app.badcat.engine.BookSource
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
            is EngineResult.Failure -> throw IllegalArgumentException(parsed.message, parsed.cause)
            is EngineResult.Success -> parsed.value
        }
        val request = when (val created = SourceRequestFactory.create(source, resolved)) {
            is EngineResult.Failure -> throw IllegalArgumentException(created.message, created.cause)
            is EngineResult.Success -> created.value
        }
        val response = when (val result = client.execute(request)) {
            is EngineResult.Failure -> throw IllegalStateException(result.message, result.cause)
            is EngineResult.Success -> result.value
        }
        require(response.statusCode in 200..299) {
            "java.ajax returned HTTP ${response.statusCode}"
        }
        require(response.body.length <= MAX_RESPONSE_CHARS) {
            "java.ajax response exceeds the size limit"
        }
        return response.body
    }

    companion object {
        const val MAX_RESPONSE_CHARS = 8 * 1024 * 1024
    }
}
