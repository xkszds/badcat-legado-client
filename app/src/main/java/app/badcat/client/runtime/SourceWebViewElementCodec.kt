package app.badcat.client.runtime

import com.google.gson.Gson
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import java.util.Date
import org.jsoup.Jsoup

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
        cssNodeHandle: ((Any) -> String)? = null,
    ): String {
        val result = gson.toJson(toWire(value, 0, baseUrl, xpathNodeHandle, cssNodeHandle))
        require(result.length <= MAX_JSON_CHARS) { "AnalyzeRule WebView object result exceeds the size limit" }
        return result
    }

    private fun toWire(
        value: Any?,
        depth: Int,
        baseUrl: String,
        xpathNodeHandle: ((LegadoXPathNodeValue) -> String)?,
        cssNodeHandle: ((Any) -> String)?,
    ): Any? {
        require(depth <= MAX_DEPTH) { "AnalyzeRule WebView object nesting exceeds the limit" }
        return when (value) {
            null -> null
            is String -> bounded(value)
            is Number, is Boolean -> value
            is Date -> mapOf("__badcatType" to "date", "epochMillis" to value.time)
            is LegadoSourceElement -> cssElement(value, baseUrl, cssNodeHandle?.invoke(value))
            is LegadoSourceElementList -> cssCollection(
                value.toList(), baseUrl, cssNodeHandle?.invoke(value), cssNodeHandle,
            )
            is LegadoXPathNodeValue -> mapOf(
                "__badcatType" to "xpathNode",
                "nodeToken" to xpathNodeHandle?.invoke(value),
                "isElement" to value.isElement(),
                "isText" to value.isText(),
                "isString" to value.isString(),
                "isNumber" to value.isNumber(),
                "numberValue" to value.asDouble(),
                "numberKind" to if (value.isNumber()) value.numberWireKind() else null,
                "numberExact" to if (value.isNumber()) bounded(value.numberWireValue()) else null,
                "isBoolean" to value.isBoolean(),
                "booleanValue" to value.asBoolean(),
                "isDate" to value.isDate(),
                "dateMillis" to value.asDate()?.time,
                "text" to bounded(if (value.isText()) xpathTextValue(value) else value.asString()),
                "nodeHtml" to value.nodeHtml()?.let(::bounded),
                "html" to if (value.isElement()) bounded(value.html()) else ""
            )
            is Map<*, *> -> {
                require(value.size <= MAX_ITEMS) { "AnalyzeRule object has too many properties" }
                value.entries.associate { (key, item) -> key.toString() to toWire(item, depth + 1, baseUrl, xpathNodeHandle, cssNodeHandle) }
            }
            is Iterable<*> -> {
                val items = value.toList()
                require(items.size <= MAX_ITEMS) { "AnalyzeRule collection has too many items" }
                if (items.isNotEmpty() && items.all { it is LegadoSourceElement }) {
                    val cssItems = items.filterIsInstance<LegadoSourceElement>()
                    cssCollection(
                        cssItems, baseUrl,
                        cssNodeHandle?.invoke(LegadoSourceElementList(cssItems)),
                        cssNodeHandle,
                    )
                } else items.map { toWire(it, depth + 1, baseUrl, xpathNodeHandle, cssNodeHandle) }
            }
            is Array<*> -> {
                require(value.size <= MAX_ITEMS) { "AnalyzeRule array has too many items" }
                value.map { toWire(it, depth + 1, baseUrl, xpathNodeHandle, cssNodeHandle) }
            }
            else -> bounded(value.toString())
        }
    }

    private fun cssCollection(
        items: List<LegadoSourceElement>,
        baseUrl: String,
        nodeToken: String?,
        cssNodeHandle: ((Any) -> String)?,
    ): Any {
        require(items.size <= MAX_ITEMS) { "AnalyzeRule element collection has too many items" }
        return mapOf(
            "__badcatType" to "cssCollection",
            "baseUrl" to baseUrl,
            "nodeToken" to nodeToken,
            "items" to items.map { cssElement(it, baseUrl, cssNodeHandle?.invoke(it)) },
        )
    }

    private fun cssElement(value: LegadoSourceElement, baseUrl: String, nodeToken: String?): Any {
        val selection = value.selectionSnapshot()
        require(selection.items.size <= MAX_ITEMS) { "AnalyzeRule CSS selection context has too many items" }
        require(selection.index in selection.items.indices) { "AnalyzeRule CSS selection index is invalid" }
        return mapOf(
            "__badcatType" to "cssElement",
            "nodeToken" to nodeToken,
            "html" to bounded(value.toString()),
            "baseUrl" to baseUrl,
            "parentHtml" to value.parent()?.toString(),
            "ancestorHtml" to value.parents().map { it.toString() },
            "nextHtml" to value.next()?.toString(),
            "prevHtml" to value.prev()?.toString(),
            "siblingsHtml" to value.siblings().map { it.toString() },
            "selectionItems" to selection.items.map(::bounded),
            "selectionIndex" to selection.index,
            "selectionParents" to selection.parents.map { it?.let(::bounded) },
            "selectionAncestors" to selection.ancestors.map { chain -> chain.map(::bounded) },
        )
    }

    private fun xpathTextValue(value: LegadoXPathNodeValue): String {
        val nodeHtml = value.nodeHtml() ?: return value.asString()
        val pseudoElement = Jsoup.parseBodyFragment(nodeHtml).body().children().firstOrNull()
        return pseudoElement?.wholeText() ?: value.asString()
    }

    private fun bounded(value: String): String {
        require(value.length <= MAX_TEXT_CHARS) { "AnalyzeRule WebView text value exceeds the size limit" }
        return value
    }
}
