package app.badcat.client

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import app.badcat.client.runtime.BadcatReadingEngineFactory
import app.badcat.client.runtime.BadcatPpRuleCatalogStore
import app.badcat.engine.EngineResult
import io.legado.app.constant.AppConst
import io.legado.app.constant.AppLog
import io.legado.app.help.book.BookHelp
import io.legado.app.help.config.AppConfig
import io.legado.app.help.source.SourceVerificationUiHostLifecycle
import io.legado.app.model.AutoTask
import io.legado.app.service.AutoTaskScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Serializes the factory installation required before AutoTask legacy-cache migration
 * and JobService execution. Both normal startup and a cold JobService start share it.
 */
object BadcatRuntimeBootstrap {
    private val lock = Any()

    @Volatile private var ready = false
    @Volatile private var installedFactory: BadcatReadingEngineFactory? = null

    fun isReady(): Boolean = ready

    /** One process-owned Android host composition root for all source operations. */
    fun factory(context: Context): BadcatReadingEngineFactory {
        installedFactory?.let {
            // Re-enter the factory's owner-binding path before exposing cached host services.
            it.create()
            return it
        }
        return synchronized(lock) {
            installedFactory?.also { it.create() } ?: run {
                val appContext = context.applicationContext
                AppConst.install(appContext)
                AppConfig.install(appContext)
                BadcatReadingEngineFactory(appContext).also { factory ->
                    factory.create()
                    installedFactory = factory
                    ready = true
                }
            }
        }
    }

    fun engine(context: Context): app.badcat.engine.ReadingEngine =
        factory(context).create()

    suspend fun ensure(context: Context) {
        factory(context)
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
                runCatching { BookHelp.clearInvalidEpubCache() }
                    .onFailure { AppLog.put("EPUB archive cache cleanup failed", it) }
                when (val catalog = BadcatPpRuleCatalogStore.load(applicationContext)) {
                    is EngineResult.Success -> AppLog.put(
                        "Badcat offline PPRule catalog loaded: ${catalog.value.itemCount} hosts",
                    )
                    is EngineResult.Failure -> AppLog.put(
                        "Badcat offline PPRule catalog is unavailable",
                        IllegalStateException(catalog.message, catalog.cause),
                    )
                }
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
            packageManager.getApplicationLabel(applicationInfo).toString(),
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
