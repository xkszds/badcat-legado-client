package io.legado.app.help.source

import android.webkit.JavascriptInterface
import com.script.rhino.runScriptWithContext
import io.legado.app.data.entities.BaseSource
import io.legado.app.model.BatchContentContext
import io.legado.app.help.config.AppConfig
import io.legado.app.model.VideoPlay
import kotlin.coroutines.CoroutineContext

/**
 * A source-scoped BaseSource view that carries the caller's navigation policy
 * across WebView/Rhino thread handoffs without losing BaseSource.getSource() identity.
 */
internal class SourceNavigationBoundBaseSource(
    private val original: BaseSource,
    private val navigationContext: CoroutineContext,
    private val batchContextProvider: (() -> BatchContentContext?)? = null,
) : BaseSource by original {

    private fun allowed(): Boolean =
        !shouldSuppressSourceNavigation(AppConfig.blockSourceNavigation, navigationContext)

    override fun getSource(): BaseSource = this

    override fun getSourceNavigationContext(): CoroutineContext = navigationContext

    override fun getBatchContext(): BatchContentContext? =
        batchContextProvider?.invoke() ?: original.getBatchContext()

    @JavascriptInterface
    override fun login() = runScriptWithContext(navigationContext) { original.login() }

    @JavascriptInterface
    override fun openVideoPlayer(url: String, title: String) =
        openVideoPlayer(url, title, VideoPlay.defaultFloatWindow)

    @JavascriptInterface
    override fun openVideoPlayer(url: String, title: String, isFloat: Boolean) {
        if (allowed()) original.openVideoPlayer(url, title, isFloat)
    }

    @JavascriptInterface
    override fun openUrl(url: String) = openUrl(url, null)

    @JavascriptInterface
    override fun openUrl(url: String, mimeType: String?) {
        if (allowed()) original.openUrl(url, mimeType)
    }
}

/** WebView calls its Java bridge on a different thread from the rule's Rhino context. */
internal fun BaseSource.withSourceNavigationContext(
    context: CoroutineContext,
    batchContextProvider: (() -> BatchContentContext?)? = null,
): BaseSource {
    if (context[SuppressSourceNavigation] == null && batchContextProvider == null) return this
    return SourceNavigationBoundBaseSource(this, context, batchContextProvider)
}
