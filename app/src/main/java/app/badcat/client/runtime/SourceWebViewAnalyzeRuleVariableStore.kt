package app.badcat.client.runtime

import app.badcat.engine.LegadoPutRule
import app.badcat.engine.SourceAnalyzeRuleContext

/**
 * Durable AnalyzeRule variable adapter for the isolated WebView process.
 * Reads follow chapter -> book -> source precedence; writes target the nearest
 * available chapter/book scope, then the source scope.
 */
internal class SourceWebViewAnalyzeRuleVariableStore(
    private val sourceId: String,
    private val keyValueStore: SourceScriptKeyValueStore,
    private val ruleContext: SourceAnalyzeRuleContext?,
) {
    fun get(key: String): String? {
        validateKey(key)
        when (key) {
            "bookName" -> ruleContext?.book?.get("name")?.let { return it }
            "title" -> (ruleContext?.title ?: ruleContext?.chapter?.get("title"))?.let { return it }
        }
        chapterStorageKey(key)?.let { storageKey ->
            keyValueStore.get(sourceId, storageKey)?.takeIf(String::isNotEmpty)?.let { return it }
        }
        bookStorageKey(key)?.let { storageKey ->
            keyValueStore.get(sourceId, storageKey)?.takeIf(String::isNotEmpty)?.let { return it }
        }
        return keyValueStore.get(sourceId, "analyzeRule:$key")?.takeIf(String::isNotEmpty)
    }

    fun put(key: String, value: String) {
        validateKey(key)
        require(value.length <= MAX_VALUE_CHARS) { "AnalyzeRule variable value exceeds the size limit" }
        val storageKey = chapterStorageKey(key)
            ?: bookStorageKey(key)
            ?: "analyzeRule:$key"
        keyValueStore.put(sourceId, storageKey, value)
    }

    private fun chapterStorageKey(key: String): String? {
        val context = ruleContext ?: return null
        val chapterUrl = context.chapterUrl?.takeIf(String::isNotBlank) ?: return null
        val bookIdentity = context.bookUrl?.takeIf(String::isNotBlank) ?: chapterUrl
        return LegadoPutRule.variableStorageKey(bookIdentity, chapterUrl, key)
    }

    private fun bookStorageKey(key: String): String? {
        val bookUrl = ruleContext?.bookUrl?.takeIf(String::isNotBlank) ?: return null
        return LegadoPutRule.variableStorageKey(bookUrl, null, key)
    }

    private fun validateKey(key: String) {
        require(key.isNotBlank() && key.length <= MAX_KEY_CHARS) {
            "AnalyzeRule variable key is blank or too long"
        }
    }

    private companion object {
        const val MAX_KEY_CHARS = 128
        const val MAX_VALUE_CHARS = 64 * 1024
    }
}
