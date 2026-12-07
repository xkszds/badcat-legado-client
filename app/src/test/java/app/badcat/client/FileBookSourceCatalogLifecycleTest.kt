package app.badcat.client

import android.content.Context
import android.content.ContextWrapper
import android.util.AtomicFile
import app.badcat.client.runtime.FileChapterContentCache
import app.badcat.client.runtime.HostSourceLifecycleCoordinator
import app.badcat.engine.BookChapter
import app.badcat.engine.CachedChapterContent
import app.badcat.engine.ChapterContent
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceRevisionRegistry
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.UnsupportedSourceScriptRuntime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class FileBookSourceCatalogLifecycleTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val catalogFile get() = File(context.filesDir, "legado-book-sources.json")

    @Before
    fun resetCatalog() {
        CatalogIndexPageCache.invalidate(catalogFile)
        catalogFile.delete()
        File(catalogFile.path + ".bak").delete()
        File(catalogFile.path + ".new").delete()
    }

    @Test
    fun streamingIndexHandlesLargeCatalogAndKeepsOnlyManagementMetadata() = runBlocking {
        val count = 1_200
        val largeScript = "x".repeat(4_096)
        val largeRule = "y".repeat(4_096)
        val json = (0 until count).joinToString(prefix = "[", postfix = "]") { index ->
            """{"bookSourceUrl":"https://bulk-$index.example","bookSourceName":"Bulk $index","enabled":${index % 2 == 0},"customOrder":${count - index},"mainJs":"$largeScript","jsLib":"$largeScript","loginCheckJs":"$largeScript","ruleSearch":{"bookList":"$largeRule","future":{"keep":true}}}"""
        }
        val catalog = FileBookSourceCatalog(context)
        assertEquals(count, (catalog.importJson(json) as EngineResult.Success).value)

        val firstPage = catalog.listIndexPage("", pageIndex = 0, pageSize = 30) as EngineResult.Success
        assertEquals(count, firstPage.value.totalCount)
        assertEquals(count / 2, firstPage.value.enabledCount)
        assertEquals(count, firstPage.value.matchingCount)
        assertEquals(30, firstPage.value.items.size)
        assertTrue(firstPage.value.items.all { it.hasLoginCheck })
        assertFalse(firstPage.value.items.any { it.toString().contains("ruleSearch") })
        assertFalse(firstPage.value.items.any { it.toString().contains("xxxxxxxx") })
        assertEquals("https://bulk-1199.example", firstPage.value.items.first().id)
        assertEquals("https://bulk-1170.example", firstPage.value.items.last().id)

        val secondPage = catalog.listIndexPage("", pageIndex = 1, pageSize = 30) as EngineResult.Success
        assertEquals(30, secondPage.value.items.size)
        assertEquals("https://bulk-1169.example", secondPage.value.items.first().id)
        assertEquals("https://bulk-1140.example", secondPage.value.items.last().id)
    }

    @Test
    fun managerIndexSkipsLargeStructuredExploreUrlAndPreservesNonBlankSemantics() = runBlocking {
        val largePayload = "x".repeat(4 * 1024 * 1024)
        catalogFile.writeText(
            """[{"bookSourceUrl":"https://large-explore.example","bookSourceName":"Large explore","exploreUrl":{"payload":"$largePayload"}},{"bookSourceUrl":"https://empty-explore.example","bookSourceName":"Empty explore","exploreUrl":""}]"""
        )

        val page = FileBookSourceCatalog(context).listIndexPage("", pageIndex = 0, pageSize = 30)
            as EngineResult.Success

        assertEquals(2, page.value.totalCount)
        assertTrue(page.value.items.single { it.id == "https://large-explore.example" }.canExplore)
        assertFalse(page.value.items.single { it.id == "https://empty-explore.example" }.canExplore)
    }

    @Test
    fun cachedManagerIndexIsInvalidatedAfterImportEnableAndRemove() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val id = "https://index-cache.example"
        assertTrue(catalog.importJson(
            """{"bookSourceUrl":"$id","bookSourceName":"Before","enabled":true}"""
        ) is EngineResult.Success)

        val first = catalog.listIndexPage("", 0, 30) as EngineResult.Success
        assertEquals("Before", first.value.items.single().name)

        assertTrue(catalog.importJson(
            """{"bookSourceUrl":"$id","bookSourceName":"After","enabled":true,"lastUpdateTime":2}"""
        ) is EngineResult.Success)
        val afterImport = catalog.listIndexPage("", 0, 30) as EngineResult.Success
        assertEquals("After", afterImport.value.items.single().name)

        assertTrue(catalog.setEnabled(id, false) is EngineResult.Success)
        val afterToggle = catalog.listIndexPage("", 0, 30) as EngineResult.Success
        assertEquals(0, afterToggle.value.enabledCount)
        assertFalse(afterToggle.value.items.single().enabled)

        assertTrue(catalog.remove(id) is EngineResult.Success)
        val afterRemove = catalog.listIndexPage("", 0, 30) as EngineResult.Success
        assertEquals(0, afterRemove.value.totalCount)
        assertTrue(afterRemove.value.items.isEmpty())
    }

    @Test
    fun catalogIndexPagesPreserveTieOrderingAndApplySearchBeforePaging() = runBlocking {
        val count = 73
        val json = (0 until count).joinToString(prefix = "[", postfix = "]") { index ->
            val name = if (index % 3 == 0) "Needle $index" else "Other $index"
            """{"bookSourceUrl":"https://page-$index.example","bookSourceName":"$name","enabled":${index % 2 == 0},"customOrder":${index % 7}}"""
        }
        val catalog = FileBookSourceCatalog(context)
        assertEquals(count, (catalog.importJson(json) as EngineResult.Success).value)
        val expectedOrder = (0 until count).sortedWith(compareBy<Int> { it % 7 }.thenBy { it })

        val first = catalog.listIndexPage("", pageIndex = 0, pageSize = 10) as EngineResult.Success
        val second = catalog.listIndexPage("", pageIndex = 1, pageSize = 10) as EngineResult.Success
        assertEquals(count, first.value.totalCount)
        assertEquals(count / 2 + count % 2, first.value.enabledCount)
        assertEquals(count, first.value.matchingCount)
        assertEquals(expectedOrder.take(10).map { "https://page-$it.example" }, first.value.items.map { it.id })
        assertEquals(expectedOrder.drop(10).take(10).map { "https://page-$it.example" }, second.value.items.map { it.id })
        assertTrue(first.value.items.size <= 10)
        assertTrue(second.value.items.size <= 10)

        val filtered = catalog.listIndexPage("needle", pageIndex = 0, pageSize = 10) as EngineResult.Success
        val expectedFiltered = expectedOrder.filter { it % 3 == 0 }
        assertEquals(expectedFiltered.size, filtered.value.matchingCount)
        assertEquals(expectedFiltered.take(10).map { "https://page-$it.example" }, filtered.value.items.map { it.id })
        assertTrue(filtered.value.items.size <= 10)
    }

    @Test
    fun streamingCatalogIndexPreservesPerSourceNestingBoundaryInsideArrayStorage() = runBlocking {
        val nested = "[".repeat(app.badcat.engine.LegadoBookSourceCodec.MAX_JSON_NESTING - 1) +
            "0" +
            "]".repeat(app.badcat.engine.LegadoBookSourceCodec.MAX_JSON_NESTING - 1)
        catalogFile.writeText(
            """[{"bookSourceUrl":"https://catalog-depth.example","bookSourceName":"Depth","future":$nested}]"""
        )

        val index = FileBookSourceCatalog(context).listIndex() as EngineResult.Success

        assertEquals(1, index.value.totalCount)
        assertEquals("https://catalog-depth.example", index.value.items.single().id)
    }

    @Test
    fun malformedUtf8CatalogFailsIndexAndImportRollsBackOriginalBytes() = runBlocking {
        val prefix = "[{\"bookSourceUrl\":\"https://bad-utf8.example\",\"bookSourceName\":\"".toByteArray(Charsets.UTF_8)
        val suffix = "\"}]".toByteArray(Charsets.UTF_8)
        val malformed = prefix + byteArrayOf(0xC3.toByte(), 0x28) + suffix
        catalogFile.writeBytes(malformed)
        val catalog = FileBookSourceCatalog(context)

        assertTrue(catalog.listIndex() is EngineResult.Failure)

        val imported = catalog.importJson(
            """{"bookSourceUrl":"https://new-source.example","bookSourceName":"New"}"""
        )
        assertTrue(imported is EngineResult.Failure)
        assertArrayEquals(malformed, catalogFile.readBytes())
    }
    @Test
    fun loadSourceReadsFullDescriptorOnlyWhenRequested() = runBlocking {
        val sourceId = "https://load-full-source.example"
        val catalog = FileBookSourceCatalog(context)
        assertTrue(catalog.importJson(
            """{"bookSourceUrl":"$sourceId","bookSourceName":"Load full","loginCheckJs":"true","mainJs":"var ready=true;","ruleSearch":{"bookList":".book"}}"""
        ) is EngineResult.Success)

        val loaded = catalog.loadSource(sourceId) as EngineResult.Success
        assertEquals(sourceId, loaded.value?.id)
        assertEquals("true", loaded.value?.loginCheckJs)
        assertTrue(loaded.value?.rawJson?.contains("ruleSearch") == true)
        assertEquals(null, (catalog.loadSource("https://missing.example") as EngineResult.Success).value)
    }

    @Test
    fun allReturnsEmptyWhenCatalogAndAtomicBackupAreAbsent() = runBlocking {
        val result = FileBookSourceCatalog(context).all()

        assertTrue(result is EngineResult.Success)
        assertEquals(0, (result as EngineResult.Success).value.size)
        assertFalse(catalogFile.exists())
    }

    @Test
    fun allRestoresLastCommittedCatalogAfterInterruptedAtomicWrite() = runBlocking {
        val sourceId = "https://catalog-atomic-recovery.example"
        val catalog = FileBookSourceCatalog(context)
        assertTrue(catalog.importJson(source("Committed", sourceId)) is EngineResult.Success)

        val interruptedWrite = AtomicFile(catalogFile).startWrite()
        interruptedWrite.write("{\"partial\":true}".toByteArray(Charsets.UTF_8))
        interruptedWrite.flush()
        // Deliberately leave AtomicFile unfinished to model process death after backup creation.

        val recovered = FileBookSourceCatalog(context).all()

        assertTrue(recovered is EngineResult.Success)
        val recoveredSources = (recovered as EngineResult.Success).value
        assertEquals(1, recoveredSources.size)
        assertEquals(sourceId, recoveredSources.single().id)
        assertFalse(File(catalogFile.path + ".bak").exists())
    }

    @Test
    fun malformedPersistedCatalogStillReturnsFailure() = runBlocking {
        catalogFile.writeText("{not valid json")

        val result = FileBookSourceCatalog(context).all()

        assertTrue(result is EngineResult.Failure)
    }

    @Test
    fun removeInvalidatesOnlyAfterCommitAndRetriesCleanupForAbsentSource() = runBlocking {
        val invalidated = mutableListOf<String>()
        val catalog = FileBookSourceCatalog(context) { sourceId ->
            assertFalse(catalogFile.readText().contains(sourceId))
            invalidated += sourceId
        }
        assertTrue(catalog.importJson(source("Before", "https://remove-life.example")) is EngineResult.Success)

        val removed = catalog.remove("https://remove-life.example")
        assertEquals(true, (removed as EngineResult.Success).value)
        assertEquals(listOf("https://remove-life.example"), invalidated)

        val absent = catalog.remove("https://missing-life.example")
        assertEquals(false, (absent as EngineResult.Success).value)
        assertEquals(listOf("https://remove-life.example", "https://missing-life.example"), invalidated)
    }

    @Test
    fun importUsesPinnedDaoReplaceSemanticsForDuplicateSourceIds() = runBlocking {
        val sourceId = "https://duplicate-replace.example"
        val catalog = FileBookSourceCatalog(context)

        val result = catalog.importJson(
            """[${source("First", sourceId)}, ${source("Second", sourceId)}]"""
        )

        assertEquals(2, (result as EngineResult.Success).value)
        val stored = (catalog.all() as EngineResult.Success).value
        assertEquals(1, stored.size)
        assertEquals("Second", stored.single().name)
    }

    @Test
    fun importingOnlyInvalidatesChangedExistingIdsNotNewOrUnchangedSources() = runBlocking {
        val invalidated = mutableListOf<String>()
        val catalog = FileBookSourceCatalog(context) { sourceId -> invalidated += sourceId }
        val first = "https://replace-life.example"
        val unchanged = "https://unchanged-life.example"
        assertTrue(catalog.importJson(
            """[${source("Old", first)}, ${source("Stable", unchanged)}]"""
        ) is EngineResult.Success)

        val result = catalog.importJson(
            """[{"bookSourceUrl":"$first","bookSourceName":"New","lastUpdateTime":1}, ${source("Stable", unchanged)}, ${source("Brand new", "https://new-life.example")}]"""
        )

        assertEquals(3, (result as EngineResult.Success).value)
        assertEquals(listOf(first), invalidated)
        assertTrue(catalogFile.readText().contains("New"))
    }

    @Test
    fun importRetriesCleanupAfterCommittedReplacementFailure() = runBlocking {
        val sourceId = "https://import-retry.example"
        var fail = false
        var calls = 0
        val catalog = FileBookSourceCatalog(context) {
            calls++
            if (fail) throw IllegalStateException("temporary cleanup failure")
        }
        assertTrue(catalog.importJson(source("Before", sourceId)) is EngineResult.Success)

        fail = true
        val committedButUnclean = catalog.importJson("""{"bookSourceUrl":"$sourceId","bookSourceName":"After","lastUpdateTime":1}""")
        assertTrue(committedButUnclean is EngineResult.Failure)
        assertTrue(catalogFile.readText().contains("After"))

        fail = false
        val retry = catalog.importJson("""{"bookSourceUrl":"$sourceId","bookSourceName":"After","lastUpdateTime":1}""")
        assertTrue(retry is EngineResult.Success)
        assertEquals(2, calls)
    }

    @Test
    fun setEnabledRetriesCleanupAfterCommittedChangeFailure() = runBlocking {
        val sourceId = "https://enabled-retry.example"
        var fail = false
        var calls = 0
        val catalog = FileBookSourceCatalog(context) {
            calls++
            if (fail) throw IllegalStateException("temporary cleanup failure")
        }
        assertTrue(catalog.importJson(source("Enabled", sourceId)) is EngineResult.Success)

        fail = true
        val committedButUnclean = catalog.setEnabled(sourceId, false)
        assertTrue(committedButUnclean is EngineResult.Failure)

        fail = false
        val retry = catalog.setEnabled(sourceId, false)
        assertTrue(retry is EngineResult.Success)
        assertEquals(2, calls)
    }

    @Test
    fun malformedImportDoesNotInvalidateAnyRuntimeState() = runBlocking {
        val invalidated = mutableListOf<String>()
        val catalog = FileBookSourceCatalog(context) { sourceId -> invalidated += sourceId }

        val result = catalog.importJson("""{"bookSourceName":"missing id"}""")

        assertTrue(result is EngineResult.Failure)
        assertTrue(invalidated.isEmpty())
        assertFalse(catalogFile.exists())
    }

    @Test
    fun cleanupFailureIsReportedAfterTheCatalogMutationHasCommitted() = runBlocking {
        val sourceId = "https://cleanup-failure.example"
        var fail = true
        val catalog = FileBookSourceCatalog(context) {
            if (fail) throw IllegalStateException("cleanup unavailable")
        }
        assertTrue(catalog.importJson(source("Before", sourceId)) is EngineResult.Success)

        val result = catalog.remove(sourceId)

        assertTrue(result is EngineResult.Failure)
        assertFalse(catalogFile.readText().contains(sourceId))
        fail = false
        assertTrue(catalog.remove(sourceId) is EngineResult.Success)
    }

    @Test
    fun setEnabledPublishesAndInvalidatesOnlyWhenValueChanges() = runBlocking {
        val sourceId = "https://enabled-life.example"
        val invalidated = mutableListOf<String>()
        val catalog = FileBookSourceCatalog(context) { invalidated += it }
        assertTrue(catalog.importJson(source("Enabled", sourceId)) is EngineResult.Success)
        invalidated.clear()
        assertTrue(catalog.setEnabled(sourceId, false) is EngineResult.Success)
        assertEquals(listOf(sourceId), invalidated)
        invalidated.clear()
        assertTrue(catalog.setEnabled(sourceId, false) is EngineResult.Success)
        assertTrue(invalidated.isEmpty())
    }

    @Test
    fun absentRemoveRetriesCleanupAfterCommittedRemovalFailure() = runBlocking {
        val sourceId = "https://remove-retry.example"
        var fail = true
        var calls = 0
        val catalog = FileBookSourceCatalog(context) {
            calls++
            if (fail) throw IllegalStateException("temporary cleanup failure")
        }
        assertTrue(catalog.importJson(source("Retry", sourceId)) is EngineResult.Success)
        val failed = catalog.remove(sourceId)
        assertTrue(failed is EngineResult.Failure)
        fail = false
        val retry = catalog.remove(sourceId)
        assertTrue(retry is EngineResult.Success)
        assertEquals(false, (retry as EngineResult.Success<Boolean>).value)
        assertTrue(calls >= 2)
    }

    @Test
    fun cancellationDuringCommittedCleanupIsQueuedForRetry() {
        val sourceId = "https://cancel-cleanup-retry.example"
        var cancelCleanup = false
        var calls = 0
        val catalog = FileBookSourceCatalog(context) {
            calls++
            if (cancelCleanup) throw CancellationException("cleanup cancelled")
        }

        runBlocking {
            assertTrue(catalog.importJson(source("Before", sourceId)) is EngineResult.Success)
        }
        cancelCleanup = true
        try {
            runBlocking { catalog.setEnabled(sourceId, false) }
            assertTrue("Expected cleanup cancellation to propagate", false)
        } catch (_: CancellationException) {
            // The descriptor change committed, but cleanup was interrupted.
        }
        assertEquals(1, calls)

        cancelCleanup = false
        val retry = runBlocking { catalog.setEnabled(sourceId, false) }

        assertTrue(retry is EngineResult.Success)
        assertEquals(2, calls)
    }

    @Test
    fun separateCatalogInstancesShareRevisionRegistryAndInvalidateSharedCache() = runBlocking {
        val sourceId = "https://catalog-instance-sharing.example"
        val bookUrl = "https://catalog-instance-sharing.example/book"
        val chapter = BookChapter(0, "Shared chapter", "https://catalog-instance-sharing.example/chapter/0")
        val cacheDirectory = File(context.filesDir, "legado_chapter_cache")
        cacheDirectory.deleteRecursively()
        val cache = FileChapterContentCache(context)
        val firstCatalog = FileBookSourceCatalog(context)
        val secondCatalog = FileBookSourceCatalog(context) {
            HostSourceLifecycleCoordinator.invalidateSource(it)
        }

        try {
            assertTrue(firstCatalog.importJson(source("Before", sourceId)) is EngineResult.Success)
            val oldSource = (firstCatalog.all() as EngineResult.Success).value.single()
            val oldRevision = requireNotNull(SourceRevisionRegistry.processWide.revisionOf(oldSource))
            val token = cache.beginSave(sourceId, bookUrl, chapter, oldRevision)
            val cached = CachedChapterContent(ChapterContent("Cached", "old source body"), 1_700_000_000L)
            assertTrue(cache.put(sourceId, bookUrl, chapter, token, cached))
            assertNotNull(cache.get(sourceId, bookUrl, chapter, oldRevision))

            val replacement = secondCatalog.importJson("""{"bookSourceUrl":"$sourceId","bookSourceName":"After","lastUpdateTime":1}""")
            assertTrue(replacement is EngineResult.Success)
            assertFalse(SourceRevisionRegistry.processWide.isCurrent(oldSource))
            assertNull(cache.get(sourceId, bookUrl, chapter, oldRevision))

            val newSource = (secondCatalog.all() as EngineResult.Success).value.single()
            val newRevision = requireNotNull(SourceRevisionRegistry.processWide.revisionOf(newSource))
            assertNotEquals(oldRevision, newRevision)
            assertTrue(SourceRevisionRegistry.processWide.isCurrent(newSource))
        } finally {
            HostSourceLifecycleCoordinator.unregisterCache(cache)
            cacheDirectory.deleteRecursively()
            runCatching { secondCatalog.remove(sourceId) }
            runCatching { FileBookSourceCatalog(context).all() }
        }
    }

    @Test
    fun lifecycleCoordinatorAggregatesEveryUnsupportedRuntimeConsumer() = runBlocking {
        val first = object : SourceScriptRuntime by UnsupportedSourceScriptRuntime {}
        val second = object : SourceScriptRuntime by UnsupportedSourceScriptRuntime {}
        HostSourceLifecycleCoordinator.registerRuntime(first)
        HostSourceLifecycleCoordinator.registerRuntime(second)
        try {
            val failure = try {
                HostSourceLifecycleCoordinator.invalidateSource("https://runtime-fanout.example")
                null
            } catch (error: IllegalStateException) {
                error
            }

            assertTrue("Expected unsupported runtime cleanup to fail closed", failure != null)
            assertEquals(2, failure!!.suppressed.size)
        } finally {
            HostSourceLifecycleCoordinator.unregisterRuntime(first)
            HostSourceLifecycleCoordinator.unregisterRuntime(second)
        }
    }

    @Test
    fun lifecycleCoordinatorContinuesAfterCacheFailuresAndAggregatesEveryConsumer() = runBlocking {
        val cacheRoots = listOf("first", "second").map { label ->
            File(context.filesDir, "lifecycle-fanout-$label").apply {
                deleteRecursively()
                mkdirs()
            }
        }
        val caches = cacheRoots.map { root ->
            File(root, "legado_chapter_cache").writeText("not a directory")
            val cacheContext = object : ContextWrapper(context) {
                override fun getApplicationContext(): Context = this
                override fun getFilesDir(): File = root
            }
            FileChapterContentCache(cacheContext)
        }
        val first = object : SourceScriptRuntime by UnsupportedSourceScriptRuntime {}
        val second = object : SourceScriptRuntime by UnsupportedSourceScriptRuntime {}
        HostSourceLifecycleCoordinator.registerRuntime(first)
        HostSourceLifecycleCoordinator.registerRuntime(second)
        try {
            val failure = try {
                HostSourceLifecycleCoordinator.invalidateSource("https://cache-runtime-fanout.example")
                null
            } catch (error: IllegalStateException) {
                error
            }

            assertTrue("Expected all cleanup consumer failures to be aggregated", failure != null)
            assertEquals(4, failure!!.suppressed.size)
            assertEquals(
                2,
                failure.suppressed.count {
                    it.message?.contains("Unable to enumerate chapter cache directory") == true
                },
            )
            assertEquals(
                2,
                failure.suppressed.count {
                    it.message?.contains("no supported source-state cleanup") == true
                },
            )
        } finally {
            caches.forEach(HostSourceLifecycleCoordinator::unregisterCache)
            HostSourceLifecycleCoordinator.unregisterRuntime(first)
            HostSourceLifecycleCoordinator.unregisterRuntime(second)
            cacheRoots.forEach(File::deleteRecursively)
        }
    }

    @Test
    fun largeImportMergesExistingCatalogWithoutDroppingUnrelatedSources() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val existingCount = 2_000
        val importedCount = 2_000
        val existingJson = (0 until existingCount).joinToString(prefix = "[", postfix = "]") { index ->
            source("Existing $index", "https://large-merge-$index.example")
        }
        assertEquals(existingCount, (catalog.importJson(existingJson) as EngineResult.Success).value)

        val incomingJson = (0 until importedCount).joinToString(prefix = "[", postfix = "]") { index ->
            if (index < 1_000) {
                """{"bookSourceUrl":"https://large-merge-$index.example","bookSourceName":"Updated $index","lastUpdateTime":1}"""
            } else {
                source("New $index", "https://large-merge-new-$index.example")
            }
        }
        assertEquals(importedCount, (catalog.importJson(incomingJson) as EngineResult.Success).value)

        val index = catalog.listIndex() as EngineResult.Success
        assertEquals(existingCount + 1_000, index.value.totalCount)
        assertEquals("Updated 0", (catalog.loadSource("https://large-merge-0.example") as EngineResult.Success).value?.name)
        assertEquals("Existing 1999", (catalog.loadSource("https://large-merge-1999.example") as EngineResult.Success).value?.name)
        assertEquals("New 1999", (catalog.loadSource("https://large-merge-new-1999.example") as EngineResult.Success).value?.name)
        assertEquals("https://large-merge-0.example", index.value.items.first().id)
        assertEquals("https://large-merge-1999.example", index.value.items[1_999].id)
        assertEquals("https://large-merge-new-1000.example", index.value.items[2_000].id)
    }

    @Test
    fun olderOrUnchangedImportDoesNotReplaceExistingSourceAndNewerImportKeepsCustomOrder() = runBlocking {
        val sourceId = "https://import-update-selection.example"
        val catalog = FileBookSourceCatalog(context)
        assertTrue(catalog.importJson(
            """{"bookSourceUrl":"$sourceId","bookSourceName":"Local","lastUpdateTime":20,"customOrder":17,"enabled":false}"""
        ) is EngineResult.Success)

        val stale = catalog.importJson(
            """{"bookSourceUrl":"$sourceId","bookSourceName":"Stale","lastUpdateTime":19,"customOrder":1,"enabled":true}"""
        )
        assertTrue(stale is EngineResult.Success)
        var stored = (catalog.loadSource(sourceId) as EngineResult.Success).value
        assertEquals("Local", stored?.name)
        assertEquals(17, stored?.customOrder)
        assertEquals(false, stored?.enabled)

        val newer = catalog.importJson(
            """{"bookSourceUrl":"$sourceId","bookSourceName":"Updated","lastUpdateTime":21,"customOrder":1,"enabled":true}"""
        )
        assertTrue(newer is EngineResult.Success)
        stored = (catalog.loadSource(sourceId) as EngineResult.Success).value
        assertEquals("Updated", stored?.name)
        assertEquals(17, stored?.customOrder)
        assertEquals(true, stored?.enabled)
    }


    @Test
    fun stagedMergeStreamsLargeExistingJsonAndPreservesMergeSemantics() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val id = "https://streamed-existing-large.example"
        val payload = "future-value-".repeat(180_000)
        assertTrue(catalog.importJson(
            """{"bookSourceUrl":"$id","bookSourceName":"Local","lastUpdateTime":10,"customOrder":23,"futureLarge":"$payload","ruleContent":{"maxBatchSize":8,"futureRule":true}}"""
        ) is EngineResult.Success)

        val stale = catalog.importJson(
            """{"bookSourceUrl":"$id","bookSourceName":"Stale","lastUpdateTime":9,"customOrder":1}"""
        )
        assertTrue(stale is EngineResult.Success)
        var stored = (catalog.loadSource(id) as EngineResult.Success).value
        assertEquals("Local", stored?.name)
        assertEquals(23, stored?.customOrder)
        assertTrue(stored?.rawJson?.contains(payload) == true)
        assertTrue(SourceRevisionRegistry.processWide.isCurrent(stored!!))

        val newer = catalog.importJson(
            """{"bookSourceUrl":"$id","bookSourceName":"Updated","lastUpdateTime":11,"customOrder":1,"futureNew":true}"""
        )
        assertTrue(newer is EngineResult.Success)
        stored = (catalog.loadSource(id) as EngineResult.Success).value
        assertEquals("Updated", stored?.name)
        assertEquals(23, stored?.customOrder)
        assertTrue(stored?.rawJson?.contains("futureNew") == true)
        assertFalse(stored?.rawJson?.contains("futureLarge") == true)
        assertTrue(SourceRevisionRegistry.processWide.isCurrent(stored!!))
    }

    @Test
    fun stagedImportMergesLargeIncomingSetAndKeepsLastDuplicateOnDisk() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val firstId = "https://staged-existing.example"
        assertTrue(catalog.importJson(
            """{"bookSourceUrl":"$firstId","bookSourceName":"Before","lastUpdateTime":1,"customOrder":9}"""
        ) is EngineResult.Success)
        val staged = StagedBookSourceImport.create(context)
        try {
            repeat(2_000) { index ->
                val id = if (index == 0) firstId else "https://staged-$index.example"
                val name = if (index == 0) "Updated" else "Staged $index"
                val timestamp = if (index == 0) 2 else 1
                val json = """{"bookSourceUrl":"$id","bookSourceName":"$name","lastUpdateTime":$timestamp,"customOrder":1,"futureField":{"kept":true}}"""
                staged.append(app.badcat.engine.LegadoBookSourceCodec.decode(json).single())
            }
            staged.append(
                app.badcat.engine.LegadoBookSourceCodec.decode(
                    """{"bookSourceUrl":"https://staged-1.example","bookSourceName":"Last duplicate","lastUpdateTime":2}"""
                ).single()
            )
            val result = catalog.importStagedSources(staged)
            assertEquals(2_001, (result as EngineResult.Success).value)
            val updated = (catalog.loadSource(firstId) as EngineResult.Success).value
            assertEquals("Updated", updated?.name)
            assertEquals(9, updated?.customOrder)
            assertTrue(updated?.rawJson?.contains("futureField") == true)
            assertEquals("Last duplicate", (catalog.loadSource("https://staged-1.example") as EngineResult.Success).value?.name)
            val index = catalog.listIndex() as EngineResult.Success
            assertEquals(2_000, index.value.totalCount)
        } finally {
            staged.close()
        }
    }


    @Test
    fun stagedImportKeepsExistingDescriptorWhenIncomingTimestampIsNotNewer() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val sourceId = "https://staged-older-update.example"
        assertTrue(catalog.importJson(
            """{"bookSourceUrl":"$sourceId","bookSourceName":"Local version","lastUpdateTime":9,"customOrder":17,"futureField":{"keep":true}}"""
        ) is EngineResult.Success)
        val staged = StagedBookSourceImport.create(context)
        try {
            staged.append(app.badcat.engine.LegadoBookSourceCodec.decode(
                """{"bookSourceUrl":"$sourceId","bookSourceName":"Older incoming","lastUpdateTime":8,"customOrder":2}"""
            ).single())

            assertEquals(1, (catalog.importStagedSources(staged) as EngineResult.Success).value)
            val stored = (catalog.loadSource(sourceId) as EngineResult.Success).value
            assertEquals("Local version", stored?.name)
            assertEquals(9L, stored?.lastUpdateTime)
            assertEquals(17, stored?.customOrder)
            assertTrue(stored?.rawJson?.contains("futureField") == true)
        } finally {
            staged.close()
        }
    }

    @Test
    fun stagedNewerLargeDescriptorIsDecodedAfterOldRecordInspectionReturns() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val sourceId = "https://staged-large-newer.example"
        val oldScript = "old-script-" + "o".repeat(256 * 1024)
        val newScript = "new-script-" + "n".repeat(256 * 1024)
        val oldJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"Old","lastUpdateTime":1,"customOrder":23,"mainJs":${com.google.gson.Gson().toJson(oldScript)},"futureOld":{"keep":true}}"""
        assertTrue(catalog.importJson(oldJson) is EngineResult.Success)

        val staged = StagedBookSourceImport.create(context)
        try {
            val incomingJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"New","lastUpdateTime":2,"customOrder":4,"mainJs":${com.google.gson.Gson().toJson(newScript)},"futureNew":{"keep":true}}"""
            staged.append(app.badcat.engine.LegadoBookSourceCodec.decode(incomingJson).single())

            assertEquals(1, (catalog.importStagedSources(staged) as EngineResult.Success).value)
            val stored = (catalog.loadSource(sourceId) as EngineResult.Success).value
            assertEquals("New", stored?.name)
            assertEquals(newScript, stored?.mainJs)
            assertEquals(23, stored?.customOrder)
            assertTrue(stored?.rawJson?.contains("\"customOrder\":23") == true)
            assertTrue(stored?.rawJson?.contains("futureNew") == true)
            assertTrue(SourceRevisionRegistry.processWide.isCurrent(requireNotNull(stored)))
            assertFalse(stored?.rawJson?.contains("futureOld") == true)
        } finally {
            staged.close()
        }
    }

    @Test
    fun stagedLargeUtf8DescriptorRoundTripsWithoutWholeRecordByteArrayApi() = runBlocking {
        val sourceId = "https://staged-large-utf8.example"
        val script = ("脚本🙂" + "x".repeat(1024)).repeat(1024)
        val source = app.badcat.engine.LegadoBookSourceCodec.decode(
            """{"bookSourceUrl":"$sourceId","bookSourceName":"大书源","mainJs":""" +
                com.google.gson.JsonParser.parseString(com.google.gson.Gson().toJson(script)).toString() +
                ""","futureField":{"preserve":"字段"}}"""
        ).single()
        val staged = StagedBookSourceImport.create(context)
        try {
            staged.append(source)
            val restored = staged.readSource(sourceId)
            assertEquals(sourceId, restored?.sourceId)
            assertEquals("大书源", restored?.name)
            assertEquals(script, restored?.mainJs)
            assertTrue(restored?.rawJson?.contains("futureField") == true)
        } finally {
            staged.close()
        }
    }

    @Test
    fun largeCatalogMutationsPreserveUnrelatedSourcesAndMetadata() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val count = 1_500
        val json = (0 until count).joinToString(prefix = "[", postfix = "]") { index ->
            """{"bookSourceUrl":"https://mutation-$index.example","bookSourceName":"Mutation $index","enabled":true,"customOrder":$index,"futureField":{"index":$index}}"""
        }
        assertEquals(count, (catalog.importJson(json) as EngineResult.Success).value)
        assertTrue(catalog.setEnabled("https://mutation-777.example", false) is EngineResult.Success)
        assertTrue(catalog.remove("https://mutation-888.example") is EngineResult.Success)
        val index = catalog.listIndex() as EngineResult.Success
        assertEquals(count - 1, index.value.totalCount)
        val changed = (catalog.loadSource("https://mutation-777.example") as EngineResult.Success).value
        assertEquals(false, changed?.enabled)
        assertEquals(777, changed?.customOrder)
        assertTrue(changed?.rawJson?.contains("futureField") == true)
        assertNull((catalog.loadSource("https://mutation-888.example") as EngineResult.Success).value)
    }


    @Test
    fun tenThousandSourceImportIsRejectedWithoutChangingExistingCatalog() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val existingId = "https://preserve-on-overflow.example"
        assertTrue(catalog.importJson(source("Existing", existingId)) is EngineResult.Success)

        val oversized = (0 until 10_000).joinToString(prefix = "[", postfix = "]") { index ->
            source("Overflow $index", "https://overflow-$index.example")
        }
        val result = catalog.importJson(oversized)

        assertTrue(result is EngineResult.Failure)
        val stored = (catalog.loadSource(existingId) as EngineResult.Success).value
        assertEquals("Existing", stored?.name)
        assertEquals(1, (catalog.listIndex() as EngineResult.Success).value.totalCount)
    }

    @Test
    fun stagedImportAcceptsTheConfiguredFiveThousandSourceLimit() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val staged = StagedBookSourceImport.create(context)
        try {
            repeat(5_000) { index ->
                val json = """{"bookSourceUrl":"https://capacity-$index.example","bookSourceName":"Capacity $index","mainJs":"var x=$index;"}"""
                staged.append(app.badcat.engine.LegadoBookSourceCodec.decode(json).single())
            }
            val overLimit = runCatching {
                staged.append(
                    app.badcat.engine.LegadoBookSourceCodec.decode(
                        """{"bookSourceUrl":"https://capacity-over.example","bookSourceName":"Over"}"""
                    ).single()
                )
            }.exceptionOrNull()
            assertTrue(overLimit is IllegalArgumentException)
            assertEquals(5_000, (catalog.importStagedSources(staged) as EngineResult.Success).value)
            assertEquals(5_000, (catalog.listIndex() as EngineResult.Success).value.totalCount)
        } finally {
            staged.close()
        }
    }


    @Test
    fun productionReaderPipelineImportsFiveThousandSourcesWithLargeScriptAndRuleFields() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val staged = StagedBookSourceImport.create(context)
        val payload = "payload".repeat(585)
        val reader = GeneratedBookSourceReader(5_000, payload, payload, largeEveryNth = 2)
        val coordinator = BookSourceImportCoordinator(
            fetchText = { app.badcat.engine.EngineResult.Failure(app.badcat.engine.EngineErrorCode.NETWORK, "unexpected fetch") },
            extractJs = { throw AssertionError("JS extraction is not expected for JSON fixtures") },
        )
        try {
            val decoded = coordinator.decodeReaderEach(reader, allowSourceUrls = false) { staged.append(it) }
            assertEquals(5_000, decoded)
            assertTrue(
                "Generated JSON fixture must exercise a 30–32 MiB import payload",
                reader.generatedCharacters in (30L * 1024 * 1024)..(32L * 1024 * 1024),
            )
            assertEquals(5_000, staged.recordCount)

            val imported = catalog.importStagedSources(staged)
            assertEquals(5_000, (imported as EngineResult.Success).value)

            // Simulate reopening the manager with a cold process-wide page cache and a new catalog instance.
            CatalogIndexPageCache.invalidate(File(context.filesDir, "legado-book-sources.json"))
            val reopenedCatalog = FileBookSourceCatalog(context)
            val firstPage = reopenedCatalog.listIndexPage("", pageIndex = 0, pageSize = 30) as EngineResult.Success
            assertEquals(5_000, firstPage.value.totalCount)
            assertEquals(5_000, firstPage.value.matchingCount)
            assertEquals(30, firstPage.value.items.size)
            assertEquals("https://pipeline-0.example", firstPage.value.items.first().id)
            assertEquals("https://pipeline-29.example", firstPage.value.items.last().id)

            val last = (catalog.loadSource("https://pipeline-4999.example") as EngineResult.Success).value
            assertEquals("Pipeline 4999", last?.name)
            assertEquals(payload, last?.mainJs)
            assertEquals(payload, last?.jsLib)
            assertTrue(last?.rawJson?.contains("\"futureField\"") == true)
            assertTrue(last?.rawJson?.contains("\"keep\":true") == true)
        } finally {
            staged.close()
        }
    }

    @Test
    fun productionReaderPipelineRejectsTenThousandSourcesWithoutPartialCatalogCommit() = runBlocking {
        val catalog = FileBookSourceCatalog(context)
        val existingId = "https://preserve-on-stream-overflow.example"
        assertTrue(catalog.importJson(source("Existing", existingId)) is EngineResult.Success)

        val staged = StagedBookSourceImport.create(context)
        val reader = GeneratedBookSourceReader(10_000, "x", "y")
        val coordinator = BookSourceImportCoordinator(
            fetchText = { app.badcat.engine.EngineResult.Failure(app.badcat.engine.EngineErrorCode.NETWORK, "unexpected fetch") },
            extractJs = { throw AssertionError("JS extraction is not expected for JSON fixtures") },
        )
        try {
            val error = runCatching {
                coordinator.decodeReaderEach(reader, allowSourceUrls = false) { staged.append(it) }
            }.exceptionOrNull()

            assertTrue(error is IllegalArgumentException)
            assertTrue(error?.message.orEmpty().contains("source limit"))
            assertEquals(5_000, staged.recordCount)
            assertTrue("The reader must stop before consuming the full 10,000-source document", reader.generatedSources < 10_000)

            val stored = (catalog.loadSource(existingId) as EngineResult.Success).value
            assertEquals("Existing", stored?.name)
            val page = catalog.listIndexPage("", pageIndex = 0, pageSize = 30) as EngineResult.Success
            assertEquals(1, page.value.totalCount)
            assertEquals(existingId, page.value.items.single().id)
        } finally {
            staged.close()
        }
    }

    private fun source(name: String, id: String): String =
        """{"bookSourceUrl":"$id","bookSourceName":"$name"}"""
}

/** Generates a large JSON array lazily so the test input itself is not one retained String. */
private class GeneratedBookSourceReader(
    private val sourceCount: Int,
    private val scriptPayload: String,
    private val rulePayload: String,
    private val largeEveryNth: Int = 10,
) : java.io.Reader() {
    private var sourceIndex = -1
    private var current = "["
    private var currentOffset = 0
    private var closingBracketPrepared = false
    var generatedSources: Int = 0
        private set
    var generatedCharacters: Long = 0
        private set

    override fun read(target: CharArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        var written = 0
        while (written < length) {
            if (currentOffset >= current.length) {
                if (sourceIndex < sourceCount - 1) {
                    sourceIndex++
                    generatedSources++
                    val separator = if (sourceIndex == 0) "" else ","
                    val largeRecord = largeEveryNth > 0 && sourceIndex % largeEveryNth == largeEveryNth - 1
                    val script = if (largeRecord) scriptPayload else "x"
                    val rule = if (largeRecord) rulePayload else "y"
                    current = separator +
                        """{"bookSourceUrl":"https://pipeline-$sourceIndex.example","bookSourceName":"Pipeline $sourceIndex","customOrder":$sourceIndex,"mainJs":"$script","jsLib":"$script","ruleSearch":{"bookList":"$rule","future":{"keep":true}},"futureField":{"index":$sourceIndex}}"""
                    currentOffset = 0
                } else if (!closingBracketPrepared) {
                    current = "]"
                    currentOffset = 0
                    closingBracketPrepared = true
                } else {
                    return if (written == 0) -1 else written
                }
            }
            val copied = minOf(length - written, current.length - currentOffset)
            current.toCharArray().copyInto(target, offset + written, currentOffset, currentOffset + copied)
            currentOffset += copied
            generatedCharacters += copied.toLong()
            written += copied
        }
        return written
    }

    override fun close() = Unit
}

