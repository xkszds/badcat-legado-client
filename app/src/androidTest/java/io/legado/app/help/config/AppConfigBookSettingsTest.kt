package io.legado.app.help.config

import android.content.Context
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PreferKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppConfigBookSettingsTest {
    @Test
    fun bookSettingsUsePinnedDefaultPreferenceKeysAndDefaults() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val keys = listOf(
            PreferKey.replaceEnableDefault,
            PreferKey.audioSkipOpenCredits,
            PreferKey.audioSkipCloseCredits,
        )
        val previous = preferences.all.filterKeys { it in keys }
        try {
            preferences.edit().apply {
                keys.forEach { remove(it) }
            }.commit()
            AppConfig.install(context)

            assertTrue(AppConfig.replaceEnableDefault)
            assertEquals(0, AppConfig.audioSkipOpenCredits)
            assertEquals(0, AppConfig.audioSkipCloseCredits)

            AppConfig.audioSkipOpenCredits = 17
            AppConfig.audioSkipCloseCredits = 23
            assertEquals(17, AppConfig.audioSkipOpenCredits)
            assertEquals(23, AppConfig.audioSkipCloseCredits)

            AppConfig.audioSkipOpenCredits = -1
            AppConfig.audioSkipCloseCredits = -1
            assertEquals(0, AppConfig.audioSkipOpenCredits)
            assertEquals(0, AppConfig.audioSkipCloseCredits)
        } finally {
            preferences.edit().apply {
                keys.forEach { remove(it) }
                previous.forEach { (key, value) ->
                    when (value) {
                        is Boolean -> putBoolean(key, value)
                        is Int -> putInt(key, value)
                        is Long -> putLong(key, value)
                        is Float -> putFloat(key, value)
                        is String -> putString(key, value)
                        is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
                    }
                }
            }.commit()
        }
    }
}
