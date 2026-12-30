package io.legado.app.model

import android.content.Context
import io.legado.app.help.config.AppConfig

/** Video preference consumed by JsExtensions; playback UI remains an explicit host capability. */
object VideoPlay {
    var defaultFloatWindow: Boolean
        get() = AppConfig.applicationContextOrNull()
            ?.getSharedPreferences("video_config", Context.MODE_PRIVATE)
            ?.getBoolean("defaultFloatWindow", false) ?: false
        set(value) {
            AppConfig.applicationContextOrNull()
                ?.getSharedPreferences("video_config", Context.MODE_PRIVATE)
                ?.edit()?.putBoolean("defaultFloatWindow", value)?.apply()
        }
}
