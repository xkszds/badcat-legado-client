package io.legado.app.help.config

import java.io.File
import splitties.init.appCtx

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.DisplayMetrics
import android.util.AtomicFile
import androidx.core.graphics.drawable.toDrawable
import androidx.annotation.Keep
import io.legado.app.R
import io.legado.app.constant.PreferKey
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.BitmapUtils
import io.legado.app.utils.FileUtils
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.externalFiles
import io.legado.app.utils.getCompatColor
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.getPrefInt
import io.legado.app.utils.getPrefString
import io.legado.app.utils.hexString
import io.legado.app.utils.GSON
import io.legado.app.utils.stackBlur
import io.legado.app.utils.toastOnUi

/**
 * Pinned ThemeConfig projection used by the JavaScript source API.
 *
 * Theme application/editor lifecycle is intentionally not exposed here; this
 * host restores the exact durable day/night configuration returned to scripts.
 */
@Keep
object ThemeConfig {

    private const val CONFIG_FILE_NAME = "themeConfig.json"

    private val configAtomicFile: AtomicFile by lazy {
        AtomicFile(File(appCtx.filesDir, CONFIG_FILE_NAME))
    }

    /** Imported named themes are persisted privately without changing the active theme. */
    val configList: ArrayList<Config> by lazy {
        val restored = runCatching {
            configAtomicFile.openRead().bufferedReader().use { reader ->
                GSON.fromJson(reader, Array<Config>::class.java)?.toList().orEmpty()
            }
        }.getOrDefault(emptyList())
        ArrayList(restored.filter(::validateConfig))
    }

    @Synchronized
    fun save() {
        val output = configAtomicFile.startWrite()
        try {
            output.write(GSON.toJson(configList).toByteArray(Charsets.UTF_8))
            configAtomicFile.finishWrite(output)
        } catch (error: Throwable) {
            configAtomicFile.failWrite(output)
            throw error
        }
    }

    fun addConfig(json: String): Boolean {
        val config = runCatching { GSON.fromJson(json.trim(), Config::class.java) }.getOrNull()
            ?: return false
        if (!validateConfig(config)) return false
        addConfig(config)
        return true
    }

    @Synchronized
    fun addConfig(newConfig: Config) {
        require(validateConfig(newConfig)) { "Invalid theme configuration" }
        val merged = mergeThemeConfigLists(configList, listOf(newConfig))
        configList.clear()
        configList.addAll(merged)
        save()
    }

    @Synchronized
    fun addConfigs(newConfigs: List<Config>?) {
        val valid = newConfigs.orEmpty().filter(::validateConfig)
        if (valid.isEmpty()) return
        val merged = mergeThemeConfigLists(configList, valid)
        configList.clear()
        configList.addAll(merged)
        save()
    }

    private fun validateConfig(config: Config): Boolean = runCatching {
        android.graphics.Color.parseColor(config.primaryColor)
        android.graphics.Color.parseColor(config.accentColor)
        android.graphics.Color.parseColor(config.backgroundColor)
        android.graphics.Color.parseColor(config.bottomBackground)
    }.isSuccess

    fun getDurConfig(context: Context): Config {
        val isNight = AppConfig.isNightTheme
        val name = if (isNight) {
            context.getPrefString(PreferKey.dNThemeName) ?: ""
        } else {
            context.getPrefString(PreferKey.dThemeName) ?: ""
        }
        return if (isNight) getNightTheme(context, name) else getDayTheme(context, name)
    }


    private fun getUrlToFile(url: String): String {
        val suffix = when {
            url.contains(".9.png", ignoreCase = true) -> ".9.png"
            url.contains(".png", ignoreCase = true) -> ".png"
            url.contains(".gif", ignoreCase = true) -> ".gif"
            url.contains("webp", ignoreCase = true) -> ".webp"
            else -> ".jpg"
        }
        return MD5Utils.md5Encode16(url) + suffix
    }

    /** Load the configured day/night background using the pinned cache and blur behavior. */
    fun getBgImage(context: Context, metrics: DisplayMetrics): Drawable? {
        val night = AppConfig.isNightTheme
        val preferenceKey = if (night) PreferKey.bgImageN else PreferKey.bgImage
        var path = context.getPrefString(preferenceKey)
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http")) {
            val name = getUrlToFile(path)
            val filePath = FileUtils.getPath(context.externalFiles, preferenceKey, name)
            if (!FileUtils.exist(filePath)) {
                context.toastOnUi("未缓存在线背景图\\n请重新应用主题")
                return null
            }
            path = filePath
        }
        if (path.endsWith(".9.png")) return BitmapUtils.decodeNinePatchDrawable(path)
        val blurKey = if (night) PreferKey.bgImageNBlurring else PreferKey.bgImageBlurring
        val blur = context.getPrefInt(blurKey, 0)
        val bitmap = BitmapUtils.decodeBitmap(path, metrics.widthPixels, metrics.heightPixels)
        return if (blur == 0) bitmap?.toDrawable(context.resources)
        else bitmap?.stackBlur(blur)?.toDrawable(context.resources)
    }

    private fun getDayTheme(context: Context, name: String): Config {
        val primary = context.getPrefInt(
            PreferKey.cPrimary,
            context.getCompatColor(R.color.md_brown_500),
        )
        val accent = context.getPrefInt(
            PreferKey.cAccent,
            context.getCompatColor(R.color.md_red_600),
        )
        val background = context.getPrefInt(
            PreferKey.cBackground,
            context.getCompatColor(R.color.md_grey_100),
        )
        val bottomBackground = context.getPrefInt(
            PreferKey.cBBackground,
            context.getCompatColor(R.color.md_grey_200),
        )
        return Config(
            themeName = name,
            isNightTheme = false,
            primaryColor = "#${primary.hexString}",
            accentColor = "#${accent.hexString}",
            backgroundColor = "#${background.hexString}",
            bottomBackground = "#${bottomBackground.hexString}",
            transparentNavBar = context.getPrefBoolean(PreferKey.tNavBar, false),
            backgroundImgPath = context.getPrefString(PreferKey.bgImage),
            backgroundImgBlur = context.getPrefInt(PreferKey.bgImageBlurring, 0),
        )
    }

    private fun getNightTheme(context: Context, name: String): Config {
        val primary = context.getPrefInt(
            PreferKey.cNPrimary,
            context.getCompatColor(R.color.md_blue_grey_600),
        )
        val accent = context.getPrefInt(
            PreferKey.cNAccent,
            context.getCompatColor(R.color.md_deep_orange_800),
        )
        val background = context.getPrefInt(
            PreferKey.cNBackground,
            context.getCompatColor(R.color.md_grey_900),
        )
        val bottomBackground = context.getPrefInt(
            PreferKey.cNBBackground,
            context.getCompatColor(R.color.md_grey_850),
        )
        return Config(
            themeName = name,
            isNightTheme = true,
            primaryColor = "#${primary.hexString}",
            accentColor = "#${accent.hexString}",
            backgroundColor = "#${background.hexString}",
            bottomBackground = "#${bottomBackground.hexString}",
            transparentNavBar = context.getPrefBoolean(PreferKey.tNavBarN, false),
            backgroundImgPath = context.getPrefString(PreferKey.bgImageN),
            backgroundImgBlur = context.getPrefInt(PreferKey.bgImageNBlurring, 0),
        )
    }

    @Keep
    data class Config(
        var themeName: String,
        var isNightTheme: Boolean,
        var primaryColor: String,
        var accentColor: String,
        var backgroundColor: String,
        var bottomBackground: String,
        var transparentNavBar: Boolean,
        var backgroundImgPath: String?,
        var backgroundImgBlur: Int,
    ) {
        override fun hashCode(): Int = GSON.toJson(this).hashCode()

        override fun equals(other: Any?): Boolean {
            other ?: return false
            if (other is Config) {
                return other.themeName == themeName &&
                    other.isNightTheme == isNightTheme &&
                    other.primaryColor == primaryColor &&
                    other.accentColor == accentColor &&
                    other.backgroundColor == backgroundColor &&
                    other.bottomBackground == bottomBackground &&
                    other.transparentNavBar == transparentNavBar &&
                    other.backgroundImgPath == backgroundImgPath &&
                    other.backgroundImgBlur == backgroundImgBlur
            }
            return false
        }

        fun toMap(): Map<String, Any?> = mapOf(
            "themeName" to themeName,
            "isNightTheme" to isNightTheme,
            "primaryColor" to primaryColor,
            "accentColor" to accentColor,
            "backgroundColor" to backgroundColor,
            "bottomBackground" to bottomBackground,
            "transparentNavBar" to transparentNavBar,
            "backgroundImgPath" to backgroundImgPath,
            "backgroundImgBlur" to backgroundImgBlur,
        )
    }
}

internal fun mergeThemeConfigLists(
    existing: List<ThemeConfig.Config>,
    incoming: List<ThemeConfig.Config>,
): List<ThemeConfig.Config> {
    val merged = existing.toMutableList()
    incoming.forEach { config ->
        val index = merged.indexOfFirst { it.themeName == config.themeName }
        if (index >= 0) merged[index] = config else merged.add(config)
    }
    return merged
}
