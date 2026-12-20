package app.badcat.client.runtime

import io.legado.app.model.BatchContentContext
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import io.legado.app.help.source.withSourceNavigationContext
import io.legado.app.help.source.getSourceType

/**
 * Explicit UI/reader capabilities required by the pinned JsExtensions ABI.
 *
 * UI/reader methods fail closed. Non-UI configuration defaults mirror pinned upstream; Android
 * host code may implement only capabilities it can actually own. A missing Activity, reader
 * lifecycle or batch context must never look successful.
 */
interface RhinoSourceHostCapabilities {
    /** Pinned AppConfig.threadCount default; hosts may supply their configured worker count. */
    fun threadCount(): Int = 32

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

    fun currentBatchContext(): BatchContentContext? = null

    fun refreshExplore(): Unit =
        throw UnsupportedOperationException("Explore-kind cache invalidation host is not connected")

    fun refreshBookInfo(): Unit =
        throw UnsupportedOperationException("Reader book-info refresh is not connected")

    fun refreshBookToc(): Unit =
        throw UnsupportedOperationException("Reader TOC refresh is not connected")

    fun refreshContent(): Unit =
        throw UnsupportedOperationException("Reader content refresh is not connected")

    fun webView(html: String?, url: String?, js: String?, cacheFirst: Boolean): String? =
        throw UnsupportedOperationException("Source WebView host is not connected")

    fun webView(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        html: String?,
        url: String?,
        js: String?,
        cacheFirst: Boolean,
    ): String? = webView(html, url, js, cacheFirst)

    fun webViewGetSource(
        html: String?,
        url: String?,
        js: String?,
        sourceRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? = throw UnsupportedOperationException("Source WebView extraction host is not connected")

    fun webViewGetSource(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        html: String?,
        url: String?,
        js: String?,
        sourceRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? = webViewGetSource(html, url, js, sourceRegex, cacheFirst, delayTime)

    fun webViewGetOverrideUrl(
        html: String?,
        url: String?,
        js: String?,
        overrideUrlRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? = throw UnsupportedOperationException("Source WebView navigation host is not connected")

    fun webViewGetOverrideUrl(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        html: String?,
        url: String?,
        js: String?,
        overrideUrlRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? = webViewGetOverrideUrl(html, url, js, overrideUrlRegex, cacheFirst, delayTime)

    fun openVideoPlayer(url: String, title: String): Unit =
        throw UnsupportedOperationException("Source video player host is not connected")

    fun openVideoPlayer(url: String, title: String, isFloat: Boolean): Unit =
        throw UnsupportedOperationException("Source video player host is not connected")

    fun openVideoPlayer(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        title: String,
        isFloat: Boolean,
    ): Unit = openVideoPlayer(url, title, isFloat)

    fun startBrowser(url: String, title: String, html: String?): Unit =
        throw UnsupportedOperationException("Source verification browser host is not connected")

    fun startBrowser(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        title: String,
        html: String?,
    ): Unit = startBrowser(url, title, html)

    fun startBrowserAwait(
        url: String,
        title: String,
        refetchAfterSuccess: Boolean,
        html: String?,
    ): RhinoSourceHttpResponse =
        throw UnsupportedOperationException("Source verification wait host is not connected")

    fun startBrowserAwait(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        title: String,
        refetchAfterSuccess: Boolean,
        html: String?,
    ): RhinoSourceHttpResponse = startBrowserAwait(url, title, refetchAfterSuccess, html)

    fun getVerificationCode(imageUrl: String): String =
        throw UnsupportedOperationException("Verification-code UI host is not connected")

    fun getVerificationCode(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        imageUrl: String,
    ): String = getVerificationCode(imageUrl)

    fun log(message: String) {
        java.util.logging.Logger.getLogger("LegadoSource").info(message)
    }

    fun toast(message: Any?): Unit =
        throw UnsupportedOperationException("Source toast UI host is not connected")

    fun longToast(message: Any?): Unit =
        throw UnsupportedOperationException("Source long-toast UI host is not connected")

    fun openUrl(url: String, mimeType: String?): Unit =
        throw UnsupportedOperationException("Source URL-opening UI host is not connected")

    fun openUrl(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        mimeType: String?,
    ): Unit = openUrl(url, mimeType)

    fun showBrowser(url: String, html: String?, preloadJs: String?, config: String?): Unit =
        throw UnsupportedOperationException("Source browser UI host is not connected")

    fun showBrowser(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        html: String?,
        preloadJs: String?,
        config: String?,
    ): Unit = showBrowser(url, html, preloadJs, config)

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


/** Reads the pinned Legado AppConfig.threadCount preference. */
class SharedPreferencesRhinoSourceHostCapabilities(
    context: android.content.Context,
) : RhinoSourceHostCapabilities {
    private val appContext = context.applicationContext
    init {
        io.legado.app.constant.AppConst.install(appContext)
        io.legado.app.help.config.AppConfig.install(appContext)
    }
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    override fun threadCount(): Int = io.legado.app.help.config.AppConfig.threadCount

    override fun openVideoPlayer(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        title: String,
        isFloat: Boolean,
    ) {
        val source = sourceForWebView(sourceId, sourceRawJson, navigationContext)
        io.legado.app.help.source.SourceHelp.openVideoPlayer(source, url, title, isFloat)
    }


    /**
     * Explore-kind results are not cached by the current Badcat Explore service.
     * Clearing that absent cache is therefore a successful no-op, while the
     * SourceLoginSession layer retains the pinned background-thread guard.
     */
    override fun refreshExplore() = Unit

    /**
     * Match the pinned JsExtensions reader refresh helpers: publish the same EventBus events
     * with a true payload rather than leaving the production host fail-closed.
     */
    override fun refreshBookInfo() {
        io.legado.app.constant.EventBus.post(io.legado.app.constant.EventBus.REFRESH_BOOK_INFO, true)
    }

    override fun refreshBookToc() {
        io.legado.app.constant.EventBus.post(io.legado.app.constant.EventBus.REFRESH_BOOK_TOC, true)
    }

    override fun refreshContent() {
        io.legado.app.constant.EventBus.post(io.legado.app.constant.EventBus.REFRESH_BOOK_CONTENT, true)
    }

    private fun sourceForWebView(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
    ): io.legado.app.data.entities.BaseSource {
        val rawJson = sourceRawJson?.takeIf(String::isNotBlank)
            ?: throw io.legado.app.exception.NoStackTraceException(
                "WebView requires retained BookSource JSON",
            )
        val materialized = try {
            io.legado.app.utils.GSON.fromJson(
                rawJson,
                io.legado.app.data.entities.BookSource::class.java,
            )
        } catch (error: Exception) {
            throw io.legado.app.exception.NoStackTraceException(
                "WebView BookSource materialization failed: ${error.localizedMessage}",
            )
        } ?: throw io.legado.app.exception.NoStackTraceException(
            "WebView BookSource JSON decoded to null",
        )
        if (materialized.getKey() != sourceId) {
            throw io.legado.app.exception.NoStackTraceException(
                "WebView BookSource identity does not match the active source",
            )
        }
        return materialized.withSourceNavigationContext(navigationContext)
    }

    override fun startBrowser(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        title: String,
        html: String?,
    ) {
        val source = sourceForWebView(sourceId, sourceRawJson, navigationContext)
        io.legado.app.help.source.SourceVerificationHelp.startBrowser(
            source, url, title, html = html,
        )
    }

    override fun startBrowserAwait(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        title: String,
        refetchAfterSuccess: Boolean,
        html: String?,
    ): RhinoSourceHttpResponse {
        val source = sourceForWebView(sourceId, sourceRawJson, navigationContext)
        return when (val result = io.legado.app.help.source.SourceVerificationHelp.getVerificationResult(
            source, url, title, true, refetchAfterSuccess, html, navigationContext,
        )) {
            is io.legado.app.help.source.VerificationResult.Response ->
                RhinoSourceHttpResponse(result.value.first.ifEmpty { url }, result.value.second)
            io.legado.app.help.source.VerificationResult.Refetch ->
                runBlocking(navigationContext + Dispatchers.IO) {
                    io.legado.app.model.webBook.AnalyzeUrl(
                        url,
                        source = source,
                        coroutineContext = navigationContext,
                    ).getStrResponse(useWebView = false)
                }
        }
    }

    override fun getVerificationCode(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        imageUrl: String,
    ): String {
        val source = sourceForWebView(sourceId, sourceRawJson, navigationContext)
        return when (val result = io.legado.app.help.source.SourceVerificationHelp.getVerificationResult(
            source, imageUrl, "", false, coroutineContext = navigationContext,
        )) {
            is io.legado.app.help.source.VerificationResult.Response -> result.value.second
            io.legado.app.help.source.VerificationResult.Refetch ->
                throw io.legado.app.exception.NoStackTraceException("Verification-code response cannot be refetched")
        }
    }

    override fun showBrowser(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        html: String?,
        preloadJs: String?,
        config: String?,
    ) {
        val source = sourceForWebView(sourceId, sourceRawJson, navigationContext)
        io.legado.app.help.source.SourceVerificationUiHostRegistry.requireHost()
            .showBrowser(source, url, html, preloadJs, config)
    }

    private fun runSourceWebView(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        html: String?,
        url: String?,
        js: String?,
        cacheFirst: Boolean,
        sourceRegex: String? = null,
        overrideUrlRegex: String? = null,
        delayTime: Long = 0L,
    ): String? = runBlocking(navigationContext + Dispatchers.IO) {
        val source = sourceForWebView(sourceId, sourceRawJson, navigationContext)
        io.legado.app.help.http.BackstageWebView(
            url = url,
            html = html,
            tag = sourceId,
            headerMap = source.getHeaderMap(true),
            sourceRegex = sourceRegex,
            overrideUrlRegex = overrideUrlRegex,
            javaScript = js,
            delayTime = delayTime,
            cacheFirst = cacheFirst,
        ).getStrResponse().body
    }

    override fun webView(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        html: String?,
        url: String?,
        js: String?,
        cacheFirst: Boolean,
    ): String? = runSourceWebView(
        sourceId, sourceRawJson, navigationContext, html, url, js, cacheFirst,
    )

    override fun webViewGetSource(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        html: String?,
        url: String?,
        js: String?,
        sourceRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? = runSourceWebView(
        sourceId, sourceRawJson, navigationContext, html, url, js, cacheFirst,
        sourceRegex = sourceRegex,
        delayTime = delayTime,
    )

    override fun webViewGetOverrideUrl(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        html: String?,
        url: String?,
        js: String?,
        overrideUrlRegex: String,
        cacheFirst: Boolean,
        delayTime: Long,
    ): String? = runSourceWebView(
        sourceId, sourceRawJson, navigationContext, html, url, js, cacheFirst,
        overrideUrlRegex = overrideUrlRegex,
        delayTime = delayTime,
    )

    /**
     * The current Badcat appearance selector supports explicit light and dark modes only.
     * Map those persisted modes to the corresponding pinned Legado AppConfig values.
     */
    /** Match pinned JsExtensions.getThemeMode(): AppConfig.themeMode ?: "0". */
    override fun getReadBookConfig(): String =
        io.legado.app.utils.GSON.toJson(io.legado.app.help.config.ReadBookConfig.durConfig)

    override fun getReadBookConfigMap(): Map<String, Any> =
        io.legado.app.help.config.ReadBookConfig.durConfig.toMap()

    override fun getThemeMode(): String =
        io.legado.app.help.config.AppConfig.themeMode ?: "0"

    override fun getThemeConfig(): String =
        io.legado.app.utils.GSON.toJson(io.legado.app.help.config.ThemeConfig.getDurConfig(appContext))

    override fun getThemeConfigMap(): Map<String, Any?> =
        io.legado.app.help.config.ThemeConfig.getDurConfig(appContext).toMap()

    override fun toast(message: Any?) {
        showToast(message, android.widget.Toast.LENGTH_SHORT)
    }

    override fun longToast(message: Any?) {
        showToast(message, android.widget.Toast.LENGTH_LONG)
    }

    override fun log(message: String) {
        LegadoSourceLogBuffer.put(message)
        android.util.Log.i("LegadoSource", message)
    }

    override fun openUrl(url: String, mimeType: String?) =
        launchOpenUrl(url, mimeType, null, null, io.legado.app.constant.SourceType.book)

    override fun openUrl(
        sourceId: String,
        sourceRawJson: String?,
        navigationContext: CoroutineContext,
        url: String,
        mimeType: String?,
    ) {
        val source = runCatching {
            sourceForWebView(sourceId, sourceRawJson, navigationContext)
        }.getOrNull()
        launchOpenUrl(
            url = url,
            mimeType = mimeType,
            sourceOrigin = sourceId,
            sourceName = source?.getTag(),
            sourceType = source?.getSourceType() ?: io.legado.app.constant.SourceType.book,
        )
    }

    private fun launchOpenUrl(
        url: String,
        mimeType: String?,
        sourceOrigin: String?,
        sourceName: String?,
        sourceType: Int,
    ) {
        if (app.badcat.client.SourceExternalUrlPolicy.isPinnedOnlineImportUri(url)) {
            appContext.startActivity(
                android.content.Intent(
                    appContext,
                    io.legado.app.ui.association.OnLineImportActivity::class.java,
                )
                    .setData(android.net.Uri.parse(url))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        appContext.startActivity(
            android.content.Intent(appContext, app.badcat.client.SourceOpenUrlConfirmActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(app.badcat.client.SourceOpenUrlConfirmActivity.EXTRA_URL, url)
                .putExtra(app.badcat.client.SourceOpenUrlConfirmActivity.EXTRA_MIME_TYPE, mimeType)
                .putExtra("uri", url)
                .putExtra("mimeType", mimeType)
                .putExtra(app.badcat.client.SourceOpenUrlConfirmActivity.EXTRA_SOURCE_ORIGIN, sourceOrigin)
                .putExtra(app.badcat.client.SourceOpenUrlConfirmActivity.EXTRA_SOURCE_NAME, sourceName)
                .putExtra(app.badcat.client.SourceOpenUrlConfirmActivity.EXTRA_SOURCE_TYPE, sourceType)
                .putExtra("sourceOrigin", sourceOrigin)
                .putExtra("sourceName", sourceName)
                .putExtra("sourceType", sourceType),
        )
    }

    private fun showToast(message: Any?, duration: Int) {
        mainHandler.post {
            android.widget.Toast.makeText(appContext, message?.toString().orEmpty(), duration).show()
        }
    }
}

/**
 * Small in-process source debug log buffer matching the pinned AppLog retention window.
 * UI/EventBus delivery remains a separate host integration.
 */
object LegadoSourceLogBuffer {
    private const val MAX_ENTRIES = 100
    private val entries = java.util.ArrayDeque<String>()

    @Synchronized
    fun put(message: String) {
        entries.addLast(message)
        while (entries.size > MAX_ENTRIES) entries.removeFirst()
    }

    @Synchronized
    fun snapshot(): List<String> = entries.toList()

    @Synchronized
    fun clear() {
        entries.clear()
    }
}

object UnavailableRhinoSourceHostCapabilities : RhinoSourceHostCapabilities
