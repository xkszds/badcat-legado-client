package io.legado.app.utils

import android.content.Context
import android.os.Build
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
import splitties.systemservices.inputMethodManager

/** Pinned autofill exclusion used by dialog window roots. */
fun View.disableAutoFill() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }
}


/** Hide the soft keyboard from this view's current window token. */
fun View.hideSoftInput() {
    inputMethodManager.hideSoftInputFromWindow(windowToken, 0)
}

private tailrec fun getCompatActivity(context: Context?): AppCompatActivity? =
    when (context) {
        is AppCompatActivity -> context
        is ContextThemeWrapper -> getCompatActivity(context.baseContext)
        is android.view.ContextThemeWrapper -> getCompatActivity(context.baseContext)
        else -> null
    }

/** Resolve the owning AppCompatActivity through nested themed view contexts. */
val View.activity: AppCompatActivity?
    get() = getCompatActivity(context)

private val requestLayoutBroken = Build.VERSION.SDK_INT <= Build.VERSION_CODES.M ||
    Build.VERSION.SDK_INT in Build.VERSION_CODES.O..Build.VERSION_CODES.Q

fun View.setOnApplyWindowInsetsListenerCompat(
    listener: (View, WindowInsetsCompat) -> WindowInsetsCompat
) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val windowInsets = listener(view, insets)
        if (requestLayoutBroken && isLayoutRequested) post { requestLayout() }
        windowInsets
    }
}

fun View.setBackgroundKeepPadding(backgroundResId: Int) {
    val left = paddingLeft
    val top = paddingTop
    val right = paddingRight
    val bottom = paddingBottom
    setBackgroundResource(backgroundResId)
    setPadding(left, top, right, bottom)
}
