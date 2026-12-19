package app.badcat.client.runtime

import java.util.Collections

/**
 * Immutable chapter-level segmentation before any text shaping or page assembly.
 *
 * Mirrors the pinned TextChapterLayout body dispatch: special [newpage] blocks,
 * opt-in <usehtml> blocks, and ordinary text paragraphs. Image matches retain
 * their exact UTF-16 source ranges so the later measured-column stage can map
 * inline ImageColumn placeholders without guessing offsets or downloading files.
 *
 * This planner is deliberately side-effect free. It does not resolve image sizes,
 * populate image caches, mutate BookChapter, or consult reader globals.
 */
internal object LegadoPageChapterContentPlan {

    // Kept byte-for-byte equivalent in matching behavior to AppPattern.imgPattern.
    private val imagePattern = Regex("""<img[^>]*src="([^"]*(?:"[^>]+\})?)"[^>]*>""")

    enum class Kind { TEXT, HTML, PAGE_BREAK }

    data class ImageReference(
        val source: String,
        val startUtf16: Int,
        val endUtf16: Int,
        val tag: String,
    ) {
        init {
            require(source.isNotBlank())
            require(startUtf16 >= 0 && endUtf16 > startUtf16)
            require(tag.length == endUtf16 - startUtf16)
        }
    }

    data class Block(
        val index: Int,
        val kind: Kind,
        val sourceText: String,
        val sourceStartUtf16: Int,
        val sourceLengthUtf16: Int,
        val images: List<ImageReference>,
    ) {
        init {
            require(index >= 0 && sourceStartUtf16 >= 0 && sourceLengthUtf16 >= 0)
            require(kind != Kind.PAGE_BREAK || sourceText.trim() == "[newpage]")
            require(images.zipWithNext().all { (a, b) -> a.startUtf16 <= b.startUtf16 })
            require(images.all { it.endUtf16 <= sourceLengthUtf16 })
        }
    }

    data class Plan(val blocks: List<Block>, val sourceLengthUtf16: Int) {
        init {
            require(sourceLengthUtf16 >= 0)
            require(blocks.map { it.index } == blocks.indices.toList())
            require(blocks.all {
                it.sourceStartUtf16.toLong() + it.sourceLengthUtf16 <= sourceLengthUtf16
            })
        }
    }

    fun create(contents: List<String>, adaptSpecialStyle: Boolean): Plan {
        val blocks = ArrayList<Block>(contents.size)
        var sourceOffset = 0
        contents.forEachIndexed { index, source ->
            val trimmed = source.trim()
            val kind = when {
                adaptSpecialStyle && trimmed == "[newpage]" -> Kind.PAGE_BREAK
                adaptSpecialStyle && trimmed.startsWith("<usehtml>") -> Kind.HTML
                else -> Kind.TEXT
            }
            val html = if (kind == Kind.HTML) extractUseHtmlBody(trimmed) else null
            val images = if (kind == Kind.TEXT) {
                imagePattern.findAll(source).mapNotNull { match ->
                    val imageSource = match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    ImageReference(
                        source = imageSource,
                        startUtf16 = match.range.first,
                        endUtf16 = match.range.last + 1,
                        tag = match.value,
                    )
                }.toList()
            } else {
                emptyList()
            }
            blocks += Block(
                index = index,
                kind = kind,
                sourceText = html ?: source,
                sourceStartUtf16 = sourceOffset,
                sourceLengthUtf16 = source.length,
                images = Collections.unmodifiableList(images),
            )
            // TextChapterLayout appends one layout newline after each body item.
            sourceOffset += source.length + 1
        }
        return Plan(Collections.unmodifiableList(blocks), sourceOffset)
    }

    private fun extractUseHtmlBody(value: String): String {
        val closingTagStart = value.lastIndexOf('<')
        return if (closingTagStart > "<usehtml>".length) {
            value.substring("<usehtml>".length, closingTagStart)
        } else {
            value
        }
    }
}
