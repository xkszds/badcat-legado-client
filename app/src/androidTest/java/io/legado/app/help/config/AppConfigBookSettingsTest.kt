package io.legado.app.help.config

import android.content.Context
import android.os.Build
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
            PreferKey.imageRetainNum,
            PreferKey.preDownloadNum,
            PreferKey.tocCountWords,
            PreferKey.chineseConverterType,
            PreferKey.adaptSpecialStyle,
            PreferKey.manualReplaceRule,
            PreferKey.readBarStyleFollowPage,
            PreferKey.syncBookProgress,
            PreferKey.enableReadRecord,
            PreferKey.readAloudFollowManualPage,
            PreferKey.paragraphReadMode,
            PreferKey.optimizeRender,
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
            assertEquals(0, AppConfig.imageRetainNum)
            assertEquals(2, AppConfig.preDownloadNum)
            assertTrue(AppConfig.tocCountWords)
            assertEquals(0, AppConfig.chineseConverterType)
            assertTrue(AppConfig.adaptSpecialStyle)
            assertEquals(false, AppConfig.manualReplaceRule)
            assertEquals(false, AppConfig.readBarStyleFollowPage)
            assertTrue(AppConfig.syncBookProgress)
            assertTrue(AppConfig.enableReadRecord)
            assertEquals(false, AppConfig.readAloudFollowManualPage)
            assertEquals(false, AppConfig.paragraphReadMode)
            assertEquals(false, AppConfig.optimizeRender)

            preferences.edit().putBoolean(PreferKey.optimizeRender, true).commit()
            assertEquals(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N, AppConfig.optimizeRender)

            AppConfig.manualReplaceRule = true
            AppConfig.readBarStyleFollowPage = true
            AppConfig.enableReadRecord = false
            preferences.edit()
                .putBoolean(PreferKey.syncBookProgress, false)
                .putBoolean(PreferKey.readAloudFollowManualPage, true)
                .putBoolean(PreferKey.paragraphReadMode, true)
                .commit()
            assertTrue(AppConfig.manualReplaceRule)
            assertTrue(AppConfig.readBarStyleFollowPage)
            assertEquals(false, AppConfig.enableReadRecord)
            assertEquals(false, AppConfig.syncBookProgress)
            assertTrue(AppConfig.readAloudFollowManualPage)
            assertTrue(AppConfig.paragraphReadMode)

            AppConfig.imageRetainNum = 4
            AppConfig.preDownloadNum = 7
            AppConfig.tocCountWords = false
            AppConfig.chineseConverterType = 2
            AppConfig.adaptSpecialStyle = false
            assertEquals(4, AppConfig.imageRetainNum)
            assertEquals(7, AppConfig.preDownloadNum)
            assertEquals(false, AppConfig.tocCountWords)
            assertEquals(2, AppConfig.chineseConverterType)
            assertEquals(false, AppConfig.adaptSpecialStyle)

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
