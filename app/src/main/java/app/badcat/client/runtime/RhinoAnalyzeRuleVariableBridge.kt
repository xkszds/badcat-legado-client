package app.badcat.client.runtime

import app.badcat.engine.LegadoPutRule
import app.badcat.engine.SourceAnalyzeRuleContext

/**
 * Request-scoped adapter for the variable semantics exposed by upstream AnalyzeRule.
 *
 * The durable backing store remains source-isolated, but keys are partitioned by
 * book and chapter identity. Reads follow chapter -> book -> source precedence;
 * writes target the active chapter, then book, then source.
 */
internal class RhinoAnalyzeRuleVariableBridge(
    private val sourceId: String,
    private val store: SourceScriptKeyValueStore,
    private val context: SourceAnalyzeRuleContext,
) {
    fun put(key: String, value: String): String {
        validate(key, value)
        context.localVariables[key] = value
        val storageKey = LegadoPutRule.variableStorageKey(
            context.bookUrl,
            context.chapterUrl,
            key,
        ) ?: key
        store.put(sourceId, storageKey, value)
        return value
    }

    fun get(key: String): String {
        validateKey(key)
        context.localVariables[key]?.let { return it }
        when (key) {
            "bookName" -> context.book["name"]?.takeIf(String::isNotEmpty)?.let { return it }
            "title" -> (context.title ?: context.chapter["title"])
                ?.takeIf(String::isNotEmpty)?.let { return it }
        }
        return getChapterVariable(context.chapterUrl.orEmpty(), key).takeIf(String::isNotEmpty)
            ?: getBookVariable(key).takeIf(String::isNotEmpty)
            ?: store.get(sourceId, key).orEmpty()
    }

    fun putBookVariable(key: String, value: String): String {
        validate(key, value)
        val bookUrl = requireNotNull(context.bookUrl?.takeIf(String::isNotBlank)) {
            "Book variable scope is unavailable"
        }
        val storageKey = requireNotNull(LegadoPutRule.variableStorageKey(bookUrl, null, key))
        store.put(sourceId, storageKey, value)
        return value
    }

    fun getBookVariable(key: String): String {
        validateKey(key)
        val storageKey = LegadoPutRule.variableStorageKey(context.bookUrl, null, key) ?: return ""
        return store.get(sourceId, storageKey).orEmpty()
    }

    fun putChapterVariable(chapterUrl: String, key: String, value: String): String {
        validate(key, value)
        require(isKnownChapter(chapterUrl)) { "Chapter variable scope is unavailable" }
        val storageKey = requireNotNull(
            LegadoPutRule.variableStorageKey(context.bookUrl, chapterUrl, key),
        )
        store.put(sourceId, storageKey, value)
        return value
    }

    fun getChapterVariable(chapterUrl: String, key: String): String {
        validateKey(key)
        if (!isKnownChapter(chapterUrl)) return ""
        val storageKey = LegadoPutRule.variableStorageKey(context.bookUrl, chapterUrl, key) ?: return ""
        return store.get(sourceId, storageKey).orEmpty()
    }

    private fun isKnownChapter(url: String): Boolean =
        url.isNotBlank() && (
            url == context.chapterUrl ||
                context.chapters.any { it["url"] == url }
            )

    private fun validate(key: String, value: String) {
        validateKey(key)
        require(value.length <= MAX_VALUE_CHARS) { "AnalyzeRule variable value exceeds the size limit" }
    }

    private fun validateKey(key: String) {
        require(key.isNotBlank() && key.length <= MAX_KEY_CHARS) {
            "AnalyzeRule variable key is blank or too long"
        }
    }

    private companion object {
        const val MAX_KEY_CHARS = 256
        const val MAX_VALUE_CHARS = 16 * 1024
    }
}
