package app.badcat.client.runtime

/**
 * Mirrors the pinned ContentTextView image-click modes without coupling the
 * measured Canvas view to Activity/PhotoDialog implementations.
 */
internal class LegadoPageImageClickPolicy {
    enum class Decision { PREVIEW, DISPATCH, CONSUME, IGNORE }

    private var lastClickAtMs: Long? = null
    private var doubleClick = false

    fun decide(mode: String?, isImage: Boolean, hasClickScript: Boolean, nowMs: Long): Decision {
        val previous = lastClickAtMs
        val debounceClick = previous != null && nowMs - previous < CLICK_DEBOUNCE_MS
        lastClickAtMs = nowMs
        doubleClick = if (debounceClick) !doubleClick else false
        if (!isImage) return Decision.IGNORE

        return when (mode) {
            "1" -> Decision.PREVIEW
            "2" -> if (debounceClick) Decision.IGNORE else Decision.DISPATCH
            "3" -> Decision.IGNORE
            "4" -> when {
                !doubleClick -> Decision.CONSUME
                hasClickScript -> Decision.DISPATCH
                else -> Decision.CONSUME
            }
            else -> if (!debounceClick && hasClickScript) Decision.DISPATCH else Decision.IGNORE
        }
    }

    private companion object {
        const val CLICK_DEBOUNCE_MS = 300L
    }
}
