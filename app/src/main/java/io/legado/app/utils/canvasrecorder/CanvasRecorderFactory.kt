package io.legado.app.utils.canvasrecorder

import android.os.Build
import io.legado.app.help.config.AppConfig

object CanvasRecorderFactory {

    private val atLeastApi24 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
    private val atLeastApi29 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val isSupport = atLeastApi24

    // Preserve upstream defaults while allowing layout-scoped captured settings.
    fun create(locked: Boolean = false): CanvasRecorder =
        create(locked, AppConfig.optimizeRender)

    fun create(locked: Boolean, optimizeRender: Boolean): CanvasRecorder {
        val impl = when {
            !optimizeRender -> CanvasRecorderImpl()
            atLeastApi29 -> CanvasRecorderApi29Impl()
            atLeastApi24 -> CanvasRecorderApi23Impl()
            else -> CanvasRecorderImpl()
        }
        return if (locked) {
            CanvasRecorderLocked(impl)
        } else {
            impl
        }
    }

}
