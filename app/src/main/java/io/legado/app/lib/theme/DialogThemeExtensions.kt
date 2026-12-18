package io.legado.app.lib.theme

import android.content.Context
import android.graphics.drawable.GradientDrawable
import io.legado.app.utils.dpToPx

/** Pinned Legado theme extensions required by AlertDialog.applyTint(). */
val Context.accentColor: Int
    get() = ThemeStore.accentColor(this)

val Context.backgroundColor: Int
    get() = ThemeStore.backgroundColor(this)

val Context.filletBackground: GradientDrawable
    get() {
        val background = GradientDrawable()
        background.cornerRadius = 3f.dpToPx()
        background.setColor(backgroundColor)
        return background
    }
