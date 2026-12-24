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
                val label = image.altText?.takeIf(String::isNotEmpty) ?: IMAGE_FALLBACK
                text = text.replaceRange(localOffset, localOffset + 1, label)
            }
        }
        if (text.isNotEmpty() && (text.isNotBlank() || images.any { !it.altText.isNullOrEmpty() })) return text
        if (!line.isImage) return ""
        val labels = images.map { it.altText?.takeIf(String::isNotEmpty) ?: IMAGE_FALLBACK }
        return if (images.any { !it.altText.isNullOrEmpty() }) labels.joinToString("，") else IMAGE_FALLBACK
    }

    private val IMAGE_PLACEHOLDERS = setOf('袮', '祢', '꧁', '\uFFFC')
    private const val IMAGE_FALLBACK = "图片"
}
