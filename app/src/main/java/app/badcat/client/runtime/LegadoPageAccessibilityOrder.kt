package app.badcat.client.runtime

/**
 * Deterministic TalkBack traversal order for targets sharing a chapter UTF-16 position.
 *
 * URLSpan targets use their source range and URL as their stable tie-break identity; non-link
 * targets use their immutable measured occurrence. No viewport enumeration order or virtual-ID
 * allocation order participates in traversal.
 */
internal object LegadoPageAccessibilityOrder {
    data class Key(
        val sortPositionUtf16: Int,
        val identity: LegadoPageAccessibilityVirtualId.Identity,
    ) : Comparable<Key> {
        init {
            require(sortPositionUtf16 >= 0)
        }

        override fun compareTo(other: Key): Int {
            compareValues(sortPositionUtf16, other.sortPositionUtf16).let { if (it != 0) return it }
            compareValues(identity.kind.ordinal, other.identity.kind.ordinal).let { if (it != 0) return it }
            compareValues(identity.chapterStartUtf16, other.identity.chapterStartUtf16).let { if (it != 0) return it }
            compareValues(identity.chapterEndUtf16, other.identity.chapterEndUtf16).let { if (it != 0) return it }

            val firstOccurrence = identity.occurrence
            val secondOccurrence = other.identity.occurrence
            compareValues(firstOccurrence?.pageIndex, secondOccurrence?.pageIndex).let { if (it != 0) return it }
            compareValues(firstOccurrence?.lineIndex, secondOccurrence?.lineIndex).let { if (it != 0) return it }
            compareValues(firstOccurrence?.columnIndex, secondOccurrence?.columnIndex).let { if (it != 0) return it }

            val commonSize = minOf(identity.semanticParts.size, other.identity.semanticParts.size)
            for (index in 0 until commonSize) {
                compareValues(identity.semanticParts[index], other.identity.semanticParts[index])
                    .let { if (it != 0) return it }
            }
            return compareValues(identity.semanticParts.size, other.identity.semanticParts.size)
        }
    }
}
