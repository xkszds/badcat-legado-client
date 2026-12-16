package io.legado.app.help.config

import android.content.Context
import app.badcat.client.runtime.SharedPreferencesSourceHttpSettings

object AppConfig {
    @Volatile private var appContext: Context? = null
    internal fun install(context: Context) { appContext = context.applicationContext }
    internal fun applicationContextOrNull(): Context? = appContext
    private fun context(): Context = checkNotNull(appContext) { "Legado AppConfig host is not initialized" }
    private fun appPreferences() = context().getSharedPreferences("badcat_app_config", Context.MODE_PRIVATE)

    val threadCount: Int get() = SharedPreferencesSourceHttpSettings(context()).threadCount()
    val userAgent: String get() = SharedPreferencesSourceHttpSettings(context()).userAgent()

    var blockSourceNavigation: Boolean
        get() = appPreferences().getBoolean("blockSourceNavigation", false)
        set(value) { appPreferences().edit().putBoolean("blockSourceNavigation", value).apply() }

    val themeMode: String?
        get() = when (context().getSharedPreferences("badcat_appearance", Context.MODE_PRIVATE)
            .getString("appearance_mode", "light")) {
            "light" -> "1"
            "dark" -> "2"
            else -> "0"
        }

    val recordLog: Boolean get() = appPreferences().getBoolean("recordLog", false)
}
