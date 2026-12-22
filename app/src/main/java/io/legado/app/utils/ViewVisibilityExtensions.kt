package io.legado.app.utils

import android.view.View

fun View.gone() {
    if (visibility != View.GONE) visibility = View.GONE
}

fun View.gone(gone: Boolean) {
    visibility = if (gone) View.GONE else View.VISIBLE
}

fun View.invisible() {
    if (visibility != View.INVISIBLE) visibility = View.INVISIBLE
}

fun View.visible() {
    if (visibility != View.VISIBLE) visibility = View.VISIBLE
}

fun View.visible(visible: Boolean) {
    visibility = if (visible) View.VISIBLE else View.GONE
}
