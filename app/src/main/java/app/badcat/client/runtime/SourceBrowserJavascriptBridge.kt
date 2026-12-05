package app.badcat.client.runtime

import android.webkit.JavascriptInterface
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.launch

/**
 * Narrow, source-bound capability passed to one browser dialog.
 * Android UI objects and the Rhino scope never cross this interface.
 */
interface SourceBrowserDialogBridge {
    suspend fun dispatch(functionName: String, params: List<String?>): String
    fun sourceDescriptorJson(): String
    fun sourceTag(): String
    fun sourceKey(): String
    fun sourceVariable(): String
    fun setSourceVariable(value: String?): String
    fun loginHeader(): String
    fun loginHeaderMapJson(): String
    fun putLoginHeader(value: String): String
    fun removeLoginHeader()
    fun loginInfo(): String
    fun loginInfoMapJson(): String
    fun putLoginInfo(value: String): String
    fun removeLoginInfo()
    fun cacheGetFromMemory(key: String): String?
    fun cachePutMemory(key: String, value: String): String
    fun cacheDeleteMemory(key: String)
    fun cacheGet(key: String): String?
    fun cachePut(key: String, value: String, saveTime: Int): String
    fun cacheDelete(key: String)
    fun cacheGetFile(key: String): String?
    fun cachePutFile(key: String, value: String, saveTime: Int): String
}

/**
 * Concrete adapter over the same source-scoped Rhino helpers used by rules.
 * Unsupported upstream operations fail explicitly; no empty success is fabricated.
 */
class RhinoSourceBrowserDialogBridge(
    private val java: RhinoSafeSourceJavaExtensions,
    private val source: RhinoSourceLoginExtensions,
    private val cache: RhinoSourceCacheExtensions,
    private val evaluateScript: suspend (String) -> Any?,
) : SourceBrowserDialogBridge {
    override suspend fun dispatch(functionName: String, params: List<String?>): String {
        fun p(index: Int): String? = params.getOrNull(index)
        fun required(index: Int, label: String): String =
            p(index) ?: throw IllegalArgumentException("$label is required")
        fun headers(index: Int): Map<String, String> {
            val raw = p(index) ?: return emptyMap()
            val json = JsonParser.parseString(raw)
            require(json.isJsonObject) { "HTTP headers must be a JSON object" }
            return json.asJsonObject.entrySet().associate { (key, value) ->
                require(value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                    "HTTP header values must be strings"
                }
                key to value.asString
            }
        }
        return when (functionName) {
            "run" -> evaluateScript(required(0, "JavaScript")).toString()
            "ajaxAwait" -> {
                require(p(1).isNullOrBlank()) {
                    "ajaxAwait per-call timeout is not connected to this source transport"
                }
                java.ajax(required(0, "URL"))
            }
            "connectAwait" -> java.connect(
                required(0, "URL"),
                headers(1),
                p(2)?.toLongOrNull(),
            ).toString()
            "getAwait" -> java.get(
                required(0, "URL"),
                headers(1),
                p(2)?.toIntOrNull(),
            ).toString()
            "headAwait" -> java.head(
                required(0, "URL"),
                headers(1),
                p(2)?.toIntOrNull(),
            ).toString()
            "postAwait" -> java.post(
                required(0, "URL"),
                required(1, "Body"),
                headers(2),
                p(3)?.toIntOrNull(),
            ).toString()
            "webViewAwait" -> java.webView(p(0), p(1), p(2), p(3).toBoolean()).orEmpty()
            "webViewGetSourceAwait" -> java.webViewGetSource(
                p(0), p(1), p(2), required(3, "sourceRegex"),
                p(4).toBoolean(), p(5)?.toLongOrNull() ?: 0L,
            ).orEmpty()
            "decryptStrAwait" -> java.createSymmetricCrypto(
                required(0, "transformation"), required(1, "key"), p(2),
            ).decryptStr(required(3, "data"))
            "encryptBase64Await" -> java.createSymmetricCrypto(
                required(0, "transformation"), required(1, "key"), p(2),
            ).encryptBase64(required(3, "data"))
            "encryptHexAwait" -> java.createSymmetricCrypto(
                required(0, "transformation"), required(1, "key"), p(2),
            ).encryptHex(required(3, "data"))
            "createSignHexAwait" -> java.createSign(required(0, "algorithm"))
                .setPublicKey(required(1, "publicKey"))
                .setPrivateKey(required(2, "privateKey"))
                .signHex(required(3, "data"))
            "downloadFileAwait" -> java.downloadFile(required(0, "URL"))
            "readTxtFileAwait" -> java.readTxtFile(required(0, "path"))
            "importScriptAwait" -> java.importScript(required(0, "path"))
            "getStringAwait" -> java.getString(
                required(0, "rule"), p(1), p(2).toBoolean(),
            )
            else -> throw UnsupportedOperationException(
                "Pinned WebView Java operation '$functionName' is not backed by this host",
            )
        }
    }

    override fun sourceDescriptorJson(): String = Gson().toJson(java.getSource())
    override fun sourceTag(): String = java.getTag()
    override fun sourceKey(): String = source.getKey()
    override fun sourceVariable(): String = source.getVariable()
    override fun setSourceVariable(value: String?): String = source.setVariable(value)
    override fun loginHeader(): String = source.getLoginHeader()
    override fun loginHeaderMapJson(): String = Gson().toJson(source.getLoginHeaderMap())
    override fun putLoginHeader(value: String): String = source.putLoginHeader(value)
    override fun removeLoginHeader() = source.removeLoginHeader()
    override fun loginInfo(): String = source.getLoginInfo()
    override fun loginInfoMapJson(): String = Gson().toJson(source.getLoginInfoMap())
    override fun putLoginInfo(value: String): String = source.putLoginInfo(value)
    override fun removeLoginInfo() = source.removeLoginInfo()
    override fun cacheGetFromMemory(key: String): String? = cache.getFromMemory(key)?.toString()
    override fun cachePutMemory(key: String, value: String): String {
        cache.putMemory(key, value)
        return value
    }
    override fun cacheDeleteMemory(key: String) = cache.deleteMemory(key)
    override fun cacheGet(key: String): String? = cache.get(key)
    override fun cachePut(key: String, value: String, saveTime: Int): String =
        cache.put(key, value, saveTime)
    override fun cacheDelete(key: String) = cache.delete(key)
    override fun cacheGetFile(key: String): String? = cache.getFile(key)
    override fun cachePutFile(key: String, value: String, saveTime: Int): String =
        cache.putFile(key, value, saveTime)
}

/** Unique names are generated per dialog, never shared across WebViews. */
data class SourceBrowserBridgeNames(
    val java: String,
    val source: String,
    val cache: String,
    val basic: String,
    val result: String,
) {
    companion object {
        fun create(): SourceBrowserBridgeNames {
            val token = java.util.UUID.randomUUID().toString().replace("-", "")
            fun name(offset: Int) = "b" + token.substring(offset, offset + 12)
            return SourceBrowserBridgeNames(name(0), name(6), name(12), name(18), name(24))
        }
    }

    fun injectionScript(): String = """
        (() => {
          const names = { java: "$java", source: "$source", cache: "$cache", basic: "$basic", result: "$result" };
          const nativeJava = window[names.java], nativeSource = window[names.source], nativeCache = window[names.cache];
          delete window[names.java]; delete window[names.source]; delete window[names.cache];
          const callbacks = Object.create(null);
          const requestId = n => 'req_' + n + '_' + Date.now() + '_' + Math.random().toString(36).slice(-8);
          const params = a => a.map(p => p != null && typeof p.toString === 'function' ? p.toString() : null);
          function invoke(name, args) {
            return new Promise((resolve, reject) => {
              const id = requestId(name);
              callbacks[id] = { resolve, reject };
              nativeJava.request(name, params(args), id);
            });
          }
          window.${'
            const callback = callbacks[id];
            if (!callback) return;
            const value = nativeCache.getFromMemory(id);
            nativeCache.deleteMemory(id);
            (success ? callback.resolve : callback.reject)(value);
            delete callbacks[id];
          };
          window.java = nativeJava;
          window.source = nativeSource;
          window.cache = nativeCache;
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
          if (window.screen && window.screen.orientation) {
            window.screen.orientation.lock = orientation => new Promise(resolve => {
              window[names.basic].lockOrientation(String(orientation)); resolve();
            });
            window.screen.orientation.unlock = () => new Promise(resolve => {
              window[names.basic].lockOrientation('unlock'); resolve();
            });
          }
          window.close = () => window[names.basic].onCloseRequested();
        })();
    """.trimIndent()
}

/** Android WebView adapters expose only the explicitly declared methods above. */
class SourceBrowserJavaJavascriptInterface(
    private val bridge: SourceBrowserDialogBridge,
    private val cache: SourceBrowserCacheJavascriptInterface,
    private val webView: android.webkit.WebView,
    private val names: SourceBrowserBridgeNames,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val mainHandler: android.os.Handler,
    private val active: java.util.concurrent.atomic.AtomicBoolean,
) {
    @JavascriptInterface
    fun request(functionName: String, jsParam: Array<String?>?, id: String?) {
        val requestId = id ?: return
        if (!active.get() || !requestId.matches(Regex("^[A-Za-z0-9_-]{1,128}$")) ||
            functionName.length > 64 || (jsParam?.size ?: 0) > 6
        ) return
        val params = jsParam?.toList().orEmpty()
        if (params.any { it != null && it.length > 256 * 1024 }) return
        scope.launchRequest(functionName, params, requestId, bridge, cache, webView, names, mainHandler, active)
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
) {
    launch {
        val success: Boolean
        val value: String
        try {
            value = bridge.dispatch(functionName, params)
            success = true
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            value = error.localizedMessage ?: error.javaClass.simpleName
            success = false
        }
        if (!active.get()) return@launch
        runCatching { cache.putMemory(id, value) }
        mainHandler.post {
            if (active.get()) {
                val quotedId = org.json.JSONObject.quote(id)
                webView.evaluateJavascript("window.${names.result}($quotedId,$success);", null)
            }
        }
    }
}

class SourceBrowserSourceJavascriptInterface(private val bridge: SourceBrowserDialogBridge) {
    @JavascriptInterface fun getSource(): String = bridge.sourceDescriptorJson()
    @JavascriptInterface fun getTag(): String = bridge.sourceTag()
    @JavascriptInterface fun getKey(): String = bridge.sourceKey()
    @JavascriptInterface fun getVariable(): String = bridge.sourceVariable()
    @JavascriptInterface fun setVariable(value: String?): String = bridge.setSourceVariable(value)
    @JavascriptInterface fun getLoginHeader(): String = bridge.loginHeader()
    @JavascriptInterface fun getLoginHeaderMap(): String = bridge.loginHeaderMapJson()
    @JavascriptInterface fun putLoginHeader(value: String): String = bridge.putLoginHeader(value)
    @JavascriptInterface fun removeLoginHeader() = bridge.removeLoginHeader()
    @JavascriptInterface fun getLoginInfo(): String = bridge.loginInfo()
    @JavascriptInterface fun getLoginInfoMap(): String = bridge.loginInfoMapJson()
    @JavascriptInterface fun putLoginInfo(value: String): String = bridge.putLoginInfo(value)
    @JavascriptInterface fun removeLoginInfo() = bridge.removeLoginInfo()
}

class SourceBrowserCacheJavascriptInterface(private val bridge: SourceBrowserDialogBridge) {
    @JavascriptInterface fun getFromMemory(key: String): String? = bridge.cacheGetFromMemory(key)
    @JavascriptInterface fun putMemory(key: String, value: String): String = bridge.cachePutMemory(key, value)
    @JavascriptInterface fun deleteMemory(key: String) = bridge.cacheDeleteMemory(key)
    @JavascriptInterface fun get(key: String): String? = bridge.cacheGet(key)
    @JavascriptInterface @JvmOverloads fun put(key: String, value: String, saveTime: Int = 0): String = bridge.cachePut(key, value, saveTime)
    @JavascriptInterface fun delete(key: String) = bridge.cacheDelete(key)
    @JavascriptInterface fun getFile(key: String): String? = bridge.cacheGetFile(key)
    @JavascriptInterface @JvmOverloads fun putFile(key: String, value: String, saveTime: Int = 0): String = bridge.cachePutFile(key, value, saveTime)
}

class SourceBrowserBasicJavascriptInterface(
    private val close: () -> Unit,
    private val orientation: (String) -> Unit,
) {
    @JavascriptInterface fun lockOrientation(value: String) = orientation(value)
    @JavascriptInterface fun onCloseRequested() = close()
}
}result = function(id, success) {
            const callback = callbacks[id];
            if (!callback) return;
            const value = nativeCache.getFromMemory(id);
            nativeCache.deleteMemory(id);
            (success ? callback.resolve : callback.reject)(value);
            delete callbacks[id];
          };
          window.java = nativeJava;
          window.source = nativeSource;
          window.cache = nativeCache;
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
          if (window.screen && window.screen.orientation) {
            window.screen.orientation.lock = orientation => new Promise(resolve => {
              window[names.basic].lockOrientation(String(orientation)); resolve();
            });
            window.screen.orientation.unlock = () => new Promise(resolve => {
              window[names.basic].lockOrientation('unlock'); resolve();
            });
          }
          window.close = () => window[names.basic].onCloseRequested();
        })();
    """.trimIndent()
}

/** Android WebView adapters expose only the explicitly declared methods above. */
class SourceBrowserJavaJavascriptInterface(
    private val bridge: SourceBrowserDialogBridge,
    private val cache: SourceBrowserCacheJavascriptInterface,
    private val webView: android.webkit.WebView,
    private val names: SourceBrowserBridgeNames,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val mainHandler: android.os.Handler,
    private val active: java.util.concurrent.atomic.AtomicBoolean,
) {
    @JavascriptInterface
    fun request(functionName: String, jsParam: Array<String?>?, id: String?) {
        val requestId = id ?: return
        if (!active.get() || !requestId.matches(Regex("^[A-Za-z0-9_-]{1,128}$")) ||
            functionName.length > 64 || (jsParam?.size ?: 0) > 6
        ) return
        val params = jsParam?.toList().orEmpty()
        if (params.any { it != null && it.length > 256 * 1024 }) return
        scope.launchRequest(functionName, params, requestId, bridge, cache, webView, names, mainHandler, active)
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
) {
    launch {
        val success: Boolean
        val value: String
        try {
            value = bridge.dispatch(functionName, params)
            success = true
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            value = error.localizedMessage ?: error.javaClass.simpleName
            success = false
        }
        if (!active.get()) return@launch
        runCatching { cache.putMemory(id, value) }
        mainHandler.post {
            if (active.get()) {
                val quotedId = org.json.JSONObject.quote(id)
                webView.evaluateJavascript("window.${names.result}($quotedId,$success);", null)
            }
        }
    }
}

class SourceBrowserSourceJavascriptInterface(private val bridge: SourceBrowserDialogBridge) {
    @JavascriptInterface fun getSource(): String = bridge.sourceDescriptorJson()
    @JavascriptInterface fun getTag(): String = bridge.sourceTag()
    @JavascriptInterface fun getKey(): String = bridge.sourceKey()
    @JavascriptInterface fun getVariable(): String = bridge.sourceVariable()
    @JavascriptInterface fun setVariable(value: String?): String = bridge.setSourceVariable(value)
    @JavascriptInterface fun getLoginHeader(): String = bridge.loginHeader()
    @JavascriptInterface fun getLoginHeaderMap(): String = bridge.loginHeaderMapJson()
    @JavascriptInterface fun putLoginHeader(value: String): String = bridge.putLoginHeader(value)
    @JavascriptInterface fun removeLoginHeader() = bridge.removeLoginHeader()
    @JavascriptInterface fun getLoginInfo(): String = bridge.loginInfo()
    @JavascriptInterface fun getLoginInfoMap(): String = bridge.loginInfoMapJson()
    @JavascriptInterface fun putLoginInfo(value: String): String = bridge.putLoginInfo(value)
    @JavascriptInterface fun removeLoginInfo() = bridge.removeLoginInfo()
}

class SourceBrowserCacheJavascriptInterface(private val bridge: SourceBrowserDialogBridge) {
    @JavascriptInterface fun getFromMemory(key: String): String? = bridge.cacheGetFromMemory(key)
    @JavascriptInterface fun putMemory(key: String, value: String): String = bridge.cachePutMemory(key, value)
    @JavascriptInterface fun deleteMemory(key: String) = bridge.cacheDeleteMemory(key)
    @JavascriptInterface fun get(key: String): String? = bridge.cacheGet(key)
    @JavascriptInterface fun put(key: String, value: String, saveTime: Int): String = bridge.cachePut(key, value, saveTime)
    @JavascriptInterface fun delete(key: String) = bridge.cacheDelete(key)
    @JavascriptInterface fun getFile(key: String): String? = bridge.cacheGetFile(key)
    @JavascriptInterface fun putFile(key: String, value: String, saveTime: Int): String = bridge.cachePutFile(key, value, saveTime)
}

class SourceBrowserBasicJavascriptInterface(
    private val close: () -> Unit,
    private val orientation: (String) -> Unit,
) {
    @JavascriptInterface fun lockOrientation(value: String) = orientation(value)
    @JavascriptInterface fun onCloseRequested() = close()
}
}result = function(id, success) {
            const callback = callbacks[id];
            if (!callback) return;
            const value = nativeCache.getFromMemory(id);
            nativeCache.deleteMemory(id);
            (success ? callback.resolve : callback.reject)(value);
            delete callbacks[id];
          };
          window.java = nativeJava;
          window.source = nativeSource;
          window.cache = nativeCache;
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
          if (window.screen && window.screen.orientation) {
            window.screen.orientation.lock = orientation => new Promise(resolve => {
              window[names.basic].lockOrientation(String(orientation)); resolve();
            });
            window.screen.orientation.unlock = () => new Promise(resolve => {
              window[names.basic].lockOrientation('unlock'); resolve();
            });
          }
          window.close = () => window[names.basic].onCloseRequested();
        })();
    """.trimIndent()
}

/** Android WebView adapters expose only the explicitly declared methods above. */
class SourceBrowserJavaJavascriptInterface(
    private val bridge: SourceBrowserDialogBridge,
    private val cache: SourceBrowserCacheJavascriptInterface,
    private val webView: android.webkit.WebView,
    private val names: SourceBrowserBridgeNames,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val mainHandler: android.os.Handler,
    private val active: java.util.concurrent.atomic.AtomicBoolean,
) {
    @JavascriptInterface
    fun request(functionName: String, jsParam: Array<String?>?, id: String?) {
        val requestId = id ?: return
        if (!active.get() || !requestId.matches(Regex("^[A-Za-z0-9_-]{1,128}$")) ||
            functionName.length > 64 || (jsParam?.size ?: 0) > 6
        ) return
        val params = jsParam?.toList().orEmpty()
        if (params.any { it != null && it.length > 256 * 1024 }) return
        scope.launchRequest(functionName, params, requestId, bridge, cache, webView, names, mainHandler, active)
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
) {
    launch {
        val success: Boolean
        val value: String
        try {
            value = bridge.dispatch(functionName, params)
            success = true
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            value = error.localizedMessage ?: error.javaClass.simpleName
            success = false
        }
        if (!active.get()) return@launch
        runCatching { cache.putMemory(id, value) }
        mainHandler.post {
            if (active.get()) {
                val quotedId = org.json.JSONObject.quote(id)
                webView.evaluateJavascript("window.${names.result}($quotedId,$success);", null)
            }
        }
    }
}

class SourceBrowserSourceJavascriptInterface(private val bridge: SourceBrowserDialogBridge) {
    @JavascriptInterface fun getSource(): String = bridge.sourceDescriptorJson()
    @JavascriptInterface fun getTag(): String = bridge.sourceTag()
    @JavascriptInterface fun getKey(): String = bridge.sourceKey()
    @JavascriptInterface fun getVariable(): String = bridge.sourceVariable()
    @JavascriptInterface fun setVariable(value: String?): String = bridge.setSourceVariable(value)
    @JavascriptInterface fun getLoginHeader(): String = bridge.loginHeader()
    @JavascriptInterface fun getLoginHeaderMap(): String = bridge.loginHeaderMapJson()
    @JavascriptInterface fun putLoginHeader(value: String): String = bridge.putLoginHeader(value)
    @JavascriptInterface fun removeLoginHeader() = bridge.removeLoginHeader()
    @JavascriptInterface fun getLoginInfo(): String = bridge.loginInfo()
    @JavascriptInterface fun getLoginInfoMap(): String = bridge.loginInfoMapJson()
    @JavascriptInterface fun putLoginInfo(value: String): String = bridge.putLoginInfo(value)
    @JavascriptInterface fun removeLoginInfo() = bridge.removeLoginInfo()
}

class SourceBrowserCacheJavascriptInterface(private val bridge: SourceBrowserDialogBridge) {
    @JavascriptInterface fun getFromMemory(key: String): String? = bridge.cacheGetFromMemory(key)
    @JavascriptInterface fun putMemory(key: String, value: String): String = bridge.cachePutMemory(key, value)
    @JavascriptInterface fun deleteMemory(key: String) = bridge.cacheDeleteMemory(key)
    @JavascriptInterface fun get(key: String): String? = bridge.cacheGet(key)
    @JavascriptInterface @JvmOverloads fun put(key: String, value: String, saveTime: Int = 0): String = bridge.cachePut(key, value, saveTime)
    @JavascriptInterface fun delete(key: String) = bridge.cacheDelete(key)
    @JavascriptInterface fun getFile(key: String): String? = bridge.cacheGetFile(key)
    @JavascriptInterface @JvmOverloads fun putFile(key: String, value: String, saveTime: Int = 0): String = bridge.cachePutFile(key, value, saveTime)
}

class SourceBrowserBasicJavascriptInterface(
    private val close: () -> Unit,
    private val orientation: (String) -> Unit,
) {
    @JavascriptInterface fun lockOrientation(value: String) = orientation(value)
    @JavascriptInterface fun onCloseRequested() = close()
}
}result = function(id, success) {
            const callback = callbacks[id];
            if (!callback) return;
            const value = nativeCache.getFromMemory(id);
            nativeCache.deleteMemory(id);
            (success ? callback.resolve : callback.reject)(value);
            delete callbacks[id];
          };
          window.java = nativeJava;
          window.source = nativeSource;
          window.cache = nativeCache;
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
          if (window.screen && window.screen.orientation) {
            window.screen.orientation.lock = orientation => new Promise(resolve => {
              window[names.basic].lockOrientation(String(orientation)); resolve();
            });
            window.screen.orientation.unlock = () => new Promise(resolve => {
              window[names.basic].lockOrientation('unlock'); resolve();
            });
          }
          window.close = () => window[names.basic].onCloseRequested();
        })();
    """.trimIndent()
}

/** Android WebView adapters expose only the explicitly declared methods above. */
class SourceBrowserJavaJavascriptInterface(
    private val bridge: SourceBrowserDialogBridge,
    private val cache: SourceBrowserCacheJavascriptInterface,
    private val webView: android.webkit.WebView,
    private val names: SourceBrowserBridgeNames,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val mainHandler: android.os.Handler,
    private val active: java.util.concurrent.atomic.AtomicBoolean,
) {
    @JavascriptInterface
    fun request(functionName: String, jsParam: Array<String?>?, id: String?) {
        val requestId = id ?: return
        if (!active.get() || !requestId.matches(Regex("^[A-Za-z0-9_-]{1,128}$")) ||
            functionName.length > 64 || (jsParam?.size ?: 0) > 6
        ) return
        val params = jsParam?.toList().orEmpty()
        if (params.any { it != null && it.length > 256 * 1024 }) return
        scope.launchRequest(functionName, params, requestId, bridge, cache, webView, names, mainHandler, active)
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
) {
    launch {
        val success: Boolean
        val value: String
        try {
            value = bridge.dispatch(functionName, params)
            success = true
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            value = error.localizedMessage ?: error.javaClass.simpleName
            success = false
        }
        if (!active.get()) return@launch
        runCatching { cache.putMemory(id, value) }
        mainHandler.post {
            if (active.get()) {
                val quotedId = org.json.JSONObject.quote(id)
                webView.evaluateJavascript("window.${names.result}($quotedId,$success);", null)
            }
        }
    }
}

class SourceBrowserSourceJavascriptInterface(private val bridge: SourceBrowserDialogBridge) {
    @JavascriptInterface fun getSource(): String = bridge.sourceDescriptorJson()
    @JavascriptInterface fun getTag(): String = bridge.sourceTag()
    @JavascriptInterface fun getKey(): String = bridge.sourceKey()
    @JavascriptInterface fun getVariable(): String = bridge.sourceVariable()
    @JavascriptInterface fun setVariable(value: String?): String = bridge.setSourceVariable(value)
    @JavascriptInterface fun getLoginHeader(): String = bridge.loginHeader()
    @JavascriptInterface fun getLoginHeaderMap(): String = bridge.loginHeaderMapJson()
    @JavascriptInterface fun putLoginHeader(value: String): String = bridge.putLoginHeader(value)
    @JavascriptInterface fun removeLoginHeader() = bridge.removeLoginHeader()
    @JavascriptInterface fun getLoginInfo(): String = bridge.loginInfo()
    @JavascriptInterface fun getLoginInfoMap(): String = bridge.loginInfoMapJson()
    @JavascriptInterface fun putLoginInfo(value: String): String = bridge.putLoginInfo(value)
    @JavascriptInterface fun removeLoginInfo() = bridge.removeLoginInfo()
}

class SourceBrowserCacheJavascriptInterface(private val bridge: SourceBrowserDialogBridge) {
    @JavascriptInterface fun getFromMemory(key: String): String? = bridge.cacheGetFromMemory(key)
    @JavascriptInterface fun putMemory(key: String, value: String): String = bridge.cachePutMemory(key, value)
    @JavascriptInterface fun deleteMemory(key: String) = bridge.cacheDeleteMemory(key)
    @JavascriptInterface fun get(key: String): String? = bridge.cacheGet(key)
    @JavascriptInterface fun put(key: String, value: String, saveTime: Int): String = bridge.cachePut(key, value, saveTime)
    @JavascriptInterface fun delete(key: String) = bridge.cacheDelete(key)
    @JavascriptInterface fun getFile(key: String): String? = bridge.cacheGetFile(key)
    @JavascriptInterface fun putFile(key: String, value: String, saveTime: Int): String = bridge.cachePutFile(key, value, saveTime)
}

class SourceBrowserBasicJavascriptInterface(
    private val close: () -> Unit,
    private val orientation: (String) -> Unit,
) {
    @JavascriptInterface fun lockOrientation(value: String) = orientation(value)
    @JavascriptInterface fun onCloseRequested() = close()
}
