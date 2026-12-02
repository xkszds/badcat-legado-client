package app.badcat.client.runtime

/**
 * Prevents the WebView client from repeatedly re-issuing the same cross-origin
 * main-frame URL after stripping origin-bound credentials.
 *
 * WebView can report the app-issued load again through shouldOverrideUrlLoading.
 * The first observation triggers a sanitized loadUrl; the next observation for
 * that exact URL is allowed to proceed instead of creating a navigation loop.
 */
internal class CrossOriginNavigationReissueGuard {
    private val reissuedUrls = HashSet<String>()

    fun shouldReissue(targetUrl: String): Boolean = reissuedUrls.add(targetUrl)
}
