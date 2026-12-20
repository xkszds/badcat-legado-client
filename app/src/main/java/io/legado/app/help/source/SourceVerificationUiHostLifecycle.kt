package io.legado.app.help.source

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.webkit.CookieManager as WebCookieManager
import app.badcat.client.runtime.cookieStoreKeyForUrl
import com.script.rhino.runScriptWithContext
import io.legado.app.data.entities.BaseSource
import io.legado.app.help.http.CookieManager
import io.legado.app.help.http.CookieStore
import java.util.WeakHashMap

/**
 * Installs a verification/browser launcher only while an app Activity is resumed.
 * The actual WebView and result UI live in SourceVerificationActivity.
 */
internal class SourceVerificationUiHostLifecycle : Application.ActivityLifecycleCallbacks {
    private val hosts = WeakHashMap<Activity, SourceVerificationUiHost>()

    override fun onActivityResumed(activity: Activity) {
        val host = ActivitySourceVerificationUiHost(activity)
        synchronized(hosts) { hosts[activity] = host }
        SourceVerificationUiHostRegistry.install(host)
    }

    override fun onActivityPaused(activity: Activity) {
        clearHost(activity)
    }

    override fun onActivityDestroyed(activity: Activity) {
        clearHost(activity)
    }

    private fun clearHost(activity: Activity) {
        val host = synchronized(hosts) { hosts.remove(activity) } ?: return
        SourceVerificationUiHostRegistry.clear(host)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: android.os.Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: android.os.Bundle) = Unit
}

private class ActivitySourceVerificationUiHost(
    private val activity: Activity,
) : SourceVerificationUiHost {

    override fun openVerificationCode(
        source: BaseSource,
        imageUrl: String,
        verificationResultKey: String,
    ) {
        launch(
            SourceVerificationActivity.intent(
                activity = activity,
                mode = SourceVerificationActivity.MODE_IMAGE,
                url = imageUrl,
                title = "请输入验证码",
                headers = sourceHeaders(source, imageUrl),
                verificationResultKey = verificationResultKey,
            ),
        )
    }

    override fun openBrowser(
        source: BaseSource,
        url: String,
        title: String,
        saveResult: Boolean,
        refetchAfterSuccess: Boolean,
        html: String?,
        verificationResultKey: String?,
    ) {
        launch(
            SourceVerificationActivity.intent(
                activity = activity,
                mode = SourceVerificationActivity.MODE_BROWSER,
                url = url,
                title = title,
                headers = sourceHeaders(source, url),
                html = html,
                saveResult = saveResult,
                refetchAfterSuccess = refetchAfterSuccess,
                verificationResultKey = verificationResultKey,
            ),
        )
    }

    override fun showBrowser(
        source: BaseSource,
        url: String,
        html: String?,
        preloadJs: String?,
        config: String?,
    ) {
        launch(
            SourceVerificationActivity.intent(
                activity = activity,
                mode = SourceVerificationActivity.MODE_BROWSER,
                url = url,
                title = source.getTag(),
                headers = sourceHeaders(source, url),
                html = html,
                preloadJs = preloadJs,
                config = config,
            ),
        )
    }

    private fun sourceHeaders(source: BaseSource, url: String): Map<String, String> {
        val headers = runScriptWithContext(source.getSourceNavigationContext()) {
            source.getHeaderMap(true)
        }.toMutableMap()
        val storedCookie = CookieStore.getCookie(cookieStoreKeyForUrl(url))
        if (!storedCookie.isNullOrBlank()) {
            val key = headers.keys.firstOrNull { it.equals("Cookie", ignoreCase = true) }
            val merged = CookieManager.mergeCookies(storedCookie, key?.let(headers::get))
            if (!merged.isNullOrBlank()) {
                headers.keys.filter { it.equals("Cookie", ignoreCase = true) }.forEach(headers::remove)
                headers["Cookie"] = merged
            }
        }
        return headers.toMap()
    }

    private fun launch(intent: Intent) {
        activity.runOnUiThread {
            if (!activity.isFinishing && !activity.isDestroyed) activity.startActivity(intent)
        }
    }
}
