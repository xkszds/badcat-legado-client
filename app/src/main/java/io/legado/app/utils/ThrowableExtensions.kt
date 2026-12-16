package io.legado.app.utils

import app.badcat.client.BuildConfig

/** Emit a stack trace only in debug builds, matching the pinned Legado helper. */
fun Throwable.printOnDebug() {
    if (BuildConfig.DEBUG) printStackTrace()
}
