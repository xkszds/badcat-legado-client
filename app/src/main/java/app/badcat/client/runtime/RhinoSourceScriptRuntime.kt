package app.badcat.client.runtime


import app.badcat.engine.BookSource
import app.badcat.engine.LegadoSharedJsLibHttpFetcher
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
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.isAnalyzeUrlInitializationFailure
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.google.gson.JsonParser
import io.legado.app.help.CacheManager
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import io.legado.app.help.rhino.NativeBaseSource
import io.legado.app.help.source.SourceNavigationBoundBaseSource
import io.legado.app.help.source.SourceNestedAjaxRequest
import io.legado.app.help.source.SourceNestedAjaxBatchRequest
import io.legado.app.data.entities.BaseSource
import io.legado.app.model.jsSource.JsSourceEngine
import com.script.ScriptBindings
import com.script.rhino.RhinoScriptEngine
import com.script.rhino.RhinoWrapFactory
import com.script.rhino.runScriptWithContext
import org.htmlunit.corejs.javascript.Context
import org.htmlunit.corejs.javascript.NativeArray
import org.htmlunit.corejs.javascript.NativeJSON
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.ScriptableObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.ContinuationInterceptor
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

private data class RhinoNestedBatchScriptTask(
    val script: String,
    val scriptResult: Any?,
    val baseUrl: String?,
    val completion: CompletableFuture<Any?> = CompletableFuture(),
)

internal const val REMOTE_JS_LIB_CACHE_NAMESPACE = "__legado_shared_jslib__"

internal fun remoteJsLibCacheKey(url: String): String = MessageDigest.getInstance("MD5")
    .digest(url.toByteArray(Charsets.UTF_8))
    .joinToString("") { "%02x".format(it.toInt() and 0xff) }

/** The current source runtime represents pinned upstream BookSource instances only. */
internal const val PINNED_BOOK_SOURCE_RUNTIME_CLASS = "io.legado.app.data.entities.BookSource"

/** BaseSourceExtensions.getSharedGlobalStateKey() key layout from the pinned upstream. */
internal fun pinnedBaseSourceSharedGlobalStateKey(jsLib: String, sourceKey: String): String =
    "${remoteJsLibCacheKey(jsLib)}:$PINNED_BOOK_SOURCE_RUNTIME_CLASS:${remoteJsLibCacheKey(sourceKey)}"

internal fun pinnedSourceSharedScope(
    manager: RhinoSharedJsScopeManager,
    jsLib: String?,
    pinnedSourceOwner: Any?,
    fallbackSourceOwner: Any,
    coroutineContext: CoroutineContext?,
): ScriptBindings =
    manager.getScope(jsLib, coroutineContext)
        ?: manager.getCryptoScope(pinnedSourceOwner ?: fallbackSourceOwner, coroutineContext)
        ?: manager.createFallbackScope()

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
        when (current) {
            is RhinoHostFailure -> return current
            // Unsupported host capabilities often cross Rhino as WrappedException.
            // Preserve their semantic category instead of flattening them to PARSE.
            is UnsupportedOperationException -> return RhinoHostFailure(
                EngineErrorCode.UNSUPPORTED_RULE,
                current.message ?: "Unsupported source host capability",
                current,
            )
        }
        current = current.cause
    }
    return null
}

fun interface NestedAnalyzeUrlEvaluator {
    fun evaluate(script: String, result: Any?, baseUrl: String?): Any?
    operator fun invoke(script: String, result: Any?): Any? = evaluate(script, result, null)
    operator fun invoke(script: String, result: Any?, baseUrl: String?): Any? = evaluate(script, result, baseUrl)
}

/**
 * Process-wide per-source mutex registry with reference-counted leases.
 * Waiting callers retain the entry too, so cancellation and concurrent arrival
 * cannot split one source across two mutexes.
 */
internal class SourceMutexRegistry {
    private data class Entry(val mutex: Mutex = Mutex(), var references: Int = 0)
    private val entries = mutableMapOf<String, Entry>()

    suspend fun <T> withLock(sourceId: String, action: suspend () -> T): T {
        val entry = synchronized(entries) {
            val current = entries[sourceId] ?: Entry().also { entries[sourceId] = it }
            current.references += 1
            current
        }
        try {
            entry.mutex.lock()
            try {
                return action()
            } finally {
                entry.mutex.unlock()
            }
        } finally {
            synchronized(entries) {
                entry.references -= 1
                if (entry.references == 0 && entries[sourceId] === entry) {
                    entries.remove(sourceId)
                }
            }
        }
    }

    internal fun retainedKeyCount(): Int = synchronized(entries) { entries.size }
    internal fun retainedReferenceCount(sourceId: String): Int =
        synchronized(entries) { entries[sourceId]?.references ?: 0 }
}

typealias SourceAjaxHostCall = (
    source: BookSource,
    sourceBase: BaseSource?,
    baseUrl: String,
    urlAndOptions: String,
    callTimeoutMillis: Long?,
    skipRateLimit: Boolean,
    isTest: Boolean,
    evaluateNested: NestedAnalyzeUrlEvaluator,
    executeTransport: (request: suspend () -> SourceHttpResponse) -> SourceHttpResponse,
) -> SourceHttpResponse

/**
 * Android host adapter for bounded source JavaScript.
 *
 * The host keeps an isolated Rhino global per source and exposes only a small
 * allow-listed java helper (source HTTP, string state, digest, Base64, URL encoding,
 * Legado-relative app-cache file/archive helpers and source-scoped cookie operations). It never
 * exposes Java package reflection, Android Context, arbitrary filesystem/network, WebView or process APIs.
 */
internal object RhinoSharedJsScopeManagerRegistry {
    private val lock = Any()
    @Volatile private var manager: RhinoSharedJsScopeManager? = null

    fun getOrCreate(factory: () -> RhinoSharedJsScopeManager): RhinoSharedJsScopeManager {
        manager?.let { return it }
        return synchronized(lock) {
            manager ?: factory().also { manager = it }
        }
    }

    fun resetForTests() {
        synchronized(lock) {
            manager = null
        }
    }
}

class RhinoSourceScriptRuntime(
    private val sourceKeyValueStore: SourceScriptKeyValueStore = InMemorySourceScriptKeyValueStore,
    private val sourceFileCacheStore: SourceScriptFileCacheStore = InMemorySourceScriptFileCacheStore,
    private val sourceLoginSessionStore: SourceLoginSessionStore = InMemorySourceLoginSessionStore,
    private val sourceConcurrentRateUpdater: (sourceKey: String, concurrentRate: String) -> Unit =
        { key, rate -> LegadoConcurrentRateLimiter.updateConcurrentRate(key, rate) },
    private val sourceCookieReader: (sourceId: String, url: String) -> String = { _, _ ->
        throw UnsupportedOperationException("cookie.getCookie is not connected to the source cookie jar")
    },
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
    private val sourceAjaxWithTimeout: suspend (
        source: BookSource,
        baseUrl: String,
        urlAndOptions: String,
        callTimeoutMillis: Long,
    ) -> String = { _, _, _, _ ->
        throw RhinoHostFailure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "java.ajax callTimeout transport is not connected",
        )
    },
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
    private val sourceHttpRequestSkipRateLimit: suspend (
        source: BookSource,
        baseUrl: String,
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>,
    ) -> SourceHttpResponse = sourceHttpRequest,
    private val sourceHttpRequestWithTimeoutSkipRateLimit: suspend (
        source: BookSource,
        baseUrl: String,
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>,
        timeoutMillis: Long,
    ) -> SourceHttpResponse = sourceHttpRequestWithTimeout,
    private val sourceHttpRequestForJsoup: suspend (
        source: BookSource,
        baseUrl: String,
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>,
        timeoutMillis: Long,
    ) -> SourceHttpResponse = { source, baseUrl, method, url, body, headers, timeoutMillis ->
        sourceHttpRequestWithTimeout(source, baseUrl, method, url, body, headers, timeoutMillis)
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
        callTimeoutMillis: Long?,
    ) -> EngineResult<SourceHttpResponse> = { source, ruleUrl, evaluator, headerMapOverride, callTimeoutMillis ->
        if (callTimeoutMillis != null) {
            EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Explicit AnalyzeUrl callTimeout requires the full AnalyzeUrl gateway",
            )
        } else if (headerMapOverride != null) {
            EngineResult.Success(sourceHttpRequestWithHeaderOverride(source, source.baseUrl, ruleUrl, headerMapOverride))
        } else {
            when (val headers = evaluator.evaluateSourceHeaders(source)) {
                is EngineResult.Failure -> headers
                is EngineResult.Success ->
                    EngineResult.Success(sourceConnectRequestWithHeaders(source, source.baseUrl, ruleUrl, headers.value))
            }
        }
    },
    private val sourceConnectAnalyzeUrlBytes: suspend (
        source: BookSource,
        ruleUrl: String,
        evaluator: LegadoEmbeddedScriptEvaluator,
        headerMapOverride: Map<String, String>?,
    ) -> EngineResult<SourceHttpResponse> = { _, _, _, _ ->
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Raw AnalyzeUrl byte-response host is not connected",
        )
    },
    private val sourceConnectAnalyzeUrlBytesStream: suspend (
        source: BookSource,
        ruleUrl: String,
        evaluator: LegadoEmbeddedScriptEvaluator,
        headerMapOverride: Map<String, String>?,
        streamConsumer: (java.io.InputStream) -> Unit,
    ) -> EngineResult<SourceHttpResponse> = { _, _, _, _, _ ->
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Raw AnalyzeUrl streaming host is not connected",
        )
    },
    private val webViewUserAgent: String = RhinoSafeSourceJavaExtensions.DEFAULT_WEBVIEW_USER_AGENT,
    private val sourceAjaxHostCall: SourceAjaxHostCall? = null,
    private val onSourceEvaluationLockRequested: (String) -> Unit = {},
    private val sourceLocalFileStore: SourceScriptLocalFileStore = InMemorySourceScriptLocalFileStore(),
    private val remoteJsLibFileCacheStore: SourceScriptFileCacheStore = sourceFileCacheStore,
    private val isMainThreadProvider: () -> Boolean = { Thread.currentThread().name == "main" },
    private val androidIdProvider: () -> String = { "null" },
    private val sourceHostCapabilities: RhinoSourceHostCapabilities = UnavailableRhinoSourceHostCapabilities,
    private val sourceHostCapabilitiesProvider: (BookSource) -> RhinoSourceHostCapabilities = { sourceHostCapabilities },
    private val remoteJsLibFetcher: (String) -> String = LegadoSharedJsLibHttpFetcher.default,
) : SourceScriptRuntime {
    private val sharedJsScopeManager: RhinoSharedJsScopeManager
        get() = RhinoSharedJsScopeManagerRegistry.getOrCreate {
            RhinoSharedJsScopeManager(
                cryptoJsTextProvider = { sourceLocalFileStore.readAsset("scripts/cryptojs.min.js") },
                remoteJsLibCacheStore = remoteJsLibFileCacheStore,
                remoteJsLibFetcher = remoteJsLibFetcher,
            )
        }.also(RhinoSharedJsScopeRegistry::install)

    private val sourceExtensions = ConcurrentHashMap<String, RhinoSourceLoginExtensions>()
    private val cacheExtensions = ConcurrentHashMap<String, RhinoSourceCacheExtensions>()

    init {
        RhinoSourceRuntimeRegistry.register(this)
        RhinoWrapFactory.register(io.legado.app.data.entities.BookSource::class.java, NativeBaseSource.factory)
        RhinoWrapFactory.register(SourceNavigationBoundBaseSource::class.java, NativeBaseSource.factory)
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
            mapOf("baseUrl" to source.id),
            serializeObjectResult = true,
            freshScriptBindings = true,
        )

    override suspend fun decodeCoverImage(
        source: BookSource,
        script: String,
        src: String,
        bytes: ByteArray,
    ): EngineResult<ByteArray> =
        java.io.ByteArrayInputStream(bytes).use { input ->
            decodeCoverImageStream(source, script, src, input)
        }

    override suspend fun decodeCoverImageStream(
        source: BookSource,
        script: String,
        src: String,
        input: java.io.InputStream,
    ): EngineResult<ByteArray> {
        if (script.isBlank()) return EngineResult.Success(input.readBytes())
        val encoded = when (
            val result = evaluateInternal(
                source = source,
                script = script,
                bindings = mapOf(
                    "baseUrl" to source.baseUrl,
                    "book" to null,
                    "result" to input,
                    "src" to src,
                ),
                serializeByteArrayResult = true,
                freshScriptBindings = true,
            )
        ) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return try {
            EngineResult.Success(java.util.Base64.getDecoder().decode(encoded))
        } catch (error: IllegalArgumentException) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Source coverDecodeJs did not return a byte array",
                error,
            )
        }
    }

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
        freshScriptBindings = true,
    )

    /**
     * Run pinned BaseSource.evalJS for an AutoTask using this runtime's cache stores.
     * The process-global CacheManager backend is restored even when the script fails.
     */
    suspend fun evaluateBaseSourceScript(
        source: io.legado.app.data.entities.BookSource,
        script: String,
        bindingsConfig: ScriptBindings.() -> Unit = {},
    ): Any? = withContext(Dispatchers.IO) {
        val sourceId = source.getKey()
        require(sourceId.isNotBlank()) { "AutoTask source key must not be blank" }
        onSourceEvaluationLockRequested(sourceId)
        cacheManagerExecutionLock.withLock {
            sourceLocks.withLock(sourceId) {
                val previousBackend = CacheManager.currentBackend()
                val taskBackend = cacheExtensions.computeIfAbsent(sourceId) {
                    RhinoSourceCacheExtensions(sourceKeyValueStore, sourceFileCacheStore)
                }
                CacheManager.install(taskBackend)
                try {
                    val coroutineContext = currentCoroutineContext()
                    // BaseSource.evalJS resolves SharedJsScope through the fixed-package
                    // registry. Warm that same manager with this source/context first.
                    sharedJsScopeManager.getScope(source.jsLib, coroutineContext)
                        ?: sharedJsScopeManager.getCryptoScope(source, coroutineContext)
                    runScriptWithContext { source.evalJS(script, bindingsConfig) }
                } finally {
                    CacheManager.install(previousBackend)
                }
            }
        }
    }

    /**
     * Initialize the pinned process-global cache facade before AutoTask's legacy
     * rule migration reads it during cold start.
     */
    fun installDefaultCacheManagerBackend() {
        val backend = cacheExtensions.computeIfAbsent("__legado_global__") {
            RhinoSourceCacheExtensions(sourceKeyValueStore, sourceFileCacheStore)
        }
        CacheManager.installIfAbsent(backend)
    }

    private suspend fun evaluateInternal(
        source: BookSource,
        script: String,
        bindings: Map<String, Any?>,
        serializeObjectResult: Boolean = false,
        serializeByteArrayResult: Boolean = false,
        freshScriptBindings: Boolean = false,
    ): EngineResult<String> = withContext(Dispatchers.IO) {
        onSourceEvaluationLockRequested(source.id)
        cacheManagerExecutionLock.withLock {
            sourceLocks.withLock(source.id) {
            try {
                require(bindings.keys.all(BINDING_NAME::matches)) { "Invalid source JavaScript binding name" }
                require(bindings.values.all { value ->
                    value == null || value is String || value is Number || value is Boolean || value is java.io.InputStream ||
                        (value is Map<*, *> && value.all { (key, item) -> key is String && item is String })
                }) { "Source JavaScript bindings must be primitives or string maps" }
                val jsLib = source.jsLib.orEmpty()
                val mainJs = source.mainJs.orEmpty()
                val evaluationContext = currentCoroutineContext()
                // Select the shared/crypto scope only after resolving the retained upstream
                // BookSource; CryptoScopeKey is identity-based on that owner and thread.
                lateinit var sharedScope: ScriptBindings
                var scope: ScriptBindings? = null
                val sourceSharedGlobal = jsLib.takeIf(String::isNotBlank)?.let { library ->
                    val sharedKey = pinnedBaseSourceSharedGlobalStateKey(library, source.id)
                    ScriptBindings.getSharedGlobalStateHandle(sharedKey)
                }
                // Common, low-risk Legado helpers are exposed through a narrow
                // source-scoped bridge. This shadows Rhino's package namespace;
                // untrusted rules still cannot reach java.lang or Android APIs.
                var currentRuleContent = bindings["result"]?.toString().orEmpty()
                var currentRuleBaseUrl = bindings["baseUrl"]?.toString()?.takeIf(String::isNotBlank) ?: source.baseUrl
                val timedResult = try {
                    run {
                        val evaluationJob = currentCoroutineContext()[Job]
                        val httpBridge = RhinoSyncHttpBridge(
                            evaluationJob ?: error("Rhino source evaluation requires an owning Job"),
                        )
                        lateinit var connectJavaBridge: RhinoSafeSourceJavaExtensions
                        lateinit var connectCookieBridge: RhinoSourceCookieExtensions
                        var connectSourceBridge: RhinoSourceLoginExtensions? = null
                        lateinit var connectCacheBridge: RhinoSourceCacheExtensions
                        var activeBaseSourceBinding: BaseSource? = null
                        var activeSourceBinding: BaseSource? = null
                        var activeJavaBinding: Any? = null
                        var activeCookieBinding: Any? = null

                        fun evaluateAnalyzeUrlNested(
                            nestedScript: String,
                            key: String?,
                            page: Int?,
                            result: String?,
                            baseUrl: String,
                        ): EngineResult<Any?> {
                            return try {
                                require(nestedScript.isNotBlank()) { "AnalyzeUrl JavaScript must not be blank" }
                                val childScope = ScriptBindings().apply {
                                    chainTo(sharedScope, sourceSharedGlobal)
                                }
                                // Match pinned AnalyzeUrl.evalJS: only constructor-provided
                                // request context is injected; caller bindings and source-only
                                // aliases are not inherited into this child scope.
                                childScope["java"] = connectJavaBridge
                                childScope["baseUrl"] = baseUrl
                                childScope["cookie"] = activeCookieBinding ?: connectCookieBridge
                                childScope["cache"] = io.legado.app.help.CacheManager
                                childScope["page"] = page
                                childScope["key"] = key
                                childScope["speakText"] = null
                                childScope["speakSpeed"] = null
                                childScope["book"] = null
                                childScope["source"] = activeSourceBinding
                                childScope["result"] = result
                                childScope["infoMap"] = null
                                val rawValue = connectJavaBridge.withNestedAnalyzeUrlBinding {
                                    RhinoScriptEngine.evalNested(
                                        RhinoRegexCompatibility.normalize(nestedScript),
                                        childScope,
                                    )
                                }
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

                        fun evaluateNestedAnalyzeUrlScript(
                            nestedScript: String,
                            nestedResult: Any?,
                            baseUrl: String? = null,
                        ): Any? {
                            return when (val nested = evaluateAnalyzeUrlNested(
                                nestedScript,
                                key = null,
                                page = null,
                                result = nestedResult?.toString(),
                                baseUrl = baseUrl ?: currentRuleBaseUrl,
                            )) {
                                is EngineResult.Success -> nested.value
                                is EngineResult.Failure -> throw RhinoHostFailure(
                                    nested.code,
                                    nested.message,
                                    nested.cause,
                                )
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
                            // BookSource.getLoginJs() uses mainJs for pure-JS sources.
                            source.mainJs?.takeIf { it.isNotBlank() }?.let { return it }
                            val raw = source.loginUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
                            return extractBaseSourceInlineJs(raw) ?: raw
                        }

                        fun createBaseSourceLoginScope(includeLoginDefaults: Boolean): ScriptBindings =
                            ScriptBindings().apply {
                                chainTo(sharedScope, sourceSharedGlobal)
                                val baseSourceBinding = activeBaseSourceBinding
                                this["java"] = baseSourceBinding ?: connectJavaBridge
                                this["source"] = baseSourceBinding
                                this["sourceApi"] = baseSourceBinding
                                this["baseUrl"] = source.id
                                this["cookie"] = activeCookieBinding ?: connectCookieBridge
                                this["cache"] = io.legado.app.help.CacheManager
                                if (includeLoginDefaults) {
                                    this["result"] = linkedMapOf<String, String>()
                                    this["book"] = null
                                    this["chapter"] = null
                                }
                            }

                        fun normalizeBaseSourceScriptResult(raw: Any?, scope: ScriptBindings): String? {
                            val unwrapped = RhinoScriptEngine.unwrapReturnValue(raw)
                            return when {
                                unwrapped == null -> null
                                unwrapped is String -> unwrapped
                                unwrapped is CharSequence -> unwrapped.toString()
                                unwrapped is Scriptable -> {
                                    val context = Context.getCurrentContext()
                                        ?: error("BaseSource script normalization requires the active Rhino context")
                                    val json = try {
                                        RhinoScriptEngine.unwrapReturnValue(
                                            NativeJSON.stringify(context, scope, unwrapped, null, null),
                                        ) as? String
                                    } catch (error: Exception) {
                                        findCancellationCause(error)?.let { throw it }
                                        null
                                    }
                                    json ?: GSON.toJson(unwrapped)
                                }
                                else -> GSON.toJson(unwrapped)
                            }
                        }

                        fun evaluateLegacyLoginUiDefaults(): MutableMap<String, String?> {
                            val loginUiRule = source.loginUi?.trim()?.takeIf { it.isNotBlank() }
                                ?: return linkedMapOf()
                            val loginUiJs = extractBaseSourceInlineJs(loginUiRule)
                            val loginUiJson = if (loginUiJs != null) {
                                val loginJs = getBaseSourceLoginJs().orEmpty()
                                val script = listOf(loginJs, loginUiJs).filter { it.isNotBlank() }.joinToString("\n")
                                val childScope = createBaseSourceLoginScope(includeLoginDefaults = true)
                                val rawValue = RhinoScriptEngine.evalNested(
                                    RhinoRegexCompatibility.normalize(script),
                                    childScope,
                                )
                                normalizeBaseSourceScriptResult(rawValue, childScope).orEmpty()
                            } else {
                                loginUiRule
                            }
                            val rows = runCatching {
                                JsonParser.parseString(loginUiJson).takeIf { it.isJsonArray }?.asJsonArray
                            }.getOrNull() ?: return linkedMapOf()
                            // Upstream RowUi.associate preserves the source form's row order.
                            return linkedMapOf<String, String?>().apply {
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
                                val headerJson = normalizeBaseSourceScriptResult(headerValue, headerScope).orEmpty()
                                SourceRequestFactory.parseSourceHeaders(headerJson)
                            } catch (error: Exception) {
                                findCancellationCause(error)?.let { throw it }
                                // Pinned BaseSource.getHeaderMap() records non-cancellation
                                // failures before continuing with the remaining/default headers.
                                connectJavaBridge.log("执行请求头规则出错\n${error.stackTraceToString()}")
                                emptyMap()
                            }
                        }

                        fun evaluateBaseSourceHeaderMap(hasLoginHeader: Boolean): Map<String, String?> {
                            val headers = linkedMapOf<String, String?>().apply { putAll(evaluateBaseSourceHeaderRules()) }
                            if (headers.keys.none { it.equals("User-Agent", ignoreCase = true) } && webViewUserAgent.isNotBlank()) {
                                headers["User-Agent"] = webViewUserAgent
                            }
                            if (hasLoginHeader) connectSourceBridge?.getLoginHeaderMap()?.forEach { (name, value) ->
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
                            callTimeoutMillis: Long? = null,
                            rawBytes: Boolean = false,
                            streamConsumer: ((java.io.InputStream) -> Unit)? = null,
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
                                    when {
                                        streamConsumer != null -> sourceConnectAnalyzeUrlBytesStream(
                                            source, url, evaluator, headerMapOverride, streamConsumer,
                                        )
                                        rawBytes -> sourceConnectAnalyzeUrlBytes(source, url, evaluator, headerMapOverride)
                                        else -> sourceConnectAnalyzeUrl(source, url, evaluator, headerMapOverride, callTimeoutMillis)
                                    }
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
                                if (rawBytes || error.isAnalyzeUrlInitializationFailure()) throw error
                                sourceConnectFailureResponse(source.baseUrl, url, error)
                            }
                        }

                        try {
                    val delegatedHostCapabilities = sourceHostCapabilitiesProvider(source)
                    val activeSourceHostCapabilities = object : RhinoSourceHostCapabilities by delegatedHostCapabilities {
                        override fun ajax(url: Any?, callTimeout: Long?): String? {
                            val urlString = url?.toString() ?: "null"
                            val response = try {
                                executeConnectAnalyzeUrl(urlString, null, callTimeoutMillis = callTimeout)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                io.legado.app.constant.AppLog.put("ajax($urlString) error\\n${error.localizedMessage}", error)
                                return error.stackTraceToString()
                            }
                            if (response.statusCode == 0) {
                                io.legado.app.constant.AppLog.put("ajax($urlString) error\\n${response.body}")
                            }
                            return response.body
                        }

                        override fun connect(
                            url: String,
                            header: String?,
                            callTimeout: Long?,
                        ): RhinoSourceHttpResponse {
                            val headerMap = header?.let {
                                GSON.fromJsonObject<Map<String, String?>>(it).getOrNull()
                                    ?.mapValues { (_, value) -> value ?: "null" }
                            }
                            val response = try {
                                executeConnectAnalyzeUrl(url, headerMap, callTimeoutMillis = callTimeout)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                io.legado.app.constant.AppLog.put("connect($url,$header) error\\n${error.localizedMessage}", error)
                                return SourceHttpResponse(statusCode = 0, finalUrl = url, body = error.stackTraceToString()).toStrResponse()
                            }
                            if (response.statusCode == 0) {
                                io.legado.app.constant.AppLog.put("connect($url,$header) error\\n${response.body}")
                            }
                            return response.toStrResponse()
                        }
                    }
                    fun executeJavaAjax(raw: String, callTimeoutMillis: Long?): String? {
                        val nestedRequestBaseUrl = currentRuleBaseUrl
                        val nestedHostCall = sourceAjaxHostCall
                        if (nestedHostCall != null) {
                            return nestedHostCall(
                                source,
                                activeBaseSourceBinding,
                                nestedRequestBaseUrl,
                                raw,
                                callTimeoutMillis,
                                false,
                                false,
                                NestedAnalyzeUrlEvaluator { nestedScript, nestedResult, nestedBaseUrl ->
                                    evaluateNestedAnalyzeUrlScript(nestedScript, nestedResult, nestedBaseUrl)
                                },
                                { request -> httpBridge.execute(request) },
                            ).body
                        }
                        return httpBridge.execute {
                            if (callTimeoutMillis == null) {
                                sourceAjax(source, nestedRequestBaseUrl, raw)
                            } else {
                                sourceAjaxWithTimeout(source, nestedRequestBaseUrl, raw, callTimeoutMillis)
                            }
                        }
                    }
                    val javaBridge = RhinoSafeSourceJavaExtensions(
                        sourceId = source.id,
                        store = sourceKeyValueStore,
                        cookieReader = { url -> sourceCookieReader(source.id, url) },
                        ajaxRequest = { raw -> executeJavaAjax(raw, null) },
                        ajaxRequestWithTimeout = { raw, timeoutMillis ->
                            executeJavaAjax(raw, timeoutMillis)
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
                        httpRequestSkipRateLimit = { method, url, body, headers ->
                            httpBridge.execute {
                                sourceHttpRequestSkipRateLimit(
                                    source,
                                    currentRuleBaseUrl,
                                    method,
                                    url,
                                    body,
                                    headers,
                                )
                            }
                        },
                        httpRequestWithTimeoutSkipRateLimit = { method, url, body, headers, timeoutMillis ->
                            httpBridge.execute {
                                sourceHttpRequestWithTimeoutSkipRateLimit(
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
                        httpRequestForJsoup = { method, url, body, headers, timeoutMillis ->
                            httpBridge.execute {
                                sourceHttpRequestForJsoup(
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
                            // Text StrResponse path; bodyJs/XML response handling remains enabled.
                            executeConnectAnalyzeUrl(url, null)
                        },
                        httpConnectBytesRequest = { url ->
                            // getByteArray/getInputStream bypass text-only bodyJs and XML handling.
                            executeConnectAnalyzeUrl(url, null, rawBytes = true)
                        },
                        httpConnectBytesStreamRequest = { url, consumeBody ->
                            // downloadFile consumes the raw AnalyzeUrl stream and closes it after copying.
                            executeConnectAnalyzeUrl(
                                url,
                                null,
                                rawBytes = true,
                                streamConsumer = consumeBody,
                            )
                        },
                        ruleStringReader = { rule ->
                            val document = SourceDocument(url = currentRuleBaseUrl, body = currentRuleContent)
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                                is EngineResult.Failure -> parsed.rethrowAsRhinoHostFailure()
                                is EngineResult.Success ->
                                    LegadoRuleExpressionDispatcher.firstScalarValue(rule, parsed.value).orEmpty()
                            }
                        },
                        ruleStringReaderWithContent = { rule, content ->
                            val document = SourceDocument(url = currentRuleBaseUrl, body = content)
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                                is EngineResult.Failure -> parsed.rethrowAsRhinoHostFailure()
                                is EngineResult.Success ->
                                    LegadoRuleExpressionDispatcher.firstScalarValue(rule, parsed.value).orEmpty()
                            }
                        },
                        ruleStringListReader = { rule ->
                            val document = SourceDocument(url = currentRuleBaseUrl, body = currentRuleContent)
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                                is EngineResult.Failure -> parsed.rethrowAsRhinoHostFailure()
                                is EngineResult.Success -> parsed.value
                            }
                        },
                        ruleStringListReaderWithContent = { rule, content ->
                            val document = SourceDocument(url = currentRuleBaseUrl, body = content)
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                                is EngineResult.Failure -> parsed.rethrowAsRhinoHostFailure()
                                is EngineResult.Success -> parsed.value
                            }
                        },
                        ruleElementReader = { rule ->
                            val document = SourceDocument(url = currentRuleBaseUrl, body = currentRuleContent)
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluateElements(document, rule)) {
                                is EngineResult.Failure -> parsed.rethrowAsRhinoHostFailure()
                                is EngineResult.Success ->
                                    LegadoSourceElement.fromSelection(parsed.value, document.url).firstOrNull()
                            }
                        },
                        ruleElementReaderWithContent = { rule, content ->
                            val document = SourceDocument(url = currentRuleBaseUrl, body = content)
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluateElements(document, rule)) {
                                is EngineResult.Failure -> parsed.rethrowAsRhinoHostFailure()
                                is EngineResult.Success ->
                                    LegadoSourceElement.fromSelection(parsed.value, document.url).firstOrNull()
                            }
                        },
                        ruleElementsReader = { rule ->
                            val document = SourceDocument(url = currentRuleBaseUrl, body = currentRuleContent)
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluateElements(document, rule)) {
                                is EngineResult.Failure -> parsed.rethrowAsRhinoHostFailure()
                                is EngineResult.Success ->
                                    LegadoSourceElementList(LegadoSourceElement.fromSelection(parsed.value, document.url))
                            }
                        },
                        ruleElementsReaderWithContent = { rule, content ->
                            val document = SourceDocument(url = currentRuleBaseUrl, body = content)
                            when (val parsed = LegadoRuleExpressionDispatcher.evaluateElements(document, rule)) {
                                is EngineResult.Failure -> parsed.rethrowAsRhinoHostFailure()
                                is EngineResult.Success ->
                                    LegadoSourceElementList(LegadoSourceElement.fromSelection(parsed.value, document.url))
                            }
                        },
                        contentWriter = { content -> currentRuleContent = content },
                        baseUrlWriter = { baseUrl -> if (!baseUrl.isNullOrBlank()) currentRuleBaseUrl = baseUrl },
                        baseUrlProvider = { currentRuleBaseUrl },
                        localFileStore = sourceLocalFileStore,
                        downloadFileTypeResolver = { url ->
                            when (val resolved = LegadoUrlResolver.resolve(
                                baseUrl = currentRuleBaseUrl,
                                ruleUrl = url,
                                scriptsAlreadyEvaluated = true,
                            )) {
                                is EngineResult.Success -> resolved.value.type
                                is EngineResult.Failure -> null
                            }
                        },
                        webViewUserAgent = webViewUserAgent,
                        sourceKey = source.id,
                        concurrentRateUpdater = sourceConcurrentRateUpdater,
                        sourceContextProvider = { sourceExtensions[source.id] },
                        sourceRawJson = source.rawJson,
                        evaluationJob = evaluationJob,
                        androidIdProvider = androidIdProvider,
                        hostCapabilities = activeSourceHostCapabilities,
                        isMainThreadProvider = isMainThreadProvider,
                    )
                    connectJavaBridge = javaBridge
                    // The source-specific java binding is installed after the pinned source scope is selected.
                    connectCookieBridge = RhinoSourceCookieExtensions(
                        cookieReader = { url -> sourceCookieReader(source.id, url) },
                        cookieRemover = { url -> sourceCookieRemover(source.id, url) },
                        cookieWriter = { url, value -> sourceCookieWriter(source.id, url, value) },
                        cookieReplacer = { url, value -> sourceCookieReplacer(source.id, url, value) },
                    )
                    activeCookieBinding = if (io.legado.app.help.http.CookieStore.isInstalled()) {
                        io.legado.app.help.http.CookieStore
                    } else {
                        connectCookieBridge
                    }
                    val activeSourceNavigationContext = currentCoroutineContext()
                    val sourceBridge = sourceExtensions.computeIfAbsent(source.id) {
                        RhinoSourceLoginExtensions(
                            sourceId = source.id,
                            store = sourceLoginSessionStore,
                            sourceKeyValueStore = sourceKeyValueStore,
                            sourceKey = source.id,
                            cookieRemover = { sourceId, key -> sourceCookieRemover(sourceId, key) },
                            cookieReplacer = { sourceId, key, cookie ->
                                sourceCookieReplacer(sourceId, key, cookie)
                            },
                            loginUrl = source.loginUrl,
                            loginUi = source.loginUi,
                            sourceModel = source,
                            concurrentRateUpdater = sourceConcurrentRateUpdater,
                            sourceNavigationContext = activeSourceNavigationContext,
                            isMainThreadProvider = isMainThreadProvider,
                            sourceTag = source.name,
                        )
                    }
                    sourceBridge.updateEvaluationCallbacks(
                        loginInfoMapInitializer = { evaluateLegacyLoginUiDefaults() },
                        loginRunner = { runBaseSourceLogin() },
                        headerMapProvider = { hasLoginHeader -> evaluateBaseSourceHeaderMap(hasLoginHeader) },
                        sourceScriptEvaluator = { script -> evaluateBaseSourceScript(script).first },
                        sourceScriptEvaluatorWithBindings = { script, bindingsConfig ->
                            evaluateBaseSourceScript(script, bindingsConfig = bindingsConfig).first
                        },
                        loginUiV2Evaluator = { stateJson, book, chapter ->
                            evaluateLoginUiV2(stateJson, book, chapter)
                        },
                        loginActionV2Evaluator = { action, stateJson, formJson, book, chapter ->
                            evaluateLoginActionV2(action, stateJson, formJson, book, chapter)
                        },
                        refreshExploreAction = { activeSourceHostCapabilities.refreshExplore() },
                        refreshJSLibAction = { invalidateSourceScriptScopes(source) },
                        batchContextProvider = { activeSourceHostCapabilities.currentBatchContext() },
                    )
                    sourceBridge.updateSourceModel(source)
                    sourceBridge.updateSourceNavigationContext(activeSourceNavigationContext)
                    connectSourceBridge = sourceBridge
                    val nestedEvaluate = NestedAnalyzeUrlEvaluator { nestedScript, nestedResult, nestedBaseUrl ->
                        evaluateNestedAnalyzeUrlScript(nestedScript, nestedResult, nestedBaseUrl)
                    }
                    val nestedTransport: (suspend () -> SourceHttpResponse) -> SourceHttpResponse =
                        { request -> httpBridge.execute(request) }
                    val nestedAjaxRequest = sourceAjaxHostCall?.let { hostCall ->
                        SourceNestedAjaxRequest { sourceBase, urlAndOptions, callTimeoutMillis ->
                            hostCall(
                                source, sourceBase, currentRuleBaseUrl, urlAndOptions, callTimeoutMillis,
                                false, false, nestedEvaluate, nestedTransport,
                            ).body
                        }
                    }
                    val nestedAjaxBatchRequest = sourceAjaxHostCall?.let { hostCall ->
                        SourceNestedAjaxBatchRequest { sourceBase, urlList, skipRateLimit, callTimeoutMillis, isTest ->
                            if (urlList.isEmpty()) {
                                emptyArray()
                            } else {
                                // The Java helper is synchronous and owns the active Rhino Context.
                                // Network work may run concurrently, but URL/body JS must be
                                // marshalled back to this caller thread before it touches ScriptBindings.
                                val ownerThread = Thread.currentThread()
                                val pendingScripts = LinkedBlockingQueue<RhinoNestedBatchScriptTask>()
                                val terminalFailure = AtomicReference<Throwable?>(null)
                                val dispatchNestedEvaluation = NestedAnalyzeUrlEvaluator { script, scriptResult, scriptBaseUrl ->
                                    if (Thread.currentThread() === ownerThread) {
                                        nestedEvaluate(script, scriptResult, scriptBaseUrl)
                                    } else {
                                        val task = RhinoNestedBatchScriptTask(script, scriptResult, scriptBaseUrl)
                                        synchronized(pendingScripts) {
                                            terminalFailure.get()?.let { throw it }
                                            pendingScripts.offer(task)
                                        }
                                        try {
                                            task.completion.get()
                                        } catch (interrupted: InterruptedException) {
                                            Thread.currentThread().interrupt()
                                            throw CancellationException("Nested AJAX script handoff was interrupted").also {
                                                it.initCause(interrupted)
                                            }
                                        } catch (failure: ExecutionException) {
                                            throw failure.cause ?: failure
                                        }
                                    }
                                }
                                val ownerContext = sourceBase.getSourceNavigationContext()
                                    .minusKey(ContinuationInterceptor)
                                runBlocking(ownerContext) {
                                    val semaphore = Semaphore(AppConfig.threadCount.coerceAtLeast(1))
                                    coroutineScope {
                                        val responses = arrayOfNulls<SourceHttpResponse>(urlList.size)
                                        val requests = urlList.mapIndexed { index, url ->
                                            async(Dispatchers.IO) {
                                                semaphore.withPermit {
                                                    responses[index] = hostCall(
                                                        source, sourceBase, currentRuleBaseUrl, url, callTimeoutMillis,
                                                        skipRateLimit, isTest, dispatchNestedEvaluation, nestedTransport,
                                                    )
                                                }
                                            }
                                        }
                                        try {
                                            while (requests.any { !it.isCompleted }) {
                                                currentCoroutineContext().ensureActive()
                                                val task = try {
                                                    pendingScripts.poll(10, TimeUnit.MILLISECONDS)
                                                } catch (interrupted: InterruptedException) {
                                                    Thread.currentThread().interrupt()
                                                    throw CancellationException("Nested AJAX batch was interrupted").also {
                                                        it.initCause(interrupted)
                                                    }
                                                } ?: continue
                                                try {
                                                    task.completion.complete(nestedEvaluate(task.script, task.scriptResult, task.baseUrl))
                                                } catch (failure: Throwable) {
                                                    task.completion.completeExceptionally(failure)
                                                    if (failure is CancellationException) throw failure
                                                }
                                            }
                                            requests.awaitAll()
                                            responses.map { requireNotNull(it).toStrResponse() }.toTypedArray()
                                        } catch (failure: Throwable) {
                                            synchronized(pendingScripts) {
                                                terminalFailure.set(failure)
                                                while (true) {
                                                    val pending = pendingScripts.poll() ?: break
                                                    pending.completion.completeExceptionally(failure)
                                                }
                                            }
                                            requests.forEach { it.cancel() }
                                            throw failure
                                        }
                                    }
                                }
                            }
                        }
                    }
                    activeBaseSourceBinding = sourceBridge.getPinnedSourceForRuntime(
                        sourceJsoupRequest = { method, url, body, headers, timeoutMillis ->
                            httpBridge.execute {
                                sourceHttpRequestForJsoup(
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
                        sourceNestedAjaxRequest = nestedAjaxRequest,
                        sourceNestedAjaxBatchRequest = nestedAjaxBatchRequest,
                    )
                    val pinnedBookSource = sourceBridge.getPinnedBookSource()
                    sharedScope = pinnedSourceSharedScope(
                        sharedJsScopeManager,
                        jsLib,
                        pinnedBookSource,
                        source,
                        evaluationContext,
                    )
                    // Keep each invocation isolated in a fresh child scope while the pinned
                    // source owner controls the identity-keyed CryptoJS parent scope.
                    val invocationScope = ScriptBindings().apply { chainTo(sharedScope, sourceSharedGlobal) }
                    scope = invocationScope
                    bindings.forEach { (name, value) ->
                        invocationScope[name] = if (name == "page" && value is String) value.toIntOrNull() ?: value else value
                    }
                    activeSourceBinding = activeBaseSourceBinding
                    activeJavaBinding = when {
                        pinnedBookSource == null -> javaBridge
                        pinnedBookSource.isJsSource() -> JsSourceEngine(
                            pinnedBookSource,
                            activeSourceNavigationContext,
                            activeBaseSourceBinding ?: pinnedBookSource,
                            { activeSourceHostCapabilities.currentBatchContext() },
                        )
                        else -> activeBaseSourceBinding ?: javaBridge
                    }
                    activeSourceBinding?.let { RhinoWrapFactory.register(it.javaClass, NativeBaseSource.factory) }
                    // Ordinary sources use the pinned BaseSource as java; pure-JS sources use
                    // JsSourceEngine with the same context-bound source and typed batch provider.
                    invocationScope["java"] = activeJavaBinding
                    // Pinned JsSourceEngine.buildScope binds the retained BookSource itself
                    // to source/sourceApi. Its separate sourceBinding is only the navigation-
                    // aware BaseSource used by java helpers and nested AnalyzeUrl requests.
                    val rootSourceBinding = if (pinnedBookSource?.isJsSource() == true) {
                        pinnedBookSource
                    } else {
                        activeSourceBinding
                    }
                    invocationScope["source"] = rootSourceBinding
                    invocationScope["sourceApi"] = rootSourceBinding
                    invocationScope["cookie"] = activeCookieBinding
                    connectCacheBridge = cacheExtensions.computeIfAbsent(source.id) { RhinoSourceCacheExtensions(sourceKeyValueStore, sourceFileCacheStore) }
                    io.legado.app.help.CacheManager.install(connectCacheBridge)
                    invocationScope["cache"] = io.legado.app.help.CacheManager
    
                        // jsLib is installed in the separate shared scope used by
                        // JsSourceEngine creates a fresh scope and evaluates mainJs before each
                        // function script; AnalyzeUrl/BaseSource helper scopes skip mainJs.
                        // BaseSource.evalLoginUiV2 builds one script containing getLoginJs()
                        // (mainJs for pure-JS BookSource) followed by the loginUi call. In that
                        // case mainJs must run exactly once in the same fresh scope; evaluating it
                        // separately first would redeclare top-level const/let bindings.
                        val mainJsIsAlreadyInScript = mainJs.isNotBlank() && script.startsWith(mainJs)
                        if (!freshScriptBindings && mainJs.isNotBlank() && !mainJsIsAlreadyInScript) {
                            RhinoSourceScriptCompileCache.evalSuspend(RhinoRegexCompatibility.normalize(mainJs), invocationScope)
                        }
                        CompletedRhinoEvaluation(
                            RhinoSourceScriptCompileCache.evalSuspend(RhinoRegexCompatibility.normalize(script), invocationScope),
                        )
                        } catch (error: Exception) {
                            // A Rhino wrapper may hide a nested host timeout. First check the
                            // evaluation Job: real parent cancellation must win over any nested
                            // timeout in the wrapper chain. If the parent is still active, map a
                            // nested host timeout to the same bounded RULE_TIMEOUT result.
                            currentCoroutineContext().ensureActive()
                            if (findTimeoutCancellationCause(error) != null) {
                                return@run RhinoEvaluationTimedOut
                            }
                            findCancellationCause(error)?.let { throw it }
                            throw error
                        } finally {
                            try {
                                httpBridge.close()
                            } finally {
                                connectSourceBridge?.clearRuntimeEvaluationState()
                            }
                        }
                    }
                } finally {
                    // Request bindings must not leak into the persistent source scope.
                    scope?.let { activeScope -> bindings.keys.forEach(activeScope::delete) }
                }
                if (timedResult === RhinoEvaluationTimedOut) {
                    return@withLock EngineResult.Failure(
                        EngineErrorCode.RULE_TIMEOUT,
                        "Source JavaScript host operation timed out",
                    )
                }
                val result = (timedResult as CompletedRhinoEvaluation).value
                if (serializeByteArrayResult) {
                    val bytes = result as? ByteArray ?: return@withLock EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "Source coverDecodeJs must return a byte array",
                    )
                    EngineResult.Success(java.util.Base64.getEncoder().encodeToString(bytes))
                } else {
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
                                    "Source JavaScript result has an unsupported value type",
                                )
                        }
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
    }

    override suspend fun getString(source: BookSource, key: String): EngineResult<String?> {
        return sourceLocks.withLock(source.id) {
            EngineResult.Success(sourceKeyValueStore.get(source.id, key))
        }
    }

    override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
        return sourceLocks.withLock(source.id) {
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
    /**
     * Pinned SharedJsScope.remove(jsLib): clear the shared library scope, its remote URL
     * cache entries and all global-state namespaces derived from that library.
     */
    private fun invalidateSourceScriptScopes(source: BookSource) {
        if (source.id.isBlank()) return
        sharedJsScopeManager.remove(source.jsLib)
        sourceExtensions.remove(source.id)
    }

    suspend fun clearSourceState(sourceId: String) {
        if (sourceId.isBlank()) return
        // Reinstall the process-global pinned registry before removing source namespaces.
        // Another runtime may have replaced the active manager since this instance last ran.
        sharedJsScopeManager
        sourceLocks.withLock(sourceId) {
            // SharedJsScope and ScriptBindings global-state generations are process-global.
            // Derive the pinned source identity instead of relying on this runtime instance
            // having evaluated the source first; another runtime may own the live scope.
            ScriptBindings.removeSharedGlobalStatesBySource(
                PINNED_BOOK_SOURCE_RUNTIME_CLASS,
                remoteJsLibCacheKey(sourceId),
            )
            sourceExtensions.remove(sourceId)
            // Legado CacheManager/ACache entries are app-global, not source-owned.
            cacheExtensions.remove(sourceId)
            sourceKeyValueStore.clearSource(sourceId)
            sourceFileCacheStore.clearSource(sourceId)
            sourceLoginSessionStore.clearSource(sourceId)
        }
    }

    private companion object {
        /** CacheManager.install mutates process-global state; all Rhino entry points share this gate. */
        val cacheManagerExecutionLock = Mutex()

        fun arrayResultToHtml(value: Any?): String? {
            val values = when (value) {
                is Iterable<*> -> value.toList()
                is Array<*> -> value.toList()
                is org.htmlunit.corejs.javascript.Scriptable -> {
                    val length = (org.htmlunit.corejs.javascript.ScriptableObject.getProperty(value, "length") as? Number)
                        ?.toInt() ?: return null
                    (0 until length).map { index ->
                        org.htmlunit.corejs.javascript.ScriptableObject.getProperty(value, index.toString())
                    }
                }
                else -> return null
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
            val ids = value.ids
            return JsonObject().apply {
                ids.forEach { rawKey ->
                    val key = rawKey.toString()
                    val item = org.htmlunit.corejs.javascript.ScriptableObject.getProperty(value, key)
                    add(key, scriptableValueToJson(item, depth + 1))
                }
            }
        }

        private fun scriptableValueToJson(value: Any?, depth: Int): JsonElement {
            return when (value) {
                null -> JsonNull.INSTANCE
                is String, is CharSequence -> JsonPrimitive(value.toString())
                is Number -> JsonPrimitive(value)
                is Boolean -> JsonPrimitive(value)
                is NativeArray -> {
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

        val BINDING_NAME = Regex("[A-Za-z_$][A-Za-z0-9_$]{0,63}")
        val sourceLocks = SourceMutexRegistry()
    }
}


/** Process-wide weak registry so source deletion invalidates every live runtime instance. */
internal object RhinoSourceRuntimeRegistry {
    private val lock = Any()
    private val runtimes = mutableListOf<java.lang.ref.WeakReference<RhinoSourceScriptRuntime>>()

    fun register(runtime: RhinoSourceScriptRuntime) {
        synchronized(lock) {
            val live = runtimes.mapNotNull { it.get() }.filterNot { it === runtime }
            runtimes.clear()
            live.forEach { runtimes += java.lang.ref.WeakReference(it) }
            runtimes += java.lang.ref.WeakReference(runtime)
        }
    }

    fun clearSourceStateBlocking(sourceId: String) {
        if (sourceId.isBlank()) return
        val targets = synchronized(lock) {
            val live = runtimes.mapNotNull { it.get() }
            runtimes.removeAll { it.get() == null }
            live
        }
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            var failure: Throwable? = null
            targets.forEach { runtime ->
                try {
                    runtime.clearSourceState(sourceId)
                } catch (error: Throwable) {
                    if (failure == null) failure = error else failure?.addSuppressed(error)
                }
            }
            failure?.let { throw it }
        }
    }
}
