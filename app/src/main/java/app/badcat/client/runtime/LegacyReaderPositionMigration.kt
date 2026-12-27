package app.badcat.client.runtime

import app.badcat.client.LegacyReaderDomAnchorState

/**
 * Owns the one-time transition from legacy WebView pixel progress to a stable source anchor.
 * Preference reads remain at the Activity boundary; pending migration identity and lifecycle
 * transitions are kept here so stale documents cannot clear or restart another chapter's work.
 */
internal object LegacyReaderPositionMigration {
    data class Preparation(
        val shouldLoadLegacyDocument: Boolean,
        val invalidateLoadedDocument: Boolean,
        val captureLoadedDocument: Boolean,
    )

    fun prepare(
        state: LegacyReaderDomAnchorState,
        currentChapterUrl: String,
        documentVersion: Long,
        legacyDocumentAlreadyLoaded: Boolean,
        shouldMigrate: () -> Boolean,
    ): Preparation {
        val pendingChapterUrl = state.pendingLegacyScrollMigrationChapterUrl
        if (pendingChapterUrl != null) {
            if (matchesPending(state, currentChapterUrl, documentVersion)) {
                return if (legacyDocumentAlreadyLoaded) {
                    Preparation(
                        shouldLoadLegacyDocument = false,
                        invalidateLoadedDocument = false,
                        captureLoadedDocument = true,
                    )
                } else {
                    Preparation(
                        shouldLoadLegacyDocument = true,
                        invalidateLoadedDocument = false,
                        captureLoadedDocument = false,
                    )
                }
            }
            state.clearPendingLegacyScrollMigration()
        }
        if (!shouldMigrate()) {
            return Preparation(
                shouldLoadLegacyDocument = false,
                invalidateLoadedDocument = false,
                captureLoadedDocument = false,
            )
        }
        state.pendingLegacyScrollMigrationChapterUrl = currentChapterUrl
        state.pendingLegacyScrollMigrationDocumentVersion = documentVersion
        return Preparation(
            shouldLoadLegacyDocument = true,
            invalidateLoadedDocument = legacyDocumentAlreadyLoaded,
            captureLoadedDocument = false,
        )
    }

    fun matchesPending(
        state: LegacyReaderDomAnchorState,
        chapterUrl: String?,
        documentVersion: Long,
    ): Boolean =
        state.pendingLegacyScrollMigrationChapterUrl == chapterUrl &&
            state.pendingLegacyScrollMigrationDocumentVersion == documentVersion

    fun complete(
        state: LegacyReaderDomAnchorState,
        expectedChapterUrl: String?,
        expectedDocumentVersion: Long,
        currentChapterUrl: String?,
        currentDocumentVersion: Long,
    ): Boolean {
        if (expectedChapterUrl != currentChapterUrl ||
            expectedDocumentVersion != currentDocumentVersion ||
            !matchesPending(state, expectedChapterUrl, expectedDocumentVersion)
        ) return false
        state.clearPendingLegacyScrollMigration()
        return true
    }

    /**
     * A pixel-only migration is complete only after a stable DOM viewport anchor was
     * actually captured and persisted. A missing/stale callback must leave the lease
     * pending so a later scroll or layout can retry against the already loaded document.
     */
    fun completeAfterViewportCapture(
        state: LegacyReaderDomAnchorState,
        expectedChapterUrl: String?,
        expectedDocumentVersion: Long,
        currentChapterUrl: String?,
        currentDocumentVersion: Long,
        viewportAnchorPersisted: Boolean,
    ): Boolean {
        if (!viewportAnchorPersisted) return false
        return complete(
            state = state,
            expectedChapterUrl = expectedChapterUrl,
            expectedDocumentVersion = expectedDocumentVersion,
            currentChapterUrl = currentChapterUrl,
            currentDocumentVersion = currentDocumentVersion,
        )
    }

    fun requiresDomAnchorMigration(
        legacyScrollY: Int,
        savedSourcePosition: Int,
        savedNativePage: Int,
        hasResolvableViewportAnchor: Boolean,
    ): Boolean = legacyScrollY > 0 && savedSourcePosition < 0 &&
        savedNativePage < 0 && !hasResolvableViewportAnchor
}
