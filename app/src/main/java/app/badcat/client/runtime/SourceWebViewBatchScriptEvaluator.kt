package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoEmbeddedScriptEvaluator
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceScriptRuntime

/**
 * Runs URL-option and body transforms inside the current source's bounded Rhino scope.
 * The active AnalyzeRule context is retained; no Android, filesystem or unrestricted
 * network objects are added to the URL-script evaluator.
 */
internal class SourceWebViewBatchScriptEvaluator(
    private val source: BookSource,
    private val runtime: SourceScriptRuntime,
    private val activeContext: SourceAnalyzeRuleContext,
) : LegadoEmbeddedScriptEvaluator {

    override suspend fun evaluate(script: String, key: String, page: Int): EngineResult<Any?> =
        runtime.evaluateAnalyzeRule(
            source = source,
            script = script,
            bindings = bindings(key, page),
            context = activeContext.copy(key = key, page = page),
        ).asAnyResult()

    override suspend fun evaluateWithResult(
        script: String,
        key: String,
        page: Int,
        result: String,
    ): EngineResult<Any?> = runtime.evaluateAnalyzeRuleWithResult(
        source = source,
        script = script,
        bindings = bindings(key, page) + ("result" to result),
        context = activeContext.copy(key = key, page = page),
        result = result,
    ).asAnyResult()

    override suspend fun getString(key: String): EngineResult<String?> =
        runtime.getString(source, key)

    override suspend fun putString(key: String, value: String): EngineResult<Unit> =
        runtime.putString(source, key, value)

    private fun bindings(key: String, page: Int): Map<String, String> = buildMap {
        put("key", key)
        put("page", page.toString())
        put("baseUrl", source.baseUrl)
        put("sourceUrl", source.baseUrl)
        put("sourceId", source.id)
        put("sourceName", source.name)
        activeContext.title?.let { put("title", it) }
        activeContext.nextChapterUrl?.let { put("nextChapterUrl", it) }
        put("fromBookInfo", activeContext.fromBookInfo.toString())
    }

    private fun EngineResult<String>.asAnyResult(): EngineResult<Any?> = when (this) {
        is EngineResult.Success -> EngineResult.Success(value)
        is EngineResult.Failure -> this
    }
}
