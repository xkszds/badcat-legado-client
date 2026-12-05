package app.badcat.client.runtime

import android.webkit.JavascriptInterface

/**
 * Narrow synchronous utility surface for the pinned Legado `java` object.
 *
 * No reflection, class lookup, filesystem paths, Android objects, process APIs
 * or unrestricted network access are exposed. Network calls are forwarded to
 * the foreground source transport through the request-correlated WebView RPC
 * protocol; no raw network client is created in the isolated service process.
 */
internal class SourceWebViewJavaBridge(
    sourceId: String,
    private val sourceTag: String = sourceId,
    keyValueStore: SourceScriptKeyValueStore,
    userAgent: String,
    cookieReader: (String) -> String = { "" },
    private val rpcRequest: (String, List<String?>, String) -> Unit = { _, _, _ -> },
    private val syncRpcRequest: (String, List<String?>) -> String = { _, _ ->
        throw UnsupportedOperationException("Synchronous WebView RPC is unavailable")
    },
    private val fileReadHandler: (String, String?) -> String = { _, _ ->
        throw UnsupportedOperationException("WebView source-private file reads are unavailable")
    },
    private val fileReadBytesHandler: (String) -> ByteArray = {
        throw UnsupportedOperationException("WebView source-private binary reads are unavailable")
    },
    private val fileDeleteHandler: (String) -> Boolean = {
        throw UnsupportedOperationException("WebView source-private file deletion is unavailable")
    },
    private val archiveUnzipHandler: (String) -> String = {
        throw UnsupportedOperationException("WebView ZIP extraction is unavailable")
    },
    private val folderTextHandler: (String) -> String = {
        throw UnsupportedOperationException("WebView archive-folder reads are unavailable")
    },
    private val analyzeRuleContext: SourceWebViewAnalyzeRuleContext? = null,
    private val toastHandler: (String?, Boolean) -> Unit = { _, _ -> },
    private val upConfigHandler: (String) -> Unit = {},
    private val hostActionHandler: (String, List<String?>) -> Unit = { _, _ -> },
) {
    private var lastForwardedConfig: String? = null
    private val delegate = RhinoSafeSourceJavaExtensions(
        sourceId = sourceId,
        store = keyValueStore,
        webViewUserAgent = userAgent,
        cookieReader = cookieReader,
    )

    /** Pinned Legado BaseSource.getTag(): the current book-source display name. */
    @JavascriptInterface fun getTag(): String = sourceTag

    @JavascriptInterface fun urlEncode(value: String): String = delegate.urlEncode(value)
    @JavascriptInterface fun urlDecode(value: String): String = delegate.urlDecode(value)
    @JavascriptInterface fun encodeURI(value: String): String = delegate.encodeURI(value)
    @JavascriptInterface fun encodeURI(value: String, charsetName: String): String =
        delegate.encodeURI(value, charsetName)
    @JavascriptInterface fun encodeURIComponent(value: String): String = delegate.encodeURIComponent(value)
    @JavascriptInterface fun decodeURI(value: String): String = delegate.decodeURI(value)
    @JavascriptInterface fun decodeURIComponent(value: String): String = delegate.decodeURIComponent(value)
    @JavascriptInterface fun base64Encode(value: String): String = delegate.base64Encode(value)
    @JavascriptInterface fun base64Encode(value: String, flags: Int): String = delegate.base64Encode(value, flags)
    @JavascriptInterface fun base64Decode(value: String): String = delegate.base64Decode(value)
    @JavascriptInterface fun base64Decode(value: String, charsetName: String): String =
        delegate.base64Decode(value, charsetName)
    @JavascriptInterface fun base64Decode(value: String, flags: Int): String =
        delegate.base64Decode(value, flags)
    @JavascriptInterface fun base64DecodeToString(value: String): String = delegate.base64DecodeToString(value)
    @JavascriptInterface fun md5Encode(value: String): String = delegate.md5Encode(value)
    @JavascriptInterface fun md5Encode16(value: String): String = delegate.md5Encode16(value)
    @JavascriptInterface fun digestHex(data: String, algorithm: String): String = delegate.digestHex(data, algorithm)
    @JavascriptInterface fun digestBase64Str(data: String, algorithm: String): String =
        delegate.digestBase64Str(data, algorithm)
    @JavascriptInterface fun HMacHex(data: String, algorithm: String, key: String): String =
        delegate.HMacHex(data, algorithm, key)
    @JavascriptInterface fun HMacBase64(data: String, algorithm: String, key: String): String =
        delegate.HMacBase64(data, algorithm, key)
    @JavascriptInterface fun hexEncodeToString(value: String): String = delegate.hexEncodeToString(value)
    @JavascriptInterface fun hexDecodeToString(value: String): String = delegate.hexDecodeToString(value)
    @JavascriptInterface fun toNumChapter(value: String?): String? = delegate.toNumChapter(value)
    @JavascriptInterface fun randomUUID(): String = delegate.randomUUID()
    /** Pinned Legado JsExtensions exposes epoch milliseconds as a Long. */
    @JavascriptInterface fun timeFormat(timestamp: Long): String = delegate.timeFormat(timestamp)
    /** String overload retained for callers using the local compatibility extension. */
    @JavascriptInterface fun timeFormat(timestamp: String): String = delegate.timeFormat(timestamp)
    @JavascriptInterface fun timeFormatUTC(timestamp: Long, format: String, offsetMillis: Int): String =
        delegate.timeFormatUTC(timestamp, format, offsetMillis)
    @JavascriptInterface fun timeFormatUTC(timestamp: String, format: String, offsetMillis: Int): String =
        delegate.timeFormatUTC(timestamp, format, offsetMillis)
    @JavascriptInterface fun htmlFormat(value: String): String = delegate.htmlFormat(value)
    @JavascriptInterface fun htmlFormat(value: String, redirectUrl: String): String =
        delegate.htmlFormat(value, redirectUrl)
    @JavascriptInterface fun getWebViewUA(): String = delegate.getWebViewUA()
    @JavascriptInterface fun getCookie(tag: String): String = delegate.getCookie(tag)
    @JavascriptInterface fun getCookie(tag: String, key: String?): String = delegate.getCookie(tag, key)

    /** Pinned JsExtensions.getVerificationCode blocks the source rule until the user submits a code. */
    @JavascriptInterface fun getVerificationCode(imageUrl: String): String {
        require(imageUrl.length < 64 * 1024) { "Verification image URL is too long" }
        return syncRpcRequest("getVerificationCode", listOf(imageUrl))
    }

    /** Pinned JsExtensions.startBrowserAwait overloads return a hydrated StrResponse in the JS facade. */
    @JavascriptInterface
    fun startBrowserAwaitJson(url: String, title: String): String =
        syncRpcRequest("startBrowserAwait", listOf(url, title, "true", null))

    @JavascriptInterface
    fun startBrowserAwaitJson(url: String, title: String, refetchAfterSuccess: Boolean): String =
        syncRpcRequest("startBrowserAwait", listOf(url, title, refetchAfterSuccess.toString(), null))

    @JavascriptInterface
    fun startBrowserAwaitJson(
        url: String,
        title: String,
        refetchAfterSuccess: Boolean,
        html: String?,
    ): String {
        require(url.length < 64 * 1024) { "Browser URL is too long" }
        require(title.length <= 512) { "Browser title is too long" }
        require((html?.length ?: 0) <= 64 * 1024) { "Preloaded browser HTML is too long" }
        return syncRpcRequest("startBrowserAwait", listOf(url, title, refetchAfterSuccess.toString(), html))
    }

    /** Pinned JsExtensions.startBrowser is a foreground, non-blocking UI action. */
    @JavascriptInterface fun startBrowser(url: String, title: String) =
        dispatchHostAction(SourceWebViewHostEventPolicy.START_BROWSER, listOf(url, title, null))

    @JavascriptInterface fun startBrowser(url: String, title: String, html: String?) =
        dispatchHostAction(SourceWebViewHostEventPolicy.START_BROWSER, listOf(url, title, html))

    @JavascriptInterface fun aesBase64DecodeToString(value: String, key: String, transformation: String, iv: String): String =
        delegate.aesBase64DecodeToString(value, key, transformation, iv)
    @JavascriptInterface fun log(value: String): String = delegate.log(value)

    /** Pinned inherited RssJsExtensions UI helpers. */
    @JavascriptInterface fun toast(message: String?) { toastHandler(message, false) }
    @JavascriptInterface fun longToast(message: String?) { toastHandler(message, true) }

    /** Forward each distinct config once, matching pinned WebJsExtensions. */
    @JavascriptInterface fun upConfig(config: String) {
        require(config.length <= SourceWebViewHostEventPolicy.MAX_CONFIG_CHARS) { "WebView config exceeds the size limit" }
        if (config == lastForwardedConfig) return
        lastForwardedConfig = config
        upConfigHandler(config)
    }

    /** Pinned RssJsExtensions UI actions are forwarded to the foreground owner. */
    @JavascriptInterface
    @JvmOverloads
    fun searchBook(key: String, searchScope: String? = null) =
        dispatchHostAction(SourceWebViewHostEventPolicy.SEARCH_BOOK, listOf(key, searchScope))

    @JavascriptInterface
    fun addBook(bookUrl: String) =
        dispatchHostAction(SourceWebViewHostEventPolicy.ADD_BOOK, listOf(bookUrl))

    @JavascriptInterface
    fun showPhoto(src: String) =
        dispatchHostAction(SourceWebViewHostEventPolicy.SHOW_PHOTO, listOf(src))

    @JavascriptInterface
    @JvmOverloads
    fun open(name: String, url: String? = null, title: String? = null, origin: String? = null) =
        dispatchHostAction(SourceWebViewHostEventPolicy.OPEN, listOf(name, url, title, origin))

    /** Pinned JsExtensions.openUrl: ask the foreground owner to confirm an external HTTP(S) link. */
    @JavascriptInterface
    fun openUrl(url: String) =
        dispatchHostAction(SourceWebViewHostEventPolicy.OPEN_URL, listOf(url, null, sourceTag))

    @JavascriptInterface
    fun openUrl(url: String, mimeType: String?) =
        dispatchHostAction(SourceWebViewHostEventPolicy.OPEN_URL, listOf(url, mimeType, sourceTag))

    private fun dispatchHostAction(eventType: String, arguments: List<String?>) {
        require(SourceWebViewHostEventPolicy.isValidAction(eventType, arguments)) {
            "Invalid or unsupported Legado WebView UI action"
        }
        hostActionHandler(eventType, arguments)
    }

    /** Synchronous AnalyzeRule element APIs stay in this isolated WebView request context. */
    @JavascriptInterface fun getElement(rule: String): Any? =
        requireAnalyzeRuleContext().getElement(rule)
    @JavascriptInterface fun getElements(rule: String): Array<Any?> =
        requireAnalyzeRuleContext().getElements(rule).toTypedArray()

    @JavascriptInterface
    fun getElementWithPreviousResultJson(rule: String, previousResultJson: String): String {
        val context = requireAnalyzeRuleContext()
        val previousResult = parsePreviousCaptureResult(previousResultJson)
        return SourceWebViewElementCodec.encode(
            context.getElement(rule, previousResult),
            context.activeBaseUrl(),
            context::registerXPathNode,
            context::registerCssNode,
        )
    }

    private fun parsePreviousCaptureResult(json: String): List<String?>? {
        require(json.length <= MAX_PREVIOUS_RESULT_CHARS) {
            "AnalyzeRule previous result exceeds the size limit"
        }
        val value = runCatching { com.google.gson.JsonParser.parseString(json) }.getOrNull()
            ?: throw IllegalArgumentException("AnalyzeRule previous result is not valid JSON")
        if (!value.isJsonArray) return null
        val array = value.asJsonArray
        require(array.size() <= MAX_PREVIOUS_CAPTURE_VALUES) {
            "AnalyzeRule previous capture list exceeds the item limit"
        }
        // A regex stage can return several matches, each represented as its
        // own capture-group array. SourceRule.makeUpRule() interpolates against
        // the first match's groups while JavaScript still sees every match.
        val captures = if (array.firstOrNull()?.isJsonArray == true) {
            if (array.any { !it.isJsonArray }) return null
            array.first().asJsonArray
        } else {
            array
        }
        require(captures.size() <= MAX_PREVIOUS_CAPTURE_VALUES) {
            "AnalyzeRule previous capture group count exceeds the item limit"
        }
        val result = ArrayList<String?>(captures.size())
        for (item in captures) {
            when {
                item.isJsonNull -> result += null
                item.isJsonPrimitive && item.asJsonPrimitive.isString -> result += item.asString
                else -> return null
            }
        }
        return result
    }

    @JavascriptInterface fun getElementJson(rule: String): String =
        SourceWebViewElementCodec.encode(
            requireAnalyzeRuleContext().getElement(rule),
            requireAnalyzeRuleContext().activeBaseUrl(),
            requireAnalyzeRuleContext()::registerXPathNode,
            requireAnalyzeRuleContext()::registerCssNode,
        )

    @JavascriptInterface fun getElementsJson(rule: String): String =
        SourceWebViewElementCodec.encode(
            requireAnalyzeRuleContext().getElements(rule),
            requireAnalyzeRuleContext().activeBaseUrl(),
            requireAnalyzeRuleContext()::registerXPathNode,
            requireAnalyzeRuleContext()::registerCssNode,
        )

    @JavascriptInterface
    fun xpathNodeSelectJson(handle: String, expression: String, firstOnly: Boolean): String {
        val context = requireAnalyzeRuleContext()
        return SourceWebViewElementCodec.encode(
            context.selectXPathNode(handle, expression, firstOnly),
            context.activeBaseUrl(),
            context::registerXPathNode,
        )
    }

    @JavascriptInterface
    fun cssNodeCallJson(handle: String, method: String, argumentsJson: String): String {
        require(argumentsJson.length <= MAX_CSS_ARGUMENTS_CHARS) {
            "AnalyzeRule CSS method arguments exceed the size limit"
        }
        val json = runCatching { com.google.gson.JsonParser.parseString(argumentsJson) }
            .getOrElse { throw IllegalArgumentException("AnalyzeRule CSS arguments are not valid JSON", it) }
        require(json.isJsonArray) { "AnalyzeRule CSS method arguments must be a JSON array" }
        val arguments = json.asJsonArray.map { value ->
            when {
                value.isJsonNull -> null
                value.isJsonPrimitive && value.asJsonPrimitive.isBoolean -> value.asBoolean
                value.isJsonPrimitive && value.asJsonPrimitive.isNumber -> value.asNumber
                value.isJsonPrimitive -> value.asString
                else -> throw IllegalArgumentException("AnalyzeRule CSS arguments must be primitive values")
            }
        }
        val context = requireAnalyzeRuleContext()
        return SourceWebViewElementCodec.encode(
            context.callCssNode(handle, method, arguments),
            context.activeBaseUrl(),
            context::registerXPathNode,
            context::registerCssNode,
        )
    }

    /** Synchronous selector helpers use only this WebView request's isolated document context. */
    @JavascriptInterface
    fun getStringWithPreviousResultAndUnescapeJson(
        rule: String,
        unescape: Boolean,
        previousResultJson: String,
    ): String = requireAnalyzeRuleContext().getString(
        rule, unescape, parsePreviousCaptureResult(previousResultJson),
    )

    @JavascriptInterface
    fun getStringWithPreviousResultJson(
        rule: String,
        content: String?,
        isUrl: Boolean,
        previousResultJson: String,
    ): String = requireAnalyzeRuleContext().getString(
        rule, content, isUrl, parsePreviousCaptureResult(previousResultJson),
    )

    @JavascriptInterface
    fun getStringListWithPreviousResultJson(
        rule: String,
        content: String?,
        isUrl: Boolean,
        previousResultJson: String,
    ): Array<String> = requireAnalyzeRuleContext().getStringList(
        rule, content, isUrl, parsePreviousCaptureResult(previousResultJson),
    )

    @JavascriptInterface fun getString(rule: String): String = requireAnalyzeRuleContext().getString(rule)
    /** Matches WebJsExtensions/RssJsExtensions.getString(rule, unescape). */
    @JavascriptInterface fun getString(rule: String, unescape: Boolean): String =
        requireAnalyzeRuleContext().getString(rule, unescape)
    @JavascriptInterface fun getString(rule: String, content: String): String =
        requireAnalyzeRuleContext().getString(rule, content)
    @JavascriptInterface fun getString(rule: String, content: String?, isUrl: Boolean): String =
        requireAnalyzeRuleContext().getString(rule, content, isUrl)
    @JavascriptInterface fun getStringList(rule: String): Array<String> =
        requireAnalyzeRuleContext().getStringList(rule)
    @JavascriptInterface fun getStringList(rule: String, content: String): Array<String> =
        requireAnalyzeRuleContext().getStringList(rule, content)
    @JavascriptInterface fun getStringList(rule: String, content: String?, isUrl: Boolean): Array<String> =
        requireAnalyzeRuleContext().getStringList(rule, content, isUrl)
    @JavascriptInterface fun setContent(content: String): String =
        requireAnalyzeRuleContext().setContent(content)
    @JavascriptInterface fun setContent(content: String, baseUrl: String?): String =
        requireAnalyzeRuleContext().setContent(content, baseUrl)
    @JavascriptInterface fun setBaseUrl(baseUrl: String): String =
        requireAnalyzeRuleContext().setBaseUrl(baseUrl)
    @JavascriptInterface fun setRedirectUrl(url: String): String =
        requireAnalyzeRuleContext().setRedirectUrl(url)

    private fun requireAnalyzeRuleContext(): SourceWebViewAnalyzeRuleContext =
        analyzeRuleContext ?: throw UnsupportedOperationException(
            "AnalyzeRule document context is unavailable outside a rule-mode WebView request",
        )

    /** Pinned JsExtensions file helpers retain their synchronous JavaScript ABI. */
    @JavascriptInterface fun downloadFile(url: String): String =
        syncRpcRequest("downloadFile", listOf(url))
    @JavascriptInterface fun downloadFile(content: String, url: String): String =
        syncRpcRequest("downloadFileHex", listOf(content, url))
    @JavascriptInterface fun cacheFile(urlStr: String): String =
        syncRpcRequest("cacheFile", listOf(urlStr))
    @JavascriptInterface fun cacheFile(urlStr: String, saveTime: Int): String =
        syncRpcRequest("cacheFile", listOf(urlStr, saveTime.toString()))
    @JavascriptInterface fun readTxtFile(path: String): String = fileReadHandler(path, null)
    @JavascriptInterface fun readTxtFile(path: String, charsetName: String): String =
        fileReadHandler(path, charsetName)
    @JavascriptInterface fun deleteFile(path: String): Boolean = fileDeleteHandler(path)

    /** ZIP extraction stays inside the current source's private download namespace. */
    @JavascriptInterface fun unzipFile(zipPath: String): String = archiveUnzipHandler(zipPath)
    @JavascriptInterface fun unArchiveFile(zipPath: String): String = archiveUnzipHandler(zipPath)
    @JavascriptInterface fun getTxtInFolder(path: String): String = folderTextHandler(path)

    /** Pinned JsExtensions ZIP text helpers accept a URL or hexadecimal archive. */
    @JavascriptInterface fun getZipStringContent(url: String, path: String): String =
        getZipStringContentInternal(url, path, null)

    @JavascriptInterface fun getZipStringContent(url: String, path: String, charsetName: String): String =
        getZipStringContentInternal(url, path, charsetName)

    private fun getZipStringContentInternal(urlOrHex: String, path: String, charsetName: String?): String {
        require(urlOrHex.isNotBlank()) { "ZIP URL or hexadecimal input is empty" }
        // Pinned Legado uses isAbsUrl() before constructing AnalyzeUrl. Base64 data
        // URIs are absolute inputs too, and downloadFile already handles them through
        // the bounded source-aware transport.
        val bytes = if (
            urlOrHex.startsWith("http://", true) ||
            urlOrHex.startsWith("https://", true) ||
            urlOrHex.startsWith("data:", true)
        ) {
            val storedPath = syncRpcRequest("downloadFile", listOf(urlOrHex))
            fileReadBytesHandler(storedPath)
        } else {
            SourceWebViewArchivePolicy.decodeHexArchiveInput(urlOrHex)
        }
        val entry = SourceWebViewArchivePolicy.readZipEntry(bytes, path) ?: return ""
        return if (charsetName == null) {
            SourceWebViewTextDecoder.decode(entry)
        } else {
            String(entry, java.nio.charset.Charset.forName(charsetName))
        }
    }

    /** Native RAR/7z support remains fail-closed pending ABI and license verification. */
    @JavascriptInterface fun un7zFile(zipPath: String): String =
        throw UnsupportedOperationException("7z archive support is not enabled")
    @JavascriptInterface fun unrarFile(zipPath: String): String =
        throw UnsupportedOperationException("RAR archive support is not enabled")
    @JavascriptInterface fun importScript(path: String): String {
        val result = when {
            // AnalyzeUrl treats Base64 data URIs as absolute URLs. Reuse the
            // bounded download RPC, then decode the stored bytes as text.
            path.startsWith("data:", ignoreCase = true) -> {
                val storedPath = syncRpcRequest("downloadFile", listOf(path))
                readTxtFile(storedPath)
            }
            path.startsWith("http://", ignoreCase = true) ||
                path.startsWith("https://", ignoreCase = true) ->
                syncRpcRequest("importScript", listOf(path))
            else -> readTxtFile(path)
        }
        require(result.isNotBlank()) { "$path 内容获取失败或者为空" }
        return result
    }

    /** Pinned WebJsExtensions synchronous network methods use the foreground source transport. */
    /** Synchronous Legado batch APIs return serialized StrResponse records, hydrated by the JS proxy. */
    @JavascriptInterface fun ajaxAllJson(urlListJson: String, skipRateLimit: Boolean): String =
        syncRpcRequest("ajaxAll", listOf(urlListJson, skipRateLimit.toString()))
    @JavascriptInterface fun ajaxTestAllJson(urlListJson: String, timeout: Int, skipRateLimit: Boolean): String =
        syncRpcRequest("ajaxTestAll", listOf(urlListJson, timeout.toString(), skipRateLimit.toString()))

    /** Pinned JsExtensions synchronous BackstageWebView rendering ABI. */
    @JavascriptInterface
    fun webView(html: String?, url: String?, js: String?): String =
        webView(html, url, js, false)

    @JavascriptInterface
    fun webView(html: String?, url: String?, js: String?, cacheFirst: Boolean): String = syncRpcRequest(
        "webView", listOf(html, url, js, cacheFirst.toString()),
    )

    @JavascriptInterface
    fun webViewGetSource(
        html: String?, url: String?, js: String?, sourceRegex: String,
    ): String? = webViewGetSource(html, url, js, sourceRegex, false, 0L)

    @JavascriptInterface
    fun webViewGetSource(
        html: String?, url: String?, js: String?, sourceRegex: String, cacheFirst: Boolean,
    ): String? = webViewGetSource(html, url, js, sourceRegex, cacheFirst, 0L)

    @JavascriptInterface
    fun webViewGetSource(
        html: String?, url: String?, js: String?, sourceRegex: String, cacheFirst: Boolean, delayTime: Long,
    ): String? = syncRpcRequest(
        "webViewGetSource", listOf(html, url, js, sourceRegex, cacheFirst.toString(), delayTime.toString()),
    ).takeIf { it.isNotEmpty() }

    /** Pinned JsExtensions synchronous BackstageWebView URL interception ABI. */
    @JavascriptInterface
    fun webViewGetOverrideUrl(html: String?, url: String?, js: String?, overrideUrlRegex: String): String? =
        webViewGetOverrideUrl(html, url, js, overrideUrlRegex, false, 0L)

    @JavascriptInterface
    fun webViewGetOverrideUrl(
        html: String?,
        url: String?,
        js: String?,
        overrideUrlRegex: String,
        cacheFirst: Boolean,
    ): String? = webViewGetOverrideUrl(html, url, js, overrideUrlRegex, cacheFirst, 0L)

    @JavascriptInterface
    fun webViewGetOverrideUrl(
        html: String?,
        url: String?,
        js: String?,
        overrideUrlRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? = syncRpcRequest(
        "webViewGetOverrideUrl",
        listOf(html, url, js, overrideUrlRegex, cacheFirst.toString(), delayTime.toString()),
    ).takeIf { it.isNotEmpty() }

    @JavascriptInterface fun ajax(url: String): String = syncRpcRequest("ajax", listOf(url))
    @JavascriptInterface fun ajax(url: String, callTimeout: Int): String =
        syncRpcRequest("ajax", listOf(url, callTimeout.toString()))
    @JavascriptInterface fun connect(url: String): String = syncRpcRequest("connect", listOf(url))
    @JavascriptInterface fun connect(url: String, header: String?): String =
        syncRpcRequest("connect", listOf(url, header))
    @JavascriptInterface fun connect(url: String, header: String?, callTimeout: Int?): String =
        syncRpcRequest("connect", listOf(url, header, callTimeout?.toString()))
    @JavascriptInterface fun get(url: String, header: String?): String =
        syncRpcRequest("get", listOf(url, header))
    @JavascriptInterface fun get(url: String, header: String?, timeout: Int?): String =
        syncRpcRequest("get", listOf(url, header, timeout?.toString()))
    @JavascriptInterface fun head(url: String, header: String?): String =
        syncRpcRequest("head", listOf(url, header))
    @JavascriptInterface fun head(url: String, header: String?, timeout: Int?): String =
        syncRpcRequest("head", listOf(url, header, timeout?.toString()))
    @JavascriptInterface fun post(url: String, body: String, header: String?): String =
        syncRpcRequest("post", listOf(url, body, header))
    @JavascriptInterface fun post(url: String, body: String, header: String?, timeout: Int?): String =
        syncRpcRequest("post", listOf(url, body, header, timeout?.toString()))

    @JavascriptInterface fun t2s(value: String): String = delegate.t2s(value)
    @JavascriptInterface fun s2t(value: String): String = delegate.s2t(value)
    @JavascriptInterface fun get(urlOrKey: String): String = delegate.get(urlOrKey).toString()
    @JavascriptInterface fun put(key: String, value: String): String = delegate.putString(key, value)

    /** Async calls are forwarded to the foreground source runtime; no network is opened here. */
    @JavascriptInterface fun request(functionName: String, paramsJson: String, callbackId: String) {
        require(functionName.length in 1..64) { "Invalid WebView RPC function name" }
        require(callbackId.length in 1..160) { "Invalid WebView RPC callback id" }
        require(paramsJson.length <= MAX_RPC_PARAMS_CHARS) { "WebView RPC parameters exceed the size limit" }
        val json = runCatching { com.google.gson.JsonParser.parseString(paramsJson) }
            .getOrElse { throw IllegalArgumentException("WebView RPC parameters are not valid JSON", it) }
        require(json.isJsonArray) { "WebView RPC parameters must be a JSON array" }
        val params = SourceWebViewRpcArgumentCodec.decode(json)
        require(params.size <= MAX_RPC_ARGUMENTS) { "Too many WebView RPC arguments" }
        rpcRequest(functionName, params, callbackId)
    }

    private companion object {
        const val MAX_RPC_PARAMS_CHARS = 64 * 1024
        const val MAX_CSS_ARGUMENTS_CHARS = 8 * 1024
        const val MAX_PREVIOUS_RESULT_CHARS = 64 * 1024
        const val MAX_PREVIOUS_CAPTURE_VALUES = 100
        const val MAX_RPC_ARGUMENTS = 8
    }
}
