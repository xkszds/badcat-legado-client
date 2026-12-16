package io.legado.app.utils

import android.os.Build.VERSION.SDK_INT
import android.os.Handler
import android.os.Looper

private val mainLooper: Looper = Looper.getMainLooper()
private val mainThread: Thread = mainLooper.thread

val isMainThread: Boolean get() = mainThread === Thread.currentThread()

fun buildMainHandler(): Handler {
    return if (SDK_INT >= 28) Handler.createAsync(mainLooper) else try {
        Handler::class.java.getDeclaredConstructor(
            Looper::class.java,
            Handler.Callback::class.java,
            Boolean::class.javaPrimitiveType,
        ).newInstance(mainLooper, null, true)
    } catch (_: NoSuchMethodException) {
        Handler(mainLooper)
    }
}

private val mainHandler by lazy { buildMainHandler() }

fun runOnUI(function: () -> Unit) {
    if (isMainThread) function() else mainHandler.post(function)
}
