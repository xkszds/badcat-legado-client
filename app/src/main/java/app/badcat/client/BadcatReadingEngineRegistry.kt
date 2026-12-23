package app.badcat.client

import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import io.legado.app.data.entities.Book as LegadoBook
import io.legado.app.data.entities.BookSource as LegadoBookSource
import io.legado.app.utils.GSON

/**
 * The app installs its already-created engine here so Glide's legacy GlideUrl
 * loader can resolve sourceOrigin without constructing a second transport graph.
 */
internal object BadcatReadingEngineRegistry {
    @Volatile
    private var currentEngine: ReadingEngine? = null

    @Volatile
    private var currentTaskScriptRuntime: app.badcat.client.runtime.RhinoSourceScriptRuntime? = null

    fun installTaskScriptRuntime(runtime: app.badcat.client.runtime.RhinoSourceScriptRuntime?) {
        // A newly installed engine may use a non-Rhino SourceScriptRuntime.
        // Retire the prior engine's task runtime instead of retaining a stale instance.
        currentTaskScriptRuntime = runtime
    }

    fun taskScriptRuntime(): app.badcat.client.runtime.RhinoSourceScriptRuntime? =
        currentTaskScriptRuntime

    fun install(engine: ReadingEngine) {
        currentEngine = engine
    }

    fun current(): ReadingEngine? = currentEngine

    /** Restore process-global host references after an isolated Android host test. */
    internal fun restoreForTests(
        engine: ReadingEngine?,
        taskRuntime: app.badcat.client.runtime.RhinoSourceScriptRuntime?,
    ) {
        currentEngine = engine
        currentTaskScriptRuntime = taskRuntime
    }

    /**
     * Materialize the pinned BookSource runtime object from the catalog's untouched
     * upstream JSON. The engine DTO is used only to locate the source; it is never
     * exposed to BaseSource.evalJS or used as the manga decoder's source binding.
     */
    suspend fun installMangaContext(book: LegadoBook): EngineResult<Unit> {
        val engine = currentEngine ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "The ReadingEngine is not installed",
        )
        val sources = when (val result = engine.sources()) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val matches = sources.filter { it.id == book.origin }
        if (matches.size > 1) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "More than one source matches the manga book origin",
            )
        }
        val descriptor = matches.singleOrNull()
        if (descriptor == null) {
            MangaImageContext.install(book, null)
            return EngineResult.Success(Unit)
        }
        val rawJson = descriptor.rawJson?.takeIf(String::isNotBlank)
            ?: return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "The source catalog did not retain raw BookSource JSON",
            )
        val source = try {
            GSON.fromJson(rawJson, LegadoBookSource::class.java)
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Stored BookSource JSON could not be materialized for manga image decoding",
                error,
            )
        } ?: return EngineResult.Failure(
            EngineErrorCode.PARSE,
            "Stored BookSource JSON decoded to null",
        )
        if (source.getKey() != descriptor.id) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Materialized BookSource identity does not match the catalog source ID",
            )
        }
        MangaImageContext.install(book, source)
        return EngineResult.Success(Unit)
    }

    fun clearMangaContext(bookUrl: String? = null) {
        MangaImageContext.clear(bookUrl)
    }
}
