package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSearchBarLayoutTest {

    @Test
    fun homePositionOptionsUseThreeDistinctPositionsAndMigrateLegacyValues() {
        assertEquals(listOf(8, 24, 40), HomeSearchBarLayout.POSITION_OPTIONS)
        assertEquals(24, HomeSearchBarLayout.DEFAULT_TOP_SPACING_DP)
        assertEquals(8, HomeSearchBarLayout.normalizeTopSpacing(8))
        assertEquals(24, HomeSearchBarLayout.normalizeTopSpacing(24))
        assertEquals(40, HomeSearchBarLayout.normalizeTopSpacing(40))
        assertEquals(24, HomeSearchBarLayout.normalizeTopSpacing(4))
        assertEquals(24, HomeSearchBarLayout.normalizeTopSpacing(12))
        assertEquals(24, HomeSearchBarLayout.normalizeTopSpacing(58))
    }

    @Test
    fun searchBarHeightIsSharedAndBoundedAcrossHomeAndResults() {
        assertEquals(listOf(34, 38, 40, 42, 46), HomeSearchBarLayout.HEIGHT_OPTIONS)
        assertEquals(40, HomeSearchBarLayout.DEFAULT_HEIGHT_DP)
        assertEquals(34, HomeSearchBarLayout.normalizeHeight(20))
        assertEquals(34, HomeSearchBarLayout.normalizeHeight(34))
        assertEquals(40, HomeSearchBarLayout.normalizeHeight(40))
        assertEquals(46, HomeSearchBarLayout.normalizeHeight(46))
        assertEquals(46, HomeSearchBarLayout.normalizeHeight(80))
    }
}
