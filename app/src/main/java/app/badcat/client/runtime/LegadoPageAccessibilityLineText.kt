package app.badcat.client.runtime

/**
 * Converts measured image placeholders into spoken text for the reader host description.
 * Positions are chapter UTF-16 offsets, matching the immutable measured column model.
 */
internal object LegadoPageAccessibilityLineText {
    fun build(line: LegadoPageTextLine): String {
        var text = line.text
        val images = line.columns.filterIsInstance<LegadoPageImageColumn>()
            .sortedBy { it.chapterStart }
        // Replace from the end: expanding an earlier alt label must not shift the
        // chapter-relative UTF-16 offsets of later image placeholders.
        images.asReversed().forEach { image ->
            val localOffset = image.chapterStart - line.chapterPosition
            if (localOffset in text.indices && text[localOffset] in IMAGE_PLACEHOLDERS) {
                val label = when (val alt = image.altText) {
                    "" -> "" // Explicitly decorative HTML image.
                    null -> IMAGE_FALLBACK
                    else -> alt
                }
                text = text.replaceRange(localOffset, localOffset + 1, label)
            }
        }
        if (text.isNotEmpty() && (text.isNotBlank() || images.any { !it.altText.isNullOrEmpty() })) return text
        if (!line.isImage) return ""
        val labels = images.filterNot { it.altText == "" }
            .map { it.altText?.takeIf(String::isNotEmpty) ?: IMAGE_FALLBACK }
        return labels.joinToString("，")
    }

    private val IMAGE_PLACEHOLDERS = setOf('袮', '祢', '꧁', '\uFFFC')
    private const val IMAGE_FALLBACK = "图片"
}
