package app.badcat.client.runtime

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import app.badcat.client.FileBookSourceCatalog
import app.badcat.client.FileReplaceRuleCatalog
import app.badcat.client.BadcatAdMarkCatalog
import app.badcat.client.BadcatPurificationSettingsStore
import app.badcat.engine.BookTextReplacement
import app.badcat.engine.CatalogLegadoBookTextReplacement
import app.badcat.engine.BookSourceSearchUrlResolver
import app.badcat.engine.OkHttpSourceRequestClient
import app.badcat.engine.ReadingEngine
import app.badcat.engine.SourceBookDetailService
import app.badcat.engine.SourceChapterContentService
import app.badcat.engine.SourceExploreService
import app.badcat.engine.SourceReadingEngine
import app.badcat.engine.SourceSearchService
import app.badcat.engine.SourceTocService
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpRequestDiagnostic
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.SourceRuntimeDiagnostics
import app.badcat.engine.SourceScriptEvaluationDiagnostic
import app.badcat.engine.sourceIdentityHashForDiagnostics
import app.badcat.engine.SourceRequestFactory
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.LegadoWebViewRequest
import app.badcat.engine.WebUrlResolver
import app.badcat.engine.EngineResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Builds the Android host's shared, multi-source reading-engine graph.
 *
 * All four source services share one gateway whose embedded evaluator is
 * selected from the BookSource supplied to each request. The source catalog
 * remains app-private and durable. Legado title/content replacement is part of
 * the chapter pipeline; original Badcat WebView injection and AdMark state are
 * exposed through a separate coordinator created by this same factory.
 */
private const val MAX_SOURCE_AJAX_RESPONSE_CHARS = 8 * 1024 * 1024

/** Pinned AnalyzeUrl.ajax returns the response body even for non-2xx HTTP status codes. */
internal fun sourceAjaxResponseBody(response: SourceHttpResponse): String? {
    require(response.body.length <= MAX_SOURCE_AJAX_RESPONSE_CHARS) {
        "java.ajax response exceeds the size limit"
    }
    return response.body.takeIf { response.bodyPresent }
}

/** Pure projection for the pinned AnalyzeUrl → BackstageWebView host boundary. */
internal fun createSourceWebViewRequest(
    source: app.badcat.engine.BookSource,
    request: LegadoWebViewRequest,
    defaultUserAgent: String,
    cookieHeader: String,
): SourceWebViewRequest {
    val userAgent = request.headers.entries.firstOrNull {
        it.key.equals("User-Agent", ignoreCase = true)
    }?.value?.takeIf(String::isNotBlank) ?: defaultUserAgent
    return SourceWebViewRequest(
        sourceId = source.id,
        sourceName = source.name,
        url = request.url,
        html = request.html,
        javascript = request.javascript,
        userAgent = userAgent,
        headers = request.headers,
        cookieHeader = cookieHeader,
        delayMillis = request.delayMillis,
        timeoutMillis = request.timeoutMillis,
        sourceRegex = request.sourceRegex,
    )
}

/** Opt-in transport decorator; it records timings without retaining request URLs or headers. */
internal class ObservedSourceRequestClient(
    private val delegate: SourceRequestClient,
    private val diagnostics: SourceRuntimeDiagnostics,
) : SourceRequestClient {
    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
        val startedAt = System.nanoTime()
        var statusCode: Int? = null
        var errorCode: String? = null
        try {
            val result = delegate.execute(request)
            when (result) {
                is EngineResult.Success -> {
                    statusCode = result.value.statusCode
                    if (result.value.statusCode !in 200..299) errorCode = "HTTP_STATUS"
                }
                is EngineResult.Failure -> errorCode = result.cause?.let { "${result.code.name}:${it.javaClass.simpleName}" } ?: result.code.name
            }
            return result
        } catch (cancelled: CancellationException) {
            errorCode = if (cancelled is kotlinx.coroutines.TimeoutCancellationException) "TIMEOUT" else "CANCELLED"
            throw cancelled
        } catch (failure: Throwable) {
            errorCode = failure.javaClass.simpleName
            throw failure
        } finally {
            runCatching {
                diagnostics.onHttpRequest(
                    SourceHttpRequestDiagnostic(
                        sourceIdentityHash = sourceIdentityHashForDiagnostics(request.sourceId),
                        elapsedMillis = ((System.nanoTime() - startedAt) / 1_000_000L).coerceAtLeast(0L),
                        httpStatusCode = statusCode,
                        errorCode = errorCode,
                    ),
                )
            }
        }
    }
}

/** Opt-in decorator used by the real-source diagnostic harness; normal runtime calls are untouched. */
internal class ObservedSourceScriptRuntime(
    private val delegate: SourceScriptRuntime,
    private val diagnostics: SourceRuntimeDiagnostics,
) : SourceScriptRuntime {
    override suspend fun evaluate(
        source: app.badcat.engine.BookSource,
        script: String,
        bindings: Map<String, String>,
    ): EngineResult<String> {
        val startedAt = System.nanoTime()
        var errorCode: String? = null
        try {
            val result = delegate.evaluate(source, script, bindings)
            if (result is EngineResult.Failure) errorCode = result.cause?.let { "${result.code.name}:${it.javaClass.simpleName}" } ?: result.code.name
            return result
        } catch (cancelled: CancellationException) {
            errorCode = if (cancelled is kotlinx.coroutines.TimeoutCancellationException) "TIMEOUT" else "CANCELLED"
            throw cancelled
        } catch (failure: Throwable) {
            errorCode = failure.javaClass.simpleName
            throw failure
        } finally {
            runCatching {
                diagnostics.onScriptEvaluation(
                    SourceScriptEvaluationDiagnostic(
                        sourceIdentityHash = sourceIdentityHashForDiagnostics(source.id),
                        elapsedMillis = ((System.nanoTime() - startedAt) / 1_000_000L).coerceAtLeast(0L),
                        errorCode = errorCode,
                    ),
                )
            }
        }
    }

    override suspend fun getString(
        source: app.badcat.engine.BookSource,
        key: String,
    ): EngineResult<String?> = delegate.getString(source, key)

    override suspend fun putString(
        source: app.badcat.engine.BookSource,
        key: String,
        value: String,
    ): EngineResult<Unit> = delegate.putString(source, key, value)
}

class BadcatReadingEngineFactory(
    private val context: Context,
    private val requestClient: SourceRequestClient? = null,
    private val scriptRuntime: SourceScriptRuntime? = null,
    private val bookTextReplacement: BookTextReplacement = BookTextReplacement { text -> text },
    private val loginSessionStore: SourceLoginSessionStore = SharedPreferencesSourceLoginSessionStore(context.applicationContext),
    private val blockSourceNavigation: Boolean = false,
    private val runtimeDiagnostics: SourceRuntimeDiagnostics? = null,
) {
    private val catalog = FileBookSourceCatalog(context.applicationContext) { sourceId ->
        HostSourceLifecycleCoordinator.invalidateSource(sourceId)
    }
    private val replaceRuleCatalog = FileReplaceRuleCatalog(context.applicationContext)
    private val badcatPurificationSettings = BadcatPurificationSettingsStore(context.applicationContext)
    private val badcatAdMarkCatalog = BadcatAdMarkCatalog(context.applicationContext)
    private val sourceCookieStore by lazy {
        SharedPreferencesSourceCookieJar(context.applicationContext)
    }
    private val pinnedCryptoJsScript by lazy {
        context.applicationContext.assets.open("scripts/cryptojs.min.js")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
    }

    fun create(): ReadingEngine {
        val baseTransport = requestClient ?: OkHttpSourceRequestClient(
            cookieJarProvider = { sourceCookieStore },
        )
        val transport = if (runtimeDiagnostics == null) {
            baseTransport
        } else {
            ObservedSourceRequestClient(baseTransport, runtimeDiagnostics)
        }
        val durableRequestClient = SourceLoginSessionRequestClient(transport, loginSessionStore)
        val defaultWebViewUserAgent = android.webkit.WebSettings.getDefaultUserAgent(context.applicationContext)
        val sourceWebViewHost = AndroidSourceWebViewHost(
            context.applicationContext,
            cookieReader = { _, url -> sourceCookieStore.getCookie(url) },
            cookieWriter = { _, url, cookie -> sourceCookieStore.setCookie(url, cookie) },
        )
        lateinit var activeScriptRuntime: SourceScriptRuntime
        val delegateScriptRuntime = scriptRuntime ?: RhinoSourceScriptRuntime(
            webViewUserAgent = defaultWebViewUserAgent,
            sourceBrowserDialogHost = app.badcat.client.SourceBrowserDialogHost(),
            sourceWebViewHost = sourceWebViewHost,
            sourceUiNavigationAllowed = { _, coroutineContext ->
                !shouldSuppressSourceNavigation(blockSourceNavigation, coroutineContext)
            },
            sourceKeyValueStore = SharedPreferencesSourceScriptKeyValueStore(context.applicationContext),
            sourceFileCacheStore = FileSourceScriptCacheStore(context.applicationContext),
            sourceFileRoot = context.externalCacheDir ?: context.cacheDir,
            androidIdProvider = {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
            },
            refreshBookInfoAction = { sourceId -> dispatchSourceRefresh(context, ACTION_REFRESH_BOOK_INFO, sourceId) },
            refreshBookTocAction = { sourceId -> dispatchSourceRefresh(context, ACTION_REFRESH_BOOK_TOC, sourceId) },
            refreshContentAction = { sourceId -> dispatchSourceRefresh(context, ACTION_REFRESH_BOOK_CONTENT, sourceId) },
            toastPresenter = { message, long ->
                val appContext = context.applicationContext
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(
                        appContext,
                        message,
                        if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            sourceLoginSessionStore = loginSessionStore,
            sourceCookieReader = { _, url ->
                sourceCookieStore.getCookie(url)
            },
            sourceCookieRemover = { _, url ->
                sourceCookieStore.removeCookie(url)
            },
            sourceCookieWriter = { _, url, cookie ->
                sourceCookieStore.setCookie(url, cookie)
            },
            sourceCookieReplacer = { _, url, cookie ->
                sourceCookieStore.replaceCookie(url, cookie)
            },
            sourceLoginCookieWriter = { _, sourceKey, cookie ->
                sourceCookieStore.mergeLoginCookieHeader(sourceKey, cookie)
            },
            sourceLoginCookieRemover = { _, sourceKey ->
                sourceCookieStore.removeCookie(sourceKey)
            },
            sourceCookieClearer = { sourceId ->
                sourceCookieStore.clearDomain(sourceId)
            },
            sourceCookieKeyRemover = { _, url, key ->
                sourceCookieStore.removeCookie(url, key)
            },
            sourceAjax = { source, baseUrl, urlAndOptions ->
                val resolved = when (val parsed = LegadoUrlResolver.resolve(baseUrl, urlAndOptions)) {
                    is EngineResult.Failure -> throw parsed.cause ?: IllegalArgumentException(parsed.message)
                    is EngineResult.Success -> parsed.value
                }
                val request = when (val created = SourceRequestFactory.create(source, resolved)) {
                    is EngineResult.Failure -> throw created.cause ?: IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        // Leave an unspecified timeout unset so the source transport uses its 60s upstream-compatible default.
                        timeoutMillis = created.value.timeoutMillis,
                        retryCount = created.value.retryCount.coerceAtMost(3),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw result.cause ?: IllegalStateException(result.message)
                    is EngineResult.Success -> {
                        sourceAjaxResponseBody(result.value).orEmpty()
                    }
                }
            },
            sourceAjaxWithTimeout = { source, baseUrl, urlAndOptions, callTimeoutMillis ->
                require(callTimeoutMillis in 1L..120_000L) { "java.ajax timeout must be between 1ms and 120000ms" }
                val resolved = when (val result = LegadoUrlResolver.resolve(baseUrl, urlAndOptions)) {
                    is EngineResult.Success -> result.value
                    is EngineResult.Failure -> throw IllegalArgumentException(result.message, result.cause)
                }
                val request = when (val result = SourceRequestFactory.create(source, resolved)) {
                    is EngineResult.Success -> result.value.copy(
                        timeoutMillis = callTimeoutMillis,
                        retryCount = result.value.retryCount.coerceAtMost(3),
                    )
                    is EngineResult.Failure -> throw IllegalArgumentException(result.message, result.cause)
                }
                when (val response = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Success -> {
                        sourceAjaxResponseBody(response.value).orEmpty()
                    }
                    is EngineResult.Failure -> throw response.cause ?: IllegalStateException(response.message)
                }
            },
            sourceGet = { source, baseUrl, url, headers ->
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    headers = headers,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        // Preserve source/URL timeout options; otherwise use the pinned 60s base client.
                        timeoutMillis = created.value.timeoutMillis,
                        followRedirects = true,
                        retryCount = maxOf(created.value.retryCount, 1),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequest = { source, baseUrl, method, url, body, headers ->
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    method = method,
                    headers = headers,
                    body = body,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        // Pinned JsExtensions get/head/post default to 30 seconds.
                        timeoutMillis = 30_000L,
                        followRedirects = false,
                        retryCount = maxOf(created.value.retryCount, if (method.equals("GET", true) || method.equals("HEAD", true)) 1 else 0),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestNoRedirectWithTimeout = { source, baseUrl, method, url, body, headers, callTimeoutMillis ->
                require(callTimeoutMillis in 1L..Int.MAX_VALUE.toLong()) {
                    "HTTP timeout must be between 1ms and ${Int.MAX_VALUE}ms"
                }
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    method = method,
                    headers = headers,
                    body = body,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        timeoutMillis = callTimeoutMillis,
                        followRedirects = false,
                        retryCount = maxOf(
                            created.value.retryCount,
                            if (method.equals("GET", true) || method.equals("HEAD", true)) 1 else 0,
                        ),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestWithTimeout = { source, baseUrl, method, url, body, headers, callTimeoutMillis ->
                require(callTimeoutMillis in 1L..Int.MAX_VALUE.toLong()) {
                    "connect callTimeout must be between 1ms and ${Int.MAX_VALUE}ms"
                }
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    method = method,
                    headers = headers,
                    body = body,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        timeoutMillis = callTimeoutMillis,
                        followRedirects = true,
                        retryCount = maxOf(
                            created.value.retryCount,
                            if (method.equals("GET", true) || method.equals("HEAD", true)) 1 else 0,
                        ),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceAjaxWithResolvedHeaders = { source, baseUrl, urlAndOptions, sourceHeaders ->
                val resolved = when (val parsed = LegadoUrlResolver.resolve(baseUrl, urlAndOptions)) {
                    is EngineResult.Failure -> throw parsed.cause ?: IllegalArgumentException(parsed.message)
                    is EngineResult.Success -> parsed.value
                }
                val request = when (val created = SourceRequestFactory.create(source, resolved, sourceHeaders)) {
                    is EngineResult.Failure -> throw created.cause ?: IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(retryCount = created.value.retryCount.coerceAtMost(3))
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw result.cause ?: IllegalStateException(result.message)
                    is EngineResult.Success -> sourceAjaxResponseBody(result.value).orEmpty()
                }
            },
            sourceAjaxWithTimeoutAndResolvedHeaders = { source, baseUrl, urlAndOptions, timeout, sourceHeaders ->
                require(timeout in 1L..120_000L) { "java.ajax timeout must be between 1ms and 120000ms" }
                val resolved = when (val parsed = LegadoUrlResolver.resolve(baseUrl, urlAndOptions)) {
                    is EngineResult.Failure -> throw parsed.cause ?: IllegalArgumentException(parsed.message)
                    is EngineResult.Success -> parsed.value
                }
                val request = when (val created = SourceRequestFactory.create(source, resolved, sourceHeaders)) {
                    is EngineResult.Failure -> throw created.cause ?: IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        timeoutMillis = timeout,
                        retryCount = created.value.retryCount.coerceAtMost(3),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw result.cause ?: IllegalStateException(result.message)
                    is EngineResult.Success -> sourceAjaxResponseBody(result.value).orEmpty()
                }
            },
            sourceGetWithResolvedHeaders = { source, baseUrl, url, requestHeaders, sourceHeaders ->
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    headers = requestHeaders,
                    sourceHeaders = sourceHeaders,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        followRedirects = true,
                        retryCount = maxOf(created.value.retryCount, 1),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestWithResolvedHeaders = { source, baseUrl, method, url, body, requestHeaders, sourceHeaders ->
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    method = method,
                    headers = requestHeaders,
                    body = body,
                    sourceHeaders = sourceHeaders,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        timeoutMillis = 30_000L,
                        followRedirects = false,
                        retryCount = maxOf(
                            created.value.retryCount,
                            if (method.equals("GET", true) || method.equals("HEAD", true)) 1 else 0,
                        ),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestWithTimeoutAndResolvedHeaders = { source, baseUrl, method, url, body, requestHeaders, timeout, sourceHeaders ->
                if (timeout != null) require(timeout in 1L..Int.MAX_VALUE.toLong()) {
                    "connect callTimeout must be between 1ms and ${Int.MAX_VALUE}ms"
                }
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    method = method,
                    headers = requestHeaders,
                    body = body,
                    sourceHeaders = sourceHeaders,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        timeoutMillis = timeout ?: created.value.timeoutMillis,
                        followRedirects = true,
                        retryCount = maxOf(
                            created.value.retryCount,
                            if (method.equals("GET", true) || method.equals("HEAD", true)) 1 else 0,
                        ),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestNoRedirectWithResolvedHeaders = { source, baseUrl, method, url, body, requestHeaders, timeout, sourceHeaders ->
                if (timeout != null) require(timeout in 1L..Int.MAX_VALUE.toLong()) {
                    "HTTP timeout must be between 1ms and ${Int.MAX_VALUE}ms"
                }
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    method = method,
                    headers = requestHeaders,
                    body = body,
                    sourceHeaders = sourceHeaders,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        timeoutMillis = timeout ?: 30_000L,
                        followRedirects = false,
                        retryCount = maxOf(
                            created.value.retryCount,
                            if (method.equals("GET", true) || method.equals("HEAD", true)) 1 else 0,
                        ),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            cryptoJsScript = pinnedCryptoJsScript,
        )
        activeScriptRuntime = if (runtimeDiagnostics == null) {
            delegateScriptRuntime
        } else {
            ObservedSourceScriptRuntime(delegateScriptRuntime, runtimeDiagnostics)
        }
        // Register the concrete Rhino runtime so source invalidation can still reach clearSourceState().
        HostSourceLifecycleCoordinator.registerRuntime(delegateScriptRuntime)

        val gateway = BadcatSourceHttpGatewayFactory(
            client = durableRequestClient,
            scriptRuntime = activeScriptRuntime,
            defaultUserAgent = { defaultWebViewUserAgent },
            sourceWebViewExecutor = { source, request ->
                val targetUrl = request.url?.takeIf(String::isNotBlank) ?: source.baseUrl
                val hostRequest = createSourceWebViewRequest(
                    source = source,
                    request = request,
                    defaultUserAgent = defaultWebViewUserAgent,
                    cookieHeader = sourceCookieStore.getCookie(targetUrl),
                )
                val response = withContext(Dispatchers.IO) {
                    sourceWebViewHost.execute(hostRequest)
                }
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = response.statusCode,
                        finalUrl = response.finalUrl ?: response.requestedUrl ?: targetUrl,
                        headers = response.headers,
                        body = response.body,
                        statusMessage = response.statusMessage,
                        callTime = response.callTime,
                    ),
                )
            },
        ).create()

        return SourceReadingEngine(
            catalog = catalog,
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway, scriptRuntime = activeScriptRuntime, diagnostics = runtimeDiagnostics),
            exploreService = SourceExploreService(gateway, scriptRuntime = activeScriptRuntime),
            detailService = SourceBookDetailService(gateway, scriptRuntime = activeScriptRuntime),
            tocService = SourceTocService(gateway, scriptRuntime = activeScriptRuntime),
            contentService = SourceChapterContentService(
                http = gateway,
                textReplacement = bookTextReplacement,
                scopedTextReplacement = CatalogLegadoBookTextReplacement(
                    catalog = replaceRuleCatalog,
                    fallback = bookTextReplacement,
                    jsEvaluator = RhinoLegadoJsReplacementEvaluator(),
                ),
                cache = FileChapterContentCache(context.applicationContext),
                scriptRuntime = activeScriptRuntime,
            ),
        )
    }

    /** Exposes the same durable catalog for import/export and enabled-state UI. */
    fun sourceCatalog(): FileBookSourceCatalog = catalog

    /** Exposes durable Legado replacement-rule import/export storage. */
    fun replaceRuleCatalog(): FileReplaceRuleCatalog = replaceRuleCatalog

    /** Shared Badcat WebView purification side; its rule storage stays separate from Legado. */
    fun purificationCoordinator(): BadcatPurificationCoordinator =
        BadcatPurificationCoordinator(
            settings = badcatPurificationSettings,
            adMarks = badcatAdMarkCatalog,
        )

    fun webViewPurificationAdapter(): BadcatWebViewPurificationAdapter =
        BadcatWebViewPurificationAdapter(purificationCoordinator())

}


/** One process-local invalidation fan-out shared by every host catalog and cache instance. */
object HostSourceLifecycleCoordinator {
    private val lock = Any()
    private val caches = java.util.concurrent.CopyOnWriteArrayList<java.lang.ref.WeakReference<FileChapterContentCache>>()
    private val runtimes = java.util.concurrent.CopyOnWriteArrayList<java.lang.ref.WeakReference<SourceScriptRuntime>>()

    fun registerCache(cache: FileChapterContentCache) = synchronized(lock) {
        caches.removeAll { it.get() == null }
        if (caches.none { it.get() === cache }) caches.add(java.lang.ref.WeakReference(cache))
    }

    fun unregisterCache(cache: FileChapterContentCache) = synchronized(lock) {
        caches.removeAll { it.get() == null || it.get() === cache }
    }

    fun registerRuntime(runtime: SourceScriptRuntime) = synchronized(lock) {
        runtimes.removeAll { it.get() == null }
        if (runtimes.none { it.get() === runtime }) runtimes.add(java.lang.ref.WeakReference(runtime))
    }

    fun unregisterRuntime(runtime: SourceScriptRuntime) = synchronized(lock) {
        runtimes.removeAll { it.get() == null || it.get() === runtime }
    }

    suspend fun invalidateSource(sourceId: String) {
        val cacheSnapshot: List<FileChapterContentCache>
        val runtimeSnapshot: List<SourceScriptRuntime>
        synchronized(lock) {
            caches.removeAll { it.get() == null }
            runtimes.removeAll { it.get() == null }
            cacheSnapshot = caches.mapNotNull { it.get() }.distinct()
            runtimeSnapshot = runtimes.mapNotNull { it.get() }.distinct()
        }
        val failures = mutableListOf<Throwable>()
        cacheSnapshot.forEach { cache ->
            try {
                cache.invalidateSource(sourceId)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                failures += error
            }
        }
        runtimeSnapshot.filterNot { it is RhinoSourceScriptRuntime }.forEach {
            failures += IllegalStateException("Registered source runtime has no supported source-state cleanup")
        }
        runtimeSnapshot.filterIsInstance<RhinoSourceScriptRuntime>().firstOrNull()?.let { runtime ->
            try {
                runtime.clearSourceState(sourceId)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                failures += error
            }
        }
        if (failures.isNotEmpty()) {
            val aggregate = IllegalStateException("Source '$sourceId' cleanup failed in ${failures.size} consumer(s)")
            failures.forEach(aggregate::addSuppressed)
            throw aggregate
        }
    }
}


private const val ACTION_REFRESH_BOOK_INFO = "app.badcat.client.action.REFRESH_BOOK_INFO"
private const val ACTION_REFRESH_BOOK_TOC = "app.badcat.client.action.REFRESH_BOOK_TOC"
private const val ACTION_REFRESH_BOOK_CONTENT = "app.badcat.client.action.REFRESH_BOOK_CONTENT"

/** Deliver source refresh requests as package-scoped host events. */
private fun dispatchSourceRefresh(context: Context, action: String, sourceId: String) {
    require(sourceId.isNotBlank()) { "Source identity is required for refresh events" }
    context.applicationContext.sendBroadcast(
        Intent(action)
            .setPackage(context.packageName)
            .putExtra("sourceId", sourceId)
            .putExtra("refresh", true),
    )
}