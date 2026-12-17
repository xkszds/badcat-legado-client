package io.legado.app.help.config

import android.content.Context
import androidx.annotation.Keep
import io.legado.app.R
import io.legado.app.constant.PreferKey
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.getCompatColor
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.getPrefInt
import io.legado.app.utils.getPrefString
import io.legado.app.utils.hexString
import io.legado.app.utils.GSON

/**
 * Pinned ThemeConfig projection used by the JavaScript source API.
 *
 * Theme application/editor lifecycle is intentionally not exposed here; this
 * host restores the exact durable day/night configuration returned to scripts.
 */
@Keep
object ThemeConfig {

    fun getDurConfig(context: Context): Config {
        val isNight = AppConfig.isNightTheme
        val name = if (isNight) {
            context.getPrefString(PreferKey.dNThemeName) ?: ""
        } else {
            context.getPrefString(PreferKey.dThemeName) ?: ""
        }
        return if (isNight) getNightTheme(context, name) else getDayTheme(context, name)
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
