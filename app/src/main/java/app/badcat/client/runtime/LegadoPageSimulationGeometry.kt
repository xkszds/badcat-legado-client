package app.badcat.client.runtime

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

internal data class LegadoPageSimulationPoint(val x: Float, val y: Float)
internal data class LegadoPageSimulationCorner(val x: Int, val y: Int, val isRightTopOrLeftBottom: Boolean)
internal data class LegadoPageSimulationHorizontalShadowBounds(val left: Int, val right: Int)
internal data class LegadoPageSimulationShadowBounds(val left: Int, val top: Int, val right: Int, val bottom: Int)
internal data class LegadoPageSimulationFrame(
    val touch: LegadoPageSimulationPoint,
    val corner: LegadoPageSimulationCorner,
    val start1: LegadoPageSimulationPoint,
    val control1: LegadoPageSimulationPoint,
    val end1: LegadoPageSimulationPoint,
    val start2: LegadoPageSimulationPoint,
    val control2: LegadoPageSimulationPoint,
    val end2: LegadoPageSimulationPoint,
    val vertex1: LegadoPageSimulationPoint,
    val vertex2: LegadoPageSimulationPoint,
    val touchToCornerDistance: Float,
    val degrees: Float,
)

/** Geometry port of the pinned upstream SimulationPageDelegate Bezier construction. */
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

    /**
     * Pinned SimulationPageDelegate uses the narrower of the two Bezier
     * midpoint-to-control distances for the folded-back page shadow.
     */
    fun folderShadowHalfWidth(frame: LegadoPageSimulationFrame): Float {
        // Upstream truncates each Bezier midpoint to Int before measuring the half-width.
        val horizontalMidpoint = ((frame.start1.x + frame.control1.x) / 2f).toInt()
        val verticalMidpoint = ((frame.start2.y + frame.control2.y) / 2f).toInt()
        val horizontal = abs(horizontalMidpoint - frame.control1.x)
        val vertical = abs(verticalMidpoint - frame.control2.y)
        return minOf(horizontal, vertical)
    }

    /** Integer bounds used by the upstream back-page GradientDrawable. */
    fun backPageShadowBounds(
        frame: LegadoPageSimulationFrame,
    ): LegadoPageSimulationHorizontalShadowBounds {
        val width = frame.touchToCornerDistance / 4f
        val left = if (frame.corner.isRightTopOrLeftBottom) {
            frame.start1.x
        } else frame.start1.x - width
        val right = if (frame.corner.isRightTopOrLeftBottom) {
            frame.start1.x + width
        } else frame.start1.x
        return LegadoPageSimulationHorizontalShadowBounds(left.toInt(), right.toInt())
    }

    fun backPageShadowColors(): IntArray =
        intArrayOf(0xFF111111.toInt(), 0x00111111)

    fun frontPageShadowColors(): IntArray =
        intArrayOf(0x80111111.toInt(), 0x00111111)

    /** Exact integer bounds passed to the second upstream front-shadow GradientDrawable. */
    fun secondFrontShadowBounds(
        frame: LegadoPageSimulationFrame,
        maxLength: Float,
        viewHeight: Int,
    ): LegadoPageSimulationShadowBounds {
        require(maxLength.isFinite() && maxLength > 0f && viewHeight > 0)
        val control = frame.control2
        val top = if (frame.corner.isRightTopOrLeftBottom) {
            control.y.toInt()
        } else {
            (control.y - 25f).toInt()
        }
        val bottom = if (frame.corner.isRightTopOrLeftBottom) {
            (control.y + 25f).toInt()
        } else {
            (control.y + 1f).toInt()
        }
        val adjustedY = if (control.y < 0f) control.y - viewHeight else control.y
        val distance = hypot(control.x.toDouble(), adjustedY.toDouble())
        val left: Int
        val right: Int
        if (distance > maxLength) {
            left = (control.x - 25f - distance).toInt()
            right = (control.x + maxLength - distance).toInt()
        } else {
            left = (control.x - maxLength).toInt()
            right = control.x.toInt()
        }
        return LegadoPageSimulationShadowBounds(left, top, right, bottom)
    }

    /**
     * Pinned SimulationPageDelegate uses LEFT_RIGHT/TOP_BOTTOM for right-top
     * and left-bottom corners, and RIGHT_LEFT/BOTTOM_TOP for the opposite pair.
     */
    fun reverseShadowGradient(corner: LegadoPageSimulationCorner): Boolean =
        !corner.isRightTopOrLeftBottom

    /** Returns a fresh gradient palette in the requested draw direction. */
    fun orientGradientColors(colors: IntArray, reverse: Boolean): IntArray =
        if (reverse) colors.reversedArray() else colors.copyOf()

    fun corner(width: Int, height: Int, x: Float, y: Float): LegadoPageSimulationCorner {
        require(width > 0 && height > 0 && x.isFinite() && y.isFinite())
        val cornerX = if (x <= width / 2f) 0 else width
        val cornerY = if (y <= height / 2f) 0 else height
        return LegadoPageSimulationCorner(
            cornerX, cornerY,
            (cornerX == 0 && cornerY == height) || (cornerY == 0 && cornerX == width),
        )
    }

    fun frame(
        width: Int,
        height: Int,
        touchX: Float,
        touchY: Float,
        corner: LegadoPageSimulationCorner,
    ): LegadoPageSimulationFrame? {
        if (width <= 0 || height <= 0 || !touchX.isFinite() || !touchY.isFinite()) return null
        val cx = corner.x.toFloat()
        val cy = corner.y.toFloat()
        var tx = if (abs(touchX) < 0.1f) if (touchX < 0f) -0.1f else 0.1f else touchX
        var ty = if (abs(touchY) < 0.1f) if (touchY < 0f) -0.1f else 0.1f else touchY
        if (hypot((tx - cx).toDouble(), (ty - cy).toDouble()) < 0.1) {
            tx = cx + if (cx <= 0f) 0.1f else -0.1f
            ty = cy + if (cy <= 0f) 0.1f else -0.1f
        }
        var middleX = (tx + cx) / 2f
        var middleY = (ty + cy) / 2f
        fun control2Y(mx: Float, my: Float): Float {
            val dy = cy - my
            val dx = cx - mx
            return my - dx * dx / if (dy == 0f) 0.1f else dy
        }
        var c1x = middleX - (cy - middleY) * (cy - middleY) /
            (cx - middleX).let { if (abs(it) < 0.1f) if (it < 0f) -0.1f else 0.1f else it }
        var c1y = cy
        var c2x = cx
        var c2y = control2Y(middleX, middleY)
        var s1x = c1x - (cx - c1x) / 2f
        if (tx > 0f && tx < width && (s1x < 0f || s1x > width)) {
            if (s1x < 0f) s1x = width - s1x
            val f1 = abs(cx - tx).coerceAtLeast(0.1f)
            val f2 = width * f1 / s1x.coerceAtLeast(0.1f)
            tx = abs(cx - f2)
            val f3 = abs(cx - tx) * abs(cy - ty) / f1
            ty = abs(cy - f3)
            middleX = (tx + cx) / 2f
            middleY = (ty + cy) / 2f
            c1x = middleX - (cy - middleY) * (cy - middleY) /
                (cx - middleX).let { if (abs(it) < 0.1f) if (it < 0f) -0.1f else 0.1f else it }
            c1y = cy
            c2x = cx
            c2y = control2Y(middleX, middleY)
            s1x = c1x - (cx - c1x) / 2f
        }
        val s1 = LegadoPageSimulationPoint(s1x, cy)
        val c1 = LegadoPageSimulationPoint(c1x, c1y)
        val c2 = LegadoPageSimulationPoint(c2x, c2y)
        val s2 = LegadoPageSimulationPoint(cx, c2y - (cy - c2y) / 2f)
        val touch = LegadoPageSimulationPoint(tx, ty)
        val distance = hypot((tx - cx).toDouble(), (ty - cy).toDouble()).toFloat()
        val e1 = intersection(touch, c1, s1, s2) ?: return null
        val e2 = intersection(touch, c2, s1, s2) ?: return null
        val v1 = LegadoPageSimulationPoint((s1.x + 2f * c1.x + e1.x) / 4f, (2f * c1.y + s1.y + e1.y) / 4f)
        val v2 = LegadoPageSimulationPoint((s2.x + 2f * c2.x + e2.x) / 4f, (2f * c2.y + s2.y + e2.y) / 4f)
        val degrees = Math.toDegrees(atan2((c1.x - cx).toDouble(), (c2.y - cy).toDouble())).toFloat()
        val points = listOf(touch, s1, c1, e1, s2, c2, e2, v1, v2)
        if (points.any { !it.x.isFinite() || !it.y.isFinite() } || !distance.isFinite() || distance <= 0f) return null
        return LegadoPageSimulationFrame(touch, corner, s1, c1, e1, s2, c2, e2, v1, v2, distance, degrees)
    }

    private fun intersection(
        p1: LegadoPageSimulationPoint,
        p2: LegadoPageSimulationPoint,
        p3: LegadoPageSimulationPoint,
        p4: LegadoPageSimulationPoint,
    ): LegadoPageSimulationPoint? {
        val denominator = (p1.x - p2.x) * (p3.y - p4.y) - (p1.y - p2.y) * (p3.x - p4.x)
        if (!denominator.isFinite() || abs(denominator) < 0.0001f) {
            val x = (p3.x + p4.x) / 2f
            val y = (p3.y + p4.y) / 2f
            return if (x.isFinite() && y.isFinite()) LegadoPageSimulationPoint(x, y) else null
        }
        val d1 = p1.x * p2.y - p1.y * p2.x
        val d2 = p3.x * p4.y - p3.y * p4.x
        val x = (d1 * (p3.x - p4.x) - (p1.x - p2.x) * d2) / denominator
        val y = (d1 * (p3.y - p4.y) - (p1.y - p2.y) * d2) / denominator
        return if (x.isFinite() && y.isFinite()) LegadoPageSimulationPoint(x, y) else null
    }
}
