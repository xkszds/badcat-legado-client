package io.legado.app.help.source

import android.app.Activity
import android.app.Application
import androidx.appcompat.app.AppCompatActivity
import io.legado.app.base.ActivitySourceVerificationUiHost
import io.legado.app.base.BaseActivity
import java.util.WeakHashMap

/**
 * Supplements BaseActivity's pinned verification host for other resumed AppCompatActivity
 * instances without replacing the host already installed by BaseActivity itself.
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
