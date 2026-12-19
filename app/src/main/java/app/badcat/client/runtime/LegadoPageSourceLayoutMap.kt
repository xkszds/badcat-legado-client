package app.badcat.client.runtime

import java.util.Collections

/**
 * Bidirectional UTF-16 coordinate map between original chapter input and the
 * transformed string measured by the page producer.
 *
 * Source-backed spans preserve one-to-one offsets. Replacements (for example an
 * image tag represented by one layout placeholder) map their interior to the
 * placeholder anchor. Removed spans (for example [newpage] markup) consume source
 * coordinates but no layout coordinates. Synthetic layout spans (for example the
 * paragraph newline appended by TextChapterLayout) retain an explicit source anchor.
 *
 * The map performs no parsing, image lookup, cache access, or reader-state mutation.
 */
internal class LegadoPageSourceLayoutMap private constructor(
    val sourceLengthUtf16: Int,
    val layoutLengthUtf16: Int,
    private val segments: List<Segment>,
) {

    private enum class Kind { SOURCE, REPLACEMENT, REMOVED, SYNTHETIC }

    private data class Segment(
        val sourceStart: Int,
        val sourceEnd: Int,
        val layoutStart: Int,
        val layoutEnd: Int,
        val kind: Kind,
    )

    /** Maps an original-source UTF-16 boundary to its measured-layout boundary. */
    fun sourceToLayout(sourceOffsetUtf16: Int): Int? {
        if (sourceOffsetUtf16 !in 0..sourceLengthUtf16) return null
        if (sourceOffsetUtf16 == sourceLengthUtf16) return layoutLengthUtf16
        val segment = segments.firstOrNull {
            it.sourceStart <= sourceOffsetUtf16 && sourceOffsetUtf16 < it.sourceEnd
        } ?: return null
        return when (segment.kind) {
            Kind.SOURCE -> segment.layoutStart + (sourceOffsetUtf16 - segment.sourceStart)
            Kind.REPLACEMENT, Kind.REMOVED -> segment.layoutStart
            Kind.SYNTHETIC -> segment.sourceStart
        }
    }

    /**
     * Maps a measured-layout UTF-16 boundary back to original source.
     *
     * At a boundary shared by adjacent segments, the following segment wins. This
     * intentionally skips removed source markup before the next visible character.
     */
    fun layoutToSource(layoutOffsetUtf16: Int): Int? {
        if (layoutOffsetUtf16 !in 0..layoutLengthUtf16) return null
        val segment = segments.firstOrNull {
            it.layoutStart <= layoutOffsetUtf16 && layoutOffsetUtf16 < it.layoutEnd
        }
        if (segment != null) {
            return when (segment.kind) {
                Kind.SOURCE -> segment.sourceStart + (layoutOffsetUtf16 - segment.layoutStart)
                Kind.REPLACEMENT -> segment.sourceStart
                Kind.SYNTHETIC -> segment.sourceStart
                Kind.REMOVED -> null
            }
        }
        if (layoutOffsetUtf16 == layoutLengthUtf16) {
            val last = segments.lastOrNull { it.layoutEnd > it.layoutStart } ?: return 0
            return when (last.kind) {
                Kind.SOURCE, Kind.REPLACEMENT -> last.sourceEnd
                Kind.SYNTHETIC -> last.sourceStart
                Kind.REMOVED -> null
            }
        }
        return null
    }

    class Builder(private val sourceLengthUtf16: Int) {
        private val segments = ArrayList<Segment>()
        private var sourceCursor = 0
        private var layoutCursor = 0

        init {
            require(sourceLengthUtf16 >= 0)
        }

        fun appendSource(lengthUtf16: Int): Builder {
            require(lengthUtf16 > 0)
            val sourceEnd = checkedSourceEnd(lengthUtf16)
            segments += Segment(sourceCursor, sourceEnd, layoutCursor,
                Math.addExact(layoutCursor, lengthUtf16), Kind.SOURCE)
            sourceCursor = sourceEnd
            layoutCursor = Math.addExact(layoutCursor, lengthUtf16)
            return this
        }

        /** Replaces a non-empty source range with a non-empty measured placeholder. */
        fun appendReplacement(sourceLengthUtf16: Int, layoutLengthUtf16: Int = 1): Builder {
            require(sourceLengthUtf16 > 0 && layoutLengthUtf16 > 0)
            val sourceEnd = checkedSourceEnd(sourceLengthUtf16)
            val layoutEnd = Math.addExact(layoutCursor, layoutLengthUtf16)
            segments += Segment(sourceCursor, sourceEnd, layoutCursor, layoutEnd, Kind.REPLACEMENT)
            sourceCursor = sourceEnd
            layoutCursor = layoutEnd
            return this
        }

        /** Appends measured characters that have no source characters of their own. */
        fun appendSynthetic(
            layoutLengthUtf16: Int,
            sourceAnchorUtf16: Int = sourceCursor,
        ): Builder {
            require(layoutLengthUtf16 > 0)
            require(sourceAnchorUtf16 in 0..sourceCursor)
            val layoutEnd = Math.addExact(layoutCursor, layoutLengthUtf16)
            segments += Segment(sourceAnchorUtf16, sourceAnchorUtf16, layoutCursor, layoutEnd, Kind.SYNTHETIC)
            layoutCursor = layoutEnd
            return this
        }

        /** Removes a source range without advancing the measured-layout cursor. */
        fun skipSource(lengthUtf16: Int): Builder {
            require(lengthUtf16 > 0)
            val sourceEnd = checkedSourceEnd(lengthUtf16)
            segments += Segment(sourceCursor, sourceEnd, layoutCursor, layoutCursor, Kind.REMOVED)
            sourceCursor = sourceEnd
            return this
        }

        fun appendMap(map: LegadoPageSourceLayoutMap): Builder {
            val sourceBase = sourceCursor
            map.segments.forEach { segment ->
                when (segment.kind) {
                    Kind.SOURCE -> appendSource(segment.sourceEnd - segment.sourceStart)
                    Kind.REPLACEMENT -> appendReplacement(segment.sourceEnd - segment.sourceStart, segment.layoutEnd - segment.layoutStart)
                    Kind.REMOVED -> skipSource(segment.sourceEnd - segment.sourceStart)
                    Kind.SYNTHETIC -> appendSynthetic(segment.layoutEnd - segment.layoutStart, sourceBase + segment.sourceStart)
                }
            }
            return this
        }

        fun build(): LegadoPageSourceLayoutMap {
            require(sourceCursor == sourceLengthUtf16) {
                "Source map is incomplete: consumed $sourceCursor of $sourceLengthUtf16 UTF-16 units"
            }
            return LegadoPageSourceLayoutMap(
                sourceLengthUtf16 = sourceLengthUtf16,
                layoutLengthUtf16 = layoutCursor,
                segments = Collections.unmodifiableList(segments.toList()),
            )
        }

        private fun checkedSourceEnd(lengthUtf16: Int): Int {
            val end = Math.addExact(sourceCursor, lengthUtf16)
            require(end <= sourceLengthUtf16) { "Source map exceeds the original chapter range" }
            return end
        }
    }
}
