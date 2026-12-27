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

    @Test
    fun matchingPendingMigrationReusesItsDocumentWithoutReevaluatingOrInvalidating() {
        val state = app.badcat.client.LegacyReaderDomAnchorState().apply {
            pendingLegacyScrollMigrationChapterUrl = "chapter-a"
            pendingLegacyScrollMigrationDocumentVersion = 8L
        }
        var shouldMigrateCalls = 0
        val plan = LegacyReaderPositionMigration.prepare(
            state, "chapter-a", 8L, legacyDocumentAlreadyLoaded = true,
        ) { shouldMigrateCalls++; false }
        assertFalse(plan.shouldLoadLegacyDocument)
        assertFalse(plan.invalidateLoadedDocument)
        assertTrue(plan.captureLoadedDocument)
        assertTrue(shouldMigrateCalls == 0)
    }

    @Test
    fun newMigrationCapturesChapterFenceAndInvalidatesOnlyAnAlreadyLoadedDocument() {
        val state = app.badcat.client.LegacyReaderDomAnchorState()
        val plan = LegacyReaderPositionMigration.prepare(
            state, "chapter-b", 9L, legacyDocumentAlreadyLoaded = true,
        ) { true }
        assertTrue(plan.shouldLoadLegacyDocument)
        assertTrue(plan.invalidateLoadedDocument)
        assertFalse(plan.captureLoadedDocument)
        assertTrue(LegacyReaderPositionMigration.matchesPending(state, "chapter-b", 9L))
    }

    @Test
    fun stalePendingMigrationIsClearedBeforeCurrentChapterIsReevaluated() {
        val state = app.badcat.client.LegacyReaderDomAnchorState().apply {
            pendingLegacyScrollMigrationChapterUrl = "old-chapter"
            pendingLegacyScrollMigrationDocumentVersion = 2L
        }
        val plan = LegacyReaderPositionMigration.prepare(
            state, "new-chapter", 3L, legacyDocumentAlreadyLoaded = false,
        ) { false }
        assertFalse(plan.shouldLoadLegacyDocument)
        assertFalse(plan.invalidateLoadedDocument)
        assertFalse(plan.captureLoadedDocument)
        assertFalse(LegacyReaderPositionMigration.matchesPending(state, "old-chapter", 2L))
    }

    @Test
    fun migrationCompletionRejectsStaleCallbacksAndClearsOnlyTheMatchingLease() {
        val state = app.badcat.client.LegacyReaderDomAnchorState().apply {
            pendingLegacyScrollMigrationChapterUrl = "chapter-c"
            pendingLegacyScrollMigrationDocumentVersion = 10L
        }
        assertFalse(LegacyReaderPositionMigration.complete(
            state, "chapter-c", 10L, "chapter-d", 10L,
        ))
        assertTrue(LegacyReaderPositionMigration.matchesPending(state, "chapter-c", 10L))
        assertTrue(LegacyReaderPositionMigration.complete(
            state, "chapter-c", 10L, "chapter-c", 10L,
        ))
        assertFalse(LegacyReaderPositionMigration.matchesPending(state, "chapter-c", 10L))
    }
    @Test
    fun matchingPendingMigrationLoadsOnlyWhenItsDocumentIsNotAlreadyAvailable() {
        val state = app.badcat.client.LegacyReaderDomAnchorState().apply {
            pendingLegacyScrollMigrationChapterUrl = "chapter-loaded"
            pendingLegacyScrollMigrationDocumentVersion = 12L
        }
        val loaded = LegacyReaderPositionMigration.prepare(
            state, "chapter-loaded", 12L, legacyDocumentAlreadyLoaded = true,
        ) { throw AssertionError("matching lease must not re-evaluate migration predicate") }
        assertFalse(loaded.shouldLoadLegacyDocument)
        assertTrue(loaded.captureLoadedDocument)

        val notLoaded = LegacyReaderPositionMigration.prepare(
            state, "chapter-loaded", 12L, legacyDocumentAlreadyLoaded = false,
        ) { throw AssertionError("matching lease must not re-evaluate migration predicate") }
        assertTrue(notLoaded.shouldLoadLegacyDocument)
        assertFalse(notLoaded.captureLoadedDocument)
    }

    @Test
    fun migrationLeaseCompletesOnlyAfterAViewportAnchorWasPersisted() {
        val state = app.badcat.client.LegacyReaderDomAnchorState().apply {
            pendingLegacyScrollMigrationChapterUrl = "chapter-anchor"
            pendingLegacyScrollMigrationDocumentVersion = 13L
        }
        assertFalse(LegacyReaderPositionMigration.completeAfterViewportCapture(
            state, "chapter-anchor", 13L, "chapter-anchor", 13L,
            viewportAnchorPersisted = false,
        ))
        assertTrue(LegacyReaderPositionMigration.matchesPending(state, "chapter-anchor", 13L))
        assertTrue(LegacyReaderPositionMigration.completeAfterViewportCapture(
            state, "chapter-anchor", 13L, "chapter-anchor", 13L,
            viewportAnchorPersisted = true,
        ))
        assertFalse(LegacyReaderPositionMigration.matchesPending(state, "chapter-anchor", 13L))
    }

}
