package app.badcat.client.runtime

import com.google.gson.Gson

/**
 * Mirrors BackstageWebView's rule-mode alias injection boundary.
 *
 * The pinned host exposes randomized JavaScript interface names and injects
 * local aliases immediately before evaluating the rule script. This host uses
 * stable interface names, but keeps aliases lexical and request-scoped so they
 * do not leak into ordinary page navigation or collide across retries.
 */
internal object SourceWebViewScriptInjection {
    private val gson = Gson()

    fun wrap(script: String, ruleMode: Boolean): String {
        if (!ruleMode) return script
        val encodedScript = gson.toJson(script)
        return """
            (function () {
                const cache = window.cache;
                const source = window.source;
                const java = window.java;
                return eval($encodedScript);
            })()
        """.trimIndent()
    }
}
