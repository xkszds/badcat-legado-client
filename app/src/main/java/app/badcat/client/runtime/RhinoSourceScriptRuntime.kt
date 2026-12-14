package app.badcat.client.runtime


import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.LegadoRuleExpressionDispatcher
import app.badcat.engine.LegadoLoginUiV2
import app.badcat.engine.LegadoEmbeddedScriptEvaluator
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import app.badcat.engine.SourceDocument
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.SourceRequestFactory
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.google.gson.JsonParser
import com.script.ScriptBindings
import com.script.rhino.RhinoScriptEngine
import org.htmlunit.corejs.javascript.Context
import org.htmlunit.corejs.javascript.NativeArray
import org.htmlunit.corejs.javascript.NativeJSON
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.ScriptableObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException

private fun sourceConnectFailureResponse(baseUrl: String, url: String, error: Exception): SourceHttpResponse {
    val resolvedUrl = runCatching { app.badcat.engine.WebUrlResolver.resolve(baseUrl, url) }.getOrDefault(url)
    return SourceHttpResponse(
        statusCode = 200,
        finalUrl = resolvedUrl,
        body = error.stackTraceToString(),
        statusMessage = "OK",
    )
}

internal const val REMOTE_JS_LIB_CACHE_NAMESPACE = "__legado_shared_jslib__"

internal fun remoteJsLibCacheKey(url: String): String = MessageDigest.getInstance("MD5")
    .digest(url.toByteArray(Charsets.UTF_8))
    .joinToString("") { "%02x".format(it.toInt() and 0xff) }

private fun parseRemoteSourceJsLibUrls(jsLib: String): List<String>? {
    val root = runCatching { JsonParser.parseString(jsLib) }
        .getOrNull()
        ?.takeIf { it.isJsonObject }
        ?: return null
    return root.asJsonObject.entrySet().mapNotNull { entry ->
        val value = entry.value
        if (value.isJsonNull) return@mapNotNull null
        if (!value.isJsonPrimitive) return null
        value.asString.takeIf {
            it.startsWith("http://", ignoreCase = true) ||
                it.startsWith("https://", ignoreCase = true)
        }
    }
}

private data class CompletedRhinoEvaluation(val value: Any?)
private object RhinoEvaluationTimedOut

private fun findCancellationCause(error: Throwable): CancellationException? {
    val seen = java.util.Collections.newSetFromMap(
        java.util.IdentityHashMap<Throwable, Boolean>(),
    )
    var current: Throwable? = error
    while (current != null && seen.add(current)) {
        if (current is CancellationException) return current
        current = current.cause
    }
    return null
}

private fun findTimeoutCancellationCause(error: Throwable): TimeoutCancellationException? {
    val seen = java.util.Collections.newSetFromMap(
        java.util.IdentityHashMap<Throwable, Boolean>(),
    )
    var current: Throwable? = error
    while (current != null && seen.add(current)) {
        if (current is TimeoutCancellationException) return current
        current = current.cause
    }
    return null
}

private fun findRhinoHostFailure(error: Throwable): RhinoHostFailure? {
    val seen = java.util.Collections.newSetFromMap(
        java.util.IdentityHashMap<Throwable, Boolean>(),
    )
    var current: Throwable? = error
    while (current != null && seen.add(current)) {
        if (current is RhinoHostFailure) return current
        current = current.cause
    }
    return null
}

/**
 * Android host adapter for bounded source JavaScript.
 *
 * The host keeps an isolated Rhino global per source and exposes only a small
 * allow-listed java helper (source HTTP, string state, digest, Base64, URL encoding,
 * Legado-relative app-cache file/archive helpers and source-scoped cookie operations). It never
 * exposes Java package reflection, Android Context, arbitrary filesystem/network, WebView or process APIs.
 */
class RhinoSourceScriptRuntime(
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val sourceKeyValueStore: SourceScriptKeyValueStore = InMemorySourceScriptKeyValueStore,
    private val sourceFileCacheStore: SourceScriptFileCacheStore = InMemorySourceScriptFileCacheStore,
    private val sourceLoginSessionStore: SourceLoginSessionStore = InMemorySourceLoginSessionStore,
    private val sourceConcurrentRateUpdater: (sourceKey: String, concurrentRate: String) -> Unit =
        { key, rate -> LegadoConcurrentRateLimiter.updateConcurrentRate(key, rate) },
    private val sourceCookieReader: (sourceId: String, url: String) -> String = { _, _ -> "" },
    private val sourceCookieRemover: (sourceId: String, url: String) -> Unit = { _, _ ->
        throw UnsupportedOperationException("cookie.removeCookie is not connected to the source cookie jar")
    },
    private val sourceCookieWriter: (sourceId: String, url: String, cookie: String) -> Unit = { _, _, _ ->
        throw UnsupportedOperationException("cookie.setCookie is not connected to the source cookie jar")
    },
    private val sourceCookieReplacer: (sourceId: String, url: String, cookie: String) -> Unit = { _, _, _ ->
        throw UnsupportedOperationException("cookie.replaceCookie is not connected to the source cookie jar")
    },
    private val sourceAjax: suspend (source: BookSource, baseUrl: String, urlAndOptions: String) -> String = { _, _, _ -> throw UnsupportedOperationException("java.ajax is not connected to the source HTTP transport") },
    private val sourceGet: suspend (source: BookSource, baseUrl: String, url: String, headers: Map<String, String>) -> SourceHttpResponse = { _, _, _, _ -> throw UnsupportedOperationException("java.get is not connected to the source HTTP transport") },
    private val sourceHttpRequest: suspend (source: BookSource, baseUrl: String, method: String, url: String, body: String?, headers: Map<String, String>) -> SourceHttpResponse = { source, baseUrl, method, url, body, headers ->
        if (method.equals("GET", true) && body == null) sourceGet(source, baseUrl, url, headers)
        else throw UnsupportedOperationException("java.$method is not connected to the source HTTP transport")
    },
    private val sourceHttpRequestWithTimeout: suspend (
        source: BookSource,
        baseUrl: String,
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>,
        timeoutMillis: Long,
    ) -> SourceHttpResponse = { source, baseUrl, method, url, body, headers, _ ->
        sourceHttpRequest(source, baseUrl, method, url, body, headers)
    },
    private val sourceHttpRequestWithHeaderOverride: suspend (source: BookSource, baseUrl: String, url: String, headers: Map<String, String>) -> SourceHttpResponse = { _, _, _, _ ->
        throw UnsupportedOperationException("java.connect headerMapF override is not connected to the source HTTP transport")
    },
    private val sourceConnectRequest: suspend (source: BookSource, baseUrl: String, url: String) -> SourceHttpResponse = { _, _, _ ->
        throw UnsupportedOperationException("java.connect AnalyzeUrl request is not connected to the source HTTP transport")
    },
    private val sourceConnectRequestWithHeaders: suspend (
        source: BookSource,
        baseUrl: String,
        url: String,
        sourceHeaders: Map<String, String>?,
    ) -> SourceHttpResponse = { source, baseUrl, url, _ ->
        sourceConnectRequest(source, baseUrl, url)
    },
    private val sourceConnectAnalyzeUrl: suspend (
        source: BookSource,
        ruleUrl: String,
        evaluator: LegadoEmbeddedScriptEvaluator,
        headerMapOverride: Map<String, String>?,
    ) -> EngineResult<SourceHttpResponse> = { source, ruleUrl, evaluator, headerMapOverride ->
        if (headerMapOverride != null) {
            EngineResult.Success(sourceHttpRequestWithHeaderOverride(source, source.baseUrl, ruleUrl, headerMapOverride))
        } else {
            when (val headers = evaluator.evaluateSourceHeaders(source)) {
                is EngineResult.Failure -> headers
                is EngineResult.Success ->
                    EngineResult.Success(sourceConnectRequestWithHeaders(source, source.baseUrl, ruleUrl, headers.value))
            }
        }
    },
    private val webViewUserAgent: String = RhinoSafeSourceJavaExtensions.DEFAULT_WEBVIEW_USER_AGENT,
    private val sourceAjaxHostCall: ((source: BookSource, baseUrl: String, urlAndOptions: String, evaluateNested: (script: String, result: String) -> Any?, executeTransport: (request: suspend () -> SourceHttpResponse) -> SourceHttpResponse) -> String)? = null,
    private val onSourceEvaluationLockRequested: (String) -> Unit = {},
    private val sourceLocalFileStore: SourceScriptLocalFileStore = InMemorySourceScriptLocalFileStore(),
    private val remoteJsLibFileCacheStore: SourceScriptFileCacheStore = sourceFileCacheStore,
    private val isMainThreadProvider: () -> Boolean = { Thread.currentThread().name == "main" },
    private val androidIdProvider: () -> String = { "null" },
    private val sourceHostCapabilities: RhinoSourceHostCapabilities = UnavailableRhinoSourceHostCapabilities,
    private val sourceHostCapabilitiesProvider: (BookSource) -> RhinoSourceHostCapabilities = { sourceHostCapabilities },
) : SourceScriptRuntime {
    private val javaExtensions = ConcurrentHashMap<String, RhinoSafeSourceJavaExtensions>()
    private val sharedJsScopeManager by lazy {
        RhinoSharedJsScopeManager(
            cryptoJsTextProvider = { sourceLocalFileStore.readAsset("scripts/cryptojs.min.js") },
            remoteJsLibCacheStore = remoteJsLibFileCacheStore,
            compatibilityScript = LEGADO_CRYPTO_COMPAT_JS,
        )
    }

    private val sourceExtensions = ConcurrentHashMap<String, RhinoSourceLoginExtensions>()
    private val cacheExtensions = ConcurrentHashMap<String, RhinoSourceCacheExtensions>()

    init {
        require(timeoutMillis in 1L..MAX_TIMEOUT_MILLIS)
    }

    override suspend fun evaluate(
        source: BookSource,
        script: String,
        bindings: Map<String, String>,
    ): EngineResult<String> = evaluateInternal(source, script, bindings.mapValues { it.value })

    override suspend fun evaluateSourceHeaderScript(source: BookSource, script: String): EngineResult<String> =
        evaluateInternal(
            source,
            script,
            // BaseSource.getHeaderMap() calls ordinary evalJS(js). The result/book/chapter
            // bindings belong to the separate login-UI configureScriptBindings() path.
            mapOf("baseUrl" to source.baseUrl),
            serializeObjectResult = true,
            freshScriptBindings = true,
        )

    override suspend fun evaluateAnalyzeUrl(
        source: BookSource,
        script: String,
        key: String?,
        page: Int?,
        result: String?,
        baseUrl: String,
    ): EngineResult<String> = evaluateInternal(
        source,
        script,
        mapOf(
            "key" to key,
            "page" to page,
            "result" to result,
            "baseUrl" to baseUrl,
            "sourceUrl" to source.id,
            "sourceId" to source.id,
            "sourceName" to source.name,
        ),
    )

    private suspend fun evaluateInternal(
        source: BookSource,
        script: String,
        bindings: Map<String, Any?>,
        serializeObjectResult: Boolean = false,
        freshScriptBindings: Boolean = false,
    ): EngineResult<String> = withContext(Dispatchers.IO) {
        onSourceEvaluationLockRequested(source.id)
        sourceLocks.computeIfAbsent(source.id) { Mutex() }.withLock {
            try {
                require(script.isNotBlank()) { "Source JavaScript must not be blank" }
                require(script.length <= MAX_SCRIPT_CHARS) { "Source JavaScript exceeds the size limit" }
                require(bindings.size <= MAX_BINDINGS) { "Too many source JavaScript bindings" }
                require(bindings.keys.all(BINDING_NAME::matches)) { "Invalid source JavaScript binding name" }
                require(bindings.values.all { value ->
                    value == null || value is String || value is Number || value is Boolean ||
                        (value is Map<*, *> && value.all { (key, item) -> key is String && item is String })
                }) { "Source JavaScript bindings must be primitives or string maps" }
                val bindingStrings = bindings.values.flatMap { value ->
                    when (value) {
                        is String -> listOf(value)
                        is Map<*, *> -> value.entries.flatMap { listOf(it.key as String, it.value as String) }
                        else -> emptyList()
                    }
                }
                require(bindingStrings.all { it.length <= MAX_BINDING_VALUE_CHARS }) {
                    "Source JavaScript binding exceeds the size limit"
                }
                require(bindingStrings.sumOf { it.length } <= MAX_TOTAL_BINDING_CHARS) {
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
                val previousNestedJsLibHash = sourceNestedJsLibHashes[source.id]
                if ((previousJsLibHash != null && previousJsLibHash != jsLibHash) ||
                    (previousMainJsHash != null && previousMainJsHash != mainJsHash) ||
                    (previousNestedJsLibHash != null && previousNestedJsLibHash != jsLibHash.orEmpty())
                ) {
                    // A source may be edited in place. Reset its old global scope so
                    // top-level let/const declarations from the previous library do not collide.
                    sourceScopes.remove(source.id)
                    sourceNestedSharedScopes.remove(source.id)
                    sourceNestedJsLibHashes.remove(source.id)
                    sourceGlobals.remove(source.id)
                    ScriptBindings.removeSharedGlobalStates(GLOBAL_KEY_PREFIX + source.id)
                    sourceJsLibHashes.remove(source.id)
                    sourceMainJsHashes.remove(source.id)
                }

                // AnalyzeUrl.evalJS creates a fresh ScriptBindings for every URL/body
                // script and chains it to the source jsLib scope. Create that shared
                // scope first so the source shared-global object inherits its library.
                val nestedSharedHash = jsLibHash.orEmpty()
                // Create the parent scope synchronously, but initialize crypto/jsLib
                // inside the owning evaluation timeout below.
                val nestedSharedScope = sourceNestedSharedScopes.computeIfAbsent(source.id) {
                    ScriptBindings().apply {
                        chainTo(RhinoScriptEngine.newStandardTopLevel())
                    }
                }
                val sourceSharedGlobal = sourceGlobals.computeIfAbsent(source.id) {
                    ScriptBindings.getSharedGlobalStateHandle(GLOBAL_KEY_PREFIX + it)
                }
                // Keep the caller's rule scope persistent, but chain it to the same
                // source/jsLib shared layer used by the per-stage child scopes.
                val scope = if (freshScriptBindings) {
                    // BaseSource.evalJS() builds a new binding scope for each call and
                    // chains it only to the source shared jsLib/crypto scope.
                    ScriptBindings().apply {
                        chainTo(nestedSharedScope, sourceSharedGlobal)
                    }
                } else {
                    sourceScopes.computeIfAbsent(source.id) {
                        ScriptBindings().apply {
                            chainTo(nestedSharedScope, sourceSharedGlobal)
                        }
                    }
                }
                bindings.forEach { (name, value) ->
                    // Legado AnalyzeUrl binds page as an integer, not a string.
                    // Keep arithmetic such as page + 1 numeric in embedded URL scripts.
                    scope[name] = if (name == "page" && value is String) value.toIntOrNull() ?: value else value
                }
                // Common, low-risk Legado helpers are exposed through a narrow
                // source-scoped bridge. This shadows Rhino's package namespace;
                // untrusted rules still cannot reach java.lang or Android APIs.
                var currentRuleContent = bindings["result"]?.toString().orEmpty()
                var currentRuleBaseUrl = bindings["baseUrl"]?.toString()?.takeIf(String::isNotBlank) ?: source.baseUrl
                val timedResult = try {
                    withTimeoutOrNull(timeoutMillis) {
                        if (sourceNestedJsLibHashes[source.id] != nestedSharedHash) {
                            try {
                                RhinoScriptEngine.evalSuspend(LEGADO_CRYPTO_COMPAT_JS, nestedSharedScope)
                                if (jsLibHash != null) {
                                    val remoteJsLibUrls = parseRemoteSourceJsLibUrls(jsLib)
                                    if (remoteJsLibUrls == null) {
                                        RhinoScriptEngine.evalSuspend(
                                            RhinoRegexCompatibility.normalize(jsLib),
                                            nestedSharedScope,
                                        )
                                    } else {
                                        remoteJsLibUrls.forEach { remoteUrl ->
                                            val remoteScript = loadRemoteSourceJsLib(source, remoteUrl)
                                            RhinoScriptEngine.evalSuspend(
                                                RhinoRegexCompatibility.normalize(remoteScript),
                                                nestedSharedScope,
                                            )
                                        }
                                    }
                                }
                                sourceNestedJsLibHashes[source.id] = nestedSharedHash
                            } catch (error: Exception) {
                                // A partially initialized library scope must never be reused.
                                sourceScopes.remove(source.id)
                                sourceNestedSharedScopes.remove(source.id)
                                sourceNestedJsLibHashes.remove(source.id)
                                sourceGlobals.remove(source.id)
                                ScriptBindings.removeSharedGlobalStates(GLOBAL_KEY_PREFIX + source.id)
                                sourceJsLibHashes.remove(source.id)
                                sourceMainJsHashes.remove(source.id)
                                throw error
                            }
                        }
                        val evaluationJob = currentCoroutineContext()[Job]
                        val httpBridge = RhinoSyncHttpBridge(
                            evaluationJob ?: error("Rhino source evaluation requires an owning Job"),
                        )
                        lateinit var connectJavaBridge: RhinoSafeSourceJavaExtensions
                        lateinit var connectCookieBridge: RhinoSourceCookieExtensions
                        lateinit var connectSourceBridge: RhinoSourceLoginExtensions
                        lateinit var connectCacheBridge: RhinoSourceCacheExtensions

                        fun evaluateAnalyzeUrlNested(
                            nestedScript: String,
                            key: String?,
                            page: Int?,
                            result: String?,
                            baseUrl: String,
                        ): EngineResult<Any?> {
                            return try {
                                require(nestedScript.isNotBlank()) { "AnalyzeUrl JavaScript must not be blank" }
                                require(nestedScript.length <= MAX_SCRIPT_CHARS) {
                                    "AnalyzeUrl JavaScript exceeds the size limit"
                                }
                                val childScope = ScriptBindings().apply {
                                    chainTo(nestedSharedScope, sourceSharedGlobal)
                                }
                                linkedSetOf("speakText", "speakSpeed").forEach { name ->
                                    if (scope.has(name, scope)) childScope[name] = scope.get(name, scope)
                                }
                                // java.connect creates a fresh AnalyzeUrl without ruleData.
                                childScope["book"] = null
                                childScope["infoMap"] = emptyMap<String, Any?>()
                                childScope["java"] = connectJavaBridge
                                childScope["source"] = connectSourceBridge
                                childScope["sourceApi"] = connectSourceBridge
                                childScope["cookie"] = connectCookieBridge
                                childScope["cache"] = connectCacheBridge
                                childScope["baseUrl"] = baseUrl
                                childScope["key"] = key
                                childScope["page"] = page
                                childScope["result"] = result
                                childScope["sourceUrl"] = source.id
                                childScope["sourceId"] = source.id
                                childScope["sourceName"] = source.name
                                val rawValue = RhinoScriptEngine.evalNested(
                                    RhinoRegexCompatibility.normalize(nestedScript),
                                    childScope,
                                )
                                val unwrapped = RhinoScriptEngine.unwrapReturnValue(rawValue)
                                val normalized = if (unwrapped is Scriptable) {
                                    val context = Context.getCurrentContext()
                                        ?: error("AnalyzeUrl script evaluation requires the active Rhino context")
                                    RhinoScriptEngine.unwrapReturnValue(
                                        NativeJSON.stringify(context, childScope, unwrapped, null, null),
                                    )
                                } else {
                                    unwrapped
                                }
                                EngineResult.Success(normalized)
                            } catch (error: Exception) {
                                findCancellationCause(error)?.let { throw it }
                                val hostFailure = findRhinoHostFailure(error)
                                if (hostFailure != null) {
                                    EngineResult.Failure(
                                        hostFailure.code,
                                        hostFailure.message ?: "AnalyzeUrl host helper failed",
                                        hostFailure,
                                    )
                                } else {
                                    EngineResult.Failure(
                                        EngineErrorCode.UNSUPPORTED_RULE,
                                        error.message ?: "AnalyzeUrl JavaScript failed",
                                        error,
                                    )
                                }
                            }
                        }

                        fun extractBaseSourceInlineJs(rule: String?): String? {
                            val text = rule?.trim().orEmpty()
                            if (text.isBlank()) return null
                            val match = Regex(
                                "<js>([\\s\\S]*?)</js>|@js:([\\s\\S]*)",
                                RegexOption.IGNORE_CASE,
                            ).matchEntire(text) ?: return null
                            return (match.groupValues[1].ifEmpty { match.groupValues[2] }).trim()
                        }

                        fun getBaseSourceLoginJs(): String? {
                            val raw = source.loginUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
                            return extractBaseSourceInlineJs(raw) ?: raw
                        }

                        fun createBaseSourceLoginScope(includeLoginDefaults: Boolean): ScriptBindings =
                            ScriptBindings().apply {
                                chainTo(nestedSharedScope, sourceSharedGlobal)
                                this["java"] = connectJavaBridge
                                this["source"] = connectSourceBridge
                                this["sourceApi"] = connectSourceBridge
                                this["baseUrl"] = source.baseUrl
                                this["cookie"] = connectCookieBridge
                                this["cache"] = connectCacheBridge
                                if (includeLoginDefaults) {
                                    this["result"] = linkedMapOf<String, String>()
                                    this["book"] = null
                                    this["chapter"] = null
                                }
                            }

                        fun evaluateLegacyLoginUiDefaults(): MutableMap<String, String?> {
                            val loginUiRule = source.loginUi?.trim()?.takeIf { it.isNotBlank() }
                                ?: return sortedMapOf()
                            val loginUiJs = extractBaseSourceInlineJs(loginUiRule)
                            val loginUiJson = if (loginUiJs != null) {
                                val loginJs = getBaseSourceLoginJs().orEmpty()
                                val script = listOf(loginJs, loginUiJs).filter { it.isNotBlank() }.joinToString("\n")
                                val childScope = createBaseSourceLoginScope(includeLoginDefaults = true)
                                val rawValue = RhinoScriptEngine.evalNested(
                                    RhinoRegexCompatibility.normalize(script),
                                    childScope,
                                )
                                val unwrapped = RhinoScriptEngine.unwrapReturnValue(rawValue)
                                if (unwrapped is Scriptable) {
                                    val context = Context.getCurrentContext()
                                        ?: error("Login UI default evaluation requires the active Rhino context")
                                    RhinoScriptEngine.unwrapReturnValue(
                                        NativeJSON.stringify(context, childScope, unwrapped, null, null),
                                    ) as? String ?: ""
                                } else {
                                    unwrapped?.toString().orEmpty()
                                }
                            } else {
                                loginUiRule
                            }
                            val rows = runCatching {
                                JsonParser.parseString(loginUiJson).takeIf { it.isJsonArray }?.asJsonArray
                            }.getOrNull() ?: return sortedMapOf()
                            return sortedMapOf<String, String?>().apply {
                                rows.forEach { row ->
                                    if (!row.isJsonObject) return@forEach
                                    val obj = row.asJsonObject
                                    if (obj.get("type")?.let { !it.isJsonNull && it.asString == "button" } == true) {
                                        return@forEach
                                    }
                                    val nameValue = obj.get("name") ?: return@forEach
                                    val name = if (nameValue.isJsonPrimitive) nameValue.asString else nameValue.toString()
                                    val defaultValue = obj.get("default")
                                    this[name] = when {
                                        defaultValue == null || defaultValue.isJsonNull -> ""
                                        defaultValue.isJsonPrimitive -> defaultValue.asString
                                        else -> defaultValue.toString()
                                    }
                                }
                            }
                        }

                        fun runBaseSourceLogin() {
                            val loginJs = getBaseSourceLoginJs()?.takeIf { it.isNotBlank() } ?: return
                            val script = "$loginJs\nif(typeof login=='function'){login.apply(this);}else{throw('Function login not implements!!!')}"
                            RhinoScriptEngine.evalNested(
                                RhinoRegexCompatibility.normalize(script),
                                createBaseSourceLoginScope(includeLoginDefaults = false),
                            )
                        }

                        fun evaluateBaseSourceHeaderRules(): Map<String, String> {
                            val dynamicHeaderScript = SourceRequestFactory.extractSourceHeaderScript(source.header)
                                ?: return SourceRequestFactory.parseSourceHeaders(source.header)
                            return try {
                                val headerScope = createBaseSourceLoginScope(includeLoginDefaults = false)
                                val headerValue = RhinoScriptEngine.evalNested(
                                    RhinoRegexCompatibility.normalize(dynamicHeaderScript),
                                    headerScope,
                                )
                                val headerJson = when (headerValue) {
                                    is Scriptable -> {
                                        val context = Context.getCurrentContext()
                                            ?: error("BaseSource header evaluation requires the active Rhino context")
                                        RhinoScriptEngine.unwrapReturnValue(
                                            NativeJSON.stringify(context, headerScope, headerValue, null, null),
                                        ) as? String ?: ""
                                    }
                                    null -> ""
                                    else -> headerValue.toString()
                                }
                                SourceRequestFactory.parseSourceHeaders(headerJson)
                            } catch (error: Exception) {
                                findCancellationCause(error)?.let { throw it }
                                emptyMap()
                            }
                        }

                        fun evaluateBaseSourceHeaderMap(hasLoginHeader: Boolean): Map<String, String?> {
                            val headers = linkedMapOf<String, String?>().apply { putAll(evaluateBaseSourceHeaderRules()) }
                            if (headers.keys.none { it.equals("User-Agent", ignoreCase = true) } && webViewUserAgent.isNotBlank()) {
                                headers["User-Agent"] = webViewUserAgent
                            }
                            if (hasLoginHeader) connectSourceBridge.getLoginHeaderMap()?.forEach { (name, value) ->
                                headers[name] = value
                            }
                            return headers
                        }

                        fun evaluateBaseSourceScript(
                            script: String,
                            extraBindings: Map<String, Any?> = emptyMap(),
                            bindingsConfig: ScriptBindings.() -> Unit = {},
                        ): Pair<Any?, ScriptBindings> {
                            val scope = createBaseSourceLoginScope(includeLoginDefaults = false)
                            extraBindings.forEach { (name, value) -> scope[name] = value }
                            bindingsConfig(scope)
                            val value = RhinoScriptEngine.evalNested(RhinoRegexCompatibility.normalize(script), scope)
                            return value to scope
                        }

                        fun normalizeBaseSourceScriptResult(raw: Any?, scope: ScriptBindings): String? {
                            val unwrapped = RhinoScriptEngine.unwrapReturnValue(raw)
                            return if (unwrapped is Scriptable) {
                                val context = Context.getCurrentContext()
                                    ?: error("BaseSource script normalization requires the active Rhino context")
                                RhinoScriptEngine.unwrapReturnValue(NativeJSON.stringify(context, scope, unwrapped, null, null)) as? String
                            } else unwrapped?.toString()
                        }

                        fun evaluateLoginUiV2(stateJson: String, book: Any?, chapter: Any?): String? {
                            val loginJs = getBaseSourceLoginJs() ?: error("Login UI v2 requires loginUi/loginAction script")
                            val (raw, scope) = evaluateBaseSourceScript(
                                "$loginJs\nloginUi(JSON.parse(String(__loginState)))",
                                mapOf("__loginState" to stateJson, "book" to book, "chapter" to chapter),
                            )
                            return normalizeBaseSourceScriptResult(raw, scope)
                        }

                        fun evaluateLoginActionV2(action: String, stateJson: String, formJson: String, book: Any?, chapter: Any?): String? {
                            val loginJs = getBaseSourceLoginJs() ?: error("Login UI v2 requires loginUi/loginAction script")
                            val script = "$loginJs\nloginAction(String(__loginAction), JSON.parse(String(__loginState)), JSON.parse(String(__loginForm)))"
                            val (raw, scope) = evaluateBaseSourceScript(
                                script,
                                mapOf("__loginAction" to action, "__loginState" to stateJson, "__loginForm" to formJson, "book" to book, "chapter" to chapter),
                            )
                            return normalizeBaseSourceScriptResult(raw, scope)
                        }

                        fun executeConnectAnalyzeUrl(
                            url: String,
                            headerMapOverride: Map<String, String>?,
                        ): SourceHttpResponse {
                            fun evaluateBaseSourceHeaders(): Map<String, String> =
                                if (headerMapOverride != null) emptyMap() else evaluateBaseSourceHeaderRules()
                            val evaluator = object : LegadoEmbeddedScriptEvaluator {
                                override suspend fun evaluate(
                                    script: String,
                                    key: String?,
                                    page: Int?,
                                ): EngineResult<Any?> =
                                    evaluateAnalyzeUrlNested(script, key, page, null, source.baseUrl)

                                override suspend fun evaluateSourceHeaders(
                                    source: BookSource,
                                ): EngineResult<Map<String, String>> =
                                    EngineResult.Success(evaluateBaseSourceHeaders())

                                override suspend fun evaluateWithResult(
                                    script: String,
                                    key: String?,
                                    page: Int?,
                                    result: String,
                                ): EngineResult<Any?> =
                                    evaluateAnalyzeUrlNested(script, key, page, result, source.baseUrl)

                                override suspend fun evaluateWithContext(
                                    script: String,
                                    key: String?,
                                    page: Int?,
                                    result: String,
                                    baseUrl: String,
                                ): EngineResult<Any?> =
                                    evaluateAnalyzeUrlNested(script, key, page, result, baseUrl)
                            }
                            return try {
                                val activeJob = evaluationJob
                                    ?: error("Rhino source evaluation requires an owning Job")
                                when (val result = runBlocking(activeJob) {
                                    sourceConnectAnalyzeUrl(source, url, evaluator, headerMapOverride)
                                }) {
                                    is EngineResult.Success -> result.value
                                    is EngineResult.Failure -> {
                                        findCancellationCause(result.cause ?: IllegalStateException(result.message))
                                            ?.let { throw it }
                                        if (result.code == EngineErrorCode.CANCELLED) {
                                            throw CancellationException(result.message)
                                        }
                                        throw (result.cause as? Exception ?: IllegalStateException(result.message))
                                    }
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                findCancellationCause(error)?.let { throw it }
                                sourceConnectFailureResponse(source.baseUrl, url, error)
                            }
                        }

                        try {
                    val activeSourceHostCapabilities = sourceHostCapabilitiesProvider(source)
                    val javaBridge = RhinoSafeSourceJavaExtensions(
                        sourceId = source.id,
                        store = sourceKeyValueStore,
                        cookieReader = { url -> sourceCookieReader(source.id, url) },
                        ajaxRequest = { raw ->
                            val nestedHostCall = sourceAjaxHostCall
                            if (nestedHostCall != null) {
                                nestedHostCall(
                                    source,
                                    currentRuleBaseUrl,
                                    raw,
                                    { nestedScript, nestedResult ->
                                        require(nestedScript.length <= MAX_SCRIPT_CHARS) {
                                            "Nested source JavaScript exceeds the size limit"
                                        }
                                        // Match AnalyzeUrl.evalJS: each stage gets a fresh
                                        // binding scope chained only to this source's jsLib/crypto
                                        // shared scope. Never expose the caller's lexical VarScope.
                                        val childScope = ScriptBindings().apply {
                                            chainTo(nestedSharedScope, sourceSharedGlobal)
                                        }
                                        val inheritedBindings = linkedSetOf(
                                            "java", "cookie", "source", "sourceApi", "cache", "page", "key",
                                            "speakText", "speakSpeed", "book", "infoMap",
                                        ).apply {
                                            addAll(bindings.keys)
                                        }
                                        inheritedBindings.forEach { name ->
                                            if (name != "result" && name != "baseUrl" && scope.has(name, scope)) {
                                                childScope[name] = scope.get(name, scope)
                                            }
                                        }
                                        childScope["baseUrl"] = currentRuleBaseUrl
                                        childScope["result"] = nestedResult
                                        RhinoScriptEngine.evalNested(
                                            RhinoRegexCompatibility.normalize(nestedScript),
                                            childScope,
                                        )
                                    },
                                    { request -> httpBridge.execute(request) },
                                )
                            } else {
                                httpBridge.execute { sourceAjax(source, currentRuleBaseUrl, raw) }
                            }
                        },
                        httpGet = { url, headers ->
                            httpBridge.execute { sourceGet(source, currentRuleBaseUrl, url, headers) }
                        },
                        httpRequest = { method, url, body, headers ->
                            httpBridge.execute {
                                sourceHttpRequest(source, currentRuleBaseUrl, method, url, body, headers)
                            }
                        },
                        httpRequestWithTimeout = { method, url, body, headers, timeoutMillis ->
                            httpBridge.execute {
                                sourceHttpRequestWithTimeout(
                                    source,
                                    currentRuleBaseUrl,
                                    method,
                                    url,
                                    body,
                                    headers,
                                    timeoutMillis,
                                )
                            }
                        },
                        httpRequestWithHeaderOverride = { url, headers ->
                            executeConnectAnalyzeUrl(url, headers)
                        },
                        httpConnectRequest = { url ->
                            // AnalyzeUrl URL/template/option/body stages run on this active
                            // Rhino thread; only SourceRequestClient transport switches to IO.
                            executeConnectAnalyzeUrl(url, null)
                        },
                        ruleStringReader = { rule ->
                            runCatching {
                                val document = SourceDocument(
                                    url = currentRuleBaseUrl,
                                    body = currentRuleContent,
                                )
                                when (val parsed = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                                    is EngineResult.Failure -> ""
                                    is EngineResult.Success -> LegadoRuleExpressionDispatcher.firstScalarValue(rule, parsed.value).orEmpty()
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
                                    is EngineResult.Success -> LegadoRuleExpressionDispatcher.firstScalarValue(rule, parsed.value).orEmpty()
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
                            runCatching {
                                val document = SourceDocument(
                                    url = currentRuleBaseUrl,
                                    body = currentRuleContent,
                                )
                                when (val parsed = LegadoRuleExpressionDispatcher.evaluateElements(document, rule)) {
                                    is EngineResult.Failure -> null
                                    is EngineResult.Success -> LegadoSourceElement.fromSelection(parsed.value, document.url).firstOrNull()
                                }
                            }.getOrNull()
                        },
                        ruleElementReaderWithContent = { rule, content ->
                            runCatching {
                                val document = SourceDocument(
                                    url = currentRuleBaseUrl,
                                    body = content,
                                )
                                when (val parsed = LegadoRuleExpressionDispatcher.evaluateElements(document, rule)) {
                                    is EngineResult.Failure -> null
                                    is EngineResult.Success -> LegadoSourceElement.fromSelection(parsed.value, document.url).firstOrNull()
                                }
                            }.getOrNull()
                        },
                        ruleElementsReader = { rule ->
                            runCatching {
                                val document = SourceDocument(
                                    url = currentRuleBaseUrl,
                                    body = currentRuleContent,
                                )
                                when (val parsed = LegadoRuleExpressionDispatcher.evaluateElements(document, rule)) {
                                    is EngineResult.Failure -> LegadoSourceElementList(emptyList())
                                    is EngineResult.Success -> LegadoSourceElementList(LegadoSourceElement.fromSelection(parsed.value, document.url))
                                }
                            }.getOrDefault(LegadoSourceElementList(emptyList()))
                        },
                        ruleElementsReaderWithContent = { rule, content ->
                            runCatching {
                                val document = SourceDocument(
                                    url = currentRuleBaseUrl,
                                    body = content,
                                )
                                when (val parsed = LegadoRuleExpressionDispatcher.evaluateElements(document, rule)) {
                                    is EngineResult.Failure -> LegadoSourceElementList(emptyList())
                                    is EngineResult.Success -> LegadoSourceElementList(LegadoSourceElement.fromSelection(parsed.value, document.url))
                                }
                            }.getOrDefault(LegadoSourceElementList(emptyList()))
                        },
                        contentWriter = { content -> currentRuleContent = content },
                        baseUrlWriter = { baseUrl -> if (!baseUrl.isNullOrBlank()) currentRuleBaseUrl = baseUrl },
                        localFileStore = sourceLocalFileStore,
                        webViewUserAgent = webViewUserAgent,
                        sourceKey = source.baseUrl,
                        concurrentRateUpdater = sourceConcurrentRateUpdater,
                        sourceContextProvider = { sourceExtensions[source.id] },
                        androidIdProvider = androidIdProvider,
                        hostCapabilities = activeSourceHostCapabilities,
                        isMainThreadProvider = isMainThreadProvider,
                    )
                    connectJavaBridge = javaBridge
                    javaExtensions[source.id] = javaBridge
                    // Shared-scope helpers resolve free `java` names against this parent scope.
                    nestedSharedScope["java"] = javaBridge
                    scope["java"] = javaBridge
                    connectCookieBridge = RhinoSourceCookieExtensions(
                        cookieReader = { url -> sourceCookieReader(source.id, url) },
                        cookieRemover = { url -> sourceCookieRemover(source.id, url) },
                        cookieWriter = { url, value -> sourceCookieWriter(source.id, url, value) },
                        cookieReplacer = { url, value -> sourceCookieReplacer(source.id, url, value) },
                    )
                    scope["cookie"] = connectCookieBridge
                    val activeSourceNavigationContext = currentCoroutineContext()
                    val sourceBridge = sourceExtensions.computeIfAbsent(source.id) {
                        RhinoSourceLoginExtensions(
                            sourceId = source.id,
                            store = sourceLoginSessionStore,
                            sourceKeyValueStore = sourceKeyValueStore,
                            sourceKey = source.baseUrl,
                            cookieRemover = { sourceId, key -> sourceCookieRemover(sourceId, key) },
                            cookieReplacer = { sourceId, key, cookie ->
                                sourceCookieReplacer(sourceId, key, cookie)
                            },
                            loginUrl = source.loginUrl,
                            loginUi = source.loginUi,
                            sourceModel = source,
                            loginInfoMapInitializer = { evaluateLegacyLoginUiDefaults() },
                            loginRunner = { runBaseSourceLogin() },
                            concurrentRateUpdater = sourceConcurrentRateUpdater,
                            refreshExploreAction = { activeSourceHostCapabilities.refreshExplore() },
                            refreshJSLibAction = {
                                removeRemoteSourceJsLibCache(source)
                                invalidateSourceScriptScopes(source.id)
                            },
                            sourceNavigationContext = activeSourceNavigationContext,
                            isMainThreadProvider = isMainThreadProvider,
                            batchContextProvider = { activeSourceHostCapabilities.currentBatchContext() },
                            sourceTag = source.name,
                            headerMapProvider = { hasLoginHeader -> evaluateBaseSourceHeaderMap(hasLoginHeader) },
                            sourceScriptEvaluator = { script -> evaluateBaseSourceScript(script).first },
                            sourceScriptEvaluatorWithBindings = { script, bindingsConfig ->
                                evaluateBaseSourceScript(script, bindingsConfig = bindingsConfig).first
                            },
                            loginUiV2Evaluator = { stateJson, book, chapter -> evaluateLoginUiV2(stateJson, book, chapter) },
                            loginActionV2Evaluator = { action, stateJson, formJson, book, chapter ->
                                evaluateLoginActionV2(action, stateJson, formJson, book, chapter)
                            },
                        )
                    }
                    sourceBridge.updateSourceModel(source)
                    sourceBridge.updateSourceNavigationContext(activeSourceNavigationContext)
                    connectSourceBridge = sourceBridge
                    scope["source"] = sourceBridge
                    scope["sourceApi"] = sourceBridge
                    connectCacheBridge = cacheExtensions.computeIfAbsent(source.id) { RhinoSourceCacheExtensions(sourceKeyValueStore, sourceFileCacheStore) }
                    scope["cache"] = connectCacheBridge
    
                        // jsLib is installed in the separate shared scope used by
                        // AnalyzeUrl-style child bindings; record the version here so
                        // source edits continue to invalidate the persistent rule scope.
                        if (jsLibHash != null && sourceJsLibHashes[source.id] == null) {
                            sourceJsLibHashes[source.id] = jsLibHash
                        }
                        // Source mainJs initializes helper functions and globals once,
                        // after jsLib and before the first rule for this source.
                        if (!freshScriptBindings && mainJsHash != null && sourceMainJsHashes[source.id] == null) {
                            RhinoScriptEngine.evalSuspend(RhinoRegexCompatibility.normalize(mainJs), scope)
                            sourceMainJsHashes[source.id] = mainJsHash
                        }
                        CompletedRhinoEvaluation(
                            RhinoScriptEngine.evalSuspend(RhinoRegexCompatibility.normalize(script), scope),
                        )
                        } catch (error: Exception) {
                            // A Rhino wrapper may hide a nested host timeout. First check the
                            // evaluation Job: real parent cancellation must win over any nested
                            // timeout in the wrapper chain. If the parent is still active, map a
                            // nested host timeout to the same bounded RULE_TIMEOUT result.
                            currentCoroutineContext().ensureActive()
                            if (findTimeoutCancellationCause(error) != null) {
                                return@withTimeoutOrNull RhinoEvaluationTimedOut
                            }
                            findCancellationCause(error)?.let { throw it }
                            throw error
                        } finally {
                            httpBridge.close()
                        }
                    } ?: RhinoEvaluationTimedOut
                } finally {
                    // Request bindings must not leak into the persistent source scope.
                    bindings.keys.forEach(scope::delete)
                }
                if (timedResult === RhinoEvaluationTimedOut) {
                    return@withLock EngineResult.Failure(
                        EngineErrorCode.RULE_TIMEOUT,
                        "Source JavaScript exceeded the execution time limit",
                    )
                }
                val result = (timedResult as CompletedRhinoEvaluation).value
                when (result) {
                    null -> EngineResult.Success("")
                    is String -> EngineResult.Success(result)
                    is CharSequence -> EngineResult.Success(result.toString())
                    is Number, is Boolean -> EngineResult.Success(result.toString())
                    else -> {
                        val serializedObject = if (serializeObjectResult && result is Scriptable) {
                            stringifyScriptable(result, currentCoroutineContext())
                                ?: scriptableValueToJson(result, 0).toString()
                        } else {
                            arrayResultToHtml(result)
                        }
                        serializedObject?.let { EngineResult.Success(it) }
                        ?: EngineResult.Failure(
                            EngineErrorCode.UNSUPPORTED_RULE,
                            "Source JavaScript result must be a primitive value or a bounded array",
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                findCancellationCause(error)?.let { throw it }
                val hostFailure = findRhinoHostFailure(error)
                when {
                    hostFailure != null -> EngineResult.Failure(
                        hostFailure.code,
                        hostFailure.message ?: "Source host operation failed",
                        hostFailure.cause ?: hostFailure,
                    )
                    error is IllegalArgumentException -> EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        error.message ?: "Unsupported JavaScript input or result",
                        error,
                    )
                    else -> EngineResult.Failure(
                        EngineErrorCode.PARSE,
                        error.message ?: "Source JavaScript evaluation failed",
                        error,
                    )
                }
            }
        }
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
    private suspend fun loadRemoteSourceJsLib(source: BookSource, url: String): String {
        val cacheKey = remoteJsLibCacheKey(url)
        remoteJsLibFileCacheStore.get(REMOTE_JS_LIB_CACHE_NAMESPACE, cacheKey)?.let { return it }
        val response = sourceGet(source, source.baseUrl, url, emptyMap())
        if (!response.bodyPresent) {
            throw IllegalStateException("Failed to download source jsLib: missing response body for $url")
        }
        remoteJsLibFileCacheStore.put(REMOTE_JS_LIB_CACHE_NAMESPACE, remoteJsLibCacheKey(url), response.body)
        return response.body
    }

    private fun removeRemoteSourceJsLibCache(source: BookSource) {
        source.jsLib?.let(::parseRemoteSourceJsLibUrls)?.forEach { url ->
            remoteJsLibFileCacheStore.remove(REMOTE_JS_LIB_CACHE_NAMESPACE, remoteJsLibCacheKey(url))
        }
    }

    /**
     * BaseSource.refreshJSLib invalidates only the in-memory source script scopes.
     * Persisted credentials, cookies, source variables, arbitrary key/value data
     * and file caches must survive this operation.
     */
    private fun invalidateSourceScriptScopes(sourceId: String) {
        if (sourceId.isBlank()) return
        sourceScopes.remove(sourceId)
        sourceNestedSharedScopes.remove(sourceId)
        sourceNestedJsLibHashes.remove(sourceId)
        sourceGlobals.remove(sourceId)
        sourceJsLibHashes.remove(sourceId)
        sourceMainJsHashes.remove(sourceId)
        ScriptBindings.removeSharedGlobalStates(GLOBAL_KEY_PREFIX + sourceId)
        javaExtensions.remove(sourceId)
        sourceExtensions.remove(sourceId)
    }

    suspend fun clearSourceState(sourceId: String) {
        if (sourceId.isBlank()) return
        sourceLocks.computeIfAbsent(sourceId) { Mutex() }.withLock {
            sourceScopes.remove(sourceId)
            sourceNestedSharedScopes.remove(sourceId)
            sourceNestedJsLibHashes.remove(sourceId)
            sourceGlobals.remove(sourceId)
            sourceJsLibHashes.remove(sourceId)
            sourceMainJsHashes.remove(sourceId)
            ScriptBindings.removeSharedGlobalStates(GLOBAL_KEY_PREFIX + sourceId)
            javaExtensions.remove(sourceId)
            sourceExtensions.remove(sourceId)
            // Legado CacheManager/ACache entries are app-global, not source-owned.
            cacheExtensions.remove(sourceId)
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

        /**
         * Mirrors JsSourceEngine.normalizeJsResult(): Scriptable values use Rhino's
         * own JSON.stringify so arrays, toJSON hooks, getters and ConsString values
         * follow JavaScript semantics. This runs in a fresh Context after evalSuspend
         * has released its execution Context, while preserving cancellation.
         */
        private fun stringifyScriptable(
            value: Scriptable,
            coroutineContext: CoroutineContext?,
        ): String? {
            val topScope = value.parentScope?.let { ScriptableObject.getTopLevelScope(it) } ?: return null
            val cx = Context.enter() as com.script.rhino.RhinoContext
            val previousCoroutineContext = cx.coroutineContext
            val previousAllowScriptRun = cx.allowScriptRun
            if (coroutineContext?.get(Job) != null) cx.coroutineContext = coroutineContext
            cx.allowScriptRun = true
            cx.recursiveCount++
            try {
                cx.checkRecursive()
                val raw = NativeJSON.stringify(cx, topScope, value, null, null)
                return RhinoScriptEngine.unwrapReturnValue(raw) as? String
            } finally {
                cx.recursiveCount--
                cx.allowScriptRun = previousAllowScriptRun
                cx.coroutineContext = previousCoroutineContext
                Context.exit()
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
                is NativeArray -> {
                    require(value.length in 0L..MAX_SCRIPT_RESULT_ITEMS.toLong()) {
                        "Source JavaScript array property exceeds the item limit"
                    }
                    val length = value.length.toInt()
                    JsonArray().apply {
                        for (index in 0 until length) {
                            add(scriptableValueToJson(
                                ScriptableObject.getProperty(value, index.toString()),
                                depth + 1,
                            ))
                        }
                    }
                }
                is Scriptable -> scriptableObjectToJson(value, depth + 1)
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
        val sourceNestedSharedScopes = ConcurrentHashMap<String, ScriptBindings>()
        val sourceNestedJsLibHashes = ConcurrentHashMap<String, String>()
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
