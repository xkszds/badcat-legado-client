package app.badcat.client.runtime

import app.badcat.engine.EngineErrorCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoBookContentProcessorContractTest {
    @Test
    fun nativeContentFailuresKeepTheirTypedEngineCategories() {
        val networkCause = java.io.IOException("socket closed")
        val typedNetwork = RhinoHostFailure(EngineErrorCode.NETWORK, "transport failed", networkCause)
        val wrapped = app.badcat.engine.AnalyzeUrlInitializationException("URL init failed", typedNetwork)

        val network = mapLegadoContentFailure(wrapped, "native read failed")
        assertEquals(EngineErrorCode.NETWORK, network.code)
        assertSame(wrapped, network.cause)

        assertEquals(
            EngineErrorCode.NOT_FOUND,
            mapLegadoContentFailure(
                io.legado.app.exception.ContentEmptyException("empty chapter"),
                "native read failed",
            ).code,
        )
        assertEquals(
            EngineErrorCode.RULE_TIMEOUT,
            mapLegadoContentFailure(
                app.badcat.engine.LegadoRegexTimeoutException(9L, 100L),
                "native read failed",
            ).code,
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            mapLegadoContentFailure(UnsupportedOperationException("unsupported"), "native read failed").code,
        )
        assertEquals(
            EngineErrorCode.PARSE,
            mapLegadoContentFailure(IllegalStateException("malformed source response"), "native read failed").code,
        )
    }

    @Test
    fun wrappedTimeoutMapsToRuleTimeoutWithoutSwallowingParentCancellation() = kotlinx.coroutines.runBlocking {
        val timeout = try {
            kotlinx.coroutines.withTimeout(1) { kotlinx.coroutines.delay(20) }
            null
        } catch (error: kotlinx.coroutines.TimeoutCancellationException) {
            error
        } ?: throw AssertionError("Expected timeout")
        assertEquals(
            EngineErrorCode.RULE_TIMEOUT,
            mapLegadoContentFailure(IllegalStateException("wrapped timeout", timeout), "native read failed").code,
        )
    }

    @Test
    fun wrappedCoroutineCancellationRemainsCancellationControlFlow() {
        val cancellation = java.util.concurrent.CancellationException("parent cancelled")
        try {
            mapLegadoContentFailure(IllegalStateException("wrapped", cancellation), "native read failed")
            throw AssertionError("Cancellation must be rethrown, not mapped")
        } catch (actual: java.util.concurrent.CancellationException) {
            assertSame(cancellation, actual)
        }
    }

    @Test
    fun timedOutContentReplacementDisablesRuleWithoutWritingErrorIntoChapterText() {
        val processor = projectFile("src/main/java/io/legado/app/help/book/ContentProcessor.kt").readText()
        val timeoutBranch = processor.indexOf("catch (error: LegadoRegexTimeoutException)")
        val cancellationBranch = processor.indexOf("catch (error: CancellationException)", timeoutBranch)
        assertTrue(timeoutBranch >= 0)
        assertTrue(cancellationBranch > timeoutBranch)
        val branch = processor.substring(timeoutBranch, cancellationBranch)

        assertTrue(branch.contains("preserveContentAfterReplaceRuleTimeout(mContent)"))
        assertTrue(branch.contains("appDb.replaceRuleDao.enable(item.id, false)"))
        assertTrue(branch.contains("已禁用并保留原正文"))
        assertFalse(branch.contains("mContent = item.name"))
        assertFalse(branch.contains("stackTraceToString()"))
    }

    @Test
    fun contentProcessorPropagatesReplacementCancellationInsteadOfSwallowingIt() {
        val processor = projectFile("src/main/java/io/legado/app/help/book/ContentProcessor.kt").readText()
        val timeoutBranch = processor.indexOf("catch (error: LegadoRegexTimeoutException)")
        val cancellationBranch = processor.indexOf("catch (error: CancellationException)", timeoutBranch)
        val nextBranch = processor.indexOf("catch (error: Exception)", cancellationBranch)
        assertTrue(timeoutBranch >= 0)
        assertTrue(cancellationBranch > timeoutBranch)
        assertTrue(nextBranch > cancellationBranch)
        val branch = processor.substring(cancellationBranch, nextBranch)
        assertTrue(branch.contains("rethrowContentReplacementCancellation(error)"))
        assertFalse(branch.contains("catch (_: CancellationException)"))
    }

    @Test
    fun synchronousContentFormattingChecksRequestCancellationAcrossProcessingStages() {
        val processor = projectFile("src/main/java/io/legado/app/help/book/ContentProcessor.kt").readText()
        assertTrue(processor.contains("parentJob?.ensureActive()"))
        assertTrue(processor.contains("CancellationAwareCharSequence(mContent, it)"))
        assertTrue(processor.contains("catch (error: CancellationException)"))
        val timeoutBranch = processor.indexOf("catch (error: LegadoRegexTimeoutException)")
        val cancellationWins = processor.indexOf("parentJob?.ensureActive()", timeoutBranch)
        assertTrue(cancellationWins > timeoutBranch)
        val chapter = projectFile("src/main/java/io/legado/app/data/entities/BookChapter.kt").readText()
        val titleTimeout = chapter.indexOf("catch (_: LegadoRegexTimeoutException)")
        assertTrue(chapter.indexOf("parentJob?.ensureActive()", titleTimeout) > titleTimeout)
        assertTrue(processor.contains("processBookParagraphs(mContent, includeTitle, titleLineCount, parentJob = parentJob)"))
        assertTrue(processor.contains("ContentHelp.reSegment(mContent, chapter.title, parentJob)"))
        val contentHelp = projectFile("src/main/java/io/legado/app/help/book/ContentHelp.kt").readText()
        assertTrue(contentHelp.contains("fun reSegment(content: String, chapterName: String, parentJob: Job? = null)"))
        assertTrue(contentHelp.contains("makeDict(content1, parentJob)"))
        assertTrue(contentHelp.contains("findNewLines(s, dict, parentJob)"))
        assertTrue(contentHelp.contains("reduceLength(buffer, parentJob)"))
        assertTrue(contentHelp.contains("CancellationAwareCharSequence(str, it)"))
        assertTrue(contentHelp.contains("PARAGRAPH_DIAGLOG.matches("))
        assertTrue(contentHelp.contains("CancellationAwareCharSequence(p[i], it)"))
        assertTrue(contentHelp.contains("private fun makeDict(str: String, parentJob: Job?): Set<String>"))
        assertTrue(contentHelp.contains("private fun findNewLines(str: String, dict: Set<String>, parentJob: Job?)"))
        assertTrue(contentHelp.contains("val cache = HashSet<String>()"))
        assertTrue(contentHelp.contains("val dict = linkedSetOf<String>()"))
        assertFalse(contentHelp.contains("cache.contains(word)"))
        assertTrue(contentHelp.contains("replaceWithCancellation(content1"))
        assertTrue(contentHelp.contains("splitWithCancellation(normalizedContent"))
        assertTrue(contentHelp.contains("replaceFirstWithCancellation(buffer.toString()"))
        assertFalse(contentHelp.contains("private fun findNewLines(str: String, dict: List<String>, parentJob: Job?)"))
        assertTrue(contentHelp.contains("private fun seekIndexes("))
        assertTrue(contentHelp.contains("private fun seekLast("))
        assertTrue(contentHelp.contains("private fun seekIndex("))
        assertTrue(contentHelp.contains("parentJob?.ensureActive()"))
        assertEquals(2, Regex("uniqueSortedPositions\\(insN, parentJob\\)").findAll(contentHelp).count())
        assertTrue(contentHelp.contains("sorted.sortWith { left, right ->"))
        assertTrue(contentHelp.contains("private fun makeDict(str: String, parentJob: Job?): Set<String>"))
        val paragraphStart = processor.indexOf("internal fun processBookParagraphs(")
        val paragraphEnd = processor.indexOf("class ContentProcessor", paragraphStart)
        val paragraphBody = processor.substring(paragraphStart, paragraphEnd)
        assertTrue(paragraphBody.contains("input.lineSequence().forEachIndexed"))
        assertTrue(paragraphBody.contains("parentJob?.ensureActive()"))
        val chapterForTitle = projectFile("src/main/java/io/legado/app/data/entities/BookChapter.kt").readText()
        val titleStart = chapterForTitle.indexOf("fun getDisplayTitle(")
        val titleEnd = chapterForTitle.indexOf("fun getAbsoluteURL()", titleStart)
        assertTrue(chapterForTitle.substring(titleStart, titleEnd).contains("parentJob?.ensureActive()"))
    }

    @Test
    fun chapterTitleAndDuplicateTitleHandlingDoNotSwallowCancellation() {
        val chapter = projectFile("src/main/java/io/legado/app/data/entities/BookChapter.kt").readText()
        val titleStart = chapter.indexOf("fun getDisplayTitle(")
        val cancellationCatch = chapter.indexOf("catch (error: CancellationException)", titleStart)
        val genericCatch = chapter.indexOf("catch (error: Exception)", cancellationCatch)
        assertTrue(titleStart >= 0)
        assertTrue(cancellationCatch > titleStart)
        assertTrue(genericCatch > cancellationCatch)
        assertTrue(chapter.substring(cancellationCatch, genericCatch).contains("throw error"))

        val processor = projectFile("src/main/java/io/legado/app/help/book/ContentProcessor.kt").readText()
        val titleMatcher = processor.indexOf("var sameTitleRemoved = false")
        val cancellation = processor.indexOf("catch (error: CancellationException)", titleMatcher)
        val generic = processor.indexOf("catch (error: Exception)", cancellation)
        assertTrue(cancellation > titleMatcher)
        assertTrue(generic > cancellation)
        assertTrue(processor.substring(cancellation, generic).contains("throw error"))
        assertEquals(
            2,
            Regex("sameTitleLineMatcher\\(mContent, name, title, parentJob\\)")
                .findAll(processor)
                .count(),
        )
        assertFalse(processor.contains("sameTitleLineMatcher(mContent, name, title)"))
    }

    @Test
    fun publicBatchEntryRejectsBookSourceMismatchBeforeDispatch() {
        val webBook = projectFile("src/main/java/io/legado/app/model/webBook/WebBook.kt").readText()
        val batchMethod = webBook.indexOf("suspend fun getContentBatchAwait(")
        val sourceIdentityGuard = webBook.indexOf(
            "bookSource.bookSourceUrl.isBlank() || book.origin != bookSource.bookSourceUrl",
            batchMethod,
        )
        val dispatch = webBook.indexOf("if (bookSource.isJsSource())", batchMethod)

        assertTrue(batchMethod >= 0)
        assertTrue(sourceIdentityGuard in (batchMethod + 1) until dispatch)
    }
    @Test
    fun publicSingleChapterEntryRejectsBookSourceMismatchBeforeTokenAcquisition() {
        val webBook = projectFile("src/main/java/io/legado/app/model/webBook/WebBook.kt").readText()
        val methodStart = webBook.indexOf("suspend fun getContentAwait(")
        val sourceIdentityGuard = webBook.indexOf(
            "bookSource.bookSourceUrl.isBlank() || book.origin != bookSource.bookSourceUrl",
            methodStart,
        )
        val tokenAcquisition = webBook.indexOf("BookHelp.contentSaveToken(book, bookChapter)", methodStart)

        assertTrue(methodStart >= 0)
        assertTrue(sourceIdentityGuard in (methodStart + 1) until tokenAcquisition)
    }

    @Test
    fun publicSingleChapterEntryRejectsForeignChapterEvenWhenPersistenceIsDisabled() {
        val webBook = projectFile("src/main/java/io/legado/app/model/webBook/WebBook.kt").readText()
        val methodStart = webBook.indexOf("suspend fun getContentAwait(")
        val chapterIdentityGuard = webBook.indexOf(
            "book.bookUrl.isBlank() || bookChapter.bookUrl != book.bookUrl",
            methodStart,
        )
        val tokenAcquisition = webBook.indexOf("BookHelp.contentSaveToken(book, bookChapter)", methodStart)
        val persistenceSwitch = webBook.indexOf("val saveToken = if (needSave)", methodStart)
        val ruleDispatch = webBook.indexOf("if (bookSource.isJsSource())", methodStart)

        assertTrue(methodStart >= 0)
        assertTrue(chapterIdentityGuard in (methodStart + 1) until tokenAcquisition)
        assertTrue(chapterIdentityGuard in (methodStart + 1) until persistenceSwitch)
        assertTrue(chapterIdentityGuard in (methodStart + 1) until ruleDispatch)
    }

    @Test
    fun sourceAwarePersistenceRejectsBookSourceMismatchBeforeTokenAcquisition() {
        val bookHelp = projectFile("src/main/java/io/legado/app/help/book/BookHelp.kt").readText()
        val methodStart = bookHelp.indexOf("fun saveContent(\n        bookSource: BookSource")
        val sourceIdentityGuard = bookHelp.indexOf(
            "bookSource.bookSourceUrl.isBlank() || book.origin != bookSource.bookSourceUrl",
            methodStart,
        )
        val tokenAcquisition = bookHelp.indexOf("val requestToken = token ?: contentSaveToken(book, chapter)", methodStart)

        assertTrue(methodStart >= 0)
        assertTrue(sourceIdentityGuard in (methodStart + 1) until tokenAcquisition)
    }

    @Test
    fun productionSingleChapterLoaderDelegatesToPinnedWebBookWithExactPersistedChapterIdentity() {
        val processor = projectFile("src/main/java/app/badcat/client/runtime/LegadoBookContentProcessor.kt").readText()
        val service = listOf(
            File("../integration-contract/src/main/kotlin/app/badcat/engine/SourceChapterContentService.kt"),
            File("integration-contract/src/main/kotlin/app/badcat/engine/SourceChapterContentService.kt"),
        ).firstOrNull { it.isFile }?.readText() ?: error("Missing SourceChapterContentService")
        assertTrue(processor.contains("override val supportsNativeSingleChapter: Boolean = true"))
        assertTrue(processor.contains("WebBook.getContentAwait("))
        assertTrue(processor.contains("bookSource = pinnedSource"))
        assertTrue(processor.contains("needSave = true"))
        assertTrue(processor.contains(".filter { it.index == chapter.index && it.url == chapter.url }"))
        assertTrue(processor.contains(".singleOrNull()"))
        assertTrue(service.contains("nativeSingleChapterLoader.loadNativeSingleChapter("))
        assertTrue(service.contains("parser.parseRenderedContent("))
        assertTrue(service.contains("rawLinkAnchors = parsed.linkAnchors"))
        assertTrue(service.contains("rawDocumentAnchors = parsed.documentAnchors"))
        assertTrue(service.contains("restoreContentMarkers(bookContent, markerBundle)"))
        assertTrue(service.contains("linkAnchorsComplete = restored.linksComplete"))
        assertTrue(service.indexOf("nativeSingleChapterLoader.loadNativeSingleChapter(") <
            service.indexOf("var currentUrl = chapter.url"))
    }

    @Test
    fun productionEngineUsesOnePersistedLegadoContentProcessor() {
        val processor = projectFile("src/main/java/app/badcat/client/runtime/LegadoBookContentProcessor.kt").readText()
        val factory = projectFile("src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt").readText()
        val cache = projectFile("src/main/java/app/badcat/client/runtime/FileChapterContentCache.kt").readText()

        assertTrue(processor.contains("appDb.bookDao.getBook(bookUrl)"))
        assertTrue(processor.contains("book.origin != source.id"))
        assertTrue(processor.contains("appDb.bookChapterDao.getChapterList(bookUrl)"))
        assertTrue(processor.contains("ContentProcessor.get(book)"))
        assertTrue(processor.contains("processor.upReplaceRules()"))
        assertTrue(processor.contains("includeTitle = false"))
        assertTrue(processor.contains("storedChapter.getDisplayTitle("))
        assertTrue(processor.contains("val parentJob = currentCoroutineContext()[Job]"))
        assertTrue(processor.contains("parentJob = parentJob"))

        assertTrue(processor.contains("JsSourceConfig.extract(mainJs, currentCoroutineContext())"))
        assertTrue(processor.contains("executionSource.getKey() != source.id"))
        assertTrue(processor.contains("WebBook.getContentBatchAwait(executionSource, book, batch)"))
        assertTrue(processor.contains("executionSource.contentBatchSize()"))
        val webBook = projectFile("src/main/java/io/legado/app/model/webBook/WebBook.kt").readText()
        val batchMethod = webBook.indexOf("suspend fun getContentBatchAwait(")
        val emptyBatchGuard = webBook.indexOf("if (chapters.isEmpty()) return emptyList()", batchMethod)
        val batchIdentityGuard = webBook.indexOf("chapters.any { it.bookUrl != book.bookUrl || it.url.isBlank() || it.isVolume }", batchMethod)
        val batchIndexUniquenessGuard = webBook.indexOf("chapters.map { it.index }.distinct().size != chapters.size", batchMethod)
        val batchDispatch = webBook.indexOf("if (bookSource.isJsSource())", batchMethod)
        assertTrue(batchMethod >= 0)
        assertTrue(emptyBatchGuard in (batchMethod + 1) until batchDispatch)
        assertTrue(batchIdentityGuard in (batchMethod + 1) until batchDispatch)
        assertTrue(batchIndexUniquenessGuard in (batchMethod + 1) until batchDispatch)


        assertTrue(factory.contains("bookContentProcessor = LegadoBookContentProcessor()"))
        assertFalse(factory.contains("scopedTextReplacement = CatalogLegadoBookTextReplacement("))

        assertTrue(cache.contains("rawContent"))
        assertTrue(cache.contains("rawImageAnchors"))
        assertTrue(cache.contains("bookContent"))
        assertTrue(cache.contains("effectiveReplaceRules"))
    }

    @Test
    fun chapterMarkerFilesAndProcessorSnapshotsShareTheCacheFenceLockOrder() {
        val bookHelp = projectFile("src/main/java/io/legado/app/help/book/BookHelp.kt").readText()
        val setStart = bookHelp.indexOf("fun setRemoveSameTitle(")
        val setEnd = bookHelp.indexOf("fun removeSameTitle(", setStart)
        val markerMutation = bookHelp.substring(setStart, setEnd)
        assertTrue(markerMutation.indexOf("contentSaveFence.exclusive") >= 0)
        assertTrue(markerMutation.indexOf("contentSaveFence.exclusive") < markerMutation.indexOf("synchronized(this)"))
        assertTrue(markerMutation.indexOf("ContentProcessor.get(book)") < markerMutation.indexOf("contentSaveFence.exclusive"))

        val clearStart = bookHelp.indexOf("fun clearCache(book: Book)")
        val clearEnd = bookHelp.indexOf("@Throws", clearStart)
        val bookClear = bookHelp.substring(clearStart, clearEnd)
        assertTrue(bookClear.contains("contentSaveFence.exclusive"))
        assertTrue(bookClear.contains("ContentProcessor.replaceRemoveSameTitleCache"))

        val migrationStart = bookHelp.indexOf("fun updateCacheFolder(")
        val migrationEnd = bookHelp.indexOf("fun getChapterFiles(", migrationStart)
        val migration = bookHelp.substring(migrationStart, migrationEnd)
        assertTrue(migration.contains("contentSaveFence.exclusive"))
        assertTrue(migration.contains("finally"))
        assertTrue(migration.contains("ContentProcessor.replaceRemoveSameTitleCaches"))

        val processor = projectFile("src/main/java/io/legado/app/help/book/ContentProcessor.kt").readText()
        assertTrue(processor.contains("ConcurrentHashMap.newKeySet<String>()"))
        assertTrue(processor.contains("BookHelp.refreshRemoveSameTitleCache(book, removeSameTitleCache)"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }

    @Test
    fun ordinaryLegadoContentEvaluatesBadcatPpRuleOnRawResponseBeforeLegadoSelector() {
        val content = projectFile("src/main/java/io/legado/app/model/webBook/BookContent.kt").readText()
        val methodStart = content.indexOf("private suspend fun analyzeContent(")
        val ppruleStage = content.indexOf("resolveBadcatPpRuleContent(book, chapter, redirectUrl, body)", methodStart)
        val legadoStage = content.indexOf("analyzeRule.getString(contentRule.content, unescape = false)", methodStart)

        assertTrue(methodStart >= 0)
        assertTrue(ppruleStage in (methodStart + 1) until legadoStage)
        assertTrue(content.contains("SourceDocument(redirectUrl, rawHtml)"))
        assertTrue(content.contains("BadcatPpRuleCatalogStore.load(appCtx)"))
        assertTrue(content.contains("chapter.url == book.bookUrl"))
        assertTrue(content.contains("BadcatPpRuleEvaluator.extractSafeNovelContentHtml("))
        assertTrue(content.contains("HtmlFormatter.formatKeepImgAndSafeAnchors(content, rUrl)"))
        assertTrue(content.contains("badcatContent != null"))
        assertTrue(content.contains("badcatContent == null && content.indexOf('&') > -1"))
        assertTrue(content.contains("badcatContent ?: analyzeRule.getString(contentRule.content, unescape = false)"))
    }

    @Test
    fun ordinaryLegadoBookDetailAppliesBadcatNameAndAuthorRulesFromRawResponseAfterLegadoFields() {
        val detail = projectFile("src/main/java/io/legado/app/model/webBook/BookInfo.kt").readText()
        val helperStart = detail.indexOf("private suspend fun applyBadcatBookIdentityRules(")
        val nameRule = detail.indexOf("item.bookNameRule", helperStart)
        val authorRule = detail.indexOf("item.authorRule", helperStart)
        val applyCall = detail.indexOf("applyBadcatBookIdentityRules(")
        assertTrue(applyCall >= 0)
        assertTrue(helperStart > applyCall)
        assertTrue(nameRule > helperStart)
        assertTrue(authorRule > nameRule)
        assertTrue(detail.contains("SourceDocument(redirectUrl, body)"))
        assertTrue(detail.contains("catalog.selectForUrl(redirectUrl, currentCoroutineContext())"))
        assertTrue(detail.contains("item.dataTypeValue != 0"))
        assertTrue(detail.contains("canReName || book.name.isEmpty()"))
        assertTrue(detail.contains("canReName || book.author.isEmpty()"))
    }

    @Test
    fun ordinaryLegadoTocUsesBadcatListRuleAsRawNodeSelectorAndKeepsLegadoFieldRules() {
        val toc = projectFile("src/main/java/io/legado/app/model/webBook/BookChapterList.kt").readText()
        val inner = toc.indexOf("private suspend fun analyzeChapterList(")
        val pprule = toc.indexOf("resolveBadcatPpRuleListElements(book, redirectUrl, body)", inner)
        val sourceSelector = toc.indexOf("val sourceElements = analyzeRule.getElements(listRule)", inner)
        val parseCall = toc.indexOf("parseChapterElements(", pprule)
        val fallback = toc.indexOf("if (chapterList.isEmpty() && badcatElements != null)", parseCall)
        val chapterName = toc.indexOf("analyzeRule.splitSourceRule(tocRule.chapterName)", fallback)
        val chapterUrl = toc.indexOf("analyzeRule.splitSourceRule(tocRule.chapterUrl)", fallback)
        assertTrue(inner >= 0)
        assertTrue(sourceSelector > inner)
        assertTrue(pprule > sourceSelector)
        assertTrue(parseCall > pprule)
        assertTrue(fallback > parseCall)
        assertTrue(chapterName > fallback)
        assertTrue(chapterUrl > chapterName)
        assertTrue(toc.contains("catalog.selectForUrl(redirectUrl, currentCoroutineContext())"))
        assertTrue(toc.contains("item.dataTypeValue != 0"))
        assertTrue(toc.contains("item.listRule ?: return null"))
        assertTrue(toc.contains("SourceDocument(redirectUrl, body)"))
        assertTrue(toc.contains("normalizeChapterOrder(chapterList, reverse, book.getReverseToc())"))
        assertTrue(toc.contains("tocRule.nextTocUrl"))
        val webBook = projectFile("src/main/java/io/legado/app/model/webBook/WebBook.kt").readText()
        val jsDispatch = webBook.indexOf("if (bookSource.isJsSource())", webBook.indexOf("suspend fun getChapterListAwait("))
        val legadoToc = webBook.indexOf("BookChapterList.analyzeChapterList(", jsDispatch)
        assertTrue(jsDispatch >= 0)
        assertTrue(legadoToc > jsDispatch)
        assertTrue(webBook.indexOf("return JsSourceBook.getChapterListAwait(bookSource, book)", jsDispatch) < legadoToc)
    }
}
