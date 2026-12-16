package app.badcat.client.runtime

import android.content.Context

/**
 * App-wide HTTP preferences that mirror the pinned Legado AppConfig userAgent setting.
 *
 * The default string is derived from the pinned upstream CronetMainVersion at
 * 330e606c (152.0.0.0). A future settings screen can edit this store without
 * changing source-specific header precedence.
 */
class SharedPreferencesSourceHttpSettings(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun userAgent(): String =
        preferences.getString(USER_AGENT_KEY, null)?.takeIf { it.isNotBlank() }
            ?: DEFAULT_USER_AGENT

    fun setUserAgent(value: String) {
        preferences.edit().putString(USER_AGENT_KEY, value).apply()
    }

    fun threadCount(): Int =
        preferences.getInt(THREAD_COUNT_KEY, DEFAULT_THREAD_COUNT)

    fun setThreadCount(value: Int) {
        preferences.edit().putInt(THREAD_COUNT_KEY, value).apply()
    }

    fun loadCoverOnlyWifi(): Boolean =
        preferences.getBoolean(LOAD_COVER_ONLY_WIFI_KEY, false)

    fun setLoadCoverOnlyWifi(value: Boolean) {
        preferences.edit().putBoolean(LOAD_COVER_ONLY_WIFI_KEY, value).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "legado_http_settings"
        private const val USER_AGENT_KEY = "userAgent"
        private const val THREAD_COUNT_KEY = "threadCount"
        private const val LOAD_COVER_ONLY_WIFI_KEY = "loadCoverOnlyWifi"
        const val DEFAULT_THREAD_COUNT = 32
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/152.0.0.0 Safari/537.36"
    }
}
