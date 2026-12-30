package io.legado.app.utils

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Open a URL in an external browser, reporting missing handlers to the user. */
fun Context.openUrl(url: String) = openUrl(Uri.parse(url))

fun Context.openUrl(uri: Uri) {
    try {
        startActivity(
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
        toastOnUi(e.localizedMessage ?: "open url error")
    }
}
