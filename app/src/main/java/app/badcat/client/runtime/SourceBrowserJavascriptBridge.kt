package app.badcat.client.runtime

import android.webkit.JavascriptInterface
import com.google.gson.Gson
import java.net.URL
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlin.coroutines.CoroutineContext

/**
 * Narrow, source-bound capability passed to one browser dialog.
 * Android UI objects and the Rhino scope never cross this interface.
 */
interface SourceBrowserDialogBridge {
    suspend fun dispatch(functionName: String, params: List<String?>): String
    fun toast(message: String?)
    fun longToast(message: String?)
    fun log(message: String?): String
    fun ajax(url: String, callTimeout: Int): String?
    fun connect(url: String, header: String?, callTimeout: Int?): String
    fun get(url: String, header: String, timeout: Int?): String
    fun post(url: String, body: String, header: String, timeout: Int?): String
    fun head(url: String, header: String, timeout: Int?): String
    fun put(key: String, value: String): String
    fun get(urlOrKey: String): String
    fun getStringList(rule: String?, content: String?, isUrl: Boolean): List<String>?
    fun getString(rule: String?, content: String?, isUrl: Boolean): String
    fun getString(rule: String?, unescape: Boolean): String
    fun setRedirectUrl(url: String): URL?
    fun setContent(content: Any?, baseUrl: String?): RhinoSourceAnalyzeRuleFacade
    fun setBaseUrl(baseUrl: String?): RhinoSourceAnalyzeRuleFacade
    fun cacheContent(chapter: Any?, content: String): Boolean
    fun importScript(path: String): String
    fun cacheFile(url: String): String
    fun cacheFile(url: String, saveTime: Int): String
    fun downloadFile(url: String): String
    fun downloadFile(content: String, url: String): String
    fun base64Decode(value: String?): String
    fun base64Decode(value: String?, charset: String): String
    fun base64Decode(value: String, flags: Int): String
    fun base64Encode(value: String): String?
    fun base64Encode(value: String, flags: Int): String?
    fun hexDecodeToString(value: String): String?
    fun hexEncodeToString(value: String): String?
    fun timeFormatUTC(time: Long, format: String, sh: Int): String?
    fun timeFormat(time: Long): String
    fun encodeURI(value: String): String
    fun encodeURI(value: String, charset: String): String
    fun htmlFormat(value: String): String
    fun htmlFormat(value: String, redirectUrl: String): String
    fun t2s(value: String): String
    fun s2t(value: String): String
    fun getWebViewUA(): String
    fun readTxtFile(path: String): String
    fun readTxtFile(path: String, charsetName: String): String
    fun deleteFile(path: String): Boolean
    fun unzipFile(path: String): String
    fun un7zFile(path: String): String
    fun unrarFile(path: String): String
    fun unArchiveFile(path: String): String
    fun getTxtInFolder(path: String): String
    fun getZipStringContent(url: String, path: String): String
    fun getZipStringContent(url: String, path: String, charsetName: String): String
    fun getRarStringContent(url: String, path: String): String
    fun getRarStringContent(url: String, path: String, charsetName: String): String
    fun get7zStringContent(url: String, path: String): String
    fun get7zStringContent(url: String, path: String, charsetName: String): String
    fun toNumChapter(value: String?): String?
    fun androidId(): String
    fun randomUUID(): String
    fun openVideoPlayer(url: String, title: String)
    fun openVideoPlayer(url: String, title: String, isFloat: Boolean)
    fun getReadBookConfig(): String
    fun getThemeMode(): String
    fun getThemeConfig(): String
    fun sourceDescriptorJson(): String
    fun sourceTag(): String
    fun sourceKey(): String
    fun getCookie(tag: String): String
    fun getCookie(tag: String, key: String?): String
    fun openUrl(url: String, mimeType: String?)
    fun searchBook(key: String, searchScope: String?)
    fun addBook(bookUrl: String)
    fun showPhoto(src: String)
    fun open(name: String, url: String?, title: String?, origin: String?)
    fun login()
    fun loginHeader(): String?
    fun putLoginHeader(value: String)
    fun loginInfo(): String?
    fun putLoginInfo(value: String): Boolean
    fun removeLoginInfo()
    fun putVariable(value: String?)
    fun sourceVariable(): String
    fun sourcePut(key: String, value: String): String
    fun sourceGet(key: String): String
    fun cacheGetFromMemory(key: String): String?
    fun cachePutMemory(key: String, value: String)
    fun cacheDeleteMemory(key: String)
    fun cacheGet(key: String): String?
    fun cacheGet(key: String, onlyDisk: Boolean): String?
    fun cachePut(key: String, value: String, saveTime: Int)
    fun cacheDelete(key: String)
    fun cacheGetFile(key: String): String?
    fun cachePutFile(key: String, value: String, saveTime: Int)
}

/**
 * Concrete adapter over the same source-scoped Rhino helpers used by rules.
 * Unsupported upstream operations fail explicitly; no empty success is fabricated.
 */
class RhinoSourceBrowserDialogBridge(
    private val java: RhinoSafeSourceJavaExtensions,
    private val source: RhinoSourceLoginExtensions,
    private val cache: RhinoSourceCacheExtensions,
    private val uiHost: SourceBrowserDialogHostPort? = null,
    private val sourceId: String = "",
    private val sourceKey: String = "",
    private val bookType: Int = 0,
    /** Internal-only execution hook for the pinned request dispatcher; never exposed by the JS proxy. */
    private val runScript: suspend (String, CoroutineContext) -> Any? = { _, _ ->
        throw UnsupportedOperationException("WebView run is not connected to the active source Rhino scope")
    },
) : SourceBrowserDialogBridge {
    private fun requireUiHost(): SourceBrowserDialogHostPort =
        uiHost ?: throw UnsupportedOperationException("Inherited WebView UI APIs have no connected Badcat host")
    private fun parseWebViewHeaders(header: String?): Map<String, String> =
        header?.let { raw -> runCatching { java.parseJsRequestHeaders(raw) }.getOrDefault(emptyMap()) }
            ?: emptyMap()
    override suspend fun dispatch(functionName: String, params: List<String?>): String {
        fun p(index: Int): String? = params.getOrNull(index)
        fun required(index: Int, message: String): String =
            p(index) ?: throw IllegalArgumentException(message)
        fun headers(index: Int, required: Boolean = false): Map<String, String> {
            val raw = p(index) ?: if (required) {
                throw IllegalArgumentException("error header null")
            } else return emptyMap()
            // Pinned WebJsExtensions parses a JSON object with Gson and falls back to
            // an empty map when decoding fails. Keep the same fallback while retaining
            // this host's header-count and size limits.
            return parseWebViewHeaders(raw)
        }
        return when (functionName) {
            // Exposed only through the window.run wrapper; the page-facing java proxy
            // continues to hide the raw request() dispatcher.
            "run" -> runScript(required(0, "error null"), currentCoroutineContext()).toString()
            "ajaxAwait" -> {
                val timeout = p(1)?.toLongOrNull()
                java.ajax(required(0, "error url null"), timeout).toString()
            }
            "connectAwait" -> java.connect(
                required(0, "error url null"),
                headers(1),
                p(2)?.toIntOrNull()?.toLong(),
            ).toString()
            "getAwait" -> java.get(
                required(0, "error url null"),
                headers(1, required = true),
                p(2)?.toIntOrNull(),
            ).body().orEmpty()
            "headAwait" -> Gson().toJson(
                mapOf(
                    "namesAndValues" to java.head(
                        required(0, "error url null"),
                        headers(1, required = true),
                        p(2)?.toIntOrNull(),
                    ).headersNamesAndValues(),
                ),
            )
            "postAwait" -> java.post(
                required(0, "error url null"),
                required(1, "error body null"),
                headers(2, required = true),
                p(3)?.toIntOrNull(),
            ).body().orEmpty()
            "webViewAwait" -> java.webView(p(0), p(1), p(2), p(3).toBoolean()).toString()
            "webViewGetSourceAwait" -> java.webViewGetSource(
                p(0), p(1), p(2), required(3, "error sourceRegex null"),
                p(4).toBoolean(), p(5)?.toLongOrNull() ?: 0L,
            ).toString()
            "decryptStrAwait" -> java.createSymmetricCrypto(
                required(0, "error transformation null"), required(1, "error key null"), p(2),
            ).decryptStr(required(3, "error data null"))
            "encryptBase64Await" -> java.createSymmetricCrypto(
                required(0, "error transformation null"), required(1, "error key null"), p(2),
            ).encryptBase64(required(3, "error data null"))
            "encryptHexAwait" -> java.createSymmetricCrypto(
                required(0, "error transformation null"), required(1, "error key null"), p(2),
            ).encryptHex(required(3, "error data null"))
            "createSignHexAwait" -> java.createSign(required(0, "error algorithm null"))
                .setPublicKey(required(1, "error publicKey null"))
                .setPrivateKey(required(2, "error privateKey null"))
                .signHex(required(3, "error data null"))
            "downloadFileAwait" -> java.downloadFile(required(0, "error url null"))
            "readTxtFileAwait" -> java.readTxtFile(required(0, "error path null"))
            "importScriptAwait" -> java.importScript(required(0, "error path null"))
            "getStringAwait" -> java.getString(p(0).orEmpty(), p(1), false)
            else -> throw UnsupportedOperationException("error funName")
        }
    }

    override fun toast(message: String?) = java.toast(message)
    override fun longToast(message: String?) = java.longToast(message)
    override fun log(message: String?): String = java.log(message)
    override fun ajax(url: String, callTimeout: Int): String? =
        java.ajax(url, callTimeout.toLong())
    override fun connect(url: String, header: String?, callTimeout: Int?): String =
        java.connect(url, parseWebViewHeaders(header), callTimeout?.toLong()).toString()
    override fun get(url: String, header: String, timeout: Int?): String =
        java.get(url, parseWebViewHeaders(header), timeout).body().orEmpty()
    override fun post(url: String, body: String, header: String, timeout: Int?): String =
        java.post(url, body, parseWebViewHeaders(header), timeout).body().orEmpty()
    override fun head(url: String, header: String, timeout: Int?): String =
        Gson().toJson(
            mapOf("namesAndValues" to java.head(url, parseWebViewHeaders(header), timeout).headersNamesAndValues()),
        )
    override fun put(key: String, value: String): String = java.put(key, value)
    override fun get(urlOrKey: String): String = java.get(urlOrKey)

    override fun getStringList(rule: String?, content: String?, isUrl: Boolean): List<String>? =
        if (rule.isNullOrEmpty()) null else java.getStringList(rule, content, isUrl).toList()
    override fun getString(rule: String?, content: String?, isUrl: Boolean): String =
        java.getString(rule.orEmpty(), content, isUrl)
    override fun getString(rule: String?, unescape: Boolean): String =
        java.getString(rule.orEmpty(), unescape)
    override fun setRedirectUrl(url: String): URL? = java.setRedirectUrl(url)
    override fun setContent(content: Any?, baseUrl: String?): RhinoSourceAnalyzeRuleFacade =
        java.setContent(content, baseUrl)
    override fun setBaseUrl(baseUrl: String?): RhinoSourceAnalyzeRuleFacade =
        java.setBaseUrl(baseUrl)
    override fun cacheContent(chapter: Any?, content: String): Boolean = java.cacheContent(chapter, content)
    override fun importScript(path: String): String = java.importScript(path)
    override fun cacheFile(url: String): String = java.cacheFile(url)
    override fun cacheFile(url: String, saveTime: Int): String = java.cacheFile(url, saveTime)
    override fun downloadFile(url: String): String = java.downloadFile(url)
    override fun downloadFile(content: String, url: String): String = java.downloadFile(content, url)
    override fun base64Decode(value: String?): String = java.base64Decode(value.orEmpty())
    override fun base64Decode(value: String?, charset: String): String = java.base64Decode(value.orEmpty(), charset)
    override fun base64Decode(value: String, flags: Int): String = java.base64Decode(value, flags)
    override fun base64Encode(value: String): String? = java.base64Encode(value)
    override fun base64Encode(value: String, flags: Int): String? = java.base64Encode(value, flags)
    override fun hexDecodeToString(value: String): String? = java.hexDecodeToString(value)
    override fun hexEncodeToString(value: String): String? = java.hexEncodeToString(value)
    override fun timeFormatUTC(time: Long, format: String, sh: Int): String? = java.timeFormatUTC(time, format, sh)
    override fun timeFormat(time: Long): String = java.timeFormat(time)
    override fun encodeURI(value: String): String = java.encodeURI(value)
    override fun encodeURI(value: String, charset: String): String = java.encodeURI(value, charset)
    override fun htmlFormat(value: String): String = java.htmlFormat(value)
    override fun htmlFormat(value: String, redirectUrl: String): String = java.htmlFormat(value, redirectUrl)
    override fun t2s(value: String): String = java.t2s(value)
    override fun s2t(value: String): String = java.s2t(value)
    override fun getWebViewUA(): String = java.getWebViewUA()
    override fun readTxtFile(path: String): String = java.readTxtFile(path)
    override fun readTxtFile(path: String, charsetName: String): String = java.readTxtFile(path, charsetName)
    override fun deleteFile(path: String): Boolean = java.deleteFile(path)
    override fun unzipFile(path: String): String = java.unzipFile(path)
    override fun un7zFile(path: String): String = java.un7zFile(path)
    override fun unrarFile(path: String): String = java.unrarFile(path)
    override fun unArchiveFile(path: String): String = java.unArchiveFile(path)
    override fun getTxtInFolder(path: String): String = java.getTxtInFolder(path)
    override fun getZipStringContent(url: String, path: String): String = java.getZipStringContent(url, path)
    override fun getZipStringContent(url: String, path: String, charsetName: String): String = java.getZipStringContent(url, path, charsetName)
    override fun getRarStringContent(url: String, path: String): String = java.getRarStringContent(url, path)
    override fun getRarStringContent(url: String, path: String, charsetName: String): String = java.getRarStringContent(url, path, charsetName)
    override fun get7zStringContent(url: String, path: String): String = java.get7zStringContent(url, path)
    override fun get7zStringContent(url: String, path: String, charsetName: String): String = java.get7zStringContent(url, path, charsetName)
    override fun toNumChapter(value: String?): String? = java.toNumChapter(value)
    override fun androidId(): String = java.androidId()
    override fun randomUUID(): String = java.randomUUID()
    override fun openVideoPlayer(url: String, title: String) {
        kotlinx.coroutines.runBlocking { requireUiHost().openVideoPlayer(sourceKey, url, title, null) }
    }
    override fun openVideoPlayer(url: String, title: String, isFloat: Boolean) {
        kotlinx.coroutines.runBlocking { requireUiHost().openVideoPlayer(sourceKey, url, title, isFloat) }
    }
    override fun getReadBookConfig(): String =
        kotlinx.coroutines.runBlocking { requireUiHost().getReadBookConfig() }
    override fun getThemeMode(): String =
        kotlinx.coroutines.runBlocking { requireUiHost().getThemeMode() }
    override fun getThemeConfig(): String =
        kotlinx.coroutines.runBlocking { requireUiHost().getThemeConfig() }
    override fun sourceDescriptorJson(): String = Gson().toJson(java.getSource())
    override fun sourceTag(): String = java.getTag()
    override fun sourceKey(): String = source.getKey()
    override fun getCookie(tag: String): String = java.getCookie(tag)
    override fun getCookie(tag: String, key: String?): String = java.getCookie(tag, key)
    override fun openUrl(url: String, mimeType: String?) = java.openUrl(url, mimeType)
    override fun searchBook(key: String, searchScope: String?) {
        kotlinx.coroutines.runBlocking { requireUiHost().searchBook(sourceId, bookType, key, searchScope) }
    }
    override fun addBook(bookUrl: String) {
        kotlinx.coroutines.runBlocking { requireUiHost().addBook(sourceId, bookUrl) }
    }
    override fun showPhoto(src: String) {
        kotlinx.coroutines.runBlocking { requireUiHost().showPhoto(sourceId, sourceKey, src) }
    }
    override fun open(name: String, url: String?, title: String?, origin: String?) {
        kotlinx.coroutines.runBlocking {
            requireUiHost().open(sourceId, sourceKey, bookType, name, url, title, origin)
        }
    }
    override fun login() = source.login()
    override fun loginHeader(): String? = source.getLoginHeaderOrNull()
    override fun putLoginHeader(value: String) { source.putLoginHeader(value) }
    override fun loginInfo(): String? = source.getLoginInfoOrNull()
    override fun putLoginInfo(value: String): Boolean = source.putLoginInfoFromWebView(value)
    override fun removeLoginInfo() = source.removeLoginInfo()
    override fun putVariable(value: String?) = source.putVariable(value)
    override fun sourceVariable(): String = source.getVariable()
    override fun sourcePut(key: String, value: String): String = source.put(key, value)
    override fun sourceGet(key: String): String = source.get(key)
    override fun cacheGetFromMemory(key: String): String? = cache.getFromMemory(key)?.toString()
    override fun cachePutMemory(key: String, value: String) {
        cache.putMemory(key, value)
    }
    override fun cacheDeleteMemory(key: String) = cache.deleteMemory(key)
    override fun cacheGet(key: String): String? = cache.getFromMemory(key)?.toString() ?: cache.get(key)
    override fun cacheGet(key: String, onlyDisk: Boolean): String? =
        if (onlyDisk) cache.get(key) else cache.getFromMemory(key)?.toString() ?: cache.get(key)
    override fun cachePut(key: String, value: String, saveTime: Int) {
        cache.put(key, value, saveTime)
    }
    override fun cacheDelete(key: String) = cache.delete(key)
    override fun cacheGetFile(key: String): String? = cache.getFile(key)
    override fun cachePutFile(key: String, value: String, saveTime: Int) {
        cache.putFile(key, value, saveTime)
    }
}

/** Unique names are generated per dialog, never shared across WebViews. */
internal fun requireSourceBridgeCapability(expected: String, provided: String, active: Boolean) {
    val matches = java.security.MessageDigest.isEqual(
        expected.toByteArray(Charsets.UTF_8),
        provided.toByteArray(Charsets.UTF_8),
    )
    check(active && matches) { "WebView bridge is closed or capability is invalid" }
}

data class SourceBrowserBridgeNames(
    val java: String,
    val source: String,
    val cache: String,
    val basic: String,
    val result: String,
    val capability: String,
) {
    companion object {
        fun create(): SourceBrowserBridgeNames {
            val token = java.util.UUID.randomUUID().toString().replace("-", "")
            fun name(offset: Int) = "b" + token.substring(offset, offset + 6)
            return SourceBrowserBridgeNames(
                name(0), name(6), name(12), name(18), name(24),
                java.util.UUID.randomUUID().toString().replace("-", ""),
            )
        }
    }


    /** Upstream basicJs equivalent, injected on every navigation including POST/data documents. */
    fun basicScript(): String = """
        (function() {
          const nativeBasic = window["$basic"];
          if (!nativeBasic) return;
          delete window["$basic"];
          if (window.screen && window.screen.orientation) {
            window.screen.orientation.lock = orientation => new Promise(resolve => {
              nativeBasic.lockOrientation("$capability", String(orientation)); resolve();
            });
            window.screen.orientation.unlock = () => new Promise(resolve => {
              nativeBasic.lockOrientation("$capability", 'unlock'); resolve();
            });
          }
          window.close = () => nativeBasic.onCloseRequested("$capability");
        })();
    """.trimIndent()

    fun injectionScript(): String = """
        (() => {
          const names = { java: "$java", source: "$source", cache: "$cache", basic: "$basic", result: "$result", capability: "$capability" };
          const capability = names.capability;
          const withCapability = target => new Proxy(target, {
            get(target, property) {
              const value = target[property];
              return typeof value === 'function'
                ? (...args) => target[property](capability, ...args)
                : value;
            }
          });
          const nativeJava = window[names.java], nativeSource = window[names.source], nativeCache = window[names.cache];
          delete window[names.java]; delete window[names.source]; delete window[names.cache]; delete window[names.basic];
          const safeCache = withCapability(nativeCache);
          const callbacks = Object.create(null);
          const requestId = n => 'req_' + n + '_' + Date.now() + '_' + Math.random().toString(36).slice(-8);
          const params = a => a.map(p => p != null && typeof p.toString === 'function' ? p.toString() : null);
          function invoke(name, args) {
            return new Promise((resolve, reject) => {
              const id = requestId(name);
              callbacks[id] = { resolve, reject };
              nativeJava.request(capability, name, params(args), id);
            });
          }
          window[names.result] = function(id, success) {
            const callback = callbacks[id];
            if (!callback) return;
            const value = safeCache.getFromMemory(id);
            safeCache.deleteMemory(id);
            (success ? callback.resolve : callback.reject)(value);
            delete callbacks[id];
          };
          const decodeStringList = value => {
            if (typeof value !== 'string') return value;
            try {
              const parsed = JSON.parse(value);
              return parsed === null || Array.isArray(parsed) ? parsed : value;
            } catch (_) { return value; }
          };
          const decodeIndexArray = (target, value, wrap) => {
            if (typeof value !== 'string') return value;
            try {
              const indices = JSON.parse(value);
              if (!Array.isArray(indices) || !indices.every(Number.isInteger)) return value;
              return indices.map(index => wrap(target.get(index)));
            } catch (_) { return value; }
          };
          const wrapElement = element => {
            if (element == null) return element;
            return new Proxy(element, {
              get(target, property) {
                if (property === 'toArray') {
                  return () => decodeIndexArray(target, target.toArray(), wrapElement);
                }
                if (property === 'parents' || property === 'siblings' || property === 'children') {
                  return (...args) => wrapElementList(target[property](...args));
                }
                if (['select', 'selectFirst', 'first', 'last', 'parent', 'next', 'prev', 'get'].includes(property)) {
                  return (...args) => wrapElement(target[property](...args));
                }
                const value = target[property];
                return typeof value === 'function' ? value.bind(target) : value;
              }
            });
          };
          const wrapElementList = elements => {
            if (elements == null) return elements;
            return new Proxy(elements, {
              get(target, property) {
                if (property === 'toArray') {
                  return () => decodeIndexArray(target, target.toArray(), wrapElement);
                }
                if (property === Symbol.iterator) {
                  return function* () {
                    const values = decodeIndexArray(target, target.toArray(), wrapElement);
                    if (Array.isArray(values)) yield* values;
                  };
                }
                if (['get', 'first', 'last'].includes(property)) {
                  return (...args) => wrapElement(target[property](...args));
                }
                const value = target[property];
                return typeof value === 'function' ? value.bind(target) : value;
              }
            });
          };
          const wrapAnalyzeRule = facade => {
            let proxy;
            proxy = new Proxy(facade, {
              get(target, property) {
                if (property === 'getStringList') {
                  return (...args) => decodeStringList(target.getStringList(...args));
                }
                if (property === 'getElement') {
                  return (...args) => wrapElement(target.getElement(...args));
                }
                if (property === 'getElements') {
                  return (...args) => wrapElementList(target.getElements(...args));
                }
                if (property === 'setContent' || property === 'setBaseUrl') {
                  return (...args) => { target[property](...args); return proxy; };
                }
                const value = target[property];
                return typeof value === 'function' ? value.bind(target) : value;
              }
            });
            return proxy;
          };
          const javaApi = new Proxy(nativeJava, {
            get(target, property) {
              // The native request method is private to injected Promise dispatch.
              // Do not let page code invoke arbitrary operation names directly.
              if (property === 'request') return undefined;
              if (property === 'setContent' || property === 'setBaseUrl') {
                return (...args) => wrapAnalyzeRule(target[property](capability, ...args));
              }
              if (property === 'getStringList') {
                return (...args) => decodeStringList(target.getStringList(capability, ...args));
              }
              const value = target[property];
              return typeof value === 'function' ? (...args) => target[property](capability, ...args) : value;
            }
          });
          window.java = javaApi;
          window.source = withCapability(nativeSource);
          window.cache = safeCache;
          window.run = code => invoke('run', [String(code)]);
          window.ajaxAwait = (...args) => invoke('ajaxAwait', args);
          window.connectAwait = (...args) => invoke('connectAwait', args);
          window.getAwait = (...args) => invoke('getAwait', args);
          window.headAwait = (...args) => invoke('headAwait', args);
          window.postAwait = (...args) => invoke('postAwait', args);
          window.webViewAwait = (...args) => invoke('webViewAwait', args);
          window.webViewGetSourceAwait = (...args) => invoke('webViewGetSourceAwait', args);
          window.decryptStrAwait = (...args) => invoke('decryptStrAwait', args);
          window.encryptBase64Await = (...args) => invoke('encryptBase64Await', args);
          window.encryptHexAwait = (...args) => invoke('encryptHexAwait', args);
          window.createSignHexAwait = (...args) => invoke('createSignHexAwait', args);
          window.downloadFileAwait = url => invoke('downloadFileAwait', [String(url)]);
          window.readTxtFileAwait = path => invoke('readTxtFileAwait', [String(path)]);
          window.importScriptAwait = path => invoke('importScriptAwait', [String(path)]);
          window.getStringAwait = (...args) => invoke('getStringAwait', args);
        })();
    """.trimIndent()
}

/** Android WebView adapters expose only the explicitly declared methods above. */
internal class SourceBrowserConfigForwarder(
    private val configUpdater: (String) -> Unit,
) {
    private var lastForwardedConfig: String? = null

    @Synchronized
    fun forward(config: String, active: Boolean) {
        if (!active || config.length > 64 * 1024 || config == lastForwardedConfig) return
        lastForwardedConfig = config
        runCatching { configUpdater(config) }
    }
}

class SourceBrowserJavaJavascriptInterface(
    private val bridge: SourceBrowserDialogBridge,
    private val cache: SourceBrowserCacheJavascriptInterface,
    private val webView: android.webkit.WebView,
    private val names: SourceBrowserBridgeNames,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val mainHandler: android.os.Handler,
    private val active: java.util.concurrent.atomic.AtomicBoolean,
    private val configUpdater: (String) -> Unit,
) {
    private val configForwarder = SourceBrowserConfigForwarder(configUpdater)

    @JavascriptInterface fun upConfig(token: String, config: String) {
        ensureActive(token)
        // Upstream forwards each distinct configuration only once per dialog.
        configForwarder.forward(config, active.get())
    }
    private fun ensureOpen() {
        check(active.get()) { "WebView bridge is closed" }
    }
    private fun ensureActive(token: String) {
        requireSourceBridgeCapability(names.capability, token, active.get())
    }

    @JavascriptInterface fun toast(token: String, message: String?) { ensureActive(token); bridge.toast(message) }
    @JavascriptInterface fun longToast(token: String, message: String?) { ensureActive(token); bridge.longToast(message) }
    @JavascriptInterface fun log(token: String, message: String?): String { ensureActive(token); return bridge.log(message) }
    @JavascriptInterface @JvmOverloads
    fun ajax(token: String, url: String, callTimeout: Int = 9000): String? {
        ensureActive(token)
        return bridge.ajax(url, callTimeout)
    }
    @JavascriptInterface @JvmOverloads
    fun connect(token: String, url: String, header: String? = null, callTimeout: Int? = 9000): String {
        ensureActive(token)
        return bridge.connect(url, header, callTimeout)
    }
    @JavascriptInterface @JvmOverloads
    fun get(token: String, url: String, header: String, timeout: Int? = 9000): String {
        ensureActive(token)
        return bridge.get(url, header, timeout)
    }
    @JavascriptInterface @JvmOverloads
    fun post(token: String, url: String, body: String, header: String, timeout: Int? = 9000): String {
        ensureActive(token)
        return bridge.post(url, body, header, timeout)
    }
    @JavascriptInterface @JvmOverloads
    fun head(token: String, url: String, header: String, timeout: Int? = 9000): String {
        ensureActive(token)
        return bridge.head(url, header, timeout)
    }
    @JavascriptInterface fun put(token: String, key: String, value: String): String { ensureActive(token); return bridge.put(key, value) }
    @JavascriptInterface fun get(token: String, urlOrKey: String): String { ensureActive(token); return bridge.get(urlOrKey) }
    // Pinned WebJsExtensions explicitly exposes this three-argument overload.
    @JavascriptInterface
    fun getStringList(token: String, rule: String?, content: String? = null, isUrl: Boolean = false): String {
        ensureActive(token)
        return Gson().toJson(bridge.getStringList(rule, content, isUrl))
    }
    // Pinned WebJsExtensions explicitly exposes this three-argument overload.
    @JavascriptInterface
    fun getString(token: String, rule: String?, content: String? = null, isUrl: Boolean = false): String {
        ensureActive(token)
        return bridge.getString(rule, content, isUrl)
    }
    @JavascriptInterface
    fun getString(token: String, rule: String?, unescape: Boolean): String {
        ensureActive(token)
        return bridge.getString(rule, unescape)
    }
    @JavascriptInterface @JvmOverloads
    fun setContent(token: String, content: Any?, baseUrl: String? = null): RhinoSourceAnalyzeRuleFacade {
        ensureActive(token)
        return bridge.setContent(content, baseUrl).guardedBy(::ensureOpen)
    }
    @JavascriptInterface fun setBaseUrl(token: String, baseUrl: String?): RhinoSourceAnalyzeRuleFacade {
        ensureActive(token)
        return bridge.setBaseUrl(baseUrl).guardedBy(::ensureActive)
    }
    @JavascriptInterface fun setRedirectUrl(token: String, url: String): URL? {
        ensureActive(token)
        return bridge.setRedirectUrl(url)
    }
    @JavascriptInterface fun getCookie(token: String, tag: String): String { ensureActive(token); return bridge.getCookie(tag) }
    @JavascriptInterface fun getCookie(token: String, tag: String, key: String?): String { ensureActive(token); return bridge.getCookie(tag, key) }
    @JavascriptInterface fun openUrl(token: String, url: String) { ensureActive(token); bridge.openUrl(url, null) }
    @JavascriptInterface fun openUrl(token: String, url: String, mimeType: String?) { ensureActive(token); bridge.openUrl(url, mimeType) }
    @JavascriptInterface @JvmOverloads
    fun searchBook(token: String, key: String, searchScope: String? = null) { ensureActive(token); bridge.searchBook(key, searchScope) }
    @JavascriptInterface fun addBook(token: String, bookUrl: String) { ensureActive(token); bridge.addBook(bookUrl) }
    @JavascriptInterface fun showPhoto(token: String, src: String) { ensureActive(token); bridge.showPhoto(src) }
    @JavascriptInterface @JvmOverloads
    fun open(token: String, name: String, url: String? = null, title: String? = null, origin: String? = null) {
        ensureActive(token)
        bridge.open(name, url, title, origin)
    }
    @JavascriptInterface fun cacheContent(token: String, chapter: Any?, content: String): Boolean { ensureActive(token); return bridge.cacheContent(chapter, content) }
    @JavascriptInterface fun importScript(token: String, path: String): String { ensureActive(token); return bridge.importScript(path) }
    @JavascriptInterface fun cacheFile(token: String, url: String): String { ensureActive(token); return bridge.cacheFile(url) }
    @JavascriptInterface fun cacheFile(token: String, url: String, saveTime: Int): String { ensureActive(token); return bridge.cacheFile(url, saveTime) }
    @JavascriptInterface fun downloadFile(token: String, url: String): String { ensureActive(token); return bridge.downloadFile(url) }
    @JavascriptInterface fun downloadFile(token: String, content: String, url: String): String { ensureActive(token); return bridge.downloadFile(content, url) }
    @JavascriptInterface fun base64Decode(token: String, value: String?): String { ensureActive(token); return bridge.base64Decode(value) }
    @JavascriptInterface fun base64Decode(token: String, value: String?, charset: String): String { ensureActive(token); return bridge.base64Decode(value, charset) }
    @JavascriptInterface fun base64Decode(token: String, value: String, flags: Int): String { ensureActive(token); return bridge.base64Decode(value, flags) }
    @JavascriptInterface fun base64Encode(token: String, value: String): String? { ensureActive(token); return bridge.base64Encode(value) }
    @JavascriptInterface fun base64Encode(token: String, value: String, flags: Int): String? { ensureActive(token); return bridge.base64Encode(value, flags) }
    @JavascriptInterface fun hexDecodeToString(token: String, value: String): String? { ensureActive(token); return bridge.hexDecodeToString(value) }
    @JavascriptInterface fun hexEncodeToString(token: String, value: String): String? { ensureActive(token); return bridge.hexEncodeToString(value) }
    @JavascriptInterface fun timeFormatUTC(token: String, time: Long, format: String, sh: Int): String? { ensureActive(token); return bridge.timeFormatUTC(time, format, sh) }
    @JavascriptInterface fun timeFormat(token: String, time: Long): String { ensureActive(token); return bridge.timeFormat(time) }
    @JavascriptInterface fun encodeURI(token: String, value: String): String { ensureActive(token); return bridge.encodeURI(value) }
    @JavascriptInterface fun encodeURI(token: String, value: String, charset: String): String { ensureActive(token); return bridge.encodeURI(value, charset) }
    @JavascriptInterface fun htmlFormat(token: String, value: String): String { ensureActive(token); return bridge.htmlFormat(value) }
    @JavascriptInterface fun htmlFormat(token: String, value: String, redirectUrl: String): String { ensureActive(token); return bridge.htmlFormat(value, redirectUrl) }
    @JavascriptInterface fun t2s(token: String, value: String): String { ensureActive(token); return bridge.t2s(value) }
    @JavascriptInterface fun s2t(token: String, value: String): String { ensureActive(token); return bridge.s2t(value) }
    @JavascriptInterface fun getWebViewUA(token: String): String { ensureActive(token); return bridge.getWebViewUA() }
    @JavascriptInterface fun readTxtFile(token: String, path: String): String { ensureActive(token); return bridge.readTxtFile(path) }
    @JavascriptInterface fun readTxtFile(token: String, path: String, charsetName: String): String { ensureActive(token); return bridge.readTxtFile(path, charsetName) }
    @JavascriptInterface fun deleteFile(token: String, path: String): Boolean { ensureActive(token); return bridge.deleteFile(path) }
    @JavascriptInterface fun unzipFile(token: String, path: String): String { ensureActive(token); return bridge.unzipFile(path) }
    @JavascriptInterface fun un7zFile(token: String, path: String): String { ensureActive(token); return bridge.un7zFile(path) }
    @JavascriptInterface fun unrarFile(token: String, path: String): String { ensureActive(token); return bridge.unrarFile(path) }
    @JavascriptInterface fun unArchiveFile(token: String, path: String): String { ensureActive(token); return bridge.unArchiveFile(path) }
    @JavascriptInterface fun getTxtInFolder(token: String, path: String): String { ensureActive(token); return bridge.getTxtInFolder(path) }
    @JavascriptInterface fun getZipStringContent(token: String, url: String, path: String): String { ensureActive(token); return bridge.getZipStringContent(url, path) }
    @JavascriptInterface fun getZipStringContent(token: String, url: String, path: String, charsetName: String): String { ensureActive(token); return bridge.getZipStringContent(url, path, charsetName) }
    @JavascriptInterface fun getRarStringContent(token: String, url: String, path: String): String { ensureActive(token); return bridge.getRarStringContent(url, path) }
    @JavascriptInterface fun getRarStringContent(token: String, url: String, path: String, charsetName: String): String { ensureActive(token); return bridge.getRarStringContent(url, path, charsetName) }
    @JavascriptInterface fun get7zStringContent(token: String, url: String, path: String): String { ensureActive(token); return bridge.get7zStringContent(url, path) }
    @JavascriptInterface fun get7zStringContent(token: String, url: String, path: String, charsetName: String): String { ensureActive(token); return bridge.get7zStringContent(url, path, charsetName) }
    @JavascriptInterface fun toNumChapter(token: String, value: String?): String? { ensureActive(token); return bridge.toNumChapter(value) }
    @JavascriptInterface fun androidId(token: String): String { ensureActive(token); return bridge.androidId() }
    @JavascriptInterface fun randomUUID(token: String): String { ensureActive(token); return bridge.randomUUID() }
    @JavascriptInterface fun openVideoPlayer(token: String, url: String, title: String) { ensureActive(token); bridge.openVideoPlayer(url, title) }
    @JavascriptInterface fun openVideoPlayer(token: String, url: String, title: String, isFloat: Boolean) { ensureActive(token); bridge.openVideoPlayer(url, title, isFloat) }
    @JavascriptInterface fun getReadBookConfig(token: String): String { ensureActive(token); return bridge.getReadBookConfig() }
    @JavascriptInterface fun getThemeMode(token: String): String { ensureActive(token); return bridge.getThemeMode() }
    @JavascriptInterface fun getThemeConfig(token: String): String { ensureActive(token); return bridge.getThemeConfig() }
    @JavascriptInterface
    fun request(token: String, functionName: String, jsParam: Array<String?>?, id: String?) {
        ensureActive(token)
        val requestId = id ?: return
        if (!active.get() || requestId.length !in 1..128 ||
            !requestId.matches(Regex("^[A-Za-z0-9_-]+$"))
        ) return
        val params = jsParam?.take(6)?.toList().orEmpty()
        val validationError = when {
            functionName.length !in 1..64 -> "Invalid WebView Java function name"
            params.any { it != null && it.length > 256 * 1024 } -> "WebView Java parameter exceeds the size limit"
            else -> null
        }
        scope.launchRequest(
            functionName, params, requestId, bridge, cache, webView, names, mainHandler, active, validationError,
        )
    }
}

private fun kotlinx.coroutines.CoroutineScope.launchRequest(
    functionName: String,
    params: List<String?>,
    id: String,
    bridge: SourceBrowserDialogBridge,
    cache: SourceBrowserCacheJavascriptInterface,
    webView: android.webkit.WebView,
    names: SourceBrowserBridgeNames,
    mainHandler: android.os.Handler,
    active: java.util.concurrent.atomic.AtomicBoolean,
    validationError: String? = null,
) {
    launch {
        if (!active.get()) return@launch
        var success = validationError == null
        var value = validationError.orEmpty()
        if (success) {
            try {
                value = bridge.dispatch(functionName, params)
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                success = false
                value = error.localizedMessage ?: "err"
            }
        }
        if (!active.get()) return@launch
        try {
            cache.putMemory(names.capability, id, value)
        } catch (cacheError: Throwable) {
            success = false
            value = cacheError.localizedMessage ?: "WebView result cache failed"
            runCatching { cache.putMemory(names.capability, id, value) }
        }
        mainHandler.post {
            if (active.get()) {
                val quotedId = org.json.JSONObject.quote(id)
                webView.evaluateJavascript("window.${names.result}($quotedId,$success);", null)
            }
        }
    }
}

class SourceBrowserSourceJavascriptInterface(
    private val bridge: SourceBrowserDialogBridge,
    private val capability: String,
    private val active: java.util.concurrent.atomic.AtomicBoolean = java.util.concurrent.atomic.AtomicBoolean(true),
) {
    private fun ensureActive(token: String) {
        requireSourceBridgeCapability(capability, token, active.get())
    }

    @JavascriptInterface fun login(token: String) { ensureActive(token); bridge.login() }
    @JavascriptInterface fun getLoginHeader(token: String): String? { ensureActive(token); return bridge.loginHeader() }
    @JavascriptInterface fun getLoginInfo(token: String): String? { ensureActive(token); return bridge.loginInfo() }
    @JavascriptInterface fun putLoginInfo(token: String, value: String): Boolean { ensureActive(token); return bridge.putLoginInfo(value) }
    @JavascriptInterface fun removeLoginInfo(token: String) { ensureActive(token); bridge.removeLoginInfo() }
    @JavascriptInterface fun putVariable(token: String, value: String?) { ensureActive(token); bridge.putVariable(value) }
    @JavascriptInterface fun getVariable(token: String): String { ensureActive(token); return bridge.sourceVariable() }
    @JavascriptInterface fun put(token: String, key: String, value: String): String { ensureActive(token); return bridge.sourcePut(key, value) }
    @JavascriptInterface fun get(token: String, key: String): String { ensureActive(token); return bridge.sourceGet(key) }
    @JavascriptInterface fun getCookie(token: String, tag: String): String { ensureActive(token); return bridge.getCookie(tag) }
    @JavascriptInterface fun getCookie(token: String, tag: String, key: String?): String { ensureActive(token); return bridge.getCookie(tag, key) }
    @JavascriptInterface fun openUrl(token: String, url: String) { ensureActive(token); bridge.openUrl(url, null) }
    @JavascriptInterface fun openUrl(token: String, url: String, mimeType: String?) { ensureActive(token); bridge.openUrl(url, mimeType) }
}

class SourceBrowserCacheJavascriptInterface(
    private val bridge: SourceBrowserDialogBridge,
    private val capability: String,
    private val active: java.util.concurrent.atomic.AtomicBoolean = java.util.concurrent.atomic.AtomicBoolean(true),
) {
    private fun ensureActive(token: String) {
        check(active.get() && token == capability) { "WebView bridge is closed or capability is invalid" }
    }

    @JavascriptInterface fun getFromMemory(token: String, key: String): String? { ensureActive(token); return bridge.cacheGetFromMemory(key) }
    @JavascriptInterface fun putMemory(token: String, key: String, value: String) { ensureActive(token); bridge.cachePutMemory(key, value) }
    @JavascriptInterface fun deleteMemory(token: String, key: String) { ensureActive(token); bridge.cacheDeleteMemory(key) }
    @JavascriptInterface fun get(token: String, key: String): String? { ensureActive(token); return bridge.cacheGet(key) }
    @JavascriptInterface fun get(token: String, key: String, onlyDisk: Boolean): String? { ensureActive(token); return bridge.cacheGet(key, onlyDisk) }
    @JavascriptInterface @JvmOverloads fun put(token: String, key: String, value: String, saveTime: Int = 0) {
        ensureActive(token)
        bridge.cachePut(key, value, saveTime)
    }
    @JavascriptInterface fun delete(token: String, key: String) { ensureActive(token); bridge.cacheDelete(key) }
    @JavascriptInterface fun getFile(token: String, key: String): String? { ensureActive(token); return bridge.cacheGetFile(key) }
    @JavascriptInterface @JvmOverloads fun putFile(token: String, key: String, value: String, saveTime: Int = 0) {
        ensureActive(token)
        bridge.cachePutFile(key, value, saveTime)
    }
}

class SourceBrowserBasicJavascriptInterface(
    private val close: () -> Unit,
    private val orientation: (String) -> Unit,
    private val capability: String,
    private val active: java.util.concurrent.atomic.AtomicBoolean = java.util.concurrent.atomic.AtomicBoolean(true),
) {
    private fun ensureActive(token: String) {
        requireSourceBridgeCapability(capability, token, active.get())
    }
    @JavascriptInterface fun lockOrientation(token: String, value: String) {
        ensureActive(token)
        orientation(value)
    }
    @JavascriptInterface fun onCloseRequested(token: String) {
        ensureActive(token)
        close()
    }
}
