package app.badcat.client.runtime

import kotlin.math.abs

/** Geometry shared by the native Canvas simulation-curl renderer and JVM regressions. */
internal object LegadoPageSimulationGeometry {
    fun progress(direction: Int, dragOffsetPx: Float, pageWidthPx: Float): Float {
        require(direction == -1 || direction == 1)
        require(dragOffsetPx.isFinite())
        require(pageWidthPx.isFinite() && pageWidthPx > 0f)
        return (abs(dragOffsetPx) / pageWidthPx).coerceIn(0f, 1f)
    }

    fun foldX(pageWidthPx: Float, direction: Int, progress: Float): Float {
        require(direction == -1 || direction == 1)
        require(pageWidthPx.isFinite() && pageWidthPx > 0f)
        require(progress.isFinite())
        val bounded = progress.coerceIn(0f, 1f)
        return if (direction > 0) pageWidthPx * (1f - bounded) else pageWidthPx * bounded
    }
}
