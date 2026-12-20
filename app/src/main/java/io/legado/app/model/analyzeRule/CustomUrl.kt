package io.legado.app.model.analyzeRule

import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject

/** Pinned Legado URL wrapper for non-request metadata attributes. */
@Suppress("unused")
class CustomUrl(url: String) {
    private val mUrl: String
    private val attribute = hashMapOf<String, Any>()

    init {
        val separator = Regex("\\s*,\\s*(?=\\{)").find(url)
        mUrl = if (separator != null) {
            val rawAttributes = url.substring(separator.range.last + 1)
            GSON.fromJsonObject<Map<String, Any>>(rawAttributes).getOrNull()?.let(attribute::putAll)
            url.take(separator.range.first)
        } else url
    }

    fun putAttribute(key: String, value: Any?): CustomUrl = apply {
        if (value == null) attribute.remove(key) else attribute[key] = value
    }

    fun getUrl(): String = mUrl
    fun getAttr(): Map<String, Any> = attribute

    override fun toString(): String =
        if (attribute.isEmpty()) mUrl else mUrl + "," + GSON.toJson(attribute)
}
