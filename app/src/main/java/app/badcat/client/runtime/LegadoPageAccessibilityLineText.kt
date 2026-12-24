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
        images.forEach { image ->
            val localOffset = image.chapterStart - line.chapterPosition
            if (localOffset in text.indices && text[localOffset] in IMAGE_PLACEHOLDERS) {
                val label = image.altText?.trim()?.takeIf(String::isNotEmpty) ?: IMAGE_FALLBACK
                text = text.replaceRange(localOffset, localOffset + 1, label)
            }
        }
        if (text.isNotBlank()) return text
        if (!line.isImage) return ""
        return images.joinToString("，") {
            it.altText?.trim()?.takeIf(String::isNotEmpty) ?: IMAGE_FALLBACK
        }.ifBlank { IMAGE_FALLBACK }
    }

    private val IMAGE_PLACEHOLDERS = setOf('袮', '꧁', '\uFFFC')
    private const val IMAGE_FALLBACK = "图片"
}
