package app.badcat.client.runtime

import app.badcat.engine.EngineErrorCode
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.config.AppConfig
import io.legado.app.help.source.shouldSuppressSourceNavigation
import io.legado.app.help.source.SourceNestedAjaxHost
import io.legado.app.help.JsEncodeUtils
import io.legado.app.help.parseJsRequestHeaders

import io.legado.app.utils.JsURL
import io.legado.app.utils.GSON
import io.legado.app.utils.NetworkUtils
import org.apache.commons.text.StringEscapeUtils
import java.net.URL

import org.jsoup.Connection

import java.net.URLDecoder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream
import io.legado.app.lib.icu4j.CharsetDetector
import com.script.ScriptBindings
import java.net.URLEncoder
import java.security.MessageDigest
import cn.hutool.crypto.digest.DigestUtil
import cn.hutool.crypto.digest.HMac
import java.text.SimpleDateFormat
import java.util.Date
import java.util.SimpleTimeZone
import java.util.Locale
import java.util.Base64
import java.util.concurrent.Callable
import java.util.LinkedHashMap
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import java.util.concurrent.Executors
import java.util.concurrent.ExecutionException
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.ensureActive
import com.script.rhino.rhinoContextOrNull
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import cn.hutool.crypto.symmetric.SymmetricCrypto
import io.legado.app.help.crypto.SymmetricCryptoAndroid
import com.github.liuyueyi.quick.transfer.ChineseUtils as QuickChineseUtils
import com.github.liuyueyi.quick.transfer.constants.TransType
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import io.legado.app.model.BatchContentContext
import io.legado.app.model.analyzeRule.QueryTTF
import io.legado.app.help.crypto.AsymmetricCrypto
import io.legado.app.help.crypto.Sign
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.LegadoConcurrentRateLimiter
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.Context
import org.htmlunit.corejs.javascript.Function
import org.htmlunit.corejs.javascript.Undefined
import org.htmlunit.corejs.javascript.ScriptableObject
import org.htmlunit.corejs.javascript.NativeArray
import java.util.Collections
import java.util.IdentityHashMap
import org.htmlunit.corejs.javascript.Wrapper
import com.script.rhino.RhinoWrapFactory
import io.legado.app.help.rhino.NativeBaseSource

private fun String.isAbsoluteHttpUrl(): Boolean =
    startsWith("http://", ignoreCase = true) || startsWith("https://", ignoreCase = true)

private fun isHutoolBlankHexCharacter(character: Char): Boolean =
    Character.isWhitespace(character) ||
        Character.isSpaceChar(character) ||
        character == '\uFEFF' ||
        character == '\u202A' ||
        character == '\u0000' ||
        character == '\u3164' ||
        character == '\u2800' ||
        character == '\u180E'

internal fun decodeHexLikeHutool(hex: String): ByteArray? {
    if (hex.isEmpty()) return null
    val value = buildString(hex.length) {
        hex.forEach { character ->
            if (!isHutoolBlankHexCharacter(character)) append(character)
        }
    }
    val normalized = if (value.length % 2 == 0) value else "0$value"
    return ByteArray(normalized.length / 2) { index ->
        val high = normalized[index * 2].digitToIntOrNull(16)
            ?: throw IllegalArgumentException("Illegal hexadecimal character at index ${index * 2}")
        val low = normalized[index * 2 + 1].digitToIntOrNull(16)
            ?: throw IllegalArgumentException("Illegal hexadecimal character at index ${index * 2 + 1}")
        ((high shl 4) or low).toByte()
    }
}

/**
 * Preserve the pinned JsExtensions.getZipByteArrayContent iteration order.
 * The upstream implementation advances once in the loop body and again in the
 * nextEntry loop condition, so every second non-matching entry is skipped.
 */
internal fun getZipEntryBytesLikePinnedUpstream(bytes: ByteArray, path: String): ByteArray? {
    val output = ByteArrayOutputStream()
    ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
        var entry: java.util.zip.ZipEntry? = null
        while (zip.nextEntry.also { entry = it } != null) {
            if (entry?.name == path) {
                zip.use { it.copyTo(output) }
                return output.toByteArray()
            }
            entry = zip.nextEntry
        }
    }
    return null
}

/**
 * Legado-compatible `java` helper surface backed by explicit host callbacks.
 *
 * The bridge exposes the pinned source APIs and app-private file helpers without exposing
 * arbitrary class lookup, reflection, process control, or unrestricted Android internals.
 * Network and Cookie operations are routed through the active source transport and CookieStore.
 */
class RhinoSafeSourceJavaExtensions(
    private val sourceId: String,
    private val store: SourceScriptKeyValueStore,
    private val cookieReader: (String) -> String = { _ -> throw UnsupportedOperationException("Cookie reader is not connected to the source cookie jar") },
    private val ajaxRequest: (String) -> String? = { throw UnsupportedOperationException("java.ajax is not connected to the source HTTP transport") },
    private val ajaxRequestWithTimeout: ((String, Long) -> String?)? = null,
    private val httpGet: (String, Map<String, String>) -> SourceHttpResponse = { _, _ -> throw UnsupportedOperationException("java.get HTTP transport is unavailable") },
    private val httpRequest: (String, String, String?, Map<String, String>) -> SourceHttpResponse = { method, url, body, headers ->
        if (method.equals("GET", true) && body == null) httpGet(url, headers)
        else throw UnsupportedOperationException("java.$method HTTP transport is unavailable")
    },
    private val httpRequestWithTimeout: (String, String, String?, Map<String, String>, Long) -> SourceHttpResponse = { method, url, body, headers, _ ->
        httpRequest(method, url, body, headers)
    },
    /** Explicit rate-limit bypass overloads; transport policy remains otherwise identical. */
    private val httpRequestSkipRateLimit: (String, String, String?, Map<String, String>) -> SourceHttpResponse =
        { method, url, body, headers -> httpRequest(method, url, body, headers) },
    private val httpRequestWithTimeoutSkipRateLimit: (String, String, String?, Map<String, String>, Long) -> SourceHttpResponse =
        httpRequestWithTimeout,
    /** Jsoup helper requests use a fixed 30s timeout and never follow redirects. */
    private val httpRequestForJsoup: (String, String, String?, Map<String, String>, Long) -> SourceHttpResponse =
        { method, url, body, headers, timeoutMillis ->
            httpRequestWithTimeout(method, url, body, headers, timeoutMillis)
        },
    private val httpRequestWithHeaderOverride: (String, Map<String, String>) -> SourceHttpResponse = { _, _ ->
        throw UnsupportedOperationException("java.connect headerMapF override is not connected to the source HTTP transport")
    },
    private val httpConnectRequest: (String) -> SourceHttpResponse = { _ ->
        throw UnsupportedOperationException("java.connect AnalyzeUrl request is not connected to the source HTTP transport")
    },
    private val ruleStringReader: (String) -> String = { _ -> throw UnsupportedOperationException("AnalyzeRule string reader is not connected") },
    private val ruleStringReaderWithContent: (String, String) -> String = { rule, _ -> ruleStringReader(rule) },
    private val ruleStringListReader: (String) -> List<String> = { _ -> throw UnsupportedOperationException("AnalyzeRule string-list reader is not connected") },
    private val ruleStringListReaderWithContent: (String, String) -> List<String> = { rule, _ -> ruleStringListReader(rule) },
    private val ruleElementReader: (String) -> LegadoSourceElement? = { _ -> throw UnsupportedOperationException("AnalyzeRule element reader is not connected") },
    private val ruleElementReaderWithContent: (String, String) -> LegadoSourceElement? = { rule, _ -> ruleElementReader(rule) },
    private val ruleElementsReader: (String) -> LegadoSourceElementList = { _ -> throw UnsupportedOperationException("AnalyzeRule elements reader is not connected") },
    private val ruleElementsReaderWithContent: (String, String) -> LegadoSourceElementList = { rule, _ -> ruleElementsReader(rule) },
    private val contentWriter: (String) -> Unit = { _ -> throw UnsupportedOperationException("AnalyzeRule.setContent is not connected") },
    private val baseUrlWriter: (String?) -> Unit = { _ -> throw UnsupportedOperationException("AnalyzeRule.setBaseUrl is not connected") },
    private val baseUrlProvider: () -> String? = { null },
    private val localFileStore: SourceScriptLocalFileStore = InMemorySourceScriptLocalFileStore(),
    private val downloadFileTypeResolver: (String) -> String? = { null },
    private val webViewUserAgent: String = DEFAULT_WEBVIEW_USER_AGENT,
    private val sourceKey: String = sourceId,
    private val concurrentRateUpdater: (sourceKey: String, concurrentRate: String) -> Unit =
        { key, rate -> LegadoConcurrentRateLimiter.updateConcurrentRate(key, rate) },
    private val sourceContextProvider: () -> RhinoSourceLoginExtensions? = { null },
    private val androidIdProvider: () -> String = { "null" },
    private val hostCapabilities: RhinoSourceHostCapabilities = UnavailableRhinoSourceHostCapabilities,
    private val isMainThreadProvider: () -> Boolean = { false },
    private val httpConnectBytesRequest: (String) -> SourceHttpResponse = { _ ->
        throw UnsupportedOperationException("Raw AnalyzeUrl byte-response host is not connected")
    },
    private val httpConnectBytesStreamRequest: (String, (java.io.InputStream) -> Unit) -> SourceHttpResponse =
        { url, consumeBody ->
            val response = httpConnectBytesRequest(url)
            val bytes = response.bodyBytes ?: response.body.toByteArray(Charsets.UTF_8)
            ByteArrayInputStream(bytes).use(consumeBody)
            response.copy(body = "", bodyBytes = null, rawResponse = null)
        },
    private val sourceRawJson: String? = null,
    private val evaluationJob: kotlinx.coroutines.Job? = null,
) : JsEncodeUtils {
    private val nestedAnalyzeUrlBindingDepth = ThreadLocal.withInitial { 0 }
    private var redirectUrl: URL? = null
    private val archiveSupport by lazy { SourceScriptArchiveSupport(localFileStore) }
    private val fontExtensions by lazy {
        RhinoSourceFontExtensions(
            fetchFontBytes = { url ->
                httpConnectBytesRequest(url).bodyBytes
                    ?: throw IllegalStateException("AnalyzeUrl did not provide raw font bytes")
            },
            decodeBase64 = ::base64DecodeToByteArray,
        )
    }

    fun cacheContent(chapter: Any?, content: String): Boolean {
        val batchContext = sourceContextProvider()?.getBatchContext()
            ?: throw NoStackTraceException("java.cacheContent 只能在批量正文规则中调用")
        val identifier = if (chapter is Wrapper) chapter.unwrap() else chapter
        return batchContext.saveContent(identifier, content)
    }

    fun refreshBookInfo() = hostCapabilities.refreshBookInfo()
    fun refreshBookToc() = hostCapabilities.refreshBookToc()
    fun refreshContent() = hostCapabilities.refreshContent()

    private fun activeSourceNavigationContext(): CoroutineContext =
        sourceContextProvider()?.getSourceNavigationContext() ?: EmptyCoroutineContext

    fun webView(html: String?, url: String?, js: String?): String? =
        webView(html, url, js, false)

    fun webView(html: String?, url: String?, js: String?, cacheFirst: Boolean): String? {
        check(!isMainThreadProvider()) { "webView must be called on a background thread" }
        return hostCapabilities.webView(
            sourceKey, sourceRawJson, activeSourceNavigationContext(), html, url, js, cacheFirst,
        )
    }

    fun webViewGetSource(html: String?, url: String?, js: String?, sourceRegex: String): String? =
        webViewGetSource(html, url, js, sourceRegex, false, 0)

    fun webViewGetSource(
        html: String?,
        url: String?,
        js: String?,
        sourceRegex: String,
        cacheFirst: Boolean,
    ): String? = webViewGetSource(html, url, js, sourceRegex, cacheFirst, 0)

    fun webViewGetSource(
        html: String?,
        url: String?,
        js: String?,
        sourceRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? {
        check(!isMainThreadProvider()) { "webViewGetSource must be called on a background thread" }
        return hostCapabilities.webViewGetSource(
            sourceKey, sourceRawJson, activeSourceNavigationContext(),
            html, url, js, sourceRegex, cacheFirst, delayTime,
        )
    }

    fun webViewGetOverrideUrl(html: String?, url: String?, js: String?, overrideUrlRegex: String): String? =
        webViewGetOverrideUrl(html, url, js, overrideUrlRegex, false, 0)

    fun webViewGetOverrideUrl(
        html: String?,
        url: String?,
        js: String?,
        overrideUrlRegex: String,
        cacheFirst: Boolean,
    ): String? = webViewGetOverrideUrl(html, url, js, overrideUrlRegex, cacheFirst, 0)

    fun webViewGetOverrideUrl(
        html: String?,
        url: String?,
        js: String?,
        overrideUrlRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? {
        check(!isMainThreadProvider()) { "webViewGetOverrideUrl must be called on a background thread" }
        return hostCapabilities.webViewGetOverrideUrl(
            sourceKey, sourceRawJson, activeSourceNavigationContext(),
            html, url, js, overrideUrlRegex, cacheFirst, delayTime,
        )
    }

    fun openVideoPlayer(url: String, title: String) =
        openVideoPlayer(url, title, io.legado.app.model.VideoPlay.defaultFloatWindow)

    fun openVideoPlayer(url: String, title: String, isFloat: Boolean) {
        if (!canOpenSourceUi()) return
        hostCapabilities.openVideoPlayer(
            sourceKey,
            sourceRawJson,
            activeSourceNavigationContext(),
            url,
            title,
            isFloat,
        )
    }

    fun startBrowser(url: String, title: String) = startBrowser(url, title, null)

    fun startBrowser(url: String, title: String, html: String?) {
        if (!canOpenSourceUi()) return
        hostCapabilities.startBrowser(sourceKey, sourceRawJson, activeSourceNavigationContext(), url, title, html)
    }

    fun startBrowserAwait(url: String, title: String): RhinoSourceHttpResponse =
        startBrowserAwait(url, title, true, null)

    fun startBrowserAwait(
        url: String,
        title: String,
        refetchAfterSuccess: Boolean,
    ): RhinoSourceHttpResponse = startBrowserAwait(url, title, refetchAfterSuccess, null)

    fun startBrowserAwait(
        url: String,
        title: String,
        refetchAfterSuccess: Boolean,
        html: String?,
    ): RhinoSourceHttpResponse {
        check(!isMainThreadProvider()) { "startBrowserAwait must be called on a background thread" }
        if (!canOpenSourceUi()) throw NoStackTraceException("已阻止当前操作中的书源网页跳转")
        return hostCapabilities.startBrowserAwait(sourceKey, sourceRawJson, activeSourceNavigationContext(), url, title, refetchAfterSuccess, html)
    }

    fun getVerificationCode(imageUrl: String): String {
        check(!isMainThreadProvider()) { "getVerificationCode must be called on a background thread" }
        return hostCapabilities.getVerificationCode(sourceKey, sourceRawJson, activeSourceNavigationContext(), imageUrl)
    }

    fun queryBase64TTF(data: String?): QueryTTF? = fontExtensions.queryBase64TTF(data)
    fun queryTTF(data: Any?): QueryTTF? = queryTTF(data, true)
    fun queryTTF(data: Any?, useCache: Boolean): QueryTTF? {
        val unwrapped = if (data is Wrapper) data.unwrap() else data
        return fontExtensions.queryTTF(unwrapped, useCache)
    }

    fun replaceFont(text: String, errorQueryTTF: QueryTTF?, correctQueryTTF: QueryTTF?): String =
        replaceFont(text, errorQueryTTF, correctQueryTTF, false)

    fun replaceFont(
        text: String,
        errorQueryTTF: QueryTTF?,
        correctQueryTTF: QueryTTF?,
        filter: Boolean,
    ): String = fontExtensions.replaceFont(text, errorQueryTTF, correctQueryTTF, filter)

    fun toast(message: Any?) =
        hostCapabilities.toast("${sourceContextProvider()?.getTag()}: ${message.toString()}")

    fun longToast(message: Any?) =
        hostCapabilities.longToast("${sourceContextProvider()?.getTag()}: ${message.toString()}")

    fun openUrl(url: String) = openUrl(url, null)

    fun openUrl(url: String, mimeType: String?) {
        require(url.length < 64 * 1024) { "openUrl parameter url too long" }
        if (!canOpenSourceUi()) return
        hostCapabilities.openUrl(
            sourceKey,
            sourceRawJson,
            activeSourceNavigationContext(),
            url,
            mimeType,
        )
    }

    fun showBrowser(url: String) = showBrowser(url, null, null, null)
    fun showBrowser(url: String, html: String?) = showBrowser(url, html, null, null)
    fun showBrowser(url: String, html: String?, preloadJs: String?) =
        showBrowser(url, html, preloadJs, null)

    fun showBrowser(url: String, html: String?, preloadJs: String?, config: String?) {
        if (!canOpenSourceUi()) return
        hostCapabilities.showBrowser(sourceKey, sourceRawJson, activeSourceNavigationContext(), url, html, preloadJs, config)
    }

    private fun canOpenSourceUi(): Boolean {
        val navigationContext = sourceContextProvider()?.getSourceNavigationContext()
            ?: EmptyCoroutineContext
        if (!shouldSuppressSourceNavigation(runCatching { AppConfig.blockSourceNavigation }.getOrDefault(false), navigationContext)) {
            return true
        }
        io.legado.app.model.Debug.log(
            sourceContextProvider()?.getTag(),
            "已阻止当前操作中的书源网页或视频跳转",
        )
        return false
    }

    fun singleFlight(name: String, action: Function, timeoutMs: Long) {
        io.legado.app.help.SourceLock.singleFlight(sourceConcurrencyKey(name), timeoutMs) {
            val context = Context.getCurrentContext()
                ?: throw NoStackTraceException("singleFlight 只能在 Rhino 脚本上下文中调用")
            action.call(context, action.parentScope, functionThisObj(action), emptyArray<Any?>())
        }
    }

    fun singleFlight(name: String, action: Function) = singleFlight(name, action, 15_000L)

    fun lock(name: String, action: Function, timeoutMs: Long) {
        io.legado.app.help.SourceLock.lock(sourceConcurrencyKey(name), timeoutMs) {
            val context = Context.getCurrentContext()
                ?: throw NoStackTraceException("lock 只能在 Rhino 脚本上下文中调用")
            action.call(context, action.parentScope, functionThisObj(action), emptyArray<Any?>())
        }
    }

    fun lock(name: String, action: Function) = lock(name, action, 15_000L)

    fun tick(name: String): Int = io.legado.app.help.SourceLock.tick(sourceConcurrencyKey(name))

    private fun functionThisObj(action: Function): Scriptable {
        val top = action.parentScope?.let { ScriptableObject.getTopLevelScope(it) }
        return top?.globalThis ?: Undefined.SCRIPTABLE_UNDEFINED
    }

    private fun sourceConcurrencyKey(name: String): String {
        if (name.isBlank() || name.length > 256) {
            throw NoStackTraceException("name 不能为空且长度不能超过 256")
        }
        val key = effectiveSourceKey().takeIf { it.isNotBlank() }
            ?: throw NoStackTraceException("并发工具只能在书源、订阅源或朗读源中使用")
        return "$key@$name"
    }

    fun getReadBookConfig(): String = hostCapabilities.getReadBookConfig()
    fun getReadBookConfigMap(): Map<String, Any> = hostCapabilities.getReadBookConfigMap()
    fun getThemeMode(): String = hostCapabilities.getThemeMode()
    fun getThemeConfig(): String = hostCapabilities.getThemeConfig()
    fun getThemeConfigMap(): Map<String, Any?> = hostCapabilities.getThemeConfigMap()

    /**
     * BaseSource and JsExtensions are one object in the pinned runtime: source, sourceApi and
     * java all expose the same helper surface. Login/session state remains owned by the active
     * per-source context and is delegated here.
     */
    private fun activeSourceContext(): RhinoSourceLoginExtensions =
        sourceContextProvider()
            ?: throw RhinoHostFailure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "BaseSource context is not active",
            )

    /** Run nested AnalyzeUrl JavaScript with its request-local get/put behavior. */
    @kotlin.jvm.JvmSynthetic
    internal fun <T> withNestedAnalyzeUrlBinding(block: () -> T): T {
        val previousDepth = nestedAnalyzeUrlBindingDepth.get()
        nestedAnalyzeUrlBindingDepth.set(previousDepth + 1)
        return try {
            block()
        } finally {
            if (previousDepth == 0) nestedAnalyzeUrlBindingDepth.remove()
            else nestedAnalyzeUrlBindingDepth.set(previousDepth)
        }
    }

    private fun isNestedAnalyzeUrlBinding(): Boolean =
        nestedAnalyzeUrlBindingDepth.get() > 0

    private fun effectiveSourceKey(): String = sourceContextProvider()?.getKey() ?: sourceKey
    fun getKey(): String = effectiveSourceKey()
    fun getSource(): io.legado.app.data.entities.BaseSource? = sourceContextProvider()?.getPinnedSource()
    fun getTag(): String? = sourceContextProvider()?.getTag()

    var concurrentRate: String?
        get() = sourceContextProvider()?.concurrentRate
        set(value) { activeSourceContext().concurrentRate = value }
    var loginUrl: String?
        get() = sourceContextProvider()?.loginUrl
        set(value) { activeSourceContext().loginUrl = value }
    var loginUi: String?
        get() = sourceContextProvider()?.loginUi
        set(value) { activeSourceContext().loginUi = value }
    var header: String?
        get() = sourceContextProvider()?.header
        set(value) { activeSourceContext().header = value }
    var enabledCookieJar: Boolean?
        get() = sourceContextProvider()?.enabledCookieJar
        set(value) { activeSourceContext().enabledCookieJar = value }
    var jsLib: String?
        get() = sourceContextProvider()?.jsLib
        set(value) { activeSourceContext().jsLib = value }

    fun getHeaderMap(hasLoginHeader: Boolean): HashMap<String, String?> =
        activeSourceContext().getHeaderMap(hasLoginHeader)
    fun getHeaderMap(): HashMap<String, String?> = getHeaderMap(false)
    fun evalJS(script: String): Any? = activeSourceContext().evalJS(script)
    fun evalJS(script: String, bindingsConfig: ScriptBindings.() -> Unit): Any? =
        activeSourceContext().evalJS(script, bindingsConfig)
    fun getLoginJs(): String? = sourceContextProvider()?.getLoginJs()
    fun getLoginUiJs(): String? = sourceContextProvider()?.getLoginUiJs()
    fun isLoginUiV2(): Boolean = sourceContextProvider()?.isLoginUiV2() ?: false
    fun hasLoginForm(): Boolean = sourceContextProvider()?.hasLoginForm() ?: false
    fun hasLogin(): Boolean = sourceContextProvider()?.hasLogin() ?: false
    fun login() = activeSourceContext().login()
    fun evalLoginUiV2(stateJson: String): String? = activeSourceContext().evalLoginUiV2(stateJson)
    fun evalLoginUiV2(stateJson: String, book: Any?, chapter: Any?): String? =
        activeSourceContext().evalLoginUiV2(stateJson, book, chapter)
    fun evalLoginActionV2(action: String, stateJson: String, formJson: String): String? =
        activeSourceContext().evalLoginActionV2(action, stateJson, formJson)
    fun evalLoginActionV2(
        action: String, stateJson: String, formJson: String, book: Any?, chapter: Any?,
    ): String? = activeSourceContext().evalLoginActionV2(action, stateJson, formJson, book, chapter)
    fun getLoginHeader(): String? = activeSourceContext().getLoginHeader()
    fun getLoginHeaderMap(): Map<String, String?>? = activeSourceContext().getLoginHeaderMap()
    fun putLoginHeader(header: String) = activeSourceContext().putLoginHeader(header)
    fun removeLoginHeader() = activeSourceContext().removeLoginHeader()
    fun getLoginInfo(): String? = activeSourceContext().getLoginInfo()
    fun getLoginInfoMap(): MutableMap<String, String?> = activeSourceContext().getLoginInfoMap()
    fun putLoginInfo(info: String): Boolean = activeSourceContext().putLoginInfo(info)
    fun removeLoginInfo() = activeSourceContext().removeLoginInfo()
    fun getVariable(): String = sourceContextProvider()?.getVariable().orEmpty()
    fun setVariable(variable: String?) = activeSourceContext().setVariable(variable)
    fun putVariable(variable: String?) = activeSourceContext().putVariable(variable)
    fun refreshExplore() = activeSourceContext().refreshExplore()
    fun refreshJSLib() = activeSourceContext().refreshJSLib()

    fun getSourceNavigationContext(): CoroutineContext =
        sourceContextProvider()?.getSourceNavigationContext() ?: EmptyCoroutineContext
    fun getBatchContext(): BatchContentContext? = sourceContextProvider()?.getBatchContext()

    /** Expose the same app-private FileDoc path resolution used by Legado's file helpers. */
    fun getFile(path: String): File = localFileStore.resolveFile(path)
    fun androidId(): String = androidIdProvider()

    /** Pinned Legado chapter-number normalization. */
    fun toNumChapter(value: String?): String? {
        value ?: return null
        val match = Regex("(第)(.+?)(章)").find(value) ?: return value
        return match.groupValues[1] + legadoStringToInt(match.groupValues[2]) + match.groupValues[3]
    }

    private fun legadoStringToInt(value: String): Int {
        val normalized = value.map { ch ->
            when {
                ch.code == 0x3000 -> ' '
                ch.code in 0xFF01..0xFF5E -> (ch.code - 65248).toChar()
                else -> ch
            }
        }.joinToString("").replace(Regex("\\s+"), "")
        return normalized.toIntOrNull() ?: legadoChineseNumToInt(normalized)
    }

    private fun legadoChineseNumToInt(value: String): Int {
        val map = mapOf(
            '零' to 0, '一' to 1, '二' to 2, '三' to 3, '四' to 4,
            '五' to 5, '六' to 6, '七' to 7, '八' to 8, '九' to 9,
            '十' to 10, '〇' to 0, '壹' to 1, '贰' to 2, '叁' to 3,
            '肆' to 4, '伍' to 5, '陆' to 6, '柒' to 7, '捌' to 8,
            '玖' to 9, '拾' to 10, '两' to 2, '百' to 100, '佰' to 100,
            '千' to 1000, '仟' to 1000, '万' to 10000, '亿' to 100000000,
        )
        var result = 0
        var current = 0
        var billion = 0
        val chars = value.toCharArray()
        if (chars.size > 1 && value.matches(Regex("^[〇零一二三四五六七八九壹贰叁肆伍陆柒捌玖]$"))) {
            val digitString = StringBuilder()
            for (char in chars) digitString.append(map[char] ?: return -1)
            return digitString.toString().toIntOrNull() ?: -1
        }
        return runCatching {
            for (index in chars.indices) {
                val number = map[chars[index]] ?: error("Unsupported Chinese numeral")
                when {
                    number == 100000000 -> {
                        result += current
                        result *= number
                        billion = billion * 100000000 + result
                        result = 0
                        current = 0
                    }
                    number == 10000 -> {
                        result += current
                        result *= number
                        current = 0
                    }
                    number >= 10 -> {
                        if (current == 0) current = 1
                        result += number * current
                        current = 0
                    }
                    else -> {
                        current = if (
                            index >= 2 && index == chars.lastIndex &&
                            (map[chars[index - 1]] ?: 0) > 10
                        ) number * (map[chars[index - 1]] ?: 0) / 10
                        else current * 10 + number
                    }
                }
            }
            result + current + billion
        }.getOrDefault(-1)
    }

    /** BaseSource.putConcurrent() alias exposed through the java binding. */
    fun putConcurrent(concurrentRate: String) = concurrentRateUpdater(effectiveSourceKey(), concurrentRate)

    /** AnalyzeRule.getString defaults to HTML-unescaping and current content. */
    fun getString(rule: String?): String = getStringValue(rule, null, isUrl = false, unescape = true)
    fun getString(rule: String?, content: Any?): String = getStringValue(rule, content, isUrl = false, unescape = true)
    fun getString(rule: String?, unescape: Boolean): String = getStringValue(rule, null, isUrl = false, unescape = unescape)
    /** isUrl resolves the extracted value against redirectUrl; it does not fetch mContent. */
    fun getString(rule: String?, content: Any?, isUrl: Boolean): String =
        getStringValue(rule, content, isUrl = isUrl, unescape = true)

    private fun getStringValue(rule: String?, content: Any?, isUrl: Boolean, unescape: Boolean): String {
        val normalizedRule = rule.orEmpty()
        if (normalizedRule.isEmpty()) return ""
        val suppliedContent = content?.let(::sourceRuleContentString)
        val extracted = if (suppliedContent == null) ruleStringReader(normalizedRule)
        else ruleStringReaderWithContent(normalizedRule, suppliedContent)
        val value = if (unescape) StringEscapeUtils.unescapeHtml4(extracted) else extracted
        if (!isUrl) return value
        return if (value.isBlank()) baseUrlProvider().orEmpty()
        else NetworkUtils.getAbsoluteURL(redirectUrl, value)
    }

    /** AnalyzeRule returns a nullable Java List; valid no-match remains an empty list. */
    fun getStringList(rule: String?): List<String>? = getStringList(rule, null, false)
    fun getStringList(rule: String?, content: Any?): List<String>? = getStringList(rule, content, false)

    fun getStringList(rule: String?, content: Any?, isUrl: Boolean): List<String>? {
        val normalizedRule = rule.orEmpty()
        if (normalizedRule.isEmpty()) return null
        val suppliedContent = content?.let(::sourceRuleContentString)
        val values = if (suppliedContent == null) ruleStringListReader(normalizedRule)
        else ruleStringListReaderWithContent(normalizedRule, suppliedContent)
        if (!isUrl) return values

        // Match pinned AnalyzeRule.getStringList(isUrl = true): resolve each entry
        // against the active redirect URL, discard empty results and keep first occurrence.
        val resolved = ArrayList<String>(values.size)
        values.forEach { value ->
            val absoluteUrl = NetworkUtils.getAbsoluteURL(redirectUrl, value)
            if (absoluteUrl.isNotEmpty() && absoluteUrl !in resolved) {
                resolved += absoluteUrl
            }
        }
        return resolved
    }

    /** Safe element wrappers preserve AnalyzeRule's null-on-no-match contract. */
    fun getElement(rule: String?): LegadoSourceElement? {
        val normalizedRule = rule.orEmpty()
        return if (normalizedRule.isEmpty()) null else ruleElementReader(normalizedRule)
    }

    fun getElement(rule: String?, content: Any?): LegadoSourceElement? {
        val normalizedRule = rule.orEmpty()
        if (normalizedRule.isEmpty()) return null
        val suppliedContent = content?.let(::sourceRuleContentString)
        return if (suppliedContent == null) ruleElementReader(normalizedRule)
        else ruleElementReaderWithContent(normalizedRule, suppliedContent)
    }

    fun getElements(rule: String?): LegadoSourceElementList {
        val normalizedRule = rule.orEmpty()
        return if (normalizedRule.isEmpty()) LegadoSourceElementList(emptyList())
        else ruleElementsReader(normalizedRule)
    }

    fun getElements(rule: String?, content: Any?): LegadoSourceElementList {
        val normalizedRule = rule.orEmpty()
        if (normalizedRule.isEmpty()) return LegadoSourceElementList(emptyList())
        val suppliedContent = content?.let(::sourceRuleContentString)
        return if (suppliedContent == null) ruleElementsReader(normalizedRule)
        else ruleElementsReaderWithContent(normalizedRule, suppliedContent)
    }

    private fun scriptableJsonValue(value: Any?, seen: MutableSet<Scriptable>): Any? {
        val unwrapped = (value as? Wrapper)?.unwrap() ?: value
        return when (unwrapped) {
            null, is String, is Number, is Boolean -> unwrapped
            is Scriptable -> {
                if (!seen.add(unwrapped)) return null
                try {
                    if (unwrapped is NativeArray) {
                        val length = unwrapped.length.toInt().coerceIn(0, 100_000)
                        List(length) { index ->
                            scriptableJsonValue(ScriptableObject.getProperty(unwrapped, index), seen)
                        }
                    } else {
                        linkedMapOf<String, Any?>().apply {
                            unwrapped.ids.forEach { id ->
                                val key = id.toString()
                                val child = ScriptableObject.getProperty(unwrapped, key)
                                if (child !== Undefined.instance && child !is Function) {
                                    put(key, scriptableJsonValue(child, seen))
                                }
                            }
                        }
                    }
                } finally {
                    seen.remove(unwrapped)
                }
            }
            is Map<*, *> -> unwrapped.entries.associate { (key, child) ->
                key.toString() to scriptableJsonValue(child, seen)
            }
            is Iterable<*> -> unwrapped.map { scriptableJsonValue(it, seen) }
            is Array<*> -> unwrapped.map { scriptableJsonValue(it, seen) }
            is Function -> null
            else -> unwrapped.toString()
        }
    }

    private fun sourceRuleContentString(content: Any): String {
        val value = (content as? Wrapper)?.unwrap() ?: content
        return when (value) {
            is String -> value
            is Scriptable -> {
                val context = Context.getCurrentContext()
                    ?: throw RhinoHostFailure(EngineErrorCode.UNSUPPORTED_RULE, "AnalyzeRule object content requires an active Rhino context")
                GSON.toJson(
                    scriptableJsonValue(
                        value,
                        Collections.newSetFromMap(IdentityHashMap<Scriptable, Boolean>()),
                    ),
                )
            }
            is Map<*, *>, is Iterable<*>, is Array<*> -> GSON.toJson(value)
            else -> value.toString()
        }
    }

    /** Explicit stored-string accessor for host integrations. */
    fun getStoredString(key: String): String {
        requireValidKey(key)
        return store.get(sourceId, key).orEmpty()
    }

    /** Explicit variable API for values written by java.put/putString. */
    fun getVariable(key: String): String = getStoredString(key)

    fun setContent(content: Any?): RhinoSafeSourceJavaExtensions = setContent(content, null)

    /** AnalyzeRule.setContent is chainable and may update the current base URL. */
    fun setContent(content: Any?, baseUrl: String?): RhinoSafeSourceJavaExtensions {
        val value = content ?: throw AssertionError("内容不可空（Content cannot be null）")
        val body = sourceRuleContentString(value)
        require(body.length <= MAX_VALUE_CHARS * 512) { "Legado content exceeds the size limit" }
        contentWriter(body)
        if (baseUrl != null) setBaseUrl(baseUrl)
        return this
    }

    fun setBaseUrl(baseUrl: String?): RhinoSafeSourceJavaExtensions {
        if (baseUrl != null) baseUrlWriter(baseUrl)
        return this
    }

    /** AnalyzeUrl redirect URL is independent from the current base URL. */
    fun setRedirectUrl(url: String): URL? {
        if (url.startsWith("data:", ignoreCase = true)) return redirectUrl
        val parsedUrl = try {
            URL(url)
        } catch (_: Exception) {
            // Pinned AnalyzeRule keeps the last valid redirect URL when parsing fails.
            return redirectUrl
        }
        redirectUrl = parsedUrl
        return redirectUrl
    }

    /** Download to the shared externalCache-relative file path used by pinned Legado. */
    fun downloadFile(url: String): String {
        val key = md5Encode16(url)
        val temporaryPath = "/$key.download"
        var finalPath: String? = null
        try {
            val response = httpConnectBytesStreamRequest(url) { input ->
                localFileStore.writeFile(temporaryPath) { output -> input.copyTo(output) }
            }
            val suffix = response.analyzeUrlType ?: legadoUrlSuffix(url)
            val path = "/$key.$suffix"
            finalPath = path
            if (path != temporaryPath) localFileStore.moveFile(temporaryPath, path)
            return path
        } catch (error: Exception) {
            localFileStore.deleteFile(temporaryPath)
            finalPath?.let(localFileStore::deleteFile)
            throw error
        }
    }

    @Deprecated("Deprecated", ReplaceWith("downloadFile(url)"))
    fun downloadFile(content: String, url: String): String {
        val type = downloadFileTypeResolver(url) ?: return ""
        val path = "/${md5Encode16(url)}.$type"
        val bytes = decodeHexLikeHutool(content) ?: byteArrayOf()
        localFileStore.writeFile(path, bytes)
        return path
    }

    /** Read a file addressed relative to the app's external cache directory. */
    fun readFile(path: String): ByteArray? = localFileStore.readFile(path)

    fun readTxtFile(path: String): String {
        val bytes = readFile(path) ?: return ""
        val charsetName = detectFileCharset(bytes)
        return String(bytes, Charset.forName(charsetName))
    }

    fun readTxtFile(path: String, charsetName: String): String {
        val bytes = readFile(path) ?: return ""
        return String(bytes, Charset.forName(charsetName))
    }

    fun cacheFile(urlStr: String): String = cacheFile(urlStr, 0)

    fun cacheFile(urlStr: String, saveTime: Int): String {
        val cacheKey = md5Encode16(urlStr)
        val cachedPath = getLegadoGlobalCacheValue(store, cacheKey, System.currentTimeMillis())
        if (!cachedPath.isNullOrBlank() && localFileStore.exists(cachedPath)) {
            return readTxtFile(cachedPath)
        }
        if (!cachedPath.isNullOrBlank()) deleteLegadoGlobalCacheValue(store, cacheKey)
        val path = downloadFile(urlStr)
        putLegadoGlobalCacheValue(
            store,
            cacheKey,
            path,
            saveTime.toLong(),
            System.currentTimeMillis(),
        )
        return readTxtFile(path)
    }

    /** Delete a file or directory using the pinned externalCache-relative path semantics. */
    fun deleteFile(path: String): Boolean = localFileStore.deleteFile(path)

    fun getTxtInFolder(path: String): String {
        if (path.isEmpty()) return ""
        val files = localFileStore.listFiles(path)
        if (files != null) {
            if (files.isEmpty()) {
                throw StringIndexOutOfBoundsException("index -1, length 0")
            }
            val content = files.map { filePath ->
                val bytes = localFileStore.readFile(filePath)
                    ?: throw java.io.FileNotFoundException(filePath)
                String(bytes, Charset.forName(detectFileCharset(bytes)))
            }.joinToString("\n")
            localFileStore.deleteFile(path)
            return content
        }
        localFileStore.deleteFile(path)
        return ""
    }

    fun getZipByteArrayContent(url: String, path: String): ByteArray? {
        val bytes = if (url.isAbsoluteHttpUrl()) {
            val response = httpConnectBytesRequest(url)
            response.bodyBytes ?: response.body.toByteArray(Charsets.UTF_8)
        } else {
            hexDecodeToByteArray(url)!!
        }
        return getZipEntryBytesLikePinnedUpstream(bytes, path)
    }

    fun getZipStringContent(url: String, path: String): String {
        val bytes = getZipByteArrayContent(url, path) ?: return ""
        val charsetName = CharsetDetector().setText(bytes).detect()?.name ?: "UTF-8"
        return String(bytes, Charset.forName(charsetName))
    }

    fun getZipStringContent(url: String, path: String, charsetName: String): String {
        val bytes = getZipByteArrayContent(url, path) ?: return ""
        return String(bytes, Charset.forName(charsetName))
    }

    fun getRarByteArrayContent(url: String, path: String): ByteArray? =
        archiveSupport.readEntry(readArchiveBytes(url), path)

    fun get7zByteArrayContent(url: String, path: String): ByteArray? =
        archiveSupport.readEntry(readArchiveBytes(url), path)

    fun getRarStringContent(url: String, path: String): String =
        archiveSupport.readText(readArchiveBytes(url), path)

    fun getRarStringContent(url: String, path: String, charsetName: String): String =
        archiveSupport.readText(readArchiveBytes(url), path, charsetName)

    fun get7zStringContent(url: String, path: String): String =
        archiveSupport.readText(readArchiveBytes(url), path)

    fun get7zStringContent(url: String, path: String, charsetName: String): String =
        archiveSupport.readText(readArchiveBytes(url), path, charsetName)

    fun unzipFile(zipPath: String): String = unArchiveFile(zipPath)

    fun un7zFile(zipPath: String): String = unArchiveFile(zipPath)

    fun unrarFile(zipPath: String): String = unArchiveFile(zipPath)

    fun unArchiveFile(zipPath: String): String = archiveSupport.extract(zipPath)

    private fun readArchiveBytes(url: String): ByteArray {
        if (!url.isAbsoluteHttpUrl()) return hexDecodeToByteArray(url)!!
        val response = httpConnectBytesRequest(url)
        return response.bodyBytes ?: response.body.toByteArray(Charsets.UTF_8)
    }

    fun putString(key: String, value: String): String {
        requireValidKey(key)
        require(value.length <= MAX_VALUE_CHARS) { "Legado java.putString value exceeds the size limit" }
        store.put(sourceId, key, value)
        return value
    }

    /** BaseSource.get(key): reads the source-scoped value written by BaseSource.put(key, value). */
    fun get(key: String): String =
        if (isNestedAnalyzeUrlBinding()) "" else activeSourceContext().get(key)

    private fun detectFileCharset(bytes: ByteArray): String {
        val sample = ByteArrayOutputStream()
        var collected = 0
        for (byte in bytes) {
            if (byte < 0 && collected < 8_000) {
                sample.write(byte.toInt())
                collected++
            }
        }
        if (collected == 0) return StandardCharsets.UTF_8.name()
        return CharsetDetector().setText(sample.toByteArray()).detect()?.name
            ?: StandardCharsets.UTF_8.name()
    }

    private fun legadoUrlSuffix(url: String): String {
        val optionStart = LEGADO_URL_OPTION_PATTERN.find(url)?.range?.first ?: url.length
        val cleanUrl = url.substring(0, optionStart)
        val suffix = cleanUrl.substringAfterLast("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringAfterLast(".", "")
        return if (suffix.length > 5 || !LEGADO_FILE_SUFFIX_PATTERN.matches(suffix)) {
            "ext"
        } else {
            suffix
        }
    }


    fun get(url: String): Connection.Response = get(url, null)

    fun get(url: String, headers: Any?): Connection.Response = get(url, headers, null)

    fun get(url: String, headers: Any?, timeout: Int?): Connection.Response {
        val parsedHeaders = jsoupRequestHeaders(parseRequestHeaders(headers))
        val response = httpRequestForJsoup("GET", url, null, parsedHeaders, (timeout ?: 30_000).toLong())
        return response.toJsoupConnectionResponse(url)
    }

    fun head(url: String): Connection.Response = head(url, null)

    fun head(url: String, headers: Any?): Connection.Response = head(url, headers, null)

    fun head(url: String, headers: Any?, timeout: Int?): Connection.Response {
        val parsedHeaders = jsoupRequestHeaders(parseRequestHeaders(headers))
        val response = httpRequestForJsoup("HEAD", url, null, parsedHeaders, (timeout ?: 30_000).toLong())
        return response.toJsoupConnectionResponse(url)
    }

    fun post(url: String, body: String): Connection.Response = post(url, body, null)

    fun post(url: String, body: String, headers: Any?): Connection.Response =
        post(url, body, headers, null)

    fun post(url: String, body: String, headers: Any?, timeout: Int?): Connection.Response {
        val parsedHeaders = jsoupRequestHeaders(parseRequestHeaders(headers))
        val response = httpRequestForJsoup("POST", url, body, parsedHeaders, (timeout ?: 30_000).toLong())
        return response.toJsoupConnectionResponse(url)
    }

    fun connect(url: String): RhinoSourceHttpResponse =
        httpConnectRequest(url).toStrResponse()

    @kotlin.jvm.JvmSynthetic
    fun connect(url: String, header: String?): RhinoSourceHttpResponse =
        connect(url, header, null)

    fun connect(url: String, header: String?, callTimeout: Long?): RhinoSourceHttpResponse {
        if (callTimeout != null) return hostCapabilities.connect(url, header, callTimeout)
        // Pinned AnalyzeUrl uses GSON.fromJsonObject(...).getOrNull(); malformed
        // optional header JSON therefore means "no override", not a thrown parse error.
        val parsedHeaders = header?.let { runCatching { parseRequestHeaders(it) }.getOrNull() }
        val response = if (parsedHeaders == null) httpConnectRequest(url)
        else httpRequestWithHeaderOverride(url, parsedHeaders)
        return response.toStrResponse()
    }

    fun connect(url: String, headers: Any?): RhinoSourceHttpResponse {
        val override = headers?.let { runCatching { parseRequestHeaders(it) }.getOrNull() }
        return (if (override == null) httpConnectRequest(url)
            else httpRequestWithHeaderOverride(url, override)).toStrResponse()
    }

    fun ajaxTestAll(urls: Array<String>, timeout: Int): Array<RhinoSourceHttpResponse> =
        executeAjaxTestAll(urls, timeout.toLong(), skipRateLimit = false)

    fun ajaxTestAll(
        urls: Array<String>,
        timeout: Int,
        skipRateLimit: Boolean,
    ): Array<RhinoSourceHttpResponse> =
        executeAjaxTestAll(urls as Any?, timeout.toLong(), skipRateLimit)

    private fun executeAjaxTestAll(
        urls: Any?,
        timeoutMillis: Long,
        skipRateLimit: Boolean,
    ): Array<RhinoSourceHttpResponse> {
        require(timeoutMillis >= 0) { "ajaxTestAll timeout must not be negative" }
        val normalizedUrls = parseBatchUrls(urls, "java.ajaxTestAll")
        nestedAjaxBatchHost()?.takeIf { it.hasNestedAjaxBatchHost }?.let {
            return it.executeNestedAjaxBatch(normalizedUrls.toTypedArray(), skipRateLimit, timeoutMillis, true)
        }
        val request = if (skipRateLimit) httpRequestWithTimeoutSkipRateLimit else httpRequestWithTimeout
        return executeBatchRequests(normalizedUrls) { url ->
            try {
                request("GET", url, null, emptyMap(), timeoutMillis).toStrResponse()
            } catch (failure: Exception) {
                // Pinned AnalyzeUrl isTest=true returns a synthetic StrResponse and
                // stores its legacy error code in callTime instead of aborting the batch.
                if (failure is java.util.concurrent.CancellationException) throw failure
                RhinoSourceHttpResponse(url, failure.message).apply {
                    putCallTime(failure.toPinnedAnalyzeUrlTestErrorCode())
                }
            }
        }
    }

    fun ajaxAll(urls: Array<String>): Array<RhinoSourceHttpResponse> =
        ajaxAll(urls as Any?)

    fun ajaxAll(
        urls: Array<String>,
        skipRateLimit: Boolean,
    ): Array<RhinoSourceHttpResponse> =
        executeAjaxAll(urls as Any?, skipRateLimit)

    /** Pinned ajaxAll uses mapAsync(AppConfig.threadCount) and preserves input order. */
    fun ajaxAll(urls: Any?): Array<RhinoSourceHttpResponse> =
        executeAjaxAll(urls, skipRateLimit = false)

    private fun executeAjaxAll(urls: Any?, skipRateLimit: Boolean): Array<RhinoSourceHttpResponse> {
        val normalizedUrls = parseBatchUrls(urls, "java.ajaxAll")
        nestedAjaxBatchHost()?.takeIf { it.hasNestedAjaxBatchHost }?.let {
            return it.executeNestedAjaxBatch(normalizedUrls.toTypedArray(), skipRateLimit, null, false)
        }
        val request = if (skipRateLimit) httpRequestSkipRateLimit else httpRequest
        return executeBatchRequests(normalizedUrls) { url ->
            request("GET", url, null, emptyMap()).toStrResponse()
        }
    }

    private fun nestedAjaxBatchHost(): SourceNestedAjaxHost? =
        getSource() as? SourceNestedAjaxHost

    private fun parseBatchUrls(urls: Any?, methodName: String): List<String> {
        val values = when (urls) {
            is Scriptable -> {
                val length = (ScriptableObject.getProperty(urls, "length") as? Number)?.toInt()
                    ?: throw IllegalArgumentException("$methodName expects an array of URLs")
                (0 until length).map { index -> ScriptableObject.getProperty(urls, index) }
            }
            is Iterable<*> -> urls.toList()
            is Array<*> -> urls.toList()
            is String -> {
                val json = com.google.gson.JsonParser.parseString(urls)
                require(json.isJsonArray) { "$methodName string input must be a JSON array" }
                json.asJsonArray.map { it.asString }
            }
            else -> throw IllegalArgumentException("$methodName expects an array of URLs")
        }
        return values.map { value ->
            value?.toString()?.trim().orEmpty().also { url ->
                require(url.isNotEmpty()) { "$methodName URL must not be blank" }
            }
        }
    }

    private fun executeBatchRequests(
        urls: List<String>,
        request: (String) -> RhinoSourceHttpResponse,
    ): Array<RhinoSourceHttpResponse> {
        if (urls.isEmpty()) return emptyArray()
        val workerCount = minOf(hostCapabilities.threadCount().coerceAtLeast(1), urls.size)
        val executor = Executors.newFixedThreadPool(workerCount)
        val completion = java.util.concurrent.ExecutorCompletionService<Pair<Int, RhinoSourceHttpResponse>>(executor)
        // Keep only one worker-window of submitted futures. The old urls.map/submit-all
        // path created an unbounded executor queue and retained one Future per URL.
        val inFlight = linkedSetOf<java.util.concurrent.Future<Pair<Int, RhinoSourceHttpResponse>>>()
        val ordered = arrayOfNulls<RhinoSourceHttpResponse>(urls.size)
        var nextIndex = 0
        var completed = 0

        fun submitNext() {
            val index = nextIndex++
            inFlight += completion.submit(Callable { index to request(urls[index]) })
        }

        fun ensureEvaluationActive() {
            evaluationJob?.ensureActive()
            rhinoContextOrNull?.coroutineContext?.ensureActive()
        }

        return try {
            repeat(workerCount) { submitNext() }
            while (completed < urls.size) {
                val finished = completion.poll(10, TimeUnit.MILLISECONDS)
                if (finished == null) {
                    ensureEvaluationActive()
                    continue
                }
                ensureEvaluationActive()
                inFlight.remove(finished)
                val (index, response) = finished.get()
                ordered[index] = response
                completed += 1
                if (nextIndex < urls.size) submitNext()
            }
            ordered.map { requireNotNull(it) }.toTypedArray()
        } catch (failure: ExecutionException) {
            inFlight.forEach { it.cancel(true) }
            val cause = failure.cause
            if (cause is CancellationException) throw cause
            throw cause ?: failure
        } catch (cancelled: CancellationException) {
            inFlight.forEach { it.cancel(true) }
            throw cancelled
        } catch (interrupted: InterruptedException) {
            inFlight.forEach { it.cancel(true) }
            Thread.currentThread().interrupt()
            throw CancellationException("Legado batch request was interrupted").also {
                it.initCause(interrupted)
            }
        } finally {
            executor.shutdownNow()
        }
    }

    private fun parseRequestHeaders(headers: Any?): Map<String, String> =
        if (headers is Scriptable) {
            val scriptableValues = LinkedHashMap<String, Any?>()
            headers.ids.forEach { id ->
                val name = id.toString()
                scriptableValues[name] = headers.get(name, headers)
            }
            parseJsRequestHeaders(scriptableValues)
        } else {
            parseJsRequestHeaders(headers)
        }

    fun put(key: String, value: String): String {
        if (isNestedAnalyzeUrlBinding()) {
            if (key == "bookName" || key == "title") {
                log("≡变量 $key 在特定情况下会被覆盖，建议使用其他键名")
            }
            return value
        }
        return activeSourceContext().put(key, value)
    }

    /** Pinned JsExtensions timestamp overload. */
    fun timeFormat(timestamp: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))

    fun timeFormat(timestamp: Number): String = timeFormat(timestamp.toLong())

    fun timeFormat(timestamp: String): String =
        timestamp.toLongOrNull()?.let { timeFormat(it) }.orEmpty()

    fun timeFormatUTC(timestamp: Long, format: String, sh: Int): String? =
        SimpleDateFormat(format, Locale.getDefault()).run {
            timeZone = SimpleTimeZone(sh, "UTC")
            format(Date(timestamp))
        }

    fun timeFormatUTC(timestamp: Number, format: String, offsetMillis: Int): String? =
        timeFormatUTC(timestamp.toLong(), format, offsetMillis)

    fun timeFormatUTC(timestamp: String, format: String, offsetMillis: Int): String? =
        timestamp.toLongOrNull()?.let { timeFormatUTC(it, format, offsetMillis) }.orEmpty()

    fun hexDecodeToByteArray(hex: String): ByteArray? = decodeHexLikeHutool(hex)

    fun hexEncodeToString(value: String): String? =
        value.toByteArray(Charsets.UTF_8).joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }

    fun logType(value: Any?) {
        log(value?.javaClass?.name ?: "null")
    }

    fun htmlFormat(value: String): String = formatKeepImages(value, null)

    fun htmlFormat(value: String, redirectUrl: String): String =
        formatKeepImages(value, redirectUrl.takeIf(String::isNotBlank))

    private fun formatKeepImages(html: String, redirectUrl: String?): String {
        var imageIndex = 0
        val images = linkedMapOf<String, String>()
        var text = html
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace("\\r\\n", "\\n")
            .replace("\\n", "\n")
            .replace("\\r", "\n")
            .replace(Regex("(&nbsp;)+", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("&(?:ensp|emsp);", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("(&thinsp;|&zwnj;|&zwj;|\\u2009|\\u200C|\\u200D)", RegexOption.IGNORE_CASE), "")

        text = Regex("<img\\b[^>]*>", setOf(RegexOption.IGNORE_CASE)).replace(text) { match ->
            // Prefer lazy-load attributes over placeholder src values. Attribute
            // matching must not let the "src" alternative steal the tail of
            // "data-src" or "data-original".
            val rawUrl = listOf("data-original", "data-src", "data-lazy-src", "src")
                .firstNotNullOfOrNull { attribute ->
                    Regex("""(?i)(?:^|\s)${Regex.escape(attribute)}\s*=\s*["']([^"']+)["']""")
                        .find(match.value)?.groupValues?.getOrNull(1)?.trim()
                        ?.takeIf(String::isNotBlank)
                }.orEmpty()
            if (rawUrl.isBlank()) return@replace ""
            val absoluteUrl = runCatching {
                val resolvedUrl = if (redirectUrl != null) {
                    app.badcat.engine.WebUrlResolver.resolve(redirectUrl, rawUrl)
                } else {
                    rawUrl
                }
                val candidate = java.net.URI(resolvedUrl)
                val isHttpImage = candidate.scheme.equals("http", true) ||
                    candidate.scheme.equals("https", true)
                val isRedirectedDataImage = redirectUrl != null &&
                    candidate.scheme.equals("data", true) &&
                    rawUrl.startsWith("data:image/", ignoreCase = true)
                require(isHttpImage || isRedirectedDataImage) {
                    "Image URL must use HTTP(S) or a redirected data:image URL"
                }
                // Validate the authority for HTTP(S), but do not reject data:image
                // URLs: they have no host and are accepted by the upstream formatter.
                if (isHttpImage) {
                    require(!candidate.host.isNullOrBlank()) { "Unsafe image URL" }
                }
                candidate.toASCIIString()
            }.getOrNull() ?: return@replace ""
            val token = "__BADCAT_IMAGE_${imageIndex++}__"
            images[token] = "<img src=\"${absoluteUrl.replace("&", "&amp;").replace("\"", "&quot;")}\">"
            token
        }

        text = text
            .replace(Regex("<!--.*?-->", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("</?(?:div|p|br|hr|h[1-6]|article|dd|dl|li|tr|section|header|footer|blockquote)[^>]*>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</?(?!img\\b)[a-zA-Z][^<>]*>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[ \\t]*\\n+[ \\t]*"), "\n　　")
            .replace(Regex("^[\\n\\s]+"), "")
            .replace(Regex("[\\n\\s]+$"), "")

        images.forEach { (token, image) -> text = text.replace(token, image) }
        return text
    }

    /** Synchronous convenience overload retained for host call sites. */
    fun ajax(urlAndOptions: String): String? = ajax(urlAndOptions as Any, null)

    /** Upstream accepts either a URL string or a list whose first item is the URL. */
    fun ajax(url: Any): String? = ajax(url, null)

    fun ajax(url: Any, callTimeout: Long?): String? {
        val value = when (url) {
            is List<*> -> url.firstOrNull().toString()
            is Scriptable -> {
                val length = (ScriptableObject.getProperty(url, "length") as? Number)?.toInt() ?: 0
                if (length > 0) ScriptableObject.getProperty(url, 0).toString() else ""
            }
            else -> url.toString()
        }
        return if (callTimeout == null) {
            ajaxRequest(value)
        } else {
            ajaxRequestWithTimeout?.invoke(value, callTimeout)
                ?: hostCapabilities.ajax(value, callTimeout)
        }
    }

    fun randomUUID(): String = UUID.randomUUID().toString()

    /** Fetch a source-owned helper script; callers decide whether/how to evaluate its text. */
    /** Pinned JsExtensions.importScript caches remote scripts and reads local cache paths. */
    fun importScript(path: String): String =
        if (path.startsWith("http")) cacheFile(path) else readTxtFile(path)

    /** Stable mobile WebView-compatible UA for rules that request the host UA. */
    fun getWebViewUA(): String = webViewUserAgent

    /** Legado-compatible, source-scoped cookie lookup. */
    fun getCookie(tag: String): String = cookieReader(tag)

    fun getCookie(tag: String, key: String?): String {
        val cookie = cookieReader(tag)
        if (key == null) return cookie
        // Pinned CookieStore.getKey delegates to cookieToMap; duplicate names are last-write-wins.
        return io.legado.app.help.http.CookieStore.cookieToMap(cookie)[key].orEmpty()
    }

    fun log(value: Any?): Any? {
        val source = sourceContextProvider()
        source?.getSourceNavigationContext()?.ensureActive()
        source?.let {
            io.legado.app.model.Debug.log(it.getKey(), value.toString())
        } ?: io.legado.app.model.Debug.log(value.toString())
        io.legado.app.constant.AppLog.putDebug("${source?.getTag() ?: "源"}调试输出: $value")
        hostCapabilities.log("${source?.getTag() ?: "源"}: ${value.toString()}")
        return value
    }

    override fun md5Encode(value: String): String = digest("MD5", value)

    /** Match pinned DigestUtil algorithm dispatch without a local algorithm allow-list. */
    override fun digestHex(data: String, algorithm: String): String =
        DigestUtil.digester(algorithm).digestHex(data)

    override fun digestBase64Str(data: String, algorithm: String): String =
        Base64.getEncoder().encodeToString(DigestUtil.digester(algorithm).digest(data))

    override fun HMacHex(data: String, algorithm: String, key: String): String =
        HMac(algorithm, key.toByteArray(Charsets.UTF_8)).digestHex(data)

    override fun HMacBase64(data: String, algorithm: String, key: String): String =
        Base64.getEncoder().encodeToString(
            HMac(algorithm, key.toByteArray(Charsets.UTF_8)).digest(data),
        )

    override fun md5Encode16(value: String): String = md5Encode(value).substring(8, 24)

    fun base64Encode(value: String): String? = encodeBase64(value.toByteArray(Charsets.UTF_8), 2)

    fun base64Encode(value: String, flags: Int): String? =
        encodeBase64(value.toByteArray(Charsets.UTF_8), flags)

    fun base64Decode(value: String?): String =
        String(decodeBase64(value.orEmpty(), 0), Charsets.UTF_8)

    fun base64Decode(value: String?, charset: String): String =
        String(decodeBase64(value.orEmpty(), 0), Charset.forName(charset))

    fun base64Decode(value: String, flags: Int): String =
        String(decodeBase64(value, flags), Charsets.UTF_8)

    fun base64DecodeToString(value: String): String = base64Decode(value)

    fun base64DecodeToByteArray(value: String?): ByteArray? =
        value?.takeUnless(String::isBlank)?.let { decodeBase64(it, 0) }

    fun base64DecodeToByteArray(value: String?, flags: Int): ByteArray? =
        value?.takeUnless(String::isBlank)?.let { decodeBase64(it, flags) }

    fun bytesToStr(value: ByteArray): String = utf8Decode(value)

    fun bytesToStr(value: ByteArray, charset: String): String =
        String(value, Charset.forName(charset))

    fun hexDecodeToString(value: String): String? {
        if (value.isEmpty()) return value
        return String(hexDecodeToByteArray(value)!!, Charsets.UTF_8)
    }

    fun strToBytes(value: String): ByteArray = utf8Encode(value)

    fun strToBytes(value: String, charset: String): ByteArray = value.toByteArray(Charset.forName(charset))

    override fun aesBase64DecodeToString(value: String, key: String, transformation: String, iv: String): String? =
        createSymmetricCrypto(transformation, key, iv).decryptStr(value)

    // Keep the pinned JsEncodeUtils JVM return type and overloads visible to Rhino.
    override fun createSymmetricCrypto(
        transformation: String,
        key: ByteArray?,
        iv: ByteArray?,
    ): SymmetricCrypto {
        val symmetricCrypto = SymmetricCryptoAndroid(transformation, key)
        return if (iv != null && iv.isNotEmpty()) symmetricCrypto.setIv(iv) else symmetricCrypto
    }

    override fun createSymmetricCrypto(transformation: String, key: ByteArray): SymmetricCrypto =
        createSymmetricCrypto(transformation, key, null)

    override fun createSymmetricCrypto(transformation: String, key: String): SymmetricCrypto =
        createSymmetricCrypto(transformation, key, null)

    override fun createSymmetricCrypto(transformation: String, key: String, iv: String?): SymmetricCrypto =
        createSymmetricCrypto(
            transformation,
            key.toByteArray(Charsets.UTF_8),
            iv?.toByteArray(Charsets.UTF_8),
        )

    /** Pinned Legado asymmetric cipher factory. Key material is configured on the returned object. */
    override fun createAsymmetricCrypto(transformation: String): AsymmetricCrypto =
        AsymmetricCrypto(transformation)

    /** Pinned Legado signature factory. */
    override fun createSign(algorithm: String): Sign = Sign(algorithm)

    @Deprecated("Pinned upstream compatibility")
    override fun aesDecodeToByteArray(str: String, key: String, transformation: String, iv: String): ByteArray? =
        createSymmetricCrypto(transformation, key, iv).decrypt(str)

    @Deprecated("Pinned upstream compatibility")
    override fun aesDecodeToString(str: String, key: String, transformation: String, iv: String): String? =
        createSymmetricCrypto(transformation, key, iv).decryptStr(str)

    @Deprecated("Pinned upstream compatibility")
    override fun aesDecodeArgsBase64Str(data: String, key: String, mode: String, padding: String, iv: String): String? =
        createSymmetricCrypto(
            "AES/$mode/$padding",
            decodeBase64(key, 0),
            decodeBase64(iv, 0),
        ).decryptStr(data)

    @Deprecated("Pinned upstream compatibility")
    override fun aesBase64DecodeToByteArray(str: String, key: String, transformation: String, iv: String): ByteArray? =
        createSymmetricCrypto(transformation, key, iv).decrypt(str)

    @Deprecated("Pinned upstream compatibility")
    override fun aesEncodeToByteArray(data: String, key: String, transformation: String, iv: String): ByteArray? =
        createSymmetricCrypto(transformation, key, iv).encrypt(data)

    @Deprecated("Pinned upstream compatibility")
    override fun aesEncodeToString(data: String, key: String, transformation: String, iv: String): String? =
        createSymmetricCrypto(transformation, key, iv).decryptStr(data)

    @Deprecated("Pinned upstream compatibility")
    override fun aesEncodeToBase64ByteArray(data: String, key: String, transformation: String, iv: String): ByteArray? =
        createSymmetricCrypto(transformation, key, iv).encryptBase64(data).toByteArray(Charsets.UTF_8)

    @Deprecated("Pinned upstream compatibility")
    override fun aesEncodeToBase64String(data: String, key: String, transformation: String, iv: String): String? =
        createSymmetricCrypto(transformation, key, iv).encryptBase64(data)

    @Deprecated("Pinned upstream compatibility")
    override fun aesEncodeArgsBase64Str(data: String, key: String, mode: String, padding: String, iv: String): String? =
        createSymmetricCrypto("AES/$mode/$padding", key, iv).encryptBase64(data)

    @Deprecated("Pinned upstream compatibility")
    override fun desDecodeToString(data: String, key: String, transformation: String, iv: String): String? =
        createSymmetricCrypto(transformation, key, iv).decryptStr(data)

    @Deprecated("Pinned upstream compatibility")
    override fun desBase64DecodeToString(data: String, key: String, transformation: String, iv: String): String? =
        createSymmetricCrypto(transformation, key, iv).decryptStr(data)

    @Deprecated("Pinned upstream compatibility")
    override fun desEncodeToString(data: String, key: String, transformation: String, iv: String): String? =
        String(createSymmetricCrypto(transformation, key, iv).encrypt(data), Charsets.UTF_8)

    @Deprecated("Pinned upstream compatibility")
    override fun desEncodeToBase64String(data: String, key: String, transformation: String, iv: String): String? =
        createSymmetricCrypto(transformation, key, iv).encryptBase64(data)

    @Deprecated("Pinned upstream compatibility")
    override fun tripleDESDecodeStr(data: String, key: String, mode: String, padding: String, iv: String): String? =
        createSymmetricCrypto("DESede/$mode/$padding", key, iv).decryptStr(data)

    @Deprecated("Pinned upstream compatibility")
    override fun tripleDESDecodeArgsBase64Str(data: String, key: String, mode: String, padding: String, iv: String): String? =
        createSymmetricCrypto(
            "DESede/$mode/$padding",
            decodeBase64(key, 0),
            utf8Encode(iv),
        ).decryptStr(data)

    @Deprecated("Pinned upstream compatibility")
    override fun tripleDESEncodeBase64Str(data: String, key: String, mode: String, padding: String, iv: String): String? =
        createSymmetricCrypto("DESede/$mode/$padding", key, iv).encryptBase64(data)

    @Deprecated("Pinned upstream compatibility")
    override fun tripleDESEncodeArgsBase64Str(data: String, key: String, mode: String, padding: String, iv: String): String? =
        createSymmetricCrypto(
            "DESede/$mode/$padding",
            decodeBase64(key, 0),
            utf8Encode(iv),
        ).encryptBase64(data)

    fun toURL(value: String): JsURL = JsURL(value)

    fun toURL(value: String, baseUrl: String?): JsURL = JsURL(value, baseUrl)

    /** Byte and crypto helpers exposed by the pinned JsExtensions Java bridge. */
    fun utf8Encode(value: String): ByteArray {
        return value.toByteArray(Charsets.UTF_8)
    }

    fun utf8Decode(value: ByteArray): String {
        return String(value, Charsets.UTF_8)
    }

    fun base64DecodeBytes(value: String): ByteArray = decodeBase64(value, 0)

    private fun decodeBase64(value: String, flags: Int): ByteArray {
        val normalized = value.filterNot { it == ' ' || it == '\t' || it == '\n' || it == '\r' }
        val decoder = if (flags and 8 != 0) Base64.getUrlDecoder() else Base64.getDecoder()
        return decoder.decode(normalized)
    }

    private fun encodeBase64(value: ByteArray, flags: Int): String {
        val base = if (flags and 8 != 0) Base64.getUrlEncoder() else Base64.getEncoder()
        val encoder = if (flags and 1 != 0) base.withoutPadding() else base
        val encoded = encoder.encodeToString(value)
        if (encoded.isEmpty() || flags and 2 != 0) return encoded
        val separator = if (flags and 4 != 0) "\r\n" else "\n"
        return encoded.chunked(76).joinToString(separator) + separator
    }

    fun copyByteRange(value: ByteArray, from: Int, to: Int): ByteArray {
        require(from >= 0 && to >= from && to <= value.size) { "Invalid byte range" }
        return value.copyOfRange(from, to)
    }

    /** AES-CBC only; arbitrary algorithms, providers and Java class access remain unavailable. */
    fun aesCrypt(data: ByteArray, key: ByteArray, iv: ByteArray, mode: Int): ByteArray {
        require(key.size == 16 || key.size == 24 || key.size == 32) { "AES key must be 128, 192 or 256 bits" }
        require(iv.size == 16) { "AES-CBC IV must be 16 bytes" }
        require(mode == Cipher.ENCRYPT_MODE || mode == Cipher.DECRYPT_MODE) { "Unsupported AES operation" }
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(mode, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(data)
    }

    fun urlEncode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    /** Pinned Legado behavior: form-encode the complete string, including URI delimiters. */
    fun encodeURI(value: String): String = encodeURI(value, Charsets.UTF_8.name())

    fun encodeURI(value: String, charset: String): String =
        runCatching { URLEncoder.encode(value, charset) }.getOrDefault("")

    /** JavaScript encodeURIComponent: retain only the component-safe punctuation. */
    fun encodeURIComponent(value: String): String =
        encodeJsUri(value, "-_.!~*'()")

    /** JavaScript decodeURIComponent; unlike form decoding, '+' remains a plus sign. */
    fun decodeURIComponent(value: String): String =
        URLDecoder.decode(value.replace("+", "%2B"), Charsets.UTF_8.name())

    /**
     * JavaScript decodeURI leaves percent-encoded reserved delimiters escaped,
     * so decoding a path/query cannot accidentally change its URI structure.
     */
    fun decodeURI(value: String): String {
        val reserved = ";/?:@&=+$,#"
        val pattern = Regex("(?:%[0-9A-Fa-f]{2})+")
        return pattern.replace(value) { match ->
            val bytes = match.value.chunked(3).map { it.substring(1).toInt(16).toByte() }
            buildString {
                val pending = ArrayList<Byte>()
                fun flush() {
                    if (pending.isNotEmpty()) {
                        append(String(pending.toByteArray(), Charsets.UTF_8))
                        pending.clear()
                    }
                }
                bytes.forEachIndexed { index, byte ->
                    val ascii = byte.toInt() and 0xff
                    if (ascii < 128 && ascii.toChar() in reserved) {
                        flush()
                        append(match.value.substring(index * 3, index * 3 + 3))
                    } else {
                        pending += byte
                    }
                }
                flush()
            }
        }
    }

    private fun encodeJsUri(value: String, additionallySafe: String): String {
        val safe = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789" + additionallySafe
        return buildString {
            value.toByteArray(Charsets.UTF_8).forEach { byte ->
                val unsigned = byte.toInt() and 0xff
                val char = unsigned.toChar()
                if (unsigned < 128 && char in safe) append(char)
                else {
                    append('%')
                    append("0123456789ABCDEF"[unsigned ushr 4])
                    append("0123456789ABCDEF"[unsigned and 0x0f])
                }
            }
        }
    }

    fun urlDecode(value: String): String = URLDecoder.decode(value, Charsets.UTF_8.name())

    /** Legado-compatible traditional-to-simplified conversion with upstream exclusions. */
    fun t2s(value: String): String = LegadoChineseConversion.traditionalToSimple(value)

    /** Legado-compatible simplified-to-traditional conversion. */
    fun s2t(value: String): String = QuickChineseUtils.s2t(value)

    private fun digest(algorithm: String, value: String): String =
        MessageDigest.getInstance(algorithm).digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }

    private fun requireValidKey(key: String) {
        require(key.isNotBlank() && key.length <= MAX_KEY_CHARS) {
            "Legado java storage key is blank or too long"
        }
    }

    companion object {
        init {
            RhinoWrapFactory.register(RhinoSafeSourceJavaExtensions::class.java, NativeBaseSource.factory)
        }

        private val LEGADO_URL_OPTION_PATTERN = Regex("\\s*,\\s*(?=\\{)")
        private val LEGADO_FILE_SUFFIX_PATTERN = Regex("[a-z\\d]+", RegexOption.IGNORE_CASE)
        const val DEFAULT_WEBVIEW_USER_AGENT = "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/120.0.0.0 Mobile Safari/537.36"
        private const val MAX_KEY_CHARS = 256
        private const val MAX_VALUE_CHARS = 16 * 1024
    }
}

/** Keeps the pinned Legado conversion exclusions across per-source helper instances. */
internal object LegadoChineseConversion {
    @Volatile private var initialized = false

    @Synchronized
    fun traditionalToSimple(value: String): String {
        if (!initialized) {
            QuickChineseUtils.loadExcludeDict(
                TransType.TRADITIONAL_TO_SIMPLE,
                listOf(
                    "槃", "划槳", "列根", "雪梨", "雪糕", "多士", "起司", "芝士", "沙芬", "母音",
                    "华乐", "民乐", "晶元", "晶片", "映像", "明覆", "明瞭", "新力", "新喻",
                    "零錢", "零钱", "離線", "碟片", "模組", "桌球", "案頭", "機車", "電漿",
                    "鳳梨", "魔戒", "載入", "菲林", "整合", "變數", "解碼", "散钱", "插水",
                    "房屋", "房价", "快取", "德士", "建立", "常式", "席丹", "布殊", "布希",
                    "巴哈", "巨集", "夜学", "向量", "半形", "加彭", "列印", "函式", "全形",
                    "光碟", "介面", "乳酪", "沈船", "永珍", "演化", "牛油", "相容", "磁碟",
                    "菲林", "規則", "酵素", "雷根", "饭盒", "路易斯", "非同步", "出租车", "周杰倫",
                    "马铃薯", "馬鈴薯", "機械人", "電單車", "電扶梯", "音效卡", "飆車族", "點陣圖",
                    "個入球", "顆進球", "沃尓沃", "晶片集", "斯瓦巴", "斜角巷", "战列舰", "快速面",
                    "希特拉", "太空梭", "吐瓦魯", "吉布堤", "吉布地", "史太林", "南冰洋", "区域网",
                    "波札那", "解析度", "酷洛米", "金夏沙", "魔獸紀元", "高空彈跳", "铁达尼号",
                    "太空战士", "埃及妖后", "吉里巴斯", "附加元件", "魔鬼終結者", "純文字檔案",
                    "奇幻魔法Melody", "列支敦斯登",
                ),
            )
            initialized = true
        }
        return QuickChineseUtils.t2s(value)
    }
}


/** Maps AnalyzeUrl.executeStrRequest(isTest=true) transport failures to its legacy callTime codes. */
private fun Throwable.toPinnedAnalyzeUrlTestErrorCode(): Int {
    val networkCause = generateSequence(this) { it.cause }.firstOrNull {
        it is java.net.SocketTimeoutException ||
            it is java.net.UnknownHostException ||
            it is java.net.ConnectException ||
            it is java.net.SocketException ||
            it is javax.net.ssl.SSLException ||
            it is java.io.InterruptedIOException
    } ?: this
    return when (networkCause) {
        is java.net.SocketTimeoutException -> -2
        is java.net.UnknownHostException -> -3
        is java.net.ConnectException -> -4
        is java.net.SocketException -> -5
        is javax.net.ssl.SSLException -> -6
        is java.io.InterruptedIOException ->
            if (networkCause.message?.contains("timeout") == true) -1 else -7
        else -> -7
    }
}
