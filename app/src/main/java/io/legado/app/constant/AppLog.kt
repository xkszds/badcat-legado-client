package io.legado.app.constant

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import io.legado.app.help.config.AppConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.ArrayDeque
import java.util.Locale

object AppLog {
    private val entries = ArrayDeque<Triple<Long, String, Throwable?>>()
    val logs: List<Triple<Long, String, Throwable?>> @Synchronized get() = entries.toList()

    @JvmOverloads @Synchronized
    fun put(message: String?, throwable: Throwable? = null, toast: Boolean = false) {
        if (message == null) return
        if (toast) showToast(message)
        append(message, throwable, true)
    }

    @JvmOverloads @Synchronized
    fun putNotSave(message: String?, throwable: Throwable? = null, toast: Boolean = false) {
        if (message == null) return
        if (toast) showToast(message)
        append(message, throwable, false)
    }

    @Synchronized fun clear() { entries.clear() }

    fun exportText(values: List<Triple<Long, String, Throwable?>>): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
        return buildString {
            values.asReversed().forEach { (time, message, throwable) ->
                append(formatter.format(Date(time))).append(' ').appendLine(message)
                throwable?.let { appendLine(it.stackTraceToString().trimEnd().prependIndent("    ")) }
            }
        }
    }

    @JvmOverloads
    fun putDebug(message: String?, throwable: Throwable? = null) {
        if (AppConfig.recordLog) put(message, throwable)
    }

    private fun append(message: String, throwable: Throwable?, emitLog: Boolean) {
        if (entries.size >= 100) entries.removeLast()
        entries.addFirst(Triple(System.currentTimeMillis(), message, throwable))
        if (emitLog) runCatching {
            if (throwable == null) Log.d("AppLog", message)
            else Log.d("AppLog", "$message\n${throwable.stackTraceToString()}")
        }
        runCatching { EventBus.post(EventBus.APP_LOG_UPDATED, true) }
    }

    private fun showToast(message: String) {
        val context = AppConfig.applicationContextOrNull() ?: return
        Handler(Looper.getMainLooper()).post { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
    }
}
