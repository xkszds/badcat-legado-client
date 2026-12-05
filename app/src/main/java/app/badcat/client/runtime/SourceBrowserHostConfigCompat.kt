package app.badcat.client.runtime

import java.util.Locale

/**
 * Narrow projections of Badcat-owned settings onto the pinned Legado JS config
 * contracts. Unsupported reader-layout fields are deliberately omitted.
 */
internal fun badcatReadBookConfigCompat(
    showTime: Boolean,
    showBattery: Boolean,
    showProgress: Boolean,
    progressMode: String?,
): Map<String, Any> = linkedMapOf(
    "tipHeaderLeft" to if (showTime) 2 else 0, // ReadTipConfig.time / none
    "tipHeaderRight" to if (showBattery) 3 else 0, // ReadTipConfig.battery / none
    "tipFooterRight" to when {
        !showProgress -> 0 // ReadTipConfig.none
        progressMode == "pages" -> 6 // ReadTipConfig.pageAndTotal
        else -> 5 // ReadTipConfig.totalProgress
    },
)

/** Badcat currently supports explicit light/dark modes, not system/EInk modes. */
internal fun badcatThemeModeCompat(isDark: Boolean): String = if (isDark) "2" else "1"

internal fun badcatThemeConfigCompat(
    isNightTheme: Boolean,
    primaryColor: Int,
    accentColor: Int,
    backgroundColor: Int,
    bottomBackground: Int,
): Map<String, Any?> = linkedMapOf(
    "themeName" to if (isNightTheme) "Badcat Dark" else "Badcat Light",
    "isNightTheme" to isNightTheme,
    "primaryColor" to colorHex(primaryColor),
    "accentColor" to colorHex(accentColor),
    "backgroundColor" to colorHex(backgroundColor),
    "bottomBackground" to colorHex(bottomBackground),
    "transparentNavBar" to false,
    "backgroundImgPath" to null,
    "backgroundImgBlur" to 0,
)

private fun colorHex(value: Int): String =
    "#%06X".format(Locale.ROOT, value and 0xFFFFFF)
