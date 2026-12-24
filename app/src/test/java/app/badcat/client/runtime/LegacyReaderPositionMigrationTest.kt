package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyReaderPositionMigrationTest {
    @Test
    fun pixelOnlyLegacyProgressRequiresOneTimeDomAnchorMigration() {
        assertTrue(LegacyReaderPositionMigration.requiresDomAnchorMigration(
            legacyScrollY = 480, savedSourcePosition = -1, savedNativePage = -1,
            hasResolvableViewportAnchor = false,
        ))
    }

    @Test
    fun existingNativeOrResolvableParagraphAnchorsSkipLegacyMigration() {
        assertFalse(LegacyReaderPositionMigration.requiresDomAnchorMigration(
            480, savedSourcePosition = 120, savedNativePage = -1, hasResolvableViewportAnchor = false,
        ))
        assertFalse(LegacyReaderPositionMigration.requiresDomAnchorMigration(
            480, savedSourcePosition = -1, savedNativePage = 3, hasResolvableViewportAnchor = false,
        ))
        assertFalse(LegacyReaderPositionMigration.requiresDomAnchorMigration(
            480, savedSourcePosition = -1, savedNativePage = -1, hasResolvableViewportAnchor = true,
        ))
    }

    @Test
    fun emptyProgressDoesNotMaterializeLegacyWebViewForMigration() {
        assertFalse(LegacyReaderPositionMigration.requiresDomAnchorMigration(
            0, savedSourcePosition = -1, savedNativePage = -1, hasResolvableViewportAnchor = false,
        ))
    }
}
