package app.badcat.client.runtime

import android.content.Context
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
    fun create(): ReadingEngine {
        val transport = requestClient ?: OkHttpSourceRequestClient(
            cookieJarProvider = { sourceId ->
                SharedPreferencesSourceCookieJar(context.applicationContext, sourceId)
            },
        )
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
        val activeWebViewClient = sourceWebViewClient ?: AndroidSourceWebViewClient(
            context.applicationContext,
            automaticLoginHeadersProvider = { sourceId ->
                RhinoSourceLoginExtensions(sourceId, loginSessionStore).getLoginHeaderMap()
            },
            rpcRequestExecutor = { source, template, functionName, params ->
                executeWebViewRpc(source, template, functionName, params, durableRequestClient)
            },
        )
        val gateway = BadcatSourceHttpGatewayFactory(
            client = durableRequestClient,
            scriptRuntime = activeScriptRuntime,
            webViewClient = activeWebViewClient,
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
        )
    }

    private suspend fun executeWebViewRpc(
        source: app.badcat.engine.BookSource,
        template: app.badcat.engine.SourceHttpRequest,
        functionName: String,
        params: List<String?>,
        client: SourceRequestClient,
    ): EngineResult<String> {
        fun arg(index: Int): String? = params.getOrNull(index)
        val url = arg(0)?.takeIf { it.isNotBlank() }
            ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "WebView RPC URL is missing")
        val method: String
        val body: String?
        val headerIndex: Int?
        val timeoutIndex: Int?
        when (functionName) {
            "ajaxAwait" -> {
                method = "GET"; body = null; headerIndex = null; timeoutIndex = 1
            }
            "getAwait" -> {
                method = "GET"; body = null; headerIndex = 1; timeoutIndex = 2
            }
            "headAwait" -> {
                method = "HEAD"; body = null; headerIndex = 1; timeoutIndex = 2
            }
            "postAwait" -> {
                method = "POST"
                body = arg(1) ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "WebView RPC POST body is missing",
                )
                headerIndex = 2; timeoutIndex = 3
            }
            else -> return EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE,
                "WebView JavaScript RPC '$functionName' is not implemented in this host",
            )
        }
        val headers = if (headerIndex == null || arg(headerIndex).isNullOrBlank()) {
            emptyMap()
        } else {
            runCatching {
                val json = com.google.gson.JsonParser.parseString(arg(headerIndex))
                require(json.isJsonObject)
                buildMap {
                    json.asJsonObject.entrySet().forEach { (name, value) ->
                        require(value.isJsonPrimitive && value.asJsonPrimitive.isString)
                        put(name, value.asString)
                    }
                }
            }.getOrElse {
                return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView RPC headers must be a JSON object of strings",
                    it,
                )
            }
        }
        val timeout = arg(timeoutIndex ?: -1)?.toLongOrNull()?.coerceIn(1L, 120_000L) ?: 15_000L
        val resolvedUrl = runCatching { WebUrlResolver.resolve(source.baseUrl, url) }.getOrElse {
            return EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                "WebView RPC URL is invalid",
                it,
            )
        }
        val request = when (val created = SourceRequestFactory.create(
            source = source,
            url = resolvedUrl,
            method = method,
            headers = headers,
            body = body,
        )) {
            is EngineResult.Failure -> return created
            is EngineResult.Success -> created.value.copy(
                timeoutMillis = timeout,
                followRedirects = true,
                retryCount = if (method == "GET" || method == "HEAD") 1 else 0,
                automaticLoginHeaders = template.automaticLoginHeaders,
            )
        }
        return when (val response = client.execute(request)) {
            is EngineResult.Failure -> response
            is EngineResult.Success -> {
                val value = if (functionName == "headAwait") {
                    com.google.gson.Gson().toJson(response.value.headers)
                } else response.value.body
                if (value.length > 2 * 1024 * 1024) EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.NETWORK,
                    "WebView RPC response exceeds the size limit",
                ) else EngineResult.Success(value)
            }
        }
    }

    /** Exposes the same durable catalog for import/export and enabled-state UI. */
    fun sourceCatalog(): FileBookSourceCatalog = catalog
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
}
