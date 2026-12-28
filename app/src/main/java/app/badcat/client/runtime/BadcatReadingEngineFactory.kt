package app.badcat.client.runtime

import android.content.Context
import app.badcat.client.FileBookSourceCatalog
import app.badcat.client.BadcatReadingEngineRegistry
import app.badcat.client.FileReplaceRuleCatalog
import app.badcat.client.BadcatAdMarkCatalog
import app.badcat.client.BadcatPurificationSettingsStore
import app.badcat.engine.BookTextReplacement
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.BookSourceSearchUrlResolver
import app.badcat.engine.OkHttpSourceRequestClient
import app.badcat.client.runtime.createSharedJsLibFetcher
import app.badcat.engine.ReadingEngine
import app.badcat.engine.SourceBookDetailService
import app.badcat.engine.SourceChapterContentService
import app.badcat.engine.SourceExploreService
import app.badcat.engine.SourceReadingEngine
import app.badcat.engine.SourceSearchService
import app.badcat.engine.SourceTocService
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.SourceRequestFactory
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.SourceHttpGateway
import app.badcat.engine.SourceRequestRateLimiter
import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.WebUrlResolver
import app.badcat.engine.withJsoupConnectionOptions
import io.legado.app.lib.icu4j.CharsetDetector
import io.legado.app.lib.cronet.CronetInterceptor
import io.legado.app.model.analyzeRule.AnalyzeUrlHttpRuntime

/**
 * Builds the deterministic AnalyzeUrl subset used by batch Java helpers.
 * URL-option JavaScript/WebView options remain fail-closed until the nested
 * Rhino execution gate is approved; static method/header/body/timeout options
 * are applied losslessly by the pinned resolver and request factory.
 */
internal fun createBatchAnalyzeUrlRequest(
    source: app.badcat.engine.BookSource,
    baseUrl: String,
    method: String,
    url: String,
    body: String?,
    headers: Map<String, String>,
    timeoutMillis: Long? = null,
): EngineResult<SourceHttpRequest> {
    if (!method.equals("GET", ignoreCase = true) || body != null || headers.isNotEmpty()) {
        return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Batch AnalyzeUrl bridge only accepts the upstream GET helper shape",
        )
    }
    val resolved = when (val result = LegadoUrlResolver.resolve(baseUrl, url)) {
        is EngineResult.Failure -> return result
        is EngineResult.Success -> result.value
    }
    if (
        !resolved.js.isNullOrBlank() ||
        !resolved.bodyJs.isNullOrBlank() ||
        !resolved.webJs.isNullOrBlank() ||
        resolved.webView
    ) {
        return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Batch URL-option JS/WebView requires the nested AnalyzeUrl host gate",
        )
    }
    return SourceRequestFactory.create(
        source = source,
        resolved = if (timeoutMillis == null) resolved else resolved.copy(timeoutMillis = timeoutMillis),
        useWebView = false,
    )
}

private fun app.badcat.engine.EngineResult.Failure.rethrowRequestFailure(): Nothing =
    rethrowAsRhinoHostFailure()

/**
 * Builds the Android host's shared, multi-source reading-engine graph.
 *
 * All four source services share one gateway whose embedded evaluator is
 * selected from the BookSource supplied to each request. The source catalog
 * remains app-private and durable. The pinned Android ContentProcessor is the
 * single title/content transformation owner; original Badcat WebView injection and AdMark state are
 * exposed through a separate coordinator created by this same factory.
 */
class BadcatReadingEngineFactory(
    private val context: Context,
    private val requestClient: SourceRequestClient? = null,
    private val scriptRuntime: SourceScriptRuntime? = null,
    private val bookTextReplacement: BookTextReplacement = BookTextReplacement { text -> text },
    private val loginSessionStore: SourceLoginSessionStore = SharedPreferencesSourceLoginSessionStore(context.applicationContext),
    /** Optional catalog seam for deterministic host-composition tests; production uses Room. */
    private val engineCatalogOverride: app.badcat.engine.BookSourceCatalog? = null,
) {
    private val catalog = FileBookSourceCatalog(context.applicationContext)
    private val replaceRuleCatalog = FileReplaceRuleCatalog(context.applicationContext)
    private val badcatPurificationSettings = BadcatPurificationSettingsStore(context.applicationContext)
    private val badcatAdMarkCatalog = BadcatAdMarkCatalog(context.applicationContext)
    private val sourceHttpSettings = SharedPreferencesSourceHttpSettings(context.applicationContext)
    private val requestRateLimiter: SourceRequestRateLimiter = LegadoConcurrentRateLimiter()

    @Volatile
    private var createdEngine: ReadingEngine? = null

    private var activeSourceScriptRuntime: SourceScriptRuntime? = null

    /**
     * One app-owned CookieStore backend for the complete production engine lifetime.
     *
     * The pinned CookieStore facade is process-global. Constructing a new jar in each
     * request callback repeatedly replaced that global backend, making its lifecycle
     * depend on whichever callback happened to run last. Keep the backend stable and
     * share the same instance with OkHttp and every source-cookie operation.
     */
    private val sourceCookieJar: SharedPreferencesSourceCookieJar
        get() = SharedPreferencesSourceCookieJarOwner.get(context.applicationContext)

    @Synchronized
    fun create(): ReadingEngine {
        io.legado.app.help.config.AppConfig.install(context.applicationContext)
        // Reassert the process-global facade even when this factory already owns a cached engine.
        val cookieJar = sourceCookieJar
        createdEngine?.let { return it }
        io.legado.app.help.RuleBigDataHelp.install(context.applicationContext)
        val responseCharsetDetector: (ByteArray) -> String? = { bytes ->
            CharsetDetector().setText(bytes).detect()?.name
        }
        val sharedJsLibFetcher = createSharedJsLibFetcher(context.applicationContext)
        val transport = requestClient ?: OkHttpSourceRequestClient(
            cookieJarProvider = { cookieJar },
            cronetInterceptorProvider = { executor, jar -> CronetInterceptor(executor, jar) },
            defaultUserAgentProvider = sourceHttpSettings::userAgent,
            responseCharsetDetector = responseCharsetDetector,
        )
        val durableRequestClient = SourceLoginSessionRequestClient(transport, loginSessionStore)
        // Legacy JsExtensions/AnalyzeUrl call sites share this exact transport and limiter.
        AnalyzeUrlHttpRuntime.install(durableRequestClient, requestRateLimiter)
        val javaAjaxAdapter = createLegadoJavaAjaxRequestAdapter(durableRequestClient, requestRateLimiter)
        val activeScriptRuntime: SourceScriptRuntime = scriptRuntime ?: RhinoSourceScriptRuntime(
            webViewUserAgent = SharedPreferencesSourceHttpSettings(context.applicationContext).userAgent(),
            sourceKeyValueStore = SharedPreferencesSourceScriptKeyValueStore(context.applicationContext),
            sourceFileCacheStore = FileSourceScriptCacheStore(context.applicationContext),
            remoteJsLibFileCacheStore = FileSourceScriptCacheStore(context.applicationContext, "shareJs"),
            remoteJsLibFetcher = sharedJsLibFetcher,
            sourceLocalFileStore = FileSourceScriptLocalFileStore(context.applicationContext),
            sourceLoginSessionStore = loginSessionStore,
            sourceHostCapabilities = SharedPreferencesRhinoSourceHostCapabilities(context.applicationContext),
            sourceConcurrentRateUpdater = requestRateLimiter::updateConcurrentRate,
            androidIdProvider = {
                android.provider.Settings.System.getString(
                    context.applicationContext.contentResolver,
                    android.provider.Settings.Secure.ANDROID_ID,
                ) ?: "null"
            },
            sourceCookieReader = { _, url ->
                cookieJar.getCookie(url)
            },
            sourceCookieRemover = { _, url ->
                cookieJar.removeForUrl(url)
            },
            sourceCookieWriter = { _, url, cookie ->
                cookieJar.setCookie(url, cookie)
            },
            sourceCookieReplacer = { _, url, cookie ->
                cookieJar.replaceCookie(url, cookie)
            },
            sourceAjax = javaAjaxAdapter::execute,
            sourceAjaxWithTimeout = { source, baseUrl, urlAndOptions, timeoutMillis ->
                javaAjaxAdapter.execute(source, baseUrl, urlAndOptions, timeoutMillis)
            },
            sourceGet = { source, baseUrl, url, headers ->
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    headers = headers,
                    headerMapOverride = true,
                )) {
                    is EngineResult.Failure -> created.rethrowRequestFailure()
                    is EngineResult.Success -> created.value
                }
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> result.rethrowRequestFailure()
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequest = { source, baseUrl, method, url, body, headers ->
                val request = when (val created = createBatchAnalyzeUrlRequest(
                    source, baseUrl, method, url, body, headers,
                )) {
                    is EngineResult.Failure -> created.rethrowRequestFailure()
                    is EngineResult.Success -> created.value
                }
                requestRateLimiter.acquire(source.id, source.concurrentRate)
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> result.rethrowRequestFailure()
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestWithTimeout = { source, baseUrl, method, url, body, headers, timeoutMillis ->
                val request = when (val created = createBatchAnalyzeUrlRequest(
                    source, baseUrl, method, url, body, headers, timeoutMillis,
                )) {
                    is EngineResult.Failure -> created.rethrowRequestFailure()
                    is EngineResult.Success -> created.value
                }
                requestRateLimiter.acquire(source.id, source.concurrentRate)
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> result.rethrowRequestFailure()
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestSkipRateLimit = { source, baseUrl, method, url, body, headers ->
                val request = when (val created = createBatchAnalyzeUrlRequest(
                    source, baseUrl, method, url, body, headers,
                )) {
                    is EngineResult.Failure -> created.rethrowRequestFailure()
                    is EngineResult.Success -> created.value
                }
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> result.rethrowRequestFailure()
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestWithTimeoutSkipRateLimit = { source, baseUrl, method, url, body, headers, timeoutMillis ->
                val request = when (val created = createBatchAnalyzeUrlRequest(
                    source, baseUrl, method, url, body, headers, timeoutMillis,
                )) {
                    is EngineResult.Failure -> created.rethrowRequestFailure()
                    is EngineResult.Success -> created.value
                }
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> result.rethrowRequestFailure()
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestForJsoup = { source, _, method, url, body, headers, timeoutMillis ->
                // JsExtensions.get/head/post use the source's concurrent limiter and
                // CookieStore marker; jsoupRequestHeaders has already merged Jsoup defaults
                // with the caller's explicit headers using case-insensitive replacement.
                requestRateLimiter.acquire(source.id, source.concurrentRate)
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    // Jsoup.connect(urlStr) requires an absolute URL; unlike AnalyzeUrl,
                    // it does not resolve a relative URL against the source base.
                    url = url,
                    method = method,
                    headers = headers,
                    body = body,
                    headerMapOverride = true,
                    extractProxyHeader = false,
                )) {
                    is EngineResult.Failure -> created.rethrowRequestFailure()
                    is EngineResult.Success -> created.value.withJsoupConnectionOptions(timeoutMillis)
                }
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> result.rethrowRequestFailure()
                    is EngineResult.Success -> result.value
                }
            },
            sourceConnectAnalyzeUrl = { source, ruleUrl, evaluator, headerMapOverride, callTimeoutMillis ->
                SourceHttpGateway(
                    client = durableRequestClient,
                    embeddedScriptEvaluator = evaluator,
                    requestRateLimiter = requestRateLimiter,
                ).execute(
                    source = source,
                    ruleUrl = ruleUrl,
                    headerMapOverride = headerMapOverride,
                    callTimeoutMillis = callTimeoutMillis,
                )
            },
            sourceConnectAnalyzeUrlBytes = { source, ruleUrl, evaluator, headerMapOverride ->
                SourceHttpGateway(
                    client = durableRequestClient,
                    embeddedScriptEvaluator = evaluator,
                    requestRateLimiter = requestRateLimiter,
                ).execute(
                    source = source,
                    ruleUrl = ruleUrl,
                    useWebView = false,
                    headerMapOverride = headerMapOverride,
                    rawBytes = true,
                )
            },
            sourceConnectAnalyzeUrlBytesStream = { source, ruleUrl, evaluator, headerMapOverride, streamConsumer ->
                SourceHttpGateway(
                    client = durableRequestClient,
                    embeddedScriptEvaluator = evaluator,
                    requestRateLimiter = requestRateLimiter,
                ).execute(
                    source = source,
                    ruleUrl = ruleUrl,
                    useWebView = false,
                    headerMapOverride = headerMapOverride,
                    rawBytes = true,
                    streamBody = streamConsumer,
                )
            },
        )
        activeSourceScriptRuntime = activeScriptRuntime
        val taskScriptRuntime = activeScriptRuntime as? RhinoSourceScriptRuntime
        taskScriptRuntime?.installDefaultCacheManagerBackend()
        // Pair the task runtime with this engine creation; null clears a stale Rhino runtime.
        BadcatReadingEngineRegistry.installTaskScriptRuntime(taskScriptRuntime)

        val initialTocResponseStore = FileInitialTocResponseStore(context.applicationContext)
        val gateway = BadcatSourceHttpGatewayFactory(
            client = durableRequestClient,
            scriptRuntime = activeScriptRuntime,
            requestRateLimiter = requestRateLimiter,
        ).create()

        val readingEngine = SourceReadingEngine(
            catalog = engineCatalogOverride ?: catalog,
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(
                gateway,
                scriptRuntime = activeScriptRuntime,
                initialTocResponseStore = initialTocResponseStore,
            ),
            exploreService = SourceExploreService(gateway, scriptRuntime = activeScriptRuntime),
            detailService = SourceBookDetailService(gateway, scriptRuntime = activeScriptRuntime),
            tocService = SourceTocService(
                gateway,
                scriptRuntime = activeScriptRuntime,
                initialTocResponseStore = initialTocResponseStore,
                tocCountWords = io.legado.app.help.config.AppConfig.tocCountWords,
                maxConcurrentPages = io.legado.app.help.config.AppConfig.threadCount.coerceAtLeast(1),
            ),
            contentService = SourceChapterContentService(
                http = gateway,
                textReplacement = bookTextReplacement,
                bookContentProcessor = LegadoBookContentProcessor(),
                cache = FileChapterContentCache(context.applicationContext),
                scriptRuntime = activeScriptRuntime,
                maxConcurrentPages = io.legado.app.help.config.AppConfig.threadCount.coerceAtLeast(1),
            ),
            coverGateway = gateway,
            coverScriptRuntime = activeScriptRuntime,
        )
        BadcatReadingEngineRegistry.install(readingEngine)
        createdEngine = readingEngine
        return readingEngine
    }

    /** Uses the same source-scoped Rhino host as search/detail/TOC/content. */
    @Synchronized
    fun loginUiService(): LegadoSourceLoginUiV2Service {
        val runtime = activeSourceScriptRuntime ?: run {
            create()
            requireNotNull(activeSourceScriptRuntime)
        }
        return LegadoSourceLoginUiV2Service(runtime)
    }

    /** Exposes the same durable catalog for import/export and enabled-state UI. */
    fun sourceCatalog(): FileBookSourceCatalog = catalog

    /** Exposes durable Legado replacement-rule import/export storage. */
    fun replaceRuleCatalog(): FileReplaceRuleCatalog = replaceRuleCatalog

    /** Exposes the upstream-compatible global HTTP user-agent setting. */
    fun sourceHttpSettings(): SharedPreferencesSourceHttpSettings = sourceHttpSettings

    /** Shared Badcat WebView purification side; its rule storage stays separate from Legado. */
    fun purificationCoordinator(): BadcatPurificationCoordinator =
        BadcatPurificationCoordinator(
            settings = badcatPurificationSettings,
            adMarks = badcatAdMarkCatalog,
        )

    /** Adapter entry point for app-owned non-reader WebView consumers. */
    fun webViewPurificationAdapter(): BadcatWebViewPurificationAdapter =
        BadcatWebViewPurificationAdapter(purificationCoordinator())

}
