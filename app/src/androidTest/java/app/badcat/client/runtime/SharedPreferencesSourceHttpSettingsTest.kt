package app.badcat.client.runtime

import android.content.Context
import androidx.preference.PreferenceManager
import io.legado.app.constant.PreferKey
import io.legado.app.help.config.AppConfig
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedPreferencesSourceHttpSettingsTest {
    @Test
    fun threadCountUsesPinnedDefaultPreferencesAndMigratesLegacyValueOnce() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val defaults = PreferenceManager.getDefaultSharedPreferences(context)
        val legacy = context.getSharedPreferences("legado_http_settings", Context.MODE_PRIVATE)
        val hadDefault = defaults.contains(PreferKey.threadCount)
        val oldDefault = defaults.getInt(PreferKey.threadCount, 32)
        val hadLegacy = legacy.contains("threadCount")
        val oldLegacy = legacy.getInt("threadCount", 32)
        try {
            defaults.edit().remove(PreferKey.threadCount).commit()
            legacy.edit().remove("threadCount").commit()
            AppConfig.install(context)
            assertEquals(32, AppConfig.threadCount)

            legacy.edit().putInt("threadCount", 7).commit()
            AppConfig.install(context)
            val host = SharedPreferencesRhinoSourceHostCapabilities(context)
            assertEquals(7, AppConfig.threadCount)
            assertEquals(7, host.threadCount())

            AppConfig.threadCount = 9
            assertEquals(9, defaults.getInt(PreferKey.threadCount, 32))
            assertEquals(9, host.threadCount())
        } finally {
            val defaultEditor = defaults.edit()
            if (hadDefault) defaultEditor.putInt(PreferKey.threadCount, oldDefault)
            else defaultEditor.remove(PreferKey.threadCount)
            defaultEditor.commit()
            val legacyEditor = legacy.edit()
            if (hadLegacy) legacyEditor.putInt("threadCount", oldLegacy)
            else legacyEditor.remove("threadCount")
            legacyEditor.commit()
        }
    }

    @Test
    fun cronetSwitchAndCustomHostMapFollowPinnedDefaultPreferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val oldCronet = preferences.getBoolean(PreferKey.cronet, false)
        val oldHosts = preferences.getString(PreferKey.customHosts, null)
        AppConfig.install(context)
        try {
            preferences.edit()
                .putBoolean(PreferKey.cronet, true)
                .putString(
                    PreferKey.customHosts,
                    """{"single":"203.0.113.10","multiple":["203.0.113.11","203.0.113.12"]}""",
                )
                .commit()

            assertEquals(true, AppConfig.isCronet)
            assertEquals("203.0.113.10", AppConfig.hostMap["single"])
            assertEquals(listOf("203.0.113.11", "203.0.113.12"], AppConfig.hostMap["multiple"])

            // No stale cache: the next request observes changed preferences immediately.
            preferences.edit()
                .putBoolean(PreferKey.cronet, false)
                .putString(PreferKey.customHosts, """{"single":"198.51.100.8"}""")
                .commit()
            assertEquals(false, AppConfig.isCronet)
            assertEquals("198.51.100.8", AppConfig.hostMap["single"])
        } finally {
            val editor = preferences.edit().putBoolean(PreferKey.cronet, oldCronet)
            if (oldHosts == null) editor.remove(PreferKey.customHosts)
            else editor.putString(PreferKey.customHosts, oldHosts)
            editor.commit()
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
    fun readerRefreshMethodsPublishPinnedEventNamesAndPayloads() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val host = SharedPreferencesRhinoSourceHostCapabilities(context)
        val received = mutableListOf<Pair<String, Any?>>()
        val subscriptions = listOf(
            io.legado.app.constant.EventBus.register(io.legado.app.constant.EventBus.REFRESH_BOOK_INFO) {
                received += io.legado.app.constant.EventBus.REFRESH_BOOK_INFO to it
            },
            io.legado.app.constant.EventBus.register(io.legado.app.constant.EventBus.REFRESH_BOOK_TOC) {
                received += io.legado.app.constant.EventBus.REFRESH_BOOK_TOC to it
            },
            io.legado.app.constant.EventBus.register(io.legado.app.constant.EventBus.REFRESH_BOOK_CONTENT) {
                received += io.legado.app.constant.EventBus.REFRESH_BOOK_CONTENT to it
            },
        )
        try {
            host.refreshBookInfo()
            host.refreshBookToc()
            host.refreshContent()
            assertEquals(
                listOf(
                    io.legado.app.constant.EventBus.REFRESH_BOOK_INFO to true,
                    io.legado.app.constant.EventBus.REFRESH_BOOK_TOC to true,
                    io.legado.app.constant.EventBus.REFRESH_BOOK_CONTENT to true,
                ),
                received,
            )
        } finally {
            subscriptions.forEach(AutoCloseable::close)
        }
    }

    @Test
    fun twoArgumentVideoPlayerUsesConfiguredDefaultFloatWindow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SharedPreferencesRhinoSourceHostCapabilities(context)
        val preferences = context.getSharedPreferences("video_config", Context.MODE_PRIVATE)
        val original = preferences.getBoolean("defaultFloatWindow", false)
        val appPreferences = context.getSharedPreferences("badcat_app_config", Context.MODE_PRIVATE)
        val originalBlock = appPreferences.getBoolean("blockSourceNavigation", false)
        try {
            preferences.edit().putBoolean("defaultFloatWindow", true).commit()
            appPreferences.edit().putBoolean("blockSourceNavigation", false).commit()
            var floatWindow: Boolean? = null
            val capabilities = object : RhinoSourceHostCapabilities {
                override fun openVideoPlayer(url: String, title: String, isFloat: Boolean) {
                    floatWindow = isFloat
                }
            }
            val bridge = RhinoSafeSourceJavaExtensions(
                sourceId = "video-default-window-test",
                store = InMemorySourceScriptKeyValueStore,
                hostCapabilities = capabilities,
            )

            bridge.openVideoPlayer("https://example.test/video", "video")
            assertEquals(true, floatWindow)
        } finally {
            preferences.edit().putBoolean("defaultFloatWindow", original).commit()
            appPreferences.edit().putBoolean("blockSourceNavigation", originalBlock).commit()
        }
    }

    @Test
    fun sourceNavigationPolicyBlocksOpenUrlVideoAndBrowserOnlyInMarkedContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("badcat_app_config", Context.MODE_PRIVATE)
        val original = preferences.getBoolean("blockSourceNavigation", false)
        preferences.edit().putBoolean("blockSourceNavigation", true).commit()
        try {
            // Installs the app-context-backed AppConfig used by the pinned JS helper policy.
            SharedPreferencesRhinoSourceHostCapabilities(context)
            val session = RhinoSourceLoginExtensions(
                sourceId = "navigation-policy-test",
                store = InMemorySourceLoginSessionStore,
                sourceNavigationContext = io.legado.app.help.source.SuppressSourceNavigation,
            )
            var navigationCalls = 0
            val capabilities = object : RhinoSourceHostCapabilities {
                override fun openUrl(url: String, mimeType: String?) { navigationCalls++ }
                override fun openVideoPlayer(url: String, title: String) { navigationCalls++ }
                override fun startBrowser(url: String, title: String, html: String?) { navigationCalls++ }
                override fun showBrowser(url: String, html: String?, preloadJs: String?, config: String?) {
                    navigationCalls++
                }
            }
            val bridge = RhinoSafeSourceJavaExtensions(
                sourceId = "navigation-policy-test",
                store = InMemorySourceScriptKeyValueStore,
                sourceContextProvider = { session },
                hostCapabilities = capabilities,
                isMainThreadProvider = { false },
            )

            bridge.openUrl("https://example.test/")
            bridge.openVideoPlayer("https://example.test/video", "video")
            bridge.startBrowser("https://example.test/verify", "verify")
            bridge.showBrowser("https://example.test/")
            val error = org.junit.Assert.assertThrows(
                io.legado.app.exception.NoStackTraceException::class.java,
            ) {
                bridge.startBrowserAwait("https://example.test/verify", "verify")
            }
            assertEquals("已阻止当前操作中的书源网页跳转", error.message)
            assertEquals(0, navigationCalls)

            // The same preference must not suppress unrelated work without the context marker.
            val unmarkedBridge = RhinoSafeSourceJavaExtensions(
                sourceId = "navigation-policy-unmarked-test",
                store = InMemorySourceScriptKeyValueStore,
                hostCapabilities = capabilities,
            )
            unmarkedBridge.openUrl("https://example.test/unmarked")
            assertEquals(1, navigationCalls)
        } finally {
            preferences.edit().putBoolean("blockSourceNavigation", original).commit()
        }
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
            preferences.edit().putString("appearance_mode", "system").commit()
            assertEquals("0", host.getThemeMode())
        } finally {
            val editor = preferences.edit()
            if (original == null) editor.remove("appearance_mode") else editor.putString("appearance_mode", original)
            editor.commit()
        }
    }

    @Test
    fun userAgentUsesPinnedDefaultPreferencesAndMigratesLegacyValueOnce() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val defaults = PreferenceManager.getDefaultSharedPreferences(context)
        val legacy = context.getSharedPreferences("legado_http_settings", Context.MODE_PRIVATE)
        val hadDefault = defaults.contains(PreferKey.userAgent)
        val oldDefault = defaults.getString(PreferKey.userAgent, null)
        val hadLegacy = legacy.contains("userAgent")
        val oldLegacy = legacy.getString("userAgent", null)
        try {
            defaults.edit().remove(PreferKey.userAgent).commit()
            legacy.edit().remove("userAgent").commit()
            AppConfig.install(context)
            assertEquals(SharedPreferencesSourceHttpSettings.DEFAULT_USER_AGENT, AppConfig.userAgent)

            legacy.edit().putString("userAgent", "Legacy-Custom-UA").commit()
            AppConfig.install(context)
            assertEquals("Legacy-Custom-UA", AppConfig.userAgent)

            AppConfig.userAgent = "Custom-Legado-UA"
            assertEquals("Custom-Legado-UA", defaults.getString(PreferKey.userAgent, null))
            assertEquals("Custom-Legado-UA", AppConfig.userAgent)
        } finally {
            val defaultEditor = defaults.edit()
            if (hadDefault) defaultEditor.putString(PreferKey.userAgent, oldDefault)
            else defaultEditor.remove(PreferKey.userAgent)
            defaultEditor.commit()
            val legacyEditor = legacy.edit()
            if (hadLegacy) legacyEditor.putString("userAgent", oldLegacy)
            else legacyEditor.remove("userAgent")
            legacyEditor.commit()
        }
    }
}
