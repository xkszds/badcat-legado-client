package app.badcat.client

/** Stable paragraph identity and viewport-relative pixel offset returned by the WebView. */
internal data class ReaderViewportSnapshot(
    val itemId: String,
    val offsetPx: Int,
) {
    companion object {
        private val resultPattern = Regex(
            """^\s*\{\s*"id"\s*:\s*"(p:\d+:\d+)"\s*,\s*"offset"\s*:\s*(-?\d+)\s*}\s*$"""
        )

        fun parseEvaluationResult(result: String?): ReaderViewportSnapshot? {
            val match = result?.let(resultPattern::matchEntire) ?: return null
            val offset = match.groupValues[2].toIntOrNull() ?: return null
            return ReaderViewportSnapshot(match.groupValues[1], offset)
        }
    }
}
