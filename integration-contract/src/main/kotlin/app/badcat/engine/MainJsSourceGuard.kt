package app.badcat.engine

/**
 * Prevents a mainJs source from being interpreted as declarative rules.
 *
 * A generic per-field Rhino runtime is not the upstream pure-JS source
 * executor: it does not provide JsSourceEngine's function dispatch,
 * bindings, result normalization, or batch lifecycle. Keep these sources
 * unsupported until that complete execution path is wired into the services.
 */
object MainJsSourceGuard {
    fun failure(
        source: BookSource,
        stage: String,
    ): EngineResult.Failure? {
        if (source.mainJs.isNullOrBlank()) return null
        return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Book source '${source.id}' uses mainJs, but pure JavaScript source execution is not implemented for $stage",
        )
    }
}
