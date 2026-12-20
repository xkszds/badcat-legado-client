package app.badcat.client.runtime

import android.content.Context
import android.content.SharedPreferences

/**
 * Legacy HTTP preferences retained as a one-time migration source.
 *
 * Runtime AppConfig values now use the pinned Legado default preference store;
 * this file remains readable so settings created by earlier Badcat builds are preserved.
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

    fun migrateTo(
        defaultPreferences: SharedPreferences,
        userAgentKey: String,
        threadCountKey: String,
    ) {
        val editor = defaultPreferences.edit()
        var changed = false
        if (!defaultPreferences.contains(threadCountKey) && preferences.contains(THREAD_COUNT_KEY)) {
            editor.putInt(threadCountKey, threadCount())
            changed = true
        }
        val legacyUserAgent = preferences.getString(USER_AGENT_KEY, null)?.takeIf { it.isNotBlank() }
        if (!defaultPreferences.contains(userAgentKey) && legacyUserAgent != null) {
            editor.putString(userAgentKey, legacyUserAgent)
            changed = true
        }
        if (changed) editor.apply()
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
