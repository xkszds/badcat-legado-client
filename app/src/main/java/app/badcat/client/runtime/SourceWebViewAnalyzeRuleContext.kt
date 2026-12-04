package app.badcat.client.runtime

import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoPutRule
import app.badcat.engine.LegadoRegexElementEvaluator
import app.badcat.engine.LegadoRuleExpressionDispatcher
import app.badcat.engine.LegadoRuleElementValue
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import app.badcat.engine.SourceDocument
import app.badcat.engine.WebUrlResolver
import org.apache.commons.text.StringEscapeUtils
import org.jsoup.Jsoup
import org.seimicrawler.xpath.JXNode
import java.util.Date

/**
 * Request-local AnalyzeRule adapter for a rule-mode WebView.
 *
 * Implements the synchronous string/list SourceRule path, @put/@get
 * interpolation and ##regex##replacement handling. JS and WebJS still require
 * their real upstream execution hosts; JavaScript interpolation is delegated to Rhino.
 */
internal class SourceWebViewAnalyzeRuleContext(
    content: String,
    baseUrl: String,
    redirectUrl: String? = null,
    private val contentType: String? = "text/html",
    private val variableReader: (String) -> String? = { null },
    private val variableWriter: (String, String) -> Unit = { _, _ -> },
    initialLocalVariables: Map<String, String> = emptyMap(),
    private val javascriptEvaluator: ((String, String) -> String)? = null,
) {
    private var currentContent = content
    private var currentBaseUrl = validateHttpUrl(baseUrl)
    private var currentRedirectUrl = redirectUrl?.let(::validateHttpUrl)
    private val xpathNodeHandles = LinkedHashMap<String, LegadoXPathNodeValue>()
    private var nextXPathNodeHandle = 0L
    private val cssNodeHandles = LinkedHashMap<String, Any>()
    private var nextCssNodeHandle = 0L
    private val localVariables = LinkedHashMap<String, String>().apply {
        require(initialLocalVariables.size <= MAX_LOCAL_VARIABLES) {
            "AnalyzeRule local variable count exceeds the limit"
        }
        initialLocalVariables.forEach { (key, value) ->
            validateVariable(key, value)
            put(key, value)
        }
    }

    @Synchronized fun getString(rule: String): String = getString(rule, null, false, null)
    @Synchronized fun getString(rule: String, content: String): String = getString(rule, content, false, null)
    @Synchronized fun getString(rule: String, previousResult: List<String?>?): String =
        getString(rule, null, false, previousResult)

    /** Pinned AnalyzeRule.getString(rule, unescape) overload. */
    @Synchronized
    fun getString(rule: String, unescape: Boolean, previousResult: List<String?>? = null): String =
        getString(rule, null, false, previousResult, unescape)

    @Synchronized
    fun getString(rule: String, content: String?, isUrl: Boolean): String =
        getString(rule, content, isUrl, null)

    @Synchronized
    fun getString(
        rule: String,
        content: String?,
        isUrl: Boolean,
        previousResult: List<String?>?,
        unescape: Boolean = true,
    ): String {
        if (rule.isEmpty()) return ""
        val rawValue = evaluateSourceRule(rule, content ?: currentContent, 0, previousResult).joinToString("\n")
        // Pinned AnalyzeRule.getString() HTML4-unescapes its final scalar result unless disabled.
        val value = if (unescape) unescapeHtml4(rawValue) else rawValue
        if (!isUrl) return value
        return if (value.isBlank()) currentBaseUrl else resolveAgainstRedirect(value)
    }

    @Synchronized fun getStringList(rule: String): Array<String> = getStringList(rule, null, false, null)
    @Synchronized fun getStringList(rule: String, content: String): Array<String> = getStringList(rule, content, false, null)
    @Synchronized fun getStringList(rule: String, previousResult: List<String?>?): Array<String> =
        getStringList(rule, null, false, previousResult)

    @Synchronized
    fun getStringList(rule: String, content: String?, isUrl: Boolean): Array<String> =
        getStringList(rule, content, isUrl, null)

    @Synchronized
    fun getStringList(
        rule: String,
        content: String?,
        isUrl: Boolean,
        previousResult: List<String?>?,
    ): Array<String> {
        if (rule.isEmpty()) return emptyArray()
        val values = evaluateSourceRule(rule, content ?: currentContent, 0, previousResult)
        if (!isUrl) return values.toTypedArray()
        val seen = LinkedHashSet<String>()
        values.forEach { if (it.isNotBlank()) seen += resolveAgainstRedirect(it) }
        return seen.toTypedArray()
    }

    /**
     * Pinned AnalyzeRule.getElement() is scalar in its rule preparation but
     * deliberately returns mode-specific native objects (not getElements()[0]).
     */
    @Synchronized
    fun getElement(rule: String, previousResult: List<String?>? = null): Any? {
        if (rule.isBlank()) return null
        val prepared = prepareRule(rule, currentContent, 0, previousResult)
        val expression = prepared.expression
        if (expression.startsWith(":") || expression.startsWith("@regex:", true)) {
            val regex = if (expression.startsWith("@regex:", true)) expression.substringAfter(':') else expression.substring(1)
            val captures = when (val result = LegadoRegexElementEvaluator.evaluateGroups(currentContent, regex)) {
                is EngineResult.Failure -> fail(result)
                is EngineResult.Success -> result.value.firstOrNull().orEmpty()
            }
            return if (prepared.replacementRegex.isEmpty()) captures else replaceValue(captures.toString(), prepared)
        }
        val document = SourceDocument(
            url = currentRedirectUrl ?: currentBaseUrl,
            body = currentContent,
            contentType = contentType,
        )
        val resolved = when (val result = LegadoRuleExpressionDispatcher.resolve(expression)) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }
        if (resolved.type == app.badcat.engine.SelectorRuleType.JSON_PATH) {
            val value = runCatching { document.readJsonPath(resolved.expression) }
                .getOrElse { throw IllegalArgumentException("AnalyzeRule JSON getElement failed", it) }
            return if (prepared.replacementRegex.isEmpty()) value else replaceValue(value.toString(), prepared)
        }
        val values = selectTypedElementValues(expression, document)
        if (prepared.replacementRegex.isNotEmpty()) {
            return replaceValue(values.joinToString("") { it.toString() }, prepared)
        }
        return when (resolved.type) {
            app.badcat.engine.SelectorRuleType.CSS ->
                LegadoSourceElementList(values.filterIsInstance<LegadoSourceElement>())
            app.badcat.engine.SelectorRuleType.XPATH -> values
            app.badcat.engine.SelectorRuleType.JSON_PATH -> error("JSONPath handled above")
        }
    }

    /**
     * Pinned AnalyzeRule.getElements() does NOT call SourceRule.makeUpRule()
     * and does not apply ##regex##replacement. It returns a collection of native
     * parser values, expanding collection roots while retaining nested objects.
     */
    @Synchronized
    fun getElements(rule: String): List<Any?> {
        if (rule.isBlank()) return emptyList()
        // Upstream getElements() calls putRule(sourceRule.putMap), but does
        // not call SourceRule.makeUpRule(): assignments run while @get,
        // {{...}}, capture interpolation and ##replacement remain untouched.
        val parsed = executePutAssignments(rule, currentContent, 0)
        val document = SourceDocument(
            url = currentRedirectUrl ?: currentBaseUrl,
            body = currentContent,
            contentType = contentType,
        )
        val selected = when (
            val result = LegadoRuleExpressionDispatcher.evaluateElementsWithCaptures(document, parsed.expression)
        ) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }
        // Upstream AnalyzeRule.getElements() removes top-level null and Scriptable.NOT_FOUND values.
        // Keep nulls nested inside maps/lists; only omit null collection entries here.
        return mapTypedElementValues(selected).filterNotNull()
    }

    private fun selectTypedElementValues(
        expression: String,
        document: SourceDocument,
    ): List<Any?> {
        val selected = when (val result = LegadoRuleExpressionDispatcher.evaluateElementsWithCaptures(document, expression)) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }
        return mapTypedElementValues(selected)
    }

    /** Preserve the shared sibling/parent context for CSS elements returned as a collection. */
    private fun mapTypedElementValues(
        selected: List<LegadoRuleExpressionDispatcher.CollectionElement>,
    ): List<Any?> {
        val baseUri = currentRedirectUrl ?: currentBaseUrl
        val cssElements = LegadoSourceElement.fromSelection(
            selected.mapNotNull { (it.typedValue as? LegadoRuleElementValue.CssElement)?.html },
            baseUri,
            sourceHtml = currentContent,
        )
        var cssIndex = 0
        return selected.map { element ->
            when (val typed = element.typedValue) {
                is LegadoRuleElementValue.JsonValue -> typed.value
                is LegadoRuleElementValue.XPathNode -> LegadoXPathNodeValue(typed)
                is LegadoRuleElementValue.CssElement -> cssElements[cssIndex++]
                is LegadoRuleElementValue.RegexCapture -> typed.groups
                null -> element.value
            }
        }
    }

    /**
     * Rebuild CSS and XPath parser objects inside the WebView service process.
     * Only bounded descriptors cross IPC; request-local native handles are created
     * here and then injected into window.result. XPath scalar kinds and JX_TEXT
     * pseudo-elements are reconstructed with the pinned JsoupXpath JXNode API.
     */
    @Synchronized
    fun hydrateInitialResult(json: String): String {
        require(json.length <= MAX_INITIAL_RESULT_CHARS) {
            "AnalyzeRule initial result exceeds the size limit"
        }
        val parsed = com.google.gson.JsonParser.parseString(json)
        val restored = restoreInitialResultValue(parsed)
        return SourceWebViewElementCodec.encode(
            restored,
            activeBaseUrl(),
            this::registerXPathNode,
            this::registerCssNode,
        )
    }

    private fun restoreCssElement(
        descriptor: com.google.gson.JsonObject,
        baseUrl: String,
    ): LegadoSourceElement {
        val html = descriptor.get("html")?.asString
            ?: throw IllegalArgumentException("CSS element descriptor has no HTML")
        require(html.length <= MAX_INITIAL_ELEMENT_CHARS) { "CSS element exceeds the size limit" }
        val selectionItems = descriptor.getAsJsonArray("selectionItems")?.map { it.asString }
        if (selectionItems != null) {
            require(selectionItems.isNotEmpty() && selectionItems.size <= MAX_CSS_NODE_HANDLES) {
                "CSS selection context is empty or exceeds the item limit"
            }
            val index = descriptor.get("selectionIndex")?.asInt
                ?: throw IllegalArgumentException("CSS selection descriptor has no index")
            require(index in selectionItems.indices && selectionItems[index] == html) {
                "CSS selection descriptor index does not identify its element"
            }
            val parents = descriptor.getAsJsonArray("selectionParents")?.map {
                if (it.isJsonNull) null else it.asString
            }
            val ancestors = descriptor.getAsJsonArray("selectionAncestors")?.map { chain ->
                require(chain.isJsonArray) { "Malformed CSS ancestor chain" }
                chain.asJsonArray.map { it.asString }
            }
            require(parents == null || parents.size == selectionItems.size) {
                "CSS parent context length does not match its selection"
            }
            require(ancestors == null || ancestors.size == selectionItems.size) {
                "CSS ancestor context length does not match its selection"
            }
            val elements = LegadoSourceElement.fromSelection(
                items = selectionItems,
                baseUri = baseUrl,
                sourceHtml = currentContent,
                selectionParents = parents,
                selectionAncestors = ancestors,
            )
            return elements[index]
        }
        val siblings = descriptor.getAsJsonArray("siblingsHtml")?.map { it.asString }.orEmpty()
        require(siblings.size < MAX_CSS_NODE_HANDLES) { "CSS sibling context exceeds the item limit" }
        val ordered = siblings.toMutableList()
        val previous = descriptor.get("prevHtml")?.takeIf { !it.isJsonNull }?.asString
        val next = descriptor.get("nextHtml")?.takeIf { !it.isJsonNull }?.asString
        val insertAt = when {
            previous != null && ordered.indexOf(previous) >= 0 -> ordered.indexOf(previous) + 1
            next != null && ordered.indexOf(next) >= 0 -> ordered.indexOf(next)
            else -> 0
        }
        ordered.add(insertAt, html)
        val parent = descriptor.get("parentHtml")?.takeIf { !it.isJsonNull }?.asString
        val ancestors = descriptor.getAsJsonArray("ancestorHtml")?.map { it.asString }.orEmpty()
        return LegadoSourceElement.fromSelection(
            ordered, baseUrl, parent, ancestors, currentContent,
        )[insertAt]
    }

    private fun restoreInitialResultValue(value: com.google.gson.JsonElement): Any? {
        if (value.isJsonNull) return null
        if (value.isJsonPrimitive) {
            val primitive = value.asJsonPrimitive
            return when {
                primitive.isBoolean -> primitive.asBoolean
                primitive.isNumber -> primitive.asNumber
                else -> primitive.asString
            }
        }
        if (value.isJsonArray) {
            require(value.asJsonArray.size() <= MAX_CSS_NODE_HANDLES) {
                "AnalyzeRule initial result collection exceeds the item limit"
            }
            return value.asJsonArray.map(::restoreInitialResultValue)
        }
        val objectValue = value.asJsonObject
        when (objectValue.get("__badcatType")?.asString) {
            "cssCollection" -> {
                val items = objectValue.getAsJsonArray("items")
                    ?: throw IllegalArgumentException("CSS collection descriptor has no items")
                require(items.size() <= MAX_CSS_NODE_HANDLES) {
                    "AnalyzeRule CSS collection exceeds the item limit"
                }
                val baseUrl = objectValue.get("baseUrl")?.asString?.takeIf { it.isNotBlank() }
                    ?.let(::validateHttpUrl) ?: activeBaseUrl()
                val restored = items.map { item ->
                    require(item.isJsonObject && item.asJsonObject.get("__badcatType")?.asString == "cssElement") {
                        "Malformed CSS collection item descriptor"
                    }
                    restoreCssElement(item.asJsonObject, baseUrl)
                }
                return LegadoSourceElementList(restored)
            }
            "cssElement" -> {
                val baseUrl = objectValue.get("baseUrl")?.asString?.takeIf { it.isNotBlank() }
                    ?.let(::validateHttpUrl) ?: activeBaseUrl()
                return restoreCssElement(objectValue, baseUrl)
            }
            "xpathNode" -> return restoreXPathNode(objectValue)
            "date" -> return Date(objectValue.get("epochMillis")?.asLong ?: 0L)
        }
        require(objectValue.size() <= MAX_INITIAL_OBJECT_ITEMS) {
            "AnalyzeRule initial result object exceeds the property limit"
        }
        return objectValue.entrySet().associate { (key, item) -> key to restoreInitialResultValue(item) }
    }

    private fun restoreXPathNode(descriptor: com.google.gson.JsonObject): LegadoXPathNodeValue {
        fun flag(name: String): Boolean =
            descriptor.get(name)?.takeUnless { it.isJsonNull }?.asBoolean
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

        val scalarValue: Any?
        val node = when {
            isElement || isText -> {
                val html = descriptor.get("nodeHtml")?.takeUnless { it.isJsonNull }?.asString
                    ?: descriptor.get("html")?.takeUnless { it.isJsonNull }?.asString
                    ?: throw IllegalArgumentException("XPath element descriptor has no node HTML")
                require(html.length <= MAX_INITIAL_ELEMENT_CHARS) {
                    "XPath node HTML exceeds the size limit"
                }
                val element = Jsoup.parseBodyFragment(html, activeBaseUrl()).body().children().firstOrNull()
                    ?: throw IllegalArgumentException("XPath node HTML has no root element")
                val textPseudo = element.tagName().equals("JX_TEXT", ignoreCase = true)
                require(if (isText) textPseudo else !textPseudo) {
                    "XPath node HTML kind does not match its descriptor"
                }
                scalarValue = null
                JXNode.create(element)
            }
            isString -> {
                val text = descriptor.get("text")?.asString.orEmpty()
                require(text.length <= MAX_INITIAL_ELEMENT_CHARS) { "XPath string exceeds the size limit" }
                scalarValue = text
                JXNode.create(text)
            }
            isNumber -> {
                val kind = descriptor.get("numberKind")?.takeUnless { it.isJsonNull }?.asString ?: "double"
                val raw = descriptor.get("numberExact")?.takeUnless { it.isJsonNull }?.asString
                    ?: descriptor.get("numberValue")?.takeUnless { it.isJsonNull }?.asString
                    ?: throw IllegalArgumentException("XPath numeric descriptor has no value")
                require(raw.length <= 128) { "XPath numeric value exceeds the size limit" }
                val number: Number = when (kind) {
                    "long" -> raw.toLong()
                    "double" -> raw.toDouble().also { require(it.isFinite()) { "XPath numeric value is not finite" } }
                    else -> throw IllegalArgumentException("Unsupported XPath numeric kind")
                }
                scalarValue = number
                JXNode.create(number)
            }
            isBoolean -> {
                val boolean = descriptor.get("booleanValue")?.takeUnless { it.isJsonNull }?.asBoolean
                    ?: throw IllegalArgumentException("XPath boolean descriptor has no value")
                scalarValue = boolean
                JXNode.create(boolean)
            }
            else -> {
                val millis = descriptor.get("dateMillis")?.takeUnless { it.isJsonNull }?.asLong
                    ?: throw IllegalArgumentException("XPath date descriptor has no timestamp")
                val date = Date(millis)
                scalarValue = date
                JXNode.create(date)
            }
        }
        // JsoupXpath represents text() matches as synthetic JX_TEXT elements.
        // Their asString() is the pseudo-element HTML, not the selected text value.
        // Keep the wire text as the legacy scalar while retaining the native JXNode
        // above for subsequent XPath selection.
        val legacy = when {
            isElement -> node.asElement().outerHtml()
            isText -> descriptor.get("text")?.takeUnless { it.isJsonNull }?.asString.orEmpty()
            else -> node.asString()
        }
        return LegadoXPathNodeValue(
            LegadoRuleElementValue.XPathNode(
                node = node,
                isElement = isElement,
                isText = isText,
                isString = isString,
                isNumber = isNumber,
                isBoolean = isBoolean,
                isDate = isDate,
                scalarValue = scalarValue,
                legacy = legacy,
            ),
        )
    }

    @Synchronized
    fun setContent(content: String): String {
        require(content.toByteArray(Charsets.UTF_8).size <= MAX_CONTENT_BYTES) {
            "AnalyzeRule content exceeds the 8 MiB limit"
        }
        currentContent = content
        // Handles refer to nodes in the previous document and must not survive
        // a setContent() replacement within the same WebView request.
        xpathNodeHandles.clear()
        cssNodeHandles.clear()
        return content
    }

    @Synchronized
    fun setContent(content: String, baseUrl: String?): String {
        val value = setContent(content)
        if (!baseUrl.isNullOrBlank()) currentBaseUrl = validateHttpUrl(baseUrl)
        return value
    }

    /**
     * WebView cannot retain the upstream JXNode object across the JSON bridge.
     * Keep a bounded request-local handle so sel()/selOne() still execute on
     * the original pinned JsoupXpath node rather than a browser XPath reparse.
     */
    @Synchronized
    fun registerXPathNode(node: LegadoXPathNodeValue): String {
        require(xpathNodeHandles.size < MAX_XPATH_NODE_HANDLES) {
            "AnalyzeRule XPath node handle limit exceeded"
        }
        val id = "x" + (++nextXPathNodeHandle)
        xpathNodeHandles[id] = node
        return id
    }

    @Synchronized
    fun selectXPathNode(handle: String, expression: String, firstOnly: Boolean): Any? {
        require(handle.length in 2..32 && handle.startsWith("x")) {
            "Invalid AnalyzeRule XPath node handle"
        }
        require(expression.length <= MAX_XPATH_EXPRESSION_CHARS) {
            "AnalyzeRule XPath expression exceeds the size limit"
        }
        val node = xpathNodeHandles[handle]
            ?: throw IllegalArgumentException("AnalyzeRule XPath node handle is no longer available")
        return if (firstOnly) node.selOne(expression) else node.sel(expression)
    }

    /** Keep native Jsoup-backed element objects alive for the duration of this WebView request. */
    @Synchronized
    fun registerCssNode(value: Any): String {
        require(value is LegadoSourceElement || value is LegadoSourceElementList) {
            "Unsupported AnalyzeRule CSS node type"
        }
        require(cssNodeHandles.size < MAX_CSS_NODE_HANDLES) {
            "AnalyzeRule CSS node handle limit exceeded"
        }
        val id = "c" + (++nextCssNodeHandle)
        cssNodeHandles[id] = value
        return id
    }

    @Synchronized
    fun callCssNode(handle: String, method: String, arguments: List<Any?>): Any? {
        require(handle.length in 2..32 && handle.startsWith("c")) {
            "Invalid AnalyzeRule CSS node handle"
        }
        require(method.length in 1..32) { "Invalid AnalyzeRule CSS method" }
        require(arguments.size <= 4) { "Too many AnalyzeRule CSS method arguments" }
        val node = cssNodeHandles[handle]
            ?: throw IllegalArgumentException("AnalyzeRule CSS node handle is no longer available")
        val first = arguments.firstOrNull()?.toString().orEmpty()
        val index = (arguments.firstOrNull() as? Number)?.toInt() ?: first.toIntOrNull() ?: 0
        return when (node) {
            is LegadoSourceElement -> when (method) {
                "text" -> node.text()
                "html" -> node.html()
                "outerHtml", "toString" -> node.toString()
                "attr" -> node.attr(first)
                "hasAttr" -> node.hasAttr(first)
                "val" -> node.`val`()
                "data" -> node.data()
                "ownText" -> node.ownText()
                "tagName" -> node.tagName()
                "className" -> node.className()
                "id" -> node.id()
                "hasClass" -> node.hasClass(first)
                "is" -> node.isSelector(first)
                "has" -> node.has(first)
                "eachText" -> node.eachText()
                "eachAttr" -> node.eachAttr(first)
                "not" -> node.not(first)
                "absUrl" -> node.absUrl(first)
                "size" -> node.size()
                "getLength" -> node.getLength()
                "get" -> node.get(index)
                "toArray" -> node.toArray()
                "first" -> node.first()
                "last" -> node.last()
                "select" -> node.select(first)
                "selectFirst" -> node.selectFirst(first)
                "children" -> node.children()
                "parent" -> node.parent()
                "parents" -> node.parents()
                "next" -> node.next()
                "prev" -> node.prev()
                "siblings" -> node.siblings()
                else -> throw UnsupportedOperationException("Unsupported AnalyzeRule CSS element method: $method")
            }
            is LegadoSourceElementList -> when (method) {
                "text" -> node.text()
                "html" -> node.html()
                "outerHtml", "toString" -> node.outerHtml()
                "attr" -> node.attr(first)
                "hasAttr" -> node.hasAttr(first)
                "val" -> node.`val`()
                "data" -> node.data()
                "ownText" -> node.ownText()
                "tagName" -> node.tagName()
                "className" -> node.className()
                "id" -> node.id()
                "hasClass" -> node.hasClass(first)
                "is" -> node.isSelector(first)
                "has" -> node.has(first)
                "eachText" -> node.eachText()
                "eachAttr" -> node.eachAttr(first)
                "not" -> node.not(first)
                "eq" -> node.eq(index)
                "absUrl" -> node.absUrl(first)
                "size" -> node.size
                "isEmpty" -> node.isEmpty()
                "getLength" -> node.getLength()
                "get" -> node[index]
                "toArray" -> node.toList().toTypedArray()
                "first" -> node.first()
                "last" -> node.last()
                "select" -> node.select(first)
                "selectFirst" -> node.selectFirst(first)
                "children" -> node.children()
                "parent" -> node.parent()
                "parents" -> node.parents()
                else -> throw UnsupportedOperationException("Unsupported AnalyzeRule CSS collection method: $method")
            }
            else -> throw UnsupportedOperationException("Unsupported AnalyzeRule CSS node")
        }
    }

    @Synchronized fun activeBaseUrl(): String = currentRedirectUrl ?: currentBaseUrl

    @Synchronized fun setBaseUrl(baseUrl: String): String {
        currentBaseUrl = validateHttpUrl(baseUrl)
        return currentBaseUrl
    }

    @Synchronized fun setRedirectUrl(url: String): String {
        currentRedirectUrl = validateHttpUrl(url)
        return currentRedirectUrl!!
    }

    @Synchronized fun setLocal(key: String, value: String): String {
        validateVariable(key, value)
        localVariables[key] = value
        return value
    }

    @Synchronized fun getVariable(key: String): String =
        localVariables[key] ?: variableReader(key).orEmpty()

    /**
     * Mirrors AnalyzeRule.putRule(): parse @put maps and evaluate each value
     * through getString() in source order. It is deliberately separate from
     * makeUpRule() so getElements() can perform writes without interpolation.
     */
    private fun executePutAssignments(
        rule: String,
        content: String,
        depth: Int,
    ): LegadoPutRule.Parsed {
        require(depth <= MAX_RULE_RECURSION) { "AnalyzeRule nested rule depth exceeded" }
        val parsed = when (val result = LegadoPutRule.parse(rule)) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }
        parsed.assignments.forEach { assignment ->
            val rawValue = evaluateSourceRule(assignment.rule, content, depth + 1).joinToString("\n")
            val value = unescapeHtml4(rawValue)
            validateVariable(assignment.key, value)
            variableWriter(assignment.key, value)
        }
        return parsed
    }

    private data class PreparedRule(
        val expression: String,
        val replacementRegex: String,
        val replacement: String,
        val replaceFirst: Boolean,
    )

    private fun evaluateSourceRule(
        rule: String,
        content: String,
        depth: Int,
        previousResult: List<String?>? = null,
    ): List<String> {
        if (LegadoPutRule.isDirectGet(rule)) {
            val key = DIRECT_GET.matchEntire(rule.trim())?.groupValues?.get(1)?.trim()
                ?: throw IllegalArgumentException("AnalyzeRule direct @get token is malformed")
            return listOf(getVariable(key))
        }
        val prepared = prepareRule(rule, content, depth, previousResult)
        val values = if (prepared.expression.isBlank()) {
            content.split("\n")
        } else {
            evaluateSelector(prepared.expression, content)
        }
        if (prepared.replacementRegex.isEmpty()) return values
        return values.map { replaceValue(it, prepared) }
    }

    /**
     * Mirrors pinned SourceRule.makeUpRule order: @put writes, @get and nested
     * {{rule}} substitutions, then parsing of the ##regex##replacement suffix.
     */
    private fun prepareRule(
        rule: String,
        content: String,
        depth: Int,
        previousResult: List<String?>? = null,
    ): PreparedRule {
        require(depth <= MAX_RULE_RECURSION) { "AnalyzeRule nested rule depth exceeded" }
        val parsed = executePutAssignments(rule, content, depth)
        var expression = parsed.expression

        // SourceRule.makeUpRule() tokenizes capture references, @get and {{
        // expressions together, then expands each token against the previous
        // result. Non-list results keep a literal $n; missing list indexes vanish.
        expression = MAKE_UP_TOKEN.replace(expression) { match ->
            val token = match.value
            when {
                token.startsWith("$") -> {
                    val index = token.drop(1).toInt()
                    previousResult?.getOrNull(index).orEmpty().ifEmpty {
                        if (previousResult == null) token else ""
                    }
                }
                token.startsWith("@get:", ignoreCase = true) ->
                    getVariable(token.substringAfter('{').substringBeforeLast('}').trim())
                else -> {
                    val nested = token.removePrefix("{{").removeSuffix("}}").trim()
                    require(nested.isNotEmpty()) { "AnalyzeRule interpolation is blank" }
                    if (isNestedRule(nested)) {
                        unescapeHtml4(evaluateSourceRule(nested, content, depth + 1, previousResult).joinToString("\n"))
                    } else {
                        val evaluator = javascriptEvaluator ?: throw UnsupportedOperationException(
                            "AnalyzeRule {{JavaScript}} interpolation requires the pinned Rhino AnalyzeRule host",
                        )
                        val previousJson = com.google.gson.Gson().toJson(previousResult)
                        evaluator(nested, previousJson)
                    }
                }
            }
        }

        require(!JS_RULE.containsMatchIn(expression)) {
            "AnalyzeRule JavaScript rule segments require the pinned Rhino AnalyzeRule host"
        }
        require(!WEB_JS_RULE.containsMatchIn(expression)) {
            "AnalyzeRule WebJS rule segments require the isolated WebView execution host"
        }

        val pieces = expression.split("##", limit = 4)
        return PreparedRule(
            expression = pieces.firstOrNull().orEmpty().trim(),
            replacementRegex = pieces.getOrNull(1).orEmpty(),
            replacement = pieces.getOrNull(2).orEmpty(),
            replaceFirst = pieces.size > 3,
        )
    }

    private fun isNestedRule(value: String): Boolean =
        value.startsWith("@") || value.startsWith("$.") || value.startsWith("$[") ||
            value.startsWith("//") || value.startsWith("/")

    private fun evaluateSelector(expression: String, content: String): List<String> {
        require(!expression.startsWith(":") && !expression.startsWith("@regex:", true)) {
            "Regex capture rules are only valid for AnalyzeRule element APIs"
        }
        val document = SourceDocument(
            url = currentRedirectUrl ?: currentBaseUrl,
            body = content,
            contentType = contentType,
        )
        return when (val result = LegadoRuleExpressionDispatcher.evaluate(document, expression)) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }
    }

    private fun selectElementFragments(expression: String, content: String): List<String> {
        require(!expression.startsWith("@js:", true) && !expression.startsWith("@webjs:", true)) {
            "AnalyzeRule script element rules require their upstream execution host"
        }
        require(!expression.startsWith("@xpath:", true) && !expression.startsWith("@json:", true) &&
            !expression.startsWith("@jsonpath:", true) && !expression.startsWith("$") &&
            !expression.startsWith("/")) {
            "AnalyzeRule XPath/JSON element objects require the upstream parser model"
        }
        val document = SourceDocument(
            url = currentRedirectUrl ?: currentBaseUrl,
            body = content,
            contentType = contentType,
        )
        return when (val result = LegadoRuleExpressionDispatcher.evaluateElements(document, expression)) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }
    }

    private fun replaceValue(value: String, prepared: PreparedRule): String =
        when (val result = LegadoRegexElementEvaluator.replace(
            value,
            prepared.replacementRegex,
            prepared.replacement,
            prepared.replaceFirst,
        )) {
            is EngineResult.Failure -> fail(result)
            is EngineResult.Success -> result.value
        }

    private fun unescapeHtml4(value: String): String =
        if ('&' in value) StringEscapeUtils.unescapeHtml4(value) else value

    private fun resolveAgainstRedirect(value: String): String =
        WebUrlResolver.resolve(currentRedirectUrl ?: currentBaseUrl, value)

    private fun validateVariable(key: String, value: String) {
        require(key.isNotBlank() && key.length <= MAX_VARIABLE_KEY_CHARS) {
            "AnalyzeRule variable key is blank or too long"
        }
        require(value.length <= MAX_VARIABLE_VALUE_CHARS) {
            "AnalyzeRule variable value exceeds the size limit"
        }
    }

    private fun fail(result: EngineResult.Failure): Nothing =
        throw IllegalArgumentException(
            "AnalyzeRule selector failed (" + result.code + "): " + result.message,
            result.cause,
        )

    private fun validateHttpUrl(value: String): String {
        require(value.length <= MAX_URL_CHARS) { "AnalyzeRule URL exceeds the size limit" }
        return WebUrlResolver.resolve(value, value)
    }

    private companion object {
        const val MAX_CONTENT_BYTES = 8 * 1024 * 1024
        const val MAX_INITIAL_RESULT_CHARS = 8 * 1024 * 1024
        const val MAX_INITIAL_ELEMENT_CHARS = 1_000_000
        const val MAX_INITIAL_OBJECT_ITEMS = 1_000
        const val MAX_XPATH_NODE_HANDLES = 2_000
        const val MAX_CSS_NODE_HANDLES = 2_000
        const val MAX_XPATH_EXPRESSION_CHARS = 8 * 1024
        const val MAX_URL_CHARS = 8 * 1024
        const val MAX_VARIABLE_KEY_CHARS = 128
        const val MAX_VARIABLE_VALUE_CHARS = 64 * 1024
        const val MAX_LOCAL_VARIABLES = 256
        const val MAX_RULE_RECURSION = 8
        val DIRECT_GET = Regex("@get:\\{([^{}]+)}", RegexOption.IGNORE_CASE)
        val MAKE_UP_TOKEN = Regex("\\$\\d{1,2}|@get:\\{[^{}]+}|\\{\\{[\\s\\S]*?}}", RegexOption.IGNORE_CASE)
        val JS_RULE = Regex("<js>[\\s\\S]*?</js>|@js:[\\s\\S]*", RegexOption.IGNORE_CASE)
        val WEB_JS_RULE = Regex("@webjs:[\\s\\S]+", RegexOption.IGNORE_CASE)
    }
}
