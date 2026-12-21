package io.legado.app.utils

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
