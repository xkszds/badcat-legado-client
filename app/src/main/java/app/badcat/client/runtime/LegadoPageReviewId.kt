package app.badcat.client.runtime

/**
 * Resolves the callback paragraph ID exactly as pinned ContentTextView does.
 *
 * The measured reader represents the title line as paragraph zero, whereas the
 * upstream callback receives its own title paragraph number. For body lines,
 * subtract the captured title offset only when the result remains positive;
 * otherwise preserve the original paragraph number (the upstream fallback).
 */
internal object LegadoPageReviewId {
    const val TITLE_REVIEW_ID = -1
    fun resolve(paragraphNumber: Int, isTitle: Boolean, titleOffset: Int = 1): Int {
        require(paragraphNumber >= 0) { "Paragraph number cannot be negative" }
        require(titleOffset in 0..2) { "Review title offset must match the pinned chapter-layout range" }
        if (isTitle) return TITLE_REVIEW_ID
        val offsetReviewId = paragraphNumber - titleOffset
        return if (offsetReviewId > 0) offsetReviewId else paragraphNumber
    }
}
