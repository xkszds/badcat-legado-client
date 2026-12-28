package app.badcat.client

/** Stable native Canvas paragraph identity and viewport-relative offset. */
internal data class ReaderViewportSnapshot(
    val itemId: String,
    val offsetPx: Int,
)
