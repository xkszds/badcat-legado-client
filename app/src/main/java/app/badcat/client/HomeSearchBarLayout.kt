package app.badcat.client

/** Shared, bounded layout preferences for the home and dedicated search bars. */
internal object HomeSearchBarLayout {
    const val DEFAULT_TOP_SPACING_DP = 24
    const val DEFAULT_HEIGHT_DP = 40

    val POSITION_OPTIONS = listOf(8, 24, 40)
    val HEIGHT_OPTIONS = listOf(34, 38, 40, 42, 46)

    fun normalizeTopSpacing(value: Int): Int =
        value.takeIf { it in POSITION_OPTIONS } ?: DEFAULT_TOP_SPACING_DP

    fun normalizeHeight(value: Int): Int =
        value.coerceIn(34, 46)
}
