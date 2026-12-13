package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoEmbeddedScriptEvaluator
import app.badcat.engine.SourceScriptRuntime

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
