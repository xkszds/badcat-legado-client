package io.legado.app.model

import io.legado.app.constant.AppLog
import io.legado.app.help.config.AppConfig

/** Fixed-package logging surface used when the full source-debug UI is not attached. */
object Debug {
    /** Debug detail logging follows the user's persisted log-recording switch. */
    fun isDebugging(sourceUrl: String): Boolean = sourceUrl.isNotBlank() && AppConfig.recordLog

    fun log(sourceUrl: String?, msg: String) {
        AppLog.putDebug(if (sourceUrl.isNullOrBlank()) msg else "[$sourceUrl] $msg")
    }

    /**
     * Compatibility overload for pinned callers that route a message to a source-debug
     * panel state. This host has no source-debug callback/panel; retain the message in
     * the app log without pretending to implement the missing UI state routing.
     */
    fun log(sourceUrl: String?, msg: String, state: Int) {
        log(sourceUrl, msg)
    }

    /** Match pinned Debug.log(sourceUrl, msg, print) for call sites that gate detail logs. */
    fun log(sourceUrl: String?, msg: String, print: Boolean) {
        if (print) log(sourceUrl, msg)
    }

    fun log(msg: String?) { AppLog.putDebug(msg) }
}
