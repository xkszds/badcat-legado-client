package app.badcat.client

/** Whitelisted, bounded typography preferences used by the reader HTML renderer. */
internal data class ReaderLayoutOptions(
    val fontFamilyCss: String,
    val textAlignCss: String,
    val textIndentEm: Float,
    val paragraphSpacingEm: Float,
    val horizontalPaddingDp: Int,
) {
    companion object {
        fun normalize(
            fontFamily: String,
            textAlignment: String,
            textIndentEm: Float,
            paragraphSpacingEm: Float,
            horizontalPaddingDp: Int,
        ): ReaderLayoutOptions {
            val safeFont = when (fontFamily) {
                "serif" -> "serif"
                "monospace" -> "monospace"
                else -> "sans-serif"
            }
            val safeAlignment = when (textAlignment) {
                "left" -> "left"
                "center" -> "center"
                else -> "justify"
            }
            val indent = if (textIndentEm.isFinite()) textIndentEm.coerceIn(0f, 2.5f) else 2f
            val spacing = if (paragraphSpacingEm.isFinite()) {
                paragraphSpacingEm.coerceIn(0.5f, 2.5f)
            } else 1.15f
            val safePadding = if (horizontalPaddingDp <= 0) 20 else horizontalPaddingDp.coerceIn(8, 40)
            return ReaderLayoutOptions(
                fontFamilyCss = safeFont,
                textAlignCss = safeAlignment,
                textIndentEm = indent,
                paragraphSpacingEm = spacing,
                horizontalPaddingDp = safePadding,
            )
        }
    }
}
