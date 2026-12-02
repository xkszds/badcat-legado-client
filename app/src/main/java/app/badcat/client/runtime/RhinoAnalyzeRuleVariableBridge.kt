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

    /** BookChapter.primaryStr(): bookUrl + chapter url (not URL resolution). */
    fun chapterPrimaryString(chapterUrl: String): String =
        context.bookUrl.orEmpty() + chapterUrl

    /**
     * Mirrors the pinned BookChapter.getAbsoluteURL() URL/options split.
     * Resolution is delegated to the shared credential-free HTTP(S) resolver.
     */
    fun chapterAbsoluteUrl(
        chapterUrl: String,
        title: String,
        baseUrl: String,
        isVolume: Boolean,
    ): String {
        if (isVolume && chapterUrl.startsWith(title)) return baseUrl
        val separator = Regex("\\s*,\\s*(?=\\{)").find(chapterUrl)
        val urlBeforeOptions = separator?.let { chapterUrl.substring(0, it.range.first) } ?: chapterUrl
        val absolute = app.badcat.engine.WebUrlResolver.resolve(baseUrl, urlBeforeOptions)
        // Upstream AnalyzeUrl removes whitespace around the delimiter and
        // re-emits one comma before the untouched JSON options payload.
        val optionsSuffix = separator?.let { "," + chapterUrl.substring(it.range.last + 1) }.orEmpty()
        return absolute + optionsSuffix
    }

    /** Mirrors upstream MD5Utils.md5Encode16(title), then BookChapter filename formatting. */
    fun chapterFileName(index: Int, title: String, suffix: String = "nb"): String {
        require(suffix.matches(Regex("[A-Za-z0-9]{1,10}"))) { "Invalid chapter filename suffix" }
        val digest = java.security.MessageDigest.getInstance("MD5")
            .digest(title.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .substring(8, 24)
        return "%05d-%s.%s".format(java.util.Locale.US, index, digest, suffix)
    }

    fun chapterFontName(index: Int, title: String): String =
        chapterFileName(index, title, "ttf")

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
        val scopedChapterUrl = normalizeChapterUrl(chapterUrl)
        require(isKnownChapter(scopedChapterUrl)) { "Chapter variable scope is unavailable" }
        val storageKey = requireNotNull(
            LegadoPutRule.variableStorageKey(context.bookUrl, scopedChapterUrl, key),
        )
        store.put(sourceId, storageKey, value)
        return value
    }

    fun getChapterVariable(chapterUrl: String, key: String): String {
        validateKey(key)
        val scopedChapterUrl = normalizeChapterUrl(chapterUrl)
        if (!isKnownChapter(scopedChapterUrl)) return ""
        val storageKey = LegadoPutRule.variableStorageKey(context.bookUrl, scopedChapterUrl, key) ?: return ""
        return store.get(sourceId, storageKey).orEmpty()
    }

    /** AnalyzeUrl suffixes belong to request options, not chapter identity. */
    private fun normalizeChapterUrl(url: String): String {
        val separator = Regex("\\s*,\\s*(?=\\{)").find(url) ?: return url
        return url.substring(0, separator.range.first)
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
