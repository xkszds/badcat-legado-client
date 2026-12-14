package app.badcat.client.runtime

/**
 * Explicit UI/reader/font capabilities required by the pinned JsExtensions ABI.
 *
 * The default methods fail closed. Android host code may implement only capabilities it can
 * actually own; a missing Activity, reader lifecycle or batch context must never look successful.
 */
interface RhinoSourceHostCapabilities {
    fun cacheContent(chapter: Any?, content: String): Boolean =
        throw UnsupportedOperationException("java.cacheContent requires an active batch-content host")

    fun ajax(url: Any?, callTimeout: Long?): String? =
        throw UnsupportedOperationException("java.ajax callTimeout AnalyzeUrl host is not connected")

    fun ajaxAll(urls: Array<String>, skipRateLimit: Boolean): Array<RhinoSourceHttpResponse> =
        throw UnsupportedOperationException("java.ajaxAll source-aware batch host is not connected")

    fun ajaxTestAll(
        urls: Array<String>,
        timeout: Int,
        skipRateLimit: Boolean,
    ): Array<RhinoSourceHttpResponse> =
        throw UnsupportedOperationException("java.ajaxTestAll source-aware test host is not connected")

    fun connect(url: String, header: String?, callTimeout: Long?): RhinoSourceHttpResponse =
        throw UnsupportedOperationException("java.connect timeout/header host is not connected")

    fun currentBatchContext(): Any? = null

    fun refreshExplore() =
        throw UnsupportedOperationException("Explore-kind cache invalidation host is not connected")

    fun refreshBookInfo() =
        throw UnsupportedOperationException("Reader book-info refresh is not connected")

    fun refreshBookToc() =
        throw UnsupportedOperationException("Reader TOC refresh is not connected")

    fun refreshContent() =
        throw UnsupportedOperationException("Reader content refresh is not connected")

    fun webView(html: String?, url: String?, js: String?, cacheFirst: Boolean): String? =
        throw UnsupportedOperationException("Source WebView host is not connected")

    fun webViewGetSource(
        html: String?,
        url: String?,
        js: String?,
        sourceRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? = throw UnsupportedOperationException("Source WebView extraction host is not connected")

    fun webViewGetOverrideUrl(
        html: String?,
        url: String?,
        js: String?,
        overrideUrlRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? = throw UnsupportedOperationException("Source WebView navigation host is not connected")

    fun openVideoPlayer(url: String, title: String) =
        throw UnsupportedOperationException("Source video player host is not connected")

    fun openVideoPlayer(url: String, title: String, isFloat: Boolean) =
        throw UnsupportedOperationException("Source video player host is not connected")

    fun startBrowser(url: String, title: String, html: String?) =
        throw UnsupportedOperationException("Source verification browser host is not connected")

    fun startBrowserAwait(
        url: String,
        title: String,
        refetchAfterSuccess: Boolean,
        html: String?,
    ): RhinoSourceHttpResponse =
        throw UnsupportedOperationException("Source verification wait host is not connected")

    fun getVerificationCode(imageUrl: String): String =
        throw UnsupportedOperationException("Verification-code UI host is not connected")

    fun downloadFile(content: String, url: String): String =
        throw UnsupportedOperationException("AnalyzeUrl type resolution for hex download is not connected")

    fun queryBase64TTF(data: String?): Any? =
        throw UnsupportedOperationException("TTF parser host is not connected")

    fun queryTTF(data: Any?, useCache: Boolean): Any? =
        throw UnsupportedOperationException("TTF parser host is not connected")

    fun replaceFont(
        text: String,
        errorQueryTTF: Any?,
        correctQueryTTF: Any?,
        filter: Boolean,
    ): String = throw UnsupportedOperationException("TTF font replacement host is not connected")

    fun log(message: String) {
        java.util.logging.Logger.getLogger("LegadoSource").info(message)
    }

    fun toast(message: Any?) =
        throw UnsupportedOperationException("Source toast UI host is not connected")

    fun longToast(message: Any?) =
        throw UnsupportedOperationException("Source long-toast UI host is not connected")

    fun openUrl(url: String, mimeType: String?) =
        throw UnsupportedOperationException("Source URL-opening UI host is not connected")

    fun showBrowser(url: String, html: String?, preloadJs: String?, config: String?) =
        throw UnsupportedOperationException("Source browser UI host is not connected")

    fun getReadBookConfig(): String =
        throw UnsupportedOperationException("Reader configuration host is not connected")

    fun getReadBookConfigMap(): Map<String, Any> =
        throw UnsupportedOperationException("Reader configuration host is not connected")

    fun getThemeMode(): String =
        throw UnsupportedOperationException("Theme configuration host is not connected")

    fun getThemeConfig(): String =
        throw UnsupportedOperationException("Theme configuration host is not connected")

    fun getThemeConfigMap(): Map<String, Any?> =
        throw UnsupportedOperationException("Theme configuration host is not connected")
}

object UnavailableRhinoSourceHostCapabilities : RhinoSourceHostCapabilities
