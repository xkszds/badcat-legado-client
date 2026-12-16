package io.legado.app.utils

import android.os.Handler
import android.os.Looper

private val legadoMainLooper: Looper = Looper.getMainLooper()
private val legadoMainThread: Thread = legadoMainLooper.thread
private val legadoMainHandler by lazy { Handler(legadoMainLooper) }

val isMainThread: Boolean get() = legadoMainThread === Thread.currentThread()

fun runOnUI(action: () -> Unit) {
    if (isMainThread) action() else legadoMainHandler.post(action)
}
