package app.badcat.client.runtime

import io.legado.app.model.analyzeRule.QueryTTF
import java.security.MessageDigest
import java.util.LinkedHashMap

/**
 * Pinned JsExtensions queryTTF/replaceFont behavior without Android UI dependencies.
 * The cache is process-global and access-ordered with the same four-entry capacity
 * as upstream AppCacheManager.queryTTFMap.
 */
internal class RhinoSourceFontExtensions(
    private val fetchFontBytes: (String) -> ByteArray,
    private val decodeBase64: (String?) -> ByteArray?,
) {
    fun queryBase64TTF(data: String?): QueryTTF? = queryTTF(data, true)

    fun queryTTF(data: Any?, useCache: Boolean): QueryTTF? {
        var cacheKey: String? = null
        val bytes = when (data) {
            is String -> {
                if (useCache) {
                    cacheKey = sha256(data.toByteArray(Charsets.UTF_8))
                    cached(cacheKey!!)?.let { return it }
                }
                if (data.isAbsoluteHttpUrl()) {
                    fetchFontBytes(data)
                } else {
                    decodeBase64(data) ?: return null
                }
            }
            is ByteArray -> {
                if (useCache) {
                    cacheKey = sha256(data)
                    cached(cacheKey!!)?.let { return it }
                }
                data
            }
            else -> return null
        }
        val parsed = QueryTTF(bytes)
        cacheKey?.let { store(it, parsed) }
        return parsed
    }

    fun replaceFont(
        text: String,
        errorQueryTTF: QueryTTF?,
        correctQueryTTF: QueryTTF?,
        filter: Boolean,
    ): String {
        if (errorQueryTTF == null || correctQueryTTF == null) return text
        val result = StringBuilder(text.length)
        for (codePoint in text.codePoints().toArray()) {
            if (errorQueryTTF.isBlankUnicode(codePoint)) {
                result.append(String(Character.toChars(codePoint)))
                continue
            }
            var glyph = errorQueryTTF.getGlyfByUnicode(codePoint)
            if (errorQueryTTF.getGlyfIdByUnicode(codePoint) == 0) glyph = null
            if (filter && glyph == null) continue
            val mappedCodePoint = correctQueryTTF.getUnicodeByGlyf(glyph)
            if (mappedCodePoint != 0) {
                result.append(String(Character.toChars(mappedCodePoint)))
            } else {
                result.append(String(Character.toChars(codePoint)))
            }
        }
        return result.toString()
    }

    private fun cached(key: String): QueryTTF? = synchronized(queryTtfCache) {
        queryTtfCache[key]
    }

    private fun store(key: String, value: QueryTTF) {
        synchronized(queryTtfCache) {
            queryTtfCache[key] = value
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }

    private fun String.isAbsoluteHttpUrl(): Boolean =
        startsWith("http://", ignoreCase = true) || startsWith("https://", ignoreCase = true)

    private companion object {
        val queryTtfCache = object : LinkedHashMap<String, QueryTTF>(4, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, QueryTTF>?,
            ): Boolean = size > 4
        }
    }
}
