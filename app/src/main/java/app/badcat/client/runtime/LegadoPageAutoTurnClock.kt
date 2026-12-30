package app.badcat.client.runtime

internal object LegadoPageAutoTurnClock {
    fun advanceProgress(currentPx: Float, viewportPx: Float, elapsedMs: Long, speedSeconds: Int): Float {
        if (!currentPx.isFinite() || !viewportPx.isFinite() || viewportPx <= 0f || elapsedMs <= 0L) return currentPx.coerceAtLeast(0f)
        val durationMs = speedSeconds.coerceAtLeast(1) * 1000.0
        return (currentPx.toDouble() + viewportPx.toDouble() * elapsedMs.toDouble() / durationMs).toFloat().coerceAtMost(viewportPx)
    }
    fun scrollDistance(viewportPx: Float, elapsedMs: Long, speedSeconds: Int): Float {
        if (!viewportPx.isFinite() || viewportPx <= 0f || elapsedMs <= 0L) return 0f
        val durationMs = speedSeconds.coerceAtLeast(1) * 1000.0
        return (viewportPx.toDouble() * elapsedMs.toDouble() / durationMs).toFloat().coerceAtLeast(0f)
    }
}
