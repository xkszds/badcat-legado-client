package app.badcat.client.runtime

import kotlin.math.abs

/**
 * Joins adjacent per-codepoint Canvas decoration segments into visual text runs.
 *
 * CSS dotted/dashed/wavy patterns are continuous over a decorated text run. Drawing each
 * measured codepoint independently restarts the dash/path phase at every glyph and creates
 * visible seams. The builder only joins geometrically adjacent segments with identical
 * paint/line metadata; gaps, bidi direction changes, and style boundaries remain separate.
 */
internal object LegadoPageCssDecorationRuns {
    private const val DEFAULT_ADJACENCY_TOLERANCE_PX = 0.75f
    private const val METRIC_EPSILON_PX = 0.01f

    data class Segment(
        val startPx: Float,
        val endPx: Float,
        val underlineY: Float?,
        val strikeThroughY: Float?,
        val overlineY: Float?,
        val color: Int,
        val strokeWidth: Float,
        val style: String,
        /** A logical non-decoration column occurred since the preceding segment. */
        val breakBefore: Boolean = false,
    ) {
        init {
            require(startPx.isFinite() && endPx.isFinite() && endPx >= startPx)
            require(listOf(underlineY, strikeThroughY, overlineY).filterNotNull().all(Float::isFinite))
            require(underlineY != null || strikeThroughY != null || overlineY != null)
            require(strokeWidth.isFinite() && strokeWidth > 0f)
            require(style in setOf("solid", "double", "dotted", "dashed", "wavy"))
        }
    }

    data class Run(
        val startPx: Float,
        val endPx: Float,
        val underlineY: Float?,
        val strikeThroughY: Float?,
        val overlineY: Float?,
        val color: Int,
        val strokeWidth: Float,
        val style: String,
    )

    fun merge(
        segments: List<Segment>,
        adjacencyTolerancePx: Float = DEFAULT_ADJACENCY_TOLERANCE_PX,
    ): List<Run> {
        require(adjacencyTolerancePx.isFinite() && adjacencyTolerancePx >= 0f)
        if (segments.isEmpty()) return emptyList()
        val result = ArrayList<Run>()
        val current = ArrayList<Segment>()
        var direction = 0

        fun flush() {
            if (current.isEmpty()) return
            val first = current.first()
            val startPx = current.minOf { it.startPx }
            val endPx = current.maxOf { it.endPx }
            // Zero-advance decorated columns preserve logical run continuity, but
            // a run with no horizontal extent has no visible CSS decoration to paint.
            if (endPx > startPx) {
                result += Run(
                    startPx = startPx,
                    endPx = endPx,
                    underlineY = first.underlineY,
                    strikeThroughY = first.strikeThroughY,
                    overlineY = first.overlineY,
                    color = first.color,
                    strokeWidth = first.strokeWidth,
                    style = first.style,
                )
            }
            current.clear()
            direction = 0
        }

        segments.forEach { next ->
            if (next.breakBefore) flush()
            val previous = current.lastOrNull()
            if (previous == null) {
                current += next
                return@forEach
            }
            val nextDirection = when {
                abs(previous.endPx - next.startPx) <= adjacencyTolerancePx -> 1
                abs(previous.startPx - next.endPx) <= adjacencyTolerancePx -> -1
                else -> 0
            }
            val sameDirection = direction == 0 || direction == nextDirection
            if (nextDirection != 0 && sameDirection && sameDecoration(previous, next)) {
                if (direction == 0) direction = nextDirection
                current += next
            } else {
                flush()
                current += next
            }
        }
        flush()
        return result
    }

    private fun sameDecoration(left: Segment, right: Segment): Boolean =
        left.color == right.color &&
            left.style == right.style &&
            left.strokeWidth == right.strokeWidth &&
            sameMetric(left.underlineY, right.underlineY) &&
            sameMetric(left.strikeThroughY, right.strikeThroughY) &&
            sameMetric(left.overlineY, right.overlineY)

    private fun sameMetric(left: Float?, right: Float?): Boolean =
        if (left == null || right == null) left == right else abs(left - right) <= METRIC_EPSILON_PX
}
