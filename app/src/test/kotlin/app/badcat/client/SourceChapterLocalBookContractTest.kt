package app.badcat.client

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceChapterLocalBookContractTest {
    @Test
    fun localCatalogAndBodyUsePersistedLegadoModelsAndNativeReader() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val initial = reader.substringAfter("private fun loadInitial(").substringBefore("private fun saveCurrentScrollPosition")
        assertTrue(initial.contains("sourceId == BookType.localTag"))
        assertTrue(initial.contains("loadLocalInitial(fallbackTitle)"))
        assertTrue(initial.contains("appDb.bookChapterDao.getChapterList(bookUrl)"))
        val localInitial = reader.substringAfter("private fun loadLocalInitial(").substringBefore("private fun loadInitial(")
        assertTrue(localInitial.contains("LocalBook.getChapterList(book)"))
        assertTrue(localInitial.contains("readAloudSession.updateChapters(catalog)"))

        val chapterLoad = reader.substringAfter("private fun loadChapterAt(")
            .substringBefore("private fun scheduleBatchPrefetch(")
        assertTrue(chapterLoad.contains("sourceId == BookType.localTag"))
        assertTrue(chapterLoad.contains("BookHelp.getContent(localBook, storedChapter)"))
        assertTrue(chapterLoad.contains("ContentProcessor.get(localBook).getContent"))
        assertTrue(chapterLoad.contains("ProcessedBookContent("))
        assertTrue(chapterLoad.contains("engine.chapterContent(sourceId, bookUrl, chapter, bookName)"))
    }

    @Test
    fun localReaderNeverUsesOnlineBatchPrefetch() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val prefetch = reader.substringAfter("private fun scheduleBatchPrefetch(")
        assertTrue(prefetch.contains("sourceId.startsWith(\"\${BookType.localTag}::\")"))
    }

    @Test
    fun archiveImportsPersistSourceAndCanRestoreIntoPrivateStorage() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        assertTrue(shelf.contains("ArchiveUtils.deCompress("))
        assertTrue(shelf.contains("AppPattern.bookFileRegex.matches(entry)"))
        assertTrue(shelf.contains("book.type = BookType.text or BookType.local or"))
        assertTrue(shelf.contains("(if (archiveUri != null) BookType.archive else 0)"))
        assertTrue(shelf.contains("persistLocalFileCopy("))
        assertTrue(shelf.contains("source.inputStream()"))
        assertTrue(shelf.contains("source.copyTo(target, overwrite = true)") == false)
        assertTrue(shelf.contains("AtomicFile(target)"))
        assertTrue(shelf.contains("ArchiveUtils.deCompress(\n                temporaryArchiveUri,"))
        assertTrue(shelf.contains("persistArchiveUri: (Book, Uri) -> Unit = { target, resolved -> target.persistArchiveUri(resolved) }"))
        assertTrue(shelf.contains("archiveUri?.let { persistArchiveUri(book, it) }"))

        val uriStore = File("src/main/java/io/legado/app/help/book/BookLocalUriExtensions.kt").readText()
        assertTrue(uriStore.contains("localUriMappingPreferences.getString(\"archive_\""))
        val localBook = File("src/main/java/io/legado/app/model/localBook/LocalBook.kt").readText()
        assertTrue(localBook.contains("File(appCtx.filesDir, \"local_books\")"))
        assertTrue(localBook.contains("book.persistLocalUri(restoredUri)"))
    }

    @Test
    fun reselectRequiresCatalogIdentityBeforePersistingReplacementUri() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val replacement = shelf.substringAfter("private fun replaceLocalFile(")
            .substringBefore("private fun importOne(")
        assertTrue(replacement.contains("selectedName.equals(book.originName, ignoreCase = true)"))
        assertTrue(replacement.contains("hasSameLocalBookCatalog(oldChapters, parsed)"))
        assertTrue(replacement.contains("commitLocalBookImport(book, book, chaptersToCommit, uri)"))
        assertTrue(replacement.indexOf("commitLocalBookImport(book, book, chaptersToCommit, uri)") < replacement.indexOf("grant.retain()"))
        assertTrue(replacement.contains("bookForCleanup?.removeLocalUriCache()"))
        assertTrue(replacement.contains("BookHelp.clearCache(book)"))
        assertTrue(replacement.contains("ContentProcessor.clearRemoveSameTitleCache(book)"))

        val resolver = File("src/main/java/io/legado/app/help/book/BookLocalUriExtensions.kt").readText()
        assertTrue(resolver.contains("MessageDigest.getInstance(\"SHA-256\")"))
        assertTrue(resolver.contains("localUriMappingPreferences.getString"))
    }
    @Test
    fun successfulImportCommitsUriMappingInsideTheBookAndTocTransaction() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val helper = shelf.substringAfter("internal fun commitLocalBookImport(")
            .substringBefore("class LocalBookShelfActivity")
        assertTrue(helper.contains("appDb.runInTransaction"))
        assertTrue(helper.indexOf("appDb.bookChapterDao.insert") < helper.indexOf("persistUri(book, uri)"))
        assertTrue(helper.indexOf("appDb.bookDao.replace(existing, book, chapters)") < helper.indexOf("persistUri(book, uri)"))
        val importOne = shelf.substringAfter("private fun importOne(")
            .substringBefore("private fun displayName(")
        val commit = "commitLocalBookImport(book, existing, chaptersToCommit, uri, archiveUri = archiveUri)"
        assertTrue(importOne.contains(commit))
        assertTrue(importOne.indexOf(commit) < importOne.indexOf("grant?.retain()"))
    }

    @Test
    fun localCanvasPreservesImageAnchorsOnlyWhenBookContentKeepsExactTextIdentity() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val chapterLoad = reader.substringAfter("private fun loadChapterAt(")
            .substringBefore("private fun scheduleBatchPrefetch(")
        assertTrue(chapterLoad.contains("CssChapterContentParser().parseRenderedContent"))
        assertTrue(chapterLoad.contains("val imageAnchorsPreserved = processedText == parsedContent.text"))
        assertTrue(chapterLoad.contains("imageAnchors = if (imageAnchorsPreserved) parsedContent.imageAnchors else emptyList()"))
        assertTrue(chapterLoad.contains("imageAnchorsComplete = parsedContent.imageAnchorsComplete && imageAnchorsPreserved"))

        val preview = source.substringAfter("private fun showNativeReaderImagePreview(")
            .substringBefore("private fun showNativeReaderImageActions(")
        assertTrue(preview.contains("ImageProvider.cacheImage(book, localImageUrl, null)"))
        assertTrue(preview.contains("nativeReaderImageUrl(column)"))

        val provider = File("src/main/java/io/legado/app/model/ImageProvider.kt").readText()
        assertTrue(provider.contains("book.isEpub || book.isPdf || book.isMobi || book.isUmd"))
        assertTrue(provider.contains("book.isUmd -> UmdFile.getImage(book, src)"))
    }

    @Test
    fun localReadFailureOffersReselectionAndShelfCanLaunchThePickerForThatBook() {
        val reader = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val prompt = reader.substringAfter("private fun promptLocalBookRecovery(")
            .substringBefore("private fun loadInitial(")
        assertTrue(prompt.contains("LocalBookShelfActivity.EXTRA_RESELECT_BOOK_URL"))
        assertTrue(prompt.contains("重新选择文件"))
        val initial = reader.substringAfter("private fun loadLocalInitial(")
            .substringBefore("private fun loadInitial(")
        assertTrue(initial.contains("promptLocalBookRecovery(message)"))
        val render = reader.substringAfter("private fun renderChapter(")
            .substringBefore("private fun sourcePositionForSelectionLayout(")
        assertTrue(render.contains("promptLocalBookRecovery(result.message)"))

        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        assertTrue(shelf.contains("intent.getStringExtra(EXTRA_RESELECT_BOOK_URL)"))
        assertTrue(shelf.contains("rows.post { pickReplacement(bookUrl) }"))
    }



    @Test
    fun localImageRefreshAndSaveResolveAnchorsWithoutLookingUpAnOnlineBookSource() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val helper = source.substringAfter("private fun nativeReaderImageUrl(sourceExpression: String)")
            .substringBefore("private fun showNativeReaderImagePreview(")
        assertTrue(helper.contains("it.sourceExpression == sourceExpression || it.sourceUrl == sourceExpression"))

        val refresh = source.substringAfter("private fun refreshNativeReaderImage(")
            .substringBefore("private fun executeImageClickScript(")
        assertTrue(refresh.contains("isLocalReaderBookSource(expectedSourceId)"))
        assertTrue(refresh.contains("nativeReaderImageUrl(sourceExpression)"))
        assertTrue(refresh.contains("if (!localBookSource || !book.isPdf)"))
        assertTrue(refresh.contains("ImageProvider.clearImage(book, imageUrl)"))

        val save = source.substringAfter("private fun saveNativeReaderImageToFolder(")
            .substringBefore("private fun refreshNativeReaderImage(")
        assertTrue(save.contains("ImageProvider.cacheImage(book, nativeReaderImageUrl(sourceExpression), null)"))
        assertTrue(save.contains("SourceHelp.getSource(expectedSourceId)"))
        assertTrue(save.contains("if (generation != readerImageSaveGeneration"))
        assertTrue(save.indexOf("if (localBookSource)") < save.indexOf("SourceHelp.getSource(expectedSourceId)"))
    }



    @Test
    fun localImageClickDoesNotInvokeBookSourceRhinoScript() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val click = source.substringAfter("onImageClick = { column ->")
            .substringBefore("onImagePreview = { column ->")
        assertTrue(click.contains("if (!isLocalReaderBookSource(sourceId) && !clickScript.isNullOrBlank())"))
        assertTrue(click.contains("executeImageClickScript(clickAnchor.copy(imageClickScript = clickScript))"))
        assertTrue(click.contains("showNativeReaderImagePreview(column)"))
    }




    @Test
    fun archiveImportPersistsArchiveMetadataInsideTheBookAndTocTransaction() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val helper = shelf.substringAfter("internal fun commitLocalBookImport(")
            .substringBefore("class LocalBookShelfActivity")
        assertTrue(helper.contains("appDb.runInTransaction"))
        assertTrue(helper.indexOf("persistUri(book, uri)") < helper.indexOf("persistArchiveUri(book, it)"))
        val archive = shelf.substringAfter("private fun importArchive(")
            .substringBefore("private fun sha256(")
        assertTrue(archive.contains("archiveName = archiveName"))
        assertTrue(archive.contains("archiveUri = archiveCopyUri"))
        assertFalse(archive.contains("book.save()"))
        val import = shelf.substringAfter("private fun importOne(")
            .substringBefore("private fun displayName(")
        assertTrue(import.contains("commitLocalBookImport(book, existing, chaptersToCommit, uri, archiveUri = archiveUri)"))
        assertTrue(import.contains("if (archiveUri != null) BookType.archive else 0"))
    }




    @Test
    fun localImportRejectsGlobalNameAuthorIdentityCollisionBeforeAnyBookOrTocWrite() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val helper = shelf.substringAfter("internal fun commitLocalBookImport(")
            .substringBefore("class LocalBookShelfActivity")
        assertTrue(helper.contains("appDb.bookDao.getBook(book.name, book.author)"))
        assertTrue(helper.contains("sameIdentityBook.bookUrl == book.bookUrl"))
        assertTrue(helper.contains("为保护原书目录和阅读进度，已拒绝覆盖"))
        assertTrue(helper.indexOf("sameIdentityBook") < helper.indexOf("book.save()"))
    }



    @Test
    fun repeatedLocalImportsAndArchiveReplacementsCannotChangeAnExistingCatalog() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        assertTrue(shelf.contains("internal fun hasSameLocalBookCatalog("))
        val import = shelf.substringAfter("private fun importOne(")
            .substringBefore("private fun displayName(")
        assertTrue(import.contains("if (existing != null)"))
        assertTrue(import.contains("hasSameLocalBookCatalog(oldChapters, chapters)"))
        val archive = shelf.substringAfter("private fun importArchive(")
            .substringBefore("private fun sha256(")
        assertTrue(archive.indexOf("validateLocalArchiveEntryCatalog(targetBookUri.toString(), source)") <
            archive.indexOf("val archiveCopyUri = persistLocalFileCopy("))
        val validator = shelf.substringAfter("internal fun validateLocalArchiveEntryCatalog(")
            .substringBefore("internal fun commitLocalBookImport(")
        assertTrue(validator.contains("candidate.cacheLocalUri(Uri.fromFile(candidateFile))"))
        assertTrue(validator.contains("hasSameLocalBookCatalog(oldChapters, parsed)"))
        assertTrue(validator.contains("candidate.removeLocalUriCache()"))
    }



    @Test
    fun archiveImportReportsPerEntryPartialSuccessInsteadOfDiscardingImportedCount() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        assertTrue(shelf.contains("internal data class LocalBookImportResult("))
        val archive = shelf.substringAfter("private fun importArchive(")
            .substringBefore("private fun sha256(")
        assertTrue(archive.contains("val entryFailures = mutableListOf<String>()"))
        assertTrue(archive.contains("entryFailures += \"\${source.name}："))
        assertTrue(archive.contains("return LocalBookImportResult(imported, entryFailures)"))
        val outer = shelf.substringAfter("val failures = mutableListOf<String>()")
            .substringBefore("runOnUiThread")
        assertTrue(outer.contains("imported += result.importedBooks"))
        assertTrue(outer.contains("result.failures.map"))
    }



    @Test
    fun archivePreflightAndReselectClearFormatAndContentCachesBeforeParsingReplacement() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val validator = shelf.substringAfter("internal fun validateLocalArchiveEntryCatalog(")
            .substringBefore("internal fun commitLocalBookImport(")
        assertTrue(validator.indexOf("BookHelp.clearCache(candidate)") < validator.indexOf("LocalBook.getChapterList(candidate)"))
        assertTrue(validator.indexOf("ContentProcessor.clearRemoveSameTitleCache(candidate)") < validator.indexOf("LocalBook.getChapterList(candidate)"))
        val reselect = shelf.substringAfter("private fun replaceLocalFile(")
            .substringBefore("private fun importSelectedFile(")
        assertTrue(reselect.indexOf("BookHelp.clearCache(book)") < reselect.indexOf("LocalBook.getChapterList(book)"))
        assertTrue(reselect.indexOf("ContentProcessor.clearRemoveSameTitleCache(book)") < reselect.indexOf("LocalBook.getChapterList(book)"))
    }



    @Test
    fun localReselectCommitsBookTocAndUriMappingThroughTheSharedRollbackBoundary() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val reselect = shelf.substringAfter("private fun replaceLocalFile(")
            .substringBefore("private fun importSelectedFile(")
        assertTrue(reselect.contains("val chaptersToCommit = if (oldChapters.isNotEmpty())"))
        assertTrue(reselect.contains("commitLocalBookImport(book, book, chaptersToCommit, uri)"))
        assertFalse(reselect.contains("book.persistLocalUri(uri)"))
        assertFalse(reselect.contains("appDb.bookDao.replace(book, book, parsed)"))
        assertTrue(reselect.indexOf("commitLocalBookImport(book, book, parsed, uri)") <
            reselect.indexOf("grant.retain()"))
    }



    @Test
    fun archiveBackupIsNotReplacedUntilEveryExistingEntryPassesCatalogPreflight() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val archive = shelf.substringAfter("private fun importArchive(")
            .substringBefore("private fun sha256(")
        val preflight = archive.indexOf("validateLocalArchiveEntryCatalog(targetBookUri.toString(), source)")
        val durableArchivePublish = archive.indexOf("File(temporaryArchiveUri.path ?: error(\"临时压缩包路径为空\")).inputStream()")
        val grantRelease = archive.indexOf("grant.close()", durableArchivePublish)
        val extractedBookPublish = archive.indexOf("source.inputStream()")
        assertTrue(preflight >= 0)
        assertTrue(durableArchivePublish > preflight)
        assertTrue(grantRelease > durableArchivePublish)
        assertTrue(extractedBookPublish > grantRelease)
    }



    @Test
    fun archiveImportReleasesSafGrantAfterDurableArchivePublication() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val archive = shelf.substringAfter("private fun importArchive(")
            .substringBefore("private fun sha256(")
        val stagedCopy = archive.indexOf("val temporaryArchiveUri = persistLocalFileCopy(")
        val extraction = archive.indexOf("ArchiveUtils.deCompress(", stagedCopy)
        val durableArchivePublish = archive.indexOf("val archiveCopyUri = persistLocalFileCopy(")
        val release = archive.indexOf("grant.close()", durableArchivePublish)
        assertTrue(stagedCopy >= 0 && extraction > stagedCopy)
        assertTrue(durableArchivePublish > extraction)
        assertTrue(release > durableArchivePublish)
        assertFalse(archive.contains("grant.retain()"))
        assertTrue(archive.contains("local_book_archive_staging/\$archiveKey"))
    }



    @Test
    fun archiveEntryLoopPropagatesCancellationAndInterruptionInsteadOfTreatingThemAsBadFiles() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val archive = shelf.substringAfter("private fun importArchive(")
            .substringBefore("private fun sha256(")
        val catchBlock = archive.substringAfter("} catch (error: Exception) {")
            .substringBefore("entryFailures +=")
        assertTrue(catchBlock.contains("Thread.currentThread().isInterrupted"))
        assertTrue(catchBlock.contains("InterruptedException"))
        assertTrue(catchBlock.contains("InterruptedIOException"))
        assertTrue(catchBlock.contains("android.os.OperationCanceledException"))
        assertTrue(catchBlock.contains("java.util.concurrent.CancellationException"))
    }



    @Test
    fun archiveImportAlwaysCleansTemporaryArchiveAndExtractionStaging() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val archive = shelf.substringAfter("private fun importArchive(")
            .substringBefore("private fun sha256(")
        val finallyBlock = archive.substringAfter("} finally {")
        assertTrue(finallyBlock.contains("local_book_archive_staging/\$archiveKey"))
        assertTrue(finallyBlock.contains("badcat_archive_import/\$archiveKey"))
        assertTrue(finallyBlock.contains("deleteRecursively()"))
    }



    @Test
    fun sameCatalogReimportsPreserveExistingChapterMetadataInsteadOfReplacingItWithParserDefaults() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val import = shelf.substringAfter("private fun importOne(")
            .substringBefore("private fun displayName(")
        assertTrue(import.contains("val chaptersToCommit = if (existing != null)"))
        assertTrue(import.contains("oldChapters"))
        assertTrue(import.contains("commitLocalBookImport(book, existing, chaptersToCommit, uri, archiveUri = archiveUri)"))
        val reselect = shelf.substringAfter("private fun replaceLocalFile(")
            .substringBefore("private fun importSelectedFile(")
        assertTrue(reselect.contains("commitLocalBookImport(book, book, chaptersToCommit, uri)"))
    }



    @Test
    fun archiveRecoveryUsesPerCallExtractionDirectoryAndAlwaysCleansIt() {
        val source = File("src/main/java/io/legado/app/model/localBook/LocalBook.kt").readText()
        val restore = source.substringAfter("internal fun restoreArchiveBookFile(")
            .substringBefore("internal fun saveBookFile(")
        assertTrue(restore.contains("withLocalArchiveRestoreStaging(appCtx.cacheDir)"))
        assertTrue(restore.contains("ArchiveUtils.deCompress("))
        assertTrue(restore.contains("stagingRoot.absolutePath"))
        val staging = source.substringAfter("internal fun <T> withLocalArchiveRestoreStaging(")
            .substringBefore("object LocalBook")
        assertTrue(staging.contains("UUID.randomUUID()"))
        assertTrue(staging.contains("finally"))
        assertTrue(staging.contains("stagingRoot.deleteRecursively()"))
    }

}
