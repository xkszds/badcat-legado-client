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
