package app.badcat.client.runtime

/**
 * Mirrors the pinned ContentTextView image-click modes without coupling the
 * measured Canvas view to Activity/PhotoDialog implementations.
 */
internal class LegadoPageImageClickPolicy {
    enum class Decision { PREVIEW, DISPATCH, CONSUME, IGNORE }

    private var lastClickAtMs: Long? = null
    private var doubleClick = false

    /**
     * Accessibility ACTION_CLICK is already a semantic activation (TalkBack has
     * performed its double-tap gesture). Apply the configured mode without
     * requiring a second physical click or mutating the touch debounce window.
     */
    fun decideAccessibility(mode: String?, hasClickScript: Boolean): Decision = when (mode) {
        "1" -> Decision.PREVIEW
        "2" -> Decision.DISPATCH
        "3" -> Decision.IGNORE
        "4" -> if (hasClickScript) Decision.DISPATCH else Decision.IGNORE
        else -> if (hasClickScript) Decision.DISPATCH else Decision.IGNORE
    }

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
                else -> Decision.IGNORE
            }
            else -> if (!debounceClick && hasClickScript) Decision.DISPATCH else Decision.IGNORE
        }
    }

    private companion object {
        const val CLICK_DEBOUNCE_MS = 300L
    }
}
