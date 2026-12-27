package app.badcat.client.runtime

import android.content.Context
import android.webkit.WebView
import app.badcat.client.ReaderCssDocument

/**
 * Owns construction and version-fenced loading of the script-free HTML compatibility document.
 *
 * It does not decide when Canvas falls back, restore DOM anchors, or run purification callbacks.
 */
internal class LegacyReaderDocumentAdapter(
    private val context: Context,
    private val webView: WebView,
) {
    private val loadState = LegacyReaderDocumentLoadState()

    fun isLoaded(documentVersion: Long): Boolean = loadState.isLoaded(documentVersion)

    fun invalidate() = loadState.invalidate()

    fun loadIfNeeded(request: LegacyReaderDocumentRequest): Boolean {
        if (!loadState.shouldLoad(request.documentVersion)) return false

        val html = ReaderCssDocument.build(
            context = context,
            text = request.text,
            textSizeSp = request.textSizeSp,
            lineSpacing = request.lineSpacing,
            background = request.background,
            foreground = request.foreground,
            bookTitle = request.bookTitle,
            chapterTitle = request.chapterTitle,
            bodyMarkup = request.bodyMarkup,
            chapterTitleMarkup = request.chapterTitleMarkup,
            paragraphIndentHandled = request.paragraphIndentHandled,
            documentBaseUrl = request.documentBaseUrl,
        )
        webView.loadDataWithBaseURL(request.baseUrl, html, "text/html", "UTF-8", null)
        loadState.markLoaded(request.documentVersion)
        return true
    }
}

internal data class LegacyReaderDocumentRequest(
    val documentVersion: Long,
    val baseUrl: String,
    val text: String,
    val textSizeSp: Float,
    val lineSpacing: Float,
    val background: Int,
    val foreground: Int,
    val bookTitle: String,
    val chapterTitle: String,
    val bodyMarkup: String?,
    val chapterTitleMarkup: String?,
    val paragraphIndentHandled: Boolean,
    val documentBaseUrl: String? = null,
)

/** JVM-testable owner for the compatibility document's loaded-version fence. */
internal class LegacyReaderDocumentLoadState {
    private var loadedVersion: Long = -1L

    fun shouldLoad(documentVersion: Long): Boolean = loadedVersion != documentVersion

    fun isLoaded(documentVersion: Long): Boolean = loadedVersion == documentVersion

    fun markLoaded(documentVersion: Long) {
        loadedVersion = documentVersion
    }

    fun invalidate() {
        loadedVersion = -1L
    }
}
