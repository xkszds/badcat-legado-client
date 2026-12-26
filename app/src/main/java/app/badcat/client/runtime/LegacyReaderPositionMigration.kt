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
                return Preparation(shouldLoadLegacyDocument = true, invalidateLoadedDocument = false)
            }
            state.clearPendingLegacyScrollMigration()
        }
        if (!shouldMigrate()) {
            return Preparation(shouldLoadLegacyDocument = false, invalidateLoadedDocument = false)
        }
        state.pendingLegacyScrollMigrationChapterUrl = currentChapterUrl
        state.pendingLegacyScrollMigrationDocumentVersion = documentVersion
        return Preparation(
            shouldLoadLegacyDocument = true,
            invalidateLoadedDocument = legacyDocumentAlreadyLoaded,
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

    fun requiresDomAnchorMigration(
        legacyScrollY: Int,
        savedSourcePosition: Int,
        savedNativePage: Int,
        hasResolvableViewportAnchor: Boolean,
    ): Boolean = legacyScrollY > 0 && savedSourcePosition < 0 &&
        savedNativePage < 0 && !hasResolvableViewportAnchor
}
