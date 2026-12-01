package app.badcat.engine

/**
 * Prevents a source with JavaScript libraries or mainJs from being interpreted
 * as declarative rules when no script runtime is available. Services initialize
 * the source scope before executing any stage's rules.
 */
object MainJsSourceGuard {
    fun failure(
        source: BookSource,
        stage: String,
        scriptRuntimeAvailable: Boolean = false,
    ): EngineResult.Failure? {
        if ((source.mainJs.isNullOrBlank() && source.jsLib.isNullOrBlank()) || scriptRuntimeAvailable) return null
        return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Book source '${source.id}' uses jsLib/mainJs, but no bounded JavaScript runtime is configured for $stage",
        )
    }
}
