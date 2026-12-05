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
    private val webViewHostEventListener: SourceWebViewHostEventListener? = null,
) {
    private val catalog = FileBookSourceCatalog(context.applicationContext)
    private val replaceRuleCatalog = FileReplaceRuleCatalog(context.applicationContext)
    private val sourceScriptFileCacheStore = FileSourceScriptCacheStore(context.applicationContext)
    private val webViewDownloadStore = SourceWebViewDownloadStore(context.applicationContext)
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
            sourceFileCacheStore = sourceScriptFileCacheStore,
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
        val chapterReplacement = CatalogLegadoBookTextReplacement(
            catalog = replaceRuleCatalog,
            fallback = bookTextReplacement,
            jsEvaluator = RhinoLegadoJsReplacementEvaluator(),
        )
        lateinit var defaultBatchWebViewClient: app.badcat.engine.SourceWebViewBatchClient
        val defaultAndroidWebViewClient = AndroidSourceWebViewClient(
            context.applicationContext,
            automaticLoginHeadersProvider = { sourceId ->
                RhinoSourceLoginExtensions(sourceId, loginSessionStore).getLoginHeaderMap()
            },
            rpcRequestExecutor = { parentRequestId, callbackId, source, template, handoff, ruleContext, functionName, params ->
                executeWebViewRpc(
                    parentRequestId,
                    callbackId,
                    defaultBatchWebViewClient,
                    source,
                    template,
                    handoff,
                    ruleContext,
                    functionName,
                    params,
                    durableRequestClient,
                    activeScriptRuntime,
                    chapterReplacement,
                )
            },
            hostEventListener = webViewHostEventListener,
        )
        defaultBatchWebViewClient = defaultAndroidWebViewClient
        val activeWebViewClient = sourceWebViewClient ?: defaultAndroidWebViewClient
        val gateway = BadcatSourceHttpGatewayFactory(
            client = durableRequestClient,
            scriptRuntime = activeScriptRuntime,
            webViewClient = activeWebViewClient,
        ).create()

        val analyzeRuleStageExecutor = AndroidLegadoAnalyzeRuleStageExecutor(
            scriptRuntime = activeScriptRuntime,
            webViewClient = activeWebViewClient,
        )

        return SourceReadingEngine(
            catalog = catalog,
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(
                gateway,
                parser = app.badcat.engine.CssSearchResultsParser(analyzeRuleStageExecutor),
                scriptRuntime = activeScriptRuntime,
            ),
            exploreService = SourceExploreService(
                gateway,
                parser = app.badcat.engine.CssSearchResultsParser(analyzeRuleStageExecutor),
                scriptRuntime = activeScriptRuntime,
            ),
            detailService = SourceBookDetailService(
                gateway,
                parser = app.badcat.engine.CssBookInfoParser(analyzeRuleStageExecutor),
                scriptRuntime = activeScriptRuntime,
            ),
            tocService = SourceTocService(
                gateway,
                parser = app.badcat.engine.CssTocParser(analyzeRuleStageExecutor),
                scriptRuntime = activeScriptRuntime,
            ),
            contentService = SourceChapterContentService(
                http = gateway,
                parser = app.badcat.engine.CssChapterContentParser(analyzeRuleStageExecutor),
                textReplacement = bookTextReplacement,
                scopedTextReplacement = chapterReplacement,
                cache = FileChapterContentCache(context.applicationContext),
                scriptRuntime = activeScriptRuntime,
            ),
        )
    }

    private suspend fun executeWebViewRpc(
        parentRequestId: String,
        callbackId: String,
        batchWebViewClient: app.badcat.engine.SourceWebViewBatchClient,
        source: app.badcat.engine.BookSource,
        template: app.badcat.engine.SourceHttpRequest,
        handoff: app.badcat.engine.SourceHttpResponse?,
        ruleContext: app.badcat.engine.SourceAnalyzeRuleContext,
        functionName: String,
        params: List<String?>,
        client: SourceRequestClient,
        scriptRuntime: SourceScriptRuntime,
        chapterReplacement: CatalogLegadoBookTextReplacement,
    ): EngineResult<String> {
        fun arg(index: Int): String? = params.getOrNull(index)
        if (functionName == "startBrowserAwaitResult") {
            val originalUrl = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "Browser refetch URL is missing")
            val resultUrl = arg(1)?.takeIf { it.isNotBlank() } ?: originalUrl
            val resultHtml = arg(2).orEmpty()
            val refetchAfterSuccess = arg(3).toBoolean()
            val hasPreloadedHtml = arg(4).toBoolean()
            val startedAt = System.currentTimeMillis()
            val record = if (refetchAfterSuccess && !hasPreloadedHtml) {
                val gateway = app.badcat.engine.SourceHttpGateway(
                    client = client,
                    embeddedScriptEvaluator = SourceWebViewBatchScriptEvaluator(source, scriptRuntime, ruleContext),
                )
                val fetched = gateway.execute(
                    source = source,
                    ruleUrl = originalUrl,
                    page = ruleContext.page.coerceAtLeast(1),
                    key = ruleContext.key,
                    ruleContext = ruleContext,
                    defaultRetryCount = 0,
                    automaticLoginHeaders = template.automaticLoginHeaders,
                    useWebView = false,
                )
                val response = when (fetched) {
                    is EngineResult.Failure -> return fetched
                    is EngineResult.Success -> fetched.value
                }
                if (response.body.length > 128 * 1024) {
                    return EngineResult.Failure(
                        app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                        "Browser refetch response exceeds the size limit",
                    )
                }
                SourceWebViewBatchExecutor.StrResponseRecord(
                    body = response.body,
                    code = response.statusCode,
                    message = response.statusMessage,
                    headers = response.headers,
                    url = response.finalUrl,
                    protocol = response.protocol,
                    successful = response.statusCode in 200..299,
                    callTime = (System.currentTimeMillis() - startedAt).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    requestMethod = response.actualRequestMethod ?: response.request?.method ?: template.method,
                    requestHeaders = response.actualRequestHeaders
                        ?: (response.request?.headers ?: template.headers).mapValues { (_, value) -> listOf(value) },
                    requestBodyLength = response.actualRequestBodyLength
                        ?: response.request?.body?.toByteArray(Charsets.UTF_8)?.size?.toLong()
                        ?: template.body?.toByteArray(Charsets.UTF_8)?.size?.toLong(),
                    requestBodyContentType = response.actualRequestBodyContentType
                        ?: (response.request?.headers ?: template.headers)
                            .entries.firstOrNull { it.key.equals("Content-Type", true) }?.value,
                    rawResponse = response.rawResponse,
                )
            } else {
                if (resultHtml.toByteArray(Charsets.UTF_8).size > 128 * 1024) {
                    return EngineResult.Failure(
                        app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                        "Browser page HTML exceeds the size limit",
                    )
                }
                SourceWebViewBatchExecutor.StrResponseRecord(
                    body = resultHtml,
                    code = 200,
                    message = "OK",
                    headers = emptyMap(),
                    url = resultUrl,
                    protocol = "HTTP_1_1",
                    successful = true,
                    callTime = (System.currentTimeMillis() - startedAt).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    requestMethod = "GET",
                )
            }
            val encoded = runCatching { com.google.gson.Gson().toJson(record) }.getOrElse {
                return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.UNKNOWN,
                    "Unable to encode browser StrResponse",
                    it,
                )
            }
            if (encoded.length > 180 * 1024) {
                return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "Browser StrResponse exceeds the safe Messenger payload limit",
                )
            }
            return EngineResult.Success(encoded)
        }
        if (functionName in setOf("webView", "webViewGetSource", "webViewGetOverrideUrl")) {
            val html = arg(0)
            val suppliedUrl = arg(1)?.takeIf { it.isNotBlank() }
            val url = suppliedUrl ?: template.url.ifBlank { source.baseUrl }
            if (html.isNullOrEmpty() && suppliedUrl == null) {
                return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "$functionName requires HTML or URL",
                )
            }
            val sourceRegex = if (functionName == "webViewGetSource") {
                arg(3)?.takeIf { it.isNotBlank() }
                    ?: return EngineResult.Failure(
                        app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                        "webViewGetSource requires sourceRegex",
                    )
            } else null
            val overrideUrlRegex = if (functionName == "webViewGetOverrideUrl") {
                arg(3)?.takeIf { it.isNotBlank() }
                    ?: return EngineResult.Failure(
                        app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                        "webViewGetOverrideUrl requires overrideUrlRegex",
                    )
            } else null
            val cacheFirst = when (functionName) {
                "webView" -> arg(3).toBoolean()
                else -> arg(4).toBoolean()
            }
            val delayMillis = if (functionName == "webView") 0L else (arg(5)?.toLongOrNull() ?: 0L)
                .coerceIn(0L, 30_000L)
            val request = template.copy(url = url, method = "GET", body = null)
            val preloaded = html?.let {
                app.badcat.engine.SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = it,
                    contentType = "text/html",
                    request = request,
                )
            }
            return when (val result = batchWebViewClient.executeBatchChild(
                parentRequestId,
                app.badcat.engine.SourceWebViewRequest(
                    httpRequest = request,
                    javaScript = arg(2),
                    delayMillis = delayMillis,
                    preloadedResponse = preloaded,
                    source = source,
                    ruleContext = ruleContext,
                    sourceRegex = sourceRegex,
                    overrideUrlRegex = overrideUrlRegex,
                    cacheFirst = cacheFirst,
                ),
            )) {
                is EngineResult.Success -> EngineResult.Success(result.value.body)
                is EngineResult.Failure -> result
            }
        }
        if (functionName == "ajaxAll" || functionName == "ajaxTestAll") {
            val urlsJson = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "WebView batch URL list is missing")
            val testMode = functionName == "ajaxTestAll"
            val timeout = if (testMode) arg(1)?.toIntOrNull()
                ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "WebView ajaxTestAll timeout is invalid")
            else null
            val skipRateLimit = arg(if (testMode) 2 else 1).toBoolean()
            return SourceWebViewBatchExecutor.execute(
                source = source,
                template = template,
                client = client,
                urlsJson = urlsJson,
                timeoutMillis = timeout,
                skipRateLimit = skipRateLimit,
                testMode = testMode,
                scriptRuntime = scriptRuntime,
                ruleContext = ruleContext,
                batchWebViewClient = batchWebViewClient,
                parentRequestId = parentRequestId,
            )
        }
        if (functionName == "readTxtFileAwait") {
            val path = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "WebView file path is missing")
            val charsetName = arg(1)?.takeIf { it.isNotBlank() }
            return runCatching { webViewDownloadStore.read(source.id, path, charsetName) }
                .fold(onSuccess = { EngineResult.Success(it) }, onFailure = { EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, it.message ?: "Invalid WebView file path", it) })
        }
        if (functionName == "downloadFileAwait" || functionName == "downloadFile") {
            val rawUrl = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "WebView download URL is missing")
            if (rawUrl.startsWith("data:")) {
                val bytes = try {
                    SourceWebViewDownloadPolicy.decodeBase64DataUri(rawUrl)
                        ?: return EngineResult.Failure(
                            app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                            "Invalid WebView Base64 data URI",
                        )
                } catch (error: Exception) {
                    return EngineResult.Failure(
                        app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                        error.message ?: "Invalid WebView Base64 data URI",
                        error,
                    )
                }
                val extension = SourceWebViewDownloadPolicy.dataUriFileExtension(rawUrl)
                return runCatching {
                    webViewDownloadStore.write(source.id, rawUrl, extension, bytes)
                }.fold(
                    onSuccess = { EngineResult.Success(it) },
                    onFailure = {
                        EngineResult.Failure(
                            app.badcat.engine.EngineErrorCode.NETWORK,
                            it.message ?: "Unable to save WebView data URI",
                            it,
                        )
                    },
                )
            }
            val resolved = when (val result = SourceWebViewDownloadPolicy.resolve(source.baseUrl, rawUrl)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            if (resolved.webView || resolved.js != null || resolved.bodyJs != null) return EngineResult.Failure(app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE, "downloadFileAwait does not support WebView or scripted URL/body transforms")
            val request = when (val result = app.badcat.engine.SourceRequestFactory.create(source, resolved)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.copy(
                    timeoutMillis = resolved.timeoutMillis ?: 30_000L,
                    retryCount = resolved.retryCount,
                    preserveBodyBytes = true,
                )
            }
            return when (val fetched = client.execute(request)) {
                is EngineResult.Failure -> fetched
                is EngineResult.Success -> {
                    val response = fetched.value
                    if (response.statusCode !in 200..299) return EngineResult.Failure(app.badcat.engine.EngineErrorCode.NETWORK, "WebView download returned HTTP ${response.statusCode}")
                    val bytes = response.bodyBytes ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE, "The configured source transport did not preserve binary response bytes")
                    val extension = SourceWebViewDownloadPolicy.fileExtension(rawUrl, resolved.type)
                    runCatching { webViewDownloadStore.write(source.id, rawUrl, extension, bytes) }
                        .fold(onSuccess = { EngineResult.Success(it) }, onFailure = { EngineResult.Failure(app.badcat.engine.EngineErrorCode.NETWORK, it.message ?: "Unable to save downloaded file", it) })
                }
            }
        }
        if (functionName == "downloadFileHex") {
            val content = arg(0) ?: return EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                "WebView hexadecimal file content is missing",
            )
            val rawUrl = arg(1)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView hexadecimal file URL is missing",
                )
            val resolved = when (val result = SourceWebViewDownloadPolicy.resolve(source.baseUrl, rawUrl)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            val extension = resolved.type ?: return EngineResult.Success("")
            val bytes = try {
                SourceWebViewDownloadPolicy.decodeHexContent(content)
            } catch (error: Exception) {
                return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    error.message ?: "Invalid hexadecimal file content",
                    error,
                )
            }
            return runCatching { webViewDownloadStore.write(source.id, rawUrl, extension, bytes) }
                .fold(
                    onSuccess = { EngineResult.Success(it) },
                    onFailure = {
                        EngineResult.Failure(
                            app.badcat.engine.EngineErrorCode.NETWORK,
                            it.message ?: "Unable to save hexadecimal WebView file",
                            it,
                        )
                    },
                )
        }
        if (functionName in setOf("importScriptAwait", "importScript", "cacheFile")) {
            val path = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "WebView script path is missing")
            if (path.startsWith("http", ignoreCase = true)) {
                if (path.length > 8 * 1024) return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "WebView script URL exceeds the size limit")
                val cacheKey = "__webview_import_v2__:" + path
                val cached = sourceScriptFileCacheStore.get(source.id, cacheKey)
                if (cached != null) {
                    if (functionName in setOf("importScriptAwait", "importScript") &&
                        (cached.isBlank() || cached.length > maxScriptResultChars(functionName))
                    ) return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "Imported WebView script is empty or exceeds the size limit")
                    return EngineResult.Success(cached)
                }
                val resolved = when (val result = SourceWebViewDownloadPolicy.resolve(source.baseUrl, path)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value
                }
                if (resolved.webView || resolved.js != null || resolved.bodyJs != null) return EngineResult.Failure(app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE, "importScriptAwait does not support WebView or scripted URL/body transforms")
                val request = when (val result = app.badcat.engine.SourceRequestFactory.create(source, resolved)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value.copy(timeoutMillis = resolved.timeoutMillis ?: 15_000L, preserveBodyBytes = true)
                }
                return when (val fetched = client.execute(request)) {
                    is EngineResult.Failure -> fetched
                    is EngineResult.Success -> {
                        val response = fetched.value
                        if (response.statusCode !in 200..299) return EngineResult.Failure(app.badcat.engine.EngineErrorCode.NETWORK, "WebView script import returned HTTP ${response.statusCode}")
                        val bytes = response.bodyBytes
                            ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE, "The configured source transport did not preserve imported script bytes")
                        val script = try {
                            SourceWebViewTextDecoder.decode(bytes)
                        } catch (error: Exception) {
                            return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, error.message ?: "Unable to decode imported WebView script", error)
                        }
                        val maxChars = maxScriptResultChars(functionName)
                        if ((functionName in setOf("importScriptAwait", "importScript") && script.isBlank()) ||
                            script.length > maxChars
                        ) EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "Imported WebView script is empty or exceeds the size limit")
                        else runCatching {
                            val saveTime = if (functionName == "cacheFile") arg(1)?.toIntOrNull() ?: 0 else 0
                            sourceScriptFileCacheStore.put(source.id, cacheKey, script, saveTime)
                            script
                        }.fold(onSuccess = { EngineResult.Success(it) }, onFailure = { EngineResult.Failure(app.badcat.engine.EngineErrorCode.NETWORK, it.message ?: "Unable to cache imported script", it) })
                    }
                }
            }
            return runCatching { webViewDownloadStore.read(source.id, path) }
                .fold(onSuccess = { script ->
                    if (script.isBlank() || script.length > maxScriptResultChars(functionName)) EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "Imported local WebView script is empty or exceeds the size limit")
                    else EngineResult.Success(script)
                }, onFailure = { EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, it.message ?: "Invalid imported script path", it) })
        }
        if (functionName == "createSignHexAwait") {
            val algorithm = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView signature algorithm is missing",
                )
            val publicKey = arg(1)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView signature public key is missing",
                )
            val privateKey = arg(2)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView signature private key is missing",
                )
            val data = arg(3) ?: return EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                "WebView signature data is missing",
            )
            return runCatching { LegadoSignHex.signHex(algorithm, publicKey, privateKey, data) }
                .fold(
                    onSuccess = { EngineResult.Success(it) },
                    onFailure = {
                        EngineResult.Failure(
                            app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE,
                            it.localizedMessage ?: "Unsupported WebView signature operation",
                            it,
                        )
                    },
                )
        }
        if (functionName in setOf("decryptStrAwait", "encryptBase64Await", "encryptHexAwait")) {
            val transformation = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView crypto transformation is missing",
                )
            val key = arg(1)?.takeIf { it.isNotEmpty() }
                ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView crypto key is missing",
                )
            val iv = arg(2)?.takeIf { it.isNotEmpty() }
            val data = arg(3) ?: return EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                "WebView crypto input is missing",
            )
            if (key.length > 256 || (iv?.length ?: 0) > 256 || data.length > 4 * 1024 * 1024) {
                return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView crypto input exceeds the size limit",
                )
            }
            return runCatching {
                val crypto = RhinoLegadoSymmetricCrypto(
                    transformation,
                    key.toByteArray(Charsets.UTF_8),
                    iv?.toByteArray(Charsets.UTF_8),
                )
                when (functionName) {
                    "decryptStrAwait" -> crypto.decryptStr(data)
                    "encryptBase64Await" -> crypto.encryptBase64(data)
                    else -> crypto.encryptHex(data)
                }
            }.fold(
                onSuccess = { EngineResult.Success(it) },
                onFailure = {
                    EngineResult.Failure(
                        app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE,
                        it.localizedMessage ?: "Unsupported WebView symmetric crypto operation",
                        it,
                    )
                },
            )
        }
        if (functionName == "getStringAwait") {
            val rule = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView getStringAwait rule is missing",
                )
            val document = handoff ?: return EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE,
                "WebView getStringAwait requires the active HTML response context",
            )
            val body = arg(1) ?: document.body
            if (rule.length > 32 * 1024 || body.length > 8 * 1024 * 1024) {
                return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView getStringAwait rule or document exceeds the size limit",
                )
            }
            val sourceDocument = app.badcat.engine.SourceDocument(
                url = document.finalUrl,
                body = body,
                contentType = document.contentType,
                key = ruleContext.key,
                page = ruleContext.page.coerceAtLeast(1),
            )
            val expandedRule = when (val expanded = app.badcat.engine.LegadoPutRule.resolve(
                source = source,
                expression = rule,
                document = sourceDocument,
                runtime = scriptRuntime,
                localVariables = ruleContext.localVariables,
                bookUrl = ruleContext.bookUrl,
                chapterUrl = ruleContext.chapterUrl,
                analyzeRuleContext = ruleContext,
            )) {
                is EngineResult.Failure -> return expanded
                is EngineResult.Success -> expanded.value
            }
            if (expandedRule.isBlank()) return EngineResult.Success("")
            return when (val parsed = app.badcat.engine.LegadoRuleExpressionDispatcher.evaluate(
                sourceDocument,
                expandedRule,
            )) {
                is EngineResult.Failure -> parsed
                is EngineResult.Success -> EngineResult.Success(
                    app.badcat.engine.LegadoRuleExpressionDispatcher
                        .firstScalarValue(expandedRule, parsed.value)
                        .orEmpty(),
                )
            }
        }
        if (functionName == "analyzeRuleExpression") {
            val expression = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "AnalyzeRule JavaScript interpolation is missing",
                )
            val previousResultJson = arg(1) ?: "null"
            val document = handoff ?: return EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE,
                "AnalyzeRule JavaScript interpolation requires the active response context",
            )
            if (expression.length > 64 * 1024 || previousResultJson.length > 64 * 1024 ||
                document.body.length > 8 * 1024 * 1024
            ) {
                return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "AnalyzeRule JavaScript interpolation exceeds the size limit",
                )
            }
            runCatching { com.google.gson.JsonParser.parseString(previousResultJson) }
                .getOrElse {
                    return EngineResult.Failure(
                        app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                        "AnalyzeRule previous result is not valid JSON",
                        it,
                    )
                }
            // SourceRule.makeUpRule() calls evalJS(expression, previousResult).
            // Keep the original document in src while restoring previous result as
            // a typed Rhino JSON value. Null is omitted; Undefined is stringified.
            val rhinoScript = SourceWebViewAnalyzeRuleInterpolation.build(
                expression = expression,
                previousResultJson = previousResultJson,
                bookJson = com.google.gson.Gson().toJson(ruleContext.book),
                chapterJson = com.google.gson.Gson().toJson(ruleContext.chapter),
                chaptersJson = com.google.gson.Gson().toJson(ruleContext.chapters),
            )
            val bindings = buildMap {
                put("baseUrl", document.finalUrl)
                put("result", document.body)
                put("src", document.body)
                put("sourceUrl", source.baseUrl)
                put("sourceId", source.id)
                put("sourceName", source.name)
                put("key", ruleContext.key)
                put("page", ruleContext.page.coerceAtLeast(1).toString())
                ruleContext.title?.let { put("title", it) }
                ruleContext.nextChapterUrl?.let { put("nextChapterUrl", it) }
                put("fromBookInfo", ruleContext.fromBookInfo.toString())
            }
            val activeRuleContext = withChapterDisplayTitle(
                source = source,
                context = ruleContext,
                replacement = chapterReplacement,
            )
            return scriptRuntime.evaluateAnalyzeRule(
                source = source,
                script = rhinoScript,
                bindings = bindings,
                context = activeRuleContext,
            )
        }
        if (functionName == "run") {
            val script = arg(0)?.takeIf { it.isNotBlank() }
                ?: return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView run script is missing",
                )
            val document = handoff ?: return EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE,
                "WebView run requires the active HTML response context",
            )
            if (script.length > 128 * 1024 || document.body.length > 8 * 1024 * 1024) {
                return EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "WebView run script or document exceeds the size limit",
                )
            }
            val bindings = buildMap {
                put("baseUrl", document.finalUrl)
                put("result", document.body)
                put("src", document.body)
                put("key", ruleContext.key)
                put("page", ruleContext.page.coerceAtLeast(1).toString())
                ruleContext.title?.let { put("title", it) }
                ruleContext.nextChapterUrl?.let { put("nextChapterUrl", it) }
                put("fromBookInfo", ruleContext.fromBookInfo.toString())
            }
            val activeRuleContext = withChapterDisplayTitle(
                source = source,
                context = ruleContext,
                replacement = chapterReplacement,
            )
            return scriptRuntime.evaluateAnalyzeRule(
                source = source,
                script = script,
                bindings = bindings,
                context = activeRuleContext,
            )
        }
        val url = arg(0)?.takeIf { it.isNotBlank() }
            ?: return EngineResult.Failure(app.badcat.engine.EngineErrorCode.INVALID_SOURCE, "WebView RPC URL is missing")
        val requestFunctionName = when (functionName) {
            "ajax" -> "ajaxAwait"
            "connect" -> "connectAwait"
            "get" -> "getAwait"
            "head" -> "headAwait"
            "post" -> "postAwait"
            else -> functionName
        }
        val request = when (val created = SourceWebViewRpcRequestFactory.create(
            source = source,
            template = template,
            functionName = requestFunctionName,
            params = params,
        )) {
            is EngineResult.Failure -> return created
            is EngineResult.Success -> created.value
        }
        return when (val response = client.execute(request)) {
            is EngineResult.Failure -> response
            is EngineResult.Success -> {
                if (functionName in setOf("getAwait", "headAwait", "postAwait", "get", "head", "post") &&
                    response.value.statusCode >= 400
                ) {
                    return EngineResult.Failure(
                        app.badcat.engine.EngineErrorCode.NETWORK,
                        "WebView Jsoup helper returned HTTP ${response.value.statusCode}",
                    )
                }
                val value = when (functionName) {
                    "headAwait", "head" -> com.google.gson.Gson().toJson(response.value.headers)
                    "connectAwait", "connect" -> {
                        val message = response.value.statusMessage.ifBlank {
                            when (response.value.statusCode) {
                                200 -> "OK"
                                301 -> "Moved Permanently"
                                302 -> "Found"
                                304 -> "Not Modified"
                                400 -> "Bad Request"
                                401 -> "Unauthorized"
                                403 -> "Forbidden"
                                404 -> "Not Found"
                                500 -> "Internal Server Error"
                                502 -> "Bad Gateway"
                                503 -> "Service Unavailable"
                                else -> ""
                            }
                        }
                        "Response{protocol=${response.value.protocol}, code=${response.value.statusCode}, message=${message}, url=${response.value.finalUrl}}"
                    }
                    else -> response.value.body
                }
                if (value.length > 2 * 1024 * 1024) EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.NETWORK,
                    "WebView RPC response exceeds the size limit",
                ) else EngineResult.Success(value)
            }
        }
    }

    private suspend fun withChapterDisplayTitle(
        source: app.badcat.engine.BookSource,
        context: app.badcat.engine.SourceAnalyzeRuleContext,
        replacement: CatalogLegadoBookTextReplacement,
    ): app.badcat.engine.SourceAnalyzeRuleContext {
        val chapter = context.chapter
        val title = chapter["title"]?.takeIf { it.isNotEmpty() } ?: return context
        val bookUrl = context.bookUrl ?: context.book["bookUrl"].orEmpty()
        val replacementContext = app.badcat.engine.LegadoReplacementContext(
            book = app.badcat.engine.LegadoReplacementBookContext(
                bookUrl = bookUrl,
                origin = context.book["origin"]?.takeIf { it.isNotBlank() }
                    ?: source.baseUrl.ifBlank { source.id },
                originName = context.book["originName"]?.takeIf { it.isNotBlank() }
                    ?: source.name,
                name = context.book["name"].orEmpty(),
            ),
            chapter = app.badcat.engine.LegadoReplacementChapterContext(
                url = chapter["url"] ?: context.chapterUrl.orEmpty(),
                title = title,
                bookUrl = chapter["bookUrl"] ?: bookUrl,
                index = chapter["index"]?.toIntOrNull() ?: 0,
                baseUrl = chapter["baseUrl"]?.takeIf { it.isNotBlank() } ?: source.baseUrl,
            ),
        )
        val displayTitle = replacement.displayTitle(title, replacementContext)
        return context.copy(chapter = chapter + ("displayTitle" to displayTitle))
    }

    private fun maxScriptResultChars(functionName: String): Int =
        if (functionName == "importScript" || functionName == "cacheFile") MAX_SYNC_IMPORTED_SCRIPT_CHARS
        else MAX_IMPORTED_SCRIPT_CHARS

    private companion object {
        const val MAX_IMPORTED_SCRIPT_CHARS = 2 * 1024 * 1024
        const val MAX_SYNC_IMPORTED_SCRIPT_CHARS = 512 * 1024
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
