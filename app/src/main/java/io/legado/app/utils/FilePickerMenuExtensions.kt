package io.legado.app.utils

import android.content.Context
import android.view.Menu
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.forEach
import io.legado.app.lib.theme.primaryTextColor

/** Default-theme icon tint used by the pinned file chooser action menu. */
fun Menu.applyTint(context: Context): Menu {
    forEach { item ->
        item.icon?.let { DrawableCompat.setTint(DrawableCompat.wrap(it.mutate()), context.primaryTextColor) }
    }
    return this
}
