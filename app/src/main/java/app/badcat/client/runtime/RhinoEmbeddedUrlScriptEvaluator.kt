package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoEmbeddedScriptEvaluator
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.SourceRequestFactory

/**
 * Narrow bridge from URL interpolation to the bounded source-script runtime.
 * Exposes only the nullable search key, nullable numeric page, current result (when the
 * upstream call supplies one), and resolved base URL; no Java, network, cookie,
 * cache or WebView host objects are supplied by this adapter.
 */
class RhinoEmbeddedUrlScriptEvaluator(
    private val source: BookSource,
    private val runtime: SourceScriptRuntime = RhinoSourceScriptRuntime(),
) : LegadoEmbeddedScriptEvaluator {
    override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
        when (val evaluated = runtime.evaluateAnalyzeUrl(
            source = source,
            script = script,
            key = key,
            page = page,
            result = null,
            baseUrl = source.baseUrl,
        )) {
            is EngineResult.Success -> EngineResult.Success(evaluated.value)
            is EngineResult.Failure -> evaluated
        }

    override suspend fun evaluateSourceHeaders(source: BookSource): EngineResult<Map<String, String>> {
        val script = SourceRequestFactory.extractSourceHeaderScript(source.header)
            ?: return EngineResult.Success(SourceRequestFactory.parseSourceHeaders(source.header))
        return when (val evaluated = runtime.evaluateSourceHeaderScript(source, script)) {
            is EngineResult.Failure -> if (evaluated.code == app.badcat.engine.EngineErrorCode.CANCELLED) {
                evaluated
            } else {
                // Pinned BaseSource.getHeaderMap() logs non-cancellation errors and continues
                // with default headers rather than failing the request.
                EngineResult.Success(emptyMap())
            }
            is EngineResult.Success -> EngineResult.Success(
                SourceRequestFactory.parseSourceHeaders(evaluated.value),
            )
        }
    }

    override suspend fun getString(key: String): EngineResult<String?> =
        runtime.getString(source, key)

    override suspend fun putString(key: String, value: String): EngineResult<Unit> =
        runtime.putString(source, key, value)

    override suspend fun evaluateWithResult(
        script: String,
        key: String?,
        page: Int?,
        result: String,
    ): EngineResult<Any?> = evaluateWithContext(script, key, page, result, source.baseUrl)

    override suspend fun evaluateWithContext(
        script: String,
        key: String?,
        page: Int?,
        result: String,
        baseUrl: String,
    ): EngineResult<Any?> = when (val evaluated = runtime.evaluateAnalyzeUrl(
        source = source,
        script = script,
        key = key,
        page = page,
        result = result,
        baseUrl = baseUrl,
    )) {
        is EngineResult.Success -> EngineResult.Success(evaluated.value)
        is EngineResult.Failure -> evaluated
    }
}
