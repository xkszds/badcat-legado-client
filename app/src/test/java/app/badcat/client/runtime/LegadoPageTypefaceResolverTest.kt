package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageTypefaceResolverTest {
    @Test
    fun titleSizeUsesPinnedAdditiveOffsetRatherThanAbsoluteRatio() {
        assertEquals(18f, LegadoPageTypefaceResolver.titleTextSizeSp(18f, 0), 0f)
        assertEquals(22f, LegadoPageTypefaceResolver.titleTextSizeSp(18f, 4), 0f)
        assertEquals(16f, LegadoPageTypefaceResolver.titleTextSizeSp(18f, -2), 0f)
    }

    @Test
    fun bodyWeightMatchesPinnedBoldLightAndNormalValues() {
        assertEquals(1, LegadoPageTypefaceResolver.bodyWeightValue(1))
        assertEquals(300, LegadoPageTypefaceResolver.bodyWeightValue(2))
        assertEquals(0, LegadoPageTypefaceResolver.bodyWeightValue(0))
        assertEquals(0, LegadoPageTypefaceResolver.bodyWeightValue(-1))
    }

    @Test
    fun unsetTitleWeightFollowsPinnedTextBoldFallback() {
        assertEquals(1, LegadoPageTypefaceResolver.titleWeightValue(-1, 0))
        assertEquals(1, LegadoPageTypefaceResolver.titleWeightValue(-1, 1))
        assertEquals(0, LegadoPageTypefaceResolver.titleWeightValue(-1, 2))
        assertEquals(0, LegadoPageTypefaceResolver.titleWeightValue(0, 1))
        assertEquals(1, LegadoPageTypefaceResolver.titleWeightValue(1, 2))
        assertEquals(300, LegadoPageTypefaceResolver.titleWeightValue(2, 0))
    }
}
