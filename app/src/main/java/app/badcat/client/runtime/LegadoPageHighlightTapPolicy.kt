package app.badcat.client.runtime

/**
 * Mirrors the pinned ContentTextView highlight trigger contract for saved
 * selection highlights while keeping tap timing and slop independent of View.
 */
internal class LegadoPageHighlightTapPolicy {
    data class Target(
        val pageIndex: Int,
        val startUtf16: Int,
        val endUtf16: Int,
        val ruleId: Long? = null,
    ) {
        init {
            require(pageIndex >= 0 && startUtf16 >= 0 && endUtf16 > startUtf16)
        }
    }

    enum class Decision { NOT_HANDLED, CONSUMED, OPEN }

    private data class PendingTap(
        val target: Target,
        val atMs: Long,
        val xPx: Float,
        val yPx: Float,
    )

    private var pendingTap: PendingTap? = null

    fun cancel() {
        pendingTap = null
    }

    fun onTap(
        trigger: String,
        target: Target?,
        nowMs: Long,
        xPx: Float,
        yPx: Float,
        doubleTapTimeoutMs: Long,
        doubleTapSlopPx: Float,
    ): Decision {
        val previous = pendingTap
        pendingTap = null
        if (target == null || trigger == "off" || trigger == "longPress") {
            return Decision.NOT_HANDLED
        }
        if (trigger != "doubleTap") return Decision.OPEN
        if (!xPx.isFinite() || !yPx.isFinite() ||
            !doubleTapSlopPx.isFinite() || doubleTapSlopPx < 0f ||
            doubleTapTimeoutMs < 0L
        ) return Decision.NOT_HANDLED

        if (previous != null && previous.target == target && nowMs >= previous.atMs &&
            nowMs - previous.atMs <= doubleTapTimeoutMs
        ) {
            val dx = xPx - previous.xPx
            val dy = yPx - previous.yPx
            if (dx * dx + dy * dy <= doubleTapSlopPx * doubleTapSlopPx) {
                return Decision.OPEN
            }
        }
        pendingTap = PendingTap(target, nowMs, xPx, yPx)
        return Decision.CONSUMED
    }

    companion object {
        fun shouldOpenOnLongPress(
            trigger: String,
            isHtmlLink: Boolean,
            hasHighlight: Boolean,
        ): Boolean {
            if (!hasHighlight || trigger == "off") return false
            return trigger == "longPress" || (isHtmlLink && trigger != "doubleTap")
        }
    }
}
