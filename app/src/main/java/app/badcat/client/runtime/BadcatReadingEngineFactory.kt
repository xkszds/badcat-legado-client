package app.badcat.client.runtime

import android.content.Context
import app.badcat.client.FileBookSourceCatalog
import app.badcat.client.FileReplaceRuleCatalog
import app.badcat.client.BadcatAdMarkCatalog
import app.badcat.client.BadcatPurificationSettingsStore
import app.badcat.engine.BookTextReplacement
import app.badcat.engine.EngineResult
import app.badcat.engine.CatalogLegadoBookTextReplacement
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
import app.badcat.engine.SourceHttpGateway
import app.badcat.engine.SourceRequestRateLimiter
import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.WebUrlResolver
import app.badcat.engine.withJsoupConnectionOptions
import io.legado.app.lib.icu4j.CharsetDetector

/**
 * Builds the Android host's shared, multi-source reading-engine graph.
 *
 * All four source services share one gateway whose embedded evaluator is
 * selected from the BookSource supplied to each request. The source catalog
 * remains app-private and durable. Legado title/content replacement is part of
 * the chapter pipeline; original Badcat WebView injection and AdMark state are
 * exposed through a separate coordinator created by this same factory.
 */
class BadcatReadingEngineFactory(
    private val context: Context,
    private val requestClient: SourceRequestClient? = null,
    private val scriptRuntime: SourceScriptRuntime? = null,
    private val bookTextReplacement: BookTextReplacement = BookTextReplacement { text -> text },
    private val loginSessionStore: SourceLoginSessionStore = SharedPreferencesSourceLoginSessionStore(context.applicationContext),
) {
    private val catalog = FileBookSourceCatalog(context.applicationContext)
    private val replaceRuleCatalog = FileReplaceRuleCatalog(context.applicationContext)
    private val badcatPurificationSettings = BadcatPurificationSettingsStore(context.applicationContext)
    private val badcatAdMarkCatalog = BadcatAdMarkCatalog(context.applicationContext)
    private val sourceHttpSettings = SharedPreferencesSourceHttpSettings(context.applicationContext)
    private val requestRateLimiter: SourceRequestRateLimiter = LegadoConcurrentRateLimiter()

    fun create(): ReadingEngine {
        val responseCharsetDetector: (ByteArray) -> String? = { bytes ->
            CharsetDetector().setText(bytes).detect()?.name
        }
        val sharedJsLibFetcher = createSharedJsLibFetcher(context.applicationContext)
        val transport = requestClient ?: OkHttpSourceRequestClient(
            cookieJarProvider = {
                SharedPreferencesSourceCookieJar(context.applicationContext)
            },
            defaultUserAgentProvider = sourceHttpSettings::userAgent,
            responseCharsetDetector = responseCharsetDetector,
        )
        val durableRequestClient = SourceLoginSessionRequestClient(transport, loginSessionStore)
        val javaAjaxAdapter = LegadoJavaAjaxRequestAdapter(durableRequestClient)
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
            sourceCookieReader = { sourceId, url ->
                SharedPreferencesSourceCookieJar(context.applicationContext, sourceId).getCookie(url)
            },
            sourceCookieRemover = { sourceId, url ->
                SharedPreferencesSourceCookieJar(context.applicationContext, sourceId).removeForUrl(url)
            },
            sourceCookieWriter = { sourceId, url, cookie ->
                SharedPreferencesSourceCookieJar(context.applicationContext, sourceId).setCookie(url, cookie)
            },
            sourceCookieReplacer = { sourceId, url, cookie ->
                SharedPreferencesSourceCookieJar(context.applicationContext, sourceId).replaceCookie(url, cookie)
            },
            sourceAjax = javaAjaxAdapter::execute,
            sourceGet = { source, baseUrl, url, headers ->
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    headers = headers,
                    headerMapOverride = true,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value
                }
                when (val result = durableRequestClient.execute(request)) {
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
                    headerMapOverride = false,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value
                }
                requestRateLimiter.acquire(source.id, source.concurrentRate)
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestWithTimeout = { source, baseUrl, method, url, body, headers, timeoutMillis ->
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    method = method,
                    headers = headers,
                    body = body,
                    headerMapOverride = false,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(timeoutMillis = timeoutMillis)
                }
                requestRateLimiter.acquire(source.id, source.concurrentRate)
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestSkipRateLimit = { source, baseUrl, method, url, body, headers ->
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    method = method,
                    headers = headers,
                    body = body,
                    headerMapOverride = false,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value
                }
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestWithTimeoutSkipRateLimit = { source, baseUrl, method, url, body, headers, timeoutMillis ->
                val request = when (val created = SourceRequestFactory.create(
                    source = source,
                    url = WebUrlResolver.resolve(baseUrl, url),
                    method = method,
                    headers = headers,
                    body = body,
                    headerMapOverride = false,
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(timeoutMillis = timeoutMillis)
                }
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceHttpRequestForJsoup = { source, _, method, url, body, headers, timeoutMillis ->
                // JsExtensions.get/head/post use the source's concurrent limiter and
                // CookieStore marker, but only the explicitly supplied Jsoup headers.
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
                )) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.withJsoupConnectionOptions(timeoutMillis)
                }
                when (val result = durableRequestClient.execute(request)) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
            sourceConnectAnalyzeUrl = { source, ruleUrl, evaluator, headerMapOverride ->
                SourceHttpGateway(
                    client = durableRequestClient,
                    embeddedScriptEvaluator = evaluator,
                    requestRateLimiter = requestRateLimiter,
                ).execute(
                    source = source,
                    ruleUrl = ruleUrl,
                    headerMapOverride = headerMapOverride,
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
        val gateway = BadcatSourceHttpGatewayFactory(
            client = durableRequestClient,
            scriptRuntime = activeScriptRuntime,
            requestRateLimiter = requestRateLimiter,
        ).create()

        return SourceReadingEngine(
            catalog = catalog,
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway, scriptRuntime = activeScriptRuntime),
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
            coverGateway = gateway,
            coverScriptRuntime = activeScriptRuntime,
        )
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

    fun webViewPurificationAdapter(): BadcatWebViewPurificationAdapter =
        BadcatWebViewPurificationAdapter(purificationCoordinator())

}
