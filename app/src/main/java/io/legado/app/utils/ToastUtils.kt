package io.legado.app.utils

import android.content.Context
import android.widget.Toast

fun Context.toastOnUi(message: CharSequence?, duration: Int = Toast.LENGTH_SHORT) {
    runOnUI { runCatching { Toast.makeText(applicationContext, message, duration).show() } }
}
fun Context.toastOnUi(message: Int, duration: Int = Toast.LENGTH_SHORT) = toastOnUi(getString(message), duration)
fun Context.longToastOnUi(message: CharSequence?) = toastOnUi(message, Toast.LENGTH_LONG)
fun Context.longToastOnUi(message: Int) = toastOnUi(message, Toast.LENGTH_LONG)
