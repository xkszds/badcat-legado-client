package app.badcat.client

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import app.badcat.client.runtime.BadcatReadingEngineFactory
import io.legado.app.constant.AppConst
import io.legado.app.constant.AppLog
import io.legado.app.help.config.AppConfig
import io.legado.app.help.source.SourceVerificationUiHostLifecycle
import io.legado.app.model.AutoTask
import io.legado.app.service.AutoTaskScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Serializes the factory installation required before AutoTask legacy-cache migration
 * and JobService execution. Both normal startup and a cold JobService start share it.
 */
object BadcatRuntimeBootstrap {
    private val lock = Mutex()
    @Volatile private var ready = false

    fun isReady(): Boolean = ready

    suspend fun ensure(context: Context) {
        if (ready) return
        lock.withLock {
            if (ready) return
            val appContext = context.applicationContext
            AppConst.install(appContext)
            AppConfig.install(appContext)
            BadcatReadingEngineFactory(appContext).create()
            ready = true
        }
    }
}

class BadcatApplication : Application() {

    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AppConst.install(applicationContext)
        AppConfig.install(applicationContext)
        registerActivityLifecycleCallbacks(SourceVerificationUiHostLifecycle())
        createAutoTaskNotificationChannel()
        startupScope.launch {
            runCatching {
                BadcatRuntimeBootstrap.ensure(applicationContext)
                AutoTask.all()
                AutoTaskScheduler.refresh(applicationContext)
            }.onFailure {
                AppLog.put("Automatic task startup initialization failed", it)
            }
        }
    }

    private fun createAutoTaskNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            AppConst.channelIdWeb,
            getString(R.string.web_service),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }
}
