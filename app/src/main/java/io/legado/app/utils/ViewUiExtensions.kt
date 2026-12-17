package io.legado.app.utils

import android.os.Build
import android.view.View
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
