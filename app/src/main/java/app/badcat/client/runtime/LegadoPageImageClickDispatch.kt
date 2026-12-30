package app.badcat.client.runtime

/**
 * Converts an image-click policy decision into the actual callback outcome.
 * Accessibility activation does not report a click when a handler is absent,
 * and does not expose physical first-tap consumption as a completed action.
 */
internal object LegadoPageImageClickDispatch {
    fun dispatch(
        decision: LegadoPageImageClickPolicy.Decision,
        consumeFirstTap: Boolean,
        onPreview: (() -> Unit)?,
        onScript: (() -> Unit)?,
    ): Boolean = when (decision) {
        LegadoPageImageClickPolicy.Decision.PREVIEW ->
            onPreview?.let { it(); true } ?: false
        LegadoPageImageClickPolicy.Decision.DISPATCH ->
            onScript?.let { it(); true } ?: false
        LegadoPageImageClickPolicy.Decision.CONSUME -> consumeFirstTap
        LegadoPageImageClickPolicy.Decision.IGNORE -> false
    }
}
