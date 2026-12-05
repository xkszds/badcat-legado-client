package app.badcat.client

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicReference

/**
 * Tracks only the currently resumed Activity for UI requests initiated by
 * source scripts. The reference is weak and is cleared on pause/destroy;
 * application Context is never promoted into a window token.
 */
class BadcatApplication : Application(), Application.ActivityLifecycleCallbacks {
    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityResumed(activity: Activity) {
        resumedActivity.set(WeakReference(activity))
    }

    override fun onActivityPaused(activity: Activity) {
        if (resumedActivity.get()?.get() === activity) resumedActivity.set(null)
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (resumedActivity.get()?.get() === activity) resumedActivity.set(null)
    }

    override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit

    companion object {
        private val resumedActivity = AtomicReference<WeakReference<Activity>?>(null)

        fun currentResumedActivity(): Activity? =
            resumedActivity.get()?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
    }
}
