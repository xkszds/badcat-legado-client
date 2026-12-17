package io.legado.app.model.analyzeRule

import java.util.regex.Pattern

/**
 * Shared pinned AnalyzeUrl option-suffix delimiter. AnalyzeUrl will expose this
 * same Pattern as its public companion member when the full request runtime lands.
 */
object LegadoUrlOptionPattern {
    @JvmField
    val paramPattern: Pattern = Pattern.compile("\\s*,\\s*(?=\\{)")
}
