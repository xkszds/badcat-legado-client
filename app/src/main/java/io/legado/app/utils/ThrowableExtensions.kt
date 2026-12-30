package io.legado.app.utils

import android.app.ForegroundServiceStartNotAllowedException
import android.os.Build

import app.badcat.client.BuildConfig

val Throwable.stackTraceStr: String
    get() {
        val trace = stackTraceToString()
        return if (trace.isNotEmpty()) trace else localizedMessage ?: "noErrorMsg"
    }

/** Emit a stack trace only in debug builds, matching the pinned Legado helper. */
fun Throwable.printOnDebug() {
    if (BuildConfig.DEBUG) printStackTrace()
}


fun Throwable.asIOException(): java.io.IOException {
    val exception = java.io.IOException(message)
    exception.initCause(this)
    return exception
}


fun Throwable.isForegroundServiceStartDenied(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    return generateSequence(this) { it.cause }.any { it is ForegroundServiceStartNotAllowedException }
}
