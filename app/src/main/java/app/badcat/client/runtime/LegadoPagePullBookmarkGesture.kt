package app.badcat.client.runtime

import kotlin.math.abs

internal enum class LegadoPagePullBookmarkState { NONE, PULLING, READY }

internal object LegadoPagePullBookmarkGesture {
    fun classify(deltaX: Float, deltaY: Float, touchSlop: Int, triggerDistance: Int): LegadoPagePullBookmarkState {
        if (deltaY <= touchSlop || deltaY <= abs(deltaX)) return LegadoPagePullBookmarkState.NONE
        return if (deltaY >= triggerDistance) LegadoPagePullBookmarkState.READY else LegadoPagePullBookmarkState.PULLING
    }
    fun resolveDistance(configuredDistance: Int, touchSlop: Int): Int = configuredDistance.takeIf { it > 0 } ?: touchSlop * 6
    fun pageOffset(deltaY: Float, viewHeight: Int): Float = (deltaY * 0.5f).coerceIn(0f, viewHeight.coerceAtLeast(0) * 0.35f)
}
