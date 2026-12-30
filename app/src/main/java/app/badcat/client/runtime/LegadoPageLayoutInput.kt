package app.badcat.client.runtime

import java.util.Collections

/**
 * Immutable, request-scoped inputs for the pinned Legado pagination producer.
 *
 * The renderer/layout port must consume this value instead of consulting the
 * process-wide ReadBook/ChapterProvider cursor or mutable reader configuration.
 * All dimensions are physical pixels and all text positions are UTF-16 offsets.
 */
data class LegadoPageLayoutFence(
    val sessionId: Long,
    val requestGeneration: Long,
    val sourceId: String,
    val bookUrl: String,
    val chapterUrl: String,
    val chapterIndex: Int,
    val chapterTextLength: Int,
) {
    init {
        require(sessionId > 0) { "Invalid reader session id" }
        require(requestGeneration >= 0) { "Invalid layout request generation" }
        require(sourceId.isNotBlank() && bookUrl.isNotBlank() && chapterUrl.isNotBlank()) {
            "Page layout identity must be complete"
        }
        require(chapterIndex >= 0 && chapterTextLength >= 0) {
            "Page layout chapter coordinates must be non-negative"
        }
    }

    fun matches(
        sessionId: Long,
        requestGeneration: Long,
        sourceId: String,
        bookUrl: String,
        chapterUrl: String,
        chapterIndex: Int,
        chapterTextLength: Int,
    ): Boolean =
        this.sessionId == sessionId &&
            this.requestGeneration == requestGeneration &&
            this.sourceId == sourceId &&
            this.bookUrl == bookUrl &&
            this.chapterUrl == chapterUrl &&
            this.chapterIndex == chapterIndex &&
            this.chapterTextLength == chapterTextLength
}

/** Content viewport and insets, captured after the reader has completed layout. */
data class LegadoPageViewport(
    val widthPx: Int,
    val heightPx: Int,
    val paddingLeftPx: Int,
    val paddingTopPx: Int,
    val paddingRightPx: Int,
    val paddingBottomPx: Int,
    val doublePage: Boolean = false,
) {
    init {
        require(widthPx > 0 && heightPx > 0) { "Page viewport must be non-empty" }
        require(listOf(paddingLeftPx, paddingTopPx, paddingRightPx, paddingBottomPx).all { it >= 0 }) {
            "Page viewport insets cannot be negative"
        }
        require(contentWidthPx > 0 && contentHeightPx > 0) {
            "Page viewport insets consume the entire viewport"
        }
    }

    val contentWidthPx: Int get() =
        (if (doublePage) widthPx / 2 else widthPx) - paddingLeftPx - paddingRightPx
    val contentHeightPx: Int get() = heightPx - paddingTopPx - paddingBottomPx
}

/**
 * Paint values copied from the active reader paints. This intentionally stores
 * scalar measurements rather than Paint instances, whose mutable state is shared.
 */
data class LegadoPagePaintMetrics(
    val bodyTextSizePx: Float,
    val titleTextSizePx: Float,
    val bodyFontSpacingPx: Float,
    val titleFontSpacingPx: Float,
    val bodyAscentPx: Float,
    val bodyDescentPx: Float,
    val titleAscentPx: Float,
    val titleDescentPx: Float,
    val density: Float,
    val scaledDensity: Float,
) {
    init {
        val values = listOf(
            bodyTextSizePx, titleTextSizePx, bodyFontSpacingPx, titleFontSpacingPx,
            bodyAscentPx, bodyDescentPx, titleAscentPx, titleDescentPx, density, scaledDensity,
        )
        require(values.all { it.isFinite() }) { "Paint metrics must be finite" }
        require(bodyTextSizePx > 0f && titleTextSizePx > 0f && density > 0f && scaledDensity > 0f) {
            "Text sizes and display densities must be positive"
        }
        require(bodyFontSpacingPx > 0f && titleFontSpacingPx > 0f) {
            "Font spacing must be positive"
        }
    }
}

/** Per-layout style flags copied from the resolved book/reader configuration. */
data class LegadoPageStyleSnapshot(
    val showTitle: Boolean,
    val showTitleImage: Boolean,
    val enableRuby: Boolean,
    val enableReview: Boolean,
    val enableImage: Boolean,
    val useReplaceRule: Boolean,
    val reSegment: Boolean,
    val imageScalePercent: Int,
    val reviewIconScalePercent: Int,
    val reviewIconMaxPageWidthRatio: Float,
    /** SVG template aspect ratio captured for this layout; invalid upstream ratios fall back to 1:1. */
    val reviewIconAspectRatio: Float? = null,
    /** Bounded immutable SVG template for renderer-side review icon generation. */
    val reviewIconSvgTemplate: String? = null,
    val isRightTitle: Boolean = false,
    /** Upstream reviewPaint color captured with the chapter style. */
    val reviewIconColor: Int? = null,
    /** Exact TextChapterLayout reviewTitleOffset captured for this chapter. */
    val reviewTitleOffset: Int = 1,
) {
    init {
        require(imageScalePercent > 0 && reviewIconScalePercent > 0) {
            "Image and review scales must be positive"
        }
        require(reviewTitleOffset in 0..2) { "Review title offset must match the pinned chapter-layout range" }
        require(reviewIconMaxPageWidthRatio.isFinite() && reviewIconMaxPageWidthRatio >= 0f) {
            "Review width ratio must be finite and non-negative"
        }
        require(reviewIconAspectRatio == null || reviewIconAspectRatio.isFinite()) {
            "Review icon aspect ratio must be finite when captured"
        }
        require(reviewIconSvgTemplate == null || reviewIconSvgTemplate.length <= MAX_REVIEW_ICON_SVG_LENGTH) {
            "Review icon SVG template exceeds the pinned parser limit"
        }
    }
}

/** Dimensions of an already available image; no cache/download operation is implied. */
data class LegadoPageImageSize(val widthPx: Int, val heightPx: Int) {
    init {
        require(widthPx > 0 && heightPx > 0) { "Image dimensions must be positive" }
    }
}

/**
 * Chapter-bound review values. Keys are upstream paragraph review IDs; title
 * review uses [TITLE_REVIEW_ID]. Absence is distinct from a known zero count.
 */
class LegadoPageReviewSnapshot(
    counts: Map<Int, Int>,
    keys: Map<Int, String>,
    val providerAvailable: Boolean,
    val sourceMayHaveReview: Boolean = false,
) {
    val counts: Map<Int, Int> = immutableMap(counts)
    val keys: Map<Int, String> = immutableMap(keys)

    init {
        require(this.counts.keys.all { it >= TITLE_REVIEW_ID }) { "Invalid review count key" }
        require(this.counts.values.all { it >= 0 }) { "Review counts cannot be negative" }
        require(this.keys.keys.all { it >= TITLE_REVIEW_ID }) { "Invalid review key" }
        require(this.keys.values.none { it.isBlank() }) { "Review keys cannot be blank" }
    }

    fun countFor(reviewId: Int): Int? = counts[reviewId]
    fun keyFor(reviewId: Int): String? = keys[reviewId]

    /**
     * Mirrors ChapterProvider.getReviewCount without consulting its mutable
     * process-wide provider or ReadBook.durChapterIndex.
     */
    fun countForParagraph(
        paragraphNum: Int,
        isTitle: Boolean = false,
        titleOffset: Int = 1,
    ): Int {
        if (!providerAvailable) return 0
        if (isTitle) {
            countFor(TITLE_REVIEW_ID)?.takeIf { it > 0 }?.let { return it }
        }
        val reviewId = paragraphNum - titleOffset
        if (reviewId <= 0) return 0
        return countFor(reviewId) ?: 0
    }

    /** Returns the chapter-bound paragraph key using the same review ID mapping. */
    fun keyForParagraph(
        paragraphNum: Int,
        isTitle: Boolean = false,
        titleOffset: Int = 1,
    ): String? {
        if (!providerAvailable) return null
        val reviewId = if (isTitle) TITLE_REVIEW_ID else paragraphNum - titleOffset
        if (!isTitle && reviewId <= 0) return null
        return keyFor(reviewId)
    }

    companion object {
        const val TITLE_REVIEW_ID = -1
        val EMPTY = LegadoPageReviewSnapshot(emptyMap(), emptyMap(), false)
    }
}

/**
 * Complete immutable input envelope for one measured chapter layout.
 *
 * [models] retains the exact pinned Book/BookChapter/BookSource/BookContent
 * instances resolved from the existing owners. The producer must treat them as
 * read-only; only scalar geometry and chapter-scoped lookup tables are snapshotted.
 */
class LegadoPageLayoutInput(
    val models: LegadoPageLayoutModels,
    val fence: LegadoPageLayoutFence,
    val viewport: LegadoPageViewport,
    val paints: LegadoPagePaintMetrics,
    val style: LegadoPageStyleSnapshot,
    val reviews: LegadoPageReviewSnapshot,
    imageSizes: Map<String, LegadoPageImageSize>,
    externalStylesheets: Map<String, String> = emptyMap(),
    cssTypefaces: Map<String, android.graphics.Typeface> = emptyMap(),
    additionalCss: String = "",
) {
    val imageSizes: Map<String, LegadoPageImageSize> = immutableMap(imageSizes)
    val externalStylesheets: Map<String, String> = immutableMap(externalStylesheets)
    val cssTypefaces: Map<String, android.graphics.Typeface> = immutableMap(cssTypefaces)
    val additionalCss: String = additionalCss

    init {
        require(fence.sourceId == models.source.bookSourceUrl)
        require(fence.bookUrl == models.book.bookUrl)
        require(fence.chapterUrl == models.chapter.url)
        require(fence.chapterIndex == models.chapter.index)
        require(models.chapter.bookUrl == models.book.bookUrl && !models.chapter.isVolume)
        require(this.imageSizes.keys.none { it.isBlank() }) { "Image-size keys cannot be blank" }
        require(this.externalStylesheets.keys.none { it.isBlank() }) { "Stylesheet keys cannot be blank" }
        require(this.externalStylesheets.values.all { it.length <= 512 * 1024 }) {
            "External stylesheet exceeds the page-layout resource limit"
        }
        require(this.cssTypefaces.keys.none { it.isBlank() }) { "CSS typeface keys cannot be blank" }
        require(this.cssTypefaces.size <= 16) { "CSS typeface count exceeds the page-layout resource limit" }
        require(this.additionalCss.length <= 1_000_000) { "Additional reader CSS exceeds the page-layout resource limit" }
    }

    fun imageSizeFor(source: String): LegadoPageImageSize? = imageSizes[source]
}

private fun <K, V> immutableMap(source: Map<K, V>): Map<K, V> =
    Collections.unmodifiableMap(LinkedHashMap(source))


private const val MAX_REVIEW_ICON_SVG_LENGTH = 512 * 1024
