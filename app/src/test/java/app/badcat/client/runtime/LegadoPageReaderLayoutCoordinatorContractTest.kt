package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoPageReaderLayoutCoordinatorContractTest {
    private fun publicationResult(unsupportedReason: String? = null): LegadoPageReaderLayoutCoordinator.Result {
        val fence = LegadoPageLayoutFence(
            sessionId = 1L,
            requestGeneration = 1L,
            sourceId = "source",
            bookUrl = "book",
            chapterUrl = "chapter",
            chapterIndex = 0,
            chapterTextLength = 1,
        )
        val line = LegadoPageTextLine(
            text = "x",
            chapterPosition = 0,
            paragraphNumber = 1,
            lineTopPx = 0f,
            lineBasePx = 8f,
            lineBottomPx = 10f,
            touchExtensionPx = 0f,
        )
        val chapter = LegadoPageTextChapter(
            chapterIndex = 0,
            chapterUrl = "chapter",
            title = "",
            chapterTextLength = 1,
            titleLayoutLength = 0,
            pages = listOf(LegadoPageTextPage(0, listOf(line), 10f, isComplete = true)),
            isCompleted = true,
        )
        val pageOffsets = requireNotNull(
            ReadAloudPageOffsetTable.fromMeasuredPageStarts(1, listOf(0), complete = true),
        )
        return LegadoPageReaderLayoutCoordinator.Result(
            fence = fence,
            layout = LegadoPageTextChapterLayoutResult(chapter, pageOffsets),
            unsupportedReason = unsupportedReason,
        )
    }

    @Test
    fun unsupportedLayoutReasonBlocksPublicationAndKeepsTheWebViewFallback() {
        assertTrue(publicationResult().isPublishable)
        assertFalse(publicationResult("unsupported-body-block").isPublishable)

        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("layout?.isPublishable != true"))
    }

    @Test
    fun titleNumberAndBottomSpacingConfigReachTheNativeTitlePipeline() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val coordinator = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterTitleLayoutProducer.kt").readText()
        assertTrue(activity.contains("titleNumberPaint = titleNumberPaint"))
        assertTrue(activity.contains("titleNumberSpacingPx = ReadBookConfig.titleNumberSpacing * density"))
        assertTrue(activity.contains("splitChapterTitle = ReadBookConfig.splitChapterTitle"))
        assertTrue(activity.contains("isVolumeTitle = models.chapter.isVolume"))
        assertTrue(coordinator.contains("titleBottomSpacingPx = request.titleBottomSpacingPx"))
        assertTrue(coordinator.contains("titleNumberPaint = request.titleNumberPaint"))
        assertTrue(coordinator.contains("titleNumberSpacingPx = request.titleNumberSpacingPx"))
        assertTrue(coordinator.contains("splitChapterTitle = request.splitChapterTitle"))
        assertTrue(producer.contains("ChapterTitleParser.split"))
        assertTrue(producer.contains("titleNumberSpacingPx"))
        assertTrue(producer.contains("titleBottomSpacingPx"))
    }

    @Test
    fun nativeTitlePaintUsesPinnedAdditiveTitleSizeAndResolverWeightSemantics() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val resolver = File("src/main/java/app/badcat/client/runtime/LegadoPageTypefaceResolver.kt").readText()
        assertTrue(activity.contains("titleTextSizeSp(\n                            textSizeSp, ReadBookConfig.titleSize,"))
        assertFalse(activity.contains("configuredTitleSize"))
        assertTrue(resolver.contains("fun titleWeightValue(titleBold: Int, textBold: Int)"))
        assertTrue(resolver.contains("else -> if (textBold == 2) Typeface.NORMAL else Typeface.BOLD"))
        assertTrue(resolver.contains("fun bodyWeightValue(textBold: Int)"))
        assertTrue(resolver.contains("1 -> Typeface.BOLD"))
    }

    @Test
    fun titleTypefaceSnapshotIsResolvedOutsideTheBodyPaintInitializer() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val bodyStart = activity.indexOf("val bodyBaseTypeface =")
        val bodyPaintStart = activity.indexOf("val bodyPaint = TextPaint", bodyStart)
        val titlePaintStart = activity.indexOf("val titlePaint = TextPaint", bodyPaintStart)
        val titleUse = activity.indexOf("titleWeight(\n                            titleBaseTypeface", titlePaintStart)
        assertTrue(bodyStart >= 0 && bodyPaintStart > bodyStart)
        assertTrue(titlePaintStart > bodyPaintStart && titleUse > titlePaintStart)
        assertTrue(bodyStart < bodyPaintStart)
        assertTrue(activity.substring(bodyStart, bodyPaintStart).contains("val titleBaseTypeface"))
    }

    @Test
    fun nativeReaderLoadsSelectedFontFilesAndContentUrisLikePinnedChapterProvider() {
        val resolver = File("src/main/java/app/badcat/client/runtime/LegadoPageTypefaceResolver.kt").readText()
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(resolver.contains("Typeface.createFromFile(fontPath)"))
        assertTrue(resolver.contains("openFileDescriptor(uri, \"r\")"))
        assertTrue(resolver.contains("Typeface.Builder(it.fileDescriptor).build()"))
        assertTrue(resolver.contains("RealPathUtil.getPath(context, uri)"))
        assertTrue(resolver.contains("Typeface.create(base, LIGHT_WEIGHT, false)"))
        assertTrue(activity.contains("LegadoPageTypefaceResolver.resolve("))
        assertTrue(activity.contains("LegadoPageTypefaceResolver.bodyWeight("))
        assertTrue(activity.contains("LegadoPageTypefaceResolver.titleWeight("))
        assertFalse(activity.contains("ReadBookConfig.textFont.ifBlank { \"sans-serif\" }"))
    }

    @Test
    fun detachedReaderCancelsImageRequestsAndSvgFallbackJobs() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(view.contains("override fun onDetachedFromWindow()"))
        assertTrue(view.contains("clearImageRequests()"))
        assertTrue(view.contains("imageFallbackJobs.values.toList().forEach { it.cancel() }"))
        assertTrue(view.contains("override fun onAttachedToWindow()"))
        assertTrue(view.contains("requestVisiblePageImages()"))
    }

    @Test
    fun svgBitmapFallbackAndFailedTargetCleanupAreRequestFenced() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(view.contains("override fun onLoadFailed(errorDrawable: android.graphics.drawable.Drawable?)"))
        assertTrue(view.contains("cachedFile?.takeIf { it.isFile && it.extension.equals(\"svg\", true) }"))
        assertTrue(view.contains("SvgUtils.createBitmap("))
        assertTrue(view.contains("requestGeneration != imageRequestGeneration"))
        assertTrue(view.contains("imageFallbackJobs.values.toList().forEach { it.cancel() }"))
        assertTrue(view.contains("imageFallbackJobs.remove(url)?.cancel()"))
        assertTrue(view.contains(".filter { requested.add(it.source) }"))
        assertTrue(view.contains("private fun requestImage(column: LegadoPageImageColumn, lineHeightPx: Float)"))
        assertTrue(view.contains("val imageSize = column.imageSize"))
        assertTrue(view.contains("val cachedFile = if (SvgUtils.isInlineSvgSource(url)) null else runCatching"))
        assertTrue(view.contains("val intrinsicSize = SvgUtils.getSize(file.absolutePath)"))
        assertTrue(view.contains("imageSize?.widthPx ?: intrinsicSize.width"))
        assertTrue(view.contains("imageSize?.heightPx ?: intrinsicSize.height"))
        assertTrue(view.contains("val svgSize = LegadoPageReaderBitmapBounds.resolve("))
        assertTrue(view.contains("return@let null"))
        assertFalse(view.contains("imageSize.widthPx"))
        assertFalse(view.contains("imageSize.heightPx"))
        assertTrue(view.indexOf("val cachedFile = runCatching") < view.indexOf("val target = object : CustomTarget<Bitmap>()"))
        assertFalse(view.contains("private fun requestImage(url: String)"))
    }

    @Test
    fun successfulGlideImageReleasesTargetAfterRetainingAnIndependentBitmap() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val readyStart = view.indexOf("override fun onResourceReady")
        val failedStart = view.indexOf("override fun onLoadFailed", readyStart)
        assertTrue(readyStart >= 0 && failedStart > readyStart)
        val ready = view.substring(readyStart, failedStart)
        assertTrue(ready.contains("createReaderOwnedBitmap(resource, transfersOwnership = false)"))
        assertTrue(ready.indexOf("Glide.with(this@LegadoPageReaderView).clear(this)") <
            ready.indexOf("bitmaps.put(url, retainedBitmap)"))
        assertTrue(ready.contains("if (retainedBitmap != null)"))
        assertTrue(ready.indexOf("ownedReaderBitmaps.add(retainedBitmap)") <
            ready.indexOf("bitmaps.put(url, retainedBitmap)"))
        assertTrue(ready.contains("bitmaps.put(url, resource)"))
        assertTrue(ready.contains("clearImageRequests/onDetachedFromWindow"))
    }

    @Test
    fun glideOwnedBitmapTargetIsReleasedWhenItsLruEntryIsEvictedOrReplaced() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val targetMap = view.indexOf("private val targets = LinkedHashMap<String, CustomTarget<Bitmap>>()")
        val glideOwnedMap = view.indexOf("private val glideOwnedBitmapTargets = LinkedHashMap<String, CustomTarget<Bitmap>>()")
        val cacheStart = view.indexOf("private val bitmaps = object : LruCache<String, Bitmap>")
        val evictionStart = view.indexOf("override fun entryRemoved", cacheStart)
        val cacheEnd = view.indexOf("\n    private val imageDecodeScope", cacheStart)
        assertTrue(targetMap >= 0 && glideOwnedMap > targetMap && cacheStart > glideOwnedMap)
        assertTrue(evictionStart > cacheStart && cacheEnd > evictionStart)
        val eviction = view.substring(evictionStart, cacheEnd)
        assertTrue(eviction.contains("glideOwnedBitmapTargets.remove(key)"))
        assertTrue(eviction.indexOf("if (targets[key] === glideTarget) targets.remove(key)") <
            eviction.indexOf("Glide.with(this@LegadoPageReaderView).clear(glideTarget)"))
        assertTrue(eviction.contains("if (oldValue === newValue) return"))

        val readyStart = view.indexOf("override fun onResourceReady")
        val failedStart = view.indexOf("override fun onLoadFailed", readyStart)
        val ready = view.substring(readyStart, failedStart)
        assertTrue(ready.indexOf("glideOwnedBitmapTargets[url] = this") <
            ready.indexOf("bitmaps.put(url, resource)"))

        val clearedStart = view.indexOf("override fun onLoadCleared", failedStart)
        val requestEnd = view.indexOf("\n        targets[url] = target", clearedStart)
        val cleared = view.substring(clearedStart, requestEnd)
        assertTrue(cleared.contains("if (targets[url] === this)"))
        assertTrue(cleared.indexOf("targets.remove(url)") < cleared.indexOf("bitmaps.remove(url)"))
        assertTrue(cleared.indexOf("glideOwnedBitmapTargets.remove(url)") <
            cleared.indexOf("bitmaps.remove(url)"))
    }

    @Test
    fun chapterAndDetachCleanupDropGlideOwnedTargetAssociationsBeforeEvictingBitmaps() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val clearStart = view.indexOf("private fun clearImageRequests()")
        val clearEnd = view.indexOf("\n    override fun onAttachedToWindow()", clearStart)
        assertTrue(clearStart >= 0 && clearEnd > clearStart)
        val clear = view.substring(clearStart, clearEnd)
        val targetsClear = clear.indexOf("targets.clear()")
        val associationsClear = clear.indexOf("glideOwnedBitmapTargets.clear()")
        val bitmapEviction = clear.indexOf("bitmaps.evictAll()")
        assertTrue(targetsClear >= 0 && associationsClear > targetsClear)
        assertTrue(bitmapEviction > associationsClear)
        assertTrue(clear.indexOf("targets.values.toList().forEach { Glide.with(this).clear(it) }") < targetsClear)
    }

    @Test
    fun everyNativeReaderImagePathIsBoundedBeforeEnteringTheViewLru() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val bounds = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderBitmapBounds.kt").readText()
        assertTrue(view.contains("LegadoPageReaderBitmapBounds.resolve("))
        assertTrue(view.contains(".override(decodeSize.widthPx, decodeSize.heightPx)"))
        assertTrue(view.contains("createReaderOwnedBitmap(resource, transfersOwnership = false)"))
        assertTrue(view.contains("createReaderOwnedBitmap(\n                                            sourceBitmap,"))
        assertTrue(view.contains("createReaderOwnedBitmap(svgBitmap, transfersOwnership = true)"))
        assertTrue(view.contains("Canvas(copy).drawBitmap("))
        assertTrue(view.contains("if (transfersOwnership && !source.isRecycled) source.recycle()"))
        assertTrue(bounds.contains("const val MAX_PIXELS: Long = 1024L * 1024L"))
        assertTrue(bounds.contains("const val MAX_EDGE: Int = 4096"))
        assertTrue(view.indexOf("ownedReaderBitmaps.add(retainedBitmap)") < view.indexOf("bitmaps.put(url, retainedBitmap)"))
        assertTrue(view.indexOf("ownedReaderBitmaps.add(bitmap)") < view.indexOf("bitmaps.put(url, bitmap)"))
    }

    @Test
    fun imageFallbackContainsOrdinaryFailuresButPreservesCancellationAndBitmapOwnership() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val fallback = view.substringAfter("fallback = imageDecodeScope.launch")
            .substringBefore("finally {")
        assertTrue(fallback.contains("catch (cancelled: CancellationException)"))
        assertTrue(fallback.contains("throw cancelled"))
        assertTrue(fallback.contains("catch (_: Exception)"))
        assertTrue(fallback.contains("Archive extraction, PDF renderer setup and file IO"))
        assertTrue(fallback.contains("ownedFallbackBitmap?.takeUnless(Bitmap::isRecycled)?.recycle()"))
        assertTrue(fallback.contains("createReaderOwnedBitmap(\n                                            sourceBitmap,"))
        assertTrue(fallback.contains("?.also { ownedFallbackBitmap = it }"))
        assertTrue(fallback.contains("SvgUtils.createBitmap(file.absolutePath, svgSize.widthPx, svgSize.heightPx)"))
        assertTrue(fallback.contains("if (ownedFallbackBitmap === bitmap)"))
        assertTrue(fallback.contains("ownedReaderBitmaps.add(bitmap)"))
        assertTrue(fallback.indexOf("ownedReaderBitmaps.add(bitmap)") < fallback.indexOf("bitmaps.put(url, bitmap)"))
        assertFalse(fallback.contains("sourceBitmap.recycle()"))
        val provider = File("src/main/java/io/legado/app/model/ImageProvider.kt").readText()
        assertTrue(provider.contains("if (cacheBitmap != null) return cacheBitmap"))
        assertTrue(provider.contains("put(vFile.absolutePath, bitmap)"))
        assertTrue(provider.contains("if (oldValue != errorBitmap)"))
        assertTrue(provider.contains("oldValue.recycle()"))
    }

    @Test
    fun nativePdfPagesUseBoundedDirectRenderingInsteadOfPersistentFullPageImageCache() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val pdf = File("src/main/java/io/legado/app/model/localBook/PdfFile.kt").readText()
        val pdfBounds = File("src/main/java/io/legado/app/model/localBook/PdfReaderBitmapBounds.kt").readText()
        assertTrue(activity.contains("if (models.book.isPdf) null"))
        assertTrue(activity.contains("PdfFile.renderPageBitmap(models.book, source, widthPx, heightPx)"))
        assertTrue(activity.contains("transfersOwnership = true"))
        assertTrue(activity.contains("ImageProvider.getImage(models.book, source, widthPx, heightPx)"))
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(view.contains("imageBitmapResolverTransfersOwnership"))
        assertTrue(view.contains("ownedFallbackBitmap?.takeUnless(Bitmap::isRecycled)?.recycle()"))
        assertTrue(view.contains("if (ownedFallbackBitmap === bitmap)"))
        assertTrue(pdf.contains("fun renderPageBitmap(book: Book, href: String, widthPx: Int, heightPx: Int): Bitmap?"))
        assertTrue(pdfBounds.contains("MAX_PIXELS"))
        assertTrue(pdfBounds.contains("MAX_EDGE"))
        assertTrue(pdf.contains("renderRegion(book, pageIndex, bitmap, destination, bounds)"))
        assertTrue(pdf.contains("bitmap.recycle()"))
    }

    @Test
    fun nativeEpubAndMobiImageFallbackMaterializesArchiveResourcesBeforeBitmapDecode() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val materialize = activity.indexOf("ImageProvider.cacheImage(models.book, source, models.source)")
        val decode = activity.indexOf("ImageProvider.getImage(models.book, source, widthPx, heightPx)", materialize)
        assertTrue(materialize >= 0 && decode > materialize)
        assertTrue(view.contains("imageBitmapResolver: (suspend (String, Int, Int) -> Bitmap?)?"))
        assertTrue(view.contains("bitmapResolver?.invoke(url, decodeSize.widthPx, decodeSize.heightPx)"))
        assertTrue(view.contains("withContext(Dispatchers.IO)"))
    }

    @Test
    fun nativeImageRendererLoadsBookScopedCachedFilesAfterMeasuredImageResolution() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(activity.contains("pageReaderView.setImageFileResolver"))
        assertTrue(activity.contains("BookHelp.getImage(models.book, source).takeIf { it.isFile }"))
        assertTrue(view.contains("imageFileResolver?.invoke(url)?.takeIf { it.isFile }"))
        assertTrue(view.contains(".load(cachedFile ?: requestUrl)"))
        assertTrue(view.contains("imageFileResolver = null"))
    }

    @Test
    fun uncachedImagesFallBackToPinnedImageProviderBeforeNativeMeasurement() {
        val resolver = File("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInputResolver.kt").readText()
        val upstream = File("src/main/java/app/badcat/client/runtime/LegadoPageLayoutModels.kt").readText()
        assertTrue(resolver.contains("LegadoCachedImageDimensions.readExistingInfo(models.book, source)"))
        assertTrue(resolver.contains("?: ImageProvider.getImageSize(models.book, source, requestSource)"))
        assertTrue(resolver.contains("if (!isRequestCurrent()) return null"))
        assertTrue(resolver.contains("catch (cancelled: CancellationException)"))
        assertTrue(upstream.contains("val source: BookSource"))
    }

    @Test
    fun doublePageSettingFlowsIntoHalfWidthLayoutAndSpreadComposition() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val viewport = File("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInput.kt").readText()
        val coordinator = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val composer = File("src/main/java/app/badcat/client/runtime/LegadoPageDoublePageComposer.kt").readText()
        assertTrue(activity.contains("AppConfig.doublePageHorizontal"))
        assertTrue(activity.contains("doublePage = doublePageEnabled"))
        assertTrue(viewport.contains("if (doublePage) widthPx / 2 else widthPx"))
        assertTrue(coordinator.contains("LegadoPageDoublePageComposer.compose"))
        assertTrue(coordinator.contains("input.style.enableReview && !viewport.doublePage"))
        assertTrue(composer.contains("chapter.pages.chunked(2)"))
        assertTrue(composer.contains("it.translated(halfWidth, leftColumn = false)"))
        assertTrue(composer.contains("isLeftLine = line.isLeftLine"))
        assertTrue(coordinator.contains("pageChapterPositions = spreadChapter.pages.map { it.chapterPosition }"))
    }

    @Test
    fun requestDefensivelySnapshotsMutableTextAndPaintInputs() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        assertTrue(source.contains("Collections.unmodifiableList(ArrayList(bodyTextList))"))
        assertTrue(source.contains("Collections.unmodifiableList(ArrayList(highlightSourceRanges))"))
        assertTrue(source.contains("highlightTitleSourceLengthUtf16"))
        assertTrue(source.contains("private val bodyPaintSnapshot = TextPaint(bodyPaint)"))
        assertTrue(source.contains("private val titlePaintSnapshot = TextPaint(titlePaint)"))
        assertTrue(source.contains("val bodyPaint: TextPaint get() = TextPaint(bodyPaintSnapshot)"))
        assertTrue(source.contains("val titlePaint: TextPaint get() = TextPaint(titlePaintSnapshot)"))
    }

    @Test
    fun titleMetricHighlightsUseARequestFencedSecondTitleMeasurement() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val titleProducer = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterTitleLayoutProducer.kt").readText()
        val titleTextProducer = File("src/main/java/app/badcat/client/runtime/LegadoPageTitleTextLayoutProducer.kt").readText()
        assertTrue(source.contains("val titleMetricRanges"))
        assertTrue(source.contains("if (titleMetricRanges.isNotEmpty())"))
        assertTrue(source.contains("val measuredTitle = produceTitle(titleMetricRanges.map"))
        assertTrue(source.contains("measuredTitle.titleLayoutLengthUtf16 != unstyledTitle.titleLayoutLengthUtf16"))
        assertTrue(source.contains("if (bodyMetricSourceRanges.isNotEmpty())"))
        assertTrue(source.contains("plan.blocks.all { block ->"))
        assertTrue(titleProducer.contains("highlightRanges = lineHighlights"))
        assertTrue(titleTextProducer.contains("highlightRanges = highlightRanges"))
    }

    @Test
    fun htmlParagraphEdgesTriggerASecondMappedBodyMeasurement() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val html = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        assertTrue(source.contains("needsHtmlParagraphRemeasure"))
        assertTrue(source.contains("produceBody(bodyLayoutRanges, htmlParagraphEdges)"))
        assertTrue(source.contains("secondMapped != mappedHighlights"))
        assertTrue(html.contains("val edgeSpanned = applyParagraphEdges(") && html.contains("spanned, chapterStartUtf16, paragraphEdges, lineWidthPx,"))
        assertTrue(html.contains("Spanned.SPAN_PARAGRAPH"))
    }

    @Test
    fun resolvedTitleImagesCanUseFencedTitleMetricRemeasurement() {
        val coordinator = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val titleProducer = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterTitleLayoutProducer.kt").readText()
        assertTrue(coordinator.contains("titleImageMetricSupported"))
        assertTrue(coordinator.contains("LegadoPageImageOptionsParser.resolveTitle("))
        assertTrue(coordinator.contains("request.titleImageSource?.let { source ->"))
        assertTrue(coordinator.contains("} != null"))
        assertFalse(coordinator.contains("request.titleImageSource != null"))
        assertTrue(titleProducer.contains("val lineHighlights = highlightRanges.mapNotNull"))
        assertTrue(titleProducer.contains("Math.addExact(cursor, start - titleLine.sourceStartUtf16)"))
        assertTrue(titleProducer.contains("highlightRanges = lineHighlights"))
        assertTrue(titleProducer.contains("singleImageStyle = false"))
    }

    @Test
    fun zhLayoutFontSizeMetricHighlightsUsePerLineMetricsForTitleAndBody() {
        val coordinator = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageParagraphLayoutProducer.kt").readText()
        assertFalse(coordinator.contains("titleZhMetricsSupported"))
        assertFalse(coordinator.contains("zhBodyMetricsSupported"))
        assertTrue(producer.contains("fontMetricsByUtf16"))
        assertTrue(producer.contains("if (style.changesTextMetrics)"))
        assertFalse(producer.contains("if (style.resolvedFontSize != null)"))
        assertTrue(producer.contains("lineDescent - fontMetrics.descent"))
        assertFalse(producer.contains("hasZhLayoutFontSizeHighlight"))
    }

    @Test
    fun bodyMetricHighlightsMaySpanImagePlaceholdersAndRemeasureTextSegments() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterBodyLayoutProducer.kt").readText()
        assertTrue(source.contains("block.kind == LegadoPageChapterContentPlan.Kind.TEXT"))
        assertTrue(source.contains("ImageColumn owns one UTF-16 placeholder"))
        assertFalse(source.contains("bodyImagePositions"))
        assertTrue(source.contains("bodyLayoutRanges = mappedHighlights.filter"))
        assertTrue(producer.contains("layoutCursor = Math.addExact(layoutCursor, 1)"))
        assertTrue(producer.contains("val segmentText = StringBuilder()") && producer.contains("fun flushTextSegment()"))
        assertTrue(producer.contains("appendTextSegment(value, layoutPosition + layoutCursor, segmentImages.toMap())"))
    }

    @Test
    fun htmlMetricHighlightsUseTheRequestFencedSecondBodyMeasurement() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val html = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        assertTrue(source.contains("if (bodyMetricSourceRanges.isNotEmpty())"))
        assertTrue(source.contains("useZhLayout = request.useZhLayout"))
        assertTrue(html.contains("HtmlHighlightMetricsSpan"))
        assertTrue(html.contains("if (style.changesTextMetrics)"))
        assertTrue(html.contains("edgeSpanned.getSpans(index, next, MetricAffectingSpan::class.java)"))
    }

    @Test
    fun coordinatorRunsTheRealTitleBodyAssemblerChainAndRejectsStaleRequests() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        assertTrue(source.contains("LegadoPageChapterContentPlan.create"))
        assertTrue(source.contains("LegadoPageChapterTitleLayoutProducer.produce"))
        assertTrue(source.contains("LegadoPageChapterBodyLayoutProducer.produce"))
        assertTrue(source.contains("LegadoPageTextLayoutAssembler.assembleChapterResult"))
        assertTrue(source.contains("active.ensureActive()"))
        assertTrue(source.contains("isRequestCurrent()"))
        assertTrue(source.contains("it.complete &&"))
        assertTrue(source.contains("it.pageStarts.size == layout.chapter.pageSize"))
        assertTrue(source.contains("unsupported-body-block"))
        assertTrue(source.contains("LegadoPageHighlightRangeMapper.map("))
        assertTrue(source.contains("body = secondBody"))
        assertTrue(source.contains("if (secondMapped != mappedHighlights) return@withContext null"))
        assertTrue(source.contains("bodyLayoutRanges = mappedHighlights.filter"))
        assertTrue(source.contains("useZhLayout = request.useZhLayout"))
        assertTrue(source.contains("it.style.reserveTextSpace && it.style.resolvedHorizontalPadding != null"))
        val paragraph = File("src/main/java/app/badcat/client/runtime/LegadoPageParagraphLayoutProducer.kt").readText()
        assertTrue(paragraph.contains("getTextWidthsCompat(runText)"))
        assertTrue(paragraph.contains("letterSpacing * textSize"))
        assertTrue(paragraph.contains("private const val REVIEW_CHAR = '꧁'"))
        assertTrue(paragraph.contains("HighlightMetricsSpan"))
        assertTrue(paragraph.contains("PaddingGlyphSpan"))
        assertTrue(paragraph.contains("measuredWidthPx"))
        assertTrue(paragraph.contains("paint.set(styled)"))
    }

    @Test fun finalParagraphEdgesReachReviewColumnAssembler() {
        val coordinator = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val assembler = File("src/main/java/app/badcat/client/runtime/LegadoPageTextLayoutAssembler.kt").readText()
        assertTrue(coordinator.contains("paragraphEdges = paragraphEdges"))
        assertTrue(assembler.contains("attach(measuredLines, inputs, paragraphEdges)"))
        assertTrue(coordinator.contains("titleHighlights = mappedHighlights.filter"))
        assertTrue(coordinator.contains("titleParagraphEdges + bodyParagraphEdges"))
    }

    @Test
    fun ordinaryPageNavigationRetainsImageCacheAndPendingRequests() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val setPageStart = view.indexOf("private fun setPage(")
        val setPageEnd = view.indexOf("\n    fun setReadAloudPosition", setPageStart)
        assertTrue(setPageStart >= 0 && setPageEnd > setPageStart)
        val setPage = view.substring(setPageStart, setPageEnd)
        assertFalse(setPage.contains("clearImageRequests()"))
        assertTrue(view.contains("private val bitmaps = object : LruCache<String, Bitmap>"))
        assertTrue(view.contains("private fun clearImageRequests()"))
        val clearChapterStart = view.indexOf("fun clearChapter()")
        val clearChapterEnd = view.indexOf("\n    fun showPage(", clearChapterStart)
        assertTrue(clearChapterStart >= 0 && clearChapterEnd > clearChapterStart)
        assertTrue(view.substring(clearChapterStart, clearChapterEnd).contains("clearImageRequests()"))
        val detachStart = view.indexOf("override fun onDetachedFromWindow()")
        val detachEnd = view.indexOf("\n    private fun dispatchPageChanged()", detachStart)
        assertTrue(detachStart >= 0 && detachEnd > detachStart)
        assertTrue(view.substring(detachStart, detachEnd).contains("clearImageRequests()"))
    }


    @Test
    fun failedGlideTargetIsReleasedBeforeFallbackOrEarlyReturn() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val failedStart = view.indexOf("override fun onLoadFailed")
        val clearedStart = view.indexOf("override fun onLoadCleared", failedStart)
        assertTrue(failedStart >= 0 && clearedStart > failedStart)
        val failed = view.substring(failedStart, clearedStart)
        val release = failed.indexOf("Glide.with(this@LegadoPageReaderView).clear(this)")
        val fallbackCheck = failed.indexOf("if (bitmapResolver == null && svgFile == null) return")
        val fallbackStart = failed.indexOf("fallback = imageDecodeScope.launch")
        assertTrue(release >= 0)
        assertTrue(fallbackCheck > release)
        assertTrue(fallbackStart > release)
        assertTrue(failed.indexOf("if (targets[url] === this) targets.remove(url)") < release)
    }

    @Test
    fun svgFallbackIsRegisteredBeforeDecodeAndDeduplicatedPerImage() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val requestStart = view.indexOf("private fun requestImage(")
        val targetStart = view.indexOf("val target = object : CustomTarget<Bitmap>()", requestStart)
        assertTrue(requestStart >= 0 && targetStart > requestStart)
        val requestSetup = view.substring(requestStart, targetStart)
        assertTrue(requestSetup.contains("url in imageFallbackJobs"))
        val failedStart = view.indexOf("override fun onLoadFailed")
        val clearedStart = view.indexOf("override fun onLoadCleared", failedStart)
        assertTrue(failedStart >= 0 && clearedStart > failedStart)
        val failed = view.substring(failedStart, clearedStart)
        assertTrue(failed.contains("launch(start = CoroutineStart.LAZY)"))
        assertTrue(failed.indexOf("imageFallbackJobs[url] = fallback") < failed.indexOf("fallback.start()"))
        assertTrue(failed.contains("if (imageFallbackJobs[url] === fallback) imageFallbackJobs.remove(url)"))
        assertTrue(failed.contains("if (imageFallbackJobs[url] === fallback) imageFallbackJobs.remove(url)"))
    }

    @Test
    fun glideImageFailureFallsBackThroughPinnedImageProviderWithMeasuredColumnBounds() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(activity.contains("pageReaderView.setImageBitmapResolver"))
        assertTrue(activity.contains("ImageProvider.getImage(models.book, source, widthPx, heightPx)"))
        assertTrue(activity.contains("ImageProvider.cacheImage(models.book, source, models.source)"))
        assertTrue(activity.contains("catch (cancelled: CancellationException)"))
        assertTrue(activity.contains("ImageProvider.getImage returns its"))
        assertTrue(view.contains("private var imageBitmapResolver: (suspend (String, Int, Int) -> Bitmap?)? = null"))
        assertTrue(view.contains(".forEach { requestImage(it, line.heightPx) }"))
        assertTrue(view.contains("val fallbackWidthPx = (column.endPx - column.startPx).roundToInt().coerceAtLeast(1)"))
        assertTrue(view.contains("val fallbackHeightPx = lineHeightPx.roundToInt().coerceAtLeast(1)"))
        assertTrue(view.contains("bitmapResolver?.invoke(url, decodeSize.widthPx, decodeSize.heightPx)"))
        assertTrue(view.contains("createReaderOwnedBitmap(\n                                            sourceBitmap,"))
        assertTrue(view.contains("withContext(Dispatchers.IO)"))
        assertTrue(view.contains("requestGeneration != imageRequestGeneration"))
        assertTrue(view.contains("imageFallbackJobs[url] === fallback"))
        assertTrue(view.contains("imageBitmapResolver = null"))
    }


    @Test
    fun pdfOwnedBitmapsFitTheReaderLruAndAreRecycledWhenEvicted() {
        val bounds = File("src/main/java/io/legado/app/model/localBook/PdfReaderBitmapBounds.kt").readText()
        val pdf = File("src/main/java/io/legado/app/model/localBook/PdfFile.kt").readText()
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(bounds.contains("const val MAX_PIXELS: Long = 2L * 1024L * 1024L"))
        assertTrue(pdf.contains("PdfReaderBitmapBounds.resolve(widthPx, heightPx)"))
        assertTrue(view.contains("LruCache<String, Bitmap>(8 * 1024)"))
        assertTrue(view.contains("ownedReaderBitmaps.add(bitmap)"))
        assertTrue(view.contains("ownedReaderBitmaps.remove(oldValue)"))
        assertTrue(view.contains("oldValue.recycle()"))
    }
    @Test
    fun layoutInputImageResolutionUsesOnlyVisibleTitleAndBodySources() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val resolver = File("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInputResolver.kt").readText()
        assertTrue(activity.contains("LegadoPageLayoutInputResolver.visibleImageSources("))
        assertTrue(activity.contains("showTitleImage = style.showTitleImage"))
        assertTrue(activity.contains("enableImage = style.enableImage"))
        assertTrue(activity.contains("titleImageSource = if (style.showTitle && style.showTitleImage) titleImage else null"))
        assertTrue(resolver.contains("if (showTitle && showTitleImage)"))
        assertTrue(resolver.contains("if (enableImage)"))
    }


    @Test
    fun canvasExternalLinksUseThePinnedUserConfirmationGate() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val callback = activity.substringAfter("onLinkClick = { column ->")
            .substringBefore("onCenterTap =")
        val confirmation = File("src/main/java/app/badcat/client/SourceOpenUrlConfirmActivity.kt").readText()
        assertTrue(callback.contains("LegadoPageLinkTargetResolver.resolve(currentChapterUrl, target)"))
        assertTrue(callback.contains("!chapter.isVolume"))
        assertTrue(callback.contains("loadChapterAt(chapterIndex)"))
        assertTrue(callback.contains("SourceOpenUrlConfirmActivity::class.java"))
        assertTrue(callback.contains(".putExtra(\"uri\", resolved.url)"))
        assertFalse(callback.contains("Intent(Intent.ACTION_VIEW, Uri.parse(resolved.url))"))
        assertTrue(confirmation.contains("intent.getStringExtra(\"uri\")"))
        assertTrue(confirmation.contains(".setPositiveButton(if (isImport) \"导入\" else \"打开\")"))
        assertTrue(confirmation.contains("private fun openExternal(uri: Uri)"))
    }

    @Test
    fun mathMlTokenSubsetIsBoundedAndKeepsComplexMarkupOnFallback() {
        val parser = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlSpannedParser.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        assertTrue(parser.contains("prepareMathMlHtml(inlineSvg.html)"))
        assertTrue(parser.contains("MathMlPreparation"))
        assertTrue(parser.contains("html-mathml-css-cascade-unsupported"))
        assertTrue(parser.contains("sourceLayoutMap = if (parsedHtml.imageSourcesConsistent) createSourceLayoutMap"))
        assertFalse(parser.contains("activeForeignContentUnsupportedReason"))
        assertTrue(parser.contains("val allowedElements = setOf("))
        assertTrue(parser.contains("MathMlGeneratedSpan"))
        assertTrue(parser.contains("mathMlTags = setOf("))
        assertTrue(parser.contains("appendMathGeneratedAtSourceBoundary"))
        assertTrue(parser.contains("\"mroot\" -> appendGeneratedMathText(output, \"root(\""))
        assertTrue(parser.contains("appendGeneratedMathText(output, \"root(\")"))
        assertTrue(parser.contains("appendGeneratedMathText(output, \",\")"))
        assertTrue(parser.contains("\"mover\", \"munder\""))
        assertTrue(parser.contains("parent.tag == \"mover\""))
        assertTrue(parser.contains("parent.tag == \"munder\""))
        assertTrue(parser.contains("\"mfenced\""))
        assertTrue(parser.contains("appendGeneratedMathText(output, \"(\")"))
        assertTrue(parser.contains("parent.tag == \"mfenced\" && parent.directChildCount > 0"))
        assertTrue(parser.contains("parent.pendingSeparatorOffset = output.length"))
        assertTrue(parser.contains("val separators = parent.fenceConfig?.separators.orEmpty()"))
        assertTrue(parser.contains("insertGeneratedMathText(output, separatorOffset, separators[separatorIndex].toString())"))
        assertTrue(parser.contains("if (name == \"mfenced\")"))
        assertTrue(parser.contains("children.size in 1..32"))
        assertTrue(parser.contains("mphantom"))
        assertTrue(parser.contains("\"mspace\""))
        assertTrue(parser.contains("MathMlSpaceSpan"))
        assertTrue(parser.contains("data class MathMlSpaceDimension"))
        assertTrue(parser.contains("metrics.height.ex"))
        assertTrue(parser.contains("metrics.depth.ex"))
        assertTrue(parser.contains("paint.getTextBounds(\"x\", 0, 1, xBounds)"))
        assertTrue(parser.contains("parseMathMlSpaceDimension"))
        assertTrue(parser.contains("it.ascent = minOf(it.ascent, -heightPx)"))
        assertTrue(parser.contains("it.descent = maxOf(it.descent, depthPx)"))
        assertTrue(parser.contains("it.top = minOf(it.top, it.ascent)"))
        assertTrue(parser.contains("it.bottom = maxOf(it.bottom, it.descent)"))
        assertFalse(parser.contains("it.leading = 0"))
        assertTrue(parser.contains("MathMlSpaceSpan(metrics)"))
        assertTrue(parser.contains("appendGeneratedMathSpace"))
        assertTrue(parser.contains("val noBreak = metrics.linebreak == \"nobreak\""))
        assertTrue(parser.contains("if (noBreak) output.append('\\u2060')"))
        assertTrue(parser.contains("markerStart + 1"))
        val mathSpaceValidator = parser.substringAfter("fun validExpression(").substringBefore("if (name == \"mrow\")")
        assertTrue(mathSpaceValidator.contains("setOf(\"width\", \"height\", \"depth\", \"linebreak\")"))
        assertTrue(mathSpaceValidator.contains("linebreak !in setOf(\"auto\", \"nobreak\")"))
        assertTrue(parser.contains("MathML mspace is an empty element"))
        assertTrue(parser.contains("val childStart = output.length"))
        assertTrue(parser.contains("parentFrame.tag == \"mfrac\" && parentFrame.directChildCount == 1"))
        assertTrue(parser.contains("parentFrame.tag == \"mroot\" && parentFrame.directChildCount == 1"))
        assertTrue(parser.contains("parentFrame.tag == \"mfenced\""))
        assertTrue(parser.contains("mathMlSpaceMetricsByElement"))
        assertTrue(parser.contains("List<MathMlSpaceMetrics?>"))
        assertTrue(producer.contains("MathMlSpaceSpan"))
        assertTrue(producer.contains("span !is LegadoPageHtmlSpannedParser.MathMlSpaceSpan"))
        assertTrue(parser.contains("MathMlPhantomSpan()"))
        assertTrue(parser.contains("validExpression(it, structuredDepth, allowMrow = true)"))
        assertTrue(parser.contains("children.any { hasVisibleContent(it) }"))
        assertTrue(parser.contains("children[1].normalName() != \"mo\""))
        assertTrue(parser.contains("\"msup\", \"mover\" -> SuperscriptSpan()"))
        assertTrue(parser.contains("fun validExpression("))
        assertTrue(parser.contains("structuredDepth >= 2"))
        assertTrue(parser.contains("val nestedStructured"))
        assertTrue(parser.contains("frame.needsGrouping"))
        assertTrue(parser.contains("appendGeneratedMathText(output, \"(\")"))
        assertTrue(parser.contains("while (true)"))
        assertTrue(parser.contains("element.textNodes().isEmpty()"))
        assertTrue(parser.contains("children.any { hasVisibleContent(it) }"))
    }

    @Test
    fun mathMlScriptTokensUseRealSuperscriptSubscriptSpanAndCanvasBaselinePipeline() {
        val parser = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlSpannedParser.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        val model = File("src/main/java/app/badcat/client/runtime/LegadoPageTextChapter.kt").readText()
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()

        assertTrue(parser.contains("validScriptBase(children[0])"))
        assertTrue(producer.contains("MathMlPhantomSpan::class.java"))
        assertTrue(producer.contains("if (isMathMlPhantom) android.graphics.Color.TRANSPARENT"))
        assertTrue(producer.contains("if (isMathMlPhantom) null"))
        assertTrue(parser.contains("parent.directChildCount == 1"))
        assertTrue(parser.contains("children.all { validToken(it, allowWhitespaceMtext = true) }"))
        assertTrue(parser.contains("SuperscriptSpan()"))
        assertTrue(parser.contains("SubscriptSpan()"))
        assertTrue(producer.contains("baselineShiftPx = metricPaint.baselineShift.toFloat()"))
        assertTrue(model.contains("val baselineShiftPx: Float = 0f"))
        assertTrue(view.contains("column.baselineShiftPx"))
    }

    @Test
    fun inlineSvgUsesTheAllowlistedSourceAndRealCanvasImagePipeline() {
        val parser = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlSpannedParser.kt").readText()
        val svg = File("src/main/java/io/legado/app/utils/SvgUtils.kt").readText()
        val inputResolver = File("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInputResolver.kt").readText()
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()

        assertTrue(parser.contains("prepareInlineSvgHtml"))
        assertTrue(parser.contains("isSafeInlineSvg"))
        assertTrue(parser.contains("createSourceLayoutMap(html, spanned, normalized.inlineSvgRecords)"))
        assertTrue(parser.contains("html-svg-css-cascade-unsupported"))
        assertTrue(parser.contains("html-svg-inline-source-forged"))
        assertTrue(parser.contains("INLINE_SVG_RESOURCE_LIMIT_SENTINEL"))
        assertTrue(inputResolver.contains("INLINE_SVG_RESOURCE_LIMIT_SENTINEL"))
        assertTrue(svg.contains("inlineSvgSource(svgText: String)"))
        assertTrue(svg.contains("getSizeFromInlineSvgSource(source: String)"))
        assertTrue(svg.contains("fun createBitmapFromInlineSvgSource(source: String, width: Int, height: Int? = null)"))
        assertTrue(inputResolver.contains("SvgUtils.getSizeFromInlineSvgSource(source)"))
        assertTrue(activity.contains("SvgUtils.createBitmapFromInlineSvgSource(source, widthPx, heightPx)"))
        val inlineRequest = view.indexOf("if (SvgUtils.isInlineSvgSource(url))")
        val inlineFallback = view.indexOf("target.onLoadFailed(null)", inlineRequest)
        assertTrue(inlineRequest >= 0 && inlineFallback > inlineRequest)
        assertTrue(view.contains("requestGeneration != imageRequestGeneration"))
    }

    @Test
    fun htmlCanvasColumnsKeepZeroAdvanceShapingMarksWithTheirBaseGlyph() {
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        assertTrue(producer.contains("paint.getTextWidths(measuredSpanned, 0, measuredSpanned.length, clusterWidths)"))
        assertTrue(producer.contains("clusterWidths[next] == 0f"))
        assertTrue(producer.contains("!isZeroWidthChar(measuredSpanned[next])"))
        assertTrue(producer.contains("measuredSpanned.subSequence(index, next).toString()"))
        assertTrue(producer.contains("char.code == 0x200B || char.code == 0x200C || char.code == 0x2060"))
        assertTrue(producer.contains("getSpans(next, next + 1, ReplacementSpan::class.java).isEmpty()"))
    }

    @Test
    fun htmlButtonReplacementSpanIsConsumedAsOneCanvasActionColumn() {
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        val loop = producer.substringAfter("while (index < end) {").substringBefore("val value = measuredSpanned.subSequence(index, next)")
        assertTrue(loop.contains("LegadoPageHtmlSpannedParser.ButtonSpan::class.java"))
        assertTrue(loop.contains("val buttonStart = measuredSpanned.getSpanStart(button)"))
        assertTrue(loop.contains("val buttonEnd = measuredSpanned.getSpanEnd(button)"))
        assertTrue(loop.contains("buttonStart != index || buttonEnd <= index || buttonEnd > end"))
        assertTrue(loop.contains("next = buttonEnd"))
        val buttonBranch = producer.substringAfter("if (button != null) {").substringBefore("val isRule =")
        assertTrue(buttonBranch.contains("layout.getPrimaryHorizontal(next)"))
        assertTrue(buttonBranch.contains("label = button.name"))
        assertTrue(buttonBranch.contains("index = next"))
    }



    @Test
    fun simpleRubySpanFlowsThroughMeasuredColumnsAndCanvasDrawing() {
        val parser = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlSpannedParser.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        val model = File("src/main/java/app/badcat/client/runtime/LegadoPageTextChapter.kt").readText()
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(parser.contains("prepareRubyHtml"))
        assertTrue(parser.contains("Parser.htmlParser().setTrackPosition(true).parseInput(html, \"\""))
        assertTrue(parser.contains("rewriteRubyTagNamesForTagSoup"))
        assertTrue(parser.contains("RubySpan(base, annotation.trim())"))
        assertTrue(producer.contains("LegadoPageHtmlSpannedParser.RubySpan::class.java"))
        assertTrue(producer.contains("rubyBaseText = ruby?.baseText"))
        assertTrue(model.contains("val rubyAnnotationText: String? = null"))
        assertTrue(view.contains("canvas.drawText(rubyAnnotation"))
        assertTrue(view.contains("chapterEnd = column.chapterStart + rubyBase.length"))
    }


    @Test
    fun pdfPagesUseTheNativeBitmapResolverBeforeAnyGlideNetworkAttempt() {
        val pdf = File("src/main/java/io/legado/app/model/localBook/PdfFile.kt").readText()
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()

        assertTrue(pdf.contains("append(\"<img src=\").append('\"').append(it).append('\"')"))
        val pdfResolverStart = activity.indexOf("PdfFile.renderPageBitmap(models.book, source, widthPx, heightPx)")
        assertTrue(pdfResolverStart >= 0)
        val pdfSetupStart = activity.lastIndexOf("if (models.book.isPdf) {", pdfResolverStart)
        val pdfSetupEnd = activity.indexOf("} else {", pdfResolverStart)
        assertTrue(pdfSetupStart >= 0 && pdfSetupEnd > pdfSetupStart)
        assertTrue(activity.substring(pdfSetupStart, pdfSetupEnd).contains("preferBitmapResolver = true"))

        assertTrue(view.contains("preferBitmapResolver: Boolean = false"))
        val directBranch = view.indexOf("(preferImageBitmapResolver && imageBitmapResolver != null &&\n                !hasExplicitResourceScheme && !isProtocolRelative)")
        val directFallback = view.indexOf("target.onLoadFailed(null)", directBranch)
        val glideRequest = view.indexOf("Glide.with(this)", directBranch)
        assertTrue(directBranch >= 0 && directFallback > directBranch)
        assertTrue(glideRequest > directFallback)
    }


    @Test
    fun localArchiveImagesPreferTheBookScopedResolverInsteadOfGlideNetworkLoading() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val setup = activity.substringAfter("val localArchiveImageResources = models.book.isLocal")
            .substringBefore("if (nativePageAnimationSupported) pageReaderView.submitChapter")
        assertTrue(setup.contains("models.book.originName.substringAfterLast('.', \"\").lowercase()"))
        assertTrue(setup.contains("setOf(\"epub\", \"mobi\", \"azw\", \"azw3\", \"umd\")"))
        assertTrue(setup.contains("preferBitmapResolver = localArchiveImageResources"))
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(view.contains("!hasExplicitResourceScheme && !isProtocolRelative"))
    }



    @Test
    fun localArchiveResolverDoesNotInterceptAbsoluteHttpImageResources() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(view.contains("val hasExplicitResourceScheme = android.net.Uri.parse(url).scheme != null"))
        assertTrue(view.contains("val isProtocolRelative = url.startsWith(\"//\")"))
        assertTrue(view.contains("LegadoPageDataImage.isDataImage(url)"))
        assertTrue(view.contains("preferImageBitmapResolver && imageBitmapResolver != null &&\n                !hasExplicitResourceScheme && !isProtocolRelative"))
    }


}
