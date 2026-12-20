package io.legado.app.help.source

import android.app.Activity
import android.app.Application
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import io.legado.app.base.ActivitySourceVerificationUiHost
import io.legado.app.base.BaseActivity
import java.util.WeakHashMap

/**
 * Installs a verification/browser launcher only while an app Activity is resumed.
 * The actual WebView and result UI live in SourceVerificationActivity.
 */
internal class SourceVerificationUiHostLifecycle : Application.ActivityLifecycleCallbacks {
    private val hosts = WeakHashMap<Activity, SourceVerificationUiHost>()

    override fun onActivityResumed(activity: Activity) {
        // BaseActivity already owns this registry slot. Do not replace its pinned
        // WebViewActivity/VerificationCodeActivity/BottomWebViewDialog host.
        if (activity is BaseActivity<*>) return
        val appCompatActivity = activity as? AppCompatActivity ?: return
        val host = ActivitySourceVerificationUiHost(appCompatActivity)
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
