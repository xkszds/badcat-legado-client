package io.legado.app.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

fun Context.sendToClip(text: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(null, text))
}
