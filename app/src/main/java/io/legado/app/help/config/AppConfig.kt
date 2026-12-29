package io.legado.app.help.config

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.preference.PreferenceManager
import app.badcat.client.runtime.SharedPreferencesSourceHttpSettings
import io.legado.app.constant.PreferKey
import io.legado.app.BuildConfig
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject

object AppConfig {
    @Volatile private var appContext: Context? = null
    internal fun install(context: Context) {
        val application = context.applicationContext
        appContext = application
        migrateLegacyHttpPreferences(application)
    }
    internal fun applicationContextOrNull(): Context? = appContext
    private fun context(): Context = checkNotNull(appContext) { "Legado AppConfig host is not initialized" }
    private fun appPreferences() = context().getSharedPreferences("badcat_app_config", Context.MODE_PRIVATE)
    private fun defaultPreferences() = PreferenceManager.getDefaultSharedPreferences(context())

    var threadCount: Int
        get() = defaultPreferences().getInt(PreferKey.threadCount, 32)
        set(value) {
            defaultPreferences().edit().putInt(PreferKey.threadCount, value).apply()
        }

    /** Legacy horizontal page-drag threshold; zero keeps Android's scaled touch slop. */
    val pageTouchSlop: Int
        get() = defaultPreferences().getInt(PreferKey.pageTouchSlop, 0)

    val keyPageOnLongPress: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.keyPageOnLongPress, false)

    val mouseWheelPage: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.mouseWheelPage, true)

    val mouseWheelScrollSpeed: Int
        get() = defaultPreferences().getInt(PreferKey.mouseWheelScrollSpeed, 100).coerceIn(10, 400)

    val pullToToggleBookmark: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.pullToToggleBookmark, false)

    var pullBookmarkDistance: Int
        get() = defaultPreferences().getInt(PreferKey.pullBookmarkDistance, 0)
        set(value) { defaultPreferences().edit().putInt(PreferKey.pullBookmarkDistance, value).apply() }

    val syncBookProgressPlus: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.syncBookProgressPlus, false)

    /** Pinned Legado nine-zone tap inset and actions; values are read live from the same default preferences. */
    var pageTouchClick: Int
        get() = defaultPreferences().getInt(PreferKey.pageTouchClick, 0)
        set(value) { defaultPreferences().edit().putInt(PreferKey.pageTouchClick, value).apply() }

    var clickActionTL: Int
        get() = defaultPreferences().getInt(PreferKey.clickActionTL, 2)
        set(value) { defaultPreferences().edit().putInt(PreferKey.clickActionTL, value).apply() }
    var clickActionTC: Int
        get() = defaultPreferences().getInt(PreferKey.clickActionTC, 2)
        set(value) { defaultPreferences().edit().putInt(PreferKey.clickActionTC, value).apply() }
    var clickActionTR: Int
        get() = defaultPreferences().getInt(PreferKey.clickActionTR, 1)
        set(value) { defaultPreferences().edit().putInt(PreferKey.clickActionTR, value).apply() }
    var clickActionML: Int
        get() = defaultPreferences().getInt(PreferKey.clickActionML, 2)
        set(value) { defaultPreferences().edit().putInt(PreferKey.clickActionML, value).apply() }
    var clickActionMC: Int
        get() = defaultPreferences().getInt(PreferKey.clickActionMC, 0)
        set(value) { defaultPreferences().edit().putInt(PreferKey.clickActionMC, value).apply() }
    var clickActionMR: Int
        get() = defaultPreferences().getInt(PreferKey.clickActionMR, 1)
        set(value) { defaultPreferences().edit().putInt(PreferKey.clickActionMR, value).apply() }
    var clickActionBL: Int
        get() = defaultPreferences().getInt(PreferKey.clickActionBL, 2)
        set(value) { defaultPreferences().edit().putInt(PreferKey.clickActionBL, value).apply() }
    var clickActionBC: Int
        get() = defaultPreferences().getInt(PreferKey.clickActionBC, 1)
        set(value) { defaultPreferences().edit().putInt(PreferKey.clickActionBC, value).apply() }
    var clickActionBR: Int
        get() = defaultPreferences().getInt(PreferKey.clickActionBR, 1)
        set(value) { defaultPreferences().edit().putInt(PreferKey.clickActionBR, value).apply() }

    var bitmapCacheSize: Int
        get() = defaultPreferences().getInt("bitmapCacheSize", 50)
        set(value) { defaultPreferences().edit().putInt("bitmapCacheSize", value.coerceIn(1, 1024)).apply() }

    var systemTypefaces: Int
        get() = defaultPreferences().getInt("systemTypefaces", 0)
        set(value) { defaultPreferences().edit().putInt("systemTypefaces", value.coerceAtLeast(0)).apply() }

    val useAntiAlias: Boolean
        get() = defaultPreferences().getBoolean("useAntiAlias", false)

    val isEInkMode: Boolean
        get() = defaultPreferences().getBoolean("isEInkMode", false)

    var userAgent: String
        get() = getPrefUserAgent()
        set(value) {
            defaultPreferences().edit().putString(PreferKey.userAgent, value).apply()
        }

    private fun getPrefUserAgent(): String {
        val configured = defaultPreferences().getString(PreferKey.userAgent, null)
        if (!configured.isNullOrBlank()) return configured
        return "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" +
            BuildConfig.Cronet_Main_Version + " Safari/537.36"
    }

    private fun migrateLegacyHttpPreferences(context: Context) {
        SharedPreferencesSourceHttpSettings(context).migrateTo(
            defaultPreferences(),
            userAgentKey = PreferKey.userAgent,
            threadCountKey = PreferKey.threadCount,
        )
    }

    /** Pinned AppConfig Cronet switch; read on demand so preference changes take effect immediately. */
    val isCronet: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.cronet, false)

    /** Pinned custom-host JSON preference used by Cronet URL host mapping. */
    var customHosts: String?
        get() = defaultPreferences().getString(PreferKey.customHosts, null)
        set(value) {
            val editor = defaultPreferences().edit()
            if (value == null) editor.remove(PreferKey.customHosts)
            else editor.putString(PreferKey.customHosts, value)
            editor.apply()
        }

    /** Parse the same String-or-List host map shape consumed by the pinned Cronet helper. */
    val hostMap: Map<String, Any?>
        get() = GSON.fromJsonObject<Map<String, Any?>>(customHosts).getOrNull() ?: emptyMap()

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


    /** Resolve the persisted light/dark/auto theme mode for app-owned screens. */
    val isNightTheme: Boolean
        get() = when (themeMode) {
            "1" -> false
            "2" -> true
            else -> (context().resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }

    val isTransparentStatusBar: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.transparentStatusBar, true)

    val immNavigationBar: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.immNavigationBar, true)

    val disablePredictiveBack: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.disablePredictiveBack, false)

    val liveUpdateNotifications: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.liveUpdateNotifications, false)

    val recordLog: Boolean get() = appPreferences().getBoolean("recordLog", false)

    /** Pinned ScrollPageDelegate option: skip animated next/previous settling in scroll mode. */
    /** Pinned ContentTextView image click mode (preview/compat/disabled/double-tap/script). */
    val clickImgWay: String?
        get() = defaultPreferences().getString(PreferKey.clickImgWay, null)

    /** Pinned ContentTextView preference: allow long-press text selection. */
    val textSelectAble: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.textSelectAble, true)

    /** Pinned ContentTextView preference: choose click/long-press/double-tap/off highlight actions. */
    val highlightActionTrigger: String?
        get() = defaultPreferences().getString(PreferKey.highlightActionTrigger, "click")

    /** Pinned ReadView preference: select the whole visible paragraph on long press. */
    val longPressSelectParagraph: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.longPressSelectParagraph, false)

    /** Pinned ReadView preference: hold two fingers to preview the opposite replace-rule state. */
    val twoFingerReplacePreview: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.twoFingerReplacePreview, false)

    /** Pinned ChapterProvider horizontal double-page preference (0/1/2/3). */
    val doublePageHorizontal: String?
        get() = defaultPreferences().getString(PreferKey.doublePageHorizontal, null)

    val noAnimScrollPage: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.noAnimScrollPage, false)

    // Exact pinned Book model settings; these live in the app default preference store.
    val replaceEnableDefault: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.replaceEnableDefault, true)

    var audioSkipOpenCredits: Int
        get() = defaultPreferences().getInt(PreferKey.audioSkipOpenCredits, 0)
        set(value) {
            defaultPreferences().edit()
                .putInt(PreferKey.audioSkipOpenCredits, value.coerceAtLeast(0))
                .apply()
        }

    var audioSkipCloseCredits: Int
        get() = defaultPreferences().getInt(PreferKey.audioSkipCloseCredits, 0)
        set(value) {
            defaultPreferences().edit()
                .putInt(PreferKey.audioSkipCloseCredits, value.coerceAtLeast(0))
                .apply()
        }

    var imageRetainNum: Int
        get() = defaultPreferences().getInt(PreferKey.imageRetainNum, 0)
        set(value) { defaultPreferences().edit().putInt(PreferKey.imageRetainNum, value).apply() }

    var preDownloadNum: Int
        get() = defaultPreferences().getInt(PreferKey.preDownloadNum, 2)
        set(value) { defaultPreferences().edit().putInt(PreferKey.preDownloadNum, value).apply() }

    var tocCountWords: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.tocCountWords, true)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.tocCountWords, value).apply() }

    var chineseConverterType: Int
        get() = defaultPreferences().getInt(PreferKey.chineseConverterType, 0)
        set(value) { defaultPreferences().edit().putInt(PreferKey.chineseConverterType, value).apply() }

    var adaptSpecialStyle: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.adaptSpecialStyle, true)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.adaptSpecialStyle, value).apply() }


    var manualReplaceRule: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.manualReplaceRule, false)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.manualReplaceRule, value).apply() }

    var readBarStyleFollowPage: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.readBarStyleFollowPage, false)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.readBarStyleFollowPage, value).apply() }

    val syncBookProgress: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.syncBookProgress, true)

    var enableReadRecord: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.enableReadRecord, true)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.enableReadRecord, value).apply() }

    val readAloudFollowManualPage: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.readAloudFollowManualPage, false)

    val paragraphReadMode: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.paragraphReadMode, false)

    val optimizeRender: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            defaultPreferences().getBoolean(PreferKey.optimizeRender, false)


    /** Existing Legado WebDAV settings used by local-book recovery. */
    val webDavUrl: String? get() = defaultPreferences().getString(PreferKey.webDavUrl, null)
    val webDavAccount: String? get() = defaultPreferences().getString(PreferKey.webDavAccount, null)
    val webDavPassword: String? get() = defaultPreferences().getString(PreferKey.webDavPassword, null)
    val webDavDir: String get() = defaultPreferences().getString(PreferKey.webDavDir, "legado") ?: "legado"
    val webDavBookAutoRestore: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.webDavBookAutoRestore, false)

    /** Pinned local-book storage directory selected by the user. */
    var defaultBookTreeUri: String?
        get() = defaultPreferences().getString(PreferKey.defaultBookTreeUri, null)
        set(value) {
            if (value.isNullOrEmpty()) {
                defaultPreferences().edit().remove(PreferKey.defaultBookTreeUri).apply()
            } else {
                defaultPreferences().edit()
                    .putString(PreferKey.defaultBookTreeUri, value)
                    .apply()
            }
        }

    var importKeepName: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.importKeepName, false)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.importKeepName, value).apply() }

    var importKeepGroup: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.importKeepGroup, false)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.importKeepGroup, value).apply() }

    var importKeepEnable: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.importKeepEnable, false)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.importKeepEnable, value).apply() }

    var importShowComment: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.importShowComment, false)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.importShowComment, value).apply() }

    var importReplaceSource: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.importReplaceSource, false)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.importReplaceSource, value).apply() }

    var importRememberGroup: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.importRememberGroup, false)
        set(value) {
            defaultPreferences().edit().putBoolean(PreferKey.importRememberGroup, value).apply()
            if (!value) {
                importLastGroup = null
                importLastGroupAdd = false
            }
        }

    var importLastGroup: String?
        get() = defaultPreferences().getString(PreferKey.importLastGroup, null)
        set(value) {
            if (value.isNullOrBlank()) defaultPreferences().edit().remove(PreferKey.importLastGroup).apply()
            else defaultPreferences().edit().putString(PreferKey.importLastGroup, value).apply()
        }

    var importLastGroupAdd: Boolean
        get() = defaultPreferences().getBoolean(PreferKey.importLastGroupAdd, false)
        set(value) { defaultPreferences().edit().putBoolean(PreferKey.importLastGroupAdd, value).apply() }

    /** Last directory explicitly selected while importing local books. */
    var importBookPath: String?
        get() = defaultPreferences().getString("importBookPath", null)
        set(value) {
            if (value == null) {
                defaultPreferences().edit().remove("importBookPath").apply()
            } else {
                defaultPreferences().edit().putString("importBookPath", value).apply()
            }
        }

}
