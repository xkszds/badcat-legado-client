package app.badcat.client.runtime

/**
 * Encodes a measured chapter UTF-16 position as a stable positive virtual view ID.
 *
 * Valid chapter positions are non-negative Int offsets whose maximum valid index is
 * Int.MAX_VALUE - 1, so adding one is injective and never returns View.NO_ID (-1).
 */
internal object LegadoPageAccessibilityVirtualId {
    fun fromChapterPosition(positionUtf16: Int): Int {
        require(positionUtf16 >= 0 && positionUtf16 < Int.MAX_VALUE) {
            "Chapter UTF-16 position is outside the virtual ID range"
        }
        return positionUtf16 + 1
    }
}
