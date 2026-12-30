package io.legado.app.model.analyzeRule

import android.annotation.SuppressLint
import android.util.Base64
import androidx.annotation.Keep
import app.badcat.engine.BookSource as EngineBookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoEmbeddedScriptEvaluator
import app.badcat.engine.LegadoEmbeddedRuleTemplate
import app.badcat.engine.LegadoResolvedUrl
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.LegadoUrlScriptRule
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestFactory
import app.badcat.engine.SourceRequestRateLimiter
import app.badcat.engine.SourceMultipartPart
import app.badcat.engine.AnalyzeUrlInitializationException
import com.google.gson.annotations.SerializedName
import com.bumptech.glide.load.model.GlideUrl
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.isJsonObject
import io.legado.app.utils.isJsonArray
import io.legado.app.constant.AppConst
import io.legado.app.data.entities.BaseSource
import io.legado.app.exception.NoStackTraceException
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource as LegadoBookSource
import io.legado.app.help.CacheManager
import io.legado.app.help.JsExtensions
import io.legado.app.help.config.AppConfig
import io.legado.app.help.http.SharedHttpHelperAdapter
import io.legado.app.help.http.BackstageWebView
import io.legado.app.help.http.CookieStore
import io.legado.app.help.http.CookieManager
import app.badcat.client.runtime.cookieStoreKeyForUrl
import io.legado.app.help.http.StrResponse
import io.legado.app.help.source.getShareScope
import io.legado.app.help.source.getSharedGlobalStateKey
import io.legado.app.model.Debug
import io.legado.app.model.SharedJsScope
import cn.hutool.core.util.HexUtil
import io.legado.app.utils.stackTraceStr
import com.script.buildScriptBindings
import com.script.rhino.RhinoScriptEngine
import com.script.rhino.runScriptWithContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.Protocol
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.URLEncoder
import java.nio.charset.Charset
import java.util.LinkedHashMap
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * App-facing AnalyzeUrl runtime adapter.
 *
 * URL semantics are delegated to the pinned AnalyzeUrl resolver and the script
 * stages execute in the real BaseSource/Rhino scope. All network calls use the
 * one SourceRequestClient installed by BadcatReadingEngineFactory; no private
 * OkHttpClient or parallel CookieStore is created here.
 *
 * WebView requires its real host service; multipart upload uses the shared transport.
 */
@Suppress("unused", "MemberVisibilityCanBePrivate")
@Keep
@SuppressLint("DefaultLocale")
class AnalyzeUrl(
    private val mUrl: String,
    private val key: String? = null,
    private val page: Int? = null,
    private val speakText: String? = null,
    private val speakSpeed: Int? = null,
    private var baseUrl: String = "",
    private val source: BaseSource? = null,
    private val ruleData: RuleDataInterface? = null,
    private val chapter: BookChapter? = null,
    private val readTimeout: Long? = null,
    private val callTimeout: Long? = null,
    private var coroutineContext: CoroutineContext = EmptyCoroutineContext,
    headerMapF: Map<String, String>? = null,
    hasLoginHeader: Boolean = true,
    private val infoMap: MutableMap<String, String>? = null,
    private val extraParams: Map<String, String>? = null,
    private val nestedAjaxHostCall: Boolean = false,
) : JsExtensions {
    constructor(mUrl: String) : this(mUrl, null)

    var ruleUrl: String = mUrl
        private set
    var url: String = mUrl
        private set
    var type: String? = null
        private set
    val headerMap = LinkedHashMap<String, String>()
    var urlNoQuery: String = mUrl
        private set
    private var resolved: LegadoResolvedUrl? = null
    private var sourceHeaders: Map<String, String> = emptyMap()
    private val initialHeaderMap = LinkedHashMap<String, String>()
    private var headerMapOverride: Boolean = headerMapF != null
    private var requestMethod: String = "GET"
    private var requestBody: String? = null
    private var retry: Int = 0
    private var bodyJs: String? = null
    private var webView: Boolean = false
    private var webJs: String? = null
    private var origin: String? = null
    var serverID: Long? = null
        private set
    private val enabledCookieJar = source?.enabledCookieJar == true
    private var includeStoredCookies = true

    init {
        coroutineContext = coroutineContext.minusKey(ContinuationInterceptor)
        val selectedHeaders = headerMapF ?: runScriptWithContext(coroutineContext) {
            source?.getHeaderMap(hasLoginHeader && isLoginHeaderSite(mUrl))
        }.orEmpty()
        val effectiveHeaders = LinkedHashMap(selectedHeaders)
        // WAP one-off requests already carry the URL-scoped WebView Cookie header.
        // Consume this internal marker before publishing any headers to transport.
        includeStoredCookies = effectiveHeaders.remove(HEADER_SKIP_STORED_COOKIES) != "true"
        sourceHeaders = LinkedHashMap(effectiveHeaders)
        headerMap.putAll(effectiveHeaders)
        // The lowercase source-level proxy key is transport metadata, not an HTTP header.
        headerMap.remove("proxy")
        initUrl()
        initialHeaderMap.putAll(headerMap)
    }

    private fun isLoginHeaderSite(value: String): Boolean {
        val activeSource = source ?: return true
        val sourceDomain = io.legado.app.utils.NetworkUtils.getSubDomainOrNull(activeSource.getKey()) ?: return true
        val target = value.takeIf { it.startsWith("http", true) }
            ?: baseUrl.takeIf { it.isNotBlank() }
            ?: return true
        val targetDomain = io.legado.app.utils.NetworkUtils.getSubDomainOrNull(target) ?: return true
        return targetDomain.equals(sourceDomain, ignoreCase = true)
    }

    fun initUrl() {
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(evalJS(script))

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> = EngineResult.Success(evalJS(script, result))

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> {
                this@AnalyzeUrl.baseUrl = baseUrl
                return EngineResult.Success(evalJS(script, result))
            }
        }
        val initialized = runBlocking(coroutineContext) {
            var expanded = when (val js = LegadoUrlScriptRule.resolve(mUrl, key, page, evaluator)) {
                is EngineResult.Failure -> throw AnalyzeUrlInitializationException(js.message, js.cause)
                is EngineResult.Success -> js.value
            }
            if (expanded.contains("{{") && expanded.contains("}}")) {
                expanded = when (val embedded = LegadoEmbeddedRuleTemplate.resolve(
                    template = expanded,
                    result = "",
                    baseUrl = baseUrl,
                    key = key,
                    page = page,
                    evaluator = evaluator,
                    analyzeUrlMode = true,
                )) {
                    is EngineResult.Failure -> throw AnalyzeUrlInitializationException(embedded.message, embedded.cause)
                    is EngineResult.Success -> embedded.value
                }
            }
            when (val parsed = LegadoUrlResolver.resolve(
                baseUrl = baseUrl,
                ruleUrl = expanded,
                page = page,
                scriptsAlreadyEvaluated = true,
                loginHeaderCheckUrl = mUrl,
            )) {
                is EngineResult.Failure -> throw AnalyzeUrlInitializationException(parsed.message, parsed.cause)
                is EngineResult.Success -> parsed.value
            }
        }
        resolved = initialized
        baseUrl = initialized.baseUrl ?: baseUrl
        var finalResolved = initialized
        initialized.js?.let { script ->
            val evaluated = evalJS(script, initialized.urlForScript ?: initialized.url)
            if (evaluated != null) {
                finalResolved = finalResolved.copy(
                    url = evaluated.toString(),
                    urlForScript = null,
                )
            }
        }
        finalResolved = finalResolved.copy(js = null)
        resolved = finalResolved
        url = finalResolved.url
        type = finalResolved.type
        requestMethod = finalResolved.method
        requestBody = finalResolved.body
        retry = finalResolved.retryCount
        bodyJs = finalResolved.bodyJs
        webView = finalResolved.webView
        webJs = finalResolved.webJs
        origin = finalResolved.origin
        serverID = finalResolved.serverId
        urlNoQuery = if (requestMethod == "POST") url else url.substringBefore('?')
        finalResolved.headers.forEach { (name, value) ->
            headerMap[name] = value
        }
    }

    private fun engineSource(): EngineBookSource {
        val active = source
        val legado = active as? LegadoBookSource
        return EngineBookSource(
            id = active?.getKey().orEmpty().ifBlank { "anonymous-analyze-url" },
            name = active?.getTag().orEmpty(),
            baseUrl = baseUrl,
            enabled = legado?.enabled ?: true,
            enabledCookieJar = active?.enabledCookieJar,
            header = active?.header,
            jsLib = active?.jsLib,
            loginUrl = active?.loginUrl,
            loginUi = active?.loginUi,
            concurrentRate = active?.concurrentRate,
        )
    }

    private fun request(
        applyCookie: Boolean = true,
        methodOverride: String? = null,
    ): app.badcat.engine.SourceHttpRequest {
        if (applyCookie) setCookie()
        val effectiveSourceHeaders = LinkedHashMap(sourceHeaders)
        val effectiveOptionHeaders = LinkedHashMap(requireNotNull(resolved).headers)
        // headerMap is a live JS-facing LinkedHashMap in pinned AnalyzeUrl. Replay
        // additions, edits and removals while keeping source-level proxy metadata
        // separate from URL-option/script-added ordinary HTTP headers.
        initialHeaderMap.keys.filterNot(headerMap::containsKey).forEach { name ->
            effectiveSourceHeaders.remove(name)
            effectiveOptionHeaders.remove(name)
        }
        headerMap.forEach { (name, value) ->
            if (initialHeaderMap[name] != value) {
                when {
                    name == "proxy" && name !in requireNotNull(resolved).headers ->
                        effectiveOptionHeaders[name] = value
                    name in effectiveOptionHeaders -> effectiveOptionHeaders[name] = value
                    else -> effectiveSourceHeaders[name] = value
                }
            }
        }
        val requestResolved = requireNotNull(resolved).copy(
            method = methodOverride ?: requireNotNull(resolved).method,
            headers = effectiveOptionHeaders,
            timeoutMillis = requireNotNull(resolved).timeoutMillis ?: readTimeout,
        )
        return when (val result = SourceRequestFactory.create(
            source = engineSource(),
            resolved = requestResolved,
            useWebView = false,
            sourceHeaders = effectiveSourceHeaders,
            // WAP one-off requests use an explicit target-URL header set and must
            // not inherit saved source-login headers from the shared login session.
            headerMapOverride = headerMapOverride || !includeStoredCookies,
            headerMap = effectiveSourceHeaders,
            callTimeoutMillis = callTimeout,
        )) {
            is EngineResult.Success -> result.value.copy(useCookieStore = includeStoredCookies)
            is EngineResult.Failure -> throw result.cause ?: IllegalArgumentException(result.message)
        }
    }

    private val cookieDomain: String by lazy {
        source?.getKey()?.takeIf { io.legado.app.utils.NetworkUtils.getBaseUrl(it) == null }
            ?: cookieStoreKeyForUrl(url)
    }

    private fun setCookie() {
        // enabledCookieJar controls the source CookieJar marker, not this separate
        // domain-global CookieStore lookup. WAP one-off requests opt out explicitly.
        val cookie = if (includeStoredCookies) CookieStore.getCookie(cookieDomain) else ""
        if (cookie.isNotEmpty()) {
            CookieManager.mergeCookies(cookie, headerMap["Cookie"])?.let { headerMap["Cookie"] = it }
        }
        if (enabledCookieJar) {
            headerMap[CookieManager.cookieJarHeader] = "1"
        } else {
            headerMap.remove(CookieManager.cookieJarHeader)
        }
    }

    private fun http(): SharedHttpHelperAdapter =
        SharedHttpHelperAdapter(AnalyzeUrlHttpRuntime.requestClient())

    suspend fun getStrResponseAwait(
        jsStr: String? = null,
        sourceRegex: String? = null,
        useWebView: Boolean = true,
        isTest: Boolean = false,
        skipRateLimit: Boolean = false,
    ): StrResponse {
        if (type != null) {
            val bytes = getByteArrayAwait()
            return StrResponse(url, HexUtil.encodeHexStr(bytes))
        }
        if (nestedAjaxHostCall && webView && useWebView) {
            throw NoStackTraceException(
                "Nested java.ajax WebView execution is gated until the Rhino nested-execution checks pass"
            )
        }
        if (!skipRateLimit) {
            AnalyzeUrlHttpRuntime.rateLimiter().acquire(engineSource().id, engineSource().concurrentRate)
        }
        // Pinned AnalyzeUrl acquires the source slot and merges cookies before starting
        // StrResponse.callTime; limiter wait and cookie setup are not connection time.
        setCookie()
        val startedAt = System.currentTimeMillis()
        return try {
            val response = if (webView && useWebView) {
                if (requestMethod == "POST") {
                    val postResponse = http().newCallStrResponse(request(applyCookie = false), retry)
                    if (shouldReturnRedirectBeforeWebView(resolved?.followRedirects, postResponse.raw.code)) {
                        postResponse
                    } else {
                        BackstageWebView(
                            url = postResponse.url,
                            html = postResponse.body.orEmpty(),
                            tag = source?.getKey(),
                            javaScript = webJs ?: jsStr,
                            sourceRegex = sourceRegex,
                            headerMap = headerMap,
                            delayTime = resolved?.webViewDelayTimeMillis ?: 0L,
                            source = source,
                        ).getStrResponse()
                    }
                } else {
                    BackstageWebView(
                        url = url,
                        tag = source?.getKey(),
                        javaScript = webJs ?: jsStr,
                        sourceRegex = sourceRegex,
                        headerMap = headerMap,
                        delayTime = resolved?.webViewDelayTimeMillis ?: 0L,
                        source = source,
                    ).getStrResponse()
                }
            } else {
                val rawResponse = http().newCallStrResponse(request(applyCookie = false), retry)
                val body = rawResponse.body.orEmpty()
                val contentType = rawResponse.raw.body?.contentType()?.toString()
                when {
                    contentType?.matches(Regex("(application|text)/\\w*\\+?xml.*")) == true &&
                        !body.trim().startsWith("<?xml", ignoreCase = true) ->
                        StrResponse(rawResponse.raw, "<?xml version=\"1.0\"?>" + body)
                    bodyJs != null -> StrResponse(rawResponse.raw, evalJS(bodyJs!!, body).toString())
                    else -> rawResponse
                }
            }
            response.also { it.putCallTime((System.currentTimeMillis() - startedAt).toInt()) }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            if (!isTest) throw error
            StrResponse(url, error.message).also { it.putCallTime(testErrorCode(error)) }
        }
    }

    fun getStrResponse(
        jsStr: String? = null,
        sourceRegex: String? = null,
        useWebView: Boolean = true,
    ): StrResponse = runBlocking(coroutineContext) {
        getStrResponseAwait(jsStr, sourceRegex, useWebView)
    }

    suspend fun getResponseAwait(): Response {
        AnalyzeUrlHttpRuntime.rateLimiter().acquire(engineSource().id, engineSource().concurrentRate)
        // Pinned getResponseAwait() only distinguishes POST; every other method,
        // including HEAD, is issued as GET. The text-response HEAD branch is separate.
        val responseMethod = if (requestMethod == "POST") "POST" else "GET"
        return http().newCallResponse(request(methodOverride = responseMethod), retry)
    }

    fun getResponse(): Response = runBlocking(coroutineContext) { getResponseAwait() }

    private fun dataUriBytes(): ByteArray? {
        if (!urlNoQuery.startsWith("data:")) return null
        val match = Regex("^data:.*?;base64,(.*)").find(
            if (requestMethod == "POST") urlNoQuery else urlNoQuery.substringBefore('?'),
        ) ?: return null
        return Base64.decode(match.groupValues[1], Base64.DEFAULT)
    }

    suspend fun getByteArrayAwait(): ByteArray {
        dataUriBytes()?.let { return it }
        AnalyzeUrlHttpRuntime.rateLimiter().acquire(engineSource().id, engineSource().concurrentRate)
        // Pinned getByteArrayAwait() delegates to getResponseAwait(), whose
        // method dispatch is POST-or-GET (HEAD URL options fall back to GET).
        val responseMethod = if (requestMethod == "POST") "POST" else "GET"
        return http().newCallByteArray(request(methodOverride = responseMethod), retry)
    }

    fun getByteArray(): ByteArray = runBlocking(coroutineContext) { getByteArrayAwait() }

    suspend fun getInputStreamAwait(): InputStream {
        dataUriBytes()?.let { return ByteArrayInputStream(it) }
        AnalyzeUrlHttpRuntime.rateLimiter().acquire(engineSource().id, engineSource().concurrentRate)
        // Match getResponseAwait() while retaining the shared owned-stream
        // lifecycle so closing the returned stream releases its response.
        val responseMethod = if (requestMethod == "POST") "POST" else "GET"
        return http().newCallInputStream(request(methodOverride = responseMethod), retry)
    }

    fun getInputStream(): InputStream = runBlocking(coroutineContext) { getInputStreamAwait() }

    /** Return the pinned Glide URL with live AnalyzeUrl headers and merged source cookies. */
    fun getGlideUrl(): GlideUrl {
        setCookie()
        return GlideUrl(url, io.legado.app.help.glide.GlideHeaders(headerMap))
    }

    suspend fun upload(fileName: String, file: Any, contentType: String): StrResponse {
        val rawBody = requestBody
            ?: throw AnalyzeUrlInitializationException("AnalyzeUrl multipart body must be a JSON object")
        val fields = GSON.fromJsonObject<HashMap<String, Any>>(rawBody).getOrNull()
            ?: throw AnalyzeUrlInitializationException("AnalyzeUrl multipart body must be a JSON object")
        val parts = fields.map { (name, value) ->
            val uploadValue = if (value.toString() == "fileRequest") {
                mapOf("fileName" to fileName, "file" to file, "contentType" to contentType)
            } else value
            when (uploadValue) {
                is Map<*, *> -> {
                    val partFileName = uploadValue["fileName"] as? String
                        ?: throw AnalyzeUrlInitializationException("Multipart file part '$name' is missing fileName")
                    val partType = uploadValue["contentType"] as? String
                    when (val payload = uploadValue["file"]) {
                        is java.io.File -> SourceMultipartPart(name, fileName = partFileName, contentType = partType, file = payload)
                        is ByteArray -> SourceMultipartPart(name, fileName = partFileName, contentType = partType, bytes = payload.copyOf())
                        is String -> SourceMultipartPart(name, value = payload, fileName = partFileName, contentType = partType)
                        else -> SourceMultipartPart(name, value = GSON.toJson(payload), fileName = partFileName, contentType = partType)
                    }
                }
                else -> SourceMultipartPart(name, value = value.toString())
            }
        }
        // Pinned AnalyzeUrl.upload() calls getClient().newCallStrResponse directly:
        // unlike ordinary request methods it does not call setCookie(), add headerMap,
        // or enter the source concurrency limiter. Keep only source proxy metadata
        // needed by getClient(), plus URL-level transport options (timeout/redirect/DNS).
        val proxyOnlyHeaders = sourceHeaders["proxy"]?.let { mapOf("proxy" to it) }.orEmpty()
        val uploadResolved = requireNotNull(resolved).copy(
            // Upstream upload() always uses urlNoQuery: POST-configured URLs keep
            // their full URL, while non-POST-configured URLs drop the query string.
            url = urlNoQuery,
            urlForScript = null,
            method = "POST",
            headers = emptyMap(),
            body = null,
        )
        val multipartRequest = when (val result = SourceRequestFactory.create(
            source = engineSource(),
            resolved = uploadResolved,
            useWebView = false,
            headerMapOverride = true,
            headerMap = proxyOnlyHeaders,
            callTimeoutMillis = callTimeout,
        )) {
            is EngineResult.Success -> result.value.copy(
                headers = emptyMap(),
                useCookieJar = false,
                injectDefaultUserAgentBeforeHeaders = true,
                body = null,
                multipartParts = parts,
                multipartType = type,
            )
            is EngineResult.Failure -> throw result.cause ?: IllegalArgumentException(result.message)
        }
        return http().newCallStrResponse(multipartRequest, retry)
    }

    fun getErrResponse(error: Throwable): Response = Response.Builder()
        .request(Request.Builder().url(url).build())
        .protocol(Protocol.HTTP_1_1)
        .code(500)
        .message(error.message ?: "Error Response")
        .body(error.stackTraceStr.toResponseBody(null))
        .build()

    fun getErrStrResponse(error: Throwable): StrResponse =
        StrResponse(getErrResponse(error), error.stackTraceStr)

    fun getUserAgent(): String = headerMap.entries.firstOrNull { it.key.equals(AppConst.UA_NAME, true) }?.value ?: AppConfig.userAgent

    fun isPost(): Boolean = requestMethod == "POST"

    override fun getSource(): BaseSource? = source

    override fun getTag(): String? = source?.getTag()

    fun evalJS(jsStr: String, result: Any? = null): Any? {
        if (nestedAjaxHostCall) {
            throw NoStackTraceException(
                "Nested java.ajax URL-js/bodyJs evaluation is gated until the Rhino nested-execution checks pass"
            )
        }
        val bindings = buildScriptBindings { values ->
            values["java"] = this
            values["baseUrl"] = baseUrl
            values["cookie"] = io.legado.app.help.http.CookieStore
            values["cache"] = CacheManager
            values["page"] = page
            values["key"] = key
            values["speakText"] = speakText
            values["speakSpeed"] = speakSpeed
            values["book"] = ruleData as? Book
            values["source"] = source
            values["result"] = result
            extraParams?.forEach { (name, value) ->
                values[name] = if (name == "page") value.toIntOrNull() ?: value else value
            }
            values["infoMap"] = infoMap
        }
        val sharedKey = source?.getSharedGlobalStateKey()
        val sharedScope = source?.getShareScope(coroutineContext)
            ?: SharedJsScope.getCryptoScope(source ?: this, coroutineContext)
        val scope = if (sharedScope == null) {
            RhinoScriptEngine.getRuntimeScope(bindings)
        } else {
            bindings.apply { chainTo(sharedScope, sharedKey) }
        }
        return RhinoScriptEngine.eval(jsStr, scope, coroutineContext)
    }

    fun put(key: String, value: String): String {
        if (key == "bookName" || key == "title") {
            Debug.log("≡变量 $key 在特定情况下会被覆盖，建议使用其他键名")
        }
        chapter?.putVariable(key, value) ?: ruleData?.putVariable(key, value)
        return value
    }

    fun get(key: String): String {
        extraParams?.get(key)?.let { return it }
        when (key) {
            "bookName" -> (ruleData as? Book)?.let { return it.name }
            "title" -> chapter?.let { return it.title }
        }
        return chapter?.getVariable(key)?.takeIf { it.isNotEmpty() }
            ?: ruleData?.getVariable(key)?.takeIf { it.isNotEmpty() }
            ?: ""
    }

    private fun testErrorCode(error: Throwable): Int = when (error) {
        is java.net.SocketTimeoutException -> -2
        is java.net.UnknownHostException -> -3
        is java.net.ConnectException -> -4
        is java.net.SocketException -> -5
        is javax.net.ssl.SSLException -> -6
        is java.io.InterruptedIOException ->
            if (error.message?.contains("timeout") == true) -1 else -7
        else -> -7
    }

    companion object {
        /** Internal source-header marker consumed by this adapter; never sent over HTTP. */
        const val HEADER_SKIP_STORED_COOKIES = "X-Badcat-Internal-Skip-Stored-Cookies"

        @JvmField
        val paramPattern = LegadoUrlOptionPattern.paramPattern

        fun AnalyzeUrl.getMediaItem(): androidx.media3.common.MediaItem {
            setCookie()
            return io.legado.app.help.exoplayer.ExoPlayerHelper.createMediaItem(url, headerMap)
        }
    }
    @Keep
    data class UrlOption(
        private var method: String? = null,
        private var charset: String? = null,
        private var headers: Any? = null,
        private var body: Any? = null,
        /**
         * 源Url
         **/
        private var origin: String? = null,
        /**
         * 重试次数
         **/
        private var retry: Int? = null,
        /**
         * 类型
         **/
        private var type: String? = null,
        /**
         * 是否使用webView
         **/
        private var webView: Any? = null,
        /**
         * webView中执行的js
         **/
        private var webJs: String? = null,
        /**
         * 读取超时（毫秒）
         **/
        private var timeout: Any? = null,
        /**
         * 是否跟随重定向
         **/
        private var followRedirects: Any? = null,
        /**
         * 自定义的域名ip
         **/
        @SerializedName(value = "dnsIp", alternate = ["resolveIp"])
        private var dnsIp: String? = null,
        /**
         * 解析完url参数时执行的js
         * 执行结果会赋值给url
         */
        private var js: String? = null,
        /**
         * 得到访问结果后执行的js,对结果进行二次处理
         * 执行结果返回为body
         */
        private var bodyJs: String? = null,
        /**
         * 服务器id
         */
        private var serverID: Long? = null,
        /**
         * webview等待页面加载完毕的延迟时间（毫秒）
         */
        private var webViewDelayTime: Long? = null,
    ) {
        fun setMethod(value: String?) {
            method = if (value.isNullOrBlank()) null else value
        }

        fun getMethod(): String? {
            return method
        }

        fun setCharset(value: String?) {
            charset = if (value.isNullOrBlank()) null else value
        }

        fun getCharset(): String? {
            return charset
        }

        fun setOrigin(value: String?) {
            origin = if (value.isNullOrBlank()) null else value
        }

        fun getOrigin(): String? {
            return origin
        }

        fun setRetry(value: String?) {
            retry = if (value.isNullOrEmpty()) null else value.toIntOrNull()
        }

        fun getRetry(): Int {
            return retry ?: 0
        }

        fun setType(value: String?) {
            type = if (value.isNullOrBlank()) null else value
        }

        fun getType(): String? {
            return type
        }

        fun useWebView(): Boolean {
            return when (webView) {
                null, "", false, "false" -> false
                else -> true
            }
        }

        fun useWebView(boolean: Boolean) {
            webView = if (boolean) true else null
        }

        fun setHeaders(value: String?) {
            headers = if (value.isNullOrBlank()) {
                null
            } else {
                GSON.fromJsonObject<Map<String, Any>>(value).getOrNull()
            }
        }

        fun getHeaderMap(): Map<*, *>? {
            return when (val value = headers) {
                is Map<*, *> -> value
                is String -> GSON.fromJsonObject<Map<String, Any>>(value).getOrNull()
                else -> null
            }
        }

        fun setBody(value: String?) {
            body = when {
                value.isNullOrBlank() -> null
                value.isJsonObject() -> GSON.fromJsonObject<Map<String, Any>>(value).getOrNull()
                value.isJsonArray() -> GSON.fromJsonArray<Map<String, Any>>(value).getOrNull()
                else -> value
            }
        }

        fun getBody(): String? {
            return body?.let {
                it as? String ?: GSON.toJson(it)
            }
        }

        fun setWebJs(value: String?) {
            webJs = if (value.isNullOrBlank()) null else value
        }

        fun getWebJs(): String? {
            return webJs
        }

        fun setTimeout(value: String?) {
            timeout = value
        }

        fun getTimeout(): Long? {
            return parseRequestTimeoutMillis(timeout)
        }

        fun setFollowRedirects(value: String?) {
            followRedirects = value
        }

        fun getFollowRedirects(): Boolean? {
            return parseBooleanOption(followRedirects)
        }

        fun setDnsIp(value: String?) {
            dnsIp = if (value.isNullOrBlank()) null else value.trim()
        }

        fun getDnsIp(): String? {
            return dnsIp
        }

        fun setJs(value: String?) {
            js = if (value.isNullOrBlank()) null else value
        }

        fun getJs(): String? {
            return js
        }

        fun setBodyJs(value: String?) {
            bodyJs = if (value.isNullOrBlank()) null else value
        }

        fun getBodyJs(): String? {
            return bodyJs
        }

        fun setServerID(value: String?) {
            serverID = if (value.isNullOrBlank()) null else value.toLong()
        }

        fun getServerID(): Long? {
            return serverID
        }

        fun setWebViewDelayTime(value: String?) {
            webViewDelayTime = if (value.isNullOrBlank()) null else value.toLong()
        }

        fun getWebViewDelayTime(): Long? {
            return webViewDelayTime
        }
    }

    @Keep
    data class ConcurrentRecord(
        var time: Long,
        var accessLimit: Int,
        var interval: Int,
        var frequency: Int,
    )
}

/** The AnalyzeUrl bridge always receives the factory's already-owned transport. */
object AnalyzeUrlHttpRuntime {
    @Volatile private var client: SourceRequestClient? = null
    @Volatile private var limiter: SourceRequestRateLimiter? = null

    fun isInstalled(): Boolean = client != null

    fun install(requestClient: SourceRequestClient, requestRateLimiter: SourceRequestRateLimiter) {
        client = requestClient
        limiter = requestRateLimiter
    }

    internal fun resetForTests() {
        client = null
        limiter = null
    }

    internal fun requestClient(): SourceRequestClient =
        checkNotNull(client) { "AnalyzeUrl shared HTTP transport has not been installed" }

    internal fun rateLimiter(): SourceRequestRateLimiter =
        checkNotNull(limiter) { "AnalyzeUrl shared request limiter has not been installed" }
}
