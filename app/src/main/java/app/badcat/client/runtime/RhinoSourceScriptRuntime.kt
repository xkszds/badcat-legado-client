package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.LegadoRuleExpressionDispatcher
import app.badcat.engine.LegadoRuleReplacement
import app.badcat.engine.LegadoRegexElementEvaluator
import app.badcat.engine.JsonPathRuleEvaluator
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import app.badcat.engine.SourceDocument
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceAnalyzeRuleContext
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.script.ScriptBindings
import com.script.rhino.RhinoScriptEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import org.apache.commons.text.StringEscapeUtils
import org.seimicrawler.xpath.JXNode
import org.jsoup.nodes.Element
import java.util.Date
import kotlin.coroutines.cancellation.CancellationException

/**
 * Android host adapter for bounded source JavaScript.
 *
 * The host keeps an isolated Rhino global per source and exposes only a small
 * allow-listed java helper (string state, digest, Base64, URL encoding and
 * source-scoped cookie operations). It never exposes Java package reflection,
 * Android Context, filesystem, arbitrary network, WebView or process APIs.
 */

/** JavaScript-facing wrapper that keeps XPath node kind separate from its string form. */
class LegadoXPathNodeValue internal constructor(
    private val selection: app.badcat.engine.LegadoRuleElementValue.XPathNode,
) {
    private val node: JXNode get() = selection.node as JXNode

    fun isElement(): Boolean = selection.isElement
    fun asElement(): Element? = if (selection.isElement) node.asElement() else null
    fun isText(): Boolean = selection.isText
    fun isString(): Boolean = selection.isString
    fun asString(): String = node.asString()
    fun isNumber(): Boolean = selection.isNumber
    fun asDouble(): Double? = (selection.scalarValue as? Number)?.toDouble()
    fun asLong(): Long? = (selection.scalarValue as? Number)?.toLong()
    /** Exact scalar representation for the JSON IPC boundary (Long must not become Double). */
    fun numberWireKind(): String = if (selection.scalarValue is Long || selection.scalarValue is Int) "long" else "double"
    fun numberWireValue(): String =
        (selection.scalarValue as? Number)?.toString()
            ?: throw IllegalStateException("XPath numeric node has no numeric scalar value")
    /** JX_TEXT is an Element internally even though the facade exposes it as a text node. */
    fun nodeHtml(): String? =
        if (selection.isElement || selection.isText) node.asElement().outerHtml() else null
    fun isBoolean(): Boolean = selection.isBoolean
    fun asBoolean(): Boolean? = selection.scalarValue as? Boolean
    fun isDate(): Boolean = selection.isDate
    fun asDate(): Date? = selection.scalarValue as? Date

    /** Mirrors JXNode.value() using the value captured by the typed evaluator. */
    fun value(): Any? = when {
        selection.isElement || selection.isText -> node.asElement()
        else -> selection.scalarValue
    }

    fun sel(xpath: String): List<LegadoXPathNodeValue> =
        node.sel(xpath).orEmpty().map { it.toLegadoXPathNodeValue() }

    fun selOne(xpath: String): LegadoXPathNodeValue? =
        node.selOne(xpath)?.toLegadoXPathNodeValue()

    fun text(): String = node.asString()
    fun html(): String = if (selection.isElement) node.asElement().outerHtml() else ""
    override fun toString(): String = node.asString()
}

private fun JXNode.toLegadoXPathNodeValue(): LegadoXPathNodeValue {
    val isText = isElement && asElement().tagName().equals("JX_TEXT", ignoreCase = true)
    val isRealElement = isElement && !isText
    val scalar = when {
        isRealElement || isText -> null
        isNumber -> asDouble()
        isBoolean -> asBoolean()
        isDate -> asDate()
        else -> asString()
    }
    return LegadoXPathNodeValue(
        app.badcat.engine.LegadoRuleElementValue.XPathNode(
            node = this,
            isElement = isRealElement,
            isText = isText,
            isString = isString,
            isNumber = isNumber,
            isBoolean = isBoolean,
            isDate = isDate,
            scalarValue = scalar,
            legacy = if (isRealElement) asElement().outerHtml() else asString(),
        ),
    )
}

private fun toRhinoRuleElement(
    typed: app.badcat.engine.LegadoRuleElementValue?,
    legacy: String,
    baseUrl: String,
): Any? = when (typed) {
    is app.badcat.engine.LegadoRuleElementValue.JsonValue -> typed.value ?: LegadoRuleNullValue
    is app.badcat.engine.LegadoRuleElementValue.XPathNode -> LegadoXPathNodeValue(typed)
    is app.badcat.engine.LegadoRuleElementValue.CssElement -> LegadoSourceElement(typed.html, baseUrl)
    is app.badcat.engine.LegadoRuleElementValue.RegexCapture -> ArrayList(typed.groups)
    null -> LegadoSourceElement(legacy, baseUrl)
}

private fun toRhinoRuleElements(
    values: List<LegadoRuleExpressionDispatcher.CollectionElement>,
    baseUrl: String,
): LegadoRuleElementList {
    // Keep CSS siblings in one selection context; other parser modes retain
    // their native row values (JXNode wrappers, JSON values or regex groups).
    if (values.isNotEmpty() && values.all { it.typedValue is app.badcat.engine.LegadoRuleElementValue.CssElement }) {
        val fragments = values.map { (it.typedValue as app.badcat.engine.LegadoRuleElementValue.CssElement).html }
        return LegadoRuleElementList(LegadoSourceElement.fromSelection(fragments, baseUrl))
    }
    return LegadoRuleElementList(values.map { value -> toRhinoRuleElement(value.typedValue, value.value, baseUrl) })
}

private fun toRhinoRuleElementResult(
    document: SourceDocument,
    rule: String,
    baseUrl: String,
): Any? {
    val parsed = LegadoRuleReplacement.parse(rule)
    val expression = parsed.expression.trim()
    val selected: Any? = when {
        expression.startsWith("@regex:", ignoreCase = true) || expression.startsWith(":") -> {
            val regex = if (expression.startsWith("@regex:", ignoreCase = true)) {
                expression.substringAfter(':').trim()
            } else expression.drop(1).trim()
            when (val result = LegadoRegexElementEvaluator.evaluateScalar(document.body, regex)) {
                is EngineResult.Failure -> throw IllegalArgumentException(result.message, result.cause)
                is EngineResult.Success -> result.value.takeIf { it.isNotEmpty() }?.let { ArrayList(it) }
                    ?: LegadoRuleNullValue
            }
        }
        else -> when (val resolved = LegadoRuleExpressionDispatcher.resolve(expression)) {
            is EngineResult.Failure -> throw IllegalArgumentException(resolved.message, resolved.cause)
            is EngineResult.Success -> when (resolved.value.type) {
                app.badcat.engine.SelectorRuleType.JSON_PATH -> when (
                    val result = JsonPathRuleEvaluator.evaluateTypedObject(document, expression)
                ) {
                    is EngineResult.Failure -> throw IllegalArgumentException(result.message, result.cause)
                    is EngineResult.Success -> toRhinoRuleElement(result.value, result.value.legacyValue(), baseUrl)
                }
                app.badcat.engine.SelectorRuleType.CSS -> {
                    val values = when (val result = LegadoRuleExpressionDispatcher.evaluateElementsWithCaptures(document, expression)) {
                        is EngineResult.Failure -> throw IllegalArgumentException(result.message, result.cause)
                        is EngineResult.Success -> result.value
                    }
                    val fragments = values.mapNotNull {
                        (it.typedValue as? app.badcat.engine.LegadoRuleElementValue.CssElement)?.html
                    }
                    LegadoSourceElementList(LegadoSourceElement.fromSelection(fragments, baseUrl))
                }
                app.badcat.engine.SelectorRuleType.XPATH -> {
                    val values = when (val result = LegadoRuleExpressionDispatcher.evaluateElementsWithCaptures(document, expression)) {
                        is EngineResult.Failure -> throw IllegalArgumentException(result.message, result.cause)
                        is EngineResult.Success -> result.value
                    }
                    toRhinoRuleElements(values, baseUrl)
                }
            }
        }
    }
    val replacementRegex = parsed.replaceRegex?.takeIf(String::isNotEmpty) ?: return selected
    val input = if (selected === LegadoRuleNullValue) "null" else selected.toString()
    return when (val replaced = LegadoRegexElementEvaluator.replace(
        input = input,
        expression = replacementRegex,
        replacement = parsed.replacement,
        replaceFirst = parsed.replaceFirst,
    )) {
        is EngineResult.Failure -> throw IllegalArgumentException(replaced.message, replaced.cause)
        is EngineResult.Success -> replaced.value
    }
}

class RhinoSourceScriptRuntime(
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val sourceKeyValueStore: SourceScriptKeyValueStore = InMemorySourceScriptKeyValueStore,
    private val sourceFileCacheStore: SourceScriptFileCacheStore = InMemorySourceScriptFileCacheStore,
    private val sourceLoginSessionStore: SourceLoginSessionStore = InMemorySourceLoginSessionStore,
    private val sourceCookieReader: (sourceId: String, url: String) -> String = { _, _ -> "" },
    private val sourceCookieRemover: (sourceId: String, url: String) -> Unit = { _, _ -> },
    private val sourceCookieWriter: (sourceId: String, url: String, cookie: String) -> Unit = { _, _, _ ->
        throw UnsupportedOperationException("cookie.setCookie is not connected to the source cookie jar")
    },
    private val sourceCookieReplacer: (sourceId: String, url: String, cookie: String) -> Unit = { _, _, _ ->
        throw UnsupportedOperationException("cookie.replaceCookie is not connected to the source cookie jar")
    },
    private val sourceAjax: (source: BookSource, baseUrl: String, urlAndOptions: String) -> String = { _, _, _ -> throw UnsupportedOperationException("java.ajax is not connected to the source HTTP transport") },
    private val sourceGet: (source: BookSource, baseUrl: String, url: String, headers: Map<String, String>) -> SourceHttpResponse = { _, _, _, _ -> throw UnsupportedOperationException("java.get is not connected to the source HTTP transport") },
    private val sourceHttpRequest: (source: BookSource, baseUrl: String, method: String, url: String, body: String?, headers: Map<String, String>) -> SourceHttpResponse = { source, baseUrl, method, url, body, headers ->
        if (method.equals("GET", true) && body == null) sourceGet(source, baseUrl, url, headers)
        else throw UnsupportedOperationException("java.$method is not connected to the source HTTP transport")
    },
    private val webViewUserAgent: String = RhinoSafeSourceJavaExtensions.DEFAULT_WEBVIEW_USER_AGENT,
) : SourceScriptRuntime {
    private val javaExtensions = ConcurrentHashMap<String, RhinoSafeSourceJavaExtensions>()
    private val sourceExtensions = ConcurrentHashMap<String, RhinoSourceLoginExtensions>()
    private val cacheExtensions = ConcurrentHashMap<String, RhinoSourceCacheExtensions>()

    init {
        require(timeoutMillis in 1L..MAX_TIMEOUT_MILLIS)
    }

    override suspend fun evaluate(
        source: BookSource,
        script: String,
        bindings: Map<String, String>,
    ): EngineResult<String> = evaluateInternal(source, script, bindings, null)

    override suspend fun evaluateAnalyzeRule(
        source: BookSource,
        script: String,
        bindings: Map<String, String>,
        context: SourceAnalyzeRuleContext,
    ): EngineResult<String> = evaluateInternal(source, script, bindings, context)

    override suspend fun evaluateAnalyzeRuleWithResult(
        source: BookSource,
        script: String,
        bindings: Map<String, String>,
        context: SourceAnalyzeRuleContext,
        result: Any?,
    ): EngineResult<String> = evaluateInternal(source, script, bindings, context, result)

    private suspend fun evaluateInternal(
        source: BookSource,
        script: String,
        bindings: Map<String, String>,
        analyzeRuleContext: SourceAnalyzeRuleContext?,
        typedResult: Any? = null,
    ): EngineResult<String> = withContext(Dispatchers.IO) {
        sourceLocks.computeIfAbsent(source.id) { Mutex() }.withLock {
            try {
                require(script.isNotBlank()) { "Source JavaScript must not be blank" }
                require(script.length <= MAX_SCRIPT_CHARS) { "Source JavaScript exceeds the size limit" }
                require(bindings.size <= MAX_BINDINGS) { "Too many source JavaScript bindings" }
                require(bindings.keys.all(BINDING_NAME::matches)) { "Invalid source JavaScript binding name" }
                require(bindings.values.all { it.length <= MAX_BINDING_VALUE_CHARS }) {
                    "Source JavaScript binding exceeds the size limit"
                }
                require(bindings.values.sumOf { it.length } <= MAX_TOTAL_BINDING_CHARS) {
                    "Source JavaScript bindings exceed the total size limit"
                }

                val jsLib = source.jsLib.orEmpty()
                val mainJs = source.mainJs.orEmpty()
                require(jsLib.length <= MAX_SCRIPT_CHARS) { "Source JavaScript library exceeds the size limit" }
                require(mainJs.length <= MAX_SCRIPT_CHARS) { "Source mainJs exceeds the size limit" }
                require(script.length + jsLib.length + mainJs.length <= MAX_TOTAL_SCRIPT_CHARS) {
                    "Source JavaScript, library and mainJs exceed the combined size limit"
                }
                val jsLibHash = jsLib.takeIf(String::isNotBlank)?.let(::scriptHash)
                val mainJsHash = mainJs.takeIf(String::isNotBlank)?.let(::scriptHash)
                val previousJsLibHash = sourceJsLibHashes[source.id]
                val previousMainJsHash = sourceMainJsHashes[source.id]
                if ((previousJsLibHash != null && previousJsLibHash != jsLibHash) ||
                    (previousMainJsHash != null && previousMainJsHash != mainJsHash)
                ) {
                    // A source may be edited in place. Reset its old global scope so
                    // top-level let/const declarations from the previous library do not collide.
                    sourceScopes.remove(source.id)
                    sourceGlobals.remove(source.id)
                    ScriptBindings.removeSharedGlobalStates(GLOBAL_KEY_PREFIX + source.id)
                    sourceJsLibHashes.remove(source.id)
                    sourceMainJsHashes.remove(source.id)
                }

                // Keep one VarScope per source. A shared globalThis alone is not
                // sufficient: Rhino stores top-level let/const declarations in the
                // lexical environment attached to the VarScope, not on its prototype.
                val scope = sourceScopes.computeIfAbsent(source.id) {
                    ScriptBindings().apply {
                        chainTo(
                            RhinoScriptEngine.newStandardTopLevel(),
                            sourceGlobals.computeIfAbsent(source.id) {
                                ScriptBindings.getSharedGlobalStateHandle(GLOBAL_KEY_PREFIX + it)
                            },
                        )
                    }
                }
                bindings.forEach { (name, value) ->
                    // Legado AnalyzeUrl binds page as an integer, not a string.
                    // Keep arithmetic such as page + 1 numeric in embedded URL scripts.
                    scope[name] = when (name) {
                        "page" -> value.toIntOrNull() ?: value
                        "fromBookInfo" -> value.toBooleanStrictOrNull() ?: value
                        else -> value
                    }
                }
                // Native CSS/XPath parser values are bound directly, not serialized
                // and reparsed as strings. The request binding is deleted in finally.
                if (typedResult != null) scope["result"] = typedResult
                // Common, low-risk Legado helpers are exposed through a narrow
                // source-scoped bridge. This shadows Rhino's package namespace;
                // untrusted rules still cannot reach java.lang or Android APIs.
                var currentRuleContent = typedResult?.toString() ?: bindings["result"].orEmpty()
                var currentRuleBaseUrl = bindings["baseUrl"]?.takeIf(String::isNotBlank) ?: source.baseUrl
                val analyzeRuleVariables = analyzeRuleContext?.let {
                    RhinoAnalyzeRuleVariableBridge(
                        sourceId = source.id,
                        store = sourceKeyValueStore,
                        context = it,
                    )
                }
                val javaBridge = RhinoSafeSourceJavaExtensions(
                    sourceId = source.id,
                    store = sourceKeyValueStore,
                    cookieReader = { url -> sourceCookieReader(source.id, url) },
                    ajaxRequest = { raw ->
                        sourceAjax(
                            source,
                            currentRuleBaseUrl,
                            raw,
                        )
                    },
                    httpGet = { url, headers ->
                        sourceGet(
                            source,
                            currentRuleBaseUrl,
                            url,
                            headers,
                        )
                    },
                    httpRequest = { method, url, body, headers ->
                        sourceHttpRequest(
                            source,
                            currentRuleBaseUrl,
                            method,
                            url,
                            body,
                            headers,
                        )
                    },
                    ruleStringReader = { rule ->
                        runCatching {
                            val document = SourceDocument(
                                url = currentRuleBaseUrl,
                                body = currentRuleContent,
                            )
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                                is EngineResult.Failure -> ""
                                is EngineResult.Success -> decodeAnalyzeRuleScalar(LegadoRuleExpressionDispatcher.firstScalarValue(rule, parsed.value).orEmpty())
                            }
                        }.getOrDefault("")
                    },
                    ruleStringReaderWithContent = { rule, content ->
                        runCatching {
                            val document = SourceDocument(
                                url = currentRuleBaseUrl,
                                body = content,
                            )
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                                is EngineResult.Failure -> ""
                                is EngineResult.Success -> decodeAnalyzeRuleScalar(LegadoRuleExpressionDispatcher.firstScalarValue(rule, parsed.value).orEmpty())
                            }
                        }.getOrDefault("")
                    },
                    ruleStringListReader = { rule ->
                        runCatching {
                            val document = SourceDocument(
                                url = currentRuleBaseUrl,
                                body = currentRuleContent,
                            )
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                                is EngineResult.Failure -> emptyList()
                                is EngineResult.Success -> parsed.value
                            }
                        }.getOrDefault(emptyList())
                    },
                    ruleStringListReaderWithContent = { rule, content ->
                        runCatching {
                            val document = SourceDocument(
                                url = currentRuleBaseUrl,
                                body = content,
                            )
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                                is EngineResult.Failure -> emptyList()
                                is EngineResult.Success -> parsed.value
                            }
                        }.getOrDefault(emptyList())
                    },
                    ruleElementReader = { rule ->
                        val document = SourceDocument(url = currentRuleBaseUrl, body = currentRuleContent)
                        toRhinoRuleElementResult(document, rule, document.url)
                    },
                    ruleElementReaderWithContent = { rule, content ->
                        val document = SourceDocument(url = currentRuleBaseUrl, body = content)
                        toRhinoRuleElementResult(document, rule, document.url)
                    },
                    ruleElementsReader = { rule ->
                        val document = SourceDocument(url = currentRuleBaseUrl, body = currentRuleContent)
                        when (val parsed = LegadoRuleExpressionDispatcher.evaluateElementsWithCaptures(document, rule)) {
                            is EngineResult.Failure -> throw IllegalArgumentException(parsed.message, parsed.cause)
                            is EngineResult.Success -> toRhinoRuleElements(parsed.value, document.url)
                        }
                    },
                    ruleElementsReaderWithContent = { rule, content ->
                        val document = SourceDocument(url = currentRuleBaseUrl, body = content)
                        when (val parsed = LegadoRuleExpressionDispatcher.evaluateElementsWithCaptures(document, rule)) {
                            is EngineResult.Failure -> throw IllegalArgumentException(parsed.message, parsed.cause)
                            is EngineResult.Success -> toRhinoRuleElements(parsed.value, document.url)
                        }
                    },
                    contentWriter = { content -> currentRuleContent = content },
                    baseUrlWriter = { baseUrl -> if (!baseUrl.isNullOrBlank()) currentRuleBaseUrl = baseUrl },
                    fileStore = sourceFileCacheStore,
                    webViewUserAgent = webViewUserAgent,
                    analyzeRuleVariableReader = analyzeRuleVariables?.let { bridge -> { key -> bridge.get(key) } },
                    analyzeRuleVariableWriter = analyzeRuleVariables?.let { bridge -> { key, value -> bridge.put(key, value) } },
                )
                javaExtensions[source.id] = javaBridge
                scope["java"] = javaBridge
                if (analyzeRuleContext != null) {
                    scope["__badcatAnalyzeRule"] = analyzeRuleVariables!!
                    analyzeRuleContext.paraIndex?.let { scope["paraIndex"] = it }
                    analyzeRuleContext.paraData?.let { scope["paraData"] = it }
                    analyzeRuleContext.nextChapterUrl?.let { scope["nextChapterUrl"] = it }
                }
                scope["cookie"] = RhinoSourceCookieExtensions(
                    cookieReader = { url -> sourceCookieReader(source.id, url) },
                    cookieRemover = { url -> sourceCookieRemover(source.id, url) },
                    cookieWriter = { url, value -> sourceCookieWriter(source.id, url, value) },
                    cookieReplacer = { url, value -> sourceCookieReplacer(source.id, url, value) },
                )
                scope["source"] = sourceExtensions.computeIfAbsent(source.id) {
                    RhinoSourceLoginExtensions(source.id, sourceLoginSessionStore, sourceKeyValueStore, source.id)
                }
                scope["cache"] = cacheExtensions.computeIfAbsent(source.id) { RhinoSourceCacheExtensions(source.id, sourceKeyValueStore, sourceFileCacheStore) }
                val result = try {
                    withTimeout(timeoutMillis) {
                        // A tightly scoped compatibility shim exposes only the crypto classes
                        // required by legacy source rules; it does not restore general Packages access.
                        RhinoScriptEngine.evalSuspend(LEGADO_CRYPTO_COMPAT_JS, scope)
                        // jsLib declarations are installed once per source/library version.
                        // Re-evaluating top-level let/const declarations on every request
                        // would cause duplicate lexical declaration errors.
                        if (jsLibHash != null && sourceJsLibHashes[source.id] == null) {
                            RhinoScriptEngine.evalSuspend(RhinoRegexCompatibility.normalize(jsLib), scope)
                            sourceJsLibHashes[source.id] = jsLibHash
                        }
                        // Source mainJs initializes helper functions and globals once,
                        // after jsLib and before the first rule for this source.
                        if (mainJsHash != null && sourceMainJsHashes[source.id] == null) {
                            RhinoScriptEngine.evalSuspend(RhinoRegexCompatibility.normalize(mainJs), scope)
                            sourceMainJsHashes[source.id] = mainJsHash
                        }
                        val evaluationScript = analyzeRuleContext?.let {
                            wrapAnalyzeRuleScript(script, it)
                        } ?: script
                        RhinoScriptEngine.evalSuspend(RhinoRegexCompatibility.normalize(evaluationScript), scope)
                    }
                } finally {
                    // Request bindings must not leak into the persistent source scope.
                    bindings.keys.forEach(scope::delete)
                    if (analyzeRuleContext != null) {
                        scope.delete("__badcatAnalyzeRule")
                        scope.delete("paraIndex")
                        scope.delete("paraData")
                        scope.delete("nextChapterUrl")
                    }
                }
                when (result) {
                    null -> EngineResult.Success("")
                    is String -> EngineResult.Success(result)
                    is CharSequence -> EngineResult.Success(result.toString())
                    is Number, is Boolean -> EngineResult.Success(result.toString())
                    else -> arrayResultToHtml(result)?.let { EngineResult.Success(it) }
                        ?: EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Source JavaScript result must be a primitive value or a bounded array",
                        )
                }
            } catch (error: TimeoutCancellationException) {
                EngineResult.Failure(
                    EngineErrorCode.RULE_TIMEOUT,
                    "Source JavaScript exceeded the execution time limit",
                    error,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: IllegalArgumentException) {
                EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    error.message ?: "Unsupported JavaScript input or result",
                    error,
                )
            } catch (error: Exception) {
                EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    error.message ?: "Source JavaScript evaluation failed",
                    error,
                )
            }
        }
    }


    /**
     * Convert the known primitive BookChapter fields to their upstream JS types.
     * Unknown fields remain strings; invalid numeric/boolean values are not guessed.
     */
    private fun analyzeRuleObjectJson(
        values: Map<String, String>,
        gson: com.google.gson.Gson,
    ): String = gson.toJson(analyzeRuleObject(values))

    private fun analyzeRuleObject(values: Map<String, String>): Map<String, Any?> =
        values.mapValues { (key, value) ->
            when (key) {
                "index" -> value.toIntOrNull() ?: value
                "start", "end" -> value.toLongOrNull() ?: value
                "isVolume", "isVip", "isPay" -> value.toBooleanStrictOrNull() ?: value
                else -> value
            }
        }

    private fun wrapAnalyzeRuleScript(
        script: String,
        context: SourceAnalyzeRuleContext,
    ): String {
        val gson = com.google.gson.Gson()
        val book = analyzeRuleObjectJson(context.book, gson)
        val chapter = analyzeRuleObjectJson(context.chapter, gson)
        val chapters = gson.toJson(context.chapters.map(::analyzeRuleObject))
        val infoMap = gson.toJson(context.infoMap)
        val scriptJson = gson.toJson(script)
        return """
            (function(book, chapter, chapters, infoMap, host, java) {
                function bindBookVariables(target) {
                    if (!target) return target;
                    target.putVariable = function(key, value) {
                        return host.putBookVariable(String(key), String(value));
                    };
                    target.getVariable = function(key) {
                        return host.getBookVariable(String(key));
                    };
                    target.putCustomVariable = function(value) {
                        return host.putBookVariable('custom', String(value));
                    };
                    target.getCustomVariable = function() {
                        return host.getBookVariable('custom');
                    };
                    target.getKindList = function() {
                        var result = [];
                        if (target.wordCount && String(target.wordCount).trim()) {
                            result.push(String(target.wordCount).trim());
                        }
                        if (target.kind) {
                            result = result.concat(String(target.kind).split(/[,\n]+/)
                                .map(function(item) { return item.trim(); })
                                .filter(function(item) { return item.length > 0; }));
                        }
                        return result;
                    };
                    return target;
                }
                function bindChapterVariables(target) {
                    if (!target) return target;
                    target.putVariable = function(key, value) {
                        return host.putChapterVariable(String(target.url || ''), String(key), String(value));
                    };
                    target.getVariable = function(key) {
                        return host.getChapterVariable(String(target.url || ''), String(key));
                    };
                    target.primaryStr = function() {
                        return host.chapterPrimaryString(String(target.url || ''));
                    };
                    target.getAbsoluteURL = function() {
                        return host.chapterAbsoluteUrl(
                            String(target.url || ''),
                            String(target.title || ''),
                            String(target.baseUrl || ''),
                            target.isVolume === true
                        );
                    };
                    target.getFileName = function(suffix) {
                        return host.chapterFileName(
                            Number(target.index || 0),
                            String(target.title || ''),
                            suffix == null ? 'nb' : String(suffix)
                        );
                    };
                    target.getFontName = function() {
                        return host.chapterFontName(
                            Number(target.index || 0),
                            String(target.title || '')
                        );
                    };
                    target.getDisplayTitle = function() {
                        var value = target.displayTitle == null ? target.title : target.displayTitle;
                        return String(value || '').replace(new RegExp(String.fromCharCode(13) + '|' + String.fromCharCode(10), 'g'), '');
                    };
                    return target;
                }
                book = bindBookVariables(book);
                chapter = bindChapterVariables(chapter);
                for (var i = 0; i < chapters.length; i++) bindChapterVariables(chapters[i]);
                return eval(${scriptJson});
            })(
                ${book},
                ${chapter},
                ${chapters},
                ${infoMap},
                __badcatAnalyzeRule,
                java
            );
        """.trimIndent()
    }

    /**
     * Eagerly install jsLib and mainJs even when the current stage uses only
     * declarative CSS/XPath/JSONPath rules and therefore has no @js field.
     * evaluate() caches both libraries per source and resets them when edited.
     */
    override suspend fun initialize(source: BookSource): EngineResult<Unit> =
        when (val result = evaluate(source, "void 0;")) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> EngineResult.Success(Unit)
        }

    override suspend fun getString(source: BookSource, key: String): EngineResult<String?> {
        if (key.isBlank() || key.length > MAX_VARIABLE_KEY_CHARS) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Source variable key is blank or too long")
        }
        return sourceLocks.computeIfAbsent(source.id) { Mutex() }.withLock {
            EngineResult.Success(sourceKeyValueStore.get(source.id, key))
        }
    }

    override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
        if (key.isBlank() || key.length > MAX_VARIABLE_KEY_CHARS || value.length > MAX_VARIABLE_VALUE_CHARS) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Source variable key or value exceeds the configured limit")
        }
        return sourceLocks.computeIfAbsent(source.id) { Mutex() }.withLock {
            sourceKeyValueStore.put(source.id, key, value)
            EngineResult.Success(Unit)
        }
    }

    /**
     * Drop source-level globals after a source is replaced or removed.
     *
     * This uses the same per-source mutex as evaluate(), so a source cannot
     * recreate or mutate its global scope while that scope is being cleared.
     */
    suspend fun clearSourceState(sourceId: String) {
        if (sourceId.isBlank()) return
        sourceLocks.computeIfAbsent(sourceId) { Mutex() }.withLock {
            sourceScopes.remove(sourceId)
            sourceGlobals.remove(sourceId)
            sourceJsLibHashes.remove(sourceId)
            sourceMainJsHashes.remove(sourceId)
            ScriptBindings.removeSharedGlobalStates(GLOBAL_KEY_PREFIX + sourceId)
            javaExtensions.remove(sourceId)
            sourceExtensions.remove(sourceId)
            cacheExtensions.remove(sourceId)?.clear()
            sourceKeyValueStore.clearSource(sourceId)
            sourceFileCacheStore.clearSource(sourceId)
            sourceLoginSessionStore.clearSource(sourceId)
        }
    }

    private companion object {
        fun arrayResultToHtml(value: Any?): String? {
            val values = when (value) {
                is Iterable<*> -> value.toList()
                is Array<*> -> value.toList()
                is org.htmlunit.corejs.javascript.Scriptable -> {
                    val length = (org.htmlunit.corejs.javascript.ScriptableObject.getProperty(value, "length") as? Number)
                        ?.toInt() ?: return null
                    require(length in 0..MAX_SCRIPT_RESULT_ITEMS) {
                        "Source JavaScript array result exceeds the item limit"
                    }
                    (0 until length).map { index ->
                        org.htmlunit.corejs.javascript.ScriptableObject.getProperty(value, index.toString())
                    }
                }
                else -> return null
            }
            require(values.size <= MAX_SCRIPT_RESULT_ITEMS) {
                "Source JavaScript array result exceeds the item limit"
            }
            // Legado TOC rules commonly return [{title, url}, ...] from
            // @js chapterList scripts. Preserve those objects as JSON so the
            // downstream JSONPath field rules can read title/url; calling
            // NativeObject.toString() here would collapse every row to
            // "[object Object]" and silently produce an empty chapter list.
            if (values.isNotEmpty() && values.all { item ->
                    item is org.htmlunit.corejs.javascript.Scriptable &&
                        (org.htmlunit.corejs.javascript.ScriptableObject.getProperty(item, "length") as? Number) == null
                }
            ) {
                val array = JsonArray()
                values.forEach { item -> array.add(scriptableObjectToJson(item as org.htmlunit.corejs.javascript.Scriptable, 0)) }
                return array.toString()
            }
            return values.joinToString("\n") { item ->
                when (item) {
                    null -> ""
                    is String, is CharSequence, is Number, is Boolean -> item.toString()
                    else -> item.toString()
                }
            }
        }

        private fun scriptableObjectToJson(
            value: org.htmlunit.corejs.javascript.Scriptable,
            depth: Int,
        ): JsonObject {
            require(depth <= MAX_SCRIPT_RESULT_JSON_DEPTH) { "Source JavaScript object result is too deeply nested" }
            val ids = value.ids
            require(ids.size <= MAX_SCRIPT_RESULT_OBJECT_PROPERTIES) {
                "Source JavaScript object result has too many properties"
            }
            return JsonObject().apply {
                ids.forEach { rawKey ->
                    val key = rawKey.toString()
                    val item = org.htmlunit.corejs.javascript.ScriptableObject.getProperty(value, key)
                    add(key, scriptableValueToJson(item, depth + 1))
                }
            }
        }

        private fun scriptableValueToJson(value: Any?, depth: Int): JsonElement {
            require(depth <= MAX_SCRIPT_RESULT_JSON_DEPTH) { "Source JavaScript object result is too deeply nested" }
            return when (value) {
                null -> JsonNull.INSTANCE
                is String, is CharSequence -> JsonPrimitive(value.toString())
                is Number -> JsonPrimitive(value)
                is Boolean -> JsonPrimitive(value)
                is org.htmlunit.corejs.javascript.Scriptable -> {
                    val length = (org.htmlunit.corejs.javascript.ScriptableObject.getProperty(value, "length") as? Number)?.toInt()
                    if (length != null) {
                        require(length in 0..MAX_SCRIPT_RESULT_ITEMS) { "Source JavaScript array property exceeds the item limit" }
                        JsonArray().apply {
                            for (index in 0 until length) {
                                add(scriptableValueToJson(
                                    org.htmlunit.corejs.javascript.ScriptableObject.getProperty(value, index.toString()),
                                    depth + 1,
                                ))
                            }
                        }
                    } else {
                        scriptableObjectToJson(value, depth + 1)
                    }
                }
                else -> JsonPrimitive(value.toString())
            }
        }

        const val MAX_SCRIPT_RESULT_ITEMS = 1_000
        const val MAX_SCRIPT_RESULT_OBJECT_PROPERTIES = 256
        const val MAX_SCRIPT_RESULT_JSON_DEPTH = 8
        const val DEFAULT_TIMEOUT_MILLIS = 15_000L
        const val MAX_TIMEOUT_MILLIS = 30_000L
        const val MAX_SCRIPT_CHARS = 128 * 1024
        const val MAX_BINDINGS = 32
        const val MAX_BINDING_VALUE_CHARS = 64 * 1024
        const val MAX_TOTAL_BINDING_CHARS = 128 * 1024
        const val MAX_TOTAL_SCRIPT_CHARS = 256 * 1024
        const val MAX_VARIABLE_KEY_CHARS = 256
        const val MAX_VARIABLE_VALUE_CHARS = 16 * 1024
        private val LEGADO_CRYPTO_COMPAT_JS = """
            Packages = {
              java: {
                lang: {},
                util: {
                  Base64: {
                    getDecoder: function() {
                      return { decode: function(value) { return java.base64DecodeBytes(String(value)); } };
                    },
                    getEncoder: function() {
                      return { encodeToString: function(value) { return java.base64Encode(java.utf8Decode(value)); } };
                    }
                  },
                  Arrays: {
                    copyOfRange: function(value, from, to) { return java.copyByteRange(value, from, to); }
                  }
                }
              },
              javax: {
                  crypto: {
                    spec: {
                      SecretKeySpec: function(bytes, algorithm) {
                        if (String(algorithm) !== 'AES') throw new Error('Only AES SecretKeySpec is supported');
                        this.bytes = bytes;
                        this.algorithm = 'AES';
                      },
                      IvParameterSpec: function(bytes) {
                        this.bytes = bytes;
                      }
                    },
                    Cipher: {
                      ENCRYPT_MODE: 1,
                      DECRYPT_MODE: 2,
                      getInstance: function(transformation) {
                        if (String(transformation) !== 'AES/CBC/PKCS5Padding') {
                          throw new Error('Only AES/CBC/PKCS5Padding is supported');
                        }
                        return {
                          mode: 0,
                          key: null,
                          iv: null,
                          init: function(mode, key, iv) {
                            if (mode !== 1 && mode !== 2) throw new Error('Unsupported AES operation');
                            if (!key || key.algorithm !== 'AES' || !iv) throw new Error('Invalid AES key or IV');
                            this.mode = mode;
                            this.key = key;
                            this.iv = iv;
                          },
                          doFinal: function(data) {
                            if (!this.key || !this.iv) throw new Error('AES cipher is not initialized');
                            var output = java.aesCrypt(data, this.key.bytes, this.iv.bytes, this.mode);
                            return { toString: function() { return java.utf8Decode(output); } };
                          }
                        };
                      }
                    }
                  }
                }
            };
            JavaImporter = function() {
              this.importPackage = function() {
                for (var i = 0; i < arguments.length; i++) {
                  var pkg = arguments[i];
                  if (pkg) {
                    for (var name in pkg) this[name] = pkg[name];
                  }
                }
              };
            };
            String.prototype.getBytes = function() { return java.utf8Encode(String(this)); };
        """.trimIndent()

        const val GLOBAL_KEY_PREFIX = "badcat-source:"
        val BINDING_NAME = Regex("[A-Za-z_$][A-Za-z0-9_$]{0,63}")
        val sourceScopes = ConcurrentHashMap<String, ScriptBindings>()
        val sourceGlobals = ConcurrentHashMap<String, com.script.SharedGlobalStateHandle>()
        val sourceLocks = ConcurrentHashMap<String, Mutex>()
        val sourceJsLibHashes = ConcurrentHashMap<String, String>()
        val sourceMainJsHashes = ConcurrentHashMap<String, String>()

        fun scriptHash(script: String): String =
            java.security.MessageDigest.getInstance("SHA-256")
                .digest(script.toByteArray(Charsets.UTF_8))
                .joinToString("") { byte -> "%02x".format(byte) }
    }
}


private fun decodeAnalyzeRuleScalar(value: String): String =
    if ('&' in value) StringEscapeUtils.unescapeHtml4(value) else value
