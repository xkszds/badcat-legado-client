package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedPreferencesSourceHttpSettingsTest {
    @Test
    fun threadCountUsesPinnedDefaultAndPersistsConfiguredWorkerCount() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("legado_http_settings", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        try {
            val settings = SharedPreferencesSourceHttpSettings(context)
            val host = SharedPreferencesRhinoSourceHostCapabilities(context)
            assertEquals(32, settings.threadCount())
            assertEquals(32, host.threadCount())

            settings.setThreadCount(7)
            assertEquals(7, settings.threadCount())
            assertEquals(7, host.threadCount())
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun refreshExploreSucceedsWhenHostHasNoExploreKindsCache() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = SharedPreferencesRhinoSourceHostCapabilities(context)

        // SourceLoginSession owns the upstream background-thread check. The production
        // host has no Explore-kind cache, so invalidation itself is intentionally a no-op.
        host.refreshExplore()
    }

    @Test
    fun themeModeMapsSupportedAppearanceModesToPinnedLegadoValues() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("badcat_appearance", Context.MODE_PRIVATE)
        val original = preferences.getString("appearance_mode", null)
        try {
            val host = SharedPreferencesRhinoSourceHostCapabilities(context)
            preferences.edit().putString("appearance_mode", "light").commit()
            assertEquals("1", host.getThemeMode())
            preferences.edit().putString("appearance_mode", "dark").commit()
            assertEquals("2", host.getThemeMode())
        } finally {
            val editor = preferences.edit()
            if (original == null) editor.remove("appearance_mode") else editor.putString("appearance_mode", original)
            editor.commit()
        }
    }

    @Test
    fun userAgentUsesPinnedUpstreamDefaultAndPersistsCustomValue() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("legado_http_settings", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        try {
            val settings = SharedPreferencesSourceHttpSettings(context)
            assertEquals(SharedPreferencesSourceHttpSettings.DEFAULT_USER_AGENT, settings.userAgent())

            settings.setUserAgent("Custom-Legado-UA")
            assertEquals("Custom-Legado-UA", settings.userAgent())

            settings.setUserAgent("")
            assertEquals(SharedPreferencesSourceHttpSettings.DEFAULT_USER_AGENT, settings.userAgent())
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
