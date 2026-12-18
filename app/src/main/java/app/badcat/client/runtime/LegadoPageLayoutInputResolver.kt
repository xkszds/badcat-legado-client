package app.badcat.client.runtime

import android.util.Size
import kotlinx.coroutines.CancellationException

/**
 * Builds immutable page-layout inputs from the real resolved Legado models.
 * Missing cached image dimensions remain unresolved; this path never downloads,
 * caches, or fabricates a replacement size.
 */
internal object LegadoPageLayoutInputResolver {

    suspend fun resolve(
        models: LegadoPageLayoutModels,
        fence: LegadoPageLayoutFence,
        viewport: LegadoPageViewport,
        paints: LegadoPagePaintMetrics,
        style: LegadoPageStyleSnapshot,
        imageSources: Iterable<String>,
        isRequestCurrent: () -> Boolean,
    ): LegadoPageLayoutInput? {
        require(
            fence.sourceId == models.source.bookSourceUrl &&
                fence.bookUrl == models.book.bookUrl &&
                fence.chapterUrl == models.chapter.url &&
                fence.chapterIndex == models.chapter.index &&
                models.chapter.bookUrl == models.book.bookUrl &&
                !models.chapter.isVolume
        ) {
            "Page-layout fence does not match the resolved chapter models"
        }
        if (!isRequestCurrent()) return null

        val reviews = if (style.enableReview) {
            LegadoPageReviewSnapshotResolver.resolve(models, fence, isRequestCurrent)
                ?: return null
        } else {
            LegadoPageReviewSnapshot.EMPTY
        }

        val sizes = LinkedHashMap<String, LegadoPageImageSize>()
        if (style.enableImage || style.showTitleImage) {
            for (source in imageSources.asSequence().filter { it.isNotBlank() }.distinct()) {
                if (!isRequestCurrent()) return null
                val measured = try {
                    LegadoCachedImageDimensions.readExisting(models.book, source)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                } ?: continue
                if (!isRequestCurrent()) return null
                snapshotImageSize(measured)?.let { sizes[source] = it }
            }
        }

        if (!isRequestCurrent()) return null
        return LegadoPageLayoutInput(
            models = models,
            fence = fence,
            viewport = viewport,
            paints = paints,
            style = style,
            reviews = reviews,
            imageSizes = sizes,
        )
    }

    internal fun snapshotImageSize(size: Size?): LegadoPageImageSize? =
        size?.let { snapshotImageSize(it.width, it.height) }

    internal fun snapshotImageSize(widthPx: Int, heightPx: Int): LegadoPageImageSize? =
        if (widthPx > 0 && heightPx > 0) LegadoPageImageSize(widthPx, heightPx) else null
}
