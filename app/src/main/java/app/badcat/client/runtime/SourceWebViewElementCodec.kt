package app.badcat.client.runtime

import com.google.gson.Gson
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import java.util.Date

/** Explicit bounded wire format for typed AnalyzeRule values crossing WebView IPC. */
internal object SourceWebViewElementCodec {
    private val gson = Gson()
    private const val MAX_DEPTH = 8
    private const val MAX_ITEMS = 1_000
    private const val MAX_TEXT_CHARS = 1_000_000
    private const val MAX_JSON_CHARS = 8 * 1024 * 1024

    fun encode(
        value: Any?,
        baseUrl: String = "",
        xpathNodeHandle: ((LegadoXPathNodeValue) -> String)? = null,
    ): String {
        val result = gson.toJson(toWire(value, 0, baseUrl, xpathNodeHandle))
        require(result.length <= MAX_JSON_CHARS) { "AnalyzeRule WebView object result exceeds the size limit" }
        return result
    }

    private fun toWire(
        value: Any?,
        depth: Int,
        baseUrl: String,
        xpathNodeHandle: ((LegadoXPathNodeValue) -> String)?,
    ): Any? {
        require(depth <= MAX_DEPTH) { "AnalyzeRule WebView object nesting exceeds the limit" }
        return when (value) {
            null -> null
            is String -> bounded(value)
            is Number, is Boolean -> value
            is Date -> mapOf("__badcatType" to "date", "epochMillis" to value.time)
            is LegadoSourceElement -> cssElement(value, baseUrl)
            is LegadoSourceElementList -> cssCollection(value.toList(), baseUrl)
            is LegadoXPathNodeValue -> mapOf(
                "__badcatType" to "xpathNode",
                "nodeToken" to xpathNodeHandle?.invoke(value),
                "isElement" to value.isElement(),
                "isText" to value.isText(),
                "isString" to value.isString(),
                "isNumber" to value.isNumber(),
                "numberValue" to value.asDouble(),
                "isBoolean" to value.isBoolean(),
                "booleanValue" to value.asBoolean(),
                "isDate" to value.isDate(),
                "dateMillis" to value.asDate()?.time,
                "text" to bounded(value.asString()),
                "html" to if (value.isElement()) bounded(value.html()) else ""
            )
            is Map<*, *> -> {
                require(value.size <= MAX_ITEMS) { "AnalyzeRule object has too many properties" }
                value.entries.associate { (key, item) -> key.toString() to toWire(item, depth + 1, baseUrl, xpathNodeHandle) }
            }
            is Iterable<*> -> {
                val items = value.toList()
                require(items.size <= MAX_ITEMS) { "AnalyzeRule collection has too many items" }
                if (items.isNotEmpty() && items.all { it is LegadoSourceElement }) {
                    cssCollection(items.filterIsInstance<LegadoSourceElement>(), baseUrl)
                } else items.map { toWire(it, depth + 1, baseUrl, xpathNodeHandle) }
            }
            is Array<*> -> {
                require(value.size <= MAX_ITEMS) { "AnalyzeRule array has too many items" }
                value.map { toWire(it, depth + 1, baseUrl, xpathNodeHandle) }
            }
            else -> bounded(value.toString())
        }
    }

    private fun cssCollection(items: List<LegadoSourceElement>, baseUrl: String): Any {
        require(items.size <= MAX_ITEMS) { "AnalyzeRule element collection has too many items" }
        return mapOf("__badcatType" to "cssCollection", "baseUrl" to baseUrl, "items" to items.map { cssElement(it, baseUrl) })
    }

    private fun cssElement(value: LegadoSourceElement, baseUrl: String): Any =
        mapOf(
            "__badcatType" to "cssElement",
            "html" to bounded(value.toString()),
            "baseUrl" to baseUrl,
            "parentHtml" to value.parent()?.toString(),
            "ancestorHtml" to value.parents().map { it.toString() },
            "nextHtml" to value.next()?.toString(),
            "prevHtml" to value.prev()?.toString(),
            "siblingsHtml" to value.siblings().map { it.toString() }
        )

    private fun bounded(value: String): String {
        require(value.length <= MAX_TEXT_CHARS) { "AnalyzeRule WebView text value exceeds the size limit" }
        return value
    }
}
