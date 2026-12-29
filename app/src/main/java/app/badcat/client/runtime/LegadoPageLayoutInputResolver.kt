package app.badcat.client.runtime

import android.util.Size
import io.legado.app.model.ImageProvider
import io.legado.app.data.entities.BookSource
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.isPdf
import io.legado.app.utils.SvgUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Builds immutable page-layout inputs from the real resolved Legado models.
 * Existing local dimensions are read without cache mutation; missing dimensions
 * use the pinned ImageProvider cache/download path under the request-generation fence.
 */
internal object LegadoPageLayoutInputResolver {

    /**
     * Restrict image-size resolution to resources that can actually be displayed
     * by this chapter's current reader style.
     */
    /**
     * Raster data URLs are accepted only when the bounded native decoder can read
     * their intrinsic dimensions. Unsupported/malformed data URLs are rejected so Canvas never publishes an error
     * placeholder; the Activity surfaces an explicit unsupported-content state.
     */
    internal fun containsUnsupportedNativeImageSource(imageSources: Iterable<String>): Boolean =
        imageSources.any {
            LegadoPageImageFormat.isAnimatedSource(it) ||
                (LegadoPageDataImage.isDataImage(it) && LegadoPageDataImage.readSize(it) == null)
        }

    internal fun visibleImageSources(
        titleImageSource: String?,
        bodyImageSources: Iterable<String>,
        showTitle: Boolean,
        showTitleImage: Boolean,
        enableImage: Boolean,
    ): List<String> {
        val sources = linkedSetOf<String>()
        val bodySources = bodyImageSources.toList()
        if (bodySources.any { it == LegadoPageHtmlSpannedParser.INLINE_SVG_RESOURCE_LIMIT_SENTINEL }) {
            sources += LegadoPageHtmlSpannedParser.INLINE_SVG_RESOURCE_LIMIT_SENTINEL
        }
        if (showTitle && showTitleImage) {
            titleImageSource?.takeIf(String::isNotBlank)?.let(sources::add)
        }
        if (enableImage) bodySources.asSequence()
            .filter(String::isNotBlank)
            .forEach { sources.add(it) }
        return sources.toList()
    }

    suspend fun resolve(
        models: LegadoPageLayoutModels,
        fence: LegadoPageLayoutFence,
        viewport: LegadoPageViewport,
        paints: LegadoPagePaintMetrics,
        style: LegadoPageStyleSnapshot,
        imageSources: Iterable<String>,
        isRequestCurrent: () -> Boolean,
        reviewIconSvgTemplate: String? = null,
        additionalCss: String = "",
        imageSourceForUrl: ((String) -> BookSource?)? = null,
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

        val requestedImageSources = imageSources.toList()
        if (requestedImageSources.any {
                it == LegadoPageHtmlSpannedParser.INLINE_SVG_RESOURCE_LIMIT_SENTINEL
            }) return null
        if (containsUnsupportedNativeImageSource(requestedImageSources)) return null

        // The pinned ChapterProvider reads ReadBookConfig.reviewIconSvg and parses
        // the template with the count placeholder replaced by "88". Capture that
        // value at the immutable input boundary; pagination itself never reads config.
        val resolvedStyle = if (reviewIconSvgTemplate != null) {
            val templateSnapshot = snapshotReviewIconSvgTemplate(reviewIconSvgTemplate)
            val aspectRatio = withContext(Dispatchers.Default) {
                captureReviewIconAspectRatio(templateSnapshot, SvgUtils::getAspectRatioFromSvgText)
            }
            style.copy(
                reviewIconAspectRatio = aspectRatio,
                reviewIconSvgTemplate = templateSnapshot,
            )
        } else {
            style
        }

        val reviews = if (resolvedStyle.enableReview) {
            LegadoPageReviewSnapshotResolver.resolve(models, fence, isRequestCurrent)
                ?: return null
        } else {
            LegadoPageReviewSnapshot.EMPTY
        }

        // Use the real Legado source/book/chapter request context. If a linked
        // stylesheet cannot be resolved, publish no partial Canvas layout; the Activity reports unsupported content.
        val externalStylesheets = LegadoPageExternalStylesheetResolver.resolve(
            models = models,
            htmlDocuments = models.content.textList,
            isRequestCurrent = isRequestCurrent,
        ) ?: return null
        val cssTypefaces = LegadoPageCssFontResolver.resolve(
            models = models,
            stylesheetContents = externalStylesheets.values,
            isRequestCurrent = isRequestCurrent,
        ) ?: return null

        val sizes = LinkedHashMap<String, LegadoPageImageSize>()
        if (resolvedStyle.enableImage || resolvedStyle.showTitleImage) {
            for (source in requestedImageSources.asSequence().filter { it.isNotBlank() }.distinct()) {
                if (!isRequestCurrent()) return null
                var existingImageInfo: LegadoCachedImageDimensions.ImageInfo? = null
                val measured = try {
                    if (LegadoPageDataImage.isDataImage(source)) {
                        LegadoPageDataImage.readSize(source)
                    } else if (SvgUtils.isInlineSvgSource(source)) {
                        SvgUtils.getSizeFromInlineSvgSource(source)
                    } else {
                        // Preserve intrinsic dimensions and the detected format from one
                        // bounded read-only archive/file pass. Uncached network images still
                        // use the pinned ImageProvider download/measurement contract.
                        existingImageInfo = LegadoCachedImageDimensions.readExistingInfo(models.book, source)
                        val requestSource = if (imageSourceForUrl == null) {
                            models.source
                        } else {
                            imageSourceForUrl.invoke(source) ?: return null
                        }
                        existingImageInfo?.size
                            ?: ImageProvider.getImageSize(models.book, source, requestSource)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                } ?: continue
                if (!isRequestCurrent()) return null
                // ImageProvider may have just downloaded an extensionless animated image into the
                // book-scoped cache. Glide.asBitmap retains only one frame, so do not
                // publish a Canvas chapter for a resource identified by its bytes.
                if (existingImageInfo?.isAnimated == true) return null
                val cachedFileAnimated = if (existingImageInfo != null || models.book.isPdf ||
                    SvgUtils.isInlineSvgSource(source) ||
                    LegadoPageDataImage.isDataImage(source)
                ) {
                    false
                } else {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            LegadoPageImageFormat.isAnimatedFile(BookHelp.getImage(models.book, source))
                        }.getOrDefault(false)
                    }
                }
                if (!isRequestCurrent()) return null
                if (cachedFileAnimated) return null
                snapshotImageSize(measured)?.let { sizes[source] = it }
            }
        }

        if (!isRequestCurrent()) return null
        return LegadoPageLayoutInput(
            models = models,
            fence = fence,
            viewport = viewport,
            paints = paints,
            style = resolvedStyle,
            reviews = reviews,
            imageSizes = sizes,
            externalStylesheets = externalStylesheets,
            cssTypefaces = cssTypefaces,
            additionalCss = additionalCss,
        )
    }

    internal fun snapshotImageSize(size: Size?): LegadoPageImageSize? =
        size?.let { snapshotImageSize(it.width, it.height) }

    internal fun snapshotImageSize(widthPx: Int, heightPx: Int): LegadoPageImageSize? =
        if (widthPx > 0 && heightPx > 0) LegadoPageImageSize(widthPx, heightPx) else null
}


/**
 * Capture the pinned review SVG's intrinsic aspect ratio without retaining a mutable
 * ReadBookConfig dependency in the page-layout snapshot. The upstream placeholder
 * is replaced with the same representative count used by ChapterProvider.
 */
internal fun snapshotReviewIconSvgTemplate(template: String?): String? =
    template?.trim()?.takeIf { it.isNotEmpty() && it.length <= 512 * 1024 }

internal fun captureReviewIconAspectRatio(
    template: String?,
    parseAspectRatio: (String) -> Float?,
): Float? {
    val normalized = snapshotReviewIconSvgTemplate(template) ?: return null
    val measured = runCatching {
        parseAspectRatio(normalized.replace("{{count}}", "88"))
    }.getOrNull()
    return measured?.takeIf { it.isFinite() && it > 0f }
}
