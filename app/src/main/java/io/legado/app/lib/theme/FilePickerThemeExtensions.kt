package io.legado.app.lib.theme

import android.content.Context
import android.graphics.drawable.GradientDrawable
import androidx.core.content.ContextCompat
import io.legado.app.R
import io.legado.app.utils.ColorUtils
import io.legado.app.utils.dpToPx

/** Pinned MaterialValueHelper theme accessors required by dialog and file-picker UI. */
val Context.accentColor: Int
    get() = ThemeStore.accentColor(this)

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

val Context.filletBackground: GradientDrawable
    get() = GradientDrawable().apply {
        cornerRadius = 3f.dpToPx()
        setColor(ThemeStore.backgroundColor(this@filletBackground))
    }

val Context.popupBackground: GradientDrawable
    get() = GradientDrawable().apply {
        cornerRadius = 12f.dpToPx()
        setColor(ThemeStore.bottomBackground(this@popupBackground))
    }
