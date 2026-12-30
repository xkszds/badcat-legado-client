package app.badcat.client.runtime

/**
 * Chapter-scoped, collision-free registry for Android AccessibilityNodeProvider virtual IDs.
 *
 * UTF-16 positions alone are not unique: distinct interactive columns can begin at the same
 * position. IDs are assigned to exact semantic identities and retained until the chapter is
 * replaced/cleared. Viewport enumeration order and geometry never participate.
 */
internal object LegadoPageAccessibilityVirtualId {
    enum class Kind { LINK, HTML, BUTTON, IMAGE, REVIEW }

    /**
     * Stable address in the immutable measured chapter graph. Unlike viewport coordinates,
     * page/line/column indices do not change while a published chapter is scrolled.
     */
    data class Occurrence(
        val pageIndex: Int,
        val lineIndex: Int,
        val columnIndex: Int,
    ) {
        init {
            require(pageIndex >= 0 && lineIndex >= 0 && columnIndex >= 0)
        }
    }

    data class Identity(
        val kind: Kind,
        val chapterStartUtf16: Int,
        val chapterEndUtf16: Int,
        val semanticParts: List<String?>,
        /** Null only for a URLSpan whose own source range is the stable occurrence identity. */
        val occurrence: Occurrence? = null,
    ) {
        init {
            require(chapterStartUtf16 >= 0 && chapterEndUtf16 >= chapterStartUtf16)
        }
    }

    class Registry {
        private val ids = LinkedHashMap<Identity, Int>()
        private var nextId = 1

        fun idFor(identity: Identity): Int {
            return ids[identity] ?: run {
                check(nextId > 0) { "Accessibility virtual ID space exhausted for this chapter" }
                val assigned = nextId
                check(assigned > 0 && assigned != -1) {
                    "Accessibility virtual ID collided with the host view sentinel"
                }
                check(nextId < Int.MAX_VALUE) { "Accessibility virtual ID space exhausted for this chapter" }
                nextId += 1
                ids[identity] = assigned
                assigned
            }
        }

        /** Drops chapter mappings but never recycles IDs while this host View is alive. */
        fun clear() {
            ids.clear()
        }

        internal val size: Int get() = ids.size
    }

    fun identityFor(
        column: LegadoPageMeasuredColumn,
        sortPositionUtf16: Int,
        occurrence: Occurrence,
    ): Identity {
        val typed = column as? LegadoPageTypedColumn
        val start = typed?.chapterStart ?: sortPositionUtf16
        val end = typed?.chapterEnd ?: sortPositionUtf16
        return when (column) {
            is LegadoPageHtmlColumn -> {
                val spanStart = column.linkSpanStartUtf16
                val spanEnd = column.linkSpanEndUtf16
                if (!column.linkUrl.isNullOrBlank() && spanStart != null && spanEnd != null && spanEnd > spanStart) {
                    Identity(Kind.LINK, spanStart, spanEnd, listOf(column.linkUrl))
                } else {
                    Identity(Kind.HTML, start, end, listOf(column.linkUrl, column.text), occurrence)
                }
            }
            is LegadoPageButtonColumn ->
                Identity(Kind.BUTTON, start, end, listOf(column.action, column.label), occurrence)
            is LegadoPageImageColumn ->
                Identity(
                    Kind.IMAGE, start, end,
                    listOf(column.source, column.click, column.altText, column.reviewCount?.toString()),
                    occurrence,
                )
            is LegadoPageReviewColumn ->
                Identity(
                    Kind.REVIEW, sortPositionUtf16, sortPositionUtf16,
                    listOf(column.reviewKey, column.reviewId.toString(), column.count.toString()),
                    occurrence,
                )
            else -> error("Unsupported interactive accessibility column: ${column::class.java.name}")
        }
    }
}
