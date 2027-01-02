package app.badcat.client.runtime

import io.legado.app.help.HighlightStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoPageReaderViewContractTest {
    @Test
    fun nativeReaderConsumesMeasuredPagesAndOwnsPageNavigationAndImageLifecycle() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(source.contains("import android.view.ViewConfiguration"))
        assertTrue(source.contains("LegadoPageTextChapter"))
        assertTrue(source.contains("onDraw(canvas: Canvas)"))
        assertTrue(source.contains("line.paintMetrics?.createTextPaint()"))
        assertTrue(source.contains("LegadoPageImageColumn"))
        assertTrue(source.contains("var onImageLongPress: ((LegadoPageImageColumn) -> Unit)? = null"))
        assertTrue(source.contains("private fun imageColumnAt("))
        assertTrue(source.contains("onImageLongPress?.invoke(image)"))
        assertTrue(source.contains("fun refreshVisibleImages()"))
        assertTrue(source.contains("OkHttpModelLoader.sourceOriginOption"))
        assertTrue(source.contains("fun nextPage()"))
        assertTrue(source.contains("fun previousPage()"))
        assertTrue(source.contains("LegadoPageAccessibilityDescription.build("))
        assertTrue(source.contains("LegadoPageScrollGeometry.intersectsViewport("))
        assertTrue(source.contains("updateAccessibilityDescription()"))
        assertTrue(source.contains("contentDescription != description"))
        assertTrue(source.contains("filterIsInstance<LegadoPageButtonColumn>()"))
        assertTrue(source.contains("override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo)"))
        assertTrue(source.contains("AccessibilityNodeInfo.ACTION_SCROLL_FORWARD"))
        assertTrue(source.contains("AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD"))
        assertTrue(source.contains("horizontalScrollOffsetPx"))
        assertTrue(source.contains("LegadoPageHorizontalScrollGeometry.offsetForDrag"))
        assertTrue(source.contains("canvas.translate(paddingLeft + offsetPx - horizontalScrollOffsetPx"))
        assertTrue(source.contains("val localX = x - paddingLeft + horizontalScrollOffsetPx"))
        assertTrue(source.contains("AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT"))
        assertTrue(source.contains("AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT"))
        assertTrue(source.contains("override fun performAccessibilityAction(action: Int"))
        assertTrue(source.contains("canNavigateAccessibility(forward = true)"))
        assertTrue(source.contains("AccessibilityNodeInfo.RangeInfo.obtain("))
        assertTrue(source.contains("AccessibilityEvent.TYPE_VIEW_SCROLLED"))
        assertTrue(source.contains("isAccessibilityFocused"))
        assertTrue(source.contains("value.getPage(pageIndex)?.chapterPosition"))
        assertTrue(source.contains("clearImageRequests()"))
        assertTrue(source.contains("onPageChanged"))
        assertTrue(source.contains("line.touchedColumn"))
        assertTrue(source.contains("column.label"))
        assertTrue(source.contains("ReadBookConfig.textAccentColor"))
        assertTrue(source.contains("column.linkUrl != null"))
        assertTrue(source.contains("paint.isUnderlineText = column.linkUrl != null && !column.isUnderline"))
        assertTrue(source.contains("LegadoPageSimulationGeometry.frame"))
        assertTrue(source.contains("simulationCorner = LegadoPageSimulationGeometry.corner"))
        assertTrue(source.contains("simulationAnimationEndY"))
        assertTrue(source.contains("Pinned HorizontalPageDelegate.prevPageByAnim starts from the left/bottom edge"))
        assertTrue(source.contains("downX = width * 0.9f"))
        assertTrue(source.contains("downX = 0f"))
        assertTrue(source.contains("ThemeStore.accentColor(context)"))
        assertTrue(source.contains("LegadoPageReviewIconBitmapCache"))
        assertTrue(source.contains("reviewIconBitmapCache.get(column.count"))
        assertTrue(source.contains("reviewIconBitmapCache.get(\n            count,"))
        assertTrue(source.contains("LegadoPageHighlightRenderer.drawFills("))
        assertTrue(source.contains("LegadoPageReadAloudHighlight.paragraphNumberAt(current, layoutPosition)"))
        assertTrue(source.contains("LegadoPageReadAloudHighlight.isActiveLine(it, paragraphNumber)"))
        assertTrue(source.contains("Color.argb(46, 255, 196, 64)"))
        assertTrue(source.contains("LegadoPageHighlightRenderer.drawText("))
        assertTrue(source.contains("color = column.decorationColor ?: paint.color"))
        assertTrue(source.contains("column.textShadows != null"))
        assertTrue(source.contains("paint.textSkewX = column.textSkewX"))
        assertTrue(source.contains("android.text.TextPaint(basePaint)"))
        assertTrue(source.contains("cssTextShadows = column.textShadows"))
        val shadowRenderer = File("src/main/java/app/badcat/client/runtime/LegadoPageHighlightRenderer.kt").readText()
        assertTrue(shadowRenderer.contains("cssTextShadows?.takeIf { it.isNotEmpty() }?.let { shadows ->"))
        assertTrue(shadowRenderer.contains("shadows.asReversed().forEach { shadow ->"))
        assertTrue(shadowRenderer.contains("val shadowPaint = Paint(paint)"))
        assertTrue(shadowRenderer.contains("shadow.resolve(basePaint.textSize)"))
        assertTrue(shadowRenderer.contains("resolved.color ?: basePaint.color"))
        assertTrue(shadowRenderer.contains("shadowPaint.clearShadowLayer()"))
        assertTrue(shadowRenderer.indexOf("shadows.asReversed().forEach") < shadowRenderer.indexOf("canvas.drawText(text, column.startPx + renderedOffset, line.lineBasePx, paint)"))
        assertTrue(source.contains("if (column.textShadows != null) android.text.TextPaint(basePaint) else basePaint"))
        assertTrue(source.contains("DashPathEffect(floatArrayOf(strokeWidth, strokeWidth * 2f), 0f)"))
        assertTrue(source.contains("pathEffect = DashPathEffect("))
        assertTrue(source.contains("floatArrayOf(strokeWidth * 4f, strokeWidth * 2f), 0f,"))
        assertTrue(source.contains("LegadoPageCssDecorationRuns.merge(cssDecorationSegments)"))
        assertTrue(source.contains("var cssDecorationBreakPending = false"))
        assertTrue(source.contains("if (!hasVisibleCssDecoration) cssDecorationBreakPending = true"))
        assertTrue(source.contains("breakBefore = cssDecorationBreakPending"))
        val decorationRuns = File("src/main/java/app/badcat/client/runtime/LegadoPageCssDecorationRuns.kt").readText()
        assertTrue(decorationRuns.contains("endPx >= startPx"))
        assertTrue(decorationRuns.contains("if (endPx > startPx)"))
        assertTrue(source.contains("when (run.style)"))
        assertTrue(source.contains("\"double\" ->"))
        assertTrue(source.contains("\"wavy\" ->"))
        assertTrue(source.contains("canvas.drawPath(path, paint)"))
        assertTrue(source.contains("val offset = (paint.strokeWidth * 1.5f)"))
        assertTrue(source.contains("val decorationThickness = column.decorationThicknessPx ?: resources.displayMetrics.density"))
        assertTrue(source.contains("strokeWidth = run.strokeWidth"))
        assertTrue(source.contains("if (decorationThickness > 0f)"))
        assertTrue(source.contains("if (column.isUnderline || column.isStrikeThrough || column.isOverline)"))
        assertTrue(source.contains("columnBaseline + metrics.descent + column.decorationOffsetPx"))
        assertTrue(source.contains("underlineY = if (column.isUnderline)"))
        assertTrue(source.contains("LegadoPageHighlightRenderer.drawDecorations("))
        assertTrue(source.contains("line.paragraphDecorations.forEach"))
        assertTrue(source.contains("LegadoPageParagraphDecoration.Kind.BULLET"))
        assertTrue(source.contains("LegadoPageParagraphDecoration.Kind.QUOTE"))
        val highlightRenderer = File("src/main/java/app/badcat/client/runtime/LegadoPageHighlightRenderer.kt").readText()
        assertTrue(highlightRenderer.contains("sameBaseTextMetrics"))
        assertTrue(highlightRenderer.contains("first.typeface?.let { paint.typeface = it }"))
        assertTrue(highlightRenderer.contains("first.baselineShiftPx"))
        assertTrue(highlightRenderer.contains("first.textScaleX"))
        assertTrue(highlightRenderer.contains("first.fontFeatureSettings"))
        assertTrue(highlightRenderer.contains("first.textLocales == next.textLocales"))
        assertTrue(highlightRenderer.contains("first.wordSpacingPx == next.wordSpacingPx"))
        assertTrue(highlightRenderer.contains("paint.wordSpacing = first.wordSpacingPx"))
        val htmlProducer = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        assertTrue(htmlProducer.contains("sameMetricPaintState(measurePaint, metricPaint)"))
        assertTrue(source.contains("column.textLocales?.let { paint.textLocales = it }"))
        assertTrue(source.contains("paint.wordSpacing = column.wordSpacingPx"))
        val paintMetrics = File("src/main/java/app/badcat/client/runtime/LegadoPageTextPaintMetrics.kt").readText()
        val highlightSpacing = File("src/main/java/app/badcat/client/runtime/LegadoPageHighlightSpacing.kt").readText()
        assertTrue(paintMetrics.contains("Build.VERSION.SDK_INT >= 29 && wordSpacingPx != null"))
        assertTrue(paintMetrics.contains("wordSpacingPx = if (Build.VERSION.SDK_INT >= 29)"))
        assertTrue(highlightSpacing.contains("Build.VERSION.SDK_INT >= 29) paint.wordSpacing = column.wordSpacingPx"))
        assertTrue(highlightRenderer.contains("Build.VERSION.SDK_INT >= 29) basePaint.wordSpacing = column.wordSpacingPx"))
        assertTrue(source.contains("android.os.Build.VERSION.SDK_INT >= 26"))
        val wordSpacingSources = listOf(paintMetrics, htmlProducer, highlightSpacing, highlightRenderer, source,
            File("src/androidTest/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducerTest.kt").readText(),
            File("src/androidTest/java/app/badcat/client/runtime/LegadoPageHighlightSpacingTest.kt").readText(),
            File("src/androidTest/java/app/badcat/client/runtime/LegadoPageHighlightRendererTest.kt").readText()).joinToString("\n")
        assertTrue(Regex("SDK_INT\\s*>=\\s*29[^\\n]*wordSpacing|wordSpacing[^\\n]*SDK_INT\\s*>=\\s*29").containsMatchIn(wordSpacingSources))
        assertTrue(htmlProducer.contains("Build.VERSION.SDK_INT < 29 || measured.wordSpacing == drawn.wordSpacing"))
        assertTrue(highlightRenderer.contains("private fun sameBaseTextMetrics"))
        assertTrue(highlightRenderer.contains("sameDecorationMetrics(first, candidate)"))
        val htmlColumn = File("src/main/java/app/badcat/client/runtime/LegadoPageTextChapter.kt").readText()
        assertTrue(htmlColumn.contains("val wordSpacingPx: Float = 0f"))
        assertTrue(htmlColumn.contains("val textScaleX: Float = 1f"))
        assertTrue(source.contains("paint.textScaleX = column.textScaleX"))
        assertTrue(source.contains("highlightRanges = ranges.toList()"))
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("LegadoPageHighlightRangeMapper.map("))
        assertTrue(activity.contains("highlightSourceRanges = expectedHighlightRanges"))
        assertTrue(activity.contains("highlightTitleSourceLengthUtf16 = expectedTitle.length"))
        assertTrue(activity.contains("expectedHighlightMarkup === currentHighlightMarkup"))
        assertTrue(activity.contains("expectedHighlightRanges == currentHighlightMarkup?.highlightRanges.orEmpty()"))
        assertTrue(activity.contains("expectedTitle == currentChapterTitle"))
        assertTrue(activity.contains("expectedSourceId == sourceId"))
        assertTrue(activity.contains("expectedBookUrl == bookUrl"))
        assertTrue(activity.contains("expectedBodyContent === currentChapterBookContent"))
        assertTrue(activity.contains("expectedPaddingLeft == pageReaderView.paddingLeft"))
        assertTrue(activity.contains("width == pageReaderView.width && height == pageReaderView.height"))
        assertTrue(activity.contains("val sourceHighlightRanges = expectedHighlightRanges"))
        assertTrue(activity.contains("titleLengthUtf16 = expectedTitle.length"))
        assertTrue(activity.contains("reviewIconSvgTemplate = input.style.reviewIconSvgTemplate"))
        assertTrue(activity.contains("reviewIconAspectRatio = input.style.reviewIconAspectRatio"))
        assertTrue(activity.contains("reviewIconMaxPageWidthRatio = 0.5f"))
        assertTrue(activity.contains("AppConfig.doublePageHorizontal"))
        assertTrue(activity.contains("executeReaderButtonClick(column.label, action)"))
        assertTrue(activity.contains("runtime.evaluateBaseSourceScript(source, click)"))
        assertTrue(activity.contains("put(\"result\", null)"))
        assertTrue(activity.contains("buttonClickGeneration"))
        assertTrue(activity.contains("buttonClickJob?.cancel()"))
        assertTrue(activity.contains("\"0\" -> false"))
        assertTrue(activity.contains("\"1\" -> true"))
        assertTrue(activity.contains("\"2\" -> isLandscape && pageAnimMode != io.legado.app.constant.PageAnim.scrollPageAnim"))
        assertTrue(activity.contains("\"3\" -> (isLandscape || isTablet) &&"))
        assertTrue(activity.contains("width / 2 - expectedPaddingLeft - expectedPaddingRight > 0"))
        assertTrue(activity.contains("this@SourceChapterActivity.scheduleNativePageLayout()"))
        assertTrue(activity.contains("reviewIconColor = input.style.reviewIconColor"))
        assertTrue(activity.contains("nativePagePositionKey(expectedSourceId, expectedBookUrl, expectedChapter)"))
        assertTrue(activity.contains("sourceMap.layoutToSource(bodyLayoutPosition)"))
        assertTrue(activity.contains("sourceLayoutMap.sourceToLayout(safeSourcePosition)"))
        assertTrue(activity.contains("nativeScrollPositionKey"))
        assertTrue(activity.contains("nativePageAnimationMode == io.legado.app.constant.PageAnim.scrollPageAnim"))
        val restore = activity.substringAfter("val viewportPositionKey = chapterScrollPositionKey(")
            .substringBefore("readerAnchorState.clearPendingViewport()")
        assertTrue(restore.contains("val savedSourcePosition = replacePreviewLayoutSourcePosition ?: preferences.getInt("))
        assertTrue(restore.indexOf("val safeSourcePosition") < restore.indexOf("pageReaderView.showPage("))
        assertTrue(restore.contains("sourceLayoutMap.sourceToLayout(safeSourcePosition)"))
        assertTrue(activity.contains("pageReaderView.showLayoutPosition("))
        assertTrue(activity.contains("pageReaderView.publishCurrentPosition()"))
        assertTrue(source.contains("fun publishCurrentPosition()"))
        assertTrue(activity.contains("isImageBook = models.book.isImage"))
        assertTrue(activity.contains("isTextImageStyle = imageStyle?.equals"))
        assertTrue(activity.contains("noAnimScrollPage = io.legado.app.help.config.AppConfig.noAnimScrollPage"))
        val appConfig = File("src/main/java/io/legado/app/help/config/AppConfig.kt").readText()
        assertTrue(appConfig.contains("val doublePageHorizontal: String?"))
        assertTrue(appConfig.contains("PreferKey.doublePageHorizontal"))
        assertTrue(appConfig.contains("val noAnimScrollPage: Boolean"))
        assertTrue(appConfig.contains("defaultPreferences().getBoolean(PreferKey.noAnimScrollPage, false)"))
        assertTrue(source.contains("noAnimScrollPage: Boolean = false"))
        assertTrue(source.contains("if (noAnimScrollPage) {"))
        assertTrue(source.contains("val useViewportStep = isImageBook || visibleLines.isEmpty() ||"))
        assertTrue(source.contains("!isTextImageStyle && visibleLines.any { it.second.isImage }"))
        assertTrue(source.contains("currentChapterPositionUtf16"))
        assertTrue(source.contains("val currentViewportOffsetPx: Int"))
        assertTrue(source.contains("firstVisibleScrollLine()"))
        assertTrue(source.contains("LegadoPageScrollGeometry.viewportOffsetForLine("))
        assertTrue(source.contains("LegadoPageScrollGeometry.intersectsViewport("))
        assertFalse(source.contains("it.isVisible(0f, viewportHeight, relativeOffset)"))
        val resize = source.substringAfter("override fun onSizeChanged(").substringBefore("override fun computeScroll()")
        assertTrue(resize.contains("preserveOffsetForViewportResize("))
        assertTrue(resize.contains("updatePageIndexFromScroll(notifyHost = false)"))
        assertFalse(resize.contains("pageOffset(pageIndex.coerceIn"))



        assertTrue(source.contains("scrollByPageDirection"))
        assertTrue(source.contains("fun showLayoutPosition("))
        assertTrue(source.contains("scrollToLayoutPosition(activeLayoutPosition!!"))

    }

    @Test
    fun plainTextImageAltTextFlowsIntoTalkBackVirtualNodeLabels() {
        val planner = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterContentPlan.kt").readText()
        val body = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterBodyLayoutProducer.kt").readText()
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(planner.contains("collectImageAltTexts(match.value)"))
        assertTrue(body.contains("altText = image.reference.altText"))
        assertTrue(body.contains("altText = image.altText"))
        assertTrue(reader.contains("column.altText?.takeIf(String::isNotEmpty) ?: \"图片\""))
        assertTrue(reader.contains("column.altText == \"\" && !(this@LegadoPageReaderView.isEnabled && targetClickable)"))
        assertTrue(reader.contains("targetAvailable && !decorativeImageWithoutAction"))
    }

    @Test
    fun htmlImageAltMetadataPreservesRepeatedSourceOccurrences() {
        val parser = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlSpannedParser.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        assertTrue(parser.contains("Map<String, List<String?>>"))
        assertTrue(parser.contains("descriptions.getOrPut(source) { ArrayList() }.add(alt)"))
        assertTrue(producer.contains("imageAltOccurrences[source] = occurrence + 1"))
        assertTrue(producer.contains("val altText = nextImageAltText(source)"))
    }

    @Test
    fun pageAccessibilityDescriptionUsesImageAltTextProjection() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val projection = File("src/main/java/app/badcat/client/runtime/LegadoPageAccessibilityLineText.kt").readText()
        assertTrue(source.contains("LegadoPageAccessibilityLineText.build(line)"))
        assertTrue(projection.contains("images.asReversed().forEach"))
        assertTrue(projection.contains("'祢'"))
        assertTrue(projection.contains("\"\" -> \"\" // Explicitly decorative HTML image."))
        assertTrue(projection.contains("images.filterNot { it.altText == \"\" }"))
    }

    @Test
    fun continuousScrollRestorationWaitsForTheFirstMeasuredViewport() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(source.contains("private sealed class PendingScrollTarget"))
        assertTrue(source.contains("data class Page(val index: Int)"))
        assertTrue(source.contains("data class LayoutPosition("))
        assertTrue(source.contains("pendingScrollTarget = PendingScrollTarget.LayoutPosition("))
        assertTrue(source.contains("pendingScrollTarget = PendingScrollTarget.Page(index)"))
        val resize = source.substringAfter("override fun onSizeChanged(").substringBefore("override fun computeScroll()")
        assertTrue(resize.contains("applyPendingScrollTarget(pageHeight, heights)"))
        assertTrue(resize.contains("if (!restoredPendingTarget)"))
        assertTrue(resize.contains("if (restoredPendingTarget)"))
        assertTrue(resize.contains("onPageChanged?.invoke(pageIndex, chapterPosition)"))
        val restore = source.substringAfter("private fun applyPendingScrollTarget(").substringBefore("private fun animatePageTurn(")
        assertTrue(restore.contains("LegadoPageScrollGeometry.clampOffset("))
        assertTrue(restore.contains("layoutPositionUtf16"))
        assertTrue(source.contains("pendingScrollTarget = null"))
        val pageRestore = source.substringAfter("private fun setPage(").substringBefore("fun setReadAloudPosition(")
        assertTrue(pageRestore.contains("LegadoPageScrollGeometry.pageIndexForOffset("))
        assertTrue(pageRestore.contains("PendingScrollTarget.Page(index)"))
    }

    @Test
    fun continuousScrollRestoreRejectsUnresolvableAnchorsBeforeQueueing() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val restore = source.substringAfter("private fun scrollToLayoutPosition(").substringBefore("private fun applyPendingScrollTarget(")
        val targetLookup = restore.indexOf("val target = targetOffset ?: return false")
        val viewportGuard = restore.indexOf("if (viewportHeight <= 0f)")
        assertTrue(targetLookup >= 0)
        assertTrue(viewportGuard > targetLookup)
        assertTrue(restore.contains("if (heights.isEmpty()) return false"))
    }

    @Test
    fun newerUnresolvableScrollAnchorCancelsAnOlderDeferredRestore() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val restore = source.substringAfter("private fun scrollToLayoutPosition(")
            .substringBefore("private fun applyPendingScrollTarget(")
        val clearPending = restore.indexOf("pendingScrollTarget = null")
        val chapterGuard = restore.indexOf("val value = chapter ?: return false")
        val emptyPagesGuard = restore.indexOf("if (heights.isEmpty()) return false")
        val unresolvedAnchorGuard = restore.indexOf("val target = targetOffset ?: return false")
        assertTrue(clearPending >= 0)
        assertTrue(chapterGuard > clearPending)
        assertTrue(emptyPagesGuard > clearPending)
        assertTrue(unresolvedAnchorGuard > clearPending)
        assertTrue(restore.contains("pendingScrollTarget = PendingScrollTarget.LayoutPosition("))
    }

    @Test
    fun compatibleUserCssFlowsThroughTheLiveRequestFencedNativeHtmlPipeline() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val input = File("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInput.kt").readText()
        val resolver = File("src/main/java/app/badcat/client/runtime/LegadoPageLayoutInputResolver.kt").readText()
        val coordinator = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val body = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterBodyLayoutProducer.kt").readText()
        val html = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        val parser = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlSpannedParser.kt").readText()
        assertTrue(activity.contains("val nativeReaderCss = ReaderCssDocument.nativeCss(this) ?: run {"))
        assertTrue(activity.contains("additionalCss = nativeReaderCss"))
        assertTrue(input.contains("val additionalCss: String = additionalCss"))
        assertTrue(resolver.contains("additionalCss = additionalCss"))
        assertTrue(coordinator.contains("additionalCss = input.additionalCss"))
        assertTrue(body.contains("additionalCss = additionalCss"))
        assertTrue(html.contains("additionalCss,"))
        assertTrue(parser.contains("cssParts += additionalCss"))
    }

    @Test
    fun unsupportedHighlightGeometryFallsBackBeforeNativeChapterMeasurement() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val guard = activity.indexOf("currentHighlightMarkup?.hasNativeCompatibleHighlights == false")
        val measurement = activity.indexOf("LegadoPageReaderLayoutCoordinator.layout(")
        assertTrue(guard >= 0)
        assertTrue(measurement > guard)
    }

    @Test
    fun htmlPillParagraphEdgesAreFedIntoTheRequestFencedSecondMeasurement() {
        val coordinator = File(
            "src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt"
        ).readText()
        val bodyProducer = File(
            "src/main/java/app/badcat/client/runtime/LegadoPageChapterBodyLayoutProducer.kt"
        ).readText()
        val htmlProducer = File(
            "src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt"
        ).readText()
        assertTrue(coordinator.contains("val htmlParagraphEdges = initialSpacing"))
        assertTrue(coordinator.contains("produceBody(bodyLayoutRanges, htmlParagraphEdges)"))
        assertTrue(coordinator.contains("secondSpacing.paragraphEdges != initialSpacing?.paragraphEdges"))
        assertTrue(bodyProducer.contains("paragraphEdges = paragraphEdges"))
        assertTrue(bodyProducer.contains("highlightRanges = highlightRanges"))
        assertTrue(htmlProducer.contains("LeadingMarginSpan.Standard(inset)"))
        assertTrue(htmlProducer.contains("HtmlHighlightPaddingSpan"))
        assertTrue(htmlProducer.contains("HtmlHighlightMetricsSpan"))
        assertTrue(htmlProducer.contains("val measuredClearance = paragraphEdges.asSequence"))
        val paragraphProducer = File(
            "src/main/java/app/badcat/client/runtime/LegadoPageParagraphLayoutProducer.kt"
        ).readText()
        assertTrue(coordinator.contains("plan.blocks.all { block ->"))
        assertTrue(paragraphProducer.contains("fontMetricsByUtf16"))
        assertTrue(paragraphProducer.contains("if (useZhLayout)"))
        assertFalse(coordinator.contains("zhBodyMetricsSupported"))
        assertFalse(coordinator.contains("titleZhMetricsSupported"))
        assertTrue(htmlProducer.contains("applyHighlightStyles(edgeSpanned, chapterStartUtf16, highlightRanges, paragraphEdges, paint)"))
        assertFalse(coordinator.contains("html-highlight-paragraph-edge-spacing-unsupported"))
        assertFalse(coordinator.contains("html-highlight-horizontal-padding-unsupported"))
    }

    @Test
    fun metricHighlightRangesPreserveStylesAcrossImagePlaceholderSegments() {
        val coordinator = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterBodyLayoutProducer.kt").readText()
        assertTrue(coordinator.contains("ImageColumn owns one UTF-16 placeholder"))
        assertTrue(coordinator.contains("bodyLayoutRanges = mappedHighlights.filter"))
        assertTrue(producer.contains("val segmentText = StringBuilder()"))
        assertTrue(producer.contains("fun flushTextSegment()"))
        assertTrue(producer.contains("appendTextSegment(value, layoutPosition + layoutCursor, segmentImages.toMap())"))
    }

    @Test
    fun compatibleCustomFontHighlightsUsePinnedStyledPaintForGlyphsAndDecorations() {
        val range = LegadoPageHighlightRange(
            0, 6, HighlightStyle(fontPath = "reader-fonts/custom.ttf", underline = HighlightStyle.Underline()),
        )
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(range)))
        val renderer = File("src/main/java/app/badcat/client/runtime/LegadoPageHighlightRenderer.kt").readText()
        assertTrue(renderer.contains("HighlightDraw.obtainTextPaint(paint, style, fallbackColor, runText)"))
        assertTrue(renderer.contains("nextStyle.resolvedFontPath != style.resolvedFontPath"))
        assertTrue(renderer.contains("nextStyle.resolvedFontSize != style.resolvedFontSize"))
    }

    @Test
    fun mapsPersistentHighlightRangesThroughMeasuredSourceOffsets() {
        val plan = LegadoPageChapterContentPlan.create(listOf("abc", "def"), adaptSpecialStyle = true)
        val sourceMap = LegadoPageChapterSourceLayoutMapper.create(plan)!!
        val style = HighlightStyle(fill = 0xFFFFCC00.toInt(), bold = true)
        val mapped = LegadoPageHighlightRangeMapper.map(
            listOf(LegadoPageHighlightSourceRange(4, 6, style)),
            titleLengthUtf16 = 2,
            titleLayoutLengthUtf16 = 3,
            chapterLengthUtf16 = plan.sourceLengthUtf16,
            sourceLayoutMap = sourceMap,
        )!!
        assertEquals(4, mapped.single().startUtf16)
        assertEquals(6, mapped.single().endUtf16)
        assertEquals(style, mapped.single().style)
    }

    @Test
    fun supportsMeasuredMetricStylesPillAndCompatibleOverlappingRanges() {
        val plan = LegadoPageChapterContentPlan.create(listOf("abc"), adaptSpecialStyle = true)
        val sourceMap = LegadoPageChapterSourceLayoutMapper.create(plan)!!
        assertNull(LegadoPageHighlightRangeMapper.map(
            listOf(LegadoPageHighlightSourceRange(4, 11, HighlightStyle(fill = 1))),
            titleLengthUtf16 = 2, titleLayoutLengthUtf16 = 3,
            chapterLengthUtf16 = plan.sourceLengthUtf16, sourceLayoutMap = sourceMap,
        ))
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(LegadoPageHighlightRange(0, 1, HighlightStyle(fontSize = 22f)))))
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(LegadoPageHighlightRange(0, 1, HighlightStyle(letterSpacing = 0.1f)))))
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(LegadoPageHighlightRange(0, 1, HighlightStyle(fontSize = 22f, fontPath = "reader-fonts/custom.ttf")))))
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(LegadoPageHighlightRange(0, 1, HighlightStyle(fill = 1, fillShape = HighlightStyle.FillShape.PILL)))))
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(LegadoPageHighlightRange(0, 1, HighlightStyle(horizontalPadding = 3f)))))
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(LegadoPageHighlightRange(0, 1, HighlightStyle(fontSize = 22f, fill = 1, fillShape = HighlightStyle.FillShape.PILL)))))
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(
            LegadoPageHighlightRange(0, 4, HighlightStyle(fontSize = 22f)),
            LegadoPageHighlightRange(2, 6, HighlightStyle(fontPath = "reader-fonts/custom.ttf")),
        )))
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(
            LegadoPageHighlightRange(0, 4, HighlightStyle(fontSize = 22f)),
            LegadoPageHighlightRange(2, 6, HighlightStyle(fill = 1, fillShape = HighlightStyle.FillShape.PILL)),
        )))
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(
            LegadoPageHighlightRange(0, 4, HighlightStyle(fontSize = 22f)),
            LegadoPageHighlightRange(6, 10, HighlightStyle(fill = 1, fillShape = HighlightStyle.FillShape.PILL)),
        )))
    }

    @Test
    fun simulationFallsBackWhileContinuousScrollUsesTheNativeCanvasReader() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(activity.contains("nativePageAnimationSupported"))
        assertTrue(activity.contains("pageAnimMode == io.legado.app.constant.PageAnim.scrollPageAnim"))
        assertTrue(activity.contains("pageAnimMode == io.legado.app.constant.PageAnim.simulationPageAnim"))
        assertTrue(activity.contains("nativePageAnimationSupported"))
        val fallback = activity.substringAfter("} else if (!nativePageAnimationSupported) {").substringBefore("readAloudSession.updateSnapshot")
        assertTrue(fallback.contains("nativePageReady = false"))
        assertTrue(fallback.contains("nativePageOffsetTable = null"))
        assertTrue(view.contains("PageAnim.coverPageAnim"))
        assertTrue(view.contains("PageAnim.slidePageAnim"))
        assertTrue(view.contains("PageAnim.simulationPageAnim"))
        assertTrue(view.contains("drawSimulationPageCurl"))
        assertTrue(view.contains("it.isLeftLine == leftSide"))
        assertTrue(view.contains("localX < (width / 2).toFloat()"))
        assertTrue(view.contains("simulationPageBitmap"))
        val simulation = File("src/main/java/app/badcat/client/runtime/LegadoPageSimulationGeometry.kt").readText()
        assertTrue(simulation.contains("fun foldX("))
        assertTrue(view.contains("PageAnim.noAnim"))
        assertTrue(view.contains("PageAnim.scrollPageAnim"))
        assertTrue(view.contains("drawVisibleScrollPages"))
        assertTrue(view.contains("scrollScroller.fling("))
        assertTrue(view.contains("override fun computeScroll()"))
        assertTrue(view.contains("MotionEvent.ACTION_POINTER_DOWN"))
        assertTrue(view.contains("event.findPointerIndex(activeScrollPointerId)"))
    }

    @Test
    fun continuousScrollPointerUpRestoresLegadoStartPointAndHandsOffActivePointer() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val pointerUp = view.substringAfter("MotionEvent.ACTION_POINTER_UP ->")
            .substringBefore("MotionEvent.ACTION_MOVE ->")
        assertTrue(pointerUp.contains(
            "LegadoPageScrollPointerHandoff.lastRemainingPointerIndex("
        ))
        assertTrue(pointerUp.contains("event.pointerCount, event.actionIndex"))
        assertTrue(pointerUp.contains("activeScrollPointerId = event.getPointerId(nextIndex)"))
        assertTrue(pointerUp.contains("downX = event.x"))
        assertTrue(pointerUp.contains("downY = event.y"))
        assertTrue(pointerUp.contains("scrollDownOffsetPx = scrollOffsetPx"))
        assertTrue(
            pointerUp.indexOf("downX = event.x") <
                pointerUp.indexOf("if (event.getPointerId(event.actionIndex) == activeScrollPointerId)")
        )
        assertFalse(pointerUp.contains("downX = event.getX(nextIndex)"))
        assertFalse(pointerUp.contains("downY = event.getY(nextIndex)"))
        assertFalse(pointerUp.contains("velocityTracker?.clear()"))
        assertFalse(pointerUp.contains("velocityTracker?.addMovement(event)"))
        assertFalse(pointerUp.contains("val nextIndex = if (event.actionIndex == 0) 1 else 0"))
    }

    @Test
    fun continuousScrollVelocityTrackerSamplesEveryMoveBeforeDragSlopLikeLegado() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val touch = view.substringAfter("override fun onTouchEvent(event: MotionEvent)")
        val down = touch.substringAfter("MotionEvent.ACTION_DOWN -> {")
            .substringBefore("MotionEvent.ACTION_POINTER_DOWN ->")
        assertTrue(down.contains("VelocityTracker.obtain().also { it.clear() }"))
        assertFalse(down.contains("addMovement(event)"))

        val pointerDown = touch.substringAfter("MotionEvent.ACTION_POINTER_DOWN -> {")
            .substringBefore("MotionEvent.ACTION_POINTER_UP ->")
        assertFalse(pointerDown.contains("addMovement(event)"))
        assertFalse(pointerDown.contains("velocityTracker?.clear()"))

        val pointerUp = touch.substringAfter("MotionEvent.ACTION_POINTER_UP ->")
            .substringBefore("MotionEvent.ACTION_MOVE ->")
        assertFalse(pointerUp.contains("addMovement(event)"))
        assertFalse(pointerUp.contains("velocityTracker?.clear()"))

        val move = touch.substringAfter("MotionEvent.ACTION_MOVE -> {")
            .substringBefore("MotionEvent.ACTION_UP ->")
        val scrollMove = move.substringAfter("if (pageAnimMode == PageAnim.scrollPageAnim) {")
            .substringBefore("if (pageAnimMode == PageAnim.coverPageAnim")
        val movementSample = scrollMove.indexOf("velocityTracker?.addMovement(event)")
        val velocityCalculation = scrollMove.indexOf("velocityTracker?.computeCurrentVelocity(1000)")
        val pointerLookup = scrollMove.indexOf("val pointerIndex = event.findPointerIndex(activeScrollPointerId)")
        val slopGate = scrollMove.indexOf("val startsScrollDragging = !scrollDragging")
        val dragging = scrollMove.substringAfter("if (scrollDragging) {")
        assertTrue(movementSample >= 0)
        assertTrue(velocityCalculation > movementSample)
        assertTrue(pointerLookup > velocityCalculation)
        assertTrue(slopGate > pointerLookup)
        assertFalse(dragging.contains("addMovement(event)"))
        assertFalse(dragging.contains("computeCurrentVelocity("))

        val up = touch.substringAfter("MotionEvent.ACTION_UP -> {")
            .substringBefore("MotionEvent.ACTION_CANCEL ->")
        assertFalse(up.contains("addMovement(event)"))
        assertFalse(up.contains("computeCurrentVelocity("))
        assertTrue(up.contains("velocityTracker?.yVelocity ?: 0f"))

        val cancel = touch.substringAfter("MotionEvent.ACTION_CANCEL -> {")
        assertFalse(cancel.contains("addMovement(event)"))
        assertFalse(cancel.contains("computeCurrentVelocity("))
        assertTrue(cancel.contains("velocityTracker?.yVelocity ?: 0f"))

        assertFalse(touch.contains("getYVelocity(activeScrollPointerId)"))
    }

    @Test
    fun continuousScrollCancelStartsThePinnedFlingEvenBeforeDragSlop() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val touch = source.substringAfter("override fun onTouchEvent(event: MotionEvent): Boolean {")
        val cancel = touch.substringAfter("MotionEvent.ACTION_CANCEL -> {")
            .substringBefore("\n            }\n        }")
        val bookmarkGuard = cancel.indexOf("!wasPullingBookmark")
        val startFling = cancel.indexOf("startScrollFling(velocityY)")
        val draggingReset = cancel.indexOf("scrollDragging = false")
        val pointerReset = cancel.indexOf("activeScrollPointerId = MotionEvent.INVALID_POINTER_ID")
        val trackerRelease = cancel.indexOf("velocityTracker?.recycle()")
        assertTrue(cancel.contains("val wasPullingBookmark = pullBookmarkState != LegadoPagePullBookmarkState.NONE"))
        assertTrue(bookmarkGuard >= 0)
        assertTrue(startFling > bookmarkGuard)
        assertTrue(draggingReset > startFling)
        assertTrue(pointerReset > draggingReset)
        assertTrue(trackerRelease > pointerReset)
        assertFalse(cancel.substringBefore("startScrollFling(velocityY)").contains("&& scrollDragging"))
        assertTrue(cancel.contains("velocityTracker?.yVelocity ?: 0f"))
    }

    @Test
    fun continuousScrollTouchDownUsesSharedGestureCancellationBeforeStartingANewGesture() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val touch = source.substringAfter("override fun onTouchEvent(event: MotionEvent): Boolean {")
        val down = touch.substringAfter("MotionEvent.ACTION_DOWN -> {")
            .substringBefore("MotionEvent.ACTION_POINTER_DOWN ->")
        val cancel = source.substringAfter("private fun cancelPageTurn() {")
            .substringBefore("\n    private fun contentWidthPx()")

        val cancelGesture = down.indexOf("cancelPageTurn()")
        val createVelocityTracker = down.indexOf("velocityTracker = VelocityTracker.obtain().also { it.clear() }")
        val abortFling = cancel.indexOf("scrollScroller.forceFinished(true)")
        val resetDragging = cancel.indexOf("scrollDragging = false")

        assertTrue(cancelGesture >= 0)
        assertTrue(createVelocityTracker > cancelGesture)
        assertTrue(abortFling >= 0)
        assertTrue(resetDragging > abortFling)
        assertFalse(down.contains("scrollScroller.forceFinished(true)"))
        assertFalse(down.contains("scrollDragging = false"))
    }

    @Test
    fun continuousScrollResetsOriginWithoutApplyingTheFirstSlopCrossingDelta() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val touch = source.substringAfter("override fun onTouchEvent(event: MotionEvent): Boolean {")
            .substringBefore("override fun performClick()")
        val move = touch.substringAfter("MotionEvent.ACTION_MOVE -> {")
            .substringBefore("MotionEvent.ACTION_UP ->")
        val scroll = move.substringAfter("if (pageAnimMode == PageAnim.scrollPageAnim) {")
            .substringBefore("if (pageAnimMode == PageAnim.coverPageAnim")
        assertTrue(source.contains("private val pageTouchSlop: Int"))
        assertTrue(source.contains("AppConfig.pageTouchSlop.takeIf { it > 0 }"))
        assertTrue(scroll.contains(
            "LegadoPageTouchSlop.hasCrossedSlop(dx, dy, pageTouchSlop)"
        ))
        assertFalse(scroll.contains("abs(dy) > abs(dx) * 1.15f"))
        assertFalse(scroll.contains("resources.displayMetrics.density * 8f"))
        val startReset = scroll.indexOf("if (startsScrollDragging)")
        val offsetUpdate = scroll.indexOf("scrollOffsetPx = LegadoPageScrollGeometry.clampOffset(")
        assertTrue(startReset >= 0)
        assertTrue(offsetUpdate > startReset)
        val resetBlock = scroll.substring(startReset, offsetUpdate)
        assertTrue(resetBlock.contains("downX = event.x"))
        assertTrue(resetBlock.contains("downY = event.y"))
        assertTrue(resetBlock.contains("scrollDownOffsetPx = scrollOffsetPx"))
        assertTrue(scroll.substring(startReset).contains("} else {"))
    }

    @Test
    fun readerViewOwnsOnlyOneDetachCleanupOverride() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertEquals(1, Regex("""override fun onDetachedFromWindow\s*\(""").findAll(view).count())
        val detach = view.substringAfter("override fun onDetachedFromWindow()")
            .substringBefore("private fun dispatchPageChanged()")
        assertTrue(detach.contains("clearImageRequests()"))
        assertTrue(detach.contains("invalidateSimulationBitmaps()"))
        assertTrue(detach.contains("reviewIconBitmapCache.clearBitmaps()"))
    }


    @Test
    fun hangingPunctuationSettingFlowsFromActivityIntoMeasuredBodyColumns() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val coordinator = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        val body = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterBodyLayoutProducer.kt").readText()
        val paragraph = File("src/main/java/app/badcat/client/runtime/LegadoPageParagraphLayoutProducer.kt").readText()
        assertTrue(activity.contains("hangingPunctuation = ReadBookConfig.hangingPunctuation"))
        assertTrue(activity.contains("paragraphIndentText = indent"))
        assertTrue(coordinator.contains("hangingPunctuationEnabled = request.hangingPunctuation"))
        assertTrue(coordinator.contains("paragraphIndentText = request.paragraphIndentText"))
        assertTrue(body.contains("hangingPunctuationEnabled = hangingPunctuationEnabled"))
        assertTrue(body.contains("paragraphIndentText = paragraphIndentText"))
        assertTrue(paragraph.contains("LegadoPageHangingPunctuationRule.shouldHang(text, paragraphIndentText)"))
        assertTrue(paragraph.contains("HangingLineWidth.rightIndents(lineWidthPx, layoutWidth)"))
        assertTrue(paragraph.contains("hangingWidth = effectiveHangingWidthPx"))
    }


    @Test
    fun accessibilityPageNavigationDetachesReadAloudFollowBeforeSynchronousPageChangeCallbacks() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val actions = source.substringAfter("override fun performAccessibilityAction(action: Int")
            .substringBefore("private fun canNavigateAccessibility(")
        val navigation = source.substringAfter("private fun performAccessibilityPageNavigation(")
            .substringBefore("private fun canNavigateAccessibility(")
        val readiness = source.substringAfter("private fun canNavigateAccessibility(")
            .substringBefore("private fun accessibilityVisiblePageRange(")
        assertTrue(actions.contains("performAccessibilityPageNavigation(forward = true)"))
        assertTrue(actions.contains("performAccessibilityPageNavigation(forward = false)"))
        val readinessCheck = navigation.indexOf("if (!canNavigateAccessibility(forward)) return false")
        val detach = navigation.indexOf("onUserPageNavigation?.invoke()")
        val pageChange = navigation.indexOf("return if (forward) nextPage() else previousPage()")
        assertTrue(readinessCheck >= 0)
        assertTrue(detach > readinessCheck)
        assertTrue(pageChange > detach)
        assertTrue(readiness.contains("val value = chapter ?: return false"))
        assertTrue(readiness.contains("pages.isEmpty() || value.pageSize == 0"))
        assertTrue(readiness.contains("pageTurnAnimator != null || !scrollScroller.isFinished || pageDragging || scrollDragging"))
        assertTrue(readiness.contains("scrollPageTargetOffset(next = forward) != null"))
        assertFalse(actions.contains("nextPage() ||"))
        assertFalse(actions.contains("previousPage() ||"))
    }

    @Test
    fun talkBackDoesNotReportAnIgnoredImageActionAsClicked() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val provider = source.substringAfter("override fun performAction(")
            .substringBefore("override fun findFocus(")
        val dispatcher = source.substringAfter("private fun dispatchAccessibilityTargetClick(target: ReaderAccessibilityTarget): Boolean {")
            .substringBefore("private fun dispatchImageClick(")
        assertTrue(provider.contains("!this@LegadoPageReaderView.isEnabled ||"))
        assertTrue(provider.contains("!target.isClickable ||"))
        assertTrue(provider.contains("!dispatchAccessibilityTargetClick(target)"))
        assertTrue(dispatcher.contains("is LegadoPageImageColumn -> dispatchImageClick(column)"))
        assertTrue(source.contains("private fun dispatchAccessibilityTargetClick(target: ReaderAccessibilityTarget): Boolean {"))
        assertTrue(dispatcher.contains("else -> false"))
        assertTrue(provider.indexOf("!dispatchAccessibilityTargetClick(target)") <
            provider.indexOf("AccessibilityEvent.TYPE_VIEW_CLICKED"))
    }

    @Test
    fun disabledImageClickModeKeepsReadableAltNodeWithoutAdvertisingClick() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val targets = source.substringAfter("private fun accessibilityTargets()")
            .substringBefore("private fun dispatchAccessibilityTargetClick(")
        val provider = source.substringAfter("private val readerAccessibilityNodeProvider")
            .substringBefore("override fun getAccessibilityNodeProvider()")
        assertTrue(targets.contains("is LegadoPageImageColumn -> true"))
        assertTrue(targets.contains("imageClickPolicy.decideAccessibility("))
        assertTrue(targets.contains("LegadoPageImageClickPolicy.Decision.PREVIEW -> onImagePreview != null"))
        assertTrue(targets.contains("LegadoPageImageClickPolicy.Decision.DISPATCH -> onImageClick != null"))
        assertTrue(targets.contains("isClickable = targetClickable"))
        assertTrue(provider.contains("if (target.isClickable && this@LegadoPageReaderView.isEnabled)"))
        assertTrue(provider.contains("addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)"))
    }

    @Test
    fun talkBackImageClicksUseTheSameConfiguredImageClickPolicyAsTouch() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val accessibility = source.substringAfter("private fun dispatchAccessibilityTargetClick(")
            .substringBefore("private fun clearAccessibilityFocus(")
        val imageDispatch = source.substringAfter("private fun dispatchImageClick(column: LegadoPageImageColumn)")
            .substringBefore("private fun clearAccessibilityFocus(")
        val touch = source.substringAfter("val imageDecision = imageClickPolicy.decide(")
            .substringBefore("is LegadoPageHtmlColumn ->")
        assertTrue(accessibility.contains("is LegadoPageImageColumn -> dispatchImageClick(column)"))
        assertTrue(imageDispatch.contains("mode = AppConfig.clickImgWay"))
        assertTrue(imageDispatch.contains("imageClickPolicy.decideAccessibility("))
        assertTrue(imageDispatch.contains("consumeFirstTap = false"))
        assertTrue(touch.contains("mode = AppConfig.clickImgWay"))
        assertTrue(imageDispatch.contains("consumeFirstTap = true"))
        assertTrue(imageDispatch.contains("LegadoPageImageClickDispatch.dispatch("))
        assertTrue(touch.contains("is LegadoPageImageColumn -> dispatchImageClick(column, imageDecision)"))
    }

    @Test
    fun imageAccessibilityOnlyReportsCallbacksThatWereActuallyInvoked() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val dispatch = source.substringAfter("private fun dispatchImageClick(\n        column: LegadoPageImageColumn,")
            .substringBefore("private fun clearAccessibilityFocus(")
        assertTrue(dispatch.contains("onPreview = onImagePreview?.let"))
        assertTrue(dispatch.contains("onScript = onImageClick?.let"))
        assertTrue(dispatch.contains("consumeFirstTap = consumeFirstTap"))
        assertTrue(dispatch.contains("LegadoPageImageClickDispatch.dispatch("))
    }

    @Test
    fun canvasPublishesIndependentAccessibleNodesForInteractiveMeasuredColumns() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val columns = File("src/main/java/app/badcat/client/runtime/LegadoPageTextChapter.kt").readText()
        assertTrue(source.contains("override fun getAccessibilityNodeProvider()"))
        assertTrue(source.contains("AccessibilityNodeProvider()"))
        assertTrue(source.contains("info.addChild(this, it.id)"))
        assertTrue(source.contains("AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS"))
        assertTrue(source.contains("AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS"))
        assertTrue(source.contains("AccessibilityNodeInfo.ACTION_CLICK"))
        assertTrue(source.contains("column is LegadoPageHtmlColumn && linkUrl != null"))
        assertTrue(source.contains("is LegadoPageButtonColumn -> column.label.trim()"))
        assertTrue(source.contains("is LegadoPageImageColumn -> column.altText?.takeIf(String::isNotEmpty)"))
        assertTrue(source.contains("is LegadoPageReviewColumn -> \"评论"))
        assertTrue(source.contains("dispatchAccessibilityTargetClick"))
        assertTrue(source.contains("sendVirtualAccessibilityEvent"))
        assertTrue(source.contains("AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED"))
        assertTrue(source.contains("accessibilityFocusedTargetId"))
        assertTrue(columns.contains("data class LegadoPageHtmlColumn"))
        assertTrue(columns.contains("data class LegadoPageImageColumn"))
        assertTrue(columns.contains("data class LegadoPageButtonColumn"))
        assertTrue(source.contains("LegadoPageScrollGeometry.visiblePages("))
        assertTrue(source.contains("paddingLeft + columns.minOf { it.startPx }"))
        assertTrue(source.contains("line.lineTopPx"))
    }

    @Test
    fun canvasGroupsAdjacentGlyphColumnsIntoOneAccessibleLinkTarget() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(source.contains("var columnIndex = 0"))
        assertTrue(source.contains("while (columnIndex < line.columns.size)"))
        assertTrue(source.contains("next.linkUrl != linkUrl"))
        assertTrue(source.contains("next.chapterStart != expectedChapterStart"))
        assertTrue(source.contains("linkGroups.values.forEach"))
        assertTrue(source.contains("ordered.joinToString(\"\")"))
        assertTrue(source.contains("bounds.union(it.bounds)"))
        assertTrue(source.contains("columnIndex += grouped.size"))
    }

    @Test
    fun talkBackLinkNodesUseOriginalUrlSpanIdentityAcrossVisibleLines() {
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val columns = File("src/main/java/app/badcat/client/runtime/LegadoPageTextChapter.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        assertTrue(columns.contains("linkSpanStartUtf16: Int? = null"))
        assertTrue(columns.contains("linkSpanEndUtf16: Int? = null"))
        assertTrue(producer.contains("val linkSpan = measuredSpanned.getSpans(index, next, URLSpan::class.java).firstOrNull()"))
        assertTrue(producer.contains("measuredSpanned.getSpanStart(it)"))
        assertTrue(producer.contains("measuredSpanned.getSpanEnd(it)"))
        assertTrue(producer.contains("linkSpanStartUtf16 = linkSpanStart?.let { chapterStartUtf16 + it }"))
        assertTrue(producer.contains("linkSpanEndUtf16 = linkSpanEnd?.let { chapterStartUtf16 + it }"))
        assertTrue(reader.contains("data class LinkKey("))
        assertTrue(reader.contains("val linkGroups = LinkedHashMap<LinkKey, MutableList<LinkPart>>()"))
        assertTrue(reader.contains("val key = LinkKey(linkUrl, spanStart, spanEnd, -1, -1)"))
        assertTrue(reader.contains("linkGroups.values.forEach"))
        assertTrue(reader.contains("android.widget.TextView::class.java.name"))
    }

    @Test
    fun talkBackVirtualChildrenUseSemanticChapterScopedIdsAndKeepChapterOrder() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val ids = File("src/main/java/app/badcat/client/runtime/LegadoPageAccessibilityVirtualId.kt").readText()
        assertTrue(source.contains("accessibilityVirtualIds.idFor("))
        assertTrue(source.contains("LegadoPageAccessibilityVirtualId.identityFor("))
        assertTrue(source.contains("LegadoPageAccessibilityVirtualId.Occurrence(pageIndex, lineIndex, columnIndex)"))
        assertTrue(ids.contains("data class Occurrence("))
        assertTrue(ids.contains("val occurrence: Occurrence? = null"))
        assertTrue(ids.contains("Identity(Kind.LINK, spanStart, spanEnd, listOf(column.linkUrl))"))
        assertTrue(ids.contains("Identity(Kind.BUTTON, start, end, listOf(column.action, column.label), occurrence)"))
        assertTrue(ids.contains("listOf(column.source, column.click, column.altText, column.reviewCount?.toString()),\n                    occurrence,"))
        assertTrue(ids.contains("listOf(column.reviewKey, column.reviewId.toString(), column.count.toString()),\n                    occurrence,"))
        assertTrue(source.contains("return result.sortedBy { LegadoPageAccessibilityOrder.Key(it.sortPositionUtf16, it.identity) }"))
        assertFalse(source.contains("return result.sortedBy { it.sortPositionUtf16 }"))
        assertTrue(ids.contains("data class Identity("))
        assertTrue(ids.contains("private val ids = LinkedHashMap<Identity, Int>()"))
        assertTrue(ids.contains("ids[identity]"))
        assertTrue(ids.contains("fun clear() {\n            ids.clear()"))
        assertTrue(ids.contains("private var nextId = 1"))
        assertTrue(ids.contains("Identity(Kind.LINK, spanStart, spanEnd, listOf(column.linkUrl))"))
        assertTrue(ids.contains("Identity(Kind.BUTTON, start, end, listOf(column.action, column.label), occurrence)"))
        assertTrue(ids.contains("column.source, column.click, column.altText"))
        assertTrue(ids.contains("column.reviewKey, column.reviewId.toString(), column.count.toString()"))
        assertFalse(source.contains("fromChapterPosition(sortPositionUtf16)"))
        assertFalse(source.contains("0x00ffffff"))
    }

    @Test
    fun talkBackFocusClearedEventRetainsRoleAfterTargetLeavesVisibleViewport() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val provider = source.substringAfter("private val readerAccessibilityNodeProvider")
            .substringBefore("override fun getAccessibilityNodeProvider()")
        val eventSender = source.substringAfter("private fun sendVirtualAccessibilityEvent")
            .substringBefore("init {")
        val viewportDispatch = source.substringAfter("private fun dispatchAccessibilityViewportChanged(")
            .substringBefore("\n    private fun ")
        val clearFocus = source.substringAfter("private fun clearAccessibilityFocus()")
            .substringBefore("\n    private fun sendVirtualAccessibilityEvent(")
        assertTrue(source.contains("private var accessibilityFocusedTargetColumn: LegadoPageMeasuredColumn? = null"))
        assertTrue(provider.contains("accessibilityFocusedTargetColumn = target.column"))
        assertTrue(source.contains("AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED"))
        assertTrue(eventSender.contains("focusedColumn ?: accessibilityTargets()"))
        assertTrue(eventSender.contains("when (column)"))
        assertTrue(viewportDispatch.contains("targets.none { it.id == accessibilityFocusedTargetId }"))
        assertTrue(viewportDispatch.contains("clearAccessibilityFocus()"))
        assertTrue(clearFocus.contains("val focusedColumn = accessibilityFocusedTargetColumn"))
        assertTrue(clearFocus.contains("sendVirtualAccessibilityEvent("))
        assertTrue(source.contains("accessibilityFocusedTargetColumn = null"))
    }


    @Test
    fun talkBackFocusIsClearedBeforeChapterReplacementAndViewDetachment() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val clearFocus = source.substringAfter("private fun clearAccessibilityFocus()")
            .substringBefore("private fun sendVirtualAccessibilityEvent")
        val submitChapter = source.substringAfter("fun submitChapter(")
            .substringBefore("fun clearChapter()")
        val clearChapter = source.substringAfter("fun clearChapter()")
            .substringBefore("fun showPage(")
        val detach = source.substringAfter("override fun onDetachedFromWindow()")
            .substringBefore("private fun dispatchPageChanged()")
        val pageDispatch = source.substringAfter("private fun dispatchPageChanged()")
            .substringBefore("private fun updateAccessibilityDescription()")
        assertTrue(clearFocus.contains("val focusedId = accessibilityFocusedTargetId"))
        assertTrue(clearFocus.contains("val focusedColumn = accessibilityFocusedTargetColumn"))
        assertTrue(clearFocus.contains("accessibilityFocusedTargetId = View.NO_ID"))
        assertTrue(clearFocus.contains("AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED"))
        assertTrue(clearFocus.contains("focusedColumn,"))
        assertTrue(submitChapter.indexOf("clearAccessibilityFocus()") < submitChapter.indexOf("chapter = value"))
        assertTrue(clearChapter.indexOf("clearAccessibilityFocus()") < clearChapter.indexOf("chapter = null"))
        assertTrue(detach.indexOf("clearAccessibilityFocus()") < detach.indexOf("super.onDetachedFromWindow()"))
        assertTrue(pageDispatch.contains("clearAccessibilityFocus()"))
    }

    @Test
    fun clearingChapterInvalidatesTheVirtualAccessibilityTree() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val clearChapter = source.substringAfter("fun clearChapter()")
            .substringBefore("fun showPage(")
        assertTrue(clearChapter.indexOf("chapter = null") < clearChapter.indexOf("updateAccessibilityDescription()"))
        assertTrue(clearChapter.indexOf("updateAccessibilityDescription()") <
            clearChapter.indexOf("sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)"))
    }

    @Test
    fun talkBackFocusStateIsClearedBeforeFocusClearedEventsAreDispatched() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val provider = source.substringAfter("private val readerAccessibilityNodeProvider")
            .substringBefore("override fun getAccessibilityNodeProvider()")
        val focusAction = provider.substringAfter("AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS ->")
            .substringBefore("AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS ->")
        val clearAction = provider.substringAfter("AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS ->")
            .substringBefore("else -> false")
        val clearFocus = source.substringAfter("private fun clearAccessibilityFocus()")
            .substringBefore("private fun sendVirtualAccessibilityEvent")
        assertTrue(focusAction.contains("clearAccessibilityFocus()"))
        assertTrue(focusAction.indexOf("clearAccessibilityFocus()") < focusAction.indexOf("accessibilityFocusedTargetId = target.id"))
        assertTrue(clearAction.contains("clearAccessibilityFocus()"))
        assertFalse(clearAction.contains("sendVirtualAccessibilityEvent("))
        assertTrue(clearFocus.indexOf("accessibilityFocusedTargetId = View.NO_ID") <
            clearFocus.indexOf("sendVirtualAccessibilityEvent("))
        assertTrue(clearFocus.indexOf("accessibilityFocusedTargetColumn = null") <
            clearFocus.indexOf("sendVirtualAccessibilityEvent("))
    }

    @Test
    fun talkBackVirtualIdRegistryIsResetOnlyWhenChapterIdentityChanges() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val submit = source.substringAfter("fun submitChapter(").substringBefore("fun clearChapter()")
        val clear = source.substringAfter("fun clearChapter()").substringBefore("fun showPage(")
        assertTrue(source.contains("private val accessibilityVirtualIds = LegadoPageAccessibilityVirtualId.Registry()"))
        assertTrue(submit.indexOf("accessibilityVirtualIds.clear()") < submit.indexOf("chapter = value"))
        assertTrue(clear.indexOf("accessibilityVirtualIds.clear()") < clear.indexOf("chapter = null"))
        assertTrue(source.contains("LegadoPageAccessibilityVirtualId.identityFor(\n                column,\n                sortPositionUtf16,\n                LegadoPageAccessibilityVirtualId.Occurrence"))
        assertTrue(source.contains("LegadoPageAccessibilityOrder.Key(it.sortPositionUtf16, it.identity)"))
    }

    @Test
    fun talkBackScrollEventsExposeCurrentViewportAndPageRange() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val event = source.substringAfter("override fun onInitializeAccessibilityEvent(")
            .substringBefore("override fun onInitializeAccessibilityNodeInfo(")
        assertTrue(event.contains("AccessibilityEvent.TYPE_VIEW_SCROLLED"))
        assertTrue(event.contains("event.itemCount = count"))
        assertTrue(event.contains("val visibleRange = accessibilityVisiblePageRange(currentIndex)"))
        assertTrue(event.contains("event.fromIndex = visibleRange.first"))
        assertTrue(event.contains("event.toIndex = visibleRange.last"))
        assertTrue(event.contains("LegadoPageScrollGeometry.maxOffset(scrollPageHeights(), viewportHeight)"))
        assertTrue(event.contains("scrollOffsetPx.coerceIn(0f, maximumOffset).roundToInt()"))
        assertTrue(event.contains("event.maxScrollY = maximumOffset.roundToInt()"))
        assertTrue(event.contains("event.scrollY = currentIndex"))
        assertTrue(event.contains("event.maxScrollY = (count - 1).coerceAtLeast(0)"))
        val node = source.substringAfter("override fun onInitializeAccessibilityNodeInfo(")
            .substringBefore("override fun performAccessibilityAction(")
        assertTrue(node.contains("info.isScrollable = isEnabled && ("))
        assertTrue(node.contains("info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain("))
        assertTrue(node.contains("rangeCurrent = if (viewportHeight > 0f)"))
        assertTrue(node.contains("rangeMax = maximumOffset.roundToInt().toFloat()"))
        val navigation = source.substringAfter("private fun canNavigateAccessibility(")
            .substringBefore("private fun accessibilityVisiblePageRange(")
        assertTrue(navigation.contains("return scrollPageTargetOffset(next = forward) != null"))
        val target = source.substringAfter("private fun scrollPageTargetOffset(")
            .substringBefore("private fun navigateToPage(")
        assertTrue(target.contains("LegadoPageScrollGeometry.visiblePages(scrollOffsetPx, viewportHeight, heights)"))
        assertTrue(target.contains("LegadoPageScrollGeometry.clampOffset(target, heights, viewportHeight)"))
        assertTrue(target.contains("fallbackIndex !in value.pages.indices"))
        assertFalse(target.contains("scrollPageHeights().sum()"))
    }

    @Test
    fun oneTallContinuousPageRemainsAccessibilityScrollable() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val navigation = source.substringAfter("private fun canNavigateAccessibility(")
            .substringBefore("private fun accessibilityVisiblePageRange(")
        assertTrue(navigation.contains("val pages = value.pages"))
        assertTrue(navigation.contains("if (pages.isEmpty() || value.pageSize == 0) return false"))
        assertTrue(navigation.contains("if (pageAnimMode != PageAnim.scrollPageAnim)"))
        assertTrue(navigation.contains("return if (forward) pageIndex < pages.lastIndex else pageIndex > 0"))
        assertTrue(navigation.contains("return scrollPageTargetOffset(next = forward) != null"))
        val target = source.substringAfter("private fun scrollPageTargetOffset(")
            .substringBefore("private fun navigateToPage(")
        assertTrue(target.contains("if (viewportHeight <= 0f || value.pageSize == 0) return null"))
        assertTrue(target.contains("val clamped = LegadoPageScrollGeometry.clampOffset(target, heights, viewportHeight)"))
        assertTrue(target.contains("fallbackIndex = if (next) pageIndex + 1 else pageIndex - 1"))
        assertTrue(source.contains("if (pageAnimMode == PageAnim.scrollPageAnim) scrollByPageDirection(next = true)"))
    }

    @Test
    fun accessibilityQueriesTreatAnUnmeasuredScrollViewportAsEmpty() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val targets = source.substringAfter("private fun accessibilityTargets()")
            .substringBefore("private fun dispatchAccessibilityTargetClick(")
        assertTrue(targets.contains("val viewportHeight = scrollPageHeightPx()"))
        assertTrue(targets.contains("if (viewportHeight <= 0f) return emptyList()"))
        val event = source.substringAfter("override fun onInitializeAccessibilityEvent(")
            .substringBefore("override fun onInitializeAccessibilityNodeInfo(")
        assertTrue(event.contains("if (viewportHeight > 0f)"))
        assertTrue(event.contains("} else 0f"))
        assertTrue(event.contains("} else 0"))
        val node = source.substringAfter("override fun onInitializeAccessibilityNodeInfo(")
            .substringBefore("override fun performAccessibilityAction(")
        assertTrue(node.contains("if (viewportHeight > 0f)"))
        assertTrue(node.contains("} else 0f"))
        val visibleRange = source.substringAfter("private fun accessibilityVisiblePageRange(")
            .substringBefore("override fun performClick(")
        assertTrue(visibleRange.contains("if (viewportHeight <= 0f) return currentIndex..currentIndex"))
    }

    @Test
    fun talkBackViewportChangesRefreshVirtualChildrenEvenWhenReadingAnchorIsUnchanged() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val dispatch = source.substringAfter("private fun dispatchPageChanged()")
            .substringBefore("private fun updateAccessibilityDescription()")
        val submit = source.substringAfter("fun submitChapter(").substringBefore("fun clearChapter()")
        val clear = source.substringAfter("fun clearChapter()").substringBefore("fun showPage(")
        assertTrue(dispatch.contains("val positionChanged ="))
        assertTrue(dispatch.contains("val targets = accessibilityTargets()"))
        assertTrue(dispatch.indexOf("val targets = accessibilityTargets()") <
            dispatch.indexOf("val targetSnapshot = targets.map {"))
        assertTrue(dispatch.contains("ReaderAccessibilityTargetSnapshot(it.id, it.label, it.isClickable, isEnabled)"))
        assertTrue(dispatch.contains("targets.none { it.id == accessibilityFocusedTargetId }"))
        assertTrue(dispatch.contains("lastAccessibilityTargetSnapshot"))
        assertTrue(dispatch.contains("lastDispatchedScrollOffsetPx"))
        assertTrue(dispatch.contains("abs(scrollOffsetPx - previousScrollOffset) > 0.5f"))
        assertTrue(dispatch.contains("AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED"))
        assertTrue(dispatch.contains("AccessibilityEvent.TYPE_VIEW_SCROLLED"))
        assertTrue(submit.contains("lastDispatchedScrollOffsetPx = null"))
        assertTrue(submit.contains("lastAccessibilityTargetSnapshot = null"))
        assertTrue(clear.contains("lastDispatchedScrollOffsetPx = null"))
        assertTrue(clear.contains("lastAccessibilityTargetSnapshot = null"))
        assertFalse(dispatch.contains("if (lastDispatchedPageIndex == pageIndex &&"))

        val resize = source.substringAfter("override fun onSizeChanged(")
            .substringBefore("override fun computeScroll()")
        val accessibilityRefresh = source.substringAfter("private fun dispatchAccessibilityViewportChanged(")
            .substringBefore("private fun updateAccessibilityDescription()")
        assertTrue(resize.contains("updatePageIndexFromScroll(notifyHost = false)"))
        assertTrue(resize.contains("dispatchAccessibilityViewportChanged(forceContentChanged = true, forceScrollEvent = true)"))
        assertTrue(accessibilityRefresh.contains("forceContentChanged || positionChanged || targetSetChanged"))
        assertTrue(accessibilityRefresh.contains("forceScrollEvent || scrollOffsetChanged"))
        assertFalse(resize.contains("dispatchPageChanged()"))
    }


    @Test
    fun stalePendingLayoutAnchorFallsBackToViewportResizePreservation() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val applyPending = source.substringAfter("private fun applyPendingScrollTarget(")
            .substringBefore("fun clearReadAloudPosition()")
        val layoutTarget = applyPending.substringAfter("is PendingScrollTarget.LayoutPosition ->")
        val resize = source.substringAfter("override fun onSizeChanged(")
            .substringBefore("override fun computeScroll()")
        assertTrue(layoutTarget.contains("scrollToLayoutPosition("))
        assertFalse(layoutTarget.contains("true"))
        assertTrue(resize.contains("val restoredPendingTarget = applyPendingScrollTarget(pageHeight, heights)"))
        assertTrue(resize.indexOf("if (!restoredPendingTarget)") > resize.indexOf("applyPendingScrollTarget(pageHeight, heights)"))
        assertTrue(resize.contains("preserveOffsetForViewportResize("))
    }

    @Test
    fun newerUnmappableReadAloudPositionCancelsAnOlderDeferredRestore() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val readAloud = source.substringAfter("fun setReadAloudPosition(")
            .substringBefore("private fun scrollToLayoutPosition(")
        val clearPending = readAloud.indexOf("pendingScrollTarget = null")
        val sourceMapLookup = readAloud.indexOf("sourceLayoutMap.sourceToLayout(")
        val sourceMapFailure = readAloud.indexOf(") ?: run {", sourceMapLookup)
        val clearHighlight = readAloud.indexOf("clearReadAloudPosition()", sourceMapFailure)
        val failureReturn = readAloud.indexOf("return", clearHighlight)
        val pageLookup = readAloud.indexOf("pageOffsetTable.pageIndexForPosition(boundedSourcePositionUtf16)")
        assertTrue(clearPending >= 0)
        assertTrue(sourceMapLookup > clearPending)
        assertTrue(sourceMapFailure > sourceMapLookup)
        assertTrue(clearHighlight > sourceMapFailure)
        assertTrue(failureReturn > clearHighlight)
        assertTrue(pageLookup > clearPending)
        assertTrue(readAloud.contains("if (targetPage >= 0)"))
    }


    @Test
    fun unmappableReadAloudPositionClearsThePreviousHighlight() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val readAloud = source.substringAfter("fun setReadAloudPosition(")
            .substringBefore("private fun scrollToLayoutPosition(")
        val unmappable = readAloud.substringAfter("sourceLayoutMap.sourceToLayout(")
            .substringBefore("val layoutPosition =")
        assertTrue(unmappable.contains("clearReadAloudPosition()"))
        assertTrue(unmappable.contains("return"))
        assertTrue(readAloud.indexOf("pendingScrollTarget = null") < readAloud.indexOf("sourceLayoutMap.sourceToLayout("))
    }

    @Test
    fun clearingReadAloudAlwaysCancelsPendingRestoreAndResetsHighlightState() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val clear = source.substringAfter("fun clearReadAloudPosition()")
            .substringBefore("fun nextPage()")
        assertTrue(clear.contains("pendingScrollTarget = null"))
        assertTrue(clear.contains("activeLayoutPosition = null"))
        assertTrue(clear.contains("activeReadAloudParagraphNumber = null"))
        assertFalse(clear.contains("if (activeLayoutPosition == null) return"))
        assertTrue(clear.indexOf("pendingScrollTarget = null") < clear.indexOf("activeLayoutPosition = null"))
    }


    @Test
    fun readAloudClampsOneSourcePositionForBothLayoutAndPageLookup() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val readAloud = source.substringAfter("fun setReadAloudPosition(")
            .substringBefore("private fun scrollToLayoutPosition(")
        assertTrue(readAloud.contains("val boundedSourcePositionUtf16 ="))
        assertTrue(readAloud.contains("sourcePositionUtf16.coerceIn(0, sourceLayoutMap.sourceLengthUtf16)"))
        assertTrue(readAloud.contains("sourceLayoutMap.sourceToLayout(\n            boundedSourcePositionUtf16,"))
        assertTrue(readAloud.contains("pageOffsetTable.pageIndexForPosition(boundedSourcePositionUtf16)"))
        assertFalse(readAloud.contains("pageOffsetTable.pageIndexForPosition(sourcePositionUtf16)"))
    }

    @Test
    fun resumedReaderRefreshesAccessibleClickSemanticsAfterSettingsChange() {
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val settings = File("src/main/java/app/badcat/client/ReaderSettingsActivity.kt").readText()
        val config = File("src/main/java/io/legado/app/help/config/AppConfig.kt").readText()
        val dispatch = reader.substringAfter("private fun dispatchAccessibilityViewportChanged(")
            .substringBefore("private fun updateAccessibilityDescription()")
        val resume = activity.substringAfter("class SourceChapterActivity")
            .substringAfter("override fun onResume()")
            .substringBefore("override fun onPause()")
        assertTrue(reader.contains("private data class ReaderAccessibilityTargetSnapshot("))
        assertTrue(reader.contains("val isClickable: Boolean,"))
        assertTrue(reader.contains("val isEnabled: Boolean,"))
        assertTrue(dispatch.contains("ReaderAccessibilityTargetSnapshot(it.id, it.label, it.isClickable, isEnabled)"))
        assertTrue(dispatch.contains("forceContentChanged || positionChanged || targetSetChanged"))
        assertTrue(reader.contains("fun refreshAccessibilityState()"))
        assertTrue(resume.contains("pageReaderView.refreshAccessibilityState()"))
        assertTrue(resume.indexOf("pageReaderView.refreshAccessibilityState()") > resume.indexOf("renderReaderDocument()"))
        assertTrue(settings.contains("putString(KEY_IMAGE_CLICK_MODE, values[which])"))
        assertTrue(config.contains("defaultPreferences().getString(PreferKey.clickImgWay, null)"))
    }

    @Test
    fun disabledReaderHostDoesNotExposeOrDispatchVirtualChildClickActions() {
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val node = reader.substringAfter("override fun createAccessibilityNodeInfo(virtualViewId: Int)")
            .substringBefore("override fun performAction(")
        val action = reader.substringAfter("override fun performAction(")
            .substringBefore("override fun findFocus(")
        assertTrue(node.contains("isClickable = target.isClickable && this@LegadoPageReaderView.isEnabled"))
        assertTrue(node.contains("if (target.isClickable && this@LegadoPageReaderView.isEnabled)"))
        val click = action.substringAfter("AccessibilityNodeInfo.ACTION_CLICK -> {")
            .substringBefore("AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS")
        assertTrue(click.contains("!this@LegadoPageReaderView.isEnabled"))
        assertTrue(click.indexOf("!this@LegadoPageReaderView.isEnabled") < click.indexOf("dispatchAccessibilityTargetClick(target)"))
    }

    @Test
    fun disabledReaderHostRejectsTouchAndRootAccessibilityNavigation() {
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val touch = reader.substringAfter("override fun onTouchEvent(event: MotionEvent)")
            .substringBefore("override fun onInitializeAccessibilityEvent(")
        val disabledBranch = touch.substringBefore("when (event.actionMasked)")
        assertTrue(disabledBranch.contains("if (!isEnabled)"))
        assertTrue(disabledBranch.contains("cancelDisabledTouchGesture()"))
        assertTrue(disabledBranch.indexOf("cancelDisabledTouchGesture()") < disabledBranch.indexOf("return false"))
        val cleanup = reader.substringAfter("private fun cancelDisabledTouchGesture()")
            .substringBefore("override fun onTouchEvent(event: MotionEvent)")
        assertTrue(cleanup.contains("removeCallbacks(selectionLongPressRunnable)"))
        assertTrue(cleanup.contains("resetPullBookmarkGesture(animate = false)"))
        assertTrue(cleanup.contains("cancelPageTurn()"))
        assertTrue(cleanup.contains("velocityTracker?.recycle()"))
        assertTrue(cleanup.contains("resumeAutoPageForTouch()"))
        val node = reader.substringAfter("override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo)")
            .substringBefore("override fun performAccessibilityAction(")
        val event = reader.substringAfter("override fun onInitializeAccessibilityEvent(event: AccessibilityEvent)")
            .substringBefore("override fun onInitializeAccessibilityNodeInfo(")
        assertTrue(event.contains("event.isScrollable = isEnabled &&"))
        assertTrue(node.contains("info.isScrollable = isEnabled &&"))
        assertTrue(node.contains("if (isEnabled && canNavigateAccessibility(forward = true))"))
        assertTrue(node.contains("if (isEnabled && canNavigateAccessibility(forward = false))"))
        val action = reader.substringAfter("override fun performAccessibilityAction(action: Int")
            .substringBefore("private fun")
        assertTrue(action.contains("if (!isEnabled &&"))
        assertTrue(action.indexOf("if (!isEnabled &&") < action.indexOf("performAccessibilityPageNavigation"))
    }

    @Test
    fun nativeImageClickUsesPinnedModePolicyAndSeparatesPreviewFromScriptAction() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val config = File("src/main/java/io/legado/app/help/config/AppConfig.kt").readText()
        assertTrue(source.contains("imageClickPolicy.decide("))
        assertTrue(source.contains("LegadoPageImageClickPolicy.Decision.PREVIEW"))
        assertTrue(source.contains("onImagePreview?.let { callback -> { callback(column) } }"))
        assertTrue(source.contains("onScript = onImageClick?.let { callback -> { callback(column) } }"))
        assertTrue(activity.contains("onImagePreview = { column ->"))
        assertTrue(activity.contains("val clickScript = column.click?.takeIf(String::isNotBlank)"))
        assertTrue(activity.contains("?: clickAnchor.imageClickScript"))
        assertTrue(activity.contains("executeImageClickScript(clickAnchor.copy(imageClickScript = clickScript))"))
        assertTrue(config.contains("defaultPreferences().getString(PreferKey.clickImgWay, null)"))
    }

    @Test
    fun autoPagePauseOwnersKeepNestedDialogsTouchAndLifecycleIndependent() {
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val detailActivity = activity.substringAfter("class SourceBookActivity")
            .substringBefore("class SourceChapterActivity")
        val readerActivity = activity.substringAfter("class SourceChapterActivity")
        assertFalse(detailActivity.contains("pageReaderView"))
        assertTrue(reader.contains("LegadoPageAutoPauseOwners()"))
        assertTrue(reader.contains("fun pauseAutoPageForLifecycle()"))
        assertTrue(reader.contains("fun pauseAutoPageForDialog(owner: Any)"))
        assertTrue(reader.contains("private fun pauseAutoPageForTouch()"))
        assertTrue(reader.contains("private fun resumeAutoPageForTouch()"))
        assertTrue(reader.contains("autoPagePaused = autoPagePauseOwners.isPaused"))
        assertTrue(reader.contains("if (!autoPagePaused) scheduleAutoPageResume()"))
        assertTrue(reader.contains("autoPagePauseOwners.clear()"))
        val cleanup = reader.substringAfter("private fun cancelDisabledTouchGesture()")
            .substringBefore("override fun onTouchEvent(event: MotionEvent)")
        assertTrue(cleanup.contains("resumeAutoPageForTouch()"))
        val lifecyclePause = readerActivity.substringAfter("override fun onPause()")
            .substringBefore("override fun onStop()")
        val lifecycleResume = readerActivity.substringAfter("override fun onResume()")
            .substringBefore("override fun onPause()")
        assertTrue(lifecyclePause.contains("pauseAutoPageForLifecycle()"))
        assertTrue(lifecycleResume.contains("resumeAutoPageForLifecycle()"))
        listOf(
            "showChapterCatalog(", "showChapterContentSearchDialog(", "showReaderTools(",
            "showAutoPageSpeedDialog(", "showReadAloudControls(",
        ).forEach { method ->
            val block = readerActivity.substringAfter("private fun $method")
                .substringBefore("\n    private fun ")
            assertTrue("$method acquire", block.contains("pauseAutoPageForDialog(dialog)"))
            assertTrue("$method release", block.contains("resumeAutoPageForDialog(dialog)"))
        }
        val catalog = readerActivity.substringAfter("private fun showChapterCatalog()")
            .substringBefore("private fun showSourceSwitchDialog()")
        assertTrue(catalog.indexOf("if (chapters.isEmpty())") < catalog.indexOf("pauseAutoPageForDialog(dialog)"))
    }

    @Test
    fun htmlCssOverlineIsDrawnAtTheMeasuredFontTop() {
        val view = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val column = File("src/main/java/app/badcat/client/runtime/LegadoPageTextChapter.kt").readText()
        val producer = File("src/main/java/app/badcat/client/runtime/LegadoPageHtmlLayoutProducer.kt").readText()
        assertTrue(column.contains("val isOverline: Boolean = false"))
        assertTrue(column.contains("val decorationStyle: String = \"solid\""))
        assertTrue(column.contains("val decorationThicknessPx: Float? = null"))
        assertTrue(producer.contains("isOverline = !isMathMlPhantom && measuredSpanned.getSpans"))
        assertTrue(view.contains("column.isUnderline || column.isStrikeThrough || column.isOverline"))
        assertTrue(view.contains("columnBaseline + metrics.ascent"))
    }
    @Test
    fun nativeReaderHitTestOpensOnlyPersistedSelectionHighlightsAndPreservesLinks() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(source.contains("var onHighlightClick: ((LegadoPageHighlightRange) -> Unit)? = null"))
        val hitTest = source.substringAfter("private fun hitTest(")
            .substringBefore("private fun dispatchConfiguredTapAction(")
        assertTrue(hitTest.contains("selectionHighlightAt(column)"))
        assertTrue(hitTest.contains("onHighlightClick?.let"))
        assertTrue(hitTest.contains("column.linkUrl.isNullOrBlank()"))
        val rangeMapper = File("src/main/java/app/badcat/client/runtime/LegadoPageHighlightRange.kt").readText()
        assertTrue(rangeMapper.contains("val isSelection: Boolean = false"))
        assertTrue(rangeMapper.contains("range.isSelection"))
        val markup = File("src/main/java/app/badcat/client/ReaderHighlightMarkup.kt").readText()
        assertTrue(markup.contains("selection.style.normalized()"))
        assertTrue(markup.contains("true,"))
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("onHighlightClick = { range ->"))
        assertTrue(activity.contains("LegadoPageTextSelection.fromRange(it, range.startUtf16, range.endUtf16)"))
        assertTrue(activity.contains("toggleSelectionHighlight(selection)"))
    }

    @Test
    fun longPressTextSelectionUsesPinnedWordParagraphAndEnablePreferences() {
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val begin = reader.substringAfter("private fun beginTextSelection(")
            .substringBefore("private fun extendTextSelection(")
        assertTrue(begin.indexOf("selectedTextSelection = null") < begin.indexOf("imageColumnAt"))
        assertTrue(begin.indexOf("imageColumnAt") < begin.indexOf("if (!AppConfig.textSelectAble) return"))
        assertTrue(begin.contains("activeSelectionHandle = null"))
        assertTrue(begin.contains("selectionAnchorStartUtf16 = null"))
        assertTrue(begin.contains("selectionAnchorEndUtf16 = null"))
        assertTrue(begin.contains("if (!AppConfig.textSelectAble) return"))
        assertTrue(begin.contains("LegadoPageLongPressSelection.resolve("))
        assertTrue(begin.contains("selectParagraph = AppConfig.longPressSelectParagraph"))

        val hit = reader.substringAfter("private fun textHitAt(")
            .substringBefore("private fun textColumnAt(")
        assertTrue(hit.contains("page.lines.indices.reversed()"))
        assertTrue(hit.contains("ReaderTextHit(page, lineIndex, column as LegadoPageTypedColumn)"))

        val config = File("src/main/java/io/legado/app/help/config/AppConfig.kt").readText()
        assertTrue(config.contains("val textSelectAble: Boolean"))
        assertTrue(config.contains("getBoolean(PreferKey.textSelectAble, true)"))
        assertTrue(config.contains("val longPressSelectParagraph: Boolean"))
        assertTrue(config.contains("getBoolean(PreferKey.longPressSelectParagraph, false)"))
    }

    @Test
    fun savedHighlightActionsFollowPinnedClickLongPressDoubleTapAndOffPreferences() {
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val begin = reader.substringAfter("private fun beginTextSelection(")
            .substringBefore("private fun extendTextSelection(")
        assertTrue(begin.contains("highlightTapPolicy.cancel()"))
        assertTrue(begin.contains("selectionHighlightAt(hit.column)"))
        assertTrue(begin.contains("LegadoPageHighlightTapPolicy.shouldOpenOnLongPress("))
        assertTrue(begin.contains("AppConfig.highlightActionTrigger ?: \"click\""))

        val hit = reader.substringAfter("private fun hitTest(")
            .substringBefore("private fun dispatchConfiguredTapAction(")
        assertTrue(hit.contains("highlightTapPolicy.onTap("))
        assertTrue(hit.contains("page.index, it.startUtf16, it.endUtf16"))
        assertTrue(hit.contains("LegadoPageHighlightTapPolicy.Decision.CONSUMED"))
        assertTrue(hit.contains("LegadoPageHighlightTapPolicy.Decision.OPEN"))

        val pageChange = reader.substringAfter("private fun setPage(")
            .substringBefore("fun setReadAloudPosition(")
        assertTrue(pageChange.contains("if (index != pageIndex) highlightTapPolicy.cancel()"))
        val touch = reader.substringAfter("override fun onTouchEvent(event: MotionEvent): Boolean {")
            .substringBefore("override fun performClick()")
        assertTrue(touch.contains("highlightTapPolicy.cancel()"))
        assertTrue(touch.contains("pullBookmarkState != LegadoPagePullBookmarkState.NONE"))

        val config = File("src/main/java/io/legado/app/help/config/AppConfig.kt").readText()
        assertTrue(config.contains("val highlightActionTrigger: String?"))
        assertTrue(config.contains("getString(PreferKey.highlightActionTrigger, \"click\")"))
    }

    @Test
    fun nativeRuleHighlightRetainsRuleIdentityThroughMarkupMappingAndReaderDispatch() {
        val markup = File("src/main/java/app/badcat/client/ReaderHighlightMarkup.kt").readText()
        assertTrue(markup.contains("ruleId = it.ruleId"))
        assertTrue(markup.contains("it.isSelection, it.ruleId"))

        val ranges = File("src/main/java/app/badcat/client/runtime/LegadoPageHighlightRange.kt").readText()
        assertTrue(ranges.contains("val ruleId: Long? = null"))
        assertTrue(ranges.contains("range.style, range.isSelection, range.ruleId"))

        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(reader.contains("var onHighlightRuleClick: ((Long) -> Unit)? = null"))
        assertTrue(reader.contains("private fun ruleHighlightAt("))
        assertTrue(reader.contains("onHighlightRuleClick?.let"))
        assertTrue(reader.contains("ruleId = it.ruleId"))

        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("onHighlightRuleClick = { ruleId ->"))
        assertTrue(activity.contains("appDb.highlightRuleDao.update(updated)"))
        assertTrue(activity.contains("appDb.highlightRuleDao.delete(rule)"))
        assertTrue(activity.contains("private fun showNativeHighlightRuleActions(ruleId: Long)"))
    }

    @Test
    fun horizontalPageDragCanReverseDirectionBeforeRelease() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val reverse = source.substringAfter("private fun switchPageDragDirection(")
            .substringBefore("private fun animatePageTurn(")
        assertTrue(reverse.contains("val target = pageIndex + direction"))
        assertTrue(reverse.contains("if (target !in pages.indices) return false"))
        assertTrue(reverse.contains("pageTurnDirection = direction"))
        assertTrue(reverse.contains("pageTurnTargetIndex = target"))
        assertTrue(reverse.contains("downX = touchX"))
        assertTrue(reverse.contains("downY = touchY"))
        assertTrue(reverse.contains("pageTurnOffsetPx = 0f"))
        assertTrue(reverse.contains("requestPageImages(target)"))
        assertTrue(reverse.contains("simulationCorner = if (direction > 0)"))

        val touch = source.substringAfter("override fun onTouchEvent(event: MotionEvent): Boolean {")
            .substringBefore("override fun performClick()")
        assertTrue(touch.contains("pageTurnDirection > 0 && dx > 0f -> -1"))
        assertTrue(touch.contains("pageTurnDirection < 0 && dx < 0f -> 1"))
        assertTrue(touch.contains("switchPageDragDirection(reverseDirection, focusX, focusY)"))
    }

    @Test
    fun horizontalPageDragUsesPinnedEuclideanSlopAndResetsItsOrigin() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val touch = source.substringAfter("override fun onTouchEvent(event: MotionEvent): Boolean {")
            .substringBefore("override fun performClick()")
        val horizontal = touch.substringAfter("if (pageAnimMode == PageAnim.coverPageAnim ||")
            .substringBefore("            MotionEvent.ACTION_UP ->")
        assertTrue(source.contains("AppConfig.pageTouchSlop.takeIf { it > 0 }"))
        assertTrue(horizontal.contains("LegadoPageTouchSlop.hasCrossedSlop("))
        assertTrue(horizontal.contains("dx, dy, pageTouchSlop"))
        assertTrue(horizontal.contains("val direction = LegadoPageHorizontalDragGesture.direction(dx)"))
        assertTrue(horizontal.contains("downX = focusX"))
        assertTrue(horizontal.contains("downY = focusY"))
        assertFalse(horizontal.contains("abs(dx) > abs(dy) * 1.2f"))
        assertFalse(horizontal.contains("resources.displayMetrics.density *"))
    }

    @Test
    fun horizontalPageDragUsesPinnedMultiPointerFocalPoint() {
        val source = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val focus = source.substringAfter("private fun horizontalPageFocus(")
            .substringBefore("private fun switchPageDragDirection(")
        assertTrue(focus.contains("event.actionMasked == MotionEvent.ACTION_POINTER_UP"))
        assertTrue(focus.contains("val skipIndex = if (pointerUp) event.actionIndex else -1"))
        assertTrue(focus.contains("for (index in 0 until event.pointerCount)"))
        assertTrue(focus.contains("if (index == skipIndex) continue"))
        assertTrue(focus.contains("sumX += event.getX(index)"))
        assertTrue(focus.contains("sumY += event.getY(index)"))
        assertTrue(focus.contains("(sumX / count) to (sumY / count)"))

        val touch = source.substringAfter("override fun onTouchEvent(event: MotionEvent): Boolean {")
            .substringBefore("override fun performClick()")
        val horizontal = touch.substringAfter("if (pageAnimMode == PageAnim.coverPageAnim ||")
            .substringBefore("return true\n            }\n            MotionEvent.ACTION_UP")
        assertTrue(horizontal.contains("val (focusX, focusY) = horizontalPageFocus(event)"))
        assertTrue(horizontal.contains("var dx = focusX - downX"))
        assertTrue(horizontal.contains("val dy = focusY - downY"))
        assertTrue(horizontal.contains("switchPageDragDirection(reverseDirection, focusX, focusY)"))
        assertTrue(horizontal.contains("simulationTouchX = focusX.coerceIn"))
        assertTrue(horizontal.contains("var touchY = focusY"))
    }

}
