package io.legado.app.utils

import android.content.Context
import android.widget.Toast

private var toast: Toast? = null
private var toastLegacy: Toast? = null

fun Context.toastOnUi(message: Int, duration: Int = Toast.LENGTH_SHORT) =
    toastOnUi(getString(message), duration)

fun Context.toastOnUi(message: CharSequence?, duration: Int = Toast.LENGTH_SHORT) {
    runOnUI {
        runCatching {
            toast?.cancel()
            toast = Toast.makeText(applicationContext, message, duration)
            toast?.show()
        }
    }
}

fun Context.toastOnUiLegacy(message: CharSequence) {
    runOnUI {
        runCatching {
            if (toastLegacy == null) {
                toastLegacy = Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT)
            } else {
                toastLegacy?.setText(message)
                toastLegacy?.duration = Toast.LENGTH_SHORT
            }
            toastLegacy?.show()
        }
    }
}

fun Context.longToastOnUi(message: Int) = toastOnUi(message, Toast.LENGTH_LONG)

fun Context.longToastOnUi(message: CharSequence?) = toastOnUi(message, Toast.LENGTH_LONG)
