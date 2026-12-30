package io.legado.app.lib.theme

import android.content.Context
import android.graphics.drawable.GradientDrawable
import androidx.core.content.ContextCompat
import io.legado.app.R
import io.legado.app.utils.ColorUtils
import io.legado.app.utils.dpToPx

/** Pinned MaterialValueHelper theme accessors required by dialog and file-picker UI. */
val Context.primaryColor: Int
    get() = ThemeStore.primaryColor(this)

val Context.isDarkTheme: Boolean
    get() = ColorUtils.isColorLight(ThemeStore.primaryColor(this))

fun Context.getPrimaryTextColor(dark: Boolean): Int =
    ContextCompat.getColor(
        this,
        if (dark) R.color.md_light_primary_text else R.color.md_dark_primary_text
    )

fun Context.getPrimaryDisabledTextColor(dark: Boolean): Int =
    ContextCompat.getColor(
        this,
        if (dark) R.color.md_light_disabled else R.color.md_dark_disabled
    )

val Context.popupBackground: GradientDrawable
    get() = GradientDrawable().apply {
        cornerRadius = 12f.dpToPx()
        setColor(ThemeStore.bottomBackground(this@popupBackground))
    }

/** Resolve explicit light/dark mode and use system UI mode for Auto. */
val Context.isNightTheme: Boolean
    get() = when (io.legado.app.help.config.AppConfig.themeMode) {
        "1" -> false
        "2" -> true
        else -> (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

fun Context.getSecondaryDisabledTextColor(dark: Boolean): Int =
    ContextCompat.getColor(
        this,
        if (dark) androidx.appcompat.R.color.secondary_text_disabled_material_light
        else androidx.appcompat.R.color.secondary_text_disabled_material_dark
    )

val Context.secondaryDisabledTextColor: Int
    get() = getSecondaryDisabledTextColor(isDarkTheme)

val Context.primaryTextColor: Int
    get() = getPrimaryTextColor(isDarkTheme)

/** Resolve toolbar foreground contrast against the actual toolbar surface. */
fun Context.getToolbarTextColor(transparentBar: Boolean): Int {
    val barColor = if (transparentBar) backgroundColor else primaryColor
    return getPrimaryTextColor(ColorUtils.isColorLight(barColor))
}

val Context.transparentNavBar: Boolean
    get() = ThemeStore.transparentNavBar(this)

/** Default Material app-bar elevation; this host has no separate user elevation preference yet. */
val Context.elevation: Float
    get() = ThemeUtils.resolveFloat(
        this,
        android.R.attr.elevation,
        resources.getDimension(com.google.android.material.R.dimen.design_appbar_elevation)
    )
