package app.badcat.client.runtime

import android.content.Context
import android.util.Log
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
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.SourceWebViewClient
import app.badcat.engine.SourceRequestFactory
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.WebUrlResolver
import app.badcat.engine.EngineResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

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
    private val sourceWebViewClient: SourceWebViewClient? = null,
    private val bookTextReplacement: BookTextReplacement = BookTextReplacement { text -> text },
    private val loginSessionStore: SourceLoginSessionStore = SharedPreferencesSourceLoginSessionStore(context.applicationContext),
) {
    private val catalog = FileBookSourceCatalog(context.applicationContext)
    private val replaceRuleCatalog = FileReplaceRuleCatalog(context.applicationContext)
    private val badcatPurificationSettings = BadcatPurificationSettingsStore(context.applicationContext)
    private val badcatAdMarkCatalog = BadcatAdMarkCatalog(context.applicationContext)
    private val sourceCompatibility = SourceNetworkCompatibilityStore(context.applicationContext)
    private val activeSourceWebViewClient: SourceWebViewClient? = sourceWebViewClient
        ?: AndroidSourceWebViewClient(
            context.applicationContext,
            hasSavedLoginHeaders = { sourceId ->
                !loginSessionStore.getLoginHeader(sourceId).isNullOrBlank()
            },
        )

    fun create(): ReadingEngine {
        val transport = requestClient ?: OkHttpSourceRequestClient(
            cookieJarProvider = { sourceId ->
                SharedPreferencesSourceCookieJar(context.applicationContext, sourceId)
            },
            dns = createSourceDns(context.applicationContext),
            // Diagnostic-only: record DNS/TCP/TLS/HTTP lifecycle without request URLs,
            // query strings, headers, cookies, bodies, or source credentials.
            networkEventObserver = { request, event ->
                sourceCompatibility.observeTransportEvent(request.sourceId, request.method, event)
                if (event.phase == "callStart") {
                    Log.i(
                        NETWORK_LOG_TAG,
                        "network=" + VpnNetworkDiagnostics.snapshot(context.applicationContext).toDiagnosticString(),
                    )
                }
                val errorType = event.error?.substringBefore(':')
                Log.d(
                    NETWORK_LOG_TAG,
                    "phase=${event.phase} host=${event.host.orEmpty()} " +
                        "ips=${event.addresses.joinToString(",")} " +
                        "socket=${event.socketAddress.orEmpty()} proxy=${event.proxyType.orEmpty()} " +
                        "protocol=${event.protocol.orEmpty()} tls=${event.tlsVersion.orEmpty()} " +
                        "elapsedMs=${event.elapsedMillis} errorType=${errorType.orEmpty()}",
                )
            },
            transportProfileProvider = sourceCompatibility::profile,
        )
        if (transport is OkHttpSourceRequestClient) {
            SourceNetworkMonitor.register(context.applicationContext, transport)
        }
        val durableRequestClient = SourceLoginSessionRequestClient(transport, loginSessionStore)
        val activeScriptRuntime: SourceScriptRuntime = scriptRuntime ?: RhinoSourceScriptRuntime(
            webViewUserAgent = android.webkit.WebSettings.getDefaultUserAgent(context.applicationContext),
            sourceKeyValueStore = SharedPreferencesSourceScriptKeyValueStore(context.applicationContext),
            sourceFileCacheStore = FileSourceScriptCacheStore(context.applicationContext),
            sourceLoginSessionStore = loginSessionStore,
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
            sourceAjax = { source, baseUrl, urlAndOptions ->
                val resolved = when (val parsed = LegadoUrlResolver.resolve(baseUrl, urlAndOptions)) {
                    is EngineResult.Failure -> throw IllegalArgumentException(parsed.message)
                    is EngineResult.Success -> parsed.value
                }
                val request = when (val created = SourceRequestFactory.create(source, resolved)) {
                    is EngineResult.Failure -> throw IllegalArgumentException(created.message)
                    is EngineResult.Success -> created.value.copy(
                        timeoutMillis = (created.value.timeoutMillis ?: 15_000L).coerceAtMost(30_000L),
                        retryCount = created.value.retryCount.coerceAtMost(3),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> {
                        require(result.value.statusCode in 200..299) {
                            "java.ajax returned HTTP ${result.value.statusCode}"
                        }
                        require(result.value.body.length <= 8 * 1024 * 1024) {
                            "java.ajax response exceeds the size limit"
                        }
                        result.value.body
                    }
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
                        timeoutMillis = 15_000L,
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
                        timeoutMillis = 15_000L,
                        followRedirects = true,
                        retryCount = maxOf(created.value.retryCount, if (method.equals("GET", true) || method.equals("HEAD", true)) 1 else 0),
                    )
                }
                when (val result = runBlocking(Dispatchers.IO) { durableRequestClient.execute(request) }) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value
                }
            },
        )
        val gateway = BadcatSourceHttpGatewayFactory(
            client = durableRequestClient,
            scriptRuntime = activeScriptRuntime,
            webViewClient = activeSourceWebViewClient,
        ).create()

        return SourceReadingEngine(
            catalog = catalog,
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(
                gateway,
                scriptRuntime = activeScriptRuntime,
                outcomeObserver = { source, result ->
                    when (result) {
                        is EngineResult.Success ->
                            sourceCompatibility.recordSearchOutcome(source.id, result.value.size, "success")
                        is EngineResult.Failure ->
                            sourceCompatibility.recordSearchOutcome(source.id, null, result.code.name.lowercase())
                    }
                },
            ),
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

    /** Per-source smart diagnosis mode and learned transport adjustments. */
    fun sourceCompatibilityStore(): SourceNetworkCompatibilityStore = sourceCompatibility

    /** Exposes durable Legado replacement-rule storage. */
    fun replaceRuleCatalog(): FileReplaceRuleCatalog = replaceRuleCatalog

    /** Shared Badcat WebView purification side; its rule storage stays separate from Legado. */
    fun purificationCoordinator(): BadcatPurificationCoordinator =
        BadcatPurificationCoordinator(
            settings = badcatPurificationSettings,
            adMarks = badcatAdMarkCatalog,
        )

    fun webViewPurificationAdapter(): BadcatWebViewPurificationAdapter =
        BadcatWebViewPurificationAdapter(purificationCoordinator())

    private companion object {
        const val NETWORK_LOG_TAG = "BadcatSourceNet"
    }
}
