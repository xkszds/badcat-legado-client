package io.legado.app.utils

import android.content.res.Configuration
import android.view.View
import androidx.annotation.ColorInt
import io.legado.app.lib.theme.TintHelper

/**
 * Narrow migration of the two pinned View tint entry points used by dialog theming.
 *
 * The current Badcat AppConfig does not expose Legado's isNightTheme property, so the default
 * follows Android's resolved UI mode instead of introducing a duplicate theme-state owner.
 */
private val View.isDarkUiMode: Boolean
    get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

fun View.applyTint(
    @ColorInt color: Int,
    isDark: Boolean = isDarkUiMode
) {
    TintHelper.setTintAuto(this, color, false, isDark)
}

fun View.applyBackgroundTint(
    @ColorInt color: Int,
    isDark: Boolean = isDarkUiMode
) {
    if (background == null) {
        setBackgroundColor(color)
    } else {
        TintHelper.setTintAuto(this, color, true, isDark)
    }
}
