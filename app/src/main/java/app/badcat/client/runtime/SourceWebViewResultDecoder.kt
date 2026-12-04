package app.badcat.client.runtime

import app.badcat.engine.LegadoRuleElementValue
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.jsoup.Jsoup
import org.seimicrawler.xpath.JXNode
import java.util.Date

/** Restores typed CSS/XPath values returned by the isolated WebView stage. */
internal object SourceWebViewResultDecoder {
    private const val MAX_DEPTH = 8
    private const val MAX_ITEMS = 1_000
    private const val MAX_TEXT_CHARS = 1_000_000
    private const val MAX_RESULT_CHARS = 2 * 1024 * 1024

    fun decode(value: String, baseUrl: String, sourceHtml: String): Any? {
        require(value.length <= MAX_RESULT_CHARS) { "AnalyzeRule WebJS result exceeds the size limit" }
        val parsed = runCatching { JsonParser.parseString(value) }.getOrNull() ?: return value
        return decodeValue(parsed, baseUrl, sourceHtml, 0)
    }

    private fun decodeValue(value: JsonElement, baseUrl: String, sourceHtml: String, depth: Int): Any? {
        require(depth <= MAX_DEPTH) { "AnalyzeRule WebJS result nesting exceeds the limit" }
        if (value.isJsonNull) return null
        if (value.isJsonPrimitive) {
            val primitive = value.asJsonPrimitive
            return when {
                primitive.isBoolean -> primitive.asBoolean
                primitive.isNumber -> primitive.asNumber
                else -> bounded(primitive.asString)
            }
        }
        if (value.isJsonArray) {
            require(value.asJsonArray.size() <= MAX_ITEMS) { "AnalyzeRule WebJS result collection exceeds the item limit" }
            return value.asJsonArray.map { decodeValue(it, baseUrl, sourceHtml, depth + 1) }
        }

        val obj = value.asJsonObject
        when (obj.get("__badcatType")?.takeUnless { it.isJsonNull }?.asString) {
            "cssElement" -> return restoreCssElement(obj, baseUrl, sourceHtml)
            "cssCollection" -> {
                val items = obj.getAsJsonArray("items")
                    ?: throw IllegalArgumentException("CSS collection descriptor has no items")
                require(items.size() <= MAX_ITEMS) { "CSS collection exceeds the item limit" }
                return LegadoSourceElementList(items.map { item ->
                    require(item.isJsonObject && item.asJsonObject.get("__badcatType")?.asString == "cssElement") {
                        "Malformed CSS collection item descriptor"
                    }
                    restoreCssElement(item.asJsonObject, baseUrl, sourceHtml)
                })
            }
            "xpathNode" -> return restoreXPathNode(obj, baseUrl)
            "date" -> return Date(obj.get("epochMillis")?.asLong
                ?: throw IllegalArgumentException("Date descriptor has no epochMillis"))
            null -> Unit
            else -> throw IllegalArgumentException("Unsupported typed WebJS result descriptor")
        }
        require(obj.size() <= MAX_ITEMS) { "AnalyzeRule WebJS result object exceeds the property limit" }
        return obj.entrySet().associate { (key, item) ->
            key to decodeValue(item, baseUrl, sourceHtml, depth + 1)
        }
    }

    private fun restoreCssElement(obj: JsonObject, baseUrl: String, sourceHtml: String): LegadoSourceElement {
        val html = bounded(obj.get("html")?.takeUnless { it.isJsonNull }?.asString
            ?: throw IllegalArgumentException("CSS element descriptor has no HTML"))
        val selection = obj.array("selectionItems")
        if (selection != null) {
            require(selection.size() in 1..MAX_ITEMS) { "CSS selection context is empty or exceeds the item limit" }
            val items = selection.map { bounded(it.asString) }
            val index = obj.get("selectionIndex")?.asInt
                ?: throw IllegalArgumentException("CSS selection descriptor has no index")
            require(index in items.indices && items[index] == html) {
                "CSS selection descriptor index does not identify its element"
            }
            val parents = obj.array("selectionParents")?.map {
                if (it.isJsonNull) null else bounded(it.asString)
            }
            val ancestors = obj.array("selectionAncestors")?.map { chain ->
                require(chain.isJsonArray) { "Malformed CSS ancestor chain" }
                chain.asJsonArray.map { bounded(it.asString) }
            }
            require(parents == null || parents.size == items.size) {
                "CSS parent context length does not match its selection"
            }
            require(ancestors == null || ancestors.size == items.size) {
                "CSS ancestor context length does not match its selection"
            }
            return LegadoSourceElement.fromSelection(
                items = items, baseUri = baseUrl, sourceHtml = sourceHtml,
                selectionParents = parents, selectionAncestors = ancestors,
            )[index]
        }

        val siblings = obj.array("siblingsHtml")?.map { bounded(it.asString) }.orEmpty()
        require(siblings.size < MAX_ITEMS) { "CSS sibling context exceeds the item limit" }
        val previous = obj.get("prevHtml")?.takeUnless { it.isJsonNull }?.asString?.let(::bounded)
        val next = obj.get("nextHtml")?.takeUnless { it.isJsonNull }?.asString?.let(::bounded)
        val ordered = siblings.toMutableList()
        val insertAt = when {
            previous != null && ordered.indexOf(previous) >= 0 -> ordered.indexOf(previous) + 1
            next != null && ordered.indexOf(next) >= 0 -> ordered.indexOf(next)
            else -> 0
        }
        ordered.add(insertAt, html)
        val parent = obj.get("parentHtml")?.takeUnless { it.isJsonNull }?.asString?.let(::bounded)
        val ancestors = obj.array("ancestorHtml")?.map { bounded(it.asString) }.orEmpty()
        return LegadoSourceElement.fromSelection(
            items = ordered, baseUri = baseUrl, parentHtml = parent,
            ancestors = ancestors, sourceHtml = sourceHtml,
        )[insertAt]
    }

    private fun restoreXPathNode(obj: JsonObject, baseUrl: String): LegadoXPathNodeValue {
        fun flag(name: String): Boolean = obj.get(name)?.takeUnless { it.isJsonNull }?.asBoolean
            ?: throw IllegalArgumentException("XPath node descriptor is missing $name")

        val isElement = flag("isElement")
        val isText = flag("isText")
        val isString = flag("isString")
        val isNumber = flag("isNumber")
        val isBoolean = flag("isBoolean")
        val isDate = flag("isDate")
        require(listOf(isElement, isText, isString, isNumber, isBoolean, isDate).count { it } == 1) {
            "XPath node descriptor must contain exactly one node kind"
        }

        val scalar: Any?
        val node = when {
            isElement || isText -> {
                val html = obj.get("nodeHtml")?.takeUnless { it.isJsonNull }?.asString
                    ?: obj.get("html")?.takeUnless { it.isJsonNull }?.asString
                    ?: throw IllegalArgumentException("XPath element descriptor has no node HTML")
                bounded(html)
                val element = Jsoup.parseBodyFragment(html, baseUrl).body().children().firstOrNull()
                    ?: throw IllegalArgumentException("XPath node HTML has no root element")
                val textPseudo = element.tagName().equals("JX_TEXT", ignoreCase = true)
                require(if (isText) textPseudo else !textPseudo) {
                    "XPath node HTML kind does not match its descriptor"
                }
                scalar = null
                JXNode.create(element)
            }
            isString -> {
                val text = bounded(obj.get("text")?.takeUnless { it.isJsonNull }?.asString.orEmpty())
                scalar = text
                JXNode.create(text)
            }
            isNumber -> {
                val kind = obj.get("numberKind")?.takeUnless { it.isJsonNull }?.asString ?: "double"
                val raw = obj.get("numberExact")?.takeUnless { it.isJsonNull }?.asString
                    ?: obj.get("numberValue")?.takeUnless { it.isJsonNull }?.asString
                    ?: throw IllegalArgumentException("XPath numeric descriptor has no value")
                require(raw.length <= 128) { "XPath numeric value exceeds the size limit" }
                val number: Number = when (kind) {
                    "long" -> raw.toLong()
                    "double" -> raw.toDouble().also { require(it.isFinite()) { "XPath numeric value is not finite" } }
                    else -> throw IllegalArgumentException("Unsupported XPath numeric kind")
                }
                scalar = number
                JXNode.create(number)
            }
            isBoolean -> {
                val boolean = obj.get("booleanValue")?.takeUnless { it.isJsonNull }?.asBoolean
                    ?: throw IllegalArgumentException("XPath boolean descriptor has no value")
                scalar = boolean
                JXNode.create(boolean)
            }
            else -> {
                val millis = obj.get("dateMillis")?.takeUnless { it.isJsonNull }?.asLong
                    ?: throw IllegalArgumentException("XPath date descriptor has no timestamp")
                val date = Date(millis)
                scalar = date
                JXNode.create(date)
            }
        }
        val legacy = when {
            isElement -> node.asElement().outerHtml()
            isText -> bounded(obj.get("text")?.takeUnless { it.isJsonNull }?.asString.orEmpty())
            else -> node.asString()
        }
        return LegadoXPathNodeValue(LegadoRuleElementValue.XPathNode(
            node = node, isElement = isElement, isText = isText, isString = isString,
            isNumber = isNumber, isBoolean = isBoolean, isDate = isDate,
            scalarValue = scalar, legacy = legacy,
        ))
    }

    private fun JsonObject.array(name: String) =
        get(name)?.takeUnless { it.isJsonNull }?.asJsonArray

    private fun bounded(value: String): String {
        require(value.length <= MAX_TEXT_CHARS) { "AnalyzeRule WebJS result text exceeds the size limit" }
        return value
    }
}
