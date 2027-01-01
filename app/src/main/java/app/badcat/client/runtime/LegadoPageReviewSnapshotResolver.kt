package app.badcat.client.runtime

import io.legado.app.model.jsSource.JsSourceReview

/**
 * Resolves the pinned source review summary into the immutable, chapter-bound
 * values consumed by page layout. It deliberately does not install callbacks
 * into the global ChapterProvider singleton.
 */
internal object LegadoPageReviewSnapshotResolver {

    /**
     * Returns null when the request fence has gone stale. A null upstream summary
     * means there is no review provider; an empty non-null summary means that the
     * provider exists but currently has no review counts.
     */
    suspend fun resolve(
        models: LegadoPageLayoutModels,
        fence: LegadoPageLayoutFence,
        isRequestCurrent: () -> Boolean,
    ): LegadoPageReviewSnapshot? {
        require(
            fence.sourceId == models.source.bookSourceUrl &&
                fence.bookUrl == models.book.bookUrl &&
                fence.chapterUrl == models.chapter.url &&
                fence.chapterIndex == models.chapter.index &&
                models.chapter.bookUrl == models.book.bookUrl &&
                !models.chapter.isVolume
        ) {
            "Review snapshot identity does not match the resolved page-layout models"
        }
        if (!isRequestCurrent()) return null
        // Local books have no BookSource review provider; never invoke source JS for them.
        if (isLocalPageLayoutBook(fence.sourceId, models.book)) {
            return LegadoPageReviewSnapshot.EMPTY
        }

        val summary = JsSourceReview.getReviewSummaryAwait(
            source = models.source,
            book = models.book,
            chapter = models.chapter,
        )

        // The JS call may suspend. Never publish values for a superseded chapter request.
        if (!isRequestCurrent()) return null
        if (summary != null) {
            return LegadoPageReviewSnapshot(
                counts = summary.counts,
                keys = summary.keys,
                providerAvailable = true,
            )
        }
        val sourceMayHaveReview = if (models.source.isJsSource()) {
            JsSourceReview.hasReviewCapability(models.source)
        } else {
            models.source.ruleReview?.configuredSummaryUrl() != null
        }
        return LegadoPageReviewSnapshot(
            counts = emptyMap(),
            keys = emptyMap(),
            providerAvailable = false,
            sourceMayHaveReview = sourceMayHaveReview,
        )
    }
}
