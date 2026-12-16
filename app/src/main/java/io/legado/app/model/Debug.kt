package io.legado.app.model

import io.legado.app.constant.AppLog

/** Fixed-package logging surface used by JsExtensions when no source-debug UI is attached. */
object Debug {
    fun log(sourceUrl: String?, msg: String) {
        AppLog.putDebug(if (sourceUrl.isNullOrBlank()) msg else "[$sourceUrl] $msg")
    }
    fun log(msg: String?) { AppLog.putDebug(msg) }
}
