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
        val altText: String? = null,
    ) {
        init {
            require(source.isNotEmpty())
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
        /** Absolute source offset of sourceText; differs from sourceStart for extracted <usehtml> bodies. */
        val sourceTextStartUtf16: Int,
        /** UTF-16 length of sourceText in the original, untransformed block. */
        val sourceTextLengthUtf16: Int,
        val images: List<ImageReference>,
    ) {
        init {
            require(index >= 0 && sourceStartUtf16 >= 0 && sourceLengthUtf16 >= 0)
            require(sourceTextStartUtf16 >= sourceStartUtf16)
            require(sourceTextLengthUtf16 >= 0)
            require(sourceTextStartUtf16.toLong() + sourceTextLengthUtf16 <=
                sourceStartUtf16.toLong() + sourceLengthUtf16)
            require(sourceText.length == sourceTextLengthUtf16)
            require(kind != Kind.PAGE_BREAK || sourceText.trim() == "[newpage]")
            require(images.zipWithNext().all { (a, b) -> a.endUtf16 <= b.startUtf16 })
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
            val trimStartUtf16 = source.length - source.trimStart().length
            val trimmed = source.trim()
            val kind = when {
                adaptSpecialStyle && trimmed == "[newpage]" -> Kind.PAGE_BREAK
                adaptSpecialStyle && trimmed.startsWith("<usehtml>") -> Kind.HTML
                else -> Kind.TEXT
            }
            val html = if (kind == Kind.HTML) extractUseHtmlBody(trimmed, trimStartUtf16) else null
            val sourceText = html?.text ?: source
            val sourceTextStart = html?.let { Math.addExact(sourceOffset, it.sourceStartUtf16) } ?: sourceOffset
            val images = if (kind == Kind.TEXT) {
                imagePattern.findAll(source).mapNotNull { match ->
                    val imageSource = LegadoPageExternalStylesheetResolver
                        .parseHtmlAttributes(match.value)["src"]
                        ?.let { LegadoPageExternalStylesheetResolver.normalizeHtmlUrlAttribute(it) }
                        ?.takeIf(String::isNotEmpty)
                        ?: return@mapNotNull null
                    ImageReference(
                        source = imageSource,
                        startUtf16 = match.range.first,
                        endUtf16 = match.range.last + 1,
                        tag = match.value,
                        altText = LegadoPageHtmlSpannedParser.collectImageAltTexts(match.value)
                            .values.firstOrNull()?.firstOrNull(),
                    )
                }.toList()
            } else {
                emptyList()
            }
            blocks += Block(
                index = index,
                kind = kind,
                sourceText = sourceText,
                sourceStartUtf16 = sourceOffset,
                sourceLengthUtf16 = source.length,
                sourceTextStartUtf16 = sourceTextStart,
                sourceTextLengthUtf16 = sourceText.length,
                images = Collections.unmodifiableList(images),
            )
            // TextChapterLayout appends one layout newline after each body item.
            sourceOffset += source.length
            if (index < contents.lastIndex) sourceOffset += 1
        }
        return Plan(Collections.unmodifiableList(blocks), sourceOffset)
    }

    private data class ExtractedHtmlBody(
        val text: String,
        val sourceStartUtf16: Int,
    )

    private fun extractUseHtmlBody(value: String, trimmedSourceStartUtf16: Int): ExtractedHtmlBody {
        val closingTagStart = value.lastIndexOf('<')
        return if (closingTagStart > "<usehtml>".length) {
            val bodyStart = "<usehtml>".length
            ExtractedHtmlBody(
                text = value.substring(bodyStart, closingTagStart),
                sourceStartUtf16 = trimmedSourceStartUtf16 + bodyStart,
            )
        } else {
            ExtractedHtmlBody(
                text = value,
                sourceStartUtf16 = trimmedSourceStartUtf16,
            )
        }
    }
}
